package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZLoading;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every loading screen goes through ONE drawing: Orevista's Bedrock loading (or the small "Loading..." window when
 * leaving a world, which SavingScreenMixin draws). Drawing a screen twice per frame stacked layers until the game froze.
 */
@Mixin(targets = "dev.bedrockui.BedrockLoading", remap = false)
public abstract class BedrockLoadingMixin {
    private static boolean orevista$small(Screen s) { return s != null && s.getClass().getName().endsWith("GenericMessageScreen"); }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/screens/Screen;IIFLnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;IZ)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void bedrockui$bedrock(GuiGraphicsExtractor g, Screen screen, int mx, int my, float pt,
                                          Component title, Component sub, int percent, boolean bg, CallbackInfo ci) {
        if (!dev.bedrockui.menu.ZPrefs.loading()) return;
        try {
            if (!orevista$small(screen)) ZLoading.render(g, screen, mx, my, pt, title, sub, percent, bg);
            ci.cancel();
        } catch (Throwable t) { System.out.println("[Orevista/Loading] " + t); }
    }

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/screens/Screen;IIFLnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;I)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void orevista$bedrock8(GuiGraphicsExtractor g, Screen screen, int mx, int my, float pt,
                                          Component title, Component sub, int percent, CallbackInfo ci) {
        if (!dev.bedrockui.menu.ZPrefs.loading()) return;
        try {
            if (!orevista$small(screen)) ZLoading.render(g, screen, mx, my, pt, title, sub, percent, true);
            ci.cancel();
        } catch (Throwable t) { System.out.println("[Orevista/Loading] " + t); }
    }
}
