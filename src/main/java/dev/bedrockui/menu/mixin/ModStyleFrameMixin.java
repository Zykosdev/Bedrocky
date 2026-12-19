package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZModStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A new frame of a screen (forget the last frame's buttons), and Orevista's dark background instead of Java's. */
@Mixin(targets = "net.minecraft.client.gui.screens.Screen", remap = false)
public abstract class ModStyleFrameMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), remap = false, require = 0)
    private void orevista$frame(@Coerce Object g, int mx, int my, float pt, CallbackInfo ci) { ZModStyle.frameStart(); }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$background(GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        try {
            net.minecraft.client.gui.screens.Screen self = (net.minecraft.client.gui.screens.Screen) (Object) this;
            if (ZModStyle.background(g, self.width, self.height)) ci.cancel();
        } catch (Throwable ignored) {}
    }
}
