package dev.bedrockui.menu.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** World loading: no vanilla background under Orevista's loading drawing (drawn once, by the Bedrock loading path). */
@Mixin(targets = "net.minecraft.client.gui.screens.LevelLoadingScreen", remap = false, priority = 1500)
public abstract class LoadingScreensMixin {
    @Inject(method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$levelBg(GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) { if (dev.bedrockui.menu.ZPrefs.loading()) ci.cancel(); }
}
