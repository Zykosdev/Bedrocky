package dev.bedrockui.menu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.gui.screens.recipebook.SearchRecipeBookCategory;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/**
 * The survival recipe list of Bedrock's inventory, from Java's recipe book (the recipes this player has unlocked):
 * each crafting recipe that fits the grid, whether it can be made with what you carry, and how many results you can make.
 * Compiled against the real 26.3 client.
 */
public final class ZRecipes {
    private ZRecipes() {}

    public static final class Entry {
        public final ItemStack result;
        public final Object id;
        public final boolean craftable;
        public final int count;   // results you can make right now
        public final boolean current;   // furnaces: the recipe the furnace is cooking now (Bedrock marks it blue)
        Entry(ItemStack result, Object id, boolean craftable, int count) { this(result, id, craftable, count, false); }
        Entry(ItemStack result, Object id, boolean craftable, int count, boolean current) { this.result = result; this.id = id; this.craftable = craftable; this.count = count; this.current = current; }
    }

    private static boolean fits(RecipeDisplay d, int grid) {
        if (d instanceof ShapedCraftingRecipeDisplay s) return s.width() <= grid && s.height() <= grid;
        if (d instanceof ShapelessCraftingRecipeDisplay s) return s.ingredients().size() <= grid * grid;
        return false;   // special recipes (dyeing, maps...) are not shown, like Java's book
    }

    /** extra: items in the crafting grid, counted as available like Java's recipe book does. */
    public static List<Entry> list(int grid, List<ItemStack> extra) {
        List<Entry> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return out;
        ClientRecipeBook book = mc.player.getRecipeBook();
        StackedItemContents sc = new StackedItemContents();
        mc.player.getInventory().fillStackedContents(sc);
        for (ItemStack st : extra) if (st != null && !st.isEmpty()) sc.accountStack(st);
        ContextMap ctx = SlotDisplayContext.fromLevel(mc.level);
        for (RecipeCollection col : book.getCollection(SearchRecipeBookCategory.CRAFTING)) {
            col.selectRecipes(sc, d -> fits(d, grid));
            for (RecipeDisplayEntry e : col.getRecipes()) {
                if (!fits(e.display(), grid)) continue;
                List<ItemStack> res = e.resultItems(ctx);
                if (res.isEmpty() || res.get(0).isEmpty()) continue;
                ItemStack r = res.get(0);
                boolean can = col.isCraftable(e.id());
                int times = can ? times(sc, e, 100 / Math.max(1, r.getCount()) + 1) : 0;
                out.add(new Entry(r, e.id(), can, times * r.getCount()));
            }
        }
        return out;
    }

    /**
     * Furnace recipes from Java's recipe book: kind 1 furnace, 2 blast furnace, 3 smoker. input: what is in the
     * furnace's top slot now (its recipe is marked as the current one).
     */
    public static List<Entry> listFurnace(int kind, ItemStack input) {
        List<Entry> out = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return out;
        ClientRecipeBook book = mc.player.getRecipeBook();
        StackedItemContents sc = new StackedItemContents();
        mc.player.getInventory().fillStackedContents(sc);
        if (input != null && !input.isEmpty()) sc.accountStack(input);
        ContextMap ctx = SlotDisplayContext.fromLevel(mc.level);
        SearchRecipeBookCategory cat = kind == 2 ? SearchRecipeBookCategory.BLAST_FURNACE : kind == 3 ? SearchRecipeBookCategory.SMOKER : SearchRecipeBookCategory.FURNACE;
        for (RecipeCollection col : book.getCollection(cat)) {
            col.selectRecipes(sc, d -> true);
            for (RecipeDisplayEntry e : col.getRecipes()) {
                List<ItemStack> res = e.resultItems(ctx);
                if (res == null || res.isEmpty() || res.get(0).isEmpty()) continue;
                boolean cur = false;
                if (input != null && !input.isEmpty()) {
                    try {
                        List<Ingredient> req = e.craftingRequirements().orElse(null);
                        if (req != null && !req.isEmpty()) {
                            @SuppressWarnings("unchecked") java.util.function.Predicate<ItemStack> p = (java.util.function.Predicate<ItemStack>) (Object) req.get(0);
                            cur = p.test(input);
                        }
                    } catch (Throwable ignored) {}
                }
                out.add(new Entry(res.get(0), e.id(), col.isCraftable(e.id()), 0, cur));
            }
        }
        return out;
    }

    /** How many times the recipe can be made (up to max), by asking for the ingredient list k times over. */
    private static int times(StackedItemContents sc, RecipeDisplayEntry e, int max) {
        List<Ingredient> req = e.craftingRequirements().orElse(null);
        if (req == null || req.isEmpty()) return 1;
        int lo = 1, hi = max;
        if (!can(sc, req, 1)) return 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) / 2;
            if (can(sc, req, mid)) lo = mid; else hi = mid - 1;
        }
        return lo;
    }

    private static boolean can(StackedItemContents sc, List<Ingredient> req, int k) {
        List<Ingredient> all = new ArrayList<>(req.size() * k);
        for (int i = 0; i < k; i++) all.addAll(req);
        try { return sc.canCraft(all, null); } catch (Throwable t) { return false; }
    }

    /** Fills the crafting grid with the recipe (shift: as many as possible), like clicking it in Java's book. */
    public static void place(int containerId, Object id, boolean all) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode == null || !(id instanceof RecipeDisplayId rid)) return;
        mc.gameMode.handlePlaceRecipe(containerId, rid, all);
    }
}
