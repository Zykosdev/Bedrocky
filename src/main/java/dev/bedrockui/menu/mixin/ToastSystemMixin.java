package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Java's system messages (world backup, errors...) in Bedrock's style (ZToasts). */
@Mixin(targets = "net.minecraft.client.gui.components.toasts.SystemToast", remap = false)
public abstract class ToastSystemMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;J)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$bedrock(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.gui.Font f, long t, CallbackInfo ci) {
        if (dev.bedrockui.menu.ZToasts.on()) { dev.bedrockui.menu.ZToasts.system(this, g); ci.cancel(); }
    }

    public float xPos(int sw, float p) { return dev.bedrockui.menu.ZToasts.systemX(this, sw, p); }

    @Inject(method = "width()I", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$width(CallbackInfoReturnable<Integer> cir) {
        if (dev.bedrockui.menu.ZToasts.on()) cir.setReturnValue(dev.bedrockui.menu.ZToasts.systemWidth(this));
    }

    @Inject(method = "height()I", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$height(CallbackInfoReturnable<Integer> cir) {
        if (dev.bedrockui.menu.ZToasts.on()) cir.setReturnValue(dev.bedrockui.menu.ZToasts.systemHeight(this));
    }
}
