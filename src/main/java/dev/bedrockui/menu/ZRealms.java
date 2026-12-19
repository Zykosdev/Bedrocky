package dev.bedrockui.menu;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ZRealms extends Screen {
   private final Screen parent;
   private final Screen vanilla;
   private final List<int[]> boxes = new ArrayList<>();
   private final List<Runnable> actions = new ArrayList<>();
   private int mx;
   private int my;
   private float scroll;
   private float contentH;
   private int openFaq = -1;
   private int[] bar;
   private boolean dragBar;
   private double dragOff;
   private boolean vanillaReady;
   private volatile List<Object> fetched = List.of();
   private volatile boolean trial;
   private volatile boolean loading;
   private int clipTop = -1;
   private int clipBottom = Integer.MAX_VALUE;
   private static final String[][] WHAT = new String[][]{
      {
            "Persistent Multiplayer Worlds",
            "The worlds you upload to your Realm are always available to you and the members you invite. Any time. Members can play even when you're not there."
      },
      {"Your Friends Play Free", "Invite players to be part of your Realm. They join with their own copy of Minecraft: Java Edition, without paying anything."},
      {"Easy and Safe", "No technical knowledge needed. Free, hassle-free backups. No personal information is shared."}
   };
   private static final String[][] FAQ = new String[][]{
      {
            "What are Realms?",
            "They're official personal servers from Mojang. Your world stays online 24 hours a day so you and your friends can play whenever you want."
      },
      {"What is a personal server?", "A world hosted online that stays on even when you're not playing. Only the people you invite can join."},
      {"How much does a Realm cost?", "It's a subscription. The price depends on your country and you'll see it before paying when you press \"Add Realm\"."},
      {
            "Do my friends need a Realms subscription to play on my Realm?",
            "No. Only the Realm owner pays; guests play free with their own copy of Minecraft: Java Edition."
      },
      {
            "What happens to my Realm's worlds when my subscription ends?",
            "The Realm closes and no one can join. If you renew the subscription you can play on it again. You can download your worlds from Configure before it expires."
      },
      {
            "How many worlds can I have on my Realm?",
            "A Java Realm has three world slots and one for minigames. You can switch between them from Configure."
      }
   };
   private int selected;
   private boolean showMore;
   private boolean addMenu;
   private float rScroll;
   private float rContentH;
   private static final Map<Long, Object> faces = new HashMap<>();
   private volatile Map<Long, Integer> online = Map.of();
   private static Method faceDraw;
   private static boolean faceLooked;
   private static Object bannerTex;
   private static int bannerW;
   private static int bannerH;
   private static boolean bannerTried;
   static final String[] PERSON = new String[]{
      "................",
      ".....aaaaaa.....",
      "....a......a....",
      "....a......a....",
      "....a......a....",
      "....a......a....",
      ".....a....a.....",
      "...aa......aa...",
      "..a..........a..",
      ".a............a.",
      ".a............a.",
      ".a............a.",
      ".aaaaaaaaaaaaaa.",
      "................",
      "................",
      "................"
   };
   static final int[] PERSON_P = new int[]{-1};
   static final String[] MENU = new String[]{
      "................",
      "..aaaaaaaaa.....",
      "..a.......a.....",
      "..a.aaaaa.a.....",
      "..a.......a.....",
      "..a.aaaaa.a.....",
      "..a.......a.....",
      "..a.aaaaa.a.....",
      "..a.......a.....",
      "..a.aaaa..bb.bb.",
      "..a......bbbbbbb",
      "..aaaaaaa.bbbbb.",
      "..........bbbbb.",
      "...........bbb..",
      "............b...",
      "................"
   };
   static final String[] INFO = new String[]{
      "................",
      "...aaaaaaaaaa...",
      "..a..........a..",
      "..a....aa....a..",
      "..a....aa....a..",
      "..a..........a..",
      "..a...aaa....a..",
      "..a....aa....a..",
      "..a....aa....a..",
      "..a....aa....a..",
      "..a...aaaa...a..",
      "..a..........a..",
      "...aaaaaaaaaa...",
      "................",
      "................",
      "................"
   };
   static final int[] ICON_P = new int[]{-14803425, -14803425};
   private static List<ZRealms.Tile> tiles;
   private final ZNav nav = new ZNav();

   public ZRealms(Screen parent, Screen vanilla) {
        super(Component.literal(L.t("Minecraft Realms")));
        this.parent = parent;
        this.vanilla = vanilla;
    }

   /** Parent screen of a vanilla RealmsMainScreen. */
    public static Screen parentOf(Screen realms) {
        try { Field f = realms.getClass().getDeclaredField("lastScreen"); f.setAccessible(true); return (Screen) f.get(realms); }
        catch (Throwable t) { return null; }
    }

   @Override public boolean isPauseScreen() { return false; }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ZPlay.clearLwpDirt();
      if (!NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }

      var1.fill(0, 0, this.width, this.height, 1426063360);
   }

   @Override
    protected void init() {
        fetch();
        fetchOnline();
        loadTiles();
        if (!vanillaReady) {
            vanillaReady = true;
            ZGuard.quiet(() -> {
                try { Screen.class.getMethod("init", int.class, int.class).invoke(vanilla, width, height); }
                catch (Throwable t) { System.out.println("[Orevista/Realms] vanilla init " + (t.getCause() != null ? t.getCause() : t)); }
            });
        }
    }

   @Override
    public void tick() {
        // keeps the realm list loading; screen swaps it tries on its own (store page etc.) are blocked
        ZGuard.quiet(() -> { try { vanilla.tick(); } catch (Throwable ignored) {} });
    }

   /** Asks the Realms service for the list in the background (same call the vanilla screen makes). */
    private void fetch() {
        if (loading) return;
        loading = true;
        Thread t = new Thread(() -> {
            try {
                Class<?> rc = Class.forName("com.mojang.realmsclient.client.RealmsClient");
                Object client = rc.getMethod("getOrCreate").invoke(null);
                Object list = rc.getMethod("listRealms").invoke(client);
                Object servers = list.getClass().getMethod("servers").invoke(list);
                List<Object> out = new ArrayList<>();
                if (servers instanceof Iterable<?> it) for (Object o : it) out.add(o);
                fetched = out;
                try { trial = Boolean.TRUE.equals(rc.getMethod("trialAvailable").invoke(client)); } catch (Throwable ignored) {}
            } catch (Throwable e) { System.out.println("[Orevista/Realms] list " + (e.getCause() != null ? e.getCause() : e)); }
            loading = false;
        }, "ans-realms-list");
        t.setDaemon(true);
        t.start();
    }

   private List<Object> servers() { return fetched; }

   private static Object get(Object o, String field) {
        try { return o.getClass().getField(field).get(o); } catch (Throwable t) { return null; }
    }

   private static boolean flag(Object o, String field) { return Boolean.TRUE.equals(get(o, field)); }

   private boolean owner(Object server) {
        try {
            Object u = get(server, "ownerUUID");
            Object user = minecraft.getClass().getMethod("getUser").invoke(minecraft);
            Object id = user.getClass().getMethod("getProfileId").invoke(user);
            return u != null && u.equals(id);
        } catch (Throwable t) { return false; }
    }

   private boolean canPlay(Object server) {
        try { return (boolean) server.getClass().getMethod("shouldPlayButtonBeActive").invoke(server); } catch (Throwable t) { return !flag(server, "expired"); }
    }

   // ---------- actions (vanilla does the real work) ----------

    private void call(String method, Object server) {
        try {
            for (Method m : vanilla.getClass().getDeclaredMethods()) {
                if (!m.getName().equals(method)) continue;
                if (m.getParameterCount() != (server == null ? 0 : 1)) continue;
                m.setAccessible(true);
                if (server == null) m.invoke(vanilla); else m.invoke(vanilla, server);
                return;
            }
            System.out.println("[Orevista/Realms] no " + method);
        } catch (Throwable t) { System.out.println("[Orevista/Realms] " + method + " " + (t.getCause() != null ? t.getCause() : t)); }
    }

   private void play(Object server) {
        try {
            for (Method m : vanilla.getClass().getMethods())
                if (m.getName().equals("play") && m.getParameterCount() == 2) { m.invoke(null, server, vanilla); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Realms] play " + (t.getCause() != null ? t.getCause() : t)); }
    }

   private void back() {
      this.minecraft.gui.setScreen(ZBackFix.exitTo(this.parent));
   }

   // ---------- drawing ----------

    private float ts() { return ZText.crisp(Math.max(0.75f, height / 330f)); }

   private void hit(int x0, int y0, int x1, int y1, Runnable r) {
        int top = Math.max(Math.round(height * 0.078f) + 3, clipTop);
        y1 = Math.min(y1, clipBottom);
        if (y1 <= top || y0 >= y1) return;
        boxes.add(new int[] { x0, Math.max(y0, top), x1, y1 });
        actions.add(r);
    }

   private boolean over(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

   /** style 0 light, 1 purple, 2 green, 3 disabled (Bedrock elevated buttons). */
    private void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int style, Runnable r) {
        boolean hov = style != 3 && over(x, y, x + w, y + h);
        elevated(g, x, y, x + w, y + h, style, hov);
        int col = style == 1 || style == 2 ? 0xFFFFFFFF : style == 3 ? 0xFF5A5A5C : 0xFF1E1E1F;
        if (!label.isEmpty()) ZText.boxLabel(g, font, label, x + w / 2f, midY(y, y + h), w - 10, h - Y(5), txt(), col);
        if (style != 3 && r != null) hit(x, y, x + w, y + h, r);
    }

   /** Bedrock card: thin dark outline, 2px lighter frame, dark grey face. */
    private void card(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int face) {
        int o = Math.max(2, Math.round(height / 360f));
        g.fill(x0, y0, x1, y1, 0xFF1E1E1E);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF5E5F60);
        g.fill(x0 + 1 + o, y0 + 1 + o, x1 - 1 - o, y1 - 1 - o, face);
    }

   /** Purple tab label with a purple rule under it, like Bedrock's section headings. */
    private int section(GuiGraphicsExtractor g, int x0, int x1, int y, String label) {
        float ts = ts();
        int th = Math.round(height * 0.04f), tw = Math.round(font.width(label) * ZText.crisp(ts * 0.85f) + width * 0.012f);
        g.fill(x0, y, x0 + tw, y + th, 0xFF6C3FD1);
        ZText.draw(g, font, label, x0 + width * 0.006f, y + th / 2f, ts * 0.85f, 0xFFFFFFFF, false, false);
        g.fill(x0, y + th, x1, y + th + Math.max(2, height / 180), 0xFF6C3FD1);
        return y + th + Math.max(2, height / 180);
    }

   /** Wrapped paragraph; returns the y under it. */
    private int para(GuiGraphicsExtractor g, String text, float x, int y, float maxW, float sc, int col) {
        float k = ZText.crisp(sc);
        float lh = 10 * k + 1;
        for (String line : ZText.wrap(font, text, maxW, k)) {
            ZText.draw(g, font, line, x, y + lh / 2f, k, col, false, false);
            y += Math.round(lh);
        }
        return y;
    }

   private void fetchOnline() {
        Thread t = new Thread(() -> {
            try {
                Class<?> rc = Class.forName("com.mojang.realmsclient.client.RealmsClient");
                Object client = rc.getMethod("getOrCreate").invoke(null);
                Object stats = rc.getMethod("getLiveStats").invoke(client);
                Object map = stats.getClass().getMethod("servers").invoke(stats);
                java.util.Map<Long, Integer> out = new java.util.HashMap<>();
                if (map instanceof java.util.Map<?, ?> m) for (var e : m.entrySet())
                    if (e.getKey() instanceof Long id && e.getValue() instanceof java.util.Collection<?> c) out.put(id, c.size());
                online = out;
            } catch (Throwable ignored) {}
        }, "ans-realms-online");
        t.setDaemon(true);
        t.start();
    }

   private long id(Object s) { Object v = get(s, "id"); return v instanceof Long l ? l : 0L; }

   private Object profile(Object s) {
        long id = id(s);
        if (faces.containsKey(id)) return faces.get(id);
        Object prof = null;
        try {
            Object u = get(s, "ownerUUID");
            Class<?> rp = Class.forName("net.minecraft.world.item.component.ResolvableProfile");
            if (u instanceof java.util.UUID uuid) prof = rp.getMethod("createUnresolved", java.util.UUID.class).invoke(null, uuid);
        } catch (Throwable ignored) {}
        faces.put(id, prof);
        return prof;
    }

   private void face(GuiGraphicsExtractor g, Object server, int x, int y, int size) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF1E1E1E);
        g.fill(x, y, x + size, y + size, 0xFF8A8A8A);
        try {
            if (!faceLooked) {
                faceLooked = true;
                for (Method m : Class.forName("net.minecraft.client.gui.components.PlayerFaceExtractor").getMethods())
                    if (m.getName().equals("extractRenderState") && m.getParameterCount() == 5 && m.getParameterTypes()[1].getSimpleName().equals("ResolvableProfile")) faceDraw = m;
            }
            Object prof = profile(server);
            if (faceDraw != null && prof != null) faceDraw.invoke(null, g, prof, x, y, size);
        } catch (Throwable t) { faceDraw = null; }
    }

   private static String gameMode(Object s) {
        Object gm = get(s, "gameMode");
        String m = gm instanceof Integer i ? switch (i) { case 1 -> L.t("Creative"); case 2 -> L.t("Adventure"); case 3 -> L.t("Spectator"); default -> L.t("Survival"); } : L.t("Survival");
        return flag(s, "isHardcore") ? L.t("Hardcore") : m;
    }

   private String worldName(Object s) {
        try {
            Object slot = get(s, "activeSlot");
            Object n = s.getClass().getMethod("getWorldName", int.class).invoke(s, slot instanceof Integer i ? i : 1);
            if (n != null && !String.valueOf(n).isBlank()) return String.valueOf(n);
        } catch (Throwable ignored) {}
        Object mg = get(s, "minigameName");
        return mg != null ? String.valueOf(mg) : L.t("My World");
    }

   private void openScreen(String cls) {
        try {
            Class<?> c = Class.forName(cls);
            for (java.lang.reflect.Constructor<?> k : c.getConstructors())
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isAssignableFrom(Screen.class)) { minecraft.gui.setScreen((Screen) k.newInstance(parent)); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Realms] " + cls + " " + t); }
    }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        mx = mouseX; my = mouseY;
        boxes.clear(); actions.clear();
        int W = width, H = height, topH = Math.round(H * 0.078f);
        float ts = ts();
        List<Object> list = servers();
        if (selected >= list.size()) selected = 0;
        if (addMenu) { int[] saveMouse = { mx, my }; mx = -1; my = -1; drawPage(g, list, W, H, topH, ts); mx = saveMouse[0]; my = saveMouse[1]; boxes.clear(); actions.clear(); drawAddMenu(g, W, H, ts); }
        else drawPage(g, list, W, H, topH, ts);
        nav.draw(g, boxes, Math.max(1, height / 270));
    }

   // ---------- exact Bedrock geometry: measured on Bedrock's 1919x1079 screenshot, 1 unit = 4 screen px (480 x 270 units) ----------
    private float ux() { return width / 480f; }

   private float uy() { return height / 270f; }

   private int X(float u) { return Math.round(u * ux()); }

   private int Y(float u) { return Math.round(u * uy()); }

   private float txt() { return ZText.crisp(0.8f * uy()); }

   private float title() {
      return ZText.crisp(2.0F * this.uy());
   }

   /** Bedrock "elevated pressable": 1u dark outline, 1u light edge (top/left) and darker edge (bottom/right), 2u shade under it. */
    private void elevated(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int kind, boolean hov) {
        int face, hiTL, hiBR, shade;
        switch (kind) {
            case 1 -> { face = hov ? 0xFF8158E8 : 0xFF7345E5; hiTL = 0xFFA264F2; hiBR = 0xFF8E49EB; shade = 0xFF4A1CAC; }   // purple (Realms)
            case 2 -> { face = hov ? 0xFF50913D : 0xFF3C8527; hiTL = 0xFF639D52; hiBR = 0xFF50913D; shade = 0xFF1D4D13; }   // green
            case 3 -> { face = 0xFF8B8B8D; hiTL = 0xFF9A9A9C; hiBR = 0xFF8B8B8D; shade = 0xFF58585A; }                     // disabled
            default -> { face = hov ? 0xFFB1B2B5 : 0xFFD0D1D4; hiTL = 0xFFECEDEE; hiBR = 0xFFE3E3E5; shade = 0xFF58585A; } // light
        }
        int b = Math.max(1, Y(1)), bx = Math.max(1, X(1)), sh = Math.max(2, Y(2));
        g.fill(x0, y0, x1, y1, hov ? 0xFFFFFFFF : 0xFF1E1E1F);
        int ix0 = x0 + bx, iy0 = y0 + b, ix1 = x1 - bx, iy1 = y1 - b - sh;
        g.fill(ix0, iy1, ix1, y1 - b, shade);
        g.fill(ix0, iy0, ix1, iy1, face);
        g.fill(ix0, iy0, ix1, iy0 + b, hiTL);
        g.fill(ix0, iy0, ix0 + bx, iy1, hiTL);
        g.fill(ix1 - bx, iy0 + b, ix1, iy1, hiBR);
        g.fill(ix0 + bx, iy1 - b, ix1, iy1, hiBR);
    }

   /** Text centre line of an elevated button (above its shade). */
    private float midY(int y0, int y1) { return (y0 + Y(1) + (y1 - Y(1) - Y(2) - Y(1))) / 2f + 0.5f; }

   private void keycap(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean right) { ZB.drawKeycap(g, x0, y0, x1, y1, right); }

   private void tab(GuiGraphicsExtractor var1, int var2, int var3, String var4, String[] var5, int[] var6, boolean var7, Runnable var8) {
      KxFx.markNext(var7);
      int i = Math.max(1, this.X(1.0F));
      int j = Math.max(1, this.Y(1.0F));
      int k = this.Y(var7 ? 30.0F : 28.0F);
      int l = this.Y(52.0F);
      boolean flag = !var7 && this.over(var2, this.Y(28.0F), var3, l);
      var1.fill(var2, k, var3, l, -14803425);
      if (var7) {
         var1.fill(var2 + i, k + j, var3 - i, l - j, -13553101);
         var1.fill(var2 + i, k + j, var3 - i, k + 2 * j, -10855588);
         var1.fill(var2 + i, k + j, var2 + 2 * i, l - j, -10855588);
         var1.fill(var3 - 2 * i, k + 2 * j, var3 - i, l - j, -12171449);
         var1.fill(var2 + 2 * i, l - 2 * j, var3 - i, l - j, -12171449);
      } else {
         int i1 = this.Y(49.0F);
         int j1 = this.Y(51.0F);
         var1.fill(var2 + i, i1, var3 - i, j1, -13553101);
         var1.fill(var2 + i, k + j, var3 - i, i1, flag ? -10724001 : -12039862);
         var1.fill(var2 + i, k + j, var3 - i, k + 2 * j, -9605778);
         var1.fill(var2 + i, k + j, var2 + 2 * i, i1, -9605778);
         var1.fill(var3 - 2 * i, k + 2 * j, var3 - i, i1, -10855588);
         var1.fill(var2 + 2 * i, i1 - j, var3 - i, i1, -10855588);
      }

      float f5 = this.txt();
      float f6 = this.Y(12.0F);
      float f = this.X(4.0F);
      float f1 = this.font.width(var4) * ZText.crisp(f5);
      float f2 = f6 + f + f1;
      float f3 = (var2 + var3) / 2.0F - f2 / 2.0F;
      float f4 = var7 ? this.Y(40.75F) : this.Y(38.75F);
      KxPatch.tabIcon(var1, var5, var6, f3, f4 - f6 / 2.0F, f6);
      ZText.draw(var1, this.font, var4, f3 + f6 + f, f4, f5, -1, false, false);
      if (var7) {
         int k1 = (var2 + var3) / 2;
         int l1 = this.X(24.0F);
         var1.fill(k1 - l1 / 2, this.Y(50.0F), k1 + l1 / 2, this.Y(51.0F), -1);
      }

      if (var8 != null && !var7) {
         this.hit(var2, this.Y(28.0F), var3, l, var8);
      }

      KxFx.markNext(false);
   }

   private void drawPage(GuiGraphicsExtractor var1, List<Object> var2, int var3, int var4, int var5, float var6) {
      float f = this.txt();
      this.tab(
         var1,
         this.X(10.0F),
         this.X(164.0F),
         L.t("Worlds"),
         ZPlay.IC_WORLD,
         ZPlay.IC_WORLD_P,
         false,
         () -> this.openScreen("net.minecraft.client.gui.screens.worldselection.SelectWorldScreen")
      );
      this.tab(
         var1,
         this.X(316.0F),
         this.X(470.0F),
         L.t("Servers"),
         ZPlay.IC_GLOBE,
         ZPlay.IC_GLOBE_P,
         false,
         () -> this.openScreen("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen")
      );
      int i = this.X(10.0F);
      int j = this.X(159.0F);
      int k = this.Y(56.0F);
      int l = this.Y(91.0F);
      int i1 = this.Y(34.0F);
      int j1 = this.Y(3.4F);
      int k1 = Math.max(1, var2.size());
      int l1 = var2.isEmpty() ? this.Y(95.0F) : l + k1 * i1 + (k1 - 1) * j1 + this.Y(5.0F);
      int i2 = l1 + this.Y(24.0F);
      int j2 = i2 + this.Y(8.0F);
      var1.fill(i, k, j, k + this.Y(1.0F), -16777216);
      var1.fill(i, j2 - this.Y(1.0F), j, j2, -16777216);
      var1.fill(i, k + this.Y(1.0F), i + this.X(1.0F), j2 - this.Y(1.0F), -16777216);
      var1.fill(j - this.X(1.0F), k + this.Y(1.0F), j, j2 - this.Y(1.0F), -16777216);
      var1.fill(i + this.X(1.0F), k + this.Y(1.0F), j - this.X(1.0F), j2 - this.Y(1.0F), -1946157056);
      ZText.draw(var1, this.font, L.t("Your Realms (") + var2.size() + ")", this.X(19.0F), this.Y(79.5F), f, -1, false, false);
      var1.fill(i + this.X(1.0F), this.Y(88.0F), j - this.X(1.0F), this.Y(89.0F), -12895429);
      var1.fill(i + this.X(1.0F), this.Y(89.0F), j - this.X(1.0F), this.Y(90.0F), -15263977);

      for (int k2 = 0; k2 < var2.size(); k2++) {
         Object object = var2.get(k2);
         int l2 = l + k2 * (i1 + j1);
         boolean flag = k2 == this.selected;
         boolean flag1 = this.over(i, l2, this.X(150.0F), l2 + i1);
         var1.fill(i + this.X(1.0F), l2, this.X(150.0F), l2 + i1, flag ? -12039862 : (flag1 ? -12697792 : -13553101));
         var1.fill(i + this.X(1.0F), l2 + i1 - Math.max(1, this.Y(0.5F)), this.X(150.0F), l2 + i1, flag ? -10855588 : -12895429);
         int i3 = this.Y(24.0F);
         int j3 = l2 + (i1 - this.Y(26.0F)) / 2 + this.Y(1.0F);
         var1.fill(this.X(19.0F), j3 - this.Y(1.0F), this.X(19.0F) + i3 + 2 * this.X(1.0F), j3 + i3 + this.Y(1.0F), -14803425);
         this.face(var1, object, this.X(20.0F), j3, i3);
         ZText.fit(
            var1,
            this.font,
            String.valueOf(get(object, "name")),
            this.X(49.0F),
            l2 + this.Y(12.0F),
            this.X(150.0F) - this.X(49.0F) - this.X(3.0F),
            f,
            -1,
            false,
            false
         );
         String s = flag(object, "expired") ? L.t("Expired") : String.valueOf(get(object, "owner") == null ? "" : get(object, "owner"));
         ZText.fit(
            var1,
            this.font,
            s,
            this.X(49.0F),
            l2 + this.Y(21.75F),
            this.X(150.0F) - this.X(49.0F) - this.X(3.0F),
            f,
            flag(object, "expired") ? -38037 : -3092012,
            false,
            false
         );
         int k2Copy = k2;
         this.hit(i, l2, this.X(150.0F), l2 + i1, () -> {
            this.selected = k2Copy;
            this.rScroll = 0.0F;
            this.showMore = false;
         });
      }

      int k5 = this.X(19.0F);
      int l5 = this.X(150.25F);
      boolean flag5 = this.over(k5, l1, l5, i2);
      this.elevated(var1, k5, l1, l5, i2, 0, flag5);
      String s2 = L.t("Add/Join Realm");
      float f9 = this.font.width(s2) * ZText.crisp(f);
      float f10 = this.X(7.0F);
      float f11 = this.X(3.4F);
      float f12 = f10 + f11 + f9;
      float f1 = (k5 + l5) / 2.0F - f12 / 2.0F;
      float f2 = this.midY(l1, i2);
      int k3 = Math.max(1, this.Y(1.0F));
      var1.fill(Math.round(f1), Math.round(f2) - k3 / 2 - k3 % 2, Math.round(f1 + f10), Math.round(f2) + k3 / 2, -14803425);
      var1.fill(
         Math.round(f1 + f10 / 2.0F) - k3 / 2, Math.round(f2 - f10 / 2.0F), Math.round(f1 + f10 / 2.0F) - k3 / 2 + k3, Math.round(f2 + f10 / 2.0F), -14803425
      );
      ZText.draw(var1, this.font, s2, f1 + f10 + f11, f2, f, -14803425, false, false);
      this.hit(k5, l1, l5, i2, () -> this.addMenu = true);
      int i6 = this.X(163.25F);
      int j6 = this.X(466.0F);
      int k6 = this.Y(56.0F);
      int l6 = this.X(164.25F);
      int i7 = this.X(458.0F);
      var1.fill(i6, k6, j6, var4, -14803425);
      var1.fill(l6, k6 + this.Y(1.0F), j6 - this.X(1.0F), var4, -12039862);
      var1.enableScissor(l6, k6 + this.Y(1.0F), i7, var4);
      this.clipTop = k6 + this.Y(1.0F);
      this.clipBottom = var4;
      int j7 = k6 + this.Y(1.0F) - Math.round(this.rScroll);
      k3 = var2.isEmpty() ? this.marketing(var1, l6, i7, j7, f) : this.realmPanel(var1, var2.get(this.selected), l6, i7, j7, f);
      this.clipTop = -1;
      this.clipBottom = Integer.MAX_VALUE;
      var1.disableScissor();
      this.rContentH = k3 + this.rScroll - (k6 + this.Y(1.0F));
      int l3 = var4 - (k6 + this.Y(1.0F));
      float f3 = Math.max(0.0F, this.rContentH - l3);
      if (this.rScroll > f3) {
         this.rScroll = f3;
      }

      int i4 = this.X(458.0F);
      int j4 = this.X(464.0F);
      var1.fill(i4, k6, j4, var4, -12039862);
      var1.fill(this.X(460.0F), k6, this.X(462.0F), var4, -10987430);
      this.bar = null;
      if (f3 > 0.0F) {
         int k4 = var4 - k6;
         int l4 = Math.max(this.Y(16.0F), Math.round(k4 * l3 / this.rContentH));
         int i5 = k6 + Math.round((k4 - l4) * (this.rScroll / f3));
         boolean flag2 = this.dragBar || this.over(i4, k6, j4, var4);
         var1.fill(i4, i5, j4, i5 + l4, -16777216);
         var1.fill(i4 + this.X(1.0F), i5 + this.Y(1.0F), j4 - this.X(1.0F), i5 + l4 - this.Y(1.0F), -10987430);
         var1.fill(i4 + this.X(1.0F), i5 + this.Y(1.0F), j4 - this.X(1.0F), i5 + l4 - this.Y(3.0F), flag2 ? -1 : -1644309);
         var1.fill(i4 + this.X(1.0F), i5 + this.Y(1.0F), i4 + this.X(2.0F), i5 + l4 - this.Y(3.0F), -657673);
         var1.fill(j4 - this.X(2.0F), i5 + this.Y(1.0F), j4 - this.X(1.0F), i5 + l4 - this.Y(3.0F), -986637);
         var1.fill(i4 + this.X(1.0F), i5 + l4 - this.Y(3.4F), j4 - this.X(1.0F), i5 + l4 - this.Y(3.0F), -986637);
         this.bar = new int[]{i4 - 4, k6, j4 + 4, var4, l4};
      }

      this.tab(var1, this.X(164.0F), this.X(316.0F), L.t("Realms"), ZPlay.IC_REALMS, ZPlay.IC_REALMS_P, true, null);
      this.keycap(var1, this.X(5.5F), this.Y(34.0F), this.X(16.5F), this.Y(46.0F), false);
      this.keycap(var1, this.X(463.0F), this.Y(34.0F), this.X(474.0F), this.Y(46.0F), true);
      var1.fill(0, 0, var3, this.Y(21.0F), -1644309);
      var1.fill(0, this.Y(21.0F), var3, this.Y(22.0F), -1315345);
      var1.fill(0, this.Y(22.0F), var3, this.Y(24.0F), -5131595);
      int k7 = this.X(22.0F);
      if (this.over(0, 0, k7, this.Y(22.0F))) {
         var1.fill(0, 0, k7, this.Y(21.0F), -3092012);
      }

      TogHover.realmsBack(this, var1, this.X(11.0F), this.Y(11.0F), Math.max(5, this.Y(3.4F)));
      this.boxes.add(new int[]{0, 0, k7, this.Y(22.0F)});
      this.actions.add(this::back);
      int l7 = this.X(416.5F);
      TogHover.socialDivider(var1, l7, 0, l7 + this.X(1.0F), this.Y(22.0F), -1);
      if (this.over(l7 + this.X(1.0F), 0, var3, this.Y(22.0F))) {
         var1.fill(l7 + this.X(1.0F), 0, var3, this.Y(21.0F), -3092012);
      }

      String s3 = XboxLive.state == XboxLive.State.READY ? L.t("Social (") + XboxLive.onlineCount() + ")" : L.t("Social");
      float f13 = this.Y(9.0F);
      float f4 = this.font.width(s3) * ZText.crisp(f);
      float f5 = l7 + this.X(1.0F) + (var3 - l7 - this.X(1.0F) - f13 - this.X(3.0F) - f4) / 2.0F;
      ZPlay.drawIcon(var1, ZPlay.IC_SOCIAL, ZPlay.IC_SOCIAL_P, f5, this.Y(11.0F) - f13 / 2.0F, f13);
      ZText.draw(var1, this.font, s3, f5 + f13 + this.X(3.0F), this.Y(11.0F), f, -14803425, false, false);
      this.boxes.add(new int[]{l7 + this.X(1.0F), 0, var3, this.Y(22.0F)});
      this.actions.add(ZFriends::open);
      Font font1 = this.font;
      String s4 = L.t("PLAY");
      float f14 = var3 / 2.0F;
      float f15 = this.Y(11.0F);
      float f16 = this.title();
      boolean flag4 = true;
      boolean flag3 = true;
      int j5 = -14803425;
      float f8 = f16;
      float f7 = f15;
      float f6 = f14;
      String s1 = s4;
      Font font = font1;
      if (!ZTen.draw(var1, s1, f6, f7, f8 * 3.4F, j5)) {
         ZText.draw(var1, font, s1, f6, f7, f8, j5, flag3, flag4);
      }
   }

   /** Selected realm, laid out exactly like Bedrock's right panel. */
    private int realmPanel(GuiGraphicsExtractor g, Object s, int x0, int x1, int y, float ts) {
        int imgH = Y(89);                 // 228..584 px
        g.fill(x0, y, x1, y + imgH, 0xFF2A2A2A);
        banner(g, s, x0, y, x1, y + imgH);
        int stripTop = y + Y(61.5f);      // 470 px
        g.fill(x0, stripTop, x1, y + imgH, 0xB0000000);
        boolean expired = flag(s, "expired");
        Object state = get(s, "state");
        String st = expired ? L.t("Expired") : state != null && state.toString().equals("OPEN") ? L.t("Online") : state != null && state.toString().equals("UNINITIALIZED") ? L.t("Not Set Up") : L.t("Closed");
        float cy = y + Y(75);             // 528 px
        int cx0 = X(176.25f), cx1 = X(452.75f);
        ZText.draw(g, font, st, cx0, cy, ts, expired ? 0xFFFF6B6B : 0xFFFFFFFF, false, false);
        float px = cx0 + font.width(st) * ZText.crisp(ts) + X(9), isz = Y(10);
        ZPlay.drawIcon(g, PERSON, PERSON_P, px, cy - isz / 2f, isz);
        Integer on = online.get(id(s));
        ZText.draw(g, font, (on == null ? 0 : on) + "/10", px + isz + X(6.5f), cy, ts, 0xFFFFFFFF, false, false);
        y += imgH;
        // edge under the picture
        g.fill(x0, y, x1, y + Y(1), 0xFF1E1E1F);
        g.fill(x0, y + Y(1), x1, y + Y(2), 0xFF5A5B5C);
        int top = y;                       // 585 px
        ZText.fit(g, font, worldName(s), cx0, top + Y(12), cx1 - cx0, ts, 0xFFFFFFFF, false, false);
        boolean own = owner(s);
        int tg0 = top + Y(21), tg1 = top + Y(30.75f);
        String gm = gameMode(s);
        int gw = Math.round(font.width(gm) * ZText.crisp(ts)) + 2 * X(2);
        g.fill(cx0, tg0, cx0 + gw, tg1, 0xFF1E1E1F);
        ZText.draw(g, font, gm, cx0 + X(2), (tg0 + tg1) / 2f, ts, 0xFFFFFFFF, false, false);
        String tag = own ? L.t("Your Realm") : L.t("Guest");
        int lx0 = cx0 + gw + X(2), lw = Math.round(font.width(tag) * ZText.crisp(ts)) + 2 * X(2);
        g.fill(lx0, tg0, lx0 + lw, tg1, own ? 0xFFAC90F3 : 0xFFB1B2B5);
        ZText.draw(g, font, tag, lx0 + X(2), (tg0 + tg1) / 2f, ts, 0xFF1E1E1F, false, false);
        int by0 = top + Y(37), by1 = top + Y(61);   // 733..828 px
        int mid0 = X(312.5f), mid1 = X(316.75f);
        final Object srv = s;
        boolean mh = over(cx0, by0, mid0, by1);
        elevated(g, cx0, by0, mid0, by1, 0, mh);
        {
            String lb = own ? L.t("Realm Main Menu") : L.t("Leave Realm");
            float iz = Y(11), tw = font.width(lb) * ZText.crisp(ts), total = iz + X(3) + tw;
            float sx = (cx0 + mid0) / 2f - total / 2f, my2 = midY(by0, by1);
            ZPlay.drawIcon(g, MENU, ICON_P, sx, my2 - iz / 2f, iz);
            ZText.draw(g, font, lb, sx + iz + X(3), my2, ts, 0xFF1E1E1F, false, false);
        }
        hit(cx0, by0, mid0, by1, own ? () -> call("configureClicked", srv) : () -> call("leaveClicked", srv));
        boolean renew = own && expired, can = renew || canPlay(s);
        boolean jh = can && over(mid1, by0, cx1, by1);
        elevated(g, mid1, by0, cx1, by1, can ? 1 : 3, jh);
        ZText.draw(g, font, renew ? L.t("RENEW") : L.t("PLAY"), (mid1 + cx1) / 2f, midY(by0, by1), title(), can ? 0xFFFFFFFF : 0xFF5A5A5C, true, true);
        if (can) hit(mid1, by0, cx1, by1, renew ? () -> call("onRenew", srv) : () -> play(srv));
        // separator
        int sep = top + Y(66);              // 849 px
        g.fill(x0, sep, x1, sep + Y(1), 0xFF333334);
        g.fill(x0, sep + Y(1), x1, sep + Y(2), 0xFF5A5B5C);
        // about: purple tab + rule
        int t0 = top + Y(73), ruleTop = top + Y(83), boxTop = top + Y(88.25f);
        String al = L.t("About This Realm");
        int tabX1 = cx0 + Math.round(font.width(al) * ZText.crisp(ts)) + 2 * X(4.5f);
        g.fill(cx0, t0, tabX1, boxTop, 0xFF1E1E1F);
        g.fill(cx0, ruleTop, cx1, boxTop, 0xFF1E1E1F);
        g.fill(cx0 + X(1), t0 + Y(1), tabX1 - X(1), boxTop - Y(1), 0xFF7345E5);
        g.fill(cx0 + X(1), ruleTop + Y(1), cx1 - X(1), boxTop - Y(1), 0xFF7345E5);
        ZText.draw(g, font, al, cx0 + X(4.5f), t0 + Y(5.75f), ts, 0xFFFFFFFF, false, false);
        // rows
        List<String> rows = new ArrayList<>();
        Object motd = get(s, "motd");
        rows.add(motd == null || String.valueOf(motd).isBlank() ? "-" : String.valueOf(motd));
        Object days = get(s, "daysLeft");
        if (expired) rows.add(flag(s, "expiredTrial") ? L.t("The free trial has ended") : L.t("Your subscription has expired"));
        else if (own && days instanceof Integer d && d >= 0) rows.add(L.t("Days left: ") + d);
        else rows.add(L.t("Version: ") + (get(s, "activeVersion") == null ? "-" : get(s, "activeVersion")));
        if (showMore) {
            Object owner = get(s, "owner");
            if (owner != null) rows.add(L.t("Owner: ") + owner);
            rows.add(L.t("Game mode: ") + gameMode(s));
            Object ver = get(s, "activeVersion");
            if (ver != null) rows.add(L.t("Version: ") + ver);
            Object pl = get(s, "players");
            if (pl instanceof java.util.Collection<?> c) rows.add(L.t("Members invited: ") + c.size());
        }
        int rh = Y(22), ry = boxTop - Y(1);
        for (int i = 0; i < rows.size(); i++) {
            g.fill(cx0, ry, cx1, ry + rh + Y(1), 0xFF1E1E1F);
            g.fill(cx0 + X(1), ry + Y(1), cx1 - X(1), ry + rh, 0xFF313233);
            ZText.fit(g, font, rows.get(i), cx0 + X(9), ry + Y(1) + rh / 2f, cx1 - cx0 - X(14), ts, i == 0 ? 0xFFFFFFFF : 0xFFD0D1D4, false, false);
            ry += rh;
        }
        int my0 = ry + Y(1) + Y(5), my1 = my0 + Y(24);
        boolean ih = over(cx0, my0, cx1, my1);
        elevated(g, cx0, my0, cx1, my1, 0, ih);
        {
            String lb = showMore ? L.t("Less Info") : L.t("More Info");
            float iz = Y(11), tw = font.width(lb) * ZText.crisp(ts), total = iz + X(3) + tw;
            float sx = (cx0 + cx1) / 2f - total / 2f, my2 = midY(my0, my1);
            ZPlay.drawIcon(g, INFO, ICON_P, sx, my2 - iz / 2f, iz);
            ZText.draw(g, font, lb, sx + iz + X(3), my2, ts, 0xFF1E1E1F, false, false);
        }
        hit(cx0, my0, cx1, my1, () -> showMore = !showMore);
        return my1 + Y(8);
    }

   private static java.io.File findBedrockBanner() {
        List<java.io.File> roots = new ArrayList<>();
        for (char d = 'C'; d <= 'H'; d++) {
            roots.add(new java.io.File(d + ":\\XboxGames\\Minecraft for Windows\\Content\\data\\gui\\dist\\hbui\\assets"));
            roots.add(new java.io.File(d + ":\\XboxGames\\Minecraft\\Content\\data\\gui\\dist\\hbui\\assets"));
        }
        for (java.io.File r : roots) {
            java.io.File[] fs = r.listFiles((dir, name) -> name.startsWith("Realms_Default_Thumbnail") || name.startsWith("realms_default_image"));
            if (fs == null || fs.length == 0) continue;
            java.util.Arrays.sort(fs, (a, b) -> Boolean.compare(b.getName().startsWith("Realms_Default_Thumbnail"), a.getName().startsWith("Realms_Default_Thumbnail")));
            return fs[0];
        }
        return null;
    }

   private void loadBanner() {
        if (bannerTried) return;
        bannerTried = true;
        try {
            java.io.File f = findBedrockBanner();
            if (f == null) return;
            java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(f);
            if (src == null) return;
            int w = Math.min(1280, src.getWidth()), h = Math.round(src.getHeight() * (w / (float) src.getWidth()));
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(src, 0, 0, w, h, null);
            g2.dispose();
            net.minecraft.client.renderer.texture.DynamicTexture tex = new net.minecraft.client.renderer.texture.DynamicTexture(() -> "ans_realms_banner", w, h, true);
            com.mojang.blaze3d.platform.NativeImage px = tex.getPixels();
            for (int yy = 0; yy < h; yy++) for (int xx = 0; xx < w; xx++) px.setPixel(xx, yy, 0xFF000000 | img.getRGB(xx, yy));
            tex.upload();
            net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", "realms_banner");
            minecraft.getTextureManager().register(id, tex);
            bannerTex = id; bannerW = w; bannerH = h;
        } catch (Throwable t) { System.out.println("[Orevista/Realms] banner " + t); }
    }

   private void banner(GuiGraphicsExtractor g, Object s, int x0, int y0, int x1, int y1) {
        loadBanner();
        if (bannerTex instanceof net.minecraft.resources.Identifier id) { ZPlay.drawCover(g, id, x0, y0, x1 - x0, y1 - y0, bannerW, bannerH); return; }
        if (tiles != null && !tiles.isEmpty()) {
            Tile t = tiles.get((int) Math.floorMod(id(s), (long) tiles.size()));
            ZPlay.drawCover(g, t.tex(), x0, y0, x1 - x0, y1 - y0, t.w(), t.h());
        }
    }

   private int marketing(GuiGraphicsExtractor var1, int var2, int var3, int var4, float var5) {
      int i = this.width;
      int j = this.height;
      int k = var3 - var2;
      int l = Math.round(j * 0.45F);
      var1.fill(var2, var4, var3, var4 + l, -14803426);
      var1.fill(var2 + 2, var4 + 2, var3 - 2, var4 + l - 2, -16053718);
      this.collage(var1, var2 + 2, var4 + 2, var3 - 2, var4 + l - 2);
      float f = var2 + i * 0.02F;
      float f1 = k * 0.56F;
      int i1 = var4 + Math.round(l * 0.2F);
      i1 = this.para(var1, ZBedrockFiles.t("A SERVER FOR YOU AND YOUR FRIENDS"), f, i1, f1, KxRealmFit.heading(this.font, f1, var5, l, j), -1553213)
         + Math.round(j * 0.012F);
      i1 = this.para(
         var1, L.t("Run your own Minecraft server with your rules! Members play free, even when you're not there."), f, i1, f1, var5 * 0.9F, -1
      );
      this.button(
         var1,
         Math.round(f),
         i1 + Math.round(j * 0.03F),
         Math.round(k * 0.42F),
         Math.round(j * 0.08F),
         this.trial ? L.t("Try It Free") : L.t("Add Realm"),
         1,
         () -> this.call("openRealmsPdp", null)
      );
      var4 += l + Math.round(j * 0.025F);
      var4 = this.section(var1, var2, var3, var4, L.t("What are Realms?")) + Math.round(j * 0.01F);

      for (int j1 = 0; j1 < WHAT.length; j1++) {
         float f2 = var2 + k * 0.2F;
         float f3 = k * 0.76F;
         int l1 = var4 + Math.round(j * 0.022F);
         int i2 = l1 + Math.round(j * 0.04F);
         List list = ZText.wrap(this.font, L.t(WHAT[j1][1]), f3, ZText.crisp(var5 * 0.9F));
         int j2 = i2 - var4 + list.size() * Math.round(10.0F * ZText.crisp(var5 * 0.9F) + 1.0F) + Math.round(j * 0.022F);
         this.card(var1, var2, var4, var3, var4 + j2, -12039862);
         this.featureIcon(var1, j1, var2 + Math.round(k * 0.04F), var4 + (j2 - Math.round(j * 0.08F)) / 2, Math.round(j * 0.08F));
         ZText.fit(var1, this.font, L.t(WHAT[j1][0]), f2, l1 + j * 0.018F, f3, var5 * 1.1F, -1, false, false);
         this.para(var1, L.t(WHAT[j1][1]), f2, i2, f3, var5 * 0.9F, -3092012);
         var4 = var4 + j2 + Math.round(j * 0.012F);
      }

      var4 += Math.round(j * 0.02F);
      var4 = this.section(var1, var2, var3, var4, L.t("FAQ")) + Math.round(j * 0.01F);
      int k2 = Math.round(j * 0.07F);

      for (int k1 = 0; k1 < FAQ.length; k1++) {
         boolean flag = this.openFaq == k1;
         List list1 = flag ? ZText.wrap(this.font, L.t(FAQ[k1][1]), k * 0.9F, ZText.crisp(var5 * 0.9F)) : List.of();
         int l2 = flag ? list1.size() * Math.round(10.0F * ZText.crisp(var5 * 0.9F) + 1.0F) + Math.round(j * 0.025F) : 0;
         boolean flag1 = this.over(var2, var4, var3, var4 + k2);
         var1.fill(var2, var4, var3, var4 + k2 + l2, flag1 ? -1 : -14803426);
         var1.fill(var2 + 2, var4 + 2, var3 - 2, var4 + k2 + l2 - 2, -13553101);
         ZText.fit(var1, this.font, L.t(FAQ[k1][0]), var2 + i * 0.01F, var4 + k2 / 2.0F, k * 0.88F, var5 * 0.9F, -1, false, false);
         this.chevron(var1, var3 - Math.round(i * 0.018F), var4 + k2 / 2, Math.max(5, k2 / 6), flag);
         int i3 = k1;
         this.hit(var2, var4, var3, var4 + k2, () -> this.openFaq = this.openFaq == i3 ? -1 : i3);
         if (flag) {
            this.para(var1, L.t(FAQ[k1][1]), var2 + i * 0.01F, var4 + k2, k * 0.9F, var5 * 0.9F, -3092012);
         }

         var4 += k2 + l2 + Math.round(j * 0.01F);
      }

      return var4 + Math.round(j * 0.02F);
   }

   /** Light button with a pixel icon before the label (Realm main menu, More info.). */
    private void iconButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, String[] icon, int style, Runnable r) {
        button(g, x, y, w, h, "", style, r);
        int sh = Math.max(3, Math.round(h * 0.09f));
        float ts = ts(), isz = (h - sh) * 0.5f, gap = isz * 0.35f, tw = font.width(label) * ZText.crisp(ts);
        float sx = x + (w - isz - gap - tw) / 2f, cy = y + (h - sh) / 2f;
        ZPlay.drawIcon(g, icon, ICON_P, sx, cy - isz / 2f, isz);
        ZText.draw(g, font, label, sx + isz + gap, cy, ts, 0xFF2B2B2B, false, false);
    }

   /** Purple JUGAR button with the big bold Bedrock label. */
    private void bigButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean enabled, Runnable r) {
        button(g, x, y, w, h, "", enabled ? 1 : 3, r);
        int sh = Math.max(3, Math.round(h * 0.09f));
        ZText.draw(g, font, label, x + w / 2f, y + (h - sh) / 2f, ts() * 1.15f, enabled ? 0xFFFFFFFF : 0xFF5A5A5C, true, true);
    }

   private void drawAddMenu(GuiGraphicsExtractor g, int W, int H, float ts) {
        g.fill(0, 0, W, H, 0xB0000000);
        int bw = Math.round(W * 0.42f), bh = Math.round(H * 0.46f), x = (W - bw) / 2, y = (H - bh) / 2;
        int th = Math.round(H * 0.078f);
        g.fill(x - 2, y - 2, x + bw + 2, y + bh + 2, 0xFF1E1E1E);
        g.fill(x, y, x + bw, y + th, 0xFFE6E8EB);
        g.fill(x, y + th, x + bw, y + bh, 0xFF48494A);
        ZText.draw(g, font, L.t("Add/Join Realm"), x + bw / 2f, y + th / 2f, ts, 0xFF2B2B2B, true, true);
        int px = x + Math.round(bw * 0.06f), pw = bw - 2 * Math.round(bw * 0.06f), ph = Math.round(H * 0.08f), py = y + th + Math.round(H * 0.035f), gp = Math.round(H * 0.022f);
        button(g, px, py, pw, ph, L.t("Join with an Invite Code"), 0, () -> { addMenu = false; call("openJoinRealmScreen", null); });
        button(g, px, py + ph + gp, pw, ph, trial ? L.t("Try It Free") : L.t("Buy a Realm"), 1, () -> { addMenu = false; call("openRealmsPdp", null); });
        button(g, px, py + 2 * (ph + gp), pw, ph, L.t("Cancel"), 0, () -> addMenu = false);
        hit(0, 0, W, H, () -> {}); // swallow clicks outside (kept last-checked first)
        boxes.add(0, boxes.remove(boxes.size() - 1)); actions.add(0, actions.remove(actions.size() - 1));
    }

   static List<Tile> tiles() { return tiles; }

   /** Pictures of your worlds (the same thumbnails the Play list shows) for the hero collage. */
    private void loadTiles() {
        if (tiles != null) return;
        tiles = new ArrayList<>();
        try {
            java.io.File saves = new java.io.File((java.io.File) minecraft.getClass().getField("gameDirectory").get(minecraft), "saves");
            java.io.File[] dirs = saves.listFiles(java.io.File::isDirectory);
            if (dirs == null) return;
            java.util.Arrays.sort(dirs, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
            int n = 0;
            for (java.io.File d : dirs) {
                if (n >= 12) break;
                java.io.File f = new java.io.File(d, WorldPreview.FILE);
                if (!f.isFile()) f = new java.io.File(d, "icon.png");
                if (!f.isFile()) continue;
                try (java.io.InputStream in = new java.io.FileInputStream(f); com.mojang.blaze3d.platform.NativeImage img = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                    int iw = img.getWidth(), ih = img.getHeight();
                    final String label = "ans_realms_tile_" + n;
                    net.minecraft.client.renderer.texture.DynamicTexture tex = new net.minecraft.client.renderer.texture.DynamicTexture(() -> label, iw, ih, true);
                    com.mojang.blaze3d.platform.NativeImage px = tex.getPixels();
                    for (int yy = 0; yy < ih; yy++) for (int xx = 0; xx < iw; xx++) px.setPixel(xx, yy, img.getPixel(xx, yy));
                    tex.upload();
                    net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", "realms_tiles/" + n);
                    minecraft.getTextureManager().register(id, tex);
                    tiles.add(new Tile(id, iw, ih));
                    n++;
                } catch (Throwable ignored) {}
            }
        } catch (Throwable t) { System.out.println("[Orevista/Realms] tiles " + t); }
    }

   private void collage(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        int h = y1 - y0, tw = Math.round(h * 0.42f), th = Math.round(tw * 0.62f), gap = Math.max(3, h / 70);
        int left = x0 + Math.round((x1 - x0) * 0.52f);
        g.enableScissor(left, y0, x1, y1);
        int[] cols = { 0xFF3E7A2F, 0xFF6B4A2B, 0xFF2E5C8A, 0xFF8A2E2E, 0xFF5A3E8A, 0xFFC9A64B, 0xFF2F6B5A, 0xFF7A7A7A };
        int k = 0;
        for (int r = -1; r < 5; r++) {
            int ty = y0 + r * (th + gap) - th / 3;
            int shift = r * tw / 3;                     // each row starts further left: the slanted wall look
            for (int c = 0; c < 6; c++) {
                int tx = left + shift + c * (tw + gap) - tw / 2;
                if (tx > x1 || tx + tw < left) continue;
                if (tiles != null && !tiles.isEmpty()) {
                    Tile t = tiles.get(Math.floorMod(k++, tiles.size()));
                    ZPlay.drawCover(g, t.tex(), tx, ty, tw, th, t.w(), t.h());
                } else g.fill(tx, ty, tx + tw, ty + th, cols[Math.floorMod(k++, cols.length)]);
            }
        }
        // fade the left edge into the navy, like Bedrock
        int fade = Math.round((x1 - x0) * 0.16f);
        for (int i = 0; i < fade; i++) {
            int a = Math.round(255 * (1f - i / (float) fade));
            g.fill(left + i, y0, left + i + 1, y1, (a << 24) | 0x0B0A2A);
        }
        g.disableScissor();
    }

   static void chevronRight(GuiGraphicsExtractor g, int cx, int cy, int s) {
        for (int i = 0; i < s; i++) {
            g.fill(cx - s / 2 + i, cy - s + i, cx - s / 2 + i + 2, cy - s + i + 2, 0xFFD0D1D4);
            g.fill(cx - s / 2 + i, cy + s - i - 2, cx - s / 2 + i + 2, cy + s - i, 0xFFD0D1D4);
        }
    }

   private void chevron(GuiGraphicsExtractor g, int cx, int cy, int s, boolean up) {
        for (int i = 0; i < s; i++) {
            int yy = up ? cy + s / 2 - i : cy - s / 2 + i;
            g.fill(cx - s + i, yy, cx - s + i + 2, yy + 2, 0xFFD0D1D4);
            g.fill(cx + s - i - 2, yy, cx + s - i, yy + 2, 0xFFD0D1D4);
        }
    }

   private void chevronLeft(GuiGraphicsExtractor g, int cx, int cy, int s) {
        for (int i = 0; i < s; i++) {
            g.fill(cx - s / 2 + i, cy - i - 1, cx - s / 2 + i + 2, cy - i + 1, 0xFF1E1E1F);
            g.fill(cx - s / 2 + i, cy + i - 1, cx - s / 2 + i + 2, cy + i + 1, 0xFF1E1E1F);
        }
    }

   /** Small pixel pictures for the three feature cards: world map, three friends, a chest + lantern. */
    private void featureIcon(GuiGraphicsExtractor g, int kind, int x, int y, int size) {
        float u = size / 16f;
        java.util.function.BiConsumer<int[], Integer> px = (r, c) ->
            g.fill(Math.round(x + r[0] * u), Math.round(y + r[1] * u), Math.round(x + (r[0] + r[2]) * u), Math.round(y + (r[1] + r[3]) * u), c);
        if (kind == 0) {
            px.accept(new int[] { 2, 3, 12, 10 }, 0xFF6EC1E4);
            px.accept(new int[] { 3, 4, 4, 4 }, 0xFF5DAA3A); px.accept(new int[] { 8, 6, 5, 5 }, 0xFF5DAA3A); px.accept(new int[] { 5, 9, 3, 3 }, 0xFF4E9330);
            px.accept(new int[] { 0, 0, 3, 3 }, 0xFFFFE066);
        } else if (kind == 1) {
            int[][] skin = { { 0xFF5A3A22, 0xFF8D5A3B }, { 0xFFE8C36A, 0xFF7A49E0 }, { 0xFF3B2A1A, 0xFFB5552B } };
            for (int i = 0; i < 3; i++) {
                int ox = 1 + i * 5;
                px.accept(new int[] { ox, 3, 4, 4 }, skin[i][0]);
                px.accept(new int[] { ox, 7, 4, 6 }, skin[i][1]);
            }
        } else {
            px.accept(new int[] { 1, 7, 8, 7 }, 0xFF8B5A2B); px.accept(new int[] { 1, 9, 8, 1 }, 0xFF4A2E14); px.accept(new int[] { 4, 9, 2, 2 }, 0xFFC9C9C9);
            px.accept(new int[] { 11, 5, 3, 9 }, 0xFF6E6E6E); px.accept(new int[] { 11, 7, 3, 3 }, 0xFFFFC94A);
        }
    }

   // ---------- input ----------

    private float viewH() { return height - (Math.round(56 * height / 270f) + Math.round(height / 270f)); }

   private float maxScroll() { return Math.max(0, rContentH - viewH()); }

   private void dragTo(double y) {
        if (bar == null) return;
        int track = bar[3] - bar[1] - bar[4];
        if (track <= 0) return;
        rScroll = (float) Math.max(0, Math.min(maxScroll(), (y - dragOff - bar[1]) / track * maxScroll()));
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (!addMenu && bar != null && e.x() >= bar[0] && e.x() < bar[2] && e.y() >= bar[1] && e.y() < bar[3]) {
            int track = bar[3] - bar[1] - bar[4];
            int pos = bar[1] + Math.round(track * (maxScroll() <= 0 ? 0 : rScroll / maxScroll()));
            // grab the thumb where it was clicked, or jump so its middle is under the mouse
            dragOff = (e.y() >= pos && e.y() < pos + bar[4]) ? e.y() - pos : bar[4] / 2.0;
            dragBar = true;
            dragTo(e.y());
            return true;
        }
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (e.x() >= b[0] && e.x() < b[2] && e.y() >= b[1] && e.y() < b[3]) { ZSound.click(); actions.get(i).run(); return true; }
        }
        return true;
    }

   @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragBar) { dragTo(e.y()); return true; }
        return true;
    }

   @Override
    public boolean mouseReleased(MouseButtonEvent e) { dragBar = false; return true; }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (addMenu) return true;
        rScroll = Math.max(0, Math.min(maxScroll(), rScroll - (float) v * height * 0.06f));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (nav.key(e.key(), boxes, actions)) return true;
        if (e.key() == ZKeys.ESC) { if (addMenu) addMenu = false; else back(); return true; }
        return super.keyPressed(e);
    }

   @Override
    public void onClose() { back(); }

   record Tile(Identifier tex, int w, int h) {
   }
}
