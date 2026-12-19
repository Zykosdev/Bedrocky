package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With Bedrock pop-ups, Java's own "toast in / out" swoosh is silenced: each pop-up plays Bedrock's sound instead. */
@Mixin(targets = "net.minecraft.client.gui.components.toasts.Toast$Visibility", remap = false)
public abstract class ToastSoundMixin {
    @Inject(method = "playSound(Lnet/minecraft/client/sounds/SoundManager;)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$quiet(net.minecraft.client.sounds.SoundManager m, CallbackInfo ci) {
        if (dev.bedrockui.menu.ZToasts.on()) ci.cancel();
    }
}
