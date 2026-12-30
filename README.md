[English](README.en.md) | Português | [Español](README.es.md)

# HEN Companion

<p align="center"><img src="docs/mascote-hen.png" alt="Mascote do HEN Companion" width="220"></p>

![Release](https://img.shields.io/github/v/release/iPedriNNz/Hen-Companion?style=for-the-badge&color=25D366&label=Release)
![Downloads](https://img.shields.io/github/downloads/iPedriNNz/Hen-Companion/total?style=for-the-badge&color=387EF5&label=Downloads)
![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![GoldHEN](https://img.shields.io/badge/PS4-GoldHEN-F5C518?style=for-the-badge)
![Licença](https://img.shields.io/badge/Licen%C3%A7a-MIT-blue?style=for-the-badge)
![Idiomas](https://img.shields.io/badge/Idiomas-pt%20%7C%20en%20%7C%20es%20%7C%20pl%20%7C%20ru%20%7C%20ar%20%7C%20it%20%7C%20fr%20%7C%20zh%20%7C%20ja%20%7C%20ko%20%7C%20de-9B59B6?style=for-the-badge)
![Visitas](https://komarev.com/ghpvc/?username=iPedriNNz-Hen-Companion&label=Visitas&color=FF6B35&style=for-the-badge)

Aplicativo Android open source para gerenciar o **seu próprio
PlayStation 4 desbloqueado (GoldHEN)** pelo celular, tudo pela
rede local da sua casa — sem servidor, sem conta e sem instalar
nada permanente no console.

O único programa que pode rodar no PS4 é um **payload próprio e
opcional**, de código aberto, que vive só na memória do console
(desligou, sumiu) e só é enviado com o seu consentimento explícito
— ver [Padrões combinados](#padrões-combinados-e-o-porquê-das-decisões).

> Ferramenta para o console do próprio usuário. O HEN Companion
> não distribui, hospeda nem linka jogos ou qualquer conteúdo
> protegido, e não embute binários de terceiros.

**Estado descrito neste README: v0.19.2** (versionCode 70, payload
0.5.4, sem mudança no payload). Abrir e trocar de jogo pelo celular

> **v0.19.2:** o RPI abre sozinho ao instalar `.pkg` quando está
> instalado e o payload está ativo (sem payload: RPI já aberto ou
> FTP), fila sequencial de vários `.pkg`, mods/plugins/cheats por
> jogo instalado com busca sem travar e carregamento com etapa e
> contagem, guia de troféus PowerPyx sem erro 404 com mapa de
> jogos, primeiros passos em 3 etapas, Ajuda com erros conhecidos,
> widget na tela inicial, histórico de temperatura com média e
> pico, notificação de patch concluído, app aberto avisado como
> "Aberto agora" (não como jogo), notificação persistente que não
> some ao limpar as outras, reconexão automática com estado
> desconectado honesto, leitura zerada da biblioteca não apaga o
> cache, troféus por usuário com detecção por ID, data/hora no
> fuso do celular e aviso quando o banco de troféus está antigo
> (com como atualizar), 12 idiomas no seletor (árabe com RTL, alemão novo),
> tema Grafite neon, limpeza visual geral sem textão nem jargão,
> segurar um jogo para favoritar, relatório sem travar e notas de
> atualização no idioma do app. Sem Wake-on-LAN: o repouso mata o
> payload, então reenviar é só manual e confirmado, sempre
> sondando antes se ele já responde. Payload 0.5.4 sem mudança,
> instala por cima da v0.19.1.
>
> **v0.19.1:** polonês novo e idioma pelo celular com fallback para inglês (língua sem suporte não cai mais no português; quem atualizar e estiver preso em outro idioma troca sozinho para o idioma detectado), troféu novo aparece e notifica (banco + arquivo companheiro `-wal`, vigia de 1 min), vigia de instalação corrigido após excluir jogo, capturas com seleção múltipla, mods/cheats sem itens do sistema por padrão, gráfico de temperatura da sessão, notificação de temperatura que sai sozinha ao esfriar, aviso único recomendando segundo plano + bateria irrestrita (botão para cada coisa e opção de negar), Home limpa (tocar foto/nome edita), fila FTP visível, aviso em pasta sensível do FTP, confirmação ao reenviar/desativar payload, indicador de rolagem e campo sem valor real some da tela. Payload 0.5.4 sem mudança, instala por cima da v0.19.0.
>
> **v0.18.8:** progresso da instalação via RPI corrigido — o RPI responde os números em **hexadecimal** e o app lia zero para sempre: a barrinha carregava sem fim e a conclusão saía ambígua. Agora o progresso é real (com log), **uma instalação gera uma notificação e um card na Home** (RPI e vigia reconciliados, sem duplicar nem "confira na TV" — é PS4), a biblioteca atualiza em segundos ao concluir e a notificação de segundo plano não fica presa em "Aguardando conexão" nem com capa fantasma. Ícone HC em pegada **Vice Neon**: H ciano, C laranja um pouco menor. Payload 0.5.4 sem mudança.
>
> **v0.18.7:** instalação direta via RPI nas **duas portas** — **12801** (forks novos do Remote Package Installer) e **12800** (RPI clássico do flatz): o app sonda as duas, usa a que responder para instalar e acompanhar o progresso, e registra a porta no log, em Sistema e no relatório técnico; fallback para FTP só quando nenhuma responde. O RPI também passa a contar como **app** (não jogo) na biblioteca e nas notificações, e o toque na notificação **"jogando agora"** (e no alerta de superaquecimento em segundo plano) agora abre o app. Payload 0.5.4 sem mudança.
>
> **v0.18.6:** aba **Sobre** em Mais (assinatura do mantenedor, GitHub, reportar bug/compatibilidade, verificar atualização, licença MIT e transparência de IA); o diálogo de atualização agora mostra **o que mudou na versão nova** antes de baixar (changelog oficial, carregado sem travar o fluxo — se não carregar, avisa e segue normal); temperatura em **°C/°F** — °F por padrão com o app em inglês, troca manual em Configurações valendo para Home, Sistema, notificações, limiar de superaquecimento e relatório. Payload 0.5.4 sem mudança.
>
> **v0.18.5:** segundo plano não fica preso em "Aguardando conexão" com o app conectado (sonda separada da checagem da biblioteca, estado compartilhado, sem FTP concorrente); instalação acompanhada em **tempo real** (~7 s enquanto ativa) — apareceu na biblioteca ou parou de crescer fecha o progresso e avisa concluído com nome e capa; **erro sempre avisa** (timeout, teto de 15 min, pasta sumiu, leitura falhou) com nome e motivo; fechar/reabrir reconcilia e não revive instalação pronta; refresh manual da biblioteca notifica igual ao automático; arquivo pequeno/homebrew sem nome legível é avisado pelo código em vez de sumir, a biblioteca se atualiza sozinha ao concluir uma instalação, e desinstalar/reinstalar o mesmo título avisa de novo (base do vigia podada quando a pasta some; dedupe limpo na remoção). Payload 0.5.4 sem mudança.

foram validados em console real na v0.18.0; a v0.18.1 traz correções
defensivas para os dois bugs conhecidos abaixo (**aguardando reteste**
nos firmwares de quem relatou), opção de manter o app em segundo
plano (desligada por padrão) e verificação de atualização pela
release oficial do GitHub. A v0.18.2 adiciona notificações de
transferência na área de notificações do Android: progresso e
conclusão/falha de instalações e downloads **iniciados pelo app**
(.pkg via RPI com progresso da tarefa quando o RPI informa, .pkg
via FTP com %/MB/velocidade, capturas, arquivos e backup de saves
baixados pro celular). Com o app aberto e conectado, ela também
detecta instalação/download iniciado direto no console (pasta nova
em `/user/app` ou `/user/patch`) e acompanha pelo tamanho observado
no disco — estimativa rotulada, sem % oficial, porque o PS4 não
expõe o total nem uma API de tarefas; instalação feita com o app
fechado não gera aviso. A checagem de atualização não depende
mais do limite da API do GitHub (HTTP 403), a sessão "jogando há"
sobrevive ao app ser fechado pelo sistema e as Configurações
oferecem liberar o uso irrestrito de bateria para o segundo plano.
A v0.18.3 sincroniza a biblioteca automaticamente: com o app
aberto e conectado, uma checagem leve no intervalo configurado
nas Configurações (desligado/1/2/5/10 min, padrão 1 min; só a
biblioteca, sem varrer capturas/mods/troféus) detecta título
novo instalado no console e notifica com nome e capa (uma vez
por título, distinguindo jogo de app: "Novo jogo instalado" /
"Novo app instalado"); a base guarda também a versão de cada
título, então patch instalado por cima de patch gera aviso
"Jogo atualizado: v1.05 → v1.06" (ou "App atualizado"); com o segundo plano ligado, a checagem roda no
mesmo intervalo mesmo com o app minimizado. A base de títulos
conhecidos fica salva no celular, então a primeira sincronização
não gera spam e jogo instalado com o app fechado aparece como
novo na próxima leitura. Ao abrir/conectar, o app confere atualização antes de enviar o
payload e pergunta se quer atualizar ou continuar; antes de
baixar/instalar a atualização, encerra limpo as conexões com o
PS4 (QUIT no FTP, vigia/polling parados) para não deixar sessão
fantasma no servidor do GoldHEN, e a conexão ao abrir tem
retry com backoff e re-descoberta automática se o IP salvo não
responder. O relatório técnico ganhou modelo do
celular, versão do Android, estado da bateria e do segundo plano.
Ver [CHANGELOG.md](CHANGELOG.md).

## Download

[![Baixar o APK](https://img.shields.io/badge/%E2%AC%87%EF%B8%8F_Baixar_o_APK-Release_mais_recente-25D366?style=for-the-badge)](https://github.com/iPedriNNz/Hen-Companion/releases/latest)

O APK oficial fica na [release mais recente](https://github.com/iPedriNNz/Hen-Companion/releases/latest) — baixe o `hen-companion-v*.apk`, instale no Android (8.0+) e conecte no seu PS4 com GoldHEN na mesma rede Wi-Fi de casa. Todas as versões ficam em [Releases](https://github.com/iPedriNNz/Hen-Companion/releases). **Baixe só daqui**: APK de fork ou de outro site não é o oficial (o porquê está em [Projeto oficial sem aceitar PR/commit](#projeto-oficial-sem-aceitar-prcommit--forks-bem-vindos)).

> 🛠️ **Deu algum problema? Manda o relatório técnico junto.**
> No app, toca no botão **Relatório técnico** (card do perfil na
> tela inicial), copia o texto que ele gera e cola junto na tua
> [issue](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose).
> Ele já mascara teu IP e não leva teu nome de usuário — e é ele
> que mostra firmware, desbloqueio, payload, serviços e o log do
> que aconteceu, sem tu precisar explicar tudo na mão. Problema
> relatado sem o relatório quase sempre volta com a pergunta:
> “manda o relatório aí”.

## Imagens

<p>
  <img src="docs/screenshots/inicio.jpg" width="240" alt="Tela inicial">
  <img src="docs/screenshots/biblioteca.jpg" width="240" alt="Biblioteca de jogos">
  <img src="docs/screenshots/trofeus.jpg" width="240" alt="Troféus">
</p>
<p>
  <img src="docs/screenshots/sistema.jpg" width="240" alt="Sistema e temperatura">
  <img src="docs/screenshots/notificacao.jpg" width="240" alt="Notificação de jogo aberto">
  <img src="docs/screenshots/instalar.jpg" width="240" alt="Instalar .pkg e payload">
</p>
<p>
  <img src="docs/screenshots/mods.jpg" width="240" alt="Mods, plugins e cheats">
  <img src="docs/screenshots/capturas.jpg" width="240" alt="Capturas do PS4">
</p>

## Para quem é

Para quem tem um PS4 com GoldHEN em casa e quer, do sofá ou de
outro cômodo: ver a biblioteca com capas, abrir/trocar de jogo sem
pegar o controle, acompanhar troféus, baixar capturas e saves,
instalar `.pkg` do celular e saber a temperatura do console —
sem depender de servidor de ninguém e sem expor o console para a
internet.

## Pra que serve na prática

- 🎮 **Abrir e trocar de jogo à distância** — o controle tá longe,
  tu tá no banheiro, no quarto ou na cozinha, a criança pediu pra
  trocar de jogo e ninguém quer levantar e ir até o console? Abre
  o app, toca no jogo e pronto: ele abre (ou troca, fechando o
  atual com confirmação) sem tu pegar o controle e sem OK na TV.
  Com notificação com a capa quando confirma.
- 👀 **“Jogando agora”** — a tela inicial mostra qual jogo tá
  aberto no console neste momento e há quanto tempo, com
  notificação quando abre/troca. Só não saiu nos prints acima —
  mas tá lá na tela inicial.
- 📚 **Biblioteca** — todos os jogos e apps instalados com capa,
  nome, tamanho, favoritos e busca, direto no celular. Dá pra ver
  troféus e tempo de cada jogo, fazer backup do save e gerar uma
  imagem da tua biblioteca pra compartilhar com a rapaziada.
- 📸 **Capturas** — as fotos e vídeos que tu tirou no PS4, direto
  no celular: assistir, baixar e **compartilhar a imagem ou o
  vídeo** no WhatsApp/redes sem pendrive, sem cabo e sem tirar o
  HD do console.
- 🏆 **Troféus** — o que tu já conquistou, o que falta, últimas
  conquistas e progresso por jogo, sem abrir o perfil no console.
- 📦 **Instalar `.pkg` pelo celular** — escolhe o arquivo no
  celular e manda instalar no PS4, sem copiar pra pendrive.
- 🗂️ **Arquivos FTP** — mexer nos arquivos do console pelo
  celular: navegar nas pastas, baixar, enviar, criar pasta,
  renomear e excluir (com confirmação e áreas críticas
  bloqueadas). É o gerenciador de arquivos do PS4 na tua mão.
- 🧩 **Mods, plugins e cheats** — ver o que já tá instalado no
  console, agrupado por jogo, e **ativar/desativar** cada um pelo
  celular, com confirmação — sem abrir menu no console.
- 🌡️ **Sistema** — temperatura do console, espaço livre, status
  dos serviços e alerta se esquentar demais.
- 🛠️ **Relatório técnico** — um botão junta tudo (firmware,
  desbloqueio, payload, log) pra copiar e mandar junto quando
  algo der problema.

## Funcionalidades (v0.19.2)

- **Descoberta na rede** — ao abrir, o app avisa na tela que vai
  procurar o PS4 na rede local (só dentro de casa). Achando um
  console, para de procurar na hora e conecta sozinho; se dois
  responderem quase juntos, pergunta qual é o seu. IP manual é só
  fallback. A Home mostra conectado/desconectado, IP e hora da
  última atualização.
- **Biblioteca** — títulos instalados com capa e nome real (nome
  resolvido somente leitura via FTP: `app.db`, `param.sfo`,
  `param.json`), abas Jogos | Apps | Todos, busca, favoritos,
  ordenação, tamanho (base + patch + DLC) e detalhe do jogo com
  troféus, tempo monitorado e backup de save. Cache primeiro: a
  tela abre com o que já foi lido e atualiza em segundo plano só
  o que mudou.
- **Abrir e trocar de jogo pelo celular** (com o payload opcional
  ativo) — botão de abrir no detalhe e atalho na capa. Se outro
  jogo estiver aberto, o botão vira "trocar" (⇄): a confirmação
  nomeia o jogo atual e o novo e avisa que progresso não salvo se
  perde; o payload fecha o atual, espera o console confirmar o
  fechamento e só então abre o outro — sem OK na TV. Se fechar
  falhar ou o jogo atual tiver mudado, nada é aberto por cima e o
  app explica em linguagem clara. Sucesso só é afirmado quando o
  "jogando agora" confirma, com notificação com capa.
- **Troféus** — banco local de troféus lido via FTP, somente
  leitura, fundindo **todos os usuários** do console (conquista em
  qualquer usuário conta, com a data mais recente): totais por
  grau, % e faltantes por jogo, lista com nome/descrição/data e
  seção de últimas conquistas. O banco nunca é enviado de volta.
  Troféus também podem ser vistos **por usuário**, com detecção
  por ID, data/hora no **fuso do celular** e aviso quando o banco
  de troféus está antigo, explicando como atualizar. O guia de
  troféus abre no **PowerPyx** sem cair em erro 404, com um mapa
  de jogos para achar o guia certo.
- **Capturas** — fotos e vídeos via FTP com miniatura, nome do
  jogo, tamanho, reprodução dentro do app (foto com zoom, vídeo
  progressivo), download e compartilhamento. Lista/metadados em
  cache leve; miniaturas sob demanda.
- **Instalar `.pkg`** — um ou vários de uma vez, numa **fila
  sequencial** com nome de cada item, sem encostar no console.
  Com o payload ativo, **basta o Remote Package Installer (RPI)
  estar instalado no PS4**: o HEN Companion abre o RPI sozinho ao
  instalar, escolhe o `.pkg` no celular e a instalação direta
  acontece com progresso real e notificação de conclusão — não
  precisa abrir nada manualmente no console. Sem o payload, o
  RPI precisa já estar aberto no console; se não estiver, o envio
  cai para FTP (abaixo), e a tela diz isso. O celular serve o arquivo por
  HTTP local (com Range); não feche o app enquanto ele serve.
  O app sonda as duas portas do RPI — **12801** (forks novos) e
  **12800** (RPI clássico do flatz) — e usa a que responder,
  registrando a porta no log. RPI não instalado, fechado nas
  duas ou não aceitou: fallback explicado na tela, enviando
  via FTP para `/data/pkg` (instalar depois pelo Package
  Installer do GoldHEN). Também envia payload `.bin`/`.elf`
  escolhido por você ao BinLoader, com confirmação antes.
- **Arquivos FTP** — navegar, buscar, ordenar, baixar com
  progresso, enviar do celular, criar pasta, renomear e excluir —
  excluir sempre com confirmação nomeando o item; áreas de
  sistema têm aviso reforçado e pastas críticas são bloqueadas.
- **Mods, plugins e cheats** — lista somente o que já está no
  console, agrupado **por jogo instalado** e casado pelo title
  ID, com busca que não trava a tela e carregamento mostrando a
  etapa e a contagem. Ativar/desativar (renomeia para
  `.disabled`) pede confirmação registrada no log. Nada é
  baixado da internet.
- **Backup de saves** — por jogo ou todos, para a pasta do app no
  celular, com gerenciamento dos backups.
- **Compartilhar biblioteca** — imagem pronta para compartilhar
  com grade de capas, perfil e contagem de jogos.
- **Perfil** — nome de exibição e foto tentados via FTP em todos
  os usuários; se o console não expõe (foto da PSN em console
  desbloqueado, por exemplo), inicial em círculo ou foto/nome
  manuais — nada inventado.
- **Sistema e temperatura** — status dos serviços (FTP, RPI,
  BinLoader), espaço livre, modelo, tempo ligado e, com o payload
  ativo, temperatura CPU/SoC no topo e em cards com faixa de cor,
  alerta de superaquecimento configurável, **histórico de
  temperatura com média e pico** da sessão e cooler rotulado
  como indisponível quando não há leitura real. Temperatura em
  **°C/°F**: °F por padrão com o app em inglês, troca manual em
  Mais → Configurações (vale para Home, Sistema, notificações,
  limiar de superaquecimento e relatório técnico).
- **Tempo de jogo monitorado** — com o payload ativo, sessões e
  notificação de "jogando agora". É o tempo monitorado pelo app
  desde a ativação, não o histórico total do jogo; sem payload,
  nada é estimado.
- **Teste de velocidade** — três medições separadas (internet do
  celular, rede local até o PS4, internet do PS4 via payload),
  somente ao tocar em Medir, com o servidor mostrado antes.
- **Log de ações e relatório técnico** — toda ação relevante
  (abrir/trocar jogo, instalar, payload, baixar/compartilhar,
  atualizações, conectar) entra com data/hora e resultado. Um
  único botão junta o diagnóstico completo para copiar/compartilhar
  (sem nome de usuário, IP mascarado), pedindo a versão do
  GoldHEN quando ela não é detectável — opcional, mas muito
  necessário para diagnosticar.
- **Temas e idiomas** — temas PS5 azul elétrico, PS4
  minimalista, Vice Neon e **Grafite neon**; **12 idiomas** no
  seletor — português, inglês, espanhol, polonês, russo, árabe
  (com layout **RTL**), italiano, francês, chinês, japonês,
  coreano e alemão — seguindo o idioma do celular (língua sem suporte cai
  no inglês), com troca manual e efeito imediato (trocar
  idioma/tema não desconecta). As notas de atualização também
  aparecem no idioma do app.
- **Primeiros passos e Ajuda** — ao abrir pela primeira vez, um
  guia de **3 passos** um de cada vez, antes de qualquer pedido
  de bateria, notificação ou payload; a tela de **Ajuda** explica
  os erros conhecidos (FTP desligado, RPI fechado, payload não
  ativo) com passo a passo e botão direto para resolver.
- **Widget na tela inicial** — widget do Android mostrando o
  estado do console e o jogo atual, sem abrir o app.
- **Notificações e reconexão** — patch concluído avisa igual à
  instalação; app aberto é avisado como **"Aberto agora"**, sem
  fingir que é jogo; a notificação persistente **não some ao
  limpar** as outras; e a **reconexão é automática**, com estado
  desconectado honesto quando o console não responde — nada de
  "conectado" de mentira.
- **Biblioteca protegida** — uma leitura zerada da biblioteca
  **não apaga o cache** bom que já estava no celular; e segurar
  um jogo na biblioteca **favorita** ele direto.
- **Limpeza visual** — telas revisadas sem textão nem jargão,
  relatório técnico que não trava a tela ao gerar.
- **Sem Wake-on-LAN** — de propósito: o repouso do PS4 mata o
  payload, e tentar subir de novo por cima pode travar o
  console. Acordar do repouso não é prometido; reenviar o payload
  é sempre **manual e confirmado**, sondando antes se ele já
  responde — nunca por cima, nunca automático.

## Com e sem o payload (ele é opcional)

Com medo do payload? Sem problema: ele é **opcional de verdade**.
Se tu tocar em **“Não, só o app”**, nada é enviado ao console —
nunca — e o app continua completo no que dá pra fazer pelos
serviços que o desbloqueio já expõe. O payload só entra se tu
aceitar, com aviso claro, e o aceite vale só para aquela versão.

| Recurso | Sem payload | Com payload |
|---|:---:|:---:|
| Descobrir e conectar no PS4 | ✅ | ✅ |
| Biblioteca com capas, favoritos e busca | ✅ | ✅ |
| Troféus e últimas conquistas | ✅ | ✅ |
| Capturas (foto/vídeo), download e compartilhar | ✅ | ✅ |
| Instalar `.pkg` (RPI ou FTP), fila sequencial | ✅ | ✅ |
| Abrir o RPI automaticamente ao instalar | ❌ (RPI já aberto ou FTP) | ✅ |
| Widget, primeiros passos, Ajuda e 12 idiomas | ✅ | ✅ |
| Arquivos FTP, mods/plugins/cheats | ✅ | ✅ |
| Backup de saves e compartilhar biblioteca | ✅ | ✅ |
| Log de ações e relatório técnico | ✅ | ✅ |
| Abrir e trocar de jogo pelo celular | ❌ | ✅ |
| Temperatura CPU/SoC e alerta de superaquecimento | ❌ | ✅ |
| “Jogando agora” e tempo de jogo monitorado | ❌ | ✅ |
| Nome do console/usuário e espaço livre pelo payload | ❌ | ✅ |
| Velocidade da internet do PS4 | ❌ | ✅ |

> ⚠️ **Kernel panic pode acontecer — e é normal na cena.**
> Em firmware/kernel diferente do testado (ou em outra versão do
> desbloqueio), o payload pode chamar um endereço que mudou e o
> console pode travar ou desligar (kernel panic). Isso é risco
> conhecido de qualquer homebrew/payload, não sinal de que o
> console quebrou: ele vive só na memória, não grava no sistema
> e não “bricka”. Religou, desbloqueou de novo, vida que segue.
> Se acontecer contigo num firmware ainda não testado, conta
> numa [issue de compatibilidade](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose)
> com o relatório técnico — é assim que a matriz de testados cresce.

## Como funciona

O app conversa direto com os serviços que o desbloqueio já expõe
na rede local. Não há servidor do projeto, conta ou nuvem: celular
e console na mesma rede doméstica.

| Serviço | Porta | Uso |
|---|---|---|
| FTP do GoldHEN | 2121 | biblioteca, capas, troféus, capturas, perfil, arquivos, saves, envio de `.pkg` |
| Remote Package Installer (RPI) | 12801 / 12800 | instalação direta de `.pkg` (12801 = forks novos, 12800 = RPI clássico; com o payload ativo basta o RPI estar instalado — o HEN Companion abre ele sozinho; sem payload, RPI já aberto ou FTP) |
| BinLoader do GoldHEN | 9090 | envio do payload próprio (com consentimento) e de payload escolhido pelo usuário |
| Payload do HEN Companion | 9023 | jogo aberto, usuário, firmware, espaço livre, temperatura, nome do console, abrir/trocar jogo, teste de velocidade do console |

Pré-requisitos: PS4 com GoldHEN ativo e FTP ligado
(*Configurações → GoldHEN → Servidores*), celular e console na
mesma rede. O IP do PS4 fica em *Configurações → Rede → Ver
status da conexão* — e o app procura sozinho antes de pedir.

> Segurança: o FTP do GoldHEN não tem senha. Use só na sua rede
> doméstica e **nunca exponha essas portas para a internet**
> (nada de abrir porta no roteador). Fora de casa, o caminho
> combinado é VPN na rede doméstica — ver padrões abaixo.

O payload próprio (`payload/`, código aberto, mesma licença MIT)
roda só na memória, escuta só na rede local e some ao desligar o
console: nada é instalado, nada é escrito em disco. Sem ele, tudo
que é FTP continua funcionando; ele acende "jogando agora", tempo
monitorado, temperatura, nome do usuário vindo do console e
abrir/trocar jogo.

## Hardware testado de verdade

Tudo abaixo foi testado em console e celular reais do
desenvolvedor, ao longo das versões até a v0.19.2. O que não está
nesta lista, não foi testado — está na lista de pendências.

| Item | Testado |
|---|---|
| Console | PS4 FAT |
| Firmware | 13.52 (`13.520.001`) |
| Desbloqueio | GoldHEN v2.4b18.12; servidor FTP do GoldHEN v2.2 (o banner FTP **não** é a versão do desbloqueio) |
| Celular | Samsung Galaxy M23 5G (Android). O app requer Android 8.0+ (minSdk 26), mas só foi testado nesse aparelho |
| Rede | Wi-Fi doméstico. Medições reais: celular ~25 Mbps; rede local até o PS4 ~26 Mbps / 13 ms; internet do PS4 ~15 Mbps — o gargalo é o Wi-Fi do console |

Validado nesse hardware, entre outros: descoberta na rede, FTP,
biblioteca com capas e nomes reais, troféus, capturas de foto
e vídeo, envio de `.pkg`, payload respondendo, temperatura
CPU/SoC, e **abrir e trocar de jogo pelo celular** (com
notificação com capa).

Detalhes desse ambiente:

- O RPI (12801 nos forks novos, 12800 no clássico) **só
  responde com o app Remote Package Installer aberto no
  console**. Com o payload ativo ele **não precisa ser aberto
  manualmente**: basta estar instalado, e o HEN Companion abre
  ele sozinho ao instalar `.pkg` (testado no console real, sem
  encostar no PS4). Sem o payload, o RPI precisa já estar aberto
  — senão a instalação cai para o FTP, e a tela diz isso. Ele
  não sobe sozinho com o GoldHEN. O app sonda as duas portas e
  usa a que responder.
- A foto de perfil da PSN **não é acessível via FTP** nesse
  console desbloqueado (ele não conecta na PSN nem deixa alterar
  a foto): o app mostra a inicial em círculo ou uma foto manual.
  Isso é limitação do ambiente, não bug do app.
- Payload é código rodando no console: como qualquer
  homebrew, um bug pode travar ou reiniciar o PS4. Ele vive só
  na memória e não grava no sistema, então não "bricka" — e só
  roda com o teu consentimento explícito, por versão.

### Matriz firmware × desbloqueio (estado v0.19.2)

Legenda: 🟢 testado em console real · 🟡 provável, aguardando teste · 🔴 não testado / experimental · ⚪ futuro

| Firmware | Desbloqueio | Estado |
|---|---|---|
| 14.04 | GoldHEN | 🟢 **Testado pela comunidade** (canal PSXP, em vídeo de apresentação em 22/12/2026: [Controle seu PS4 Desbloqueado pelo Celular!](https://youtu.be/VzMbqaU_VSs)) |
| 13.52 | GoldHEN v2.4b18.12 (FTP v2.2) | 🟢 **Testado** em console real (app v0.18.0 + payload até 0.5.4; abrir e trocar de jogo pelo celular validados) |
| 13.02 | GoldHEN v2.4b18.2 | 🟢 **Testado pela comunidade** (PS4 Slim; todos os recursos funcionando, relato de usuário em 19/12/2026) |
| 12.50 | GoldHEN | 🟢 **Testado pela comunidade** — PS4 Slim; o bug de fechar ao selecionar `.pkg` foi **corrigido e confirmado no reteste** de quem relatou (23/12/2026) |
| 9.00 | GoldHEN | 🟡 **Parcial** — app conecta, mas há 1 relato de tela de capturas ficando em carregamento (ver bugs conhecidos abaixo); correção tentada na v0.18.1, **aguardando reteste** no 9.00 |
| 13.52 | nexHEN | 🟡 Provável (mesmas portas FTP 2121/BinLoader 9090/RPI 12801/12800), **não testado** |
| Outros | GoldHEN/nexHEN/outros | 🔴 Experimental; banner desconhecido vai para o diagnóstico compartilhável |
| PS5 | etaHEN | ⚪ Futuro, só depois do PS4 redondo |

**🟢 Testados:** PS4 FAT · firmware 13.52 · GoldHEN v2.4b18.12 · Galaxy M23 5G · Wi-Fi doméstico. **Pela comunidade:** firmware 14.04 (PSXP, em vídeo) · PS4 Slim · firmware 13.02 · GoldHEN v2.4b18.2 (todos os recursos funcionando).

**🟡/🔴 Pendentes de teste da comunidade:** outros firmwares (inclusive reteste da v0.18.1 no 9.00) · nexHEN · PS4 Pro · outros celulares e versões do Android · outras versões do GoldHEN.

**🐛 Bugs conhecidos (correção tentada na v0.18.1, aguardando reteste):**

- **Firmware 9.00 — tela de capturas em carregamento:** 1 relato de usuário (19/12/2026) de que a galeria fica carregando ao conectar, sem relatório técnico. A v0.18.1 fecha os caminhos de carregamento infinito (teto de tempo, lista parcial, erro visível com tentar de novo), mas isso **ainda não foi confirmado** no 9.00 — está **aguardando reteste**. Se você está no 9.00, testa a v0.18.1 e conta pra gente numa [issue](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose) com o relatório técnico do app.

- ~~**Firmware 12.50 — app fecha ao selecionar `.pkg`**~~ ✅ **Corrigido e confirmado:** quem relatou (PS4 Slim, GoldHEN v2.4b19 — [issue #1](https://github.com/iPedriNNz/Hen-Companion/issues/1)) retestou em 23/12/2026 e confirmou que está corrigido, copiando o `.pkg` sem ativar o RPI no PS4.

Testou em algum desses? Conta pra gente numa [issue de compatibilidade](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose) — é assim que um item sai do pendente e entra no testado, sem chute.

### Testado pela comunidade

Relatos de usuários em consoles reais, com o nome de quem testou:

- ✅ **PSXP** — firmware **14.04**: testou e apresentou o app em vídeo ([Controle seu PS4 Desbloqueado pelo Celular!](https://youtu.be/VzMbqaU_VSs), 22/12/2026).
- ✅ **u/Outside_Salt_9372** — PS4 Slim, firmware **13.02**, GoldHEN v2.4b18.2: tudo funcionando perfeitamente; as notificações de instalação da v0.18.5 também foram confirmadas por ele.
- ✅ **u/Top_Ability_8252** — firmware **13.52**: funcionando perfeitamente.
- ✅ **u/NirmalAndy23** — PS4 Slim, firmware **12.50**, GoldHEN v2.4b19: retestou em 23/12/2026 e confirmou que o bug de fechar ao selecionar `.pkg` está corrigido ([issue #1](https://github.com/iPedriNNz/Hen-Companion/issues/1)).
- ⚠️ **u/euphorinc** — firmware **9.00**: tela de capturas ficando em carregamento; correção tentada na v0.18.1, **aguardando reteste**.

## Compatibilidade e pendências (não testado / experimental)

- **Outros firmwares de PS4** além do 14.04, 13.52 e 13.02 (comunidade): não testados. O
  payload usa chamadas que podem variar por firmware; o padrão é
  responder "não sei" (campo vazio/`-1`) em vez de crashar, e
  tratar tudo fora do 13.52 como experimental até a comunidade
  confirmar.
- **nexHEN no 13.52**: provável pelas mesmas portas
  (2121/9090/12801/12800), não testado. Outros desbloqueios/banners
  desconhecidos: experimental, identificados pelo banner FTP e
  registrados no diagnóstico.
- **PS4 Pro** e **outros celulares
  Android/versões do Android**: não testados. Requer Android 8.0+
  (minSdk 26).
- **PS5 com etaHEN** (FTP 1337): suporte futuro e experimental,
  só depois do PS4 redondo; nada implementado nem testado.
- **Leituras de hardware pendentes**:
  - RAM e CPU: investigadas (leitura real provável); entram como
    **opcional desligado por padrão**, só mostram se o usuário
    habilitar — ainda não implementadas/validadas.
  - VRAM: fora, sem API pública conhecida — sem inventar número.
  - Cooler/fan: sem API estável; a tela mostra "indisponível
    neste firmware" em vez de um número chutado.
  - Versão do GoldHEN: não é exposta pelo console (o banner v2.2
    é do servidor FTP); aparece só se uma fonte somente leitura a
    entregar ou se o usuário informar (rotulada como informada).
  - Nome/foto de perfil via FTP nem sempre acessíveis (foto da
    PSN é o caso conhecido); inicial/foto manual é o caminho
    honesto.
- **Fora do escopo atual** (prioridades futuras registradas,
  sem promessa de data): ~~instalar `.pkg` direto via RPI~~ ✅
  feito na v0.18.7 (duas portas, 12801/12800, confirmado no
  console) e ~~notificação de instalação pronta~~ ✅ feito na
  v0.18.5; desinstalar jogo remotamente, bem no final; conectar
  de fora de casa via VPN, por último; ~~aba Sobre com link do
  GitHub~~ ✅ feita na v0.18.6.

## Como compilar

Sem Gradle: build manual com `aapt2 + javac + d8 + zipalign +
apksigner`. Requer OpenJDK 17 e Android SDK (platform 34,
build-tools 34.0.0).

```bash
ANDROID_HOME=~/android-sdk ./build.sh
# gera hen-companion-v0.19.2.apk
```

O payload embutido fica em
`app/src/main/assets/hen-companion-payload.elf` (fonte em
`payload/`, toolchain e protocolo em `payload/README.md`). Sem
esse arquivo o app compila e funciona igual, só sem o payload — e
a tela avisa que ele não vem naquela versão, em vez de fingir.

O APK é assinado com `debug.keystore` (gerada na primeira
compilação se não existir). **Guarde essa chave e nunca a
publique**: atualizações instaladas por cima precisam da mesma
assinatura, e quem tem a chave assina como você.

## Estrutura do projeto

```
app/src/main/java/br/com/ps4companion/poc/
├── MainActivity.java    # interface (abas) e lógica do app
├── PayloadClient.java   # cliente do payload opcional (9023, BinLoader)
├── FtpClient.java       # cliente FTP mínimo (PASV, LIST, RETR, STOR)
├── HenDetector.java     # desbloqueio pelo banner FTP
├── TrophyReader.java    # leitura do trophy_local.db + diagnóstico
├── TrophyData.java      # modelo/interpretação dos troféus
├── PlaytimeStore.java   # sessões de tempo monitorado
├── PlaytimeNotifier.java# notificações de sessão/jogo
├── AppDbReader.java     # leitura do app.db (nomes/categorias)
├── SfoParser.java       # parser do param.sfo
├── ActionLog.java       # log de ações (data/hora + resultado)
├── ErrorLog.java        # últimos erros p/ diagnóstico
├── VideoStreamServer.java # streaming local de vídeo das capturas
├── ShareProvider.java   # compartilha a imagem da biblioteca
└── HenWidgetProvider.java # widget da tela inicial do Android
app/src/main/res/        # ícone, widget e strings em 12 idiomas (values, values-pt, values-en, values-es, values-pl, values-ru, values-ar, values-it, values-fr, values-zh, values-ja, values-ko, values-de)
app/src/main/assets/     # hen-companion-payload.elf (payload opcional)
payload/                 # fonte aberto do payload (main.c, Makefile, README)
build.sh                 # compilação manual, sem Gradle
```

## Padrões combinados e o porquê das decisões

Estas regras foram combinadas durante o desenvolvimento e valem
para qualquer versão futura. Não são gosto: cada uma nasceu de um
problema real ou de um risco concreto.

### Consentimento do payload nunca é herdado

Cada versão do payload pede **aceite novo, claro e específico**,
com aviso do que ele faz e opção real de negar. Aceite de versão
anterior não vale — nem aceite dado quando o recurso ainda era só
uma ideia.

Regra duradoura: **consentimento de risco nunca é herdado
entre versões** — risco novo pede aceite próprio, sempre.

### Payload opcional, com "Não, só o app" de verdade

Recusar salva a recusa: o app nunca envia, nunca pergunta de novo
a cada conexão e todo o resto funciona igual. Só reativa em
*Sistema → Payload*, passando pelo aviso completo de novo. E
consentimento dado não é payload rodando: o app verifica se ele
realmente subiu e oferece o botão **Reenviar payload** quando
permitido mas não ativo, com estado visível e registro no log.

### Nunca inventar número nem dado

Temperatura, espaço, tempo de jogo, versão do desbloqueio: sem
leitura real, a tela diz "indisponível"/"não verificado" — nunca
um número chutado. Dois casos clássicos:

- O banner "GoldHEN FTP server v2.2" é a versão do **servidor
  FTP**, não do desbloqueio; a versão do GoldHEN não é exposta
  pelo console e só aparece se uma fonte real a entregar ou se o
  usuário informar (rotulada como informada).
- Cooler sem API estável e VRAM sem API pública ficam fora da
  tela, com o motivo — em vez de um percentual inventado.

O mesmo vale para sucesso: abrir jogo só é "abriu" quando o
console confirma pelo "jogando agora"; timeout de envio do
payload não é veredito se ele responder depois; cache bom nunca é
apagado por uma leitura que falhou no meio.

### Log de ações de tudo

Toda ação relevante — abrir/trocar jogo, instalar, enviar
payload, baixar/compartilhar, atualizar, conectar, confirmar uma
ação destrutiva — entra no log com data/hora e resultado, e o log
vai no relatório técnico. Por quê: economizar tempo de
diagnóstico. Quando algo falha no console de alguém, o log conta
a história sem depender da memória de quem testou.

### Concorrência sempre limitada e com feedback visível

Nada de dezenas de conexões FTP ao mesmo tempo (isso já derrubou
listagens e travou o FTP do console em teste real): teto de
concorrência, fila sequencial onde importa e **sempre** um estado
visível — em fila, carregando, etapa X de Y, finalizado, parcial
ou falhou com motivo. "Atualizando…" eterno é bug, não estado.

### Prioridade da fila de segundo plano

Ao conectar, a atualização em segundo plano segue a prioridade
combinada: **1) biblioteca + troféus, 2) mods/plugins/cheats,
3) galeria por último** (a mais pesada). Cada etapa tem progresso
visível e teto de espera, e a fila pausa enquanto o usuário está
usando FTP, vídeo, instalação ou teste de velocidade.

### Cache primeiro, atualização em segundo plano

Abrir o app ou uma tela mostra o cache local na hora, antes de
qualquer rede; a atualização roda atrás, só busca o que mudou
(tamanho/data conferidos) e aplica o resultado quando termina.
Cache fresco não é relido à toa ao voltar do segundo plano.
Galeria guarda só lista/metadados leves; miniatura é sob demanda
com cache leve. Leitura parcial nunca regride o que já estava bom.

### Notificações ligadas por padrão, com interruptor inteiro

Notificação de jogo aberto (com capa e ícone próprio),
superaquecimento e demais avisos vêm **ligados por padrão** e
desliga quem quiser — o interruptor é da notificação inteira, não
só da imagem. Sucesso substitui a notificação de erro anterior do
mesmo pedido, em linguagem clara, sem código cru (código vai para
o log/relatório).

### Versão final sem detalhe técnico nem texto cru

Tela de usuário fala linguagem de usuário: nada de código de
erro, caminho interno ou texto de teste na interface. Todo o
detalhe técnico fica centralizado num **único botão de relatório**
(copiar/compartilhar), com validação fresca do que foi feito —
relatório não copia "sem dados ainda" do que nunca foi aberto sem
tentar ler antes. É a diferença entre ferramenta de
desenvolvimento e produto.

### UI dark moderna, sem texto encavalado ou cortado

Interface escura e moderna (azul elétrico estilo PS5, PS4
minimalista, Vice Neon e Grafite neon), ícones minimalistas, rótulos em
**linha única** — navegação que quebrava "Bibli-oteca" foi
reprovada em teste e corrigida. Botão sem altura fixa que corte a
segunda linha do rótulo também não passa. Antes de entregar tela:
conferir largura estreita, texto longo e estados
vazio/carregando/erro.

### Idiomas pelo celular, com troca manual

12 idiomas com paridade de strings: português (pt), inglês
(en), espanhol (es), polonês (pl), russo (ru), árabe (ar, com
layout RTL), italiano (it), francês (fr), chinês (zh), japonês
(ja), coreano (ko) e alemão (de). A tradução alemã foi feita
com ajuda de IA, sem revisão de nativo, igual às outras línguas
novas. Na primeira abertura o app usa o idioma do
celular se suportado; língua sem suporte cai no inglês. Quem
atualizar estando em outro idioma troca sozinho para o idioma
detectado do celular. A troca manual fica em Configurações
(seletor com os 12 idiomas), com efeito imediato e sem
desconectar do console. As notas de atualização são mostradas
no idioma atual do app.

### Package name mantido para atualizar por cima

O app nasceu "PS4 Companion" e virou **HEN Companion**, mas o
package name Android continua `br.com.ps4companion.poc` de
propósito: assim a versão nova atualiza por cima da instalada,
sem perder IP salvo, perfil, favoritos e cache — junto com a
mesma assinatura. Trocar o pacote seria instalação nova, não
atualização.

### `debug.keystore` fora do GitHub

A chave que assina o app fica só com o desenvolvedor, fora do
repositório (está no `.gitignore`). Quem tem a chave assina
atualizações como se fosse o projeto; publicar a chave é entregar
a identidade do app.

### Sem hospedar/linkar jogos nem binários de terceiros

O projeto gerencia o console do próprio usuário: não distribui,
hospeda nem linka jogos, não baixa mods/cheats da internet (só
lista o que já está no console) e não embute binário de terceiro
sem licença. O único binário embutido é o payload próprio, com a
fonte aberta ao lado para qualquer um compilar e conferir.

### Sem abrir FTP para a internet; fora de casa só via VPN

O FTP do GoldHEN não tem senha: expor 2121/9090/12801/12800/9023 para a
internet é entregar o console. O app é de rede local. Conectar de
fora de casa, quando existir, é via **VPN na rede doméstica**
(ex.: Tailscale num aparelho sempre ligado) — o PS4 não tem SSH,
e abrir porta no roteador está fora de cogitação.

### Projeto oficial sem aceitar PR/commit — forks bem-vindos

O repositório oficial não aceita pull request nem commit de
terceiros — **só o mantenedor faz commit e publica a release
oficial do APK**. Não é frescura, é segurança: este app conversa
com o PS4 da rapaziada e envia um **payload que roda dentro do
console**. Se código de desconhecido entrasse sem auditoria
completa, um trecho malicioso escondido num PR poderia rodar no
console de todo mundo que confia no projeto — e revisar código
alheio linha por linha, pra sempre, não é viável pra um projeto
de uma pessoa só. Preferimos ir atrás do bug nós mesmos e manter
o código seguro: **tudo que entra é escrito ou assumido pelo
mantenedor**, e a cadeia de confiança (consentimento do payload,
assinatura do APK, release) fica numa mão só.

Isso não fecha o projeto: a licença é **MIT** e **forks são
bem-vindos** — pegue o código, adapte, publique o seu, inclusive
loja ou ferramenta que converse com o Companion. Só não confunda:
**APK de fork ou de site de terceiros não é o oficial** — o
oficial é só o da [release deste repositório](https://github.com/iPedriNNz/Hen-Companion/releases/latest),
assinado sempre com a mesma chave. Issues e relatos com o
relatório técnico do app ajudam muito; a correção entra pela mão
do mantenedor.

### Avatar da PSN pode não ser acessível — e tudo bem

Em console desbloqueado sem conexão com a PSN, a foto de perfil
pode existir na tela do sistema mas não ser alcançável via FTP, e
nem dá para alterá-la no console. O caminho honesto é inicial em
círculo ou foto manual no app, com este aviso aqui para ninguém
abrir issue achando que é bug. Foto de outro usuário nunca é
usada como se fosse a sua, e placeholder vazio não é exibido como
foto.

### RAM/CPU opcionais e desligados por padrão; VRAM fora

Leitura de RAM/CPU foi investigada (real, provável) e a decisão é:
entra como **opcional desligado por padrão**, só aparece se o
usuário habilitar em Configurações — não é tão importante quanto
temperatura para jogar na cara de todo mundo. VRAM fica fora sem
API pública, e CPU por núcleo também por agora. Ordem combinada:
fechar abrir jogo e instalação, publicar, depois RAM/CPU como
cereja.

### Atualização via release do GitHub, só com toque

Desde a v0.18.1: o app consulta a última release no GitHub
oficial (1x ao abrir e pelo botão em Mais), compara a versão,
baixa o APK só da release oficial, confere tamanho e SHA-256 e
oferece instalar por cima (mesma assinatura, sem perder dados) —
**nunca sem o toque do usuário em atualizar**.

### PS5 só depois do PS4 redondo

Suporte a PS5 (etaHEN) é desejo registrado, como experimental, e
só depois que o PS4 estiver redondo no console real. Nada de
prometer compatibilidade que não foi testada.

## Próximas etapas

Sem promessa de data — na ordem de prioridade do projeto:

1. 🔔 ~~**Notificação de instalação pronta**~~ ✅ feito na v0.18.5
   (progresso, conclusão e erro, com nome e capa) e
   ~~**instalação `.pkg` direta via RPI**~~ ✅ feita na v0.18.7
   (duas portas 12801/12800, confirmada no console; progresso
   real e reconciliação com o vigia na v0.18.8).
2. 🌡️ ~~**Temperatura em °C/°F**~~ ✅ feita na v0.18.6 (°F por
   padrão em inglês, troca manual em Configurações) e
   ~~**aba Sobre**~~ ✅ feita na v0.18.6 (assinatura, GitHub,
   reportar bug/compatibilidade, MIT + transparência de IA).
3. 📊 **RAM/CPU opcionais** (desligados por padrão, só com
   leitura real).
4. 🗑️ **Desinstalar jogo remotamente** — bem no final, com
   confirmações reforçadas.
5. 🌐 **Conectar de fora de casa via VPN** na rede doméstica —
   por último, e nunca expondo o console à internet.
6. ⚪ **PS5 (etaHEN) experimental** — só depois do PS4 redondo.

## Testou no seu console? Achou um bug?

É nas [Issues](https://github.com/iPedriNNz/Hen-Companion/issues/new/choose) — tem formulário pronto pra cada caso:

- **Compatibilidade** — testou num firmware, modelo ou desbloqueio diferente? Conta o que funcionou (e o que não funcionou): modelo do PS4, firmware, desbloqueio e versão, versão do app, celular/Android. É isso que move um item de pendente para testado na matriz acima.
- **Bug** — descreve o que aconteceu e o que tu esperava, e **cola o relatório técnico do app** (botão de relatório na tela de Sistema; ele já mascara IP e não leva teu nome de usuário). Sem o relatório, diagnosticar vira chute — com ele, dá pra ir direto ao ponto.

O projeto oficial não aceita pull request nem commit de terceiros (o porquê está nos padrões acima), então issue bem relatada é a forma de contribuir: quem corrige é o mantenedor.

## Permissões do app e por quê

Todas ligadas ao funcionamento na tua rede e às opções que tu mesmo liga:

| Permissão | Por quê |
|---|---|
| Internet | Conversar com o PS4 na rede local (FTP, instalador remoto, payload) e medir a velocidade da internet do celular quando tu tocar em Medir. Não há servidor do projeto: nada sai da tua casa além desse teste que tu mesmo dispara. |
| Estado da rede / Wi-Fi | Saber se o celular está no Wi-Fi e procurar o console na rede local. |
| Notificações | Avisar jogo aberto/trocado, instalação e superaquecimento — ligadas por padrão, desligáveis nas configurações do app. |
| Segundo plano (foreground service) | Só se tu ligar a opção "manter em segundo plano" nas configurações (**desligada por padrão**): notificação visível com botão Desligar enquanto o app monitora jogo/temperatura. Desligou, parou. |
| Instalar pacotes | Só é pedida, com explicação, quando tu toca em instalar uma atualização baixada da release oficial do GitHub. O instalador do Android faz a confirmação final; nada instala sozinho. |

Sem conta, sem rastreamento, sem anúncios. O payload opcional só roda com o teu consentimento explícito, por versão.

## Transparência: uso de IA

Este projeto foi desenvolvido com ajuda de inteligência artificial na geração e na manutenção do código — o mantenedor define o que o app faz, testa em console real e decide o que entra, e a IA ajuda a escrever, revisar e corrigir o código. Isso é declarado aqui por transparência: o código é aberto, qualquer um pode ler, auditar e decidir por si. Usa quem quiser; quem não quiser usar código feito com ajuda de IA, tudo bem também — sem ressentimento.

## Licença

MIT — veja [LICENSE](LICENSE). Na prática: pode usar, copiar,
editar, distribuir e até usar comercialmente, desde que o aviso
de copyright e a licença acompanhem as cópias; sem garantia de
nenhum tipo. Forks bem-vindos e incentivados — o que o projeto
oficial não aceita é PR/commit de terceiros (ver padrões acima):
a release oficial do APK é só a publicada aqui pelo mantenedor.
