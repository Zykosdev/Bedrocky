package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Bedrock's enchanting table (enchanting_screen_pocket.json): inventory on the left, the book, the item and lapis slots,
 * the three enchantment buttons and the confirm arrow on the right. Choosing a button selects it, the arrow enchants,
 * like Bedrock. The vanilla screen is kept only to animate and draw the book.
 */
public class ZEnchant extends Screen {
    private final Screen vanilla;
    private final AbstractContainerMenu menu;
    private int gs = 2; private float P = 3;   // pixels per Bedrock unit: exactly height/270 like Bedrock
    private float Wu, Hu;
    private int mxp, myp;
    private int selected = -1;
    private float scroll;
    private ItemStack hovered;
    private String hoverText;
    private final List<int[]> boxes = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private boolean vanillaReady;

    public ZEnchant(Screen vanilla, AbstractContainerMenu menu) {
        super(Component.literal(L.t("Enchanting Table")));
        this.vanilla = vanilla;
        this.menu = menu;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        try { vanilla.init(width, height); vanillaReady = true; } catch (Throwable t) { System.out.println("[Orevista/Enchant] book " + t); }
    }

    @Override
    public void tick() {
        try { if (vanillaReady) vanilla.tick(); } catch (Throwable ignored) {}
        if (selected >= 0 && cost(selected) <= 0) selected = -1;
    }

    // ---------------- helpers ----------------

    private static Object call(Object o, String name, Object... args) {
        if (o == null) return null;
        for (Method m : o.getClass().getMethods())
            if (m.getName().equals(name) && m.getParameterCount() == args.length) { try { return m.invoke(o, args); } catch (Throwable ignored) {} }
        return null;
    }

    private static Object field(Object o, String name) {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (Throwable ignored) {}
        return null;
    }

    private int[] ints(String name) { Object v = field(menu, name); return v instanceof int[] a ? a : new int[3]; }
    private int cost(int i) { return ints("costs")[i]; }
    private int lapisCount() { ItemStack l = menu.getSlot(1).getItem(); return l == null || l.isEmpty() ? 0 : l.getCount(); }
    private int level() { Object v = field(minecraft.player, "experienceLevel"); return v instanceof Integer n ? n : 0; }
    private boolean canAfford(int i) {
        int c = cost(i);
        if (c <= 0) return false;
        if (minecraft.player.hasInfiniteMaterials()) return true;
        return lapisCount() >= i + 1 && level() >= c;
    }

    private int guiScale() {
        try { Object v = call(call(minecraft, "getWindow"), "getGuiScale"); if (v instanceof Number n && n.intValue() > 0) return n.intValue(); } catch (Throwable ignored) {}
        return 2;
    }

    private int px(float u) { return Math.round(u * P); }
    private boolean over(float x0, float y0, float x1, float y1) { return mxp >= px(x0) && mxp < px(x1) && myp >= px(y0) && myp < px(y1); }
    private void fillU(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int c) { g.fill(px(x0), px(y0), px(x1), px(y1), c); }
    private boolean nine(GuiGraphicsExtractor g, String t, float x0, float y0, float x1, float y1) { return ZBrUi.nine(g, t, px(x0), px(y0), px(x1) - px(x0), px(y1) - px(y0), P); }
    private boolean image(GuiGraphicsExtractor g, String t, float x, float y, float w, float h) { return ZBrUi.image(g, t, px(x), px(y), px(x + w) - px(x), px(y + h) - px(y)); }
    private void hit(float x0, float y0, float x1, float y1, Runnable r) { boxes.add(new int[] { px(x0), px(y0), px(x1), px(y1) }); actions.add(r); }

    private void text(GuiGraphicsExtractor g, String s, float x, float cy, int col, boolean center, boolean shadow) {
        int w = font.width(s);
        g.pose().pushMatrix();
        g.pose().translate(px(center ? x - w / 2f : x), px(cy - 4));
        g.pose().scale(P, P);
        g.text(font, s, 0, 0, col, shadow);
        g.pose().popMatrix();
    }

    private void itemAt(GuiGraphicsExtractor g, ItemStack st, float cx, float cy, float size) {
        if (st == null || st.isEmpty()) return;
        int k = Math.max(1, Math.round(size * P / 16f));
        g.pose().pushMatrix();
        g.pose().translate(px(cx) - k * 8, px(cy) - k * 8);
        g.pose().scale(k, k);
        g.item(st, 0, 0);
        g.itemDecorations(font, st, 0, 0, "");
        g.pose().popMatrix();
        if (st.getCount() > 1) { String n = String.valueOf(st.getCount()); text(g, n, cx + size / 2f + 2 - font.width(n), cy + size / 2f - 1, 0xFFFFFFFF, false, true); }
    }

    private void slot(GuiGraphicsExtractor g, int idx, float x, float y, float size, String ghost) {
        Slot sl = menu.getSlot(idx);
        if (!nine(g, "cell_image", x, y, x + size, y + size)) fillU(g, x, y, x + size, y + size, 0xFF8B8B8B);
        boolean hov = over(x, y, x + size, y + size);
        if (hov) { fillU(g, x + 1, y + 1, x + size - 1, y + size - 1, 0xCC62B531); nine(g, "focus_border_white", x, y, x + size, y + size); }
        ItemStack st = sl.getItem();
        if ((st == null || st.isEmpty()) && ghost != null) image(g, ghost, x + size / 2f - 8, y + size / 2f - 8, 16, 16);
        itemAt(g, st, x + size / 2f, y + size / 2f, 24);
        if (hov && st != null && !st.isEmpty()) hovered = st;
        boxes.add(new int[] { px(x), px(y), px(x + size), px(y + size), 1, idx });
        actions.add(null);
    }

    // ---------------- render ----------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
        if (ZSpatial.hooked(this)) return;   // on Spatial GUI's 3D panel: no dark rectangle around it
        g.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        if (minecraft.player == null) return;
        gs = guiScale();
        int wpx = width * gs, hpx = height * gs;
        P = Math.max(1f, Math.min(hpx / 270f, wpx / 440f));
        Wu = wpx / (float) P; Hu = hpx / (float) P;
        ZInventory.setAtlas(16 * Math.max(1, Math.round(24 * P / 16f)));
        mxp = mouseX * gs; myp = mouseY * gs;
        boxes.clear(); actions.clear();
        hovered = null; hoverText = null;
        float[] book = new float[2];
        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        try { draw(g, book); } finally { g.pose().popMatrix(); }
        // the vanilla book (drawn in GUI pixels): its box is (x+14, y+14) to (x+52, y+45)
        if (vanillaReady) try {
            Method m = vanilla.getClass().getDeclaredMethod("extractBook", GuiGraphicsExtractor.class, int.class, int.class);
            m.setAccessible(true);
            int cx = Math.round(px(book[0]) / (float) gs), cy = Math.round(px(book[1]) / (float) gs);
            m.invoke(vanilla, g, cx - 33, cy - 29);
        } catch (Throwable ignored) {}
        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        try { overlay(g); } finally { g.pose().popMatrix(); }
    }

    private void draw(GuiGraphicsExtractor g, float[] bookOut) {
        float W = Wu * 0.85f, H = Hu * 0.85f, x0 = (Wu - W) / 2f, y0 = (Hu - H) / 2f;
        if (!nine(g, "background_panel", x0, y0, x0 + W, y0 + H)) fillU(g, x0, y0, x0 + W, y0 + H, 0xFFC6C6C6);
        // header
        if (!nine(g, "header_bar_2", x0, y0, x0 + W, y0 + 28)) fillU(g, x0, y0, x0 + W, y0 + 28, 0xFFC6C6C6);
        text(g, L.t("Enchanting Table"), x0 + W / 2f, y0 + 14, 0xFF4C4C4C, true, false);
        float cbx = x0 + W - 3 - 18, cby = y0 + 4;
        if (!image(g, over(cbx, cby, cbx + 18, cby + 18) ? "legacy_pocket_close_button_pressed" : "legacy_pocket_close_button_default", cbx, cby, 18, 18)) text(g, "x", cbx + 9, cby + 9, 0xFF4C4C4C, true, false);
        hit(cbx, cby, cbx + 18, cby + 18, this::onClose);

        float ct = y0 + 28, cb = y0 + H, half = W / 2f;
        // left: hotbar then inventory, 7 per row, scrolling
        float lx = x0 + 5, ly = ct + 2, lw = half - 5, lh = cb - ct - 5;
        fillU(g, lx, ly, lx + lw, ly + lh, 0xFF464646);
        int cols = Math.max(1, (int) (lw / 28));
        int rows = (36 + cols - 1) / cols;
        float maxScroll = Math.max(0, rows * 28 - lh);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        g.enableScissor(px(lx), px(ly), px(lx + lw), px(ly + lh));
        for (int i = 0; i < 36; i++) {
            int idx = i < 9 ? 29 + i : 2 + (i - 9);    // combined_hotbar_and_inventory_items
            float sx = lx + (i % cols) * 28, sy = ly + (i / cols) * 28 - scroll;
            if (sy + 28 < ly || sy > ly + lh) continue;
            slot(g, idx, sx, sy, 28, null);
        }
        g.disableScissor();
        if (maxScroll > 0) {
            float th = Math.max(12, lh * lh / (rows * 28)), ty = ly + (lh - th) * scroll / maxScroll;
            if (!nine(g, "ScrollHandle", lx + lw - 6, ty, lx + lw - 1, ty + th)) fillU(g, lx + lw - 6, ty, lx + lw - 1, ty + th, 0xFFC6C6C6);
        }

        // right: book, slots and buttons, confirm
        float rw = half * 0.85f, rx = x0 + half + (half - rw) / 2f, rh = (cb - ct) * 0.95f;
        float top = ct + Math.max(0, (rh - 145) / 2f);
        float bookCx = rx + rw / 2f, bookCy = top + 20;
        bookOut[0] = bookCx; bookOut[1] = bookCy - 3;
        // level under the book
        text(g, String.valueOf(level()), bookCx, top + 40 - 4, 0xFF80FF20, true, true);

        float sy = top + 44;
        slot(g, 0, rx, sy, 32, null);
        slot(g, 1, rx, sy + 35, 32, "lapis");
        float bx = rx + 34, bw = rw - 34;
        int[] clue = ints("enchantClue"), lvl = ints("levelClue");
        long seed = 0;
        try { Object v = call(menu, "getEnchantmentSeed"); if (v instanceof Integer n) seed = n; } catch (Throwable ignored) {}
        for (int i = 0; i < 3; i++) {
            float by = sy + i * 24, by1 = by + 19;
            int c = cost(i);
            boolean afford = canAfford(i), hov = over(bx, by, bx + bw, by1);
            if (!nine(g, "pocket_button_pressed", bx, by, bx + bw, by1)) fillU(g, bx, by, bx + bw, by1, 0xFFB5B5B5);
            if (c > 0) {
                String bg = afford ? (hov ? "enchanting_active_background_with_hover_text" : "enchanting_active_background") : "enchanting_dark_background";
                if (!nine(g, bg, bx, by, bx + bw, by1)) fillU(g, bx, by, bx + bw, by1, afford ? 0xFFA0956B : 0xFF6F6553);
                image(g, (afford ? "dust_selectable_" : "dust_unselectable_") + (i + 1), bx + 1, by + 4, 13, 11);
                runes(g, seed + i, bx + 20, by + 2, bw - 29, afford ? 0xFF8A5E5C : 0xFF685E4A);
                String cs = String.valueOf(c);
                text(g, cs, bx + bw - 3 - font.width(cs), by1 - 2 - 4, afford ? 0xFF80FF20 : 0xFF8A5E5C, false, true);
                if (hov) hoverText = clueText(clue[i], lvl[i], c, afford);
                final int k = i;
                if (afford) hit(bx, by, bx + bw, by1, () -> selected = selected == k ? -1 : k);
                if (selected == i && !nine(g, "pocket_ui_highlight_selected_slot", bx - 1, by - 1, bx + bw + 1, by1 + 1)) {
                    fillU(g, bx - 1, by - 1, bx + bw + 1, by, 0xFFFFFFFF); fillU(g, bx - 1, by1, bx + bw + 1, by1 + 1, 0xFFFFFFFF);
                }
            }
        }
        // confirm button: input item, arrow, enchanted result
        float fy = sy + 67 + 4;
        boolean active = selected >= 0 && canAfford(selected);
        boolean fhov = active && over(rx, fy, rx + rw, fy + 30);
        if (!nine(g, fhov ? "pocket_button_pressed" : "pocket_button_default", rx, fy, rx + rw, fy + 30)) fillU(g, rx, fy, rx + rw, fy + 30, 0xFFD0D0D0);
        ItemStack in = menu.getSlot(0).getItem();
        itemAt(g, in, rx + 5 + 8, fy + 15, 16);
        if (!image(g, active ? "arrow_active" : "arrow_inactive", rx + rw / 2f - 11, fy + 7.5f, 22, 15)) text(g, "->", rx + rw / 2f, fy + 15, active ? 0xFFFFFFFF : 0xFF9A9A9A, true, false);
        if (active && in != null && !in.isEmpty()) {
            itemAt(g, in.copy(), rx + rw - 5 - 8, fy + 15, 16);
            hit(rx, fy, rx + rw, fy + 30, this::enchant);
        }
    }

    private void enchant() {
        int k = selected;
        if (k < 0 || !canAfford(k)) return;
        try {
            Object ok = call(menu, "clickMenuButton", minecraft.player, k);
            if (Boolean.TRUE.equals(ok) || ok == null) minecraft.gameMode.getClass().getMethod("handleInventoryButtonClick", int.class, int.class).invoke(minecraft.gameMode, menu.containerId, k);
        } catch (Throwable t) { System.out.println("[Orevista/Enchant] " + t); }
        selected = -1;
    }

    /** The galactic runes of each button (Java's EnchantmentNames, same seed as the vanilla screen). */
    private void runes(GuiGraphicsExtractor g, long seed, float x, float y, float w, int col) {
        try {
            Class<?> en = Class.forName("net.minecraft.client.gui.screens.inventory.EnchantmentNames");
            Object names = en.getMethod("getInstance").invoke(null);
            en.getMethod("initSeed", long.class).invoke(names, seed);
            Object txt = null;
            for (Method m : en.getMethods()) if (m.getName().equals("getRandomName") && m.getParameterCount() == 2) { txt = m.invoke(names, font, Math.round(w)); break; }
            if (txt == null) return;
            Object lines = null;
            for (Method m : font.getClass().getMethods()) if (m.getName().equals("split") && m.getParameterCount() == 2) { lines = m.invoke(font, txt, Math.round(w)); break; }
            if (!(lines instanceof List<?> l) || l.isEmpty()) return;
            g.pose().pushMatrix();
            g.pose().translate(px(x), px(y + 2));
            g.pose().scale(P, P);
            for (Method m : g.getClass().getMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (m.getName().equals("text") && p.length == 6 && p[1].isInstance(l.get(0))) { m.invoke(g, font, l.get(0), 0, 0, col, false); break; }
            }
            g.pose().popMatrix();
        } catch (Throwable ignored) {}
    }

    /** "Protection I . . . ?" like the vanilla clue. */
    private String clueText(int id, int lvl, int cost, boolean afford) {
        try {
            Object level = minecraft.getClass().getField("level").get(minecraft);
            Object access = call(level, "registryAccess");
            Object key = Class.forName("net.minecraft.core.registries.Registries").getField("ENCHANTMENT").get(null);
            Object reg = call(access, "lookupOrThrow", key);
            Object opt = null;
            for (Method m : reg.getClass().getMethods()) if (m.getName().equals("get") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == int.class) { opt = m.invoke(reg, id); break; }
            if (opt instanceof java.util.Optional<?> o && o.isPresent()) {
                Class<?> ench = Class.forName("net.minecraft.world.item.enchantment.Enchantment");
                Object name = null;
                for (Method m : ench.getMethods()) if (m.getName().equals("getFullname") && m.getParameterCount() == 2) { name = m.invoke(null, o.get(), lvl); break; }
                if (name instanceof Component c) return Component.translatable("container.enchant.clue", c).getString();
            }
        } catch (Throwable ignored) {}
        return afford ? null : L.t("Level ") + cost;
    }

    private void overlay(GuiGraphicsExtractor g) {
        ItemStack c = menu.getCarried();
        if (c != null && !c.isEmpty()) { itemAt(g, c, mxp / (float) P, myp / (float) P, 24); return; }
        List<Object> lines;
        if (hoverText != null) { lines = new ArrayList<>(); lines.add(Component.literal(hoverText)); }
        else if (hovered != null) lines = ZTip.lines(hovered);
        else return;
        ZTip.draw(g, font, lines, P, mxp / (float) P, myp / (float) P, Wu, Hu);
    }

    // ---------------- input ----------------

    private void input(int idx, int button, ContainerInput in) {
        try { minecraft.gameMode.handleContainerInput(menu.containerId, idx, button, in, minecraft.player); } catch (Throwable t) { System.out.println("[Orevista/Enchant] click " + t); }
    }

    private boolean buttonDown;
    private long lastClick;

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        long now = System.currentTimeMillis();
        if (buttonDown && now - lastClick < 400) return true;   // the same press reported twice
        buttonDown = true; lastClick = now;
        double x = e.x() * gs, y = e.y() * gs;
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) {
                if (b.length > 4) {
                    boolean wasEmpty = menu.getCarried().isEmpty();
                    if (e.hasShiftDown()) { if (wasEmpty) input(b[5], 0, ContainerInput.QUICK_MOVE); }
                    else input(b[5], ZInventory.rightButton(e) ? 1 : 0, ContainerInput.PICKUP);
                    pressSlot = wasEmpty && !e.hasShiftDown() && !menu.getCarried().isEmpty() ? b[5] : -1;
                    if (wasEmpty && !menu.getCarried().isEmpty()) origin = b[5];
                } else { Runnable r = actions.get(i); if (r != null) { r.run(); ZSound.click(); } }
                return true;
            }
        }
        if (!menu.getCarried().isEmpty()) {
            if (!inside(x, y)) input(-999, ZInventory.rightButton(e) ? 1 : 0, ContainerInput.PICKUP);
            else putBack();
        }
        return true;
    }

    private int pressSlot = -1;
    private int origin = -1;

    private boolean inside(double x, double y) {
        float W = Wu * 0.85f, H = Hu * 0.85f, x0 = (Wu - W) / 2f, y0 = (Hu - H) / 2f;
        return x >= px(x0) && x < px(x0 + W) && y >= px(y0) && y < px(y0 + H);
    }

    /** A click on the panel (not a slot) puts the held item back where it came from, or in a free slot. */
    private void putBack() {
        ItemStack c = menu.getCarried();
        int target = -1;
        if (origin >= 0) { ItemStack o = menu.getSlot(origin).getItem(); if (o.isEmpty() || ItemStack.isSameItemSameComponents(o, c)) target = origin; }
        if (target < 0) for (int i = 29; i < 38 && target < 0; i++) if (menu.getSlot(i).getItem().isEmpty()) target = i;
        if (target < 0) for (int i = 2; i < 29 && target < 0; i++) if (menu.getSlot(i).getItem().isEmpty()) target = i;
        if (target < 0) { input(-999, 0, ContainerInput.PICKUP); return; }
        input(target, 0, ContainerInput.PICKUP);
        origin = -1;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        buttonDown = false;
        int from = pressSlot;
        pressSlot = -1;
        if (from < 0 || menu.getCarried().isEmpty()) return true;
        double x = e.x() * gs, y = e.y() * gs;
        if (!inside(x, y)) { input(-999, 0, ContainerInput.PICKUP); return true; }   // dragged out: throw it
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (b.length > 4 && x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) { if (b[5] != from) input(b[5], 0, ContainerInput.PICKUP); break; }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) { scroll = Math.max(0, scroll - (float) v * 28); return true; }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k == ZKeys.ESC || k == ZKeys.E) { onClose(); return true; }
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (b.length > 4 && mxp >= b[0] && mxp < b[2] && myp >= b[1] && myp < b[3]) {
                if (k >= 49 && k <= 57) { input(b[5], k - 49, ContainerInput.SWAP); return true; }
                if (k == 70) { input(b[5], 40, ContainerInput.SWAP); return true; }
                if (k == 81) { input(b[5], e.hasControlDown() ? 1 : 0, ContainerInput.THROW); return true; }
            }
        }
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        try { if (minecraft.player != null) minecraft.player.closeContainer(); } catch (Throwable ignored) {}
        minecraft.gui.setScreen(null);
    }
}
