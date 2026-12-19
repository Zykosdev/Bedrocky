package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.BedChat;
import dev.bedrockui.menu.ZChat;
import dev.bedrockui.menu.ZChatKeys;
import dev.bedrockui.menu.ZKeys;
import dev.bedrockui.menu.ZPrefs;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.gui.screens.ChatScreen", remap = false)
public abstract class ChatScreenMixin {
   @Inject(method = "init()V", at = @At("RETURN"), remap = false, require = 0)
    private void bedrockui$init(CallbackInfo ci) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) return;
        try { ZChat.afterInit((Screen) (Object) this); } catch (Throwable ignored) {}
    }

   @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void bedrockui$bg(GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) return;
        try { ZChat.background((Screen) (Object) this, g); ci.cancel(); } catch (Throwable ignored) {}
    }

   @Inject(method = "extractRenderState", at = @At("HEAD"), remap = false, require = 0)
    private void bedrockui$mouse(GuiGraphicsExtractor g, int mx, int my, float pt, CallbackInfo ci) {
        if (dev.bedrockui.menu.ZPrefs.chat()) ZChat.mouse(mx, my);
    }

   @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0), remap = false, require = 0)
    private void bedrockui$chrome(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) { g.fill(x0, y0, x1, y1, color); return; }
        try { ZChat.chrome((Screen) (Object) this, g); } catch (Throwable t) { g.fill(x0, y0, x1, y1, color); }
    }

   @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/CommandSuggestions;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"), remap = false, require = 0)
    private void bedrockui$suggestDraw(net.minecraft.client.gui.components.CommandSuggestions sg, GuiGraphicsExtractor g, int mx, int my) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) { sg.extractRenderState(g, mx, my); return; }
        ZChat.suggestRender((Screen) (Object) this, sg, g, mx, my);
    }

   @Redirect(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/CommandSuggestions;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;)Z"), remap = false, require = 0)
    private boolean bedrockui$suggestClick(net.minecraft.client.gui.components.CommandSuggestions sg, MouseButtonEvent e) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) return sg.mouseClicked(e);
        return ZChat.suggestClick((Screen) (Object) this, sg, e);
    }

   @Inject(method = "extractRenderState", at = @At("RETURN"), remap = false, require = 0)
   private void bedrockui$overlay(GuiGraphicsExtractor var1, int var2, int var3, float var4, CallbackInfo var5) {
      if (ZPrefs.chat()) {
         try {
            BedChat.overlay((Screen)(Object)this, var1);
         } catch (Throwable throwable) {
         }
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void bedrockui$click(MouseButtonEvent e, boolean dbl, CallbackInfoReturnable<Boolean> cir) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) return;
        try { if (ZChat.click((Screen) (Object) this, e.x(), e.y())) cir.setReturnValue(true); } catch (Throwable ignored) {}
    }

   @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void bedrockui$scroll(double x, double y, double h, double v, CallbackInfoReturnable<Boolean> cir) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) return;
        try { if (ZChat.scroll(x, y, v)) cir.setReturnValue(true); } catch (Throwable ignored) {}
    }

   @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void bedrockui$key(KeyEvent e, CallbackInfoReturnable<Boolean> cir) {
        if (!dev.bedrockui.menu.ZPrefs.chat()) return;
        try {
            int k = e.key();
            Screen s = (Screen) (Object) this;
            if (k == dev.bedrockui.menu.ZKeys.ESC && ZChat.menuOpen()) { ZChat.closeMenu(); cir.setReturnValue(true); return; }
            if (dev.bedrockui.menu.ZKeys.enter(k) && dev.bedrockui.menu.ZChatKeys.blank(s)) { s.onClose(); cir.setReturnValue(true); }
        } catch (Throwable ignored) {}
    }
}
