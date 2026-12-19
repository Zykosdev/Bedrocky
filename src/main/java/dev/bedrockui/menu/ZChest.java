package dev.bedrockui.menu;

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
 * Bedrock's chest screen (chest_screen.json, classic): the container's name and its grid on top, "Inventory" with the
 * 27 slots and the hotbar below, the close button in the corner. Used for chests, large chests, barrels, ender chests,
 * shulker boxes and any other 9-wide container. Sort / move buttons in Bedrock style (Inventory Profiles Next's
 * actions when it is installed).
 */
public class ZChest extends Screen implements ZSort.TwoSided {
    /** Which Bedrock screen: chest (any 9-wide container), hopper, dispenser / dropper, horse / donkey / llama / nautilus, beacon, villager trading. */
    public static final int CHEST = 0, HOPPER = 1, DISPENSER = 2, MOUNT = 3, BEACON = 4, TRADE = 5;
    private final AbstractContainerMenu menu;
    private final String title;
    private final int rows, MAIN0, HOTBAR0, total, mode;
    private final Object mount;   // the animal of a horse / llama screen

    // root panel W x H: small chest 166, large chest 220 (18 per extra row), hopper 133, beacon 256 x 219
    private int gs = 2; private float P = 3;   // pixels per Bedrock unit: exactly height/270 like Bedrock
    private float Wu = 485, Hu = 273, x0, y0, H, W = 176, lx0;
    private int mx, my, mxp, myp;

    private ItemStack hovered;
    private String btnTip;
    private record Hit(int kind, int index) {}   // kind 1 = slot, 2 = button
    private final List<int[]> boxes = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();

    public ZChest(AbstractContainerMenu menu, Component title) { this(menu, title, CHEST, null); }

    public ZChest(AbstractContainerMenu menu, Component title, int mode, Object mount) {
        super(title == null ? Component.literal(L.t("Chest")) : title);
        this.menu = menu;
        this.mode = mode;
        this.mount = mount;
        String tt = title == null ? L.t("Chest") : title.getString();
        if (mode == HOPPER && tt.equals(Component.translatable("container.hopper").getString())) tt = L.t("Hopper");   // Bedrock's name
        this.title = tt;
        int n = menu.slots.size();
        rows = Math.max(1, Math.min(6, (n - 36) / 9));
        total = mode == CHEST ? rows * 9 : n - 36;
        MAIN0 = total;
        HOTBAR0 = total + 27;
        if (mode == BEACON) W = 256;
    }

    /** Is this a container Orevista's chest screen can show (only 9-wide grids followed by the player's 36 slots)? */
    public static boolean fits(AbstractContainerMenu m) {
        try {
            int n = m.slots.size();
            return n >= 45 && (n - 36) % 9 == 0 && (n - 36) / 9 <= 6;
        } catch (Throwable t) { return false; }
    }

    @Override public boolean isPauseScreen() { return false; }

    // ---------------- layout ----------------

    private int guiScale() {
        try {
            Object w = minecraft.getClass().getMethod("getWindow").invoke(minecraft);
            Object v = w.getClass().getMethod("getGuiScale").invoke(w);
            if (v instanceof Number num && num.intValue() > 0) return num.intValue();
        } catch (Throwable ignored) {}
        return 2;
    }

    private void layout() {
        gs = guiScale();
        int wpx = width * gs, hpx = height * gs;
        P = Math.max(1f, Math.min(hpx / 270f, wpx / 346f));   // the same scale as Orevista's inventory
        Wu = wpx / (float) P;
        Hu = hpx / (float) P;
        H = mode == CHEST ? rows * 18 + 112 : mode == HOPPER ? 133 : mode == BEACON ? 219 : 166;
        float tw = mode == TRADE ? 316 : W;
        float base = Math.round((Wu - tw) / 2f);
        lx0 = base;
        x0 = mode == TRADE ? base + 140 : base;
        y0 = Math.round((Hu - H) / 2f) + (mode == TRADE ? 6 : 0);   // the trade screen's close tab sits on top
    }

    private int px(float u) { return Math.round(u * P); }
    private boolean over(float a, float b, float c, float d) { return mxp >= px(a) && mxp < px(c) && myp >= px(b) && myp < px(d); }
    private void fillU(GuiGraphicsExtractor g, float a, float b, float c, float d, int col) { g.fill(px(a), px(b), px(c), px(d), col); }
    private boolean nine(GuiGraphicsExtractor g, String tex, float a, float b, float c, float d) { return ZBrUi.nine(g, tex, px(a), px(b), px(c) - px(a), px(d) - px(b), P); }
    private boolean image(GuiGraphicsExtractor g, String tex, float a, float b, float w, float h) { return ZBrUi.image(g, tex, px(a), px(b), px(a + w) - px(a), px(b + h) - px(b)); }
    private void hit(float a, float b, float c, float d, Runnable r) { boxes.add(new int[] { px(a), px(b), px(c), px(d) }); actions.add(r); }

    /** Text with its top at y (a Bedrock label), in units. */
    private void label(GuiGraphicsExtractor g, String s, float x, float y, int col, boolean shadow) {
        g.pose().pushMatrix();
        g.pose().translate(px(x), px(y));
        g.pose().scale(P, P);
        g.text(font, s, 0, 0, col, shadow);
        g.pose().popMatrix();
    }

    private void itemAt(GuiGraphicsExtractor g, ItemStack st, float cx, float cy) { itemAt(g, st, cx, cy, 16); }

    private void itemAt(GuiGraphicsExtractor g, ItemStack st, float cx, float cy, float size) {
        if (st == null || st.isEmpty()) return;
        float k = Math.max(1, P) * size / 16f;
        g.pose().pushMatrix();
        g.pose().translate(px(cx) - k * 8, px(cy) - k * 8);
        g.pose().scale(k, k);
        g.item(st, 0, 0);
        g.itemDecorations(font, st, 0, 0, "");
        g.pose().popMatrix();
    }

    private void count(GuiGraphicsExtractor g, ItemStack st, float x1, float y1) {
        if (st == null || st.getCount() <= 1) return;
        String n = String.valueOf(st.getCount());
        label(g, n, x1 - font.width(n), y1 - 8f, 0xFFFFFFFF, true);
    }

    // ---------------- render ----------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        if (ZSpatial.hooked(this)) return;   // on Spatial GUI's 3D panel: no dark rectangle around it
        g.fill(0, 0, width, height, 0x66000000);   // $screen_background_alpha 0.4
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        if (minecraft.player == null) return;
        layout();
        ZInventory.setAtlas(16 * Math.max(1, Math.round(P)));
        mx = mouseX; my = mouseY;
        mxp = mouseX * gs; myp = mouseY * gs;
        boxes.clear(); actions.clear();
        hovered = null; btnTip = null;
        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        try { drawAll(g); } finally { g.pose().popMatrix(); }
    }

    private void panelBg(GuiGraphicsExtractor g, float a, float b, float c, float d) {
        if (!nine(g, "dialog_background_opaque", a, b, c, d)) {
            fillU(g, a, b, c, d, 0xFF000000);
            fillU(g, a + 1, b + 1, c - 1, d - 1, 0xFFC6C6C6);
        }
    }

    private void closeButton(GuiGraphicsExtractor g, float cbx, float cby) {
        boolean ch = over(cbx, cby, cbx + 15, cby + 15);
        if (!image(g, ch ? "close_button_hover_light" : "close_button_default_light", cbx, cby, 15, 15))
            label(g, "x", cbx + 7.5f - font.width("x") / 2f, cby + 3.5f, ch ? 0xFFFFFFFF : 0xFF4C4C4C, false);
    }

    private void drawAll(GuiGraphicsExtractor g) {
        float X1 = x0 + W, Y1 = y0 + H;
        if (mode == TRADE) tradeLeft(g);
        // common_panel: dialog_background_opaque + close button (21 x 21, top right)
        panelBg(g, x0, y0, X1, Y1);
        if (mode != TRADE) {
            closeButton(g, X1 - 21 + 3, y0 + 3);
            hit(X1 - 21, y0, X1, y0 + 21, this::onClose);
        }

        float labelTop = y0 + (rows > 3 ? 10 : 11);
        switch (mode) {
            case HOPPER -> {   // "Item Hopper" and its 5 slots
                labelTop = y0 + 7;
                label(g, title, x0 + 7, labelTop, 0xFF4C4C4C, false);
                for (int i = 0; i < total; i++) slot(g, i, x0 + 43 + i * 18, y0 + 18);
            }
            case DISPENSER -> {   // centred name and its 3 x 3 grid
                labelTop = y0 + 5;
                label(g, title, x0 + 88 - font.width(title) / 2f, labelTop, 0xFF4C4C4C, false);
                for (int i = 0; i < total; i++) slot(g, i, x0 + 61 + (i % 3) * 18, y0 + 15 + (i / 3) * 18);
            }
            case MOUNT -> mountTop(g);
            case BEACON -> beaconTop(g);
            case TRADE -> tradeRight(g);
            default -> {   // top half: the container's name and its grid
                label(g, title, x0 + 7, labelTop, 0xFF4C4C4C, false);
                for (int i = 0; i < total; i++) slot(g, i, x0 + 7 + (i % 9) * 18, y0 + 21 + (i / 9) * 18);
            }
        }

        // bottom half (93 tall): "Inventory", 27 slots, hotbar (the beacon has no label)
        float ix = x0 + (W - 162) / 2f;
        if (mode != BEACON) label(g, L.t("Inventory"), ix, Y1 - 90, 0xFF4C4C4C, false);
        for (int i = 0; i < 27; i++) slot(g, MAIN0 + i, ix + (i % 9) * 18, Y1 - 80 + (i / 9) * 18);
        for (int i = 0; i < 9; i++) slot(g, HOTBAR0 + i, ix + i * 18, Y1 - 23);

        // sort / move buttons: the chest's next to its name (left of the close button), the inventory's next to "Inventory"
        if (ZPrefs.sortButtons) {
            if (mode == CHEST) buttons(g, false, X1 - 22, labelTop + 3.5f - 5);
            if (mode != BEACON) buttons(g, true, ix + 162, Y1 - 91);
        }

        ItemStack c = menu.getCarried();
        if (c != null && !c.isEmpty()) {
            float cu = mxp / (float) P, cv = myp / (float) P;
            itemAt(g, c, cu, cv);
            count(g, c, cu + 9, cv + 9);
        } else if (btnTip != null) tooltip(g, btnTip);
        else if (hovered != null) ZTip.draw(g, font, ZTip.lines(hovered), P, mxp / (float) P, myp / (float) P, Wu, Hu);
    }

    private static Object rcall(Object o, String m, Object... a) {
        if (o == null) return null;
        for (java.lang.reflect.Method k : o.getClass().getMethods())
            if (k.getName().equals(m) && k.getParameterCount() == a.length) { try { return k.invoke(o, a); } catch (Throwable t) { return null; } }
        return null;
    }

    private static String str(Object component) { return component instanceof Component c ? c.getString() : ""; }

    private void send(Object packet) {
        try {
            Object conn = minecraft.getClass().getMethod("getConnection").invoke(minecraft);
            for (java.lang.reflect.Method m : conn.getClass().getMethods())
                if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(packet)) { m.invoke(conn, packet); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Chest] send " + t); }
    }

    /** A light Bedrock text button (trade, help). */
    private void textButton(GuiGraphicsExtractor g, String text, float a, float b, float w, float h, boolean enabled, Runnable r) {
        boolean hov = enabled && over(a, b, a + w, b + h);
        if (!enabled) {
            fillU(g, a, b, a + w, b + h, 0xFF5A5A5A);
            fillU(g, a + 0.5f, b + 0.5f, a + w - 0.5f, b + h - 0.5f, 0xFF757575);
        } else if (!nine(g, hov ? "button_borderless_lighthover" : "button_borderless_light", a, b, a + w, b + h)) {
            fillU(g, a, b, a + w, b + h, 0xFF1E1E1E);
            fillU(g, a + 0.5f, b + 0.5f, a + w - 0.5f, b + h - 0.5f, hov ? 0xFFDCDCDC : 0xFFC6C6C6);
        }
        String t = text;
        if (font.width(t) > w - 4) {   // Bedrock cuts long button text with "..."
            while (t.length() > 1 && font.width(t + "...") > w - 4) t = t.substring(0, t.length() - 1);
            t = t + "...";
        }
        label(g, t, a + w / 2f - font.width(t) / 2f, b + h / 2f - 4, 0xFF4C4C4C, false);
        if (enabled) hit(a, b, a + w, b + h, r);
    }

    // ---------------- horse, donkey, llama, nautilus ----------------

    private boolean active(int idx) {
        Object v = rcall(menu.getSlot(idx), "isActive");
        return !(v instanceof Boolean b) || b;
    }

    /** horse_screen.json: name, saddle / armor slots, the animal in its box, the chest's slots when it has one. */
    private void mountTop(GuiGraphicsExtractor g) {
        label(g, title, x0 + 7, y0 + 7, 0xFF4C4C4C, false);
        String mn = mount == null ? "" : mount.getClass().getName();
        String armorIcon = mn.contains("Llama") ? "empty_llama_slot_carpet" : mn.contains("autilus") ? "empty_nautilus_slot_armor" : "empty_horse_slot_armor";
        boolean sad = total > 0 && active(0), arm = total > 1 && active(1);
        float ex = x0 + 7, ey = y0 + 18;
        if (sad) slot(g, 0, ex, ey, 18, "empty_horse_slot_saddle", false);
        if (arm) slot(g, 1, ex, sad ? ey + 18 : ey, 18, armorIcon, false);
        float bx = x0 + 25, by = y0 + 18;
        if (!nine(g, "pocket_button_pressed", bx, by, bx + 54, by + 54)) fillU(g, bx, by, bx + 54, by + 54, 0xFFB0B0B0);
        if (mount != null) entity(g, mount, bx, by, bx + 54, by + 54);
        int chest = total - 2;
        if (chest > 0) {
            int cols = Math.max(1, chest / 3);
            float cx = x0 + 79, cy = y0 + 18;
            if (!nine(g, "cell_image", cx, cy, cx + 90, cy + 54)) fillU(g, cx, cy, cx + 90, cy + 54, 0xFF8B8B8B);
            for (int i = 0; i < chest; i++) slot(g, 2 + i, cx + (i % cols) * 18, cy + (i / cols) * 18);
        }
    }

    /** The live animal looking at the cursor (vanilla's renderer, in GUI pixels; the same size as Java's horse screen). */
    private void entity(GuiGraphicsExtractor g, Object e, float a, float b, float c, float d) {
        try {
            Class<?> invScreen = Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen");
            g.pose().pushMatrix();
            g.pose().scale(gs, gs);
            int gx0 = Math.round(px(a) / (float) gs), gy0 = Math.round(px(b) / (float) gs), gx1 = Math.round(px(c) / (float) gs), gy1 = Math.round(px(d) / (float) gs);
            int scale = Math.max(4, Math.round(17f * 54 / 52 * P / gs));
            for (java.lang.reflect.Method m : invScreen.getMethods())
                if (m.getName().equals("extractEntityInInventoryFollowsMouse") && m.getParameterCount() == 10) {
                    m.invoke(null, g, gx0, gy0, gx1, gy1, scale, 0.25f, (float) mx, (float) my, e);
                    break;
                }
            g.pose().popMatrix();
        } catch (Throwable t) { try { g.pose().popMatrix(); } catch (Throwable ignored) {} }
    }

    // ---------------- beacon ----------------

    private static final String[] EFFECT_TEX = { "speed_effect", "haste_effect", "resistance_effect", "jump_boost_effect", "strength_effect", "regeneration_effect" };
    private static final int[] EFFECT_TIER = { 0, 0, 1, 1, 2, 3 };
    private static final float[][] EFFECT_POS = { { 43, 18 }, { 67, 18 }, { 43, 43 }, { 67, 43 }, { 55, 68 }, { 134, 43 } };
    private Object[] effects;
    private Object primary, secondary, seenPrimary, seenSecondary;
    private boolean beaconSynced;

    private Object[] effects() {
        if (effects != null) return effects;
        Object[] out = new Object[6];
        try {
            java.util.List<?> lists = (java.util.List<?>) Class.forName("net.minecraft.world.level.block.entity.BeaconBlockEntity").getField("BEACON_EFFECTS").get(null);
            int i = 0;
            for (Object l : lists) for (Object h : (java.util.List<?>) l) if (i < 6) out[i++] = h;
        } catch (Throwable t) {
            try {
                Class<?> me = Class.forName("net.minecraft.world.effect.MobEffects");
                String[] f = { "SPEED", "HASTE", "RESISTANCE", "JUMP_BOOST", "STRENGTH", "REGENERATION" };
                for (int i = 0; i < 6; i++) out[i] = me.getField(f[i]).get(null);
            } catch (Throwable ignored) {}
        }
        return effects = out;
    }

    private int levels() { Object v = rcall(menu, "getLevels"); return v instanceof Number n ? n.intValue() : 0; }

    private String effectName(Object holder) { return str(rcall(rcall(holder, "value"), "getDisplayName")); }

    private String effectTex(Object holder) {
        Object[] e = effects();
        for (int i = 0; i < 6; i++) if (e[i] != null && e[i].equals(holder)) return EFFECT_TEX[i];
        return null;
    }

    /** One of the beacon's 22 x 22 power buttons with its effect's icon. */
    private void beaconButton(GuiGraphicsExtractor g, float x, float y, boolean locked, boolean selected, String icon, String tip, Runnable r) {
        boolean hov = over(x, y, x + 22, y + 22);
        String tex = locked ? "beacon_button_locked" : selected ? "beacon_button_pressed" : hov ? "beacon_button_hover" : "beacon_button_default";
        if (!image(g, tex, x, y, 22, 22)) {
            fillU(g, x, y, x + 22, y + 22, 0xFF000000);
            fillU(g, x + 1, y + 1, x + 21, y + 21, locked ? 0xFF2A2A2A : selected ? 0xFF6A9A3A : hov ? 0xFF5A5A5A : 0xFF3E3E3E);
        }
        if (icon != null && !image(g, icon, x + 2, y + 2, 18, 18) && tip != null) label(g, tip.substring(0, 1), x + 11 - font.width(tip.substring(0, 1)) / 2f, y + 7, 0xFFFFFFFF, true);
        if (icon != null && locked) fillU(g, x + 2, y + 2, x + 20, y + 20, 0x88000000);
        if (hov && tip != null) btnTip = tip;
        if (!locked && r != null) hit(x, y, x + 22, y + 22, r);
    }

    /** beacon_screen.json: both powers' panels, the payment row with confirm / cancel. */
    private void beaconTop(GuiGraphicsExtractor g) {
        Object mp = rcall(menu, "getPrimaryEffect"), ms = rcall(menu, "getSecondaryEffect");
        if (!beaconSynced || !java.util.Objects.equals(mp, seenPrimary) || !java.util.Objects.equals(ms, seenSecondary)) {
            primary = mp; secondary = ms; seenPrimary = mp; seenSecondary = ms; beaconSynced = true;
        }
        int lv = levels();
        Object[] e = effects();
        float ix = x0 + 22, iy = y0 + 4;
        if (!nine(g, "effect_background", ix, iy, ix + 212, iy + 97)) fillU(g, ix, iy, ix + 212, iy + 97, 0xFF2B2B2B);
        if (!nine(g, "middle_strip", ix + 105, iy + 3, ix + 107, iy + 94)) fillU(g, ix + 105, iy + 3, ix + 107, iy + 94, 0xFF5A5A5A);
        String pl = L.t("Primary Power"), sl = L.t("Secondary Power");
        label(g, pl, ix + 52 - font.width(pl) / 2f, iy + 6, 0xFFFFFFFF, true);
        label(g, sl, ix + 158 - font.width(sl) / 2f, iy + 6, 0xFFFFFFFF, true);
        float[][] pyr = { { 8, 18 }, { 8, 43 }, { 8, 68 }, { 148, 18 } };
        for (int i = 0; i < 4; i++) if (!image(g, "pyramid_level_" + (i + 1), ix + pyr[i][0], iy + pyr[i][1], 19, 20)) fillU(g, ix + pyr[i][0] + 4, iy + pyr[i][1] + 8, ix + pyr[i][0] + 15, iy + pyr[i][1] + 18, 0xFF4FBF6F);
        for (int i = 0; i < 6; i++) {
            if (e[i] == null) continue;
            final Object h = e[i];
            int tier = EFFECT_TIER[i];
            if (tier < 3) {
                boolean locked = lv <= tier;
                beaconButton(g, ix + EFFECT_POS[i][0], iy + EFFECT_POS[i][1], locked, h.equals(primary), EFFECT_TEX[i], effectName(h), () -> {
                    primary = h;
                    if (secondary != null && !secondary.equals(e[5])) secondary = null;   // the "level II" power follows the primary
                });
            } else {
                boolean locked = lv < 4 || primary == null;
                beaconButton(g, ix + EFFECT_POS[i][0], iy + EFFECT_POS[i][1], locked, h.equals(secondary), EFFECT_TEX[i], effectName(h), () -> secondary = h);
            }
        }
        if (primary != null) {   // the primary power's level II
            boolean locked = lv < 4;
            final Object pr = primary;
            beaconButton(g, ix + 158, iy + 43, locked, pr.equals(secondary), effectTex(pr), effectName(pr) + " II", () -> secondary = pr);
        }
        // payment row: what pays, the slot, confirm and cancel
        float py = y0 + H / 2f + 8;
        String[] pay = { "minecraft:netherite_ingot", "minecraft:emerald", "minecraft:diamond", "minecraft:gold_ingot", "minecraft:iron_ingot" };
        float ux = x0 + 128 + 8 - 104;
        for (int i = 0; i < 5; i++) {
            itemAt(g, ZInventory.icon(pay[i]), ux + i * 22 + 8, py);
            if (i < 4 && !image(g, "item_seperator", ux + i * 22 + 16, py - 9, 5, 18)) fillU(g, ux + i * 22 + 18, py - 8, ux + i * 22 + 19, py + 8, 0xFF8B8B8B);
        }
        slot(g, 0, x0 + 147, py - 9);
        boolean paid = Boolean.TRUE.equals(rcall(menu, "hasPayment"));
        beaconButton(g, x0 + 176, py - 11, primary == null || !paid, false, "confirm", null, this::confirmBeacon);
        if (primary != null && paid && !image(g, "confirm", x0 + 180, py - 6, 14, 12)) label(g, "✔", x0 + 183, py - 4, 0xFF55FF55, true);
        beaconButton(g, x0 + 202, py - 11, false, false, "cancel", null, this::onClose);
    }

    private void confirmBeacon() {
        try {
            Object pk = Class.forName("net.minecraft.network.protocol.game.ServerboundSetBeaconPacket").getConstructor(java.util.Optional.class, java.util.Optional.class)
                    .newInstance(java.util.Optional.ofNullable(primary), java.util.Optional.ofNullable(secondary));
            send(pk);
        } catch (Throwable t) { System.out.println("[Orevista/Beacon] " + t); }
        onClose();
    }

    // ---------------- villager trading ----------------

    private int sel = -1;
    private float tScroll, tScrollMax;

    private java.util.List<?> offers() {
        Object o = rcall(menu, "getOffers");
        return o instanceof java.util.List<?> l ? l : java.util.List.of();
    }

    private static ItemStack stackOf(Object o) { return o instanceof ItemStack st ? st : ItemStack.EMPTY; }

    /** How many items you carry (and have in the trade slots) that this cost takes. */
    private int have(Object cost) {
        int n = 0;
        for (int i = 0; i < menu.slots.size(); i++) {
            if (i == 2) continue;
            ItemStack st = menu.getSlot(i).getItem();
            if (st != null && !st.isEmpty() && Boolean.TRUE.equals(rcall(cost, "test", st))) n += st.getCount();
        }
        return n;
    }

    private boolean affordable(Object offer) {
        if (Boolean.TRUE.equals(rcall(offer, "isOutOfStock"))) return false;
        ItemStack a = stackOf(rcall(offer, "getCostA"));
        if (!a.isEmpty() && have(rcall(offer, "getItemCostA")) < a.getCount()) return false;
        Object ob = rcall(offer, "getItemCostB");
        if (ob instanceof java.util.Optional<?> op && op.isPresent()) {
            ItemStack b = stackOf(rcall(offer, "getCostB"));
            if (!b.isEmpty() && have(op.get()) < b.getCount()) return false;
        }
        return true;
    }

    private int traderLevel() { Object v = rcall(menu, "getTraderLevel"); return v instanceof Number n ? n.intValue() : 0; }
    private boolean showLevels() { return traderLevel() > 0 && Boolean.TRUE.equals(rcall(menu, "showProgressBar")); }
    private static String levelName(int lv) { return Component.translatable("merchant.level." + lv).getString(); }

    private void selectTrade(int i) {
        sel = i;
        if (ZOrevista.previewing) return;   // a picture in the settings: nothing moves
        rcall(menu, "setSelectionHint", i);
        rcall(menu, "tryMoveItems", i);
        try { send(Class.forName("net.minecraft.network.protocol.game.ServerboundSelectTradePacket").getConstructor(int.class).newInstance(i)); }
        catch (Throwable t) { System.out.println("[Orevista/Trade] " + t); }
    }

    /** The left page (trade_2_screen.json): the trades by level, the next level locked. */
    private void tradeLeft(GuiGraphicsExtractor g) {
        float L0 = lx0;
        // the fold between both pages and the close tab over the right one
        if (!nine(g, "recipe_back_panel", L0 + 132, y0 + 3, L0 + 144, y0 + 163)) fillU(g, L0 + 132, y0 + 3, L0 + 144, y0 + 163, 0xFF555555);
        float tx0 = x0 + 176 - 26, ty0 = y0 - 23;
        if (!nine(g, "toolbar_background", tx0, ty0, x0 + 176, y0 + 5)) fillU(g, tx0, ty0, x0 + 176, y0 + 5, 0xFF484848);
        closeButton(g, tx0 + 5.5f, ty0 + 5.5f);
        hit(tx0, ty0, x0 + 176, y0, this::onClose);
        panelBg(g, L0, y0, L0 + 136, y0 + 166);
        float ax0 = L0 + 5, ay0 = y0 + 5, ax1 = L0 + 131, ay1 = y0 + 161;
        if (!nine(g, "background_with_border", ax0, ay0, ax1, ay1)) {
            fillU(g, ax0, ay0, ax1, ay1, 0xFF1E1E1E);
            fillU(g, ax0 + 0.5f, ay0 + 0.5f, ax1 - 0.5f, ay1 - 0.5f, 0xFF434343);
        }
        java.util.List<?> offs = offers();
        if (sel < 0 && !offs.isEmpty()) selectTrade(0);
        if (sel >= offs.size()) sel = -1;
        int lv = showLevels() ? traderLevel() : 0;
        tScroll = Math.max(0, Math.min(tScrollMax, tScroll));   // clamp before drawing (no jump when scrolling fast past the end)
        float sc = Math.round(tScroll * P) / (float) P;          // whole pixels: rows don't shimmer while moving
        g.enableScissor(px(ax0 + 0.5f), px(ay0 + 0.5f), px(ax1 - 0.5f), px(ay1 - 0.5f));
        float y = ay0 + 1.6f - sc;
        int i = 0;
        int tiers = lv == 0 ? 1 : lv;
        for (int t = 1; t <= tiers; t++) {
            int n = lv == 0 || t == tiers ? offs.size() - i : Math.min(2, offs.size() - i);
            y += 1;
            if (lv > 0) { label(g, L.t("Level") + " " + t + " - " + levelName(t), L0 + 9, y + 2.5f, 0xFFFFFFFF, false); y += 12.1f; }
            for (int k = 0; k < n; k++, i++) { tradeRow(g, offs.get(i), i, L0, y, ay0, ay1); y += 23.3f; }
        }
        if (lv > 0 && lv < 5) {   // the next level: locked (Java does not tell its trades)
            y += 1;
            label(g, L.t("Level") + " " + (lv + 1) + " - " + levelName(lv + 1), L0 + 9, y + 2.5f, 0xFF9A9A9A, false);
            y += 12.1f;
            float rx = L0 + 8.5f;
            fillU(g, rx, y, rx + 118, y + 23, 0xFF757575);
            if (!image(g, "lock", L0 + 63.5f, y + 7.5f, 8, 8)) fillU(g, L0 + 64, y + 8, L0 + 71, y + 15, 0xFF000000);
            y += 23.3f;
        }
        g.disableScissor();
        tScrollMax = Math.max(0, y + sc - ay1 + 2);
    }

    private void tradeRow(GuiGraphicsExtractor g, Object offer, int idx, float L0, float y, float top, float bottom) {
        float rx = L0 + 8.5f, rw = 118, rh = 23;
        if (y + rh < top || y > bottom) return;
        boolean ok = affordable(offer), selected = idx == sel;
        boolean hov = over(rx, Math.max(y, top), rx + rw, Math.min(y + rh, bottom));
        String tex = ok ? (selected ? "button_borderless_lightpressed" : hov ? "button_borderless_lighthover" : "button_borderless_light")
                : (selected ? "button_trade_red_pressed" : "button_trade_red");
        if (!nine(g, tex, rx, y, rx + rw, y + rh))
            fillU(g, rx, y, rx + rw, y + rh, ok ? (selected ? 0xFF8B8B8B : hov ? 0xFFDCDCDC : 0xFFC6C6C6) : (selected ? 0xFF993434 : 0xFFD64747));
        ItemStack a = stackOf(rcall(offer, "getCostA")), b = stackOf(rcall(offer, "getCostB")), r = stackOf(rcall(offer, "getResult"));
        float cy = y + rh / 2f;
        float ax = b.isEmpty() ? L0 + 32.5f : L0 + 31.5f;
        float[] xs = { ax, L0 + 50, L0 + 94.5f };
        ItemStack[] st = { a, b, r };
        for (int k = 0; k < 3; k++) {
            if (st[k].isEmpty()) continue;
            itemAt(g, st[k], xs[k], cy);
            count(g, st[k], xs[k] + 9, cy + 9);
            if (over(xs[k] - 8, cy - 8, xs[k] + 8, cy + 8)) hovered = st[k];
        }
        if (!nine(g, "arrow_dark_right_stretch", L0 + 60, cy - 6.5f, L0 + 76, cy + 6.5f)) fillU(g, L0 + 60, cy - 1, L0 + 74, cy + 1, 0xFF8B8B8B);
        if (Boolean.TRUE.equals(rcall(offer, "isOutOfStock")) && !image(g, "crossout", L0 + 61, cy - 7.5f, 15, 15))
            label(g, "x", L0 + 66, cy - 4, 0xFFFF3030, false);
        final int pick = idx;
        if (idx != sel) hit(rx, Math.max(y, top), rx + rw, Math.min(y + rh, bottom), () -> selectTrade(pick));
    }

    /** The right page: the villager's name and level, its experience bar, the trade slots, Intercambiar and "?". */
    private void tradeRight(GuiGraphicsExtractor g) {
        int lv = traderLevel();
        boolean levels = showLevels();
        String t = title + (levels ? ": " + levelName(lv) : "");
        label(g, t, x0 + 88 - font.width(t) / 2f, y0 + 5, 0xFF4C4C4C, false);
        java.util.List<?> offs = offers();
        Object offer = sel >= 0 && sel < offs.size() ? offs.get(sel) : null;
        if (levels && lv < 5) {   // experience bar: blue what it has, white what this trade would add
            float bx = x0 + 11.5f, by = y0 + 17, bw = 153, bh = 5;
            int xp = rcall(menu, "getTraderXp") instanceof Number n ? n.intValue() : 0;
            int min = 0, max = 1;
            try {
                Class<?> vd = Class.forName("net.minecraft.world.entity.npc.villager.VillagerData");
                min = (Integer) vd.getMethod("getMinXpPerLevel", int.class).invoke(null, lv);
                max = (Integer) vd.getMethod("getMaxXpPerLevel", int.class).invoke(null, lv);
            } catch (Throwable ignored) {}
            float span = Math.max(1, max - min);
            float cur = Math.max(0, Math.min(1, (xp - min) / span));
            int add = offer != null && rcall(offer, "getXp") instanceof Number n2 ? n2.intValue() : 0;
            float fut = Math.max(0, Math.min(1, (xp + add - min) / span));
            if (!nine(g, "experience_bar_empty_blue", bx, by, bx + bw, by + bh)) fillU(g, bx, by, bx + bw, by + bh, 0xFF182026);
            if (fut > 0) {
                g.enableScissor(px(bx), px(by), px(bx + bw * fut), px(by + bh));
                if (!nine(g, "experience_bar_full_white", bx, by, bx + bw, by + bh)) fillU(g, bx, by, bx + bw, by + bh, 0xFFB9B9B9);
                g.disableScissor();
            }
            if (cur > 0) {
                g.enableScissor(px(bx), px(by), px(bx + bw * cur), px(by + bh));
                if (!nine(g, "experience_bar_full_blue", bx, by, bx + bw, by + bh)) fillU(g, bx, by, bx + bw, by + bh, 0xFF4FA8E0);
                g.disableScissor();
            }
            g.enableScissor(px(bx + 5), px(by), px(bx + bw - 5), px(by + bh));
            for (float nx = bx + 5; nx < bx + bw - 5; nx += 11) image(g, "experience_bar_nub_blue", nx, by, 11, 5);
            g.disableScissor();
        }
        boolean hasB = !menu.getSlot(1).getItem().isEmpty()
                || (offer != null && rcall(offer, "getItemCostB") instanceof java.util.Optional<?> op && op.isPresent());
        float sy = y0 + 31.5f;
        slot(g, 0, x0 + 7, sy, 28, null, false);
        if (hasB) slot(g, 1, x0 + 35, sy, 28, null, false);
        float a0 = hasB ? x0 + 63 : x0 + 35, a1 = x0 + 75;
        float mid = (a0 + a1) / 2f;
        if (!nine(g, "arrow_dark_right_stretch", a0, sy + 2, mid + 3, sy + 15)) fillU(g, a0, sy + 7, mid + 3, sy + 9, 0xFF6A6A6A);
        if (!nine(g, "arrow_dark_left_stretch", mid - 3, sy + 13, a1, sy + 26)) fillU(g, mid - 3, sy + 19, a1, sy + 21, 0xFF6A6A6A);
        ItemStack res = menu.getSlot(2).getItem();
        boolean red = offer != null && res.isEmpty() && !affordable(offer);
        slot(g, 2, x0 + 75, sy, 28, null, red);
        if (offer != null && res.isEmpty()) {   // what you would get, faded
            ItemStack ghost = stackOf(rcall(offer, "getResult"));
            itemAt(g, ghost, x0 + 89, sy + 14, 24);
            fillU(g, x0 + 77, sy + 2, x0 + 101, sy + 26, red ? 0x99D94D4D : 0x998B8B8B);
        }
        textButton(g, L.t("Trade"), x0 + 104, y0 + 36.5f, 48, 18, !res.isEmpty(), () -> input(2, 0, ContainerInput.QUICK_MOVE));
        textButton(g, "?", x0 + 151, y0 + 36.5f, 18, 18, true, () -> minecraft.gui.setScreen(new ZEncyclopedia(this, "trading")));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (mode == TRADE) {
            double ex = x * gs, ey = y * gs;
            if (ex >= px(lx0) && ex < px(lx0 + 136) && ey >= px(y0) && ey < px(y0 + 166)) { tScroll = Math.max(0, Math.min(tScrollMax, tScroll - (float) dy * 12)); return true; }
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    /** A Bedrock cell (cell_image) with the green hover and white focus border. */
    private void slot(GuiGraphicsExtractor g, int idx, float x, float y) { slot(g, idx, x, y, 18, null, false); }

    /** A cell of any size (the trade screen's are 28), with an empty-slot picture and Bedrock's red "can't" cell. */
    private void slot(GuiGraphicsExtractor g, int idx, float x, float y, float sz, String emptyIcon, boolean red) {
        Slot sl = menu.getSlot(idx);
        boolean hov = over(x, y, x + sz, y + sz);
        if (!nine(g, red ? "cell_image_red" : "cell_image", x, y, x + sz, y + sz)) {
            fillU(g, x, y, x + sz, y + sz, red ? 0xFFD94D4D : 0xFF8B8B8B);
            fillU(g, x, y, x + sz, y + 1, 0xFF373737); fillU(g, x, y, x + 1, y + sz, 0xFF373737);
            fillU(g, x, y + sz - 1, x + sz, y + sz, 0xFFFFFFFF); fillU(g, x + sz - 1, y, x + sz, y + sz, 0xFFFFFFFF);
        }
        if (hov) {
            fillU(g, x + 1, y + 1, x + sz - 1, y + sz - 1, 0xCC62B531);
            if (!nine(g, "focus_border_white", x, y, x + sz, y + sz)) {
                fillU(g, x, y, x + sz, y + 1, 0xFFFFFFFF); fillU(g, x, y + sz - 1, x + sz, y + sz, 0xFFFFFFFF);
                fillU(g, x, y, x + 1, y + sz, 0xFFFFFFFF); fillU(g, x + sz - 1, y, x + sz, y + sz, 0xFFFFFFFF);
            }
        }
        ItemStack st = sl.getItem();
        if ((st == null || st.isEmpty()) && emptyIcon != null) image(g, emptyIcon, x + 1, y + 1, 16, 16);
        float isz = sz >= 26 ? 24 : 16;
        itemAt(g, st, x + sz / 2f, y + sz / 2f, isz);
        count(g, st, x + sz, y + sz);
        if (hov && st != null && !st.isEmpty()) hovered = st;
        boxes.add(new int[] { px(x), px(y), px(x + sz), px(y + sz), 1, idx });
        actions.add(null);
    }

    /** One side's buttons, right-aligned ending at x1: move all, sort (+ in columns, in rows with IPN). 10 x 10 units. */
    private void buttons(GuiGraphicsExtractor g, boolean player, float x1, float y) {
        int sorts = ZSort.buttons();
        int[] modes = new int[sorts + 1];
        modes[0] = player ? ZSort.MOVE_UP : ZSort.MOVE_DOWN;
        for (int i = 0; i < sorts; i++) modes[i + 1] = i;
        float size = 10, gap = 1.25f, x = x1 - modes.length * size - (modes.length - 1) * gap;
        for (int mode : modes) {
            boolean hov = over(x, y, x + size, y + size);
            if (!nine(g, "recipe_book_button_borderless_light" + (hov ? "hover" : ""), x, y, x + size, y + size)) {
                fillU(g, x, y, x + size, y + size, 0xFF1E1E1E);
                fillU(g, x + 0.5f, y + 0.5f, x + size - 0.5f, y + size - 0.5f, hov ? 0xFFDCDCDC : 0xFFC6C6C6);
            }
            float is = 6, ix = x + 2, iy = y + 2;
            ZSort.icon(g, mode, px(ix), px(iy), px(ix + is) - px(ix), hov ? 0xFF2A2A2A : 0xFF4C4C4C);
            if (hov) btnTip = ZSort.tip(mode);
            final int m = mode;
            hit(x, y, x + size, y + size, () -> {
                if (!menu.getCarried().isEmpty()) return;
                if (m == ZSort.MOVE_UP) ZSort.run(m, menu, true, MAIN0, 36, false);
                else if (m == ZSort.MOVE_DOWN) { if (mode == CHEST) ZSort.run(m, menu, false, 0, total, false); }
                else if (player) ZSort.run(m, menu, true, MAIN0, 27, false);
                else ZSort.run(m, menu, false, 0, total, false);
            });
            x += size + gap;
        }
    }

    private void tooltip(GuiGraphicsExtractor g, String name) {
        int tw = font.width(name);
        float mu = mxp / (float) P, mv = myp / (float) P;
        float x = mu + 6, y = mv - 9;
        if (x + tw + 8 > Wu) x = mu - tw - 14;
        if (!nine(g, "purpleBorder", x, y, x + tw + 8, y + 14)) {
            fillU(g, x, y, x + tw + 8, y + 14, 0xF0100010);
            fillU(g, x + 1, y + 1, x + tw + 7, y + 2, 0xFF2D0B60); fillU(g, x + 1, y + 12, x + tw + 7, y + 13, 0xFF2D0B60);
            fillU(g, x + 1, y + 1, x + 2, y + 13, 0xFF2D0B60); fillU(g, x + tw + 6, y + 1, x + tw + 7, y + 13, 0xFF2D0B60);
        }
        label(g, name, x + 4, y + 3.5f, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseOnPlayerSide() {
        return my * gs >= px(y0 + H - 93);
    }

    // ---------------- input ----------------

    private Hit hitAt(double x, double y) {
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) return b.length > 4 ? new Hit(b[4], b[5]) : new Hit(2, i);
        }
        return null;
    }

    private boolean insideUi(double x, double y) {
        boolean in = x >= px(x0) && x < px(x0 + W) && y >= px(y0) && y < px(y0 + H);
        if (mode == TRADE) in |= x >= px(lx0) && x < px(lx0 + 144) && y >= px(y0) && y < px(y0 + 166)
                || x >= px(x0 + 150) && x < px(x0 + 176) && y >= px(y0 - 23) && y < px(y0);
        return in;
    }

    private void input(int idx, int button, ContainerInput in) {
        try { minecraft.gameMode.handleContainerInput(menu.containerId, idx, button, in, minecraft.player); }
        catch (Throwable t) { System.out.println("[Orevista/Chest] click " + t); }
    }

    private boolean buttonDown;
    private long lastClick, lastSlotClick;
    private int lastSlot = -1;
    private Hit pressHit;
    private int origin = -1;

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (minecraft.player == null) return true;
        long now = System.currentTimeMillis();
        if (buttonDown && now - lastClick < 400) return true;   // the same press reported twice
        buttonDown = true; lastClick = now;
        int button = ZInventory.rightButton(e) ? 1 : 0;
        boolean shift = e.hasShiftDown();
        double ex = e.x() * gs, ey = e.y() * gs;
        Hit h = hitAt(ex, ey);
        if (h == null) {
            if (!insideUi(ex, ey)) { if (!menu.getCarried().isEmpty()) input(-999, button, ContainerInput.PICKUP); }
            else putBack();
            return true;
        }
        if (h.kind == 2) { Runnable r = actions.get(h.index); if (r != null) { r.run(); ZSound.click(); } return true; }
        boolean wasEmpty = menu.getCarried().isEmpty();
        // double click with the same item: gather every stack of it into the hand (Java's double click)
        if (!shift && button == 0 && h.index == lastSlot && now - lastSlotClick < 250 && !wasEmpty) {
            input(h.index, 0, ContainerInput.PICKUP_ALL);
            lastSlot = -1;
            return true;
        }
        lastSlot = h.index; lastSlotClick = now;
        if (shift) { if (wasEmpty) input(h.index, 0, ContainerInput.QUICK_MOVE); return true; }
        input(h.index, button, ContainerInput.PICKUP);
        if (wasEmpty && !menu.getCarried().isEmpty()) origin = h.index;
        pressHit = wasEmpty && !menu.getCarried().isEmpty() ? h : null;
        return true;
    }

    /** A click on the panel lets go of the item: back where it came from, or the first free slot. */
    private void putBack() {
        ItemStack c = menu.getCarried();
        if (c == null || c.isEmpty()) return;
        int target = -1;
        if (origin >= 0 && origin < menu.slots.size()) {
            ItemStack o = menu.getSlot(origin).getItem();
            if (o.isEmpty() || ItemStack.isSameItemSameComponents(o, c)) target = origin;
        }
        if (target < 0)
            for (int i = 0; i < menu.slots.size() && target < 0; i++) if (menu.getSlot(i).getItem().isEmpty()) target = i;
        if (target < 0) { input(-999, 0, ContainerInput.PICKUP); return; }
        input(target, 0, ContainerInput.PICKUP);
        origin = -1;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        buttonDown = false;
        Hit from = pressHit;
        pressHit = null;
        if (from == null || menu.getCarried().isEmpty() || minecraft.player == null) return true;
        double rx = e.x() * gs, ry = e.y() * gs;
        if (!insideUi(rx, ry)) { input(-999, 0, ContainerInput.PICKUP); return true; }   // dragged out: throw it
        Hit to = hitAt(rx, ry);
        if (to == null || to.kind != 1 || to.index == from.index) return true;
        input(to.index, 0, ContainerInput.PICKUP);   // drag and drop
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k == ZKeys.ESC || k == ZKeys.E) { onClose(); return true; }
        Hit h = hitAt(mxp, myp);
        int hb = h != null && h.kind == 1 ? ZKeys.hotbarKey(e) : -1;
        if (hb >= 0) { input(h.index, hb, ContainerInput.SWAP); return true; }   // the hotbar keys (1-9)
        if (h != null && h.kind == 1 && k == ZKeys.F) { input(h.index, 40, ContainerInput.SWAP); return true; }                 // F
        if (h != null && h.kind == 1 && k == ZKeys.Q) { input(h.index, e.hasControlDown() ? 1 : 0, ContainerInput.THROW); return true; } // Q
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        try { if (minecraft.player != null) minecraft.player.closeContainer(); } catch (Throwable ignored) {}
        minecraft.gui.setScreen(null);
    }
}
