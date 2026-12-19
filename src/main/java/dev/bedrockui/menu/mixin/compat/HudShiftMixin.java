package dev.bedrockui.menu.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.bedrockui.menu.ZHudShift;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "net.minecraft.client.gui.Hud", priority = 2000, remap = false)
public abstract class HudShiftMixin {
   @WrapMethod(method = "extractHotbarAndDecorations", remap = false)
   private void bedrockui$moveHotbarArea(GuiGraphicsExtractor var1, DeltaTracker var2, Operation<Void> var3) {
      boolean flag = ZHudShift.begin(var1);

      try {
         var3.call(var1, var2);
      } finally {
         ZHudShift.end(var1, flag);
      }
   }
}
