package br.com.ps4companion.poc;

import android.content.Context;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cliente FTP mínimo para o servidor FTP do GoldHEN (porta 2121).
 * Login anônimo, modo passivo (PASV), LIST, RETR e STOR.
 * Sem dependências externas — só sockets.
 */
public class FtpClient implements Closeable {

    public interface ProgressListener {
        void onProgress(long sentBytes, long totalBytes);
    }

    /** Aviso de fila: connect() vai esperar vaga no gate
     *  (outra transferencia/conexao usando o FTP). Quem chama
     *  mostra o porque na tela em vez de spinner mudo. */
    public interface QueueListener {
        void onQueued(int activeConnections);
    }

    /** Entrada de diretório vinda do LIST (nome, pasta?, tamanho se houver). */
    public static class Entry {
        public final String name;
        public final boolean directory;
        /** Symlink: pode apontar para pasta (capturas usam isso). */
        public final boolean link;
        public final long size;
        /** Data do LIST como o servidor mostra (ex.: "Jan 1 2026"), ou "". */
        public final String dateLabel;
        Entry(String name, boolean directory, long size) {
            this(name, directory, size, "");
        }
        Entry(String name, boolean directory, long size, String dateLabel) {
            this(name, directory, false, size, dateLabel);
        }
        Entry(String name, boolean directory, boolean link, long size,
              String dateLabel) {
            this.name = name; this.directory = directory;
            this.link = link; this.size = size;
            this.dateLabel = dateLabel == null ? "" : dateLabel;
        }
    }

    /** Teto global de conexoes FTP simultaneas: o servidor do
     *  GoldHEN satura (e ja travou exigindo reiniciar o console)
     *  com biblioteca+trofeus+perfil+capturas+miniaturas+mods
     *  abrindo conexao ao mesmo tempo. Duas por vez, o resto
     *  espera na fila da propria thread. */
    private static final java.util.concurrent.Semaphore GATE =
            new java.util.concurrent.Semaphore(2, true);
    private boolean gateHeld = false;
    /** Prioridade do usuario (video/download de captura):
     *  conexoes normais (fundo/miniaturas/vigia/biblioteca)
     *  esperam enquanto houver prioridade esperando/ativa,
     *  em vez de disputar as 2 vagas do gate em FIFO justo.
     *  Era isso que fazia video/download nem comecar quando
     *  a galeria/fila ja ocupava o FTP. */
    private static final java.util.concurrent.atomic.AtomicInteger
            PRIORITY_WAITING =
            new java.util.concurrent.atomic.AtomicInteger(0);
    private static final java.util.concurrent.atomic.AtomicInteger
            PRIORITY_ACTIVE =
            new java.util.concurrent.atomic.AtomicInteger(0);
    private boolean priority = false;
    private boolean priorityCounted = false;
    private QueueListener queueListener;
    private static final java.util.List<String> WAITING =
            java.util.Collections.synchronizedList(
                    new java.util.ArrayList<String>());

    public static java.util.List<String> waitingLabels() {
        synchronized (WAITING) {
            return new java.util.ArrayList<>(WAITING);
        }
    }

    private static final java.util.List<String> ACTIVE =
            java.util.Collections.synchronizedList(
                    new java.util.ArrayList<String>());

    public static java.util.List<String> activeLabels() {
        synchronized (ACTIVE) {
            return new java.util.ArrayList<>(ACTIVE);
        }
    }

    public static int activeConnections() {
        return 2 - GATE.availablePermits();
    }
    private String queueLabel = "connection";

    /** Rotulo p/ log + listener de fila; chamar antes de connect(). */
    public void setQueueListener(String label,
                                 QueueListener listener) {
        this.queueLabel = label == null || label.isEmpty()
                ? "connection" : label;
        this.queueListener = listener;
    }

    /** Rotulo humano da tarefa (chave, ex. "library"),
     *  chamar antes de connect(): a fila da Home mostra o
     *  nome da tarefa, nunca "ftp, ftp". */
    public void setQueueLabel(String label) {
        if (label != null && !label.isEmpty()) {
            this.queueLabel = label;
        }
    }

    /** Marcar ANTES de connect(): acao direta do usuario. */
    public void setPriority(boolean priority) {
        this.priority = priority;
    }

    /** Clientes abertos agora, p/ encerramento limpo em massa
     *  (antes de atualizar o app: sessao fantasma no FTP do
     *  GoldHEN fazia o console sumir ate desligar/ligar o FTP). */
    private static final java.util.Set<FtpClient> OPEN =
            java.util.Collections.synchronizedSet(
                    new java.util.HashSet<FtpClient>());

    /** Fecha TODAS as sessoes FTP abertas com QUIT. Retorna
     *  quantas estavam abertas. Chamar fora da UI. */
    public static int closeAll() {
        java.util.List<FtpClient> copy;
        synchronized (OPEN) {
            copy = new java.util.ArrayList<>(OPEN);
        }
        for (FtpClient c : copy) c.close();
        return copy.size();
    }

    private static final int CONNECT_TIMEOUT_MS = 4000;
    private static final int READ_TIMEOUT_MS = 15000;

    private final Context context;
    private final String host;
    private final int port;
    private Socket control;
    private BufferedReader reader;
    private OutputStream writer;
    private String banner = "";
    private long connectMs = -1;

    public FtpClient(Context context, String host, int port) {
        // Contexto da Activity (com o idioma escolhido aplicado);
        // o cliente é de vida curta, sem vazamento relevante.
        this.context = context;
        this.host = host;
        this.port = port;
    }

    public String getBanner() { return banner; }
    public long getConnectMs() { return connectMs; }

    public void connect() throws IOException {
        long queueStartMs = System.currentTimeMillis();
        boolean willWait = GATE.availablePermits() == 0
                || (!priority && PRIORITY_WAITING.get()
                        + PRIORITY_ACTIVE.get() > 0);
        if (willWait) {
            WAITING.add(queueLabel);
            int active = 2 - GATE.availablePermits();
            ActionLog.record(context, "ftp",
                    "fila: " + queueLabel
                            + " aguardando vaga (conexoes ativas="
                            + active + ", prioridade ativa="
                            + PRIORITY_ACTIVE.get()
                            + ", prioridade na fila="
                            + PRIORITY_WAITING.get() + ")");
            if (queueListener != null) {
                try { queueListener.onQueued(active); }
                catch (Exception ignored) {}
            }
        }
        try {
            if (priority) {
                PRIORITY_WAITING.incrementAndGet();
                priorityCounted = true;
            } else {
                // Fundo espera a prioridade do usuario liberar
                // (teto p/ nunca travar eterno se algo vazar).
                long deadline = System.currentTimeMillis()
                        + 180000;
                while (PRIORITY_WAITING.get()
                        + PRIORITY_ACTIVE.get() > 0
                        && System.currentTimeMillis() < deadline) {
                    Thread.sleep(200);
                }
            }
            if (!GATE.tryAcquire(priority ? 25 : 60,
                    java.util.concurrent.TimeUnit.SECONDS)) {
                throw new IOException("ftp_gate_timeout");
            }
            gateHeld = true;
            WAITING.remove(queueLabel);
            ACTIVE.add(queueLabel);
            if (willWait) {
                ActionLog.record(context, "ftp",
                        "fila: " + queueLabel + " liberado apos "
                                + (System.currentTimeMillis()
                                        - queueStartMs)
                                + " ms de espera");
            }
            if (priority) {
                PRIORITY_WAITING.decrementAndGet();
                PRIORITY_ACTIVE.incrementAndGet();
            }
        } catch (InterruptedException e) {
            WAITING.remove(queueLabel);
            Thread.currentThread().interrupt();
            throw new IOException("ftp_gate_interrupted");
        } catch (IOException e) {
            WAITING.remove(queueLabel);
            if (priority && priorityCounted && !gateHeld) {
                PRIORITY_WAITING.decrementAndGet();
                priorityCounted = false;
            }
            throw e;
        }
        try {
            connectLocked();
        } catch (IOException | RuntimeException e) {
            close();
            throw e;
        }
    }

    private void connectLocked() throws IOException {
        long start = System.currentTimeMillis();
        control = new Socket();
        try { control.setTcpNoDelay(true); } catch (Exception ignored) {}
        control.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
        control.setSoTimeout(READ_TIMEOUT_MS);
        reader = new BufferedReader(new InputStreamReader(
                control.getInputStream(), StandardCharsets.UTF_8));
        writer = control.getOutputStream();
        banner = readReplyText();
        connectMs = System.currentTimeMillis() - start;

        int code = command("USER anonymous");
        if (code == 331) {
            code = command("PASS ps4companion@localhost");
        }
        if (code != 230 && code != 202) {
            throw new IOException(context.getString(R.string.ftp_login_refused, code));
        }
        command("TYPE I");
        OPEN.add(this);
    }

    /** Lista nomes de entradas de um diretório (só o nome, sem caminho). */
    public List<String> listNames(String path) throws IOException {
        List<String> lines = listRaw(path);
        List<String> names = new ArrayList<>();
        for (String line : lines) {
            String name = parseListName(line);
            if (name != null && !name.equals(".") && !name.equals("..")) {
                names.add(name);
            }
        }
        return names;
    }

    /** Entradas de um diretório com tipo e tamanho (quando o LIST informa). */
    public java.util.List<Entry> listEntries(String path) throws IOException {
        java.util.List<Entry> entries = new ArrayList<>();
        for (String line : listRaw(path)) {
            Entry e = parseListEntry(line);
            if (e != null && !e.name.equals(".") && !e.name.equals("..")) {
                entries.add(e);
            }
        }
        return entries;
    }

    static Entry parseListEntry(String line) {
        String t = line == null ? "" : line.trim();
        if (t.isEmpty()) return null;
        // MLSD: "type=dir;size=4096;modify=...; nome com espaços"
        if (t.contains(";") && t.toLowerCase(Locale.US)
                .startsWith("type=")) {
            int sp = t.indexOf("; ");
            if (sp > 0) {
                String facts = t.substring(0, sp).toLowerCase(Locale.US);
                String name = t.substring(sp + 2).trim();
                long size = -1;
                Matcher sm = Pattern.compile("size=(\\d+)")
                        .matcher(facts);
                if (sm.find()) {
                    try { size = Long.parseLong(sm.group(1)); }
                    catch (Exception ignored) {}
                }
                boolean dir = facts.contains("type=dir")
                        || facts.contains("type=cdir")
                        || facts.contains("type=pdir");
                boolean link = facts.contains("type=link")
                        || facts.contains("type=slink");
                return new Entry(name, dir, link, size, "");
            }
        }
        String[] parts = t.split("\\s+");
        boolean unix = parts.length >= 6 && parts[0].length() >= 10
                && (parts[0].startsWith("d") || parts[0].startsWith("-")
                        || parts[0].startsWith("l"));
        if (unix) {
            boolean dir = parts[0].startsWith("d");
            boolean link = parts[0].startsWith("l");
            // Acha a coluna do mês; tamanho é o número antes dela e
            // o nome vem depois de mês/dia/hora-ano. Funciona com
            // e sem colunas de dono/grupo e com espaços no nome
            // (ex.: "Mortal Kombat XL_20261127105818.jpg").
            int month = -1;
            for (int i = 1; i < parts.length - 2; i++) {
                if (isMonth(parts[i])) { month = i; break; }
            }
            long size = -1;
            String date = "";
            String name;
            if (month > 0 && month + 3 < parts.length) {
                try { size = Long.parseLong(parts[month - 1]); }
                catch (Exception ignored) {}
                date = parts[month] + " " + parts[month + 1] + " "
                        + parts[month + 2];
                StringBuilder nb = new StringBuilder();
                for (int i = month + 3; i < parts.length; i++) {
                    if (nb.length() > 0) nb.append(' ');
                    nb.append(parts[i]);
                }
                name = nb.toString();
            } else {
                name = parseListName(t);
            }
            int arrow = name == null ? -1 : name.indexOf(" -> ");
            if (arrow >= 0) name = name.substring(0, arrow);
            if (name == null || name.isEmpty()) return null;
            return new Entry(name, dir, link, size, date);
        }
        String name = parseListName(t);
        if (name == null || name.isEmpty()) return null;
        return new Entry(name, false, false, -1, "");
    }

    private static boolean isMonth(String s) {
        switch (s) {
            case "Jan": case "Feb": case "Mar": case "Apr":
            case "May": case "Jun": case "Jul": case "Aug":
            case "Sep": case "Oct": case "Nov": case "Dec":
                return true;
            default:
                return false;
        }
    }

    /** Exclui um arquivo remoto (DELE). Retorna o código FTP. */
    public int deleteFile(String path) throws IOException {
        return command("DELE " + path);
    }

    /** Remove uma pasta remota vazia (RMD). Retorna o código FTP. */
    public int removeDir(String path) throws IOException {
        return command("RMD " + path);
    }

    /** Renomeia/move no console (RNFR + RNTO). Retorna o código final. */
    public int rename(String from, String to) throws IOException {
        int code = command("RNFR " + from);
        if (code >= 400) return code;
        return command("RNTO " + to);
    }

    /** Cria uma pasta remota (MKD). Retorna o código FTP. */
    public int mkdir(String path) throws IOException {
        return command("MKD " + path);
    }

    /** Baixa um arquivo direto para disco, com progresso (saves grandes). */
    public long downloadToFile(String path, File dest,
                               ProgressListener progress) throws IOException {
        return downloadToFile(path, dest, progress, -1);
    }

    /** knownTotal > 0 pula o SIZE (uma ida a menos antes de
     *  comecar; a galeria ja sabe o tamanho pelo LIST). */
    public long downloadToFile(String path, File dest,
                               ProgressListener progress,
                               long knownTotal) throws IOException {
        long total = knownTotal > 0 ? knownTotal : size(path);
        if (progress != null) progress.onProgress(0, total);
        Socket data = openDataSocket();
        int code = command("RETR " + path);
        if (code >= 400) {
            closeQuietly(data);
            throw new IOException(context.getString(R.string.ftp_file_not_found, path, code));
        }
        File parent = dest.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        long received = 0;
        try (InputStream in = data.getInputStream();
             java.io.BufferedOutputStream out =
                     new java.io.BufferedOutputStream(
                             new FileOutputStream(dest), 262144)) {
            byte[] buf = new byte[262144];
            int n;
            long lastProgressMs = 0;
            int lastPct = -1;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                received += n;
                // Freio no progresso: sem ele era um
                // runOnUiThread por pacote lido, disputando
                // CPU com a propria transferencia.
                if (progress != null) {
                    long now = System.currentTimeMillis();
                    int pct = total > 0 ? (int) (received
                            * 100 / total) : -1;
                    if (now - lastProgressMs >= 250
                            || pct != lastPct) {
                        lastProgressMs = now;
                        lastPct = pct;
                        progress.onProgress(received, total);
                    }
                }
            }
            if (progress != null) {
                progress.onProgress(received, total);
            }
            out.flush();
        } finally {
            closeQuietly(data);
        }
        int done = readReply();
        if (done >= 400) {
            throw new IOException(context.getString(R.string.ftp_upload_not_confirmed, done));
        }
        if (total > 0 && received != total) {
            throw new IOException(context.getString(
                    R.string.capture_verify_failed,
                    received + " B", total + " B"));
        }
        return received;
    }

    /** Cria diretórios remotos (MKD em cascata); ignora "já existe". */
    public void mkdirs(String remoteDir) throws IOException {
        StringBuilder cur = new StringBuilder();
        for (String part : remoteDir.split("/")) {
            if (part.isEmpty()) continue;
            cur.append('/').append(part);
            int code = command("MKD " + cur);
            if (code >= 400 && code != 550) {
                // 550 costuma ser "já existe"; outros códigos só
                // importam se o STOR seguinte falhar.
            }
        }
    }

    /**
     * Abre o arquivo a partir de um deslocamento (REST + RETR) para
     * streaming progressivo: quem chama lê os bytes sob demanda e
     * fecha o stream (isso encerra a conexão FTP desta leitura).
     */
    public InputStream openRange(final String path, long offset)
            throws IOException {
        // PASV antes do REST: abrir o canal de dados depois do
        // REST reseta o marcador de reinicio em alguns servidores
        // (inclusive o do GoldHEN) e o video nao tocava.
        final Socket data = openDataSocket();
        if (offset > 0) {
            int rest = command("REST " + offset);
            if (rest >= 400) {
                closeQuietly(data);
                throw new IOException("REST " + offset + " -> " + rest);
            }
        }
        int code = command("RETR " + path);
        if (code >= 400) {
            closeQuietly(data);
            throw new IOException(context.getString(
                    R.string.ftp_file_not_found, path, code));
        }
        final InputStream raw = data.getInputStream();
        return new InputStream() {
            private boolean closed = false;
            @Override public int read() throws IOException {
                return raw.read();
            }
            @Override public int read(byte[] b, int off, int len)
                    throws IOException {
                return raw.read(b, off, len);
            }
            @Override public void close() throws IOException {
                if (closed) return;
                closed = true;
                try { raw.close(); } catch (Exception ignored) {}
                closeQuietly(data);
                // Consome a resposta final (226/426) sem travar:
                // socket de controle com timeout curto nesta leitura.
                try {
                    control.setSoTimeout(800);
                    readReply();
                } catch (Exception ignored) {
                } finally {
                    try { control.setSoTimeout(READ_TIMEOUT_MS); }
                    catch (Exception ignored) {}
                }
                FtpClient.this.close();
            }
        };
    }

    /** Linhas cruas do LIST (formato Unix na maioria dos servidores). */
    public List<String> listRaw(String path) throws IOException {
        Socket data = openDataSocket();
        int code = command("LIST " + path);
        List<String> lines = new ArrayList<>();
        if (code >= 400) {
            closeQuietly(data);
            throw new IOException(context.getString(R.string.ftp_list_refused, path, code));
        }
        try (BufferedReader dr = new BufferedReader(new InputStreamReader(
                data.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = dr.readLine()) != null) {
                if (!line.trim().isEmpty()) lines.add(line);
            }
        } finally {
            closeQuietly(data);
        }
        readReply(); // 226 transferência completa
        return lines;
    }

    /** Baixa um arquivo inteiro para a memória (com teto de tamanho). */
    public byte[] download(String path, int maxBytes) throws IOException {
        Socket data = openDataSocket();
        int code = command("RETR " + path);
        if (code >= 400) {
            closeQuietly(data);
            throw new IOException(context.getString(R.string.ftp_file_not_found, path, code));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream in = data.getInputStream()) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                if (out.size() > maxBytes) {
                    throw new IOException(context.getString(
                            R.string.ftp_file_too_big, maxBytes / 1024, path));
                }
            }
        } finally {
            closeQuietly(data);
        }
        readReply();
        return out.toByteArray();
    }

    /**
     * Baixa no máximo maxBytes de um arquivo remoto e descarta os
     * bytes (teste de velocidade da rede local). Cancelável pelo
     * flag. Devolve quantos bytes vieram. Fecha esta conexão FTP
     * ao terminar de propósito: abortar um RETR no meio deixa o
     * canal de controle imprevisível, então quem chama usa uma
     * conexão descartável só para o teste.
     */
    public long downloadLimited(String path, long maxBytes,
            ProgressListener progress,
            java.util.concurrent.atomic.AtomicBoolean cancelled)
            throws IOException {
        Socket data = openDataSocket();
        int code = command("RETR " + path);
        if (code >= 400) {
            closeQuietly(data);
            throw new IOException(context.getString(
                    R.string.ftp_file_not_found, path, code));
        }
        long received = 0;
        try (InputStream in = data.getInputStream()) {
            byte[] buf = new byte[65536];
            int n;
            while (received < maxBytes
                    && (cancelled == null || !cancelled.get())
                    && (n = in.read(buf)) != -1) {
                received += n;
                if (progress != null) {
                    progress.onProgress(received, maxBytes);
                }
            }
        } finally {
            closeQuietly(data);
            close();
        }
        return Math.min(received, maxBytes);
    }

    /** Envia um arquivo (stream) para o caminho remoto, com progresso. */
    public void upload(String remotePath, InputStream in, long totalBytes,
                       ProgressListener progress) throws IOException {
        Socket data = openDataSocket();
        int code = command("STOR " + remotePath);
        if (code >= 400) {
            closeQuietly(data);
            throw new IOException(context.getString(
                    R.string.ftp_upload_refused, remotePath, code));
        }
        long sent = 0;
        try (OutputStream out = data.getOutputStream()) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                sent += n;
                if (progress != null) {
                    try {
                        progress.onProgress(sent, totalBytes);
                    } catch (Exception ignored) {
                        // UI de progresso nunca derruba o envio.
                    }
                }
            }
            out.flush();
        } finally {
            closeQuietly(data);
        }
        int done = readReply();
        if (done >= 400) {
            throw new IOException(context.getString(R.string.ftp_upload_not_confirmed, done));
        }
    }

    /** Tamanho de um arquivo remoto via SIZE; -1 se não suportado. */
    public long size(String path) {
        try {
            String reply = commandText("SIZE " + path);
            if (reply.startsWith("213")) {
                return Long.parseLong(reply.substring(3).trim());
            }
        } catch (Exception ignored) {
            // SIZE é opcional; sem ele seguimos sem tamanho.
        }
        return -1;
    }

    /**
     * Data de modificação remota via MDTM ("213 YYYYMMDDHHMMSS"),
     * ou "" se o servidor não suportar. Usado junto com SIZE para
     * decidir se um banco em cache (app.db/troféus) mudou: só
     * reaproveita o cache quando tamanho E data batem.
     */
    public String mdtm(String path) {
        try {
            String reply = commandText("MDTM " + path);
            if (reply.startsWith("213")) {
                return reply.substring(3).trim();
            }
        } catch (Exception ignored) {
            // MDTM é opcional; sem ele, quem chama baixa de novo.
        }
        return "";
    }

    private Socket openDataSocket() throws IOException {
        String reply = commandText("PASV");
        if (!reply.startsWith("227")) {
            throw new IOException(context.getString(R.string.ftp_pasv_refused, reply.trim()));
        }
        Matcher m = Pattern.compile("\\((\\d+),(\\d+),(\\d+),(\\d+),(\\d+),(\\d+)\\)")
                .matcher(reply);
        if (!m.find()) {
            throw new IOException(context.getString(R.string.ftp_pasv_unrecognized, reply.trim()));
        }
        // Ignora o IP anunciado e usa o mesmo host do controle:
        // servidores em rede local às vezes anunciam IP errado.
        int dataPort = Integer.parseInt(m.group(5)) * 256 + Integer.parseInt(m.group(6));
        Socket data = new Socket();
        // Janela de recepcao grande: video/download de captura
        // e arquivo grande em Wi-Fi; buffer padrao pequeno
        // estrangulava a vazao do PS4.
        try { data.setReceiveBufferSize(1048576); }
        catch (Exception ignored) {}
        try { data.setTcpNoDelay(true); } catch (Exception ignored) {}
        data.connect(new InetSocketAddress(host, dataPort), CONNECT_TIMEOUT_MS);
        data.setSoTimeout(READ_TIMEOUT_MS);
        return data;
    }

    private int command(String cmd) throws IOException {
        String reply = commandText(cmd);
        return parseCode(reply);
    }

    private String commandText(String cmd) throws IOException {
        writer.write((cmd + "\r\n").getBytes(StandardCharsets.UTF_8));
        writer.flush();
        return readReplyText();
    }

    private int readReply() throws IOException {
        return parseCode(readReplyText());
    }

    /** Lê uma resposta FTP completa (inclui multilinha "220-..."). */
    private String readReplyText() throws IOException {
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(line);
            if (line.length() >= 4 && Character.isDigit(line.charAt(0))
                    && line.charAt(3) == ' ') {
                break;
            }
            if (line.length() < 4) break;
        }
        if (sb.length() == 0) {
            throw new IOException(context.getString(R.string.ftp_closed_no_reply));
        }
        return sb.toString();
    }

    private int parseCode(String reply) {
        try {
            return Integer.parseInt(reply.substring(0, 3));
        } catch (Exception e) {
            return -1;
        }
    }

    /**
     * Extrai o nome de uma linha de LIST Unix:
     * "drwxr-xr-x 2 user group 4096 Jan 1 2026 CUSA12345"
     * Também aceita linha só com o nome (NLST-like).
     */
    static String parseListName(String line) {
        String t = line == null ? "" : line.trim();
        if (t.isEmpty()) return null;
        String[] parts = t.split("\\s+");
        boolean unix = parts.length >= 6 && parts[0].length() >= 10
                && (parts[0].startsWith("d") || parts[0].startsWith("-")
                        || parts[0].startsWith("l"));
        if (unix || t.toLowerCase(Locale.US).startsWith("type=")) {
            // Reaproveita a lógica completa sem recursão: monta o
            // nome a partir da coluna do mês / fatos MLSD.
            if (t.toLowerCase(Locale.US).startsWith("type=")) {
                int sp = t.indexOf("; ");
                return sp > 0 ? t.substring(sp + 2).trim() : t;
            }
            int month = -1;
            for (int i = 1; i < parts.length - 2; i++) {
                if (isMonth(parts[i])) { month = i; break; }
            }
            if (month > 0 && month + 3 < parts.length) {
                StringBuilder nb = new StringBuilder();
                for (int i = month + 3; i < parts.length; i++) {
                    if (nb.length() > 0) nb.append(' ');
                    nb.append(parts[i]);
                }
                String n = nb.toString();
                int arrow = n.indexOf(" -> ");
                return arrow >= 0 ? n.substring(0, arrow) : n;
            }
        }
        return t;
    }

    private static void closeQuietly(Socket s) {
        try { if (s != null) s.close(); } catch (IOException ignored) {}
    }

    @Override
    public void close() {
        OPEN.remove(this);
        try {
            if (control != null && !control.isClosed()) {
                try {
                    // QUIT gracioso: espera curta pelo 221 p/ o
                    // servidor liberar a sessao (sem isso, sessao
                    // fantasma ocupa slot no FTP do GoldHEN).
                    control.setSoTimeout(700);
                    writer.write("QUIT\r\n".getBytes(
                            StandardCharsets.UTF_8));
                    writer.flush();
                    if (reader != null) reader.readLine();
                } catch (Exception ignored) {}
                control.close();
            }
        } catch (IOException ignored) {}
        ACTIVE.remove(queueLabel);
        WAITING.remove(queueLabel);
        if (gateHeld) {
            gateHeld = false;
            if (priority && priorityCounted) {
                PRIORITY_ACTIVE.decrementAndGet();
                priorityCounted = false;
            }
            GATE.release();
        } else if (priority && priorityCounted) {
            PRIORITY_WAITING.decrementAndGet();
            priorityCounted = false;
        }
    }
}
