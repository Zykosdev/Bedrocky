package dev.bedrockui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class MarketRail {
   private MarketRail() {
   }

   static boolean draw(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      try {
         ZFriends.Tex zfriends$tex = BundledIcons.get("market-rail-" + var1);
         if (zfriends$tex != null && var4 > var2 && var5 > var3) {
            ZPlay.drawTexture(var0, zfriends$tex.id(), var2, var3, var4 - var2, var5 - var3);
            return true;
         } else {
            return false;
         }
      } catch (Throwable throwable) {
         return false;
      }
   }
}
