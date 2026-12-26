package br.com.ps4companion.poc;

import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.SeekBar;
import android.view.Surface;
import android.view.TextureView;
import android.media.MediaPlayer;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * HEN Companion v0.15.0 — gerencia um PS4 desbloqueado pelo celular,
 * tudo pela rede local, sem servidor e sem instalar nada no console.
 *
 * Serviços usados (expostos pelo GoldHEN):
 *  - FTP 2121: biblioteca, capas, saves, envio de .pkg para /data/pkg
 *  - RPI 12801/12800: instalador remoto (só responde com o app
 *    aberto no PS4; 12801 = forks novos, 12800 = flatz classico)
 *  - BinLoader 9090: envio de payload escolhido pelo usuário e,
 *    só com consentimento explícito e revogável, do payload
 *    próprio opcional (asset hen-companion-payload.elf; código em
 *    payload/). Nunca conecta vazio — isso pode queimar o arm do
 *    BinLoader. Descoberta vasculha só a rede local e para no
 *    primeiro PS4 (janela curta para detectar um segundo).
 */
public class MainActivity extends Activity {

    private static final String PREFS = "ps4_companion";
    private static final int REQ_PICK_PKG = 101;
    private static final int REQ_PICK_BIN = 102;
    private static final int REQ_PICK_PHOTO = 103;
    private static final int REQ_PICK_FILE = 104;

    // Temas: "ps5" (padrão, dark azul elétrico com vidro translúcido)
    // e "ps4" (minimalista, fundo neutro, cards planos, azul clássico).
    // Só inspiração de linguagem visual — nenhum asset/logo da Sony.
    // A escolha fica em SharedPreferences ("theme") e vale na hora
    // via recreate(). As cores são campos de instância definidos em
    // applyThemePalette() antes de montar a interface.
    private boolean themePs4 = false;
    private boolean themeVice = false;
    private int BG_TOP, BG_BOTTOM, GLASS, GLASS_BORDER, TEXT, MUTED;
    private int ACCENT, ACCENT_DARK, ACCENT_END, NAV_BG, PLACEHOLDER;
    private int CARD_RADIUS, BUTTON_RADIUS;
    private static final int GREEN = Color.parseColor("#4ADE80");
    private static final int RED = Color.parseColor("#F87171");
    private static final int YELLOW = Color.parseColor("#FACC15");

    private void applyThemePalette() {
        String theme = prefs.getString("theme", "ps5");
        themePs4 = "ps4".equals(theme);
        themeVice = "vice".equals(theme);
        if (themePs4) {
            // PS4 minimalista: preto azulado discreto, sem brilho,
            // cards planos com borda fina, azul clássico do PS4.
            BG_TOP = Color.parseColor("#000000");
            BG_BOTTOM = Color.parseColor("#050505");
            GLASS = Color.parseColor("#101010");
            GLASS_BORDER = Color.parseColor("#2E2E2E");
            TEXT = Color.parseColor("#F2F4F7");
            MUTED = Color.parseColor("#9AA5B1");
            ACCENT = Color.parseColor("#0070D1");
            ACCENT_DARK = Color.parseColor("#0070D1");
            ACCENT_END = Color.parseColor("#0070D1");
            NAV_BG = Color.parseColor("#0A0A0A");
            PLACEHOLDER = Color.parseColor("#1A1A1A");
            CARD_RADIUS = 2;
            BUTTON_RADIUS = 2;
        } else if (themeVice) {
            // Vice Neon: pôr do sol vibrante rosa/roxo/ciano,
            // vidro e cantos arredondados. Nome próprio, sem
            // referência a nenhuma franquia.
            BG_TOP = Color.parseColor("#1B0533");
            BG_BOTTOM = Color.parseColor("#7C2D6E");
            GLASS = Color.argb(38, 255, 255, 255);
            GLASS_BORDER = Color.argb(90, 244, 114, 182);
            TEXT = Color.parseColor("#FFF7ED");
            MUTED = Color.parseColor("#F5C6E0");
            ACCENT = Color.parseColor("#22D3EE");
            ACCENT_DARK = Color.parseColor("#DB2777");
            ACCENT_END = Color.parseColor("#F97316");
            NAV_BG = Color.argb(240, 42, 10, 74);
            PLACEHOLDER = Color.parseColor("#3B0764");
            CARD_RADIUS = 24;
            BUTTON_RADIUS = 14;
        } else {
            // PS5 azul (padrão): gradiente azul elétrico, vidro.
            BG_TOP = Color.parseColor("#020617");
            BG_BOTTOM = Color.parseColor("#123B8F");
            GLASS = Color.argb(28, 255, 255, 255);
            GLASS_BORDER = Color.argb(46, 147, 197, 253);
            TEXT = Color.parseColor("#EAF2FF");
            MUTED = Color.parseColor("#9DB8DD");
            ACCENT = Color.parseColor("#38BDF8");
            ACCENT_DARK = Color.parseColor("#2563EB");
            ACCENT_END = Color.parseColor("#0EA5E9");
            NAV_BG = Color.argb(240, 7, 20, 46);
            PLACEHOLDER = Color.parseColor("#12325E");
            CARD_RADIUS = 24;
            BUTTON_RADIUS = 14;
        }
    }

    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    // Fila sequencial de BAIXA prioridade (biblioteca/mods/
    // capturas apos conectar): uma thread so, prioridade minima,
    // pausa enquanto o usuario usa FTP/video/instalacao.
    private final ExecutorService backgroundExecutor =
            Executors.newSingleThreadExecutor(
                    new java.util.concurrent.ThreadFactory() {
                        @Override public Thread newThread(Runnable r) {
                            Thread t = new Thread(r, "hen-background");
                            t.setDaemon(true);
                            t.setPriority(Thread.MIN_PRIORITY);
                            return t;
                        }
                    });
    // Miniaturas em executor proprio: a fila de segundo plano
    // pode estar pausada (galeria aberta) sem segurar as
    // miniaturas que a galeria esta esperando.
    private final ExecutorService thumbsExecutor =
            Executors.newSingleThreadExecutor(
                    new java.util.concurrent.ThreadFactory() {
                        @Override public Thread newThread(Runnable r) {
                            Thread t = new Thread(r, "hen-thumbs");
                            t.setDaemon(true);
                            t.setPriority(Thread.MIN_PRIORITY);
                            return t;
                        }
                    });
    private volatile boolean backgroundRefreshQueued = false;
    private volatile boolean backgroundRefreshDone = false;
    private volatile long backgroundLastDoneMs = 0;
    // Cache fresco nao reatualiza a toa (voltar do segundo
    // plano nao e motivo para reler biblioteca/trofeus).
    private static final long CACHE_FRESH_MS = 15L * 60 * 1000;

    private boolean cacheFresh(String prefKey) {
        long at = prefs == null ? 0 : prefs.getLong(prefKey, 0);
        return at > 0
                && System.currentTimeMillis() - at < CACHE_FRESH_MS;
    }
    private volatile boolean videoStreamActive = false;
    private volatile boolean captureTransferActive = false;
    private volatile boolean installTransferActive = false;
    private volatile boolean capturesBackground = false;
    private volatile boolean modsBackground = false;
    private SharedPreferences prefs;

    // Navegação
    private FrameLayout pageHost;
    private final List<View> pages = new ArrayList<>();
    private final List<LinearLayout> navItems = new ArrayList<>();
    private final List<NavIconView> navIcons = new ArrayList<>();
    private final List<TextView> navLabels = new ArrayList<>();
    private final List<View> navIndicators = new ArrayList<>();
    private final List<FrameLayout> navCircles = new ArrayList<>();
    private int currentPage = 0;

    // Início / perfil
    private ImageView avatarView;
    // Avatar lido nesta sessão: sobrevive mesmo se gravar/relêr o
    // cache local falhar (a Home não volta ao rostinho genérico).
    private volatile Bitmap ps4AvatarBitmap;
    private TextView profileNameView;
    private TextView profileSourceView;
    private TextView profileDiagView;
    private TextView homeStatusView;
    private TextView connectionStatusView;
    private LinearLayout connTag;
    private View connDot;
    private TextView connTagText;
    private TextView connTagIp;
    private TextView lastSyncView;
    private LinearLayout manualIpBox;
    private Button manualIpToggle;
    private Button discoverBtn;
    private Button reconnectBtn;
    private LinearLayout nowPlayingCard;
    private LinearLayout installCardContainer;
    private ImageView nowPlayingCover;
    private TextView nowPlayingText;
    private boolean searching = false;
    private boolean connected = false;
    private long lastSyncMs = 0;
    private EditText ipField;

    // Biblioteca
    private GridView gridView;
    private TextView libraryStatus;
    private ProgressBar libraryProgress;
    private EditText searchField;
    private final List<GameTitle> allGames = new ArrayList<>();
    private final List<GameTitle> visibleGames = new ArrayList<>();
    private GameAdapter gameAdapter;
    private boolean libraryLoading = false;
    // Contadores da última atualização (diagnóstico recolhido):
    // capas/bancos reaproveitados do cache vs baixados de novo.
    private int coverCacheHits = 0;
    private int coverDownloads = 0;
    private boolean appDbFromCache = false;
    private int trophyDbCacheHits = 0;
    private int trophyDbDownloads = 0;
    private int trophyIconCacheHits = 0;
    private int trophyIconDownloads = 0;
    private TextView libraryEmptyView;
    private LinearLayout skeletonView;
    private Button favoritesFilterBtn;
    private Button sortBtn;
    private boolean favoritesOnly = false;
    private int categoryFilter = 0; // 0 jogos, 1 apps, 2 todos
    private final List<Button> categoryButtons = new ArrayList<>();
    private TextView libraryDiagView;
    private Button libraryDiagToggle;
    private final java.util.Set<String> catOverrideApp = new HashSet<>();
    private final java.util.Set<String> catOverrideGame = new HashSet<>();
    private int sortMode = 0; // 0 nome, 1 tamanho, 2 ordem do PS4
    private final Set<String> favorites = new HashSet<>();
    private final AtomicBoolean discoveryCancelled = new AtomicBoolean(false);
    private boolean discovering = false;

    // Troféus
    private TextView trophySummaryView;
    private LinearLayout trophySummaryContainer;
    private LinearLayout trophyDiagCard;
    private Button trophyDiagToggle;
    private TextView trophyStatusView;
    private TextView trophyDiagView;
    private LinearLayout trophyListContainer;
    private LinearLayout trophyRecentContainer;
    private EditText trophySearchField;
    private final List<TrophyData.TrophySet> trophySets = new ArrayList<>();
    private int[] trophyGradeUnlocked = new int[5];
    private int[] trophyGradeTotal = new int[5];
    private int trophyTotalUnlocked = 0;
    private int trophyTotalCount = 0;
    private boolean trophiesLoading = false;
    private volatile boolean forceTrophyReread = false;
    private final java.util.Set<String> selectedCaptures =
            new java.util.HashSet<>();
    private Button capturesDeleteBtn;
    private boolean modsShowAll = false;
    private Button modsFilterBtn;
    private TextView ftpQueueView;
    private final java.util.List<Integer> tempHistory =
            new java.util.ArrayList<>();
    private long tempHistoryLastMs = 0;
    private View tempGraphView;
    private final java.util.ArrayDeque<Runnable> speedQueue =
            new java.util.ArrayDeque<>();
    private String speedRunningKind = "";
    private boolean trophiesLoadedOnce = false;
    private final android.os.Handler trophySearchHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private int trophySearchGeneration = 0;
    private final Map<TrophyData.TrophySet, String> trophySearchIndex =
            new java.util.IdentityHashMap<>();
    private final Map<String, Bitmap> trophyCoverCache = new HashMap<>();

    // Sistema / diagnóstico
    private TextView systemStatusView; // detalhes crus (recolhido)
    private LinearLayout diagRows;
    private boolean diagChecked = false;
    private long diagFtpMs = -1;
    private String diagFtpError = "";
    private String diagBanner = "";
    private String diagRpi = "";
    /** ""=nao verificado, "none"=nenhum, senao caminhos com
     *  conteudo real (so diagnostico/log, nunca na tela). */
    private String diagUsb = "";
    private volatile String lastLoggedUsb = null;
    private String payloadFirmware = "";
    private HenDetector.HenInfo henInfo = new HenDetector.HenInfo();
    private TextView henBadgeView;
    private TextView consoleNameView;
    // Teste de velocidade (3 cards em Sistema)
    private EditText speedUrlField;
    private TextView speedPhoneResult, speedLocalResult, speedPs4Result;
    private ProgressBar speedPhoneProgress, speedLocalProgress,
            speedPs4Progress;
    private Button speedPhoneBtn, speedLocalBtn, speedPs4Btn;
    private final AtomicBoolean speedCancelled = new AtomicBoolean(false);
    private volatile boolean speedRunning = false;
    private volatile boolean speedPs4Running = false;
    private int payloadTempC = -1;
    private int payloadSocTempC = -1;
    private long payloadDirectMemBytes = -1;
    private long payloadTotalBytes = -1;
    private long payloadUptimeSeconds = -1;
    private String payloadModel = "";
    private boolean payloadModelUptimeLogged = false;
    private boolean payloadForceResend = false;
    private volatile boolean capturesScanning = false;
    private volatile boolean capturesDialogOpen = false;
    private volatile boolean capturesOpening = false;
    private volatile int capturesGeneration = 0;
    private volatile long capturesScanStartedMs = 0;
    private volatile String capturesLastError = "";
    private String capturesListDiagText = "";
    private String capturesThumbDiagText = "";
    private Dialog capturesDialog;
    private TextView capturesCountView;
    private TextView capturesStatusView;
    private ProgressBar capturesProgressView;
    private volatile String capturesStageText = "";
    private int capturesRenderGeneration = 0;
    private LinearLayout capturesGridHost;
    private TextView capturesDiagView;
    private Button capturesRefreshBtn;
    private int capturesFilter = 0;
    private final List<Capture> capturesCache = new ArrayList<>();
    private String capturesDiagText = "";
    private volatile String avatarDisplayState = "avatar exibição: ainda não aplicada";
    private final java.util.concurrent.atomic.AtomicBoolean payloadSending =
            new java.util.concurrent.atomic.AtomicBoolean(false);
    private volatile boolean profileRefreshing = false;
    private TextView homeTempView;
    private TextView bgStatusView;
    private TextView bgStatusViewMore;
    private volatile String bgStatusText = "";
    private volatile boolean payloadVerifying = false;
    private boolean overheatWasHot = false;

    // Instalar / payload
    private TextView installStatusView;
    private ProgressBar installProgress;
    private Uri pendingPkgUri;
    private String pendingPkgName;
    private long pendingPkgSize;

    static class GameTitle {
        String id;
        String name;
        String category = "";
        String version = "";
        boolean isApp = false;
        boolean platinum = false;
        Bitmap cover;
        long sizeBytes = -1; // pacote base (app.pkg), interno ou externo
        long patchSizeBytes = -1; // patch.pkg; 0 = sem patch, -1 = ?
        long dlcSizeBytes = -1; // soma dos ac.pkg; 0 = sem DLC, -1 = ?
        int dlcCount = 0;
        long dbSizeBytes = -1; // total reportado no app.db (validado)
        long totalSizeBytes = -1; // total usado na tela/ordenação
        int sizeVersion = 0; // 2 = medição v0.14.1 (LIST+DLC+app.db)
        int ps4Order = 0;
        long measuredSizeBytes() {
            if (sizeBytes <= 0) return -1;
            return sizeBytes + Math.max(0, patchSizeBytes)
                    + Math.max(0, dlcSizeBytes);
        }
        long displaySizeBytes() {
            if (totalSizeBytes > 0) return totalSizeBytes;
            long measured = measuredSizeBytes();
            return Math.max(measured, dbSizeBytes);
        }
        GameTitle(String id) { this.id = id; this.name = id; }
    }

    static class SaveGroup {
        String userId;
        String titleId;
        String remoteRoot;
        final List<String[]> files = new ArrayList<>(); // {caminho remoto, relativo, tamanho}
        long totalBytes = 0;
    }

    /**
     * Idioma: escolha manual salva ("pt"/"en"/"es"/"pl") ou, sem
     * escolha, o idioma do celular se suportado (pt/es/pl/en);
     * qualquer outro idioma cai no inglês (fallback).
     * Para adicionar um idioma: crie res/values-<código>/strings.xml
     * e inclua o código em SUPPORTED_LANGUAGES.
     */
    private static final String[] SUPPORTED_LANGUAGES = {"pt", "en", "es", "pl"};

    @Override
    protected void attachBaseContext(Context base) {
        SharedPreferences p = base.getSharedPreferences(PREFS, MODE_PRIVATE);
        // Atualizacao para a v0.19.1 (versionCode 45): quem estava
        // preso em outro idioma (ex.: celular em polones caindo no
        // portugues padrao) troca sozinho para o idioma detectado
        // do celular. So nesta atualizacao e so se ja havia versao
        // anterior instalada; instalacao nova ja nasce no detectado.
        // Depois, a troca manual em Configuracoes vale normalmente.
        int lastVersionCode = p.getInt("last_version_code", 0);
        if (lastVersionCode > 0 && lastVersionCode < 45
                && !p.getBoolean("lang_auto_switch_45", false)) {
            p.edit().putString("language", "auto")
                    .putBoolean("lang_auto_switch_45", true)
                    .putInt("last_version_code", 45).apply();
        } else if (lastVersionCode < 45) {
            p.edit().putInt("last_version_code", 45).apply();
        }
        String chosen = p.getString("language", "auto");
        String lang = null;
        if (chosen != null && !"auto".equals(chosen)) {
            for (String sup : SUPPORTED_LANGUAGES) {
                if (sup.equals(chosen)) lang = sup;
            }
        }
        if (lang == null) {
            String system = base.getResources().getConfiguration()
                    .getLocales().get(0).getLanguage();
            lang = "en";
            for (String sup : SUPPORTED_LANGUAGES) {
                if (sup.equals(system)) lang = sup;
            }
        }
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        Configuration config = new Configuration(
                base.getResources().getConfiguration());
        config.setLocale(locale);
        super.attachBaseContext(base.createConfigurationContext(config));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        CrashLog.install(this);
        // Progresso travado de versao/sessao anterior (vigia
        // preso) nao sobrevive a atualizacao do app.
        TransferNotifier.cancelStaleProgress(this);
        applyThemePalette();
        favorites.addAll(prefs.getStringSet("favorites", new HashSet<String>()));
        catOverrideApp.addAll(prefs.getStringSet("cat_override_app", new HashSet<String>()));
        catOverrideGame.addAll(prefs.getStringSet("cat_override_game", new HashSet<String>()));
        sortMode = prefs.getInt("sort_mode", 0);
        // Trocar idioma/tema chama recreate(): sem restaurar, o app
        // "desconectava" do PS4 (connected=false, sem reconectar).
        // Restauramos o estado salvo e, se estava conectado,
        // reconectamos direto no IP já conhecido (sem revarrer a
        // rede). Biblioteca/troféus do cache aparecem na hora,
        // durante a reconexão.
        boolean wasConnected = false;
        if (savedInstanceState != null) {
            wasConnected = savedInstanceState.getBoolean("connected", false);
            lastSyncMs = savedInstanceState.getLong("last_sync_ms", 0);
            categoryFilter = savedInstanceState.getInt("category_filter", 0);
            favoritesOnly = savedInstanceState.getBoolean("favorites_only", false);
            payloadActive = savedInstanceState.getBoolean("payload_active", false);
            monitoredTitleId = savedInstanceState.getString("monitored_id", "");
            monitoredTitleName = savedInstanceState.getString("monitored_name", "");
            monitoredSinceMs = savedInstanceState.getLong("monitored_since", 0);
            if (wasConnected && !ip().isEmpty()) {
                connected = true; // até a reconexão confirmar/derrubar
                searching = true; // tag amarela "procurando/conectando"
            }
        }
        final boolean reconnectDirect = wasConnected && !ip().isEmpty();
        // Sessão "jogando há" persistida: se o processo foi morto
        // em segundo plano, retoma do início salvo (não zera). A
        // próxima sonda confirma se o mesmo jogo continua aberto;
        // se fechou/trocou, SessionTracker fecha na última
        // observação.
        if (monitoredTitleId.isEmpty()) {
            monitoredTitleId = SessionTracker.currentId(this);
            monitoredTitleName = SessionTracker.currentName(this);
            monitoredSinceMs = SessionTracker.currentStartMs(this);
        }

        FrameLayout root = new FrameLayout(this);
        root.setClipChildren(false);
        root.setClipToPadding(false);
        if (themeVice) {
            GradientDrawable sunset = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.parseColor("#1B0533"),
                            Color.parseColor("#7C2D6E"),
                            Color.parseColor("#DB2777"),
                            Color.parseColor("#F97316")});
            root.setBackground(sunset);
        } else {
            root.setBackground(gradient(BG_TOP, BG_BOTTOM));
        }

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        column.setClipToPadding(false);
        root.addView(column, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        pageHost = new FrameLayout(this);
        column.addView(pageHost, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        pages.add(buildHomePage());
        pages.add(buildLibraryPage());
        pages.add(buildTrophiesPage());
        pages.add(buildInstallPage());
        pages.add(buildSystemPage());
        pages.add(buildMorePage());
        for (View p : pages) {
            p.setVisibility(View.GONE);
            pageHost.addView(p);
        }

        column.addView(buildBottomNav());
        setContentView(root);
        int startPage = savedInstanceState != null
                ? savedInstanceState.getInt("current_page", 0) : 0;
        showPage(Math.max(0, Math.min(startPage, pages.size() - 1)));
        refreshProfileHeader();
        // Segundo plano opcional (desligado por padrao): so
        // retoma se o usuario ligou nas Configuracoes.
        if (prefs.getBoolean("keep_alive_background", false)) {
            KeepAliveService.start(this);
        }
        // Atualizacao ANTES do payload: checagem rapida ao
        // abrir; havendo versao nova (nao dispensada), pergunta
        // atualizar ou continuar; o payload automatico espera a
        // decisao. Offline/erro: segue normal, sem travar.
        pageHost.postDelayed(new Runnable() {
            @Override public void run() {
                ensureUpdateGate(null);
            }
        }, 1200);
        // Aviso unico (v0.19.1): recomenda segundo plano + bateria
        // irrestrita, com botao para cada coisa e opcao de negar.
        // Espera o gate de atualizacao resolver para nao empilhar
        // dialogo sobre dialogo.
        if (savedInstanceState == null) {
            pageHost.postDelayed(new Runnable() {
                @Override public void run() {
                    if (!updateGateResolved) {
                        pageHost.postDelayed(this, 1500);
                        return;
                    }
                    showBackgroundRecommendationOnce();
                }
            }, 3500);
        }
        verifyPayloadNow();
        loadCachedLibrary();
        // Base de titulos conhecidos (aviso de novo na
        // biblioteca): nasce do cache local, em silencio.
        KnownTitles.seedFromLibraryCache(this);
        startLibraryAutoSync();
        updateLibraryControls();
        loadCachedTrophies();
        refreshPayloadStatusUi();
        if (savedInstanceState == null) {
            // Fluxo ideal: procura o PS4 sozinho ao abrir; o IP
            // manual só aparece se não encontrar.
            pageHost.post(new Runnable() {
                @Override public void run() { discoverPs4(); }
            });
        } else if (reconnectDirect) {
            // Recreate (idioma/tema/rotação) com conexão ativa:
            // reconecta direto no IP salvo, sem varrer a rede e
            // sem o usuário fazer nada. O cache já está na tela.
            homeStatusView.setTextColor(MUTED);
            homeStatusView.setText(getString(R.string.connecting_to, ip()));
            pageHost.post(new Runnable() {
                @Override public void run() { connectAndLoadProfile(); }
            });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("current_page", currentPage);
        // Estado que o recreate() (idioma/tema) não pode perder:
        // conexão, última sincronização, filtros da biblioteca e a
        // sessão de jogo monitorada pelo payload.
        outState.putBoolean("connected", connected);
        outState.putLong("last_sync_ms", lastSyncMs);
        outState.putInt("category_filter", categoryFilter);
        outState.putBoolean("favorites_only", favoritesOnly);
        outState.putBoolean("payload_active", payloadActive);
        outState.putString("monitored_id", monitoredTitleId);
        outState.putString("monitored_name", monitoredTitleName);
        outState.putLong("monitored_since", monitoredSinceMs);
    }

    // ---------------------------------------------------------------- UI base

    private View buildBottomNav() {
        // Barra inferior: cada aba é uma coluna com indicador no
        // topo, ícone desenhado (linha fina, mesmo estilo nas 5
        // abas, sem emoji) EM CIMA e rótulo EMBAIXO, centralizados.
        // Ícone e rótulo são views separadas de propósito: antes os
        // dois vinham numa string só com quebra de linha, o aapt
        // colapsava a quebra e o texto quebrava no meio da palavra
        // ("Bibli-oteca") no M23. Rótulo em linha única, 11sp com
        // autosize até 9sp: "Biblioteca" cabe nos ~72dp de cada aba
        // numa tela de 360dp. Área de toque de 68dp de altura.
        // v0.19: barra flutuante arredondada com margem lateral.
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        // Fundo no tom do tema (nada de azul/preto destoando no
        // Vice Neon): roxo profundo no Vice, marinho no PS5,
        // quase preto no PS4 minimalista.
        // Translúcida (frosted, alpha ~0.85): o fundo do tema
        // aparece de leve atrás, rótulos seguem legíveis.
        int[] navColors = themeVice
                ? new int[]{Color.argb(217, 42, 10, 74),
                        Color.argb(217, 74, 16, 89)}
                : themePs4
                ? new int[]{Color.argb(222, 5, 5, 5),
                        Color.argb(222, 16, 16, 16)}
                : new int[]{Color.argb(222, 7, 20, 46),
                        Color.argb(222, 11, 36, 80)};
        GradientDrawable navBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, navColors);
        navBg.setCornerRadius(dp(themePs4 ? 14 : 26));
        navBg.setStroke(dp(1), GLASS_BORDER);
        nav.setBackground(navBg);
        nav.setElevation(dp(8));
        nav.setClipChildren(false);
        nav.setClipToPadding(false);
        // Barra compacta: 60dp de altura (era ~88dp). O espaço
        // pro círculo ativo subir fica reservado no wrapper
        // (10dp acima da barra), então nada corta e a barra
        // em si não cresce.
        nav.setPadding(dp(6), dp(3), dp(6), dp(3));
        FrameLayout.LayoutParams navLp =
                new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
        navLp.topMargin = dp(10);
        nav.setLayoutParams(navLp);
        // Barra enxuta (v0.16): Inicio, Biblioteca, Trofeus,
        // Mais. Instalar/Sistema/Capturas/Arquivos/Mods/
        // Relatorio/Configuracoes vivem na secao Mais.
        String[] labels = {getString(R.string.nav_home), getString(R.string.nav_library), getString(R.string.nav_trophies), getString(R.string.nav_more)};
        int[] pageIndex = {0, 1, 2, 5};
        int[] iconKind = {0, 1, 2, 5};
        for (int i = 0; i < labels.length; i++) {
            final int index = pageIndex[i];
            String label = labels[i];

            LinearLayout item = column();
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setPadding(dp(1), 0, dp(1), 0);
            item.setClickable(true);
            item.setFocusable(true);
            item.setClipChildren(false);
            item.setClipToPadding(false);
            item.setContentDescription(label);

            // Circulo do icone: inativo transparente e plano;
            // ativo vira botao circular elevado que sobe acima
            // da barra (estilo referencia), icone branco dentro.
            FrameLayout circle = new FrameLayout(this);
            NavIconView iconView = new NavIconView(this, iconKind[i]);
            iconView.setColor(MUTED);
            FrameLayout.LayoutParams iconParams =
                    new FrameLayout.LayoutParams(dp(22), dp(22));
            iconParams.gravity = Gravity.CENTER;
            iconView.setLayoutParams(iconParams);
            circle.addView(iconView);
            item.addView(circle, new LinearLayout.LayoutParams(
                    dp(40), dp(40)));
            navCircles.add(circle);
            navIcons.add(iconView);

            TextView labelView = text(label, 11, MUTED, false);
            labelView.setGravity(Gravity.CENTER);
            labelView.setSingleLine(true);
            labelView.setMaxLines(1);
            labelView.setEllipsize(TextUtils.TruncateAt.END);
            labelView.setIncludeFontPadding(false);
            labelView.setAutoSizeTextTypeUniformWithConfiguration(
                    9, 11, 1, TypedValue.COMPLEX_UNIT_SP);
            LinearLayout.LayoutParams labelParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            labelParams.topMargin = dp(1);
            labelView.setLayoutParams(labelParams);
            item.addView(labelView);
            navLabels.add(labelView);

            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showPage(index); }
            });
            navItems.add(item);
            nav.addView(item, new LinearLayout.LayoutParams(0, dp(54), 1f));
        }
        // Wrapper reserva os 10dp acima da barra pro círculo
        // ativo (40dp, sobe 12dp) ficar inteiro dentro dos
        // limites do pai: sem corte, sem barra mais alta.
        // Total ocupado: 10 + 60 + margens, contra ~104dp antes.
        FrameLayout wrap = new FrameLayout(this);
        wrap.setClipChildren(false);
        wrap.setClipToPadding(false);
        wrap.addView(nav);
        LinearLayout.LayoutParams wrapLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
        wrapLp.leftMargin = dp(14); wrapLp.rightMargin = dp(14);
        wrapLp.bottomMargin = dp(10); wrapLp.topMargin = dp(2);
        wrap.setLayoutParams(wrapLp);
        return wrap;
    }

    private void showPage(int index) {
        int previous = currentPage;
        currentPage = index;
        for (int i = 0; i < pages.size(); i++) {
            pages.get(i).setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        // Instalar(3)/Sistema(4)/Mais(5) acendem a aba Mais.
        int navActive = index <= 2 ? index : 3;
        for (int i = 0; i < navIcons.size(); i++) {
            boolean active = i == navActive;
            navIcons.get(i).setColor(active
                    ? Color.WHITE : MUTED);
            navLabels.get(i).setTextColor(active ? ACCENT : MUTED);
            navLabels.get(i).setTypeface(active
                    ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            FrameLayout circle = navCircles.get(i);
            if (active) {
                // Gradiente do tema: Vice rosa->laranja (por do
                // sol), PS5 azul->ciano, PS4 azul classico solido.
                GradientDrawable disc = themePs4
                        ? new GradientDrawable()
                        : new GradientDrawable(
                                GradientDrawable.Orientation.TL_BR,
                                themeVice
                                ? new int[]{ACCENT_DARK, ACCENT_END}
                                : new int[]{ACCENT_DARK, ACCENT});
                if (themePs4) disc.setColor(ACCENT);
                disc.setShape(GradientDrawable.OVAL);
                // Sem borda/outline: circulo limpo, so sombra
                // sutil da elevacao (pedido do Pedro).
                circle.setBackground(disc);
                circle.setElevation(dp(8));
                circle.setTranslationY(-dp(12));
            } else {
                circle.setBackground(null);
                circle.setElevation(0);
                circle.setTranslationY(0);
            }
        }
        if (index == 1 && allGames.isEmpty() && !libraryLoading) {
            loadLibrary(false);
        }
        if (index == 2 && !trophiesLoadedOnce && !trophiesLoading
                && !ip().isEmpty()) {
            loadTrophies();
        }
        if (index == 0 && avatarView != null) {
            refreshProfileHeader();
        }
        if (index == 4) {
            refreshSystemPage();
        }
        if (index == 0 || index == 4 || index == 5) {
            verifyPayloadNow();
        }
        if (index != previous) {
            final View page = pages.get(index);
            final int from = index > previous ? 24 : -24;
            // Animador SO na thread principal: chamar animate()
            // de thread de fundo derrubava a fila com
            // "Animators may only be run on Looper threads".
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    page.setAlpha(0f);
                    page.setTranslationX(dp(from));
                    page.animate().alpha(1f).translationX(0f)
                            .setDuration(220).start();
                }
            });
        }
    }

    private ScrollView scrollPage(LinearLayout content) {
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        content.setPadding(dp(20), dp(28), dp(20), dp(28));
        scroll.addView(content);
        return scroll;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout glassCard() {
        LinearLayout card = column();
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(GLASS);
        bg.setCornerRadius(dp(CARD_RADIUS));
        bg.setStroke(dp(themePs4 ? 1 : 1), GLASS_BORDER);
        card.setBackground(bg);
        if (!themePs4) card.setElevation(dp(2));
        card.setPadding(dp(themePs4 ? 14 : 16), dp(themePs4 ? 12 : 14),
                dp(themePs4 ? 14 : 16), dp(themePs4 ? 12 : 14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(14);
        card.setLayoutParams(p);
        return card;
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView sectionLabel(String s) {
        TextView t = text(s, 12, themePs4 ? MUTED : ACCENT, true);
        t.setLetterSpacing(themePs4 ? 0.06f : 0.22f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(20);
        t.setLayoutParams(p);
        return t;
    }

    /**
     * Botões nunca têm altura fixa: em meia largura (arquivos, mods)
     * o rótulo quebra em 2 linhas e a altura fixa cortava a segunda.
     * Altura mínima + padding vertical + autosize garantem que o
     * texto caiba inteiro em qualquer tema/idioma/largura.
     */
    private void styleButtonText(Button b, int maxSp, int minHeightDp) {
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setLineSpacing(0f, 1.05f);
        b.setMaxLines(3);
        b.setEllipsize(null);
        b.setMinHeight(dp(minHeightDp));
        b.setMinimumHeight(dp(minHeightDp));
        b.setPadding(dp(12), dp(6), dp(12), dp(6));
        b.setAutoSizeTextTypeUniformWithConfiguration(
                11, maxSp, 1, TypedValue.COMPLEX_UNIT_SP);
    }

    private Button primaryButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        styleButtonText(b, 14, 44);
        // v0.19: botao primario discreto (solido, sem neon/
        // elevacao pesada), referencia do port iOS.
        GradientDrawable flat = new GradientDrawable();
        flat.setColor(ACCENT_DARK);
        flat.setCornerRadius(dp(BUTTON_RADIUS));
        b.setBackground(flat);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(10);
        b.setLayoutParams(p);
        return b;
    }

    private Button ghostButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(TEXT);
        b.setTextSize(13);
        styleButtonText(b, 13, 42);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(GLASS);
        bg.setCornerRadius(dp(BUTTON_RADIUS));
        bg.setStroke(dp(1), GLASS_BORDER);
        b.setBackground(bg);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(8);
        b.setLayoutParams(p);
        return b;
    }


    /** Chip pequeno (tipo, tamanho, versão) no visual do tema. */
    private TextView chip(String label) {
        TextView t = text(label, 11, TEXT, true);
        t.setSingleLine(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(GLASS);
        bg.setCornerRadius(dp(999));
        bg.setStroke(dp(1), GLASS_BORDER);
        t.setBackground(bg);
        t.setPadding(dp(8), dp(4), dp(8), dp(4));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.rightMargin = dp(10);
        p.topMargin = dp(10);
        t.setLayoutParams(p);
        return t;
    }

    /**
     * Diálogo no visual do tema (nada de cinza padrão do Android):
     * fundo em gradiente do tema, cantos do tema, título e botões
     * próprios. Botões: labels/actions em pares; tocar fecha e roda
     * a ação (ação pode ser null).
     */
    private Dialog themedDialog(String title, View content,
                                String[] labels, final Runnable[] actions) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout root = column();
        GradientDrawable bg;
        if (themeVice) {
            bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.parseColor("#2A0A4A"),
                            Color.parseColor("#5B1B5E")});
        } else if (themePs4) {
            bg = new GradientDrawable();
            bg.setColor(Color.parseColor("#101010"));
        } else {
            bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{Color.parseColor("#071633"),
                            Color.parseColor("#0B2A5E")});
        }
        bg.setCornerRadius(dp(CARD_RADIUS));
        bg.setStroke(dp(1), GLASS_BORDER);
        root.setBackground(bg);
        root.setPadding(dp(20), dp(18), dp(20), dp(14));
        if (title != null && !title.isEmpty()) {
            TextView titleView = text(title, 20, TEXT, true);
            titleView.setMaxLines(2);
            root.addView(titleView);
        }
        if (content != null) {
            int contentHeight = ViewGroup.LayoutParams.WRAP_CONTENT;
            if (content.getLayoutParams() != null
                    && content.getLayoutParams().height > 0) {
                contentHeight = content.getLayoutParams().height;
            }
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, contentHeight);
            cp.topMargin = dp(10);
            root.addView(content, cp);
        }
        if (labels != null && labels.length > 0) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(12), 0, 0);
            for (int i = 0; i < labels.length; i++) {
                final int idx = i;
                Button b = ghostButton(labels[i]);
                // Peso igual: rótulo longo quebra dentro da metade
                // dele em vez de empurrar/cortar o botão vizinho.
                b.setLayoutParams(new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                ((LinearLayout.LayoutParams) b.getLayoutParams()).leftMargin =
                        i > 0 ? dp(10) : 0;
                ((LinearLayout.LayoutParams) b.getLayoutParams()).topMargin = 0;
                b.setPadding(dp(18), dp(12), dp(18), dp(12));
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        dialog.dismiss();
                        if (actions != null && idx < actions.length
                                && actions[idx] != null) actions[idx].run();
                    }
                });
                row.addView(b);
            }
            root.addView(row);
        }
        dialog.setContentView(root);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(
                            Color.TRANSPARENT));
            int w = (int) (getResources().getDisplayMetrics().widthPixels * 0.94f);
            dialog.getWindow().setLayout(w,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
        return dialog;
    }

    /** Botão que recolhe/expande um bloco (diagnósticos). */
    private Button diagToggleButton(final View target) {
        final Button b = ghostButton(getString(R.string.tech_details));
        target.setVisibility(View.GONE);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean show = target.getVisibility() != View.VISIBLE;
                target.setVisibility(show ? View.VISIBLE : View.GONE);
                b.setText(getString(show ? R.string.tech_details_hide
                        : R.string.tech_details));
            }
        });
        return b;
    }

    private GradientDrawable gradient(int from, int to) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        g.setCornerRadius(dp(BUTTON_RADIUS));
        return g;
    }

    private EditText inputField(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(TEXT);
        e.setTextSize(15);
        e.setMinHeight(dp(44));
        e.setInputType(inputType);
        e.setSingleLine(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(GLASS);
        bg.setCornerRadius(dp(BUTTON_RADIUS));
        bg.setStroke(dp(1), GLASS_BORDER);
        e.setBackground(bg);
        e.setPadding(dp(14), dp(9), dp(14), dp(9));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(8);
        e.setLayoutParams(p);
        return e;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String ip() {
        return prefs.getString("ip", "").trim();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    /** Log de acao relevante para o relatorio (regra do Pedro:
     *  tudo que for feito gera log, economiza diagnostico). */
    private void logAction(String area, String message) {
        ActionLog.record(this, area, message);
    }

    // ------------------------------------------------------------- Início

    private View buildHomePage() {
        LinearLayout content = column();

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = text("HEN COMPANION", 12, ACCENT, true);
        brand.setLetterSpacing(0.25f);
        brandRow.addView(brand, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView hcLogo = new ImageView(this);
        hcLogo.setImageBitmap(HcIcon.bitmap());
        hcLogo.setContentDescription("HEN Companion");
        brandRow.addView(hcLogo,
                new LinearLayout.LayoutParams(dp(36), dp(36)));
        content.addView(brandRow);

        // Tag de status moderna: pílula com ponto pulsante +
        // "Conectado" + IP pequeno; última atualização discreta.
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        statusRow.setPadding(0, dp(14), 0, 0);
        connTag = new LinearLayout(this);
        connTag.setOrientation(LinearLayout.HORIZONTAL);
        connTag.setGravity(Gravity.CENTER_VERTICAL);
        connTag.setPadding(dp(12), dp(7), dp(14), dp(7));
        connDot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(RED);
        connDot.setBackground(dotBg);
        connTag.addView(connDot, new LinearLayout.LayoutParams(dp(10), dp(10)));
        connTagText = text(getString(R.string.status_disconnected_tag),
                13, TEXT, true);
        connTagText.setPadding(dp(8), 0, 0, 0);
        connTag.addView(connTagText);
        connTagIp = text("", 12, MUTED, false);
        connTagIp.setPadding(dp(8), 0, 0, 0);
        connTag.addView(connTagIp);
        statusRow.addView(connTag, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        lastSyncView = text("", 11, MUTED, false);
        lastSyncView.setPadding(dp(10), 0, 0, 0);
        statusRow.addView(lastSyncView, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        content.addView(statusRow);
        // Selo do desbloqueio: icone generico desenhado no app
        // (nunca logo de terceiros) + nome e versao do FTP, que e
        // o que o banner realmente informa.
        LinearLayout henRow = new LinearLayout(this);
        henRow.setOrientation(LinearLayout.HORIZONTAL);
        henRow.setGravity(Gravity.CENTER_VERTICAL);
        henRow.setPadding(dp(2), dp(10), 0, 0);
        HenIconView henIcon = new HenIconView(this);
        henRow.addView(henIcon,
                new LinearLayout.LayoutParams(dp(20), dp(20)));
        henBadgeView = text("", 13, TEXT, true);
        henBadgeView.setPadding(dp(8), 0, 0, 0);
        henRow.addView(henBadgeView);
        content.addView(henRow);
        consoleNameView = text("", 12, MUTED, false);
        consoleNameView.setPadding(dp(30), dp(2), 0, 0);
        content.addView(consoleNameView);
        connectionStatusView = lastSyncView;
        // Temperatura em destaque no topo da Home (pedido do
        // Pedro): CPU/SoC grandes, faixa por cor, sem enterrar
        // em Sistema. Sem leitura, diz isso sem inventar.
        homeTempView = text(getString(R.string.home_temp_none),
                15, MUTED, true);
        homeTempView.setPadding(dp(2), dp(12), 0, 0);
        content.addView(homeTempView);
        bgStatusView = text(bgStatusText, 12, MUTED, false);
        bgStatusView.setPadding(dp(2), dp(6), 0, 0);
        bgStatusView.setVisibility(bgStatusText.isEmpty()
                ? View.GONE : View.VISIBLE);
        content.addView(bgStatusView);
        ftpQueueView = text("", 12, MUTED, false);
        ftpQueueView.setPadding(dp(2), dp(6), 0, 0);
        ftpQueueView.setVisibility(View.GONE);
        content.addView(ftpQueueView);
        refreshFtpQueueView();
        updateConnectionUi();
        updateTemperatureUi(payloadTempC, payloadSocTempC,
                payloadActive);

        LinearLayout profileCard = glassCard();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        avatarView = new ImageView(this);
        avatarView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatarView.setAdjustViewBounds(false);
        avatarView.setMinimumWidth(dp(64));
        avatarView.setMinimumHeight(dp(64));
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(PLACEHOLDER);
        circle.setStroke(dp(2), ACCENT);
        avatarView.setBackground(circle);
        // Sem clipToOutline: a foto ja chega recortada em circulo
        // (circularAvatar). O clip+outline escondia a foto em
        // alguns aparelhos mesmo com cache certo (440x440).
        avatarView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showEditProfileDialog();
            }
        });
        row.addView(avatarView, new LinearLayout.LayoutParams(dp(64), dp(64)));

        LinearLayout nameCol = column();
        nameCol.setPadding(dp(14), 0, 0, 0);
        profileNameView = text(getString(R.string.player), 22, TEXT, true);
        profileNameView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showEditProfileDialog();
            }
        });
        profileSourceView = text(getString(R.string.profile_not_loaded), 12, MUTED, false);
        nameCol.addView(profileNameView);
        nameCol.addView(profileSourceView);
        row.addView(nameCol, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        profileCard.addView(row);

        profileDiagView = text("", 11, MUTED, false);
        profileDiagView.setVisibility(View.GONE);
        // UM botao central com TODOS os relatorios (perfil,
        // capturas, biblioteca, trofeus, payload, sistema,
        // erros): nada de parede de texto espalhada nas telas.
        Button techReport = ghostButton(
                getString(R.string.tech_report));
        techReport.setTextSize(12);
        techReport.setAlpha(0.75f);
        techReport.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showTechnicalReport();
            }
        });
        profileCard.addView(techReport);
        content.addView(profileCard);

        // "Jogando agora" (payload): escondido sem jogo aberto.
        nowPlayingCard = glassCard();
        LinearLayout npRow = new LinearLayout(this);
        npRow.setOrientation(LinearLayout.HORIZONTAL);
        npRow.setGravity(Gravity.CENTER_VERTICAL);
        nowPlayingCover = new ImageView(this);
        nowPlayingCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        npRow.addView(nowPlayingCover,
                new LinearLayout.LayoutParams(dp(56), dp(56)));
        nowPlayingText = text("", 15, TEXT, true);
        nowPlayingText.setPadding(dp(14), 0, 0, 0);
        npRow.addView(nowPlayingText);
        nowPlayingCard.addView(npRow);
        nowPlayingCard.setVisibility(View.GONE);
        content.addView(nowPlayingCard);

        // Instalando no PS4 (vigia): card vivo na Home com
        // capa/nome/tamanho observado/estado; some ao concluir.
        installCardContainer = column();
        content.addView(installCardContainer);
        installUiListener = new Runnable() {
            @Override public void run() { refreshInstallCard(); }
        };
        refreshInstallCard();

        content.addView(sectionLabel(getString(R.string.connection_section)));
        LinearLayout connCard = glassCard();
        discoverBtn = primaryButton(getString(R.string.discover_ps4));
        discoverBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { discoverPs4(); }
        });
        connCard.addView(discoverBtn);
        // Conectado: procurar/manual somem; sobra só reconectar
        // discreto (trocar de console = desconectar antes).
        reconnectBtn = ghostButton(getString(R.string.reconnect_ps4));
        reconnectBtn.setVisibility(View.GONE);
        reconnectBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                connected = false;
                updateConnectionUi();
                discoverPs4();
            }
        });
        connCard.addView(reconnectBtn);

        // IP manual escondido por padrão: só fallback discreto.
        manualIpToggle = ghostButton(getString(R.string.manual_ip_toggle));
        manualIpBox = column();
        manualIpBox.setVisibility(View.GONE);
        manualIpBox.addView(text(getString(R.string.ip_label), 13, MUTED, true));
        ipField = inputField(getString(R.string.ip_hint),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        String savedIp = ip();
        if (!savedIp.isEmpty()) ipField.setText(savedIp);
        manualIpBox.addView(ipField);
        Button connectBtn = ghostButton(getString(R.string.connect_manual));
        connectBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { connectAndLoadProfile(); }
        });
        manualIpBox.addView(connectBtn);
        manualIpToggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean show = manualIpBox.getVisibility() != View.VISIBLE;
                manualIpBox.setVisibility(show ? View.VISIBLE : View.GONE);
                manualIpToggle.setText(getString(show
                        ? R.string.manual_ip_hide : R.string.manual_ip_toggle));
            }
        });
        connCard.addView(manualIpToggle);
        connCard.addView(manualIpBox);

        homeStatusView = text(getString(R.string.home_hint), 13, MUTED, false);
        homeStatusView.setPadding(0, dp(12), 0, 0);
        connCard.addView(homeStatusView);
        content.addView(connCard);

        content.addView(sectionLabel(getString(R.string.shortcuts_section)));
        Button goLibrary = ghostButton(getString(R.string.go_library));
        goLibrary.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPage(1); }
        });
        content.addView(goLibrary);
        Button goTrophies = ghostButton(getString(R.string.go_trophies));
        goTrophies.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPage(2); }
        });
        content.addView(goTrophies);
        Button goMore = ghostButton(getString(R.string.go_more));
        goMore.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showPage(5); }
        });
        content.addView(goMore);
        payloadStatusView = text(
                getString(R.string.payload_status_unknown), 12, MUTED, false);
        payloadStatusView.setPadding(dp(4), dp(14), dp(4), 0);
        content.addView(payloadStatusView);
        payloadResendBtnHome = ghostButton(
                getString(R.string.payload_resend));
        payloadResendBtnHome.setVisibility(View.GONE);
        payloadResendBtnHome.setOnClickListener(
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        confirmResendPayload();
                    }
                });
        content.addView(payloadResendBtnHome);
        return scrollPage(content);
    }

    private void refreshFtpQueueView() {
        if (ftpQueueView == null) return;
        java.util.List<String> waiting =
                FtpClient.waitingLabels();
        int active = FtpClient.activeConnections();
        if (waiting.isEmpty()) {
            ftpQueueView.setVisibility(View.GONE);
            return;
        }
        ftpQueueView.setVisibility(View.VISIBLE);
        ftpQueueView.setText(getString(R.string.ftp_queue_visible,
                active, waiting.size(),
                join(waiting, ", ")));
        ftpQueueView.postDelayed(new Runnable() {
            @Override public void run() { refreshFtpQueueView(); }
        }, 2000);
    }

    private void updateConnectionUi() {
        if (connTag == null) return;
        int color = searching ? YELLOW : (connected ? GREEN : RED);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Color.argb(themePs4 ? 255 : 46,
                Color.red(color), Color.green(color), Color.blue(color)));
        if (themePs4) pill.setColor(Color.parseColor("#101010"));
        pill.setCornerRadius(dp(999));
        pill.setStroke(dp(1), color);
        connTag.setBackground(pill);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(color);
        connDot.setBackground(dotBg);
        connDot.clearAnimation();
        if (connected || searching) {
            AlphaAnimation pulse = new AlphaAnimation(1f, 0.25f);
            pulse.setDuration(700);
            pulse.setRepeatMode(Animation.REVERSE);
            pulse.setRepeatCount(Animation.INFINITE);
            connDot.startAnimation(pulse);
        }
        connTagText.setText(getString(searching
                ? R.string.status_searching_tag
                : connected ? R.string.status_connected_tag
                : R.string.status_disconnected_tag));
        connTagText.setTextColor(color);
        connTagIp.setText(connected && !ip().isEmpty() ? ip() : "");
        // Conectado é conectado: some procurar/manual, fica só
        // reconectar discreto. Procurando também esconde manual.
        if (discoverBtn != null) {
            discoverBtn.setVisibility(connected
                    ? View.GONE : View.VISIBLE);
        }
        if (manualIpToggle != null) {
            manualIpToggle.setVisibility(connected
                    ? View.GONE : View.VISIBLE);
        }
        if (connected && manualIpBox != null) {
            manualIpBox.setVisibility(View.GONE);
        }
        if (reconnectBtn != null) {
            reconnectBtn.setVisibility(connected && !searching
                    ? View.VISIBLE : View.GONE);
        }
        refreshHenUi();
        if (lastSyncView != null) {
            lastSyncView.setText(lastSyncMs > 0
                    ? getString(R.string.status_last_sync,
                            new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
                                    .format(new Date(lastSyncMs)))
                    : "");
        }
    }

    private void showManualIp() {
        if (manualIpBox != null) manualIpBox.setVisibility(View.VISIBLE);
        if (manualIpToggle != null) {
            manualIpToggle.setText(getString(R.string.manual_ip_hide));
        }
    }

    private void refreshProfileHeader() {
        String manualName = prefs.getString("manual_name", "");
        String displayName = prefs.getString("ps4_display_name", "");
        String ps4Name = prefs.getString("ps4_profile_name", "");
        String onlineId = prefs.getString("ps4_online_id", "");
        String localName = prefs.getString("ps4_local_name", "");
        // Nome de exibição (online.json/cache ou payload) vence o
        // nome local/ID (username.dat): são coisas diferentes.
        String shownName = !displayName.isEmpty() ? displayName
                : !ps4Name.isEmpty() && !ps4Name.equals(onlineId)
                        && !ps4Name.equals(localName) ? ps4Name
                : !onlineId.isEmpty() ? onlineId : localName;
        if (!manualName.isEmpty()) {
            profileNameView.setText(manualName);
            profileSourceView.setText(getString(R.string.name_manual_source));
        } else if (!shownName.isEmpty()) {
            profileNameView.setText(shownName);
            if (!displayName.isEmpty() && !onlineId.isEmpty()
                    && !onlineId.equals(displayName)) {
                profileSourceView.setText(
                        getString(R.string.profile_online_id, onlineId));
            } else if (displayName.isEmpty() && !onlineId.isEmpty()
                    && shownName.equals(onlineId)) {
                // Só o ID online foi achado: não afirmar que é o nome.
                profileSourceView.setText(
                        getString(R.string.profile_online_id, onlineId));
            } else if (displayName.isEmpty() && !localName.isEmpty()
                    && shownName.equals(localName)) {
                profileSourceView.setText(
                        getString(R.string.profile_local_name, localName));
            } else {
                profileSourceView.setText(
                        getString(R.string.profile_source_ps4_name));
            }
        } else {
            profileNameView.setText(getString(R.string.player));
            String diag = prefs.getString("profile_diag", "");
            profileSourceView.setText(diag.isEmpty()
                    ? getString(R.string.connect_profile_hint)
                    : getString(R.string.profile_not_exposed));
        }
        if (profileDiagView != null) {
            profileDiagView.setText(prefs.getString("profile_diag", ""));
        }
        // Foto manual só vence se foi escolhida explicitamente nesta
        // versão; arquivo antigo sem essa marca não pode esconder o
        // avatar real lido do cache de perfil do PS4.
        Bitmap ps4Photo = ps4AvatarBitmap != null ? ps4AvatarBitmap
                : loadLocalBitmap("ps4_avatar.png");
        Bitmap manualPhoto = loadLocalBitmap("profile_photo.png");
        // Manual SÓ vence com marca explícita; arquivo antigo sem
        // manual_photo=true nunca substitui nem esconde o avatar
        // do PS4 (e sem avatar do PS4, mostra o placeholder).
        Bitmap photo = prefs.getBoolean("manual_photo", false)
                && manualPhoto != null ? manualPhoto : ps4Photo;
        boolean manualChosen = prefs.getBoolean("manual_photo", false)
                && manualPhoto != null;
        boolean photoEmpty = photo != null && !manualChosen
                && avatarLooksEmpty(photo);
        Bitmap shown;
        if (photo != null && !photoEmpty) {
            shown = circularAvatar(photo);
        } else {
            // Sem foto com conteudo: inicial do nome em circulo
            // contrastante — visivel e honesto, nunca um circulo
            // vazio igual ao fundo do card.
            String who = !manualName.isEmpty() ? manualName
                    : !shownName.isEmpty() ? shownName : "P";
            shown = initialAvatar(who);
        }
        avatarView.setBackground(null);
        avatarView.setImageBitmap(shown);
        avatarView.setVisibility(View.VISIBLE);
        avatarView.setAlpha(1f);
        avatarView.invalidate();
        avatarView.requestLayout();
        avatarDisplayState = "avatar exibição: bitmap "
                + (photo != null
                        ? photo.getWidth() + "x" + photo.getHeight()
                        : "ausente")
                + " · fonte "
                + (prefs.getBoolean("manual_photo", false)
                        && manualPhoto != null ? "manual"
                        : ps4AvatarBitmap != null ? "memória"
                        : ps4Photo != null ? "cache local" : "nenhuma")
                + (photo != null
                        ? " · " + avatarStatsText(photo) : "")
                + (photoEmpty ? " · VAZIO/PADRAO -> inicial" : "")
                + " · final " + avatarStatsText(shown)
                + " · drawable "
                + (avatarView.getDrawable() != null
                        ? avatarView.getDrawable().getClass()
                                .getSimpleName() : "null")
                + " · viewId=" + System.identityHashCode(avatarView)
                + " shown=" + avatarView.isShown()
                + " · view " + avatarView.getWidth() + "x"
                + avatarView.getHeight();
        // Dimensoes reais so existem apos o layout: reler no
        // post para o relatorio nao mostrar 0x0 (leitura antes
        // da medida nao e a causa, mas escondia o estado real).
        final String baseState = avatarDisplayState;
        avatarView.post(new Runnable() {
            @Override public void run() {
                avatarDisplayState = baseState.replaceAll(
                        "view [0-9]+x[0-9]+$",
                        "view " + avatarView.getWidth() + "x"
                                + avatarView.getHeight()
                                + " · visivel="
                                + (avatarView.getVisibility()
                                        == View.VISIBLE)
                                + " · alpha=" + avatarView.getAlpha());
            }
        });
    }

    /** Recorta a foto em circulo achatando o alfa sobre o fundo:
     *  avatar da PSN pode vir PNG com transparencia e o
     *  clipToOutline da ImageView nao desenhava nada na Home
     *  mesmo com a foto certa no cache (440x440). */
    private Bitmap circularAvatar(Bitmap src) {
        int side = Math.min(src.getWidth(), src.getHeight());
        if (side <= 0) return src;
        Bitmap square = Bitmap.createBitmap(src,
                (src.getWidth() - side) / 2,
                (src.getHeight() - side) / 2, side, side);
        int out = 256;
        Bitmap result = Bitmap.createBitmap(out, out,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG
                | Paint.FILTER_BITMAP_FLAG);
        // Fundo contrastante com o card: avatar claro/
        // transparente sobre fundo igual ao card sumia.
        paint.setColor(Color.rgb(30, 58, 95));
        canvas.drawCircle(out / 2f, out / 2f, out / 2f, paint);
        Path clip = new Path();
        clip.addCircle(out / 2f, out / 2f, out / 2f,
                Path.Direction.CW);
        canvas.clipPath(clip);
        canvas.drawBitmap(square, null,
                new RectF(0, 0, out, out), paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(4));
        paint.setColor(ACCENT);
        canvas.drawCircle(out / 2f, out / 2f,
                out / 2f - dp(2), paint);
        return result;
    }

    /** Circulo com a inicial do nome (fallback sem foto). */
    private Bitmap initialAvatar(String name) {
        int out = 256;
        Bitmap result = Bitmap.createBitmap(out, out,
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(ACCENT_DARK);
        canvas.drawCircle(out / 2f, out / 2f, out / 2f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(4));
        paint.setColor(ACCENT);
        canvas.drawCircle(out / 2f, out / 2f,
                out / 2f - dp(2), paint);
        String letter = "?";
        String clean = name == null ? "" : name.trim();
        if (!clean.isEmpty()) {
            letter = clean.substring(0, 1)
                    .toUpperCase(Locale.US);
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.WHITE);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(out * 0.44f);
        paint.setTextAlign(Paint.Align.CENTER);
        android.graphics.Paint.FontMetrics fm =
                paint.getFontMetrics();
        canvas.drawText(letter, out / 2f,
                out / 2f - (fm.ascent + fm.descent) / 2f, paint);
        return result;
    }

    private void showEditProfileDialog() {
        LinearLayout box = column();
        box.addView(text(getString(R.string.name_photo_msg), 13, MUTED,
                false));
        final EditText nameInput = inputField(getString(R.string.your_name),
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        nameInput.setText(prefs.getString("manual_name", ""));
        box.addView(nameInput);
        Button photoBtn = ghostButton(getString(R.string.choose_photo));
        photoBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.setType("image/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(intent, REQ_PICK_PHOTO);
            }
        });
        box.addView(photoBtn);
        themedDialog(getString(R.string.name_photo_title), box,
                new String[]{getString(R.string.save),
                        getString(R.string.cancel)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        prefs.edit().putString("manual_name",
                                nameInput.getText().toString().trim())
                                .apply();
                        refreshProfileHeader();
                    }
                }, null});
    }

    /**
     * Conecta no FTP e tenta descobrir o perfil: usuários em /user/home/
     * e avatar em caminhos prováveis. Nome do perfil não fica em arquivo
     * simples acessível via FTP (fica no registro do sistema), então sem
     * inventar: se não achar, o fallback manual assume.
     */
    /**
     * Atualizar perfil sob demanda: relê nome/foto via FTP e
     * aplica na tela assim que termina, sem sair e voltar.
     * Cache antigo sem foto (ou com o rostinho padrão gravado
     * por versão anterior) nunca bloqueia a foto nova: se a
     * releitura não achar foto, o cache velho é apagado.
     */
    private void refreshProfileOnly() {
        if (profileRefreshing) return;
        final String ip = ip();
        if (ip.isEmpty()) {
            toast(getString(R.string.configure_ip_home));
            return;
        }
        profileRefreshing = true;
        if (profileSourceView != null) {
            profileSourceView.setText(
                    getString(R.string.profile_refreshing));
        }
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String info = "";
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                try {
                    ftp.connect();
                    info = tryLoadProfile(ftp);
                } catch (Exception e) {
                    info = shortError(e);
                } finally {
                    ftp.close();
                    profileRefreshing = false;
                }
                final String msg = info;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        refreshProfileHeader();
                        if (homeStatusView != null && !msg.isEmpty()) {
                            homeStatusView.setText(msg);
                        }
                    }
                });
            }
        });
    }

    /** Usuario ocupando rede/FTP agora: segundo plano espera. */
    private boolean foregroundBusy() {
        // So o que o usuario esta usando AGORA segura a fila.
        // Biblioteca/trofeus/perfil/galeria aberta NAO seguram:
        // era isso que deixava "atualizando biblioteca..." eterno
        // com a biblioteca ja pronta (fila esperando quem ja
        // tinha terminado ou a galeria fechar).
        return videoStreamActive || captureTransferActive
                || installTransferActive || speedRunning
                || (capturesScanning && !capturesBackground);
    }

    /** Espera so para a varredura da LISTA de capturas: ela
     *  serve a galeria aberta, entao nao espera a galeria
     *  fechar (seria deadlock); espera o usuario largar
     *  video/transferencia/instalacao/velocidade. */
    /** Espera com teto (45 s): sem teto, uma flag de
     *  transferencia presa deixava a galeria em "carregando"
     *  para sempre (relato no firmware 9.00). False = estourou;
     *  quem chama encerra a varredura com erro visivel. */
    private boolean waitCapturesScanIdle() {
        long deadline = System.currentTimeMillis() + 45000;
        while (connected && (videoStreamActive
                || captureTransferActive || installTransferActive
                || speedRunning)) {
            if (System.currentTimeMillis() > deadline) {
                return false;
            }
            try { Thread.sleep(700); }
            catch (InterruptedException e) { return false; }
        }
        return true;
    }

    /** Espera com teto: fila nunca fica em "atualizando"
     *  eterno. Retorna false se estourou (etapa adiada). */
    private boolean waitForegroundIdle(long maxMs) {
        long deadline = System.currentTimeMillis() + maxMs;
        while (connected && foregroundBusy()) {
            if (System.currentTimeMillis() > deadline) return false;
            try { Thread.sleep(500); }
            catch (InterruptedException e) { return false; }
        }
        return connected;
    }

    private void waitForegroundIdle() { waitForegroundIdle(45000); }

    private static void sleepQuiet(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Atualizacao em segundo plano (pedido do Pedro): ao
     *  conectar e o payload responder, biblioteca, mods/
     *  plugins/cheats e capturas (lista + miniaturas) sao
     *  atualizados numa fila sequencial de baixa prioridade,
     *  sem travar a UI e pausando se o usuario estiver usando
     *  FTP/video/instalacao. Telas abrem com cache e aplicam
     *  o resultado quando termina. */
    /** Fila unica visivel: estado do segundo plano na Home e
     *  no Mais (em fila / rodando X / finalizado / falhou). */
    private void setBackgroundStatus(final String text) {
        bgStatusText = text == null ? "" : text;
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (bgStatusView != null) {
                    bgStatusView.setText(bgStatusText);
                    bgStatusView.setVisibility(bgStatusText.isEmpty()
                            ? View.GONE : View.VISIBLE);
                }
                if (bgStatusViewMore != null) {
                    bgStatusViewMore.setText(bgStatusText);
                    bgStatusViewMore.setVisibility(
                            bgStatusText.isEmpty()
                                    ? View.GONE : View.VISIBLE);
                }
            }
        });
    }

    private void startBackgroundRefresh() {
        if (backgroundRefreshQueued || !connected
                || ip().isEmpty()) return;
        // Ja rodou e o cache esta fresco: nao repetir so
        // porque o app voltou do segundo plano / o payload
        // respondeu de novo no polling.
        if (backgroundRefreshDone
                && System.currentTimeMillis() - backgroundLastDoneMs
                        < CACHE_FRESH_MS
                && cacheFresh("library_reading_at_ms")
                && cacheFresh("captures_reading_at_ms")) return;
        backgroundRefreshQueued = true;
        setBackgroundStatus(getString(R.string.bg_queued));
        logAction("background", "fila iniciada (biblioteca/trofeus"
                + " > mods > galeria)");
        if (!safeExecute(backgroundExecutor, new Runnable() {
            @Override public void run() {
                boolean partial = false;
                try {
                    // Prioridade do Pedro: 1) biblioteca + trofeus,
                    // 2) plugins/mods/cheats, 3) galeria por
                    // ultimo (a mais pesada). Cada etapa com
                    // progresso visivel e teto de espera.
                    setBackgroundStatus(getString(
                            R.string.bg_stage, 1, 4,
                            getString(R.string.bg_what_library)));
                    if (!allGames.isEmpty() && !libraryLoading
                            && cacheFresh(
                                    "library_reading_at_ms")) {
                        // Cache ja aplicado: declara que pulou
                        // (visivel, sem comecar na etapa 2) e nao
                        // reatualiza a toa.
                        setBackgroundStatus(getString(
                                R.string.bg_stage_done, 1, 4,
                                getString(R.string.bg_what_library)));
                    } else if (waitForegroundIdle(60000)) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (connected && !libraryLoading) {
                                    loadLibrary(false);
                                }
                            }
                        });
                        long deadline = System.currentTimeMillis()
                                + 90000;
                        while (libraryLoading
                                && System.currentTimeMillis()
                                        < deadline) {
                            try { Thread.sleep(600); }
                            catch (InterruptedException e) { break; }
                        }
                        if (libraryLoading) partial = true;
                    } else {
                        partial = true;
                    }
                    // Trofeus: prioridade alta, cache leve, sem
                    // travar o FTP (gate global limita conexoes).
                    setBackgroundStatus(getString(
                            R.string.bg_stage, 2, 4,
                            getString(R.string.bg_what_trophies)));
                    if (trophiesLoadedOnce && !trophiesLoading
                            && cacheFresh(
                                    "trophy_reading_at_ms")) {
                        setBackgroundStatus(getString(
                                R.string.bg_stage_done, 2, 4,
                                getString(R.string.bg_what_trophies)));
                    } else if (waitForegroundIdle(45000)) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (connected && !trophiesLoading) {
                                    forceTrophyReread = true;
                                    loadTrophies();
                                }
                            }
                        });
                        long deadline = System.currentTimeMillis()
                                + 90000;
                        while (trophiesLoading
                                && System.currentTimeMillis()
                                        < deadline) {
                            try { Thread.sleep(600); }
                            catch (InterruptedException e) { break; }
                        }
                        if (trophiesLoading) partial = true;
                    } else {
                        partial = true;
                    }
                    setBackgroundStatus(getString(
                            R.string.bg_stage, 3, 4,
                            getString(R.string.bg_what_mods)));
                    if (cacheFresh("mods_reading_at_ms")) {
                        setBackgroundStatus(getString(
                                R.string.bg_stage_done, 3, 4,
                                getString(R.string.bg_what_mods)));
                    } else if (waitForegroundIdle(45000)) {
                        if (connected) loadModsInternal(true);
                    } else {
                        partial = true;
                    }
                    // Galeria por ultimo: lista/metadados leves,
                    // miniaturas sob demanda com cache leve.
                    setBackgroundStatus(getString(
                            R.string.bg_stage, 4, 4,
                            getString(R.string.bg_what_captures)));
                    if (cacheFresh("captures_reading_at_ms")
                            && !capturesCache.isEmpty()) {
                        setBackgroundStatus(getString(
                                R.string.bg_stage_done, 4, 4,
                                getString(
                                        R.string.bg_what_captures)));
                    } else if (waitForegroundIdle(45000)) {
                        if (connected) scanCapturesInternal(true);
                    } else {
                        partial = true;
                    }
                    backgroundRefreshDone = true;
                    backgroundLastDoneMs =
                            System.currentTimeMillis();
                    setBackgroundStatus(getString(partial
                            ? R.string.bg_done_partial
                            : R.string.bg_done));
                    logAction("background", partial
                            ? "fila finalizada parcial (etapa adiada"
                                    + " por uso do usuario/timeout)"
                            : "fila finalizada");
                } catch (Exception e) {
                    partial = true;
                    setBackgroundStatus(getString(
                            R.string.bg_failed, shortError(e)));
                    logAction("background", "fila falhou: "
                            + shortError(e));
                } finally {
                    backgroundRefreshQueued = false;
                }
            }
        }, "background")) {
            backgroundRefreshQueued = false;
        }
    }

    private volatile boolean connectInProgress = false;
    private boolean autoRediscoveryDone = false;
    private volatile long lastConnectSetupMs = 0;
    private volatile long lastPayloadOkMs = 0;

    /** Submissao blindada: executor encerrado (onDestroy/
     *  recreate) ou tarefa que explode nunca vira crash na
     *  thread que chamou; erro vai pro log. */
    private boolean safeExecute(
            java.util.concurrent.ExecutorService exec,
            final Runnable task) {
        return safeExecute(exec, task, "executor");
    }

    private boolean safeExecute(
            java.util.concurrent.ExecutorService exec,
            final Runnable task, final String area) {
        try {
            exec.execute(new Runnable() {
                @Override public void run() {
                    try { task.run(); }
                    catch (Throwable e) {
                        ErrorLog.record(MainActivity.this,
                                area, e.getClass()
                                        .getSimpleName()
                                        + (e.getMessage() == null
                                                ? "" : ": "
                                                + e.getMessage()));
                        logAction(area, "tarefa falhou: "
                                + e.getClass().getSimpleName());
                    }
                }
            });
            return true;
        } catch (Throwable e) {
            logAction(area, "tarefa nao submetida: "
                    + e.getClass().getSimpleName());
            return false;
        }
    }

    /**
     * Encerramento limpo de tudo que fala com o PS4, antes de
     * atualizar o app: vigia/polling param, segundo plano para,
     * sessoes FTP abertas recebem QUIT (sem sessao fantasma no
     * servidor do GoldHEN) e o estado conectado e limpo.
     * Payload no console nao e morto (vive na memoria dele);
     * so paramos de sondar.
     */
    private void disconnectAll(final String reason) {
        logAction("connect", "encerrando conexoes com o PS4: "
                + reason);
        installWatcherGen++;
        librarySyncHandler.removeCallbacks(librarySyncRunnable);
        libraryAutoSyncStarted = false;
        payloadHandler.removeCallbacks(payloadPollRunnable);
        payloadPolling = false;
        try { KeepAliveService.stop(this); }
        catch (Throwable ignored) {}
        connected = false;
        searching = false;
        updateConnectionUi();
        refreshPayloadStatusUi();
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                int closed = FtpClient.closeAll();
                logAction("connect", "sessoes FTP encerradas "
                        + "com QUIT: " + closed);
            }
        }, "connect");
    }

    private void connectAndLoadProfile() {
        connectAndLoadProfile(1);
    }

    private void connectAndLoadProfile(final int attempt) {
        String typed = ipField != null ? ipField.getText().toString().trim() : "";
        final String ip = typed.isEmpty() ? ip() : typed;
        if (ip.isEmpty()) {
            showManualIp();
            homeStatusView.setText(getString(R.string.enter_ip_first));
            homeStatusView.setTextColor(RED);
            return;
        }
        if (connectInProgress) return;
        connectInProgress = true;
        prefs.edit().putString("ip", ip).apply();
        searching = true;
        updateConnectionUi();
        homeStatusView.setTextColor(MUTED);
        homeStatusView.setText(attempt > 1
                ? getString(R.string.reconnecting_attempt,
                        ip, attempt, 3)
                : getString(R.string.connecting_to, ip));
        if (attempt > 1) {
            logAction("connect", "reconectando ao PS4, "
                    + "tentativa " + attempt + "/3");
        }

        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String result;
                int color = GREEN;
                boolean ok = false;
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                try {
                    ftp.connect();
                    ok = true;
                    final String banner = ftp.getBanner()
                            .replace('\n', ' ').trim();
                    henInfo = HenDetector.fromBanner(ftp.getBanner());
                    prefs.edit()
                            .putString("hen_name", henInfo.name)
                            .putString("hen_ftp_version",
                                    henInfo.ftpVersion)
                            .putString("hen_banner", henInfo.banner)
                            .apply();
                    final long connectMs = ftp.getConnectMs();
                    // Conectou: biblioteca/troféus (cache na tela,
                    // atualização incremental em segundo plano) e
                    // payload começam JÁ, em paralelo. Antes tudo
                    // esperava a varredura exaustiva de perfil
                    // terminar — era parte do gargalo percebido.
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            connected = true;
                            prefs.edit().putLong(
                                    "main_connected_ms",
                                    System.currentTimeMillis())
                                    .apply();
                            searching = false;
                            lastSyncMs = System.currentTimeMillis();
                            homeStatusView.setTextColor(TEXT);
                            homeStatusView.setText(getString(
                                    R.string.connected_in_ms, connectMs)
                                    + "\n" + banner);
                            updateConnectionUi();
                            // Reconexao/volta do segundo plano com
                            // cache fresco nao relê biblioteca nem
                            // trofeus a toa; a fila de fundo decide
                            // pelo frescor de cada etapa.
                            // Reconexao rapida (FTP ligou/
                            // desligou, app voltou): nao
                            // redispara payload+vigia+fila a
                            // cada ciclo; o polling/vigia ja
                            // vivos seguem valendo.
                            long nowSetup =
                                    System.currentTimeMillis();
                            boolean churn = nowSetup
                                    - lastConnectSetupMs < 90000;
                            lastConnectSetupMs = nowSetup;
                            if (allGames.isEmpty()
                                    || !cacheFresh(
                                            "library_reading_at_ms")) {
                                loadLibrary(false);
                            }
                            if (!trophiesLoadedOnce
                                    || !cacheFresh(
                                            "trophy_reading_at_ms")) {
                                loadTrophies();
                            }
                            logAction("connect",
                                    "conectado ao PS4 (FTP ok)"
                                            + (churn
                                                    ? "; reconexao "
                                                            + "rapida, "
                                                            + "mantendo "
                                                            + "estado"
                                                    : ""));
                            if (!churn) {
                                onConnectedPayload();
                                startConsoleInstallWatcher();
                                startLibraryAutoSync();
                                if (prefs.getBoolean(
                                        "keep_alive_background",
                                        false)) {
                                    KeepAliveService.start(
                                            MainActivity.this);
                                }
                                startBackgroundRefresh();
                            }
                        }
                    });
                    probeConsoleIdentity(ftp);
                    detectHenVersionFiles(ftp);
                    String profileInfo = tryLoadProfile(ftp);
                    result = getString(R.string.connected_in_ms, connectMs)
                            + "\n" + banner + "\n" + profileInfo;
                } catch (Exception e) {
                    color = RED;
                    ErrorLog.record(MainActivity.this, "connect",
                            shortError(e));
                    result = "● " + friendlyError(e,
                            getString(R.string.ftp_hint));
                } finally {
                    ftp.close();
                }
                final String msg = result;
                final int c = color;
                final boolean success = ok;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        connectInProgress = false;
                        if (success) {
                            autoRediscoveryDone = false;
                            homeStatusView.setText(msg);
                            homeStatusView.setTextColor(TEXT);
                            updateConnectionUi();
                            refreshProfileHeader();
                            return;
                        }
                        // Sonda fresca falhou: retry com backoff
                        // (sessao fantasma/servidor ocupado apos
                        // update costuma liberar em segundos).
                        if (attempt < 3) {
                            searching = true;
                            homeStatusView.setTextColor(MUTED);
                            homeStatusView.setText(getString(
                                    R.string.reconnecting_attempt,
                                    ip, attempt + 1, 3));
                            updateConnectionUi();
                            pageHost.postDelayed(new Runnable() {
                                @Override public void run() {
                                    connectAndLoadProfile(
                                            attempt + 1);
                                }
                            }, attempt * 1500L);
                            return;
                        }
                        connected = false;
                        searching = false;
                        logAction("connect", "conexao falhou "
                                + "apos 3 tentativas");
                        homeStatusView.setText(msg);
                        homeStatusView.setTextColor(RED);
                        updateConnectionUi();
                        refreshProfileHeader();
                        // IP salvo nao respondeu: re-descoberta
                        // automatica uma vez (IP pode ter mudado).
                        if (!autoRediscoveryDone) {
                            autoRediscoveryDone = true;
                            logAction("connect", "re-descoberta "
                                    + "automatica apos falha "
                                    + "no IP salvo");
                            discoverPs4();
                        }
                    }
                });
            }
        }, "connect");
    }

    /**
     * Perfil genérico de quem estiver no console, esgotando as
     * fontes via FTP: varredura recursiva (limitada) das pastas de
     * perfil dos dois usuários + cache compartilhado + tabelas de
     * usuário do app.db, tudo somente leitura e com diagnóstico
     * detalhado do que foi tentado. Nenhum nome é presumido: o que
     * o console não entregar não é inventado — a tela diz isso e o
     * fallback manual assume (o payload futuro resolve).
     */
    private String tryLoadProfile(FtpClient ftp) {
        List<String> users;
        try {
            users = ftp.listNames("/user/home");
        } catch (Exception e) {
            return getString(R.string.profile_short_fallback);
        }
        List<String> ids = new ArrayList<>();
        for (String u : users) {
            if (u.matches("[0-9a-fA-F]{8}")) ids.add(u);
        }
        if (ids.isEmpty()) return getString(R.string.profile_short_fallback);
        prefs.edit().putString("ps4_user_ids", join(ids, ",")).apply();

        StringBuilder diag = new StringBuilder();
        diag.append("usuários: ").append(join(ids, ", ")).append('\n');
        String bestDisplay = "";
        String bestOnline = "";
        String bestLocal = "";
        Bitmap bestPhoto = null;
        boolean bestPhotoFromUrl = false;
        int bestScore = -1;
        String knownOnline = prefs.getString("ps4_online_id", "");
        String knownLocal = prefs.getString("ps4_local_name", "");
        for (String id : ids) {
            Object[] found = scanUserProfile(ftp, id, diag);
            String display = (String) found[0];
            String online = (String) found[1];
            Bitmap photo = (Bitmap) found[2];
            String local = (String) found[3];
            boolean photoFromUrl = found.length > 4
                    && Boolean.TRUE.equals(found[4]);
            // Usuário com nome de exibição + foto do MESMO cache
            // vence; username.dat sozinho é só nome local.
            int score = (display.isEmpty() ? 0 : 8)
                    + (photo != null ? 4 : 0)
                    + (online.isEmpty() ? 0 : 2)
                    + (local.isEmpty() ? 0 : 1);
            if (!knownOnline.isEmpty()
                    && (knownOnline.equals(online)
                            || knownOnline.equals(local))) score += 16;
            if (!knownLocal.isEmpty()
                    && (knownLocal.equals(local)
                            || knownLocal.equals(online))) score += 16;
            diag.append(id).append(": exibição=")
                    .append(display.isEmpty() ? "-" : display)
                    .append(" online=")
                    .append(online.isEmpty() ? "-" : online)
                    .append(" local=")
                    .append(local.isEmpty() ? "-" : local)
                    .append(" foto=").append(photo != null
                            ? (photoFromUrl ? "sim (URL)" : "sim (local)")
                            : "não")
                    .append('\n');
            if (score > bestScore) {
                bestScore = score;
                bestDisplay = display;
                bestOnline = online;
                bestLocal = local;
                bestPhoto = photo;
                bestPhotoFromUrl = photoFromUrl;
            }
        }
        // Só arquivos diretos da raiz compartilhada: descer nela
        // misturaria nome de um usuário com foto de outro. Os
        // subdiretórios 0x<id> já foram lidos por usuário acima.
        Object[] shared = scanProfileRoot(ftp,
                "/system_data/priv/cache/profile", diag, false);
        if (bestDisplay.isEmpty()) bestDisplay = (String) shared[0];
        if (bestOnline.isEmpty()) bestOnline = (String) shared[1];
        if (bestLocal.isEmpty()) bestLocal = (String) shared[3];
        if (bestDisplay.isEmpty() && shared[2] != null
                && (bestPhoto == null
                        || (!bestPhotoFromUrl && shared.length > 4
                                && Boolean.TRUE.equals(shared[4])))) {
            bestPhoto = (Bitmap) shared[2];
            bestPhotoFromUrl = shared.length > 4
                    && Boolean.TRUE.equals(shared[4]);
        }
        // Tabelas de usuário do app.db, se existirem.
        String[] fromDb = scanAppDbForProfile(ftp, diag);
        if (bestDisplay.isEmpty()) bestDisplay = fromDb[0];
        if (bestOnline.isEmpty()) bestOnline = fromDb[1];
        if (bestDisplay.equals(bestOnline)
                || bestDisplay.equals(bestLocal)) bestDisplay = "";

        if (bestPhoto == null) {
            // Sem foto nesta leitura: apaga cache antigo para ele
            // nao fingir avatar nem bloquear a proxima leitura.
            ps4AvatarBitmap = null;
            try {
                new File(getFilesDir(), "ps4_avatar.png").delete();
            } catch (Exception ignored) {}
            diag.append("avatar: nenhum nesta leitura; "
                    + "cache antigo apagado\n");
        }
        if (bestPhoto != null && avatarLooksEmpty(bestPhoto)) {
            diag.append("avatar escolhido era vazio/padrao (")
                    .append(avatarStatsText(bestPhoto))
                    .append("): nao salvo como foto; Home mostra "
                            + "inicial\n");
            bestPhoto = null;
            ps4AvatarBitmap = null;
            try {
                new File(getFilesDir(), "ps4_avatar.png").delete();
            } catch (Exception ignored) {}
        }
        if (bestPhoto != null) {
            ps4AvatarBitmap = bestPhoto;
            boolean saved = saveLocalBitmap("ps4_avatar.png", bestPhoto);
            diag.append("avatar escolhido: ")
                    .append(bestPhotoFromUrl ? "URL do online.json"
                            : "arquivo local do cache")
                    .append(' ').append(bestPhoto.getWidth()).append('x')
                    .append(bestPhoto.getHeight())
                    .append(saved ? " · cache local salvo"
                            : " · cache local FALHOU (foto fica em memória)")
                    .append(" · ").append(avatarStatsText(bestPhoto))
                    .append('\n');
        }
        SharedPreferences.Editor ed = prefs.edit();
        if (!bestDisplay.isEmpty()) {
            ed.putString("ps4_display_name", bestDisplay);
            ed.putString("ps4_profile_name", bestDisplay);
        } else if (prefs.getString("ps4_display_name", "").isEmpty()
                && (!bestOnline.isEmpty() || !bestLocal.isEmpty())) {
            ed.putString("ps4_profile_name",
                    !bestOnline.isEmpty() ? bestOnline : bestLocal);
        }
        if (!bestOnline.isEmpty()) {
            ed.putString("ps4_online_id", bestOnline);
        }
        if (!bestLocal.isEmpty()) {
            ed.putString("ps4_local_name", bestLocal);
        }
        if (bestPhoto != null) {
            ed.putString("ps4_avatar_source",
                    bestPhotoFromUrl ? "url" : "local");
            ed.putString("ps4_avatar_dims",
                    bestPhoto.getWidth() + "x" + bestPhoto.getHeight());
            ed.putLong("ps4_avatar_at", System.currentTimeMillis());
        } else {
            ed.remove("ps4_avatar_source");
            ed.remove("ps4_avatar_dims");
            ed.remove("ps4_avatar_at");
        }
        ed.putString("profile_diag", diag.toString().trim());
        ed.apply();
        // Aplica JA na tela (quem chamou pode estar em outra
        // aba/fluxo): sem precisar sair e voltar para ver a foto.
        runOnUiThread(new Runnable() {
            @Override public void run() { refreshProfileHeader(); }
        });
        if (!bestDisplay.isEmpty()) {
            return getString(R.string.profile_found, bestDisplay)
                    + (bestOnline.isEmpty() ? ""
                            : " · " + getString(R.string.profile_online_id,
                                    bestOnline));
        }
        if (!bestOnline.isEmpty()) {
            return getString(R.string.profile_online_id, bestOnline);
        }
        if (!bestLocal.isEmpty()) {
            return getString(R.string.profile_local_name, bestLocal);
        }
        return getString(R.string.profile_not_exposed);
    }

    /** Varre as raízes de perfil de um usuário.
     *  {exibição, online, foto, nome local, fotoVeioDaUrl} */
    private Object[] scanUserProfile(FtpClient ftp, String id,
                                     StringBuilder diag) {
        String display = "";
        String online = "";
        String local = "";
        Bitmap photo = null;
        boolean photoFromUrl = false;
        String upper = id.toUpperCase(Locale.US);
        String lower = id.toLowerCase(Locale.US);
        // O cache real usa 0x<ID> (ex.: 0x167769D0), não só <id>:
        // é lá que ficam online.json e avatar.png do usuário.
        String[] roots = {
                "/system_data/priv/cache/profile/0x" + upper,
                "/system_data/priv/cache/profile/0x" + lower,
                "/system_data/priv/cache/profile/" + id,
                "/user/home/" + id,
                "/system_data/priv/home/" + id
        };
        for (String root : roots) {
            Object[] found = scanProfileRoot(ftp, root, diag, true);
            if (display.isEmpty()) display = (String) found[0];
            if (online.isEmpty()) online = (String) found[1];
            boolean foundFromUrl = found.length > 4
                    && Boolean.TRUE.equals(found[4]);
            // Conteudo vence origem: URL com avatar padrao
            // (riqueza ~21) NAO pode esconder arquivo local com
            // foto de verdade, nem o contrario.
            if (found[2] != null && (photo == null
                    || avatarRichness((Bitmap) found[2])
                            > avatarRichness(photo) + 15
                    || (avatarLooksEmpty(photo)
                            && !avatarLooksEmpty(
                                    (Bitmap) found[2])))) {
                photo = (Bitmap) found[2];
                photoFromUrl = foundFromUrl;
            }
            if (local.isEmpty()) local = (String) found[3];
        }
        // Caminhos conhecidos de avatar, mesmo se a listagem falhar.
        if (photo == null) {
            String[] known = {
                    "/system_data/priv/cache/profile/0x" + upper
                            + "/avatar.png",
                    "/system_data/priv/cache/profile/0x" + lower
                            + "/avatar.png",
                    "/system_data/priv/cache/profile/" + id + "/avatar.png",
                    "/system_data/priv/cache/profile/" + id + "/avatar440.png",
                    "/user/home/" + id + "/avatar.png",
                    "/user/home/" + id + "/avatar/avatar.png",
                    // Tamanhos alternativos do cache PSN: a foto
                    // pode estar salva num tamanho e o 440 ser o
                    // padrao vazio (hipotese PSN sem conexao).
                    "/system_data/priv/cache/profile/0x" + upper
                            + "/avatar260.png",
                    "/system_data/priv/cache/profile/0x" + upper
                            + "/avatar128.png",
                    "/system_data/priv/cache/profile/0x" + upper
                            + "/avatar64.png",
                    "/system_data/priv/cache/profile/0x" + upper
                            + "/260.png",
                    "/system_data/priv/cache/profile/0x" + upper
                            + "/128.png",
                    "/user/home/" + id + "/np/avatar.png",
                    "/system_data/priv/home/" + id + "/np/avatar.png"
            };
            for (String path : known) {
                Bitmap bmp = tryDownloadBitmap(ftp, path);
                diag.append(path).append(" -> ")
                        .append(bmp != null ? "foto ok" : "sem foto")
                        .append('\n');
                if (bmp != null && !avatarLooksEmpty(bmp)) {
                    photo = bmp;
                    break;
                }
                if (bmp != null && photo == null) photo = bmp;
            }
        }
        return new Object[]{display, online, photo, local,
                photoFromUrl};
    }

    /**
     * Varredura recursiva limitada de uma raiz de perfil: lista
     * pastas (pulando saves/troféus/webkit), coleta arquivos
     * candidatos (json/dat/txt pequenos e imagens de avatar) e
     * tenta ler cada um, registrando caminho, tamanho e resultado
     * no diagnóstico.
     */
    /** Riqueza da foto: diversidade de cores e pouco
     *  branco/transparente. O avatar padrao (rostinho branco)
     *  pontua baixo; foto de verdade pontua alto. */
    private int avatarRichness(Bitmap bmp) {
        if (bmp == null) return -1;
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            java.util.HashSet<Integer> colors =
                    new java.util.HashSet<>();
            int samples = 0;
            int pale = 0;
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 32; x++) {
                    int px = bmp.getPixel(
                            Math.min(w - 1, x * w / 32),
                            Math.min(h - 1, y * h / 32));
                    samples++;
                    int a = Color.alpha(px);
                    int r = Color.red(px);
                    int g = Color.green(px);
                    int b = Color.blue(px);
                    if (a < 40 || (r > 235 && g > 235 && b > 235)) {
                        pale++;
                    }
                    colors.add(((r >> 4) << 8) | ((g >> 4) << 4)
                            | (b >> 4));
                }
            }
            int palePct = samples == 0 ? 100
                    : pale * 100 / samples;
            return colors.size() + (100 - palePct);
        } catch (Exception e) {
            return 0;
        }
    }

    /** Conteudo real do bitmap: medias A/R/G/B, % claro,
     *  % transparente, % com conteudo (opaco e nao-branco) e
     *  cores distintas. Dimensao sozinha nao prova foto: o
     *  avatar padrao 440x440 tem riqueza ~21 (quase tudo
     *  branco/transparente) e parecia "nao aparecer". */
    private int[] avatarStats(Bitmap bmp) {
        int[] out = new int[8];
        if (bmp == null) return out;
        try {
            int w = bmp.getWidth(), h = bmp.getHeight();
            long sa = 0, sr = 0, sg = 0, sb = 0;
            int pale = 0, transp = 0, content = 0, samples = 0;
            java.util.HashSet<Integer> colors =
                    new java.util.HashSet<>();
            for (int y = 0; y < 48; y++) {
                for (int x = 0; x < 48; x++) {
                    int px = bmp.getPixel(
                            Math.min(w - 1, x * w / 48),
                            Math.min(h - 1, y * h / 48));
                    int a = Color.alpha(px), r = Color.red(px);
                    int g = Color.green(px), b = Color.blue(px);
                    sa += a; sr += r; sg += g; sb += b; samples++;
                    boolean isPale = r > 235 && g > 235 && b > 235;
                    if (a < 40) transp++;
                    else if (isPale) pale++;
                    else content++;
                    colors.add(((r >> 4) << 8) | ((g >> 4) << 4)
                            | (b >> 4));
                }
            }
            out[0] = (int) (sa / samples);
            out[1] = (int) (sr / samples);
            out[2] = (int) (sg / samples);
            out[3] = (int) (sb / samples);
            out[4] = pale * 100 / samples;
            out[5] = transp * 100 / samples;
            out[6] = content * 100 / samples;
            out[7] = colors.size();
        } catch (Exception ignored) {}
        return out;
    }

    private String avatarStatsText(Bitmap bmp) {
        int[] st = avatarStats(bmp);
        return "media ARGB=" + st[0] + "/" + st[1] + "/" + st[2]
                + "/" + st[3] + " claro=" + st[4]
                + "% transp=" + st[5] + "% conteudo=" + st[6]
                + "% cores=" + st[7] + " riqueza="
                + avatarRichness(bmp);
    }

    /** Bitmap vazio/padrao do console: conteudo <=18% com
     *  quase tudo claro/transparente. Caso real do Pedro:
     *  conteudo=11%, claro=44%, transp=44%, riqueza=21 — o
     *  limiar antigo (<2%) nao pegava e o placeholder branco
     *  era exibido como se fosse foto. Foto manual escolhida
     *  pelo usuario nunca passa por aqui. */
    private boolean avatarLooksEmpty(Bitmap bmp) {
        if (bmp == null) return true;
        int[] st = avatarStats(bmp);
        return st[6] <= 18
                && (avatarRichness(bmp) <= 35 || st[4] + st[5] >= 70);
    }

    private Object[] scanProfileRoot(FtpClient ftp, String root,
                                     StringBuilder diag,
                                     boolean recursive) {
        String display = "";
        String online = "";
        String local = "";
        Bitmap photo = null;
        boolean photoFromUrl = false;
        int photoArea = 0;
        List<String[]> candidates = new ArrayList<>(); // {caminho, tamanho}
        int[] stats = new int[2]; // pastas listadas, entradas vistas
        collectProfileCandidates(ftp, root, 0, candidates, stats, diag,
                recursive);
        diag.append(root).append(": ").append(stats[0])
                .append(" pasta(s), ").append(stats[1])
                .append(" entrada(s), ").append(candidates.size())
                .append(" candidato(s)\n");
        // online.json/cache primeiro; username.dat por último,
        // para o nome local nunca ocupar o lugar da exibição.
        java.util.Collections.sort(candidates,
                new java.util.Comparator<String[]>() {
                    @Override public int compare(String[] a, String[] b) {
                        return profileCandidateRank(a[0])
                                - profileCandidateRank(b[0]);
                    }
                });
        for (String[] cand : candidates) {
            String path = cand[0];
            long size = parseLong(cand[1]);
            String lower = path.toLowerCase(Locale.US);
            boolean image = lower.endsWith(".png") || lower.endsWith(".jpg")
                    || lower.endsWith(".jpeg");
            try {
                if (image) {
                    Bitmap bmp = tryDownloadBitmap(ftp, path);
                    diag.append("  ").append(path).append(" (")
                            .append(size).append(" B) -> ")
                            .append(bmp != null
                                    ? "imagem " + bmp.getWidth() + "x"
                                            + bmp.getHeight()
                                    : "não decodificou")
                            .append('\n');
                    // Nem URL nem local vencem no grito: o
                    // rostinho padrao pode vir de qualquer um dos
                    // dois. Vence a foto "rica" (diversidade de
                    // cores, pouco branco/transparente); empate
                    // fica com a que ja estava.
                    if (bmp != null) {
                        int score = avatarRichness(bmp);
                        diag.append("    riqueza=").append(score)
                                .append("\n");
                        if (photo == null
                                || score > avatarRichness(photo) + 15) {
                            photo = bmp;
                            photoFromUrl = false;
                            photoArea = bmp.getWidth()
                                    * bmp.getHeight();
                        }
                    }
                } else {
                    byte[] data = ftp.download(path, 256 * 1024);
                    String[] parsed = parseProfileFile(path, data, diag);
                    diag.append("  ").append(path).append(" (")
                            .append(data.length).append(" B) -> ")
                            .append(parsed[2]).append('\n');
                    if (display.isEmpty() && !parsed[0].isEmpty()) {
                        display = parsed[0];
                    }
                    if (online.isEmpty() && !parsed[1].isEmpty()) {
                        online = parsed[1];
                    }
                    if (local.isEmpty() && !parsed[4].isEmpty()) {
                        local = parsed[4];
                    }
                    if (!photoFromUrl && !parsed[3].isEmpty()) {
                        Bitmap urlPhoto = downloadBitmapUrl(parsed[3]);
                        diag.append("  avatar URL -> ")
                                .append(urlPhoto != null
                                        ? "foto ok " + urlPhoto.getWidth()
                                                + "x" + urlPhoto.getHeight()
                                                + " (prioridade)"
                                        : "falhou")
                                .append('\n');
                        if (urlPhoto != null) {
                            int score = avatarRichness(urlPhoto);
                            diag.append("  avatar URL riqueza=")
                                    .append(score).append("\n");
                            if (photo == null || score
                                    > avatarRichness(photo) + 15) {
                                photo = urlPhoto;
                                photoFromUrl = true;
                                photoArea = urlPhoto.getWidth()
                                        * urlPhoto.getHeight();
                            } else {
                                diag.append("  (URL ignorada: "
                                        + "arquivo local mais rico"
                                        + " — URL provavelmente e o"
                                        + " avatar padrao)\n");
                            }
                        }
                    }
                }
            } catch (Exception e) {
                diag.append("  ").append(path).append(" -> ")
                        .append(shortError(e)).append('\n');
            }
        }
        return new Object[]{display, online, photo, local,
                photoFromUrl};
    }

    private int profileCandidateRank(String path) {
        String lower = path.toLowerCase(Locale.US);
        if (lower.endsWith("/online.json")) return 0;
        if (lower.contains("cache/profile") && lower.endsWith(".json")) return 1;
        if (lower.endsWith("avatar.png") || lower.endsWith("avatar440.png")) return 2;
        if (lower.endsWith("username.dat")) return 9;
        return 5;
    }

    private void collectProfileCandidates(FtpClient ftp, String dir,
                                          int depth,
                                          List<String[]> out,
                                          int[] stats,
                                          StringBuilder diag,
                                          boolean recursive) {
        if (depth > 3 || stats[0] >= 80 || out.size() >= 120) return;
        List<FtpClient.Entry> entries;
        try {
            entries = ftp.listEntries(dir);
        } catch (Exception e) {
            diag.append(dir).append(" -> ").append(shortError(e))
                    .append('\n');
            return;
        }
        stats[0]++;
        stats[1] += entries.size();
        for (FtpClient.Entry e : entries) {
            String path = dir + "/" + e.name;
            String lower = e.name.toLowerCase(Locale.US);
            if (e.directory) {
                if (!recursive) continue;
                // Pastas pesadas/sem relação com perfil: fora.
                if (lower.startsWith("savedata") || lower.equals("trophy")
                        || lower.equals("webkit") || lower.equals("ime")
                        || lower.startsWith("licen")
                        || lower.contains("friend")
                        || lower.equals("av_contents")
                        || lower.equals("capture")) {
                    continue;
                }
                // Na raiz do usuário, só desce em pastas plausíveis;
                // em cache/perfil, desce em tudo (limitado acima).
                boolean rootUser = dir.matches("/user/home/[0-9a-fA-F]{8}")
                        || dir.matches(
                                "/system_data/priv/home/[0-9a-fA-F]{8}");
                if (rootUser && !(lower.contains("profile")
                        || lower.contains("avatar") || lower.equals("np")
                        || lower.contains("account")
                        || lower.contains("user")
                        || lower.equals("topmenu")
                        || lower.contains("cache"))) {
                    continue;
                }
                collectProfileCandidates(ftp, path, depth + 1, out,
                        stats, diag, recursive);
            } else {
                boolean image = (lower.endsWith(".png")
                        || lower.endsWith(".jpg")
                        || lower.endsWith(".jpeg"))
                        && (lower.contains("avatar")
                                || lower.contains("picture")
                                || lower.contains("profile")
                                || dir.toLowerCase(Locale.US)
                                        .contains("avatar")
                                || dir.toLowerCase(Locale.US)
                                        .contains("profile")
                                || dir.toLowerCase(Locale.US)
                                        .contains("cache"));
                boolean text = (lower.endsWith(".json")
                        || lower.endsWith(".txt")
                        || lower.endsWith(".xml")
                        || (lower.endsWith(".dat")
                                && (lower.contains("user")
                                        || lower.contains("profile")
                                        || lower.contains("account")
                                        || lower.contains("name")
                                        || lower.contains("np"))))
                        && (e.size <= 0 || e.size <= 256 * 1024);
                if (image || text) {
                    out.add(new String[]{path, String.valueOf(e.size)});
                }
            }
        }
    }

    /**
     * Lê um arquivo candidato de perfil.
     * Retorna {exibição, online, descrição, avatarUrl, nome local}.
     */
    private String[] parseProfileFile(String path, byte[] data,
                                      StringBuilder diag) {
        String display = "";
        String online = "";
        String local = "";
        String avatarUrl = "";
        String lower = path.toLowerCase(Locale.US);
        String text = new String(data, StandardCharsets.UTF_8);
        String[] displayKeys = {"realName", "real_name", "displayName",
                "display_name", "name"};
        String[] onlineKeys = {"onlineId", "online_id", "onlineID",
                "username", "userName", "user_name", "psnId"};
        String first = jsonValue(text, "firstName");
        String last = jsonValue(text, "lastName");
        if (!first.isEmpty()) display = (first + " " + last).trim();
        if (display.isEmpty()) {
            for (String key : displayKeys) {
                String v = jsonValue(text, key);
                if (!v.isEmpty() && looksLikeDisplayName(v)
                        && v.contains(" ")) {
                    display = v;
                    break;
                }
            }
        }
        for (String key : onlineKeys) {
            String v = jsonValue(text, key);
            if (!v.isEmpty() && looksLikeOnlineId(v)) {
                online = v;
                break;
            }
        }
        for (String key : new String[]{"avatarUrl", "avatar_url",
                "avatar440Url", "avatar260Url", "avatar128Url",
                "profilePictureUrl", "pictureUrl", "imageUrl",
                "avatar"}) {
            // JSON escapa barra: "https:\/\/..." precisa virar
            // URL de verdade, senao o download falha em silencio
            // e sobra o avatar.png local (rostinho padrao).
            String v = jsonValue(text, key)
                    .replace("\\/", "/")
                    .replace("\\u0026", "&")
                    .replace("\\u002F", "/");
            if (v.startsWith("http")) { avatarUrl = v; break; }
        }
        if (display.isEmpty() && online.isEmpty()) {
            // Binário/texto cru: extrai strings plausíveis.
            List<String> strings = extractPrintableStrings(data);
            boolean isUsernameDat = lower.endsWith("username.dat");
            for (String value : strings) {
                if (display.isEmpty() && value.contains(" ")
                        && looksLikeDisplayName(value)) {
                    display = value;
                } else if (isUsernameDat && local.isEmpty()
                        && looksLikeDisplayName(value)) {
                    // username.dat guarda o nome LOCAL, não o nome
                    // de exibição do online.json: nunca misturar.
                    local = value;
                } else if (online.isEmpty()
                        && (lower.contains("np")
                                || lower.contains("online")
                                || lower.contains("account"))
                        && looksLikeOnlineId(value)) {
                    online = value;
                }
            }
        }
        String result = (!display.isEmpty() || !online.isEmpty()
                || !local.isEmpty() || !avatarUrl.isEmpty())
                ? "exibição=" + (display.isEmpty() ? "-" : display)
                        + " online=" + (online.isEmpty() ? "-" : online)
                        + " local=" + (local.isEmpty() ? "-" : local)
                        + (avatarUrl.isEmpty() ? "" : " avatarUrl=sim")
                : "nada aproveitável";
        return new String[]{display, online, result, avatarUrl, local};
    }

    /** Strings imprimíveis (UTF-8 e UTF-16LE) de um arquivo cru. */
    private List<String> extractPrintableStrings(byte[] data) {
        List<String> out = new ArrayList<>();
        // UTF-16LE: pares (char, 0)
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i + 1 < data.length; i += 2) {
            int c = data[i] & 0xff;
            int hi = data[i + 1] & 0xff;
            if (hi == 0 && c >= 32 && c < 127) {
                cur.append((char) c);
            } else {
                if (cur.length() >= 3) out.add(cur.toString().trim());
                cur.setLength(0);
            }
        }
        if (cur.length() >= 3) out.add(cur.toString().trim());
        // UTF-8/ASCII
        cur.setLength(0);
        for (byte b : data) {
            int c = b & 0xff;
            if (c >= 32 && c < 127) {
                cur.append((char) c);
            } else {
                if (cur.length() >= 3) out.add(cur.toString().trim());
                cur.setLength(0);
            }
        }
        if (cur.length() >= 3) out.add(cur.toString().trim());
        List<String> plausible = new ArrayList<>();
        for (String value : out) {
            if (value.length() >= 3 && value.length() <= 40
                    && value.matches("[\\p{L}0-9 _\\-\\.]+")
                    && !value.matches("[0-9a-fA-F]{8}")
                    && !plausible.contains(value)) {
                plausible.add(value);
            }
        }
        return plausible;
    }

    /** Tabelas de usuário/perfil do app.db (somente leitura). */
    private String[] scanAppDbForProfile(FtpClient ftp,
                                         StringBuilder diag) {
        String display = "";
        String online = "";
        File tmp = new File(getCacheDir(), "app-profile.db.tmp");
        android.database.sqlite.SQLiteDatabase db = null;
        try {
            long bytes = ftp.downloadToFile(
                    "/system_data/priv/mms/app.db", tmp, null);
            if (bytes <= 0 || !TrophyReader.looksLikeSqlite(tmp)) {
                diag.append("app.db perfil: não parece SQLite\n");
                return new String[]{display, online};
            }
            db = android.database.sqlite.SQLiteDatabase.openDatabase(
                    tmp.getAbsolutePath(), null,
                    android.database.sqlite.SQLiteDatabase.OPEN_READONLY);
            android.database.Cursor tables = db.rawQuery(
                    "SELECT name FROM sqlite_master WHERE type='table'",
                    null);
            List<String> names = new ArrayList<>();
            while (tables.moveToNext()) names.add(tables.getString(0));
            tables.close();
            diag.append("app.db tabelas: ").append(join(names, ", "))
                    .append('\n');
            for (String table : names) {
                String lower = table.toLowerCase(Locale.US);
                if (!(lower.contains("user") || lower.contains("profile")
                        || lower.contains("account")
                        || lower.contains("np"))) {
                    continue;
                }
                try {
                    android.database.Cursor c = db.rawQuery(
                            "SELECT * FROM \"" + table + "\" LIMIT 50",
                            null);
                    String[] cols = c.getColumnNames();
                    diag.append("app.db ").append(table).append(" colunas: ")
                            .append(join(java.util.Arrays.asList(cols),
                                    ", "))
                            .append('\n');
                    while (c.moveToNext()) {
                        for (int i = 0; i < cols.length; i++) {
                            if (c.isNull(i)) continue;
                            String col = cols[i].toLowerCase(Locale.US);
                            String val = c.getString(i);
                            if (val == null) continue;
                            val = val.trim();
                            if (display.isEmpty()
                                    && (col.contains("display")
                                            || col.contains("real")
                                            || col.equals("name"))
                                    && looksLikeDisplayName(val)
                                    && val.contains(" ")) {
                                display = val;
                            }
                            if (online.isEmpty()
                                    && (col.contains("online")
                                            || col.contains("username")
                                            || col.contains("user_name")
                                            || col.contains("psn"))
                                    && looksLikeOnlineId(val)) {
                                online = val;
                            }
                        }
                    }
                    c.close();
                } catch (Exception e) {
                    diag.append("app.db ").append(table).append(": ")
                            .append(shortError(e)).append('\n');
                }
            }
        } catch (Exception e) {
            diag.append("app.db perfil: ").append(shortError(e))
                    .append('\n');
        } finally {
            if (db != null) db.close();
            tmp.delete();
        }
        return new String[]{display, online};
    }

    private Bitmap downloadBitmapUrl(String url) {
        java.net.HttpURLConnection conn = null;
        try {
            conn = (java.net.HttpURLConnection)
                    new java.net.URL(url).openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(6000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Accept", "image/*");
            conn.setRequestProperty("User-Agent",
                    "HEN-Companion (Android)");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            java.io.InputStream in = conn.getInputStream();
            byte[] data = readAll(in);
            in.close();
            if (data.length == 0 || data.length > 8 * 1024 * 1024) {
                return null;
            }
            return BitmapFactory.decodeByteArray(data, 0, data.length);
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String jsonValue(String json, String key) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + key + "\"\\s*:\\s*\"([^\"]{1,200})\"")
                .matcher(json);
        return m.find() ? m.group(1).trim() : "";
    }

    private boolean looksLikeDisplayName(String v) {
        return v.length() >= 2 && v.length() <= 40
                && v.matches("[\\p{L}][\\p{L}0-9 '\\-\\.]*")
                && !v.matches("[0-9a-fA-F]{8}");
    }

    private boolean looksLikeOnlineId(String v) {
        return v.length() >= 3 && v.length() <= 32
                && v.matches("[\\p{L}0-9_\\-\\.]+")
                && !v.contains(" ");
    }

    private Bitmap tryDownloadBitmap(FtpClient ftp, String path) {
        try {
            byte[] data = ftp.download(path, 4 * 1024 * 1024);
            return BitmapFactory.decodeByteArray(data, 0, data.length);
        } catch (Exception e) {
            return null;
        }
    }

    // ----------------------------------------------------------- Biblioteca

    private View buildLibraryPage() {
        LinearLayout content = column();
        content.addView(text(getString(R.string.library), 24, TEXT, true));
        TextView sub = text(getString(R.string.library_sub), 13, MUTED, false);
        sub.setPadding(0, dp(2), 0, dp(6));
        content.addView(sub);

        searchField = inputField(getString(R.string.search_game), InputType.TYPE_CLASS_TEXT);
        searchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                applySearchFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        content.addView(searchField);

        LinearLayout catRow = new LinearLayout(this);
        catRow.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable segBg = new GradientDrawable();
        segBg.setColor(GLASS);
        segBg.setCornerRadius(dp(999));
        segBg.setStroke(dp(1), GLASS_BORDER);
        catRow.setBackground(segBg);
        catRow.setPadding(dp(4), dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams catLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        catLp.topMargin = dp(10);
        catRow.setLayoutParams(catLp);
        String[] catLabels = {getString(R.string.cat_games),
                getString(R.string.cat_apps), getString(R.string.cat_all)};
        for (int i = 0; i < catLabels.length; i++) {
            final int mode = i;
            Button b = ghostButton(catLabels[i]);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    categoryFilter = mode;
                    updateLibraryControls();
                    applySearchFilter();
                }
            });
            categoryButtons.add(b);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) cp.leftMargin = dp(4);
            catRow.addView(b, cp);
        }
        content.addView(catRow);

        LinearLayout libControls = new LinearLayout(this);
        libControls.setOrientation(LinearLayout.HORIZONTAL);
        libControls.setPadding(0, dp(2), 0, 0);
        favoritesFilterBtn = ghostButton(getString(R.string.filter_all));
        favoritesFilterBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                favoritesOnly = !favoritesOnly;
                updateLibraryControls();
                applySearchFilter();
            }
        });
        sortBtn = ghostButton(sortLabel());
        sortBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sortMode = (sortMode + 1) % 3;
                prefs.edit().putInt("sort_mode", sortMode).apply();
                updateLibraryControls();
                sortGames();
                applySearchFilter();
            }
        });
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half.rightMargin = dp(6);
        libControls.addView(favoritesFilterBtn, half);
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half2.leftMargin = dp(6);
        libControls.addView(sortBtn, half2);
        content.addView(libControls);

        Button shareBtn = ghostButton(getString(R.string.share_library));
        shareBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { shareLibraryImage(); }
        });
        content.addView(shareBtn);

        libraryProgress = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        libraryProgress.setVisibility(View.GONE);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.topMargin = dp(10);
        content.addView(libraryProgress, pp);

        libraryStatus = text("", 13, MUTED, false);
        libraryStatus.setPadding(0, dp(10), 0, dp(4));
        content.addView(libraryStatus);

        Button reload = ghostButton(getString(R.string.reload_library));
        reload.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadLibrary(true); }
        });
        content.addView(reload);
        libraryDiagView = text("", 11, MUTED, false);
        libraryDiagView.setTextIsSelectable(true);
        libraryDiagView.setPadding(dp(4), dp(10), dp(4), dp(4));
        // Diagnóstico recolhido por padrão: só atrás do toque.
        libraryDiagView.setVisibility(View.GONE);

        skeletonView = new LinearLayout(this);
        skeletonView.setOrientation(LinearLayout.HORIZONTAL);
        skeletonView.setVisibility(View.GONE);
        skeletonView.setPadding(0, dp(14), 0, 0);
        for (int i = 0; i < 3; i++) {
            View box = new View(this);
            GradientDrawable ph = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{PLACEHOLDER, BG_BOTTOM});
            ph.setCornerRadius(dp(12));
            box.setBackground(ph);
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, dp(104), 1f);
            if (i > 0) bp.leftMargin = dp(10);
            skeletonView.addView(box, bp);
        }
        content.addView(skeletonView);

        libraryEmptyView = text(getString(R.string.library_empty_state), 14, MUTED, false);
        libraryEmptyView.setGravity(Gravity.CENTER);
        libraryEmptyView.setPadding(dp(16), dp(28), dp(16), dp(28));
        libraryEmptyView.setVisibility(View.GONE);
        content.addView(libraryEmptyView);

        gridView = new GridView(this);
        gridView.setNumColumns(3);
        gridView.setHorizontalSpacing(dp(12));
        gridView.setVerticalSpacing(dp(18));
        gridView.setPadding(0, dp(14), 0, 0);
        gameAdapter = new GameAdapter();
        gridView.setAdapter(gameAdapter);
        gridView.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override public void onItemClick(android.widget.AdapterView<?> parent,
                                            View view, int pos, long id) {
                showGameDetail(visibleGames.get(pos));
            }
        });
        // GridView dentro de ScrollView: altura calculada pelo conteúdo
        gridView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(600)));
        content.addView(gridView);

        return scrollPage(content);
    }

    private class GameAdapter extends BaseAdapter {
        @Override public int getCount() { return visibleGames.size(); }
        @Override public Object getItem(int pos) { return visibleGames.get(pos); }
        @Override public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            LinearLayout cell;
            ImageView cover;
            TextView name;
            TextView sizeView;
            TextView star;
            TextView versionTag;
            View platinumBadge;
            TextView playBtn;
            if (convert instanceof LinearLayout) {
                cell = (LinearLayout) convert;
                FrameLayout frame = (FrameLayout) cell.getChildAt(0);
                cover = (ImageView) frame.getChildAt(0);
                star = (TextView) frame.getChildAt(1);
                versionTag = (TextView) frame.getChildAt(2);
                platinumBadge = frame.getChildAt(3);
                playBtn = (TextView) frame.getChildAt(4);
                name = (TextView) cell.getChildAt(1);
                sizeView = (TextView) cell.getChildAt(2);
            } else {
                cell = column();
                cover = new ImageView(MainActivity.this);
                cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
                GradientDrawable ph = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{PLACEHOLDER, BG_BOTTOM});
                ph.setCornerRadius(dp(12));
                ph.setStroke(dp(1), GLASS_BORDER);
                cover.setBackground(ph);
                cover.setClipToOutline(true);
                cover.setOutlineProvider(new ViewOutlineProvider() {
                    @Override public void getOutline(View v, Outline o) {
                        o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(12));
                    }
                });
                FrameLayout frame = new FrameLayout(MainActivity.this);
                frame.addView(cover, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(104)));
                star = text("☆", 20, Color.WHITE, true);
                star.setGravity(Gravity.CENTER);
                star.setShadowLayer(6f, 0f, 1f, Color.BLACK);
                FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(dp(36), dp(36));
                sp.gravity = Gravity.TOP | Gravity.END;
                frame.addView(star, sp);
                versionTag = text("", 10, Color.WHITE, true);
                versionTag.setSingleLine(true);
                GradientDrawable tagBg = new GradientDrawable();
                tagBg.setColor(Color.argb(190, 0, 0, 0));
                tagBg.setCornerRadius(dp(999));
                versionTag.setBackground(tagBg);
                versionTag.setPadding(dp(7), dp(2), dp(7), dp(2));
                FrameLayout.LayoutParams vp = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                vp.gravity = Gravity.BOTTOM | Gravity.START;
                vp.leftMargin = dp(6);
                vp.bottomMargin = dp(6);
                frame.addView(versionTag, vp);
                // Selo de platina: taça desenhada em círculo claro,
                // canto superior esquerdo da capa.
                FrameLayout badge = new FrameLayout(MainActivity.this);
                GradientDrawable badgeBg = new GradientDrawable();
                badgeBg.setShape(GradientDrawable.OVAL);
                badgeBg.setColor(Color.argb(215, 226, 232, 240));
                badgeBg.setStroke(dp(1), Color.argb(160, 100, 116, 139));
                badge.setBackground(badgeBg);
                TrophyIconView badgeIcon = new TrophyIconView(
                        MainActivity.this,
                        TrophyData.GRADE_PLATINUM, false);
                FrameLayout.LayoutParams bi = new FrameLayout.LayoutParams(
                        dp(20), dp(20));
                bi.gravity = Gravity.CENTER;
                badge.addView(badgeIcon, bi);
                badge.setContentDescription(
                        getString(R.string.share_platinum));
                FrameLayout.LayoutParams bp2 = new FrameLayout.LayoutParams(
                        dp(30), dp(30));
                bp2.gravity = Gravity.TOP | Gravity.START;
                bp2.leftMargin = dp(6);
                bp2.topMargin = dp(6);
                frame.addView(badge, bp2);
                platinumBadge = badge;
                // Atalho de abrir na capa (canto inferior direito).
                playBtn = text("\u25B6", 13, Color.WHITE, true);
                playBtn.setGravity(Gravity.CENTER);
                GradientDrawable playBg = new GradientDrawable();
                playBg.setShape(GradientDrawable.OVAL);
                playBg.setColor(ACCENT_DARK);
                playBg.setStroke(dp(1), Color.argb(160, 255, 255, 255));
                playBtn.setBackground(playBg);
                playBtn.setContentDescription(
                        getString(R.string.open_on_ps4));
                playBtn.setElevation(dp(4));
                playBtn.setPadding(0, 0, 0, dp(1));
                FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(
                        dp(40), dp(40));
                pp.gravity = Gravity.BOTTOM | Gravity.END;
                pp.rightMargin = dp(6);
                pp.bottomMargin = dp(6);
                frame.addView(playBtn, pp);
                cell.addView(frame, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(104)));
                name = text("", 12, TEXT, true);
                name.setMaxLines(2);
                name.setPadding(0, dp(5), 0, 0);
                cell.addView(name);
                sizeView = text("", 11, MUTED, false);
                sizeView.setSingleLine(true);
                sizeView.setPadding(0, dp(1), 0, 0);
                cell.addView(sizeView);
            }
            final GameTitle game = visibleGames.get(pos);
            name.setText(game.name);
            // Tamanho ja medido/cacheado; desconhecido = nada.
            long dispSize = game.displaySizeBytes();
            sizeView.setText(dispSize > 0 ? gb(dispSize) : "");
            sizeView.setVisibility(dispSize > 0
                    ? View.VISIBLE : View.GONE);
            boolean fav = favorites.contains(game.id);
            star.setText(fav ? "★" : "☆");
            star.setTextColor(fav ? YELLOW : Color.WHITE);
            star.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { toggleFavorite(game); }
            });
            if (game.cover != null) {
                cover.setImageBitmap(game.cover);
            } else {
                cover.setImageDrawable(null);
            }
            if (game.version != null && !game.version.isEmpty()) {
                versionTag.setText(getString(R.string.version_tag,
                        game.version));
                versionTag.setVisibility(View.VISIBLE);
            } else {
                versionTag.setVisibility(View.GONE);
            }
            platinumBadge.setVisibility(game.platinum
                    ? View.VISIBLE : View.GONE);
            // Troca de jogo (outro titulo aberto): duas setas em
            // rosa profundo #C2185B (branco sobre ele passa de
            // 5.5:1, sem neon; no tema Vice, cujo play ja e rosa,
            // usa violeta #7C3AED para nao confundir). Jogo
            // fechado ou o proprio aberto: play azul de abrir.
            // A diferenca nao e so cor: icone e descricao mudam.
            boolean isSwitch = payloadActive
                    && !monitoredTitleId.isEmpty()
                    && !game.id.equalsIgnoreCase(
                            monitoredTitleId.trim());
            GradientDrawable btnBg = new GradientDrawable();
            btnBg.setShape(GradientDrawable.OVAL);
            btnBg.setColor(isSwitch
                    ? Color.parseColor(themeVice
                            ? "#7C3AED" : "#C2185B")
                    : ACCENT_DARK);
            btnBg.setStroke(dp(1), Color.argb(200, 255, 255, 255));
            playBtn.setBackground(btnBg);
            playBtn.setText(isSwitch ? "\u21C4" : "\u25B6");
            playBtn.setTextSize(15);
            playBtn.setContentDescription(getString(isSwitch
                    ? R.string.switch_on_ps4
                    : R.string.open_on_ps4));
            playBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    launchGame(game);
                }
            });
            return cell;
        }
    }

    private void applySearchFilter() {
        String q = searchField == null ? ""
                : searchField.getText().toString().trim().toLowerCase();
        visibleGames.clear();
        for (GameTitle g : allGames) {
            if (categoryFilter == 0 && g.isApp) continue;
            if (categoryFilter == 1 && !g.isApp) continue;
            if (favoritesOnly && !favorites.contains(g.id)) continue;
            if (q.isEmpty() || g.name.toLowerCase().contains(q)
                    || g.id.toLowerCase().contains(q)) {
                visibleGames.add(g);
            }
        }
        if (libraryEmptyView != null) {
            libraryEmptyView.setVisibility(visibleGames.isEmpty()
                    && !libraryLoading ? View.VISIBLE : View.GONE);
            if (favoritesOnly && visibleGames.isEmpty()) {
                libraryEmptyView.setText(getString(R.string.library_empty_favorites));
            } else {
                libraryEmptyView.setText(getString(R.string.library_empty_state));
            }
        }
        if (gameAdapter != null) gameAdapter.notifyDataSetChanged();
        updateGridHeight();
    }

    private void updateGridHeight() {
        if (gridView == null) return;
        int rows = (visibleGames.size() + 2) / 3;
        int height = rows * dp(168) + dp(20);
        gridView.getLayoutParams().height = Math.max(height, dp(160));
        gridView.requestLayout();
    }


    private String sortLabel() {
        if (sortMode == 1) return getString(R.string.sort_size);
        if (sortMode == 2) return getString(R.string.sort_ps4_order);
        return getString(R.string.sort_name);
    }

    private void updateLibraryControls() {
        if (favoritesFilterBtn != null) {
            favoritesFilterBtn.setText(favoritesOnly
                    ? getString(R.string.filter_favorites)
                    : getString(R.string.filter_all));
        }
        if (sortBtn != null) sortBtn.setText(sortLabel());
        for (int i = 0; i < categoryButtons.size(); i++) {
            Button b = categoryButtons.get(i);
            boolean active = i == categoryFilter;
            b.setTextColor(active ? Color.WHITE : TEXT);
            b.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            if (active) {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(ACCENT_DARK);
                bg.setCornerRadius(dp(999));
                b.setBackground(bg);
            } else {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.TRANSPARENT);
                bg.setCornerRadius(dp(999));
                b.setBackground(bg);
            }
        }
    }

    private void toggleFavorite(GameTitle game) {
        if (favorites.contains(game.id)) {
            favorites.remove(game.id);
            toast(getString(R.string.favorite_removed, game.name));
        } else {
            favorites.add(game.id);
            toast(getString(R.string.favorite_added, game.name));
        }
        prefs.edit().putStringSet("favorites", new HashSet<>(favorites)).apply();
        applySearchFilter();
    }

    /** Quebra do tamanho: total + parcelas medidas + ressalva. */
    private String sizeBreakdownText(GameTitle game) {
        long measured = game.measuredSizeBytes();
        long total = game.displaySizeBytes();
        StringBuilder parts = new StringBuilder();
        if (game.sizeBytes > 0) {
            parts.append(getString(R.string.size_part_base,
                    gb(game.sizeBytes)));
        }
        if (game.patchSizeBytes > 0) {
            if (parts.length() > 0) parts.append(" + ");
            parts.append(getString(R.string.size_part_patch,
                    gb(game.patchSizeBytes)));
        }
        if (game.dlcSizeBytes > 0) {
            if (parts.length() > 0) parts.append(" + ");
            parts.append(getString(R.string.size_part_dlc,
                    gb(game.dlcSizeBytes), game.dlcCount));
        }
        if (measured > 0 && total <= measured + 64L * 1024 * 1024) {
            return getString(R.string.detail_size_breakdown,
                    gb(total), parts.toString());
        }
        if (measured > 0 && game.dbSizeBytes > measured) {
            // Console reporta mais: pode ser dado instalado fora
            // dos pacotes ou SIZE truncado do servidor FTP. O
            // total é o do console; as parcelas são só o que foi
            // medido via FTP, rotuladas como tal.
            return getString(R.string.detail_size_console_total,
                    gb(total), gb(measured), parts.toString());
        }
        if (measured > 0) {
            return getString(R.string.detail_size_breakdown,
                    gb(total), parts.toString());
        }
        return getString(R.string.detail_size_console_only, gb(total));
    }

    private void showGameDetail(final GameTitle game) {
        LinearLayout box = column();
        FrameLayout hero = new FrameLayout(this);
        ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (game.cover != null) cover.setImageBitmap(game.cover);
        GradientDrawable ph = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{PLACEHOLDER, BG_BOTTOM});
        ph.setCornerRadius(dp(themePs4 ? 2 : 16));
        cover.setBackground(ph);
        cover.setClipToOutline(true);
        final int heroRadius = dp(themePs4 ? 2 : 16);
        cover.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(),
                        heroRadius);
            }
        });
        hero.addView(cover, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(230)));
        // Gradiente sobre a base da capa para o título respirar.
        View shade = new View(this);
        GradientDrawable shadeBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.TRANSPARENT,
                        Color.argb(210, 0, 0, 0)});
        shadeBg.setCornerRadius(dp(themePs4 ? 2 : 16));
        shade.setBackground(shadeBg);
        hero.addView(shade, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(230)));
        TextView heroName = text(game.name, 22, Color.WHITE, true);
        heroName.setMaxLines(2);
        heroName.setShadowLayer(6f, 0f, 1f, Color.BLACK);
        FrameLayout.LayoutParams hn = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        hn.gravity = Gravity.BOTTOM;
        hn.leftMargin = dp(16);
        hn.rightMargin = dp(16);
        hn.bottomMargin = dp(14);
        hero.addView(heroName, hn);
        box.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(230)));

        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.addView(chip(getString(game.isApp
                ? R.string.game_kind_app : R.string.game_kind_game)));
        chips.addView(chip(game.displaySizeBytes() > 0
                ? (game.totalSizeBytes > 0
                        ? gb(game.displaySizeBytes())
                        : getString(R.string.chip_size_base,
                                gb(game.displaySizeBytes())))
                : getString(R.string.size_unknown)));
        if (game.version != null && !game.version.isEmpty()) {
            chips.addView(chip(getString(R.string.version_tag,
                    game.version)));
        }
        chips.addView(chip(game.id));
        if (game.platinum) {
            chips.addView(chip("🏆 " + getString(R.string.share_platinum)));
        }
        box.addView(chips);

        // Tamanho honesto e completo: base (app.pkg) + patch
        // (patch.pkg) + DLC (ac.pkg), interno e externo, medidos
        // pelo LIST do FTP (o SIZE de servidor antigo trunca
        // acima de 4 GiB) e cruzados com o total do app.db. Se o
        // console reporta mais do que os pacotes medidos, o total
        // é o do console e a tela diz que o restante não foi
        // itemizado via FTP — nunca número inventado.
        if (game.displaySizeBytes() > 0) {
            TextView sizeView = text(sizeBreakdownText(game),
                    13, MUTED, false);
            sizeView.setPadding(0, dp(10), 0, 0);
            sizeView.setLineSpacing(0f, 1.15f);
            box.addView(sizeView);
        }

        final PlaytimeStore playtimeStore = new PlaytimeStore(this);
        final TextView playView = text("", 13, MUTED, false);
        playView.setPadding(0, dp(12), 0, 0);
        box.addView(playView);
        // Tempo ao vivo: sessões gravadas + sessão atual (se este
        // title ID é o monitorado), atualizado a cada segundo
        // enquanto o detalhe estiver aberto. Antes era texto fixo
        // truncado em minutos: abria em 0 min e nunca saía disso.
        final Runnable[] playTick = new Runnable[1];
        playTick[0] = new Runnable() {
            @Override public void run() {
                long playedMs = 0;
                try {
                    playedMs = playtimeStore.totalMsForTitle(game.id);
                } catch (Exception ignored) {}
                boolean live = payloadActive && monitoredSinceMs > 0
                        && game.id.equalsIgnoreCase(
                                monitoredTitleId.trim());
                if (live) {
                    playedMs += Math.max(0, System.currentTimeMillis()
                            - monitoredSinceMs);
                }
                playView.setText(live
                        ? getString(R.string.detail_playtime_live,
                                formatDuration(playedMs))
                        : playedMs > 0 || payloadActive
                                ? getString(R.string.detail_playtime,
                                        formatDuration(playedMs))
                                : getString(
                                        R.string.detail_playtime_none));
                payloadHandler.postDelayed(playTick[0], 1000);
            }
        };
        playTick[0].run();

        final TrophyData.TrophySet trophySet = trophySetForGame(game);
        if (trophySet == null) {
            TextView noTrophy = text(getString(R.string.detail_trophies_none),
                    13, MUTED, false);
            noTrophy.setPadding(0, dp(10), 0, 0);
            box.addView(noTrophy);
        } else {
            TextView trophyMeta = text(getString(
                    R.string.trophy_progress_game, trophySet.progress,
                    trophySet.unlocked, trophySet.total,
                    trophySet.missing()), 14, ACCENT, true);
            trophyMeta.setPadding(0, dp(12), 0, 0);
            box.addView(trophyMeta);
            box.addView(progressBar(trophySet.progress));
        }

        final Dialog[] holder = new Dialog[1];
        boolean detailSwitch = payloadActive
                && !monitoredTitleId.isEmpty()
                && !game.id.equalsIgnoreCase(monitoredTitleId.trim());
        Button openBtn = primaryButton(getString(detailSwitch
                ? R.string.switch_on_ps4
                : R.string.open_on_ps4));
        openBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                launchGame(game);
            }
        });
        box.addView(openBtn);
        Button saveBtn = ghostButton(getString(R.string.backup_this_save));
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                scanSaves(game.id);
            }
        });
        box.addView(saveBtn);
        if (trophySet != null) {
            Button trophyBtn = ghostButton(
                    getString(R.string.trophy_view_set));
            trophyBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (holder[0] != null) holder[0].dismiss();
                    showTrophySetDetail(trophySet);
                }
            });
            box.addView(trophyBtn);
        }
        Button moveBtn = ghostButton(getString(game.isApp
                ? R.string.move_to_games : R.string.move_to_apps));
        moveBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                setCategoryOverride(game, !game.isApp);
            }
        });
        box.addView(moveBtn);

        boolean fav = favorites.contains(game.id);
        ScrollView detailScroll = new ScrollView(this);
        detailScroll.setVerticalScrollBarEnabled(true);
        detailScroll.setScrollbarFadingEnabled(false);
        detailScroll.addView(box);
        holder[0] = themedDialog(game.name, detailScroll,
                new String[]{getString(fav ? R.string.unfavorite
                                : R.string.favorite),
                        getString(R.string.close)},
                new Runnable[]{new Runnable() {
                    @Override public void run() { toggleFavorite(game); }
                }, null});
        holder[0].setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    @Override public void onDismiss(
                            android.content.DialogInterface d) {
                        payloadHandler.removeCallbacks(playTick[0]);
                    }
                });
    }

    /** Correção manual Jogos/Apps, salva no celular. */
    private void setCategoryOverride(GameTitle game, boolean toApp) {
        if (toApp) {
            catOverrideApp.add(game.id);
            catOverrideGame.remove(game.id);
        } else {
            catOverrideGame.add(game.id);
            catOverrideApp.remove(game.id);
        }
        game.isApp = toApp;
        prefs.edit()
                .putStringSet("cat_override_app",
                        new HashSet<>(catOverrideApp))
                .putStringSet("cat_override_game",
                        new HashSet<>(catOverrideGame))
                .apply();
        saveLibraryCache();
        applySearchFilter();
        toast(getString(R.string.category_corrected, game.name,
                getString(toApp ? R.string.cat_apps
                        : R.string.cat_games)));
    }

    private ProgressBar progressBar(int percent) {
        ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setProgress(Math.max(0, Math.min(100, percent)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        p.topMargin = dp(6);
        bar.setLayoutParams(p);
        return bar;
    }

    private String formatDuration(long ms) {
        if (ms > 0 && ms < 60000L) {
            return getString(R.string.detail_less_than_min);
        }
        long minutes = ms / 60000L;
        if (minutes < 60) return minutes + " min";
        return (minutes / 60) + "h " + (minutes % 60) + "min";
    }

    /** "2026-12-17 22:15" -> "17/12/2026 22:15" (pt) / locale order. */
    private String formatTrophyDate(String iso) {
        if (iso == null || iso.length() < 10) return iso == null ? "" : iso;
        String date = iso.substring(0, 10);
        String time = iso.length() >= 16 ? iso.substring(11, 16) : "";
        String[] parts = date.split("-");
        if (parts.length != 3) return iso;
        String lang = Locale.getDefault().getLanguage();
        String formatted = "en".equals(lang)
                ? parts[1] + "/" + parts[2] + "/" + parts[0]
                : parts[2] + "/" + parts[1] + "/" + parts[0];
        return time.isEmpty() ? formatted : formatted + " " + time;
    }

    /** Capa da biblioteca para um conjunto de troféus, se casar. */
    private String normalizeTitle(String name) {
        if (name == null) return "";
        String n = name.toLowerCase(Locale.US)
                .replace("™", "").replace("®", "").replace("©", "");
        n = n.replaceFirst("^trof[eé]us de ", "")
                .replaceFirst("^trophies of ", "")
                .replaceFirst("^trofeos de ", "");
        n = n.replaceAll("[^a-z0-9 ]", " ");
        return n.replaceAll("\\s+", " ").trim();
    }


    /** Conjunto de troféus de um título: por ID ou por nome. */
    private TrophyData.TrophySet trophySetForGame(GameTitle game) {
        TrophyData.TrophySet byId =
                TrophyData.findForTitleId(trophySets, game.id);
        if (byId != null) return byId;
        String gn = normalizeTitle(game.name);
        if (gn.isEmpty() || gn.equals(game.id.toLowerCase(Locale.US))) {
            return null;
        }
        for (TrophyData.TrophySet set : trophySets) {
            String sn = normalizeTitle(set.name);
            if (!sn.isEmpty() && (sn.equals(gn)
                    || sn.startsWith(gn + " ")
                    || gn.startsWith(sn + " "))) {
                return set;
            }
        }
        return null;
    }

    private boolean isPlatinumSet(TrophyData.TrophySet set) {
        if (set == null) return false;
        if (set.gradeUnlocked[TrophyData.GRADE_PLATINUM] > 0) return true;
        // Sem grau de platina no banco: 100% com platina definida
        // também conta; 100% sem platina definida, não inventa.
        return set.progress >= 100
                && set.gradeTotal[TrophyData.GRADE_PLATINUM] > 0;
    }

    /** Marca os títulos platinados para selo e compartilhamento. */
    private void markPlatinumGames() {
        for (GameTitle g : allGames) {
            g.platinum = !g.isApp && isPlatinumSet(trophySetForGame(g));
        }
        if (gameAdapter != null) gameAdapter.notifyDataSetChanged();
    }

    /** Capa da biblioteca ou ícone do banco para um conjunto. */
    private Bitmap coverForTrophySet(TrophyData.TrophySet set) {
        for (GameTitle g : allGames) {
            if (!set.titleId.isEmpty() && set.titleId.equalsIgnoreCase(g.id)
                    && g.cover != null) {
                return g.cover;
            }
        }
        String setName = normalizeTitle(set.name);
        if (!setName.isEmpty()) {
            for (GameTitle g : allGames) {
                if (g.cover == null) continue;
                String gn = normalizeTitle(g.name);
                if (gn.isEmpty() || gn.equals(g.id.toLowerCase(Locale.US))) {
                    continue;
                }
                if (gn.equals(setName) || setName.startsWith(gn + " ")
                        || gn.startsWith(setName + " ")) {
                    return g.cover;
                }
            }
            // Casamento por tokens: todos os tokens do nome menor
            // presentes no maior (ex.: "mortal kombat x" x capa).
            for (GameTitle g : allGames) {
                if (g.cover == null) continue;
                String gn = normalizeTitle(g.name);
                if (gn.length() < 4) continue;
                String[] a = setName.split(" ");
                String[] b = gn.split(" ");
                String[] small = a.length <= b.length ? a : b;
                String big = a.length <= b.length ? gn : setName;
                boolean all = small.length >= 2;
                for (String token : small) {
                    if (!big.contains(token)) { all = false; break; }
                }
                if (all) return g.cover;
            }
        }
        // Cache em disco por qualquer chave conhecida + capa da
        // biblioteca em disco: nao depende da biblioteca ja ter
        // carregado em memoria (era a regressao 78 -> 27 capas).
        String[] keys = {set.npCommId, set.titleId, set.key};
        for (String iconKey : keys) {
            if (iconKey == null || iconKey.isEmpty()) continue;
            Bitmap cached = trophyCoverCache.get(iconKey);
            if (cached != null) return cached;
            Bitmap icon = loadLocalBitmap("trophy-icons/"
                    + iconKey.replaceAll("[^A-Za-z0-9_\\-]", "_")
                    + ".png");
            if (icon == null && iconKey.matches("[A-Z]{4}[0-9]{5}")) {
                icon = loadLocalBitmap("covers/" + iconKey + ".png");
            }
            if (icon != null) {
                trophyCoverCache.put(iconKey, icon);
                return icon;
            }
        }
        return null;
    }

    /** Miniatura com placeholder bonito (inicial) sem capa. */
    private View coverThumbOrInitial(Bitmap bmp, int sizeDp, String name) {
        if (bmp != null) return coverThumb(bmp, sizeDp);
        FrameLayout frame = new FrameLayout(this);
        GradientDrawable ph = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{PLACEHOLDER, BG_BOTTOM});
        ph.setCornerRadius(dp(themePs4 ? 2 : 10));
        ph.setStroke(dp(1), GLASS_BORDER);
        frame.setBackground(ph);
        String initial = "?";
        String clean = normalizeTitle(name);
        if (!clean.isEmpty()) {
            initial = clean.substring(0, 1).toUpperCase(Locale.US);
        }
        TextView letter = text(initial, Math.max(16, sizeDp / 2),
                ACCENT, true);
        letter.setGravity(Gravity.CENTER);
        frame.addView(letter, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        frame.setLayoutParams(new LinearLayout.LayoutParams(
                dp(sizeDp), dp(sizeDp)));
        return frame;
    }

    private ImageView coverThumb(Bitmap bmp, int sizeDp) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable ph = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{PLACEHOLDER, BG_BOTTOM});
        ph.setCornerRadius(dp(themePs4 ? 2 : 10));
        iv.setBackground(ph);
        iv.setClipToOutline(true);
        final int radius = dp(themePs4 ? 2 : 10);
        iv.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        if (bmp != null) iv.setImageBitmap(bmp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    /**
     * Ícone de troféu desenhado: medalhão circular + taça na cor
     * do grau (platina/ouro/prata/bronze). Conquistado = medalhão
     * preenchido, anel sólido e taça cheia com brilho; faltante =
     * medalhão apagado, anel tracejado, taça só em contorno e
     * cadeado discreto embaixo. Nenhum asset de terceiros.
     */
    private class TrophyIconView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int grade;
        private final boolean locked;
        TrophyIconView(Context context, int grade, boolean locked) {
            super(context);
            this.grade = grade;
            this.locked = locked;
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float u = Math.min(getWidth(), getHeight()) / 24f;
            if (u <= 0) return;
            int color = locked ? MUTED : gradeColor(grade);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            // Medalhão de fundo.
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            paint.setAlpha(locked ? 26 : 52);
            canvas.drawCircle(cx, cy, 11f * u, paint);
            // Anel: sólido no conquistado, tracejado no faltante.
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * u);
            paint.setAlpha(locked ? 150 : 235);
            if (locked) {
                paint.setPathEffect(new DashPathEffect(
                        new float[]{2.4f * u, 2.0f * u}, 0));
            } else {
                paint.setPathEffect(null);
            }
            canvas.drawCircle(cx, cy, 10.6f * u, paint);
            paint.setPathEffect(null);
            // Taça (corpo), centrada no medalhão.
            Path cup = new Path();
            cup.moveTo(cx - 4.6f * u, cy - 6.2f * u);
            cup.lineTo(cx + 4.6f * u, cy - 6.2f * u);
            cup.lineTo(cx + 4.6f * u, cy - 1.4f * u);
            cup.cubicTo(cx + 4.6f * u, cy + 1.8f * u,
                    cx + 2.6f * u, cy + 3.4f * u, cx, cy + 3.4f * u);
            cup.cubicTo(cx - 2.6f * u, cy + 3.4f * u,
                    cx - 4.6f * u, cy + 1.8f * u,
                    cx - 4.6f * u, cy - 1.4f * u);
            cup.close();
            if (!locked) {
                paint.setStyle(Paint.Style.FILL);
                paint.setAlpha(238);
                canvas.drawPath(cup, paint);
                // Brilho vertical na taça cheia.
                paint.setColor(Color.WHITE);
                paint.setAlpha(90);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.3f * u);
                Path shine = new Path();
                shine.moveTo(cx - 2.7f * u, cy - 5.2f * u);
                shine.lineTo(cx - 2.7f * u, cy - 0.6f * u);
                canvas.drawPath(shine, paint);
                paint.setColor(color);
            }
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.6f * u);
            paint.setAlpha(locked ? 170 : 255);
            canvas.drawPath(cup, paint);
            // Alças, haste e base.
            Path rest = new Path();
            rest.moveTo(cx - 4.6f * u, cy - 4.6f * u);
            rest.cubicTo(cx - 7.4f * u, cy - 4.6f * u,
                    cx - 7.4f * u, cy + 0.6f * u,
                    cx - 4.2f * u, cy + 1.2f * u);
            rest.moveTo(cx + 4.6f * u, cy - 4.6f * u);
            rest.cubicTo(cx + 7.4f * u, cy - 4.6f * u,
                    cx + 7.4f * u, cy + 0.6f * u,
                    cx + 4.2f * u, cy + 1.2f * u);
            rest.moveTo(cx, cy + 3.4f * u);
            rest.lineTo(cx, cy + 6.0f * u);
            rest.moveTo(cx - 3.6f * u, cy + 7.6f * u);
            rest.lineTo(cx + 3.6f * u, cy + 7.6f * u);
            rest.moveTo(cx - 2.4f * u, cy + 6.0f * u);
            rest.lineTo(cx + 2.4f * u, cy + 6.0f * u);
            canvas.drawPath(rest, paint);
            if (locked) {
                // Cadeado discreto sobre a base: faltante sem
                // precisar ler o texto para entender.
                paint.setStyle(Paint.Style.FILL);
                paint.setAlpha(225);
                RectF body = new RectF(cx + 2.6f * u, cy + 4.9f * u,
                        cx + 7.4f * u, cy + 8.7f * u);
                canvas.drawRoundRect(body, 1.1f * u, 1.1f * u, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.3f * u);
                RectF shackle = new RectF(cx + 3.6f * u, cy + 3.1f * u,
                        cx + 6.4f * u, cy + 6.0f * u);
                canvas.drawArc(shackle, 180, 180, false, paint);
            }
            paint.setAlpha(255);
        }
    }

    // ------------------------------------------------- Compartilhar biblioteca

    /** Escolha do que entra na imagem: tudo, só jogos ou destaques. */
    private void shareLibraryImage() {
        if (allGames.isEmpty()) {
            toast(getString(R.string.share_library_empty));
            return;
        }
        LinearLayout box = column();
        final Dialog[] holder = new Dialog[1];
        String[] labels = {getString(R.string.share_mode_all),
                getString(R.string.share_mode_games),
                getString(R.string.share_mode_highlights)};
        for (int i = 0; i < labels.length; i++) {
            final int mode = i;
            Button b = i == 0 ? primaryButton(labels[i])
                    : ghostButton(labels[i]);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (holder[0] != null) holder[0].dismiss();
                    generateShareImage(mode);
                }
            });
            box.addView(b);
        }
        holder[0] = themedDialog(getString(R.string.share_choose_title),
                box, new String[]{getString(R.string.cancel)},
                new Runnable[]{null});
    }

    // Link publico do projeto: preencher quando o repositorio
    // existir. Vazio = compartilhamento sem link (nunca inventar).
    private static final String PROJECT_GITHUB_URL =
            "github.com/iPedriNNz/Hen-Companion";

    private String shareLibraryText(int gameCount) {
        String text = getString(R.string.share_text, gameCount);
        if (!PROJECT_GITHUB_URL.isEmpty()) {
            text += "\n" + getString(R.string.share_github,
                    PROJECT_GITHUB_URL);
        }
        return text;
    }

    private void generateShareImage(final int mode) {
        final List<GameTitle> games = new ArrayList<>(allGames);
        final String profile = profileNameView != null
                ? profileNameView.getText().toString() : getString(R.string.player);
        toast(getString(R.string.share_generating));
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                try {
                    Bitmap image = renderLibraryImage(games, profile, mode);
                    File dir = new File(getCacheDir(), "share");
                    if (!dir.exists()) dir.mkdirs();
                    File out = new File(dir, "library.png");
                    FileOutputStream fos = new FileOutputStream(out);
                    image.compress(Bitmap.CompressFormat.PNG, 100, fos);
                    fos.close();
                    final Uri uri = Uri.parse("content://br.com.ps4companion.poc.share/library.png");
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            Intent send = new Intent(Intent.ACTION_SEND);
                            send.setType("image/png");
                            send.putExtra(Intent.EXTRA_STREAM, uri);
                            send.putExtra(Intent.EXTRA_TEXT,
                                    shareLibraryText(games.size()));
                            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivity(Intent.createChooser(send,
                                    getString(R.string.share_library)));
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            toast(getString(R.string.share_failed,
                                    e.getMessage() == null ? "" : e.getMessage()));
                        }
                    });
                }
            }
        });
    }

    /**
     * Imagem da biblioteca: seção de JOGOS e seção de APPS separadas,
     * platinados primeiro (com selo), depois favoritos. A altura
     * cresce com a biblioteca; se passar do teto, mostra "+N" em vez
     * de cortar em silêncio. mode: 0 tudo, 1 só jogos, 2 destaques
     * (platinados e favoritos).
     */
    private Bitmap renderLibraryImage(List<GameTitle> games,
                                      String profile, int mode) {
        List<GameTitle> gameList = new ArrayList<>();
        List<GameTitle> appList = new ArrayList<>();
        int platinumCount = 0;
        for (GameTitle g : games) {
            if (g.platinum) platinumCount++;
            if (mode == 2 && !g.platinum
                    && !favorites.contains(g.id)) continue;
            if (g.isApp) {
                if (mode == 0) appList.add(g);
            } else {
                gameList.add(g);
            }
        }
        Comparator<GameTitle> order = new Comparator<GameTitle>() {
            @Override public int compare(GameTitle a, GameTitle b) {
                if (a.platinum != b.platinum) return a.platinum ? -1 : 1;
                boolean fa = favorites.contains(a.id);
                boolean fb = favorites.contains(b.id);
                if (fa != fb) return fa ? -1 : 1;
                boolean ca = a.name.equals(a.id);
                boolean cb = b.name.equals(b.id);
                if (ca != cb) return ca ? 1 : -1;
                return a.name.compareToIgnoreCase(b.name);
            }
        };
        Collections.sort(gameList, order);
        Collections.sort(appList, order);
        int gameCount = 0, appCount = 0;
        for (GameTitle g : games) {
            if (g.isApp) appCount++; else gameCount++;
        }

        int w = 1080;
        int margin = 64;
        int totalShown = gameList.size() + appList.size();
        int cols = totalShown > 12 ? 4 : 3;
        int gap = 26;
        int cellW = (w - margin * 2 - gap * (cols - 1)) / cols;
        int coverH = cellW;
        int labelH = cols == 4 ? 62 : 76;
        int rowH = coverH + labelH + 16;
        int headerH = 272;
        int sectionH = 64;
        int footerH = 120;
        int maxH = 4200;
        // Quantas linhas cabem no teto de altura.
        int avail = maxH - headerH - footerH;
        List<GameTitle> shownGames = new ArrayList<>(gameList);
        List<GameTitle> shownApps = new ArrayList<>(appList);
        int hidden = 0;
        while (true) {
            int rowsG = (shownGames.size() + cols - 1) / cols;
            int rowsA = (shownApps.size() + cols - 1) / cols;
            int need = (shownGames.isEmpty() ? 0 : sectionH + rowsG * rowH)
                    + (shownApps.isEmpty() ? 0 : sectionH + rowsA * rowH);
            if (need <= avail) break;
            // Corta do fim: apps primeiro, depois jogos não platinados.
            if (!shownApps.isEmpty()) {
                shownApps.remove(shownApps.size() - 1);
            } else if (shownGames.size() > 1) {
                shownGames.remove(shownGames.size() - 1);
            } else break;
            hidden++;
        }
        int rowsG = (shownGames.size() + cols - 1) / cols;
        int rowsA = (shownApps.size() + cols - 1) / cols;
        int h = headerH + footerH
                + (shownGames.isEmpty() ? 0 : sectionH + rowsG * rowH)
                + (shownApps.isEmpty() ? 0 : sectionH + rowsA * rowH);
        h = Math.max(h, 900);

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int[] bgColors = themeVice
                ? new int[]{Color.parseColor("#1B0533"),
                        Color.parseColor("#7C2D6E"),
                        Color.parseColor("#F97316")}
                : new int[]{BG_TOP, BG_BOTTOM};
        android.graphics.LinearGradient grad =
                new android.graphics.LinearGradient(0, 0, w, h,
                        bgColors, null,
                        android.graphics.Shader.TileMode.CLAMP);
        paint.setShader(grad);
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        paint.setColor(ACCENT);
        paint.setTextSize(32f);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setLetterSpacing(0.25f);
        canvas.drawText("HEN COMPANION", margin, 92, paint);
        paint.setLetterSpacing(0f);
        paint.setColor(TEXT);
        paint.setTextSize(62f);
        String profileLabel = profile;
        while (profileLabel.length() > 4
                && paint.measureText(profileLabel) > w - margin * 2) {
            profileLabel = profileLabel.substring(0,
                    profileLabel.length() - 1);
        }
        canvas.drawText(profileLabel, margin, 172, paint);
        paint.setColor(MUTED);
        paint.setTextSize(34f);
        paint.setTypeface(Typeface.DEFAULT);
        String counts = getString(R.string.share_library_games,
                gameCount, appCount);
        if (platinumCount > 0) {
            counts += "  ·  " + getString(R.string.share_platinum_line,
                    platinumCount);
        }
        if (trophyTotalUnlocked > 0) {
            counts += "  ·  " + getString(R.string.share_trophies_line,
                    trophyTotalUnlocked);
        }
        while (counts.length() > 8
                && paint.measureText(counts) > w - margin * 2) {
            paint.setTextSize(paint.getTextSize() - 2f);
        }
        canvas.drawText(counts, margin, 226, paint);

        int y = headerH;
        y = drawShareSection(canvas, paint, shownGames,
                getString(R.string.share_section_games), y, margin, cols,
                gap, cellW, coverH, labelH, rowH, sectionH);
        y = drawShareSection(canvas, paint, shownApps,
                getString(R.string.share_section_apps), y, margin, cols,
                gap, cellW, coverH, labelH, rowH, sectionH);

        paint.setColor(MUTED);
        paint.setTextSize(29f);
        paint.setTypeface(Typeface.DEFAULT);
        String footer = getString(R.string.share_footer);
        if (hidden > 0) {
            footer = getString(R.string.share_more, hidden)
                    + "  ·  " + footer;
        }
        Bitmap hc = HcIcon.bitmap();
        canvas.drawBitmap(hc, null, new RectF(margin, h - 104,
                margin + 64, h - 40), paint);
        canvas.drawText(footer, margin + 84, h - 78, paint);
        paint.setTextSize(26f);
        canvas.drawText(PROJECT_GITHUB_URL, margin + 84, h - 42, paint);
        return bmp;
    }

    private int drawShareSection(Canvas canvas, Paint paint,
                                 List<GameTitle> items, String title,
                                 int top, int margin, int cols, int gap,
                                 int cellW, int coverH, int labelH,
                                 int rowH, int sectionH) {
        if (items.isEmpty()) return top;
        paint.setColor(ACCENT);
        paint.setTextSize(30f);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setLetterSpacing(0.18f);
        canvas.drawText(title + "  ·  " + items.size(), margin,
                top + 40, paint);
        paint.setLetterSpacing(0f);
        int gridTop = top + sectionH;
        for (int i = 0; i < items.size(); i++) {
            GameTitle g = items.get(i);
            int x = margin + (i % cols) * (cellW + gap);
            int y = gridTop + (i / cols) * rowH;
            RectF rect = new RectF(x, y, x + cellW, y + coverH);
            paint.setColor(PLACEHOLDER);
            canvas.drawRoundRect(rect, 24, 24, paint);
            if (g.cover != null) {
                canvas.save();
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(rect, 24, 24,
                        android.graphics.Path.Direction.CW);
                canvas.clipPath(clip);
                float scale = Math.max((float) cellW / g.cover.getWidth(),
                        (float) coverH / g.cover.getHeight());
                float dw = g.cover.getWidth() * scale;
                float dh = g.cover.getHeight() * scale;
                RectF dest = new RectF(x + (cellW - dw) / 2f,
                        y + (coverH - dh) / 2f,
                        x + (cellW + dw) / 2f,
                        y + (coverH + dh) / 2f);
                canvas.drawBitmap(g.cover, null, dest, paint);
                canvas.restore();
            } else {
                paint.setColor(ACCENT);
                paint.setTextSize(84f);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextAlign(Paint.Align.CENTER);
                String initial = g.name.isEmpty() ? "?"
                        : g.name.substring(0, 1).toUpperCase(Locale.US);
                canvas.drawText(initial, x + cellW / 2f,
                        y + coverH / 2f + 30, paint);
                paint.setTextAlign(Paint.Align.LEFT);
            }
            if (g.platinum) {
                drawPlatinumBadge(canvas, paint, x + 12, y + 12, 54);
            }
            if (favorites.contains(g.id)) {
                paint.setColor(YELLOW);
                paint.setTextSize(38f);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setShadowLayer(6f, 0f, 1f, Color.BLACK);
                canvas.drawText("★", x + cellW - 46, y + 46, paint);
                paint.clearShadowLayer();
            }
            paint.setColor(TEXT);
            paint.setTextSize(cols == 4 ? 24f : 27f);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            String rest = g.name;
            List<String> lines = new ArrayList<>();
            while (!rest.isEmpty() && lines.size() < 2) {
                if (paint.measureText(rest) <= cellW) {
                    lines.add(rest);
                    rest = "";
                    break;
                }
                int cut = rest.length();
                while (cut > 1 && paint.measureText(
                        rest.substring(0, cut)) > cellW) cut--;
                int space = rest.lastIndexOf(' ', cut);
                if (space > 3) cut = space;
                lines.add(rest.substring(0, cut).trim());
                rest = rest.substring(cut).trim();
            }
            if (!rest.isEmpty() && lines.size() == 2) {
                String second = lines.get(1);
                while (second.length() > 2 && paint.measureText(
                        second + "…") > cellW) {
                    second = second.substring(0, second.length() - 1);
                }
                lines.set(1, second + "…");
            }
            for (int li = 0; li < lines.size(); li++) {
                canvas.drawText(lines.get(li), x,
                        y + coverH + 34 + li * 30, paint);
            }
        }
        int rows = (items.size() + cols - 1) / cols;
        return gridTop + rows * rowH;
    }

    /** Selo de platina desenhado: círculo claro + taça. */
    private void drawPlatinumBadge(Canvas canvas, Paint paint,
                                   float x, float y, float size) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Color.argb(225, 226, 232, 240));
        canvas.drawCircle(x + size / 2f, y + size / 2f, size / 2f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.argb(170, 100, 116, 139));
        paint.setStrokeWidth(2f);
        canvas.drawCircle(x + size / 2f, y + size / 2f, size / 2f - 1,
                paint);
        float u = size / 24f;
        paint.setColor(Color.parseColor("#64748B"));
        paint.setStrokeWidth(1.9f * u);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(x + 7*u, y + 3.5f*u);
        path.lineTo(x + 17*u, y + 3.5f*u);
        path.lineTo(x + 17*u, y + 9*u);
        path.cubicTo(x + 17*u, y + 13*u, x + 14.8f*u, y + 15*u,
                x + 12*u, y + 15*u);
        path.cubicTo(x + 9.2f*u, y + 15*u, x + 7*u, y + 13*u,
                x + 7*u, y + 9*u);
        path.close();
        canvas.drawPath(path, paint);
        path.reset();
        path.moveTo(x + 7*u, y + 5.5f*u);
        path.cubicTo(x + 4*u, y + 5.5f*u, x + 4*u, y + 10.5f*u,
                x + 7.4f*u, y + 11*u);
        path.moveTo(x + 17*u, y + 5.5f*u);
        path.cubicTo(x + 20*u, y + 5.5f*u, x + 20*u, y + 10.5f*u,
                x + 16.6f*u, y + 11*u);
        path.moveTo(x + 12*u, y + 15*u);
        path.lineTo(x + 12*u, y + 18.5f*u);
        path.moveTo(x + 8*u, y + 20.5f*u);
        path.lineTo(x + 16*u, y + 20.5f*u);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    // ------------------------------------------------------ Descoberta na rede

    /**
     * Descoberta transparente e com parada precoce.
     *
     * Antes/durante a procura a tela diz, em linguagem simples, que
     * o app vai testar os endereços da rede local de casa atrás do
     * FTP do GoldHEN (nada sai para a internet). Assim que UM PS4
     * responde, a varredura para: nenhum endereço novo é testado.
     *
     * Multiplicidade: para não conectar no console errado quando há
     * dois PS4 na rede, os testes já em andamento têm uma janela
     * curta (700 ms) para um segundo candidato responder "quase
     * junto"; se responder, para tudo e pergunta qual é o do
     * usuário. Um segundo PS4 que só responderia depois da janela
     * (ou num endereço ainda não testado) não é detectado — é o
     * preço consciente de parar cedo em vez de varrer os 254
     * endereços até o fim como antes; dá para procurar de novo ou
     * usar o IP manual. O IP salvo entra primeiro na fila.
     */
    private void discoverPs4() {
        if (discovering) return;
        final String base = localSubnetBase();
        if (base == null) {
            homeStatusView.setTextColor(RED);
            homeStatusView.setText(getString(R.string.discover_no_network));
            showManualIp();
            return;
        }
        discovering = true;
        searching = true;
        updateConnectionUi();
        discoveryCancelled.set(false);
        homeStatusView.setTextColor(MUTED);
        // Aviso claro ANTES de testar qualquer endereço.
        homeStatusView.setText(getString(R.string.discover_notice,
                base + "0/24"));

        final List<String> found =
                Collections.synchronizedList(new ArrayList<String>());
        final AtomicInteger scanned = new AtomicInteger(0);
        final AtomicBoolean stopScan = new AtomicBoolean(false);
        final AtomicBoolean decided = new AtomicBoolean(false);
        final ExecutorService pool = Executors.newFixedThreadPool(8);
        final android.os.Handler handler = new android.os.Handler(
                android.os.Looper.getMainLooper());

        // Decisão única: 0 = nenhum, 1 = conecta, >1 = pergunta.
        final Runnable decide = new Runnable() {
            @Override public void run() {
                if (!decided.compareAndSet(false, true)) return;
                stopScan.set(true);
                pool.shutdownNow();
                discovering = false;
                searching = false;
                updateConnectionUi();
                if (discoveryCancelled.get()) {
                    homeStatusView.setTextColor(MUTED);
                    homeStatusView.setText(
                            getString(R.string.discover_cancelled));
                    return;
                }
                showDiscoveryResults(new ArrayList<>(found));
            }
        };

        // IP salvo primeiro; depois o resto da /24.
        final List<String> candidates = new ArrayList<>();
        String saved = ip();
        if (saved.startsWith(base)) candidates.add(saved);
        for (int i = 1; i <= 254; i++) {
            String candidate = base + i;
            if (!candidate.equals(saved)) candidates.add(candidate);
        }
        for (final String candidate : candidates) {
            pool.execute(new Runnable() {
                @Override public void run() {
                    // Parada precoce: achou um (ou cancelou), nenhum
                    // endereço novo é testado.
                    if (!stopScan.get() && !discoveryCancelled.get()
                            && (candidate.equals(saved)
                                    ? isGoldHenFtpRetry(candidate)
                                    : isGoldHenFtp(candidate))) {
                        boolean first;
                        synchronized (found) {
                            first = found.isEmpty();
                            if (!found.contains(candidate)) {
                                found.add(candidate);
                            }
                        }
                        if (first) {
                            stopScan.set(true);
                            final String foundIp = candidate;
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    if (discovering) {
                                        homeStatusView.setTextColor(TEXT);
                                        homeStatusView.setText(getString(
                                                R.string.discover_auto_connecting,
                                                foundIp));
                                    }
                                }
                            });
                            // Janela curta p/ um 2º PS4 em andamento.
                            handler.postDelayed(decide, 700);
                        }
                    }
                    int done = scanned.incrementAndGet();
                    if (done % 32 == 0 && found.isEmpty()) {
                        final int d = done;
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (discovering && found.isEmpty()) {
                                    homeStatusView.setText(getString(
                                            R.string.discover_progress, d));
                                }
                            }
                        });
                    }
                    if (done == candidates.size()) {
                        handler.post(decide);
                    }
                }
            });
        }
        // Botão de cancelar reaproveita o status: toque longo cancela.
        homeStatusView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                if (discovering) {
                    discoveryCancelled.set(true);
                    stopScan.set(true);
                    handler.post(decide);
                    return true;
                }
                return false;
            }
        });
    }

    private boolean isGoldHenFtp(String ip) {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ip, 2121), 600);
            socket.setSoTimeout(900);
            byte[] buf = new byte[128];
            int n = socket.getInputStream().read(buf);
            if (n <= 0) return false;
            String banner = new String(buf, 0, n, StandardCharsets.UTF_8);
            return banner.startsWith("220");
        } catch (Exception e) {
            return false;
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    /** IP salvo: 3 sondas com backoff curto (servidor ocupado
     *  apos update pode demorar a responder o banner). */
    private boolean isGoldHenFtpRetry(String ip) {
        for (int i = 0; i < 3; i++) {
            if (isGoldHenFtp(ip)) return true;
            if (stopScanFlag()) return false;
            try { Thread.sleep(600L * (i + 1)); }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    private boolean stopScanFlag() {
        return discoveryCancelled.get();
    }

    private String localSubnetBase() {
        try {
            WifiManager wifi = (WifiManager) getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            if (wifi != null) {
                int ipInt = wifi.getConnectionInfo().getIpAddress();
                if (ipInt != 0) {
                    return (ipInt & 0xff) + "." + ((ipInt >> 8) & 0xff) + "."
                            + ((ipInt >> 16) & 0xff) + ".";
                }
            }
        } catch (Exception ignored) {}
        try {
            java.util.Enumeration<java.net.NetworkInterface> ifaces =
                    java.net.NetworkInterface.getNetworkInterfaces();
            while (ifaces.hasMoreElements()) {
                java.net.NetworkInterface iface = ifaces.nextElement();
                if (!iface.isUp() || iface.isLoopback()) continue;
                java.util.Enumeration<java.net.InetAddress> addrs =
                        iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    java.net.InetAddress addr = addrs.nextElement();
                    String host = addr.getHostAddress();
                    if (host != null && host.matches("192\\.168\\..*|10\\..*|172\\.(1[6-9]|2\\d|3[01])\\..*")) {
                        return host.substring(0, host.lastIndexOf('.') + 1);
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void showDiscoveryResults(List<String> found) {
        if (found.isEmpty()) {
            homeStatusView.setTextColor(RED);
            homeStatusView.setText(getString(R.string.discover_none));
            showManualIp();
            return;
        }
        Collections.sort(found);
        final String[] items = found.toArray(new String[0]);
        if (items.length == 1) {
            // Achou um só: conecta sozinho, sem toque extra.
            ipField.setText(items[0]);
            prefs.edit().putString("ip", items[0]).apply();
            homeStatusView.setTextColor(TEXT);
            homeStatusView.setText(getString(
                    R.string.discover_auto_connecting, items[0]));
            connectAndLoadProfile();
            return;
        }
        homeStatusView.setTextColor(TEXT);
        homeStatusView.setText(getString(R.string.discover_found, items.length));
        LinearLayout box = column();
        box.addView(text(getString(R.string.discover_choose),
                14, TEXT, false));
        final Dialog[] holder = new Dialog[1];
        for (final String item : items) {
            Button b = ghostButton(item);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (holder[0] != null) holder[0].dismiss();
                    ipField.setText(item);
                    prefs.edit().putString("ip", item).apply();
                    connectAndLoadProfile();
                }
            });
            box.addView(b);
        }
        holder[0] = themedDialog(getString(R.string.discover_title), box,
                new String[]{getString(R.string.cancel)},
                new Runnable[]{null});
    }

    // ------------------------------------------------------------- Capturas

    static class Capture {
        String remotePath;
        String name;
        String gameId = "";
        long size = -1;
        boolean video = false;
        Bitmap thumb;
        boolean thumbFailed = false;
        String thumbRemotePath = "";
        String dateLabel = "";
        int width = 0;
        int height = 0;
        long durationMs = 0;
    }

    /**
     * Screenshots e gravações via FTP, incluindo capturas de
     * troféu. Estrutura documentada do PS4:
     * /user/av_contents/photo/<app>/<TITLE_ID>/<pasta>/<arquivo>
     * e /user/av_contents/video/... (minúsculas), com miniaturas
     * em /user/av_contents/thumbnails/photo|video/... — a foto de
     * troféu mora na mesma árvore photo. A busca cobre essas
     * raízes, variantes por usuário (screenshot/capture/trophy),
     * armazenamento externo e exportação USB (PS4/SHARE), com
     * recursão limitada, symlink tratado como pasta, dedupe por
     * caminho e diagnóstico por raiz (capturas/pastas/entradas/
     * erros) para a próxima rodada saber onde parou.
     */
    /**
     * Galeria abre NA HORA com estado carregando honesto e o
     * resultado e aplicado na mesma tela quando a leitura
     * termina — sem sair e voltar (era o bug: primeira visita
     * vazia/sem abrir, segunda pegava o resultado pronto).
     * Botao Atualizar forca releitura; cache da leitura
     * anterior aparece enquanto relê, rotulado.
     */
    private void scanCaptures() { scanCapturesInternal(false); }

    /** background=true: sem dialogo, baixa prioridade, pausa
     *  se o usuario estiver usando FTP/video/instalacao. */
    private void scanCapturesInternal(final boolean background) {
        final String ip = ip();
        if (ip.isEmpty()) {
            if (!background) {
                toast(getString(R.string.configure_ip_home));
                showPage(0);
            }
            return;
        }
        if (!background) showCapturesDialog();
        if (capturesScanning) {
            // Ja ha varredura rodando (ex.: a de segundo plano):
            // mostra o estado real em vez de fingir um novo
            // carregamento; o watchdog abaixo avisa se demorar.
            refreshCapturesStatus();
            return;
        }
        capturesScanning = true;
        capturesScanStartedMs = System.currentTimeMillis();
        capturesLastError = "";
        final long scanStartedAt = capturesScanStartedMs;
        // Watchdog: passou de 90 s, a tela diz que esta demorando
        // (FTP lento/firmware antigo) em vez de spinner eterno
        // sem explicacao. Nao mata a varredura: ela tem deadline
        // proprio e termina com lista ou erro visivel.
        payloadHandler.postDelayed(new Runnable() {
            @Override public void run() {
                if (capturesScanning
                        && capturesScanStartedMs == scanStartedAt) {
                    capturesStageText = getString(
                            R.string.captures_slow);
                    refreshCapturesStatus();
                    logAction("captures",
                            "varredura demorando (>90 s); "
                                    + "FTP lento ou muitas pastas");
                }
            }
        }, 90000);
        capturesBackground = background;
        // Contagem unica: a tela mostra SO o total ja aplicado
        // (cache) e um status sem numero; a lista nova entra de
        // uma vez quando a varredura termina. Nada de "41" no
        // titulo e "90 ate agora" no status ao mesmo tempo.
        refreshCapturesStatus();
        if (capturesRefreshBtn != null) {
            capturesRefreshBtn.setEnabled(false);
        }
        Runnable scanTask = new Runnable() {
            @Override public void run() {
                // Deadline da varredura inteira: em firmware/FTP
                // lento cada LIST inexistente pode custar o
                // timeout de leitura (15 s) e dezenas de raizes
                // variantes viravam minutos de "carregando".
                final long scanDeadline = System.currentTimeMillis()
                        + (background ? 150000 : 100000);
                final List<Capture> found = new ArrayList<>();
                final List<Capture> thumbOnly = new ArrayList<>();
                final StringBuilder diag = new StringBuilder();
                long scanStart = System.currentTimeMillis();
                final int[] scanErrorsFinal = {0};
                final boolean[] scanFailed = {false};
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                try {
                    if (background && !waitCapturesScanIdle()) {
                        throw new java.io.IOException(
                                getString(R.string.captures_busy_timeout));
                    }
                    ftp.connect();
                    List<String> users = new ArrayList<>();
                    try {
                        for (String u : ftp.listNames("/user/home")) {
                            if (u.matches("[0-9a-fA-F]{8}")) users.add(u);
                        }
                    } catch (Exception ignored) {}
                    if (users.isEmpty()) {
                        String saved = prefs.getString(
                                "ps4_user_ids", "");
                        for (String u : saved.split(",")) {
                            if (u.trim().matches("[0-9a-fA-F]{8}")) {
                                users.add(u.trim());
                            }
                        }
                    }
                    diag.append("usuários: ").append(users.size())
                            .append('\n');
                    Set<String> seenPaths = new HashSet<>();
                    Set<String> visitedDirs = new HashSet<>();
                    // UMA passada so: arvore oficial + raizes
                    // variantes provaveis (videos as vezes moram
                    // fora da oficial) na mesma fila, dedupe por
                    // caminho e por nome+tamanho. Antes eram duas
                    // passadas (oficial + miniaturas) e a contagem
                    // oscilava 90 -> 10 -> 90 e listava 87.
                    List<String> roots = new ArrayList<>();
                    roots.add("/user/av_contents/photo");
                    roots.add("/user/av_contents/video");
                    // Externo so se ja teve captura um dia ou se
                    // ainda nao ha leitura boa: varrer raiz
                    // inexistente toda vez custava erros/tempo.
                    boolean scanExt = capturesCache.isEmpty()
                            || prefs.getBoolean(
                                    "captures_ext_has", false);
                    if (scanExt) {
                        roots.add("/mnt/ext0/user/av_contents/photo");
                        roots.add("/mnt/ext0/user/av_contents/video");
                    }
                    // Variantes so entram se a oficial vier vazia:
                    // varrer 30 raizes inexistentes a cada leitura
                    // saturava o FTP e derrubava a oficial.
                    List<String> variantRoots = new ArrayList<>();
                    variantRoots.add("/user/av_contents/content_tmp");
                    variantRoots.add("/user/capture");
                    variantRoots.add("/user/captures");
                    variantRoots.add("/user/screenshot");
                    variantRoots.add("/user/screenshots");
                    variantRoots.add("/user/trophy/screenshot");
                    variantRoots.add("/user/trophy/screenshots");
                    variantRoots.add("/mnt/usb0/PS4/SHARE/Screenshots");
                    variantRoots.add("/mnt/usb0/PS4/SHARE/Video Clips");
                    variantRoots.add("/mnt/usb1/PS4/SHARE/Screenshots");
                    variantRoots.add("/mnt/usb1/PS4/SHARE/Video Clips");
                    for (String user : users) {
                        String home = "/user/home/" + user;
                        variantRoots.add(home + "/screenshot");
                        variantRoots.add(home + "/screenshots");
                        variantRoots.add(home + "/capture");
                        variantRoots.add(home + "/captures");
                        variantRoots.add(home + "/av_contents/photo");
                        variantRoots.add(home + "/av_contents/video");
                        variantRoots.add(home + "/trophy/screenshot");
                        variantRoots.add(home + "/trophy/screenshots");
                    }
                    // Sequencial numa conexao so: 4 conexoes FTP
                    // paralelas no GoldHEN derrubavam listagens e
                    // a contagem variava (80/87 de 90 reais).
                    int dupSkipped = 0;
                    int scanErrors = 0;
                    int officialErrors = 0;
                    for (int ri = 0; ri < roots.size(); ri++) {
                        if (System.currentTimeMillis()
                                > scanDeadline) {
                            diag.append("deadline da varredura"
                                    + " atingido; lista parcial"
                                    + " aplicada\n");
                            scanFailed[0] = true;
                            break;
                        }
                        String root = roots.get(ri);
                        capturesStageText = getString(
                                R.string.captures_stage_list,
                                ri + 1, roots.size(), found.size());
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                refreshCapturesStatus();
                            }
                        });
                        int[] stats = new int[4];
                        int before = found.size();
                        collectCaptures(ftp, root, found, seenPaths,
                                visitedDirs, stats, 0);
                        diag.append(getString(
                                R.string.captures_diag_root, root,
                                found.size() - before, stats[0],
                                stats[1], stats[2])).append('\n');
                        dupSkipped += stats[3];
                        scanErrors += stats[2];
                        // So erro nas raizes oficiais internas
                        // conta como leitura parcial (variantes
                        // inexistentes sempre dao 550).
                        if (ri < 2) officialErrors += stats[2];
                        scanErrorsFinal[0] = officialErrors;
                    }
                    if (officialErrors > 0
                            && found.size() < capturesCache.size()) {
                        // Leitura parcial: respiro, conexao nova e
                        // segunda passada so nas oficiais, mesclando
                        // por caminho (dedupe ja existe).
                        try { Thread.sleep(1200); }
                        catch (InterruptedException ignored) {}
                        FtpClient retry = new FtpClient(
                                MainActivity.this, ip, 2121);
                        try {
                            retry.connect();
                            Set<String> visited2 = new HashSet<>();
                            for (int ri = 0; ri < 2; ri++) {
                                int[] stats = new int[4];
                                int before = found.size();
                                collectCaptures(retry, roots.get(ri),
                                        found, seenPaths, visited2,
                                        stats, 0);
                                diag.append("retry ")
                                        .append(roots.get(ri))
                                        .append(" -> +")
                                        .append(found.size() - before)
                                        .append(" captura(s), erros ")
                                        .append(stats[2]).append('\n');
                                dupSkipped += stats[3];
                            }
                        } catch (Exception e) {
                            diag.append("retry falhou: ")
                                    .append(shortError(e))
                                    .append('\n');
                        } finally {
                            retry.close();
                        }
                    }
                    if (found.isEmpty()) {
                        for (String root : variantRoots) {
                            if (System.currentTimeMillis()
                                    > scanDeadline) {
                                diag.append("deadline nas raizes"
                                        + " variantes; encerrando"
                                        + " com erro visivel\n");
                                scanFailed[0] = true;
                                break;
                            }
                            int[] stats = new int[4];
                            int before = found.size();
                            collectCaptures(ftp, root, found,
                                    seenPaths, visitedDirs, stats, 0);
                            if (found.size() > before) {
                                diag.append(getString(
                                        R.string.captures_diag_root,
                                        root, found.size() - before,
                                        stats[0], stats[1], stats[2]))
                                        .append('\n');
                            }
                            dupSkipped += stats[3];
                        }
                    }
                    // Miniatura oficial derivada do caminho, sem
                    // segunda varredura: .../photo/... vira
                    // .../thumbnails/photo/... (idem video).
                    for (Capture c : found) {
                        c.thumbRemotePath = derivedThumbPath(
                                c.remotePath);
                    }
                    boolean extHas = false;
                    for (Capture c : found) {
                        if (c.remotePath.startsWith("/mnt/ext0/")) {
                            extHas = true;
                            break;
                        }
                    }
                    if (!found.isEmpty()) {
                        prefs.edit().putBoolean(
                                "captures_ext_has", extHas).apply();
                    }
                    int photoCount = 0;
                    int videoCount = 0;
                    for (Capture c : found) {
                        if (c.video) videoCount++; else photoCount++;
                    }
                    diag.append("fotos: ").append(photoCount)
                            .append(" · vídeos: ").append(videoCount)
                            .append(" · duplicadas ignoradas: ")
                            .append(dupSkipped).append('\n');
                    Collections.sort(found, new Comparator<Capture>() {
                        @Override public int compare(Capture a, Capture b) {
                            String ta = captureTimestamp(a.name);
                            String tb = captureTimestamp(b.name);
                            int byTime = tb.compareTo(ta);
                            return byTime != 0 ? byTime
                                    : b.name.compareToIgnoreCase(a.name);
                        }
                    });
                    // LISTA PRIMEIRO: nada de miniatura aqui.
                    // Antes o indice + download de miniaturas
                    // (ate 45 s, com varias tentativas FTP por
                    // item) rodava ANTES de aplicar a lista, e a
                    // galeria ficava presa no cache velho (41
                    // itens, sem videos) com o status ja dizendo
                    // 90. Miniatura e 100% assincrona depois,
                    // em loadMissingThumbs().
                    long listMs = System.currentTimeMillis()
                            - scanStart;
                    diag.append("lista: ").append(found.size())
                            .append(" captura(s) (fotos ")
                            .append(photoCount).append(", videos ")
                            .append(videoCount).append(") em ")
                            .append(String.format(Locale.US, "%.1f",
                                    listMs / 1000.0))
                            .append(" s\n");
                } catch (Throwable e) {
                    // Timeout/queda de FTP (ou erro inesperado):
                    // leitura INCOMPLETA, nunca apaga o cache bom
                    // e nunca derruba o app. Estado de erro
                    // visivel com botao Atualizar (retry).
                    scanFailed[0] = true;
                    String msg = e instanceof Exception
                            ? shortError((Exception) e)
                            : e.getClass().getSimpleName();
                    capturesLastError = msg;
                    diag.append(msg).append('\n');
                    ErrorLog.record(MainActivity.this, "captures",
                            msg);
                } finally {
                    ftp.close();
                    capturesScanning = false;
                    capturesBackground = false;
                    capturesStageText = "";
                }
                final int errorsFinal = scanErrorsFinal[0];
                final String listDiag = diag.toString().trim();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (scanFailed[0]
                                && capturesLastError.isEmpty()) {
                            capturesLastError = getString(
                                    R.string.captures_partial);
                        }
                        if (scanFailed[0] || errorsFinal > 0
                                || (found.isEmpty()
                                        && !capturesCache.isEmpty())) {
                            // Leitura parcial/timeout nao apaga a
                            // anterior (evidencia: timeout zerou
                            // cache de 90 na mesma sessao):
                            // mescla por caminho e o total fica
                            // consistente entre telas.
                            Set<String> have = new HashSet<>();
                            for (Capture c : found) {
                                have.add(c.remotePath
                                        .toLowerCase(Locale.US));
                            }
                            for (Capture old : capturesCache) {
                                if (!have.contains(old.remotePath
                                        .toLowerCase(Locale.US))) {
                                    found.add(old);
                                }
                            }
                        }
                        // Lista completa aplicada DE UMA VEZ
                        // (fotos + videos); miniaturas vem
                        // depois, assincronas.
                        capturesGeneration++;
                        capturesCache.clear();
                        capturesCache.addAll(found);
                        saveCapturesCache();
                        if (!scanFailed[0]) {
                            prefs.edit().putLong(
                                    "captures_reading_at_ms",
                                    System.currentTimeMillis())
                                    .apply();
                        }
                        capturesListDiagText = listDiag;
                        updateCapturesDiagText();
                        applyCapturesToDialog();
                        logAction("captures", (scanFailed[0]
                                ? "leitura falhou/timeout; cache "
                                        + "anterior mantido: "
                                : "lista atualizada: ")
                                + capturesCache.size()
                                + " captura(s)");
                        loadMissingThumbs();
                    }
                });
            }
        };
        if (background) {
            // Ja estamos na thread de segundo plano quando vem
            // da fila; rodar direto mantem a sequencia.
            scanTask.run();
        } else {
            safeExecute(executor, scanTask);
        }
    }

    /** Timestamp yyyyMMddHHmmss embutido no nome, ou "". */
    private String captureTimestamp(String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(20\\d{6})[_-]?(\\d{6})").matcher(name);
        return m.find() ? m.group(1) + m.group(2) : "";
    }

    /** Miniatura oficial a partir do caminho da captura cheia. */
    private String derivedThumbPath(String path) {
        if (path.contains("/av_contents/photo/")) {
            return path.replace("/av_contents/photo/",
                    "/av_contents/thumbnails/photo/");
        }
        if (path.contains("/av_contents/video/")) {
            return path.replace("/av_contents/video/",
                    "/av_contents/thumbnails/video/");
        }
        return "";
    }

    /** Title ID do jogo no caminho: o ULTIMO id que nao seja do
     *  shell do sistema (NPXS20001 e a pasta do app de capturas,
     *  nao o jogo — era ele que aparecia em tudo). */
    private String captureTitleId(String path) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("[A-Z]{4}[0-9]{5}").matcher(path);
        String found = "";
        while (m.find()) {
            String id = m.group();
            if (!id.startsWith("NPXS")) found = id;
        }
        return found;
    }

    private String normalizeGameName(String name) {
        return name == null ? "" : name.toLowerCase(Locale.US)
                .replaceAll("[^a-z0-9]", "");
    }

    /**
     * Recursão limitada (profundidade 8, teto de pastas/capturas).
     * stats: {pastas listadas, entradas vistas, erros, duplicadas}.
     * Symlink conta como pasta; pasta já visitada não repete
     * (sem loop); dedupe por caminho completo.
     */
    private void collectCaptures(FtpClient ftp, String dir,
                                 List<Capture> found,
                                 Set<String> seenPaths,
                                 Set<String> visitedDirs,
                                 int[] stats, int depth) {
        if (depth > 10 || found.size() >= 1000 || stats[0] >= 600) {
            return;
        }
        synchronized (visitedDirs) {
            if (!visitedDirs.add(dir.toLowerCase(Locale.US))) return;
        }
        List<FtpClient.Entry> entries;
        try {
            entries = ftp.listEntries(dir);
        } catch (Throwable e) {
            stats[2]++;
            return; // raiz inexistente entra no diagnóstico como 0
        }
        stats[0]++;
        stats[1] += entries.size();
        for (FtpClient.Entry e : entries) {
            String path = dir + "/" + e.name;
            String lower = e.name.toLowerCase(Locale.US);
            boolean photo = lower.endsWith(".jpg")
                    || lower.endsWith(".jpeg")
                    || lower.endsWith(".png")
                    || lower.endsWith(".bmp")
                    || lower.endsWith(".webp")
                    || lower.endsWith(".jxr");
            boolean video = lower.endsWith(".mp4")
                    || lower.endsWith(".mov")
                    || lower.endsWith(".m4v")
                    || lower.endsWith(".webm")
                    || lower.endsWith(".mkv")
                    || lower.endsWith(".avi")
                    || lower.endsWith(".ts")
                    || lower.endsWith(".3gp");
            if (!photo && !video) {
                // Sem extensão conhecida, mas nome de captura do
                // sistema (screenshot*/recording*/timestamp).
                if (lower.startsWith("screenshot")
                        || lower.startsWith("share_")) {
                    photo = true;
                } else if (lower.startsWith("recording")
                        || lower.startsWith("video_")) {
                    video = true;
                }
            }
            // Pasta de verdade, symlink, ou entrada sem midia e
            // sem extensao de arquivo conhecida: tenta descer.
            // O LIST nem sempre marca diretorio do jeito esperado
            // e a arvore tem niveis com nome livre (usuario, data,
            // jogo) — nao descer era perder a captura.
            boolean knownFile = lower.endsWith(".db")
                    || lower.endsWith(".json") || lower.endsWith(".dat")
                    || lower.endsWith(".txt") || lower.endsWith(".xml")
                    || lower.endsWith(".pkg") || lower.endsWith(".trp")
                    || lower.endsWith(".ini") || lower.endsWith(".bin");
            // So desce em pasta/link de verdade: descer em
            // arquivo sem extensao gerava dezenas de erros 550
            // e a lista levava 65 s. O LIST do GoldHEN marca
            // d/l no formato unix, entao nao perde captura.
            boolean maybeDir = e.directory || e.link;
            if (maybeDir && !photo && !video) {
                collectCaptures(ftp, path, found, seenPaths,
                        visitedDirs, stats, depth + 1);
                continue;
            }
            if (!photo && !video) continue;
            synchronized (seenPaths) {
                // Dedupe SO por caminho: nome+tamanho iguais em
                // pastas diferentes sao capturas distintas e o
                // dedupe agressivo comia arquivos reais.
                boolean dup = !seenPaths.add(
                        path.toLowerCase(Locale.US));
                if (dup) {
                    stats[3]++;
                    continue;
                }
            }
            Capture c = new Capture();
            c.remotePath = path;
            c.name = e.name;
            c.size = e.size;
            c.video = video;
            c.dateLabel = e.dateLabel == null ? "" : e.dateLabel;
            c.gameId = captureTitleId(path);
            synchronized (found) {
                found.add(c);
            }
        }
    }

    /** Cache da lista de capturas (caminhos/tamanhos, sem
     *  baixar nada): galeria abre rapido com ele e a releitura
     *  atualiza em segundo plano aplicando na tela. */
    private void loadCapturesCache() {
        capturesCache.clear();
        try {
            File f = new File(getFilesDir(), "captures_cache.tsv");
            if (!f.exists()) return;
            java.io.BufferedReader br = new java.io.BufferedReader(
                    new java.io.FileReader(f));
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\t", -1);
                if (parts.length < 4) continue;
                Capture c = new Capture();
                c.remotePath = parts[0];
                c.name = new File(parts[0]).getName();
                c.size = parseLong(parts[1]);
                c.video = "1".equals(parts[2]);
                c.thumbRemotePath = parts[3];
                if (parts.length > 4) c.dateLabel = parts[4];
                c.gameId = captureTitleId(c.remotePath);
                boolean dup = false;
                for (Capture old : capturesCache) {
                    if (old.remotePath.equalsIgnoreCase(
                            c.remotePath)) { dup = true; break; }
                }
                if (!dup) capturesCache.add(c);
            }
            br.close();
        } catch (Exception ignored) {}
    }

    private void saveCapturesCache() {
        try {
            File f = new File(getFilesDir(), "captures_cache.tsv");
            // Nunca sobrescrever cache bom com lista vazia:
            // leitura parcial/timeout nao apaga o que ja havia.
            if (capturesCache.isEmpty() && f.exists()
                    && f.length() > 0) {
                return;
            }
            FileOutputStream out = new FileOutputStream(f);
            for (Capture c : capturesCache) {
                String line = c.remotePath + "\t" + c.size + "\t"
                        + (c.video ? "1" : "0") + "\t"
                        + c.thumbRemotePath + "\t"
                        + c.dateLabel.replace('\t', ' ') + "\n";
                out.write(line.getBytes(StandardCharsets.UTF_8));
            }
            out.close();
        } catch (Exception ignored) {}
    }


    private File thumbDiskFile(Capture c) {
        File dir = new File(getFilesDir(), "capture_thumbs");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, Integer.toHexString(
                c.remotePath.toLowerCase(Locale.US).hashCode())
                + ".jpg");
    }

    private boolean loadThumbFromDisk(Capture c) {
        if (c.thumb != null) return true;
        File f = thumbDiskFile(c);
        if (!f.exists() || f.length() == 0) return false;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 2;
        c.thumb = BitmapFactory.decodeFile(f.getAbsolutePath(), opts);
        return c.thumb != null;
    }

    /** Cache leve de miniaturas: teto de arquivos, apaga os
     *  mais antigos. Galeria nao guarda pesado no app. */
    private void pruneThumbCache() {
        try {
            File dir = new File(getFilesDir(), "capture_thumbs");
            File[] files = dir.listFiles();
            if (files == null || files.length <= 300) return;
            java.util.Arrays.sort(files,
                    new java.util.Comparator<File>() {
                        @Override public int compare(File a, File b) {
                            return Long.compare(a.lastModified(),
                                    b.lastModified());
                        }
                    });
            for (int i = 0; i < files.length - 300; i++) {
                files[i].delete();
            }
        } catch (Exception ignored) {}
    }

    private void saveThumbToDisk(Capture c, byte[] data) {
        try {
            FileOutputStream out = new FileOutputStream(
                    thumbDiskFile(c));
            out.write(data);
            out.close();
        } catch (Exception ignored) {}
    }

    private volatile boolean thumbsLoading = false;
    private volatile int thumbsLoadedCount = 0;
    private volatile int thumbsFailedCount = 0;
    private volatile int thumbsPendingCount = 0;
    // Celulas visiveis da grade por caminho: miniatura que
    // chega e aplicada direto na ImageView, sem re-renderizar
    // a grade inteira (rolagem/filtro nao travam).
    private final Map<String, ImageView> captureThumbViews =
            new HashMap<>();
    private final Map<String, View> captureThumbPlaceholders =
            new HashMap<>();

    /** Diagnostico de capturas com tempos separados: lista
     *  (varredura) e miniaturas (carregadas/falhas/pendentes). */
    private void updateCapturesDiagText() {
        StringBuilder sb = new StringBuilder();
        if (!capturesListDiagText.isEmpty()) {
            sb.append(capturesListDiagText);
        }
        if (!capturesThumbDiagText.isEmpty()) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(capturesThumbDiagText);
        }
        capturesDiagText = sb.toString().trim();
        if (prefs != null) {
            prefs.edit().putString("captures_diag",
                    capturesDiagText).apply();
        }
        if (capturesDiagView != null) {
            capturesDiagView.setText(capturesDiagText);
        }
    }

    /** Chave de casamento captura<->miniatura: nome sem
     *  extensao, minusculo (a miniatura oficial nem sempre
     *  mora no caminho derivado da captura cheia). */
    private String thumbKey(String name) {
        String n = new File(name).getName().toLowerCase(Locale.US);
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }

    /** Indice real das miniaturas oficiais: varre
     *  /user/av_contents/thumbnails (photo|video) e mapeia
     *  nome-sem-extensao -> caminho. Limitado e somente
     *  leitura; raiz inexistente = indice vazio. */
    private Map<String, List<String>> collectThumbIndex(
            FtpClient ftp) {
        Map<String, List<String>> index = new HashMap<>();
        Set<String> visited = new HashSet<>();
        for (String root : new String[]{
                "/user/av_contents/thumbnails/photo",
                "/user/av_contents/thumbnails/video",
                "/mnt/ext0/user/av_contents/thumbnails/photo",
                "/mnt/ext0/user/av_contents/thumbnails/video"}) {
            collectThumbDir(ftp, root, index, visited, 0,
                    new int[]{0});
        }
        return index;
    }

    private void collectThumbDir(FtpClient ftp, String dir,
                                 Map<String, List<String>> index,
                                 Set<String> visited,
                                 int depth, int[] dirs) {
        if (depth > 8 || dirs[0] >= 400 || index.size() >= 2000) {
            return;
        }
        if (!visited.add(dir.toLowerCase(Locale.US))) return;
        List<FtpClient.Entry> entries;
        try {
            entries = ftp.listEntries(dir);
        } catch (Exception e) {
            return;
        }
        dirs[0]++;
        for (FtpClient.Entry e : entries) {
            String path = dir + "/" + e.name;
            String lower = e.name.toLowerCase(Locale.US);
            boolean image = lower.endsWith(".jpg")
                    || lower.endsWith(".jpeg")
                    || lower.endsWith(".png")
                    || lower.endsWith(".webp")
                    || lower.endsWith(".bmp");
            if (image && !e.directory) {
                String key = thumbKey(e.name);
                List<String> list = index.get(key);
                if (list == null) {
                    list = new ArrayList<>();
                    index.put(key, list);
                }
                if (!list.contains(path)) list.add(path);
            } else if (e.directory || e.link
                    || lower.indexOf('.') < 0) {
                collectThumbDir(ftp, path, index, visited,
                        depth + 1, dirs);
            }
        }
    }

    /** Fontes da miniatura em ordem: oficial indexada,
     *  caminho derivado (variantes de extensao) e, para foto,
     *  a propria captura reduzida localmente. Video sem
     *  miniatura oficial fica com o placeholder de play. */
    private List<String> thumbCandidates(Capture c,
            Map<String, List<String>> index) {
        List<String> out = new ArrayList<>();
        if (index != null) {
            List<String> hits = index.get(thumbKey(c.name));
            if (hits != null && !hits.isEmpty()) {
                String chosen = hits.get(0);
                String id = captureTitleId(c.remotePath);
                if (!id.isEmpty()) {
                    for (String h : hits) {
                        if (h.contains("/" + id + "/")) {
                            chosen = h;
                            break;
                        }
                    }
                }
                out.add(chosen);
            }
        }
        // Sem acerto no indice oficial, NAO tentar o caminho
        // derivado nem variantes de extensao: no console real
        // eles nao existem e cada tentativa e uma ida FTP
        // perdida por item (era o que segurava a galeria).
        // Foto cai direto para a propria captura reduzida.
        if (!c.video && c.size > 0
                && c.size <= 4 * 1024 * 1024) {
            out.add(c.remotePath);
        }
        return out;
    }

    /** Baixa e reduz uma miniatura; grava JPEG reduzido no
     *  cache em disco (nao a foto cheia). */
    private boolean fetchThumb(FtpClient ftp, Capture c,
            Map<String, List<String>> index) {
        if (loadThumbFromDisk(c)) return true;
        for (String source : thumbCandidates(c, index)) {
            try {
                byte[] data = ftp.download(source,
                        4 * 1024 * 1024);
                BitmapFactory.Options bounds =
                        new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(data, 0,
                        data.length, bounds);
                if (bounds.outWidth <= 0) continue;
                int sample = 1;
                while (bounds.outWidth / (sample * 2) >= 320) {
                    sample *= 2;
                }
                BitmapFactory.Options opts =
                        new BitmapFactory.Options();
                opts.inSampleSize = sample;
                Bitmap bmp = BitmapFactory.decodeByteArray(
                        data, 0, data.length, opts);
                if (bmp == null) continue;
                c.thumb = bmp;
                try {
                    ByteArrayOutputStream bos =
                            new ByteArrayOutputStream();
                    bmp.compress(Bitmap.CompressFormat.JPEG, 80,
                            bos);
                    saveThumbToDisk(c, bos.toByteArray());
                } catch (Exception ignored) {}
                return true;
            } catch (Exception ignored) {
                // proxima fonte
            }
        }
        return false;
    }

    /** Miniaturas 100% assincronas DEPOIS da lista aplicada:
     *  baixa prioridade, uma a uma, aplicando direto na
     *  celula da grade conforme chegam. Nao bloqueia lista,
     *  filtro nem rolagem; falha vira placeholder honesto e
     *  segue para a proxima. Pausa enquanto o usuario usa
     *  video/transferencia/instalacao ou a lista esta sendo
     *  varrida de novo. */
    private void loadMissingThumbs() {
        if (thumbsLoading || capturesScanning
                || ip().isEmpty()) return;
        final List<Capture> missing = new ArrayList<>();
        int have = 0;
        int failed = 0;
        for (Capture c : capturesCache) {
            // Nada de decodificar JPEG do disco na thread da UI
            // (era parte da galeria travadinha): quem le o cache
            // de miniaturas e a thread de miniaturas.
            if (c.thumb != null) have++;
            else if (c.thumbFailed) failed++;
            else missing.add(c);
        }
        thumbsLoadedCount = have;
        thumbsFailedCount = failed;
        thumbsPendingCount = missing.size();
        if (missing.isEmpty()) {
            capturesThumbDiagText = "miniaturas: " + have
                    + " carregada(s) \u00b7 " + failed
                    + " falha(s) \u00b7 0 pendente(s)";
            updateCapturesDiagText();
            refreshCapturesStatus();
            return;
        }
        thumbsLoading = true;
        final int generation = capturesGeneration;
        final int total = capturesCache.size();
        final String ip = ip();
        refreshCapturesStatus();
        safeExecute(thumbsExecutor, new Runnable() {
            @Override public void run() {
                long thumbStart = System.currentTimeMillis();
                int done = 0;
                int fails = 0;
                int indexed = 0;
                pruneThumbCache();
                FtpClient ftp = new FtpClient(MainActivity.this,
                        ip, 2121);
                try {
                    // Disco primeiro, sem FTP: miniatura em cache
                    // aparece sem esperar conexao/indice nenhum.
                    List<Capture> netMissing = new ArrayList<>();
                    for (final Capture c : missing) {
                        if (generation != capturesGeneration) break;
                        if (loadThumbFromDisk(c)) {
                            done++;
                            thumbsLoadedCount++;
                            thumbsPendingCount = Math.max(0,
                                    missing.size() - done - fails);
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    applyThumbToCell(c);
                                    refreshCapturesStatus();
                                }
                            });
                        } else {
                            netMissing.add(c);
                        }
                    }
                    if (netMissing.isEmpty()) {
                        // Tudo veio do disco: nem conecta.
                        ftp = null;
                    } else {
                    waitThumbsIdle();
                    ftp.connect();
                    Map<String, List<String>> index =
                            collectThumbIndex(ftp);
                    indexed = index.size();
                    for (final Capture c : netMissing) {
                        if (generation != capturesGeneration) break;
                        // Pausar SEGURANDO a conexao ocupava 1
                        // das 2 vagas do FTP e o video/download
                        // do usuario esperava atras: solta antes
                        // de esperar e reconecta depois.
                        if (videoStreamActive
                                || captureTransferActive
                                || installTransferActive
                                || speedRunning
                                || capturesScanning) {
                            ftp.close();
                            waitThumbsIdle();
                            ftp = new FtpClient(
                                    MainActivity.this, ip, 2121);
                            ftp.connect();
                        }
                        if (!connected
                                || generation != capturesGeneration) {
                            break;
                        }
                        boolean ok = loadThumbFromDisk(c)
                                || fetchThumb(ftp, c, index);
                        if (!ok) {
                            // Falha pode ser conexao saturada/morta:
                            // respiro, reconecta e tenta de novo
                            // antes de marcar falha.
                            try { Thread.sleep(600); }
                            catch (InterruptedException ignored) {}
                            ftp.close();
                            ftp = new FtpClient(MainActivity.this,
                                    ip, 2121);
                            try {
                                ftp.connect();
                                ok = fetchThumb(ftp, c, index);
                            } catch (Exception ignored) {}
                        }
                        if (ok) {
                            done++;
                            thumbsLoadedCount++;
                        } else {
                            fails++;
                            thumbsFailedCount++;
                            c.thumbFailed = true;
                        }
                        thumbsPendingCount = Math.max(0,
                                missing.size() - done - fails);
                        final boolean okFinal = ok;
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (okFinal) {
                                    applyThumbToCell(c);
                                }
                                refreshCapturesStatus();
                            }
                        });
                        if ((done + fails) % 8 == 0) {
                            updateThumbDiag(indexed, thumbStart,
                                    false);
                        }
                        // Baixa prioridade de verdade: respiro
                        // entre itens para a UI/rolagem.
                        try { Thread.sleep(40); }
                        catch (InterruptedException e) { break; }
                    }
                    }
                } catch (Exception ignored) {
                } finally {
                    if (ftp != null) ftp.close();
                    thumbsLoading = false;
                    if (generation == capturesGeneration) {
                        thumbsPendingCount = Math.max(0,
                                total - thumbsLoadedCount
                                        - thumbsFailedCount);
                        updateThumbDiag(indexed, thumbStart, true);
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        refreshCapturesStatus();
                        // Lista trocou no meio: recomeca para a
                        // lista nova (a antiga foi abandonada).
                        if (generation != capturesGeneration) {
                            loadMissingThumbs();
                        }
                    }
                });
            }
        });
    }

    private void waitThumbsIdle() {
        long deadline = System.currentTimeMillis() + 60000;
        while (connected && (videoStreamActive
                || captureTransferActive || installTransferActive
                || speedRunning || capturesScanning)) {
            if (System.currentTimeMillis() > deadline) return;
            try { Thread.sleep(700); }
            catch (InterruptedException e) { return; }
        }
    }

    private void updateThumbDiag(final int indexed,
                                 final long thumbStart,
                                 final boolean finished) {
        final String note = "miniaturas: " + thumbsLoadedCount
                + " carregada(s) \u00b7 " + thumbsFailedCount
                + " falha(s) \u00b7 " + thumbsPendingCount
                + " pendente(s) \u00b7 oficiais indexadas: "
                + indexed + " \u00b7 tempo: "
                + String.format(Locale.US, "%.1f",
                        (System.currentTimeMillis() - thumbStart)
                                / 1000.0)
                + " s" + (finished ? "" : " (em andamento)");
        runOnUiThread(new Runnable() {
            @Override public void run() {
                capturesThumbDiagText = note;
                updateCapturesDiagText();
            }
        });
    }

    /** Aplica a miniatura direto na celula visivel, sem
     *  re-renderizar a grade. */
    private void applyThumbToCell(Capture c) {
        String key = c.remotePath.toLowerCase(Locale.US);
        ImageView view = captureThumbViews.get(key);
        if (view != null && c.thumb != null) {
            view.setImageBitmap(c.thumb);
        }
        View placeholder = captureThumbPlaceholders.get(key);
        if (placeholder != null && c.thumb != null) {
            placeholder.setVisibility(View.GONE);
        }
    }

    /** Status da galeria com contagem unica: titulo = total
     *  aplicado; status so diz o que esta acontecendo. */
    private void refreshCapturesStatus() {
        if (android.os.Looper.myLooper()
                != android.os.Looper.getMainLooper()) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    refreshCapturesStatus();
                }
            });
            return;
        }
        if (capturesCountView != null) {
            capturesCountView.setText(getString(
                    R.string.captures_found, capturesCache.size()));
        }
        boolean busy = capturesScanning || thumbsLoading;
        if (capturesProgressView != null) {
            capturesProgressView.setVisibility(
                    busy ? View.VISIBLE : View.GONE);
            if (thumbsLoading && !capturesCache.isEmpty()) {
                capturesProgressView.setIndeterminate(false);
                capturesProgressView.setMax(capturesCache.size());
                capturesProgressView.setProgress(
                        thumbsLoadedCount + thumbsFailedCount);
            } else {
                capturesProgressView.setIndeterminate(true);
            }
        }
        if (capturesStatusView != null) {
            capturesStatusView.setTextColor(MUTED);
            if (capturesScanning) {
                capturesStatusView.setVisibility(View.VISIBLE);
                capturesStatusView.setText(
                        !capturesStageText.isEmpty()
                                ? capturesStageText
                                : getString(capturesCache.isEmpty()
                                        ? R.string.captures_scanning
                                        : R.string.captures_refreshing,
                                        capturesCache.size()));
            } else if (thumbsLoading) {
                capturesStatusView.setVisibility(View.VISIBLE);
                capturesStatusView.setText(getString(
                        R.string.captures_loading_thumbs,
                        thumbsLoadedCount + thumbsFailedCount,
                        capturesCache.size()));
            } else if (!capturesLastError.isEmpty()) {
                // Erro visivel + retry (botao Atualizar abaixo),
                // nunca spinner eterno sem explicacao.
                capturesStatusView.setVisibility(View.VISIBLE);
                capturesStatusView.setTextColor(RED);
                capturesStatusView.setText(getString(
                        R.string.captures_error_retry,
                        capturesLastError));
            } else if (capturesCache.isEmpty()) {
                capturesStatusView.setVisibility(View.VISIBLE);
                capturesStatusView.setText(
                        getString(R.string.captures_none, ""));
            } else {
                capturesStatusView.setVisibility(View.GONE);
                capturesStatusView.setText("");
            }
        }
        if (capturesRefreshBtn != null) {
            capturesRefreshBtn.setEnabled(!capturesScanning);
        }
    }

    private volatile Map<String, String> captureNameMap;
    private volatile boolean captureNameMapBuilding = false;

    private void buildCaptureNameMapAsync() {
        if (captureNameMapBuilding) return;
        captureNameMapBuilding = true;
        safeExecute(thumbsExecutor, new Runnable() {
            @Override public void run() {
                Map<String, String> map = new HashMap<>();
                try {
                    File db = new File(getCacheDir(), "app.db");
                    if (db.exists()) {
                        Map<String, AppDbReader.Meta> meta =
                                AppDbReader.read(db, null);
                        for (Map.Entry<String, AppDbReader.Meta> e
                                : meta.entrySet()) {
                            if (!e.getValue().name.isEmpty()) {
                                map.put(e.getKey(),
                                        e.getValue().name);
                            }
                        }
                    }
                } catch (Exception ignored) {}
                captureNameMap = map;
                captureNameMapBuilding = false;
                if (capturesDialogOpen) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            applyCapturesToDialog();
                        }
                    });
                }
            }
        });
    }

    /** Nomes por title ID: biblioteca instalada + app.db em
     *  cache (56 titulos, inclui desinstalados) + trofeus. */
    private String captureNameById(String id) {
        if (id == null || id.isEmpty()) return "";
        for (GameTitle g : allGames) {
            if (g.id.equals(id) && !g.name.isEmpty()) return g.name;
        }
        for (TrophyData.TrophySet set : trophySets) {
            if (id.equals(set.titleId) && !set.name.isEmpty()) {
                return set.name;
            }
        }
        // app.db (SQLite) NUNCA na thread da UI: era parte do
        // travamento ao abrir Capturas. Mapa e montado em
        // segundo plano uma vez; ate la vale biblioteca/
        // trofeus/prefixo do arquivo, e a grade reaplica
        // quando o mapa ficar pronto.
        if (captureNameMap == null) {
            buildCaptureNameMapAsync();
            return "";
        }
        String n = captureNameMap.get(id);
        return n == null ? "" : n;
    }

    private void showCapturesDialog() {
        // Abertura unica: toque repetido enquanto a galeria
        // monta (ou ja aberta) nao empilha outra tela. A
        // montagem pesada roda no frame seguinte, depois que
        // o botao ja mostrou o estado carregando.
        if (capturesOpening) return;
        if (capturesDialog != null && capturesDialog.isShowing()) {
            applyCapturesToDialog();
            return;
        }
        capturesOpening = true;
        payloadHandler.post(new Runnable() {
            @Override public void run() {
                try {
                    showCapturesDialogNow();
                } finally {
                    capturesOpening = false;
                }
            }
        });
    }

    private void showCapturesDialogNow() {
        capturesDialogOpen = true;
        if (capturesCache.isEmpty()) loadCapturesCache();
        if (capturesDialog != null && capturesDialog.isShowing()) {
            applyCapturesToDialog();
            return;
        }
        LinearLayout box = column();
        capturesCountView = text(getString(R.string.captures_found,
                capturesCache.size()), 14, TEXT, true);
        box.addView(capturesCountView);
        capturesStatusView = text("", 13, MUTED, false);
        capturesStatusView.setPadding(0, dp(6), 0, 0);
        box.addView(capturesStatusView);
        capturesProgressView = progressBar(0);
        capturesProgressView.setVisibility(View.GONE);
        box.addView(capturesProgressView);
        // Marca discreta: padrao ligada ao compartilhar,
        // desligada ao baixar (original preservado).
        final CheckBox wmShare = new CheckBox(this);
        wmShare.setText(getString(R.string.watermark_share));
        wmShare.setTextColor(TEXT);
        wmShare.setChecked(prefs.getBoolean(
                "watermark_share", true));
        wmShare.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        prefs.edit().putBoolean(
                                "watermark_share", checked).apply();
                    }
                });
        box.addView(wmShare);
        final CheckBox wmDownload = new CheckBox(this);
        wmDownload.setText(getString(R.string.watermark_download));
        wmDownload.setTextColor(TEXT);
        wmDownload.setChecked(prefs.getBoolean(
                "watermark_download", false));
        wmDownload.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        prefs.edit().putBoolean(
                                "watermark_download", checked)
                                .apply();
                    }
                });
        box.addView(wmDownload);

        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        filterRow.setPadding(0, dp(8), 0, 0);
        final List<Button> filterButtons = new ArrayList<>();
        String[] labels = {getString(R.string.captures_filter_all),
                getString(R.string.captures_filter_photos),
                getString(R.string.captures_filter_videos)};
        capturesGridHost = column();
        for (int i = 0; i < labels.length; i++) {
            final int mode = i;
            Button b = ghostButton(labels[i]);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    capturesFilter = mode;
                    for (int j = 0; j < filterButtons.size(); j++) {
                        Button fb = filterButtons.get(j);
                        boolean active = j == mode;
                        fb.setTextColor(active ? Color.WHITE : TEXT);
                        fb.setTypeface(active ? Typeface.DEFAULT_BOLD
                                : Typeface.DEFAULT);
                        GradientDrawable bg = new GradientDrawable();
                        bg.setColor(active ? ACCENT_DARK : GLASS);
                        bg.setCornerRadius(dp(BUTTON_RADIUS));
                        if (!active) bg.setStroke(dp(1), GLASS_BORDER);
                        fb.setBackground(bg);
                    }
                    rebuildCaptureGameChips();
                    renderCaptureGrid(capturesGridHost,
                            capturesCache, capturesFilter);
                }
            });
            filterButtons.add(b);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(12);
            filterRow.addView(b, lp);
        }
        box.addView(filterRow);
        capturesDeleteBtn = ghostButton(
                getString(R.string.captures_select_hint));
        capturesDeleteBtn.setTextColor(RED);
        capturesDeleteBtn.setVisibility(View.GONE);
        capturesDeleteBtn.setOnClickListener(
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        confirmDeleteSelectedCaptures();
                    }
                });
        box.addView(capturesDeleteBtn);
        capturesGameRow = new LinearLayout(this);
        capturesGameRow.setOrientation(LinearLayout.HORIZONTAL);
        capturesGameRow.setPadding(0, dp(8), 0, 0);
        android.widget.HorizontalScrollView gameScroll =
                new android.widget.HorizontalScrollView(this);
        gameScroll.setHorizontalScrollBarEnabled(false);
        gameScroll.addView(capturesGameRow);
        box.addView(gameScroll);
        box.addView(capturesGridHost);

        capturesRefreshBtn = primaryButton(
                getString(R.string.captures_refresh));
        capturesRefreshBtn.setOnClickListener(
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        scanCaptures();
                    }
                });
        box.addView(capturesRefreshBtn);
        // Detalhes tecnicos centralizados: UM botao recolhe o
        // diagnostico inteiro (texto + copiar), sem parede de
        // texto espalhada na galeria.
        LinearLayout diagBox = column();
        Button copyDiag = ghostButton(
                getString(R.string.captures_copy_diag));
        copyDiag.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager clipboard = (ClipboardManager)
                        getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText(
                            getString(R.string.captures_diag_title),
                            capturesDiagText));
                    toast(getString(R.string.diag_copied));
                }
            }
        });
        diagBox.addView(copyDiag);
        capturesDiagView = text(capturesDiagText, 11, MUTED, false);
        capturesDiagView.setTextIsSelectable(true);
        capturesDiagView.setPadding(dp(4), dp(10), dp(4), dp(4));
        diagBox.addView(capturesDiagView);
        diagBox.setVisibility(View.GONE);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.addView(box);
        capturesDialog = themedDialog(
                getString(R.string.captures_library_title), scroll,
                new String[]{getString(R.string.close)},
                new Runnable[]{null});
        capturesDialog.setOnDismissListener(
                new android.content.DialogInterface
                        .OnDismissListener() {
                    @Override public void onDismiss(
                            android.content.DialogInterface d) {
                        capturesDialog = null;
                        capturesDialogOpen = false;
                    }
                });
        filterButtons.get(capturesFilter).performClick();
        // Sem applyCapturesToDialog aqui: o clique do filtro
        // ja montou chips e grade; aplicar de novo montava
        // tudo duas vezes na abertura.
        refreshCapturesStatus();
        // Nada pesado na abertura: miniaturas e (se o cache
        // estiver velho) varredura comecam depois que a tela
        // ja apareceu, em segundo plano com progresso visivel.
        // Cache fresco nao revarre ao abrir (regra do Pedro);
        // atualizar e manual pelo botao.
        box.post(new Runnable() {
            @Override public void run() {
                loadMissingThumbs();
                if (!capturesScanning
                        && (capturesCache.isEmpty()
                                || !cacheFresh(
                                        "captures_reading_at_ms"))) {
                    scanCapturesInternal(false);
                }
            }
        });
    }

    /** Aplica o resultado (cache ou leitura nova) na galeria
     *  aberta, sem precisar sair e voltar. */
    private void applyCapturesToDialog() {
        refreshCapturesStatus();
        if (capturesDiagView != null) {
            capturesDiagView.setText(capturesDiagText);
        }
        rebuildCaptureGameChips();
        if (capturesGridHost != null) {
            renderCaptureGrid(capturesGridHost, capturesCache,
                    capturesFilter);
        }
    }

    /** Nome do jogo: biblioteca pelo title ID do caminho; senao
     *  o prefixo do nome do arquivo (ex.: "Mortal Kombat XL" em
     *  "Mortal Kombat XL_20261127105818.jpg"); senao o ID. */
    private String captureGameName(Capture c) {
        String id = captureTitleId(c.remotePath);
        if (id.isEmpty() && c.gameId != null
                && !c.gameId.startsWith("NPXS")) {
            id = c.gameId;
        }
        String byId = captureNameById(id);
        if (!byId.isEmpty()) return byId;
        // Prefixo do arquivo antes do timestamp:
        // "Mortal Kombat XL_20261127105818.jpg" -> Mortal Kombat XL
        String base = c.name;
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        String prefix = "";
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(.+?)[_ -]20\\d{6}[_-]?\\d{6}.*$")
                .matcher(base);
        if (m.matches()) prefix = m.group(1).trim();
        String prefixNorm = normalizeGameName(prefix);
        if (prefixNorm.length() > 2
                && !prefixNorm.startsWith("npxs")
                && !prefixNorm.equals("screenshot")
                && !prefixNorm.equals("share")
                && !prefixNorm.equals("videoclip")
                && !prefixNorm.equals("recording")) {
            if (prefix.matches("[A-Z]{4}[0-9]{5}")) {
                return getString(R.string.capture_game_unknown);
            }
            // Casa com a biblioteca pelo nome normalizado.
            for (GameTitle g : allGames) {
                String gn = normalizeGameName(g.name);
                if (!gn.isEmpty() && (gn.equals(prefixNorm)
                        || gn.startsWith(prefixNorm)
                        || prefixNorm.startsWith(gn))) {
                    return g.name;
                }
            }
            return prefix;
        }
        // Pasta do caminho com nome de jogo da biblioteca.
        for (String part : c.remotePath.split("/")) {
            String pn = normalizeGameName(part);
            if (pn.length() < 3) continue;
            for (GameTitle g : allGames) {
                if (normalizeGameName(g.name).equals(pn)) {
                    return g.name;
                }
            }
        }
        if (!id.isEmpty()) {
            // Codigo cru so no detalhe; na grade/chip, nome
            // limpo (nada de CUSA cortado com rotulo).
            return getString(R.string.capture_game_unknown);
        }
        // So o shell do sistema no caminho: nunca NPXS20001.
        if (c.remotePath.contains("NPXS")) {
            return getString(R.string.capture_system);
        }
        String clean = base.replace('_', ' ').trim();
        return clean.isEmpty()
                ? getString(R.string.capture_game_unknown) : clean;
    }

    /** Data/hora: timestamp do nome; senao data FTP do arquivo. */
    private String captureDateLabel(Capture c) {
        String ts = captureTimestamp(c.name);
        if (ts.length() == 14) {
            return ts.substring(6, 8) + "/" + ts.substring(4, 6)
                    + "/" + ts.substring(0, 4) + " "
                    + ts.substring(8, 10) + ":"
                    + ts.substring(10, 12);
        }
        return c.dateLabel == null ? "" : c.dateLabel;
    }

    private boolean captureIsTrophy(Capture c) {
        String p = (c.remotePath + " " + c.name)
                .toLowerCase(Locale.US);
        return p.contains("trophy") || p.contains("trofeu");
    }

    private String captureMetaLine(Capture c) {
        StringBuilder sb = new StringBuilder();
        String date = captureDateLabel(c);
        if (!date.isEmpty()) sb.append(date);
        if (c.size > 0) {
            if (sb.length() > 0) sb.append(" \u00b7 ");
            sb.append(mb(c.size));
        }
        if (captureIsTrophy(c)) {
            if (sb.length() > 0) sb.append(" \u00b7 ");
            sb.append(getString(R.string.capture_trophy));
        }
        return sb.toString();
    }

    private String capturesGameFilter = "";
    private LinearLayout capturesGameRow;

    /** Chave do filtro por jogo: nome resolvido, ou o title
     *  ID para desconhecidos (rotulo limpo, grupos separados). */
    private String captureGameFilterKey(Capture c) {
        String name = captureGameName(c);
        if (name.equals(getString(
                R.string.capture_game_unknown))) {
            String id = captureTitleId(c.remotePath);
            if (!id.isEmpty()) return "id:" + id;
        }
        return name;
    }

    /** Chips por jogo (com contagem), rolagem horizontal. */
    private void rebuildCaptureGameChips() {
        if (capturesGameRow == null) return;
        capturesGameRow.removeAllViews();
        java.util.TreeMap<String, Integer> counts =
                new java.util.TreeMap<>();
        Map<String, String> labels = new HashMap<>();
        int subset = 0;
        for (Capture c : capturesCache) {
            if (capturesFilter == 1 && c.video) continue;
            if (capturesFilter == 2 && !c.video) continue;
            subset++;
            String key = captureGameFilterKey(c);
            labels.put(key, captureGameName(c));
            Integer n = counts.get(key);
            counts.put(key, n == null ? 1 : n + 1);
        }
        List<String> games = new ArrayList<>();
        games.add("");
        games.addAll(counts.keySet());
        if (!capturesGameFilter.isEmpty()
                && !counts.containsKey(capturesGameFilter)) {
            capturesGameFilter = "";
        }
        for (final String game : games) {
            String label = game.isEmpty()
                    ? getString(R.string.captures_all_games,
                            subset)
                    : labels.get(game) + " (" + counts.get(game)
                            + ")";
            Button chip = ghostButton(label);
            boolean active = game.equals(capturesGameFilter);
            chip.setTextColor(active ? Color.WHITE : TEXT);
            chip.setTypeface(active ? Typeface.DEFAULT_BOLD
                    : Typeface.DEFAULT);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(active ? ACCENT_DARK : GLASS);
            bg.setCornerRadius(dp(999));
            if (!active) bg.setStroke(dp(1), GLASS_BORDER);
            chip.setBackground(bg);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    capturesGameFilter = game;
                    rebuildCaptureGameChips();
                    if (capturesGridHost != null) {
                        renderCaptureGrid(capturesGridHost,
                                capturesCache, capturesFilter);
                    }
                }
            });
            LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            capturesGameRow.addView(chip, lp);
        }
    }

    private void renderCaptureGrid(LinearLayout host,
                                   List<Capture> captures, int filter) {
        host.removeAllViews();
        captureThumbViews.clear();
        captureThumbPlaceholders.clear();
        List<Capture> visible = new ArrayList<>();
        for (Capture c : captures) {
            if (filter == 1 && c.video) continue;
            if (filter == 2 && !c.video) continue;
            if (!capturesGameFilter.isEmpty()
                    && !capturesGameFilter.equals(
                            captureGameFilterKey(c))) continue;
            visible.add(c);
        }
        final int cols = 3;
        final int renderGen = ++capturesRenderGeneration;
        final List<Capture> visibleFinal = visible;
        final LinearLayout hostFinal = host;
        // Grade em lotes: montar 90 celulas de uma vez na
        // thread da UI travava a abertura/rolagem. Lotes de
        // 4 fileiras por frame, abandonando se a lista trocar.
        final int[] nextRow = {0};
        final Runnable[] chunk = new Runnable[1];
        chunk[0] = new Runnable() {
            @Override public void run() {
                if (renderGen != capturesRenderGeneration) return;
                int end = Math.min(visibleFinal.size(),
                        nextRow[0] + cols * 2);
                for (int i = nextRow[0]; i < end; i += cols) {
                    hostFinal.addView(buildCaptureRow(
                            visibleFinal, i, cols));
                }
                nextRow[0] = end;
                if (end < visibleFinal.size()) {
                    hostFinal.postDelayed(chunk[0], 16);
                }
            }
        };
        chunk[0].run();
    }

    private LinearLayout buildCaptureRow(List<Capture> visible,
                                         int i, int cols) {
        {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(12), 0, 0);
            for (int col = 0; col < cols; col++) {
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams(0,
                                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (col > 0) lp.leftMargin = dp(12);
                if (i + col >= visible.size()) {
                    row.addView(new View(this), lp);
                    continue;
                }
                final Capture c = visible.get(i + col);
                LinearLayout cell = column();
                FrameLayout frame = new FrameLayout(this);
                ImageView thumb = new ImageView(this);
                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                GradientDrawable ph = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{PLACEHOLDER, BG_BOTTOM});
                ph.setCornerRadius(dp(themePs4 ? 2 : 12));
                ph.setStroke(dp(1), GLASS_BORDER);
                thumb.setBackground(ph);
                // Sem clipToOutline: no aparelho do Pedro ele
                // escondia a imagem (mesmo sintoma do avatar).
                // Sem decodificar do disco aqui (thread da UI):
                // miniatura de cache chega pela thread de
                // miniaturas e aplica direto na celula.
                if (c.thumb != null) thumb.setImageBitmap(c.thumb);
                frame.addView(thumb, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(92)));
                String cellKey = c.remotePath
                        .toLowerCase(Locale.US);
                captureThumbViews.put(cellKey, thumb);
                if (c.thumb == null && !c.video) {
                    // Placeholder honesto enquanto a miniatura
                    // nao chega (ou se ela falhar).
                    TextView phLabel = text("\u2026", 22, MUTED,
                            true);
                    phLabel.setGravity(Gravity.CENTER);
                    frame.addView(phLabel,
                            new FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams
                                            .MATCH_PARENT,
                                    ViewGroup.LayoutParams
                                            .MATCH_PARENT));
                    captureThumbPlaceholders.put(cellKey, phLabel);
                }
                if (c.video) {
                    TextView play = text("▶", 30, Color.WHITE, true);
                    play.setGravity(Gravity.CENTER);
                    play.setShadowLayer(8f, 0f, 1f, Color.BLACK);
                    frame.addView(play, new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT));
                    if (c.size > 0) {
                        TextView sizeTag = text(mb(c.size), 10,
                                Color.WHITE, true);
                        GradientDrawable tagBg = new GradientDrawable();
                        tagBg.setColor(Color.argb(190, 0, 0, 0));
                        tagBg.setCornerRadius(dp(999));
                        sizeTag.setBackground(tagBg);
                        sizeTag.setPadding(dp(7), dp(2), dp(7), dp(2));
                        FrameLayout.LayoutParams sp =
                                new FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT,
                                        ViewGroup.LayoutParams.WRAP_CONTENT);
                        sp.gravity = Gravity.BOTTOM | Gravity.START;
                        sp.leftMargin = dp(6);
                        sp.bottomMargin = dp(6);
                        frame.addView(sizeTag, sp);
                    }
                }
                cell.addView(frame);
                TextView label = text(captureGameName(c),
                        11, TEXT, true);
                label.setMaxLines(1);
                label.setEllipsize(TextUtils.TruncateAt.END);
                label.setPadding(0, dp(6), 0, 0);
                cell.addView(label);
                TextView meta = text(captureMetaLine(c),
                        10, MUTED, false);
                meta.setMaxLines(2);
                meta.setEllipsize(TextUtils.TruncateAt.END);
                cell.addView(meta);
                if (selectedCaptures.contains(c.remotePath)) {
                    TextView check = text("✓", 22, Color.WHITE, true);
                    check.setGravity(Gravity.CENTER);
                    GradientDrawable checkBg = new GradientDrawable();
                    checkBg.setShape(GradientDrawable.OVAL);
                    checkBg.setColor(ACCENT_DARK);
                    check.setBackground(checkBg);
                    FrameLayout.LayoutParams cp =
                            new FrameLayout.LayoutParams(dp(30), dp(30));
                    cp.gravity = Gravity.TOP | Gravity.END;
                    cp.topMargin = dp(6);
                    cp.rightMargin = dp(6);
                    frame.addView(check, cp);
                    thumb.setAlpha(0.65f);
                }
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        if (!selectedCaptures.isEmpty()) {
                            toggleCaptureSelection(c);
                        } else {
                            openCapture(c);
                        }
                    }
                });
                cell.setOnLongClickListener(new View.OnLongClickListener() {
                    @Override public boolean onLongClick(View v) {
                        toggleCaptureSelection(c);
                        return true;
                    }
                });
                row.addView(cell, lp);
            }
            return row;
        }
    }

    private void toggleCaptureSelection(Capture c) {
        if (selectedCaptures.contains(c.remotePath)) {
            selectedCaptures.remove(c.remotePath);
        } else {
            selectedCaptures.add(c.remotePath);
        }
        updateCapturesDeleteBtn();
        if (capturesGridHost != null) {
            renderCaptureGrid(capturesGridHost, capturesCache,
                    capturesFilter);
        }
    }

    private void updateCapturesDeleteBtn() {
        if (capturesDeleteBtn == null) return;
        if (selectedCaptures.isEmpty()) {
            capturesDeleteBtn.setVisibility(View.GONE);
            return;
        }
        long total = 0;
        for (Capture c : capturesCache) {
            if (selectedCaptures.contains(c.remotePath)
                    && c.size > 0) total += c.size;
        }
        capturesDeleteBtn.setVisibility(View.VISIBLE);
        capturesDeleteBtn.setText(getString(
                R.string.captures_delete_selected,
                selectedCaptures.size(), mb(total)));
    }

    private void confirmDeleteSelectedCaptures() {
        if (selectedCaptures.isEmpty()) return;
        long total = 0;
        for (Capture c : capturesCache) {
            if (selectedCaptures.contains(c.remotePath)
                    && c.size > 0) total += c.size;
        }
        final long totalBytes = total;
        themedDialog(getString(R.string.captures_delete_title),
                text(getString(R.string.captures_delete_msg,
                        selectedCaptures.size(), mb(totalBytes)),
                        14, TEXT, false),
                new String[]{getString(R.string.cancel),
                        getString(R.string.files_delete)},
                new Runnable[]{null, new Runnable() {
                    @Override public void run() {
                        deleteSelectedCaptures(totalBytes);
                    }
                }});
    }

    private void deleteSelectedCaptures(final long totalBytes) {
        final java.util.List<Capture> targets =
                new java.util.ArrayList<>();
        for (Capture c : capturesCache) {
            if (selectedCaptures.contains(c.remotePath)) {
                targets.add(c);
            }
        }
        selectedCaptures.clear();
        updateCapturesDeleteBtn();
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                int deleted = 0;
                long freed = 0;
                FtpClient ftp = new FtpClient(
                        MainActivity.this, ip(), 2121);
                try {
                    ftp.connect();
                    for (Capture c : targets) {
                        try {
                            int code = ftp.deleteFile(c.remotePath);
                            if (code >= 200 && code < 300) {
                                deleted++;
                                if (c.size > 0) freed += c.size;
                            }
                        } catch (Exception e) {
                            logAction("captures",
                                    "excluir falhou " + c.name
                                            + ": " + shortError(e));
                        }
                    }
                } catch (Exception e) {
                    logAction("captures", "excluir lote falhou: "
                            + shortError(e));
                } finally {
                    ftp.close();
                }
                final int deletedFinal = deleted;
                final long freedFinal = freed;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        java.util.Iterator<Capture> it =
                                capturesCache.iterator();
                        java.util.Set<String> gone =
                                new java.util.HashSet<>();
                        for (Capture c : targets) {
                            gone.add(c.remotePath);
                        }
                        if (deletedFinal == targets.size()) {
                            while (it.hasNext()) {
                                if (gone.contains(
                                        it.next().remotePath)) {
                                    it.remove();
                                }
                            }
                        }
                        if (capturesGridHost != null) {
                            renderCaptureGrid(capturesGridHost,
                                    capturesCache, capturesFilter);
                        }
                        toast(getString(
                                R.string.captures_deleted,
                                deletedFinal, targets.size(),
                                mb(freedFinal)));
                        logAction("captures", "excluidas "
                                + deletedFinal + "/"
                                + targets.size() + " liberado "
                                + mb(freedFinal));
                    }
                });
            }
        });
    }

    private void showCaptureActions(final Capture c) {
        LinearLayout box = column();
        box.addView(text(captureGameName(c), 16, TEXT, true));
        StringBuilder info = new StringBuilder();
        info.append(getString(c.video ? R.string.capture_video
                : R.string.capture_photo));
        String date = captureDateLabel(c);
        if (!date.isEmpty()) info.append("\n").append(date);
        if (c.size > 0) info.append("\n").append(mb(c.size));
        if (c.width > 0 && c.height > 0) {
            info.append("\n").append(c.width).append("x")
                    .append(c.height);
        }
        if (c.video && c.durationMs > 0) {
            long sec = c.durationMs / 1000;
            info.append("\n").append(sec / 60).append(":")
                    .append(String.format(Locale.US, "%02d",
                            sec % 60));
        }
        if (captureIsTrophy(c)) {
            info.append("\n").append(
                    getString(R.string.capture_trophy));
        }
        info.append("\n").append(c.name);
        String detailId = captureTitleId(c.remotePath);
        if (!detailId.isEmpty()) {
            info.append("\n").append(detailId);
        }
        TextView infoView = text(info.toString(), 13, MUTED, false);
        infoView.setPadding(0, dp(6), 0, 0);
        box.addView(infoView);
        final Dialog[] holder = new Dialog[1];
        Button open = primaryButton(getString(R.string.capture_open));
        open.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                openCapture(c);
            }
        });
        box.addView(open);
        Button dl = ghostButton(getString(R.string.capture_download));
        dl.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                downloadCapture(c, false);
            }
        });
        box.addView(dl);
        Button sh = ghostButton(getString(R.string.capture_share));
        sh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                downloadCapture(c, true);
            }
        });
        box.addView(sh);
        holder[0] = themedDialog(captureGameName(c),
                box, new String[]{getString(R.string.cancel)},
                new Runnable[]{null});
    }

    /**
     * Reproduz dentro do app: baixa para o cache local (com progresso)
     * e abre imagem em tela cheia com zoom de pinça, ou vídeo no
     * VideoView nativo com controles (play/pause e barra).
     */
    /** Tela cheia horizontal (video/foto): gira a activity,
     *  dialogo ocupa a tela, sair volta ao retrato. Posicao
     *  do video nao se perde (mesmo player/view). */
    private void setCaptureFullscreen(Dialog dialog, View media,
                                      boolean on) {
        try {
            setRequestedOrientation(on
                    ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    : ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        } catch (Exception ignored) {}
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    on ? ViewGroup.LayoutParams.MATCH_PARENT
                            : ViewGroup.LayoutParams.WRAP_CONTENT);
            if (on) {
                dialog.getWindow().addFlags(
                        android.view.WindowManager.LayoutParams
                                .FLAG_FULLSCREEN);
            } else {
                dialog.getWindow().clearFlags(
                        android.view.WindowManager.LayoutParams
                                .FLAG_FULLSCREEN);
            }
        }
        if (media != null) {
            ViewGroup.LayoutParams lp = media.getLayoutParams();
            if (lp != null) {
                lp.height = on
                        ? ViewGroup.LayoutParams.MATCH_PARENT
                        : dp(220);
                media.setLayoutParams(lp);
            }
        }
    }

    /** Marca discreta "HEN Companion" no canto inferior
     *  direito da foto (copia; original intacto). Video nao
     *  e recodificado — marca so em foto. */
    private File watermarkedCopy(Capture capture, File src) {
        if (capture.video) return src;
        try {
            Bitmap bmp = BitmapFactory.decodeFile(
                    src.getAbsolutePath());
            if (bmp == null) return src;
            Bitmap out = bmp.copy(Bitmap.Config.ARGB_8888, true);
            Canvas canvas = new Canvas(out);
            float textSize = Math.max(18f,
                    out.getWidth() * 0.022f);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(textSize);
            String label = "HEN Companion";
            float tw = paint.measureText(label);
            float pad = textSize * 0.55f;
            float x = out.getWidth() - tw - pad * 2;
            float y = out.getHeight() - pad;
            Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setColor(Color.argb(110, 0, 0, 0));
            canvas.drawRoundRect(new RectF(x - pad,
                    y - textSize - pad * 0.6f,
                    out.getWidth() - pad * 0.6f,
                    out.getHeight() - pad * 0.4f),
                    pad * 0.6f, pad * 0.6f, bgPaint);
            paint.setColor(Color.argb(225, 255, 255, 255));
            canvas.drawText(label, x, y, paint);
            File dir = new File(getCacheDir(), "share");
            if (!dir.exists()) dir.mkdirs();
            String name = src.getName();
            int dot = name.lastIndexOf('.');
            String marked = (dot > 0 ? name.substring(0, dot)
                    : name) + "_hen.jpg";
            File dest = new File(dir, marked);
            FileOutputStream fos = new FileOutputStream(dest);
            out.compress(Bitmap.CompressFormat.JPEG, 92, fos);
            fos.close();
            return dest;
        } catch (Exception e) {
            return src;
        }
    }

    /**
     * Vídeo: reprodução progressiva via servidor HTTP local com
     * Range traduzido para FTP (REST) — toca na hora, sem baixar
     * o arquivo inteiro. Foto: baixa com progresso e verificação
     * de tamanho, depois abre em tela cheia.
     */
    private void openCapture(final Capture capture) {
        if (capture.video) {
            showVideoStream(capture);
            return;
        }
        final String ip = ip();
        LinearLayout box = column();
        final TextView status = text(getString(
                R.string.capture_preparing, capture.name), 14, TEXT, false);
        box.addView(status);
        final ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        bp.topMargin = dp(14);
        box.addView(bar, bp);
        final Dialog progress = themedDialog(
                getString(R.string.capture_photo), box, null, null);
        progress.setCancelable(false);
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String error = null;
                File dest = null;
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                ftp.setPriority(true);
                ftp.setQueueListener("foto", new FtpClient.QueueListener() {
                    @Override public void onQueued(int active) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                status.setText(getString(
                                        R.string.ftp_queue_waiting));
                            }
                        });
                    }
                });
                try {
                    ftp.connect();
                    File dir = new File(getCacheDir(), "captures");
                    if (!dir.exists()) dir.mkdirs();
                    dest = new File(dir, new File(capture.name).getName());
                    if (!dest.exists() || (capture.size > 0
                            && dest.length() != capture.size)) {
                        File part = new File(dir,
                                dest.getName() + ".part");
                        long got = ftp.downloadToFile(capture.remotePath,
                                part, new FtpClient.ProgressListener() {
                                    @Override public void onProgress(
                                            final long sent,
                                            final long total) {
                                        runOnUiThread(new Runnable() {
                                            @Override public void run() {
                                                if (total > 0) {
                                                    int pct = (int) (sent
                                                            * 100 / total);
                                                    bar.setProgress(pct);
                                                    status.setText(getString(
                                                            R.string.capture_downloading_pct,
                                                            capture.name, pct,
                                                            mb(sent),
                                                            mb(total)));
                                                }
                                            }
                                        });
                                    }
                                });
                        if (capture.size > 0 && got != capture.size) {
                            part.delete();
                            throw new java.io.IOException(getString(
                                    R.string.capture_verify_failed,
                                    mb(got), mb(capture.size)));
                        }
                        if (dest.exists()) dest.delete();
                        part.renameTo(dest);
                    }
                } catch (Exception e) {
                    error = friendlyError(e, getString(R.string.ftp_hint));
                } finally {
                    ftp.close();
                }
                final String err = error;
                final File out = dest;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        progress.dismiss();
                        if (err != null || out == null) {
                            toast(getString(R.string.capture_failed,
                                    err == null ? "" : err));
                            return;
                        }
                        showImage(out, capture);
                    }
                });
            }
        });
    }

    /** Vídeo com streaming progressivo do PS4. TextureView +
     *  MediaPlayer com controles PROPRIOS dentro da area do
     *  video: o VideoView+MediaController em dialogo rolavel
     *  dava tela preta (so som) e controles fora do lugar. */
    private void showVideoStream(final Capture capture) {
        final String ip = ip();
        LinearLayout box = column();
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.BLACK);
        final TextureView texture = new TextureView(this);
        frame.addView(texture, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        // Controles sobrepostos na base do video.
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setBackgroundColor(Color.argb(160, 0, 0, 0));
        controls.setPadding(dp(8), dp(4), dp(8), dp(4));
        final Button playBtn = new Button(this);
        playBtn.setText("❚❚");
        playBtn.setTextColor(Color.WHITE);
        playBtn.setBackgroundColor(Color.TRANSPARENT);
        playBtn.setMinWidth(dp(48));
        playBtn.setMinimumWidth(dp(48));
        controls.addView(playBtn, new LinearLayout.LayoutParams(
                dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));
        final SeekBar seek = new SeekBar(this);
        controls.addView(seek, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView timeView = text("0:00", 12, Color.WHITE, false);
        controls.addView(timeView);
        final Button fullBtn = new Button(this);
        fullBtn.setText("⛶");
        fullBtn.setTextColor(Color.WHITE);
        fullBtn.setBackgroundColor(Color.TRANSPARENT);
        fullBtn.setMinWidth(dp(48));
        fullBtn.setMinimumWidth(dp(48));
        fullBtn.setContentDescription(
                getString(R.string.capture_fullscreen));
        controls.addView(fullBtn, new LinearLayout.LayoutParams(
                dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.gravity = Gravity.BOTTOM;
        frame.addView(controls, cp);
        box.addView(frame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220)));
        final TextView status = text(getString(
                R.string.capture_stream_buffering), 13, MUTED, false);
        status.setPadding(0, dp(12), 0, 0);
        box.addView(status);
        TextView hint = text(getString(R.string.capture_streaming),
                12, MUTED, false);
        hint.setPadding(0, dp(6), 0, 0);
        box.addView(hint);
        final ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(6));
        bp.topMargin = dp(10);
        box.addView(bar, bp);

        final VideoStreamServer[] serverHolder =
                new VideoStreamServer[1];
        final Dialog[] holder = new Dialog[1];
        final MediaPlayer player = new MediaPlayer();
        final boolean[] prepared = {false};
        final boolean[] seeking = {false};
        final boolean[] fullscreen = {false};
        final boolean[] wantPlaying = {true};
        final int[] lastPos = {-1};
        final long[] lastAdvanceAt = {System.currentTimeMillis()};
        final int[] recoveries = {0};
        videoStreamActive = true;
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        final Button pauseBtn = ghostButton(
                getString(R.string.capture_pause));
        final Runnable toggle = new Runnable() {
            @Override public void run() {
                if (!prepared[0]) return;
                try {
                    if (player.isPlaying()) {
                        wantPlaying[0] = false;
                        player.pause();
                        playBtn.setText("▶");
                        pauseBtn.setText(getString(
                                R.string.capture_play));
                    } else {
                        wantPlaying[0] = true;
                        lastAdvanceAt[0] =
                                System.currentTimeMillis();
                        player.start();
                        playBtn.setText("❚❚");
                        pauseBtn.setText(getString(
                                R.string.capture_pause));
                    }
                } catch (Exception ignored) {}
            }
        };
        pauseBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggle.run(); }
        });
        playBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggle.run(); }
        });
        Button dlBtn = ghostButton(getString(R.string.capture_download));
        dlBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                downloadCapture(capture, false);
            }
        });
        Button shareBtn = ghostButton(getString(R.string.capture_share));
        shareBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                downloadCapture(capture, true);
            }
        });
        Button[] actionBtns = {pauseBtn, dlBtn, shareBtn};
        for (int i = 0; i < actionBtns.length; i++) {
            // Uma linha so, sem quebrar "Compartilhar".
            actionBtns[i].setMaxLines(1);
            actionBtns[i].setSingleLine(true);
            actionBtns[i].setTextSize(13);
            actionBtns[i].setPadding(dp(6), dp(12), dp(6), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(12);
            actions.addView(actionBtns[i], lp);
        }
        box.addView(actions);

        fullBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                fullscreen[0] = !fullscreen[0];
                boolean on = fullscreen[0];
                status.setVisibility(on ? View.GONE : View.VISIBLE);
                hint.setVisibility(on ? View.GONE : View.VISIBLE);
                bar.setVisibility(on ? View.GONE : View.VISIBLE);
                actions.setVisibility(on ? View.GONE : View.VISIBLE);
                setCaptureFullscreen(holder[0], frame, on);
                fullBtn.setText(on ? "✕" : "⛶");
            }
        });
        holder[0] = themedDialog(captureGameName(capture), box,
                new String[]{getString(R.string.capture_cancel_stream)},
                new Runnable[]{null});
        holder[0].setOnDismissListener(
                new android.content.DialogInterface.OnDismissListener() {
                    public void onDismiss(
                            android.content.DialogInterface d) {
                        videoStreamActive = false;
                        if (fullscreen[0]) {
                            setCaptureFullscreen(null, null, false);
                        }
                        try { player.release(); }
                        catch (Exception ignored) {}
                        if (serverHolder[0] != null) {
                            serverHolder[0].stop();
                        }
                    }
                });

        String lowerName = capture.name.toLowerCase(Locale.US);
        String mime = lowerName.endsWith(".mov")
                ? "video/quicktime"
                : lowerName.endsWith(".webm") ? "video/webm"
                : lowerName.endsWith(".mkv") ? "video/x-matroska"
                : lowerName.endsWith(".ts") ? "video/mp2t"
                : lowerName.endsWith(".avi") ? "video/x-msvideo"
                : lowerName.endsWith(".3gp") ? "video/3gpp"
                : "video/mp4";
        VideoStreamServer server = new VideoStreamServer(this, ip,
                capture.remotePath, capture.size, mime,
                new VideoStreamServer.ProgressListener() {
                    @Override public void onServed(final long furthest,
                                                   final long total) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (total > 0) {
                                    int pct = (int) Math.min(100,
                                            furthest * 100 / total);
                                    bar.setProgress(pct);
                                    status.setText(getString(
                                            R.string.capture_stream_progress,
                                            pct, mb(Math.min(furthest,
                                                    total)), mb(total)));
                                }
                            }
                        });
                    }
                });
        server.setQueueListener(new FtpClient.QueueListener() {
            @Override public void onQueued(int active) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (holder[0] == null
                                || !holder[0].isShowing()) return;
                        if (!fullscreen[0]) {
                            status.setVisibility(View.VISIBLE);
                        }
                        status.setTextColor(MUTED);
                        status.setText(getString(
                                R.string.ftp_queue_waiting));
                    }
                });
            }
        });
        serverHolder[0] = server;
        final String url;
        try {
            url = server.start();
        } catch (Exception e) {
            status.setTextColor(RED);
            status.setText(getString(R.string.capture_stream_failed)
                    + "\n" + shortError(e));
            return;
        }
        // Atualiza seek/tempo enquanto o dialogo estiver aberto.
        final Runnable ticker = new Runnable() {
            @Override public void run() {
                if (holder[0] == null || !holder[0].isShowing()) {
                    return;
                }
                if (prepared[0] && !seeking[0]) {
                    try {
                        int dur = player.getDuration();
                        int pos = player.getCurrentPosition();
                        if (dur > 0) {
                            seek.setMax(dur);
                            seek.setProgress(pos);
                            timeView.setText(fmtTime(pos) + " / "
                                    + fmtTime(dur));
                        }
                        // Watchdog: travou (posicao nao avanca
                        // tocando) -> recupera sozinho com novo
                        // Range a partir da posicao, sem exigir
                        // seek manual do usuario (bug real:
                        // parava em 1s e so voltava mexendo).
                        long now = System.currentTimeMillis();
                        if (pos != lastPos[0]) {
                            lastPos[0] = pos;
                            lastAdvanceAt[0] = now;
                        } else if (wantPlaying[0]
                                && dur > 0 && pos < dur - 1500
                                && now - lastAdvanceAt[0] > 3500
                                && recoveries[0] < 12) {
                            recoveries[0]++;
                            lastAdvanceAt[0] = now;
                            if (!fullscreen[0]) {
                                status.setVisibility(View.VISIBLE);
                            }
                            status.setTextColor(MUTED);
                            status.setText(getString(
                                    R.string.capture_stream_recovering));
                            try {
                                player.seekTo(Math.max(0, pos));
                                player.start();
                            } catch (Exception ignored) {}
                        }
                    } catch (Exception ignored) {}
                }
                texture.postDelayed(this, 500);
            }
        };
        seek.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb,
                    int progress, boolean fromUser) {
                if (fromUser) {
                    timeView.setText(fmtTime(progress));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {
                seeking[0] = true;
            }
            @Override public void onStopTrackingTouch(SeekBar sb) {
                seeking[0] = false;
                if (prepared[0]) {
                    try { player.seekTo(sb.getProgress()); }
                    catch (Exception ignored) {}
                }
            }
        });
        player.setOnPreparedListener(
                new MediaPlayer.OnPreparedListener() {
            @Override public void onPrepared(MediaPlayer mp) {
                prepared[0] = true;
                capture.durationMs = mp.getDuration();
                capture.width = mp.getVideoWidth();
                capture.height = mp.getVideoHeight();
                long sec = capture.durationMs / 1000;
                status.setText(captureGameName(capture)
                        + " · " + captureMetaLine(capture)
                        + (sec > 0 ? " · " + sec / 60 + ":"
                                + String.format(Locale.US, "%02d",
                                        sec % 60) : "")
                        + (capture.width > 0
                                ? " · " + capture.width + "x"
                                        + capture.height : ""));
                mp.start();
                playBtn.setText("❚❚");
            }
        });
        player.setOnCompletionListener(
                new MediaPlayer.OnCompletionListener() {
            @Override public void onCompletion(MediaPlayer mp) {
                playBtn.setText("▶");
                pauseBtn.setText(getString(R.string.capture_play));
            }
        });
        player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override public boolean onError(MediaPlayer mp, int what,
                    int extra) {
                status.setTextColor(RED);
                status.setText(getString(
                        R.string.capture_stream_failed)
                        + " (" + what + "/" + extra + ")\n"
                        + getString(
                                R.string.capture_codec_unsupported));
                return true;
            }
        });
        player.setOnBufferingUpdateListener(
                new MediaPlayer.OnBufferingUpdateListener() {
            @Override public void onBufferingUpdate(MediaPlayer mp,
                    int percent) {
                seek.setSecondaryProgress(
                        seek.getMax() * percent / 100);
            }
        });
        player.setOnInfoListener(new MediaPlayer.OnInfoListener() {
            @Override public boolean onInfo(MediaPlayer mp,
                                            int what, int extra) {
                if (what == MediaPlayer
                        .MEDIA_INFO_BUFFERING_START) {
                    if (!fullscreen[0]) {
                        status.setVisibility(View.VISIBLE);
                    }
                    status.setTextColor(MUTED);
                    status.setText(getString(
                            R.string.capture_stream_buffering));
                    lastAdvanceAt[0] = System.currentTimeMillis();
                } else if (what == MediaPlayer
                        .MEDIA_INFO_BUFFERING_END) {
                    lastAdvanceAt[0] = System.currentTimeMillis();
                }
                return true;
            }
        });
        texture.setSurfaceTextureListener(
                new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(
                    android.graphics.SurfaceTexture st, int w, int h) {
                try {
                    player.setSurface(new Surface(st));
                    player.setDataSource(url);
                    player.prepareAsync();
                    texture.postDelayed(ticker, 500);
                } catch (Exception e) {
                    status.setTextColor(RED);
                    status.setText(getString(
                            R.string.capture_stream_failed)
                            + "\n" + shortError(e));
                }
            }
            @Override public void onSurfaceTextureSizeChanged(
                    android.graphics.SurfaceTexture st, int w, int h) {}
            @Override public boolean onSurfaceTextureDestroyed(
                    android.graphics.SurfaceTexture st) {
                try { player.setSurface(null); }
                catch (Exception ignored) {}
                return true;
            }
            @Override public void onSurfaceTextureUpdated(
                    android.graphics.SurfaceTexture st) {}
        });
    }

    private String fmtTime(int ms) {
        int sec = Math.max(0, ms / 1000);
        return (sec / 60) + ":" + String.format(Locale.US, "%02d",
                sec % 60);
    }

    private void showImage(final File file, final Capture capture) {
        Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath());
        if (bmp == null) {
            toast(getString(R.string.capture_failed, capture.name));
            return;
        }
        final ImageView iv = new ImageView(this);
        iv.setImageBitmap(bmp);
        iv.setScaleType(ImageView.ScaleType.MATRIX);
        iv.setBackgroundColor(0xFF000000);
        final android.graphics.Matrix matrix = new android.graphics.Matrix();
        final float[] startScale = {0f};
        iv.post(new Runnable() {
            @Override public void run() {
                float scale = Math.min(
                        (float) iv.getWidth() / bmp.getWidth(),
                        (float) iv.getHeight() / bmp.getHeight());
                startScale[0] = scale;
                matrix.setScale(scale, scale);
                matrix.postTranslate(
                        (iv.getWidth() - bmp.getWidth() * scale) / 2f,
                        (iv.getHeight() - bmp.getHeight() * scale) / 2f);
                iv.setImageMatrix(matrix);
            }
        });
        final android.view.ScaleGestureDetector zoom =
                new android.view.ScaleGestureDetector(this,
                new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override public boolean onScale(
                            android.view.ScaleGestureDetector detector) {
                        float factor = detector.getScaleFactor();
                        float[] values = new float[9];
                        matrix.getValues(values);
                        float current = values[android.graphics.Matrix.MSCALE_X];
                        float target = Math.max(startScale[0],
                                Math.min(startScale[0] * 6f, current * factor));
                        float applied = target / current;
                        matrix.postScale(applied, applied,
                                detector.getFocusX(), detector.getFocusY());
                        iv.setImageMatrix(matrix);
                        return true;
                    }
                });
        final float[] lastTouch = new float[2];
        iv.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v,
                                             android.view.MotionEvent event) {
                zoom.onTouchEvent(event);
                if (event.getPointerCount() == 1) {
                    if (event.getAction() == android.view.MotionEvent.ACTION_MOVE) {
                        matrix.postTranslate(event.getX() - lastTouch[0],
                                event.getY() - lastTouch[1]);
                        iv.setImageMatrix(matrix);
                    }
                    lastTouch[0] = event.getX();
                    lastTouch[1] = event.getY();
                }
                return true;
            }
        });
        LinearLayout box = column();
        box.addView(iv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(460)));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button dl = ghostButton(getString(R.string.capture_download));
        dl.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                downloadCapture(capture, false);
            }
        });
        Button sh = ghostButton(getString(R.string.capture_share));
        sh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                downloadCapture(capture, true);
            }
        });
        LinearLayout.LayoutParams lpA = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpA.rightMargin = dp(6);
        actions.addView(dl, lpA);
        LinearLayout.LayoutParams lpB = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpB.leftMargin = dp(6);
        actions.addView(sh, lpB);
        box.addView(actions);
        final Button fullPhoto = ghostButton(
                getString(R.string.capture_fullscreen));
        box.addView(fullPhoto);
        capture.width = bmp.getWidth();
        capture.height = bmp.getHeight();
        TextView caption = text(captureGameName(capture) + " \u00b7 "
                + captureMetaLine(capture) + " \u00b7 "
                + bmp.getWidth() + "x" + bmp.getHeight(),
                12, MUTED, false);
        caption.setPadding(0, dp(8), 0, 0);
        box.addView(caption);
        final Dialog dialog = themedDialog(
                captureGameName(capture), box,
                new String[]{getString(R.string.close)},
                new Runnable[]{null});
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        final boolean[] photoFull = {false};
        final int photoNormalH = dp(460);
        fullPhoto.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                photoFull[0] = !photoFull[0];
                boolean on = photoFull[0];
                actions.setVisibility(on ? View.GONE : View.VISIBLE);
                caption.setVisibility(on ? View.GONE : View.VISIBLE);
                setCaptureFullscreen(dialog, iv, on);
                if (!on) {
                    ViewGroup.LayoutParams lp = iv.getLayoutParams();
                    lp.height = photoNormalH;
                    iv.setLayoutParams(lp);
                }
                fullPhoto.setText(getString(on
                        ? R.string.capture_exit_fullscreen
                        : R.string.capture_fullscreen));
                iv.post(new Runnable() {
                    @Override public void run() {
                        float scale = Math.min(
                                (float) iv.getWidth()
                                        / bmp.getWidth(),
                                (float) iv.getHeight()
                                        / bmp.getHeight());
                        startScale[0] = scale;
                        matrix.setScale(scale, scale);
                        matrix.postTranslate(
                                (iv.getWidth()
                                        - bmp.getWidth() * scale) / 2f,
                                (iv.getHeight()
                                        - bmp.getHeight() * scale)
                                        / 2f);
                        iv.setImageMatrix(matrix);
                    }
                });
            }
        });
        dialog.setOnDismissListener(
                new android.content.DialogInterface
                        .OnDismissListener() {
                    @Override public void onDismiss(
                            android.content.DialogInterface d) {
                        if (photoFull[0]) {
                            setCaptureFullscreen(null, null, false);
                        }
                    }
                });
    }

    // (vídeo agora é progressivo: showVideoStream)

    /** Baixa a captura; share=true abre o menu de compartilhamento. */
    /** Baixa a captura com progresso; share abre o compartilhamento. */
    private void downloadCapture(final Capture capture,
                                 final boolean share) {
        logAction("captures", (share ? "compartilhar " : "baixar ")
                + capture.name);
        captureTransferActive = true;
        final TransferNotifier transfer = new TransferNotifier(
                this, "notify_install", "captures", capture.name);
        transfer.start(getString(
                R.string.transfer_downloading, capture.name));
        final String ip = ip();
        LinearLayout box = column();
        final TextView status = text(getString(
                R.string.capture_downloading, capture.name), 14, TEXT,
                false);
        box.addView(status);
        final ProgressBar bar = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(8));
        bp.topMargin = dp(14);
        box.addView(bar, bp);
        final Dialog progress = themedDialog(capture.name, box, null,
                null);
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String error = null;
                File dest = null;
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                ftp.setPriority(true);
                ftp.setQueueListener("download captura",
                        new FtpClient.QueueListener() {
                    @Override public void onQueued(int active) {
                        transfer.indeterminate(getString(
                                R.string.ftp_queue_waiting));
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                status.setText(getString(
                                        R.string.ftp_queue_waiting));
                            }
                        });
                    }
                });
                try {
                    ftp.connect();
                    File dir = share
                            ? new File(getCacheDir(), "share")
                            : new File(getExternalFilesDir(null),
                                    "captures");
                    if (!dir.exists()) dir.mkdirs();
                    dest = new File(dir, new File(capture.name).getName());
                    File part = new File(dir, dest.getName() + ".part");
                    long got = ftp.downloadToFile(capture.remotePath, part,
                            new FtpClient.ProgressListener() {
                                @Override public void onProgress(
                                        final long sent, final long total) {
                                    transfer.progress(sent, total);
                                    runOnUiThread(new Runnable() {
                                        @Override public void run() {
                                            if (total > 0) {
                                                int pct = (int) (sent * 100
                                                        / total);
                                                bar.setProgress(pct);
                                                status.setText(getString(
                                                        R.string.capture_downloading_pct,
                                                        capture.name, pct,
                                                        mb(sent), mb(total)));
                                            }
                                        }
                                    });
                                }
                            }, capture.size);
                    if (capture.size > 0 && got != capture.size) {
                        part.delete();
                        throw new java.io.IOException(getString(
                                R.string.capture_verify_failed, mb(got),
                                mb(capture.size)));
                    }
                    if (dest.exists()) dest.delete();
                    part.renameTo(dest);
                } catch (Exception e) {
                    error = friendlyError(e, getString(R.string.ftp_hint));
                } finally {
                    ftp.close();
                }
                final String err = error;
                final File out = dest;
                captureTransferActive = false;
                if (err != null || out == null) {
                    transfer.fail(getString(
                            R.string.transfer_download_failed,
                            capture.name, err == null ? "" : err));
                } else {
                    transfer.finish(getString(
                            R.string.transfer_download_done,
                            capture.name));
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        progress.dismiss();
                        if (err != null || out == null) {
                            toast(getString(R.string.capture_failed,
                                    err == null ? "" : err));
                            return;
                        }
                        if (share) {
                            File toShare = prefs.getBoolean(
                                    "watermark_share", true)
                                    ? watermarkedCopy(capture, out)
                                    : out;
                            shareCaptureFile(capture, toShare);
                        } else if (!capture.video && prefs.getBoolean(
                                "watermark_download", false)) {
                            File marked = watermarkedCopy(capture,
                                    out);
                            File destMarked = new File(
                                    out.getParentFile(),
                                    marked.getName());
                            try {
                                FileInputStream in =
                                        new FileInputStream(marked);
                                FileOutputStream fos =
                                        new FileOutputStream(
                                                destMarked);
                                byte[] buf = new byte[65536];
                                int n;
                                while ((n = in.read(buf)) != -1) {
                                    fos.write(buf, 0, n);
                                }
                                in.close();
                                fos.close();
                            } catch (Exception ignored) {
                                destMarked = marked;
                            }
                            toast(getString(
                                    R.string.capture_downloaded,
                                    destMarked.getAbsolutePath()));
                        } else {
                            toast(getString(R.string.capture_downloaded,
                                    out.getAbsolutePath()));
                        }
                    }
                });
            }
        });
    }

    private String captureMime(Capture capture) {
        if (capture.video) return "video/mp4";
        return capture.name.toLowerCase(Locale.US).endsWith(".png")
                ? "image/png" : "image/jpeg";
    }

    private void shareCaptureFile(Capture capture, File out) {
        // Compartilha a partir de cache/share (ShareProvider).
        try {
            File dir = new File(getCacheDir(), "share");
            if (!dir.exists()) dir.mkdirs();
            File target = new File(dir, out.getName());
            if (!target.getAbsolutePath().equals(out.getAbsolutePath())) {
                FileInputStream in = new FileInputStream(out);
                FileOutputStream fos = new FileOutputStream(target);
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) != -1) fos.write(buf, 0, n);
                in.close();
                fos.close();
            }
            Uri uri = Uri.parse(
                    "content://br.com.ps4companion.poc.share/"
                            + Uri.encode(target.getName()));
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType(captureMime(capture));
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send,
                    getString(R.string.capture_share)));
        } catch (Exception e) {
            toast(getString(R.string.capture_failed, shortError(e)));
        }
    }

    // ---------------------------------------------------------- Backup de saves

    private void scanSaves() { scanSaves(null); }

    /**
     * Procura saves nos caminhos conhecidos do PS4:
     *  /user/home/<usuário>/savedata/<TITLE_ID>/...
     *  /user/home/<usuário>/<TITLE_ID>/savedata0/... (e savedata/)
     * O que não existir é ignorado; nada é inventado.
     */
    private void scanSaves(final String onlyTitleId) {
        final String ip = ip();
        if (ip.isEmpty()) {
            toast(getString(R.string.configure_ip_home));
            showPage(0);
            return;
        }
        toast(getString(R.string.saves_scanning));
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                final List<SaveGroup> groups = new ArrayList<>();
                String error = null;
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                try {
                    ftp.connect();
                    List<String> users = new ArrayList<>();
                    for (String u : ftp.listNames("/user/home")) {
                        if (u.matches("[0-9a-fA-F]{8}")) users.add(u);
                    }
                    for (String user : users) {
                        scanSaveRoot(ftp, groups, user,
                                "/user/home/" + user + "/savedata", onlyTitleId, true);
                        // Estrutura alternativa: /user/home/<user>/<TITLE>/savedata0
                        try {
                            for (FtpClient.Entry e : ftp.listEntries("/user/home/" + user)) {
                                if (!e.directory || !e.name.matches("[A-Z]{4}[0-9]{5}")) continue;
                                if (onlyTitleId != null && !onlyTitleId.equals(e.name)) continue;
                                for (String sub : new String[]{"savedata0", "savedata"}) {
                                    SaveGroup g = collectSaveGroup(ftp, user, e.name,
                                            "/user/home/" + user + "/" + e.name + "/" + sub);
                                    if (g != null) groups.add(g);
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                } catch (Exception e) {
                    error = friendlyError(e, getString(R.string.ftp_hint));
                } finally {
                    ftp.close();
                }
                // Remove duplicados se as duas estruturas apontarem
                // para o mesmo save.
                List<SaveGroup> unique = new ArrayList<>();
                Set<String> seen = new HashSet<>();
                for (SaveGroup g : groups) {
                    String key = g.userId + "/" + g.titleId + "/"
                            + g.files.size() + "/" + g.totalBytes;
                    if (seen.add(key)) unique.add(g);
                }
                groups.clear();
                groups.addAll(unique);
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (err != null && listLocalBackups().isEmpty()) {
                            toast(getString(R.string.saves_scan_failed, err));
                        } else {
                            if (err != null) {
                                toast(getString(
                                        R.string.saves_scan_failed, err));
                            }
                            showSaveGroups(groups);
                        }
                    }
                });
            }
        });
    }

    private void scanSaveRoot(FtpClient ftp, List<SaveGroup> groups, String user,
                              String root, String onlyTitleId, boolean titlesAreDirs) {
        try {
            for (FtpClient.Entry e : ftp.listEntries(root)) {
                if (!e.directory || !e.name.matches("[A-Z]{4}[0-9]{5}")) continue;
                if (onlyTitleId != null && !onlyTitleId.equals(e.name)) continue;
                SaveGroup g = collectSaveGroup(ftp, user, e.name, root + "/" + e.name);
                if (g != null) groups.add(g);
            }
        } catch (Exception ignored) {
            // caminho não existe neste console/firmware
        }
    }

    private SaveGroup collectSaveGroup(FtpClient ftp, String user, String titleId,
                                       String root) {
        SaveGroup g = new SaveGroup();
        g.userId = user;
        g.titleId = titleId;
        g.remoteRoot = root;
        try {
            collectFiles(ftp, root, "", g, 0);
        } catch (Exception e) {
            return null;
        }
        return g.files.isEmpty() ? null : g;
    }

    private void collectFiles(FtpClient ftp, String remoteDir, String relative,
                              SaveGroup g, int depth) throws Exception {
        if (depth > 4) return;
        for (FtpClient.Entry e : ftp.listEntries(remoteDir)) {
            String rel = relative.isEmpty() ? e.name : relative + "/" + e.name;
            if (e.directory) {
                collectFiles(ftp, remoteDir + "/" + e.name, rel, g, depth + 1);
            } else {
                long size = Math.max(0, e.size);
                g.files.add(new String[]{remoteDir + "/" + e.name, rel,
                        String.valueOf(size)});
                g.totalBytes += size;
            }
        }
    }

    static class LocalBackup {
        File dir;
        String stamp = "";
        String userId = "";
        String titleId = "";
        String gameName = "";
        String remoteRoot = "";
        int files = 0;
        long bytes = 0;
    }

    private File savesBackupBase() {
        File external = getExternalFilesDir(null);
        return new File(external != null ? external : getFilesDir(),
                "saves-backup");
    }

    private List<LocalBackup> listLocalBackups() {
        List<LocalBackup> out = new ArrayList<>();
        File base = savesBackupBase();
        File[] stamps = base.listFiles();
        if (stamps == null) return out;
        for (File stampDir : stamps) {
            if (!stampDir.isDirectory()) continue;
            File[] users = stampDir.listFiles();
            if (users == null) continue;
            for (File userDir : users) {
                if (!userDir.isDirectory()) continue;
                File[] titles = userDir.listFiles();
                if (titles == null) continue;
                for (File titleDir : titles) {
                    if (!titleDir.isDirectory()) continue;
                    LocalBackup b = new LocalBackup();
                    b.dir = titleDir;
                    b.stamp = stampDir.getName();
                    b.userId = userDir.getName();
                    b.titleId = titleDir.getName();
                    b.gameName = gameNameFor(b.titleId);
                    b.remoteRoot = "/user/home/" + b.userId
                            + "/savedata/" + b.titleId;
                    File meta = new File(titleDir, "hen-backup.meta");
                    if (meta.exists()) {
                        try {
                            String content = new String(readAll(
                                    new FileInputStream(meta)),
                                    StandardCharsets.UTF_8);
                            for (String line : content.split("\n")) {
                                int eq = line.indexOf('=');
                                if (eq <= 0) continue;
                                String k = line.substring(0, eq).trim();
                                String v = line.substring(eq + 1).trim();
                                if (k.equals("remoteRoot")
                                        && !v.isEmpty()) b.remoteRoot = v;
                                if (k.equals("gameName")
                                        && !v.isEmpty()) b.gameName = v;
                                if (k.equals("userId")
                                        && !v.isEmpty()) b.userId = v;
                            }
                        } catch (Exception ignored) {}
                    }
                    long[] totals = dirTotals(titleDir);
                    b.files = (int) totals[0];
                    b.bytes = totals[1];
                    if (b.files > 0) out.add(b);
                }
            }
        }
        Collections.sort(out, new Comparator<LocalBackup>() {
            @Override public int compare(LocalBackup a, LocalBackup b) {
                return b.stamp.compareTo(a.stamp);
            }
        });
        return out;
    }

    private long[] dirTotals(File dir) {
        long files = 0, bytes = 0;
        File[] children = dir.listFiles();
        if (children != null) {
            for (File f : children) {
                if (f.isDirectory()) {
                    long[] sub = dirTotals(f);
                    files += sub[0];
                    bytes += sub[1];
                } else if (!f.getName().equals("hen-backup.meta")) {
                    files++;
                    bytes += f.length();
                }
            }
        }
        return new long[]{files, bytes};
    }

    private String prettyStamp(String stamp) {
        try {
            java.util.Date d = new java.text.SimpleDateFormat(
                    "yyyyMMdd-HHmmss", Locale.US).parse(stamp);
            return new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",
                    Locale.US).format(d);
        } catch (Exception e) {
            return stamp;
        }
    }

    /** Gerenciador: selecionar saves do PS4 + backups do celular. */
    private void showSaveGroups(final List<SaveGroup> groups) {
        LinearLayout box = column();
        final Dialog[] holder = new Dialog[1];
        box.addView(text(getString(R.string.saves_select_hint), 13,
                MUTED, false));

        final List<CheckBox> checks = new ArrayList<>();
        if (groups.isEmpty()) {
            TextView none = text(getString(R.string.saves_none), 13,
                    MUTED, false);
            none.setPadding(0, dp(12), 0, 0);
            box.addView(none);
        }
        for (SaveGroup g : groups) {
            LinearLayout card = glassCard();
            CheckBox check = new CheckBox(this);
            check.setText(gameNameFor(g.titleId) + " (" + g.titleId + ")\n"
                    + getString(R.string.saves_group_info, g.files.size(),
                            mb(g.totalBytes))
                    + " · " + g.userId);
            check.setTextColor(TEXT);
            check.setTextSize(14);
            check.setButtonTintList(
                    android.content.res.ColorStateList.valueOf(ACCENT));
            check.setPadding(dp(6), dp(4), dp(6), dp(4));
            checks.add(check);
            card.addView(check);
            box.addView(card);
        }

        final Button backupBtn = primaryButton(
                getString(R.string.saves_backup_selected, 0));
        final Runnable refreshCount = new Runnable() {
            @Override public void run() {
                int n = 0;
                for (CheckBox c : checks) if (c.isChecked()) n++;
                backupBtn.setText(getString(
                        R.string.saves_backup_selected, n));
            }
        };
        for (CheckBox c : checks) {
            c.setOnCheckedChangeListener(
                    new android.widget.CompoundButton
                            .OnCheckedChangeListener() {
                        @Override public void onCheckedChanged(
                                android.widget.CompoundButton b,
                                boolean checked) {
                            refreshCount.run();
                        }
                    });
        }
        LinearLayout selectRow = new LinearLayout(this);
        selectRow.setOrientation(LinearLayout.HORIZONTAL);
        Button allBtn = ghostButton(getString(R.string.saves_select_all));
        allBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                for (CheckBox c : checks) c.setChecked(true);
                refreshCount.run();
            }
        });
        Button noneBtn = ghostButton(getString(R.string.saves_select_none));
        noneBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                for (CheckBox c : checks) c.setChecked(false);
                refreshCount.run();
            }
        });
        LinearLayout.LayoutParams halfA = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        halfA.rightMargin = dp(6);
        selectRow.addView(allBtn, halfA);
        LinearLayout.LayoutParams halfB = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        halfB.leftMargin = dp(6);
        selectRow.addView(noneBtn, halfB);
        if (!groups.isEmpty()) {
            box.addView(selectRow);
            backupBtn.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    List<SaveGroup> selected = new ArrayList<>();
                    for (int i = 0; i < groups.size(); i++) {
                        if (checks.get(i).isChecked()) {
                            selected.add(groups.get(i));
                        }
                    }
                    if (selected.isEmpty()) {
                        toast(getString(R.string.saves_none_selected));
                        return;
                    }
                    if (holder[0] != null) holder[0].dismiss();
                    backupSaves(selected);
                }
            });
            box.addView(backupBtn);
        }

        TextView localTitle = sectionLabel(
                getString(R.string.saves_local_title));
        box.addView(localTitle);
        List<LocalBackup> locals = listLocalBackups();
        if (locals.isEmpty()) {
            TextView none = text(getString(R.string.saves_local_none),
                    13, MUTED, false);
            none.setPadding(0, dp(10), 0, 0);
            box.addView(none);
        }
        for (final LocalBackup b : locals) {
            LinearLayout card = glassCard();
            TextView title = text(b.gameName + " (" + b.titleId + ")",
                    15, TEXT, true);
            title.setMaxLines(2);
            card.addView(title);
            TextView info = text(getString(R.string.saves_local_info,
                    prettyStamp(b.stamp), b.files, mb(b.bytes))
                    + "\n" + b.userId, 12, MUTED, false);
            info.setPadding(0, dp(4), 0, 0);
            card.addView(info);
            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            Button restore = ghostButton(getString(R.string.saves_restore));
            restore.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    confirmRestoreBackup(b);
                }
            });
            Button delete = ghostButton(
                    getString(R.string.saves_delete_backup));
            delete.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    confirmDeleteBackup(b, holder, groups);
                }
            });
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            rp.rightMargin = dp(6);
            actions.addView(restore, rp);
            LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            dp2.leftMargin = dp(6);
            actions.addView(delete, dp2);
            card.addView(actions);
            box.addView(card);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.addView(box);
        holder[0] = themedDialog(getString(R.string.saves_manage_title),
                scroll, new String[]{getString(R.string.close)},
                new Runnable[]{null});
    }

    private void confirmRestoreBackup(final LocalBackup b) {
        LinearLayout box = column();
        box.addView(text(getString(R.string.saves_restore_msg, b.gameName,
                prettyStamp(b.stamp), b.files, mb(b.bytes), b.userId),
                14, TEXT, false));
        TextView path = text(getString(R.string.saves_restore_path,
                b.remoteRoot), 12, MUTED, false);
        path.setPadding(0, dp(10), 0, 0);
        box.addView(path);
        themedDialog(getString(R.string.saves_restore_title), box,
                new String[]{getString(R.string.saves_restore_confirm),
                        getString(R.string.cancel)},
                new Runnable[]{new Runnable() {
                    @Override public void run() { restoreBackup(b); }
                }, null});
    }

    /** Upload do backup para o caminho de origem, arquivo a arquivo. */
    private void restoreBackup(final LocalBackup b) {
        final String ip = ip();
        if (ip.isEmpty()) {
            toast(getString(R.string.configure_ip_home));
            showPage(0);
            return;
        }
        toast(getString(R.string.saves_restoring, b.gameName));
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                int done = 0;
                String error = null;
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                try {
                    ftp.connect();
                    List<File> files = new ArrayList<>();
                    collectLocalFiles(b.dir, files);
                    for (File f : files) {
                        String rel = b.dir.toURI().relativize(f.toURI())
                                .getPath();
                        String remote = b.remoteRoot + "/" + rel;
                        int slash = remote.lastIndexOf('/');
                        if (slash > 0) {
                            ftp.mkdirs(remote.substring(0, slash));
                        }
                        FileInputStream in = new FileInputStream(f);
                        try {
                            ftp.upload(remote, in, f.length(), null);
                        } finally {
                            in.close();
                        }
                        done++;
                    }
                } catch (Exception e) {
                    error = friendlyError(e, getString(R.string.ftp_hint));
                } finally {
                    ftp.close();
                }
                final String err = error;
                final int doneSnapshot = done;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (err != null) {
                            toast(getString(R.string.saves_restore_failed,
                                    err));
                        } else {
                            toast(getString(R.string.saves_restore_done,
                                    b.gameName, doneSnapshot));
                        }
                    }
                });
            }
        });
    }

    private void collectLocalFiles(File dir, List<File> out) {
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File f : children) {
            if (f.isDirectory()) collectLocalFiles(f, out);
            else if (!f.getName().equals("hen-backup.meta")) out.add(f);
        }
    }

    private void confirmDeleteBackup(final LocalBackup b,
                                     final Dialog[] holder,
                                     final List<SaveGroup> groups) {
        LinearLayout box = column();
        box.addView(text(getString(R.string.saves_delete_msg, b.gameName,
                prettyStamp(b.stamp)), 14, TEXT, false));
        themedDialog(getString(R.string.saves_delete_title), box,
                new String[]{getString(R.string.saves_delete_backup),
                        getString(R.string.cancel)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        deleteRecursive(b.dir);
                        toast(getString(R.string.saves_deleted));
                        if (holder[0] != null) holder[0].dismiss();
                        showSaveGroups(groups);
                    }
                }, null});
    }

    private void deleteRecursive(File f) {
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) deleteRecursive(c);
            }
        }
        f.delete();
    }

    private String gameNameFor(String titleId) {
        for (GameTitle g : allGames) {
            if (g.id.equals(titleId)) return g.name;
        }
        return titleId;
    }

    private void backupSaves(final List<SaveGroup> groups) {
        final String ip = ip();
        final String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",
                Locale.US).format(new java.util.Date());
        final File baseDir = new File(savesBackupBase(), stamp);
        toast(getString(R.string.saves_backup_start));
        final TransferNotifier transfer = new TransferNotifier(
                this, "notify_install", "saves",
                getString(R.string.transfer_saves));
        transfer.start(getString(
                R.string.transfer_saves_progress, 0,
                0));
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                int filesDone = 0;
                int filesTotal = 0;
                long bytesDone = 0;
                String error = null;
                for (SaveGroup g : groups) filesTotal += g.files.size();
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                try {
                    ftp.connect();
                    for (SaveGroup g : groups) {
                        File titleDir = new File(baseDir,
                                g.userId + "/" + g.titleId);
                        if (!titleDir.exists()) titleDir.mkdirs();
                        FileOutputStream metaOut = new FileOutputStream(
                                new File(titleDir, "hen-backup.meta"));
                        String meta = "userId=" + g.userId + "\n"
                                + "titleId=" + g.titleId + "\n"
                                + "gameName=" + gameNameFor(g.titleId)
                                + "\nremoteRoot=" + g.remoteRoot + "\n"
                                + "stamp=" + stamp + "\n";
                        metaOut.write(meta.getBytes(
                                StandardCharsets.UTF_8));
                        metaOut.close();
                        for (String[] file : g.files) {
                            File dest = new File(baseDir,
                                    g.userId + "/" + g.titleId + "/" + file[1]);
                            bytesDone += ftp.downloadToFile(file[0], dest, null);
                            filesDone++;
                            transfer.indeterminate(getString(
                                    R.string.transfer_saves_progress,
                                    filesDone, filesTotal));
                            final int d = filesDone;
                            final int t = filesTotal;
                            if (d % 5 == 0 || d == t) {
                                runOnUiThread(new Runnable() {
                                    @Override public void run() {
                                        toast(getString(R.string.saves_backup_progress, d, t));
                                    }
                                });
                            }
                        }
                    }
                } catch (Exception e) {
                    error = friendlyError(e, getString(R.string.ftp_hint));
                } finally {
                    ftp.close();
                }
                final String err = error;
                if (err != null) {
                    transfer.fail(getString(
                            R.string.transfer_saves_failed, err));
                } else {
                    transfer.finish(getString(
                            R.string.transfer_saves_done,
                            filesDone, mb(bytesDone)));
                }
                final int doneSnapshot = filesDone;
                final long bytesSnapshot = bytesDone;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (err != null) {
                            toast(getString(R.string.saves_backup_failed, err));
                        } else {
                            toast(getString(R.string.saves_backup_done,
                                    doneSnapshot, mb(bytesSnapshot),
                                    baseDir.getAbsolutePath()));
                            scanSaves();
                        }
                    }
                });
            }
        });
    }

    /** Mostra a biblioteca salva no cache local (sem rede). */
    private void loadCachedLibrary() {
        File meta = new File(getFilesDir(), "library_cache.txt");
        if (!meta.exists()) return;
        try {
            String content = new String(readAll(new FileInputStream(meta)),
                    StandardCharsets.UTF_8);
            for (String line : content.split("\n")) {
                String[] parts = line.split("\t", -1);
                if (parts.length < 1 || parts[0].isEmpty()) continue;
                GameTitle g = new GameTitle(parts[0]);
                if (parts.length >= 2 && !parts[1].isEmpty()) g.name = parts[1];
                if (parts.length >= 3) g.sizeBytes = parseLong(parts[2]);
                if (parts.length >= 4) g.category = parts[3];
                if (parts.length >= 6) g.patchSizeBytes = parseLong(parts[5]);
                if (parts.length >= 11) {
                    g.dlcSizeBytes = parseLong(parts[6]);
                    g.dlcCount = (int) parseLong(parts[7]);
                    g.dbSizeBytes = parseLong(parts[8]);
                    g.totalSizeBytes = parseLong(parts[9]);
                    g.sizeVersion = (int) parseLong(parts[10]);
                }
                // Cache anterior à v0.14.1 guardou tamanho vindo do
                // SIZE truncado (>4 GiB): não confiar, remediar na
                // atualização em segundo plano.
                if (g.sizeVersion < 2) {
                    g.sizeBytes = -1;
                    g.patchSizeBytes = -1;
                    g.dlcSizeBytes = -1;
                    g.totalSizeBytes = -1;
                }
                if (parts.length >= 5) {
                    // Cache antigo pode ter 1.00 genérica da v0.9:
                    // sem fonte confirmada, não exibe.
                    g.version = isGenericVersion(parts[4])
                            ? "" : normalizeVersion(parts[4]);
                }
                g.isApp = isAppCategory(g.id, g.category, g.name);
                g.ps4Order = allGames.size();
                g.cover = loadLocalBitmap("covers/" + g.id + ".png");
                allGames.add(g);
            }
            sortGames();
            applySearchFilter();
            if (!allGames.isEmpty()) {
                libraryStatus.setText(getString(R.string.library_cache, allGames.size()));
            }
        } catch (Exception ignored) {
            // cache ilegível: biblioteca começa vazia, sem drama
        }
    }

    private void saveLibraryCache() {
        try {
            StringBuilder sb = new StringBuilder();
            for (GameTitle g : allGames) {
                sb.append(g.id).append('\t')
                        .append(g.name.replace('\t', ' ').replace('\n', ' '))
                        .append('\t').append(g.sizeBytes)
                        .append('\t').append(g.category)
                        .append('\t').append(g.version == null
                                ? "" : g.version)
                        .append('\t').append(g.patchSizeBytes)
                        .append('\t').append(g.dlcSizeBytes)
                        .append('\t').append(g.dlcCount)
                        .append('\t').append(g.dbSizeBytes)
                        .append('\t').append(g.totalSizeBytes)
                        .append('\t').append(g.sizeVersion)
                        .append('\n');
            }
            FileOutputStream out = new FileOutputStream(
                    new File(getFilesDir(), "library_cache.txt"));
            out.write(sb.toString().getBytes(StandardCharsets.UTF_8));
            out.close();
            prefs.edit().putInt("library_count", allGames.size()).apply();
        } catch (Exception ignored) {}
    }

    private void sortGames() {
        Collections.sort(allGames, new Comparator<GameTitle>() {
            @Override public int compare(GameTitle a, GameTitle b) {
                if (sortMode == 1 && (a.displaySizeBytes() > 0
                        || b.displaySizeBytes() > 0)) {
                    return Long.compare(b.displaySizeBytes(),
                            a.displaySizeBytes());
                }
                if (sortMode == 2) {
                    return Integer.compare(a.ps4Order, b.ps4Order);
                }
                return a.name.compareToIgnoreCase(b.name);
            }
        });
    }

    /**
     * Atualização da biblioteca em segundo plano, incremental.
     * A tela já mostra o cache local (loadCachedLibrary, na abertura,
     * antes de qualquer rede); aqui só se busca o que mudou:
     * título conhecido e completo no cache é reaproveitado sem
     * nenhuma ida ao FTP (nome/categoria/versão/tamanho/capa),
     * capa em cache nunca rebaixa, app.db só rebaixa se SIZE+MDTM
     * mudarem e o param.sfo de patch só é lido para quem tem patch
     * (um LIST /user/patch em vez de até 3 RETR falhos por título).
     * force=true (botão atualizar) recheca metadados de todos, mas
     * continua respeitando capa e app.db em cache.
     *
     * Gargalo medido no código anterior (v0.11.1): toda conexão
     * chamava loadLibrary(true) e readCover(force) rebaixava a capa
     * de TODOS os títulos; por título ainda iam, em sequência numa
     * única conexão FTP, até 3 downloads de patch + 3 de param.sfo
     * + 2 de param.json + 1 SIZE + capa, além do app.db inteiro —
     * e tudo isso só começava depois da varredura de perfil.
     */
    // Refresh pedido durante leitura em andamento nao se
    // perde: fica pendente e roda ao terminar (era um caminho
    // p/ titulo concluido nao aparecer na biblioteca).
    private volatile boolean libraryRefreshPending = false;
    private volatile String libraryRefreshReason = "";

    /** Rele a biblioteca e atualiza UI/cache; se ja estiver
     *  lendo, agenda para logo apos. Loga o motivo. */
    private void requestLibraryRefresh(final String reason) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (!connected) return;
                if (libraryLoading || installTransferActive
                        || captureTransferActive) {
                    libraryRefreshPending = true;
                    libraryRefreshReason = reason;
                    logAction("library",
                            "atualizacao da biblioteca "
                                    + "agendada (" + reason
                                    + "): leitura/transferencia "
                                    + "em andamento");
                    return;
                }
                logAction("library",
                        "atualizando biblioteca: " + reason);
                loadLibrary(false);
            }
        });
    }

    private void loadLibrary(final boolean force) {
        if (android.os.Looper.myLooper()
                != android.os.Looper.getMainLooper()) {
            runOnUiThread(new Runnable() {
                @Override public void run() { loadLibrary(force); }
            });
            return;
        }
        if (libraryLoading) return;
        final String ip = ip();
        if (ip.isEmpty()) {
            libraryStatus.setTextColor(RED);
            libraryStatus.setText(getString(R.string.configure_ip_home));
            return;
        }
        libraryLoading = true;
        logAction("library", force
                ? "atualizar biblioteca (forcado)"
                : "atualizar biblioteca");
        coverCacheHits = 0;
        coverDownloads = 0;
        // Snapshot do cache para reaproveitar título a título.
        final Map<String, GameTitle> cachedById = new HashMap<>();
        for (GameTitle g : allGames) cachedById.put(g.id, g);
        final boolean hasCache = !allGames.isEmpty();
        if (skeletonView != null && !hasCache) {
            skeletonView.setVisibility(View.VISIBLE);
            skeletonView.setAlpha(0.45f);
            skeletonView.animate().alpha(1f).setDuration(650)
                    .withEndAction(new Runnable() {
                        @Override public void run() {
                            if (libraryLoading && skeletonView != null) {
                                skeletonView.animate().alpha(0.45f)
                                        .setDuration(650).start();
                            }
                        }
                    }).start();
        }
        if (libraryEmptyView != null) libraryEmptyView.setVisibility(View.GONE);
        libraryProgress.setVisibility(View.VISIBLE);
        libraryProgress.setIndeterminate(true);
        libraryStatus.setTextColor(MUTED);
        libraryStatus.setText(hasCache
                ? getString(R.string.updating_with_cache, allGames.size())
                : getString(R.string.reading_titles));

        boolean librarySubmitted = safeExecute(executor, new Runnable() {
            @Override public void run() {
                final List<GameTitle> found = new ArrayList<>();
                final StringBuilder diag = new StringBuilder();
                final int[] nameSources = new int[4]; // app.db, sfo, json, codigo
                final int[] catSources = new int[2];  // banco/sfo, heuristica
                // patch, app.db, sfo, json, 1.00 oculta, sem versão
                final int[] verSources = new int[6];
                final boolean[] appDbCacheSnapshot = {false};
                final int[] reused = {0};
                final int[] rechecked = {0};
                String error = null;
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                try {
                    ftp.connect();
                    List<String> ids = new ArrayList<>();
                    try {
                        for (String name : ftp.listNames("/user/app")) {
                            if (name.matches("[A-Z]{4}[0-9]{5}")) ids.add(name);
                        }
                    } catch (Exception ignored) {}
                    // Armazenamento externo: título pode morar só
                    // em /mnt/ext0 (base/patch/DLC somam de lá).
                    try {
                        for (String name : ftp.listNames(
                                "/mnt/ext0/user/app")) {
                            if (name.matches("[A-Z]{4}[0-9]{5}")
                                    && !ids.contains(name)) {
                                ids.add(name);
                            }
                        }
                    } catch (Exception ignored) {}
                    if (ids.isEmpty()) {
                        for (String name : ftp.listNames("/user/appmeta")) {
                            if (name.matches("[A-Z]{4}[0-9]{5}")) ids.add(name);
                        }
                    }
                    Map<String, AppDbReader.Meta> appDb = readAppDb(ftp, diag);
                    appDbCacheSnapshot[0] = appDbFromCache;
                    // Quem tem patch instalado: um LIST só, em vez de
                    // tentar baixar param.sfo de patch de todo mundo.
                    final Set<String> patchIds = new HashSet<>();
                    for (String root : new String[]{"/user/patch",
                            "/mnt/ext0/user/patch"}) {
                        try {
                            for (String name : ftp.listNames(root)) {
                                if (name.matches("[A-Z]{4}[0-9]{5}")) {
                                    patchIds.add(name);
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                    // Quem tem DLC/addon: um LIST por raiz, depois
                    // só desce nos títulos que têm addcont.
                    final Set<String> addcontIds = new HashSet<>();
                    for (String root : new String[]{"/user/addcont",
                            "/mnt/ext0/user/addcont"}) {
                        try {
                            for (String name : ftp.listNames(root)) {
                                if (name.matches("[A-Z]{4}[0-9]{5}")) {
                                    addcontIds.add(name);
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                    int done = 0;
                    for (String id : ids) {
                        GameTitle g = new GameTitle(id);
                        g.ps4Order = done;
                        GameTitle cached = cachedById.get(id);
                        boolean complete = cached != null
                                && !cached.name.equals(id)
                                && !cached.category.isEmpty();
                        if (!force && complete) {
                            // Conhecido e completo: zero FTP para este
                            // título, salvo patch (versão pode ter
                            // mudado) e capa faltante.
                            g.name = cached.name;
                            g.category = cached.category;
                            g.version = cached.version;
                            g.sizeBytes = cached.sizeBytes;
                            g.patchSizeBytes = cached.patchSizeBytes;
                            g.dlcSizeBytes = cached.dlcSizeBytes;
                            g.dlcCount = cached.dlcCount;
                            g.dbSizeBytes = cached.dbSizeBytes;
                            g.totalSizeBytes = cached.totalSizeBytes;
                            g.sizeVersion = cached.sizeVersion;
                            AppDbReader.Meta m = appDb.get(id);
                            if (m != null && !m.name.isEmpty()) {
                                g.name = m.name;
                            }
                            if (m != null && !m.category.isEmpty()) {
                                g.category = m.category;
                            }
                            boolean patchChanged = false;
                            if (patchIds.contains(id)) {
                                String pv = readPatchVersion(ftp, id);
                                if (!pv.isEmpty() && !normalizeVersion(pv)
                                        .equals(g.version)) {
                                    g.version = normalizeVersion(pv);
                                    patchChanged = true;
                                }
                            }
                            // Tamanho de cache antigo (SIZE truncado)
                            // ou patch novo: remediar base+patch+DLC
                            // e cruzar com o app.db, sem refazer o
                            // resto dos metadados.
                            if (g.sizeVersion < 2 || patchChanged
                                    || g.displaySizeBytes() <= 0) {
                                measureTitleSizes(ftp, g, patchIds,
                                        addcontIds, m, diag);
                            }
                            if (!g.category.isEmpty()) catSources[0]++;
                            else catSources[1]++;
                            g.isApp = isAppCategory(id, g.category, g.name);
                            if (cached.cover != null) {
                                g.cover = cached.cover;
                                coverCacheHits++;
                            } else {
                                g.cover = readCover(ftp, id, false);
                            }
                            reused[0]++;
                            found.add(g);
                            done++;
                            final int d0 = done;
                            final int total0 = ids.size();
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    libraryProgress.setIndeterminate(false);
                                    libraryProgress.setMax(total0);
                                    libraryProgress.setProgress(d0);
                                    libraryStatus.setText(getString(
                                            R.string.updating_background));
                                }
                            });
                            continue;
                        }
                        rechecked[0]++;
                        AppDbReader.Meta meta = appDb.get(id);
                        if (meta != null && !meta.name.isEmpty()) {
                            g.name = meta.name;
                            nameSources[0]++;
                        }
                        if (meta != null && !meta.category.isEmpty()) {
                            g.category = meta.category;
                        }
                        // Versão real instalada, em ordem de confiança:
                        // 1) APP_VER do patch (/user/patch/<id>) — é a
                        //    atualização instalada de verdade;
                        // 2) APP_VER do app.db; 3) APP_VER do param.sfo
                        //    do appmeta; 4) appVersion do param.json.
                        // VERSION/CONTENT_VERSION (01.00 genérica) nunca
                        // entra. Um "1.00" sem confirmação do patch é
                        // ocultado: tag errada é pior que tag nenhuma.
                        String verCandidate = "";
                        int verSource = -1; // índice em verSources
                        String patchVer = patchIds.contains(id)
                                ? readPatchVersion(ftp, id) : "";
                        if (!patchVer.isEmpty()) {
                            verCandidate = patchVer;
                            verSource = 0;
                        } else if (meta != null
                                && !meta.version.isEmpty()) {
                            verCandidate = meta.version;
                            verSource = 1;
                        }
                        boolean needSfo = g.name.equals(id)
                                || g.category.isEmpty()
                                || verCandidate.isEmpty()
                                || isGenericVersion(verCandidate);
                        String sfoVer = "";
                        if (needSfo) {
                            String[] sfo = readTitleSfo(ftp, id);
                            if (g.name.equals(id) && !sfo[0].isEmpty()) {
                                g.name = sfo[0];
                                nameSources[1]++;
                            }
                            if (g.category.isEmpty() && !sfo[1].isEmpty()) {
                                g.category = sfo[1];
                            }
                            if (sfo.length > 2) sfoVer = sfo[2];
                        }
                        if (!sfoVer.isEmpty()
                                && (verCandidate.isEmpty()
                                        || (isGenericVersion(verCandidate)
                                                && !isGenericVersion(sfoVer)))) {
                            verCandidate = sfoVer;
                            verSource = 2;
                        }
                        if (g.name.equals(id) || verCandidate.isEmpty()
                                || isGenericVersion(verCandidate)) {
                            String[] json = readTitleJson(ftp, id);
                            if (g.name.equals(id) && !json[0].isEmpty()) {
                                g.name = json[0];
                                nameSources[2]++;
                            } else if (g.name.equals(id)) {
                                nameSources[3]++;
                            }
                            if (!json[1].isEmpty()
                                    && (verCandidate.isEmpty()
                                            || (isGenericVersion(verCandidate)
                                                    && !isGenericVersion(json[1])))) {
                                verCandidate = json[1];
                                verSource = 3;
                            }
                        }
                        if (!verCandidate.isEmpty()
                                && !(isGenericVersion(verCandidate)
                                        && verSource != 0)) {
                            g.version = normalizeVersion(verCandidate);
                            if (verSource >= 0) verSources[verSource]++;
                        } else if (!verCandidate.isEmpty()) {
                            g.version = "";
                            verSources[4]++; // 1.00 genérica oculta
                        } else {
                            g.version = "";
                            verSources[5]++;
                        }
                        if (!g.category.isEmpty()) catSources[0]++;
                        else catSources[1]++;
                        g.isApp = isAppCategory(id, g.category, g.name);
                        g.cover = readCover(ftp, id, force);
                        if (g.cover == null && cached != null
                                && cached.cover != null) {
                            // Cache nunca piora o que já existia:
                            // capa em memória sobrevive a download
                            // que falhou (FTP ocupado em paralelo).
                            g.cover = cached.cover;
                            saveLocalBitmap("covers/" + id + ".png",
                                    g.cover);
                            coverCacheHits++;
                        }
                        measureTitleSizes(ftp, g, patchIds,
                                addcontIds, meta, diag);
                        found.add(g);
                        done++;
                        final int d = done;
                        final int total = ids.size();
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                libraryProgress.setIndeterminate(false);
                                libraryProgress.setMax(total);
                                libraryProgress.setProgress(d);
                                libraryStatus.setText(hasCache
                                        ? getString(R.string.updating_background)
                                        : getString(R.string.reading_library_progress, d, total));
                            }
                        });
                    }
                    // Segunda passada só para capas que faltaram:
                    // na primeira, FTP em paralelo (troféus/perfil)
                    // pode recusar; agora tenta de novo, sequencial.
                    for (GameTitle g : found) {
                        if (g.cover == null) {
                            g.cover = readCover(ftp, g.id, false);
                        }
                    }
                } catch (Exception e) {
                    error = friendlyError(e,
                            getString(R.string.ftp_hint));
                } finally {
                    ftp.close();
                }
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        libraryLoading = false;
                        if (skeletonView != null) {
                            skeletonView.animate().cancel();
                            skeletonView.setVisibility(View.GONE);
                        }
                        libraryProgress.setVisibility(View.GONE);
                        if (err != null) {
                            libraryStatus.setTextColor(RED);
                            libraryStatus.setText(getString(R.string.library_read_failed, err));
                            if (libraryRefreshPending) {
                                libraryRefreshPending = false;
                                requestLibraryRefresh(
                                        libraryRefreshReason);
                            }
                            return;
                        }
                        allGames.clear();
                        allGames.addAll(found);
                        markPlatinumGames();
                        sortGames();
                        // diff ANTES de gravar o cache: gravar
                        // antes fazia a base nascer do cache ja
                        // com o titulo novo, sem notificar.
                        // Novo na biblioteca? Compara com a base
                        // persistida e notifica uma vez (nome +
                        // capa), em leitura manual ou automatica.
                        java.util.List<KnownTitles.Entry> entries =
                                new java.util.ArrayList<>();
                        for (GameTitle g : found) {
                            entries.add(new KnownTitles.Entry(
                                    g.id, g.name, g.cover,
                                    g.version, g.isApp
                                            ? KnownTitles.KIND_APP
                                            : KnownTitles
                                                    .KIND_GAME));
                        }
                        KnownTitles.diffAndNotify(
                                MainActivity.this, entries, true);
                        saveLibraryCache();
                        applySearchFilter();
                        libraryStatus.setTextColor(MUTED);
                        int games = 0, apps = 0;
                        for (GameTitle g : found) {
                            if (g.isApp) apps++; else games++;
                        }
                        libraryStatus.setText(found.isEmpty()
                                ? getString(R.string.library_empty)
                                : getString(R.string.library_counts, games, apps));
                        if (libraryDiagView != null) {
                            libraryDiagView.setText(getString(
                                    R.string.library_diag_title) + ": "
                                    + getString(R.string.library_diag,
                                            nameSources[0], nameSources[1],
                                            nameSources[2], nameSources[3],
                                            catSources[0], catSources[1])
                                    + "\n" + getString(
                                            R.string.library_diag_versions,
                                            verSources[0], verSources[1],
                                            verSources[2], verSources[3],
                                            verSources[4], verSources[5])
                                    + "\n" + getString(
                                            R.string.library_diag_cache,
                                            reused[0], rechecked[0],
                                            coverCacheHits, coverDownloads,
                                            getString(appDbCacheSnapshot[0]
                                                    ? R.string.word_from_cache
                                                    : R.string.word_downloaded))
                                    + (diag.length() > 0
                                            ? "\n" + diag.toString().trim() : ""));
                            // Persiste junto: relatorio apos
                            // reiniciar o processo nao pode sair
                            // com data e secao vazia.
                            prefs.edit().putLong(
                                    "library_reading_at_ms",
                                    System.currentTimeMillis())
                                    .putString("library_diag",
                                            libraryDiagView
                                                    .getText()
                                                    .toString())
                                    .apply();
                        }
                        updateLibraryControls();
                        if (libraryRefreshPending) {
                            libraryRefreshPending = false;
                            requestLibraryRefresh(
                                    libraryRefreshReason);
                        }
                    }
                });
            }
        });
    }

    /**
     * Carimbo de um arquivo remoto: "tamanho|data" via SIZE+MDTM.
     * Só é confiável para pular download quando os dois vêm (tamanho
     * > 0 e data não vazia); sem MDTM no servidor, retorna "" e quem
     * chama baixa de novo — nunca presume que não mudou.
     */
    private String remoteStamp(FtpClient ftp, String path) {
        long size = ftp.size(path);
        if (size <= 0) return "";
        String mdtm = ftp.mdtm(path);
        if (mdtm.isEmpty()) return "";
        return size + "|" + mdtm;
    }

    private String stampKey(String path) {
        return "ftp_stamp_" + path.replaceAll("[^A-Za-z0-9]", "_");
    }

    private boolean stampUnchanged(FtpClient ftp, String path,
                                   File localCache) {
        if (localCache == null || !localCache.exists()
                || localCache.length() <= 0) {
            return false;
        }
        String stamp = remoteStamp(ftp, path);
        return !stamp.isEmpty()
                && stamp.equals(prefs.getString(stampKey(path), ""));
    }

    private void saveStamp(FtpClient ftp, String path) {
        String stamp = remoteStamp(ftp, path);
        if (!stamp.isEmpty()) {
            prefs.edit().putString(stampKey(path), stamp).apply();
        }
    }

    /**
     * Tamanho de um .pkg remoto pelo LIST do diretório, cruzado
     * com o SIZE: servidores FTP antigos (GoldHEN até a série
     * b18.12) truncam o SIZE acima de 4 GiB — era o "FIFA de
     * 3,7 GB": base e patch voltavam módulo 4 GiB. O LIST traz o
     * tamanho completo; vale o maior dos dois quando divergem.
     */
    private long remotePkgSize(FtpClient ftp, String dir,
                               String fileName) {
        long fromList = -1;
        try {
            for (FtpClient.Entry e : ftp.listEntries(dir)) {
                if (!e.directory && e.name.equalsIgnoreCase(fileName)
                        && e.size > fromList) {
                    fromList = e.size;
                }
            }
        } catch (Exception ignored) {}
        long fromSize = -1;
        try {
            fromSize = ftp.size(dir + "/" + fileName);
        } catch (Exception ignored) {}
        return Math.max(fromList, fromSize);
    }

    /** Soma os ac.pkg de todos os DLCs do título (interno+externo). */
    private long[] measureDlcSizes(FtpClient ftp, String id) {
        long total = 0;
        int count = 0;
        boolean scanned = false;
        for (String root : new String[]{"/user/addcont/" + id,
                "/mnt/ext0/user/addcont/" + id}) {
            List<FtpClient.Entry> entries;
            try {
                entries = ftp.listEntries(root);
                scanned = true;
            } catch (Exception e) {
                continue;
            }
            for (FtpClient.Entry e : entries) {
                if (!e.directory && e.name.toLowerCase(Locale.US)
                        .endsWith(".pkg") && e.size > 0) {
                    total += e.size;
                    count++;
                } else if (e.directory) {
                    long sub = 0;
                    try {
                        for (FtpClient.Entry f : ftp.listEntries(
                                root + "/" + e.name)) {
                            if (!f.directory && f.name
                                    .toLowerCase(Locale.US)
                                    .endsWith(".pkg")) {
                                long sz = f.size > 0 ? f.size
                                        : ftp.size(root + "/" + e.name
                                                + "/" + f.name);
                                if (sz > 0) sub += sz;
                            }
                        }
                    } catch (Exception ignored) {}
                    if (sub > 0) {
                        total += sub;
                        count++;
                    }
                }
            }
        }
        return new long[]{scanned ? total : -1, count};
    }

    /**
     * Normaliza o tamanho cru do app.db (bytes ou KB, conforme a
     * tabela/firmware) validando contra os pacotes medidos: o
     * candidato certo fica perto do medido ou acima dele por
     * múltiplos de 4 GiB (assinatura do SIZE truncado).
     */
    private long normalizeDbSize(long raw, long measured) {
        if (raw <= 0) return -1;
        long[] candidates = {raw,
                raw <= 2_000_000_000L ? raw * 1024L : -1};
        long best = -1;
        double bestScore = Double.MAX_VALUE;
        for (long cand : candidates) {
            // Titulo unico plausivel: teto 130 GB. Sem isso,
            // raw em bytes x1024 virava "177,5 GB" de um jogo
            // de 2,5 GB medidos.
            if (cand <= 0 || cand > 130L * 1024 * 1024 * 1024) {
                continue;
            }
            if (measured > 0) {
                if (cand < measured * 0.9) continue;
                long diff0 = cand - measured;
                long mod0 = diff0 % (4L * 1024 * 1024 * 1024);
                long near0 = Math.min(mod0,
                        4L * 1024 * 1024 * 1024 - mod0);
                boolean truncationSignature = diff0 > 0
                        && near0 < 128L * 1024 * 1024
                        && measured < cand / 2;
                if (cand > measured * 1.35
                        && !truncationSignature) {
                    continue;
                }
                double score = Math.abs(Math.log(
                        (double) cand / (double) measured));
                long diff = cand - measured;
                long mod = diff % (4L * 1024 * 1024 * 1024);
                long nearMultiple = Math.min(mod,
                        4L * 1024 * 1024 * 1024 - mod);
                if (diff > 0 && nearMultiple < 128L * 1024 * 1024) {
                    score = Math.min(score, 0.01);
                }
                if (score < bestScore) {
                    bestScore = score;
                    best = cand;
                }
            } else if (best < 0) {
                // Sem medição: magnitude decide (KB de jogo grande
                // fica na casa dos milhões; bytes, dos bilhões).
                best = raw > 5_000_000_000L ? raw
                        : raw > 100_000L ? raw * 1024L : raw;
            }
        }
        return best;
    }

    /**
     * Mede o título inteiro: base + patch + DLC, interno e
     * externo (/mnt/ext0), e cruza com o total do app.db. O
     * total exibido/ordenado é o maior entre pacotes medidos e
     * total do console; a quebra na tela rotula a origem.
     */
    private void measureTitleSizes(FtpClient ftp, GameTitle g,
                                   Set<String> patchIds,
                                   Set<String> addcontIds,
                                   AppDbReader.Meta meta,
                                   StringBuilder diag) {
        long base = remotePkgSize(ftp, "/user/app/" + g.id,
                "app.pkg");
        if (base <= 0) {
            base = remotePkgSize(ftp, "/mnt/ext0/user/app/" + g.id,
                    "app.pkg");
        }
        g.sizeBytes = base;
        long patch = remotePkgSize(ftp, "/user/patch/" + g.id,
                "patch.pkg");
        if (patch <= 0) {
            patch = remotePkgSize(ftp,
                    "/mnt/ext0/user/patch/" + g.id, "patch.pkg");
        }
        g.patchSizeBytes = patch > 0 ? patch
                : patchIds.contains(g.id) ? -1 : 0;
        if (addcontIds.contains(g.id)) {
            long[] dlc = measureDlcSizes(ftp, g.id);
            g.dlcSizeBytes = dlc[0];
            g.dlcCount = (int) dlc[1];
        } else {
            g.dlcSizeBytes = 0;
            g.dlcCount = 0;
        }
        long measured = g.measuredSizeBytes();
        g.dbSizeBytes = meta == null ? -1
                : normalizeDbSize(meta.contentSizeRaw, measured);
        g.totalSizeBytes = Math.max(measured, g.dbSizeBytes);
        g.sizeVersion = (base > 0 || g.dbSizeBytes > 0) ? 2 : 0;
        if (diag != null && (g.dlcSizeBytes > 0
                || (g.dbSizeBytes > 0 && measured > 0
                        && g.dbSizeBytes > measured
                                + 64L * 1024 * 1024))) {
            diag.append("tamanho ").append(g.id)
                    .append(": base ").append(gb(g.sizeBytes))
                    .append(" patch ").append(gb(g.patchSizeBytes))
                    .append(" DLC ").append(gb(g.dlcSizeBytes))
                    .append(" (").append(g.dlcCount).append(")")
                    .append(" app.db ").append(gb(g.dbSizeBytes))
                    .append(" total ").append(gb(g.totalSizeBytes))
                    .append('\n');
        }
    }

    /**
     * app.db via FTP, somente leitura; vazio se não der para ler.
     * A cópia baixada fica em cache: se SIZE+MDTM não mudaram, o
     * banco local é relido sem baixar de novo (antes ele era
     * baixado inteiro a cada conexão — e outra vez nos troféus).
     */
    private Map<String, AppDbReader.Meta> readAppDb(FtpClient ftp,
                                                    StringBuilder diag) {
        String path = "/system_data/priv/mms/app.db";
        File cache = new File(getCacheDir(), "app.db");
        try {
            if (stampUnchanged(ftp, path, cache)
                    && TrophyReader.looksLikeSqlite(cache)) {
                appDbFromCache = true;
                diag.append("app.db: cache local (tamanho/data iguais)\n");
                return AppDbReader.read(cache, diag);
            }
            appDbFromCache = false;
            File tmp = new File(getCacheDir(), "app.db.tmp");
            long bytes = ftp.downloadToFile(path, tmp, null);
            if (bytes <= 0 || !TrophyReader.looksLikeSqlite(tmp)) {
                diag.append("app.db: não parece SQLite (").append(bytes)
                        .append(" bytes)\n");
                tmp.delete();
                return new HashMap<>();
            }
            Map<String, AppDbReader.Meta> meta = AppDbReader.read(tmp, diag);
            if (cache.exists()) cache.delete();
            if (!tmp.renameTo(cache)) tmp.delete();
            saveStamp(ftp, path);
            return meta;
        } catch (Exception e) {
            diag.append("app.db: ").append(shortError(e)).append('\n');
            return new HashMap<>();
        }
    }


    /** APP_VER do patch numa raiz conhecida (leitura minima). */
    private String readPatchVersionAt(FtpClient ftp,
                                      String root, String id) {
        for (String path : new String[]{
                root + "/" + id + "/sce_sys/param.sfo",
                root + "/" + id + "/param.sfo"}) {
            try {
                java.util.Map<String, String> map =
                        SfoParser.parse(ftp.download(path,
                                512 * 1024));
                for (String key : new String[]{"APP_VER",
                        "APP_VERSION"}) {
                    String v = map.get(key);
                    if (v != null && !v.trim().isEmpty()) {
                        return v.trim();
                    }
                }
            } catch (Exception ignored) {}
        }
        return "";
    }

    /** APP_VER do patch instalado (/user/patch/<id>), ou "". */
    private String readPatchVersion(FtpClient ftp, String id) {
        String[] paths = {
                "/user/patch/" + id + "/sce_sys/param.sfo",
                "/user/patch/" + id + "/param.sfo",
                "/system_data/priv/appmeta/" + id + "/patch/param.sfo",
                "/mnt/ext0/user/patch/" + id + "/sce_sys/param.sfo",
                "/mnt/ext0/user/patch/" + id + "/param.sfo"
        };
        for (String path : paths) {
            try {
                byte[] sfo = ftp.download(path, 512 * 1024);
                Map<String, String> map = SfoParser.parse(sfo);
                for (String key : new String[]{"APP_VER", "APP_VERSION"}) {
                    String v = map.get(key);
                    if (v != null && !v.trim().isEmpty()) return v.trim();
                }
            } catch (Exception ignored) {}
        }
        return "";
    }

    /** "01.00"/"1.00"/"1.0": genérica, sem confirmação não exibe. */
    private boolean isGenericVersion(String v) {
        if (v == null) return true;
        String n = normalizeVersion(v);
        return n.isEmpty() || n.equals("1.00") || n.equals("1.0")
                || n.equals("0.00") || n.equals("0.0");
    }

    /** "01.09" -> "1.09"; mantém o resto como o console reporta. */
    private String normalizeVersion(String v) {
        if (v == null) return "";
        String n = v.trim();
        if (n.startsWith("v") || n.startsWith("V")) n = n.substring(1);
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("0*(\\d+)\\.(\\d+)").matcher(n);
        if (m.matches()) return m.group(1) + "." + m.group(2);
        return n;
    }

    /**
     * param.sfo em cascata. Retorna {nome, categoria}; nome aceita
     * TITLE e TITLE_xx (localizado), categoria vem de CATEGORY.
     */
    /**
     * param.sfo em cascata. Retorna {nome, categoria, versão};
     * versão vem só de APP_VER.
     */
    private String[] readTitleSfo(FtpClient ftp, String id) {
        String[] paths = {
                "/user/appmeta/" + id + "/param.sfo",
                "/system_data/priv/appmeta/" + id + "/param.sfo",
                "/user/app/" + id + "/sce_sys/param.sfo"
        };
        String name = "";
        String category = "";
        String version = "";
        for (String path : paths) {
            try {
                byte[] sfo = ftp.download(path, 512 * 1024);
                Map<String, String> map = SfoParser.parse(sfo);
                if (name.isEmpty()) name = sfoTitle(map);
                if (category.isEmpty() && map.get("CATEGORY") != null) {
                    category = map.get("CATEGORY").trim();
                }
                if (version.isEmpty()) {
                    // Só APP_VER: VERSION é revisão do pacote
                    // (01.00 para quase tudo), não versão do jogo.
                    for (String key : new String[]{"APP_VER",
                            "APP_VERSION"}) {
                        String v = map.get(key);
                        if (v != null && !v.trim().isEmpty()) {
                            version = v.trim();
                            break;
                        }
                    }
                }
                if (!name.isEmpty() && !category.isEmpty()
                        && !version.isEmpty()) break;
            } catch (Exception ignored) {}
        }
        return new String[]{name, category, version};
    }

    private String sfoTitle(Map<String, String> map) {
        String lang = Locale.getDefault().getLanguage();
        // Códigos de idioma do SFO: 01=en, 09=es, 12=pt (aprox. da cena)
        String[] preferred = "pt".equals(lang)
                ? new String[]{"TITLE_12", "TITLE", "TITLE_01"}
                : "es".equals(lang)
                ? new String[]{"TITLE_09", "TITLE", "TITLE_01"}
                : new String[]{"TITLE_01", "TITLE"};
        for (String key : preferred) {
            String v = map.get(key);
            if (v != null && !v.trim().isEmpty()) return v.trim();
        }
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (e.getKey().matches("TITLE_[0-9]{2}")
                    && e.getValue() != null
                    && !e.getValue().trim().isEmpty()) {
                return e.getValue().trim();
            }
        }
        return "";
    }

    /** param.json do appmeta (alguns títulos só têm ele). */
    /** param.json do appmeta: retorna {nome, versão}. */
    private String[] readTitleJson(FtpClient ftp, String id) {
        String[] paths = {
                "/user/appmeta/" + id + "/param.json",
                "/system_data/priv/appmeta/" + id + "/param.json"
        };
        String name = "";
        String version = "";
        for (String path : paths) {
            try {
                byte[] data = ftp.download(path, 256 * 1024);
                String json = new String(data, StandardCharsets.UTF_8);
                if (name.isEmpty()) {
                    java.util.regex.Matcher m = java.util.regex.Pattern
                            .compile("\"(?:titleName|title|name)\"\\s*:\\s*\"([^\"]{1,80})\"")
                            .matcher(json);
                    if (m.find()) name = m.group(1).trim();
                }
                if (version.isEmpty()) {
                    java.util.regex.Matcher m = java.util.regex.Pattern
                            .compile("\"(?:appVersion|app_ver)\"\\s*:\\s*\"([^\"]{1,20})\"")
                            .matcher(json);
                    if (m.find()) version = m.group(1).trim();
                }
                if (!name.isEmpty() && !version.isEmpty()) break;
            } catch (Exception ignored) {}
        }
        return new String[]{name, version};
    }

    /**
     * Jogo ou app: categoria do banco/SFO manda (gd/bd = jogo;
     * gdk/gda/gdi/ac/gp = app/patch); sem categoria, heurística por
     * prefixo (CUSA = jogo; APOL/BREW/CHTM/NPXS etc. = app).
     */
    /**
     * Jogo ou app. Ordem: correção manual do usuário manda; depois
     * IDs/nomes conhecidos de app (YouTube é CUSA e é app; lojas,
     * plugins e homebrew também); depois a categoria do banco/SFO
     * (gd/bd = jogo); por fim heurística de prefixo.
     */
    private boolean isAppCategory(String id, String category) {
        return isAppCategory(id, category, "");
    }

    private boolean isAppCategory(String id, String category, String name) {
        if (catOverrideApp.contains(id)) return true;
        if (catOverrideGame.contains(id)) return false;
        String upperId = id == null ? "" : id.toUpperCase(Locale.US);
        // Prefixos de homebrew/loja/plugin/streaming = app.
        String[] appPrefixes = {"PSBX", "LSOI", "EHP", "APOL", "BREW",
                "CHTM", "NPXS", "PKGI", "HBRE", "ITEM", "ORBIS", "REACT",
                "DEBUG", "PS4X", "GOLD", "WEBR", "FTP"};
        for (String p : appPrefixes) {
            if (upperId.startsWith(p)) return true;
        }
        if (upperId.equals("CUSA01015")) return true; // YouTube
        String n = name == null ? "" : name.toLowerCase(Locale.US);
        String[] appNames = {"youtube", "netflix", "spotify", "twitch",
                "disney+", "hbo max", "prime video", "crunchyroll",
                "cloud gaming", "plugin installer", "ehpit", "pkg store",
                "homebrew", "apollo", "cheats", "file manager",
                "media player", "web browser", "store installer",
                "theme installer", "save mounter", "ftp server",
                "remote package installer"};
        for (String a : appNames) {
            if (n.contains(a)) return true;
        }
        if (n.trim().equals("rpi")) return true; // Remote Pkg Installer
        if (n.endsWith(" store") || n.contains(" store ")) return true;
        String cat = category == null ? ""
                : category.trim().toLowerCase(Locale.US);
        if (cat.equals("gd") || cat.equals("bd")) return false;
        if (!cat.isEmpty()) return true;
        return !upperId.startsWith("CUSA");
    }

    /**
     * Capa do título: se já está no cache local, usa e NÃO baixa de
     * novo (nem no atualizar manual — capa de jogo instalado não
     * muda; o parâmetro force ficou só por compatibilidade de
     * chamada). Só baixa capa que falta. Contadores vão para o
     * diagnóstico recolhido da biblioteca.
     */
    private Bitmap readCover(FtpClient ftp, String id, boolean force) {
        Bitmap cached = loadLocalBitmap("covers/" + id + ".png");
        if (cached != null) {
            coverCacheHits++;
            return cached;
        }
        String[] paths = {
                "/user/appmeta/" + id + "/icon0.png",
                "/user/app/" + id + "/sce_sys/icon0.png",
                "/system_data/priv/appmeta/" + id + "/icon0.png",
                "/user/patch/" + id + "/sce_sys/icon0.png"
        };
        for (String path : paths) {
            try {
                byte[] png = ftp.download(path, 4 * 1024 * 1024);
                Bitmap bmp = BitmapFactory.decodeByteArray(png, 0, png.length);
                if (bmp != null) {
                    saveLocalBitmap("covers/" + id + ".png", bmp);
                    coverDownloads++;
                    return bmp;
                }
            } catch (Exception ignored) {
                // tenta o próximo caminho
            }
        }
        return null;
    }

    // -------------------------------------------------------------- Troféus

    private View buildTrophiesPage() {
        LinearLayout content = column();
        content.addView(text(getString(R.string.trophies), 24, TEXT, true));
        TextView sub = text(getString(R.string.trophies_sub), 13, MUTED, false);
        sub.setPadding(0, dp(2), 0, dp(6));
        content.addView(sub);

        trophySummaryContainer = column();
        trophySummaryView = text(getString(R.string.trophies_empty),
                14, MUTED, false);
        trophySummaryView.setPadding(0, dp(12), 0, 0);
        trophySummaryContainer.addView(trophySummaryView);
        content.addView(trophySummaryContainer);

        content.addView(sectionLabel(
                getString(R.string.trophies_recent_title)));
        trophyRecentContainer = column();
        content.addView(trophyRecentContainer);
        renderRecentTrophies();

        trophySearchField = inputField(getString(R.string.trophies_search2),
                InputType.TYPE_CLASS_TEXT);
        trophySearchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a,
                                                    int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a,
                                                int b, int c) {
                // Debounce: filtrar 78 conjuntos a cada tecla travava.
                final int generation = ++trophySearchGeneration;
                trophySearchHandler.removeCallbacksAndMessages(null);
                trophySearchHandler.postDelayed(new Runnable() {
                    @Override public void run() {
                        if (generation == trophySearchGeneration) {
                            renderTrophySets();
                        }
                    }
                }, 250);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        content.addView(trophySearchField);

        Button refresh = primaryButton(getString(R.string.trophies_refresh));
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                // Manual = releitura forcada, sem depender de
                // tamanho/data do cache (trofeu novo pode nao
                // mudar nenhum dos dois).
                forceTrophyReread = true;
                loadTrophies();
            }
        });
        content.addView(refresh);

        trophyStatusView = text("", 13, MUTED, false);
        trophyStatusView.setPadding(0, dp(12), 0, 0);
        content.addView(trophyStatusView);

        content.addView(sectionLabel(getString(R.string.trophies_games_title)));
        trophyListContainer = column();
        content.addView(trophyListContainer);

        LinearLayout diagCard = glassCard();
        diagCard.addView(text(getString(R.string.trophies_diag_hint),
                12, MUTED, false));
        trophyDiagView = text("", 11, MUTED, false);
        trophyDiagView.setTextIsSelectable(true);
        trophyDiagView.setPadding(0, dp(10), 0, 0);
        diagCard.addView(trophyDiagView);
        Button copyDiag = ghostButton(getString(R.string.trophies_copy_diag));
        copyDiag.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("trophies",
                            trophyDiagView.getText().toString()));
                    toast(getString(R.string.trophies_diag_copied));
                }
            }
        });
        diagCard.addView(copyDiag);
        trophyDiagCard = diagCard;
        diagCard.setVisibility(View.GONE);
        content.addView(diagCard);

        return scrollPage(content);
    }

    private String gradeLabel(int grade) {
        switch (grade) {
            case TrophyData.GRADE_PLATINUM:
                return getString(R.string.grade_platinum);
            case TrophyData.GRADE_GOLD:
                return getString(R.string.grade_gold);
            case TrophyData.GRADE_SILVER:
                return getString(R.string.grade_silver);
            default:
                return getString(R.string.grade_bronze);
        }
    }

    private int gradeColor(int grade) {
        switch (grade) {
            case TrophyData.GRADE_PLATINUM:
                return Color.parseColor("#A5F3FC");
            case TrophyData.GRADE_GOLD:
                return Color.parseColor("#FACC15");
            case TrophyData.GRADE_SILVER:
                return Color.parseColor("#CBD5E1");
            default:
                return Color.parseColor("#D97706");
        }
    }

    private void renderTrophySummary() {
        if (trophySummaryContainer == null) return;
        trophySummaryContainer.removeAllViews();
        if (trophySets.isEmpty()) {
            trophySummaryView = text(getString(R.string.trophies_empty),
                    14, MUTED, false);
            trophySummaryView.setPadding(0, dp(12), 0, 0);
            trophySummaryContainer.addView(trophySummaryView);
            return;
        }
        int percent = trophyTotalCount > 0
                ? Math.round(trophyTotalUnlocked * 100f / trophyTotalCount)
                : 0;
        LinearLayout totalCard = glassCard();
        TextView total = text(getString(R.string.trophies_total_card,
                trophyTotalUnlocked, trophyTotalCount), 20, TEXT, true);
        totalCard.addView(total);
        TextView sub = text(getString(R.string.trophies_percent_games,
                percent, trophySets.size()), 13, ACCENT, true);
        sub.setPadding(0, dp(4), 0, 0);
        totalCard.addView(sub);
        totalCard.addView(progressBar(percent));
        trophySummaryContainer.addView(totalCard);

        // Contagem geral em linha unica de 4 (Platina/Ouro/
        // Prata/Bronze): icone em cima, rotulo, contagem embaixo.
        // Autosize protege rotulo/contagem longa (141/2296) em
        // tela estreita sem cortar.
        LinearLayout gradesCard = glassCard();
        LinearLayout gradesRow = new LinearLayout(this);
        gradesRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int grade = 1; grade <= 4; grade++) {
            LinearLayout cell = column();
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(dp(2), 0, dp(2), 0);
            TrophyIconView icon = new TrophyIconView(this, grade,
                    trophyGradeUnlocked[grade] == 0);
            cell.addView(icon, new LinearLayout.LayoutParams(
                    dp(26), dp(26)));
            TextView label = text(gradeLabel(grade), 11, MUTED, true);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setMaxLines(1);
            label.setIncludeFontPadding(false);
            label.setAutoSizeTextTypeUniformWithConfiguration(
                    9, 11, 1, TypedValue.COMPLEX_UNIT_SP);
            LinearLayout.LayoutParams labelLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            labelLp.topMargin = dp(4);
            label.setLayoutParams(labelLp);
            cell.addView(label);
            TextView count = text(trophyGradeUnlocked[grade] + "/"
                    + trophyGradeTotal[grade], 14,
                    gradeColor(grade), true);
            count.setGravity(Gravity.CENTER);
            count.setSingleLine(true);
            count.setMaxLines(1);
            count.setIncludeFontPadding(false);
            count.setAutoSizeTextTypeUniformWithConfiguration(
                    10, 14, 1, TypedValue.COMPLEX_UNIT_SP);
            LinearLayout.LayoutParams countLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);
            countLp.topMargin = dp(2);
            count.setLayoutParams(countLp);
            cell.addView(count);
            gradesRow.addView(cell, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        gradesCard.addView(gradesRow);
        LinearLayout.LayoutParams gradesLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
        gradesLp.topMargin = dp(12);
        gradesCard.setLayoutParams(gradesLp);
        trophySummaryContainer.addView(gradesCard);
    }

    /**
     * Últimas conquistas: até 10 troféus conquistados, do mais recente
     * para o mais antigo quando o banco traz a data. Sem data no banco,
     * mostra os conquistados sem prometer ordem cronológica — e diz
     * isso na tela.
     */
    private void renderRecentTrophies() {
        if (trophyRecentContainer == null) return;
        trophyRecentContainer.removeAllViews();
        List<TrophyData.RecentUnlock> recent =
                TrophyData.recentUnlocks(trophySets, 10);
        if (recent.isEmpty()) {
            LinearLayout card = glassCard();
            card.addView(text(getString(R.string.trophies_recent_empty),
                    13, MUTED, false));
            trophyRecentContainer.addView(card);
            return;
        }
        boolean anyDate = false, anyNoDate = false;
        for (TrophyData.RecentUnlock r : recent) {
            if (r.hasDate()) anyDate = true; else anyNoDate = true;
        }
        if (!anyDate || anyNoDate) {
            TextView note = text(getString(!anyDate
                    ? R.string.trophies_recent_no_dates
                    : R.string.trophies_recent_partial_dates),
                    12, YELLOW, false);
            note.setPadding(0, dp(8), 0, 0);
            trophyRecentContainer.addView(note);
        }
        for (final TrophyData.RecentUnlock r : recent) {
            LinearLayout card = glassCard();
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            Bitmap recentIcon = trophyItemIcon(r.set, r.item);
            if (recentIcon == null) recentIcon = coverForTrophySet(r.set);
            row.addView(coverThumbOrInitial(recentIcon, 44, r.set.name));
            TrophyIconView icon = new TrophyIconView(this, r.item.grade, false);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(dp(24), dp(24));
            ip.leftMargin = dp(10);
            row.addView(icon, ip);
            LinearLayout col = column();
            col.setPadding(dp(10), 0, 0, 0);
            String name = r.item.name.isEmpty() ? r.item.id : r.item.name;
            TextView nameView = text(name, 15, TEXT, true);
            nameView.setMaxLines(2);
            col.addView(nameView);
            String meta = gradeLabel(r.item.grade) + " · " + r.set.name
                    + (r.hasDate() ? "\n" + formatTrophyDate(r.item.unlockTime) : "");
            TextView metaView = text(meta, 12, MUTED, false);
            metaView.setPadding(0, dp(3), 0, 0);
            col.addView(metaView);
            row.addView(col, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showTrophySetDetail(r.set);
                }
            });
            trophyRecentContainer.addView(card);
        }
    }

    private boolean trophySetMatches(TrophyData.TrophySet set, String q) {
        String blob = trophySearchIndex.get(set);
        if (blob == null) {
            StringBuilder sb = new StringBuilder();
            sb.append(set.name).append(' ').append(set.titleId)
                    .append(' ').append(set.npCommId);
            for (TrophyData.Item item : set.items) {
                sb.append(' ').append(item.name)
                        .append(' ').append(item.description);
            }
            blob = sb.toString().toLowerCase(Locale.US);
            trophySearchIndex.put(set, blob);
        }
        return blob.contains(q);
    }

    private void renderTrophySets() {
        if (trophyListContainer == null) return;
        trophyListContainer.removeAllViews();
        String q = trophySearchField == null ? ""
                : trophySearchField.getText().toString().trim()
                        .toLowerCase(Locale.US);
        for (final TrophyData.TrophySet set : trophySets) {
            if (!q.isEmpty() && !trophySetMatches(set, q)) {
                continue;
            }
            LinearLayout card = glassCard();
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(coverThumbOrInitial(coverForTrophySet(set), 56, set.name));
            LinearLayout col = column();
            col.setPadding(dp(12), 0, 0, 0);
            TextView nameView = text(set.name, 16, TEXT, true);
            nameView.setMaxLines(2);
            col.addView(nameView);
            col.addView(text(getString(R.string.trophy_set_progress,
                    set.progress, set.unlocked, set.total, set.missing()),
                    13, ACCENT, true));
            StringBuilder grades = new StringBuilder();
            for (int g = 1; g <= 4; g++) {
                if (set.gradeTotal[g] > 0) {
                    if (grades.length() > 0) grades.append("  ·  ");
                    grades.append(gradeLabel(g)).append(' ')
                            .append(set.gradeUnlocked[g]).append('/')
                            .append(set.gradeTotal[g]);
                }
            }
            if (grades.length() > 0) {
                TextView gv = text(grades.toString(), 12, MUTED, false);
                gv.setPadding(0, dp(3), 0, 0);
                col.addView(gv);
            }
            if (!set.lastUnlocked.isEmpty()) {
                TextView lv = text(getString(R.string.trophies_last_unlocked,
                        formatTrophyDate(set.lastUnlocked)), 12, MUTED, false);
                lv.setPadding(0, dp(3), 0, 0);
                col.addView(lv);
            }
            col.addView(progressBar(set.progress));
            row.addView(col, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    showTrophySetDetail(set);
                }
            });
            trophyListContainer.addView(card);
        }
    }

    private void showTrophySetDetail(final TrophyData.TrophySet set) {
        LinearLayout box = column();
        box.setPadding(dp(20), dp(10), dp(20), dp(10));
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(coverThumbOrInitial(coverForTrophySet(set), 64, set.name));
        LinearLayout headCol = column();
        headCol.setPadding(dp(12), 0, 0, 0);
        TextView progress = text(getString(R.string.trophy_set_progress,
                set.progress, set.unlocked, set.total, set.missing()),
                14, ACCENT, true);
        headCol.addView(progress);
        headCol.addView(progressBar(set.progress));
        head.addView(headCol, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(head);
        boolean firstItem = true;
        for (TrophyData.Item item : set.items) {
            if (!firstItem) {
                // Linha separadora fina entre troféus, na cor de
                // borda do tema, com respiro dos dois lados.
                View divider = new View(this);
                divider.setBackgroundColor(GLASS_BORDER);
                LinearLayout.LayoutParams dpLp =
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                Math.max(1, dp(1)));
                dpLp.topMargin = dp(10);
                dpLp.leftMargin = dp(52);
                box.addView(divider, dpLp);
            }
            firstItem = false;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(10), 0, dp(2));
            TrophyIconView icon = new TrophyIconView(this, item.grade,
                    !item.unlocked);
            row.addView(icon, new LinearLayout.LayoutParams(dp(40), dp(40)));
            LinearLayout col = column();
            col.setPadding(dp(12), 0, 0, 0);
            StringBuilder title = new StringBuilder();
            if (item.grade >= 1 && item.grade <= 4) {
                title.append(gradeLabel(item.grade)).append(" · ");
            }
            title.append(item.name.isEmpty() ? item.id : item.name);
            if (item.hidden) {
                title.append(" (").append(getString(R.string.trophy_hidden))
                        .append(')');
            }
            TextView nameView = text(title.toString(), 14,
                    item.unlocked ? TEXT : MUTED, true);
            if (item.grade >= 1 && item.grade <= 4) {
                nameView.setTextColor(item.unlocked
                        ? gradeColor(item.grade) : MUTED);
            }
            col.addView(nameView);
            StringBuilder detail = new StringBuilder();
            detail.append(getString(item.unlocked
                    ? R.string.trophy_unlocked : R.string.trophy_locked));
            if (!item.unlockTime.isEmpty()) {
                detail.append(" · ").append(formatTrophyDate(item.unlockTime));
            }
            if (!item.description.isEmpty()) {
                detail.append('\n').append(item.description);
            }
            col.addView(text(detail.toString(), 12, MUTED, false));
            row.addView(col, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(row);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.addView(box);
        themedDialog(set.name, scroll,
                new String[]{getString(R.string.close)},
                new Runnable[]{null});
    }

    /**
     * Baixa o banco de troféus via FTP (somente leitura) e interpreta
     * localmente. Caminhos tentados, nesta ordem, para cada usuário de
     * /user/home: trophy/db/trophy_local.db, trophy/db/trophy.db,
     * trophy/trophy_local.db; por fim /user/trophy/db/trophy_local.db.
     * O banco nunca é enviado de volta ao console.
     */
    private void loadTrophies() {
        if (android.os.Looper.myLooper()
                != android.os.Looper.getMainLooper()) {
            runOnUiThread(new Runnable() {
                @Override public void run() { loadTrophies(); }
            });
            return;
        }
        if (trophiesLoading) return;
        final String ip = ip();
        if (ip.isEmpty()) {
            trophyStatusView.setTextColor(RED);
            trophyStatusView.setText(getString(R.string.configure_ip_home));
            return;
        }
        trophiesLoading = true;
        trophyDbCacheHits = 0;
        trophyDbDownloads = 0;
        trophyIconCacheHits = 0;
        trophyIconDownloads = 0;
        trophyStatusView.setTextColor(MUTED);
        // Cache já na tela: só um "atualizando..." discreto.
        trophyStatusView.setText(getString(trophySets.isEmpty()
                ? R.string.trophies_loading
                : R.string.updating_background));

        safeExecute(executor, new Runnable() {
            @Override public void run() {
                final StringBuilder diag = new StringBuilder();
                final List<TrophyData.TrophySet> foundSets = new ArrayList<>();
                final int[] gradeUnlocked = new int[5];
                final int[] gradeTotal = new int[5];
                final int[] totals = new int[2];
                String error = null;
                boolean fromCache = false;
                final List<String> usersSnapshot = new ArrayList<>();
                final int[] banksRead = {0};

                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                try {
                    ftp.connect();
                    List<String> users = new ArrayList<>();
                    try {
                        for (String name : ftp.listNames("/user/home")) {
                            if (name.matches("[0-9a-fA-F]{8}")) {
                                users.add(name);
                            }
                        }
                    } catch (Exception e) {
                        diag.append("/user/home: ")
                                .append(shortError(e)).append('\n');
                    }
                    if (users.isEmpty()) {
                        String saved = prefs.getString("ps4_user_ids", "");
                        for (String id : saved.split(",")) {
                            if (id.trim().matches("[0-9a-fA-F]{8}")) {
                                users.add(id.trim());
                            }
                        }
                    }
                    if (users.isEmpty()) users.add("10000000");
                    usersSnapshot.addAll(users);

                    for (String user : users) {
                        String[] candidates = {
                                "/user/home/" + user
                                        + "/trophy/db/trophy_local.db",
                                "/user/home/" + user
                                        + "/trophy/db/trophy.db",
                                "/user/home/" + user
                                        + "/trophy/trophy_local.db"
                        };
                        for (String path : candidates) {
                            TrophyData.Result r = tryTrophyPath(ftp, path,
                                    user, diag);
                            if (r != null && r.schemaRecognized) {
                                banksRead[0]++;
                                mergeTrophies(r, foundSets, gradeUnlocked,
                                        gradeTotal, totals);
                                break; // um banco por usuário basta
                            }
                        }
                    }
                    if (foundSets.isEmpty()) {
                        TrophyData.Result r = tryTrophyPath(ftp,
                                "/user/trophy/db/trophy_local.db",
                                "shared", diag);
                        if (r != null && r.schemaRecognized) {
                            mergeTrophies(r, foundSets, gradeUnlocked,
                                    gradeTotal, totals);
                        }
                    }
                    if (!foundSets.isEmpty()) {
                        fetchTrophyIcons(ftp, foundSets, diag);
                    }
                } catch (Exception e) {
                    error = friendlyError(e, getString(R.string.ftp_hint));
                    diag.append("FTP: ").append(error).append('\n');
                } finally {
                    ftp.close();
                }

                if (foundSets.isEmpty()) {
                    // Sem leitura nova: tenta o cache da última leitura.
                    TrophyData.Result cached = readCachedTrophies(diag);
                    if (cached != null && cached.schemaRecognized) {
                        mergeTrophies(cached, foundSets, gradeUnlocked,
                                gradeTotal, totals);
                        fromCache = true;
                        error = null;
                    }
                }

                diag.insert(0, getString(R.string.trophies_diag_users,
                        join(usersSnapshot, ", "), banksRead[0]) + "\n"
                        + getString(R.string.trophy_diag_cache,
                                trophyDbCacheHits, trophyDbDownloads,
                                trophyIconCacheHits, trophyIconDownloads)
                        + "\n");
                final String err = error;
                final boolean cache = fromCache;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        trophiesLoading = false;
                        trophiesLoadedOnce = true;
                        forceTrophyReread = false;
                        if (!foundSets.isEmpty() && !cache) {
                            int prevUnlocked = prefs.getInt(
                                    "trophy_unlocked_total", -1);
                            int nowUnlocked = totals[0];
                            if (prevUnlocked >= 0
                                    && nowUnlocked > prevUnlocked) {
                                notifyUser("notify_trophies",
                                        getString(R.string.trophy_new_title),
                                        getString(R.string.trophy_new_body,
                                                nowUnlocked - prevUnlocked),
                                        4306, null, true);
                                logAction("trophies",
                                        "trofeu novo detectado: +"
                                                + (nowUnlocked
                                                        - prevUnlocked));
                            }
                            prefs.edit().putInt(
                                    "trophy_unlocked_total",
                                    nowUnlocked).apply();
                        }
                        trophyDiagView.setText(diag.toString().trim());
                        prefs.edit().putString("trophy_diag",
                                diag.toString().trim())
                                .putLong("trophy_reading_at_ms",
                                        System.currentTimeMillis())
                                .apply();
                        logAction("trophies",
                                "trofeus atualizados");
                        if (!foundSets.isEmpty()) {
                            applyTrophies(foundSets, gradeUnlocked,
                                    gradeTotal, totals);
                            trophyStatusView.setTextColor(
                                    cache ? YELLOW : MUTED);
                            trophyStatusView.setText(cache
                                    ? getString(R.string.trophies_from_cache)
                                    : "");
                        } else {
                            trophyStatusView.setTextColor(RED);
                            trophyStatusView.setText(getString(
                                    R.string.trophies_failed,
                                    err == null ? "" : err));
                            renderTrophySummary();
                            renderRecentTrophies();
                            renderTrophySets();
                        }
                    }
                });
            }
        });
    }

    /**
     * Ícones dos conjuntos de troféus via FTP (somente leitura),
     * inclusive de jogos NÃO instalados. Fontes, em ordem:
     * 1) capa da biblioteca/cache; 2) icon_location do banco;
     * 3) pasta de troféus (/user/trophy/conf/<NPWR>, trophy/data,
     *    /mnt/pfs) incluindo extrair o PNG de dentro do TRP;
     * 4) appmeta pelo title ID (do banco ou casado pelo nome no
     *    app.db, que guarda títulos já desinstalados).
     * Diagnóstico conta quantos conjuntos ganharam capa por fonte.
     */
    private void fetchTrophyIcons(FtpClient ftp,
                                  List<TrophyData.TrophySet> sets,
                                  StringBuilder diag) {
        // Reusa a conexão já aberta de loadTrophies (antes abria uma
        // nova aqui, outra para os ícones recentes e baixava o
        // app.db de novo; agora o app.db vem do cache por
        // SIZE+MDTM e só é lido se algum conjunto sem capa também
        // não tiver title ID para casar pelo nome).
        int[] sources = new int[5]; // biblioteca, icon_loc, conf/TRP, appmeta, sem capa
        try {
            Map<String, String> idByName = new HashMap<>();
            boolean needNameMap = false;
            for (TrophyData.TrophySet set : sets) {
                if (set.titleId.isEmpty()
                        && coverForTrophySet(set) == null) {
                    needNameMap = true;
                    break;
                }
            }
            if (needNameMap) {
                StringBuilder dbDiag = new StringBuilder();
                Map<String, AppDbReader.Meta> appDb =
                        readAppDb(ftp, dbDiag);
                for (Map.Entry<String, AppDbReader.Meta> e
                        : appDb.entrySet()) {
                    String n = normalizeTitle(e.getValue().name);
                    if (!n.isEmpty()) idByName.put(n, e.getKey());
                }
            }
            int fetched = 0;
            for (TrophyData.TrophySet set : sets) {
                Bitmap existingCover = coverForTrophySet(set);
                if (existingCover != null) {
                    sources[0]++;
                    // Persiste no cache de trofeus: proxima
                    // leitura nao regride se a biblioteca ainda
                    // nao carregou.
                    String persistKey = !set.npCommId.isEmpty()
                            ? set.npCommId
                            : !set.titleId.isEmpty() ? set.titleId
                                    : set.key;
                    if (!persistKey.isEmpty()) {
                        saveLocalBitmap("trophy-icons/"
                                + persistKey.replaceAll(
                                        "[^A-Za-z0-9_\\-]", "_")
                                + ".png", existingCover);
                    }
                    continue;
                }
                if (fetched >= 120) { sources[4]++; continue; }
                String key = !set.npCommId.isEmpty() ? set.npCommId
                        : !set.titleId.isEmpty() ? set.titleId : set.key;
                if (key.isEmpty()) { sources[4]++; continue; }
                String titleId = set.titleId;
                if (titleId.isEmpty()) {
                    String mapped = idByName.get(normalizeTitle(set.name));
                    if (mapped != null) titleId = mapped;
                }
                Bitmap bmp = null;
                int source = -1;
                // 2) icon_location do banco
                if (!set.iconLocation.isEmpty()) {
                    bmp = tryIconLocation(ftp, set);
                    if (bmp != null) source = 1;
                }
                // 3) pasta de troféus / TRP
                if (bmp == null && !set.npCommId.isEmpty()) {
                    bmp = tryTrophyFolderIcon(ftp, set);
                    if (bmp != null) source = 2;
                }
                // 4) appmeta (instalado ou resíduo de desinstalado)
                if (bmp == null && !titleId.isEmpty()) {
                    String[] paths = {
                            "/user/appmeta/" + titleId + "/icon0.png",
                            "/system_data/priv/appmeta/" + titleId
                                    + "/icon0.png",
                            "/user/appmeta/" + titleId + "/pic0.png",
                            "/system_data/priv/appmeta/" + titleId
                                    + "/pic0.png"
                    };
                    for (String path : paths) {
                        bmp = tryDownloadBitmap(ftp, path);
                        if (bmp != null) { source = 3; break; }
                    }
                }
                if (bmp != null) {
                    saveLocalBitmap("trophy-icons/" + key
                            .replaceAll("[^A-Za-z0-9_\\-]", "_")
                            + ".png", bmp);
                    if (!titleId.isEmpty() && !titleId.equals(key)) {
                        saveLocalBitmap("trophy-icons/" + titleId
                                .replaceAll("[^A-Za-z0-9_\\-]", "_")
                                + ".png", bmp);
                    }
                    sources[source]++;
                    fetched++;
                } else {
                    sources[4]++;
                }
            }
            fetchRecentItemIcons(ftp, sets, diag);
        } catch (Exception e) {
            diag.append("ícones: ").append(shortError(e)).append('\n');
        }
        trophyIconCacheHits = sources[0];
        trophyIconDownloads = sources[1] + sources[2] + sources[3];
        diag.append(getString(R.string.trophy_icons_diag,
                sources[0], sources[1], sources[2], sources[3],
                sources[4])).append('\n');
    }

    private Bitmap tryIconLocation(FtpClient ftp,
                                   TrophyData.TrophySet set) {
        String loc = set.iconLocation.trim();
        List<String> candidates = new ArrayList<>();
        boolean looksFile = loc.toLowerCase(Locale.US).endsWith(".png")
                || loc.toLowerCase(Locale.US).endsWith(".jpg");
        String[] bases = {"", "/user/home/" + set.userId + "/trophy/",
                "/user/home/" + set.userId + "/",
                "/user/trophy/", "/user/trophy/conf/",
                "/mnt/pfs/trophy/" + set.userId + "/data/"};
        for (String base : bases) {
            if (base.isEmpty() && !loc.startsWith("/")) continue;
            String path = base + loc.replaceFirst("^/", "");
            candidates.add(looksFile ? path : path + "/icon0.png");
            if (!looksFile) candidates.add(path + "/ICON0.PNG");
        }
        for (String path : candidates) {
            Bitmap bmp = tryDownloadBitmap(ftp, path);
            if (bmp != null) return bmp;
        }
        return null;
    }

    /**
     * Ícone na pasta de troféus do conjunto: lista as pastas
     * prováveis, baixa PNG solto se houver; senão extrai o PNG de
     * dentro do arquivo TRP (trophy00.trp/TROPHY.TRP), que é onde
     * o ícone mora para jogo desinstalado.
     */
    private Bitmap tryTrophyFolderIcon(FtpClient ftp,
                                       TrophyData.TrophySet set) {
        String[] dirs = {
                "/user/trophy/conf/" + set.npCommId,
                "/user/home/" + set.userId + "/trophy/data/"
                        + set.npCommId,
                "/user/home/" + set.userId + "/trophy/" + set.npCommId,
                "/mnt/pfs/trophy/" + set.userId + "/data/"
                        + set.npCommId,
                "/system_data/priv/trophy/" + set.npCommId
        };
        for (String dir : dirs) {
            List<FtpClient.Entry> entries;
            try {
                entries = ftp.listEntries(dir);
            } catch (Exception e) {
                continue;
            }
            String trpPath = null;
            long trpSize = -1;
            for (FtpClient.Entry e : entries) {
                if (e.directory) continue;
                String lower = e.name.toLowerCase(Locale.US);
                if (lower.equals("icon0.png") || lower.equals("icon.png")) {
                    Bitmap bmp = tryDownloadBitmap(ftp, dir + "/" + e.name);
                    if (bmp != null) return bmp;
                }
                if (lower.endsWith(".trp")
                        && (trpPath == null || e.size < trpSize
                                || trpSize < 0)) {
                    trpPath = dir + "/" + e.name;
                    trpSize = e.size;
                }
            }
            if (trpPath != null && (trpSize <= 0
                    || trpSize <= 32 * 1024 * 1024)) {
                try {
                    byte[] data = ftp.download(trpPath, 32 * 1024 * 1024);
                    Bitmap bmp = extractIconPng(data);
                    if (bmp != null) return bmp;
                } catch (Exception ignored) {}
            }
        }
        return null;
    }


    /** Ícone da própria conquista (cache local), se já extraído. */
    private Bitmap trophyItemIcon(TrophyData.TrophySet set,
                                  TrophyData.Item item) {
        String key = trophyItemIconKey(set, item);
        if (key.isEmpty()) return null;
        Bitmap cached = trophyCoverCache.get(key);
        if (cached != null) return cached;
        Bitmap icon = loadLocalBitmap("trophy-item-icons/" + key + ".png");
        if (icon != null) trophyCoverCache.put(key, icon);
        return icon;
    }

    private String trophyItemIconKey(TrophyData.TrophySet set,
                                     TrophyData.Item item) {
        String setKey = !set.npCommId.isEmpty() ? set.npCommId
                : !set.titleId.isEmpty() ? set.titleId : set.key;
        if (setKey.isEmpty() || item.id.isEmpty()) return "";
        return (setKey + "_" + item.id)
                .replaceAll("[^A-Za-z0-9_\\-]", "_");
    }

    /**
     * Extrai os ícones individuais de troféu de um TRP e grava no
     * cache por conjunto+troféu. Tenta primeiro a tabela de entradas
     * do TRP (nomes tipo TROP000.PNG); sem tabela legível, coleta os
     * PNGs embutidos em ordem (o maior é o icon0 do conjunto e fica
     * de fora da sequência dos individuais).
     */
    private int extractTrophyItemIcons(byte[] data,
                                       TrophyData.TrophySet set) {
        if (data == null || data.length < 100) return 0;
        Map<Integer, Bitmap> byIndex = new HashMap<>();
        // Tabela de entradas TRP: cabeçalho de 0x40, entradas de 0x40
        // com nome (32 bytes), offset e tamanho (u64 big-endian).
        try {
            if (data.length > 0x40) {
                int count = readBe32(data, 0x10);
                int entrySize = readBe32(data, 0x14);
                if (count > 0 && count < 1000
                        && entrySize >= 0x30 && entrySize <= 0x80) {
                    for (int i = 0; i < count; i++) {
                        int off = 0x40 + i * entrySize;
                        if (off + entrySize > data.length) break;
                        String name = readCString(data, off, 32)
                                .toUpperCase(Locale.US);
                        long fileOff = readBe64(data, off + 32);
                        long fileSize = readBe64(data, off + 40);
                        java.util.regex.Matcher m = java.util.regex.Pattern
                                .compile("TROP(\\d+)\\.PNG").matcher(name);
                        if (!m.find() || fileOff < 0 || fileSize <= 0
                                || fileOff + fileSize > data.length) {
                            continue;
                        }
                        Bitmap bmp = BitmapFactory.decodeByteArray(data,
                                (int) fileOff, (int) fileSize);
                        if (bmp != null) {
                            byIndex.put(Integer.parseInt(m.group(1)), bmp);
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        if (byIndex.isEmpty()) {
            List<Bitmap> pngs = extractAllPngs(data);
            Bitmap biggest = null;
            int bestArea = 0;
            for (Bitmap b : pngs) {
                int area = b.getWidth() * b.getHeight();
                if (area > bestArea) { bestArea = area; biggest = b; }
            }
            int idx = 0;
            for (Bitmap b : pngs) {
                if (b == biggest) continue;
                byIndex.put(idx++, b);
            }
        }
        int saved = 0;
        for (TrophyData.Item item : set.items) {
            int index;
            try {
                index = Integer.parseInt(item.id.trim());
            } catch (Exception e) {
                continue;
            }
            Bitmap bmp = byIndex.get(index);
            if (bmp == null) continue;
            String key = trophyItemIconKey(set, item);
            if (key.isEmpty()) continue;
            saveLocalBitmap("trophy-item-icons/" + key + ".png", bmp);
            trophyCoverCache.put(key, bmp);
            saved++;
        }
        return saved;
    }

    private static int readBe32(byte[] d, int off) {
        return ((d[off] & 0xff) << 24) | ((d[off + 1] & 0xff) << 16)
                | ((d[off + 2] & 0xff) << 8) | (d[off + 3] & 0xff);
    }

    private static long readBe64(byte[] d, int off) {
        long v = 0;
        for (int i = 0; i < 8; i++) v = (v << 8) | (d[off + i] & 0xffL);
        return v;
    }

    private static String readCString(byte[] d, int off, int max) {
        int end = off;
        while (end < off + max && end < d.length && d[end] != 0) end++;
        return new String(d, off, end - off, StandardCharsets.UTF_8);
    }

    /** Todos os PNGs embutidos num arquivo, em ordem de aparição. */
    static List<Bitmap> extractAllPngs(byte[] data) {
        List<Bitmap> out = new ArrayList<>();
        if (data == null) return out;
        for (int i = 0; i + 8 < data.length; i++) {
            if ((data[i] & 0xff) != 0x89 || data[i + 1] != 'P'
                    || data[i + 2] != 'N' || data[i + 3] != 'G') {
                continue;
            }
            int end = -1;
            for (int j = i + 8; j + 8 <= data.length; j++) {
                if (data[j] == 'I' && data[j + 1] == 'E'
                        && data[j + 2] == 'N' && data[j + 3] == 'D') {
                    end = j + 8;
                    break;
                }
            }
            if (end <= i) continue;
            try {
                Bitmap bmp = BitmapFactory.decodeByteArray(data, i,
                        end - i);
                if (bmp != null && bmp.getWidth() <= 1024
                        && bmp.getHeight() <= 1024) {
                    out.add(bmp);
                }
            } catch (Exception ignored) {}
            i = end - 1;
        }
        return out;
    }

    /**
     * Para as últimas conquistas: baixa o TRP dos conjuntos recentes
     * e extrai o ícone de cada troféu (a imagem da conquista em si).
     */
    private void fetchRecentItemIcons(FtpClient ftp,
                                      List<TrophyData.TrophySet> sets,
                                      StringBuilder diag) {
        List<TrophyData.RecentUnlock> recent =
                TrophyData.recentUnlocks(sets, 10);
        Set<String> doneSets = new HashSet<>();
        int saved = 0;
        for (TrophyData.RecentUnlock r : recent) {
            if (trophyItemIcon(r.set, r.item) != null) continue;
            String setKey = !r.set.npCommId.isEmpty() ? r.set.npCommId
                    : r.set.key;
            if (setKey.isEmpty() || doneSets.contains(setKey)
                    || r.set.npCommId.isEmpty()) {
                continue;
            }
            doneSets.add(setKey);
            String[] dirs = {
                    "/user/trophy/conf/" + r.set.npCommId,
                    "/user/home/" + r.set.userId + "/trophy/data/"
                            + r.set.npCommId,
                    "/user/home/" + r.set.userId + "/trophy/"
                            + r.set.npCommId,
                    "/mnt/pfs/trophy/" + r.set.userId + "/data/"
                            + r.set.npCommId,
                    "/system_data/priv/trophy/" + r.set.npCommId
            };
            for (String dir : dirs) {
                List<FtpClient.Entry> entries;
                try {
                    entries = ftp.listEntries(dir);
                } catch (Exception e) {
                    continue;
                }
                boolean got = false;
                for (FtpClient.Entry e : entries) {
                    if (e.directory
                            || !e.name.toLowerCase(Locale.US)
                                    .endsWith(".trp")
                            || (e.size > 32 * 1024 * 1024 && e.size > 0)) {
                        continue;
                    }
                    try {
                        byte[] data = ftp.download(dir + "/" + e.name,
                                32 * 1024 * 1024);
                        int n = extractTrophyItemIcons(data, r.set);
                        if (n > 0) {
                            saved += n;
                            got = true;
                            break;
                        }
                    } catch (Exception ignored) {}
                }
                if (got) break;
            }
        }
        diag.append("ícones das últimas conquistas: ")
                .append(saved).append(" extraído(s)\n");
    }

    /**
     * Extrai o ícone de um TRP: varre assinaturas PNG embutidas e
     * fica com a maior imagem decodificável de até 1024px (o
     * icon0; ícones individuais de troféu são menores).
     */
    static Bitmap extractIconPng(byte[] data) {
        if (data == null || data.length < 100) return null;
        Bitmap best = null;
        int bestArea = 0;
        for (int i = 0; i + 8 < data.length; i++) {
            if ((data[i] & 0xff) != 0x89 || data[i + 1] != 'P'
                    || data[i + 2] != 'N' || data[i + 3] != 'G') {
                continue;
            }
            int end = -1;
            for (int j = i + 8; j + 8 <= data.length; j++) {
                if (data[j] == 'I' && data[j + 1] == 'E'
                        && data[j + 2] == 'N' && data[j + 3] == 'D') {
                    end = j + 8; // inclui CRC
                    break;
                }
            }
            if (end <= i) continue;
            try {
                Bitmap bmp = BitmapFactory.decodeByteArray(data, i,
                        end - i);
                if (bmp != null && bmp.getWidth() <= 1024
                        && bmp.getHeight() <= 1024
                        && bmp.getWidth() * bmp.getHeight() > bestArea) {
                    best = bmp;
                    bestArea = bmp.getWidth() * bmp.getHeight();
                }
            } catch (Exception ignored) {}
            i = end - 1;
        }
        return best;
    }

    /**
     * Lê um banco de troféus: se a cópia local existe e SIZE+MDTM
     * do arquivo remoto não mudaram, relê o cache sem baixar (o
     * banco só muda quando um troféu novo cai). Sem MDTM no
     * servidor, baixa de novo — nunca presume. Registra tudo no
     * diagnóstico, com contadores cache vs download.
     */
    private TrophyData.Result tryTrophyPath(FtpClient ftp, String path,
                                            String user,
                                            StringBuilder diag) {
        diag.append(path).append(" -> ");
        try {
            File dir = new File(getCacheDir(), "trophies");
            if (!dir.exists()) dir.mkdirs();
            File dest = new File(dir, user + ".db");
            // Trofeu recem-ganho pode viver so no -wal ao lado do
            // banco (SQLite WAL, sem checkpoint ainda): baixar so
            // o .db mostra o estado antigo mesmo forcando. O
            // carimbo junta db+wal pra cache nao esconder isso.
            String combinedStamp = remoteStamp(ftp, path) + "#"
                    + remoteStamp(ftp, path + "-wal");
            String stampPref = "trophy_stamp_" + user;
            if (!forceTrophyReread
                    && dest.exists() && dest.length() > 0
                    && combinedStamp.equals(
                            prefs.getString(stampPref, ""))
                    && TrophyReader.looksLikeSqlite(dest)) {
                StringBuilder schema = new StringBuilder();
                TrophyData.Result cached =
                        TrophyReader.read(dest, user, schema);
                if (cached.schemaRecognized) {
                    trophyDbCacheHits++;
                    diag.append("cache local (tamanho/data iguais), ")
                            .append(dest.length()).append(" bytes\n")
                            .append(schema)
                            .append("conjuntos: ")
                            .append(cached.sets.size()).append('\n');
                    return cached;
                }
            }
            File tmp = new File(dir, user + ".db.tmp");
            new File(dir, user + ".db.tmp-wal").delete();
            new File(dir, user + ".db.tmp-shm").delete();
            long bytes = ftp.downloadToFile(path, tmp, null);
            long walBytes = 0;
            try {
                walBytes = ftp.downloadToFile(path + "-wal",
                        new File(dir, user + ".db.tmp-wal"), null);
            } catch (Exception noWal) {
                walBytes = 0; // sem -wal: banco ja com checkpoint
            }
            if (walBytes <= 0) {
                new File(dir, user + ".db.tmp-wal").delete();
            }
            diag.append("wal ").append(Math.max(0, walBytes))
                    .append(" byte(s); ");
            if (bytes <= 0 || !TrophyReader.looksLikeSqlite(tmp)) {
                diag.append("baixou ").append(bytes)
                        .append(" byte(s), mas não parece SQLite\n");
                tmp.delete();
                return null;
            }
            StringBuilder schema = new StringBuilder();
            TrophyData.Result result = TrophyReader.read(tmp, user, schema);
            diag.append("ok, ").append(bytes).append(" bytes\n")
                    .append(schema);
            if (result.schemaRecognized) {
                trophyDbDownloads++;
                if (dest.exists()) dest.delete();
                // -wal velho nunca pode ser reaplicado num banco
                // novo: a leitura acima ja fundiu o wal no tmp
                // (abertura local gravavel = checkpoint na copia).
                new File(dir, user + ".db-wal").delete();
                new File(dir, user + ".db-shm").delete();
                new File(dir, user + ".db.tmp-wal").delete();
                new File(dir, user + ".db.tmp-shm").delete();
                tmp.renameTo(dest);
                saveStamp(ftp, path);
                prefs.edit().putString(stampPref, combinedStamp)
                        .apply();
                diag.append("conjuntos: ").append(result.sets.size())
                        .append(", conquistados: ")
                        .append(result.totalUnlocked).append('\n');
            } else {
                diag.append("esquema não reconhecido\n");
                tmp.delete();
            }
            return result;
        } catch (Exception e) {
            diag.append(shortError(e)).append('\n');
            return null;
        }
    }

    private void mergeTrophies(TrophyData.Result r,
                               List<TrophyData.TrophySet> sets,
                               int[] gradeUnlocked, int[] gradeTotal,
                               int[] totals) {
        sets.addAll(r.sets);
        for (int g = 1; g <= 4; g++) {
            gradeUnlocked[g] += r.gradeUnlocked[g];
            gradeTotal[g] += r.gradeTotal[g];
        }
        totals[0] += r.totalUnlocked;
        totals[1] += r.totalTrophies;
    }

    private void applyTrophies(List<TrophyData.TrophySet> sets,
                               int[] gradeUnlocked, int[] gradeTotal,
                               int[] totals) {
        // Mesmo jogo pode vir de dois usuários: funde os conjuntos
        // (troféu conquistado em qualquer usuário conta, data mais
        // recente vence) e recalcula os totais do zero.
        List<TrophyData.TrophySet> merged = dedupeTrophySets(sets);
        trophySets.clear();
        trophySets.addAll(merged);
        trophyGradeUnlocked = new int[5];
        trophyGradeTotal = new int[5];
        trophyTotalUnlocked = 0;
        trophyTotalCount = 0;
        for (TrophyData.TrophySet set : merged) {
            trophyTotalUnlocked += set.unlocked;
            trophyTotalCount += set.total;
            for (int g = 1; g <= 4; g++) {
                trophyGradeUnlocked[g] += set.gradeUnlocked[g];
                trophyGradeTotal[g] += set.gradeTotal[g];
            }
        }
        markPlatinumGames();
        renderTrophySummary();
        renderRecentTrophies();
        renderTrophySets();
    }

    private List<TrophyData.TrophySet> dedupeTrophySets(
            List<TrophyData.TrophySet> sets) {
        Map<String, TrophyData.TrophySet> byKey = new HashMap<>();
        List<TrophyData.TrophySet> out = new ArrayList<>();
        for (TrophyData.TrophySet set : sets) {
            String key = !set.npCommId.isEmpty() ? set.npCommId
                    : !set.titleId.isEmpty() ? set.titleId
                    : set.name.toLowerCase(Locale.US);
            TrophyData.TrophySet existing = byKey.get(key);
            if (existing == null) {
                byKey.put(key, set);
                out.add(set);
                continue;
            }
            // Funde itens por id/nome
            Map<String, TrophyData.Item> items = new HashMap<>();
            for (TrophyData.Item it : existing.items) {
                items.put(it.id + "|" + it.name, it);
            }
            for (TrophyData.Item it : set.items) {
                TrophyData.Item cur = items.get(it.id + "|" + it.name);
                if (cur == null) {
                    existing.items.add(it);
                    items.put(it.id + "|" + it.name, it);
                } else if (it.unlocked && (!cur.unlocked
                        || it.unlockTime.compareTo(cur.unlockTime) > 0)) {
                    cur.unlocked = true;
                    cur.unlockTime = it.unlockTime;
                }
            }
            if (existing.titleId.isEmpty()) existing.titleId = set.titleId;
            if (existing.npCommId.isEmpty()) existing.npCommId = set.npCommId;
            recomputeSet(existing);
        }
        for (TrophyData.TrophySet set : out) recomputeSet(set);
        Collections.sort(out, new Comparator<TrophyData.TrophySet>() {
            @Override public int compare(TrophyData.TrophySet a,
                                         TrophyData.TrophySet b) {
                if (a.progress != b.progress) return b.progress - a.progress;
                if (a.unlocked != b.unlocked) return b.unlocked - a.unlocked;
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        return out;
    }

    private void recomputeSet(TrophyData.TrophySet set) {
        if (set.items.isEmpty()) return;
        set.total = set.items.size();
        set.unlocked = 0;
        set.lastUnlocked = "";
        for (int g = 1; g <= 4; g++) {
            set.gradeUnlocked[g] = 0;
            set.gradeTotal[g] = 0;
        }
        for (TrophyData.Item item : set.items) {
            if (item.grade >= 1 && item.grade <= 4) {
                set.gradeTotal[item.grade]++;
                if (item.unlocked) set.gradeUnlocked[item.grade]++;
            }
            if (item.unlocked) {
                set.unlocked++;
                if (item.unlockTime.compareTo(set.lastUnlocked) > 0) {
                    set.lastUnlocked = item.unlockTime;
                }
            }
        }
        set.progress = set.total > 0
                ? Math.round(set.unlocked * 100f / set.total) : 0;
    }

    /** Lê os bancos em cache (última leitura), sem rede. */
    private TrophyData.Result readCachedTrophies(StringBuilder diag) {
        File dir = new File(getCacheDir(), "trophies");
        File[] files = dir.listFiles();
        if (files == null) return null;
        TrophyData.Result merged = null;
        for (File f : files) {
            if (!f.getName().endsWith(".db")) continue;
            String user = f.getName().replace(".db", "");
            try {
                StringBuilder schema = new StringBuilder();
                TrophyData.Result r = TrophyReader.read(f, user, schema);
                if (diag != null) {
                    diag.append("cache ").append(f.getName()).append(": ")
                            .append(r.sets.size()).append(" conjunto(s)\n");
                }
                if (!r.schemaRecognized) continue;
                if (merged == null) {
                    merged = r;
                } else {
                    merged.sets.addAll(r.sets);
                    for (int g = 1; g <= 4; g++) {
                        merged.gradeUnlocked[g] += r.gradeUnlocked[g];
                        merged.gradeTotal[g] += r.gradeTotal[g];
                    }
                    merged.totalUnlocked += r.totalUnlocked;
                    merged.totalTrophies += r.totalTrophies;
                }
            } catch (Exception ignored) {
                // cache ilegível: ignora e segue
            }
        }
        return merged;
    }

    /** Na abertura, carrega troféus do cache para o detalhe do jogo. */
    private void loadCachedTrophies() {
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                final TrophyData.Result cached = readCachedTrophies(null);
                if (cached == null || !cached.schemaRecognized) return;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (!trophySets.isEmpty()) return;
                        int[] totals = {cached.totalUnlocked,
                                cached.totalTrophies};
                        applyTrophies(cached.sets, cached.gradeUnlocked,
                                cached.gradeTotal, totals);
                        trophyStatusView.setTextColor(YELLOW);
                        trophyStatusView.setText(
                                getString(R.string.trophies_from_cache));
                    }
                });
            }
        });
    }

    // -------------------------------------------------------------- Instalar


    // ------------------------------------------------------------- Mais

    /** Seção Mais/Ferramentas (v0.16): tudo que não é do dia a
     *  dia sai da barra inferior e da Home e mora aqui. */
    private View buildMorePage() {
        LinearLayout content = column();
        content.addView(text(getString(R.string.nav_more), 24, TEXT, true));
        TextView sub = text(getString(R.string.more_sub), 13, MUTED, false);
        sub.setPadding(0, dp(2), 0, dp(6));
        content.addView(sub);
        LinearLayout card = glassCard();
        card.addView(moreButton(getString(R.string.go_captures),
                new Runnable() {
                    @Override public void run() {
                        // Abre INSTANTANEO com a lista do cache;
                        // varredura so se cache velho/vazio, e
                        // depois do primeiro frame (ver dialogo).
                        showCapturesDialog();
                    }
                }));
        card.addView(moreButton(getString(R.string.go_files),
                new Runnable() {
                    @Override public void run() { showFileManager(); }
                }));
        card.addView(moreButton(getString(R.string.go_mods),
                new Runnable() {
                    @Override public void run() { showMods(); }
                }));
        card.addView(moreButton(getString(R.string.saves_manage_btn),                 new Runnable() {
                    @Override public void run() { scanSaves(); }
                }));
        card.addView(moreButton(getString(R.string.go_install),
                new Runnable() {
                    @Override public void run() { showPage(3); }
                }));
        card.addView(moreButton(getString(R.string.share_library),
                new Runnable() {
                    @Override public void run() { shareLibraryImage(); }
                }));
        content.addView(card);
        LinearLayout card2 = glassCard();
        card2.addView(moreButton(getString(R.string.go_system),
                new Runnable() {
                    @Override public void run() { showPage(4); }
                }));
        card2.addView(moreButton(getString(R.string.tech_report),
                new Runnable() {
                    @Override public void run() { showTechnicalReport(); }
                }));
        card2.addView(moreButton(getString(R.string.settings_title),
                new Runnable() {
                    @Override public void run() { showSettingsDialog(); }
                }));
        card2.addView(moreButton(getString(R.string.update_check),
                new Runnable() {
                    @Override public void run() {
                        checkForUpdate(true);
                    }
                }));
        card2.addView(moreButton(getString(R.string.about_title),
                new Runnable() {
                    @Override public void run() {
                        showAboutDialog();
                    }
                }));
        content.addView(card2);
        payloadStatusView2 = text("", 12, MUTED, false);
        payloadStatusView2.setPadding(dp(4), dp(14), dp(4), 0);
        content.addView(payloadStatusView2);
        bgStatusViewMore = text(bgStatusText, 12, MUTED, false);
        bgStatusViewMore.setPadding(dp(4), dp(6), dp(4), 0);
        bgStatusViewMore.setVisibility(bgStatusText.isEmpty()
                ? View.GONE : View.VISIBLE);
        content.addView(bgStatusViewMore);
        return scrollPage(content);
    }

    private TextView payloadStatusView2;

    private Button moreButton(final String label,
                              final Runnable action) {
        final Button b = ghostButton(label);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        final boolean[] opening = {false};
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                // Toque repetido nao empilha tela: o primeiro
                // toque trava o botao, mostra carregando e a
                // abertura roda no frame seguinte (a montagem
                // pesada nao congela sem feedback). O botao
                // segue travado um instante apos abrir para
                // engolir toques ja enfileirados.
                if (opening[0]) return;
                opening[0] = true;
                b.setEnabled(false);
                // Animacao de carregando: spinner girando +
                // pontos, em vez de texto seco parado.
                final String[] frames = {"\u25D0", "\u25D3",
                        "\u25D1", "\u25D2"};
                final String baseLabel = getString(
                        R.string.opening_loading)
                        .replace("\u2026", "").replace("...", "");
                final int[] tick = {0};
                final Runnable[] anim = new Runnable[1];
                anim[0] = new Runnable() {
                    @Override public void run() {
                        if (!opening[0]) return;
                        String dots = "";
                        for (int i = 0; i < (tick[0] % 4); i++) {
                            dots += ".";
                        }
                        b.setText(frames[tick[0] % 4] + "  "
                                + baseLabel + dots);
                        tick[0]++;
                        b.postDelayed(anim[0], 140);
                    }
                };
                anim[0].run();
                b.postDelayed(new Runnable() {
                    @Override public void run() {
                        try {
                            action.run();
                        } finally {
                            b.postDelayed(new Runnable() {
                                @Override public void run() {
                                    opening[0] = false;
                                    b.setEnabled(true);
                                    b.setText(label);
                                }
                            }, 700);
                        }
                    }
                }, 60);
            }
        });
        return b;
    }


    // ------------------------------------------------ Atualizacao (GitHub)
    // So release oficial iPedriNNz/Hen-Companion, so por toque
    // do usuario para baixar/instalar; nunca instala sozinho.

    private volatile boolean updateChecking = false;
    // Gate de atualizacao antes do payload (sessao): checagem
    // rapida ao abrir/conectar; payload automatico so depois da
    // decisao. Manual (reenviar/abrir jogo) nao passa pelo gate.
    private boolean updateGateResolved = false;
    private boolean updateGateInProgress = false;
    private boolean updateChosenThisSession = false;
    private final java.util.List<Runnable> pendingAfterUpdateGate =
            new java.util.ArrayList<>();
    private volatile boolean updateDownloading = false;

    private String installedVersionName() {
        try {
            return getPackageManager().getPackageInfo(
                    getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0.19.1";
        }
    }

    private static int[] parseVersion(String v) {
        if (v == null) return new int[]{0, 0, 0};
        String s = v.trim().toLowerCase(Locale.US);
        if (s.startsWith("v")) s = s.substring(1);
        int cut = s.length();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!(Character.isDigit(c) || c == '.')) {
                cut = i;
                break;
            }
        }
        s = s.substring(0, cut);
        String[] parts = s.split("\\.");
        int[] out = new int[]{0, 0, 0};
        for (int i = 0; i < Math.min(3, parts.length); i++) {
            try { out[i] = Integer.parseInt(parts[i]); }
            catch (Exception ignored) {}
        }
        return out;
    }

    private static int compareVersions(String a, String b) {
        int[] va = parseVersion(a);
        int[] vb = parseVersion(b);
        for (int i = 0; i < 3; i++) {
            if (va[i] != vb[i]) return va[i] - vb[i];
        }
        return 0;
    }

    /**
     * Gate: garante a pergunta de atualizacao antes do payload
     * automatico. proceed roda depois da decisao (ou na hora,
     * se ja resolvido/sem update/offline). Se o usuario escolher
     * atualizar, proceed NAO roda nesta sessao (payload nao e
     * enviado; reenvio manual continua disponivel).
     */
    private void ensureUpdateGate(final Runnable proceed) {
        if (updateChosenThisSession) {
            logAction("update", "payload automatico segurado: "
                    + "atualizacao escolhida nesta sessao");
            return;
        }
        if (updateGateResolved) {
            if (proceed != null) proceed.run();
            return;
        }
        if (proceed != null) pendingAfterUpdateGate.add(proceed);
        if (updateGateInProgress) return;
        updateGateInProgress = true;
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String tag = "";
                String assetName = "";
                String assetUrl = "";
                String error = null;
                try {
                    String[] redirect =
                            checkUpdateViaRedirect(3500);
                    tag = redirect[0];
                    assetName = redirect[1];
                    assetUrl = redirect[2];
                } catch (Throwable e) {
                    error = e instanceof Exception
                            ? shortError((Exception) e)
                            : e.getClass().getSimpleName();
                }
                final String fTag = tag;
                final String fName = assetName;
                final String fUrl = assetUrl;
                final String fError = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        onUpdateGateResult(fTag, fName, fUrl,
                                fError);
                    }
                });
            }
        });
    }

    private void resolveUpdateGate(boolean runPending) {
        updateGateInProgress = false;
        updateGateResolved = true;
        java.util.List<Runnable> pending =
                new java.util.ArrayList<>(
                        pendingAfterUpdateGate);
        pendingAfterUpdateGate.clear();
        if (runPending) {
            for (Runnable r : pending) r.run();
        }
    }

    private void onUpdateGateResult(final String tag,
            final String assetName, final String assetUrl,
            String error) {
        String installed = installedVersionName();
        if (error != null || tag == null || tag.isEmpty()) {
            logAction("update", "checagem rapida antes do "
                    + "payload falhou (" + error
                    + "); seguindo normal");
            resolveUpdateGate(true);
            return;
        }
        prefs.edit().putLong("update_last_check_ms",
                System.currentTimeMillis()).apply();
        if (compareVersions(tag, installed) <= 0) {
            logAction("update", "checagem rapida antes do "
                    + "payload: em dia (" + installed + ")");
            resolveUpdateGate(true);
            return;
        }
        if (tag.equals(prefs.getString(
                "update_dismissed_tag", ""))) {
            logAction("update", "atualizacao " + tag
                    + " dispensada antes; seguindo sem "
                    + "perguntar");
            resolveUpdateGate(true);
            return;
        }
        logAction("update", "atualizacao " + tag
                + " disponivel; perguntando antes do payload");
        LinearLayout box = column();
        box.addView(text(getString(
                R.string.update_gate_body, tag, installed),
                15, TEXT, false));
        box.addView(text(getString(R.string.update_explain),
                13, MUTED, false));
        addChangelogView(box, tag);
        Dialog dialog = themedDialog(
                getString(R.string.update_gate_title, tag), box,
                new String[]{
                        getString(R.string.update_gate_now),
                        getString(
                                R.string.update_gate_continue)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        updateChosenThisSession = true;
                        logAction("update", "usuario escolheu "
                                + "atualizar para " + tag
                                + "; payload nao enviado "
                                + "nesta sessao");
                        resolveUpdateGate(false);
                        downloadUpdate(tag, assetName, assetUrl,
                                -1, "");
                    }
                }, new Runnable() {
                    @Override public void run() {
                        prefs.edit().putString(
                                "update_dismissed_tag", tag)
                                .apply();
                        logAction("update", "usuario escolheu "
                                + "continuar sem atualizar ("
                                + tag + " dispensada)");
                        resolveUpdateGate(true);
                    }
                }});
        dialog.setOnCancelListener(
                new android.content.DialogInterface
                        .OnCancelListener() {
                    @Override public void onCancel(
                            android.content.DialogInterface d) {
                        prefs.edit().putString(
                                "update_dismissed_tag", tag)
                                .apply();
                        logAction("update", "dialogo de "
                                + "atualizacao fechado; "
                                + "continuando sem atualizar");
                        resolveUpdateGate(true);
                    }
                });
    }


    /** Aba Sobre (em Mais): assinatura do mantenedor, links
     *  oficiais e transparencia. Sem secao de agradecimentos e
     *  sem apoio/Pix (decisao do Pedro). */
    private void showAboutDialog() {
        logAction("about", "aba Sobre aberta (v"
                + installedVersionName() + ")");
        LinearLayout box = column();
        // Mascote (galinha) na aba Sobre; nunca icone launcher.
        try {
            android.widget.ImageView mascot =
                    new android.widget.ImageView(this);
            // Mascote vem em base64 nos assets (texto no repo,
            // sem binario solto); decodifica aqui.
            java.io.InputStream in = getAssets()
                    .open("mascote_hen.png.b64");
            java.io.ByteArrayOutputStream raw =
                    new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[8192]; int n;
            while ((n = in.read(chunk)) > 0) raw.write(chunk, 0, n);
            in.close();
            byte[] png = android.util.Base64.decode(
                    raw.toString("UTF-8"), android.util.Base64.DEFAULT);
            mascot.setImageBitmap(android.graphics.BitmapFactory
                    .decodeByteArray(png, 0, png.length));
            mascot.setAdjustViewBounds(true);
            mascot.setScaleType(
                    android.widget.ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams mlp =
                    new LinearLayout.LayoutParams(dp(150), dp(189));
            mlp.gravity = Gravity.CENTER_HORIZONTAL;
            mascot.setLayoutParams(mlp);
            box.addView(mascot);
        } catch (Exception ignored) { }
        box.addView(text(getString(R.string.about_version,
                installedVersionName()), 18, TEXT, true));
        TextView sig = text(getString(
                R.string.about_signature), 14, TEXT, false);
        sig.setPadding(0, dp(6), 0, 0);
        box.addView(sig);
        TextView body = text(getString(R.string.about_body),
                13, MUTED, false);
        body.setPadding(0, dp(10), 0, 0);
        box.addView(body);
        Button githubBtn = ghostButton(getString(
                R.string.about_github));
        githubBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openExternalUrl("https://github.com/iPedriNNz"
                        + "/Hen-Companion", "github");
            }
        });
        box.addView(githubBtn);
        Button bugBtn = ghostButton(getString(
                R.string.about_report_bug));
        bugBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openExternalUrl("https://github.com/iPedriNNz"
                        + "/Hen-Companion/issues/new"
                        + "?template=01-bug.yml", "report_bug");
            }
        });
        box.addView(bugBtn);
        Button compatBtn = ghostButton(getString(
                R.string.about_report_compat));
        compatBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                openExternalUrl("https://github.com/iPedriNNz"
                        + "/Hen-Companion/issues/new"
                        + "?template=02-compatibilidade.yml",
                        "report_compat");
            }
        });
        box.addView(compatBtn);
        final Dialog[] holder = new Dialog[1];
        Button updateBtn = ghostButton(getString(
                R.string.update_check));
        updateBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                checkForUpdate(true);
            }
        });
        box.addView(updateBtn);
        TextView license = text(getString(
                R.string.about_license_ai), 12, MUTED, false);
        license.setPadding(0, dp(14), 0, 0);
        box.addView(license);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.addView(box);
        scroll.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(520)));
        holder[0] = themedDialog(getString(R.string.about_title),
                scroll,
                new String[]{getString(R.string.close)},
                new Runnable[]{null});
    }

    private void openExternalUrl(String url, String what) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW,
                    Uri.parse(url));
            startActivity(intent);
            logAction("about", "link aberto: " + what);
        } catch (Exception e) {
            logAction("about", "falha ao abrir link " + what
                    + ": " + shortError(e));
            toast(getString(R.string.about_open_failed));
        }
    }

    /**
     * Changelog da versao nova dentro do dialogo de
     * atualizacao: busca o CHANGELOG.md cru do repositorio
     * oficial (sem api.github.com, sem limite de 60/h) com
     * timeout curto, recorta a secao da tag e mostra rolavel.
     * Assincrono: nunca segura o dialogo, o download nem o
     * payload; falhou, mostra texto honesto e loga.
     */
    private void addChangelogView(LinearLayout box,
            final String tag) {
        TextView title = text(getString(
                R.string.update_changelog_title), 13, TEXT, true);
        title.setPadding(0, dp(14), 0, dp(6));
        box.addView(title);
        final TextView body = text(getString(
                R.string.update_changelog_loading), 13, MUTED,
                false);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.addView(body);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(180)));
        box.addView(scroll);
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String section = null;
                String error = null;
                try {
                    section = fetchChangelogSection(tag, 4000);
                } catch (Throwable e) {
                    error = e instanceof Exception
                            ? shortError((Exception) e)
                            : e.getClass().getSimpleName();
                }
                final String fSection = section;
                final String fError = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (fSection != null
                                && !fSection.trim().isEmpty()) {
                            body.setText(fSection.trim());
                            logAction("update",
                                    "changelog de " + tag
                                            + " carregado no"
                                            + " dialogo");
                        } else {
                            body.setText(getString(R.string
                                    .update_changelog_unavailable));
                            logAction("update",
                                    "changelog de " + tag
                                            + " nao carregou ("
                                            + fError
                                            + "); dialogo segue"
                                            + " normal");
                        }
                    }
                });
            }
        });
    }

    private String fetchChangelogSection(String tag,
            int timeoutMs) throws Exception {
        java.net.HttpURLConnection conn = null;
        try {
            java.net.URL url = new java.net.URL(
                    "https://raw.githubusercontent.com/"
                            + "iPedriNNz/Hen-Companion/main"
                            + "/CHANGELOG.md");
            conn = (java.net.HttpURLConnection)
                    url.openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent",
                    "HEN-Companion-Android");
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new java.io.IOException(
                        "changelog HTTP " + code);
            }
            java.io.InputStream in = conn.getInputStream();
            java.io.ByteArrayOutputStream out =
                    new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > 256 * 1024) break;
            }
            in.close();
            String md = new String(out.toByteArray(),
                    StandardCharsets.UTF_8);
            String heading = "## " + tag;
            int start = md.indexOf(heading);
            if (start < 0) {
                throw new java.io.IOException(
                        "secao " + tag + " nao encontrada");
            }
            int lineEnd = md.indexOf('\n', start);
            int end = md.indexOf("\n## ", start + heading.length());
            String section = md.substring(
                    lineEnd >= 0 ? lineEnd + 1 : start,
                    end >= 0 ? end : md.length());
            // Markdown cru vira texto legivel no dialogo.
            section = section.replace("**", "")
                    .replace("`", "");
            if (section.trim().length() > 6000) {
                section = section.trim().substring(0, 6000)
                        + "\n...";
            }
            return section;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private void checkForUpdate(final boolean manual) {
        if (updateChecking) {
            if (manual) toast(getString(R.string.update_checking));
            return;
        }
        // Automática no máximo 1x a cada 6 h (persistido);
        // manual sempre pode. Isso também poupa a API do GitHub.
        if (!manual) {
            long last = prefs.getLong("update_last_check_ms", 0);
            if (System.currentTimeMillis() - last
                    < 6L * 60 * 60 * 1000) {
                return;
            }
        }
        updateChecking = true;
        if (manual) toast(getString(R.string.update_checking));
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String tag = "";
                String assetName = "";
                String assetUrl = "";
                long assetSize = -1;
                String assetDigest = "";
                String error = null;
                String via = "";
                try {
                    // Caminho principal SEM api.github.com: a
                    // página releases/latest redireciona pra
                    // releases/tag/vX.Y.Z. Sem limite de 60/h da
                    // API sem login (que devolvia HTTP 403).
                    String[] redirect = checkUpdateViaRedirect(8000);
                    tag = redirect[0];
                    assetName = redirect[1];
                    assetUrl = redirect[2];
                    via = "redirect";
                } catch (Throwable redirectError) {
                    // Reserva: API oficial (traz tamanho/digest).
                    try {
                        String[] api = checkUpdateViaApi();
                        tag = api[0];
                        assetName = api[1];
                        assetUrl = api[2];
                        assetSize = Long.parseLong(api[3]);
                        assetDigest = api[4];
                        via = "api";
                    } catch (Throwable apiError) {
                        error = apiError instanceof Exception
                                ? shortError((Exception) apiError)
                                : apiError.getClass()
                                        .getSimpleName();
                        logAction("update",
                                "redirect falhou: "
                                + (redirectError instanceof Exception
                                        ? shortError((Exception)
                                                redirectError)
                                        : redirectError.getClass()
                                                .getSimpleName()));
                    }
                }
                prefs.edit().putLong("update_last_check_ms",
                        System.currentTimeMillis()).apply();
                if (error == null) {
                    logAction("update",
                            "checagem via " + via + ": " + tag);
                }
                updateChecking = false;
                final String fTag = tag;
                final String fName = assetName;
                final String fUrl = assetUrl;
                final long fSize = assetSize;
                final String fDigest = assetDigest;
                final String fError = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        onUpdateCheckResult(manual, fTag, fName,
                                fUrl, fSize, fDigest, fError);
                    }
                });
            }
        });
    }

    /** Tag da última release pelo redirect de releases/latest,
     *  sem api.github.com (sem limite de requisições). O asset
     *  segue a convenção de todas as releases:
     *  hen-companion-<tag>.apk. Tamanho/digest desconhecidos
     *  neste caminho: a verificação é pacote + versão +
     *  assinatura antes de oferecer instalar. */
    private String[] checkUpdateViaRedirect(int timeoutMs)
            throws Exception {
        java.net.HttpURLConnection conn = null;
        try {
            java.net.URL url = new java.net.URL(
                    "https://github.com/iPedriNNz/Hen-Companion"
                            + "/releases/latest");
            conn = (java.net.HttpURLConnection)
                    url.openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("User-Agent",
                    "HEN-Companion-Android");
            int code = conn.getResponseCode();
            String location = conn.getHeaderField("Location");
            if ((code != 301 && code != 302 && code != 307
                    && code != 308) || location == null) {
                throw new java.io.IOException(
                        "redirect HTTP " + code);
            }
            String marker = "/releases/tag/";
            int at = location.indexOf(marker);
            if (at < 0) {
                throw new java.io.IOException(
                        "redirect sem tag");
            }
            String tag = location.substring(at + marker.length());
            int cut = tag.length();
            for (int i = 0; i < tag.length(); i++) {
                char c = tag.charAt(i);
                if (c == '/' || c == '?' || c == '#') {
                    cut = i;
                    break;
                }
            }
            tag = java.net.URLDecoder.decode(
                    tag.substring(0, cut), "UTF-8").trim();
            if (!tag.matches("v[0-9]+(\\.[0-9]+){1,3}")) {
                throw new java.io.IOException(
                        "tag inesperada: " + tag);
            }
            String assetName = "hen-companion-" + tag + ".apk";
            String assetUrl = "https://github.com/iPedriNNz/"
                    + "Hen-Companion/releases/download/"
                    + tag + "/" + assetName;
            return new String[]{tag, assetName, assetUrl};
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** Reserva via api.github.com (limite 60/h sem login pode
     *  dar HTTP 403; por isso é só reserva). */
    private String[] checkUpdateViaApi() throws Exception {
        java.net.HttpURLConnection conn = null;
        try {
            java.net.URL url = new java.net.URL(
                    "https://api.github.com/repos/"
                            + "iPedriNNz/Hen-Companion"
                            + "/releases/latest");
            conn = (java.net.HttpURLConnection)
                    url.openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept",
                    "application/vnd.github+json");
            conn.setRequestProperty("User-Agent",
                    "HEN-Companion-Android");
            int code = conn.getResponseCode();
            if (code != 200) {
                throw new java.io.IOException(
                        "GitHub HTTP " + code);
            }
            String body = new String(readAll(
                    conn.getInputStream()),
                    StandardCharsets.UTF_8);
            org.json.JSONObject json =
                    new org.json.JSONObject(body);
            String tag = json.optString("tag_name", "");
            String assetName = "";
            String assetUrl = "";
            long assetSize = -1;
            String assetDigest = "";
            org.json.JSONArray assets =
                    json.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    org.json.JSONObject a =
                            assets.optJSONObject(i);
                    if (a == null) continue;
                    String name = a.optString("name", "");
                    String dl = a.optString(
                            "browser_download_url", "");
                    if (name.toLowerCase(Locale.US)
                                    .endsWith(".apk")
                            && dl.startsWith(
                                    "https://github.com/"
                                    + "iPedriNNz/"
                                    + "Hen-Companion/"
                                    + "releases/download/")) {
                        assetName = name;
                        assetUrl = dl;
                        assetSize = a.optLong("size", -1);
                        assetDigest = a.optString("digest", "");
                        break;
                    }
                }
            }
            if (tag.isEmpty()) {
                throw new java.io.IOException("release sem tag");
            }
            return new String[]{tag, assetName, assetUrl,
                    String.valueOf(assetSize), assetDigest};
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private void onUpdateCheckResult(boolean manual, String tag,
            final String assetName, final String assetUrl,
            final long assetSize, final String assetDigest,
            String error) {
        String installed = installedVersionName();
        if (error != null) {
            logAction("update",
                    "checagem falhou: " + error);
            ErrorLog.record(this, "update", error);
            if (manual) {
                toast(getString(R.string.update_failed_friendly));
            }
            return;
        }
        int cmp = compareVersions(tag, installed);
        logAction("update", "release oficial " + tag
                + " · instalada " + installed
                + (cmp > 0 ? " · atualizacao disponivel"
                        : " · em dia"));
        if (cmp <= 0) {
            if (manual) {
                toast(getString(R.string.update_uptodate,
                        installed));
            }
            return;
        }
        if (!manual && tag.equals(prefs.getString(
                "update_dismissed_tag", ""))) {
            return; // dispensada: sem nag
        }
        LinearLayout box = column();
        box.addView(text(getString(R.string.update_available,
                tag, installed), 15, TEXT, false));
        box.addView(text(getString(R.string.update_explain),
                13, MUTED, false));
        addChangelogView(box, tag);
        final String fTag = tag;
        themedDialog(getString(R.string.update_title), box,
                new String[]{getString(R.string.update_now),
                        getString(R.string.update_later)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        if (assetUrl.isEmpty()) {
                            toast(getString(
                                    R.string.update_no_asset));
                            logAction("update",
                                    "release " + fTag
                                            + " sem APK oficial");
                            return;
                        }
                        downloadUpdate(fTag, assetName, assetUrl,
                                assetSize, assetDigest);
                    }
                }, new Runnable() {
                    @Override public void run() {
                        prefs.edit().putString(
                                "update_dismissed_tag", fTag)
                                .apply();
                        logAction("update",
                                "atualizacao " + fTag
                                        + " dispensada");
                    }
                }});
    }

    private void downloadUpdate(final String tag,
            final String assetName,
            final String assetUrl, final long assetSize,
            final String assetDigest) {
        if (updateDownloading) return;
        updateDownloading = true;
        // Antes de baixar/oferecer instalar: encerra limpo as
        // conexoes com o PS4 (sem sessao fantasma no GoldHEN).
        disconnectAll("atualizacao do app");
        final TextView status = text(getString(
                R.string.update_downloading, assetName),
                14, TEXT, false);
        final ProgressBar bar = progressBar(0);
        LinearLayout box = column();
        box.addView(status);
        box.addView(bar);
        final Dialog dialog = themedDialog(
                getString(R.string.update_title), box,
                new String[]{getString(R.string.close)},
                new Runnable[]{null});
        logAction("update", "baixando " + assetName
                + " da release oficial");
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String error = null;
                File dest = null;
                try {
                    File dir = new File(getCacheDir(), "share");
                    if (!dir.exists()) dir.mkdirs();
                    File part = new File(dir,
                            "hen-companion-update.apk.part");
                    dest = new File(dir,
                            "hen-companion-update.apk");
                    java.net.HttpURLConnection conn =
                            (java.net.HttpURLConnection)
                                    new java.net.URL(assetUrl)
                                            .openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(30000);
                    conn.setInstanceFollowRedirects(true);
                    conn.setRequestProperty("User-Agent",
                            "HEN-Companion-Android");
                    int code = conn.getResponseCode();
                    if (code != 200) {
                        throw new java.io.IOException(
                                "download HTTP " + code);
                    }
                    java.security.MessageDigest sha =
                            java.security.MessageDigest
                                    .getInstance("SHA-256");
                    long got = 0;
                    if (assetSize <= 0) {
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                bar.setIndeterminate(true);
                            }
                        });
                    }
                    InputStream in = conn.getInputStream();
                    FileOutputStream out =
                            new FileOutputStream(part);
                    byte[] buf = new byte[65536];
                    int n;
                    long lastUi = 0;
                    while ((n = in.read(buf)) != -1) {
                        out.write(buf, 0, n);
                        sha.update(buf, 0, n);
                        got += n;
                        long now = System.currentTimeMillis();
                        if (now - lastUi > 300) {
                            lastUi = now;
                            final long gotNow = got;
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    if (assetSize > 0) {
                                        int pct = (int) Math.min(
                                                100, gotNow * 100
                                                        / assetSize);
                                        bar.setIndeterminate(false);
                                        bar.setMax(100);
                                        bar.setProgress(pct);
                                        status.setText(getString(
                                                R.string
                                                .update_downloading_pct,
                                                pct));
                                    } else {
                                        status.setText(getString(
                                                R.string
                                                .update_downloading_mb,
                                                mb(gotNow)));
                                    }
                                }
                            });
                        }
                    }
                    out.flush();
                    out.close();
                    in.close();
                    conn.disconnect();
                    if (assetSize > 0 && got != assetSize) {
                        throw new java.io.IOException(
                                "tamanho " + got + " != "
                                        + assetSize);
                    }
                    if (assetDigest != null
                            && assetDigest.startsWith("sha256:")) {
                        StringBuilder hex = new StringBuilder();
                        for (byte b : sha.digest()) {
                            hex.append(String.format(
                                    Locale.US, "%02x", b));
                        }
                        if (!hex.toString().equalsIgnoreCase(
                                assetDigest.substring(7))) {
                            throw new java.io.IOException(
                                    "SHA-256 nao confere");
                        }
                    }
                    verifyUpdateArchive(part, tag);
                    if (dest.exists()) dest.delete();
                    if (!part.renameTo(dest)) {
                        throw new java.io.IOException(
                                "nao consegui finalizar o arquivo");
                    }
                    logAction("update", "download verificado: "
                            + assetName + " (" + mb(got) + ")");
                } catch (Throwable e) {
                    error = e instanceof Exception
                            ? shortError((Exception) e)
                            : e.getClass().getSimpleName();
                    ErrorLog.record(MainActivity.this,
                            "update", error);
                    logAction("update",
                            "download falhou: " + error);
                } finally {
                    updateDownloading = false;
                }
                final String fError = error;
                final File fDest = dest;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        try { dialog.dismiss(); }
                        catch (Exception ignored) {}
                        if (fError != null || fDest == null
                                || !fDest.exists()) {
                            toast(getString(
                                    R.string
                                    .update_failed_friendly));
                            return;
                        }
                        promptInstallUpdate(fDest);
                    }
                });
            }
        });
    }

    /** Sem tamanho/digest (caminho redirect), a conferência é:
     *  o arquivo é um APK válido, do mesmo pacote, com a versão
     *  da tag e a MESMA assinatura do app instalado. Qualquer
     *  divergência recusa antes de oferecer instalar. */
    private void verifyUpdateArchive(File apk, String tag)
            throws Exception {
        android.content.pm.PackageManager pm =
                getPackageManager();
        int flags = android.os.Build.VERSION.SDK_INT >= 28
                ? android.content.pm.PackageManager
                        .GET_SIGNING_CERTIFICATES
                : android.content.pm.PackageManager
                        .GET_SIGNATURES;
        android.content.pm.PackageInfo archive =
                pm.getPackageArchiveInfo(apk.getAbsolutePath(),
                        flags);
        if (archive == null) {
            throw new java.io.IOException(
                    "APK baixado nao e um pacote valido");
        }
        if (!getPackageName().equals(archive.packageName)) {
            throw new java.io.IOException(
                    "pacote divergente: " + archive.packageName);
        }
        if (compareVersions(archive.versionName, tag) != 0) {
            throw new java.io.IOException("versao do APK "
                    + archive.versionName + " != tag " + tag);
        }
        android.content.pm.PackageInfo installed =
                pm.getPackageInfo(getPackageName(), flags);
        java.util.Set<String> mine = signingDigests(installed);
        java.util.Set<String> theirs = signingDigests(archive);
        if (mine.isEmpty() || theirs.isEmpty()
                || !mine.equals(theirs)) {
            throw new java.io.IOException(
                    "assinatura do APK nao confere");
        }
        logAction("update", "APK conferido: pacote, versao "
                + archive.versionName + " e assinatura OK");
    }

    private java.util.Set<String> signingDigests(
            android.content.pm.PackageInfo info) throws Exception {
        java.util.Set<String> out = new java.util.HashSet<>();
        android.content.pm.Signature[] sigs = null;
        if (android.os.Build.VERSION.SDK_INT >= 28
                && info.signingInfo != null) {
            sigs = info.signingInfo.getApkContentsSigners();
        }
        if (sigs == null) sigs = info.signatures;
        if (sigs == null) return out;
        java.security.MessageDigest sha =
                java.security.MessageDigest.getInstance("SHA-256");
        for (android.content.pm.Signature sig : sigs) {
            byte[] digest = sha.digest(sig.toByteArray());
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format(Locale.US, "%02x", b));
            }
            out.add(hex.toString());
        }
        return out;
    }

    /** Nunca instala sozinho: explica a permissao e abre o
     *  instalador do Android so com o toque do usuario. */
    private void promptInstallUpdate(final File apk) {
        LinearLayout box = column();
        box.addView(text(getString(R.string.update_ready),
                15, TEXT, false));
        themedDialog(getString(R.string.update_title), box,
                new String[]{getString(R.string.update_install),
                        getString(R.string.cancel)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        disconnectAll("abrir instalador");
                        installUpdateApk(apk);
                    }
                }, new Runnable() {
                    @Override public void run() {
                        // Cancelou a instalacao: reconecta.
                        logAction("update", "instalacao "
                                + "cancelada; reconectando");
                        if (!ip().isEmpty()) {
                            connectAndLoadProfile();
                        }
                    }
                }});
    }

    private void installUpdateApk(File apk) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26
                    && !getPackageManager()
                            .canRequestPackageInstalls()) {
                LinearLayout box = column();
                box.addView(text(getString(
                        R.string.update_permission_explain),
                        14, TEXT, false));
                themedDialog(getString(R.string.update_title),
                        box,
                        new String[]{getString(
                                        R.string.update_open_settings),
                                getString(R.string.cancel)},
                        new Runnable[]{new Runnable() {
                            @Override public void run() {
                                try {
                                    Intent i = new Intent(
                                            android.provider.Settings
                                                    .ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                            Uri.parse("package:"
                                                    + getPackageName()));
                                    startActivity(i);
                                    logAction("update",
                                            "permissao de instalar"
                                                    + " pedida nas"
                                                    + " configuracoes");
                                } catch (Exception e) {
                                    toast(shortError(e));
                                }
                            }
                        }, null});
                return;
            }
            Uri uri = Uri.parse("content://"
                    + "br.com.ps4companion.poc.share/"
                    + apk.getName());
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri,
                    "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            logAction("update",
                    "instalador do Android aberto pelo usuario");
        } catch (Throwable e) {
            String msg = e instanceof Exception
                    ? shortError((Exception) e)
                    : e.getClass().getSimpleName();
            ErrorLog.record(this, "update", msg);
            toast(getString(R.string.update_failed, msg));
        }
    }

    /** Configurações rápidas: notificações (abrir jogo /
     *  instalação) com preferência salva; tema e idioma seguem
     *  em Sistema. */
    private void showSettingsDialog() {
        LinearLayout box = column();
        final CheckBox notifyLaunch = new CheckBox(this);
        notifyLaunch.setText(getString(R.string.settings_notify_launch));
        notifyLaunch.setTextColor(TEXT);
        notifyLaunch.setTextSize(15);
        notifyLaunch.setChecked(prefs.getBoolean("notify_launch", true));
        notifyLaunch.setPadding(0, dp(8), 0, dp(8));
        notifyLaunch.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        prefs.edit().putBoolean("notify_launch",
                                checked).apply();
                        if (checked) ensureNotificationPermission();
                    }
                });
        box.addView(notifyLaunch);
        final CheckBox notifyInstall = new CheckBox(this);
        notifyInstall.setText(getString(R.string.settings_notify_install));
        notifyInstall.setTextColor(TEXT);
        notifyInstall.setTextSize(15);
        notifyInstall.setChecked(prefs.getBoolean("notify_install", true));
        notifyInstall.setPadding(0, dp(8), 0, dp(8));
        notifyInstall.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        prefs.edit().putBoolean("notify_install",
                                checked).apply();
                        if (checked) ensureNotificationPermission();
                    }
                });
        box.addView(notifyInstall);
        final CheckBox notifyOverheat = new CheckBox(this);
        notifyOverheat.setText(getString(
                R.string.settings_notify_overheat));
        notifyOverheat.setTextColor(TEXT);
        notifyOverheat.setTextSize(15);
        notifyOverheat.setChecked(prefs.getBoolean(
                "notify_overheat", true));
        notifyOverheat.setPadding(0, dp(8), 0, dp(8));
        notifyOverheat.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        prefs.edit().putBoolean("notify_overheat",
                                checked).apply();
                        if (checked) {
                            ensureNotificationPermission();
                            // Rearma: se ja esta quente, o proximo
                            // monitoramento dispara de verdade.
                            overheatWasHot = false;
                        }
                    }
                });
        box.addView(notifyOverheat);
        final CheckBox keepAlive = new CheckBox(this);
        keepAlive.setText(getString(R.string.settings_keep_alive));
        keepAlive.setTextColor(TEXT);
        keepAlive.setTextSize(15);
        keepAlive.setChecked(prefs.getBoolean(
                "keep_alive_background", false));
        keepAlive.setPadding(0, dp(8), 0, dp(8));
        keepAlive.setOnCheckedChangeListener(
                new android.widget.CompoundButton
                        .OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(
                            android.widget.CompoundButton b,
                            boolean checked) {
                        prefs.edit().putBoolean(
                                "keep_alive_background",
                                checked).apply();
                        if (checked) {
                            ensureNotificationPermission();
                            KeepAliveService.start(
                                    MainActivity.this);
                            logAction("background",
                                    "segundo plano ligado"
                                            + " pelo usuario");
                            offerBatteryExemptionOnce();
                        } else {
                            KeepAliveService.stop(
                                    MainActivity.this);
                            logAction("background",
                                    "segundo plano desligado"
                                            + " pelo usuario");
                        }
                    }
                });
        box.addView(keepAlive);
        box.addView(text(getString(
                R.string.settings_keep_alive_hint), 12, MUTED,
                false));
        // Intervalo da sincronizacao automatica da biblioteca
        // (so biblioteca, leve): desligado/1/2/5/10 min, padrao
        // 1 min. Vale app aberto e segundo plano.
        box.addView(text(getString(
                R.string.settings_library_sync), 13, TEXT, true));
        box.addView(text(getString(
                R.string.settings_library_sync_hint), 12, MUTED,
                false));
        final int[] syncOptions = {0, 1, 2, 5, 10};
        final java.util.List<Button> syncButtons =
                new java.util.ArrayList<>();
        for (final int minutes : syncOptions) {
            Button b = ghostButton("");
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.edit().putInt("library_sync_minutes",
                            minutes).apply();
                    logAction("library",
                            "intervalo de sincronizacao da "
                                    + "biblioteca: "
                                    + (minutes == 0
                                            ? "desligado"
                                            : minutes + " min"));
                    for (int i = 0; i < syncButtons.size();
                            i++) {
                        syncButtons.get(i).setText(
                                librarySyncOptionLabel(
                                        syncOptions[i]));
                    }
                    restartLibraryAutoSync();
                }
            });
            b.setText(librarySyncOptionLabel(minutes));
            syncButtons.add(b);
            box.addView(b);
        }
        final TextView batteryStatus = text(
                batteryStatusText(), 13, TEXT, false);
        batteryStatus.setPadding(0, dp(8), 0, 0);
        box.addView(batteryStatus);
        Button batteryBtn = ghostButton(getString(
                R.string.settings_battery_button));
        batteryBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                requestBatteryExemption();
            }
        });
        box.addView(batteryBtn);
        box.addView(text(getString(
                R.string.settings_battery_hint), 12, MUTED,
                false));
        // Unidade de temperatura: padrao \u00b0F em ingles,
        // \u00b0C nos demais; escolha manual salva e logada.
        // Limiar continua guardado em Celsius por dentro.
        box.addView(text(getString(
                R.string.settings_temp_unit), 13, TEXT, true));
        box.addView(text(getString(
                R.string.settings_temp_unit_hint), 12, MUTED,
                false));
        final TextView thresholdLabel = text("", 13, MUTED,
                false);
        final EditText thresholdField = inputField("75",
                InputType.TYPE_CLASS_NUMBER);
        final boolean[] thresholdGuard = {false};
        final Runnable refreshThresholdUi = new Runnable() {
            @Override public void run() {
                thresholdLabel.setText(getString(
                        R.string.settings_overheat_threshold,
                        TempUnit.unitLabel(MainActivity.this),
                        TempUnit.thresholdMinDisplay(
                                MainActivity.this),
                        TempUnit.thresholdMaxDisplay(
                                MainActivity.this)));
                thresholdGuard[0] = true;
                thresholdField.setText(String.valueOf(
                        TempUnit.displayValue(
                                MainActivity.this,
                                prefs.getInt(
                                        "overheat_threshold_c",
                                        75))));
                thresholdGuard[0] = false;
            }
        };
        final java.util.List<Button> unitButtons =
                new java.util.ArrayList<>();
        final String[][] unitOptions = {
                {"c", "\u00b0C"},
                {"f", "\u00b0F"}};
        for (final String[] opt : unitOptions) {
            Button b = ghostButton("");
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.edit().putString("temp_unit", opt[0])
                            .apply();
                    logAction("settings",
                            "unidade de temperatura: "
                                    + opt[1]);
                    for (int i = 0; i < unitButtons.size();
                            i++) {
                        boolean sel = unitOptions[i][0].equals(
                                TempUnit.fahrenheit(
                                        MainActivity.this)
                                        ? "f" : "c");
                        unitButtons.get(i).setText(
                                (sel ? "\u25cf  "
                                        : "\u25cb  ")
                                        + unitOptions[i][1]);
                    }
                    refreshThresholdUi.run();
                    updateTemperatureUi(payloadTempC,
                            payloadSocTempC, payloadActive);
                }
            });
            boolean sel = opt[0].equals(
                    TempUnit.fahrenheit(this) ? "f" : "c");
            b.setText((sel ? "\u25cf  " : "\u25cb  ") + opt[1]);
            unitButtons.add(b);
            box.addView(b);
        }
        box.addView(thresholdLabel);
        refreshThresholdUi.run();
        thresholdField.addTextChangedListener(
                new android.text.TextWatcher() {
                    @Override public void beforeTextChanged(
                            CharSequence t, int a, int b, int c) {}
                    @Override public void onTextChanged(
                            CharSequence t, int a, int b, int c) {}
                    @Override public void afterTextChanged(
                            android.text.Editable e) {
                        if (thresholdGuard[0]) return;
                        try {
                            int shown = Integer.parseInt(
                                    e.toString().trim());
                            int th = TempUnit.toCelsius(
                                    MainActivity.this, shown);
                            if (th >= 50 && th <= 100) {
                                prefs.edit().putInt(
                                        "overheat_threshold_c", th)
                                        .apply();
                                overheatWasHot = false;
                            }
                        } catch (Exception ignored) {}
                    }
                });
        box.addView(thresholdField);
        box.addView(text(getString(R.string.settings_notify_hint),
                12, MUTED, false));
        // Tema e idioma moram em Configuracoes (nao em Sistema/
        // monitoramento, pedido do Pedro).
        box.addView(text(getString(R.string.theme_section), 13,
                TEXT, true));
        String currentThemeS = prefs.getString("theme", "ps5");
        String[][] themeOptionsS = {
                {"ps5", getString(R.string.theme_ps5)},
                {"ps4", getString(R.string.theme_ps4)},
                {"vice", getString(R.string.theme_vice)}};
        for (String[] opt : themeOptionsS) {
            final String code = opt[0];
            Button b = ghostButton((code.equals(currentThemeS)
                    ? "\u25cf  " : "\u25cb  ") + opt[1]);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.edit().putString("theme", code).apply();
                    recreate();
                }
            });
            box.addView(b);
        }
        box.addView(text(getString(R.string.language_section), 13,
                TEXT, true));
        String currentLangS = prefs.getString("language", "auto");
        String[][] langOptionsS = {
                {"auto", getString(R.string.language_auto)},
                {"pt", getString(R.string.language_pt)},
                {"en", getString(R.string.language_en)},
                {"es", getString(R.string.language_es)},
                {"pl", getString(R.string.language_pl)}};
        for (String[] opt : langOptionsS) {
            final String code = opt[0];
            Button b = ghostButton((code.equals(currentLangS)
                    ? "\u25cf  " : "\u25cb  ") + opt[1]);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    prefs.edit().putString("language", code).apply();
                    recreate();
                }
            });
            box.addView(b);
        }
        Button systemBtn = ghostButton(getString(R.string.go_system));
        final Dialog[] holder = new Dialog[1];
        systemBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                showPage(4);
            }
        });
        box.addView(systemBtn);
        ScrollView settingsScroll = new ScrollView(this);
        settingsScroll.setVerticalScrollBarEnabled(true);
        settingsScroll.setScrollbarFadingEnabled(false);
        settingsScroll.addView(box);
        settingsScroll.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(520)));
        holder[0] = themedDialog(getString(R.string.settings_title),
                settingsScroll,
                new String[]{getString(R.string.save),
                        getString(R.string.cancel)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        prefs.edit()
                                .putBoolean("notify_launch",
                                        notifyLaunch.isChecked())
                                .putBoolean("notify_install",
                                        notifyInstall.isChecked())
                                .putBoolean("notify_overheat",
                                        notifyOverheat.isChecked())
                                .putBoolean("keep_alive_background",
                                        keepAlive.isChecked())
                                .apply();
                        if (keepAlive.isChecked()) {
                            KeepAliveService.start(
                                    MainActivity.this);
                        } else {
                            KeepAliveService.stop(
                                    MainActivity.this);
                        }
                        try {
                            int th = TempUnit.toCelsius(
                                    MainActivity.this,
                                    Integer.parseInt(thresholdField
                                            .getText().toString()
                                            .trim()));
                            if (th >= 50 && th <= 100) {
                                prefs.edit().putInt(
                                        "overheat_threshold_c", th)
                                        .apply();
                            }
                        } catch (Exception ignored) {}
                        if (notifyLaunch.isChecked()
                                || notifyInstall.isChecked()
                                || notifyOverheat.isChecked()) {
                            ensureNotificationPermission();
                        }
                    }
                }, null});
    }

    /** Bateria: sem liberação da otimização, fabricantes
     *  (Samsung em especial) matam o segundo plano. Estado
     *  mostrado nas Configurações; pedido só por toque do
     *  usuário ou oferta única ao ligar o segundo plano. */
    private boolean batteryUnrestricted() {
        try {
            android.os.PowerManager pm = (android.os.PowerManager)
                    getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(
                    getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private String batteryStatusText() {
        return getString(batteryUnrestricted()
                ? R.string.settings_battery_unrestricted
                : R.string.settings_battery_restricted);
    }

    private void requestBatteryExemption() {
        if (batteryUnrestricted()) {
            toast(getString(
                    R.string.settings_battery_unrestricted));
            return;
        }
        try {
            Intent i = new Intent(android.provider.Settings
                    .ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
            logAction("background",
                    "liberacao de bateria pedida ao sistema");
        } catch (Exception e) {
            try {
                startActivity(new Intent(android.provider.Settings
                        .ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception ignored) {
                toast(getString(
                        R.string.settings_battery_failed));
            }
        }
    }

    /** Aviso unico da v0.19.1: recomenda ativar as notificacoes
     *  em segundo plano e liberar o uso irrestrito de bateria,
     *  com um botao para cada coisa e opcao de negar (Agora nao).
     *  Negar nao trava nada e nao insiste: so aparece uma vez.
     *  Se os dois ja estiverem ativos, nem aparece. */
    private void showBackgroundRecommendationOnce() {
        if (isFinishing()) return;
        boolean bgOn = prefs.getBoolean(
                "keep_alive_background", false);
        boolean battOk = batteryUnrestricted();
        if (prefs.getBoolean("bg_recommend_shown_45", false)) {
            return;
        }
        prefs.edit().putBoolean("bg_recommend_shown_45", true)
                .apply();
        if (bgOn && battOk) return;
        LinearLayout box = column();
        box.addView(text(getString(
                R.string.bg_recommend_body), 14, TEXT, false));
        final Button bgBtn = ghostButton(getString(bgOn
                ? R.string.bg_recommend_bg_done
                : R.string.bg_recommend_bg_button));
        bgBtn.setEnabled(!bgOn);
        bgBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().putBoolean(
                        "keep_alive_background", true).apply();
                ensureNotificationPermission();
                KeepAliveService.start(MainActivity.this);
                logAction("background",
                        "segundo plano ligado pelo aviso");
                bgBtn.setText(getString(
                        R.string.bg_recommend_bg_done));
                bgBtn.setEnabled(false);
            }
        });
        box.addView(bgBtn);
        final Button battBtn = ghostButton(getString(battOk
                ? R.string.bg_recommend_battery_done
                : R.string.bg_recommend_battery_button));
        battBtn.setEnabled(!battOk);
        battBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                logAction("background",
                        "liberacao de bateria pedida pelo aviso");
                requestBatteryExemption();
            }
        });
        box.addView(battBtn);
        themedDialog(getString(R.string.bg_recommend_title), box,
                new String[]{getString(
                        R.string.bg_recommend_decline)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        logAction("background",
                                "aviso de segundo plano dispensado");
                    }
                }});
    }

    /** Oferta única (nunca insiste) ao ligar o segundo plano. */
    private void offerBatteryExemptionOnce() {
        if (batteryUnrestricted()
                || prefs.getBoolean(
                        "battery_offer_shown", false)) {
            return;
        }
        prefs.edit().putBoolean("battery_offer_shown", true)
                .apply();
        LinearLayout box = column();
        box.addView(text(getString(
                R.string.settings_battery_offer), 14, TEXT,
                false));
        themedDialog(getString(R.string.settings_title), box,
                new String[]{getString(
                                R.string.settings_battery_button),
                        getString(R.string.update_later)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        requestBatteryExemption();
                    }
                }, null});
    }

    /** Permissão de notificação (Android 13+), pedida com
     *  contexto: ao abrir um jogo ou ligar a preferência. */
    private void ensureNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(
                        "android.permission.POST_NOTIFICATIONS")
                        != android.content.pm.PackageManager
                                .PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    "android.permission.POST_NOTIFICATIONS"}, 4202);
        }
    }

    /** Notificação simples do app (canal próprio). Respeita a
     *  preferência indicada; sem permissão, não insiste. */
    private void notifyUser(String prefKey, String title, String body,
                            int id) {
        notifyUser(prefKey, title, body, id, null);
    }

    /** Notificacao com capa do jogo (imagem grande + icone
     *  grande) quando houver capa em cache; sem capa, normal
     *  com o icone do app. A preferencia liga/desliga a
     *  notificacao inteira (ex.: abrir jogo), nao so a capa. */
    private void notifyUser(String prefKey, String title, String body,
                            int id, Bitmap cover) {
        notifyUser(prefKey, title, body, id, cover, false);
    }

    private void notifyUser(String prefKey, String title, String body,
                            int id, Bitmap cover, boolean high) {
        if (!prefs.getBoolean(prefKey, true)) return;
        try {
            android.app.NotificationManager nm =
                    (android.app.NotificationManager) getSystemService(
                            Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (android.os.Build.VERSION.SDK_INT
                    >= android.os.Build.VERSION_CODES.O) {
                android.app.NotificationChannel channel =
                        new android.app.NotificationChannel(
                                high ? "hen_companion_alerts"
                                        : "hen_companion",
                                getString(R.string.notify_channel_app),
                                high ? android.app.NotificationManager
                                                .IMPORTANCE_HIGH
                                        : android.app.NotificationManager
                                                .IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(channel);
            }
            android.app.Notification.Builder builder =
                    android.os.Build.VERSION.SDK_INT
                            >= android.os.Build.VERSION_CODES.O
                            ? new android.app.Notification.Builder(
                                    this, high
                                            ? "hen_companion_alerts"
                                            : "hen_companion")
                            : new android.app.Notification.Builder(this);
            Intent openApp = new Intent(this, MainActivity.class);
            openApp.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int piFlags = android.app.PendingIntent
                    .FLAG_UPDATE_CURRENT;
            if (android.os.Build.VERSION.SDK_INT >= 23) {
                piFlags |= android.app.PendingIntent
                        .FLAG_IMMUTABLE;
            }
            builder.setSmallIcon(R.drawable.ic_stat_hen)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setContentIntent(android.app.PendingIntent
                            .getActivity(this, id, openApp, piFlags))
                    .setAutoCancel(true);
            logAction("notify", title + ": " + body);
            if (high) {
                builder.setPriority(
                        android.app.Notification.PRIORITY_HIGH);
            }
            if (cover == null) {
                builder.setLargeIcon(
HcIcon.bitmap());
            }
            if (cover != null) {
                builder.setLargeIcon(cover);
                builder.setStyle(new android.app.Notification
                        .BigPictureStyle()
                        .bigPicture(cover)
                        .setBigContentTitle(title)
                        .setSummaryText(body));
            } else {
                // Expandida mostra titulo/corpo completos
                builder.setStyle(new android.app.Notification
                        .BigTextStyle()
                        .setBigContentTitle(title)
                        .bigText(body));
            }
            nm.notify(id, builder.build());
        } catch (Exception ignored) {}
    }


    // ----------------------- Sincronizacao automatica da biblioteca
    // Com o app aberto e conectado, no intervalo configurado
    // (padrao 1 min; so a biblioteca, sem capturas/mods/trofeus)
    // uma checagem
    // leve (so LIST das pastas de titulos, sem baixar metadado;
    // intervalo configuravel nas Configuracoes, padrao 1 min)
    // compara os IDs com a base conhecida; mudou (novo ou
    // removido) e o app esta ocioso, roda a leitura normal da
    // biblioteca, que resolve nome/capa e notifica o novo uma vez
    // (KnownTitles). Sem mudanca, nenhum custo alem do LIST.
    private final android.os.Handler librarySyncHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean libraryAutoSyncStarted = false;
    private volatile boolean libraryLightCheckRunning = false;

    /** Intervalo configurado (min): 0=desligado, padrao 1. */
    private int librarySyncMinutes() {
        int m = prefs.getInt("library_sync_minutes", 1);
        return (m == 0 || m == 1 || m == 2 || m == 5 || m == 10)
                ? m : 1;
    }

    private String librarySyncOptionLabel(int minutes) {
        boolean current = minutes == librarySyncMinutes();
        return (current ? "\u25cf  " : "\u25cb  ")
                + (minutes == 0
                        ? getString(
                                R.string.settings_library_sync_off)
                        : getString(
                                R.string.settings_library_sync_min,
                                minutes));
    }

    private final Runnable librarySyncRunnable = new Runnable() {
        @Override public void run() {
            int minutes = librarySyncMinutes();
            if (minutes > 0) libraryLightCheck();
            trophyLightCheck();
            // Instalacao ativa (RPI/vigia): checagem leve em
            // ciclo curto p/ a biblioteca pegar o titulo novo
            // em segundos, nao no proximo minuto. A leve so
            // lista nomes e pausa durante transferencia.
            boolean installActive = rpiActiveNote != null;
            if (!installActive) {
                for (InstallUiState st
                        : INSTALL_STATES.values()) {
                    if (st.status < 2) {
                        installActive = true;
                        break;
                    }
                }
            }
            librarySyncHandler.postDelayed(this,
                    minutes <= 0 ? 60000L
                            : installActive ? 10000L
                            : minutes * 60000L);
        }
    };

    private void startLibraryAutoSync() {
        if (libraryAutoSyncStarted) return;
        libraryAutoSyncStarted = true;
        int minutes = librarySyncMinutes();
        librarySyncHandler.postDelayed(librarySyncRunnable,
                minutes > 0 ? minutes * 60000L : 60000L);
    }

    /** Mudou nas Configuracoes: reagenda na hora. */
    private void restartLibraryAutoSync() {
        librarySyncHandler.removeCallbacks(librarySyncRunnable);
        libraryAutoSyncStarted = true;
        int minutes = librarySyncMinutes();
        if (minutes > 0) {
            librarySyncHandler.postDelayed(librarySyncRunnable,
                    minutes * 60000L);
        }
    }

    private volatile boolean trophyLightCheckRunning = false;

    /**
     * Vigia leve de trofeus: no ciclo da biblioteca, so confere
     * SIZE+MDTM do banco e do -wal (2 sondas por usuario, sem
     * baixar nada). Mudou -> releitura forcada, que atualiza a
     * tela e notifica trofeu novo. Sem carimbo confiavel, relê
     * se a ultima leitura tem mais de 5 min.
     */
    private void trophyLightCheck() {
        if (!connected || ip().isEmpty() || trophiesLoading
                || trophyLightCheckRunning || installTransferActive
                || captureTransferActive || !trophiesLoadedOnce) {
            return;
        }
        trophyLightCheckRunning = true;
        final String ip = ip();
        if (!safeExecute(executor, new Runnable() {
            @Override public void run() {
                try {
                    java.util.Set<String> users =
                            new java.util.HashSet<>();
                    String saved = prefs.getString("ps4_user_ids", "");
                    for (String id : saved.split(",")) {
                        if (id.trim().matches("[0-9a-fA-F]{8}")) {
                            users.add(id.trim());
                        }
                    }
                    File dir = new File(getCacheDir(), "trophies");
                    File[] files = dir.listFiles();
                    if (files != null) {
                        for (File f : files) {
                            String n = f.getName();
                            if (n.endsWith(".db")) {
                                users.add(n.replace(".db", ""));
                            }
                        }
                    }
                    boolean changed = false;
                    boolean anyStamp = false;
                    FtpClient ftp = new FtpClient(
                            MainActivity.this, ip, 2121);
                    try {
                        ftp.connect();
                        for (String user : users) {
                            String path = "/user/home/" + user
                                    + "/trophy/db/trophy_local.db";
                            String stamp = remoteStamp(ftp, path)
                                    + "#" + remoteStamp(ftp,
                                            path + "-wal");
                            if (stamp.length() > 1) anyStamp = true;
                            if (!stamp.equals(prefs.getString(
                                    "trophy_stamp_" + user, ""))) {
                                changed = true;
                            }
                        }
                    } finally {
                        ftp.close();
                    }
                    long lastRead = prefs.getLong(
                            "trophy_reading_at_ms", 0);
                    if (!anyStamp && System.currentTimeMillis()
                            - lastRead > 5L * 60 * 1000) {
                        changed = true;
                    }
                    if (changed && connected && !trophiesLoading) {
                        logAction("trophies",
                                "vigia: banco de trofeus mudou, "
                                        + "relendo");
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                if (connected && !trophiesLoading) {
                                    forceTrophyReread = true;
                                    loadTrophies();
                                }
                            }
                        });
                    }
                } catch (Exception ignored) {
                    // vigia silencioso: proximo ciclo tenta de novo
                } finally {
                    trophyLightCheckRunning = false;
                }
            }
        }, "trophies")) {
            trophyLightCheckRunning = false;
        }
    }

    private void libraryLightCheck() {
        final long lightStartMs = System.currentTimeMillis();
        if (!connected || ip().isEmpty() || libraryLoading
                || libraryLightCheckRunning
                || installTransferActive
                || captureTransferActive) {
            return;
        }
        libraryLightCheckRunning = true;
        final String ip = ip();
        if (!safeExecute(executor, new Runnable() {
            @Override public void run() {
                try {
                    java.util.Set<String> ids =
                            new java.util.HashSet<>();
                    java.util.Map<String, String> patchRoots =
                            new java.util.HashMap<>();
                    boolean versionChanged = false;
                    FtpClient ftp = new FtpClient(
                            MainActivity.this, ip, 2121);
                    try {
                        ftp.connect();
                        for (String root : new String[]{
                                "/user/app",
                                "/mnt/ext0/user/app"}) {
                            try {
                                for (String name : ftp
                                        .listNames(root)) {
                                    if (name.matches(
                                            "[A-Z]{4}[0-9]{5}")
                                            && !KnownTitles
                                                    .isInternalTitle(
                                                            name)) {
                                        ids.add(name);
                                    }
                                }
                            } catch (Exception ignored) {}
                        }
                        for (String root : new String[]{
                                "/user/patch",
                                "/mnt/ext0/user/patch"}) {
                            try {
                                for (String name : ftp
                                        .listNames(root)) {
                                    if (name.matches(
                                            "[A-Z]{4}[0-9]{5}")
                                            && !KnownTitles
                                                    .isInternalTitle(
                                                            name)
                                            && !patchRoots
                                                    .containsKey(
                                                            name)) {
                                        patchRoots.put(name,
                                                root);
                                    }
                                }
                            } catch (Exception ignored) {}
                        }
                        // Patch de titulo conhecido: APP_VER
                        // minimo (so quem tem pasta de patch).
                        // Mudou vs base -> reler biblioteca,
                        // que notifica a versao nova uma vez.
                        java.util.Map<String, String> knownVer =
                                KnownTitles.knownVersions(
                                        MainActivity.this);
                        for (java.util.Map.Entry<String,
                                String> e
                                : patchRoots.entrySet()) {
                            String oldVer =
                                    knownVer.get(e.getKey());
                            if (oldVer == null
                                    || oldVer.isEmpty()) {
                                continue;
                            }
                            String pv = readPatchVersionAt(
                                    ftp, e.getValue(),
                                    e.getKey());
                            if (!pv.isEmpty()
                                    && KnownTitles
                                            .compareVersion(
                                                    oldVer, pv)
                                            != 0) {
                                versionChanged = true;
                                logAction("library",
                                        "sincronizacao "
                                                + "automatica: "
                                                + "versao mudou "
                                                + e.getKey()
                                                + " v" + oldVer
                                                + " -> v"
                                                + KnownTitles
                                                .normalizeVersion(
                                                        pv)
                                                + ", relendo");
                                break;
                            }
                        }
                    } finally {
                        ftp.close();
                    }
                    if (ids.isEmpty()
                            || !KnownTitles.hasBaseline(
                                    MainActivity.this)) {
                        return;
                    }
                    java.util.Set<String> known =
                            KnownTitles.knownIds(
                                    MainActivity.this);
                    long lightMs = System.currentTimeMillis()
                            - lightStartMs;
                    prefs.edit().putLong(
                            "library_light_check_ms", lightMs)
                            .apply();
                    if (versionChanged
                            || !ids.equals(known)) {
                        logAction("library",
                                "sincronizacao automatica: "
                                        + "biblioteca mudou ("
                                        + known.size() + " -> "
                                        + ids.size()
                                        + "), relendo");
                        requestLibraryRefresh(
                                "sincronizacao automatica "
                                        + "detectou mudanca");
                    }
                } catch (Exception e) {
                    logAction("library",
                            "sincronizacao automatica falhou: "
                                    + shortError(e));
                } finally {
                    libraryLightCheckRunning = false;
                }
            }
        }, "library")) {
            libraryLightCheckRunning = false;
        }
    }

    // --------------------------------- Instalacao iniciada no console
    // Sem payload novo e sem API oficial de tarefas do PS4: o
    // que da para observar de verdade via FTP e pasta nova em
    // /user/app/<ID> (ou /user/patch/<ID>) aparecendo e
    // crescendo enquanto o app esta aberto e conectado.
    // Progresso = bytes observados no disco, rotulado como
    // estimativa, SEM % (total e desconhecido). Conclusao =
    // tamanho estavel por ~90s; sem crescimento por ~10 min,
    // encerra sem deixar notificacao presa. Base persistida
    // entre reconexoes; titulo interno (CUSA00001/NPXS) e
    // pasta sem nome/categoria no param.sfo nunca notificam.
    private volatile int installWatcherGen = 0;

    /** Nome do titulo pela biblioteca em memoria; CUSA so se
     *  ainda nao conhecido (instalacao recem-detectada). */
    private String libraryNameOrId(String id) {
        for (GameTitle g : allGames) {
            if (g.id.equalsIgnoreCase(id)
                    && g.name != null && !g.name.isEmpty()
                    && !g.name.equalsIgnoreCase(id)) {
                return g.name;
            }
        }
        return id;
    }

    // Base/ignorados do vigia persistidos entre reconexoes:
    // sem isso, cada reconexao reiniciava o vigia e re-detectava
    // a mesma pasta (CUSA00001 as 11:16 e de novo as 11:17).
    private java.util.Set<String> loadWatcherSet(String key) {
        java.util.Set<String> out = new java.util.HashSet<>();
        String raw = prefs.getString(key, "");
        if (raw != null) {
            for (String part : raw.split("\\n")) {
                part = part.trim();
                if (!part.isEmpty()) out.add(part);
            }
        }
        return out;
    }

    private void saveWatcherSet(String key,
                                java.util.Set<String> values) {
        StringBuilder sb = new StringBuilder();
        for (String v : values) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(v);
        }
        prefs.edit().putString(key, sb.toString()).apply();
    }


    // Estado vivo de instalacao compartilhado vigia/biblioteca/
    // Home: a biblioteca confirmar o titulo MATA a notificacao
    // de progresso (antes ela seguia rodando apos o "Novo app
    // instalado"). Uma entrada por title ID.
    static class InstallUiState {
        String id; String label; long size; int status; //0 det 1 acomp 2 concluido
        boolean knownAtStart; long startMs;
        android.graphics.Bitmap cover; long updatedMs;
    }
    private static final java.util.Map<String, InstallUiState>
            INSTALL_STATES = new java.util.concurrent
                    .ConcurrentHashMap<>();
    private static final java.util.Map<String, TransferNotifier>
            INSTALL_NOTES = new java.util.concurrent
                    .ConcurrentHashMap<>();
    private static volatile Runnable installUiListener;
    private static final java.util.Set<String> STABILIZED_ONCE =
            java.util.Collections.newSetFromMap(
                    new java.util.concurrent.ConcurrentHashMap<String, Boolean>());

    // Reconciliacao RPI x vigia: UMA instalacao = UMA
    // notificacao/card. O envio via RPI registra a instalacao
    // ativa aqui; se o vigia detectar o mesmo titulo no
    // console, ele ADOTA a notificacao/card do RPI (com o
    // nome certo) em vez de criar outra. Quem confirmar a
    // conclusao primeiro encerra; o outro ve isFinished() e
    // nao posta nada. Conclusao recente do RPI suprime
    // deteccao duplicada do vigia por 15 min.
    private static final String RPI_CARD_ID = "rpi:install";
    private static volatile String rpiActiveName = "";
    private static volatile String rpiActiveLabel = "";
    private static volatile String rpiActiveTitleId = "";
    private static volatile TransferNotifier rpiActiveNote;
    private static volatile boolean rpiAdoptedByWatcher;
    private static volatile String rpiRecentName = "";
    private static volatile String rpiRecentLabel = "";
    private static volatile long rpiRecentDoneMs = 0;

    private static String normKey(String v) {
        return v == null ? "" : v.toLowerCase(Locale.US)
                .replaceAll("[^a-z0-9]", "");
    }

    private static boolean rpiMatches(String fileName,
            String label, String titleId, String label2) {
        if (fileName == null || fileName.isEmpty()) {
            return false;
        }
        if (titleId != null && !titleId.isEmpty()
                && fileName.toUpperCase(Locale.US)
                        .contains(titleId.toUpperCase(
                                Locale.US))) {
            return true;
        }
        String file = normKey(fileName);
        for (String cand : new String[]{label, label2}) {
            String c = normKey(cand);
            if (c.length() >= 4 && (file.contains(c)
                    || c.contains(file.replace("pkg", "")))) {
                return true;
            }
        }
        return false;
    }

    private static void clearRpiActive() {
        rpiActiveName = "";
        rpiActiveLabel = "";
        rpiActiveTitleId = "";
        rpiActiveNote = null;
        rpiAdoptedByWatcher = false;
    }

    /** Instalacao ja acompanhada (vigia/RPI): a biblioteca
     *  nao posta "novo app/jogo" duplicado; quem acompanha
     *  posta a conclusao uma vez. */
    static boolean isInstallBeingTracked(String id,
            String label) {
        InstallUiState st = id == null ? null
                : INSTALL_STATES.get(id);
        if (st != null && st.status < 2) return true;
        if (rpiActiveNote != null && rpiMatches(
                rpiActiveName, rpiActiveLabel, id, label)) {
            return true;
        }
        return rpiRecentDoneMs > 0
                && System.currentTimeMillis()
                        - rpiRecentDoneMs < 15L * 60 * 1000
                && rpiMatches(rpiRecentName, rpiRecentLabel,
                        id, label);
    }

    private static void markRpiRecent(String name,
            String label) {
        rpiRecentName = name == null ? "" : name;
        rpiRecentLabel = label == null ? "" : label;
        rpiRecentDoneMs = System.currentTimeMillis();
    }

    /** Nome limpo do .pkg p/ titulo/card: nome da biblioteca
     *  se casar, senao arquivo sem extensao/separadores. */
    private String cleanPkgLabel(String name) {
        String known = titleNameForPkgName(name);
        if (!known.isEmpty()) return known;
        String clean = name == null ? "" : name
                .replaceAll("(?i)\\.pkg$", "")
                .replaceAll("[._-]+", " ")
                .replaceAll("\\s+", " ").trim();
        return clean.isEmpty() ? name : clean;
    }

    private String titleNameForPkgName(String pkgName) {
        if (pkgName == null) return "";
        String upper = pkgName.toUpperCase(Locale.US);
        for (GameTitle g : allGames) {
            if (g.id != null && upper.contains(
                    g.id.toUpperCase(Locale.US))
                    && g.name != null
                    && !g.name.equalsIgnoreCase(g.id)) {
                return g.name;
            }
        }
        for (GameTitle g : allGames) {
            String gn = normalizeTitle(g.name);
            if (gn.length() >= 4 && normalizeTitle(pkgName)
                    .contains(gn)) {
                return g.name;
            }
        }
        return "";
    }

    private static void notifyInstallUi() {
        Runnable r = installUiListener;
        if (r != null) {
            new android.os.Handler(android.os.Looper
                    .getMainLooper()).post(r);
        }
    }

    private void publishInstallState(String id, String label,
            long size, int status,
            android.graphics.Bitmap cover) {
        InstallUiState st = INSTALL_STATES.get(id);
        if (st == null) {
            st = new InstallUiState();
            st.id = id;
            INSTALL_STATES.put(id, st);
        }
        if (label != null && !label.isEmpty()) st.label = label;
        if (size >= 0) st.size = size;
        st.status = status;
        if (cover != null) st.cover = cover;
        st.updatedMs = System.currentTimeMillis();
        notifyInstallUi();
    }

    private void removeInstallStateLater(final String id) {
        new android.os.Handler(android.os.Looper
                .getMainLooper()).postDelayed(new Runnable() {
            @Override public void run() {
                InstallUiState st = INSTALL_STATES.get(id);
                if (st != null && st.status == 2) {
                    INSTALL_STATES.remove(id);
                    notifyInstallUi();
                }
            }
        }, 15000);
    }

    static void onLibraryTitleConfirmed(String id,
            String label, android.graphics.Bitmap cover) {
        onLibraryTitleConfirmed(id, label, cover, true);
    }

    /** Biblioteca confirmou: cancela progresso, card conclui.
     *  force=false (reconciliacao generica): titulo que ja era
     *  conhecido quando o acompanhamento comecou (patch) nao
     *  conclui so por estar na biblioteca; novo/atualizado
     *  (force=true) conclui sempre. */
    static void onLibraryTitleConfirmed(String id,
            String label, android.graphics.Bitmap cover,
            boolean force) {
        if (id == null) return;
        InstallUiState existing = INSTALL_STATES.get(id);
        if (!force && existing != null
                && existing.knownAtStart
                && existing.status != 2) {
            return;
        }
        TransferNotifier note = INSTALL_NOTES.remove(id);
        if (note != null) note.cancel();
        InstallUiState st = INSTALL_STATES.get(id);
        if (st != null) {
            if (label != null && !label.isEmpty()
                    && !label.equalsIgnoreCase(id)) {
                st.label = label;
            }
            if (cover != null) st.cover = cover;
            st.status = 2;
            st.updatedMs = System.currentTimeMillis();
            notifyInstallUi();
            new android.os.Handler(android.os.Looper
                    .getMainLooper()).postDelayed(
                    new Runnable() {
                @Override public void run() {
                    InstallUiState cur =
                            INSTALL_STATES.get(id);
                    if (cur != null && cur.status == 2) {
                        INSTALL_STATES.remove(id);
                        notifyInstallUi();
                    }
                }
            }, 15000);
        }
    }

    private android.graphics.Bitmap coverForId(String id) {
        for (GameTitle g : allGames) {
            if (g.id.equalsIgnoreCase(id) && g.cover != null) {
                return g.cover;
            }
        }
        InstallUiState st = INSTALL_STATES.get(id);
        return st != null ? st.cover : null;
    }

    private void refreshInstallCard() {
        if (installCardContainer == null) return;
        installCardContainer.removeAllViews();
        if (INSTALL_STATES.isEmpty()) {
            installCardContainer.setVisibility(View.GONE);
            return;
        }
        installCardContainer.setVisibility(View.VISIBLE);
        installCardContainer.addView(sectionLabel(
                getString(R.string.home_installing_section)));
        java.util.List<InstallUiState> list =
                new java.util.ArrayList<>(
                        INSTALL_STATES.values());
        java.util.Collections.sort(list,
                new java.util.Comparator<InstallUiState>() {
            @Override public int compare(InstallUiState a,
                    InstallUiState b) {
                return Long.compare(a.updatedMs, b.updatedMs);
            }
        });
        for (InstallUiState st : list) {
            LinearLayout card = glassCard();
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            ImageView cover = new ImageView(this);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            android.graphics.Bitmap bmp = st.cover != null
                    ? st.cover : coverForId(st.id);
            if (bmp != null) cover.setImageBitmap(bmp);
            else cover.setBackgroundColor(PLACEHOLDER);
            row.addView(cover, new LinearLayout.LayoutParams(
                    dp(56), dp(56)));
            LinearLayout col = column();
            col.setPadding(dp(14), 0, 0, 0);
            String name = st.label != null
                    && !st.label.isEmpty() ? st.label : st.id;
            TextView nameView = text(name, 16, TEXT, true);
            nameView.setMaxLines(2);
            col.addView(nameView);
            int statusRes = st.status == 2
                    ? R.string.home_install_done
                    : st.status == 1
                    ? R.string.home_install_tracking
                    : R.string.home_install_detected;
            String detail = getString(statusRes);
            if (st.size > 0) {
                detail += " · " + getString(
                        R.string.home_install_observed,
                        mb(st.size));
            }
            TextView detailView = text(detail, 13, MUTED,
                    false);
            detailView.setMaxLines(2);
            col.addView(detailView);
            row.addView(col, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row);
            installCardContainer.addView(card);
        }
    }

    // Acompanhamentos persistidos: fechar/reabrir o app nao
    // pode re-detectar como "instalando" titulo ja instalado;
    // na volta, reconcilia com biblioteca/conhecidos.
    private void saveWatcherTracked(
            java.util.Map<String, long[]> tracked,
            java.util.Map<String, String> labels) {
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<String, long[]> e
                : tracked.entrySet()) {
            if (sb.length() > 0) sb.append('\n');
            InstallUiState st = INSTALL_STATES.get(e.getKey());
            sb.append(e.getKey()).append('|')
                    .append(labels.containsKey(e.getKey())
                            ? labels.get(e.getKey())
                                    .replace('|', ' ')
                                    .replace('\n', ' ')
                            : e.getKey())
                    .append('|').append(e.getValue()[2])
                    .append('|').append(st != null
                            && st.knownAtStart ? 1 : 0);
        }
        prefs.edit().putString("watcher_tracked",
                sb.toString()).apply();
    }

    private void startConsoleInstallWatcher() {
        final int gen = ++installWatcherGen;
        Thread t = new Thread(new Runnable() {
            @Override public void run() {
                // Linha de base persistida: pasta que ja existia
                // (em qualquer raiz ja semeada) nunca vira
                // "instalacao nova" de novo apos reconectar ou
                // atualizar o app. Primeira varredura de uma raiz
                // semeia TODAS as pastas existentes em silencio
                // (inclusive fora da biblioteca, ex. CUSA00001);
                // titulo novo de verdade continua sendo pego
                // pela sincronizacao da biblioteca.
                final java.util.Set<String> baseline =
                        loadWatcherSet("watcher_baseline_keys");
                final java.util.Set<String> seededRoots =
                        loadWatcherSet("watcher_seeded_roots");
                final java.util.Set<String> ignoredIds =
                        loadWatcherSet("watcher_ignored_ids");
                boolean firstCycle = true;
                // Acompanhamento por title ID (app+patch+ext0 =
                // UMA notificacao): id -> {ultimo tamanho,
                // ciclos estavel, inicio, ultimo crescimento}
                java.util.Map<String, long[]> tracked =
                        new java.util.HashMap<>();
                java.util.Map<String, TransferNotifier> notes =
                        new java.util.HashMap<>();
                java.util.Map<String, java.util.Set<String>>
                        keysById = new java.util.HashMap<>();
                java.util.Map<String, String> labelById =
                        new java.util.HashMap<>();
                java.util.Map<String, Integer> deferById =
                        new java.util.HashMap<>();
                final long noGrowthTimeoutMs = 10L * 60 * 1000;
                final long hardCapMs = 15L * 60 * 1000;
                int[] ftpFailCycles = new int[]{0};
                boolean[] restoredDone = new boolean[]{false};
                while (gen == installWatcherGen && connected) {
                    try {
                        // Tempo real enquanto ha instalacao
                        // ativa: ciclo curto (7 s) p/ fechar o
                        // progresso e avisar conclusao/erro sem
                        // esperar o sync de 1 min; ocioso, 30 s.
                        Thread.sleep(firstCycle ? 5000
                                : tracked.isEmpty() ? 30000
                                        : 7000);
                    }
                    catch (InterruptedException e) { return; }
                    firstCycle = false;
                    if (gen != installWatcherGen || !connected) {
                        return;
                    }
                    if (!prefs.getBoolean("notify_install", true)
                            || libraryLoading
                            || installTransferActive
                            || captureTransferActive) {
                        continue;
                    }
                    String ip = ip();
                    if (ip.isEmpty()) continue;
                    FtpClient ftp = new FtpClient(
                            MainActivity.this, ip, 2121);
                    try {
                        ftp.connect();
                        java.util.Map<String, String> current =
                                new java.util.HashMap<>();
                        java.util.Set<String> rootsOk =
                                new java.util.HashSet<>();
                        java.util.Map<String,
                                java.util.Set<String>> rawByRoot =
                                new java.util.HashMap<>();
                        for (String root : new String[]{
                                "/user/app", "/user/patch",
                                "/mnt/ext0/user/app",
                                "/mnt/ext0/user/patch"}) {
                            try {
                                java.util.Set<String> rawNames =
                                        new java.util.HashSet<>();
                                for (String name : ftp
                                        .listNames(root)) {
                                    if (name.matches(
                                            "[A-Z]{4}[0-9]{5}")) {
                                        rawNames.add(name);
                                    }
                                    if (name.matches(
                                            "[A-Z]{4}[0-9]{5}")
                                            && !KnownTitles
                                                    .isInternalTitle(
                                                            name)
                                            && !ignoredIds
                                                    .contains(name)) {
                                        current.put(root + "/"
                                                + name, name);
                                    }
                                }
                                rootsOk.add(root);
                                rawByRoot.put(root, rawNames);
                            } catch (Exception ignored) {}
                        }
                        if (rootsOk.isEmpty()) continue;
                        // Raiz nunca semeada: tudo que ja existe
                        // nela entra na base em silencio.
                        boolean seededNow = false;
                        for (String root : rootsOk) {
                            if (!seededRoots.contains(root)) {
                                seededRoots.add(root);
                                seededNow = true;
                                for (String key
                                        : current.keySet()) {
                                    if (key.startsWith(
                                            root + "/")) {
                                        baseline.add(key);
                                    }
                                }
                            }
                        }
                        if (seededNow) {
                            saveWatcherSet(
                                    "watcher_baseline_keys",
                                    baseline);
                            saveWatcherSet(
                                    "watcher_seeded_roots",
                                    seededRoots);
                            logAction("install",
                                    "vigia: base semeada em "
                                            + "silencio com "
                                            + baseline.size()
                                            + " pastas existentes");
                        }
                        // Poda: pasta que sumiu de raiz que
                        // respondeu sai da baseline (e ID
                        // ignorado que sumiu de todas as
                        // raizes sai dos ignorados) p/
                        // reinstalacao ser evento novo.
                        // Raiz sem resposta nao poda nada.
                        java.util.List<String> prunedKeys =
                                new java.util.ArrayList<>();
                        for (String key : baseline) {
                            int slash = key.lastIndexOf('/');
                            if (slash <= 0) continue;
                            String kroot = key.substring(
                                    0, slash);
                            String kid = key.substring(
                                    slash + 1);
                            java.util.Set<String> raw =
                                    rawByRoot.get(kroot);
                            if (raw != null
                                    && !raw.contains(kid)
                                    && !tracked.containsKey(
                                            kid)) {
                                prunedKeys.add(key);
                            }
                        }
                        if (!prunedKeys.isEmpty()) {
                            baseline.removeAll(prunedKeys);
                            saveWatcherSet(
                                    "watcher_baseline_keys",
                                    baseline);
                            logAction("install",
                                    "vigia: pastas removidas "
                                            + "da base "
                                            + "(reinstalacao "
                                            + "sera detectada): "
                                            + prunedKeys);
                        }
                        if (!ignoredIds.isEmpty()
                                && rootsOk.size() == 4) {
                            java.util.List<String> prunedIds =
                                    new java.util.ArrayList<>();
                            for (String iid : ignoredIds) {
                                boolean present = false;
                                for (java.util.Set<String> raw
                                        : rawByRoot.values()) {
                                    if (raw.contains(iid)) {
                                        present = true;
                                    }
                                }
                                if (!present) {
                                    prunedIds.add(iid);
                                }
                            }
                            if (!prunedIds.isEmpty()) {
                                ignoredIds.removeAll(
                                        prunedIds);
                                saveWatcherSet(
                                        "watcher_ignored_ids",
                                        ignoredIds);
                                logAction("install",
                                        "vigia: titulos "
                                                + "ignorados "
                                                + "removidos "
                                                + "(sumiram do "
                                                + "console): "
                                                + prunedIds);
                            }
                        }
                        ftpFailCycles[0] = 0;
                        // Reconcilia acompanhamentos de sessao
                        // anterior: ja na biblioteca/conhecidos
                        // conclui na hora (mata progresso preso,
                        // avisa fim uma vez); senao retoma com o
                        // inicio original (teto de 15 min vale).
                        if (!restoredDone[0]) {
                            restoredDone[0] = true;
                            String raw = prefs.getString(
                                    "watcher_tracked", "");
                            if (raw != null && !raw.isEmpty()) {
                                java.util.Set<String> knownIds =
                                        KnownTitles.knownIds(
                                                MainActivity.this);
                                for (String line
                                        : raw.split("\n")) {
                                    String[] parts =
                                            line.split("\\|", -1);
                                    if (parts.length < 3) {
                                        continue;
                                    }
                                    String rid = parts[0].trim();
                                    String rlabel = parts[1];
                                    long rstart = 0;
                                    try {
                                        rstart = Long.parseLong(
                                                parts[2]);
                                    } catch (Exception ignored) {}
                                    boolean rknown = parts.length > 3
                                            && "1".equals(parts[3]);
                                    java.util.Set<String> rkeys =
                                            new java.util.HashSet<>();
                                    for (java.util.Map.Entry<String,
                                            String> ce
                                            : current.entrySet()) {
                                        if (ce.getValue()
                                                .equals(rid)) {
                                            rkeys.add(ce.getKey());
                                        }
                                    }
                                    boolean inLibrary = knownIds
                                            .contains(rid)
                                            || !libraryNameOrId(rid)
                                                    .equalsIgnoreCase(
                                                            rid);
                                    if (inLibrary) {
                                        TransferNotifier
                                                .cancelByKey(
                                                        MainActivity.this,
                                                        "install:"
                                                                + rid);
                                        if (!KnownTitles
                                                .recentlyNotified(
                                                        MainActivity.this,
                                                        rid)) {
                                            TransferNotifier done =
                                                    new TransferNotifier(
                                                            MainActivity.this,
                                                            "notify_install",
                                                            "install",
                                                            getString(R.string
                                                                    .transfer_detected_title_named,
                                                                    rlabel),
                                                            "install:"
                                                                    + rid);
                                            done.finish(getString(
                                                    R.string.transfer_detected_finished,
                                                    rlabel));
                                            KnownTitles.markNotified(
                                                    MainActivity.this,
                                                    rid);
                                        }
                                        baseline.addAll(rkeys);
                                        saveWatcherSet(
                                                "watcher_baseline_keys",
                                                baseline);
                                        requestLibraryRefresh(
                                                "instalacao "
                                                        + "reconciliada "
                                                        + "na reabertura: "
                                                        + rlabel);
                                        logAction("install",
                                                "vigia: " + rlabel
                                                        + " (" + rid
                                                        + ") ja estava "
                                                        + "instalado na "
                                                        + "reabertura, "
                                                        + "concluido");
                                    } else if (!rkeys.isEmpty()
                                            && !tracked.containsKey(
                                                    rid)) {
                                        labelById.put(rid, rlabel);
                                        keysById.put(rid, rkeys);
                                        // Reconexao nao duplica:
                                        // acompanhamento ja ativo
                                        // (mesma sessao) e reusado
                                        // sem repostar progresso.
                                        TransferNotifier note =
                                                INSTALL_NOTES
                                                        .get(rid);
                                        if (note == null
                                                || note.isFinished()) {
                                            note = new TransferNotifier(
                                                    MainActivity.this,
                                                    "notify_install",
                                                    "install",
                                                    getString(R.string
                                                            .transfer_detected_title_named,
                                                            rlabel),
                                                    "install:"
                                                            + rid);
                                            note.start(getString(
                                                    R.string.transfer_detected,
                                                    rlabel));
                                        } else {
                                            logAction("install",
                                                    "vigia: "
                                                            + rlabel
                                                            + " ja "
                                                            + "acompanhado, "
                                                            + "sem "
                                                            + "duplicar");
                                        }
                                        notes.put(rid, note);
                                        INSTALL_NOTES.put(rid, note);
                                        publishInstallState(rid,
                                                rlabel, 0, 1,
                                                coverForId(rid));
                                        InstallUiState rst =
                                                INSTALL_STATES.get(rid);
                                        if (rst != null) {
                                            rst.knownAtStart =
                                                    rknown;
                                            rst.startMs = rstart;
                                        }
                                        long rnow = System
                                                .currentTimeMillis();
                                        tracked.put(rid, new long[]{
                                                -1, 0,
                                                rstart > 0 ? rstart
                                                        : rnow,
                                                rnow, 0, 0});
                                        logAction("install",
                                                "vigia: retomando "
                                                        + "acompanhamento "
                                                        + "de " + rlabel
                                                        + " (" + rid
                                                        + ")");
                                    }
                                }
                                saveWatcherTracked(tracked,
                                        labelById);
                            }
                        }
                        // Pastas novas agrupadas por titulo
                        java.util.Map<String,
                                java.util.Set<String>> freshById =
                                new java.util.HashMap<>();
                        for (java.util.Map.Entry<String, String> e
                                : current.entrySet()) {
                            String key = e.getKey();
                            String root = key.substring(0,
                                    key.lastIndexOf('/'));
                            if (!seededRoots.contains(root)
                                    || baseline.contains(key)) {
                                continue;
                            }
                            java.util.Set<String> keys =
                                    freshById.get(e.getValue());
                            if (keys == null) {
                                keys = new java.util.HashSet<>();
                                freshById.put(e.getValue(), keys);
                            }
                            keys.add(key);
                        }
                        for (java.util.Map.Entry<String,
                                java.util.Set<String>> e
                                : freshById.entrySet()) {
                            String id = e.getKey();
                            if (tracked.containsKey(id)) {
                                // Patch/ext0 do mesmo titulo:
                                // mesma notificacao, sem duplicar.
                                keysById.get(id).addAll(
                                        e.getValue());
                                continue;
                            }
                            if (tracked.size() >= 3) continue;
                            // Sem nome/categoria no param.sfo nao
                            // e instalacao notificavel (interno/
                            // residuo ou metadados ainda nao
                            // escritos): adia alguns ciclos e,
                            // se nunca ganhar nome, ignora de
                            // vez (persistido).
                            String[] meta = readTitleSfo(ftp, id);
                            String metaName = meta[0];
                            String metaCat = meta[1];
                            if (metaName.isEmpty()
                                    && metaCat.isEmpty()) {
                                int defer = deferById.containsKey(
                                        id) ? deferById.get(id)
                                        + 1 : 1;
                                deferById.put(id, defer);
                                boolean inAppFolder = false;
                                for (String k : e.getValue()) {
                                    if (k.contains("/app/")) {
                                        inAppFolder = true;
                                    }
                                }
                                if (inAppFolder && defer >= 3) {
                                    // Pasta em /user/app e
                                    // titulo real mesmo sem
                                    // nome legivel (arquivo
                                    // pequeno/homebrew):
                                    // acompanha com o codigo
                                    // em vez de ignorar p/
                                    // sempre; nome resolve
                                    // depois se aparecer.
                                    logAction("install",
                                            "vigia: " + id
                                                    + " sem nome "
                                                    + "legivel, "
                                                    + "acompanhando "
                                                    + "pelo codigo");
                                } else if (defer >= 10) {
                                    ignoredIds.add(id);
                                    baseline.addAll(
                                            e.getValue());
                                    saveWatcherSet(
                                            "watcher_ignored_ids",
                                            ignoredIds);
                                    saveWatcherSet(
                                            "watcher_baseline_keys",
                                            baseline);
                                    logAction("install",
                                            "vigia: " + id
                                                    + " sem nome/"
                                                    + "categoria no "
                                                    + "param.sfo, "
                                                    + "ignorado");
                                    continue;
                                } else if (!(inAppFolder
                                        && defer >= 3)) {
                                    continue;
                                }
                            }
                            deferById.remove(id);
                            if (metaName.isEmpty()) {
                                try {
                                    String[] json =
                                            readTitleJson(ftp, id);
                                    if (!json[0].isEmpty()) {
                                        metaName = json[0];
                                    }
                                } catch (Exception ignored) {}
                            }
                            String label = !metaName.isEmpty()
                                    ? metaName
                                    : libraryNameOrId(id);
                            // Mesma instalacao ja concluida
                            // via RPI ha pouco: nao duplicar
                            // notificacao/card; so registra
                            // na base e atualiza a biblioteca.
                            if (rpiActiveNote == null
                                    && rpiRecentDoneMs > 0
                                    && System.currentTimeMillis()
                                            - rpiRecentDoneMs
                                            < 15L * 60 * 1000
                                    && rpiMatches(rpiRecentName,
                                            rpiRecentLabel, id,
                                            label)) {
                                baseline.addAll(e.getValue());
                                saveWatcherSet(
                                        "watcher_baseline_keys",
                                        baseline);
                                KnownTitles.markNotified(
                                        MainActivity.this, id);
                                logAction("install",
                                        "vigia: " + label
                                                + " (" + id
                                                + ") ja concluido "
                                                + "via RPI, sem "
                                                + "notificacao "
                                                + "duplicada");
                                requestLibraryRefresh(
                                        "titulo do RPI na "
                                                + "biblioteca: "
                                                + label);
                                continue;
                            }
                            // Novo evento: dedupe de evento
                            // anterior nao suprime este aviso.
                            KnownTitles.clearNotified(
                                    MainActivity.this, id);
                            labelById.put(id, label);
                            keysById.put(id,
                                    new java.util.HashSet<>(
                                            e.getValue()));
                            TransferNotifier note;
                            if (rpiActiveNote != null
                                    && rpiMatches(rpiActiveName,
                                            rpiActiveLabel, id,
                                            label)) {
                                // Adota a notificacao/card do
                                // RPI com o nome certo: uma
                                // instalacao, uma notificacao.
                                note = rpiActiveNote;
                                rpiAdoptedByWatcher = true;
                                rpiActiveTitleId = id;
                                rpiActiveLabel = label;
                                note.setTitle(getString(
                                        R.string
                                        .transfer_detected_title_named,
                                        label));
                                INSTALL_STATES.remove(
                                        RPI_CARD_ID);
                                logAction("install",
                                        "vigia adotou a "
                                                + "instalacao do "
                                                + "RPI: " + label
                                                + " (" + id
                                                + "), sem duplicar");
                            } else {
                                note = new TransferNotifier(
                                        MainActivity.this,
                                        "notify_install",
                                        "install",
                                        getString(R.string
                                                .transfer_detected_title_named,
                                                label),
                                        "install:" + id);
                                note.start(getString(
                                        R.string.transfer_detected,
                                        label));
                            }
                            notes.put(id, note);
                            INSTALL_NOTES.put(id, note);
                            publishInstallState(id, label, 0, 0,
                                    coverForId(id));
                            long now = System
                                    .currentTimeMillis();
                            InstallUiState nst =
                                    INSTALL_STATES.get(id);
                            if (nst != null) {
                                nst.knownAtStart = KnownTitles
                                        .knownIds(MainActivity.this)
                                        .contains(id);
                                nst.startMs = now;
                            }
                            tracked.put(id, new long[]{
                                    -1, 0, now, now, 0, 0});
                            saveWatcherTracked(tracked,
                                    labelById);
                            logAction("install",
                                    "instalacao detectada "
                                            + "no console: "
                                            + label + " (" + id
                                            + ") " + e.getValue());
                        }
                        // Acompanha crescimento / estabilidade /
                        // timeout sem crescimento (~10 min, incl.
                        // tamanho 0/ilegivel): nunca fica preso.
                        java.util.Iterator<java.util.Map.Entry<
                                String, long[]>> it =
                                tracked.entrySet().iterator();
                        while (it.hasNext()) {
                            java.util.Map.Entry<String, long[]> e =
                                    it.next();
                            String id = e.getKey();
                            String label = labelById.containsKey(
                                    id) ? labelById.get(id) : id;
                            java.util.Set<String> keys =
                                    keysById.get(id);
                            boolean present = false;
                            long size = 0;
                            if (keys != null) {
                                for (String key : keys) {
                                    if (!current.containsKey(
                                            key)) {
                                        continue;
                                    }
                                    present = true;
                                    try {
                                        for (FtpClient.Entry entry
                                                : ftp.listEntries(
                                                        key)) {
                                            if (!entry.directory
                                                    && entry.size
                                                            > 0) {
                                                size += entry.size;
                                            }
                                        }
                                    } catch (Exception ignored) {}
                                }
                            }
                            TransferNotifier note = notes.get(id);
                            InstallUiState curSt =
                                    INSTALL_STATES.get(id);
                            boolean knownAtStart = curSt != null
                                    && curSt.knownAtStart;
                            // Ja instalado e estavel na biblioteca:
                            // nao e instalacao, limpa acompanhamento
                            // (bug 24/12: GTA/Hogwarts/Def Jam
                            // aparecendo como instalando).
                            if (present && knownAtStart
                                    && KnownTitles.knownIds(
                                            MainActivity.this)
                                            .contains(id)) {
                                if (note != null) note.cancel();
                                if (keys != null) {
                                    baseline.addAll(keys);
                                    saveWatcherSet(
                                            "watcher_baseline_keys",
                                            baseline);
                                }
                                notes.remove(id);
                                INSTALL_NOTES.remove(id);
                                INSTALL_STATES.remove(id);
                                notifyInstallUi();
                                keysById.remove(id);
                                labelById.remove(id);
                                it.remove();
                                saveWatcherTracked(tracked,
                                        labelById);
                                logAction("install",
                                        "vigia: " + label + " ("
                                                + id + ") ja "
                                                + "instalado, "
                                                + "acompanhamento "
                                                + "limpo");
                                continue;
                            }
                            // Tempo real: apareceu na biblioteca
                            // (conhecidos ou lista em memoria com
                            // nome) = instalou. Fecha progresso
                            // e coloca concluido nome+capa (sem
                            // duplicar se a biblioteca ja avisou).
                            if (present && !knownAtStart
                                    && (KnownTitles.knownIds(
                                                    MainActivity.this)
                                            .contains(id)
                                            || !libraryNameOrId(id)
                                                    .equalsIgnoreCase(
                                                            id))) {
                                String doneLabel =
                                        libraryNameOrId(id);
                                if (doneLabel.equalsIgnoreCase(
                                        id)) {
                                    doneLabel = label;
                                }
                                android.graphics.Bitmap cov =
                                        coverForId(id);
                                if (cov == null) {
                                    try {
                                        cov = readCover(ftp, id,
                                                false);
                                    } catch (Exception ignored) {}
                                }
                                if (note != null) {
                                    if (KnownTitles
                                            .recentlyNotified(
                                                    MainActivity.this,
                                                    id)) {
                                        note.cancel();
                                    } else {
                                        note.finish(getString(
                                                R.string.transfer_detected_finished,
                                                doneLabel), cov);
                                        KnownTitles.markNotified(
                                                MainActivity.this,
                                                id);
                                    }
                                }
                                logAction("install",
                                        "instalacao concluida "
                                                + "(biblioteca): "
                                                + doneLabel + " ("
                                                + id + ")");
                                if (keys != null) {
                                    baseline.addAll(keys);
                                    saveWatcherSet(
                                            "watcher_baseline_keys",
                                            baseline);
                                }
                                notes.remove(id);
                                INSTALL_NOTES.remove(id);
                                // "Ja esta na biblioteca" tem
                                // que refletir na UI/cache:
                                // rele mesmo se ja conhecido.
                                requestLibraryRefresh(
                                        "instalacao concluida: "
                                                + doneLabel);
                                publishInstallState(id, doneLabel,
                                        0, 2, cov);
                                removeInstallStateLater(id);
                                keysById.remove(id);
                                labelById.remove(id);
                                it.remove();
                                saveWatcherTracked(tracked,
                                        labelById);
                                continue;
                            }
                            if (!present) {
                                if (note != null) {
                                    note.fail(getString(
                                            R.string
                                                    .transfer_detected_gone,
                                            label));
                                }
                                logAction("install",
                                        "titulo detectado sumiu: "
                                                + label + " (" + id
                                                + ")");
                                if (keys != null) {
                                    baseline.addAll(keys);
                                    saveWatcherSet(
                                            "watcher_baseline_keys",
                                            baseline);
                                }
                                notes.remove(id);
                                INSTALL_NOTES.remove(id);
                                INSTALL_STATES.remove(id);
                                notifyInstallUi();
                                keysById.remove(id);
                                labelById.remove(id);
                                it.remove();
                                saveWatcherTracked(tracked,
                                        labelById);
                                continue;
                            }
                            if (label.equalsIgnoreCase(id)) {
                                String resolved =
                                        libraryNameOrId(id);
                                if (resolved.equalsIgnoreCase(
                                        id)) {
                                    try {
                                        String[] m2 =
                                                readTitleSfo(
                                                        ftp, id);
                                        if (!m2[0].isEmpty()) {
                                            resolved = m2[0];
                                        } else {
                                            String[] j2 =
                                                    readTitleJson(
                                                            ftp, id);
                                            if (!j2[0]
                                                    .isEmpty()) {
                                                resolved = j2[0];
                                            }
                                        }
                                    } catch (Exception ignored) {}
                                }
                                if (!resolved.equalsIgnoreCase(
                                        id)) {
                                    label = resolved;
                                    labelById.put(id, label);
                                    if (note != null) {
                                        note.setTitle(getString(
                                                R.string
                                                .transfer_detected_title_named,
                                                label));
                                    }
                                    logAction("install",
                                            "nome resolvido "
                                                    + "durante "
                                                    + "instalacao: "
                                                    + label
                                                    + " (" + id
                                                    + ")");
                                }
                            }
                            publishInstallState(id, label,
                                    Math.max(0, size), 1,
                                    coverForId(id));
                            long[] state = e.getValue();
                            long now = System
                                    .currentTimeMillis();
                            if (size > 0 && size == state[0]) {
                                state[1]++;
                                if (state.length > 5
                                        && state[5] == 0) {
                                    state[5] = now;
                                }
                            } else if (size > 0) {
                                // So CRESCIMENTO de verdade
                                // renova o timer: tamanho 0/
                                // ilegivel ou encolhendo nao pode
                                // adiar o timeout pra sempre
                                // (era o progresso preso).
                                if (size > state[0]) {
                                    state[3] = now;
                                }
                                state[0] = size;
                                state[1] = 0;
                                if (state.length > 5) {
                                    state[5] = 0;
                                }
                                if (note != null) {
                                    note.indeterminate(getString(
                                            R.string
                                                    .transfer_detected_progress,
                                            label, mb(size)));
                                }
                            } else {
                                state[1] = 0;
                                if (state.length > 4) state[4]++;
                            }
                            boolean stabilized = size > 0
                                    && state.length > 5
                                    && state[5] > 0
                                    && now - state[5] >= 45000;
                            boolean hardCapped = !stabilized
                                    && now - state[2] > hardCapMs;
                            boolean timedOut = !stabilized
                                    && (hardCapped
                                            || now - state[3]
                                                    > noGrowthTimeoutMs);
                            if (timedOut) {
                                // Erro/timeout SEMPRE avisa com
                                // nome + motivo, mata o progresso
                                // e loga. Nunca silencio.
                                if (note != null) {
                                    note.fail(getString(
                                            hardCapped
                                            ? R.string.transfer_detected_hardcap
                                            : R.string.transfer_detected_timeout,
                                            label, mb(Math.max(0,
                                                    size))));
                                }
                                logAction("install",
                                        "vigia: " + label + " ("
                                                + id + ") sem "
                                                + "crescimento por "
                                                + "10 min, "
                                                + "acompanhamento "
                                                + "encerrado ("
                                                + mb(Math.max(0,
                                                        size))
                                                + " observados)");
                                if (keys != null) {
                                    baseline.addAll(keys);
                                    saveWatcherSet(
                                            "watcher_baseline_keys",
                                            baseline);
                                }
                                notes.remove(id);
                                INSTALL_NOTES.remove(id);
                                INSTALL_STATES.remove(id);
                                notifyInstallUi();
                                keysById.remove(id);
                                labelById.remove(id);
                                it.remove();
                                saveWatcherTracked(tracked,
                                        labelById);
                                continue;
                            }
                            if (stabilized
                                    && !STABILIZED_ONCE.add(id)) {
                                // Ja estabilizou: nao loga nem
                                // refresca de novo; so limpa.
                                notes.remove(id);
                                INSTALL_NOTES.remove(id);
                                keysById.remove(id);
                                labelById.remove(id);
                                it.remove();
                                saveWatcherTracked(tracked,
                                        labelById);
                            } else if (stabilized) {
                                if (note != null
                                        && KnownTitles
                                                .recentlyNotified(
                                                        MainActivity
                                                                .this,
                                                        id)) {
                                    note.cancel();
                                } else if (note != null) {
                                    note.finish(getString(
                                            R.string
                                                    .transfer_detected_done,
                                            label, mb(size)));
                                    KnownTitles.markNotified(
                                            MainActivity.this, id);
                                }
                                if (keys != null) {
                                    baseline.addAll(keys);
                                    saveWatcherSet(
                                            "watcher_baseline_keys",
                                            baseline);
                                }
                                logAction("install",
                                        "titulo detectado "
                                                + "estabilizou: "
                                                + label + " (" + id
                                                + ") " + mb(size));
                                notes.remove(id);
                                INSTALL_NOTES.remove(id);
                                publishInstallState(id, label,
                                        Math.max(0, size), 2,
                                        coverForId(id));
                                removeInstallStateLater(id);
                                keysById.remove(id);
                                labelById.remove(id);
                                it.remove();
                                saveWatcherTracked(tracked,
                                        labelById);
                                requestLibraryRefresh(
                                        "instalacao estabilizou: "
                                                + label);
                            }
                        }
                    } catch (Exception e) {
                        ftpFailCycles[0]++;
                        logAction("install",
                                "vigia de instalacao falhou ("
                                        + ftpFailCycles[0]
                                        + "x seguidas): "
                                        + shortError(e));
                        if (ftpFailCycles[0] >= 3
                                && !tracked.isEmpty()) {
                            // Leitura falhou de vez: avisa erro
                            // com nome/motivo p/ cada titulo
                            // acompanhado e encerra, sem deixar
                            // progresso preso nem silencio.
                            for (java.util.Map.Entry<String,
                                    String> te
                                    : new java.util.HashMap<>(
                                            labelById)
                                            .entrySet()) {
                                TransferNotifier tn =
                                        notes.get(te.getKey());
                                if (tn != null) {
                                    tn.fail(getString(
                                            R.string.transfer_detected_read_failed,
                                            te.getValue()));
                                }
                                INSTALL_NOTES.remove(te.getKey());
                                INSTALL_STATES.remove(te.getKey());
                            }
                            notifyInstallUi();
                            tracked.clear();
                            notes.clear();
                            keysById.clear();
                            labelById.clear();
                            saveWatcherTracked(tracked,
                                    labelById);
                            ftpFailCycles[0] = 0;
                        }
                    } finally {
                        ftp.close();
                    }
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    // -------------------------------------------------- Abrir jogo

    private volatile boolean launchInProgress = false;

    /**
     * Abrir jogo pelo celular: só por toque explícito, só com o
     * payload da versão atual consentido e ativo. Sem payload,
     * explica e oferece ativar (passando pelo aviso completo).
     * Com outro jogo aberto, confirma a troca antes.
     */
    private void launchGame(final GameTitle game) {
        if (game == null || game.id == null || game.id.isEmpty()) return;
        if (!connected || ip().isEmpty()) {
            toast(getString(R.string.launch_not_connected));
            return;
        }
        if (!payloadEnabled() || !payloadActive) {
            LinearLayout box = column();
            box.addView(text(getString(R.string.launch_needs_payload),
                    14, TEXT, false));
            themedDialog(getString(R.string.launch_title, game.name), box,
                    new String[]{getString(R.string.launch_activate),
                            getString(R.string.cancel)},
                    new Runnable[]{new Runnable() {
                        @Override public void run() {
                            if (payloadOff()
                                    || !payloadHasCurrentConsent()) {
                                showPayloadConsentDialog();
                            } else {
                                maybeSendPayloadThenPoll();
                                toast(getString(
                                        R.string.launch_try_again));
                            }
                        }
                    }, null});
            return;
        }
        if (launchInProgress) {
            toast(getString(R.string.launch_in_progress));
            return;
        }
        if (!monitoredTitleId.isEmpty()
                && !game.id.equalsIgnoreCase(monitoredTitleId.trim())) {
            final String current = monitoredTitleName.isEmpty()
                    ? monitoredTitleId : monitoredTitleName;
            final String currentId = monitoredTitleId.trim();
            LinearLayout box = column();
            box.addView(text(getString(R.string.launch_switch_msg,
                    current, game.name), 14, TEXT, false));
            themedDialog(getString(R.string.launch_title, game.name), box,
                    new String[]{getString(R.string.launch_confirm),
                            getString(R.string.cancel)},
                    new Runnable[]{new Runnable() {
                        @Override public void run() {
                            doLaunchGame(game, currentId, current);
                        }
                    }, null});
            return;
        }
        if (game.id.equalsIgnoreCase(monitoredTitleId.trim())) {
            toast(getString(R.string.launch_already_open, game.name));
            return;
        }
        doLaunchGame(game, "", "");
    }

    private void doLaunchGame(final GameTitle game,
                              final String currentId,
                              final String currentName) {
        final boolean isSwitch = currentId != null
                && !currentId.isEmpty();
        launchInProgress = true;
        logAction("launch", isSwitch
                ? "troca confirmada: fechar " + currentId
                        + " e abrir " + game.id
                : "pedido para abrir " + game.id);
        ensureNotificationPermission();
        toast(getString(isSwitch
                ? R.string.launch_switching : R.string.launch_opening,
                isSwitch ? currentName : game.name, game.name));
        final String host = ip();
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                PayloadClient.LaunchResult result = isSwitch
                        ? PayloadClient.switchGame(host, game.id,
                                currentId)
                        : PayloadClient.launch(host, game.id);
                if (isSwitch && !result.closedTitleId.isEmpty()) {
                    logAction("launch", "jogo atual fechado: "
                            + result.closedTitleId);
                }
                // Confirmacao SEMPRE pelo "jogando agora",
                // mesmo se a resposta do launch vier com erro
                // ou timeout: no teste real o jogo abriu e a
                // notificacao disse "nao abriu" (codigo cru /
                // timeout de leitura). Janela generosa (~90 s);
                // so desiste antes se o payload disser que nao
                // ha usuario logado (ai nao abre mesmo).
                boolean confirmed = false;
                boolean definitive = "no_user".equals(result.error)
                        || "bad_title_id".equals(result.error)
                        || "close_failed".equals(result.error)
                        || "current_changed".equals(result.error);
                int polls = definitive ? 3 : 45;
                for (int i = 0; i < polls && !confirmed; i++) {
                    if (i > 0) {
                        try { Thread.sleep(2000); }
                        catch (Exception ignored) {}
                    }
                    PayloadClient.Status st =
                            PayloadClient.probe(host);
                    if (st != null && game.id.equalsIgnoreCase(
                            st.titleId == null ? ""
                                    : st.titleId.trim())) {
                        confirmed = true;
                    }
                }
                final boolean ok = confirmed;
                // Notificacao/toast em linguagem clara, NUNCA
                // codigo cru; codigo e diagnostico vao so para
                // o log/relatorio.
                final String detail = ok ? ""
                        : "no_user".equals(result.error)
                                ? getString(
                                        R.string.launch_error_no_user)
                        : "close_failed".equals(result.error)
                                ? getString(
                                        R.string.launch_close_failed,
                                        currentName)
                        : "current_changed".equals(result.error)
                                ? getString(
                                        R.string.launch_current_changed)
                                : getString(
                                        R.string.launch_failed_generic);
                logAction("launch", game.id
                        + (ok ? " abriu (confirmado pelo console)"
                                : " nao abriu: " + detail));
                ErrorLog.record(MainActivity.this, "launch",
                        game.id + (ok ? " ok " : " falhou ")
                                + detail + " [code=" + result.code
                                + " error=" + result.error + " "
                                + result.diag + "]");
                launchInProgress = false;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        // Mesmo id nos dois casos: sucesso
                        // substitui qualquer erro anterior do
                        // mesmo pedido, nunca empilha contradicao.
                        if (ok) {
                            toast(getString(R.string.launch_success,
                                    game.name));
                            notifyUser("notify_launch",
                                    getString(R.string.launch_success,
                                            game.name),
                                    getString(game.isApp
                                                    ? R.string.launch_success_body_app
                                                    : R.string.launch_success_body),
                                    4301, game.cover != null
                                            ? game.cover
                                            : resolveTitleCover(
                                                    game.id));
                        } else {
                            toast(getString(R.string.launch_failed,
                                    game.name, detail));
                            notifyUser("notify_launch",
                                    getString(R.string.launch_failed_title,
                                            game.name),
                                    detail, 4301, game.cover != null
                                            ? game.cover
                                            : resolveTitleCover(
                                                    game.id));
                        }
                    }
                });
            }
        });
    }

    private View buildInstallPage() {
        LinearLayout content = column();
        content.addView(text(getString(R.string.install), 24, TEXT, true));
        TextView sub = text(getString(R.string.install_sub), 13, MUTED, false);
        sub.setPadding(0, dp(2), 0, dp(6));
        content.addView(sub);

        content.addView(sectionLabel(getString(R.string.pkg_section)));
        LinearLayout pkgCard = glassCard();
        pkgCard.addView(text(getString(R.string.two_paths), 14, TEXT, true));
        TextView explain = text(getString(R.string.pkg_explain2), 13, MUTED, false);
        explain.setPadding(0, dp(6), 0, 0);
        pkgCard.addView(explain);
        Button pickPkg = primaryButton(getString(R.string.pick_pkg2));
        pickPkg.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.setType("*/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(intent, REQ_PICK_PKG);
            }
        });
        pkgCard.addView(pickPkg);
        installProgress = new ProgressBar(this, null,
                android.R.attr.progressBarStyleHorizontal);
        installProgress.setVisibility(View.GONE);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.topMargin = dp(12);
        pkgCard.addView(installProgress, pp);
        installStatusView = text("", 13, MUTED, false);
        installStatusView.setPadding(0, dp(10), 0, 0);
        pkgCard.addView(installStatusView);
        content.addView(pkgCard);

        content.addView(sectionLabel(getString(R.string.payload_section)));
        LinearLayout binCard = glassCard();
        TextView binExplain = text(getString(R.string.payload_explain), 13, MUTED, false);
        binCard.addView(binExplain);
        Button pickBin = ghostButton(getString(R.string.pick_payload));
        pickBin.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.setType("*/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(intent, REQ_PICK_BIN);
            }
        });
        binCard.addView(pickBin);
        content.addView(binCard);

        return scrollPage(content);
    }

    /** Capa conhecida para um .pkg: casa title ID ou nome do
     *  jogo no nome do arquivo; sem casamento, null (notificacao
     *  normal com icone do app). */
    private Bitmap coverForPkgName(String pkgName) {
        if (pkgName == null) return null;
        String lower = pkgName.toLowerCase(Locale.US);
        for (GameTitle g : allGames) {
            if (lower.contains(g.id.toLowerCase(Locale.US))) {
                return g.cover != null ? g.cover
                        : resolveTitleCover(g.id);
            }
        }
        for (GameTitle g : allGames) {
            String gn = normalizeTitle(g.name);
            if (gn.length() >= 4 && normalizeTitle(pkgName)
                    .contains(gn)) {
                return g.cover != null ? g.cover
                        : resolveTitleCover(g.id);
            }
        }
        return null;
    }

    // ------------------------------------------------ Instalacao .pkg
    // Portas do Remote Package Installer: forks novos (ex.
    // 3.58) escutam na 12801; o RPI classico do flatz, na
    // 12800. Sonda as duas, nesta ordem, e usa a que responder.
    private static final int[] RPI_PORTS = {12801, 12800};
    private volatile boolean rpiRawProgressLogged = false;

    /** Primeira porta do RPI que aceita conexao, ou -1. */
    private int probeRpiPort(String ip, int timeoutMs) {
        for (int port : RPI_PORTS) {
            Socket probe = new Socket();
            try {
                probe.connect(new InetSocketAddress(ip, port),
                        timeoutMs);
                return port;
            } catch (Exception ignored) {
            } finally {
                try { probe.close(); }
                catch (Exception ignored) {}
            }
        }
        return -1;
    }

    // Um .pkg por vez: RPI (12801/12800) quando aberto, servindo o
    // arquivo por HTTP local com Range e POST /api/install;
    // RPI fechado = fallback FTP para /data/pkg, explicado na
    // tela. Sem fila, sem progresso oficial do RPI e sem
    // cancelamento nesta versao: quem acompanha a instalacao
    // direta e a TV, e o celular serve o arquivo ate o fim.

    private void uploadPkg(final Uri uri, final String name,
                           final long size) {
        logAction("install", "enviar .pkg " + name
                + (size > 0 ? " (" + mb(size) + ")" : ""));
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                installTransferActive = true;
                try {
                    final String ip = ip();
                    if (ip.isEmpty()) {
                        installUi(getString(
                                R.string.configure_ip_home), RED, -1);
                        return;
                    }
                    installUi(getString(R.string.rpi_trying),
                            MUTED, 0);
                    int rpiPort = probeRpiPort(ip, 2500);
                    if (rpiPort < 0) {
                        logAction("install", "RPI fechado nas "
                                + "portas 12801/12800; "
                                + "fallback FTP para " + name);
                        installUi(getString(
                                R.string.rpi_closed_fallback),
                                YELLOW, 0);
                        uploadPkgFtp(uri, name, size);
                        return;
                    }
                    logAction("install", "RPI aberto na porta "
                            + rpiPort + "; instalando direto: "
                            + name);
                    String error = tryRpiInstall(ip, rpiPort, uri,
                            name, size);
                    if (error == null) return;
                    logAction("install", name
                            + " nao aceito no RPI: " + error
                            + "; fallback FTP");
                    installUi(getString(
                            R.string.rpi_failed_fallback, error),
                            YELLOW, 0);
                    uploadPkgFtp(uri, name, size);
                } catch (Throwable e) {
                    // Nunca derrubar o app por erro no envio:
                    // registra, mostra na tela e libera o estado.
                    String msg = e instanceof Exception
                            ? shortError((Exception) e)
                            : e.getClass().getSimpleName();
                    ErrorLog.record(MainActivity.this,
                            "install", name + ": " + msg);
                    logAction("install",
                            "envio interrompido: " + msg);
                    installUi(getString(
                            R.string.upload_failed, msg),
                            RED, -1);
                    TransferNotifier failNote =
                            new TransferNotifier(
                                    MainActivity.this,
                                    "notify_install", "install",
                                    getString(R.string
                                            .transfer_install_failed_title));
                    failNote.fail(getString(
                            R.string.transfer_pkg_failed,
                            name, msg));
                } finally {
                    installTransferActive = false;
                    // Refresh da biblioteca agendado durante
                    // a transferencia roda AGORA (antes ficava
                    // pendente ate a proxima leitura).
                    if (libraryRefreshPending) {
                        libraryRefreshPending = false;
                        requestLibraryRefresh(
                                libraryRefreshReason);
                    }
                }
            }
        }, "install");
    }

    private void installUi(final String text, final int color,
                           final int pct) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (installStatusView != null) {
                    installStatusView.setTextColor(color);
                    installStatusView.setText(text);
                }
                if (installProgress != null) {
                    if (pct < 0) {
                        installProgress.setVisibility(View.GONE);
                    } else {
                        installProgress.setVisibility(View.VISIBLE);
                        installProgress.setIndeterminate(false);
                        installProgress.setMax(100);
                        installProgress.setProgress(
                                Math.max(0, Math.min(100, pct)));
                    }
                }
            }
        });
    }

    /**
     * Instalacao direta pelo RPI: serve o .pkg por HTTP local
     * (Range, varias conexoes com teto) e registra a tarefa com
     * POST /api/install. Retorna null se o RPI aceitou e o
     * arquivo foi servido, "closed" se o RPI sumiu, ou o
     * motivo da falha. Sem progresso oficial nesta versao:
     * o acompanhamento e pela TV.
     */
    private String tryRpiInstall(final String ip, final int rpiPort,
                              final Uri uri,
                              final String name, final long size) {
        final String localIp = localIpFor(ip);
        if (localIp == null) return "sem IP local";
        final ServerSocket server;
        try {
            server = new ServerSocket(0);
        } catch (Exception e) {
            return shortError(e);
        }
        final long[] served = {0};
        final java.util.concurrent.Semaphore slots =
                new java.util.concurrent.Semaphore(4);
        Thread serverThread = new Thread(new Runnable() {
            @Override public void run() {
                try {
                    server.setSoTimeout(60000);
                    while (!server.isClosed()) {
                        final Socket client;
                        try {
                            client = server.accept();
                        } catch (SocketTimeoutException e) {
                            continue;
                        }
                        Thread t = new Thread(new Runnable() {
                            @Override public void run() {
                                boolean acquired = false;
                                try {
                                    slots.acquire();
                                    acquired = true;
                                    servePkgOnce(client, uri, size,
                                            served);
                                } catch (Exception ignored) {
                                } finally {
                                    if (acquired) slots.release();
                                    try { client.close(); }
                                    catch (Exception ignored) {}
                                }
                            }
                        });
                        t.setDaemon(true);
                        t.start();
                    }
                } catch (Exception ignored) {
                }
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
        String token = Long.toHexString(
                System.currentTimeMillis());
        String url = "http://" + localIp + ":"
                + server.getLocalPort() + "/pkg/" + token + ".pkg";
        String resp = "";
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ip, rpiPort), 4000);
            socket.setSoTimeout(10000);
            String json = "{\"type\":\"direct\",\"packages\":[\""
                    + url + "\"]}";
            OutputStream out = socket.getOutputStream();
            String req = "POST /api/install HTTP/1.0\r\nHost: "
                    + ip + "\r\nContent-Type: application/json"
                    + "\r\nContent-Length: "
                    + json.getBytes(StandardCharsets.UTF_8).length
                    + "\r\n\r\n" + json;
            out.write(req.getBytes(StandardCharsets.UTF_8));
            out.flush();
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            InputStream in = socket.getInputStream();
            while ((n = in.read(buf)) != -1) {
                body.write(buf, 0, n);
            }
            resp = body.toString("UTF-8");
        } catch (Exception ignored) {
            resp = "";
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
        if (resp.isEmpty()) {
            try { server.close(); } catch (Exception ignored) {}
            return "sem resposta do RPI";
        }
        if (!resp.contains("\"success\": true")
                && !resp.contains("\"success\":true")
                && !resp.contains("HTTP/1.1 200")
                && !resp.contains("HTTP/1.0 200")) {
            try { server.close(); } catch (Exception ignored) {}
            return "error: " + resp.trim();
        }
        logAction("install", "RPI aceitou " + name
                + " (porta " + rpiPort + ")");
        installUi(getString(R.string.rpi_install_started),
                GREEN, 0);
        // Titulo limpo (nunca nome de arquivo cru), card na
        // Home e registro p/ reconciliar com o vigia: uma
        // instalacao = uma notificacao/card.
        final String cleanLabel = cleanPkgLabel(name);
        final TransferNotifier transfer = new TransferNotifier(
                this, "notify_install", "install",
                getString(R.string.transfer_install_title));
        rpiActiveName = name;
        rpiActiveLabel = cleanLabel;
        rpiActiveTitleId = "";
        rpiActiveNote = transfer;
        rpiAdoptedByWatcher = false;
        rpiRawProgressLogged = false;
        publishInstallState(RPI_CARD_ID, cleanLabel, size, 1,
                coverForPkgName(name));
        transfer.start(getString(
                R.string.transfer_installing, cleanLabel));
        // task_id da resposta do /api/install: com ele da para
        // acompanhar o progresso real via
        // /api/get_task_progress. ATENCAO: o RPI responde os
        // numeros em HEX sem aspas (0x...) — parse decimal
        // lia 0 pra sempre e o polling nunca confirmava.
        long taskId = parseRpiTaskId(resp);
        logAction("install", "RPI task_id="
                + (taskId >= 0 ? String.valueOf(taskId)
                        : "ausente"));
        boolean installConfirmed = false;
        boolean installFailed = false;
        boolean resolvedByWatcher = false;
        String failDetail = "";
        long deadline = System.currentTimeMillis()
                + 6L * 60 * 60 * 1000;
        long lastPoll = 0;
        int pollsWithoutProgress = 0;
        int fullPolls = 0;
        long lastAdvanceMs = System.currentTimeMillis();
        long lastAdvanceValue = -1;
        long lastProgressLogMs = 0;
        int lastLoggedPct = -1;
        int lastCardPct = -1;
        while (System.currentTimeMillis() < deadline) {
            long now = System.currentTimeMillis();
            // Vigia/biblioteca confirmou primeiro: encerra
            // sem postar conclusao duplicada.
            if (transfer.isFinished()) {
                resolvedByWatcher = true;
                break;
            }
            if (taskId >= 0 && now - lastPoll >= 3000) {
                lastPoll = now;
                long[] prog = pollRpiProgress(ip, rpiPort,
                        taskId);
                boolean legible = prog != null
                        && (prog[1] > 0 || prog[0] > 0
                                || prog[2] != 0);
                if (legible) {
                    pollsWithoutProgress = 0;
                    // prog: transferred, total, estado,
                    // preparing%, local_copy%
                    if (prog[2] == 1) {
                        installConfirmed = true;
                        break;
                    }
                    if (prog[2] == 2) {
                        installFailed = true;
                        failDetail = "RPI";
                        break;
                    }
                    int pct = prog[1] > 0 ? (int) Math.min(
                            100, prog[0] * 100 / prog[1]) : -1;
                    if (pct >= 0 && (Math.abs(pct
                                    - lastLoggedPct) >= 5
                            || now - lastProgressLogMs
                                    >= 30000)) {
                        lastLoggedPct = pct;
                        lastProgressLogMs = now;
                        logAction("install",
                                "RPI progresso: " + pct
                                        + "% (" + mb(prog[0])
                                        + "/" + mb(prog[1])
                                        + ") preparing="
                                        + prog[3]
                                        + "% local_copy="
                                        + prog[4] + "% servido="
                                        + mb(served[0]));
                    }
                    long advance = prog[0] + prog[3]
                            + prog[4];
                    if (advance != lastAdvanceValue) {
                        lastAdvanceValue = advance;
                        lastAdvanceMs = now;
                    }
                    if (prog[1] > 0 && prog[0] >= prog[1]) {
                        fullPolls++;
                    } else {
                        fullPolls = 0;
                    }
                    if (!rpiAdoptedByWatcher) {
                        if (prog[1] > 0
                                && prog[0] < prog[1]) {
                            transfer.progress(prog[0],
                                    prog[1]);
                        } else {
                            transfer.indeterminate(getString(
                                    R.string.transfer_installing,
                                    cleanLabel));
                        }
                    }
                    if (pct >= 0 && pct != lastCardPct
                            && !rpiAdoptedByWatcher) {
                        lastCardPct = pct;
                        publishInstallState(RPI_CARD_ID,
                                cleanLabel, prog[0], 1,
                                coverForPkgName(name));
                    }
                } else {
                    pollsWithoutProgress++;
                    if (pollsWithoutProgress == 3
                            || pollsWithoutProgress % 20
                                    == 0) {
                        logAction("install",
                                "RPI sem progresso legivel ("
                                        + pollsWithoutProgress
                                        + " consultas); "
                                        + "acompanhando pelo "
                                        + "arquivo servido ("
                                        + mb(served[0]) + "/"
                                        + mb(size) + ")");
                    }
                    if (!rpiAdoptedByWatcher) {
                        transfer.progress(served[0], size);
                    }
                }
            } else if (taskId < 0
                    && !rpiAdoptedByWatcher) {
                transfer.progress(served[0], size);
                installUi(getString(R.string.rpi_serving,
                        cleanLabel, mb(served[0])), MUTED,
                        size > 0 ? (int) (served[0] * 100
                                / size) : 0);
            }
            if (served[0] > lastAdvanceValue
                    && taskId < 0) {
                lastAdvanceValue = served[0];
                lastAdvanceMs = now;
            }
            // Confirmacao real: baixou tudo (transferred >=
            // total) sustentado por ~15 s de consultas.
            if (fullPolls >= 5 && size > 0
                    && served[0] >= size) {
                installConfirmed = true;
                logAction("install", "RPI: download "
                        + "completo confirmado ("
                        + fullPolls + " consultas em 100%)");
                break;
            }
            // Sem task_id: serviu tudo = fim do nosso alcance,
            // vigia assume o acompanhamento no console.
            if (taskId < 0 && size > 0
                    && served[0] >= size) {
                break;
            }
            // Progresso ilegivel mas arquivo ja baixado:
            // nao declara conclusao; vigia assume.
            if (taskId >= 0 && size > 0
                    && served[0] >= size
                    && pollsWithoutProgress >= 10) {
                break;
            }
            // Travado de verdade: sem avanco nenhum.
            long stallMs = now - lastAdvanceMs;
            if (size > 0 && served[0] >= size
                    && stallMs > 120000) {
                logAction("install", "RPI sem avanco por "
                        + (stallMs / 1000)
                        + " s com arquivo baixado; vigia "
                        + "assume o acompanhamento");
                break;
            }
            if (stallMs > 300000) {
                installFailed = true;
                failDetail = "timeout";
                logAction("install", "RPI sem avanco por "
                        + (stallMs / 1000)
                        + " s; encerrando com falha");
                break;
            }
            try { Thread.sleep(2000); }
            catch (InterruptedException ignored) { break; }
        }
        try { Thread.sleep(1000); }
        catch (InterruptedException ignored) {}
        try { server.close(); } catch (Exception ignored) {}
        if (resolvedByWatcher || transfer.isFinished()) {
            // Uma conclusao so: a do vigia/biblioteca.
            logAction("install", "instalacao via RPI "
                    + "concluida pelo vigia/biblioteca: "
                    + cleanLabel);
            markRpiRecent(name, rpiActiveLabel);
            INSTALL_STATES.remove(RPI_CARD_ID);
            notifyInstallUi();
            clearRpiActive();
            requestLibraryRefresh(
                    "instalacao via RPI concluida: "
                            + cleanLabel);
            return null;
        }
        logAction("install", "arquivo servido ao RPI: " + name
                + (installConfirmed
                        ? "; instalacao confirmada"
                        : installFailed
                                ? "; RPI relatou falha"
                                : "; conclusao nao confirmada"
                                        + " pelo RPI, vigia "
                                        + "assume"));
        if (installFailed) {
            transfer.setTitle(getString(
                    R.string.transfer_install_failed_title));
            transfer.fail(getString(
                    R.string.transfer_install_failed,
                    cleanLabel, failDetail));
            installUi(getString(
                    R.string.transfer_install_failed,
                    cleanLabel, failDetail), RED, -1);
            INSTALL_STATES.remove(RPI_CARD_ID);
            notifyInstallUi();
            clearRpiActive();
        } else if (installConfirmed) {
            transfer.setTitle(getString(
                    R.string.transfer_install_done_title));
            transfer.finish(getString(
                    R.string.transfer_install_done,
                    cleanLabel), coverForPkgName(name));
            installUi(getString(
                    R.string.transfer_install_done,
                    cleanLabel), GREEN, 100);
            if (!rpiActiveTitleId.isEmpty()) {
                KnownTitles.markNotified(this,
                        rpiActiveTitleId);
            }
            markRpiRecent(name, cleanLabel);
            publishInstallState(RPI_CARD_ID, cleanLabel,
                    size, 2, coverForPkgName(name));
            removeInstallStateLater(RPI_CARD_ID);
            clearRpiActive();
            // Titulo novo na biblioteca sem refresh manual:
            // agenda e o finally do upload consome na hora;
            // ciclo curto do sync cobre o resto.
            requestLibraryRefresh(
                    "instalacao via RPI confirmada: "
                            + cleanLabel);
        } else {
            // Nao confirmado: NADA de conclusao ambigua nem
            // barrinha morta — progresso segue vivo, card
            // segue na Home e o vigia adota quando detectar
            // o titulo. Se ninguem adotar em 10 min, encerra
            // honesto (sem "confira na TV": e PS4).
            transfer.indeterminate(getString(
                    R.string.transfer_install_tracking,
                    cleanLabel));
            installUi(getString(
                    R.string.transfer_install_tracking,
                    cleanLabel), TEXT, 100);
            new android.os.Handler(android.os.Looper
                    .getMainLooper()).postDelayed(
                    new Runnable() {
                @Override public void run() {
                    if (rpiActiveNote == transfer
                            && !rpiAdoptedByWatcher
                            && !transfer.isFinished()) {
                        transfer.setTitle(getString(
                                R.string
                                .transfer_install_unknown_title));
                        transfer.finish(getString(
                                R.string
                                .transfer_install_unknown,
                                cleanLabel),
                                coverForPkgName(name));
                        INSTALL_STATES.remove(RPI_CARD_ID);
                        notifyInstallUi();
                        markRpiRecent(name, cleanLabel);
                        clearRpiActive();
                        logAction("install",
                                "vigia nao adotou em 10 "
                                        + "min; encerrando "
                                        + "sem confirmacao: "
                                        + cleanLabel);
                    }
                }
            }, 10L * 60 * 1000);
        }
        return null;
    }

    /** task_id numerico da resposta do RPI, ou -1. */
    private long parseRpiTaskId(String resp) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("\"task_id\"\\s*:\\s*\"?(-?\\d+)")
                    .matcher(resp == null ? "" : resp);
            if (m.find()) return Long.parseLong(m.group(1));
        } catch (Exception ignored) {}
        return -1;
    }

    /** Numero JSON do RPI: decimal, HEX sem aspas (0x...,
     *  formato real do get_task_progress) ou entre aspas. */
    private long jsonLong(String body, String... keys) {
        for (String key : keys) {
            try {
                java.util.regex.Matcher m = java.util.regex.Pattern
                        .compile("\"" + key
                                + "\"\\s*:\\s*\"?"
                                + "(-?0[xX][0-9a-fA-F]+"
                                + "|-?\\d+)")
                        .matcher(body);
                if (m.find()) {
                    String v = m.group(1);
                    boolean neg = v.startsWith("-");
                    String digits = neg
                            ? v.substring(1) : v;
                    long parsed = digits.startsWith("0x")
                            || digits.startsWith("0X")
                            ? Long.parseLong(
                                    digits.substring(2), 16)
                            : Long.parseLong(digits);
                    return neg ? -parsed : parsed;
                }
            } catch (Exception ignored) {}
        }
        return -1;
    }

    /**
     * Progresso da tarefa no RPI (POST /api/get_task_progress).
     * Retorna {transferido, total, estado} com estado 0
     * rodando / 1 concluido / 2 falha, ou null se a resposta
     * nao for legivel. Parse defensivo: aceita os nomes de
     * campo conhecidos e qualquer falha vira null + log.
     */
    private long[] pollRpiProgress(String ip, int rpiPort,
                                   long taskId) {
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(ip, rpiPort), 3000);
            socket.setSoTimeout(5000);
            String json = "{\"task_id\":" + taskId + "}";
            OutputStream out = socket.getOutputStream();
            String req = "POST /api/get_task_progress HTTP/1.0"
                    + "\r\nHost: " + ip
                    + "\r\nContent-Type: application/json"
                    + "\r\nContent-Length: "
                    + json.getBytes(StandardCharsets.UTF_8).length
                    + "\r\n\r\n" + json;
            out.write(req.getBytes(StandardCharsets.UTF_8));
            out.flush();
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            InputStream in = socket.getInputStream();
            while ((n = in.read(buf)) != -1) {
                body.write(buf, 0, n);
                if (body.size() > 65536) break;
            }
            String resp = body.toString("UTF-8");
            int split = resp.indexOf("\r\n\r\n");
            String payload = split >= 0
                    ? resp.substring(split + 4) : resp;
            if (!rpiRawProgressLogged) {
                rpiRawProgressLogged = true;
                String raw = payload.replaceAll(
                        "https?://[^\"\\s]+", "<url>")
                        .replaceAll("\\s+", " ").trim();
                logAction("install",
                        "RPI progresso resposta (1a): "
                                + (raw.length() > 240
                                        ? raw.substring(0, 240)
                                        : raw));
            }
            if (payload.contains("\"error\"")
                    && !payload.contains("\"transferred\"")
                    && !payload.contains("\"length\"")) {
                // Tarefa sumiu: em geral = terminou e foi
                // removida da lista do RPI.
                logAction("install",
                        "RPI: tarefa nao encontrada no progresso");
                return new long[]{0, 0, 1, 100, 100};
            }
            long transferred = jsonLong(payload,
                    "transferred_total", "transferred",
                    "downloaded", "bytes_transferred");
            long total = jsonLong(payload,
                    "length_total", "length", "total",
                    "size", "bytes_total");
            long errorCode = jsonLong(payload,
                    "error_code", "errorCode");
            long state = 0;
            String lower = payload.toLowerCase(Locale.US);
            if (errorCode > 0 || lower.contains("\"failed\"")
                    || lower.contains("\"error\":true")) {
                state = 2;
            } else if (lower.contains("\"finished\"")
                    || lower.contains("\"completed\"")
                    || lower.contains("\"done\"")
                    || (total > 0 && transferred >= total
                            && (lower.contains("preparing_percent")
                                    ? jsonLong(payload,
                                            "preparing_percent")
                                            >= 100
                                    : true)
                            && jsonLong(payload,
                                    "local_copy_percent") != 0
                            && jsonLong(payload,
                                    "local_copy_percent") >= 100)) {
                state = 1;
            }
            if (transferred < 0 && total < 0 && state == 0) {
                return null;
            }
            return new long[]{Math.max(0, transferred),
                    Math.max(0, total), state,
                    Math.max(0, jsonLong(payload,
                            "preparing_percent")),
                    Math.max(0, jsonLong(payload,
                            "local_copy_percent"))};
        } catch (Exception e) {
            logAction("install", "RPI progresso ilegivel: "
                    + shortError(e));
            return null;
        } finally {
            try { socket.close(); } catch (Exception ignored) {}
        }
    }

    /** Serve o .pkg uma vez, respeitando Range e HEAD. */
    private void servePkgOnce(Socket client, Uri uri, long size,
                              long[] served) {
        try {
            client.setSoTimeout(30000);
            InputStream reqIn = client.getInputStream();
            StringBuilder head = new StringBuilder();
            int b;
            while ((b = reqIn.read()) != -1) {
                head.append((char) b);
                if (head.toString().endsWith("\r\n\r\n")
                        || head.length() > 8192) break;
            }
            boolean headOnly = head.toString()
                    .startsWith("HEAD ");
            long start = 0;
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("Range:\\s*bytes=(\\d+)-")
                    .matcher(head.toString());
            if (m.find()) start = Long.parseLong(m.group(1));
            long total = size > 0 ? size : -1;
            long remaining = total > 0 ? total - start : -1;
            OutputStream out = client.getOutputStream();
            StringBuilder resp = new StringBuilder();
            resp.append(start > 0
                    ? "HTTP/1.1 206 Partial Content\r\n"
                    : "HTTP/1.1 200 OK\r\n");
            resp.append("Content-Type: application/octet-stream\r\n");
            resp.append("Accept-Ranges: bytes\r\n");
            if (remaining >= 0) {
                resp.append("Content-Length: ").append(remaining)
                        .append("\r\n");
                if (start > 0) {
                    resp.append("Content-Range: bytes ")
                            .append(start).append('-')
                            .append(total - 1).append('/')
                            .append(total).append("\r\n");
                }
            }
            resp.append("Connection: close\r\n\r\n");
            out.write(resp.toString()
                    .getBytes(StandardCharsets.UTF_8));
            if (headOnly) {
                out.flush();
                return;
            }
            InputStream in = getContentResolver()
                    .openInputStream(uri);
            if (in == null) return;
            long skipped = 0;
            while (skipped < start) {
                long sk = in.skip(start - skipped);
                if (sk <= 0) break;
                skipped += sk;
            }
            byte[] buf = new byte[65536];
            int n;
            long sentHere = 0;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                sentHere += n;
                synchronized (served) {
                    served[0] = Math.max(served[0],
                            start + sentHere);
                }
            }
            out.flush();
            in.close();
        } catch (Exception ignored) {
        }
    }

    /** IP local do celular na mesma sub-rede do PS4. */
    private String localIpFor(String ps4Ip) {
        String prefix = ps4Ip.contains(".")
                ? ps4Ip.substring(0, ps4Ip.lastIndexOf('.') + 1)
                : "";
        try {
            java.util.Enumeration<java.net.NetworkInterface> ifaces =
                    java.net.NetworkInterface.getNetworkInterfaces();
            String fallback = null;
            while (ifaces.hasMoreElements()) {
                java.net.NetworkInterface iface =
                        ifaces.nextElement();
                if (!iface.isUp() || iface.isLoopback()) continue;
                java.util.Enumeration<java.net.InetAddress> addrs =
                        iface.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    String host = addrs.nextElement()
                            .getHostAddress();
                    if (host == null || host.contains(":")) continue;
                    if (host.startsWith(prefix)) return host;
                    if (fallback == null
                            && (host.startsWith("192.168.")
                                    || host.startsWith("10."))) {
                        fallback = host;
                    }
                }
            }
            return fallback;
        } catch (Exception e) {
            return null;
        }
    }

    private void uploadPkgFtp(final Uri uri, final String name,
                              final long size) {
        final String ip = ip();
        if (ip.isEmpty()) {
            installUi(getString(R.string.configure_ip_home),
                    RED, -1);
            return;
        }
        installUi(getString(R.string.sending_pkg, name),
                MUTED, 0);
        TransferNotifier transfer = new TransferNotifier(
                this, "notify_install", "install",
                getString(R.string.transfer_install_title));
        transfer.start(getString(
                R.string.transfer_sending_pkg, name));
        String error = null;
        FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
        InputStream in = null;
        try {
            ftp.connect();
            in = getContentResolver().openInputStream(uri);
            if (in == null) {
                throw new java.io.IOException(
                        getString(R.string.open_file_failed));
            }
            final long[] lastUi = {0};
            ftp.upload("/data/pkg/" + name, in, size,
                    new FtpClient.ProgressListener() {
                        @Override
                        public void onProgress(long sent,
                                               long total) {
                            transfer.progress(sent, total);
                            long now = System.currentTimeMillis();
                            if (total > 0
                                    && now - lastUi[0] > 250) {
                                lastUi[0] = now;
                                int pct = (int) (sent * 100 / total);
                                installUi(getString(
                                        R.string.sending_progress,
                                        name, pct, mb(sent),
                                        mb(total)), MUTED, pct);
                            }
                        }
                    });
        } catch (Throwable e) {
            // SecurityException do provedor, OOM, provedor
            // morto (MIUI/HyperOS) etc.: vira erro visivel e
            // log, nunca crash sem registro (issue #1).
            error = e instanceof Exception
                    ? friendlyError((Exception) e,
                            getString(R.string.pkg_hint))
                    : e.getClass().getSimpleName();
            ErrorLog.record(MainActivity.this, "install",
                    name + ": " + error);
        } finally {
            try { if (in != null) in.close(); }
            catch (Exception ignored) {}
            ftp.close();
        }
        if (error != null) {
            installUi(getString(R.string.upload_failed, error),
                    RED, -1);
            logAction("install", name
                    + " falhou no FTP: " + error);
            transfer.setTitle(getString(
                    R.string.transfer_install_failed_title));
            transfer.fail(getString(
                    R.string.transfer_pkg_failed, name, error));
        } else {
            installUi(getString(R.string.pkg_sent, name),
                    TEXT, 100);
            logAction("install", "enviado via FTP: " + name);
            transfer.setTitle(getString(
                    R.string.transfer_install_unknown_title));
            transfer.finish(getString(
                    R.string.transfer_pkg_sent, name),
                    coverForPkgName(name));
        }
    }

    private void confirmAndSendPayload(final Uri uri, final String name,
                                       final long size) {
        final String ip = ip();
        if (ip.isEmpty()) {
            toast(getString(R.string.configure_ip_home));
            return;
        }
        LinearLayout box = column();
        box.addView(text(getString(R.string.send_payload_msg, name,
                (size > 0 ? " (" + mb(size) + ")" : ""), ip),
                14, TEXT, false));
        themedDialog(getString(R.string.send_payload_title), box,
                new String[]{getString(R.string.send_now),
                        getString(R.string.cancel)},
                new Runnable[]{new Runnable() {
                    @Override public void run() { sendPayload(uri, name); }
                }, null});
    }

    private void sendPayload(final Uri uri, final String name) {
        final String ip = ip();
        installStatusView.setTextColor(MUTED);
        installStatusView.setText(getString(R.string.sending_payload, name));
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String error = null;
                Socket socket = new Socket();
                try {
                    InputStream in = getContentResolver().openInputStream(uri);
                    if (in == null) throw new java.io.IOException(getString(R.string.open_file_failed));
                    socket.connect(new InetSocketAddress(ip, 9090), 4000);
                    OutputStream out = socket.getOutputStream();
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) != -1) {
                        out.write(buf, 0, n);
                    }
                    out.flush();
                    in.close();
                } catch (Exception e) {
                    error = friendlyError(e,
                            getString(R.string.binloader_hint));
                } finally {
                    try { socket.close(); } catch (Exception ignored) {}
                }
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (err != null) {
                            installStatusView.setTextColor(RED);
                            installStatusView.setText(getString(R.string.payload_failed, err));
                        } else {
                            installStatusView.setTextColor(TEXT);
                            installStatusView.setText(getString(R.string.payload_sent, name));
                        }
                    }
                });
            }
        });
    }

    // --------------------------------------------------------------- Sistema

    private View buildSystemPage() {
        LinearLayout content = column();
        content.addView(text(getString(R.string.system), 24, TEXT, true));
        TextView sub = text(getString(R.string.system_sub), 13, MUTED, false);
        sub.setPadding(0, dp(2), 0, dp(6));
        content.addView(sub);

        // Temperatura no TOPO de Sistema (monitoramento), nao
        // enterrada depois de velocidade/payload.
        content.addView(sectionLabel(getString(R.string.temp_section)));
        // Um card por sensor, lado a lado com respiro: rótulo,
        // valor grande e faixa (frio/morno/quente). Cooler e o
        // aviso de sem leitura ficam discretos embaixo, sem
        // frase longa dominando a seção.
        LinearLayout tempRow = new LinearLayout(this);
        tempRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tempRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tempRowLp.topMargin = dp(12);
        tempRow.setLayoutParams(tempRowLp);
        tempCpuCard = sensorCard(getString(R.string.temp_cpu_label));
        tempCpuValueView = (TextView) tempCpuCard.getChildAt(1);
        tempCpuBandView = (TextView) tempCpuCard.getChildAt(2);
        LinearLayout.LayoutParams cpuLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cpuLp.rightMargin = dp(6);
        tempRow.addView(tempCpuCard, cpuLp);
        tempSocCard = sensorCard(getString(R.string.temp_soc_label));
        tempSocValueView = (TextView) tempSocCard.getChildAt(1);
        tempSocBandView = (TextView) tempSocCard.getChildAt(2);
        LinearLayout.LayoutParams socLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        socLp.leftMargin = dp(6);
        tempRow.addView(tempSocCard, socLp);
        content.addView(tempRow);
        payloadTempView = text("", 12, MUTED, false);
        payloadTempView.setPadding(dp(4), dp(10), dp(4), 0);
        content.addView(payloadTempView);
        tempGraphView = new View(this) {
            @Override protected void onDraw(
                    android.graphics.Canvas canvas) {
                super.onDraw(canvas);
                if (tempHistory.size() < 2) return;
                android.graphics.Paint paint =
                        new android.graphics.Paint();
                paint.setColor(ACCENT);
                paint.setStrokeWidth(dp(2));
                paint.setStyle(
                        android.graphics.Paint.Style.STROKE);
                paint.setAntiAlias(true);
                int min = 40, max = 90;
                android.graphics.Path path =
                        new android.graphics.Path();
                for (int i = 0; i < tempHistory.size(); i++) {
                    float x = getWidth() * i
                            / (float) (tempHistory.size() - 1);
                    float frac = (tempHistory.get(i) - min)
                            / (float) (max - min);
                    frac = Math.max(0f, Math.min(1f, frac));
                    float y = getHeight() * (1f - frac);
                    if (i == 0) path.moveTo(x, y);
                    else path.lineTo(x, y);
                }
                canvas.drawPath(path, paint);
            }
        };
        tempGraphView.setLayoutParams(
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(64)));
        content.addView(tempGraphView);
        tempFanView = text(getString(R.string.temp_fan_short),
                12, MUTED, false);
        tempFanView.setPadding(dp(4), dp(4), dp(4), 0);
        tempFanView.setVisibility(View.GONE); // cooler sem leitura some da UI
        updateTemperatureUi(payloadTempC, payloadSocTempC,
                payloadActive);

        content.addView(sectionLabel(getString(R.string.diag_section)));
        LinearLayout card = glassCard();
        diagRows = column();
        card.addView(diagRows);
        Button refresh = primaryButton(getString(R.string.refresh_status));
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { refreshSystemPage(); }
        });
        card.addView(refresh);
        systemStatusView = text(getString(R.string.system_tap_refresh),
                12, MUTED, false);
        systemStatusView.setPadding(dp(4), dp(10), dp(4), 0);
        systemStatusView.setVisibility(View.GONE);
        Button shareDiagBtn = ghostButton(getString(R.string.share_diag));
        shareDiagBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { shareDiagnostic(); }
        });
        card.addView(shareDiagBtn);
        Button copyDiagBtn = ghostButton(getString(R.string.copy_diag));
        copyDiagBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { copyDiagnostic(); }
        });
        card.addView(copyDiagBtn);
        Button consoleNameBtn = ghostButton(
                getString(R.string.console_name_edit));
        consoleNameBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showConsoleNameDialog();
            }
        });
        card.addView(consoleNameBtn);
        Button henVersionBtn = ghostButton(
                getString(R.string.hen_version_manual_edit));
        henVersionBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                showHenVersionDialog();
            }
        });
        card.addView(henVersionBtn);
        content.addView(card);
        updateDiagRows();

        // Teste de velocidade: 3 cards separados e rotulados.
        content.addView(sectionLabel(getString(R.string.speed_section)));
        LinearLayout speedCard = glassCard();
        speedCard.addView(text(getString(R.string.speed_explain),
                13, MUTED, false));
        TextView serverLabel = text(
                getString(R.string.speed_server_label), 13, TEXT, true);
        serverLabel.setPadding(0, dp(14), 0, 0);
        speedCard.addView(serverLabel);
        speedUrlField = inputField(getString(R.string.speed_server_hint),
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_URI);
        speedUrlField.setText(prefs.getString("speed_url",
                "http://cachefly.cachefly.net/100mb.test"));
        speedCard.addView(speedUrlField);
        speedCard.addView(text(
                getString(R.string.speed_upload_unavailable),
                12, MUTED, false));
        content.addView(speedCard);

        LinearLayout phoneCard = glassCard();
        phoneCard.addView(text(getString(R.string.speed_phone_title),
                16, TEXT, true));
        phoneCard.addView(text(getString(R.string.speed_phone_desc),
                13, MUTED, false));
        speedPhoneResult = text(getString(R.string.speed_not_run),
                14, TEXT, true);
        speedPhoneResult.setPadding(0, dp(10), 0, 0);
        phoneCard.addView(speedPhoneResult);
        speedPhoneProgress = progressBar(0);
        speedPhoneProgress.setVisibility(View.GONE);
        phoneCard.addView(speedPhoneProgress);
        speedPhoneBtn = primaryButton(getString(R.string.speed_run));
        speedPhoneBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runPhoneSpeed(); }
        });
        phoneCard.addView(speedPhoneBtn);
        content.addView(phoneCard);

        LinearLayout localCard = glassCard();
        localCard.addView(text(getString(R.string.speed_local_title),
                16, TEXT, true));
        localCard.addView(text(getString(R.string.speed_local_desc),
                13, MUTED, false));
        speedLocalResult = text(getString(R.string.speed_not_run),
                14, TEXT, true);
        speedLocalResult.setPadding(0, dp(10), 0, 0);
        localCard.addView(speedLocalResult);
        speedLocalProgress = progressBar(0);
        speedLocalProgress.setVisibility(View.GONE);
        localCard.addView(speedLocalProgress);
        speedLocalBtn = primaryButton(getString(R.string.speed_run));
        speedLocalBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runLocalSpeed(); }
        });
        localCard.addView(speedLocalBtn);
        content.addView(localCard);

        LinearLayout ps4Card = glassCard();
        ps4Card.addView(text(getString(R.string.speed_ps4_title),
                16, TEXT, true));
        ps4Card.addView(text(getString(R.string.speed_ps4_desc),
                13, MUTED, false));
        speedPs4Result = text(getString(R.string.speed_not_run),
                14, TEXT, true);
        speedPs4Result.setPadding(0, dp(10), 0, 0);
        ps4Card.addView(speedPs4Result);
        speedPs4Progress = progressBar(0);
        speedPs4Progress.setVisibility(View.GONE);
        ps4Card.addView(speedPs4Progress);
        speedPs4Btn = primaryButton(getString(R.string.speed_run));
        speedPs4Btn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runPs4Speed(); }
        });
        ps4Card.addView(speedPs4Btn);
        content.addView(ps4Card);

        content.addView(sectionLabel(getString(R.string.payload_section)));
        LinearLayout payloadCard = glassCard();
        payloadSystemStatusView = text("", 13, MUTED, false);
        payloadCard.addView(payloadSystemStatusView);
        TextView payloadSummary = text(
                getString(R.string.payload_system_summary), 13, MUTED, false);
        payloadSummary.setPadding(0, dp(10), 0, 0);
        payloadCard.addView(payloadSummary);
        payloadToggleBtn = ghostButton("");
        payloadToggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                // Liga/desliga sem recreate(): trocar a chave não
                // pode derrubar a conexão com o PS4.
                if (payloadEnabled()) {
                    confirmDeactivatePayload();
                } else {
                    // Ligar aqui NUNCA grava consentimento direto:
                    // abre o mesmo aviso completo, vinculado a esta
                    // versao do payload. Sem tocar em "Ativar" no
                    // aviso, nada e enviado nem sondado.
                    showPayloadConsentDialog();
                }
            }
        });
        payloadCard.addView(payloadToggleBtn);
        payloadResendBtn = ghostButton(
                getString(R.string.payload_resend));
        payloadResendBtn.setVisibility(View.GONE);
        payloadResendBtn.setOnClickListener(
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        confirmResendPayload();
                    }
                });
        payloadCard.addView(payloadResendBtn);
        payloadDiagView = text(payloadDiagnosticText(), 12, MUTED, false);
        payloadDiagView.setPadding(dp(4), dp(10), dp(4), 0);
        payloadDiagView.setVisibility(View.GONE);
        content.addView(payloadCard);
        refreshPayloadStatusUi();

        content.addView(sectionLabel(getString(R.string.about_section)));
        LinearLayout aboutCard = glassCard();
        aboutCard.addView(text(getString(R.string.about_text), 13, MUTED, false));
        content.addView(aboutCard);

        return scrollPage(content);
    }

    /** Uma linha do diagnóstico: bolinha de estado, rótulo e
     *  valor. Valor quebra em linhas, nunca corta nem encavala. */
    private LinearLayout diagRow(String label, String value, int color) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        row.setPadding(0, dp(7), 0, dp(7));
        TextView dot = text("●", 11, color, true);
        dot.setPadding(0, dp(2), dp(10), 0);
        row.addView(dot);
        TextView lab = text(label, 14, TEXT, true);
        row.addView(lab, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView val = text(value, 13, MUTED, false);
        val.setGravity(Gravity.END);
        row.addView(val, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f));
        return row;
    }

    private void addDiagDivider() {
        View d = new View(this);
        d.setBackgroundColor(GLASS_BORDER);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        diagRows.addView(d, p);
    }

    /** Diagnóstico apresentável: um item por linha, estado por
     *  cor. O texto cru continua recolhido em systemStatusView. */
    private void updateDiagRows() {
        if (diagRows == null) return;
        diagRows.removeAllViews();
        String ip = ip();
        diagRows.addView(diagRow(getString(R.string.diag_connection),
                connected && !ip.isEmpty()
                        ? getString(R.string.diag_connected) + " · " + ip
                        : getString(R.string.diag_disconnected),
                connected ? GREEN : RED));
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_console),
                consoleDisplayName(), MUTED));
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_hen),
                henInfo.known() ? henInfo.name
                        : getString(R.string.hen_unknown),
                henInfo.known() ? GREEN : MUTED));
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_hen_version),
                henVersionDisplay(), MUTED));
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_ftp_server),
                henInfo.known() && !henInfo.ftpVersion.isEmpty()
                        ? getString(R.string.diag_ftp_server_value,
                                henInfo.name, henInfo.ftpVersion)
                        : henInfo.banner.isEmpty()
                                ? getString(R.string.diag_unknown)
                                : henInfo.banner, MUTED));
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_ftp),
                !diagChecked ? getString(R.string.diag_not_checked)
                        : diagFtpMs >= 0
                                ? getString(R.string.diag_connected)
                                        + " · " + diagFtpMs + " ms"
                                : diagFtpError,
                diagFtpMs >= 0 ? GREEN : MUTED));
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_rpi),
                diagChecked ? diagRpi
                        : getString(R.string.diag_not_checked),
                MUTED));
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_binloader),
                getString(R.string.diag_binloader_value), MUTED));
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_payload),
                payloadActive
                        ? getString(R.string.diag_payload_active,
                                payloadRespondingVersion)
                        : getString(R.string.diag_payload_inactive),
                payloadActive ? GREEN : MUTED));
        if (payloadActive && !payloadFirmware.isEmpty()) {
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_firmware),
                payloadActive && !payloadFirmware.isEmpty()
                        ? prettyFirmware(payloadFirmware)
                        : getString(R.string.diag_unknown_payload),
                MUTED));
        }
        if (payloadActive && payloadFreeBytes >= 0) {
        addDiagDivider();
        boolean diskLow = payloadActive && payloadFreeBytes >= 0
                && payloadFreeBytes < 50L * 1024 * 1024 * 1024;
        boolean diskCritical = payloadActive
                && payloadFreeBytes >= 0
                && payloadFreeBytes < 20L * 1024 * 1024 * 1024;
        diagRows.addView(diagRow(getString(R.string.diag_free_space),
                payloadActive && payloadFreeBytes >= 0
                        ? gb(payloadFreeBytes) + (diskCritical
                                ? " ⚠️ " + getString(
                                        R.string.disk_almost_full)
                                : diskLow ? " ⚠️" : "")
                        : getString(R.string.diag_unknown),
                diskCritical ? RED : diskLow ? YELLOW : MUTED));
        }
        if (payloadActive && payloadDirectMemBytes > 0) {
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_memory),
                payloadActive && payloadDirectMemBytes > 0
                        ? gb(payloadDirectMemBytes)
                        : getString(R.string.diag_unknown), MUTED));
        }
        if (payloadActive && payloadTotalBytes > 0) {
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_storage_total),
                payloadActive && payloadTotalBytes > 0
                        ? gb(payloadTotalBytes)
                        : getString(R.string.diag_unknown_payload),
                MUTED));
        }
        if (!diagUsb.isEmpty() && !diagUsb.equals("none")) {
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_usb_storage),
                diagUsb.isEmpty()
                        ? getString(R.string.diag_not_checked)
                        : diagUsb.equals("none")
                                ? getString(
                                        R.string.diag_usb_not_detected)
                                : getString(
                                        R.string.diag_usb_detected_no_size),
                diagUsb.isEmpty() || diagUsb.equals("none")
                        ? MUTED : GREEN));
        }
        if (!payloadModel.isEmpty()) {
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_model),
                !payloadModel.isEmpty()
                        ? payloadModel
                        : getString(payloadActive
                                ? R.string.diag_not_reported_console
                                : R.string.diag_unknown_payload),
                MUTED));
        }
        if (payloadActive && payloadUptimeSeconds >= 0) {
        addDiagDivider();
        diagRows.addView(diagRow(getString(R.string.diag_uptime),
                payloadActive && payloadUptimeSeconds >= 0
                        ? formatUptime(payloadUptimeSeconds)
                        : getString(payloadActive
                                ? R.string.diag_not_reported_console
                                : R.string.diag_unknown_payload),
                MUTED));
        }
        // Cooler sem leitura: some da UI, log mantem.
        addDiagDivider();
        int count = prefs.getInt("library_count", 0);
        String when = lastSyncMs > 0
                ? new java.text.SimpleDateFormat("dd/MM HH:mm",
                        java.util.Locale.getDefault())
                        .format(new java.util.Date(lastSyncMs))
                : getString(R.string.sys_games_not_read);
        diagRows.addView(diagRow(getString(R.string.diag_library),
                count > 0 ? getString(R.string.diag_library_value,
                                count, when)
                        : getString(R.string.sys_games_not_read),
                MUTED));
    }

    /** Modelo so se parecer modelo (CUH-xxxx/PlayStation);
     *  lixo tipo "DG1002FGF84HT" e omitido, nao exibido. */
    private String cleanConsoleModel(String raw) {
        if (raw == null) return "";
        String m = raw.replaceAll("[^\\x20-\\x7E]", " ").trim()
                .replaceAll("\\s+", " ");
        java.util.regex.Matcher cuh = java.util.regex.Pattern
                .compile("(?i)CUH[- ]?\\d{4}[A-Z]?")
                .matcher(m);
        if (cuh.find()) return cuh.group().toUpperCase(Locale.US);
        String low = m.toLowerCase(Locale.US);
        if (low.contains("playstation") || low.equals("ps4")
                || low.startsWith("ps4 ") || low.contains("ps4 slim")
                || low.contains("ps4 pro")) {
            return m;
        }
        return "";
    }

    /** "13.520.001" -> "13.52" (tambem no relatorio). */
    private String prettyFirmware(String raw) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(\\d+)\\.(\\d{2})\\d*\\.").matcher(raw);
        return m.find() ? m.group(1) + "." + m.group(2) : raw;
    }

    private String formatUptime(long seconds) {
        long d = seconds / 86400;
        long h = (seconds % 86400) / 3600;
        long min = (seconds % 3600) / 60;
        if (d > 0) return getString(R.string.diag_uptime_dh, d, h);
        if (h > 0) return getString(R.string.diag_uptime_hm, h, min);
        return getString(R.string.diag_uptime_m, Math.max(1, min));
    }

    /** HD externo via FTP: presenca apenas, e so com conteudo
     *  real dentro do caminho. Ponto de montagem vazio responde
     *  LIST sem itens mesmo sem HD plugado, entao responder nao
     *  basta: exige pelo menos 1 entrada. Espaco livre/total
     *  NAO vem por FTP de forma confiavel: exige statvfs no
     *  payload (payload novo = consentimento novo), entao aqui
     *  nunca se inventa numero. Retorna "none" ou os caminhos
     *  com conteudo (caminhos so pro diagnostico/log). */
    private String probeUsbStorage(FtpClient ftp) {
        StringBuilder found = new StringBuilder();
        for (String path : new String[]{"/mnt/usb0", "/mnt/usb1",
                "/mnt/ext0"}) {
            try {
                java.util.List<FtpClient.Entry> entries =
                        ftp.listEntries(path);
                if (entries == null || entries.isEmpty()) continue;
                if (found.length() > 0) found.append(", ");
                found.append(path).append(" (")
                        .append(entries.size()).append(" itens)");
            } catch (Exception ignored) {
                // 550/sem acesso: nao detectado neste caminho.
            }
        }
        String result = found.length() == 0
                ? "none" : found.toString();
        // Log uma vez por mudanca de estado, sem spam a cada
        // refresh da tela Sistema.
        String state = result.equals("none") ? "none" : "connected";
        if (!state.equals(lastLoggedUsb)) {
            lastLoggedUsb = state;
            logAction("system", "HD externo USB via FTP: " + result
                    + " (espaco sem leitura)");
        }
        return result;
    }

    private void refreshSystemPage() {
        if (diagRows == null) return;
        final String ip = ip();
        final int countSnapshot = prefs.getInt("library_count", 0);
        if (ip.isEmpty()) {
            if (systemStatusView != null) {
                systemStatusView.setText(
                        getString(R.string.configure_ip_home_short));
            }
            updateDiagRows();
            return;
        }
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                StringBuilder sb = new StringBuilder();
                sb.append(getString(R.string.sys_ip, ip)).append("\n");
                long ftpMs = -1;
                String ftpErr = "";
                String banner = "";
                FtpClient ftp = new FtpClient(MainActivity.this, ip, 2121);
                String usb = "";
                try {
                    ftp.connect();
                    ftpMs = ftp.getConnectMs();
                    banner = ftp.getBanner().replace('\n', ' ').trim();
                    usb = probeUsbStorage(ftp);
                    sb.append(getString(R.string.sys_ftp_ok, ftpMs))
                            .append("\n");
                    sb.append(getString(R.string.sys_banner, banner))
                            .append("\n");
                } catch (Exception e) {
                    ftpErr = shortError(e);
                    sb.append(getString(R.string.sys_ftp_err, ftpErr))
                            .append("\n");
                } finally {
                    ftp.close();
                }
                String rpi = testRpi(ip);
                sb.append(getString(R.string.sys_rpi, rpi)).append("\n");
                sb.append(getString(R.string.sys_binloader)).append("\n");
                sb.append(getString(R.string.sys_games,
                        countSnapshot > 0 ? String.valueOf(countSnapshot)
                                : getString(R.string.sys_games_not_read)))
                        .append("\n");
                sb.append(payloadActive && payloadFreeBytes >= 0
                        ? getString(R.string.sys_disk_free,
                                gb(payloadFreeBytes))
                        : getString(R.string.sys_disk));
                final long fMs = ftpMs;
                final String fErr = ftpErr;
                final String fBanner = banner;
                final String fRpi = rpi;
                final String fUsb = usb;
                final String msg = sb.toString();
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        diagChecked = true;
                        diagFtpMs = fMs;
                        diagFtpError = fErr;
                        diagBanner = fBanner;
                        if (!fBanner.isEmpty()) {
                            henInfo = HenDetector.fromBanner(fBanner);
                            String savedHenVersion = prefs.getString(
                                    "hen_version", "");
                            henInfo.henVersion = savedHenVersion;
                            prefs.edit()
                                    .putString("hen_name", henInfo.name)
                                    .putString("hen_ftp_version",
                                            henInfo.ftpVersion)
                                    .putString("hen_banner",
                                            henInfo.banner)
                                    .apply();
                            refreshHenUi();
                        }
                        diagRpi = fRpi;
                        if (!fUsb.isEmpty()) diagUsb = fUsb;
                        prefs.edit().putString("system_snapshot",
                                msg).apply();
                        if (systemStatusView != null) {
                            systemStatusView.setText(msg);
                        }
                        updateDiagRows();
                    }
                });
            }
        });
    }

    private String testRpi(String ip) {
        // Forks novos do RPI escutam na 12801; o classico do
        // flatz, na 12800. Testa as duas e diz qual respondeu.
        String lastError = "";
        for (int port : RPI_PORTS) {
            long start = System.currentTimeMillis();
            Socket socket = new Socket();
            try {
                socket.connect(new InetSocketAddress(ip, port),
                        3000);
                socket.setSoTimeout(3000);
                OutputStream out = socket.getOutputStream();
                out.write(("GET / HTTP/1.0\r\nHost: " + ip
                        + "\r\n\r\n")
                        .getBytes(StandardCharsets.UTF_8));
                out.flush();
                byte[] buf = new byte[256];
                int n = socket.getInputStream().read(buf);
                long ms = System.currentTimeMillis() - start;
                if (n <= 0) {
                    return getString(R.string.rpi_open_no_http,
                            port, ms);
                }
                String first = new String(buf, 0, n,
                        StandardCharsets.UTF_8)
                        .split("\r?\n")[0].trim();
                return getString(R.string.rpi_connected, port,
                        ms, first);
            } catch (ConnectException e) {
                // Porta fechada: tenta a proxima.
            } catch (Exception e) {
                lastError = shortError(e);
            } finally {
                try { socket.close(); } catch (Exception ignored) {}
            }
        }
        if (!lastError.isEmpty()) return "\u25cf " + lastError;
        return getString(R.string.rpi_closed);
    }

    // ------------------------------------------------------------ Arquivos

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        try {
            handleActivityResult(requestCode, resultCode, data);
        } catch (Throwable e) {
            // Seletor de arquivos nunca derruba o app (issue #1:
            // crash ao selecionar .pkg sem erro registrado).
            String msg = e instanceof Exception
                    ? shortError((Exception) e)
                    : e.getClass().getSimpleName();
            ErrorLog.record(this, "picker", msg);
            logAction("picker", "falha ao abrir arquivo: " + msg);
            toast(getString(R.string.pick_file_failed, msg));
        }
    }

    private void handleActivityResult(int requestCode,
            int resultCode, Intent data) {
        if (resultCode != RESULT_OK || data == null) {
            return;
        }
        if (requestCode == REQ_PICK_PKG) {
            if (data.getData() != null) {
                // Permissao persistente quando o provedor oferece:
                // transferencia longa nao perde o acesso ao
                // arquivo se o sistema reciclar o processo.
                try {
                    getContentResolver()
                            .takePersistableUriPermission(
                                    data.getData(),
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {}
                String[] info = fileInfo(data.getData());
                uploadPkg(data.getData(), info[0],
                        parseLong(info[1]));
            }
            return;
        }
        if (data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_PICK_BIN) {
            String[] info = fileInfo(uri);
            confirmAndSendPayload(uri, info[0], parseLong(info[1]));
        } else if (requestCode == REQ_PICK_FILE) {
            String[] info = fileInfo(uri);
            uploadToCurrentFolder(uri, info[0], parseLong(info[1]));
        } else if (requestCode == REQ_PICK_PHOTO) {
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                Bitmap bmp = BitmapFactory.decodeStream(in);
                if (in != null) in.close();
                if (bmp != null) {
                    boolean saved = saveLocalBitmap(
                            "profile_photo.png", bmp);
                    if (!saved) {
                        toast(getString(R.string.photo_read_failed));
                        return;
                    }
                    prefs.edit().putBoolean("manual_photo", true).apply();
                    refreshProfileHeader();
                    toast(getString(R.string.photo_saved));
                } else {
                    toast(getString(R.string.photo_read_failed));
                }
            } catch (Exception e) {
                toast(getString(R.string.photo_error, e.getMessage()));
            }
        }
    }

    private String[] fileInfo(Uri uri) {
        String name = getString(R.string.file_fallback);
        long size = -1;
        Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri,
                    new String[]{OpenableColumns.DISPLAY_NAME,
                            OpenableColumns.SIZE}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    name = cursor.getString(nameIdx);
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx);
                }
            }
        } catch (Throwable ignored) {
            // Provedor morto/sem permissao: nome generico e
            // tamanho desconhecido; quem abre o stream trata.
        } finally {
            try { if (cursor != null) cursor.close(); }
            catch (Exception ignored) {}
        }
        if (name == null || name.trim().isEmpty()) {
            name = getString(R.string.file_fallback);
        }
        // Nome seguro para STOR/HTTP: sem separador de caminho
        // nem controle (nome estranho quebrava o comando FTP).
        name = name.replaceAll("[\\/\\r\\n\\t]", "_").trim();
        if (name.isEmpty()) name = getString(R.string.file_fallback);
        return new String[]{name, String.valueOf(size)};
    }

    private long parseLong(String s) {
        try { return Long.parseLong(s); } catch (Exception e) { return -1; }
    }

    private Bitmap loadLocalBitmap(String relativePath) {
        try {
            File f = new File(getFilesDir(), relativePath);
            if (!f.exists()) return null;
            return BitmapFactory.decodeFile(f.getAbsolutePath());
        } catch (Exception e) {
            return null;
        }
    }

    private boolean saveLocalBitmap(String relativePath, Bitmap bmp) {
        try {
            File f = new File(getFilesDir(), relativePath);
            File parent = f.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            FileOutputStream out = new FileOutputStream(f);
            boolean ok = bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            return ok && f.length() > 0;
        } catch (Exception ignored) {
            return false;
        }
    }

    private byte[] readAll(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        in.close();
        return out.toByteArray();
    }

    // -------------------------------------------------------------- Utilidades

    private String friendlyError(Exception e, String hint) {
        if (e instanceof SocketTimeoutException) {
            return getString(R.string.err_timeout, hint);
        }
        if (e instanceof ConnectException) {
            return getString(R.string.err_refused, hint);
        }
        if (e instanceof UnknownHostException) {
            return getString(R.string.err_unknown_host);
        }
        String msg = e.getMessage();
        return (msg != null && !msg.isEmpty() ? msg : e.getClass().getSimpleName())
                + " " + hint;
    }

    private String shortError(Exception e) {
        if (e instanceof SocketTimeoutException) return getString(R.string.err_short_timeout);
        if (e instanceof ConnectException) return getString(R.string.err_short_refused);
        if (e instanceof UnknownHostException) return getString(R.string.err_short_unknown);
        String msg = e.getMessage();
        return msg != null && !msg.isEmpty() ? msg : e.getClass().getSimpleName();
    }

    /** Espaço em disco legível: GB com 1 casa (não MB cru). */
    private String gb(long bytes) {
        if (bytes < 0) return "—";
        if (bytes < 1024L * 1024 * 1024) return mb(bytes);
        return String.format(java.util.Locale.US, "%.1f GB",
                bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private String mb(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        return String.format(java.util.Locale.US, "%.1f MB",
                bytes / (1024.0 * 1024.0));
    }

    private String join(List<String> items, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(sep);
            sb.append(items.get(i));
        }
        return sb.toString();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        payloadHandler.removeCallbacks(payloadPollRunnable);
        // Sessão persistida em SessionTracker: fechar/morrer o
        // processo não zera o "jogando há". Se o jogo continuar
        // aberto, retoma; se fechar, a próxima sonda encerra na
        // última observação.
        executor.shutdownNow();
    }

    // ------------------------------------------------- Arquivos (FTP)

    private String fmPath = "/";
    private final List<FtpClient.Entry> fmEntries = new ArrayList<>();
    private int fmSort = 0; // 0 nome, 1 tamanho, 2 data
    private LinearLayout fmListContainer;
    private TextView fmPathView;
    private TextView fmStatusView;
    private EditText fmSearchField;
    private Button fmSortBtn;

    private boolean isCriticalPath(String path) {
        String p = path.toLowerCase(Locale.US);
        return p.equals("/") || p.startsWith("/system")
                || p.startsWith("/system_data") || p.startsWith("/mnt")
                || p.startsWith("/dev") || p.startsWith("/proc");
    }

    private boolean isBlockedDelete(String path) {
        String p = path.toLowerCase(Locale.US);
        return p.equals("/") || p.equals("/system")
                || p.equals("/system_data") || p.equals("/user")
                || p.equals("/data") || p.equals("/mnt")
                || p.equals("/user/home") || p.equals("/user/app");
    }

    private String joinPath(String dir, String name) {
        return dir.endsWith("/") ? dir + name : dir + "/" + name;
    }

    private String parentPath(String path) {
        if (path == null || path.equals("/")) return "/";
        int idx = path.lastIndexOf('/');
        return idx <= 0 ? "/" : path.substring(0, idx);
    }

    private void showFileManager() {
        if (ip().isEmpty()) {
            toast(getString(R.string.configure_ip_home));
            return;
        }
        LinearLayout box = column();
        box.addView(text(getString(R.string.files_hint), 12, MUTED, false));
        fmPathView = text(fmPath, 15, ACCENT, true);
        fmPathView.setPadding(0, dp(10), 0, 0);
        fmPathView.setSingleLine(true);
        fmPathView.setEllipsize(TextUtils.TruncateAt.START);
        box.addView(fmPathView);

        fmSearchField = inputField(getString(R.string.files_search),
                InputType.TYPE_CLASS_TEXT);
        fmSearchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a,
                                                    int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a,
                                                int b, int c) {
                renderFileList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        box.addView(fmSearchField);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        Button upBtn = ghostButton(getString(R.string.files_up));
        upBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                fmPath = parentPath(fmPath);
                loadFileList();
            }
        });
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half.topMargin = dp(12);
        half.rightMargin = dp(6);
        row1.addView(upBtn, half);
        fmSortBtn = ghostButton(getString(R.string.files_sort_name));
        fmSortBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                fmSort = (fmSort + 1) % 3;
                fmSortBtn.setText(getString(fmSort == 0
                        ? R.string.files_sort_name
                        : fmSort == 1 ? R.string.files_sort_size
                        : R.string.files_sort_date));
                renderFileList();
            }
        });
        LinearLayout.LayoutParams half2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half2.topMargin = dp(12);
        half2.leftMargin = dp(6);
        row1.addView(fmSortBtn, half2);
        box.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        Button newFolderBtn = ghostButton(getString(R.string.files_new_folder));
        newFolderBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { promptNewFolder(); }
        });
        LinearLayout.LayoutParams half3 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half3.topMargin = dp(12);
        half3.rightMargin = dp(6);
        row2.addView(newFolderBtn, half3);
        Button uploadBtn = ghostButton(getString(R.string.files_upload));
        uploadBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.setType("*/*");
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                startActivityForResult(intent, REQ_PICK_FILE);
            }
        });
        LinearLayout.LayoutParams half4 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        half4.topMargin = dp(12);
        half4.leftMargin = dp(6);
        row2.addView(uploadBtn, half4);
        box.addView(row2);

        fmStatusView = text("", 12, MUTED, false);
        fmStatusView.setPadding(0, dp(10), 0, 0);
        box.addView(fmStatusView);

        fmListContainer = column();
        box.addView(fmListContainer);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.addView(box);
        themedDialog(getString(R.string.files_title), scroll,
                new String[]{getString(R.string.close)},
                new Runnable[]{null});
        loadFileList();
    }

    private void loadFileList() {
        final String path = fmPath;
        if (fmPathView != null) fmPathView.setText(path);
        if (fmStatusView != null) {
            fmStatusView.setTextColor(MUTED);
            fmStatusView.setText(getString(R.string.files_loading, path));
        }
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                List<FtpClient.Entry> entries = null;
                String error = null;
                FtpClient ftp = new FtpClient(MainActivity.this, ip(), 2121);
                try {
                    ftp.connect();
                    entries = ftp.listEntries(path);
                } catch (Exception e) {
                    error = shortError(e);
                } finally {
                    ftp.close();
                }
                final List<FtpClient.Entry> result = entries;
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (result != null) {
                            fmEntries.clear();
                            fmEntries.addAll(result);
                            if (fmStatusView != null) {
                                fmStatusView.setTextColor(MUTED);
                                fmStatusView.setText(getString(
                                        R.string.files_count,
                                        result.size(), path));
                            }
                        } else if (fmStatusView != null) {
                            fmStatusView.setTextColor(RED);
                            fmStatusView.setText(getString(
                                    R.string.files_error, err));
                        }
                        renderFileList();
                    }
                });
            }
        });
    }

    private void renderFileList() {
        if (fmListContainer == null) return;
        fmListContainer.removeAllViews();
        String q = fmSearchField == null ? ""
                : fmSearchField.getText().toString().trim()
                        .toLowerCase(Locale.US);
        List<FtpClient.Entry> visible = new ArrayList<>();
        for (FtpClient.Entry e : fmEntries) {
            if (q.isEmpty()
                    || e.name.toLowerCase(Locale.US).contains(q)) {
                visible.add(e);
            }
        }
        Collections.sort(visible, new Comparator<FtpClient.Entry>() {
            @Override public int compare(FtpClient.Entry a,
                                         FtpClient.Entry b) {
                if (a.directory != b.directory) {
                    return a.directory ? -1 : 1;
                }
                if (fmSort == 1) {
                    return Long.compare(b.size, a.size);
                }
                if (fmSort == 2) {
                    return b.dateLabel.compareTo(a.dateLabel);
                }
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        if (visible.isEmpty()) {
            LinearLayout card = glassCard();
            card.addView(text(getString(R.string.files_empty),
                    13, MUTED, false));
            fmListContainer.addView(card);
            return;
        }
        for (final FtpClient.Entry entry : visible) {
            LinearLayout card = glassCard();
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            boolean sensitive = isCriticalPath(
                    joinPath(fmPath, entry.name));
            TextView icon = text(sensitive ? "⚠️"
                    : entry.directory ? "📁" : "📄", 20,
                    TEXT, false);
            row.addView(icon);
            LinearLayout col = column();
            col.setPadding(dp(12), 0, 0, 0);
            TextView name = text(entry.name, 15, TEXT, true);
            name.setMaxLines(2);
            col.addView(name);
            String meta = entry.directory
                    ? getString(R.string.files_folder_meta)
                    : (entry.size >= 0 ? mb(entry.size) : "");
            if (!entry.dateLabel.isEmpty()) {
                meta = meta.isEmpty() ? entry.dateLabel
                        : meta + " · " + entry.dateLabel;
            }
            if (!meta.isEmpty()) {
                TextView metaView = text(meta, 12, MUTED, false);
                metaView.setPadding(0, dp(3), 0, 0);
                col.addView(metaView);
            }
            row.addView(col, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(row);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (entry.directory) {
                        final String target =
                                joinPath(fmPath, entry.name);
                        if (isCriticalPath(target)
                                && !isCriticalPath(fmPath)) {
                            themedDialog("⚠️ " + entry.name,
                                    text(getString(
                                            R.string.files_sensitive_msg,
                                            target), 14, RED, true),
                                    new String[]{getString(
                                            R.string.files_cancel),
                                            getString(R.string.files_enter)},
                                    new Runnable[]{null, new Runnable() {
                                        @Override public void run() {
                                            fmPath = target;
                                            loadFileList();
                                        }
                                    }});
                            return;
                        }
                        fmPath = target;
                        loadFileList();
                    } else {
                        showFileActions(entry);
                    }
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    showFileActions(entry);
                    return true;
                }
            });
            fmListContainer.addView(card);
        }
    }

    private void showFileActions(final FtpClient.Entry entry) {
        final String path = joinPath(fmPath, entry.name);
        LinearLayout box = column();
        box.addView(text(path, 12, MUTED, false));
        final Dialog[] holder = new Dialog[1];
        if (!entry.directory) {
            Button download = ghostButton(getString(R.string.files_download));
            download.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (holder[0] != null) holder[0].dismiss();
                    downloadRemoteFile(entry);
                }
            });
            box.addView(download);
        }
        Button rename = ghostButton(getString(R.string.files_rename));
        rename.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                promptRename(entry);
            }
        });
        box.addView(rename);
        Button delete = ghostButton(getString(R.string.files_delete));
        delete.setTextColor(RED);
        delete.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (holder[0] != null) holder[0].dismiss();
                confirmDelete(entry);
            }
        });
        box.addView(delete);
        holder[0] = themedDialog(entry.name, box,
                new String[]{getString(R.string.files_cancel)},
                new Runnable[]{null});
    }

    private void downloadRemoteFile(final FtpClient.Entry entry) {
        final String path = joinPath(fmPath, entry.name);
        File dir = getExternalFilesDir("downloads");
        if (dir == null) dir = new File(getFilesDir(), "downloads");
        final File dest = new File(dir, new File(entry.name).getName());
        if (fmStatusView != null) {
            fmStatusView.setTextColor(MUTED);
            fmStatusView.setText(getString(R.string.files_downloading,
                    entry.name, ""));
        }
        final TransferNotifier transfer = new TransferNotifier(
                this, "notify_install", "ftp", entry.name);
        transfer.start(getString(
                R.string.transfer_downloading, entry.name));
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String error = null;
                FtpClient ftp = new FtpClient(MainActivity.this, ip(), 2121);
                try {
                    ftp.connect();
                    ftp.downloadToFile(path, dest,
                            new FtpClient.ProgressListener() {
                                @Override public void onProgress(
                                        final long sent, final long total) {
                                    transfer.progress(sent, total);
                                    runOnUiThread(new Runnable() {
                                        @Override public void run() {
                                            if (fmStatusView != null) {
                                                fmStatusView.setText(getString(
                                                        R.string.files_downloading,
                                                        entry.name,
                                                        mb(sent) + (total > 0
                                                                ? " / " + mb(total)
                                                                : "")));
                                            }
                                        }
                                    });
                                }
                            });
                } catch (Exception e) {
                    error = shortError(e);
                } finally {
                    ftp.close();
                }
                final String err = error;
                if (err != null) {
                    transfer.fail(getString(
                            R.string.transfer_download_failed,
                            entry.name, err));
                } else {
                    transfer.finish(getString(
                            R.string.transfer_download_done,
                            entry.name));
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (fmStatusView != null) {
                            fmStatusView.setTextColor(err == null ? GREEN : RED);
                            fmStatusView.setText(err == null
                                    ? getString(R.string.files_downloaded,
                                            dest.getAbsolutePath())
                                    : getString(R.string.files_error, err));
                        }
                    }
                });
            }
        });
    }

    private void promptNewFolder() {
        final EditText input = inputField(
                getString(R.string.files_new_folder_name),
                InputType.TYPE_CLASS_TEXT);
        themedDialog(getString(R.string.files_new_folder), input,
                new String[]{getString(R.string.files_cancel),
                        getString(R.string.files_create)},
                new Runnable[]{null, new Runnable() {
                    @Override public void run() {
                        String name = input.getText().toString().trim();
                        if (name.isEmpty() || name.contains("/")) return;
                        final String path = joinPath(fmPath, name);
                        ftpAction(new FtpAction() {
                            @Override public int run(FtpClient ftp)
                                    throws Exception {
                                return ftp.mkdir(path);
                            }
                        }, path);
                    }
                }});
    }

    private void promptRename(final FtpClient.Entry entry) {
        final EditText input = inputField(getString(R.string.files_rename_to),
                InputType.TYPE_CLASS_TEXT);
        input.setText(entry.name);
        themedDialog(getString(R.string.files_rename), input,
                new String[]{getString(R.string.files_cancel),
                        getString(R.string.files_save_name)},
                new Runnable[]{null, new Runnable() {
                    @Override public void run() {
                        String name = input.getText().toString().trim();
                        if (name.isEmpty() || name.contains("/")
                                || name.equals(entry.name)) return;
                        final String from = joinPath(fmPath, entry.name);
                        final String to = joinPath(fmPath, name);
                        ftpAction(new FtpAction() {
                            @Override public int run(FtpClient ftp)
                                    throws Exception {
                                return ftp.rename(from, to);
                            }
                        }, to);
                    }
                }});
    }

    private void confirmDelete(final FtpClient.Entry entry) {
        final String path = joinPath(fmPath, entry.name);
        if (isBlockedDelete(path)) {
            toast(getString(R.string.files_delete_blocked, path));
            return;
        }
        boolean critical = isCriticalPath(path);
        TextView msg = text(getString(critical
                ? R.string.files_delete_critical_msg
                : R.string.files_delete_msg, path),
                14, critical ? RED : TEXT, critical);
        final Runnable doDelete = new Runnable() {
            @Override public void run() {
                logAction("ftp", "excluir confirmado: " + path);
                ftpAction(new FtpAction() {
                    @Override public int run(FtpClient ftp) throws Exception {
                        return entry.directory
                                ? ftp.removeDir(path)
                                : ftp.deleteFile(path);
                    }
                }, path);
            }
        };
        themedDialog(getString(R.string.files_delete_title), msg,
                new String[]{getString(R.string.files_cancel),
                        getString(R.string.files_delete)},
                new Runnable[]{null, new Runnable() {
                    @Override public void run() {
                        if (!critical) {
                            doDelete.run();
                            return;
                        }
                        // Área de sistema: segunda confirmação explícita.
                        themedDialog(getString(R.string.files_delete_title),
                                text(getString(
                                        R.string.files_delete_critical_msg,
                                        path), 14, RED, true),
                                new String[]{
                                        getString(R.string.files_cancel),
                                        getString(R.string.files_delete_confirm2)},
                                new Runnable[]{null, doDelete});
                    }
                }});
    }

    private interface FtpAction {
        int run(FtpClient ftp) throws Exception;
    }

    /** Ação FTP curta (criar/renomear/excluir) com recarregar a lista. */
    private void ftpAction(final FtpAction action, final String label) {
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                String error = null;
                FtpClient ftp = new FtpClient(MainActivity.this, ip(), 2121);
                try {
                    ftp.connect();
                    int code = action.run(ftp);
                    if (code >= 400) error = "FTP " + code;
                } catch (Exception e) {
                    error = shortError(e);
                } finally {
                    ftp.close();
                }
                final String err = error;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        toast(err == null
                                ? getString(R.string.files_done, label)
                                : getString(R.string.files_error, err));
                        loadFileList();
                    }
                });
            }
        });
    }

    private void uploadToCurrentFolder(final Uri uri, final String name,
                                       final long size) {
        boolean exists = false;
        for (FtpClient.Entry e : fmEntries) {
            if (e.name.equals(name)) exists = true;
        }
        final Runnable doUpload = new Runnable() {
            @Override public void run() {
                final String path = joinPath(fmPath, name);
                safeExecute(executor, new Runnable() {
                    @Override public void run() {
                        String error = null;
                        TransferNotifier transfer =
                                new TransferNotifier(
                                        MainActivity.this,
                                        "notify_install", "ftp", name);
                        transfer.start(getString(
                                R.string.transfer_sending_pkg, name));
                        FtpClient ftp = new FtpClient(
                                MainActivity.this, ip(), 2121);
                        try {
                            ftp.connect();
                            InputStream in = getContentResolver()
                                    .openInputStream(uri);
                            if (in == null) throw new Exception("uri");
                            ftp.upload(path, in, size,
                                    new FtpClient.ProgressListener() {
                                        @Override public void onProgress(
                                                final long sent,
                                                final long total) {
                                            transfer.progress(sent, total);
                                            runOnUiThread(new Runnable() {
                                                @Override public void run() {
                                                    if (fmStatusView != null) {
                                                        fmStatusView.setText(
                                                                getString(
                                                                R.string.files_uploading,
                                                                name, fmPath,
                                                                mb(sent)));
                                                    }
                                                }
                                            });
                                        }
                                    });
                            in.close();
                        } catch (Exception e) {
                            error = shortError(e);
                        } finally {
                            ftp.close();
                        }
                        final String err = error;
                        if (err != null) {
                            transfer.fail(getString(
                                    R.string.transfer_pkg_failed,
                                    name, err));
                        } else {
                            transfer.finish(getString(
                                    R.string.transfer_pkg_sent, name));
                        }
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                toast(err == null
                                        ? getString(R.string.files_uploaded,
                                                path)
                                        : getString(R.string.files_error,
                                                err));
                                loadFileList();
                            }
                        });
                    }
                });
            }
        };
        if (exists) {
            themedDialog(getString(R.string.files_overwrite_title),
                    text(getString(R.string.files_overwrite_msg, name),
                            14, TEXT, false),
                    new String[]{getString(R.string.files_cancel),
                            getString(R.string.files_overwrite_confirm)},
                    new Runnable[]{null, doUpload});
        } else {
            doUpload.run();
        }
    }

    // ------------------------------------------- Mods, plugins e cheats

    static class ModItem {
        String kind; // plugins, cheats, patches
        String name;
        String path;
        String root;
        String titleId = "";
        long size = -1;
        boolean enabled = true;
    }

    /** Um plugin/mod pode ser dezenas de arquivos (ex.: Velora):
     *  a tela mostra um card por grupo, não um por arquivo. */
    static class ModGroup {
        String kind;
        String key;
        String name;
        String subtitle = "";
        final List<ModItem> items = new ArrayList<>();

        long totalSize() {
            long total = 0;
            for (ModItem item : items) {
                if (item.size > 0) total += item.size;
            }
            return total;
        }

        int enabledCount() {
            int count = 0;
            for (ModItem item : items) if (item.enabled) count++;
            return count;
        }
    }

    private final List<ModItem> modsItems = new ArrayList<>();
    private final Set<String> expandedModGroups = new HashSet<>();
    private LinearLayout modsListContainer;
    private TextView modsStatusView;
    private TextView modsDiagView;
    private LinearLayout modsErrorBox;
    private TextView modsErrorView;
    private EditText modsSearchField;
    private boolean modsLoaded = false;

    private void showMods() {
        if (ip().isEmpty()) {
            toast(getString(R.string.configure_ip_home));
            return;
        }
        LinearLayout box = column();
        box.addView(text(getString(R.string.mods_hint), 12, MUTED, false));
        modsSearchField = inputField(getString(R.string.mods_search),
                InputType.TYPE_CLASS_TEXT);
        modsSearchField.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a,
                                                    int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a,
                                                int b, int c) {
                renderMods();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        box.addView(modsSearchField);
        modsStatusView = text(getString(R.string.mods_loading),
                13, MUTED, false);
        modsStatusView.setPadding(0, dp(12), 0, 0);
        box.addView(modsStatusView);
        // Erro de mods NUNCA e flash sem fundo: faixa legivel
        // e persistente (sobrevive a fechar/abrir a tela, vem
        // do prefs), com tentar de novo e dispensar.
        modsErrorBox = column();
        GradientDrawable errBg = new GradientDrawable();
        errBg.setColor(Color.argb(40, 239, 68, 68));
        errBg.setCornerRadius(dp(12));
        errBg.setStroke(dp(1), RED);
        modsErrorBox.setBackground(errBg);
        modsErrorBox.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams errLp =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
        errLp.topMargin = dp(10);
        modsErrorBox.setLayoutParams(errLp);
        modsErrorView = text("", 13, TEXT, false);
        modsErrorBox.addView(modsErrorView);
        Button modsRetry = ghostButton(
                getString(R.string.mods_retry));
        modsRetry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadMods(); }
        });
        modsErrorBox.addView(modsRetry);
        Button modsDismiss = ghostButton(
                getString(R.string.mods_dismiss_error));
        modsDismiss.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().remove("mods_last_error")
                        .remove("mods_last_error_at_ms").apply();
                refreshModsErrorUi();
            }
        });
        modsErrorBox.addView(modsDismiss);
        modsErrorBox.setVisibility(View.GONE);
        box.addView(modsErrorBox);
        modsFilterBtn = ghostButton(getString(modsShowAll
                ? R.string.mods_show_mine
                : R.string.mods_show_all));
        modsFilterBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                modsShowAll = !modsShowAll;
                modsFilterBtn.setText(getString(modsShowAll
                        ? R.string.mods_show_mine
                        : R.string.mods_show_all));
                renderMods();
            }
        });
        box.addView(modsFilterBtn);
        Button modsRefresh = primaryButton(
                getString(R.string.mods_refresh));
        modsRefresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadMods(); }
        });
        box.addView(modsRefresh);
        modsListContainer = column();
        box.addView(modsListContainer);
        modsDiagView = text("", 11, MUTED, false);
        modsDiagView.setTextIsSelectable(true);
        modsDiagView.setPadding(0, dp(10), 0, 0);
        modsDiagView.setVisibility(View.GONE);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.addView(box);
        themedDialog(getString(R.string.mods_title), scroll,
                new String[]{getString(R.string.close)},
                new Runnable[]{null});
        refreshModsErrorUi();
        // Regra de cache do Pedro: atualizou em segundo plano,
        // nao atualiza de novo ao reabrir/voltar. So manual
        // (botao acima) ou cache velho/vazio.
        if (!modsLoaded && modsItems.isEmpty()) {
            loadMods();
        } else if (!cacheFresh("mods_reading_at_ms")
                && modsItems.isEmpty()) {
            loadMods();
        } else {
            if (modsStatusView != null) {
                modsStatusView.setText(getString(
                        R.string.mods_count_groups,
                        groupMods(modsItems).size(),
                        modsItems.size()));
            }
            renderMods();
        }
    }

    private void refreshModsErrorUi() {
        if (modsErrorBox == null || modsErrorView == null) return;
        String err = prefs.getString("mods_last_error", "");
        if (err.isEmpty()) {
            modsErrorBox.setVisibility(View.GONE);
            return;
        }
        long at = prefs.getLong("mods_last_error_at_ms", 0);
        String when = at > 0
                ? new java.text.SimpleDateFormat("dd/MM HH:mm",
                        java.util.Locale.getDefault())
                        .format(new java.util.Date(at))
                : "";
        modsErrorView.setText(getString(R.string.mods_error_banner,
                when, err));
        modsErrorBox.setVisibility(View.VISIBLE);
    }

    private void loadMods() {
        if (modsStatusView != null && !modsLoaded) {
            modsStatusView.setText(getString(R.string.mods_loading));
        }
        safeExecute(executor, new Runnable() {
            @Override public void run() { loadModsInternal(false); }
        });
    }

    /** background=true roda na thread da fila de baixa
     *  prioridade (chamado direto por ela), pausando entre
     *  raizes se o usuario ocupar o FTP. Contagens reais
     *  ficam salvas para o relatorio sem abrir a secao. */
    private void loadModsInternal(final boolean background) {
        if (background) {
            if (modsBackground) return;
            modsBackground = true;
            waitForegroundIdle();
        }
        {
            Runnable task = new Runnable() {
            @Override public void run() {
                final List<ModItem> items = new ArrayList<>();
                final StringBuilder diagText = new StringBuilder();
                String[][] roots = {
                        {"plugins", "/data/GoldHEN/plugins"},
                        {"plugins", "/data/GoldHEN/plugin"},
                        {"cheats", "/data/GoldHEN/cheats"},
                        {"cheats", "/data/GoldHEN/cheat"},
                        {"patches", "/data/GoldHEN/patches"},
                        {"patches", "/data/GoldHEN/patch"},
                        {"patches", "/data/GoldHEN/mods"},
                        {"plugins", "/user/data/GoldHEN/plugins"},
                        {"cheats", "/user/data/GoldHEN/cheats"},
                };
                FtpClient ftp = new FtpClient(MainActivity.this, ip(), 2121);
                final StringBuilder modErrors = new StringBuilder();
                final int[] rootErrors = {0};
                try {
                    ftp.connect();
                    for (String[] root : roots) {
                        if (background) waitForegroundIdle();
                        int before = items.size();
                        int errBefore = rootErrors[0];
                        scanModDir(ftp, root[0], root[1], root[1], 0,
                                items, rootErrors);
                        if (rootErrors[0] > errBefore
                                && modErrors.length() == 0) {
                            modErrors.append(root[1]);
                        }
                        diagText.append(root[1]).append(" -> ")
                                .append(items.size() - before)
                                .append(" item(ns)\n");
                    }
                } catch (Exception e) {
                    diagText.append(shortError(e)).append('\n');
                    if (modErrors.length() == 0) {
                        modErrors.append(shortError(e));
                    }
                    rootErrors[0]++;
                } finally {
                    ftp.close();
                }
                // Todo erro de mods/plugins entra no log de
                // acoes e no relatorio com data e motivo, e
                // fica persistente na tela ate dispensar ou
                // uma leitura limpa acontecer.
                final boolean hadError = rootErrors[0] > 0;
                if (hadError) {
                    String reason = modErrors.length() > 0
                            ? modErrors.toString()
                            : "FTP";
                    String msg = getString(
                            R.string.mods_error_reason,
                            rootErrors[0], reason);
                    prefs.edit().putString("mods_last_error", msg)
                            .putLong("mods_last_error_at_ms",
                                    System.currentTimeMillis())
                            .apply();
                    logAction("mods", "erro ao atualizar"
                            + " mods/plugins/cheats: " + msg);
                    ErrorLog.record(MainActivity.this, "mods", msg);
                } else {
                    prefs.edit().remove("mods_last_error")
                            .remove("mods_last_error_at_ms")
                            .apply();
                    logAction("mods", "mods/plugins/cheats"
                            + " atualizados: " + items.size()
                            + " item(ns)");
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        // Leitura parcial nao sobrescreve total
                        // bom: mescla por caminho o que faltou
                        // (ex.: cheats 1882 -> 0 numa leitura
                        // saturada) e rotula no diagnostico.
                        boolean partial = false;
                        if (!modsItems.isEmpty()
                                && items.size() < modsItems.size()) {
                            Set<String> have = new HashSet<>();
                            for (ModItem it : items) {
                                have.add(it.path.toLowerCase(
                                        Locale.US));
                            }
                            int merged = 0;
                            for (ModItem old : modsItems) {
                                if (!have.contains(old.path
                                        .toLowerCase(Locale.US))) {
                                    items.add(old);
                                    merged++;
                                }
                            }
                            if (merged > 0) {
                                partial = true;
                                diagText.append(
                                        "leitura parcial: ")
                                        .append(merged)
                                        .append(" item(ns) da leitura anterior mantidos\n");
                            }
                        }
                        modsItems.clear();
                        modsItems.addAll(items);
                        modsLoaded = true;
                        int plugins = 0, cheats = 0, patches = 0;
                        int enabled = 0;
                        for (ModItem it : items) {
                            if ("plugins".equals(it.kind)) plugins++;
                            else if ("cheats".equals(it.kind)) cheats++;
                            else patches++;
                            if (it.enabled) enabled++;
                        }
                        prefs.edit().putLong("mods_reading_at_ms",
                                        System.currentTimeMillis())
                                .putString("mods_diag",
                                diagText.toString().trim())
                                .putString("mods_summary",
                                        "total: " + items.size()
                                        + " item(ns) em "
                                        + groupMods(items).size()
                                        + " grupo(s) · plugins "
                                        + plugins + " · cheats "
                                        + cheats + " · patches/mods "
                                        + patches + " · ativos "
                                        + enabled)
                                .apply();
                        if (modsDiagView != null) {
                            modsDiagView.setText(diagText.toString());
                        }
                        if (modsStatusView != null) {
                            modsStatusView.setText(items.isEmpty()
                                    ? getString(R.string.mods_empty)
                                    : getString(R.string.mods_count_groups,
                                            groupMods(items).size(),
                                            items.size()));
                        }
                        refreshModsErrorUi();
                        renderMods();
                    }
                });
            }
            };
            try {
                task.run();
            } finally {
                if (background) modsBackground = false;
            }
        }
    }

    private void scanModDir(FtpClient ftp, String kind, String root,
                            String dir, int depth, List<ModItem> out,
                            int[] rootErrors) {
        if (depth > 4 || out.size() > 2000) return;
        List<FtpClient.Entry> entries;
        try {
            entries = ftp.listEntries(dir);
        } catch (Exception e) {
            // Pasta inexistente (550) e esperada nas variantes;
            // erro de verdade (timeout/recusada) conta e vai
            // para o log/relatorio, nunca some em silencio.
            String m = shortError(e);
            if (!m.contains("550")) rootErrors[0]++;
            return;
        }
        for (FtpClient.Entry e : entries) {
            String path = dir + "/" + e.name;
            if (e.directory) {
                scanModDir(ftp, kind, root, path, depth + 1, out,
                                rootErrors);
                continue;
            }
            String lower = e.name.toLowerCase(Locale.US);
            boolean known = lower.endsWith(".prx")
                    || lower.endsWith(".json") || lower.endsWith(".shn")
                    || lower.endsWith(".xml") || lower.endsWith(".txt")
                    || lower.endsWith(".ini") || lower.endsWith(".cfg")
                    || lower.endsWith(".disabled") || lower.endsWith(".off")
                    || lower.endsWith(".elf") || lower.endsWith(".bin");
            if (!known) continue;
            ModItem item = new ModItem();
            item.kind = kind;
            item.name = e.name;
            item.path = path;
            item.root = root;
            item.size = e.size;
            item.enabled = !lower.endsWith(".disabled")
                    && !lower.endsWith(".off");
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("[A-Z]{4}[0-9]{5}").matcher(path);
            if (m.find()) item.titleId = m.group();
            out.add(item);
        }
    }

    private String gameNameForTitle(String titleId) {
        for (GameTitle g : allGames) {
            if (g.id.equalsIgnoreCase(titleId)) return g.name;
        }
        return "";
    }

    /**
     * Agrupa: plugin/mod pela pasta de primeiro nível (Velora e seus
     * XMLs viram um card só); cheat/patch pelo jogo (title ID);
     * arquivo solto na raiz do GoldHEN continua card próprio.
     */
    private List<ModGroup> groupMods(List<ModItem> items) {
        Map<String, ModGroup> byKey = new LinkedHashMap<>();
        for (ModItem item : items) {
            String relative = item.path.startsWith(item.root + "/")
                    ? item.path.substring(item.root.length() + 1)
                    : item.name;
            int slash = relative.indexOf('/');
            String key;
            String name;
            String subtitle;
            if (!"plugins".equals(item.kind) && !item.titleId.isEmpty()) {
                key = item.kind + ":title:" + item.titleId;
                String game = gameNameForTitle(item.titleId);
                name = game.isEmpty() ? item.titleId : game;
                subtitle = item.titleId;
            } else if (slash > 0) {
                String first = relative.substring(0, slash);
                key = item.kind + ":dir:" + item.root + "/" + first;
                name = first;
                subtitle = item.root + "/" + first;
            } else {
                key = item.kind + ":file:" + item.path;
                name = item.name;
                subtitle = item.path;
            }
            ModGroup group = byKey.get(key);
            if (group == null) {
                group = new ModGroup();
                group.kind = item.kind;
                group.key = key;
                group.name = name;
                group.subtitle = subtitle;
                byKey.put(key, group);
            }
            group.items.add(item);
        }
        List<ModGroup> groups = new ArrayList<>(byKey.values());
        for (ModGroup group : groups) {
            Collections.sort(group.items, new Comparator<ModItem>() {
                @Override public int compare(ModItem a, ModItem b) {
                    int byName = a.name.compareToIgnoreCase(b.name);
                    return byName != 0 ? byName
                            : a.path.compareToIgnoreCase(b.path);
                }
            });
        }
        Collections.sort(groups, new Comparator<ModGroup>() {
            @Override public int compare(ModGroup a, ModGroup b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        return groups;
    }

    private boolean modItemMatches(ModItem item, String q) {
        return item.name.toLowerCase(Locale.US).contains(q)
                || item.path.toLowerCase(Locale.US).contains(q)
                || item.titleId.toLowerCase(Locale.US).contains(q);
    }

    /** Filtro conservador: só some grupo com nome claramente
     *  de sistema/GoldHEN; busca sempre mostra tudo. */
    private boolean isSystemModGroup(ModGroup group) {
        String n = group.name.toLowerCase(Locale.US);
        String[] systemNames = {"goldhen", "hen_", "plugin_loader",
                "kernel", "orbis", "sce", "system", "ftp_server",
                "debug_settings", "henplugin", "goldhen_",
                "game_patch", "app_dumper", "pkg_backup"};
        for (String key : systemNames) {
            if (n.contains(key)) return true;
        }
        return false;
    }

    private void renderMods() {
        if (modsListContainer == null) return;
        modsListContainer.removeAllViews();
        if (!modsLoaded) return;
        String q = modsSearchField == null ? ""
                : modsSearchField.getText().toString().trim()
                        .toLowerCase(Locale.US);
        List<ModGroup> groups = groupMods(modsItems);
        int hiddenSystem = 0;
        if (!modsShowAll && modsSearchField != null
                && modsSearchField.getText().toString()
                        .trim().isEmpty()) {
            java.util.Iterator<ModGroup> git = groups.iterator();
            while (git.hasNext()) {
                if (isSystemModGroup(git.next())) {
                    git.remove();
                    hiddenSystem++;
                }
            }
        }
        if (hiddenSystem > 0 && modsStatusView != null) {
            modsStatusView.setText(getString(
                    R.string.mods_hidden_system, hiddenSystem));
        }
        String[] kinds = {"plugins", "cheats", "patches"};
        int[] titles = {R.string.mods_plugins, R.string.mods_cheats,
                R.string.mods_patches};
        int visibleGroups = 0;
        for (int k = 0; k < kinds.length; k++) {
            List<ModGroup> section = new ArrayList<>();
            for (ModGroup group : groups) {
                if (!kinds[k].equals(group.kind)) continue;
                if (!q.isEmpty()
                        && !group.name.toLowerCase(Locale.US).contains(q)
                        && !group.subtitle.toLowerCase(Locale.US).contains(q)) {
                    boolean itemMatch = false;
                    for (ModItem item : group.items) {
                        if (modItemMatches(item, q)) itemMatch = true;
                    }
                    if (!itemMatch) continue;
                }
                section.add(group);
            }
            if (section.isEmpty()) continue;
            visibleGroups += section.size();
            modsListContainer.addView(sectionLabel(getString(titles[k])));
            for (final ModGroup group : section) {
                modsListContainer.addView(modGroupCard(group, q));
            }
        }
        if (visibleGroups == 0 && !modsItems.isEmpty()) {
            LinearLayout card = glassCard();
            card.addView(text(getString(R.string.mods_no_results),
                    13, MUTED, false));
            modsListContainer.addView(card);
        }
    }

    private LinearLayout modGroupCard(final ModGroup group, String q) {
        LinearLayout card = glassCard();
        TextView name = text(group.name, 16, TEXT, true);
        name.setMaxLines(2);
        card.addView(name);
        String meta = getString(R.string.mods_group_files,
                group.items.size(), mb(group.totalSize()));
        if (!group.subtitle.isEmpty()
                && !group.subtitle.equals(group.name)) {
            meta += "\n" + group.subtitle;
        }
        TextView metaView = text(meta, 12, MUTED, false);
        metaView.setPadding(0, dp(4), 0, 0);
        card.addView(metaView);

        int enabled = group.enabledCount();
        boolean allEnabled = enabled == group.items.size();
        boolean noneEnabled = enabled == 0;
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, 0);
        TextView state = text(getString(allEnabled
                        ? R.string.mods_enabled
                        : noneEnabled ? R.string.mods_disabled
                        : R.string.mods_mixed),
                13, allEnabled ? GREEN : MUTED, true);
        row.addView(state, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button toggle = ghostButton(getString(noneEnabled
                ? R.string.mods_enable : R.string.mods_disable));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = 0;
        tp.leftMargin = dp(12);
        toggle.setLayoutParams(tp);
        toggle.setPadding(dp(20), dp(12), dp(20), dp(12));
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirmToggleModGroup(group);
            }
        });
        row.addView(toggle);
        card.addView(row);

        if (group.items.size() > 1) {
            boolean groupMatches = q.isEmpty()
                    || group.name.toLowerCase(Locale.US).contains(q)
                    || group.subtitle.toLowerCase(Locale.US).contains(q);
            final boolean expanded = expandedModGroups.contains(group.key)
                    || (!q.isEmpty() && !groupMatches);
            Button expand = ghostButton(getString(expanded
                    ? R.string.mods_hide_files
                    : R.string.mods_show_files, group.items.size()));
            expand.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (expandedModGroups.contains(group.key)) {
                        expandedModGroups.remove(group.key);
                    } else {
                        expandedModGroups.add(group.key);
                    }
                    renderMods();
                }
            });
            card.addView(expand);
            if (expanded) {
                for (final ModItem item : group.items) {
                    if (!q.isEmpty() && !groupMatches
                            && !modItemMatches(item, q)) {
                        continue;
                    }
                    card.addView(modItemRow(item));
                }
            }
        }
        return card;
    }

    /** Arquivo interno de um grupo expandido, com toggle próprio. */
    private LinearLayout modItemRow(final ModItem item) {
        LinearLayout box = column();
        box.setPadding(dp(12), dp(12), 0, 0);
        TextView name = text(item.name, 13, TEXT, true);
        name.setMaxLines(2);
        box.addView(name);
        String relative = item.path.startsWith(item.root + "/")
                ? item.path.substring(item.root.length() + 1)
                : item.path;
        String meta = relative
                + (item.size >= 0 ? " · " + mb(item.size) : "");
        TextView metaView = text(meta, 11, MUTED, false);
        metaView.setPadding(0, dp(3), 0, 0);
        box.addView(metaView);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, 0);
        TextView state = text(getString(item.enabled
                        ? R.string.mods_enabled : R.string.mods_disabled),
                12, item.enabled ? GREEN : MUTED, true);
        row.addView(state, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button toggle = ghostButton(getString(item.enabled
                ? R.string.mods_disable : R.string.mods_enable));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        tp.topMargin = 0;
        tp.leftMargin = dp(12);
        toggle.setLayoutParams(tp);
        toggle.setPadding(dp(20), dp(12), dp(20), dp(12));
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                confirmToggleMod(item);
            }
        });
        row.addView(toggle);
        box.addView(row);
        return box;
    }

    private String modToggledPath(ModItem item, boolean targetEnabled) {
        return targetEnabled
                ? item.path.replaceFirst("(?i)\\.(disabled|off)$", "")
                : item.path + ".disabled";
    }

    private void confirmToggleMod(final ModItem item) {
        final boolean targetEnabled = !item.enabled;
        String action = getString(targetEnabled
                ? R.string.mods_enable : R.string.mods_disable);
        final List<ModItem> single = new ArrayList<>();
        single.add(item);
        themedDialog(getString(R.string.mods_toggle_title),
                text(getString(R.string.mods_toggle_msg, action,
                        item.name,
                        new File(modToggledPath(item, targetEnabled))
                                .getName()),
                        14, TEXT, false),
                new String[]{getString(R.string.files_cancel), action},
                new Runnable[]{null, new Runnable() {
                    @Override public void run() {
                        logAction("mods", (targetEnabled
                                ? "ativar confirmado: "
                                : "desativar confirmado: ")
                                + item.name);
                        toggleModItems(single, targetEnabled);
                    }
                }});
    }

    private void confirmToggleModGroup(final ModGroup group) {
        if (group.items.size() == 1) {
            confirmToggleMod(group.items.get(0));
            return;
        }
        final boolean targetEnabled = group.enabledCount() == 0;
        final List<ModItem> toChange = new ArrayList<>();
        for (ModItem item : group.items) {
            if (item.enabled != targetEnabled) toChange.add(item);
        }
        String action = getString(targetEnabled
                ? R.string.mods_enable : R.string.mods_disable);
        themedDialog(getString(R.string.mods_toggle_title),
                text(getString(R.string.mods_toggle_group_msg, action,
                        group.name, toChange.size()),
                        14, TEXT, false),
                new String[]{getString(R.string.files_cancel), action},
                new Runnable[]{null, new Runnable() {
                    @Override public void run() {
                        logAction("mods", (targetEnabled
                                ? "ativar grupo confirmado: "
                                : "desativar grupo confirmado: ")
                                + group.name + " ("
                                + toChange.size() + " itens)");
                        toggleModItems(toChange, targetEnabled);
                    }
                }});
    }

    /** Renomeia os arquivos do grupo/item e recarrega a mesma tela. */
    private void toggleModItems(final List<ModItem> items,
                                final boolean targetEnabled) {
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                int ok = 0;
                String error = null;
                FtpClient ftp = new FtpClient(
                        MainActivity.this, ip(), 2121);
                try {
                    ftp.connect();
                    for (ModItem item : items) {
                        int code = ftp.rename(item.path,
                                modToggledPath(item, targetEnabled));
                        if (code >= 400) {
                            error = "FTP " + code + " · " + item.name;
                        } else {
                            ok++;
                        }
                    }
                } catch (Exception e) {
                    error = shortError(e);
                } finally {
                    ftp.close();
                }
                final int done = ok;
                final String err = error;
                logAction("mods", (targetEnabled ? "ativados " : "desativados ")
                        + done + "/" + items.size()
                        + (err == null ? "" : " erro: " + err));
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        toast(err == null
                                ? getString(R.string.mods_toggle_done,
                                        done, items.size())
                                : getString(R.string.mods_toggle_done,
                                        done, items.size())
                                        + " · " + err);
                        loadMods();
                    }
                });
            }
        });
    }

    // ------------------------------------------ Desbloqueio / console

    /** Ícone genérico de desbloqueio desenhado no app (escudo com
     *  raio): nunca logo/arte de terceiros. */
    private class HenIconView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        HenIconView(Context context) { super(context); }
        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setColor(ACCENT);
            Path shield = new Path();
            shield.moveTo(w * 0.5f, h * 0.06f);
            shield.lineTo(w * 0.86f, h * 0.2f);
            shield.lineTo(w * 0.86f, h * 0.52f);
            shield.quadTo(w * 0.86f, h * 0.84f, w * 0.5f, h * 0.96f);
            shield.quadTo(w * 0.14f, h * 0.84f, w * 0.14f, h * 0.52f);
            shield.lineTo(w * 0.14f, h * 0.2f);
            shield.close();
            canvas.drawPath(shield, paint);
            paint.setStyle(Paint.Style.FILL);
            Path bolt = new Path();
            bolt.moveTo(w * 0.56f, h * 0.24f);
            bolt.lineTo(w * 0.36f, h * 0.54f);
            bolt.lineTo(w * 0.5f, h * 0.54f);
            bolt.lineTo(w * 0.44f, h * 0.78f);
            bolt.lineTo(w * 0.66f, h * 0.46f);
            bolt.lineTo(w * 0.52f, h * 0.46f);
            bolt.close();
            canvas.drawPath(bolt, paint);
        }
    }

    private void restoreHenFromPrefs() {
        if (henInfo.known() || !henInfo.banner.isEmpty()) return;
        henInfo.name = prefs.getString("hen_name", "");
        henInfo.ftpVersion = prefs.getString("hen_ftp_version", "");
        henInfo.henVersion = prefs.getString("hen_version", "");
        henInfo.banner = prefs.getString("hen_banner", "");
    }

    /** Nome de sistema aceitavel: PS4-911 sim; PS4-<hex longo>
     *  (ex.: PS4-3605A84E89BA do system.dat) e identificador
     *  interno, nao o nome da tela do sistema — rejeitar. */
    private boolean plausibleConsoleName(String name) {
        if (name == null) return false;
        String n = name.trim();
        if (n.isEmpty() || n.length() > 32) return false;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?i)^PS4-([0-9a-f]{9,})$").matcher(n);
        return !m.matches();
    }

    private String consoleDisplayName() {
        String fromConsole = prefs.getString("ps4_console_name", "");
        if (!plausibleConsoleName(fromConsole)) fromConsole = "";
        if (!fromConsole.isEmpty()) return fromConsole;
        String local = prefs.getString("console_local_name", "");
        if (!local.isEmpty()) return local;
        return getString(R.string.console_name_unknown);
    }

    private void refreshHenUi() {
        restoreHenFromPrefs();
        if (henBadgeView != null) {
            henBadgeView.setText(henInfo.known() ? henInfo.badge()
                    : connected
                            ? getString(R.string.hen_badge_unknown)
                            : "");
        }
        if (consoleNameView != null) {
            String fromConsole = prefs.getString("ps4_console_name", "");
            if (!plausibleConsoleName(fromConsole)) {
                fromConsole = "";
                prefs.edit().remove("ps4_console_name").apply();
            }
            String local = prefs.getString("console_local_name", "");
            consoleNameView.setText(!fromConsole.isEmpty()
                    ? fromConsole + " · "
                            + getString(R.string.console_name_ps4_source)
                    : !local.isEmpty()
                            ? local + " · " + getString(
                                    R.string.console_name_local_source)
                            : "");
        }
    }

    private void showHenVersionDialog() {
        LinearLayout box = column();
        box.addView(text(getString(
                R.string.hen_version_manual_hint), 13, MUTED, false));
        final EditText input = inputField(
                getString(R.string.hen_version_manual_hint),
                InputType.TYPE_CLASS_TEXT);
        input.setText(prefs.getString("hen_version_manual", ""));
        box.addView(input);
        themedDialog(getString(R.string.hen_version_manual_edit), box,
                new String[]{getString(R.string.save),
                        getString(R.string.cancel)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        String v = input.getText().toString().trim()
                                .replaceFirst("(?i)^v", "");
                        prefs.edit().putString(
                                "hen_version_manual", v).apply();
                        updateDiagRows();
                    }
                }, null});
    }

    /** Versao do desbloqueio para exibir: detectada, ou manual
     *  rotulada, ou "nao exposta" — nunca chutada. */
    private String henVersionDisplay() {
        restoreHenFromPrefs();
        if (!henInfo.henVersion.isEmpty()) {
            return "v" + henInfo.henVersion;
        }
        String manual = prefs.getString("hen_version_manual", "");
        if (!manual.isEmpty()) {
            return getString(R.string.hen_version_manual_source,
                    manual);
        }
        return henInfo.known()
                ? henInfo.name + " (" + getString(
                        R.string.diag_hen_version_unknown) + ")"
                : getString(R.string.diag_hen_version_unknown);
    }

    private void showConsoleNameDialog() {
        LinearLayout box = column();
        box.addView(text(getString(R.string.console_name_unknown),
                13, MUTED, false));
        final EditText input = inputField(
                getString(R.string.console_name_hint),
                InputType.TYPE_CLASS_TEXT);
        input.setText(prefs.getString("console_local_name", ""));
        box.addView(input);
        themedDialog(getString(R.string.console_name_edit), box,
                new String[]{getString(R.string.save),
                        getString(R.string.cancel)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        prefs.edit().putString("console_local_name",
                                input.getText().toString().trim())
                                .apply();
                        refreshHenUi();
                        updateDiagRows();
                    }
                }, null});
    }

    /**
     * Identidade do console, somente leitura, duas fontes novas:
     *  a) PayLoader do GoldHEN responde HTTP em :9090/status
     *     (hosts da cena sondam esse endpoint) — se a resposta
     *     trouxer a versao do desbloqueio, ela e aceita; o corpo
     *     (sem IP/MAC) fica no diagnostico para fechar o caso.
     *  b) /system_data/settings/system.dat guarda nome/IP do
     *     sistema (analise de arquivos do PS4); extrai strings e
     *     aceita padrao PS4-XXXX como nome do console. Registry
     *     via payload (sceRegMgrGetStr, chave SYSTEM_nickname
     *     0x2050000) esta no fonte do payload, pendente de
     *     compilar/testar — ate la, nada e chutado.
     */
    private void probeConsoleIdentity(FtpClient ftp) {
        StringBuilder diag = new StringBuilder();
        // b) nome do console no system.dat
        String[] datPaths = {
                "/system_data/settings/system.dat",
                "/system_data/priv/settings/system.dat"};
        for (String path : datPaths) {
            try {
                byte[] data = ftp.download(path, 512 * 1024);
                java.util.List<String> strings =
                        extractPrintableStrings(data);
                String found = "";
                java.util.regex.Pattern namePat =
                        java.util.regex.Pattern.compile(
                                "\\bPS4-[A-Za-z0-9_-]{2,8}\\b");
                for (String str : strings) {
                    java.util.regex.Matcher m =
                            namePat.matcher(str);
                    if (m.find() && plausibleConsoleName(m.group())) {
                        found = m.group(); break;
                    }
                }
                diag.append(path).append(" (").append(data.length)
                        .append(" B, ").append(strings.size())
                        .append(" strings");
                if (!found.isEmpty()) {
                    diag.append(", nome ").append(found);
                    prefs.edit().putString("ps4_console_name",
                            found).apply();
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            refreshHenUi();
                        }
                    });
                }
                diag.append("); ");
                if (!found.isEmpty()) break;
            } catch (Exception e) {
                diag.append(path).append(" (")
                        .append(shortError(e)).append("); ");
            }
        }
        // a) versao do desbloqueio no /status do PayLoader
        String host = ip();
        if (!host.isEmpty() && henInfo.henVersion.isEmpty()) {
            java.net.Socket sock = null;
            try {
                sock = new java.net.Socket();
                sock.connect(new java.net.InetSocketAddress(
                        host, 9090), 2500);
                sock.setSoTimeout(2500);
                java.io.OutputStream out = sock.getOutputStream();
                out.write(("GET /status HTTP/1.0\r\n"
                        + "Host: ps4\r\n\r\n")
                        .getBytes(StandardCharsets.US_ASCII));
                out.flush();
                java.io.InputStream in = sock.getInputStream();
                java.io.ByteArrayOutputStream buf =
                        new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[2048];
                int n;
                while (buf.size() < 8192
                        && (n = in.read(chunk)) > 0) {
                    buf.write(chunk, 0, n);
                }
                String body = new String(buf.toByteArray(),
                        StandardCharsets.UTF_8);
                String clean = body.replaceAll(
                        "\\b\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}"
                                + "\\.\\d{1,3}\\b", "IP")
                        .replaceAll("(?i)\\b[0-9a-f]{2}"
                                + "(:[0-9a-f]{2}){5}\\b", "MAC")
                        .replaceAll("\\s+", " ").trim();
                if (clean.length() > 220) {
                    clean = clean.substring(0, 220) + "...";
                }
                diag.append("PayLoader /status (")
                        .append(buf.size()).append(" B): ")
                        .append(clean).append("; ");
                String version = HenDetector.henVersionFromText(
                        henInfo.name, body);
                if (!version.isEmpty()) {
                    saveHenVersion(version, diag);
                }
            } catch (Exception e) {
                diag.append("PayLoader /status (")
                        .append(shortError(e)).append("); ");
            } finally {
                if (sock != null) {
                    try { sock.close(); } catch (Exception ignored) {}
                }
            }
        }
        prefs.edit().putString("identity_diag",
                diag.toString().trim()).apply();
    }

    /**
     * Versão real do desbloqueio, se alguma fonte somente leitura
     * a entregar: config do GoldHEN e logs do nexHEN (caminhos
     * documentados). Sem fonte, fica vazia — o selo mostra só o
     * FTP, com o rótulo certo. Pastas de outro HEN podem ser
     * resíduo, então elas nunca trocam o nome vindo do banner.
     */
    private void detectHenVersionFiles(FtpClient ftp) {
        if (!henInfo.henVersion.isEmpty()) return;
        // Fontes somente leitura, em ordem: arquivos conhecidos,
        // listagem das pastas do HEN (nome de arquivo com a
        // versao conta, ex.: goldhen_2.4b18.12.bin) e textos
        // pequenos (.ini/.txt/.log/.json) dessas pastas. O
        // config.ini do GoldHEN normalmente NAO traz a versao —
        // por isso a busca vai alem dele. Onde procurou fica em
        // hen_version_diag (diagnostico recolhido + log).
        StringBuilder searched = new StringBuilder();
        String[] candidates = {
                "/data/GoldHEN/config.ini",
                "/data/GoldHEN/plugins.ini",
                "/user/data/GoldHEN/config.ini",
                "/data/nexHEN/logs/bootstrapper.txt",
                "/data/nexHEN/logs/daemon.txt",
                "/data/etaHEN/config.ini",
        };
        for (String path : candidates) {
            String version = henVersionFromFtpFile(ftp, path, searched);
            if (!version.isEmpty()) {
                saveHenVersion(version, searched);
                return;
            }
        }
        String[] dirs = {
                "/data/GoldHEN", "/user/data/GoldHEN",
                "/data/nexHEN", "/data/nexHEN/logs",
                "/data/etaHEN", "/data"
        };
        int textsRead = 0;
        for (String dir : dirs) {
            List<FtpClient.Entry> entries;
            try {
                entries = ftp.listEntries(dir);
            } catch (Exception e) {
                searched.append(dir).append(" (")
                        .append(shortError(e)).append("); ");
                continue;
            }
            searched.append(dir).append(" (")
                    .append(entries.size()).append(" itens); ");
            for (FtpClient.Entry e : entries) {
                if (e.directory) continue;
                String version = HenDetector.henVersionFromText(
                        henInfo.name, e.name);
                if (!version.isEmpty()) {
                    searched.append("nome ").append(e.name);
                    saveHenVersion(version, searched);
                    return;
                }
            }
            for (FtpClient.Entry e : entries) {
                if (e.directory || textsRead >= 24) continue;
                String lower = e.name.toLowerCase(Locale.US);
                boolean text = lower.endsWith(".ini")
                        || lower.endsWith(".txt")
                        || lower.endsWith(".log")
                        || lower.endsWith(".json");
                if (!text || (e.size > 256 * 1024 && e.size > 0)) {
                    continue;
                }
                // Em /data so arquivos do proprio HEN, para nao
                // ler texto de outro homebrew como se fosse dele.
                if (dir.equals("/data") && henInfo.known()
                        && !lower.contains(henInfo.name
                                .toLowerCase(Locale.US))) {
                    continue;
                }
                textsRead++;
                String version = henVersionFromFtpFile(
                        ftp, dir + "/" + e.name, searched);
                if (!version.isEmpty()) {
                    saveHenVersion(version, searched);
                    return;
                }
            }
        }
        prefs.edit().putString("hen_version_diag",
                searched.toString().trim()).apply();
    }

    private String henVersionFromFtpFile(FtpClient ftp, String path,
                                         StringBuilder searched) {
        try {
            byte[] data = ftp.download(path, 256 * 1024);
            searched.append(path).append(" (").append(data.length)
                    .append(" B); ");
            return HenDetector.henVersionFromText(henInfo.name,
                    new String(data, StandardCharsets.UTF_8));
        } catch (Exception e) {
            searched.append(path).append(" (")
                    .append(shortError(e)).append("); ");
            return "";
        }
    }

    private void saveHenVersion(String version,
                                StringBuilder searched) {
        henInfo.henVersion = version;
        prefs.edit().putString("hen_version", version)
                .putString("hen_version_diag",
                        searched.toString().trim())
                .apply();
        runOnUiThread(new Runnable() {
            @Override public void run() {
                refreshHenUi();
                updateDiagRows();
            }
        });
    }

    // ------------------------------------------ Diagnóstico compartilhável

    private String buildDiagnosticText() {
        restoreHenFromPrefs();
        StringBuilder sb = new StringBuilder();
        sb.append("## ").append(getString(R.string.diag_share_title))
                .append("\n\n");
        sb.append("- App: HEN Companion v").append(installedVersionName())
                .append(" (versionCode 45)\n");
        sb.append("- ").append(getString(R.string.report_phone))
                .append(": ").append(android.os.Build.MANUFACTURER)
                .append(" ").append(android.os.Build.MODEL)
                .append('\n');
        sb.append("- ").append(getString(R.string.report_android))
                .append(": ").append(android.os.Build.VERSION.RELEASE)
                .append(" (SDK ")
                .append(android.os.Build.VERSION.SDK_INT)
                .append(")\n");
        sb.append("- ").append(getString(R.string.report_battery))
                .append(": ").append(getString(batteryUnrestricted()
                        ? R.string.report_battery_unrestricted
                        : R.string.report_battery_restricted))
                .append('\n');
        sb.append("- ").append(getString(
                        R.string.report_background))
                .append(": ").append(getString(prefs.getBoolean(
                                "keep_alive_background", false)
                        ? R.string.report_on
                        : R.string.report_off))
                .append('\n');
        String fw = !payloadFirmware.isEmpty() ? payloadFirmware
                : prefs.getString("last_firmware", "");
        sb.append("- Firmware: ").append(fw.isEmpty()
                ? getString(R.string.diag_not_checked)
                : prettyFirmware(fw)
                        + (payloadFirmware.isEmpty()
                                ? " (ultima leitura)" : ""))
                .append('\n');
        sb.append("- ").append(getString(R.string.diag_hen)).append(": ")
                .append(henInfo.known() ? henInfo.name
                        : getString(R.string.hen_unknown)).append('\n');
        sb.append("- ").append(getString(R.string.diag_hen_version))
                .append(": ").append(henVersionDisplay()).append('\n');
        if (henInfo.henVersion.isEmpty()
                && prefs.getString("hen_version_manual", "")
                        .isEmpty()) {
            sb.append("- ").append(getString(
                    R.string.report_hen_missing_note)).append('\n');
        }
        sb.append("- ").append(getString(R.string.diag_ftp_server))
                .append(": ").append(henInfo.banner.isEmpty() ? "?"
                        : ErrorLog.sanitize(henInfo.banner)).append('\n');
        String henSearch = prefs.getString("hen_version_diag", "");
        if (!henSearch.isEmpty()) {
            sb.append("- ").append(getString(
                    R.string.diag_hen_search)).append(": ")
                    .append(ErrorLog.sanitize(henSearch)).append('\n');
        }
        String identitySearch = prefs.getString(
                "identity_diag", "");
        if (!identitySearch.isEmpty()) {
            sb.append("- ").append(getString(
                    R.string.diag_identity_search)).append(": ")
                    .append(ErrorLog.sanitize(identitySearch))
                    .append('\n');
        }
        if (!payloadModel.isEmpty()) {
            sb.append("- ").append(getString(R.string.diag_model))
                    .append(": ").append(payloadModel).append('\n');
        }
        if (payloadUptimeSeconds >= 0) {
            sb.append("- ").append(getString(R.string.diag_uptime))
                    .append(": ").append(formatUptime(
                            payloadUptimeSeconds)).append('\n');
        }
        sb.append("- Payload: ").append(payloadActive
                ? "v" + payloadRespondingVersion + " (ativo)"
                : payloadProbed ? "não ativo nesta leitura"
                : getString(R.string.diag_not_checked))
                .append('\n');
        sb.append("- FTP 2121: ").append(diagFtpMs >= 0
                ? "ok · " + diagFtpMs + " ms"
                : diagChecked ? diagFtpError
                : getString(R.string.diag_not_checked))
                .append('\n');
        sb.append("- RPI (12801/12800): ").append(diagChecked ? diagRpi
                : getString(R.string.diag_not_checked))
                .append('\n');
        sb.append("- BinLoader 9090: ")
                .append(getString(R.string.diag_binloader_value))
                .append('\n');
        sb.append("- ").append(getString(R.string.diag_library))
                .append(": ").append(prefs.getInt("library_count", 0))
                .append(" título(s)\n");
        sb.append("- ").append(getString(
                        R.string.report_temp_unit,
                        TempUnit.unitLabel(this),
                        getString(TempUnit.manual(this)
                                ? R.string.report_temp_unit_manual
                                : R.string.report_temp_unit_default)))
                .append('\n');
        if (payloadTempC >= 0 || payloadSocTempC >= 0) {
            sb.append("- Temperatura: CPU ")
                    .append(payloadTempC >= 0
                            ? TempUnit.format(this, payloadTempC)
                            : "?")
                    .append(" \u00b7 SoC ")
                    .append(payloadSocTempC >= 0
                            ? TempUnit.format(this,
                                    payloadSocTempC)
                            : "?")
                    .append('\n');
        }
        long verifiedAt = prefs.getLong("report_verified_at_ms", 0);
        if (verifiedAt > 0) {
            sb.append("- ").append(getString(
                    R.string.report_verified_at,
                    new java.text.SimpleDateFormat("dd/MM HH:mm:ss",
                            java.util.Locale.getDefault())
                            .format(new java.util.Date(verifiedAt))))
                    .append('\n');
        }
        List<String> errors = ErrorLog.entries(this);
        sb.append("\n### Últimos erros (histórico, com data)\n\n");
        if (errors.isEmpty()) {
            sb.append("(nenhum registrado)\n");
        } else {
            int from = Math.max(0, errors.size() - 6);
            for (int i = from; i < errors.size(); i++) {
                sb.append("- ").append(errors.get(i)).append('\n');
            }
        }
        List<String> actions = ActionLog.entries(this);
        sb.append("\n### ").append(getString(
                R.string.report_section_actions)).append("\n\n");
        if (actions.isEmpty()) {
            sb.append(getString(R.string.report_no_actions))
                    .append('\n');
        } else {
            int from = Math.max(0, actions.size() - 20);
            for (int i = from; i < actions.size(); i++) {
                sb.append("- ").append(actions.get(i)).append('\n');
            }
        }
        return sb.toString();
    }

    /** Relatorio tecnico COMPLETO num texto so, por secao, sem
     *  nome de usuario/IP (mascarado). E o unico lugar de
     *  detalhe tecnico do app. */
    private String reportReadingDate(String prefKey) {
        long at = prefs.getLong(prefKey, 0);
        if (at <= 0) return "";
        return getString(R.string.report_reading_at,
                new java.text.SimpleDateFormat("dd/MM HH:mm",
                        java.util.Locale.getDefault())
                        .format(new java.util.Date(at))) + "\n";
    }

    /**
     * Corpo da secao Biblioteca do relatorio: nunca so a data.
     * Com diagnostico da leitura, ele vai junto do resumo; sem
     * ele (processo reiniciado, leitura so do cache), resumo do
     * que se sabe + motivo.
     */
    private String libraryReportBody(String libDiag) {
        StringBuilder out = new StringBuilder();
        out.append(reportReadingDate("library_reading_at_ms"));
        int count = prefs.getInt("library_count", 0);
        int known = KnownTitles.knownIds(this).size();
        if (!allGames.isEmpty()) {
            int games = 0, apps = 0;
            for (GameTitle g : allGames) {
                if (g.isApp) apps++; else games++;
            }
            out.append(getString(R.string.library_counts,
                    games, apps)).append("\n");
        } else if (count > 0) {
            out.append(count).append(" titulo(s) na ultima "
                    + "leitura/cache\n");
        }
        if (known > 0) {
            out.append("base de titulos conhecidos: ")
                    .append(known).append("\n");
        }
        long lightMs = prefs.getLong(
                "library_light_check_ms", -1);
        if (lightMs >= 0) {
            out.append("ultima checagem leve (so LIST "
                    + "app/patch): ").append(lightMs)
                    .append(" ms\n");
        }
        out.append("sincronizacao automatica: ");
        int syncMin = librarySyncMinutes();
        out.append(syncMin == 0 ? "desligada"
                : "a cada " + syncMin + " min").append("\n");
        if (libDiag != null && !libDiag.trim().isEmpty()) {
            out.append(libDiag.trim());
        } else {
            out.append(count > 0 || known > 0
                    ? "(sem diagnostico de leitura completa "
                            + "nesta sessao; resumo do cache/base)"
                    : "(biblioteca ainda nao lida nesta "
                            + "instalacao)");
        }
        return out.toString();
    }

    private String buildTechnicalReport() {
        StringBuilder sb = new StringBuilder();
        sb.append(buildDiagnosticText());
        appendReportSection(sb, getString(
                R.string.report_section_profile),
                avatarDisplayState + "\n" + sanitizeReport(
                        prefs.getString("profile_diag", "")));
        String capDiag = capturesDiagText;
        if (capDiag.isEmpty()) {
            capDiag = prefs.getString("captures_diag", "");
        }
        if (capturesCache.isEmpty()) loadCapturesCache();
        int capPhotos = 0, capVideos = 0;
        for (Capture c : capturesCache) {
            if (c.video) capVideos++; else capPhotos++;
        }
        appendReportSection(sb, getString(
                R.string.report_section_captures),
                sanitizeReport(capturesCache.isEmpty()
                        && capDiag.isEmpty()
                        ? getString(R.string.report_not_opened)
                        : reportReadingDate("captures_reading_at_ms")
                                + "total em cache: "
                                + capturesCache.size() + " (fotos "
                                + capPhotos + ", videos "
                                + capVideos + ")\n" + capDiag));
        String libDiag = libraryDiagView == null ? ""
                : libraryDiagView.getText().toString();
        if (!libDiag.trim().isEmpty()) {
            prefs.edit().putString("library_diag", libDiag).apply();
        }
        if (libDiag.trim().isEmpty()) {
            libDiag = prefs.getString("library_diag", "");
        }
        appendReportSection(sb, getString(
                R.string.report_section_library),
                sanitizeReport(libraryReportBody(libDiag)));
        String troDiag = trophyDiagView == null ? ""
                : trophyDiagView.getText().toString();
        if (!troDiag.trim().isEmpty()) {
            prefs.edit().putString("trophy_diag", troDiag)
                    .putLong("trophy_reading_at_ms",
                            System.currentTimeMillis()).apply();
        }
        if (troDiag.trim().isEmpty()) {
            troDiag = prefs.getString("trophy_diag", "");
        }
        appendReportSection(sb, getString(
                R.string.report_section_trophies),
                sanitizeReport(reportReadingDate("trophy_reading_at_ms")
                        + troDiag));
        appendReportSection(sb, getString(
                R.string.report_section_payload),
                sanitizeReport(payloadDiagnosticText()));
        String systemBody = systemStatusView == null ? ""
                : systemStatusView.getText().toString();
        if (systemBody.trim().isEmpty()
                || systemBody.contains(getString(
                        R.string.system_tap_refresh))) {
            // Payload ja leu dados: ultima leitura salva em
            // vez de "toque em atualizar".
            String snap = prefs.getString("system_snapshot", "");
            systemBody = snap.isEmpty() ? systemBody
                    : getString(R.string.report_last_reading)
                            + "\n" + snap;
        }
        appendReportSection(sb, getString(
                R.string.report_section_system),
                sanitizeReport(systemBody));
        String modsBody;
        if (modsLoaded) {
            int plugins = 0, cheats = 0, patches = 0, enabled = 0;
            for (ModItem it : modsItems) {
                if ("plugins".equals(it.kind)) plugins++;
                else if ("cheats".equals(it.kind)) cheats++;
                else patches++;
                if (it.enabled) enabled++;
            }
            String diag = modsDiagView == null ? ""
                    : modsDiagView.getText().toString();
            if (diag.trim().isEmpty()) {
                diag = prefs.getString("mods_diag", "");
            }
            modsBody = reportReadingDate("mods_reading_at_ms")
                    + "total: " + modsItems.size()
                    + " item(ns) em " + groupMods(modsItems).size()
                    + " grupo(s) · plugins " + plugins
                    + " · cheats " + cheats + " · patches/mods "
                    + patches + " · ativos " + enabled + "\n"
                    + diag;
        } else {
            String saved = prefs.getString("mods_diag", "");
            String summary = prefs.getString("mods_summary", "");
            modsBody = summary.isEmpty() && saved.isEmpty()
                    ? getString(R.string.report_not_opened)
                    : getString(R.string.report_last_reading)
                            + "\n" + summary
                            + (saved.isEmpty() ? "" : "\n" + saved);
        }
        appendReportSection(sb, getString(
                R.string.report_section_mods),
                sanitizeReport(modsBody));
        return sb.toString().trim();
    }

    private void appendReportSection(StringBuilder sb, String title,
                                     String body) {
        sb.append("\n\n### ").append(title).append("\n\n");
        sb.append(body == null || body.trim().isEmpty()
                ? getString(R.string.report_empty) : body.trim());
        sb.append('\n');
    }

    /** Remove IP, ids de usuario (hex 8) e nomes conhecidos. */
    private String sanitizeReport(String text) {
        if (text == null) return "";
        String out = text.replaceAll(
                "\\b\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\b",
                "IP-mascarado");
        out = out.replaceAll("(?i)\\b[0-9a-f]{8}\\b", "usuario");
        String[] names = {
                prefs.getString("ps4_display_name", ""),
                prefs.getString("ps4_online_id", ""),
                prefs.getString("ps4_local_name", ""),
                prefs.getString("manual_name", "")};
        for (String n : names) {
            if (n != null && n.length() > 1) {
                out = out.replace(n, "(nome omitido)");
            }
        }
        return out;
    }

    /** Antes do relatorio/issue: se a versao do desbloqueio nao
     *  foi detectada nem informada, pede uma vez (opcional, pode
     *  pular) — sem ela o diagnostico perde metade do valor. */
    private void ensureHenVersionThen(final Runnable next) {
        restoreHenFromPrefs();
        if (!henInfo.henVersion.isEmpty()
                || !prefs.getString("hen_version_manual", "")
                        .isEmpty()) {
            next.run();
            return;
        }
        LinearLayout box = column();
        box.addView(text(getString(R.string.report_hen_ask),
                14, TEXT, false));
        final EditText input = inputField(
                getString(R.string.hen_version_manual_hint),
                InputType.TYPE_CLASS_TEXT);
        box.addView(input);
        themedDialog(getString(R.string.report_hen_ask_title), box,
                new String[]{getString(R.string.report_hen_save),
                        getString(R.string.report_hen_skip)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        String v = input.getText().toString().trim()
                                .replaceFirst("(?i)^v", "");
                        if (!v.isEmpty()) {
                            prefs.edit().putString(
                                    "hen_version_manual", v).apply();
                            updateDiagRows();
                        }
                        next.run();
                    }
                }, new Runnable() {
                    @Override public void run() { next.run(); }
                }});
    }

    /** Validacao fresca antes de QUALQUER relatorio: payload,
     *  FTP, RPI e temperatura sao verificados agora (com
     *  progresso visivel), biblioteca/capturas/mods entram do
     *  cache com data da leitura e erros (incl. launch) sao
     *  relidos. Relatorio nunca sai "nao verificado" se havia
     *  como verificar. */
    private void verifyBeforeReport(final Runnable next) {
        LinearLayout box = column();
        ProgressBar bar = progressBar(0);
        bar.setIndeterminate(true);
        box.addView(bar);
        box.addView(text(getString(R.string.report_verifying),
                14, TEXT, false));
        final Dialog progress = themedDialog(
                getString(R.string.tech_report), box,
                new String[0], new Runnable[0]);
        progress.setCancelable(false);
        final String host = ip();
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                PayloadClient.Status status = null;
                if (!host.isEmpty() && payloadEnabled()
                        && payloadHasCurrentConsent()) {
                    status = PayloadClient.probe(host);
                }
                long ftpMs = -1;
                String ftpErr = "";
                String banner = "";
                if (!host.isEmpty()) {
                    FtpClient ftp = new FtpClient(
                            MainActivity.this, host, 2121);
                    try {
                        ftp.connect();
                        ftpMs = ftp.getConnectMs();
                        banner = ftp.getBanner()
                                .replace('\n', ' ').trim();
                    } catch (Exception e) {
                        ftpErr = shortError(e);
                    } finally {
                        ftp.close();
                    }
                }
                String rpi = host.isEmpty() ? "" : testRpi(host);
                final PayloadClient.Status fStatus = status;
                final long fMs = ftpMs;
                final String fErr = ftpErr;
                final String fBanner = banner;
                final String fRpi = rpi;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (fStatus != null
                                || (payloadEnabled()
                                        && payloadHasCurrentConsent()
                                        && !host.isEmpty())) {
                            applyPayloadStatus(fStatus);
                        }
                        if (!host.isEmpty()) {
                            diagChecked = true;
                            diagFtpMs = fMs;
                            diagFtpError = fErr;
                            diagRpi = fRpi;
                            if (!fBanner.isEmpty()) {
                                diagBanner = fBanner;
                                String savedHen = prefs.getString(
                                        "hen_version", "");
                                henInfo = HenDetector
                                        .fromBanner(fBanner);
                                henInfo.henVersion = savedHen;
                                refreshHenUi();
                            }
                            updateDiagRows();
                        }
                        prefs.edit().putLong(
                                "report_verified_at_ms",
                                System.currentTimeMillis()).apply();
                        progress.dismiss();
                        ensureHenVersionThen(next);
                    }
                });
            }
        });
    }

    private void showTechnicalReport() {
        verifyBeforeReport(new Runnable() {
            @Override public void run() { showTechnicalReportNow(); }
        });
    }

    private void showTechnicalReportNow() {
        final String report = buildTechnicalReport();
        LinearLayout box = column();
        TextView body = text(report, 11, MUTED, false);
        body.setTextIsSelectable(true);
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.addView(body);
        box.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button copy = ghostButton(getString(R.string.report_copy));
        copy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager clipboard = (ClipboardManager)
                        getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(ClipData.newPlainText(
                            getString(R.string.tech_report), report));
                    toast(getString(R.string.diag_copied));
                }
            }
        });
        Button share = primaryButton(
                getString(R.string.report_share));
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_SEND);
                intent.setType("text/plain");
                intent.putExtra(Intent.EXTRA_SUBJECT,
                        getString(R.string.tech_report));
                intent.putExtra(Intent.EXTRA_TEXT, report);
                startActivity(Intent.createChooser(intent,
                        getString(R.string.report_share)));
            }
        });
        LinearLayout.LayoutParams lpA = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpA.rightMargin = dp(6);
        actions.addView(copy, lpA);
        LinearLayout.LayoutParams lpB = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lpB.leftMargin = dp(6);
        actions.addView(share, lpB);
        box.addView(actions);
        themedDialog(getString(R.string.tech_report), box,
                new String[]{getString(R.string.close)},
                new Runnable[]{null});
    }

    private void shareDiagnostic() {
        verifyBeforeReport(new Runnable() {
            @Override public void run() { shareDiagnosticNow(); }
        });
    }

    private void shareDiagnosticNow() {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT,
                getString(R.string.diag_share_title));
        intent.putExtra(Intent.EXTRA_TEXT, buildTechnicalReport());
        startActivity(Intent.createChooser(intent,
                getString(R.string.share_diag)));
    }

    private void copyDiagnostic() {
        verifyBeforeReport(new Runnable() {
            @Override public void run() { copyDiagnosticNow(); }
        });
    }

    private void copyDiagnosticNow() {
        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(
                    getString(R.string.diag_share_title),
                    buildTechnicalReport()));
            toast(getString(R.string.diag_copied));
        }
    }

    // ------------------------------------------ Teste de velocidade

    private static final long SPEED_MAX_BYTES = 25L * 1024 * 1024;
    private static final int SPEED_TIMEOUT_MS = 20000;

    /** URL de teste: só HTTP (payload sem TLS). Devolve
     *  {host, porta, caminho} ou null. */
    private String[] parseSpeedUrl() {
        String url = speedUrlField != null
                ? speedUrlField.getText().toString().trim()
                : prefs.getString("speed_url", "");
        if (url.isEmpty()) {
            url = "http://cachefly.cachefly.net/100mb.test";
        }
        prefs.edit().putString("speed_url", url).apply();
        if (!url.toLowerCase(Locale.US).startsWith("http://")) {
            return null;
        }
        String rest = url.substring(7);
        int slash = rest.indexOf('/');
        if (slash <= 0) return null;
        String hostPort = rest.substring(0, slash);
        String path = rest.substring(slash);
        String host = hostPort;
        String port = "80";
        int colon = hostPort.lastIndexOf(':');
        if (colon > 0) {
            host = hostPort.substring(0, colon);
            port = hostPort.substring(colon + 1);
        }
        if (host.isEmpty() || path.contains(" ")) return null;
        return new String[]{host, port, path};
    }

    private String formatSpeed(long bytes, long elapsedMs) {
        if (bytes <= 0 || elapsedMs <= 0) return "?";
        double mbps = bytes * 8.0 / (elapsedMs / 1000.0) / 1000000.0;
        double mbs = mbps / 8.0;
        return getString(R.string.speed_mbps,
                String.format(Locale.US, "%.1f", mbs),
                String.format(Locale.US, "%.0f", mbps));
    }

    private void speedUi(final TextView result,
            final ProgressBar progress, final Button button,
            final String text, final int percent,
            final boolean running) {
        runOnUiThread(new Runnable() {
            @Override public void run() {
                if (result != null && text != null) result.setText(text);
                if (progress != null) {
                    progress.setVisibility(running
                            ? View.VISIBLE : View.GONE);
                    progress.setProgress(percent);
                }
                if (button != null) {
                    button.setText(getString(running
                            ? R.string.speed_cancel
                            : R.string.speed_run));
                }
            }
        });
    }

    private boolean beginSpeed(TextView result) {
        return beginSpeed(result, "", null);
    }

    /** Teste de rede em fila: comecar outro nao mata o que
     *  esta rodando; ele espera e roda em seguida. Tocar de
     *  novo no MESMO teste cancela o atual. */
    private boolean beginSpeed(TextView result, String kind,
                               Runnable queuedRun) {
        if (speedRunning) {
            if (kind.equals(speedRunningKind) || queuedRun == null) {
                speedCancelled.set(true);
                PayloadClient.cancelSpeedTest();
            } else {
                speedQueue.add(queuedRun);
                if (result != null) {
                    result.setText(getString(
                            R.string.speed_queued,
                            speedQueue.size()));
                }
                logAction("speed", "teste " + kind
                        + " entrou na fila (posicao "
                        + speedQueue.size() + ")");
            }
            return false;
        }
        speedRunning = true;
        speedRunningKind = kind;
        speedCancelled.set(false);
        return true;
    }

    private void endSpeed() {
        speedRunning = false;
        speedPs4Running = false;
        speedRunningKind = "";
        final Runnable next = speedQueue.poll();
        if (next != null) {
            runOnUiThread(new Runnable() {
                @Override public void run() { next.run(); }
            });
        }
    }

    private String speedProgressText(long bytes) {
        return getString(R.string.speed_running,
                getString(R.string.speed_progress_mb,
                        String.format(Locale.US, "%.1f",
                                bytes / 1048576.0),
                        String.valueOf(SPEED_MAX_BYTES / 1048576)));
    }

    /** Internet do celular: mesmo servidor público, só no toque. */
    private void runPhoneSpeed() {
        if (!beginSpeed(speedPhoneResult, "phone", new Runnable() {
            @Override public void run() { runPhoneSpeed(); }
        })) return;
        final String[] target = parseSpeedUrl();
        if (target == null) {
            endSpeed();
            speedPhoneResult.setText(getString(R.string.speed_bad_url));
            return;
        }
        speedUi(speedPhoneResult, speedPhoneProgress, speedPhoneBtn,
                speedProgressText(0), 0, true);
        new Thread(new Runnable() {
            @Override public void run() {
                String out;
                try {
                    long latency = phoneLatency(target);
                    long[] dl = phoneDownload(target);
                    out = speedCancelled.get()
                            ? getString(R.string.speed_cancelled)
                            : getString(R.string.speed_result,
                                    formatSpeed(dl[0], dl[1]),
                                    getString(R.string.speed_latency_value,
                                            (int) latency, 3));
                } catch (Exception e) {
                    ErrorLog.record(MainActivity.this, "speed-phone",
                            shortError(e));
                    out = getString(R.string.speed_error, shortError(e));
                }
                endSpeed();
                speedUi(speedPhoneResult, speedPhoneProgress,
                        speedPhoneBtn, out, 100, false);
            }
        }).start();
    }

    private java.net.HttpURLConnection openSpeedConnection(
            String[] target, String range) throws Exception {
        java.net.URL url = new java.net.URL("http://" + target[0]
                + ("80".equals(target[1]) ? "" : ":" + target[1])
                + target[2]);
        java.net.HttpURLConnection conn =
                (java.net.HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent",
                "HEN-Companion-SpeedTest");
        if (range != null) conn.setRequestProperty("Range", range);
        return conn;
    }

    private long phoneLatency(String[] target) throws Exception {
        long total = 0;
        int ok = 0;
        for (int i = 0; i < 3 && !speedCancelled.get(); i++) {
            long t0 = System.currentTimeMillis();
            java.net.HttpURLConnection conn =
                    openSpeedConnection(target, "bytes=0-0");
            try {
                conn.getResponseCode();
                total += System.currentTimeMillis() - t0;
                ok++;
            } finally {
                conn.disconnect();
            }
        }
        return ok > 0 ? total / ok : -1;
    }

    private long[] phoneDownload(String[] target) throws Exception {
        java.net.HttpURLConnection conn = openSpeedConnection(target,
                "bytes=0-" + (SPEED_MAX_BYTES - 1));
        long bytes = 0;
        long start = System.currentTimeMillis();
        try {
            int code = conn.getResponseCode();
            if (code != 200 && code != 206) {
                throw new java.io.IOException("HTTP " + code);
            }
            InputStream in = conn.getInputStream();
            byte[] buf = new byte[65536];
            int n;
            start = System.currentTimeMillis();
            while (bytes < SPEED_MAX_BYTES && !speedCancelled.get()
                    && System.currentTimeMillis() - start
                            < SPEED_TIMEOUT_MS
                    && (n = in.read(buf)) != -1) {
                bytes += n;
                final long b = bytes;
                speedUi(speedPhoneResult, speedPhoneProgress,
                        speedPhoneBtn, speedProgressText(b),
                        (int) (b * 100 / SPEED_MAX_BYTES), true);
            }
        } finally {
            conn.disconnect();
        }
        return new long[]{Math.min(bytes, SPEED_MAX_BYTES),
                Math.max(1, System.currentTimeMillis() - start)};
    }

    /** Rede local celular ↔ PS4: latência FTP, download limitado
     *  de um arquivo conhecido e upload temporário apagado. */
    private void runLocalSpeed() {
        if (!beginSpeed(speedLocalResult, "local", new Runnable() {
            @Override public void run() { runLocalSpeed(); }
        })) return;
        if (!connected || ip().isEmpty()) {
            endSpeed();
            speedLocalResult.setText(
                    getString(R.string.speed_need_connect));
            return;
        }
        speedUi(speedLocalResult, speedLocalProgress, speedLocalBtn,
                speedProgressText(0), 0, true);
        new Thread(new Runnable() {
            @Override public void run() {
                String out;
                try {
                    long latency = localLatency();
                    long[] dl = localDownload();
                    long[] ul = speedCancelled.get()
                            ? new long[]{0, 1} : localUpload();
                    out = speedCancelled.get()
                            ? getString(R.string.speed_cancelled)
                            : getString(R.string.speed_result_local,
                                    formatSpeed(dl[0], dl[1]),
                                    formatSpeed(ul[0], ul[1]),
                                    getString(R.string.speed_latency_value,
                                            (int) latency, 3));
                } catch (Exception e) {
                    ErrorLog.record(MainActivity.this, "speed-local",
                            shortError(e));
                    out = getString(R.string.speed_error, shortError(e));
                }
                endSpeed();
                speedUi(speedLocalResult, speedLocalProgress,
                        speedLocalBtn, out, 100, false);
            }
        }).start();
    }

    private long localLatency() throws Exception {
        long total = 0;
        int ok = 0;
        for (int i = 0; i < 3 && !speedCancelled.get(); i++) {
            FtpClient ftp = new FtpClient(this, ip(), 2121);
            try {
                ftp.connect();
                total += Math.max(0, ftp.getConnectMs());
                ok++;
            } finally {
                ftp.close();
            }
        }
        return ok > 0 ? total / ok : -1;
    }

    private long[] localDownload() throws Exception {
        String path = "/system_data/priv/mms/app.db";
        long best = 0;
        for (GameTitle g : allGames) {
            if (g.sizeBytes > best) {
                best = g.sizeBytes;
                path = "/user/app/" + g.id + "/app.pkg";
            }
        }
        FtpClient ftp = new FtpClient(this, ip(), 2121);
        ftp.connect();
        long start = System.currentTimeMillis();
        long bytes = ftp.downloadLimited(path, SPEED_MAX_BYTES,
                new FtpClient.ProgressListener() {
                    @Override public void onProgress(long sent,
                            long total) {
                        speedUi(speedLocalResult, speedLocalProgress,
                                speedLocalBtn, speedProgressText(sent),
                                (int) (sent * 100 / SPEED_MAX_BYTES),
                                true);
                    }
                }, speedCancelled);
        return new long[]{bytes,
                Math.max(1, System.currentTimeMillis() - start)};
    }

    private long[] localUpload() throws Exception {
        final long total = 4L * 1024 * 1024;
        final String remote = "/data/pkg/hen-companion-speedtest.tmp";
        FtpClient ftp = new FtpClient(this, ip(), 2121);
        try {
            ftp.connect();
            InputStream zeros = new InputStream() {
                private long left = total;
                @Override public int read() {
                    if (left <= 0 || speedCancelled.get()) return -1;
                    left--;
                    return 0;
                }
                @Override public int read(byte[] b, int off, int len) {
                    if (left <= 0 || speedCancelled.get()) return -1;
                    int n = (int) Math.min(len, left);
                    java.util.Arrays.fill(b, off, off + n, (byte) 0);
                    left -= n;
                    return n;
                }
            };
            long start = System.currentTimeMillis();
            ftp.upload(remote, zeros, total,
                    new FtpClient.ProgressListener() {
                        @Override public void onProgress(long sent,
                                long t) {
                            speedUi(speedLocalResult,
                                    speedLocalProgress, speedLocalBtn,
                                    speedProgressText(sent),
                                    (int) (sent * 100 / total), true);
                        }
                    });
            long elapsed = Math.max(1,
                    System.currentTimeMillis() - start);
            return new long[]{speedCancelled.get() ? 0 : total,
                    elapsed};
        } finally {
            // Limpeza sempre: o arquivo temporário não fica no PS4.
            try { ftp.deleteFile(remote); } catch (Exception ignored) {}
            ftp.close();
        }
    }

    /** Internet do PS4: o payload baixa do servidor mostrado. */
    private void runPs4Speed() {
        if (!beginSpeed(speedPs4Result, "ps4", new Runnable() {
            @Override public void run() { runPs4Speed(); }
        })) return;
        if (!connected || ip().isEmpty()) {
            endSpeed();
            speedPs4Result.setText(
                    getString(R.string.speed_need_connect));
            return;
        }
        if (!payloadActive || !payloadEnabled()) {
            endSpeed();
            speedPs4Result.setText(
                    getString(R.string.speed_need_payload));
            return;
        }
        final String[] target = parseSpeedUrl();
        if (target == null || !"80".equals(target[1])) {
            endSpeed();
            speedPs4Result.setText(getString(R.string.speed_bad_url));
            return;
        }
        speedPs4Running = true;
        speedUi(speedPs4Result, speedPs4Progress, speedPs4Btn,
                speedProgressText(0), 0, true);
        new Thread(new Runnable() {
            @Override public void run() {
                PayloadClient.SpeedResult r = PayloadClient.speedTest(
                        ip(), target[0], 80, target[2],
                        SPEED_MAX_BYTES, SPEED_TIMEOUT_MS,
                        new PayloadClient.SpeedListener() {
                            @Override public void onProgress(long bytes,
                                    long elapsedMs) {
                                speedUi(speedPs4Result,
                                        speedPs4Progress, speedPs4Btn,
                                        speedProgressText(bytes),
                                        (int) (bytes * 100
                                                / SPEED_MAX_BYTES),
                                        true);
                            }
                        });
                String out;
                if ("cancelled".equals(r.error)
                        || speedCancelled.get()) {
                    out = getString(R.string.speed_cancelled);
                } else if (!r.error.isEmpty()) {
                    ErrorLog.record(MainActivity.this, "speed-ps4",
                            r.error);
                    out = getString(R.string.speed_error, r.error);
                } else {
                    out = getString(R.string.speed_result,
                            formatSpeed(r.bytes, r.elapsedMs),
                            getString(R.string.speed_latency_value,
                                    (int) r.latencyMs, 1));
                }
                endSpeed();
                speedUi(speedPs4Result, speedPs4Progress, speedPs4Btn,
                        out, 100, false);
            }
        }).start();
    }

    // ------------------------------------------------ Payload / monitoramento

    private TextView payloadStatusView;
    private TextView payloadSystemStatusView;
    private Button payloadToggleBtn;
    private Button payloadResendBtn;
    private Button payloadResendBtnHome;
    private TextView payloadTempView;
    private LinearLayout tempCpuCard, tempSocCard;
    private TextView tempCpuValueView, tempSocValueView;
    private TextView tempCpuBandView, tempSocBandView;
    private TextView tempFanView;
    private TextView payloadPlayView;
    private TextView payloadDiagView;
    // Consentimento vinculado a ESTA versao do payload. Aceite de
    // versao anterior (inclusive da v0.11, quando nao havia binario
    // real no app) NAO vale: a chave antiga "payload_consent" e
    // ignorada de proposito. Subiu a versao do payload, pede de novo.
    private static final String PAYLOAD_CONSENT_VERSION = "payload-0.5.4";
    private final android.os.Handler payloadHandler =
            new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean payloadPolling = false;
    private boolean payloadActive = false;
    private boolean payloadProbed = false;
    private long payloadFreeBytes = -1;
    private String payloadRespondingVersion = "";
    private String monitoredTitleId = "";
    private String monitoredTitleName = "";
    private long monitoredSinceMs = 0;

    private boolean payloadAssetPresent() {
        try {
            String[] assets = getAssets().list("");
            if (assets != null) {
                for (String a : assets) {
                    if (PayloadClient.ASSET_NAME.equals(a)) return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    /**
     * Payload desligado pelo usuário NESTA versão: recusou o aviso
     * atual ou desligou em Sistema. Recusa antiga também é
     * respeitada (não perguntar de novo); só Sistema → Payload,
     * passando pelo aviso completo, reativa.
     */
    private boolean payloadOff() {
        if (PAYLOAD_CONSENT_VERSION.equals(
                prefs.getString("payload_declined_version", ""))) {
            return true;
        }
        // Recusa legada (versões sem binário): respeitar, não
        // transformar em pergunta nova a cada conexão.
        if (!payloadHasCurrentConsent()
                && prefs.getBoolean("payload_declined", false)) {
            return true;
        }
        return false;
    }

    /** Consentimento explícito para ESTA versão do payload. */
    /** Versão esperada do payload embutido nesta versão do app. */
    private static final String PAYLOAD_EXPECTED_VERSION = "0.5.4";

    private boolean payloadHasCurrentConsent() {
        return PAYLOAD_CONSENT_VERSION.equals(
                prefs.getString("payload_consent_version", ""));
    }

    /**
     * Só envia/sonda com consentimento da versão atual + chave
     * ligada. Padrão: DESLIGADO. A chave legada "payload_consent"
     * (aceite da v0.11, sem binário real) é ignorada — aceitar
     * "um dia" não é aceitar o payload real.
     */
    private boolean payloadEnabled() {
        return payloadHasCurrentConsent()
                && prefs.getBoolean("payload_auto", false)
                && !payloadOff();
    }

    private void acceptPayload() {
        logAction("payload", "consentimento aceito ("
                + PAYLOAD_CONSENT_VERSION + ")");
        prefs.edit()
                .putString("payload_consent_version",
                        PAYLOAD_CONSENT_VERSION)
                .putLong("payload_consent_at",
                        System.currentTimeMillis())
                .putBoolean("payload_auto", true)
                .putBoolean("payload_declined", false)
                .remove("payload_declined_version")
                .remove("payload_consent")
                .apply();
    }

    private void declinePayload() {
        logAction("payload", "consentimento recusado ("
                + PAYLOAD_CONSENT_VERSION + ")");
        prefs.edit()
                .putString("payload_declined_version",
                        PAYLOAD_CONSENT_VERSION)
                .putLong("payload_declined_at",
                        System.currentTimeMillis())
                .putBoolean("payload_auto", false)
                .putBoolean("payload_declined", true)
                .remove("payload_consent_version")
                .remove("payload_consent")
                .apply();
    }

    private String payloadDiagnosticText() {
        java.text.SimpleDateFormat fmt =
                new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm",
                        java.util.Locale.getDefault());
        long consentAt = prefs.getLong("payload_consent_at", 0);
        long sentAt = prefs.getLong("payload_last_sent_at", 0);
        String consent = payloadHasCurrentConsent()
                ? PAYLOAD_CONSENT_VERSION + (consentAt > 0
                        ? " · " + fmt.format(new java.util.Date(consentAt))
                        : "")
                : getString(R.string.payload_diag_none);
        String sent = sentAt > 0
                ? prefs.getString("payload_last_sent_version", "?")
                        + " · " + fmt.format(new java.util.Date(sentAt))
                        + " · " + prefs.getString(
                                "payload_last_send_result", "")
                : getString(R.string.payload_diag_never);
        boolean legacy = prefs.getBoolean("payload_consent", false);
        return getString(R.string.payload_diag_text, consent, sent,
                legacy ? getString(R.string.payload_diag_legacy_yes)
                        : getString(R.string.payload_diag_legacy_no))
                + "\n" + getString(R.string.payload_diag_versions,
                        payloadRespondingVersion.isEmpty()
                                ? getString(R.string.payload_diag_none)
                                : "v" + payloadRespondingVersion,
                        "v" + PAYLOAD_EXPECTED_VERSION);
    }

    private void refreshPayloadDiag() {
        if (payloadDiagView != null) {
            payloadDiagView.setText(payloadDiagnosticText());
        }
    }

    /**
     * Status honesto do payload na Home e em Sistema, um só lugar:
     * desativado por você / não vem nesta versão / respondendo /
     * ainda não verificado. "Não respondeu" quem afirma é o probe
     * (applyPayloadStatus), nunca um chute.
     */
    private void refreshPayloadStatusUi() {
        String msg;
        int color = MUTED;
        if (payloadOff()) {
            msg = getString(R.string.payload_status_disabled);
        } else if (!payloadAssetPresent()) {
            msg = getString(R.string.payload_status_no_asset);
        } else if (!payloadHasCurrentConsent()) {
            msg = getString(R.string.payload_status_no_consent);
        } else if (payloadSending.get()) {
            msg = getString(R.string.payload_status_verifying);
        } else if (payloadActive) {
            msg = getString(R.string.payload_status_active,
                    "v" + PAYLOAD_EXPECTED_VERSION);
            color = GREEN;
        } else if (!payloadRespondingVersion.isEmpty()
                && !PAYLOAD_EXPECTED_VERSION.equals(
                        payloadRespondingVersion)) {
            msg = getString(R.string.payload_old_version,
                    payloadRespondingVersion);
            color = RED;
        } else if (payloadVerifying) {
            msg = getString(R.string.payload_status_verifying);
        } else if (payloadProbed) {
            msg = getString(R.string.payload_status_absent,
                    PayloadClient.PAYLOAD_PORT);
        } else {
            msg = getString(R.string.payload_status_verifying);
        }
        if (payloadStatusView != null) {
            payloadStatusView.setTextColor(color);
            payloadStatusView.setText(msg);
        }
        if (payloadSystemStatusView != null) {
            payloadSystemStatusView.setTextColor(color);
            payloadSystemStatusView.setText(msg);
        }
        if (payloadStatusView2 != null) {
            payloadStatusView2.setTextColor(color);
            payloadStatusView2.setText(msg);
        }
        if (payloadToggleBtn != null) {
            payloadToggleBtn.setText(getString(payloadEnabled()
                    ? R.string.payload_auto_on
                    : R.string.payload_auto_off));
        }
        // Reenviar aparece sempre que permitido, conectado e o
        // payload atual nao esta confirmado ativo.
        boolean showResend = payloadEnabled() && connected
                && payloadAssetPresent();
        if (payloadResendBtn != null) {
            payloadResendBtn.setVisibility(
                    showResend ? View.VISIBLE : View.GONE);
            payloadResendBtn.setEnabled(!payloadSending.get());
            payloadResendBtn.setText(getString(
                    payloadSending.get()
                            ? R.string.payload_resending
                            : R.string.payload_resend));
        }
        if (payloadResendBtnHome != null) {
            payloadResendBtnHome.setVisibility(
                    showResend ? View.VISIBLE : View.GONE);
            payloadResendBtnHome.setEnabled(!payloadSending.get());
            payloadResendBtnHome.setText(getString(
                    payloadSending.get()
                            ? R.string.payload_resending
                            : R.string.payload_resend));
        }
        if (!payloadActive) {
            updateTemperatureUi(-1, -1, false);
        }
        refreshPayloadDiag();
    }

    /**
     * Chamado a cada conexão FTP bem-sucedida. Primeira vez sem
     * consentimento salvo: aviso muito claro, em linguagem simples,
     * do que o payload é, para que serve, dos riscos honestos e de
     * que é opcional — "Ativar payload" ou "Não, só o app".
     * Recusar salva a recusa: nunca envia, nunca pergunta de novo,
     * resto do app igual. Sem o asset nesta versão, não pergunta
     * nada (não há o que enviar) e o status diz isso.
     */
    /** Verificacao automatica do payload (com consentimento da
     *  versao atual): ao abrir o app, conectar e entrar em
     *  Home/Mais/Sistema. Sem consentimento nao sonda nada —
     *  o status diz que falta aceitar, nunca "nao verificado"
     *  esperando toque. */
    /** Botao rapido: consentimento dado mas payload nao subiu
     *  (caso real do Pedro: permitido, nao ativo, teve que
     *  ativar/desativar na mao). Reenvia com estado visivel
     *  e log; sem consentimento, abre o aviso completo. */
    private void confirmDeactivatePayload() {
        themedDialog(getString(R.string.payload_deactivate),
                text(getString(R.string.payload_deactivate_confirm),
                        14, TEXT, false),
                new String[]{getString(R.string.files_cancel),
                        getString(R.string.payload_deactivate)},
                new Runnable[]{null, new Runnable() {
                    @Override public void run() {
                        declinePayload();
                        payloadActive = false;
                        payloadPolling = false;
                        payloadHandler.removeCallbacks(
                                payloadPollRunnable);
                        finishMonitoredSession();
                        refreshPayloadStatusUi();
                        logAction("payload",
                                "desativado pelo usuario (confirmado)");
                    }
                }});
    }

    private void confirmResendPayload() {
        themedDialog(getString(R.string.payload_resend),
                text(getString(R.string.payload_resend_confirm),
                        14, TEXT, false),
                new String[]{getString(R.string.files_cancel),
                        getString(R.string.payload_resend)},
                new Runnable[]{null, new Runnable() {
                    @Override public void run() { resendPayload(); }
                }});
    }

    private void resendPayload() {
        if (!payloadHasCurrentConsent() || payloadOff()) {
            showPayloadConsentDialog();
            return;
        }
        if (!connected || ip().isEmpty()) {
            toast(getString(R.string.launch_not_connected));
            return;
        }
        if (payloadSending.get()) {
            toast(getString(R.string.payload_resending));
            return;
        }
        payloadForceResend = payloadActive;
        logAction("payload",
                "reenvio manual pedido (confirmado)");
        toast(getString(R.string.payload_resending));
        maybeSendPayloadThenPoll();
    }

    private void setPayloadResendEnabled(boolean enabled) {
        if (payloadResendBtn != null) {
            payloadResendBtn.setEnabled(enabled);
            payloadResendBtn.setText(getString(enabled
                    ? R.string.payload_resend
                    : R.string.payload_resending));
        }
        if (payloadResendBtnHome != null) {
            payloadResendBtnHome.setEnabled(enabled);
            payloadResendBtnHome.setText(getString(enabled
                    ? R.string.payload_resend
                    : R.string.payload_resending));
        }
    }

    private void verifyPayloadNow() {
        if (payloadOff() || !payloadAssetPresent()
                || !payloadHasCurrentConsent()
                || !payloadEnabled() || ip().isEmpty()
                || payloadVerifying) {
            refreshPayloadStatusUi();
            return;
        }
        payloadVerifying = true;
        refreshPayloadStatusUi();
        final String host = ip();
        safeExecute(executor, new Runnable() {
            @Override public void run() {
                final PayloadClient.Status status =
                        PayloadClient.probe(host);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        payloadVerifying = false;
                        if (status != null
                                && PAYLOAD_EXPECTED_VERSION.equals(
                                        status.version)) {
                            applyPayloadStatus(status);
                            refreshPayloadStatusUi();
                        } else if (payloadEnabled()
                                && connected) {
                            if (status != null) {
                                payloadRespondingVersion =
                                        status.version;
                            }
                            ensureUpdateGate(new Runnable() {
                                @Override public void run() {
                                    maybeSendPayloadThenPoll();
                                }
                            });
                        } else {
                            applyPayloadStatus(status);
                            refreshPayloadStatusUi();
                        }
                    }
                });
            }
        });
    }

    private void onConnectedPayload() {
        // Atualizacao primeiro: consentimento/envio automatico
        // so depois da decisao do gate.
        ensureUpdateGate(new Runnable() {
            @Override public void run() {
                onConnectedPayloadAfterUpdateGate();
            }
        });
    }

    private void onConnectedPayloadAfterUpdateGate() {
        if (payloadOff()) {
            refreshPayloadStatusUi();
            return;
        }
        if (!payloadAssetPresent()) {
            // Sem binário nesta versão: não pergunta, não sonda,
            // não envia. Consentimento antigo não muda isso.
            refreshPayloadStatusUi();
            return;
        }
        if (!payloadHasCurrentConsent()) {
            showPayloadConsentDialog();
            return;
        }
        if (payloadEnabled()) {
            maybeSendPayloadThenPoll();
        } else {
            refreshPayloadStatusUi();
        }
    }

    /**
     * Aviso completo e explícito, vinculado a esta versão do
     * payload. É o ÚNICO caminho para consentir: conexão automática
     * e botão em Sistema passam por aqui. Fechar sem tocar em
     * "Ativar" = nada enviado, nada sondado, pergunta de novo na
     * próxima conexão (não vira "sim" silencioso).
     */
    private void showPayloadConsentDialog() {
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(true);
        scroll.setScrollbarFadingEnabled(false);
        scroll.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420)));
        scroll.addView(text(getString(R.string.payload_first_msg),
                14, TEXT, false));
        themedDialog(getString(R.string.payload_first_title), scroll,
                new String[]{getString(R.string.payload_first_yes),
                        getString(R.string.payload_first_no)},
                new Runnable[]{new Runnable() {
                    @Override public void run() {
                        acceptPayload();
                        refreshPayloadStatusUi();
                        if (connected && !ip().isEmpty()) {
                            maybeSendPayloadThenPoll();
                        }
                    }
                }, new Runnable() {
                    @Override public void run() {
                        declinePayload();
                        payloadActive = false;
                        payloadPolling = false;
                        payloadHandler.removeCallbacks(
                                payloadPollRunnable);
                        refreshPayloadStatusUi();
                    }
                }});
    }

    /**
     * Envio simples do payload (comportamento v0.18): sonda
     * antes de enviar. Versao esperada respondendo = nada a
     * fazer. Versao antiga respondendo = tenta QUIT uma vez e
     * espera curto; se nao liberar, NAO envia por cima e a tela
     * orienta reiniciar o console (payload vive na memoria).
     * Ninguem respondendo = envia uma vez ao BinLoader e
     * confirma por probe; timeout no envio nao e veredito se
     * o payload responder depois. Sem confirmacao, o estado
     * fica honesto e o botao Reenviar continua disponivel.
     */
    private void maybeSendPayloadThenPoll() {
        if (!payloadEnabled()) {
            refreshPayloadStatusUi();
            return;
        }
        if (!payloadForceResend && payloadActive
                && System.currentTimeMillis()
                - lastPayloadOkMs < 60000) {
            // Ja confirmado ha pouco: reconexao rapida nao
            // re-sonda/reenvia nem loga "reenvio" a toa.
            startPayloadPolling();
            return;
        }
        if (!payloadSending.compareAndSet(false, true)) {
            return; // envio ja em andamento: nao duplicar
        }
        refreshPayloadStatusUi();
        final String host = ip();
        if (!safeExecute(executor, new Runnable() {
            @Override public void run() {
                PayloadClient.Status confirmed = null;
                try {
                    confirmed = sendPayloadOnce(host);
                } catch (Exception e) {
                    ErrorLog.record(MainActivity.this,
                            "payload", shortError(e));
                    logAction("payload", "envio falhou: "
                            + shortError(e));
                } finally {
                    payloadSending.set(false);
                }
                final PayloadClient.Status fConfirmed = confirmed;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (fConfirmed != null) {
                            applyPayloadStatus(fConfirmed);
                            logAction("payload",
                                    "reenvio confirmado:"
                                            + " payload ativo");
                        } else {
                            payloadActive = false;
                            payloadProbed = true;
                            logAction("payload",
                                    "reenvio sem confirmacao ainda");
                        }
                        refreshPayloadStatusUi();
                        startPayloadPolling();
                    }
                });
            }
        }, "payload")) {
            payloadSending.set(false);
        }
    }

    private void recordPayloadSend(String result) {
        prefs.edit()
                .putLong("payload_last_sent_at",
                        System.currentTimeMillis())
                .putString("payload_last_sent_version",
                        PAYLOAD_CONSENT_VERSION)
                .putString("payload_last_send_result", result)
                .apply();
    }

    /** Sonda, fecha antigo se der, envia uma vez e confirma.
     *  Roda fora da UI. Null = nao confirmado. */
    private PayloadClient.Status sendPayloadOnce(String host) {
        PayloadClient.Status status = PayloadClient.probe(host);
        if (status != null) {
            payloadRespondingVersion = status.version;
            if (PAYLOAD_EXPECTED_VERSION.equals(status.version)
                    && !payloadForceResend) {
                return status;
            }
            if (PAYLOAD_EXPECTED_VERSION.equals(status.version)
                    && payloadForceResend) {
                logAction("payload", "reenvio forcado: QUIT na v"
                        + status.version + " antes de reenviar");
                PayloadClient.quit(host);
                boolean freedForce = false;
                for (int i = 0; i < 5; i++) {
                    sleepQuiet(700);
                    if (PayloadClient.probe(host) == null) {
                        freedForce = true; break;
                    }
                }
                payloadForceResend = false;
                if (!freedForce) {
                    logAction("payload", "payload nao liberou apos"
                            + " QUIT; nada enviado por cima");
                    return status;
                }
                payloadRespondingVersion = "";
                // cai para o envio abaixo
            } else {
            // Versao antiga: QUIT uma vez, espera curta. Se
            // continuar respondendo, nao envia por cima; a
            // tela mostra a versao antiga e orienta reiniciar.
            logAction("payload", "v" + status.version
                    + " respondendo; QUIT antes de enviar v"
                    + PAYLOAD_EXPECTED_VERSION);
            PayloadClient.quit(host);
            boolean freed = false;
            for (int i = 0; i < 5; i++) {
                sleepQuiet(700);
                PayloadClient.Status st =
                        PayloadClient.probe(host);
                if (st == null) { freed = true; break; }
                payloadRespondingVersion = st.version;
            }
            if (!freed) {
                logAction("payload", "v"
                        + payloadRespondingVersion
                        + " continua respondendo apos QUIT;"
                        + " nada enviado por cima");
                return null;
            }
            payloadRespondingVersion = "";
            }
        }
        payloadForceResend = false;
        if (!payloadAssetPresent()) {
            logAction("payload", "asset ausente nesta versao,"
                    + " nada enviado");
            return null;
        }
        boolean sendError = false;
        InputStream in = null;
        try {
            in = getAssets().open(PayloadClient.ASSET_NAME);
            PayloadClient.sendToBinLoader(host, in);
        } catch (Exception e) {
            // Timeout no envio nao e veredito: confirma por
            // probe antes de registrar erro.
            sendError = true;
            logAction("payload", "envio com erro ("
                    + shortError(e) + "), confirmando por probe");
        } finally {
            try {
                if (in != null) in.close();
            } catch (Exception ignored) {}
        }
        for (int i = 0; i < 15; i++) {
            sleepQuiet(700);
            PayloadClient.Status st = PayloadClient.probe(host);
            if (st != null) {
                payloadRespondingVersion = st.version;
                if (PAYLOAD_EXPECTED_VERSION.equals(st.version)) {
                    recordPayloadSend(sendError
                            ? "sent (timeout no envio,"
                                    + " payload respondeu)"
                            : "sent");
                    logAction("payload", "v" + st.version
                            + " respondendo apos envio");
                    return st;
                }
            }
        }
        recordPayloadSend("sent (sem confirmacao)");
        return null;
    }

    private void startPayloadPolling() {
        if (payloadPolling) return;
        payloadPolling = true;
        payloadHandler.post(payloadPollRunnable);
    }

    private final Runnable payloadPollRunnable = new Runnable() {
        @Override public void run() {
            if (!connected || ip().isEmpty() || !payloadEnabled()) {
                payloadPolling = false;
                return;
            }
            if (speedPs4Running) {
                // Payload ocupado no teste de velocidade: nao
                // sondar (a resposta so viria no fim e o timeout
                // fingiria payload morto).
                payloadHandler.postDelayed(this, 5000);
                return;
            }
            safeExecute(executor, new Runnable() {
                @Override public void run() {
                    final PayloadClient.Status status =
                            PayloadClient.probe(ip());
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            applyPayloadStatus(status);
                        }
                    });
                }
            }, "payload");
            payloadHandler.postDelayed(this, 5000);
        }
    };

    /** Card de um sensor: rótulo, valor grande, faixa. */
    private LinearLayout sensorCard(String label) {
        LinearLayout card = column();
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(GLASS);
        bg.setCornerRadius(dp(CARD_RADIUS));
        bg.setStroke(dp(1), GLASS_BORDER);
        card.setBackground(bg);
        if (!themePs4) card.setElevation(dp(6));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView lab = text(label, 12, MUTED, true);
        lab.setLetterSpacing(0.14f);
        card.addView(lab);
        TextView value = text("—", 32, TEXT, true);
        value.setPadding(0, dp(4), 0, 0);
        value.setIncludeFontPadding(false);
        card.addView(value);
        TextView band = text(getString(R.string.temp_band_unavailable),
                12, MUTED, true);
        band.setPadding(0, dp(6), 0, 0);
        card.addView(band);
        return card;
    }

    /**
     * Faixa de cor da temperatura (critério documentado, igual
     * nos 3 temas — só o card/borda seguem o tema):
     *   frio   < 55 °C  (repouso/menu)
     *   morno  55–74 °C (jogando, faixa normal do PS4)
     *   quente >= 75 °C (atenção: ventilação/limpeza)
     */
    private int tempBandColor(int tempC) {
        if (tempC < 0) return MUTED;
        if (tempC < 55) return Color.parseColor("#38BDF8");
        if (tempC < 75) return Color.parseColor("#F59E0B");
        return Color.parseColor("#EF4444");
    }

    private String tempBandLabel(int tempC) {
        if (tempC < 0) return getString(R.string.temp_band_unavailable);
        if (tempC < 55) return getString(R.string.temp_band_cool,
                    TempUnit.format(this, 55));
        if (tempC < 75) return getString(R.string.temp_band_warm);
        return getString(R.string.temp_band_hot);
    }

    private void paintSensorCard(LinearLayout card, TextView value,
                                 TextView band, int tempC) {
        if (card == null || value == null || band == null) return;
        int color = tempBandColor(tempC);
        value.setText(tempC >= 0
                ? TempUnit.format(this, tempC) : "\u2014");
        value.setTextColor(tempC >= 0 ? color : MUTED);
        band.setText(tempBandLabel(tempC));
        band.setTextColor(color);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(GLASS);
        bg.setCornerRadius(dp(CARD_RADIUS));
        bg.setStroke(dp(tempC >= 0 ? 2 : 1),
                tempC >= 0 ? color : GLASS_BORDER);
        card.setBackground(bg);
    }

    private void updateTemperatureUi(int cpuC, int socC,
                                     boolean active) {
        if (connected) {
            prefs.edit().putLong("main_connected_ms",
                    System.currentTimeMillis())
                    .putInt("main_temp_c",
                            Math.max(cpuC, socC)).apply();
        }
        refreshFtpQueueView();
        if (homeTempView != null) {
            if (active && (cpuC >= 0 || socC >= 0)) {
                int hot = Math.max(cpuC, socC);
                homeTempView.setText(getString(
                        R.string.home_temp_value,
                        cpuC >= 0 ? TempUnit.format(this, cpuC)
                                : "\u2014",
                        socC >= 0 ? TempUnit.format(this, socC)
                                : "\u2014",
                        tempBandLabel(hot)));
                homeTempView.setTextColor(tempBandColor(hot));
            } else {
                homeTempView.setText(getString(
                        R.string.home_temp_none));
                homeTempView.setTextColor(MUTED);
            }
        }
        if (active && Math.max(cpuC, socC) > 0
                && System.currentTimeMillis()
                        - tempHistoryLastMs > 10000) {
            tempHistoryLastMs = System.currentTimeMillis();
            tempHistory.add(Math.max(cpuC, socC));
            while (tempHistory.size() > 120) {
                tempHistory.remove(0);
            }
            if (tempGraphView != null) tempGraphView.invalidate();
        }
        checkOverheat(cpuC, socC, active);
        paintSensorCard(tempCpuCard, tempCpuValueView,
                tempCpuBandView, active ? cpuC : -1);
        paintSensorCard(tempSocCard, tempSocValueView,
                tempSocBandView, active ? socC : -1);
        if (payloadTempView != null) {
            if (!active) {
                payloadTempView.setVisibility(View.VISIBLE);
                payloadTempView.setText(
                        getString(R.string.temp_unavailable));
            } else if (cpuC < 0 && socC < 0) {
                payloadTempView.setVisibility(View.VISIBLE);
                payloadTempView.setText(
                        getString(R.string.temp_unavailable_fw));
            } else {
                payloadTempView.setVisibility(View.GONE);
                payloadTempView.setText("");
            }
        }
    }

    /** Superaquecimento: notifica SO ao cruzar o limiar
     *  (configuravel, padrao 75 C), com cooldown de 30 min e
     *  preferencia para desligar — console naturalmente quente
     *  nao vira spam. Rearma quando esfria 3 C abaixo. */
    private void checkOverheat(int cpuC, int socC, boolean active) {
        if (!active) return;
        int hot = Math.max(cpuC, socC);
        if (hot < 0) return;
        int threshold = prefs.getInt("overheat_threshold_c", 75);
        if (hot < threshold - 3) {
            overheatWasHot = false;
            // Esfriou: notificacao de temperatura sai sozinha.
            try {
                android.app.NotificationManager nm =
                        (android.app.NotificationManager)
                        getSystemService(NOTIFICATION_SERVICE);
                if (nm != null) nm.cancel(4305);
            } catch (Exception ignored) {}
            return;
        }
        if (hot < threshold || overheatWasHot) return;
        // Desligado nas Configuracoes: nao dispara E nao
        // consome o cruzamento — religar com o console ainda
        // quente dispara no proximo monitoramento.
        if (!prefs.getBoolean("notify_overheat", true)) return;
        long last = prefs.getLong("overheat_last_notify_ms", 0);
        long now = System.currentTimeMillis();
        // Cooldown tambem nao consome: continua quente quando
        // o cooldown acabar, dispara entao.
        if (now - last < 30L * 60 * 1000) return;
        overheatWasHot = true;
        prefs.edit().putLong("overheat_last_notify_ms", now).apply();
        String body = getString(R.string.overheat_body,
                TempUnit.format(this, hot),
                TempUnit.format(this, threshold));
        notifyUser("notify_overheat",
                getString(R.string.overheat_title),
                body, 4305, null, true);
        logAction("overheat", getString(
                R.string.overheat_title) + " \u2014 " + body);
    }

    private void applyPayloadStatus(PayloadClient.Status status) {
        payloadProbed = true;
        if (payloadSending.get()) {
            // Troca em andamento manda no estado; polling nao
            // atropela com leitura do meio do caminho.
            refreshPayloadStatusUi();
            return;
        }
        if (payloadOff() || !payloadEnabled()) {
            payloadActive = false;
            payloadFreeBytes = -1;
            updateSystemDiskLine();
            finishMonitoredSession();
            refreshPayloadStatusUi();
            return;
        }
        payloadRespondingVersion = status == null
                ? "" : status.version;
        if (status != null && !PAYLOAD_EXPECTED_VERSION
                .equals(status.version)) {
            payloadActive = false;
            payloadFreeBytes = -1;
            updateSystemDiskLine();
            String oldMsg = getString(R.string.payload_old_version,
                    status.version);
            if (payloadStatusView != null) {
                payloadStatusView.setTextColor(MUTED);
                payloadStatusView.setText(oldMsg);
            }
            if (payloadSystemStatusView != null) {
                payloadSystemStatusView.setTextColor(MUTED);
                payloadSystemStatusView.setText(oldMsg);
            }
            updateNowPlayingCard();
            refreshPayloadStatusUi();
            return;
        }
        payloadActive = status != null;
        if (payloadActive) {
            lastPayloadOkMs = System.currentTimeMillis();
        }
        payloadFreeBytes = payloadActive ? status.freeBytes : -1;
        payloadFirmware = payloadActive ? status.firmware : "";
        if (payloadActive && !status.firmware.isEmpty()) {
            prefs.edit().putString("last_firmware",
                    status.firmware).apply();
        }
        payloadTempC = payloadActive ? status.tempC : -1;
        payloadSocTempC = payloadActive ? status.socTempC : -1;
        payloadDirectMemBytes = payloadActive
                ? status.directMemBytes : -1;
        payloadTotalBytes = payloadActive ? status.totalBytes : -1;
        // Modelo/uptime: leitura vazia/invalida de um poll nao
        // apaga a ultima boa (payload ativo com campo vazio nao
        // e "payload nao leu"). Modelo bom persiste p/ proxima
        // abertura; uptime fica so em memoria (envelhece).
        if (payloadActive) {
            if (status.uptimeSeconds >= 0) {
                payloadUptimeSeconds = status.uptimeSeconds;
            }
            String cleanModel = cleanConsoleModel(status.model);
            if (!cleanModel.isEmpty()) {
                payloadModel = cleanModel;
                prefs.edit().putString("last_model",
                        cleanModel).apply();
            } else if (payloadModel.isEmpty()) {
                payloadModel = prefs.getString("last_model", "");
            }
            if ((cleanModel.isEmpty()
                    || status.uptimeSeconds < 0)
                    && !payloadModelUptimeLogged) {
                payloadModelUptimeLogged = true;
                logAction("payload", "status sem modelo/uptime"
                        + " utilizavel (modelo cru="
                        + (status.model == null ? ""
                                : status.model)
                        + ", uptime=" + status.uptimeSeconds
                        + "); mantendo ultima leitura boa");
            }
        } else {
            payloadUptimeSeconds = -1;
            payloadModelUptimeLogged = false;
        }
        if (payloadActive && status.consoleName != null
                && plausibleConsoleName(status.consoleName)) {
            prefs.edit().putString("ps4_console_name",
                    status.consoleName.trim()).apply();
            refreshHenUi();
        }
        updateSystemDiskLine();
        String msg = payloadActive
                ? getString(R.string.payload_status_active,
                        status.version.isEmpty()
                                ? String.valueOf(PayloadClient.PAYLOAD_PORT)
                                : "v" + status.version)
                : getString(R.string.payload_status_absent,
                        PayloadClient.PAYLOAD_PORT);
        if (payloadStatusView != null) {
            payloadStatusView.setTextColor(payloadActive ? GREEN : MUTED);
            payloadStatusView.setText(msg);
        }
        if (payloadSystemStatusView != null) {
            payloadSystemStatusView.setTextColor(
                    payloadActive ? GREEN : MUTED);
            payloadSystemStatusView.setText(msg);
        }
        // Temperatura real nos cards ou "—" honesto; cooler sem
        // leitura confiável fica na linha discreta, sem número.
        updateTemperatureUi(payloadActive ? status.tempC : -1,
                payloadActive ? status.socTempC : -1, payloadActive);
        if (!payloadActive) {
            finishMonitoredSession();
            return;
        }
        // Perfil do payload: nome com espaço é exibição e vence o
        // FTP; token único é nome local/ID e NUNCA apaga a
        // exibição já lida do online.json/cache.
        if ((!status.userName.isEmpty() || !status.onlineId.isEmpty())
                && prefs.getString("manual_name", "").isEmpty()) {
            SharedPreferences.Editor ed = prefs.edit();
            if (status.userName.contains(" ")) {
                ed.putString("ps4_display_name", status.userName);
                ed.putString("ps4_profile_name", status.userName);
            } else if (!status.userName.isEmpty()) {
                ed.putString("ps4_local_name", status.userName);
                if (prefs.getString("ps4_display_name", "").isEmpty()) {
                    ed.putString("ps4_profile_name", status.userName);
                }
            }
            if (!status.onlineId.isEmpty()) {
                ed.putString("ps4_online_id", status.onlineId);
            }
            ed.apply();
            refreshProfileHeader();
        }
        String titleId = status.titleId == null ? "" : status.titleId;
        // Payload nem sempre manda o nome (às vezes manda o
        // próprio CUSA): resolve pela biblioteca.
        String resolvedName = titleId.isEmpty() ? ""
                : (status.titleName.isEmpty()
                        || status.titleName.trim()
                                .equalsIgnoreCase(titleId)
                        || status.titleName.trim().matches(
                                "[A-Z]{4}[0-9]{5}(_00)?"))
                        ? resolveTitleName(titleId)
                        : status.titleName;
        boolean newTitle = !titleId.isEmpty()
                && !titleId.equalsIgnoreCase(monitoredTitleId);
        // Sessão persistida: mesmo jogo após morte do processo
        // continua do início salvo; jogo trocado/fechado enquanto
        // o app estava morto fecha na última observação.
        long sessionElapsed = SessionTracker.observe(this,
                titleId, resolvedName);
        if (titleId.isEmpty()) {
            // Titulo fechou (jogo/app -> nada, ex. fechar RPI):
            // transicao normal, nunca crash; loga uma vez.
            if (!monitoredTitleId.isEmpty()) {
                logAction("payload", "titulo em primeiro plano "
                        + "fechou: " + monitoredTitleId);
            }
            monitoredTitleId = "";
            monitoredTitleName = "";
            monitoredSinceMs = 0;
            try { new PlaytimeNotifier(this).clear(); }
            catch (Exception ignored) {}
        } else {
            monitoredTitleId = titleId;
            monitoredTitleName = resolvedName;
            monitoredSinceMs = SessionTracker.currentStartMs(this);
            if (newTitle) {
                // Segundo plano ligado: a persistente do servico
                // ja mostra jogo/app + sessao + temperatura;
                // nao duplicar com a notificacao separada.
                if (prefs.getBoolean(
                        "keep_alive_background", false)) {
                    new PlaytimeNotifier(this).clear();
                } else {
                    long mins = sessionElapsed > 0
                            ? sessionElapsed / 60000 : 0;
                    new PlaytimeNotifier(this).showNowPlaying(
                            monitoredTitleName, mins + " min",
                            resolveTitleCover(titleId));
                }
            }
        }
        if (payloadPlayView != null) {
            PlaytimeStore store = new PlaytimeStore(this);
            payloadPlayView.setText(getString(
                    R.string.playtime_status_active,
                    store.sessionCount())
                    + "\n" + (monitoredTitleId.isEmpty()
                            ? getString(R.string.payload_no_game)
                            : getString(R.string.payload_now_playing,
                                    monitoredTitleName)));
        }
        updateNowPlayingCard();
        // Icone play/troca da biblioteca depende do jogo aberto.
        if (gameAdapter != null) gameAdapter.notifyDataSetChanged();
        refreshPayloadStatusUi();
        startBackgroundRefresh();
        saveSystemSnapshot();
    }

    /** Ultima leitura do sistema salva: relatorio nunca vem
     *  "toque em atualizar" se o payload ja leu dados. */
    private void saveSystemSnapshot() {
        if (!payloadActive) return;
        StringBuilder sb = new StringBuilder();
        sb.append("Payload: v").append(payloadRespondingVersion)
                .append(" (ativo)\n");
        if (!payloadFirmware.isEmpty()) {
            sb.append("Firmware: ")
                    .append(prettyFirmware(payloadFirmware))
                    .append('\n');
        }
        String console = consoleDisplayName();
        if (!console.isEmpty()) {
            sb.append("Console: ").append(console).append('\n');
        }
        if (payloadTempC >= 0 || payloadSocTempC >= 0) {
            sb.append("Temperatura: CPU ")
                    .append(payloadTempC >= 0
                            ? TempUnit.format(this, payloadTempC)
                            : "?")
                    .append(" \u00b7 SoC ")
                    .append(payloadSocTempC >= 0
                            ? TempUnit.format(this,
                                    payloadSocTempC)
                            : "?")
                    .append("\n");
        }
        if (payloadFreeBytes >= 0) {
            sb.append("Espaco livre: ").append(gb(payloadFreeBytes));
            if (payloadTotalBytes > 0) {
                sb.append(" de ").append(gb(payloadTotalBytes));
            }
            sb.append('\n');
        }
        if (payloadUptimeSeconds >= 0) {
            sb.append("Tempo ligado: ")
                    .append(formatUptime(payloadUptimeSeconds))
                    .append('\n');
        }
        if (!payloadModel.isEmpty()) {
            sb.append("Modelo: ").append(payloadModel).append('\n');
        }
        sb.append("Biblioteca: ")
                .append(prefs.getInt("library_count", 0))
                .append(" titulo(s)");
        prefs.edit().putString("system_snapshot",
                sb.toString()).apply();
    }

    /** Mantém o diagnóstico em sincronia com o payload, sem
     *  refazer as consultas FTP/RPI a cada poll. */
    private void updateSystemDiskLine() {
        updateDiagRows();
    }

    private String resolveTitleName(String titleId) {
        for (GameTitle g : allGames) {
            if (g.id.equals(titleId)) return g.name;
        }
        return titleId;
    }

    private Bitmap resolveTitleCover(String titleId) {
        for (GameTitle g : allGames) {
            if (g.id.equals(titleId)) return g.cover;
        }
        return loadLocalBitmap("covers/" + titleId + ".png");
    }

    /** Card "jogando agora" na Home; some sem jogo aberto. */
    private void updateNowPlayingCard() {
        if (nowPlayingCard == null) return;
        if (monitoredTitleId.isEmpty() || !payloadActive) {
            nowPlayingCard.setVisibility(View.GONE);
            return;
        }
        long mins = monitoredSinceMs > 0
                ? Math.max(0, (System.currentTimeMillis()
                        - monitoredSinceMs) / 60000) : 0;
        nowPlayingText.setText(getString(R.string.payload_now_playing,
                monitoredTitleName)
                + "\n" + getString(R.string.now_playing_elapsed, mins));
        Bitmap cover = resolveTitleCover(monitoredTitleId);
        if (cover != null) nowPlayingCover.setImageBitmap(cover);
        else nowPlayingCover.setImageBitmap(null);
        nowPlayingCard.setVisibility(View.VISIBLE);
    }

    private void finishMonitoredSession() {
        // Fecha a sessão persistida (grava no PlaytimeStore uma
        // única vez, até agora ou até a última observação se o
        // app ficou sem sondar).
        SessionTracker.close(this);
        monitoredTitleId = "";
        monitoredTitleName = "";
        monitoredSinceMs = 0;
        new PlaytimeNotifier(this).clear();
        updateNowPlayingCard();
    }


    /** Ícone de navegação desenhado em Canvas: linha fina, mesmo
     *  estilo nas 5 abas (casa, grade, troféu, baixar, engrenagem),
     *  sem emoji colorido destoando. Cor muda com a aba ativa. */
    private class NavIconView extends View {
        private final int kind;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        NavIconView(Context context, int kind) {
            super(context);
            this.kind = kind;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        void setColor(int color) {
            paint.setColor(color);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float u = Math.min(w, h) / 24f; // grade de desenho 24x24
            paint.setStrokeWidth(1.8f * u);
            Path path = new Path();
            switch (kind) {
                case 0: // casa
                    path.moveTo(4*u, 11*u); path.lineTo(12*u, 4*u);
                    path.lineTo(20*u, 11*u);
                    path.moveTo(6.5f*u, 9.5f*u); path.lineTo(6.5f*u, 20*u);
                    path.lineTo(17.5f*u, 20*u); path.lineTo(17.5f*u, 9.5f*u);
                    canvas.drawPath(path, paint);
                    break;
                case 1: // grade (biblioteca)
                    canvas.drawRoundRect(new RectF(4*u, 4*u, 10.5f*u, 10.5f*u), 1.5f*u, 1.5f*u, paint);
                    canvas.drawRoundRect(new RectF(13.5f*u, 4*u, 20*u, 10.5f*u), 1.5f*u, 1.5f*u, paint);
                    canvas.drawRoundRect(new RectF(4*u, 13.5f*u, 10.5f*u, 20*u), 1.5f*u, 1.5f*u, paint);
                    canvas.drawRoundRect(new RectF(13.5f*u, 13.5f*u, 20*u, 20*u), 1.5f*u, 1.5f*u, paint);
                    break;
                case 2: // troféu (taça de linha, sem emoji dourado)
                    path.moveTo(7*u, 4*u); path.lineTo(17*u, 4*u);
                    path.lineTo(17*u, 9*u);
                    path.cubicTo(17*u, 13*u, 14.8f*u, 15*u, 12*u, 15*u);
                    path.cubicTo(9.2f*u, 15*u, 7*u, 13*u, 7*u, 9*u);
                    path.close();
                    canvas.drawPath(path, paint);
                    path.reset();
                    path.moveTo(7*u, 6*u); path.cubicTo(4*u, 6*u, 4*u, 10.5f*u, 7.4f*u, 11*u);
                    path.moveTo(17*u, 6*u); path.cubicTo(20*u, 6*u, 20*u, 10.5f*u, 16.6f*u, 11*u);
                    path.moveTo(12*u, 15*u); path.lineTo(12*u, 18.5f*u);
                    path.moveTo(8*u, 20.5f*u); path.lineTo(16*u, 20.5f*u);
                    canvas.drawPath(path, paint);
                    break;
                case 3: // baixar (instalar)
                    path.moveTo(12*u, 4*u); path.lineTo(12*u, 15*u);
                    path.moveTo(6.5f*u, 10*u); path.lineTo(12*u, 15.5f*u);
                    path.lineTo(17.5f*u, 10*u);
                    path.moveTo(4.5f*u, 19.5f*u); path.lineTo(19.5f*u, 19.5f*u);
                    canvas.drawPath(path, paint);
                    break;
                case 5: // mais (tres pontos)
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(5*u, 12*u, 1.9f*u, paint);
                    canvas.drawCircle(12*u, 12*u, 1.9f*u, paint);
                    canvas.drawCircle(19*u, 12*u, 1.9f*u, paint);
                    paint.setStyle(Paint.Style.STROKE);
                    break;
                default: // engrenagem (sistema)
                    canvas.drawCircle(12*u, 12*u, 3.2f*u, paint);
                    for (int a = 0; a < 8; a++) {
                        double ang = Math.PI / 4 * a;
                        float x1 = (float) (12 + 5.6 * Math.cos(ang)) * u;
                        float y1 = (float) (12 + 5.6 * Math.sin(ang)) * u;
                        float x2 = (float) (12 + 8.2 * Math.cos(ang)) * u;
                        float y2 = (float) (12 + 8.2 * Math.sin(ang)) * u;
                        canvas.drawLine(x1, y1, x2, y2, paint);
                    }
                    break;
            }
        }
    }
}
