package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;

/**
 * ViaFabricPlus support for Orevista's Servers tab, all by reflection (ViaFabricPlus is never required and never
 * modified). Orevista replaces the multiplayer screen where ViaFabricPlus puts its version button, so the same
 * things are offered here: the version used for every server, a version per server, and ViaFabricPlus' settings.
 * Joining still goes through the vanilla multiplayer screen, so ViaFabricPlus applies the chosen version by itself.
 * If anything looks different inside ViaFabricPlus, these methods return null / false and Orevista shows nothing.
 */
final class ZVia {
    private ZVia() {}

    private static boolean missing;
    private static Object api;

    /** ViaFabricPlus' API object (ViaFabricPlus.api()), or null when it is not installed. */
    private static Object api() {
        if (!ZPrefs.viaButtons) return null;
        if (api != null || missing) return api;
        try { api = Class.forName("com.viaversion.viafabricplus.ViaFabricPlus").getMethod("api").invoke(null); }
        catch (ClassNotFoundException e) { missing = true; }   // not installed: stop looking
        catch (Throwable t) { api = null; }                    // installed but not started yet: try again later
        return api;
    }

    static boolean present() { return api() != null; }

    private static Object translation() {
        Object a = api();
        if (a == null) return null;
        try { return a.getClass().getMethod("protocolTranslation").invoke(a); } catch (Throwable t) { return null; }
    }

    private static Object autoDetect() {
        try { return Class.forName("com.viaversion.viafabricplus.api.protocoltranslator.ProtocolTranslation").getField("AUTO_DETECT_VERSION").get(null); }
        catch (Throwable t) { return null; }
    }

    /** "1.8.x", "b1.7-b1.7.3", ... or "Automatic" for auto detect. */
    static String name(Object version) {
        if (version == null) return null;
        if (version == autoDetect()) return L.t("@fem|Auto");
        try { return String.valueOf(version.getClass().getMethod("getName").invoke(version)); } catch (Throwable t) { return String.valueOf(version); }
    }

    /** The version used for servers without their own (ViaFabricPlus' main setting). */
    static Object target() {
        Object pt = translation();
        if (pt == null) return null;
        try { return pt.getClass().getMethod("targetVersion").invoke(pt); } catch (Throwable t) { return null; }
    }

    /** The version chosen for one server, or null when it uses the main one. */
    static Object serverVersion(Object serverData) {
        Object pt = translation();
        if (pt == null || serverData == null) return null;
        try {
            for (Method m : pt.getClass().getMethods())
                if (m.getName().equals("serverVersion") && m.getParameterCount() == 1) return m.invoke(pt, serverData);
        } catch (Throwable t) { System.out.println("[Orevista/Via] server version " + t); }
        return null;
    }

    /** Sets (or clears, with null) the version of one server; it is saved with servers.dat. */
    static void setServerVersion(Object serverData, Object version) {
        Object pt = translation();
        if (pt == null || serverData == null) return;
        try {
            for (Method m : pt.getClass().getMethods())
                if (m.getName().equals("setServerVersion") && m.getParameterCount() == 2) { m.invoke(pt, serverData, version); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Via] set server version " + t); }
    }

    /** Text for a server's version: its own version, or "Same as the rest (x)". */
    static String label(Object serverData, Object pending, boolean usePending) {
        Object own = usePending ? pending : serverVersion(serverData);
        if (own != null) return name(own);
        String t = name(target());
        return t == null ? L.t("ViaFabricPlus default") : L.t("ViaFabricPlus default (") + t + ")";
    }

    /** ViaFabricPlus' own screen: the version for all servers and its buttons for settings, ClassiCube, BetaCraft. */
    static void openMain(Screen parent) {
        Object a = api();
        if (a == null) return;
        try { net.minecraft.client.Minecraft.getInstance().gui.setScreen(ZViaVersions.main(parent, null)); return; }
        catch (Throwable t) { System.out.println("[Orevista/Via] own version screen " + t); }
        try {
            Object screens = a.getClass().getMethod("screens").invoke(a);
            screens.getClass().getMethod("openViaFabricPlusScreen", Screen.class).invoke(screens, parent);
        } catch (Throwable t) { System.out.println("[Orevista/Via] main screen " + t); }
    }

    /** ViaFabricPlus' version list for one server: picking a version (or reset = null) calls set, then returns to parent. */
    static void chooseVersion(Screen parent, Supplier<Object> current, Consumer<Object> set) {
        if (api() == null) return;
        try { net.minecraft.client.Minecraft.getInstance().gui.setScreen(ZViaVersions.forServer(parent, null, current, set)); return; }
        catch (Throwable t) { System.out.println("[Orevista/Via] own version screen " + t); }
        try {
            Class<?> c = Class.forName("com.viaversion.viafabricplus.screen.impl.PerServerVersionScreen");
            Screen s = (Screen) c.getConstructor(Screen.class, Consumer.class, Supplier.class).newInstance(parent, set, current);
            ZViaVersions.bypass = s;   // ours failed: really show theirs
            net.minecraft.client.Minecraft.getInstance().gui.setScreen(s);
        } catch (Throwable t) {
            System.out.println("[Orevista/Via] version list " + (t.getCause() != null ? t.getCause() : t));
            openMain(parent);
        }
    }
}
