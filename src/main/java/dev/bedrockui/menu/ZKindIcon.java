package dev.bedrockui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZKindIcon {
   private ZKindIcon() {
   }

   public static void drawIcon(GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5) {
      if (var1 != ZEdit.IC_PACK && var1 != ZSettings.IC_PACKS && var1 != ZSettings.IC_VIDEO && var1 != ZEdit.IC_ADV) {
         ZPlay.drawIcon(var0, var1, var2, var3, var4, var5);
      } else {
         KxFx.kindIcon(var0, var1, var2, var3, var4, var5);
      }
   }
}
