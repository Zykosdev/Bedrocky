package dev.bedrockui;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.bedrockui.menu.ZOrevista;
import net.minecraft.client.gui.screens.Screen;

public class BpModMenu implements ModMenuApi {
   @Override
   public ConfigScreenFactory<?> getModConfigScreenFactory() {
      return var0 -> new ZOrevista(var0);
   }
}
