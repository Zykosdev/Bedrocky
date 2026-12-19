package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.TogHover;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent", remap = false)
public abstract class ChatBgMixin {
   @ModifyArg(
      method = "extractRenderState",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V", remap = false),
      index = 4,
      require = 0,
      remap = false
   )
   private int bedrockui$bg(int var1) {
      return TogHover.chatBg(var1);
   }
}
