package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZOwnSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.entity.player.AvatarRenderer", remap = false)
public abstract class AvatarCapeMixin {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL"),
      remap = false,
      require = 0
   )
   private void orevista$cape(@Coerce Object var1, @Coerce Object var2, float var3, CallbackInfo var4) {
      ZOwnSkin.apply(var2);
   }
}
