package dev.bedrockui;

import dev.bedrockui.menu.TogHover;
import java.lang.reflect.Method;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

final class BpOverlay {
   private static long appearStart;
   private static boolean wasActive;

   private BpOverlay() {
   }

   static void register() {
      HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("bedrockui", "overlay"), (g, tracker) -> render(g));
   }

   private static void render(GuiGraphicsExtractor var0) {
      if (!TogHover.debugOpen()) {
         Minecraft minecraft = Minecraft.getInstance();
         boolean flag = BpConfig.showCoordinates || BpConfig.showFps || BpConfig.showDaysPlayed || BpConfig.showDirection;
         boolean flag1 = flag && minecraft.level != null && minecraft.player != null;
         if (flag1 && !wasActive) {
            appearStart = System.currentTimeMillis();
         }

         wasActive = flag1;
         if (flag1) {
            ArrayList arraylist = new ArrayList();
            Entity entity = minecraft.getCameraEntity();
            if (BpConfig.showCoordinates && entity != null) {
               arraylist.add(new BpOverlay.Line("Position: " + entity.getBlockX() + ", " + entity.getBlockY() + ", " + entity.getBlockZ(), 16777215));
            }

            if (BpConfig.showDirection && entity != null) {
               Direction direction = entity.getDirection();
               String s = direction.getName();
               arraylist.add(new BpOverlay.Line("Facing: " + Character.toUpperCase(s.charAt(0)) + s.substring(1), 16777215));
            }

            if (BpConfig.showFps) {
               int k2 = minecraft.getFps();
               arraylist.add(new BpOverlay.Line("FPS: " + k2, k2 >= 50 ? 8191868 : (k2 >= 30 ? 16771947 : 16739179)));
            }

            if (BpConfig.showDaysPlayed) {
               arraylist.add(new BpOverlay.Line("Days played: " + days(minecraft), 16777215));
            }

            float f2 = BpConfig.animations ? Math.min(1.0F, (float)(System.currentTimeMillis() - appearStart) / 420.0F) : 1.0F;
            float f3 = 1.0F - f2;
            float f = 1.0F - f3 * f3 * f3;
            int i = (int)(255.0F * f);
            if (i >= 8) {
               int j = minecraft.getWindow().getGuiScaledWidth();
               int k = Math.max(26, (int)(minecraft.getWindow().getGuiScaledHeight() * BpConfig.overlayY / 100.0F));
               int l = (int)((1.0F - f) * 30.0F);
               int i1 = k;

               for (int j1 = 0; j1 < arraylist.size(); j1++) {
                  BpOverlay.Line bpoverlay$line = (BpOverlay.Line)arraylist.get(j1);
                  MutableComponent mutablecomponent = Component.literal(bpoverlay$line.text());
                  int k1 = minecraft.font.width(mutablecomponent);
                  int l1 = k1 + 10;
                  int i2 = BpConfig.overlayRight ? j - l1 - 2 + l : 2 - l;
                  float f1 = Math.max(0.0F, Math.min(1.0F, f * 1.4F - j1 * 0.18F));
                  int j2 = (int)(i * f1);
                  if (j2 < 8) {
                     i1 += 15;
                  } else {
                     var0.fill(i2, i1 - 2, i2 + l1, i1 + 11, (int)(144.0F * f1) << 24);
                     var0.text(minecraft.font, mutablecomponent, i2 + 5, i1, j2 << 24 | bpoverlay$line.rgb());
                     i1 += 15;
                  }
               }
            }
         }
      }
   }

   private static long days(Minecraft mc) {
      Object object = mc.level;
      long i = tryLong(object, "getGameTime");
      if (i < 0L) {
         try {
            Object object1 = object.getClass().getMethod("getLevelData").invoke(object);
            i = tryLong(object1, "getGameTime");
         } catch (Throwable throwable) {
         }
      }

      return i < 0L ? 0L : i / 24000L;
   }

   private static long tryLong(Object target, String method) {
      try {
         Method methodx = target.getClass().getMethod(method);
         return ((Number)methodx.invoke(target)).longValue();
      } catch (Throwable throwable) {
         return -1L;
      }
   }

   private record Line(String text, int rgb) {
   }
}
