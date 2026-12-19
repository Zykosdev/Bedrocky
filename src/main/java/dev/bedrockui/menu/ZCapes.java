package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Your own capes from PNG files. Mojang does not let anyone upload capes to an account, so these are Orevista's:
 * you always see yours, and players who have Orevista see it too when the server has Orevista (it is sent along).
 */
public final class ZCapes {
    private ZCapes() {}

    public static final class Custom {
        public final String name; final File file; volatile Identifier tex; volatile byte[] png; volatile int w = 64, h = 32;
        Custom(String name, File file) { this.name = name; this.file = file; }
    }

    static final File DIR = new File("config/orevista/capes");
    private static final File ACTIVE = new File(DIR, "activo.txt");
    static volatile List<Custom> list = List.of();
    static volatile Custom active;
    static volatile Custom lastImported;
    private static boolean loaded;

    static void load() {
        DIR.mkdirs();
        File[] fs = DIR.listFiles((d, n) -> n.toLowerCase().endsWith(".png"));
        List<Custom> l = new ArrayList<>();
        if (fs != null) {
            Arrays.sort(fs, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
            for (File f : fs) {
                Custom keep = null;
                for (Custom c : list) if (c.file.equals(f)) keep = c;
                l.add(keep != null ? keep : new Custom(f.getName().substring(0, f.getName().length() - 4), f));
            }
        }
        list = l;
        if (!loaded) {
            loaded = true;
            try { String n = Files.readString(ACTIVE.toPath()).trim(); for (Custom c : l) if (c.name.equals(n)) active = c; } catch (Throwable ignored) {}
        }
        if (active != null && !l.contains(active)) active = null;
    }

    /** Copies a cape PNG into the list. Accepts 64×32 (and bigger HD sizes 2:1) and the old 22×17. Returns an error or null. */
    static String importFile(File src) {
        try {
            BufferedImage img = javax.imageio.ImageIO.read(src);
            if (img == null) return L.t("That file isn't a PNG image.");
            int w = img.getWidth(), h = img.getHeight();
            boolean old = w == 22 && h == 17, ok = w >= 64 && w == 2 * h && w % 64 == 0;
            if (!old && !ok) return L.t("The cape must be 64×32 (or 128×64, 256×128…) pixels.");
            if (w > 512) return L.t("The cape is too big (maximum 512×256).");
            BufferedImage out = img;
            if (old) { out = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB); out.getGraphics().drawImage(img, 0, 0, null); }
            DIR.mkdirs();
            String base = src.getName().replaceAll("(?i)\\.png$", "").replaceAll("[^A-Za-z0-9_ -]", "_");
            if (base.isBlank()) base = "cape";
            File dst = new File(DIR, base + ".png");
            for (int i = 2; dst.exists(); i++) dst = new File(DIR, base + " " + i + ".png");
            javax.imageio.ImageIO.write(out, "png", dst);
            dst.setLastModified(System.currentTimeMillis());
            load();
            lastImported = null;
            for (Custom c : list) if (c.file.equals(dst)) lastImported = c;
            return null;
        } catch (Throwable t) { return L.t("Couldn't import: ") + t.getMessage(); }
    }

    static void delete(Custom c) {
        if (c == active) setActive(null);
        try { Files.move(c.file.toPath(), new File(DIR, c.file.getName() + ".respaldo").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING); } catch (Throwable ignored) {}
        load();
    }

    static Identifier texture(Custom c) {
        if (c.tex != null) return c.tex;
        try {
            byte[] data = Files.readAllBytes(c.file.toPath());
            BufferedImage img = javax.imageio.ImageIO.read(new ByteArrayInputStream(data));
            if (img == null) return null;
            c.png = data; c.w = img.getWidth(); c.h = img.getHeight();
            c.tex = ZFriends.upload(img, "cape_" + Integer.toHexString(c.file.getName().hashCode() & 0x7fffffff) + "_" + (seq++)).id();
        } catch (Throwable t) { System.out.println("[Orevista/Capes] " + t); }
        return c.tex;
    }
    private static int seq;

    /** Wear one of your PNG capes (null = none). Sent to the server so other Orevista players see it. */
    static void setActive(Custom c) {
        if (ZLock.ON) return;
        active = c;
        try { DIR.mkdirs(); Files.writeString(ACTIVE.toPath(), c == null ? "" : c.name); } catch (Throwable ignored) {}
        if (c != null) texture(c);
        broadcast();
    }

    // ---------------- sync with other players ----------------

    private static final Map<Integer, Identifier> remote = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> remoteHash = new ConcurrentHashMap<>();
    private static int tick;

    static void broadcast() {
        Custom c = active;
        byte[] data = c == null || !ZPrefs.shareCape ? new byte[0] : c.png;
        if (c != null && data == null && ZPrefs.shareCape) { texture(c); data = c.png; }
        ZEmoteNet.sendCape(data == null ? new byte[0] : data);
    }

    /** Settings changed: send the cape again (or an empty one when sharing is off). */
    static void resync() { try { if (Minecraft.getInstance().player != null) broadcast(); } catch (Throwable ignored) {} }

    /** Every minute (and on joining) send your cape again, so players who arrive later get it too. */
    public static void tick(Minecraft mc) {
        if (mc.player == null) { tick = 0; remote.clear(); remoteHash.clear(); return; }
        if (++tick == 60 || tick % 1200 == 0) { if (active != null) broadcast(); }
    }

    /** A player's cape arrived from the server (empty = took it off). */
    public static void received(int entityId, byte[] png) {
        if (png == null || png.length == 0) { remote.remove(entityId); remoteHash.remove(entityId); return; }
        int h = Arrays.hashCode(png);
        if (Integer.valueOf(h).equals(remoteHash.get(entityId))) return;
        try {
            BufferedImage img = javax.imageio.ImageIO.read(new ByteArrayInputStream(png));
            if (img == null || img.getWidth() > 512) return;
            remote.put(entityId, ZFriends.upload(img, "cape_p" + entityId + "_" + (seq++)).id());
            remoteHash.put(entityId, h);
        } catch (Throwable ignored) {}
    }

    // ---------------- rendering ----------------

    private static Field skinField, idField;
    private static Method insecure, body, model;
    private static Constructor<?> dl;
    private static final Map<Identifier, Object> assets = new ConcurrentHashMap<>();

    /** Called after the game fills a player's render state: put the PNG cape in place of the account cape. */
    private static java.lang.reflect.Constructor<?> skinNew; private static java.lang.reflect.Method skBody, skModel, skSecure;

    /**
     * Your own skin as the game hands it to every renderer (yours, Actions & Beyond's...): with your Orevista PNG cape,
     * or with the Mojang cape you just changed in the Dressing Room (the game only learns it when you join again).
     */
    public static Object ownSkin(Object player, Object skin) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (skin == null || mc.player == null || player != mc.player) return skin;
            Object asset = null; boolean change;
            Custom c = active;
            if (c != null) { Identifier t = texture(c); if (t == null) return skin; asset = asset(t); change = true; }
            else if (ZSkins.capeChanged) {
                if (ZSkins.capeUrl == null) asset = null;
                else { Identifier t = ZSkins.urlTexture(ZSkins.capeUrl); if (t == null) return skin; asset = asset(t); }
                change = true;
            } else change = false;
            if (!change) return skin;
            if (skinNew == null) {
                Class<?> ps = skin.getClass();
                skBody = ps.getMethod("body"); skModel = ps.getMethod("model"); skSecure = ps.getMethod("secure");
                Class<?> texC = Class.forName("net.minecraft.core.ClientAsset$Texture");
                skinNew = ps.getConstructor(texC, texC, texC, skModel.getReturnType(), boolean.class);
            }
            return skinNew.newInstance(skBody.invoke(skin), asset, asset, skModel.invoke(skin), skSecure.invoke(skin));
        } catch (Throwable t) { return skin; }
    }

    private static Object asset(Identifier t) throws Exception {
        if (dl == null) dl = Class.forName("net.minecraft.core.ClientAsset$DownloadedTexture").getConstructor(Identifier.class, String.class);
        Identifier k = t;
        return assets.computeIfAbsent(k, x -> { try { return dl.newInstance(x, ""); } catch (Throwable e) { return null; } });
    }

    public static void apply(Object state) {
        try {
            if (idField == null) { idField = state.getClass().getField("id"); skinField = state.getClass().getField("skin"); }
            int id = idField.getInt(state);
            Minecraft mc = Minecraft.getInstance();
            Identifier tex = null;
            if (mc.player != null && id == mc.player.getId()) { Custom c = active; if (c != null) tex = texture(c); }
            else tex = ZPrefs.othersCapes ? remote.get(id) : null;
            if (tex == null) return;
            Object skin = skinField.get(state);
            if (skin == null) return;
            if (insecure == null) {
                Class<?> ps = skin.getClass();
                body = ps.getMethod("body"); model = ps.getMethod("model");
                Class<?> texC = Class.forName("net.minecraft.core.ClientAsset$Texture");
                insecure = ps.getMethod("insecure", texC, texC, texC, model.getReturnType());
                dl = Class.forName("net.minecraft.core.ClientAsset$DownloadedTexture").getConstructor(Identifier.class, String.class);
            }
            Identifier t = tex;
            Object asset = assets.computeIfAbsent(t, k -> { try { return dl.newInstance(k, ""); } catch (Throwable e) { return null; } });
            if (asset == null) return;
            skinField.set(state, insecure.invoke(null, body.invoke(skin), asset, asset, model.invoke(skin)));
        } catch (Throwable ignored) {}
    }

    private static final Map<Custom, BufferedImage> imgs = new ConcurrentHashMap<>();
    static BufferedImage image(Custom c) {
        BufferedImage i = imgs.get(c);
        if (i == null) try { i = javax.imageio.ImageIO.read(c.file); if (i != null) imgs.put(c, i); } catch (Throwable ignored) {}
        return i;
    }

    /** For the menu previews. */
    static Identifier activeTexture() { Custom c = active; return c == null ? null : texture(c); }

    static byte[] toPng(BufferedImage img) throws Exception { ByteArrayOutputStream o = new ByteArrayOutputStream(); javax.imageio.ImageIO.write(img, "png", o); return o.toByteArray(); }
}
