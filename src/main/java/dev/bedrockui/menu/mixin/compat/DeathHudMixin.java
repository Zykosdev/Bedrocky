package dev.bedrockui.menu.mixin.compat;

import dev.bedrockui.menu.ZDeathHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.Hud", priority = 2000, remap = false)
public abstract class DeathHudMixin {
   @Inject(method = "extractChat", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private void bedrockui$noChatWhileDead(CallbackInfo var1) {
      if (ZDeathHud.dead()) {
         var1.cancel();
      }
   }
}
