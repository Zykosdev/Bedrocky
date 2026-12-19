package dev.bedrockui;

import dev.bedrockui.mixin.PauseScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BedrockUiClient implements ClientModInitializer {
   public static final Logger LOG = LoggerFactory.getLogger("bedrockui");
   private static PauseScreen pending;
   private static PauseScreen swappedFrom;
   public static volatile boolean suppressFallback;

   @Override
   public void onInitializeClient() {
      BpConfig.load();
      BpOverlay.register();
      ContainerAnim.register();
      HudFade.register();
      LOG.info("Orevista loaded (build 22, pause={}, title={}, animations={})", BpConfig.bedrockPauseMenu, BpConfig.bedrockTitleScreen, BpConfig.animations);
      ScreenEvents.BEFORE_INIT.register((client, screen, w, h) -> {
         if (!suppressFallback) {
            if (screen.getClass() == PauseScreen.class && client.level == null) {
               try {
                  client.setScreenAndShow((Screen)(BpConfig.bedrockTitleScreen ? new BedrockTitleScreen(new TitleScreen()) : new TitleScreen()));
               } catch (Throwable throwable) {
                  LOG.error("Failed to return to the title screen", throwable);
               }
            } else if (BpConfig.bedrockTitleScreen && screen.getClass() == TitleScreen.class) {
               try {
                  LOG.info("title screen replaced");
                  client.setScreenAndShow(new BedrockTitleScreen((TitleScreen)screen));
               } catch (Throwable throwable1) {
                  LOG.error("Failed to replace the title screen", throwable1);
               }
            } else if (BpConfig.bedrockPauseMenu && screen.getClass() == PauseScreen.class && showsMenu(screen)) {
               try {
                  swappedFrom = (PauseScreen)screen;
                  LOG.info("swap via BEFORE_INIT");
                  client.setScreenAndShow(new BedrockPauseScreen((PauseScreen)screen));
               } catch (Throwable throwable2) {
                  swappedFrom = null;
                  LOG.error("Direct swap failed, using the tick fallback", throwable2);
                  pending = (PauseScreen)screen;
               }
            }
         }
      });
      ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
         Transition.onScreenInit(screen);
         if (!suppressFallback && screen.getClass() == PauseScreen.class) {
            if (screen == swappedFrom) {
               swappedFrom = null;
            } else if (BpConfig.bedrockPauseMenu) {
               if (showsMenu(screen)) {
                  LOG.info("swap via AFTER_INIT");

                  try {
                     client.setScreenAndShow(new BedrockPauseScreen((PauseScreen)screen));
                  } catch (Throwable throwable) {
                     LOG.warn("Swap in AFTER_INIT failed, using the tick fallback: {}", throwable.toString());
                     pending = (PauseScreen)screen;
                  }
               }
            }
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         PauseScreen pausescreen = pending;
         pending = null;
         if (pausescreen != null) {
            LOG.info("swap via END_CLIENT_TICK");
            client.setScreenAndShow(new BedrockPauseScreen(pausescreen));
         }
      });
   }

   private static boolean showsMenu(Screen screen) {
      try {
         return ((PauseScreenAccessor)screen).bedrockui$showPauseMenu();
      } catch (Throwable throwable) {
         LOG.warn("showPauseMenu accessor failed: {}", throwable.toString());
         return true;
      }
   }
}
