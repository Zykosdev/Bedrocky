package dev.bedrockui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZToggle {
   private static final int[] PAL_ON = new int[]{0, -15198183, -1249810, -723723, -3092012, -1842203, -9459881, -11630538, -1, -10987430, -8670109, -10185648};
   private static final String[] ART_ON = new String[]{
      "aaaaaaaaaaaaaabbbbbbbbbbbbbbbb",
      "aaaaaaaaaaaaaabcccccccccccccdb",
      "bbbbbbbbbbbbbbbceeeeeeeeeeeefb",
      "bgggggggggggggbceeeeeeeeeeeefb",
      "bghhhhhhhhhhhhbceeeeeeeeeeeefb",
      "bghhhhhhhhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhhhhhhhhbdfffffffffffffb",
      "bghhhhhhhhhhhhbjjjjjjjjjjjjjjb",
      "bkllllllllllllbjjjjjjjjjjjjjjb",
      "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
   };
   private static final int[] PAL_OFF = new int[]{-15198183, 0, -723723, -1249810, -1842203, -3092012, -5986905, -5131596, -7565936, -6315870, -10987430};
   private static final String[] ART_OFF = new String[]{
      "aaaaaaaaaaaaaaaabbbbbbbbbbbbbb",
      "acdddddddddddddabbbbbbbbbbbbbb",
      "aeffffffffffffdaaaaaaaaaaaaaaa",
      "aeffffffffffffdaggggggggggggha",
      "aeffffffffffffdaiiiiiiiiiiiija",
      "aeffffffffffffdaiiiiiiiiiiiija",
      "aeffffffffffffdaiiiiaaaaiiiija",
      "aeffffffffffffdaiiiaiiiiaiiija",
      "aeffffffffffffdaiiiaiiiiaiiija",
      "aeffffffffffffdaiiiaiiiiaiiija",
      "aeffffffffffffdaiiiaiiiiaiiija",
      "aeffffffffffffdaiiiiaaaaiiiija",
      "aeeeeeeeeeeeeecaiiiiiiiiiiiija",
      "akkkkkkkkkkkkkkaiiiiiiiiiiiija",
      "akkkkkkkkkkkkkkajjjjjjjjjjjjja",
      "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
   };
   public static final int W = 30;
   public static final int H = 16;

   private ZToggle() {}

   public static void draw0(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6) {
      if (!KxPatch.toggle(var0, var1, var2, var3, var4, var5, var6)) {
         String[] astring = var5 ? TogHover.zArtOn() : TogHover.zArtOff();
         int[] aint = var5 ? TogHover.zPalOn() : TogHover.zPalOff();
         float f = (var3 - var1) / 30.0F;
         float f1 = (var4 - var2) / 16.0F;

         for (int i = 0; i < 16; i++) {
            int j = var2 + Math.round(i * f1);
            int k = var2 + Math.round((i + 1) * f1);
            if (k > j) {
               String s = astring[i];
               int l = 0;

               while (l < 30) {
                  char c0 = s.charAt(l);
                  int i1 = l + 1;

                  while (i1 < 30 && s.charAt(i1) == c0) {
                     i1++;
                  }

                  int j1 = aint[c0 - 'a'];
                  if (j1 != 0) {
                     int k1 = var1 + Math.round(l * f);
                     int l1 = var1 + Math.round(i1 * f);
                     if (l1 > k1) {
                        var0.fill(k1, j, l1, k, var6 ? grey(j1) : j1);
                     }
                  }

                  l = i1;
               }
            }
         }
      }
   }

   /** The knob's face (for drawings put on it, like the heart of favourites): x0, y0, x1, y1. */
    public static int[] knob(int x0, int y0, int x1, int y1, boolean on) {
        float sx = (x1 - x0) / (float) W, sy = (y1 - y0) / (float) H;
        int a = on ? 15 : 1, b = on ? 28 : 14;
        return new int[] { x0 + Math.round(a * sx), y0 + Math.round(2 * sy), x0 + Math.round(b * sx), y0 + Math.round(12 * sy) };
    }

   private static int grey(int c) {
        int r = (c >> 16) & 255, gg = (c >> 8) & 255, b = c & 255;
        int l = Math.round((0.299f * r + 0.587f * gg + 0.114f * b) * 0.85f);
        return (c & 0xFF000000) | (l << 16) | (l << 8) | l;
    }

   public static void draw(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6) {
      TogHover.begin(var0, var1, var2, var3, var4);
      draw0(var0, var1, var2, var1 + 30, var2 + 16, var5, var6);
      TogHover.end(var0);
   }
}
