package dev.bedrockui;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ScreenFactory {
   private static final Logger LOG = LoggerFactory.getLogger("bedrockui");

   private ScreenFactory() {
   }

   static Screen advancements(Screen parent) {
      Minecraft minecraft = Minecraft.getInstance();
      Object object = findByReturnType(minecraft.getConnection(), "ClientAdvancements");
      return create("net.minecraft.client.gui.screens.advancements.AdvancementsScreen", parent, object);
   }

   static Screen stats(Screen parent) {
      Minecraft minecraft = Minecraft.getInstance();
      Object object = findByReturnType(minecraft.player, "StatsCounter");
      return create("net.minecraft.client.gui.screens.achievement.StatsScreen", parent, object);
   }

   static Screen social(Screen parent) {
      return create("net.minecraft.client.gui.screens.social.SocialInteractionsScreen", parent);
   }

   static Screen lan(Screen parent) {
      return create("net.minecraft.client.gui.screens.ShareToLanScreen", parent);
   }

   private static Object findByReturnType(Object target, String simpleName) {
      if (target == null) {
         return null;
      } else {
         try {
            for (Method method : target.getClass().getMethods()) {
               if (method.getParameterCount() == 0 && method.getReturnType().getSimpleName().equals(simpleName)) {
                  return method.invoke(target);
               }
            }
         } catch (Throwable throwable) {
            LOG.warn("Failed to get {}: {}", simpleName, throwable.toString());
         }

         return null;
      }
   }

   static Screen create(String className, Object... candidates) {
      try {
         Class<?> oclass = Class.forName(className);

         label44:
         for (Constructor<?> constructor : oclass.getDeclaredConstructors()) {
            Class<?>[] oclass1 = constructor.getParameterTypes();
            Object[] aobject = new Object[oclass1.length];

            for (int i = 0; i < oclass1.length; i++) {
               Object object = null;

               for (Object object1 : candidates) {
                  if (object1 != null && oclass1[i].isInstance(object1)) {
                     object = object1;
                     break;
                  }
               }

               if (object == null) {
                  continue label44;
               }

               aobject[i] = object;
            }

            constructor.setAccessible(true);
            return (Screen)constructor.newInstance(aobject);
         }

         throw new NoSuchMethodException("No matching constructor for " + className);
      } catch (Throwable throwable) {
         LOG.error("Failed to open screen {}", className, throwable);
         return null;
      }
   }
}
