package dev.bedrockui.menu;

import java.lang.reflect.Field;

public final class ZStoreLog {
   private ZStoreLog() {
   }

   private static Object field(Object var0, String var1) throws Exception {
      Field field = var0.getClass().getDeclaredField(var1);
      field.setAccessible(true);
      return field.get(var0);
   }

   public static void log(Object var0, Object var1, Throwable var2) {
      try {
         String s = "?";

         try {
            Object object = field(var0, "name");
            Object object1 = field(var0, "slug");
            Object object2 = field(var0, "id");
            s = object + " (" + (object1 != null ? object1 : object2) + ")";
         } catch (Throwable throwable) {
         }

         if (var2 != null) {
            Throwable throwable2 = var2.getCause() != null ? var2.getCause() : var2;
            System.out.println("[Bedrocky/Hotwire] " + s + " -> error " + throwable2);
            throwable2.printStackTrace(System.out);
         } else {
            System.out.println("[Bedrocky/Hotwire] " + s + " -> " + var1);
         }
      } catch (Throwable throwable1) {
      }
   }
}
