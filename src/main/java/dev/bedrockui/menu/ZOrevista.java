package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public class ZOrevista extends ZForm {
   private static final int GENERAL = 0;
   private static final int TITLE = 1;
   private static final int PAUSE = 2;
   private static final int PLAY = 3;
   private static final int LOADING = 4;
   private static final int INVENTORY = 5;
   private static final int BLOCKS = 6;
   private static final int HUD = 7;
   private static final int INFO = 8;
   private static final int CHAT = 9;
   private static final int DEATH = 10;
   private static final int STYLE = 11;
   private static final int WARDROBE = 12;
   private static final int XBOX = 13;
   private static final int ABOUT = 14;
   private static final Identifier ICON = Identifier.fromNamespaceAndPath("orevista", "icon.png");
   private final Screen parent;
   private final ZForm.Field search = new ZForm.Field("", 40, false, var0 -> {});
   private String lastFilter = "";
   private boolean dirtyCfg;
   private boolean dirtyPrefs;
   private boolean confirmReset;
   private String pvTitle;
   private String pvDesc;
   private String pvIcon;
   private String pvImage;
   private int pvState = -1;
   private int pvTab = -1;
   private String curCat;
   private int curTab;
   private int panelX0;
   private int panelX1;
   private static boolean drawLogged;
   private static boolean loggedTrace;
   private static final Map<String, String> TEX = Map.ofEntries(
      Map.entry("minecraft:amethyst_shard", "item/amethyst_shard"),
      Map.entry("minecraft:anvil", "block/anvil"),
      Map.entry("minecraft:armor_stand", "item/armor_stand"),
      Map.entry("minecraft:barrel", "block/barrel_side"),
      Map.entry("minecraft:beacon", "block/beacon"),
      Map.entry("minecraft:bell", "item/bell"),
      Map.entry("minecraft:book", "item/book"),
      Map.entry("minecraft:bookshelf", "block/bookshelf"),
      Map.entry("minecraft:brewing_stand", "item/brewing_stand"),
      Map.entry("minecraft:chest_minecart", "item/chest_minecart"),
      Map.entry("minecraft:clock", "item/clock_00"),
      Map.entry("minecraft:command_block", "block/command_block_front"),
      Map.entry("minecraft:comparator", "item/comparator"),
      Map.entry("minecraft:compass", "item/compass_00"),
      Map.entry("minecraft:crafting_table", "block/crafting_table_front"),
      Map.entry("minecraft:diamond", "item/diamond"),
      Map.entry("minecraft:elytra", "item/elytra"),
      Map.entry("minecraft:emerald", "item/emerald"),
      Map.entry("minecraft:emerald_block", "block/emerald_block"),
      Map.entry("minecraft:enchanting_table", "block/enchanting_table_top"),
      Map.entry("minecraft:ender_eye", "item/ender_eye"),
      Map.entry("minecraft:ender_pearl", "item/ender_pearl"),
      Map.entry("minecraft:feather", "item/feather"),
      Map.entry("minecraft:filled_map", "item/map"),
      Map.entry("minecraft:furnace", "block/furnace_front"),
      Map.entry("minecraft:glass", "block/glass"),
      Map.entry("minecraft:glass_pane", "block/glass"),
      Map.entry("minecraft:glow_ink_sac", "item/glow_ink_sac"),
      Map.entry("minecraft:glowstone_dust", "item/glowstone_dust"),
      Map.entry("minecraft:goat_horn", "item/goat_horn"),
      Map.entry("minecraft:golden_apple", "item/golden_apple"),
      Map.entry("minecraft:grass_block", "block/grass_block_side"),
      Map.entry("minecraft:hopper", "item/hopper"),
      Map.entry("minecraft:item_frame", "item/item_frame"),
      Map.entry("minecraft:lead", "item/lead"),
      Map.entry("minecraft:leather_chestplate", "item/iron_chestplate"),
      Map.entry("minecraft:lime_dye", "item/lime_dye"),
      Map.entry("minecraft:loom", "block/loom_front"),
      Map.entry("minecraft:map", "item/map"),
      Map.entry("minecraft:name_tag", "item/name_tag"),
      Map.entry("minecraft:note_block", "block/note_block"),
      Map.entry("minecraft:oak_door", "item/oak_door"),
      Map.entry("minecraft:oak_hanging_sign", "item/oak_hanging_sign"),
      Map.entry("minecraft:oak_sign", "item/oak_sign"),
      Map.entry("minecraft:painting", "item/painting"),
      Map.entry("minecraft:paper", "item/paper"),
      Map.entry("minecraft:phantom_membrane", "item/phantom_membrane"),
      Map.entry("minecraft:piston", "block/piston_side"),
      Map.entry("minecraft:player_head", "block/carved_pumpkin"),
      Map.entry("minecraft:recovery_compass", "item/recovery_compass_00"),
      Map.entry("minecraft:red_dye", "item/red_dye"),
      Map.entry("minecraft:redstone", "item/redstone"),
      Map.entry("minecraft:redstone_torch", "block/redstone_torch"),
      Map.entry("minecraft:repeater", "item/repeater"),
      Map.entry("minecraft:sandstone", "block/sandstone"),
      Map.entry("minecraft:smithing_table", "block/smithing_table_front"),
      Map.entry("minecraft:spyglass", "item/spyglass"),
      Map.entry("minecraft:stone_button", "block/stone"),
      Map.entry("minecraft:tnt", "block/tnt_side"),
      Map.entry("minecraft:totem_of_undying", "item/totem_of_undying"),
      Map.entry("minecraft:white_banner", "block/white_wool"),
      Map.entry("minecraft:writable_book", "item/writable_book"),
      Map.entry("minecraft:crafter", "block/crafter_north"),
      Map.entry("minecraft:stonecutter", "block/stonecutter_side"),
      Map.entry("minecraft:grindstone", "block/grindstone_side"),
      Map.entry("minecraft:cartography_table", "block/cartography_table_top"),
      Map.entry("minecraft:dispenser", "block/dispenser_front"),
      Map.entry("minecraft:saddle", "item/saddle"),
      Map.entry("minecraft:lectern", "block/lectern_front"),
      Map.entry("minecraft:structure_block", "block/structure_block"),
      Map.entry("minecraft:red_bed", "block/red_bed_head_up"),
      Map.entry("minecraft:iron_sword", "item/iron_sword"),
      Map.entry("minecraft:dragon_egg", "block/dragon_egg"),
      Map.entry("minecraft:oak_planks", "block/oak_planks"),
      Map.entry("minecraft:command_block_icon", "block/command_block_front")
   );
   private static final Map<String, Object> PICS = new HashMap<>();
   private static final String[] CAT_ITEM = new String[]{
      "minecraft:comparator",
      "minecraft:grass_block",
      "minecraft:clock",
      "minecraft:filled_map",
      "minecraft:ender_eye",
      "minecraft:chest",
      "minecraft:crafting_table",
      "minecraft:golden_apple",
      "minecraft:compass",
      "minecraft:writable_book",
      "minecraft:totem_of_undying",
      "minecraft:painting",
      "minecraft:leather_chestplate",
      "minecraft:emerald",
      "minecraft:book"
   };
   private String needs;
   private final List<Runnable> catResets = new ArrayList<>();
   private String buttonImg;
   private Runnable rowReset;
   private Boolean rowChanged;
   private static final String[] RESET_ICON = new String[]{
      "...####.#.", ".##....###", ".#....####", "#.........", "#.........", "#........#", "#........#", ".#......#.", ".##....##.", "...####..."
   };
   private boolean full;
   private int[] fsBtn;
   private int[] fsClose;
   private int[] fsToggle;
   private Runnable pvFlip;
   private Runnable curFlip;
   private static LogoRenderer vanillaLogo;
   private AbstractWidget pSkin;
   private final ZSkin.Look pLook = new ZSkin.Look();
   private float spinYaw;
   private boolean pSpinning;
   private double spinLastX;
   private int[] pBox;
   private static final Map<String, Screen> LIVE = new HashMap<>();
   private static final Map<String, Long> LIVE_AT = new HashMap<>();
   public static volatile boolean previewing;
   public static volatile int[] dollBox;
   public static volatile long captureCreateUntil;
   public static volatile Screen capturedCreate;
   private static boolean createAsked;
   private static int liveW;
   private static int liveH;
   private Method spMul;
   private Constructor<?> spMat;
   private boolean spFailed;
   private List<ZInfoHud.Box> infoBoxes = List.of();
   private float infoOx;
   private float infoOy;
   private float infoS = 1.0F;
   private int infoDrag = -1;
   private float infoGrabX;
   private float infoGrabY;
   private AbstractWidget fSkin;
   private static ZXboxPrompt xPrompt;
   private String sliderImg;
   private Runnable sliderReset;
   private static Object guiPipe;
   private static Method spriteColor;

   public ZOrevista(Screen parent) {
        super(L.t("Orevista"));
        this.parent = parent;
        ZPrefs.load();
    }

   public static void open(Screen parent) {
        net.minecraft.client.Minecraft.getInstance().gui.setScreen(new ZOrevista(parent));
    }

   @Override protected String title() { return L.t("OREVISTA SETTINGS"); }

   @Override
    protected void init() {
        super.init();
        ts = ZText.crisp(ts * 1.12f);   // a bit bigger than the other settings screens
        lh = 9 * ts;
        sp = Math.round(H * 0.032f);
        int panelW = Math.round(W * 0.25f);
        panelX1 = W - Math.round(W * 0.018f);
        panelX0 = panelX1 - panelW;
        cx1 = panelX0 - Math.round(W * 0.022f);
    }

   @Override
    protected void back() {
        commit();
        saveAll();
        minecraft.gui.setScreen(parent);
    }

   private void saveAll() {
        if (dirtyCfg) { ZPrefs.cfgSave(); dirtyCfg = false; }
        if (dirtyPrefs) { ZPrefs.save(); dirtyPrefs = false; }
    }

   // ---------- option helpers ----------

    private boolean cb(String f, boolean def) { return ZPrefs.cfgBool(f, def); }

   private Runnable cflip(String f, boolean def) { return () -> { ZPrefs.cfgSet(f, !ZPrefs.cfgBool(f, def)); ZPrefs.cfgSave(); }; }

   private Runnable pflip(Runnable r) { return () -> { r.run(); ZPrefs.save(); }; }

   private void drawItem(GuiGraphicsExtractor var1, String var2, float var3, float var4, float var5) {
      if (var2 != null && !(var4 < this.topH + 3) && !(var4 + var5 > this.H)) {
         var1.pose().pushMatrix();
         var1.pose().translate(var3, var4);
         var1.pose().scale(var5 / 16.0F, var5 / 16.0F);

         try {
            if (var2.equals("minecraft:chest")) {
               Identifier identifier = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/chest/normal.png");
               ZPlay.blitRegion(var1, identifier, 1.0F, 1.0F, 14, 14, 14, 5, 64, 64, 1.0F);
               ZPlay.blitRegion(var1, identifier, 1.0F, 6.0F, 14, 33, 14, 9, 64, 64, 1.0F);
               ZPlay.blitRegion(var1, identifier, 7.0F, 4.0F, 1, 1, 2, 4, 64, 64, 1.0F);
            } else {
               String s = TEX.get(var2);
               if (s != null) {
                  ZPlay.drawTexture(var1, Identifier.fromNamespaceAndPath("minecraft", "textures/" + s + ".png"), 0, 0, 16, 16);
               }
            }
         } catch (Throwable throwable) {
            if (!drawLogged) {
               drawLogged = true;
               System.out.println("[Orevista/Ajustes] draw item: " + throwable);
            }
         }

         var1.pose().popMatrix();
         KxFx.icon(var1, Objects.hashCode(var2), var3, var4, var5, var5);
      }
   }

   private static ZFriends.Tex pic(String name) {
        if (name == null) return null;
        Object o = PICS.get(name);
        if (o == null && !PICS.containsKey(name)) {
            try (var in = ZOrevista.class.getResourceAsStream("/assets/orevista/previews/" + name + ".png")) {
                java.awt.image.BufferedImage img = in == null ? null : javax.imageio.ImageIO.read(in);
                if (img != null) {
                    java.awt.image.BufferedImage argb = new java.awt.image.BufferedImage(img.getWidth(), img.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
                    argb.getGraphics().drawImage(img, 0, 0, null);
                    o = ZFriends.upload(argb, "preview_" + name);
                }
            } catch (Throwable t) { System.out.println("[Orevista/Ajustes] preview " + name + ": " + t); }
            PICS.put(name, o);
        }
        return (ZFriends.Tex) o;
    }

   private String catName(int t) {
        return switch (t) {
            case TITLE -> L.t("Title screen");
            case PAUSE -> L.t("Pause menu");
            case PLAY -> L.t("Play and worlds");
            case LOADING -> L.t("Loading and startup");
            case INVENTORY -> L.t("Inventory");
            case BLOCKS -> L.t("Tables and blocks");
            case HUD -> "HUD";
            case INFO -> L.t("On-Screen Information");
            case CHAT -> L.t("Chat");
            case DEATH -> L.t("Death and screenshots");
            case STYLE -> L.t("Style and other mods");
            case WARDROBE -> L.t("Dressing Room");
            case XBOX -> L.t("Xbox");
            case ABOUT -> L.t("About Orevista");
            default -> L.t("General");
        };
    }

   private String catDesc(int t) {
        return switch (t) {
            case TITLE -> L.t("The main screen when the game opens: the logo, the buttons, your character and the Marketplace button.");
            case PAUSE -> L.t("The menu you get when you press Esc in a world.");
            case PLAY -> L.t("The world list, creating a new world, servers and Realms.");
            case LOADING -> L.t("What you see while the game starts and while it joins or leaves a world.");
            case INVENTORY -> L.t("Your inventory (E), in survival and creative.");
            case BLOCKS -> L.t("The screen of every block you can open: chests, crafting table, furnaces, anvil, loom, brewing, smithing and enchanting, and armor stands.");
            case HUD -> L.t("What you see while playing: the hotbar, hearts and food.");
            case INFO -> L.t("Text in a corner of the screen: coordinates, FPS, days and direction.");
            case CHAT -> L.t("The chat window and how it opens.");
            case DEATH -> L.t("What happens when you die and when you take a screenshot.");
            case STYLE -> L.t("The look of Minecraft's settings, other mods' menus, resource packs and the Sodium and Iris screens.");
            case WARDROBE -> L.t("Emotes and capes. Other players only see them if they also use Orevista and the server has Orevista.");
            case XBOX -> L.t("Your Xbox account for friends, achievements and your gamertag.");
            case ABOUT -> L.t("Version, settings folder and reset everything.");
            default -> L.t("Orevista's basics. Changes are saved when you leave this screen.");
        };
    }

   private String catPic(int t) {
        return switch (t) {
            case INVENTORY -> ZPrefs.invMenu ? "inventory_bedrock" : null;
            case BLOCKS -> ZPrefs.tableMenu ? "table_bedrock" : "table_java";
            default -> null;
        };
    }

   @Override
    protected void left(GuiGraphicsExtractor g) {
        int y0 = topH + 3 + Math.round(H * 0.012f) - Math.round(leftScroll), y = y0;
        int catH = Math.round(H * 0.075f), headH = Math.round(H * 0.062f);
        int sx = Math.round(W * 0.012f), sw = leftW - 2 * sx, sh = Math.round(H * 0.075f);
        field(g, sx, y, sw, sh, search, false, L.t("Search settings…"));
        int is = Math.round(sh * 0.45f), ix = sx + sw - is - Math.round(W * 0.008f), iy = y + (sh - is) / 2;
        if (search.value.isEmpty()) ZFriends.drawSearchGlyph(g, ix, iy, is);
        else { ZFriends.drawCross(g, ix + is / 2, iy + is / 2, is); hit(ix - 4, y, sx + sw, y + sh, () -> { search.value = ""; scroll = 0; }); }
        y += sh + Math.round(H * 0.012f);
        filter = search.value.trim();
        if (!filter.equals(lastFilter)) { lastFilter = filter; scroll = 0; }
        y = header(g, y, headH, L.t("Orevista"));
        y = item(g, y, catH, GENERAL);
        y = header(g, y, headH, L.t("Screens"));
        y = item(g, y, catH, TITLE); y = item(g, y, catH, PAUSE); y = item(g, y, catH, PLAY); y = item(g, y, catH, LOADING);
        y = header(g, y, headH, L.t("In-Game"));
        y = item(g, y, catH, INVENTORY); y = item(g, y, catH, BLOCKS); y = item(g, y, catH, HUD); y = item(g, y, catH, INFO);
        y = item(g, y, catH, CHAT); y = item(g, y, catH, DEATH);
        y = header(g, y, headH, L.t("Style"));
        y = item(g, y, catH, STYLE);
        y = header(g, y, headH, L.t("Account"));
        y = item(g, y, catH, WARDROBE); if (XboxLive.enabled()) y = item(g, y, catH, XBOX);
        y = header(g, y, headH, L.t("Information"));
        y = item(g, y, catH, ABOUT);
        leftContentH = y - y0 + Math.round(H * 0.02f);
    }

   private int header(GuiGraphicsExtractor var1, int var2, int var3, String var4) {
      KxFx.fill(var1, 0, var2 + var3 - 2, this.leftW, var2 + var3, -14803426);
      this.fit(var1, var4, this.W * 0.019F, var2 + (var3 - 2) / 2.0F, this.leftW - this.W * 0.04F, this.ts, -5197648, false);
      return var2 + var3;
   }

   private void go(int t) {
        if (!search.value.isEmpty()) { search.value = ""; filter = ""; }
        if (tab != t) { tab = t; scroll = 0; confirmReset = false; }
    }

   private int item(GuiGraphicsExtractor var1, int var2, int var3, int var4) {
      boolean flag = this.tab == var4 && this.filter.isBlank();
      boolean flag1 = !flag && this.over(0, var2, this.leftScrollbarX(), var2 + var3);
      if (flag || flag1) {
         KxFx.fill(var1, 0, var2, this.leftW, var2 + var3, flag ? -12039862 : -12829378);
         if (flag) {
            KxFx.fill(var1, 0, var2, this.leftW, var2 + 2, -10855588);
            KxFx.fill(var1, 0, var2 + var3 - 2, this.leftW, var2 + var3, -10855588);
            KxFx.fill(var1, 0, var2, Math.max(3, Math.round(this.W * 0.004F)), var2 + var3, -12810969);
         }
      }

      float f = (float)(Math.max(1L, Math.round(var3 * 0.55F * ZText.guiScale() / 16.0)) * 16L / ZText.guiScale());
      float f1 = this.W * 0.019F;
      this.drawItem(var1, CAT_ITEM[var4], f1, var2 + var3 / 2.0F - f / 2.0F, f);
      float f2 = f1 + f + this.W * 0.012F;
      this.fit(var1, this.catName(var4), f2, var2 + var3 / 2.0F, this.leftScrollbarX() - f2 - this.W * 0.01F, this.ts, -1, false);
      this.hit(0, var2, this.leftScrollbarX(), var2 + var3, () -> this.go(var4));
      return var2 + var3;
   }

   // ---------- right column ----------

    @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        int pvKey = filter.isBlank() ? tab : -2;
        if (pvKey != pvTab) { pvTab = pvKey; pvTitle = null; }
        if (!filter.isBlank()) {
            shownCount = 0;
            y += Math.round(sp * 0.8f);
            y = heading(g, L.t("Results for \"") + filter + "\"", y);
            y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
            for (int t = GENERAL; t < ABOUT; t++) { curTab = t; curCat = catName(t); y = page(g, y, t); }
            curCat = null;
            if (shownCount == 0) { y += sp; y = desc(g, L.t("No settings match your search."), y, cx1 - cx0); }
            return y + sp;
        }
        curCat = null;
        return page(g, y, tab) + sp;
    }

   private int page(GuiGraphicsExtractor g, int y, int t) {
        if (t == ABOUT) return about(g, y);
        y = title(g, y, t);
        catResets.clear();
        y = pageBody(g, y, t);
        if (filter.isBlank() && !catResets.isEmpty()) y = resetAll(g, y, new java.util.ArrayList<>(catResets));
        return y;
    }

   private int resetAll(GuiGraphicsExtractor var1, int var2, List<Runnable> var3) {
      var2 += Math.round(this.sp * 1.2F);
      String s = L.t("Reset All");
      float f = this.ts * 0.9F;
      float f1 = this.ts * 0.85F;
      int i = Math.round(this.lh * 1.6F);
      int j = Math.round(this.font().width(s) * ZText.crisp(f) + i + this.W * 0.022F);
      int k = this.cx1 - j;
      List list = this.wrap(L.t("You changed options in this category"), k - this.cx0 - this.W * 0.02F, f1);
      int l = Math.round(this.lh * 1.15F);
      int i1 = Math.max(i, list.size() * l);

      for (int j1 = 0; j1 < list.size(); j1++) {
         this.text(var1, (String)list.get(j1), this.cx0, var2 + i1 / 2.0F - list.size() * l / 2.0F + l * (j1 + 0.5F), f1, -6645094, false);
      }

      int i3 = var2 + (i1 - i) / 2;
      boolean flag = this.over(k, i3, this.cx1, i3 + i);
      KxFx.fill(var1, k, i3, this.cx1, i3 + i, flag ? -10724001 : -12960964);
      KxFx.fill(var1, k, i3 + i - Math.max(1, i / 12), this.cx1, i3 + i, -14408410);
      int k1 = RESET_ICON.length;
      int l1 = Math.max(1, Math.round(i * 0.55F / k1));
      int i2 = k + Math.round(this.W * 0.008F);
      int j2 = i3 + (i - l1 * k1) / 2;

      for (int k2 = 0; k2 < k1; k2++) {
         for (int l2 = 0; l2 < RESET_ICON[k2].length(); l2++) {
            if (RESET_ICON[k2].charAt(l2) == '#') {
               KxFx.fill(var1, i2 + l2 * l1, j2 + k2 * l1, i2 + (l2 + 1) * l1, j2 + (k2 + 1) * l1, -30080);
            }
         }
      }

      this.text(var1, s, i2 + l1 * k1 + this.W * 0.007F, i3 + i / 2.0F, f, -1, false);
      this.hit(k, i3, this.cx1, i3 + i, () -> {
         for (Runnable runnable : var3) {
            try {
               runnable.run();
            } catch (Throwable throwable) {
            }
         }

         ZPrefs.save();
         if (this.dirtyCfg) {
            ZPrefs.cfgSave();
         }

         LIVE.clear();
      });
      return var2 + i1 + this.sp;
   }

   private int pageBody(GuiGraphicsExtractor g, int y, int t) {
        return switch (t) {
            case TITLE -> pTitle(g, y);
            case PAUSE -> pPause(g, y);
            case PLAY -> pPlay(g, y);
            case LOADING -> pLoading(g, y);
            case INVENTORY -> pInventory(g, y);
            case BLOCKS -> pBlocks(g, y);
            case HUD -> hud(g, y);
            case INFO -> info(g, y);
            case CHAT -> pChat(g, y);
            case DEATH -> pDeath(g, y);
            case STYLE -> pStyle(g, y);
            case WARDROBE -> wardrobe(g, y);
            case XBOX -> pXbox(g, y);
            default -> general(g, y);
        };
    }

   /** The page's big title: its icon, name and what it is about. */
    private int title(GuiGraphicsExtractor g, int y, int t) {
        if (!filter.isBlank()) return y;
        y += Math.round(sp * 0.8f);
        float isz = (float) (Math.max(1, Math.round(lh * 2.4f * ZText.guiScale() / 16f)) * 16 / ZText.guiScale());
        drawItem(g, CAT_ITEM[t], cx0, y, isz);
        int keep = cx0;
        cx0 = Math.round(cx0 + isz + W * 0.014f);
        ZText.fit(g, font(), catName(t), cx0, y + lh * 0.7f, cx1 - cx0, ts * 1.45f, 0xFFFFFFFF, false, true);
        int yy = y + Math.round(lh * 1.7f);
        yy = desc(g, catDesc(t), yy, cx1 - cx0);
        cx0 = keep;
        y = Math.max(yy, Math.round(y + isz)) + Math.round(sp * 0.4f);
        sep(g, y);
        return y + sepH;
    }

   private int section(GuiGraphicsExtractor g, int y, String head) {
        if (!filter.isBlank()) return y;
        y += Math.round(sp * 1.1f);
        y = heading(g, head, y);
        y += Math.round(sp * 0.3f);
        sep(g, y);
        return y + sepH;
    }

   private void track(GuiGraphicsExtractor var1, int var2, int var3, String var4, String var5, String var6, String var7, int var8) {
      Runnable runnable = this.curFlip;
      this.curFlip = null;
      if (!this.full) {
         if (this.over(this.rightX, var2, this.cx1 + Math.round(this.W * 0.01F), var3) && this.mx < this.panelX0) {
            KxFx.fill(var1, this.rightX, var2, this.cx1 + Math.round(this.W * 0.01F), var3, 419430399);
            this.pvTitle = var6;
            this.pvDesc = var7;
            this.pvIcon = var4;
            this.pvImage = var5;
            this.pvState = var8;
            this.pvFlip = runnable;
         }
      }
   }

   /** "In: <category>" under a search result; clicking it opens that category. */
    private int crumb(GuiGraphicsExtractor g, int y) {
        if (curCat == null) return y;
        String s = L.t("In: ") + curCat;
        text(g, s, cx0, y + lh / 2f, ts * 0.9f, 0xFF7FBF5F, false);
        final int t = curTab;
        hit(cx0, y, Math.round(cx0 + font().width(s) * ZText.crisp(ts * 0.9f)), y + Math.round(lh), () -> go(t));
        return y + Math.round(lh * 1.3f);
    }

   /** The next row only works when cond is false; otherwise it is shown greyed out with why. */
    private void need(boolean cond, String why) { needs = cond ? why : null; }

   /** One on/off option: its item icon, name and description, and Bedrock's switch on the right. */
    private int row(GuiGraphicsExtractor g, int y, String icon, String image, String t, String d, boolean on, Runnable flip) {
        return row(g, y, icon, image, t, d, on, flip, null);
    }

   private int row(GuiGraphicsExtractor g, int y, String icon, String image, String t, String d, boolean on, Runnable flip, Boolean def) {
        String why = needs; needs = null;
        Runnable rst = rowReset != null ? rowReset : flip; Boolean ch = rowChanged; rowReset = null; rowChanged = null;
        if (!shown(t, d)) return y;
        boolean off = why != null;
        int th = Math.round(H * 0.055f), tw = Math.round((th + 2) * 30f / 16f) - 2;   // the switch keeps its 30 x 16 shape (ZToggle)
        // "Reset": a small round-arrow button beside the switch, only while the option differs from how it comes
        boolean showR = def != null && flip != null && !off && (ch != null ? ch : on != def);
        int rs = showR ? Math.round(th * 0.78f) : 0, rg = showR ? Math.round(W * 0.007f) : 0;
        int top = y;
        y += sp;
        int keep = cx0;
        float isz = (float) (Math.max(1, Math.round(lh * 1.9f * ZText.guiScale() / 16f)) * 16 / ZText.guiScale());
        float iy = y + lh * 0.1f;
        cx0 = Math.round(cx0 + isz + W * 0.014f);
        float room = cx1 - cx0 - tw - rs - rg - W * 0.03f;   // the text never runs under the switch
        int tyTop = y;
        y = crumb(g, y);
        y = label(g, t, y, off ? 0xFFB0B0B0 : 0xFFFFFFFF, room);
        y += Math.round(lh * 0.45f);
        y = desc(g, d, y, room);
        if (off) {   // why it does nothing right now, in Bedrock's yellow
            y += Math.round(lh * 0.2f);
            for (String l : wrap(why, room, ts)) { text(g, l, cx0, y + lh / 2f, ts, 0xFFFFD24A, false); y += Math.round(lh * 1.45f); }
        }
        cx0 = keep;
        drawItem(g, icon, cx0, iy, isz);
        y = Math.max(y, Math.round(iy + isz));
        int ty = tyTop + (y - tyTop) / 2 - th / 2;
        toggle(g, cx1 - tw, ty, tw, th, on, off, false);
        if (showR) catResets.add(rst);
        y += Math.round(sp * 0.45f);
        curFlip = flip != null && !off ? flip : null;
        track(g, top + sepH, y, icon, image, t, off ? d + "\n\n" + why : d, off ? 2 : on ? 1 : 0);
        if (flip != null && !off) hit(rightX, top + sepH, cx1 + Math.round(W * 0.01f), y, flip);   // the whole row flips it
        if (showR) resetIcon(g, cx1 - tw - rg - rs, ty + (th - rs) / 2, rs, rst);
        sep(g, y);
        return y + sepH;
    }

   private void resetIcon(GuiGraphicsExtractor var1, int var2, int var3, int var4, Runnable var5) {
      boolean flag = this.over(var2, var3, var2 + var4, var3 + var4);
      KxFx.fill(var1, var2, var3, var2 + var4, var3 + var4, flag ? -10724001 : -12960964);
      KxFx.fill(var1, var2, var3 + var4 - Math.max(1, var4 / 12), var2 + var4, var3 + var4, -14408410);
      int i = RESET_ICON.length;
      int j = Math.max(1, Math.round(var4 * 0.62F / i));
      int k = var2 + (var4 - j * i) / 2;
      int l = var3 + (var4 - j * i) / 2 - Math.max(1, var4 / 24);

      for (int i1 = 0; i1 < i; i1++) {
         for (int j1 = 0; j1 < RESET_ICON[i1].length(); j1++) {
            if (RESET_ICON[i1].charAt(j1) == '#') {
               KxFx.fill(var1, k + j1 * j, l + i1 * j, k + (j1 + 1) * j, l + (i1 + 1) * j, flag ? -1 : -2039584);
            }
         }
      }

      this.hit(var2, var3, var2 + var4, var3 + var4, () -> {
         var5.run();
         LIVE.clear();
      });
      if (flag) {
         String s = L.t("Reset");
         float f1 = this.ts * 0.8F;
         float f = this.font().width(s) * ZText.crisp(f1) + this.W * 0.012F;
         int k1 = Math.round(var2 + var4 / 2.0F - f / 2.0F);
         int l1 = var3 - Math.round(this.lh * 1.5F);
         KxFx.fill(var1, k1, l1, Math.round(k1 + f), l1 + Math.round(this.lh * 1.25F), -267316975);
         this.text(var1, s, k1 + this.W * 0.006F, l1 + this.lh * 0.62F, f1, -1, false);
      }
   }

   private int sw(GuiGraphicsExtractor g, int y, String icon, String image, String t, String d, boolean on, Runnable flip) {
        return row(g, y, icon, image, t, d, on, pflip(flip));
    }

   private int sw(GuiGraphicsExtractor g, int y, String icon, String image, String t, String d, boolean on, Runnable flip, Boolean def) {
        return row(g, y, icon, image, t, d, on, pflip(flip), def);
    }

   private int sliderRow(GuiGraphicsExtractor var1, int var2, String var3, String var4, String var5, double var6, int var8, DoubleConsumer var9) {
      if (!this.shown(var3, var4)) {
         return var2;
      } else {
         var2 += this.sp;
         var2 = this.crumb(var1, var2);
         float f = this.font().width(var5) * ZText.crisp(this.ts);
         Runnable runnable = this.sliderReset;
         this.sliderReset = null;
         int i = Math.round(this.lh * 1.35F);
         int j = Math.round(this.cx1 - f - this.W * 0.01F) - i;
         int k = Math.round(var2 + this.lh / 2.0F - i / 2.0F);
         int j2 = this.label(var1, var3, var2, -1, (runnable == null ? this.cx1 - f : j) - this.cx0 - this.W * 0.02F);
         this.text(var1, var5, this.cx1 - f, var2 + this.lh / 2.0F, this.ts, -1, false);
         if (var4 != null) {
            var2 = j2 + Math.round(this.lh * 0.45F);
            j2 = this.desc(var1, var4, var2, this.cx1 - this.cx0 - this.W * 0.04F);
         }

         var2 = j2 + Math.round(this.sp * 0.45F);
         int l = Math.round(this.H * 0.06F);
         this.slider(var1, this.cx0, var2, this.cx1 - this.cx0, l, var6, var9);
         if (var8 > 1 && var8 <= 40) {
            int i1 = Math.max(4, l / 4);
            int j1 = var2 + l / 2 - i1 / 2;
            int k1 = l;

            for (int l1 = 1; l1 < var8; l1++) {
               int i2 = this.cx0 + k1 / 2 + Math.round((float)((this.cx1 - this.cx0 - k1) * l1) / var8);
               KxFx.fill(var1, i2 - 1, j1, i2 + 1, j1 + i1, -14803426);
            }
         }

         int k2 = var2 + l + this.sp;
         String s = this.sliderImg;
         this.sliderImg = null;
         this.track(var1, var2 + this.sepH, k2, null, s, var3, var4 + " (" + var5 + ")", -1);
         if (runnable != null) {
            this.resetIcon(var1, j, k, i, runnable);
         }

         this.sep(var1, k2);
         return k2 + this.sepH;
      }
   }

   /** Integer slider bound to a BpConfig field. */
    private int intRow(GuiGraphicsExtractor g, int y, String t, String d, String f, int def, int min, int max, String unit, boolean disabled) {
        int v = Math.max(min, Math.min(max, ZPrefs.cfgInt(f, def)));
        if (disabled) {
            if (!shown(t, d)) return y;
            y += sp;
            y = label(g, t, y, 0xFFB0B0B0, cx1 - cx0);
            y += Math.round(lh * 0.45f);
            y = desc(g, d + L.t(" (turn on the option above)"), y, cx1 - cx0);
            y += Math.round(sp * 0.4f); sep(g, y);
            return y + sepH;
        }
        int steps = max - min;
        sliderReset = v != def ? () -> { ZPrefs.cfgSet(f, def); dirtyCfg = true; } : null;
        if (sliderReset != null) catResets.add(sliderReset);
        return sliderRow(g, y, t, d, v + unit, (v - min) / (double) (max - min), steps, fr -> {
            int nv = (int) Math.round(min + fr * (max - min));
            if (nv != ZPrefs.cfgInt(f, def)) { ZPrefs.cfgSet(f, nv); dirtyCfg = true; }
        });
    }

   private int buttonRow(GuiGraphicsExtractor g, int y, String icon, String t, String d, String button, int style, Runnable r) {
        if (!shown(t, d)) return y;
        int bw = Math.round(W * 0.12f), bh = Math.round(H * 0.075f);
        int top = y;
        y += sp;
        int keep = cx0;
        float isz = (float) (Math.max(1, Math.round(lh * 1.9f * ZText.guiScale() / 16f)) * 16 / ZText.guiScale());
        float iy = y + lh * 0.1f;
        if (icon != null) cx0 = Math.round(cx0 + isz + W * 0.014f);
        int lt = y;
        y = crumb(g, y);
        y = label(g, t, y, 0xFFFFFFFF, cx1 - cx0 - bw - W * 0.03f);
        y += Math.round(lh * 0.45f);
        y = desc(g, d, y, cx1 - cx0 - bw - W * 0.03f);
        cx0 = keep;
        if (icon != null) { drawItem(g, icon, cx0, iy, isz); y = Math.max(y, Math.round(iy + isz)); }
        int by = lt + (y - lt) / 2 - bh / 2;
        button(g, cx1 - bw, by, bw, bh, button, style, r);
        y = Math.max(y, by + bh);
        y += Math.round(sp * 0.45f);
        String bimg = buttonImg; buttonImg = null;
        track(g, top + sepH, y, icon, bimg, t, d, -1);
        sep(g, y);
        return y + sepH;
    }

   @Override
   protected void overlay(GuiGraphicsExtractor var1) {
      int i = this.topH + 3;
      int j = this.panelX0;
      int k = this.panelX1;
      int l = k - j;
      if (l >= 40) {
         KxFx.fill(var1, j - Math.round(this.W * 0.011F), i, this.W, this.H, -12039862);
         int i1 = Math.round(this.W * 0.009F);
         int j1 = i + Math.round(this.sp * 0.8F);
         boolean flag = this.pvTitle != null;
         String s = flag ? this.pvTitle : (this.filter.isBlank() ? this.catName(this.tab) : L.t("Search"));
         String s1 = flag
            ? this.pvDesc
            : (
               this.filter.isBlank()
                  ? this.catDesc(this.tab)
                  : L.t("Hover a result to see what it does. Click \"In: ...\" to go to its category.")
            );
         String s2 = flag
            ? (this.pvImage == null ? null : (this.pvImage.startsWith("live:") ? this.pvImage : this.pvImage + (this.pvState == 0 ? "_java" : "_bedrock")))
            : (this.filter.isBlank() ? this.catPic(this.tab) : null);
         String s3 = flag ? this.pvIcon : (this.filter.isBlank() ? CAT_ITEM[this.tab] : "minecraft:spyglass");
         int k1 = Math.round(l * 9 / 16.0F);
         this.picture(var1, s2, s3, j, j1, l, k1, i1);
         if (s2 != null) {
            int l1 = Math.round(this.lh * 1.7F);
            int i2 = k - l1 - 4;
            int j2 = j1 + 4;
            this.fsBtn = new int[]{i2, j2, i2 + l1, j2 + l1};
            boolean flag1 = !this.full && this.mx >= i2 && this.mx < i2 + l1 && this.my >= j2 && this.my < j2 + l1;
            KxFx.fill(var1, i2, j2, i2 + l1, j2 + l1, flag1 ? -536870912 : -1610612736);
            this.fsIcon(var1, i2, j2, l1, false);
         } else {
            this.fsBtn = null;
         }

         j1 += k1 + Math.round(this.sp * 0.7F);
         int l2 = this.cx0;
         int i3 = this.cx1;
         this.cx0 = j;
         this.cx1 = k;

         for (String s6 : this.wrap(s, l, this.ts * 1.2F)) {
            ZText.fit(var1, this.font(), s6, j, j1 + this.lh * 0.6F, l, this.ts * 1.2F, -1, false, true);
            j1 += Math.round(this.lh * 1.45F);
         }

         if (flag && this.pvState >= 0) {
            String s5 = this.pvState == 2 ? L.t("NOT AVAILABLE NOW") : (this.pvState == 1 ? L.t("ON") : L.t("OFF"));
            float f = this.font().width(s5) * ZText.crisp(this.ts * 0.85F) + 2 * i1;
            int k2 = Math.round(this.lh * 1.4F);
            KxFx.fill(var1, j, j1, Math.round(j + f), j1 + k2, this.pvState == 1 ? -12810969 : (this.pvState == 2 ? -7706082 : -10987430));
            this.text(var1, s5, j + i1, j1 + k2 / 2.0F, this.ts * 0.85F, -1, false);
            j1 += k2 + Math.round(this.sp * 0.5F);
         } else {
            j1 += Math.round(this.sp * 0.2F);
         }

         if (s1 != null) {
            for (String s4 : s1.split("\n")) {
               if (s4.isEmpty()) {
                  j1 += Math.round(this.lh * 0.6F);
               } else {
                  j1 = this.desc(var1, s4, j1, l);
               }
            }
         }

         if (!flag && this.filter.isBlank()) {
            j1 += Math.round(this.sp * 0.4F);
            this.desc(var1, L.t("Hover an option to see what it does."), j1, l);
         }

         if (flag && this.pvImage != null && this.pvImage.startsWith("live:info:")) {
            j1 += Math.round(this.sp * 0.4F);

            for (String s7 : this.wrap(L.t("Try it: drag each text in the picture and put it wherever you like. That's how it will look in the game."), l, this.ts)) {
               this.text(var1, s7, j, j1 + this.lh / 2.0F, this.ts, -11702, false);
               j1 += Math.round(this.lh * 1.45F);
            }
         }

         if (flag && "live:title:titleSpin".equals(this.pvImage) && this.pvState == 1) {
            j1 += Math.round(this.sp * 0.4F);

            for (String s8 : this.wrap(L.t("Try it: hold the right button on the character in the picture and move the mouse."), l, this.ts)) {
               this.text(var1, s8, j, j1 + this.lh / 2.0F, this.ts, -11702, false);
               j1 += Math.round(this.lh * 1.45F);
            }
         }

         this.cx0 = l2;
         this.cx1 = i3;
         if (this.full) {
            this.fullScreen(var1);
         }
      }
   }

   private void picture(GuiGraphicsExtractor var1, String var2, String var3, int var4, int var5, int var6, int var7, int var8) {
      int i = var4 + var6;
      KxFx.fill(var1, var4 - 1, var5 - 1, i + 1, var5 + var7 + 1, -14803426);
      KxFx.fill(var1, var4, var5, i, var5 + var7, -13553101);
      long j = System.currentTimeMillis();
      ZFriends.Tex zfriends$tex = var2 != null && var2.startsWith("live:") ? null : pic(var2);
      var1.enableScissor(var4, var5, i, var5 + var7);
      boolean flag = var2 != null && var2.startsWith("live:") && this.live(var1, var2.substring(5), this.pvState != 0, var4, var5, var6, var7, j);
      if (!flag) {
         if (zfriends$tex != null) {
            double d0 = j % 12000L / 12000.0 * Math.PI * 2.0;
            float f = 1.06F + 0.05F * (float)Math.sin(d0);
            float f1 = var6 * f;
            float f2 = var7 * f;
            float f3 = (var6 - f1) / 2.0F + (float)Math.cos(d0) * (f1 - var6) / 2.0F * 0.8F;
            float f4 = (var7 - f2) / 2.0F;
            var1.pose().pushMatrix();
            var1.pose().translate(var4 + f3, var5 + f4);
            var1.pose().scale(f1 / zfriends$tex.w(), f2 / zfriends$tex.h());
            ZPlay.drawTexture(var1, zfriends$tex.id(), 0, 0, zfriends$tex.w(), zfriends$tex.h());
            var1.pose().popMatrix();
         } else if (var3 != null) {
            KxFx.fill(var1, var4, var5, i, var5 + var7, -12960964);

            for (int l = 0; l < 6; l++) {
               int k = 16 - l * 2;
               int i1 = Math.round(var7 * (0.2F + l * 0.07F));
               KxFx.fill(var1, var4 + var6 / 2 - i1, var5 + var7 / 2 - i1, var4 + var6 / 2 + i1, var5 + var7 / 2 + i1, k << 24 | 16777215);
            }

            float f5 = (float)(Math.max(1L, Math.round(var7 * 0.42F * ZText.guiScale() / 16.0)) * 16L / ZText.guiScale());
            float f6 = (float)Math.sin(j / 700.0) * var7 * 0.04F;
            KxFx.fill(
               var1,
               Math.round(var4 + var6 / 2.0F - f5 * 0.35F),
               Math.round(var5 + var7 * 0.5F + f5 * 0.55F),
               Math.round(var4 + var6 / 2.0F + f5 * 0.35F),
               Math.round(var5 + var7 * 0.5F + f5 * 0.6F),
               1073741824
            );
            this.drawItem(var1, var3, var4 + var6 / 2.0F - f5 / 2.0F, var5 + var7 / 2.0F - f5 / 2.0F + f6, f5);
         }
      }

      var1.disableScissor();
      if (zfriends$tex != null || flag) {
         String s = !var2.endsWith("_java") && (!flag || this.pvState != 0) ? L.t("How it looks with Orevista (Bedrock)") : L.t("How it looks off (Java)");
         float f7 = this.ts * 0.85F;
         float f8 = this.font().width(s) * ZText.crisp(f7);
         if (f8 > var6 - 2 * var8) {
            f7 *= (var6 - 2 * var8) / f8;
            f8 = this.font().width(s) * ZText.crisp(f7);
         }

         float f9 = f8 + 2 * var8;
         KxFx.fill(var1, var4, var5 + var7 - Math.round(this.lh * 1.4F), Math.round(var4 + f9), var5 + var7, -1073741824);
         this.text(var1, s, var4 + var8, var5 + var7 - this.lh * 0.7F, f7, -1, false);
      }
   }

   private void fsIcon(GuiGraphicsExtractor var1, int var2, int var3, int var4, boolean var5) {
      int i = Math.max(2, var4 / 5);
      int j = Math.max(2, var4 / 4);
      int k = Math.max(1, var4 / 12);
      byte b0 = -1;
      int l = var2 + i;
      int i1 = var3 + i;
      int j1 = var2 + var4 - i;
      int k1 = var3 + var4 - i;
      if (!var5) {
         KxFx.fill(var1, l, i1, l + j, i1 + k, b0);
         KxFx.fill(var1, l, i1, l + k, i1 + j, b0);
         KxFx.fill(var1, j1 - j, i1, j1, i1 + k, b0);
         KxFx.fill(var1, j1 - k, i1, j1, i1 + j, b0);
         KxFx.fill(var1, l, k1 - k, l + j, k1, b0);
         KxFx.fill(var1, l, k1 - j, l + k, k1, b0);
         KxFx.fill(var1, j1 - j, k1 - k, j1, k1, b0);
         KxFx.fill(var1, j1 - k, k1 - j, j1, k1, b0);
      } else {
         for (int l1 = 0; l1 < j1 - l; l1++) {
            KxFx.fill(var1, l + l1, i1 + l1, l + l1 + k + 1, i1 + l1 + k + 1, b0);
            KxFx.fill(var1, j1 - l1 - k - 1, i1 + l1, j1 - l1, i1 + l1 + k + 1, b0);
         }
      }
   }

   private void fullScreen(GuiGraphicsExtractor var1) {
      KxFx.fill(var1, 0, 0, this.W, this.H, -233499370);
      String s = this.pvImage == null ? null : (this.pvImage.startsWith("live:") ? this.pvImage : this.pvImage + (this.pvState == 0 ? "_java" : "_bedrock"));
      if (s != null && this.pvTitle != null) {
         int i = Math.round(Math.min(this.W, this.H) * 0.035F);
         int j = Math.round(this.lh * 3.2F);
         int k = this.W - 2 * i;
         int l = this.H - 3 * i - j;
         int i1 = Math.min(k, Math.round(l * 16 / 9.0F));
         int j1 = Math.round(i1 * 9 / 16.0F);
         int k1 = (this.W - i1) / 2;
         KxFx.fill(var1, k1 - 1, i - 1, k1 + i1 + 1, i + j1 + 1, -12961222);
         KxFx.fill(var1, k1, i, k1 + i1, i + j1, -13553101);
         this.picture(var1, s, this.pvIcon, k1, i, i1, j1, Math.round(this.W * 0.009F));
         int l1 = Math.round(this.lh * 1.9F);
         int i2 = k1 + i1 - l1 - 6;
         int j2 = i + 6;
         this.fsClose = new int[]{i2, j2, i2 + l1, j2 + l1};
         boolean flag = this.mx >= i2 && this.mx < i2 + l1 && this.my >= j2 && this.my < j2 + l1;
         KxFx.fill(var1, i2, j2, i2 + l1, j2 + l1, flag ? -536870912 : -1610612736);
         this.fsIcon(var1, i2, j2, l1, true);
         int k2 = i + j1 + i;
         float f = this.ts * 1.3F;
         String s1 = this.pvTitle;
         int l2 = Math.round(this.W * 0.075F);
         int i3 = Math.round(this.H * 0.066F);
         float f1 = i1 - l2 - this.W * 0.04F;
         ZText.fit(var1, this.font(), s1, k1, k2 + this.lh * 0.7F, f1, f, -1, false, true);
         if (this.pvState >= 0) {
            String s2 = this.pvState == 2 ? L.t("NOT AVAILABLE NOW") : (this.pvState == 1 ? L.t("ON") : L.t("OFF"));
            int j3 = Math.round(this.W * 0.009F);
            int k3 = Math.round(this.lh * 1.4F);
            int l3 = k2 + Math.round(this.lh * 1.6F);
            float f2 = this.font().width(s2) * ZText.crisp(this.ts * 0.85F) + 2 * j3;
            KxFx.fill(var1, k1, l3, Math.round(k1 + f2), l3 + k3, this.pvState == 1 ? -12810969 : (this.pvState == 2 ? -7706082 : -10987430));
            this.text(var1, s2, k1 + j3, l3 + k3 / 2.0F, this.ts * 0.85F, -1, false);
            this.text(var1, L.t("Esc or E to leave"), k1 + f2 + this.W * 0.012F, l3 + k3 / 2.0F, this.ts * 0.85F, -6250336, false);
         }

         boolean flag1 = this.pvFlip != null && (this.pvState == 0 || this.pvState == 1);
         if (flag1) {
            int i4 = k1 + i1 - l2;
            int j4 = k2 + Math.max(0, (j - i3) / 2);
            this.toggle(var1, i4, j4, l2, i3, this.pvState == 1, false, false);
            this.fsToggle = new int[]{i4, j4, i4 + l2, j4 + i3};
         } else {
            this.fsToggle = null;
         }
      } else {
         this.full = false;
      }
   }

   private void previewPlayer(GuiGraphicsExtractor g, float ox, float oy, float s) { previewPlayer(g, ox, oy, s, ZTitle.previewSkinBox(), 1f); }

   /** b: the player's box (x, y, w, h) on the real-size screen; size: how much of that box the player fills. */
    private void previewPlayer(GuiGraphicsExtractor g, float ox, float oy, float s, int[] b, float size) {
        if (b == null) return;
        if (size != 1f) { int nw = Math.round(b[2] * size), nh = Math.round(b[3] * size); b = new int[] { b[0] + (b[2] - nw) / 2, b[1] + (b[3] - nh) / 2, nw, nh }; }
        int sw = Math.max(8, Math.round(b[2] * s)), sh = Math.max(8, Math.round(b[3] * s));
        if (pSkin == null || pSkin.getWidth() != sw || pSkin.getHeight() != sh) pSkin = ZSkin.create(minecraft, sw, sh);
        if (pSkin == null) return;
        int x = Math.round(ox + b[0] * s), y = Math.round(oy + b[1] * s);
        pSkin.setX(x); pSkin.setY(y);
        pBox = new int[] { x, y, x + sw, y + sh };
        if (!ZPrefs.titleSpin) spinYaw = 0;
        ZSkin.setRotation(pSkin, -5f, (ZPrefs.playerLean ? -ZSkin.LEAN : 0f) + spinYaw);
        if (ZPrefs.titleHeadFollow) {
            float hx = x + sw / 2f, hy = y + sh * 0.15f;
            float body = ZSkin.wrap(ZSkin.rotationY(pSkin)), c = (float) Math.cos(Math.toRadians(body));
            float[] hl = pLook.follow(hx, hy, mx, my, H, 0f);
            ZSkin.headLook(pSkin, Math.max(-ZSkin.Look.MAX_YAW, Math.min(ZSkin.Look.MAX_YAW, hl[0] * c + body * 0.6f * Math.max(0f, c))), hl[1]);
        } else ZSkin.headLook(pSkin, 0f, 0f);
        try {
            for (java.lang.reflect.Method m : pSkin.getClass().getMethods())
                if (m.getName().equals("extractRenderState") && m.getParameterCount() == 4) { m.invoke(pSkin, g, mx, my, 0f); break; }
        } catch (Throwable t) { System.out.println("[Orevista/Ajustes] preview player " + t); }
    }

   /** Whether the preview shows "turn with the right button" switched on. */
    private boolean spinShown() {
        if (pvTitle != null && pvImage != null && pvImage.equals("live:title:titleSpin")) return pvState == 1;
        return ZPrefs.titleSpin;
    }

   @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean dbl) {
        if (!ZInventory.rightButton(e) && !(full && fsClose != null && e.x() >= fsClose[0] && e.x() < fsClose[2] && e.y() >= fsClose[1] && e.y() < fsClose[3])
                && !(!full && fsBtn != null && e.x() >= fsBtn[0] && e.x() < fsBtn[2] && e.y() >= fsBtn[1] && e.y() < fsBtn[3])
                && infoPress(e.x(), e.y())) return true;
        if (full) {
            if (fsClose != null && e.x() >= fsClose[0] && e.x() < fsClose[2] && e.y() >= fsClose[1] && e.y() < fsClose[3]) { full = false; return true; }
            if (fsToggle != null && pvFlip != null && e.x() >= fsToggle[0] && e.x() < fsToggle[2] && e.y() >= fsToggle[1] && e.y() < fsToggle[3]) {
                pvFlip.run();
                if (pvState == 0 || pvState == 1) pvState = 1 - pvState;
                ZSound.click();
                return true;
            }
            if (pBox != null && ZInventory.rightButton(e) && e.x() >= pBox[0] && e.x() < pBox[2] && e.y() >= pBox[1] && e.y() < pBox[3] && spinShown()) { pSpinning = true; spinLastX = e.x(); }
            return true;   // nothing under the full screen picture
        }
        if (fsBtn != null && !ZInventory.rightButton(e) && e.x() >= fsBtn[0] && e.x() < fsBtn[2] && e.y() >= fsBtn[1] && e.y() < fsBtn[3]) { full = true; ZSound.click(); return true; }
        if (pBox != null && ZInventory.rightButton(e) && e.x() >= pBox[0] && e.x() < pBox[2] && e.y() >= pBox[1] && e.y() < pBox[3]) {
            if (spinShown()) { pSpinning = true; spinLastX = e.x(); }
            return true;
        }
        return super.mouseClicked(e, dbl);
    }

   @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if (full && (e.key() == ZKeys.ESC || e.key() == ZKeys.E)) { full = false; return true; }   // Esc or E leaves full screen
        return super.keyPressed(e);
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (full) return true;
        return super.mouseScrolled(x, y, h, v);
    }

   @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e, double dx, double dy) {
        if (infoDrag >= 0) { infoMove(e.x(), e.y()); return true; }
        if (pSpinning) { spinYaw += (float) (e.x() - spinLastX) * 2.5f; spinLastX = e.x(); return true; }
        return super.mouseDragged(e, dx, dy);
    }

   @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e) {
        pSpinning = false;
        if (infoDrag >= 0) { infoDrag = -1; ZInfoHud.save(); return true; }
        return super.mouseReleased(e);
    }

   private static net.minecraft.client.gui.screens.Screen javaScreen(String cls, Object... args) throws Exception {
        for (java.lang.reflect.Constructor<?> c : Class.forName(cls).getConstructors()) {
            if (c.getParameterCount() != args.length) continue;
            Class<?>[] p = c.getParameterTypes();
            boolean ok = true;
            for (int i = 0; i < p.length && ok; i++)
                ok = args[i] == null ? !p[i].isPrimitive() : p[i] == boolean.class ? args[i] instanceof Boolean : p[i] == int.class ? args[i] instanceof Integer : p[i].isInstance(args[i]);
            if (ok) return (net.minecraft.client.gui.screens.Screen) c.newInstance(args);
        }
        return null;
    }

   /** A screen for the preview: "kind" with Orevista's version (on) or Java's/the other one (off). Null if it has none. */
    private net.minecraft.client.gui.screens.Screen makeScreen(String kind, boolean on) throws Exception {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        switch (kind) {
            case "settings":
                if (on) return new ZSettings(null);
                return javaScreen("net.minecraft.client.gui.screens.options.OptionsScreen", null, mc.getClass().getField("options").get(mc));
            case "play": {
                net.minecraft.client.gui.screens.Screen v = javaScreen("net.minecraft.client.gui.screens.worldselection.SelectWorldScreen", (Object) null);
                return on ? new ZPlay(null, v) : v;
            }
            case "servers": {
                net.minecraft.client.gui.screens.Screen v = javaScreen("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen", (Object) null);
                return on ? new ZServers(null, v) : v;
            }
            case "market":   // what the Marketplace button opens
                if (on) return ZStore.available() ? new ZStore(null) : null;
                return new ZWardrobe(null);
            case "store":   // Orevista's Marketplace, or Hotwire's own store screen
                if (on) return ZStore.available() ? new ZStore(null) : null;
                try {
                    ZStore.captureHotwire = true; ZStore.capturedHotwire = null;
                    Class<?> api = Class.forName("dev.moon.hotwire.api.HotwireApi");
                    Object hw = api.getMethod("getInstance").invoke(null);
                    if (hw != null) api.getMethod("openScreen").invoke(hw);
                    return ZStore.capturedHotwire;
                } finally { ZStore.captureHotwire = false; }
            case "pause": case "pausefade": {   // the pause menu: Orevista's (always, for its fade) or Java's
                net.minecraft.client.gui.screens.Screen v = javaScreen("net.minecraft.client.gui.screens.PauseScreen", true);
                // Java's pause menu needs a world: outside one, the same buttons drawn by ZJavaPausePreview
                if (!on && kind.equals("pause")) return mc.player != null ? v : new ZJavaPausePreview();
                ZPause z = new ZPause((net.minecraft.client.gui.screens.PauseScreen) v);
                z.preview = true;
                return z;
            }
            case "serversvia": {   // Orevista's servers, with or without ViaFabricPlus' version buttons
                net.minecraft.client.gui.screens.Screen v = javaScreen("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen", (Object) null);
                return new ZServers(null, v);
            }
            case "realms": {
                net.minecraft.client.gui.screens.Screen v = javaScreen("com.mojang.realmsclient.RealmsMainScreen", (Object) null);
                return on ? new ZRealms(null, v) : v;
            }
            case "create": case "flat": {   // the game makes this one in the background: ask once, use it when it arrives
                net.minecraft.client.gui.screens.Screen v = capturedCreate;
                if (v == null) {
                    if (!createAsked) {
                        createAsked = true;
                        captureCreateUntil = System.currentTimeMillis() + 15_000L;
                        for (java.lang.reflect.Method m : Class.forName("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen").getMethods())
                            if (m.getName().equals("openFresh") && java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                                Object[] a = new Object[m.getParameterCount()];
                                for (int i = 0; i < a.length; i++) a[i] = m.getParameterTypes()[i].isInstance(mc) ? mc : null;
                                try { m.invoke(null, a); } catch (Throwable t) { System.out.println("[Orevista/Ajustes] create preview " + t); captureCreateUntil = 0; }
                                break;
                            }
                    }
                    throw new IllegalStateException("not yet");   // tried again next frame
                }
                if (!on && kind.equals("create")) return v;
                if (kind.equals("flat")) return ZCreate.previewFlat(v);   // the same screen, with and without the presets
                boolean old = ZCreate.classic; ZCreate.classic = false;
                try { return ZCreate.wrap(v); } finally { ZCreate.classic = old; }
            }
            case "inv": case "invprofile": case "invslide": case "invanim": case "invhl": case "inv2": case "spatial": {
                // the real inventory: it needs a world and your player
                if (mc.player == null) throw new IllegalStateException("world");
                boolean ore = kind.equals("inv") || kind.equals("invanim") ? (kind.equals("inv") ? on : ZPrefs.invMenu) : true;
                if (!ore) {
                    // Java's: in creative the creative one (the normal inventory would open it for real, closing these settings)
                    if (mc.player.hasInfiniteMaterials()) {
                        Object conn = mc.getClass().getMethod("getConnection").invoke(mc);
                        Object flags = conn.getClass().getMethod("enabledFeatures").invoke(conn);
                        return javaScreen("net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen", mc.player, flags, Boolean.FALSE);
                    }
                    return javaScreen("net.minecraft.client.gui.screens.inventory.InventoryScreen", mc.player);
                }
                return ZPrefs.uiPocket ? new ZInventoryPocket() : new ZInventory();
            }
            case "chest": {   // a 3-row chest made just for the picture (nothing is opened in the world)
                if (mc.player == null) throw new IllegalStateException("world");
                Object inv = mc.player.getClass().getMethod("getInventory").invoke(mc.player);
                Class<?> invC = Class.forName("net.minecraft.world.entity.player.Inventory");
                Object menu = Class.forName("net.minecraft.world.inventory.ChestMenu").getMethod("threeRows", int.class, invC).invoke(null, 0, inv);
                net.minecraft.network.chat.Component title = net.minecraft.network.chat.Component.translatable("container.chest");
                if (on) return new ZChest((net.minecraft.world.inventory.AbstractContainerMenu) menu, title);
                return javaScreen("net.minecraft.client.gui.screens.inventory.ContainerScreen", menu, inv, title);
            }
            case "blksign": case "blkhsign": {   // a cherry sign made just for the picture, with a line written
                if (mc.player == null) throw new IllegalStateException("world");
                boolean hang = kind.equals("blkhsign");
                Object blocks = null;
                Object state = Class.forName("net.minecraft.world.level.block.Blocks").getField(hang ? "CHERRY_HANGING_SIGN" : "CHERRY_SIGN").get(null);
                state = state.getClass().getMethod("defaultBlockState").invoke(state);
                Object pos = Class.forName("net.minecraft.core.BlockPos").getField("ZERO").get(null);
                String beName = hang ? "net.minecraft.world.level.block.entity.HangingSignBlockEntity" : "net.minecraft.world.level.block.entity.SignBlockEntity";
                Object be = null;
                for (java.lang.reflect.Constructor<?> c : Class.forName(beName).getConstructors()) if (c.getParameterCount() == 2) be = c.newInstance(pos, state);
                Object slot = Class.forName("net.minecraft.world.level.block.entity.SignTextSlot").getField("FRONT").get(null);
                net.minecraft.client.gui.screens.Screen v = null;
                for (java.lang.reflect.Constructor<?> c : Class.forName("net.minecraft.client.gui.screens.inventory." + (hang ? "HangingSignEditScreen" : "SignEditScreen")).getConstructors())
                    if (c.getParameterCount() == 3) v = (net.minecraft.client.gui.screens.Screen) c.newInstance(be, slot, false);
                ZSign.FORCE.put(v, on);
                try {
                    java.lang.reflect.Field f = null;
                    for (Class<?> k = v.getClass(); k != null && f == null; k = k.getSuperclass()) try { f = k.getDeclaredField("messages"); } catch (NoSuchFieldException ignored) {}
                    f.setAccessible(true);
                    String[] m = (String[]) f.get(v);
                    m[1] = L.BRAND;
                } catch (Throwable ignored) {}
                return v;
            }
            case "blkstructure": {   // a structure block made just for the picture (the area in front of you)
                if (mc.player == null) throw new IllegalStateException("world");
                Object state = Class.forName("net.minecraft.world.level.block.Blocks").getField("STRUCTURE_BLOCK").get(null);
                state = state.getClass().getMethod("defaultBlockState").invoke(state);
                Object pos = mc.player.getClass().getMethod("blockPosition").invoke(mc.player);
                Object be = null;
                for (java.lang.reflect.Constructor<?> c : Class.forName("net.minecraft.world.level.block.entity.StructureBlockEntity").getConstructors()) if (c.getParameterCount() == 2) be = c.newInstance(pos, state);
                try {
                    be.getClass().getMethod("setStructureSize", Class.forName("net.minecraft.core.Vec3i")).invoke(be, Class.forName("net.minecraft.core.Vec3i").getConstructor(int.class, int.class, int.class).newInstance(5, 5, 5));
                    be.getClass().getMethod("setStructurePos", Class.forName("net.minecraft.core.BlockPos")).invoke(be, Class.forName("net.minecraft.core.BlockPos").getConstructor(int.class, int.class, int.class).newInstance(1, -1, 1));
                } catch (Throwable ignored) {}
                if (on) return ZStructure.preview(be);
                return javaScreen("net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen", be);
            }
            case "blkcredits": {   // the End poem
                net.minecraft.client.gui.screens.Screen v = (net.minecraft.client.gui.screens.Screen) Class.forName("net.minecraft.client.gui.screens.WinScreen").getConstructor(boolean.class, Runnable.class).newInstance(true, (Runnable) () -> {});
                ZCredits.FORCE.put(v, on);
                return v;
            }
            case "blkgamemode": {   // F3 + F4
                if (mc.player == null) throw new IllegalStateException("world");
                net.minecraft.client.gui.screens.Screen v = (net.minecraft.client.gui.screens.Screen) Class.forName("net.minecraft.client.gui.screens.debug.GameModeSwitcherScreen").getConstructor().newInstance();
                ZGameModeSwitcher.FORCE.put(v, on);
                return v;
            }
            case "blkworld": {   // the world settings (needs a singleplayer world)
                if (on) { Screen z = ZWorldOptions.open(null); if (z != null) return z; throw new IllegalStateException("world"); }
                Object level = mc.getClass().getField("level").get(mc);
                if (level == null) throw new IllegalStateException("world");
                return javaScreen("net.minecraft.client.gui.screens.WorldOptionsScreen", null, level);
            }
            case "blkbed": {   // the bed screen
                if (on) return ZBed.preview();
                return javaScreen("net.minecraft.client.gui.screens.InBedChatScreen", "", Boolean.FALSE);
            }
            case "blkcommand": {   // a command block made just for the picture
                if (mc.player == null) throw new IllegalStateException("world");
                Object state = Class.forName("net.minecraft.world.level.block.Blocks").getField("COMMAND_BLOCK").get(null);
                state = state.getClass().getMethod("defaultBlockState").invoke(state);
                Object pos = Class.forName("net.minecraft.core.BlockPos").getField("ZERO").get(null);
                Object be = null;
                for (java.lang.reflect.Constructor<?> c : Class.forName("net.minecraft.world.level.block.entity.CommandBlockEntity").getConstructors()) if (c.getParameterCount() == 2) be = c.newInstance(pos, state);
                if (on) return ZCommand.preview(be);
                return javaScreen("net.minecraft.client.gui.screens.inventory.CommandBlockEditScreen", be);
            }
            case "blkbook": {   // a two-page written book made just for the picture
                java.util.List<net.minecraft.network.chat.Component> pages = java.util.List.of(
                        net.minecraft.network.chat.Component.literal(L.t("Dear diary: today I found a village by the river.")),
                        net.minecraft.network.chat.Component.literal(L.t("Tomorrow I'll come back with emeralds to trade.")));
                if (on) return new ZBook(pages, 0, null);
                Object access = Class.forName("net.minecraft.client.gui.screens.inventory.BookViewScreen$BookAccess").getConstructor(java.util.List.class).newInstance(pages);
                return javaScreen("net.minecraft.client.gui.screens.inventory.BookViewScreen", access);
            }
            case "blkhopper": case "blkdispenser": case "blkbeacon": case "blktrade": case "blkmount": {
                // Bedrock's hopper, dispenser, beacon, trading and horse screens, made just for the picture
                if (mc.player == null) throw new IllegalStateException("world");
                Object inv = mc.player.getClass().getMethod("getInventory").invoke(mc.player);
                Class<?> invC = Class.forName("net.minecraft.world.entity.player.Inventory");
                String inv0 = "net.minecraft.world.inventory.", scr = "net.minecraft.client.gui.screens.inventory.";
                Object menu, mount = null;
                net.minecraft.network.chat.Component title;
                net.minecraft.client.gui.screens.Screen v;
                int mode;
                switch (kind) {
                    case "blkhopper" -> {
                        menu = Class.forName(inv0 + "HopperMenu").getConstructor(int.class, invC).newInstance(0, inv);
                        title = net.minecraft.network.chat.Component.translatable("container.hopper");
                        v = javaScreen(scr + "HopperScreen", menu, inv, title); mode = ZChest.HOPPER;
                    }
                    case "blkdispenser" -> {
                        menu = Class.forName(inv0 + "DispenserMenu").getConstructor(int.class, invC).newInstance(0, inv);
                        title = net.minecraft.network.chat.Component.translatable("container.dispenser");
                        v = javaScreen(scr + "DispenserScreen", menu, inv, title); mode = ZChest.DISPENSER;
                    }
                    case "blkbeacon" -> {
                        menu = Class.forName(inv0 + "BeaconMenu").getConstructor(int.class, Class.forName("net.minecraft.world.Container")).newInstance(0, inv);
                        menu.getClass().getMethod("setData", int.class, int.class).invoke(menu, 0, 4);   // a full pyramid, so every power shows
                        title = net.minecraft.network.chat.Component.translatable("container.beacon");
                        v = javaScreen(scr + "BeaconScreen", menu, inv, title); mode = ZChest.BEACON;
                    }
                    case "blktrade" -> {   // a librarian with two trades (nothing is traded)
                        menu = Class.forName(inv0 + "MerchantMenu").getConstructor(int.class, invC).newInstance(0, inv);
                        Class<?> items = Class.forName("net.minecraft.world.item.Items"), il = Class.forName("net.minecraft.world.level.ItemLike");
                        Class<?> cost = Class.forName("net.minecraft.world.item.trading.ItemCost"), offerC = Class.forName("net.minecraft.world.item.trading.MerchantOffer");
                        java.lang.reflect.Constructor<?> stack = Class.forName("net.minecraft.world.item.ItemStack").getConstructor(il, int.class);
                        @SuppressWarnings("unchecked") java.util.List<Object> offers = (java.util.List<Object>) Class.forName("net.minecraft.world.item.trading.MerchantOffers").getConstructor().newInstance();
                        offers.add(offerC.getConstructor(cost, Class.forName("net.minecraft.world.item.ItemStack"), int.class, int.class, float.class)
                                .newInstance(cost.getConstructor(il, int.class).newInstance(items.getField("PAPER").get(null), 24), stack.newInstance(items.getField("EMERALD").get(null), 1), 16, 2, 0.05f));
                        offers.add(offerC.getConstructor(cost, java.util.Optional.class, Class.forName("net.minecraft.world.item.ItemStack"), int.class, int.class, float.class)
                                .newInstance(cost.getConstructor(il, int.class).newInstance(items.getField("EMERALD").get(null), 9), java.util.Optional.of(cost.getConstructor(il, int.class).newInstance(items.getField("BOOK").get(null), 1)),
                                        stack.newInstance(items.getField("BOOKSHELF").get(null), 1), 12, 1, 0.05f));
                        for (java.lang.reflect.Method m : menu.getClass().getMethods()) if (m.getName().equals("setOffers")) m.invoke(menu, offers);
                        menu.getClass().getMethod("setMerchantLevel", int.class).invoke(menu, 1);
                        menu.getClass().getMethod("setShowProgressBar", boolean.class).invoke(menu, true);
                        menu.getClass().getMethod("setXp", int.class).invoke(menu, 3);
                        title = net.minecraft.network.chat.Component.translatable("entity.minecraft.villager.librarian");
                        v = javaScreen(scr + "MerchantScreen", menu, inv, title); mode = ZChest.TRADE;
                    }
                    default -> {   // a horse that only exists for the picture
                        Object level = mc.getClass().getField("level").get(mc);
                        Object type = Class.forName("net.minecraft.world.entity.EntityTypes").getField("HORSE").get(null);
                        Object reason = Class.forName("net.minecraft.world.entity.EntitySpawnReason").getField("LOAD").get(null);
                        for (java.lang.reflect.Method m : type.getClass().getMethods())
                            if (m.getName().equals("create") && m.getParameterCount() == 2 && m.getParameterTypes()[1].isInstance(reason)) { mount = m.invoke(type, level, reason); break; }
                        if (mount == null) throw new IllegalStateException("world");
                        try { mount.getClass().getMethod("setId", int.class).invoke(mount, -4242); } catch (Throwable ignored) {}   // drawing it asks for an id
                        Object box = Class.forName("net.minecraft.world.SimpleContainer").getConstructor(int.class).newInstance(2);
                        menu = null;
                        for (java.lang.reflect.Constructor<?> c : Class.forName(inv0 + "HorseInventoryMenu").getConstructors())
                            if (c.getParameterCount() == 5) menu = c.newInstance(0, inv, box, mount, 0);
                        title = (net.minecraft.network.chat.Component) mount.getClass().getMethod("getDisplayName").invoke(mount);
                        v = javaScreen(scr + "HorseInventoryScreen", menu, inv, mount, 0); mode = ZChest.MOUNT;
                    }
                }
                if (!on) return v;
                return new ZChest((net.minecraft.world.inventory.AbstractContainerMenu) menu, title, mode, mount);
            }
            case "blktable": case "blkfurnace": case "blkanvil": case "blkloom": case "blkbrew": case "blksmith": case "blkenchant":
            case "blkcrafter": case "blkcutter": case "blkgrind": case "blkcarto": {
                // a block's screen made just for the picture: its menu (empty) with your inventory
                if (mc.player == null) throw new IllegalStateException("world");
                String b = kind.substring(3);
                String[] k = switch (b) {
                    case "table" -> new String[] { "CraftingMenu", "CraftingScreen", "container.crafting", "0" };
                    case "furnace" -> new String[] { "FurnaceMenu", "FurnaceScreen", "container.furnace", "1" };
                    case "anvil" -> new String[] { "AnvilMenu", "AnvilScreen", "container.repair", "4" };
                    case "loom" -> new String[] { "LoomMenu", "LoomScreen", "container.loom", "5" };
                    case "brew" -> new String[] { "BrewingStandMenu", "BrewingStandScreen", "container.brewing", "6" };
                    case "smith" -> new String[] { "SmithingMenu", "SmithingScreen", "container.upgrade", "7" };
                    case "crafter" -> new String[] { "CrafterMenu", "CrafterScreen", "container.crafter", "8" };
                    case "cutter" -> new String[] { "StonecutterMenu", "StonecutterScreen", "container.stonecutter", "9" };
                    case "grind" -> new String[] { "GrindstoneMenu", "GrindstoneScreen", "container.grindstone_title", "10" };
                    case "carto" -> new String[] { "CartographyTableMenu", "CartographyTableScreen", "container.cartography_table", "11" };
                    default -> new String[] { "EnchantmentMenu", "EnchantmentScreen", "container.enchant", "-1" };
                };
                Object inv = mc.player.getClass().getMethod("getInventory").invoke(mc.player);
                Class<?> invC = Class.forName("net.minecraft.world.entity.player.Inventory");
                Object menu = Class.forName("net.minecraft.world.inventory." + k[0]).getConstructor(int.class, invC).newInstance(0, inv);
                net.minecraft.network.chat.Component title = net.minecraft.network.chat.Component.translatable(k[2]);
                net.minecraft.client.gui.screens.Screen v = javaScreen("net.minecraft.client.gui.screens.inventory." + k[1], menu, inv, title);
                if (!on) return v;
                net.minecraft.world.inventory.AbstractContainerMenu m = (net.minecraft.world.inventory.AbstractContainerMenu) menu;
                if (b.equals("enchant")) return new ZEnchant(v, m);
                if (b.equals("table")) return ZPrefs.uiPocket ? new ZInventoryPocket(m) : new ZInventory(m);
                return new ZInventory(m, Integer.parseInt(k[3]));
            }
            case "chat": {   // Java's chat screen; Orevista draws its "Chat and Commands" over it when on
                if (mc.player == null) throw new IllegalStateException("world");
                return javaScreen("net.minecraft.client.gui.screens.ChatScreen", "", Boolean.FALSE);
            }
            case "death": {   // a death screen made just for the picture
                if (mc.player == null) throw new IllegalStateException("world");
                net.minecraft.network.chat.Component why = net.minecraft.network.chat.Component.translatable("death.attack.generic", mc.player.getClass().getMethod("getName").invoke(mc.player));
                net.minecraft.client.gui.screens.Screen v = javaScreen("net.minecraft.client.gui.screens.DeathScreen", why, Boolean.FALSE, mc.player);
                return on ? new ZDeath(v) : v;
            }
            case "zsettings":   // Orevista's settings, always (the option shown changes how they look)
                return new ZSettings(null);
            case "javaopts":   // Java's options screen, always (for options that change Java's own screens)
                return javaScreen("net.minecraft.client.gui.screens.options.OptionsScreen", null, mc.getClass().getField("options").get(mc));
            case "packs": case "zpacks": {
                Object repo = mc.getClass().getMethod("getResourcePackRepository").invoke(mc);
                Object dir = mc.getClass().getMethod("getResourcePackDirectory").invoke(mc);
                java.util.function.Consumer<Object> none = r -> {};
                net.minecraft.client.gui.screens.Screen v = javaScreen("net.minecraft.client.gui.screens.packs.PackSelectionScreen", repo, none, dir, net.minecraft.network.chat.Component.translatable("resourcePack.title"));
                if (!on && kind.equals("packs")) return v;
                boolean keep = ZPrefs.packsMenu; ZPrefs.packsMenu = true;
                try { net.minecraft.client.gui.screens.Screen z = ZResourcePacks.replace(v, null); return z != null ? z : v; } finally { ZPrefs.packsMenu = keep; }
            }
            case "sodium": case "zsodium": {
                Class<?> vs = Class.forName("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen");
                net.minecraft.client.gui.screens.Screen v = null;
                for (java.lang.reflect.Method m : vs.getMethods())
                    if (java.lang.reflect.Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 1 && net.minecraft.client.gui.screens.Screen.class.isAssignableFrom(m.getReturnType())) { v = (net.minecraft.client.gui.screens.Screen) m.invoke(null, (Object) null); break; }
                if (v == null) v = javaScreen(vs.getName(), (Object) null);
                if (!on && kind.equals("sodium")) return v;
                boolean keep = ZPrefs.sodiumMenu; ZPrefs.sodiumMenu = true;
                try { net.minecraft.client.gui.screens.Screen z = ZSodium.replace(v); return z != null ? z : v; } finally { ZPrefs.sodiumMenu = keep; }
            }
            case "mods":
                return on ? new ZMods(null) : null;
            case "wardrobe":
                return new ZWardrobe(null);
            case "emotes":
                if (mc.player == null) throw new IllegalStateException("world");
                return new ZEmoteWheel();
            default: return null;
        }
    }

   private boolean liveScreen(GuiGraphicsExtractor var1, String var2, String var3, boolean var4, int var5, int var6, int var7, int var8) {
      if (liveW != this.W || liveH != this.H) {
         LIVE.clear();
         liveW = this.W;
         liveH = this.H;
      }

      String s = var2 + ":" + var3 + (var4 ? ":on" : ":off");
      long i = System.currentTimeMillis();
      long j = !var2.equals("invslide") && !var2.equals("invanim") ? (var2.equals("death") ? 6000L : 0L) : 2500L;
      if (j > 0L && LIVE.containsKey(s) && i - LIVE_AT.getOrDefault(s, 0L) > j) {
         LIVE.remove(s);
      }

      Screen screen = LIVE.get(s);
      java.lang.reflect.Field field = null;
      boolean flag = false;
      String s1 = var3 != null && var3.startsWith("cfg.") ? var3.substring(4) : null;
      boolean flag1 = false;
      if (s1 != null) {
         flag1 = ZPrefs.cfgBool(s1, true);
         ZPrefs.cfgSet(s1, var4);
      } else if (var3 != null) {
         try {
            field = ZPrefs.class.getField(var3);
            flag = field.getBoolean(null);
            field.setBoolean(null, var4);
         } catch (Throwable throwable4) {
            field = null;
         }
      }

      try {
         if (screen == null && !LIVE.containsKey(s)) {
            boolean flag2 = false;

            try {
               screen = this.makeScreen(var2, var4);
               if (screen != null) {
                  Screen.class.getMethod("init", int.class, int.class).invoke(screen, this.W, this.H);
               }
            } catch (Throwable throwable5) {
               Throwable throwable = throwable5 instanceof InvocationTargetException invocationtargetexception && invocationtargetexception.getCause() != null
                  ? invocationtargetexception.getCause()
                  : throwable5;
               if (throwable instanceof IllegalStateException && "world".equals(throwable.getMessage())) {
                  KxFx.fill(var1, var5, var6, var5 + var7, var6 + var8, -14803425);
                  int j1 = Math.round(var6 + var8 * 0.3F);

                  for (String s2 : this.wrap(L.t("To see it live, join a world and open these settings from the pause menu"), var7 - 20, this.ts * 0.9F)) {
                     this.text(var1, s2, var5 + var7 / 2.0F - this.font().width(s2) * ZText.crisp(this.ts * 0.9F) / 2.0F, j1, this.ts * 0.9F, -3092272, false);
                     j1 += Math.round(this.lh * 1.2F);
                  }

                  return true;
               }

               flag2 = throwable instanceof IllegalStateException && "not yet".equals(throwable.getMessage());
               if (!flag2) {
                  System.out.println("[Orevista/Ajustes] preview " + s + ": " + throwable);
               }

               screen = null;
            }

            if (!flag2) {
               LIVE_AT.put(s, i);
            }

            if (flag2) {
               this.text(
                  var1,
                  L.t("Loading..."),
                  var5 + var7 / 2.0F - this.font().width(L.t("Loading...")) * this.ts / 2.0F,
                  var6 + var8 / 2.0F,
                  this.ts,
                  -5197648,
                  false
               );
               return true;
            }

            LIVE.put(s, screen);
         }

         if (screen != null) {
            float f2 = Math.min((float)var7 / this.W, (float)var8 / this.H);
            var1.pose().pushMatrix();
            var1.pose().translate(var5 + (var7 - this.W * f2) / 2.0F, var6 + (var8 - this.H * f2) / 2.0F);
            var1.pose().scale(f2, f2);
            KxFx.fill(var1, 0, 0, this.W, this.H, -13553101);
            boolean flag3 = var2.startsWith("pause");
            float f3 = ZAnim.alpha;
            if (flag3) {
               ZLastWorld.draw(var1, this.W, this.H);
               if (screen instanceof ZPause zpause1) {
                  KxFx.fill(var1, 0, 0, zpause1.shadeWidth(), this.H, -2013265920);
                  KxFx.fill(var1, zpause1.shadeWidth(), 0, this.W, this.H, 570425344);
               } else {
                  KxFx.fill(var1, 0, 0, this.W, this.H, 1711276032);
               }

               if (var2.equals("pausefade")) {
                  long k1 = System.currentTimeMillis() % 3000L;
                  ZAnim.alpha = var4 ? (k1 < 500L ? (float)Math.sin(Math.min(1.0F, (float)k1 / 450.0F) * Math.PI / 2.0) : 1.0F) : (k1 < 250L ? 0.0F : 1.0F);
               }
            }

            boolean flag4 = var2.equals("spatial");
            boolean flag5 = flag4 && var4;
            boolean flag6 = var2.startsWith("inv") || var2.equals("chest") || var2.startsWith("blk") || var2.equals("chat") || var2.equals("death") || flag4;
            if (flag6) {
               ZLastWorld.draw(var1, this.W, this.H);
               if (!flag5) {
                  KxFx.fill(var1, 0, 0, this.W, this.H, 1711276032);
               }
            }

            if (flag5) {
               this.spatialPanel(var1, i, true);
            }

            int k = -10000;
            int l = -10000;
            if (var2.equals("invhl")) {
               float f = (float)(i % 4000L) / 4000.0F;
               k = Math.round(this.W * (0.3F + 0.4F * f));
               l = Math.round(this.H * 0.7F);
            }

            previewing = true;
            dollBox = null;
            boolean flag7 = screen.getClass().getName().startsWith("net.minecraft.client.gui.screens.inventory.");
            if (flag7) {
               try {
                  screen.extractBackground(var1, k, l, 0.0F);
               } catch (Throwable throwable3) {
                  System.out.println("[Orevista/Ajustes] preview bg " + throwable3);
               }
            }

            try {
               screen.extractRenderState(var1, k, l, 0.0F);
            } catch (Throwable throwable2) {
               System.out.println("[Orevista/Ajustes] preview draw " + s + ": " + throwable2);
               LIVE.put(s, null);
            } finally {
               ZAnim.alpha = f3;
               previewing = false;
            }

            if (flag5) {
               this.spatialPanel(var1, i, false);
            }

            var1.pose().popMatrix();
            int[] aint = dollBox;
            if (flag6 && aint != null && !flag5) {
               this.previewPlayer(var1, var5 + (var7 - this.W * f2) / 2.0F, var6 + (var8 - this.H * f2) / 2.0F, f2, aint, 1.0F);
            }

            if (screen instanceof ZPause zpause) {
               float f1 = 1.0F;
               if (var2.equals("pausefade")) {
                  long i1 = System.currentTimeMillis() % 3000L;
                  f1 = var4 ? (i1 < 500L ? 0.6F + 0.4F * Math.min(1.0F, (float)i1 / 450.0F) : 1.0F) : (i1 < 250L ? 0.0F : 1.0F);
               }

               if (f1 > 0.0F) {
                  this.previewPlayer(var1, var5 + (var7 - this.W * f2) / 2.0F, var6 + (var8 - this.H * f2) / 2.0F, f2, zpause.previewBox(), 0.84F * f1);
               }
            }

            return true;
         } else {
            return false;
         }
      } finally {
         if (field != null) {
            try {
               field.setBoolean(null, flag);
            } catch (Throwable throwable1) {
            }
         }

         if (s1 != null) {
            ZPrefs.cfgSet(s1, flag1);
         }
      }
   }

   private void spatialPanel(GuiGraphicsExtractor var1, long var2, boolean var4) {
      if (!var4) {
         var1.pose().popMatrix();
      } else {
         float f = (float)(var2 % 6000L) / 6000.0F * (float) (Math.PI * 2);
         float f1 = 0.42F + 0.1F * (float)Math.sin(f);
         float f2 = (float)Math.sin(f * 2.0F) * this.H * 0.006F;
         float f3 = 0.8F;
         float f4 = (float)Math.cos(f1);
         float f5 = (float)Math.sin(f1);
         float f6 = f3 * f4;
         float f7 = -f3 * f5 * 0.22F;
         float f8 = 0.0F;
         float f9 = this.W / 2.0F;
         float f10 = this.H / 2.0F + f2;
         float f11 = this.W * 0.35F;
         float f12 = this.H * 0.32F;
         var1.pose().pushMatrix();
         if (this.affine(var1, f6, f7, f8, f3, f9 + this.W * 0.02F - (f6 * f9 + f8 * f10), f10 + this.H * 0.03F - (f7 * f9 + f3 * f10))) {
            KxFx.fill(var1, Math.round(f9 - f11), Math.round(f10 - f12), Math.round(f9 + f11), Math.round(f10 + f12), 1073741824);
         }

         var1.pose().popMatrix();
         var1.pose().pushMatrix();
         if (!this.affine(var1, f6, f7, f8, f3, f9 - (f6 * f9 + f8 * f10), f10 - (f7 * f9 + f3 * f10))) {
            var1.pose().translate(f9, f10);
            var1.pose().scale(f3 * f4, f3);
            var1.pose().translate(-f9, -f10);
         }
      }
   }

   private boolean liveSpatialPic(GuiGraphicsExtractor var1, boolean var2, int var3, int var4, int var5, int var6) {
      ZFriends.Tex zfriends$tex = pic("inventory_bedrock");
      if (zfriends$tex == null) {
         return false;
      } else {
         long i = System.currentTimeMillis();
         float f = Math.min((float)var5 / this.W, (float)var6 / this.H);
         var1.pose().pushMatrix();
         var1.pose().translate(var3 + (var5 - this.W * f) / 2.0F, var4 + (var6 - this.H * f) / 2.0F);
         var1.pose().scale(f, f);
         KxFx.fill(var1, 0, 0, this.W, this.H, -13553101);
         ZLastWorld.draw(var1, this.W, this.H);
         if (!var2) {
            KxFx.fill(var1, 0, 0, this.W, this.H, 1711276032);
         } else {
            this.spatialPanel(var1, i, true);
         }

         byte b0 = 81;
         byte b1 = 24;
         short short1 = 477;
         short short2 = 312;
         float f1 = Math.min(this.W * 0.7F / short1, this.H * 0.66F / short2);
         ZPlay.blitRegion(
            var1,
            zfriends$tex.id(),
            this.W / 2.0F - short1 * f1 / 2.0F,
            this.H / 2.0F - short2 * f1 / 2.0F,
            Math.round(b0 * zfriends$tex.w() / 640.0F),
            Math.round(b1 * zfriends$tex.h() / 360.0F),
            Math.round(short1 * zfriends$tex.w() / 640.0F),
            Math.round(short2 * zfriends$tex.h() / 360.0F),
            zfriends$tex.w(),
            zfriends$tex.h(),
            f1 * 640.0F / zfriends$tex.w()
         );
         if (var2) {
            this.spatialPanel(var1, i, false);
         }

         var1.pose().popMatrix();
         return true;
      }
   }

   /** pose *= [m00 m10 m20; m01 m11 m21] (org.joml.Matrix3x2f by reflection, like the structure block's 3D view). */
    private boolean affine(GuiGraphicsExtractor g, float m00, float m01, float m10, float m11, float m20, float m21) {
        if (spFailed) return false;
        try {
            if (spMat == null) {
                Class<?> mat = Class.forName("org.joml.Matrix3x2f");
                spMat = mat.getConstructor(float.class, float.class, float.class, float.class, float.class, float.class);
                spMul = g.pose().getClass().getMethod("mul", Class.forName("org.joml.Matrix3x2fc"));
            }
            spMul.invoke(g.pose(), spMat.newInstance(m00, m01, m10, m11, m20, m21));
            return true;
        } catch (Throwable e) { spFailed = true; System.out.println("[Orevista/Ajustes] spatial preview " + e); return false; }
    }

   /**
     * The real title screen, small, with option pref set to on (or off) just for this drawing: "menuTitle" off shows
     * Java's title screen, "quitConfirm" on shows the quit question.
     */
    private boolean liveTitle(GuiGraphicsExtractor g, String pref, boolean on, int x0, int y0, int w, int h) {
        java.lang.reflect.Field f = null; boolean old = false;
        String cfg = pref.startsWith("cfg.") ? pref.substring(4) : null; boolean cfgOld = false;
        if (cfg != null) { cfgOld = ZPrefs.cfgBool(cfg, false); ZPrefs.cfgSet(cfg, on); }
        else try { f = ZPrefs.class.getField(pref); old = f.getBoolean(null); f.setBoolean(null, on); } catch (Throwable t) { f = null; }
        try {
            float s = Math.min(w / (float) W, h / (float) H);
            g.pose().pushMatrix();
            g.pose().translate(x0 + (w - W * s) / 2f, y0 + (h - H * s) / 2f);
            g.pose().scale(s, s);
            boolean java = pref.equals("menuTitle") && !on || cfg != null;
            ZTitle.drawPreview(g, W, H, java, pref.equals("quitConfirm") && on);
            g.pose().popMatrix();
            if (!java) previewPlayer(g, x0 + (w - W * s) / 2f, y0 + (h - H * s) / 2f, s);
            return true;
        } catch (Throwable t) { System.out.println("[Orevista/Ajustes] title preview " + t); return false; }
        finally { if (f != null) try { f.setBoolean(null, old); } catch (Throwable ignored) {} if (cfg != null) ZPrefs.cfgSet(cfg, cfgOld); }
    }

   private boolean liveLoading(GuiGraphicsExtractor var1, String var2, boolean var3, int var4, int var5, int var6, int var7) {
      long i = System.currentTimeMillis();
      float f = Math.min((float)var6 / this.W, (float)var7 / this.H);
      float f1 = (float)(i % 6000L) / 6000.0F;
      float f2 = Math.min(1.0F, f1 / 0.8F);
      KxFx.fill(var1, var4, var5, var4 + var6, var5 + var7, -16777216);
      var1.pose().pushMatrix();
      var1.pose().translate(var4 + (var6 - this.W * f) / 2.0F, var5 + (var7 - this.H * f) / 2.0F);
      var1.pose().scale(f, f);

      try {
         if (var2.equals("startup")) {
            if (var3) {
               ZStartup.preview(var1, this.W, this.H, f2);
            } else {
               this.mojangLoading(var1, f2);
            }
         } else if (var2.equals("menu") && !var3) {
            this.javaLoading(var1, f2);
         } else {
            boolean flag = ZPrefs.bedrockLoading;
            if (var2.equals("bedrock")) {
               ZPrefs.bedrockLoading = var3;
            }

            try {
               KxFx.fill(var1, 0, 0, this.W, this.H, -14803425);
               if (!ZLastWorld.draw(var1, this.W, this.H)) {
                  ZFriends.Tex zfriends$tex = ZFriends.asset("preset-Overworld");
                  if (zfriends$tex != null) {
                     ZPlay.drawCover(var1, zfriends$tex.id(), 0, 0, this.W, this.H, zfriends$tex.w(), zfriends$tex.h());
                  }
               }

               KxFx.fill(var1, 0, 0, this.W, this.H, 1073741824);
               ZLoading.preview(var1, this, Math.round(f2 * 100.0F));
            } finally {
               ZPrefs.bedrockLoading = flag;
            }
         }
      } catch (Throwable throwable) {
         System.out.println("[Orevista/Ajustes] loading preview " + throwable);
      } finally {
         var1.pose().popMatrix();
      }

      return true;
   }

   private void mojangLoading(GuiGraphicsExtractor var1, float var2) {
      KxFx.fill(var1, 0, 0, this.W, this.H, -1101251);
      float f = Math.min(this.W * 0.75F, (float)this.H) * 0.25F;
      float f1 = this.W / 2.0F;
      float f2 = this.H / 2.0F;
      Identifier identifier = Identifier.fromNamespaceAndPath("minecraft", "textures/gui/title/mojangstudios.png");
      ZPlay.blitRegion(var1, identifier, f1 - f, f2 - f / 4.0F, 0, 0, 120, 60, 120, 120, f / 120.0F);
      ZPlay.blitRegion(var1, identifier, f1, f2 - f / 4.0F, 0, 60, 120, 60, 120, 120, f / 120.0F);
      this.javaBar(var1, Math.round(f1 - f), Math.round(f1 + f), Math.round(this.H * 0.8325F) - 5, var2, -1);
   }

   private void javaLoading(GuiGraphicsExtractor var1, float var2) {
      Identifier identifier = Identifier.withDefaultNamespace("textures/gui/title/background/panorama_0.png");
      float f = Math.max(this.W, this.H) / 256.0F;
      var1.pose().pushMatrix();
      var1.pose().translate((this.W - 256.0F * f) / 2.0F, (this.H - 256.0F * f) / 2.0F);
      var1.pose().scale(f, f);
      ZPlay.drawTexture(var1, identifier, 0, 0, 256, 256);
      var1.pose().popMatrix();
      KxFx.fill(var1, 0, 0, this.W, this.H, -1946157056);
      int i = this.W / 2;
      int j = this.H / 2;
      byte b0 = 11;
      byte b1 = 2;
      int k = b0 * 2 + 1;
      int l = i - k * b1 / 2;
      int i1 = j - k * b1 / 2;
      float f1 = var2 * b0 * 1.7F;

      for (int j1 = 0; j1 < k; j1++) {
         for (int k1 = 0; k1 < k; k1++) {
            float f2 = (float)Math.hypot(j1 - b0, k1 - b0);
            int l1 = f2 < f1 - 5.0F
               ? -1
               : (
                  f2 < f1 - 3.5F
                     ? -892832
                     : (
                        f2 < f1 - 2.5F
                           ? -14563840
                           : (f2 < f1 - 1.5F ? -9279479 : (f2 < f1 - 0.8F ? -3026479 : (f2 < f1 ? -8342958 : (f2 < f1 + 1.2F ? -6710887 : -11250604))))
                     )
               );
            KxFx.fill(var1, l + j1 * b1, i1 + k1 * b1, l + (j1 + 1) * b1, i1 + (k1 + 1) * b1, l1);
         }
      }

      String s;
      try {
         s = Component.translatable("multiplayer.downloadingTerrain").getString();
      } catch (Throwable throwable) {
         s = L.t("Loading terrain...");
      }

      int i2 = j - b0 * 2 - 27;
      var1.text(this.font(), s, i - this.font().width(s) / 2, i2, -1, true);
      int j2 = i - 100;
      int k2 = i2 + 9 + 3;
      KxFx.fill(var1, j2, k2, j2 + 200, k2 + 2, -16777216);
      KxFx.fill(var1, j2, k2, j2 + Math.round(200.0F * var2), k2 + 2, -16711936);
   }

   private void javaBar(GuiGraphicsExtractor var1, int var2, int var3, int var4, float var5, int var6) {
      int i = Math.max(6, Math.round(this.H * 0.037F));
      int j = Math.max(1, Math.round(this.H / 270.0F));
      KxFx.fill(var1, var2, var4, var3, var4 + j, var6);
      KxFx.fill(var1, var2, var4 + i - j, var3, var4 + i, var6);
      KxFx.fill(var1, var2, var4, var2 + j, var4 + i, var6);
      KxFx.fill(var1, var3 - j, var4, var3, var4 + i, var6);
      int k = var2 + 2 * j;
      int l = var3 - 2 * j;
      KxFx.fill(var1, k, var4 + 2 * j, k + Math.round((l - k) * var5), var4 + i - 2 * j, var6);
   }

   private boolean liveInfo(GuiGraphicsExtractor var1, String var2, boolean var3, int var4, int var5, int var6, int var7) {
      float f = Math.min((float)var6 / this.W, (float)var7 / this.H);
      this.infoOx = var4 + (var6 - this.W * f) / 2.0F;
      this.infoOy = var5 + (var7 - this.H * f) / 2.0F;
      this.infoS = f;
      boolean[] aboolean = (boolean[])ZInfoHud.on.clone();
      int i = ZInfoHud.index(var2);
      if (i >= 0) {
         aboolean[i] = var3;
      }

      boolean flag = ZPrefs.cfgBool("overlayRight", false);
      boolean flag1 = ZInfoHud.coordsPlain;
      boolean flag2 = ZInfoHud.daysShort;
      if (var2.equals("right")) {
         ZPrefs.cfgSet("overlayRight", var3);
      }

      if (var2.equals("coordsfmt")) {
         ZInfoHud.coordsPlain = var3;
         aboolean[0] = true;
      }

      if (var2.equals("daysfmt")) {
         ZInfoHud.daysShort = var3;
         aboolean[3] = true;
      }

      String s = null;
      float f1 = (this.mx - this.infoOx) / f;
      float f2 = (this.my - this.infoOy) / f;
      if (this.infoDrag >= 0) {
         s = ZInfoHud.IDS[this.infoDrag];
      } else {
         for (ZInfoHud.Box zinfohud$box : this.infoBoxes) {
            if (f1 >= zinfohud$box.x0() && f1 < zinfohud$box.x1() && f2 >= zinfohud$box.y0() && f2 < zinfohud$box.y1()) {
               s = ZInfoHud.IDS[zinfohud$box.index()];
            }
         }
      }

      KxFx.fill(var1, var4, var5, var4 + var6, var5 + var7, -14803425);
      var1.pose().pushMatrix();
      var1.pose().translate(this.infoOx, this.infoOy);
      var1.pose().scale(f, f);

      try {
         ZLastWorld.draw(var1, this.W, this.H);
         this.infoBoxes = ZInfoHud.draw(var1, this.W, this.H, aboolean, Minecraft.getInstance().player == null, s);
      } catch (Throwable throwable) {
         System.out.println("[Orevista/Ajustes] info preview " + throwable);
      } finally {
         var1.pose().popMatrix();
         ZPrefs.cfgSet("overlayRight", flag);
         ZInfoHud.coordsPlain = flag1;
         ZInfoHud.daysShort = flag2;
      }

      return true;
   }

   /** A press on one of the texts in the picture starts moving it. */
    private boolean infoPress(double x, double y) {
        if (pvImage == null || !pvImage.startsWith("live:info:") || infoBoxes.isEmpty()) return false;
        float vx = (float) ((x - infoOx) / infoS), vy = (float) ((y - infoOy) / infoS);
        for (ZInfoHud.Box b : infoBoxes)
            if (vx >= b.x0() && vx < b.x1() && vy >= b.y0() && vy < b.y1()) { infoDrag = b.index(); infoGrabX = vx - b.x0(); infoGrabY = vy - b.y0(); return true; }
        return false;
    }

   private void infoMove(double x, double y) {
        float vx = (float) ((x - infoOx) / infoS) - infoGrabX, vy = (float) ((y - infoOy) / infoS) - infoGrabY;
        ZInfoHud.pos[infoDrag] = new float[] { Math.max(0f, Math.min(1f, vx / W)), Math.max(0f, Math.min(1f, vy / H)) };
    }

   private float worldBox(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5) {
      float f = Math.min((float)var4 / this.W, (float)var5 / this.H);
      KxFx.fill(var1, var2, var3, var2 + var4, var3 + var5, -14803425);
      var1.pose().pushMatrix();
      var1.pose().translate(var2 + (var4 - this.W * f) / 2.0F, var3 + (var5 - this.H * f) / 2.0F);
      var1.pose().scale(f, f);
      ZLastWorld.draw(var1, this.W, this.H);
      return f;
   }

   /** Opening a menu: Bedrock's slides in from the right and back out; without it, it just appears. Loops every 3.4 s. */
    private boolean liveSlide(GuiGraphicsExtractor g, boolean on, int x0, int y0, int w, int h, long now) {
        long t = now % 3400L;
        if (!liveScreen(g, "play", "menuPlay", ZPrefs.menuPlay, x0, y0, w, h)) return false;   // the menu you are on
        float shown;
        if (t < 500L) shown = 0f;
        else if (!on) shown = t < 2700L ? 1f : 0f;
        else if (t < 800L) { float p = (t - 500L) / 300f; shown = 1f - (1f - p) * (1f - p) * (1f - p); }
        else if (t < 2400L) shown = 1f;
        else if (t < 2700L) { float p = (t - 2400L) / 300f; shown = 1f - p * p * p; }
        else shown = 0f;
        if (shown <= 0f) return true;
        int dx = Math.round(w * (1f - shown));
        liveScreen(g, "zsettings", null, true, x0 + dx, y0, w, h);   // the one that opens
        return true;
    }

   private void keyCap(GuiGraphicsExtractor var1, String var2, boolean var3, String var4) {
      float f = ZText.crisp(this.H / 160.0F);
      int i = Math.round(this.font().width(var2) * f + this.H * 0.08F);
      int j = Math.round(this.H * 0.11F);
      int k = this.W / 2 - i / 2;
      int l = this.H / 2 - j / 2 + (var3 ? Math.round(this.H * 0.012F) : 0);
      KxFx.fill(var1, k, l, k + i, l + j, -15066598);
      KxFx.fill(var1, k + 2, l + 2, k + i - 2, l + j - (var3 ? 2 : Math.round(this.H * 0.02F)), var3 ? -6645094 : -3092272);
      ZText.draw(var1, this.font(), var2, this.W / 2.0F, l + (j - (var3 ? 0.0F : this.H * 0.018F)) / 2.0F, f, -13948117, true, false);
      if (var4 != null) {
         ZText.draw(var1, this.font(), var4, this.W / 2.0F, l + j + this.H * 0.06F, ZText.crisp(this.H / 260.0F), -1, true, false);
      }
   }

   /** B pressed while playing: Bedrock's emote cross opens (on), or nothing happens (off). Loops every 4 s. */
    private boolean liveEmoteKey(GuiGraphicsExtractor g, boolean on, int x0, int y0, int w, int h, long now) {
        long t = now % 4000L;
        if (on && t >= 1500L) {
            worldBox(g, x0, y0, w, h); g.pose().popMatrix();
            if (liveScreen(g, "emotes", null, true, x0, y0, w, h)) return true;
        }
        worldBox(g, x0, y0, w, h);
        try { keyCap(g, "B", t >= 1100L, on ? L.t("B opens the emote cross") : L.t("The B key does nothing")); }
        finally { g.pose().popMatrix(); }
        return true;
    }

   private boolean liveFigure(GuiGraphicsExtractor var1, boolean var2, boolean var3, boolean var4, int var5, int var6, int var7, int var8, long var9) {
      this.worldBox(var1, var5, var6, var7, var8);
      var1.pose().popMatrix();
      int i = Math.round(var8 * 0.8F);
      int j = Math.round(i * 0.5F);
      int k = var5 + var7 / 2 - j / 2;
      int l = var6 + (var8 - i) / 2;

      try {
         if (this.fSkin == null || this.fSkin.getWidth() != j || this.fSkin.getHeight() != i) {
            this.fSkin = var3 ? ZSkin.create(this.minecraft, j, i, ZEmotes.mannequinSkin()) : ZSkin.create(this.minecraft, j, i);
         }

         if (this.fSkin == null) {
            return false;
         }

         this.fSkin.setX(k);
         this.fSkin.setY(l);
         float f = var3 ? 20.0F * (float)Math.sin(var9 / 1500.0) : 180.0F + 35.0F * (float)Math.sin(var9 / 1500.0);
         ZSkin.setRotation(this.fSkin, -5.0F, f);
         ZSkin.headLook(this.fSkin, 0.0F, 0.0F);
         String s;
         if (var3) {
            ZEmotes.Emote zemotes$emote = ZEmotes.ALL.isEmpty() ? null : ZEmotes.ALL.get(0);
            ZEmotes.applyToWidget(this.fSkin, var2 && zemotes$emote != null ? ZEmotes.pose(zemotes$emote, (float)(var9 % 3000L) / 1000.0F) : null);
            s = var2 && zemotes$emote != null ? L.t("Another player does an emote: ") + zemotes$emote.name() : L.t("You don't see other players' emotes");
         } else {
            s = null;
         }

         for (Method method : this.fSkin.getClass().getMethods()) {
            if (method.getName().equals("extractRenderState") && method.getParameterCount() == 4) {
               method.invoke(this.fSkin, var1, -1, -1, 0.0F);
               break;
            }
         }

         if (!var3) {
            Identifier identifier = ZCapes.activeTexture();
            if (identifier == null && !ZCapes.list.isEmpty()) {
               identifier = ZCapes.texture(ZCapes.list.get(0));
            }

            if (var2 && identifier != null) {
               ZSkin.drawCape(var1, this.fSkin, identifier);
            }

            if (identifier == null) {
               s = L.t("You have no PNG capes yet: add one in the Dressing Room");
            } else if (var4) {
               s = var2 ? L.t("Others see your cape") : L.t("Others don't see your cape");
            } else {
               s = var2 ? L.t("You see other players' capes") : L.t("You don't see other players' capes");
            }
         }

         if (s != null) {
            float f1 = this.ts * 0.85F;
            float f2 = this.font().width(s) * ZText.crisp(f1) + this.W * 0.012F;
            int i1 = var6 + var8 - Math.round(this.lh * 3.2F);
            KxFx.fill(
               var1, Math.round(var5 + var7 / 2.0F - f2 / 2.0F), i1, Math.round(var5 + var7 / 2.0F + f2 / 2.0F), i1 + Math.round(this.lh * 1.4F), -1073741824
            );
            ZText.fit(var1, this.font(), s, var5 + var7 / 2.0F, i1 + this.lh * 0.7F, var7 - 8, f1, -1, true, false);
         }
      } catch (Throwable throwable) {
         System.out.println("[Orevista/Ajustes] figure preview " + throwable);
      }

      return true;
   }

   private boolean liveXbox(GuiGraphicsExtractor var1, boolean var2, boolean var3, int var4, int var5, int var6, int var7) {
      if (!this.liveTitle(var1, "menuTitle", ZPrefs.menuTitle, var4, var5, var6, var7)) {
         return false;
      } else {
         float f = Math.min((float)var6 / this.W, (float)var7 / this.H);
         var1.pose().pushMatrix();
         var1.pose().translate(var4 + (var6 - this.W * f) / 2.0F, var5 + (var7 - this.H * f) / 2.0F);
         var1.pose().scale(f, f);

         try {
            if (var3 && var2) {
               if (xPrompt == null || xPrompt.width != this.W || xPrompt.height != this.H) {
                  xPrompt = new ZXboxPrompt(null);
                  Screen.class.getMethod("init", int.class, int.class).invoke(xPrompt, this.W, this.H);
               }

               xPrompt.extractRenderState(var1, -10000, -10000, 0.0F);
            } else if (!var3) {
               String s = var2 ? L.t("Xbox: connected when the game opens") : L.t("Xbox: not connected until you open Social");
               float f1 = ZText.crisp(this.H / 270.0F);
               int i = Math.round(this.font().width(s) * f1 + this.H * 0.04F);
               int j = Math.round(this.H * 0.07F);
               int k = this.W - i - Math.round(this.H * 0.03F);
               int l = Math.round(this.H * 0.03F);
               KxFx.fill(var1, k, l, k + i, l + j, -534897121);
               KxFx.fill(var1, k, l, k + Math.max(2, Math.round(this.H * 0.006F)), l + j, var2 ? -12810969 : -7697782);
               ZText.draw(var1, this.font(), s, k + this.H * 0.02F, l + j / 2.0F, f1, -1, false, false);
            }
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Ajustes] xbox preview " + throwable);
         } finally {
            var1.pose().popMatrix();
         }

         return true;
      }
   }

   private boolean liveChatKey(GuiGraphicsExtractor var1, boolean var2, int var3, int var4, int var5, int var6, long var7) {
      long i = var7 % 4000L;
      if (i >= 1500L && this.liveScreen(var1, "chat", "menuChat", ZPrefs.menuChat, var3, var4, var5, var6)) {
         return true;
      } else {
         this.worldBox(var1, var3, var4, var5, var6);

         try {
            String s = var2 ? "Enter" : "T";
            boolean flag = i >= 1100L;
            float f = ZText.crisp(this.H / 160.0F);
            int j = Math.round(this.font().width(s) * f + this.H * 0.08F);
            int k = Math.round(this.H * 0.11F);
            int l = this.W / 2 - j / 2;
            int i1 = this.H / 2 - k / 2 + (flag ? Math.round(this.H * 0.012F) : 0);
            KxFx.fill(var1, l, i1, l + j, i1 + k, -15066598);
            KxFx.fill(var1, l + 2, i1 + 2, l + j - 2, i1 + k - (flag ? 2 : Math.round(this.H * 0.02F)), flag ? -6645094 : -3092272);
            ZText.draw(var1, this.font(), s, this.W / 2.0F, i1 + (k - (flag ? 0.0F : this.H * 0.018F)) / 2.0F, f, -13948117, true, false);
            String s1 = var2 ? L.t("Enter (and T too) opens the chat") : L.t("Only T opens the chat");
            ZText.draw(var1, this.font(), s1, this.W / 2.0F, i1 + k + this.H * 0.06F, ZText.crisp(this.H / 260.0F), -1, true, false);
         } finally {
            var1.pose().popMatrix();
         }

         return true;
      }
   }

   private boolean liveDeathCam(GuiGraphicsExtractor var1, boolean var2, int var3, int var4, int var5, int var6, long var7) {
      float f = Math.min((float)var5 / this.W, (float)var6 / this.H);
      float f1 = Math.min(1.0F, (float)(var7 % 5000L) / 3500.0F);
      float f2 = f1 * f1 * (3.0F - 2.0F * f1);
      KxFx.fill(var1, var3, var4, var3 + var5, var4 + var6, -14803425);
      var1.pose().pushMatrix();
      var1.pose().translate(var3 + (var5 - this.W * f) / 2.0F, var4 + (var6 - this.H * f) / 2.0F);
      var1.pose().scale(f, f);

      try {
         var1.pose().pushMatrix();
         var1.pose().translate(this.W / 2.0F, this.H / 2.0F);
         if (var2) {
            float f3 = 1.35F - 0.35F * f2;
            var1.pose().scale(f3, f3);
         } else {
            var1.pose().rotate((float)Math.toRadians(-38.0F * f2));
            var1.pose().scale(1.3F, 1.3F);
         }

         var1.pose().translate(-this.W / 2.0F, -this.H / 2.0F);
         ZLastWorld.draw(var1, this.W, this.H);
         var1.pose().popMatrix();
         KxFx.fill(var1, 0, 0, this.W, this.H, Math.round(f2 * 80.0F) << 24 | 6291456);
         if (var2) {
            int l = Math.round(this.H * 0.05F);
            int i = Math.round(this.H * 0.15F * (1.25F - 0.25F * f2));
            int j = this.W / 2 - l / 2;
            int k = Math.round(this.H * 0.62F - i);
            KxFx.fill(var1, j, k, j + l, k + i, -868603360);
            KxFx.fill(var1, j + l / 6, k - l, j + l - l / 6, k, -865449424);
         }
      } finally {
         var1.pose().popMatrix();
      }

      return true;
   }

   private boolean liveShot(GuiGraphicsExtractor var1, boolean var2, int var3, int var4, int var5, int var6, long var7) {
      this.worldBox(var1, var3, var4, var5, var6);

      try {
         long i = var7 % 6000L - 800L;
         if (i >= 0L) {
            if (var2) {
               ZShotFx.preview(var1, this.W, this.H, i);
            } else if (i < 5000L) {
               String s = L.t("Saved screenshot as ") + "2026-12-02_10.16.00.png";
               int j = this.H - 48;
               int k = this.font().width(s) + 4;
               KxFx.fill(var1, 2, j - 1, 2 + k, j + 9, Integer.MIN_VALUE);
               var1.text(this.font(), s, 4, j, -1, true);
            }
         }
      } finally {
         var1.pose().popMatrix();
      }

      return true;
   }

   /** A HUD sprite (hud/hotbar, hud/heart/full...) with the current fade. */
    private static void sprite(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
        try {
            if (spriteColor == null) {
                guiPipe = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);
                for (java.lang.reflect.Method m : g.getClass().getMethods()) {
                    Class<?>[] t = m.getParameterTypes();
                    if (m.getName().equals("blitSprite") && t.length == 7 && t[1] == net.minecraft.resources.Identifier.class && t[6] == int.class) { spriteColor = m; break; }
                }
            }
            spriteColor.invoke(g, guiPipe, net.minecraft.resources.Identifier.withDefaultNamespace(name), x, y, w, h, ZAnim.fade(0xFFFFFFFF));
        } catch (Throwable ignored) {}
    }

   private boolean liveHud(GuiGraphicsExtractor var1, String var2, boolean var3, int var4, int var5, int var6, int var7) {
      long i = System.currentTimeMillis();
      Minecraft minecraft = Minecraft.getInstance();
      float f = Math.min((float)var6 / this.W, (float)var7 / this.H);
      KxFx.fill(var1, var4, var5, var4 + var6, var5 + var7, -14803425);
      boolean flag = var2.equals("hotbar") ? var3 : ZPrefs.hotbar;
      boolean flag1 = var2.equals("fade") ? var3 : ZPrefs.cfgBool("hudFade", true);
      if (var2.equals("hotbar") || var2.equals("offset")) {
         flag1 = false;
      }

      int j = Math.max(1, ZPrefs.cfgInt("hudFadeSeconds", 5));
      int k = ZPrefs.cfgInt("hudOffsetY", 0);
      float f1 = Math.max(10, Math.min(100, ZPrefs.cfgInt("hudOpacity", 50))) / 100.0F;
      long l = (j + 3) * 1000L;
      long i1 = i % l;
      float f2 = 1.0F;
      if (flag1 && i1 > j * 1000L) {
         f2 = 1.0F - (1.0F - f1) * Math.min(1.0F, (float)(i1 - j * 1000L) / 500.0F);
      }

      float f3 = ZAnim.alpha;
      var1.pose().pushMatrix();
      var1.pose().translate(var4 + (var6 - this.W * f) / 2.0F, var5 + (var7 - this.H * f) / 2.0F);
      var1.pose().scale(f, f);

      try {
         ZLastWorld.draw(var1, this.W, this.H);
         ZAnim.alpha = f2;
         int j1 = this.W / 2 - 91;
         int k1 = this.H - 22 - k;
         sprite(var1, "hud/experience_bar_background", j1, this.H - 29 - k, 182, 5);

         for (int l1 = 0; l1 < 10; l1++) {
            sprite(var1, "hud/heart/container", j1 + l1 * 8, this.H - 39 - k, 9, 9);
            sprite(var1, "hud/heart/full", j1 + l1 * 8, this.H - 39 - k, 9, 9);
            sprite(var1, "hud/food_empty", j1 + 182 - 9 - l1 * 8, this.H - 39 - k, 9, 9);
            sprite(var1, "hud/food_full", j1 + 182 - 9 - l1 * 8, this.H - 39 - k, 9, 9);
         }

         int k2 = 0;

         try {
            if (minecraft.player != null) {
               k2 = minecraft.player.getInventory().getSelectedSlot();
            }
         } catch (Throwable throwable) {
         }

         if (flag && minecraft.player != null) {
            var1.pose().pushMatrix();
            var1.pose().translate(0.0F, -k);

            try {
               ZHotbar.draw(var1);
            } finally {
               var1.pose().popMatrix();
            }
         } else if (!flag) {
            sprite(var1, "hud/hotbar", j1, k1, 182, 22);
            sprite(var1, "hud/hotbar_selection", j1 - 1 + k2 * 20, k1 - 1, 24, 23);
            if (minecraft.player != null) {
               for (int l2 = 0; l2 < 9; l2++) {
                  ItemStack itemstack1 = minecraft.player.getInventory().getItem(l2);
                  if (itemstack1 != null && !itemstack1.isEmpty()) {
                     var1.item(itemstack1, j1 + 3 + l2 * 20, k1 + 3);
                     var1.itemDecorations(minecraft.font, itemstack1, j1 + 3 + l2 * 20, k1 + 3);
                  }
               }
            }
         } else {
            int i2 = this.H - 23 - k;
            if (ZBrUi.image(var1, "hotbar_start_cap", j1, i2, 1, 22)) {
               for (int j2 = 0; j2 < 9; j2++) {
                  ZBrUi.image(var1, "hotbar_" + j2, j1 + 1 + j2 * 20, i2, 20, 22);
               }

               ZBrUi.image(var1, "hotbar_end_cap", j1 + 181, i2, 1, 22);
               ZBrUi.image(var1, "selected_hotbar_slot", j1 - 1, i2 - 1, 24, 24);
            }
         }

         if (var2.equals("toast")) {
            ItemStack itemstack = (ItemStack)null;
            Class oclass = (Class)Class.forName("net.minecraft.world.item.Items").getField("OAK_PLANKS").get(null);

            for (Constructor constructor : ItemStack.class.getConstructors()) {
               if (constructor.getParameterCount() == 1 && constructor.getParameterTypes()[0].isInstance(oclass)) {
                  itemstack = (ItemStack)constructor.newInstance(oclass);
                  break;
               }
            }

            if (var3) {
               var1.pose().pushMatrix();
               var1.pose().translate(this.W - ZToasts.recipeWidth(), 0.0F);

               try {
                  ZToasts.sample(var1, itemstack);
               } finally {
                  var1.pose().popMatrix();
               }
            } else {
               var1.pose().pushMatrix();
               var1.pose().translate(this.W - 160, 0.0F);

               try {
                  sprite(var1, "toast/recipe", 0, 0, 160, 32);
                  oclass = Class.forName("net.minecraft.client.resources.language.I18n");
                  Method method = oclass.getMethod("get", String.class, Object[].class);
                  var1.text(minecraft.font, (String)method.invoke(null, "recipe.toast.title", new Object[0]), 30, 7, -11534256, false);
                  var1.text(minecraft.font, (String)method.invoke(null, "recipe.toast.description", new Object[0]), 30, 18, -16777216, false);
                  var1.item(itemstack, 8, 8);
               } finally {
                  var1.pose().popMatrix();
               }
            }
         }
      } catch (Throwable throwable1) {
         System.out.println("[Orevista/Ajustes] hud preview " + throwable1);
      } finally {
         ZAnim.alpha = f3;
         var1.pose().popMatrix();
      }

      if (flag1) {
         String s = i1 < j * 1000L ? L.t("Idle: ") + i1 / 1000L + " s" : L.t("Dimmed to ") + Math.round(f1 * 100.0F) + "%";
         this.text(var1, s, var4 + 6, var5 + 6 + this.lh * 0.5F, this.ts * 0.8F, -1, true);
      }

      return true;
   }

   private boolean liveArmorStand(GuiGraphicsExtractor var1, boolean var2, int var3, int var4, int var5, int var6) {
      long i = System.currentTimeMillis();
      float f = Math.min((float)var5 / this.W, (float)var6 / this.H);
      KxFx.fill(var1, var3, var4, var3 + var5, var4 + var6, -14803425);
      var1.pose().pushMatrix();
      var1.pose().translate(var3 + (var5 - this.W * f) / 2.0F, var4 + (var6 - this.H * f) / 2.0F);
      var1.pose().scale(f, f);
      ZLastWorld.draw(var1, this.W, this.H);
      KxFx.fill(var1, 0, 0, this.W, this.H, 1426063360);
      var1.pose().popMatrix();
      Object object = ZArmorStand.previewStand(var2, i);
      if (object == null) {
         int j1 = Math.round(var4 + var6 * 0.3F);

         for (String s : this.wrap(L.t("To see it live, join a world and open these settings from the pause menu"), var5 - 20, this.ts * 0.9F)) {
            this.text(var1, s, var3 + var5 / 2.0F - this.font().width(s) * ZText.crisp(this.ts * 0.9F) / 2.0F, j1, this.ts * 0.9F, -3092272, false);
            j1 += Math.round(this.lh * 1.2F);
         }

         return true;
      } else {
         int j = var3 + var5 / 2 - var6 / 3;
         int k = var3 + var5 / 2 + var6 / 3;
         int l = var4 + var6 / 14;
         int i1 = var4 + var6 - var6 / 14;
         float f1 = (j + k) / 2.0F;
         float f2 = f1 + (float)Math.sin(i / 1800.0) * var5 * 0.35F;
         float f3 = var4 + var6 * 0.35F;

         try {
            for (Method method : Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen").getMethods()) {
               if (method.getName().equals("extractEntityInInventoryFollowsMouse") && method.getParameterCount() == 10) {
                  method.invoke(null, var1, j, l, k, i1, Math.round(var6 * 0.36F), 0.0625F, f2, f3, object);
                  break;
               }
            }
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Ajustes] stand preview " + throwable);
         }

         if (var2) {
            this.text(var1, ZArmorStand.previewPoseName(i), var3 + 6, var4 + 6, this.ts * 0.8F, -1, true);
         }

         return true;
      }
   }

   private boolean liveWorldHud(GuiGraphicsExtractor var1, boolean var2, int var3, int var4, int var5, int var6) {
      float f = Math.min((float)var5 / this.W, (float)var6 / this.H);
      float f1 = var3 + (var5 - this.W * f) / 2.0F;
      float f2 = var4 + (var6 - this.H * f) / 2.0F;
      KxFx.fill(var1, var3, var4, var3 + var5, var4 + var6, -13553101);
      var1.pose().pushMatrix();
      var1.pose().translate(f1, f2);
      var1.pose().scale(f, f);
      ZLastWorld.draw(var1, this.W, this.H);
      var1.pose().popMatrix();
      if (!var2) {
         return true;
      } else {
         float f3 = Math.max(f * 2.2F, 0.5F);
         String[] astring = new String[]{L.t("Position: ") + "128, 64, -245", L.t("Days played: ") + "3"};
         float f4 = f2 + 4.0F * f3;

         for (String s : astring) {
            float f5 = this.font().width(s) * f3;
            KxFx.fill(var1, Math.round(f1 + 2.0F * f3), Math.round(f4 - 2.0F * f3), Math.round(f1 + 8.0F * f3 + f5), Math.round(f4 + 10.0F * f3), -1879048192);
            var1.pose().pushMatrix();
            var1.pose().translate(f1 + 5.0F * f3, f4);
            var1.pose().scale(f3, f3);
            var1.text(this.font(), s, 0, 0, -1, false);
            var1.pose().popMatrix();
            f4 += 13.0F * f3;
         }

         return true;
      }
   }

   private boolean live(GuiGraphicsExtractor var1, String var2, boolean var3, int var4, int var5, int var6, int var7, long var8) {
      if (var2.startsWith("title:")) {
         return this.liveTitle(var1, var2.substring(6), var3, var4, var5, var6, var7);
      } else if (var2.equals("worldhud")) {
         return this.liveWorldHud(var1, var3, var4, var5, var6, var7);
      } else if (var2.equals("armorstand")) {
         return this.liveArmorStand(var1, var3, var4, var5, var6, var7);
      } else if (var2.startsWith("hud:")) {
         return this.liveHud(var1, var2.substring(4), var3, var4, var5, var6, var7);
      } else if (var2.startsWith("info:")) {
         return this.liveInfo(var1, var2.substring(5), var3, var4, var5, var6, var7);
      } else if (var2.equals("chatkey")) {
         return this.liveChatKey(var1, var3, var4, var5, var6, var7, var8);
      } else if (var2.equals("slide")) {
         return this.liveSlide(var1, var3, var4, var5, var6, var7, var8);
      } else if (var2.equals("emotekey")) {
         return this.liveEmoteKey(var1, var3, var4, var5, var6, var7, var8);
      } else if (var2.equals("emotes")) {
         return this.liveFigure(var1, var3, true, false, var4, var5, var6, var7, var8);
      } else if (var2.equals("capeshare")) {
         return this.liveFigure(var1, var3, false, true, var4, var5, var6, var7, var8);
      } else if (var2.equals("capeothers")) {
         return this.liveFigure(var1, var3, false, false, var4, var5, var6, var7, var8);
      } else if (var2.equals("xboxprompt")) {
         return this.liveXbox(var1, var3, true, var4, var5, var6, var7);
      } else if (var2.equals("xboxauto")) {
         return this.liveXbox(var1, var3, false, var4, var5, var6, var7);
      } else if (var2.equals("deathcam")) {
         return this.liveDeathCam(var1, var3, var4, var5, var6, var7, var8);
      } else if (var2.equals("shot")) {
         return this.liveShot(var1, var3, var4, var5, var6, var7, var8);
      } else if (var2.startsWith("loading:")) {
         return this.liveLoading(var1, var2.substring(8), var3, var4, var5, var6, var7);
      } else if (var2.startsWith("screen:")) {
         String[] astring = var2.split(":");
         return this.liveScreen(var1, astring[1], astring.length > 2 ? astring[2] : null, var3, var4, var5, var6, var7);
      } else {
         KxFx.fill(var1, var4, var5, var4 + var6, var5 + var7, -14009774);
         KxFx.fill(var1, var4, var5 + var7 * 2 / 3, var4 + var6, var5 + var7, -14404833);
         float f = (float)Math.sin(var8 / 900.0) * var7 * 0.015F;
         float f1 = var6 * 0.82F;
         float f2 = var4 + var6 / 2.0F;
         float f3 = var5 + var7 * 0.3F + f;

         try {
            boolean flag = var2.equals("blogo") && var3;
            boolean flag1 = (var2.equals("logo") ? var3 : !var3 && ZPrefs.orevistaLogo) && true;
            if (flag) {
               ZBrUi.Tex zbrui$tex = ZBrUi.get("title");
               if (zbrui$tex == null) {
                  return false;
               }

               float f4 = f1 * zbrui$tex.h() / zbrui$tex.w();
               ZBrUi.image(var1, "title", Math.round(f2 - f1 / 2.0F), Math.round(f3), Math.round(f1), Math.round(f4));
            } else if (flag1) {
               float f5 = f1 * 337.0F / 1024.0F;
               var1.pose().pushMatrix();
               var1.pose().translate(f2 - f1 / 2.0F, f3 - f5 * 0.15F);
               var1.pose().scale(f1 / 256.0F, f1 / 256.0F);
               ZPlay.drawTexture(var1, ZPlay.OREVISTA_LOGO, 0, 0, 256, Math.round(84.25F));
               var1.pose().popMatrix();
            } else {
               if (vanillaLogo == null) {
                  vanillaLogo = new LogoRenderer(false);
               }

               var1.pose().pushMatrix();
               var1.pose().translate(f2, f3 - f1 * 0.1F);
               var1.pose().scale(f1 / 256.0F, f1 / 256.0F);
               vanillaLogo.extractRenderState(var1, 0, 1.0F, 0);
               var1.pose().popMatrix();
            }

            return true;
         } catch (Throwable throwable) {
            return false;
         }
      }
   }

   // ---------- pages ----------

    private int general(GuiGraphicsExtractor g, int y) {
        y = row(g, y, "minecraft:clock", null, L.t("Animations"), L.t("Slide and fade when opening and closing menus"), cb("animations", true), cflip("animations", true), (Boolean) true);
        y = row(g, y, "minecraft:note_block", null, L.t("UI Sounds"), L.t("Click sound when pressing Orevista buttons and options"), ZPrefs.sounds, pflip(() -> ZPrefs.sounds = !ZPrefs.sounds), ZPrefs.def("sounds"));
        y = section(g, y, L.t("Shortcuts"));
        y = buttonRow(g, y, "minecraft:piston", L.t("Mod Manager"), L.t("Turn your mods on, off and configure them"), L.t("Open"), 0, () -> { saveAll(); ZMods.open(this); });
        y = buttonRow(g, y, "minecraft:comparator", L.t("Minecraft Settings"), L.t("Video, audio, controls and other game settings"), L.t("Open"), 0, () -> { saveAll(); minecraft.gui.setScreen(new ZSettings(this)); });
        y = buttonRow(g, y, "minecraft:leather_chestplate", L.t("Open the Dressing Room"), L.t("Skins, emotes and capes"), L.t("Open"), 1, () -> { saveAll(); minecraft.gui.setScreen(new ZWardrobe(this)); });
        return y;
    }

   /** Bedrock's "UI Profile": Classic / Pocket (mobile), for the inventory and the crafting table. */
    private int uiProfile(GuiGraphicsExtractor g, int y) {
        String t = L.t("UI Profile"), d = ZBedrockFiles.t("Pick the Classic or the Pocket (phone-style) layout");
        if (!shown(t, d)) return y;
        int top = y;
        y += sp;
        y = crumb(g, y);
        y = label(g, t, y, 0xFFFFFFFF);
        y += Math.round(lh * 0.45f);
        y = desc(g, d, y, cx1 - cx0);
        y += Math.round(sp * 0.45f);
        y = segments(g, y, new String[] { L.t("Classic"), L.t("Pocket") }, ZPrefs.uiPocket ? 1 : 0, false, k -> { ZPrefs.uiPocket = k == 1; ZPrefs.save(); LIVE.clear(); });
        Runnable back = () -> { ZPrefs.uiPocket = false; ZPrefs.save(); LIVE.clear(); };
        if (ZPrefs.uiPocket) catResets.add(back);
        y += sp;
        track(g, top + sepH, y, "minecraft:chest", "live:screen:invprofile", t, d + " (" + (ZPrefs.uiPocket ? L.t("Pocket") : L.t("Classic")) + ")", -1);
        if (ZPrefs.uiPocket) { int rs = Math.round(lh * 1.35f); resetIcon(g, cx1 - rs, top + sepH + sp - Math.round(lh * 0.2f), rs, back); }
        sep(g, y);
        return y + sepH;
    }

   private int pTitle(GuiGraphicsExtractor var1, int var2) {
      var2 = this.section(var1, var2, L.t("Title screen"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:grass_block",
         "live:title:menuTitle",
         L.t("Orevista Title Screen"),
         L.t("The Bedrock start screen with Play, Dressing Room and Marketplace"),
         ZPrefs.menuTitle,
         () -> ZPrefs.menuTitle = !ZPrefs.menuTitle,
         ZPrefs.def("menuTitle")
      );
      this.need(!ZPrefs.menuTitle, L.t("Needs “Orevista title screen”"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:filled_map",
         "live:title:lastWorldBg",
         L.t("Last world background"),
         L.t(
            "Like Bedrock, the last world you played shows behind the title screen, Play and the loading screen (the picture is taken when you open the pause menu). If you turn this off, the normal panorama and Bedrock's picture show instead"
         ),
         ZPrefs.lastWorldBg,
         () -> ZPrefs.lastWorldBg = !ZPrefs.lastWorldBg,
         ZPrefs.def("lastWorldBg")
      );
      if (true) {
         this.need(ZPrefs.bedrockLogo, L.t("Turn off “Bedrock logo on the main menu” to see it: that logo goes on top"));
         var2 = this.sw(
            var1,
            var2,
            "minecraft:name_tag",
            "live:title:orevistaLogo",
            L.t("Orevista Logo"),
            L.t("Orevista's logo on the title screen, pause menu and loading screen. Turn it off to use Minecraft's normal logo"),
            ZPrefs.orevistaLogo,
            () -> ZPrefs.orevistaLogo = !ZPrefs.orevistaLogo,
            ZPrefs.def("orevistaLogo")
         );
      }

      var2 = this.sw(
         var1,
         var2,
         "minecraft:grass_block",
         "live:title:bedrockLogo",
         L.t("Bedrock logo on the main menu"),
         L.t(
            "Bedrock's Minecraft logo (from Bedrock's textures), at its size and place. Turn it off and the Orevista logo or the normal Java logo shows"
         ),
         ZPrefs.bedrockLogo,
         () -> ZPrefs.bedrockLogo = !ZPrefs.bedrockLogo,
         ZPrefs.def("bedrockLogo")
      );
      this.need(!ZPrefs.menuTitle, L.t("Needs “Orevista title screen”"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:glowstone_dust",
         "live:title:titleSplash",
         L.t("Yellow text beside the logo"),
         L.t("The moving yellow phrase beside the main menu logo, with Bedrock's phrases. Turn it off and it doesn't show"),
         ZPrefs.titleSplash,
         () -> ZPrefs.titleSplash = !ZPrefs.titleSplash,
         ZPrefs.def("titleSplash")
      );
      this.need(!ZPrefs.menuTitle, L.t("Needs “Orevista title screen”"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:bell",
         "live:title:titleBell",
         L.t("Inbox on the main menu"),
         L.t(
            "Bottom left, Bedrock's inbox instead of the door: a letter with a red dot when there is unread news, the bell when there is none. It opens the inbox with Minecraft's official news. To quit the game, press Esc. Turn it off and the door comes back"
         ),
         ZPrefs.titleBell,
         () -> ZPrefs.titleBell = !ZPrefs.titleBell,
         ZPrefs.def("titleBell")
      );
      this.need(!ZPrefs.menuTitle, L.t("Needs “Orevista title screen”"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:oak_door",
         "live:title:quitConfirm",
         L.t("Ask Before Quitting the Game"),
         L.t(
            "Like Bedrock: pressing the quit button (or Esc) on the title screen shows \"Do you want to quit Minecraft?\" with OK and Cancel. If you turn it off, the game closes right away"
         ),
         ZPrefs.quitConfirm,
         () -> ZPrefs.quitConfirm = !ZPrefs.quitConfirm,
         ZPrefs.def("quitConfirm")
      );
      var2 = this.section(var1, var2, L.t("Your character"));
      this.need(!ZPrefs.menuTitle && !ZPrefs.menuPause, L.t("Needs Orevista's title screen or pause menu"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:player_head",
         "live:title:playerLean",
         L.t("Turned character"),
         L.t("Like Bedrock, your character on the main menu and the pause menu is turned a little to the left. Turn it off and it faces you"),
         ZPrefs.playerLean,
         () -> ZPrefs.playerLean = !ZPrefs.playerLean,
         ZPrefs.def("playerLean")
      );
      this.need(!ZPrefs.menuTitle, L.t("Needs “Orevista title screen”"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:ender_eye",
         "live:title:titleHeadFollow",
         L.t("Head follows the cursor"),
         L.t("On the main menu, your character's head follows the cursor (only the head, like the pause menu). Turn it off and it stays still"),
         ZPrefs.titleHeadFollow,
         () -> ZPrefs.titleHeadFollow = !ZPrefs.titleHeadFollow,
         ZPrefs.def("titleHeadFollow")
      );
      this.need(!ZPrefs.menuTitle && !ZPrefs.menuPause, L.t("Needs Orevista's title screen or pause menu"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:lead",
         "live:title:titleSpin",
         L.t("Turn the character with right click"),
         L.t(
            "On the main menu and the pause menu, hold right click on your character and move the mouse sideways to turn it. Turn it off and right click does nothing"
         ),
         ZPrefs.titleSpin,
         () -> ZPrefs.titleSpin = !ZPrefs.titleSpin,
         ZPrefs.def("titleSpin")
      );
      var2 = this.section(var1, var2, L.t("Marketplace"));
      this.need(!ZPrefs.menuTitle, L.t("Needs “Orevista title screen”"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:emerald",
         "live:title:marketButton",
         L.t("Animated Marketplace Button"),
         L.t(
            "The Bedrock Marketplace button on the title screen, below Realms. It uses the offer animations your Bedrock has saved: each time you open the game a different one shows, and hovering switches to another. Opens the Dressing Room. Without Bedrock it is a plain button"
         ),
         ZPrefs.marketButton,
         () -> ZPrefs.marketButton = !ZPrefs.marketButton,
         ZPrefs.def("marketButton")
      );
      if (FabricLoader.getInstance().isModLoaded("hotwire")) {
         this.need(!ZPrefs.menuTitle || !ZPrefs.marketButton, L.t("Needs “Animated Marketplace button”"));
         var2 = this.sw(
            var1,
            var2,
            "minecraft:emerald_block",
            "live:screen:market:marketHotwire",
            L.t("Marketplace Opens Hotwire"),
            L.t("Since you have Hotwire, the Marketplace button on the title screen opens Hotwire (its mod store). If you turn it off, it opens the Dressing Room"),
            ZPrefs.marketHotwire,
            () -> ZPrefs.marketHotwire = !ZPrefs.marketHotwire,
            ZPrefs.def("marketHotwire")
         );
      }

      if (FabricLoader.getInstance().isModLoaded("hotwire")) {
         this.need(!ZPrefs.menuTitle || !ZPrefs.marketButton || !ZPrefs.marketHotwire, L.t("Needs “Marketplace opens Hotwire”"));
         var2 = this.sw(
            var1,
            var2,
            "minecraft:chest_minecart",
            "live:screen:store:marketStore",
            L.t("Custom Marketplace"),
            L.t(
               "On: the Marketplace button opens Orevista's Bedrock-style Marketplace (featured, search, My Content, wish list). Off: it opens Hotwire's normal screen"
            ),
            ZPrefs.marketStore,
            () -> ZPrefs.marketStore = !ZPrefs.marketStore,
            ZPrefs.def("marketStore")
         );
      }

      if (!FabricLoader.getInstance().isModLoaded("hotwire")) {
         this.need(!ZPrefs.menuTitle || !ZPrefs.marketButton, L.t("Needs “Animated Marketplace button”"));
         var2 = this.sw(
            var1,
            var2,
            "minecraft:paper",
            null,
            L.t("Hotwire warning"),
            L.t("Without Hotwire, pressing Marketplace tells you it's needed and lets you download it. If you turn this off, Marketplace opens the Dressing Room without asking"),
            ZPrefs.hotwireWarn,
            () -> ZPrefs.hotwireWarn = !ZPrefs.hotwireWarn,
            ZPrefs.def("hotwireWarn")
         );
      }

      return this.sw(var1, var2, "minecraft:piston", null, ZTitleRow.title(), ZTitleRow.desc(), ZTitleRow.enabled(), ZTitleRow.toggle());
   }

   private int pPause(GuiGraphicsExtractor g, int y) {
        y = sw(g, y, "minecraft:clock", "live:screen:pause:menuPause", L.t("Orevista Pause Menu"), L.t("The Bedrock pause menu with your character, Dressing Room and the square buttons"), ZPrefs.menuPause, () -> ZPrefs.menuPause = !ZPrefs.menuPause, ZPrefs.def("menuPause"));
        need(!ZPrefs.menuPause, L.t("Needs “Orevista pause menu”"));
        y = sw(g, y, "minecraft:phantom_membrane", "live:screen:pausefade:pauseFade", L.t("Pause Menu Animation"), L.t("Like Bedrock: the pause menu fades in and out smoothly, and your character pops in with a little bounce"), ZPrefs.pauseFade, () -> ZPrefs.pauseFade = !ZPrefs.pauseFade, ZPrefs.def("pauseFade"));
        return y;
    }

   private int pPlay(GuiGraphicsExtractor g, int y) {
        y = section(g, y, L.t("Worlds"));
        y = sw(g, y, "minecraft:filled_map", "live:screen:play:menuPlay", L.t("Orevista World List"), L.t("The Bedrock Worlds tab with import, edit and create"), ZPrefs.menuPlay, () -> ZPrefs.menuPlay = !ZPrefs.menuPlay, ZPrefs.def("menuPlay"));
        y = sw(g, y, "minecraft:grass_block", "live:screen:create:menuCreate", L.t("Orevista Create New World"), L.t("The Bedrock world creation screen"), ZPrefs.menuCreate, () -> ZPrefs.menuCreate = !ZPrefs.menuCreate, ZPrefs.def("menuCreate"));
        need(!ZPrefs.menuCreate, L.t("Needs “Orevista create new world”"));
        y = sw(g, y, "minecraft:sandstone", "live:screen:flat:flatPresets", L.t("Bedrock Style Flat Worlds"), L.t("When creating a flat world, you choose between Bedrock's flat worlds (Classic Flat, Tunnelers' Dream, Water World...) and see their block layers. The picture above Create changes with each one. If you turn it off, only the Flat World switch stays"), ZPrefs.flatPresets, () -> ZPrefs.flatPresets = !ZPrefs.flatPresets, ZPrefs.def("flatPresets"));
        need(!ZPrefs.menuCreate, L.t("Needs “Orevista create new world”"));
        y = sw(g, y, "minecraft:compass", "live:worldhud", L.t("Created World Information"), L.t("Coordinates and days played from the \"Create New World\" options"), ZPrefs.worldHud, () -> ZPrefs.worldHud = !ZPrefs.worldHud, ZPrefs.def("worldHud"));
        y = section(g, y, L.t("Multiplayer"));
        y = sw(g, y, "minecraft:ender_pearl", "live:screen:servers:menuServers", L.t("Orevista Servers"), L.t("The Bedrock Servers tab"), ZPrefs.menuServers, () -> ZPrefs.menuServers = !ZPrefs.menuServers, ZPrefs.def("menuServers"));
        need(!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("viafabricplus") || !ZPrefs.menuServers, L.t("Needs ViaFabricPlus and “Orevista servers”"));
        y = sw(g, y, "minecraft:repeater", "live:screen:serversvia:viaButtons", L.t("ViaFabricPlus Versions in Servers"), L.t("If you have ViaFabricPlus, the Servers tab shows its version button for all servers and a version for each server (to join older servers)"), ZPrefs.viaButtons, () -> ZPrefs.viaButtons = !ZPrefs.viaButtons, ZPrefs.def("viaButtons"));
        y = sw(g, y, "minecraft:beacon", "live:screen:realms:menuRealms", L.t("Orevista Realms"), L.t("The Bedrock Realms screens"), ZPrefs.menuRealms, () -> ZPrefs.menuRealms = !ZPrefs.menuRealms, ZPrefs.def("menuRealms"));
        return y;
    }

   private int pLoading(GuiGraphicsExtractor g, int y) {
        y = sw(g, y, "minecraft:hopper", "live:loading:startup", L.t("Bedrock Start-Up Screen"), L.t("When the game starts, Bedrock's loading screen shows (dark grey background, logo, spinner and white bar) instead of the red Mojang Studios one"), ZPrefs.startupLoading, () -> ZPrefs.startupLoading = !ZPrefs.startupLoading, ZPrefs.def("startupLoading"));
        y = row(g, y, "minecraft:ender_eye", "live:loading:menu", L.t("Orevista Loading Screens"), L.t("The Bedrock loading screen when entering a world and the \"Loading...\" window when leaving"), ZPrefs.menuLoading, () -> {
            ZPrefs.menuLoading = !ZPrefs.menuLoading; ZPrefs.save();
            ZPrefs.cfgSet("bedrockLoadingScreen", ZPrefs.menuLoading); ZPrefs.cfgSave();
        }, ZPrefs.def("menuLoading"));
        y = sw(g, y, "minecraft:gray_stained_glass", null, L.t("World frozen when leaving"), L.t("Like Bedrock, when you leave a world the “Loading...” window shows over the world's last picture, still and dimmed (without the pause menu or the panorama). Turn it off to bring the panorama back"), ZPrefs.quitGray, () -> ZPrefs.quitGray = !ZPrefs.quitGray, ZPrefs.def("quitGray"));
        y = sw(g, y, "minecraft:map", "live:loading:bedrock", L.t("Bedrock loading screen"), L.t("When opening a world, Bedrock's loading screen as it is: no \"Loading...\" window before it, the main menu background, Bedrock's tips and at the end \"Create\", \"Survive\" or \"Let's Go!\". Turn it off and the previous one comes back"), ZPrefs.bedrockLoading, () -> ZPrefs.bedrockLoading = !ZPrefs.bedrockLoading, ZPrefs.def("bedrockLoading"));
        return y;
    }

   private int pInventory(GuiGraphicsExtractor g, int y) {
        y = sw(g, y, "minecraft:chest", "live:screen:inv:invMenu", L.t("Orevista Inventory"), L.t("The Bedrock inventory with its tabs, armor and crafting (also in Creative)"), ZPrefs.invMenu, () -> ZPrefs.invMenu = !ZPrefs.invMenu, ZPrefs.def("invMenu"));
        y = uiProfile(g, y);
        need(!ZPrefs.invMenu, L.t("Needs “Orevista inventory”"));
        y = sw(g, y, "minecraft:feather", "live:screen:invslide:invSlide", L.t("Inventory animation"), L.t("Like Bedrock, the inventory rises from the bottom when it opens and sinks down when it closes. Turn it off and it appears and disappears at once"), ZPrefs.invSlide, () -> ZPrefs.invSlide = !ZPrefs.invSlide, ZPrefs.def("invSlide"));
        y = row(g, y, "minecraft:item_frame", "live:screen:invanim:cfg.containerAnimation", L.t("Inventory and Container Animation"), L.t("Chests and the inventory open with the Bedrock animation"), cb("containerAnimation", true), cflip("containerAnimation", true), (Boolean) true);
        y = row(g, y, "minecraft:glow_ink_sac", "live:screen:invhl:cfg.slotHighlight", L.t("Highlight Inventory Slots"), L.t("Highlights the slot under the cursor like in Bedrock"), cb("slotHighlight", true), cflip("slotHighlight", true), (Boolean) true);
        need(!ZPrefs.invMenu && !ZPrefs.chestMenu, L.t("Needs Orevista's inventory or chests"));
        y = sw(g, y, "minecraft:hopper", "live:screen:inv2:sortButtons", L.t("Inventory Sort Buttons"), L.t("Bedrock-style buttons to sort your inventory. With Inventory Profiles Next installed they use its sorting (normal, in columns and in rows) and its hotkeys work here too"), ZPrefs.sortButtons, () -> ZPrefs.sortButtons = !ZPrefs.sortButtons, ZPrefs.def("sortButtons"));
        y = sw(g, y, "minecraft:diamond", "live:screen:inv2:sharpItems", L.t("Sharp Inventory Icons"), L.t("Draws inventory items at your screen's resolution, like Bedrock"), ZPrefs.sharpItems, () -> ZPrefs.sharpItems = !ZPrefs.sharpItems, ZPrefs.def("sharpItems"));
        y = section(g, y, L.t("Creative"));
        need(!ZPrefs.invMenu, L.t("Needs “Orevista inventory”"));
        y = sw(g, y, "minecraft:command_block", "live:screen:inv2:creativeBedrock", L.t("Bedrock Order and Groups in Creative"), L.t("Items in the same order as Bedrock, with groups that open with +. If you turn it off, the Java order is used"), ZPrefs.creativeBedrock, () -> ZPrefs.creativeBedrock = !ZPrefs.creativeBedrock, ZPrefs.def("creativeBedrock"));
        return y;
    }

   private int pBlocks(GuiGraphicsExtractor g, int y) {
        y = sw(g, y, "minecraft:chest", "live:screen:chest:chestMenu", L.t("Orevista Chests"), L.t("Bedrock's chest screen for chests, large chests, barrels, ender chests and shulker boxes (turn it off to use Java's)"), ZPrefs.chestMenu, () -> ZPrefs.chestMenu = !ZPrefs.chestMenu, ZPrefs.def("chestMenu"));
        y = sw(g, y, "minecraft:crafting_table", "live:screen:blktable:tableMenu", L.t("Orevista Crafting Table"), L.t("The Bedrock crafting table with the 3 x 3 grid (if you turn it off, the Java one is used)"), ZPrefs.tableMenu, () -> ZPrefs.tableMenu = !ZPrefs.tableMenu, ZPrefs.def("tableMenu"));
        y = sw(g, y, "minecraft:furnace", "live:screen:blkfurnace:furnaceMenu", L.t("Orevista furnaces"), L.t("Bedrock's furnace, blast furnace and smoker, with their recipe book (turn it off to get Java's)"), ZPrefs.furnaceMenu, () -> ZPrefs.furnaceMenu = !ZPrefs.furnaceMenu, ZPrefs.def("furnaceMenu"));
        y = sw(g, y, "minecraft:anvil", "live:screen:blkanvil:anvilMenu", L.t("Orevista anvil"), L.t("Bedrock's anvil to repair and rename (turn it off to get Java's)"), ZPrefs.anvilMenu, () -> ZPrefs.anvilMenu = !ZPrefs.anvilMenu, ZPrefs.def("anvilMenu"));
        y = sw(g, y, "minecraft:loom", "live:screen:blkloom:loomMenu", L.t("Orevista loom"), L.t("Bedrock's loom with every pattern on the left (turn it off to get Java's)"), ZPrefs.loomMenu, () -> ZPrefs.loomMenu = !ZPrefs.loomMenu, ZPrefs.def("loomMenu"));
        y = sw(g, y, "minecraft:brewing_stand", "live:screen:blkbrew:brewMenu", L.t("Orevista brewing stand"), L.t("Bedrock's brewing stand with its pipes and bubbles (turn it off to get Java's)"), ZPrefs.brewMenu, () -> ZPrefs.brewMenu = !ZPrefs.brewMenu, ZPrefs.def("brewMenu"));
        y = sw(g, y, "minecraft:smithing_table", "live:screen:blksmith:smithMenu", L.t("Orevista smithing table"), L.t("Bedrock's smithing table with the armor stand (turn it off to get Java's)"), ZPrefs.smithMenu, () -> ZPrefs.smithMenu = !ZPrefs.smithMenu, ZPrefs.def("smithMenu"));
        y = sw(g, y, "minecraft:enchanting_table", "live:screen:blkenchant:enchantMenu", L.t("Orevista Enchanting Table"), L.t("The Bedrock enchanting table: pick the enchantment and confirm with the arrow (if you turn it off, the Java one is used)"), ZPrefs.enchantMenu, () -> ZPrefs.enchantMenu = !ZPrefs.enchantMenu, ZPrefs.def("enchantMenu"));
        y = sw(g, y, "minecraft:crafter", "live:screen:blkcrafter:crafterMenu", L.t("Orevista crafter"), L.t("Bedrock's crafter: its 3 x 3 grid (click an empty slot to turn it off), the redstone arrow and what it will craft (off: Java's)"), ZPrefs.crafterMenu, () -> ZPrefs.crafterMenu = !ZPrefs.crafterMenu, ZPrefs.def("crafterMenu"));
        y = sw(g, y, "minecraft:stonecutter", "live:screen:blkcutter:cutterMenu", L.t("Orevista stonecutter"), L.t("Bedrock's stonecutter with everything you can cut in a list on the left (off: Java's)"), ZPrefs.cutterMenu, () -> ZPrefs.cutterMenu = !ZPrefs.cutterMenu, ZPrefs.def("cutterMenu"));
        y = sw(g, y, "minecraft:grindstone", "live:screen:blkgrind:grindMenu", L.t("Orevista grindstone"), L.t("Bedrock's grindstone to repair and disenchant (off: Java's)"), ZPrefs.grindMenu, () -> ZPrefs.grindMenu = !ZPrefs.grindMenu, ZPrefs.def("grindMenu"));
        y = sw(g, y, "minecraft:cartography_table", "live:screen:blkcarto:cartoMenu", L.t("Orevista cartography table"), L.t("Bedrock's cartography table with the map shown big and what you are doing: copy, zoom out or lock (off: Java's)"), ZPrefs.cartoMenu, () -> ZPrefs.cartoMenu = !ZPrefs.cartoMenu, ZPrefs.def("cartoMenu"));
        y = sw(g, y, "minecraft:hopper", "live:screen:blkhopper:hopperMenu", L.t("Orevista hopper"), L.t("Bedrock's hopper: its 5 slots with your inventory below (off: Java's)"), ZPrefs.hopperMenu, () -> ZPrefs.hopperMenu = !ZPrefs.hopperMenu, ZPrefs.def("hopperMenu"));
        y = sw(g, y, "minecraft:dispenser", "live:screen:blkdispenser:dispenserMenu", L.t("Orevista dispenser and dropper"), L.t("Bedrock's dispenser and dropper with their 3 x 3 grid in the middle (off: Java's)"), ZPrefs.dispenserMenu, () -> ZPrefs.dispenserMenu = !ZPrefs.dispenserMenu, ZPrefs.def("dispenserMenu"));
        y = sw(g, y, "minecraft:beacon", "live:screen:blkbeacon:beaconMenu", L.t("Orevista beacon"), L.t("Bedrock's beacon: primary and secondary power buttons, what pays for it and the confirm / cancel buttons (off: Java's)"), ZPrefs.beaconMenu, () -> ZPrefs.beaconMenu = !ZPrefs.beaconMenu, ZPrefs.def("beaconMenu"));
        y = sw(g, y, "minecraft:emerald", "live:screen:blktrade:tradeMenu", L.t("Orevista villager trading"), L.t("Bedrock's trading: offers by level (red when you can't afford them), the villager's experience bar and the Trade button (off: Java's)"), ZPrefs.tradeMenu, () -> ZPrefs.tradeMenu = !ZPrefs.tradeMenu, ZPrefs.def("tradeMenu"));
        y = sw(g, y, "minecraft:saddle", "live:screen:blkmount:mountMenu", L.t("Orevista horses and llamas"), L.t("Bedrock's inventory for horses, donkeys, mules, llamas and nautiluses: saddle, armor or carpet, the animal and its chest (off: Java's)"), ZPrefs.mountMenu, () -> ZPrefs.mountMenu = !ZPrefs.mountMenu, ZPrefs.def("mountMenu"));
        y = sw(g, y, "minecraft:oak_sign", "live:screen:blksign:signMenu", L.t("Orevista signs"), L.t("Writing on a sign like Bedrock: the big sign in the middle, no title or Done button, with the green cursor (off: Java's)"), ZPrefs.signMenu, () -> ZPrefs.signMenu = !ZPrefs.signMenu, ZPrefs.def("signMenu"));
        y = sw(g, y, "minecraft:command_block", "live:screen:blkcommand:commandMenu", L.t("Orevista command block"), L.t("Bedrock's command block screen: type, condition and redstone on the left, the command, output and a summary on the right, and the full editor (off: Java's)"), ZPrefs.commandMenu, () -> ZPrefs.commandMenu = !ZPrefs.commandMenu, ZPrefs.def("commandMenu"));
        y = sw(g, y, "minecraft:structure_block", "live:screen:blkstructure:structureMenu", L.t("Orevista structure block"), L.t("Bedrock's structure block: settings on the left, the area's 3D view with its frame and axes on the right (drag it to turn and tilt it) and Save, Load and Reset below (off: Java's)"), ZPrefs.structureMenu, () -> ZPrefs.structureMenu = !ZPrefs.structureMenu, ZPrefs.def("structureMenu"));
        y = sw(g, y, "minecraft:red_bed", "live:screen:blkbed:bedMenu", L.t("Orevista bed"), L.t("Bedrock's sleeping screen: the world unblurred, “Sleeping through this night” at the top and a Leave Bed button; T or / open the chat without leaving the bed (turn it off for Java's)"), ZPrefs.bedMenu, () -> ZPrefs.bedMenu = !ZPrefs.bedMenu, ZPrefs.def("bedMenu"));
        y = sw(g, y, "minecraft:grass_block", "live:screen:blkworld:worldMenu", L.t("Orevista world settings"), L.t("Bedrock's world settings while you play (Settings > Edit World): game modes, difficulty, cheats and world rules, applied instantly (turn it off for Java's)"), ZPrefs.worldMenu, () -> ZPrefs.worldMenu = !ZPrefs.worldMenu, ZPrefs.def("worldMenu"));
        y = sw(g, y, "minecraft:iron_sword", "live:screen:blkgamemode:gamemodeMenu", L.t("Orevista game mode switcher"), L.t("F3 + F4 in Bedrock's style: a dark panel, buttons with each mode's item, the chosen one green and the key to go to the next one (turn it off for Java's)"), ZPrefs.gamemodeMenu, () -> ZPrefs.gamemodeMenu = !ZPrefs.gamemodeMenu, ZPrefs.def("gamemodeMenu"));
        y = sw(g, y, "minecraft:lectern", "live:screen:blkbook:bookMenu", L.t("Orevista books and lectern"), L.t("Bedrock's open book with two pages at once, to read, write and sign books and for the lectern (off: Java's)"), ZPrefs.bookMenu, () -> ZPrefs.bookMenu = !ZPrefs.bookMenu, ZPrefs.def("bookMenu"));
        y = section(g, y, L.t("Entities"));
        y = sw(g, y, "minecraft:armor_stand", "live:armorstand", L.t("Bedrock armor stands"), L.t("With arms, and crouching and using them cycles through Bedrock's 13 poses (turn it off to get Java's)"), ZPrefs.armorStandBedrock, () -> ZPrefs.armorStandBedrock = !ZPrefs.armorStandBedrock, ZPrefs.def("armorStandBedrock"));
        return y;
    }

   private int pChat(GuiGraphicsExtractor var1, int var2) {
      var2 = this.sw(
         var1,
         var2,
         "minecraft:writable_book",
         "live:screen:chat:menuChat",
         L.t("Orevista Chat"),
         L.t("The Bedrock \"Chat and Commands\" window and the chat at the top left"),
         ZPrefs.menuChat,
         () -> ZPrefs.menuChat = !ZPrefs.menuChat,
         ZPrefs.def("menuChat")
      );
      var2 = this.sw(
         var1,
         var2,
         "minecraft:oak_sign",
         "live:chatkey",
         L.t("Enter Opens Chat"),
         L.t("Like in Bedrock. The T key still works"),
         ZPrefs.chatEnter,
         () -> ZPrefs.chatEnter = !ZPrefs.chatEnter,
         ZPrefs.def("chatEnter")
      );
      return this.sw(
         var1,
         var2,
         "minecraft:spyglass",
         "live:screen:chat:menuChat",
         ZChatInput.smallTitle(),
         ZChatInput.smallDesc(),
         ZChatInput.smallChat(),
         ZChatInput.smallToggle()
      );
   }

   private int pDeath(GuiGraphicsExtractor g, int y) {
        y = sw(g, y, "minecraft:totem_of_undying", "live:screen:death:deathMenu", L.t("Bedrock Death Screen"), L.t("When you die, Bedrock's screen shows: \"YOU DIED!\", the cause, and the Respawn and Game Menu buttons. If you turn this off, Java's shows"), ZPrefs.deathMenu, () -> ZPrefs.deathMenu = !ZPrefs.deathMenu, ZPrefs.def("deathMenu"));
        y = sw(g, y, "minecraft:spyglass", "live:deathcam", L.t("Bedrock Style Death Camera"), L.t("When you die, the camera switches to third person and slowly drifts away from your character up to a limit; when you respawn it goes back to how you had it"), ZPrefs.deathCam, () -> ZPrefs.deathCam = !ZPrefs.deathCam, ZPrefs.def("deathCam"));
        y = section(g, y, L.t("Screenshots"));
        y = sw(g, y, "minecraft:painting", "live:shot", L.t("Bedrock Style Screenshots"), L.t("When you take a screenshot (F2 or the camera button in the pause menu) the screen flashes white and Bedrock's notice shows at the top. The pause menu's camera takes the screenshot; the gallery is in Profile"), ZPrefs.shotFx, () -> ZPrefs.shotFx = !ZPrefs.shotFx, ZPrefs.def("shotFx"));
        return y;
    }

   private int pStyle(GuiGraphicsExtractor var1, int var2) {
      var2 = this.section(var1, var2, L.t("General look"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:spyglass",
         null,
         L.t("Same Size on Every Screen"),
         L.t(
            "Like Bedrock, Bedrocky's menus look the same on any monitor (1080p, 2K, 4K...): while they are open they use the GUI scale closest to Bedrock's, whatever scale you set in Minecraft. The HUD and other mods' menus keep your scale. If you turn it off, the menus use your scale and may look bigger, smaller or with thinner borders"
         ),
         ZPrefs.bedrockScale,
         () -> {
            ZPrefs.bedrockScale = !ZPrefs.bedrockScale;
            this.minecraft.execute(ZScale::check);
         },
         ZPrefs.def("bedrockScale")
      );
      var2 = this.sw(
         var1,
         var2,
         "minecraft:comparator",
         "live:screen:settings:menuSettings",
         L.t("Settings Visual Style"),
         L.t("Minecraft settings in the Bedrock style, with settings search"),
         ZPrefs.menuSettings,
         () -> ZPrefs.menuSettings = !ZPrefs.menuSettings,
         ZPrefs.def("menuSettings")
      );
      var2 = this.sw(
         var1,
         var2,
         "minecraft:feather",
         "live:slide",
         L.t("Menu Opening Animation"),
         L.t("Like Bedrock: a new menu slides in from the right, and going back slides it out to the right"),
         ZPrefs.menuSlide,
         () -> ZPrefs.menuSlide = !ZPrefs.menuSlide,
         ZPrefs.def("menuSlide")
      );
      var2 = this.sw(
         var1,
         var2,
         "minecraft:oak_hanging_sign",
         "live:screen:settings:tenTitles",
         L.t("Bedrock font in titles"),
         L.t("The titles at the top (Your profile, Social...) in Bedrock's Minecraft Ten font. Turn it off and they use the normal font"),
         ZPrefs.tenTitles,
         () -> ZPrefs.tenTitles = !ZPrefs.tenTitles,
         ZPrefs.def("tenTitles")
      );
      var2 = this.sw(
         var1,
         var2,
         "minecraft:painting",
         "live:screen:zsettings:bedrockTextures",
         L.t("Textures from Your Minecraft Bedrock"),
         L.t("Uses the borders, tabs and icons from your installed Bedrock. If you turn it off (or don't have Bedrock), Orevista uses its own drawings"),
         ZPrefs.bedrockTextures,
         () -> ZPrefs.bedrockTextures = !ZPrefs.bedrockTextures,
         ZPrefs.def("bedrockTextures")
      );
      var2 = this.row(
         var1,
         var2,
         "minecraft:stone_button",
         "live:screen:javaopts:cfg.bedrockButtons",
         L.t("Bedrock-Style Buttons"),
         L.t("Uses Bedrock buttons on Minecraft screens that Orevista doesn't replace"),
         this.cb("bedrockButtons", true),
         this.cflip("bedrockButtons", true),
         true
      );
      var2 = this.row(
         var1,
         var2,
         "minecraft:paper",
         "live:title:cfg.hideEditionBranding",
         L.t("Hide Edition Text"),
         L.t("Removes the \"Java Edition\" text from screens"),
         this.cb("hideEditionBranding", false),
         this.cflip("hideEditionBranding", false),
         false
      );
      var2 = this.section(var1, var2, L.t("Other mods"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:redstone",
         "live:screen:javaopts:modStyle",
         L.t("Bedrock Style in Other Mods' Menus"),
         L.t(
            "Bedrocky restyles other mods' menus: Bedrock textures on their buttons, text boxes, sliders, checkboxes and bars, plus Bedrocky's own versions of the Mods list, Sodium video settings, Iris shader packs, ViaFabricPlus and Inventory Profiles Next screens. Off by default. To leave one mod out of the textures, write its id in modStyleExclude in config/orevista/ajustes.properties"
         ),
         ZPrefs.modStyle,
         () -> ZPrefs.modStyle = !ZPrefs.modStyle,
         ZPrefs.def("modStyle")
      );
      var2 = this.sw(
         var1,
         var2,
         "minecraft:piston",
         "live:screen:mods:menuMods",
         L.t("Orevista Mod Manager"),
         L.t("Bedrock-style mod list with their settings. If you turn it off and have Mod Menu installed, Mod Menu opens instead"),
         ZPrefs.menuMods,
         () -> ZPrefs.menuMods = !ZPrefs.menuMods,
         ZPrefs.def("menuMods")
      );
      this.need(!ZSpatial.loaded(), L.t("Needs the Spatial GUI mod installed"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:item_frame",
         "live:screen:spatial:spatialCompat",
         L.t("Spatial GUI Compatibility"),
         L.t(
            "Bedrocky's inventory, tables, chests, furnaces and other screens appear on Spatial GUI's 3D panel, just like Java's, following its \"Inventory\" and \"Containers\" switches and its screen lists. On the panel there is no dark background or slide-up animation, Spatial GUI sets the size, and the info boxes hide with the HUD. If you turn it off, Spatial GUI won't use Bedrocky's screens"
         ),
         ZPrefs.spatialCompat,
         () -> ZPrefs.spatialCompat = !ZPrefs.spatialCompat,
         ZPrefs.def("spatialCompat")
      );
      this.need(
         !FabricLoader.getInstance().isModLoaded("shouldersurfing") || !FabricLoader.getInstance().isModLoaded("iris"),
         L.t("Needs Shoulder Surfing (or Shoulders and Beyond) and Iris installed")
      );
      var2 = this.sw(
         var1,
         var2,
         "minecraft:spyglass",
         null,
         L.t("Shoulder Surfing + Iris fix"),
         L.t(
            "Shoulder Surfing and Shoulders and Beyond close the game at startup with Iris 1.12.3 because of a mistake when they register the enchantment glint with the shadows. Bedrocky fixes it so both work together. It applies when the game starts"
         ),
         ZPrefs.shoulderIrisFix,
         () -> ZPrefs.shoulderIrisFix = !ZPrefs.shoulderIrisFix,
         ZPrefs.def("shoulderIrisFix")
      );
      if (FabricLoader.getInstance().isModLoaded("kangetsu") && FabricLoader.getInstance().isModLoaded("ans")) {
         boolean flag = false;
      } else {
         boolean flag1 = true;
      }

      L.t("Needs Kangetsu Visuals and Actions & Stuff installed");
      var2 = ZSkinType.skipRow(
         this,
         var1,
         var2,
         "minecraft:leather_helmet",
         null,
         L.t("Kangetsu cosmetics with Actions & Stuff"),
         L.t(
            "Actions & Stuff replaces the player model with its own, so Kangetsu Visuals cosmetics and capes didn't show. Bedrocky draws them on Actions & Stuff's animated model: hats, wings, auras, effects and the cape chosen in Kangetsu. Changes show right away"
         ),
         ZPrefs.kangetsuBridge,
         () -> ZPrefs.kangetsuBridge = !ZPrefs.kangetsuBridge,
         ZPrefs.def("kangetsuBridge")
      );
      var2 = this.section(var1, var2, L.t("Packs and graphics"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:crafting_table",
         null,
         L.t("Immersive Interfaces compatibility"),
         L.t(
            "When the Immersive Interfaces resource pack is on, the inventory, tables, furnaces, chests, villagers, books and the hotbar use Java's screens so the pack shows, without turning off Bedrocky's switches one by one. Menus the pack does not change (title, pause, settings...) stay Bedrock's. Remove the pack and Bedrocky's screens come back"
         ),
         ZPrefs.immersiveCompat,
         () -> ZPrefs.immersiveCompat = !ZPrefs.immersiveCompat,
         ZPrefs.def("immersiveCompat")
      );
      var2 = this.sw(
         var1,
         var2,
         "minecraft:bookshelf",
         "live:screen:packs:packsMenu",
         L.t("Bedrock Style Resource Packs"),
         L.t(
            "The resource packs screen is shown like Bedrock's \"Global Resources\": Active, My Packs and Get More Packs, with icons, size and order. If you turn this off, the normal Java screen shows"
         ),
         ZPrefs.packsMenu,
         () -> ZPrefs.packsMenu = !ZPrefs.packsMenu,
         ZPrefs.def("packsMenu")
      );
      this.need(!ZPrefs.packsMenu, L.t("Needs “Bedrock-style resource packs”"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:red_dye",
         "live:screen:zpacks:packRedDots",
         L.t("Red dot on turned-off packs"),
         L.t(
            "In the resource pack list, active packs get a green dot and turned-off ones a red dot, so you can tell them apart at a glance. If you turn this off, only active packs get a dot"
         ),
         ZPrefs.packRedDots,
         () -> ZPrefs.packRedDots = !ZPrefs.packRedDots,
         ZPrefs.def("packRedDots")
      );
      this.need(!FabricLoader.getInstance().isModLoaded("iris"), L.t("Needs the Iris mod installed"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:amethyst_shard",
         null,
         L.t("Bedrock Style Iris Shaders"),
         L.t(
            "If you have Iris, its shader screen (Shader Packs) is shown in Bedrock style: turn shaders on or off, pick a pack, its settings and the folder. If you turn this off, Iris' normal screen shows"
         ),
         ZPrefs.irisMenu,
         () -> ZPrefs.irisMenu = !ZPrefs.irisMenu,
         ZPrefs.def("irisMenu")
      );
      this.need(!FabricLoader.getInstance().isModLoaded("sodium"), L.t("Needs the Sodium mod installed"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:glass",
         "live:screen:sodium:sodiumMenu",
         L.t("Bedrock Style Sodium Video Settings"),
         L.t(
            "If you have Sodium, its video settings (and the Iris and Sodium Extra pages) are shown in Bedrock style. If you turn this off, Sodium's normal screen shows"
         ),
         ZPrefs.sodiumMenu,
         () -> ZPrefs.sodiumMenu = !ZPrefs.sodiumMenu,
         ZPrefs.def("sodiumMenu")
      );
      this.need(!FabricLoader.getInstance().isModLoaded("resolutionscaler"), L.t("Needs the NeoGGTU mod installed"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:ender_eye",
         null,
         L.t("GGTU settings button"),
         L.t(
            "NeoGGTU only opens its settings from Mod Menu. With this on, a “GGTU settings” button shows right below so you can change upscaling, quality and frame generation without installing Mod Menu"
         ),
         ZPrefs.ggtuButton,
         () -> ZPrefs.ggtuButton = !ZPrefs.ggtuButton,
         ZPrefs.def("ggtuButton")
      );
      if (ZPrefs.ggtuButton && FabricLoader.getInstance().isModLoaded("resolutionscaler")) {
         var2 = this.buttonRow(
            var1,
            var2,
            "minecraft:ender_eye",
            L.t("GGTU settings"),
            L.t("NeoGGTU's upscaling, quality, sharpness and frame generation"),
            L.t("Open"),
            1,
            () -> {
               this.saveAll();
               Screen screen = ggtuScreen(this);
               if (screen != null) {
                  this.minecraft.gui.setScreen(screen);
               }
            }
         );
      }

      this.need(
         !FabricLoader.getInstance().isModLoaded("sodium") || !ZPrefs.sodiumMenu, L.t("Needs Sodium and “Bedrock-style Sodium video settings”")
      );
      return this.sw(
         var1,
         var2,
         "minecraft:item_frame",
         "live:screen:zsodium:sodiumIcons",
         L.t("Sodium Page Icons"),
         L.t(
            "In Sodium's video settings, each page gets its own Bedrock icon and each mod (Sodium, Iris, Sodium Extra...) shows its logo. If you turn it off, every page uses the same icon"
         ),
         ZPrefs.sodiumIcons,
         () -> ZPrefs.sodiumIcons = !ZPrefs.sodiumIcons,
         ZPrefs.def("sodiumIcons")
      );
   }

   private int pXbox(GuiGraphicsExtractor g, int y) {
        if (!XboxLive.enabled()) return y;   // no Xbox sign-in in this build (also out of the search)
        y = sw(g, y, "minecraft:emerald", "live:xboxprompt", L.t("Xbox Sign-In Prompt"), L.t("When the game opens without a session, offers to connect your Xbox account"), ZPrefs.xboxPrompt, () -> ZPrefs.xboxPrompt = !ZPrefs.xboxPrompt, ZPrefs.def("xboxPrompt"));
        y = row(g, y, "minecraft:lime_dye", "live:xboxauto", L.t("Connect to Xbox on Startup"), L.t("Resumes your Xbox session when the game opens to load friends, achievements and your gamertag without opening Social"), ZPrefs.xboxAuto, pflip(() -> ZPrefs.xboxAuto = !ZPrefs.xboxAuto), ZPrefs.def("xboxAuto"));
        return y;
    }

   private int hud(GuiGraphicsExtractor g, int y) {
        y = sw(g, y, "minecraft:golden_apple", "live:hud:hotbar", L.t("Orevista Hotbar"), L.t("The Bedrock hotbar and the item name in a box"), ZPrefs.hotbar, () -> ZPrefs.hotbar = !ZPrefs.hotbar, ZPrefs.def("hotbar"));
        sliderImg = "live:hud:offset";
        y = intRow(g, y, L.t("Hotbar Height"), L.t("Moves the hotbar up or down"), "hudOffsetY", 0, -10, 40, "", false);
        y = sw(g, y, "minecraft:oak_planks", "live:hud:toast", L.t("Orevista pop-ups"), L.t("The pop-ups in the top right like Bedrock (new recipes, advancements and game messages): a dark box with a grey border against the corner, the item and two lines of text"), ZPrefs.toastMenu, () -> ZPrefs.toastMenu = !ZPrefs.toastMenu, ZPrefs.def("toastMenu"));
        y = section(g, y, L.t("Fading"));
        boolean fade = cb("hudFade", true);
        y = row(g, y, "minecraft:glass_pane", "live:hud:fade", L.t("Fade HUD When Idle"), L.t("The HUD becomes transparent when you're idle, like in Bedrock"), fade, cflip("hudFade", true), (Boolean) true);
        sliderImg = fade ? "live:hud:delay" : null;
        y = intRow(g, y, L.t("Fade Delay"), L.t("Seconds of inactivity before fading"), "hudFadeSeconds", 5, 1, 30, L.t(" s"), !fade);
        sliderImg = fade ? "live:hud:opacity" : null;
        y = intRow(g, y, L.t("Faded Opacity"), L.t("How visible the faded HUD stays"), "hudOpacity", 50, 10, 100, "%", !fade);
        return y;
    }

   private int info(GuiGraphicsExtractor g, int y) {
        ZInfoHud.load();
        String[] ic = { "minecraft:compass", "minecraft:recovery_compass", "minecraft:redstone_torch", "minecraft:clock" };
        String[] tt = { L.t("Show coordinates"), L.t("Show Direction"), L.t("Show FPS"), L.t("Show days played") };
        String[] dd = { L.t("Your position in the corner of the screen"), L.t("Which way you're facing (north, south, east, west)"), L.t("Frames per second"), L.t("How many days have passed in the world") };
        for (int i = 0; i < 4; i++) {
            final int k = i;
            rowChanged = ZInfoHud.on[i] != (k == 0) || ZInfoHud.pos[i] != null;
            rowReset = () -> { ZInfoHud.on[k] = k == 0; ZInfoHud.pos[k] = null; ZInfoHud.save(); };
            y = row(g, y, ic[i], "live:info:" + ZInfoHud.IDS[i], tt[i], dd[i], ZInfoHud.on[i], () -> { ZInfoHud.on[k] = !ZInfoHud.on[k]; ZInfoHud.save(); }, (Boolean) (k == 0));
        }
        y = section(g, y, L.t("Format"));
        y = row(g, y, "minecraft:map", "live:info:coordsfmt", L.t("Coordinates as numbers only"), L.t("Shows \"128, 64, -245\" without the word \"Position:\""), ZInfoHud.coordsPlain, () -> { ZInfoHud.coordsPlain = !ZInfoHud.coordsPlain; ZInfoHud.save(); }, (Boolean) false);
        y = row(g, y, "minecraft:clock", "live:info:daysfmt", L.t("Days as \"Day 1\""), L.t("Shows \"Day 3\" instead of \"Days played: 3\""), ZInfoHud.daysShort, () -> { ZInfoHud.daysShort = !ZInfoHud.daysShort; ZInfoHud.save(); }, (Boolean) false);
        y = section(g, y, L.t("Position"));
        y = row(g, y, "minecraft:item_frame", "live:info:right", L.t("On the Right Side"), L.t("Texts you haven't moved go in a column on the right instead of the left"), cb("overlayRight", false), cflip("overlayRight", false), (Boolean) false);
        sliderImg = "live:info:y";
        y = intRow(g, y, L.t("Vertical Position"), L.t("Height of the column of texts you haven't moved"), "overlayY", 20, 0, 60, "%", false);
        boolean moved = false; for (int i = 0; i < 4; i++) moved |= ZInfoHud.pos[i] != null;
        buttonImg = "live:info:all";
        y = buttonRow(g, y, "minecraft:item_frame", L.t("Reset positions"), L.t("Puts every text back in the column"), L.t("Reset"), 0, () -> { for (int i = 0; i < 4; i++) ZInfoHud.pos[i] = null; ZInfoHud.save(); });
        return y;
    }

   /** NeoGGTU's own settings screen (it only offers it through Mod Menu). */
    private static Screen ggtuScreen(Screen parent) {
        try {
            return (Screen) Class.forName("com.maxim.resolutionscaler.client.TemporalUpscalerConfigScreen").getMethod("create", Screen.class).invoke(null, parent);
        } catch (Throwable t) { System.out.println("[Orevista] GGTU settings failed: " + t); return null; }
    }

   private int wardrobe(GuiGraphicsExtractor var1, int var2) {
      this.buttonImg = "live:screen:wardrobe";
      if (this.filter.isBlank()) {
         var2 = this.buttonRow(var1, var2, "minecraft:leather_chestplate", L.t("Open the Dressing Room"), L.t("Skins, emotes and capes"), L.t("Open"), 1, () -> {
            this.saveAll();
            this.minecraft.gui.setScreen(new ZWardrobe(this));
         });
      }

      this.need(!FabricLoader.getInstance().isModLoaded("quickskin"), L.t("Needs the Quick Skin mod installed"));
      var2 = this.sw(
         var1,
         var2,
         "minecraft:armor_stand",
         null,
         L.t("The Dressing Room button opens Quick Skin"),
         L.t(
            "The “Dressing Room” button in the pause menu, the title screen, the store and the profile opens Quick Skin's menu instead of Bedrocky's Dressing Room. Turn it off to go back to Bedrocky's Dressing Room. The “Open the Dressing Room” button in these settings always opens Bedrocky's"
         ),
         ZPrefs.quickSkinWardrobe,
         () -> ZPrefs.quickSkinWardrobe = !ZPrefs.quickSkinWardrobe,
         ZPrefs.def("quickSkinWardrobe")
      );
      var2 = this.section(var1, var2, L.t("Emotes"));
      var2 = this.row(
         var1,
         var2,
         "minecraft:goat_horn",
         "live:emotekey",
         L.t("B Key for Emotes"),
         L.t("Press B while playing to open the emote wheel and pick with 1, 2, 3 and 4"),
         ZPrefs.emoteKey,
         this.pflip(() -> ZPrefs.emoteKey = !ZPrefs.emoteKey),
         ZPrefs.def("emoteKey")
      );
      var2 = this.row(
         var1,
         var2,
         "minecraft:player_head",
         "live:emotes",
         L.t("See Other Players' Emotes"),
         L.t("Shows the emotes other players with Orevista make"),
         ZPrefs.othersEmotes,
         this.pflip(() -> ZPrefs.othersEmotes = !ZPrefs.othersEmotes),
         ZPrefs.def("othersEmotes")
      );
      var2 = this.section(var1, var2, L.t("Capes"));
      var2 = this.row(
         var1,
         var2,
         "minecraft:elytra",
         "live:capeshare",
         L.t("Share My Custom Cape"),
         L.t("Sends your PNG cape to other players with Orevista"),
         ZPrefs.shareCape,
         this.pflip(() -> {
            ZPrefs.shareCape = !ZPrefs.shareCape;
            ZCapes.resync();
         }),
         ZPrefs.def("shareCape")
      );
      var2 = this.row(
         var1,
         var2,
         "minecraft:white_banner",
         "live:capeothers",
         L.t("See Others' Custom Capes"),
         L.t("Shows other players' PNG capes"),
         ZPrefs.othersCapes,
         this.pflip(() -> ZPrefs.othersCapes = !ZPrefs.othersCapes),
         ZPrefs.def("othersCapes")
      );
      return this.buttonRow(var1, var2, "minecraft:emerald", "Delete all Minecoins", "Sets your Minecoins back to 0", "Delete", 0, ZBundle.clearCoins());
   }

   private int about(GuiGraphicsExtractor var1, int var2) {
      var2 += this.sp;
      int i = Math.round(this.H * 0.16F);
      KxFx.fill(var1, this.cx0 - 1, var2 - 1, this.cx0 + i + 1, var2 + i + 1, -14803426);
      ZPlay.drawTexture(var1, ICON, this.cx0, var2, i, i);
      float f = this.cx0 + i + this.W * 0.02F;
      float f1 = this.cx1 - f;
      String s = "";

      try {
         s = FabricLoader.getInstance().getModContainer("orevista").map(var0 -> var0.getMetadata().getVersion().getFriendlyString()).orElse("");
      } catch (Throwable throwable) {
      }

      ZText.fit(var1, this.font(), L.t("Orevista"), f, var2 + i * 0.22F, f1, this.ts * 1.6F, -1, false, true);
      this.fit(var1, s.isEmpty() ? "" : L.t("Version ") + s, f, var2 + i * 0.55F, f1, this.ts, -3092012, false);
      this.fit(var1, L.t("Minecraft Bedrock Edition menus in Java Edition"), f, var2 + i * 0.82F, f1, this.ts, -5197648, false);
      var2 += i + this.sp;
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.desc(
         var1,
         L.t(
            "Orevista doesn't include Mojang files: Bedrock images are loaded from your Minecraft Bedrock installation if you have it; otherwise its own drawings are used."
         ),
         var2,
         this.cx1 - this.cx0
      );
      var2 += Math.round(this.sp * 0.5F);
      var2 = this.desc(
         var1, L.t("All rights reserved. Not an official Minecraft product and not approved by Mojang or Microsoft."), var2, this.cx1 - this.cx0
      );
      var2 += Math.round(this.sp * 0.5F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 = this.buttonRow(
         var1,
         var2,
         "minecraft:barrel",
         L.t("Settings Folder"),
         L.t("Opens the folder where Orevista keeps its settings, skins and capes"),
         L.t("Open"),
         0,
         () -> {
            if (!ZPrefs.openFolder(new File("config/orevista"))) {
               this.say(L.t("Couldn't open the folder"));
            }
         }
      );
      if (!this.confirmReset) {
         var2 = this.buttonRow(
            var1,
            var2,
            "minecraft:tnt",
            L.t("Reset Settings"),
            L.t("Puts every Orevista option back to its default"),
            L.t("Reset"),
            2,
            () -> this.confirmReset = true
         );
      } else {
         var2 = this.buttonRow(
            var1,
            var2,
            "minecraft:tnt",
            L.t("Are you sure?"),
            L.t("All options on this screen will be reset. Your skins, emotes and capes won't be deleted."),
            L.t("Yes, Reset"),
            2,
            this::reset
         );
      }

      return var2;
   }

   private void reset() {
        confirmReset = false;
        String[] on = { "animations", "showCoordinates", "bedrockLoadingScreen",
                "containerAnimation", "slotHighlight", "bedrockButtons", "hudFade" };
        String[] off = { "hideEditionBranding", "showFps", "showDaysPlayed", "showDirection", "overlayRight" };
        for (String f : on) ZPrefs.cfgSet(f, true);
        for (String f : off) ZPrefs.cfgSet(f, false);
        ZPrefs.cfgSet("hudFadeSeconds", 5); ZPrefs.cfgSet("hudOpacity", 50); ZPrefs.cfgSet("hudOffsetY", 0); ZPrefs.cfgSet("overlayY", 20);
        ZPrefs.cfgSave();
        ZPrefs.reset();
        dirtyCfg = dirtyPrefs = false;
        say(L.t("Settings reset"));
    }
}
