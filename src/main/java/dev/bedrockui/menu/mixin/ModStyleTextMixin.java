package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.TogHover;
import dev.bedrockui.menu.ZModStyle;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.renderer.state.gui.GuiTextRenderState", remap = false)
public abstract class ModStyleTextMixin {
   @Shadow(remap = false)
   @Final
   @Mutable
   private int color;
   @Shadow(remap = false)
   @Final
   @Mutable
   private boolean dropShadow;
   @Shadow(remap = false)
   @Final
   private int x;
   @Shadow(remap = false)
   @Final
   private int y;
   @Shadow(remap = false)
   @Final
   private FormattedCharSequence text;

   @Inject(method = "<init>", at = @At("RETURN"), remap = false, require = 0)
   private void orevista$color(CallbackInfo var1) {
      if (ZModStyle.labelColor(this.color & 16777215)) {
         String s = null;

         try {
            StringBuilder stringbuilder = new StringBuilder();
            this.text.accept((var1x, var2x, var3x) -> {
               stringbuilder.appendCodePoint(var3x);
               return stringbuilder.length() < 16;
            });
            s = stringbuilder.toString();
         } catch (Throwable throwable) {
         }

         int i = TogHover.textColorHook(this.color, this.x, this.y, s);
         if (i != this.color) {
            this.color = i;
            this.dropShadow = false;
         }
      }
   }
}
