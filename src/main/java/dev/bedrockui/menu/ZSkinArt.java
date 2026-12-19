package dev.bedrockui.menu;

import java.awt.image.BufferedImage;

public final class ZSkinArt {
   static ZFriends.Tex upload(BufferedImage var0, String var1) {
      paint(var0);
      return ZFriends.upload(var0, var1);
   }

   static void paint(BufferedImage var0) {
      int[][] aint = new int[][]{{0, 0, 8, 8, 8}, {16, 16, 8, 12, 4}, {40, 16, 4, 12, 4}, {32, 48, 4, 12, 4}, {0, 16, 4, 12, 4}, {16, 48, 4, 12, 4}};

      for (int[] aint1 : aint) {
         int i = aint1[0];
         int j = aint1[1];
         int k = aint1[2];
         int l = aint1[3];
         int i1 = aint1[4];
         face(var0, i + i1, j, k, i1, 1.05F);
         face(var0, i + i1 + k, j, k, i1, 0.75F);
         face(var0, i, j + i1, i1, l, 0.9F);
         face(var0, i + i1, j + i1, k, l, 1.0F);
         face(var0, i + i1 + k, j + i1, i1, l, 0.9F);
         face(var0, i + 2 * i1 + k, j + i1, k, l, 0.95F);
      }
   }

   private static void face(BufferedImage var0, int var1, int var2, int var3, int var4, float var5) {
      for (int i = 0; i < var3; i++) {
         for (int j = 0; j < var4; j++) {
            float f = var5;
            if (i == 0 || j == var4 - 1 || i == var3 - 1) {
               f = var5 * 0.93F;
            }

            shade(var0, var1 + i, var2 + j, f * 0.84F);
         }
      }
   }

   private static void shade(BufferedImage var0, int var1, int var2, float var3) {
      int i = var0.getRGB(var1, var2);
      int j = Math.min(255, Math.round((i >> 16 & 0xFF) * var3));
      int k = Math.min(255, Math.round((i >> 8 & 0xFF) * var3));
      int l = Math.min(255, Math.round((i & 0xFF) * var3));
      var0.setRGB(var1, var2, i & 0xFF000000 | j << 16 | k << 8 | l);
   }
}
