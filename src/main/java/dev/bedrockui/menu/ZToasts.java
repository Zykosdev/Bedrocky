package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * Bedrock's pop-ups in the top right corner (measured from the user's Bedrock screenshot at 1080p, 4 px per unit):
 * touching the top and right edges, 34 units tall, a 1-unit black outline with its corners cut, a 2-unit grey (#555555)
 * border, a #212121 body, the item at 10 units from the left, the white title at 32 units and a grey second line under
 * it, 10 units of space after the longer line. Used for recipes, advancements and Java's system messages.
 */
public final class ZToasts {
    private ZToasts() {}

    public static final int H = 34;
    private static final int TEXT_X = 32, PAD_R = 10;

    public static boolean on() { return ZPrefs.toastMenu; }

    /** How far the pop-up is in (0 hidden .. 1 shown), set by xPos just before it is drawn: Bedrock slides it down from the top. */
    public static float portion = 1;

    /** Bedrock-style position: no sideways slide (it comes down from the top instead, in slide()). */
    public static float xPos(int screenWidth, float visiblePortion, int width) { portion = visiblePortion; return screenWidth - width; }

    /** SystemToast's position: Bedrock's or Java's sideways slide (its own width). */
    public static float systemX(Object toast, int sw, float p) {
        if (on()) return xPos(sw, p, systemWidth(toast));
        int w = 160;
        try { java.lang.reflect.Field f = toast.getClass().getDeclaredField("width"); f.setAccessible(true); w = f.getInt(toast); } catch (Throwable ignored) {}
        return sw - w * p;
    }

    /** Moves the pop-up up while it comes in or goes away (eased, like Bedrock). */
    static void slide(GuiGraphicsExtractor g, int h) {
        float p = Math.max(0, Math.min(1, portion));
        p = p * p * (3 - 2 * p);
        g.pose().translate(0, -(1 - p) * (h + 2));
    }

    /** Bedrock's own pop-up sounds (random.toast, toast_recipe_unlocking_in / _out), decoded from its files into Orevista. */
    public static net.minecraft.sounds.SoundEvent sound() { return on() ? event("ui.toast") : null; }
    public static net.minecraft.sounds.SoundEvent recipeSound() { return on() ? event("ui.toast_recipe_in") : null; }

    private static final java.util.Map<String, Object> EVENTS = new java.util.HashMap<>();

    static net.minecraft.sounds.SoundEvent event(String name) {
        try {
            Object e = EVENTS.get(name);
            if (e == null) {
                Object id = net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", name);
                e = Class.forName("net.minecraft.sounds.SoundEvent").getMethod("createVariableRangeEvent", net.minecraft.resources.Identifier.class).invoke(null, id);
                EVENTS.put(name, e);
            }
            return (net.minecraft.sounds.SoundEvent) e;
        } catch (Throwable t) { return null; }
    }

    /** Plays one of those sounds now (as a menu sound, not in the world). */
    public static void play(String name) {
        try {
            Object ev = event(name);
            if (ev == null) return;
            Class<?> se = Class.forName("net.minecraft.sounds.SoundEvent");
            Object inst = Class.forName("net.minecraft.client.resources.sounds.SimpleSoundInstance").getMethod("forUI", se, float.class).invoke(null, ev, 1.0f);
            Object sm = Minecraft.class.getMethod("getSoundManager").invoke(Minecraft.getInstance());
            Class<?> si = Class.forName("net.minecraft.client.resources.sounds.SoundInstance");
            Class.forName("net.minecraft.client.sounds.SoundManager").getMethod("play", si).invoke(sm, inst);
        } catch (Throwable t) { System.out.println("[Orevista/Toast] sound " + t); }
    }

    private static Font font() { return Minecraft.getInstance().font; }

    public static int width(int textW) { return TEXT_X + textW + PAD_R; }

    static void frame(GuiGraphicsExtractor g, int w, int h) {
        g.fill(1, 0, w - 1, h, 0xFF000000);
        g.fill(0, 1, w, h - 1, 0xFF000000);
        g.fill(1, 1, w - 1, h - 1, 0xFF555555);
        g.fill(3, 3, w - 3, h - 3, 0xFF212121);
    }

    static void icon(GuiGraphicsExtractor g, ItemStack st, int h) {
        if (st != null && !st.isEmpty()) g.item(st, 10, (h - 16) / 2);
    }

    // ---------- recipes ----------

    private static final String R_TITLE = "New recipe unlocked!", R_SUB = "View in crafting table";

    public static int recipeWidth() { return width(Math.max(font().width(L.t(R_TITLE)), font().width(L.t(R_SUB)))); }

    public static void recipe(Object toast, GuiGraphicsExtractor g) {
        int w = recipeWidth();
        slide(g, H);
        frame(g, w, H);
        try {
            List<?> items = (List<?>) get(toast, "recipeItems");
            int i = (Integer) get(toast, "displayedRecipeIndex");
            if (items != null && !items.isEmpty()) {
                Object e = items.get(Math.max(0, Math.min(items.size() - 1, i)));
                Object st = get(e, "unlockedItem");   // Entry is a package-private record: read its field directly
                icon(g, (ItemStack) st, H);
            }
        } catch (Throwable ignored) {}
        g.text(font(), L.t(R_TITLE), TEXT_X, 8, 0xFFFFFFFF, false);
        g.text(font(), L.t(R_SUB), TEXT_X, 18, 0xFFA8A8A8, false);
    }

    /** For the settings' preview: the recipe pop-up with this item. */
    public static void sample(GuiGraphicsExtractor g, ItemStack st) {
        int w = recipeWidth();
        frame(g, w, H);
        icon(g, st, H);
        g.text(font(), L.t(R_TITLE), TEXT_X, 8, 0xFFFFFFFF, false);
        g.text(font(), L.t(R_SUB), TEXT_X, 18, 0xFFA8A8A8, false);
    }

    // ---------- advancements ----------

    private static String[] advTexts(Object toast) {
        try {
            Object holder = get(toast, "advancement");
            Object adv = holder.getClass().getMethod("value").invoke(holder);
            Object disp = ((java.util.Optional<?>) adv.getClass().getMethod("display").invoke(adv)).orElse(null);
            if (disp == null) return null;
            Object type = disp.getClass().getMethod("getType").invoke(disp);
            Object head = type.getClass().getMethod("getDisplayName").invoke(type);
            Object title = disp.getClass().getMethod("getTitle").invoke(disp);
            return new String[] { str(head), str(title), String.valueOf(type) };
        } catch (Throwable t) { return null; }
    }

    public static int advancementWidth(Object toast) {
        String[] t = advTexts(toast);
        if (t == null) return 160;
        return width(Math.max(font().width(t[0]), font().width(t[1])));
    }

    public static boolean advancement(Object toast, GuiGraphicsExtractor g) {
        String[] t = advTexts(toast);
        if (t == null) return false;
        int w = advancementWidth(toast);
        slide(g, H);
        frame(g, w, H);
        try { icon(g, (ItemStack) get(toast, "iconItem"), H); } catch (Throwable ignored) {}
        boolean challenge = t[2].equals("CHALLENGE");
        g.text(font(), t[0], TEXT_X, 8, challenge ? 0xFFFF88FF : 0xFFFFFFFF, false);   // the challenge header stays pink, like Java
        g.text(font(), t[1], TEXT_X, 18, 0xFFA8A8A8, false);
        return true;
    }

    // ---------- Java's system messages (backups, errors, ...) ----------

    public static int systemWidth(Object toast) {
        int m = 0;
        try {
            for (String n : new String[] { "titleLines", "messageLines" })
                for (Object seq : (List<?>) get(toast, n)) m = Math.max(m, seqWidth(seq));
        } catch (Throwable ignored) {}
        return Math.max(120, 12 + m + PAD_R);
    }

    public static int systemHeight(Object toast) {
        try { return Math.max(H, 14 + 10 * (((List<?>) get(toast, "titleLines")).size() + ((List<?>) get(toast, "messageLines")).size())); } catch (Throwable t) { return H; }
    }

    public static void system(Object toast, GuiGraphicsExtractor g) {
        int w = systemWidth(toast), h = systemHeight(toast);
        slide(g, h);
        frame(g, w, h);
        try {
            int y = 7 + (h - systemHeight(toast)) / 2;
            for (Object seq : (List<?>) get(toast, "titleLines")) { seqText(g, seq, 12, y, 0xFFFFFFFF); y += 10; }
            for (Object seq : (List<?>) get(toast, "messageLines")) { seqText(g, seq, 12, y, 0xFFA8A8A8); y += 10; }
        } catch (Throwable ignored) {}
    }

    // ---------- helpers ----------

    private static Object get(Object o, String n) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass())
            try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException ignored) {}
        throw new NoSuchFieldException(n);
    }

    private static String str(Object component) {
        try { return (String) component.getClass().getMethod("getString").invoke(component); } catch (Throwable t) { return String.valueOf(component); }
    }

    private static Method seqW, seqT;

    private static int seqWidth(Object seq) {
        try {
            if (seqW == null) for (Method m : Font.class.getMethods())
                if (m.getName().equals("width") && m.getParameterCount() == 1 && m.getParameterTypes()[0].getSimpleName().equals("FormattedCharSequence")) seqW = m;
            return (Integer) seqW.invoke(font(), seq);
        } catch (Throwable t) { return 100; }
    }

    private static void seqText(GuiGraphicsExtractor g, Object seq, int x, int y, int col) {
        try {
            if (seqT == null) for (Method m : g.getClass().getMethods())
                if (m.getName().equals("text") && m.getParameterCount() == 6 && m.getParameterTypes()[1].getSimpleName().equals("FormattedCharSequence")) seqT = m;
            seqT.invoke(g, font(), seq, x, y, col, false);
        } catch (Throwable ignored) {}
    }
}
