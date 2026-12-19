package dev.bedrockui.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Bedrock style tile button (own renderer, no dependency on other mods). */
public class ZTile extends AbstractButton {
    private final Runnable action;
    /** Bedrock button colours: outline, top edge, face, lower edge, base (shadow), text. */
    public enum Style {
        GRAY(0xff131313, 0xfff7f7f7, 0xffc6c6c6, 0xffdcdde0, 0xff656465, 0xff1e1e1f),
        GREEN(0xff121316, 0xff4c9a1a, 0xff2f7e18, 0xff3a8717, 0xff165215, 0xffffffff),
        ORANGE(0xff121316, 0xfff59341, 0xffe8700c, 0xffef8126, 0xff8e3b12, 0xffffffff),
        RED(0xff301214, 0xffe86a6a, 0xffc9343c, 0xffde4d53, 0xff741d24, 0xffffffff);
        final int outline, edge, face, lowEdge, base, text;
        Style(int o, int e, int f, int l, int b, int t) { outline = o; edge = e; face = f; lowEdge = l; base = b; text = t; }
    }

    private final Style style;
    private float hover;
    public String[] icon;      // optional 16x16 pixel art, one char per pixel
    /** Optional Bedrock icon texture (drawn instead of the pixel art) and its size in Bedrock units. */
    public String brIcon; public float brW, brH;
    public int[] palette;      // colours for chars 'a'.. ; '.' = transparent
    public String tooltip;
    private long last;

    public ZTile(int x, int y, int w, int h, String label, Style style, Runnable action) {
        super(x, y, w, h, Component.literal(label));
        this.action = action;
        this.style = style;
    }

    private void drawIcon(GuiGraphicsExtractor g) {
        int n = icon.length;
        float scale = (Math.min(getWidth(), getHeight()) * 0.62f) / n;
        float ox = getX() + (getWidth() - n * scale) / 2f, oy = getY() + (getHeight() - n * scale) / 2f - 1;
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        g.pose().scale(scale, scale);
        for (int y = 0; y < n; y++) {
            String row = icon[y];
            for (int x = 0; x < row.length(); x++) {
                char c = row.charAt(x);
                if (c == '.') continue;
                int idx = c - 'a';
                if (idx < 0 || idx >= palette.length) continue;
                g.fill(x, y, x + 1, y + 1, palette[idx]);
            }
        }
        g.pose().popMatrix();
    }

    public boolean hovered() { return isHovered(); }

    private static int mix(int a, int b, float t) {
        int r = 0;
        for (int sft = 0; sft <= 24; sft += 8) {
            int ca = (a >>> sft) & 0xFF, cb = (b >>> sft) & 0xFF;
            r |= (Math.round(ca + (cb - ca) * t) & 0xFF) << sft;
        }
        return r;
    }

    private float scaleFor() {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.client.gui.screens.Screen sc = mc.gui == null ? null : mc.gui.screen();
        int h = sc == null ? 270 : sc.height;
        return Math.max(1f, h / 300f);
    }

    private int labelCol;

    private void draw(GuiGraphicsExtractor g, float hov) {
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        if (style == Style.GRAY) {   // Bedrock's real button (same as the main menu): green with a white edge under the cursor
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.client.gui.screens.Screen sc = mc.gui == null ? null : mc.gui.screen();
            float u = (sc == null ? 270 : sc.height) / 270f;
            labelCol = ZTitle.buttonBack(g, x, y, w, h, u, 0, hov > 0.5f);
            return;
        }
        labelCol = style.text;
        int sh = Math.max(2, h / 12);
        int face = mix(style.face, 0xFFFFFFFF, hov * 0.18f), edge = mix(style.edge, 0xFFFFFFFF, hov * 0.18f);
        ZText.outline(g, x, y, x + w, y + h, style.outline);   // Bedrock's edges: black outside, light top-left, dark bottom-right
        g.fill(x, y, x + w, y + h, face);
        ZText.bevel(g, x, y, x + w, y + h, edge, style.base);
    }

    @Override public void onPress(InputWithModifiers input) { try { action.run(); } catch (Throwable t) { System.out.println("[Orevista] button failed: " + t); } }

    @Override protected void updateWidgetNarration(NarrationElementOutput out) { defaultButtonNarrationText(out); }

    @Override protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float pt) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0f : Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        hover += ((isHoveredOrFocused() ? 1f : 0f) - hover) * (1f - (float) Math.exp(-dt * 40f));
        draw(g, hover);
        if (brIcon != null) {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.client.gui.screens.Screen sc = mc.gui == null ? null : mc.gui.screen();
            float u = (sc == null ? 270 : sc.height) / 270f;
            // like Bedrock's images (keep_ratio): the picture fits inside its brW x brH box without being stretched
            ZBrUi.Tex t = ZBrUi.get(brIcon);
            if (t != null) {
                float k = Math.min(brW * u / t.w(), brH * u / t.h());
                int iw = Math.round(t.w() * k), ih = Math.round(t.h() * k);
                if (ZBrUi.image(g, brIcon, getX() + (getWidth() - iw) / 2, getY() + (getHeight() - ih) / 2, iw, ih)) return;
            }
        }
        if (icon == null) {
            ZText.boxLabel(g, Minecraft.getInstance().font, getMessage().getString(), getX() + getWidth() / 2f,
                getY() + getHeight() / 2f, getWidth() - 12, getHeight() - 4, scaleFor(), labelCol);
        }
        if (icon != null) drawIcon(g);
    }
}
