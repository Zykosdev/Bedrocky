package dev.bedrockui.menu.mixin;

import com.mojang.renderpearl.api.textures.FilterMode;
import dev.bedrockui.menu.ZInventory;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.client.gui.render.GuiItemAtlas.SlotView;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.render.GuiRenderer", remap = false)
public abstract class GuiRendererAtlasMixin {
   @Shadow(remap = false)
   private int cachedGuiScale;
   private static float orevista$ratio;

   @ModifyArg(method = "prepareItemElements",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;prepareItemAtlas(Ljava/util/Set;I)Lnet/minecraft/client/gui/render/GuiItemAtlas;"),
            index = 1, remap = false, require = 0)
    private int orevista$sharpItems(int slotSize) {
        int want = dev.bedrockui.menu.ZInventory.atlasSizeFor(slotSize);
        if (dev.bedrockui.menu.ZInventory.atlasChanged(want)) {
            try {
                java.lang.reflect.Method m = ((Object) this).getClass().getDeclaredMethod("invalidateItemAtlas");
                m.setAccessible(true);
                m.invoke(this);
            } catch (Throwable t) {
                Throwable c = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
                dev.bedrockui.menu.ZInventory.atlasFail(String.valueOf(c));
            }
        }
        return want;
    }

   @Inject(method = "submitBlitFromItemAtlas", at = @At("HEAD"), remap = false, require = 0)
   private void orevista$measure(GuiItemRenderState var1, SlotView var2, CallbackInfo var3) {
      orevista$ratio = 1.0F;

      try {
         int i = ZInventory.atlasSlot();
         Object object = var1.pose();
         float f = (Float)object.getClass().getMethod("m00").invoke(object);
         float f1 = (Float)object.getClass().getMethod("m01").invoke(object);
         float f2 = (float)Math.sqrt(f * f + f1 * f1);
         float f3 = 16.0F * f2 * Math.max(1, this.cachedGuiScale);
         if (i > 0 && f3 > 0.0F) {
            orevista$ratio = i / f3;
         }
      } catch (Throwable throwable) {
      }
   }

   /** Vanilla picks the nearest atlas pixel; shrinking a double-size render that way gives jagged edges, so smooth it. */
    @ModifyArg(method = "submitBlitFromItemAtlas",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"),
            index = 0, remap = false, require = 0)
    private com.mojang.renderpearl.api.textures.FilterMode orevista$smooth(com.mojang.renderpearl.api.textures.FilterMode mode) {
        return dev.bedrockui.menu.ZInventory.smoothItems(orevista$ratio) ? com.mojang.renderpearl.api.textures.FilterMode.LINEAR : mode;
    }
}
