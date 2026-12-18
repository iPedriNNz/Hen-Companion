# Payload do HEN Companion

Payload próprio e open source (mesma licença MIT do app) que roda na
memória do PS4 depois do GoldHEN e responde ao app pela rede local:
jogo/app em primeiro plano (title ID), nome do usuário logado,
firmware, espaço livre, temperatura CPU/SoC e memória direta. Desligou o console, sumiu — nada é
instalado, nada é escrito em disco.

**É opcional.** O app funciona sem ele (tudo que é FTP continua);
o payload só acende monitoramento de tempo de jogo, "jogando agora"
e nome do usuário vindo do console. No app, a primeira conexão pede
consentimento com aviso claro e botão "Não, só o app"; negar nunca
envia e nunca pergunta de novo (só reativa em Sistema → Payload).

## Estado (honesto)

- **Compilado** em 2026-12-17: `hen-companion-payload.elf`, ELF PIE
  x86-64 de ~108 KB (0.5.4), embutido no app em
  `app/src/main/assets/hen-companion-payload.elf`.
- **0.2.1-safe e 0.3.0 testadas em console real** (13.52,
  GoldHEN v2.4b18.12, FTP v2.2, 2026-12-18): respondendo,
  usuário/jogo/firmware/espaço livre lidos, sem desligar. A
  **0.3.1** (temperatura) e a **0.4.0** (nome do console +
  SPEEDTEST) ainda não foram testadas: primeiro teste com jogo
  fechado. Outros firmwares/desbloqueios (ex.: nexHEN, mesmas
  portas) são experimentais até a comunidade confirmar.
- Temperatura (0.3.1): `sceKernelGetCpuTemperature(int *)` e
  `sceKernelGetSocSensorTemperature(int sensor, int *)` — os
  símbolos existem no libkernel (stubs do ps4-payload-dev/sdk) e a
  assinatura é a documentada pela cena (libPS4 do Scene-Collective
  declara `sceKernelGetCpuTemperature(uint32_t *)`; PSDevWiki lista
  os ioctls). Os headers do OpenOrbis **não** declaram essas
  funções, por isso a 0.3.0 mandava `-1`. Leitura defensiva:
  retorno != 0 ou valor fora de 0–120 °C vira `-1`.
- Cooler/fan vai como `-1`: investigado nos stubs do
  ps4-payload-dev/sdk, nos headers do OpenOrbis e no Scene SDK —
  **não há símbolo/API estável de fan duty** no libkernel
  disponível; o app mostra "indisponível neste firmware" em vez de
  inventar número.
- Memória direta total via `sceKernelGetDirectMemorySize`
  (declarada no `libkernel.h` do OpenOrbis).
- Nome do jogo vai vazio; o app resolve pelo title ID na
  biblioteca. ID online também vai vazio.
- Risco honesto: payload é código rodando no console. Bug pode
  travar ou reiniciar o PS4 (não grava no sistema, então não
  "bricka"). Ele escuta só na rede local e é somente leitura de
  estado: aceita `STATUS`/`PING`, `QUIT` (encerra só ele mesmo),
  `SPEEDTEST` (0.4.0, abaixo) e, na **0.5.0**, `LAUNCH
  <title_id>` (abre o título instalado via
  `sceLncUtilLaunchApp`, só por toque explícito do usuário no
  app, com consentimento novo e específico; title ID validado,
  resposta com o código do sistema). Nenhum comando de escrita
  em disco ou execução arbitrária. Na **0.5.4**, `SWITCH <novo>
  <atual_esperado>` fecha o big app atual com
  `sceSystemServiceKillApp(app_id, -1, 0, 0)` (assinatura
  OpenOrbis `SystemService.h`, uso documentado na cena), espera
  o app_id sumir (até 15 s) e só então lança o novo; se o atual
  não for o esperado ou o fechamento não confirmar, responde
  `current_changed`/`close_failed` e **não** lança por cima.
  Só por confirmação explícita do usuário no app, com
  consentimento novo e específico.
- **SPEEDTEST (0.4.0)**: o payload baixa um arquivo de teste
  público via HTTP a partir do PS4 para medir a internet do
  console. Só roda quando o usuário toca em Medir no app, com o
  servidor mostrado antes na tela e consentimento novo cobrindo
  esse acesso à internet. Padrão do app:
  `http://cachefly.cachefly.net/100mb.test` (arquivo público da
  CacheFly; editável, só HTTP — o payload não tem TLS). Limites
  duros no payload: porta 80, host público (IP privado/loopback
  recusado), máximo 32 MB, timeout máximo 20 s, cancelável pelo
  app, bytes descartados, nada gravado em disco. Upload para a
  internet não existe (sem endpoint público seguro).

## Toolchain (origem e versão)

- **ps4-payload-dev/sdk** (open source, GPLv3+), commit
  `ec404898c2829712d9b774cbf5ee6ad5c388a949` (2026-12-05), que lista
  offsets até o firmware 14.04, com 13.52 ainda não confirmado pela
  comunidade do SDK. Requer clang-18/lld-18.
- Assinaturas conferidas contra os headers da **OpenOrbis PS4
  Toolchain v0.5.4** (release oficial
  `toolchain-llvm-18.tar.gz` do GitHub OpenOrbis, SHA-256
  `3c7cd5bb593ca74fa1c13fd59f3938dc0fc07985167f7275063019e63abe4526`):
  `sceSystemServiceGetAppIdOfBigApp`, `sceUserServiceInitialize`,
  `sceUserServiceGetForegroundUser`, `sceUserServiceGetInitialUser`,
  `sceUserServiceGetUserName`, `sceKernelGetAppInfo`,
  `sceKernelGetSystemSwVersion`.
- Formato: ELF PIE para o payloader do GoldHEN (porta 9090 nas
  versões novas do GoldHEN) / elfldr (9021). GoldHEN antigo que só
  aceita `.bin` flat não carrega este arquivo — nesse caso o app
  mostra que o payload não respondeu e segue só no FTP.

## Como compilar do zero

```console
git clone https://github.com/ps4-payload-dev/sdk.git
cd sdk && make DESTDIR=$HOME/ps4-payload-sdk install
export PS4_PAYLOAD_SDK=$HOME/ps4-payload-sdk
cd payload && make        # -> hen-companion-payload.elf
cp hen-companion-payload.elf ../app/src/main/assets/
```

## Protocolo (app ↔ payload)

- TCP, porta **9023**, rede local apenas.
- O app envia uma linha: `STATUS\n` (ou `PING\n`).
- O payload responde **uma linha JSON** e fecha a conexão:

```json
{"app":"hen-companion","version":"0.4.0","title_id":"CUSA00411","title_name":"","user_name":"Pedro Luiz","online_id":"","firmware":"13.520.001","temp_c":62,"soc_temp_c":60,"fan_percent":-1,"free_bytes":123456789,"total_bytes":987654321,"direct_mem_bytes":6442450944}
```

Campos desconhecidos vão vazios/`-1`. O app só aceita resposta com
`"app":"hen-companion"`.

## Segurança

- Só leitura de estado do sistema; não escreve em disco. A única
  exceção de rede é o `SPEEDTEST` acima, disparado pelo toque do
  usuário no app, com servidor visível e limites duros.
- O app só envia este payload (asset próprio, código neste
  diretório) com consentimento salvo do usuário, verifica antes se
  ele já responde e nunca abre conexão vazia no BinLoader.
- Código público e explícito: qualquer pessoa compila do zero e
  confere que o arquivo no app bate com esta fonte.

## Incidente v0.12 e versão segura 0.2.1-safe (2026-12-18)

No primeiro teste real, o PS4 do desenvolvedor (13.52) desligou ao
abrir o app v0.12, sem ele lembrar de ter permitido o payload.
Auditoria encontrou falha de consentimento: a v0.11 já tinha fluxo
de aceite quando ainda não havia binário real, e a v0.12 reusava a
mesma chave `payload_consent` — um "sim" antigo podia autorizar o
envio do payload real sem novo aviso. Correção na v0.12.1:
consentimento vinculado à versão do payload
(`payload_consent_version`), aceite antigo ignorado, payload
desligado por padrão, e o botão em Sistema abre o aviso completo
em vez de gravar consentimento direto.

A causa do desligamento em si não pôde ser provada sem o console.
Por precaução, o payload 0.2.1-safe remove todas as chamadas
`sce*` não validadas (usuário, jogo em primeiro plano, firmware):
`PING` responde JSON mínimo sem leitura de sistema e `STATUS` lê
apenas `statvfs("/user")`. Jogo/usuário/temperatura voltam
vazios/-1 até cada leitura ser validada isoladamente.

## v0.3.0 — leituras novas, uma a uma (2026-12-18)

A 0.2.1-safe foi validada em console real (PS4 13.52): aviso de
consentimento apareceu, envio com aceite explícito, payload
respondendo, espaço livre lido, console não desligou. A 0.3.0
adiciona, nesta ordem e cada uma isolada/defensiva (erro vira
campo vazio/-1):

a. **Usuário logado** — `sceUserServiceInitialize` uma única vez
   (preguiçoso, só no primeiro `STATUS`; `PING` não toca em
   serviço nenhum), `sceUserServiceGetForegroundUser` com
   fallback `sceUserServiceGetInitialUser`, e
   `sceUserServiceGetUserName`.
b. **Jogo/app em primeiro plano** — `sceSystemServiceGetAppIdOfBigApp`
   + `sceKernelGetAppInfo` do processo dono do app_id (varredura
   sysctl igual ao sample `ps` do SDK, só quando o app_id muda;
   title ID validado no formato 4 letras + 5 dígitos).
c. **Firmware** — `sceKernelGetSystemSwVersion`, lido uma vez e
   cacheado.
d. **Temperatura/cooler** — sem API pública estável nos headers;
   segue `-1`, nada inventado.

Assinaturas conferidas contra OpenOrbis v0.5.4 (`UserService.h`,
`SystemService.h`, `libkernel.h`, `_types/kernel.h`); link com
`-lSceSystemService -lSceUserService`, mesmo padrão do sample
`browser` do ps4-payload-dev/sdk. Risco de cada leitura nova: é
chamada interna do sistema não validada neste firmware — se uma
delas derrubar o console, o relato do teste isola a próxima
versão removendo a suspeita. Novo consentimento explícito no app
é obrigatório (aceite da 0.2.1-safe não vale).

### Troca de versão sem reiniciar (QUIT)

O payload responde sua versão em `STATUS`/`PING`. Se a versão
respondendo for diferente da embutida no app, o app **nunca envia
a nova por cima**: mostra versão respondendo × embutida no
diagnóstico, manda `QUIT` (encerra somente o próprio payload,
nenhum outro comando existe), confere com novo probe e só envia a
nova — com consentimento da nova versão — se a porta liberar.
Versões antigas sem `QUIT` (0.2.1-safe) ignoram o comando e
continuam respondendo: nesse caso o caminho seguro é reiniciar o
PS4 (payload só vive na memória), e o app orienta isso.

## v0.4.0 — nome do console e SPEEDTEST (2026-12-18)

- `console_name` no JSON via `gethostname()` (POSIX, somente
  leitura); lixo/ausência vira vazio e o app usa nome local
  editável.
- Comando `SPEEDTEST host porta caminho max_bytes timeout_ms`:
  resolve o host, recusa IP privado, conecta na porta 80, mede
  latência de conexão e baixa com `Range` até o teto, emitindo
  linhas JSON `speed_progress` e uma `speed_result` (ou
  `speed_error`). Cancelamento: app manda `CANCEL` ou fecha a
  conexão; o payload percebe no laço de download.
- Novo consentimento explícito no app é obrigatório: o aviso
  explica o acesso à internet só pelo botão, com o servidor
  mostrado antes. Aceite da 0.3.1 não vale.
