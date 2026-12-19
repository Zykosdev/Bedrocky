package dev.bedrockui.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.Person;
import net.fabricmc.loader.api.metadata.CustomValue.CvObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public class ZMods extends ZForm {
   private final Screen parent;
   private final List<ZMods.Entry> entries = new ArrayList<>();
   private ZMods.Entry selected;
   private final ConcurrentLinkedQueue<Runnable> doLater = new ConcurrentLinkedQueue<>();
   private boolean showLibs;
   private final ZForm.Field search = new ZForm.Field("", 40, false, var0 -> {});
   private static final Map<String, Object> configFactories = new HashMap<>();
   private static boolean factoriesLoaded;
   private static final Map<String, Object> icons = new ConcurrentHashMap<>();
   private final Map<ZMods.Entry, Boolean> pendingToggle = new HashMap<>();
   private static final Set<String> BUILTIN = Set.of("java", "minecraft", "fabricloader", "mixinextras");
   private static final Map<String, String> OWN_SCREENS = Map.of(
      "villager-news-addon-port",
      "dev.sealiee.villagernews.client.gui.VnSettingsScreen",
      "villagernews",
      "dev.sealiee.villagernews.client.gui.VnSettingsScreen",
      "ans",
      "com.ans.perfutil.AnsHubScreen"
   );

   public ZMods(Screen parent) {
        super(L.t("Mods"));
        this.parent = parent;
        load();
    }

   @Override protected String title() { return "MODS"; }

   @Override protected void back() { commit(); minecraft.gui.setScreen(parent); }

   @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
        try { if (parent != null) { parent.extractBackground(g, -1, -1, pt); return; } } catch (Throwable ignored) {}
        super.extractBackground(g, mx, my, pt);
    }

   private void load() {
        entries.clear();
        Path modsDir = FabricLoader.getInstance().getGameDir().resolve("mods").toAbsolutePath().normalize();
        for (ModContainer c : FabricLoader.getInstance().getAllMods()) {
            ModMetadata m = c.getMetadata();
            Entry e = new Entry();
            e.container = c;
            e.id = m.getId();
            e.name = m.getName() == null || m.getName().isBlank() ? m.getId() : m.getName();
            e.version = m.getVersion().getFriendlyString();
            e.description = m.getDescription() == null ? "" : m.getDescription();
            m.getAuthors().forEach(p -> e.authors.add(p.getName()));
            try { e.links.putAll(m.getContact().asMap()); } catch (Throwable ignored) {}
            e.license = String.join(", ", m.getLicense());
            e.env = switch (String.valueOf(m.getEnvironment())) { case "CLIENT" -> L.t("Client"); case "SERVER" -> L.t("Server"); default -> L.t("Client and Server"); };
            for (ModContainer ch : c.getContainedMods()) e.children.add(ch.getMetadata().getName());
            m.getDepends().forEach(d -> { if (!BUILTIN.contains(d.getModId())) e.depends.add(d.getModId()); });
            boolean modmenuLib = false;
            try {
                if (m.containsCustomValue("modmenu")) {
                    var cv = m.getCustomValue("modmenu").getAsObject();
                    if (cv.containsKey("badges")) for (var b : cv.get("badges").getAsArray()) if ("library".equals(b.getAsString())) modmenuLib = true;
                    if (cv.containsKey("parent")) modmenuLib = true;
                }
            } catch (Throwable ignored) {}
            e.library = BUILTIN.contains(e.id) || c.getContainingMod().isPresent() || modmenuLib || e.id.startsWith("fabric-") && !e.id.equals("fabric-api");
            try {
                List<Path> paths = c.getOrigin().getPaths();
                if (paths.size() == 1) {
                    Path p = paths.get(0).toAbsolutePath().normalize();
                    if (p.getParent() != null && p.getParent().equals(modsDir) && p.toString().endsWith(".jar")) e.file = p.toFile();
                }
            } catch (Throwable ignored) {}
            e.iconPath = m.getIconPath(64).orElse(null);
            entries.add(e);
        }
        // turned-off mods (renamed .jar.disabled): read their name from inside the jar
        File[] off = modsDir.toFile().listFiles((d, n) -> n.endsWith(".jar.disabled"));
        if (off != null) for (File f : off) {
            Entry e = new Entry();
            e.file = f; e.disabled = true;
            e.id = f.getName(); e.name = f.getName().replace(".jar.disabled", ""); e.version = ""; e.description = L.t("Disabled. Turn it on and restart the game to load it.");
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f)) {
                var je = z.getEntry("fabric.mod.json");
                if (je != null) {
                    var o = com.google.gson.JsonParser.parseString(new String(z.getInputStream(je).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                    if (o.has("name")) e.name = o.get("name").getAsString();
                    if (o.has("version")) e.version = o.get("version").getAsString();
                    if (o.has("id")) e.id = o.get("id").getAsString() + "#off";
                }
            } catch (Throwable ignored) {}
            // turned off while the game runs (Hotwire): the loaded mod keeps its entry, now pointing at the .disabled jar
            Entry loaded = null;
            for (Entry x : entries) if (!x.disabled && (x.id + "#off").equals(e.id)) { loaded = x; break; }
            if (loaded != null) { loaded.file = f; continue; }
            entries.add(e);
        }
        // deleted from the store: gone from the list even while Windows still holds the file
        entries.removeIf(x -> ZTrash.isDeleted(x.id.replace("#off", "")) || (x.file != null && ZTrash.pending(x.file)));
        entries.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
        loadFactories();
    }

   /** Settings screens from every mod's "modmenu" entrypoint (works with Mod Menu or with Orevista's copy of its API). */
    private static void loadFactories() {
        if (factoriesLoaded) return;
        factoriesLoaded = true;
        try {
            for (var c : FabricLoader.getInstance().getEntrypointContainers("modmenu", Object.class)) {
                String id = c.getProvider().getMetadata().getId();
                try {
                    Object api = c.getEntrypoint();
                    for (Method m : api.getClass().getMethods()) {
                        if (m.getName().equals("getModConfigScreenFactory") && m.getParameterCount() == 0) {
                            Object f = m.invoke(api);
                            if (f != null) configFactories.putIfAbsent(id, f);
                        }
                        if (m.getName().equals("getProvidedConfigScreenFactories") && m.getParameterCount() == 0) {
                            Object map = m.invoke(api);
                            if (map instanceof Map<?, ?> mm) for (var en : mm.entrySet()) if (en.getValue() != null) configFactories.putIfAbsent(String.valueOf(en.getKey()), en.getValue());
                        }
                    }
                } catch (Throwable t) { System.out.println("[Orevista/Mods] settings of " + id + ": " + t); }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Mods] " + t); }
    }

   /** The mod's own settings screen from OWN_SCREENS, or null. Takes (Screen) or (Screen, String page). */
    static Screen ownScreen(String id, Screen parent) {
        String cn = OWN_SCREENS.get(id);
        if (cn == null) return null;
        try {
            Class<?> c = Class.forName(cn);
            for (java.lang.reflect.Constructor<?> k : c.getConstructors()) {
                Class<?>[] pt = k.getParameterTypes();
                if (pt.length == 1 && pt[0].isAssignableFrom(Screen.class)) return (Screen) k.newInstance(parent);
            }
            for (java.lang.reflect.Constructor<?> k : c.getConstructors()) {
                Class<?>[] pt = k.getParameterTypes();
                if (pt.length == 2 && pt[0].isAssignableFrom(Screen.class) && !pt[1].isPrimitive()) return (Screen) k.newInstance(parent, null);
            }
        } catch (Throwable t) { System.out.println("[Orevista/Mods] open settings " + id + ": " + (t.getCause() != null ? t.getCause() : t)); }
        return null;
    }

   private static boolean hasOwnScreen(String id) {
        String cn = OWN_SCREENS.get(id);
        if (cn == null) return false;
        try { Class.forName(cn); return true; } catch (Throwable t) { return false; }
    }

   private Screen configScreen(Entry e) {
        if ("orevista".equals(e.id)) return new ZOrevista(this);
        Object f = configFactories.get(e.id);
        if (f == null && hasOwnScreen(e.id)) return ownScreen(e.id, this);
        if (f == null) return null;
        try {
            for (Method m : f.getClass().getMethods())
                if (m.getName().equals("create") && m.getParameterCount() == 1) { m.setAccessible(true); return (Screen) m.invoke(f, this); }
        } catch (Throwable t) { System.out.println("[Orevista/Mods] open settings " + e.id + ": " + (t.getCause() != null ? t.getCause() : t)); }
        return null;
    }

   private ZFriends.Tex icon(ZMods.Entry var1) {
      if (ZModIcons.animIcon(var1) != null) {
         return ZModIcons.animIcon(var1);
      } else if (!var1.disabled && var1.iconPath != null) {
         Object object = icons.get(var1.id);
         if (object instanceof ZFriends.Tex zfriends$tex1) {
            return zfriends$tex1;
         } else if (object instanceof BufferedImage bufferedimage) {
            try {
               ZFriends.Tex zfriends$tex = ZFriends.upload(bufferedimage, "modicon_" + ZFriends.texSeq++);
               icons.put(var1.id, zfriends$tex);
               return zfriends$tex;
            } catch (Throwable throwable) {
               icons.put(var1.id, Boolean.FALSE);
               return null;
            }
         } else {
            if (object == null) {
               icons.put(var1.id, Boolean.TRUE);
               Thread thread = new Thread(() -> {
                  try {
                     Path path = var1.container.findPath(var1.iconPath).orElse(null);
                     BufferedImage bufferedimage1 = path == null ? null : ImageIO.read(Files.newInputStream(path));
                     icons.put(var1.id, bufferedimage1 == null ? Boolean.FALSE : bufferedimage1);
                  } catch (Throwable throwable1) {
                     icons.put(var1.id, Boolean.FALSE);
                  }
               }, "Orevista mod icon");
               thread.setDaemon(true);
               thread.start();
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private List<Entry> visible() {
        String f = norm(search.value.trim());
        List<Entry> out = new ArrayList<>();
        for (Entry e : entries) {
            if (e.library && !showLibs && f.isEmpty()) continue;
            if (!f.isEmpty() && !norm(e.name).contains(f) && !norm(e.id).contains(f) && !norm(e.description).contains(f) && !norm(String.join(" ", e.authors)).contains(f)) continue;
            out.add(e);
        }
        return out;
    }

   @Override
   protected void left(GuiGraphicsExtractor var1) {
      int i = this.topH + 3;
      int j = Math.round(i - this.leftScroll);
      int k = Math.round(this.W * 0.012F);
      int l = this.leftScrollbarX() - Math.round(this.W * 0.006F);
      int i1 = j + Math.round(this.H * 0.014F);
      int j1 = Math.round(this.H * 0.07F);
      this.field(var1, k, i1, l - k, j1, this.search, false, L.t("Search mods…"));
      int k1 = Math.round(j1 * 0.45F);
      int l1 = l - k1 - Math.round(this.W * 0.008F);
      int i2 = i1 + (j1 - k1) / 2;
      if (this.search.value.isEmpty()) {
         ZFriends.drawSearchGlyph(var1, l1, i2, k1);
      } else {
         ZFriends.drawCross(var1, l1 + k1 / 2, i2 + k1 / 2, k1);
         this.hit(l1 - 4, i1, l, i1 + j1, () -> {
            this.search.value = "";
            this.leftScroll = 0.0F;
         });
      }

      i1 += j1 + Math.round(this.H * 0.012F);
      int j2 = 0;
      int k2 = 0;

      for (ZMods.Entry zmods$entry : this.entries) {
         if (zmods$entry.library) {
            k2++;
         } else {
            j2++;
         }
      }

      this.fit(var1, j2 + L.t(" mods · ") + k2 + L.t(" libraries"), k, i1 + this.lh / 2.0F, l - k - this.W * 0.09F, this.ts * 0.85F, -5197648, false);
      int k3 = Math.round(this.W * 0.085F);
      int l3 = Math.round(this.lh * 1.6F);
      this.button(
         var1,
         l - k3,
         i1 - Math.round(l3 * 0.15F),
         k3,
         l3,
         this.showLibs ? L.t("Hide Libs") : L.t("Show Libs"),
         this.showLibs ? 7 : 0,
         () -> this.showLibs = !this.showLibs
      );
      i1 += Math.round(this.lh * 1.8F);
      KxFx.fill(var1, 0, i1, l, i1 + 2, -14803426);
      i1 += 2;
      int l2 = Math.round(this.H * 0.1F);
      List<ZMods.Entry> list = this.visible();

      Runnable runnable;
      while ((runnable = this.doLater.poll()) != null) {
         try {
            runnable.run();
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Mods] " + throwable);
         }
      }

      if (this.selected == null && !list.isEmpty()) {
         this.selected = (ZMods.Entry)list.get(0);
      }

      for (ZMods.Entry zmods$entry1 : list) {
         boolean flag = zmods$entry1 == this.selected;
         boolean flag1 = !flag && this.over(0, i1, l, i1 + l2);
         if (flag || flag1) {
            KxFx.fill(var1, 0, i1, l, i1 + l2, flag ? -12039862 : -12829378);
         }

         if (flag) {
            KxFx.fill(var1, 0, i1, l, i1 + 2, -10855588);
            KxFx.fill(var1, 0, i1 + l2 - 2, l, i1 + l2, -10855588);
         }

         int i3 = Math.round(l2 * 0.7F);
         int j3 = i1 + (l2 - i3) / 2;
         KxFx.fill(var1, k - 1, j3 - 1, k + i3 + 1, j3 + i3 + 1, -14803426);
         ZFriends.Tex zfriends$tex = this.icon(zmods$entry1);
         if (zfriends$tex != null) {
            ZPlay.drawTexture(var1, zfriends$tex.id(), k, j3, i3, i3);
         } else {
            KxFx.fill(var1, k, j3, k + i3, j3 + i3, zmods$entry1.disabled ? -12961222 : -10855588);
            ZModIcons.drawIcon(var1, TogHover.IC_MPUZZLE, TogHover.IC_MPUZZLE_P, k + i3 * 0.15F, j3 + i3 * 0.15F, i3 * 0.7F);
         }

         float f = k + i3 + this.W * 0.01F;
         float f1 = l - f - this.W * 0.006F;
         this.fit(var1, zmods$entry1.name, f, i1 + l2 * 0.34F, f1, this.ts, zmods$entry1.disabled ? -7631987 : -1, false);
         String s = zmods$entry1.disabled ? L.t("Disabled") : zmods$entry1.version + (zmods$entry1.library ? L.t(" · Library") : "");
         this.fit(var1, s, f, i1 + l2 * 0.7F, f1, this.ts * 0.8F, zmods$entry1.disabled ? -2069910 : -5197648, false);
         this.hit(0, i1, l, i1 + l2, () -> {
            this.selected = zmods$entry1;
            this.scroll = 0.0F;
         });
         i1 += l2;
      }

      if (list.isEmpty()) {
         this.text(var1, L.t("No matching mods"), k, i1 + l2 / 2.0F, this.ts, -5197648, false);
         i1 += l2;
      }

      this.leftContentH = i1 + Math.round(this.H * 0.02F) - j;
   }

   @Override
   protected int content(GuiGraphicsExtractor var1, int var2) {
      ZMods.Entry zmods$entry = this.selected;
      if (zmods$entry == null) {
         return var2;
      } else {
         var2 += this.sp;
         int i = Math.round(this.H * 0.16F);
         KxFx.fill(var1, this.cx0 - 2, var2 - 2, this.cx0 + i + 2, var2 + i + 2, -14803426);
         ZFriends.Tex zfriends$tex = this.icon(zmods$entry);
         if (zfriends$tex != null) {
            ZPlay.drawTexture(var1, zfriends$tex.id(), this.cx0, var2, i, i);
         } else {
            KxFx.fill(var1, this.cx0, var2, this.cx0 + i, var2 + i, -10855588);
            ZModIcons.drawIcon(var1, TogHover.IC_MPUZZLE, TogHover.IC_MPUZZLE_P, this.cx0 + i * 0.15F, var2 + i * 0.15F, i * 0.7F);
         }

         float f = this.cx0 + i + this.W * 0.02F;
         float f1 = this.cx1 - f;
         ZText.fit(var1, this.font(), zmods$entry.name, f, var2 + i * 0.2F, f1, this.ts * 1.35F, -1, false, true);
         this.fit(var1, zmods$entry.version.isEmpty() ? "" : L.t("Version ") + zmods$entry.version, f, var2 + i * 0.52F, f1, this.ts, -3092012, false);
         if (!zmods$entry.authors.isEmpty()) {
            this.fit(var1, L.t("Created by ") + String.join(", ", zmods$entry.authors), f, var2 + i * 0.8F, f1, this.ts, -5197648, false);
         }

         var2 += i + this.sp;
         int j = Math.round(this.H * 0.085F);
         int k = Math.round(this.W * 0.01F);
         Object object = !"orevista".equals(zmods$entry.id) && !hasOwnScreen(zmods$entry.id) ? configFactories.get(zmods$entry.id) : Boolean.TRUE;
         if (object != null && !zmods$entry.disabled) {
            this.button(var1, this.cx0, var2, this.cx1 - this.cx0, j, L.t("Mod Settings"), 1, () -> {
               Screen screen = this.configScreen(zmods$entry);
               if (screen != null) {
                  this.minecraft.gui.setScreen(screen);
               } else {
                  this.say(L.t("This mod doesn't have a settings screen"));
               }
            });
            var2 += j + Math.round(this.sp * 0.5F);
         }

         String[][] astring = new String[][]{{"homepage", L.t("Website")}, {"sources", L.t("Source Code")}, {"issues", L.t("Issues")}};
         ArrayList arraylist = new ArrayList();

         for (String[] astring1 : astring) {
            if (zmods$entry.links.containsKey(astring1[0]) && zmods$entry.links.get(astring1[0]).startsWith("http")) {
               arraylist.add(new String[]{astring1[1], zmods$entry.links.get(astring1[0])});
            }
         }

         if (!arraylist.isEmpty()) {
            int l = arraylist.size();
            int i1 = (this.cx1 - this.cx0 - k * (l - 1)) / l;

            for (int j1 = 0; j1 < l; j1++) {
               String s = ((String[])arraylist.get(j1))[1];
               this.button(
                  var1,
                  this.cx0 + j1 * (i1 + k),
                  var2,
                  j1 == l - 1 ? this.cx1 - (this.cx0 + j1 * (i1 + k)) : i1,
                  j,
                  ((String[])arraylist.get(j1))[0],
                  0,
                  () -> this.openLink(s)
               );
            }

            var2 += j;
         }

         var2 += this.sp;
         this.sep(var1, var2);
         var2 += this.sepH;
         if (zmods$entry.file != null && !zmods$entry.id.equals("orevista") && !zmods$entry.id.equals("fabric-api")) {
            Boolean obool = this.pendingToggle.get(zmods$entry);
            boolean flag = !zmods$entry.file.getName().endsWith(".disabled");
            var2 = this.toggleRow(
               var1,
               var2,
               L.t("Enabled"),
               obool != null ? L.t("Applies when the game restarts") : L.t("Turn it off so it won't load the next time you open the game"),
               flag,
               false,
               () -> this.toggle(zmods$entry, !flag)
            );
         }

         if (!zmods$entry.description.isEmpty()) {
            var2 += this.sp;
            var2 = this.label(var1, L.t("Description"), var2, -1);
            var2 += Math.round(this.lh * 0.45F);
            var2 = this.desc(var1, zmods$entry.description, var2, this.cx1 - this.cx0);
            var2 += Math.round(this.sp * 0.4F);
            this.sep(var1, var2);
            var2 += this.sepH;
         }

         var2 = this.info(var1, var2, "ID", zmods$entry.id.replace("#off", ""));
         if (!zmods$entry.env.isEmpty()) {
            var2 = this.info(var1, var2, L.t("Runs On"), zmods$entry.env);
         }

         if (!zmods$entry.license.isEmpty()) {
            var2 = this.info(var1, var2, L.t("License"), zmods$entry.license);
         }

         if (!zmods$entry.depends.isEmpty()) {
            var2 = this.info(var1, var2, L.t("Requires"), String.join(", ", zmods$entry.depends));
         }

         if (!zmods$entry.children.isEmpty()) {
            var2 = this.info(var1, var2, L.t("Includes"), String.join(", ", zmods$entry.children));
         }

         if (zmods$entry.file != null) {
            var2 = this.info(var1, var2, L.t("File"), zmods$entry.file.getName());
         }

         var2 += this.sp;
         this.button(var1, this.cx0, var2, this.cx1 - this.cx0, j, L.t("Open Mods Folder"), 0, this::openFolder);
         var2 += j + Math.round(this.sp * 0.5F);
         var2 = this.desc(
            var1, L.t("To add mods, drag the .jar files into this window. They'll load when the game restarts."), var2, this.cx1 - this.cx0
         );
         return var2 + this.sp;
      }
   }

   private int info(GuiGraphicsExtractor g, int y, String k, String v) {
        y += Math.round(sp * 0.6f);
        float kw = Math.min((cx1 - cx0) * 0.3f, font().width(k) * ZText.crisp(ts) + W * 0.02f);
        text(g, k, cx0, y + lh / 2f, ts, 0xFFB0B0B0, false);
        List<String> lines = wrap(v, cx1 - cx0 - kw, ts);
        for (String l : lines) { text(g, l, cx0 + kw, y + lh / 2f, ts, 0xFFFFFFFF, false); y += Math.round(lh * 1.35f); }
        return y;
    }

   private void toggle(Entry e, boolean on) {
        // with Hotwire: the same switch the Marketplace uses (it can turn mods on and off while the game runs)
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("hotwire")) {
            String id = e.id.replace("#off", "");
            try {
                Class<?> api = Class.forName("dev.moon.hotwire.api.HotwireApi");
                Object hw = api.getMethod("getInstance").invoke(null);
                java.util.Optional<?> st = (java.util.Optional<?>) api.getMethod("findMod", String.class).invoke(hw, id);
                if (hw != null && st.isPresent()) {
                    say(on ? L.t("Turning on…") : L.t("Turning off…"));
                    @SuppressWarnings("unchecked")
                    java.util.concurrent.CompletableFuture<Object> f = (java.util.concurrent.CompletableFuture<Object>) api.getMethod(on ? "turnOn" : "turnOff", java.util.Collection.class).invoke(hw, java.util.List.of(id));
                    f.whenComplete((res, err) -> doLater.add(() -> hotwireDone(e, on, res, err)));
                    return;
                }
            } catch (Throwable t) { System.out.println("[Orevista/Mods] Hotwire " + (t.getCause() != null ? t.getCause() : t)); }
        }
        // without Hotwire: rename the jar like Prism (takes effect on restart)
        File cur = e.file;
        String n = cur.getName();
        File target = new File(cur.getParentFile(), on ? n.replaceAll("\\.disabled$", "") : (n.endsWith(".disabled") ? n : n + ".disabled"));
        if (target.equals(cur)) return;
        if (target.exists()) { say(L.t("A file with that name already exists")); return; }
        Boolean was = pendingToggle.get(e);
        if (cur.renameTo(target)) {
            e.file = target;
            if (was != null) pendingToggle.remove(e); else pendingToggle.put(e, on);
            say(on ? L.t("It will load the next time you open the game") : L.t("It won't load the next time you open the game"));
            return;
        }
        // Windows holds a loaded mod's jar while the game runs: rename it right after the game closes
        File orig = e.origFile != null ? e.origFile : cur;
        if (e.origFile == null) e.origFile = cur;
        String pend = ZTrash.renamedTo(orig);
        if (pend != null) {   // switched back before closing: nothing to do any more
            ZTrash.renameAtExit(new File(pend), orig);
            e.file = orig; pendingToggle.remove(e);
            say(L.t("Done: it stays as it was"));
            return;
        }
        ZTrash.renameAtExit(orig, target);
        e.file = target;
        pendingToggle.put(e, on);
        say(on ? L.t("It will turn on after you close and reopen the game") : L.t("It will turn off after you close and reopen the game"));
    }

   /** Hotwire's answer: done now, at the next start, or why not. */
    private void hotwireDone(Entry e, boolean on, Object res, Throwable err) {
        if (err != null) { say(L.t("It didn't work: ") + (err.getCause() != null ? err.getCause().getMessage() : err.getMessage())); return; }
        try {
            String k = String.valueOf(res.getClass().getMethod("kind").invoke(res));
            String msg = String.valueOf(res.getClass().getMethod("message").invoke(res));
            if (k.equals("DONE") || k.equals("NEEDS_REOPEN")) {
                say(k.equals("NEEDS_REOPEN") ? (on ? L.t("It will turn on after you close and reopen the game") : L.t("It will turn off after you close and reopen the game")) : on ? L.t("Mod turned on") : L.t("Mod turned off"));
                String keep = e.id.replace("#off", "");
                load();
                for (Entry x : entries) if (x.id.replace("#off", "").equals(keep)) { selected = x; break; }
            } else say(msg == null || msg.isBlank() || msg.equals("null") ? L.t("It didn't work") : msg);
        } catch (Throwable t) { say(String.valueOf(t)); }
    }

   private void openFolder() {
        if (!ZPrefs.openFolder(FabricLoader.getInstance().getGameDir().resolve("mods").toFile())) say(L.t("Couldn't open the mods folder"));
    }

   private void openLink(String url) {
        ZPrefs.confirmLink(this, url);
    }

   /** Dropping .jar files on the window copies them into the mods folder. */
    public void onFilesDrop(List<Path> paths) {
        int ok = 0;
        Path mods = FabricLoader.getInstance().getGameDir().resolve("mods");
        for (Path p : paths) {
            if (!p.toString().toLowerCase(Locale.ROOT).endsWith(".jar")) continue;
            Path dst = mods.resolve(p.getFileName());
            if (Files.exists(dst)) continue;
            try { Files.copy(p, dst); ok++; } catch (Throwable ignored) {}
        }
        say(ok == 0 ? L.t("Drag mod .jar files here") : ok == 1 ? L.t("Mod added: it will load after a restart") : ok + L.t(" mods added: they will load after a restart"));
    }

   static void open(Screen var0) {
      if (!ZOtherMods.menuMods()) {
         try {
            Screen screen = (Screen)Class.forName("com.terraformersmc.modmenu.gui.ModsScreen").getConstructor(Screen.class).newInstance(var0);
            Minecraft.getInstance().gui.setScreen(screen);
            return;
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Mods] Mod Menu not available, using Orevista's list: " + throwable);
         }
      }

      Minecraft.getInstance().gui.setScreen(new ZMods(var0));
   }

   static Collection<String> withSettings() { loadFactories(); return configFactories.keySet(); }

   private static final class Entry {
      String id;
      String name;
      String version;
      String description;
      String license = "";
      String env = "";
      List<String> authors = new ArrayList<>();
      List<String> children = new ArrayList<>();
      List<String> depends = new ArrayList<>();
      Map<String, String> links = new HashMap<>();
      ModContainer container;
      File file;
      boolean library;
      boolean disabled;
      File origFile;
      String iconPath;
   }
}
