package dev.bedrockui.menu.mixin.compat;

import dev.bedrockui.menu.ZChat;
import dev.bedrockui.menu.ZPrefs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "vcraft.client.motion.ChatInputBox", remap = false)
public abstract class VCraftChatMixin {
   @Inject(method = "renderOpen", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private static void bedrockui$bedrockChatBox(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5, CallbackInfo var6) {
      if (ZPrefs.chat()) {
         try {
            Screen screen = Minecraft.getInstance().gui.screen();
            if (screen != null) {
               ZChat.chrome(screen, var0);
               var6.cancel();
            }
         } catch (Throwable throwable) {
         }
      }
   }

   @Inject(method = "renderClosing", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
   private static void bedrockui$noVanillaClosingBox(GuiGraphicsExtractor var0, CallbackInfo var1) {
      if (ZPrefs.chat()) {
         var1.cancel();
      }
   }
}
