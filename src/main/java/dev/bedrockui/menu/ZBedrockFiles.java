package dev.bedrockui.menu;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

public final class ZBedrockFiles {
   private static final String[] PLACES = new String[]{
      "C:/XboxGames/Minecraft for Windows/Content/data/resource_packs/vanilla",
      "D:/XboxGames/Minecraft for Windows/Content/data/resource_packs/vanilla",
      "E:/XboxGames/Minecraft for Windows/Content/data/resource_packs/vanilla"
   };
   private static File vanilla;
   private static boolean looked;
   private static final Map<String, Map<String, String>> LANGS = new HashMap<>();
   private static final Map<String, String> KEYS = new HashMap<>();

   private ZBedrockFiles() {}

   /** Bedrock's vanilla resource pack folder, or null without Bedrock. */
    public static File vanilla() {
        if (!looked) {
            looked = true;
            for (String p : PLACES) {
                File f = new File(p);
                if (f.isDirectory()) { vanilla = f; break; }
            }
        }
        return vanilla;
    }

   /** A file inside Bedrock's vanilla pack (like "splashes.json" or "font/minecraft-ten.ttf"), or null. */
    public static File file(String rel) {
        File v = vanilla();
        if (v == null) return null;
        File f = new File(v, rel);
        return f.isFile() ? f : null;
    }

   /** Bedrock's texts in the game's language (es_MX, es_ES or en_US): key -> text. Empty without Bedrock. */
    public static Map<String, String> lang() {
        String code = L.lang();
        String file = code.equals("es_mx") ? "es_MX" : code.equals("es_es") ? "es_ES" : code.startsWith("es") ? "es_MX" : "en_US";
        return LANGS.computeIfAbsent(file, ZBedrockFiles::read);
    }

   private static Map<String, String> read(String code) {
        Map<String, String> m = new HashMap<>();
        File f = file("texts/" + code + ".lang");
        if (f == null) return m;
        try {
            for (String line : java.nio.file.Files.readAllLines(f.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                if (line.startsWith("\uFEFF")) line = line.substring(1);
                if (line.isEmpty() || line.startsWith("##")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String v = line.substring(eq + 1);
                int c = v.indexOf("\t#");
                if (c >= 0) v = v.substring(0, c);
                m.put(line.substring(0, eq), v.stripTrailing());
            }
        } catch (Throwable t) { System.out.println("[Orevista/Bedrock] " + code + ".lang " + t); }
        return m;
    }

   /**
     * A description in the game's language: Bedrock's exact text when the player has Bedrock installed (read from it),
     * otherwise Bedrocky's own wording (translated with L.t).
     */
    public static String t(String own) {
        String k = KEYS.get(own);
        if (k != null) { String b = lang().get(k); if (b != null && !b.isBlank()) return b.replace("\\n", "\n"); }
        return L.t(own);
    }

   static {
      KEYS.put("Your health goes up or down depending on your hunger bar", "createWorldScreen.naturalregeneration.description");
      KEYS.put("Sleeping in a bed at night skips to the morning", "createWorldScreen.playerSleep.description");
      KEYS.put("You lose nothing from your inventory when you die", "createWorldScreen.keepInventory.description");
      KEYS.put("Completely flat land, great for building", "createWorldScreen.flatWorld.description");
      KEYS.put("You start with an empty map that fills in as you explore", "createWorldScreen.startWithMap.description");
      KEYS.put("Image and camera options to play more comfortably", "menu.accessibility.tab.gameplay.description");
      KEYS.put("Shows the sounds happening around you as text", "options.enableGameplaySubtitles.description");
      KEYS.put("How dark the screen gets from effects like the Warden's", "options.darknessEffectModifier.description");
      KEYS.put("How much the image wobbles with nausea or in Nether portals", "options.screenDistortion.description");
      KEYS.put("How strong the glow on enchanted items is", "options.glintStrength.description");
      KEYS.put("How fast the glow on enchanted items moves", "options.glintSpeed.description");
      KEYS.put("Adapt menus and text to the way you play", "menu.accessibility.tab.ui.description");
      KEYS.put("How dark the background behind chat and captions is", "options.chatBackgroundOpacity.description");
      KEYS.put("Outlines the block you are looking at", "options.classic_box_selection.description");
      KEYS.put("Keys, mouse buttons and how the camera responds", "menu.keyboardAndMouse.tab.description");
      KEYS.put("How fast the camera turns when you move the mouse", "options.sensitivity.Mouse.description");
      KEYS.put(
         "Moving the mouse up makes the camera look down, and the other way round. Few players use it, but you can try it.",
         "options.invertYAxis.Mouse.description"
      );
      KEYS.put("Climbs one-block steps by itself as you walk into them", "options.autojump.description");
      KEYS.put("Change what each key and mouse button does", "menu.keyboardAndMouse.tab.mappings.description");
      KEYS.put("Puts every key and button back the way they came", "options.keyboardAndMouse.resetMappings.description");
      KEYS.put("Network, credits and other general options", "menu.general.tab.description");
      KEYS.put("Pauses the game when you switch to another window", "options.pauseMenuOnFocusLost.description");
      KEYS.put("Connection and options for playing online", "menu.general.tab.network.description");
      KEYS.put("Assorted options that don't fit anywhere else", "menu.general.tab.miscellaneous.description");
      KEYS.put("The people who made Minecraft possible", "options.credits.description");
      KEYS.put("How wide the camera's view is", "options.fov.description");
      KEYS.put("First person, or see your character from behind or in front", "options.thirdperson.description");
      KEYS.put("How the game looks and how smoothly it runs", "menu.video.group.performance.description");
      KEYS.put("Graphics quality level of the game", "menu.video.mode.description");
      KEYS.put("If everything still looks too dark, turn up your monitor or TV brightness", "options.gamma.description");
      KEYS.put("Cap the frames per second so the game runs evenly and your computer stays cool", "options.maxFramerate.description");
      KEYS.put("Softer light and shadows between blocks", "options.smooth_lighting.description");
      KEYS.put("How far you can see the world. More distance can lower the frame rate", "options.renderDistance.description");
      KEYS.put("Hide parts of the screen to record, stream or take screenshots", "menu.video.group.customization.description");
      KEYS.put("Shows an icon when the game saves by itself", "options.showautosaveicon.description");
      KEYS.put("Options to play more comfortably", "menu.video.group.accessibility.description");
      KEYS.put("How fast the main menu scenery turns", "options.panoramaSpeed.description");
      KEYS.put("How much the camera shakes when you get hurt", "options.damageBobbing.description");
      KEYS.put("Volume of the music and each kind of sound", "menu.audio.tab.description");
      KEYS.put("The language the game is shown in", "menu.language.tab.description");
      KEYS.put("Pick the Classic or the Pocket (phone-style) layout", "options.uiprofile.description");
      KEYS.put("Screenshot saved. You can find it in the screenshot gallery.", "feed.screenshotCaptured");
      KEYS.put("Choose how on-screen text is read aloud", "menu.accessibility.tab.tts.description");
      KEYS.put("Change how the game looks and its image quality", "menu.video.tab.description");
      KEYS.put("Animals, villagers and other peaceful mobs", "soundCategory.neutral.description");
      KEYS.put("Jukebox music and note block notes", "soundCategory.record.description");
      KEYS.put("Zombies, skeletons and other dangerous mobs", "soundCategory.hostile.description");
      KEYS.put("This is your current Character", "dr.label.orevista_off");
      KEYS.put("Image and performance", "menu.video.group.performance");
      KEYS.put("Mobs leave their items behind when they die", "createWorldScreen.mobLoot.description");
      KEYS.put("Lets players attack each other", "createWorldScreen.pvp.description");
      KEYS.put("Options so everyone can play their own way", "menu.accessibility.tab.description");
      KEYS.put("Shows or hides the clouds in the sky", "options.toggleclouds.description");
      KEYS.put("Mouse sensitivity", "options.sensitivity.Mouse.name");
      KEYS.put("Breaking and placing blocks", "soundCategory.block.description");
      KEYS.put("Footsteps, hits and other player sounds", "soundCategory.player.description");
      KEYS.put("Caves, wind and other sounds around you", "soundCategory.ambient.description");
      KEYS.put("Rain, thunder and storms", "soundCategory.weather.description");
      KEYS.put("A SERVER FOR YOU AND YOUR FRIENDS", "options.viewSubscriptions.addRealmsServer.Body");
      KEYS.put("Sleeping until sunrise", "multiplayer.playersSkippingNight");
      KEYS.put(
         "Survive: gather resources, craft tools and face the monsters of a world waiting to be discovered.",
         "createWorldScreen.gameMode.description.survival"
      );
      KEYS.put("Build and explore with every block and item. You can fly and nothing can hurt you.", "createWorldScreen.gameMode.description.creative");
      KEYS.put("Play maps made by others, following their creator's rules.", "createWorldScreen.gameMode.description.adventure");
      KEYS.put("Pass through blocks and watch the world without touching anything.", "createWorldScreen.gameMode.description.spectator");
      KEYS.put("No monsters and only some neutral mobs. You never get hungry and health refills on its own.", "options.difficulty.description.peaceful");
      KEYS.put(
         "Monsters appear but deal less damage. When hunger runs out, you lose health down to 5 hearts.",
         "options.difficulty.description.easy"
      );
      KEYS.put(
         "Monsters appear with normal damage. When hunger runs out, you lose health down to half a heart.",
         "options.difficulty.description.normal"
      );
      KEYS.put("Monsters appear and deal more damage. When hunger runs out, you can lose all your health.", "options.difficulty.description.hard");
      KEYS.put("Paintings, boats and other non-mob entities drop their item when broken", "createWorldScreen.entitiesdroploot.description");
   }
}
