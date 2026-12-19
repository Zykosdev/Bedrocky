package dev.bedrockui.menu;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class ZStartup {
   private static ZStartup.Tex logo;
   private static ZStartup.Tex edition;
   private static boolean logoTried;
   private static boolean broken;
   private static final String[][] GLYPHS = new String[][]{
      {".###.", "#...#", "#..##", "#.#.#", "##..#", "#...#", ".###."},
      {"..#..", ".##..", "..#..", "..#..", "..#..", "..#..", "#####"},
      {".###.", "#...#", "....#", "..##.", ".#...", "#...#", "#####"},
      {".###.", "#...#", "....#", "..##.", "....#", "#...#", ".###."},
      {"...##", "..#.#", ".#..#", "#...#", "#####", "....#", "....#"},
      {"#####", "#....", "####.", "....#", "....#", "#...#", ".###."},
      {"..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."},
      {"#####", "#...#", "....#", "...#.", "..#..", "..#..", "..#.."},
      {".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."},
      {".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##.."},
      {"#...#", "....#", "...#.", "..#..", ".#...", "#....", "#...#"}
   };

   private ZStartup() {}

   private static java.awt.image.BufferedImage read(String path) {
        for (ClassLoader cl : new ClassLoader[] { Minecraft.class.getClassLoader(), Thread.currentThread().getContextClassLoader() }) {
            if (cl == null) continue;
            try (java.io.InputStream in = cl.getResourceAsStream(path)) {
                if (in != null) { java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(in); if (img != null) return img; }
            } catch (Throwable ignored) {}
        }
        return null;
    }

   /** Java's title logo, like the game draws it: 256 x 44 of minecraft.png and 128 x 14 of edition.png. */
    private static void loadLogo() {
        if (logoTried) return;
        logoTried = true;
        try {
            java.awt.image.BufferedImage m = read("assets/minecraft/textures/gui/title/minecraft.png");
            if (m != null) { int s = m.getWidth() / 256; logo = upload(m.getSubimage(0, 0, 256 * s, 44 * s), "startup_logo"); }
            java.awt.image.BufferedImage e = read("assets/minecraft/textures/gui/title/edition.png");
            if (e != null) { int s = e.getWidth() / 128; edition = upload(e.getSubimage(0, 0, 128 * s, 14 * s), "startup_edition"); }
        } catch (Throwable t) { System.out.println("[Orevista/Startup] logo " + t); }
    }

   private static Tex upload(java.awt.image.BufferedImage img, String name) {
        int w = img.getWidth(), h = img.getHeight();
        net.minecraft.client.renderer.texture.DynamicTexture tex = new net.minecraft.client.renderer.texture.DynamicTexture(() -> "orevista_" + name, w, h, true);
        com.mojang.blaze3d.platform.NativeImage px = tex.getPixels();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px.setPixel(x, y, img.getRGB(x, y));
        tex.upload();
        net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", name);
        Minecraft.getInstance().getTextureManager().register(id, tex);
        return new Tex(id, w, h);
    }

   // ---------------- the overlay's own fields and steps ----------------

    private static Field f(Object o, String n) throws NoSuchFieldException {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass())
            try { Field x = c.getDeclaredField(n); x.setAccessible(true); return x; } catch (NoSuchFieldException ignored) {}
        throw new NoSuchFieldException(n);
    }

   private static long millis() {
        try { return (Long) Class.forName("net.minecraft.util.Util").getMethod("getMillis").invoke(null); } catch (Throwable t) { return System.nanoTime() / 1_000_000L; }
    }

   private static Method find(Object o, String name, int params) {
        for (Method m : o.getClass().getMethods()) if (m.getName().equals(name) && m.getParameterCount() == params) return m;
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass())
            for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == params) { m.setAccessible(true); return m; }
        return null;
    }

   public static boolean replace(Object var0, GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (ZPrefs.startupLoading && !broken) {
         Field field1;
         Field field2;
         Field field3;
         Field field4;
         Field field5;
         Object object;
         try {
            Field field = f(var0, "reload");
            field1 = f(var0, "onFinish");
            field2 = f(var0, "fadeIn");
            field3 = f(var0, "fadeInStart");
            field4 = f(var0, "fadeOutStart");
            field5 = f(var0, "currentProgress");
            object = field.get(var0);
            if (object == null || find(object, "isDone", 0) == null || find(object, "getActualProgress", 0) == null) {
               broken = true;
               return false;
            }
         } catch (Throwable throwable2) {
            broken = true;
            System.out.println("[Orevista/Startup] unknown overlay, using Java's: " + throwable2);
            return false;
         }

         try {
            Minecraft minecraft = Minecraft.getInstance();
            int i = var1.guiWidth();
            int j = var1.guiHeight();
            long k = millis();
            boolean flag = field2.getBoolean(var0);
            if (flag && field3.getLong(var0) == -1L) {
               field3.setLong(var0, k);
            }

            long l = field4.getLong(var0);
            long i1 = field3.getLong(var0);
            float f = l > -1L ? (float)(k - l) / 1000.0F : -1.0F;
            float f1 = i1 > -1L ? (float)(k - i1) / 500.0F : -1.0F;
            Screen screen = minecraft.gui == null ? null : minecraft.gui.screen();
            float f2;
            if (f >= 1.0F) {
               drawScreen(screen, var1, var2, var3, var4);
               f2 = 1.0F - Math.max(0.0F, Math.min(1.0F, f - 1.0F));
            } else if (flag) {
               if (screen != null && f1 < 1.0F) {
                  drawScreen(screen, var1, var2, var3, var4);
               }

               f2 = Math.max(0.0F, Math.min(1.0F, f1));
            } else {
               f2 = 1.0F;
            }

            float f3 = ((Number)find(object, "getActualProgress", 0).invoke(object)).floatValue();
            float f4 = Math.max(0.0F, Math.min(1.0F, field5.getFloat(var0) * 0.95F + f3 * 0.05F));
            field5.setFloat(var0, f4);
            if (f2 > 0.0F) {
               ZPackUi.reloadPaint(var1, minecraft, i, j, f2, f4, flag);
            }

            if (f >= 2.0F && !setOverlayNull(minecraft)) {
               broken = true;
            }

            if (l == -1L && (Boolean)find(object, "isDone", 0).invoke(object) && (!flag || f1 >= 2.0F)) {
               Consumer consumer = (Consumer)field1.get(var0);

               try {
                  Method method = find(object, "checkExceptions", 0);
                  if (method != null) {
                     method.invoke(object);
                  }

                  consumer.accept(Optional.empty());
               } catch (InvocationTargetException invocationtargetexception) {
                  consumer.accept(Optional.of(invocationtargetexception.getCause()));
               } catch (Throwable throwable) {
                  consumer.accept(Optional.of(throwable));
               }

               field4.setLong(var0, millis());
               Screen screen1 = minecraft.gui == null ? null : minecraft.gui.screen();
               if (screen1 != null) {
                  initScreen(screen1, i, j);
               }
            }

            return true;
         } catch (Throwable throwable1) {
            broken = true;
            System.out.println("[Orevista/Startup] " + throwable1 + " (Java's overlay takes over)");
            return false;
         }
      } else {
         return false;
      }
   }

   private static void drawScreen(Screen sc, GuiGraphicsExtractor g, int mx, int my, float pt) {
        if (sc == null) return;
        try {
            for (Method m : sc.getClass().getMethods()) {
                if (m.getName().contains("WithTooltip") && m.getParameterCount() == 4 && m.getParameterTypes()[0].isInstance(g)) { m.invoke(sc, g, mx, my, pt); return; }
            }
            sc.extractBackground(g, mx, my, pt);
            sc.extractRenderState(g, mx, my, pt);
        } catch (Throwable t) { System.out.println("[Orevista/Startup] screen " + t); }
    }

   private static void initScreen(Screen sc, int w, int h) {
        try {
            for (Method m : Screen.class.getMethods()) {
                if (m.getName().equals("init") && m.getParameterCount() == 2 && m.getParameterTypes()[0] == int.class) { m.invoke(sc, w, h); return; }
            }
            for (Method m : Screen.class.getMethods()) {
                if (m.getName().equals("init") && m.getParameterCount() == 3) { m.invoke(sc, Minecraft.getInstance(), w, h); return; }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Startup] init " + t); }
    }

   private static boolean setOverlayNull(Minecraft mc) {
        for (Object o : new Object[] { mc, mc.gui }) {
            if (o == null) continue;
            for (Method m : o.getClass().getMethods()) {
                if (m.getName().equals("setOverlay") && m.getParameterCount() == 1) { try { m.invoke(o, new Object[] { null }); return true; } catch (Throwable ignored) {} }
            }
        }
        return false;
    }

   // ---------------- Bedrock's picture ----------------

    /** For Orevista's settings preview: the start-up screen at "progress" (0..1). */
    public static void preview(GuiGraphicsExtractor g, int W, int H, float progress) { paint(g, Minecraft.getInstance(), W, H, 1f, progress); }

   private static void paint(GuiGraphicsExtractor g, Minecraft mc, int W, int H, float a, float progress) {
        loadLogo();
        int al = Math.round(a * 255) << 24;
        g.fill(0, 0, W, H, al | 0x1E1E1F);
        float old = ZAnim.alpha;
        ZAnim.alpha = a;
        if (logo != null) {
            // Java Edition title logo, as wide as Bedrock's logo
            float lw = W * 0.666f, sc = lw / 256f;
            int lx = Math.round((W - lw) / 2f), ly = Math.round(H * 0.235f), lh = Math.round(44 * sc);
            ZPlay.drawTexture(g, logo.id(), lx, ly, Math.round(lw), lh);
            if (edition != null) {
                int ew = Math.round(128 * sc), eh = Math.round(14 * sc);
                ZPlay.drawTexture(g, edition.id(), Math.round((W - ew) / 2f), ly + Math.round(37 * sc), ew, eh);
            }
        }
        ZAnim.alpha = old;
        int white = al | 0xFFFFFF;
        double gs = ZText.guiScale();
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        // spinner: a pixel arc that turns in steps, like Bedrock's
        int cx = (int) Math.round(W * gs * 0.504), cy = (int) Math.round(H * gs * 0.6), r = (int) Math.round(H * gs * 0.024), px = Math.max(2, (int) Math.round(H * gs * 0.0045));
        int step = (int) ((System.currentTimeMillis() / 90) % 16);
        for (int k = 0; k < 9; k++) {
            double ang = Math.PI * 2 * ((step + k) % 16) / 16.0;
            int x = (int) Math.round(cx + Math.cos(ang) * r), y = (int) Math.round(cy + Math.sin(ang) * r);
            g.fill(x - px / 2, y - px / 2, x + px - px / 2, y + px - px / 2, white);
        }
        // bar: white outline, a gap, white fill
        int bx0 = (int) Math.round(W * gs * 0.225), bx1 = (int) Math.round(W * gs * 0.776), by0 = (int) Math.round(H * gs * 0.703), by1 = (int) Math.round(H * gs * 0.738);
        int o = Math.max(2, (int) Math.round(H * gs * 0.0037));
        g.fill(bx0, by0, bx1, by0 + o, white);
        g.fill(bx0, by1 - o, bx1, by1, white);
        g.fill(bx0, by0, bx0 + o, by1, white);
        g.fill(bx1 - o, by0, bx1, by1, white);
        int ix0 = bx0 + 2 * o, ix1 = bx1 - 2 * o;
        int fill = ix0 + Math.round((ix1 - ix0) * progress);
        if (fill > ix0) g.fill(ix0, by0 + 2 * o, fill, by1 - 2 * o, white);
        digits(g, Math.round(progress * 100) + "%", (float) (W * gs / 2), (float) (H * gs * 0.768), Math.max(1, Math.round((float) (H * gs / 270))), white);
        g.pose().popMatrix();
        // the percentage with Orevista's own pixel digits: at start-up Minecraft's font is not loaded yet
        // (its letters would show as empty boxes)

    }

   private static void digits(GuiGraphicsExtractor g, String text, float cx, float cy, float px, int color) {
        float adv = 6 * px, w = text.length() * adv - px, x = cx - w / 2f, y = cy - 3.5f * px;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            int gi = ch == '%' ? 10 : ch - '0';
            if (gi < 0 || gi > 10) continue;
            String[] rows = GLYPHS[gi];
            for (int r = 0; r < 7; r++)
                for (int c = 0; c < 5; c++)
                    if (rows[r].charAt(c) == '#') {
                        int x0 = Math.round(x + c * px), y0 = Math.round(y + r * px);
                        g.fill(x0, y0, Math.round(x + (c + 1) * px), Math.round(y + (r + 1) * px), color);
                    }
            x += adv;
        }
    }

   private record Tex(Identifier id, int w, int h) {
   }
}
