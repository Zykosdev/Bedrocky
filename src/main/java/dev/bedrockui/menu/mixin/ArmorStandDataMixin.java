package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Right when an entity's synced data arrives (a new armor stand pose): start the blend at once, so not a single
 * frame is drawn in the new pose before it (that was the blink).
 */
@Mixin(targets = "net.minecraft.client.multiplayer.ClientPacketListener", remap = false)
public abstract class ArmorStandDataMixin {
    @Inject(method = "handleSetEntityData", at = @At("TAIL"), remap = false, require = 0)
    private void orevista$standData(CallbackInfo ci) {
        try { dev.bedrockui.menu.ZArmorStand.frame("data"); } catch (Throwable ignored) {}
    }
}
