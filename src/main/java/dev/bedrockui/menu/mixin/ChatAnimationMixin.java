package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ChatAnimation;
import dev.bedrockui.menu.ZPrefs;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.screens.ChatScreen")
public abstract class ChatAnimationMixin {
   @Inject(method = "init()V", at = @At("RETURN"), remap = false, require = 0)
   private void bedrockui$chatAnimStart(CallbackInfo var1) {
      if (ZPrefs.chat()) {
         ChatAnimation.startOpen();
      }
   }

   @Inject(method = "extractRenderState", at = @At("HEAD"), remap = false, require = 0)
   private void bedrockui$chatAnimBegin(GuiGraphicsExtractor var1, int var2, int var3, float var4, CallbackInfo var5) {
      if (ZPrefs.chat()) {
         ChatAnimation.begin(var1, (Screen)(Object)this);
      }
   }

   @Inject(method = "extractRenderState", at = @At("RETURN"), remap = false, require = 0)
   private void bedrockui$chatAnimEnd(GuiGraphicsExtractor var1, int var2, int var3, float var4, CallbackInfo var5) {
      if (ZPrefs.chat()) {
         ChatAnimation.end(var1);
      }
   }

   @Inject(method = "onClose()V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private void bedrockui$chatAnimClose(CallbackInfo var1) {
      if (ZPrefs.chat() && ChatAnimation.startClose()) {
         var1.cancel();
      }
   }
}
