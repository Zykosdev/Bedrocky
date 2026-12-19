package dev.bedrockui.menu;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;

/**
 * Layer added to Actions & Beyond's player model (GeckoLib): it draws Kangetsu Visuals' cosmetics
 * (hats, wings, auras...), which Kangetsu only adds to Minecraft's normal player model. See ZKangetsuBridge.
 */
public class ZKangetsuLayer extends GeoRenderLayer<GeoAnimatable, Object, GeoRenderState> {
    public ZKangetsuLayer(GeoRenderer<GeoAnimatable, Object, GeoRenderState> renderer) {
        super(renderer);
    }

    @Override
    public void submitRenderTask(RenderPassInfo<GeoRenderState> info, SubmitNodeCollector collector) {
        ZKangetsuBridge.submit(this, info, collector);
    }
}
