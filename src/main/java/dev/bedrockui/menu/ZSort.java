package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The inventory's sort buttons, drawn in Bedrock style by Orevista's inventories.
 * With Inventory Profiles Next installed the buttons (and IPN's own sort hotkeys) run IPN's sorting, with its rules;
 * without it Orevista sorts by itself. IPN is only reached by reflection, so it is never required.
 */
public final class ZSort {
    private ZSort() {}

    public static final int SORT = 0, COLUMNS = 1, ROWS = 2, MOVE_DOWN = 3, MOVE_UP = 4;

    /** An Orevista screen with two sides (a chest): tells which side the mouse is on, for IPN's sort hotkeys. */
    public interface TwoSided { boolean mouseOnPlayerSide(); }

    // ---------------- Inventory Profiles Next ----------------

    private static int ipnState;   // 0 unknown, 1 present, -1 absent / broken
    private static Object gia;     // GeneralInventoryActions.INSTANCE
    private static Method doSort, doCols, doRows, doMove;

    public static boolean ipn() {
        if (ipnState == 0) {
            ipnState = -1;
            try {
                if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("inventoryprofilesnext")) {
                    Class<?> c = Class.forName("org.anti_ad.mc.ipnext.inventory.GeneralInventoryActions");
                    gia = c.getField("INSTANCE").get(null);
                    doSort = c.getMethod("doSort", AbstractContainerMenu.class, boolean.class, boolean.class);
                    doCols = c.getMethod("doSortInColumns", AbstractContainerMenu.class, boolean.class, boolean.class);
                    doRows = c.getMethod("doSortInRows", AbstractContainerMenu.class, boolean.class, boolean.class);
                    doMove = c.getMethod("doMoveMatch", boolean.class, boolean.class);
                    ipnState = 1;
                    hookKeys();
                }
            } catch (Throwable t) { System.out.println("[Orevista/Sort] IPN " + t); }
        }
        return ipnState == 1;
    }

    /** Buttons shown: IPN's three sorts, or Orevista's one. */
    public static int buttons() { return ipn() ? 3 : 1; }

    public static String tip(int mode) {
        return switch (mode) {
            case COLUMNS -> L.t("Sort in Columns");
            case ROWS -> L.t("Sort in Rows");
            case MOVE_DOWN -> L.t("Move All to Inventory");
            case MOVE_UP -> L.t("Move All to Container");
            default -> L.t("Sort Inventory");
        };
    }

    /** Sorts the player's part of the open menu. creativeDirect: Orevista's creative inventory (slots set with the creative packet). */
    public static void run(int mode, AbstractContainerMenu menu, int main0, boolean creativeDirect) {
        run(mode, menu, true, main0, 27, creativeDirect);
    }

    /**
     * playerSide: sort the player's inventory (else the container's slots first..first+count).
     * MOVE_DOWN / MOVE_UP: move everything from the container to the inventory / from the inventory to the container.
     */
    public static void run(int mode, AbstractContainerMenu menu, boolean playerSide, int first, int count, boolean creativeDirect) {
        if (menu == null) return;
        if (ipn()) {
            try {
                if (mode == MOVE_DOWN || mode == MOVE_UP) doMove.invoke(gia, mode == MOVE_DOWN, true);   // (to the player, from the GUI)
                else (mode == COLUMNS ? doCols : mode == ROWS ? doRows : doSort).invoke(gia, menu, true, playerSide);
                return;
            } catch (Throwable t) { System.out.println("[Orevista/Sort] IPN " + t); }
        }
        try {
            if (mode == MOVE_DOWN || mode == MOVE_UP) moveAll(menu, first, count);
            else ownSort(menu, first, count, creativeDirect);
        } catch (Throwable t) { System.out.println("[Orevista/Sort] " + t); }
    }

    /** Shift + click on every slot of the range (what Java does when you move a whole side). */
    private static void moveAll(AbstractContainerMenu menu, int first, int count) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return;
        for (int i = first; i < first + count; i++) {
            ItemStack s = menu.getSlot(i).getItem();
            if (s != null && !s.isEmpty()) mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
        }
    }

    /**
     * IPN only listens to its hotkeys on Java's container screens. This handler, registered in libIPN's input handler,
     * runs the same hotkeys (sort, in columns, in rows) while one of Orevista's inventories is open.
     */
    private static void hookKeys() {
        try {
            Class<?> ih = Class.forName("org.anti_ad.mc.common.IInputHandler");
            Class<?> gh = Class.forName("org.anti_ad.mc.common.input.GlobalInputHandler");
            Class<?> hk = Class.forName("org.anti_ad.mc.ipnext.config.Hotkeys");
            Object hotkeys = hk.getField("INSTANCE").get(null);
            Object kSort = hk.getMethod("getSORT_INVENTORY").invoke(hotkeys);
            Object kCols = hk.getMethod("getSORT_INVENTORY_IN_COLUMNS").invoke(hotkeys);
            Object kRows = hk.getMethod("getSORT_INVENTORY_IN_ROWS").invoke(hotkeys);
            Method activated = kSort.getClass().getMethod("isActivated");
            Object handler = java.lang.reflect.Proxy.newProxyInstance(ZSort.class.getClassLoader(), new Class<?>[] { ih }, (p, m, a) -> {
                switch (m.getName()) {
                    case "onInput": break;
                    case "hashCode": return System.identityHashCode(p);
                    case "equals": return p == a[0];
                    case "toString": return "OrevistaSortKeys";
                    default: return null;
                }
                try {
                    Minecraft mc = Minecraft.getInstance();
                    if (!ZPrefs.sortButtons || mc.player == null) return false;
                    Object scr = mc.gui.screen();
                    if (!(scr instanceof ZInventory) && !(scr instanceof ZInventoryPocket) && !(scr instanceof ZChest)) return false;
                    int mode = (Boolean) activated.invoke(kSort) ? SORT : (Boolean) activated.invoke(kCols) ? COLUMNS : (Boolean) activated.invoke(kRows) ? ROWS : -1;
                    if (mode < 0) return false;
                    Method dm = mode == COLUMNS ? doCols : mode == ROWS ? doRows : doSort;
                    boolean player = !(scr instanceof TwoSided ts) || ts.mouseOnPlayerSide();
                    dm.invoke(gia, mc.player.containerMenu, true, player);
                    ZSound.click();
                    return true;
                } catch (Throwable t) { return false; }
            });
            Object global = gh.getField("INSTANCE").get(null);
            gh.getMethod("register", ih).invoke(global, handler);
        } catch (Throwable t) { System.out.println("[Orevista/Sort] IPN hotkeys " + t); }
    }

    // ---------------- Orevista's own sort (no IPN) ----------------

    private static String key(ItemStack st) { return ZCreative.itemId(st); }

    private static int compare(ItemStack a, ItemStack b) {
        int c = key(a).compareTo(key(b));
        return c != 0 ? c : Integer.compare(b.getCount(), a.getCount());
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty() && ItemStack.isSameItemSameComponents(a, b);
    }

    /** Joins equal stacks and orders the 27 main slots by item; the hotbar stays as it is (like IPN's default). */
    private static void ownSort(AbstractContainerMenu menu, int main0, int n, boolean creativeDirect) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return;
        ItemStack carried = menu.getCarried();
        if (carried != null && !carried.isEmpty()) return;
        ItemStack[] sim = new ItemStack[n];
        for (int i = 0; i < n; i++) { ItemStack s = menu.getSlot(main0 + i).getItem(); sim[i] = s == null ? ItemStack.EMPTY : s.copy(); }

        if (creativeDirect) {   // creative: write the final arrangement directly
            List<ItemStack> merged = new ArrayList<>();
            for (ItemStack s : sim) {
                if (s.isEmpty()) continue;
                int left = s.getCount();
                for (ItemStack m : merged) {
                    if (left <= 0) break;
                    if (!ItemStack.isSameItemSameComponents(m, s)) continue;
                    int max = menu.getSlot(main0).getMaxStackSize(m);
                    int put = Math.min(left, max - m.getCount());
                    if (put > 0) { m.setCount(m.getCount() + put); left -= put; }
                }
                if (left > 0) merged.add(s.copyWithCount(left));
            }
            merged.sort(ZSort::compare);
            for (int i = 0; i < n; i++) {
                ItemStack want = i < merged.size() ? merged.get(i) : ItemStack.EMPTY;
                Slot sl = menu.getSlot(main0 + i);
                ItemStack cur = sl.getItem();
                if (cur != null && (cur.isEmpty() ? want.isEmpty() : same(cur, want) && cur.getCount() == want.getCount())) continue;
                sl.set(want.copy());
                try { mc.gameMode.handleCreativeModeItemAdd(want.copy(), main0 + i); } catch (Throwable t) { System.out.println("[Orevista/Sort] set " + t); }
            }
            return;
        }

        // survival: the same clicks a player would make, checked against a copy of the slots
        int id = menu.containerId;
        java.util.function.IntConsumer click = s -> mc.gameMode.handleContainerInput(id, main0 + s, 0, ContainerInput.PICKUP, mc.player);
        // 1. join stacks of the same item
        for (int i = 0; i < n; i++) {
            if (sim[i].isEmpty()) continue;
            int max = menu.getSlot(main0 + i).getMaxStackSize(sim[i]);
            for (int j = i + 1; j < n && sim[i].getCount() < max; j++) {
                if (!same(sim[i], sim[j])) continue;
                int move = Math.min(max - sim[i].getCount(), sim[j].getCount());
                click.accept(j); click.accept(i);
                if (move < sim[j].getCount()) click.accept(j);   // the rest goes back
                sim[i] = sim[i].copyWithCount(sim[i].getCount() + move);
                sim[j] = sim[j].getCount() - move <= 0 ? ItemStack.EMPTY : sim[j].copyWithCount(sim[j].getCount() - move);
            }
        }
        // 2. order: bring each wanted item to its place by swapping (never onto the same item, so nothing merges)
        List<ItemStack> want = new ArrayList<>();
        for (ItemStack s : sim) if (!s.isEmpty()) want.add(s);
        want.sort(ZSort::compare);
        for (int t = 0; t < n; t++) {
            ItemStack w = t < want.size() ? want.get(t) : ItemStack.EMPTY;
            if (w.isEmpty()) break;
            if (same(sim[t], w)) continue;
            int s = -1;
            for (int k = t + 1; k < n; k++) if (same(sim[k], w)) { s = k; break; }
            if (s < 0) continue;
            boolean targetFull = !sim[t].isEmpty();
            click.accept(s); click.accept(t);
            if (targetFull) click.accept(s);
            ItemStack tmp = sim[t]; sim[t] = sim[s]; sim[s] = tmp;
        }
    }

    // ---------------- drawing ----------------

    /** The button's icon in a 10 x 10 grid, dark gray like Bedrock's glyphs. (x, y, size in screen pixels.) */
    public static void icon(GuiGraphicsExtractor g, int mode, int x, int y, int size, int col) {
        float u = size / 10f;
        int[][] r;
        if (mode == MOVE_DOWN) r = new int[][] { { 4, 0, 6, 6 }, { 1, 5, 9, 6 }, { 2, 6, 8, 7 }, { 3, 7, 7, 8 }, { 4, 8, 6, 9 }, { 0, 9, 10, 10 } };
        else if (mode == MOVE_UP) r = new int[][] { { 0, 0, 10, 1 }, { 4, 1, 6, 2 }, { 3, 2, 7, 3 }, { 2, 3, 8, 4 }, { 1, 4, 9, 5 }, { 4, 5, 6, 10 } };
        else if (mode == COLUMNS) r = new int[][] { { 0, 0, 2, 10 }, { 4, 0, 6, 10 }, { 8, 0, 10, 10 } };
        else if (mode == ROWS) r = new int[][] { { 0, 0, 10, 2 }, { 0, 4, 10, 6 }, { 0, 8, 10, 10 } };
        // sort: bars getting shorter, and a down arrow
        else r = new int[][] { { 0, 0, 5, 2 }, { 0, 4, 4, 6 }, { 0, 8, 2, 10 }, { 7, 0, 8, 8 }, { 5, 6, 10, 7 }, { 6, 7, 9, 8 }, { 7, 8, 8, 9 } };
        for (int[] q : r) g.fill(x + Math.round(q[0] * u), y + Math.round(q[1] * u), x + Math.round(q[2] * u), y + Math.round(q[3] * u), col);
    }
}
