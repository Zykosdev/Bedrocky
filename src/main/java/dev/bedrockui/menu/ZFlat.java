package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Java's flat world presets for Orevista's "Create New World" (Bedrock's "Flat World Presets"): which
 * one the world uses, its block layers, choosing another, and Bedrock's picture for each. All through reflection on
 * the game's own world-creation state, so nothing breaks if a name changes (the dropdown then simply does not show).
 */
final class ZFlat {
    private ZFlat() {}

    /** Java's preset ids, in Bedrock's order, with Bedrock's picture name for each. */
    static final String[] IDS = { "classic_flat", "tunnelers_dream", "water_world", "overworld", "snowy_kingdom", "bottomless_pit", "desert", "redstone_ready", "the_void" };
    static final String[] PICS = { "preset-ClassicFlat", "preset-TunnelersDream", "preset-WaterWorld", "preset-Overworld", "preset-SnowyKingdom", "preset-ClassicFlat", "preset-Desert", "preset-RedstoneReady", "preset-TheVoid" };

    static String label(int i) {
        return switch (i) {
            case 0 -> L.t("Classic Flat");
            case 1 -> L.t("Tunnelers' Dream");
            case 2 -> L.t("Water World");
            case 3 -> L.t("Overworld");
            case 4 -> L.t("Snowy Kingdom");
            case 5 -> L.t("Bottomless Pit");
            case 6 -> L.t("Desert");
            case 7 -> L.t("Redstone Ready");
            default -> L.t("The Void");
        };
    }

    private static boolean warned;
    private static void warn(String what, Throwable t) {
        if (warned) return;
        warned = true;
        System.out.println("[Orevista/Create] flat presets " + what + ": " + (t.getCause() != null ? t.getCause() : t));
    }

    private static Object call(Object o, String name, Object... a) throws Exception {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            for (Method m : k.getDeclaredMethods())
                if (m.getName().equals(name) && m.getParameterCount() == a.length) { m.setAccessible(true); return m.invoke(o, a); }
        for (Method m : o.getClass().getMethods())
            if (m.getName().equals(name) && m.getParameterCount() == a.length) return m.invoke(o, a);
        throw new NoSuchMethodException(o.getClass().getName() + "." + name);
    }

    /** The flat settings of the world being created, or null if it is not flat. */
    private static Object flatSettings(Object ui) throws Exception {
        Object ctx = call(ui, "getSettings");
        Object dims = call(ctx, "selectedDimensions");
        Object gen = call(dims, "overworld");
        if (gen == null || !gen.getClass().getSimpleName().contains("Flat")) return null;
        return call(gen, "settings");
    }

    private static String layersKey(Object settings) throws Exception {
        StringBuilder b = new StringBuilder();
        for (Object l : (List<?>) call(settings, "getLayersInfo")) b.append(call(l, "getBlockState")).append('x').append(call(l, "getHeight")).append(';');
        Object biome = null;
        try { biome = call(call(settings, "getBiome"), "unwrapKey"); } catch (Throwable ignored) {}
        return b.append(biome).toString();
    }

    /** The registered preset holders by id (classic_flat, ...). */
    private static java.util.Map<String, Object> presets(Object ui) throws Exception {
        Object ctx = call(ui, "getSettings");
        Object access = call(ctx, "worldgenLoadContext");
        Object key = Class.forName("net.minecraft.core.registries.Registries").getField("FLAT_LEVEL_GENERATOR_PRESET").get(null);
        Object lookup = call(access, "lookupOrThrow", key);
        java.util.Map<String, Object> out = new java.util.HashMap<>();
        java.util.Iterator<?> it = ((java.util.stream.Stream<?>) call(lookup, "listElements")).iterator();
        while (it.hasNext()) {
            Object ref = it.next();
            Object rk = call(ref, "key"), loc;
            try { loc = call(rk, "identifier"); } catch (Throwable t) { loc = call(rk, "location"); }
            String id = String.valueOf(loc);
            out.put(id.substring(id.indexOf(':') + 1), ref);
        }
        return out;
    }

    /** Index (in IDS) of the preset the flat world matches, -1 for a custom one or when it cannot be read. */
    static int current(Object ui) {
        try {
            Object fs = flatSettings(ui);
            if (fs == null) return -1;
            String mine = layersKey(fs);
            java.util.Map<String, Object> ps = presets(ui);
            for (int i = 0; i < IDS.length; i++) {
                Object ref = ps.get(IDS[i]);
                if (ref != null && layersKey(call(call(ref, "value"), "settings")).equals(mine)) return i;
            }
        } catch (Throwable t) { warn("read", t); }
        return -1;
    }

    /** The layers, top first like Bedrock: { block (for its icon), name, height }. */
    static List<Object[]> layers(Object ui) {
        List<Object[]> out = new ArrayList<>();
        try {
            Object fs = flatSettings(ui);
            if (fs == null) return out;
            for (Object l : (List<?>) call(fs, "getLayersInfo")) {
                Object block = call(call(l, "getBlockState"), "getBlock");
                Object name = call(block, "getName");
                String n = name instanceof net.minecraft.network.chat.Component c ? c.getString() : String.valueOf(name);
                out.add(0, new Object[] { block, n, call(l, "getHeight") });
            }
        } catch (Throwable t) { warn("layers", t); }
        return out;
    }

    /** Uses preset IDS[i] for the flat world. */
    static boolean apply(Object ui, int i) {
        try {
            Object ref = presets(ui).get(IDS[i]);
            if (ref == null) return false;
            Object settings = call(call(ref, "value"), "settings");
            Class<?> fls = Class.forName("net.minecraft.world.level.levelgen.FlatLevelSource");
            Object gen = null;
            for (var k : fls.getConstructors()) if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isInstance(settings)) gen = k.newInstance(settings);
            if (gen == null) return false;
            final Object g = gen;
            Method upd = null;
            for (Method m : ui.getClass().getMethods()) if (m.getName().equals("updateDimensions") && m.getParameterCount() == 1) upd = m;
            if (upd == null) return false;
            Class<?> fn = upd.getParameterTypes()[0];
            Object updater = java.lang.reflect.Proxy.newProxyInstance(fn.getClassLoader(), new Class<?>[] { fn }, (p, m, a) -> {
                if (m.getDeclaringClass() == Object.class) return m.getName().equals("equals") ? p == a[0] : m.getName().equals("hashCode") ? System.identityHashCode(p) : "ZFlat";
                // (registries, dimensions) -> dimensions with this flat generator for the overworld
                return call(a[1], "replaceOverworldGenerator", a[0], g);
            });
            upd.invoke(ui, updater);
            return true;
        } catch (Throwable t) { warn("apply", t); return false; }
    }

    /** Draws a block's item icon, size x size, at (x, y). */
    static void icon(net.minecraft.client.gui.GuiGraphicsExtractor g, Object block, float x, float y, float size) {
        try {
            Object item = call(block, "asItem");
            Object stack = null;
            for (var k : net.minecraft.world.item.ItemStack.class.getConstructors())
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isInstance(item)) { stack = k.newInstance(item); break; }
            if (stack == null) return;
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().scale(size / 16f, size / 16f);
            g.item((net.minecraft.world.item.ItemStack) stack, 0, 0);
            g.pose().popMatrix();
        } catch (Throwable ignored) {}
    }
}
