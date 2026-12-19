package dev.bedrockui.menu;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZWheel {
   public static final float[][] WHEEL = new float[][]{{217.8F, 36.8F}, {262.8F, 81.8F}, {217.8F, 126.8F}, {172.8F, 81.8F}, {217.8F, 81.8F}};
   public static final float S = 45.0F;
   private static final float[][] BADGE = new float[][]{{240.3F, 23.6F}, {320.3F, 104.3F}, {240.3F, 185.7F}, {160.3F, 104.3F}};
   private static int hover = -1;
   private static int[] change;
   private static Boolean hidGui;

   private ZWheel() {
   }

   private static boolean inGame() {
      try {
         return Minecraft.getInstance().gui.screen() instanceof ZEmoteWheel;
      } catch (Throwable throwable) {
         return false;
      }
   }

   private static float[][] layout() {
      return inGame() ? WHEEL : ZWardrobe.CROSS;
   }

   private static float size() {
      return inGame() ? 45.0F : 52.5F;
   }

   static void under(GuiGraphicsExtractor var0, ZB var1, int var2) {
      hover = var2;
      if (inGame()) {
         hideHud(true);
      }

      float[][] afloat = layout();
      float f = size();

      for (int i = 0; i < 5; i++) {
         int j = var1.X(afloat[i][0]);
         int k = var1.Y(afloat[i][1]);
         int l = var1.X(afloat[i][0] + f);
         int i1 = var1.Y(afloat[i][1] + f);
         int j1 = Math.max(1, var1.Y(1.0F));
         int k1 = Math.max(1, var1.X(1.0F));
         ring(var0, j, k, l, i1, k1, j1, -4144960);
         ring(var0, j + k1, k + j1, l - k1, i1 - j1, k1, j1, -10461088);
         ring(var0, j + 2 * k1, k + 2 * j1, l - 2 * k1, i1 - 2 * j1, k1, j1, -16777216);
         int l1 = i == 4 ? -436207616 : (i == var2 ? -15699693 : -1728053248);
         var0.fill(j + 3 * k1, k + 3 * j1, l - 3 * k1, i1 - 3 * j1, l1);
      }
   }

   private static void ring(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      var0.fill(var1, var2, var3, var2 + var6, var7);
      var0.fill(var1, var4 - var6, var3, var4, var7);
      var0.fill(var1, var2 + var6, var1 + var5, var4 - var6, var7);
      var0.fill(var3 - var5, var2 + var6, var3, var4 - var6, var7);
   }

   static void over(GuiGraphicsExtractor var0, ZB var1, Font var2) {
      float[][] afloat = layout();
      float f = size();
      boolean flag = inGame();

      for (int i = 0; i < 4; i++) {
         if (ZEmotes.slots[i] == null) {
            ZFriends.Tex zfriends$tex = BundledIcons.get("emote-empty");
            if (zfriends$tex != null) {
               float f1 = f * 0.8F;
               int j = var1.X(afloat[i][0] + (f - f1) / 2.0F);
               int k = var1.Y(afloat[i][1] + (f - f1) / 2.0F);
               int l = var1.X(afloat[i][0] + (f + f1) / 2.0F);
               int i1 = var1.Y(afloat[i][1] + (f + f1) / 2.0F);
               ZPlay.drawTexture(var0, zfriends$tex.id(), j, k, l - j, i1 - k);
            }
         }

         float f2;
         float f3;
         if (flag) {
            f2 = BADGE[i][0];
            f3 = BADGE[i][1];
         } else {
            f2 = new float[]{239.6F, 330.3F, 239.6F, 148.6F}[i];
            f3 = new float[]{50.4F, 141.7F, 232.4F, 141.7F}[i];
         }

         ZWardrobe.numKey(var0, var1, var2, var1.X(f2), var1.Y(f3), flag ? 16.5F : 14.5F, String.valueOf(i + 1));
      }
   }

   public static void label(GuiGraphicsExtractor var0, Font var1, String var2, float var3, float var4, float var5, int var6, boolean var7, boolean var8) {
      int i = var0.guiWidth();
      int j = var0.guiHeight();
      float f = i / 480.0F;
      float f1 = j / 270.0F;
      if (hover >= 0 && hover < 4 && ZEmotes.slots[hover] != null) {
         ZEmotes.Emote zemotes$emote = ZEmotes.byId(ZEmotes.slots[hover]);
         if (zemotes$emote != null) {
            float f2 = (WHEEL[4][0] + 22.5F) * f;
            float f3 = (WHEEL[4][1] + 22.5F) * f1;
            ZText.fit(var0, var1, zemotes$emote.name(), f2, f3, 39.0F * f, ZText.crisp(0.75F * f1), -1, true, false);
         }
      }

      int l2 = Math.round(138.0F * f);
      int i3 = Math.round(343.0F * f);
      int j3 = Math.round(200.0F * f1);
      int k = Math.round(227.0F * f1);
      var0.fill(l2, j3, i3, k, -1341124592);
      ZText.fit(
         var0, var1, L.t("Use Hotkey or Mouse to activate Emote"), (l2 + i3) / 2.0F, (j3 + k) / 2.0F, i3 - l2 - 8.0F * f, ZText.crisp(f1), -1, true, false
      );
      int l = Math.round(180.6F * f);
      int i1 = Math.round(300.3F * f);
      int j1 = Math.round(231.0F * f1);
      int k1 = Math.round(253.5F * f1);
      change = new int[]{l, j1, i1, k1};
      int l1 = mouse()[0];
      int i2 = mouse()[1];
      boolean flag = l1 >= l && l1 < i1 && i2 >= j1 && i2 < k1;
      int j2 = Math.max(1, Math.round(f1));
      int k2 = Math.max(1, Math.round(f));
      var0.fill(l, j1, i1, k1, flag ? -1 : -15592942);
      var0.fill(l + k2, j1 + j2, i1 - k2, k1 - j2, flag ? -14248440 : -3750202);
      var0.fill(l + k2, j1 + j2, i1 - k2, j1 + 2 * j2, flag ? -14291700 : -592138);
      var0.fill(l + k2, j1 + j2, l + 2 * k2, k1 - j2, flag ? -14291700 : -592138);
      var0.fill(l + k2, k1 - 2 * j2, i1 - k2, k1 - j2, flag ? -16426496 : -10197916);
      var0.fill(i1 - 2 * k2, j1 + j2, i1 - k2, k1 - j2, flag ? -16426496 : -10197916);
      ZText.draw(var0, var1, L.t("Change Emotes"), (l + i1) / 2.0F, (j1 + k1) / 2.0F, ZText.crisp(f1), flag ? -1 : -11776948, true, false);
   }

   private static int[] mouse() {
      try {
         Minecraft minecraft = Minecraft.getInstance();
         Object object = minecraft.getClass().getField("mouseHandler").get(minecraft);
         double d0 = (Double)object.getClass().getMethod("xpos").invoke(object);
         double d1 = (Double)object.getClass().getMethod("ypos").invoke(object);
         Object object1 = minecraft.getClass().getMethod("getWindow").invoke(minecraft);
         int i = (Integer)object1.getClass().getMethod("getScreenWidth").invoke(object1);
         int j = (Integer)object1.getClass().getMethod("getGuiScaledWidth").invoke(object1);
         double d2 = (double)j / Math.max(1, i);
         return new int[]{(int)(d0 * d2), (int)(d1 * d2)};
      } catch (Throwable throwable) {
         return new int[]{-1, -1};
      }
   }

   public static boolean clicked(Object var0, Object var1) {
      try {
         Class oclass = var1.getClass();
         double d0 = (Double)oclass.getMethod("x").invoke(var1);
         double d1 = (Double)oclass.getMethod("y").invoke(var1);
         int[] aint = change;
         if (aint != null && d0 >= aint[0] && d0 < aint[2] && d1 >= aint[1] && d1 < aint[3]) {
            try {
               ZSound.click();
            } catch (Throwable throwable) {
            }

            ZWardrobe zwardrobe = new ZWardrobe(null);
            zwardrobe.tab = 2;
            Minecraft.getInstance().gui.setScreen(zwardrobe);
            return true;
         }
      } catch (Throwable throwable1) {
         System.out.println("[Bedrocky] emote wheel: " + throwable1);
      }

      return false;
   }

   static void hideHud(boolean var0) {
      try {
         Minecraft minecraft = Minecraft.getInstance();
         Object object = minecraft.getClass().getField("options").get(minecraft);
         Field field = object.getClass().getField("hideGui");
         if (var0) {
            if (hidGui == null) {
               hidGui = field.getBoolean(object);
               field.setBoolean(object, true);
            }
         } else if (hidGui != null) {
            field.setBoolean(object, hidGui);
            hidGui = null;
         }
      } catch (Throwable throwable) {
      }
   }

   public static void closed() {
      hover = -1;
      hideHud(false);
   }

   static String equipMsg(ZEmotes.Emote var0) {
      return String.format(L.t("You just equipped the %s"), var0 == null ? "" : var0.name());
   }

   static void crossUnder(GuiGraphicsExtractor var0, ZB var1, int var2) {
      under(var0, var1, var2);
   }

   static void crossOver(GuiGraphicsExtractor var0, ZB var1, Font var2) {
      over(var0, var1, var2);
   }
}
