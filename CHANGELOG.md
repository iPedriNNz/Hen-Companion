# Changelog / Relatório de atualização

> **Resumo técnico:** app Android `br.com.ps4companion.poc`, versão atual **v0.19.3** (versionCode 71), payload opcional **0.5.4** sem mudança, instala por cima da v0.19.2 sem perder dados. Portas locais: FTP GoldHEN `2121`, BinLoader `9090`, Remote Package Installer `12801` (forks) / `12800` (clássico), payload `9023`. Sem Wake-on-LAN. Status de bugs: [issue #1](https://github.com/iPedriNNz/Hen-Companion/issues/1) (PS4 Slim, firmware 12.50, fechar ao selecionar `.pkg`) **corrigida e confirmada no reteste de 2026-12-23**; resta aguardando reteste a tela de capturas no firmware **9.00**. Detalhe de portas/fluxo em [docs/PROTOCOL.md](docs/PROTOCOL.md).

## v0.19.3 — 2026-12-30

### lang:pt

- **Correção: payload não subia automaticamente após desligar e
  ligar o console.** A trava pós-repouso armava em qualquer
  desconexão, inclusive desligamento, e bloqueava o envio
  automático no boot novo. Agora a trava só arma com repouso
  confirmado (SRCH 620): desligar/ligar (boot novo com GoldHEN)
  volta a subir o payload automaticamente, sempre sondando antes
  e nunca por cima de um payload que já responde. Acordar do
  repouso segue com reenvio manual e confirmado. Trava antiga
  sem repouso confirmado é liberada na primeira conexão.
- Payload 0.5.4 sem mudança. Instala por cima da v0.19.2, sem
  perder dados.

### lang:en

- **Fix: the payload did not upload automatically after powering
  the console off and on.** The post-rest lock armed on any
  disconnect, including shutdown, and blocked the automatic
  upload on a fresh boot. The lock now only arms on confirmed
  rest mode (SRCH 620): powering off/on (fresh boot with
  GoldHEN) uploads the payload automatically again, always
  probing first and never over a payload that already answers.
  Waking from rest still needs a manual, confirmed resend. An
  old lock without confirmed rest is cleared on first connect.
- Payload 0.5.4 unchanged. Installs over v0.19.2, no data loss.

### lang:es

- **Corrección: el payload no subía automáticamente tras apagar
  y encender la consola.** El bloqueo posreposo se activaba con
  cualquier desconexión, incluido el apagado, y bloqueaba la
  subida automática en el arranque nuevo. Ahora solo se activa
  con reposo confirmado (SRCH 620): apagar/encender vuelve a
  subir el payload automáticamente, sondando antes y nunca
  encima de uno que ya responde. Despertar del reposo sigue
  manual y confirmado.
- Payload 0.5.4 sin cambios. Se instala sobre la v0.19.2.

## v0.19.2 — 2026-12-30

> Status consolidado: issue #1 (12.50) corrigida e confirmada em 2026-12-23; único reteste pendente é capturas no 9.00.

### lang:pt

- **RPI abre sozinho ao instalar:** com o payload ativo e o Remote
  Package Installer instalado no PS4, o app abre o RPI
  automaticamente ao instalar `.pkg`, sem abrir nada manualmente
  no console. Sem o payload, o RPI precisa já estar aberto; se
  não estiver, o envio cai para FTP e a tela diz isso.
- **Fila sequencial de `.pkg`:** vários arquivos escolhidos de uma
  vez instalam um depois do outro, com o nome de cada item na
  fila.
- **Mods, plugins e cheats por jogo instalado:** agrupados pelo
  jogo que está no console, com busca que não trava a tela e
  carregamento mostrando a etapa e a contagem.
- **Guia de troféus PowerPyx sem erro 404,** com mapa de jogos
  para achar o guia certo.
- **Primeiros passos em 3 etapas** na primeira abertura, um passo
  de cada vez, antes de qualquer pedido de bateria, notificação
  ou payload; e tela de **Ajuda** com os erros conhecidos (FTP
  desligado, RPI fechado, payload não ativo), passo a passo e
  botão direto para resolver.
- **Widget na tela inicial** do Android com o estado do console e
  o jogo atual.
- **Histórico de temperatura** da sessão com média e pico.
- **Notificações:** patch concluído avisa igual à instalação; app
  aberto é avisado como "Aberto agora", sem fingir que é jogo; a
  notificação persistente não some ao limpar as outras.
- **Reconexão automática,** com estado desconectado honesto
  quando o console não responde.
- **Biblioteca protegida:** leitura zerada não apaga o cache bom
  que já estava no celular.
- **Troféus por usuário,** com detecção por ID, data/hora no fuso
  do celular e aviso quando o banco de troféus está antigo,
  explicando como atualizar.
- **12 idiomas** no seletor: português, inglês, espanhol,
  polonês, russo, árabe (com layout RTL), italiano, francês,
  chinês, japonês, coreano e alemão. Tradução alemã com ajuda
  de IA, sem revisão de nativo, igual às outras línguas novas. As notas de atualização aparecem no
  idioma do app.
- **Tema Grafite neon** e limpeza visual geral, sem textão nem
  jargão nas telas.
- **Segurar um jogo** na biblioteca favorita ele direto.
- **Relatório técnico sem travar** a tela ao gerar.
- **Sem Wake-on-LAN:** o repouso do PS4 mata o payload, então
  acordar do repouso não é prometido. Reenviar o payload é só
  manual e confirmado, sempre sondando antes se ele já responde,
  nunca por cima e nunca automático.
- Payload 0.5.4 sem mudança. Instala por cima da v0.19.1, sem
  perder dados.

### lang:en

- **RPI opens by itself when installing:** with the payload
  active and Remote Package Installer installed on the PS4, the
  app opens RPI automatically when installing a `.pkg`, with
  nothing to open manually on the console. Without the payload,
  RPI must already be open; if it isn't, the upload falls back
  to FTP and the screen says so.
- **Sequential `.pkg` queue:** several files picked at once
  install one after another, each item named in the queue.
- **Mods, plugins, and cheats by installed game:** grouped by the
  game on the console, with search that doesn't freeze the
  screen and loading that shows the step and the count.
- **PowerPyx trophy guide without 404 errors,** with a game map
  to find the right guide.
- **3-step first-run guide,** one step at a time, before any
  battery, notification, or payload prompt; and a **Help** screen
  for known errors (FTP off, RPI closed, payload not active),
  with steps and a direct button to fix them.
- **Home-screen widget** on Android with console state and the
  current game.
- **Temperature history** for the session, with average and peak.
- **Notifications:** a finished patch notifies just like an
  install; an open app is reported as "Open now", without
  pretending it is a game; the persistent notification survives
  clearing the others.
- **Automatic reconnection,** with an honest disconnected state
  when the console doesn't answer.
- **Protected library:** an empty read does not wipe the good
  cache already on the phone.
- **Trophies per user,** with ID detection, date/time in the
  phone's time zone, and a warning when the trophy database is
  outdated, explaining how to update it.
- **12 languages** in the picker: Portuguese, English, Spanish,
  Polish, Russian, Arabic (with RTL layout), Italian, French,
  Chinese, Japanese, Korean, and German. German translated with
  AI help, no native review, like the other new languages. Update notes appear in the
  app's language.
- **Graphite neon theme** and a general visual cleanup, with no
  walls of text or jargon on screen.
- **Long-press a game** in the library to favorite it directly.
- **Technical report without freezing** the screen while
  generating.
- **No Wake-on-LAN:** PS4 rest mode kills the payload, so waking
  from rest is not promised. Resending the payload is manual and
  confirmed only, always probing first whether it already
  answers, never on top and never automatic.
- Payload 0.5.4 unchanged. Installs over v0.19.1 without losing
  data.

### lang:es

- **El RPI se abre solo al instalar:** con el payload activo y
  Remote Package Installer instalado en la PS4, la app abre el
  RPI automáticamente al instalar un `.pkg`, sin abrir nada
  manualmente en la consola. Sin el payload, el RPI debe estar ya
  abierto; si no lo está, el envío cae a FTP y la pantalla lo
  dice.
- **Fila secuencial de `.pkg`:** varios archivos elegidos a la
  vez se instalan uno tras otro, con el nombre de cada elemento
  en la fila.
- **Mods, plugins y trucos por juego instalado:** agrupados por
  el juego que está en la consola, con búsqueda que no traba la
  pantalla y carga mostrando la etapa y el conteo.
- **Guía de trofeos PowerPyx sin error 404,** con mapa de juegos
  para encontrar la guía correcta.
- **Primeros pasos en 3 etapas** en la primera apertura, un paso
  por vez, antes de cualquier pedido de batería, notificación o
  payload; y pantalla de **Ayuda** con los errores conocidos
  (FTP apagado, RPI cerrado, payload no activo), paso a paso y
  botón directo para resolverlos.
- **Widget en la pantalla inicial** de Android con el estado de
  la consola y el juego actual.
- **Historial de temperatura** de la sesión con promedio y pico.
- **Notificaciones:** el parche terminado avisa igual que la
  instalación; una app abierta se avisa como "Abierta ahora",
  sin fingir que es un juego; la notificación persistente no
  desaparece al limpiar las demás.
- **Reconexión automática,** con estado desconectado honesto
  cuando la consola no responde.
- **Biblioteca protegida:** una lectura vacía no borra la caché
  buena que ya estaba en el teléfono.
- **Trofeos por usuario,** con detección por ID, fecha/hora en la
  zona horaria del teléfono y aviso cuando la base de trofeos
  está antigua, explicando cómo actualizarla.
- **12 idiomas** en el selector: portugués, inglés, español,
  polaco, ruso, árabe (con diseño RTL), italiano, francés,
  chino, japonés, coreano y alemán. Traducción alemana con ayuda
  de IA, sin revisión nativa, como las demás lenguas nuevas. Las notas de actualización aparecen
  en el idioma de la app.
- **Tema Grafito neón** y limpieza visual general, sin textos
  largos ni jerga en las pantallas.
- **Mantener presionado un juego** en la biblioteca lo marca
  favorito directamente.
- **Informe técnico sin trabar** la pantalla al generarse.
- **Sin Wake-on-LAN:** el reposo de la PS4 mata el payload, así
  que despertar del reposo no se promete. Reenviar el payload es
  solo manual y confirmado, sondando siempre antes si ya
  responde, nunca encima y nunca automático.
- Payload 0.5.4 sin cambios. Se instala sobre la v0.19.1, sin
  perder datos.

### lang:pl

- **RPI otwiera się sam przy instalacji:** przy aktywnym
  payloadzie i zainstalowanym Remote Package Installer na PS4
  aplikacja otwiera RPI automatycznie przy instalacji `.pkg`,
  bez ręcznego otwierania czegokolwiek na konsoli. Bez payloadu
  RPI musi być już otwarty; jeśli nie jest, wysyłka przechodzi
  na FTP, a ekran o tym informuje.
- **Sekwencyjna kolejka `.pkg`:** kilka plików wybranych naraz
  instaluje się jeden po drugim, z nazwą każdego elementu w
  kolejce.
- **Mody, wtyczki i cheaty według zainstalowanej gry:**
  pogrupowane według gry na konsoli, z wyszukiwaniem, które nie
  zawiesza ekranu, i ładowaniem pokazującym etap i liczbę.
- **Poradnik trofeów PowerPyx bez błędów 404,** z mapą gier,
  aby znaleźć właściwy poradnik.
- **Pierwsze kroki w 3 etapach** przy pierwszym uruchomieniu,
  krok po kroku, przed jakąkolwiek prośbą o baterię,
  powiadomienia lub payload; oraz ekran **Pomocy** ze znanymi
  błędami (FTP wyłączony, RPI zamknięty, payload nieaktywny),
  krok po kroku i z bezpośrednim przyciskiem naprawy.
- **Widżet na ekranie głównym** Androida ze stanem konsoli i
  bieżącą grą.
- **Historia temperatury** sesji ze średnią i szczytem.
- **Powiadomienia:** ukończona łatka powiadamia tak samo jak
  instalacja; otwarta aplikacja jest zgłaszana jako „Otwarte
  teraz”, bez udawania, że to gra; trwałe powiadomienie nie
  znika po wyczyszczeniu pozostałych.
- **Automatyczne ponowne łączenie,** z uczciwym stanem
  rozłączenia, gdy konsola nie odpowiada.
- **Chroniona biblioteka:** pusty odczyt nie usuwa dobrej
  pamięci podręcznej już obecnej w telefonie.
- **Trofea według użytkownika,** z wykrywaniem po ID, datą i
  godziną w strefie czasowej telefonu oraz ostrzeżeniem, gdy
  baza trofeów jest nieaktualna, z wyjaśnieniem, jak ją
  zaktualizować.
- **12 języków** w wyborze: portugalski, angielski, hiszpański,
  polski, rosyjski, arabski (z układem RTL), włoski, francuski,
  chiński, japoński, koreański i niemiecki. Tłumaczenie
  niemieckie z pomocą AI, bez weryfikacji native speakera, jak
  inne nowe języki. Informacje o aktualizacji
  pojawiają się w języku aplikacji.
- **Motyw Grafitowy neon** i ogólne porządki wizualne, bez
  ścian tekstu i żargonu na ekranach.
- **Przytrzymanie gry** w bibliotece dodaje ją bezpośrednio do
  ulubionych.
- **Raport techniczny bez zawieszania** ekranu podczas
  generowania.
- **Bez Wake-on-LAN:** tryb spoczynku PS4 zabija payload, więc
  wybudzanie ze spoczynku nie jest obiecywane. Ponowne wysłanie
  payloadu jest tylko ręczne i potwierdzone, zawsze z
  wcześniejszym sprawdzeniem, czy już odpowiada, nigdy na
  wierzchu i nigdy automatycznie.
- Payload 0.5.4 bez zmian. Instaluje się na v0.19.1, bez utraty
  danych.

### lang:ru

- RPI открывается сам при установке `.pkg`, если payload активен
  и Remote Package Installer установлен на PS4. Без payload RPI
  должен быть уже открыт, иначе отправка идёт по FTP.
- Последовательная очередь из нескольких `.pkg`, моды/плагины/
  читы по установленной игре, поиск без зависаний, руководство
  по трофеям PowerPyx без ошибки 404.
- Первые шаги в 3 этапа, экран помощи, виджет на главном
  экране, история температуры со средним и пиком, уведомления
  о патче, автоматическое переподключение.
- Трофеи по пользователю, дата/время в часовом поясе телефона,
  12 языков (арабский с RTL, добавлен немецкий), тема «Графитовый неон», долгое
  нажатие добавляет игру в избранное.
- Без Wake-on-LAN: режим покоя убивает payload, повторная
  отправка только вручную и с подтверждением. Payload 0.5.4 без
  изменений, устанавливается поверх v0.19.1.

### lang:ar

- يفتح RPI تلقائيًا عند تثبيت `.pkg` إذا كان الـ payload نشطًا
  وRemote Package Installer مثبتًا على PS4. بدون الـ payload يجب
  أن يكون RPI مفتوحًا مسبقًا، وإلا يتم الإرسال عبر FTP.
- قائمة متسلسلة لعدة ملفات `.pkg`، والمودات والإضافات والغش
  حسب اللعبة المثبتة، وبحث بدون تجميد، ودليل كؤوس PowerPyx
  بدون خطأ 404.
- خطوات أولى من 3 مراحل، وشاشة مساعدة، وودجت على الشاشة
  الرئيسية، وسجل حرارة بالمتوسط والذروة، وإشعارات التصحيح،
  وإعادة اتصال تلقائية.
- الكؤوس حسب المستخدم، والتاريخ/الوقت حسب المنطقة الزمنية
  للهاتف، و12 لغة (العربية مع RTL، أضيفت الألمانية)، وسمة Grafite neon، والضغط
  المطول يضيف اللعبة إلى المفضلة.
- بدون Wake-on-LAN: وضع الراحة يقتل الـ payload، وإعادة
  الإرسال يدوية ومؤكدة فقط. Payload 0.5.4 بدون تغيير، يثبت
  فوق v0.19.1.

### lang:it

- RPI si apre da solo quando installi un `.pkg`, se il payload è
  attivo e Remote Package Installer è installato sulla PS4.
  Senza payload, RPI deve essere già aperto, altrimenti l'invio
  passa a FTP.
- Coda sequenziale di più `.pkg`, mod/plugin/trucchi per gioco
  installato, ricerca senza blocchi, guida trofei PowerPyx
  senza errore 404.
- Primi passi in 3 fasi, schermata Aiuto, widget nella schermata
  iniziale, cronologia temperatura con media e picco, notifiche
  di patch, riconnessione automatica.
- Trofei per utente, data/ora nel fuso del telefono, 12 lingue
  (arabo con RTL, aggiunto il tedesco), tema Grafite neon, pressione lunga per i
  preferiti.
- Niente Wake-on-LAN: il riposo uccide il payload, il rinvio è
  solo manuale e confermato. Payload 0.5.4 invariato, si
  installa sopra la v0.19.1.

### lang:fr

- RPI s'ouvre tout seul lors de l'installation d'un `.pkg`, si
  le payload est actif et Remote Package Installer est installé
  sur la PS4. Sans payload, RPI doit déjà être ouvert, sinon
  l'envoi passe par FTP.
- File séquentielle de plusieurs `.pkg`, mods/plugins/triches
  par jeu installé, recherche sans blocage, guide de trophées
  PowerPyx sans erreur 404.
- Premiers pas en 3 étapes, écran Aide, widget sur l'écran
  d'accueil, historique de température avec moyenne et pic,
  notifications de patch, reconnexion automatique.
- Trophées par utilisateur, date/heure dans le fuseau du
  téléphone, 12 langues (arabe avec RTL, allemand ajouté), thème Grafite neon,
  appui long pour les favoris.
- Pas de Wake-on-LAN : le repos tue le payload, le renvoi est
  manuel et confirmé uniquement. Payload 0.5.4 inchangé,
  s'installe par-dessus la v0.19.1.

### lang:zh

- 如果 payload 已激活且 PS4 上装有 Remote Package Installer，
  安装 `.pkg` 时 RPI 会自动打开。没有 payload 时，RPI 必须已
  打开，否则改用 FTP 发送。
- 多个 `.pkg` 顺序队列、按已安装游戏分组的模组/插件/作弊、
  不卡顿的搜索、PowerPyx 奖杯指南不再 404。
- 3 步首次引导、帮助页面、主屏幕小部件、带平均值和峰值的
  温度历史、补丁完成通知、自动重连。
- 按用户查看奖杯、按手机时区显示日期/时间、12 种语言
  （阿拉伯语 RTL，新增德语）、Grafite neon 主题、长按收藏游戏。
- 无 Wake-on-LAN：待机会杀死 payload，重发只能手动确认。
  Payload 0.5.4 不变，可覆盖安装 v0.19.1。

### lang:ja

- payload が有効で PS4 に Remote Package Installer が入って
  いれば、`.pkg` のインストール時に RPI が自動で開きます。
  payload がない場合は RPI が開いている必要があり、なければ
  FTP 送信になります。
- 複数 `.pkg` の順次キュー、インストール済みゲーム別の
  MOD/プラグイン/チート、固まらない検索、404 にならない
  PowerPyx トロフィーガイド。
- 3 ステップの初回ガイド、ヘルプ画面、ホーム画面ウィジェット、
  平均とピーク付き温度履歴、パッチ完了通知、自動再接続。
- ユーザー別トロフィー、スマホのタイムゾーンでの日時、
  12 言語（アラビア語 RTL、ドイツ語追加）、Grafite neon テーマ、長押しで
  お気に入り。
- Wake-on-LAN なし：スタンバイで payload は消えるため、再送は
  手動確認のみです。Payload 0.5.4 は変更なし、v0.19.1 に
  上書きインストールできます。

### lang:ko

- payload가 활성화되어 있고 PS4에 Remote Package Installer가
  설치되어 있으면 `.pkg` 설치 시 RPI가 자동으로 열립니다.
  payload가 없으면 RPI가 이미 열려 있어야 하며, 아니면 FTP로
  전송됩니다.
- 여러 `.pkg` 순차 대기열, 설치된 게임별 모드/플러그인/치트,
  멈추지 않는 검색, 404 없는 PowerPyx 트로피 가이드.
- 3단계 첫 실행 가이드, 도움말 화면, 홈 화면 위젯, 평균과
  최고값이 있는 온도 기록, 패치 완료 알림, 자동 재연결.
- 사용자별 트로피, 휴대폰 시간대 날짜/시간, 12개 언어
  (아랍어 RTL, 독일어 추가), Grafite neon 테마, 길게 눌러 즐겨찾기.
- Wake-on-LAN 없음: 절전 모드는 payload를 종료하므로 재전송은
  수동 확인만 가능합니다. Payload 0.5.4 변경 없음, v0.19.1
  위에 설치됩니다.


### lang:de

- **RPI öffnet sich selbst beim Installieren:** Mit aktivem
  Payload und installiertem Remote Package Installer auf der PS4
  öffnet die App RPI automatisch beim Installieren eines `.pkg`,
  ohne etwas manuell auf der Konsole zu öffnen. Ohne Payload muss
  RPI bereits offen sein; wenn nicht, geht die Sendung per FTP
  und der Bildschirm sagt das.
- **Sequentielle `.pkg`-Warteschlange:** Mehrere Dateien auf
  einmal installieren nacheinander, jedes Element mit Namen in
  der Warteschlange.
- **Mods, Plugins und Cheats nach installiertem Spiel:**
  gruppiert nach dem Spiel auf der Konsole, mit Suche ohne
  Einfrieren und Laden mit Schritt und Anzahl.
- **PowerPyx-Trophäen-Guide ohne 404-Fehler,** mit Spielekarte,
  um den richtigen Guide zu finden.
- **Erste Schritte in 3 Stufen** beim ersten Öffnen, ein Schritt
  nach dem anderen, vor jeder Akku-, Benachrichtigungs- oder
  Payload-Anfrage; und **Hilfe**-Bildschirm mit bekannten Fehlern
  (FTP aus, RPI geschlossen, Payload nicht aktiv), Schritt für
  Schritt und direkter Schaltfläche zur Behebung.
- **Widget auf dem Startbildschirm** von Android mit
  Konsolenstatus und aktuellem Spiel.
- **Temperaturverlauf** der Sitzung mit Durchschnitt und Spitze.
- **Benachrichtigungen:** Fertiger Patch meldet sich wie eine
  Installation; eine offene App wird als „Jetzt offen“ gemeldet,
  ohne so zu tun, als wäre sie ein Spiel; die dauerhafte
  Benachrichtigung verschwindet nicht beim Löschen der anderen.
- **Automatische Wiederverbindung,** mit ehrlichem
  Getrennt-Status, wenn die Konsole nicht antwortet.
- **Geschützte Bibliothek:** Eine leere Lesung löscht den guten
  Cache auf dem Handy nicht.
- **Trophäen nach Benutzer,** mit ID-Erkennung, Datum/Uhrzeit in
  der Zeitzone des Handys und Warnung bei alter
  Trophäendatenbank, mit Erklärung zur Aktualisierung.
- **12 Sprachen** in der Auswahl: Portugiesisch, Englisch,
  Spanisch, Polnisch, Russisch, Arabisch (mit RTL-Layout),
  Italienisch, Französisch, Chinesisch, Japanisch, Koreanisch und
  Deutsch. Update-Hinweise erscheinen in der App-Sprache.
  Deutsche Übersetzung mit KI-Hilfe, ohne Muttersprachler
  geprüft — wie die anderen neuen Sprachen.
- **Neon-Grafit-Design** und allgemeine visuelle Bereinigung,
  ohne Textwände oder Fachjargon auf den Bildschirmen.
- **Spiel lange drücken** in der Bibliothek, um es direkt zu
  favorisieren.
- **Technischer Bericht ohne Einfrieren** des Bildschirms beim
  Erstellen.
- **Kein Wake-on-LAN:** Der Ruhemodus der PS4 tötet den Payload,
  Aufwachen aus dem Ruhemodus wird also nicht versprochen.
  Erneutes Senden des Payloads ist nur manuell und bestätigt,
  immer mit vorheriger Prüfung, ob er schon antwortet, nie
  darüber und nie automatisch.
- Payload 0.5.4 unverändert. Installiert über v0.19.1, ohne
  Datenverlust.

## v0.19.1 — 2026-12-26

PT: polonês novo (issue #2) e idioma pelo celular com fallback
para inglês — língua sem suporte não cai mais no português, e
quem atualizar estando preso em outro idioma troca sozinho para
o idioma detectado do celular. Troféu novo aparece e notifica
(banco de troféus + arquivo companheiro `-wal`, vigia leve de
1 min). Vigia de instalação corrigido: excluir um jogo grande e
baixar outro não marca mais jogo já instalado como instalando.
Capturas com seleção múltipla para excluir, mods/cheats sem
itens do sistema/GoldHEN por padrão (mostrar tudo reversível),
gráfico de temperatura da sessão, notificação de temperatura
que sai sozinha ao esfriar, aviso único recomendando ativar
notificações em segundo plano e liberar bateria irrestrita
(botão para cada coisa e opção de negar), Home limpa (tocar na
foto/nome edita), fila FTP visível, teste de rede em fila,
aviso em pasta sensível do FTP, confirmação ao
reenviar/desativar payload, indicador de rolagem, campo sem
valor real some da tela e mascote sem fundo. Payload 0.5.4 sem
mudança, instala por cima da v0.19.0.

EN: new Polish language (issue #2) and phone-language detection
with English fallback — an unsupported language no longer falls
back to Portuguese, and updating while stuck in another
language switches automatically to the detected phone language.
New trophies show up and notify (trophy database plus its
`-wal` companion file, light 1-minute watcher). Install watcher
fixed: deleting a large game and downloading another no longer
marks already-installed games as installing. Multi-select
captures for deletion, mods/cheats hide system/GoldHEN items by
default (reversible show-all), session temperature graph,
temperature notification that clears itself when it cools down,
a one-time prompt recommending background notifications and
unrestricted battery (a button for each, plus a decline
option), cleaner Home (tap photo/name to edit), visible FTP
queue, queued network tests, warning on sensitive FTP folders,
confirmation before resending/disabling the payload, scroll
indicator, fields with no real value hide from the screen, and
a transparent-background mascot. Payload 0.5.4 unchanged,
installs over v0.19.0.

## v0.19.0 — 2026-12-22

PT: repaginada visual (barra flutuante transparente com
círculo elevado, botões menores, troféus em fileira,
tamanho em GB na biblioteca, logo HC discreta na Home),
card de compartilhamento com logo/link, mascote na aba
Sobre, capturador de crash, notificação expandindo com
texto completo, vídeo/download com prioridade no FTP e
aviso de fila, galeria com animação de carregando sem
empilhar tela e HD externo USB detectado no Sistema.
Payload 0.5.4 sem mudança, instala por cima da v0.18.8.

EN: visual refresh (transparent floating bar with raised
circle, smaller buttons, trophies in a row, GB sizes in
the library, discreet HC logo on Home), share card with
logo/link, mascot on the About screen, crash catcher,
notifications expanding with full text, video/download
with FTP priority and queue notice, gallery with loading
animation and no stacked screens, and external USB drive
detected on the System screen. Payload 0.5.4 unchanged,
installs over v0.18.8.

## v0.18.8 — 2026-12-21

PT: progresso do RPI de verdade, uma notificação por
instalação e ícone Vice Neon. Payload 0.5.4 sem mudança,
instala por cima da v0.18.7.

- **Progresso RPI corrigido (hex):** o Remote Package
  Installer responde `get_task_progress` com números em
  hexadecimal sem aspas (0x...); o app lia decimal e via
  zero para sempre — barrinha infinita, nenhuma linha de
  log e conclusão ambígua ("confira na TV"). Agora parseia
  hex/decimal, loga o progresso (e a primeira resposta),
  confirma a conclusão de verdade e, se não confirmar,
  diz isso com honestidade e o vigia assume — nunca
  termina em silêncio nem declara conclusão sem prova.
- **Uma instalação = uma notificação e um card:** envio
  via RPI aparece no card "Instalando no PS4" da Home com
  nome limpo (nada de nome de arquivo cru no título); se o
  vigia detectar o mesmo título no console, ele adota a
  mesma notificação/card com o nome certo em vez de
  duplicar. Quem confirmar primeiro encerra; "Novo
  app/jogo instalado" não duplica o que já está sendo
  acompanhado, e reconexão não retoma acompanhamento
  duplicado.
- **Biblioteca em segundos:** com instalação ativa, a
  checagem leve roda em ciclo curto (10 s) e a conclusão
  confirmada dispara a atualização da biblioteca na hora —
  título novo aparece na tela sem refresh manual e sem
  esperar o ciclo de 1 min.
- **Segundo plano honesto:** a notificação persistente não
  reseta mais para "Aguardando conexão" a cada reconexão,
  não mostra capa fantasma de jogo fechado, loga cada
  transição de estado e o título "em segundo plano" saiu.
  Reconexão rápida não redispara payload/fila/vigia em
  loop, e os caminhos de conectar/desconectar estão
  blindados contra crash (erro vira log).
- **Ícone Vice Neon:** H ciano neon, C laranja neon um
  pouco menor que o H (baseline alinhada), fundo roxo
  escuro do tema — launcher, notificações e ícone grande.
- **Texto:** nada de "confira na TV" — é PS4, em pt/en/es.

EN: real RPI progress, one notification per install and a
Vice Neon icon. Payload 0.5.4 unchanged, installs over
v0.18.7.

- **RPI progress fixed (hex):** the Remote Package
  Installer answers `get_task_progress` with unquoted
  hexadecimal numbers (0x...); the app parsed decimal and
  kept reading zero — endless progress bar, no log lines
  and an ambiguous completion ("check the TV"). It now
  parses hex/decimal, logs progress (and the first raw
  response), confirms completion for real and, when it
  cannot confirm, says so honestly and lets the watcher
  take over — never silence, never an unproven "done".
- **One install = one notification and one card:** sending
  via RPI shows on the Home "Installing on the PS4" card
  with a clean name (no raw file name as the title); if the
  watcher detects the same title on the console it adopts
  the same notification/card with the proper name instead
  of duplicating. Whoever confirms first ends it; "New
  app/game installed" does not duplicate a tracked install,
  and reconnecting does not resume duplicate tracking.
- **Library in seconds:** while an install is active, the
  light check runs on a short cycle (10 s) and a confirmed
  completion refreshes the library right away — the new
  title shows up without a manual refresh and without
  waiting for the 1-minute cycle.
- **Honest background mode:** the persistent notification
  no longer resets to "Waiting for connection" on every
  reconnect, shows no ghost cover from a closed game, logs
  every state transition, and the "in the background" title
  is gone. Quick reconnects no longer re-fire
  payload/queue/watcher in a loop, and connect/disconnect
  paths are crash-hardened (errors become log lines).
- **Vice Neon icon:** neon cyan H, neon orange C slightly
  smaller than the H (shared baseline), dark purple theme
  background — launcher, notifications and large icon.
- **Wording:** no more "check the TV" — it's the PS4, in
  pt/en/es.

## v0.18.7 — 2026-12-21

PT: instalação direta via RPI nas duas portas. Payload 0.5.4
sem mudança, instala por cima da v0.18.6.

- **RPI nas duas portas:** forks novos do Remote Package
  Installer escutam na **12801** e o RPI clássico do flatz na
  **12800**. Antes o app só sondava a 12800, então um RPI novo
  aberto no console parecia "fechado" e a instalação caía para
  o FTP. Agora o app sonda as duas portas (12801 primeiro),
  usa a que responder para instalar e acompanhar o progresso
  da tarefa, e registra a porta no log ("RPI aberto na porta
  ..."), em Sistema e no relatório técnico. Fallback para FTP
  só quando nenhuma das duas responde.
- **RPI é app, não jogo:** o Remote Package Installer passa a
  ser classificado como app na biblioteca e nas notificações
  ("Novo app instalado"), mesmo com categoria de jogo no
  pacote.
- **Toque na notificação abre o app:** a notificação
  "jogando agora" não tinha ação de toque (tocar não fazia
  nada); agora abre o app, igual às de transferência,
  instalação, título novo e segundo plano. O alerta de
  superaquecimento em segundo plano também ganhou o toque.
- **Uma notificação "agora" só:** com o segundo plano ligado,
  a notificação persistente do serviço vira a única
  notificação de agora — título "Jogando agora: <jogo>" ou
  "No app agora: <app>", corpo com sessão monitorada e
  temperatura; sem jogo aberto, "HEN Companion conectado" +
  temperatura. A notificação separada "Jogando agora" não
  duplica mais nesse modo (com o segundo plano desligado, ela
  continua avisando, clicável).
- **Ícone HC novo:** letras HC com uma cor em cada (H azul
  elétrico, C rosa/violeta) no launcher (adaptativo no
  Android 8+), silhueta HC no ícone pequeno das notificações
  e HC colorido como ícone grande — na notificação "agora", o
  ícone grande é a **capa do jogo/app aberto** quando houver
  capa em cache.

EN: direct RPI install on both ports. Payload 0.5.4
unchanged, installs over v0.18.6.

- **RPI on both ports:** newer Remote Package Installer forks
  listen on **12801** and the classic flatz RPI on **12800**.
  The app used to probe only 12800, so a newer RPI open on the
  console looked "closed" and installs fell back to FTP. It now
  probes both ports (12801 first), uses whichever answers to
  install and track task progress, and logs the port (log,
  System and technical report). FTP fallback only when neither
  answers.
- **RPI is an app, not a game:** the Remote Package Installer
  is now classified as an app in the library and
  notifications, even when its package category says game.
- **Tapping a notification opens the app:** the "now playing"
  notification had no tap action (tapping did nothing); it now
  opens the app, like transfer, install, new-title and
  background notifications. The background overheating alert
  got the tap action too.
- **One "now" notification only:** with background mode on,
  the service's persistent notification becomes the single
  "now" notification — title "Now playing: <game>" or "In app
  now: <app>", body with monitored session and temperature;
  with nothing open, "HEN Companion connected" + temperature.
  The separate "Now playing" notification no longer duplicates
  it in that mode (with background mode off, it still alerts,
  tappable).
- **New HC icon:** HC letters with one color each (electric
  blue H, pink/violet C) on the launcher (adaptive on Android
  8+), HC silhouette as the small notification icon and the
  colored HC as the large icon — in the "now" notification,
  the large icon is the **open game/app cover** when a cached
  cover exists.

## v0.18.6 — 2026-12-21

PT: aba Sobre, changelog no diálogo de atualização e
temperatura em °C/°F. Payload 0.5.4 sem mudança, instala por
cima da v0.18.5.

- **Aba Sobre** em Mais: nome e versão instalada, assinatura
  do mantenedor (Pedro · iPedriNNz / V0id_ · Brasil), botões
  para o GitHub do projeto, reportar bug, reportar
  compatibilidade e verificar atualização, licença MIT e
  transparência sobre o uso de IA na geração/manutenção do
  código.
- **Changelog no diálogo de atualização:** ao detectar versão
  nova (checagem antes do payload ou manual), o diálogo mostra
  o que mudou nela antes de baixar, lido do CHANGELOG oficial
  do repositório com timeout curto e sem depender da API do
  GitHub. Se não carregar, avisa no próprio diálogo e o fluxo
  segue normal — recusar continua conectando e subindo o
  payload como sempre.
- **Temperatura em °C/°F:** °F por padrão quando o app está em
  inglês, °C nos demais idiomas; troca manual em
  Configurações, salva e registrada no log. Vale para Home,
  Sistema, notificação de segundo plano, alerta de
  superaquecimento, limiar configurável (guardado em °C por
  dentro, convertido na tela) e relatório técnico, que passa
  a declarar a unidade em uso.

EN: About tab, changelog in the update dialog and °C/°F
temperature. Payload 0.5.4 unchanged, installs over v0.18.5.
New About tab under More with the maintainer signature,
GitHub, bug/compatibility report links, update check, MIT
license and AI-use transparency. The update dialog now shows
what changed in the new version before downloading, read from
the official repository CHANGELOG with a short timeout and no
GitHub API dependence; if it cannot load, the dialog says so
and the flow continues normally. Temperature in °C/°F: °F by
default when the app is in English, manual switch in Settings
(saved and logged), applying to Home, System, background and
overheating notifications, the configurable threshold (stored
in °C internally, converted on screen) and the technical
report, which now states the unit in use.

## v0.18.5 — 2026-12-21

PT: correções do teste real da v0.18.4. Payload 0.5.4 sem
mudança, instala por cima da v0.18.4.

- Segundo plano não fica preso em "Aguardando conexão": sonda
  da notificação separada da checagem da biblioteca; estado
  compartilhado do app conectado (conectado + temperatura);
  sem FTP concorrente de fundo com o app conectado; falha da
  sonda logada com motivo e nova tentativa — sem desligar/
  ligar o FTP no console.
- Instalação acompanhada em tempo real (~7 s enquanto ativa):
  apareceu na biblioteca ou parou de crescer por ~45 s fecha
  o progresso e coloca concluído com nome e capa.
- Erro sempre avisa: timeout sem crescimento (10 min), teto
  absoluto de 15 min, pasta sumiu ou leitura FTP falhou geram
  notificação de erro com nome e motivo, matam o progresso e
  vão pro log. Nunca termina em silêncio.
- Acompanhamentos persistidos e reconciliados ao reabrir:
  título já instalado conclui na hora, progresso preso
  cancelado (ID estável por título).
- Refresh manual da biblioteca notifica igual ao automático
  (diff antes de gravar o cache; base não nasce do cache já
  com o título novo; reinstalação não é suprimida pelo dedupe
  de evento anterior). Tamanho 0/ilegível não renova timeout.
- Arquivo pequeno/homebrew sem nome legível não some mais:
  adiado na 1ª leitura, avisado pelo código se continuar
  presente (ou se estiver em `/user/app`).
- Conclusão de instalação dispara releitura da biblioteca
  (UI/cache) na hora; refresh durante leitura/transferência
  é agendado, não descartado. Checagem leve (só LIST
  app/patch) com duração no relatório técnico.
- Desinstalar e reinstalar avisa de novo: pasta que some de
  raiz que respondeu sai da base do vigia (título ignorado
  que some do console sai dos ignorados); remoção da
  biblioteca limpa o dedupe de 30 min e aviso suprimido
  não renova a janela.

EN: fixes from the real v0.18.4 test. Payload 0.5.4 unchanged.
Background notification no longer stuck on "Waiting for
connection" (probe separated from the library check, shared
connected state, no competing background FTP, logged probe
failures with retry). Installs tracked in real time (~7 s):
library appearance or ~45 s without growth closes progress
with a completion notice (name + cover). Errors always notify
(10 min no-growth timeout, 15 min hard cap, vanished folder,
failed FTP read) with name and reason. Tracked installs persist
and reconcile on reopen. Manual library refresh notifies like
the automatic one. Small/homebrew titles without a readable
name are notified by code instead of being ignored forever;
install completion triggers an immediate library re-read
(UI/cache) and refreshes during reads/transfers are queued,
not dropped. Light check (LIST app/patch only) duration is
reported in the technical report. Uninstalling and
reinstalling notifies again: vanished folders are pruned
from the watcher baseline (ignored titles that leave the
console are un-ignored), library removal clears the 30 min
dedupe, and a suppressed notice no longer renews it.

## v0.18.4 — 2026-12-21

PT: correção urgente do vigia de instalação. Payload 0.5.4 sem
mudança, instala por cima da v0.18.3.

- Título interno do sistema (CUSA00001, família NPXS) não é mais
  tratado como instalação nova; base/ignorados do vigia
  persistidos entre reconexões e atualizações — nada é
  re-detectado. Primeira varredura de cada raiz semeia as pastas
  existentes em silêncio.
- Uma notificação por título (app+patch+ext0), com o **nome** do
  jogo/app (param.sfo/param.json/biblioteca; código só se o nome
  for desconhecido, e atualiza quando o nome aparece). Pasta sem
  nome/categoria não notifica.
- Timeout de ~10 min sem crescimento cancela o progresso;
  notificações travadas de versão anterior são limpas ao abrir.
- Biblioteca confirmou o título instalado → notificação de
  progresso cancelada na hora, sem duplicar o aviso de novo
  jogo/app.
- Card **"Instalando no PS4"** na Home: capa, nome, tamanho
  observado e estado (detectado/instalando/concluído) ao vivo.
- Relatório técnico: seção Biblioteca com resumo/motivo e
  diagnóstico persistido.

EN: urgent install-watcher fix. Payload 0.5.4 unchanged, installs
over v0.18.3. Internal system titles (CUSA00001/NPXS) are no
longer treated as new installs; watcher baseline/ignored list
persist across reconnects/updates; one notification per title
with its name; ~10 min no-growth timeout; stuck-progress cleanup
on update; library confirmation cancels the progress
notification immediately; live "Installing on the PS4" Home card
(cover, name, observed size, state); Library section of the
technical report fixed.

## v0.18.3 — 2026-12-21

PT: sincronização automática da biblioteca com notificação de
título novo e de jogo/app atualizado (patch). Payload 0.5.4 sem mudança, instala por cima da
v0.18.2.

- **Novo na biblioteca:** a base de títulos conhecidos fica
  salva no celular (nasce do cache local na atualização, sem
  spam). Toda leitura da biblioteca — manual ou automática —
  compara com a base: título que não estava nela gera **uma**
  notificação com nome e capa; removido só entra no log.
- **Sincronização automática:** com o app aberto e conectado,
  checagem leve no intervalo configurado nas Configurações
  (desligado/1/2/5/10 min, padrão 1 min; só a biblioteca, sem
  varrer capturas/mods/troféus — só lista de pastas via FTP);
  mudou e o app está ocioso, a biblioteca relê e avisa o novo.
  Jogo instalado com o app fechado aparece como novo na próxima
  leitura, em vez de entrar calado na linha de base.
- **Segundo plano:** com o modo ligado (desligado por padrão),
  a checagem leve roda no mesmo intervalo mesmo minimizado;
  nome e
  capa só são buscados do título novo. Depende de o sistema não
  fechar o serviço — liberar o uso irrestrito de bateria ajuda
  (Samsung, em especial).
- O vigia de instalação no console já nasce com a base da
  biblioteca conhecida e checa em ~5 s, sem engolir instalação
  que termina logo ao conectar; vigia e biblioteca não
  notificam o mesmo título duas vezes.
- **Jogo/app atualizado:** a base guarda a versão de cada
  título (APP_VER, prioridade patch > app.db > param.sfo).
  Versão mudou numa sincronização (automática, manual ou
  segundo plano) gera uma notificação "Jogo atualizado:
  v1.05 → v1.06" / "App atualizado" com nome e capa; título
  novo distingue "Novo jogo instalado" de "Novo app
  instalado". Versão aparecendo onde era vazia entra em
  silêncio e leitura que falha nunca apaga a versão conhecida.
- **Atualização antes do payload:** ao abrir/conectar, checagem
  rápida (redirect, timeout curto; offline segue normal) e, se
  houver versão nova não dispensada, diálogo "atualizar agora
  ou continuar sem atualizar?" — o payload automático só é
  enviado depois da decisão; escolhendo atualizar, ele não é
  enviado nesta sessão.
- **Sem sessão fantasma no FTP:** antes de baixar/instalar a
  atualização, o app encerra limpo as conexões com o PS4
  (QUIT nas sessões FTP abertas, vigia/polling/segundo plano
  parados). Ao abrir, a conexão tem sonda fresca com retry
  (3 tentativas, backoff), estado "reconectando..." visível e
  re-descoberta automática se o IP salvo não responder — sem
  precisar desligar/ligar o FTP no console.
- **Relatório técnico:** ganhou modelo do celular, versão do
  Android, estado da bateria (liberado/restrito) e segundo
  plano ligado/desligado.

EN: automatic library sync with new-title and updated
game/app (patch) notifications.
Payload 0.5.4 unchanged, installs over v0.18.2.

- **New in your library:** the known-titles baseline is stored
  on the phone (seeded from the local cache on upgrade, no
  spam). Every library read — manual or automatic — diffs
  against it: a title that was not there raises **one**
  notification with name and cover; removals are log-only.
- **Automatic sync:** with the app open and connected, a light
  check at the interval set in Settings (off/1/2/5/10 min,
  default 1 min; library only, no captures/mods/trophies scan —
  FTP folder listing only); if something
  changed and the app is idle, the library re-reads and
  notifies. A game installed while the app was closed shows up
  as new on the next read instead of silently joining the
  baseline.
- **Background mode:** when enabled (off by default), the light
  check runs at the same interval even minimized; name and
  cover are
  fetched only for the new title. Depends on the system not
  killing the service — unrestricted battery use helps
  (Samsung especially).
- The console install watcher now seeds its baseline from the
  known library and checks within ~5 s, so an install finishing
  right after connecting is not swallowed; watcher and library
  never notify the same title twice.
- **Updated game/app:** the baseline stores each title's
  version (APP_VER, patch > app.db > param.sfo priority). A
  version change on any sync (automatic, manual or background)
  raises one "Game updated: v1.05 → v1.06" / "App updated"
  notification with name and cover; new titles distinguish
  "New game installed" from "New app installed". A version
  appearing where it was empty is stored silently and a failed
  read never erases the known version.
- **Update before payload:** on open/connect, a quick check
  (redirect, short timeout; offline just proceeds) and, if a
  new non-dismissed version exists, an "update now or continue
  without updating?" dialog — the automatic payload is only
  sent after the decision; choosing to update skips it for
  this session.
- **No ghost FTP session:** before downloading/installing an
  update, the app cleanly closes the PS4 connections (QUIT on
  open FTP sessions, watcher/polling/background stopped). On
  open, connecting uses a fresh probe with retry (3 attempts,
  backoff), a visible "reconnecting..." state and automatic
  rediscovery if the saved IP does not answer — no need to
  toggle FTP on the console.
- **Technical report:** now includes phone model, Android
  version, battery state (unrestricted/restricted) and
  background mode on/off.

## v0.18.2 — 2026-12-21

PT: notificações de transferência na área de notificações do
Android. Payload 0.5.4 sem mudança, instala por cima da v0.18.1.

- **Instalações/downloads iniciados pelo app:** progresso em
  andamento (%, MB, velocidade/ETA quando dá) e notificação de
  conclusão ou falha — .pkg via RPI acompanhando a tarefa
  (`task_id` + `get_task_progress`, parse defensivo; sem resposta
  legível, texto honesto de conferir na TV), .pkg via FTP
  ("enviado pro PS4" ≠ instalado), capturas, arquivos FTP e
  backup de saves baixados pro celular. Respeita o interruptor de
  notificações de transferências/instalações (ligado por padrão);
  toque abre o app.
- **Instalação/download iniciado direto no console:** com o app
  aberto e conectado, pasta nova em `/user/app` ou `/user/patch`
  gera notificação de detecção e acompanhamento pelo tamanho
  observado no disco, rotulado como estimativa e **sem %** (o PS4
  não expõe total nem API de tarefas; nada é inventado).
  Conclusão quando o tamanho estabiliza (~90s) e a biblioteca
  atualiza. Instalação feita com o app fechado não gera aviso.
- Notificações existentes (jogo aberto com capa, superaquecimento,
  segundo plano) conferidas: canais próprios, toque abre o app.
- **Checagem de atualização sem depender da API do GitHub:** a
  versão nova é lida pelo redirecionamento de `releases/latest`
  (a API sem login tem limite de 60/h e devolvia HTTP 403); a API
  vira só reserva. O APK baixado é conferido por pacote, versão
  da tag e assinatura igual à do app instalado antes de oferecer
  instalar. Checagem automática no máximo 1x a cada 6 h.
- **Sessão "jogando há" persistida:** se o sistema matar o app em
  segundo plano, o tempo não zera — retoma do início salvo se o
  mesmo jogo continuar aberto; se fechou/trocou, a sessão fecha na
  última observação. Configurações mostram o estado da bateria e
  oferecem liberar o uso irrestrito (recomendado no Samsung) para
  o segundo plano não ser fechado.

EN: transfer notifications in the Android notification area.
Payload 0.5.4 unchanged, installs over v0.18.1.

- **Installs/downloads started by the app:** ongoing progress
  (%, MB, speed/ETA when available) plus completion/failure
  notification — .pkg via RPI tracking the task (`task_id` +
  `get_task_progress`, defensive parsing; no readable reply means
  honest "check the TV" wording), .pkg via FTP ("sent to the PS4"
  ≠ installed), captures, FTP files and save backups downloaded
  to the phone. Respects the transfer/install notification switch
  (on by default); tap opens the app.
- **Install/download started directly on the console:** with the
  app open and connected, a new folder under `/user/app` or
  `/user/patch` raises a detection notification and is tracked by
  observed on-disk size, labeled as an estimate with **no %**
  (the PS4 exposes neither a total nor a task API; nothing is
  invented). Completion when the size is stable (~90s), then the
  library refreshes. Installs done while the app is closed raise
  no notification.
- Existing notifications (game opened with cover, overheat,
  background service) checked: proper channels, tap opens the app.
- **Update check no longer depends on the GitHub API:** the new
  version is read from the `releases/latest` redirect (the
  unauthenticated API is limited to 60/h and returned HTTP 403);
  the API is only a fallback. The downloaded APK is verified by
  package, tag version and signature matching the installed app
  before install is offered. Automatic check at most once per 6 h.
- **Persisted "playing for" session:** if the system kills the app
  in background, the timer does not reset — it resumes from the
  saved start if the same game is still open; if it closed or
  changed, the session closes at the last observation. Settings
  show battery state and offer unrestricted battery use
  (recommended on Samsung) so background mode is not closed.

## v0.18.1 — 2026-12-21

PT: atualização de correções defensivas + duas opções novas. Payload
0.5.4 sem mudança. **Na época, os dois bugs abaixo estavam com correção tentada e aguardando reteste. Atualização: o de 12.50 (issue #1) foi confirmado corrigido em 2026-12-23; o de capturas no 9.00 segue aguardando reteste.**

EN: defensive-fix update + two new options. Payload 0.5.4
unchanged. **At the time, both bugs below had a fix attempted and were awaiting retest. Update: the 12.50 one (issue #1) was confirmed fixed on 2026-12-23; the 9.00 captures one is still awaiting retest.**

### Correções tentadas / Fix attempts (aguardando reteste / awaiting retest)

- **App fecha ao selecionar `.pkg`** (relato: PS4 Slim, firmware
  12.50, GoldHEN v2.4b19, Poco F5/Android 15 — issue #1). Caminhos
  de crash ao pegar/enviar o arquivo blindados: erro visível + log
  em vez de fechar seco, permissão persistente do arquivo, nome de
  arquivo saneado. / **App closes when selecting a `.pkg`** (report:
  PS4 Slim, firmware 12.50, GoldHEN v2.4b19, Poco F5/Android 15 —
  issue #1). Crash paths when picking/sending the file hardened:
  visible error + log instead of a silent close, persistent file
  permission, sanitized file name.
- **Capturas em carregamento infinito** (relato: firmware 9.00, sem
  relatório técnico). Tetos de tempo na espera e na varredura, lista
  parcial aplicada, erro visível com tentar de novo, aviso de
  demora. / **Captures stuck on loading** (report: firmware 9.00, no
  technical report). Time caps on waiting and scanning, partial list
  applied, visible error with retry, slow-scan warning.

### Novidades / New

- **Manter em segundo plano (opcional, desligado por padrão):**
  notificação visível com botão Desligar, monitoramento leve de
  jogo/temperatura só com o payload já consentido; nunca envia
  payload. / **Keep in background (optional, off by default):**
  visible notification with a Turn off button, light game/
  temperature monitoring only with the already-consented payload;
  never sends the payload.
- **Atualização via GitHub:** confere a release oficial (1x ao abrir
  + botão em Mais), baixa só da release oficial, confere tamanho e
  SHA-256, instala só com toque do usuário. / **Update via GitHub:**
  checks the official release (once on open + button under More),
  downloads only from the official release, verifies size and
  SHA-256, installs only on user tap.

### Não testado ainda / Not yet tested

- Reteste dos dois bugs nos firmwares de quem relatou (9.00 e
  12.50). Se ainda falhar, manda o relatório técnico novo numa
  issue — é ele que fecha o diagnóstico. / Retest of both bugs on
  the reporters' firmwares (9.00 and 12.50). If it still fails,
  send a fresh technical report in an issue — that is what closes
  the diagnosis.

## v0.18.0 — 2026-12-18

Primeira versão pública. / First public release.
