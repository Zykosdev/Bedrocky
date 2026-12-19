package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.w3c.dom.Node;

/**
 * Bedrock's animated "Marketplace" (Marketplace) button for the title screen.
 *
 * Bedrock downloads the button art of the current Marketplace campaigns into its temp folder
 * (Temp/Minecraft Bedrock/minecraftpe/MessagingService/<id>/Images/<hash>.gif). Each campaign is two GIFs of the
 * same size: an opaque background (the scene) and a transparent foreground (the characters, which stick out past the
 * button). They are read from the player's own Bedrock cache at runtime; without Bedrock, the copies inside Orevista
 * are used.
 *
 * Players without Bedrock get the same GIFs, which come inside Orevista (assets/orevista/mercado); extra ones can be
 * copied into config/orevista/mercado (<name>_fondo.gif + <name>_personajes.gif).
 * Like Bedrock: one campaign is picked at random every time the game starts, and hovering shows a different one.
 * Layers, bottom to top: background, label, characters. Each GIF only animates while it is on screen.
 */
public final class ZMarket {
    private ZMarket() {}

    /** One decoded GIF: all frames composed and laid out in a grid on one texture. */
    static final class Anim {
        final int fw, fh, n, cols;
        final int[] ends;          // cumulative end time of each frame, ms
        final BufferedImage sheet; // until uploaded
        final long mtime;
        final String file;
        final int bx0, by0, bx1, by1; // opaque box of frame 0 (the button face of a background)
        final float opaque, lum;      // share of opaque pixels; luminance of the middle of frame 0
        final int delay0;
        ZBrUi.Tex tex;
        long t, last;

        /** x0, y0, x1, y1 (exclusive) of the solid panel of a frame: columns/rows at least 60 % opaque; null if none. */
        private static int[] solidFace(BufferedImage f, int fw, int fh) {
            int[] col = new int[fw];
            for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) if ((f.getRGB(x, y) >>> 24) > 200) col[x]++;
            int x0 = -1, x1 = -1;
            for (int x = 0; x < fw; x++) if (col[x] >= fh * 0.6f) { if (x0 < 0) x0 = x; x1 = x + 1; }
            if (x0 < 0 || x1 - x0 < fw / 3) return null;
            int y0 = -1, y1 = -1, w = x1 - x0;
            for (int y = 0; y < fh; y++) {
                int c = 0;
                for (int x = x0; x < x1; x++) if ((f.getRGB(x, y) >>> 24) > 200) c++;
                if (c >= w * 0.6f) { if (y0 < 0) y0 = y; y1 = y + 1; }
            }
            if (y0 < 0 || y1 - y0 < fh / 3) return null;
            return new int[] { x0, y0, x1, y1 };
        }

        Anim(int fw, int fh, List<BufferedImage> frames, int[] delays, long mtime, String file) {
            this.fw = fw; this.fh = fh; this.n = frames.size(); this.mtime = mtime; this.file = file;
            this.cols = Math.max(1, (int) Math.ceil(Math.sqrt(n)));
            int rows = (n + cols - 1) / cols;
            sheet = new BufferedImage(fw * cols, fh * rows, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = sheet.createGraphics();
            for (int i = 0; i < n; i++) g.drawImage(frames.get(i), (i % cols) * fw, (i / cols) * fh, null);
            g.dispose();
            ends = new int[n];
            int acc = 0;
            for (int i = 0; i < n; i++) { acc += Math.max(20, delays[i]); ends[i] = acc; }
            delay0 = delays.length > 0 ? delays[0] : 0;
            BufferedImage f0 = frames.get(0);
            int x0 = fw, y0 = fh, x1 = -1, y1 = -1, op = 0;
            for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
                if ((f0.getRGB(x, y) >>> 24) > 200) { op++; if (x < x0) x0 = x; if (y < y0) y0 = y; if (x > x1) x1 = x; if (y > y1) y1 = y; }
            }
            if (x1 < 0) { x0 = 0; y0 = 0; x1 = fw - 1; y1 = fh - 1; }
            // The button's face: the columns and rows that are mostly solid. Loose sparkles or characters sticking out
            // past the panel (hover versions have them) no longer stretch or shift the art on the button.
            int[] face = solidFace(f0, fw, fh);
            if (face != null) { x0 = face[0]; y0 = face[1]; x1 = face[2] - 1; y1 = face[3] - 1; }
            bx0 = x0; by0 = y0; bx1 = x1 + 1; by1 = y1 + 1;
            opaque = op / (float) (fw * fh);
            double sum = 0; int cnt = 0;
            for (int y = fh / 4; y < fh * 3 / 4; y++) for (int x = fw / 4; x < fw * 3 / 4; x++) {
                int c = f0.getRGB(x, y);
                if ((c >>> 24) < 128) continue;
                sum += 0.299 * (c >> 16 & 255) + 0.587 * (c >> 8 & 255) + 0.114 * (c & 255); cnt++;
            }
            lum = cnt == 0 ? 200 : (float) (sum / cnt);
        }

        int total() { return ends[n - 1]; }

        /** Advances the clock (only while shown, like Bedrock's #pause_gif) and returns the frame to draw. */
        int frame(boolean shown) {
            long now = System.nanoTime() / 1_000_000L;
            if (shown && last != 0) t += Math.min(250, Math.max(0, now - last));
            last = shown ? now : 0;
            if (n == 1) return 0;
            int m = (int) (t % total());
            for (int i = 0; i < n; i++) if (m < ends[i]) return i;
            return n - 1;
        }

        boolean upload(String name) {
            if (tex != null) return true;
            try {
                ZFriends.Tex up = ZFriends.upload(sheet, name);
                tex = new ZBrUi.Tex(up.id(), up.w(), up.h(), up.w(), up.h(), null);
                return true;
            } catch (Throwable e) { System.out.println("[Orevista/Mercado] upload " + e); return false; }
        }
    }

    /** A campaign: background + characters (characters may be missing). */
    record Promo(Anim bg, Anim fg, String name) {}

    private static volatile boolean started, ready;
    private static volatile List<Promo> promos = List.of();
    private static Promo normal, hover;

    /** Starts reading the Bedrock cache in the background (call when the title screen opens). */
    public static void preload() {
        if (started) return;
        started = true;
        Thread th = new Thread(() -> {
            try { load(); } catch (Throwable e) { System.out.println("[Orevista/Mercado] " + e); }
            ready = true;
        }, "Orevista Mercado");
        th.setDaemon(true);
        th.start();
    }

    private static List<File> imageDirs() {
        Set<String> temps = new LinkedHashSet<>();
        String la = System.getenv("LOCALAPPDATA");
        if (la != null) temps.add(la + File.separator + "Temp");
        String tmp = System.getenv("TEMP");
        if (tmp != null) temps.add(tmp);
        String jt = System.getProperty("java.io.tmpdir");
        if (jt != null) temps.add(jt);
        List<File> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String t : temps) {
            File ms = new File(t, "Minecraft Bedrock" + File.separator + "minecraftpe" + File.separator + "MessagingService");
            File[] subs = ms.listFiles(File::isDirectory);
            if (subs == null) continue;
            for (File s : subs) {
                File im = new File(s, "Images");
                try { if (im.isDirectory() && seen.add(im.getCanonicalPath())) out.add(im); } catch (Throwable ignored) {}
            }
        }
        return out;
    }

    private static void load() {
        // the public build: only the button art packed in it (made for Bedrocky, used with its author's permission),
        // never Bedrock's own Marketplace campaigns
        if (ZBuild.PUBLIC) { loadPairs(); return; }
        if (loadPairs()) return;   // the user's own button art (name.gif + name_hover.gif) comes first
        List<Anim> all = new ArrayList<>();
        for (File dir : imageDirs()) {
            File[] gifs = dir.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".gif"));
            if (gifs == null) continue;
            for (File f : gifs) {
                if (all.size() >= 60 || f.length() > 4_000_000L) continue;
                try {
                    Anim a = decode(f);
                    // button art is a wide strip (180 x 34, 360 x 68, ...)
                    float ar = a.fw / (float) a.fh;
                    if (ar > 4.3f && ar < 6.5f) all.add(a);
                } catch (Throwable e) { System.out.println("[Orevista/Mercado] " + f.getName() + ": " + e); }
            }
        }
        // Players without Bedrock: the GIFs that come inside Orevista (and any copied into config/orevista/mercado).
        // Named "<name>_fondo.gif" (background) and "<name>_personajes.gif" (characters) they go together by name;
        // anything else is paired below with the rest.
        List<Promo> named = new ArrayList<>();
        loadNamed(new File("config/orevista/mercado"), all, named);
        if (all.isEmpty() && named.isEmpty()) loadNamed(bundled(), all, named);
        // Group by size and frame delay: a campaign's two GIFs share both. Within a group, a background goes with the
        // characters downloaded closest in time to it (Bedrock fetches a campaign's two GIFs together).
        Map<String, List<Anim>> groups = new HashMap<>();
        for (Anim a : all) groups.computeIfAbsent(a.fw + "x" + a.fh + "@" + a.delay0, k -> new ArrayList<>()).add(a);
        List<Promo> use = new ArrayList<>();
        for (List<Anim> g : groups.values()) {
            List<Anim> bgs = new ArrayList<>(), fgs = new ArrayList<>();
            for (Anim a : g) (a.opaque > 0.5f ? bgs : fgs).add(a);
            List<long[]> pairs = new ArrayList<>(); // {time apart, bg index, fg index}
            for (int i = 0; i < bgs.size(); i++) for (int j = 0; j < fgs.size(); j++) pairs.add(new long[] { Math.abs(bgs.get(i).mtime - fgs.get(j).mtime), i, j });
            pairs.sort((p, q) -> Long.compare(p[0], q[0]));
            Anim[] fgOf = new Anim[bgs.size()];
            boolean[] fgUsed = new boolean[fgs.size()];
            for (long[] p : pairs) {
                int i = (int) p[1], j = (int) p[2];
                if (fgOf[i] == null && !fgUsed[j]) { fgOf[i] = fgs.get(j); fgUsed[j] = true; }
            }
            for (int i = 0; i < bgs.size(); i++) use.add(new Promo(bgs.get(i), fgOf[i], bgs.get(i).file));
        }
        use.addAll(named);
        pick(use);
        promos = List.copyOf(use);
        System.out.println("[Orevista/Mercado] " + all.size() + " gifs, " + use.size() + " campaigns; now " + (normal == null ? "-" : normal.name()) + ", hover " + (hover == null ? "-" : hover.name()));
    }

    /** GIFs named <name>_fondo / <name>_personajes in a folder: pairs go to named, the rest to all. */
    /**
     * Button art packed as pairs: name.gif (normal) and name_hover.gif (under the cursor), each one the whole button.
     * One pair is picked at random each start (not the same as last time). False if there are none.
     */
    private static boolean loadPairs() {
        File dir = bundled();
        File[] gifs = dir == null ? null : dir.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith("_hover.gif"));
        if (gifs == null || gifs.length == 0) return false;
        List<Promo[]> pairs = new ArrayList<>();
        for (File h : gifs) {
            String base = h.getName().substring(0, h.getName().length() - "_hover.gif".length());
            if (base.toLowerCase(java.util.Locale.ROOT).endsWith("_outline")) continue;   // a top layer: goes with its _visuals
            // only the art this build carries: the cache folder can keep GIFs left by another build (the private
            // one's "realism" showed up in the Modrinth build)
            if (!LISTED.contains(h.getName()) || !LISTED.contains(base + ".gif")) continue;
            File n = new File(dir, base + ".gif");
            if (!n.isFile() || n.length() > 4_000_000L || h.length() > 4_000_000L) continue;
            try {
                Anim an = decode(n), ah = decode(h), fn = null, fh = null;
                String name = base;
                if (base.toLowerCase(java.util.Locale.ROOT).endsWith("_visuals")) {   // scene + "_outline" layer on top
                    name = base.substring(0, base.length() - "_visuals".length());
                    File o = new File(dir, name + "_outline.gif"), oh = new File(dir, name + "_outline_hover.gif");
                    if (o.isFile()) fn = decode(o);
                    if (oh.isFile()) fh = decode(oh);
                }
                pairs.add(new Promo[] { new Promo(an, fn, name), new Promo(ah, fh, name + "_hover") });
            } catch (Throwable e) { System.out.println("[Orevista/Mercado] " + n.getName() + ": " + e); }
        }
        if (pairs.isEmpty()) return false;
        String last = "";
        try { if (LAST.isFile()) last = new String(java.nio.file.Files.readAllBytes(LAST.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim(); } catch (Throwable ignored) {}
        Collections.shuffle(pairs, new Random());
        if (pairs.size() > 1 && pairs.get(0)[0].name().equals(last)) Collections.swap(pairs, 0, 1);
        normal = pairs.get(0)[0];
        hover = pairs.get(0)[1];
        try { LAST.getParentFile().mkdirs(); java.nio.file.Files.write(LAST.toPath(), normal.name().getBytes(java.nio.charset.StandardCharsets.UTF_8)); } catch (Throwable ignored) {}
        List<Promo> all = new ArrayList<>();
        for (Promo[] p : pairs) { all.add(p[0]); all.add(p[1]); }
        promos = List.copyOf(all);
        System.out.println("[Orevista/Mercado] " + pairs.size() + " button pairs; now " + normal.name());
        return true;
    }

    private static void loadNamed(File dir, List<Anim> all, List<Promo> named) {
        File[] gifs = dir == null ? null : dir.listFiles((d, n) -> n.toLowerCase(java.util.Locale.ROOT).endsWith(".gif"));
        if (gifs == null || gifs.length == 0) return;
        Map<String, Anim> bgByName = new HashMap<>(), fgByName = new HashMap<>();
        for (File f : gifs) {
            if (f.length() > 4_000_000L) continue;
            try {
                Anim a = decode(f);
                String n = f.getName().toLowerCase(java.util.Locale.ROOT).replaceFirst("\\.gif$", "");
                if (n.endsWith("_fondo")) bgByName.put(n.substring(0, n.length() - 6), a);
                else if (n.endsWith("_personajes")) fgByName.put(n.substring(0, n.length() - 11), a);
                else all.add(a);
            } catch (Throwable e) { System.out.println("[Orevista/Mercado] " + f.getName() + ": " + e); }
        }
        int before = named.size();
        for (var e : bgByName.entrySet()) {
            Anim fg = fgByName.remove(e.getKey());
            if (fg != null) named.add(new Promo(e.getValue(), fg, e.getValue().file));
            else all.add(e.getValue());
        }
        all.addAll(fgByName.values());
        System.out.println("[Orevista/Mercado] " + gifs.length + " gifs in " + dir + ", " + (named.size() - before) + " named campaigns");
    }

    /** The GIFs packed in Orevista (assets/orevista/mercado, listed in list.txt), copied once to a cache folder. */
    private static File bundled() {
        File dir = new File("config/orevista/cache/mercado");
        try {
            java.io.InputStream li = ZMarket.class.getResourceAsStream("/assets/orevista/mercado/list.txt");
            if (li == null) return null;
            String list;
            try (li) { list = new String(li.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8); }
            dir.mkdirs();
            LISTED.clear();
            for (String name : list.split("\\R")) {
                name = name.trim();
                if (name.isEmpty() || name.contains("/") || name.contains("\\") || name.contains("..")) continue;
                LISTED.add(name);
                File out = new File(dir, name);
                try (java.io.InputStream in = ZMarket.class.getResourceAsStream("/assets/orevista/mercado/" + name)) {
                    if (in == null) continue;
                    byte[] b = in.readAllBytes();
                    if (!out.isFile() || out.length() != b.length) java.nio.file.Files.write(out.toPath(), b);
                }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Mercado] bundled " + t); }
        return dir;
    }

    /** The GIF names in this build's list.txt (bundled() fills it). */
    private static final java.util.Set<String> LISTED = new java.util.HashSet<>();

    private static final File LAST = new File("config/orevista/mercado.txt");

    /**
     * Like Bedrock, a different campaign every game start: never the one shown last time (remembered in
     * config/orevista/mercado.txt), and another one for the hover.
     */
    private static void pick(List<Promo> use) {
        if (use.isEmpty()) return;
        String last = "";
        try { if (LAST.isFile()) last = new String(java.nio.file.Files.readAllBytes(LAST.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim(); } catch (Throwable ignored) {}
        Random rnd = new Random();
        Collections.shuffle(use, rnd);
        if (use.size() > 1 && use.get(0).name().equals(last)) Collections.swap(use, 0, 1 + rnd.nextInt(use.size() - 1));
        normal = use.get(0);
        hover = use.size() > 1 ? use.get(1) : use.get(0);
        try {
            LAST.getParentFile().mkdirs();
            java.nio.file.Files.write(LAST.toPath(), normal.name().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Throwable ignored) {}
    }

    // ---------------- GIF decoding (frames composed with their disposal methods) ----------------

    private static Anim decode(File f) throws Exception {
        try (ImageInputStream in = ImageIO.createImageInputStream(f)) {
            ImageReader r = ImageIO.getImageReadersByFormatName("gif").next();
            try {
                r.setInput(in, false);
                int n = r.getNumImages(true);
                if (n <= 0) throw new IllegalStateException("no frames");
                n = Math.min(n, 200);
                int W = -1, H = -1;
                IIOMetadata sm = r.getStreamMetadata();
                if (sm != null) {
                    Node lsd = child(sm.getAsTree("javax_imageio_gif_stream_1.0"), "LogicalScreenDescriptor");
                    if (lsd != null) { W = attrInt(lsd, "logicalScreenWidth", -1); H = attrInt(lsd, "logicalScreenHeight", -1); }
                }
                if (W <= 0 || H <= 0) { W = r.getWidth(0); H = r.getHeight(0); }
                BufferedImage canvas = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
                List<BufferedImage> frames = new ArrayList<>();
                int[] delays = new int[n];
                for (int i = 0; i < n; i++) {
                    BufferedImage img = r.read(i);
                    Node root = r.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                    Node desc = child(root, "ImageDescriptor"), gce = child(root, "GraphicControlExtension");
                    int ix = desc == null ? 0 : attrInt(desc, "imageLeftPosition", 0), iy = desc == null ? 0 : attrInt(desc, "imageTopPosition", 0);
                    String disp = gce == null ? "none" : attr(gce, "disposalMethod", "none");
                    delays[i] = (gce == null ? 10 : attrInt(gce, "delayTime", 10)) * 10;
                    if (delays[i] < 20) delays[i] = 100;
                    BufferedImage before = "restoreToPrevious".equals(disp) ? copy(canvas) : null;
                    java.awt.Graphics2D g = canvas.createGraphics();
                    g.drawImage(img, ix, iy, null);
                    g.dispose();
                    frames.add(copy(canvas));
                    if ("restoreToBackgroundColor".equals(disp)) {
                        java.awt.Graphics2D c = canvas.createGraphics();
                        c.setComposite(java.awt.AlphaComposite.Clear);
                        c.fillRect(ix, iy, img.getWidth(), img.getHeight());
                        c.dispose();
                    } else if (before != null) canvas = before;
                }
                return new Anim(W, H, frames, delays, f.lastModified(), f.getName());
            } finally { r.dispose(); }
        }
    }

    private static BufferedImage copy(BufferedImage s) {
        BufferedImage d = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = d.createGraphics();
        g.drawImage(s, 0, 0, null);
        g.dispose();
        return d;
    }

    private static Node child(Node n, String name) {
        if (n == null) return null;
        for (Node c = n.getFirstChild(); c != null; c = c.getNextSibling()) if (name.equals(c.getNodeName())) return c;
        return null;
    }

    private static String attr(Node n, String a, String def) {
        Node v = n.getAttributes() == null ? null : n.getAttributes().getNamedItem(a);
        return v == null ? def : v.getNodeValue();
    }

    private static int attrInt(Node n, String a, int def) {
        try { return Integer.parseInt(attr(n, a, "" + def)); } catch (Throwable e) { return def; }
    }

    // ---------------- drawing ----------------

    private static int seq;

    private static boolean upload(Promo p) {
        if (p == null) return false;
        if (!p.bg().upload("mercado/bg" + (seq++))) return false;
        if (p.fg() != null && !p.fg().upload("mercado/fg" + (seq++))) return false;
        return true;
    }

    /** Whether the animated art can be drawn right now (Bedrock cache found and Bedrock textures allowed). */
    public static boolean hasArt() {
        return ZPrefs.bedrockTextures && ready && normal != null;
    }

    /**
     * Background layer of the art for the button box (x, y, w, h). Returns the label colour to use, or 0 when there is
     * no art and the caller should draw a plain button.
     */
    public static int drawBack(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hov) {
        if (!hasArt() || !upload(normal) || !upload(hover)) return 0;
        Promo show = hov ? hover : normal, hide = hov ? normal : hover;
        if (hide != show) { hide.bg().frame(false); if (hide.fg() != null) hide.fg().frame(false); }
        // the background art stays inside the button's outline (some GIFs are bigger than their face: their edges
        // stuck out past the border, mostly on the hover art). Only the characters layer (drawFront) may stick out
        boolean clip = false;
        try { g.enableScissor(x - 1, y - 1, x + w + 1, y + h + 1); clip = true; } catch (Throwable ignored) {}
        try { draw(g, show.bg(), show.bg(), x, y, w, h, show.bg().frame(true)); }
        finally { if (clip) try { g.disableScissor(); } catch (Throwable ignored) {} }
        // art that already has the word painted in (realism): the button's own label is left almost invisible
        if (show.name().toLowerCase(java.util.Locale.ROOT).startsWith("realism")) return 0x05FFFFFF;
        return hov ? 0xFFFFFFFF : 0xFF1E1E1E;   // Bedrock: black label, white while the cursor is on it
    }

    /** Characters layer, drawn after the label; they stick out past the button like in Bedrock. */
    public static void drawFront(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hov) {
        if (!hasArt()) return;
        Promo show = hov ? hover : normal;
        if (show.fg() == null || show.fg().tex == null) return;
        draw(g, show.bg(), show.fg(), x, y, w, h, show.fg().frame(true));
    }

    /** Draws one frame of a, placed so the opaque face of its background ref covers the button with its outline. */
    private static void draw(GuiGraphicsExtractor g, Anim ref, Anim a, int x, int y, int w, int h, int fi) {
        if (a.tex == null) return;
        float sx = (w + 2) / (float) (ref.bx1 - ref.bx0), sy = (h + 2) / (float) (ref.by1 - ref.by0);
        int gx = Math.round(x - 1 - ref.bx0 * sx), gy = Math.round(y - 1 - ref.by0 * sy);
        int gw = Math.round(a.fw * sx), gh = Math.round(a.fh * sy);
        ZBrUi.part(g, a.tex, gx, gy, gw, gh, (fi % a.cols) * a.fw, (fi / a.cols) * a.fh, a.fw, a.fh);
    }

    /** The red "Sale!" ribbon at the top right of the button, like Bedrock's store banner. */
    public static void drawSale(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, float ts) {
        if (!hasArt() || ZBuild.PUBLIC) return;   // the public build's store is all free mods: no "Sale!"
        float u = h / 30f;
        String s = "Sale!";
        float sc = ZText.crisp(Math.max(1f, ts * 0.95f));
        int tw = Math.round(font.width(s) * sc);
        int rh = Math.max(9, Math.round(14 * u)), rw = tw + Math.round(12 * u);
        int rx = x + w + Math.round(9 * u) - rw, ry = y - Math.round(1 * u);
        int tail = Math.max(3, Math.round(5 * u)), body = rw - tail, out = 0xFF1E1E1E;
        // body: red with a darker bottom edge and a dark outline
        g.fill(rx - 1, ry - 1, rx + body, ry + rh + 1, out);
        g.fill(rx, ry, rx + body, ry + rh, 0xFFC4172E);
        g.fill(rx, ry + rh - Math.max(1, Math.round(u)), rx + body, ry + rh, 0xFF8A0C1E);
        // forked tail: the notch gets deeper towards the end
        for (int i = 0; i < tail; i++) {
            int notch = Math.round(rh * 0.5f * (i + 1) / tail);
            int top = ry + (rh - notch) / 2, bot = top + notch;
            g.fill(rx + body + i, ry - 1, rx + body + i + 1, top, out);
            g.fill(rx + body + i, bot, rx + body + i + 1, ry + rh + 1, out);
            if (top - 1 > ry) g.fill(rx + body + i, ry, rx + body + i + 1, top - 1, 0xFF9E1024);
            if (bot + 1 < ry + rh) g.fill(rx + body + i, bot + 1, rx + body + i + 1, ry + rh, 0xFF9E1024);
        }
        // yellow text with a one-pixel dark shadow, like Bedrock
        float tx = rx + (body - tw) / 2f, cy = ry + rh / 2f, px = Math.max(1f, sc);
        ZText.draw(g, font, s, tx + px, cy + px, sc, 0xFF4A1A00, false, false);
        ZText.draw(g, font, s, tx, cy, sc, 0xFFFFE34A, false, false);
    }
}
