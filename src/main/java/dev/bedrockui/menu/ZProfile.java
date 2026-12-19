package dev.bedrockui.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.awt.Desktop;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZProfile extends Screen {
   private final Screen parent;
   private final XboxLive.Person other;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();
   private boolean stats;
   private boolean menu;
   private boolean confirmBlock;
   private float scroll;
   private float maxScroll;
   private String note = "";
   private long noteAt;
   private static final File SHOTS = new File("screenshots");
   private static final File PREF = new File("config", "orevista_profile.txt");
   private static final Map<String, Object> picCache = new ConcurrentHashMap<>();

   public ZProfile(Screen parent, XboxLive.Person other) {
        super(Component.literal(L.t("Profile")));
        this.parent = parent;
        this.other = other;
        XboxLive.wake();   // saved session: connect right away, no need to open Social first
        if (other != null) XboxLive.refreshPerson(other);
        else loadStats();
    }

   private boolean self() { return other == null; }

   private String xuid() { return self() ? XboxLive.myXuid : other.xuid; }

   @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ZPlay.clearLwpDirt();
      Screen screen = this.parent;
      boolean flag = false;

      try {
         if (screen != null) {
            screen.extractBackground(var1, -1, -1, var4);
            flag = true;
         }
      } catch (Throwable throwable) {
      }

      if (!flag && !NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }

      var1.fill(0, 0, this.width, this.height, Integer.MIN_VALUE);
   }

   private void close() { ZSound.click(); minecraft.gui.setScreen(parent); }

   @Override public void onClose() { close(); }

   private void toast(String s) { note = s; noteAt = System.currentTimeMillis(); }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      super.extractRenderState(var1, var2, var3, var4);
      boolean flag = this.menu || this.confirmBlock;
      String s = XboxLive.takeFriendError();
      if (s != null) {
         this.toast(s);
      }

      this.b.begin(this.width, this.height, this.font, flag ? -1 : var2, flag ? -1 : var3);
      float f1 = this.b.txt();
      XboxLive.ProfileData xboxlive$profiledata = XboxLive.state == XboxLive.State.READY && !this.xuid().isEmpty() ? XboxLive.profile(this.xuid()) : null;
      int i = this.b.X(10.9F);
      int j = this.b.X(160.2F);
      int k = this.b.Y(28.4F);
      int l = this.b.Y(178.0F);
      var1.fill(i, k, j, l, -14803425);
      var1.fill(i + this.b.X(0.7F), k + this.b.Y(0.7F), j - this.b.X(0.7F), l - this.b.Y(0.7F), -13553101);
      int i1 = this.b.X(11.5F);
      int j1 = this.b.X(159.6F);
      int k1 = this.b.Y(29.0F);
      int l1 = this.b.Y(112.8F);
      ZFriends.Tex zfriends$tex = this.picture();
      if (zfriends$tex != null) {
         ZPlay.drawCover(var1, zfriends$tex.id(), i1, k1, j1 - i1, l1 - k1, zfriends$tex.w(), zfriends$tex.h());
      } else {
         var1.fill(i1, k1, j1, l1, -12039862);
      }

      if (this.self()) {
         int i2 = this.b.X(17.5F);
         int j2 = this.b.X(38.6F);
         int k2 = this.b.Y(35.3F);
         int l2 = this.b.Y(56.4F);
         this.b.elevated(var1, i2, k2, j2, l2, 5, this.b.over(i2, k2, j2, l2));
         int i3 = this.b.Y(11.0F);
         if (!ZFriends.icon(var1, "edit-image@0.5x.icon", (i2 + j2) / 2 - i3 / 2, (k2 + l2 - this.b.Y(2.0F)) / 2 - i3 / 2, i3, i3)) {
            ZText.draw(var1, this.font, "✎", (i2 + j2) / 2.0F, (k2 + l2) / 2.0F, f1, -1, true, false);
         }

         this.b.hit(i2, k2, j2, l2, () -> this.minecraft.gui.setScreen(new ZShots(this, 1)));
      } else {
         int i7 = j1 - this.b.X(0.5F);
         int k7 = k1 + this.b.Y(0.7F);
         if (xboxlive$profiledata != null && xboxlive$profiledata.blocked) {
            i7 = this.badge(var1, L.t("Locked"), -1021334, i7, k7);
         }

         if (XboxLive.muted.contains(this.other.xuid)) {
            this.badge(var1, L.t("Muted"), -532406, i7, k7);
         }
      }

      int j7 = this.b.Y(25.0F);
      int l7 = this.b.X(17.1F);
      int i8 = this.b.Y(118.0F);
      var1.fill(l7 - this.b.X(0.7F), i8 - this.b.Y(0.7F), l7 + j7 + this.b.X(0.7F), i8 + j7 + this.b.Y(0.7F), -14803425);
      if (this.self()) {
         ZFriends.selfFace(var1, l7, i8, j7);
      } else if (!ZFriends.avatar(var1, this.other.pic, l7, i8, j7)) {
         ZFriends.greyHead(var1, l7, i8, j7);
      }

      boolean flag1 = this.self() || this.other.online;
      if (flag1) {
         int j8 = this.b.Y(5.6F);
         int j3 = l7 + j7 - j8 + this.b.X(1.5F);
         int k3 = i8 - this.b.Y(1.3F);
         var1.fill(j3, k3, j3 + j8, k3 + j8, -1);
         var1.fill(
            j3 + this.b.X(0.7F), k3 + this.b.Y(0.7F), j3 + j8 - this.b.X(0.7F), k3 + j8 - this.b.Y(0.7F), ZGroup.active && this.self() ? -13734939 : -9714097
         );
      }

      String s1 = this.self() ? XboxLive.myGamertag : this.other.gamertag;
      String s2 = this.self() ? L.t("Playing Minecraft") : this.other.presenceText;
      ZText.fit(var1, this.font, s1, this.b.X(47.1F), this.b.Y(125.6F), j - this.b.X(52.0F), this.b.big(), -1, false, false);
      ZText.fit(var1, this.font, s2, this.b.X(47.1F), this.b.Y(136.2F), j - this.b.X(52.0F), f1, -3092012, false, false);
      int k8 = this.b.Y(148.0F);
      int l3 = this.b.Y(170.8F);
      int i4 = this.b.X(17.5F);
      int j4 = this.b.X(125.3F);
      if (this.self()) {
         this.iconButton(var1, i4, k8, j4, l3, L.t("Dressing Room"), "hanger@0.5x.icon", 0, this::wardrobe);
      } else if (this.other.following) {
         this.iconButton(var1, i4, k8, j4, l3, this.other.friend() ? L.t("Remove Friend") : L.t("Cancel Request"), null, 4, () -> {
            boolean flag2 = this.other.friend();
            XboxLive.setFriend(this.other, false);
            this.other.following = false;
            this.toast(flag2 ? L.t("You removed ") + this.other.gamertag : L.t("Request canceled"));
         });
      } else {
         this.iconButton(var1, i4, k8, j4, l3, L.t("Add Friend"), "IconAddPlayerWhite", 2, () -> {
            XboxLive.setFriend(this.other, true);
            this.other.following = true;
            this.toast(L.t("Request sent to ") + this.other.gamertag);
         });
      }

      int k4 = this.b.X(130.6F);
      int l4 = this.b.X(153.3F);
      this.b.elevated(var1, k4, k8, l4, l3, 0, this.b.over(k4, k8, l4, l3));
      int i5 = (k4 + l4) / 2;
      int j5 = Math.round(this.b.midY(k8, l3));
      int k5 = Math.max(2, this.b.Y(1.4F));

      for (int l5 = -1; l5 <= 1; l5++) {
         var1.fill(i5 - k5 / 2, j5 + l5 * k5 * 2 - k5 / 2, i5 - k5 / 2 + k5, j5 + l5 * k5 * 2 - k5 / 2 + k5, -14803425);
      }

      this.b.hit(k4, k8, l4, l3, () -> this.menu = true);
      if (this.self() || this.other.friend() && xboxlive$profiledata != null && !xboxlive$profiledata.denied && xboxlive$profiledata.loaded) {
         int l8 = this.b.X(165.8F);
         int i6 = this.b.X(316.8F);
         int j6 = this.b.X(469.5F);
         this.tab(var1, l8, i6, L.t("Overview"), !this.stats, () -> {
            this.stats = false;
            this.scroll = 0.0F;
         });
         this.tab(var1, i6 + this.b.X(0.5F), j6, L.t("Stats"), this.stats, () -> {
            this.stats = true;
            this.scroll = 0.0F;
         });
         this.b.keycap(var1, this.b.X(160.9F), this.b.Y(35.5F), this.b.X(170.8F), this.b.Y(45.0F), false);
         this.b.keycap(var1, this.b.X(465.4F), this.b.Y(35.5F), this.b.X(475.3F), this.b.Y(45.0F), true);
         int k6 = this.b.Y(56.7F);
         int l6 = this.height;
         var1.enableScissor(this.b.X(165.0F), k6, this.b.X(476.0F), l6);
         this.b.clipTop = k6;
         this.b.clipBottom = l6;
         float f = this.stats ? this.drawStats(var1, k6 - Math.round(this.scroll)) : this.drawSummary(var1, k6 - Math.round(this.scroll), xboxlive$profiledata);
         this.b.clipTop = -1;
         this.b.clipBottom = Integer.MAX_VALUE;
         var1.disableScissor();
         this.maxScroll = Math.max(0.0F, f - (l6 - k6) + this.b.Y(6.0F));
         this.scroll = Math.max(0.0F, Math.min(this.scroll, this.maxScroll));
         if (this.maxScroll > 0.0F) {
            this.b.scrollbar(var1, this.b.X(465.0F), k6, this.b.X(469.0F), l6 - this.b.Y(3.0F), this.scroll, this.maxScroll, l6 - k6, f, false);
         }
      } else {
         this.drawPermission(var1, xboxlive$profiledata, this.other.friend());
      }

      this.b.topBar(var1, this.self() ? L.t("YOUR PROFILE") : L.f("%s'S PROFILE", this.other.gamertag.toUpperCase()), this::close, true);
      if (this.menu) {
         this.drawMenu(var1, var2, var3);
      } else if (this.confirmBlock) {
         this.drawConfirmBlock(var1, var2, var3, xboxlive$profiledata);
      } else {
         this.nav.draw(var1, this.b.boxes, Math.max(1, this.height / 270));
      }

      if (!this.note.isEmpty() && System.currentTimeMillis() - this.noteAt < 3000L) {
         int i9 = Math.round(this.font.width(this.note) * ZText.crisp(f1)) + this.b.X(10.0F);
         int j9 = this.width / 2 - i9 / 2;
         int k9 = this.b.Y(244.0F);
         int l9 = this.b.Y(255.5F);
         var1.fill(j9, k9, j9 + i9, l9, -266066650);
         ZText.draw(var1, this.font, this.note, this.width / 2.0F, (k9 + l9) / 2.0F + 0.5F, f1, -1, true, false);
      }
   }

   /** Small coloured label at the top-right of the picture (Bloqueado / Silenciado); returns its left edge. */
    private int badge(GuiGraphicsExtractor g, String t, int col, int x1, int y0) {
        float ts = b.txt();
        int tw = Math.round(font.width(t) * ZText.crisp(ts)) + b.X(5);
        g.fill(x1 - tw, y0, x1, y0 + b.Y(10), col);
        ZText.draw(g, font, t, x1 - tw / 2f, y0 + b.Y(5) + 0.5f, ts, 0xFF1E1E1F, true, false);
        return x1 - tw - b.X(1);
    }

   private void iconButton(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, String label, String icon, int kind, Runnable r) {
        b.elevated(g, x0, y0, x1, y1, kind, b.over(x0, y0, x1, y1));
        float ts = b.txt(), isz = b.Y(11), gap = b.X(3);
        int col = kind == ZB.LIGHT ? 0xFF1E1E1F : 0xFFFFFFFF;
        String shown = label;
        float maxTw = x1 - x0 - isz - gap - b.X(6);
        // never cut short words: shrink the text first, cut only if it still does not fit
        while (font.width(shown) * ZText.crisp(ts) > maxTw && ts > b.txt() * 0.7f) ts -= 0.05f;
        while (font.width(shown) * ZText.crisp(ts) > maxTw && shown.length() > 3) shown = shown.substring(0, shown.length() - 2) + "…";
        float tw = font.width(shown) * ZText.crisp(ts), sx = (x0 + x1) / 2f - (isz + gap + tw) / 2f, my = b.midY(y0, y1);
        if (kind == ZB.RED) ZFriends.drawCross(g, Math.round(sx + isz / 2), Math.round(my), Math.round(isz * 0.75f));
        else if (icon == null || !ZFriends.icon(g, icon, Math.round(sx), Math.round(my - isz / 2), Math.round(isz), Math.round(isz))) sx -= (isz + gap) / 2;
        ZText.draw(g, font, shown, sx + isz + gap, my, ts, col, false, false);
        b.hit(x0, y0, x1, y1, r);
    }

   private void tab(GuiGraphicsExtractor g, int x0, int x1, String label, boolean sel, Runnable r) {
        int bx = Math.max(1, b.X(1)), bb = Math.max(1, b.Y(1));
        int y0 = b.Y(sel ? 30.5f : 29), y1 = b.Y(51);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        if (sel) g.fill(x0 + bx, y0 + bb, x1 - bx, y1 - bb, 0xFF313233);
        else {
            boolean hov = b.over(x0, y0, x1, y1);
            int sh0 = y1 - b.Y(2.5f);
            g.fill(x0 + bx, sh0, x1 - bx, y1 - bb, 0xFF313233);
            g.fill(x0 + bx, y0 + bb, x1 - bx, sh0, hov ? 0xFF5A5B5C : 0xFF48494A);
            g.fill(x0 + bx, y0 + bb, x1 - bx, y0 + 2 * bb, 0xFF6D6D6E);
        }
        float cy = sel ? b.Y(41.2f) : b.Y(39.4f);
        ZText.draw(g, font, label, (x0 + x1) / 2f, cy, b.txt(), 0xFFFFFFFF, true, false);
        if (sel) { int cx = (x0 + x1) / 2, uw = b.X(24); g.fill(cx - uw / 2, b.Y(48.5f), cx + uw / 2, b.Y(49.5f), 0xFFFFFFFF); }
        else b.hit(x0, y0, x1, y1, r);
    }

   /** Generic info row: icon, small grey label, value; optional right-aligned text. */
    private int infoRow(GuiGraphicsExtractor g, int y, int x1, String icon, String label, String value, String right, Runnable click) {
        int x0 = b.X(165.8f), y1 = y + b.Y(34.3f);
        b.elevated(g, x0, y, x1, y1, ZB.DARK, click != null && b.over(x0, y, x1, y1) && y < b.clipBottom);
        int is = b.Y(12);
        if (!ZFriends.icon(g, icon, b.X(170), y + b.Y(11), is, is)) g.fill(b.X(170), y + b.Y(11), b.X(170) + is, y + b.Y(11) + is, 0xFF8B8B8D);
        ZText.draw(g, font, label, b.X(185.6f), y + b.Y(12.2f), ZText.crisp(0.72f * b.uy()), 0xFFB1B2B5, false, false);
        ZText.draw(g, font, value, b.X(185.6f), y + b.Y(22.1f), b.txt(), 0xFFFFFFFF, false, true);
        if (right != null) {
            float ts = b.txt(), tw = font.width(right) * ZText.crisp(ts);
            ZText.draw(g, font, right, x1 - b.X(6) - tw, y + b.Y(17), ts, 0xFFD0D1D4, false, false);
            int gs = b.Y(7);
            ZFriends.icon(g, "gamerscore_icon", Math.round(x1 - b.X(9) - tw - gs), y + b.Y(17) - gs / 2, gs, gs);
        }
        if (click != null) b.hit(x0, y, x1, y1, click);
        return y1 + b.Y(1.2f);
    }

   private float drawSummary(GuiGraphicsExtractor g, int y0, XboxLive.ProfileData pd) {
        int y = y0, x1 = b.X(461);
        if (self()) {
            int n = screenshots().size();
            y = infoRow(g, y, x1, "gallery-", L.t("Screenshot Gallery"), String.valueOf(n), null, () -> minecraft.gui.setScreen(new ZShots(this, ZShots.GALLERY)));
        }
        String logros = pd == null || !pd.loaded ? "…" : pd.earned + "/" + pd.total;
        String score = pd == null || !pd.loaded ? null : pd.scoreEarned + "/" + pd.scoreTotal;
        y = infoRow(g, y, x1, "achievements-", L.t("Achievements"), logros, score, pd != null && pd.loaded && !pd.denied ? () -> minecraft.gui.setScreen(new ZAchievements(this, xuid(), ZStats.total == null ? 0 : ZStats.total[0])) : null);
        if (XboxLive.state != XboxLive.State.READY) {
            XboxLive.wake();
            String msg = XboxLive.state == XboxLive.State.SIGNING_IN ? L.t("Connecting to Xbox…")
                : XboxLive.hasSession() ? L.t("Couldn't connect to Xbox. Retrying…")
                : L.t("Sign in to Xbox from the Social panel to see your achievements.");
            ZText.draw(g, font, msg, b.X(313), y + b.Y(14), b.txt(), 0xFFB1B2B5, true, false);
            return y + b.Y(24) - y0;
        }
        if (pd != null && pd.loaded) {
            if (!pd.next.isEmpty()) {
                y = tag(g, y + b.Y(4.6f), L.t("Suggested Next Achievements"), 0xFF86A8F5);
                for (XboxLive.Achievement a : pd.next) y = achievement(g, y, a, false);
            }
            if (!pd.recent.isEmpty()) {
                y = tag(g, y + b.Y(4.6f), L.t("Recently Completed Achievements"), 0xFF8CDB78);
                for (XboxLive.Achievement a : pd.recent) y = achievement(g, y, a, true);
            }
        }
        return y + b.Y(4) - y0;
    }

   private int tag(GuiGraphicsExtractor g, int y, String label, int col) {
        float ts = b.txt();
        int x0 = b.X(165.8f), tw = Math.round(font.width(label) * ZText.crisp(ts)) + b.X(9), y1 = y + b.Y(9.8f);
        g.fill(x0, y, x0 + tw, y1, col);
        ZText.draw(g, font, label, x0 + b.X(4), (y + y1) / 2f + 0.5f, ts, 0xFF1E1E1F, false, false);
        g.fill(x0, y1, b.X(461), y1 + b.Y(2.6f), col);
        return y1 + b.Y(3.8f);
    }

   private int achievement(GuiGraphicsExtractor g, int y, XboxLive.Achievement a, boolean done) {
        int x0 = b.X(165.8f), x1 = b.X(461), y1 = y + b.Y(34);
        b.elevated(g, x0, y, x1, y1, ZB.DARK, false);
        int ix0 = b.X(170), ix1 = b.X(213.6f), iy0 = y + b.Y(4), iy1 = y1 - b.Y(4.5f);
        g.fill(ix0, iy0, ix1, iy1, 0xFF1E1E1F);
        if (!ZFriends.avatarRect(g, a.icon, ix0, iy0, ix1 - ix0, iy1 - iy0, !done)) g.fill(ix0, iy0, ix1, iy1, 0xFF313233);
        else {
            int t = Math.max(1, b.X(0.7f)), c = 0xFFE3A92B;
            g.fill(ix0, iy0, ix1, iy0 + t, c); g.fill(ix0, iy1 - t, ix1, iy1, c);
            g.fill(ix0, iy0, ix0 + t, iy1, c); g.fill(ix1 - t, iy0, ix1, iy1, c);
            int k = b.Y(2.5f);
            g.fill(ix0, iy0, ix0 + k, iy0 + k, c); g.fill(ix1 - k, iy0, ix1, iy0 + k, c);
            g.fill(ix0, iy1 - k, ix0 + k, iy1, c); g.fill(ix1 - k, iy1 - k, ix1, iy1, c);
        }
        float ts = b.txt();
        String sc = String.valueOf(a.score);
        float sw = font.width(sc) * ZText.crisp(ts);
        float maxW = x1 - b.X(217.6f) - sw - b.X(22);
        b.hit(x0, y, x1, y1, () -> minecraft.gui.setScreen(new ZAchievements.Detail(this, a)));
        ZText.fit(g, font, a.name, b.X(217.6f), y + b.Y(12), maxW, ZText.crisp(0.85f * b.uy()), 0xFFFFFFFF, false, false);
        String d = ZText.ellipsize(font, a.desc, maxW / ZText.crisp(ts));
        ZText.draw(g, font, d, b.X(217.6f), y + b.Y(22), ts, 0xFFD0D1D4, false, false);
        ZText.draw(g, font, sc, x1 - b.X(6) - sw, (y + y1) / 2f, ts, 0xFFD0D1D4, false, false);
        int gs = b.Y(7);
        ZFriends.icon(g, "gamerscore_icon", Math.round(x1 - b.X(9) - sw - gs), (y + y1) / 2 - gs / 2, gs, gs);
        return y1 + b.Y(1.2f);
    }

   private int statRow(GuiGraphicsExtractor var1, int var2, int var3, String var4, String var5, String var6) {
      int i = this.b.X(165.8F);
      int j = var2 + this.b.Y(35.0F);
      var1.fill(i + this.b.X(0.7F), var2 + this.b.Y(0.7F), var3 - this.b.X(0.7F), j, -13553101);
      int k = this.b.Y(12.0F);
      if (!TogHover.statIcon(var1, var4, this.b.X(170.0F), var2 + this.b.Y(11.5F), k, k)) {
         var1.fill(this.b.X(170.0F), var2 + this.b.Y(11.5F), this.b.X(170.0F) + k, var2 + this.b.Y(11.5F) + k, -7631987);
      }

      ZText.draw(var1, this.font, var5, this.b.X(185.6F), var2 + this.b.Y(12.2F), ZText.crisp(0.72F * this.b.uy()), -5131595, false, false);
      ZText.draw(var1, this.font, var6, this.b.X(185.6F), var2 + this.b.Y(22.1F), this.b.txt(), -1, false, true);
      return j;
   }

   private float drawStats(GuiGraphicsExtractor g, int y0) {
        int y = y0, x1 = b.X(469.5f);
        long[] s = ZStats.total;
        String loading = "…";
        // Bedrock: one flat dark panel with four rows
        g.fill(b.X(165.8f), y, x1, y + b.Y(141.5f), 0xFF1E1E1F);
        y = statRow(g, y, x1, "IconClockGrey", L.t("Time played"), s == null ? loading : playTime(s[0]));
        y = statRow(g, y, x1, "IconPickaxeGrey", L.t("Blocks broken"), s == null ? loading : fmt(s[1]));
        y = statRow(g, y, x1, "IconSwordGrey", L.t("Mobs defeated"), s == null ? loading : fmt(s[2]));
        y = statRow(g, y, x1, "IconBootsGrey", L.t("Distance traveled"), s == null ? loading : fmt(s[3]));
        ZText.draw(g, font, s == null ? L.t("Counting…") : L.t("Total of ") + ZStats.worlds + (ZStats.worlds == 1 ? L.t(" world") : L.t(" worlds")) + L.t(" of this PC") + (ZStats.servers > 0 ? L.t(" and ") + ZStats.servers + (ZStats.servers == 1 ? L.t(" server") : L.t(" servers")) : "") + L.t(" in Java Edition."), b.X(317), y + b.Y(8), ZText.crisp(0.72f * b.uy()), 0xFFB1B2B5, true, false);
        return y + b.Y(16) - y0;
    }

   private void drawPermission(GuiGraphicsExtractor g, XboxLive.ProfileData pd, boolean friend) {
        int x0 = b.X(165.5f), x1 = b.X(469.5f), y0 = b.Y(28.4f), y1 = b.Y(157.6f);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(0.7f), y0 + b.Y(0.7f), x1 - b.X(0.7f), y1 - b.Y(0.7f), 0xFF313233);
        int cx = (x0 + x1) / 2;
        if (friend && (pd == null || !pd.loaded)) {
            ZText.draw(g, font, XboxLive.state == XboxLive.State.READY ? L.t("Loading…") : L.t("Sign in to Xbox to see profiles."), cx, b.Y(90), b.txt(), 0xFFFFFFFF, true, false);
            return;
        }
        ZText.draw(g, font, L.t("You need permission!"), cx, b.Y(42.2f), b.txt(), 0xFFFFFFFF, true, false);
        ZFriends.art(g, b, "permissions-missing", cx, b.Y(103.2f), 113f);
        ZText.draw(g, font, L.t("You don't have permission to view this profile."), cx, b.Y(115.7f), b.txt(), 0xFFD0D1D4, true, false);
        iconButton(g, b.X(238), b.Y(126), b.X(396.3f), b.Y(147.4f), L.t("Learn More"), "ExternalLink", ZB.LIGHT,
            () -> open("https://support.xbox.com/" + L.locale().toLanguageTag() + "/help/family-online-safety/online-safety/manage-online-safety-and-privacy-settings-xbox-one"));
    }

   private void drawMenu(GuiGraphicsExtractor var1, int var2, int var3) {
      this.b.begin(this.width, this.height, this.font, var2, var3);
      this.b.noBar = true;
      var1.fill(0, 0, this.width, this.height, -1342177280);
      ArrayList<String> arraylist = new ArrayList<>();
      ArrayList<Runnable> arraylist1 = new ArrayList<>();
      ArrayList<Boolean> arraylist2 = new ArrayList<>();
      if (this.self()) {
         arraylist.add(L.t("Share My Profile"));
         arraylist2.add(false);
         arraylist1.add(() -> {
            String s = ZBuild.profileLink(XboxLive.myGamertag);
            ZBuild.share(XboxLive.myGamertag, s, var2x -> {
               if (!var2x) {
                  this.minecraft.execute(() -> {
                     this.clip(s);
                     this.toast(L.t("Profile link copied"));
                  });
               }
            });
         });
         arraylist.add(L.t("Manage Xbox Profile"));
         arraylist2.add(true);
         arraylist1.add(() -> open("https://account.xbox.com/" + L.locale().toLanguageTag() + "/Profile"));
         arraylist.add(L.t("Online Privacy and Safety"));
         arraylist2.add(true);
         arraylist1.add(() -> open("https://account.xbox.com/" + L.locale().toLanguageTag() + "/Settings"));
         arraylist.add(L.t("Sign Out of Xbox"));
         arraylist2.add(false);
         arraylist1.add(() -> {
            XboxLive.signOut();
            this.close();
         });
      } else {
         XboxLive.ProfileData xboxlive$profiledata = XboxLive.profile(this.other.xuid);
         arraylist.add(xboxlive$profiledata.blocked ? L.t("Unblock") : L.t("Block"));
         arraylist2.add(false);
         arraylist1.add(() -> {
            if (xboxlive$profiledata.blocked) {
               XboxLive.setBlocked(this.other, false);
               xboxlive$profiledata.blocked = false;
               this.toast(L.t("You unblocked ") + this.other.gamertag);
            } else {
               this.confirmBlock = true;
            }
         });
         boolean flag = XboxLive.muted.contains(this.other.xuid);
         arraylist.add(flag ? L.t("Unmute") : L.t("Mute"));
         arraylist2.add(false);
         arraylist1.add(() -> {
            XboxLive.setMuted(this.other.xuid, !flag);
            this.toast(flag ? L.t("No longer muted") : L.t("You muted ") + this.other.gamertag);
         });
         arraylist.add(L.t("@inform|Report"));
         arraylist2.add(false);
         arraylist1.add(() -> this.minecraft.gui.setScreen(new ZReport(this, this.other)));
         arraylist.add(L.t("View Xbox Profile"));
         arraylist2.add(true);
         arraylist1.add(() -> open("https://www.xbox.com/" + L.locale().toLanguageTag() + "/play/user/" + this.other.gamertag.replace(" ", "%20")));
      }

      int l1 = this.b.X(122.0F);
      int i2 = this.b.X(357.7F);
      int i = this.b.Y(86.4F);
      int j = i + this.b.Y(23.4F);
      int k = j + arraylist.size() * this.b.Y(24.0F) + this.b.Y(1.0F);
      var1.fill(l1, i, i2, k, -14803425);
      var1.fill(l1 + this.b.X(1.0F), i + this.b.Y(1.0F), i2 - this.b.X(1.0F), j, -12039862);
      var1.fill(l1 + this.b.X(1.0F), i + this.b.Y(1.0F), i2 - this.b.X(1.0F), i + this.b.Y(2.0F), -10855588);
      ZText.draw(var1, this.font, L.t("Account Options"), (l1 + i2) / 2.0F, (i + j) / 2.0F + 0.5F, this.b.txt(), -1, true, false);
      ZFriends.drawCross(var1, this.b.X(345.8F), (i + j) / 2, this.b.Y(7.0F));
      this.b.hit(this.b.X(337.0F), i, i2, j, () -> this.menu = false);
      int l = j + this.b.Y(1.0F);

      for (int i1 = 0; i1 < arraylist.size(); i1++) {
         int j1 = l + this.b.Y(23.0F);
         boolean flag1 = this.b.over(l1, l, i2, j1);
         var1.fill(l1 + this.b.X(1.0F), l, i2 - this.b.X(1.0F), j1, flag1 ? -9605778 : -10855588);
         float f = this.b.X(130.6F);
         if ((Boolean)arraylist2.get(i1)) {
            int k1 = this.b.Y(11.0F);
            if (!ZFriends.icon(var1, "external-link-white", Math.round(f), (l + j1) / 2 - k1 / 2, k1, k1)) {
               var1.fill(Math.round(f), (l + j1) / 2 - k1 / 2, Math.round(f) + k1, (l + j1) / 2 + k1 / 2, -1);
            }

            f += k1 + this.b.X(4.0F);
         }

         ZText.draw(var1, this.font, (String)arraylist.get(i1), f, (l + j1) / 2.0F + 0.5F, this.b.txt(), -1, false, false);
         Runnable runnable = (Runnable)arraylist1.get(i1);
         this.b.hit(l1, l, i2, j1, () -> {
            this.menu = false;
            runnable.run();
         });
         l = j1 + this.b.Y(1.0F);
      }
   }

   private void drawConfirmBlock(GuiGraphicsExtractor g, int mouseX, int mouseY, XboxLive.ProfileData pd) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        g.fill(0, 0, width, height, 0xB0000000);
        int x0 = b.X(122), x1 = b.X(357.7f), y0 = b.Y(81.8f), y1 = b.Y(188.6f);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), b.Y(104.8f), 0xFF48494A);
        g.fill(x0 + b.X(1), b.Y(104.8f), x1 - b.X(1), b.Y(148.4f), 0xFF313233);
        g.fill(x0 + b.X(1), b.Y(148.4f), x1 - b.X(1), y1 - b.Y(1), 0xFF48494A);
        float ts = b.txt();
        ZText.draw(g, font, L.t("Block ") + other.gamertag + "?", (x0 + x1) / 2f, b.Y(93.3f), ts, 0xFFFFFFFF, true, false);
        int ty = b.Y(113.5f);
        for (String line : ZText.wrap(font, L.t("They won't be able to send you messages or invites, and any friend request between you will be canceled."), b.X(220), ts)) {
            ZText.draw(g, font, line, b.X(130), ty + b.Y(5), ts, 0xFFFFFFFF, false, false);
            ty += b.Y(9.9f);
        }
        b.button(g, b.X(130.6f), b.Y(157.3f), b.X(237.4f), b.Y(179.7f), L.t("@previous|Back"), null, ZB.LIGHT, false, () -> confirmBlock = false);
        b.button(g, b.X(242.7f), b.Y(157.3f), b.X(349.5f), b.Y(179.7f), L.t("Block"), null, ZB.RED, false,
            () -> { XboxLive.setBlocked(other, true); if (pd != null) pd.blocked = true; other.following = false; confirmBlock = false; toast(L.t("You blocked ") + other.gamertag); });
    }

   private static List<File> screenshots() {
        File[] fs = SHOTS.listFiles((d, n) -> n.toLowerCase().endsWith(".png"));
        List<File> l = new ArrayList<>();
        if (fs != null) for (File f : fs) l.add(f);
        l.sort((a, c) -> Long.compare(c.lastModified(), a.lastModified()));
        return l;
    }

   /** All pictures you can pick for your card: your Java screenshots, then Bedrock's default ones. */
    private static List<Object> pictures() {
        List<Object> l = new ArrayList<>(screenshots());
        for (int i = 1; i <= 8; i++) l.add("screenshot_" + i + "-");
        return l;
    }

   private ZFriends.Tex picture() {
        if (!self()) return ZFriends.asset("screenshot_" + (Math.floorMod(other.xuid.hashCode(), 8) + 1) + "-");
        String chosen = "";
        try { chosen = java.nio.file.Files.readString(PREF.toPath()).trim(); } catch (Throwable ignored) {}
        if (chosen.startsWith("bedrock:")) { ZFriends.Tex t = ZFriends.asset(chosen.substring(8)); if (t != null) return t; }
        File f = !chosen.isEmpty() && !chosen.startsWith("bedrock:") ? new File(SHOTS, chosen) : null;
        if (f == null || !f.isFile()) { List<File> s = screenshots(); f = s.isEmpty() ? null : s.get(0); }
        if (f == null) return ZFriends.asset("screenshot_1-");
        return fileTex(f);
    }

   private static ZFriends.Tex fileTex(File f) {
        Object o = picCache.get(f.getPath());
        if (o instanceof ZFriends.Tex t) return t;
        if (o != null) return null;
        picCache.put(f.getPath(), Boolean.FALSE);
        try {
            java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(f);
            if (src == null) return null;
            int w = Math.min(960, src.getWidth()), h = Math.round(src.getHeight() * (w / (float) src.getWidth()));
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(src, 0, 0, w, h, null);
            g2.dispose();
            ZFriends.Tex t = ZFriends.upload(img, "profile_pic_" + (ZFriends.texSeq++));
            picCache.put(f.getPath(), t);
            return t;
        } catch (Throwable t) { System.out.println("[Orevista/Profile] picture " + t); return null; }
    }

   private void nextPicture() {
        List<Object> all = pictures();
        String chosen = "";
        try { chosen = java.nio.file.Files.readString(PREF.toPath()).trim(); } catch (Throwable ignored) {}
        int idx = -1;
        for (int i = 0; i < all.size(); i++) {
            Object o = all.get(i);
            String key = o instanceof File f ? f.getName() : "bedrock:" + o;
            if (key.equals(chosen)) idx = i;
        }
        Object next = all.get((idx + 1) % all.size());
        String key = next instanceof File f ? f.getName() : "bedrock:" + next;
        try { PREF.getParentFile().mkdirs(); java.nio.file.Files.writeString(PREF.toPath(), key); } catch (Throwable ignored) {}
        toast(L.t("Profile picture changed"));
    }

   private void openScreenshots() { SHOTS.mkdirs(); open(SHOTS.getAbsoluteFile().toURI().toString()); }

   private void wardrobe() {
        if (true) { minecraft.gui.setScreen(ZWardrobe.open(this)); return; }
        try {
            Class<?> c = Class.forName("net.minecraft.client.gui.screens.options.SkinCustomizationScreen");
            Object opts = minecraft.getClass().getField("options").get(minecraft);
            for (var k : c.getConstructors())
                if (k.getParameterCount() == 2) { minecraft.gui.setScreen((Screen) k.newInstance(this, opts)); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Profile] wardrobe " + t); }
        toast(L.t("Install Essential to change your skin from here"));
    }

   private static void open(String uri) {
        try { Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, java.net.URI.create(uri)); }
        catch (Throwable t) { try { java.awt.Desktop.getDesktop().browse(java.net.URI.create(uri)); } catch (Throwable ignored) {} }
    }

   private void clip(String s) {
        try { Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft); kh.getClass().getMethod("setClipboard", String.class).invoke(kh, s); }
        catch (Throwable ignored) {}
    }

   // ---- statistics: play time, blocks mined, mobs killed, distance (all single-player worlds) ----

    private void loadStats() { ZStats.load(playerUuid()); }

   private static long sum(JsonObject o) {
        long s = 0;
        if (o != null) for (Map.Entry<String, JsonElement> e : o.entrySet()) try { s += e.getValue().getAsLong(); } catch (Throwable ignored) {}
        return s;
    }

   private String playerUuid() {
        try {
            Object p = minecraft.getClass().getMethod("getGameProfile").invoke(minecraft);
            for (String m : new String[] { "id", "getId" }) try { return String.valueOf(p.getClass().getMethod(m).invoke(p)); } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        return null;
    }

   private static String playTime(long ticks) {
        long min = ticks / 20 / 60, d = min / 1440, h = (min % 1440) / 60, m = min % 60;
        return d > 0 ? d + "d " + h + " h " + m + " m" : h > 0 ? h + " h " + m + " m" : m + " m";
    }

   private static String fmt(long v) { return String.format(java.util.Locale.US, "%,d", v); }

   // ================= input =================

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (!b.click(e.x(), e.y()) && (menu || confirmBlock)) { menu = false; confirmBlock = false; }
        return true;
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(18)));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (menu || confirmBlock) { if (k == ZKeys.ESC) { menu = false; confirmBlock = false; } else nav.key(k, b.boxes, b.actions); return true; }
        if (k == ZKeys.LBRACKET) { stats = false; scroll = 0; return true; }
        if (k == ZKeys.RBRACKET) { stats = true; scroll = 0; return true; }
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { close(); return true; }
        return true;
    }
}
