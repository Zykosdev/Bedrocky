package dev.bedrockui;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ExtraRender {
   private static final Logger LOG = LoggerFactory.getLogger("bedrockui");
   private static Object logo;
   private static Method logoMethod;
   private static boolean logoFailed;
   private static Method playerMethod;
   private static boolean playerFailed;

   private ExtraRender() {
   }

   static void logo(GuiGraphicsExtractor g, int width, float alpha) {
      if (!logoFailed) {
         try {
            if (logo == null) {
               Class<?> oclass = Class.forName("net.minecraft.client.gui.components.LogoRenderer");
               logo = oclass.getConstructor(boolean.class).newInstance(false);

               for (Method method : oclass.getMethods()) {
                  Class<?>[] oclass1 = method.getParameterTypes();
                  if (oclass1.length == 3 && oclass1[0] == GuiGraphicsExtractor.class && oclass1[1] == int.class) {
                     logoMethod = method;
                     break;
                  }
               }

               if (logoMethod == null) {
                  throw new NoSuchMethodException("LogoRenderer render method");
               }
            }

            logoMethod.invoke(logo, g, width, alpha);
         } catch (Throwable throwable) {
            logoFailed = true;
            LOG.warn("Logo rendering disabled: {}", throwable.toString());
         }
      }
   }

   static void player(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int scale, int mx, int my) {
      if (!playerFailed) {
         LivingEntity livingentity = Minecraft.getInstance().player;
         if (livingentity != null) {
            try {
               if (playerMethod == null) {
                  for (Method method : InventoryScreen.class.getMethods()) {
                     if (method.getParameterCount() == 10 && method.getName().contains("FollowsMouse")) {
                        playerMethod = method;
                        break;
                     }
                  }

                  if (playerMethod == null) {
                     throw new NoSuchMethodException("InventoryScreen *FollowsMouse");
                  }
               }

               double[] adouble = new double[]{x0, y0, x1, y1, scale, 0.0625, mx, my};
               Class<?>[] oclass = playerMethod.getParameterTypes();
               Object[] aobject = new Object[10];
               aobject[0] = g;

               for (int i = 1; i <= 8; i++) {
                  aobject[i] = oclass[i] == int.class ? (Object)(int)Math.round(adouble[i - 1]) : (Object)(float)adouble[i - 1];
               }

               aobject[9] = livingentity;
               playerMethod.invoke(null, aobject);
            } catch (Throwable throwable) {
               playerFailed = true;
               LOG.warn("Player model disabled: {}", throwable.toString());
            }
         }
      }
   }
}
