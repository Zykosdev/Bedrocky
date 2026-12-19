package dev.bedrockui.menu;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

public final class ZGameSwitch2 {
   private ZGameSwitch2() {
   }

   private static Field f(Object var0, String var1) throws Exception {
      Field field = var0.getClass().getDeclaredField(var1);
      field.setAccessible(true);
      return field;
   }

   private static String label(String var0) {
      return switch (var0) {
         case "CREATIVE" -> L.t("Creative");
         case "ADVENTURE" -> L.t("Adventure");
         case "SPECTATOR" -> L.t("Spectator");
         default -> L.t("Survival");
      };
   }

   private static ItemStack stack(Object var0) {
      for (Field field : var0.getClass().getDeclaredFields()) {
         if (field.getType() == ItemStack.class) {
            try {
               field.setAccessible(true);
               return (ItemStack)field.get(var0);
            } catch (Throwable throwable) {
            }
         }
      }

      return null;
   }

   private static void panel(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1 - var5, var2 - var5, var3 + var5, var4 + var5, -16777216);
      var0.fill(var1, var2, var3, var4, -231656909);
      var0.fill(var1, var2, var3, var2 + var5, -10855588);
      var0.fill(var1, var2, var1 + var5, var4, -10855588);
      var0.fill(var1, var4 - var5, var3, var4, -14803425);
      var0.fill(var3 - var5, var2, var3, var4, -14803425);
   }

   private static void slot(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5, boolean var6, boolean var7) {
      int i;
      int j;
      int k;
      int l;
      if (var6) {
         i = -12810969;
         j = -10248878;
         k = -11562691;
         l = -14856941;
      } else if (var7) {
         i = -10855588;
         j = -8947590;
         k = -9934485;
         l = -13750480;
      } else {
         i = -12039862;
         j = -10855588;
         k = -11447725;
         l = -13750480;
      }

      var0.fill(var1, var2, var3, var4, var6 ? -1 : -16777216);
      int i1 = var1 + var5;
      int j1 = var2 + var5;
      int k1 = var3 - var5;
      int l1 = var4 - var5;
      int i2 = 2 * var5;
      var0.fill(i1, l1 - i2, k1, l1, l);
      var0.fill(i1, j1, k1, l1 - i2, i);
      var0.fill(i1, j1, k1, j1 + var5, j);
      var0.fill(i1, j1, i1 + var5, l1 - i2, j);
      var0.fill(k1 - var5, j1 + var5, k1, l1 - i2, k);
      var0.fill(i1 + var5, l1 - i2 - var5, k1, l1 - i2, k);
   }

   public static boolean draw(Screen var0, GuiGraphicsExtractor var1, int var2, int var3) {
      Boolean obool = ZGameModeSwitcher.FORCE.get(var0);
      if (obool != null ? obool : ZPrefs.gamemodeMenu) {
         try {
            Minecraft minecraft = Minecraft.getInstance();
            Font font = minecraft.font;
            int i = var0.width;
            int j = var0.height;
            float f = j / 270.0F;
            int k = Math.max(1, Math.round(f));
            Field field = f(var0, "currentlyHovered");
            Field field1 = f(var0, "firstMouseX");
            Field field2 = f(var0, "firstMouseY");
            Field field3 = f(var0, "setFirstMousePos");
            Object object = field.get(var0);
            Object[] aobject = object.getClass().getEnumConstants();
            int l = aobject.length;
            int i1 = Math.round(34.0F * f);
            int j1 = Math.round(5.0F * f);
            int k1 = Math.round(9.0F * f);
            int l1 = Math.round(24.0F * f);
            int i2 = Math.round(12.0F * f);
            int j2 = Math.round(20.0F * f);
            int k2 = l * i1 + (l - 1) * j1 + 2 * k1;
            int l2 = l1 + k1 + i1 + i2 + j2 + k1 / 2;
            int i3 = (i - k2) / 2;
            int j3 = j / 2 - l2 / 2 - Math.round(16.0F * f);
            int k3 = j3 + l1 + k1;
            if (!field3.getBoolean(var0)) {
               field1.setInt(var0, var2);
               field2.setInt(var0, var3);
               field3.setBoolean(var0, true);
            }

            boolean flag = field1.getInt(var0) != var2 || field2.getInt(var0) != var3;

            for (int l3 = 0; l3 < l; l3++) {
               int i4 = i3 + k1 + l3 * (i1 + j1);
               if (flag && var2 >= i4 && var2 < i4 + i1 && var3 >= k3 && var3 < k3 + i1) {
                  field.set(var0, aobject[l3]);
                  object = aobject[l3];
               }
            }

            panel(var1, i3, j3, i3 + k2, j3 + l2, k);
            var1.fill(i3 + k, j3 + k, i3 + k2 - k, j3 + l1, -14408410);
            var1.fill(i3 + k, j3 + l1 - k, i3 + k2 - k, j3 + l1, -14803425);
            String s = label(((Enum)object).name());
            float f5 = j3 + l1 / 2.0F;
            if (!ZTen.draw(var1, s.toUpperCase(L.locale()), i / 2.0F, f5, 8.0F * f, -1)) {
               ZText.draw(var1, font, s, i / 2.0F, f5, ZText.crisp(1.1F * f), -1, true, true);
            }

            for (int j4 = 0; j4 < l; j4++) {
               int k4 = i3 + k1 + j4 * (i1 + j1);
               boolean flag1 = aobject[j4] == object;
               boolean flag2 = var2 >= k4 && var2 < k4 + i1 && var3 >= k3 && var3 < k3 + i1;
               slot(var1, k4, k3, k4 + i1, k3 + i1, k, flag1, flag2 && !flag1);
               ItemStack itemstack = stack(aobject[j4]);
               if (itemstack != null) {
                  float f1 = 20.0F * f;
                  float f2 = f1 / 16.0F;
                  float f3 = k4 + i1 / 2.0F;
                  float f4 = k3 + (i1 - 2 * k) / 2.0F;
                  var1.pose().pushMatrix();
                  var1.pose().translate(f3 - f1 / 2.0F, f4 - f1 / 2.0F);
                  var1.pose().scale(f2, f2);
                  var1.item(itemstack, 0, 0);
                  var1.pose().popMatrix();
               }

               String s3 = label(((Enum)aobject[j4]).name());
               ZText.fit(var1, font, s3, k4 + i1 / 2.0F, k3 + i1 + i2 / 2.0F + k, i1 + j1, ZText.crisp(0.6F * f), flag1 ? -1 : -6250336, true, false);
            }

            String s1 = "F4";

            try {
               Object object1 = minecraft.getClass().getField("options").get(minecraft);
               Object object2 = object1.getClass().getField("keyDebugSwitchGameMode").get(object1);
               Object object3 = object2.getClass().getMethod("getTranslatedKeyMessage").invoke(object2);
               s1 = (String)object3.getClass().getMethod("getString").invoke(object3);
            } catch (Throwable throwable) {
            }

            String s2 = L.t("Next");
            float f6 = ZText.crisp(0.8F * f);
            float f7 = font.width(s1) * f6 + 8.0F * f;
            float f8 = font.width(s2) * f6;
            float f9 = f7 + 5.0F * f + f8;
            float f10 = k3 + i1 + i2 + j2 / 2.0F + k;
            int j5 = Math.round(i / 2.0F - f9 / 2.0F);
            int k5 = Math.round(j5 + f7);
            int l4 = Math.round(f10 - 6.5F * f);
            int i5 = Math.round(f10 + 6.5F * f);
            var1.fill(j5, l4, k5, i5, -16777216);
            var1.fill(j5 + k, l4 + k, k5 - k, i5 - k, -3092012);
            var1.fill(j5 + k, l4 + k, k5 - k, l4 + 2 * k, -592138);
            var1.fill(j5 + k, i5 - k - Math.round(2.0F * f), k5 - k, i5 - k, -7631730);
            ZText.draw(var1, font, s1, (j5 + k5) / 2.0F, f10 - 0.8F * f, f6, -14803425, true, false);
            ZText.draw(var1, font, s2, k5 + 5.0F * f, f10, f6, -3092272, false, false);
            return true;
         } catch (Throwable throwable1) {
            System.out.println("[Bedrocky/GameMode] " + throwable1);
            return false;
         }
      } else {
         return false;
      }
   }
}
