package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZOwnSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.player.AbstractClientPlayer", remap = false)
public abstract class OwnSkinMixin {
   @Inject(method = "getSkin()Lnet/minecraft/world/entity/player/PlayerSkin;", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
   private void orevista$ownSkin(CallbackInfoReturnable<Object> var1) {
      Object object = var1.getReturnValue();
      Object object1 = ZOwnSkin.ownSkin(this, object);
      if (object1 != object) {
         var1.setReturnValue(object1);
      }
   }
}
