package dev.bedrockui.mixin;

import dev.bedrockui.BpConfig;
import dev.bedrockui.ContainerAnim;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
   @Shadow
   protected Slot hoveredSlot;

   @Inject(method = "onClose", at = @At("HEAD"), cancellable = true, require = 0)
   private void bedrockui$close(CallbackInfo ci) {
      if (ContainerAnim.interceptClose(this)) {
         ci.cancel();
      }
   }

   @Inject(method = "extractSlotHighlightBack", at = @At("HEAD"), cancellable = true, require = 0)
   private void bedrockui$highlightBack(GuiGraphicsExtractor g, CallbackInfo ci) {
      if (BpConfig.slotHighlight && this.hoveredSlot != null && this.hoveredSlot.isHighlightable()) {
         ci.cancel();
         int i = this.hoveredSlot.x - 1;
         int j = this.hoveredSlot.y - 1;
         int k = 18;
         double d0 = System.currentTimeMillis() % 1400L / 1400.0 * Math.PI * 2.0;
         int l = 255 + (int)(0.0 * Math.sin(d0));
         g.fill(i, j, i + k, j + k, l << 24 | 4577626);
         int i1 = -12199590;
         int j1 = 0;
         g.fill(i, j, i + k, j + 2, i1);
         g.fill(i, j + k - 2, i + k, j + k, i1);
         g.fill(i, j + 2, i + 2, j + k - 2, i1);
         g.fill(i + k - 2, j + 2, i + k, j + k - 2, i1);
         g.fill(i + 2, j + 2, i + k - 2, j + 3, j1);
         g.fill(i + 2, j + k - 3, i + k - 2, j + k - 2, j1);
         g.fill(i + 2, j + 3, i + 3, j + k - 3, j1);
         g.fill(i + k - 3, j + 3, i + k - 2, j + k - 3, j1);
      }
   }

   @Inject(method = "extractSlotHighlightFront", at = @At("HEAD"), cancellable = true, require = 0)
   private void bedrockui$highlightFront(GuiGraphicsExtractor g, CallbackInfo ci) {
      if (BpConfig.slotHighlight) {
         ci.cancel();
      }
   }
}
