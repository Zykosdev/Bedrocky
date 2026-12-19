package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZGameTab {
   private static final String[] PERSONAL = new String[]{"Default", "Survival", "Creative", "Adventure", "Spectator"};
   private static final String[] PERSONAL_DESC = new String[]{
      "Whatever the default game mode is... that's what you get.",
      "Explore a mysterious world where you build, collect, craft, and fight monsters.",
      "Create, build, and explore without limits. You can fly, have endless materials, and can't be hurt by monsters.",
      "Play maps made by others: blocks can only be broken or placed where the map allows it.",
      "Fly through blocks and watch the world without touching anything."
   };
   private static final Map<String, Boolean> DEFAULT_PICKED = new HashMap<>();
   private static Object popupFor;
   private static Object popupOptions;

   private ZGameTab() {
   }

   static Object call(Object var0, String var1, Object... var2) {
      if (var0 == null) {
         return null;
      } else {
         for (Class oclass = var0.getClass(); oclass != null; oclass = oclass.getSuperclass()) {
            for (Method method : oclass.getDeclaredMethods()) {
               if (method.getName().equals(var1) && method.getParameterCount() == var2.length) {
                  try {
                     method.setAccessible(true);
                     return method.invoke(var0, var2);
                  } catch (Throwable throwable) {
                     return null;
                  }
               }
            }
         }

         return null;
      }
   }

   static Object get(Object var0, String var1) {
      for (Class oclass = var0.getClass(); oclass != null; oclass = oclass.getSuperclass()) {
         try {
            Field field = oclass.getDeclaredField(var1);
            field.setAccessible(true);
            return field.get(var0);
         } catch (Throwable throwable) {
         }
      }

      return null;
   }

   private static int intValue(Object var0, int var1) {
      return var0 instanceof Number number ? number.intValue() : var1;
   }

   private static String worldKey(Object var0) {
      Object object = call(var0, "worldData");
      Object object1 = call(object, "getLevelName");
      return object1 == null ? "" : String.valueOf(object1);
   }

   private static boolean followsDefault(Object var0, int var1, int var2) {
      Boolean obool = DEFAULT_PICKED.get(worldKey(var0));
      return obool == null ? var1 == var2 : obool && var1 == var2;
   }

   private static int personalChoice(Object var0) {
      int i = intValue(call(var0, "worldMode"), 0);
      int j = intValue(call(var0, "personalMode"), i);
      return followsDefault(var0, j, i) ? 0 : Math.max(0, Math.min(3, j)) + 1;
   }

   private static void pickPersonal(Object var0, int var1) {
      int i = intValue(call(var0, "worldMode"), 0);
      if (var1 == 0) {
         DEFAULT_PICKED.put(worldKey(var0), true);
         call(var0, "setPersonalMode", i);
      } else {
         DEFAULT_PICKED.put(worldKey(var0), false);
         call(var0, "setPersonalMode", var1 - 1);
      }
   }

   private static void pickWorld(Object var0, int var1) {
      int i = intValue(call(var0, "worldMode"), 0);
      int j = intValue(call(var0, "personalMode"), i);
      boolean flag = followsDefault(var0, j, i);
      call(var0, "setWorldMode", var1);
      if (flag) {
         call(var0, "setPersonalMode", var1);
      }
   }

   public static int draw(Object var0, Object var1, Object var2, int var3) {
      ZForm zform = (ZForm)var0;
      GuiGraphicsExtractor guigraphicsextractor = (GuiGraphicsExtractor)var2;
      int i = Math.max(1, zform.cx1 - zform.cx0);
      int j = Math.max(4, zform.sp);
      int k = Math.max(1, zform.sepH);
      boolean flag = Boolean.TRUE.equals(call(var1, "hardcore"));
      if (popupFor != null && popupFor != var0) {
         popupFor = null;
      }

      var3 += j;
      var3 = zform.heading(guigraphicsextractor, "Game", var3);
      var3 += Math.max(2, Math.round(j * 0.25F));
      var3 = zform.desc(guigraphicsextractor, "Change world settings and style of play", var3, i);
      var3 += Math.max(2, Math.round(j * 0.65F));
      var3 = zform.label(guigraphicsextractor, "World name", var3, -1);
      var3 += Math.max(2, Math.round(j * 0.35F));
      int l = Math.max(28, Math.round(zform.H * 0.085F));
      if (get(var0, "bedrocky$worldNameField") instanceof ZForm.Field zform$field) {
         zform.field(guigraphicsextractor, zform.cx0, var3, i, l, zform$field, false, "World name");
      }

      var3 += l + Math.max(2, Math.round(j * 0.55F));
      zform.sep(guigraphicsextractor, var3);
      var3 += k + j;
      int i3 = intValue(call(call(var1, "difficulty"), "ordinal"), 2);
      var3 = zform.label(guigraphicsextractor, "Difficulty", var3, -1);
      var3 += Math.max(2, Math.round(j * 0.35F));
      var3 = zform.segments(
         guigraphicsextractor, var3, new String[]{"Peaceful", "Easy", "Normal", "Hard"}, i3, flag, var1x -> call(var1, "setDifficulty", var1x)
      );
      var3 += Math.max(2, Math.round(j * 0.3F));
      String[] astring = new String[]{
         "Hostile mobs do not spawn, and health regenerates automatically.",
         "Hostile mobs deal less damage. Hunger cannot drain health below five hearts.",
         "Hostile mobs spawn and deal standard damage. Hunger can drain health to half a heart.",
         "Hostile mobs deal more damage. Hunger can drain health completely."
      };
      var3 = zform.desc(guigraphicsextractor, astring[Math.max(0, Math.min(3, i3))], var3, i);
      var3 += Math.max(2, Math.round(j * 0.55F));
      zform.sep(guigraphicsextractor, var3);
      var3 += k + j;
      int i1 = intValue(call(var1, "worldMode"), 0);
      var3 = zform.label(guigraphicsextractor, "Default game mode", var3, -1);
      var3 += Math.max(2, Math.round(j * 0.2F));
      var3 = zform.desc(guigraphicsextractor, "Select a game mode for players entering your world", var3, i);
      var3 += Math.max(2, Math.round(j * 0.35F));
      IntConsumer intconsumer = var1x -> pickWorld(var1, var1x);
      var3 = zform.segments(guigraphicsextractor, var3, new String[]{"Survival", "Creative", "Adventure"}, i1 < 3 ? i1 : -1, flag, intconsumer);
      var3 += Math.max(2, Math.round(j * 0.3F));
      var3 = zform.desc(guigraphicsextractor, PERSONAL_DESC[Math.max(0, Math.min(2, i1)) + 1], var3, i);
      var3 += Math.max(2, Math.round(j * 0.55F));
      zform.sep(guigraphicsextractor, var3);
      var3 += k + j;
      int j1 = personalChoice(var1);
      var3 = zform.label(guigraphicsextractor, "Personal game mode", var3, -1);
      var3 += Math.max(2, Math.round(j * 0.2F));
      var3 = zform.desc(guigraphicsextractor, "Select your preferred game mode", var3, i);
      var3 += Math.max(2, Math.round(j * 0.35F));
      int k1 = Math.max(20, Math.round(zform.H * 0.09F));
      dropdown(zform, guigraphicsextractor, zform.cx0, var3, i, k1, PERSONAL[j1], () -> {
         popupFor = var0;
         popupOptions = var1;
      });
      var3 += k1 + Math.max(2, Math.round(j * 0.3F));
      var3 = zform.desc(guigraphicsextractor, PERSONAL_DESC[j1], var3, i);
      var3 += Math.max(2, Math.round(j * 0.55F));
      zform.sep(guigraphicsextractor, var3);
      var3 += k + j;
      int l1 = Math.round(zform.W * 0.062F);
      int i2 = Math.round(zform.H * 0.052F);
      float f = i - l1 - zform.W * 0.04F;
      int j2 = zform.label(guigraphicsextractor, "Hardcore mode", var3, -5197648, f);
      int k2 = j2 + Math.round(zform.lh * 0.45F);
      int l2 = zform.desc(guigraphicsextractor, "You can't respawn if you die. Good luck! You'll need it.", k2, f);
      zform.toggle(guigraphicsextractor, zform.cx1 - l1, var3 + (l2 - var3) / 2 - i2 / 2, l1, i2, flag, true, true);
      return l2 + j;
   }

   private static void dropdown(ZForm var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, Runnable var7) {
      int i = Math.max(1, Math.round(var0.H / 360.0F));
      boolean flag = var0.over(var2, var3, var2 + var4, var3 + var5);
      KxFx.fill(var1, var2, var3, var2 + var4, var3 + var5, -14803425);
      KxFx.fill(var1, var2 + i, var3 + i, var2 + var4 - i, var3 + var5 - i, -10987430);
      KxFx.fill(var1, var2 + i, var3 + i, var2 + var4 - i, var3 + var5 - i - 2 * i, flag ? -1644309 : -3092012);
      KxFx.fill(var1, var2 + i, var3 + i, var2 + var4 - i, var3 + 2 * i, -1249810);
      var0.text(var1, var6, var2 + var0.W * 0.018F, var3 + (var5 - 2 * i) / 2.0F, var0.ts, -14803425, false);
      chevron(var1, var2 + var4 - Math.round(var0.W * 0.03F), var3 + (var5 - 2 * i) / 2, Math.max(3, Math.round(var0.H * 0.008F)), i, -14803425);
      var0.hit(var2, var3, var2 + var4, var3 + var5, var7);
   }

   private static void chevron(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      for (int i = 0; i <= var3; i++) {
         KxFx.fill(var0, var1 - var3 + i, var2 - var3 / 2 + i, var1 - var3 + i + var4, var2 - var3 / 2 + i + var4, var5);
         KxFx.fill(var0, var1 + var3 - i, var2 - var3 / 2 + i, var1 + var3 - i + var4, var2 - var3 / 2 + i + var4, var5);
      }
   }

   public static void overlay(Object var0, Object var1) {
      if (popupFor == var0 && popupOptions != null) {
         ZForm zform = (ZForm)var0;
         if (zform.tab != 10) {
            popupFor = null;
         } else {
            GuiGraphicsExtractor guigraphicsextractor = (GuiGraphicsExtractor)var1;
            Object object = popupOptions;
            int i = personalChoice(object);
            KxFx.fill(guigraphicsextractor, 0, 0, zform.W, zform.H, -1442840576);
            zform.hitAll(() -> {});
            int j = Math.round(zform.W * 0.49F);
            int k = (zform.W - j) / 2;
            int l = Math.round(zform.H * 0.089F);
            int i1 = Math.round(zform.H * 0.088F);
            int j1 = Math.max(1, Math.round(zform.H / 360.0F));
            int k1 = i1 + l * PERSONAL.length + 2 * j1;
            int l1 = Math.max(4, (zform.H - k1) / 2);
            KxFx.fill(guigraphicsextractor, k - j1, l1 - j1, k + j + j1, l1 + k1 + j1, -14803425);
            KxFx.fill(guigraphicsextractor, k, l1, k + j, l1 + i1, -12039862);
            KxFx.fill(guigraphicsextractor, k, l1 + i1 - j1, k + j, l1 + i1, -13421772);
            zform.fit(guigraphicsextractor, "Personal game mode", zform.W / 2.0F, l1 + i1 / 2.0F, j * 0.75F, zform.ts, -1, true);
            int i2 = k + j - i1 / 2;
            int j2 = l1 + i1 / 2;
            int k2 = Math.round(i1 * 0.16F);
            boolean flag = zform.over(i2 - i1 / 2, l1, k + j, l1 + i1);

            for (int l2 = -k2; l2 <= k2; l2++) {
               KxFx.fill(guigraphicsextractor, i2 + l2, j2 + l2 - 1, i2 + l2 + 2, j2 + l2 + 1, flag ? -1 : -3092272);
               KxFx.fill(guigraphicsextractor, i2 + l2, j2 - l2 - 1, i2 + l2 + 2, j2 - l2 + 1, flag ? -1 : -3092272);
            }

            zform.hit(i2 - i1 / 2, l1, k + j, l1 + i1, () -> popupFor = null);
            int k3 = l1 + i1 + j1;

            for (int i3 = 0; i3 < PERSONAL.length; i3++) {
               int j3 = i3;
               boolean flag1 = zform.over(k, k3, k + j, k3 + l);
               KxFx.fill(guigraphicsextractor, k, k3, k + j, k3 + l, -7565936);
               KxFx.fill(guigraphicsextractor, k + j1, k3 + j1, k + j - j1, k3 + l - j1, flag1 ? -9605776 : -10987430);
               zform.text(guigraphicsextractor, PERSONAL[i3], k + zform.W * 0.018F, k3 + l / 2.0F, zform.ts, -1, false);
               if (i3 == i) {
                  check(guigraphicsextractor, k + j - Math.round(zform.W * 0.03F), k3 + l / 2, Math.max(4, Math.round(zform.H * 0.012F)));
               }

               zform.hit(k, k3, k + j, k3 + l, () -> {
                  pickPersonal(object, j3);
                  popupFor = null;
               });
               k3 += l;
            }
         }
      }
   }

   private static void check(GuiGraphicsExtractor var0, int var1, int var2, int var3) {
      for (int i = 0; i < var3; i++) {
         KxFx.fill(var0, var1 - var3 + i, var2 + i - var3 / 2, var1 - var3 + i + 2, var2 + i - var3 / 2 + 2, -1);
      }

      for (int j = 0; j < 2 * var3; j++) {
         KxFx.fill(var0, var1 + j, var2 + var3 / 2 - j, var1 + j + 2, var2 + var3 / 2 - j + 2, -1);
      }
   }

   public static boolean key(Object var0, Object var1) {
      if (popupFor != var0) {
         return false;
      } else {
         try {
            int i = (Integer)var1.getClass().getMethod("key").invoke(var1);
            if (i == ZKeys.ESC) {
               popupFor = null;
               return true;
            }
         } catch (Throwable throwable) {
         }

         return false;
      }
   }
}
