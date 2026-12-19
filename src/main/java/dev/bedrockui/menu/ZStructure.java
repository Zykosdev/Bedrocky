package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Bedrock's structure block screen (measured on Bedrock at 1920 x 1080, 1 unit = 3.95 px): the light top bar with the
 * back arrow and "Structure Block"; on the left the settings in a black scrolling page (mode drop-down, name, size
 * and offset with red / green / blue X Y Z, Detect, the switches...), on the right the 3D view of the area (its
 * blocks drawn one by one as the game's block pictures, with the white frame and the coloured axes, turned with the
 * arrows under it), and the action bar under it: Save / Load, Export, Reset and "?". Closing keeps the
 * settings (sent like Java's "Done").
 */
public class ZStructure extends Screen {
    private final Object be;   // StructureBlockEntity
    private int mode;          // 0 save, 1 load, 2 corner, 3 data
    private static final String[] MODES = { "SAVE", "LOAD", "CORNER", "DATA" };
    private static final int NAME = 0, SX = 1, SY = 2, SZ = 3, OX = 4, OY = 5, OZ = 6, INTEG = 7, SEED = 8, DATA = 9;
    private final String[] val = new String[10];
    private int rotation, mirror;   // 0-3, 0-2
    private boolean entities = true, strict, showAir, showBox = true;
    private int focus = -1, open = -1;   // open drop-down: 0 mode, 1 mirror
    private int view;                    // the preview's quarter turns
    private float zoom = 1;              // the wheel over the view
    private float pa, pb, pc, pd;        // the view's box (units), for dragging and the wheel
    private double dragX = Double.NaN, dragY;   // dragging the view turns and tilts it
    private float lScroll, lMax;
    private boolean cancelled;

    private int gs = 2; private float P = 3;
    private float Wu = 485, Hu = 273, ox;
    private int mxp, myp;
    private final List<int[]> boxes = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private final List<Integer> fieldOf = new ArrayList<>();

    private ZStructure(Object be) {
        super(Component.literal(L.t("Structure Block")));
        this.be = be;
        read();
    }

    public static Screen replace(Screen java) {
        try {
            for (java.lang.reflect.Field f : java.getClass().getDeclaredFields()) {
                f.setAccessible(true);
                Object v = f.get(java);
                if (v != null && v.getClass().getName().endsWith("StructureBlockEntity")) return new ZStructure(v);
            }
        } catch (Throwable t) { System.out.println("[Orevista/Structure] " + t); }
        return null;
    }

    public static Screen preview(Object be) { return new ZStructure(be); }

    private static Object rcall(Object o, String m, Object... a) {
        if (o == null) return null;
        for (Method k : o.getClass().getMethods())
            if (k.getName().equals(m) && k.getParameterCount() == a.length) { try { return k.invoke(o, a); } catch (Throwable t) { return null; } }
        return null;
    }

    private static int ii(Object o, String m) { Object v = rcall(o, m); return v instanceof Number n ? n.intValue() : 0; }

    private void read() {
        String mn = String.valueOf(rcall(be, "getMode"));
        mode = Math.max(0, java.util.Arrays.asList(MODES).indexOf(mn));
        val[NAME] = String.valueOf(rcall(be, "getStructureName") == null ? "" : rcall(be, "getStructureName"));
        Object pos = rcall(be, "getStructurePos"), size = rcall(be, "getStructureSize");
        val[OX] = "" + ii(pos, "getX"); val[OY] = "" + ii(pos, "getY"); val[OZ] = "" + ii(pos, "getZ");
        val[SX] = "" + ii(size, "getX"); val[SY] = "" + ii(size, "getY"); val[SZ] = "" + ii(size, "getZ");
        Object in = rcall(be, "getIntegrity");
        val[INTEG] = in instanceof Number n ? String.valueOf(n.floatValue()) : "1.0";
        Object sd = rcall(be, "getSeed");
        val[SEED] = sd instanceof Number n ? String.valueOf(n.longValue()) : "0";
        val[DATA] = String.valueOf(rcall(be, "getMetaData") == null ? "" : rcall(be, "getMetaData"));
        rotation = Math.max(0, java.util.Arrays.asList("NONE", "CLOCKWISE_90", "CLOCKWISE_180", "COUNTERCLOCKWISE_90").indexOf(String.valueOf(rcall(be, "getRotation"))));
        mirror = Math.max(0, java.util.Arrays.asList("NONE", "LEFT_RIGHT", "FRONT_BACK").indexOf(String.valueOf(rcall(be, "getMirror"))));
        entities = !Boolean.TRUE.equals(rcall(be, "isIgnoreEntities"));
        strict = Boolean.TRUE.equals(rcall(be, "isStrict"));
        showAir = Boolean.TRUE.equals(rcall(be, "getShowAir"));
        showBox = !Boolean.FALSE.equals(rcall(be, "getShowBoundingBox"));
    }

    private int num(int i) { try { return Integer.parseInt(val[i].trim()); } catch (Throwable t) { return 0; } }

    @Override public boolean isPauseScreen() { return false; }
    public boolean isInputCaptured() { return focus >= 0; }

    // ---------------- helpers ----------------

    private void layout() {
        try {
            Object w = minecraft.getClass().getMethod("getWindow").invoke(minecraft);
            Object v = w.getClass().getMethod("getGuiScale").invoke(w);
            gs = v instanceof Number num && num.intValue() > 0 ? num.intValue() : 2;
        } catch (Throwable t) { gs = 2; }
        int wpx = width * gs, hpx = height * gs;
        P = Math.max(1f, Math.min(hpx / 273.4f, wpx / 440f));   // Bedrock's unit: exactly 1/273.4 of the screen's height
        Wu = wpx / (float) P; Hu = hpx / (float) P;
        ox = 0;
    }

    private int px(float u) { return Math.round(u * P); }
    private boolean over(float a, float b, float c, float d) { return mxp >= px(a) && mxp < px(c) && myp >= px(b) && myp < px(d); }
    private void fillU(GuiGraphicsExtractor g, float a, float b, float c, float d, int col) { g.fill(px(a), px(b), px(c), px(d), col); }
    private boolean nine(GuiGraphicsExtractor g, String tex, float a, float b, float c, float d) { return ZBrUi.nine(g, tex, px(a), px(b), px(c) - px(a), px(d) - px(b), P); }
    private boolean image(GuiGraphicsExtractor g, String tex, float a, float b, float w, float h) { return ZBrUi.image(g, tex, px(a), px(b), px(a + w) - px(a), px(b + h) - px(b)); }
    private void hit(float a, float b, float c, float d, Runnable r) { boxes.add(new int[] { px(a), px(b), px(c), px(d) }); actions.add(r); fieldOf.add(-1); }

    private void label(GuiGraphicsExtractor g, String s, float x, float y, int col) {
        g.pose().pushMatrix();
        g.pose().translate(px(x), px(y));
        g.pose().scale(P, P);
        g.text(font, s, 0, 0, col, false);
        g.pose().popMatrix();
    }

    private void button(GuiGraphicsExtractor g, String t, float a, float b, float c, float d, boolean enabled, Runnable r) {
        boolean hov = enabled && over(a, b, c, d);
        fillU(g, a, b, c, d, 0xFF1E1E1E);
        if (enabled) {
            fillU(g, a + 0.5f, b + 0.5f, c - 0.5f, d - 0.5f, 0xFF656465);
            fillU(g, a + 0.5f, b + 0.5f, c - 0.5f, d - 2.5f, hov ? 0xFFDCDCDC : 0xFFC6C6C6);
        } else fillU(g, a + 0.5f, b + 0.5f, c - 0.5f, d - 0.5f, 0xFF757575);
        label(g, t, (a + c) / 2f - font.width(t) / 2f, (b + d) / 2f - 5, enabled ? 0xFF4C4C4C : 0xFF5C5C5C);
        if (enabled && r != null) hit(a, b, c, d, r);
    }

    /** A text box; numbers sit on the right like Bedrock's size fields. */
    private void field(GuiGraphicsExtractor g, int i, float a, float b, float c, float d, boolean right, String ph) {
        boolean f = focus == i;
        fillU(g, a, b, c, d, f ? 0xFFFFFFFF : 0xFF1E1E1E);
        fillU(g, a + 0.5f, b + 0.5f, c - 0.5f, d - 0.5f, 0xFF5E5E5E);
        String v = val[i];
        String shown = v + (f && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        boolean showPh = v.isEmpty() && !f && ph != null;
        if (showPh) shown = ph;
        while (font.width(shown) > c - a - 6 && shown.length() > 1) shown = shown.substring(1);
        float tx = right && !showPh ? c - 3 - font.width(v) : a + 3, ty = (b + d) / 2f - 4;
        ZSel.mark(g, this, f, font, shown, v, px(tx), px(ty), P);
        label(g, shown, tx, ty, showPh ? 0xFFB0B0B0 : 0xFFFFFFFF);
        boxes.add(new int[] { px(a), px(b), px(c), px(d) }); actions.add(() -> focus = i); fieldOf.add(i);
    }

    private void toggle(GuiGraphicsExtractor g, float x, float y, boolean on, Runnable r) {
        ZToggle.draw(g, px(x), px(y - 0.5f), px(x + 24), px(y + 13), on, false);
        hit(x, y - 1, x + 24, y + 13.5f, r);
    }

    // ---------------- render ----------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        g.fill(0, 0, width, height, 0xF0010001);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        layout();
        if (focus >= 0 && !ZOrevista.previewing) ZInput.want(this, true);
        mxp = mouseX * gs; myp = mouseY * gs;
        boxes.clear(); actions.clear(); fieldOf.clear();
        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        try { drawAll(g); } finally { g.pose().popMatrix(); }
    }

    private String modeName(int m) { return m == 1 ? L.t("Load") : m == 2 ? L.t("Corner") : m == 3 ? L.t("Data") : L.t("Save"); }
    private String mirrorName(int m) { return m == 1 ? L.t("Left-right") : m == 2 ? L.t("Front-back") : L.t("None"); }

    private void drawAll(GuiGraphicsExtractor g) {
        // top bar
        fillU(g, 0, 0, Wu, 21, 0xFFC6C6C6);
        fillU(g, 0, 20, Wu, 22.5f, 0xFF585659);
        boolean bh = over(1, 1, 19, 19);
        if (bh) fillU(g, 1.5f, 1.5f, 18.5f, 18.5f, 0xFF8B8B8B);
        for (int i = 0; i < 5; i++) { fillU(g, 8 + i, 10 - i - 0.5f, 9 + i, 10 - i + 0.5f, 0xFF4C4C4C); fillU(g, 8 + i, 10 + i - 0.5f, 9 + i, 10 + i + 0.5f, 0xFF4C4C4C); }
        hit(0, 0, 21, 21, this::onClose);
        label(g, L.t("Structure Block"), 40, 6.5f, 0xFF4C4C4C);

        // like Bedrock: the settings page 9.5 from the left edge, the view and its bar up to 6.5 from the right edge
        float L0 = 9.5f, L1 = 168.5f, T = 26.5f, B = Hu - 7.5f;
        float R0 = 173.5f, R1 = Wu - 6.5f, PB = B - 51;
        // right: the 3D view
        if (!nine(g, "dialog_background_opaque", R0, T, R1, PB)) fillU(g, R0, T, R1, PB, 0xFFC6C6C6);
        fillU(g, R0 + 5.5f, T + 5.5f, R1 - 5.5f, PB - 5.5f, 0xFF151515);
        preview(g, R0 + 6, T + 6, R1 - 6, PB - 6);
        // right: the action bar
        float AB = PB + 6;
        fillU(g, R0, AB, R1, B, 0xFF1E1E1E);
        fillU(g, R0 + 0.5f, AB + 0.5f, R1 - 0.5f, B - 0.5f, 0xFFAEAEAE);
        fillU(g, R0 + 3.5f, AB + 3.5f, R1 - 3.5f, B - 3.5f, 0xFF606060);
        float by0 = AB + 7.5f, by1 = B - 7.5f, bx = R0 + 5.5f, gap = 2.5f;
        float inner = R1 - R0 - 11 - 3 * gap - 2, w4 = 29;
        float w1 = (inner - w4) * 0.315f, w3 = w1, w2 = inner - w4 - w1 - w3;
        boolean named = !val[NAME].isBlank();
        if (mode == 1) button(g, L.t("Load"), bx, by0, bx + w1, by1, named, () -> act("LOAD_AREA"));
        else button(g, L.t("Save"), bx, by0, bx + w1, by1, mode == 0 && named, () -> act("SAVE_AREA"));
        bx += w1 + gap;
        button(g, L.t("Export"), bx, by0, bx + w2, by1, false, null);
        bx += w2 + gap + 2;
        button(g, L.t("Reset"), bx, by0, bx + w3, by1, true, this::reset);
        bx += w3 + gap;
        button(g, "?", bx, by0, Math.min(bx + w4, R1 - 5.5f), by1, true, () -> minecraft.gui.setScreen(new ZEncyclopedia(this, "structureBlocks")));
        // left: the settings
        if (!nine(g, "dialog_background_opaque", L0, T, L1, B)) fillU(g, L0, T, L1, B, 0xFFC6C6C6);
        fillU(g, L0 + 5.5f, T + 5.5f, L1 - 5.5f, B - 5.5f, 0xFF020202);
        left(g, L0 + 6, T + 6, L1 - 6, B - 6);
    }

    /** The settings page; scrolls with the wheel. Drop-downs are drawn last, over what is under them. */
    private void left(GuiGraphicsExtractor g, float a, float b, float c, float d) {
        lScroll = Math.max(0, Math.min(lMax, lScroll));
        float sc = Math.round(lScroll * P) / (float) P;
        g.enableScissor(px(a), px(b), px(c), px(d));
        float x = a + 4, x1 = c - 13, y = b + 4 - sc;
        label(g, L.t("Mode:"), x, y, 0xFFFFFFFF);
        float ddY = y + 11.5f;
        y = ddY + 28 + 8;
        float mirY = -1;
        if (mode != 3) {
            field(g, NAME, x + 2, y, x1 - 2, y + 17.5f, false, L.t("Structure Name"));
            y += 23;
        }
        if (mode == 0 || mode == 1) {
            String[] ax = { "X:", "Y:", "Z:" };
            int[] cols = { 0xFFFF3A3A, 0xFF3AFF3A, 0xFF3A8CFF };
            if (mode == 0) {   // size and offset side by side
                label(g, L.t("Size:"), x + 13, y, 0xFFFFFFFF);
                label(g, L.t("Offset"), x + 57.7f, y, 0xFFFFFFFF);
            } else label(g, L.t("Offset"), x + 13, y, 0xFFFFFFFF);
            y += 11;
            for (int i = 0; i < 3; i++) {
                label(g, ax[i], x + 4, y + 6, cols[i]);
                field(g, (mode == 0 ? SX : OX) + i, x + 17, y, x + 49, y + 17.5f, true, null);
                if (mode == 0) {
                    label(g, ax[i], x + 68, y + 6, cols[i]);
                    field(g, OX + i, x + 81.5f, y, x + 113, y + 17.5f, true, null);
                }
                y += 20.3f;
            }
            y += 4;
        }
        if (mode == 0) {
            button(g, L.t("Detect"), x + 2, y, x1 - 2, y + 18.5f, true, () -> act("SCAN_AREA"));
            y += 25;
        }
        if (mode == 1) {
            label(g, L.t("Rotation:"), x, y, 0xFFFFFFFF);
            y += 11;
            String[] rot = { "0", "90", "180", "270" };
            float bw = (x1 - x - 4.5f) / 4f;
            for (int i = 0; i < 4; i++) {
                final int k = i;
                float a0 = x + i * (bw + 1.5f);
                if (rotation == i) { fillU(g, a0, y, a0 + bw, y + 18, 0xFF1E1E1E); fillU(g, a0 + 0.5f, y + 0.5f, a0 + bw - 0.5f, y + 17.5f, 0xFF177400); label(g, rot[i] + "°", a0 + bw / 2f - font.width(rot[i] + "°") / 2f, y + 5, 0xFFFFFFFF); }
                else button(g, rot[i] + "°", a0, y, a0 + bw, y + 18, true, () -> rotation = k);
            }
            y += 25;
            label(g, L.t("Mirror:"), x, y, 0xFFFFFFFF);
            y += 11;
            mirY = y;
            y += 28 + 8;
            label(g, L.t("Integrity:"), x, y, 0xFFFFFFFF);
            label(g, L.t("Seed:"), x + 64, y, 0xFFFFFFFF);
            y += 11;
            field(g, INTEG, x + 2, y, x + 58, y + 17.5f, false, null);
            field(g, SEED, x + 64, y, x1 - 2, y + 17.5f, false, null);
            y += 24;
            label(g, L.t("Strict placement:"), x, y, 0xFFFFFFFF);
            y += 12;
            toggle(g, x + 14, y, strict, () -> strict = !strict);
            label(g, strict ? L.t("Enabled") : L.t("Disabled"), x + 44, y + 2.5f, 0xFFFFFFFF);
            y += 20;
        }
        if (mode == 0 || mode == 1) {
            label(g, L.t("Include entities:"), x, y, 0xFFFFFFFF);
            y += 12;
            toggle(g, x + 14, y, entities, () -> entities = !entities);
            label(g, entities ? L.t("Include") : L.t("Don't include"), x + 44, y + 2.5f, 0xFFFFFFFF);
            y += 20;
        }
        if (mode == 0) {
            label(g, L.t("Show invisible blocks:"), x, y, 0xFFFFFFFF);
            y += 12;
            toggle(g, x + 14, y, showAir, () -> showAir = !showAir);
            label(g, showAir ? L.t("Shown") : L.t("Hide"), x + 44, y + 2.5f, 0xFFFFFFFF);
            y += 20;
        }
        if (mode == 0 || mode == 1) {
            label(g, L.t("Show bounding box:"), x, y, 0xFFFFFFFF);
            y += 12;
            toggle(g, x + 14, y, showBox, () -> showBox = !showBox);
            label(g, showBox ? L.t("Shown") : L.t("Hide"), x + 44, y + 2.5f, 0xFFFFFFFF);
            y += 20;
        }
        if (mode == 3) {
            label(g, L.t("Custom data:"), x, y, 0xFFFFFFFF);
            y += 11;
            field(g, DATA, x + 2, y, x1 - 2, y + 17.5f, false, null);
            y += 24;
        }
        // drop-downs (the open one last)
        if (mirY >= 0 && open != 1) dropdown(g, x, mirY, x1, mirrorName(mirror), () -> open = open == 1 ? -1 : 1);
        if (open != 0) dropdown(g, x, ddY, x1, modeName(mode), () -> open = open == 0 ? -1 : 0);
        if (open == 0) list(g, x, ddY, x1, new String[] { modeName(0), modeName(1), modeName(2), modeName(3) }, mode, k -> { mode = k; focus = -1; });
        if (open == 1 && mirY >= 0) list(g, x, mirY, x1, new String[] { mirrorName(0), mirrorName(1), mirrorName(2) }, mirror, k -> mirror = k);
        g.disableScissor();
        lMax = Math.max(0, y + sc + 6 - d);
        float sx = c - 7, st = b + 3, sb = d - 3;
        fillU(g, sx, st, sx + 3, sb, 0xFF434343);
        float total = (d - b) + lMax, th = Math.max(12, (sb - st) * (d - b) / total), tt = st + (sb - st - th) * (lMax <= 0 ? 0 : lScroll / lMax);
        fillU(g, sx, tt, sx + 3, tt + th, 0xFFC6C6C6);
    }

    private void dropdown(GuiGraphicsExtractor g, float a, float y, float c, String t, Runnable r) {
        button(g, "", a, y, c, y + 28, true, r);
        label(g, t, a + 10, y + 9.5f, 0xFF4C4C4C);
        float ax = c - 14, ay = y + 12;
        for (int i = 0; i < 5; i++) fillU(g, ax - 4 + i, ay - 1 + i, ax + 6 - i, ay + i, 0xFF4C4C4C);
    }

    private void list(GuiGraphicsExtractor g, float a, float y, float c, String[] opts, int chosen, java.util.function.IntConsumer pick) {
        float rh = 17.2f, h = opts.length * rh + 2;
        fillU(g, a, y, c, y + h, 0xFFE8E8E8);
        fillU(g, a + 0.5f, y + 0.5f, c - 0.5f, y + h - 0.5f, 0xFF757575);
        for (int i = 0; i < opts.length; i++) {
            float ry = y + 1 + i * rh;
            boolean hov = over(a, ry, c, ry + rh);
            if (i == chosen) fillU(g, a + 0.5f, ry, c - 0.5f, ry + rh, 0xFF177400);
            else if (hov) fillU(g, a + 0.5f, ry, c - 0.5f, ry + rh, 0xFF858585);
            float bx = a + 4, byy = ry + rh / 2f - 4.5f;
            fillU(g, bx, byy, bx + 9, byy + 9, 0xFF1E1E1E);
            fillU(g, bx + 1, byy + 1, bx + 8, byy + 8, 0xFF4A4A4A);
            if (i == chosen) { fillU(g, bx + 1.5f, byy + 1.5f, bx + 7.5f, byy + 7.5f, 0xFFC2C2C2); fillU(g, bx + 2.5f, byy + 2.5f, bx + 6.5f, byy + 6.5f, 0xFF9A9A9A); }
            label(g, opts[i], a + 18, ry + rh / 2f - 4, 0xFFFFFFFF);
            final int k = i;
            hit(a, ry, c, ry + rh, () -> { pick.accept(k); open = -1; });
        }
    }

    // ---------------- the 3D view ----------------

    private final Map<Object, ItemStack> stacks = new HashMap<>();

    private ItemStack stackFor(Object state) {
        try {
            Object block = rcall(state, "getBlock");
            return stacks.computeIfAbsent(block, k -> {
                try {
                    Object item = rcall(k, "asItem");
                    for (java.lang.reflect.Constructor<?> c : ItemStack.class.getConstructors())
                        if (c.getParameterCount() == 1 && c.getParameterTypes()[0].isInstance(item)) return (ItemStack) c.newInstance(item);
                } catch (Throwable ignored) {}
                return ItemStack.EMPTY;
            });
        } catch (Throwable t) { return ItemStack.EMPTY; }
    }

    /** The area's blocks drawn as the game's block pictures on an isometric grid (back to front), with its frame. */
    private String tplName; private long tplAt; private Map<Long, Object> tpl; private int[] tplSize;

    /** Load mode: the saved structure itself (from this world's files, in single player), like Bedrock's preview. */
    private void loadTemplate() {
        String n = val[NAME].trim();
        long now = System.currentTimeMillis();
        if (n.equals(tplName) && now - tplAt < 2000) return;
        tplName = n; tplAt = now; tpl = null; tplSize = null;
        if (n.isEmpty()) return;
        try {
            Object server = minecraft.getClass().getMethod("getSingleplayerServer").invoke(minecraft);
            if (server == null) return;
            Object mgr = rcall(server, "getStructureTemplateManager");
            Object id = Class.forName("net.minecraft.resources.Identifier").getMethod("tryParse", String.class).invoke(null, n);
            if (id == null) return;
            Object opt = null;
            for (Method m : mgr.getClass().getMethods()) if (m.getName().equals("get") && m.getParameterCount() == 1) { opt = m.invoke(mgr, id); break; }
            if (!(opt instanceof java.util.Optional<?> o) || o.isEmpty()) return;
            Object t = o.get();
            Object size = rcall(t, "getSize");
            tplSize = new int[] { ii(size, "getX"), ii(size, "getY"), ii(size, "getZ") };
            java.lang.reflect.Field pf = t.getClass().getDeclaredField("palettes");
            pf.setAccessible(true);
            List<?> pals = (List<?>) pf.get(t);
            Map<Long, Object> m = new HashMap<>();
            if (!pals.isEmpty()) for (Object info : (List<?>) rcall(pals.get(0), "blocks")) {
                Object pos = rcall(info, "pos");
                m.put(key(ii(pos, "getX"), ii(pos, "getY"), ii(pos, "getZ")), rcall(info, "state"));
            }
            tpl = m;
        } catch (Throwable t) { tpl = null; }
    }

    private static long key(int x, int y, int z) { return ((long) x & 0xFFFF) | (((long) y & 0xFFFF) << 16) | (((long) z & 0xFFFF) << 32); }

    // ---- real 3D: every block's model faces, textured and shaded, turned freely (yaw / pitch) ----

    private float yaw = 45, pitch = 30;   // degrees: drag sideways turns it, up / down tilts it
    private static final class Face {
        float[][] p = new float[4][3];   // corners in area blocks (0..size)
        int i00, i10, i01;               // which corners carry the texture's (min,min), (max,min), (min,max)
        Object atlas; float u0, v0; int w, h, aw, ah;
        int color; float nx, ny, nz; boolean twoSided;
    }
    private List<Face> faces = new ArrayList<>();
    private String facesKey; private long facesAt;
    private Object pipeline; private Method blitM, mulM; private java.lang.reflect.Constructor<?> matC;

    /** The area's blocks as textured faces (rebuilt when the area changes, and every second for changes in the world). */
    private void buildFaces(int sx, int sy, int sz, boolean useTpl, int bx0, int by0, int bz0) {
        String key = sx + "," + sy + "," + sz + "," + useTpl + "," + bx0 + "," + by0 + "," + bz0 + "," + tplName;
        long now = System.currentTimeMillis();
        if (key.equals(facesKey) && now - facesAt < 1000) return;
        facesKey = key; facesAt = now;
        List<Face> out = new ArrayList<>();
        try {
            Object level = minecraft.getClass().getField("level").get(minecraft);
            Class<?> bpC = Class.forName("net.minecraft.core.BlockPos");
            java.lang.reflect.Constructor<?> mk = bpC.getConstructor(int.class, int.class, int.class);
            Method getState = null;
            if (level != null) for (Method m : level.getClass().getMethods()) if (m.getName().equals("getBlockState") && m.getParameterCount() == 1) { getState = m; break; }
            Object models = rcall(rcall(minecraft, "getModelManager"), "getBlockStateModelSet");
            Object colors = rcall(minecraft, "getBlockColors");
            Object rnd = Class.forName("net.minecraft.util.RandomSource").getMethod("create", long.class).invoke(null, 42L);
            Object[] dirs = (Object[]) Class.forName("net.minecraft.core.Direction").getMethod("values").invoke(null);
            Object[][][] grid = new Object[sx][sy][sz];
            for (int x = 0; x < sx; x++) for (int y = 0; y < sy; y++) for (int z = 0; z < sz; z++) {
                Object st = useTpl ? tpl.get(key(x, y, z)) : getState == null ? null : getState.invoke(level, mk.newInstance(bx0 + x, by0 + y, bz0 + z));
                grid[x][y][z] = st != null && !Boolean.TRUE.equals(rcall(st, "isAir")) ? st : null;
            }
            Method getColor = null;
            if (colors != null) for (Method m : colors.getClass().getMethods()) if (m.getName().equals("getColor") && m.getParameterCount() == 4) getColor = m;
            for (int x = 0; x < sx; x++) for (int y = 0; y < sy; y++) for (int z = 0; z < sz; z++) {
                Object st = grid[x][y][z];
                if (st == null) continue;
                Object model = rcall(models, "get", st);
                if (model == null) continue;
                List<Object> parts = new ArrayList<>();
                for (Method m : model.getClass().getMethods()) if (m.getName().equals("collectParts") && m.getParameterCount() == 2) { m.invoke(model, rnd, parts); break; }
                Object pos = mk.newInstance(bx0 + x, by0 + y, bz0 + z);
                for (Object part : parts) {
                    for (int di = -1; di < dirs.length; di++) {
                        Object dir = di < 0 ? null : dirs[di];
                        if (dir != null) {   // a face against a solid neighbour inside the area is hidden
                            int nx = x + ii(dir, "getStepX"), ny = y + ii(dir, "getStepY"), nz = z + ii(dir, "getStepZ");
                            if (nx >= 0 && ny >= 0 && nz >= 0 && nx < sx && ny < sy && nz < sz && grid[nx][ny][nz] != null && Boolean.TRUE.equals(rcall(grid[nx][ny][nz], "canOcclude"))) continue;
                        }
                        Method gq = null;
                        for (Method m : part.getClass().getMethods()) if (m.getName().equals("getQuads") && m.getParameterCount() == 1) { gq = m; break; }
                        List<?> quads = (List<?>) gq.invoke(part, dir);
                        for (Object q : quads) {
                            Face f = face(q, x, y, z);
                            if (f == null) continue;
                            Object info = rcall(q, "materialInfo");
                            int tint = rcall(info, "tintIndex") instanceof Integer t ? t : -1;
                            int rgb = 0xFFFFFF;
                            if (tint >= 0 && getColor != null) try { rgb = (Integer) getColor.invoke(colors, st, level, pos, tint); } catch (Throwable ignored) {}
                            String dn = String.valueOf(rcall(q, "direction"));
                            float shade = dn.equals("UP") ? 1f : dn.equals("DOWN") ? 0.5f : dn.equals("NORTH") || dn.equals("SOUTH") ? 0.8f : 0.6f;
                            int r = (int) (((rgb >> 16) & 255) * shade), gg = (int) (((rgb >> 8) & 255) * shade), bb = (int) ((rgb & 255) * shade);
                            f.color = 0xFF000000 | (r << 16) | (gg << 8) | bb;
                            out.add(f);
                            if (out.size() > 24000) { faces = out; return; }
                        }
                    }
                }
            }
        } catch (Throwable t) { if (!warned) { warned = true; System.out.println("[Orevista/Structure] 3D " + t); } }
        faces = out;
    }
    private boolean warned;

    private Face face(Object q, int bx, int by, int bz) {
        try {
            Face f = new Face();
            float[][] uv = new float[4][2];
            for (int i = 0; i < 4; i++) {
                Object v = rcall(q, "position", i);
                f.p[i][0] = bx + (Float) v.getClass().getMethod("x").invoke(v);
                f.p[i][1] = by + (Float) v.getClass().getMethod("y").invoke(v);
                f.p[i][2] = bz + (Float) v.getClass().getMethod("z").invoke(v);
                long pk = (Long) rcall(q, "packedUV", i);
                uv[i][0] = Float.intBitsToFloat((int) (pk >> 32));
                uv[i][1] = Float.intBitsToFloat((int) pk);
            }
            Object sprite = rcall(rcall(q, "materialInfo"), "sprite");
            Object contents = rcall(sprite, "contents");
            float su0 = (Float) rcall(sprite, "getU0"), su1 = (Float) rcall(sprite, "getU1"), sv0 = (Float) rcall(sprite, "getV0"), sv1 = (Float) rcall(sprite, "getV1");
            int cw = ii(contents, "width"), ch = ii(contents, "height");
            if (su1 <= su0 || sv1 <= sv0 || cw <= 0) return null;
            f.aw = Math.round(cw / (su1 - su0)); f.ah = Math.round(ch / (sv1 - sv0));
            f.atlas = rcall(sprite, "atlasLocation");
            float umin = Float.MAX_VALUE, umax = -Float.MAX_VALUE, vmin = Float.MAX_VALUE, vmax = -Float.MAX_VALUE;
            for (float[] t : uv) { umin = Math.min(umin, t[0]); umax = Math.max(umax, t[0]); vmin = Math.min(vmin, t[1]); vmax = Math.max(vmax, t[1]); }
            f.u0 = umin * f.aw; f.v0 = vmin * f.ah;
            f.w = Math.max(1, Math.round((umax - umin) * f.aw)); f.h = Math.max(1, Math.round((vmax - vmin) * f.ah));
            f.i00 = nearest(uv, umin, vmin); f.i10 = nearest(uv, umax, vmin); f.i01 = nearest(uv, umin, vmax);
            if (f.i00 == f.i10 || f.i00 == f.i01 || f.i10 == f.i01) return null;
            // the face's normal (corner order): faces seen from behind are skipped, crosses (plants) are two-sided
            float[] e1 = sub(f.p[1], f.p[0]), e2 = sub(f.p[3], f.p[0]);
            f.nx = e1[1] * e2[2] - e1[2] * e2[1]; f.ny = e1[2] * e2[0] - e1[0] * e2[2]; f.nz = e1[0] * e2[1] - e1[1] * e2[0];
            Object dir = rcall(q, "direction");
            f.twoSided = dir == null;
            if (dir != null) { f.nx = ii(dir, "getStepX"); f.ny = ii(dir, "getStepY"); f.nz = ii(dir, "getStepZ"); }   // the face's own direction
            return f;
        } catch (Throwable t) { return null; }
    }

    private static float[] sub(float[] a, float[] b) { return new float[] { a[0] - b[0], a[1] - b[1], a[2] - b[2] }; }

    private static int nearest(float[][] uv, float u, float v) {
        int best = 0; float bd = Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) { float d = Math.abs(uv[i][0] - u) + Math.abs(uv[i][1] - v); if (d < bd) { bd = d; best = i; } }
        return best;
    }

    private void preview(GuiGraphicsExtractor g, float a, float b, float c, float d) {
        int sx = Math.max(1, Math.min(48, num(SX))), sy = Math.max(1, Math.min(48, num(SY))), sz = Math.max(1, Math.min(48, num(SZ)));
        boolean useTpl = false;
        if (mode == 1) {
            loadTemplate();
            if (tpl != null && tplSize != null) { useTpl = true; sx = Math.max(1, Math.min(48, tplSize[0])); sy = Math.max(1, Math.min(48, tplSize[1])); sz = Math.max(1, Math.min(48, tplSize[2])); }
        }
        boolean empty = mode != 0 && mode != 1;
        pa = a; pb = b; pc = c; pd = d;
        g.enableScissor(px(a), px(b), px(c), px(d));
        Object origin = rcall(be, "getBlockPos");
        int bx0 = ii(origin, "getX") + num(OX), by0 = ii(origin, "getY") + num(OY), bz0 = ii(origin, "getZ") + num(OZ);
        // the camera: turned (yaw) and tilted (pitch) around the area's middle, sized to always fit
        float yawR = (float) Math.toRadians(yaw + (mode == 1 ? rotation * 90 : 0)), pitR = (float) Math.toRadians(pitch);
        float cy = (float) Math.cos(yawR), sy0 = (float) Math.sin(yawR), cp = (float) Math.cos(pitR), sp = (float) Math.sin(pitR);
        float mx = sx / 2f, my = sy / 2f, mz = sz / 2f;
        float radius = (float) Math.sqrt(sx * sx + sy * sy + sz * sz) / 2f;
        float aw = c - a, ah = d - b - 26;
        float k = Math.min(aw, ah) * 0.46f / Math.max(0.5f, radius) * zoom;   // units per block
        float ccx = (a + c) / 2f, ccy = b + ah / 2f + 4;
        java.util.function.Function<float[], float[]> proj3 = v -> {
            float x = v[0] - mx, y = v[1] - my, z = v[2] - mz;
            float x1 = x * cy - z * sy0, z1 = x * sy0 + z * cy;
            float y2 = y * cp - z1 * sp, z2 = y * sp + z1 * cp;   // tilted: from above when pitch > 0
            return new float[] { ccx + x1 * k, ccy - y2 * k, z2 };
        };
        if (!empty) {
            buildFaces(sx, sy, sz, useTpl, bx0, by0, bz0);
            try {
                if (pipeline == null) {
                    pipeline = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
                    for (Method m : g.getClass().getMethods())
                        if (m.getName().equals("blit") && m.getParameterCount() == 11 && m.getParameterTypes()[4] == float.class) blitM = m;
                    Class<?> mat = Class.forName("org.joml.Matrix3x2f");
                    matC = mat.getConstructor(float.class, float.class, float.class, float.class, float.class, float.class);
                    mulM = g.pose().getClass().getMethod("mul", Class.forName("org.joml.Matrix3x2fc"));
                }
                // project, drop the faces turned away, draw far to near
                List<float[]> order = new ArrayList<>();
                for (int i = 0; i < faces.size(); i++) {
                    Face f = faces.get(i);
                    float nx1 = f.nx * cy - f.nz * sy0, nz1 = f.nx * sy0 + f.nz * cy;
                    float nz2 = f.ny * sp + nz1 * cp;
                    if (!f.twoSided && nz2 <= 0.0001f) continue;
                    float depth = 0;
                    for (int q = 0; q < 4; q++) depth += proj3.apply(f.p[q])[2];
                    order.add(new float[] { depth / 4f, i });
                }
                order.sort((o1, o2) -> Float.compare(o1[0], o2[0]));
                for (float[] o : order) {
                    Face f = faces.get((int) o[1]);
                    float[] s00 = proj3.apply(f.p[f.i00]), s10 = proj3.apply(f.p[f.i10]), s01 = proj3.apply(f.p[f.i01]);
                    float m00 = (s10[0] - s00[0]) * P / f.w, m01 = (s10[1] - s00[1]) * P / f.w;
                    float m10 = (s01[0] - s00[0]) * P / f.h, m11 = (s01[1] - s00[1]) * P / f.h;
                    g.pose().pushMatrix();
                    try {
                        mulM.invoke(g.pose(), matC.newInstance(m00, m01, m10, m11, s00[0] * P, s00[1] * P));
                        blitM.invoke(g, pipeline, f.atlas, 0, 0, f.u0, f.v0, f.w, f.h, f.aw, f.ah, f.color);
                    } finally { g.pose().popMatrix(); }   // never leave a turned matrix behind
                }
            } catch (Throwable t) { if (!warned) { warned = true; System.out.println("[Orevista/Structure] draw " + t); } }
            // the frame: white, with the axes from the first corner (red X, green Y, blue Z)
            float[][] cr = new float[8][];
            for (int i = 0; i < 8; i++) cr[i] = proj3.apply(new float[] { (i & 1) == 0 ? 0 : sx, (i & 4) == 0 ? 0 : sy, (i & 2) == 0 ? 0 : sz });
            int[][] edges = { { 0, 1 }, { 0, 2 }, { 0, 4 }, { 1, 3 }, { 1, 5 }, { 2, 3 }, { 2, 6 }, { 3, 7 }, { 4, 5 }, { 4, 6 }, { 5, 7 }, { 6, 7 } };
            int[] ecol = { 0xFFFF3A3A, 0xFF3A8CFF, 0xFF3AFF3A, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF };
            for (int i = 0; i < edges.length; i++) line(g, cr[edges[i][0]][0], cr[edges[i][0]][1], cr[edges[i][1]][0], cr[edges[i][1]][1], ecol[i]);
        } else {
            String t = mode == 2 ? L.t("Corner mode marks one end of the area") : L.t("Data mode marks a point for structures");
            label(g, t, (a + c) / 2f - font.width(t) / 2f, (b + d) / 2f - 4, 0xFF9A9A9A);
        }
        // the axes in the corner turn with the view
        float gx = c - 14, gy = b + 14;
        float[] o0 = proj3.apply(new float[] { mx, my, mz });
        float[][] axv = { { mx + 1, my, mz }, { mx, my + 1, mz }, { mx, my, mz + 1 } };
        int[] axc = { 0xFFFF3A3A, 0xFF3AFF3A, 0xFF3A8CFF };
        for (int i = 0; i < 3; i++) {
            float[] e = proj3.apply(axv[i]);
            float dx = (e[0] - o0[0]) / k * 9, dy = (e[1] - o0[1]) / k * 9;
            line(g, gx, gy, gx + dx, gy + dy, axc[i]);
        }
        g.disableScissor();
        // turn arrows under the view
        float ay = d - 12, acx = (a + c) / 2f;
        boolean lh = over(acx - 24, ay - 6, acx - 4, ay + 6), rh = over(acx + 4, ay - 6, acx + 24, ay + 6);
        int lc = lh ? 0xFFFFFFFF : 0xFF999999, rc = rh ? 0xFFFFFFFF : 0xFF999999;
        fillU(g, acx - 20, ay - 1, acx - 6, ay + 1, lc);
        for (int i = 0; i < 4; i++) fillU(g, acx - 22 + i, ay - i - 0.5f, acx - 21 + i, ay + i + 0.5f, lc);
        fillU(g, acx + 6, ay - 1, acx + 20, ay + 1, rc);
        for (int i = 0; i < 4; i++) fillU(g, acx + 21 - i, ay - i - 0.5f, acx + 22 - i, ay + i + 0.5f, rc);
        fillU(g, acx - 3, ay - 3, acx + 3, ay + 3, 0xFF999999);
        hit(acx - 24, ay - 6, acx - 4, ay + 6, () -> yaw += 45);
        hit(acx + 4, ay - 6, acx + 24, ay + 6, () -> yaw -= 45);
    }

    private void line(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, int col) {
        int ax = px(x1), ay = px(y1), bx = px(x2), by = px(y2);
        int n = Math.max(Math.abs(bx - ax), Math.abs(by - ay));
        int t = Math.max(1, Math.round(P / 2));
        if (n == 0) { g.fill(ax, ay, ax + t, ay + t, col); return; }
        for (int i = 0; i <= n; i += 1) {
            int x = ax + (bx - ax) * i / n, y = ay + (by - ay) * i / n;
            g.fill(x, y, x + t, y + t, col);
        }
    }

    // ---------------- actions ----------------

    private void reset() {
        val[NAME] = ""; val[OX] = "0"; val[OY] = "1"; val[OZ] = "0"; val[SX] = "5"; val[SY] = "5"; val[SZ] = "5";
        val[INTEG] = "1.0"; val[SEED] = "0"; val[DATA] = "";
        rotation = 0; mirror = 0; entities = true; strict = false; showAir = false; showBox = true;
    }

    /** Sends everything with Java's packet (UPDATE_DATA, SAVE_AREA, LOAD_AREA or SCAN_AREA). */
    private void send(String type) {
        if (ZOrevista.previewing) return;
        try {
            Class<?> bpC = Class.forName("net.minecraft.core.BlockPos"), v3 = Class.forName("net.minecraft.core.Vec3i");
            Object pos = rcall(be, "getBlockPos");
            Object off = bpC.getConstructor(int.class, int.class, int.class).newInstance(clamp(num(OX), 48), clamp(num(OY), 48), clamp(num(OZ), 48));
            Object size = v3.getConstructor(int.class, int.class, int.class).newInstance(Math.max(0, Math.min(48, num(SX))), Math.max(0, Math.min(48, num(SY))), Math.max(0, Math.min(48, num(SZ))));
            Object ut = Class.forName("net.minecraft.world.level.block.entity.StructureBlockEntity$UpdateType").getMethod("valueOf", String.class).invoke(null, type);
            Object md = Class.forName("net.minecraft.world.level.block.state.properties.StructureMode").getMethod("valueOf", String.class).invoke(null, MODES[mode]);
            Object mi = Class.forName("net.minecraft.world.level.block.Mirror").getMethod("valueOf", String.class).invoke(null, new String[] { "NONE", "LEFT_RIGHT", "FRONT_BACK" }[mirror]);
            Object ro = Class.forName("net.minecraft.world.level.block.Rotation").getMethod("valueOf", String.class).invoke(null, new String[] { "NONE", "CLOCKWISE_90", "CLOCKWISE_180", "COUNTERCLOCKWISE_90" }[rotation]);
            float integ = 1f; try { integ = Math.max(0, Math.min(1, Float.parseFloat(val[INTEG].trim()))); } catch (Throwable ignored) {}
            long seed = 0; try { seed = Long.parseLong(val[SEED].trim()); } catch (Throwable ignored) {}
            Object pk = null;
            for (java.lang.reflect.Constructor<?> c : Class.forName("net.minecraft.network.protocol.game.ServerboundSetStructureBlockPacket").getConstructors())
                if (c.getParameterCount() == 15) pk = c.newInstance(pos, ut, md, val[NAME].trim(), off, size, mi, ro, val[DATA], !entities, strict, showAir, showBox, integ, seed);
            Object conn = minecraft.getClass().getMethod("getConnection").invoke(minecraft);
            for (Method m : conn.getClass().getMethods())
                if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(pk)) { m.invoke(conn, pk); break; }
        } catch (Throwable t) { System.out.println("[Orevista/Structure] send " + t); }
    }

    /**
     * Save / Load / Detect: like Java, the action is sent with everything on the screen and the screen closes.
     * (Staying open would send the old size back on closing and undo what the server just detected.)
     */
    private void act(String type) {
        send(type);
        cancelled = true;
        onClose();
    }

    private static int clamp(int v, int m) { return Math.max(-m, Math.min(m, v)); }

    // ---------------- input ----------------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();
        if (inView(e.x(), e.y()) && e.y() * gs < px(pd - 24)) { dragX = e.x(); dragY = e.y(); focus = -1; open = -1; return true; }
        double ex = e.x() * gs, ey = e.y() * gs;
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] bx = boxes.get(i);
            if (ex >= bx[0] && ex < bx[2] && ey >= bx[1] && ey < bx[3]) {
                int f = fieldOf.get(i);
                if (open >= 0 && f >= 0) { open = -1; return true; }
                focus = -1;
                actions.get(i).run();
                if (focus < 0) ZInput.want(this, false);
                ZSound.click();
                return true;
            }
        }
        open = -1; focus = -1;
        return true;
    }

    private boolean inView(double gx, double gy) {
        double ex = gx * gs, ey = gy * gs;
        return ex >= px(pa) && ex < px(pc) && ey >= px(pb) && ey < px(pd);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (inView(x, y)) { zoom = Math.max(0.4f, Math.min(4f, zoom * (dy > 0 ? 1.15f : 1 / 1.15f))); return true; }   // zoom the view
        lScroll = Math.max(0, Math.min(lMax, lScroll - (float) dy * 12));
        return true;
    }

    /** Dragging the view turns it (sideways) and tilts it (up / down), freely like Bedrock. */
    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (Double.isNaN(dragX)) return true;
        yaw -= (float) (e.x() - dragX) * 0.8f;                                            // sideways: turn
        pitch = Math.max(-89, Math.min(89, pitch + (float) (e.y() - dragY) * 0.8f));     // up / down: tilt
        dragX = e.x(); dragY = e.y();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) { dragX = Double.NaN; return super.mouseReleased(e); }

    private boolean allowed(int f, int cp) {
        if (f == NAME) return cp > 32 && cp != '§' && val[f].length() < 128;
        if (f == DATA) return cp >= 32 && cp != '§' && val[f].length() < 128;
        if (f == INTEG) return (Character.isDigit(cp) || cp == '.') && val[f].length() < 8;
        if (f == SEED) return (Character.isDigit(cp) || (cp == '-' && val[f].isEmpty())) && val[f].length() < 20;
        return (Character.isDigit(cp) || (cp == '-' && val[f].isEmpty())) && val[f].length() < 4;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (focus >= 0) {
            final int f = focus;
            if (ZSel.key(e, this, () -> val[f], v -> val[f] = v)) return true;
            if (k == ZKeys.V && e.hasControlDown()) { for (int cp : ZSel.paste().codePoints().toArray()) if (allowed(f, cp)) val[f] += new String(Character.toChars(cp)); return true; }
            if (k == ZKeys.BACKSPACE) { if (!val[f].isEmpty()) val[f] = val[f].substring(0, val[f].offsetByCodePoints(val[f].length(), -1)); return true; }
            if (k == ZKeys.TAB) { focus = nextField(f); return true; }
            if (k == ZKeys.ESC || ZKeys.enter(k)) { focus = -1; ZInput.want(this, false); return true; }
            return true;
        }
        if (open >= 0 && k == ZKeys.ESC) { open = -1; return true; }
        if (k == ZKeys.ESC || k == ZKeys.E) { onClose(); return true; }
        return super.keyPressed(e);
    }

    private int nextField(int f) {
        int[] order = mode == 0 ? new int[] { NAME, SX, SY, SZ, OX, OY, OZ } : mode == 1 ? new int[] { NAME, OX, OY, OZ, INTEG, SEED } : mode == 2 ? new int[] { NAME } : new int[] { DATA };
        for (int i = 0; i < order.length; i++) if (order[i] == f) return order[(i + 1) % order.length];
        return order[0];
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (focus < 0) return false;
        int cp;
        try { cp = e.codepoint(); } catch (Throwable t) { return true; }
        if (cp < 32 || cp == 127) return true;
        final int f = focus;
        ZSel.typed(this, v -> val[f] = v);
        if (allowed(f, cp)) val[f] += new String(Character.toChars(cp));
        return true;
    }

    @Override
    public void onClose() {
        if (!cancelled) send("UPDATE_DATA");   // like Java's "Done": the settings stay on the block
        ZInput.want(this, false);
        minecraft.gui.setScreen(null);
    }
}
