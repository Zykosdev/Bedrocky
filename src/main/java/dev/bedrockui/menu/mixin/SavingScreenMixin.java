package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZLoading;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Saving world" when you leave: Bedrock's small "Loading..." window with the moving bars. */
@Mixin(targets = "net.minecraft.client.gui.screens.GenericMessageScreen", remap = false, priority = 1500)
public abstract class SavingScreenMixin {
    @Inject(method = "extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$saving(GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        if (!dev.bedrockui.menu.ZPrefs.loading()) return;
        try {
            Screen self = (Screen) (Object) this;
            // opening a world: straight into Bedrock's loading screen (Bedrock has no window before it);
            // leaving one: the small "Loading..." window
            if (dev.bedrockui.menu.ZPrefs.bedrockLoading && ZLoading.entering(self)) ZLoading.render(g, self, mx, my, pt, null, null, 0, true);
            else ZLoading.small(g, self, mx, my, pt);
            ci.cancel();
        } catch (Throwable t) { System.out.println("[Orevista/Loading] " + t); }
    }

    @Inject(method = "init()V", at = @At("TAIL"), remap = false, require = 0)
    private void orevista$hideText(CallbackInfo ci) {
        if (!dev.bedrockui.menu.ZPrefs.loading()) return;
        try {
            java.lang.reflect.Field f = ((Object) this).getClass().getDeclaredField("textWidget");
            f.setAccessible(true);
            Object w = f.get(this);
            w.getClass().getField("visible").setBoolean(w, false);
        } catch (Throwable ignored) {}
    }
}
