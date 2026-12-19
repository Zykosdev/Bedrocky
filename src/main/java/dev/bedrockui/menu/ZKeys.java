package dev.bedrockui.menu;

/** Key codes read from the running game (GLFW codes before 26.x, SDL scancodes after), so key checks work on every version. */
public final class ZKeys {
    private ZKeys() {}
    public static final int ESC = get("KEY_ESCAPE", 256), ENTER = get("KEY_RETURN", 257), KP_ENTER = get("KEY_NUMPADENTER", 335),
        TAB = get("KEY_TAB", 258), BACKSPACE = get("KEY_BACKSPACE", 259), V = get("KEY_V", 86),
        UP = get("KEY_UP", 265), DOWN = get("KEY_DOWN", 264), LEFT = get("KEY_LEFT", 263), RIGHT = get("KEY_RIGHT", 262), SPACE = get("KEY_SPACE", 32),
        LBRACKET = get("KEY_LBRACKET", 91), RBRACKET = get("KEY_RBRACKET", 93),
        A = get("KEY_A", 65), C = get("KEY_C", 67), E = get("KEY_E", 69), F = get("KEY_F", 70), Q = get("KEY_Q", 81), X = get("KEY_X", 88),
        LCTRL = get("KEY_LCONTROL", 341), RCTRL = get("KEY_RCONTROL", 345), LSHIFT = get("KEY_LSHIFT", 340), RSHIFT = get("KEY_RSHIFT", 344),
        LALT = get("KEY_LALT", 342), RALT = get("KEY_RALT", 346), LWIN = get("KEY_LWIN", 343), RWIN = get("KEY_RWIN", 347),
        DELETE = get("KEY_DELETE", 261), PAGEUP = get("KEY_PAGEUP", 266), PAGEDOWN = get("KEY_PAGEDOWN", 267), HOME = get("KEY_HOME", 268), END = get("KEY_END", 269);

    private static int get(String name, int fallback) {
        try { return Class.forName("com.mojang.blaze3d.platform.InputConstants").getField(name).getInt(null); }
        catch (Throwable t) { return fallback; }
    }

    public static boolean enter(int k) { return k == ENTER || k == KP_ENTER; }

    /** Ctrl, Shift, Alt or the Windows key on its own. */
    public static boolean modifier(int k) { return k == LCTRL || k == RCTRL || k == LSHIFT || k == RSHIFT || k == LALT || k == RALT || k == LWIN || k == RWIN; }

    /** True when the key is the one the player set for this control in Controls (e.g. "keyInventory", "keyDrop"). */
    public static boolean bound(String option, net.minecraft.client.input.KeyEvent e) {
        try {
            Object mc = net.minecraft.client.Minecraft.getInstance(); Object opts = mc.getClass().getField("options").get(mc);
            Object km = opts.getClass().getField(option).get(opts);
            return (Boolean) km.getClass().getMethod("matches", net.minecraft.client.input.KeyEvent.class).invoke(km, e);
        } catch (Throwable t) { return false; }
    }

    /** The hotbar slot (0-8) whose key this is in Controls, or -1. */
    public static int hotbarKey(net.minecraft.client.input.KeyEvent e) {
        try {
            Object mc = net.minecraft.client.Minecraft.getInstance(); Object opts = mc.getClass().getField("options").get(mc);
            Object[] keys = (Object[]) opts.getClass().getField("keyHotbarSlots").get(opts);
            for (int i = 0; i < keys.length; i++)
                if ((Boolean) keys[i].getClass().getMethod("matches", net.minecraft.client.input.KeyEvent.class).invoke(keys[i], e)) return i;
        } catch (Throwable ignored) {}
        return -1;
    }
}
