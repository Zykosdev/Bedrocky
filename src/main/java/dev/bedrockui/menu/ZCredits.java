package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

/**
 * The End poem and credits like Bedrock (from the user's videos of both): a dark dirt background scrolling with the
 * text instead of Java's end sky, Bedrock's logo with no "Java Edition", and the text a little bigger and wider.
 * Java's screen keeps everything else (the poem, the colours, the speed-up keys, the respawn at the end).
 */
public final class ZCredits {
    private ZCredits() {}

    /** The settings' preview picks on/off per screen. */
    public static final java.util.Map<Object, Boolean> FORCE = new java.util.WeakHashMap<>();
    public static final float SCALE = 1.14f;   // Bedrock's text column is ~61% of the width (Java's 256 of 480 units = 53%)

    public static boolean on(Object screen) {
        if (screen == null || !screen.getClass().getName().equals("net.minecraft.client.gui.screens.WinScreen")) return false;
        Boolean f = FORCE.get(screen);
        return f != null ? f : ZPrefs.creditsMenu;
    }

    /** Set while Bedrock-style credits are being drawn (so their logo is Bedrock's, in the game or in a preview). */
    public static boolean drawing;

    public static boolean showing() { return drawing; }

    private static Object pipeline; private static Method blit;
    private static final Identifier DIRT = Identifier.withDefaultNamespace("textures/block/dirt.png");

    /** Bedrock's credits background: dirt, dark, scrolling up with the text. */
    public static void background(Screen s, GuiGraphicsExtractor g) {
        int W = s.width, H = s.height;
        g.fill(0, 0, W, H, 0xFF000000);
        float scroll = 0;
        try { Field f = s.getClass().getDeclaredField("scroll"); f.setAccessible(true); scroll = f.getFloat(s); } catch (Throwable ignored) {}
        try {
            if (blit == null) {
                pipeline = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
                for (Method m : g.getClass().getMethods())
                    if (m.getName().equals("blit") && m.getParameterCount() == 11 && m.getParameterTypes()[4] == float.class) blit = m;
            }
            int tile = Math.max(8, Math.round(H / 16.875f));   // ~16 units at 270: Bedrock's dirt blocks
            int off = Math.floorMod(Math.round(scroll * SCALE), tile);
            for (int y = -off; y < H; y += tile)
                for (int x = 0; x < W; x += tile)
                    blit.invoke(g, pipeline, DIRT, x, y, 0f, 0f, tile, tile, tile, tile, 0xFF4A4A4A);
        } catch (Throwable t) { g.fill(0, 0, W, H, 0xFF2A2018); }
        // darker towards the edges, like Bedrock's
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            int a = (int) (110 * (1 - i / (float) steps) * (1 - i / (float) steps));
            int ex = Math.round(W * 0.18f * i / steps), ey = Math.round(H * 0.18f * i / steps);
            int c = a << 24;
            g.fill(ex, ey, W - ex, ey + Math.max(1, Math.round(H * 0.18f / steps)), c);
            g.fill(ex, H - ey - Math.max(1, Math.round(H * 0.18f / steps)), W - ex, H - ey, c);
            g.fill(ex, ey, ex + Math.max(1, Math.round(W * 0.18f / steps)), H - ey, c);
            g.fill(W - ex - Math.max(1, Math.round(W * 0.18f / steps)), ey, W - ex, H - ey, c);
        }
    }

    /** Bedrock's logo where Java's (256 wide) would be, with no "Java Edition". */
    public static void logo(GuiGraphicsExtractor g, int width, int heightOffset) {
        float w = 270f;
        ZTitle.drawLogoAt(g, width / 2f, heightOffset - 2, w, w * 0.1885f);
    }
}
