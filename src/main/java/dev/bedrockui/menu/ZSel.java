package dev.bedrockui.menu;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;

/**
 * Ctrl+A for every Orevista text box: selects the whole text (drawn with a blue band like Bedrock / Java), and then
 * typing replaces it, Backspace / Delete clears it, Ctrl+C copies it, Ctrl+X cuts it, Ctrl+V pastes over it. Only one
 * box can be selected at a time (the owner is the screen); a click, Esc, Enter or an arrow lets go.
 */
final class ZSel {
    private ZSel() {}
    static final int COLOR = 0xFF2F6FD0;
    private static Object owner;

    static boolean on(Object o) { return owner != null && owner == o; }
    static void clear() { owner = null; }

    /** Call first in the focused box's key handling. True: the key was used here. */
    static boolean key(KeyEvent e, Object o, Supplier<String> get, Consumer<String> set) {
        int k = e.key();
        if (ZKeys.modifier(k)) return false;
        boolean ctrl = e.hasControlDown();
        if (ctrl && k == ZKeys.A) { owner = get.get().isEmpty() ? null : o; return true; }
        boolean sel = on(o);
        if (ctrl && (k == ZKeys.C || k == ZKeys.X)) {
            if (sel) { clipboard(get.get()); if (k == ZKeys.X) { set.accept(""); owner = null; } }
            return true;
        }
        if (sel && (k == ZKeys.BACKSPACE || k == ZKeys.DELETE)) { set.accept(""); owner = null; return true; }
        if (sel && ctrl && k == ZKeys.V) { set.accept(""); owner = null; return false; }   // the box's own paste goes on
        if (sel) owner = null;
        return false;
    }

    /** Call before a typed letter is added: a selection is replaced by it. */
    static void typed(Object o, Consumer<String> set) { if (on(o)) { set.accept(""); owner = null; } }

    static void clipboard(String s) {
        try {
            Minecraft mc = Minecraft.getInstance();
            Object kh = mc.getClass().getField("keyboardHandler").get(mc);
            kh.getClass().getMethod("setClipboard", String.class).invoke(kh, s);
        } catch (Throwable ignored) {}
    }

    static String paste() {
        try {
            Minecraft mc = Minecraft.getInstance();
            Object kh = mc.getClass().getField("keyboardHandler").get(mc);
            return String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replaceAll("[\\r\\n\\t]", "");
        } catch (Throwable t) { return ""; }
    }

    /** How wide the text part of what a box shows is (without the blinking "_" the box adds). */
    private static int width(Font font, String shown, String value) {
        String s = shown;
        if (s.endsWith("_") && !value.endsWith("_")) s = s.substring(0, s.length() - 1);
        return font.width(s);
    }

    /** The blue band behind a box's text drawn at (tx, ty) top-left with scale (in the current pose). */
    static void mark(GuiGraphicsExtractor g, Object o, boolean focused, Font font, String shown, String value, float tx, float ty, float scale) {
        if (!focused || !on(o) || value.isEmpty()) return;
        int w = width(font, shown, value);
        g.pose().pushMatrix();
        g.pose().translate(tx, ty);
        g.pose().scale(scale, scale);
        g.fill(-1, -1, w + 1, 9, COLOR);
        g.pose().popMatrix();
    }

    /** The same for text drawn with ZText.draw (x left, cy middle, sc scale). */
    static void markText(GuiGraphicsExtractor g, Object o, boolean focused, Font font, String shown, String value, float x, float cy, float sc) {
        float k = ZText.crisp(sc);
        mark(g, o, focused, font, shown, value, ZText.snap(x), ZText.snap(cy - 4 * k), k);
    }
}
