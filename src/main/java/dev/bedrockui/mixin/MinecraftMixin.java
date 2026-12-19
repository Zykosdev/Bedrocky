package dev.bedrockui.mixin;

import dev.bedrockui.BedrockPauseScreen;
import dev.bedrockui.BedrockUiClient;
import dev.bedrockui.BpConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
   @ModifyVariable(method = {"setScreenAndShow", "setScreen"}, at = @At("HEAD"), argsOnly = true)
   private Screen bedrockui$swapPauseScreen(Screen screen) {
      if (screen != null && screen.getClass().getName().contains("Pause")) {
         BedrockUiClient.LOG.info("setScreen menerima {}", screen.getClass().getName());
      }

      if (screen instanceof BedrockPauseScreen bedrockpausescreen) {
         bedrockpausescreen.replayEnter = true;
         return screen;
      } else {
         return (Screen)(screen != null
               && BpConfig.bedrockPauseMenu
               && screen.getClass() == PauseScreen.class
               && ((PauseScreenAccessor)screen).bedrockui$showPauseMenu()
            ? new BedrockPauseScreen((PauseScreen)screen)
            : screen);
      }
   }
}
