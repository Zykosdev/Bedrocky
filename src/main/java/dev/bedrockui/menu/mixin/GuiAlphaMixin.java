package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Bedrock's pause menu fades in and out. Java's GUI has no global opacity, so while the fade runs (and only then)
 * the colour of every rectangle and text the menu draws gets the fade's opacity. Outside the fade nothing changes.
 */
@Mixin(targets = "net.minecraft.client.gui.GuiGraphicsExtractor", remap = false)
public abstract class GuiAlphaMixin {
    @ModifyVariable(method = "fill(IIIII)V", at = @At("HEAD"), argsOnly = true, ordinal = 4, remap = false, require = 0)
    private int orevista$fillAlpha(int color) { return dev.bedrockui.menu.ZAnim.fade(color); }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V", at = @At("HEAD"), argsOnly = true, ordinal = 2, remap = false, require = 0)
    private int orevista$textAlpha(int color) { return dev.bedrockui.menu.ZAnim.fade(color); }

    @ModifyVariable(method = "centeredText(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V", at = @At("HEAD"), argsOnly = true, ordinal = 2, remap = false, require = 0)
    private int orevista$centeredAlpha(int color) { return dev.bedrockui.menu.ZAnim.fade(color); }
}
