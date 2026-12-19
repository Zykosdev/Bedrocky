package dev.bedrockui;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class BpConfig {
   public static volatile boolean bedrockPauseMenu = true;
   public static volatile boolean bedrockTitleScreen = true;
   public static volatile boolean animations = true;
   public static volatile boolean skinDisplay = true;
   public static volatile boolean showExtraButtons = false;
   public static volatile boolean hideEditionBranding = false;
   public static volatile boolean showCoordinates = true;
   public static volatile boolean showFps = false;
   public static volatile boolean showDaysPlayed = false;
   public static volatile boolean bedrockLoadingScreen = true;
   public static volatile boolean containerAnimation = true;
   public static volatile boolean slotHighlight = true;
   public static volatile boolean showDirection = false;
   public static volatile boolean overlayRight = false;
   public static volatile int overlayY = 20;
   public static volatile boolean hudFade = true;
   public static volatile int hudFadeSeconds = 5;
   public static volatile int hudOpacity = 50;
   public static volatile int hudOffsetY = 0;
   public static volatile boolean bedrockButtons = true;

   private BpConfig() {
   }

   private static Path path() {
      return FabricLoader.getInstance().getConfigDir().resolve("bedrockui.properties");
   }

   private static boolean bool(Properties p, String key, boolean def) {
      String s = p.getProperty(key);
      return s == null ? def : Boolean.parseBoolean(s.trim());
   }

   private static int intIn(Properties p, String key, int def, int lo, int hi) {
      try {
         String s = p.getProperty(key);
         return s == null ? def : Math.max(lo, Math.min(hi, Integer.parseInt(s.trim())));
      } catch (NumberFormatException numberformatexception) {
         return def;
      }
   }

   public static void load() {
      try {
         Path path = path();
         if (Files.exists(path)) {
            Properties properties = new Properties();

            try (InputStream inputstream = Files.newInputStream(path)) {
               properties.load(inputstream);
            }

            bedrockPauseMenu = bool(properties, "bedrockPauseMenu", true);
            bedrockTitleScreen = bool(properties, "bedrockTitleScreen", true);
            animations = bool(properties, "animations", true);
            skinDisplay = bool(properties, "skinDisplay", true);
            showExtraButtons = bool(properties, "showExtraButtons", false);
            hideEditionBranding = bool(properties, "hideEditionBranding", false);
            showCoordinates = bool(properties, "showCoordinates", true);
            showFps = bool(properties, "showFps", false);
            showDaysPlayed = bool(properties, "showDaysPlayed", false);
            bedrockLoadingScreen = bool(properties, "bedrockLoadingScreen", true);
            containerAnimation = bool(properties, "containerAnimation", true);
            slotHighlight = bool(properties, "slotHighlight", true);
            showDirection = bool(properties, "showDirection", false);
            overlayRight = bool(properties, "overlayRight", false);
            bedrockButtons = bool(properties, "bedrockButtons", true);
            hudFade = bool(properties, "hudFade", true);
            hudFadeSeconds = intIn(properties, "hudFadeSeconds", 5, 1, 30);
            hudOpacity = intIn(properties, "hudOpacity", 50, 10, 100);
            hudOffsetY = intIn(properties, "hudOffsetY", 0, -10, 40);

            try {
               overlayY = Math.max(0, Math.min(60, Integer.parseInt(properties.getProperty("overlayY", "20").trim())));
            } catch (NumberFormatException numberformatexception) {
               overlayY = 20;
            }
         } else {
            save();
         }
      } catch (Throwable throwable1) {
         BedrockUiClient.LOG.warn("Failed to read config: {}", throwable1.toString());
      }
   }

   public static void save() {
      try {
         Path path = path();
         Files.createDirectories(path.getParent());
         Files.writeString(
            path,
            "# Orevista - edit through Mod Menu (needs Cloth Config) or directly in this file\nbedrockPauseMenu="
               + bedrockPauseMenu
               + "\nbedrockTitleScreen="
               + bedrockTitleScreen
               + "\nanimations="
               + animations
               + "\nskinDisplay="
               + skinDisplay
               + "\nshowExtraButtons="
               + showExtraButtons
               + "\nhideEditionBranding="
               + hideEditionBranding
               + "\nshowCoordinates="
               + showCoordinates
               + "\nshowFps="
               + showFps
               + "\nshowDaysPlayed="
               + showDaysPlayed
               + "\nbedrockLoadingScreen="
               + bedrockLoadingScreen
               + "\ncontainerAnimation="
               + containerAnimation
               + "\nslotHighlight="
               + slotHighlight
               + "\nshowDirection="
               + showDirection
               + "\noverlayRight="
               + overlayRight
               + "\noverlayY="
               + overlayY
               + "\nbedrockButtons="
               + bedrockButtons
               + "\nhudFade="
               + hudFade
               + "\nhudFadeSeconds="
               + hudFadeSeconds
               + "\nhudOpacity="
               + hudOpacity
               + "\nhudOffsetY="
               + hudOffsetY
               + "\n"
         );
      } catch (Throwable throwable) {
         BedrockUiClient.LOG.warn("Failed to save config: {}", throwable.toString());
      }
   }
}
