package dev.bedrockui.menu;

import java.util.Set;

/**
 * Immersive Interfaces (Shrimpsnail's resource pack): while it is turned on, the screens it redraws (inventory, tables,
 * furnaces, chests, villagers, books...) and the hotbar stay Java's, so the pack shows, without turning off Bedrocky's
 * switches one by one. Menus it does not touch (title, pause, settings...) stay Bedrock's.
 */
public final class ZImmersive {
    private ZImmersive() {}

    private static final String INV = "net.minecraft.client.gui.screens.inventory.";
    private static final Set<String> SCREENS = Set.of(
        "InventoryScreen", "CreativeModeInventoryScreen", "CraftingScreen", "FurnaceScreen", "BlastFurnaceScreen", "SmokerScreen",
        "AnvilScreen", "LoomScreen", "BrewingStandScreen", "SmithingScreen", "CrafterScreen", "StonecutterScreen", "GrindstoneScreen",
        "CartographyTableScreen", "EnchantmentScreen", "ContainerScreen", "ShulkerBoxScreen", "HopperScreen", "DispenserScreen",
        "HorseInventoryScreen", "BeaconScreen", "MerchantScreen", "BookViewScreen", "LecternScreen",
        "CommandBlockEditScreen", "MinecartCommandBlockEditScreen");

    private static Object lastList;
    private static int lastSize = -1;
    private static boolean lastOn;

    /** True when the switch is on and Immersive Interfaces is in the chosen resource packs. */
    public static boolean active() {
        if (!ZPrefs.immersiveCompat) return false;
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            Object opts = mc.getClass().getField("options").get(mc);
            Object list = opts.getClass().getField("resourcePacks").get(opts);
            if (!(list instanceof java.util.List<?> l)) return false;
            if (list == lastList && l.size() == lastSize) return lastOn;
            boolean on = false;
            for (Object o : l) if (o != null && isPack(String.valueOf(o))) { on = true; break; }
            lastList = list; lastSize = l.size(); lastOn = on;
            return on;
        } catch (Throwable t) { return false; }
    }

    /** "file/§6Immersive§8_§6Interfaces§8.zip" or any other name of it. */
    static boolean isPack(String id) {
        String s = id.replaceAll("§.", "").toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        return s.contains("immersive") && s.contains("interfaces");
    }

    /** Leave this screen as Java's (the pack draws it). */
    public static boolean skip(Object screen) {
        if (screen == null) return false;
        String n = screen.getClass().getName();
        return n.startsWith(INV) && SCREENS.contains(n.substring(INV.length())) && active();
    }
}
