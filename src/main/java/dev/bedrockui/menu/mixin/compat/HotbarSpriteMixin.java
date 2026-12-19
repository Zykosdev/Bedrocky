package dev.bedrockui.menu.mixin.compat;

import dev.bedrockui.menu.ZHotbarCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.GuiGraphicsExtractor", remap = false)
public abstract class HotbarSpriteMixin {
   @Inject(
      method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
      at = @At("HEAD"),
      cancellable = true,
      remap = false,
      require = 0
   )
   private void bedrockui$bedrockHotbarSprite(@Coerce Object var1, Identifier var2, int var3, int var4, int var5, int var6, CallbackInfo var7) {
      if (ZHotbarCompat.sprite((GuiGraphicsExtractor)(Object)this, var2, var3, var4, var5, var6)) {
         var7.cancel();
      }
   }
}
