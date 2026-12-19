package dev.bedrockui.menu.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bedrock's start-up screen in place of Java's red one (ZStartup); Java's overlay runs if Orevista can't. */
@Mixin(targets = "net.minecraft.client.gui.screens.LoadingOverlay", remap = false)
public abstract class StartupOverlayMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$bedrockStartup(GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        try { if (dev.bedrockui.menu.ZStartup.replace(this, g, mx, my, pt)) ci.cancel(); } catch (Throwable t) { System.out.println("[Orevista/Startup] " + t); }
    }
}
