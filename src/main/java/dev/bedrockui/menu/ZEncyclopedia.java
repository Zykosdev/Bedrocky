package dev.bedrockui.menu;

import java.util.ArrayList;
import java.util.List;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Bedrock's "Minecraft Encyclopedia" (the ? button of the crafting screens): the topics on the left, grouped by
 * category, and the chosen topic's text on the right. Everything comes from Bedrock's own files, packed in
 * assets/orevista/encyclopedia.json: the order and contents of encyclopedia_screen.json (paragraphs, headers,
 * spacing) and the texts of its es_MX / en_US language files. Places measured on Bedrock's screen, in units of
 * 1/270 of the screen height.
 */
public class ZEncyclopedia extends Screen {
    private final Screen parent;
    private String topic;

    private static JsonObject data;
    private record Row(String cat, String topic) {}   // a category label (topic null) or a topic button
    private final List<Row> rows = new ArrayList<>();

    private float listScroll, textScroll, listMax, textMax;
    private final List<float[]> boxes = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private double mx, my;

    public ZEncyclopedia(Screen parent, String topic) {
        super(Component.literal(L.t("Minecraft Encyclopedia")));
        this.parent = parent;
        load();
        if (data != null)
            for (JsonElement c : data.getAsJsonArray("categories")) {
                JsonObject co = c.getAsJsonObject();
                Row label = new Row(co.get("cat").getAsString(), null);
                int before = rows.size();
                rows.add(label);
                for (JsonElement s : co.getAsJsonArray("sections")) {
                    String tp = s.getAsJsonObject().get("topic").getAsString();
                    if (!topicName(tp).isEmpty()) rows.add(new Row(null, tp));   // without its text (no Bedrock in the public build): left out
                }
                if (rows.size() == before + 1) rows.remove(before);   // a category with nothing left

            }
        this.topic = topic;
        if (topic == null || find(topic) == null) for (Row r : rows) if (r.topic != null) { this.topic = r.topic; break; }
        scrollToTopic = true;
    }

    private boolean scrollToTopic;

    private static void load() {
        if (data != null) return;
        try (var in = ZEncyclopedia.class.getResourceAsStream("/assets/orevista/encyclopedia.json")) {
            if (in != null) data = JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Throwable t) { System.out.println("[Orevista/Encyclopedia] " + t); }
    }

    /** Bedrock's text for a key, in the game's language (Spanish or English), with its icons turned into keys. */
    static String text(String key) {
        if (key == null) return "";
        if (data == null) { String b = ZBedrockFiles.lang().get(key); return b == null ? "" : clean(b); }
        JsonObject t = data.getAsJsonObject("text");
        JsonObject lang = t.getAsJsonObject(L.english() ? "en" : "es");
        JsonElement v = lang.get(key);
        if (v == null) v = t.getAsJsonObject("es").get(key);
        String s = v != null ? v.getAsString() : ZBedrockFiles.lang().get(key);   // not packed (the public build): the player's own Bedrock
        if (s == null) return "";
        return clean(s);
    }

    private static String clean(String s) {
        boolean en = L.english();
        s = s.replace(":_input_key.forward:", "W").replace(":_input_key.back:", "S").replace(":_input_key.left:", "A").replace(":_input_key.right:", "D")
             .replace(":_input_key.jump:", en ? "Space" : "Espacio").replace(":_input_key.sneak:", en ? "Shift" : "Mayús")
             .replace(":_input_key.use:", en ? "Right click" : "Clic derecho").replace(":_input_key.attack:", en ? "Left click" : "Clic izquierdo")
             .replace(":_input_key.inventory:", "E").replace(":_input_key.drop:", "Q").replace(":_input_key.chat:", "T");
        return s.replaceAll(":[A-Za-z_.]+:", "").replace("\\n", "\n");
    }

    private JsonObject find(String t) {
        if (data == null) return null;
        for (JsonElement c : data.getAsJsonArray("categories"))
            for (JsonElement s : c.getAsJsonObject().getAsJsonArray("sections"))
                if (s.getAsJsonObject().get("topic").getAsString().equals(t)) return s.getAsJsonObject();
        return null;
    }

    private static String topicName(String t) { return text("howtoplay." + t); }

    @Override public boolean isPauseScreen() { return parent != null && parent.isPauseScreen(); }
    // Bedrock's entrance: slides in from the right, and back out to the right when it closes
    private static final long IN_MS = 300, OUT_MS = 220;
    private long openAt, closeAt;
    private boolean closing, gone;

    @Override public void onClose() {
        if (closing) return;
        if (!ZPrefs.invSlide) { minecraft.gui.setScreen(parent); return; }
        closing = true; closeAt = System.currentTimeMillis();
    }

    /** How far right the whole screen is drawn this frame (0 = in place). */
    private float slideX() {
        if (!ZPrefs.invSlide) return 0;
        long now = System.currentTimeMillis();
        if (openAt == 0) openAt = now;
        if (closing) {
            float p = Math.min(1f, (now - closeAt) / (float) OUT_MS);
            if (p >= 1f && !gone) {
                gone = true;
                try { minecraft.getClass().getMethod("execute", Runnable.class).invoke(minecraft, (Runnable) () -> minecraft.gui.setScreen(parent)); }
                catch (Throwable t) { minecraft.gui.setScreen(parent); }
            }
            return width * p * p * p;
        }
        float p = Math.min(1f, (now - openAt) / (float) IN_MS);
        return width * (float) Math.pow(1f - p, 3);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {}

    private float u() { return height / 270f; }
    private int X(float units) { return Math.round(units * u()); }

    private void text(GuiGraphicsExtractor g, String s, float x, float cy, int col) { ZText.draw(g, font, s, x, cy, u(), col, false, false); }

    private void hit(float x0, float y0, float x1, float y1, Runnable r) { boxes.add(new float[] { x0, y0, x1, y1 }); actions.add(r); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        float sx0 = slideX();
        g.pose().pushMatrix();
        g.pose().translate(sx0, 0f);
        try { draw(g, mouseX - sx0, mouseY); } finally { g.pose().popMatrix(); }
    }

    private void draw(GuiGraphicsExtractor g, double mouseX, double mouseY) {
        g.fill(0, 0, width, height, 0xFF313233);
        mx = mouseX; my = mouseY;
        boxes.clear(); actions.clear();
        float u = u(), W = width, H = height;
        float top = 22 * u;

        // ---- the topic list (left), scrolling under the bar ----
        float lx0 = 6 * u, lx1 = 137 * u, y = top + 8 * u - listScroll;
        float listStart = top + 8 * u;
        g.enableScissor(0, Math.round(top), Math.round(lx1 + 2 * u), height);
        float selY = -1;
        for (Row r : rows) {
            if (r.topic == null) {   // category label: white, on the dark background
                List<String> lines = ZText.wrap(font, text("howtoplay.category." + r.cat), lx1 - lx0, u);
                y += 4 * u;
                for (String l : lines) { text(g, l, lx0, y + 5 * u, 0xFFFFFFFF); y += 11 * u; }
                y += 4 * u;
                continue;
            }
            boolean sel = r.topic.equals(topic);
            float by0 = y, by1 = y + 27.5f * u;
            if (sel) selY = by0 + listScroll - listStart;
            boolean hov = mx >= lx0 && mx < lx1 && my >= Math.max(by0, top) && my < by1 && my >= top;
            g.fill(Math.round(lx0), Math.round(by0), Math.round(lx1), Math.round(by1), 0xFF131313);
            int face = sel ? 0xFF8B8B8B : hov ? 0xFFB1B2B5 : 0xFFC6C6C6;
            g.fill(Math.round(lx0 + u), Math.round(by0 + u), Math.round(lx1 - u), Math.round(by1 - u), sel ? 0xFFDFDFDF : 0xFF656465);
            g.fill(Math.round(lx0 + u), Math.round(by0 + u), Math.round(lx1 - u), Math.round(by1 - 2 * u), sel ? 0xFF5B5A5B : 0xFFF7F7F7);
            g.fill(Math.round(lx0 + u), Math.round(by0 + 2 * u), Math.round(lx1 - u), Math.round(by1 - 2 * u), face);
            List<String> lines = ZText.wrap(font, topicName(r.topic), lx1 - lx0 - 22 * u, u);
            float ty = (by0 + by1) / 2f - (lines.size() - 1) * 5 * u;
            for (String l : lines) { text(g, l, lx0 + 12.5f * u, ty, 0xFF4C4C4C); ty += 10 * u; }
            if (!sel) { final String t = r.topic; hit(lx0, Math.max(by0, top), lx1, by1, () -> { topic = t; textScroll = 0; }); }
            y += 30.5f * u;
        }
        g.disableScissor();
        listMax = Math.max(0, y + listScroll - H + 6 * u);
        if (scrollToTopic && selY >= 0) { listScroll = Math.max(0, Math.min(listMax, selY - (H - top) / 3f)); scrollToTopic = false; }
        // list scroll bar
        float sx = 139 * u;
        g.fill(Math.round(sx), Math.round(top + 2 * u), Math.round(sx + 2 * u), height - X(2), 0xFF434343);
        if (listMax > 0) {
            float track = H - top - 4 * u, thumb = Math.max(12 * u, track * track / (track + listMax)), ty = top + 2 * u + (track - thumb) * listScroll / listMax;
            g.fill(Math.round(sx - u), Math.round(ty), Math.round(sx + 3 * u), Math.round(ty + thumb), 0xFF030303);
            g.fill(Math.round(sx), Math.round(ty + u), Math.round(sx + 2 * u), Math.round(ty + thumb - u), 0xFF525153);
        }

        // ---- the topic's text (right) ----
        float cx0 = 152 * u, tx0 = cx0 + 8 * u, tx1 = W - 16 * u;
        g.fill(Math.round(cx0 - 2 * u), Math.round(top), Math.round(cx0), height, 0xFF131313);
        JsonObject sec = find(topic);
        float cy = top + 10 * u - textScroll;
        g.enableScissor(Math.round(cx0), Math.round(top), width, height);
        if (sec != null)
            for (JsonElement it : sec.getAsJsonArray("items")) {
                JsonArray a = it.getAsJsonArray();
                String kind = a.get(0).getAsString();
                if (kind.equals("pad")) { cy += (a.get(1).getAsInt() == 1 ? 6 : 12) * u; continue; }
                if (kind.equals("img")) continue;
                String s = text(a.get(1).isJsonNull() ? null : a.get(1).getAsString());
                if (s.isEmpty()) continue;
                if (kind.equals("h")) {   // header: a grey bar across the column
                    g.fill(Math.round(tx0), Math.round(cy), Math.round(tx1), Math.round(cy + 20 * u), 0xFF484848);
                    text(g, s, tx0 + 8 * u, cy + 10 * u, 0xFFE0E0E0);
                    cy += 26 * u;
                    continue;
                }
                for (String para : s.split("\n")) {
                    for (String l : ZText.wrap(font, para, tx1 - tx0 - 6 * u, u)) { text(g, l, tx0, cy + 7 * u, 0xFFFFFFFF); cy += 14 * u; }
                }
            }
        g.disableScissor();
        textMax = Math.max(0, cy + textScroll - H + 10 * u);
        float rx = W - 8 * u;
        if (textMax > 0) {
            float track = H - top - 4 * u, thumb = Math.max(12 * u, track * track / (track + textMax)), ty = top + 2 * u + (track - thumb) * textScroll / textMax;
            g.fill(Math.round(rx), Math.round(top + 2 * u), Math.round(rx + 2 * u), height - X(2), 0xFF434343);
            g.fill(Math.round(rx - u), Math.round(ty), Math.round(rx + 3 * u), Math.round(ty + thumb), 0xFF030303);
            g.fill(Math.round(rx), Math.round(ty + u), Math.round(rx + 2 * u), Math.round(ty + thumb - u), 0xFF525153);
        }

        // ---- top bar: back arrow and "Minecraft Encyclopedia: <topic>" ----
        g.fill(0, 0, width, Math.round(20 * u), 0xFFC6C6C6);
        g.fill(0, Math.round(20 * u), width, Math.round(21 * u), 0xFF58565A);
        g.fill(0, Math.round(21 * u), width, Math.round(22 * u), 0xFF060606);
        boolean bh = mx < 16 * u && my < 20 * u;
        if (bh) g.fill(0, 0, Math.round(16 * u), Math.round(20 * u), 0xFFB1B2B5);
        text(g, "<", 8.5f * u, 10.5f * u, 0xFF4C4C4C);
        hit(0, 0, 16 * u, 20 * u, this::onClose);
        String head = text("howtoplay.encyclopedia.title");
        if (head.isEmpty()) head = L.t("Minecraft Encyclopedia");
        String title = head + (topic == null ? "" : ": " + topicName(topic));
        text(g, title, 20 * u, 10.5f * u, 0xFF4C4C4C);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (closing || (ZPrefs.invSlide && System.currentTimeMillis() - openAt < IN_MS)) return true;
        for (int i = boxes.size() - 1; i >= 0; i--) {
            float[] b = boxes.get(i);
            if (e.x() >= b[0] && e.x() < b[2] && e.y() >= b[1] && e.y() < b[3]) { actions.get(i).run(); ZSound.click(); return true; }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        float step = 30 * u();
        if (x < 145 * u()) listScroll = Math.max(0, Math.min(listMax, listScroll - (float) v * step));
        else textScroll = Math.max(0, Math.min(textMax, textScroll - (float) v * step));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == ZKeys.ESC || ZKeys.bound("keyInventory", e)) { onClose(); return true; }
        if (closing) return true;
        return super.keyPressed(e);
    }
}
