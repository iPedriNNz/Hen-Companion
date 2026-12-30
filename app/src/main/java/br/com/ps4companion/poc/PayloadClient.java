package br.com.ps4companion.poc;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Cliente do payload próprio do HEN Companion (código-fonte aberto
 * em payload/ na raiz do projeto, protocolo em payload/README.md).
 *
 * O payload é OPCIONAL e só é enviado com o consentimento salvo do
 * usuário (ver MainActivity.onConnectedPayload): roda só na memória
 * do PS4, some ao desligar, escuta só na rede local (porta 9023) e
 * é somente leitura — o app só manda "STATUS\n" e lê uma linha JSON
 * com jogo aberto, usuário, espaço livre e temperatura/cooler
 * quando o payload consegue ler. Nenhum comando de escrita existe.
 * Risco honesto: um bug no payload pode travar/reiniciar o console;
 * é por isso que o consentimento é explícito e revogável em
 * Sistema → Payload.
 *
 * O binário vai dentro do app como asset
 * (assets/hen-companion-payload.elf, ELF do ps4-payload-dev/sdk).
 * Se o asset não estiver nesta versão do app, nada é enviado e a
 * tela diz isso. Envio: primeiro probe() (se já responde, não
 * reenvia por cima), depois só o nosso asset ao BinLoader 9090, e
 * nunca uma conexão vazia — os bytes são lidos e conferidos ANTES
 * de conectar (conexão vazia pode queimar o arm do BinLoader).
 */
public class PayloadClient {

    public static final int PAYLOAD_PORT = 9023;
    public static final int BINLOADER_PORT = 9090;
    public static final String ASSET_NAME = "hen-companion-payload.elf";

    public static class Status {
        public String version = "";
        public String titleId = "";
        public String titleName = "";
        public String userName = "";
        public String onlineId = "";
        public String firmware = "";
        public int tempC = -1;
        public int socTempC = -1;
        public int fanPercent = -1;
        public long directMemBytes = -1;
        public long freeBytes = -1;
        public long totalBytes = -1;
        public String consoleName = "";
        public long uptimeSeconds = -1;
        public String model = "";
    }

    /** Consulta o payload; null se ele não estiver rodando.
     *  Timeouts curtos: na rede local a resposta (ou a recusa)
     *  vem em ms; esperar segundos so atrasa a deteccao de
     *  payload morto apos repouso. */
    public static Status probe(String ip) {
        return probe(ip, 900, 1200);
    }

    public static Status probe(String ip, int connectMs,
                               int readMs) {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ip, PAYLOAD_PORT),
                    connectMs);
            socket.setSoTimeout(readMs);
            OutputStream out = socket.getOutputStream();
            out.write("STATUS\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(),
                            StandardCharsets.UTF_8));
            String line = reader.readLine();
            if (line == null || line.trim().isEmpty()) return null;
            JSONObject json = new JSONObject(line.trim());
            if (!"hen-companion".equals(json.optString("app", ""))) {
                return null; // outra coisa escutando na porta
            }
            Status s = new Status();
            s.version = json.optString("version", "");
            s.titleId = json.optString("title_id", "");
            s.titleName = json.optString("title_name", "");
            s.userName = json.optString("user_name", "");
            s.onlineId = json.optString("online_id", "");
            s.firmware = json.optString("firmware", "");
            s.tempC = json.optInt("temp_c", -1);
            s.socTempC = json.optInt("soc_temp_c", -1);
            s.fanPercent = json.optInt("fan_percent", -1);
            s.directMemBytes = json.optLong("direct_mem_bytes", -1);
            s.freeBytes = json.optLong("free_bytes", -1);
            s.totalBytes = json.optLong("total_bytes", -1);
            s.consoleName = json.optString("console_name", "");
            s.uptimeSeconds = json.optLong("uptime_seconds", -1);
            s.model = json.optString("model", "");
            return s;
        } catch (Exception e) {
            return null;
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    /**
     * Pede encerramento gracioso do NOSSO payload (comando QUIT,
     * que só encerra o próprio payload). Devolve true se a
     * despedida (JSON de status) chegou — sinal de que ele
     * entendeu e está saindo. Quem chama NUNCA envia o novo por
     * cima: espera a porta liberar confirmando com probe() e,
     * se o antigo continuar respondendo após as tentativas
     * limitadas, declara que a troca não confirmou em vez de
     * insistir em loop ou mandar reiniciar o console.
     */
    public static boolean quit(String ip) {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ip, PAYLOAD_PORT), 900);
            socket.setSoTimeout(1200);
            OutputStream out = socket.getOutputStream();
            out.write("QUIT\n".getBytes(StandardCharsets.UTF_8));
            out.flush();
            String line = new BufferedReader(new InputStreamReader(
                    socket.getInputStream(),
                    StandardCharsets.UTF_8)).readLine();
            return line != null && line.contains("hen-companion");
        } catch (Exception ignored) {
            return false;
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    /**
     * Envia o nosso payload ao BinLoader do GoldHEN. Quem chama
     * garante: bytes do asset próprio, consentimento do usuário e
     * payload ainda não respondendo (probe antes, não reenviar).
     * Os bytes são lidos e validados antes de abrir a conexão:
     * payload vazio/ilegível nunca vira conexão vazia no BinLoader.
     */
    /**
     * Guarda final: sonda a 9023 imediatamente antes de abrir
     * o BinLoader. Se o nosso payload ja responder, NAO envia
     * por cima e devolve false (nada foi mandado). Fecha a
     * corrida entre a sonda de quem chama e o envio.
     */
    public static boolean sendToBinLoader(String ip, InputStream payload)
            throws Exception {
        if (probe(ip, 600, 700) != null) {
            return false;
        }
        java.io.ByteArrayOutputStream buffer =
                new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = payload.read(buf)) != -1) {
            buffer.write(buf, 0, n);
        }
        byte[] bytes = buffer.toByteArray();
        if (bytes.length == 0) {
            throw new IllegalStateException("payload vazio");
        }
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ip, BINLOADER_PORT), 4000);
            socket.setSoTimeout(10000);
            OutputStream out = socket.getOutputStream();
            out.write(bytes);
            out.flush();
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
        return true;
    }
    public static class LaunchResult {
        public boolean ok = false;
        public int code = -1;
        public String error = "";
        public String diag = "";
        public String closedTitleId = "";
        public String currentTitleId = "";
    }

    /**
     * Pede ao payload para abrir um título instalado
     * (sceLncUtilLaunchApp no console). Só é chamado por toque
     * explícito do usuário em "Abrir", com consentimento da
     * versão atual do payload. O retorno é o código do sistema;
     * sucesso de verdade quem confirma é o STATUS seguinte
     * ("jogando agora" passa a ser o título).
     */
    public static LaunchResult launch(String ip, String titleId) {
        return launchCommand(ip, "LAUNCH " + titleId);
    }

    /**
     * Troca forcada confirmada no app: payload fecha o jogo
     * atual esperado, espera confirmar o fechamento e so entao
     * abre o novo. Se fechar falhar, nao lanca por cima.
     */
    public static LaunchResult switchGame(String ip, String titleId,
                                          String currentTitleId) {
        return launchCommand(ip,
                "SWITCH " + titleId + " " + currentTitleId);
    }

    private static LaunchResult launchCommand(String ip,
                                              String command) {
        LaunchResult result = new LaunchResult();
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ip, PAYLOAD_PORT), 3000);
            // SWITCH espera o fechamento (ate 15 s no payload)
            // antes de lancar: janela maior que a do LAUNCH.
            socket.setSoTimeout(30000);
            OutputStream out = socket.getOutputStream();
            out.write((command + "\n")
                    .getBytes(StandardCharsets.UTF_8));
            out.flush();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(),
                            StandardCharsets.UTF_8));
            String line = reader.readLine();
            if (line == null || line.trim().isEmpty()) {
                result.error = "no_reply";
                return result;
            }
            JSONObject json = new JSONObject(line.trim());
            if (!"hen-companion".equals(json.optString("app", ""))
                    || !"launch_result".equals(
                            json.optString("type", ""))) {
                result.error = "bad_reply";
                return result;
            }
            result.ok = json.optBoolean("ok", false);
            result.code = json.optInt("code", -1);
            result.error = json.optString("error", "");
            result.closedTitleId =
                    json.optString("closed_title_id", "");
            result.currentTitleId =
                    json.optString("current_title_id", "");
            result.diag = "kill_rc="
                    + json.optInt("kill_rc", -999)
                    + " close_wait_ms="
                    + json.optLong("close_wait_ms", -1)
                    + " closed=" + result.closedTitleId
                    + " current=" + result.currentTitleId
                    + " user_source="
                    + json.optString("user_source", "?")
                    + " init_rc=" + json.optInt("init_rc", -999)
                    + " fg_rc=" + json.optInt("fg_rc", -999)
                    + " login_rc=" + json.optInt("login_rc", -999)
                    + " initial_rc="
                    + json.optInt("initial_rc", -999);
            return result;
        } catch (Exception e) {
            result.error = e.getClass().getSimpleName()
                    + ": " + String.valueOf(e.getMessage());
            return result;
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    // ---- Teste de velocidade do PS4 para a internet ----

    public interface SpeedListener {
        void onProgress(long bytes, long elapsedMs);
    }

    public static class SpeedResult {
        public long latencyMs = -1;
        public long bytes = 0;
        public long elapsedMs = 0;
        public String error = "";
    }

    private static volatile Socket activeSpeedSocket;

    /** Cancela o teste em andamento (fecha a conexão; o payload
     *  percebe e para o download). */
    public static void cancelSpeedTest() {
        Socket s = activeSpeedSocket;
        if (s != null) {
            try {
                OutputStream out = s.getOutputStream();
                out.write("CANCEL\n".getBytes(StandardCharsets.UTF_8));
                out.flush();
            } catch (Exception ignored) {}
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    /**
     * Pede ao payload (rodando no PS4) um download HTTP de teste
     * do servidor indicado — só é chamado quando o usuário toca
     * no botão, com o servidor mostrado antes na tela. O payload
     * impõe limites duros (porta 80, host público, teto de bytes
     * e de tempo) e nada é gravado no console.
     */
    public static SpeedResult speedTest(String ip, String host, int port,
            String path, long maxBytes, int timeoutMs,
            SpeedListener listener) {
        SpeedResult result = new SpeedResult();
        Socket socket = new Socket();
        activeSpeedSocket = socket;
        try {
            socket.connect(new InetSocketAddress(ip, PAYLOAD_PORT), 3000);
            socket.setSoTimeout(timeoutMs + 10000);
            OutputStream out = socket.getOutputStream();
            out.write(("SPEEDTEST " + host + " " + port + " " + path
                    + " " + maxBytes + " " + timeoutMs + "\n")
                    .getBytes(StandardCharsets.UTF_8));
            out.flush();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(),
                            StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                JSONObject json = new JSONObject(line.trim());
                if (!"hen-companion".equals(json.optString("app", ""))) {
                    continue;
                }
                String type = json.optString("type", "");
                if ("speed_progress".equals(type)) {
                    if (listener != null) {
                        listener.onProgress(json.optLong("bytes", 0),
                                json.optLong("elapsed_ms", 0));
                    }
                } else if ("speed_result".equals(type)) {
                    result.latencyMs = json.optLong("latency_ms", -1);
                    result.bytes = json.optLong("bytes", 0);
                    result.elapsedMs = json.optLong("elapsed_ms", 0);
                    return result;
                } else if ("speed_error".equals(type)) {
                    result.error = json.optString("error", "unknown");
                    return result;
                }
            }
            result.error = "no_reply";
            return result;
        } catch (Exception e) {
            result.error = e.getClass().getSimpleName()
                    + ": " + String.valueOf(e.getMessage());
            return result;
        } finally {
            activeSpeedSocket = null;
            try { socket.close(); } catch (Exception ignored) {}
        }
    }
}
