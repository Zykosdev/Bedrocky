package dev.bedrockui.menu;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZSettings extends ZForm {
   public static boolean classic;
   private final Screen parent;
   private Object options;
   private Object listening;
   private final ZForm.Field langFilter = new ZForm.Field("", 32, false, null);
   private static final int ACCESS = 0;
   private static final int KEYS = 1;
   private static final int GENERAL = 2;
   private static final int VIDEO = 3;
   private static final int AUDIO = 4;
   private static final int PACKS = 5;
   private static final int LANG = 6;
   private static final int MORE = 7;
   private static final int MODS = 8;
   public static final int CHAT = 9;
   private static final Set<String> SHOWN = Set.of(
      "allowServerListing",
      "ambientOcclusion",
      "attackIndicator",
      "autoJump",
      "autoSuggestions",
      "biomeBlendRadius",
      "bobView",
      "chatColors",
      "chatLinks",
      "chatOpacity",
      "chatVisibility",
      "cloudStatus",
      "cutoutLeaves",
      "damageTiltStrength",
      "darkMojangStudiosBackground",
      "darknessEffectScale",
      "directionalAudio",
      "discreteMouseScroll",
      "enableVsync",
      "entityShadows",
      "fov",
      "fovEffectScale",
      "framerateLimit",
      "fullscreen",
      "gamma",
      "glintSpeed",
      "glintStrength",
      "graphicsPreset",
      "guiScale",
      "hideLightningFlash",
      "hideSplashTexts",
      "highContrast",
      "highContrastBlockOutline",
      "invertMouseX",
      "invertMouseY",
      "mainHand",
      "menuBackgroundBlurriness",
      "mouseWheelSensitivity",
      "musicFrequency",
      "narrator",
      "narratorHotkey",
      "notificationDisplayTime",
      "panoramaSpeed",
      "particles",
      "realmsNotifications",
      "renderDistance",
      "screenEffectScale",
      "sensitivity",
      "showAutosaveIndicator",
      "showSubtitles",
      "simulationDistance",
      "textBackgroundOpacity",
      "toggleCrouch",
      "toggleSprint",
      "vignette",
      "soundDevice",
      "chatScale",
      "chatWidth",
      "chatHeightFocused",
      "chatHeightUnfocused",
      "chatLineSpacing",
      "chatDelay",
      "chatLinksPrompt",
      "onlyShowSecureChat",
      "hideMatchedNames",
      "saveChatDrafts",
      "backgroundForChatOnly"
   );
   private final ZForm.Field search = new ZForm.Field("", 40, false, var0 -> {});
   private final ZForm.Field keySearch = new ZForm.Field("", 40, false, var0 -> {});
   private String lastFilter = "";
   private static final String[][] SOUNDS = new String[][]{
      {"MASTER", "Master", "Overall game volume"},
      {"MUSIC", "Music", "Background music"},
      {"AMBIENT", "Ambient Audio", "Caves, wind and other sounds around you"},
      {"BLOCKS", "Blocks", "Breaking and placing blocks"},
      {"HOSTILE", "Hostile Creatures", "Zombies, skeletons and other dangerous mobs"},
      {"NEUTRAL", "Friendly Creatures", "Animals, villagers and other peaceful mobs"},
      {"PLAYERS", "Players", "Footsteps, hits and other player sounds"},
      {"RECORDS", "Jukebox/Note Blocks", "Jukebox music and note block notes"},
      {"WEATHER", "@climate|Weather", "Rain, thunder and storms"},
      {"VOICE", "Voice", "Voices and narration"},
      {"UI", "Interface", "Button and menu sounds"}
   };
   private List<String> extraOptions;
   private List<String[]> modList;
   static final String[] IC_CHAT = new String[]{
      "................",
      ".aaaaaaaaaaaaaa.",
      ".abbbbbbbbbbbba.",
      ".abccccccccccba.",
      ".abbbbbbbbbbbba.",
      ".abccccccccbbba.",
      ".abbbbbbbbbbbba.",
      ".abcccccbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".aaaaaaaaaaaaaa.",
      "...aba..........",
      "...aa...........",
      "................",
      "................",
      "................",
      "................"
   };
   static final int[] IC_CHAT_P = new int[]{-14803426, -1644309, -7631987};
   static final String[] IC_ACCESS = new String[]{
      "aaaaaaaaaaaaaaaa",
      "abbbbbbbbbbbbbba",
      "abbbbbbccbbbbbba",
      "abbbbbbccbbbbbba",
      "abbbbbbbbbbbbbba",
      "abccccccccccccba",
      "abbbbbbccbbbbbba",
      "abbbbbbccbbbbbba",
      "abbbbbbccbbbbbba",
      "abbbbbccccbbbbba",
      "abbbbbcbbcbbbbba",
      "abbbbccbbccbbbba",
      "abbbbcbbbbcbbbba",
      "abbbbbbbbbbbbbba",
      "aaaaaaaaaaaaaaaa",
      "................"
   };
   static final int[] IC_ACCESS_P = new int[]{-14803426, -13734939, -1};
   static final String[] IC_MOUSE = new String[]{
      "................",
      "....aaaaaaaa....",
      "...abbbaabbba...",
      "...abbbaabbba...",
      "...abbbaabbba...",
      "...aaaaaaaaaa...",
      "...abbbbbbbba...",
      "...abbbbbbbba...",
      "...abbbbbbbba...",
      "...abbbbbbbba...",
      "...abbbbbbbba...",
      "...abbbbbbbba...",
      "....abbbbbba....",
      ".....aaaaaa.....",
      "................",
      "................"
   };
   static final int[] IC_MOUSE_P = new int[]{-14803426, -3618356};
   static final String[] IC_VIDEO = new String[]{
      "aaaaaaaaaaaaaaaa",
      "abbbbbbbbbbbbbba",
      "abbbbbbbbbccbbba",
      "abbbbbbbbbccbbba",
      "abbbbbbbbbbbbbba",
      "abbbbbbbbbbbbbba",
      "abbbbbdbbbbbbbba",
      "abbbbdddbbbbbbba",
      "abbbdddddbbbebba",
      "abbdddddddbeeeba",
      "abdddddddddeeeea",
      "afffffffffffffa".concat("a").substring(0, 16),
      "afffffffffffffa".concat("a").substring(0, 16),
      "aaaaaaaaaaaaaaaa",
      "................",
      "................"
   };
   static final int[] IC_VIDEO_P = new int[]{-12965360, -8469262, -3462, -11630034, -10577094, -8760784};
   static final String[] IC_AUDIO = new String[]{
      "aaaaaaaaaaaaaaaa",
      "abcbcbcbcbcbcbca",
      "acbcbcbcbcbcbcba",
      "abcbcbcbcbcbcbca",
      "acbcbcbcbcbcbcba",
      "abcbcbcbcbcbcbca",
      "acbcbcbcbcbcbcba",
      "abcbcbcbcbcbcbca",
      "acbcbcbcbcbcbcba",
      "abcbcbcbcbcbcbca",
      "acbcbcbcbcbcbcba",
      "abcbcbcbcbcbcbca",
      "acbcbcbcbcbcbcba",
      "abcbcbcbcbcbcbca",
      "aaaaaaaaaaaaaaaa",
      "................"
   };
   static final int[] IC_AUDIO_P = new int[]{-12969464, -7714272, -5215696};
   static final String[] IC_PACKS = new String[]{
      "................",
      ".aaaaaaaaaaaaaa.",
      ".abbbbbbbbbbbba.",
      ".abccccccccccba.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".aaaaaaddaaaaaa.",
      ".abbbbbdebbbbba.",
      ".abbbbbddbbbbba.",
      ".abbbbbbbbbbbba.",
      ".abccccccccccba.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".aaaaaaaaaaaaaa.",
      "................"
   };
   static final int[] IC_PACKS_P = new int[]{-14018038, -5936849, -8762850, -4605509, -12961222};
   static final String[] IC_LANG = new String[]{
      "aaaaaaaaaaaaaaaa",
      "abbbbbbbbbbbbbba",
      "abccbbbbbbbbbbba",
      "abbcbbbbbbbbbbba",
      "abccccbbbbbbbbba",
      "abbcbbbbbbbbbbba",
      "abcbcbbbbbbbbbba",
      "abbbbbbdddddddda",
      "abbbbbbdddeddddd".substring(0, 15).concat("a"),
      "abbbbbbddedeeddda".substring(0, 16),
      "abbbbbbdeddeddda",
      "abbbbbbdeeeeddda",
      "abbbbbbdeddeddda",
      "abbbbbbdddddddda",
      "aaaaaaaaaaaaaaaa",
      "................"
   };
   static final int[] IC_LANG_P = new int[]{-16115142, -13734939, -1, -9721611, -1};

   /** Open directly on a category (the chat's gear button opens the Chat one). */
    public void openTab(int t) { tab = t; scroll = 0; }

   public ZSettings(Screen var1) {
      super(L.t("Settings"));
      this.parent = var1;
      if (ZWorldOptions.singleplayer() != null) {
         super.tab = 10;
      }
   }

   public Screen parent() { return parent; }

   @Override protected String title() { return L.t("Settings").toUpperCase(java.util.Locale.ROOT); }

   @Override
    protected void init() {
        super.init();
        try { options = minecraft.getClass().getField("options").get(minecraft); } catch (Throwable t) { System.out.println("[Orevista/Settings] " + t); }
    }

   // ---------- option access ----------

    private Object inst(String name) {
        try { return options.getClass().getMethod(name).invoke(options); } catch (Throwable t) { return null; }
    }

   private Object get(Object inst) {
        try { return inst.getClass().getMethod("get").invoke(inst); } catch (Throwable t) { return null; }
    }

   private void set(Object inst, Object v) {
        try { inst.getClass().getMethod("set", Object.class).invoke(inst, v); } catch (Throwable t) { System.out.println("[Orevista/Settings] set " + t); }
    }

   private boolean bool(String n) { return Boolean.TRUE.equals(get(inst(n))); }

   private void flip(String n) { Object i = inst(n); if (i != null) set(i, !Boolean.TRUE.equals(get(i))); }

   private double dbl(String n) { Object v = get(inst(n)); return v instanceof Number x ? x.doubleValue() : 0; }

   private int integer(String n) { Object v = get(inst(n)); return v instanceof Number x ? x.intValue() : 0; }

   private int ord(String n) { Object v = get(inst(n)); return v instanceof Enum<?> e ? e.ordinal() : 0; }

   private void setOrd(String n, int i) {
        Object inst = inst(n), v = get(inst);
        if (v instanceof Enum<?> e) set(inst, e.getDeclaringClass().getEnumConstants()[i]);
    }

   private void save() {
        try { options.getClass().getMethod("save").invoke(options); } catch (Throwable t) { System.out.println("[Orevista/Settings] save " + t); }
    }

   // ---------- navigation ----------

    @Override
    protected void back() {
        commit();
        listening = null;
        save();
        minecraft.gui.setScreen(parent);
    }

   private void openModConfig(String modId) {
        if ("orevista".equals(modId)) { minecraft.gui.setScreen(new ZOrevista(this)); return; }
        // 1) the mod's Mod Menu config screen (through the public API interfaces, so reflection is allowed)
        try {
            Class<?> factoryType = Class.forName("com.terraformersmc.modmenu.api.ConfigScreenFactory");
            Class<?> apiType = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi");
            Method getFactory = apiType.getMethod("getModConfigScreenFactory");
            Method create = factoryType.getMethod("create", Screen.class);
            for (net.fabricmc.loader.api.entrypoint.EntrypointContainer<Object> c
                    : net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypointContainers("modmenu", Object.class)) {
                if (!c.getProvider().getMetadata().getId().equals(modId)) continue;
                Object api = c.getEntrypoint();
                if (!apiType.isInstance(api)) continue;
                Object factory = getFactory.invoke(api);
                Object s = factory == null ? null : create.invoke(factory, this);
                if (s instanceof Screen sc) { minecraft.gui.setScreen(sc); return; }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Settings] modmenu " + modId + " " + t); }
        // 2) the mod's own screen classes
        { Screen own = ZMods.ownScreen(modId, this); if (own != null) { minecraft.gui.setScreen(own); return; } }
        String[][] known = {
            { "sodium", "net.caffeinemc.mods.sodium.client.gui.SodiumOptionsGUI", "createScreen" },
            { "sodium", "net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen", "createScreen" },
            { "sodium", "net.caffeinemc.mods.sodium.client.gui.SodiumOptionsGUI", "" },
            { "iris", "net.irisshaders.iris.gui.screen.ShaderPackScreen", "" } };
        for (String[] k : known) {
            if (!k[0].equals(modId)) continue;
            try {
                Class<?> c = Class.forName(k[1]);
                Object s = null;
                if (!k[2].isEmpty()) {
                    for (Method m : c.getMethods())
                        if (m.getName().equals(k[2]) && m.getParameterCount() == 1 && java.lang.reflect.Modifier.isStatic(m.getModifiers())) { s = m.invoke(null, this); break; }
                } else {
                    for (java.lang.reflect.Constructor<?> ctor : c.getConstructors())
                        if (ctor.getParameterCount() == 1 && ctor.getParameterTypes()[0].isInstance(this)) { s = ctor.newInstance(this); break; }
                }
                if (s instanceof Screen sc) { minecraft.gui.setScreen(sc); return; }
            } catch (Throwable t) { System.out.println("[Orevista/Settings] " + k[1] + " " + t); }
        }
        say(L.t("Couldn't open"));
    }

   private void openScreen(String cls) {
        try {
            Class<?> c = Class.forName(cls);
            for (java.lang.reflect.Constructor<?> k : c.getConstructors())
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isInstance(this)) { minecraft.gui.setScreen((Screen) k.newInstance(this)); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Settings] " + cls + " " + t); }
        say(L.t("Not available"));
    }

   void openPacks() {
        try {
            Object repo = minecraft.getClass().getMethod("getResourcePackRepository").invoke(minecraft);
            Object dir = minecraft.getClass().getMethod("getResourcePackDirectory").invoke(minecraft);
            Class<?> ps = Class.forName("net.minecraft.client.gui.screens.packs.PackSelectionScreen");
            java.util.function.Consumer<Object> done = r -> {
                try {
                    for (Method m : options.getClass().getMethods())
                        if (m.getName().equals("updateResourcePacks") && m.getParameterCount() == 1) { m.invoke(options, r); break; }
                } catch (Throwable t) { System.out.println("[Orevista/Settings] packs " + t); }
                minecraft.gui.setScreen(this);
            };
            for (java.lang.reflect.Constructor<?> k : ps.getConstructors())
                if (k.getParameterCount() == 4) { minecraft.gui.setScreen((Screen) k.newInstance(repo, done, dir, Component.translatable("resourcePack.title"))); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Settings] packs " + t); }
        openClassic();
    }

   private void openClassic() {
        classic = true;
        try {
            Class<?> c = Class.forName("net.minecraft.client.gui.screens.options.OptionsScreen");
            for (java.lang.reflect.Constructor<?> k : c.getConstructors())
                if (k.getParameterCount() == 2) { minecraft.gui.setScreen((Screen) k.newInstance(this, options)); break; }
        } catch (Throwable t) { System.out.println("[Orevista/Settings] classic " + t); }
        finally { classic = false; }
    }

   @Override
   protected void left(GuiGraphicsExtractor var1) {
      int i = this.topH + 3 + Math.round(this.H * 0.012F) - Math.round(this.leftScroll);
      int k = Math.round(this.H * 0.07F);
      int l = Math.round(this.H * 0.062F);
      int i1 = Math.round(this.W * 0.012F);
      int j1 = this.leftW - 2 * i1;
      int k1 = Math.round(this.H * 0.07F);
      this.field(var1, i1, i, j1, k1, this.search, false, L.t("Search settings…"));
      int l1 = Math.round(k1 * 0.45F);
      int i2 = i1 + j1 - l1 - Math.round(this.W * 0.008F);
      int j2 = i + (k1 - l1) / 2;
      if (this.search.value.isEmpty()) {
         ZFriends.drawSearchGlyph(var1, i2, j2, l1);
      } else {
         ZFriends.drawCross(var1, i2 + l1 / 2, j2 + l1 / 2, l1);
         this.hit(i2 - 4, i, i1 + j1, i + k1, () -> {
            this.search.value = "";
            this.scroll = 0.0F;
         });
      }

      int j = i + k1 + Math.round(this.H * 0.012F);
      this.filter = this.search.value.trim();
      if (!this.filter.equals(this.lastFilter)) {
         this.lastFilter = this.filter;
         this.scroll = 0.0F;
      }

      j = this.item(var1, j, k, L.t("Accessibility"), "accessibility", IC_ACCESS, IC_ACCESS_P, 0);
      if (ZWorldOptions.singleplayer() != null && this.filter.isEmpty()) {
         j = this.header(var1, j, l, L.t("World"));
         j = this.item(var1, j, k, L.t("Game"), "play-worlds", ZEdit.IC_GEAR, ZEdit.IC_GEAR_P, 10);
      }

      j = this.header(var1, j, l, L.t("Controls"));
      j = this.item(var1, j, k, L.t("Keyboard & Mouse"), "keyboard-mouse", IC_MOUSE, IC_MOUSE_P, 1);
      j = this.header(var1, j, l, L.t("General"));
      j = this.item(var1, j, k, L.t("General"), "general-icon", ZEdit.IC_GEAR, ZEdit.IC_GEAR_P, 2);
      j = this.item(var1, j, k, L.t("Chat"), "chat-icon", IC_CHAT, IC_CHAT_P, 9);
      j = this.item(var1, j, k, L.t("Video"), "painting", IC_VIDEO, IC_VIDEO_P, 3);
      j = this.item(var1, j, k, L.t("Audio"), "sound-block", IC_AUDIO, IC_AUDIO_P, 4);
      j = this.item(var1, j, k, L.t("Global Resources"), "chest", IC_PACKS, IC_PACKS_P, 5);
      j = this.item(var1, j, k, L.t("Language"), "language", IC_LANG, IC_LANG_P, 6);
      j = this.item(var1, j, k, L.t("More Options"), "settings-more-icon", ZEdit.IC_ADV, ZEdit.IC_ADV_P, 7);
      j = this.item(var1, j, k, L.t("Mods"), "settings-mods-icon", ZEdit.IC_PACK, ZEdit.IC_PACK_P, 8);
      ZFriends.Tex zfriends$tex = ZFriends.assetExact("devTab-icon");
      this.category(
         var1,
         j,
         k,
         "Bedrocky",
         zfriends$tex != null && zfriends$tex.w() <= 32 ? "devTab-icon" : null,
         ZEdit.IC_GEAR,
         ZEdit.IC_GEAR_P,
         this.tab == -1,
         () -> this.minecraft.gui.setScreen(new ZOrevista(this))
      );
      j += k;
      this.leftContentH = j - i + Math.round(this.H * 0.02F);
   }

   private void openWorld() {
      this.openTab(10);
   }

   private int header(GuiGraphicsExtractor g, int y, int h, String s) {
        g.fill(0, y + h - 2, leftW, y + h, 0xFF1E1E1E);
        fit(g, s, W * 0.019f, y + (h - 2) / 2f, leftW - W * 0.04f, ts, 0xFFB0B0B0, false);
        return y + h;
    }

   private int item(GuiGraphicsExtractor g, int y, int h, String name, String asset, String[] icon, int[] pal, int t) {
        category(g, y, h, name, asset, icon, pal, tab == t, () -> {
            if (t == PACKS) { openPacks(); return; }
            if (tab != t) { tab = t; scroll = 0; listening = null; }
        });
        return y + h;
    }

   @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        if (options == null) return y;
        if (!filter.isBlank()) {   // search: every page, only the matching rows
            shownCount = 0;
            y += Math.round(sp * 0.8f);
            y = heading(g, L.t("Results for \"") + filter + "\"", y);
            y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
            y = access(g, y); y = keys(g, y); y = general(g, y); y = chat(g, y); y = video(g, y); y = audio(g, y); y = more(g, y);
            if (shownCount == 0) { y += sp; y = desc(g, L.t("No settings match your search."), y, cx1 - cx0); }
            return y + sp;
        }
        return switch (tab) {
            case KEYS -> keys(g, y);
            case GENERAL -> general(g, y);
            case VIDEO -> video(g, y);
            case AUDIO -> audio(g, y);
            case LANG -> language(g, y);
            case MORE -> more(g, y);
            case MODS -> mods(g, y);
            case CHAT -> chat(g, y);
            default -> access(g, y);
        };
    }

   private int title(GuiGraphicsExtractor g, int y, String head, String sub) {
        if (!filter.isBlank()) return y;
        y += Math.round(sp * 0.8f);
        y = heading(g, head, y);
        y += Math.round(lh * 0.7f);
        y = desc(g, sub, y, cx1 - cx0);
        y += Math.round(sp * 0.2f);
        sep(g, y);
        return y + sepH;
    }

   /** Slider row: title, value on the right, description, then the bar. steps > 0 draws Bedrock's segmented track. */
    private int sliderRow(GuiGraphicsExtractor g, int y, String t, String d, String value, double frac, int steps, DoubleConsumer set) {
        if (!shown(t, d)) return y;
        y += sp;
        int top = y;
        float vw = font().width(value) * ZText.crisp(ts);
        y = label(g, t, y, 0xFFFFFFFF, cx1 - cx0 - vw - W * 0.02f);
        text(g, value, cx1 - vw, top + lh / 2f, ts, 0xFFFFFFFF, false);
        if (d != null) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0 - W * 0.04f); }
        y += Math.round(sp * 0.45f);
        int h = Math.round(H * 0.06f);
        slider(g, cx0, y, cx1 - cx0, h, frac, set);
        if (steps > 1 && steps <= 24) {
            int th = Math.max(4, h / 4), ty = y + h / 2 - th / 2, kw = h;
            for (int i = 1; i < steps; i++) {
                int x = cx0 + kw / 2 + Math.round((cx1 - cx0 - kw) * i / (float) steps);
                g.fill(x - 1, ty, x + 1, ty + th, 0xFF1E1E1E);
            }
        }
        y += h + sp;
        sep(g, y);
        return y + sepH;
    }

   private int pctRow(GuiGraphicsExtractor g, int y, String t, String d, String opt) {
        double v = dbl(opt);
        return sliderRow(g, y, t, d, Math.round(v * 100) + "%", v, 0, f -> set(inst(opt), Math.round(f * 100) / 100.0));
    }

   private int intRow(GuiGraphicsExtractor g, int y, String t, String d, String opt, int min, int max, int step, java.util.function.IntFunction<String> fmt) {
        int v = integer(opt);
        int steps = (max - min) / step;
        return sliderRow(g, y, t, d, fmt.apply(v), (v - min) / (double) (max - min), steps <= 24 ? steps : 0,
            f -> set(inst(opt), min + (int) Math.round(f * steps) * step));
    }

   private int boolRow(GuiGraphicsExtractor g, int y, String t, String d, String opt) {
        return toggleRow(g, y, t, d, bool(opt), false, () -> flip(opt));
    }

   private int segRow(GuiGraphicsExtractor g, int y, String t, String d, String[] labels, int sel, IntConsumer pick) {
        if (!shown(t, d)) return y;
        y += sp;
        y = label(g, t, y, 0xFFFFFFFF);
        if (d != null) { y += Math.round(lh * 0.45f); y = desc(g, d, y, cx1 - cx0); }
        y += Math.round(sp * 0.45f);
        y = segments(g, y, labels, Math.max(0, Math.min(labels.length - 1, sel)), false, pick);
        y += sp;
        sep(g, y);
        return y + sepH;
    }

   private int buttonRow(GuiGraphicsExtractor g, int y, String t, String d, String button, Runnable r) {
        if (!shown(t, d)) return y;
        int bw = Math.round(W * 0.14f), bh = Math.round(H * 0.075f);
        y += sp;
        int top = y;
        y = label(g, t, y, 0xFFFFFFFF, cx1 - cx0 - bw - W * 0.04f);
        y += Math.round(lh * 0.45f);
        y = desc(g, d, y, cx1 - cx0 - bw - W * 0.04f);
        int by = top + (y - top) / 2 - bh / 2;
        button(g, cx1 - bw, by, bw, bh, button, 0, r);
        y = Math.max(y, by + bh);
        y += Math.round(sp * 0.4f);
        sep(g, y);
        return y + sepH;
    }

   private int section(GuiGraphicsExtractor g, int y, String head, String sub) {
        if (!filter.isBlank()) return y;
        y += Math.round(sp * 1.1f);
        y = heading(g, head, y);
        y += Math.round(lh * 0.7f);
        y = desc(g, sub, y, cx1 - cx0);
        y += Math.round(sp * 0.2f);
        sep(g, y);
        return y + sepH;
    }

   // ----- Accesibilidad -----
    private int access(GuiGraphicsExtractor g, int y) {
        y = title(g, y, L.t("Accessibility"), ZBedrockFiles.t("Options so everyone can play their own way"));
        y = section(g, y, L.t("Text to Speech"), ZBedrockFiles.t("Choose how on-screen text is read aloud"));
        y = segRow(g, y, L.t("Narrator"), L.t("Reads screen and chat text aloud"),
            new String[] { L.t("@off|Off"), L.t("@everything|All"), L.t("Chat"), L.t("System") }, ord("narrator"), i -> setOrd("narrator", i));
        y = boolRow(g, y, L.t("Narrator Hotkey"), L.t("Turn the narrator on or off with Ctrl + B"), "narratorHotkey");
        y = section(g, y, L.t("Gameplay"), ZBedrockFiles.t("Image and camera options to play more comfortably"));
        y = boolRow(g, y, L.t("Closed Captions"), ZBedrockFiles.t("Shows the sounds happening around you as text"), "showSubtitles");
        y = boolRow(g, y, L.t("Hide Sky Flashes"), L.t("Stops lightning from causing flashes in the sky"), "hideLightningFlash");
        y = pctRow(g, y, L.t("Darkness Effect Strength"), ZBedrockFiles.t("How dark the screen gets from effects like the Warden's"), "darknessEffectScale");
        y = pctRow(g, y, L.t("Screen Distortion"), ZBedrockFiles.t("How much the image wobbles with nausea or in Nether portals"), "screenEffectScale");
        y = pctRow(g, y, L.t("Field of View Effects"), L.t("Controls how much the field of view changes when sprinting or with speed effects"), "fovEffectScale");
        y = pctRow(g, y, L.t("Glint Strength"), ZBedrockFiles.t("How strong the glow on enchanted items is"), "glintStrength");
        y = pctRow(g, y, L.t("Glint Speed"), ZBedrockFiles.t("How fast the glow on enchanted items moves"), "glintSpeed");
        y = section(g, y, L.t("User Interface"), ZBedrockFiles.t("Adapt menus and text to the way you play"));
        y = pctRow(g, y, L.t("Background Opacity (Chat and Captions)"), ZBedrockFiles.t("How dark the background behind chat and captions is"), "textBackgroundOpacity");
        y = pctRow(g, y, L.t("Chat Text Opacity"), L.t("Adjusts the transparency of chat messages"), "chatOpacity");
        double nd = dbl("notificationDisplayTime");
        y = sliderRow(g, y, L.t("System Notification Duration"), L.t("Choose how long notifications stay visible"), String.format(java.util.Locale.ROOT, "%.1fx", nd),
            (nd - 0.5) / 9.5, 0, f -> set(inst("notificationDisplayTime"), Math.round((0.5 + f * 9.5) * 2) / 2.0));
        y = intRow(g, y, L.t("Menu Background Blur"), L.t("How much the world behind menus is blurred"), "menuBackgroundBlurriness", 0, 10, 1, v -> v == 0 ? L.t("@no|Off") : String.valueOf(v));
        y = boolRow(g, y, L.t("High Contrast"), L.t("Improves the contrast of interface elements"), "highContrast");
        y = boolRow(g, y, L.t("High Contrast Block Outline"), ZBedrockFiles.t("Outlines the block you are looking at"), "highContrastBlockOutline");
        return y + sp;
    }

   // ----- Teclado y mouse -----
    private int keys(GuiGraphicsExtractor g, int y) {
        y = title(g, y, L.t("Keyboard & Mouse"), ZBedrockFiles.t("Keys, mouse buttons and how the camera responds"));
        double s = dbl("sensitivity");
        y = sliderRow(g, y, ZBedrockFiles.t("Mouse sensitivity"), ZBedrockFiles.t("How fast the camera turns when you move the mouse"),
            String.valueOf(Math.round(s * 100)), s, 0, f -> set(inst("sensitivity"), Math.round(f * 100) / 100.0));
        double wsens = dbl("mouseWheelSensitivity");
        y = sliderRow(g, y, L.t("Mouse Wheel Sensitivity"), L.t("How far the hotbar moves with each turn of the wheel"),
            String.format(java.util.Locale.ROOT, "%.2f", wsens), (wsens - 1) / 9.0, 0, f -> set(inst("mouseWheelSensitivity"), Math.round((1 + f * 9) * 100) / 100.0));
        y = boolRow(g, y, L.t("Invert Y-Axis Camera"), ZBedrockFiles.t("Moving the mouse up makes the camera look down, and the other way round. Few players use it, but you can try it."), "invertMouseY");
        y = boolRow(g, y, L.t("Invert X-Axis Camera"), L.t("Inverts left and right when looking around"), "invertMouseX");
        y = boolRow(g, y, L.t("Auto Jump"), ZBedrockFiles.t("Climbs one-block steps by itself as you walk into them"), "autoJump");
        y = segRow(g, y, L.t("Sneak"), null, new String[] { L.t("Hold"), L.t("Toggle") }, bool("toggleCrouch") ? 1 : 0, i -> set(inst("toggleCrouch"), i == 1));
        y = segRow(g, y, L.t("Sprint"), null, new String[] { L.t("Hold"), L.t("Toggle") }, bool("toggleSprint") ? 1 : 0, i -> set(inst("toggleSprint"), i == 1));
        y = boolRow(g, y, L.t("Discrete Scrolling"), L.t("The mouse wheel moves one slot at a time"), "discreteMouseScroll");
        y = section(g, y, L.t("Keyboard & Mouse Bindings"), ZBedrockFiles.t("Change what each key and mouse button does"));
        Object[] maps = keyMappings();
        int rh = Math.round(H * 0.085f), bw = Math.round((cx1 - cx0) * 0.4f), bh = Math.round(rh * 0.68f);
        if (filter.isBlank()) {   // search only among the key bindings
            y += Math.round(sp * 0.6f);
            int fh = Math.round(H * 0.075f);
            field(g, cx0, y, cx1 - cx0, fh, keySearch, false, L.t("Search bindings (action or key)…"));
            int is = Math.round(fh * 0.45f), ix = cx1 - is - Math.round(W * 0.01f), iy = y + (fh - is) / 2;
            if (keySearch.value.isEmpty()) ZFriends.drawSearchGlyph(g, ix, iy, is);
            else { ZFriends.drawCross(g, ix + is / 2, iy + is / 2, is); hit(ix - 4, y, cx1, y + fh, () -> keySearch.value = ""); }
            y += fh + Math.round(sp * 0.6f); sep(g, y); y += sepH;
        }
        String kf = norm(!filter.isBlank() ? filter : keySearch.value.trim());
        int keysShown = 0;
        for (Object km : maps) {
            String name = tr(call(km, "getName"));
            String key = listening == km ? "> ... <" : comp(call(km, "getTranslatedKeyMessage"));
            if (key.isEmpty() || key.equalsIgnoreCase("Not bound") || Boolean.TRUE.equals(call(km, "isUnbound"))) key = listening == km ? key : L.t("Not bound");
            String cat = tr(call(km, "getCategory"));
            if (!kf.isEmpty() && !norm(name).contains(kf) && !norm(key).contains(kf) && !norm(cat).contains(kf)) continue;
            keysShown++; shownCount++;
            if (y + rh > topH && y < H) {
                fit(g, name, cx0, y + rh / 2f, cx1 - cx0 - bw - W * 0.02f, ts, 0xFFFFFFFF, false);
                int bx = cx1 - bw, by = y + (rh - bh) / 2;
                boolean hov = over(bx, by, bx + bw, by + bh);
                g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, listening == km ? 0xFFFFFFFF : 0xFF1E1E1E);
                g.fill(bx, by, bx + bw, by + bh, hov ? 0xFF3C3D3E : 0xFF313233);
                ZText.boxLabel(g, font(), key, bx + bw / 2f, by + bh / 2f, bw - 10, bh - 2, ts, 0xFFFFFFFF);
                hit(bx, by, bx + bw, by + bh, () -> listening = km);
            }
            y += rh;
            sep(g, y);
            y += sepH;
        }
        if (keysShown == 0 && filter.isBlank() && !keySearch.value.isBlank()) { y += sp; y = desc(g, L.t("No bindings match."), y, cx1 - cx0); }
        y = buttonRow(g, y, L.t("Reset to Default Bindings"), ZBedrockFiles.t("Puts every key and button back the way they came"), L.t("@restart|Reset"), () -> {
            for (Object km : keyMappings()) {
                try { setKey(km, call(km, "getDefaultKey")); } catch (Throwable ignored) {}
            }
            resetMappings();
        });
        return y + sp;
    }

   private Object[] keyMappings() {
        try { return (Object[]) options.getClass().getField("keyMappings").get(options); } catch (Throwable t) { return new Object[0]; }
    }

   private static Object call(Object o, String n) {
        try { return o.getClass().getMethod(n).invoke(o); } catch (Throwable t) { return null; }
    }

   private static String comp(Object c) {
        if (c == null) return "";
        try { return String.valueOf(c.getClass().getMethod("getString").invoke(c)); } catch (Throwable t) { return String.valueOf(c); }
    }

   private static String tr(Object key) { return key == null ? "" : comp(Component.translatable(String.valueOf(key))); }

   private void setKey(Object km, Object key) throws Exception {
        for (Method m : km.getClass().getMethods())
            if (m.getName().equals("setKey") && m.getParameterCount() == 1) { m.invoke(km, key); return; }
    }

   private void resetMappings() {
        try { Class.forName("net.minecraft.client.KeyMapping").getMethod("resetMapping").invoke(null); } catch (Throwable ignored) {}
        save();
    }

   private void bind(Object key) {
        Object km = listening;
        listening = null;
        if (km == null || key == null) return;
        try { setKey(km, key); resetMappings(); } catch (Throwable t) { System.out.println("[Orevista/Settings] bind " + t); }
    }

   @Override
   public boolean keyPressed(KeyEvent var1) {
      if (ZGameTab.key(this, var1)) {
         return true;
      } else if (this.listening != null) {
         try {
            Class oclass = Class.forName("com.mojang.blaze3d.platform.InputConstants");
            Object object = var1.key() == ZKeys.ESC ? oclass.getField("UNKNOWN").get(null) : oclass.getMethod("getKey", KeyEvent.class).invoke(null, var1);
            this.bind(object);
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Settings] key " + throwable);
            this.listening = null;
         }

         return true;
      } else {
         return super.keyPressed(var1);
      }
   }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (listening != null) {
            try {
                Class<?> type = Class.forName("com.mojang.blaze3d.platform.InputConstants$Type");
                Object mouse = type.getField("MOUSE").get(null);
                bind(type.getMethod("getOrCreate", int.class).invoke(mouse, e.button()));
            } catch (Throwable t) { System.out.println("[Orevista/Settings] mouse " + t); listening = null; }
            return true;
        }
        return super.mouseClicked(e, dbl);
    }

   // ----- General -----
    private int general(GuiGraphicsExtractor g, int y) {
        y = title(g, y, L.t("General"), ZBedrockFiles.t("Network, credits and other general options"));
        y = segRow(g, y, L.t("Main Hand"), L.t("Which hand you hold items in"), new String[] { L.t("Left"), L.t("Right") }, ord("mainHand"), i -> setOrd("mainHand", i));
        y = boolRow(g, y, L.t("Hide Splash Texts"), L.t("Removes the yellow texts from the main menu"), "hideSplashTexts");
        y = boolRow(g, y, L.t("Mojang Studios Dark Background"), L.t("Dark loading screen when the game starts"), "darkMojangStudiosBackground");
        y = section(g, y, L.t("Pause"), L.t("Take a break while playing solo"));
        boolean pause = pauseOnLostFocus();
        y = toggleRow(g, y, L.t("Pause on Lost Focus"), ZBedrockFiles.t("Pauses the game when you switch to another window"), pause, false, () -> setPauseOnLostFocus(!pause));
        y = section(g, y, L.t("Network Settings"), ZBedrockFiles.t("Connection and options for playing online"));
        y = boolRow(g, y, L.t("Allow Server Listing"), L.t("Lets servers show your name in their player list"), "allowServerListing");
        y = boolRow(g, y, L.t("Realms Notifications"), L.t("Shows Realms notices on the main menu"), "realmsNotifications");
        y = section(g, y, L.t("Miscellaneous"), ZBedrockFiles.t("Assorted options that don't fit anywhere else"));
        y = buttonRow(g, y, L.t("Mods"), L.t("List of installed mods and their settings"), L.t("View"), () -> ZMods.open(this));
        y = buttonRow(g, y, L.t("Credits"), ZBedrockFiles.t("The people who made Minecraft possible"), L.t("View"), () -> openScreen("net.minecraft.client.gui.screens.CreditsAndAttributionScreen"));
        y = buttonRow(g, y, L.t("Classic Java Settings"), L.t("Opens the original Java options screen"), L.t("Open"), this::openClassic);
        if (filter.isBlank()) {
            y += sp;
            y = desc(g, L.t("Version: Java Edition 26.3 (Fabric)"), y, cx1 - cx0);
        }
        return y + sp;
    }

   private boolean pauseOnLostFocus() {
        try { return options.getClass().getField("pauseOnLostFocus").getBoolean(options); } catch (Throwable t) { return true; }
    }

   private void setPauseOnLostFocus(boolean v) {
        try { options.getClass().getField("pauseOnLostFocus").setBoolean(options, v); } catch (Throwable ignored) {}
    }

   private int video(GuiGraphicsExtractor var1, int var2) {
      var2 = this.title(var1, var2, L.t("Video"), ZBedrockFiles.t("Change how the game looks and its image quality"));
      var2 = this.section(var1, var2, L.t("General"), L.t("Common Visual Settings"));
      var2 = this.intRow(var1, var2, L.t("Field of View"), ZBedrockFiles.t("How wide the camera's view is"), "fov", 30, 110, 1, var0 -> var0 + "°");
      var2 = this.segRow(
         var1,
         var2,
         L.t("Camera Perspective"),
         ZBedrockFiles.t("First person, or see your character from behind or in front"),
         new String[]{L.t("First Person"), L.t("Third Person Back"), L.t("Third Person Front")},
         this.camera(),
         this::setCamera
      );
      var2 = this.section(var1, var2, ZBedrockFiles.t("Image and performance"), ZBedrockFiles.t("How the game looks and how smoothly it runs"));
      int i = this.ord("graphicsPreset");
      var2 = this.segRow(
         var1,
         var2,
         L.t("Mode"),
         ZBedrockFiles.t("Graphics quality level of the game"),
         new String[]{L.t("@graphics|Fast"), L.t("@masc|Fancy"), L.t("Fabulous")},
         Math.min(i, 2),
         this::setPreset
      );
      var2 = this.buttonRow(
         var1, var2, L.t("Advanced Video Settings"), L.t("All of Sodium's performance options"), L.t("Open"), () -> this.openModConfig("sodium")
      );
      var2 = this.buttonRow(var1, var2, L.t("Shaders"), L.t("Choose and configure shader packs (Iris)"), L.t("Open"), () -> this.openModConfig("iris"));
      double d0 = this.dbl("gamma");
      var2 = this.sliderRow(
         var1,
         var2,
         L.t("Brightness"),
         ZBedrockFiles.t("If everything still looks too dark, turn up your monitor or TV brightness"),
         Math.round(d0 * 100.0) + "%",
         d0,
         0,
         var1x -> this.set(this.inst("gamma"), Math.round(var1x * 100.0) / 100.0)
      );
      int j = this.integer("framerateLimit");
      var2 = this.sliderRow(
         var1,
         var2,
         L.t("Frame Rate Limit"),
         ZBedrockFiles.t("Cap the frames per second so the game runs evenly and your computer stays cool"),
         j >= 260 ? L.t("Unlimited") : j + L.t(" FPS"),
         (j - 10) / 250.0,
         0,
         var1x -> this.set(this.inst("framerateLimit"), 10 + (int)Math.round(var1x * 25.0) * 10)
      );
      var2 = this.boolRow(
         var1, var2, L.t("VSync"), L.t("Syncs frames with your monitor to avoid screen tearing"), "enableVsync"
      );
      var2 = this.boolRow(var1, var2, L.t("Smooth Lighting"), ZBedrockFiles.t("Softer light and shadows between blocks"), "ambientOcclusion");
      var2 = this.intRow(
         var1,
         var2,
         L.t("Render Distance"),
         ZBedrockFiles.t("How far you can see the world. More distance can lower the frame rate"),
         "renderDistance",
         2,
         32,
         1,
         var0 -> var0 + L.t(" pieces")
      );
      var2 = this.intRow(
         var1,
         var2,
         L.t("Simulation distance"),
         L.t("The game loads and applies changes within a range of blocks around the player"),
         "simulationDistance",
         5,
         32,
         1,
         var0 -> var0 + L.t(" pieces")
      );
      var2 = this.segRow(
         var1,
         var2,
         L.t("Render Clouds"),
         ZBedrockFiles.t("Shows or hides the clouds in the sky"),
         new String[]{L.t("@no|Off"), L.t("Fast"), L.t("Fancy")},
         this.ord("cloudStatus"),
         var1x -> this.setOrd("cloudStatus", var1x)
      );
      var2 = this.boolRow(var1, var2, L.t("Fancy Leaves"), L.t("@alt|Fancy Leaves"), "cutoutLeaves");
      var2 = this.segRow(
         var1,
         var2,
         L.t("Particles"),
         null,
         new String[]{L.t("All"), L.t("Decreased"), L.t("Minimal")},
         this.ord("particles"),
         var1x -> this.setOrd("particles", var1x)
      );
      var2 = this.boolRow(var1, var2, L.t("Entity Shadows"), L.t("Mobs and players cast shadows on the ground"), "entityShadows");
      var2 = this.intRow(
         var1,
         var2,
         L.t("Biome Blend"),
         L.t("Smooths the color change of grass and water between biomes"),
         "biomeBlendRadius",
         0,
         7,
         1,
         var0 -> var0 == 0 ? L.t("@no|Off") : var0 * 2 + 1 + "x" + (var0 * 2 + 1)
      );
      var2 = this.section(var1, var2, L.t("View Customization"), ZBedrockFiles.t("Hide parts of the screen to record, stream or take screenshots"));
      var2 = this.boolRow(var1, var2, L.t("Full Screen"), L.t("Minecraft in full screen"), "fullscreen");
      var2 = this.boolRow(var1, var2, L.t("Vignette"), L.t("Darkens the edges of the screen slightly"), "vignette");
      var2 = this.segRow(
         var1,
         var2,
         L.t("Attack Indicator"),
         null,
         new String[]{L.t("@no|Off"), L.t("Crosshair"), L.t("Hotbar")},
         this.ord("attackIndicator"),
         var1x -> this.setOrd("attackIndicator", var1x)
      );
      var2 = this.boolRow(
         var1,
         var2,
         L.t("Show Autosave Icon"),
         ZBedrockFiles.t("Shows an icon when the game saves by itself"),
         "showAutosaveIndicator"
      );
      var2 = this.section(var1, var2, L.t("Video Accessibility"), ZBedrockFiles.t("Options to play more comfortably"));
      int k = this.integer("guiScale");
      var2 = TogHover.uiScaleRow(
         this,
         var1,
         var2,
         L.t("UI Scale Modifier"),
         L.t("Choose the size of the on-screen information and other interface elements"),
         new String[]{L.t("Auto"), "1", "2", "3", "4"},
         Math.min(k, 4),
         var1x -> {
            this.set(this.inst("guiScale"), var1x);
            this.resize();
         }
      );
      double d1 = this.dbl("panoramaSpeed");
      var2 = this.sliderRow(
         var1,
         var2,
         L.t("Panorama Scroll Speed"),
         ZBedrockFiles.t("How fast the main menu scenery turns"),
         Math.round(d1 * 100.0) + "%",
         d1,
         0,
         var1x -> this.set(this.inst("panoramaSpeed"), Math.max(0.01, Math.round(var1x * 100.0) / 100.0))
      );
      var2 = this.boolRow(var1, var2, L.t("View Bobbing"), L.t("The camera moves when walking"), "bobView");
      var2 = this.pctRow(var1, var2, L.t("Damage Tilt"), ZBedrockFiles.t("How much the camera shakes when you get hurt"), "damageTiltStrength");
      return var2 + this.sp;
   }

   private int camera() {
        try { Object c = options.getClass().getMethod("getCameraType").invoke(options); return ((Enum<?>) c).ordinal(); } catch (Throwable t) { return 0; }
    }

   private void setCamera(int i) {
        try {
            Class<?> ct = Class.forName("net.minecraft.client.CameraType");
            options.getClass().getMethod("setCameraType", ct).invoke(options, ct.getEnumConstants()[i]);
        } catch (Throwable t) { System.out.println("[Orevista/Settings] camera " + t); }
    }

   private void setPreset(int i) {
        try {
            Class<?> gp = Class.forName("net.minecraft.client.GraphicsPreset");
            options.getClass().getMethod("applyGraphicsPreset", gp).invoke(options, gp.getEnumConstants()[i]);
            set(inst("graphicsPreset"), gp.getEnumConstants()[i]);
        } catch (Throwable t) { System.out.println("[Orevista/Settings] preset " + t); }
    }

   private void resize() {
        try {
            for (Method m : minecraft.getClass().getMethods()) if (m.getName().equals("resizeDisplay") && m.getParameterCount() == 0) { m.invoke(minecraft); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Settings] resize " + t); }
    }

   private int audio(GuiGraphicsExtractor g, int y) {
        y = title(g, y, L.t("Audio"), ZBedrockFiles.t("Volume of the music and each kind of sound"));
        for (String[] s : SOUNDS) {
            Object oi = soundInst(s[0]);
            if (oi == null) continue;
            Object v = get(oi);
            double d = v instanceof Number n ? n.doubleValue() : 1;
            y = sliderRow(g, y, L.t(s[1]), ZBedrockFiles.t(s[2]), Math.round(d * 100) + "%", d, 0, f -> set(oi, Math.round(f * 100) / 100.0));
        }
        y = boolRow(g, y, L.t("Subtitles"), L.t("Shows text for the sounds around you"), "showSubtitles");
        y = boolRow(g, y, L.t("Directional Audio"), L.t("3D sound for headphones"), "directionalAudio");
        y = segRow(g, y, L.t("Music Frequency"), null, new String[] { L.t("Normal"), L.t("Frequent"), L.t("Constant") }, ord("musicFrequency"), i -> setOrd("musicFrequency", i));
        return y + sp;
    }

   private Object soundInst(String src) {
        try {
            Class<?> ss = Class.forName("net.minecraft.sounds.SoundSource");
            Object v = null;
            for (Object o : ss.getEnumConstants()) if (((Enum<?>) o).name().equals(src)) v = o;
            if (v == null) return null;
            return options.getClass().getMethod("getSoundSourceOptionInstance", ss).invoke(options, v);
        } catch (Throwable t) { return null; }
    }

   private List<String> extraOptions() {
        if (extraOptions != null) return extraOptions;
        List<String> out = new ArrayList<>();
        try {
            Class<?> oi = Class.forName("net.minecraft.client.OptionInstance");
            for (Method m : options.getClass().getMethods()) {
                if (m.getParameterCount() != 0 || !oi.isAssignableFrom(m.getReturnType())) continue;
                if (SHOWN.contains(m.getName())) continue;
                out.add(m.getName());
            }
        } catch (Throwable t) { System.out.println("[Orevista/Settings] options list " + t); }
        out.sort(String::compareTo);
        return extraOptions = out;
    }

   private static Object field(Object o, String name) {
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            try { java.lang.reflect.Field f = k.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (Throwable ignored) {}
        }
        return null;
    }

   private String caption(Object inst) {
        String c = comp(field(inst, "caption"));
        return c.isEmpty() ? "?" : c;
    }

   @SuppressWarnings("unchecked")
    private String valueText(Object inst, Object value) {
        try {
            Object fn = field(inst, "toString");
            if (fn instanceof java.util.function.Function<?, ?> f) {
                String full = comp(((java.util.function.Function<Object, Object>) f).apply(value));
                String cap = caption(inst);
                if (full.startsWith(cap + ": ")) full = full.substring(cap.length() + 2);
                return full;
            }
        } catch (Throwable ignored) {}
        return String.valueOf(value);
    }

   private int genericRow(GuiGraphicsExtractor g, int y, Object inst) {
        Object v = get(inst);
        String cap = caption(inst);
        if (v instanceof Boolean b) return toggleRow(g, y, cap, valueText(inst, v), b, false, () -> set(inst, !b));
        Object values = field(inst, "values");
        if (values != null) {
            try {
                Method to = null, from = null;
                for (Method m : values.getClass().getMethods()) {
                    if (m.getName().equals("toSliderValue") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Object.class) to = m;
                    if (m.getName().equals("fromSliderValue") && m.getParameterCount() == 1 && m.getReturnType() == Object.class) from = m;
                }
                if (to != null && from != null) {
                    to.setAccessible(true); from.setAccessible(true);
                    final Method fFrom = from;
                    double frac = ((Number) to.invoke(values, v)).doubleValue();
                    return sliderRow(g, y, cap, null, valueText(inst, v), frac, 0, f -> {
                        try { set(inst, fFrom.invoke(values, f)); } catch (Throwable ignored) {}
                    });
                }
            } catch (Throwable ignored) {}
        }
        if (v instanceof Enum<?> e) {
            Object[] all = e.getDeclaringClass().getEnumConstants();
            if (all.length <= 4) {
                String[] labels = new String[all.length];
                for (int i = 0; i < all.length; i++) labels[i] = valueText(inst, all[i]);
                return segRow(g, y, cap, null, labels, e.ordinal(), i -> set(inst, all[i]));
            }
            return buttonRow(g, y, cap, valueText(inst, v), L.t("Change"), () -> set(inst, all[(e.ordinal() + 1) % all.length]));
        }
        return y;
    }

   private int more(GuiGraphicsExtractor g, int y) {
        y = title(g, y, L.t("More Options"), L.t("All other game options. Ones added by new Minecraft versions show up here automatically."));
        for (String n : extraOptions()) {
            Object inst = inst(n);
            if (inst == null) continue;
            try { y = genericRow(g, y, inst); } catch (Throwable t) { /* skip broken option */ }
        }
        y = buttonRow(g, y, L.t("Classic Java Settings"), L.t("In case you're looking for something that isn't here"), L.t("Open"), this::openClassic);
        return y + sp;
    }

   private List<String[]> modList() {
        if (modList != null) return modList;
        List<String[]> out = new ArrayList<>();
        try {
            for (net.fabricmc.loader.api.entrypoint.EntrypointContainer<Object> c
                    : net.fabricmc.loader.api.FabricLoader.getInstance().getEntrypointContainers("modmenu", Object.class)) {
                var meta = c.getProvider().getMetadata();
                String id = meta.getId();
                if (id.equals("minecraft") || id.equals("modmenu")) continue;
                boolean dup = false;
                for (String[] r : out) if (r[0].equals(id)) dup = true;
                if (!dup) out.add(new String[] { id, meta.getName(), meta.getDescription() });
            }
        } catch (Throwable t) { System.out.println("[Orevista/Settings] mods " + t); }
        out.sort((a, b) -> a[1].compareToIgnoreCase(b[1]));
        return modList = out;
    }

   private int mods(GuiGraphicsExtractor g, int y) {
        y = title(g, y, L.t("Mods"), L.t("Settings for each installed mod. New mods show up here automatically."));
        for (String[] m : modList()) {
            String d = m[2] == null || m[2].isBlank() ? m[0] : m[2];
            if (d.length() > 140) d = d.substring(0, 137) + "…";
            y = buttonRow(g, y, m[1], d, L.t("Open"), () -> openModConfig(m[0]));
        }
        y = buttonRow(g, y, L.t("Mod List"), L.t("All installed mods"), L.t("View"), () -> ZMods.open(this));
        return y + sp;
    }

   // ----- Chat (also opened from the chat's gear button) -----
    private int chat(GuiGraphicsExtractor g, int y) {
        y = title(g, y, L.t("Chat"), L.t("How chat messages look and behave"));
        y = segRow(g, y, L.t("Chat Visibility"), null, new String[] { L.t("Shown"), L.t("Commands Only"), L.t("Hidden") }, ord("chatVisibility"), i -> setOrd("chatVisibility", i));
        y = pctRow(g, y, L.t("Text Size"), L.t("Scale of chat messages"), "chatScale");
        y = pctRow(g, y, L.t("Width"), L.t("Width of the chat window"), "chatWidth");
        y = pctRow(g, y, L.t("Height (Open)"), L.t("How many messages show with the chat open"), "chatHeightFocused");
        y = pctRow(g, y, L.t("Height (Closed)"), L.t("How many messages show while you play"), "chatHeightUnfocused");
        y = pctRow(g, y, L.t("Line Spacing"), L.t("Space between messages"), "chatLineSpacing");
        y = pctRow(g, y, L.t("Chat Text Opacity"), L.t("Message transparency"), "chatOpacity");
        y = pctRow(g, y, L.t("Background Opacity"), L.t("Darkness behind messages"), "textBackgroundOpacity");
        double d = dbl("chatDelay");
        y = sliderRow(g, y, L.t("Message Delay"), L.t("Wait between messages that arrive close together"), d <= 0 ? L.t("No Delay") : String.format(java.util.Locale.ROOT, "%.1f s", d),
            d / 6.0, 0, f -> set(inst("chatDelay"), Math.round(f * 60) / 10.0));
        y = boolRow(g, y, L.t("Chat Colors"), L.t("Shows colors in chat messages"), "chatColors");
        y = boolRow(g, y, L.t("Web Links"), L.t("Lets you open links from chat"), "chatLinks");
        y = boolRow(g, y, L.t("Confirm Links"), L.t("Asks before opening a link"), "chatLinksPrompt");
        y = boolRow(g, y, L.t("Command Suggestions"), L.t("Shows suggestions when typing commands"), "autoSuggestions");
        y = boolRow(g, y, L.t("Save Drafts"), L.t("Keeps what you were typing when you close the chat"), "saveChatDrafts");
        y = boolRow(g, y, L.t("Background in Chat Only"), L.t("The dark background is only used in chat, not in subtitles"), "backgroundForChatOnly");
        y = boolRow(g, y, L.t("Only Show Secure Chat"), L.t("Hides messages that aren't signed"), "onlyShowSecureChat");
        y = boolRow(g, y, L.t("Hide Matched Names"), L.t("Hides messages from blocked players on servers"), "hideMatchedNames");
        return y + sp;
    }

   // ----- Idioma -----
    private int language(GuiGraphicsExtractor g, int y) {
        y = title(g, y, L.t("Language"), ZBedrockFiles.t("The language the game is shown in"));
        try {
            Object lm = minecraft.getClass().getMethod("getLanguageManager").invoke(minecraft);
            String selected = String.valueOf(lm.getClass().getMethod("getSelected").invoke(lm));
            java.util.Map<?, ?> langs = (java.util.Map<?, ?>) lm.getClass().getMethod("getLanguages").invoke(lm);
            int rh = Math.round(H * 0.1f);
            List<Object[]> rows = new ArrayList<>();
            for (java.util.Map.Entry<?, ?> e : langs.entrySet()) {
                Object info = e.getValue();
                rows.add(new Object[] { String.valueOf(e.getKey()), String.valueOf(call(info, "name")), String.valueOf(call(info, "region")) });
            }
            rows.sort((a, b) -> ((String) a[1]).compareToIgnoreCase((String) b[1]));
            for (Object[] r : rows) {
                String code = (String) r[0];
                boolean sel = code.equals(selected);
                if (y + rh > topH && y < H) {
                    boolean hov = over(cx0, y, cx1, y + rh);
                    if (hov) g.fill(rightX, y, W, y + rh, 0xFF525355);
                    int d = Math.round(rh * 0.2f), dx = cx0 + d, dy = y + rh / 2;
                    diamond(g, dx, dy, d, sel);
                    float lx = dx + d * 2 + W * 0.008f;
                    fit(g, (String) r[1], lx, y + rh * 0.34f, cx1 - lx, ts, 0xFFFFFFFF, false);
                    fit(g, (String) r[2], lx, y + rh * 0.68f, cx1 - lx, ts, 0xFFB0B0B0, false);
                    hit(cx0, y, cx1, y + rh, () -> setLanguage(lm, code));
                }
                y += rh;
            }
        } catch (Throwable t) { y = desc(g, L.t("Couldn't read the language list"), y + sp, cx1 - cx0); }
        return y + sp;
    }

   private void diamond(GuiGraphicsExtractor g, int cx, int cy, int r, boolean sel) {
        for (int i = -r; i <= r; i++) {
            int w = r - Math.abs(i);
            g.fill(cx - w - 1, cy + i, cx + w + 1, cy + i + 1, 0xFF1E1E1E);
        }
        int in = r - 2;
        for (int i = -in; i <= in; i++) {
            int w = in - Math.abs(i);
            g.fill(cx - w, cy + i, cx + w, cy + i + 1, sel ? 0xFF3C8527 : 0xFF8B8B8D);
        }
        if (sel) {
            int c = Math.max(1, in / 3);
            for (int i = -c; i <= c; i++) { int w = c - Math.abs(i); g.fill(cx - w, cy + i, cx + w + 1, cy + i + 1, 0xFFFFFFFF); }
        }
    }

   private void setLanguage(Object lm, String code) {
        try {
            if (code.equals(lm.getClass().getMethod("getSelected").invoke(lm))) return;
            lm.getClass().getMethod("setSelected", String.class).invoke(lm, code);
            options.getClass().getField("languageCode").set(options, code);
            save();
            minecraft.getClass().getMethod("reloadResourcePacks").invoke(minecraft);
        } catch (Throwable t) { System.out.println("[Orevista/Settings] language " + t); }
    }

   @Override
   protected void overlay(GuiGraphicsExtractor var1) {
      ZGameTab.overlay(this, var1);
   }
}
