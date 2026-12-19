package dev.bedrockui.menu.mixin.compat;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Spatial GUI: Bedrocky's inventory and container screens count as Java's (its "Inventory" and "Containers"
 * switches and its per-screen lists). Other screens: Spatial GUI decides as always.
 */
@Pseudo
@Mixin(targets = "org.tastytrash.spatialGUI.client.SpatialGUIClient", remap = false)
public abstract class SpatialHookMixin {
    @Inject(method = "shouldHookScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isSameThread()Z"), cancellable = true, remap = false, require = 0)
    private static void orevista$bedrockyScreens(Screen screen, CallbackInfoReturnable<Boolean> cir) {
        if (!dev.bedrockui.menu.ZPrefs.spatialCompat) return;
        Boolean b = dev.bedrockui.menu.ZSpatial.decide(screen);
        if (b != null) cir.setReturnValue(b);
    }
}
