package dev.bedrockui.menu;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;

/**
 * Minecraft 26.3 reads the keyboard through SDL, which only sends typed characters while a screen has
 * asked for text input (vanilla asks for its own EditBox only). Our own boxes ask here while they are
 * focused, and the tick lets go once that screen is no longer shown.
 */
final class ZInput {
    private ZInput() {}

    private static Object owner;
    private static boolean broken;

    /** Called every frame by a screen with its own text box: on while the box is focused. */
    static void want(Object screen, boolean on) {
        if (on) { if (owner != screen) { stop(); start(screen); } }
        else if (owner == screen) stop();
    }

    /** Each client tick: let go when the screen that asked is gone. */
    static void tick(Minecraft mc) {
        if (owner != null && (mc.gui == null || mc.gui.screen() != owner)) stop();
    }

    /** The same call the other Orevista screens use: Minecraft#onTextInputFocusChange(listener, on). */
    private static boolean focus(Object who, boolean on) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        for (Method m : mc.getClass().getMethods())
            if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2 && m.getParameterTypes()[0].isInstance(who)) { m.invoke(mc, who, on); return true; }
        return false;
    }

    private static void start(Object who) {
        if (broken) return;
        try { if (focus(who, true)) owner = who; else broken = true; }   // older game (GLFW): characters always arrive
        catch (Throwable t) { broken = true; System.out.println("[Orevista/Input] " + t); }
    }

    private static void stop() {
        Object who = owner;
        owner = null;
        if (who == null || broken) return;
        try { focus(who, false); } catch (Throwable ignored) {}
    }

}
