package dev.bedrockui.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Java's own pause menu is hidden only while Orevista's pause menu is on (it is drawn over it); with that option
 * off Java's pause menu shows normally (before, it was always hidden: an empty, blurred screen).
 * Containers being animated by ContainerAnim draw no background of their own.
 */
@Mixin(Screen.class)
public abstract class ScreenMixin {
    private static java.lang.reflect.Method bedrockui$owns;

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
    private void bedrockui$hideVanillaPause(CallbackInfo ci) {
        if ((Object) this.getClass() == net.minecraft.client.gui.screens.PauseScreen.class && dev.bedrockui.menu.ZPrefs.pauseMenu()) ci.cancel();
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private void bedrockui$containerBackground(GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        try {
            if (bedrockui$owns == null) bedrockui$owns = Class.forName("dev.bedrockui.ContainerAnim").getMethod("owns", Object.class);
            if (Boolean.TRUE.equals(bedrockui$owns.invoke(null, this))) ci.cancel();
        } catch (Throwable ignored) {}
    }
}
