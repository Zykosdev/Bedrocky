package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** While a Bedrocky screen is open the GUI uses Bedrock's scale (ZScale): the same look on every monitor. */
@Mixin(targets = "net.minecraft.client.Minecraft", remap = false)
public abstract class ZScaleMixin {
    @ModifyArg(method = "resizeGui()V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;setGuiScale(I)V"), index = 0, remap = false, require = 0)
    private int orevista$bedrockScale(int scale) {
        return dev.bedrockui.menu.ZScale.adjust(scale);
    }
}
