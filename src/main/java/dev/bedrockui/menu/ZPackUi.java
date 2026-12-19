package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZPackUi {
   private static String lastText;
   private static String lastName;
   private static long lastAt;
   private static Method packM;
   private static Method titleM;
   private static Method startupPaint;
   private static volatile boolean frameWanted;
   private static boolean loggedDraw;
   private static boolean loggedShown;

   private ZPackUi() {
   }

   public static void beforeReload() {
      loggedDraw = false;
      loggedShown = false;
      frameWanted = false;

      try {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.player == null) {
            return;
         }

         Path path = Path.of(System.getProperty("java.io.tmpdir"), "bedrocky_reload_frame.png");
         ZQuitFrame.reset();
         frameWanted = WorldPreview.shoot(minecraft, path, () -> {
            ZQuitFrame.load(path);
            System.out.println("[Bedrocky] reload background picture saved");
         });
         System.out.println("[Bedrocky] reload background picture " + (frameWanted ? "requested" : "could not be taken"));
      } catch (Throwable throwable) {
         frameWanted = false;
         System.out.println("[Bedrocky] reload background picture failed: " + throwable);
      }
   }

   public static void changed(Object var0, String var1, boolean var2) {
      try {
         String s = name(var0, var1);
         String s1 = String.format(var2 ? L.t("%s activated") : L.t("%s deactivated"), s);
         ZBanner.show(s1);
         lastText = s1;
         lastName = s;
         lastAt = System.currentTimeMillis();
      } catch (Throwable throwable) {
      }
   }

   private static String name(Object var0, String var1) {
      try {
         if (packM == null) {
            packM = var0.getClass().getDeclaredMethod("pack", String.class);
            packM.setAccessible(true);
            titleM = var0.getClass().getDeclaredMethod("title", Object.class);
            titleM.setAccessible(true);
         }

         Object object = packM.invoke(var0, var1);
         Object object1 = object == null ? null : titleM.invoke(null, object);
         if (object1 != null && !String.valueOf(object1).isBlank()) {
            return String.valueOf(object1);
         }
      } catch (Throwable throwable) {
      }

      String s = var1 == null ? "" : var1;
      if (s.startsWith("file/")) {
         s = s.substring(5);
      }

      return s.endsWith(".zip") ? s.substring(0, s.length() - 4) : s;
   }

   private static boolean recent() {
      return lastText != null && System.currentTimeMillis() - lastAt < 20000L;
   }

   public static boolean skipBanner(String var0) {
      return recent() && lastText.equals(var0) && System.currentTimeMillis() - lastAt > 50L;
   }

   public static boolean skipToast(Object var0) {
      if (recent() && var0 != null && lastName != null && !lastName.isBlank()) {
         if (!var0.getClass().getName().endsWith("SystemToast")) {
            return false;
         } else {
            try {
               StringBuilder stringbuilder = new StringBuilder();

               for (Class oclass = var0.getClass(); oclass != null && oclass != Object.class; oclass = oclass.getSuperclass()) {
                  for (Field field : oclass.getDeclaredFields()) {
                     if (!Modifier.isStatic(field.getModifiers())) {
                        field.setAccessible(true);
                        Object object = field.get(var0);
                        if (object != null) {
                           try {
                              Method method = object.getClass().getMethod("getString");
                              stringbuilder.append(method.invoke(object)).append('\n');
                           } catch (NoSuchMethodException nosuchmethodexception) {
                              if (object instanceof Iterable) {
                                 for (Object object1 : (Iterable)object) {
                                    stringbuilder.append(object1).append('\n');
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               String s = stringbuilder.toString().toLowerCase(Locale.ROOT);
               return s.contains(lastName.toLowerCase(Locale.ROOT)) && (s.contains("activ") || s.contains("enabled") || s.contains("disabled"));
            } catch (Throwable throwable) {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static void reloadPaint(GuiGraphicsExtractor var0, Minecraft var1, int var2, int var3, float var4, float var5, boolean var6) {
      if (!var6) {
         startup(var0, var1, var2, var3, var4, var5);
      } else {
         try {
            if (frameWanted && var4 > 0.5F) {
               boolean flag = ZQuitFrame.draw(var0, var2, var3);
               if (!loggedDraw) {
                  loggedDraw = true;
                  System.out.println("[Bedrocky] reload background picture " + (flag ? "shown" : "not ready yet"));
               }

               if (flag && !loggedShown) {
                  loggedShown = true;
                  System.out.println("[Bedrocky] reload background picture shown");
               }
            }

            box(var0, var1, var2, var3, var4);
         } catch (Throwable throwable) {
            startup(var0, var1, var2, var3, var4, var5);
         }
      }
   }

   private static void startup(GuiGraphicsExtractor var0, Minecraft var1, int var2, int var3, float var4, float var5) {
      try {
         if (startupPaint == null) {
            startupPaint = ZStartup.class
               .getDeclaredMethod("paint", GuiGraphicsExtractor.class, Minecraft.class, int.class, int.class, float.class, float.class);
            startupPaint.setAccessible(true);
         }

         startupPaint.invoke(null, var0, var1, var2, var3, var4, var5);
      } catch (Throwable throwable) {
      }
   }

   private static int a(int var0, float var1) {
      int i = var0 >>> 24;
      return Math.round(i * var1) << 24 | var0 & 16777215;
   }

   private static void box(GuiGraphicsExtractor var0, Minecraft var1, int var2, int var3, float var4) {
      float f = var3 / 270.0F;
      int i = Math.max(1, Math.round(f * 0.5F));
      var0.fill(0, 0, var2, var3, a(1929379840, var4));
      int j = Math.round(201.75F * f);
      int k = Math.round(135.75F * f);
      int l = (var2 - j) / 2;
      int i1 = Math.round(var3 / 2.0F - 1.1F * f) - k / 2;
      int j1 = l + j;
      int k1 = i1 + k;
      int l1 = Math.max(1, Math.round(1.5F * f));
      var0.fill(l - i, i1 - i, j1 + i, k1 + i, a(-14803425, var4));
      var0.fill(l, i1, j1, k1, a(-10987430, var4));
      var0.fill(l, i1, j1, k1 - l1, a(-3749942, var4));
      var0.fill(l, i1, j1, i1 + i, a(-1249810, var4));
      var0.fill(l, i1, l + i, k1 - l1, a(-1249810, var4));
      int i2 = l + Math.round(6.25F * f);
      int j2 = j1 - Math.round(6.0F * f);
      int k2 = i1 + Math.round(20.75F * f);
      int l2 = k2 + Math.round(76.75F * f);
      var0.fill(i2 - i, k2 - i, j2 + i, l2 + i, a(-7631986, var4));
      var0.fill(i2, l2, j2 + i, l2 + i, a(-986896, var4));
      var0.fill(i2, k2, j2, l2, a(-234354680, var4));
      int i3 = a(-1, var4);
      float f1 = 1.07F * f;
      float f2 = (i2 + j2) / 2.0F;
      ZText.draw(var0, var1.font, L.t("Loading resource packs"), f2, k2 + 18.0F * f, f1, i3, true, false);
      ZText.draw(var0, var1.font, L.t("This may take a few moments"), f2, k2 + 42.0F * f, f1, i3, true, false);
      byte b0 = 11;
      float f3 = 4.0F * f;
      float f4 = 2.0F * f;
      float f5 = b0 * f3 + (b0 - 1) * f4;
      float f6 = f2 - f5 / 2.0F;
      int j3 = k2 + Math.round(66.0F * f);
      double d0 = System.currentTimeMillis() / 1000.0;
      int k3 = a(-5658199, var4);

      for (int l3 = 0; l3 < b0; l3++) {
         double d1 = 0.5 + 0.5 * Math.sin(d0 * 6.0 - l3 * 0.6);
         float f7 = Math.max(0.6F * f, (float)(Math.pow(d1, 3.0) * 8.0 * f));
         int i4 = Math.round(f6 + l3 * (f3 + f4));
         int j4 = Math.round(f6 + l3 * (f3 + f4) + f3);
         var0.fill(i4, Math.round(j3 - f7), j4, j3, k3);
      }
   }
}
