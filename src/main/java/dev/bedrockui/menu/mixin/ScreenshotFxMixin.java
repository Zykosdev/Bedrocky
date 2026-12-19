package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every screenshot the game saves (F2 or the pause menu's camera) gets Bedrock's flash and notice (ZShotFx). */
@Mixin(targets = "net.minecraft.client.Screenshot", remap = false)
public abstract class ScreenshotFxMixin {
    @Inject(method = "grab", at = @At("HEAD"), remap = false, require = 0)
    private static void orevista$flash(CallbackInfo ci) {
        try { dev.bedrockui.menu.ZShotFx.onGrab(); } catch (Throwable ignored) {}
    }
}
