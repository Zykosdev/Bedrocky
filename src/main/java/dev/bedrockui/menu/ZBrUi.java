package dev.bedrockui.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class ZBrUi {
   private static final String[] PLACES = new String[]{
      "C:/XboxGames/Minecraft for Windows/Content/data/resource_packs/vanilla/__brarchive/textures/ui.brarchive",
      "D:/XboxGames/Minecraft for Windows/Content/data/resource_packs/vanilla/__brarchive/textures/ui.brarchive",
      "E:/XboxGames/Minecraft for Windows/Content/data/resource_packs/vanilla/__brarchive/textures/ui.brarchive"
   };
   private static boolean opened;
   private static File file;
   private static long dataStart;
   private static final Map<String, long[]> index = new HashMap<>();
   private static final Map<String, ZBrUi.Tex> cache = new HashMap<>();
   private static final ZBrUi.Tex MISSING = new ZBrUi.Tex(null, 0, 0, 0, 0, null);
   private static Method blit12;
   private static Object pipe;
   private static boolean looked;
   private static MethodHandle blitMh;
   private static Method blit13;
   private static final Map<String, BufferedImage> SOURCE = new HashMap<>();
   private static final Map<String, ZBrUi.Tex> BAKED = new LinkedHashMap<>(64, 0.75F, true);
   private static int bakeSeq;

   private ZBrUi() {}

   /** The Bedrock textures Orevista uses, packed inside the mod (for players without Bedrock), copied once to the cache. */
    private static String bundled() {
        try (java.io.InputStream in = ZBrUi.class.getResourceAsStream("/assets/orevista/brui/ui.brarchive")) {
            if (in == null) return null;
            byte[] b = in.readAllBytes();
            File out = new File("config/orevista/cache/ui.brarchive");
            out.getParentFile().mkdirs();
            if (!out.isFile() || out.length() != b.length) java.nio.file.Files.write(out.toPath(), b);
            return out.getPath();
        } catch (Throwable t) { System.out.println("[Orevista/BedrockUI] bundled " + t); return null; }
    }

   private static synchronized void open() {
        if (opened) return;
        opened = true;
        java.util.List<String> places = new java.util.ArrayList<>(java.util.List.of(PLACES));
        String own = bundled();
        if (own != null) places.add(own);   // last: the player's own Bedrock comes first
        for (String p : places) {
            File f = new File(p);
            if (!f.isFile()) continue;
            try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
                byte[] head = new byte[16];
                r.readFully(head);
                int n = le(head, 8);
                if (n <= 0 || n > 100000) continue;
                byte[] ents = new byte[n * 256];
                r.readFully(ents);
                for (int i = 0; i < n; i++) {
                    int b = i * 256, len = ents[b] & 0xFF;
                    String name = new String(ents, b + 1, Math.min(len, 246), StandardCharsets.UTF_8);
                    index.put(name, new long[] { le(ents, b + 248) & 0xFFFFFFFFL, le(ents, b + 252) & 0xFFFFFFFFL });
                }
                dataStart = 16L + n * 256L;
                file = f;
                System.out.println("[Orevista/BedrockUI] " + n + " textures from " + f);
                return;
            } catch (Throwable t) { System.out.println("[Orevista/BedrockUI] " + p + ": " + t); }
        }
    }

   private static int le(byte[] b, int o) { return (b[o] & 0xFF) | (b[o + 1] & 0xFF) << 8 | (b[o + 2] & 0xFF) << 16 | (b[o + 3] & 0xFF) << 24; }

   private static byte[] read(String name) {
        long[] e = index.get(name);
        if (e == null || file == null) return null;
        try (RandomAccessFile r = new RandomAccessFile(file, "r")) {
            byte[] b = new byte[(int) e[1]];
            r.seek(dataStart + e[0]);
            r.readFully(b);
            return b;
        } catch (Throwable t) { return null; }
    }

   /** A loose Bedrock texture packed in the mod (assets/orevista/brui/extra), or null. */
    private static byte[] extra(String file) {
        try (java.io.InputStream in = ZBrUi.class.getResourceAsStream("/assets/orevista/brui/extra/" + file)) {
            if (in != null) return in.readAllBytes();
        } catch (Throwable t) { return null; }
        // not packed (the public build): the same texture in the player's own Bedrock, if it is there
        try {
            java.io.File f = ZBedrockFiles.file("textures/ui/" + file);
            return f == null ? null : java.nio.file.Files.readAllBytes(f.toPath());
        } catch (Throwable t) { return null; }
    }

   public static boolean available() { open(); return file != null; }

   public static ZBrUi.Tex get(String var0) {
      if (!TogHover.gate(var0)) {
         return null;
      } else {
         open();
         ZBrUi.Tex zbrui$tex = cache.get(var0);
         if (zbrui$tex != null) {
            return zbrui$tex == MISSING ? null : zbrui$tex;
         } else {
            zbrui$tex = MISSING;

            try {
               byte[] abyte = read(var0 + ".png");
               boolean flag = false;
               if (abyte == null) {
                  abyte = extra(var0 + ".png");
                  flag = abyte != null;
               }

               if (abyte != null) {
                  BufferedImage bufferedimage = ImageIO.read(new ByteArrayInputStream(abyte));
                  if (bufferedimage != null) {
                     int i = bufferedimage.getWidth();
                     int j = bufferedimage.getHeight();
                     int k = i;
                     int l = j;
                     float[] afloat = null;
                     byte[] abyte1 = flag ? extra(var0 + ".json") : read(var0 + ".json");
                     if (abyte1 != null) {
                        JsonObject jsonobject = JsonParser.parseString(new String(abyte1, StandardCharsets.UTF_8)).getAsJsonObject();
                        if (jsonobject.has("base_size")) {
                           k = jsonobject.getAsJsonArray("base_size").get(0).getAsInt();
                           l = jsonobject.getAsJsonArray("base_size").get(1).getAsInt();
                        }

                        if (jsonobject.has("nineslice_size")) {
                           JsonElement jsonelement = jsonobject.get("nineslice_size");
                           if (jsonelement.isJsonArray()) {
                              JsonArray jsonarray = jsonelement.getAsJsonArray();
                              afloat = new float[]{
                                 jsonarray.get(0).getAsFloat(), jsonarray.get(1).getAsFloat(), jsonarray.get(2).getAsFloat(), jsonarray.get(3).getAsFloat()
                              };
                           } else {
                              float f = jsonelement.getAsFloat();
                              afloat = new float[]{f, f, f, f};
                           }
                        }
                     }

                     ZFriends.Tex zfriends$tex = ZFriends.upload(bufferedimage, "brui/" + var0.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_"));
                     zbrui$tex = new ZBrUi.Tex(zfriends$tex.id(), i, j, k, l, afloat);
                     if (afloat != null) {
                        SOURCE.put(var0, bufferedimage);
                     }
                  }
               }
            } catch (Throwable throwable) {
               System.out.println("[Orevista/BedrockUI] " + var0 + ": " + throwable);
            }

            cache.put(var0, zbrui$tex);
            return zbrui$tex == MISSING ? null : zbrui$tex;
         }
      }
   }

   private static void look(GuiGraphicsExtractor g) {
        if (looked) return;
        looked = true;
        try {
            pipe = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
            for (Method m : g.getClass().getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (m.getName().equals("blit") && p.length == 12 && p[1] == Identifier.class && p[0].isInstance(pipe) && p[4] == float.class) { blit12 = m; break; }
            }
            // same with a colour at the end: the pause menu's fade must fade Bedrock's textures too (not only fills and text)
            for (Method m : g.getClass().getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (m.getName().equals("blit") && p.length == 13 && p[1] == Identifier.class && p[0].isInstance(pipe) && p[4] == float.class && p[12] == int.class) { blit13 = m; break; }
            }
            if (blit12 != null) {
                try {
                    blitMh = java.lang.invoke.MethodHandles.publicLookup().unreflect(blit12).asType(java.lang.invoke.MethodType.methodType(void.class,
                        GuiGraphicsExtractor.class, Object.class, Identifier.class, int.class, int.class, float.class, float.class,
                        int.class, int.class, int.class, int.class, int.class, int.class));
                } catch (Throwable e) { blitMh = null; }
            }
        } catch (Throwable t) { System.out.println("[Orevista/BedrockUI] blit " + t); }
    }

   /** Part (u, v, uw, vh) of the texture drawn into (x, y, w, h). */
    public static void part(GuiGraphicsExtractor g, Tex t, int x, int y, int w, int h, float u, float v, int uw, int vh) {
        if (w <= 0 || h <= 0 || uw <= 0 || vh <= 0) return;
        look(g);
        if (blit12 == null) return;
        if (dev.bedrockui.menu.ZAnim.alpha < 1f && blit13 != null) {   // during the pause menu's fade
            try { blit13.invoke(g, pipe, t.id(), x, y, u, v, w, h, uw, vh, t.w(), t.h(), dev.bedrockui.menu.ZAnim.fade(0xFFFFFFFF)); return; } catch (Throwable ignored) {}
        }
        // a MethodHandle with exact types: no boxing of the 12 arguments (Method.invoke boxed them and made garbage on
        // every one of the thousands of calls per frame in the inventory)
        if (blitMh != null) {
            try { blitMh.invokeExact(g, pipe, t.id(), x, y, u, v, w, h, uw, vh, t.w(), t.h()); return; } catch (Throwable ignored) {}
        }
        try { blit12.invoke(g, pipe, t.id(), x, y, u, v, w, h, uw, vh, t.w(), t.h()); } catch (Throwable ignored) {}
    }

   /**
     * The nine-slice of name at exactly w x h with the given corner sizes, as its own small texture (made once, then
     * reused): the inventory draws hundreds of identical cells per frame, and one blit each is far cheaper than nine.
     */
    private static Tex baked(String name, Tex t, int w, int h, int dl, int dt, int dr, int db, int sl, int st, int sr, int sb) {
        if (w <= 0 || h <= 0 || w > 256 || h > 256) return null;
        java.awt.image.BufferedImage src = SOURCE.get(name);
        if (src == null) return null;
        String key = name + "|" + w + "x" + h + "|" + dl + "," + dt + "," + dr + "," + db;
        Tex b = BAKED.get(key);
        if (b != null) return b;
        try {
            int tw = src.getWidth(), th = src.getHeight(), mw = tw - sl - sr, mh = th - st - sb, dw = w - dl - dr, dh = h - dt - db;
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int yy = 0; yy < h; yy++) {
                int sy = yy < dt ? yy * st / Math.max(1, dt) : yy >= h - db ? th - sb + (yy - (h - db)) * sb / Math.max(1, db) : st + (yy - dt) * Math.max(1, mh) / Math.max(1, dh);
                sy = Math.max(0, Math.min(th - 1, sy));
                for (int xx = 0; xx < w; xx++) {
                    int sx = xx < dl ? xx * sl / Math.max(1, dl) : xx >= w - dr ? tw - sr + (xx - (w - dr)) * sr / Math.max(1, dr) : sl + (xx - dl) * Math.max(1, mw) / Math.max(1, dw);
                    sx = Math.max(0, Math.min(tw - 1, sx));
                    out.setRGB(xx, yy, src.getRGB(sx, sy));
                }
            }
            if (BAKED.size() > 300) BAKED.clear();   // the old ones stay registered: few and tiny
            ZFriends.Tex up = ZFriends.upload(out, "brui_baked/" + (bakeSeq++));
            b = new Tex(up.id(), w, h, w, h, null);
            BAKED.put(key, b);
            return b;
        } catch (Throwable e) { return null; }
    }

   /** Whole texture stretched into the box. */
    public static boolean image(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
        Tex t = get(name);
        if (t == null) return false;
        part(g, t, x, y, w, h, 0, 0, t.w(), t.h());
        return true;
    }

   /**
     * Nine-slice draw like Bedrock's UI: corners keep their size (slice in base units times unit, the pixel size of one
     * Bedrock UI unit), edges and middle stretch.
     */
    public static boolean nine(GuiGraphicsExtractor g, String name, int x, int y, int w, int h, float unit) {
        Tex t = get(name);
        if (t == null) return false;
        if (t.slice() == null) { part(g, t, x, y, w, h, 0, 0, t.w(), t.h()); return true; }
        float kx = t.w() / (float) t.baseW(), ky = t.h() / (float) t.baseH();
        int sl = Math.round(t.slice()[0] * kx), st = Math.round(t.slice()[1] * ky), sr = Math.round(t.slice()[2] * kx), sb = Math.round(t.slice()[3] * ky);
        int dl = Math.round(t.slice()[0] * unit), dt = Math.round(t.slice()[1] * unit), dr = Math.round(t.slice()[2] * unit), db = Math.round(t.slice()[3] * unit);
        if (dl + dr > w) { dl = w / 2; dr = w - dl; }
        if (dt + db > h) { dt = h / 2; db = h - dt; }
        int mw = t.w() - sl - sr, mh = t.h() - st - sb, dw = w - dl - dr, dh = h - dt - db;
        Tex bk = baked(name, t, w, h, dl, dt, dr, db, sl, st, sr, sb);
        if (bk != null) { part(g, bk, x, y, w, h, 0, 0, w, h); return true; }
        // corners
        part(g, t, x, y, dl, dt, 0, 0, sl, st);
        part(g, t, x + w - dr, y, dr, dt, t.w() - sr, 0, sr, st);
        part(g, t, x, y + h - db, dl, db, 0, t.h() - sb, sl, sb);
        part(g, t, x + w - dr, y + h - db, dr, db, t.w() - sr, t.h() - sb, sr, sb);
        // edges
        part(g, t, x + dl, y, dw, dt, sl, 0, mw, st);
        part(g, t, x + dl, y + h - db, dw, db, sl, t.h() - sb, mw, sb);
        part(g, t, x, y + dt, dl, dh, 0, st, sl, mh);
        part(g, t, x + w - dr, y + dt, dr, dh, t.w() - sr, st, sr, mh);
        // middle
        part(g, t, x + dl, y + dt, dw, dh, sl, st, mw, mh);
        return true;
    }

   public record Tex(Identifier id, int w, int h, int baseW, int baseH, float[] slice) {
   }
}
