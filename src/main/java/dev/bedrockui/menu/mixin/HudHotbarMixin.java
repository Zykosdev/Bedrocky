package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZHotbar;
import dev.bedrockui.menu.ZHotbarCompat;
import dev.bedrockui.menu.ZImmersive;
import dev.bedrockui.menu.ZPrefs;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.Hud", remap = false)
public abstract class HudHotbarMixin {
   @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private void orevista$hotbar(GuiGraphicsExtractor var1, @Coerce Object var2, CallbackInfo var3) {
      if (ZHotbarCompat.replaceHotbar() && !ZImmersive.active()) {
         try {
            ZHotbar.draw(var1);
            var3.cancel();
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Hotbar] " + throwable);
         }
      }
   }

   @Inject(method = "extractSelectedItemName", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void orevista$name(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (!ZPrefs.hotbar || dev.bedrockui.menu.ZImmersive.active()) return;
        try { ZHotbar.name(g, this); ci.cancel(); } catch (Throwable t) { System.out.println("[Orevista/Hotbar] " + t); }
    }
}
