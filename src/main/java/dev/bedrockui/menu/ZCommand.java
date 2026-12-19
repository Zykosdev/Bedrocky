package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Bedrock's command block screen (measured on Bedrock at 1920 x 1080, 1 unit = 3.95 px): the 370 x 220 dialog with
 * "Command Block" and the close button; on the left the block type (Impulse / Chain / Repeat), its condition
 * and redstone as Bedrock's drop-down lists, and "Cancel"; on the right "Command Input" with the full-screen
 * editor button, the target selectors, "Previous Output" and the last output, then a summary. Closing saves (like
 * Bedrock); Cancel closes without saving. Bedrock-only settings Java does not have (hover note, delay, run on the
 * first tick) are left out. The minecart with a command block shows only the command and its output.
 */
public class ZCommand extends Screen {
    private final Object block;     // CommandBlockEntity, or null
    private final Object minecart;  // MinecartCommandBlock, or null
    private String command = "", origCommand;
    private int mode;               // 0 impulse (REDSTONE), 1 chain (SEQUENCE), 2 repeat (AUTO)
    private boolean conditional, automatic, track = true;
    private int origMode; private boolean origCond, origAuto, origTrack;
    private boolean edited, loaded, full, cmdFocus, cancelled;
    private int open = -1;          // the open drop-down: 0 type, 1 condition, 2 redstone
    private float rScroll, rMax;

    private int gs = 2; private float P = 3;
    private float Wu = 485, Hu = 273, x0, y0;
    private int mxp, myp;
    private String tip;
    private final List<int[]> boxes = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();

    private static final String[] MODE_ENUM = { "REDSTONE", "SEQUENCE", "AUTO" };
    private static final int[] MODE_COLOR = { 0xFFE28649, 0xFF54C2A6, 0xFF9C7CE0 };
    private static final String[] MODE_ICON = { "minecraft:command_block", "minecraft:chain_command_block", "minecraft:repeating_command_block" };

    private ZCommand(Object block, Object minecart) {
        super(Component.literal(L.t("Command Block")));
        this.block = block;
        this.minecart = minecart;
        read();
    }

    /** Orevista's screen for the game's command block screens, or null. */
    public static Screen replace(Screen java) {
        try {
            String n = java.getClass().getName();
            Object be = null, cart = null;
            for (java.lang.reflect.Field f : java.getClass().getDeclaredFields()) {
                f.setAccessible(true);
                if (f.getName().equals("autoCommandBlock")) be = f.get(java);
                if (f.getName().equals("minecart")) cart = f.get(java);
            }
            if (n.endsWith(".CommandBlockEditScreen") && be != null) return new ZCommand(be, null);
            if (n.endsWith(".MinecartCommandBlockEditScreen") && cart != null) return new ZCommand(null, cart);
        } catch (Throwable t) { System.out.println("[Orevista/Command] " + t); }
        return null;
    }

    /** For the settings' preview: a command block that only exists for the picture. */
    public static Screen preview(Object be) { return new ZCommand(be, null); }

    private static Object rcall(Object o, String m, Object... a) {
        if (o == null) return null;
        for (Method k : o.getClass().getMethods())
            if (k.getName().equals(m) && k.getParameterCount() == a.length) { try { return k.invoke(o, a); } catch (Throwable t) { return null; } }
        return null;
    }

    private Object base() { return block != null ? rcall(block, "getCommandBlock") : rcall(minecart, "getCommandBlock"); }

    /** Reads the block (again while nothing was changed: its data comes from the server a moment after opening). */
    private void read() {
        Object b = base();
        String c = String.valueOf(rcall(b, "getCommand") == null ? "" : rcall(b, "getCommand"));
        command = c;
        track = !Boolean.FALSE.equals(rcall(b, "isTrackOutput"));
        if (block != null) {
            Object m = rcall(block, "getMode");
            String mn = String.valueOf(m);
            mode = mn.equals("SEQUENCE") ? 1 : mn.equals("AUTO") ? 2 : 0;
            conditional = Boolean.TRUE.equals(rcall(block, "isConditional"));
            automatic = Boolean.TRUE.equals(rcall(block, "isAutomatic"));
        }
        origCommand = command; origMode = mode; origCond = conditional; origAuto = automatic; origTrack = track;
        loaded = !c.isEmpty();
    }

    @Override public boolean isPauseScreen() { return false; }

    /** 26.x only sends typed letters to a screen that says it takes text. */
    public boolean isInputCaptured() { return cmdFocus; }

    // ---------------- layout & drawing helpers ----------------

    private void layout() {
        try {
            Object w = minecraft.getClass().getMethod("getWindow").invoke(minecraft);
            Object v = w.getClass().getMethod("getGuiScale").invoke(w);
            gs = v instanceof Number num && num.intValue() > 0 ? num.intValue() : 2;
        } catch (Throwable t) { gs = 2; }
        int wpx = width * gs, hpx = height * gs;
        P = Math.max(1f, Math.min(hpx / 240f, wpx / 385f));   // exact, the same size on every screen
        Wu = wpx / (float) P; Hu = hpx / (float) P;
        x0 = Math.round((Wu - 370) / 2f);
        y0 = Math.round((Hu - 220) / 2f);
    }

    private int px(float u) { return Math.round(u * P); }
    private boolean over(float a, float b, float c, float d) { return mxp >= px(a) && mxp < px(c) && myp >= px(b) && myp < px(d); }
    private void fillU(GuiGraphicsExtractor g, float a, float b, float c, float d, int col) { g.fill(px(a), px(b), px(c), px(d), col); }
    private boolean nine(GuiGraphicsExtractor g, String tex, float a, float b, float c, float d) { return ZBrUi.nine(g, tex, px(a), px(b), px(c) - px(a), px(d) - px(b), P); }
    private boolean image(GuiGraphicsExtractor g, String tex, float a, float b, float w, float h) { return ZBrUi.image(g, tex, px(a), px(b), px(a + w) - px(a), px(b + h) - px(b)); }
    private void hit(float a, float b, float c, float d, Runnable r) { boxes.add(new int[] { px(a), px(b), px(c), px(d) }); actions.add(r); }

    /** An item's picture size units big with its top left at (x, y). */
    private void itemIcon(GuiGraphicsExtractor g, String id, float x, float y, float size) {
        net.minecraft.world.item.ItemStack st = ZInventory.icon(id);
        if (st == null || st.isEmpty()) return;
        float k = P * size / 16f;
        g.pose().pushMatrix();
        g.pose().translate(px(x), px(y));
        g.pose().scale(k, k);
        g.item(st, 0, 0);
        g.pose().popMatrix();
    }

    /** Text with its top at y, in units (the game's font, 1 font pixel = 1 unit). */
    private void label(GuiGraphicsExtractor g, String s, float x, float y, int col) {
        g.pose().pushMatrix();
        g.pose().translate(px(x), px(y));
        g.pose().scale(P, P);
        g.text(font, s, 0, 0, col, false);
        g.pose().popMatrix();
    }

    private String fit(String s, float w) {
        if (font.width(s) <= w) return s;
        String t = s;
        while (t.length() > 1 && font.width(t + "...") > w) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    private List<String> wrap(String s, float w) {
        List<String> out = new ArrayList<>();
        for (String para : s.split("\n", -1)) {
            String cur = "";
            for (String word : para.split(" ", -1)) {
                String next = cur.isEmpty() ? word : cur + " " + word;
                if (font.width(next) > w && !cur.isEmpty()) { out.add(cur); cur = word; }
                else cur = next;
                while (font.width(cur) > w && cur.length() > 1) {   // a word longer than the line
                    int k = cur.length();
                    while (k > 1 && font.width(cur.substring(0, k)) > w) k--;
                    out.add(cur.substring(0, k)); cur = cur.substring(k);
                }
            }
            out.add(cur);
        }
        return out;
    }

    /** Bedrock's light button: light grey with a dark lip at the bottom (darker while pressed / hovered). */
    private void button(GuiGraphicsExtractor g, float a, float b, float c, float d, boolean enabled) {
        boolean hov = enabled && over(a, b, c, d);
        fillU(g, a, b, c, d, 0xFF1E1E1E);
        fillU(g, a + 0.5f, b + 0.5f, c - 0.5f, d - 0.5f, enabled ? 0xFF656465 : 0xFF3C3C3C);
        fillU(g, a + 0.5f, b + 0.5f, c - 0.5f, d - 2.5f, !enabled ? 0xFF5A5A5A : hov ? 0xFFDCDCDC : 0xFFC6C6C6);
    }

    /** Bedrock's dark text box: grey with a light line along the bottom. */
    private void box(GuiGraphicsExtractor g, float a, float b, float c, float d, boolean focus) {
        fillU(g, a, b, c, d, focus ? 0xFFFFFFFF : 0xFF1E1E1E);
        fillU(g, a + 0.5f, b + 0.5f, c - 0.5f, d - 0.5f, 0xFFB2B2B2);
        fillU(g, a + 0.5f, b + 0.5f, c - 0.5f, d - 1.5f, 0xFF5E5E5E);
    }

    /** Bedrock's classic switch: on = knob right with "I", off = knob left with "O". */
    private void toggle(GuiGraphicsExtractor g, float x, float y, boolean on, Runnable r) {
        ZToggle.draw(g, px(x), px(y - 0.5f), px(x + 24), px(y + 13), on, false);
        hit(x, y - 1, x + 24, y + 13.5f, r);
    }

    // ---------------- render ----------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        g.fill(0, 0, width, height, 0x66000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        layout();
        if (!edited && !loaded) read();   // the block's data arrives a moment after the screen opens
        if (cmdFocus && !ZOrevista.previewing) ZInput.want(this, true);
        mxp = mouseX * gs; myp = mouseY * gs;
        boxes.clear(); actions.clear(); tip = null;
        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        try { if (full) drawFull(g); else drawAll(g); } finally { g.pose().popMatrix(); }
    }

    private void frame(GuiGraphicsExtractor g) {
        float X1 = x0 + 370, Y1 = y0 + 220;
        if (!nine(g, "dialog_background_opaque", x0, y0, X1, Y1)) {
            fillU(g, x0, y0, X1, Y1, 0xFF000000);
            fillU(g, x0 + 1, y0 + 1, X1 - 1, Y1 - 1, 0xFFC6C6C6);
        }
        String t = L.t("Command Block");
        label(g, t, x0 + 185 - font.width(t) / 2f, y0 + 7.5f, 0xFF4C4C4C);
    }

    private void closeX(GuiGraphicsExtractor g) {
        float cbx = x0 + 370 - 19, cby = y0 + 3.5f;
        boolean ch = over(cbx, cby, cbx + 15, cby + 15);
        if (!image(g, ch ? "close_button_hover_light" : "close_button_default_light", cbx, cby, 15, 15))
            label(g, "x", cbx + 7.5f - font.width("x") / 2f, cby + 3.5f, ch ? 0xFF000000 : 0xFF4C4C4C);
        hit(cbx, cby, cbx + 15, cby + 15, this::onClose);
    }

    private void panel(GuiGraphicsExtractor g, float a, float b, float c, float d) {
        fillU(g, a, b, c, d, 0xFF2A2A2A);
        fillU(g, a + 1, b + 1, c - 1, d - 1, 0xFF090909);
    }

    private String modeName(int m) { return m == 1 ? L.t("Chain") : m == 2 ? L.t("Repeat") : L.t("Impulse"); }
    private String condName(boolean c) { return c ? L.t("Conditional") : L.t("Unconditional"); }
    private String redName(boolean a) { return a ? L.t("Always on") : L.t("Needs Redstone"); }

    private void drawAll(GuiGraphicsExtractor g) {
        frame(g);
        closeX(g);
        float LX0 = x0 + 4.5f, LX1 = x0 + 147.5f, PY0 = y0 + 21, PY1 = y0 + 213.5f, RX0 = x0 + 151.5f, RX1 = x0 + 364;
        panel(g, RX0, PY0, RX1, PY1);
        drawRight(g, RX0, PY0, RX1, PY1);
        if (block != null) {
            panel(g, LX0, PY0, LX1, PY1);
            drawLeft(g, LX0, PY0, LX1, PY1);
        } else {   // minecart: only its command
            panel(g, LX0, PY0, LX1, PY1);
            float by = PY1 - 32;
            button(g, LX0 + 4, by, LX1 - 4, by + 28, true);
            String c = L.t("Cancel");
            label(g, c, (LX0 + LX1) / 2f - font.width(c) / 2f, by + 9.5f, 0xFF4C4C4C);
            hit(LX0 + 4, by, LX1 - 4, by + 28, () -> { cancelled = true; onClose(); });
        }
        if (tip != null) {
            float mu = mxp / (float) P, mv = myp / (float) P, tw = font.width(tip);
            fillU(g, mu + 6, mv - 9, mu + 14 + tw, mv + 5, 0xF0100010);
            label(g, tip, mu + 10, mv - 5.5f, 0xFFFFFFFF);
        }
    }

    /** The left page: block type, condition, redstone (Bedrock's drop-downs) and "Cancel". */
    private void drawLeft(GuiGraphicsExtractor g, float a, float b, float c, float d) {
        float fx0 = a + 3.5f, fx1 = c - 3.5f;
        float y = b + 6;
        label(g, L.t("Block Type:"), fx0, y, 0xFFFFFFFF);
        float ty = y + 13;
        y = ty + 28 + 8;
        label(g, L.t("Condition:"), fx0, y, 0xFFFFFFFF);
        float cy = y + 13;
        y = cy + 28 + 8;
        label(g, L.t("Redstone:"), fx0, y, 0xFFFFFFFF);
        float ry = y + 13;
        float by = d - 32;
        // closed drop-downs first, the open one drawn last so it covers what is under it
        if (open != 0) dropdown(g, fx0, ty, fx1, 0, true);
        if (open != 1) dropdown(g, fx0, cy, fx1, 1, false);
        if (open != 2) dropdown(g, fx0, ry, fx1, 2, false);
        button(g, fx0, by, fx1, by + 28, true);
        String cn = L.t("Cancel");
        label(g, cn, (fx0 + fx1) / 2f - font.width(cn) / 2f, by + 9.5f, 0xFF4C4C4C);
        hit(fx0, by, fx1, by + 28, () -> { cancelled = true; onClose(); });
        if (open >= 0) list(g, fx0, open == 0 ? ty : open == 1 ? cy : ry, fx1, open);
    }

    private void dropdown(GuiGraphicsExtractor g, float a, float y, float c, int which, boolean typeStyle) {
        button(g, a, y, c, y + 28, true);
        float tx = a + 10;
        String t; int col = 0xFF4C4C4C;
        if (which == 0) {
            itemIcon(g, MODE_ICON[mode], a + 10, y + 5.5f, 17);
            tx = a + 31;
            t = modeName(mode); col = MODE_COLOR[mode];
        } else t = which == 1 ? condName(conditional) : redName(automatic);
        t = fit(t, c - tx - 18);
        label(g, t, tx, y + 9.5f, col);
        // Bedrock: the block type's arrow points right, the others down
        float ax = c - 14, ay = y + 12;
        if (typeStyle) { for (int i = 0; i < 5; i++) fillU(g, ax + i * 0.8f, ay - 4 + i, ax + i * 0.8f + 1, ay + 5 - i, 0xFF4C4C4C); }
        else { for (int i = 0; i < 5; i++) fillU(g, ax - 4 + i, ay - 1 + i, ax + 6 - i, ay + i, 0xFF4C4C4C); }
        hit(a, y, c, y + 28, () -> open = open == which ? -1 : which);
    }

    /** An open drop-down: the choices with Bedrock's square radio buttons, the chosen one darker. */
    private void list(GuiGraphicsExtractor g, float a, float y, float c, int which) {
        String[] opts = which == 0 ? new String[] { modeName(0), modeName(1), modeName(2) }
                : which == 1 ? new String[] { L.t("Conditional"), L.t("Unconditional") }
                : new String[] { L.t("Always on"), L.t("Needs Redstone") };
        int chosen = which == 0 ? mode : which == 1 ? (conditional ? 0 : 1) : (automatic ? 0 : 1);
        float rh = 17.2f, h = opts.length * rh + 17;
        fillU(g, a, y, c, y + h, 0xFFE8E8E8);
        fillU(g, a + 0.5f, y + 0.5f, c - 0.5f, y + h - 0.5f, 0xFF757575);
        for (int i = 0; i < opts.length; i++) {
            float ry = y + 1 + i * rh;
            boolean hov = over(a, ry, c, ry + rh);
            if (i == chosen) fillU(g, a + 0.5f, ry, c - 0.5f, ry + rh, 0xFF4A484A);
            else if (hov) fillU(g, a + 0.5f, ry, c - 0.5f, ry + rh, 0xFF858585);
            float bx = a + 4, byy = ry + rh / 2f - 4.5f;
            fillU(g, bx, byy, bx + 9, byy + 9, 0xFF1E1E1E);
            fillU(g, bx + 1, byy + 1, bx + 8, byy + 8, 0xFF4A4A4A);
            if (i == chosen) { fillU(g, bx + 1.5f, byy + 1.5f, bx + 7.5f, byy + 7.5f, 0xFFC2C2C2); fillU(g, bx + 2.5f, byy + 2.5f, bx + 6.5f, byy + 6.5f, 0xFF9A9A9A); }
            label(g, fit(opts[i], c - a - 22), a + 18, ry + rh / 2f - 4, 0xFFFFFFFF);
            final int k = i;
            hit(a, ry, c, ry + rh, () -> {
                if (which == 0) mode = k; else if (which == 1) conditional = k == 0; else automatic = k == 0;
                edited = true; open = -1;
            });
        }
        hit(a, y + opts.length * rh + 1, c, y + h, () -> open = -1);
    }

    /** The right page: command box, selectors, "Previous Output", the last output and a summary (scrolls). */
    private void drawRight(GuiGraphicsExtractor g, float a, float b, float c, float d) {
        rScroll = Math.max(0, Math.min(rMax, rScroll));
        float sc = Math.round(rScroll * P) / (float) P;
        g.enableScissor(px(a + 1), px(b + 1), px(c - 1), px(d - 1));
        float x = a + 3.5f, y = b + 5.5f - sc, x1 = c - 13;
        label(g, L.t("Command Input"), x, y, 0xFFFFFFFF);
        y += 10.5f;
        float fy = y;
        box(g, x, fy, x1 - 59, fy + 28, cmdFocus);
        String shown = command + (cmdFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        boolean ph = command.isEmpty() && !cmdFocus;
        if (ph) shown = "";
        while (font.width(shown) > x1 - 59 - x - 8 && shown.length() > 1) shown = shown.substring(1);
        ZSel.mark(g, this, cmdFocus, font, shown, command, px(x + 4), px(fy + 10), P);
        label(g, shown, x + 4, fy + 10, 0xFFFFFFFF);
        hit(x, fy, x1 - 59, fy + 28, () -> cmdFocus = true);
        // full-screen editor and command help buttons
        float bx = x1 - 57.5f;
        button(g, bx, fy, bx + 27, fy + 28, true);
        if (!image(g, "enable_editor", bx + 5.5f, fy + 4, 16, 16)) { fillU(g, bx + 8, fy + 7, bx + 19, fy + 18, 0xFF4C4C4C); fillU(g, bx + 9, fy + 8, bx + 18, fy + 17, 0xFFC6C6C6); }
        if (over(bx, fy, bx + 27, fy + 28)) tip = L.t("Full editor");
        hit(bx, fy, bx + 27, fy + 28, () -> { full = true; cmdFocus = true; });
        float bx2 = bx + 29.5f;
        button(g, bx2, fy, bx2 + 27, fy + 28, true);
        if (!image(g, "plus", bx2 + 8, fy + 7.5f, 11, 11)) {
            fillU(g, bx2 + 11.5f, fy + 6.5f, bx2 + 15.5f, fy + 19.5f, 0xFF4C4C4C);
            fillU(g, bx2 + 7, fy + 11, bx2 + 20, fy + 15, 0xFF4C4C4C);
        }
        if (over(bx2, fy, bx2 + 27, fy + 28)) tip = L.t("Add @p");
        hit(bx2, fy, bx2 + 27, fy + 28, () -> { cmdFocus = true; if (command.length() < 32000) { command += (command.isEmpty() || command.endsWith(" ") ? "" : " ") + "@p"; edited = true; } });
        y = fy + 34;
        String[][] sel = { { "@s", L.t("yourself") }, { "@p", L.t("nearest player") }, { "@r", L.t("random player") },
                { "@a", L.t("all players") }, { "@e", L.t("all entities") }, { "@n", L.t("nearest entity") } };
        for (String[] s : sel) { label(g, s[0] + " = " + s[1], x + 6, y, 0xFFFFFFFF); y += 12.15f; }
        y += 2;
        toggle(g, x + 3, y, track, () -> { track = !track; edited = true; });
        label(g, L.t("Previous Output"), x + 31, y + 2.5f, 0xFFFFFFFF);
        y += 16;
        // the last output
        String out = "-";
        Object lo = track ? rcall(base(), "getLastOutput") : null;
        if (lo instanceof Component comp && !comp.getString().isEmpty()) out = comp.getString();
        List<String> lines = wrap(out, x1 - x - 8);
        float oh = Math.max(56, lines.size() * 10 + 8);
        box(g, x, y, x1, y + oh, false);
        float ly = y + 5;
        for (String l : lines) { label(g, l, x + 4, ly, 0xFFFFFFFF); ly += 10; }
        y += oh + 6;
        if (block != null) {   // summary, like Bedrock
            String t1 = L.t("Block Type:") + " ";
            label(g, t1, x + 6, y, 0xFFFFFFFF);
            label(g, modeName(mode), x + 6 + font.width(t1), y, MODE_COLOR[mode]);
            y += 12.15f;
            label(g, L.t("Condition:") + " " + condName(conditional), x + 6, y, 0xFFFFFFFF); y += 12.15f;
            label(g, L.t("Redstone:") + " " + redName(automatic), x + 6, y, 0xFFFFFFFF); y += 12.15f;
        }
        g.disableScissor();
        rMax = Math.max(0, y + sc - d + 4);
        // scrollbar (Bedrock: light thumb in a dark track)
        float sx = c - 8, st = b + 4, sb = d - 4;
        fillU(g, sx, st, sx + 3, sb, 0xFF434343);
        float view = d - b, total = view + rMax;
        float th = Math.max(12, (sb - st) * view / total), tt = st + (sb - st - th) * (rMax <= 0 ? 0 : rScroll / rMax);
        fillU(g, sx, tt, sx + 3, tt + th, 0xFFC6C6C6);
    }

    /** The big editor (Bedrock's expand button): the whole dialog is the command box. */
    private void drawFull(GuiGraphicsExtractor g) {
        frame(g);
        float X1 = x0 + 370;
        float bx = X1 - 38, by = y0 + 3;
        button(g, bx, by, bx + 16, by + 16, true);
        if (!image(g, "enable_editor", bx + 2, by + 1.5f, 12, 12)) fillU(g, bx + 4, by + 4, bx + 12, by + 12, 0xFF4C4C4C);
        hit(bx, by, bx + 16, by + 16, () -> full = false);
        boolean mh = over(X1 - 19, y0 + 3, X1 - 3, y0 + 19);
        if (!image(g, mh ? "minimizeHover" : "minimize", X1 - 19, y0 + 3, 16, 16)) label(g, "-", X1 - 13, y0 + 7.5f, 0xFF4C4C4C);
        else if (mh) image(g, "minimize", X1 - 19, y0 + 3, 16, 16);
        hit(X1 - 19, y0 + 3, X1 - 3, y0 + 19, () -> full = false);
        float a = x0 + 6, b = y0 + 21, c = X1 - 6, d = y0 + 213.5f;
        fillU(g, a, b, c, d, 0xFF1E1E1E);
        fillU(g, a + 1, b + 1, c - 1, d - 1, 0xFF5E5E5E);
        if (command.isEmpty() && !cmdFocus) label(g, L.t("Enter your command input here"), a + 4, b + 6, 0xFFB0B0B0);
        else {
            String txt = command + (cmdFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
            List<String> lines = wrap(txt, c - a - 10);
            int maxL = (int) ((d - b - 10) / 10);
            int start = Math.max(0, lines.size() - maxL);
            float ly = b + 6;
            for (int i = start; i < lines.size(); i++) {
                if (ZSel.on(this)) fillU(g, a + 3, ly - 1, a + 5 + font.width(lines.get(i)), ly + 9, ZSel.COLOR);
                label(g, lines.get(i), a + 4, ly, 0xFFFFFFFF); ly += 10;
            }
        }
        hit(a, b, c, d, () -> cmdFocus = true);
    }

    // ---------------- input ----------------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();
        double ex = e.x() * gs, ey = e.y() * gs;
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] bx = boxes.get(i);
            if (ex >= bx[0] && ex < bx[2] && ey >= bx[1] && ey < bx[3]) {
                boolean wasField = cmdFocus;
                if (open >= 0 && !isListAction(i)) { open = -1; }
                cmdFocus = false;
                actions.get(i).run();
                if (!cmdFocus && wasField) ZInput.want(this, false);
                ZSound.click();
                return true;
            }
        }
        open = -1;
        cmdFocus = false;
        return true;
    }

    private boolean isListAction(int i) { return true; }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        rScroll = Math.max(0, Math.min(rMax, rScroll - (float) dy * 12));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (cmdFocus) {
            if (ZSel.key(e, this, () -> command, v -> { command = v; edited = true; })) return true;
            if (k == ZKeys.V && e.hasControlDown()) {
                String clip = ZSel.paste();
                if (command.length() + clip.length() <= 32000) { command += clip; edited = true; }
                return true;
            }
            if (k == ZKeys.BACKSPACE) { if (!command.isEmpty()) { command = command.substring(0, command.offsetByCodePoints(command.length(), -1)); edited = true; } return true; }
            if (k == ZKeys.ESC) { if (full) full = false; else { cmdFocus = false; ZInput.want(this, false); } return true; }
            if (ZKeys.enter(k)) { if (full) full = false; else { cmdFocus = false; ZInput.want(this, false); } return true; }
            return true;
        }
        if (open >= 0 && k == ZKeys.ESC) { open = -1; return true; }
        if (full && k == ZKeys.ESC) { full = false; return true; }
        if (k == ZKeys.ESC || k == ZKeys.E) { onClose(); return true; }
        return super.keyPressed(e);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (!cmdFocus) return false;
        int cp;
        try { cp = e.codepoint(); } catch (Throwable t) { return true; }
        if (cp < 32 || cp == 127 || cp == 167) return true;
        ZSel.typed(this, v -> command = v);
        if (command.length() < 32000) { command += new String(Character.toChars(cp)); edited = true; }
        return true;
    }

    /** Sends the changes like Java's "Done" (only when something changed). */
    private void save() {
        if (ZOrevista.previewing) return;
        boolean changed = !command.equals(origCommand) || mode != origMode || conditional != origCond || automatic != origAuto || track != origTrack;
        if (!changed) return;
        try {
            Object pk;
            if (block != null) {
                Class<?> modeC = Class.forName("net.minecraft.world.level.block.entity.CommandBlockEntity$Mode");
                Object m = modeC.getMethod("valueOf", String.class).invoke(null, MODE_ENUM[mode]);
                Object pos = rcall(block, "getBlockPos");
                pk = null;
                for (java.lang.reflect.Constructor<?> k : Class.forName("net.minecraft.network.protocol.game.ServerboundSetCommandBlockPacket").getConstructors())
                    if (k.getParameterCount() == 6) pk = k.newInstance(pos, command, m, track, conditional, automatic);
            } else {
                Object id = rcall(minecart, "getId");
                pk = Class.forName("net.minecraft.network.protocol.game.ServerboundSetCommandMinecartPacket").getConstructor(int.class, String.class, boolean.class).newInstance(id, command, track);
            }
            Object conn = minecraft.getClass().getMethod("getConnection").invoke(minecraft);
            for (Method m : conn.getClass().getMethods())
                if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(pk)) { m.invoke(conn, pk); break; }
        } catch (Throwable t) { System.out.println("[Orevista/Command] save " + t); }
    }

    @Override
    public void onClose() {
        if (!cancelled) save();
        ZInput.want(this, false);
        minecraft.gui.setScreen(null);
    }
}
