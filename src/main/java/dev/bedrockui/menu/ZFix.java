package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public final class ZFix {
   private static final List<Object[]> hidden = new ArrayList<>();
   private static Method children;
   private static Field visible;
   private static int mx;
   private static int my;
   private static float yaw;
   private static float pitch;
   private static long last;
   private static boolean ready;
   private static Field fTab;
   private static Field fFull;
   private static Field fModel;
   private static Method mGetX;
   private static Method mGetY;
   private static Method mGetW;
   private static Method mGetH;
   private static Field fHeight;

   private ZFix() {
   }

   public static float cap(Object var0, Object var1) {
      try {
         if (var1 == null || var0 == null || var0 == var1) {
            return 1.0F;
         } else if (!KxFix.menuLike(var1.getClass().getName())) {
            return 1.0F;
         } else {
            hideModels(var0);
            return 0.0F;
         }
      } catch (Throwable throwable) {
         return 1.0F;
      }
   }

   private static void hideModels(Object var0) throws Exception {
      if (children == null) {
         children = Class.forName("net.minecraft.client.gui.screens.Screen").getMethod("children");
      }

      if (visible == null) {
         visible = Class.forName("net.minecraft.client.gui.components.AbstractWidget").getField("visible");
      }

      Object object = children.invoke(var0);

      for (Object object1 : (Iterable)object) {
         if (object1 != null && object1.getClass().getName().contains("SkinWidget") && visible.getBoolean(object1)) {
            visible.setBoolean(object1, false);
            hidden.add(new Object[]{object1});
         }
      }
   }

   public static void restore(Object var0) {
      try {
         for (Object[] aobject : hidden) {
            visible.setBoolean(aobject[0], true);
         }
      } catch (Throwable throwable) {
      }

      hidden.clear();
   }

   public static void mouse(int var0, int var1) {
      mx = var0;
      my = var1;
   }

   public static void update(Object var0) {
      try {
         if (fTab == null) {
            Class oclass = var0.getClass();
            fTab = oclass.getDeclaredField("tab");
            fFull = oclass.getDeclaredField("full");
            fModel = oclass.getDeclaredField("model");
            fTab.setAccessible(true);
            fFull.setAccessible(true);
            fModel.setAccessible(true);
            fHeight = Class.forName("net.minecraft.client.gui.screens.Screen").getField("height");
         }

         int j = fTab.getInt(var0);
         Object object = fModel.get(var0);
         if (object == null || fFull.getBoolean(var0) || j != 0 && j != 1) {
            ready = false;
            return;
         }

         if (mGetX == null) {
            Class oclass1 = object.getClass();
            mGetX = oclass1.getMethod("getX");
            mGetY = oclass1.getMethod("getY");
            mGetW = oclass1.getMethod("getWidth");
            mGetH = oclass1.getMethod("getHeight");
         }

         float f9 = ((Integer)mGetX.invoke(object)).intValue() + ((Integer)mGetW.invoke(object)).intValue() / 2.0F;
         float f = ((Integer)mGetY.invoke(object)).intValue() + ((Integer)mGetH.invoke(object)).intValue() * 0.15F;
         float f1 = fHeight.getInt(var0);
         float f2 = wrap(rot(object, "rotationY"));
         float f3 = (float)Math.cos(Math.toRadians(f2));
         float f4 = Math.max(40.0F, f1 * 0.3F);
         float f5 = (float)(Math.atan((double)(f9 - mx) / f4) / (Math.PI / 2)) * 45.0F * 1.6F;
         float f6 = (float)(Math.atan((double)(f - my) / f4) / (Math.PI / 2)) * 25.0F * 1.6F;
         f5 = Math.max(-45.0F, Math.min(45.0F, f5));
         f6 = Math.max(-25.0F, Math.min(30.0F, -f6));
         long i = System.nanoTime();
         if (!ready) {
            yaw = f5;
            pitch = f6;
            ready = true;
         } else {
            float f7 = Math.min(0.1F, (float)(i - last) / 1.0E9F);
            float f8 = 1.0F - (float)Math.exp(-f7 * 25.0F);
            yaw = yaw + (f5 - yaw) * f8;
            pitch = pitch + (f6 - pitch) * f8;
         }

         last = i;
         float f10 = Math.max(-45.0F, Math.min(45.0F, yaw * f3 + f2 * 0.6F * Math.max(0.0F, f3)));
         headLook(object, f10, pitch);
      } catch (Throwable throwable) {
      }
   }

   private static float wrap(float var0) {
      var0 %= 360.0F;
      if (var0 >= 180.0F) {
         var0 -= 360.0F;
      }

      if (var0 < -180.0F) {
         var0 += 360.0F;
      }

      return var0;
   }

   private static float rot(Object var0, String var1) {
      for (Class oclass = var0.getClass(); oclass != null && oclass != Object.class; oclass = oclass.getSuperclass()) {
         try {
            Field field = oclass.getDeclaredField(var1);
            field.setAccessible(true);
            return field.getFloat(var0);
         } catch (Throwable throwable) {
         }
      }

      return 0.0F;
   }

   private static void headLook(Object var0, float var1, float var2) {
      float f = (float) (Math.PI / 180.0);

      for (String s : new String[]{"wideModel", "slimModel"}) {
         try {
            Field field = var0.getClass().getDeclaredField(s);
            field.setAccessible(true);
            Object object = field.get(var0);
            Object object1 = object.getClass().getMethod("root").invoke(object);
            Object object2 = object1.getClass().getMethod("getChild", String.class).invoke(object1, "head");
            Class oclass = object2.getClass();
            oclass.getField("xRot").setFloat(object2, var2 * f);
            oclass.getField("yRot").setFloat(object2, var1 * f);
            oclass.getField("zRot").setFloat(object2, 0.0F);
         } catch (Throwable throwable) {
         }
      }
   }
}
