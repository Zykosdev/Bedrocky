package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.List;

final class KxRealmFit {
   private static final String HEAD = "A SERVER FOR YOU AND YOUR FRIENDS";
   private static final String BODY = "Run your own Minecraft server with your rules! Members play free, even when you're not there.";
   private static Method wrap;

   private KxRealmFit() {
   }

   private static int lines(Object var0, String var1, float var2, float var3) throws Exception {
      if (wrap == null) {
         for (Method method : ZText.class.getDeclaredMethods()) {
            if (method.getName().equals("wrap") && method.getParameterCount() == 4 && method.getParameterTypes()[1] == String.class) {
               method.setAccessible(true);
               wrap = method;
               break;
            }
         }
      }

      return ((List)wrap.invoke(null, var0, var1, var2, var3)).size();
   }

   private static float lineH(float var0) {
      return Math.round(10.0F * ZText.crisp(var0) + 1.0F);
   }

   static float heading(Object var0, float var1, float var2, int var3, int var4) {
      float f = var2 * 3.5F;

      try {
         String s = ZBedrockFiles.t("A SERVER FOR YOU AND YOUR FRIENDS");
         String s1 = L.t("Run your own Minecraft server with your rules! Members play free, even when you're not there.");
         float f1 = var2 * 0.9F;
         float f2 = lines(var0, s1, var1, ZText.crisp(f1)) * lineH(f1);
         float f3 = var3 * 0.76F - var4 * 0.121999994F - f2;
         float f4 = var2 * 1.4F;

         for (float f5 = f; f5 > f4; f5 *= 0.9F) {
            float f6 = ZText.crisp(f5);
            if (lines(var0, s, var1, f6) * lineH(f5) <= f3) {
               return f5;
            }
         }

         return f4;
      } catch (Throwable throwable) {
         return f;
      }
   }
}
