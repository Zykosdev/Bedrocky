package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before the world is drawn: Bedrock's smooth armor stand pose changes (another place, in case one is missing). */
@Mixin(targets = "net.minecraft.client.renderer.LevelRenderer", remap = false)
public abstract class ArmorStandLevelMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"), remap = false, require = 0)
    private void orevista$standBlend(CallbackInfo ci) {
        try { dev.bedrockui.menu.ZArmorStand.frame("LevelRenderer"); } catch (Throwable ignored) {}
    }
}
