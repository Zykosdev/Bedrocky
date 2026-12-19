package dev.bedrockui.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Bedrock's hotbar (see-through slots with grey frames, white selection) and the item name in a rounded box. */
public final class ZHotbar {
    private ZHotbar() {}

    private static java.lang.reflect.Field timerF, stackF;

    /** Same place and size as Java's hotbar (182 x 22), so hearts and the XP bar still line up. */
    public static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        int W = g.guiWidth(), H = g.guiHeight();
        // Bedrock leaves a small gap under the hotbar (its white selection frame ends right at the screen's edge
        // instead of being cut off): 1 GUI pixel up. Java's hearts and XP bar still fit above it
        int x0 = W / 2 - 91, y0 = H - 23;
        int sel = 0;
        try { sel = p.getInventory().getSelectedSlot(); } catch (Throwable ignored) {}
        // Bedrock's own hotbar textures (hotbar_start_cap, hotbar_0..8, hotbar_end_cap: same 182 x 22 as Java's)
        boolean br = ZBrUi.image(g, "hotbar_start_cap", x0, y0, 1, 22);
        if (br) {
            for (int i = 0; i < 9; i++) ZBrUi.image(g, "hotbar_" + i, x0 + 1 + i * 20, y0, 20, 22);
            ZBrUi.image(g, "hotbar_end_cap", x0 + 181, y0, 1, 22);
        } else {
            g.fill(x0, y0, x0 + 182, y0 + 22, 0xFF1E1E1E);
            for (int i = 0; i < 9; i++) slot(g, x0 + 1 + i * 20, y0 + 1);
        }
        // off hand slot on the left, like Bedrock
        ItemStack off = ItemStack.EMPTY;
        try { off = p.getItemBySlot(EquipmentSlot.OFFHAND); } catch (Throwable ignored) {}
        if (off != null && !off.isEmpty()) {
            int ox = x0 - 29;
            g.fill(ox, y0, ox + 22, y0 + 22, 0xFF1E1E1E);
            slot(g, ox + 1, y0 + 1);
            item(g, mc, off, ox + 3, y0 + 3);
        }
        // selection frame
        int sx = x0 + 1 + sel * 20 - 2, sy = y0 - 1;
        if (br && ZBrUi.image(g, "selected_hotbar_slot", sx, sy, 24, 24)) { items(g, mc, p, x0, y0); return; }
        g.fill(sx - 1, sy - 1, sx + 25, sy + 25, 0xFF000000);
        g.fill(sx, sy, sx + 24, sy + 24, 0xFFDDEBDD);
        g.fill(sx + 1, sy + 1, sx + 23, sy + 23, 0xFFB7CBB7);
        g.fill(sx + 2, sy + 2, sx + 22, sy + 22, 0xFF2A332A);
        g.fill(sx + 3, sy + 3, sx + 21, sy + 21, 0x8C000000);
        items(g, mc, p, x0, y0);
    }

    private static void items(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer p, int x0, int y0) {
        for (int i = 0; i < 9; i++) {
            ItemStack st = ItemStack.EMPTY;
            try { st = p.getInventory().getItem(i); } catch (Throwable ignored) {}
            item(g, mc, st, x0 + 3 + i * 20, y0 + 3);
        }
    }

    private static void slot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 20, y + 20, 0xFF8B8B8B);
        g.fill(x + 1, y + 1, x + 19, y + 19, 0xFF5B5B5B);
        g.fill(x + 2, y + 2, x + 18, y + 18, 0x8C000000);
    }

    private static void item(GuiGraphicsExtractor g, Minecraft mc, ItemStack st, int x, int y) {
        if (st == null || st.isEmpty()) return;
        g.item(st, x, y);
        g.itemDecorations(mc.font, st, x, y);
    }

    /** "Cobblestone" above the hotbar: white text in a rounded, see-through dark box that fades out. */
    public static void name(GuiGraphicsExtractor g, Object hud) {
        try {
            if (timerF == null) {
                timerF = hud.getClass().getDeclaredField("toolHighlightTimer"); timerF.setAccessible(true);
                stackF = hud.getClass().getDeclaredField("lastToolHighlight"); stackF.setAccessible(true);
            }
            int timer = timerF.getInt(hud);
            ItemStack st = (ItemStack) stackF.get(hud);
            if (timer <= 0 || st == null || st.isEmpty()) return;
            Minecraft mc = Minecraft.getInstance();
            String n = st.getHoverName().getString();
            int a = Math.min(255, timer * 256 / 10);
            if (a <= 8) return;
            int W = g.guiWidth(), H = g.guiHeight();
            int w = mc.font.width(n), y = H - 59;
            try { if (!(Boolean) mc.gameMode.getClass().getMethod("canHurtPlayer").invoke(mc.gameMode)) y += 14; } catch (Throwable ignored) {}
            int x = W / 2 - w / 2, pad = 4;
            int bg = ((a * 0x90 / 255) << 24) | 0x2A2A2A;
            int x0 = x - pad, x1 = x + w + pad, y0 = y - 3, y1 = y + 11;
            g.fill(x0 + 1, y0, x1 - 1, y1, bg);
            g.fill(x0, y0 + 1, x0 + 1, y1 - 1, bg);
            g.fill(x1 - 1, y0 + 1, x1, y1 - 1, bg);
            g.text(mc.font, n, x, y, (a << 24) | 0xFFFFFF, false);
        } catch (Throwable t) { /* vanilla name is skipped only when ours drew */ }
    }
}
