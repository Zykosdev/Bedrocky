package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZModStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lists (option lists, mod lists...) on Orevista's panel gray, without Java's dirt separators. */
@Mixin(targets = "net.minecraft.client.gui.components.AbstractSelectionList", remap = false)
public abstract class ModStyleListMixin {
    @Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$listBg(GuiGraphicsExtractor g, CallbackInfo ci) {
        try {
            AbstractWidget w = (AbstractWidget) (Object) this;
            if (ZModStyle.listBackground(g, w.getX(), w.getY(), w.getWidth(), w.getHeight())) ci.cancel();
        } catch (Throwable ignored) {}
    }

    @Inject(method = "extractListSeparators", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$separators(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (ZModStyle.listSeparators()) ci.cancel();
    }
}
