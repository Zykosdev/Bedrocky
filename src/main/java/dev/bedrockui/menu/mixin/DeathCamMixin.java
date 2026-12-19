package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Bedrock's death camera: the third-person distance grows from 0 while the camera glides out (ZDeathCam). */
@Mixin(targets = "net.minecraft.client.Camera", remap = false)
public abstract class DeathCamMixin {
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private float orevista$deathGlide(float distance) {
        try { return distance * dev.bedrockui.menu.ZDeathCam.mixinZoom(); } catch (Throwable t) { return distance; }
    }
}
