package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZSkinType;
import java.lang.reflect.Method;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "net.minecraft.client.gui.GuiGraphicsExtractor", remap = false)
public abstract class PreviewPipMixin {
   private static final String E = "entity(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FLorg/joml/Vector3fc;Lorg/joml/Quaternionfc;Lorg/joml/Quaternionfc;IIII)V";
   private static final String B = "book(Lnet/minecraft/client/model/object/book/BookModel;Lnet/minecraft/resources/Identifier;FFFIIII)V";
   private static final String S = "skin(Lnet/minecraft/client/model/Model$Simple;Lnet/minecraft/resources/Identifier;FFFFIIII)V";
   private static final String P = "bannerPattern(Lnet/minecraft/client/model/object/banner/BannerFlagModel;Lnet/minecraft/world/item/DyeColor;Lnet/minecraft/world/level/block/entity/BannerPatternLayers;IIII)V";
   private static Method pose;
   private static Method m00;
   private static Method m11;
   private static Method m20;
   private static Method m21;

   private float[] orevista$t() {
      if (!ZSkinType.pipActive()) {
         return null;
      } else {
         try {
            if (pose == null) {
               pose = this.getClass().getMethod("pose");
            }

            Object object = pose.invoke(this);
            if (m00 == null) {
               Class oclass = object.getClass();
               m00 = oclass.getMethod("m00");
               m11 = oclass.getMethod("m11");
               m20 = oclass.getMethod("m20");
               m21 = oclass.getMethod("m21");
            }

            return new float[]{(Float)m00.invoke(object), (Float)m11.invoke(object), (Float)m20.invoke(object), (Float)m21.invoke(object)};
         } catch (Throwable throwable) {
            return null;
         }
      }
   }

   @ModifyVariable(method = { E, B, S, P }, at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false, require = 0)
    private int orevista$x0(int v) { float[] t = orevista$t(); return t == null ? v : Math.round(v * t[0] + t[2]); }

   @ModifyVariable(method = { E, B, S, P }, at = @At("HEAD"), argsOnly = true, ordinal = 1, remap = false, require = 0)
    private int orevista$y0(int v) { float[] t = orevista$t(); return t == null ? v : Math.round(v * t[1] + t[3]); }

   @ModifyVariable(method = { E, B, S, P }, at = @At("HEAD"), argsOnly = true, ordinal = 2, remap = false, require = 0)
    private int orevista$x1(int v) { float[] t = orevista$t(); return t == null ? v : Math.round(v * t[0] + t[2]); }

   @ModifyVariable(method = { E, B, S, P }, at = @At("HEAD"), argsOnly = true, ordinal = 3, remap = false, require = 0)
    private int orevista$y1(int v) { float[] t = orevista$t(); return t == null ? v : Math.round(v * t[1] + t[3]); }

   @ModifyVariable(method = { E, B, S }, at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false, require = 0)
    private float orevista$scale(float v) { float[] t = orevista$t(); return t == null ? v : v * t[0]; }
}
