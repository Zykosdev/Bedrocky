package dev.bedrockui.menu;

import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

public final class ZModStyle {
   private static final int OUTLINE = -14803426;
   private static final int FACE = -3092012;
   private static final int FACE_HOVER = -5131595;
   private static final int SHADE = -10987430;
   private static final int TOP = -723207;
   private static final int DIS_FACE = -5131595;
   private static final int DIS_SHADE = -7631987;
   private static final int DIS_TOP = -3749943;
   private static final int FIELD = -13553101;
   private static final int GREEN = -12810969;
   private static final int TEXT = 2829099;
   private static final int TEXT_DIS = 7237488;
   public static boolean darkLabel;
   private static int depth;
   private static GuiGraphicsExtractor lastG;
   private static final int N = 512;
   private static final int S = 6;
   private static final int[] RECT = new int[3072];
   private static int count;
   private static final Map<Class<?>, String> MOD_OF = new HashMap<>();

   private ZModStyle() {}

   public static void widgetStart() { if (depth++ == 0) darkLabel = false; }

   public static void widgetEnd() { if (--depth <= 0) { depth = 0; darkLabel = false; } }

   public static void frameStart() { count = 0; darkLabel = false; depth = 0; }

   private static void add(int x, int y, int w, int h, int kind) {
        if (count >= N) return;
        int i = count++ * S;
        RECT[i] = x; RECT[i + 1] = y; RECT[i + 2] = x + w; RECT[i + 3] = y + h; RECT[i + 4] = kind; RECT[i + 5] = 0;
    }

   private static int rectAt(int x, int y) {
        for (int i = count - 1; i >= 0; i--) {
            int b = i * S;
            if (x >= RECT[b] && x < RECT[b + 2] && y >= RECT[b + 1] && y < RECT[b + 3]) return i;
        }
        return -1;
    }

   /**
     * A text is being drawn at (x, y): its new color, or 0x00FFFFFF to hide it (a "true"/"false" label that became a switch).
     * text: the plain string, only needed for the switch check (may be null).
     */
    public static int textColor(int argb, int x, int y, String text) {
        int rgb = argb & 0xFFFFFF;
        if (!labelColor(rgb)) return argb;    // only Java's white / light gray labels
        int r = rectAt(x + 2, y + 4);
        if (r < 0) return darkLabel && rgb != 0xA0A0A0 ? (argb & 0xFF000000) | TEXT : argb;
        int b = r * S;
        if (text != null && RECT[b + 4] == 1 && lastG != null) {
            String t = text.trim().toLowerCase(java.util.Locale.ROOT);
            Boolean on = switch (t) {
                case "true", "on", "yes", "sí", "si", "activado", "encendido" -> Boolean.TRUE;
                case "false", "off", "no", "desactivado", "apagado" -> Boolean.FALSE;
                default -> null;
            };
            if (on != null) {
                if (RECT[b + 5] == 0) { RECT[b + 5] = 1; toggle(lastG, RECT[b], RECT[b + 1], RECT[b + 2] - RECT[b], RECT[b + 3] - RECT[b + 1], on); }
                return argb & 0x00FFFFFF;   // alpha 0: the switch shows it
            }
        }
        return (argb & 0xFF000000) | (RECT[b + 4] == 2 ? TEXT_DIS : TEXT);
    }

   /** White, Java's button white (E0E0E0) or gray of disabled buttons (A0A0A0): the colors a button label uses. */
    public static boolean labelColor(int rgb) {
        int r = rgb >> 16 & 0xFF, gg = rgb >> 8 & 0xFF, b = rgb & 0xFF;
        return r == gg && gg == b && (r >= 0xD0 || r == 0xA0);
    }

   /** Java's screen background (blurred world / dirt) becomes Orevista's dark gray. True = drawn. */
    public static boolean background(GuiGraphicsExtractor g, int w, int h) {
        if (!active()) return false;
        try {   // containers (furnace, other mods' machines...) keep the world behind them
            for (Class<?> k = net.minecraft.client.Minecraft.getInstance().gui.screen().getClass(); k != null; k = k.getSuperclass())
                if (k.getName().endsWith(".AbstractContainerScreen")) return false;
        } catch (Throwable t) { return false; }
        g.fill(0, 0, w, h, 0xFF313233);
        return true;
    }

   /** A list's background: Orevista's lighter panel gray. */
    public static boolean listBackground(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        if (!active()) return false;
        g.fill(x, y, x + w, y + h, 0xFF48494A);
        return true;
    }

   public static boolean listSeparators() { return active(); }

   public static boolean active() {
        if (!ZPrefs.modStyle || ZLock.ON) return false;
        Object scr;
        try { scr = Minecraft.getInstance().gui.screen(); } catch (Throwable t) { return false; }
        if (scr == null) return false;
        if (scr.getClass().getName().startsWith("dev.bedrockui.")) return false;
        String mod = modOf(scr.getClass());
        for (String ex : ZPrefs.modStyleExclude.split("[,; ]+"))
            if (!ex.isEmpty() && ex.equalsIgnoreCase(mod)) return false;
        return true;
    }

   /** The id of the mod a class comes from ("minecraft" for Java's own screens). */
    public static String modOf(Class<?> c) {
        String id = MOD_OF.get(c);
        if (id != null) return id;
        id = "minecraft";
        try {
            if (!c.getName().startsWith("net.minecraft.") && !c.getName().startsWith("com.mojang.")) {
                java.net.URL loc = c.getProtectionDomain().getCodeSource().getLocation();
                String where = loc == null ? "" : java.nio.file.Paths.get(loc.toURI()).toAbsolutePath().normalize().toString();
                id = "?";
                for (net.fabricmc.loader.api.ModContainer m : net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods()) {
                    for (java.nio.file.Path p : m.getOrigin().getPaths())
                        if (where.equals(p.toAbsolutePath().normalize().toString())) { id = m.getMetadata().getId(); break; }
                    if (!id.equals("?")) break;
                }
            }
        } catch (Throwable t) { id = "?"; }
        MOD_OF.put(c, id);
        return id;
    }

   // ---------------- drawing ----------------

    /** Called before Java draws a GUI sprite; true = drawn in Orevista's style (skip Java's). Coordinates in GUI pixels. */
    public static boolean sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h) {
        if (id == null || w <= 0 || h <= 0) return false;
        String path;
        try {
            if (!"minecraft".equals(id.getNamespace())) return false;
            path = id.getPath();
        } catch (Throwable t) { return false; }
        if (!path.startsWith("widget/") || !active()) return false;
        lastG = g;
        try {
            switch (path) {
                case "widget/button": button(g, x, y, w, h, FACE, SHADE, TOP); add(x, y, w, h, 1); mark(); return true;
                case "widget/button_highlighted": button(g, x, y, w, h, FACE_HOVER, SHADE, TOP); add(x, y, w, h, 1); mark(); return true;
                case "widget/button_disabled": button(g, x, y, w, h, DIS_FACE, DIS_SHADE, DIS_TOP); add(x, y, w, h, 2); return true;
                case "widget/text_field": case "widget/slider": field(g, x, y, w, h, OUTLINE); return true;
                case "widget/text_field_highlighted": case "widget/slider_highlighted": field(g, x, y, w, h, 0xFFFFFFFF); return true;
                case "widget/slider_handle": button(g, x, y, w, h, FACE, SHADE, TOP); return true;
                case "widget/slider_handle_highlighted": button(g, x, y, w, h, FACE_HOVER, SHADE, TOP); return true;
                case "widget/checkbox": check(g, x, y, w, h, false, false); return true;
                case "widget/checkbox_highlighted": check(g, x, y, w, h, false, true); return true;
                case "widget/checkbox_selected": check(g, x, y, w, h, true, false); return true;
                case "widget/checkbox_selected_highlighted": check(g, x, y, w, h, true, true); return true;
                case "widget/scroller": button(g, x, y, w, h, FACE, SHADE, TOP); return true;
                case "widget/scroller_background": g.fill(x, y, x + w, y + h, FIELD); return true;
                case "widget/tab": tab(g, x, y, w, h, 0xFF48494A); return true;
                case "widget/tab_highlighted": tab(g, x, y, w, h, 0xFF5C5D5F); return true;
                case "widget/tab_selected": case "widget/tab_selected_highlighted": tab(g, x, y, w, h, FIELD); return true;
                default: return false;
            }
        } catch (Throwable t) { return false; }
    }

   private static void mark() { if (depth > 0) darkLabel = true; }

   /** ZForm.button, inside the sprite's box: dark outline, face, shade at the bottom, light top line. */
    private static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, int face, int shade, int top) {
        int sh = Math.max(1, Math.min(3, h / 10));
        g.fill(x, y, x + w, y + h, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, shade);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1 - sh, face);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, top);
    }

   /** ZForm.field: dark box with an outline (white when focused or hovered). */
    private static void field(GuiGraphicsExtractor g, int x, int y, int w, int h, int outline) {
        g.fill(x, y, x + w, y + h, outline);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, FIELD);
    }

   private static void check(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean on, boolean hov) {
        g.fill(x, y, x + w, y + h, hov ? 0xFFFFFFFF : OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, on ? GREEN : FIELD);
        if (on) {   // a white check mark
            float u = (w - 2) / 10f;
            int ox = x + 1, oy = y + 1;
            int[][] r = { { 2, 5, 3, 7 }, { 3, 6, 4, 8 }, { 4, 7, 5, 8 }, { 5, 5, 6, 7 }, { 6, 4, 7, 6 }, { 7, 3, 8, 5 } };
            for (int[] q : r) g.fill(ox + Math.round(q[0] * u), oy + Math.round(q[1] * u), ox + Math.round(q[2] * u), oy + Math.round(q[3] * u), 0xFFFFFFFF);
        }
    }

   private static void tab(GuiGraphicsExtractor g, int x, int y, int w, int h, int face) {
        g.fill(x, y, x + w, y + h, OUTLINE);
        g.fill(x + 1, y + 1, x + w - 1, y + h, face);
    }

   private static void toggle(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5) {
      TogHover.modToggle(var0, var1, var2, var1 + var3, var2 + var4, var5, false);
   }
}
