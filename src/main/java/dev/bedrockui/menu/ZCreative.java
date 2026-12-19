package dev.bedrockui.menu;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

/**
 * Bedrock's creative inventory layout for Java: the four categories in Bedrock's order, with the collapsible "+" groups.
 * The order is Orevista's list (assets/orevista/creative_bedrock.txt, Bedrock item names mapped to Java ones);
 * only items Java's own creative list has are shown, and anything Java has that Bedrock does not is added at the end
 * of the matching category. Group names come from the player's Bedrock install (its .lang file) when present.
 */
public final class ZCreative {
    private ZCreative() {}

    public static final class Group {
        public final String key; public final ItemStack icon; public final List<ItemStack> items = new ArrayList<>();
        Group(String key, ItemStack icon) { this.key = key; this.icon = icon; }
        public String name() {
            String n = lang().get("itemGroup.name." + key);
            return n != null ? n : icon.getHoverName().getString();
        }
    }

    /** A category: loose stacks and groups in order. */
    public static final class Category { public final List<Object> nodes = new ArrayList<>(); }

    private static final Map<String, String> TO_JAVA = new HashMap<>();
    static {
        String[] m = {
            "brick_block", "bricks", "slime", "slime_block", "nether_brick", "nether_bricks", "red_nether_brick", "red_nether_bricks",
            "netherbrick", "nether_brick", "normal_stone_stairs", "stone_stairs", "stone_stairs", "cobblestone_stairs",
            "normal_stone_slab", "stone_slab", "end_brick_stairs", "end_stone_brick_stairs", "prismarine_bricks_stairs", "prismarine_brick_stairs",
            "end_bricks", "end_stone_bricks", "fence_gate", "oak_fence_gate", "wooden_door", "oak_door", "trapdoor", "oak_trapdoor",
            "waxed_copper", "waxed_copper_block", "hardened_clay", "terracotta", "silver_glazed_terracotta", "light_gray_glazed_terracotta",
            "empty_map", "map", "undyed_shulker_box", "shulker_box", "noteblock", "note_block", "frame", "item_frame", "glow_frame", "glow_item_frame",
            "stonecutter_block", "stonecutter", "wooden_button", "oak_button", "wooden_pressure_plate", "oak_pressure_plate",
            "grass_path", "dirt_path", "dirt_with_roots", "rooted_dirt", "quartz_ore", "nether_quartz_ore",
            "azalea_leaves_flowered", "flowering_azalea_leaves", "melon_block", "melon", "lit_pumpkin", "jack_o_lantern",
            "waterlily", "lily_pad", "deadbush", "dead_bush", "snow", "snow_block", "snow_layer", "snow",
            "small_dripleaf_block", "small_dripleaf", "web", "cobweb", "mob_spawner", "spawner", "frog_spawn", "frogspawn",
            "magma", "magma_block", "zombie_pigman_spawn_egg", "zombified_piglin_spawn_egg", "golden_rail", "powered_rail",
        };
        for (int i = 0; i + 1 < m.length; i += 2) TO_JAVA.put(m[i], m[i + 1]);
    }

    private static Map<String, String> lang;
    private static String langCode;   // game language the group names were read for
    private static List<Category> cats;
    private static int builtFor;

    /** Categories in Bedrock order: 0 construction, 1 equipment, 2 items, 3 nature. */
    public static List<Category> categories(java.util.Collection<ItemStack> javaAll, java.util.function.ToIntFunction<ItemStack> javaCategory) {
        int sig = System.identityHashCode(javaAll) ^ javaAll.size();
        if (cats != null && sig == builtFor) return cats;
        builtFor = sig;
        cats = build(javaAll, javaCategory);
        return cats;
    }

    private static Object call(Object o, String name, Object... args) {
        if (o == null) return null;
        for (var m : o.getClass().getMethods())
            if (m.getName().equals(name) && m.getParameterCount() == args.length) { try { return m.invoke(o, args); } catch (Throwable ignored) {} }
        return null;
    }

    private static List<Category> build(java.util.Collection<ItemStack> javaAll, java.util.function.ToIntFunction<ItemStack> javaCategory) {
        List<Category> out = new ArrayList<>();
        for (int i = 0; i < 4; i++) out.add(new Category());
        // Java's stacks by item: plain stack first, all variants in Java order
        Map<Object, List<ItemStack>> byItem = new IdentityHashMap<>();
        Map<String, Object> idToItem = new HashMap<>();
        for (ItemStack st : javaAll) {
            byItem.computeIfAbsent(st.getItem(), k -> new ArrayList<>()).add(st);
            String id = itemId(st);
            if (id != null) idToItem.putIfAbsent(id, st.getItem());
        }
        Map<Object, Boolean> used = new IdentityHashMap<>();   // item -> all its variants placed
        Map<ItemStack, Boolean> usedStacks = new IdentityHashMap<>();
        try (var in = ZCreative.class.getResourceAsStream("/assets/orevista/creative_bedrock.txt")) {
            if (in == null) return fallback(out, javaAll, javaCategory);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            int cat = -1;
            for (String line; (line = r.readLine()) != null; ) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (line.startsWith("CAT ")) { cat++; continue; }
                if (cat < 0 || cat > 3) continue;
                int colon = line.indexOf(':');
                if (colon < 0) continue;
                String head = line.substring(0, colon).trim();
                List<ItemStack> stacks = new ArrayList<>();
                for (String tok : line.substring(colon + 1).split(",")) {
                    tok = tok.trim();
                    if (tok.isEmpty()) continue;
                    boolean all = tok.startsWith("@");
                    String name = all ? tok.substring(1) : tok;
                    if (name.equals("ominous_banner")) {   // Java's ominous banner: the banner with a custom name in Java's list
                        for (ItemStack st : byItem.getOrDefault(idToItem.get("white_banner"), List.of()))
                            if (!usedStacks.containsKey(st)) { stacks.add(st); usedStacks.put(st, true); }
                        continue;
                    }
                    String jid = TO_JAVA.getOrDefault(name, name);
                    Object item = idToItem.get(jid);
                    if (item == null) continue;
                    List<ItemStack> variants = byItem.get(item);
                    if (variants == null) continue;
                    if (all) { for (ItemStack st : variants) if (!usedStacks.containsKey(st)) { stacks.add(st); usedStacks.put(st, true); } used.put(item, true); }
                    else {
                        ItemStack first = null;
                        for (ItemStack st : variants) if (!usedStacks.containsKey(st)) { first = st; break; }
                        if (first == null) continue;
                        stacks.add(first); usedStacks.put(first, true);
                        if (variants.size() == 1) used.put(item, true);
                    }
                }
                if (stacks.isEmpty()) continue;
                Category c = out.get(cat);
                if (head.startsWith("G ")) {
                    String[] parts = head.substring(2).trim().split("\\s+");
                    String key = parts[0];
                    ItemStack icon = stacks.get(0);
                    if (parts.length > 1) {
                        Object iconItem = idToItem.get(TO_JAVA.getOrDefault(parts[1], parts[1]));
                        for (ItemStack st : stacks) if (st.getItem() == iconItem) { icon = st; break; }
                    }
                    Group g = new Group(key, icon);
                    g.items.addAll(stacks);
                    if (stacks.size() == 1) c.nodes.add(stacks.get(0)); else c.nodes.add(g);
                } else c.nodes.addAll(stacks);
            }
        } catch (Throwable t) { System.out.println("[Orevista/Creative] " + t); return fallback(out, javaAll, javaCategory); }
        // whatever Java has and Bedrock's list did not place: end of the matching category, in Java's order
        for (ItemStack st : javaAll) {
            if (usedStacks.containsKey(st)) continue;
            int c = javaCategory.applyAsInt(st);
            out.get(c < 0 || c > 3 ? 2 : c).nodes.add(st);
            usedStacks.put(st, true);
        }
        return out;
    }

    private static List<Category> fallback(List<Category> out, java.util.Collection<ItemStack> javaAll, java.util.function.ToIntFunction<ItemStack> javaCategory) {
        for (ItemStack st : javaAll) { int c = javaCategory.applyAsInt(st); out.get(c < 0 || c > 3 ? 2 : c).nodes.add(st); }
        return out;
    }

    private static final Map<Object, String> ids = new IdentityHashMap<>();

    static String itemId(ItemStack st) {
        Object item = st.getItem();
        return ids.computeIfAbsent(item, k -> {
            try {
                Object reg = Class.forName("net.minecraft.core.registries.BuiltInRegistries").getField("ITEM").get(null);
                Object key = call(reg, "getKey", item);
                return key instanceof Identifier id ? id.getPath() : null;
            } catch (Throwable t) { return null; }
        });
    }

    // ---------------- Bedrock .lang (group names) ----------------

    private static Map<String, String> lang() {
        if (lang != null && L.lang().equals(langCode)) return lang;
        langCode = L.lang();
        lang = new HashMap<>();
        String code = "es_MX";
        try {
            Object opts = net.minecraft.client.Minecraft.getInstance().getClass().getField("options").get(net.minecraft.client.Minecraft.getInstance());
            Object lc = opts.getClass().getField("languageCode").get(opts);
            if (lc instanceof String s && s.contains("_")) code = s.substring(0, s.indexOf('_')) + "_" + s.substring(s.indexOf('_') + 1).toUpperCase(java.util.Locale.ROOT);
        } catch (Throwable ignored) {}
        String[] roots = { "C:/XboxGames/Minecraft for Windows/Content/data/resource_packs/vanilla/texts/", "D:/XboxGames/Minecraft for Windows/Content/data/resource_packs/vanilla/texts/" };
        for (String root : roots) {
            for (String c : new String[] { code, code.startsWith("es") ? "es_MX" : code, "en_US" }) {
                File f = new File(root + c + ".lang");
                if (!f.isFile()) continue;
                try (BufferedReader r = new BufferedReader(new InputStreamReader(new java.io.FileInputStream(f), StandardCharsets.UTF_8))) {
                    for (String line; (line = r.readLine()) != null; ) {
                        if (!line.startsWith("itemGroup.name.")) continue;
                        int eq = line.indexOf('=');
                        if (eq < 0) continue;
                        String v = line.substring(eq + 1);
                        int hash = v.indexOf('\t');
                        if (hash >= 0) v = v.substring(0, hash);
                        lang.put(line.substring(0, eq), v.trim());
                    }
                    if (!lang.isEmpty()) return lang;
                } catch (Throwable ignored) {}
            }
        }
        return lang;
    }
}
