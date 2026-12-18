/*
 * Payload do HEN Companion (open source, MIT) — v0.5.4.
 *
 * v0.5.4: comando SWITCH <novo> <atual_esperado> — troca
 * forcada pedida e confirmada pelo usuario no app: fecha o
 * big app em primeiro plano com sceSystemServiceKillApp
 * (assinatura OpenOrbis SystemService.h: appid, opt, method,
 * reason; uso da cena KillApp(app_id, -1, 0, 0), sem core
 * dump), espera o app_id sumir (ate 15 s) e SO ENTAO lanca o
 * novo. Se o titulo atual nao for o esperado, se o fechamento
 * falhar ou nao confirmar, NAO lanca por cima: responde erro
 * claro (current_changed/close_failed) com diagnostico.
 * Consentimento novo e especifico no app.
 *
 * v0.5.3: sceLncUtilLaunchApp retorna o app id de runtime
 * (>= 0) em caso de sucesso; so retorno negativo e erro.
 * A v0.5.2 tratava app id positivo como falha e ainda chamava
 * sceSystemServiceLaunchApp por cima (segundo pedido, aviso de
 * troca na TV e timeout no app, com o jogo ja aberto). Agora
 * rc >= 0 e sucesso e a chamada reserva so roda se rc < 0.
 * Troca de jogo: NAO matamos o jogo atual (sceSystemServiceKillApp
 * existe, mas opt/method/reason nao sao documentados; matar
 * processo com parametros chutados e risco desnecessario) —
 * o aviso do proprio PS4 na TV continua, e o app avisa antes.
 *
 * v0.5.2: sceUserServiceInitialize retornava 0x80960003
 * (SCE_USER_SERVICE_ERROR_ALREADY_INITIALIZED, errors.h da
 * OpenOrbis) no console real: o servico ja estava de pe e o
 * payload tratava como falha, respondendo no_user sem nem
 * tentar os getters. Agora ALREADY_INITIALIZED conta como
 * sucesso, a inicializacao usa params com priority
 * ORBIS_KERNEL_PRIO_FIFO_LOWEST (padrao dos samples OpenOrbis)
 * e os getters sao tentados mesmo se o init recusar. Se o
 * sceLncUtilLaunchApp falhar, tenta sceSystemServiceLaunchApp
 * com o mesmo param; os dois codigos vao no diagnostico.
 *
 * v0.5.1: corrige o user_id do LAUNCH. ID de usuario valido
 * e qualquer valor != -1 (ORBIS_USER_SERVICE_USER_ID_INVALID);
 * a v0.5.0 rejeitava id negativo e respondia no_user (-2)
 * mesmo com usuario logado. Ordem agora: foreground ->
 * lista de logados (GetLoginUserIdList) -> inicial, com
 * reinicializacao unica se nada responder; codigos de cada
 * tentativa vao no JSON de diagnostico (sem o id).
 *
 * v0.5.0: comando LAUNCH <title_id> — abre um jogo/app
 * instalado a pedido EXPLICITO do usuario no app (toque em
 * Abrir), via sceLncUtilLaunchApp (assinatura e LncAppParam
 * dos headers OpenOrbis SystemService.h/_types/sys_service.h;
 * simbolo no stub libSceSystemService do ps4-payload-dev/sdk,
 * ja linkado). Title ID validado (4 letras + 5 digitos),
 * user_id do usuario em primeiro plano, flag
 * LaunchApp_SkipSystemUpdate. Resposta JSON com o codigo de
 * retorno; o app confirma sucesso pelo STATUS ("jogando
 * agora" muda). Consentimento novo e especifico no app:
 * aceitar versao anterior NAO ativa esta. Fora o LAUNCH,
 * continua somente leitura.
 *
 * Historico de validacao em console real (PS4 13.52, GoldHEN):
 *  - v0.2.0 (nunca consentida de verdade; ver incidente no README)
 *    derrubou o console com leituras sce* nao validadas.
 *  - v0.2.1-safe (so statvfs) foi enviada com aceite explicito em
 *    2026-12-18: formato ELF, BinLoader, TCP 9023 e statvfs
 *    validados; console nao desligou.
 *  - v0.3.0: adiciona as leituras UMA A UMA, na ordem de
 *    menor risco, cada uma isolada e defensiva — retorno de erro
 *    vira campo vazio/-1, nunca derruba o payload:
 *      a. usuario logado (nome de exibicao);
 *      b. jogo/app em primeiro plano (title ID);
 *      c. firmware;
 *      d. temperatura/cooler: na 0.3.0 seguiu -1 (headers do
 *         OpenOrbis nao declaram a API).
 *  - v0.3.1: temperatura via sceKernelGetCpuTemperature /
 *    sceKernelGetSocSensorTemperature — simbolos existem no
 *    libkernel (stubs do ps4-payload-dev/sdk) e a assinatura
 *    int (int *celsius) / int (int sensor, int *celsius) e a
 *    documentada pela cena (libPS4 do Scene-Collective declara
 *    sceKernelGetCpuTemperature(uint32_t *)). Leitura defensiva:
 *    retorno != 0 ou valor fora de 0..120 vira -1. Fan/cooler:
 *    SEM API estavel (nenhum simbolo de fan duty no libkernel
 *    dos stubs) — segue -1 honesto. Memoria direta total via
 *    sceKernelGetDirectMemorySize (OpenOrbis libkernel.h).
 *    PING nao toca em nenhum servico do sistema. STATUS inicializa
 *    o UserService uma unica vez (preguicoso, so no primeiro
 *    STATUS) e trata todo retorno.
 *
 * v0.4.2: nome do console via registry,
 * sceRegMgrGetStr(SCE_REGMGR_ENT_KEY_SYSTEM_nickname =
 * 0x2050000, libSceRegMgr; assinatura no RegMgr.h da OpenOrbis,
 * chave na lista de registry da PSDevWiki). Leitura defensiva:
 * erro/lixo vira vazio. Versao do GoldHEN: nenhuma API/sysctl/
 * arquivo confiavel expoe (config.ini/plugins.ini sem versao;
 * a linha da tela de Informacoes e injetada pelo GoldHEN na UI,
 * sem fonte legivel) — o app sonda :9090/status e mantem campo
 * manual rotulado; nunca chutar.
 *
 * v0.4.1: tempo ligado (sysctl kern.boottime), modelo
 * (sysctl hw.model) e nome do console tambem via sysctl
 * kern.hostname — leituras POSIX/FreeBSD somente leitura,
 * defensivas (erro vira vazio/-1). CPU/memoria em uso e cooler
 * seguem SEM API estavel: nao inventados.
 *
 * v0.4.0: nome do console via gethostname() (POSIX, somente
 * leitura) e comando SPEEDTEST: download HTTP de teste a partir
 * do PS4, SOMENTE quando o usuario toca no botao no app (o app
 * mostra o servidor antes; consentimento novo cobre o acesso a
 * internet). Limites duros no payload: porta 80, host publico
 * (IP privado/loopback recusado), maximo 32 MB, timeout maximo
 * 20 s, cancelavel pelo app, nada gravado em disco. Upload para
 * internet NAO existe (sem endpoint publico seguro) — o app
 * declara indisponivel em vez de inventar.
 *
 * Somente leitura de estado: aceita STATUS/PING na porta 9023 e
 * nao escreve em disco. Excecoes, todas a pedido do usuario:
 * QUIT encerra SOMENTE este payload, SPEEDTEST acima e LAUNCH
 * (0.5.0) abre o titulo que o usuario tocou para abrir.
 * Assinaturas conferidas contra os headers da OpenOrbis PS4
 * Toolchain v0.5.4 (UserService.h, SystemService.h, libkernel.h,
 * _types/kernel.h) e os samples do ps4-payload-dev/sdk
 * (samples/ps, samples/browser).
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>
#include <unistd.h>
#include <sys/types.h>
#include <sys/socket.h>
#include <sys/statvfs.h>
#include <sys/sysctl.h>
#include <sys/user.h>
#include <netinet/in.h>
#include <arpa/inet.h>
#include <netdb.h>
#include <time.h>
#include <errno.h>
#include <sys/select.h>
#include <sys/time.h>

#define PAYLOAD_PORT 9023
#define PAYLOAD_VERSION "0.5.4"

/* ---- Assinaturas sce* (OpenOrbis v0.5.4) ---- */
int32_t sceUserServiceInitialize(void *params);
int32_t sceUserServiceGetForegroundUser(int32_t *user_id);
int32_t sceUserServiceGetInitialUser(int32_t *user_id);
typedef struct { int32_t user_id[4]; } login_user_id_list_t;
int32_t sceUserServiceGetLoginUserIdList(
    login_user_id_list_t *list);
int32_t sceUserServiceGetUserName(int32_t user_id, char *out_name,
                                  size_t max_size);
int32_t sceSystemServiceGetAppIdOfBigApp(void);
/* Lancamento de titulo (OpenOrbis SystemService.h). LncAppParam
 * (_types/sys_service.h, credito LightningMods): size, user_id,
 * app_opt, crash_report, LaunchAppCheck_flag. */
typedef struct {
    uint32_t size;
    uint32_t user_id;
    uint32_t app_opt;
    uint64_t crash_report;
    int32_t check_flag;
} lnc_app_param_t;
int32_t sceLncUtilLaunchApp(const char *title_id,
                            const char *argv[],
                            lnc_app_param_t *param);
int32_t sceSystemServiceLaunchApp(const char *title_id,
                                  const char *argv[],
                                  lnc_app_param_t *param);
/* Fechar app (OpenOrbis SystemService.h). Uso documentado na
 * cena: KillApp(app_id, -1, 0, 0) fecha sem dialogo/core dump. */
int32_t sceSystemServiceKillApp(uint32_t appid, int32_t opt,
                                int32_t method, int32_t reason);
/* RegMgr.h (OpenOrbis): leitura de string do registry. */
int32_t sceRegMgrGetStr(int32_t option_id, char *out_string,
                        size_t string_length);

/* OrbisAppInfo (_types/kernel.h): AppId, Unk, unk0x8, AppType,
 * TitleId[10], unk0x1A. Mesmo layout do app_info_t do sample ps
 * do ps4-payload-dev/sdk (title_id[14] la; aqui 10 + padding). */
typedef struct {
    int32_t app_id;
    int32_t unk;
    char unk0x8[0x4];
    int32_t app_type;
    char title_id[10];
    char unk0x1a[0x2e];
} app_info_t;
int32_t sceKernelGetAppInfo(pid_t pid, app_info_t *info);

/* OrbisKernelSwVersion (_types/kernel.h), tamanho 0x28. */
typedef struct {
    size_t size;
    char version_string[0x1c];
    uint32_t version;
} kernel_sw_version_t;
int32_t sceKernelGetSystemSwVersion(kernel_sw_version_t *version);
/* Temperatura (libkernel): simbolos nos stubs do
 * ps4-payload-dev/sdk; assinatura documentada pela cena. */
int32_t sceKernelGetCpuTemperature(int32_t *out_celsius);
int32_t sceKernelGetSocSensorTemperature(int32_t sensor,
                                         int32_t *out_celsius);
size_t sceKernelGetDirectMemorySize(void);

/* Escape minimo para string JSON (nome de usuario pode ter
 * aspas/barra/controle). Bytes UTF-8 passam direto. */
static void json_escape(const char *in, char *out, size_t out_size) {
    size_t o = 0;
    if (out_size == 0) return;
    for (size_t i = 0; in[i] != '\0' && o + 2 < out_size; i++) {
        unsigned char c = (unsigned char)in[i];
        if (c == '"' || c == '\\') {
            out[o++] = '\\';
            out[o++] = (char)c;
        } else if (c < 0x20) {
            if (o + 7 >= out_size) break;
            o += (size_t)snprintf(out + o, out_size - o, "\\u%04x", c);
        } else {
            out[o++] = (char)c;
        }
    }
    out[o] = '\0';
}

/* a) Usuario logado: inicializa o servico uma unica vez. Se a
 * inicializacao falhar, marca como indisponivel e nao tenta de
 * novo a cada probe (nada de martelar servico que recusou). */
static int user_service_state = 0; /* 0=nao tentou, 1=ok, -1=falhou */

/* ID valido: != -1 (INVALID). IDs reais podem ser negativos
 * como int32 — rejeitar < 0 era o bug no_user da v0.5.0. */
static int valid_user_id(int32_t user_id) {
    /* -1 = INVALID, 0 = nenhum, 0xFF = usuario do sistema. */
    return user_id != -1 && user_id != 0 && user_id != 0xFF;
}

/* 0x80960003 = ALREADY_INITIALIZED: sucesso, nao falha. Era
 * exatamente o init_rc do console real (servico ja de pe pelo
 * shell) e o payload respondia no_user sem tentar getters. */
#define USER_SERVICE_ALREADY_INITIALIZED ((int32_t)0x80960003)
typedef struct { uint32_t priority; } user_service_init_params_t;
static int32_t init_user_service(void) {
    user_service_init_params_t params;
    params.priority = 0x2FF; /* ORBIS_KERNEL_PRIO_FIFO_LOWEST */
    int32_t rc = sceUserServiceInitialize(&params);
    if (rc == USER_SERVICE_ALREADY_INITIALIZED) return 0;
    return rc;
}

static int32_t user_diag_init_rc = -999;
static int32_t user_diag_fg_rc = -999;
static int32_t user_diag_login_rc = -999;
static int32_t user_diag_initial_rc = -999;
static const char *user_diag_source = "none";

static int32_t resolve_user_id(void) {
    if (user_service_state == 0) {
        user_diag_init_rc = init_user_service();
        /* Mesmo com init recusado, tenta os getters: servico
         * pode ja estar de pe por outro processo. */
        user_service_state = 1;
    }
    for (int attempt = 0; attempt < 2; attempt++) {
        if (user_service_state == 1) {
            int32_t user_id = -1;
            user_diag_fg_rc =
                sceUserServiceGetForegroundUser(&user_id);
            if (user_diag_fg_rc == 0 && valid_user_id(user_id)) {
                user_diag_source = "foreground";
                return user_id;
            }
            login_user_id_list_t list;
            for (int i = 0; i < 4; i++) list.user_id[i] = -1;
            user_diag_login_rc =
                sceUserServiceGetLoginUserIdList(&list);
            if (user_diag_login_rc == 0) {
                for (int i = 0; i < 4; i++) {
                    if (valid_user_id(list.user_id[i])) {
                        user_diag_source = "login_list";
                        return list.user_id[i];
                    }
                }
            }
            user_id = -1;
            user_diag_initial_rc =
                sceUserServiceGetInitialUser(&user_id);
            if (user_diag_initial_rc == 0
                    && valid_user_id(user_id)) {
                user_diag_source = "initial";
                return user_id;
            }
        }
        if (attempt == 0) {
            /* Servico pode ter subido depois da primeira
             * inicializacao: tenta inicializar de novo uma vez. */
            user_diag_init_rc = init_user_service();
            user_service_state = 1;
        }
    }
    user_diag_source = "none";
    return -1;
}

static void read_user_name(char *out, size_t out_size) {
    out[0] = '\0';
    int32_t user_id = resolve_user_id();
    if (!valid_user_id(user_id)) return;
    char name[64];
    memset(name, 0, sizeof(name));
    if (sceUserServiceGetUserName(user_id, name,
                                  sizeof(name) - 1) == 0) {
        name[sizeof(name) - 1] = '\0';
        json_escape(name, out, out_size);
    }
}

/* b) Jogo/app em primeiro plano. GetAppIdOfBigApp devolve o
 * app_id do "big app" (jogo) em foco; o title ID vem de
 * sceKernelGetAppInfo do processo dono desse app_id. A varredura
 * de processos (sysctl, igual ao sample ps do SDK) so roda quando
 * o app_id muda — cache de (app_id -> title_id). Sem jogo aberto
 * (app_id <= 0) ou sem processo casando, title_id vai vazio. */
static int32_t cached_app_id = -2;
static char cached_title_id[16] = "";

static void read_foreground_title(char *out, size_t out_size) {
    out[0] = '\0';
    int32_t app_id = sceSystemServiceGetAppIdOfBigApp();
    if (app_id <= 0) {
        cached_app_id = app_id;
        cached_title_id[0] = '\0';
        return;
    }
    if (app_id == cached_app_id && cached_title_id[0] != '\0') {
        snprintf(out, out_size, "%s", cached_title_id);
        return;
    }
    cached_app_id = app_id;
    cached_title_id[0] = '\0';

    int mib[4] = {CTL_KERN, KERN_PROC, KERN_PROC_PROC, 0};
    size_t buf_size = 0;
    if (sysctl(mib, 4, NULL, &buf_size, NULL, 0) != 0
            || buf_size == 0) {
        return;
    }
    void *buf = malloc(buf_size);
    if (buf == NULL) return;
    if (sysctl(mib, 4, buf, &buf_size, NULL, 0) == 0) {
        for (void *ptr = buf; ptr < (void *)((char *)buf + buf_size);) {
            struct kinfo_proc *ki = (struct kinfo_proc *)ptr;
            if (ki->ki_structsize <= 0) break;
            ptr = (char *)ptr + ki->ki_structsize;
            app_info_t info;
            memset(&info, 0, sizeof(info));
            if (sceKernelGetAppInfo(ki->ki_pid, &info) != 0) continue;
            if (info.app_id != app_id) continue;
            info.title_id[sizeof(info.title_id) - 1] = '\0';
            /* Title ID valido: 4 letras + 5 digitos. Fora disso,
             * nao confia no buffer. */
            const char *t = info.title_id;
            int ok = strlen(t) == 9;
            for (int i = 0; ok && i < 4; i++)
                ok = t[i] >= 'A' && t[i] <= 'Z';
            for (int i = 4; ok && i < 9; i++)
                ok = t[i] >= '0' && t[i] <= '9';
            if (ok) {
                snprintf(cached_title_id, sizeof(cached_title_id),
                         "%s", t);
                snprintf(out, out_size, "%s", t);
            }
            break;
        }
    }
    free(buf);
}

/* c) Firmware: leitura unica, cacheada (nao muda com o console
 * ligado). VersionString vem tipo "13.520.001"; apara espacos. */
static char cached_firmware[32] = "";
static int firmware_tried = 0;

static void read_firmware(char *out, size_t out_size) {
    out[0] = '\0';
    if (!firmware_tried) {
        firmware_tried = 1;
        kernel_sw_version_t ver;
        memset(&ver, 0, sizeof(ver));
        ver.size = sizeof(ver);
        if (sceKernelGetSystemSwVersion(&ver) == 0) {
            ver.version_string[sizeof(ver.version_string) - 1] = '\0';
            const char *s = ver.version_string;
            while (*s == ' ') s++;
            char tmp[32];
            snprintf(tmp, sizeof(tmp), "%s", s);
            size_t len = strlen(tmp);
            while (len > 0 && tmp[len - 1] == ' ') tmp[--len] = '\0';
            json_escape(tmp, cached_firmware,
                        sizeof(cached_firmware));
        }
    }
    snprintf(out, out_size, "%s", cached_firmware);
}

/* d) Temperatura: CPU e SoC (sensor 0). Defensivo: erro ou
 * valor implausivel (fora de 0..120 C) vira -1, nunca derruba.
 * Fan/cooler nao tem API estavel: -1 honesto no JSON. */
static void read_temperature(int *cpu_c, int *soc_c) {
    *cpu_c = -1;
    *soc_c = -1;
    int32_t v = -1;
    if (sceKernelGetCpuTemperature(&v) == 0 && v >= 0 && v <= 120) {
        *cpu_c = v;
    }
    v = -1;
    if (sceKernelGetSocSensorTemperature(0, &v) == 0
            && v >= 0 && v <= 120) {
        *soc_c = v;
    }
}


/* e) Nome do console: gethostname() POSIX. Se o sistema nao
 * entregar ou vier lixo nao-imprimivel, vai vazio (o app usa o
 * nome local editavel). Nada e presumido. */
static void read_console_name(char *out, size_t out_size) {
    out[0] = '\0';
    char host[128];
    memset(host, 0, sizeof(host));
    if (gethostname(host, sizeof(host) - 1) != 0) return;
    host[sizeof(host) - 1] = '\0';
    size_t len = strlen(host);
    if (len == 0 || len > 64) return;
    for (size_t i = 0; i < len; i++) {
        unsigned char c = (unsigned char)host[i];
        if (c < 0x20 || c == 0x7f) return;
    }
    json_escape(host, out, out_size);
}

/* f) Tempo ligado: kern.boottime (FreeBSD) contra o relogio
 * atual. Sem boottime plausivel, -1 (nunca chutar uptime a
 * partir do processo do payload). */
static long long read_uptime_seconds(void) {
    struct timeval boot;
    size_t len = sizeof(boot);
    memset(&boot, 0, sizeof(boot));
    if (sysctlbyname("kern.boottime", &boot, &len, NULL, 0) != 0
            || boot.tv_sec <= 0) {
        return -1;
    }
    long long now = (long long)time(NULL);
    long long up = now - (long long)boot.tv_sec;
    if (up < 0 || up > 10LL * 365 * 24 * 3600) return -1;
    return up;
}

/* g) Modelo do console: hw.model (FreeBSD), se o sistema
 * entregar string imprimivel plausivel. */
static void read_model(char *out, size_t out_size) {
    out[0] = '\0';
    char model[96];
    size_t len = sizeof(model) - 1;
    memset(model, 0, sizeof(model));
    if (sysctlbyname("hw.model", model, &len, NULL, 0) != 0) return;
    model[sizeof(model) - 1] = '\0';
    size_t n = strlen(model);
    if (n == 0 || n > 64) return;
    for (size_t i = 0; i < n; i++) {
        unsigned char c = (unsigned char)model[i];
        if (c < 0x20 || c == 0x7f) return;
    }
    json_escape(model, out, out_size);
}

/* Nome do console, segunda fonte: kern.hostname. */
static void read_console_name_sysctl(char *out, size_t out_size) {
    if (out[0] != '\0') return;
    char host[96];
    size_t len = sizeof(host) - 1;
    memset(host, 0, sizeof(host));
    if (sysctlbyname("kern.hostname", host, &len, NULL, 0) != 0) {
        return;
    }
    host[sizeof(host) - 1] = '\0';
    size_t n = strlen(host);
    if (n == 0 || n > 64) return;
    for (size_t i = 0; i < n; i++) {
        unsigned char c = (unsigned char)host[i];
        if (c < 0x20 || c == 0x7f) return;
    }
    json_escape(host, out, out_size);
}

/* Nome do console, terceira fonte (a provavel): registry,
 * chave SYSTEM_nickname (0x2050000) — e onde a tela de
 * Informacoes do sistema le "PS4-911". Somente leitura,
 * defensivo: retorno != 0 ou string implausivel vira vazio. */
static void read_console_name_registry(char *out,
                                       size_t out_size) {
    if (out[0] != '\0') return;
    char name[96];
    memset(name, 0, sizeof(name));
    if (sceRegMgrGetStr(0x2050000, name, sizeof(name) - 1) != 0) {
        return;
    }
    name[sizeof(name) - 1] = '\0';
    size_t n = strlen(name);
    if (n == 0 || n > 64) return;
    for (size_t i = 0; i < n; i++) {
        unsigned char c = (unsigned char)name[i];
        if (c < 0x20 || c == 0x7f) return;
    }
    json_escape(name, out, out_size);
}

static long long now_ms(void) {
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (long long)ts.tv_sec * 1000 + ts.tv_nsec / 1000000;
}

static void send_line(int client, const char *line) {
    size_t len = strlen(line);
    size_t sent = 0;
    while (sent < len) {
        ssize_t n = send(client, line + sent, len - sent, 0);
        if (n <= 0) return;
        sent += (size_t)n;
    }
}


static void speed_error(int client, const char *code) {
    char buf[256];
    snprintf(buf, sizeof(buf),
        "{\"app\":\"hen-companion\",\"type\":\"speed_error\","
        "\"error\":\"%s\"}\n", code);
    send_line(client, buf);
}

static int ip_is_private(uint32_t ip_host_order) {
    uint32_t a = (ip_host_order >> 24) & 0xff;
    uint32_t b = (ip_host_order >> 16) & 0xff;
    if (a == 10 || a == 127 || a == 0) return 1;
    if (a == 172 && b >= 16 && b <= 31) return 1;
    if (a == 192 && b == 168) return 1;
    if (a == 169 && b == 254) return 1;
    if (a >= 224) return 1;
    return 0;
}

/* SPEEDTEST host porta caminho max_bytes timeout_ms
 * Download HTTP (sem TLS: o payload nao tem pilha TLS) de um
 * arquivo de teste publico, medindo latencia de conexao e
 * throughput a partir do PS4. Progresso em linhas JSON; o app
 * cancela fechando a conexao ou mandando CANCEL. Nada e gravado
 * em disco; os bytes sao descartados. */
static void run_speedtest(int client, const char *args) {
    char host[128], path[256];
    int port = 0, timeout_ms = 0;
    long long max_bytes = 0;
    if (sscanf(args, "%127s %d %255s %lld %d",
               host, &port, path, &max_bytes, &timeout_ms) != 5
            || port != 80 || path[0] != '/'
            || max_bytes < 65536 || max_bytes > 32LL * 1024 * 1024
            || timeout_ms < 1000 || timeout_ms > 20000) {
        speed_error(client, "bad_args");
        return;
    }
    for (size_t i = 0; host[i]; i++) {
        char c = host[i];
        int ok = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
            || (c >= '0' && c <= '9') || c == '.' || c == '-';
        if (!ok) { speed_error(client, "bad_host"); return; }
    }
    for (size_t i = 0; path[i]; i++) {
        unsigned char c = (unsigned char)path[i];
        if (c <= 0x20 || c == '"' || c == '\\') {
            speed_error(client, "bad_path");
            return;
        }
    }
    struct addrinfo hints, *res = NULL;
    memset(&hints, 0, sizeof(hints));
    hints.ai_family = AF_INET;
    hints.ai_socktype = SOCK_STREAM;
    if (getaddrinfo(host, "80", &hints, &res) != 0 || res == NULL) {
        speed_error(client, "dns_failed");
        if (res) freeaddrinfo(res);
        return;
    }
    struct sockaddr_in addr;
    memset(&addr, 0, sizeof(addr));
    memcpy(&addr, res->ai_addr, sizeof(addr));
    freeaddrinfo(res);
    if (ip_is_private(ntohl(addr.sin_addr.s_addr))) {
        speed_error(client, "private_host_refused");
        return;
    }
    int sock = socket(AF_INET, SOCK_STREAM, 0);
    if (sock < 0) { speed_error(client, "socket_failed"); return; }
    struct timeval tv;
    tv.tv_sec = 5; tv.tv_usec = 0;
    setsockopt(sock, SOL_SOCKET, SO_RCVTIMEO, &tv, sizeof(tv));
    setsockopt(sock, SOL_SOCKET, SO_SNDTIMEO, &tv, sizeof(tv));
    long long t0 = now_ms();
    if (connect(sock, (struct sockaddr *)&addr, sizeof(addr)) != 0) {
        speed_error(client, "connect_failed");
        close(sock);
        return;
    }
    long long latency_ms = now_ms() - t0;
    char req[640];
    int req_len = snprintf(req, sizeof(req),
        "GET %s HTTP/1.1\r\nHost: %s\r\n"
        "User-Agent: HEN-Companion-SpeedTest\r\n"
        "Range: bytes=0-%lld\r\nConnection: close\r\n\r\n",
        path, host, max_bytes - 1);
    if (req_len <= 0 || send(sock, req, (size_t)req_len, 0) != req_len) {
        speed_error(client, "send_failed");
        close(sock);
        return;
    }
    /* Cabecalhos HTTP ate CRLFCRLF; o resto ja e corpo. */
    char buf[65536];
    size_t header_len = 0;
    long long body = 0;
    long long start = now_ms();
    long long last_progress = start;
    int status = 0, headers_done = 0, cancelled = 0;
    while (body < max_bytes) {
        if (now_ms() - start > timeout_ms) break;
        /* Cancelamento: app fechou ou mandou CANCEL. */
        fd_set rf;
        FD_ZERO(&rf);
        FD_SET(client, &rf);
        struct timeval zero;
        zero.tv_sec = 0; zero.tv_usec = 0;
        if (select(client + 1, &rf, NULL, NULL, &zero) > 0) {
            char peek[16];
            ssize_t pn = recv(client, peek, sizeof(peek) - 1, 0);
            if (pn <= 0 || strncmp(peek, "CANCEL", 6) == 0) {
                cancelled = 1;
                break;
            }
        }
        ssize_t n = recv(sock, buf, sizeof(buf), 0);
        if (n < 0) {
            if (errno == EAGAIN || errno == EWOULDBLOCK) continue;
            break;
        }
        if (n == 0) break;
        if (!headers_done) {
            size_t want = sizeof(buf) - 1;
            (void)want;
            /* Procura fim dos cabecalhos neste bloco (o bloco
             * inicial e pequeno; se nao achar, acumula). */
            static char header_buf[8192];
            size_t room = sizeof(header_buf) - 1 - header_len;
            size_t take = (size_t)n < room ? (size_t)n : room;
            memcpy(header_buf + header_len, buf, take);
            header_len += take;
            header_buf[header_len] = '\0';
            char *end = strstr(header_buf, "\r\n\r\n");
            if (end == NULL) {
                if (header_len >= sizeof(header_buf) - 1) {
                    speed_error(client, "bad_http");
                    close(sock);
                    return;
                }
                continue;
            }
            if (sscanf(header_buf, "HTTP/%*s %d", &status) != 1
                    || (status != 200 && status != 206)) {
                char code[64];
                snprintf(code, sizeof(code), "http_%d", status);
                speed_error(client, code);
                close(sock);
                return;
            }
            headers_done = 1;
            size_t used = (size_t)(end + 4 - header_buf);
            if (header_len > used) body += (long long)(header_len - used);
            if ((size_t)n > take) body += (long long)((size_t)n - take);
            start = now_ms();
            last_progress = start;
            continue;
        }
        body += n;
        long long now = now_ms();
        if (now - last_progress >= 500) {
            last_progress = now;
            char line[256];
            snprintf(line, sizeof(line),
                "{\"app\":\"hen-companion\","
                "\"type\":\"speed_progress\",\"bytes\":%lld,"
                "\"elapsed_ms\":%lld}\n", body, now - start);
            send_line(client, line);
        }
    }
    long long elapsed = now_ms() - start;
    close(sock);
    if (cancelled) {
        speed_error(client, "cancelled");
        return;
    }
    if (body <= 0 || elapsed <= 0) {
        speed_error(client, "no_data");
        return;
    }
    if (body > max_bytes) body = max_bytes;
    char line[384];
    snprintf(line, sizeof(line),
        "{\"app\":\"hen-companion\",\"type\":\"speed_result\","
        "\"latency_ms\":%lld,\"bytes\":%lld,\"elapsed_ms\":%lld}\n",
        latency_ms, body, elapsed);
    send_line(client, line);
}

static int build_json(char *buf, size_t buf_size, int with_status) {
    long long free_bytes = -1, total_bytes = -1;
    char title_id[16] = "";
    char user_name[160] = "";
    char firmware[32] = "";
    char console_name[160] = "";
    char model[160] = "";
    long long uptime_seconds = -1;
    int cpu_temp_c = -1, soc_temp_c = -1;
    long long direct_mem_bytes = -1;
    if (with_status) {
        struct statvfs vfs;
        memset(&vfs, 0, sizeof(vfs));
        if (statvfs("/user", &vfs) == 0 && vfs.f_frsize > 0) {
            free_bytes = (long long)vfs.f_bavail
                * (long long)vfs.f_frsize;
            total_bytes = (long long)vfs.f_blocks
                * (long long)vfs.f_frsize;
        }
        /* Ordem de menor risco; cada leitura isolada. */
        read_user_name(user_name, sizeof(user_name));
        read_foreground_title(title_id, sizeof(title_id));
        read_firmware(firmware, sizeof(firmware));
        read_temperature(&cpu_temp_c, &soc_temp_c);
        read_console_name(console_name, sizeof(console_name));
        read_console_name_sysctl(console_name,
                                 sizeof(console_name));
        read_console_name_registry(console_name,
                                   sizeof(console_name));
        read_model(model, sizeof(model));
        uptime_seconds = read_uptime_seconds();
        size_t dm = sceKernelGetDirectMemorySize();
        if (dm > 0) direct_mem_bytes = (long long)dm;
    }
    return snprintf(buf, buf_size,
        "{\"app\":\"hen-companion\",\"version\":\"%s\","
        "\"title_id\":\"%s\",\"title_name\":\"\","
        "\"user_name\":\"%s\",\"online_id\":\"\","
        "\"firmware\":\"%s\","
        "\"temp_c\":%d,\"soc_temp_c\":%d,\"fan_percent\":-1,"
        "\"free_bytes\":%lld,\"total_bytes\":%lld,"
        "\"direct_mem_bytes\":%lld,"
        "\"console_name\":\"%s\",\"model\":\"%s\","
        "\"uptime_seconds\":%lld}\n",
        PAYLOAD_VERSION, title_id, user_name, firmware,
        cpu_temp_c, soc_temp_c,
        free_bytes, total_bytes, direct_mem_bytes, console_name,
        model, uptime_seconds);
}

/* LAUNCH <title_id>: abre o titulo instalado. So chega aqui
 * por toque explicito do usuario no app (consentimento da
 * versao cobre exatamente isto). Validacao dura do title ID;
 * user_id do usuario em primeiro plano (fallback: inicial);
 * retorno do sistema vai no JSON, sem fingir sucesso — quem
 * confirma e o STATUS seguinte ("jogando agora"). */
static int valid_title_id(const char *t) {
    if (strlen(t) != 9) return 0;
    for (int i = 0; i < 4; i++)
        if (t[i] < 'A' || t[i] > 'Z') return 0;
    for (int i = 4; i < 9; i++)
        if (t[i] < '0' || t[i] > '9') return 0;
    return 1;
}

static int32_t launch_title(const char *title_id, int32_t user_id,
                            int32_t *alt_rc_out) {
    lnc_app_param_t param;
    memset(&param, 0, sizeof(param));
    param.size = sizeof(param);
    param.user_id = (uint32_t)user_id;
    param.app_opt = 0;
    param.crash_report = 0;
    /* LaunchApp_SkipSystemUpdate (enum OpenOrbis). */
    param.check_flag = 2;
    const char *argv[] = {NULL};
    /* Retorno: app id de runtime (>= 0) no sucesso; negativo
     * e erro. Reserva so se a primeira chamada falhar. */
    int32_t rc = sceLncUtilLaunchApp(title_id, argv, &param);
    int32_t alt_rc = -999;
    if (rc < 0) {
        alt_rc = sceSystemServiceLaunchApp(title_id, argv,
                                           &param);
        if (alt_rc >= 0) rc = alt_rc;
    }
    if (alt_rc_out) *alt_rc_out = alt_rc;
    cached_app_id = -2;
    cached_title_id[0] = '\0';
    return rc;
}

static void send_launch_result(int client, const char *title_id,
                               int32_t rc, int32_t alt_rc,
                               const char *closed_title,
                               int32_t kill_rc, long long wait_ms) {
    char buf[768];
    snprintf(buf, sizeof(buf),
        "{\"app\":\"hen-companion\",\"type\":\"launch_result\","
        "\"ok\":%s,\"code\":%d,\"title_id\":\"%s\","
        "\"closed_title_id\":\"%s\",\"kill_rc\":%d,"
        "\"close_wait_ms\":%lld,"
        "\"user_source\":\"%s\",\"init_rc\":%d,\"fg_rc\":%d,"
        "\"login_rc\":%d,\"initial_rc\":%d,\"alt_rc\":%d}\n",
        rc >= 0 ? "true" : "false", rc, title_id,
        closed_title ? closed_title : "", kill_rc, wait_ms,
        user_diag_source, user_diag_init_rc, user_diag_fg_rc,
        user_diag_login_rc, user_diag_initial_rc, alt_rc);
    send_line(client, buf);
}

static void send_launch_error(int client, const char *title_id,
                              const char *error, int32_t code,
                              const char *current_title,
                              int32_t kill_rc) {
    char buf[768];
    snprintf(buf, sizeof(buf),
        "{\"app\":\"hen-companion\",\"type\":\"launch_result\","
        "\"ok\":false,\"code\":%d,\"error\":\"%s\","
        "\"title_id\":\"%s\",\"current_title_id\":\"%s\","
        "\"kill_rc\":%d,\"user_source\":\"%s\","
        "\"init_rc\":%d,\"fg_rc\":%d,\"login_rc\":%d,"
        "\"initial_rc\":%d}\n", code, error, title_id,
        current_title ? current_title : "", kill_rc,
        user_diag_source, user_diag_init_rc, user_diag_fg_rc,
        user_diag_login_rc, user_diag_initial_rc);
    send_line(client, buf);
}

static void run_launch(int client, const char *args) {
    char title_id[16] = "";
    char extra[8] = "";
    if (sscanf(args, "%15s %7s", title_id, extra) != 1
            || !valid_title_id(title_id)) {
        send_launch_error(client, title_id, "bad_title_id", -1,
                          "", -999);
        return;
    }
    int32_t user_id = resolve_user_id();
    if (!valid_user_id(user_id)) {
        send_launch_error(client, title_id, "no_user", -2,
                          "", -999);
        return;
    }
    int32_t alt_rc = -999;
    int32_t rc = launch_title(title_id, user_id, &alt_rc);
    send_launch_result(client, title_id, rc, alt_rc, "",
                       -999, -1);
}

/* Fecha o big app esperado e espera ele sumir.
 * Retorno: 0 = fechado (ou nada aberto), -3 = titulo atual
 * mudou desde a confirmacao (NAO fecha nada), -4 = fechar
 * falhou/nao confirmou. current_out recebe o titulo atual. */
static int close_expected_title(const char *expected,
                                char *current_out,
                                size_t current_size,
                                int32_t *kill_rc_out,
                                long long *wait_ms_out) {
    *kill_rc_out = -999;
    *wait_ms_out = -1;
    int32_t app_id = sceSystemServiceGetAppIdOfBigApp();
    char current[16] = "";
    read_foreground_title(current, sizeof(current));
    snprintf(current_out, current_size, "%s", current);
    if (app_id <= 0 || current[0] == '\0') {
        *wait_ms_out = 0;
        return 0; /* nada aberto: nada a fechar */
    }
    if (strcmp(current, expected) != 0) {
        return -3; /* nao fechar o que nao foi confirmado */
    }
    int32_t kill_rc = sceSystemServiceKillApp(
        (uint32_t)app_id, -1, 0, 0);
    *kill_rc_out = kill_rc;
    if (kill_rc != 0) return -4;
    /* Espera o app_id sumir (ate 15 s, passo de 250 ms). */
    long long start = now_ms();
    int closed = 0;
    while (now_ms() - start < 15000) {
        int32_t now_id = sceSystemServiceGetAppIdOfBigApp();
        if (now_id <= 0 || now_id != app_id) {
            char fg[16] = "";
            cached_app_id = -2;
            cached_title_id[0] = '\0';
            read_foreground_title(fg, sizeof(fg));
            if (strcmp(fg, expected) != 0) {
                closed = 1;
                break;
            }
        }
        usleep(250000);
    }
    *wait_ms_out = now_ms() - start;
    cached_app_id = -2;
    cached_title_id[0] = '\0';
    return closed ? 0 : -4;
}

/* SWITCH <novo> <atual_esperado>: troca forcada confirmada no
 * app. Fecha o big app atual e espera ele sumir antes de
 * lancar o novo; qualquer falha no fechamento aborta SEM
 * lancar por cima (era o aviso de OK na TV). */
static void run_switch(int client, const char *args) {
    char title_id[16] = "";
    char expected[16] = "";
    char extra[8] = "";
    if (sscanf(args, "%15s %15s %7s", title_id, expected,
               extra) != 2
            || !valid_title_id(title_id)
            || !valid_title_id(expected)
            || strcmp(title_id, expected) == 0) {
        send_launch_error(client, title_id, "bad_title_id", -1,
                          expected, -999);
        return;
    }
    int32_t user_id = resolve_user_id();
    if (!valid_user_id(user_id)) {
        send_launch_error(client, title_id, "no_user", -2,
                          expected, -999);
        return;
    }
    char current[16] = "";
    int32_t kill_rc = -999;
    long long wait_ms = -1;
    int close_rc = close_expected_title(expected, current,
                                        sizeof(current),
                                        &kill_rc, &wait_ms);
    if (close_rc == -3) {
        send_launch_error(client, title_id, "current_changed",
                          -3, current, kill_rc);
        return;
    }
    if (close_rc != 0) {
        send_launch_error(client, title_id, "close_failed",
                          -4, current, kill_rc);
        return;
    }
    /* Respiro curto para o shell assentar antes do launch. */
    if (current[0] != '\0') usleep(500000);
    int32_t alt_rc = -999;
    int32_t rc = launch_title(title_id, user_id, &alt_rc);
    send_launch_result(client, title_id, rc, alt_rc,
                       current[0] != '\0' ? current : "",
                       kill_rc, wait_ms);
}

int main(void) {
    int server = socket(AF_INET, SOCK_STREAM, 0);
    if (server < 0) return 1;
    int yes = 1;
    setsockopt(server, SOL_SOCKET, SO_REUSEADDR, &yes, sizeof(yes));
    struct sockaddr_in addr;
    memset(&addr, 0, sizeof(addr));
    addr.sin_family = AF_INET;
    addr.sin_addr.s_addr = INADDR_ANY;
    addr.sin_port = htons(PAYLOAD_PORT);
    if (bind(server, (struct sockaddr *)&addr, sizeof(addr)) < 0)
        return 1;
    if (listen(server, 4) < 0) return 1;
    for (;;) {
        int client = accept(server, NULL, NULL);
        if (client < 0) continue;
        char cmd[640];
        ssize_t n = recv(client, cmd, sizeof(cmd) - 1, 0);
        if (n > 0) {
            cmd[n] = '\0';
            int is_ping = strncmp(cmd, "PING", 4) == 0;
            int is_status = strncmp(cmd, "STATUS", 6) == 0;
            int is_quit = strncmp(cmd, "QUIT", 4) == 0;
            int is_speed = strncmp(cmd, "SPEEDTEST ", 10) == 0;
            int is_launch = strncmp(cmd, "LAUNCH ", 7) == 0;
            int is_switch = strncmp(cmd, "SWITCH ", 7) == 0;
            if (is_quit) {
                /* Encerramento gracioso de si mesmo: responde,
                 * fecha tudo e sai. Nada mais e afetado. */
                char json[1024];
                int len = build_json(json, sizeof(json), 0);
                if (len > 0) send(client, json, (size_t)len, 0);
                close(client);
                close(server);
                return 0;
            }
            if (is_switch) {
                run_switch(client, cmd + 7);
            } else if (is_launch) {
                run_launch(client, cmd + 7);
            } else if (is_speed) {
                run_speedtest(client, cmd + 10);
            } else if (is_ping || is_status) {
                char json[1024];
                int len = build_json(json, sizeof(json), is_status);
                if (len > 0) send(client, json, (size_t)len, 0);
            }
        }
        close(client);
    }
    return 0;
}
