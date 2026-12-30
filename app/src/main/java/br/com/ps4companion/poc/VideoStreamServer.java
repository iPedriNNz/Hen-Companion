package br.com.ps4companion.poc;

import android.content.Context;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.BufferedOutputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Servidor HTTP local (127.0.0.1, porta efêmera) que traduz os
 * pedidos Range do MediaPlayer/VideoView para leituras FTP com
 * REST no PS4. Assim o vídeo começa a tocar na hora — o player
 * pede o fim do arquivo (moov) e os trechos que precisa, e só
 * esses bytes atravessam a rede — sem baixar 128 MB antes.
 *
 * Só escuta no loopback do celular; nada é exposto na rede.
 * Fechar o servidor cancela a transmissão.
 */
public class VideoStreamServer {

    public interface ProgressListener {
        /** Maior posição já servida (bytes) e tamanho total. */
        void onServed(long furthestByte, long totalBytes);
    }

    private final Context context;
    private final String host;
    private final String remotePath;
    private long totalBytes;
    private final String mimeType;
    private final ProgressListener listener;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicLong furthest = new AtomicLong(0);
    private ServerSocket server;
    private FtpClient.QueueListener queueListener;

    /** Aviso quando o Range espera vaga no FTP (fila). */
    public void setQueueListener(
            FtpClient.QueueListener listener) {
        this.queueListener = listener;
    }
    private Thread acceptThread;

    public VideoStreamServer(Context context, String host,
                             String remotePath, long totalBytes,
                             String mimeType,
                             ProgressListener listener) {
        this.context = context;
        this.host = host;
        this.remotePath = remotePath;
        this.totalBytes = totalBytes;
        this.mimeType = mimeType;
        this.listener = listener;
    }

    /** Sobe o servidor e devolve a URL local para o VideoView. */
    public String start() throws IOException {
        server = new ServerSocket(0, 16,
                InetAddress.getByName("127.0.0.1"));
        running.set(true);
        acceptThread = new Thread(new Runnable() {
            @Override public void run() { acceptLoop(); }
        }, "hen-video-stream");
        acceptThread.setDaemon(true);
        acceptThread.start();
        return "http://127.0.0.1:" + server.getLocalPort() + "/video";
    }

    public void stop() {
        running.set(false);
        try { if (server != null) server.close(); }
        catch (Exception ignored) {}
    }

    private void acceptLoop() {
        while (running.get()) {
            try {
                final Socket client = server.accept();
                Thread t = new Thread(new Runnable() {
                    @Override public void run() { handle(client); }
                }, "hen-video-conn");
                t.setDaemon(true);
                t.start();
            } catch (IOException e) {
                if (running.get()) {
                    // erro transitório de accept: continua
                    try { Thread.sleep(50); } catch (Exception ignored) {}
                }
            }
        }
    }

    private void handle(Socket client) {
        InputStream ftpStream = null;
        try {
            client.setSoTimeout(30000);
            try { client.setTcpNoDelay(true); }
            catch (Exception ignored) {}
            try { client.setSendBufferSize(1048576); }
            catch (Exception ignored) {}
            BufferedReader in = new BufferedReader(new InputStreamReader(
                    client.getInputStream(), StandardCharsets.US_ASCII));
            String requestLine = in.readLine();
            if (requestLine == null) return;
            boolean head = requestLine.startsWith("HEAD");
            long start = 0;
            long end = totalBytes > 0 ? totalBytes - 1 : -1;
            boolean ranged = false;
            String line;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                String lower = line.toLowerCase(java.util.Locale.US);
                if (lower.startsWith("range:")) {
                    String spec = line.substring(6).trim();
                    if (spec.startsWith("bytes=")) {
                        String[] parts = spec.substring(6).split("-", -1);
                        try {
                            if (!parts[0].trim().isEmpty()) {
                                start = Long.parseLong(parts[0].trim());
                                ranged = true;
                            } else if (parts.length > 1
                                    && !parts[1].trim().isEmpty()
                                    && totalBytes > 0) {
                                // Sufixo: bytes=-N (ultimos N)
                                long suffix = Long.parseLong(
                                        parts[1].trim());
                                start = Math.max(0,
                                        totalBytes - suffix);
                                end = totalBytes - 1;
                                ranged = true;
                            }
                            if (parts.length > 1
                                    && !parts[1].trim().isEmpty()
                                    && !parts[0].trim().isEmpty()) {
                                end = Long.parseLong(parts[1].trim());
                                ranged = true;
                            }
                        } catch (NumberFormatException ignored) {}
                    }
                }
            }
            if (totalBytes <= 0) {
                // LIST nao trouxe tamanho: pergunta ao FTP uma vez.
                try {
                    FtpClient probeFtp = new FtpClient(context,
                            host, 2121);
                    probeFtp.setPriority(true);
                    probeFtp.setQueueListener("capture_video",
                            queueListener);
                    probeFtp.connect();
                    long sz = probeFtp.size(remotePath);
                    probeFtp.close();
                    if (sz > 0) totalBytes = sz;
                } catch (Exception ignored) {}
                if (totalBytes > 0 && end < 0) end = totalBytes - 1;
            }
            if (totalBytes > 0) {
                if (start < 0) start = 0;
                if (start >= totalBytes) start = totalBytes - 1;
                if (end < start || end >= totalBytes) end = totalBytes - 1;
            }
            long length = totalBytes > 0 ? (end - start + 1) : -1;

            OutputStream out = new BufferedOutputStream(
                    client.getOutputStream(), 262144);
            StringBuilder headers = new StringBuilder();
            headers.append(ranged && totalBytes > 0
                    ? "HTTP/1.1 206 Partial Content\r\n"
                    : "HTTP/1.1 200 OK\r\n");
            headers.append("Content-Type: ").append(mimeType).append("\r\n");
            headers.append("Accept-Ranges: bytes\r\n");
            if (length >= 0) {
                headers.append("Content-Length: ").append(length)
                        .append("\r\n");
            }
            if (ranged && totalBytes > 0) {
                headers.append("Content-Range: bytes ").append(start)
                        .append('-').append(end).append('/')
                        .append(totalBytes).append("\r\n");
            }
            headers.append("Connection: close\r\n\r\n");
            out.write(headers.toString()
                    .getBytes(StandardCharsets.US_ASCII));
            out.flush();
            if (head) return;

            byte[] buf = new byte[262144];
            long lastNotifyMs = 0;
            long remaining = length;
            long pos = start;
            int retries = 0;
            // Retry de Range: se o FTP cair no meio (video
            // travava em 1s e nao continuava), reabre a
            // leitura na posicao exata ate 4 vezes antes de
            // encerrar a resposta.
            while (running.get() && (remaining < 0 || remaining > 0)) {
                FtpClient ftp = new FtpClient(context, host, 2121);
                ftp.setPriority(true);
                ftp.setQueueListener("capture_video", queueListener);
                try {
                    ftp.connect();
                    ftpStream = ftp.openRange(remotePath, pos);
                    while (running.get()
                            && (remaining < 0 || remaining > 0)) {
                        int want = remaining < 0 ? buf.length
                                : (int) Math.min(buf.length,
                                        remaining);
                        int n = ftpStream.read(buf, 0, want);
                        if (n == -1) break;
                        out.write(buf, 0, n);
                        // Sem flush por leitura: o buffer de
                        // 256 KB entrega em blocos; flush a
                        // cada pacote pequeno do FTP picava a
                        // reproducao.
                        pos += n;
                        retries = 0;
                        if (remaining > 0) remaining -= n;
                        long prev = furthest.get();
                        long nowMs = System.currentTimeMillis();
                        if (pos > prev
                                && furthest.compareAndSet(prev, pos)
                                && listener != null
                                && nowMs - lastNotifyMs >= 500) {
                            lastNotifyMs = nowMs;
                            listener.onServed(pos, totalBytes);
                        }
                    }
                    break; // EOF normal ou resposta completa
                } catch (Exception e) {
                    if (!running.get() || ++retries > 4) break;
                    try { Thread.sleep(400L * retries); }
                    catch (Exception ignored) {}
                } finally {
                    try {
                        if (ftpStream != null) ftpStream.close();
                    } catch (Exception ignored) {}
                    ftpStream = null;
                    ftp.close();
                }
            }
            try { out.flush(); } catch (Exception ignored) {}
        } catch (Exception ignored) {
            // Player fechou a conexão (seek/pause/sair) ou o FTP
            // recusou: encerra esta resposta; o player pede de novo
            // se ainda estiver aberto.
        } finally {
            try { if (ftpStream != null) ftpStream.close(); }
            catch (Exception ignored) {}
            try { client.close(); } catch (Exception ignored) {}
        }
    }
}
