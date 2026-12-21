# Changelog / Relatório de atualização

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
