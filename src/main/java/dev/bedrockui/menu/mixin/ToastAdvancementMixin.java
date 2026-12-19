package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Advancements in Bedrock's style (ZToasts). */
@Mixin(targets = "net.minecraft.client.gui.components.toasts.AdvancementToast", remap = false)
public abstract class ToastAdvancementMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;J)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$bedrock(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.gui.Font f, long t, CallbackInfo ci) {
        if (dev.bedrockui.menu.ZToasts.on() && dev.bedrockui.menu.ZToasts.advancement(this, g)) ci.cancel();
    }

    public int width() { return dev.bedrockui.menu.ZToasts.on() ? dev.bedrockui.menu.ZToasts.advancementWidth(this) : 160; }
    public float xPos(int sw, float p) { return dev.bedrockui.menu.ZToasts.on() ? dev.bedrockui.menu.ZToasts.xPos(sw, p, width()) : sw - width() * p; }

    /** Bedrock's pop-up sound for every advancement (challenges keep Java's fanfare). */
    @Inject(method = "getSoundEvent()Lnet/minecraft/sounds/SoundEvent;", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void orevista$sound(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.sounds.SoundEvent> cir) {
        if (cir.getReturnValue() == null && dev.bedrockui.menu.ZToasts.on()) cir.setReturnValue(dev.bedrockui.menu.ZToasts.sound());
    }

    public int height() { return dev.bedrockui.menu.ZToasts.on() ? dev.bedrockui.menu.ZToasts.H : 32; }
}
