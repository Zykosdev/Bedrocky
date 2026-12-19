package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Compatibility with Spatial GUI (tastytrash, id spatial_gui), which draws inventory and container screens as a 3D
 * panel in the world. Everything here is by reflection: without Spatial GUI nothing happens.
 *
 * Spatial GUI picks its screens by Java class (InventoryScreen / CreativeModeInventoryScreen = "Inventory",
 * AbstractContainerScreen = "Containers"). Bedrocky replaces those with its own screens, so ZSpatialMixin asks
 * decide() first: Bedrocky's inventory counts as Spatial GUI's inventory and its tables, chests, furnaces... as its
 * containers, with the same switches and per-screen lists (Screen Manager) of Spatial GUI.
 * While a Bedrocky screen is on Spatial GUI's panel: no dark background, no slide-up (Spatial GUI animates the panel),
 * Bedrock's GUI scale is left to Spatial GUI (ZScale) and Bedrocky's info boxes hide with the HUD.
 */
public final class ZSpatial {
    private ZSpatial() {}

    private static Boolean loaded;
    private static boolean warned;
    private static Method mEnabled, mRenderer, mHooked, mConfig, mHideHud, mShould;

    public static boolean loaded() {
        if (loaded == null) {
            boolean l = false;
            try { l = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("spatial_gui"); } catch (Throwable ignored) {}
            loaded = l;
            if (l) System.out.println("[Orevista/SpatialGUI] Spatial GUI found: Bedrocky's inventory and containers go on its 3D panel");
        }
        return loaded;
    }

    private static void warn(Throwable t) {
        if (!warned) { warned = true; System.out.println("[Orevista/SpatialGUI] " + t); }
    }

    /** Bedrocky's screens that stand for Java's inventory (player inventory, also creative). */
    static boolean isInventory(Object s) {
        if (s == null) return false;
        String n = s.getClass().getSimpleName();
        if (!s.getClass().getName().startsWith("dev.bedrockui.")) return false;
        if (n.equals("ZInventory") || n.equals("ZInventoryPocket")) {
            try {
                Field f = s.getClass().getDeclaredField("table");
                f.setAccessible(true);
                return f.get(s) == null;   // no table = the player's own inventory
            } catch (Throwable t) { return true; }
        }
        return n.equals("ZCreative");
    }

    /** Bedrocky's screens that stand for Java's container screens (tables, chests, furnaces, enchanting, lectern...). */
    static boolean isContainer(Object s) {
        if (s == null || !s.getClass().getName().startsWith("dev.bedrockui.")) return false;
        String n = s.getClass().getSimpleName();
        if (n.equals("ZInventory") || n.equals("ZInventoryPocket")) return !isInventory(s);
        if (n.equals("ZChest") || n.equals("ZEnchant")) return true;
        if (n.equals("ZBook")) {   // only the lectern is a container in Java
            try {
                for (Field f : s.getClass().getDeclaredFields())
                    if (net.minecraft.world.inventory.AbstractContainerMenu.class.isAssignableFrom(f.getType())) { f.setAccessible(true); return f.get(s) != null; }
            } catch (Throwable ignored) {}
        }
        return false;
    }

    /**
     * Spatial GUI's answer for a Bedrocky screen, with its own rules: null = let Spatial GUI decide by itself
     * (any other screen: its "all screens" switch and its lists still work for Bedrocky's menus).
     */
    public static Boolean decide(Object screen) {
        try {
            boolean inv = isInventory(screen), cont = !inv && isContainer(screen);
            if (!inv && !cont) return null;
            Object cfg = config();
            if (cfg == null) return null;
            String name = screen.getClass().getName();
            if (list(cfg, "disabledScreens").contains(name)) return false;
            if (list(cfg, "enabledScreens").contains(name)) return true;
            return cfg.getClass().getField(inv ? "inventory" : "containers").getBoolean(cfg);
        } catch (Throwable t) { warn(t); return null; }
    }

    @SuppressWarnings("unchecked")
    private static List<String> list(Object cfg, String f) throws Exception {
        Object v = cfg.getClass().getField(f).get(cfg);
        return v instanceof List<?> l ? (List<String>) l : List.of();
    }

    private static Object config() throws Exception {
        if (mConfig == null) mConfig = Class.forName("org.tastytrash.spatialGUI.config.ConfigManager").getMethod("config");
        return mConfig.invoke(null);
    }

    /** Would Spatial GUI put this screen on its panel? (asked before the screen opens, for ZScale) */
    static boolean wouldHook(Object screen) {
        if (screen == null || !loaded()) return false;
        try {
            if (mShould == null) mShould = Class.forName("org.tastytrash.spatialGUI.client.SpatialGUIClient").getMethod("shouldHookScreen", net.minecraft.client.gui.screens.Screen.class);
            if (!enabled()) return false;
            return Boolean.TRUE.equals(mShould.invoke(null, screen));
        } catch (Throwable t) { warn(t); return false; }
    }

    private static boolean enabled() throws Exception {
        if (mEnabled == null) mEnabled = Class.forName("org.tastytrash.spatialGUI.client.SpatialGUIClient").getMethod("isEnabled");
        return Boolean.TRUE.equals(mEnabled.invoke(null));
    }

    /** Is this screen on Spatial GUI's panel right now? */
    public static boolean hooked(Object screen) {
        if (screen == null || !loaded()) return false;
        try {
            if (!enabled()) return false;
            if (mRenderer == null) mRenderer = Class.forName("org.tastytrash.spatialGUI.client.SpatialGUIClient").getMethod("renderer");
            Object r = mRenderer.invoke(null);
            if (r == null) return false;
            if (mHooked == null) mHooked = r.getClass().getMethod("getHookedScreen");
            return mHooked.invoke(r) == screen;
        } catch (Throwable t) { warn(t); return false; }
    }

    /** Is the screen open right now on Spatial GUI's panel? */
    public static boolean hookedNow() {
        if (!loaded()) return false;
        try { return hooked(net.minecraft.client.Minecraft.getInstance().gui.screen()); } catch (Throwable t) { return false; }
    }

    /** Spatial GUI hides the HUD while its panel is open (its "Hide HUD" switch). */
    public static boolean hideHud() {
        if (!loaded()) return false;
        try {
            if (mHideHud == null) mHideHud = Class.forName("org.tastytrash.spatialGUI.api.SpatialGUIAPI").getMethod("shouldHideHud");
            return Boolean.TRUE.equals(mHideHud.invoke(null)) && hookedNow();
        } catch (Throwable t) { warn(t); return false; }
    }
}
