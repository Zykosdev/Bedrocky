package dev.bedrockui.menu;

import dev.bedrockui.BpConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZHudShift {
   private static int depth;

   private ZHudShift() {
   }

   public static int elementOffset() {
      return depth > 0 ? 0 : BpConfig.hudOffsetY;
   }

   public static boolean begin(GuiGraphicsExtractor var0) {
      depth++;
      ZOwnSkin.tick();
      int i = BpConfig.hudOffsetY;
      if (i == 0) {
         return false;
      } else {
         var0.pose().pushMatrix();
         var0.pose().translate(0.0F, -i);
         return true;
      }
   }

   public static void end(GuiGraphicsExtractor var0, boolean var1) {
      depth = Math.max(0, depth - 1);
      if (var1) {
         var0.pose().popMatrix();
      }
   }
}
