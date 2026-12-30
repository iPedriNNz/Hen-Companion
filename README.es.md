[English](README.en.md) | [Português](README.md) | Español

# HEN Companion

<p align="center"><img src="docs/mascote-hen.png" alt="Mascota de HEN Companion" width="220"></p>

![Release](https://img.shields.io/github/v/release/iPedriNNz/Hen-Companion?style=for-the-badge&color=25D366&label=Release)
![Downloads](https://img.shields.io/github/downloads/iPedriNNz/Hen-Companion/total?style=for-the-badge&color=387EF5&label=Downloads)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![GoldHEN](https://img.shields.io/badge/PS4-GoldHEN-F5C518?style=for-the-badge)
![Licencia](https://img.shields.io/badge/Licencia-MIT-blue?style=for-the-badge)
![Idiomas](https://img.shields.io/badge/Idiomas-pt%20%7C%20en%20%7C%20es%20%7C%20pl%20%7C%20ru%20%7C%20ar%20%7C%20it%20%7C%20fr%20%7C%20zh%20%7C%20ja%20%7C%20ko%20%7C%20de-9B59B6?style=for-the-badge)
![Visitas](https://komarev.com/ghpvc/?username=iPedriNNz-Hen-Companion&label=Visitas&color=FF6B35&style=for-the-badge)

Una aplicación Android de código abierto para gestionar **tu
propia PlayStation 4 desbloqueada (GoldHEN)** desde tu teléfono,
totalmente a través de tu red local doméstica — sin servidor, sin
cuenta y sin nada instalado permanentemente en la consola.

El único programa que puede ejecutarse en la PS4 es un **payload
opcional y de código abierto propio**, que vive solo en la
memoria de la consola (apágala y desaparece) y solo se envía con
tu consentimiento explícito — consulta
[Estándares acordados y por qué se tomaron estas decisiones](#estándares-acordados-y-por-qué-se-tomaron-estas-decisiones).

> Una herramienta para la consola propia del usuario. HEN Companion no
> distribuye, aloja ni enlaza juegos ni ningún contenido con derechos de autor,
> y no incorpora binarios de terceros.

**Estado descrito en este README: v0.19.2** (versionCode 70,
payload 0.5.4, payload sin cambios). Iniciar y cambiar juegos

> **v0.19.2:** el RPI se abre solo al instalar un `.pkg` cuando
> está instalado y el payload está activo (sin payload: RPI ya
> abierto o FTP), fila secuencial de varios `.pkg`,
> mods/plugins/trucos por juego instalado con búsqueda sin
> trabar y carga con etapa y conteo, guía de trofeos PowerPyx
> sin error 404 con mapa de juegos, primeros pasos en 3 etapas,
> Ayuda con errores conocidos, widget en la pantalla inicial,
> historial de temperatura con promedio y pico, notificación de
> parche terminado, app abierta avisada como "Abierta ahora"
> (no como juego), notificación persistente que no desaparece al
> limpiar las demás, reconexión automática con estado
> desconectado honesto, una lectura vacía de la biblioteca no
> borra la caché, trofeos por usuario con detección por ID,
> fecha/hora en la zona horaria del teléfono y aviso cuando la
> base de trofeos está antigua (con cómo actualizarla), 12
> idiomas en el selector (árabe con RTL, alemán nuevo), tema Grafito neón,
> limpieza visual general sin textos largos ni jerga, mantener
> presionado un juego para marcarlo favorito, informe sin trabar
> y notas de actualización en el idioma de la app. Sin
> Wake-on-LAN: el reposo mata el payload, así que reenviar es
> solo manual y confirmado, sondando siempre antes si ya
> responde. Payload 0.5.4 sin cambios, se instala sobre la
> v0.19.1.
>
> **v0.19.1:** nuevo idioma polaco y detección del idioma del teléfono con inglés como alternativa (un idioma no compatible ya no vuelve al portugués; al actualizar estando bloqueado en otro idioma se cambia automáticamente al idioma detectado del teléfono), los trofeos nuevos aparecen y notifican (base de datos más su archivo complementario `-wal`, vigilante de 1 minuto), vigilante de instalación corregido tras eliminar un juego, capturas con selección múltiple, los mods/trucos ocultan los elementos del sistema por defecto, gráfico de temperatura de la sesión, notificación de temperatura que se borra sola cuando se enfría, un aviso único que recomienda el modo en segundo plano + batería sin restricciones (un botón para cada uno, además de una opción para rechazarlo), Inicio más limpio (toca la foto/el nombre para editar), cola FTP visible, advertencia en carpetas FTP sensibles, confirmación antes de reenviar/desactivar el payload, indicador de desplazamiento, y los campos sin un valor real se ocultan de la pantalla. Payload 0.5.4 sin cambios, se instala sobre la v0.19.0.
>
> **v0.18.8:** progreso de instalación de RPI corregido — RPI responde sus números en **hexadecimal** y la aplicación seguía leyendo cero: la barra de progreso giraba para siempre y la finalización resultaba ambigua. Ahora el progreso es real (y queda registrado), **una instalación significa una notificación y una tarjeta en Inicio** (RPI y vigilante reconciliados, sin duplicados y sin "revisa la TV" — es la PS4), la biblioteca se actualiza en segundos tras la finalización, y la notificación en segundo plano ya no se queda bloqueada en "Esperando conexión" ni con una portada fantasma. Icono HC con estilo **Vice Neon**: H cian, C naranja ligeramente más pequeña. Payload 0.5.4 sin cambios.
>
> **v0.18.7:** instalación directa de RPI en **ambos puertos** — **12801** (forks más recientes de Remote Package Installer) y **12800** (RPI clásico de flatz): la aplicación prueba ambos, usa el que responda para instalar y seguir el progreso, y registra el puerto (registro, Sistema e informe técnico); alternativa por FTP solo cuando ninguno responde. RPI también cuenta como una **aplicación** (no un juego) en la biblioteca y las notificaciones, y tocar la notificación de **"jugando ahora"** (y la alerta de sobrecalentamiento en segundo plano) ahora abre la aplicación. Payload 0.5.4 sin cambios.
>
> **v0.18.6:** una pestaña **Acerca de** en Más (firma del mantenedor, GitHub, informar de un error/compatibilidad, buscar actualizaciones, licencia MIT y transparencia sobre IA); el diálogo de actualización ahora muestra **qué cambió en la nueva versión** antes de descargar (registro de cambios oficial, cargado sin bloquear el flujo — si no puede cargar, lo dice y todo continúa como siempre); temperatura en **°C/°F** — °F por defecto cuando la aplicación está en inglés, cambio manual en Ajustes que se aplica a Inicio, Sistema, notificaciones, el umbral de sobrecalentamiento y el informe. Payload 0.5.4 sin cambios.
>
> **v0.18.5:** el modo en segundo plano ya no se queda bloqueado en "Esperando conexión" mientras la aplicación está conectada (sonda separada de la comprobación de la biblioteca, estado conectado compartido, sin FTP en segundo plano compitiendo); instalaciones seguidas en **tiempo real** (~7 s mientras está activa) — la aparición en la biblioteca o el crecimiento detenido cierra el progreso y publica la finalización con nombre y portada; **los errores siempre notifican** (tiempo de espera agotado, límite de 15 min, carpeta desaparecida, lectura fallida) con nombre y motivo; cerrar/reabrir reconcilia en lugar de revivir una instalación terminada; la actualización manual de la biblioteca notifica como la automática; los títulos pequeños/homebrew sin un nombre legible se notifican por código en lugar de desaparecer, la biblioteca se actualiza sola cuando una instalación termina, y desinstalar/reinstalar el mismo título notifica de nuevo (base del vigilante podada cuando la carpeta desaparece; deduplicación borrada al eliminar). Payload 0.5.4 sin cambios.

desde el teléfono se validaron en una consola real en la v0.18.0;
la v0.18.1 trae correcciones defensivas para los dos errores conocidos de abajo
(**en espera de nueva prueba** en los firmwares de quienes los informaron), un modo
opcional para mantenerse en segundo plano (desactivado por defecto) y comprobación de actualizaciones
contra la versión oficial de GitHub. La v0.18.2 añade notificaciones de transferencia
en el área de notificaciones de Android: progreso y
finalización/fallo de instalaciones y descargas **iniciadas por la
aplicación** (.pkg vía RPI con progreso de la tarea cuando RPI lo informa, .pkg
vía FTP con %/MB/velocidad, capturas, archivos y copias de seguridad de partidas guardadas
descargadas al teléfono). Con la aplicación abierta y conectada, también
detecta una instalación/descarga iniciada directamente en la consola
(carpeta nueva en `/user/app` o `/user/patch`) y la sigue por el
tamaño observado en disco — una estimación etiquetada sin % oficial,
porque la PS4 no expone ni el total ni una API de tareas; una
instalación hecha con la aplicación cerrada no genera ninguna notificación.
La comprobación de actualizaciones ya no depende del límite de la API de GitHub
(HTTP 403), la sesión de "jugando durante" sobrevive a que el sistema
cierre la aplicación, y Ajustes ofrece uso de batería sin restricciones
para el modo en segundo plano. La v0.18.3 sincroniza la biblioteca
automáticamente: con la aplicación abierta y conectada, una comprobación ligera
en el intervalo establecido en Ajustes (desactivado/1/2/5/10 min, por defecto
1 min; solo biblioteca, sin escaneo de capturas/mods/trofeos) detecta un
título recién instalado en la consola y notifica con nombre y
portada (una vez por título, distinguiendo juegos de aplicaciones: "Nuevo juego
instalado" / "Nueva aplicación instalada"); la base también almacena
la versión de cada título, así que un parche instalado sobre un parche genera
"Juego actualizado: v1.05 → v1.06" (o "Aplicación actualizada"); con el modo en segundo plano activado, la comprobación se ejecuta
en el mismo intervalo incluso con la aplicación minimizada. La base de títulos conocidos se almacena en el
teléfono, así que la primera sincronización no genera spam y un juego instalado
mientras la aplicación estaba cerrada aparece como nuevo en la siguiente lectura. Al abrir/conectar, la aplicación busca una actualización antes de enviar
el payload y pregunta si actualizar o continuar; antes de
descargar/instalar una actualización cierra limpiamente las conexiones de la PS4
(FTP QUIT, vigilante/sondeo detenidos) para que no quede ninguna sesión fantasma
en el servidor FTP de GoldHEN, y conectar al
abrir reintenta con espera progresiva y redescubre automáticamente si la IP guardada
no responde. El
informe técnico ahora incluye modelo del teléfono, versión de Android,
estado de la batería y estado del modo en segundo plano.
Consulta [CHANGELOG.md](CHANGELOG.md).

## Descarga

[![Descargar el APK](https://img.shields.io/badge/%E2%AC%87%EF%B8%8F_Descargar_el_APK-%C3%9Altima_versi%C3%B3n-25D366?style=for-the-badge)](https://github.com/iPedriNNz/Hen-Companion/releases/latest)

El APK oficial está en la [última versión](https://github.com/iPedriNNz/Hen-Companion/releases/latest) — descarga `hen-companion-v*.apk`, instálalo en Android (8.0+) y conéctate a tu PS4 con GoldHEN en el mismo Wi-Fi doméstico. Todas las versiones están en [Releases](https://github.com/iPedriNNz/Hen-Companion/releases). **Descarga solo desde aquí**: un APK de un fork o de otro sitio no es el oficial.

> 🛠️ **¿Tuviste un problema? Envía el informe técnico con él.**
> En la aplicación, toca el botón **Informe técnico** (tarjeta de perfil
> en la pantalla de inicio), copia el texto que genera y pégalo
> en tu [issue](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose).
> Ya oculta tu IP y no lleva nombre de usuario — y es
> lo que muestra firmware, desbloqueo, payload, servicios y el registro
> de lo que pasó, sin que expliques todo a mano. Un
> problema informado sin el informe casi siempre vuelve
> con: “envía el informe, por favor”.

## Capturas de pantalla

<p>
  <img src="docs/screenshots/inicio.jpg" width="240" alt="Pantalla de inicio">
  <img src="docs/screenshots/biblioteca.jpg" width="240" alt="Biblioteca de juegos">
  <img src="docs/screenshots/trofeus.jpg" width="240" alt="Trofeos">
</p>
<p>
  <img src="docs/screenshots/sistema.jpg" width="240" alt="Sistema y temperatura">
  <img src="docs/screenshots/notificacao.jpg" width="240" alt="Notificación de juego iniciado">
  <img src="docs/screenshots/instalar.jpg" width="240" alt="Instalar .pkg y payload">
</p>
<p>
  <img src="docs/screenshots/mods.jpg" width="240" alt="Mods, plugins y trucos">
  <img src="docs/screenshots/capturas.jpg" width="240" alt="Capturas de la PS4">
</p>

## Para quién es

Para cualquiera con una PS4 con GoldHEN en casa que quiera, desde el sofá
u otra habitación: ver la biblioteca con portadas, iniciar o
cambiar juegos sin tomar el mando, seguir trofeos,
descargar capturas y partidas guardadas, instalar archivos `.pkg` desde el teléfono
y comprobar la temperatura de la consola — sin depender del servidor de nadie
y sin exponer la consola a internet.

## Para qué sirve, en la práctica

- 🎮 **Iniciar y cambiar juegos a distancia** — el mando está lejos,
  estás en el baño, el dormitorio o la cocina, el niño
  pidió cambiar de juego, ¿y nadie quiere levantarse y caminar hasta
  la consola? Abre la aplicación, toca el juego y listo: se inicia (o
  cambia, cerrando el actual con confirmación) sin
  tocar el mando y sin OK en la TV. Notificación con portada
  cuando lo confirma.
- 👀 **“Jugando ahora”** — la pantalla de inicio muestra qué juego está abierto
  en la consola ahora mismo y desde hace cuánto, con una notificación
  cuando se inicia/cambia. Simplemente no salió en las capturas de pantalla
  de arriba — pero está justo ahí en la pantalla de inicio.
- 📚 **Biblioteca** — cada juego y aplicación instalada con portada, nombre,
  tamaño, favoritos y búsqueda, justo en tu teléfono. Consulta trofeos
  y tiempo de juego por juego, haz copias de seguridad de partidas guardadas y genera una imagen de
  tu biblioteca para compartir.
- 📸 **Capturas** — las fotos y videos que tomaste en la PS4,
  justo en tu teléfono: míralos, descárgalos y **comparte la imagen o el
  video** en WhatsApp/redes sociales sin memoria USB, sin cable
  y sin sacar el disco de la consola.
- 🏆 **Trofeos** — lo que conseguiste, lo que falta, últimos
  logros y progreso por juego, sin abrir el
  perfil en la consola.
- 📦 **Instalar `.pkg` desde el teléfono** — elige el archivo en tu
  teléfono y envíalo para instalarlo en la PS4, sin copiarlo a una memoria
  USB.
- 🗂️ **Archivos FTP** — gestiona los archivos de la consola desde tu teléfono:
  explora carpetas, descarga, sube, crea carpetas, renombra y
  elimina (con confirmación y áreas críticas bloqueadas). El
  administrador de archivos de la PS4 en tu mano.
- 🧩 **Mods, plugins y trucos** — consulta lo que ya está instalado
  en la consola, agrupado por juego, y **activa/desactiva** cada uno
  desde tu teléfono, con confirmación — sin rebuscar en los menús de la consola.
- 🌡️ **Sistema** — temperatura de la consola, espacio libre, estado de los servicios
  y una alerta si se calienta demasiado.
- 🛠️ **Informe técnico** — un botón reúne todo
  (firmware, desbloqueo, payload, registro) para copiar y enviar cuando
  algo sale mal.

## Funciones (v0.19.2)

- **Descubrimiento en red** — al abrirla, la aplicación te dice en pantalla
  que buscará la PS4 en la red local (solo dentro de tu
  casa). Cuando encuentra una consola, deja de buscar de
  inmediato y se conecta sola; si dos responden casi al mismo
  tiempo, pregunta cuál es la tuya. Una IP manual es solo una
  alternativa. La pantalla de Inicio muestra conectado/desconectado, la IP
  y la hora de la última actualización.
- **Biblioteca** — títulos instalados con portada y nombres reales
  (nombres resueltos en modo de solo lectura vía FTP: `app.db`, `param.sfo`,
  `param.json`), pestañas Juegos | Aplicaciones | Todo, búsqueda, favoritos,
  ordenación, tamaño (base + parche + DLC) y una vista de detalle del juego con
  trofeos, tiempo de juego supervisado y copia de seguridad de partidas guardadas. Caché primero: la
  pantalla se abre con lo que ya se leyó y actualiza solo
  lo que cambió en segundo plano.
- **Iniciar y cambiar juegos desde el teléfono** (con el payload opcional
  activo) — un botón de inicio en la vista de detalle y un
  acceso directo en la portada. Si otro juego está abierto, el botón
  se convierte en "cambiar" (⇄): la confirmación nombra el juego actual
  y el nuevo y advierte que el progreso no guardado se perderá;
  el payload cierra el juego actual, espera a que la consola
  confirme que se cerró, y solo entonces inicia el otro — sin OK
  en la TV. Si el cierre falla o el juego actual ha cambiado,
  no se inicia nada sobre él y la aplicación lo explica en lenguaje
  sencillo. El éxito solo se afirma cuando "jugando ahora" lo confirma,
  con una notificación que muestra la portada.
- **Trofeos** — una base de datos local de trofeos leída vía FTP,
  en modo de solo lectura, combinando **todos los usuarios** de la consola (un logro
  de cualquier usuario cuenta, con la fecha más reciente): totales por
  grado, porcentaje y trofeos faltantes por juego, una lista con
  nombre/descripción/fecha y una sección de últimos logros. La
  base de datos nunca se envía de vuelta. Los trofeos también
  pueden verse **por usuario**, con detección por ID, fecha/hora
  en la **zona horaria del teléfono** y aviso cuando la base de
  trofeos está antigua, explicando cómo actualizarla. La guía de
  trofeos abre en **PowerPyx** sin caer en error 404, con un mapa
  de juegos para encontrar la guía correcta.
- **Capturas** — fotos y videos vía FTP con miniaturas, nombre del juego,
  tamaño, reproducción dentro de la aplicación (foto con zoom, video
  progresivo), descarga y compartir. Lista/metadatos ligeros en caché;
  miniaturas bajo demanda.
- **Instalar `.pkg`** — uno o varios a la vez, en una **fila
  secuencial** con el nombre de cada elemento, sin tocar la
  consola. Con el payload activo, **Remote Package Installer
  (RPI) solo necesita estar instalado en la PS4**: HEN Companion
  abre el RPI solo al instalar, eliges el `.pkg` en tu teléfono
  y la instalación directa se ejecuta con progreso real y una
  notificación de finalización, sin abrir nada manualmente en la
  consola. Sin el payload, el RPI debe estar ya abierto en la
  consola; si no lo está, el envío cae a FTP (abajo), y la
  pantalla lo dice. El teléfono
  sirve el archivo por HTTP local (con Range); no cierres la
  aplicación mientras lo sirve. La aplicación prueba ambos puertos de RPI —
  **12801** (forks más recientes) y **12800** (RPI clásico de flatz) —
  y usa el que responda, registrando el puerto. Si RPI no está
  instalado, está cerrado en ambos o no lo acepta: una
  alternativa explicada en pantalla, enviando vía FTP a `/data/pkg`
  (para instalarlo después mediante el Package Installer de GoldHEN). También
  envía un payload `.bin`/`.elf` elegido por ti a BinLoader, con
  confirmación previa.
- **Archivos FTP** — explora, busca, ordena, descarga con progreso,
  sube desde el teléfono, crea carpetas, renombra y elimina —
  eliminación siempre con una confirmación que nombra el elemento; las áreas del sistema
  reciben una advertencia más fuerte y las carpetas críticas están bloqueadas.
- **Mods, plugins y trucos** — enumera solo lo que ya está en
  la consola, agrupado **por juego instalado** y emparejado por
  ID de título, con búsqueda que no traba la pantalla y carga
  mostrando la etapa y el conteo. La activación/desactivación
  (renombrando a `.disabled`) pide una confirmación registrada
  en el registro. Nada se descarga de internet.
- **Copia de seguridad de partidas guardadas** — por juego o todas, en la carpeta de la aplicación
  en el teléfono, con gestión de copias de seguridad.
- **Compartir tu biblioteca** — una imagen lista para compartir con una cuadrícula de portadas,
  perfil y número de juegos.
- **Perfil** — nombre para mostrar y foto intentados vía FTP en
  todos los usuarios; si la consola no los expone (una foto de PSN en una
  consola desbloqueada, por ejemplo), una inicial en un círculo o una
  foto/nombre manual — nada inventado.
- **Sistema y temperatura** — estado de los servicios (FTP, RPI,
  BinLoader), espacio libre, modelo, tiempo de actividad y, con el payload
  activo, temperatura de CPU/SoC en la parte superior y en tarjetas con una escala de colores,
  una alerta de sobrecalentamiento configurable, **historial de
  temperatura con promedio y pico** de la sesión, y el
  ventilador etiquetado como no disponible cuando no hay una
  lectura real. Temperatura en
  **°C/°F**: °F por defecto cuando la aplicación está en inglés, cambio
  manual en Más → Ajustes (se aplica a Inicio, Sistema,
  notificaciones, el umbral de sobrecalentamiento y el informe técnico).
- **Tiempo de juego supervisado** — con el payload activo, sesiones y
  una notificación de "jugando ahora". Es el tiempo supervisado por la
  aplicación desde la activación, no el historial total del juego; sin
  el payload, no se estima nada.
- **Prueba de velocidad** — tres mediciones separadas (internet del teléfono,
  red local a la PS4, internet de la PS4 vía el payload), solo
  cuando tocas Medir, con el servidor mostrado de antemano.
- **Registro de acciones e informe técnico** — cada acción relevante
  (iniciar/cambiar juego, instalar, payload, descargar/compartir, actualizaciones,
  conectar) se registra con fecha/hora y resultado. Un solo
  botón reúne el diagnóstico completo para copiar/compartir (sin nombre de usuario,
  IP oculta), pidiendo la versión de GoldHEN cuando no es
  detectable — opcional, pero muy necesaria para el diagnóstico.
- **Temas e idiomas** — temas azul eléctrico de PS5, PS4
  minimalista, Vice Neon y **Grafito neón**; **12 idiomas** en
  el selector — portugués, inglés, español, polaco, ruso, árabe
  (con diseño **RTL**), italiano, francés, chino, japonés,
  coreano y alemán — siguiendo el idioma del teléfono (los idiomas no
  compatibles vuelven al inglés), con cambio manual y efecto
  inmediato (cambiar idioma/tema no desconecta). Las notas de
  actualización también aparecen en el idioma de la app.
- **Primeros pasos y Ayuda** — al abrir por primera vez, una
  guía de **3 pasos** uno por vez, antes de cualquier pedido de
  batería, notificación o payload; la pantalla de **Ayuda**
  explica los errores conocidos (FTP apagado, RPI cerrado,
  payload no activo) con pasos y botón directo para resolverlos.
- **Widget en la pantalla inicial** — widget de Android que
  muestra el estado de la consola y el juego actual, sin abrir
  la app.
- **Notificaciones y reconexión** — el parche terminado avisa
  igual que la instalación; una app abierta se avisa como
  **"Abierta ahora"**, sin fingir que es un juego; la
  notificación persistente **no desaparece al limpiar** las
  demás; y la **reconexión es automática**, con estado
  desconectado honesto cuando la consola no responde, nada de
  "conectado" falso.
- **Biblioteca protegida** — una lectura vacía de la biblioteca
  **no borra la caché** buena que ya estaba en el teléfono; y
  mantener presionado un juego en la biblioteca lo marca
  **favorito** directamente.
- **Limpieza visual** — pantallas revisadas sin textos largos ni
  jerga, e informe técnico que no traba la pantalla al generarse.
- **Sin Wake-on-LAN** — a propósito: el reposo de la PS4 mata el
  payload, y enviarlo de nuevo encima puede trabar la consola.
  Despertar del reposo no se promete; reenviar el payload es
  siempre **manual y confirmado**, sondando antes si ya
  responde, nunca encima, nunca automático.

## Con y sin el payload (es opcional)

¿Te preocupa el payload? No hay problema: es **realmente opcional**.
Si tocas **“No, solo la app”**, nunca se envía nada a la
consola, y la app sigue completa en todo lo que los propios
servicios del jailbreak ya exponen. El payload solo entra si lo
aceptas, con un aviso claro, y la aceptación cubre solo esa
versión.

| Función | Sin payload | Con payload |
|---|:---:|:---:|
| Descubrir y conectar la PS4 | ✅ | ✅ |
| Biblioteca con portadas, favoritos y búsqueda | ✅ | ✅ |
| Trofeos y últimos logros | ✅ | ✅ |
| Capturas (foto/video), descarga y compartir | ✅ | ✅ |
| Instalar `.pkg` (RPI o FTP), fila secuencial | ✅ | ✅ |
| Abrir el RPI automáticamente al instalar | ❌ (RPI ya abierto o FTP) | ✅ |
| Widget, primeros pasos, Ayuda y 12 idiomas | ✅ | ✅ |
| Archivos FTP, mods/plugins/cheats | ✅ | ✅ |
| Copias de seguridad de partidas guardadas y compartir tu biblioteca | ✅ | ✅ |
| Registro de acciones e informe técnico | ✅ | ✅ |
| Iniciar y cambiar juegos desde el teléfono | ❌ | ✅ |
| Temperatura de CPU/SoC y alerta de sobrecalentamiento | ❌ | ✅ |
| “Jugando ahora” y tiempo de juego monitoreado | ❌ | ✅ |
| Nombre de consola/usuario y espacio libre mediante payload | ❌ | ✅ |
| Velocidad de internet de la PS4 | ❌ | ✅ |

> ⚠️ **Pueden ocurrir kernel panics, y eso es normal en la escena.**
> En un firmware/kernel diferente del probado (u otra
> versión de jailbreak), el payload puede llamar a una dirección que se movió
> y la consola puede congelarse o apagarse (kernel panic). Es
> un riesgo conocido de cualquier homebrew/payload, no una señal de que la consola
> se rompió: vive solo en memoria, no escribe nada en el sistema
> y no puede dejarla “brick”. Vuelve a encenderla, haz jailbreak de nuevo y la vida
> sigue. Si te pasa en un firmware no probado, cuéntanos
> en un [issue de compatibilidad](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose)
> con el informe técnico: así crece la matriz de pruebas.

## Cómo funciona

La app se comunica directamente con los servicios que el jailbreak ya
expone en la red local. No hay servidor del proyecto, cuenta
ni nube: teléfono y consola en la misma red doméstica.

| Servicio | Puerto | Uso |
|---|---|---|
| FTP de GoldHEN | 2121 | biblioteca, portadas, trofeos, capturas, perfil, archivos, partidas guardadas, subida de `.pkg` |
| Remote Package Installer (RPI) | 12801 / 12800 | instalación directa de `.pkg` (12801 = forks más nuevos, 12800 = RPI clásico; con el payload activo el RPI solo necesita estar instalado: HEN Companion lo abre solo; sin payload, RPI ya abierto o FTP) |
| BinLoader de GoldHEN | 9090 | envío de nuestro propio payload (con consentimiento) y de un payload elegido por el usuario |
| Payload de HEN Companion | 9023 | juego abierto, usuario, firmware, espacio libre, temperatura, nombre de la consola, iniciar/cambiar juego, prueba de velocidad de la consola |

Requisitos: una PS4 con GoldHEN activo y FTP activado
(*Ajustes → GoldHEN → Servidores*), teléfono y consola en la misma
red. La IP de la PS4 está en *Ajustes → Red → Ver
estado de conexión*, y la app busca por sí sola antes de
preguntar.

> Seguridad: el FTP de GoldHEN no tiene contraseña. Úsalo solo en tu
> red doméstica y **nunca expongas estos puertos a internet**
> (sin redirección de puertos en el router). Fuera de casa, el camino
> acordado es una VPN hacia la red doméstica: consulta los estándares más abajo.

Nuestro propio payload (`payload/`, código abierto, misma licencia MIT) se ejecuta
solo en memoria, escucha solo en la red local y desaparece
cuando se apaga la consola: no se instala nada, no se
escribe nada en disco. Sin él, todo lo basado en FTP sigue funcionando;
habilita "jugando ahora", tiempo de juego monitoreado, temperatura, el
nombre de usuario procedente de la consola e iniciar/cambiar juegos.

## Hardware realmente probado

Todo lo que sigue se probó en la consola y el teléfono reales del
desarrollador, en versiones hasta la v0.19.2. Lo que no está en esta lista
no se ha probado: está en la lista de pendientes.

| Elemento | Probado |
|---|---|
| Consola | PS4 FAT |
| Firmware | 13.52 (`13.520.001`) |
| Jailbreak | GoldHEN v2.4b18.12; servidor FTP de GoldHEN v2.2 (el banner de FTP **no** es la versión del jailbreak) |
| Teléfono | Samsung Galaxy M23 5G (Android). La app requiere Android 8.0+ (minSdk 26), pero solo se probó en este dispositivo |
| Red | Wi-Fi doméstico. Mediciones reales: teléfono ~25 Mbps; red local a la PS4 ~26 Mbps / 13 ms; internet de la PS4 ~15 Mbps: el cuello de botella es el Wi-Fi de la consola |

Validado en este hardware, entre otras cosas: descubrimiento de
red, FTP, biblioteca con portadas y nombres reales, trofeos,
capturas de foto y video, subida de `.pkg`, el payload
respondiendo, temperatura de CPU/SoC e **iniciar y cambiar
juegos desde el teléfono** (con una notificación con portada).

Detalles de este entorno:

- RPI (12801 en forks más nuevos, 12800 en el clásico) **solo
  responde con la app Remote Package Installer abierta en la
  consola**. Con el payload activo **no necesita abrirse
  manualmente**: solo necesita estar instalada, y HEN Companion
  la abre solo al instalar un `.pkg` (probado en hardware real,
  sin tocar la PS4). Sin el payload, el RPI debe estar ya
  abierto; si no, la instalación recurre a FTP, y la pantalla
  lo indica. No se inicia por sí sola con GoldHEN. La app
  prueba ambos puertos y usa el que responda.
- La foto de perfil de PSN **no es accesible por FTP** en esta
  consola con jailbreak (no se conecta a PSN y no permite
  cambiar la foto): la app muestra la inicial en un círculo o
  una foto manual. Es una limitación del entorno, no un
  error de la app.
- Un payload es código que se ejecuta en la consola: como cualquier
  homebrew, un error puede congelar o reiniciar la PS4. Vive solo
  en memoria y no escribe nada en el sistema, así que no puede
  dejarla "brick", y solo se ejecuta con tu consentimiento explícito
  por versión.

### Matriz firmware × jailbreak (estado v0.19.2)

Leyenda: 🟢 probado en una consola real · 🟡 probable, en espera de una prueba · 🔴 no probado / experimental · ⚪ futuro

| Firmware | Jailbreak | Estado |
|---|---|---|
| 14.04 | GoldHEN | 🟢 **Probado por la comunidad** (canal PSXP, video de presentación el 2026-12-22: [Controle seu PS4 Desbloqueado pelo Celular!](https://youtu.be/VzMbqaU_VSs), en portugués) |
| 13.52 | GoldHEN v2.4b18.12 (FTP v2.2) | 🟢 **Probado** en una consola real (app v0.18.0 + payload hasta 0.5.4; iniciar y cambiar juegos desde el teléfono validado) |
| 13.02 | GoldHEN v2.4b18.2 | 🟢 **Probado por la comunidad** (PS4 Slim; todas las funciones operativas, informe de usuario el 2026-12-19) |
| 12.50 | GoldHEN | 🟢 **Probado por la comunidad**: PS4 Slim; el error que cerraba al seleccionar un `.pkg` fue **corregido y confirmado en una nueva prueba** por quien lo reportó (2026-12-23) |
| 9.00 | GoldHEN | 🟡 **Parcial**: la app se conecta, pero hay 1 informe de que la pantalla de capturas se queda cargando (ver errores conocidos más abajo); corrección intentada en v0.18.1, **en espera de nueva prueba** en 9.00 |
| 13.52 | nexHEN | 🟡 Probable (mismos puertos FTP 2121/BinLoader 9090/RPI 12801/12800), **no probado** |
| Otros | GoldHEN/nexHEN/otros | 🔴 Experimental; los banners desconocidos van al diagnóstico compartible |
| PS5 | etaHEN | ⚪ Futuro, solo después de que la PS4 esté sólida |

**🟢 Probado:** PS4 FAT · firmware 13.52 · GoldHEN v2.4b18.12 · Galaxy M23 5G · Wi-Fi doméstico. **Por la comunidad:** firmware 14.04 (PSXP, en video) · PS4 Slim · firmware 13.02 · GoldHEN v2.4b18.2 (todas las funciones operativas).

**🟡/🔴 Pruebas de la comunidad pendientes:** otros firmwares (incluida la nueva prueba de v0.18.1 en 9.00) · nexHEN · PS4 Pro · otros teléfonos y versiones de Android · otras versiones de GoldHEN.

**🐛 Errores conocidos (corrección intentada en v0.18.1, en espera de nueva prueba):**

- **Firmware 9.00: pantalla de capturas atascada cargando:** 1 informe de usuario (2026-12-19) de que la galería se queda cargando al conectar, sin informe técnico. v0.18.1 cierra las rutas de carga infinita (límites de tiempo, lista parcial, error visible con reintento), pero esto **aún no está confirmado** en 9.00: **en espera de nueva prueba**. Si estás en 9.00, prueba v0.18.1 y cuéntanos en un [issue](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose) con el informe técnico de la app.

- ~~**Firmware 12.50: la app se cierra al seleccionar un `.pkg`**~~ ✅ **Corregido y confirmado:** quien lo reportó (PS4 Slim, GoldHEN v2.4b19: [issue #1](https://github.com/iPedriNNz/Hen-Companion/issues/1)) volvió a probarlo el 2026-12-23 y confirmó que está corregido, copiando el `.pkg` sin activar RPI en la PS4.

¿Lo probaste en alguno de estos? Cuéntanos en un [issue de compatibilidad](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose): así un elemento pasa de pendiente a probado, sin adivinar.

### Probado por la comunidad

Informes de usuarios en consolas reales, con crédito a quien probó:

- ✅ **PSXP**: firmware **14.04**: probó y presentó la app en video ([Controle seu PS4 Desbloqueado pelo Celular!](https://youtu.be/VzMbqaU_VSs), 2026-12-22).
- ✅ **u/Outside_Salt_9372**: PS4 Slim, firmware **13.02**, GoldHEN v2.4b18.2: todo funciona perfectamente; él también confirmó las notificaciones de instalación de v0.18.5.
- ✅ **u/Top_Ability_8252**: firmware **13.52**: funciona perfectamente.
- ✅ **u/NirmalAndy23**: PS4 Slim, firmware **12.50**, GoldHEN v2.4b19: volvió a probarlo el 2026-12-23 y confirmó que el error que cerraba al seleccionar un `.pkg` está corregido ([issue #1](https://github.com/iPedriNNz/Hen-Companion/issues/1)).
- ⚠️ **u/euphorinc**: firmware **9.00**: pantalla de capturas que se queda cargando; corrección intentada en v0.18.1, **en espera de nueva prueba**.

## Compatibilidad y elementos pendientes (no probados / experimentales)

- **Otros firmwares de PS4** además de 14.04, 13.52 y 13.02 (comunidad): no probados. El payload
  usa llamadas que pueden variar según el firmware; el estándar es responder
  "no lo sé" (campo vacío/`-1`) en lugar de fallar, y
  tratar todo lo que esté fuera de 13.52 como experimental hasta que la
  comunidad lo confirme.
- **nexHEN en 13.52**: probable, dados los mismos puertos
  (2121/9090/12801/12800), no probado. Otros jailbreaks/banners
  desconocidos: experimentales, identificados por el banner de FTP y registrados
  en los diagnósticos.
- **PS4 Pro** y **otros teléfonos
  Android/versiones de Android**: no probados. Requiere Android 8.0+
  (minSdk 26).
- **PS5 con etaHEN** (FTP 1337): soporte futuro y experimental,
  solo después de que la PS4 esté sólida; nada implementado ni probado.
- **Lecturas de hardware pendientes**:
  - RAM y CPU: investigadas (una lectura real es probable); entrarán como
    **opcionales y desactivadas por defecto**, solo se mostrarán si
    el usuario las activa: aún no implementadas/validadas.
  - VRAM: fuera, sin API pública conocida: sin números inventados.
  - Ventilador/cooler: sin API estable; la pantalla muestra "no disponible en
    este firmware" en lugar de un número adivinado.
  - Versión de GoldHEN: no expuesta por la consola (el banner v2.2
    pertenece al servidor FTP); solo aparece si una fuente de solo lectura
    la proporciona o si el usuario la ingresa (etiquetada como
    proporcionada por el usuario).
  - El nombre/foto de perfil por FTP no siempre son accesibles (la
    foto de PSN es el caso conocido); inicial/foto manual es el
    camino honesto.
- **Fuera del alcance actual** (prioridades futuras registradas, sin
  fecha prometida): ~~instalar `.pkg` directamente mediante RPI~~ ✅ hecho
  en v0.18.7 (ambos puertos, 12801/12800, confirmado en una consola
  real), y ~~una notificación de instalación finalizada~~ ✅ hecho
  en v0.18.5; desinstalar un juego de forma remota, bien al final;
  conectarse desde fuera de casa mediante VPN, por último;
  ~~una pestaña Acerca de con un enlace a GitHub~~ ✅ hecho en v0.18.6.

## Compilación

Sin Gradle: una compilación manual con `aapt2 + javac + d8 + zipalign +
apksigner`. Requiere OpenJDK 17 y el SDK de Android (platform 34,
build-tools 34.0.0).

```bash
ANDROID_HOME=~/android-sdk ./build.sh
# produce hen-companion-v0.19.2.apk
```

El payload integrado vive en
`app/src/main/assets/hen-companion-payload.elf` (fuente en
`payload/`, toolchain y protocolo en `payload/README.md`).
Sin ese archivo, la app se compila y funciona igual, solo que sin
el payload, y la pantalla dice que no está incluido en esa
versión, en lugar de fingir.

El APK se firma con `debug.keystore` (generado en la primera
compilación si no existe). **Mantén esa clave segura y nunca la publiques**:
las actualizaciones instaladas encima necesitan la misma firma, y
quien tenga la clave firma como tú.

## Estructura del proyecto

```
app/src/main/java/br/com/ps4companion/poc/
├── MainActivity.java    # interfaz (pestañas) y lógica de la app
├── PayloadClient.java   # cliente del payload opcional (9023, BinLoader)
├── FtpClient.java       # cliente FTP mínimo (PASV, LIST, RETR, STOR)
├── HenDetector.java     # detección de jailbreak a partir del banner de FTP
├── TrophyReader.java    # lee trophy_local.db + diagnósticos
├── TrophyData.java      # modelo/interpretación de trofeos
├── PlaytimeStore.java   # sesiones de tiempo de juego monitoreado
├── PlaytimeNotifier.java# notificaciones de sesión/juego
├── AppDbReader.java     # lee app.db (nombres/categorías)
├── SfoParser.java       # parser de param.sfo
├── ActionLog.java       # registro de acciones (fecha/hora + resultado)
├── ErrorLog.java        # últimos errores para diagnósticos
├── VideoStreamServer.java # streaming local de video para capturas
├── ShareProvider.java   # comparte la imagen de la biblioteca
└── HenWidgetProvider.java # widget de la pantalla inicial de Android
app/src/main/res/        # icono, widget y cadenas en 12 idiomas (values, values-pt, values-en, values-es, values-pl, values-ru, values-ar, values-it, values-fr, values-zh, values-ja, values-ko, values-de)
app/src/main/assets/     # hen-companion-payload.elf (payload opcional)
payload/                 # fuente abierta del payload (main.c, Makefile, README)
build.sh                 # compilación manual, sin Gradle
```

## Estándares acordados y por qué se tomaron estas decisiones

Estas reglas se acordaron durante el desarrollo y se aplican a cualquier
versión futura. No son una cuestión de gusto: cada una surgió de un
problema real o de un riesgo concreto.

### El consentimiento del payload nunca se hereda

Cada versión del payload pide una **aceptación nueva, clara y específica**,
con un aviso de lo que hace y una opción real de rechazarla.
La aceptación de una versión anterior no cuenta, ni siquiera la
aceptación dada cuando la función todavía era solo una idea.

Regla permanente: **el consentimiento ante un riesgo nunca se hereda entre
versiones**: un riesgo nuevo pide su propia aceptación, siempre.

### Payload opcional, con un «No, solo la aplicación» real

Rechazarlo guarda el rechazo: la aplicación nunca lo envía, nunca vuelve a
preguntar en cada conexión y todo lo demás funciona igual. Solo se vuelve a
activar en *Sistema → Payload*, pasando de nuevo por el aviso completo. Y el
consentimiento dado no significa que el payload esté en ejecución: la
aplicación comprueba si realmente se activó y ofrece el botón
**Reenviar payload** cuando está permitido pero no activo, con un estado
visible y un registro en el historial.

### Nunca inventar un número ni un dato

Temperatura, espacio, tiempo de juego, versión del desbloqueo: sin una
lectura real, la pantalla dice «no disponible»/«no verificado», nunca un
número adivinado. Dos casos clásicos:

- El banner «GoldHEN FTP server v2.2» es la versión del **servidor FTP**,
  no del desbloqueo; la versión de GoldHEN no la expone la consola y solo
  aparece si una fuente real la proporciona o si el usuario la introduce
  (etiquetada como proporcionada por el usuario).
- Un ventilador sin una API estable y la VRAM sin una API pública quedan
  fuera de la pantalla, con el motivo, en lugar de un porcentaje inventado.

Lo mismo ocurre con el éxito: iniciar un juego solo es «iniciado» cuando la
consola lo confirma mediante «jugando ahora»; un tiempo de espera agotado al
enviar el payload no es un veredicto si responde después; una buena caché
nunca se borra por una lectura que falló a mitad de camino.

### Un registro de acciones para todo

Toda acción relevante —iniciar/cambiar un juego, instalar, enviar el
payload, descargar/compartir, actualizar, conectar, confirmar una acción
destructiva— entra en el registro con fecha/hora y resultado, y el registro
entra en el informe técnico. Por qué: para ahorrar tiempo de diagnóstico.
Cuando algo falla en la consola de alguien, el registro cuenta la historia
sin depender de la memoria de quien lo probó.

### Concurrencia siempre limitada, con respuesta visible

Nada de docenas de conexiones FTP a la vez (eso ya rompió listados y congeló
el FTP de la consola en pruebas reales): un límite de concurrencia, una cola
secuencial donde importa y **siempre** un estado visible: en cola, cargando,
paso X de Y, terminado, parcial o fallido con un motivo. Un «Actualizando…»
eterno es un error, no un estado.

### Prioridad de la cola en segundo plano

Al conectarse, la actualización en segundo plano sigue la prioridad
acordada: **1) biblioteca + trofeos, 2) mods/plugins/cheats, 3) galería al
final** (lo más pesado). Cada paso tiene un progreso visible y un límite de
espera, y la cola se pausa mientras el usuario usa FTP, video, instalación
o la prueba de velocidad.

### Primero la caché, actualización en segundo plano

Al abrir la aplicación o una pantalla se muestra la caché local de
inmediato, antes de cualquier red; la actualización se ejecuta detrás, solo
obtiene lo que cambió (comprobando tamaño/fecha) y aplica el resultado al
terminar. Una caché reciente no se vuelve a leer sin necesidad al volver del
segundo plano. La galería conserva solo una lista/metadatos ligeros; las
miniaturas son bajo demanda con una caché ligera. Una lectura parcial nunca
hace retroceder lo que ya estaba bien.

### Notificaciones activadas por defecto, con un interruptor para toda la notificación

Las notificaciones de juego iniciado (con portada y su propio icono), de
sobrecalentamiento y otras alertas vienen **activadas por defecto**, y quien
quiera las desactiva: el interruptor controla toda la notificación, no solo
la imagen. El éxito reemplaza la notificación de error anterior de la misma
solicitud, en lenguaje sencillo, sin código sin procesar (los códigos van al
registro/informe).

### Versión final sin detalles técnicos ni texto sin procesar

Las pantallas del usuario hablan el lenguaje del usuario: sin códigos de
error, rutas internas ni texto de prueba en la interfaz. Todo el detalle
técnico se centraliza en un **único botón de informe** (copiar/compartir),
con validación reciente de lo que se hizo: el informe no copia «todavía sin
datos» para algo nunca abierto sin intentar leerlo primero. Esa es la
diferencia entre una herramienta de desarrollo y un producto.

### Interfaz oscura moderna, sin texto superpuesto ni cortado

Una interfaz oscura y moderna (azul eléctrico estilo PS5, PS4 minimalista,
Vice Neon y Grafito neón), iconos minimalistas, etiquetas en una **sola línea**: la
navegación que rompía «Bibli-oteca» («Biblioteca» en portugués) fue rechazada
en las pruebas y corregida. Un botón con una altura fija que corta la segunda
línea de la etiqueta tampoco pasa. Antes de entregar una pantalla: comprobar
anchos estrechos, texto largo y estados vacío/cargando/error.

### Idiomas desde el teléfono, con cambio manual

12 idiomas con paridad de cadenas: portugués (pt), inglés (en),
español (es), polaco (pl), ruso (ru), árabe (ar, con diseño
RTL), italiano (it), francés (fr), chino (zh), japonés (ja),
coreano (ko) y alemán (de). La traducción alemana se hizo con
ayuda de IA, sin revisión nativa, como las demás lenguas nuevas. Al abrirla por primera vez, la aplicación usa el
idioma del teléfono si es compatible; los idiomas no compatibles
pasan al inglés. Al actualizar estando en otro idioma, cambia
automáticamente al idioma detectado del teléfono. El cambio
manual está en Ajustes (selector con los 12 idiomas), con efecto
inmediato y sin desconectarse de la consola. Las notas de
actualización se muestran en el idioma actual de la app.

### Nombre del paquete conservado para actualizaciones en el lugar

La aplicación empezó como «PS4 Companion» y se convirtió en **HEN Companion**,
pero el nombre del paquete de Android permanece deliberadamente como
`br.com.ps4companion.poc`: así una versión nueva se actualiza sobre la
instalada, sin perder la IP guardada, el perfil, los favoritos y la caché,
junto con la misma firma. Cambiar el paquete sería una instalación nueva, no
una actualización.

### `debug.keystore` queda fuera de GitHub

La clave que firma la aplicación permanece solo con el desarrollador, fuera
del repositorio (está en `.gitignore`). Quien posee la clave firma
actualizaciones como si fuera el proyecto; publicar la clave es entregar la
identidad de la aplicación.

### Sin alojar/enlazar juegos ni binarios de terceros

El proyecto gestiona la propia consola del usuario: no distribuye, aloja ni
enlaza juegos, no descarga mods/cheats de internet (solo enumera lo que ya
está en la consola) y no incorpora ningún binario de terceros sin licencia.
El único binario incorporado es nuestro propio payload, con su código fuente
abierto junto a él para que cualquiera pueda compilarlo y verificarlo.

### Sin abrir FTP a internet; fuera de casa solo mediante VPN

El FTP de GoldHEN no tiene contraseña: exponer 2121/9090/12801/12800/9023 a
internet es entregar la consola. La aplicación es para la red local.
Conectarse desde fuera de casa, cuando exista, es mediante una **VPN a la red
doméstica** (por ejemplo, Tailscale en un dispositivo siempre encendido): la
PS4 no tiene SSH y la redirección de puertos del router está descartada.

### El proyecto oficial no acepta PR/commits: los forks son bienvenidos

El repositorio oficial no acepta pull requests ni commits de terceros:
**solo el mantenedor hace commits y publica la versión oficial del APK**.
Esto no es cerrar el acceso, es seguridad: esta aplicación se comunica con
las PS4 de las personas y envía un **payload que se ejecuta dentro de la
consola**. Si el código de un desconocido entrara sin una auditoría completa,
un fragmento malicioso oculto en un PR podría ejecutarse en la consola de
todos los que confían en el proyecto, y revisar el código de otras personas
línea por línea, para siempre, no es viable para un proyecto de una sola
persona. Preferimos perseguir el error nosotros mismos y mantener el código
seguro: **todo lo que entra está escrito o respaldado por el mantenedor**, y
la cadena de confianza (consentimiento del payload, firma del APK, versión)
permanece en un solo par de manos.

Esto no cierra el proyecto: la licencia es **MIT** y los **forks son
bienvenidos**: toma el código, adáptalo, publica el tuyo, incluida una tienda
o herramienta que se comunique con el Companion. Solo no los confundas: **un
APK de un fork o de un sitio de terceros no es el oficial**: el oficial está
solo en [las versiones de este repositorio](https://github.com/iPedriNNz/Hen-Companion/releases/latest),
siempre firmado con la misma clave. Los issues e informes con el informe
técnico de la aplicación ayudan mucho; la corrección llega de la mano del
mantenedor.

### Es posible que el avatar de PSN no sea accesible, y no pasa nada

En una consola desbloqueada sin conexión a PSN, la foto de perfil puede
existir en la pantalla del sistema pero no ser accesible mediante FTP, y
tampoco se puede cambiar en la consola. El camino honesto es una inicial en
un círculo o una foto manual en la aplicación, con este aviso aquí para que
nadie abra un issue pensando que es un error. La foto de otro usuario nunca
se usa como si fuera tuya, y un marcador vacío no se muestra como una foto.

### RAM/CPU opcional y desactivado por defecto; VRAM fuera

La lectura de RAM/CPU se investigó (real, probablemente) y la decisión es:
entra como **opcional y desactivada por defecto**, y solo aparece si el
usuario la activa en Ajustes: no es tan importante como la temperatura para
ponerla frente a todos. La VRAM queda fuera sin una API pública, y la CPU por
núcleo también, por ahora. Orden acordado: terminar el inicio e instalación
de juegos, publicar y luego RAM/CPU como la guinda del pastel.

### Actualizaciones mediante versiones de GitHub, solo al tocar

Desde v0.18.1: la aplicación comprueba la última versión en el GitHub oficial
(una vez al abrirla, además de un botón en Más), compara la versión, descarga
el APK solo de la versión oficial, verifica el tamaño y SHA-256, y ofrece
instalarlo encima (misma firma, sin pérdida de datos): **nunca sin que el
usuario toque actualizar**.

### PS5 solo después de que la PS4 sea sólida

El soporte para PS5 (etaHEN) es un deseo registrado, como experimental, y
solo después de que la PS4 sea sólida en una consola real. Sin prometer una
compatibilidad que no se ha probado.

## Hoja de ruta

Sin promesas de fechas, en el orden de prioridad del proyecto:

1. 🔔 ~~**Notificación de instalación terminada**~~ ✅ hecho en v0.18.5
   (progreso, finalización y error, con nombre y portada) y
   ~~**instalación directa de `.pkg` mediante RPI**~~ ✅ hecho en v0.18.7
   (ambos puertos 12801/12800, confirmado en una consola real; progreso real
   y reconciliación del observador en v0.18.8).
2. 🌡️ ~~**Temperatura en °C/°F**~~ ✅ hecho en v0.18.6 (°F por
   defecto en inglés, cambio manual en Ajustes) y
   ~~**pestaña Acerca de**~~ ✅ hecho en v0.18.6 (firma, GitHub,
   informar un error/compatibilidad, MIT + transparencia sobre IA).
3. 📊 **RAM/CPU opcional** (desactivado por defecto, solo lecturas reales).
4. 🗑️ **Desinstalación remota de juegos**: casi al final, con
   confirmaciones reforzadas.
5. 🌐 **Conectarse desde fuera de casa mediante VPN** en la red doméstica:
   al final, y nunca exponiendo la consola a internet.
6. ⚪ **PS5 experimental (etaHEN)**: solo después de que la PS4 sea sólida.

## ¿Lo probaste en tu consola? ¿Encontraste un error?

Usa [Issues](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose): hay un formulario listo para cada caso:

- **Compatibilidad**: ¿lo probaste en un firmware, modelo o desbloqueo diferente? Cuéntanos qué funcionó (y qué no): modelo de PS4, firmware, desbloqueo y versión, versión de la aplicación, teléfono/Android. Eso es lo que mueve un elemento de pendiente a probado en la matriz anterior.
- **Error**: describe lo que ocurrió y lo que esperabas, y **pega el informe técnico de la aplicación** (botón de informe en la pantalla Sistema; oculta tu IP y no lleva nombre de usuario). Sin el informe, diagnosticar es adivinar; con él, podemos ir directo al punto.

El proyecto oficial no acepta pull requests ni commits de terceros (el porqué está en los estándares anteriores), así que un issue bien informado es tu forma de contribuir: el mantenedor aplica la corrección.

## Permisos de la aplicación y por qué

Todos vinculados a trabajar en tu red y a opciones que activas tú mismo:

| Permiso | Por qué |
|---|---|
| Internet | Comunicarse con la PS4 en la red local (FTP, instalador remoto, payload) y medir la velocidad de internet del teléfono cuando tocas Medir. No hay servidor del proyecto: nada sale de tu casa más allá de esa prueba que activas tú mismo. |
| Estado de red / Wi-Fi | Saber si el teléfono está en Wi-Fi y encontrar la consola en la red local. |
| Notificaciones | Alertas de juego iniciado/cambiado, instalación y sobrecalentamiento: activadas por defecto, desactivables en los ajustes de la aplicación. |
| Segundo plano (servicio en primer plano) | Solo si activas «mantener en segundo plano» en ajustes (**desactivado por defecto**): una notificación visible con un botón Desactivar mientras la aplicación supervisa el juego/la temperatura. Desactívalo y se detiene. |
| Instalar paquetes | Solo se solicita, con una explicación, cuando tocas para instalar una actualización descargada de la versión oficial de GitHub. El instalador de Android hace la confirmación final; nada se instala por sí solo. |

Sin cuenta, sin rastreo, sin anuncios. El payload opcional solo se ejecuta con tu consentimiento explícito, por versión.

## Transparencia: desarrollo asistido por IA

Este proyecto se desarrolló con ayuda de inteligencia artificial para la generación y el mantenimiento del código: el mantenedor define lo que hace la aplicación, prueba en hardware real y decide qué entra, y la IA ayuda a escribir, revisar y corregir el código. Esto se indica aquí por transparencia: el código es abierto, cualquiera puede leerlo, auditarlo y decidir por sí mismo. Úsalo si quieres; si prefieres no usar código asistido por IA, también está bien, sin resentimientos.

## Licencia

MIT: consulta [LICENSE](LICENSE). En la práctica: puedes usarlo, copiarlo,
modificarlo, distribuirlo e incluso usarlo comercialmente, siempre que el
aviso de derechos de autor y la licencia acompañen a las copias; sin garantía
de ningún tipo. Los forks son bienvenidos y se fomentan: lo que el proyecto
oficial no acepta son PR/commits de terceros (consulta los estándares
anteriores): la versión oficial del APK es solo la que el mantenedor publica
aquí.
