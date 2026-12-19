package dev.bedrockui.menu;

import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ZPlay extends Screen {
   public static boolean classic;
   static Boolean listMode;
   private final Screen parent;
   private final Screen vanilla;
   private List<ZPlay.World> worlds;
   private boolean loading;
   private boolean built;
   private int page;
   private int topH;
   private int tabY;
   private int tabH;
   private int rowY;
   private int rowH;
   private int gridY;
   private int cardW;
   private int cardImgH;
   private int cardInfoH;
   private int gapX;
   private int gapY;
   private int cols;
   private int perPage;
   private String error;
   private static LogoRenderer VANILLA_LOGO;
   static final Identifier OREVISTA_LOGO = Identifier.fromNamespaceAndPath("orevista", "textures/gui/logo.png");
   private static Method blit;
   private static Object guiPipeline;
   private static boolean blitLooked;
   private static Method blitColor;
   private volatile String note = "";
   private volatile long noteAt;
   private int margin;
   private static Class<?> lwpOverlay;
   private static boolean lwpChecked;
   private final ZB hb = new ZB();
   static final String[] IC_WORLD = new String[]{
      "................",
      "................",
      ".aaaaaaaaaaaaaa.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbcbbbba.",
      ".abbbbbbccbbbba.",
      ".abbbbbbbbbbbba.",
      ".abbbbdbbbbbbba.",
      ".abbbdddbbbbbba.",
      ".abbdddddbbebba.",
      ".abeeeeeeeeeeea.",
      ".afffffffffffffa".substring(0, 16),
      ".afffffffffffffa".substring(0, 16),
      ".aaaaaaaaaaaaaa.",
      "................",
      "................"
   };
   static final int[] IC_WORLD_P = new int[]{-14803426, -8469262, -3462, -10577094, -11630034, -8760784};
   static final String[] IC_REALMS = new String[]{
      "................",
      "...aaaaaaaaaa...",
      "..abbbbbbbbbba..",
      ".abcccccccccba..".replace("..", ".a").substring(0, 16),
      ".abcdddddddcba..",
      ".abcdeeeeedcba..",
      ".abcdeffffedcba.".substring(0, 16),
      ".abcdefggfedcba.",
      ".abcdefggfedcba.",
      ".abcdeffffedcba.",
      ".abcdeeeeedcba..",
      ".abcdddddddcba..",
      ".abcccccccccba..",
      "..abbbbbbbbbba..",
      "...aaaaaaaaaa...",
      "................"
   };
   static final int[] IC_REALMS_P = new int[]{-15069398, -12901786, -10799712, -8695856, -6524688, -4679937, -2571009};
   static final String[] IC_GLOBE = new String[]{
      "................",
      ".....aaaaaa.....",
      "...aabbcbbbaa...",
      "..abbbccbbbbba..",
      "..abccccbbbbba..",
      ".abbcccbbbccbba.",
      ".abbbcbbbcccbba.",
      ".abbbbbbccccbba.",
      ".abbbbbbbcccbba.",
      ".abbccbbbbccbba.",
      "..abccccbbbbba..",
      "..abbcccbbbbba..",
      "...aabbcbbbaa...",
      ".....aaaaaa.....",
      "................",
      "................"
   };
   static final int[] IC_GLOBE_P = new int[]{-15453617, -12873770, -10964918};
   static final String[] IC_IMPORT = new String[]{
      "................",
      ".......aa.......",
      ".......aa.......",
      ".......aa.......",
      ".......aa.......",
      ".......aa.......",
      "....a..aa..a....",
      ".....a.aa.a.....",
      "......aaaa......",
      ".......aa.......",
      "................",
      ".a............a.",
      ".a............a.",
      ".aaaaaaaaaaaaaa.",
      "................",
      "................"
   };
   static final int[] IC_IMPORT_P = new int[]{-13948117};
   static final String[] IC_GRID = new String[]{
      "................",
      "................",
      "................",
      "...aaa....aaa...",
      "...aaa....aaa...",
      "...aaa....aaa...",
      "................",
      "................",
      "................",
      "................",
      "...aaa....aaa...",
      "...aaa....aaa...",
      "...aaa....aaa...",
      "................",
      "................",
      "................"
   };
   static final int[] IC_GRID_P = new int[]{-1};
   static final String[] IC_SOCIAL = new String[]{
      "................",
      "....aaa.........",
      "...abbba..aaa...",
      "...abbba.abbba..",
      "...abbba.abbba..",
      "....aaa..abbba..",
      "...........aaa..",
      "..aaaaaaa.......",
      ".abbbbbbba.aaaa.",
      ".abbbbbbbaabbbba",
      ".abbbbbbba.abbba",
      ".aaaaaaaaa.aaaa.",
      "................",
      "................",
      "................",
      "................"
   };
   static final int[] IC_SOCIAL_P = new int[]{-13948117, -3092012};
   static final String[] IC_PENCIL = new String[]{
      "................",
      "...........aaa..",
      "..........a...a.",
      ".........aa...a.",
      "........a..a.a..",
      ".......a....a...",
      "......a....a....",
      ".....a....a.....",
      "....a....a......",
      "...a....a.......",
      "..aa...a........",
      "..a.a.a.........",
      "..a..a..........",
      "..aaa...........",
      "................",
      "................"
   };
   static final int[] IC_PENCIL_P = new int[]{-1};
   static final String[] IC_BACK = new String[]{
      "................",
      "................",
      "................",
      "........aa......",
      ".......aa.......",
      "......aa........",
      ".....aa.........",
      "....aa..........",
      "....aa..........",
      ".....aa.........",
      "......aa........",
      ".......aa.......",
      "........aa......",
      "................",
      "................",
      "................"
   };
   static final int[] IC_BACK_P = new int[]{-13948117};
   static final String[] IC_LIST = new String[]{
      "................",
      "................",
      "................",
      "..aa..aaaaaaaa..",
      "..aa..aaaaaaaa..",
      "................",
      "................",
      "..aa..aaaaaaaa..",
      "..aa..aaaaaaaa..",
      "................",
      "................",
      "..aa..aaaaaaaa..",
      "..aa..aaaaaaaa..",
      "................",
      "................",
      "................"
   };
   static final String[] HEART = new String[]{
      "................",
      "................",
      "..aaaa....aaaa..",
      ".abbbba..abbbba.",
      "abbcbbbaabbbbbba",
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
   static final int[] HEART_P = new int[]{-15071995, -2086872, -14136};
   static final String[] HC_HEART = new String[]{
      "................",
      "................",
      "..aaaa....aaaa..",
      ".abbbba..abbbba.",
      "abbbbbbaabbbbbba",
      "abbaaabbbbaaabba",
      "abbaaaabbaaaabba",
      "abbbaabbbbaabbba",
      ".abbbbbaabbbbba.",
      "..abbbbaabbbba..",
      "...abbbaabbba...",
      "....abbaabba....",
      ".....abbbba.....",
      "......abba......",
      ".......aa.......",
      "................"
   };
   static final int[] HC_HEART_P = new int[]{-14023419, -2084310};

   static boolean listMode() {
        if (listMode == null) {
            try {
                java.nio.file.Path vp = java.nio.file.Path.of("config", "orevista_view.txt"), ov = java.nio.file.Path.of("config", "bedrockui_view.txt");
                if (!java.nio.file.Files.exists(vp) && java.nio.file.Files.exists(ov)) vp = ov;
                listMode = java.nio.file.Files.readString(vp).trim().equals("list");
            }
            catch (Throwable t) { listMode = false; }
        }
        return listMode;
    }

   private void toggleView() {
        listMode = !listMode();
        try { java.nio.file.Files.writeString(java.nio.file.Path.of("config", "orevista_view.txt"), listMode ? "list" : "grid"); } catch (Throwable ignored) {}
        page = 0;
        rebuild();
    }

   /** Folder size for the list view ("2.7MB"), counted in the background. */
    private static void measure(World w) {
        if (w.size >= 0 || w.icon == null) return;
        w.size = 0;
        Thread t = new Thread(() -> {
            long total = 0;
            try (var st = java.nio.file.Files.walk(w.icon.getParent())) {
                for (var it = st.iterator(); it.hasNext();) { var f = it.next(); if (java.nio.file.Files.isRegularFile(f)) total += java.nio.file.Files.size(f); }
            } catch (Throwable ignored) {}
            w.size = Math.max(1, total);
        }, "ans-world-size");
        t.setDaemon(true);
        t.start();
    }

   static String mb(long bytes) {
        if (bytes <= 0) return "";
        double m = bytes / (1024.0 * 1024.0);
        if (m >= 10) return Math.round(m) + "MB";
        if (m >= 1) return String.format(java.util.Locale.ROOT, "%.1fMB", m);
        return String.format(java.util.Locale.ROOT, "%.2fMB", m);
    }

   public ZPlay(Screen parent, Screen vanilla) {
        super(Component.literal(L.t("Play")));
        this.parent = parent;
        this.vanilla = vanilla;
    }

   @Override public boolean isPauseScreen() { return false; }

   // ---------- data ----------

    private void loadWorlds() {
        if (loading || worlds != null) return;
        loading = true;
        try {
            Object source = minecraft.getClass().getMethod("getLevelSource").invoke(minecraft);
            Object candidates = find(source, "findLevelCandidates", 0).invoke(source);
            Object future = find(source, "loadLevelSummaries", 1).invoke(source, candidates);
            ((java.util.concurrent.CompletableFuture<?>) future).whenComplete((list, err) -> {
                List<World> out = new ArrayList<>();
                if (list instanceof List<?> l) for (Object s : l) {
                    try { out.add(toWorld(s)); } catch (Throwable ignored) {}
                }
                if (err != null) error = String.valueOf(err);
                worlds = out;
                built = false;
            });
        } catch (Throwable t) {
            error = t.toString();
            worlds = new ArrayList<>();
            System.out.println("[Orevista/Play] could not list worlds: " + t);
        }
    }

   private static Method find(Object o, String name, int params) throws NoSuchMethodException {
        for (Method m : o.getClass().getMethods()) if (m.getName().equals(name) && m.getParameterCount() == params) return m;
        throw new NoSuchMethodException(name);
    }

   private static Object call(Object o, String... names) {
        for (String n : names) {
            try { return o.getClass().getMethod(n).invoke(o); } catch (Throwable ignored) {}
        }
        return null;
    }

   private static World toWorld(Object s) {
        World w = new World();
        w.summary = s;
        w.id = String.valueOf(call(s, "getLevelId"));
        Object name = call(s, "getLevelName");
        w.name = name == null || String.valueOf(name).isEmpty() ? w.id : String.valueOf(name);
        Object last = call(s, "getLastPlayed");
        if (last instanceof Long ms && ms > 0)
            w.date = new java.text.SimpleDateFormat("MM/dd/yy").format(new java.util.Date(ms));
        else w.date = "";
        Object hc = call(s, "isHardcore");
        w.hardcore = hc instanceof Boolean b && b;
        Object gm = call(s, "getGameMode");
        String g = gm == null ? "" : gm.toString().toUpperCase();
        w.mode = g.contains("CREATIVE") ? L.t("Creative") : g.contains("ADVENTURE") ? L.t("Adventure") : g.contains("SPECTATOR") ? L.t("Spectator") : L.t("Survival");
        Object icon = call(s, "getIcon");
        if (icon instanceof java.nio.file.Path p) {
            w.icon = p;
            java.nio.file.Path big = p.resolveSibling(WorldPreview.FILE);
            if (java.nio.file.Files.isRegularFile(big)) w.preview = big;
        }
        return w;
    }

   Identifier texture(World w) {
        if (w.texTried) return w.tex;
        w.texTried = true;
        java.nio.file.Path src = w.preview != null ? w.preview : w.icon;
        if (src == null || !java.nio.file.Files.isRegularFile(src)) return null;
        try (java.io.InputStream in = java.nio.file.Files.newInputStream(src); NativeImage img = NativeImage.read(in)) {
            int iw = img.getWidth(), ih = img.getHeight();
            w.iw = iw; w.ih = ih;
            final String label = "ans_world_" + Integer.toHexString(w.id.hashCode());
            DynamicTexture tex = new DynamicTexture(() -> label, iw, ih, true);
            NativeImage px = tex.getPixels();
            for (int y = 0; y < ih; y++) for (int x = 0; x < iw; x++) px.setPixel(x, y, img.getPixel(x, y));
            tex.upload();
            smooth(tex);
            Identifier id = Identifier.fromNamespaceAndPath("orevista", "world_icons/" + Integer.toHexString(w.id.hashCode()));
            minecraft.getTextureManager().register(id, tex);
            w.tex = id;
        } catch (Throwable t) { System.out.println("[Orevista/Play] icon " + w.id + ": " + t); }
        return w.tex;
    }

   /** Linear (smooth) filtering so the small world picture is not blocky when shown big. */
    private static void smooth(DynamicTexture tex) {
        try {
            Object cache = Class.forName("com.mojang.blaze3d.systems.RenderSystem").getMethod("getSamplerCache").invoke(null);
            Class<?> fm = Class.forName("com.mojang.renderpearl.api.textures.FilterMode");
            Object linear = fm.getField("LINEAR").get(null);
            Object sampler = null;
            for (Method m : cache.getClass().getMethods())
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == fm && m.getName().toLowerCase().contains("clamp")) { sampler = m.invoke(cache, linear); break; }
            if (sampler == null) for (Method m : cache.getClass().getMethods())
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == fm) { sampler = m.invoke(cache, linear); break; }
            if (sampler == null) return;
            for (Class<?> c = tex.getClass(); c != null && c != Object.class; c = c.getSuperclass())
                for (java.lang.reflect.Field f : c.getDeclaredFields())
                    if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getType().isInstance(sampler)) { f.setAccessible(true); f.set(tex, sampler); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Play] smooth: " + t); }
    }

   static void orevistaLogo(GuiGraphicsExtractor var0, float var1, float var2) {
      if (ZPrefs.orevistaLogo && true) {
         short short1 = 256;
         int i = Math.round(short1 * 337.0F / 1024.0F);
         drawTexture(var0, OREVISTA_LOGO, Math.round(var1 - short1 / 2.0F), Math.round(var2), short1, i);
      } else {
         if (VANILLA_LOGO == null) {
            VANILLA_LOGO = new LogoRenderer(false);
         }

         var0.pose().pushMatrix();
         var0.pose().translate(var1, 0.0F);
         VANILLA_LOGO.extractRenderState(var0, 0, Math.max(0.0F, Math.min(1.0F, ZAnim.alpha)), Math.round(var2));
         var0.pose().popMatrix();
      }
   }

   static void drawCover(GuiGraphicsExtractor var0, Identifier var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      TogHover.drawCover(var0, var1, var2, var3, var4, var5, var6, var7);
   }

   /** Draws part (u, v, w, h) of a texW x texH texture, scaled by scale (used for 2D skin previews). */
    static void blitRegion(GuiGraphicsExtractor g, Identifier tex, float x, float y, int u, int v, int w, int h, int texW, int texH, float scale) {
        drawTexture(g, tex, 0, 0, 0, 0);
        if (blit == null) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        try { blit.invoke(g, guiPipeline, tex, 0, 0, (float) u, (float) v, w, h, texW, texH); } catch (Throwable ignored) {}
        g.pose().popMatrix();
    }

   static void drawTexture(GuiGraphicsExtractor var0, Identifier var1, int var2, int var3, int var4, int var5) {
      if (!blitLooked) {
         blitLooked = true;

         try {
            guiPipeline = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);

            for (Method method : var0.getClass().getMethods()) {
               Class[] aclass = method.getParameterTypes();
               if (method.getName().equals("blit")
                  && aclass.length == 10
                  && aclass[1] == Identifier.class
                  && aclass[0].isInstance(guiPipeline)
                  && aclass[4] == float.class) {
                  blit = method;
                  break;
               }
            }

            for (Method method1 : var0.getClass().getMethods()) {
               Class[] aclass1 = method1.getParameterTypes();
               if (method1.getName().equals("blit")
                  && aclass1.length == 11
                  && aclass1[1] == Identifier.class
                  && aclass1[0].isInstance(guiPipeline)
                  && aclass1[4] == float.class
                  && aclass1[10] == int.class) {
                  blitColor = method1;
                  break;
               }
            }
         } catch (Throwable throwable2) {
            System.out.println("[Orevista/Play] blit: " + throwable2);
         }
      }

      if (blit != null) {
         label50:
         if (ZAnim.alpha < 1.0F && blitColor != null) {
            try {
               blitColor.invoke(var0, guiPipeline, var1, var2, var3, 0.0F, 0.0F, var4, var5, var4, var5, ZAnim.fade(-1));
            } catch (Throwable throwable1) {
               break label50;
            }

            KxFx.icon(var0, Objects.hashCode(var1), var2, var3, var4, var5);
            return;
         }

         try {
            blit.invoke(var0, guiPipeline, var1, var2, var3, 0.0F, 0.0F, var4, var5, var4, var5);
         } catch (Throwable throwable) {
         }

         KxFx.icon(var0, Objects.hashCode(var1), var2, var3, var4, var5);
      }
   }

   // ---------- actions ----------

    private void back() { minecraft.gui.setScreen(parent); }

   // Esc goes back the same way as the arrow (to the screen we came from), so it slides out too
    @Override public void onClose() { back(); }

   private void openClassic() {
        classic = true;
        try { minecraft.gui.setScreen(vanilla); } finally { classic = false; }
    }

   private void createWorld() {
        try {
            Class<?> c = Class.forName("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen");
            for (Method m : c.getMethods()) {
                if (!m.getName().equals("openFresh") || !java.lang.reflect.Modifier.isStatic(m.getModifiers()) || m.getParameterCount() != 2) continue;
                Class<?>[] p = m.getParameterTypes();
                Object[] a = new Object[p.length];
                for (int i = 0; i < p.length; i++) {
                    if (p[i].isInstance(minecraft)) a[i] = minecraft;
                    else if (p[i] == Runnable.class) a[i] = (Runnable) () -> minecraft.gui.setScreen(this);
                    else if (p[i].isInstance(this)) a[i] = this;
                    else a[i] = null;
                }
                m.invoke(null, a);
                return;
            }
        } catch (Throwable t) { System.out.println("[Orevista/Play] create: " + t); }
        openClassic();
    }

   /** Forget the cached world list so it is read again (after renaming, duplicating or deleting). */
    void refresh() { worlds = null; loading = false; built = false; }

   void playWorld(World w) { play(w); }

   private void play(World w) {
        try {
            Object flows = minecraft.getClass().getMethod("createWorldOpenFlows").invoke(minecraft);
            for (Method m : flows.getClass().getMethods()) {
                if (!m.getName().equals("openWorld")) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 2 && p[0] == String.class && p[1] == Runnable.class) {
                    m.invoke(flows, w.id, (Runnable) () -> minecraft.gui.setScreen(this));
                    return;
                }
            }
            System.out.println("[Orevista/Play] openWorld(String, Runnable) not found");
        } catch (Throwable t) { System.out.println("[Orevista/Play] play: " + t); }
        openClassic();
    }

   private void screen(String cls) {
        try {
            Class<?> c = Class.forName(cls);
            for (java.lang.reflect.Constructor<?> k : c.getConstructors()) {
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isInstance(this)) {
                    minecraft.gui.setScreen((Screen) k.newInstance(this));
                    return;
                }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Play] " + cls + ": " + t); }
    }

   private void note(String s) { note = s; noteAt = System.currentTimeMillis(); }

   private void importWorld() {
      this.note(L.t("Choose the world file (.zip)…"));
      ZSkins.pickFile(L.t("Import world"), L.t("Minecraft World (*.zip;*.mcworld)|*.zip;*.mcworld"), "zip", var1 -> {
         if (var1 == null) {
            this.note(L.t("No file was chosen"));
         } else {
            String s = var1.getName().toLowerCase();
            if (s.endsWith(".mcworld")) {
               this.note(L.t(".mcworld worlds are from Bedrock: Java can't open them"));
            } else {
               this.note(L.t("Importing ") + var1.getName() + "…");
               String s1 = unzipWorld(var1);
               this.minecraft.execute(() -> {
                  if (s1 != null) {
                     this.note(s1);
                  } else {
                     this.note(L.t("World imported"));
                     this.refresh();
                  }
               });
            }
         }
      });
   }

   private static String unzipWorld(java.io.File zip) {
        java.io.File saves = new java.io.File(String.valueOf(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("saves")));
        try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(zip)) {
            String prefix = null;
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                String name = en.nextElement().getName().replace('\\', '/');
                if (name.equals("level.dat") || name.endsWith("/level.dat")) {
                    String p = name.substring(0, name.length() - "level.dat".length());
                    if (prefix == null || p.length() < prefix.length()) prefix = p;
                }
            }
            if (prefix == null) return L.t("That file doesn't contain a Java world (level.dat is missing)");
            String base = zip.getName().replaceAll("(?i)\\.zip$", "").replaceAll("[\\\\/:*?\"<>|]", "_").trim();
            if (base.isEmpty()) base = L.t("World imported");
            java.io.File dest = new java.io.File(saves, base);
            for (int i = 2; dest.exists(); i++) dest = new java.io.File(saves, base + " (" + i + ")");
            java.nio.file.Path root = dest.toPath().toAbsolutePath().normalize();
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                java.util.zip.ZipEntry e = en.nextElement();
                String name = e.getName().replace('\\', '/');
                if (!name.startsWith(prefix)) continue;
                String rel = name.substring(prefix.length());
                if (rel.isEmpty()) continue;
                java.nio.file.Path out = root.resolve(rel).normalize();
                if (!out.startsWith(root)) continue;   // never write outside the new world folder
                if (e.isDirectory()) { java.nio.file.Files.createDirectories(out); continue; }
                java.nio.file.Files.createDirectories(out.getParent());
                try (java.io.InputStream in = z.getInputStream(e)) { java.nio.file.Files.copy(in, out); }
            }
            return null;
        } catch (Throwable t) { return L.t("Couldn't import: ") + t.getMessage(); }
    }

   private void openSavesFolder() {
        ZPrefs.openFolder(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("saves").toFile());
    }

   @Override
   protected void init() {
      this.loadWorlds();
      int i = this.width;
      int j = this.height;
      this.margin = Math.round(i * 0.0229F);
      this.topH = Math.round(j * 0.078F);
      this.tabY = Math.round(j * 0.1F);
      this.tabH = Math.round(j * 0.082F);
      this.rowY = Math.round(j * 0.2111F);
      this.rowH = Math.round(j * 0.0815F);
      this.gridY = Math.round(j * 0.3148F);
      this.cols = 3;
      this.gapX = Math.round(i * 0.02083F);
      this.gapY = Math.round(j * 0.02F);
      this.cardW = Math.round(i * 0.2984F);
      this.cardImgH = Math.round(j * 0.2984F);
      this.cardInfoH = Math.round(j * 0.1222F);
      int k = Math.max(1, (j - this.gridY - Math.round(j * 0.07F)) / (this.cardImgH + this.cardInfoH + this.gapY + 4));
      this.perPage = this.cols * k;
      this.addRenderableWidget(
         new ZPlay.Flat(
            this.margin, this.rowY, Math.round(i * 0.046F), this.rowH, "", ZPlay.Look.DARK, listMode() ? IC_LIST : IC_GRID, IC_GRID_P, this::toggleView
         )
      );
      this.addRenderableWidget(
         new ZPlay.Flat(
            Math.round(i * 0.4146F), this.rowY, Math.round(i * 0.2625F), this.rowH, L.t("Create new world"), ZPlay.Look.GREEN, null, null, this::createWorld
         )
      );
      this.addRenderableWidget(
         new ZPlay.Flat(
            Math.round(i * 0.6979F),
            this.rowY,
            i - TogHover.importMargin(this) - Math.round(i * 0.6979F),
            this.rowH,
            L.t("Import world"),
            ZPlay.Look.LIGHT,
            TogHover.IC_BIMPORT,
            TogHover.IC_BIMPORT_P,
            this::importWorld
         )
      );
      if (this.worlds != null) {
         boolean flag = listMode();
         int l = Math.round(j * 48.75F / 270.0F);
         int i1 = Math.round(j * 43.75F / 270.0F);
         int j1 = flag ? Math.max(1, (j - this.gridY - Math.round(j * 0.07F) + (l - i1)) / l) : this.perPage;
         int k1 = Math.max(1, (this.worlds.size() + j1 - 1) / j1);
         this.page = Math.min(this.page, k1 - 1);
         int l1 = Math.round(i * 0.0667F);

         for (int i2 = 0; i2 < j1; i2++) {
            int j2 = this.page * j1 + i2;
            if (j2 >= this.worlds.size()) {
               break;
            }

            ZPlay.World zplay$world = this.worlds.get(j2);
            if (flag) {
               measure(zplay$world);
               int k2 = this.gridY + Math.round(j * 1.25F / 270.0F) + i2 * l;
               int l2 = Math.round(i * 424.25F / 480.0F);
               this.addRenderableWidget(new ZPlay.ListRow(this.margin, k2, l2 - this.margin - 2, i1, zplay$world));
               this.addRenderableWidget(new ZPlay.EditTile(l2, k2, i - this.margin - l2, i1, zplay$world));
            } else {
               int i4 = this.margin + i2 % this.cols * (this.cardW + this.gapX);
               int j4 = this.gridY + i2 / this.cols * (this.cardImgH + this.cardInfoH + this.gapY + 4);
               this.addRenderableWidget(new ZPlay.Card(i4, j4, this.cardW, this.cardImgH, zplay$world));
               int i3 = j4 + this.cardImgH;
               this.addRenderableWidget(new ZPlay.InfoTile(i4, i3, this.cardW - l1, this.cardInfoH, zplay$world));
               this.addRenderableWidget(
                  new ZPlay.Flat(
                     i4 + this.cardW - l1,
                     i3,
                     l1,
                     this.cardInfoH,
                     "",
                     ZPlay.Look.TILE,
                     TogHover.IC_BPENCIL,
                     TogHover.IC_BPENCIL_P,
                     () -> this.minecraft.gui.setScreen(new ZEdit(this, zplay$world))
                  )
               );
            }
         }

         if (k1 > 1) {
            int j3 = Math.round(i * 0.05F);
            int k3 = Math.round(j * 0.06F);
            int l3 = j - k3 - 6;
            if (this.page > 0) {
               this.addRenderableWidget(new ZPlay.Flat(i / 2 - j3 - 4, l3, j3, k3, "<", ZPlay.Look.LIGHT, null, null, () -> {
                  this.page--;
                  this.rebuild();
               }));
            }

            if (this.page < k1 - 1) {
               this.addRenderableWidget(new ZPlay.Flat(i / 2 + 4, l3, j3, k3, ">", ZPlay.Look.LIGHT, null, null, () -> {
                  this.page++;
                  this.rebuild();
               }));
            }
         }
      }

      this.built = this.worlds != null;
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      clearLwpDirt();
      ZLastWorld.tickCube();
      if ((
            this.minecraft == null
               || this.minecraft.player != null
               || ZLastWorld.lwp()
               || ZLastWorld.cubeReady()
               || !ZLastWorld.draw(var1, this.width, this.height)
         )
         && !NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }

      var1.fill(0, 0, this.width, this.height, 1426063360);
   }

   /** Last World Panorama covers the menu with dirt while it saves the world and only removes it on the vanilla title screen. */
    static void clearLwpDirt() {
        try {
            if (!lwpChecked) { lwpChecked = true; lwpOverlay = Class.forName("me.slovuka.OverlayState"); }
            if (lwpOverlay == null) return;
            float a = lwpOverlay.getField("currentAlpha").getFloat(null);
            if (a > 0 && !lwpOverlay.getField("isFadingOut").getBoolean(null)) lwpOverlay.getMethod("fadeOutSlowly").invoke(null);
        } catch (Throwable t) { lwpOverlay = null; }
    }

   private static long lastPlayed(World w) {
        Object v = call(w.summary, "getLastPlayed");
        return v instanceof Long l ? l : 0L;
    }

   private void rebuild() {
        try {
            for (String n : new String[] { "rebuildWidgets", "repositionElements" }) {
                try { Method m = Screen.class.getDeclaredMethod(n); m.setAccessible(true); m.invoke(this); return; }
                catch (NoSuchMethodException ignored) {}
            }
        } catch (Throwable t) { System.out.println("[Orevista/Play] rebuild: " + t); }
    }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        if (!built && worlds != null) rebuild();
        super.extractRenderState(g, mx, my, pt);
        // the same top bar and tabs as Realms and Servers (ZB), so switching tabs changes nothing up here
        hb.begin(width, height, font, mx, my);
        int n = worlds == null ? 0 : worlds.size();
        hb.tab(g, hb.X(164), hb.X(316), L.t("Realms"), IC_REALMS, IC_REALMS_P, false, () -> screen("com.mojang.realmsclient.RealmsMainScreen"));
        hb.tab(g, hb.X(316), hb.X(470), L.t("Servers"), IC_GLOBE, IC_GLOBE_P, false, () -> screen("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen"));
        hb.tab(g, hb.X(10), hb.X(164), L.t("Worlds (") + n + ")", IC_WORLD, IC_WORLD_P, true, null);
        hb.keycap(g, hb.X(5.5f), hb.Y(34), hb.X(16.5f), hb.Y(46), false);
        hb.keycap(g, hb.X(463), hb.Y(34), hb.X(474), hb.Y(46), true);
        hb.topBar(g, L.t("PLAY"), this::back, true);
        if (worlds == null) drawScaled(g, L.t("Loading worlds…"), width / 2f, gridY + 30, 1.2f, 0xFFFFFFFF, true);
        else if (worlds.isEmpty()) drawScaled(g, error != null ? L.t("Couldn't read the worlds") : L.t("No worlds yet"), width / 2f, gridY + 30, 1.2f, 0xFFFFFFFF, true);
        String nt = note;
        if (!nt.isEmpty() && System.currentTimeMillis() - noteAt < 4000) {
            float sc = textScale();
            int w = Math.round(minecraft.font.width(nt) * ZText.crisp(sc)) + 24, h = Math.round(12 * sc) + 12;
            int x0 = width / 2 - w / 2, y0 = height - h - 14;
            g.fill(x0, y0, x0 + w, y0 + h, 0xEE1E1E1E);
            drawScaled(g, nt, width / 2f, y0 + h / 2f, sc, 0xFFFFFFFF, true);
        }
    }

   @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean dbl) {
        if (!ZInventory.rightButton(e) && hb.click(e.x(), e.y())) return true;   // (26.x numbers the left button 1, not 0)
        return super.mouseClicked(e, dbl);
    }

   private void drawScaled(GuiGraphicsExtractor g, String s, float cx, float cy, float scale, int color, boolean center) {
        ZText.draw(g, minecraft.font, s, cx, cy, scale, color, center, false);
    }

   static void drawIcon(GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5) {
      if (!TogHover.iconHook(var0, var1, var2, var3, var4, var5)) {
         float f = var5 / 16.0F;
         var0.pose().pushMatrix();
         var0.pose().translate(var3, var4);
         var0.pose().scale(f, f);

         for (int i = 0; i < var1.length; i++) {
            String s = var1[i];

            for (int j = 0; j < s.length() && j < 16; j++) {
               char c0 = s.charAt(j);
               if (c0 != '.') {
                  int k = c0 - 'a';
                  if (k >= 0 && k < var2.length) {
                     var0.fill(j, i, j + 1, i + 1, var2[k]);
                  }
               }
            }
         }

         var0.pose().popMatrix();
         KxFx.icon(var0, System.identityHashCode(var1), var3, var4, var5, var5);
      }
   }

   private float textScale() { return ZText.crisp(Math.max(1f, height / 300f)); }

   /** Bedrock world tile: flat grey with a light inner edge and a darker bottom. */
    static void tile(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hov) {
        int e = Math.max(2, h / 40), sh = Math.max(2, h / 22);
        ZText.outline(g, x, y, x + w, y + h, 0xFF1E1E1E);
        g.fill(x, y, x + w, y + h, 0xFF313233);
        g.fill(x, y, x + w, y + h - sh, 0xFF6D6E70);
        g.fill(x + e, y + e, x + w - e, y + h - sh, hov ? 0xFF5C5D5F : 0xFF48494A);
    }

   static void hardcoreHeart(GuiGraphicsExtractor g, float x, float y, float size) {
        ZFriends.Tex t = ZFriends.assetExact("hardcore-heart");
        if (t != null) drawTexture(g, t.id(), Math.round(x), Math.round(y), Math.round(size), Math.round(size));
        else drawIcon(g, HC_HEART, HC_HEART_P, x, y, size);
    }

   static void hardcoreHeartAppear(GuiGraphicsExtractor var0, float var1, float var2, float var3, float var4) {
      ZFriends.Tex zfriends$tex = ZFriends.assetExact("hardcore-smoke-animation");
      ZFriends.Tex zfriends$tex1 = ZFriends.assetExact("hardcore-heart-animation");
      int i = Math.min(10, (int)(var4 / 0.06F));
      if (var4 < 0.7F) {
         float f = var3 * 1.1F;
         float f1 = f * 39.0F / 22.0F;
         float f2 = var1 + var3 / 2.0F - f / 2.0F;
         float f3 = var2 + var3 - f1;
         if (zfriends$tex != null) {
            blitRegion(var0, zfriends$tex.id(), f2, f3, i * 22, 0, 22, 39, zfriends$tex.w(), zfriends$tex.h(), f / 22.0F);
         } else {
            for (int j = 0; j < 9; j++) {
               float f4 = 1.0F - var4 / 0.7F;
               float f5 = j * 0.7F;
               float f6 = var4 * var3 * (0.8F + j % 3 * 0.3F);
               float f7 = var1 + var3 / 2.0F + (float)Math.cos(f5) * f6 * 0.6F;
               float f8 = var2 + var3 / 2.0F - f6 - j % 4 * var3 * 0.05F;
               int k = (int)(f4 * 160.0F) << 24 | 3815994;
               int l = Math.max(1, Math.round(var3 * 0.06F));
               var0.fill(Math.round(f7) - l, Math.round(f8) - l, Math.round(f7) + l, Math.round(f8) + l, k);
            }
         }
      }

      int i1 = (int)(var4 / 0.05F);
      if (zfriends$tex1 != null && i1 < 10) {
         HardcoreHeartFixed.draw(var0, zfriends$tex1.id(), var1, var2, i1 * 20, 0, 20, 20, zfriends$tex1.w(), zfriends$tex1.h(), var3 / 20.0F);
      } else if (zfriends$tex1 == null && i1 < 6) {
         drawIcon(var0, HC_HEART, new int[]{-14023419, i1 < 3 ? -1 : -1013110}, var1, var2, var3);
      } else {
         TogHover.hcHeartPulse(var0, var1, var2, var3);
      }
   }

   private final class Card extends AbstractButton {
      private final ZPlay.World w;

      Card(int x, int y, int wd, int h, World w) { super(x, y, wd, h, Component.literal(w.name)); this.w = w; }

      @Override public void onPress(InputWithModifiers i) { play(w); }

      @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }

      @Override
      protected void extractContents(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
         int i = this.getX();
         int j = this.getY();
         int k = this.getWidth();
         int l = this.getHeight();
         boolean flag = this.isHoveredOrFocused();
         int i1 = this.w.hardcore ? Math.max(2, Math.round(l / 95.0F)) : 1;
         TogHover.cardOuter(var1, i - 1, j - 1, i + k + 1, j + l, -14803426);
         int j1 = this.w.hardcore ? -3003605 : (flag ? -1 : -14803426);
         var1.fill(i, j, i + k, j + l, j1);
         var1.fill(i + i1, j + i1, i + k - i1, j + l - i1, -12961222);
         Identifier identifier = ZPlay.this.texture(this.w);
         if (identifier != null) {
            ZPlay.drawCover(var1, identifier, i + i1, j + i1, k - 2 * i1, l - 2 * i1, this.w.iw, this.w.ih);
         } else {
            ZPlay.this.drawScaled(var1, "?", i + k / 2.0F, j + l / 2.0F, 3.0F, -7829368, true);
         }

         if (flag) {
            var1.fill(i + i1, j + i1, i + k - i1, j + l - i1, 654311423);
         }

         if (!this.w.hardcore && !this.w.mode.equals(L.t("Survival"))) {
            float f = ZText.crisp(Math.max(1.0F, l / 125.0F));
            int k1 = Math.round(3.0F * f);
            int l1 = Math.round(ZPlay.this.minecraft.font.width(this.w.mode) * f) + k1 * 2;
            int i2 = Math.round(9.0F * f) + k1 * 2;
            int j2 = i + i1;
            int k2 = j + l - i1 - i2;
            TogHover.cardLabel(var1, j2, k2, j2 + l1, k2 + i2, -14803425);
            ZPlay.this.drawScaled(var1, this.w.mode, (float)(j2 + k1), k2 + i2 / 2.0F, f, -1, false);
         }

         if (this.w.hardcore) {
            float f2 = ZText.crisp(Math.max(1.0F, l / 125.0F));
            String s = L.t("Hardcore");
            int j3 = Math.round(3.0F * f2);
            int k3 = Math.round(ZPlay.this.minecraft.font.width(s) * f2) + j3 * 2;
            int l3 = Math.round(9.0F * f2) + j3 * 2;
            int i4 = i + i1;
            int l2 = j + l - i1 - l3;
            int i3 = Math.max(1, i1 / 2);
            var1.fill(i4, l2, i4 + k3, l2 + l3, -3003605);
            var1.fill(i4, l2 + i3, i4 + k3 - i3, l2 + l3, -1013110);
            ZPlay.this.drawScaled(var1, s, (float)(i4 + j3), l2 + i3 + (l3 - i3) / 2.0F, f2, -14803426, false);
            float f1 = k * 0.05F;
            ZPlay.hardcoreHeart(var1, i + k - i1 - f1 - k * 0.02F, j + i1 + k * 0.02F, f1);
         }
      }
   }

   private final class EditTile extends AbstractButton {
      private final ZPlay.World w;

      EditTile(int x, int y, int wd, int h, World w) { super(x, y, wd, h, Component.literal(L.t("Edit"))); this.w = w; }

      @Override public void onPress(InputWithModifiers i) { minecraft.gui.setScreen(new ZEdit(ZPlay.this, w)); }

      @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }

      @Override
      protected void extractContents(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
         int i = this.getX();
         int j = this.getY();
         int k = this.getWidth();
         int l = this.getHeight();
         ZPlay.tile(var1, i, j, k, l, this.isHoveredOrFocused());
         float f = ZPlay.this.height / 270.0F;
         float f1 = 11.0F * f;
         ZPlay.drawIcon(var1, ZPlay.IC_PENCIL, ZPlay.IC_PENCIL_P, i + k / 2.0F - f1 / 2.0F, j + 15.0F * f - f1 / 2.0F, f1);
         float f2 = ZText.crisp(Math.max(0.75F, 0.8F * f));
         ZPlay.this.drawScaled(var1, L.t("Edit"), i + k / 2.0F, j + 29.5F * f, f2, -1, true);
      }
   }

   final class Flat extends AbstractButton {
      final ZPlay.Look look;
      final Runnable action;
      final String[] icon;
      final int[] pal;
      final String label;
      boolean selected;

      Flat(int x, int y, int w, int h, String label, Look look, String[] icon, int[] pal, Runnable action) {
            super(x, y, w, h, Component.literal(label));
            this.look = look; this.action = action; this.icon = icon; this.pal = pal; this.label = label;
        }

      @Override public void onPress(InputWithModifiers i) { try { action.run(); } catch (Throwable t) { System.out.println("[Orevista/Play] " + t); } }

      @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }

      @Override
      protected void extractContents(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
         int i = this.getX();
         int j = this.getY();
         int k = this.getWidth();
         int l = this.getHeight();
         boolean flag = this.isHoveredOrFocused();
         int i1;
         int j1;
         int k1;
         switch (this.look) {
            case DARK:
               i1 = flag ? -9934742 : -10987430;
               j1 = -13553101;
               k1 = -1;
               break;
            case GREEN:
               i1 = flag ? -11887565 : -12810969;
               j1 = -14856941;
               k1 = -1;
               break;
            case BAR:
               i1 = flag ? -3092012 : -1644309;
               j1 = -1644309;
               k1 = -13948117;
               break;
            default:
               i1 = flag ? -5131595 : -3092012;
               j1 = -10132379;
               k1 = -13948117;
         }

         if (this.look == ZPlay.Look.TILE) {
            TogHover.tileEdit(var1, i, j, k, l, flag);
            float f8 = l * 0.42F;
            ZPlay.drawIcon(var1, this.icon, this.pal, i + (k - f8) / 2.0F, j + (l - f8) / 2.0F - 1.0F, f8);
         } else {
            if (this.look != ZPlay.Look.BAR) {
               ZText.outline(var1, i, j, i + k, j + l, -14803425);
               var1.fill(i, j, i + k, j + l, i1);
               TogHover.flatBevel(var1, i, j, i + k, j + l, this.look == ZPlay.Look.DARK ? -9605520 : (this.look == ZPlay.Look.GREEN ? -9649335 : -526345), j1);
            } else if (flag) {
               var1.fill(i, j, i + k, j + l, i1);
            }

            float f = this.icon == null ? 0.0F : Math.min(l * 0.55F, 28.0F);
            float f1 = TogHover.flatText(ZPlay.this);
            float f2 = this.icon != null && !this.label.isEmpty() ? f * 0.45F : 0.0F;
            float f3 = k - f - f2 - Math.max(10.0F, k * 0.08F);
            if (!this.label.isEmpty() && ZPlay.this.minecraft.font.width(this.label) * f1 > f3) {
               f1 = Math.max(ZText.crispDown(f1 * 0.7F), ZText.crispDown(f1 * f3 / (ZPlay.this.minecraft.font.width(this.label) * f1)));
            }

            String s = this.label.isEmpty() ? this.label : ZText.ellipsize(ZPlay.this.minecraft.font, this.label, f3 / f1);
            float f4 = s.isEmpty() ? 0.0F : ZPlay.this.minecraft.font.width(s) * ZText.crisp(f1);
            float f5 = f + f2 + f4;
            float f6 = i + (k - f5) / 2.0F;
            float f7 = j + (l - Math.max(2, l / 14)) / 2.0F;
            if (this.icon != null) {
               ZPlay.drawIcon(var1, this.icon, this.pal, f6, f7 - f / 2.0F, f);
            }

            if (!this.label.isEmpty()) {
               ZPlay.this.drawScaled(var1, s, f6 + f + f2, f7, f1, k1, false);
            }

            if (this.selected) {
               int l1 = (int)Math.max(f4 + f, k * 0.4F);
               var1.fill(i + k / 2 - l1 / 2, j + l - Math.max(2, l / 14) - 3, i + k / 2 + l1 / 2, j + l - Math.max(2, l / 14) - 1, -1);
            }
         }
      }
   }

   private final class InfoTile extends AbstractButton {
      private final ZPlay.World w;

      InfoTile(int x, int y, int wd, int h, World w) { super(x, y, wd, h, Component.literal(w.name)); this.w = w; }

      @Override public void onPress(InputWithModifiers i) { play(w); }

      @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }

      @Override
      protected void extractContents(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
         int i = this.getX();
         int j = this.getY();
         int k = this.getWidth();
         int l = this.getHeight();
         boolean flag = this.isHoveredOrFocused();
         TogHover.tileInfo(var1, i, j, k, l, flag);
         float f = ZText.crisp(Math.max(0.75F, 0.8F * ZPlay.this.height / 270.0F));
         int i1 = i + Math.round(k * 0.065F);
         String s = ZText.ellipsize(ZPlay.this.minecraft.font, this.w.name, (i + k - i1 - 8) / ZText.crisp(f));
         float f1 = 10.0F * f;
         float f2 = j + (l - Math.max(2, l / 22)) / 2.0F;
         int j1 = i + Math.round(k * 0.065F);
         ZPlay.this.drawScaled(var1, s, (float)j1, f2 - f1 * 0.6F, f, -1, false);
         ZPlay.this.drawScaled(var1, this.w.date, (float)j1, f2 + f1 * 0.6F, f, -3092012, false);
      }
   }

   private final class ListRow extends AbstractButton {
      private final ZPlay.World w;

      ListRow(int x, int y, int wd, int h, World w) { super(x, y, wd, h, Component.literal(w.name)); this.w = w; }

      @Override public void onPress(InputWithModifiers i) { play(w); }

      @Override protected void updateWidgetNarration(NarrationElementOutput o) { defaultButtonNarrationText(o); }

      @Override
      protected void extractContents(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
         int i = this.getX();
         int j = this.getY();
         int k = this.getWidth();
         int l = this.getHeight();
         ZPlay.tile(var1, i, j, k, l, this.isHoveredOrFocused());
         float f = ZPlay.this.height / 270.0F;
         float f1 = ZPlay.this.width / 480.0F;
         int i1 = i + Math.round(4.25F * f1);
         int j1 = j + Math.round(4.5F * f);
         int k1 = Math.round(59.5F * f1);
         int l1 = Math.round(34.25F * f);
         int i2 = this.w.hardcore ? Math.max(2, Math.round(f)) : 1;
         var1.fill(i1 - 1, j1 - 1, i1 + k1 + 1, j1 + l1 + 1, this.w.hardcore ? -3003605 : -14803425);
         var1.fill(i1 - 1 + i2, j1 - 1 + i2, i1 + k1 + 1 - i2, j1 + l1 + 1 - i2, -12961222);
         Identifier identifier = ZPlay.this.texture(this.w);
         if (identifier != null) {
            ZPlay.drawCover(var1, identifier, i1 - 1 + i2, j1 - 1 + i2, k1 + 2 - 2 * i2, l1 + 2 - 2 * i2, this.w.iw, this.w.ih);
         }

         if (this.w.hardcore) {
            float f2 = l1 * 0.3F;
            ZPlay.hardcoreHeart(var1, i1 + k1 / 2.0F - f2 / 2.0F, j1 + l1 * 0.55F, f2);
         }

         float f4 = ZText.crisp(Math.max(0.75F, 0.8F * f));
         float f3 = i + 68.0F * f1;
         ZPlay.this.drawScaled(var1, ZText.ellipsize(ZPlay.this.minecraft.font, this.w.name, k * 0.6F / f4), f3, j + 15.75F * f, f4, -1, false);
         String s = this.w.hardcore ? L.t("Hardcore") : this.w.mode;
         if (!s.isEmpty()) {
            int j2 = Math.round(ZPlay.this.minecraft.font.width(s) * f4 + 4.0F * f1);
            int k2 = j + Math.round(23.25F * f);
            int l2 = j + Math.round(32.5F * f);
            var1.fill(Math.round(f3), k2, Math.round(f3) + j2, l2, this.w.hardcore ? -1013110 : -14803425);
            ZPlay.this.drawScaled(var1, s, f3 + 2.0F * f1, (k2 + l2) / 2.0F, f4, this.w.hardcore ? -14803425 : -1, false);
         }

         String s1 = ZPlay.mb(this.w.size);
         float f5 = i + k - 6.5F * f1;
         if (!s1.isEmpty()) {
            ZPlay.this.drawScaled(var1, s1, f5 - ZPlay.this.minecraft.font.width(s1) * f4, j + 16.25F * f, f4, -5131595, false);
         }

         ZPlay.this.drawScaled(var1, this.w.date, f5 - ZPlay.this.minecraft.font.width(this.w.date) * f4, j + 26.5F * f, f4, -5131595, false);
      }
   }

   static enum Look {
      LIGHT,
      DARK,
      GREEN,
      BAR,
      TILE;
   }

   static final class World {
      Object summary;
      String id;
      String name;
      String date;
      String mode = "";
      boolean hardcore;
      Path icon;
      Path preview;
      volatile long size = -1L;
      Identifier tex;
      boolean texTried;
      int iw = 1;
      int ih = 1;
   }
}
