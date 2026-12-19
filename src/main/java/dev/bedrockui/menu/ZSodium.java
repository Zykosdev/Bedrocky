package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ZSodium extends ZForm {
   public static Screen bypass;
   private static final String CFG = "net.caffeinemc.mods.sodium.client.config.";
   private final Screen orig;
   private final Screen parent;
   private final Object config;
   private final List<Object> mods = new ArrayList<>();
   private final List<Object> pages = new ArrayList<>();
   private final List<Integer> pageMod = new ArrayList<>();
   private final ZForm.Field search = new ZForm.Field("", 40, false, var0 -> {});
   private String lastFilter = "";
   private static final Map<String, Object> modIcons = new ConcurrentHashMap<>();

   private ZSodium(Screen orig, Screen parent, Object config) {
        super("Sodium");
        this.orig = orig;
        this.parent = parent;
        this.config = config;
        List<?> ms = (List<?>) call(config, "getModOptions");
        for (int i = 0; ms != null && i < ms.size(); i++) {
            Object m = ms.get(i);
            mods.add(m);
            List<?> ps = (List<?>) call(m, "pages");
            if (ps != null) for (Object p : ps) { pages.add(p); pageMod.add(mods.size() - 1); }
        }
        // start on the first page of options
        for (int i = 0; i < pages.size(); i++) if (!external(pages.get(i))) { tab = i; break; }
    }

   public static Screen replace(Screen var0) {
      if (var0 != null
         && var0 != bypass
         && ZOtherMods.sodiumMenu()
         && var0.getClass().getName().equals("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen")) {
         try {
            Object object = Class.forName("net.caffeinemc.mods.sodium.client.config.ConfigManager").getField("CONFIG").get(null);
            if (object == null) {
               return null;
            } else {
               java.lang.reflect.Field field = var0.getClass().getDeclaredField("prevScreen");
               field.setAccessible(true);
               ZSodium zsodium = new ZSodium(var0, (Screen)field.get(var0), object);
               return zsodium.pages.isEmpty() ? null : zsodium;
            }
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Sodium] " + throwable);
            return null;
         }
      } else {
         return null;
      }
   }

   // ---------------- icons ----------------

    /** Bedrock's 24 px picture that fits each page (Sodium, Iris, Sodium Extra, in English or Spanish); the painting for anything else. */
    private static String pageAsset(String name) {
        if (!ZPrefs.sodiumIcons) return "painting";
        String n = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        String a = "painting";
        if (n.contains("general")) a = "general-icon";
        else if (n.contains("qualit") || n.contains("calidad")) a = "painting";
        else if (n.contains("perform") || n.contains("rendimiento")) a = "advanced-icon";
        else if (n.contains("advanced") || n.contains("avanzad")) a = "debug-icon";
        else if (n.contains("setting") || n.contains("ajuste") || n.contains("opcion") || n.contains("option")) a = "general-icon";
        else if (n.contains("animation") || n.contains("animaci")) a = "behaviour-packs-icon";
        else if (n.contains("particle") || n.contains("partícula") || n.contains("particula")) a = "experimental-features-icon";
        else if (n.contains("detail") || n.contains("detalle")) a = "devTab-icon";
        else if (n.contains("render")) a = "multiplayer-icon";
        else if (n.contains("extra")) a = "cheats-icon";
        else if (n.contains("shader")) a = "resource-packs-icon";
        if (a.equals("painting")) return a;
        // only small pictures (a big one would be drawn huge); the painting if this Bedrock does not have it
        ZFriends.Tex t = ZFriends.assetExact(a);
        return t != null && t.w() <= 32 && t.h() <= 32 ? a : "painting";
    }

   /** The mod's own logo, read from its jar in the background; null while loading or if it has none. */
    private static ZFriends.Tex modIcon(Object m, String name) {
        Object o = modIcons.get(name);
        if (o instanceof ZFriends.Tex t) return t;
        if (o instanceof java.awt.image.BufferedImage img) {
            try { ZFriends.Tex t = ZFriends.upload(img, "sodiummod_" + (ZFriends.texSeq++)); modIcons.put(name, t); return t; } catch (Throwable t) { modIcons.put(name, Boolean.FALSE); return null; }
        }
        if (o != null) return null;
        modIcons.put(name, Boolean.TRUE);
        String id = null;
        for (String k : new String[] { "configId", "id", "modId" }) { Object v = call(m, k); if (v instanceof String sv && !sv.isBlank()) { id = sv; break; } }
        final String fid = id;
        Thread th = new Thread(() -> {
            java.awt.image.BufferedImage img = null;
            try {
                var fl = net.fabricmc.loader.api.FabricLoader.getInstance();
                net.fabricmc.loader.api.ModContainer c = fid == null ? null : fl.getModContainer(fid).orElse(null);
                if (c == null) for (net.fabricmc.loader.api.ModContainer mc : fl.getAllMods())
                    if (mc.getMetadata().getName().equalsIgnoreCase(name) || mc.getMetadata().getId().equalsIgnoreCase(name.replace(' ', '-'))) { c = mc; break; }
                if (c != null) {
                    String ip = c.getMetadata().getIconPath(64).orElse(null);
                    java.nio.file.Path p = ip == null ? null : c.findPath(ip).orElse(null);
                    if (p != null) try (var in = java.nio.file.Files.newInputStream(p)) { img = javax.imageio.ImageIO.read(in); }
                }
            } catch (Throwable t) { System.out.println("[Orevista/Sodium] icon " + name + ": " + t); }
            modIcons.put(name, img == null ? Boolean.FALSE : img);
        }, "Orevista Sodium icon");
        th.setDaemon(true);
        th.start();
        return null;
    }

   // ---------------- reflection ----------------

    private static Method method(Class<?> c, String name, int params) {
        for (Method m : c.getMethods()) if (m.getName().equals(name) && m.getParameterCount() == params) return m;
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            for (Method m : k.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == params) { m.setAccessible(true); return m; }
        return null;
    }

   private static Object call(Object o, String name, Object... args) {
        if (o == null) return null;
        try { Method m = method(o.getClass(), name, args.length); return m == null ? null : m.invoke(o, args); }
        catch (Throwable t) { return null; }
    }

   private static boolean is(Object o, String simple) {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass()) if (k.getName().equals(CFG + "structure." + simple)) return true;
        return false;
    }

   private static String str(Object comp) {
        if (comp == null) return "";
        if (comp instanceof net.minecraft.network.chat.Component c) return c.getString();
        return String.valueOf(comp);
    }

   private static boolean external(Object page) { return is(page, "ExternalPage"); }

   @SuppressWarnings("unchecked")
    private void openExternal(Object consumerOwner) {
        Object c = call(consumerOwner, "currentScreenConsumer");
        if (c == null) c = call(consumerOwner, "getCurrentScreenConsumer");
        if (c instanceof java.util.function.Consumer<?> cons) {
            try { ((java.util.function.Consumer<Screen>) cons).accept(this); } catch (Throwable t) { System.out.println("[Orevista/Sodium] open " + t); say(L.t("Couldn't open")); }
        }
    }

   private boolean changed() { return Boolean.TRUE.equals(call(config, "anyOptionChanged")); }

   private void apply() {
        if (!changed()) return;
        try { method(config.getClass(), "applyAllOptions", 0).invoke(config); say(L.t("Changes applied")); }
        catch (Throwable t) { System.out.println("[Orevista/Sodium] apply " + (t.getCause() != null ? t.getCause() : t)); say(L.t("Couldn't apply the changes")); }
    }

   private void undo() { call(config, "resetAllOptionsFromBindings"); say(L.t("Changes undone")); }

   // ---------------- screen ----------------

    @Override protected String title() { return L.t("VIDEO SETTINGS"); }

   @Override
    protected void back() {
        commit();
        apply();
        minecraft.gui.setScreen(parent);
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == ZKeys.ESC && focused == null) { back(); return true; }
        return super.keyPressed(e);
    }

   @Override public void onClose() { back(); }

   @Override
   protected void left(GuiGraphicsExtractor var1) {
      int i = this.topH + 3 + Math.round(this.H * 0.012F) - Math.round(this.leftScroll);
      int k = Math.round(this.H * 0.07F);
      int l = Math.round(this.H * 0.062F);
      int i1 = Math.round(this.W * 0.012F);
      int j1 = this.leftW - 2 * i1;
      int k1 = Math.round(this.H * 0.07F);
      this.field(var1, i1, i, j1, k1, this.search, false, L.t("Search settings…"));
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

      if (this.changed()) {
         this.category(var1, j, k, L.t("Apply Changes"), TogHover.IC_CHECK, TogHover.IC_CHECK_P, false, this::apply);
         j += k;
         this.category(var1, j, k, L.t("Undo Changes"), TogHover.IC_UNDO, TogHover.IC_UNDO_P, false, this::undo);
         j += k;
      }

      int k2 = -1;

      for (int l2 = 0; l2 < this.pages.size(); l2++) {
         int i3 = this.pageMod.get(l2);
         if (i3 != k2) {
            k2 = i3;
            Object object = this.mods.get(i3);
            String s = str(call(object, "name"));
            String s1 = str(call(object, "version"));
            var1.fill(0, j + l - 2, this.leftW, j + l, -14803426);
            float f = this.W * 0.019F;
            ZFriends.Tex zfriends$tex = ZPrefs.sodiumIcons ? modIcon(object, s) : null;
            if (zfriends$tex != null) {
               float f1 = l * 0.62F;
               float f2 = j + (l - 2) / 2.0F - f1 / 2.0F;
               var1.pose().pushMatrix();
               var1.pose().translate(f, f2);
               var1.pose().scale(f1 / zfriends$tex.w(), f1 / zfriends$tex.h());
               ZPlay.drawTexture(var1, zfriends$tex.id(), 0, 0, zfriends$tex.w(), zfriends$tex.h());
               var1.pose().popMatrix();
               f += f1 + this.W * 0.008F;
            }

            this.fit(var1, s + (s1.isBlank() ? "" : "  " + s1), f, j + (l - 2) / 2.0F, this.leftW - f - this.W * 0.02F, this.ts, -5197648, false);
            j += l;
         }

         Object object1 = this.pages.get(l2);
         int j3 = l2;
         boolean flag = external(object1);
         this.category(
            var1,
            j,
            k,
            str(call(object1, "name")),
            flag ? "resource-packs-icon" : pageAsset(str(call(object1, "name"))),
            flag ? TogHover.IC_SLIDERS : ZSettings.IC_VIDEO,
            flag ? TogHover.IC_SLIDERS_P : ZSettings.IC_VIDEO_P,
            this.tab == l2 && this.filter.isBlank(),
            () -> {
               if (flag) {
                  this.openExternal(object1);
               } else {
                  if (!this.search.value.isEmpty()) {
                     this.search.value = "";
                     this.filter = "";
                  }

                  if (this.tab != j3) {
                     this.tab = j3;
                     this.scroll = 0.0F;
                  }
               }
            }
         );
         j += k;
      }

      this.leftContentH = j - i + Math.round(this.H * 0.02F);
   }

   @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        if (!filter.isBlank()) {
            shownCount = 0;
            y += Math.round(sp * 0.8f);
            y = heading(g, L.t("Results for \"") + filter + "\"", y);
            y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
            for (int i = 0; i < pages.size(); i++) if (!external(pages.get(i))) y = page(g, y, i, false);
            if (shownCount == 0) { y += sp; y = desc(g, L.t("No settings match your search."), y, cx1 - cx0); }
            return y + sp;
        }
        if (tab < 0 || tab >= pages.size()) return y;
        return page(g, y, tab, true) + sp;
    }

   private int page(GuiGraphicsExtractor g, int y, int i, boolean heads) {
        Object p = pages.get(i);
        if (heads) {
            y += Math.round(sp * 0.8f);
            y = heading(g, str(call(p, "name")), y);
            y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        }
        List<?> groups = (List<?>) call(p, "groups");
        if (groups == null) return y;
        boolean first = true;
        for (Object grp : groups) {
            String gname = str(call(grp, "name"));
            if (heads && !first) {
                y += Math.round(sp * 0.9f);
                if (!gname.isBlank()) { y = heading(g, gname, y); y += Math.round(sp * 0.3f); sep(g, y); y += sepH; }
            }
            first = false;
            List<?> opts = (List<?>) call(grp, "options");
            if (opts == null) continue;
            for (Object o : opts) {
                try { y = option(g, y, o); } catch (Throwable t) { /* an option we can't draw: skip it */ }
            }
        }
        return y;
    }

   private String descOf(Object o) {
        String d = str(call(o, "getTooltip")).replace("\n", " ").trim();
        Object imp = call(o, "getImpact");
        if (imp != null) {
            String is = str(call(imp, "getName"));
            if (!is.isBlank()) d = (d.isEmpty() ? "" : d + "  ") + L.t("Performance impact: ") + is;
        }
        return d;
    }

   private int option(GuiGraphicsExtractor g, int y, Object o) {
        if (Boolean.TRUE.equals(call(o, "shouldHideControl"))) return y;
        String t = str(call(o, "getName")), d = descOf(o);
        boolean enabled = !Boolean.FALSE.equals(call(o, "isEnabled"));
        if (is(o, "BooleanOption")) {
            boolean v = Boolean.TRUE.equals(call(o, "getValidatedValue"));
            return toggleRow(g, y, t, d, v, !enabled, () -> call(o, "modifyValue", (Object) Boolean.valueOf(!v)));
        }
        if (is(o, "IntegerOption")) {
            int v = ((Number) call(o, "getValidatedValue")).intValue();
            Object val = call(o, "getSteppedValidator");
            int min = ((Number) call(val, "min")).intValue(), max = ((Number) call(val, "max")).intValue(), step = Math.max(1, ((Number) call(val, "step")).intValue());
            String vs = str(call(o, "formatValue", v));
            if (!enabled || max <= min) return buttonRow(g, y, t, d, vs, 3, null);
            int steps = (max - min) / step;
            return sliderRow(g, y, t, d, vs, (v - min) / (double) (max - min), steps, f -> {
                int nv = min + (int) Math.round(f * steps) * step;
                if (nv != v) call(o, "modifyValue", (Object) Integer.valueOf(nv));
            });
        }
        if (is(o, "EnumOption")) {
            Object v = call(o, "getValidatedValue");
            String vs = str(call(o, "getElementName", v));
            return buttonRow(g, y, t, d, vs, enabled ? 0 : 3, enabled ? () -> cycle(o, v) : null);
        }
        if (is(o, "ExternalButtonOption")) return buttonRow(g, y, t, d, L.t("Open"), enabled ? 0 : 3, enabled ? () -> openExternal(o) : null);
        return y;
    }

   /** Next allowed value of an enum option (like clicking Sodium's cycling button). */
    private void cycle(Object o, Object current) {
        try {
            Class<?> ec = (Class<?>) call(o, "getEnumClass");
            Object[] all = ec.getEnumConstants();
            int at = 0;
            for (int i = 0; i < all.length; i++) if (all[i] == current) at = i;
            for (int k = 1; k <= all.length; k++) {
                Object next = all[(at + k) % all.length];
                if (Boolean.TRUE.equals(call(o, "isValueAllowed", next))) { call(o, "modifyValue", next); return; }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Sodium] cycle " + t); }
    }

   // the same rows as Orevista's settings

    private int sliderRow(GuiGraphicsExtractor g, int y, String t, String d, String value, double frac, int steps, DoubleConsumer set) {
        if (!shown(t, d)) return y;
        y += sp;
        int top = y;
        float vw = font().width(value) * ZText.crisp(ts);
        y = label(g, t, y, 0xFFFFFFFF, cx1 - cx0 - vw - W * 0.02f);
        text(g, value, cx1 - vw, top + lh / 2f, ts, 0xFFFFFFFF, false);
        if (d != null && !d.isEmpty()) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0 - W * 0.04f); }
        y += Math.round(sp * 0.45f);
        int h = Math.round(H * 0.06f);
        slider(g, cx0, y, cx1 - cx0, h, frac, set);
        if (steps > 1 && steps <= 40) {
            int th = Math.max(4, h / 4), ty = y + h / 2 - th / 2, kw = h;
            for (int i = 1; i < steps; i++) {
                int x = cx0 + kw / 2 + Math.round((cx1 - cx0 - kw) * i / (float) steps);
                g.fill(x - 1, ty, x + 1, ty + th, 0xFF1E1E1E);
            }
        }
        y += h + sp;
        sep(g, y);
        return y + sepH;
    }

   private int buttonRow(GuiGraphicsExtractor g, int y, String t, String d, String button, int style, Runnable r) {
        if (!shown(t, d, button)) return y;
        int bw = Math.round(W * 0.16f), bh = Math.round(H * 0.075f);
        y += sp;
        int top = y;
        y = label(g, t, y, style == 3 ? 0xFFB0B0B0 : 0xFFFFFFFF, cx1 - cx0 - bw - W * 0.04f);
        if (d != null && !d.isEmpty()) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0 - bw - W * 0.04f); }
        int by = top + (y - top) / 2 - bh / 2;
        button(g, cx1 - bw, by, bw, bh, button, style, r);
        y = Math.max(y, by + bh);
        y += Math.round(sp * 0.4f);
        sep(g, y);
        return y + sepH;
    }
}
