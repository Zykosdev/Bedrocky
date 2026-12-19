package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;

public final class ZChat {
   private static int menu = -1;
   private static final List<int[]> boxes = new ArrayList<>();
   private static final List<Runnable> actions = new ArrayList<>();
   private static int mx;
   private static int my;
   private static boolean greenHover;
   private static Field inputField;
   static final String[] GEAR = new String[]{
      "................",
      "......aaaa......",
      "...aa.abba.aa...",
      "..abbaabbaabba..",
      "..abbbbbbbbbba..",
      "...abbbaabbba...",
      ".aabbba..abbbaa.",
      ".abbba....abbba.",
      ".abbba....abbba.",
      ".aabbba..abbbaa.",
      "...abbbaabbba...",
      "..abbbbbbbbbba..",
      "..abbaabbaabba..",
      "...aa.abba.aa...",
      "......aaaa......",
      "................"
   };
   static final int[] GEAR_P = new int[]{-11776948, -11908532};
   private static int tpSub = 0;
   private static String tpWho = null;
   private static int timeScroll = 0;
   private static int[] timePanel = null;
   private static final String[] TIME_N = new String[]{"Sunrise", "Day", "Noon", "Sunset", "Night", "Midnight"};
   private static final int[] TIME_T = new int[]{23000, 1000, 6000, 12000, 13000, 18000};
   private static final String[] WEATHER_N = new String[]{"@weather|Clear", "Rain", "Thunder"};
   private static final String[] WEATHER_C = new String[]{"clear", "rain", "thunder"};
   private static Method faceMethod;
   private static boolean faceTried;
   private static Field lines;
   private static Method addedTime;
   private static boolean enterWasDown;

   private ZChat() {}

   public static void mouse(int x, int y) { mx = x; my = y; }

   // ---------- layout ----------
    static int topH(Screen s) { return Math.round(s.height * 0.074f); }

   static int barY(Screen s) { return s.height - Math.round(s.height * 0.098f); }

   static int inputX0(Screen s) { return Math.round(s.width * 0.115f); }

   static int inputX1(Screen s) { return Math.round(s.width * 0.885f); }

   static float ts(Screen s) { return ZText.crisp(Math.max(1f, s.height / 300f)); }

   static Object input(Screen s) {
        try {
            if (inputField == null) {
                for (Class<?> k = s.getClass(); k != null && inputField == null; k = k.getSuperclass())
                    for (Field f : k.getDeclaredFields()) if (f.getName().equals("input")) { f.setAccessible(true); inputField = f; break; }
            }
            return inputField == null ? null : inputField.get(s);
        } catch (Throwable t) { return null; }
    }

   static String value(Screen s) {
        Object in = input(s);
        try { return in == null ? "" : String.valueOf(in.getClass().getMethod("getValue").invoke(in)); } catch (Throwable t) { return ""; }
    }

   private static void call(Object o, String name, Class<?> type, Object v) {
        try { o.getClass().getMethod(name, type).invoke(o, v); } catch (Throwable ignored) {}
    }

   /** After vanilla init: keep the chat open after sending (like Bedrock) and move the text box into our bar. */
    public static void afterInit(Screen s) {
        menu = -1;
        try {
            for (Class<?> k = s.getClass(); k != null; k = k.getSuperclass()) {
                try { Field f = k.getDeclaredField("closeOnSubmit"); f.setAccessible(true); f.setBoolean(s, false); break; } catch (NoSuchFieldException ignored) {}
            }
        } catch (Throwable ignored) {}
        Object in = input(s);
        if (in == null) return;
        int by = barY(s), bh = s.height - by;
        call(in, "setBordered", boolean.class, false);
        call(in, "setX", int.class, inputX0(s) + 8);
        call(in, "setY", int.class, by + (bh - 8) / 2);
        call(in, "setWidth", int.class, inputX1(s) - inputX0(s) - 16);
        call(in, "setHeight", int.class, 12);
        call(in, "setTextShadow", boolean.class, false);
        call(in, "setTextColor", int.class, 0xFFFFFFFF);
    }

   public static void background(Screen var0, GuiGraphicsExtractor var1) {
      var1.fill(0, 0, var0.width, var0.height, ChatAnimation.backgroundColor());
   }

   private static void hit(int x0, int y0, int x1, int y1, Runnable r) { boxes.add(new int[] { x0, y0, x1, y1 }); actions.add(r); }

   private static boolean over(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

   private static void button(
      GuiGraphicsExtractor var0, Font var1, Screen var2, int var3, int var4, int var5, int var6, String var7, boolean var8, boolean var9, Runnable var10
   ) {
      boolean flag = var9 && over(var3, var4, var3 + var5, var4 + var6);
      int i = !var9 ? -7631987 : (flag ? -5131595 : -3750202);
      int j = Math.max(2, var6 / 12);
      if (flag && greenHover) {
         var0.fill(var3 - 2, var4 - 2, var3 + var5 + 2, var4 + var6 + 2, -1);
         var0.fill(var3, var4, var3 + var5, var4 + var6, -14856941);
         var0.fill(var3, var4, var3 + var5, var4 + var6 - j, -12810969);
         var0.fill(var3, var4, var3 + var5, var4 + 1, -11558854);
         float f2 = var4 + (var6 - j) / 2.0F;
         if (var8) {
            ZText.fit(var0, var1, var7, var3 + var5 * 0.08F, f2, var5 * 0.78F, ts(var2), -1, false, false);
            int i2 = Math.max(5, Math.round(var6 * 0.22F)) | 1;
            int j2 = var3 + var5 - Math.round(var5 * 0.07F) - i2 / 2;
            int k2 = Math.round(f2) - i2 / 2;

            for (int l2 = 0; l2 < i2; l2++) {
               int i3 = Math.min(l2, i2 - 1 - l2) + 1;
               var0.fill(j2, k2 + l2, j2 + i3, k2 + l2 + 1, -1);
            }
         } else {
            ZText.fit(var0, var1, var7, var3 + var5 * 0.08F, f2, var5 * 0.84F, ts(var2), -1, false, false);
         }

         if (var10 != null) {
            hit(var3, var4, var3 + var5, var4 + var6, var10);
         }
      } else {
         var0.fill(var3 - 1, var4 - 1, var3 + var5 + 1, var4 + var6 + 1, -15527149);
         var0.fill(var3, var4, var3 + var5, var4 + var6, var9 ? -10132379 : -9539728);
         TogHover.btnFace(var0, var3, var4, var3 + var5, var4 + var6 - j, i);
         var0.fill(var3, var4, var3 + var5, var4 + 1, var9 ? -526345 : -6645092);
         float f = ts(var2);
         float f1 = var4 + (var6 - j) / 2.0F;
         int k = var9 ? -11776948 : -9539728;
         if (var8) {
            ZText.fit(var0, var1, var7, var3 + var5 * 0.08F, f1, var5 * 0.78F, f, k, false, false);
            int l = Math.max(5, Math.round(var6 * 0.22F)) | 1;
            int i1 = var3 + var5 - Math.round(var5 * 0.07F) - l / 2;
            int j1 = Math.round(f1) - l / 2;

            for (int k1 = 0; k1 < l; k1++) {
               int l1 = Math.min(k1, l - 1 - k1) + 1;
               var0.fill(i1, j1 + k1, i1 + l1, j1 + k1 + 1, k);
            }
         } else if (greenHover) {
            ZText.fit(var0, var1, var7, var3 + var5 * 0.08F, f1, var5 * 0.84F, f, k, false, false);
         } else {
            ZText.boxLabel(var0, var1, var7, var3 + var5 / 2.0F, f1, var5 - 10, var6 - j - 2, f, k);
         }

         if (var9 && var10 != null) {
            hit(var3, var4, var3 + var5, var4 + var6, var10);
         }
      }
   }

   public static void chrome(Screen var0, GuiGraphicsExtractor var1) {
      boxes.clear();
      actions.clear();
      Minecraft minecraft = Minecraft.getInstance();
      Font font = minecraft.font;
      int i = var0.width;
      int j = var0.height;
      int k = topH(var0);
      float f = ts(var0);
      int l = Math.max(i, j) / 8;
      var1.fill(-l, -l, i + l, k, -3750202);
      TogHover.hdrBorder(var1, -l, k, i + l, k + 2, -10855846);
      boolean flag = over(0, 0, Math.round(i * 0.09F), k);
      if (flag) {
         var1.fill(0, 0, Math.round(i * 0.09F), k, -5131855);
      }

      ZText.draw(var1, font, menu >= 0 ? L.t("< Back") : L.t("< Back"), i * 0.008F, k / 2.0F, f, -11776948, false, false);
      hit(0, 0, Math.round(i * 0.09F), k, () -> {
         if (menu > 0) {
            menu = 0;
            type(var0, "");
         } else if (menu == 0) {
            menu = -1;
         } else {
            close(var0);
         }
      });
      ZText.fit(var1, font, L.t("Chat and Commands"), i / 2.0F, k / 2.0F, i * 0.5F, f, -11776948, true, false);
      int i1 = barY(var0);
      int j1 = j - i1 - 2;
      var1.fill(-l, i1, i + l, j + l, -15527149);
      var1.fill(-l, i1 + 1, 0, j + l, -3750202);
      var1.fill(i, i1 + 1, i + l, j + l, -3750202);
      button(var1, font, var0, 0, i1 + 1, Math.round(i * 0.053F), j1, "/", false, true, () -> menu = menu < 0 ? 0 : -1);
      int k1 = Math.round(i * 0.058F);
      int l1 = Math.round(i * 0.052F);
      button(var1, font, var0, k1, i1 + 1, l1, j1, "", false, true, () -> openSettings(var0));
      float f1 = (j1 - Math.max(2, j1 / 12)) * 0.7F;
      ZPlay.drawIcon(var1, TogHover.IC_CHATGEAR, TogHover.IC_CHATGEAR_P, k1 + (l1 - f1) / 2.0F, i1 + 1 + (j1 - Math.max(2, j1 / 12) - f1) / 2.0F, f1);
      int i2 = inputX0(var0);
      int j2 = inputX1(var0);
      TogHover.inOuter(var1, i2 - 1, i1, j2 + 1, j + l, -15527149);
      TogHover.inHi(var1, i2, i1 + 1, j2, j + l, -10855846);
      TogHover.inBody(var1, i2 + 1, i1 + 2, j2 - 1, j + l, -12961222);
      hit(i2, i1, j2, j, () -> {
         Object object = input(var0);
         if (object != null) {
            call(object, "setFocused", boolean.class, true);
         }
      });
      boolean flag1 = !value(var0).isBlank();
      int k2 = Math.round(i * 0.89F);
      button(var1, font, var0, k2, i1 + 1, i - k2, j1, "", false, flag1, () -> send(var0));
      TogHover.chatSend(var1, k2, i1 + 1, i - k2, j1, flag1);
   }

   private static void open(Screen s, int k) {
        menu = k; tpSub = 0; tpWho = null; timeScroll = 0;
        type(s, k == 1 ? "/tp" : k == 2 ? "/time set" : k == 3 ? "/weather" : "");
    }

   private static void header(GuiGraphicsExtractor var0, Font var1, Screen var2, int var3, int var4, int var5, int var6, String var7) {
      boolean flag = over(var3, var4, var3 + var5, var4 + var6);
      int i = Math.max(2, var6 / 12);
      var0.fill(var3, var4, var3 + var5, var4 + var6, -10132379);
      var0.fill(var3, var4, var3 + var5, var4 + var6 - i, flag ? -5131595 : -3750202);
      var0.fill(var3, var4, var3 + var5, var4 + 1, -526345);
      float f = var4 + (var6 - i) / 2.0F;
      int j = Math.max(5, Math.round(var6 * 0.2F)) | 1;
      int k = var3 + Math.round(var2.width * 0.031F);
      int l = Math.round(f) - j / 2;

      for (int i1 = 0; i1 < j; i1++) {
         int j1 = Math.min(i1, j - 1 - i1) + 1;
         var0.fill(k + (j / 2 + 1 - j1), l + i1, k + j / 2 + 1, l + i1 + 1, -11776948);
      }

      ZText.fit(var0, var1, var7, var3 + var2.width * 0.065F, f, var5 - var2.width * 0.075F, ts(var2), -11908534, false, false);
      hit(var3, var4, var3 + var5, var4 + var6, () -> {
         menu = 0;
         type(var2, "");
      });
   }

   private static void pick(GuiGraphicsExtractor var0, Font var1, Screen var2, int var3, int var4, int var5, int var6, String var7, boolean var8, Runnable var9) {
      boolean flag = over(var3, var4, var3 + var5, var4 + var6);
      int i = Math.max(2, var6 / 12);
      var0.fill(var3, var4, var3 + var5, var4 + var6, -10132379);
      var0.fill(var3, var4, var3 + var5, var4 + var6 - i, var8 ? -7434089 : (flag ? -5131595 : -3750202));
      var0.fill(var3, var4, var3 + var5, var4 + 1, var8 ? -5855058 : -526345);
      float f = var4 + (var6 - i) / 2.0F;
      ZText.fit(var0, var1, var7, var3 + var5 * 0.14F, f, var5 * 0.7F, ts(var2), -12961222, false, false);
      int j = Math.max(5, Math.round(var6 * 0.26F)) | 1;
      int k = var3 + var5 - Math.round(var5 * 0.11F);
      int l = Math.round(f) - j / 2;

      for (int i1 = 0; i1 < j; i1++) {
         int j1 = Math.min(i1, j - 1 - i1) + 1;
         var0.fill(k, l + i1, k + j1, l + i1 + 1, -12961222);
      }

      hit(var3, var4, var3 + var5, var4 + var6, var9);
   }

   /** Dark grey item with a picture on the left and a white label (time, weather, players). */
    private static void dark(GuiGraphicsExtractor g, Font f, Screen s, int x, int y, int w, int h, String label, Runnable icon, float textX, Runnable r) {
        boolean hov = over(x, y, x + w, y + h);
        g.fill(x, y, x + w, y + h, 0xFF2A2A2B);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF6B6B6E);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, hov ? 0xFF5C5C5F : 0xFF4B4B4D);
        if (icon != null) icon.run();   // just the picture (a click here played every frame: the ticking)
        ZText.fit(g, f, label, textX, y + h / 2f, x + w - textX - 6, ts(s), 0xFFFFFFFF, false, false);
        hit(x, y, x + w, y + h, r);
    }

   public static void overlay(Screen s, GuiGraphicsExtractor g) {
        if (menu < 0) return;
        Font f = Minecraft.getInstance().font;
        int W = s.width, H = s.height, by = barY(s);
        int hw = Math.round(W * 0.329f), hh = Math.round(H * 0.095f), hx = Math.round(W * 0.002f);
        int ix = Math.round(W * 0.035f), iw = Math.round(W * 0.365f) - ix;
        if (menu == 0) {
            int ih = Math.round(H * 0.104f);
            String[] main = { L.t("Set World Spawn"), L.t("Teleport"), L.t("Time"), L.t("Weather") };
            for (int i = 0; i < main.length; i++) {
                int y = by - 2 - (main.length - i) * (ih + 2);
                final int k = i;
                greenHover = true;
                button(g, f, s, 0, y, Math.round(W * 0.333f), ih, main[i], i > 0, true, () -> {
                    if (k == 0) { type(s, "/setworldspawn"); menu = -1; } else open(s, k);
                });
                greenHover = false;
            }
            return;
        }
        if (menu == 1) {
            int ph = Math.round(H * 0.102f), gap = Math.round(H * 0.01f);
            int y1 = by - Math.round(H * 0.007f) - ph, y0 = y1 - gap - ph, hy = y0 - Math.round(H * 0.018f) - hh;
            header(g, f, s, hx, hy, hw, hh, L.t("Teleport"));
            pick(g, f, s, ix, y0, iw, ph, L.t("Who"), tpSub == 0, () -> tpSub = 0);
            pick(g, f, s, ix, y1, iw, ph, L.t("Where"), tpSub == 1, () -> tpSub = 1);
            // players panel on the right
            int px0 = Math.round(W * 0.368f), px1 = Math.round(W * 0.707f), py0 = hy, py1 = by - 2;
            g.fill(px0, py0, px1, py1, 0xFF2E2E2F);
            g.fill(px0 + 2, py0 + 2, px1 - 2, py1, 0xFF484849);
            int bx = px0 + Math.round(W * 0.006f), bw = px1 - Math.round(W * 0.006f) - bx, bh2 = Math.round(H * 0.106f);
            int y = py0 + Math.round(H * 0.01f);
            for (Object[] p : players()) {
                if (y + bh2 > py1) break;
                String name = (String) p[0]; Object skin = p[1];
                int fy = y, isz = Math.round(bh2 * 0.72f), fx = bx + Math.round(W * 0.012f);
                dark(g, f, s, bx, y, bw, bh2, name, () -> face(g, skin, fx, fy + (bh2 - isz) / 2, isz), fx + isz + 4, () -> {
                    if (tpSub == 0) { tpWho = name; type(s, "/tp " + name); tpSub = 1; }
                    else { type(s, "/tp " + (tpWho == null ? "@s" : tpWho) + " " + name); menu = -1; }
                });
                y += bh2 + Math.round(H * 0.006f);
            }
            return;
        }
        if (menu == 3) {
            int ih = Math.round(H * 0.096f), gap = Math.round(H * 0.015f);
            int y = by - Math.round(H * 0.009f) - WEATHER_N.length * ih - (WEATHER_N.length - 1) * gap;
            header(g, f, s, hx, y - Math.round(H * 0.017f) - hh, hw, hh, L.t("Weather"));
            for (int i = 0; i < WEATHER_N.length; i++) {
                final int k = i, iy = y, isz = Math.round(ih * 0.78f), icx = ix + Math.round(W * 0.008f);
                String c = WEATHER_C[i];
                dark(g, f, s, ix, y, iw, ih, L.t(WEATHER_N[i]), () -> icon(g, 6 + k, icx, iy + (ih - isz) / 2, isz), icx + isz + W * 0.016f,
                    () -> { type(s, "/weather " + c); menu = -1; });
                y += ih + gap;
            }
            return;
        }
        // menu == 2: hour list in a dark scrolling panel
        int px0 = Math.round(W * 0.031f), px1 = Math.round(W * 0.37f), py1 = by - 2;
        int ih = Math.round(H * 0.105f), gap = Math.round(H * 0.012f), visible = 3;
        int py0 = py1 - visible * (ih + gap) - Math.round(H * 0.006f);
        header(g, f, s, hx, py0 - Math.round(H * 0.012f) - hh, hw, hh, L.t("Time"));
        timePanel = new int[] { px0, py0, px1, py1 };
        g.fill(px0, py0, px1, py1, 0xFF2E2E2F);
        g.fill(px0 + 2, py0 + 2, px1 - 2, py1, 0xFF3F3F40);
        int maxScroll = Math.max(0, TIME_N.length - visible);
        timeScroll = Math.max(0, Math.min(timeScroll, maxScroll));
        int sbx = px1 - Math.round(W * 0.012f), sbw = Math.max(3, Math.round(W * 0.007f));
        int bx = px0 + Math.round(W * 0.006f), bw = sbx - Math.round(W * 0.004f) - bx;
        int y = py0 + Math.round(H * 0.012f);
        for (int i = timeScroll; i < TIME_N.length && i < timeScroll + visible; i++) {
            final int k = i, iy = y, isz = Math.round(ih * 0.76f), icx = bx + Math.round(W * 0.008f), v = TIME_T[i];
            dark(g, f, s, bx, y, bw, ih, L.t(TIME_N[i]), () -> icon(g, k, icx, iy + (ih - isz) / 2, isz), icx + isz + W * 0.016f,
                () -> { type(s, "/time set " + v); menu = -1; });
            y += ih + gap;
        }
        // scrollbar
        int track = py1 - py0 - Math.round(H * 0.02f), ty = py0 + Math.round(H * 0.01f);
        int thumb = Math.max(8, track * visible / TIME_N.length), tpos = maxScroll == 0 ? 0 : (track - thumb) * timeScroll / maxScroll;
        g.fill(sbx, ty + tpos, sbx + sbw, ty + tpos + thumb, 0xFF8B8B8D);
        g.fill(sbx, ty + tpos, sbx + sbw - 1, ty + tpos + thumb - 1, 0xFFC6C6C8);
    }

   /** Mouse wheel over the hour list. */
    public static boolean scroll(double x, double y, double amount) {
        if (menu != 2 || timePanel == null) return false;
        if (x < timePanel[0] || x >= timePanel[2] || y < timePanel[1] || y >= timePanel[3]) return false;
        timeScroll += amount > 0 ? -1 : 1;
        return true;
    }

   // ---------- small pictures: 0..5 times of day, 6..8 weather ----------
    private static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int gg = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bb = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | gg << 8 | bb;
    }

   private static void icon(GuiGraphicsExtractor g, int kind, int x, int y, int size) {
        float u = size / 16f;
        int[][] sky = { {0xFF5F7BC7, 0xFFF2DFA6}, {0xFF2F7FE0, 0xFFBFE2FF}, {0xFF3C8FF0, 0xFFD6EEFF}, {0xFFE0734A, 0xFFF7C16B},
                        {0xFF0B1433, 0xFF25356B}, {0xFF050812, 0xFF141E40}, {0xFF4E9BEF, 0xFFCFE8FF}, {0xFF6F7479, 0xFFB3B8BC}, {0xFF23262B, 0xFF5A5F66} };
        for (int r = 0; r < 16; r++) {
            int c = mix(sky[kind][0], sky[kind][1], r / 15f);
            g.fill(x, Math.round(y + r * u), x + size, Math.round(y + (r + 1) * u), c);
        }
                switch (kind) {
            case 0 -> { box(g, x, y, u, 5, 8, 6, 6, 0xFFFFF6D0); box(g, x, y, u, 6, 9, 4, 4, 0xFFFFFFFF); box(g, x, y, u, 0, 14, 16, 2, 0xFF6B4A2B); box(g, x, y, u, 2, 12, 4, 3, 0xFF2E3B22); }
            case 1 -> { box(g, x, y, u, 4, 3, 8, 8, 0xFFE9F6FF); box(g, x, y, u, 5, 4, 6, 6, 0xFFFFFFFF); box(g, x, y, u, 0, 15, 16, 1, 0xFF5FA04A); box(g, x, y, u, 1, 13, 2, 2, 0xFF7FB06A); }
            case 2 -> { box(g, x, y, u, 5, 1, 7, 7, 0xFFE9F6FF); box(g, x, y, u, 6, 2, 5, 5, 0xFFFFFFFF); box(g, x, y, u, 0, 0, 1, 16, 0xFFFFFFFF); box(g, x, y, u, 14, 13, 2, 3, 0xFFDDE6EE); }
            case 3 -> { box(g, x, y, u, 5, 10, 6, 5, 0xFFFFE08A); box(g, x, y, u, 6, 11, 4, 3, 0xFFFFF4C8); box(g, x, y, u, 0, 15, 16, 1, 0xFF4A2E25); }
            case 4 -> { box(g, x, y, u, 9, 4, 4, 4, 0xFFE6E9F0); box(g, x, y, u, 2, 2, 1, 1, 0xFFFFFFFF); box(g, x, y, u, 5, 9, 1, 1, 0xFFFFFFFF); box(g, x, y, u, 12, 11, 1, 1, 0xFFFFFFFF); }
            case 5 -> { box(g, x, y, u, 6, 1, 4, 4, 0xFFD9DDE6); box(g, x, y, u, 2, 7, 1, 1, 0xFFFFFFFF); box(g, x, y, u, 12, 5, 1, 1, 0xFFFFFFFF); box(g, x, y, u, 9, 12, 1, 1, 0xFFFFFFFF); }
            case 6 -> { box(g, x, y, u, 6, 2, 4, 4, 0xFFFFFFFF); for (int i = 0; i < 5; i++) { box(g, x, y, u, i, 15 - i, 1, i + 1, 0xFFEFF4F8); box(g, x, y, u, 15 - i, 11 + i, 1, 5 - i, 0xFFDCE4EA); } }
            case 7 -> { box(g, x, y, u, 3, 5, 9, 5, 0xFF8D9297); box(g, x, y, u, 5, 3, 5, 3, 0xFF9DA2A6); for (int i = 0; i < 6; i++) box(g, x, y, u, 1 + i * 3 % 14, 2 + i * 5 % 13, 1, 2, 0xFF3D7BE0); }
            case 8 -> { int[][] bolt = { {9,1},{8,2},{7,3},{6,4},{7,5},{8,5},{7,6},{6,7},{5,8},{4,9} }; for (int[] b : bolt) box(g, x, y, u, b[0], b[1], 2, 2, 0xFFFFFFFF);
                        for (int i = 0; i < 6; i++) box(g, x, y, u, 2 + i * 5 % 13, 4 + i * 7 % 11, 1, 2, 0xFF3D7BE0); box(g, x, y, u, 0, 13, 16, 3, 0xFFCDD3DA); }
            default -> {}
        }
    }

   private static void box(GuiGraphicsExtractor g, int x, int y, float u, int gx, int gy, int gw, int gh, int col) {
        g.fill(Math.round(x + gx * u), Math.round(y + gy * u), Math.round(x + (gx + gw) * u), Math.round(y + (gy + gh) * u), col);
    }

   private static void face(GuiGraphicsExtractor var0, Object var1, int var2, int var3, int var4) {
      var0.fill(var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var4 + 1, -15527149);

      try {
         if (!faceTried) {
            faceTried = true;
            Class oclass = Class.forName("net.minecraft.client.gui.components.PlayerFaceExtractor");

            for (Method method : oclass.getMethods()) {
               if (method.getName().equals("extractRenderState")
                  && method.getParameterCount() == 5
                  && method.getParameterTypes()[1].getSimpleName().equals("PlayerSkin")) {
                  faceMethod = method;
               }
            }
         }

         if (faceMethod != null && var1 != null) {
            faceMethod.invoke(null, var0, var1, var2, var3, var4);
            return;
         }
      } catch (Throwable throwable) {
         if (faceMethod != null) {
            System.out.println("[Orevista/Chat] face " + throwable);
         }

         faceMethod = null;
      }

      var0.fill(var2, var3, var2 + var4, var3 + var4, -7697782);
      float f = var4 / 8.0F;
      var0.fill(Math.round(var2 + f), Math.round(var3 + 4.0F * f), Math.round(var2 + 2.0F * f), Math.round(var3 + 5.0F * f), -1);
      var0.fill(Math.round(var2 + 6.0F * f), Math.round(var3 + 4.0F * f), Math.round(var2 + 7.0F * f), Math.round(var3 + 5.0F * f), -1);
   }

   /** Online players as { name, PlayerSkin }. */
    private static List<Object[]> players() {
        List<Object[]> out = new ArrayList<>();
        try {
            Minecraft mc = Minecraft.getInstance();
            Object conn = mc.getClass().getMethod("getConnection").invoke(mc);
            java.util.Collection<?> list = (java.util.Collection<?>) conn.getClass().getMethod("getOnlinePlayers").invoke(conn);
            for (Object info : list) {
                Object prof = info.getClass().getMethod("getProfile").invoke(info);
                Object name = null, skin = null;
                for (String m : new String[] { "name", "getName" }) { try { name = prof.getClass().getMethod(m).invoke(prof); break; } catch (Throwable ignored) {} }
                try { skin = info.getClass().getMethod("getSkin").invoke(info); } catch (Throwable ignored) {}
                if (name != null) out.add(new Object[] { String.valueOf(name), skin });
            }
        } catch (Throwable ignored) {}
        return out;
    }

   // ---------- command suggestions: vanilla draws them for a text box at the very bottom; lift them above our bar ----------
    public static int suggestShift(Screen s) { return barY(s) - (s.height - 14) - 2; }

   public static void suggestRender(Screen var0, Object var1, GuiGraphicsExtractor var2, int var3, int var4) {
      ZChatInput.suggestRender(var0, var1, var2, var3, var4);
   }

   public static boolean suggestClick(Screen var0, Object var1, Object var2) {
      return ZChatInput.suggestClick(var0, var1, var2);
   }

   public static boolean click(Screen var0, double var1, double var3) {
      for (int i = boxes.size() - 1; i >= 0; i--) {
         int[] aint = boxes.get(i);
         if (var1 >= aint[0] && var1 < aint[2] && var3 >= aint[1] && var3 < aint[3]) {
            ZSound.click();
            actions.get(i).run();
            return true;
         }
      }

      if (KxChatClick.click(var0, var1, var3)) {
         return true;
      } else {
         if (menu >= 0 && var3 < barY(var0)) {
            menu = -1;
         }

         return false;
      }
   }

   public static boolean menuOpen() { return menu >= 0; }

   public static void closeMenu() { menu = -1; }

   static void run(Screen s, String command) {
        try { ((net.minecraft.client.gui.screens.ChatScreen) s).handleChatInput(command, true); }
        catch (Throwable t) { System.out.println("[Orevista/Chat] command " + t); }
    }

   static void type(Screen s, String text) {
        Object in = input(s);
        if (in == null) return;
        call(in, "setValue", String.class, text);
        call(in, "setFocused", boolean.class, true);
    }

   static void send(Screen s) {
        String v = value(s).trim();
        if (v.isEmpty()) return;
        run(s, v);
        type(s, "");
    }

   static void close(Screen s) {
        try { s.onClose(); } catch (Throwable t) { Minecraft.getInstance().gui.setScreen(null); }
    }

   static void openSettings(Screen s) {
        ZSettings z = new ZSettings(s);
        z.openTab(ZSettings.CHAT);
        Minecraft.getInstance().gui.setScreen(z);
    }

   /** New "screen height" for the chat drawing so its bottom sits right under the visible messages at the top. */
    public static int hudHeight(Object chat, int guiHeight, int ticks) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.gui != null && mc.gui.screen() != null) return guiHeight;
            if (lines == null) { lines = chat.getClass().getDeclaredField("trimmedMessages"); lines.setAccessible(true); }
            List<?> l = (List<?>) lines.get(chat);
            int count = 0;
            int perPage = (int) chat.getClass().getMethod("getLinesPerPage").invoke(chat);
            for (Object line : l) {
                if (count >= perPage) break;
                if (addedTime == null) { addedTime = line.getClass().getMethod("addedTime"); addedTime.setAccessible(true); }
                int at = ((Number) addedTime.invoke(line)).intValue();
                if (ticks - at < 200) count++; else break;
            }
            if (count == 0) return guiHeight;
            Object opts = mc.getClass().getField("options").get(mc);
            Object sp = opts.getClass().getMethod("chatLineSpacing").invoke(opts);
            double spacing = ((Number) sp.getClass().getMethod("get").invoke(sp)).doubleValue();
            double scale = ((Number) chat.getClass().getMethod("getScale").invoke(chat)).doubleValue();
            int lineH = (int) (9.0 * (spacing + 1.0));
            int h = (int) Math.ceil(count * lineH * scale);
            return Math.min(guiHeight, 40 + 6 + h);
        } catch (Throwable t) { return guiHeight; }
    }

   public static void tick(Minecraft mc) {
        if (!ZPrefs.chatEnter) { enterWasDown = false; return; }
        boolean down;
        try {
            Class<?> ic = Class.forName("com.mojang.blaze3d.platform.InputConstants");
            Object win = mc.getClass().getMethod("getWindow").invoke(mc);
            down = false;
            for (Method m : ic.getMethods()) {
                if (!m.getName().equals("isKeyDown") || m.getParameterCount() != 2) continue;
                down = (boolean) m.invoke(null, win, ZKeys.ENTER) || (boolean) m.invoke(null, win, ZKeys.KP_ENTER);
                break;
            }
            if (!down) for (Method m : ic.getMethods())
                if (m.getName().equals("isKeyDown") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == int.class) {
                    down = (boolean) m.invoke(null, ZKeys.ENTER) || (boolean) m.invoke(null, ZKeys.KP_ENTER);
                    break;
                }
        } catch (Throwable t) { return; }
        boolean pressed = down && !enterWasDown;
        enterWasDown = down;
        if (!pressed || mc.player == null || mc.gui == null || mc.gui.screen() != null) return;
        try {
            Class<?> cm = Class.forName("net.minecraft.client.gui.components.ChatComponent$ChatMethod");
            Object message = cm.getField("MESSAGE").get(null);
            mc.gui.getClass().getMethod("openChatScreen", cm).invoke(mc.gui, message);
        } catch (Throwable t) { System.out.println("[Orevista/Chat] enter " + t); }
    }
}
