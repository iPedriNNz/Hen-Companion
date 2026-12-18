# Nota de reconstrução — fonte da v0.18.0

## O que é isto (honesto)

O código-fonte original da v0.18.0 **não foi guardado**: a pasta do
projeto era sobrescrita a cada versão, sem snapshot e sem histórico
Git. Quando a v0.19.0/v0.19.1 entraram, o fonte da v0.18 deixou de
existir como arquivo.

Esta pasta é uma **reconstrução** feita em 2026-12-18 a partir do
fonte da v0.19.1, revertendo tudo que entrou depois da v0.18 e
conferindo o resultado contra o APK fiel da v0.18
(`hen-companion-v0.18.apk`, 422.873 bytes, versionCode 30, payload
0.5.4), que é a referência de verdade do que a v0.18 era.

Não é o fonte original byte a byte: comentários, nomes de alguns
métodos internos e frases de log dos trechos reescritos podem
diferir do original perdido. O comportamento e os recursos são os
da v0.18, conferidos como descrito abaixo.

## Método

1. Cópia do projeto v0.19.1 (a pasta original não foi tocada).
2. Reversão do changelog v0.19.0 + v0.19.1 item a item (abaixo).
3. Payload: o binário `assets/hen-companion-payload.elf` foi
   extraído de dentro do APK original da v0.18 — esse arquivo é
   **fiel, byte a byte** (110.784 bytes, MD5
   `1f468f883cd7ea76a9df6d34ec5ef712`). O `payload/main.c` foi
   revertido para o comportamento 0.5.4 (sem `CLOSE`, sem
   histórico), mas recompilar o payload exige a toolchain do PS4;
   o binário embutido é o original, não um recompilado.
4. Strings: as 39 chaves que só existiam para recursos da v0.19
   foram removidas dos quatro arquivos (`values`, `values-pt`,
   `values-en`, `values-es`, mantendo paridade: 616 chaves, igual
   ao original). Três valores alterados na v0.19 foram restaurados
   do APK original: `payload_first_msg` (texto do payload 0.5.4),
   `payload_old_version` (orientação de reiniciar o console) e
   `overheat_body` (placeholders inteiros em Celsius).
5. Compilação com o `build.sh` ajustado e comparação com o APK
   original (abaixo).

## O que foi revertido (v0.19.0 + v0.19.1 → v0.18.0)

- Versão: versionName 0.18.0 / versionCode 30 (manifest, diagnóstico,
  `build.sh`, README).
- Instalação `.pkg`: fora a fila com vários arquivos, progresso
  real do RPI, ETA, cancelamento e notificação de instalação
  pronta. Volta o comportamento da v0.18: um `.pkg` por vez, RPI
  aberto = HTTP local com Range + `POST /api/install` e
  acompanhamento pela TV; RPI fechado/não aceitou = fallback FTP
  para `/data/pkg` explicado na tela.
- Payload 0.6.0: fora o comando `CLOSE` (fechar só o jogo atual),
  o histórico híbrido de temperatura/título, a tela de
  Estatísticas e o monitoramento em segundo plano no celular
  (serviço em primeiro plano e permissões removidos do manifest).
  Payload volta a ser o **0.5.4** (consentimento `payload-0.5.4`).
- Temperatura: fora Celsius/Fahrenheit; volta só Celsius, limiar
  de superaquecimento editado/exibido em °C.
- Abrir/trocar jogo: fora a janela maior para app (~3 min) e o
  vigia de confirmação tardia; volta a confirmação de ~90 s para
  jogo e app, com os textos originais.
- Telas pesadas com "carregando" imediato e trava de clique duplo:
  fora; botões do Mais voltam ao comportamento simples.
- Troca robusta de versão do payload (v0.19.1): fora fases
  visíveis, segundo `QUIT`, espera de porta com probes seguidos,
  reenvio automático e cooldown. Volta o fluxo simples: sonda;
  versão esperada respondendo = nada a fazer; versão antiga =
  `QUIT` uma vez e espera curta, sem enviar por cima (a tela
  orienta reiniciar o console); ninguém respondendo = envia uma
  vez ao BinLoader e confirma por probe. Botão "Reenviar payload",
  estados visíveis e log continuam.
- Fila de segundo plano: fora as declarações de etapa pulada por
  cache fresco e a espera pelo payload "assentar". Prioridade
  biblioteca/troféus > mods > galeria, cache primeiro, tetos de
  espera e estado finalizado/parcial/falhou continuam.

Mantido tudo que já existia na v0.18: troca de jogo forçada e
segura com payload 0.5.4, abrir jogo, biblioteca, troféus,
capturas, mods/plugins/cheats, arquivos FTP, saves, log de ações,
notificações com capa, temperatura no topo, temas, idiomas
pt/en/es, confirmações destrutivas registradas no log e
compartilhar biblioteca.

## Validação contra o APK original v0.18

Compilado em 2026-12-18 com `build.sh` (aapt2 + javac + d8 +
zipalign + apksigner, build-tools 34.0.0), assinado com a mesma
`debug.keystore` (mesmo certificado SHA-256
`b1ef02121516520c173d035e9af17d477f1a3ded5b034e2687c213700e061864`).

| Item | APK original v0.18 | Reconstruído |
|---|---|---|
| Tamanho total | 422.873 bytes | 422.873 bytes |
| versionCode / versionName | 30 / 0.18.0 | 30 / 0.18.0 |
| `AndroidManifest.xml` | — | **idêntico byte a byte** |
| `resources.arsc` | 154.068 bytes | **idêntico byte a byte** |
| `assets/hen-companion-payload.elf` | 110.784 bytes | **idêntico byte a byte** (extraído do original) |
| `classes.dex` | 417.268 bytes | 416.716 bytes (−552) |
| Strings de recurso | 616 chaves | 616 chaves |
| Assinatura | debug.keystore do projeto | mesma chave/certificado |

Strings do `classes.dex` comparadas com o mesmo método dos dois
lados: nenhum recurso da v0.19 aparece no reconstruído
(`HistoryStore`, `MonitorService`, fila de instalação, dashboard,
fechar jogo atual, Fahrenheit, fases de troca do payload,
`get_task_progress`/`stop_task`, comandos `CLOSE`/`HISTORY` —
todos ausentes, igual ao original), e os recursos da v0.18 estão
presentes (`switchGame`, `tryRpiInstall`, `resendPayload`,
`verifyPayloadNow`, `maybeSendPayloadThenPoll` etc.). As
diferenças restantes de strings são renumeração de classes
anônimas e frases de log/métodos internos dos trechos reescritos
(instalação simples e envio do payload), que não dá para recuperar
do original perdido.

## Incertezas restantes

- Trechos reescritos (núcleo de instalação `.pkg` simples e envio
  simples do payload) seguem as evidências do APK original
  (métodos e strings que existiam/não existiam), mas a redação
  interna original é irrecuperável.
- O `payload/main.c` revertido descreve o comportamento 0.5.4;
  sem recompilar com a toolchain do PS4 e testar em console, não
  dá para afirmar que ele gera um binário idêntico ao embutido.
  O binário embutido é o fiel, extraído do APK v0.18.
- Validação foi local (compilação + comparação de APK). Não houve
  novo teste em console real desta reconstrução; o comportamento
  em console da v0.18 original já tinha sido validado no PS4 do
  desenvolvedor (abrir e trocar de jogo pelo celular).
- A `debug.keystore` **não** faz parte deste pacote: ela assina as
  atualizações por cima e fica só com o desenvolvedor, fora do
  GitHub.
