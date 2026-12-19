package dev.bedrockui.menu;

import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

public class ZIrisShaders extends ZForm {
   public static Screen bypass;
   private final Screen parent;
   private final ZForm.Field search = new ZForm.Field("", 60, false, var0 -> {});
   private final List<String> packs = new ArrayList<>();
   private String lastFilter = "";
   private String loadError;
   private volatile boolean applying;
   private String iconPage;
   private static final Map<File, ZBrUi.Tex> shotTex = new ConcurrentHashMap<>();
   private static final Map<File, BufferedImage> shotReady = new ConcurrentHashMap<>();
   private static final Set<File> shotAsked = ConcurrentHashMap.newKeySet();

   public ZIrisShaders(Screen parent) {
        super("Shaders");
        this.parent = parent;
        refresh();
    }

   public static Screen replace(Screen var0) {
      if (var0 != null && var0 != bypass && ZOtherMods.irisMenu()) {
         if (!var0.getClass().getName().equals("net.irisshaders.iris.gui.screen.ShaderPackScreen")) {
            return null;
         } else {
            try {
               java.lang.reflect.Field field = var0.getClass().getDeclaredField("parent");
               field.setAccessible(true);
               ZIrisShaders zirisshaders = new ZIrisShaders((Screen)field.get(var0));
               return zirisshaders.loadError != null && zirisshaders.packs.isEmpty() ? null : zirisshaders;
            } catch (Throwable throwable) {
               System.out.println("[Orevista/Iris] " + throwable);
               return null;
            }
         }
      } else {
         return null;
      }
   }

   // ---------------- Iris (reflection) ----------------

    private static Object staticCall(String cls, String name) {
        try { return Class.forName(cls).getMethod(name).invoke(null); } catch (Throwable t) { return null; }
    }

   private static Object call(Object o, String name, Object... args) { return ZViaSettings.call(o, name, args); }

   private static Object config() { return staticCall("net.irisshaders.iris.Iris", "getIrisConfig"); }

   private static Object dirs() { return staticCall("net.irisshaders.iris.Iris", "getShaderpacksDirectoryManager"); }

   private void refresh() {
        packs.clear();
        loadError = null;
        try {
            Object m = dirs();
            Method en = m.getClass().getMethod("enumerate");
            for (Object o : (List<?>) en.invoke(m)) packs.add(String.valueOf(o));
        } catch (Throwable t) { loadError = String.valueOf(t.getCause() != null ? t.getCause() : t); }
    }

   private static boolean enabled() { return Boolean.TRUE.equals(call(config(), "areShadersEnabled")); }

   /** The pack picked in Iris' settings (even while shaders are off). */
    private static String chosen() {
        Object o = call(config(), "getShaderPackName");
        return o instanceof java.util.Optional<?> opt && opt.isPresent() ? String.valueOf(opt.get()) : null;
    }

   /** Like Iris' Apply: save the pack name, then turn shaders on/off and reload through IrisApi. */
    private void apply(String pack, boolean on) {
        if (applying) return;
        applying = true;
        try {
            if (pack != null) call(config(), "setShaderPackName", pack);
            Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);
            Object apiCfg = call(api, "getConfig");
            Method m = apiCfg.getClass().getMethod("setShadersEnabledAndApply", boolean.class);
            m.setAccessible(true);
            m.invoke(apiCfg, on);
            say(on ? L.t("Shader on: ") + display(pack != null ? pack : chosen()) : L.t("Shaders off"));
        } catch (Throwable t) {
            System.out.println("[Orevista/Iris] apply " + (t.getCause() != null ? t.getCause() : t));
            say(L.t("Iris couldn't load the shader. Check the chat or the log for the error."));
        }
        applying = false;
    }

   private void openFolder() {
        try {
            java.net.URI uri = (java.net.URI) call(dirs(), "getDirectoryUri");
            Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, uri);
        } catch (Throwable t) {
            try {
                java.net.URI uri = (java.net.URI) call(dirs(), "getDirectoryUri");
                java.awt.Desktop.getDesktop().browse(uri);
            } catch (Throwable t2) { say(L.t("Couldn't open the folder")); }
        }
    }

   /** The pack's settings: Orevista's screen built from the pack's own menus (Iris' screen if that fails). */
    private void openPackSettings() {
        if (!enabled() || chosen() == null) { say(L.t("Turn on a shader to see its settings")); return; }
        // only Orevista's settings screen: a pack without its own menu has nothing to show (no old Iris screen)
        if (!ZIrisOptions.available()) { say(L.t("This shader has no settings")); return; }
        try { minecraft.gui.setScreen(new ZIrisOptions(this)); }
        catch (Throwable t) { System.out.println("[Orevista/Iris] own settings " + t); say(L.t("Couldn't open the shader settings")); }
    }

   /** "ComplementaryUnbound_r5.9.3.zip" -> "ComplementaryUnbound r5.9.3". */
    private static String display(String pack) {
        if (pack == null) return "";
        String s = pack.endsWith(".zip") ? pack.substring(0, pack.length() - 4) : pack;
        return s.replace('_', ' ').trim();
    }

   @Override
    public void onFilesDrop(List<Path> files) {
        int n = 0;
        for (Path p : files) {
            try {
                String name = p.getFileName().toString();
                if (!(name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip") || Files.isDirectory(p))) continue;
                Object m = dirs();
                m.getClass().getMethod("copyPackIntoDirectory", String.class, Path.class).invoke(m, name, p);
                n++;
            } catch (Throwable t) { System.out.println("[Orevista/Iris] drop " + t); }
        }
        refresh();
        say(n > 0 ? L.t("Shaders added: ") + n : L.t("Drop shader .zip files"));
    }

   // ---------------- screen ----------------

    @Override protected String title() { return L.t("SHADERS"); }

   @Override protected void back() { commit(); minecraft.gui.setScreen(parent); }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == ZKeys.ESC && focused == null) { if (iconPage != null) { iconPage = null; scroll = 0; return true; } back(); return true; }
        return super.keyPressed(e);
    }

   @Override public void onClose() { back(); }

   @Override
   protected void left(GuiGraphicsExtractor var1) {
      int i = this.topH + 3 + Math.round(this.H * 0.012F) - Math.round(this.leftScroll);
      int k = Math.round(this.H * 0.07F);
      int l = Math.round(this.H * 0.048F);
      int i1 = Math.round(this.W * 0.012F);
      int j1 = this.leftW - 2 * i1;
      int k1 = Math.round(this.H * 0.07F);
      this.field(var1, i1, i, j1, k1, this.search, false, L.t("Search shader…"));
      int l1 = Math.round(k1 * 0.45F);
      int i2 = i1 + j1 - l1 - Math.round(this.W * 0.008F);
      int j2 = i + (k1 - l1) / 2;
      if (this.search.value.isEmpty()) {
         ZFriends.drawSearchGlyph(var1, i2, j2, l1);
      } else {
         ZFriends.drawCross(var1, i2 + l1 / 2, j2 + l1 / 2, l1);
         this.hit(i2 - 4, i, i1 + j1, i + k1, () -> {
            this.search.value = "";
            this.scroll = 0.0F;
         });
      }

      int j = i + k1 + Math.round(this.H * 0.012F);
      this.filter = this.search.value.trim();
      if (!this.filter.equals(this.lastFilter)) {
         this.lastFilter = this.filter;
         this.scroll = 0.0F;
      }

      var1.fill(0, j + l - 2, this.leftW, j + l, -14803426);
      this.fit(var1, "Iris", this.W * 0.019F, j + l / 2.0F + 1.0F, this.leftW - this.W * 0.04F, this.ts, -5197648, false);
      j += l;
      this.category(var1, j, k, L.t("Shader Packs"), ZSettings.IC_VIDEO, ZSettings.IC_VIDEO_P, this.filter.isBlank() && this.iconPage == null, () -> {
         this.search.value = "";
         this.scroll = 0.0F;
         this.iconPage = null;
      });
      j += k;
      this.category(var1, j, k, L.t("Shader Settings"), TogHover.IC_MGEAR, TogHover.IC_MGEAR_P, false, this::openPackSettings);
      j += k;
      this.category(var1, j, k, L.t("Open Shader Folder"), TogHover.IC_FOLDER, TogHover.IC_FOLDER_P, false, this::openFolder);
      j += k;
      this.category(var1, j, k, L.t("Refresh List"), TogHover.IC_REFRESH, TogHover.IC_REFRESH_P, false, () -> {
         this.refresh();
         this.say(L.t("List updated"));
      });
      j += k;
      this.leftContentH = j - i + Math.round(this.H * 0.02F);
   }

   @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        if (iconPage != null) return iconPage(g, y);
        boolean on = enabled();
        String now = chosen();
        y += Math.round(sp * 0.8f);
        y = heading(g, L.t("Shaders"), y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        if (filter.isBlank()) {
            y = toggleRow(g, y, L.t("Use Shaders"),
                on && now != null ? L.t("You're using ") + display(now) + L.t(". Turn it off to play without shaders (better performance).")
                                  : L.t("Pick a pack from the list to give your world realistic lighting, shadows and water."),
                on, now == null, () -> apply(null, !on));
        }
        y += Math.round(sp * 0.8f);
        y = heading(g, (filter.isBlank() ? L.t("Your shader packs (") + packs.size() + ")" : L.t("Results for \"") + filter + "\""), y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        if (loadError != null) { y += sp; return desc(g, L.t("Iris couldn't read the shader folder: ") + loadError, y, cx1 - cx0) + sp; }
        if (packs.isEmpty()) {
            y += sp;
            y = desc(g, L.t("You don't have any shaders yet. Press \"Open Shader Folder\" and put the .zip files you download there, or drag them onto this window."), y, cx1 - cx0);
            return y + sp;
        }
        int shown = 0;
        String f = norm(filter);
        for (String p : packs) {
            if (!filter.isBlank() && !norm(p).contains(f)) continue;
            y = packRow(g, y, p, on && p.equals(now), !on && p.equals(now));
            shown++;
        }
        if (shown == 0) { y += sp; y = desc(g, L.t("No shaders match your search."), y, cx1 - cx0); }
        y += sp;
        y = desc(g, L.t("Tip: drag shader .zip files onto this window to add them."), y, cx1 - cx0);
        return y + sp;
    }

   /** The pack's file or folder inside Iris' shaderpacks folder. */
    private static java.io.File packFile(String pack) {
        try { return new java.io.File(new java.io.File((java.net.URI) call(dirs(), "getDirectoryUri")), pack); } catch (Throwable t) { return null; }
    }

   /** Your screenshots, newest first (for "Use a screenshot"). */
    private static java.util.List<java.io.File> screenshots() {
        java.io.File[] fs = new java.io.File("screenshots").listFiles((d, n) -> { String l = n.toLowerCase(java.util.Locale.ROOT); return l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg"); });
        if (fs == null) return java.util.List.of();
        java.util.List<java.io.File> l = new java.util.ArrayList<>(java.util.List.of(fs));
        l.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return l.size() > 30 ? l.subList(0, 30) : l;
    }

   /** A small square thumbnail of a screenshot (loaded in the background). */
    private static ZBrUi.Tex thumb(java.io.File f) {
        java.awt.image.BufferedImage img = shotReady.remove(f);
        if (img != null) {
            try { ZFriends.Tex up = ZFriends.upload(img, "shader_shot_" + Math.abs(f.getName().hashCode())); shotTex.put(f, new ZBrUi.Tex(up.id(), up.w(), up.h(), up.w(), up.h(), null)); } catch (Throwable ignored) {}
        }
        if (shotAsked.add(f)) {
            Thread t = new Thread(() -> {
                try { java.awt.image.BufferedImage i = javax.imageio.ImageIO.read(f); if (i != null) shotReady.put(f, ZShaderIcons.square(i, 96)); } catch (Throwable ignored) {}
            }, "Orevista shot thumb");
            t.setDaemon(true);
            t.start();
        }
        return shotTex.get(f);
    }

   private int iconPage(GuiGraphicsExtractor var1, int var2) {
      String s = this.iconPage;
      File file1 = packFile(s);
      var2 += Math.round(this.sp * 0.8F);
      var2 = this.heading(var1, L.t("Icon of ") + display(s), var2);
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 = this.buttonLink(var1, var2, "< " + L.t("Back to the list"), () -> {
         this.iconPage = null;
         this.scroll = 0.0F;
      });
      var2 += this.sp;
      int i = Math.round(this.H * 0.22F);
      var1.fill(this.cx0 - 1, var2 - 1, this.cx0 + i + 1, var2 + i + 1, -14803426);
      var1.fill(this.cx0, var2, this.cx0 + i, var2 + i, -13553101);
      ZBrUi.Tex zbrui$tex = ZShaderIcons.icon(s, file1);
      if (zbrui$tex != null) {
         ZBrUi.part(var1, zbrui$tex, this.cx0, var2, i, i, 0.0F, 0.0F, zbrui$tex.w(), zbrui$tex.h());
      } else {
         ZModIcons.drawIcon(var1, ZSettings.IC_VIDEO, ZSettings.IC_VIDEO_P, this.cx0 + i * 0.15F, var2 + i * 0.15F, i * 0.7F);
      }

      String s1 = ZShaderIcons.sourceOf(s);
      float f = this.cx0 + i + this.W * 0.02F;
      this.text(var1, display(s), f, var2 + this.lh, this.ts, -1, false);
      String s2 = s1.isEmpty() ? L.t("No icon: Modrinth doesn't know this shader. Add an image of your own.") : L.t("Icon: ") + s1;
      int j = var2 + Math.round(this.lh * 2.2F);

      for (String s3 : this.wrap(s2, this.cx1 - f, this.ts)) {
         this.text(var1, s3, f, j, this.ts, -5197648, false);
         j += Math.round(this.lh * 1.3F);
      }

      var2 += i + this.sp;
      int l1 = Math.round(this.H * 0.075F);
      int i2 = (this.cx1 - this.cx0 - Math.round(this.W * 0.01F)) / 2;
      this.button(
         var1,
         this.cx0,
         var2,
         i2,
         l1,
         L.t("Choose an Image from Your PC"),
         0,
         () -> ZSkins.pickFile(L.t("Choose shader icon"), L.t("Images (*.png, *.jpg)|*.png;*.jpg;*.jpeg"), "png jpg jpeg", var3x -> {
            if (var3x != null) {
               boolean flag1 = ZShaderIcons.setCustom(s, var3x, file1);
               this.minecraft.execute(() -> this.say(flag1 ? L.t("Icon changed") : L.t("Couldn't read that image")));
            }
         })
      );
      this.button(var1, this.cx0 + i2 + Math.round(this.W * 0.01F), var2, i2, l1, L.t("Search Modrinth Again"), 0, () -> {
         ZShaderIcons.retryModrinth(s, file1);
         this.say(L.t("Searching Modrinth…"));
      });
      var2 += l1 + Math.round(this.sp * 0.6F);
      if (ZShaderIcons.hasCustom(s)) {
         this.button(var1, this.cx0, var2, this.cx1 - this.cx0, l1, L.t("Remove Your Image"), 2, () -> {
            ZShaderIcons.removeCustom(s, file1);
            this.say(L.t("Image removed"));
         });
         var2 += l1 + Math.round(this.sp * 0.6F);
      }

      var2 += this.sp;
      var2 = this.heading(var1, L.t("Use One of Your Screenshots"), var2);
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH + Math.round(this.sp * 0.6F);
      List list = screenshots();
      if (list.isEmpty()) {
         var2 = this.desc(var1, L.t("You don't have any screenshots. Press F2 in game to take one."), var2, this.cx1 - this.cx0);
         return var2 + this.sp;
      } else {
         byte b0 = 5;
         int k = Math.round(this.W * 0.008F);
         int l = (this.cx1 - this.cx0 - k * (b0 - 1)) / b0;

         for (int i1 = 0; i1 < list.size(); i1++) {
            File file2 = (File)list.get(i1);
            int j1 = this.cx0 + i1 % b0 * (l + k);
            int k1 = var2 + i1 / b0 * (l + k);
            boolean flag = this.over(j1, k1, j1 + l, k1 + l);
            var1.fill(j1 - 1, k1 - 1, j1 + l + 1, k1 + l + 1, flag ? -1 : -14803426);
            var1.fill(j1, k1, j1 + l, k1 + l, -13553101);
            ZBrUi.Tex zbrui$tex1 = thumb(file2);
            if (zbrui$tex1 != null) {
               ZBrUi.part(var1, zbrui$tex1, j1, k1, l, l, 0.0F, 0.0F, zbrui$tex1.w(), zbrui$tex1.h());
            }

            this.hit(
               j1, k1, j1 + l, k1 + l, () -> this.say(ZShaderIcons.setCustom(s, file2, file1) ? L.t("Icon changed") : L.t("Couldn't read that image"))
            );
         }

         var2 += (list.size() + b0 - 1) / b0 * (l + k);
         return var2 + this.sp;
      }
   }

   private int buttonLink(GuiGraphicsExtractor g, int y, String t, Runnable r) {
        int rh = Math.round(H * 0.08f);
        boolean hov = over(rightX, y, W, y + rh);
        if (hov) g.fill(rightX, y, W, y + rh, 0xFF5A5B5C);
        text(g, t, cx0, y + rh / 2f, ts, 0xFFFFFFFF, false);
        hit(rightX, y, cx1, y + rh, r);
        y += rh;
        sep(g, y);
        return y + sepH;
    }

   private int packRow(GuiGraphicsExtractor var1, int var2, String var3, boolean var4, boolean var5) {
      int i = Math.round(this.H * 0.1F);
      boolean flag = this.over(this.rightX, var2, this.W, var2 + i);
      if (var4) {
         var1.fill(this.rightX, var2, this.W, var2 + i, -12810969);
      } else if (flag) {
         var1.fill(this.rightX, var2, this.W, var2 + i, -10855588);
      }

      int j = Math.round(i * 0.72F);
      int k = this.cx0;
      int l = var2 + (i - j) / 2;
      boolean flag1 = this.over(k, l, k + j, l + j);
      var1.fill(k - 1, l - 1, k + j + 1, l + j + 1, flag1 ? -1 : -14803426);
      var1.fill(k, l, k + j, l + j, var4 ? -14000613 : -13553101);
      ZBrUi.Tex zbrui$tex = ZShaderIcons.icon(var3, packFile(var3));
      if (zbrui$tex != null) {
         ZBrUi.part(var1, zbrui$tex, k, l, j, j, 0.0F, 0.0F, zbrui$tex.w(), zbrui$tex.h());
      } else {
         ZModIcons.drawIcon(var1, ZSettings.IC_VIDEO, ZSettings.IC_VIDEO_P, k + j * 0.15F, l + j * 0.15F, j * 0.7F);
      }

      if (flag1) {
         int i1 = Math.max(6, j / 3);
         var1.fill(k + j - i1, l + j - i1, k + j, l + j, -534897122);
         ZModIcons.drawIcon(var1, ZPlay.IC_PENCIL, ZPlay.IC_PENCIL_P, k + j - i1 + 1, l + j - i1 + 1, i1 - 2);
      }

      String s = var4 ? L.t("In Use") : (var5 ? L.t("Chosen (off)") : "");
      float f = s.isEmpty() ? 0.0F : this.font().width(s) * ZText.crisp(this.ts) + this.W * 0.02F;
      float f1 = k + j + this.W * 0.014F;
      float f2 = this.cx1 - f - f1 - this.W * 0.01F;
      this.fit(var1, display(var3), f1, var2 + i * 0.36F, f2, this.ts, -1, false);
      boolean flag2 = var3.toLowerCase(Locale.ROOT).endsWith(".zip");
      this.fit(var1, flag2 ? L.t(".zip file") : L.t("Folder"), f1, var2 + i * 0.68F, f2, this.ts, var4 ? -1640993 : -5197648, false);
      if (!s.isEmpty()) {
         this.text(var1, s, this.cx1 - f + this.W * 0.02F, var2 + i / 2.0F, this.ts, var4 ? -1 : -3092012, false);
      }

      this.hit(this.rightX, var2, this.cx1, var2 + i, () -> {
         if (var4) {
            this.openPackSettings();
         } else {
            this.apply(var3, true);
         }
      });
      this.hit(k, l, k + j, l + j, () -> {
         this.iconPage = var3;
         this.scroll = 0.0F;
      });
      var2 += i;
      this.sep(var1, var2);
      return var2 + this.sepH;
   }
}
