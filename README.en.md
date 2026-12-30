English | [Português](README.md) | [Español](README.es.md)

# HEN Companion

<p align="center"><img src="docs/mascote-hen.png" alt="HEN Companion mascot" width="220"></p>

![Release](https://img.shields.io/github/v/release/iPedriNNz/Hen-Companion?style=for-the-badge&color=25D366&label=Release)
![Downloads](https://img.shields.io/github/downloads/iPedriNNz/Hen-Companion/total?style=for-the-badge&color=387EF5&label=Downloads)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![GoldHEN](https://img.shields.io/badge/PS4-GoldHEN-F5C518?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-blue?style=for-the-badge)
![Languages](https://img.shields.io/badge/Languages-pt%20%7C%20en%20%7C%20es%20%7C%20pl%20%7C%20ru%20%7C%20ar%20%7C%20it%20%7C%20fr%20%7C%20zh%20%7C%20ja%20%7C%20ko%20%7C%20de-9B59B6?style=for-the-badge)
![Visitors](https://komarev.com/ghpvc/?username=iPedriNNz-Hen-Companion&label=Visitors&color=FF6B35&style=for-the-badge)

An open-source Android app to manage **your own jailbroken
PlayStation 4 (GoldHEN)** from your phone, entirely over your
home local network — no server, no account, and nothing
permanently installed on the console.

The only program that may run on the PS4 is an **optional,
open-source payload of our own**, which lives only in the
console's memory (power off and it's gone) and is only sent with
your explicit consent — see
[Agreed standards and why these decisions were made](#agreed-standards-and-why-these-decisions-were-made).

> A tool for the user's own console. HEN Companion does not
> distribute, host, or link to games or any copyrighted content,
> and it does not embed third-party binaries.

**State described in this README: v0.19.2** (versionCode 70,
payload 0.5.4, payload unchanged). Launching and switching games

> **v0.19.2:** RPI now opens by itself when installing a `.pkg`
> if it is installed and the payload is active (without the
> payload: RPI already open, or FTP), a sequential queue for
> several `.pkg` files, mods/plugins/cheats grouped by installed
> game with search that doesn't freeze and loading that shows
> step and count, the PowerPyx trophy guide without 404 errors
> plus a game map, a 3-step first-run guide, Help for known
> errors, a home-screen widget, temperature history with average
> and peak, a patch-finished notification, open apps reported as
> "Open now" (not as a game), a persistent notification that
> survives clearing the others, automatic reconnection with an
> honest disconnected state, an empty library read no longer
> wiping the cache, trophies per user with ID detection,
> date/time in the phone's time zone and a warning when the
> trophy database is outdated (with how to update it), 12
> languages in the picker (Arabic with RTL, German new), a Graphite neon
> theme, a general visual cleanup with no walls of text or
> jargon, long-press to favorite, a report that doesn't freeze,
> and update notes in the app's language. No Wake-on-LAN: rest
> mode kills the payload, so resending is manual and confirmed
> only, always probing first whether it already answers.
> Payload 0.5.4 unchanged, installs over v0.19.1.
>
> **v0.19.1:** new Polish language and phone-language detection with English fallback (an unsupported language no longer falls back to Portuguese; updating while stuck in another language switches automatically to the detected phone language), new trophies show up and notify (database plus its `-wal` companion file, 1-minute watcher), install watcher fixed after deleting a game, multi-select captures, mods/cheats hide system items by default, session temperature graph, temperature notification that clears itself when it cools down, a one-time prompt recommending background mode + unrestricted battery (a button for each, plus a decline option), cleaner Home (tap photo/name to edit), visible FTP queue, warning on sensitive FTP folders, confirmation before resending/disabling the payload, scroll indicator, and fields with no real value hide from the screen. Payload 0.5.4 unchanged, installs over v0.19.0.
>
> **v0.18.8:** RPI install progress fixed — RPI answers its numbers in **hexadecimal** and the app kept reading zero: the progress bar spun forever and completion came out ambiguous. Progress is now real (and logged), **one install means one notification and one Home card** (RPI and watcher reconciled, no duplicates and no "check the TV" — it's the PS4), the library refreshes within seconds of completion, and the background notification no longer gets stuck on "Waiting for connection" or with a ghost cover. HC icon in a **Vice Neon** style: cyan H, slightly smaller orange C. Payload 0.5.4 unchanged.
>
> **v0.18.7:** direct RPI install on **both ports** — **12801** (newer Remote Package Installer forks) and **12800** (classic flatz RPI): the app probes both, uses whichever answers to install and track progress, and logs the port (log, System and technical report); FTP fallback only when neither answers. RPI also counts as an **app** (not a game) in the library and notifications, and tapping the **"now playing"** notification (and the background overheating alert) now opens the app. Payload 0.5.4 unchanged.
>
> **v0.18.6:** an **About** tab under More (maintainer signature, GitHub, report a bug/compatibility, check for updates, MIT license and AI transparency); the update dialog now shows **what changed in the new version** before downloading (official changelog, loaded without blocking the flow — if it cannot load, it says so and everything continues as usual); temperature in **°C/°F** — °F by default when the app is in English, manual switch in Settings applying to Home, System, notifications, the overheating threshold and the report. Payload 0.5.4 unchanged.
>
> **v0.18.5:** background mode no longer stuck on "Waiting for connection" while the app is connected (probe separated from the library check, shared connected state, no competing background FTP); installs tracked in **real time** (~7 s while active) — library appearance or stopped growth closes the progress and posts completion with name and cover; **errors always notify** (timeout, 15 min cap, vanished folder, failed read) with name and reason; closing/reopening reconciles instead of reviving a finished install; manual library refresh notifies like the automatic one; small/homebrew titles without a readable name are notified by code instead of vanishing, the library refreshes itself when an install completes, and uninstalling/reinstalling the same title notifies again (watcher baseline pruned when the folder vanishes; dedupe cleared on removal). Payload 0.5.4 unchanged.

from the phone were validated on a real console in v0.18.0;
v0.18.1 brings defensive fixes for the two known bugs below
(**awaiting retest** on the reporters' firmwares), an optional
keep-in-background mode (off by default) and update checking
against the official GitHub release. v0.18.2 adds transfer
notifications in the Android notification area: progress and
completion/failure for installs and downloads **started by the
app** (.pkg via RPI with task progress when RPI reports it, .pkg
via FTP with %/MB/speed, captures, files and save backups
downloaded to the phone). With the app open and connected, it
also detects an install/download started directly on the console
(new folder under `/user/app` or `/user/patch`) and tracks it by
observed on-disk size — a labeled estimate with no official %,
because the PS4 exposes neither the total nor a task API; an
install done while the app is closed raises no notification.
The update check no longer depends on the GitHub API limit
(HTTP 403), the "playing for" session survives the app being
killed by the system, and Settings offer unrestricted battery
use for background mode. v0.18.3 syncs the library
automatically: with the app open and connected, a light check
at the interval set in Settings (off/1/2/5/10 min, default
1 min; library only, no captures/mods/trophies scan) detects a
newly installed title on the console and notifies with name and
cover (once per title, telling games from apps: "New game
installed" / "New app installed"); the baseline also stores
each title's version, so a patch installed over a patch raises
"Game updated: v1.05 → v1.06" (or "App updated"); with background mode on, the check runs
at the same interval even with the app minimized. The known-titles baseline is stored on the
phone, so the first sync raises no spam and a game installed
while the app was closed shows up as new on the next read. On open/connect, the app checks for an update before sending
the payload and asks whether to update or continue; before
downloading/installing an update it cleanly closes the PS4
connections (FTP QUIT, watcher/polling stopped) so no ghost
session is left on the GoldHEN FTP server, and connecting on
open retries with backoff and auto-rediscovers if the saved IP
does not answer. The
technical report now includes phone model, Android version,
battery state and background mode state.
See [CHANGELOG.md](CHANGELOG.md).

## Download

[![Download the APK](https://img.shields.io/badge/%E2%AC%87%EF%B8%8F_Download_the_APK-Latest_release-25D366?style=for-the-badge)](https://github.com/iPedriNNz/Hen-Companion/releases/latest)

The official APK is on the [latest release](https://github.com/iPedriNNz/Hen-Companion/releases/latest) — download `hen-companion-v*.apk`, install it on Android (8.0+), and connect to your GoldHEN PS4 on the same home Wi-Fi. All versions are under [Releases](https://github.com/iPedriNNz/Hen-Companion/releases). **Download only from here**: an APK from a fork or another site is not the official one.

> 🛠️ **Hit a problem? Send the technical report with it.**
> In the app, tap the **Technical report** button (profile card
> on the home screen), copy the text it generates, and paste it
> into your [issue](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose).
> It already masks your IP and carries no username — and it is
> what shows firmware, jailbreak, payload, services, and the log
> of what happened, without you explaining everything by hand. A
> problem reported without the report almost always comes back
> with: “send the report, please”.

## Screenshots

<p>
  <img src="docs/screenshots/inicio.jpg" width="240" alt="Home screen">
  <img src="docs/screenshots/biblioteca.jpg" width="240" alt="Game library">
  <img src="docs/screenshots/trofeus.jpg" width="240" alt="Trophies">
</p>
<p>
  <img src="docs/screenshots/sistema.jpg" width="240" alt="System and temperature">
  <img src="docs/screenshots/notificacao.jpg" width="240" alt="Game launched notification">
  <img src="docs/screenshots/instalar.jpg" width="240" alt="Install .pkg and payload">
</p>
<p>
  <img src="docs/screenshots/mods.jpg" width="240" alt="Mods, plugins and cheats">
  <img src="docs/screenshots/capturas.jpg" width="240" alt="PS4 captures">
</p>

## Who it is for

For anyone with a GoldHEN PS4 at home who wants, from the couch
or another room: to see the library with cover art, launch or
switch games without picking up the controller, track trophies,
download captures and saves, install `.pkg` files from the phone,
and check the console temperature — without depending on anyone's
server and without exposing the console to the internet.

## What it is for, in practice

- 🎮 **Launch and switch games remotely** — the controller is far
  away, you are in the bathroom, bedroom, or kitchen, the kid
  asked to switch games, and nobody wants to get up and walk to
  the console? Open the app, tap the game, done: it launches (or
  switches, closing the current one with confirmation) without
  touching the controller and with no OK on the TV. Cover-art
  notification when it confirms.
- 👀 **“Now playing”** — the home screen shows which game is open
  on the console right now and for how long, with a notification
  when it launches/switches. It just did not make the screenshots
  above — but it is right there on the home screen.
- 📚 **Library** — every installed game and app with cover, name,
  size, favorites, and search, right on your phone. See trophies
  and play time per game, back up saves, and generate an image of
  your library to share.
- 📸 **Captures** — the photos and videos you took on the PS4,
  right on your phone: watch, download, and **share the image or
  video** to WhatsApp/social media with no USB stick, no cable,
  and no pulling the console's drive.
- 🏆 **Trophies** — what you earned, what is missing, latest
  achievements, and per-game progress, without opening the
  profile on the console.
- 📦 **Install `.pkg` from the phone** — pick the file on your
  phone and send it to install on the PS4, no copying to a USB
  stick.
- 🗂️ **FTP files** — manage the console's files from your phone:
  browse folders, download, upload, create folders, rename, and
  delete (with confirmation and critical areas blocked). The
  PS4's file manager in your hand.
- 🧩 **Mods, plugins, and cheats** — see what is already installed
  on the console, grouped by game, and **enable/disable** each one
  from your phone, with confirmation — no digging through console
  menus.
- 🌡️ **System** — console temperature, free space, service
  status, and an alert if it gets too hot.
- 🛠️ **Technical report** — one button gathers everything
  (firmware, jailbreak, payload, log) to copy and send along when
  something goes wrong.

## Features (v0.19.2)

- **Network discovery** — on opening, the app tells you on screen
  that it will look for the PS4 on the local network (inside your
  home only). When it finds a console, it stops searching right
  away and connects on its own; if two respond almost at the same
  time, it asks which one is yours. A manual IP is only a
  fallback. The Home screen shows connected/disconnected, the IP,
  and the time of the last update.
- **Library** — installed titles with cover art and real names
  (names resolved read-only over FTP: `app.db`, `param.sfo`,
  `param.json`), Games | Apps | All tabs, search, favorites,
  sorting, size (base + patch + DLC), and a game detail view with
  trophies, monitored playtime, and save backup. Cache first: the
  screen opens with what has already been read and updates only
  what changed in the background.
- **Launch and switch games from the phone** (with the optional
  payload active) — a launch button in the detail view and a
  shortcut on the cover. If another game is open, the button
  becomes "switch" (⇄): the confirmation names the current game
  and the new one and warns that unsaved progress will be lost;
  the payload closes the current game, waits for the console to
  confirm it closed, and only then launches the other one — no OK
  on the TV. If closing fails or the current game has changed,
  nothing is launched over it and the app explains in plain
  language. Success is only claimed when "now playing" confirms
  it, with a notification showing the cover art.
- **Trophies** — a local trophy database read over FTP,
  read-only, merging **all users** on the console (an achievement
  under any user counts, with the most recent date): totals by
  grade, percentage and missing trophies per game, a list with
  name/description/date, and a latest achievements section. The
  database is never sent back. Trophies can also be viewed
  **per user**, with ID detection, date/time in the **phone's
  time zone**, and a warning when the trophy database is
  outdated, explaining how to update it. The trophy guide opens
  on **PowerPyx** without hitting a 404, with a game map to find
  the right guide.
- **Captures** — photos and videos over FTP with thumbnails, game
  name, size, in-app playback (photo with zoom, progressive
  video), download, and sharing. Lightweight cached
  list/metadata; thumbnails on demand.
- **Install `.pkg`** — one or several at once, in a
  **sequential queue** naming each item, without touching the
  console. With the payload active, **the Remote Package
  Installer (RPI) only needs to be installed on the PS4**: HEN
  Companion opens RPI by itself when installing, you pick the
  `.pkg` on your phone, and the direct install runs with real
  progress and a completion notification — no need to open
  anything manually on the console. Without the payload, RPI
  must already be open on the console; if it isn't, the upload
  falls back to FTP (below), and the screen says so. The phone
  serves the file over local HTTP (with Range); don't close the
  app while it is serving. The app probes both RPI ports —
  **12801** (newer forks) and **12800** (classic flatz RPI) —
  and uses whichever answers, logging the port. If RPI isn't
  installed, is closed on both, or doesn't accept it: an
  explained on-screen fallback, sending over FTP to `/data/pkg`
  (to install later through GoldHEN's Package Installer). It also
  sends a `.bin`/`.elf` payload chosen by you to BinLoader, with
  confirmation first.
- **FTP files** — browse, search, sort, download with progress,
  upload from the phone, create folders, rename, and delete —
  deletion always with a confirmation naming the item; system
  areas get a stronger warning and critical folders are blocked.
- **Mods, plugins, and cheats** — lists only what is already on
  the console, grouped **by installed game** and matched by title
  ID, with search that doesn't freeze the screen and loading
  that shows the step and the count. Enable/disable (renaming to
  `.disabled`) asks for a confirmation recorded in the log.
  Nothing is downloaded from the internet.
- **Save backup** — per game or all of them, to the app's folder
  on the phone, with backup management.
- **Share your library** — a ready-to-share image with a cover
  grid, profile, and game count.
- **Profile** — display name and photo attempted over FTP across
  all users; if the console doesn't expose them (a PSN photo on a
  jailbroken console, for example), an initial in a circle or a
  manual photo/name — nothing made up.
- **System and temperature** — service status (FTP, RPI,
  BinLoader), free space, model, uptime and, with the payload
  active, CPU/SoC temperature at the top and in cards with a color
  range, a configurable overheating alert, **temperature
  history with session average and peak**, and the fan labeled
  as unavailable when there is no real reading. Temperature in
  **°C/°F**: °F by default when the app is in English, manual
  switch in More → Settings (applies to Home, System,
  notifications, the overheating threshold and the technical
  report).
- **Monitored playtime** — with the payload active, sessions and
  a "now playing" notification. It is the time monitored by the
  app since activation, not the game's total history; without
  the payload, nothing is estimated.
- **Speed test** — three separate measurements (phone internet,
  local network to the PS4, PS4 internet via the payload), only
  when you tap Measure, with the server shown beforehand.
- **Action log and technical report** — every relevant action
  (launch/switch game, install, payload, download/share, updates,
  connecting) is recorded with date/time and result. A single
  button gathers the full diagnostics to copy/share (no username,
  masked IP), asking for the GoldHEN version when it is not
  detectable — optional, but very much needed for diagnostics.
- **Themes and languages** — PS5 electric blue, minimalist PS4,
  Vice Neon, and **Graphite neon** themes; **12 languages** in
  the picker — Portuguese, English, Spanish, Polish, Russian,
  Arabic (with **RTL** layout), Italian, French, Chinese,
  Japanese, Korean, and German — following the phone's language
  (unsupported languages fall back to English), with manual
  switching and immediate effect (switching language/theme does
  not disconnect). Update notes also appear in the app's
  language.
- **First steps and Help** — on first launch, a **3-step** guide
  one step at a time, before any battery, notification, or
  payload prompt; the **Help** screen explains known errors
  (FTP off, RPI closed, payload not active) with steps and a
  direct button to fix them.
- **Home-screen widget** — an Android widget showing console
  state and the current game, without opening the app.
- **Notifications and reconnection** — a finished patch notifies
  just like an install; an open app is reported as **"Open
  now"**, without pretending it is a game; the persistent
  notification **survives clearing** the others; and
  **reconnection is automatic**, with an honest disconnected
  state when the console doesn't answer — no fake "connected".
- **Protected library** — an empty library read **does not wipe
  the good cache** already on the phone; and long-pressing a
  game in the library **favorites** it directly.
- **Visual cleanup** — screens reviewed with no walls of text
  or jargon, and a technical report that doesn't freeze the
  screen while generating.
- **No Wake-on-LAN** — on purpose: PS4 rest mode kills the
  payload, and sending it again on top can freeze the console.
  Waking from rest is not promised; resending the payload is
  always **manual and confirmed**, probing first whether it
  already answers — never on top, never automatic.

## With and without the payload (it is optional)

Worried about the payload? No problem: it is **truly optional**.
If you tap **“No, just the app”**, nothing is ever sent to the
console, and the app stays complete at everything the jailbreak's
own services already expose. The payload only comes in if you
accept it, with a clear notice, and acceptance covers only that
version.

| Feature | Without payload | With payload |
|---|:---:|:---:|
| Discover and connect to the PS4 | ✅ | ✅ |
| Library with covers, favorites, and search | ✅ | ✅ |
| Trophies and latest achievements | ✅ | ✅ |
| Captures (photo/video), download, and share | ✅ | ✅ |
| Install `.pkg` (RPI or FTP), sequential queue | ✅ | ✅ |
| Open RPI automatically when installing | ❌ (RPI already open or FTP) | ✅ |
| Widget, first steps, Help, and 12 languages | ✅ | ✅ |
| FTP files, mods/plugins/cheats | ✅ | ✅ |
| Save backups and share your library | ✅ | ✅ |
| Action log and technical report | ✅ | ✅ |
| Launch and switch games from the phone | ❌ | ✅ |
| CPU/SoC temperature and overheating alert | ❌ | ✅ |
| “Now playing” and monitored play time | ❌ | ✅ |
| Console/user name and free space via payload | ❌ | ✅ |
| PS4 internet speed | ❌ | ✅ |

> ⚠️ **Kernel panics can happen — and that is normal in the scene.**
> On a firmware/kernel different from the tested one (or another
> jailbreak version), the payload may call an address that moved
> and the console may freeze or shut down (kernel panic). That is
> a known risk of any homebrew/payload, not a sign the console
> broke: it lives only in memory, writes nothing to the system,
> and cannot “brick” it. Power it back on, jailbreak again, life
> goes on. If it happens to you on an untested firmware, tell us
> in a [compatibility issue](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose)
> with the technical report — that is how the tested matrix grows.

## How it works

The app talks directly to the services the jailbreak already
exposes on the local network. There is no project server, account,
or cloud: phone and console on the same home network.

| Service | Port | Use |
|---|---|---|
| GoldHEN FTP | 2121 | library, cover art, trophies, captures, profile, files, saves, `.pkg` upload |
| Remote Package Installer (RPI) | 12801 / 12800 | direct `.pkg` install (12801 = newer forks, 12800 = classic RPI; with the payload active RPI only needs to be installed — HEN Companion opens it by itself; without the payload, RPI already open or FTP) |
| GoldHEN BinLoader | 9090 | sending our own payload (with consent) and a user-chosen payload |
| HEN Companion payload | 9023 | open game, user, firmware, free space, temperature, console name, launch/switch game, console speed test |

Prerequisites: a PS4 with GoldHEN active and FTP turned on
(*Settings → GoldHEN → Servers*), phone and console on the same
network. The PS4's IP is under *Settings → Network → View
Connection Status* — and the app searches on its own before
asking.

> Security: GoldHEN's FTP has no password. Use it only on your
> home network and **never expose these ports to the internet**
> (no port forwarding on the router). Away from home, the agreed
> path is a VPN into the home network — see the standards below.

Our own payload (`payload/`, open source, same MIT license) runs
only in memory, listens only on the local network, and disappears
when the console is turned off: nothing is installed, nothing is
written to disk. Without it, everything FTP-based keeps working;
it enables "now playing", monitored playtime, temperature, the
username coming from the console, and launching/switching games.

## Hardware actually tested

Everything below was tested on the developer's real console and
phone, across versions up to v0.19.2. Whatever is not on this list
has not been tested — it is on the pending list.

| Item | Tested |
|---|---|
| Console | PS4 FAT |
| Firmware | 13.52 (`13.520.001`) |
| Jailbreak | GoldHEN v2.4b18.12; GoldHEN FTP server v2.2 (the FTP banner is **not** the jailbreak version) |
| Phone | Samsung Galaxy M23 5G (Android). The app requires Android 8.0+ (minSdk 26), but it was only tested on this device |
| Network | Home Wi-Fi. Real measurements: phone ~25 Mbps; local network to the PS4 ~26 Mbps / 13 ms; PS4 internet ~15 Mbps — the bottleneck is the console's Wi-Fi |

Validated on this hardware, among other things: network
discovery, FTP, library with real cover art and names, trophies,
photo and video captures, `.pkg` uploading, the payload
responding, CPU/SoC temperature, and **launching and switching
games from the phone** (with a cover-art notification).

Details of this environment:

- RPI (12801 on newer forks, 12800 on the classic one) **only
  responds with the Remote Package Installer app open on the
  console**. With the payload active it **doesn't need to be
  opened manually**: it only needs to be installed, and HEN
  Companion opens it by itself when installing a `.pkg` (tested
  on real hardware, without touching the PS4). Without the
  payload, RPI must already be open — otherwise installation
  falls back to FTP, and the screen says so. It does not start
  on its own with GoldHEN. The app probes both ports and uses
  whichever answers.
- The PSN profile photo **is not accessible over FTP** on this
  jailbroken console (it does not connect to PSN and does not let
  you change the photo): the app shows the initial in a circle or
  a manual photo. That is a limitation of the environment, not an
  app bug.
- A payload is code running on the console: like any
  homebrew, a bug can freeze or restart the PS4. It lives only
  in memory and writes nothing to the system, so it cannot
  "brick" it — and it only runs with your explicit,
  per-version consent.

### Firmware × jailbreak matrix (v0.19.2 state)

Legend: 🟢 tested on a real console · 🟡 likely, awaiting a test · 🔴 not tested / experimental · ⚪ future

| Firmware | Jailbreak | State |
|---|---|---|
| 14.04 | GoldHEN | 🟢 **Community tested** (PSXP channel, presentation video on 2026-12-22: [Controle seu PS4 Desbloqueado pelo Celular!](https://youtu.be/VzMbqaU_VSs), in Portuguese) |
| 13.52 | GoldHEN v2.4b18.12 (FTP v2.2) | 🟢 **Tested** on a real console (app v0.18.0 + payload up to 0.5.4; launching and switching games from the phone validated) |
| 13.02 | GoldHEN v2.4b18.2 | 🟢 **Community-tested** (PS4 Slim; all features working, user report on 2026-12-19) |
| 12.50 | GoldHEN | 🟢 **Community tested** — PS4 Slim; the bug closing when selecting a `.pkg` was **fixed and confirmed on retest** by the reporter (2026-12-23) |
| 9.00 | GoldHEN | 🟡 **Partial** — the app connects, but there is 1 report of the captures screen staying on loading (see known bugs below); fix attempted in v0.18.1, **awaiting retest** on 9.00 |
| 13.52 | nexHEN | 🟡 Likely (same FTP 2121/BinLoader 9090/RPI 12801/12800 ports), **not tested** |
| Others | GoldHEN/nexHEN/others | 🔴 Experimental; unknown banners go into the shareable diagnostic |
| PS5 | etaHEN | ⚪ Future, only after the PS4 is solid |

**🟢 Tested:** PS4 FAT · firmware 13.52 · GoldHEN v2.4b18.12 · Galaxy M23 5G · home Wi-Fi. **By the community:** firmware 14.04 (PSXP, on video) · PS4 Slim · firmware 13.02 · GoldHEN v2.4b18.2 (all features working).

**🟡/🔴 Pending community tests:** other firmwares (including v0.18.1 retest on 9.00) · nexHEN · PS4 Pro · other phones and Android versions · other GoldHEN versions.

**🐛 Known bugs (fix attempted in v0.18.1, awaiting retest):**

- **Firmware 9.00 — captures screen stuck on loading:** 1 user report (2026-12-19) that the gallery stays loading when connected, with no technical report. v0.18.1 closes the infinite-loading paths (time caps, partial list, visible error with retry), but this is **not yet confirmed** on 9.00 — **awaiting retest**. If you are on 9.00, try v0.18.1 and tell us in an [issue](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose) with the app's technical report.

- ~~**Firmware 12.50 — app closes when selecting a `.pkg`**~~ ✅ **Fixed and confirmed:** the reporter (PS4 Slim, GoldHEN v2.4b19 — [issue #1](https://github.com/iPedriNNz/Hen-Companion/issues/1)) retested on 2026-12-23 and confirmed it is fixed, copying the `.pkg` without activating RPI on the PS4.

Tested on any of these? Tell us in a [compatibility issue](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose) — that is how an item moves from pending to tested, no guessing.

### Community tested

Reports from users on real consoles, credited to whoever tested:

- ✅ **PSXP** — firmware **14.04**: tested and presented the app on video ([Controle seu PS4 Desbloqueado pelo Celular!](https://youtu.be/VzMbqaU_VSs), 2026-12-22).
- ✅ **u/Outside_Salt_9372** — PS4 Slim, firmware **13.02**, GoldHEN v2.4b18.2: everything working perfectly; the v0.18.5 install notifications were also confirmed by him.
- ✅ **u/Top_Ability_8252** — firmware **13.52**: working perfectly.
- ✅ **u/NirmalAndy23** — PS4 Slim, firmware **12.50**, GoldHEN v2.4b19: retested on 2026-12-23 and confirmed the bug closing when selecting a `.pkg` is fixed ([issue #1](https://github.com/iPedriNNz/Hen-Companion/issues/1)).
- ⚠️ **u/euphorinc** — firmware **9.00**: captures screen staying on loading; fix attempted in v0.18.1, **awaiting retest**.

## Compatibility and pending items (not tested / experimental)

- **Other PS4 firmwares** besides 14.04, 13.52 and 13.02 (community): not tested. The payload
  uses calls that may vary by firmware; the standard is to answer
  "I don't know" (empty field/`-1`) instead of crashing, and to
  treat everything outside 13.52 as experimental until the
  community confirms it.
- **nexHEN on 13.52**: likely, given the same ports
  (2121/9090/12801/12800), not tested. Other jailbreaks/unknown
  banners: experimental, identified by the FTP banner and recorded
  in the diagnostics.
- **PS4 Pro** and **other Android
  phones/Android versions**: not tested. Requires Android 8.0+
  (minSdk 26).
- **PS5 with etaHEN** (FTP 1337): future, experimental support,
  only after the PS4 is solid; nothing implemented or tested.
- **Pending hardware readings**:
  - RAM and CPU: investigated (a real reading is likely); they
    will come in as **optional and off by default**, only shown if
    the user enables them — not yet implemented/validated.
  - VRAM: out, with no known public API — no made-up numbers.
  - Fan/cooler: no stable API; the screen shows "unavailable on
    this firmware" instead of a guessed number.
  - GoldHEN version: not exposed by the console (the v2.2 banner
    belongs to the FTP server); it only appears if a read-only
    source provides it or if the user enters it (labeled as
    user-provided).
  - Profile name/photo over FTP are not always accessible (the
    PSN photo is the known case); initial/manual photo is the
    honest path.
- **Currently out of scope** (recorded future priorities, with no
  promised date): ~~installing `.pkg` directly via RPI~~ ✅ done
  in v0.18.7 (both ports, 12801/12800, confirmed on a real
  console), and ~~an install-finished notification~~ ✅ done
  in v0.18.5; uninstalling a game remotely, right at the end;
  connecting from outside the home via VPN, last of all;
  ~~an About tab with a GitHub link~~ ✅ done in v0.18.6.

## Building

No Gradle: a manual build with `aapt2 + javac + d8 + zipalign +
apksigner`. Requires OpenJDK 17 and the Android SDK (platform 34,
build-tools 34.0.0).

```bash
ANDROID_HOME=~/android-sdk ./build.sh
# produces hen-companion-v0.19.2.apk
```

The embedded payload lives at
`app/src/main/assets/hen-companion-payload.elf` (source in
`payload/`, toolchain and protocol in `payload/README.md`).
Without that file the app builds and works the same, just without
the payload — and the screen says it is not included in that
version, instead of pretending.

The APK is signed with `debug.keystore` (generated on the first
build if it doesn't exist). **Keep that key safe and never publish
it**: updates installed over the top need the same signature, and
whoever holds the key signs as you.

## Project structure

```
app/src/main/java/br/com/ps4companion/poc/
├── MainActivity.java    # interface (tabs) and app logic
├── PayloadClient.java   # optional payload client (9023, BinLoader)
├── FtpClient.java       # minimal FTP client (PASV, LIST, RETR, STOR)
├── HenDetector.java     # jailbreak detection from the FTP banner
├── TrophyReader.java    # reads trophy_local.db + diagnostics
├── TrophyData.java      # trophy model/interpretation
├── PlaytimeStore.java   # monitored playtime sessions
├── PlaytimeNotifier.java# session/game notifications
├── AppDbReader.java     # reads app.db (names/categories)
├── SfoParser.java       # param.sfo parser
├── ActionLog.java       # action log (date/time + result)
├── ErrorLog.java        # latest errors for diagnostics
├── VideoStreamServer.java # local video streaming for captures
├── ShareProvider.java   # shares the library image
└── HenWidgetProvider.java # Android home-screen widget
app/src/main/res/        # icon, widget, and strings in 12 languages (values, values-pt, values-en, values-es, values-pl, values-ru, values-ar, values-it, values-fr, values-zh, values-ja, values-ko, values-de)
app/src/main/assets/     # hen-companion-payload.elf (optional payload)
payload/                 # open payload source (main.c, Makefile, README)
build.sh                 # manual build, no Gradle
```

## Agreed standards and why these decisions were made

These rules were agreed during development and apply to any future
version. They are not a matter of taste: each one came from a real
problem or a concrete risk.

### Payload consent is never inherited

Each payload version asks for **new, clear, specific acceptance**,
with a notice of what it does and a real option to decline.
Acceptance of a previous version does not count — not even
acceptance given when the feature was still just an idea.

Lasting rule: **risk consent is never inherited between
versions** — a new risk asks for its own acceptance, always.

### Optional payload, with a real "No, just the app"

Declining saves the refusal: the app never sends it, never asks
again on every connection, and everything else works the same. It
is only re-enabled under *System → Payload*, going through the
full notice again. And consent given is not the payload running:
the app checks whether it actually came up and offers the
**Resend payload** button when it is allowed but not active, with
a visible state and a log entry.

### Never invent a number or data

Temperature, space, playtime, jailbreak version: without a real
reading, the screen says "unavailable"/"not verified" — never a
guessed number. Two classic cases:

- The "GoldHEN FTP server v2.2" banner is the version of the
  **FTP server**, not of the jailbreak; the GoldHEN version is not
  exposed by the console and only appears if a real source
  provides it or if the user enters it (labeled as user-provided).
- A fan with no stable API and VRAM with no public API stay off
  the screen, with the reason — instead of an invented percentage.

The same goes for success: launching a game is only "launched"
when the console confirms it through "now playing"; a payload send
timeout is not a verdict if it responds later; a good cache is
never erased by a read that failed halfway.

### An action log for everything

Every relevant action — launching/switching a game, installing,
sending the payload, downloading/sharing, updating, connecting,
confirming a destructive action — goes into the log with date/time
and result, and the log goes into the technical report. Why: to
save diagnostics time. When something fails on someone's console,
the log tells the story without depending on the memory of whoever
tested it.

### Concurrency always limited, with visible feedback

No dozens of FTP connections at once (that has already broken
listings and frozen the console's FTP in real testing): a
concurrency cap, a sequential queue where it matters, and
**always** a visible state — queued, loading, step X of Y,
finished, partial, or failed with a reason. An eternal
"Updating…" is a bug, not a state.

### Background queue priority

On connecting, the background update follows the agreed priority:
**1) library + trophies, 2) mods/plugins/cheats, 3) gallery
last** (the heaviest). Each step has visible progress and a wait
cap, and the queue pauses while the user is using FTP, video,
installation, or the speed test.

### Cache first, background refresh

Opening the app or a screen shows the local cache immediately,
before any network; the refresh runs behind it, only fetches what
changed (size/date checked), and applies the result when it
finishes. A fresh cache is not re-read needlessly when returning
from the background. The gallery keeps only a lightweight
list/metadata; thumbnails are on demand with a lightweight cache.
A partial read never regresses what was already good.

### Notifications on by default, with a whole-notification switch

Game-launched notifications (with cover art and its own icon),
overheating, and other alerts come **on by default**, and whoever
wants to turns them off — the switch controls the whole
notification, not just the image. Success replaces the previous
error notification for the same request, in plain language, with
no raw code (codes go to the log/report).

### Final version with no technical detail or raw text

User screens speak user language: no error codes, internal paths,
or test text in the interface. All technical detail is centralized
in a **single report button** (copy/share), with fresh validation
of what was done — the report does not copy "no data yet" for
something never opened without trying to read it first. That is
the difference between a development tool and a product.

### Modern dark UI, with no overlapping or cut-off text

A dark, modern interface (PS5-style electric blue, minimalist PS4,
Vice Neon, and Graphite neon), minimalist icons, labels on a **single line** —
navigation that broke "Bibli-oteca" ("Library" in Portuguese) was
rejected in testing and fixed. A button with a fixed height that
cuts off the label's second line doesn't pass either. Before
delivering a screen: check narrow widths, long text, and
empty/loading/error states.

### Languages from the phone, with manual switching

12 languages with string parity: Portuguese (pt), English (en),
Spanish (es), Polish (pl), Russian (ru), Arabic (ar, with RTL
layout), Italian (it), French (fr), Chinese (zh), Japanese
(ja), Korean (ko), and German (de). The German translation was
made with AI help, with no native review, like the other new
languages. On first opening, the app uses the
phone's language if supported; unsupported languages fall back
to English. Updating while in another language switches
automatically to the detected phone language. Manual switching
lives in Settings (a picker with all 12 languages), with
immediate effect and without disconnecting from the console.
Update notes are shown in the app's current language.

### Package name kept for in-place updates

The app started as "PS4 Companion" and became **HEN Companion**,
but the Android package name deliberately remains
`br.com.ps4companion.poc`: that way a new version updates over the
installed one, without losing the saved IP, profile, favorites,
and cache — together with the same signature. Changing the package
would be a new install, not an update.

### `debug.keystore` stays out of GitHub

The key that signs the app stays only with the developer, outside
the repository (it is in `.gitignore`). Whoever holds the key
signs updates as if they were the project; publishing the key is
handing over the app's identity.

### No hosting/linking games or third-party binaries

The project manages the user's own console: it does not
distribute, host, or link to games, does not download mods/cheats
from the internet (it only lists what is already on the console),
and does not embed any third-party binary without a license. The
only embedded binary is our own payload, with its source open
alongside it for anyone to build and verify.

### No opening FTP to the internet; away from home only via VPN

GoldHEN's FTP has no password: exposing 2121/9090/12801/12800/9023 to
the internet is handing over the console. The app is for the local
network. Connecting from outside the home, when it exists, is via
a **VPN into the home network** (e.g. Tailscale on an always-on
device) — the PS4 has no SSH, and router port forwarding is out of
the question.

### Official project accepts no PRs/commits — forks welcome

The official repository does not accept pull requests or commits
from third parties — **only the maintainer commits and publishes
the official APK release**. This is not gatekeeping, it is
security: this app talks to people's PS4s and sends a **payload
that runs inside the console**. If a stranger's code got in
without a full audit, a malicious snippet hidden in a PR could
run on the console of everyone who trusts the project — and
reviewing other people's code line by line, forever, is not
feasible for a one-person project. We would rather chase the bug
ourselves and keep the code safe: **everything that lands is
written or vouched for by the maintainer**, and the chain of
trust (payload consent, APK signing, release) stays in one pair
of hands.

This does not close the project: the license is **MIT** and
**forks are welcome** — take the code, adapt it, publish yours,
including a store or tool that talks to the Companion. Just do
not mix them up: **an APK from a fork or a third-party site is
not the official one** — the official one is only on
[this repository's releases](https://github.com/iPedriNNz/Hen-Companion/releases/latest),
always signed with the same key. Issues and reports with the
app's technical report help a lot; the fix lands through the
maintainer's hand.

### The PSN avatar may not be accessible — and that's fine

On a jailbroken console with no PSN connection, the profile photo
may exist on the system screen but not be reachable over FTP, and
it cannot be changed on the console either. The honest path is an
initial in a circle or a manual photo in the app, with this notice
here so nobody opens an issue thinking it is a bug. Another user's
photo is never used as if it were yours, and an empty placeholder
is not shown as a photo.

### RAM/CPU optional and off by default; VRAM out

RAM/CPU reading was investigated (real, likely) and the decision
is: it comes in as **optional and off by default**, only appearing
if the user enables it in Settings — it is not as important as
temperature to throw in everyone's face. VRAM stays out without a
public API, and per-core CPU too, for now. Agreed order: finish
game launching and installation, publish, then RAM/CPU as the
cherry on top.

### Updates via GitHub releases, only on tap

Since v0.18.1: the app checks the latest release on the official
GitHub (once on open, plus a button under More), compares the
version, downloads the APK only from the official release,
verifies size and SHA-256, and offers to install over the top
(same signature, no data loss) — **never without the user
tapping update**.

### PS5 only after the PS4 is solid

PS5 support (etaHEN) is a recorded wish, as experimental, and only
after the PS4 is solid on a real console. No promising
compatibility that has not been tested.

## Roadmap

No date promises — in the project's priority order:

1. 🔔 ~~**Install-finished notification**~~ ✅ done in v0.18.5
   (progress, completion and error, with name and cover) and
   ~~**direct `.pkg` install via RPI**~~ ✅ done in v0.18.7
   (both ports 12801/12800, confirmed on a real console; real
   progress and watcher reconciliation in v0.18.8).
2. 🌡️ ~~**Temperature in °C/°F**~~ ✅ done in v0.18.6 (°F by
   default in English, manual switch in Settings) and
   ~~**About tab**~~ ✅ done in v0.18.6 (signature, GitHub,
   report a bug/compatibility, MIT + AI transparency).
3. 📊 **Optional RAM/CPU** (off by default, real readings only).
4. 🗑️ **Remote game uninstall** — near the very end, with
   reinforced confirmations.
5. 🌐 **Connect from outside home via VPN** on the home network
   — last, and never exposing the console to the internet.
6. ⚪ **Experimental PS5 (etaHEN)** — only after the PS4 is solid.

## Tested it on your console? Found a bug?

Use [Issues](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose) — there is a ready-made form for each case:

- **Compatibility** — tested on a different firmware, model, or jailbreak? Tell us what worked (and what did not): PS4 model, firmware, jailbreak and version, app version, phone/Android. That is what moves an item from pending to tested in the matrix above.
- **Bug** — describe what happened and what you expected, and **paste the app's technical report** (report button on the System screen; it masks your IP and carries no username). Without the report, diagnosing is guesswork — with it, we can go straight to the point.

The official project does not accept pull requests or commits from third parties (the why is in the standards above), so a well-reported issue is how you contribute: the maintainer applies the fix.

## App permissions and why

All tied to working on your network and to options you enable yourself:

| Permission | Why |
|---|---|
| Internet | Talk to the PS4 on the local network (FTP, remote installer, payload) and measure the phone's internet speed when you tap Measure. There is no project server: nothing leaves your home beyond that test you trigger yourself. |
| Network / Wi-Fi state | Know whether the phone is on Wi-Fi and find the console on the local network. |
| Notifications | Game launched/switched, installation, and overheating alerts — on by default, switchable in the app settings. |
| Background (foreground service) | Only if you enable "keep in background" in settings (**off by default**): a visible notification with a Turn off button while the app monitors game/temperature. Turn it off and it stops. |
| Install packages | Only requested, with an explanation, when you tap to install an update downloaded from the official GitHub release. The Android installer does the final confirmation; nothing installs by itself. |

No account, no tracking, no ads. The optional payload only runs with your explicit, per-version consent.

## Transparency: AI-assisted development

This project was developed with the help of artificial intelligence for code generation and maintenance — the maintainer defines what the app does, tests on real hardware and decides what goes in, and AI helps write, review and fix the code. This is stated here for transparency: the code is open, anyone can read it, audit it and decide for themselves. Use it if you want to; if you'd rather not use AI-assisted code, that's fine too — no hard feelings.

## License

MIT — see [LICENSE](LICENSE). In practice: you may use, copy,
modify, distribute, and even use it commercially, as long as the
copyright notice and license travel with copies; no warranty of
any kind. Forks are welcome and encouraged — what the official
project does not accept is third-party PRs/commits (see the
standards above): the official APK release is only the one the
maintainer publishes here.
