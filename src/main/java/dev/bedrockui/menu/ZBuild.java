package dev.bedrockui.menu;

/**
 * Which build this is. The public build (bedrocky-modrinth.jar, made by tools/build_modrinth.py) carries the marker
 * assets/orevista/public.txt; the private build doesn't. In the public build: no mod downloads from links (only
 * Modrinth), no Bedrock Marketplace art on the Marketplace button, and Minecraft's own logo instead of Bedrocky's picture.
 */
public final class ZBuild {
    private ZBuild() {}

    public static final boolean PUBLIC = ZBuild.class.getResource("/assets/orevista/public.txt") != null;

    /**
     * Calls a static method of a class that only the private build has (ZNative, ZShare), by reflection.
     * Throws if the class is not there (the public build), so the caller uses its own way.
     */
    static Object priv(String cls, String method, Class<?>[] types, Object... args) throws Exception {
        if (PUBLIC) throw new UnsupportedOperationException("public build");
        Class<?> c = Class.forName("dev.bedrockui.menu." + cls);
        try { return c.getMethod(method, types).invoke(null, args); }
        catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause() instanceof Exception x ? x : e; }
    }

    /** A player's public Minecraft profile link. */
    static String profileLink(String gamertag) { return "https://launch.minecraft.net/profile/" + gamertag.replace(" ", "%20"); }

    /** Windows' share sheet in the private build (ZShare); the public build answers false and the caller copies the link. */
    static void share(String title, String url, java.util.function.Consumer<Boolean> done) {
        try { priv("ZShare", "share", new Class<?>[] { String.class, String.class, java.util.function.Consumer.class }, title, url, done); }
        catch (Throwable t) { done.accept(false); }
    }
}
