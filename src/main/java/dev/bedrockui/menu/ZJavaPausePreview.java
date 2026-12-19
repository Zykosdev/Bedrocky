package dev.bedrockui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Java's pause menu for the settings' preview when no world is loaded (Java's own PauseScreen needs a player):
 * the same real Java buttons, labels and layout (menu.game, a 204-wide grid of 20-tall rows, 4 apart, a quarter down).
 */
public class ZJavaPausePreview extends Screen {
    public ZJavaPausePreview() { super(Component.translatable("menu.game")); }

    private void add(String key, int x, int y, int w) {
        try {
            Class<?> b = Class.forName("net.minecraft.client.gui.components.Button");
            Class<?> op = null;
            for (Class<?> c : b.getDeclaredClasses()) if (c.getSimpleName().equals("OnPress")) op = c;
            Object press = java.lang.reflect.Proxy.newProxyInstance(op.getClassLoader(), new Class<?>[] { op }, (p, m, a) -> null);
            Object builder = b.getMethod("builder", Component.class, op).invoke(null, Component.translatable(key), press);
            builder = builder.getClass().getMethod("bounds", int.class, int.class, int.class, int.class).invoke(builder, x, y, w, 20);
            AbstractWidget wd = (AbstractWidget) builder.getClass().getMethod("build").invoke(builder);
            addRenderableWidget(wd);
        } catch (Throwable t) { System.out.println("[Orevista/Ajustes] java pause button " + key + ": " + t); }
    }

    @Override
    protected void init() {
        int gw = 204, half = 98, rows = 5, total = rows * 20 + (rows - 1) * 4;
        int x = (width - gw) / 2, y = Math.round((height - total) * 0.25f) + 20;
        add("menu.returnToGame", x, y, gw); y += 24;
        add("gui.advancements", x, y, half); add("gui.stats", x + gw - half, y, half); y += 24;
        add("menu.sendFeedback", x, y, half); add("menu.reportBugs", x + gw - half, y, half); y += 24;
        add("menu.options", x, y, half); add("menu.shareToLan", x + gw - half, y, half); y += 24;
        add("menu.returnToMenu", x, y, gw);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        int total = 5 * 20 + 4 * 4;
        int ty = Math.round((height - total) * 0.25f) + 20 - 16;
        String t = getTitle().getString();
        g.text(font, t, (width - font.width(t)) / 2, ty, 0xFFFFFFFF, true);
    }
}
