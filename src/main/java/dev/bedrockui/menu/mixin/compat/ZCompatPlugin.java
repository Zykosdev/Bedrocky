package dev.bedrockui.menu.mixin.compat;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Mixins into other mods: each one is applied only when its mod is installed (no errors without it). */
public class ZCompatPlugin implements IMixinConfigPlugin {
    private static boolean has(String id) {
        try { return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id); } catch (Throwable t) { return false; }
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".SpatialHookMixin")) return has("spatial_gui");
        if (mixinClassName.endsWith(".ShoulderIrisMixin")) return has("shouldersurfing") && has("iris");
        if (mixinClassName.endsWith(".KangetsuAnsMixin")) return has("ans") && has("kangetsu");
        return true;
    }

    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
