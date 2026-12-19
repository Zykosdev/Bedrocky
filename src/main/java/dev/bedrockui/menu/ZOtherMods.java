package dev.bedrockui.menu;

public final class ZOtherMods {
   private ZOtherMods() {
   }

   public static boolean menuMods() {
      return ZPrefs.modStyle && ZPrefs.menuMods;
   }

   public static boolean sodiumMenu() {
      return ZPrefs.modStyle && ZPrefs.sodiumMenu;
   }

   public static boolean irisMenu() {
      return ZPrefs.modStyle && ZPrefs.irisMenu;
   }

   public static boolean viaButtons() {
      return ZPrefs.modStyle && ZPrefs.viaButtons;
   }
}
