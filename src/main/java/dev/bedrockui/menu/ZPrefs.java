package dev.bedrockui.menu;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import net.minecraft.client.gui.screens.Screen;

public final class ZPrefs {
   public static boolean uiPocket = false;
   public static boolean invMenu = true;
   public static boolean hotbar = true;
   public static boolean tableMenu = true;
   public static boolean furnaceMenu = true;
   public static boolean anvilMenu = true;
   public static boolean loomMenu = true;
   public static boolean brewMenu = true;
   public static boolean smithMenu = true;
   public static boolean armorStandBedrock = true;
   public static boolean enchantMenu = true;
   public static boolean creativeBedrock = true;
   public static boolean sharpItems = true;
   public static boolean bedrockTextures = true;
   public static boolean menuTitle = true;
   public static boolean menuPause = true;
   public static boolean menuMods = true;
   public static boolean menuChat = true;
   public static boolean menuLoading = true;
   public static boolean chatEnter = true;
   public static boolean xboxPrompt = true;
   public static boolean menuPlay = true;
   public static boolean menuServers = true;
   public static boolean menuRealms = true;
   public static boolean menuCreate = true;
   public static boolean menuSettings = true;
   public static boolean emoteKey = true;
   public static boolean othersEmotes = true;
   public static boolean shareCape = true;
   public static boolean othersCapes = true;
   public static boolean sounds = true;
   public static boolean xboxAuto = true;
   public static boolean worldHud = true;
   public static boolean orevistaLogo = true;
   public static boolean marketButton = true;
   public static boolean viaButtons = true;
   public static boolean irisMenu = true;
   public static boolean packsMenu = true;
   public static boolean menuSlide = true;
   public static boolean pauseFade = true;
   public static boolean startupLoading = true;
   public static boolean shotFx = true;
   public static boolean deathMenu = true;
   public static boolean sodiumMenu = true;
   public static boolean deathCam = true;
   public static boolean quitConfirm = true;
   public static boolean sodiumIcons = true;
   public static boolean marketHotwire = true;
   public static boolean flatPresets = true;
   public static boolean marketStore = true;
   public static boolean hotwireWarn = true;
   public static boolean packRedDots = true;
   public static boolean lastWorldBg = true;
   public static boolean invSlide = true;
   public static boolean playerLean = true;
   public static boolean titleHeadFollow = true;
   public static boolean titleSpin = true;
   public static boolean bedrockLogo = true;
   public static boolean titleSplash = true;
   public static boolean titleBell = true;
   public static boolean bedrockLoading = true;
   public static boolean tenTitles = true;
   public static boolean bedrockScale = true;
   public static boolean spatialCompat = true;
   public static boolean immersiveCompat = true;
   public static boolean shoulderIrisFix = true;
   public static boolean quickSkinWardrobe = false;
   public static boolean kangetsuBridge = true;
   public static boolean ggtuButton = true;
   public static boolean quitGray = true;
   public static String bellSeen = "";
   public static boolean sortButtons = true;
   public static boolean chestMenu = true;
   public static boolean crafterMenu = true;
   public static boolean cutterMenu = true;
   public static boolean grindMenu = true;
   public static boolean cartoMenu = true;
   public static boolean hopperMenu = true;
   public static boolean dispenserMenu = true;
   public static boolean beaconMenu = true;
   public static boolean tradeMenu = true;
   public static boolean mountMenu = true;
   public static boolean bookMenu = true;
   public static boolean signMenu = true;
   public static boolean commandMenu = true;
   public static boolean structureMenu = true;
   public static boolean bedMenu = true;
   public static boolean worldMenu = true;
   public static boolean gamemodeMenu = true;
   public static boolean creditsMenu = true;
   public static boolean toastMenu = true;
   public static boolean modStyle = false;
   public static String modStyleExclude = "";
   private static boolean loaded;
   private static Class<?> bp;
   private static final Map<String, Boolean> DEF = new HashMap<>();

   private ZPrefs() {}

   private static File file() {
        File d = new File("config/orevista");
        d.mkdirs();
        return new File(d, "ajustes.properties");
    }

   public static void load() {
      if (!loaded) {
         loaded = true;
         Properties properties = new Properties();
         File file1 = file();
         if (file1.isFile()) {
            try (FileReader filereader = new FileReader(file1, StandardCharsets.UTF_8)) {
               properties.load(filereader);
            } catch (Throwable throwable) {
            }
         }

         uiPocket = b(properties, "uiPocket", false);
         invMenu = b(properties, "invMenu", true);
         hotbar = b(properties, "hotbar", true);
         tableMenu = b(properties, "tableMenu", true);
         furnaceMenu = b(properties, "furnaceMenu", true);
         anvilMenu = b(properties, "anvilMenu", true);
         loomMenu = b(properties, "loomMenu", true);
         brewMenu = b(properties, "brewMenu", true);
         smithMenu = b(properties, "smithMenu", true);
         armorStandBedrock = b(properties, "armorStandBedrock", true);
         enchantMenu = b(properties, "enchantMenu", true);
         creativeBedrock = b(properties, "creativeBedrock", true);
         sharpItems = b(properties, "sharpItems", true);
         bedrockTextures = b(properties, "bedrockTextures", true);
         menuTitle = b(properties, "menuTitle", true);
         menuPause = b(properties, "menuPause", true);
         menuMods = b(properties, "menuMods", true);
         menuChat = b(properties, "menuChat", true);
         menuLoading = b(properties, "menuLoading", true);
         chatEnter = b(properties, "chatEnter", true);
         xboxPrompt = b(properties, "xboxPrompt", true);
         menuPlay = b(properties, "menuPlay", true);
         menuServers = b(properties, "menuServers", true);
         menuRealms = b(properties, "menuRealms", true);
         menuCreate = b(properties, "menuCreate", true);
         menuSettings = b(properties, "menuSettings", true);
         emoteKey = b(properties, "emoteKey", true);
         othersEmotes = b(properties, "othersEmotes", true);
         shareCape = b(properties, "shareCape", true);
         othersCapes = b(properties, "othersCapes", true);
         cfgSet("bedrockPauseMenu", false);
         cfgSet("bedrockTitleScreen", false);
         sounds = b(properties, "sounds", true);
         xboxAuto = b(properties, "xboxAuto", true);
         worldHud = b(properties, "worldHud", true);
         orevistaLogo = b(properties, "orevistaLogo", true);
         marketButton = b(properties, "marketButton", true);
         viaButtons = b(properties, "viaButtons", true);
         irisMenu = b(properties, "irisMenu", true);
         packsMenu = b(properties, "packsMenu", true);
         menuSlide = b(properties, "menuSlide", true);
         pauseFade = b(properties, "pauseFade", true);
         startupLoading = b(properties, "startupLoading", true);
         shotFx = b(properties, "shotFx", true);
         deathMenu = b(properties, "deathMenu", true);
         sodiumMenu = b(properties, "sodiumMenu", true);
         deathCam = b(properties, "deathCam", true);
         quitConfirm = b(properties, "quitConfirm", true);
         sodiumIcons = b(properties, "sodiumIcons", true);
         marketHotwire = b(properties, "marketHotwire", true);
         flatPresets = b(properties, "flatPresets", true);
         marketStore = b(properties, "marketStore", true);
         hotwireWarn = b(properties, "hotwireWarn", true);
         packRedDots = b(properties, "packRedDots", true);
         lastWorldBg = b(properties, "lastWorldBg", true);
         invSlide = b(properties, "invSlide", true);
         playerLean = b(properties, "playerLean", true);
         titleHeadFollow = b(properties, "titleHeadFollow", true);
         titleSpin = b(properties, "titleSpin", true);
         bedrockLogo = b(properties, "bedrockLogo", true);
         titleSplash = b(properties, "titleSplash", true);
         titleBell = b(properties, "titleBell", true);
         bedrockLoading = b(properties, "bedrockLoading", true);
         tenTitles = b(properties, "tenTitles", true);
         bedrockScale = b(properties, "bedrockScale", true);
         spatialCompat = b(properties, "spatialCompat", true);
         immersiveCompat = b(properties, "immersiveCompat", true);
         shoulderIrisFix = b(properties, "shoulderIrisFix", true);
         quickSkinWardrobe = b(properties, "quickSkinWardrobe", false);
         kangetsuBridge = b(properties, "kangetsuBridge", true);
         ggtuButton = b(properties, "ggtuButton", true);
         quitGray = b(properties, "quitGray", true);
         bellSeen = properties.getProperty("bellSeen", "");
         sortButtons = b(properties, "sortButtons", true);
         chestMenu = b(properties, "chestMenu", true);
         crafterMenu = b(properties, "crafterMenu", true);
         cutterMenu = b(properties, "cutterMenu", true);
         grindMenu = b(properties, "grindMenu", true);
         cartoMenu = b(properties, "cartoMenu", true);
         hopperMenu = b(properties, "hopperMenu", true);
         dispenserMenu = b(properties, "dispenserMenu", true);
         beaconMenu = b(properties, "beaconMenu", true);
         tradeMenu = b(properties, "tradeMenu", true);
         mountMenu = b(properties, "mountMenu", true);
         bookMenu = b(properties, "bookMenu", true);
         signMenu = b(properties, "signMenu", true);
         commandMenu = b(properties, "commandMenu", true);
         structureMenu = b(properties, "structureMenu", true);
         bedMenu = b(properties, "bedMenu", true);
         worldMenu = b(properties, "worldMenu", true);
         gamemodeMenu = b(properties, "gamemodeMenu", true);
         creditsMenu = b(properties, "creditsMenu", true);
         toastMenu = b(properties, "toastMenu", true);
         modStyle = b(properties, "modStyleOn", false);
         modStyleExclude = properties.getProperty("modStyleExclude", "");
      }
   }

   private static boolean b(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : Boolean.parseBoolean(v.trim());
    }

   public static void save() {
      Properties properties = new Properties();
      properties.setProperty("uiPocket", uiPocket + "");
      properties.setProperty("invMenu", invMenu + "");
      properties.setProperty("hotbar", hotbar + "");
      properties.setProperty("tableMenu", tableMenu + "");
      properties.setProperty("furnaceMenu", furnaceMenu + "");
      properties.setProperty("anvilMenu", anvilMenu + "");
      properties.setProperty("loomMenu", loomMenu + "");
      properties.setProperty("brewMenu", brewMenu + "");
      properties.setProperty("smithMenu", smithMenu + "");
      properties.setProperty("armorStandBedrock", armorStandBedrock + "");
      properties.setProperty("enchantMenu", enchantMenu + "");
      properties.setProperty("creativeBedrock", creativeBedrock + "");
      properties.setProperty("sharpItems", sharpItems + "");
      properties.setProperty("bedrockTextures", bedrockTextures + "");
      properties.setProperty("menuTitle", menuTitle + "");
      properties.setProperty("menuPause", menuPause + "");
      properties.setProperty("menuMods", menuMods + "");
      properties.setProperty("menuChat", menuChat + "");
      properties.setProperty("menuLoading", menuLoading + "");
      properties.setProperty("chatEnter", chatEnter + "");
      properties.setProperty("xboxPrompt", xboxPrompt + "");
      properties.setProperty("menuPlay", menuPlay + "");
      properties.setProperty("menuServers", menuServers + "");
      properties.setProperty("menuRealms", menuRealms + "");
      properties.setProperty("menuCreate", menuCreate + "");
      properties.setProperty("menuSettings", menuSettings + "");
      properties.setProperty("emoteKey", emoteKey + "");
      properties.setProperty("othersEmotes", othersEmotes + "");
      properties.setProperty("shareCape", shareCape + "");
      properties.setProperty("othersCapes", othersCapes + "");
      properties.setProperty("sounds", sounds + "");
      properties.setProperty("xboxAuto", xboxAuto + "");
      properties.setProperty("worldHud", worldHud + "");
      properties.setProperty("orevistaLogo", orevistaLogo + "");
      properties.setProperty("marketButton", marketButton + "");
      properties.setProperty("viaButtons", viaButtons + "");
      properties.setProperty("irisMenu", irisMenu + "");
      properties.setProperty("packsMenu", packsMenu + "");
      properties.setProperty("menuSlide", menuSlide + "");
      properties.setProperty("pauseFade", pauseFade + "");
      properties.setProperty("startupLoading", startupLoading + "");
      properties.setProperty("shotFx", shotFx + "");
      properties.setProperty("deathMenu", deathMenu + "");
      properties.setProperty("sodiumMenu", sodiumMenu + "");
      properties.setProperty("deathCam", deathCam + "");
      properties.setProperty("quitConfirm", quitConfirm + "");
      properties.setProperty("sodiumIcons", sodiumIcons + "");
      properties.setProperty("marketHotwire", marketHotwire + "");
      properties.setProperty("flatPresets", flatPresets + "");
      properties.setProperty("marketStore", marketStore + "");
      properties.setProperty("hotwireWarn", hotwireWarn + "");
      properties.setProperty("packRedDots", packRedDots + "");
      properties.setProperty("lastWorldBg", lastWorldBg + "");
      properties.setProperty("invSlide", invSlide + "");
      properties.setProperty("playerLean", playerLean + "");
      properties.setProperty("titleHeadFollow", titleHeadFollow + "");
      properties.setProperty("titleSpin", titleSpin + "");
      properties.setProperty("bedrockLogo", bedrockLogo + "");
      properties.setProperty("titleSplash", titleSplash + "");
      properties.setProperty("titleBell", titleBell + "");
      properties.setProperty("bedrockLoading", bedrockLoading + "");
      properties.setProperty("tenTitles", tenTitles + "");
      properties.setProperty("bedrockScale", bedrockScale + "");
      properties.setProperty("spatialCompat", spatialCompat + "");
      properties.setProperty("immersiveCompat", immersiveCompat + "");
      properties.setProperty("shoulderIrisFix", shoulderIrisFix + "");
      properties.setProperty("quickSkinWardrobe", quickSkinWardrobe + "");
      properties.setProperty("kangetsuBridge", kangetsuBridge + "");
      properties.setProperty("ggtuButton", ggtuButton + "");
      properties.setProperty("quitGray", quitGray + "");
      properties.setProperty("bellSeen", bellSeen == null ? "" : bellSeen);
      properties.setProperty("sortButtons", sortButtons + "");
      properties.setProperty("chestMenu", chestMenu + "");
      properties.setProperty("crafterMenu", crafterMenu + "");
      properties.setProperty("cutterMenu", cutterMenu + "");
      properties.setProperty("grindMenu", grindMenu + "");
      properties.setProperty("cartoMenu", cartoMenu + "");
      properties.setProperty("hopperMenu", hopperMenu + "");
      properties.setProperty("dispenserMenu", dispenserMenu + "");
      properties.setProperty("beaconMenu", beaconMenu + "");
      properties.setProperty("tradeMenu", tradeMenu + "");
      properties.setProperty("mountMenu", mountMenu + "");
      properties.setProperty("bookMenu", bookMenu + "");
      properties.setProperty("signMenu", signMenu + "");
      properties.setProperty("commandMenu", commandMenu + "");
      properties.setProperty("structureMenu", structureMenu + "");
      properties.setProperty("bedMenu", bedMenu + "");
      properties.setProperty("worldMenu", worldMenu + "");
      properties.setProperty("gamemodeMenu", gamemodeMenu + "");
      properties.setProperty("creditsMenu", creditsMenu + "");
      properties.setProperty("toastMenu", toastMenu + "");
      properties.setProperty("modStyleOn", modStyle + "");
      properties.setProperty("modStyleExclude", modStyleExclude == null ? "" : modStyleExclude);

      try (FileWriter filewriter = new FileWriter(file(), StandardCharsets.UTF_8)) {
         properties.store(filewriter, "Orevista");
      } catch (Throwable throwable) {
         System.out.println("[Orevista/Prefs] " + throwable);
      }
   }

   public static void reset() {
      uiPocket = false;
      bedrockTextures = true;
      sharpItems = true;
      creativeBedrock = true;
      enchantMenu = true;
      armorStandBedrock = true;
      smithMenu = true;
      brewMenu = true;
      loomMenu = true;
      anvilMenu = true;
      furnaceMenu = true;
      tableMenu = true;
      hotbar = true;
      invMenu = true;
      xboxPrompt = true;
      chatEnter = true;
      menuLoading = true;
      menuChat = true;
      menuMods = true;
      menuPause = true;
      menuTitle = true;
      menuSettings = true;
      menuCreate = true;
      menuRealms = true;
      menuServers = true;
      menuPlay = true;
      orevistaLogo = true;
      marketButton = true;
      viaButtons = true;
      irisMenu = true;
      packsMenu = true;
      menuSlide = true;
      pauseFade = true;
      startupLoading = true;
      shotFx = true;
      deathMenu = true;
      sodiumMenu = true;
      deathCam = true;
      quitConfirm = true;
      sodiumIcons = true;
      marketHotwire = true;
      flatPresets = true;
      marketStore = true;
      hotwireWarn = true;
      packRedDots = true;
      lastWorldBg = true;
      invSlide = true;
      playerLean = true;
      titleHeadFollow = true;
      titleSpin = true;
      bedrockLogo = true;
      titleSplash = true;
      titleBell = true;
      bedrockLoading = true;
      tenTitles = true;
      bedrockScale = true;
      spatialCompat = true;
      immersiveCompat = true;
      shoulderIrisFix = true;
      quickSkinWardrobe = false;
      kangetsuBridge = true;
      ggtuButton = true;
      quitGray = true;
      sortButtons = true;
      chestMenu = true;
      cartoMenu = true;
      grindMenu = true;
      cutterMenu = true;
      crafterMenu = true;
      toastMenu = true;
      creditsMenu = true;
      gamemodeMenu = true;
      worldMenu = true;
      bedMenu = true;
      structureMenu = true;
      commandMenu = true;
      signMenu = true;
      bookMenu = true;
      mountMenu = true;
      tradeMenu = true;
      beaconMenu = true;
      dispenserMenu = true;
      hopperMenu = true;
      modStyle = false;
      othersCapes = true;
      shareCape = true;
      othersEmotes = true;
      emoteKey = true;
      worldHud = true;
      xboxAuto = true;
      sounds = true;
      save();
   }

   private static Class<?> bp() throws Exception { if (bp == null) bp = Class.forName("dev.bedrockui.BpConfig"); return bp; }

   public static boolean cfgBool(String f, boolean def) { try { return bp().getField(f).getBoolean(null); } catch (Throwable t) { return def; } }

   public static int cfgInt(String f, int def) { try { return bp().getField(f).getInt(null); } catch (Throwable t) { return def; } }

   public static void cfgSet(String f, Object v) {
        try {
            java.lang.reflect.Field fl = bp().getField(f);
            if (fl.getType() == boolean.class) fl.setBoolean(null, (Boolean) v); else fl.setInt(null, ((Number) v).intValue());
        } catch (Throwable t) { System.out.println("[Orevista/Prefs] " + f + " " + t); }
    }

   public static void cfgSave() { try { bp().getMethod("save").invoke(null); } catch (Throwable t) { System.out.println("[Orevista/Prefs] save " + t); } }

   // The old "bedrockPauseMenu"/"bedrockTitleScreen" options were for the first version's screens; Orevista's own switches decide now.
    public static boolean pauseMenu() { load(); return menuPause; }

   public static boolean titleScreen() { load(); return menuTitle; }

   public static boolean chat() { load(); return menuChat; }

   public static boolean loading() { load(); return menuLoading; }

   /** Opens a folder in the file explorer (26.x moved this to Blaze3D.openPath). */
    /** Minecraft's "open this link?" question, then the browser (26.x takes a URI, older versions a String). */
    public static void confirmLink(net.minecraft.client.gui.screens.Screen from, String url) {
        try {
            Class<?> cls = Class.forName("net.minecraft.client.gui.screens.ConfirmLinkScreen");
            for (java.lang.reflect.Method m : cls.getMethods()) {
                if (!m.getName().equals("confirmLinkNow") || m.getParameterCount() != 2) continue;
                Class<?> p = m.getParameterTypes()[1];
                if (p == java.net.URI.class) { m.invoke(null, from, java.net.URI.create(url)); return; }
                if (p == String.class) { m.invoke(null, from, url); return; }
            }
            System.out.println("[Orevista] confirmLinkNow not found");
        } catch (Throwable t) { System.out.println("[Orevista] link " + (t.getCause() != null ? t.getCause() : t)); }
    }

   public static boolean openFolder(java.io.File dir) {
        dir = dir.getAbsoluteFile();
        dir.mkdirs();
        try { Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openPath", java.nio.file.Path.class).invoke(null, dir.toPath()); return true; }
        catch (Throwable t) { System.out.println("[Orevista] openPath " + t); }
        try { Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, dir.toURI()); return true; }
        catch (Throwable t) { System.out.println("[Orevista] openUri " + t); }
        try {
            String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
            String[] cmd = os.contains("win") ? new String[] { "explorer.exe", dir.getPath() } : os.contains("mac") ? new String[] { "open", dir.getPath() } : new String[] { "xdg-open", dir.getPath() };
            new ProcessBuilder(cmd).start();
            return true;
        } catch (Throwable t) { System.out.println("[Orevista] explorer " + t); }
        return false;
    }

   /** The default of the switch named n (as it comes before any change). */
    public static Boolean def(String n) { return DEF.get(n); }

   static {
      for (Field field : ZPrefs.class.getDeclaredFields()) {
         if (field.getType() == boolean.class && Modifier.isStatic(field.getModifiers()) && Modifier.isPublic(field.getModifiers())) {
            try {
               DEF.put(field.getName(), field.getBoolean(null));
            } catch (Throwable throwable) {
            }
         }
      }
   }
}
