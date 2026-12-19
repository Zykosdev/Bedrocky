package dev.bedrockui.menu.mixin.compat;

import dev.bedrockui.menu.ZChatInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.AbstractWidget", priority = 2000, remap = false)
public abstract class ChatInputScaleMixin {
   @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private void bedrockui$bedrockChatInput(@Coerce Object var1, int var2, int var3, float var4, CallbackInfo var5) {
      if (ZChatInput.draw(this, var1)) {
         var5.cancel();
      }
   }

   @Inject(method = "extractRenderState", at = @At("RETURN"), remap = false, require = 0)
   private void bedrockui$bedrockChatInputEnd(@Coerce Object var1, int var2, int var3, float var4, CallbackInfo var5) {
      ZChatInput.end(this, var1);
   }
}
