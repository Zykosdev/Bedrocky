package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before every frame: Bedrock's smooth armor stand pose changes (ZArmorStand.frame). */
@Mixin(targets = "net.minecraft.client.renderer.GameRenderer", remap = false)
public abstract class ArmorStandBlendMixin {
    @Inject(method = { "render", "renderLevel" }, at = @At("HEAD"), remap = false, require = 0)
    private void orevista$standBlend(CallbackInfo ci) {
        try { dev.bedrockui.menu.ZArmorStand.frame("GameRenderer"); } catch (Throwable ignored) {}
    }
}
