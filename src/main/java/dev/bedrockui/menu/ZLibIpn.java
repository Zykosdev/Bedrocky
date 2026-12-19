package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.DoubleConsumer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ZLibIpn extends ZForm {
   public static Screen bypass;
   private final Screen orig;
   private final String title;
   private final List<String> navNames = new ArrayList<>();
   private final List<Object> navActions = new ArrayList<>();
   private final List<Object> pages = new ArrayList<>();
   private final ZForm.Field search = new ZForm.Field("", 40, false, var0 -> {});
   private final Map<Object, ZForm.Field> fields = new HashMap<>();
   private String lastFilter = "";

   public static boolean isLibIpnConfig(Screen s) {
        if (s == null || s == bypass) return false;
        for (Class<?> k = s.getClass(); k != null; k = k.getSuperclass())
            if (k.getName().equals("org.anti_ad.mc.common.gui.screen.ConfigScreenBase")) return true;
        return false;
    }

   public ZLibIpn(Screen orig) {
        super("libIPN");
        this.orig = orig;
        String t = "";
        try {
            Object helper = call(orig, "getConfigHelper");
            Object comp = call(helper, "getConfigScreenTitle");
            t = comp instanceof net.minecraft.network.chat.Component c ? c.getString() : String.valueOf(comp);
            List<?> decls = (List<?>) call(orig, "getConfigDeclarations");
            Class<?> kt = Class.forName("org.anti_ad.mc.common.config.builder.ConfigDeclarationBuilderKt");
            for (Method m : kt.getMethods())
                if (m.getName().equals("toMultiConfigList") && m.getParameterCount() == 1) { pages.addAll((List<?>) m.invoke(null, new ArrayList<>(decls))); break; }
            java.lang.reflect.Field nf = field(orig.getClass(), "navigationButtonsInfo");
            for (Object p : (List<?>) nf.get(orig)) { navNames.add(nice(String.valueOf(call(p, "getFirst")))); navActions.add(call(p, "getSecond")); }
            int sel = (Integer) call(orig, "getSelectedIndex");
            tab = Math.max(0, sel);
        } catch (Throwable e) { System.out.println("[Orevista/libIPN] " + e); }
        t = nice(t);
        title = t.isEmpty() ? L.t("Settings") : t;
    }

   // ---------------- reflection ----------------

    private static java.lang.reflect.Field field(Class<?> c, String name) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) {}
        throw new NoSuchFieldException(name);
    }

   private static Method method(Class<?> c, String name, int params) {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            for (Method m : k.getDeclaredMethods())
                if (m.getName().equals(name) && m.getParameterCount() == params) { m.setAccessible(true); return m; }
        for (Method m : c.getMethods()) if (m.getName().equals(name) && m.getParameterCount() == params) { m.setAccessible(true); return m; }
        return null;
    }

   private static Object call(Object o, String name, Object... args) {
        if (o == null) return null;
        try {
            Method m = method(o.getClass(), name, args.length);
            return m == null ? null : m.invoke(o, args);
        } catch (Throwable t) { return null; }
    }

   private static boolean is(Object o, String simple) {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            if (k.getName().equals("org.anti_ad.mc.common.config.options." + simple)) return true;
        return false;
    }

   /**
     * The option's name the way libIPN's own list shows it: the mod's label id for the key (getDisplayNameId, e.g.
     * "inventoryprofiles.config.name." + key) translated in the game's language. (libIPN's private getDisplayName is only
     * for its own "open settings" hotkey and always uses the generic libipn prefix, which is why names looked like
     * "libipn.common.gui.config.settings_screen....".)
     */
    private String nameOf(Object opt) {
        String key = String.valueOf(call(opt, "getKey"));
        Object id = call(orig, "getDisplayNameId", key);
        String s = id == null ? null : translateOrNull(id.toString());
        if (s == null) s = translateOrNull(key);
        if (s == null) s = pretty(key);
        return s;
    }

   private String descOf(Object opt) {
        String key = String.valueOf(call(opt, "getKey"));
        Object id = call(orig, "getDescriptionNameId", key);
        String s = id == null ? null : translateOrNull(id.toString());
        return s == null ? "" : s.replace("\n", " ");
    }

   /** libIPN's translation in the game's language, or null when the key has none. */
    private static String translateOrNull(String key) {
        try {
            Class<?> c = Class.forName("org.anti_ad.mc.common.vanilla.alias.glue.I18n");
            Object inst = c.getField("INSTANCE").get(null);
            Object s = c.getMethod("translateOrNull", String.class, Object[].class).invoke(inst, key, new Object[0]);
            if (s != null && !s.toString().equals(key)) return s.toString();
        } catch (Throwable ignored) {}
        return null;
    }

   /** "enable_lock_slots" -> "Enable lock slots" when a mod has no text for an option. */
    private static String pretty(String key) {
        String k = key.substring(key.lastIndexOf('.') + 1).replace('_', ' ').trim();
        return k.isEmpty() ? key : Character.toUpperCase(k.charAt(0)) + k.substring(1);
    }

   private static String translate(String key) {
        String s = translateOrNull(key);
        return s != null ? s : nice(key);
    }

   /**
     * A text that is still a translation key ("libipn.common.gui.config.Demo2": the mod has no text for it) becomes
     * readable: its translation if there is one, "Demo 2" from its last part, and "...config.title" the mod's name.
     */
    static String nice(String s) {
        if (s == null) return "";
        String k = s.trim();
        if (k.isEmpty() || k.contains(" ") || !k.contains(".") || !k.matches("[A-Za-z0-9_.\\-]+")) return s;
        String tr = translateOrNull(k);
        if (tr != null) return tr;
        String last = k.substring(k.lastIndexOf('.') + 1);
        if (last.equalsIgnoreCase("title") || last.equalsIgnoreCase("name")) {
            String id = k.substring(0, k.indexOf('.'));
            try {
                var c = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(id);
                if (c.isPresent()) return c.get().getMetadata().getName();
            } catch (Throwable ignored) {}
            return id;
        }
        // "Demo2" -> "Demo 2", "showTooltip" -> "Show tooltip", "enable_lock" -> "Enable lock"
        String p = last.replace('_', ' ').replaceAll("([a-z])([A-Z0-9])", "$1 $2").replaceAll("([0-9])([A-Za-z])", "$1 $2").trim();
        if (p.isEmpty()) return s;
        String lo = p.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + p.substring(1).toLowerCase(java.util.Locale.ROOT);
        return lo;
    }

   private static Object keybindAssigning() {
        try {
            Class<?> c = Class.forName("org.anti_ad.mc.common.input.GlobalInputHandler");
            return c.getMethod("getCurrentAssigningKeybind").invoke(c.getField("INSTANCE").get(null));
        } catch (Throwable t) { return null; }
    }

   private static void assign(Object keybind) {
        try {
            Class<?> c = Class.forName("org.anti_ad.mc.common.input.GlobalInputHandler");
            Class<?> ik = Class.forName("org.anti_ad.mc.common.input.IKeybind");
            c.getMethod("setCurrentAssigningKeybind", ik).invoke(c.getField("INSTANCE").get(null), keybind);
        } catch (Throwable t) { System.out.println("[Orevista/libIPN] keybind " + t); }
    }

   // ---------------- screen ----------------

    @Override protected String title() { return title.toUpperCase(java.util.Locale.ROOT); }

   @Override
    protected void back() {
        commit();
        bypass = orig;
        Method m = method(orig.getClass(), "closeScreen", 0);   // saves and returns to the parent, like the mod's own close
        try { if (m != null) { m.invoke(orig); return; } } catch (Throwable t) { System.out.println("[Orevista/libIPN] close " + t); }
        minecraft.gui.setScreen(null);
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (keybindAssigning() != null) return true;   // libIPN is listening for the new key
        if (e.key() == ZKeys.ESC && focused == null) { back(); return true; }
        return super.keyPressed(e);
    }

   @Override public void onClose() { back(); }

   /** A page libIPN draws itself: show the mod's own screen on it. */
    private void openOriginal(int i) {
        try {
            Method m = method(orig.getClass(), "setSelectedIndex", 1);
            if (m != null) m.invoke(orig, i);
        } catch (Throwable t) { System.out.println("[Orevista/libIPN] page " + t); }
        bypass = orig;
        minecraft.gui.setScreen(orig);
    }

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

      var1.fill(0, j + l - 2, this.leftW, j + l, -14803426);
      this.fit(var1, this.title, this.W * 0.019F, j + (l - 2) / 2.0F, this.leftW - this.W * 0.04F, this.ts, -5197648, false);
      j += l;

      for (int k2 = 0; k2 < this.navNames.size(); k2++) {
         int l2 = k2;
         boolean flag = k2 < this.pages.size();
         this.category(
            var1,
            j,
            k,
            this.navNames.get(k2),
            flag ? TogHover.IC_MGEAR : TogHover.IC_FOLDER,
            flag ? TogHover.IC_MGEAR_P : TogHover.IC_FOLDER_P,
            this.tab == k2 && this.filter.isBlank(),
            () -> {
               if (!flag) {
                  this.openOriginal(l2);
               } else {
                  if (!this.search.value.isEmpty()) {
                     this.search.value = "";
                     this.filter = "";
                  }

                  if (this.tab != l2) {
                     this.tab = l2;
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
            for (int i = 0; i < pages.size(); i++) y = page(g, y, i, false);
            if (shownCount == 0) { y += sp; y = desc(g, L.t("No settings match your search."), y, cx1 - cx0); }
            return y + sp;
        }
        if (tab >= pages.size()) {
            y += sp;
            y = desc(g, L.t("This page is drawn by the mod itself."), y, cx1 - cx0);
            return buttonRow(g, y, navNames.size() > tab ? navNames.get(tab) : "", "", L.t("Open"), 0, () -> openOriginal(tab)) + sp;
        }
        return page(g, y, tab, true) + sp;
    }

   private int page(GuiGraphicsExtractor g, int y, int i, boolean heads) {
        Object cfg = pages.get(i);
        List<?> cats = (List<?>) call(cfg, "getCategories");
        if (cats == null) return y;
        if (heads) {
            y += Math.round(sp * 0.8f);
            y = heading(g, i < navNames.size() ? navNames.get(i) : "", y);
            y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        }
        for (Object cat : cats) {
            String cname = String.valueOf(call(cat, "getFirst"));
            List<?> opts = (List<?>) call(cat, "getSecond");
            if (opts == null) continue;
            // libIPN's special groups: "§§hide..." is never shown, "§§vgap:N" is only empty space
            if (cname.startsWith("\u00a7\u00a7hide")) continue;
            if (cname.startsWith("\u00a7\u00a7vgap:")) {
                if (heads) y += Math.round(sp * 0.6f);
                cname = "";
            }
            if (heads && !cname.isBlank()) {
                String h = translate(cname);
                if (!h.isBlank() && !h.equals(navNames.get(i))) {
                    y += Math.round(sp * 1.1f);
                    y = heading(g, h, y);
                    y += Math.round(sp * 0.3f); sep(g, y); y += sepH;
                }
            }
            for (Object o : opts) {
                if (Boolean.TRUE.equals(call(o, "getHidden"))) continue;
                try { y = option(g, y, o); } catch (Throwable t) { /* an option we can't draw: skip it */ }
            }
        }
        return y;
    }

   private int option(GuiGraphicsExtractor g, int y, Object o) {
        String t = nameOf(o), d = descOf(o);
        if (is(o, "ConfigKeyToggleBoolean")) {
            int ny = toggleRow(g, y, t, d, Boolean.TRUE.equals(call(o, "getBooleanValue")), false, () -> call(o, "toggleNext"));
            return ny == y ? y : hotkeyRow(g, ny, t + " — " + L.t("Key"), null, o);
        }
        if (is(o, "ConfigBoolean"))
            return toggleRow(g, y, t, d, Boolean.TRUE.equals(call(o, "getBooleanValue")), false, () -> call(o, "toggleNext"));
        if (is(o, "ConfigEnum")) {
            Object v = call(o, "getValue");
            return buttonRow(g, y, t, d, v == null ? "" : v.toString(), 0, () -> call(o, "toggleNext"));
        }
        if (is(o, "ConfigInteger") || is(o, "ConfigDouble")) {
            boolean dbl = is(o, "ConfigDouble");
            double v = ((Number) call(o, "getValue")).doubleValue(), min = ((Number) call(o, "getMinValue")).doubleValue(), max = ((Number) call(o, "getMaxValue")).doubleValue();
            String vs = dbl ? String.format(java.util.Locale.ROOT, "%.2f", v) : String.valueOf((long) v);
            int steps = dbl ? 0 : (int) Math.min(1000, max - min);
            return sliderRow(g, y, t, d, vs, max > min ? (v - min) / (max - min) : 0, steps, fr -> {
                double nv = min + fr * (max - min);
                call(o, "setNumericValue", dbl ? (Number) Double.valueOf(nv) : (Number) Integer.valueOf((int) Math.round(nv)));
            });
        }
        if (is(o, "ConfigString")) return stringRow(g, y, t, d, o);
        if (is(o, "ConfigHotkey")) return hotkeyRow(g, y, t, d, o);
        if (is(o, "ConfigButton")) {
            Object info = call(o, "getInfo");
            Object bt = call(info, "getButtonText");
            return buttonRow(g, y, t, d, bt == null ? "" : bt.toString(), 0, () -> call(info, "onClick", (Object) null));
        }
        if (is(o, "ConfigColorPicker")) {
            Object v = call(o, "getValue");
            String hex = v instanceof Number n ? String.format("#%08X", n.intValue()) : "";
            return buttonRow(g, y, t, d, hex, 0, () -> openOriginal(tab));
        }
        return y;
    }

   private int hotkeyRow(GuiGraphicsExtractor g, int y, String t, String d, Object hotkey) {
        Object kb = call(hotkey, "getRealMainKeybind");
        Object txt = call(kb, "getDisplayText");
        String s = txt == null ? "" : txt.toString();
        if (kb != null && kb == keybindAssigning()) s = "> " + (s.isEmpty() ? "..." : s) + " <";
        else if (s.isEmpty()) s = L.t("@fem|None");
        return buttonRow(g, y, t, d == null ? "" : d, s, 0, () -> assign(kb));
    }

   private int stringRow(GuiGraphicsExtractor g, int y, String t, String d, Object o) {
        if (!shown(t, d)) return y;
        ZForm.Field f = fields.computeIfAbsent(o, k -> new ZForm.Field(String.valueOf(call(o, "getValue")), 200, false, v -> call(o, "setValue", (Object) v)));
        y += sp;
        y = label(g, t, y, 0xFFFFFFFF);
        if (!d.isEmpty()) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0); }
        y += Math.round(sp * 0.45f);
        int h = Math.round(H * 0.07f);
        field(g, cx0, y, cx1 - cx0, h, f, false, "");
        y += h + Math.round(sp * 0.6f);
        sep(g, y);
        return y + sepH;
    }

   // the same rows as Orevista's settings (ZOrevista)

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
        y = label(g, t, y, 0xFFFFFFFF, cx1 - cx0 - bw - W * 0.04f);
        if (d != null && !d.isEmpty()) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0 - bw - W * 0.04f); }
        int by = top + (y - top) / 2 - bh / 2;
        button(g, cx1 - bw, by, bw, bh, button, style, r);
        y = Math.max(y, by + bh);
        y += Math.round(sp * 0.4f);
        sep(g, y);
        return y + sepH;
    }
}
