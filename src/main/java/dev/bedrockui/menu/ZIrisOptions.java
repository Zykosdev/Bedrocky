package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ZIrisOptions extends ZForm {
   private final Screen parent;
   private final ZForm.Field search = new ZForm.Field("", 60, false, var0 -> {});
   private String lastFilter = "";
   private Object container;
   private Object nav;
   private String packName = "";
   private final List<String> categories = new ArrayList<>();
   private String page;
   private final Deque<String> history = new ArrayDeque<>();
   private final Map<Object, Object> widgets = new HashMap<>();
   private boolean applying;

   public ZIrisOptions(Screen parent) {
        super("Shader");
        this.parent = parent;
        load();
    }

   /** True when the shader in use has a settings menu with something in it. */
    public static boolean available() {
        Object pack = currentPack();
        Object c = pack == null ? null : call(pack, "getMenuContainer");
        if (c == null) return false;
        Object main = field(c, "mainScreen");
        Object els = main == null ? null : field(main, "elements");
        if (!(els instanceof List<?> l)) return false;
        for (Object el : l) if (!isEmpty(el)) return true;   // only spacers = no settings
        Object subs = field(c, "subScreens");
        return subs instanceof Map<?, ?> m && !m.isEmpty();
    }

   // ---------------- Iris (reflection) ----------------

    private static Object call(Object o, String name, Object... args) { return ZViaSettings.call(o, name, args); }

   private static Object currentPack() {
        try {
            Object o = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPack").invoke(null);
            return o instanceof Optional<?> opt && opt.isPresent() ? opt.get() : null;
        } catch (Throwable t) { return null; }
    }

   private static Object field(Object o, String name) {
        for (Class<?> k = o == null ? null : o.getClass(); k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (Throwable ignored) {}
        return null;
    }

   /** Any method (also protected) up the class chain. */
    private static Object invoke(Object o, String name) {
        for (Class<?> k = o == null ? null : o.getClass(); k != null; k = k.getSuperclass())
            try { Method m = k.getDeclaredMethod(name); m.setAccessible(true); return m.invoke(o); } catch (NoSuchMethodException ignored) {} catch (Throwable t) { return null; }
        return null;
    }

   private static String str(Object componentOrString) {
        if (componentOrString instanceof net.minecraft.network.chat.Component c) return c.getString();
        if (componentOrString instanceof Optional<?> opt) return opt.isPresent() ? str(opt.get()) : "";
        return componentOrString == null ? "" : String.valueOf(componentOrString);
    }

   private void load() {
        widgets.clear();
        categories.clear();
        Object pack = currentPack();
        container = pack == null ? null : call(pack, "getMenuContainer");
        packName = "";
        try { Object n = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPackName").invoke(null); packName = n == null ? "" : String.valueOf(n); } catch (Throwable ignored) {}
        if (container == null) return;
        try {
            nav = Class.forName("net.irisshaders.iris.gui.NavigationController").getConstructors()[0].newInstance(container);
        } catch (Throwable t) { nav = null; }
        for (Object el : elements(null)) if (isLink(el)) categories.add(String.valueOf(field(el, "targetScreenId")));
        if (page != null && screenOf(page) == null) { page = null; history.clear(); }
    }

   private Object screenOf(String id) {
        if (container == null) return null;
        if (id == null) return field(container, "mainScreen");
        Object subs = field(container, "subScreens");
        return subs instanceof Map<?, ?> m ? m.get(id) : null;
    }

   private List<?> elements(String id) {
        Object s = screenOf(id);
        Object l = s == null ? null : field(s, "elements");
        return l instanceof List<?> x ? x : List.of();
    }

   private static boolean isLink(Object el) { return el != null && el.getClass().getSimpleName().equals("OptionMenuLinkElement"); }

   private static boolean isEmpty(Object el) {
        try { return el == Class.forName("net.irisshaders.iris.shaderpack.option.menu.OptionMenuElement").getField("EMPTY").get(null); } catch (Throwable t) { return false; }
    }

   /** Iris' widget for an element, initialised (reads the applied + pending values). */
    private Object widget(Object el) {
        Object w = widgets.get(el);
        if (w != null) return w;
        try {
            Class<?> ctor = Class.forName("net.irisshaders.iris.gui.element.widget.OptionMenuConstructor");
            w = ctor.getMethod("createWidget", Class.forName("net.irisshaders.iris.shaderpack.option.menu.OptionMenuElement")).invoke(null, el);
            initWidget(w);
            widgets.put(el, w);
        } catch (Throwable t) { System.out.println("[Orevista/Iris] widget " + (t.getCause() != null ? t.getCause() : t)); }
        return w;
    }

   private void initWidget(Object w) {
        try {
            for (Method m : w.getClass().getMethods())
                if (m.getName().equals("init") && m.getParameterCount() == 2) { m.invoke(w, null, nav); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Iris] init " + (t.getCause() != null ? t.getCause() : t)); }
    }

   /** After a change (a profile changes many options): every widget reads its value again. */
    private void reread() { for (Object w : widgets.values()) initWidget(w); }

   private static String label(Object w) {
        Object l = field(w, "unmodifiedLabel");
        if (l == null) l = field(w, "label");
        return str(l);
    }

   private static String linkLabel(Object w) { return str(field(w, "label")); }

   private static String comment(Object w) {
        String s = str(call(w, "getCommentBody"));
        return s.replace('\n', ' ').trim();
    }

   private static String valueLabel(Object w) { return str(invoke(w, "createValueLabel")); }

   private static int pending() {
        try { return ((Map<?, ?>) Class.forName("net.irisshaders.iris.Iris").getMethod("getShaderPackOptionQueue").invoke(null)).size(); } catch (Throwable t) { return 0; }
    }

   /** Like Iris' Apply: reload the pack with the queued values, then rebuild our rows from the new pack. */
    private void applyChanges() {
        if (applying) return;
        applying = true;
        try {
            Object cfg = Class.forName("net.irisshaders.iris.Iris").getMethod("getIrisConfig").invoke(null);
            if (!packName.isEmpty()) call(cfg, "setShaderPackName", packName);
            Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);
            Object apiCfg = call(api, "getConfig");
            Method m = apiCfg.getClass().getMethod("setShadersEnabledAndApply", boolean.class);
            m.setAccessible(true);
            m.invoke(apiCfg, true);
            say(L.t("Changes applied"));
        } catch (Throwable t) {
            System.out.println("[Orevista/Iris] apply " + (t.getCause() != null ? t.getCause() : t));
            say(L.t("Iris couldn't load the shader. Check the chat or the log for the error."));
        }
        applying = false;
        load();
    }

   private void discard() {
        try { Class.forName("net.irisshaders.iris.Iris").getMethod("clearShaderPackOptionQueue").invoke(null); } catch (Throwable ignored) {}
        reread();
        say(L.t("Changes discarded"));
    }

   /** Iris' Reset: every option back to the pack's defaults. */
    private void resetAll() {
        try {
            Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
            iris.getMethod("clearShaderPackOptionQueue").invoke(null);
            iris.getMethod("resetShaderPackOptionsOnNextReload").invoke(null);
        } catch (Throwable t) { System.out.println("[Orevista/Iris] reset " + t); }
        applyChanges();
        say(L.t("Shader settings reset"));
    }

   private void open(String id) { history.push(page == null ? "" : page); page = id; scroll = 0; }

   private void goBack() { if (history.isEmpty()) { page = null; } else { String p = history.pop(); page = p.isEmpty() ? null : p; } scroll = 0; }

   // ---------------- screen ----------------

    @Override protected String title() { return L.t("SHADER SETTINGS"); }

   /** Leaving applies queued changes, like Iris' Done. */
    @Override
    protected void back() {
        commit();
        if (pending() > 0) applyChanges();
        minecraft.gui.setScreen(parent);
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == ZKeys.ESC && focused == null) {
            if (page != null && filter.isBlank() && !history.isEmpty() && !categories.contains(page)) { goBack(); return true; }
            back();
            return true;
        }
        return super.keyPressed(e);
    }

   @Override public void onClose() { back(); }

   private static String clean(String s) { return s.replaceAll("§.", "").trim(); }

   @Override
   protected void left(GuiGraphicsExtractor var1) {
      int i = this.topH + 3 + Math.round(this.H * 0.012F) - Math.round(this.leftScroll);
      int k = Math.round(this.H * 0.07F);
      int l = Math.round(this.H * 0.048F);
      int i1 = Math.round(this.W * 0.012F);
      int j1 = this.leftW - 2 * i1;
      int k1 = Math.round(this.H * 0.07F);
      this.field(var1, i1, i, j1, k1, this.search, false, L.t("Search setting…"));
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
      this.fit(var1, clean(ZIrisShadersName(this.packName)), this.W * 0.019F, j + l / 2.0F + 1.0F, this.leftW - this.W * 0.04F, this.ts, -5197648, false);
      j += l;
      String s = this.topCategory();
      this.category(var1, j, k, L.t("General"), TogHover.IC_MGEAR, TogHover.IC_MGEAR_P, this.filter.isBlank() && s == null, () -> {
         this.page = null;
         this.history.clear();
         this.scroll = 0.0F;
         this.search.value = "";
      });
      j += k;

      for (String s1 : this.categories) {
         Object object = null;

         for (Object object1 : this.elements(null)) {
            if (isLink(object1) && s1.equals(String.valueOf(field(object1, "targetScreenId")))) {
               object = this.widget(object1);
               break;
            }
         }

         String s2 = object == null ? s1 : linkLabel(object);
         this.category(var1, j, k, s2.isBlank() ? s1 : s2, ZSettings.IC_VIDEO, ZSettings.IC_VIDEO_P, this.filter.isBlank() && s1.equals(s), () -> {
            this.page = s1;
            this.history.clear();
            this.history.push("");
            this.scroll = 0.0F;
            this.search.value = "";
         });
         j += k;
      }

      var1.fill(0, j + l - 2, this.leftW, j + l, -14803426);
      j += l;
      this.category(var1, j, k, L.t("Reset All"), TogHover.IC_UNDO, TogHover.IC_UNDO_P, false, this::resetAll);
      j += k;
      this.leftContentH = j - i + Math.round(this.H * 0.02F);
   }

   /** "ComplementaryUnbound_r5.9.3.zip" -> "ComplementaryUnbound r5.9.3". */
    private static String ZIrisShadersName(String pack) {
        String s = pack.endsWith(".zip") ? pack.substring(0, pack.length() - 4) : pack;
        return s.replace('_', ' ');
    }

   /** The main-page category the current page belongs to (the first page opened from the main page). */
    private String topCategory() {
        if (page == null) return null;
        if (categories.contains(page)) return page;
        String last = null;
        for (String h : history) if (categories.contains(h)) last = h;
        return last;
    }

   @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        if (container == null) {
            y += sp;
            return desc(g, L.t("This shader has no settings, or it isn't on. Turn it on in the shader list."), y, cx1 - cx0) + sp;
        }
        y += Math.round(sp * 0.8f);
        int n = pending();
        if (n > 0) {
            // pending changes bar, like Iris' Apply / Cancel
            int bh = Math.round(H * 0.075f), bw = Math.round(W * 0.14f);
            String t = n == 1 ? L.t("You have 1 unapplied change") : L.t("You have ") + n + L.t(" unapplied changes");
            text(g, t, cx0, y + bh / 2f, ts, 0xFFFFE34A, false);
            button(g, cx1 - bw, y, bw, bh, L.t("Apply"), 1, this::applyChanges);
            button(g, cx1 - 2 * bw - Math.round(W * 0.01f), y, bw, bh, L.t("Discard"), 0, this::discard);
            y += bh + Math.round(sp * 0.8f);
            sep(g, y); y += sepH;
        }
        if (!filter.isBlank()) return searchResults(g, y) + sp;
        String heading;
        if (page == null) heading = L.t("General");
        else {
            Object w = null;
            for (Object scr : allScreens()) for (Object el : elements(scr == null ? null : String.valueOf(scr))) if (isLink(el) && page.equals(String.valueOf(field(el, "targetScreenId")))) { w = widget(el); break; }
            heading = w == null ? page : clean(linkLabel(w));
        }
        y = heading(g, clean(heading), y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        if (page != null && !categories.contains(page)) {
            // deeper page: a row to go back up
            y = linkRow(g, y, "< " + L.t("Back"), "", this::goBack);
        }
        int shown = 0;
        for (Object el : elements(page)) {
            if (page == null && isLink(el)) continue;   // the main page's links are the categories on the left
            int ny = element(g, y, el);
            if (ny != y) shown++;
            y = ny;
        }
        if (page == null && shown == 0) { y += sp; y = desc(g, L.t("Pick a category on the left."), y, cx1 - cx0); }
        return y + sp;
    }

   private List<Object> allScreens() {
        List<Object> ids = new ArrayList<>();
        ids.add(null);
        Object subs = field(container, "subScreens");
        if (subs instanceof Map<?, ?> m) ids.addAll(m.keySet());
        return ids;
    }

   /** Options from every page whose name matches the search. */
    private int searchResults(GuiGraphicsExtractor g, int y) {
        y = heading(g, L.t("Results for \"") + filter + "\"", y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        int count = 0;
        String f = norm(filter);
        java.util.Set<Object> seen = new java.util.HashSet<>();
        for (Object id : allScreens()) {
            for (Object el : elements(id == null ? null : String.valueOf(id))) {
                if (isLink(el) || isEmpty(el) || !seen.add(el)) continue;
                Object w = widget(el);
                if (w == null || !norm(clean(label(w))).contains(f)) continue;
                y = element(g, y, el);
                count++;
            }
        }
        if (count == 0) { y += sp; y = desc(g, L.t("No settings match your search."), y, cx1 - cx0); }
        return y;
    }

   /** One menu element as an Orevista row. */
    private int element(GuiGraphicsExtractor g, int y, Object el) {
        if (isEmpty(el)) return y + Math.round(sp * 0.5f);
        Object w = widget(el);
        if (w == null) return y;
        if (isLink(el)) {
            String id = String.valueOf(field(el, "targetScreenId"));
            return linkRow(g, y, linkLabel(w), comment(w), () -> open(id));
        }
        String kind = w.getClass().getSimpleName();
        String name = label(w), desc = comment(w);
        boolean modified = Boolean.TRUE.equals(call(w, "isValueModified"));
        if (modified) desc = (desc.isEmpty() ? "" : desc + "  ") + L.t("(not applied yet)");
        if (kind.equals("BooleanElementWidget")) {
            boolean on = Boolean.parseBoolean(String.valueOf(call(w, "getValue")));
            return toggleRow(g, y, name, desc, on, false, () -> { call(w, "applyNextValue"); reread(); });
        }
        // lists, sliders and the profile: "< value >"
        String label = kind.equals("ProfileElementWidget") ? L.t("Profile") : name;
        return arrowsRow(g, y, label, desc, valueLabel(w), () -> { call(w, "applyPreviousValue"); reread(); }, () -> { call(w, "applyNextValue"); reread(); });
    }

   private int linkRow(GuiGraphicsExtractor g, int y, String t, String d, Runnable r) {
        if (!shown(t, d)) return y;
        y += sp;
        int top = y;
        y = label(g, t, y, 0xFFFFFFFF, cx1 - cx0 - W * 0.06f);
        if (!d.isEmpty()) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0 - W * 0.06f); }
        float cy = top + (y - top) / 2f;
        text(g, ">", cx1 - font().width(">") * ZText.crisp(ts) * 1.5f, cy, ts * 1.5f, 0xFFFFFFFF, false);
        y += Math.round(sp * 0.4f);
        if (over(rightX, top - sp, W, y)) g.fill(rightX, top - sp, rightX + Math.max(3, Math.round(W * 0.004f)), y, 0xFFFFFFFF);
        hit(rightX, top - sp, cx1, y, r);
        sep(g, y);
        return y + sepH;
    }

   /** Name + description on the left, "[<] value [>]" on the right. */
    private int arrowsRow(GuiGraphicsExtractor g, int y, String t, String d, String value, Runnable prev, Runnable next) {
        if (!shown(t, d, value)) return y;
        int bh = Math.round(H * 0.072f), aw = bh, vw = Math.round(W * 0.17f);
        int total = aw * 2 + vw + 2 * Math.max(2, Math.round(W * 0.004f));
        y += sp;
        int top = y;
        y = label(g, t, y, 0xFFFFFFFF, cx1 - cx0 - total - W * 0.03f);
        if (d != null && !d.isEmpty()) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0 - total - W * 0.03f); }
        int by = top + (y - top) / 2 - bh / 2;
        int gap = Math.max(2, Math.round(W * 0.004f));
        int x0 = cx1 - total;
        button(g, x0, by, aw, bh, "<", 0, prev);
        g.fill(x0 + aw + gap - 1, by - 1, x0 + aw + gap + vw + 1, by + bh + 1, 0xFF1E1E1E);
        g.fill(x0 + aw + gap, by, x0 + aw + gap + vw, by + bh, 0xFF313233);
        ZText.fit(g, font(), value, x0 + aw + gap + vw / 2f, by + bh / 2f, vw - W * 0.01f, ts, 0xFFFFFFFF, true, false);
        hit(x0 + aw + gap, by, x0 + aw + gap + vw, by + bh, next);
        button(g, x0 + aw + gap + vw + gap, by, aw, bh, ">", 0, next);
        y = Math.max(y, by + bh);
        y += Math.round(sp * 0.4f);
        sep(g, y);
        return y + sepH;
    }
}
