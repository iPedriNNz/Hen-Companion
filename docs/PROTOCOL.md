# HEN Companion — Protocolo local / Local protocol

Especificação objetiva do que o app Android (`br.com.ps4companion.poc`, v0.19.3) conversa com um PS4 com GoldHEN ou nexHEN na rede local. Sem servidor, sem conta, sem nuvem. Payload opcional 0.5.4, só na memória, só com consentimento por versão.

## Portas

| Serviço | Porta | Uso |
|---|---|---|
| FTP do GoldHEN / nexHEN (ftpsrv) | 2121 | Biblioteca, capas, troféus (`trophy_local.db` + `-wal`), capturas, perfil, arquivos, saves, envio de `.pkg` |
| Remote Package Installer (RPI) | 12801 | Forks novos do RPI: instalar `.pkg` e acompanhar progresso |
| Remote Package Installer (RPI) | 12800 | RPI clássico (flatz): mesma função, porta antiga |
| BinLoader (GoldHEN / nexHEN) | 9090 | Envio do payload próprio (com consentimento) |
| Payload do HEN Companion | 9023 | Jogo aberto, usuário, firmware, espaço livre, temperatura CPU/SoC, abrir/trocar jogo |

Nunca exponha essas portas para a internet. Fora de casa, só via VPN na rede doméstica (seção abaixo).

## Uso remoto (fora de casa)

O app fala direto com o IP do PS4 na rede local, sem servidor e sem nuvem. Fora de casa, o caminho seguro é VPN na rede doméstica (ex.: Tailscale com subnet router, WireGuard no roteador): o celular entra na rede de casa e usa o mesmo IP local do console. Nunca faça port forward das portas 2121, 9090, 9023 ou 12801/12800 para a internet: FTP e BinLoader não têm autenticação forte e qualquer um poderia mexer no console. Wake-on-LAN não existe no app; console em repouso não acorda pelo HEN Companion, acorde pelo controle e o reenvio do payload segue manual e confirmado.

## Fluxo de instalação `.pkg`

1. Com payload ativo e RPI instalado no PS4, o app abre o RPI sozinho e aguarda a porta responder.
2. Sonda **12801** primeiro; se não responder, sonda **12800**; usa a que responder e registra a porta no log/relatório.
3. Sem payload, o RPI precisa já estar aberto no console.
4. Se nenhuma porta do RPI responder, **fallback FTP** (2121) e a tela diz isso. Erro nunca termina em silêncio.
5. Vários `.pkg` entram em fila sequencial, um depois do outro, cada item com nome.

## Progresso do RPI (`get_task_progress`)

O RPI responde os números de progresso em **hexadecimal**. Ler como decimal faz o progresso parecer zero para sempre (bug corrigido na v0.18.8). O parser aceita hex com ou sem aspas e reconcilia RPI + vigia de biblioteca para gerar **uma** notificação e **um** card por instalação, com nome do jogo, nunca código enquanto instala. Patch concluído avisa igual à instalação.

## Cache, reconexão e repouso

- Cache primeiro: biblioteca, troféus e mods abrem do cache do celular; atualização em segundo plano só do necessário, com concorrência limitada e fila visível em linguagem humana.
- Leitura zerada da biblioteca **não** apaga cache bom.
- Reconexão automática detecta o PS4 de volta na rede local; estado desconectado é honesto, sem ícone preso.
- **Sem Wake-on-LAN:** o repouso mata o payload e tentar subir de novo pode congelar o PS4. Reenvio de payload é só manual e confirmado, sempre sondando antes se a porta 9023 já responde, nunca por cima e nunca automático após o repouso.
- Consentimento do payload nunca é herdado entre versões; opção "Não, só o app" mantém o app completo sem payload.

## Compatibilidade (sem chute)

Testado em console real: 13.52 (desenvolvedor). Testado pela comunidade: 14.04, 13.02 e 12.50 (issue #1 corrigida e confirmada em 2026-12-23). Firmware 9.00: parcial, capturas aguardando reteste. nexHEN: testado em console real em 31/12/2026 no firmware 13.52 com a v0.19.3 e FTP ftpsrv (versão não exposta pelo console); FTP, biblioteca, troféus, mods, capturas, RPI na porta 12800, payload automático e temperatura funcionaram. GoldHEN segue o principal. Como compartilham a base FTP/RPI, é provável que rode nas outras versões de nexHEN também, sem garantia para todas. PS5/etaHEN: futuro experimental, nada implementado.

## Segurança e projeto

Ferramenta para o console do próprio usuário; não distribui, hospeda nem linka jogos e não embute binários de terceiros. Licença MIT. O projeto oficial não aceita PR/commit direto (só o mantenedor publica o APK oficial); forks são bem-vindos. Desenvolvimento com ajuda de IA, declarado nos READMEs; traduções novas sem revisão de nativo.
