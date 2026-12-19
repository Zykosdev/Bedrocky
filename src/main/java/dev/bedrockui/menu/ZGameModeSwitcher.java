package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

public final class ZGameModeSwitcher {
   public static final Map<Object, Boolean> FORCE = new WeakHashMap<>();

   private ZGameModeSwitcher() {}

   private static Field f(Object o, String n) throws Exception { Field x = o.getClass().getDeclaredField(n); x.setAccessible(true); return x; }

   public static boolean draw(Screen var0, GuiGraphicsExtractor var1, int var2, int var3) {
      return ZGameSwitch2.draw(var0, var1, var2, var3);
   }

   private static String label(String mode) {
        return switch (mode) {
            case "CREATIVE" -> L.t("Creative");
            case "ADVENTURE" -> L.t("Adventure");
            case "SPECTATOR" -> L.t("Spectator");
            default -> L.t("Survival");
        };
    }

   private static ItemStack stack(Object icon) {
        for (Field x : icon.getClass().getDeclaredFields())
            if (x.getType() == ItemStack.class) { try { x.setAccessible(true); return (ItemStack) x.get(icon); } catch (Throwable ignored) {} }
        return null;
    }
}
