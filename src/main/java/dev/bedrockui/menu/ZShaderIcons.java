package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Icons for the shader packs in Orevista's shader screen.
 *
 * Your own icon wins (an image from your PC or one of your screenshots, kept in config/orevista/shader-icons). Without
 * one, Orevista asks Modrinth where the pack comes from: a .zip is looked up by its SHA-1 (exact: the very file
 * Modrinth hosts), a folder by its name (only accepted when the project's name really matches). The icon Modrinth shows
 * is downloaded once and kept in config/orevista/shader-icons/modrinth; packs Modrinth doesn't know are remembered so
 * it isn't asked again. Nothing is sent except the file hash or the pack name.
 */
final class ZShaderIcons {
    private ZShaderIcons() {}

    static final File DIR = new File("config/orevista/shader-icons");
    private static final File AUTO = new File(DIR, "modrinth");
    private static final File MISSES = new File(AUTO, "no-encontrados.txt");

    private static final Map<String, ZBrUi.Tex> textures = new ConcurrentHashMap<>();   // pack -> uploaded icon
    private static final Map<String, BufferedImage> ready = new ConcurrentHashMap<>();  // pack -> image waiting for upload
    private static final Map<String, Boolean> asked = new ConcurrentHashMap<>();
    private static final Map<String, String> source = new ConcurrentHashMap<>();       // pack -> "custom" / Modrinth project title
    private static java.util.Set<String> misses;
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "Orevista shader icons"); t.setDaemon(true); return t; });
    private static final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
    private static int seq;

    static String key(String pack) { return pack.replaceAll("[^A-Za-z0-9._ +-]", "_"); }

    private static File custom(String pack) { return new File(DIR, key(pack) + ".png"); }
    private static File auto(String pack) { return new File(AUTO, key(pack) + ".png"); }

    static boolean hasCustom(String pack) { return custom(pack).isFile(); }

    /** "Modrinth: Complementary Shaders - Unbound", "Your image" or "" (nothing yet). */
    static String sourceOf(String pack) { return source.getOrDefault(pack, ""); }

    /** The icon to draw for a pack, or null (still loading / none). Call from the render thread. */
    static ZBrUi.Tex icon(String pack, File packFile) {
        BufferedImage img = ready.remove(pack);
        if (img != null) {
            try {
                ZFriends.Tex up = ZFriends.upload(img, "shader_icon_" + (seq++));
                textures.put(pack, new ZBrUi.Tex(up.id(), up.w(), up.h(), up.w(), up.h(), null));
            } catch (Throwable t) { System.out.println("[Orevista/Shaders] icon upload " + t); }
        }
        if (asked.putIfAbsent(pack, Boolean.TRUE) == null) worker.execute(() -> find(pack, packFile));
        return textures.get(pack);
    }

    /** Forget what we have for a pack and look again (after changing / removing a custom icon). */
    static void reload(String pack, File packFile) {
        textures.remove(pack);
        ready.remove(pack);
        source.remove(pack);
        asked.put(pack, Boolean.TRUE);
        worker.execute(() -> find(pack, packFile));
    }

    /** Saves an image as the pack's own icon (square-cropped, 128x128). */
    static boolean setCustom(String pack, File image, File packFile) {
        try {
            BufferedImage img = javax.imageio.ImageIO.read(image);
            if (img == null) return false;
            DIR.mkdirs();
            javax.imageio.ImageIO.write(square(img, 128), "png", custom(pack));
            reload(pack, packFile);
            return true;
        } catch (Throwable t) { System.out.println("[Orevista/Shaders] custom icon " + t); return false; }
    }

    static void removeCustom(String pack, File packFile) {
        try { Files.deleteIfExists(custom(pack).toPath()); } catch (Throwable ignored) {}
        reload(pack, packFile);
    }

    /** Ask Modrinth again even if it didn't know the pack before. */
    static void retryModrinth(String pack, File packFile) {
        misses().remove(pack);
        saveMisses();
        try { Files.deleteIfExists(auto(pack).toPath()); } catch (Throwable ignored) {}
        reload(pack, packFile);
    }

    /** Centre crop to a square, scaled to size (smooth: screenshots and photos). */
    static BufferedImage square(BufferedImage img, int size) {
        int s = Math.min(img.getWidth(), img.getHeight());
        int x = (img.getWidth() - s) / 2, y = (img.getHeight() - s) / 2;
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = out.createGraphics();
        boolean pixelArt = s <= size;
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, pixelArt ? java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(img, 0, 0, size, size, x, y, x + s, y + s, null);
        g.dispose();
        return out;
    }

    // ---------------- lookup (worker thread) ----------------

    private static void find(String pack, File packFile) {
        try {
            File c = custom(pack);
            if (c.isFile()) { BufferedImage i = javax.imageio.ImageIO.read(c); if (i != null) { source.put(pack, L.t("Your image")); ready.put(pack, i); return; } }
            File a = auto(pack);
            if (a.isFile()) { BufferedImage i = javax.imageio.ImageIO.read(a); if (i != null) { source.put(pack, "Modrinth"); ready.put(pack, i); return; } }
            if (misses().contains(pack)) return;
            String[] project = null;   // {title, iconUrl}
            if (packFile != null && packFile.isFile()) project = byHash(packFile);
            if (project == null) project = byName(pack);
            if (project == null || project[1] == null || project[1].isBlank()) { misses().add(pack); saveMisses(); return; }
            BufferedImage icon = download(project[1]);
            if (icon == null) { misses().add(pack); saveMisses(); return; }
            AUTO.mkdirs();
            BufferedImage sq = square(icon, 128);
            javax.imageio.ImageIO.write(sq, "png", a);
            source.put(pack, "Modrinth: " + project[0]);
            ready.put(pack, sq);
        } catch (Throwable t) { System.out.println("[Orevista/Shaders] icon " + pack + ": " + t); }
    }

    private static HttpRequest.Builder req(String url) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
            .header("User-Agent", "Bedrocky (Minecraft mod; shader icons)").header("Accept", "application/json");
    }

    private static String get(String url) throws Exception {
        HttpResponse<String> r = http.send(req(url).GET().build(), HttpResponse.BodyHandlers.ofString());
        return r.statusCode() / 100 == 2 ? r.body() : null;
    }

    /** Exact match: the .zip's SHA-1 -> the Modrinth version it came from -> its project. */
    private static String[] byHash(File zip) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
        try (java.io.InputStream in = new java.io.BufferedInputStream(new java.io.FileInputStream(zip))) {
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) md.update(buf, 0, n);
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : md.digest()) hex.append(String.format("%02x", b));
        String v = get("https://api.modrinth.com/v2/version_file/" + hex + "?algorithm=sha1");
        if (v == null) return null;
        String pid = com.google.gson.JsonParser.parseString(v).getAsJsonObject().get("project_id").getAsString();
        String p = get("https://api.modrinth.com/v2/project/" + pid);
        if (p == null) return null;
        com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(p).getAsJsonObject();
        return new String[] { o.get("title").getAsString(), o.has("icon_url") && !o.get("icon_url").isJsonNull() ? o.get("icon_url").getAsString() : null };
    }

    /**
     * By name, for folders and unknown zips: "ComplementaryUnbound_r5.9.3 + EuphoriaPatches" -> search "Complementary
     * Unbound" among Modrinth shaders. A hit only counts when every word we searched for is in its name or id, so a
     * pack of your own never gets someone else's icon.
     */
    private static String[] byName(String pack) throws Exception {
        String base = pack.replaceAll("(?i)\\.zip$", "");
        int plus = base.indexOf('+');
        if (plus > 0) base = base.substring(0, plus);
        base = base.replaceAll("(?i)[_\\- ]?v?r?\\d+(\\.\\d+)+.*$", "");      // version numbers at the end
        base = base.replaceAll("([a-z])([A-Z])", "$1 $2").replace('_', ' ').replace('-', ' ').trim();
        if (base.length() < 4) return null;
        String q = URLEncoder.encode(base, StandardCharsets.UTF_8);
        String facets = URLEncoder.encode("[[\"project_type:shader\"]]", StandardCharsets.UTF_8);
        String s = get("https://api.modrinth.com/v2/search?limit=5&query=" + q + "&facets=" + facets);
        if (s == null) return null;
        String[] words = base.toLowerCase(Locale.ROOT).split("\\s+");
        for (var e : com.google.gson.JsonParser.parseString(s).getAsJsonObject().getAsJsonArray("hits")) {
            com.google.gson.JsonObject h = e.getAsJsonObject();
            String title = h.get("title").getAsString(), slug = h.has("slug") ? h.get("slug").getAsString() : "";
            String hay = (title + " " + slug).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
            boolean all = true;
            for (String w : words) { String ww = w.replaceAll("[^a-z0-9]", ""); if (!ww.isEmpty() && !hay.contains(ww)) { all = false; break; } }
            if (all) return new String[] { title, h.has("icon_url") && !h.get("icon_url").isJsonNull() ? h.get("icon_url").getAsString() : null };
        }
        return null;
    }

    private static BufferedImage download(String url) {
        try {
            HttpResponse<byte[]> r = http.send(req(url).header("Accept", "image/png,image/jpeg,image/gif,*/*").GET().build(), HttpResponse.BodyHandlers.ofByteArray());
            if (r.statusCode() / 100 != 2) return null;
            return javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(r.body()));   // .webp icons can't be read: no icon then
        } catch (Throwable t) { return null; }
    }

    private static synchronized java.util.Set<String> misses() {
        if (misses == null) {
            misses = ConcurrentHashMap.newKeySet();
            try { if (MISSES.isFile()) misses.addAll(Files.readAllLines(MISSES.toPath(), StandardCharsets.UTF_8)); } catch (Throwable ignored) {}
        }
        return misses;
    }

    private static synchronized void saveMisses() {
        try { AUTO.mkdirs(); Files.write(MISSES.toPath(), misses(), StandardCharsets.UTF_8); } catch (Throwable ignored) {}
    }
}
