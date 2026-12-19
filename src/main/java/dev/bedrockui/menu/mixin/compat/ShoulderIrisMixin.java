package dev.bedrockui.menu.mixin.compat;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.irisshaders.iris.pipeline.IrisPipelines;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Shoulder Surfing (and Shoulders and Beyond, which has it inside) + Iris 1.12.3: Shoulder Surfing gives its glint pipeline
 * a SHADOW key through Iris's main-pipeline call, and the new Iris stops the game ("Cannot assign shadow shader
 * SHADOW_TRANSLUCENT to main pipeline shouldersurfing:pipeline/glint_translucent"). Shadow keys go to the shadow call;
 * anything else Iris still refuses is logged instead of stopping the game.
 */
@Pseudo
@Mixin(targets = "com.github.exopandora.shouldersurfing.compat.iris.IrisCompat", remap = false)
public abstract class ShoulderIrisMixin {
    @Redirect(method = "assignPipelines", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/pipeline/IrisPipelines;assignPipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/irisshaders/iris/pipeline/programs/ShaderKey;)V"),
            remap = false, require = 0)
    private static void orevista$assign(RenderPipeline pipeline, ShaderKey key) {
        dev.bedrockui.menu.ZPrefs.load();
        try {
            if (dev.bedrockui.menu.ZPrefs.shoulderIrisFix && key.isShadow()) IrisPipelines.assignPipelineShadow(pipeline, key);
            else IrisPipelines.assignPipeline(pipeline, key);
        } catch (IllegalArgumentException | IllegalStateException e) {
            if (!dev.bedrockui.menu.ZPrefs.shoulderIrisFix) throw e;
            System.out.println("[Orevista/ShoulderIris] skipped " + e.getMessage());
        }
    }
}
