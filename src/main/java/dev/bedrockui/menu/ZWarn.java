package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZWarn {
   private static Object prompt;
   private static Runnable after;
   private static Object owner;
   private static long shownAt;
   private static int[][] boxes = new int[2][];
   private static Method installM;

   private ZWarn() {
   }

   private static Object api() throws Exception {
      return Class.forName("dev.moon.hotwire.api.HotwireApi").getMethod("getInstance").invoke(null);
   }

   static Object warning() {
      try {
         return ZHot.call(api(), "findDownloadsWarning");
      } catch (Throwable throwable) {
         return null;
      }
   }

   static boolean active() {
      if (prompt == null) {
         return false;
      } else if (owner != Minecraft.getInstance().gui.screen()) {
         prompt = null;
         after = null;
         return false;
      } else {
         return true;
      }
   }

   static boolean ask(Runnable var0) {
      Object object = warning();
      if (object == null) {
         return false;
      } else {
         prompt = object;
         after = var0;
         owner = Minecraft.getInstance().gui.screen();
         shownAt = System.currentTimeMillis();
         return true;
      }
   }

   public static boolean gate(Object var0, Object var1) {
      return ask(() -> {
         try {
            if (installM == null) {
               installM = var0.getClass().getDeclaredMethod("install", var1.getClass());
               installM.setAccessible(true);
            }

            installM.invoke(var0, var1);
         } catch (Throwable throwable) {
            System.out.println("[Bedrocky/Hotwire] install after notice: " + throwable);
         }
      });
   }

   private static String str(String var0, String var1) {
      try {
         Object object = ZHot.call(prompt, var0);
         return object != null && !String.valueOf(object).isBlank() ? String.valueOf(object) : var1;
      } catch (Throwable throwable) {
         return var1;
      }
   }

   private static int waitLeft() {
      try {
         int i = (Integer)ZHot.call(prompt, "getWaitSeconds");
         long j = i * 1000L - (System.currentTimeMillis() - shownAt);
         return j <= 0L ? 0 : (int)((j + 999L) / 1000L);
      } catch (Throwable throwable) {
         return 0;
      }
   }

   public static void render(GuiGraphicsExtractor var0, int var1, int var2) {
      if (active()) {
         Font font = Minecraft.getInstance().font;
         int i = var0.guiWidth();
         int j = var0.guiHeight();
         float f = j / 270.0F;
         int k = Math.max(1, Math.round(f));
         var0.fill(0, 0, i, j, -1073741824);
         int l = Math.round(290.0F * f);
         int i1 = Math.round(200.0F * f);
         int j1 = (i - l) / 2;
         int k1 = (j - i1) / 2;
         int l1 = j1 + l;
         int i2 = k1 + i1;
         var0.fill(j1, k1, l1, i2, -16777216);
         var0.fill(j1 + k, k1 + k, l1 - k, i2 - k, -1);
         var0.fill(j1 + 3 * k, k1 + 3 * k, l1 - k, i2 - k, -11184811);
         var0.fill(j1 + 3 * k, k1 + 3 * k, l1 - 3 * k, i2 - 3 * k, -3750202);
         ZText.fit(var0, font, str("getTitle", "Hotwire"), (j1 + l1) / 2.0F, k1 + 11.0F * f, l - 20.0F * f, ZText.crisp(f), -11776948, true, false);
         int j2 = j1 + Math.round(7.0F * f);
         int k2 = l1 - Math.round(7.0F * f);
         int l2 = k1 + Math.round(20.0F * f);
         int i3 = i2 - Math.round(7.0F * f);
         var0.fill(j2 - k, l2 - k, k2 + k, i3 + k, -13027015);
         var0.fill(j2, l2, k2, i3, -14606047);
         float f1 = ZText.crisp(0.75F * f);
         float f2 = k2 - j2 - 14.0F * f;
         float f3 = l2 + 8.0F * f;
         float f4 = i3 - 34.0F * f;

         try {
            Object object = ZHot.call(prompt, "getLines");
            if (object instanceof List) {
               for (Object object1 : (List)object) {
                  for (String s : ZText.wrap(font, String.valueOf(object1), f2, f1)) {
                     if (f3 < f4) {
                        ZText.draw(var0, font, s, j2 + 7.0F * f, f3, f1, -1, false, false);
                     }

                     f3 += 9.0F * f;
                  }

                  f3 += 3.0F * f;
               }
            }
         } catch (Throwable throwable) {
         }

         int k4 = i3 - Math.round(6.0F * f);
         int l4 = k4 - Math.round(24.0F * f);
         int i5 = (j2 + k2) / 2;
         boxes[0] = new int[]{j2 + Math.round(6.0F * f), l4, i5 - Math.round(3.0F * f), k4};
         boxes[1] = new int[]{i5 + Math.round(3.0F * f), l4, k2 - Math.round(6.0F * f), k4};
         int j5 = waitLeft();
         String s1 = str("getAcceptText", L.t("Accept")) + (j5 > 0 ? " (" + j5 + ")" : "");
         String[] astring = new String[]{L.t("Cancel"), s1};

         for (int j3 = 0; j3 < 2; j3++) {
            int[] aint = boxes[j3];
            boolean flag = j3 == 1 && j5 > 0;
            boolean flag1 = !flag && var1 >= aint[0] && var1 < aint[2] && var2 >= aint[1] && var2 < aint[3];
            var0.fill(aint[0], aint[1], aint[2], aint[3], flag1 ? -1 : -15592942);
            int k3 = aint[0] + k;
            int l3 = aint[1] + k;
            int i4 = aint[2] - k;
            int j4 = aint[3] - k;
            var0.fill(k3, l3, i4, j4, flag1 ? -14248440 : -3750202);
            var0.fill(k3, l3, i4, l3 + k, flag1 ? -14291700 : -592138);
            var0.fill(k3, l3, k3 + k, j4, flag1 ? -14291700 : -592138);
            var0.fill(k3, j4 - k, i4, j4, flag1 ? -16426496 : -10197916);
            var0.fill(i4 - k, l3, i4, j4, flag1 ? -16426496 : -10197916);
            if (flag) {
               var0.fill(aint[0], aint[1], aint[2], aint[3], 1711276032);
            }

            ZText.fit(
               var0,
               font,
               astring[j3],
               (aint[0] + aint[2]) / 2.0F,
               (aint[1] + aint[3]) / 2.0F,
               aint[2] - aint[0] - 6.0F * f,
               ZText.crisp(f),
               flag1 ? -1 : -11776948,
               true,
               false
            );
         }
      }
   }

   public static boolean clicked(Object var0) {
      if (!active()) {
         return false;
      } else {
         try {
            Class oclass = var0.getClass();
            double d0 = (Double)oclass.getMethod("x").invoke(var0);
            double d1 = (Double)oclass.getMethod("y").invoke(var0);
            if (in(boxes[0], d0, d1)) {
               click();
               prompt = null;
               after = null;
            } else if (in(boxes[1], d0, d1) && waitLeft() == 0) {
               click();
               Object object = prompt;
               Runnable runnable = after;
               prompt = null;
               after = null;
               ZHot.direct(object, "accept");
               if (runnable != null) {
                  runnable.run();
               }
            }
         } catch (Throwable throwable) {
            System.out.println("[Bedrocky/Hotwire] notice: " + throwable);
            prompt = null;
         }

         return true;
      }
   }

   private static boolean in(int[] var0, double var1, double var3) {
      return var0 != null && var1 >= var0[0] && var1 < var0[2] && var3 >= var0[1] && var3 < var0[3];
   }

   private static void click() {
      try {
         ZSound.click();
      } catch (Throwable throwable) {
      }
   }
}
