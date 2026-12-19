package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class PressFx {
   private static final int[] NONE = new int[0];
   private static final ArrayDeque<int[]> STACK = new ArrayDeque<>();
   private static Field mouseField;
   private static Method leftMethod;
   private static boolean looked;
   private static boolean broken;

   private PressFx() {
   }

   static boolean leftDown() {
      if (broken) {
         return false;
      } else {
         try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null) {
               return false;
            } else {
               if (!looked) {
                  looked = true;
                  mouseField = Minecraft.class.getField("mouseHandler");
                  leftMethod = mouseField.getType().getMethod("isLeftPressed");
               }

               Object object = mouseField.get(minecraft);
               return object != null && (Boolean)leftMethod.invoke(object);
            }
         } catch (Throwable throwable) {
            broken = true;
            return false;
         }
      }
   }

   static void begin(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5) {
      if (STACK.size() > 32) {
         STACK.clear();
      }

      if (var5 && var3 > 0 && var4 > 0 && leftDown()) {
         try {
            int i = Math.max(1, Math.round(ZText.bevelUnits(var4)));
            var0.enableScissor(var1, var2, var1 + var3, var2 + var4);
            var0.pose().pushMatrix();
            var0.pose().translate(0.0F, i);
            STACK.push(new int[]{var1, var2, var3, var4});
         } catch (Throwable throwable) {
            STACK.push(NONE);
         }
      } else {
         STACK.push(NONE);
      }
   }

   static void end(GuiGraphicsExtractor var0) {
      int[] aint = STACK.isEmpty() ? NONE : STACK.pop();
      if (aint.length != 0) {
         try {
            var0.fill(aint[0], aint[1], aint[0] + aint[2], aint[1] + aint[3], 939524096);
            var0.pose().popMatrix();
            var0.disableScissor();
         } catch (Throwable throwable) {
         }
      }
   }
}
