package dev.bedrockui.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class HardcoreHeartFixed {
   private HardcoreHeartFixed() {
   }

   public static void draw(
      GuiGraphicsExtractor var0, Identifier var1, float var2, float var3, int var4, int var5, int var6, int var7, int var8, int var9, float var10
   ) {
      TogHover.hcHeartPulse(var0, var2, var3, var10 * 20.0F);
   }
}
