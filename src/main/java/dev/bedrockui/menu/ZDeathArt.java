package dev.bedrockui.menu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZDeathArt {
   private ZDeathArt() {
   }

   private static boolean pic(GuiGraphicsExtractor var0, String var1, float var2, float var3, float var4, float var5) {
      ZFriends.Tex zfriends$tex = BundledIcons.get(var1);
      if (zfriends$tex != null && zfriends$tex.h() > 0) {
         float f = var4 * var5;
         float f1 = f * zfriends$tex.w() / zfriends$tex.h();
         int i = Math.round(var2 - f1 / 2.0F);
         int j = Math.round(var3 - f / 2.0F);
         ZPlay.drawTexture(var0, zfriends$tex.id(), i, j, Math.max(1, Math.round(f1)), Math.max(1, Math.round(f)));
         return true;
      } else {
         return false;
      }
   }

   private static float uy(GuiGraphicsExtractor var0) {
      return var0.guiHeight() / 270.0F;
   }

   public static void draw(GuiGraphicsExtractor var0, Font var1, String var2, float var3, float var4, float var5, int var6, boolean var7, boolean var8) {
      if (!var7 || !"YOU DIED!".equals(var2) || !pic(var0, "death-title", var3, var4, 11.5F, uy(var0))) {
         ZText.draw(var0, var1, var2, var3, var4, var5, var6, var7, var8);
      }
   }

   static void button(
      ZB var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, String[] var7, int var8, boolean var9, Runnable var10
   ) {
      if ("RESPAWN".equals(var6) && BundledIcons.get("death-respawn") != null) {
         var0.button(var1, var2, var3, var4, var5, "", var7, var8, var9, var10);
         pic(var1, "death-respawn", (var2 + var4) / 2.0F, var0.midY(var3, var5) + 0.5F * var0.uy(), 8.0F, var0.uy());
      } else {
         var0.button(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10);
      }
   }
}
