package dev.bedrockui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public final class ContainerAnim {
   private static final long OPEN_MS = 380L;
   private static final long CLOSE_MS = 200L;
   private static final float SLIDE = 0.3F;
   private static final Map<Screen, Long> OPEN = new WeakHashMap<>();
   private static final Map<Screen, Long> CLOSING = new WeakHashMap<>();
   private static final Set<Screen> RELEASED = Collections.newSetFromMap(new WeakHashMap<>());
   private static boolean pushed;

   private ContainerAnim() {
   }

   static void register() {
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
         if (BpConfig.containerAnimation) {
            if (screen instanceof AbstractContainerScreen && !OPEN.containsKey(screen)) {
               OPEN.put(screen, System.currentTimeMillis());
               ScreenEvents.beforeExtract(screen).register((s, g, mx, my, td) -> before(s, g));
               ScreenEvents.afterExtract(screen).register((s, g, mx, my, td) -> after(g));
            }
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
   }

   public static boolean owns(Object screen) {
      return BpConfig.containerAnimation && OPEN.containsKey(screen);
   }

   public static boolean interceptClose(Object screen) {
      if (owns(screen) && !RELEASED.contains(screen) && BpConfig.animations) {
         if (!CLOSING.containsKey(screen)) {
            CLOSING.put((Screen)screen, System.currentTimeMillis());
         }

         return true;
      } else {
         return false;
      }
   }

   private static void tick() {
      if (!CLOSING.isEmpty()) {
         long i = System.currentTimeMillis();

         for (Entry<Screen, Long> entry : new ArrayList<>(CLOSING.entrySet())) {
            if (i - entry.getValue() >= 200L) {
               Screen screen = entry.getKey();
               CLOSING.remove(screen);
               RELEASED.add(screen);
               screen.onClose();
            }
         }
      }
   }

   private static void before(Screen s, GuiGraphicsExtractor g) {
      Long olong = OPEN.get(s);
      if (olong != null) {
         long i = System.currentTimeMillis();
         Long olong1 = CLOSING.get(s);
         float f;
         float f1;
         if (olong1 != null) {
            float f2 = Math.min(1.0F, (float)(i - olong1) / 200.0F);
            f = 1.0F - f2;
            f1 = f2 * f2 * f2 * s.height * 0.3F;
         } else {
            float f7 = BpConfig.animations ? Math.min(1.0F, (float)(i - olong) / 380.0F) : 1.0F;
            float f3 = 1.0F - f7;
            f = 1.0F - f3 * f3 * f3;
            float f4 = f7 - 1.0F;
            float f5 = 1.35F;
            float f6 = 1.0F + (f5 + 1.0F) * f4 * f4 * f4 + f5 * f4 * f4;
            f1 = (1.0F - f6) * s.height * 0.3F;
         }

         for (int j = 0; j < 8; j++) {
            int k = (int)((192 + 16 * j / 7) * f);
            int l = s.height * j / 8;
            int i1 = s.height * (j + 1) / 8;
            if (k > 0) {
               SafeBackground.noBackdrop(g, 0, l, s.width, i1, k << 24 | 1052688);
            }
         }

         if (Math.abs(f1) > 0.01F) {
            g.pose().pushMatrix();
            g.pose().translate(0.0F, f1);
            pushed = true;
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
