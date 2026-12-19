package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "New recipe unlocked" in Bedrock's style (ZToasts). */
@Mixin(targets = "net.minecraft.client.gui.components.toasts.RecipeToast", remap = false)
public abstract class ToastRecipeMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;J)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$bedrock(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.gui.Font f, long t, CallbackInfo ci) {
        if (dev.bedrockui.menu.ZToasts.on()) { dev.bedrockui.menu.ZToasts.recipe(this, g); ci.cancel(); }
    }

    public int width() { return dev.bedrockui.menu.ZToasts.on() ? dev.bedrockui.menu.ZToasts.recipeWidth() : 160; }
    public float xPos(int sw, float p) { return dev.bedrockui.menu.ZToasts.on() ? dev.bedrockui.menu.ZToasts.xPos(sw, p, width()) : sw - width() * p; }
    public net.minecraft.sounds.SoundEvent getSoundEvent() { return dev.bedrockui.menu.ZToasts.recipeSound(); }

    @org.spongepowered.asm.mixin.Unique private boolean orevista$shown;

    /** Bedrock's "recipe out" sound when the pop-up leaves. */
    @Inject(method = "update(Lnet/minecraft/client/gui/components/toasts/ToastManager;J)V", at = @At("TAIL"), remap = false, require = 0)
    private void orevista$out(net.minecraft.client.gui.components.toasts.ToastManager m, long t, CallbackInfo ci) {
        Object v = ((net.minecraft.client.gui.components.toasts.Toast) (Object) this).getWantedVisibility();
        boolean show = String.valueOf(v).equals("SHOW");
        if (orevista$shown && !show && dev.bedrockui.menu.ZToasts.on()) dev.bedrockui.menu.ZToasts.play("ui.toast_recipe_out");
        orevista$shown = show;
    }
    public int height() { return dev.bedrockui.menu.ZToasts.on() ? dev.bedrockui.menu.ZToasts.H : 32; }
}
