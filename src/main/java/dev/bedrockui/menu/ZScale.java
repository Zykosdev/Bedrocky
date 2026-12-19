package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.Set;
import net.minecraft.client.Minecraft;

public final class ZScale {
   private static boolean busy;
   private static boolean warned;
   private static final Set<String> OWN_PIXELS = Set.of("ZInventory", "ZInventoryPocket", "ZChest", "ZEnchant", "ZBed");

   private ZScale() {}

   /** Is this one of Bedrocky's own screens that should use Bedrock's scale? */
    static boolean ours(Object screen) {
        if (screen == null) return false;
        Class<?> c = screen.getClass();
        String n = c.getName();
        if (!n.startsWith("dev.bedrockui.")) return false;
        if (OWN_PIXELS.contains(c.getSimpleName())) return false;
        // on Spatial GUI's 3D panel the GUI scale is Spatial GUI's (its own "GUI scale" option)
        return !ZSpatial.wouldHook(screen);
    }

   /** Bedrock's scale for this window: the whole number closest to height/270, never above what Java allows. */
    static int bedrockScale(Object window) throws Exception {
        int fw = (Integer) window.getClass().getMethod("getWidth").invoke(window);
        int fh = (Integer) window.getClass().getMethod("getHeight").invoke(window);
        int s = Math.max(1, Math.round(fh / 270f));
        // like Java's Auto: the screen must stay at least 320 x 240 units, or it would not fit
        while (s > 1 && (fw / s < 320 || fh / s < 240)) s--;
        return s;
    }

   public static int adjust(int var0) {
      return TogHover.uiScaleAdjust(var0);
   }

   /** After a screen change (or the switch in the settings): resize the GUI if the scale it should have changed. */
    public static void check() {
        if (busy) return;
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc == null || mc.gui == null) return;
            Object w = window(mc);
            int now = (Integer) w.getClass().getMethod("getGuiScale").invoke(w);
            int want = adjust(javaScale(mc, w));
            if (want == now) return;
            busy = true;
            try { mc.getClass().getMethod("resizeGui").invoke(mc); }
            finally { busy = false; }
        } catch (Throwable t) {
            if (!warned) { warned = true; System.out.println("[Orevista/Scale] " + t); }
        }
    }

   /** The scale Java itself would use now (the player's choice or Auto). */
    private static int javaScale(net.minecraft.client.Minecraft mc, Object w) throws Exception {
        Object opts = mc.getClass().getField("options").get(mc);
        Object inst = opts.getClass().getMethod("guiScale").invoke(opts);
        int chosen = (Integer) inst.getClass().getMethod("get").invoke(inst);
        boolean unicode = false;
        try { unicode = (Boolean) mc.getClass().getMethod("isEnforceUnicode").invoke(mc); } catch (Throwable ignored) {}
        Method calc = w.getClass().getMethod("calculateScale", int.class, boolean.class);
        return (Integer) calc.invoke(w, chosen, unicode);
    }

   private static Object window(net.minecraft.client.Minecraft mc) throws Exception {
        return mc.getClass().getMethod("getWindow").invoke(mc);
    }
}
