# Changelog / Relatório de atualização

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

## v0.18.1 — 2026-12-21

PT: atualização de correções defensivas + duas opções novas. Payload
0.5.4 sem mudança. **Os dois bugs abaixo estão com correção tentada
e aguardando reteste de quem relatou — ainda não confirmados como
resolvidos.**

EN: defensive-fix update + two new options. Payload 0.5.4
unchanged. **Both bugs below have a fix attempted and are awaiting
retest by the reporters — not yet confirmed fixed.**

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
