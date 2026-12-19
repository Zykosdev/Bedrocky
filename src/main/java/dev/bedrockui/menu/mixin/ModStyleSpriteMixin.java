package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZModStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Java's widget sprites (buttons, text fields, sliders...) drawn in Bedrock style, for every mod's menus. */
@Mixin(targets = "net.minecraft.client.gui.GuiGraphicsExtractor", remap = false)
public abstract class ModStyleSpriteMixin {
    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$sprite(@Coerce Object pipeline, Identifier id, int x, int y, int w, int h, CallbackInfo ci) {
        if (ZModStyle.sprite((GuiGraphicsExtractor) (Object) this, id, x, y, w, h)) ci.cancel();
    }

    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIF)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$spriteAlpha(@Coerce Object pipeline, Identifier id, int x, int y, int w, int h, float alpha, CallbackInfo ci) {
        if (ZModStyle.sprite((GuiGraphicsExtractor) (Object) this, id, x, y, w, h)) ci.cancel();
    }

    @Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$spriteColor(@Coerce Object pipeline, Identifier id, int x, int y, int w, int h, int color, CallbackInfo ci) {
        if (ZModStyle.sprite((GuiGraphicsExtractor) (Object) this, id, x, y, w, h)) ci.cancel();
    }
}
