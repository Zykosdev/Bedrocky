package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZModStyle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks the drawing of one widget, so its label can follow the Bedrock button it sits on. */
@Mixin(targets = "net.minecraft.client.gui.components.AbstractWidget", remap = false)
public abstract class ModStyleWidgetMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), remap = false, require = 0)
    private void orevista$start(@Coerce Object g, int mx, int my, float pt, CallbackInfo ci) { ZModStyle.widgetStart(); }

    @Inject(method = "extractRenderState", at = @At("RETURN"), remap = false, require = 0)
    private void orevista$end(@Coerce Object g, int mx, int my, float pt, CallbackInfo ci) { ZModStyle.widgetEnd(); }
}
