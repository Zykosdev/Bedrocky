package dev.bedrockui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZStoreArrow {
   private static final int[] STEP = new int[]{3, 2, 1, 0, 1, 2, 3};

   private ZStoreArrow() {
   }

   public static void panel(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var3, var4, var5);
      boolean flag = (var1 + var3) / 2 < var0.guiWidth() / 2;
      boolean flag1 = var5 != -9539984;
      int i = Math.max(1, Math.round(var0.guiHeight() / 270.0F));
      int j = (var1 + var3) / 2;
      int k = (var2 + var4) / 2;
      int l = j - 2 * i;
      int i1 = k - Math.round(3.5F * i);
      int j1 = flag1 ? -1 : -5197648;

      for (int k1 = 0; k1 < 7; k1++) {
         int l1 = flag ? STEP[k1] : 3 - STEP[k1];
         var0.fill(l + l1 * i, i1 + k1 * i, l + (l1 + 1) * i, i1 + (k1 + 1) * i, j1);
      }
   }

   public static void skip(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
   }
}
