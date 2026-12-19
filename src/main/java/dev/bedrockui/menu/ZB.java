package dev.bedrockui.menu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class ZB {
   int width;
   int height;
   int mx;
   int my;
   Font font;
   final List<int[]> boxes = new ArrayList<>();
   final List<Runnable> actions = new ArrayList<>();
   int clipTop = -1;
   int clipBottom = Integer.MAX_VALUE;
   boolean noBar;
   static final int LIGHT = 0;
   static final int PURPLE = 1;
   static final int GREEN = 2;
   static final int DISABLED = 3;
   static final int RED = 4;
   static final int DARK = 5;

   void begin(int w, int h, Font f, int mouseX, int mouseY) {
        width = w; height = h; font = f; mx = mouseX; my = mouseY;
        boxes.clear(); actions.clear();
    }

   float ux() { return width / 480f; }

   float uy() { return height / 270f; }

   int X(float u) { return Math.round(u * ux()); }

   int Y(float u) { return Math.round(u * uy()); }

   float txt() { return ZText.crisp(0.8f * uy()); }

   float big() { return ZText.crisp(1.0f * uy()); }

   boolean over(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

   void hit(int x0, int y0, int x1, int y1, Runnable r) {
        int top = noBar ? clipTop : Math.max(Y(24), clipTop);
        y1 = Math.min(y1, clipBottom);
        if (y1 <= top || y0 >= y1) return;
        boxes.add(new int[] { x0, Math.max(y0, top), x1, y1 });
        actions.add(r);
    }

   boolean click(double x, double y) {
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) { ZSound.click(); actions.get(i).run(); return true; }
        }
        return false;
    }

   void elevated(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int kind, boolean hov) {
        int face, tl, br, shade, edge = 0xFF1E1E1F;
        switch (kind) {
            case PURPLE -> { face = hov ? 0xFF8158E8 : 0xFF7345E5; tl = 0xFFA264F2; br = 0xFF8E49EB; shade = 0xFF4A1CAC; }
            case GREEN -> { face = hov ? 0xFF50913D : 0xFF3C8527; tl = 0xFF639D52; br = 0xFF50913D; shade = 0xFF1D4D13; }
            case RED -> { face = hov ? 0xFFCF4A4A : 0xFFCA3636; tl = 0xFFD55E5E; br = 0xFFCF4A4A; shade = 0xFFAD1D1D; }
            case DARK -> { face = hov ? 0xFF5A5B5C : 0xFF48494A; tl = 0xFF6D6D6E; br = 0xFF5A5B5C; shade = 0xFF313233; }
            case DISABLED -> { face = 0xFF8B8B8D; tl = 0xFF9A9A9C; br = 0xFF8B8B8D; shade = 0xFF58585A; }
            default -> { face = hov ? 0xFFB1B2B5 : 0xFFD0D1D4; tl = 0xFFECEDEE; br = 0xFFE3E3E5; shade = 0xFF58585A; }
        }
        int b = Math.max(1, Y(1)), bx = Math.max(1, X(1)), sh = Math.max(2, Y(2));
        g.fill(x0, y0, x1, y1, hov ? 0xFFFFFFFF : edge);
        int ix0 = x0 + bx, iy0 = y0 + b, ix1 = x1 - bx, iy1 = y1 - b - sh;
        g.fill(ix0, iy1, ix1, y1 - b, shade);
        g.fill(ix0, iy0, ix1, iy1, face);
        g.fill(ix0, iy0, ix1, iy0 + b, tl);
        g.fill(ix0, iy0, ix0 + bx, iy1, tl);
        g.fill(ix1 - bx, iy0 + b, ix1, iy1, br);
        g.fill(ix0 + bx, iy1 - b, ix1, iy1, br);
    }

   float midY(int y0, int y1) { return (y0 + Y(1) + y1 - Y(4)) / 2f + 0.5f; }

   int textCol(int kind) { return kind == LIGHT ? 0xFF1E1E1F : kind == DISABLED ? 0xFF5A5A5C : 0xFFFFFFFF; }

   /** Button with optional pixel icon before the label; bold = Bedrock's big title font (JUGAR). */
    void button(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, String label, String[] icon, int kind, boolean bold, Runnable r) {
        boolean hov = kind != DISABLED && r != null && over(x0, y0, x1, y1);
        elevated(g, x0, y0, x1, y1, kind, hov);
        int col = textCol(kind);
        float ts = bold ? big() : txt(), cy = midY(y0, y1);
        float iz = icon == null ? 0 : Y(11), gap = icon == null ? 0 : X(3);
        // keep the label inside the button: shorten with "..." like Bedrock ("Restablecer valores ...")
        float room = (x1 - x0) - iz - gap - X(10);
        if (font.width(label) * ZText.crisp(ts) > room) {
            String t = label;
            while (t.length() > 1 && font.width(t + " ...") * ZText.crisp(ts) > room) t = t.substring(0, t.length() - 1);
            label = t.stripTrailing() + " ...";
        }
        float tw = font.width(label) * ZText.crisp(ts), total = iz + gap + tw;
        float sx = (x0 + x1) / 2f - total / 2f;
        if (icon != null) ZPlay.drawIcon(g, icon, new int[] { col, col }, sx, cy - iz / 2f, iz);
        ZText.draw(g, font, label, sx + iz + gap, cy, ts, col, false, bold);
        if (kind != DISABLED && r != null) hit(x0, y0, x1, y1, r);
    }

   void tab(GuiGraphicsExtractor var1, int var2, int var3, String var4, String[] var5, int[] var6, boolean var7, Runnable var8) {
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
         var1.fill(var2 + i, k + j, var3 - i, i1, flag ? -10855588 : -12039862);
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

   /** The little [ / ] key caps at both ends of the tab bar: Bedrock's rounded pixel cap (corners cut off). */
    void keycap(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean right) { drawKeycap(g, x0, y0, x1, y1, right); }

   static void drawKeycap(GuiGraphicsExtractor g, int ux0, int uy0, int ux1, int uy1, boolean right) {
        // drawn in real screen pixels (the cap is only ~11 GUI units wide, too coarse for its rounded corners)
        float sc = 1;
        try {
            Object w = net.minecraft.client.Minecraft.getInstance().getClass().getMethod("getWindow").invoke(net.minecraft.client.Minecraft.getInstance());
            Object v = w.getClass().getMethod("getGuiScale").invoke(w);
            if (v instanceof Number n && n.floatValue() > 0) sc = n.floatValue();
        } catch (Throwable ignored) {}
        g.pose().pushMatrix();
        g.pose().scale(1f / sc, 1f / sc);
        int x0 = Math.round(ux0 * sc), y0 = Math.round(uy0 * sc), x1 = Math.round(ux1 * sc), y1 = Math.round(uy1 * sc);
        int w = x1 - x0, h = y1 - y0;
        // measured from Bedrock: corner step 1/9 of the width, outline 1/24, light top and dark bottom bands 1/9
        int n = Math.max(1, Math.round(w / 9f)), b = Math.max(1, Math.round(w / 24f));
        g.fill(x0 + n, y0, x1 - n, y1, 0xFF5A5A5C);
        g.fill(x0, y0 + n, x1, y1 - n, 0xFF5A5A5C);
        g.fill(x0 + b, y0 + n, x1 - b, y1 - n, 0xFFD8D8D8);              // the side wings, a touch darker
        g.fill(x0 + n, y0 + b, x1 - n, y1 - b, 0xFFE2E2E2);
        g.fill(x0 + n, y0 + b, x1 - n, y0 + b + n, 0xFFF8F8F8);          // light top
        g.fill(x0 + n, y1 - b - n, x1 - n, y1 - b, 0xFFB4B4B4);          // shaded bottom
        // the [ or ] glyph: thin like Bedrock's (stem 1/14 of the width)
        int gy0 = y0 + Math.round(h * 0.28f), gy1 = y0 + Math.round(h * 0.72f);
        int gw = Math.max(3, Math.round(w * 0.16f)), st = Math.max(1, Math.round(w / 14f)), bar = Math.max(1, Math.round(h / 22f));
        int gx0 = x0 + (w - gw) / 2, gx1 = gx0 + gw;
        int stem = right ? gx1 - st : gx0;
        g.fill(stem, gy0, stem + st, gy1, 0xFF000000);
        g.fill(gx0, gy0, gx1, gy0 + bar, 0xFF000000);
        g.fill(gx0, gy1 - bar, gx1, gy1, 0xFF000000);
        g.pose().popMatrix();
    }

   void topBar(GuiGraphicsExtractor var1, String var2, Runnable var3, boolean var4) {
      var1.fill(0, 0, this.width, this.Y(21.0F), -1644309);
      var1.fill(0, this.Y(21.0F), this.width, this.Y(22.0F), -1315345);
      var1.fill(0, this.Y(22.0F), this.width, this.Y(24.0F), -5131595);
      int i = this.X(22.0F);
      if (this.over(0, 0, i, this.Y(22.0F))) {
         var1.fill(0, 0, i, this.Y(21.0F), -3092012);
      }

      int j = TogHover.backN(5, this.Y(4.0F));
      int k = this.X(11.0F);
      int l = this.Y(11.0F);

      for (int i1 = 0; i1 < j; i1++) {
         TogHover.backFill(var1, k - j / 2 + i1, l - i1 - 1, k - j / 2 + i1 + 2, l - i1 + 1, -14803425);
         TogHover.backFill(var1, k - j / 2 + i1, l + i1 - 1, k - j / 2 + i1 + 2, l + i1 + 1, -14803425);
      }

      this.boxes.add(new int[]{0, 0, i, this.Y(22.0F)});
      this.actions.add(var3);
      if (var4) {
         int j1 = this.X(416.5F);
         TogHover.socialDivider(var1, j1, 0, j1 + this.X(1.0F), this.Y(22.0F), -1);
         if (this.over(j1 + this.X(1.0F), 0, this.width, this.Y(22.0F))) {
            var1.fill(j1 + this.X(1.0F), 0, this.width, this.Y(21.0F), -3092012);
         }

         String s = XboxLive.state == XboxLive.State.READY ? L.t("Social (") + XboxLive.onlineCount() + ")" : L.t("Social");
         float f = this.txt();
         float f1 = this.Y(9.0F);
         float f2 = this.font.width(s) * ZText.crisp(f);
         float f3 = j1 + this.X(1.0F) + (this.width - j1 - this.X(1.0F) - f1 - this.X(3.0F) - f2) / 2.0F;
         ZPlay.drawIcon(var1, ZPlay.IC_SOCIAL, ZPlay.IC_SOCIAL_P, f3, this.Y(11.0F) - f1 / 2.0F, f1);
         ZText.draw(var1, this.font, s, f3 + f1 + this.X(3.0F), this.Y(11.0F), f, -14803425, false, false);
         this.boxes.add(new int[]{j1 + this.X(1.0F), 0, this.width, this.Y(22.0F)});
         this.actions.add(ZFriends::open);
      }

      if (!ZTen.draw(var1, var2, this.width / 2.0F, this.Y(11.0F), this.Y(7.0F), -14803425)) {
         ZText.draw(var1, this.font, var2, this.width / 2.0F, this.Y(11.0F), this.big(), -14803425, true, true);
      }
   }

   /** Bedrock text field: dark body, 1u outline, 1u inner shadow on top. */
    void field(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, String value, String placeholder, boolean focused) {
        g.fill(x0, y0, x1, y1, focused ? 0xFFFFFFFF : 0xFF1E1E1F);
        g.fill(x0 + X(1), y0 + Y(1), x1 - X(1), y1 - Y(1), 0xFF313233);
        g.fill(x0 + X(1), y0 + Y(1), x1 - X(1), y0 + Y(2), 0xFF232524);
        boolean ph = value.isEmpty() && !focused;
        String shown = ph ? placeholder : value + (focused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        float ts = txt();
        while (font.width(shown) * ZText.crisp(ts) > x1 - x0 - X(14) && shown.length() > 1) shown = shown.substring(1);
        ZSel.markText(g, net.minecraft.client.Minecraft.getInstance().gui.screen(), focused, font, shown, value, x0 + X(7), (y0 + y1) / 2f + 0.5f, ts);
        ZText.draw(g, font, shown, x0 + X(7), (y0 + y1) / 2f + 0.5f, ts, ph ? 0xFF8B8B8D : 0xFFFFFFFF, false, false);
    }

   /** Thin vertical scrollbar like Bedrock's lists: 2u grey track, white thumb with black outline. */
    int[] scrollbar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float scroll, float max, float viewH, float contentH, boolean active) {
        int cx = (x0 + x1) / 2;
        g.fill(cx - X(1), y0, cx + X(1), y1, 0xFF58585A);
        if (max <= 0) return null;
        int track = y1 - y0, thumb = Math.max(Y(16), Math.round(track * viewH / contentH));
        int pos = y0 + Math.round((track - thumb) * (scroll / max));
        g.fill(x0, pos, x1, pos + thumb, 0xFF000000);
        g.fill(x0 + X(1), pos + Y(1), x1 - X(1), pos + thumb - Y(1), active ? 0xFFFFFFFF : 0xFFE6E8EB);
        g.fill(x0 + X(1), pos + Y(1), x0 + X(2), pos + thumb - Y(1), 0xFFF5F6F7);
        return new int[] { x0 - 4, y0, x1 + 4, y1, thumb };
    }
}
