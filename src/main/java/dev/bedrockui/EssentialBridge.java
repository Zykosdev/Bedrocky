package dev.bedrockui;

import java.lang.reflect.Method;

public final class EssentialBridge {
   private EssentialBridge() {
   }

   private static Class<?> cls(String var0) throws ClassNotFoundException {
      try {
         return Class.forName(var0);
      } catch (ClassNotFoundException classnotfoundexception) {
         return Class.forName(var0, true, Thread.currentThread().getContextClassLoader());
      }
   }

   public static boolean openWardrobe() {
      try {
         Class oclass = cls("gg.essential.util.GuiEssentialPlatform");
         Object object = oclass.getField("Companion").get(null);
         Object object1 = object.getClass().getMethod("getPlatform").invoke(object);
         Class oclass1 = cls("gg.essential.gui.wardrobe.ItemId");
         Method method = oclass.getMethod("openWardrobe$default", oclass, oclass1, int.class, Object.class);
         method.invoke(null, object1, null, 1, null);
         return true;
      } catch (Throwable throwable) {
         return false;
      }
   }
}
