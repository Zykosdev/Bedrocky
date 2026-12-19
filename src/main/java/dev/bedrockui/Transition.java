package dev.bedrockui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;

public final class Transition {
   private static final long ENTER_MS = 300L;
   private static final float SLIDE = 44.0F;
   private static boolean armed;
   private static Screen active;
   private static long start;
   private static boolean pushed;
   private static Screen registered;

   private Transition() {
   }

   public static void show(Minecraft mc, Screen screen) {
      armed = true;

      try {
         mc.setScreenAndShow(screen);
      } finally {
         armed = false;
      }
   }

   static void onScreenInit(Screen screen) {
      if (!(screen instanceof BedrockPauseScreen) && !(screen instanceof BedrockTitleScreen)) {
         if (armed) {
            armed = false;
            active = screen;
            start = System.currentTimeMillis();
         }

         if (screen == active && registered != screen) {
            registered = screen;
            ScreenEvents.beforeExtract(screen).register((s, g, mx, my, td) -> before(s, g));
            ScreenEvents.afterExtract(screen).register((s, g, mx, my, td) -> after(g));
         }
      }
   }

   private static void before(Screen s, GuiGraphicsExtractor g) {
      if (s == active) {
         float f = BpConfig.animations ? Math.min(1.0F, (float)(System.currentTimeMillis() - start) / 300.0F) : 1.0F;
         float f1 = 1.0F - f;
         float f2 = 1.0F - f1 * f1 * f1 * f1;

         for (GuiEventListener guieventlistener : s.children()) {
            if (guieventlistener instanceof AbstractWidget abstractwidget) {
               abstractwidget.setAlpha(f2);
            }
         }

         g.pose().pushMatrix();
         g.pose().translate(-(1.0F - f2) * 44.0F, 0.0F);
         pushed = true;
         if (f >= 1.0F) {
            active = null;
         }
      }
   }

   private static void after(GuiGraphicsExtractor g) {
      if (pushed) {
         pushed = false;
         g.pose().popMatrix();
      }
   }
}
