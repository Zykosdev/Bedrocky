package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class ZViaSettings extends ZForm {
   private final Screen parent;
   private final ZForm.Field search = new ZForm.Field("", 40, false, var0 -> {});
   private final List<Object> groups = new ArrayList<>();
   private String lastFilter = "";

   public ZViaSettings(Screen parent) {
        super("ViaFabricPlus");
        this.parent = parent;
        try {
            Object api = Class.forName("com.viaversion.viafabricplus.ViaFabricPlus").getMethod("api").invoke(null);
            Object settings = call(api, "settings");
            groups.addAll((List<?>) call(settings, "groups"));
        } catch (Throwable t) { System.out.println("[Orevista/Via] settings " + t); }
    }

   /** Ours for ViaFabricPlus' settings screen, or null. */
    public static Screen replace(Screen s) {
        try {
            Object prev = null;
            for (Class<?> k = s.getClass(); k != null; k = k.getSuperclass())
                try { java.lang.reflect.Field f = k.getDeclaredField("prevScreen"); f.setAccessible(true); prev = f.get(s); break; } catch (NoSuchFieldException ignored) {}
            if (prev == null) prev = net.minecraft.client.Minecraft.getInstance().gui.screen();   // came from here
            ZViaSettings z = new ZViaSettings((Screen) prev);
            return z.groups.isEmpty() ? null : z;
        } catch (Throwable t) { return null; }
    }

   static Object call(Object o, String name, Object... args) {
        if (o == null) return null;
        try {
            for (Method m : o.getClass().getMethods())
                if (m.getName().equals(name) && m.getParameterCount() == args.length) { m.setAccessible(true); return m.invoke(o, args); }
        } catch (Throwable t) { /* not there */ }
        return null;
    }

   static String text(Object componentOrValue) {
        if (componentOrValue instanceof net.minecraft.network.chat.Component c) return c.getString();
        return componentOrValue == null ? "" : String.valueOf(componentOrValue);
    }

   private static boolean is(Object o, String apiInterface) {
        try { return Class.forName("com.viaversion.viafabricplus.api.settings.base." + apiInterface).isInstance(o); } catch (Throwable t) { return false; }
    }

   private static String groupName(Object g) {
        String n = text(call(g, "name"));
        return switch (n) {
            case "General" -> L.t("General");
            case "Visual" -> L.t("Visual");
            case "Advanced" -> L.t("Advanced");
            default -> n;
        };
    }

   @Override protected String title() { return L.t("VIAFABRICPLUS SETTINGS"); }

   @Override protected void back() { commit(); minecraft.gui.setScreen(parent); }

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
      int l = Math.round(this.H * 0.048F);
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
      this.fit(var1, "ViaFabricPlus", this.W * 0.019F, j + l / 2.0F + 1.0F, this.leftW - this.W * 0.04F, this.ts, -5197648, false);
      j += l;

      for (int k2 = 0; k2 < this.groups.size(); k2++) {
         int l2 = k2;
         this.category(var1, j, k, groupName(this.groups.get(k2)), TogHover.IC_MGEAR, TogHover.IC_MGEAR_P, this.tab == k2 && this.filter.isBlank(), () -> {
            if (!this.search.value.isEmpty()) {
               this.search.value = "";
               this.filter = "";
            }

            if (this.tab != l2) {
               this.tab = l2;
               this.scroll = 0.0F;
            }
         });
         j += k;
      }

      this.leftContentH = j - i + Math.round(this.H * 0.02F);
   }

   @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        y += Math.round(sp * 0.8f);
        if (!filter.isBlank()) {
            shownCount = 0;
            y = heading(g, L.t("Results for \"") + filter + "\"", y);
            y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
            for (Object grp : groups) y = settings(g, y, grp);
            if (shownCount == 0) { y += sp; y = desc(g, L.t("No settings match your search."), y, cx1 - cx0); }
            return y + sp;
        }
        if (tab >= groups.size()) return y;
        Object grp = groups.get(tab);
        y = heading(g, groupName(grp), y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        return settings(g, y, grp) + sp;
    }

   private int settings(GuiGraphicsExtractor g, int y, Object grp) {
        List<?> list = (List<?>) call(grp, "settings");
        if (list == null) return y;
        for (Object s : list) {
            try { y = setting(g, y, s); } catch (Throwable t) { /* a setting we can't draw: skip it */ }
        }
        return y;
    }

   private int setting(GuiGraphicsExtractor g, int y, Object s) {
        String name = text(call(s, "name"));
        if (is(s, "VersionedBooleanSetting")) {
            // only matters on servers of some versions: say which, like ViaFabricPlus' "<= 1.12.2"
            String range = String.valueOf(call(s, "versionRange"));
            boolean on = Boolean.TRUE.equals(call(s, "value"));
            int ny = toggleRow(g, y, name, L.t("Only on servers of versions ") + range, on, false, () -> call(s, "setActive", !on));
            if (ny != y) shownCount++;
            return ny;
        }
        if (is(s, "BooleanSetting")) {
            boolean on = Boolean.TRUE.equals(call(s, "isActive"));
            int ny = toggleRow(g, y, name, "", on, false, () -> call(s, "setActive", !on));
            if (ny != y) shownCount++;
            return ny;
        }
        if (is(s, "EnumSetting")) {
            Object v = call(s, "value");
            Object[] all = (Object[]) call(s, "values");
            int ny = buttonRow(g, y, name, "", text(call(v, "component")), () -> {
                if (all == null || all.length == 0) return;
                int i = java.util.Arrays.asList(all).indexOf(v);
                call(s, "setValue", all[(i + 1) % all.length]);
            });
            if (ny != y) shownCount++;
            return ny;
        }
        return y;
    }

   private int buttonRow(GuiGraphicsExtractor g, int y, String t, String d, String button, Runnable r) {
        if (!shown(t, d, button)) return y;
        int bw = Math.round(W * 0.18f), bh = Math.round(H * 0.075f);
        y += sp;
        int top = y;
        y = label(g, t, y, 0xFFFFFFFF, cx1 - cx0 - bw - W * 0.04f);
        if (d != null && !d.isEmpty()) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0 - bw - W * 0.04f); }
        int by = top + (y - top) / 2 - bh / 2;
        button(g, cx1 - bw, by, bw, bh, button, 0, r);
        y = Math.max(y, by + bh);
        y += Math.round(sp * 0.4f);
        sep(g, y);
        return y + sepH;
    }
}
