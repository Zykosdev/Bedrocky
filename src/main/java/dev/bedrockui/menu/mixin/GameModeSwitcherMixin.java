package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** F3 + F4: Java's game mode switcher keeps its logic but is drawn in Bedrock's style (ZGameModeSwitcher). */
@Mixin(targets = "net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen", remap = false)
public abstract class GameModeSwitcherMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$bedrockSwitcher(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        if (dev.bedrockui.menu.ZGameModeSwitcher.draw((net.minecraft.client.gui.screens.Screen) (Object) this, g, mx, my)) ci.cancel();
    }
}
