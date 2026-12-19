package dev.bedrockui.menu;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZModIcons {
   private static Object bedrockyAnim;

   private ZModIcons() {
   }

   public static String assetFor(String[] var0) {
      if (var0 == null) {
         return null;
      } else if (var0 == TogHover.IC_MGEAR) {
         return "general-icon";
      } else if (var0 == ZSettings.IC_VIDEO) {
         return "painting";
      } else if (var0 == TogHover.IC_FOLDER) {
         return "folder-icon";
      } else if (var0 == TogHover.IC_REFRESH) {
         return "refresh-icon";
      } else if (var0 == TogHover.IC_CHECK) {
         return "check-icon";
      } else if (var0 == TogHover.IC_UNDO) {
         return "undo-icon";
      } else if (var0 == TogHover.IC_EXIT) {
         return "exit-icon";
      } else if (var0 == TogHover.IC_MGLOBE) {
         return "play-servers";
      } else if (var0 == TogHover.IC_SLIDERS) {
         return "settings-more-icon";
      } else {
         return var0 == TogHover.IC_MPUZZLE ? "settings-mods-icon" : null;
      }
   }

   public static String orAsset(String var0, String[] var1) {
      return var0 != null ? var0 : assetFor(var1);
   }

   public static void drawIcon(GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5) {
      try {
         if (var1 == ZPlay.HEART) {
            ZFriends.Tex zfriends$tex = BundledIcons.get("hardcore-heart");
            if (zfriends$tex != null) {
               float f6 = var5 / 0.8F;
               double d2 = Math.max(0.5, ZText.guiScale());
               float f7 = var3 + var5 / 2.0F;
               float f2 = var4 + var5 / 2.0F;
               int l = (int)Math.round(Math.round((f7 - f6 / 2.0F) * d2) / d2);
               int i = (int)Math.round(Math.round((f2 - f6 / 2.0F) * d2) / d2);
               int i1 = Math.max(1, Math.round(f6));
               ZPlay.drawTexture(var0, zfriends$tex.id(), l, i, i1, i1);
               return;
            }
         }

         String s = assetFor(var1);
         ZFriends.Tex zfriends$tex1 = s == null ? null : BundledIcons.get(s);
         if (zfriends$tex1 != null) {
            float f = var5 * 0.15F / 0.7F;
            float f1 = var5 + 2.0F * f;
            double d0 = Math.max(0.5, ZText.guiScale());
            double d1 = Math.max(1L, Math.round(f1 * d0 / 24.0)) * 24.0;
            float f3 = (float)(d1 / d0);
            float f4 = var3 + var5 / 2.0F;
            float f5 = var4 + var5 / 2.0F;
            int j = (int)Math.round(Math.round((f4 - f3 / 2.0F) * d0) / d0);
            int k = (int)Math.round(Math.round((f5 - f3 / 2.0F) * d0) / d0);
            ZPlay.drawTexture(var0, zfriends$tex1.id(), j, k, Math.round(f3), Math.round(f3));
            return;
         }
      } catch (Throwable throwable) {
      }

      ZPlay.drawIcon(var0, var1, var2, var3, var4, var5);
   }

   static ZFriends.Tex animIcon(Object var0) {
      try {
         Field field = var0.getClass().getDeclaredField("id");
         field.setAccessible(true);
         if (!"orevista".equals(field.get(var0))) {
            return null;
         } else {
            if (bedrockyAnim == null) {
               bedrockyAnim = Boolean.FALSE;

               try (InputStream inputstream = ZModIcons.class.getResourceAsStream("/assets/orevista/icon.gif")) {
                  if (inputstream != null) {
                     ZStore.Anim zstore$anim = ZStore.Anim.read(inputstream.readAllBytes());
                     if (zstore$anim != null) {
                        bedrockyAnim = zstore$anim;
                     }
                  }
               }
            }

            return bedrockyAnim instanceof ZStore.Anim zstore$anim1 ? zstore$anim1.tex() : null;
         }
      } catch (Throwable throwable1) {
         return null;
      }
   }

   public static List<ZStore.Item> noLocalItems() {
      return List.of();
   }
}
