package dev.bedrockui.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.BiConsumer;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.w3c.dom.NodeList;

public final class ZStore extends Screen {
   private static Object API;
   private static List<ZStore.Item> localItems;
   private static long localAt;
   private final int[] localPage = new int[]{0};
   private static final Map<String, Object> pics = new ConcurrentHashMap<>();
   private static final ExecutorService FETCH = Executors.newFixedThreadPool(4, var0 -> {
      Thread thread = new Thread(var0, "Orevista store pictures");
      thread.setDaemon(true);
      return thread;
   });
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).followRedirects(Redirect.NORMAL).build();
   private static final Map<String, String> banners = new ConcurrentHashMap<>();
   private static final Map<String, String> bodies = new ConcurrentHashMap<>();
   private static int seq;
   private final Screen parent;
   private int W;
   private int H;
   private float ts;
   private int kind;
   private List<ZStore.Item> featured = List.of();
   private final List<Object[]> rows = new ArrayList<>();
   private boolean loading;
   private String error;
   private String words = "";
   private boolean typing;
   private List<ZStore.Item> results;
   private int resultsTotal;
   private int resultsLoading;
   private String resultsFor = "";
   private ZStore.Item open;
   private boolean longDesc;
   private Object project;
   private ZStore.Lib openedLib;
   private ZStore.Lib confirmDel;
   private ZStore.Item openedLibFor;
   private String note;
   private long noteAt;
   private boolean menu;
   private float scroll;
   private float contentH;
   private int mx;
   private int my;
   private final List<int[]> boxes = new ArrayList<>();
   private final List<Runnable> acts = new ArrayList<>();
   private static final String[] KIND_NAMES = new String[]{"Mods", "Resource packs", "Shaders", "Data Packs"};
   private String filterCat;
   private boolean filterOpen;
   private boolean byDownloads;
   private List<String[]> catList;
   private List<ZStore.Item> relevance;
   private static final Set<String> deletedPids = ConcurrentHashMap.newKeySet();
   public static volatile long hideHotwireUntil;
   public static volatile boolean captureHotwire;
   public static volatile Screen capturedHotwire;
   private static final String[] FUNNEL = new String[]{
      "................",
      "aaaaaaaaaaaaaa..",
      "abbbbbbbbbbbba..",
      ".abbbbbbbbbba...",
      "..abbbbbbbba....",
      "...abbbbbba.....",
      "....abbbba......",
      ".....abba.......",
      ".....abba.......",
      ".....abba.......",
      ".....abba.......",
      ".....abba.......",
      ".....abba.......",
      "......aa........",
      "................",
      "................"
   };
   private static final String[] SORT = new String[]{
      "................",
      "..a.....bbbbbbbb",
      "..a.....bbbbbbbb",
      "..a.............",
      "..a.....bbbbbb..",
      "..a.....bbbbbb..",
      "..a.............",
      "..a.....bbbb....",
      "..a.....bbbb....",
      "aaaaa...........",
      ".aaa....bb......",
      "..a.....bb......",
      "................",
      "................",
      "................",
      "................"
   };
   private static final String[][] KIND_ICON = new String[][]{ZEdit.IC_PACK, ZSettings.IC_PACKS, ZSettings.IC_VIDEO, ZEdit.IC_ADV};
   private static final int[][] KIND_PAL = new int[][]{ZEdit.IC_PACK_P, ZSettings.IC_PACKS_P, ZSettings.IC_VIDEO_P, ZEdit.IC_ADV_P};
   private final ConcurrentLinkedQueue<Runnable> queue = new ConcurrentLinkedQueue<>();
   private ZDownload dl;
   private static final int RAIL = 92;
   private static final String[] RAIL_NAMES = new String[]{"Mods", "Resource packs", "Shaders", "Data Packs"};
   static final int V_HOME = 0;
   static final int V_LIBRARY = 1;
   static final int V_WISH = 2;
   static final int V_TOP = 3;
   static final int V_UPDATES = 4;
   private int view = 0;
   private String homeTitle;
   private boolean catsOpen;
   private static final String[] STAR = new String[]{
      "................",
      ".......aa.......",
      "......abba......",
      "......abba......",
      ".aaaaabbbbaaaaa.",
      ".abbbbbbbbbbbba.",
      "..abbbbbbbbbba..",
      "...abbbbbbbba...",
      "....abbbbbba....",
      "....abbbbbba....",
      "...abbbaabbba...",
      "...abba..abba...",
      "..abba....abba..",
      "..aaa......aaa..",
      "................",
      "................"
   };
   private static final int[] STAR_P = new int[]{-12965371, -10182};
   private static final String[] ARROWS = new String[]{
      "................",
      "......aaaa......",
      "....aabbbbaa....",
      "...abbaaaabba.a.",
      "..abba....abaab.",
      "..aba......abbb.",
      ".aba......abbbb.",
      ".aba............",
      "............aba.",
      ".bbbba......aba.",
      ".bbba......aba..",
      ".baaba....abba..",
      ".a.abbaaaabba...",
      "....aabbbbaa....",
      "......aaaa......",
      "................"
   };
   private static final int[] ARROWS_P = new int[]{-14856941, -9649335};
   private static final String[] GLOBE = new String[]{
      "................",
      ".....aaaaaa.....",
      "...aabbccbbaa...",
      "..abbbccccbbba..",
      "..abccccbbbbba..",
      ".abccccbbbbccba.",
      ".abbccbbbbccccba",
      ".abbbbbbbccccbba",
      ".abbbbbbcccbbbba",
      ".abbbccbbbbbbba.",
      "..abccccbbbbba..",
      "..abbccbbbbbba..",
      "...aabbbbbbaa...",
      ".....aaaaaa.....",
      "................",
      "................"
   };
   private static final int[] GLOBE_P = new int[]{-15848886, -12615706, -11630034};
   private static final String[] FIRE = new String[]{
      "................",
      ".......a........",
      "......aba.......",
      "......abba......",
      ".....abbba..a...",
      "..a..abbbba.aba.",
      ".aba.abbcbba.aba",
      ".abbaabccbbaabba",
      ".abbbbccccbbbbba",
      ".abbbccddccbbbba",
      ".abbccddddccbbba",
      ".abccdddddccbba.",
      "..abccddddccba..",
      "...aabbccbbaa...",
      ".....aaaaaa.....",
      "................"
   };
   private static final int[] FIRE_P = new int[]{-10872315, -2076630, -681430, -8080};
   private static final String[] HEART_I = new String[]{
      "................",
      "................",
      "..aaaa....aaaa..",
      ".abbbba..abbbba.",
      "abbccbbaabbbbbba",
      "abccbbbbbbbbbbba",
      "abcbbbbbbbbbbbba",
      "abbbbbbbbbbbbbba",
      ".abbbbbbbbbbbba.",
      "..abbbbbbbbbba..",
      "...abbbbbbbba...",
      "....abbbbbba....",
      ".....abbbba.....",
      "......abba......",
      ".......aa.......",
      "................"
   };
   private static final int[] HEART_P = new int[]{-11924982, -2608582, -685430};
   private static final String[][] MENU_ICON = new String[][]{STAR, ARROWS, GLOBE, ZSettings.IC_PACKS, FIRE, HEART_I};
   private static final int[][] MENU_PAL = new int[][]{STAR_P, ARROWS_P, GLOBE_P, ZSettings.IC_PACKS_P, FIRE_P, HEART_P};
   private static final String[] MENU_NAMES = new String[]{
      "@plural|Featured", "Updates", "Categories", "My Content", "Most Downloaded", "My Wish List"
   };
   private static final float ROW = 70.0F;
   private static final int[] MENU_BG = new int[]{-14536614, -14803426, -14928560, -12966896, -8770034, -10872286};
   private static List<ZStore.Item> wish;
   private final List<ZStore.Item> topItems = new ArrayList<>();
   private List<Object[]> updates;
   private String updatesError;
   private List<ZStore.Lib> lib;
   private int libCat;
   private int libSort;
   private int libState;
   private int libDrop;
   private String libWords = "";
   private boolean typingLib;
   private static final Map<String, String> libPid = new ConcurrentHashMap<>();
   private static final Set<String> libAsked = ConcurrentHashMap.newKeySet();
   private static final Map<String, ZStore.Item> libArt = new ConcurrentHashMap<>();
   private static final String[] TRASH = new String[]{
      "................",
      "......aaaa......",
      ".....a....a.....",
      "..aaaaaaaaaaaa..",
      "..abbbbbbbbbba..",
      "...abbbbbbbba...",
      "...abababbaba...",
      "...abababbaba...",
      "...abababbaba...",
      "...abababbaba...",
      "...abababbaba...",
      "...abababbaba...",
      "...abbbbbbbba...",
      "....aaaaaaaa....",
      "................",
      "................"
   };
   private static final String[] CHECK = new String[]{
      "................",
      "................",
      "................",
      "............aa..",
      "...........aaa..",
      "..........aaa...",
      ".........aaa....",
      "..aa....aaa.....",
      "..aaa..aaa......",
      "...aaaaaa.......",
      "....aaaa........",
      ".....aa.........",
      "................",
      "................",
      "................",
      "................"
   };
   private static final String[] LIB_SORTS = new String[]{"Name (A-Z)", "Name (Z-A)", "Turned off first"};
   private static final String[] LIB_STATES = new String[]{"@masc|All", "Turned on", "Turned off"};
   private List<ZStore.Item> related;
   private ZStore.Item relatedFor;
   private final int[] relatedPage = new int[]{0};

   // ---------- Hotwire, through its public API (reflection: Hotwire is optional) ----------

    static boolean available() {
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("hotwire")) return false;
        try { return api() != null; } catch (Throwable t) { return false; }
    }

   private static Object api() throws Exception {
        if (API == null) API = Class.forName("dev.moon.hotwire.api.HotwireApi").getMethod("getInstance").invoke(null);
        return API;
    }

   private static Object call(Object var0, String var1, Object... var2) throws Exception {
      return ZHot.call(var0, var1, var2);
   }

   private static Object kind(int k) throws Exception {
        Class<?> c = Class.forName("dev.moon.hotwire.api.StoreKind");
        return c.getField(new String[] { "MOD", "RESOURCE_PACK", "SHADER", "DATA_PACK" }[k]).get(null);
    }

   private static Object query(int k, String words, String cat, int offset) throws Exception {
        Object q = Class.forName("dev.moon.hotwire.api.StoreQuery").getMethod("of", String.class).invoke(null, words == null ? "" : words);
        q = call(q, "withKind", kind(k));
        if (cat != null) q = call(q, "withCategory", cat);
        if (offset > 0) q = call(q, "withOffset", offset);
        return q;
    }

   static List<ZStore.Item> localItems() {
      return ZModIcons.noLocalItems();
   }

   /** A catalogue picture: inside Orevista (res:/...), a link, or a file next to the catalogue. */
    private static String where(java.nio.file.Path dir, String v) {
        return v.startsWith("res:") || v.startsWith("http") ? v : dir.resolve(v).toString();
    }

   static String direct(String var0) {
      return ZStoreLinks.direct(var0);
   }

   /** Downloads a catalogue mod from its link into orevista/mercado, showing Bedrock's download window; then installs it. */
    private void fetchLocal(Item it) {
        String n = it.name == null ? "" : it.name;
        ZBanner.show(String.format(L.t("Download started: %s"), n));
        dl = new ZDownload(this, parent, n, true);
        var prog = new java.util.concurrent.atomic.AtomicLongArray(3);
        var stop = new java.util.concurrent.atomic.AtomicBoolean();
        dl.own = prog; dl.ownStop = () -> stop.set(true);
        minecraft.gui.setScreen(dl);
        FETCH.submit(() -> {
            java.nio.file.Path part = it.jar.resolveSibling(it.jar.getFileName() + ".part");
            try {
                java.nio.file.Files.createDirectories(it.jar.getParent());
                var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create(direct(it.url))).header("User-Agent", "Bedrocky (Minecraft mod)").build();
                var r = HTTP.send(req, java.net.http.HttpResponse.BodyHandlers.ofInputStream());
                if (r.statusCode() != 200) throw new java.io.IOException("HTTP " + r.statusCode());
                prog.set(1, r.headers().firstValueAsLong("content-length").orElse(it.size));   // Google Drive does not say: the catalogue does
                try (var in = r.body(); var out = java.nio.file.Files.newOutputStream(part)) {
                    byte[] buf = new byte[65536]; int k; long got = 0;
                    while ((k = in.read(buf)) > 0) {
                        if (stop.get()) throw new java.util.concurrent.CancellationException();
                        out.write(buf, 0, k); got += k; prog.set(0, got);
                    }
                }
                byte[] head = new byte[2];
                try (var in = java.nio.file.Files.newInputStream(part)) { in.read(head); }
                if (head[0] != 'P' || head[1] != 'K') throw new java.io.IOException(L.t("the link does not give the mod file (is it public?)"));
                java.nio.file.Files.move(part, it.jar, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                prog.set(2, 1);
                trimNested(it.jar);
                localItems = null;
                later(() -> installJar(it));
            } catch (Throwable t) {
                try { java.nio.file.Files.deleteIfExists(part); } catch (Throwable ignored) {}   // only our own unfinished download
                boolean cancelled = t instanceof java.util.concurrent.CancellationException;
                System.out.println("[Orevista/Store] download " + it.url + " " + t);
                later(() -> {
                    if (dl != null) { dl.finish(); dl = null; }
                    if (!cancelled) { ZBanner.show(String.format(L.t("Download failed: %s"), n)); say(L.t("Could not download: ") + t.getMessage()); }
                });
            }
        });
    }

   /** A mod file's own fabric.mod.json: id, name, authors, description, icon, and the Modrinth mods it needs. */
    private static Item localItem(java.nio.file.Path jar) {
        if (!java.nio.file.Files.isRegularFile(jar)) return null;
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jar.toFile())) {
            var en = z.getEntry("fabric.mod.json");
            if (en == null) return null;
            var o = com.google.gson.JsonParser.parseString(new String(z.getInputStream(en).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            Item it = new Item();
            it.local = true; it.jar = jar; it.kind = 0;
            it.id = o.get("id").getAsString();
            it.slug = it.id;
            it.name = o.has("name") ? o.get("name").getAsString() : it.id;
            it.desc = o.has("description") ? o.get("description").getAsString() : "";
            if (o.has("authors")) { List<String> a = new ArrayList<>(); for (var x : o.getAsJsonArray("authors")) a.add(x.isJsonPrimitive() ? x.getAsString() : x.getAsJsonObject().get("name").getAsString()); it.author = String.join(", ", a); }
            if (o.has("icon") && o.get("icon").isJsonPrimitive()) it.icon = "jar:" + jar + "!" + o.get("icon").getAsString();
            // its Modrinth needs (Fabric API and the game are already there)
            List<String> deps = new ArrayList<>();
            if (o.has("depends")) for (String k : o.getAsJsonObject("depends").keySet())
                if (!k.equals("fabricloader") && !k.equals("minecraft") && !k.equals("java") && !k.equals("fabric-api") && !k.equals("fabric")) deps.add(k);
            it.deps = deps;
            it.cats = List.of(L.BRAND);
            return it;
        } catch (Throwable t) { System.out.println("[Orevista/Store] jar " + jar + " " + t); return null; }
    }

   @SuppressWarnings("unchecked")
    private static Item item(Object m, int k) throws Exception {
        Item i = new Item();
        i.id = (String) call(m, "id"); i.slug = (String) call(m, "slug"); i.name = (String) call(m, "name");
        i.desc = (String) call(m, "description"); i.author = (String) call(m, "author"); i.icon = (String) call(m, "iconUrl");
        i.downloads = (Long) call(m, "downloads"); i.cats = (List<String>) call(m, "categories");
        i.installed = (Boolean) call(m, "installed"); i.update = (Boolean) call(m, "hasUpdate");
        try { i.queued = (Boolean) call(m, "queued"); } catch (Throwable ignored) {}
        i.kind = k;
        return i;
    }

   /** Searches in the background; done(list, total) on the game thread, or fail(message). */
    @SuppressWarnings("unchecked")
    private void search(int k, String words, String cat, int offset, java.util.function.BiConsumer<List<Item>, Integer> done) {
        try {
            java.util.concurrent.CompletableFuture<Object> f = (java.util.concurrent.CompletableFuture<Object>) call(api(), "searchStore", query(k, words, cat, offset));
            f.whenComplete((page, err) -> {
                List<Item> out = new ArrayList<>(); int total = 0; String bad = null;
                if (err != null) bad = String.valueOf(err.getCause() != null ? err.getCause().getMessage() : err.getMessage());
                else try {
                    for (Object m : (List<?>) call(page, "mods")) out.add(item(m, k));
                    total = (Integer) call(page, "total");
                } catch (Throwable t) { bad = String.valueOf(t); }
                final int tot = total; final String b = bad;
                later(() -> { if (b != null) { error = b; System.out.println("[Orevista/Store] " + b); } done.accept(out, tot); });
            });
        } catch (Throwable t) { error = String.valueOf(t.getCause() != null ? t.getCause() : t); System.out.println("[Orevista/Store] search " + error); done.accept(List.of(), 0); }
    }

   private static byte[] get(String url) throws Exception {
        var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create(url)).timeout(java.time.Duration.ofSeconds(20)).header("User-Agent", "Bedrocky (Minecraft mod)").build();
        var r = HTTP.send(req, java.net.http.HttpResponse.BodyHandlers.ofByteArray());
        if (r.statusCode() != 200) throw new java.io.IOException("HTTP " + r.statusCode());
        return r.body();
    }

   private static BufferedImage decode(byte[] b) {
        try {
            BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b));
            if (img != null) return shrink(img);
        } catch (Throwable ignored) {}
        try {   // Modrinth icons are often WebP: Hotwire's own decoder reads the lossless ones
            Class<?> wl = Class.forName("dev.moon.hotwire.modrinth.WebpLossless");
            if ((Boolean) wl.getMethod("isWebp", byte[].class).invoke(null, (Object) b)) {
                Object px = wl.getMethod("decode", byte[].class).invoke(null, (Object) b);
                int w = (Integer) call(px, "getWidth"), h = (Integer) call(px, "getHeight");
                java.lang.reflect.Field f = px.getClass().getDeclaredField("argb"); f.setAccessible(true);
                int[] argb = (int[]) f.get(px);
                BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                img.setRGB(0, 0, w, h, argb, 0, w);
                return shrink(img);
            }
        } catch (Throwable ignored) {}
        return null;
    }

   private static BufferedImage shrink(BufferedImage img) {
        int max = 640;
        if (img.getWidth() <= max) return img;
        int w = max, h = Math.max(1, img.getHeight() * max / img.getWidth());
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        var g = o.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, 0, 0, w, h, null);
        g.dispose();
        return o;
    }

   /** The picture at url, or null while loading / if it has none. */
    static ZFriends.Tex pic(String url) {
        if (url == null || url.isBlank()) return null;
        Object o = pics.get(url);
        if (o instanceof ZFriends.Tex t) return t;
        if (o instanceof Anim a) return a.tex();
        if (o instanceof BufferedImage img) {
            try { ZFriends.Tex t = ZFriends.upload(img, "store/" + (seq++)); pics.put(url, t); return t; } catch (Throwable t) { pics.put(url, Boolean.FALSE); return null; }
        }
        if (o != null) return null;
        pics.put(url, "loading");
        FETCH.submit(() -> {
            try {
                if (!url.startsWith("http") && !url.startsWith("jar:")) {   // a picture inside Orevista or on this computer (catalogue art); GIFs play
                    byte[] fb;
                    if (url.startsWith("res:")) try (var in = ZStore.class.getResourceAsStream(url.substring(4))) { fb = in.readAllBytes(); }
                    else fb = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(url));
                    Anim a = url.toLowerCase(java.util.Locale.ROOT).endsWith(".gif") ? Anim.read(fb) : null;
                    if (a != null) { pics.put(url, a); return; }
                    BufferedImage img = decode(fb); pics.put(url, img == null ? Boolean.FALSE : img); return;
                }
                byte[] bytes;
                if (url.startsWith("jar:")) {   // a picture inside a local mod file: jar:<path>!<entry>
                    int bang = url.lastIndexOf('!');
                    try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(url.substring(4, bang))) { bytes = z.getInputStream(z.getEntry(url.substring(bang + 1))).readAllBytes(); }
                } else bytes = get(url);
                BufferedImage img = decode(bytes); pics.put(url, img == null ? Boolean.FALSE : img);
            }
            catch (Throwable t) { pics.put(url, Boolean.FALSE); }
        });
        return null;
    }

   /** What pic(url) would show right now, without starting a load. */
    private static ZFriends.Tex peek(String url) {
        Object o = url == null ? null : pics.get(url);
        return o instanceof ZFriends.Tex t ? t : o instanceof Anim a ? a.tex : null;
    }

   /** The project's wide picture (its featured gallery image, like Bedrock's tile art), else its icon. */
    static ZFriends.Tex art(Item it) {
        if (it.local) { ZFriends.Tex t = it.banner != null ? pic(it.banner) : null; return t != null ? t : pic(it.icon); }
        String b = banners.get(it.id);
        if (b == null) {
            banners.put(it.id, "...");
            FETCH.submit(() -> {
                String found = "";
                try {
                    String js = new String(get("https://api.modrinth.com/v2/project/" + it.id), java.nio.charset.StandardCharsets.UTF_8);
                    com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(js).getAsJsonObject();
                    if (o.has("body") && !o.get("body").isJsonNull()) bodies.put(it.id, plain(o.get("body").getAsString()));
                    if (o.has("gallery") && o.get("gallery").isJsonArray()) {
                        String first = "";
                        for (var e : o.getAsJsonArray("gallery")) {
                            var go = e.getAsJsonObject();
                            String u = go.has("raw_url") && !go.get("raw_url").isJsonNull() ? go.get("raw_url").getAsString() : go.get("url").getAsString();
                            if (first.isEmpty()) first = u;
                            if (go.has("featured") && go.get("featured").getAsBoolean()) { found = u; break; }
                        }
                        if (found.isEmpty()) found = first;
                    }
                } catch (Throwable ignored) {}
                banners.put(it.id, found);
            });
            b = "...";
        }
        if (!b.isEmpty() && !b.equals("...")) {
            ZFriends.Tex t = pic(b);
            if (t != null) return t;
            if (Boolean.FALSE.equals(pics.get(b))) banners.put(it.id, "");
        }
        return pic(it.icon);
    }

   /** Markdown / HTML to readable text. */
    private static String plain(String md) {
        String s = md.replaceAll("(?s)<!--.*?-->", "").replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", "").replaceAll("<[^>]+>", "")
            .replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1").replaceAll("(?m)^#+\\s*", "").replaceAll("[*_`~>]", "")
            .replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n").trim();
        return s;
    }

   private float sx(float v) { return v * W / 1456f; }

   private float sy(float v) { return v * H / 819f; }

   private int X(float v) { return Math.round(sx(v)); }

   private int Y(float v) { return Math.round(sy(v)); }

   public ZStore(Screen parent) {
        super(Component.literal(L.t("Marketplace")));
        this.parent = parent;
    }

   @Override
    protected void init() {
        W = width; H = height;
        ts = Math.max(0.5f, H / 330f);
        if (featured.isEmpty() && !loading) loadHome();
    }

   private static String kindName(int k) { return L.t(KIND_NAMES[k]); }

   @SuppressWarnings("unchecked")
    private void loadHome() {
        loading = true; error = null;
        featured = List.of(); rows.clear(); scroll = 0;
        final int k = kind;
        search(k, "", null, 0, (list, total) -> {
            if (k != kind) return;
            featured = list;
            loading = false;
        });
        // a row per category, like Bedrock's sections
        try {
            List<?> cats = (List<?>) call(api(), "getStoreCategories", kind(k));
            int n = 0;
            for (Object c : cats) {
                if (n++ >= 8) break;
                String name = (String) call(c, "name");
                List<String> parts = (List<String>) call(c, "parts");
                String cat = parts == null || parts.isEmpty() ? name : parts.get(parts.size() - 1);
                Object[] row = { prettyCat(name), new ArrayList<Item>(), new int[] { 0 } };
                rows.add(row);
                search(k, "", cat, 0, (list, total) -> { if (k == kind) ((List<Item>) row[1]).addAll(list); });
            }
        } catch (Throwable t) { System.out.println("[Orevista/Store] categories " + (t.getCause() != null ? t.getCause() : t)); }
    }

   private static String prettyCat(String s) {
        if (s == null || s.isEmpty()) return "";
        String t = s.replace('-', ' ').replace('_', ' ');
        return Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

   private void runSearch(String w) {
        words = w.trim();
        if (words.isEmpty()) { results = null; return; }
        resultsFor = words; results = new ArrayList<>(); resultsTotal = 0; resultsLoading = 1; open = null; scroll = 0;
        final String q = words; final int k = kind;
        relevance = new ArrayList<>();
        search(k, q, filterCat, 0, (list, total) -> { if (q.equals(resultsFor)) { relevance.addAll(list); results.addAll(list); resultsTotal = total; resultsLoading = 0; sortResults(); } });
    }

   /** The filter panel: every category of this section, to narrow the search to one. */
    @SuppressWarnings("unchecked")
    private int filterList(GuiGraphicsExtractor g, int cx0, int cx1, int y, int clipTop) {
        if (catList == null) {
            catList = new ArrayList<>();
            try {
                for (Object c : (List<?>) call(api(), "getStoreCategories", kind(kind))) {
                    String name = (String) call(c, "name");
                    List<String> parts = (List<String>) call(c, "parts");
                    catList.add(new String[] { prettyCat(name), parts == null || parts.isEmpty() ? name : parts.get(parts.size() - 1) });
                }
            } catch (Throwable ignored) {}
        }
        int per = 4, gap = X(8), bw = (cx1 - cx0 - gap * (per - 1)) / per, bh = Y(52);
        List<String[]> all = new ArrayList<>();
        all.add(new String[] { L.t("All"), null });
        all.addAll(catList);
        for (int i = 0; i < all.size(); i++) {
            int c = i % per, r = i / per, x0 = cx0 + c * (bw + gap), y0 = y + r * (bh + gap);
            String[] e = all.get(i);
            boolean sel = java.util.Objects.equals(e[1], filterCat), hov = over(x0, Math.max(y0, clipTop), x0 + bw, y0 + bh);
            if (sel) button(g, x0, y0, x0 + bw, y0 + bh, hov, true); else button(g, x0, y0, x0 + bw, y0 + bh, hov, false);
            ctext(g, e[0], x0 + bw / 2f, y0 + (bh - Math.max(2, bh / 14)) / 2f, bw - sx(10), ts * 1.05f, sel || hov ? 0xFFFFFFFF : 0xFF2B2B2B);
            hit(x0, Math.max(y0, clipTop), x0 + bw, y0 + bh, () -> { filterCat = e[1]; filterOpen = false; runSearch(resultsFor); });
        }
        return y + ((all.size() + per - 1) / per) * (bh + gap) + Y(14);
    }

   private void sortResults() {
        if (results == null) return;
        if (byDownloads) results.sort((a, b) -> Long.compare(b.downloads, a.downloads));
        else if (relevance != null) { List<Item> r = new ArrayList<>(relevance); results.clear(); results.addAll(r); }
    }

   private void moreResults() {
        if (results == null || resultsLoading > 0 || results.size() >= resultsTotal) return;
        resultsLoading = 1;
        final String q = resultsFor; final int k = kind;
        search(k, q, filterCat, results.size(), (list, total) -> { if (q.equals(resultsFor)) { relevance.addAll(list); results.addAll(list); resultsLoading = 0; sortResults(); } });
    }

   @SuppressWarnings("unchecked")
    /** An item opened from Mi contenido has only a name: take the rest from Hotwire's project. */
    private static void fillFrom(Item it, Object p) {
        if (p == null) return;
        try {
            if (it.icon == null) it.icon = (String) call(p, "iconUrl");
            if (it.desc == null || it.desc.isEmpty()) it.desc = (String) call(p, "description");
            if (it.downloads == 0) it.downloads = (Long) call(p, "downloads");
            if (it.slug == null) it.slug = (String) call(p, "slug");
        } catch (Throwable ignored) {}
    }

   private void openItem(Item it) {
        if (openedLibFor != it) openedLib = null;
        open = it; longDesc = false; project = null; scroll = 0; menu = false;
        if (it.local) { art(it); return; }
        try {
            java.util.concurrent.CompletableFuture<Object> f = (java.util.concurrent.CompletableFuture<Object>) call(api(), "findStoreProject", query(it.kind, "", null, 0), it.slug != null ? it.slug : it.id);
            f.whenComplete((opt, err) -> { try { Object p = ((java.util.Optional<?>) opt).orElse(null); later(() -> { if (open == it) { project = p; fillFrom(it, p); } }); } catch (Throwable ignored) {} });
        } catch (Throwable t) { System.out.println("[Orevista/Store] project " + t); }
        art(it);
    }

   // ---------- actions (Hotwire) ----------

    private void say(String s) { note = s; noteAt = System.currentTimeMillis(); }

   private static void forget(Item it) {
        if (it != null && it.id != null && deletedPids.contains(it.id)) { it.installed = false; it.update = false; it.queued = false; }
    }

   private int packState(Item it) {
        if (it.kind == 0) return -1;
        if (it.id != null && deletedPids.contains(it.id)) return 0;
        try { return ((Enum<?>) call(api(), "findPackState", kind(it.kind), it.slug != null ? it.slug : it.id)).ordinal(); }   // MISSING, DOWNLOADING, OFF, ON, NEEDS_WORLD
        catch (Throwable t) { return -1; }
    }

   private void install(ZStore.Item var1) {
      if (!ZWarn.gate(this, var1)) {
         if (var1.local && var1.url != null && !Files.isRegularFile(var1.jar)) {
            this.fetchLocal(var1);
         } else if (var1.local && var1.kind == 0) {
            this.say(L.t("Getting ready…"));
            FETCH.submit(() -> {
               trimNested(var1.jar);
               this.later(() -> this.installJar(var1));
            });
         } else {
            this.installJar(var1);
         }
      }
   }

   static void trimNested(Path var0) {
      try {
         ArrayList arraylist = new ArrayList();
         ArrayList<String> arraylist1 = new ArrayList<>();
         ZipFile zipfile = new ZipFile(var0.toFile());

         JsonObject jsonobject;
         label190: {
            label189: {
               try {
                  ZipEntry zipentry = zipfile.getEntry("fabric.mod.json");
                  if (zipentry == null) {
                     break label189;
                  }

                  jsonobject = JsonParser.parseString(new String(zipfile.getInputStream(zipentry).readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                  if (jsonobject.has("jars") && jsonobject.getAsJsonArray("jars").size() >= 2) {
                     Version version = FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion();
                     Iterator iterator = jsonobject.getAsJsonArray("jars").iterator();

                     while (true) {
                        if (!iterator.hasNext()) {
                           break label190;
                        }

                        JsonElement jsonelement = (JsonElement)iterator.next();
                        String s = jsonelement.getAsJsonObject().get("file").getAsString();
                        ZipEntry zipentry1 = zipfile.getEntry(s);
                        if (zipentry1 == null) {
                           arraylist.add(s);
                        } else {
                           Boolean obool = null;
                           ZipInputStream zipinputstream = new ZipInputStream(zipfile.getInputStream(zipentry1));

                           try {
                              for (ZipEntry zipentry2 = zipinputstream.getNextEntry(); zipentry2 != null; zipentry2 = zipinputstream.getNextEntry()) {
                                 if (zipentry2.getName().equals("fabric.mod.json")) {
                                    JsonObject jsonobject1 = JsonParser.parseString(new String(zipinputstream.readAllBytes(), StandardCharsets.UTF_8))
                                       .getAsJsonObject();
                                    JsonElement jsonelement1 = jsonobject1.has("depends") ? jsonobject1.getAsJsonObject("depends").get("minecraft") : null;
                                    if (jsonelement1 != null) {
                                       ArrayList<String> arraylist2 = new ArrayList<>();
                                       if (jsonelement1.isJsonArray()) {
                                          for (JsonElement jsonelement2 : jsonelement1.getAsJsonArray()) {
                                             arraylist2.add(jsonelement2.getAsString());
                                          }
                                       } else {
                                          arraylist2.add(jsonelement1.getAsString());
                                       }

                                       obool = false;

                                       for (String s2 : arraylist2) {
                                          if (VersionPredicate.parse(s2).test(version)) {
                                             obool = true;
                                          }
                                       }
                                    }
                                    break;
                                 }
                              }
                           } catch (Throwable throwable3) {
                              try {
                                 zipinputstream.close();
                              } catch (Throwable throwable1) {
                                 throwable3.addSuppressed(throwable1);
                              }

                              throw throwable3;
                           }

                           zipinputstream.close();
                           if (Boolean.FALSE.equals(obool)) {
                              arraylist.add(s);
                           } else {
                              arraylist1.add(s);
                           }
                        }
                     }
                  }
               } catch (Throwable throwable4) {
                  try {
                     zipfile.close();
                  } catch (Throwable throwable) {
                     throwable4.addSuppressed(throwable);
                  }

                  throw throwable4;
               }

               zipfile.close();
               return;
            }

            zipfile.close();
            return;
         }

         zipfile.close();
         if (arraylist.isEmpty() || arraylist1.isEmpty()) {
            return;
         }

         JsonArray jsonarray = new JsonArray();

         for (String s1 : arraylist1) {
            JsonObject jsonobject2 = new JsonObject();
            jsonobject2.addProperty("file", s1);
            jsonarray.add(jsonobject2);
         }

         jsonobject.add("jars", jsonarray);
         Path path = var0.resolveSibling(var0.getFileName() + ".orevista-nuevo");
         HashSet hashset = new HashSet(arraylist);

         try (
            ZipFile zipfile1 = new ZipFile(var0.toFile());
            ZipOutputStream zipoutputstream = new ZipOutputStream(Files.newOutputStream(path));
         ) {
            Enumeration enumeration = zipfile1.entries();

            while (enumeration.hasMoreElements()) {
               ZipEntry zipentry3 = (ZipEntry)enumeration.nextElement();
               if (!hashset.contains(zipentry3.getName())) {
                  if (zipentry3.getName().startsWith("META-INF/jars/") && !zipentry3.isDirectory()) {
                     byte[] abyte = zipfile1.getInputStream(zipentry3).readAllBytes();
                     ZipEntry zipentry4 = new ZipEntry(zipentry3.getName());
                     zipentry4.setMethod(0);
                     zipentry4.setSize(abyte.length);
                     zipentry4.setCompressedSize(abyte.length);
                     CRC32 crc32 = new CRC32();
                     crc32.update(abyte);
                     zipentry4.setCrc(crc32.getValue());
                     zipoutputstream.putNextEntry(zipentry4);
                     zipoutputstream.write(abyte);
                     zipoutputstream.closeEntry();
                  } else {
                     zipoutputstream.putNextEntry(new ZipEntry(zipentry3.getName()));
                     if (zipentry3.getName().equals("fabric.mod.json")) {
                        zipoutputstream.write(jsonobject.toString().getBytes(StandardCharsets.UTF_8));
                     } else if (!zipentry3.isDirectory()) {
                        zipfile1.getInputStream(zipentry3).transferTo(zipoutputstream);
                     }

                     zipoutputstream.closeEntry();
                  }
               }
            }
         }

         Files.move(path, var0, StandardCopyOption.REPLACE_EXISTING);
         System.out
            .println("[Orevista/Store] " + var0.getFileName() + ": kept " + arraylist1 + ", took out " + arraylist.size() + " copies for other game versions");
      } catch (Throwable throwable5) {
         System.out.println("[Orevista/Store] trim " + var0 + " " + throwable5);
      }
   }

   private void installJar(Item it) {
        if (it.id != null) deletedPids.remove(it.id);   // getting it again
        try {
            if (it.kind == 0) {
                Class<?> crc = Class.forName("dev.moon.hotwire.api.ChangeRequest");
                Object req = crc.getConstructor().newInstance();
                if (it.local) {   // Orevista's own file: Hotwire installs the jar, and its needs from Modrinth
                    for (String d : it.deps) {
                        boolean have = false;
                        try { have = ((java.util.Optional<?>) call(api(), "findMod", d)).isPresent(); } catch (Throwable ignored) {}
                        if (!have) req = call(req, "add", d);
                    }
                    req = call(req, "jar", it.jar);
                } else
                req = it.installed && it.update ? call(req, "update", (Object) new String[] { it.id }) : call(req, "add", it.slug != null ? it.slug : it.id);
                say(L.t("Getting ready…"));
                openDownload(it);
                hideHotwireUntil = System.currentTimeMillis() + 60_000L;   // Hotwire's own pages stay hidden while the Marketplace installs
                final Object rq = req;
                java.util.concurrent.CompletableFuture<Object> f = (java.util.concurrent.CompletableFuture<Object>) call(api(), "planChange", req);
                f.whenComplete((plan, err) -> {
                    if (err != null || plan == null) { later(() -> say(L.t("It didn't work: ") + (err != null ? err.getMessage() : ""))); return; }
                    try {
                        java.util.concurrent.CompletableFuture<Object> done;
                        if ((Boolean) call(plan, "canApply")) done = (java.util.concurrent.CompletableFuture<Object>) call(plan, "accept");
                        else if ((Boolean) call(plan, "canWaitForNextStart")) done = (java.util.concurrent.CompletableFuture<Object>) call(plan, "acceptAtNextStart");
                        else { Object why = call(plan, "getReason"); later(() -> say(L.t("Hotwire can't install it now: ") + why)); return; }
                        later(() -> say(L.t("Downloading…")));
                        final Object pl = plan;
                        done.whenComplete((res, e2) -> {
                            // Hotwire could not turn it on live (another mod's patches on the same game class): queue it for the next start instead
                            boolean ok = false;
                            try { String k = e2 == null && res != null ? String.valueOf(call(res, "kind")) : ""; ok = k.equals("DONE") || k.equals("NEEDS_REOPEN"); } catch (Throwable ignored) {}
                            if (!ok) comeBack();   // Hotwire opens its own error page when that happens: return to the Marketplace
                            if (!ok) try {   // a fresh plan (the first one was used up), accepted for the next start
                                ((java.util.concurrent.CompletableFuture<Object>) call(api(), "planChange", rq)).whenComplete((p2, e4) -> {
                                    try {
                                        Object pp = p2 != null ? p2 : pl;
                                        if (e4 == null && (Boolean) call(pp, "canWaitForNextStart")) {
                                            ((java.util.concurrent.CompletableFuture<Object>) call(pp, "acceptAtNextStart")).whenComplete((r2, e3) -> later(() -> {
                                                if (dl != null) { dl.finish(); dl = null; }
                                                if (e3 == null) { it.queued = true; hideHotwireUntil = System.currentTimeMillis() + 4000L; say(L.t("It can't turn on while the game is open: it will install when you restart the game")); }
                                                else result(it, res, e2);
                                            }));
                                            return;
                                        }
                                    } catch (Throwable ignored) {}
                                    later(() -> result(it, res, e2));
                                });
                                return;
                            } catch (Throwable ignored) {}
                            later(() -> result(it, res, e2));
                        });
                    } catch (Throwable t) { later(() -> say(String.valueOf(t))); }
                });
            } else {
                int st = packState(it);
                java.util.concurrent.CompletableFuture<Object> f;
                final int op;
                if (st == 2 || st == 3) { op = 2; f = (java.util.concurrent.CompletableFuture<Object>) call(api(), "togglePack", kind(it.kind), it.slug != null ? it.slug : it.id); }
                else { op = 1; say(L.t("Downloading…")); openDownload(it); f = (java.util.concurrent.CompletableFuture<Object>) call(api(), "fetchPack", kind(it.kind), it.slug != null ? it.slug : it.id); }
                f.whenComplete((res, e2) -> later(() -> result(it, res, e2, op)));
            }
        } catch (Throwable t) { say(String.valueOf(t.getCause() != null ? t.getCause() : t)); System.out.println("[Orevista/Store] install " + t); }
    }

   private void result(Item it, Object res, Throwable err) { result(it, res, err, 0); }

   private void result(ZStore.Item var1, Object var2, Throwable var3, int var4) {
      ZStoreLog.log(var1, var2, var3);
      hideHotwireUntil = Math.min(hideHotwireUntil, System.currentTimeMillis() + 4000L);
      if (this.dl != null) {
         this.dl.finish();
         this.dl = null;
      }

      String s = var1.name == null ? "" : var1.name;
      boolean flag = false;

      try {
         String s1 = var3 == null && var2 != null ? String.valueOf(call(var2, "kind")) : "";
         flag = s1.equals("DONE") || s1.equals("NEEDS_REOPEN");
      } catch (Throwable throwable1) {
      }

      if (var4 == 2 && flag) {
         boolean flag1 = this.packState(var1) == 3;
         ZBanner.show(String.format(flag1 ? L.t("%s activated") : L.t("%s deactivated"), s));
         if (flag1 && var1.kind == 1) {
            this.openPacksScreen();
         }
      } else if (var4 != 2) {
         ZBanner.show(String.format(flag ? L.t("Download complete: %s") : L.t("Download failed: %s"), s));
      }

      if (var3 != null) {
         this.say(L.t("It didn't work: ") + var3.getMessage());
      } else {
         try {
            String s3 = String.valueOf(call(var2, "kind"));
            String s2 = String.valueOf(call(var2, "message"));
            if (s3.equals("DONE")) {
               if (var1.kind == 0) {
                  var1.installed = true;
                  var1.update = false;
               }

               List list = (List)call(var2, "atNextStart");
               this.say(list != null && !list.isEmpty() ? L.t("Done: it will turn on when you reopen the game") : L.t("Done!"));
            } else if (s3.equals("NEEDS_REOPEN")) {
               var1.queued = true;
               this.say(L.t("Done: it will turn on when you reopen the game"));
            } else {
               this.say(s2 != null && !s2.isBlank() && !s2.equals("null") ? s2 : L.t("It didn't work"));
            }
         } catch (Throwable throwable) {
            this.say(String.valueOf(throwable));
         }
      }
   }

   /** If Hotwire put its own screen up (its error page), bring the Marketplace back; checked a few times, as it can open late. */
    private void comeBack() {
        Thread th = new Thread(() -> {
            for (long wait : new long[] { 150, 400, 800, 1500, 3000 }) {
                try { Thread.sleep(wait); } catch (InterruptedException e) { return; }
                runOnGame(() -> {
                    Screen cur = minecraft.gui.screen();
                    if (cur != null && cur != this && cur.getClass().getName().startsWith("dev.moon.hotwire")) minecraft.gui.setScreen(this);
                });
            }
        }, "Orevista back to Mercado");
        th.setDaemon(true);
        th.start();
    }

   /** Runs on the game thread (Minecraft is an executor). */
    private void runOnGame(Runnable r) {
        try { minecraft.getClass().getMethod("execute", Runnable.class).invoke(minecraft, r); }
        catch (Throwable t) { later(r); }
    }

   private void openHotwire() {
        hideHotwireUntil = 0;   // asked for: show it
        try { call(api(), "openScreen"); } catch (Throwable t) { say(String.valueOf(t)); }
    }

   private void openUrl(String u) {
        try { Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, java.net.URI.create(u)); } catch (Throwable ignored) {}
    }

   // ---------- drawing helpers ----------

    private boolean over(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

   private void hit(int x0, int y0, int x1, int y1, Runnable r) { boxes.add(new int[] { x0, y0, x1, y1 }); acts.add(r); }

   private void text(GuiGraphicsExtractor g, String s, float x, float cy, float maxW, float sc, int col) { ZText.fit(g, font, s, x, cy, maxW, sc, col, false, false); }

   private void ctext(GuiGraphicsExtractor g, String s, float cx, float cy, float maxW, float sc, int col) { ZText.fit(g, font, s, cx, cy, maxW, sc, col, true, false); }

   /** "Sound pack..." like Bedrock: cut with three dots when it does not fit. */
    private String cut(String s, float maxW, float sc) {
        if (s == null) return "";
        float k = ZText.crisp(sc);
        if (font.width(s) * k <= maxW) return s;
        String t = s;
        while (t.length() > 1 && font.width(t + "...") * k > maxW) t = t.substring(0, t.length() - 1);
        return t.stripTrailing() + "...";
    }

   /** Bedrock's light button (face, light top, dark lip, thin edge); green when hovered. */
    private void button(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean hov, boolean green) {
        ZText.outline(g, x0, y0, x1, y1, 0xFF131313);
        int face = green ? (hov ? 0xFF4A9C33 : 0xFF3C8527) : (hov ? 0xFF3C8527 : 0xFFC6C6C6);
        int lip = green || hov ? 0xFF1D4D13 : 0xFF656465;
        g.fill(x0, y0, x1, y1, face);
        ZText.bevel(g, x0, y0, x1, y1, green || hov ? 0xFF6CC349 : 0xFFF7F7F7, lip);
        if (hov && !green) { ZText.outline(g, x0, y0, x1, y1, 0xFFFFFFFF); }
    }

   // ---------- Bedrock's thin edges: a couple of real pixels whatever the GUI scale ----------

    /** Edge thickness in real pixels (2 at 1080p, 3 at 1440p). */
    private int ep() { return Math.max(1, Math.round((float) (H * ZText.guiScale()) / 540f)); }

   /** The same edge in GUI units, rounded up, for placing things just inside it. */
    private int ep2() { return Math.max(1, (int) Math.ceil(ep() / ZText.guiScale())); }

   private int rp(double v) { return (int) Math.round(v * ZText.guiScale()); }

   /** A border of ep() real pixels, inside the box or just outside it. */
    private void edge(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col, boolean inside) {
        double gs = ZText.guiScale(); int t = ep();
        int a = rp(x0), b = rp(y0), c = rp(x1), d = rp(y1);
        if (!inside) { a -= t; b -= t; c += t; d += t; }
        g.pose().pushMatrix(); g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill(a, b, c, b + t, col); g.fill(a, d - t, c, d, col);
        g.fill(a, b + t, a + t, d - t, col); g.fill(c - t, b + t, c, d - t, col);
        g.pose().popMatrix();
    }

   /** A band n edges thick along the top (or bottom) just inside the edge. */
    private void strip(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col, boolean top, int n) {
        double gs = ZText.guiScale(); int t = ep();
        int a = rp(x0) + t, c = rp(x1) - t, b = top ? rp(y0) + t : rp(y1) - t - n * t, d = top ? rp(y0) + t + n * t : rp(y1) - t;
        g.pose().pushMatrix(); g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill(a, b, c, d, col);
        g.pose().popMatrix();
    }

   /** A thin horizontal line ending at y (above = true) or starting there. */
    private void hline(GuiGraphicsExtractor g, int x0, int y, int x1, int col, boolean above) {
        double gs = ZText.guiScale(); int t = ep();
        g.pose().pushMatrix(); g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill(rp(x0), above ? rp(y) - t : rp(y), rp(x1), above ? rp(y) : rp(y) + t, col);
        g.pose().popMatrix();
    }

   /** A thin vertical line ending at x (left = true) or starting there. */
    private void vline(GuiGraphicsExtractor g, int x, int y0, int y1, int col, boolean left) {
        double gs = ZText.guiScale(); int t = ep();
        g.pose().pushMatrix(); g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill(left ? rp(x) - t : rp(x), rp(y0), left ? rp(x) : rp(x) + t, rp(y1), col);
        g.pose().popMatrix();
    }

   /** Bedrock's light square button (filter, sort, magnifier): light face, lighter top, darker lip, thin dark edge; green when hovered. */
    private void lightButton(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean hov) {
        g.fill(x0, y0, x1, y1, hov ? 0xFF3C8527 : 0xFFC6C6C6);
        edge(g, x0, y0, x1, y1, hov ? 0xFFFFFFFF : 0xFF1E1E1E, true);
        strip(g, x0, y0, x1, y1, hov ? 0xFF6CC349 : 0xFFEDEDED, true, 1);
        strip(g, x0, y0, x1, y1, hov ? 0xFF1D4D13 : 0xFF8B8B8D, false, 2);
    }

   /** Bedrock's text box: thin black edge, dark grey inside (a shade darker at the top), a light line along the bottom. */
    private void field(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, String value, boolean focus, String hint, float sc) {
        g.fill(x0, y0, x1, y1, 0xFF5E5E5E);
        edge(g, x0, y0, x1, y1, focus ? 0xFFFFFFFF : 0xFF0E0E0E, true);
        strip(g, x0, y0, x1, y1, 0xFF4A4A4A, true, 1);
        strip(g, x0, y0, x1, y1, 0xFFB2B2B2, false, 1);
        boolean empty = value.isEmpty();
        String shown = empty && !focus ? hint : value + (focus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        String vis = cut(shown, x1 - x0 - sx(24), sc);
        ZSel.markText(g, this, focus, font, vis, value, x0 + sx(8), (y0 + y1) / 2f, sc);
        text(g, vis, x0 + sx(8), (y0 + y1) / 2f, x1 - x0, sc, empty && !focus ? 0xFFC6C6C6 : 0xFFFFFFFF);
    }

   private static String count(long n) {
        if (n >= 1_000_000) return String.format(java.util.Locale.ROOT, "%.1fM", n / 1e6).replace(".0M", "M");
        if (n >= 1_000) return String.format(java.util.Locale.ROOT, "%.1fK", n / 1e3).replace(".0K", "K");
        return String.valueOf(n);
    }

   private void art(GuiGraphicsExtractor var1, ZStore.Item var2, int var3, int var4, int var5, int var6) {
      ZFriends.Tex zfriends$tex = art(var2);
      boolean flag = zfriends$tex != null && peek(var2.icon) == zfriends$tex;
      if (zfriends$tex != null && flag && var5 - var3 > (var6 - var4) * 1.2F) {
         var1.fill(var3, var4, var5, var6, -14276824);
         int k = Math.round((var6 - var4) * 0.78F);
         int i = (var3 + var5 - k) / 2;
         int j = (var4 + var6 - k) / 2;
         ZPlay.drawCover(var1, zfriends$tex.id(), i, j, k, k, zfriends$tex.w(), zfriends$tex.h());
      } else if (zfriends$tex != null) {
         ZPlay.drawCover(var1, zfriends$tex.id(), var3, var4, var5 - var3, var6 - var4, zfriends$tex.w(), zfriends$tex.h());
      } else {
         var1.fill(var3, var4, var5, var6, -13948116);
         float f = Math.min(var5 - var3, var6 - var4) * 0.4F;
         ZKindIcon.drawIcon(var1, KIND_ICON[var2.kind], KIND_PAL[var2.kind], (var3 + var5) / 2.0F - f / 2.0F, (var4 + var6) / 2.0F - f / 2.0F, f);
      }
   }

   /** Bedrock's yellow label on the art ("Add-On", "Nuevo"...): here the item's state. */
    private void badge(GuiGraphicsExtractor g, String s, int x0, int y1, int col) {
        float sc = ZText.crisp(ts * 1.15f);
        int w = Math.round(font.width(s) * sc + sx(18)), h = Math.round(9 * sc + sy(12));
        g.fill(x0, y1 - h, x0 + w, y1, 0xE61E1E1E);                  // dark inside
        edge(g, x0, y1 - h, x0 + w, y1, col, true);                  // thin yellow edge
        ZText.draw(g, font, s, x0 + sx(9), y1 - h / 2f, sc, col, false, false);
    }

   private String stateLabel(Item it) {
        forget(it);
        if (it.kind == 0) {
            if (it.queued) return L.t("On restart");
            if (it.installed && it.update) return L.t("Update");
            if (it.installed) return L.t("Installed");
            return null;
        }
        int st = packState(it);
        return st == 3 ? L.t("Active") : st == 2 ? L.t("Downloaded") : st == 1 ? L.t("Downloading") : null;
    }

   /** A Bedrock tile: art, then the name, "De author" and the downloads on the dark strip under it. */
    private void tile(GuiGraphicsExtractor g, Item it, int x0, int y0, int x1, int y1, int clipTop, int clipBot) {
        if (y1 < clipTop || y0 > clipBot) return;
        boolean hov = over(x0, Math.max(y0, clipTop), x1, Math.min(y1, clipBot));
        int infoH = Math.round((y1 - y0) * 0.36f), ay1 = y1 - infoH;
        edge(g, x0, y0, x1, y1, hov ? 0xFFFFFFFF : 0xFF1E1E1E, false);
        art(g, it, x0, y0, x1, ay1);
        String st = stateLabel(it);
        if (st != null) badge(g, st, x0 + ep2(), ay1 - ep2(), 0xFFF0C531);
        g.fill(x0, ay1, x1, y1, hov ? 0xFF5A5B5C : 0xFF4A4A4A);
        float pad = sx(9), lh3 = infoH / 3f;
        text(g, cut(it.name, x1 - x0 - 2 * pad, ts * 1.1f), x0 + pad, ay1 + lh3 * 0.55f, x1 - x0 - 2 * pad, ts * 1.1f, 0xFFFFFFFF);
        text(g, cut(L.t("By ") + (it.author == null ? "?" : it.author), x1 - x0 - 2 * pad, ts), x0 + pad, ay1 + lh3 * 1.5f, x1 - x0, ts, 0xFFB0B0B0);
        // where Bedrock shows the stars and the price: downloads and "Free"
        text(g, "↓ " + count(it.downloads), x0 + pad, ay1 + lh3 * 2.45f, x1 - x0, ts, 0xFFB0B0B0);
        String free = L.t("Free");
        text(g, free, x1 - pad - font.width(free) * ZText.crisp(ts * 1.05f), ay1 + lh3 * 2.45f, x1 - x0, ts * 1.05f, 0xFFFFE15A);
        hit(x0, Math.max(y0, clipTop), x1, Math.min(y1, clipBot), () -> openItem(it));
    }

   private void later(Runnable r) {   // on the game thread, even while the download window is on top
        try { ((java.util.concurrent.Executor) (Object) minecraft).execute(r); } catch (Throwable t) { queue.add(r); }
    }

   private void openDownload(Item it) {
        String n = it.name == null ? "" : it.name;
        if (!(it.local && it.url != null)) ZBanner.show(String.format(L.t("Download started: %s"), n));
        dl = new ZDownload(this, parent, n, it.local);
        minecraft.gui.setScreen(dl);
    }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      try {
         if (this.parent != null) {
            this.parent.extractBackground(var1, -1, -1, var4);
         } else if (!NoBlur.bg(this, var1, var4)) {
            super.extractBackground(var1, var2, var3, var4);
         }
      } catch (Throwable throwable) {
      }

      var1.fill(0, 0, this.width, this.height, -1342177280);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      Runnable runnable;
      while ((runnable = this.queue.poll()) != null) {
         try {
            runnable.run();
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Store] " + throwable);
         }
      }

      this.W = this.width;
      this.H = this.height;
      this.ts = Math.max(0.5F, this.H / 330.0F);
      this.mx = var2;
      this.my = var3;
      this.boxes.clear();
      this.acts.clear();
      ZInput.want(this, this.typing || this.typingLib);
      int j1 = this.Y(64.0F);
      int i = this.X(92.0F);
      int j = i + this.X(16.0F);
      int k = this.X(1422.0F);
      var1.enableScissor(i, j1, this.W, this.H);
      float f = j1 + this.sy(20.0F) - this.scroll;
      if (this.open != null) {
         f = this.itemPage(var1, j, k, f, j1);
      } else if (this.results != null) {
         f = this.resultsPage(var1, j, k, f, j1);
      } else if (this.view == 1) {
         f = this.library(var1, j, k, f, j1);
      } else if (this.view == 2) {
         f = this.gridPage(
            var1, j, k, f, j1, wishItems(), L.t("Your wish list is empty. Tap the heart on a mod or pack page to save it here.")
         );
      } else if (this.view == 3) {
         f = this.gridPage(var1, j, k, f, j1, this.topItems, this.topItems.isEmpty() ? L.t("Loading...") : "");
      } else if (this.view == 4) {
         f = this.updatesPage(var1, j, k, f, j1);
      } else {
         f = this.home(var1, j, k, f, j1);
      }

      var1.disableScissor();
      this.contentH = f + this.scroll - j1 + this.sy(20.0F);
      float f1 = Math.max(0.0F, this.contentH - (this.H - j1));
      if (this.scroll > f1) {
         this.scroll = f1;
      }

      if (f1 > 0.0F) {
         int l = Math.max(this.Y(40.0F), Math.round((this.H - j1) * (this.H - j1) / this.contentH));
         int i1 = j1 + Math.round((this.H - j1 - l) * (this.scroll / f1));
         var1.fill(this.X(1436.0F), j1, this.X(1446.0F), this.H, -12303292);
         var1.fill(this.X(1437.0F), i1, this.X(1445.0F), i1 + l, -3750202);
      }

      var1.fill(0, j1, i, this.H, -13618639);
      this.vline(var1, i, j1, this.H, -16776702, true);
      this.rail(var1, i, j1);
      var1.fill(0, 0, this.W, j1, -3750202);
      this.hline(var1, 0, j1, this.W, -11119018, true);
      boolean flag = this.over(0, 0, this.X(62.0F), j1);
      if (flag) {
         var1.fill(0, 0, this.X(62.0F), j1, -5197648);
      }

      ZKindIcon.drawIcon(var1, ZPlay.IC_BACK, ZPlay.IC_BACK_P, this.X(20.0F), j1 / 2.0F - this.sy(11.0F), this.sy(22.0F));
      this.hit(0, 0, this.X(62.0F), j1, this::back);
      String s = this.open != null
         ? this.open.name
         : (
            this.results != null
               ? L.t("Marketplace Search")
               : (
                  this.view == 1
                     ? L.t("My Content")
                     : (
                        this.view == 2
                           ? L.t("My Wish List")
                           : (
                              this.view == 3
                                 ? L.t("Most Downloaded")
                                 : (this.view == 4 ? L.t("Updates") : (this.homeTitle == null ? L.t("Marketplace") : this.homeTitle))
                           )
                     )
               )
         );
      this.text(var1, s, this.sx(84.0F), j1 / 2.0F, this.X(620.0F), this.ts * 1.25F, -13948117);
      this.topRight(var1, j1);
      if (this.menu) {
         this.sideMenu(var1, j1);
      }

      if (this.confirmDel != null) {
         this.confirmBox(var1);
      }

      if (this.note != null && System.currentTimeMillis() - this.noteAt < 4500L) {
         float f2 = this.font.width(this.note) * ZText.crisp(this.ts) + this.sx(40.0F);
         float f3 = this.sy(44.0F);
         float f4 = (i + this.W) / 2.0F - f2 / 2.0F;
         float f5 = this.H - f3 - this.sy(16.0F);
         var1.fill(Math.round(f4), Math.round(f5), Math.round(f4 + f2), Math.round(f5 + f3), -300016098);
         this.ctext(var1, this.note, (i + this.W) / 2.0F, f5 + f3 / 2.0F, f2, this.ts, -1);
      }

      ZWarn.render(var1, var2, var3);
   }

   private void topRight(GuiGraphicsExtractor var1, int var2) {
      int i = this.X(1446.0F);
      int j = this.X(48.0F);
      int k = this.X(1158.0F);
      int l = this.Y(10.0F);
      int i1 = this.Y(52.0F);
      boolean flag = this.results != null && this.open == null;
      if (!flag) {
         this.field(var1, k, l, i - j, i1, this.words, this.typing && !flag, L.t("Search..."), this.ts * 1.1F);
         this.hit(k, l, i - j, i1, () -> this.typing = true);
         boolean flag1 = this.over(i - j, l, i, i1);
         TogHover.storeSearchBtn(var1, i - j, l, i, i1, flag1 ? -2039584 : -3684409);
         TogHover.noEdge(this, var1, i - j, l, i, i1, -15856114, true);
         TogHover.noStrip(this, var1, i - j, l, i, i1, -657931, true, 1);
         int j1 = Math.round((i1 - l) * 0.55F);
         TogHover.noGlyph(var1, i - j + (j - j1) / 2, l + (i1 - l - j1) / 2, j1, -13948117);
         this.hit(i - j, l, i, i1, () -> {
            this.typing = false;
            this.runSearch(this.words);
         });
      }

      int i2 = flag ? i : this.X(1136.0F);
      int j2 = i2 - this.X(192.0F);
      int k1 = 0;
      double d0 = 0.0;

      try {
         for (Object object : (List)call(api(), "getStoreDownloads")) {
            if (!(Boolean)call(object, "over")) {
               k1++;
               d0 += (Double)call(object, "fraction");
            }
         }
      } catch (Throwable throwable) {
      }

      boolean flag3 = this.over(j2, l, i2, i1);
      var1.fill(j2, l, i2, i1, flag3 ? -10855846 : -11974327);
      if (k1 > 0) {
         var1.fill(j2, i1 - this.Y(4.0F), j2 + (int)Math.round((i2 - j2) * (d0 / k1)), i1, -9649335);
      }

      KxPatch.coinBox(var1, ZPlay.IC_IMPORT, new int[]{-1, -1, -1}, j2 + this.sx(10.0F), (l + i1) / 2.0F - this.sy(11.0F), this.sy(22.0F), j2, l, i2, i1, k1);
      KxPatch.coinText(
         this,
         var1,
         k1 > 0 ? L.t("Downloading") + " (" + k1 + ")" : L.t("Downloads"),
         j2 + this.sx(40.0F),
         (l + i1) / 2.0F,
         i2 - j2 - this.sx(46.0F),
         this.ts,
         -1
      );
      this.hit(j2, l, i2, i1, () -> BedCoins.open(this));
      if (!flag) {
         int k2 = this.X(924.0F);
         int l1 = this.X(726.0F);
         boolean flag2 = this.over(l1, l, k2, i1);
         var1.fill(l1, l, k2, i1, flag2 ? -10855846 : -11974327);
         KxPatch.libIcon(var1, ZEdit.IC_PACK, ZEdit.IC_PACK_P, l1 + this.sx(6.0F), l + this.sy(3.0F), i1 - l - this.sy(6.0F), l1, l, i1);
         this.text(var1, L.t("My Library"), l1 + this.sx(63.0F), (l + i1) / 2.0F, k2 - l1 - this.sx(67.0F), this.ts * 1.1F, -1);
         this.hit(l1, l, k2, i1, () -> this.menuAct(3));
      }
   }

   private boolean menuSel(int i) {
        if (open != null || results != null) return false;
        return switch (i) { case 0 -> view == V_HOME; case 1 -> view == V_UPDATES; case 3 -> view == V_LIBRARY; case 4 -> view == V_TOP; case 5 -> view == V_WISH; default -> false; };
    }

   private void menuAct(int i) {
        if (i == 2) { menu = true; catsOpen = !catsOpen; return; }
        menu = false; catsOpen = false; open = null; results = null; words = ""; typing = false; scroll = 0;
        switch (i) {
            case 0 -> { view = V_HOME; if (homeTitle != null || featured.isEmpty()) { homeTitle = null; kind = 0; loadHome(); } }
            case 1 -> { view = V_UPDATES; loadUpdates(); }
            case 3 -> { view = V_LIBRARY; loadLibrary(); }
            case 4 -> { view = V_TOP; loadTop(); }
            case 5 -> view = V_WISH;
        }
    }

   private void rail(GuiGraphicsExtractor g, int railW, int top) {
        int hx = X(36), hw = X(30), hy = Y(90);
        boolean hh = over(0, top, railW, Y(140));
        if (hh) g.fill(0, top, railW, Y(140), 0xFF48494A);
        for (int i = 0; i < 3; i++) g.fill(hx, hy + Y(i * 13), hx + hw, hy + Y(i * 13) + Math.max(2, Y(3)), 0xFFFFFFFF);
        hit(0, top, railW, Y(140), () -> { menu = !menu; catsOpen = false; });
        // Bedrock's thin scroll line on the rail
        int sl = X(80), sy0 = Y(152), sy1 = Y(140 + MENU_ICON.length * ROW);
        g.fill(sl, sy0, sl + Math.max(1, X(6)), sy1, 0xFF444444);
        g.fill(sl, sy0, sl + Math.max(1, X(6)), sy1 - Y(10), 0xFFB9B9B9);
        for (int i = 0; i < MENU_ICON.length; i++) {
            int y0 = Y(140 + i * ROW), y1 = Y(140 + (i + 1) * ROW);
            boolean hov = over(0, y0, X(76), y1);
            if (hov) g.fill(0, y0, X(76), y1, 0xFF48494A);
            railTile(g, i, X(35), (y0 + y1) / 2f, sy(38), hov);
            final int k = i;
            hit(0, y0, X(76), y1, () -> menuAct(k));
        }
    }

   private void railTile(GuiGraphicsExtractor var1, int var2, float var3, float var4, float var5, boolean var6) {
      KxFx.markNext(var6);
      int i = Math.round(var3 - var5 / 2.0F);
      int j = Math.round(var4 - var5 / 2.0F);
      int k = Math.round(var3 + var5 / 2.0F);
      int l = Math.round(var4 + var5 / 2.0F);
      if (!MarketRail.draw(var1, var2, i, j, k, l)) {
         var1.fill(i, j, k, l, MENU_BG[var2]);
         float f = (k - i) * 0.8F;
         ZKindIcon.drawIcon(var1, MENU_ICON[var2], MENU_PAL[var2], (i + k) / 2.0F - f / 2.0F, (j + l) / 2.0F - f / 2.0F, f);
      } else {
         float f1 = 0.0F;
      }

      this.edge(var1, i, j, k, l, var6 ? -1 : -15658735, false);
      KxFx.markNext(false);
   }

   private void sideMenu(GuiGraphicsExtractor g, int top) {
        int mw = X(428);
        g.fill(0, 0, W, top, 0x99000000);
        g.fill(mw, top, W, H, 0x99000000);
        g.fill(0, top, mw, H, 0xFF313233);
        vline(g, mw, top, H, 0xFF1E1E1E, true);
        int hx = X(36), hw = X(30), hy = Y(90);
        for (int i = 0; i < 3; i++) g.fill(hx, hy + Y(i * 13), hx + hw, hy + Y(i * 13) + Math.max(2, Y(3)), 0xFFFFFFFF);
        hit(0, top, mw, Y(140), () -> { menu = false; catsOpen = false; });
        for (int i = 0; i < MENU_ICON.length; i++) {
            int y0 = Y(140 + i * ROW), y1 = Y(140 + (i + 1) * ROW);
            boolean hov = over(0, y0, mw - X(14), y1), sel = (i == 2 && catsOpen) || menuSel(i);
            if (hov || sel) g.fill(0, y0, mw - X(14), y1, 0xFF48494A);
            railTile(g, i, sx(41), (y0 + y1) / 2f, sy(36), false);
            text(g, L.t(MENU_NAMES[i]), sx(72), (y0 + y1) / 2f, mw - sx(120), ts * 1.3f, 0xFFFFFFFF);
            if (i == 2) {   // Bedrock's ">" on Categories
                int cx = X(380), cy = (y0 + y1) / 2, a = Y(9);
                for (int q = 0; q < a; q++) { g.fill(cx + q, cy - a + q, cx + q + 2, cy - a + q + 2, 0xFFFFFFFF); g.fill(cx + q, cy + a - q - 2, cx + q + 2, cy + a - q, 0xFFFFFFFF); }
            }
            final int k = i;
            hit(0, y0, mw - X(14), y1, () -> menuAct(k));
        }
        // Bedrock's "Go to Dressing Room" at the bottom
        int by1 = H - Y(14), by0 = by1 - Y(64);
        boolean bh = over(X(22), by0, mw - X(22), by1);
        g.fill(X(22), by0, mw - X(22), by1, bh ? 0xFF5A5B5C : 0xFF48494A);
        edge(g, X(22), by0, mw - X(22), by1, bh ? 0xFFFFFFFF : 0xFF1E1E1E, true);
        strip(g, X(22), by0, mw - X(22), by1, 0xFF6D6E70, true, 1);
        ctext(g, L.t("Go to Dressing Room"), mw / 2f, (by0 + by1) / 2f, mw - X(60), ts * 1.3f, 0xFFFFFFFF);
        hit(X(22), by0, mw - X(22), by1, () -> { menu = false; minecraft.gui.setScreen(ZWardrobe.open(this)); });
        // Hotwire's own screen stays one click away (its author asked us to keep its UI reachable)
        int hy1 = by0 - Y(12), hy0 = hy1 - Y(64);
        boolean hh2 = over(X(22), hy0, mw - X(22), hy1);
        g.fill(X(22), hy0, mw - X(22), hy1, hh2 ? 0xFF5A5B5C : 0xFF48494A);
        edge(g, X(22), hy0, mw - X(22), hy1, hh2 ? 0xFFFFFFFF : 0xFF1E1E1E, true);
        strip(g, X(22), hy0, mw - X(22), hy1, 0xFF6D6E70, true, 1);
        ctext(g, L.t("Open Hotwire"), mw / 2f, (hy0 + hy1) / 2f, mw - X(60), ts * 1.3f, 0xFFFFFFFF);
        hit(X(22), hy0, mw - X(22), hy1, () -> { menu = false; openHotwire(); });
        // Categories: the sections, in a second panel
        if (catsOpen) {
            int c0 = mw, c1 = mw + X(366);
            g.fill(c0, top, c1, H, 0xFF48494A);
            g.fill(c0, top, c1, Y(140), 0xFF313233);
            for (int i = 0; i < 3; i++) g.fill(c0 + hx, hy + Y(i * 13), c0 + hx + hw, hy + Y(i * 13) + Math.max(2, Y(3)), 0xFFFFFFFF);
            for (int i = 0; i < 4; i++) {
                int y0 = Y(140 + i * ROW), y1 = Y(140 + (i + 1) * ROW);
                boolean hov = over(c0, y0, c1, y1);
                if (hov || (view == V_HOME && homeTitle != null && kind == i)) g.fill(c0, y0, c1, y1, 0xFF5A5B5C);
                text(g, cut(kindName(i), X(330), ts * 1.3f), c0 + sx(24), (y0 + y1) / 2f, X(330), ts * 1.3f, 0xFFFFFFFF);
                final int k = i;
                hit(c0, y0, c1, y1, () -> { homeTitle = kindName(k); pickKind(k); });
            }
        }
        hit(catsOpen ? mw + X(366) : mw, top, W, H, () -> { menu = false; catsOpen = false; });   // a click outside closes it
    }

   private void pickKind(int k) {
        catList = null; filterCat = null; filterOpen = false;
        menu = false; catsOpen = false; open = null; results = null; words = ""; typing = false; view = V_HOME;
        if (k != kind || featured.isEmpty()) { kind = k; loadHome(); }
        scroll = 0;
    }

   private float home(GuiGraphicsExtractor var1, int var2, int var3, float var4, int var5) {
      int i = Math.round(var4);
      if (this.error != null && this.featured.isEmpty() && !this.loading) {
         this.ctext(var1, L.t("Couldn't open Hotwire's store"), (var2 + var3) / 2.0F, i + this.sy(60.0F), var3 - var2, this.ts * 1.2F, -1);
         this.ctext(var1, this.error, (var2 + var3) / 2.0F, i + this.sy(100.0F), var3 - var2, this.ts, -5197648);
         this.ctext(
            var1,
            L.t("Open Hotwire once (My Library) to accept its store, then try again"),
            (var2 + var3) / 2.0F,
            i + this.sy(140.0F),
            var3 - var2,
            this.ts,
            -5197648
         );
         int k2 = Math.round((var2 + var3) / 2.0F - this.sx(150.0F));
         int l2 = k2 + this.X(300.0F);
         int i3 = i + this.Y(170.0F);
         int k3 = i3 + this.Y(54.0F);
         this.button(var1, k2, i3, l2, k3, this.over(k2, i3, l2, k3), false);
         this.ctext(var1, L.t("Retry"), (k2 + l2) / 2.0F, (i3 + k3) / 2.0F - 2.0F, l2 - k2, this.ts * 1.1F, -14803426);
         this.hit(k2, i3, l2, k3, this::loadHome);
         return i + this.sy(260.0F);
      } else {
         float f = (var3 - var2) / this.sx(1314.0F);
         int j = var2 + Math.round(this.sx(782.0F) * f);
         int k = i + this.Y(441.0F);
         if (!this.featured.isEmpty()) {
            ZStore.Item zstore$item = this.featured.get(0);
            boolean flag = this.over(var2, Math.max(i, var5), j, k);
            this.edge(var1, var2, i, j, k, flag ? -1 : -14803426, false);
            this.art(var1, zstore$item, var2, i, j, k);
            int l = var2 + Math.round(this.sx(422.0F) * f);
            int i1 = k - this.Y(118.0F);
            var1.fill(l, i1, j, k, -934457024);
            this.text(
               var1, this.cut(zstore$item.name, j - l - this.sx(16.0F), this.ts * 1.3F), l + this.sx(8.0F), i1 + this.sy(24.0F), j - l, this.ts * 1.3F, -1
            );
            this.text(
               var1,
               this.cut(L.t("By ") + zstore$item.author, j - l - this.sx(20.0F), this.ts * 1.15F),
               l + this.sx(8.0F),
               i1 + this.sy(58.0F),
               j - l,
               this.ts * 1.15F,
               -5197648
            );
            this.text(var1, "↓ " + count(zstore$item.downloads), l + this.sx(8.0F), i1 + this.sy(94.0F), j - l, this.ts * 1.15F, -5197648);
            String s = L.t("Free");
            this.text(var1, s, j - this.sx(10.0F) - this.font.width(s) * ZText.crisp(this.ts * 1.2F), i1 + this.sy(94.0F), j - l, this.ts * 1.2F, -7846);
            String s1 = this.stateLabel(zstore$item);
            this.badge(var1, s1 != null ? s1 : kindName(zstore$item.kind), var2 + this.ep2(), k - this.ep2(), -998095);
            this.hit(var2, Math.max(i, var5), j, k, () -> this.openItem(zstore$item));

            for (int j1 = 1; j1 < Math.min(5, this.featured.size()); j1++) {
               int k1 = (j1 - 1) % 2;
               int l1 = (j1 - 1) / 2;
               int i2 = j + Math.round(this.sx(14.0F) * f) + k1 * Math.round(this.sx(266.0F) * f);
               int j2 = i + l1 * this.Y(228.0F);
               this.tile(var1, this.featured.get(j1), i2, j2, i2 + Math.round(this.sx(252.0F) * f), j2 + this.Y(214.0F), var5, this.H);
            }
         } else {
            var1.fill(var2, i, var3, k, 1073741824);
            this.ctext(var1, L.t("Loading..."), (var2 + var3) / 2.0F, (i + k) / 2.0F, var3 - var2, this.ts * 1.2F, -1);
         }

         i = k + this.Y(36.0F);
         int j3 = (var3 - var2 - this.X(42.0F)) / 4;
         int l3 = this.Y(84.0F);

         for (int i4 = 0; i4 < 4; i4++) {
            int j4 = var2 + i4 * (j3 + this.X(14.0F));
            int k4 = j4 + j3;
            boolean flag1 = this.over(j4, Math.max(i, var5), k4, i + l3);
            this.button(var1, j4, i, k4, i + l3, flag1, false);
            float f1 = l3 * 0.62F;
            KxFx.kindIcon(var1, KIND_ICON[i4], KIND_PAL[i4], j4 + this.sx(12.0F), i + (l3 - Math.max(2, l3 / 14)) / 2.0F - f1 / 2.0F, f1);
            List list1 = ZText.wrap(this.font, kindName(i4), k4 - j4 - f1 - this.sx(30.0F), this.ts * 1.25F);
            float f2 = this.sy(30.0F);
            float f3 = i + (l3 - Math.max(2, l3 / 14)) / 2.0F - (list1.size() - 1) * f2 / 2.0F;

            for (int l4 = 0; l4 < list1.size() && l4 < 2; l4++) {
               this.text(var1, (String)list1.get(l4), j4 + f1 + this.sx(22.0F), f3 + l4 * f2, k4 - j4, this.ts * 1.25F, flag1 ? -1 : -11908534);
            }

            int i5 = i4;
            this.hit(j4, Math.max(i, var5), k4, i + l3, () -> {
               this.homeTitle = kindName(i5);
               this.pickKind(i5);
            });
         }

         i += l3 + this.Y(16.0F);
         if (this.kind == 0 || this.homeTitle == null) {
            List list = localItems();
            if (!list.isEmpty()) {
               i = this.row(var1, var2, var3, i, var5, L.t("Orevista content"), list, this.localPage);
            }
         }

         for (Object[] aobject : this.rows) {
            i = this.row(var1, var2, var3, i, var5, (String)aobject[0], castItems(aobject[1]), (int[])aobject[2]);
         }

         if (this.rows.isEmpty() && !this.featured.isEmpty()) {
            i = this.row(
               var1, var2, var3, i, var5, kindName(this.kind), this.featured.subList(Math.min(5, this.featured.size()), this.featured.size()), new int[]{0}
            );
         }

         return i;
      }
   }

   @SuppressWarnings("unchecked")
    private static List<Item> castItems(Object o) { return (List<Item>) o; }

   private int row(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, List<ZStore.Item> var7, int[] var8) {
      if (var7.isEmpty()) {
         return var4;
      } else {
         this.text(var1, var6, var2 - this.sx(4.0F), var4 + this.sy(18.0F), var3 - var2, this.ts * 1.25F, -1);
         var4 += this.Y(42.0F);
         int i = this.X(68.0F);
         int j = this.Y(256.0F);
         byte b0 = 4;
         int k = Math.max(1, (var7.size() + b0 - 1) / b0);
         var8[0] = Math.max(0, Math.min(var8[0], k - 1));
         int l = var2 + i + this.X(10.0F);
         int i1 = var3 - i - this.X(10.0F);
         int j1 = this.X(10.0F);
         int k1 = (i1 - l - j1 * (b0 - 1)) / b0;

         for (int l1 = 0; l1 < 2; l1++) {
            int i2 = l1 == 0 ? var2 : var3 - i;
            int j2 = i2 + i;
            boolean flag = l1 == 0 ? var8[0] > 0 : var8[0] < k - 1;
            boolean flag1 = flag && this.over(i2, Math.max(var4, var5), j2, var4 + j);
            ZStoreArrow.panel(var1, i2, var4, j2, var4 + j, flag ? (flag1 ? -5197648 : -7631987) : -9539984);
            int k2 = var4 + j / 2;
            int l2 = this.Y(10.0F);

            for (int i3 = 0; i3 < l2; i3++) {
               int j3 = l1 == 0 ? i2 + i / 2 + l2 / 2 - i3 : i2 + i / 2 - l2 / 2 + i3;
               ZStoreArrow.skip(var1, j3, k2 - l2 + i3, j3 + 2, k2 - l2 + i3 + 2, flag ? -1 : -5197648);
               ZStoreArrow.skip(var1, j3, k2 + l2 - i3 - 2, j3 + 2, k2 + l2 - i3, flag ? -1 : -5197648);
            }

            if (flag) {
               int j5 = l1 == 0 ? -1 : 1;
               this.hit(i2, Math.max(var4, var5), j2, var4 + j, () -> var8[0] += j5);
            }
         }

         for (int k3 = 0; k3 < b0; k3++) {
            int i4 = var8[0] * b0 + k3;
            if (i4 >= var7.size()) {
               break;
            }

            int k4 = l + k3 * (k1 + j1);
            this.tile(var1, (ZStore.Item)var7.get(i4), k4, var4, k4 + k1, var4 + j, var5, this.H);
         }

         var4 += j + this.Y(10.0F);
         if (k > 1) {
            int l3 = Math.max(2, this.Y(5.0F));
            int j4 = this.Y(6.0F);
            int l4 = var3 - i - k * (l3 + j4);

            for (int i5 = 0; i5 < k; i5++) {
               var1.fill(l4 + i5 * (l3 + j4), var4, l4 + i5 * (l3 + j4) + l3, var4 + l3, i5 == var8[0] ? -1 : -8355712);
            }

            var4 += this.Y(12.0F);
         }

         return var4 + this.Y(16.0F);
      }
   }

   private float resultsPage(GuiGraphicsExtractor var1, int var2, int var3, float var4, int var5) {
      int i = Math.round(var4);
      int j = this.Y(86.0F);
      int k = this.X(90.0F);
      int l = this.X(6.0F);
      int i1 = var3 - 2 * k - 2 * l;
      this.field(var1, var2, i, i1, i + j, this.words, this.typing, L.t("Search..."), this.ts * 1.3F);
      ZFriends.drawCross(var1, i1 - this.X(36.0F), i + j / 2, this.Y(12.0F));
      this.hit(i1 - this.X(72.0F), Math.max(i, var5), i1, i + j, () -> {
         this.words = "";
         this.typing = true;
      });
      this.hit(var2, Math.max(i, var5), i1 - this.X(72.0F), i + j, () -> this.typing = true);

      for (int j1 = 0; j1 < 2; j1++) {
         int k1 = i1 + l + j1 * (k + l);
         int l1 = k1 + k;
         boolean flag = this.over(k1, Math.max(i, var5), l1, i + j);
         this.lightButton(var1, k1, i, l1, i + j, flag);
         float f = j * 0.62F;
         if (j1 == 0) {
            ZKindIcon.drawIcon(var1, FUNNEL, new int[]{-14796178, -12615706}, k1 + (k - f) / 2.0F - this.sx(4.0F), i + (j - f) / 2.0F, f);
            this.text(var1, this.filterCat == null ? "0" : "1", l1 - this.sx(22.0F), i + j - this.sy(22.0F), this.sx(20.0F), this.ts * 0.9F, -11908534);
            this.hit(k1, Math.max(i, var5), l1, i + j, () -> this.filterOpen = !this.filterOpen);
         } else {
            ZKindIcon.drawIcon(var1, SORT, new int[]{-2068448, -12615706}, k1 + (k - f) / 2.0F, i + (j - f) / 2.0F, f);
            this.hit(k1, Math.max(i, var5), l1, i + j, () -> {
               this.byDownloads = !this.byDownloads;
               this.sortResults();
            });
         }
      }

      i += j + this.Y(16.0F);
      int j3 = this.Y(80.0F);
      var1.fill(var2, i, var3, i + j3, -12039862);
      this.edge(var1, var2, i, var3, i + j3, -14803426, true);
      String s = this.resultsLoading > 0 && this.results.isEmpty()
         ? L.t("Searching...")
         : (this.resultsTotal > this.results.size() ? this.results.size() + "+" : String.valueOf(this.results.size()))
            + " "
            + L.t("Results")
            + ": \""
            + this.resultsFor
            + "\" "
            + (this.byDownloads ? L.t("by Downloads") : L.t("by Relevance"))
            + (this.filterCat != null ? " • " + prettyCat(this.filterCat) : "");
      this.text(
         var1,
         this.cut(s, var3 - var2 - this.sx(90.0F), this.ts * 1.3F),
         var2 + this.sx(10.0F),
         i + j3 / 2.0F,
         var3 - var2 - this.sx(80.0F),
         this.ts * 1.3F,
         -1
      );
      ZFriends.drawCross(var1, var3 - this.X(36.0F), i + j3 / 2, this.Y(12.0F));
      this.hit(var3 - this.X(72.0F), Math.max(i, var5), var3, i + j3, () -> {
         this.results = null;
         this.words = "";
         this.filterCat = null;
         this.scroll = 0.0F;
      });
      i += j3 + this.Y(20.0F);
      if (this.filterOpen) {
         i = this.filterList(var1, var2, var3, i, var5);
      }

      byte b0 = 4;
      l = this.X(10.0F);
      int k3 = (var3 - var2 - l * (b0 - 1)) / b0;
      int l3 = this.Y(290.0F);

      for (int i2 = 0; i2 < this.results.size(); i2++) {
         int j2 = i2 % b0;
         int k2 = i2 / b0;
         int l2 = var2 + j2 * (k3 + l);
         int i3 = i + k2 * (l3 + l);
         this.tile(var1, this.results.get(i2), l2, i3, l2 + k3, i3 + l3, var5, this.H);
      }

      i += (this.results.size() + b0 - 1) / b0 * (l3 + l);
      if (i - 2 * l3 < this.H) {
         this.moreResults();
      }

      if (this.resultsLoading > 0 && !this.results.isEmpty()) {
         this.ctext(var1, L.t("Loading..."), (var2 + var3) / 2.0F, i + this.sy(30.0F), var3 - var2, this.ts, -5197648);
         i += this.Y(60.0F);
      }

      return i;
   }

   private float itemPage(GuiGraphicsExtractor var1, int var2, int var3, float var4, int var5) {
      ZStore.Item zstore$item = this.open;
      int i = Math.round(var4);
      int j = var2 - this.X(4.0F);
      int k = j + this.X(460.0F);
      int l = i + this.Y(260.0F);
      this.edge(var1, j, i, k, l, -14803426, false);
      this.art(var1, zstore$item, j, i, k, l);
      float f = k + this.sx(12.0F);
      this.text(var1, this.cut(zstore$item.name, this.X(1010.0F) - f, this.ts * 1.5F), f, i + this.sy(18.0F), this.X(1010.0F) - f, this.ts * 1.5F, -1);
      if (zstore$item.author != null && !zstore$item.author.isBlank() && !zstore$item.author.equals("null")) {
         String s = L.t("By ") + zstore$item.author;
         this.text(var1, this.cut(s, this.X(1010.0F) - f, this.ts * 1.1F), f + this.sx(4.0F), i + this.sy(62.0F), this.X(1010.0F) - f, this.ts * 1.1F, -3092272);
         float f1 = Math.min(this.font.width(s) * ZText.crisp(this.ts * 1.1F), this.X(1010.0F) - f);
         this.hline(var1, Math.round(f + this.sx(4.0F)), i + this.Y(76.0F), Math.round(f + this.sx(4.0F) + f1), -3092272, false);
      }

      float f3 = this.sy(26.0F);
      ZKindIcon.drawIcon(var1, KIND_ICON[zstore$item.kind], KIND_PAL[zstore$item.kind], f, i + this.sy(117.0F) - f3 / 2.0F, f3);
      this.text(var1, kindName(zstore$item.kind), f + f3 + this.sx(6.0F), i + this.sy(117.0F), this.X(1010.0F) - f, this.ts * 1.1F, -1);
      String s7 = "↓ " + count(zstore$item.downloads) + " " + L.t("downloads");
      long i1 = -1L;

      try {
         if (this.project != null) {
            i1 = (Long)call(this.project, "followers");
         }
      } catch (Throwable throwable1) {
      }

      this.text(var1, s7 + (i1 >= 0L ? "   ♥ " + count(i1) : ""), f, i + this.sy(153.0F), this.X(1010.0F) - f, this.ts * 1.1F, -1);
      if (zstore$item.cats != null && !zstore$item.cats.isEmpty()) {
         this.text(
            var1,
            this.cut(String.join(", ", zstore$item.cats.stream().map(ZStore::prettyCat).toList()), this.X(1010.0F) - f, this.ts),
            f,
            i + this.sy(190.0F),
            this.X(1010.0F) - f,
            this.ts,
            -5197648
         );
      }

      int j1 = this.X(1032.0F);
      int k1 = this.X(1398.0F);
      int l1 = i + this.Y(4.0F);
      int i2 = this.Y(56.0F);
      String s1 = this.stateLabel(zstore$item);
      int j2 = this.packState(zstore$item);
      String s2 = zstore$item.kind == 0
         ? (
            zstore$item.queued
               ? L.t("Turns on after a restart")
               : (zstore$item.installed && zstore$item.update ? L.t("Update") : (zstore$item.installed ? L.t("Installed") : L.t("Get")))
         )
         : (j2 == 3 ? L.t("Deactivate") : (j2 == 2 ? L.t("Activate") : (j2 == 1 ? L.t("Downloading...") : L.t("Get"))));
      boolean flag = zstore$item.kind == 0 ? (!zstore$item.installed || zstore$item.update) && !zstore$item.queued : j2 != 1;
      Runnable runnable = () -> this.install(zstore$item);
      ZStore.Lib zstore$lib = this.openedLibFor == zstore$item ? this.openedLib : null;
      if (zstore$lib != null && (zstore$item.kind != 0 || !zstore$item.update)) {
         switch (zstore$lib.kind) {
            case 0:
               flag = zstore$lib.switchable;
               s2 = zstore$lib.switchable ? (Boolean.FALSE.equals(zstore$lib.on) ? L.t("Activate") : L.t("Deactivate")) : L.t("Always on");
               runnable = () -> {
                  this.switchMod(zstore$lib.id, Boolean.FALSE.equals(zstore$lib.on));
                  zstore$lib.on = Boolean.FALSE.equals(zstore$lib.on);
               };
               break;
            case 1:
               flag = true;
               s2 = L.t("@alt|Manage");
               runnable = this::openPacksScreen;
               break;
            case 2:
               flag = true;
               s2 = L.t("Open folder");
               runnable = () -> ZPrefs.openFolder(new File("shaderpacks"));
               break;
            default:
               flag = true;
               s2 = L.t("Open folder");
               runnable = () -> ZPrefs.openFolder(new File("datapacks"));
         }
      }

      boolean flag1 = flag && this.over(j1, Math.max(l1, var5), k1, l1 + i2);
      if (flag) {
         this.button(var1, j1, l1, k1, l1 + i2, flag1, true);
      } else {
         var1.fill(j1, l1, k1, l1 + i2, -7631987);
      }

      this.ctext(var1, s2, (j1 + k1) / 2.0F, l1 + (i2 - Math.max(2, i2 / 14)) / 2.0F, k1 - j1, this.ts * 1.4F, -1);
      if (flag) {
         this.hit(j1, Math.max(l1, var5), k1, l1 + i2, runnable);
      }

      int k2 = l1 + i2 + this.Y(14.0F);
      int l2 = this.Y(52.0F);
      boolean flag2 = this.over(j1, Math.max(k2, var5), k1, k2 + l2);
      this.button(var1, j1, k2, k1, k2 + l2, flag2, false);
      this.ctext(
         var1,
         zstore$item.local ? L.t("Open folder") : L.t("View on Modrinth"),
         (j1 + k1) / 2.0F,
         k2 + (l2 - Math.max(2, l2 / 14)) / 2.0F,
         k1 - j1,
         this.ts * 1.2F,
         flag2 ? -1 : -11908534
      );
      String s3 = new String[]{"mod", "resourcepack", "shader", "datapack"}[zstore$item.kind];
      if (zstore$item.local) {
         this.hit(j1, Math.max(k2, var5), k1, k2 + l2, () -> ZPrefs.openFolder(zstore$item.jar.getParent().toFile()));
      } else {
         this.hit(
            j1,
            Math.max(k2, var5),
            k1,
            k2 + l2,
            () -> this.openUrl("https://modrinth.com/" + s3 + "/" + (zstore$item.slug != null ? zstore$item.slug : zstore$item.id))
         );
      }

      String s4 = null;

      try {
         if (this.project != null) {
            List list = (List)call(this.project, "versions");
            if (!list.isEmpty()) {
               s4 = L.t("Version for your game: ") + call(list.get(0), "number");
            }
         }
      } catch (Throwable throwable) {
      }

      if (zstore$item.local) {
         s4 = (
               zstore$item.url != null && !Files.isRegularFile(zstore$item.jar)
                  ? L.t("Downloads from Orevista's link")
                  : L.t("File: ") + zstore$item.jar.getFileName()
            )
            + (zstore$item.deps.isEmpty() ? "" : "   " + L.t("Needs: ") + String.join(", ", zstore$item.deps));
      } else if (s4 == null && this.project == null) {
         s4 = L.t("Looking for the version for your game...");
      }

      if (s4 == null) {
         s4 = L.t("No version for your game");
      }

      int j4 = k2 + l2 + this.Y(10.0F);
      if (zstore$lib != null && zstore$lib.file != null) {
         int j3 = this.Y(52.0F);
         boolean flag3 = this.over(j1, Math.max(j4, var5), k1, j4 + j3);
         var1.fill(j1, j4, k1, j4 + j3, flag3 ? -3065286 : -5231066);
         this.edge(var1, j1, j4, k1, j4 + j3, flag3 ? -1 : -14803426, true);
         this.strip(var1, j1, j4, k1, j4 + j3, -9561579, false, 2);
         this.ctext(var1, L.t("Delete"), (j1 + k1) / 2.0F, j4 + j3 / 2.0F - 1.0F, k1 - j1, this.ts * 1.2F, -1);
         this.hit(j1, Math.max(j4, var5), k1, j4 + j3, () -> this.confirmDel = zstore$lib);
         j4 += j3 + this.Y(10.0F);
      }

      int i3 = this.Y(56.0F);
      boolean flag4 = wished(zstore$item);
      boolean flag5 = this.over(j1, Math.max(j4, var5), j1 + i3, j4 + i3);
      this.button(var1, j1, j4, j1 + i3, j4 + i3, flag5, false);
      float f2 = i3 * 0.6F;
      ZKindIcon.drawIcon(var1, HEART_I, flag4 ? HEART_P : new int[]{-14803426, -13948117, -11908534}, j1 + (i3 - f2) / 2.0F, j4 + (i3 - f2) / 2.0F - 1.0F, f2);
      this.hit(j1, Math.max(j4, var5), j1 + i3, j4 + i3, () -> {
         toggleWish(zstore$item);
         this.say(wished(zstore$item) ? L.t("Saved to your wish list") : L.t("Removed from your wish list"));
      });
      j4 += i3 + this.Y(10.0F);

      for (String s9 : ZText.wrap(this.font, s4, k1 - j1, this.ts)) {
         this.text(var1, s9, j1, j4 + this.sy(12.0F), k1 - j1, this.ts, -3092272);
         j4 += this.Y(26.0F);
      }

      int i4 = Math.max(l, j4) + this.Y(28.0F);
      this.vline(var1, this.X(1014.0F), i, i4, -12562614, false);
      this.hline(var1, var2, i4, var3, -12562614, false);
      i = i4 + this.Y(14.0F);
      String s8 = bodies.get(zstore$item.id);
      String s10 = this.longDesc && s8 != null ? s8 : (zstore$item.desc == null ? "" : zstore$item.desc);
      int k4 = this.X(214.0F);
      List<String> object = new ArrayList<>();

      for (String s5 : s10.split("\n")) {
         object.addAll(ZText.wrap(this.font, s5, var3 - var2 - k4 - this.X(40.0F), this.ts * 1.05F));
      }

      flag5 = !this.longDesc && object.size() > 2;
      if (!this.longDesc && object.size() > 1) {
         object = List.of(this.cut(object.get(0) + " " + object.get(1), var3 - var2 - k4 - this.X(40.0F), this.ts * 1.05F));
      }

      int l4 = this.Y(28.0F);
      int i5 = Math.max(this.Y(76.0F), object.size() * l4 + this.Y(28.0F));
      var1.fill(var2, i, var3, i + i5, -14803426);
      this.edge(var1, var2, i, var3, i + i5, -7631987, true);
      var1.fill(var2 + this.X(8.0F), i + this.Y(8.0F), var3 - k4 - this.X(4.0F), i + i5 - this.Y(8.0F), -16119288);
      int j5 = i + this.Y(24.0F);

      for (String s6 : object) {
         if (j5 > var5 - l4 && j5 < this.H + l4) {
            this.text(var1, s6, var2 + this.sx(18.0F), j5, var3 - var2 - k4, this.ts * 1.05F, -1);
         }

         j5 += l4;
      }

      if (s8 != null && (s8.length() > (zstore$item.desc == null ? 0 : zstore$item.desc.length()) || flag5 || this.longDesc)) {
         int k5 = var3 - k4 + this.X(4.0F);
         int l5 = var3 - this.X(14.0F);
         int k3 = i + this.Y(12.0F);
         int l3 = Math.min(i + i5 - this.Y(12.0F), k3 + this.Y(56.0F));
         boolean flag6 = this.over(k5, Math.max(k3, var5), l5, l3);
         var1.fill(k5, k3, l5, l3, flag6 ? -10855846 : -11908534);
         this.edge(var1, k5, k3, l5, l3, -3750202, true);
         this.ctext(var1, this.longDesc ? L.t("Show less") : L.t("Show more"), (k5 + l5) / 2.0F, (k3 + l3) / 2.0F, l5 - k5, this.ts * 1.2F, -5197648);
         this.hit(k5, Math.max(k3, var5), l5, l3, () -> this.longDesc = !this.longDesc);
      }

      i += i5 + this.Y(10.0F);
      var1.fill(var2, i, var3, i + Math.max(2, this.Y(3.0F)), -12562614);
      i += this.Y(20.0F);
      if (this.related == null || this.relatedFor != zstore$item) {
         this.relatedFor = zstore$item;
         this.related = new ArrayList<>();
         this.relatedPage[0] = 0;
         List list1 = this.related;
         if (zstore$item.local) {
            for (ZStore.Item zstore$item1 : localItems()) {
               if (!zstore$item1.id.equals(zstore$item.id)) {
                  list1.add(zstore$item1);
               }
            }

            this.search(zstore$item.kind, "", null, 0, (var2x, var3x) -> {
               for (ZStore.Item zstore$item2 : var2x) {
                  if (!zstore$item2.id.equals(zstore$item.id)) {
                     list1.add(zstore$item2);
                  }
               }
            });
         } else {
            String s11 = zstore$item.cats != null && !zstore$item.cats.isEmpty() ? zstore$item.cats.get(0) : null;
            this.search(zstore$item.kind, "", s11, 0, (var2x, var3x) -> {
               for (ZStore.Item zstore$item2 : var2x) {
                  if (!zstore$item2.id.equals(zstore$item.id)) {
                     list1.add(zstore$item2);
                  }
               }
            });
         }
      }

      i = this.row(var1, var2, var3, i, var5, L.t("Related Items"), this.related, this.relatedPage);
      return i;
   }

   private static java.nio.file.Path wishFile() { return java.nio.file.Path.of("config", "orevista", "deseos.txt"); }

   private static List<Item> wishItems() {
        if (wish == null) {
            wish = new ArrayList<>();
            try {
                for (String l : java.nio.file.Files.readAllLines(wishFile(), java.nio.charset.StandardCharsets.UTF_8)) {
                    String[] p = l.split("\t", -1);
                    if (p.length < 7) continue;
                    Item i = new Item();
                    i.kind = Integer.parseInt(p[0]); i.id = p[1]; i.slug = p[2]; i.name = p[3]; i.author = p[4]; i.icon = p[5];
                    try { i.downloads = Long.parseLong(p[6]); } catch (Throwable ignored) {}
                    i.desc = p.length > 7 ? p[7] : "";
                    wish.add(i);
                }
            } catch (Throwable ignored) {}
        }
        return wish;
    }

   private static boolean wished(Item it) { for (Item w : wishItems()) if (w.id.equals(it.id)) return true; return false; }

   private static void toggleWish(Item it) {
        List<Item> w = wishItems();
        if (!w.removeIf(x -> x.id.equals(it.id))) w.add(0, it);
        StringBuilder b = new StringBuilder();
        for (Item i : w) b.append(i.kind).append('\t').append(i.id).append('\t').append(i.slug).append('\t').append(clean(i.name)).append('\t')
            .append(clean(i.author)).append('\t').append(i.icon == null ? "" : i.icon).append('\t').append(i.downloads).append('\t').append(clean(i.desc)).append('\n');
        try { java.nio.file.Files.createDirectories(wishFile().getParent()); java.nio.file.Files.writeString(wishFile(), b.toString(), java.nio.charset.StandardCharsets.UTF_8); }
        catch (Throwable t) { System.out.println("[Orevista/Store] wish list " + t); }
    }

   private static String clean(String s) { return s == null ? "" : s.replace('\t', ' ').replace('\n', ' '); }

   private void loadTop() {
        topItems.clear();
        final int k = kind;
        for (int page = 0; page < 3; page++)
            search(k, "", null, page * 20, (list, total) -> { topItems.addAll(list); topItems.sort((a, b) -> Long.compare(b.downloads, a.downloads)); });
    }

   /** A plain page of tiles, four to a row (wish list, most downloaded). */
    private float gridPage(GuiGraphicsExtractor g, int cx0, int cx1, float yf, int clipTop, List<Item> items, String empty) {
        int y = Math.round(yf);
        if (items.isEmpty()) {
            for (String l : ZText.wrap(font, empty, cx1 - cx0 - X(80), ts * 1.2f)) { ctext(g, l, (cx0 + cx1) / 2f, y + sy(60), cx1 - cx0, ts * 1.2f, 0xFFFFFFFF); y += Y(32); }
            return y + Y(80);
        }
        int per = 4, gap = X(10), tw = (cx1 - cx0 - gap * (per - 1)) / per, th = Y(290);
        for (int i = 0; i < items.size(); i++) {
            int c = i % per, r = i / per, x0 = cx0 + c * (tw + gap), y0 = y + r * (th + gap);
            tile(g, items.get(i), x0, y0, x0 + tw, y0 + th, clipTop, H);
        }
        return y + ((items.size() + per - 1) / per) * (th + gap);
    }

   @SuppressWarnings("unchecked")
    private void loadUpdates() {
        updates = null; updatesError = null;
        try {
            java.util.concurrent.CompletableFuture<Object> f = (java.util.concurrent.CompletableFuture<Object>) call(api(), "checkUpdates");
            f.whenComplete((r, err) -> later(() -> {
                List<Object[]> out = new ArrayList<>();
                try {
                    if (err != null) throw err;
                    Object fail = call(r, "failure");
                    if (fail != null) updatesError = String.valueOf(fail);
                    for (Object u : (List<?>) call(r, "updates"))
                        out.add(new Object[] { call(u, "id"), call(u, "name"), call(u, "installedVersion"), call(u, "newVersion"), call(u, "projectId") });
                } catch (Throwable t) { updatesError = String.valueOf(t); }
                updates = out;
            }));
        } catch (Throwable t) { updatesError = String.valueOf(t); updates = List.of(); }
    }

   private float updatesPage(GuiGraphicsExtractor var1, int var2, int var3, float var4, int var5) {
      int i = Math.round(var4);
      if (this.updates == null) {
         this.ctext(var1, L.t("Checking for updates..."), (var2 + var3) / 2.0F, i + this.sy(60.0F), var3 - var2, this.ts * 1.2F, -1);
         return i + this.Y(120.0F);
      } else if (this.updates.isEmpty()) {
         this.ctext(
            var1,
            this.updatesError != null ? this.updatesError : L.t("Everything is up to date"),
            (var2 + var3) / 2.0F,
            i + this.sy(60.0F),
            var3 - var2,
            this.ts * 1.2F,
            -1
         );
         return i + this.Y(120.0F);
      } else {
         int j = this.Y(96.0F);

         for (Object[] aobject : this.updates) {
            boolean flag = this.over(var2, Math.max(i, var5), var3, i + j);
            var1.fill(var2, i, var3, i + j, flag ? -10855588 : -11908534);
            this.edge(var1, var2, i, var3, i + j, -14803426, true);
            ZFriends.Tex zfriends$tex = modIcon((String)aobject[0]);
            int k = j - this.Y(20.0F);
            if (zfriends$tex != null) {
               ZPlay.drawCover(var1, zfriends$tex.id(), var2 + this.X(10.0F), i + this.Y(10.0F), k, k, zfriends$tex.w(), zfriends$tex.h());
            } else {
               ZKindIcon.drawIcon(var1, ZEdit.IC_PACK, ZEdit.IC_PACK_P, var2 + this.sx(10.0F), i + this.sy(10.0F), k);
            }

            this.text(var1, String.valueOf(aobject[1]), var2 + k + this.sx(24.0F), i + j * 0.35F, var3 - var2 - this.X(400.0F), this.ts * 1.2F, -1);
            this.text(var1, aobject[2] + "  →  " + aobject[3], var2 + k + this.sx(24.0F), i + j * 0.7F, var3 - var2 - this.X(400.0F), this.ts, -5197648);
            int l = var3 - this.X(14.0F);
            int i1 = l - this.X(230.0F);
            int j1 = i + this.Y(18.0F);
            int k1 = i + j - this.Y(18.0F);
            boolean flag1 = this.over(i1, Math.max(j1, var5), l, k1);
            this.button(var1, i1, j1, l, k1, flag1, true);
            this.ctext(var1, L.t("Update"), (i1 + l) / 2.0F, (j1 + k1) / 2.0F - 1.0F, l - i1, this.ts * 1.2F, -1);
            String s = (String)aobject[0];
            this.hit(i1, Math.max(j1, var5), l, k1, () -> {
               ZStore.Item zstore$item = new ZStore.Item();
               zstore$item.id = s;
               zstore$item.kind = 0;
               zstore$item.installed = true;
               zstore$item.update = true;
               zstore$item.name = String.valueOf(aobject[1]);
               this.install(zstore$item);
            });
            i += j + this.Y(10.0F);
         }

         return i;
      }
   }

   private void loadLibrary() {
        List<Lib> out = new ArrayList<>();
        java.nio.file.Path game = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
        java.nio.file.Path modsDir = game.resolve("mods");
        // Hotwire knows which mods can be switched off, and the ones it has switched off
        Map<String, Object[]> hw = new java.util.HashMap<>();
        try { for (Object m : (List<?>) call(api(), "getMods")) hw.put(String.valueOf(call(m, "id")), new Object[] { call(m, "on"), call(m, "switchable"), call(m, "name"), call(m, "version"), call(m, "library") }); }
        catch (Throwable t) { System.out.println("[Orevista/Store] library " + t); }
        java.util.Set<String> seen = new java.util.HashSet<>();
        Map<String, java.io.File> offJars = new java.util.HashMap<>();   // mod id -> its .jar.disabled
        java.io.File[] offs = modsDir.toFile().listFiles((d, n) -> n.endsWith(".jar.disabled"));
        if (offs != null) for (java.io.File f : offs) { String id = jarModId(f); if (id != null) offJars.put(id, f); }
        // only the jars you put in the mods folder (not the game, Java, Fabric Loader or the mods packed inside other mods)
        for (net.fabricmc.loader.api.ModContainer c : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods()) {
            try {
                if (c.getContainingMod().isPresent()) continue;
                List<java.nio.file.Path> ps = c.getOrigin().getPaths();
                if (ps.size() != 1) continue;
                java.nio.file.Path p = ps.get(0).toAbsolutePath().normalize();
                if (!modsDir.equals(p.getParent())) continue;
                var md = c.getMetadata();
                Lib l = new Lib();
                l.kind = 0; l.id = md.getId(); l.mod = c; l.file = p.toFile();
                if (!l.file.exists() && offJars.containsKey(l.id)) l.file = offJars.get(l.id);   // turned off while the game runs
                l.name = md.getName() == null || md.getName().isBlank() ? md.getId() : md.getName();
                List<String> au = new ArrayList<>(); md.getAuthors().forEach(a -> au.add(a.getName()));
                l.sub = au.isEmpty() ? "v" + md.getVersion().getFriendlyString() : L.t("By ") + String.join(", ", au);
                l.iconPath = md.getIconPath(64).orElse(null);
                Object[] h = hw.get(l.id);
                l.on = h == null || Boolean.TRUE.equals(h[0]);
                l.switchable = h != null && Boolean.TRUE.equals(h[1]);
                out.add(l); seen.add(l.id);
            } catch (Throwable ignored) {}
        }
        // switched off by Hotwire: not loaded, so only Hotwire still lists them
        for (var e : hw.entrySet()) {
            Object[] h = e.getValue();
            if (seen.contains(e.getKey()) || Boolean.TRUE.equals(h[0]) || Boolean.TRUE.equals(h[4])) continue;
            Lib l = new Lib();
            l.kind = 0; l.id = e.getKey(); l.name = String.valueOf(h[2]); l.sub = "v" + h[3]; l.on = false; l.switchable = Boolean.TRUE.equals(h[1]);
            l.file = offJars.get(l.id);
            out.add(l);
        }
        // resource packs: the resourcepacks folder, on when options.txt lists them
        java.util.Set<String> active = new java.util.HashSet<>();
        try {
            for (String line : java.nio.file.Files.readAllLines(game.resolve("options.txt")))
                if (line.startsWith("resourcePacks:")) for (var e : com.google.gson.JsonParser.parseString(line.substring(14)).getAsJsonArray()) active.add(e.getAsString());
        } catch (Throwable ignored) {}
        java.io.File[] rps = game.resolve("resourcepacks").toFile().listFiles(f -> f.isDirectory() || f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".zip"));
        if (rps != null) for (java.io.File f : rps) {
            Lib l = new Lib();
            l.kind = 1; l.file = f; l.id = f.getName(); l.name = f.getName().replaceFirst("(?i)\\.zip$", "");
            l.on = active.contains("file/" + f.getName());
            l.sub = packDescription(f);
            out.add(l);
        }
        // shader packs: the shaderpacks folder, on when Iris has it loaded
        String irisPack = null; boolean irisOn = false;
        try {
            java.util.Properties pr = new java.util.Properties();
            try (var in = java.nio.file.Files.newInputStream(game.resolve("config").resolve("iris.properties"))) { pr.load(in); }
            irisPack = pr.getProperty("shaderPack"); irisOn = !"false".equalsIgnoreCase(pr.getProperty("enableShaders", "true"));
        } catch (Throwable ignored) {}
        java.io.File[] sps = game.resolve("shaderpacks").toFile().listFiles(f -> f.isDirectory() || f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".zip"));
        if (sps != null) for (java.io.File f : sps) {
            Lib l = new Lib();
            l.kind = 2; l.file = f; l.id = f.getName(); l.name = f.getName().replaceFirst("(?i)\\.zip$", "");
            l.on = irisOn && f.getName().equals(irisPack);
            l.sub = kindName(2);
            out.add(l);
        }
        // data packs that apply to every world (a "datapacks" folder, when a mod keeps one)
        java.io.File[] dps = game.resolve("datapacks").toFile().listFiles(f -> f.isDirectory() || f.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".zip"));
        if (dps != null) for (java.io.File f : dps) {
            Lib l = new Lib();
            l.kind = 3; l.file = f; l.id = f.getName(); l.name = f.getName().replaceFirst("(?i)\\.zip$", ""); l.sub = packDescription(f);
            out.add(l);
        }
        out.removeIf(l -> ZTrash.pending(l.file) || (l.kind == 0 && ZTrash.isDeleted(l.id)));
        lib = out;
    }

   /** The mod id in a jar's fabric.mod.json (works on .jar.disabled too). */
    private static String jarModId(java.io.File f) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) {
            var e = z.getEntry("fabric.mod.json");
            if (e == null) return null;
            var o = com.google.gson.JsonParser.parseString(new String(z.getInputStream(e).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            return o.has("id") ? o.get("id").getAsString() : null;
        } catch (Throwable t) { return null; }
    }

   /** The icon named in a jar's fabric.mod.json (a path, or the biggest of several sizes). */
    private static BufferedImage jarIcon(java.io.File f) {
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) {
            var e = z.getEntry("fabric.mod.json");
            if (e == null) return null;
            var o = com.google.gson.JsonParser.parseString(new String(z.getInputStream(e).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            if (!o.has("icon")) return null;
            var ic = o.get("icon");
            String path = null;
            if (ic.isJsonPrimitive()) path = ic.getAsString();
            else if (ic.isJsonObject()) { int best = -1; for (var en : ic.getAsJsonObject().entrySet()) { int sz; try { sz = Integer.parseInt(en.getKey()); } catch (Exception x) { sz = 0; } if (sz > best) { best = sz; path = en.getValue().getAsString(); } } }
            if (path == null) return null;
            var ie = z.getEntry(path.startsWith("/") ? path.substring(1) : path);
            return ie == null ? null : javax.imageio.ImageIO.read(z.getInputStream(ie));
        } catch (Throwable t) { return null; }
    }

   /** The first line of a pack's pack.mcmeta description. */
    private static String packDescription(java.io.File f) {
        try {
            String js = null;
            if (f.isDirectory()) { java.io.File m = new java.io.File(f, "pack.mcmeta"); if (m.isFile()) js = java.nio.file.Files.readString(m.toPath()); }
            else try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) { var e = z.getEntry("pack.mcmeta"); if (e != null) js = new String(z.getInputStream(e).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8); }
            if (js != null) {
                var d = com.google.gson.JsonParser.parseString(js).getAsJsonObject().getAsJsonObject("pack").get("description");
                String s = d.isJsonPrimitive() ? d.getAsString() : d.isJsonObject() && d.getAsJsonObject().has("text") ? d.getAsJsonObject().get("text").getAsString() : "";
                s = s.replaceAll("§.", "").split("\n")[0].trim();
                if (!s.isEmpty()) return s;
            }
        } catch (Throwable ignored) {}
        return kindName(1);
    }

   /** A picture made on a worker thread (read from a file, or found on Modrinth), cached under key. */
    private static ZFriends.Tex picFrom(String key, java.util.concurrent.Callable<BufferedImage> src) {
        Object o = pics.get(key);
        if (o instanceof ZFriends.Tex t) return t;
        if (o instanceof BufferedImage img) {
            try { ZFriends.Tex t = ZFriends.upload(img, "store/" + (seq++)); pics.put(key, t); return t; } catch (Throwable t) { pics.put(key, Boolean.FALSE); return null; }
        }
        if (o != null) return null;
        pics.put(key, "loading");
        FETCH.submit(() -> {
            try { BufferedImage img = src.call(); pics.put(key, img == null ? Boolean.FALSE : img); }
            catch (Throwable t) { pics.put(key, Boolean.FALSE); }
        });
        return null;
    }

   /** The icon of something you have: the mod's own icon, the pack's pack.png, else its Modrinth icon (found by the file's hash). */
    private static ZFriends.Tex libIcon(Lib l) {
        return picFrom(l.key(), () -> {
            BufferedImage img = null;
            try {
                if (l.mod != null && l.iconPath != null) {
                    java.nio.file.Path p = l.mod.findPath(l.iconPath).orElse(null);
                    if (p != null) try (var in = java.nio.file.Files.newInputStream(p)) { img = javax.imageio.ImageIO.read(in); }
                }
                if (img == null && l.kind == 0 && l.file != null && l.file.isFile()) img = jarIcon(l.file);
                else if (l.kind != 0 && l.file != null) {
                    if (l.file.isDirectory()) { java.io.File pp = new java.io.File(l.file, "pack.png"); if (pp.isFile()) img = javax.imageio.ImageIO.read(pp); }
                    else try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(l.file)) { var e = z.getEntry("pack.png"); if (e != null) img = javax.imageio.ImageIO.read(z.getInputStream(e)); }
                }
            } catch (Throwable ignored) {}
            if (img == null && l.file != null && l.file.isFile()) img = modrinthIcon(l);
            return img == null ? null : shrink(img);
        });
    }

   /** The project's featured picture on Modrinth (what the store tiles show), once the file's project is known. */
    private static ZFriends.Tex libBanner(Lib l) {
        if (l.file == null || !l.file.isFile()) return null;
        String k = l.key(), pid = libPid.get(k);
        if (pid == null) { if (libAsked.add(k)) FETCH.submit(() -> modrinthProject(l)); return null; }
        if (pid.isEmpty()) return null;
        Item it = libArt.computeIfAbsent(pid, x -> { Item i = new Item(); i.id = x; return i; });
        String b = banners.get(pid);
        ZFriends.Tex t = art(it);
        return b != null && !b.isEmpty() && !b.equals("...") ? t : null;
    }

   /** Asks Modrinth which project a file belongs to (by its SHA-1); remembers the project and returns its icon. */
    private static BufferedImage modrinthIcon(Lib l) throws Exception {
        String pid = modrinthProject(l);
        if (pid.isEmpty()) return null;
        var p = com.google.gson.JsonParser.parseString(new String(get("https://api.modrinth.com/v2/project/" + pid), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        if (p.has("icon_url") && !p.get("icon_url").isJsonNull()) return decode(get(p.get("icon_url").getAsString()));
        return null;
    }

   private static String modrinthProject(Lib l) {
        String k = l.key(), known = libPid.get(k);
        if (known != null) return known;
        String pid = "";
        try {
            if (l.file != null && l.file.isFile() && l.file.length() < 300_000_000L) {
                java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
                try (var in = new java.io.FileInputStream(l.file)) { byte[] b = new byte[65536]; int n; while ((n = in.read(b)) > 0) md.update(b, 0, n); }
                StringBuilder hex = new StringBuilder();
                for (byte x : md.digest()) hex.append(String.format("%02x", x));
                var v = com.google.gson.JsonParser.parseString(new String(get("https://api.modrinth.com/v2/version_file/" + hex + "?algorithm=sha1"), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                pid = v.get("project_id").getAsString();
            }
        } catch (Throwable ignored) {}
        if (l.file != null && l.file.isFile()) libPid.put(k, pid);   // no file to ask about yet: ask again later
        return pid;
    }

   /** A tile was clicked: its page in the store, when Modrinth knows it. */
    private void openLib(Lib l) {
        say(L.t("Searching…"));
        FETCH.submit(() -> {
            String p = modrinthProject(l);
            Item it = p.isEmpty() ? null : libItem(l, p);
            later(() -> {
                if (it == null) { say(L.t("Not on Modrinth")); return; }
                note = null;
                openedLib = l; openedLibFor = it;
                openItem(it);
            });
        });
    }

   /** The store item for something you have: Modrinth's own name, author, picture, text and downloads. */
    private static Item libItem(Lib l, String pid) {
        Item it = new Item();
        it.id = pid; it.name = l.name; it.kind = l.kind; it.installed = true;
        try {
            String facets = java.net.URLEncoder.encode("[[\"project_id:" + pid + "\"]]", java.nio.charset.StandardCharsets.UTF_8);
            var o = com.google.gson.JsonParser.parseString(new String(get("https://api.modrinth.com/v2/search?facets=" + facets), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            var hits = o.getAsJsonArray("hits");
            if (hits != null && hits.size() > 0) {
                var h = hits.get(0).getAsJsonObject();
                if (h.has("title")) it.name = h.get("title").getAsString();
                if (h.has("slug")) it.slug = h.get("slug").getAsString();
                if (h.has("author")) it.author = h.get("author").getAsString();
                if (h.has("description")) it.desc = h.get("description").getAsString();
                if (h.has("icon_url") && !h.get("icon_url").isJsonNull()) it.icon = h.get("icon_url").getAsString();
                if (h.has("downloads")) it.downloads = h.get("downloads").getAsLong();
                if (h.has("display_categories")) { List<String> cs = new ArrayList<>(); for (var c : h.getAsJsonArray("display_categories")) cs.add(c.getAsString()); it.cats = cs; }
            }
        } catch (Throwable ignored) {}
        return it;
    }

   /** "Delete": to the recycle bin (now, or when the game closes if the game is using it). */
    @SuppressWarnings("unchecked")
    private void deleteLib(Lib l) {
        confirmDel = null;
        String pid = libPid.get(l.key());
        if (pid != null) { if (!pid.isEmpty()) deletedPids.add(pid); }
        else FETCH.submit(() -> { String p = modrinthProject(l); if (!p.isEmpty()) deletedPids.add(p); });
        if (lib != null) lib.remove(l);
        if (openedLib == l) { open = null; openedLib = null; scroll = 0; }
        // a mod the game is running is locked by Windows: Hotwire turns it off first (it lets go of the jar), then it goes to the bin now
        if (l.kind == 0 && l.switchable && !Boolean.FALSE.equals(l.on)) {
            try {
                say(L.t("Deleting…"));
                hideHotwireUntil = System.currentTimeMillis() + 60_000L;
                java.util.concurrent.CompletableFuture<Object> f = (java.util.concurrent.CompletableFuture<Object>) call(api(), "turnOff", (java.util.Collection<String>) List.of(l.id));
                f.whenComplete((res, err) -> later(() -> { hideHotwireUntil = System.currentTimeMillis() + 4000L; trashNow(l); }));
                return;
            } catch (Throwable t) { System.out.println("[Orevista/Store] delete turnOff " + t); }
        }
        trashNow(l);
    }

   /** The jar (or its ".disabled" copy once Hotwire turned it off) to the recycle bin; when the game closes if it is still held. */
    private void trashNow(Lib l) {
        java.io.File f = l.file;
        if (f != null && !f.exists()) { java.io.File off = new java.io.File(f.getPath() + ".disabled"); if (off.exists()) f = off; }
        if (f != null && f.getName().endsWith(".disabled") && !f.exists()) { java.io.File on = new java.io.File(f.getPath().replaceFirst("\\.disabled$", "")); if (on.exists()) f = on; }
        if (l.kind == 0) ZTrash.deleted(l.id);
        boolean gone = ZTrash.trash(f);
        say(gone ? L.t("Deleted: it is in the Recycle Bin") : L.t("It will go to the Recycle Bin when the game closes"));
    }

   /** Bedrock-style question over everything: "Eliminar X?" with the two buttons. */
    private void confirmBox(GuiGraphicsExtractor g) {
        Lib l = confirmDel;
        hit(0, 0, W, H, () -> {});   // nothing under it reacts
        g.fill(0, 0, W, H, 0xAA000000);
        int w = X(640), h = Y(300), x0 = (W - w) / 2, y0 = (H - h) / 2, x1 = x0 + w, y1 = y0 + h;
        g.fill(x0, y0, x1, y1, 0xFF313233);
        edge(g, x0, y0, x1, y1, 0xFF1E1E1E, false);
        g.fill(x0, y0, x1, y0 + Y(60), 0xFFC6C6C6);
        hline(g, x0, y0 + Y(60), x1, 0xFF565656, true);
        ctext(g, L.t("Delete"), (x0 + x1) / 2f, y0 + Y(30), w - X(40), ts * 1.3f, 0xFF2B2B2B);
        int ty = y0 + Y(90);
        for (String line : ZText.wrap(font, L.t("Are you sure you want to delete") + " \"" + l.name + "\"?", w - X(60), ts * 1.15f)) { ctext(g, line, (x0 + x1) / 2f, ty, w - X(40), ts * 1.15f, 0xFFFFFFFF); ty += Y(30); }
        for (String line : ZText.wrap(font, L.t("It is taken out of the folder at once and goes to the Recycle Bin."), w - X(60), ts)) { ctext(g, line, (x0 + x1) / 2f, ty, w - X(40), ts, 0xFFB0B0B0); ty += Y(26); }
        int bh = Y(56), by0 = y1 - bh - Y(20), gap = X(16), bw = (w - X(40) - gap) / 2;
        int a0 = x0 + X(20), a1 = a0 + bw, c0 = a1 + gap, c1 = c0 + bw;
        boolean ha = over(a0, by0, a1, by0 + bh), hc = over(c0, by0, c1, by0 + bh);
        button(g, a0, by0, a1, by0 + bh, ha, false);
        ctext(g, L.t("Cancel"), (a0 + a1) / 2f, by0 + bh / 2f - 1, bw, ts * 1.2f, ha ? 0xFFFFFFFF : 0xFF2B2B2B);
        g.fill(c0, by0, c1, by0 + bh, hc ? 0xFFD13A3A : 0xFFB02E26);
        edge(g, c0, by0, c1, by0 + bh, hc ? 0xFFFFFFFF : 0xFF1E1E1E, true);
        strip(g, c0, by0, c1, by0 + bh, 0xFF6E1A15, false, 2);
        ctext(g, L.t("Delete"), (c0 + c1) / 2f, by0 + bh / 2f - 1, bw, ts * 1.2f, 0xFFFFFFFF);
        hit(a0, by0, a1, by0 + bh, () -> confirmDel = null);
        hit(c0, by0, c1, by0 + bh, () -> deleteLib(l));
    }

   private float library(GuiGraphicsExtractor var1, int var2, int var3, float var4, int var5) {
      if (this.lib == null) {
         this.loadLibrary();
      }

      int i = Math.round(var4);
      int[] aint = new int[5];

      for (ZStore.Lib zstore$lib : this.lib) {
         aint[0]++;
         aint[zstore$lib.kind + 1]++;
      }

      int k7 = var2 - this.X(8.0F);
      int l7 = k7 + this.X(400.0F);
      int j = this.Y(56.0F);
      var1.fill(k7, i, l7, i + j, -3092012);
      this.edge(var1, k7, i, l7, i + j, -14803426, true);
      this.strip(var1, k7, i, l7, i + j, -7631987, false, 2);
      ZText.fit(
         var1,
         this.font,
         L.t("From your content").toUpperCase(Locale.ROOT),
         k7 + this.sx(10.0F),
         i + j / 2.0F,
         l7 - k7 - this.sx(60.0F),
         this.ts * 1.3F,
         -1,
         false,
         true
      );
      int k = l7 - this.X(28.0F);
      int l = i + j / 2;
      int i1 = this.Y(8.0F);

      for (int j1 = 0; j1 < i1; j1++) {
         var1.fill(k - i1 + j1, l - i1 / 2 + j1, k + i1 - j1, l - i1 / 2 + j1 + 1, -13948117);
      }

      int i8 = i + j;
      String[] astring = new String[]{L.t("@masc|All"), kindName(0), kindName(1), kindName(2), kindName(3)};
      int k1 = this.Y(70.0F);
      var1.fill(k7, i8, l7, i8 + k1 * astring.length, -268435456);

      for (int l1 = 0; l1 < astring.length; l1++) {
         int i2 = i8 + l1 * k1;
         int j2 = i2 + k1;
         boolean flag = this.libCat == l1;
         boolean flag1 = this.over(k7, Math.max(i2, var5), l7, j2);
         if (flag || flag1) {
            var1.fill(k7, i2, l7, j2, flag ? -13948117 : -15066598);
         }

         String s = String.valueOf(aint[l1]);
         float f = this.font.width(s) * ZText.crisp(this.ts * 1.3F);
         float f1 = this.sy(24.0F);
         this.text(
            var1,
            this.cut(astring[l1], l7 - k7 - this.sx(32.0F) - f - f1 - this.sx(10.0F), this.ts * 1.3F),
            k7 + this.sx(16.0F),
            (i2 + j2) / 2.0F,
            l7 - k7,
            this.ts * 1.3F,
            -1
         );
         this.text(var1, s, l7 - this.sx(16.0F) - f, (i2 + j2) / 2.0F, this.X(80.0F), this.ts * 1.3F, -1);
         if (l1 > 0) {
            ZKindIcon.drawIcon(var1, KIND_ICON[l1 - 1], KIND_PAL[l1 - 1], l7 - this.sx(16.0F) - f - f1 - this.sx(6.0F), (i2 + j2) / 2.0F - f1 / 2.0F, f1);
         }

         this.hline(var1, k7 + this.X(14.0F), j2, l7 - this.X(14.0F), -13350838, true);
         int l1Copy = l1;
         this.hit(k7, Math.max(i2, var5), l7, j2, () -> {
            this.libCat = l1Copy;
            this.libDrop = 0;
            this.scroll = 0.0F;
         });
      }

      int j8 = l7 + this.X(15.0F);
      int k8 = this.Y(87.0F);
      int l8 = this.X(90.0F);
      int i9 = this.X(5.0F);
      int j9 = var3 - 2 * l8 - 2 * i9;
      this.field(var1, j8, i + this.Y(12.0F), j9, i + this.Y(12.0F) + k8, this.libWords, this.typingLib, L.t("Enter your search here..."), this.ts * 1.3F);
      this.hit(j8, Math.max(i, var5), j9, i + this.Y(12.0F) + k8, () -> {
         this.typingLib = true;
         this.libDrop = 0;
      });
      int k9 = i + this.Y(12.0F);

      for (int l9 = 0; l9 < 2; l9++) {
         int k2 = j9 + i9 + l9 * (l8 + i9);
         int l2 = k2 + l8;
         boolean flag2 = this.over(k2, Math.max(k9, var5), l2, k9 + k8) || this.libDrop == l9 + 1;
         this.lightButton(var1, k2, k9, l2, k9 + k8, flag2);
         float f2 = k8 * 0.6F;
         if (l9 == 0) {
            ZKindIcon.drawIcon(var1, FUNNEL, new int[]{-14796178, -12615706}, k2 + (l8 - f2) / 2.0F - this.sx(4.0F), k9 + (k8 - f2) / 2.0F, f2);
            this.text(
               var1, this.libState == 0 ? "0" : "1", l2 - this.sx(20.0F), k9 + k8 - this.sy(20.0F), this.sx(20.0F), this.ts * 0.9F, flag2 ? -1 : -11908534
            );
         } else {
            ZKindIcon.drawIcon(var1, SORT, new int[]{-2068448, -12615706}, k2 + (l8 - f2) / 2.0F, k9 + (k8 - f2) / 2.0F, f2);
         }

         int i3 = l9 + 1;
         this.hit(k2, Math.max(k9, var5), l2, k9 + k8, () -> this.libDrop = this.libDrop == i3 ? 0 : i3);
      }

      String s1 = this.libWords.toLowerCase(Locale.ROOT).trim();
      ArrayList<ZStore.Lib> arraylist = new ArrayList<>();

      for (ZStore.Lib zstore$lib1 : this.lib) {
         if ((this.libCat == 0 || zstore$lib1.kind == this.libCat - 1)
            && (this.libState != 1 || Boolean.TRUE.equals(zstore$lib1.on))
            && (this.libState != 2 || Boolean.FALSE.equals(zstore$lib1.on))
            && (s1.isEmpty() || zstore$lib1.name.toLowerCase(Locale.ROOT).contains(s1))) {
            arraylist.add(zstore$lib1);
         }
      }

      arraylist.sort((var0, var1x) -> String.CASE_INSENSITIVE_ORDER.compare(var0.name, var1x.name));
      if (this.libSort == 1) {
         Collections.reverse(arraylist);
      }

      if (this.libSort == 2) {
         arraylist.sort((var0, var1x) -> Boolean.compare(!Boolean.FALSE.equals(var0.on), !Boolean.FALSE.equals(var1x.on)));
      }

      int i10 = k9 + k8 + this.Y(15.0F);
      int j10 = this.Y(82.0F);
      var1.fill(j8, i10, var3, i10 + j10, -12039862);
      this.edge(var1, j8, i10, var3, i10 + j10, -14803426, true);
      this.text(
         var1,
         arraylist.size() + " " + L.t("Results") + " " + L.t("by " + LIB_SORTS[this.libSort]),
         j8 + this.sx(12.0F),
         i10 + j10 / 2.0F,
         var3 - j8 - this.sx(80.0F),
         this.ts * 1.3F,
         -1
      );
      ZFriends.drawCross(var1, var3 - this.X(36.0F), i10 + j10 / 2, this.Y(12.0F));
      this.hit(var3 - this.X(72.0F), Math.max(i10, var5), var3, i10 + j10, () -> {
         this.libWords = "";
         this.libCat = 0;
         this.libSort = 0;
         this.libState = 0;
         this.libDrop = 0;
      });
      int k10 = i10 + j10 + this.Y(24.0F);
      byte b0 = 4;
      int j3 = this.X(8.0F);
      int k3 = (var3 - j8 - j3 * (b0 - 1)) / b0;
      int l3 = Math.round(k3 * 1.045F);

      for (int i4 = 0; i4 < arraylist.size(); i4++) {
         int j4 = i4 % b0;
         int k4 = i4 / b0;
         int l4 = j8 + j4 * (k3 + j3);
         int i5 = k10 + k4 * (l3 + j3);
         this.libTile(var1, (ZStore.Lib)arraylist.get(i4), l4, i5, l4 + k3, i5 + l3, var5);
      }

      int l10 = k10 + (arraylist.size() + b0 - 1) / b0 * (l3 + j3);
      if (arraylist.isEmpty()) {
         this.ctext(var1, L.t("Nothing here yet"), (j8 + var3) / 2.0F, k10 + this.sy(40.0F), var3 - j8, this.ts * 1.2F, -5197648);
         l10 = k10 + this.Y(100.0F);
      }

      int i11 = i8 + k1 * astring.length;
      if (this.libDrop != 0) {
         String[] astring1 = this.libDrop == 1 ? LIB_STATES : LIB_SORTS;
         int j11 = this.libDrop == 1 ? this.libState : this.libSort;
         int k11 = this.X(330.0F);
         int j5 = var3;
         int k5 = var3 - k11;
         int l5 = k9 + k8 + this.Y(4.0F);
         int i6 = this.Y(62.0F);
         this.hit(0, 0, this.W, this.H, () -> this.libDrop = 0);
         var1.fill(k5, l5, var3, l5 + i6 * astring1.length, -13553101);
         this.edge(var1, k5, l5, var3, l5 + i6 * astring1.length, -14803426, false);

         for (int j6 = 0; j6 < astring1.length; j6++) {
            int k6 = l5 + j6 * i6;
            int l6 = k6 + i6;
            boolean flag3 = this.over(k5, k6, j5, l6);
            if (flag3) {
               var1.fill(k5, k6, j5, l6, -12039862);
            }

            this.text(var1, L.t(astring1[j6]), k5 + this.sx(56.0F), (k6 + l6) / 2.0F, k11 - this.sx(64.0F), this.ts * 1.2F, -1);
            if (j6 == j11) {
               ZKindIcon.drawIcon(var1, CHECK, new int[]{-1}, k5 + this.sx(16.0F), (k6 + l6) / 2.0F - this.sy(13.0F), this.sy(26.0F));
            }

            int i7 = j6;
            int j7 = this.libDrop;
            this.hit(k5, k6, j5, l6, () -> {
               if (j7 == 1) {
                  this.libState = i7;
               } else {
                  this.libSort = i7;
               }

               this.libDrop = 0;
               this.scroll = 0.0F;
            });
         }
      }

      return Math.max(l10, i11 + this.Y(20.0F));
   }

   private void libTile(GuiGraphicsExtractor var1, ZStore.Lib var2, int var3, int var4, int var5, int var6, int var7) {
      if (var6 >= var7 && var4 <= this.H) {
         int i = Math.round((var5 - var3) * 0.565F);
         int j = var4 + i;
         int k = var6 - j;
         boolean flag = this.over(var3, Math.max(var4, var7), var5, var6);
         var1.fill(var3, var4, var5, j, -14671582);
         ZFriends.Tex zfriends$tex = libBanner(var2);
         ZFriends.Tex zfriends$tex1 = zfriends$tex == null ? libIcon(var2) : null;
         int l = Math.round(i * 0.74F);
         if (zfriends$tex != null) {
            ZPlay.drawCover(var1, zfriends$tex.id(), var3, var4, var5 - var3, i, zfriends$tex.w(), zfriends$tex.h());
         } else if (zfriends$tex1 != null) {
            ZPlay.drawCover(var1, zfriends$tex1.id(), var3, var4, var5 - var3, i, zfriends$tex1.w(), zfriends$tex1.h());
            var1.fill(var3, var4, var5, j, -938076392);
            ZPlay.drawCover(var1, zfriends$tex1.id(), (var3 + var5 - l) / 2, (var4 + j - l) / 2, l, l, zfriends$tex1.w(), zfriends$tex1.h());
         } else {
            ZKindIcon.drawIcon(var1, KIND_ICON[var2.kind], KIND_PAL[var2.kind], (var3 + var5 - l * 0.6F) / 2.0F, (var4 + j - l * 0.6F) / 2.0F, l * 0.6F);
         }

         if (var2.on != null) {
            this.badge(var1, var2.on ? L.t("Active") : L.t("Disabled"), var3 + this.ep2(), j - this.ep2(), var2.on ? -998095 : -5197648);
         }

         var1.fill(var3, j, var5, var6, flag ? -10855588 : -12039862);
         float f = this.sx(9.0F);
         this.text(var1, this.cut(var2.name, var5 - var3 - 2.0F * f, this.ts * 1.1F), var3 + f, j + k * 0.2F, var5 - var3, this.ts * 1.1F, -1);
         float f1 = this.sy(20.0F);
         ZKindIcon.drawIcon(
            var1, KIND_ICON[var2.kind], new int[]{-7697782, -5197648, -5197648, -5197648, -5197648, -5197648}, var3 + f, j + k * 0.49F - f1 / 2.0F, f1
         );
         this.text(
            var1,
            this.cut(var2.sub, var5 - var3 - 2.0F * f - f1 - this.sx(6.0F), this.ts),
            var3 + f + f1 + this.sx(6.0F),
            j + k * 0.49F,
            var5 - var3,
            this.ts,
            -5197648
         );
         int i1 = var6 - this.ep2();
         int j1 = i1 - Math.round(k * 0.31F);
         int k1 = var3 + Math.round((i1 - j1) * 1.05F);
         int l1 = (i1 - j1) / 2;
         var1.fill(var3, j1, k1, i1, -998095);

         for (int i2 = 0; i2 < l1; i2++) {
            var1.fill(k1, j1 + i2, k1 + i2 + 1, j1 + i2 + 1, -998095);
            var1.fill(k1, i1 - i2 - 1, k1 + i2 + 1, i1 - i2, -998095);
         }

         var1.fill(k1, j1 + l1, k1 + l1, i1 - l1 + ((i1 - j1) % 2 == 0 ? 0 : 1), -998095);
         float f5 = (i1 - j1) * 0.55F;
         ZKindIcon.drawIcon(
            var1,
            KIND_ICON[var2.kind],
            new int[]{-14803426, -14803426, -14803426, -14803426, -14803426, -14803426},
            var3 + (k1 - var3 - f5) / 2.0F,
            (j1 + i1) / 2.0F - f5 / 2.0F,
            f5
         );
         String s;
         Runnable runnable;
         switch (var2.kind) {
            case 0:
               s = var2.switchable ? (Boolean.FALSE.equals(var2.on) ? L.t("Activate") : L.t("Deactivate")) : L.t("Always on");
               runnable = var2.switchable ? () -> this.switchMod(var2.id, Boolean.FALSE.equals(var2.on)) : null;
               break;
            case 1:
               s = L.t("@alt|Manage");
               runnable = this::openPacksScreen;
               break;
            case 2:
               s = L.t("Open folder");
               runnable = () -> ZPrefs.openFolder(new File("shaderpacks"));
               break;
            default:
               s = L.t("Open folder");
               runnable = () -> ZPrefs.openFolder(new File("datapacks"));
         }

         float f2 = var5 - f - (k1 + l1 + this.sx(8.0F));
         s = this.cut(s, f2, this.ts * 1.15F);
         float f3 = this.font.width(s) * ZText.crisp(this.ts * 1.15F);
         boolean flag1 = runnable != null && this.over(k1 + l1, Math.max(j1, var7), var5, var6);
         this.text(var1, s, var5 - f - f3, (j1 + i1) / 2.0F, f3 + 4.0F, this.ts * 1.15F, runnable == null ? -5197648 : (flag1 ? -1 : -998095));
         this.edge(var1, var3, var4, var5, var6, flag ? -1 : -14803426, false);
         this.hit(var3, Math.max(var4, var7), var5, var6, () -> this.openLib(var2));
         if (runnable != null) {
            this.hit(k1 + l1, Math.max(j1, var7), var5, var6, runnable);
         }

         if (flag && var2.file != null) {
            int j2 = this.Y(44.0F);
            int k2 = var5 - this.ep2() - this.X(4.0F);
            int l2 = k2 - j2;
            int i3 = var4 + this.ep2() + this.Y(4.0F);
            int j3 = i3 + j2;
            boolean flag2 = this.over(l2, Math.max(i3, var7), k2, j3);
            if (i3 >= var7) {
               var1.fill(l2, i3, k2, j3, flag2 ? -5231066 : -434233826);
               this.edge(var1, l2, i3, k2, j3, flag2 ? -1 : -7631987, true);
               float f4 = j2 * 0.62F;
               ZKindIcon.drawIcon(var1, TRASH, new int[]{-1, -7631987}, l2 + (j2 - f4) / 2.0F, i3 + (j2 - f4) / 2.0F, f4);
               this.hit(l2, i3, k2, j3, () -> this.confirmDel = var2);
            }
         }
      }
   }

   /** An installed mod's icon, through Hotwire (the updates page). */
    @SuppressWarnings("unchecked")
    private static ZFriends.Tex modIcon(String id) {
        return picFrom("hw:" + id, () -> {
            java.util.Optional<byte[]> b = (java.util.Optional<byte[]>) call(api(), "findIcon", id);
            return b.isPresent() ? decode(b.get()) : null;
        });
    }

   @SuppressWarnings("unchecked")
    private void switchMod(String id, boolean on) {
        try {
            say(on ? L.t("Turning on…") : L.t("Turning off…"));
            java.util.concurrent.CompletableFuture<Object> f = (java.util.concurrent.CompletableFuture<Object>) call(api(), on ? "turnOn" : "turnOff", (java.util.Collection<String>) List.of(id));
            f.whenComplete((res, err) -> later(() -> { Item it = new Item(); it.kind = 0; it.id = id; result(it, res, err); loadLibrary(); }));
        } catch (Throwable t) { say(String.valueOf(t.getCause() != null ? t.getCause() : t)); }
    }

   private void openPacksScreen() {
        try { ZSettings s = new ZSettings(this); minecraft.gui.setScreen(s); s.openPacks(); } catch (Throwable t) { say(String.valueOf(t)); }
    }

   // ---------- input ----------

    private void back() {
        if (menu) { menu = false; return; }
        if (open != null) { open = null; scroll = 0; return; }
        if (results != null) { results = null; words = ""; scroll = 0; return; }
        if (view != V_HOME || homeTitle != null) { view = V_HOME; if (homeTitle != null) { homeTitle = null; if (kind != 0) { kind = 0; loadHome(); } } scroll = 0; return; }
        minecraft.gui.setScreen(parent);
    }

   @Override public void onClose() { back(); }

   @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

   @Override
   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (ZWarn.clicked(var1)) {
         return true;
      } else {
         ZSel.clear();
         double d0 = var1.x();
         double d1 = var1.y();

         for (int i = this.boxes.size() - 1; i >= 0; i--) {
            int[] aint = this.boxes.get(i);
            if (d0 >= aint[0] && d0 < aint[2] && d1 >= aint[1] && d1 < aint[3]) {
               this.typing = false;
               this.typingLib = false;
               this.acts.get(i).run();
               ZSound.click();
               return true;
            }
         }

         this.typing = false;
         this.typingLib = false;
         return true;
      }
   }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, Math.min(Math.max(0, contentH - (H - Y(64))), scroll - (float) v * H * 0.08f));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (typingLib) {   // Mi contenido's own box filters as you type
            if (ZSel.key(e, this, () -> libWords, v -> { libWords = v; scroll = 0; })) return true;
            if (e.key() == ZKeys.ENTER || e.key() == ZKeys.KP_ENTER || e.key() == ZKeys.ESC) { typingLib = false; return true; }
            if (e.key() == ZKeys.BACKSPACE) { if (!libWords.isEmpty()) libWords = libWords.substring(0, libWords.offsetByCodePoints(libWords.length(), -1)); return true; }
            if (e.key() == ZKeys.V && e.hasControlDown()) { libWords = (libWords + clipboard()).substring(0, Math.min(64, (libWords + clipboard()).length())); return true; }
            return true;
        }
        if (typing) {
            if (ZSel.key(e, this, () -> words, v -> words = v)) return true;
            if (e.key() == ZKeys.ENTER || e.key() == ZKeys.KP_ENTER) { typing = false; runSearch(words); return true; }
            if (e.key() == ZKeys.BACKSPACE) { if (!words.isEmpty()) words = words.substring(0, words.offsetByCodePoints(words.length(), -1)); return true; }
            if (e.key() == ZKeys.ESC) { typing = false; return true; }
            if (e.key() == ZKeys.V && e.hasControlDown()) { words += clipboard(); return true; }
            return true;
        }
        if (e.key() == ZKeys.ESC && confirmDel != null) { confirmDel = null; return true; }
        if (e.key() == ZKeys.ESC && libDrop != 0) { libDrop = 0; return true; }
        if (e.key() == ZKeys.ESC) { back(); return true; }
        return super.keyPressed(e);
    }

   @Override
    public boolean charTyped(CharacterEvent e) {
        if (!typing && !typingLib) return false;
        try {
            int cp = e.codepoint();
            if (cp < 32 || cp == 127) return true;
            String c = new String(Character.toChars(cp));
            ZSel.typed(this, v -> { if (typingLib) libWords = v; else words = v; });
            if (typingLib) { if (libWords.length() < 64) { libWords += c; scroll = 0; } }
            else if (words.length() < 64) words += c;
        } catch (Throwable ignored) {}
        return true;
    }

   private String clipboard() {
        try { Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft); return String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replaceAll("[\\r\\n\\t]", " "); }
        catch (Throwable t) { return ""; }
    }

   static final class Anim {
      final int w;
      final int h;
      final int[][] frames;
      final int[] ends;
      final int total;
      ZFriends.Tex tex;
      NativeImage px;
      DynamicTexture dyn;
      int shown = -1;

      Anim(int w, int h, List<int[]> fr, List<Integer> delays) {
            this.w = w; this.h = h; frames = fr.toArray(new int[0][]); ends = new int[frames.length];
            int t = 0; for (int i = 0; i < frames.length; i++) { t += delays.get(i); ends[i] = t; }
            total = Math.max(1, t);
        }

      ZFriends.Tex tex() {
            try {
                if (tex == null) {
                    dyn = new net.minecraft.client.renderer.texture.DynamicTexture(() -> "ans_store_anim", w, h, true);
                    px = dyn.getPixels();
                    net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", "store/anim" + (seq++));
                    net.minecraft.client.Minecraft.getInstance().getTextureManager().register(id, dyn);
                    tex = new ZFriends.Tex(id, w, h);
                }
                int now = (int) (System.currentTimeMillis() % total), f = 0;
                while (f < ends.length - 1 && now >= ends[f]) f++;
                if (f != shown) {
                    int[] a = frames[f];
                    for (int y = 0, i = 0; y < h; y++) for (int x = 0; x < w; x++) px.setPixel(x, y, a[i++]);
                    dyn.upload(); shown = f;
                }
                return tex;
            } catch (Throwable t) { return tex; }
        }

      /** Every frame of a GIF put together (offsets, disposal), at most ~15 per second and ~100k pixels each; null if it has one frame. */
        static Anim read(byte[] data) {
            try {
                var reader = javax.imageio.ImageIO.getImageReadersByFormatName("gif").next();
                reader.setInput(javax.imageio.ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(data)));
                int n = reader.getNumImages(true);
                if (n < 2) return null;
                int sw = 0, sh = 0;
                try {
                    var sm = (javax.imageio.metadata.IIOMetadataNode) reader.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0");
                    var lsd = (javax.imageio.metadata.IIOMetadataNode) sm.getElementsByTagName("LogicalScreenDescriptor").item(0);
                    sw = Integer.parseInt(lsd.getAttribute("logicalScreenWidth")); sh = Integer.parseInt(lsd.getAttribute("logicalScreenHeight"));
                } catch (Throwable ignored) {}
                if (sw <= 0) { BufferedImage f0 = reader.read(0); sw = f0.getWidth(); sh = f0.getHeight(); }
                double sc = Math.min(1, Math.sqrt(100_000.0 / (sw * (double) sh)));
                int ow = Math.max(1, (int) Math.round(sw * sc)), oh = Math.max(1, (int) Math.round(sh * sc));
                BufferedImage canvas = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_ARGB);
                List<int[]> fr = new ArrayList<>(); List<Integer> dl = new ArrayList<>();
                int carry = 0;
                for (int i = 0; i < n; i++) {
                    BufferedImage part = reader.read(i);
                    var md = (javax.imageio.metadata.IIOMetadataNode) reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                    var d = (javax.imageio.metadata.IIOMetadataNode) md.getElementsByTagName("ImageDescriptor").item(0);
                    int x = Integer.parseInt(d.getAttribute("imageLeftPosition")), y = Integer.parseInt(d.getAttribute("imageTopPosition"));
                    String disposal = "none"; int delay = 10;
                    var gce = md.getElementsByTagName("GraphicControlExtension");
                    if (gce.getLength() > 0) {
                        var ge = (javax.imageio.metadata.IIOMetadataNode) gce.item(0);
                        disposal = ge.getAttribute("disposalMethod");
                        delay = Integer.parseInt(ge.getAttribute("delayTime"));
                    }
                    int ms = (delay <= 1 ? 10 : delay) * 10;
                    BufferedImage before = "restoreToPrevious".equals(disposal) ? copy(canvas) : null;
                    var g2 = canvas.createGraphics(); g2.drawImage(part, x, y, null); g2.dispose();
                    carry += ms;
                    if (carry >= 60 || i == n - 1) {   // keep this frame (the skipped ones' time goes to it)
                        BufferedImage small = new BufferedImage(ow, oh, BufferedImage.TYPE_INT_ARGB);
                        var gs = small.createGraphics();
                        gs.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        gs.drawImage(canvas, 0, 0, ow, oh, null); gs.dispose();
                        fr.add(small.getRGB(0, 0, ow, oh, null, 0, ow)); dl.add(carry); carry = 0;
                    }
                    if ("restoreToBackgroundColor".equals(disposal)) {
                        var gc = canvas.createGraphics(); gc.setComposite(java.awt.AlphaComposite.Clear); gc.fillRect(x, y, part.getWidth(), part.getHeight()); gc.dispose();
                    } else if (before != null) canvas = before;
                }
                reader.dispose();
                return fr.size() < 2 ? null : new Anim(ow, oh, fr, dl);
            } catch (Throwable t) { System.out.println("[Orevista/Store] gif " + t); return null; }
        }

      private static BufferedImage copy(BufferedImage b) {
            BufferedImage c = new BufferedImage(b.getWidth(), b.getHeight(), BufferedImage.TYPE_INT_ARGB);
            var g = c.createGraphics(); g.drawImage(b, 0, 0, null); g.dispose(); return c;
        }
   }

   static final class Item {
      String id;
      String slug;
      String name;
      String desc;
      String author;
      String icon;
      long downloads;
      List<String> cats = List.of();
      boolean installed;
      boolean update;
      boolean queued;
      int kind;
      boolean local;
      Path jar;
      List<String> deps = List.of();
      String banner;
      String url;
      long size;
   }

   private static final class Lib {
      int kind;
      String id;
      String name;
      String sub;
      Boolean on;
      boolean switchable;
      File file;
      ModContainer mod;
      String iconPath;

      String key() { return kind == 0 && id != null ? "lib:mod:" + id : "lib:" + (file != null ? file.getAbsolutePath() : id); }
   }
}
