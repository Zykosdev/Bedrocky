package dev.bedrockui.menu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class ZHotbarCompat {
   private static volatile Boolean vcraft;

   private ZHotbarCompat() {
   }

   public static boolean vcraft() {
      Boolean obool = vcraft;
      if (obool == null) {
         try {
            obool = FabricLoader.getInstance().isModLoaded("vcraft-reborn");
         } catch (Throwable throwable) {
            obool = Boolean.FALSE;
         }

         vcraft = obool;
      }

      return obool;
   }

   public static boolean replaceHotbar() {
      return ZPrefs.hotbar && !vcraft();
   }

   public static boolean sprite(GuiGraphicsExtractor var0, Identifier var1, int var2, int var3, int var4, int var5) {
      if (ZPrefs.hotbar && var1 != null && vcraft()) {
         String s = var1.getPath();
         if (!s.startsWith("hud/hotbar")) {
            return false;
         } else {
            try {
               if (ZImmersive.active()) {
                  return false;
               }

               if (s.equals("hud/hotbar")) {
                  if (!ZBrUi.image(var0, "hotbar_start_cap", var2, var3, 1, var5)) {
                     return false;
                  }

                  for (int i = 0; i < 9; i++) {
                     ZBrUi.image(var0, "hotbar_" + i, var2 + 1 + i * 20, var3, 20, var5);
                  }

                  ZBrUi.image(var0, "hotbar_end_cap", var2 + 181, var3, 1, var5);
                  return true;
               }

               if (s.equals("hud/hotbar_selection")) {
                  return ZBrUi.image(var0, "selected_hotbar_slot", var2, var3, 24, 24);
               }
            } catch (Throwable throwable) {
            }

            return false;
         }
      } else {
         return false;
      }
   }
}
