package dev.bedrockui.menu;

/** What optional mods are installed. Everything that touches Actions & Stuff checks this first. */
public final class Compat {
    private Compat() {}

    private static Boolean ans, ansHub;

    private static boolean loaded(String id) {
        try { return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id); } catch (Throwable t) { return false; }
    }

    static boolean exists(String cls) {
        try { Class.forName(cls, false, Compat.class.getClassLoader()); return true; } catch (Throwable t) { return false; }
    }

    /** Actions & Stuff (any port) is installed. */
    public static boolean ans() {
        if (ans == null) ans = loaded("ans") || exists("com.ans.client.settings.AnsSettings");
        return ans;
    }

    /** A&S's own settings hub screen exists in this port. */
    public static boolean ansHub() {
        if (ansHub == null) ansHub = ans() && exists("com.ans.perfutil.AnsHubScreen");
        return ansHub;
    }

    /** bedrock-ui swaps the pause and title screens itself; ours replace them, so switch those two parts of it off. */
    public static void quietBedrockUi() {
        try {
            Class<?> c = Class.forName("dev.bedrockui.BpConfig");
            c.getField("bedrockPauseMenu").setBoolean(null, false);
            c.getField("bedrockTitleScreen").setBoolean(null, false);
        } catch (Throwable ignored) {}
    }

    /** Last World Panorama keeps the old picture while "locked"; our title screen has no lock button, so always keep it updating. */
    public static void lwpUnlock() {
        try {
            Class<?> c = Class.forName("me.slovuka.ModConfig");
            java.lang.reflect.Field f = c.getField("isLocked");
            if (f.getBoolean(null)) { f.setBoolean(null, false); c.getMethod("save").invoke(null); System.out.println("[Orevista] Last World Panorama unlocked"); }
        } catch (Throwable ignored) {}
    }
}
