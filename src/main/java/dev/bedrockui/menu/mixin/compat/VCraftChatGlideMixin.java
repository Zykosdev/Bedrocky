package dev.bedrockui.menu.mixin.compat;

import dev.bedrockui.menu.ZPrefs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "vcraft.client.gui.scroll.ChatGlide", remap = false)
public abstract class VCraftChatGlideMixin {
   @Inject(method = "active", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private static void bedrockui$offForBedrockChat(CallbackInfoReturnable<Boolean> var0) {
      if (ZPrefs.chat()) {
         var0.setReturnValue(false);
      }
   }
}
