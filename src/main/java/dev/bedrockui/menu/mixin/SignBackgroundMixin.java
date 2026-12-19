package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bedrock's sign editor has no background at all: the world stays as it is behind the sign (no dimming, no blur). */
@Mixin(targets = "net.minecraft.client.gui.screens.Screen", remap = false)
public abstract class SignBackgroundMixin {
    @Inject(method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$noSignBackground(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        Object self = this;
        if (self.getClass().getName().startsWith("net.minecraft.client.gui.screens.inventory.") && self.getClass().getName().endsWith("SignEditScreen")
                && dev.bedrockui.menu.ZSign.bedrock(self)) ci.cancel();
    }
}
