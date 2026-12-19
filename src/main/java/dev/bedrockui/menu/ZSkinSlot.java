package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.resources.Identifier;

public final class ZSkinSlot {
   private static final float DEGREES_PER_SECOND = 33.0F;
   private static final Map<String, AbstractWidget> MODELS = new HashMap<>();
   private static final Map<String, Long> HOVERED = new HashMap<>();
   private static ZB ui;

   static void draw(ZWardrobe var0, GuiGraphicsExtractor var1, float var2, int var3, float var4) {
      try {
         Field field = ZWardrobe.class.getDeclaredField("b");
         field.setAccessible(true);
         ui = (ZB)field.get(var0);
      } catch (ReflectiveOperationException reflectiveoperationexception) {
         ui = null;
      }

      Supplier supplier = ZEmotes.mannequinSkin();
      if (supplier != null) {
         render("import", supplier, var1, var2, var3, var4);
      }
   }

   static void skin(GuiGraphicsExtractor var0, Identifier var1, float var2, float var3, float var4, boolean var5) {
      Supplier supplier = () -> ZSkin.playerSkin(var1, null, var5);
      render(var1 + ":" + var5, supplier, var0, var2 + 8.0F * var4, Math.round(var3), var4);
   }

   static AbstractWidget preview(Minecraft var0, int var1, int var2, Supplier<?> var3) {
      AbstractWidget abstractwidget = ZSkin.create(var0, var1, var2, var3);
      if (abstractwidget != null) {
         ZSkin.setRotation(abstractwidget, -12.0F, -30.0F);
      }

      return abstractwidget;
   }

   private static void render(String var0, Supplier<?> var1, GuiGraphicsExtractor var2, float var3, int var4, float var5) {
      int i = Math.round(16.0F * var5);
      int j = Math.round(32.0F * var5);
      String s = var0 + ":" + i + "x" + j;
      AbstractWidget abstractwidget = MODELS.get(s);
      if (abstractwidget == null) {
         abstractwidget = ZSkin.create(Minecraft.getInstance(), i, j, var1);
         if (abstractwidget == null) {
            return;
         }

         MODELS.put(s, abstractwidget);
      }

      abstractwidget.setX(Math.round(var3 - i / 2.0F));
      abstractwidget.setY(var4);
      float f = j / 45.0F;
      int k = Math.round(var3 - 21.4F * f);
      int l = Math.round(var4 - 5.0F * f);
      float f1 = 0.0F;
      if (ui != null && ui.over(k, l, k + Math.round(42.8F * f), l + Math.round(55.0F * f))) {
         long i1 = HOVERED.computeIfAbsent(var0, var0x -> System.nanoTime());
         f1 = 180.0F - ((float)(System.nanoTime() - i1) / 1.0E9F * 33.0F + 180.0F) % 360.0F;
      } else {
         HOVERED.remove(var0);
      }

      ZEmotes.applyToWidget(abstractwidget, null);
      ZSkin.setRotation(abstractwidget, 0.0F, f1);
      abstractwidget.extractRenderState(var2, -1, -1, 0.0F);
   }
}
