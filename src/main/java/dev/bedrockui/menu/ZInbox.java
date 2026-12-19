package dev.bedrockui.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.lang.reflect.Constructor;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZInbox extends Screen {
   private final Screen parent;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private int tabSel;
   private ZInbox.Msg open;
   private float scroll;
   private float maxScroll;
   private static volatile List<ZInbox.Msg> news;
   private static volatile boolean loading;
   private static long loadedAt;
   private static final Set<String> READ = new HashSet<>();
   private static final Set<String> DELETED = new HashSet<>();
   private static boolean stateLoaded;
   private static final int EDGE = -14803425;
   private static final int PANEL = -13553101;
   private static final int ROW = -12039862;
   private static final int ROW_HI = -10855588;
   private static final int ROW_LO = -13421515;
   private static final int GREY = -5131595;
   private static final int SALMON = -33410;
   private static final int BLUE = -6834693;

   public ZInbox(Screen parent) {
        super(Component.literal(L.t("Inbox")));
        this.parent = parent;
        load();
    }

   public static void open(Screen parent) {
        net.minecraft.client.Minecraft.getInstance().gui.setScreen(new ZInbox(parent));
    }

   @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ZPlay.clearLwpDirt();
      boolean flag = false;

      try {
         if (this.parent != null) {
            this.parent.extractBackground(var1, -1, -1, var4);
            flag = true;
         }
      } catch (Throwable throwable) {
      }

      if (!flag && !NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }

      var1.fill(0, 0, this.width, this.height, Integer.MIN_VALUE);
   }

   private void close() {
        ZSound.click();
        if (open != null) { open = null; return; }
        minecraft.gui.setScreen(parent);
    }

   @Override public void onClose() { close(); }

   /** Mojang's news feed (launchercontent.mojang.com), read in the background, at most every 10 minutes. */
    static void load() {
        loadState();
        if (loading || (news != null && System.currentTimeMillis() - loadedAt < 600_000L)) return;
        loading = true;
        Thread t = new Thread(() -> {
            try {
                java.net.http.HttpClient http = java.net.http.HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(10)).build();
                String body = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://launchercontent.mojang.com/v2/news.json"))
                    .timeout(java.time.Duration.ofSeconds(15)).build(), java.net.http.HttpResponse.BodyHandlers.ofString()).body();
                JsonArray arr = JsonParser.parseString(body).getAsJsonObject().getAsJsonArray("entries");
                List<Msg> out = new ArrayList<>();
                for (JsonElement el : arr) {
                    JsonObject o = el.getAsJsonObject();
                    String img = "";
                    for (String k : new String[] { "playPageImage", "newsPageImage" })
                        if (img.isEmpty() && o.has(k) && o.get(k).isJsonObject() && o.getAsJsonObject(k).has("url"))
                            img = "https://launchercontent.mojang.com" + o.getAsJsonObject(k).get("url").getAsString();
                    out.add(new Msg(s(o, "id"), s(o, "title"), s(o, "date"), s(o, "text"), img, s(o, "readMoreLink")));
                    if (out.size() >= 40) break;
                }
                news = out;
                loadedAt = System.currentTimeMillis();
            } catch (Throwable e) {
                System.out.println("[Orevista/Inbox] news " + e);
                if (news == null) news = List.of();
            } finally { loading = false; }
        }, "Orevista inbox");
        t.setDaemon(true);
        t.start();
    }

   private static String s(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : ""; }

   private static java.io.File stateFile() { return new java.io.File("config/orevista/inbox.json"); }

   private static synchronized void loadState() {
        if (stateLoaded) return;
        stateLoaded = true;
        try {
            java.io.File f = stateFile();
            if (!f.isFile()) return;
            JsonObject o = JsonParser.parseString(java.nio.file.Files.readString(f.toPath())).getAsJsonObject();
            if (o.has("read")) for (JsonElement e : o.getAsJsonArray("read")) READ.add(e.getAsString());
            if (o.has("deleted")) for (JsonElement e : o.getAsJsonArray("deleted")) DELETED.add(e.getAsString());
        } catch (Throwable t) { System.out.println("[Orevista/Inbox] state " + t); }
    }

   private static synchronized void saveState() {
      try {
         JsonObject jsonobject = new JsonObject();
         JsonArray jsonarray = new JsonArray();
         JsonArray jsonarray1 = new JsonArray();
         READ.forEach(jsonarray::add);
         DELETED.forEach(jsonarray1::add);
         jsonobject.add("read", jsonarray);
         jsonobject.add("deleted", jsonarray1);
         File file1 = stateFile();
         file1.getParentFile().mkdirs();
         Files.writeString(file1.toPath(), jsonobject.toString());
      } catch (Throwable throwable) {
         System.out.println("[Orevista/Inbox] save " + throwable);
      }
   }

   private static List<Msg> visible() {
        List<Msg> n = news, out = new ArrayList<>();
        if (n != null) for (Msg m : n) if (!DELETED.contains(m.id())) out.add(m);
        return out;
    }

   /** Unread messages (the main menu shows the letter with a red dot while there are some). */
    static int unread() {
        load();
        int c = 0;
        for (Msg m : visible()) if (!READ.contains(m.id())) c++;
        return c;
    }

   private static boolean recent(Msg m) {
        try { return java.time.LocalDate.parse(m.date()).isAfter(java.time.LocalDate.now().minusDays(7)); }
        catch (Throwable t) { return false; }
    }

   private static String shownDate(String iso) {
        try { return java.time.LocalDate.parse(iso).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")); }
        catch (Throwable t) { return iso; }
    }

   private void openLink(String url) {
        if (url == null || url.isEmpty()) return;
        try { Class.forName("net.minecraft.client.gui.screens.ConfirmLinkScreen").getMethod("confirmLinkNow", Screen.class, java.net.URI.class).invoke(null, this, java.net.URI.create(url)); }
        catch (Throwable t) { System.out.println("[Orevista/Inbox] link " + t); }
    }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        super.extractRenderState(g, mouseX, mouseY, pt);
        b.begin(width, height, font, mouseX, mouseY);
        if (open != null) details(g, open);
        else {
            tabs(g);
            switch (tabSel) {
                case 0 -> list(g);
                case 1 -> promo(g, L.t("Minecraft Realms subscription available now!"), "Inbox_NoRealmsNews",
                    L.t("Minecraft Realms is an easy and safe way to play with your friends. Get a personal server, play in shared worlds across devices, and enhance your game with curated content."),
                    L.t("Learn More"), () -> realms());
                case 2 -> promo(g, L.t("No new invites"), "Inbox_NoInvites",
                    L.t("This is where your invites will show up when someone invites you to a Realm."), null, null);
                case 3 -> promo(g, L.t("No Marketplace Pass messages"), "Inbox_NoMarketplacePass",
                    L.t("Marketplace Pass news will show up here."), null, null);
                default -> feedback(g);
            }
        }
        b.topBar(g, open != null ? L.t("DETAILS") : L.t("INBOX"), this::close, false);
        if (open == null) {
            // Bedrock's settings icon at the top right (here: Orevista's settings, where the bell is switched)
            int sx0 = b.X(458), sx1 = width, sy1 = b.Y(21);
            if (b.over(sx0, 0, sx1, sy1)) g.fill(sx0, 0, sx1, sy1, 0xFFD0D1D4);
            int is = b.Y(10);
            ZFriends.icon(g, "Settings-", (sx0 + sx1) / 2 - is / 2, b.Y(11) - is / 2, is, is);
            b.hit(sx0, 0, sx1, sy1, () -> ZOrevista.open(this));
        }
        nav.draw(g, b.boxes, Math.max(1, height / 270));
    }

   /** Raised dark box with Bedrock's 1-unit black edge, light top line and dark bottom line. */
    private void card(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean hov) {
        g.fill(x0, y0, x1, y1, EDGE);
        int e = Math.max(1, b.Y(1));
        g.fill(x0 + e, y0 + e, x1 - e, y1 - e, hov ? 0xFF5A5B5C : ROW);
        g.fill(x0 + e, y0 + e, x1 - e, y0 + 2 * e, hov ? 0xFF6D6E6F : ROW_HI);
        g.fill(x0 + e, y1 - 2 * e, x1 - e, y1 - e, ROW_LO);
    }

   private void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, EDGE);
        int e = Math.max(1, b.Y(1));
        g.fill(x0 + e, y0 + e, x1 - e, y1 - e, PANEL);
    }

   private void badge(GuiGraphicsExtractor g, int n, float right, float cy) {
        if (n <= 0) return;
        String s = String.valueOf(n);
        float ts = b.txt(), tw = font.width(s) * ZText.crisp(ts);
        int w = Math.max(b.X(10), Math.round(tw + b.X(4))), h = b.Y(10);
        int x1 = Math.round(right), x0 = x1 - w, y0 = Math.round(cy - h / 2f);
        g.fill(x0, y0, x1, y0 + h, SALMON);
        ZText.draw(g, font, s, (x0 + x1) / 2f, cy, ts, EDGE, true, false);
    }

   private void tabs(GuiGraphicsExtractor var1) {
      int i = this.b.X(5.5F);
      int j = this.b.X(120.5F);
      int k = this.b.Y(28.4F);
      int l = this.b.Y(165.5F);
      this.panel(var1, i, k, j, l);
      String[] astring = new String[]{L.t("News"), "Realms", L.t("Invites"), "Marketplace Pass", L.t("Feedback")};
      String[] astring1 = new String[]{"News-", "Realms-c", "Invites-", "MarketplacePass-", "Feedback-"};
      int[] aint = new int[]{unread(), 0, 0, 0, 0};
      float f = this.b.txt();

      for (int i1 = 0; i1 < 5; i1++) {
         int j1 = this.b.Y(37.6F + i1 * 24);
         int k1 = this.b.Y(61.6F + i1 * 24);
         boolean flag = this.tabSel == i1;
         boolean flag1 = this.b.over(i, j1, j, k1);
         if (flag || flag1) {
            int l1 = Math.max(1, this.b.Y(1.0F));
            TogHover.inboxRow(var1, i + l1, j1, j - l1, k1, flag ? -12039862 : -12763585);
            if (flag) {
               var1.fill(i + l1, j1, j - l1, j1 + l1, -10855588);
               var1.fill(i + l1, k1 - l1, j - l1, k1, -10855588);
            }
         }

         float f2 = (j1 + k1) / 2.0F;
         int i2 = this.b.Y(12.0F);
         TogHover.inboxIcon(var1, astring1[i1], this.b.X(14.2F), Math.round(f2 - i2 / 2.0F), i2, i2);
         List list = ZText.wrap(this.font, astring[i1], this.b.X(aint[i1] > 0 ? 66.0F : 84.0F), ZText.crisp(f));
         float f1 = this.b.Y(10.0F);

         for (int j2 = 0; j2 < list.size() && j2 < 2; j2++) {
            ZText.draw(var1, this.font, (String)list.get(j2), this.b.X(30.0F), f2 - (Math.min(2, list.size()) - 1) * f1 / 2.0F + j2 * f1, f, -1, false, false);
         }

         this.badge(var1, aint[i1], this.b.X(112.0F), f2);
         int k2 = i1;
         this.b.hit(i, j1, j, k1, () -> {
            this.tabSel = k2;
            this.scroll = 0.0F;
         });
      }
   }

   private void list(GuiGraphicsExtractor g) {
        List<Msg> all = visible();
        int x0 = b.X(124), x1 = b.X(467), top = b.Y(28.4f), bottom = height;
        if (all.isEmpty()) {
            promo(g, loading || news == null ? L.t("Loading...") : L.t("No new news"), "Inbox_NoNews",
                loading || news == null ? "" : L.t("Minecraft news will show up here."), null, null);
            return;
        }
        List<Msg> rec = new ArrayList<>(), hist = new ArrayList<>();
        for (Msg m : all) (recent(m) ? rec : hist).add(m);
        g.enableScissor(x0, top, b.X(476), bottom);
        b.clipTop = top; b.clipBottom = bottom;
        float y = top + b.Y(9) - scroll;
        if (!rec.isEmpty()) y = section(g, y, L.t("Recent"), rec, x0, x1) + b.Y(22);
        if (!hist.isEmpty()) y = section(g, y, L.t("History"), hist, x0, x1);
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        float content = y + scroll - top + b.Y(6);
        maxScroll = Math.max(0, content - (bottom - top));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        if (maxScroll > 0) b.scrollbar(g, b.X(469), top + b.Y(2), b.X(474), bottom - b.Y(3), scroll, maxScroll, bottom - top, content, false);
    }

   /** "Recent" / "History": a small dark tab with the label, a dark strip, then the message rows. */
    private float section(GuiGraphicsExtractor g, float y, String label, List<Msg> msgs, int x0, int x1) {
        float ts = b.txt();
        int ty0 = Math.round(y), ty1 = ty0 + b.Y(10), tw = Math.round(font.width(label) * ZText.crisp(ts) + b.X(8));
        g.fill(x0, ty0, x0 + tw, ty1 + b.Y(1), EDGE);
        g.fill(x0 + b.X(1), ty0 + b.Y(1), x0 + tw - b.X(1), ty1 + b.Y(1), PANEL);
        ZText.draw(g, font, label, x0 + b.X(4), (ty0 + ty1) / 2f + b.Y(0.5f), ts, 0xFFFFFFFF, false, false);
        g.fill(x0, ty1, x1, ty1 + b.Y(3), EDGE);
        g.fill(x0 + b.X(1), ty1 + b.Y(1), x1 - b.X(1), ty1 + b.Y(3), PANEL);
        float ry = ty1 + b.Y(3.5f);
        for (Msg m : msgs) { row(g, m, Math.round(ry), x0, x1); ry += b.Y(35); }
        return ry;
    }

   private void row(GuiGraphicsExtractor g, Msg m, int y0, int x0, int x1) {
        int y1 = y0 + b.Y(33.6f), dx0 = b.X(432);
        if (y1 < b.Y(24) || y0 > height) return;
        boolean hov = b.over(x0, y0, dx0, y1);
        card(g, x0, y0, dx0, y1, hov);
        boolean unread = !READ.contains(m.id());
        float ts = b.txt(), cy = (y0 + y1) / 2f;
        if (unread) { int d = b.Y(4); g.fill(b.X(132), Math.round(cy - d / 2f), b.X(132) + d, Math.round(cy - d / 2f) + d, SALMON); }
        float tx = unread ? b.X(141.8f) : b.X(132);
        String date = shownDate(m.date());
        float dw = font.width(date) * ZText.crisp(ts);
        ZText.fit(g, font, m.title(), tx, y0 + b.Y(12.5f), b.X(426) - dw - b.X(8) - tx, ts, 0xFFFFFFFF, false, false);
        ZText.draw(g, font, "Minecraft", tx, y0 + b.Y(22.5f), ts, GREY, false, false);
        ZText.draw(g, font, date, b.X(426) - dw, cy, ts, GREY, false, false);
        b.hit(x0, y0, dx0, y1, () -> { READ.add(m.id()); saveState(); open = m; });
        // Delete
        boolean dh = b.over(dx0, y0, x1, y1);
        card(g, dx0, y0, x1, y1, dh);
        int is = b.Y(11);
        ZFriends.icon(g, "Trash-Can-", (dx0 + x1) / 2 - is / 2, y0 + b.Y(6.5f), is, is);
        ZText.draw(g, font, L.t("Delete"), (dx0 + x1) / 2f, y0 + b.Y(24.5f), ZText.crisp(0.6f * b.uy()), 0xFFFFFFFF, true, false);
        b.hit(dx0, y0, x1, y1, () -> { DELETED.add(m.id()); READ.add(m.id()); saveState(); });
    }

   /** One message card: a picture on top, an optional line of text, an optional button (Realms, Invites...). */
    private void promo(GuiGraphicsExtractor g, String title, String art, String text, String button, Runnable action) {
        int x0 = b.X(124), x1 = b.X(475), y0 = b.Y(28.4f);
        float ts = b.txt();
        List<String> lines = text == null || text.isEmpty() ? List.of() : ZText.wrap(font, text, b.X(330), ZText.crisp(ts));
        float y1f = b.Y(108) + lines.size() * b.Y(10) + (button != null ? b.Y(32) : 0) + b.Y(4);
        int y1 = Math.round(y1f);
        panel(g, x0, y0, x1, y1);
        float cx = (x0 + x1) / 2f;
        ZText.draw(g, font, title, cx, b.Y(42), ts, 0xFFFFFFFF, true, false);
        int aw = b.X(112), ah = Math.round(aw * 48f / 128f);
        ZFriends.icon(g, art + "-", Math.round(cx - aw / 2f), b.Y(57), aw, ah);
        for (int i = 0; i < lines.size(); i++) ZText.draw(g, font, lines.get(i), cx, b.Y(116) + i * b.Y(10), ts, 0xFFB1B2B5, true, false);
        if (button != null) {
            int by0 = Math.round(b.Y(116) + lines.size() * b.Y(10) - b.Y(2)), by1 = by0 + b.Y(23);
            b.button(g, b.X(220), by0, b.X(378), by1, button, null, ZB.PURPLE, false, action);
        }
    }

   private void feedback(GuiGraphicsExtractor g) {
        int y0 = b.Y(28.4f), y1 = b.Y(51);
        b.button(g, b.X(124), y0, b.X(297), y1, "     " + L.t("Errors"), null, ZB.LIGHT, false, () -> openLink("https://bugs.mojang.com"));
        b.button(g, b.X(302), y0, b.X(475), y1, "     " + L.t("Ideas"), null, ZB.LIGHT, false, () -> openLink("https://feedback.minecraft.net"));
        // the external-link icon before each label
        float ts = b.txt();
        int is = b.Y(11);
        for (String[] s : new String[][] { { "124", "297", L.t("Errors") }, { "302", "475", L.t("Ideas") } }) {
            float bx0 = b.X(Float.parseFloat(s[0])), bx1 = b.X(Float.parseFloat(s[1]));
            float tw = font.width("     " + s[2]) * ZText.crisp(ts);
            float sx = (bx0 + bx1) / 2f - tw / 2f;
            ZFriends.icon(g, "External-Link-", Math.round(sx), Math.round(b.midY(y0, y1) - is / 2f), is, is);
        }
        int py0 = b.Y(56.5f);
        int x0 = b.X(124), x1 = b.X(475);
        panel(g, x0, py0, x1, py0 + b.Y(96));
        float cx = (x0 + x1) / 2f;
        ZText.draw(g, font, L.t("No surveys right now"), cx, py0 + b.Y(14), ts, 0xFFFFFFFF, true, false);
        int aw = b.X(112), ah = Math.round(aw * 48f / 128f);
        ZFriends.icon(g, "Inbox_NoFeedback-", Math.round(cx - aw / 2f), py0 + b.Y(28), aw, ah);
        ZText.draw(g, font, L.t("Report bugs and ideas with the buttons above."), cx, py0 + b.Y(84), ts, 0xFFB1B2B5, true, false);
    }

   /** DETAILS: picture, title, "From Minecraft", date and the green button on the left; the text on the right. */
    private void details(GuiGraphicsExtractor g, Msg m) {
        int lx1 = b.X(180), top = b.Y(24);
        g.fill(0, top, lx1, height, PANEL);
        g.fill(lx1, top, lx1 + b.X(1), height, EDGE);
        g.fill(lx1 + b.X(1), top, width, height, ROW);
        int ix0 = b.X(8), ix1 = b.X(170.5f), iy0 = b.Y(32), iy1 = b.Y(125.5f);
        g.fill(ix0 - b.X(0.7f), iy0 - b.Y(0.7f), ix1 + b.X(0.7f), iy1 + b.Y(0.7f), 0xFF000000);
        g.fill(ix0, iy0, ix1, iy1, 0xFF101010);
        ZFriends.avatarRect(g, m.image(), ix0, iy0, ix1 - ix0, iy1 - iy0);
        float ts = b.txt();
        ZText.fit(g, font, m.title(), ix0, b.Y(135), ix1 - ix0, ts, 0xFFFFFFFF, false, false);
        ZText.draw(g, font, L.t("From Minecraft"), ix0, b.Y(144.5f), ts, GREY, false, false);
        ZText.draw(g, font, shownDate(m.date()), ix0, b.Y(154.5f), ts, GREY, false, false);
        if (!m.link().isEmpty())
            b.button(g, ix0, b.Y(164), ix1, b.Y(187.5f), L.t("Read more"), null, ZB.GREEN, false, () -> openLink(m.link()));
        float bs = b.big();
        List<String> lines = ZText.wrap(font, m.text().replace("\r", ""), width - b.X(188) - b.X(8), ZText.crisp(bs));
        for (int i = 0; i < lines.size(); i++) ZText.draw(g, font, lines.get(i), b.X(188), b.Y(35) + i * b.Y(10), bs, 0xFFFFFFFF, false, false);
    }

   private void realms() {
        try {
            Class<?> c = Class.forName("com.mojang.realmsclient.RealmsMainScreen");
            for (java.lang.reflect.Constructor<?> k : c.getConstructors())
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isInstance(this)) { minecraft.gui.setScreen((Screen) k.newInstance(this)); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Inbox] realms " + t); }
    }

   // ================= input =================

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { b.click(e.x(), e.y()); return true; }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(18)));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { close(); return true; }
        return true;
    }

   record Msg(String id, String title, String date, String text, String image, String link) {
   }
}
