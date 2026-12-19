package dev.bedrockui.menu;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class ZInfoHud {
   public static final String[] IDS = new String[]{"coords", "dir", "fps", "days"};
   private static final String[] LEGACY = new String[]{"showCoordinates", "showDirection", "showFps", "showDaysPlayed"};
   private static final boolean[] LEGACY_DEF = new boolean[]{true, false, false, false};
   public static final boolean[] on = new boolean[4];
   public static final float[][] pos = new float[4][];
   public static boolean coordsPlain;
   public static boolean daysShort;
   private static boolean loaded;
   private static long quietAt;

   private ZInfoHud() {}

   private static File file() { File d = new File("config/orevista"); d.mkdirs(); return new File(d, "info.properties"); }

   public static void load() {
        if (loaded) return;
        loaded = true;
        Properties p = new Properties();
        File f = file();
        boolean have = f.isFile();
        if (have) try (FileReader r = new FileReader(f, java.nio.charset.StandardCharsets.UTF_8)) { p.load(r); } catch (Throwable ignored) {}
        for (int i = 0; i < 4; i++) {
            String v = p.getProperty(IDS[i]);
            // the first time: what the old overlay had
            on[i] = v == null ? ZPrefs.cfgBool(LEGACY[i], LEGACY_DEF[i]) : Boolean.parseBoolean(v.trim());
            pos[i] = null;
            String ps = p.getProperty(IDS[i] + ".pos");
            if (ps != null) try {
                String[] a = ps.split(",");
                pos[i] = new float[] { Float.parseFloat(a[0]), Float.parseFloat(a[1]) };
            } catch (Throwable ignored) {}
        }
        coordsPlain = Boolean.parseBoolean(p.getProperty("coordsPlain", "false").trim());
        daysShort = Boolean.parseBoolean(p.getProperty("daysShort", "false").trim());
        if (!have) save();
        quietOld();
    }

   public static void save() {
        Properties p = new Properties();
        for (int i = 0; i < 4; i++) {
            p.setProperty(IDS[i], "" + on[i]);
            if (pos[i] != null) p.setProperty(IDS[i] + ".pos", pos[i][0] + "," + pos[i][1]);
        }
        p.setProperty("coordsPlain", "" + coordsPlain); p.setProperty("daysShort", "" + daysShort);
        try (FileWriter w = new FileWriter(file(), java.nio.charset.StandardCharsets.UTF_8)) { p.store(w, "Orevista info"); } catch (Throwable t) { System.out.println("[Orevista/Info] " + t); }
    }

   /** Back to how it comes: only the position on, all in the column, full words. */
    public static void reset() {
        for (int i = 0; i < 4; i++) { on[i] = i == 0; pos[i] = null; }
        coordsPlain = daysShort = false;
        save();
    }

   public static int index(String id) { for (int i = 0; i < 4; i++) if (IDS[i].equals(id)) return i; return -1; }

   private static void quietOld() {
        for (String k : LEGACY) if (ZPrefs.cfgBool(k, false)) ZPrefs.cfgSet(k, false);
    }

   public static void registerHud() {
        load();
        try {
            Class<?> el = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement");
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(ZInfoHud.class.getClassLoader(), new Class<?>[] { el }, (p, m, args) -> {
                if (m.getName().equals("extractRenderState") && args != null && args.length >= 1) draw((GuiGraphicsExtractor) args[0]);
                else if (m.getName().equals("hashCode")) return System.identityHashCode(p);
                else if (m.getName().equals("equals")) return p == args[0];
                else if (m.getName().equals("toString")) return "Orevista info";
                return null;
            });
            Class<?> reg = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry");
            reg.getMethod("addLast", net.minecraft.resources.Identifier.class, el).invoke(null, net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", "info"), proxy);
        } catch (Throwable t) { System.out.println("[Orevista/Info] HUD " + t); }
    }

   private static void draw(GuiGraphicsExtractor var0) {
      if (!TogHover.debugOpen()) {
         long i = System.currentTimeMillis();
         if (i - quietAt > 1000L) {
            quietAt = i;
            quietOld();
         }

         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.player != null && level(minecraft) != null) {
            if (!ZSpatial.hideHud()) {
               try {
                  Object object = minecraft.getClass().getField("options").get(minecraft);
                  Object object1 = object.getClass().getField("hideGui").get(object);
                  if (Boolean.TRUE.equals(object1)) {
                     return;
                  }
               } catch (Throwable throwable) {
               }

               TogHover.infoHud(var0, var0.guiWidth(), var0.guiHeight(), on, false, null);
            }
         }
      }
   }

   /** The text of one item: real values in a world, an example in the settings preview. */
    public static String text(int i, boolean sample) {
        Minecraft mc = Minecraft.getInstance();
        boolean real = !sample && mc.player != null;
        switch (i) {
            case 0: {
                String pre = coordsPlain ? "" : L.t("Position: ");
                if (!real) return pre + "128, 64, -245";
                Object e = camera(mc);
                return pre + call(e, "getBlockX") + ", " + call(e, "getBlockY") + ", " + call(e, "getBlockZ");
            }
            case 1: {
                String d = "north";
                if (real) try {
                    Object e = camera(mc);
                    Object dir = e.getClass().getMethod("getDirection").invoke(e);
                    d = String.valueOf(dir.getClass().getMethod("getName").invoke(dir));
                } catch (Throwable ignored) {}
                String n = switch (d) { case "south" -> L.t("South"); case "east" -> L.t("East"); case "west" -> L.t("West"); default -> L.t("North"); };
                return L.t("Facing: ") + n;
            }
            case 2: return "FPS: " + (real ? fps(mc) : 60);
            default: {
                long days = 3;
                if (real) try {
                    Object lv = level(mc);
                    long t = ((Number) lv.getClass().getMethod("getGameTime").invoke(lv)).longValue();
                    days = t / 24000L;
                } catch (Throwable ignored) {}
                return daysShort ? L.t("Day ") + days : L.t("Days played: ") + days;
            }
        }
    }

   private static Object level(Minecraft mc) { try { return mc.getClass().getField("level").get(mc); } catch (Throwable t) { return null; } }

   private static Object camera(Minecraft mc) {
        try { Object e = mc.getClass().getMethod("getCameraEntity").invoke(mc); if (e != null) return e; } catch (Throwable ignored) {}
        return mc.player;
    }

   private static int fps(Minecraft mc) {
        try { return ((Number) mc.getClass().getMethod("getFps").invoke(mc)).intValue(); } catch (Throwable t) { return 0; }
    }

   private static Object call(Object o, String m) {
        try { return o.getClass().getMethod(m).invoke(o); } catch (Throwable t) { return "?"; }
    }

   /**
     * Draws the texts that are on (show) on a W x H screen and gives their boxes. With sample, example values (for the
     * settings preview). The ones never moved stack in the column, like before.
     */
    public static List<Box> draw(GuiGraphicsExtractor g, int W, int H, boolean[] show, boolean sample, String hot) {
        List<Box> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        boolean right = ZPrefs.cfgBool("overlayRight", false);
        int y = Math.max(26, (int) (H * ZPrefs.cfgInt("overlayY", 20) / 100f));
        for (int i = 0; i < 4; i++) {
            if (!show[i]) continue;
            String s = text(i, sample);
            int col = 0xFFFFFF;
            if (i == 2) { int f = sample ? 60 : fps(mc); col = f >= 50 ? 0x7CFF7C : f >= 30 ? 0xFFEB6B : 0xFF6B6B; }
            int w = mc.font.width(s) + 10, h = 13;
            int x0, y0;
            if (pos[i] != null) {
                x0 = Math.round(pos[i][0] * W); y0 = Math.round(pos[i][1] * H);
            } else {
                x0 = right ? W - w - 2 : 2; y0 = y;
                y += 15;
            }
            x0 = Math.max(0, Math.min(W - w, x0)); y0 = Math.max(0, Math.min(H - h, y0));
            g.fill(x0, y0, x0 + w, y0 + h, 0x90000000);
            g.text(mc.font, s, x0 + 5, y0 + 3, 0xFF000000 | col, false);
            if (hot != null && hot.equals(IDS[i])) {   // the one being dragged or under the mouse in the preview
                g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0, 0xFFFFFFFF); g.fill(x0 - 1, y0 + h, x0 + w + 1, y0 + h + 1, 0xFFFFFFFF);
                g.fill(x0 - 1, y0, x0, y0 + h, 0xFFFFFFFF); g.fill(x0 + w, y0, x0 + w + 1, y0 + h, 0xFFFFFFFF);
            }
            out.add(new Box(i, x0, y0, x0 + w, y0 + h));
        }
        return out;
    }

   public record Box(int index, int x0, int y0, int x1, int y1) {
   }
}
