package dev.bedrockui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZTileBar {
   public static void draw(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, String var5) {
      int i = ZWardrobe.rarityBar(var5);

      byte b0 = switch (var5) {
         case "Uncommon" -> 1;
         case "Rare" -> 2;
         case "Epic" -> 3;
         default -> 0;
      };
      float f = (var3 - var1) / (var3 - var1 > 4 * (var4 - var2) ? 11.0F : 4.0F);
      int j1 = (var2 + var4) / 2 - 2;
      int j = var1 + Math.round(4.0F * f) + 2;

      for (int k = 0; k < b0; k++) {
         for (int l = 0; l < 5; l++) {
            int i1 = j + k * 4 + Math.min(l, 4 - l);
            var0.fill(i1, j1 + l, i1 + 1, j1 + l + 1, i);
         }
      }
   }
}
