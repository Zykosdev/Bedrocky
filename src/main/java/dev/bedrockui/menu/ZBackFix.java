package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.screens.Screen;

public final class ZBackFix {
   private static Field parentF;
   private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

   private ZBackFix() {
   }

   public static Screen exitTo(Screen var0) {
      if (var0 instanceof ZPlay) {
         try {
            if (parentF == null) {
               parentF = ZPlay.class.getDeclaredField("parent");
               parentF.setAccessible(true);
            }

            if (parentF.get(var0) instanceof Screen screen) {
               return screen;
            }
         } catch (Throwable throwable) {
         }
      }

      return var0;
   }

   static boolean safeToRedraw(Screen var0) {
      String s = var0.getClass().getName();
      return FAILED.contains(s) ? false : s.startsWith("dev.bedrockui.menu.") || s.startsWith("com.terraformersmc.modmenu.");
   }
}
