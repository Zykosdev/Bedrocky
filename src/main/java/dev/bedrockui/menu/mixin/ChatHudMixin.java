package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZChat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Bedrock shows the in-game chat in the top-left corner instead of above the hotbar. */
@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent", remap = false)
public abstract class ChatHudMixin {
    @ModifyArgs(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V"),
        remap = false, require = 0)
    private void bedrockui$top(Args args) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) return;
        try {
            Object mode = args.get(3);
            java.lang.reflect.Field f = mode.getClass().getDeclaredField("foreground"); f.setAccessible(true); boolean fg = f.getBoolean(mode);
            if (fg) return;
            int h = args.get(1), ticks = args.get(2);
            args.set(1, ZChat.hudHeight((Object) this, h, ticks));
        } catch (Throwable ignored) {}
    }
}
