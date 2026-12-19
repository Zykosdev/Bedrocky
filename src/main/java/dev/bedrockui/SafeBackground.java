package dev.bedrockui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class SafeBackground {
   private SafeBackground() {
   }

   public static void extractBackground(Screen var0, GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      try {
         var0.extractBackground(var1, var2, var3, var4);
      } catch (IllegalStateException illegalstateexception) {
      }
   }

   public static void noBackdrop(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
   }
}
