package dev.bedrockui;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import org.slf4j.Logger;

final class SkinWidget {
   private static final Logger LOG = BedrockUiClient.LOG;
   private static boolean logged;
   private AbstractWidget widget;
   private Field rotX;
   private Field rotY;
   private float yaw;
   private float pitch;
   private float targetYaw;
   private float targetPitch;
   private long last;

   AbstractWidget create(Minecraft mc, int w, int h) {
      try {
         Class<?> oclass = Class.forName("net.minecraft.client.gui.components.PlayerSkinWidget");
         Object object = byReturnType(mc, "EntityModelSet");
         Supplier<?> supplier = skinSupplier(mc);
         if (!logged) {
            LOG.info("PlayerSkinWidget: models={}, skin={}", object != null, supplier != null);
         }

         for (Constructor<?> constructor : oclass.getConstructors()) {
            Class<?>[] oclass1 = constructor.getParameterTypes();
            Object[] aobject = new Object[oclass1.length];
            int i = 0;
            boolean flag = true;

            for (int j = 0; j < oclass1.length; j++) {
               if (oclass1[j] == int.class) {
                  aobject[j] = i++ == 0 ? w : h;
               } else if (object != null && oclass1[j].isInstance(object)) {
                  aobject[j] = object;
               } else {
                  if (oclass1[j] != Supplier.class || supplier == null) {
                     flag = false;
                     break;
                  }

                  aobject[j] = supplier;
               }
            }

            if (flag) {
               this.widget = (AbstractWidget)constructor.newInstance(aobject);
               break;
            }
         }

         if (this.widget == null) {
            LOG.warn("PlayerSkinWidget: no matching constructor");
            return null;
         } else {
            List<Field> list = new ArrayList<>();

            for (Class<?> oclass2 = oclass; oclass2 != null && oclass2 != AbstractWidget.class; oclass2 = oclass2.getSuperclass()) {
               for (Field field1 : oclass2.getDeclaredFields()) {
                  if (field1.getType() == float.class && !Modifier.isStatic(field1.getModifiers())) {
                     list.add(field1);
                  }
               }
            }

            if (!logged) {
               for (Field field : list) {
                  LOG.info("PlayerSkinWidget float field: {}", field.getName());
               }
            }

            logged = true;
            if (list.size() >= 2) {
               this.rotX = list.get(0);
               this.rotY = list.get(1);
               this.rotX.setAccessible(true);
               this.rotY.setAccessible(true);
            }

            this.last = System.currentTimeMillis();
            return this.widget;
         }
      } catch (Throwable throwable) {
         LOG.warn("Could not create the title screen skin model: {}", throwable.toString());
         this.widget = null;
         return null;
      }
   }

   void update(int cx, int headY, int mx, int my, boolean overButton) {
      if (this.widget != null && this.rotX != null && this.rotY != null) {
         long i = System.currentTimeMillis();
         float f = Math.min(0.1F, (float)(i - this.last) / 1000.0F);
         this.last = i;
         if (!overButton) {
            this.targetYaw = clamp((mx - cx) * 0.15F, -45.0F, 45.0F);
            this.targetPitch = clamp(-(my - headY) * 0.1F, -25.0F, 25.0F);
         }

         float f1 = 1.0F - (float)Math.exp(-f * 8.0F);
         this.yaw = this.yaw + (this.targetYaw - this.yaw) * f1;
         this.pitch = this.pitch + (this.targetPitch - this.pitch) * f1;

         try {
            this.rotX.setFloat(this.widget, this.pitch);
            this.rotY.setFloat(this.widget, this.yaw);
         } catch (Throwable throwable) {
            this.rotX = null;
            this.rotY = null;
         }
      }
   }

   private static float clamp(float v, float lo, float hi) {
      return Math.max(lo, Math.min(hi, v));
   }

   private static Object byReturnType(Object target, String simpleName) {
      try {
         for (Method method : target.getClass().getMethods()) {
            if (method.getParameterCount() == 0 && method.getReturnType().getSimpleName().equals(simpleName)) {
               return method.invoke(target);
            }
         }
      } catch (Throwable throwable) {
      }

      return null;
   }

   private static Supplier<?> skinSupplier(Minecraft mc) {
      try {
         Object object = byReturnType(mc, "GameProfile");
         Object object1 = byReturnType(mc, "SkinManager");
         if (object != null && object1 != null) {
            for (Method method : object1.getClass().getMethods()) {
               Class<?>[] oclass = method.getParameterTypes();
               if (method.getName().equals("createLookup") && oclass.length == 2 && oclass[1] == boolean.class) {
                  return (Supplier<?>)method.invoke(object1, object, false);
               }
            }
         }
      } catch (Throwable throwable1) {
         LOG.warn("createLookup failed: {}", throwable1.toString());
      }

      try {
         Class<?> oclass1 = Class.forName("net.minecraft.client.resources.DefaultPlayerSkin");
         UUID uuid = mc.getUser().getProfileId();

         for (Method method1 : oclass1.getMethods()) {
            if (Modifier.isStatic(method1.getModifiers())
               && method1.getName().equals("get")
               && method1.getParameterCount() == 1
               && method1.getParameterTypes()[0] == UUID.class) {
               Object object2 = method1.invoke(null, uuid);
               return () -> object2;
            }
         }
      } catch (Throwable throwable) {
         LOG.warn("DefaultPlayerSkin failed: {}", throwable.toString());
      }

      return null;
   }
}
