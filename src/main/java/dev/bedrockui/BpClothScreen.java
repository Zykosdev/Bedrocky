package dev.bedrockui;

import dev.bedrockui.menu.L;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class BpClothScreen {
   private BpClothScreen() {
   }

   static Screen create(Screen parent) {
      ConfigBuilder configbuilder = ConfigBuilder.create().setParentScreen(parent).setTitle(Component.literal("Orevista")).setSavingRunnable(BpConfig::save);
      ConfigEntryBuilder configentrybuilder = configbuilder.entryBuilder();
      ConfigCategory configcategory = configbuilder.getOrCreateCategory(Component.literal(L.t("Menus")));
      configcategory.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Bedrock-style pause menu")), BpConfig.bedrockPauseMenu)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Replaces the normal pause menu with a Bedrock-style one.")))
            .setSaveConsumer(v -> BpConfig.bedrockPauseMenu = v)
            .build()
      );
      configcategory.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Bedrock-style title screen")), BpConfig.bedrockTitleScreen)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Replaces the normal main menu. Applies the next time the title screen opens.")))
            .setSaveConsumer(v -> BpConfig.bedrockTitleScreen = v)
            .build()
      );
      configcategory.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Bedrock-Style Buttons")), BpConfig.bedrockButtons)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Light buttons that turn green with a white border on hover (title and pause).")))
            .setSaveConsumer(v -> BpConfig.bedrockButtons = v)
            .build()
      );
      configcategory.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Slide/fade animations")), BpConfig.animations)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Turn it off to open and close menus without animations.")))
            .setSaveConsumer(v -> BpConfig.animations = v)
            .build()
      );
      configcategory.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Show player skin")), BpConfig.skinDisplay)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Player model on the right of the pause menu and the title screen.")))
            .setSaveConsumer(v -> BpConfig.skinDisplay = v)
            .build()
      );
      configcategory.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Extra icon buttons (pause menu)")), BpConfig.showExtraButtons)
            .setDefaultValue(false)
            .setTooltip(Component.literal(L.t("Report Bugs, Feedback, Report Player and Friends.")))
            .setSaveConsumer(v -> BpConfig.showExtraButtons = v)
            .build()
      );
      configcategory.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Bedrock-style loading screen")), BpConfig.bedrockLoadingScreen)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Bedrock-style loading screen when joining or leaving a world.")))
            .setSaveConsumer(v -> BpConfig.bedrockLoadingScreen = v)
            .build()
      );
      configcategory.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Inventory/container animation")), BpConfig.containerAnimation)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Inventories and containers slide up with an animation when opened.")))
            .setSaveConsumer(v -> BpConfig.containerAnimation = v)
            .build()
      );
      ConfigCategory configcategory1 = configbuilder.getOrCreateCategory(Component.literal("GUI"));
      configcategory1.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Highlight Inventory Slots")), BpConfig.slotHighlight)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Highlights the slot under the cursor in green in inventories and containers.")))
            .setSaveConsumer(v -> BpConfig.slotHighlight = v)
            .build()
      );
      configcategory1.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Hide Edition Text")), BpConfig.hideEditionBranding)
            .setDefaultValue(false)
            .setTooltip(Component.literal(L.t("Hides the \"Java Edition\" text under the Minecraft logo.")))
            .setSaveConsumer(v -> BpConfig.hideEditionBranding = v)
            .build()
      );
      configcategory1.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Information: coordinates")), BpConfig.showCoordinates)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("Shows your position (X, Y, Z) at the top left.")))
            .setSaveConsumer(v -> BpConfig.showCoordinates = v)
            .build()
      );
      configcategory1.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Information: FPS")), BpConfig.showFps)
            .setDefaultValue(false)
            .setTooltip(Component.literal(L.t("Shows the FPS at the top left.")))
            .setSaveConsumer(v -> BpConfig.showFps = v)
            .build()
      );
      configcategory1.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Information: days played")), BpConfig.showDaysPlayed)
            .setDefaultValue(false)
            .setTooltip(Component.literal(L.t("Shows how many days have passed in this world.")))
            .setSaveConsumer(v -> BpConfig.showDaysPlayed = v)
            .build()
      );
      configcategory1.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Information: direction")), BpConfig.showDirection)
            .setDefaultValue(false)
            .setTooltip(Component.literal(L.t("Shows the direction you are facing.")))
            .setSaveConsumer(v -> BpConfig.showDirection = v)
            .build()
      );
      configcategory1.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Information: right side")), BpConfig.overlayRight)
            .setDefaultValue(false)
            .setTooltip(Component.literal(L.t("Shows the information on the right side of the screen.")))
            .setSaveConsumer(v -> BpConfig.overlayRight = v)
            .build()
      );
      configcategory1.addEntry(
         configentrybuilder.startIntSlider(Component.literal(L.t("Information: vertical position (%)")), BpConfig.overlayY, 0, 60)
            .setDefaultValue(20)
            .setTooltip(Component.literal(L.t("How far down the screen the information starts.")))
            .setSaveConsumer(v -> BpConfig.overlayY = v)
            .build()
      );
      ConfigCategory configcategory2 = configbuilder.getOrCreateCategory(Component.literal("HUD"));
      configcategory2.addEntry(
         configentrybuilder.startBooleanToggle(Component.literal(L.t("Fade HUD When Idle")), BpConfig.hudFade)
            .setDefaultValue(true)
            .setTooltip(Component.literal(L.t("The hotbar and status bars turn translucent after a while without activity.")))
            .setSaveConsumer(v -> BpConfig.hudFade = v)
            .build()
      );
      configcategory2.addEntry(
         configentrybuilder.startIntSlider(Component.literal(L.t("Dimming delay (seconds)")), BpConfig.hudFadeSeconds, 1, 30)
            .setDefaultValue(5)
            .setTooltip(Component.literal(L.t("Seconds without activity before the HUD dims.")))
            .setSaveConsumer(v -> BpConfig.hudFadeSeconds = v)
            .build()
      );
      configcategory2.addEntry(
         configentrybuilder.startIntSlider(Component.literal(L.t("Dimmed opacity (%)")), BpConfig.hudOpacity, 10, 100)
            .setDefaultValue(50)
            .setTooltip(Component.literal(L.t("Opacity of the dimmed HUD. Items stay fully visible.")))
            .setSaveConsumer(v -> BpConfig.hudOpacity = v)
            .build()
      );
      configcategory2.addEntry(
         configentrybuilder.startIntSlider(Component.literal(L.t("Hotbar Height")), BpConfig.hudOffsetY, -10, 40)
            .setDefaultValue(0)
            .setTooltip(Component.literal(L.t("Raises (+) or lowers (-) the hotbar and status bars, like a screen safe area.")))
            .setSaveConsumer(v -> BpConfig.hudOffsetY = v)
            .build()
      );
      return configbuilder.build();
   }
}
