package dev.bedrockui.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

final class NoBlur {
   private NoBlur() {
   }

   static boolean mainMenu() {
      try {
         Minecraft minecraft = Minecraft.getInstance();
         return minecraft != null && minecraft.player == null;
      } catch (Throwable throwable) {
         return false;
      }
   }

   static boolean bg(Screen var0, GuiGraphicsExtractor var1, float var2) {
      if (!mainMenu()) {
         return false;
      } else {
         try {
            return ZTitle.menuBackground(var0, var1, var2);
         } catch (Throwable throwable) {
            return false;
         }
      }
   }

   static void cover(Screen var0, GuiGraphicsExtractor var1, float var2) {
      bg(var0, var1, var2);
   }
}
