package dev.bedrockui.menu;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZRealmHub extends Screen {
   private final Screen vanillaConfig;
   private final Screen back;
   private final long serverId;
   private volatile Object server;
   private volatile Object subscription;
   private volatile Object tier;
   private volatile List<Object> backups;
   private volatile Set<String> onlineNames = Set.of();
   private volatile boolean loaded;
   private Object worldsTab;
   private int tab = 0;
   private final int[] page = new int[]{0, 0, 0, 0};
   private int selSlot = -1;
   private float scroll;
   private float contentH;
   private int[] bar;
   private boolean dragBar;
   private double dragOff;
   private final List<int[]> boxes = new ArrayList<>();
   private final List<Runnable> actions = new ArrayList<>();
   private int mx;
   private int my;
   private int clipTop = -1;
   private int clipBottom = Integer.MAX_VALUE;
   private String popTitle;
   private List<String> popLabels;
   private List<Runnable> popActions;
   private final StringBuilder search = new StringBuilder();
   private String nameEdit;
   private String descEdit;
   private int focus = -1;
   private boolean sortAsc = true;
   private boolean onlyOnline;
   private String toast;
   private long toastUntil;
   private int dragSlider = -1;
   private int[] sliderBox0;
   private int[] sliderBox1;
   private int renderDist = -1;
   private int simDist = -1;
   static final String[] IC_FEED = new String[]{
      "................",
      ".aaaaaaaaa......",
      ".a.......a......",
      ".a.aaaaa.a......",
      ".a.......a......",
      ".a.aaaaa.a......",
      ".a.......a......",
      ".a.aaaa.aa......",
      ".a......a.bb.bb.",
      ".aaaaaaa.bbbbbbb",
      "..........bbbbb.",
      "...........bbb..",
      "............b...",
      "................",
      "................",
      "................"
   };
   static final String[] IC_MEMBERS = new String[]{
      "................",
      "....aaaa........",
      "...a....a.......",
      "...a....a.......",
      "...a....a.......",
      "....a..a........",
      "..aa....aa......",
      ".a........a.bbb.",
      ".a........ab...b",
      ".a........ab.b.b",
      ".aaaaaaaaaab...b",
      "............bbb.",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_SLOTS = new String[]{
      "................",
      ".....aaaaaa.....",
      "...aa.bbbb.aa...",
      "..a.bbbbbbb..a..",
      "..abbb...bbbba..",
      ".abbb.....bbbba.",
      ".abb......bbbba.",
      ".abbb....bbbbba.",
      "..abbbbbbbbbba..",
      "..a.bbbbbbbb.a..",
      "...aa.bbbb.aa...",
      ".....aaaaaa.....",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_SAVE = new String[]{
      "................",
      ".aaaaaaaaaaaa...",
      ".a..bbbbbb..aa..",
      ".a..bbbbbb...a..",
      ".a..bbbbbb...a..",
      ".a...........a..",
      ".a.aaaaaaaa..a..",
      ".a.a......a..a..",
      ".a.a......a..a..",
      ".a.a......a..a..",
      ".aaaaaaaaaaaaa..",
      "................",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_INVITE = new String[]{
      "................",
      "....aaaa........",
      "...a....a.......",
      "...a....a.......",
      "...a....a.......",
      "....a..a....a...",
      "..aa....aa..a...",
      ".a........aaaaa.",
      ".a........a.a...",
      ".a........a.a...",
      ".aaaaaaaaaa.....",
      "................",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_SEARCH = new String[]{
      "................",
      "...aaaa.........",
      "..a....a........",
      ".a......a.......",
      ".a......a.......",
      ".a......a.......",
      "..a....a........",
      "...aaaaaa.......",
      "........aa......",
      ".........aa.....",
      "..........aa....",
      "...........a....",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_FILTER = new String[]{
      "................",
      ".aaaaaaaaaaaaaa.",
      "..a..........a..",
      "...a........a...",
      "....a......a....",
      ".....a....a.....",
      "......a..a......",
      "......a..a......",
      "......a..a......",
      "......a..a......",
      "......aaaa......",
      "................",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_SORT = new String[]{
      "................",
      "...a........a...",
      "..aaa.......a...",
      ".a.a.a......a...",
      "...a........a...",
      "...a........a...",
      "...a.....a.a.a..",
      "...a......aaa...",
      "...a.......a....",
      "................",
      "................",
      "................",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_INFO = ZRealms.INFO;
   static final String[] IC_DOTS = new String[]{
      "................",
      "................",
      ".......aa.......",
      ".......aa.......",
      "................",
      "................",
      ".......aa.......",
      ".......aa.......",
      "................",
      "................",
      ".......aa.......",
      ".......aa.......",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_CAL = new String[]{
      "................",
      "..a........a....",
      ".aaaaaaaaaaaaa..",
      ".a...........a..",
      ".aaaaaaaaaaaaa..",
      ".a.a.a.a.a.a.a..",
      ".a...........a..",
      ".a.a.a.a.a.a.a..",
      ".a...........a..",
      ".a.a.a.a.a.a.a..",
      ".aaaaaaaaaaaaa..",
      "................",
      "................",
      "................",
      "................",
      "................"
   };
   static final String[] IC_LINK = new String[]{
      "................",
      ".aaaaaa..aaaaaa.",
      ".a.......aa...a.",
      ".a......a.a...a.",
      ".a.....a..a.....",
      ".a....a.........",
      ".a...a..........",
      ".a..............",
      ".a.............a",
      ".a.............a",
      ".aaaaaaaaaaaaaaa",
      "................",
      "................",
      "................",
      "................",
      "................"
   };
   private static final Map<Object, Object> profiles = new HashMap<>();
   private static Method faceDraw;
   private static boolean faceLooked;
   private final ZNav nav = new ZNav();

   public ZRealmHub(Screen vanillaConfig) {
        super(Component.literal(L.t("Realm")));
        this.vanillaConfig = vanillaConfig;
        Screen last = null; long id = 0; Object srv = null;
        try { Field f = vanillaConfig.getClass().getDeclaredField("lastScreen"); f.setAccessible(true); last = (Screen) f.get(vanillaConfig); } catch (Throwable ignored) {}
        try { Field f = vanillaConfig.getClass().getDeclaredField("serverId"); f.setAccessible(true); id = f.getLong(vanillaConfig); } catch (Throwable ignored) {}
        try { Field f = vanillaConfig.getClass().getDeclaredField("serverData"); f.setAccessible(true); srv = f.get(vanillaConfig); } catch (Throwable ignored) {}
        this.back = last; this.serverId = id; this.server = srv;
    }

   @Override public boolean isPauseScreen() { return false; }

   @Override
    protected void init() {
        fetch();
    }

   // ---------- data ----------

    private static Object client() throws Exception {
        return Class.forName("com.mojang.realmsclient.client.RealmsClient").getMethod("getOrCreate").invoke(null);
    }

   private static Object callClient(String name, Object... args) throws Exception {
        Object c = client();
        for (Method m : c.getClass().getMethods())
            if (m.getName().equals(name) && m.getParameterCount() == args.length) return m.invoke(c, args);
        throw new NoSuchMethodException(name);
    }

   private void fetch() {
        Thread t = new Thread(() -> {
            try {
                Object s = callClient("getOwnRealm", serverId);
                server = s;
                try { subscription = callClient("subscriptionFor", serverId); } catch (Throwable ignored) {}
                try { tier = callClient("getRealmTierConfiguration", serverId); } catch (Throwable ignored) {}
                try {
                    Object bl = callClient("backupsFor", serverId);
                    Object list = bl.getClass().getMethod("backups").invoke(bl);
                    backups = list instanceof List<?> l ? new ArrayList<>(l) : List.of();
                } catch (Throwable ignored) { backups = List.of(); }
                try {
                    Object stats = callClient("getLiveStats");
                    Object profiles = stats.getClass().getMethod("getProfileResultsFor", long.class).invoke(stats, serverId);
                    java.util.Set<String> names = new java.util.HashSet<>();
                    if (profiles instanceof java.util.Collection<?> c) for (Object p : c) {
                        try {
                            Object gp = p.getClass().getMethod("partialProfile").invoke(p);
                            Object n = gp.getClass().getMethod("name").invoke(gp);
                            if (n != null) names.add(String.valueOf(n).toLowerCase());
                        } catch (Throwable ignored) {}
                    }
                    onlineNames = names;
                } catch (Throwable ignored) {}
                loaded = true;
            } catch (Throwable e) {
                System.out.println("[Orevista/Realm hub] load " + (e.getCause() != null ? e.getCause() : e));
                loaded = true;
            }
        }, "ans-realm-hub");
        t.setDaemon(true);
        t.start();
    }

   private static Object get(Object o, String field) {
        if (o == null) return null;
        try { return o.getClass().getField(field).get(o); } catch (Throwable t) { return null; }
    }

   private static Object rec(Object o, String accessor) {
        if (o == null) return null;
        try { return o.getClass().getMethod(accessor).invoke(o); } catch (Throwable t) { return null; }
    }

   private String realmName() { Object n = get(server, "name"); return n == null ? L.t("Realm") : String.valueOf(n); }

   private int activeSlot() { Object v = get(server, "activeSlot"); return v instanceof Integer i ? i : 1; }

   private boolean minigame() {
        try { return (boolean) server.getClass().getMethod("isMinigameActive").invoke(server); } catch (Throwable t) { return false; }
    }

   private Object slot(int i) {
        Object slots = get(server, "slots");
        return slots instanceof java.util.Map<?, ?> m ? m.get(i) : null;
    }

   private String slotName(int i) {
        try { Object n = server.getClass().getMethod("getWorldName", int.class).invoke(server, i); if (n != null && !String.valueOf(n).isBlank()) return String.valueOf(n); } catch (Throwable ignored) {}
        return L.t("World ") + i;
    }

   private boolean slotEmpty(int i) {
        // vanilla marks never used slots with an "empty" flag on the options
        Object s = slot(i);
        Object opts = get(s, "options");
        Object empty = get(opts, "empty");
        return Boolean.TRUE.equals(empty);
    }

   private String slotGameMode(int i) {
        Object opts = get(slot(i), "options");
        Object gm = get(opts, "gameMode");
        boolean hc = false;
        try { hc = (boolean) slot(i).getClass().getMethod("isHardcore").invoke(slot(i)); } catch (Throwable ignored) {}
        if (hc) return L.t("Hardcore");
        return gm instanceof Integer g ? switch (g) { case 1 -> L.t("Creative"); case 2 -> L.t("Adventure"); case 3 -> L.t("Spectator"); default -> L.t("Survival"); } : L.t("Survival");
    }

   // ---------- vanilla helpers ----------

    private Object worldsTab() {
        if (worldsTab != null || server == null) return worldsTab;
        try {
            Class<?> c = Class.forName("com.mojang.realmsclient.gui.screens.configuration.RealmsWorldsTab");
            worldsTab = c.getConstructors()[0].newInstance(vanillaConfig, minecraft, server);
            try { Field f = vanillaConfig.getClass().getDeclaredField("serverData"); f.setAccessible(true); f.set(vanillaConfig, server); } catch (Throwable ignored) {}
        } catch (Throwable t) { System.out.println("[Orevista/Realm hub] worlds tab " + (t.getCause() != null ? t.getCause() : t)); }
        return worldsTab;
    }

   private void worlds(String method, Object... args) {
        Object wt = worldsTab();
        if (wt == null) return;
        try {
            for (Method m : wt.getClass().getDeclaredMethods())
                if (m.getName().equals(method) && m.getParameterCount() == args.length) { m.setAccessible(true); m.invoke(wt, args); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Realm hub] " + method + " " + (t.getCause() != null ? t.getCause() : t)); }
    }

   private void open(String cls, Object... args) {
        try {
            Class<?> c = Class.forName(cls);
            for (java.lang.reflect.Constructor<?> k : c.getConstructors()) {
                if (k.getParameterCount() != args.length) continue;
                Class<?>[] p = k.getParameterTypes();
                boolean ok = true;
                for (int i = 0; i < p.length; i++) if (args[i] != null && !wrap(p[i]).isInstance(args[i])) { ok = false; break; }
                if (ok) { minecraft.gui.setScreen((Screen) k.newInstance(args)); return; }
            }
            System.out.println("[Orevista/Realm hub] no constructor " + cls);
        } catch (Throwable t) { System.out.println("[Orevista/Realm hub] " + cls + " " + (t.getCause() != null ? t.getCause() : t)); }
    }

   private static Class<?> wrap(Class<?> c) {
        if (!c.isPrimitive()) return c;
        if (c == int.class) return Integer.class; if (c == long.class) return Long.class; if (c == boolean.class) return Boolean.class;
        return c;
    }

   private void background(String what, java.util.concurrent.Callable<?> job) {
        Thread t = new Thread(() -> {
            try { job.call(); say(what); fetch(); }
            catch (Throwable e) { say(L.t("It didn't work: ") + (e.getCause() != null ? e.getCause().getMessage() : e.getMessage())); }
        }, "ans-realm-action");
        t.setDaemon(true);
        t.start();
    }

   private void say(String s) { toast = s; toastUntil = System.currentTimeMillis() + 3000; }

   private void link(java.net.URI uri) {
        try { Class.forName("net.minecraft.client.gui.screens.ConfirmLinkScreen").getMethod("confirmLinkNow", Screen.class, java.net.URI.class).invoke(null, this, uri); }
        catch (Throwable t) { System.out.println("[Orevista/Realm hub] link " + t); }
    }

   private void play() {
        try {
            for (Method m : Class.forName("com.mojang.realmsclient.RealmsMainScreen").getMethods())
                if (m.getName().equals("play") && m.getParameterCount() == 2) { m.invoke(null, server, this); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Realm hub] play " + t); }
    }

   private void goBack() {
        commitFields();
        minecraft.gui.setScreen(back);
    }

   // ---------- drawing helpers ----------

    private float ts() { return ZText.crisp(Math.max(0.75f, height / 330f)); }

   private void hit(int x0, int y0, int x1, int y1, Runnable r) {
        int top = Math.max(Math.round(height * 0.078f) + 3, clipTop);
        y1 = Math.min(y1, clipBottom);
        if (y1 <= top || y0 >= y1) return;
        boxes.add(new int[] { x0, Math.max(y0, top), x1, y1 });
        actions.add(r);
    }

   private boolean over(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

   /** style 0 light, 1 purple, 2 green, 3 disabled */
    private void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int style, Runnable r) {
        boolean hov = style != 3 && over(x, y, x + w, y + h);
        int face, shade, top, col;
        if (style == 1) { face = hov ? 0xFF8C5DF0 : 0xFF7A4BE3; shade = 0xFF4B2A99; top = 0xFFA27EF6; col = 0xFFFFFFFF; }
        else if (style == 2) { face = hov ? 0xFF4C9A35 : 0xFF3C8527; shade = 0xFF1D4D13; top = 0xFF5BB045; col = 0xFFFFFFFF; }
        else if (style == 3) { face = 0xFF8B8B8D; shade = 0xFF58585A; top = 0xFF9A9A9C; col = 0xFF5A5A5C; }
        else { face = hov ? 0xFFB1B2B5 : 0xFFD0D1D4; shade = 0xFF58585A; top = 0xFFF4F6F9; col = 0xFF2B2B2B; }
        int o = Math.max(2, Math.round(height / 360f)), sh = Math.max(3, Math.round(h * 0.09f));
        g.fill(x - o, y - o, x + w + o, y + h + o, hov ? 0xFFFFFFFF : 0xFF1E1E1E);
        g.fill(x, y, x + w, y + h, shade);
        g.fill(x, y, x + w, y + h - sh, face);
        g.fill(x, y, x + w, y + Math.max(1, o / 2), top);
        if (!label.isEmpty()) ZText.boxLabel(g, font, label, x + w / 2f, y + (h - sh) / 2f, w - 10, h - sh - 2, ts(), col);
        if (style != 3 && r != null) hit(x, y, x + w, y + h, r);
    }

   private void iconButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, String[] icon, int style, Runnable r) {
        button(g, x, y, w, h, "", style, r);
        int sh = Math.max(3, Math.round(h * 0.09f));
        int col = style == 1 || style == 2 ? 0xFFFFFFFF : 0xFF2B2B2B;
        float ts = ts(), isz = (h - sh) * 0.5f, gap = label.isEmpty() ? 0 : isz * 0.35f, tw = font.width(label) * ZText.crisp(ts);
        float sx = x + (w - isz - gap - tw) / 2f, cy = y + (h - sh) / 2f;
        ZPlay.drawIcon(g, icon, new int[] { col, col }, sx, cy - isz / 2f, isz);
        if (!label.isEmpty()) ZText.draw(g, font, label, sx + isz + gap, cy, ts, col, false, false);
    }

   private int section(GuiGraphicsExtractor g, int x0, int x1, int y, String label) {
        float ts = ts();
        int th = Math.round(height * 0.04f), tw = Math.round(font.width(label) * ZText.crisp(ts * 0.85f) + width * 0.012f);
        g.fill(x0, y, x0 + tw, y + th, 0xFF6C3FD1);
        ZText.draw(g, font, label, x0 + width * 0.006f, y + th / 2f, ts * 0.85f, 0xFFFFFFFF, false, false);
        int rule = Math.max(2, height / 180);
        g.fill(x0, y + th, x1, y + th + rule, 0xFF6C3FD1);
        return y + th + rule;
    }

   private int para(GuiGraphicsExtractor g, String text, float x, int y, float maxW, float sc, int col) {
        float k = ZText.crisp(sc), lh = 10 * k + 1;
        for (String line : ZText.wrap(font, text, maxW, k)) { ZText.draw(g, font, line, x, y + lh / 2f, k, col, false, false); y += Math.round(lh); }
        return y;
    }

   private void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int face) {
        g.fill(x0, y0, x1, y1, 0xFF1E1E1E);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, face);
    }

   private void field(GuiGraphicsExtractor g, int x, int y, int w, int h, String value, String placeholder, int id, boolean multi) {
        boolean foc = focus == id;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, foc ? 0xFFFFFFFF : 0xFF1E1E1E);
        g.fill(x, y, x + w, y + h, 0xFF313233);
        boolean ph = value.isEmpty() && !foc;
        String shown = ph ? placeholder : value + (foc && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        float ts = ts();
        if (multi) para(g, shown, x + width * 0.01f, y + Math.round(height * 0.02f), w - width * 0.02f, ts, ph ? 0xFF8B8B8D : 0xFFFFFFFF);
        else {
            while (font.width(shown) * ZText.crisp(ts) > w - width * 0.02f && shown.length() > 1) shown = shown.substring(1);
            ZSel.markText(g, this, foc, font, shown, value, x + width * 0.01f, y + h / 2f, ts);
            ZText.draw(g, font, shown, x + width * 0.01f, y + h / 2f, ts, ph ? 0xFF8B8B8D : 0xFFFFFFFF, false, false);
        }
        hit(x, y, x + w, y + h, () -> focusField(id));
        boxes.set(boxes.size() - 1, append(boxes.get(boxes.size() - 1), id));
    }

   private static int[] append(int[] a, int v) { int[] r = java.util.Arrays.copyOf(a, a.length + 1); r[a.length] = v; return r; }

   private void focusField(int id) {
        if (focus != id) commitFields();
        focus = id;
        textInput(true);
    }

   private void textInput(boolean on) {
        try {
            for (Method m : minecraft.getClass().getMethods())
                if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2) { m.invoke(minecraft, this, on); return; }
        } catch (Throwable ignored) {}
    }

   /** Name / description are saved when you leave the box (like Bedrock). */
    private void commitFields() {
        int was = focus;
        focus = -1;
        textInput(false);
        if ((was == 1 || was == 2) && server != null && nameEdit != null) {
            String n = nameEdit.trim(), d = descEdit == null ? "" : descEdit.trim();
            Object oldN = get(server, "name"), oldD = get(server, "motd");
            if (n.isEmpty() || (n.equals(String.valueOf(oldN)) && d.equals(oldD == null ? "" : String.valueOf(oldD)))) return;
            saveNameDesc(n, d);
        }
    }

   private void saveNameDesc(String n, String d) {
        // vanilla's own settings tab does the save (it knows the region / distance values to send with it)
        try {
            Class<?> c = Class.forName("com.mojang.realmsclient.gui.screens.configuration.RealmsSettingsTab");
            java.lang.reflect.Constructor<?> k = c.getConstructors()[0];
            Object tabObj = k.newInstance(vanillaConfig, minecraft, server, tier, new java.util.HashMap<>());
            Field ne = c.getDeclaredField("nameEdit"), de = c.getDeclaredField("descEdit");
            ne.setAccessible(true); de.setAccessible(true);
            Object nb = ne.get(tabObj), db = de.get(tabObj);
            nb.getClass().getMethod("setValue", String.class).invoke(nb, n);
            db.getClass().getMethod("setValue", String.class).invoke(db, d);
            try { Field f = vanillaConfig.getClass().getDeclaredField("serverData"); f.setAccessible(true); f.set(vanillaConfig, server); } catch (Throwable ignored) {}
            Object ok = c.getMethod("save").invoke(tabObj);
            say(Boolean.FALSE.equals(ok) ? L.t("Couldn't save") : L.t("Saved"));
            fetch();
        } catch (Throwable t) { say(L.t("Couldn't save")); System.out.println("[Orevista/Realm hub] save " + (t.getCause() != null ? t.getCause() : t)); }
    }

   // ---------- main draw ----------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        boolean modal = popLabels != null;
        mx = modal ? -1 : mouseX; my = modal ? -1 : mouseY;
        boxes.clear(); actions.clear();
        int W = width, H = height, topH = Math.round(H * 0.078f);
        float ts = ts();

        // tabs
        String[] tabs = { L.t("Community"), L.t("Timeline"), L.t("World"), L.t("Settings") };
        float[] tx = { 0.023f, 0.263f, 0.501f, 0.741f, 0.978f };
        int ty = Math.round(H * 0.136f), th = Math.round(H * 0.077f);
        for (int i = 0; i < 4; i++) {
            int x0 = Math.round(W * tx[i]), x1 = Math.round(W * tx[i + 1]) - Math.round(W * 0.003f);
            boolean sel = tab == i, hov = !sel && over(x0, ty, x1, ty + th);
            int y = sel ? ty + Math.round(H * 0.006f) : ty, sh = Math.max(2, th / 14);
            g.fill(x0 - 1, y - 1, x1 + 1, y + th + 1, 0xFF1E1E1E);
            g.fill(x0, y, x1, y + th, sel ? 0xFF1E1E1E : 0xFF313233);
            g.fill(x0, y, x1, y + th - sh, sel ? 0xFF313233 : hov ? 0xFF5C5D5F : 0xFF48494A);
            if (!sel) g.fill(x0, y, x1, y + 1, 0xFF6D6E70);
            ZText.draw(g, font, tabs[i], (x0 + x1) / 2f, y + (th - sh) / 2f, ts, 0xFFFFFFFF, true, false);
            if (sel) { int uw = Math.round(font.width(tabs[i]) * ZText.crisp(ts) * 0.55f); g.fill((x0 + x1) / 2 - uw / 2, y + th - sh - 4, (x0 + x1) / 2 + uw / 2, y + th - sh - 1, 0xFFFFFFFF); }
            final int k = i;
            if (!sel) hit(x0, ty, x1, ty + th, () -> { commitFields(); tab = k; scroll = 0; });
        }

        int top = Math.round(H * 0.239f);
        if (server == null) {
            ZText.draw(g, font, loaded ? L.t("Couldn't load the Realm") : L.t("Loading…"), W / 2f, H * 0.5f, ts, 0xFFFFFFFF, true, false);
        } else {
            switch (tab) {
                case 0 -> community(g, top, ts);
                case 1 -> timeline(g, top, ts);
                case 2 -> world(g, top, ts);
                default -> settings(g, top, ts);
            }
        }

        // top bar
        g.fill(0, 0, W, topH, 0xFFE6E8EB);
        g.fill(0, topH, W, topH + 3, 0xFFB1B2B5);
        int bw = Math.round(W * 0.042f);
        if (over(0, 0, bw, topH)) g.fill(0, 0, bw, topH, 0xFFD0D1D4);
        ZPlay.drawIcon(g, ZPlay.IC_BACK, ZPlay.IC_BACK_P, bw / 2f - topH * 0.25f, topH * 0.25f, topH * 0.5f);
        boxes.add(new int[] { 0, 0, bw, topH }); actions.add(this::goBack);
        ZText.draw(g, font, L.f("%s Hub", realmName()).toUpperCase(), W / 2f, topH / 2f, ts * 1.25f, 0xFF2B2B2B, true, true);

        if (toast != null && System.currentTimeMillis() < toastUntil) {
            float tw = font.width(toast) * ZText.crisp(ts) + W * 0.03f;
            int y0 = H - Math.round(H * 0.12f), y1 = y0 + Math.round(H * 0.07f);
            g.fill(Math.round(W / 2f - tw / 2), y0, Math.round(W / 2f + tw / 2), y1, 0xE0202020);
            ZText.draw(g, font, toast, W / 2f, (y0 + y1) / 2f, ts, 0xFFFFFFFF, true, false);
        }

        if (modal) { mx = mouseX; my = mouseY; boxes.clear(); actions.clear(); drawPopup(g, ts); }
        nav.draw(g, boxes, Math.max(1, height / 270));
    }

   /** Left list (Bedrock's side menu). */
    private void sideMenu(GuiGraphicsExtractor g, int top, String[] labels, String[][] icons, int tabIndex) {
        int W = width, H = height;
        int x0 = Math.round(W * 0.023f), x1 = Math.round(W * 0.253f), ih = Math.round(H * 0.089f);
        int band = Math.round(H * 0.031f);
        int y1 = top + band + labels.length * ih + Math.round(H * 0.012f);
        g.fill(x0, top, x1, y1, 0xFF1E1E1E);
        g.fill(x0 + 1, top + 1, x1 - 1, y1 - 1, 0xFF313233);
        g.fill(x0 + 1, top + 1, x1 - 1, top + band, 0xFF48494A);
        for (int i = 0; i < labels.length; i++) {
            int y = top + band + i * ih;
            boolean sel = page[tabIndex] == i, hov = over(x0, y, x1, y + ih);
            if (sel) g.fill(x0 + 1, y, x1 - 1, y + ih, 0xFF48494A);
            if (hov) { g.fill(x0 + 1, y, x1 - 1, y + 2, 0xFFFFFFFF); g.fill(x0 + 1, y + ih - 2, x1 - 1, y + ih, 0xFFFFFFFF); g.fill(x0 + 1, y, x0 + 3, y + ih, 0xFFFFFFFF); g.fill(x1 - 3, y, x1 - 1, y + ih, 0xFFFFFFFF); }
            float lx = W * 0.039f;
            if (icons != null && icons[i] != null) {
                float isz = H * 0.045f;
                ZPlay.drawIcon(g, icons[i], new int[] { 0xFFFFFFFF, 0xFFFFFFFF }, lx, y + ih / 2f - isz / 2f, isz);
                lx = W * 0.073f;
            }
            ZText.fit(g, font, labels[i], lx, y + ih / 2f, x1 - lx - W * 0.008f, ts(), 0xFFFFFFFF, false, false);
            final int k = i;
            hit(x0, y, x1, y + ih, () -> {
                commitFields();
                if (tabIndex == 0 && k == 1) { open("com.mojang.realmsclient.gui.screens.configuration.RealmsInviteCodesScreen", vanillaConfig, server); return; }
                page[tabIndex] = k; scroll = 0;
            });
        }
    }

   private void scrollArea(GuiGraphicsExtractor g, int x0, int y0, int x1, Body body) {
        int H = height, y1 = H - Math.round(H * 0.03f);
        g.enableScissor(x0, y0, x1 + Math.round(width * 0.02f), y1);
        clipTop = y0; clipBottom = y1;
        int end = body.draw(y0 - Math.round(scroll));
        clipTop = -1; clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        contentH = end + scroll - y0;
        int viewH = y1 - y0;
        float max = Math.max(0, contentH - viewH);
        if (scroll > max) scroll = max;
        bar = null;
        if (max > 0) {
            int sw = Math.max(6, Math.round(width * 0.008f)), sx = x1 + Math.round(width * 0.004f);
            int thumb = Math.max(24, Math.round(viewH * viewH / contentH));
            int pos = y0 + Math.round((viewH - thumb) * (scroll / max));
            g.fill(sx, y0, sx + sw, y1, 0xFF1E1E1E);
            boolean hov = dragBar || over(sx - 4, y0, sx + sw + 4, y1);
            g.fill(sx + 1, pos, sx + sw - 1, pos + thumb, hov ? 0xFFFFFFFF : 0xFFE6E8EB);
            bar = new int[] { sx - 4, y0, sx + sw + 4, y1, thumb };
        }
    }

   // ---------- Comunidad ----------

    private void community(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height;
        sideMenu(g, top, new String[] { L.t("Members"), L.t("Invite Codes") }, new String[][] { IC_MEMBERS, IC_FEED }, 0);
        int x0 = Math.round(W * 0.269f), x1 = Math.round(W * 0.973f);
        int bh = Math.round(H * 0.078f), mid = Math.round(W * 0.62f);
        iconButton(g, x0, top, mid - Math.round(W * 0.004f) - x0, bh, L.t("Invite Members to the Realm"), IC_INVITE, 1,
            () -> open("com.mojang.realmsclient.gui.screens.configuration.RealmsInviteScreen", vanillaConfig, server));
        button(g, mid + Math.round(W * 0.004f), top, x1 - mid - Math.round(W * 0.004f), bh, L.t("Member Settings"), 0,
            () -> open("com.mojang.realmsclient.gui.screens.configuration.RealmsInviteCodesScreen", vanillaConfig, server));
        int sy = top + Math.round(H * 0.096f), sh = Math.round(H * 0.084f);
        int sx1 = Math.round(W * 0.859f);
        g.fill(x0 - 1, sy - 1, sx1 + 1, sy + sh + 1, focus == 0 ? 0xFFFFFFFF : 0xFF1E1E1E);
        g.fill(x0, sy, sx1, sy + sh, 0xFF313233);
        float isz = sh * 0.45f;
        ZFriends.drawSearchGlyph(g, Math.round(x0 + W * 0.012f), Math.round(sy + sh / 2f - isz / 2f), Math.round(isz), 0xFFB1B2B5);
        String sv = search.toString();
        boolean ph = sv.isEmpty() && focus != 0;
        ZSel.markText(g, this, focus == 0, font, sv, sv, x0 + W * 0.035f, sy + sh / 2f, ts);
        ZText.draw(g, font, ph ? L.t("Search Realm members") : sv + (focus == 0 && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : ""), x0 + W * 0.035f, sy + sh / 2f, ts, ph ? 0xFF8B8B8D : 0xFFFFFFFF, false, false);
        hit(x0, sy, sx1, sy + sh, () -> focusField(0));
        if (!boxes.isEmpty()) boxes.set(boxes.size() - 1, append(boxes.get(boxes.size() - 1), 0));
        int fx = Math.round(W * 0.865f), fw = Math.round(W * 0.048f);
        iconButton(g, fx, sy, fw, sh, "", IC_FILTER, onlyOnline ? 1 : 0, () -> { onlyOnline = !onlyOnline; say(onlyOnline ? L.t("Online Members Only") : L.t("All Members")); });
        iconButton(g, x1 - fw, sy, fw, sh, "", IC_SORT, 0, () -> { sortAsc = !sortAsc; say(sortAsc ? L.t("Sort A-Z") : L.t("Sort Z-A")); });

        int listTop = sy + sh + Math.round(H * 0.018f);
        scrollArea(g, x0, listTop, x1, y -> {
            String q = search.toString().toLowerCase();
            // owner
            Object owner = get(server, "owner");
            y = section(g, x0, x1, y, L.t("Owner"));
            y = memberRow(g, x0, x1, y, owner == null ? "" : String.valueOf(owner), get(server, "ownerUUID"), true, true, true, null) + Math.round(H * 0.02f);
            List<Object> accepted = new ArrayList<>(), pending = new ArrayList<>();
            Object pl = get(server, "players");
            if (pl instanceof java.util.Collection<?> c) for (Object p : c) {
                String n = String.valueOf(get(p, "name"));
                if (!q.isEmpty() && !n.toLowerCase().contains(q)) continue;
                boolean on = Boolean.TRUE.equals(get(p, "online")) || onlineNames.contains(n.toLowerCase());
                if (onlyOnline && !on) continue;
                (Boolean.TRUE.equals(get(p, "accepted")) ? accepted : pending).add(p);
            }
            java.util.Comparator<Object> cmp = java.util.Comparator.comparing(p -> String.valueOf(get(p, "name")).toLowerCase());
            if (!sortAsc) cmp = cmp.reversed();
            accepted.sort(cmp); pending.sort(cmp);
            if (!accepted.isEmpty()) {
                y = section(g, x0, x1, y, L.t("Members (") + accepted.size() + ")");
                for (Object p : accepted) y = memberRow(g, x0, x1, y, String.valueOf(get(p, "name")), get(p, "uuid"), Boolean.TRUE.equals(get(p, "operator")),
                    Boolean.TRUE.equals(get(p, "online")) || onlineNames.contains(String.valueOf(get(p, "name")).toLowerCase()), false, p);
                y += Math.round(H * 0.02f);
            }
            if (!pending.isEmpty()) {
                y = section(g, x0, x1, y, L.t("Pending Invites (") + pending.size() + ")");
                for (Object p : pending) y = memberRow(g, x0, x1, y, String.valueOf(get(p, "name")), get(p, "uuid"), false, false, false, p);
            }
            return y + Math.round(H * 0.02f);
        });
    }

   private void face(GuiGraphicsExtractor g, Object uuid, int x, int y, int size) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF1E1E1E);
        g.fill(x, y, x + size, y + size, 0xFF8A8A8A);
        if (!(uuid instanceof java.util.UUID u)) return;
        try {
            if (!faceLooked) {
                faceLooked = true;
                for (Method m : Class.forName("net.minecraft.client.gui.components.PlayerFaceExtractor").getMethods())
                    if (m.getName().equals("extractRenderState") && m.getParameterCount() == 5 && m.getParameterTypes()[1].getSimpleName().equals("ResolvableProfile")) faceDraw = m;
            }
            Object prof = profiles.computeIfAbsent(u, k -> {
                try { return Class.forName("net.minecraft.world.item.component.ResolvableProfile").getMethod("createUnresolved", java.util.UUID.class).invoke(null, u); }
                catch (Throwable t) { return null; }
            });
            if (faceDraw != null && prof != null) faceDraw.invoke(null, g, prof, x, y, size);
        } catch (Throwable t) { faceDraw = null; }
    }

   private int memberRow(GuiGraphicsExtractor g, int x0, int x1, int y, String name, Object uuid, boolean op, boolean online, boolean isOwner, Object player) {
        int W = width, H = height, rh = Math.round(H * 0.126f), infoW = Math.round(W * 0.07f);
        int rx1 = x1 - infoW - Math.round(W * 0.003f);
        panel(g, x0, y, rx1, y + rh, 0xFF48494A);
        int fs = Math.round(H * 0.094f), fx = x0 + Math.round(W * 0.009f), fy = y + (rh - fs) / 2;
        face(g, uuid, fx, fy, fs);
        if (online) { int d = Math.max(6, fs / 6); g.fill(fx + fs - d / 2 - 1, fy - d / 2 - 1, fx + fs + d / 2 + 1, fy + d / 2 + 1, 0xFF1E1E1E); g.fill(fx + fs - d / 2, fy - d / 2, fx + fs + d / 2, fy + d / 2, 0xFF52D14F); }
        float tx = fx + fs + W * 0.01f;
        ZText.fit(g, font, name, tx, y + rh * 0.36f, rx1 - tx - 8, ts(), 0xFFFFFFFF, false, false);
        String role = isOwner ? L.t("Operator") : player != null && !Boolean.TRUE.equals(get(player, "accepted")) ? L.t("Pending Invite") : op ? L.t("Operator") : L.t("Member");
        float isz = H * 0.03f;
        ZPlay.drawIcon(g, IC_MEMBERS, new int[] { 0xFFB1B2B5, 0xFFB1B2B5 }, tx, y + rh * 0.68f - isz / 2f, isz);
        ZText.draw(g, font, role, tx + isz + W * 0.004f, y + rh * 0.68f, ts(), 0xFFB1B2B5, false, false);
        // Info
        int ix = x1 - infoW;
        boolean hov = over(ix, y, x1, y + rh);
        panel(g, ix, y, x1, y + rh, hov ? 0xFF5C5D5F : 0xFF48494A);
        float is2 = H * 0.04f;
        ZPlay.drawIcon(g, IC_INFO, new int[] { 0xFFFFFFFF, 0xFFFFFFFF }, ix + infoW / 2f - is2 / 2f, y + rh * 0.38f - is2 / 2f, is2);
        ZText.draw(g, font, L.t("Info"), ix + infoW / 2f, y + rh * 0.74f, ts() * 0.8f, 0xFFFFFFFF, true, false);
        hit(ix, y, x1, y + rh, () -> memberMenu(name, uuid, op, isOwner, player));
        return y + rh + Math.round(H * 0.008f);
    }

   private void memberMenu(String name, Object uuid, boolean op, boolean isOwner, Object player) {
        List<String> l = new ArrayList<>(); List<Runnable> a = new ArrayList<>();
        if (!isOwner && uuid instanceof java.util.UUID u) {
            if (Boolean.TRUE.equals(get(player, "accepted"))) {
                if (op) { l.add(L.t("Remove Operator")); a.add(() -> background(L.t("No longer an operator"), () -> callClient("deop", serverId, u))); }
                else { l.add(L.t("Make Operator")); a.add(() -> background(L.t("Now an operator"), () -> callClient("op", serverId, u))); }
            }
            l.add(Boolean.TRUE.equals(get(player, "accepted")) ? L.t("Kick from Realm") : L.t("Cancel Invite"));
            a.add(() -> background(L.t("Done"), () -> { callClient("uninvite", serverId, u); return null; }));
        }
        popup(name, l, a);
    }

   // ---------- Timeline ----------

    private void timeline(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height;
        int lx0 = Math.round(W * 0.027f), lx1 = Math.round(W * 0.494f), y1 = Math.round(H * 0.799f);
        panel(g, lx0, top, lx1, y1, 0xFF313233);
        ZText.fit(g, font, L.t("WHO'S PLAYING NOW"), (lx0 + lx1) / 2f, top + H * 0.059f, lx1 - lx0 - W * 0.02f, ts * 1.1f, 0xFFFFFFFF, true, true);
        List<String> on = new ArrayList<>(onlineNames);
        java.util.Collections.sort(on);
        int ry = top + Math.round(H * 0.11f), rh = Math.round(H * 0.07f);
        if (on.isEmpty()) {
            para(g, L.t("No one is playing right now."), lx0 + W * 0.02f, ry, lx1 - lx0 - W * 0.04f, ts, 0xFFB1B2B5);
        } else for (String n : on) {
            if (ry + rh > y1 - 6) break;
            g.fill(lx0 + Math.round(W * 0.015f), ry, lx1 - Math.round(W * 0.015f), ry + rh - 4, 0xFF48494A);
            g.fill(lx0 + Math.round(W * 0.022f), ry + rh / 2 - 5, lx0 + Math.round(W * 0.022f) + 8, ry + rh / 2 + 3, 0xFF52D14F);
            ZText.draw(g, font, n, lx0 + W * 0.04f, ry + (rh - 4) / 2f, ts, 0xFFFFFFFF, false, false);
            ry += rh;
        }
        int rx0 = Math.round(W * 0.506f), rx1 = Math.round(W * 0.973f);
        panel(g, rx0, top, rx1, y1, 0xFF313233);
        int py = para(g, L.t("See if other members are playing so you can join them! Here you can see who's connected to the Realm right now."),
            rx0 + W * 0.022f, top + Math.round(H * 0.04f), rx1 - rx0 - W * 0.044f, ts, 0xFFFFFFFF);
        Object pl = get(server, "players");
        int total = pl instanceof java.util.Collection<?> c ? c.size() : 0;
        para(g, L.t("Members online: ") + onlineNames.size() + "/" + (total + 1), rx0 + W * 0.022f, py + Math.round(H * 0.03f), rx1 - rx0 - W * 0.044f, ts, 0xFFB1B2B5);
        boolean canPlay = true;
        try { canPlay = (boolean) server.getClass().getMethod("shouldPlayButtonBeActive").invoke(server); } catch (Throwable ignored) {}
        button(g, Math.round(W * 0.528f), Math.round(H * 0.675f), Math.round(W * 0.423f), Math.round(H * 0.081f), L.t("I Want to Join"), canPlay ? 1 : 3, this::play);
    }

   // ---------- World ----------

    private void world(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height;
        sideMenu(g, top, new String[] { L.t("Slots"), L.t("Saves") }, new String[][] { IC_SLOTS, IC_SAVE }, 2);
        if (page[2] == 0) slots(g, top, ts); else saves(g, top, ts);
    }

   private void slots(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height;
        int active = minigame() ? -1 : activeSlot();
        if (selSlot < 1) selSlot = active > 0 ? active : 1;
        int[][] cx = { { Math.round(W * 0.265f), Math.round(W * 0.521f) }, { Math.round(W * 0.533f), Math.round(W * 0.751f) }, { Math.round(W * 0.762f), Math.round(W * 0.978f) } };
        // order: selected slot first (big card), then the other two like Bedrock
        List<Integer> order = new ArrayList<>(List.of(1, 2, 3));
        order.remove(Integer.valueOf(selSlot)); order.add(0, selSlot);
        int detailTop = Math.round(H * 0.544f), detailBottom = Math.round(H * 0.780f);
        // big container behind the selected card + details
        panel(g, cx[0][0], top, Math.round(W * 0.978f), detailBottom, 0xFF313233);
        g.fill(cx[0][1] + 1, top + 1, Math.round(W * 0.978f) - 1, detailTop, 0x00000000);
        for (int k = 0; k < 3; k++) {
            int s = order.get(k);
            int x0 = cx[k][0], x1 = cx[k][1];
            int cy0 = k == 0 ? top : Math.round(H * 0.282f), cy1 = Math.round(H * 0.544f);
            boolean empty = slotEmpty(s);
            boolean hov = over(x0, cy0, x1, cy1);
            if (k > 0) panel(g, x0, cy0, x1, cy1, hov ? 0xFF3E3F41 : 0xFF313233);
            if (empty) {
                ZText.draw(g, font, "+", (x0 + x1) / 2f, (cy0 + cy1) / 2f - H * 0.03f, ts * 2f, 0xFFFFFFFF, true, false);
                ZText.draw(g, font, L.t("Add World"), (x0 + x1) / 2f, (cy0 + cy1) / 2f + H * 0.03f, ts, 0xFFFFFFFF, true, false);
            } else {
                int ix0 = x0 + Math.round(W * 0.013f), ix1 = x1 - Math.round(W * 0.013f);
                int iy0 = k == 0 ? Math.round(H * 0.309f) : cy0 + Math.round(H * 0.05f), iy1 = k == 0 ? Math.round(H * 0.544f) - Math.round(H * 0.012f) : cy1 - Math.round(H * 0.012f);
                ZText.fit(g, font, slotName(s), (x0 + x1) / 2f, k == 0 ? H * 0.276f : cy0 + H * 0.025f, x1 - x0 - W * 0.02f, ts, 0xFFFFFFFF, true, false);
                worldPicture(g, s, ix0, iy0, ix1, iy1);
                if (s == active) {
                    String a = L.t("@fem|Active");
                    int aw = Math.round(font.width(a) * ZText.crisp(ts) + W * 0.008f), ah = Math.round(H * 0.035f);
                    g.fill(ix1 - aw, iy0, ix1, iy0 + ah, 0xFF52D14F);
                    ZText.draw(g, font, a, ix1 - aw + W * 0.004f, iy0 + ah / 2f, ts, 0xFF1E1E1E, false, false);
                }
            }
            final int slotNo = s;
            if (k > 0) hit(x0, cy0, x1, cy1, () -> selSlot = slotNo);
        }
        // details of the selected slot
        int dx0 = cx[0][0] + Math.round(W * 0.013f), dx1 = Math.round(W * 0.964f);
        boolean empty = slotEmpty(selSlot);
        if (!empty) {
            String gm = slotGameMode(selSlot);
            int gw = Math.round(font.width(gm) * ZText.crisp(ts) + W * 0.008f), gh = Math.round(H * 0.035f), gy = Math.round(H * 0.62f);
            g.fill(dx0, gy, dx0 + gw, gy + gh, 0xFF1E1E1E);
            ZText.draw(g, font, gm, dx0 + W * 0.004f, gy + gh / 2f, ts, 0xFFFFFFFF, false, false);
        }
        int by = Math.round(H * 0.569f), bh = Math.round(H * 0.085f);
        final int s = selSlot;
        boolean isActive = s == active;
        if (empty) button(g, Math.round(W * 0.621f), by, Math.round(W * 0.29f), bh, L.t("Create World Here"), 2, () -> worlds("switchToEmptySlot", s, server));
        else if (isActive) button(g, Math.round(W * 0.621f), by, Math.round(W * 0.29f), bh, L.t("Edit World"), 2, () -> editSlot(s));
        else button(g, Math.round(W * 0.621f), by, Math.round(W * 0.29f), bh, L.t("Activate This World"), 2, () -> worlds("switchToFullSlot", s, server));
        iconButton(g, Math.round(W * 0.922f), by, Math.round(W * 0.042f), bh, "", IC_DOTS, 0, () -> slotMenu(s, isActive, empty));
        // row under it
        int ry = Math.round(H * 0.673f), rh = Math.round(H * 0.087f);
        boolean hov = over(dx0, ry, dx1, ry + rh);
        panel(g, dx0, ry, dx1, ry + rh, hov ? 0xFF5C5D5F : 0xFF48494A);
        ZText.draw(g, font, L.t("Backups of this slot"), dx0 + W * 0.012f, ry + rh / 2f, ts, 0xFFFFFFFF, false, false);
        ZRealms.chevronRight(g, dx1 - Math.round(W * 0.02f), ry + rh / 2, Math.max(5, rh / 6));
        hit(dx0, ry, dx1, ry + rh, () -> open("com.mojang.realmsclient.gui.screens.configuration.RealmsBackupScreen", vanillaConfig, server, s));
    }

   private void worldPicture(GuiGraphicsExtractor g, int slot, int x0, int y0, int x1, int y1) {
        g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF1E1E1E);
        g.fill(x0, y0, x1, y1, 0xFF2E5C8A);
        List<ZRealms.Tile> tiles = ZRealms.tiles();
        if (tiles != null && !tiles.isEmpty()) {
            ZRealms.Tile t = tiles.get(Math.floorMod((int) (serverId + slot), tiles.size()));
            ZPlay.drawCover(g, t.tex(), x0, y0, x1 - x0, y1 - y0, t.w(), t.h());
        }
    }

   private void editSlot(int s) {
        try {
            Object sl = slot(s);
            Object type = get(server, "worldType");
            open("com.mojang.realmsclient.gui.screens.configuration.RealmsSlotOptionsScreen", vanillaConfig, sl.getClass().getMethod("copy").invoke(sl), type, s);
        } catch (Throwable t) { System.out.println("[Orevista/Realm hub] edit slot " + t); }
    }

   private void slotMenu(int s, boolean active, boolean empty) {
        List<String> l = new ArrayList<>(); List<Runnable> a = new ArrayList<>();
        if (!empty && !active) { l.add(L.t("Activate This World")); a.add(() -> worlds("switchToFullSlot", s, server)); }
        if (!empty && active) { l.add(L.t("Edit World")); a.add(() -> editSlot(s)); }
        if (active) { l.add(L.t("Reset World")); a.add(() -> worlds("resetButtonPressed")); }
        if (empty) { l.add(L.t("Create World Here")); a.add(() -> worlds("switchToEmptySlot", s, server)); }
        l.add(L.t("Switch to Minigame")); a.add(() -> worlds("switchToMinigame"));
        l.add(L.t("Backups")); a.add(() -> open("com.mojang.realmsclient.gui.screens.configuration.RealmsBackupScreen", vanillaConfig, server, s));
        popup(slotName(s), l, a);
    }

   private void saves(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height, x0 = Math.round(W * 0.265f), x1 = Math.round(W * 0.973f);
        scrollArea(g, x0, top, x1, y -> {
            y = section(g, x0, x1, y, L.t("Realm Saves"));
            int boxTop = y;
            List<Object> list = backups == null ? List.of() : backups;
            int y2 = boxTop + Math.round(H * 0.03f);
            ZText.draw(g, font, list.size() + (list.size() == 1 ? L.t(" backup") : L.t(" backups")), x0 + W * 0.02f, y2 + H * 0.01f, ts * 1.1f, 0xFFFFFFFF, false, false);
            y2 += Math.round(H * 0.045f);
            g.fill(x0 + Math.round(W * 0.02f), y2, x1 - Math.round(W * 0.02f), y2 + 2, 0xFF5E5F60);
            y2 += Math.round(H * 0.02f);
            int bh = Math.round(H * 0.07f);
            button(g, x0 + Math.round(W * 0.02f), y2, x1 - x0 - Math.round(W * 0.04f), bh, L.t("View and restore backups"), 0,
                () -> open("com.mojang.realmsclient.gui.screens.configuration.RealmsBackupScreen", vanillaConfig, server, activeSlot()));
            y2 += bh + Math.round(H * 0.012f);
            ZText.draw(g, font, slotName(activeSlot()), x0 + W * 0.02f, y2 + H * 0.01f, ts * 0.85f, 0xFFB1B2B5, false, false);
            y2 += Math.round(H * 0.035f);
            g.fill(x0, boxTop, x1, y2, 0x00000000);
            panelUnder(g, x0, boxTop, x1, y2);
            y = y2 + Math.round(H * 0.02f);
            // tabs Manual / Automatic (Java only makes automatic copies)
            int tw = (x1 - x0) / 2, th = Math.round(H * 0.06f);
            g.fill(x0, y, x0 + tw, y + th, 0xFF48494A);
            ZText.draw(g, font, L.t("Manual"), x0 + tw / 2f, y + th / 2f, ts, 0xFFB1B2B5, true, false);
            g.fill(x0 + tw, y, x1, y + th, 0xFF313233);
            ZText.draw(g, font, L.t("Automatic"), x0 + tw + (x1 - x0 - tw) / 2f, y + th / 2f, ts, 0xFFFFFFFF, true, false);
            int uw = Math.round(font.width(L.t("Automatic")) * ZText.crisp(ts) * 0.6f);
            g.fill(x0 + tw + (x1 - x0 - tw) / 2 - uw / 2, y + th - 4, x0 + tw + (x1 - x0 - tw) / 2 + uw / 2, y + th - 1, 0xFFFFFFFF);
            y += th;
            int listTop = y;
            if (list.isEmpty()) {
                y += Math.round(H * 0.03f);
                ZText.draw(g, font, L.t("No save files"), (x0 + x1) / 2f, y + H * 0.02f, ts * 1.1f, 0xFFFFFFFF, true, false);
                y += Math.round(H * 0.07f);
                y = para(g, L.t("Realms keeps automatic copies of your world. You'll see them here once they're created."), x0 + W * 0.02f, y, x1 - x0 - W * 0.04f, ts * 0.9f, 0xFFB1B2B5);
                y += Math.round(H * 0.03f);
            } else {
                for (Object b : list) {
                    int rh = Math.round(H * 0.075f);
                    boolean hov = over(x0, y, x1, y + rh);
                    g.fill(x0, y, x1, y + rh, hov ? 0xFF3E3F41 : 0xFF313233);
                    g.fill(x0, y + rh - 1, x1, y + rh, 0xFF1E1E1E);
                    String date = "";
                    try { Object z = b.getClass().getMethod("lastModifiedDate").invoke(b); date = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yy HH:mm").format((java.time.temporal.TemporalAccessor) z); } catch (Throwable ignored) {}
                    Object size = get(b, "size");
                    String sz = size instanceof Long l ? (l > 1 << 20 ? (l >> 20) + " MB" : (l >> 10) + " KB") : "";
                    ZText.draw(g, font, date, x0 + W * 0.02f, y + rh / 2f, ts, 0xFFFFFFFF, false, false);
                    ZText.draw(g, font, sz, x1 - W * 0.02f - font.width(sz) * ZText.crisp(ts), y + rh / 2f, ts, 0xFFB1B2B5, false, false);
                    hit(x0, y, x1, y + rh, () -> open("com.mojang.realmsclient.gui.screens.configuration.RealmsBackupScreen", vanillaConfig, server, activeSlot()));
                    y += rh;
                }
            }
            g.fill(x0, listTop, x0 + 1, y, 0xFF1E1E1E); g.fill(x1 - 1, listTop, x1, y, 0xFF1E1E1E);
            return y + Math.round(H * 0.02f);
        });
    }

   private void panelUnder(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        // thin frame around the "Realm Saves" box (content already drawn on top of the page background)
        g.fill(x0, y0, x0 + 1, y1, 0xFF1E1E1E); g.fill(x1 - 1, y0, x1, y1, 0xFF1E1E1E); g.fill(x0, y1 - 1, x1, y1, 0xFF1E1E1E);
    }

   // ---------- Settings ----------

    private void settings(GuiGraphicsExtractor g, int top, float ts) {
        sideMenu(g, top, new String[] { L.t("Realm Information"), L.t("Server"), L.t("Subscription"), L.t("More Info") }, null, 3);
        switch (page[3]) {
            case 0 -> info(g, top, ts);
            case 1 -> serverPage(g, top, ts);
            case 2 -> subscriptionPage(g, top, ts);
            default -> moreInfo(g, top, ts);
        }
    }

   private void info(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height, x0 = Math.round(W * 0.263f), x1 = Math.round(W * 0.978f);
        if (nameEdit == null) { nameEdit = realmName(); Object d = get(server, "motd"); descEdit = d == null ? "" : String.valueOf(d); }
        int y1 = top + Math.round(H * 0.153f);
        panel(g, x0, top, x1, y1, 0xFF48494A);
        int fx0 = Math.round(W * 0.290f), fx1 = Math.round(W * 0.951f);
        ZText.draw(g, font, L.t("Realm Name"), fx0, top + H * 0.04f, ts, 0xFFFFFFFF, false, false);
        field(g, fx0, top + Math.round(H * 0.068f), fx1 - fx0, Math.round(H * 0.069f), nameEdit, L.t("Realm Name"), 1, false);
        int y2 = y1 + Math.round(H * 0.006f), y3 = y2 + Math.round(H * 0.215f);
        panel(g, x0, y2, x1, y3, 0xFF48494A);
        ZText.draw(g, font, L.t("Realm Description"), fx0, y2 + H * 0.035f, ts, 0xFFFFFFFF, false, false);
        field(g, fx0, y2 + Math.round(H * 0.062f), fx1 - fx0, Math.round(H * 0.123f), descEdit, L.t("Tell your Realm members about the Realm!"), 2, true);
        int y4 = y3 + Math.round(H * 0.006f), y5 = y4 + Math.round(H * 0.11f);
        panel(g, x0, y4, x1, y5, 0xFF48494A);
        Object state = get(server, "state");
        boolean open = state != null && state.toString().equals("OPEN");
        ZText.draw(g, font, L.t("Realm Status"), fx0, y4 + H * 0.035f, ts, 0xFFFFFFFF, false, false);
        ZText.draw(g, font, open ? L.t("Open: members can join") : L.t("Closed: no one can join"), fx0, y4 + H * 0.075f, ts * 0.9f, 0xFFB1B2B5, false, false);
        int bw = Math.round(W * 0.16f);
        button(g, fx1 - bw, y4 + Math.round(H * 0.02f), bw, Math.round(H * 0.07f), open ? L.t("Close Realm") : L.t("Open Realm"), open ? 0 : 1,
            () -> background(open ? L.t("Realm closed") : L.t("Realm opened"), () -> callClient(open ? "close" : "open", serverId)));
    }

   private int[] range(String which) {
        Object r = rec(tier, which);
        if (r == null) return null;
        Object min = rec(r, "min"), max = rec(r, "max"), def = rec(r, "defaultValue"), cur = rec(r, "current");
        if (!(min instanceof Integer a) || !(max instanceof Integer b)) return null;
        int c = cur instanceof Integer i ? i : def instanceof Integer d ? d : a;
        return new int[] { a, b, c };
    }

   private void serverPage(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height, x0 = Math.round(W * 0.263f), x1 = Math.round(W * 0.973f);
        scrollArea(g, x0, top, x1, y -> {
            y = section(g, x0, x1, y, L.t("Server Settings"));
            g.fill(x0, y, x1, y + Math.round(H * 0.07f), 0xFF313233);
            ZText.draw(g, font, L.t("These settings apply to all members of this Realm."), x0 + W * 0.012f, y + H * 0.035f, ts * 0.9f, 0xFFD0D1D4, false, false);
            y += Math.round(H * 0.07f) + 2;
            int rx = Math.round(W * 0.289f), rx1 = Math.round(W * 0.951f);
            // player limit
            int rh = Math.round(H * 0.11f);
            panel(g, x0, y, x1, y + rh, 0xFF48494A);
            ZText.draw(g, font, L.t("Player Limit"), rx, y + H * 0.035f, ts * 1.05f, 0xFFFFFFFF, false, false);
            String lim = L.t("Owner + 10 players");
            ZText.draw(g, font, lim, rx1 - font.width(lim) * ZText.crisp(ts), y + H * 0.035f, ts, 0xFFFFFFFF, false, false);
            ZText.draw(g, font, L.t("Number of players who can play in the Realm at the same time."), rx, y + H * 0.072f, ts * 0.85f, 0xFFD0D1D4, false, false);
            y += rh + 2;
            int[] rd = range("renderDistance"), sd = range("simDistance");
            if (renderDist < 0 && rd != null) renderDist = rd[2];
            if (simDist < 0 && sd != null) simDist = sd[2];
            y = sliderRow(g, x0, x1, rx, rx1, y, L.t("Render Distance Limit"), renderDist,
                L.t("Sets how far Realm members can see. They can adjust their own render distance, but won't see past this limit."), rd, 0);
            y = sliderRow(g, x0, x1, rx, rx1, y, L.t("Simulation distance"), simDist,
                L.t("The game loads and applies changes within a range around the player."), sd, 1);
            return y + Math.round(H * 0.02f);
        });
    }

   private int sliderRow(GuiGraphicsExtractor g, int x0, int x1, int rx, int rx1, int y, String title, int value, String desc, int[] range, int id) {
        int W = width, H = height;
        float ts = ts();
        int top = y;
        int ty = y + Math.round(H * 0.035f);
        String v = value < 0 ? "-" : value + L.t(" pieces");
        int dy = ty + Math.round(H * 0.035f);
        List<String> lines = ZText.wrap(font, desc, rx1 - rx, ZText.crisp(ts * 0.85f));
        int sy = dy + lines.size() * Math.round(10 * ZText.crisp(ts * 0.85f) + 1) + Math.round(H * 0.02f);
        int sh = Math.round(H * 0.045f), bottom = sy + sh + Math.round(H * 0.025f);
        panel(g, x0, top, x1, bottom, 0xFF48494A);
        ZText.draw(g, font, title, rx, ty, ts * 1.05f, 0xFFFFFFFF, false, false);
        ZText.draw(g, font, v, rx1 - font.width(v) * ZText.crisp(ts), ty, ts, 0xFFFFFFFF, false, false);
        para(g, desc, rx, dy, rx1 - rx, ts * 0.85f, 0xFFD0D1D4);
        if (range != null && value >= 0) {
            float f = (value - range[0]) / (float) Math.max(1, range[1] - range[0]);
            int kw = sh, tx0 = rx, tx1 = rx1, kx = tx0 + Math.round((tx1 - tx0 - kw) * f);
            int tH = Math.max(6, sh / 3), tY = sy + sh / 2 - tH / 2;
            g.fill(tx0 - 1, tY - 1, tx1 + 1, tY + tH + 1, 0xFF1E1E1E);
            g.fill(tx0, tY, tx1, tY + tH, 0xFF313233);
            g.fill(tx0, tY, kx + kw / 2, tY + tH, 0xFF7A4BE3);
            g.fill(kx - 1, sy - 1, kx + kw + 1, sy + sh + 1, 0xFF1E1E1E);
            g.fill(kx, sy, kx + kw, sy + sh, 0xFF58585A);
            g.fill(kx, sy, kx + kw, sy + sh - 3, 0xFFD0D1D4);
            int[] box = { tx0, sy, tx1, sy + sh, range[0], range[1], kw };
            if (id == 0) sliderBox0 = box; else sliderBox1 = box;
            hit(tx0, sy, tx1, sy + sh, () -> { dragSlider = id; dragSliderTo(mx); });
        }
        return bottom + 2;
    }

   private void dragSliderTo(double x) {
        int[] b = dragSlider == 0 ? sliderBox0 : sliderBox1;
        if (b == null) return;
        float f = (float) Math.max(0, Math.min(1, (x - b[0] - b[6] / 2.0) / Math.max(1, b[2] - b[0] - b[6])));
        int v = b[4] + Math.round(f * (b[5] - b[4]));
        if (dragSlider == 0) renderDist = v; else simDist = v;
    }

   private void subscriptionPage(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height, x0 = Math.round(W * 0.263f), x1 = Math.round(W * 0.978f);
        int by1 = top + Math.round(H * 0.105f);
        g.fill(x0, top, x1, by1, 0xFF1E1E1E);
        g.fill(x0 + 1, top + 1, x1 - 1, by1 - 1, 0xFF0B0A2A);
        ZText.draw(g, font, "MINECRAFT", x0 + W * 0.036f, top + H * 0.03f, ts * 0.9f, 0xFFFFFFFF, false, true);
        ZText.draw(g, font, "REALMS", x0 + W * 0.03f, top + H * 0.068f, ts * 2f, 0xFFE84CC3, false, true);
        ZText.draw(g, font, "Java", x1 - W * 0.02f - font.width("Java") * ZText.crisp(ts * 1.6f), (top + by1) / 2f, ts * 1.6f, 0xFFE84CC3, false, false);
        int y = by1 + Math.round(H * 0.012f), rh = Math.round(H * 0.1f);
        panel(g, x0, y, x1, y + rh, 0xFF48494A);
        float isz = H * 0.04f;
        ZPlay.drawIcon(g, IC_CAL, new int[] { 0xFFFFFFFF }, x0 + W * 0.014f, y + rh / 2f - isz / 2f, isz);
        Object days = rec(subscription, "daysLeft");
        if (days == null) days = get(server, "daysLeft");
        ZText.draw(g, font, L.t("Days Remaining"), x0 + W * 0.044f, y + rh * 0.32f, ts * 0.85f, 0xFFD0D1D4, false, false);
        ZText.draw(g, font, days == null ? "-" : days + "d", x0 + W * 0.044f, y + rh * 0.68f, ts * 1.1f, 0xFFFFFFFF, false, false);
        y += rh + Math.round(H * 0.012f);
        panel(g, x0, y, x1, y + rh, 0xFF48494A);
        Object type = rec(subscription, "type"), start = rec(subscription, "startDate");
        String kind = type != null && type.toString().equals("RECURRING") ? L.t("Monthly Subscription") : L.t("Realms Subscription");
        String since = "";
        try { if (start instanceof java.time.Instant in) since = L.t(" · since ") + java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(java.time.ZoneId.systemDefault()).format(in); } catch (Throwable ignored) {}
        ZText.fit(g, font, kind + L.t(": you + 10 friends") + since, x0 + W * 0.024f, y + rh / 2f, x1 - x0 - W * 0.04f, ts, 0xFFFFFFFF, false, false);
        y += rh + Math.round(H * 0.012f);
        iconButton(g, x0, y, x1 - x0, Math.round(H * 0.07f), L.t("Manage Subscription"), IC_LINK, 0, () -> {
            try {
                Class<?> cl = Class.forName("net.minecraft.util.CommonLinks");
                Object user = minecraft.getClass().getMethod("getUser").invoke(minecraft);
                Object uuid = user.getClass().getMethod("getProfileId").invoke(user);
                Class<?> ref = Class.forName("net.minecraft.util.CommonLinks$ExtensionReference");
                Object none = ref.getField("NONE").get(null);
                Object uri = cl.getMethod("extendRealms", String.class, java.util.UUID.class, ref).invoke(null, String.valueOf(get(server, "remoteSubscriptionId")), uuid, none);
                link((java.net.URI) uri);
            } catch (Throwable t) { System.out.println("[Orevista/Realm hub] subscription " + t); }
        });
    }

   private void moreInfo(GuiGraphicsExtractor g, int top, float ts) {
        int W = width, H = height, x0 = Math.round(W * 0.263f), x1 = Math.round(W * 0.978f);
        int tx = Math.round(W * 0.289f), tw = Math.round(W * 0.66f);
        int y = top + Math.round(H * 0.03f);
        int bottomGuess = top + Math.round(H * 0.24f);
        panel(g, x0, top, x1, bottomGuess, 0xFF48494A);
        ZText.draw(g, font, L.t("More About Realms"), tx, y, ts * 1.05f, 0xFFFFFFFF, false, false);
        y = para(g, L.t("We hope you're enjoying Realms. If you want to learn more about what's included in your Realms subscription, check out the resources below!"),
            tx, y + Math.round(H * 0.025f), tw, ts * 0.9f, 0xFFD0D1D4);
        iconButton(g, tx, y + Math.round(H * 0.015f), Math.round(W * 0.662f), Math.round(H * 0.07f), L.t("Realms Help Guide"), IC_INFO, 0,
            () -> link(java.net.URI.create("https://www.minecraft.net/realms")));
    }

   // ---------- popup ----------

    private void popup(String title, List<String> labels, List<Runnable> acts) {
        if (labels.isEmpty()) return;
        popTitle = title; popLabels = labels; popActions = acts;
    }

   private void drawPopup(GuiGraphicsExtractor g, float ts) {
        int W = width, H = height;
        g.fill(0, 0, W, H, 0xB0000000);
        int n = popLabels.size() + 1;
        int ph = Math.round(H * 0.075f), gp = Math.round(H * 0.018f), th = Math.round(H * 0.078f);
        int bw = Math.round(W * 0.4f), bh = th + Math.round(H * 0.03f) + n * (ph + gp) + Math.round(H * 0.012f);
        int x = (W - bw) / 2, y = (H - bh) / 2;
        g.fill(x - 2, y - 2, x + bw + 2, y + bh + 2, 0xFF1E1E1E);
        g.fill(x, y, x + bw, y + th, 0xFFE6E8EB);
        g.fill(x, y + th, x + bw, y + bh, 0xFF48494A);
        ZText.fit(g, font, popTitle, x + bw / 2f, y + th / 2f, bw - 20, ts, 0xFF2B2B2B, true, true);
        int px = x + Math.round(bw * 0.06f), pw = bw - 2 * Math.round(bw * 0.06f), py = y + th + Math.round(H * 0.03f);
        for (int i = 0; i < popLabels.size(); i++) {
            Runnable r = popActions.get(i);
            String lb = popLabels.get(i);
            boolean danger = lb.startsWith(L.t("Kick")) || lb.startsWith(L.t("@restart|Reset")) || lb.startsWith(L.t("Cancel Invite"));
            button(g, px, py, pw, ph, lb, danger ? 0 : 0, () -> { closePopup(); r.run(); });
            py += ph + gp;
        }
        button(g, px, py, pw, ph, L.t("Cancel"), 0, this::closePopup);
    }

   private void closePopup() { popLabels = null; popActions = null; popTitle = null; }

   // ---------- input ----------

    private float maxScroll() {
        if (bar == null) return 0;
        return Math.max(0, contentH - (bar[3] - bar[1]));
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();   // a click lets go of a Ctrl+A selection
        if (popLabels == null && bar != null && e.x() >= bar[0] && e.x() < bar[2] && e.y() >= bar[1] && e.y() < bar[3]) {
            int track = bar[3] - bar[1] - bar[4];
            int pos = bar[1] + Math.round(track * (maxScroll() <= 0 ? 0 : scroll / maxScroll()));
            dragOff = (e.y() >= pos && e.y() < pos + bar[4]) ? e.y() - pos : bar[4] / 2.0;
            dragBar = true;
            dragBarTo(e.y());
            return true;
        }
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (e.x() >= b[0] && e.x() < b[2] && e.y() >= b[1] && e.y() < b[3]) {
                int fid = b.length > 4 ? b[4] : -1;
                if (focus >= 0 && fid != focus) commitFields();
                ZSound.click();
                actions.get(i).run();
                return true;
            }
        }
        if (focus >= 0) commitFields();
        if (popLabels != null) closePopup();
        return true;
    }

   private void dragBarTo(double y) {
        if (bar == null) return;
        int track = bar[3] - bar[1] - bar[4];
        if (track <= 0) return;
        scroll = (float) Math.max(0, Math.min(maxScroll(), (y - dragOff - bar[1]) / track * maxScroll()));
    }

   @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragBar) { dragBarTo(e.y()); return true; }
        if (dragSlider >= 0) { dragSliderTo(e.x()); return true; }
        return true;
    }

   @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragBar = false;
        if (dragSlider >= 0) {
            int id = dragSlider, v = id == 0 ? renderDist : simDist;
            dragSlider = -1;
            background(id == 0 ? L.t("Render distance: ") + v : L.t("Simulation distance: ") + v,
                () -> { callClient(id == 0 ? "updateRenderDistance" : "updateSimulationDistance", serverId, v); return null; });
        }
        return true;
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (popLabels != null) return true;
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * height * 0.06f));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (focus < 0 && nav.key(k, boxes, actions)) return true;
        if (popLabels != null) { if (k == ZKeys.ESC) closePopup(); return true; }
        if (focus >= 0) {
            if (ZSel.key(e, this, this::curText, this::setCurText)) return true;
            if (k == ZKeys.V && e.hasControlDown()) { for (int cp : ZSel.paste().codePoints().toArray()) edit(0, new String(Character.toChars(cp))); return true; }
            if (k == ZKeys.ESC || ZKeys.enter(k) && focus != 2 || k == ZKeys.TAB) { commitFields(); return true; }
            if (ZKeys.enter(k) && focus == 2) { commitFields(); return true; }
            if (k == ZKeys.BACKSPACE) { edit(-1, null); return true; }
            return true;
        }
        if (k == ZKeys.ESC) { goBack(); return true; }
        return super.keyPressed(e);
    }

   @Override
    public boolean charTyped(CharacterEvent e) {
        if (focus < 0) return false;
        int cp;
        try { cp = e.codepoint(); } catch (Throwable t) { return true; }
        if (cp < 32 || cp == 127) return true;
        ZSel.typed(this, this::setCurText);
        edit(0, new String(Character.toChars(cp)));
        return true;
    }

   private String curText() { return focus == 0 ? search.toString() : focus == 1 ? nameEdit : focus == 2 ? descEdit : ""; }

   private void setCurText(String v) {
        if (focus == 0) { search.setLength(0); search.append(v); }
        else if (focus == 1) nameEdit = v;
        else if (focus == 2) descEdit = v;
    }

   private void edit(int del, String add) {
        if (focus == 0) {
            if (del < 0 && search.length() > 0) search.setLength(search.length() - 1);
            if (add != null && search.length() < 32) search.append(add);
        } else if (focus == 1) {
            if (del < 0 && !nameEdit.isEmpty()) nameEdit = nameEdit.substring(0, nameEdit.length() - 1);
            if (add != null && nameEdit.length() < 32) nameEdit += add;
        } else if (focus == 2) {
            if (del < 0 && !descEdit.isEmpty()) descEdit = descEdit.substring(0, descEdit.length() - 1);
            if (add != null && descEdit.length() < 32) descEdit += add;
        }
    }

   @Override
    public void onClose() { goBack(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (!NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }
   }

   private interface Body {
      int draw(int y);
   }
}
