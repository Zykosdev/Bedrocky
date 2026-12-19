package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZEmotes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Orevista emotes: after the game poses a player, the emote's pose replaces the arms, legs, head and body. */
@Mixin(targets = "net.minecraft.client.model.player.PlayerModel", remap = false)
public abstract class PlayerEmoteMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"), remap = false, require = 0)
    private void orevista$emote(@Coerce Object state, CallbackInfo ci) {
        try {
            int id = state.getClass().getField("id").getInt(state);
            ZEmotes.applyToModel(this, id);
        } catch (Throwable ignored) {}
    }
}
