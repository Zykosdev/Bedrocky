package dev.bedrockui.menu.mixin.compat;

import dev.bedrockui.menu.ZPackUi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.toasts.ToastManager", remap = false)
public abstract class PackToastDedupeMixin {
   @Inject(method = "addToast", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private void bedrockui$noLatePackToast(@Coerce Object var1, CallbackInfo var2) {
      if (ZPackUi.skipToast(var1)) {
         var2.cancel();
      }
   }
}
