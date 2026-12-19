package dev.bedrockui.menu;

/** While > 0 we are setting up a hidden vanilla screen; other mods must not swap screens then. */
public final class ZGuard {
    private ZGuard() {}
    public static int building;

    /** Runs r with screen swaps blocked. */
    public static void quiet(Runnable r) {
        building++;
        try { r.run(); } finally { building--; }
    }
}
