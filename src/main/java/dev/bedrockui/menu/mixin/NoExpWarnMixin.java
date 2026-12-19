package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.TogHover;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.Gui", priority = 500, remap = false)
public abstract class NoExpWarnMixin {
   @Inject(method = "setScreen(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
   private void bedrockui$noExperimentalWarning(Screen var1, CallbackInfo var2) {
      if (TogHover.skipExperimental(var1)) {
         var2.cancel();
      }
   }
}
