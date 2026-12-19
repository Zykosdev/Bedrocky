package dev.bedrockui.menu;

import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZServerEdit extends Screen {
   private final ZServers list;
   private final Object data;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private final StringBuilder[] fields = new StringBuilder[]{new StringBuilder(), new StringBuilder(), new StringBuilder()};
   private int focus = -1;
   private boolean confirmDelete;
   private Object version;
   private final boolean via = ZVia.present();
   static final String[] TRASH = new String[]{
      "................",
      "......aaaa......",
      "..aaaaaaaaaaaa..",
      "................",
      "...aaaaaaaaaa...",
      "...a........a...",
      "...a.a.a.a..a...",
      "...a.a.a.a..a...",
      "...a.a.a.a..a...",
      "...a.a.a.a..a...",
      "...a.a.a.a..a...",
      "...a........a...",
      "...aaaaaaaaaa...",
      "................",
      "................",
      "................"
   };
   static final String[] SAVE = new String[]{
      "................",
      ".aaaaaaaaaaaa...",
      ".a..a....a..aa..",
      ".a..a....a...a..",
      ".a..aaaaaa...a..",
      ".a...........a..",
      ".a..........a...",
      ".a.aaaaaaaaa.a..",
      ".a.a.......a.a..",
      ".a.a.......a.a..",
      ".aaaaaaaaaaaaa..",
      "................",
      "................",
      "................",
      "................",
      "................"
   };

   public ZServerEdit(ZServers list, Object data) {
        super(Component.literal(L.t("Server")));
        this.list = list;
        this.data = data;
        if (data != null) {
            try {
                fields[0].append(String.valueOf(data.getClass().getField("name").get(data)));
                String[] a = ZServers.splitAddress(String.valueOf(data.getClass().getField("ip").get(data)));
                fields[1].append(a[0]);
                fields[2].append(a[1]);
            } catch (Throwable ignored) {}
            if (via) version = ZVia.serverVersion(data);
        } else fields[2].append("25565");
    }

   @Override public boolean isPauseScreen() { return false; }

   private String address() {
        String host = fields[1].toString().trim(), port = fields[2].toString().trim();
        if (port.isEmpty() || port.equals("25565")) return host;
        return host + ":" + port;
    }

   private Object build() throws Exception {
        Class<?> sd = Class.forName("net.minecraft.client.multiplayer.ServerData"), type = Class.forName("net.minecraft.client.multiplayer.ServerData$Type");
        String name = fields[0].toString().trim();
        if (name.isEmpty()) name = L.t("Minecraft Server");
        return sd.getConstructor(String.class, String.class, type).newInstance(name, address(), type.getField("OTHER").get(null));
    }

   private boolean valid() { return !fields[1].toString().trim().isEmpty(); }

   private void save() {
        if (!valid()) return;
        try {
            String name = fields[0].toString().trim();
            data.getClass().getField("name").set(data, name.isEmpty() ? L.t("Minecraft Server") : name);
            data.getClass().getField("ip").set(data, address());
            if (via) ZVia.setServerVersion(data, version);
            list.saveList();
            list.repinged(data);
        } catch (Throwable t) { System.out.println("[Orevista/Servers] edit " + t); }
        close();
    }

   private void add(boolean play) {
        if (!valid()) return;
        try {
            Object d = build();
            if (via) ZVia.setServerVersion(d, version);
            list.addServer(d);
            textInput(false);
            if (play) { minecraft.gui.setScreen(list); list.joinServer(d); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Servers] add " + t); }
        close();
    }

   private void delete() {
        list.removeServer(data);
        close();
    }

   private void close() { textInput(false); minecraft.gui.setScreen(list); }

   private void textInput(boolean on) {
        try {
            for (Method m : minecraft.getClass().getMethods())
                if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2) { m.invoke(minecraft, this, on); return; }
        } catch (Throwable ignored) {}
    }

   // ---------- drawing (measured from Bedrock: panel 49.5..431 x 28.4..221 units) ----------

    /** Row layout: Bedrock's three 50.2-unit rows, or four slightly shorter ones with the ViaFabricPlus version row. */
    private float rowH() { return via ? 44f : 50.2f; }

   private float labY() { return via ? 10f : 11.5f; }

   private float fTop() { return via ? 16f : 18.7f; }

   private float fBot() { return via ? 38.5f : 42.5f; }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        b.begin(width, height, font, confirmDelete ? -1 : mouseX, confirmDelete ? -1 : mouseY);
        float ts = b.txt();
        float rh = rowH(), sepU = 28.4f + rh * (via ? 4 : 3) + (via ? 0.6f : 0f);
        int x0 = b.X(49.5f), x1 = b.X(431), y0 = b.Y(28.4f), y1 = b.Y(sepU + 42);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y1 - b.Y(1), 0xFF48494A);
        String[] labels = { L.t("Server Name"), L.t("Server Address"), L.t("Port") };
        String[] ph = { L.t("Example server name"), L.t("IP (1.0.0.1) or URL (www.example.com)"), "25565" };
        for (int i = 0; i < 3; i++) {
            float top = 28.4f + i * rh;
            if (i > 0) {
                int sy = b.Y(top);
                g.fill(x0 + b.X(1), sy - b.Y(1), x1 - b.X(1), sy, 0xFF3A3B3C);
                g.fill(x0 + b.X(1), sy, x1 - b.X(1), sy + b.Y(1), 0xFF5A5B5C);
            }
            ZText.draw(g, font, labels[i], b.X(61.7f), b.Y(top + labY()), ts, 0xFFFFFFFF, false, false);
            int fy0 = b.Y(top + fTop()), fy1 = b.Y(top + fBot());
            b.field(g, b.X(61.7f), fy0, b.X(418.4f), fy1, fields[i].toString(), ph[i], focus == i);
            final int k = i;
            b.hit(b.X(61.7f), fy0, b.X(418.4f), fy1, () -> { focus = k; textInput(true); });
        }
        if (via) {
            // fourth row: the Minecraft version to join this server with (ViaFabricPlus)
            float top = 28.4f + 3 * rh;
            int vy = b.Y(top);
            g.fill(x0 + b.X(1), vy - b.Y(1), x1 - b.X(1), vy, 0xFF3A3B3C);
            g.fill(x0 + b.X(1), vy, x1 - b.X(1), vy + b.Y(1), 0xFF5A5B5C);
            ZText.draw(g, font, L.t("Server Version"), b.X(61.7f), b.Y(top + labY()), ts, 0xFFFFFFFF, false, false);
            b.button(g, b.X(61.7f), b.Y(top + fTop()), b.X(418.4f), b.Y(top + fBot()), ZVia.label(data, version, true), null, ZB.LIGHT, false, () -> {
                focus = -1; textInput(false);
                ZVia.chooseVersion(this, () -> version, v -> version = v);
            });
        }
        int sy = b.Y(sepU);
        g.fill(x0 + b.X(1), sy - b.Y(1), x1 - b.X(1), sy, 0xFF3A3B3C);
        g.fill(x0 + b.X(1), sy, x1 - b.X(1), sy + b.Y(1), 0xFF5A5B5C);
        int by0 = b.Y(sepU + 9), by1 = b.Y(sepU + 32.7f);
        if (data != null) {
            b.button(g, b.X(57.7f), by0, b.X(238), by1, L.t("Delete Server"), TRASH, ZB.RED, false, () -> confirmDelete = true);
            b.button(g, b.X(242.3f), by0, b.X(422.3f), by1, L.t("Save Changes"), SAVE, valid() ? ZB.GREEN : ZB.DISABLED, false, this::save);
        } else {
            b.button(g, b.X(57.7f), by0, b.X(238), by1, L.t("Add Server"), null, valid() ? ZB.LIGHT : ZB.DISABLED, false, () -> add(false));
            b.button(g, b.X(242.3f), by0, b.X(422.3f), by1, L.t("Add and Play"), null, valid() ? ZB.GREEN : ZB.DISABLED, false, () -> add(true));
        }
        b.topBar(g, data != null ? L.t("EDIT SERVER") : L.t("ADD A NEW SERVER"), this::close, false);
        if (confirmDelete) drawConfirm(g, mouseX, mouseY);
        else nav.draw(g, b.boxes, Math.max(1, height / 270));
    }

   private void drawConfirm(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        b.begin(width, height, font, mouseX, mouseY);
        g.fill(0, 0, width, height, 0xB0000000);
        int x0 = b.X(120), x1 = b.X(360), y0 = b.Y(80), y1 = b.Y(185);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), b.Y(102), 0xFFE6E8EB);
        g.fill(x0 + b.X(1), b.Y(102), x1 - b.X(1), y1 - b.Y(1), 0xFF48494A);
        ZText.draw(g, font, L.t("Delete Server"), width / 2f, b.Y(91), b.txt(), 0xFF1E1E1F, true, true);
        ZText.fit(g, font, L.t("Are you sure you want to delete \"") + fields[0] + "\"?", width / 2f, b.Y(120), b.X(220), b.txt(), 0xFFFFFFFF, true, false);
        b.button(g, b.X(130), b.Y(150), b.X(238), b.Y(174), L.t("Cancel"), null, ZB.LIGHT, false, () -> confirmDelete = false);
        b.button(g, b.X(242), b.Y(150), b.X(350), b.Y(174), L.t("Delete"), TRASH, ZB.RED, false, this::delete);
    }

   // ---------- input ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();   // a click lets go of a Ctrl+A selection
        int was = focus;
        if (!b.click(e.x(), e.y()) && !confirmDelete) { focus = -1; textInput(false); }
        if (was >= 0 && focus == was && !insideField(e.x(), e.y())) { focus = -1; textInput(false); }
        return true;
    }

   private boolean insideField(double x, double y) {
        for (int i = 0; i < 3; i++) {
            float top = 28.4f + i * rowH();
            if (x >= b.X(61.7f) && x < b.X(418.4f) && y >= b.Y(top + fTop()) && y < b.Y(top + fBot())) return true;
        }
        return false;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (confirmDelete) { if (k == ZKeys.ESC) confirmDelete = false; else nav.key(k, b.boxes, b.actions); return true; }
        if (focus >= 0) {
            if (ZSel.key(e, this, () -> fields[focus].toString(), v -> { fields[focus].setLength(0); fields[focus].append(v); })) return true;
            if (k == ZKeys.BACKSPACE) { StringBuilder s = fields[focus]; if (s.length() > 0) s.setLength(s.length() - 1); return true; }
            if (k == ZKeys.TAB) { focus = (focus + 1) % 3; return true; }
            if (k == ZKeys.ESC || ZKeys.enter(k)) { focus = -1; textInput(false); return true; }
            if (k == ZKeys.V && e.hasControlDown()) {
                try {
                    Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
                    String clip = String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replaceAll("[\\r\\n\\t]", "");
                    for (char c : clip.toCharArray()) type(c);
                } catch (Throwable ignored) {}
                return true;
            }
            return true;
        }
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { close(); return true; }
        return super.keyPressed(e);
    }

   private void type(int cp) {
        if (cp < 32 || cp == 127 || focus < 0) return;
        StringBuilder s = fields[focus];
        if (focus == 2 && !Character.isDigit(cp)) return;
        int max = focus == 0 ? 32 : focus == 1 ? 253 : 5;
        if (s.length() >= max) return;
        s.appendCodePoint(cp);
    }

   @Override
    public boolean charTyped(CharacterEvent e) {
        if (focus >= 0) ZSel.typed(this, v -> fields[focus].setLength(0));
        try { type(e.codepoint()); } catch (Throwable ignored) {}
        return true;
    }

   @Override public void onClose() { close(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (!NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }
   }
}
