package dev.bedrockui;

public final class LogoAnim {
   public static volatile boolean active;
   private static volatile long start = System.currentTimeMillis();

   private LogoAnim() {
   }

   public static void restart() {
      start = System.currentTimeMillis();
   }

   public static float offsetY() {
      if (!BpConfig.animations) {
         return 0.0F;
      } else {
         float f = (float)(System.currentTimeMillis() - start) / 1000.0F;
         float f1 = Math.min(1.0F, f / 0.7F);
         float f2 = 1.70158F;
         float f3 = f1 - 1.0F;
         float f4 = 1.0F + (f2 + 1.0F) * f3 * f3 * f3 + f2 * f3 * f3;
         float f5 = -(1.0F - f4) * 70.0F;
         float f6 = f1 >= 1.0F ? (float)Math.sin((f - 0.7F) * 1.4F) * 1.6F : 0.0F;
         return f5 + f6;
      }
   }
}
