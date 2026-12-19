package dev.bedrockui.menu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While Orevista's settings draw an inventory small as a preview, the 3D player is not drawn by the inventory (the game
 * draws it apart, so it would not shrink with the picture): its box is kept and the settings draw it in the right place.
 */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.InventoryScreen", remap = false)
public abstract class InventoryDollMixin {
    @Inject(method = "extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIIFFFLnet/minecraft/world/entity/LivingEntity;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void orevista$previewDoll(net.minecraft.client.gui.GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int scale, float off,
                                             float mx, float my, net.minecraft.world.entity.LivingEntity e, CallbackInfo ci) {
        if (!dev.bedrockui.menu.ZOrevista.previewing || !(e instanceof net.minecraft.world.entity.player.Player)) return;   // other entities (the armor stand) are shrunk by PreviewPipMixin
        dev.bedrockui.menu.ZOrevista.dollBox = new int[] { x0, y0, x1 - x0, y1 - y0 };
        ci.cancel();
    }
}
