package dev.bedrockui.menu;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ZServers extends Screen {
   public static boolean classic;
   private final Screen parent;
   final Screen vanilla;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private boolean vanillaReady;
   private int selected = 0;
   private boolean reveal;
   private float lScroll;
   private float lContent;
   private int[] lBar;
   private boolean dragL;
   private double dragOff;
   private final List<Object> lan = new ArrayList<>();
   private final Set<Object> pinged = Collections.newSetFromMap(new IdentityHashMap<>());
   private final Map<Object, Object[]> icons = new IdentityHashMap<>();
   static final String[] PLUS = new String[]{
      "................",
      "................",
      "................",
      ".......aa.......",
      ".......aa.......",
      ".......aa.......",
      ".......aa.......",
      "..aaaaaaaaaaaa..",
      "..aaaaaaaaaaaa..",
      ".......aa.......",
      ".......aa.......",
      ".......aa.......",
      ".......aa.......",
      "................",
      "................",
      "................"
   };
   static final String[] PLAYERS = new String[]{
      "................",
      "....aaaa....bb..",
      "...a....a..bbbb.",
      "...a....a...bb..",
      "...a....a.......",
      "....a..a........",
      "..aa....aa......",
      ".a........a.....",
      ".a........a.....",
      ".a........a.....",
      ".aa......aa.....",
      "................",
      "................",
      "................",
      "................",
      "................"
   };
   static final int[] PLAYERS_P = new int[]{-1, -11349681};

   public ZServers(Screen parent, Screen vanilla) {
        super(Component.literal(L.t("Servers")));
        this.parent = parent;
        this.vanilla = vanilla;
    }

   public static Screen parentOf(Screen vanilla) {
        try { Field f = vanilla.getClass().getDeclaredField("lastScreen"); f.setAccessible(true); return (Screen) f.get(vanilla); }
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
        if (!vanillaReady) {
            vanillaReady = true;
            ZGuard.quiet(() -> {
                try { Screen.class.getMethod("init", int.class, int.class).invoke(vanilla, width, height); }
                catch (Throwable t) { System.out.println("[Orevista/Servers] vanilla init " + (t.getCause() != null ? t.getCause() : t)); }
            });
        }
    }

   // ---------- data ----------

    private Object serverList() {
        try { return vanilla.getClass().getMethod("getServers").invoke(vanilla); } catch (Throwable t) { return null; }
    }

   private Object pinger() {
        try { return vanilla.getClass().getMethod("getPinger").invoke(vanilla); } catch (Throwable t) { return null; }
    }

   private List<Object> saved() {
        List<Object> out = new ArrayList<>();
        Object sl = serverList();
        if (sl == null) return out;
        try {
            int n = (int) sl.getClass().getMethod("size").invoke(sl);
            Method get = sl.getClass().getMethod("get", int.class);
            for (int i = 0; i < n; i++) out.add(get.invoke(sl, i));
        } catch (Throwable ignored) {}
        return out;
    }

   @Override
    public void tick() {
        try { Object p = pinger(); if (p != null) p.getClass().getMethod("tick").invoke(p); } catch (Throwable ignored) {}
        try {
            Field f = vanilla.getClass().getDeclaredField("lanServerList"); f.setAccessible(true);
            Object l = f.get(vanilla);
            if (l != null) {
                Object dirty = l.getClass().getMethod("takeDirtyServers").invoke(l);
                if (dirty instanceof List<?> d) { lan.clear(); lan.addAll(d); }
            }
        } catch (Throwable ignored) {}
    }

   private static Object get(Object o, String f) { try { return o.getClass().getField(f).get(o); } catch (Throwable t) { return null; } }

   private static Object call(Object o, String m) { try { return o.getClass().getMethod(m).invoke(o); } catch (Throwable t) { return null; } }

   private static String text(Object comp) { if (comp == null) return ""; Object s = call(comp, "getString"); return s == null ? "" : String.valueOf(s); }

   private String state(Object d) { Object s = call(d, "state"); return s == null ? "INITIAL" : s.toString(); }

   /** Ping a saved server once (what the vanilla list does when the entry is drawn). */
    private void ping(Object data) {
        if (!pinged.add(data)) return;
        try {
            Class<?> st = Class.forName("net.minecraft.client.multiplayer.ServerData$State");
            data.getClass().getMethod("setState", st).invoke(data, st.getField("PINGING").get(null));
            data.getClass().getField("motd").set(data, Component.literal(L.t("Locating server…")));
            data.getClass().getField("ping").setLong(data, -1L);
        } catch (Throwable ignored) {}
        Thread t = new Thread(() -> {
            try {
                Object pinger = pinger();
                Class<?> eh = Class.forName("net.minecraft.server.network.EventLoopGroupHolder");
                Object opts = minecraft.getClass().getField("options").get(minecraft);
                boolean nat = (boolean) opts.getClass().getMethod("useNativeTransport").invoke(opts);
                Object holder = eh.getMethod("remote", boolean.class).invoke(null, nat);
                Runnable save = () -> ((java.util.concurrent.Executor) (Object) minecraft).execute(() -> { try { Object sl = serverList(); sl.getClass().getMethod("save").invoke(sl); } catch (Throwable ignored) {} });
                Runnable done = () -> {
                    try {
                        Class<?> st = Class.forName("net.minecraft.client.multiplayer.ServerData$State");
                        Object proto = get(data, "protocol");
                        int current = 0;
                        try { Object v = Class.forName("net.minecraft.SharedConstants").getMethod("getProtocolVersion").invoke(null); current = (int) v; } catch (Throwable ignored) {}
                        Object ok = proto instanceof Integer p && current != 0 && p != current ? st.getField("INCOMPATIBLE").get(null) : st.getField("SUCCESSFUL").get(null);
                        data.getClass().getMethod("setState", st).invoke(data, ok);
                    } catch (Throwable ignored) {}
                };
                for (Method m : pinger.getClass().getMethods())
                    if (m.getName().equals("pingServer") && m.getParameterCount() == 4) { m.invoke(pinger, data, save, done, holder); break; }
            } catch (Throwable e) {
                try {
                    Class<?> st = Class.forName("net.minecraft.client.multiplayer.ServerData$State");
                    data.getClass().getMethod("setState", st).invoke(data, st.getField("UNREACHABLE").get(null));
                    data.getClass().getField("motd").set(data, Component.literal(L.t("Can't connect to the server")));
                } catch (Throwable ignored) {}
            }
        }, "ans-server-ping");
        t.setDaemon(true);
        t.start();
    }

   private Object icon(Object data) {
        byte[] bytes;
        try { bytes = (byte[]) data.getClass().getMethod("getIconBytes").invoke(data); } catch (Throwable t) { return null; }
        if (bytes == null) return null;
        Object[] cached = icons.get(data);
        if (cached != null && cached[1] == bytes) return cached[0];
        try (java.io.InputStream in = new java.io.ByteArrayInputStream(bytes); com.mojang.blaze3d.platform.NativeImage img = com.mojang.blaze3d.platform.NativeImage.read(in)) {
            int w = img.getWidth(), h = img.getHeight();
            final String label = "ans_server_icon";
            net.minecraft.client.renderer.texture.DynamicTexture tex = new net.minecraft.client.renderer.texture.DynamicTexture(() -> label, w, h, true);
            com.mojang.blaze3d.platform.NativeImage px = tex.getPixels();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px.setPixel(x, y, img.getPixel(x, y));
            tex.upload();
            net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", "server_icons/" + Integer.toHexString(System.identityHashCode(data)));
            minecraft.getTextureManager().register(id, tex);
            icons.put(data, new Object[] { id, bytes });
            return id;
        } catch (Throwable t) { icons.put(data, new Object[] { null, bytes }); return null; }
    }

   private void back() {
      try {
         this.vanilla.getClass().getMethod("removed").invoke(this.vanilla);
      } catch (Throwable throwable) {
      }

      this.minecraft.gui.setScreen(ZBackFix.exitTo(this.parent));
   }

   private void join(Object data) {
        try { vanilla.getClass().getMethod("join", Class.forName("net.minecraft.client.multiplayer.ServerData")).invoke(vanilla, data); }
        catch (Throwable t) { System.out.println("[Orevista/Servers] join " + (t.getCause() != null ? t.getCause() : t)); }
    }

   private void joinLan(Object lanServer) {
        try {
            String motd = String.valueOf(call(lanServer, "getMotd")), addr = String.valueOf(call(lanServer, "getAddress"));
            Class<?> sd = Class.forName("net.minecraft.client.multiplayer.ServerData"), type = Class.forName("net.minecraft.client.multiplayer.ServerData$Type");
            Object data = sd.getConstructor(String.class, String.class, type).newInstance(motd, addr, type.getField("LAN").get(null));
            join(data);
        } catch (Throwable t) { System.out.println("[Orevista/Servers] lan " + t); }
    }

   private void openTab(String cls) {
        try {
            Class<?> c = Class.forName(cls);
            for (java.lang.reflect.Constructor<?> k : c.getConstructors())
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isAssignableFrom(Screen.class)) {
                    try { vanilla.getClass().getMethod("removed").invoke(vanilla); } catch (Throwable ignored) {}
                    minecraft.gui.setScreen((Screen) k.newInstance(parent)); return;
                }
        } catch (Throwable t) { System.out.println("[Orevista/Servers] " + cls + " " + t); }
    }

   // ---------- drawing ----------

    static String mask(String ip) {
        StringBuilder sb = new StringBuilder();
        for (char c : ip.toCharArray()) sb.append(Character.isLetterOrDigit(c) ? 'X' : c);
        return sb.toString();
    }

   static String[] splitAddress(String ip) {
        String host = ip == null ? "" : ip.trim(), port = "25565";
        int c = host.lastIndexOf(':');
        if (c > 0 && host.indexOf(':') == c && host.substring(c + 1).chars().allMatch(Character::isDigit)) { port = host.substring(c + 1); host = host.substring(0, c); }
        return new String[] { host, port };
    }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        b.begin(width, height, font, mouseX, mouseY);
        List<Object> list = saved();
        int total = list.size() + lan.size();
        if (selected >= total) selected = Math.max(0, total - 1);
        for (Object d : list) ping(d);

        b.tab(g, b.X(10), b.X(164), L.t("Worlds"), ZPlay.IC_WORLD, ZPlay.IC_WORLD_P, false, () -> openTab("net.minecraft.client.gui.screens.worldselection.SelectWorldScreen"));
        b.tab(g, b.X(164), b.X(316), L.t("Realms"), ZPlay.IC_REALMS, ZPlay.IC_REALMS_P, false, () -> openTab("com.mojang.realmsclient.RealmsMainScreen"));

        drawList(g, list);
        drawDetails(g, list);

        b.tab(g, b.X(316), b.X(470), L.t("Servers"), ZPlay.IC_GLOBE, ZPlay.IC_GLOBE_P, true, null);
        b.keycap(g, b.X(5.5f), b.Y(34), b.X(16.5f), b.Y(46), false);
        b.keycap(g, b.X(463), b.Y(34), b.X(474), b.Y(46), true);
        b.topBar(g, L.t("PLAY"), this::back, true);
        nav.draw(g, b.boxes, Math.max(1, height / 270));
    }

   private void drawList(GuiGraphicsExtractor g, List<Object> list) {
        int x0 = b.X(10.5f), x1 = b.X(159), y0 = b.Y(56), y1 = height - b.Y(4);
        float ts = b.txt();
        g.fill(x0, y0, x1, y0 + b.Y(1), 0xFF000000);
        g.fill(x0, y1 - b.Y(1), x1, y1, 0xFF000000);
        g.fill(x0, y0 + b.Y(1), x0 + b.X(1), y1 - b.Y(1), 0xFF000000);
        g.fill(x1 - b.X(1), y0 + b.Y(1), x1, y1 - b.Y(1), 0xFF000000);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y1 - b.Y(1), 0x8C000000);
        g.enableScissor(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y1 - b.Y(1));
        b.clipTop = y0 + b.Y(1); b.clipBottom = y1 - b.Y(1);
        int y = y0 - Math.round(lScroll);
        int start = y;
        // + Add Server
        int ay0 = y + b.Y(9.3f), ay1 = ay0 + b.Y(23.1f);
        b.button(g, b.X(19.8f), ay0, b.X(150), ay1, L.t("Add Server"), PLUS, ZB.LIGHT, false, () -> minecraft.gui.setScreen(new ZServerEdit(this, null)));
        y = ay1;
        if (ZVia.present()) {
            // ViaFabricPlus puts its version button on the multiplayer screen Orevista replaces: offer it here
            int vy0 = y + b.Y(4), vy1 = vy0 + b.Y(23.1f);
            String t = ZVia.name(ZVia.target());
            b.button(g, b.X(19.8f), vy0, b.X(150), vy1, L.t("Version: ") + (t == null ? "?" : t), null, ZB.LIGHT, false, () -> ZVia.openMain(this));
            y = vy1;
        }
        int idx = 0;
        if (!list.isEmpty()) {
            ZText.draw(g, font, L.t("Other Servers (") + list.size() + ")", b.X(19.1f), y + b.Y(15.5f), ts, 0xFFFFFFFF, false, false);
            y += b.Y(26.3f);
            for (Object d : list) {
                Object ic = icon(d);
                int rh = ic != null ? b.Y(29) : b.Y(24.4f);
                boolean sel = idx == selected, hov = b.over(x0, y, b.X(150), y + rh);
                if (sel || hov) g.fill(x0 + b.X(1), y, b.X(150), y + rh, sel ? 0xFF48494A : 0xFF2A2A2B);
                float tx = b.X(19.1f);
                if (ic instanceof net.minecraft.resources.Identifier id) {
                    int is = b.Y(20), iy = y + (rh - is) / 2;
                    g.fill(b.X(19) - 1, iy - 1, b.X(19) + is + 1, iy + is + 1, 0xFF1E1E1F);
                    ZPlay.drawTexture(g, id, b.X(19), iy, is, is);
                    tx = b.X(43.2f);
                }
                String name = String.valueOf(get(d, "name"));
                String motd = text(get(d, "motd")).replace('\n', ' ');
                ZText.fit(g, font, name, tx, y + rh / 2f - b.Y(5), b.X(150) - tx - b.X(4), ts, 0xFFFFFFFF, false, false);
                String st = state(d);
                int mc = st.equals("UNREACHABLE") ? 0xFFFF6B6B : 0xFFD0D1D4;
                ZText.fit(g, font, motd, tx, y + rh / 2f + b.Y(5), b.X(150) - tx - b.X(4), ts, mc, false, false);
                final int k = idx;
                b.hit(x0, y, b.X(150), y + rh, () -> { selected = k; reveal = false; });
                y += rh;
                idx++;
            }
        }
        if (!lan.isEmpty()) {
            y += b.Y(4);
            ZText.draw(g, font, L.t("LAN Games (") + lan.size() + ")", b.X(19.1f), y + b.Y(8.6f), ts, 0xFFFFFFFF, false, false);
            y += b.Y(16);
            for (Object l : lan) {
                int rh = b.Y(24.4f);
                boolean sel = idx == selected, hov = b.over(x0, y, b.X(150), y + rh);
                if (sel || hov) g.fill(x0 + b.X(1), y, b.X(150), y + rh, sel ? 0xFF48494A : 0xFF2A2A2B);
                ZText.fit(g, font, String.valueOf(call(l, "getMotd")), b.X(19.1f), y + rh / 2f - b.Y(5), b.X(130), ts, 0xFFFFFFFF, false, false);
                ZText.fit(g, font, mask(String.valueOf(call(l, "getAddress"))), b.X(19.1f), y + rh / 2f + b.Y(5), b.X(130), ts, 0xFFD0D1D4, false, false);
                final int k = idx;
                b.hit(x0, y, b.X(150), y + rh, () -> { selected = k; reveal = false; });
                y += rh;
                idx++;
            }
        }
        if (list.isEmpty() && lan.isEmpty()) {
            ZText.fit(g, font, L.t("You haven't added any servers yet"), b.X(19.1f), y + b.Y(15.5f), b.X(130), ts, 0xFFB1B2B5, false, false);
            y += b.Y(26);
        }
        y += b.Y(6);
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        lContent = y - start;
        float view = y1 - y0, max = Math.max(0, lContent - view);
        if (lScroll > max) lScroll = max;
        lBar = b.scrollbar(g, b.X(152.4f), y0 + b.Y(4), b.X(156.3f), y1 - b.Y(4), lScroll, max, view, lContent, dragL);
    }

   private void drawDetails(GuiGraphicsExtractor g, List<Object> list) {
        int x0 = b.X(163.9f), x1 = b.X(465.5f), y0 = b.Y(56);
        float ts = b.txt();
        boolean isLan = selected >= list.size();
        Object d = !isLan && selected < list.size() ? list.get(selected) : null;
        Object l = isLan && selected - list.size() < lan.size() ? lan.get(selected - list.size()) : null;
        if (d == null && l == null) {
            int y1 = b.Y(120);
            g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
            g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y1 - b.Y(1), 0xFF48494A);
            ZText.draw(g, font, L.t("Add a server to play with other players."), (x0 + x1) / 2f, b.Y(78), ts, 0xFFFFFFFF, true, false);
            b.button(g, b.X(235), b.Y(90), b.X(394.3f), b.Y(113), L.t("Add Server"), PLUS, ZB.LIGHT, false, () -> minecraft.gui.setScreen(new ZServerEdit(this, null)));
            return;
        }
        int rows = l != null ? 2 : 3;
        int stripB = b.Y(88.4f), rowH = b.Y(35.6f);
        int bottomTop = stripB + rows * rowH, y1 = l != null ? bottomTop : b.Y(236.7f) - (3 - rows) * rowH;
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        // strip: ping, players, JUGAR
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), stripB, 0xFF1E1E1F);
        float cy = b.Y(71.9f);
        String pingLabel; int bars, bc;
        if (l != null) { pingLabel = L.t("Local Network"); bars = 3; bc = 0xFF52D14F; }
        else {
            String st = state(d);
            long ping = get(d, "ping") instanceof Long p ? p : -1;
            if (st.equals("PINGING") || st.equals("INITIAL")) { pingLabel = L.t("Locating server…"); bars = 0; bc = 0xFF8B8B8D; }
            else if (st.equals("UNREACHABLE")) { pingLabel = L.t("No Connection"); bars = 0; bc = 0xFFFF6B6B; }
            else if (st.equals("INCOMPATIBLE")) { pingLabel = L.t("Incompatible Version"); bars = 0; bc = 0xFFFF6B6B; }
            else if (ping < 150) { pingLabel = L.t("Low Ping"); bars = 3; bc = 0xFF52D14F; }
            else if (ping < 300) { pingLabel = L.t("Medium Ping"); bars = 2; bc = 0xFFF5C518; }
            else { pingLabel = L.t("High Ping"); bars = 1; bc = 0xFFFF5555; }
        }
        // three ascending bars
        int bx = b.X(176.4f), bw = Math.max(1, b.X(1.6f)), bg2 = Math.max(1, b.X(0.8f)), bh = b.Y(6.6f), base = Math.round(cy + bh / 2f);
        for (int i = 0; i < 3; i++) {
            int h = Math.round(bh * (i + 1) / 3f), x = bx + i * (bw + bg2);
            g.fill(x, base - h, x + bw, base, i < bars ? bc : 0xFF58585A);
        }
        ZText.draw(g, font, pingLabel, b.X(187), cy, ts, 0xFFFFFFFF, false, false);
        if (d != null && !state(d).equals("PINGING") && !state(d).equals("INITIAL") && !state(d).equals("UNREACHABLE")) {
            Object players = get(d, "players");
            Object on = players == null ? null : call(players, "online");
            float px = b.X(187) + font.width(pingLabel) * ZText.crisp(ts) + b.X(15.5f), iz = b.Y(11);
            ZPlay.drawIcon(g, PLAYERS, PLAYERS_P, px, cy - iz / 2f, iz);
            ZText.draw(g, font, on == null ? "-" : String.valueOf(on), px + iz + b.X(2), cy, ts, 0xFFFFFFFF, false, false);
        }
        final Object dd = d, ll = l;
        b.button(g, b.X(295), b.Y(60), b.X(453), b.Y(84), L.t("PLAY"), null, ZB.GREEN, true, () -> { if (dd != null) join(dd); else joinLan(ll); });
        // rows
        String name = d != null ? String.valueOf(get(d, "name")) : String.valueOf(call(l, "getMotd"));
        String[] addr = splitAddress(d != null ? String.valueOf(get(d, "ip")) : String.valueOf(call(l, "getAddress")));
        String[][] rowText = d != null
            ? new String[][] { { name, L.t("Server Name") }, { reveal ? addr[0] : mask(addr[0]), L.t("Server Address") }, { addr[1], L.t("Server Port") } }
            : new String[][] { { name, L.t("World name") }, { reveal ? addr[0] + ":" + addr[1] : mask(addr[0] + ":" + addr[1]), L.t("Local Network Address") } };
        for (int i = 0; i < rows; i++) {
            int ry = stripB + i * rowH;
            g.fill(x0 + b.X(1), ry, x1 - b.X(1), ry + rowH, 0xFF313233);
            g.fill(x0 + b.X(1), ry, x1 - b.X(1), ry + b.Y(1), 0xFF48494A);
            ZText.fit(g, font, rowText[i][0], b.X(175.4f), ry + b.Y(11.6f), b.X(210), ts, 0xFFFFFFFF, false, false);
            ZText.draw(g, font, rowText[i][1], b.X(175.4f), ry + b.Y(25.4f), ts, 0xFFD0D1D4, false, false);
            if (i == 1) b.button(g, b.X(394.6f), ry + b.Y(5.8f), b.X(453.7f), ry + b.Y(29.8f), reveal ? L.t("Hide") : L.t("@show|Show"), null, ZB.LIGHT, false, () -> reveal = !reveal);
        }
        if (d != null) {
            g.fill(x0 + b.X(1), bottomTop, x1 - b.X(1), y1 - b.Y(1), 0xFF48494A);
            g.fill(x0 + b.X(1), bottomTop, x1 - b.X(1), bottomTop + b.Y(1), 0xFF5A5B5C);
            if (ZVia.present()) {
                // with ViaFabricPlus: this server's version next to Edit Server
                b.button(g, b.X(175.4f), bottomTop + b.Y(9.5f), b.X(312), bottomTop + b.Y(33.5f), L.t("Version: ") + ZVia.label(dd, null, false), null, ZB.LIGHT, false,
                    () -> ZVia.chooseVersion(this, () -> ZVia.serverVersion(dd), v -> { ZVia.setServerVersion(dd, v); saveList(); repinged(dd); }));
                b.button(g, b.X(316.8f), bottomTop + b.Y(9.5f), b.X(453.7f), bottomTop + b.Y(33.5f), L.t("Edit Server"), null, ZB.LIGHT, false,
                    () -> minecraft.gui.setScreen(new ZServerEdit(this, dd)));
            } else
            b.button(g, b.X(235), bottomTop + b.Y(9.5f), b.X(394.3f), bottomTop + b.Y(33.5f), L.t("Edit Server"), null, ZB.LIGHT, false,
                () -> minecraft.gui.setScreen(new ZServerEdit(this, dd)));
        }
    }

   // ---------- input ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (lBar != null && e.x() >= lBar[0] && e.x() < lBar[2] && e.y() >= lBar[1] && e.y() < lBar[3]) {
            float max = Math.max(0, lContent - (height - b.Y(60)));
            int track = lBar[3] - lBar[1] - lBar[4];
            int pos = lBar[1] + Math.round(track * (max <= 0 ? 0 : lScroll / max));
            dragOff = (e.y() >= pos && e.y() < pos + lBar[4]) ? e.y() - pos : lBar[4] / 2.0;
            dragL = true;
            dragTo(e.y());
            return true;
        }
        b.click(e.x(), e.y());
        return true;
    }

   private void dragTo(double y) {
        if (lBar == null) return;
        int track = lBar[3] - lBar[1] - lBar[4];
        float max = Math.max(0, lContent - (height - b.Y(4) - b.Y(56)));
        if (track > 0) lScroll = (float) Math.max(0, Math.min(max, (y - dragOff - lBar[1]) / track * max));
    }

   @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (dragL) dragTo(e.y()); return true; }

   @Override public boolean mouseReleased(MouseButtonEvent e) { dragL = false; return true; }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (x < b.X(159)) {
            float max = Math.max(0, lContent - (height - b.Y(4) - b.Y(56)));
            lScroll = Math.max(0, Math.min(max, lScroll - (float) v * height * 0.06f));
        }
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (nav.key(e.key(), b.boxes, b.actions)) return true;
        if (e.key() == ZKeys.ESC) { back(); return true; }
        return super.keyPressed(e);
    }

   @Override public void onClose() { back(); }

   /** Save the vanilla server list (servers.dat). */
    void saveList() {
        try { Object sl = serverList(); sl.getClass().getMethod("save").invoke(sl); } catch (Throwable t) { System.out.println("[Orevista/Servers] save " + t); }
    }

   void addServer(Object data) {
        try {
            Object sl = serverList();
            sl.getClass().getMethod("add", data.getClass(), boolean.class).invoke(sl, data, false);
            saveList();
            selected = saved().size() - 1;
        } catch (Throwable t) { System.out.println("[Orevista/Servers] add " + t); }
    }

   void removeServer(Object data) {
        try {
            Object sl = serverList();
            sl.getClass().getMethod("remove", data.getClass()).invoke(sl, data);
            saveList();
            selected = 0;
        } catch (Throwable t) { System.out.println("[Orevista/Servers] remove " + t); }
    }

   void repinged(Object data) { pinged.remove(data); icons.remove(data); }

   void joinServer(Object data) { join(data); }
}
