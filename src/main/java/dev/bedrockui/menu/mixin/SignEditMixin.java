package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bedrock's sign editor (ZSign) over the game's own sign screens: drawn by Orevista, typed by the game. */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen", remap = false)
public abstract class SignEditMixin {
    @Inject(method = "init()V", at = @At("RETURN"), remap = false, require = 0)
    private void orevista$init(CallbackInfo ci) {
        if (dev.bedrockui.menu.ZSign.bedrock(this)) dev.bedrockui.menu.ZSign.afterInit((net.minecraft.client.gui.screens.Screen) (Object) this);
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$draw(net.minecraft.client.gui.GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        if (!dev.bedrockui.menu.ZSign.bedrock(this)) return;
        dev.bedrockui.menu.ZSign.draw((net.minecraft.client.gui.screens.Screen) (Object) this, g);
        ci.cancel();
    }
}
