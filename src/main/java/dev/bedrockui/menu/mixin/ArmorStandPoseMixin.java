package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bedrock's armor stand poses: crouch + use on a stand changes its pose instead of Java's item swap (ZArmorStand). */
@Mixin(targets = "net.minecraft.client.multiplayer.MultiPlayerGameMode", remap = false)
public abstract class ArmorStandPoseMixin {
    @SuppressWarnings({ "rawtypes", "unchecked" })
    @Inject(method = { "interact", "interactAt" }, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$standPose(CallbackInfoReturnable cir) {
        try {
            Object r = dev.bedrockui.menu.ZArmorStand.interact();
            if (r != null) cir.setReturnValue(r);
        } catch (Throwable ignored) {}
    }
}
