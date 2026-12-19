package dev.bedrockui.menu;

import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Bedrock's bed screen (measured from Bedrock at 1920 x 1080): the world, unblurred, darkening while you sleep,
 * "Sleeping through this night" in white near the top and one wide light "Leave Bed" button low in the middle. The chat key
 * (T) or / opens the chat as usual; when it closes the game brings this back while you are still in bed.
 * Waking up sends the same packet as Java's bed screen.
 */
public class ZBed extends Screen {
    private final Screen vanilla;   // Java's InBedChatScreen (its wake-up is used), null in the settings preview
    private final ZB b = new ZB();
    private long opened;

    private ZBed(Screen vanilla) {
        super(Component.literal(ZBedrockFiles.t("Sleeping until sunrise")));
        this.vanilla = vanilla;
    }

    /** Ours for Java's bed screen, or null. */
    public static Screen replace(Screen s) {
        if (s == null || !ZPrefs.bedMenu || !s.getClass().getName().equals("net.minecraft.client.gui.screens.InBedChatScreen")) return null;
        return new ZBed(s);
    }

    /** For the settings' preview. */
    public static Screen preview() { return new ZBed(null); }

    @Override public boolean isPauseScreen() { return false; }
    public boolean shouldCloseOnEsc() { return false; }

    @Override protected void init() { if (opened == 0) opened = System.currentTimeMillis(); }

    private int chatLater = -1;   // the chat opens on the next tick, so the T that opened it is not typed into it

    @Override
    public void tick() {
        if (chatLater >= 0) { boolean cmd = chatLater == 1; chatLater = -1; openChat(cmd); return; }
        // the night was skipped, the bed was broken, or the server woke us: back to the game
        if (vanilla != null && minecraft.player != null) {
            try { if (!(Boolean) minecraft.player.getClass().getMethod("isSleeping").invoke(minecraft.player)) minecraft.gui.setScreen(null); }
            catch (Throwable ignored) {}
        }
    }

    private void wakeUp() {
        if (vanilla == null || minecraft.player == null) return;
        try {   // what Java's bed screen sends: ServerboundPlayerCommandPacket(player, STOP_SLEEPING)
            Class<?> pc = Class.forName("net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket");
            Class<?> ac = Class.forName("net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket$Action");
            Object stop = ac.getField("STOP_SLEEPING").get(null);
            Object packet = null;
            for (java.lang.reflect.Constructor<?> c : pc.getConstructors())
                if (c.getParameterCount() == 2 && c.getParameterTypes()[1] == ac) packet = c.newInstance(minecraft.player, stop);
            Object conn = minecraft.player.getClass().getField("connection").get(minecraft.player);
            for (Method m : conn.getClass().getMethods())
                if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(packet)) { m.invoke(conn, packet); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Bed] wake " + t); }
    }

    private void openChat(boolean command) {
        if (vanilla == null) return;
        try {
            Class<?> cm = Class.forName("net.minecraft.client.gui.components.ChatComponent$ChatMethod");
            Object how = cm.getField(command ? "COMMAND" : "MESSAGE").get(null);
            minecraft.gui.setScreen(null);
            minecraft.gui.getClass().getMethod("openChatScreen", cm).invoke(minecraft.gui, how);
        } catch (Throwable t) { System.out.println("[Orevista/Bed] chat " + t); }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
        // no blur: Bedrock keeps the world sharp and only darkens it (the game adds its own sleep fade on top)
        float k = Math.min(1f, (System.currentTimeMillis() - opened) / 400f);
        g.fill(0, 0, width, height, Math.round(0x58 * k) << 24);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        ZText.draw(g, font, ZBedrockFiles.t("Sleeping until sunrise"), width / 2f, height * 0.281f, b.txt() * 1.3f, 0xFFFFFFFF, true, false);
        int x0 = Math.round(width * 0.3135f), x1 = Math.round(width * 0.6865f);
        b.button(g, x0, Math.round(height * 0.733f), x1, Math.round(height * 0.818f), L.t("Leave Bed"), null, ZB.LIGHT, false, this::wakeUp);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        b.click(e.x(), e.y());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == ZKeys.ESC) { wakeUp(); return true; }   // like Java: Esc gets you out of bed
        if (ZKeys.bound("keyCommand", e)) { chatLater = 1; return true; }
        if (ZKeys.bound("keyChat", e)) { chatLater = 0; return true; }
        return true;
    }
}
