package dev.bedrockui.menu.mixin.compat;

import dev.bedrockui.menu.ZPackUi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.Minecraft", remap = false)
public abstract class PackReloadFrameMixin {
   @Inject(method = "reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"), remap = false, require = 0)
   private void bedrockui$freezeWorldFrame(CallbackInfoReturnable<?> var1) {
      ZPackUi.beforeReload();
   }
}
