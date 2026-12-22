#!/usr/bin/env bash
# Build manual do HEN Companion (sem Gradle):
# aapt2 (recursos+manifest) + javac + d8 + zipalign + apksigner.
# Requer: OpenJDK 17 e Android SDK com platforms;android-34 e build-tools;34.0.0
# Uso: ANDROID_HOME=~/android-sdk ./build.sh
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_HOME="${ANDROID_HOME:-$HOME/android-sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
OUT="build"
rm -rf "$OUT" && mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/res"

# 1) Compila recursos (icone) e linka o APK base
"$BT/aapt2" compile --dir app/src/main/res -o "$OUT/res/res.zip"
mkdir -p "$OUT/gen"
# Assets (payload próprio opcional: app/src/main/assets/
# hen-companion-payload.elf) entram no APK se a pasta existir.
# Sem o .elf o app compila igual e avisa na tela que o payload
# não vem nesta versão — nada é fingido.
ASSETS_ARGS=()
if [ -d app/src/main/assets ]; then
  ASSETS_ARGS=(-A app/src/main/assets)
  if [ -f app/src/main/assets/hen-companion-payload.elf ]; then
    echo "Payload: assets/hen-companion-payload.elf incluído no APK"
  else
    echo "AVISO: sem assets/hen-companion-payload.elf — APK sai sem payload"
  fi
else
  echo "AVISO: sem pasta de assets — APK sai sem payload"
fi
"$BT/aapt2" link -o "$OUT/base.apk" \
  --manifest app/src/main/AndroidManifest.xml \
  -I "$ANDROID_JAR" \
  --java "$OUT/gen" \
  "${ASSETS_ARGS[@]}" \
  --min-sdk-version 26 --target-sdk-version 34 \
  "$OUT/res/res.zip"

# 2) Compila o Java contra o android.jar
{ find app/src/main/java -name '*.java'; find "$OUT/gen" -name '*.java'; } > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$ANDROID_JAR" \
  -d "$OUT/classes" @${OUT}/sources.txt

# 3) Dex
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 \
  --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

# 4) Junta classes.dex no APK
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q ../unsigned.apk classes.dex)

# 5) Alinha e assina (debug.keystore gerada se nao existir;
#    guarde a chave: atualizacoes precisam da mesma assinatura)
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android \
    -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
    -validity 10000 -dname "CN=Android Debug,O=HEN Companion,C=BR"
fi
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android \
  --ks-key-alias androiddebugkey --key-pass pass:android \
  --out hen-companion-v0.18.7.apk "$OUT/aligned.apk"

echo "OK: $(pwd)/hen-companion-v0.18.7.apk"
