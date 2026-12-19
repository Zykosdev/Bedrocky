package dev.bedrockui;

import dev.bedrockui.menu.ZDeathHud;
import dev.bedrockui.menu.ZHudShift;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

public final class HudFade {
   private static final String[] ELEMENTS = new String[]{
      "hotbar", "info_bar", "experience_level", "health_bar", "armor_bar", "food_bar", "air_bar", "mount_health", "held_item_tooltip"
   };
   private static float current = 1.0F;
   private static float scope = 1.0F;
   private static int idleTicks;
   private static double lx;
   private static double ly;
   private static double lz;
   private static float lyaw;
   private static float lpitch;
   private static float lhealth;
   private static int lfood;
   private static int lslot = -1;

   private HudFade() {
   }

   public static float scopeAlpha() {
      return scope;
   }

   static void register() {
      ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));

      for (String s : ELEMENTS) {
         try {
            HudElementRegistry.replaceElement(Identifier.fromNamespaceAndPath("minecraft", s), original -> (g, t) -> wrap(original, g, t));
         } catch (Throwable throwable) {
            BedrockUiClient.LOG.warn("Could not wrap HUD element {}: {}", s, throwable.toString());
         }
      }

      ZDeathHud.register();
   }

   private static void wrap(HudElement original, GuiGraphicsExtractor g, DeltaTracker t) {
      int i = ZHudShift.elementOffset();
      if (i != 0) {
         g.pose().pushMatrix();
         g.pose().translate(0.0F, -i);
      }

      scope = BpConfig.hudFade ? current : 1.0F;

      try {
         original.extractRenderState(g, t);
      } finally {
         scope = 1.0F;
         if (i != 0) {
            g.pose().popMatrix();
         }
      }
   }

   private static void tick(Minecraft mc) {
      LocalPlayer localplayer = mc.player;
      if (localplayer != null && BpConfig.hudFade) {
         boolean flag = mc.gui.screen() != null;
         double d0 = localplayer.getX() - lx;
         double d1 = localplayer.getY() - ly;
         double d2 = localplayer.getZ() - lz;
         if (d0 * d0 + d1 * d1 + d2 * d2 > 1.0E-4) {
            flag = true;
         }

         if (Math.abs(localplayer.getYRot() - lyaw) > 0.5F || Math.abs(localplayer.getXRot() - lpitch) > 0.5F) {
            flag = true;
         }

         float f = localplayer.getHealth();
         int i = localplayer.getFoodData().getFoodLevel();
         int j = localplayer.getInventory().getSelectedSlot();
         if (f != lhealth || i != lfood || j != lslot) {
            flag = true;
         }

         if (mc.options.keyAttack.isDown() || mc.options.keyUse.isDown()) {
            flag = true;
         }

         lx = localplayer.getX();
         ly = localplayer.getY();
         lz = localplayer.getZ();
         lyaw = localplayer.getYRot();
         lpitch = localplayer.getXRot();
         lhealth = f;
         lfood = i;
         lslot = j;
         idleTicks = flag ? 0 : idleTicks + 1;
         float f1 = idleTicks > BpConfig.hudFadeSeconds * 20 ? BpConfig.hudOpacity / 100.0F : 1.0F;
         current = current + (f1 - current) * (f1 > current ? 0.45F : 0.07F);
         if (Math.abs(f1 - current) < 0.004F) {
            current = f1;
         }
      } else {
         current = 1.0F;
         idleTicks = 0;
         lslot = -1;
      }
   }
}
