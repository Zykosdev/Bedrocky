package dev.bedrockui.menu;

import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZShot2 {
   static final long TOAST_AT = 1650L;
   static final long TOAST_SLIDE = 260L;
   static final long TOAST_STAY = 4200L;
   private static long start = -1L;
   private static boolean shutter;
   private static boolean pop;
   private static Method toastM;

   private ZShot2() {
   }

   public static void onGrab() {
      if (ZPrefs.shotFx) {
         start = System.currentTimeMillis();
         shutter = false;
         pop = false;
      }
   }

   static boolean flashing() {
      return start > 0L && System.currentTimeMillis() - start < 1700L;
   }

   private static float smooth(float var0) {
      var0 = Math.max(0.0F, Math.min(1.0F, var0));
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private static float ease(float var0) {
      var0 = Math.max(0.0F, Math.min(1.0F, var0));
      return 1.0F - (1.0F - var0) * (1.0F - var0) * (1.0F - var0);
   }

   static int layer(long var0) {
      if (var0 < 0L) {
         return 0;
      } else {
         float f;
         float f1;
         if (var0 < 300L) {
            f = smooth((float)var0 / 300.0F);
            f1 = 1.0F;
         } else if (var0 < 700L) {
            f = 1.0F - 0.03F * (float)(var0 - 300L) / 400.0F;
            f1 = 1.0F;
         } else if (var0 < 1470L) {
            float f2 = smooth((float)(var0 - 700L) / 770.0F);
            f1 = 1.0F - f2;
            f = 0.97F + -0.35000002F * f2;
         } else {
            if (var0 >= 1700L) {
               return 0;
            }

            f1 = 0.0F;
            f = 0.62F * (1.0F - smooth((float)(var0 - 1470L) / 230.0F));
         }

         int j = Math.round(f1 * 255.0F);
         int i = Math.round(f * 255.0F);
         return i << 24 | j << 16 | j << 8 | j;
      }
   }

   static float toastShown(long var0) {
      long i = var0 - 1650L;
      if (i < 0L) {
         return 0.0F;
      } else if (i < 260L) {
         return ease((float)i / 260.0F);
      } else if (i < 4460L) {
         return 1.0F;
      } else {
         return i < 4720L ? 1.0F - ease((float)(i - 260L - 4200L) / 260.0F) : -1.0F;
      }
   }

   private static void toast(GuiGraphicsExtractor var0, int var1, int var2, float var3) {
      try {
         if (toastM == null) {
            toastM = ZShotFx.class.getDeclaredMethod("toast", GuiGraphicsExtractor.class, int.class, int.class, float.class);
            toastM.setAccessible(true);
         }

         toastM.invoke(null, var0, var1, var2, var3);
      } catch (Throwable throwable) {
      }
   }

   public static void draw(GuiGraphicsExtractor var0) {
      if (start >= 0L) {
         long i = System.currentTimeMillis() - start;
         if (!shutter && i >= 250L) {
            shutter = true;
            ZToasts.play("ui.screenshot");
         }

         if (!pop && i >= 1650L) {
            pop = true;
            ZToasts.play("ui.screenshot_toast");
         }

         int j = var0.guiWidth();
         int k = var0.guiHeight();
         int l = layer(i);
         if (l != 0) {
            var0.fill(0, 0, j, k, l);
         }

         float f = toastShown(i);
         if (f < 0.0F) {
            start = -1L;
         } else if (f > 0.0F) {
            toast(var0, j, k, f);
         }
      }
   }

   public static void preview(GuiGraphicsExtractor var0, int var1, int var2, long var3) {
      int i = layer(var3);
      if (i != 0) {
         var0.fill(0, 0, var1, var2, i);
      }

      float f = toastShown(var3);
      if (f > 0.0F) {
         toast(var0, var1, var2, f);
      }
   }
}
