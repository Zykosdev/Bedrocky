package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/**
 * Bedrock's sign editor: no title, no "Done" button, just the sign's board drawn big in the middle of the screen with
 * its four lines in the sign's own text colour and Bedrock's green cursor (Esc closes and keeps the text, like Bedrock).
 * The game's own sign screen stays underneath for typing, so everything it does (Ctrl+A, copy, paste, arrows) works.
 * Measured on Bedrock at 1920 x 1080: the board is 188 x 94 units (hanging sign: 145 units square, chains included).
 */
public final class ZSign {
    private ZSign() {}

    /** Screens drawn one way whatever the option says (the settings' preview). */
    public static final Map<Object, Boolean> FORCE = new WeakHashMap<>();

    public static boolean bedrock(Object screen) {
        Boolean f = FORCE.get(screen);
        return f != null ? f : ZPrefs.signMenu && !ZLock.ON;
    }

    private static Field fMessages, fLine, fHelper, fColor, fBlink, fTexture;

    private static Object get(Object o, String name) throws Exception {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            try { Field f = k.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException ignored) {}
        return null;
    }

    private static int call(Object o, String m) {
        try { return (Integer) o.getClass().getMethod(m).invoke(o); } catch (Throwable t) { return 0; }
    }

    public static void draw(Screen s, GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        try {
            String[] msgs = (String[]) get(s, "messages");
            int line = (Integer) get(s, "line");
            Object helper = get(s, "signField");
            Object colObj = get(s, "textColor");
            int col = (colObj instanceof Integer c ? c : 0) | 0xFF000000;
            long blinkStart = get(s, "cursorBlinkStartTime") instanceof Long l ? l : 0;
            Identifier tex = (Identifier) get(s, "texture");
            boolean hanging = s.getClass().getName().endsWith("HangingSignEditScreen");
            int W = s.width, H = s.height;
            float u = Math.min(H / 273.4f, W / 485f);
            float cx = W / 2f, cy = H / 2f;
            float bTop, bH, ts, firstLine;
            if (hanging) {   // 16 x 16 picture: bar and chains on top, the board in rows 6-15
                float px = 145 * u / 16f;
                float top = cy - 11 * px;
                ZPlay.blitRegion(g, tex, cx - 8 * px, top, 0, 0, 16, 16, 16, 16, px);
                bTop = top + 6 * px; bH = 10 * px;
                ts = px * 0.215f;
                firstLine = bTop + 0.92f * px;
            } else {         // the board only (the top 24 x 12 of the 24 x 26 picture), no post, like Bedrock
                float bw = 188 * u, px = bw / 24f;
                bTop = cy - 6 * px; bH = 12 * px;
                ZPlay.blitRegion(g, tex, cx - 12 * px, bTop, 0, 0, 24, 12, 24, 26, px);
                ts = bH / 65f;
                firstLine = bTop + 0.149f * bH;
            }
            boolean blinkOn = ((System.currentTimeMillis() - blinkStart) / 300) % 2 == 0;
            int cur = helper == null ? 0 : call(helper, "getCursorPos"), sel = helper == null ? 0 : call(helper, "getSelectionPos");
            for (int i = 0; i < msgs.length; i++) {
                String m = msgs[i] == null ? "" : msgs[i];
                float lw = font.width(m) * ts, lx = cx - lw / 2f, ly = firstLine + i * 10 * ts;
                g.pose().pushMatrix();
                g.pose().translate(lx, ly);
                g.pose().scale(ts, ts);
                if (i == line && sel != cur) {   // Ctrl+A / shift selection: Bedrock's blue band
                    int a = Math.max(0, Math.min(m.length(), Math.min(sel, cur))), b = Math.max(0, Math.min(m.length(), Math.max(sel, cur)));
                    g.fill(font.width(m.substring(0, a)), -1, font.width(m.substring(0, b)), 9, ZSel.COLOR);
                }
                g.text(font, m, 0, 0, col, false);
                if (i == line && blinkOn) {      // the green cursor bar
                    int x = font.width(m.substring(0, Math.max(0, Math.min(m.length(), cur))));
                    g.fill(x, -1, x + 1, 8, 0xFF22E030);
                }
                g.pose().popMatrix();
            }
        } catch (Throwable t) { if (!warned) { warned = true; System.out.println("[Orevista/Sign] " + t); } }
    }
    private static boolean warned;

    /** After the game's sign screen sets itself up: without its title and "Done" button. */
    public static void afterInit(Screen s) {
        try {
            for (Class<?> k = s.getClass(); k != null; k = k.getSuperclass())
                for (java.lang.reflect.Method m : k.getDeclaredMethods())
                    if (m.getName().equals("clearWidgets") && m.getParameterCount() == 0) { m.setAccessible(true); m.invoke(s); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Sign] widgets " + t); }
    }
}
