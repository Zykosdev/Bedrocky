package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class ZDeathHud {
   private static final String[] HIDE = new String[]{"experience_level", "air_bar", "mount_health"};

   private ZDeathHud() {
   }

   public static boolean dead() {
      try {
         return Minecraft.getInstance().gui.screen() instanceof ZDeath;
      } catch (Throwable throwable) {
         return false;
      }
   }

   public static void register() {
      try {
         Class oclass = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry");
         Class oclass1 = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement");
         Method method = oclass.getMethod("replaceElement", Identifier.class, Function.class);
         Method method1 = Identifier.class.getMethod("fromNamespaceAndPath", String.class, String.class);

         for (String s : HIDE) {
            try {
               Function function = var1x -> Proxy.newProxyInstance(
                  oclass1.getClassLoader(),
                  new Class[]{oclass1},
                  (var1xx, var2x, var3x) -> {
                     if (var2x.getDeclaringClass() == Object.class) {
                        return switch (var2x.getName()) {
                           case "hashCode" -> System.identityHashCode(var1xx);
                           case "equals" -> var1xx == var3x[0];
                           default -> "Bedrocky death HUD wrapper";
                        };
                     }

                     return dead() ? null : var2x.invoke(var1x, var3x);
                  }
               );
               method.invoke(null, method1.invoke(null, "minecraft", s), function);
            } catch (Throwable throwable) {
               System.out.println("[Bedrocky] death HUD " + s + ": " + throwable);
            }
         }
      } catch (Throwable throwable1) {
         System.out.println("[Bedrocky] death HUD: " + throwable1);
      }
   }
}
