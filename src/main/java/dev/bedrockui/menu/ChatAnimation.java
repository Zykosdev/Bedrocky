package dev.bedrockui.menu;

import dev.bedrockui.BpConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;

public final class ChatAnimation {
   private static final long DURATION_NS = 400000000L;
   private static long openedAt;
   private static long closingAt;
   private static boolean closing;
   private static boolean closeFinished;
   private static boolean pushed;

   private ChatAnimation() {
   }

   public static void startOpen() {
      if (ZPrefs.chat()) {
         openedAt = System.nanoTime();
         closingAt = 0L;
         closing = false;
         closeFinished = false;
         pushed = false;
      }
   }

   public static boolean startClose() {
      if (ZPrefs.chat() && BpConfig.animations && openedAt != 0L && !closeFinished) {
         if (!closing) {
            closing = true;
            closingAt = System.nanoTime();
         }

         return true;
      } else {
         return false;
      }
   }

   private static float progress() {
      if (ZPrefs.chat() && BpConfig.animations && openedAt != 0L) {
         long i = System.nanoTime();
         long j = closing ? i - closingAt : i - openedAt;
         float f = Math.max(0.0F, Math.min(1.0F, (float)j / 4.0E8F));
         float f1 = 1.0F - f;
         float f2 = 1.0F - f1 * f1 * f1;
         return closing ? 1.0F - f2 : f2;
      } else {
         return 1.0F;
      }
   }

   public static int backgroundColor() {
      int i = Math.round(179.0F * progress());
      return i << 24;
   }

   public static void begin(GuiGraphicsExtractor var0, Screen var1) {
      if (ZPrefs.chat() && BpConfig.animations && openedAt != 0L) {
         float f = progress();

         for (Object object : var1.children()) {
            if (object instanceof AbstractWidget abstractwidget) {
               abstractwidget.setAlpha(f);
            }
         }

         Matrix3x2fStack matrix3x2fstack = var0.pose();
         matrix3x2fstack.pushMatrix();
         matrix3x2fstack.translate(BedChat.slideX(f), 0.0F);
         pushed = true;
      }
   }

   public static void end(GuiGraphicsExtractor var0) {
      if (pushed) {
         pushed = false;
         var0.pose().popMatrix();
      }

      if (closing && !closeFinished && System.nanoTime() - closingAt >= 400000000L) {
         closeFinished = true;
         closing = false;
         openedAt = 0L;
         Minecraft.getInstance().gui.setScreen(null);
      }
   }
}
