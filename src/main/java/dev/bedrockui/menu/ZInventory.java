package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

public class ZInventory extends Screen {
   private static final int T_ALL = 0;
   private static final int T_BUILD = 1;
   private static final int T_EQUIP = 2;
   private static final int T_ITEMS = 3;
   private static final int T_NATURE = 4;
   private static final int T_INV = 5;
   private static final String[] TITLES = new String[]{"All items", "Construction", "Equipment", "Items", "Nature", "Inventory"};
   private static final int L_CREATIVE = 0;
   private static final int L_RECIPE = 1;
   private static final int L_SURVIVAL = 2;
   private static int lastTab = 1;
   private static int lastLayout = 1;
   private static int lastRecipeTab = 1;
   private static int lastSurvivalLayout = 1;
   private static boolean craftFilter = false;
   private final List<ZRecipes.Entry> recipes = new ArrayList<>();
   private List<ZRecipes.Entry> allRecipes = new ArrayList<>();
   private int invSig;
   private int recipesSig = Integer.MIN_VALUE;
   private final int[] recipeTabCount = new int[5];
   private String lastView;
   private static final int CRAFT0 = 1;
   private static final int ARMOR0 = 5;
   private static final int OFFHAND = 45;
   private int RESULT = 0;
   private final int furnace;
   private static int lastFurnaceTab = 1;
   private static final String[] FTITLES = new String[]{"All Recipes", "Food", "Items", "Blocks", ""};
   private static final String[] FICON = new String[]{null, "category_icon_food", "category_icon_items", "category_icon_blocks", null};
   private static final String[] FICON_ITEM = new String[]{null, "minecraft:cooked_chicken", "minecraft:gold_ingot", "minecraft:glass", null};
   private int MAIN0 = 9;
   private int HOTBAR0 = 36;
   private final AbstractContainerMenu table;
   private int tab;
   private int layoutMode;
   private boolean creative;
   private int mx;
   private int my;
   private float scroll;
   private final List<ItemStack> items = new ArrayList<>();
   private final List<ZCreative.Group> cellGroup = new ArrayList<>();
   private final List<Boolean> cellOpen = new ArrayList<>();
   private static final Set<String> openGroups = new HashSet<>();
   private boolean keepScroll;
   private String search = "";
   private String builtFor = null;
   private boolean searchFocus;
   private final boolean anvil;
   private final boolean loom;
   private final boolean brew;
   private final boolean smith;
   private final boolean crafter;
   private final boolean cutter;
   private final boolean grind;
   private final boolean carto;
   private float extraH;
   private String rename = "";
   private boolean renameFocus;
   private ItemStack anvilSeen = ItemStack.EMPTY;
   private ItemStack held = ItemStack.EMPTY;
   private boolean dragBar;
   private final List<int[]> boxes = new ArrayList<>();
   private final List<Runnable> actions = new ArrayList<>();
   private static volatile int atlasPx;
   private static int lastAtlas = -1;
   private static int ifBlocks = -1;
   private static int sizeW = -1;
   private static int sizeH = -1;
   private static int sizeCache = 16;
   private static boolean atlasWarned;
   private int gs = 2;
   private float P = 3.0F;
   private float Wu = 485.0F;
   private float Hu = 273.0F;
   private int mxp;
   private int myp;
   private float cx0;
   private float cy0;
   private boolean perfNoItems;
   private ItemStack hovered;
   private String sortTip;
   private ZCreative.Group hoveredGroup;
   static int perfVariant;
   private static final String[] PERF_NAMES = new String[]{
      "everything",
      "no doll",
      "no list items",
      "no inventory items",
      "no slot textures",
      "no crisp items",
      "nothing drawn",
      "everything again"
   };
   private long perfStart;
   private long perfLast;
   private long perfFrames;
   private long perfCpu;
   private long perfFrameSum;
   private Boolean perfOn;
   private static final int[] TAB_ORDER = new int[]{1, 2, 3, 4};
   private static final String[] TAB_ICON = new String[]{null, "icon_recipe_construction", "icon_recipe_equipment", "icon_recipe_item", "icon_recipe_nature"};
   private float[] barGeom;
   private Object stand;
   private static boolean standWarned;
   private ItemStack standShows = ItemStack.EMPTY;
   private static final int[] BUBBLES = new int[]{29, 24, 20, 16, 11, 6, 0};
   private static final Map<String, Object> loomCommon = new TreeMap<>();
   private static final Map<String, ZFriends.Tex> loomIcons = new HashMap<>();
   private ZFriends.Tex loomPreview;
   private String loomPreviewKey;
   private static int loomSeq;
   private static boolean loomWarned;
   private ZFriends.Tex mapTex;
   private String mapKey;
   private static final Map<ItemStack, String> tipText = new WeakHashMap<>();
   private static final Map<Object, Integer> ITEM_CAT = new IdentityHashMap<>();
   private static final Map<String, ItemStack> ICONS = new HashMap<>();
   private boolean buttonDown;
   private long lastClick;
   private static int RIGHT = -1;
   private ZInventory.Hit pressHit;
   private int origin = -1;
   private int lastSlot = -1;
   private long lastSlotAt;
   private boolean qc;
   private int qcButton;
   private int qcStart;
   private final LinkedHashSet<Integer> qcSlots = new LinkedHashSet<>();
   private final ZSlideUp slide = new ZSlideUp();
   private int slideY;

   public ZInventory() { this(null, 0); }

   /** Bedrock's crafting table screen: same layout with the 3 x 3 grid on the right. */
    public ZInventory(AbstractContainerMenu craftingTable) { this(craftingTable, 0); }

   /** kind 0: crafting table (or the inventory when menu is null); 1 furnace, 2 blast furnace, 3 smoker. */
    public ZInventory(AbstractContainerMenu menu, int kind) {
        super(Component.literal(L.t(kind == 1 ? "Furnace" : kind == 2 ? "Blast Furnace" : kind == 3 ? "Smoker" : kind == 4 ? "Repair & Name" : kind == 5 ? "Loom" : kind == 6 ? "Brewing Stand" : kind == 7 ? "Upgrade Gear" : kind == 8 ? "Crafter" : kind == 9 ? "Stonecutter" : kind == 10 ? "Repair & Disenchant" : kind == 11 ? "Cartography Table" : "Inventory")));
        table = menu;
        anvil = menu != null && kind == 4;
        loom = menu != null && kind == 5;
        brew = menu != null && kind == 6;
        smith = menu != null && kind == 7;
        crafter = menu != null && kind == 8;
        cutter = menu != null && kind == 9;
        grind = menu != null && kind == 10;
        carto = menu != null && kind == 11;
        furnace = menu == null || anvil || loom || brew || smith || crafter || cutter || grind || carto ? 0 : kind;
        if (anvil) { MAIN0 = 3; HOTBAR0 = 30; RESULT = 2; }
        // furnace menu: input 0, fuel 1, output 2, main 3-29, hotbar 30-38
        if (table != null) { MAIN0 = furnace > 0 || anvil ? 3 : 10; HOTBAR0 = furnace > 0 || anvil ? 30 : 37; }   // anvil and furnaces: 3 slots before the inventory
        if (loom) { MAIN0 = 4; HOTBAR0 = 31; RESULT = 3; }
        if (brew) { MAIN0 = 5; HOTBAR0 = 32; RESULT = -1; }
        if (smith) { MAIN0 = 4; HOTBAR0 = 31; RESULT = 3; }
        if (crafter) { MAIN0 = 9; HOTBAR0 = 36; RESULT = 45; }   // 3 x 3 grid 0-8, the inventory, then the (look-only) result
        if (cutter) { MAIN0 = 2; HOTBAR0 = 29; RESULT = 1; }
        if (grind || carto) { MAIN0 = 3; HOTBAR0 = 30; RESULT = 2; }
        if (carto) extraH = 55;
        if (furnace > 0) RESULT = 2;
    }

   /** The furnace's Bedrock tab for a result: food, blocks, or other items. */
    private static int furnaceCategory(ItemStack st) {
        try {
            Object food = Class.forName("net.minecraft.core.component.DataComponents").getField("FOOD").get(null);
            for (Method m : st.getClass().getMethods())
                if (m.getName().equals("has") && m.getParameterCount() == 1 && Boolean.TRUE.equals(m.invoke(st, food))) return T_BUILD;
        } catch (Throwable ignored) {}
        try { if (Class.forName("net.minecraft.world.item.BlockItem").isInstance(st.getItem())) return T_ITEMS; } catch (Throwable ignored) {}
        return T_EQUIP;
    }

   private int category(ItemStack st) { return furnace > 0 ? furnaceCategory(st) : itemCategory(st); }

   private float furnaceValue(String method, float def) {
        try {
            Object v = table.getClass().getMethod(method).invoke(table);
            if (v instanceof Number n) return n.floatValue();
            if (v instanceof Boolean b) return b ? 1f : 0f;
        } catch (Throwable ignored) {}
        return def;
    }

   static void setAtlas(int px) { atlasPx = Math.min(px, 96); }

   private static boolean ifResizeUnsafe() {
        if (ifBlocks < 0) {
            ifBlocks = 0;
            try {
                if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("immediatelyfast")) {
                    ifBlocks = 1;   // assume unsafe unless we can read the config and see it is off
                    Object cfg = Class.forName("net.raphimc.immediatelyfast.ImmediatelyFast").getField("config").get(null);
                    if (cfg != null && !cfg.getClass().getField("batch_animated_item_updates").getBoolean(cfg)) ifBlocks = 0;
                }
            } catch (Throwable ignored) {}
        }
        return ifBlocks == 1;
    }

   public static int atlasSizeFor(int vanilla) {
        if (ifResizeUnsafe() || !ZPrefs.sharpItems || perfVariant == 5) return vanilla;   // crash-proof
        // Always the same size, whatever screen is open: the biggest size any Orevista screen shows items at for this
        // window. It only changes when the window changes size (when the game rebuilds the atlas anyway), so it is
        // never rebuilt back and forth, and items are always sharp (the hotbar too, scaled down from it).
        // twice the biggest size shown: the blocks are drawn at double resolution and shrunk with smoothing
        // (GuiRendererAtlasMixin), so their edges are smooth like Bedrock's instead of jagged pixel stairs
        return Math.max(vanilla, Math.min(256, 2 * sharpSize()));
    }

   /** The atlas slot size in use (pixels per item), or -1. */
    public static int atlasSlot() { return lastAtlas; }

   /** Shrinking an item from the atlas: smooth (linear) when it is drawn smaller than it was rendered. */
    public static boolean smoothItems(float atlasPxPerScreenPx) {
        return ZPrefs.sharpItems && !ifResizeUnsafe() && atlasPxPerScreenPx > 1.05f;
    }

   public static boolean atlasChanged(int size) {
        if (size == lastAtlas) return false;
        boolean first = lastAtlas < 0;
        lastAtlas = size;
        return !first;
    }

   /** Pixels per item for this window: the largest of Orevista's inventory, chest, enchanting and pocket layouts. */
    static int sharpSize() {
        try {
            Object w = net.minecraft.client.Minecraft.getInstance().getClass().getMethod("getWindow").invoke(net.minecraft.client.Minecraft.getInstance());
            int wpx = (Integer) w.getClass().getMethod("getWidth").invoke(w), hpx = (Integer) w.getClass().getMethod("getHeight").invoke(w);
            if (wpx != sizeW || hpx != sizeH) {
                sizeW = wpx; sizeH = hpx;
                int a = 16 * Math.max(1, Math.min(hpx / 270, wpx / 346));
                int e = 16 * Math.max(1, Math.round(24 * Math.max(1, Math.min(hpx / 270, wpx / 440)) / 16f));
                sizeCache = Math.min(128, Math.max(a, e));   // capped so the atlas never outgrows the graphics card
            }
        } catch (Throwable ignored) {}
        return sizeCache;
    }

   /** Rebuilding the atlas failed: said once in the log (never every frame); the items keep being drawn. */
    public static void atlasFail(String why) {
        if (atlasWarned) return;
        atlasWarned = true;
        System.out.println("[Orevista/Inventory] item atlas: " + why);
    }

   /** Pixels per item texture pixel for the 24-unit item boxes. */
    private int itemK() { return Math.max(1, Math.round(P)); }

   /** True when the held stack lives on the server (survival, or any container that is not the inventory). */
    private boolean serverHeld() { return table != null || !creative; }

   @Override public boolean isPauseScreen() { return false; }

   @Override
    protected void init() {
        if (slide.closing()) slide.reset();   // back from the encyclopedia: rise again
        LocalPlayer p = minecraft.player;
        creative = p != null && p.hasInfiniteMaterials() && furnace == 0 && !anvil && !loom && !brew && !smith && !crafter && !cutter && !grind && !carto;
        tab = creative ? (lastTab == T_INV ? T_BUILD : lastTab) : furnace >= 2 ? T_ALL : furnace == 1 ? lastFurnaceTab : lastRecipeTab;
        layoutMode = creative ? lastLayout : lastSurvivalLayout;
        if (anvil || brew || smith || crafter || grind || carto) layoutMode = L_SURVIVAL;
        if (loom || cutter) layoutMode = L_RECIPE;
        if (!creative && layoutMode == L_CREATIVE) layoutMode = L_RECIPE;
        rebuildTabs();
        recipesSig = Integer.MIN_VALUE;
        refresh();
    }

   private int guiScale() {
        try {
            Object w = call(minecraft, "getWindow");
            Object v = call(w, "getGuiScale");
            if (v instanceof Number n && n.intValue() > 0) return n.intValue();
        } catch (Throwable ignored) {}
        return 2;
    }

   private void layout() {
        gs = guiScale();
        int wpx = width * gs, hpx = height * gs;
        P = Math.max(1f, Math.min(hpx / 270f, wpx / 346f));   // the same size on every screen (1080p, 1440p, 4K...)
        Wu = wpx / (float) P;
        Hu = hpx / (float) P;
        cx0 = Math.round((Wu - 326) / 2f);
        cy0 = Math.round((Hu - 166 - extraH) / 2f);
    }

   private int px(float u) { return Math.round(u * P); }

   private boolean over(float x0, float y0, float x1, float y1) { return mxp >= px(x0) && mxp < px(x1) && myp >= px(y0) && myp < px(y1); }

   private void fillU(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int col) { g.fill(px(x0), px(y0), px(x1), px(y1), col); }

   private boolean nine(GuiGraphicsExtractor g, String tex, float x0, float y0, float x1, float y1) { return ZBrUi.nine(g, tex, px(x0), px(y0), px(x1) - px(x0), px(y1) - px(y0), P); }

   private boolean image(GuiGraphicsExtractor g, String tex, float x0, float y0, float w, float h) { return ZBrUi.image(g, tex, px(x0), px(y0), px(x0 + w) - px(x0), px(y0 + h) - px(y0)); }

   private void hit(float x0, float y0, float x1, float y1, Runnable r) { boxes.add(new int[] { px(x0), px(y0), px(x1), px(y1) }); actions.add(r); }

   // geometry
    private boolean showList() { return layoutMode != L_SURVIVAL; }

   private boolean showInv() { return layoutMode != L_CREATIVE; }

   private float listX1() { return cx0 + (layoutMode == L_CREATIVE ? 326 : 146); }

   private float invX0() { return layoutMode == L_SURVIVAL ? cx0 + 75 : cx0 + 150; }

   private float toolbarX1() { return layoutMode == L_SURVIVAL ? cx0 + 251 : cx0 + 326; }

   private float toolbarW() { return cutter ? 25 : loom || smith ? 40 : 8 + (creative ? 27 : 0) + 26 + 25 + 4 + 15 + 15 + 6; }

   /** Bedrock's text: one font pixel = one UI unit. */
    private void text(GuiGraphicsExtractor g, String str, float x, float cy, int col, boolean center, boolean shadow) {
        int w = font.width(str);
        g.pose().pushMatrix();
        g.pose().translate(px(center ? x - w / 2f : x), px(cy - 4));
        g.pose().scale(P, P);
        g.text(font, str, 0, 0, col, shadow);
        g.pose().popMatrix();
    }

   private void itemAt(GuiGraphicsExtractor g, ItemStack st, float cx, float cy, float size, boolean decorations) {
        if (st == null || st.isEmpty() || perfNoItems) return;
        int k = Math.max(1, Math.round(size * P / 16f));
        int x = px(cx) - k * 8, y = px(cy) - k * 8;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(k, k);
        g.item(st, 0, 0);
        if (decorations) g.itemDecorations(font, st, 0, 0, "");
        g.pose().popMatrix();
    }

   /** Stack count bottom-right of a cell, white with shadow. */
    private void count(GuiGraphicsExtractor g, ItemStack st, float x1, float y1) {
        if (st == null || st.getCount() <= 1) return;
        String n = String.valueOf(st.getCount());
        text(g, n, x1 - font.width(n), y1 - 4f, 0xFFFFFFFF, false, true);
    }

   // ---------------- render ----------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        // Bedrock dims the world a little behind the inventory ($screen_background_alpha 0.4)
        if (ZSpatial.hooked(this)) return;   // on Spatial GUI's 3D panel: no dark rectangle around it
        g.fill(0, 0, width, height, 0x66000000);
    }

   /** Sort buttons (Inventory Profiles Next's sorts when it is installed, Orevista's own otherwise), right-aligned ending at x1. */
    private void sortButtons(GuiGraphicsExtractor g, float x1, float y0, float size) {
        if (!ZPrefs.sortButtons || minecraft.player == null) return;
        int n = ZSort.buttons();
        float gap = size / 8f, x = x1 - n * size - (n - 1) * gap;
        for (int mode = 0; mode < n; mode++, x += size + gap) {
            boolean hov = over(x, y0, x + size, y0 + size);
            String tex = "recipe_book_button_borderless_light" + (hov ? "hover" : "");
            if (!nine(g, tex, x, y0, x + size, y0 + size)) {
                fillU(g, x, y0, x + size, y0 + size, 0xFF1E1E1E);
                fillU(g, x + 0.5f, y0 + 0.5f, x + size - 0.5f, y0 + size - 0.5f, hov ? 0xFFDCDCDC : 0xFFC6C6C6);
            }
            float is = size * 0.6f, ix = x + (size - is) / 2f, iy = y0 + (size - is) / 2f;
            ZSort.icon(g, mode, px(ix), px(iy), px(ix + is) - px(ix), hov ? 0xFF2A2A2A : 0xFF4C4C4C);
            if (hov) sortTip = ZSort.tip(mode);
            final int m = mode;
            hit(x, y0, x + size, y0 + size, () -> ZSort.run(m, menu(), MAIN0, !serverHeld()));
        }
    }

   private void perfTick(long cpuNs) {
        if (perfOn == null) {   // the file must say "on"
            java.io.File f = new java.io.File("config/orevista/perftest");
            try { perfOn = f.isFile() && java.nio.file.Files.readString(f.toPath()).trim().equalsIgnoreCase("on"); } catch (Throwable t) { perfOn = false; }
        }
        if (!perfOn) return;
        long now = System.nanoTime();
        if (perfStart == 0) { perfStart = now; perfLast = now; perfVariant = 0; return; }
        perfFrameSum += now - perfLast; perfLast = now; perfFrames++; perfCpu += cpuNs;
        int v = (int) ((now - perfStart) / 4_000_000_000L);
        if (v != perfVariant) {
            if (perfFrames > 0 && perfVariant < PERF_NAMES.length)
                System.out.println(String.format(java.util.Locale.ROOT, "[Orevista/Perf] %d %s: %.2f ms per frame (%.0f FPS), Orevista CPU %.2f ms, %d frames",
                    perfVariant, PERF_NAMES[perfVariant], perfFrameSum / 1e6 / perfFrames, 1e9 * perfFrames / Math.max(1, perfFrameSum), perfCpu / 1e6 / perfFrames, perfFrames));
            perfFrames = 0; perfCpu = 0; perfFrameSum = 0;
            perfVariant = v >= PERF_NAMES.length ? -1 : v;
            if (perfVariant < 0) { perfOn = false; perfVariant = 0; System.out.println("[Orevista/Perf] fin"); }
        }
    }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        if (minecraft.player == null) return;
        boolean nowCreative = minecraft.player.hasInfiniteMaterials() && furnace == 0 && !anvil && !loom && !brew && !smith && !crafter && !cutter && !grind && !carto;
        if (nowCreative != creative) { creative = nowCreative; init(); }
        layout();
        atlasPx = Math.min(16 * itemK(), 96);   // capped: a huge atlas on big screens could exceed what the graphics card allows
        mx = mouseX; my = mouseY;
        mxp = mouseX * gs; myp = mouseY * gs;
        boxes.clear(); actions.clear();
        hovered = null; hoveredGroup = null; sortTip = null;
        if (!creative) invSig = inventorySignature();
        refresh();
        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        slideY = Math.round(slide.offset(height * gs));
        g.pose().translate(0f, slideY);   // rises from the bottom / sinks when closing
        long t0 = System.nanoTime();
        try { if (!(perfOn == Boolean.TRUE && perfVariant == 6)) drawAll(g); } finally { g.pose().popMatrix(); }
        perfTick(System.nanoTime() - t0);
    }

   private void drawAll(GuiGraphicsExtractor g) {
        boolean list = showList(), inv = showInv();
        float lx1 = listX1(), ix0 = invX0();

        // under everything: the toolbar, the creative hotbar's tray, the unselected tabs, the fold between the panels
        if (!anvil && !brew && !crafter && !grind && !carto) toolbar(g);
        if (carto) cartoTab(g, ix0);
        if (layoutMode == L_CREATIVE) {
            float hx0 = cx0 + 163 - 87;
            if (!nine(g, "dialog_background_opaque_overlap_bottom", hx0, cy0 + 161, hx0 + 174, cy0 + 189)) panel(g, hx0, cy0 + 161, hx0 + 174, cy0 + 189);
        }
        if (list && !loom && !cutter) {
            int[] vt = visibleTabs();
            for (int i = 0; i < vt.length; i++) if (tab != vt[i]) topTab(g, vt[i], cx0 + i * 25, i == 0, false);
            if (tab != T_ALL) topTab(g, T_ALL, cx0 + 121, false, layoutMode != L_CREATIVE);
        }
        if (list && inv && !nine(g, "recipe_back_panel", cx0 + 142, cy0 + 3, cx0 + 154, cy0 + 163)) fillU(g, cx0 + 142, cy0 + 3, cx0 + 154, cy0 + 163, 0xFF3A3A3A);

        // panels
        if (list) panel(g, cx0, cy0, lx1, cy0 + 166);
        if (inv) panel(g, ix0, cy0, ix0 + 176, cy0 + 166 + extraH);
        if (list && loom) loomList(g);
        else if (list && cutter) cutterList(g);
        else if (list) {
            int[] vt = visibleTabs();
            for (int i = 0; i < vt.length; i++) if (tab == vt[i]) topTab(g, vt[i], cx0 + i * 25, i == 0, false);
            if (tab == T_ALL) topTab(g, T_ALL, cx0 + 121, false, layoutMode != L_CREATIVE);
            perfNoItems = perfOn == Boolean.TRUE && perfVariant == 2;
            listGrid(g);
            perfNoItems = false;
        }
        perfNoItems = perfOn == Boolean.TRUE && perfVariant == 3;
        if (inv) inventoryPanel(g, ix0);
        perfNoItems = false;
        if (layoutMode == L_CREATIVE)
            for (int i = 0; i < 9; i++) menuSlot(g, HOTBAR0 + i, cx0 + 82 + i * 18, cy0 + 165, 18, null);

        ItemStack c = carried();
        if (qc) {   // the mouse moved over another slot while the button is held (also without drag events)
            Hit h = hitAt(mxp, myp);
            if (h != null && h.kind == 1 && !qcSlots.contains(h.index) && canSpreadTo(h.index) && carried().getCount() > qcSlots.size()) qcSlots.add(h.index);
        }
        // Bedrock: while the stack is dragged over slots, each one already shows the item with the count it will get,
        // and the hand shows what is left (no white veil)
        int left = c == null ? 0 : c.getCount();
        if (qc && qcSlots.size() > 1 && c != null && !c.isEmpty()) {
            int per = qcButton == 1 ? 1 : c.getCount() / qcSlots.size();
            for (int[] b : boxes) {
                if (b.length <= 4 || b[4] != 1 || !qcSlots.contains(b[5])) continue;
                Slot sl = menu().getSlot(b[5]);
                ItemStack in = sl.getItem();
                int have = in == null || in.isEmpty() ? 0 : in.getCount();
                int add = Math.max(0, Math.min(per, sl.getMaxStackSize(c) - have));
                left -= add;
                ItemStack show = c.copyWithCount(have + add);
                float x0 = b[0] / (float) P, y0 = b[1] / (float) P, x1 = b[2] / (float) P, y1 = b[3] / (float) P;
                if (!nine(g, "cell_image", x0, y0, x1, y1)) fillU(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF8B8B8B);
                itemAt(g, show, (x0 + x1) / 2f, (y0 + y1) / 2f, 16, true);
                count(g, show, x1, y1);
            }
        }
        if (c != null && !c.isEmpty()) {
            if (left > 0) {
                float cxu = mxp / (float) P, cyu = myp / (float) P;
                ItemStack hand = left == c.getCount() ? c : c.copyWithCount(left);
                // Bedrock: the item in the hand is drawn bigger than the ones in the slots
                itemAt(g, hand, cxu, cyu, 20, true);
                count(g, hand, cxu + 11, cyu + 11);
            }
        } else if (sortTip != null) tooltip(g, sortTip);
        else if (hoveredGroup != null) tooltip(g, hoveredGroup.name());
        else if (hovered != null) ZTip.draw(g, font, ZTip.lines(hovered), P, mxp / (float) P, myp / (float) P, Wu, Hu);
    }

   /** Category tabs shown: all four in creative; in survival only the ones with recipes (like Bedrock). */
    private int[] visibleTabs() {
        if (creative) return TAB_ORDER;
        if (furnace >= 2) return new int[0];
        int n = 0;
        int[] out = new int[4];
        for (int t : TAB_ORDER) if (recipeTabCount[t] > 0) out[n++] = t;
        if (n == 0) return new int[] { T_BUILD };
        return java.util.Arrays.copyOf(out, n);
    }

   private void panel(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1) {
        if (nine(g, "dialog_background_opaque", x0, y0, x1, y1)) return;
        fillU(g, x0, y0, x1, y1, 0xFF000000);
        fillU(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFFC6C6C6);
    }

   private void topTab(GuiGraphicsExtractor var1, int var2, float var3, boolean var4, boolean var5) {
      boolean flag = this.tab == var2;
      float f = this.cy0 - 23.0F;
      float f1 = this.cy0 + 4.0F;
      float f2 = var3 + 25.0F;
      boolean flag1 = this.over(var3, f, f2, this.cy0);
      String s = "TabTop" + (flag ? "Front" : "Back") + (var4 ? "LeftMost" : (var5 ? "RightMost" : "")) + (flag1 ? "Hover" : "");
      if (!this.nine(var1, s, var3, f, f2, f1) && !this.nine(var1, s.replace("Hover", ""), var3, f, f2, f1)) {
         this.fillU(var1, var3, f, f2, f1, flag ? -3750202 : (flag1 ? -14580986 : -10329502));
      }

      float f3 = var3 + 12.5F;
      float f4 = this.cy0 - 10.5F;
      String s1 = var2 == 0 ? "orevistaSearch" : (this.furnace > 0 ? FICON[var2] : TAB_ICON[var2]);
      if (!this.iconFit(var1, s1, f3, f4, 17.0F)) {
         this.itemAt(var1, icon(var2 == 0 ? "minecraft:compass" : (this.furnace > 0 ? FICON_ITEM[var2] : "minecraft:bricks")), f3, f4, 16.0F, false);
      }

      if (!flag) {
         this.hit(var3, f, f2, this.cy0, () -> {
            this.tab = var2;
            if (this.creative) {
               lastTab = var2;
            } else if (this.furnace > 0) {
               lastFurnaceTab = var2;
            } else {
               lastRecipeTab = var2;
            }

            this.builtFor = null;
            this.searchFocus = false;
         });
      }
   }

   /** A Bedrock icon centred on (cx, cy), as big as fits in a box units wide, keeping its own shape (not squashed). */
    private boolean iconFit(GuiGraphicsExtractor g, String name, float cx, float cy, float box) {
        if (name == null) return false;
        ZBrUi.Tex t = ZBrUi.get(name);
        if (t == null || t.w() <= 0 || t.h() <= 0) return false;
        float k = Math.min(box / t.w(), box / t.h()), w = t.w() * k, h = t.h() * k;
        return image(g, name, cx - w / 2f, cy - h / 2f, w, h);
    }

   /** The toolbar above the right side: layout toggles (creative list / both / inventory), help, close. */
    private void toolbar(GuiGraphicsExtractor g) {
        float x1 = toolbarX1(), x0 = x1 - toolbarW(), y0 = cy0 - 23;
        if (!nine(g, "toolbar_background", x0, y0, x1, cy0 + 5)) fillU(g, x0, y0, x1, cy0 + 5, 0xFF484848);
        float x = x0 + 8, ty = cy0 - 19;
        if (cutter) {   // the stonecutter's tab only has close
            float cy = cy0 - 17.5f, cx = x0 + 5;
            boolean chh = over(cx, cy, cx + 15, cy + 15);
            if (!image(g, chh ? "close_button_hover_light" : "close_button_default_light", cx, cy, 15, 15)) text(g, "x", cx + 7.5f, cy + 7.5f, 0xFFFFFFFF, true, false);
            hit(cx, cy, cx + 15, cy + 15, this::onClose);
            return;
        }
        if (loom || smith) x = x0 + 5;   // the loom's and smithing table's toolbar only has help and close
        else {
            if (creative) { layoutToggle(g, L_CREATIVE, x, ty, "creative_icon"); x += 27; }
            layoutToggle(g, L_RECIPE, x, ty, "recipe_book_icon"); x += 26;
            layoutToggle(g, L_SURVIVAL, x, ty, "inventory_icon");
            x += 25 + 4;
        }
        // help button: Bedrock's "?" opens the Minecraft Encyclopedia on this block's topic
        float hy = cy0 - 17.5f;
        boolean hh = over(x, hy, x + 15, hy + 15);
        if (!image(g, hh ? "how_to_play_button_hover_light" : "how_to_play_button_default_light", x, hy, 15, 15)) text(g, "?", x + 7.5f, hy + 7.5f, 0xFFFFFFFF, true, false);
        hit(x, hy, x + 15, hy + 15, () -> slide.close(() -> minecraft.gui.setScreen(new ZEncyclopedia(this, helpTopic()))));   // sinks, then the encyclopedia slides in
        x += 15;
        boolean ch = over(x, hy, x + 15, hy + 15);
        if (!image(g, ch ? "close_button_hover_light" : "close_button_default_light", x, hy, 15, 15)) text(g, "x", x + 7.5f, hy + 7.5f, 0xFFFFFFFF, true, false);
        hit(x, hy, x + 15, hy + 15, this::onClose);
    }

   private void layoutToggle(GuiGraphicsExtractor g, int mode, float x, float y, String icon) {
        boolean sel = layoutMode == mode, hov = over(x, y, x + 25, y + 18);
        String tex = "recipe_book_button_borderless_light" + (sel ? (hov ? "pressed" : "pressednohover") : (hov ? "hover" : ""));
        if (!nine(g, tex, x, y, x + 25, y + 18)) fillU(g, x, y, x + 25, y + 18, sel ? 0xFF5A5A5A : hov ? 0xFF7FA0D8 : 0xFFC6C6C6);
        if (!image(g, icon, x + 3, y + 2.5f, 19, 13)) itemAt(g, icon(mode == L_SURVIVAL ? "minecraft:chest" : mode == L_RECIPE ? "minecraft:book" : "minecraft:bricks"), x + 12.5f, y + 9, 12, false);
        if (!sel) hit(x, y, x + 25, y + 18, () -> { layoutMode = mode; if (creative) lastLayout = mode; else lastSurvivalLayout = mode; scroll = 0; });
    }

   /** A Bedrock cell (cell_image) with hover highlight; size in units. */
    private boolean cell(GuiGraphicsExtractor g, float x, float y, float size, boolean hov) { return cell(g, x, y, size, hov, true); }

   private boolean cell(GuiGraphicsExtractor g, float x, float y, float size, boolean hov, boolean background) {
        if (background && (perfOn == Boolean.TRUE && perfVariant == 4 || !nine(g, "cell_image", x, y, x + size, y + size))) {
            fillU(g, x, y, x + size, y + size, 0xFF8B8B8B);
            fillU(g, x, y, x + size, y + 1, 0xFF373737); fillU(g, x, y, x + 1, y + size, 0xFF373737);
            fillU(g, x, y + size - 1, x + size, y + size, 0xFFFFFFFF); fillU(g, x + size - 1, y, x + size, y + size, 0xFFFFFFFF);
        }
        if (hov) {
            fillU(g, x + 1, y + 1, x + size - 1, y + size - 1, 0xCC62B531);
            if (!nine(g, "focus_border_white", x, y, x + size, y + size)) {
                fillU(g, x, y, x + size, y + 1, 0xFFFFFFFF); fillU(g, x, y + size - 1, x + size, y + size, 0xFFFFFFFF);
                fillU(g, x, y, x + 1, y + size, 0xFFFFFFFF); fillU(g, x + size - 1, y, x + size, y + size, 0xFFFFFFFF);
            }
        }
        return hov;
    }

   /**
     * An empty slot's outline. Some of Bedrock's are strips of several pictures side by side (the smithing table's
     * template: two; armors: four...): one picture at a time, changing every 1.5 s like Bedrock.
     */
    private void ghost(GuiGraphicsExtractor g, String name, float x, float y) {
        ZBrUi.Tex t = ZBrUi.get(name);
        if (t == null || t.w() <= 0 || t.h() <= 0) return;
        int fs = Math.min(t.w(), t.h()), n = Math.max(1, Math.max(t.w(), t.h()) / fs);
        if (n <= 1) { image(g, name, x, y, 16, 16); return; }
        int f = (int) (System.currentTimeMillis() / 1500 % n);
        float u = t.w() > t.h() ? f * fs : 0, v = t.w() > t.h() ? 0 : f * fs;
        ZBrUi.part(g, t, px(x), px(y), px(x + 16) - px(x), px(y + 16) - px(y), u, v, fs, fs);
    }

   private void menuSlot(GuiGraphicsExtractor g, int idx, float x, float y, float size, String ghost) { menuSlot(g, menu(), idx, x, y, size, ghost, true); }

   private void menuSlot(GuiGraphicsExtractor g, AbstractContainerMenu m, int idx, float x, float y, float size, String ghost, boolean clickable) {
        Slot sl = m.getSlot(idx);
        boolean hov = cell(g, x, y, size, over(x, y, x + size, y + size));
        ItemStack st = sl.getItem();
        if ((st == null || st.isEmpty()) && ghost != null) ghost(g, ghost, x + (size - 16) / 2f, y + (size - 16) / 2f);
        float isz = 16;   // Bedrock: the item keeps its normal size even in the big 26 x 26 output cells (crafting table, furnaces)
        itemAt(g, st, x + size / 2f, y + size / 2f, isz, true);
        // Bedrock: the count sits at the item's own corner (an 18-unit cell around it), also in the big output cells
        count(g, st, x + size / 2f + 9, y + size / 2f + 9);
        if (hov && st != null && !st.isEmpty()) hovered = st;
        if (!clickable) return;
        boxes.add(new int[] { px(x), px(y), px(x + size), px(y + size), 1, idx });
        actions.add(null);
    }

   private void listGrid(GuiGraphicsExtractor var1) {
      float f = this.cx0 + 6.0F;
      float f1 = this.listX1() - 6.0F;
      float f2 = this.cy0 + 160.0F;
      String s = !this.creative && this.tab == 0 ? L.t("All Recipes") : L.t(this.furnace > 0 ? FTITLES[this.tab] : TITLES[this.tab]);
      float f3 = f1 - 1.0F;
      if (!this.creative && this.tab != 0) {
         this.filterToggle(var1, f1 - 28.0F, this.cy0 + 3.5F);
         f3 = f1 - 31.0F;
      }

      this.text(var1, s, f3 - this.font.width(s), this.cy0 + 13.5F, -11776948, false, false);
      float f4 = this.cy0 + 21.0F;
      if (this.tab == 0) {
         float f5 = this.cy0 + 19.0F;
         float f6 = this.cy0 + 35.0F;
         float f7 = f1 + 1.0F;
         if (!this.creative) {
            this.filterToggle(var1, f1 - 28.0F, f5 - 0.5F);
            f7 = f1 - 29.0F;
         }

         if (!this.nine(var1, !this.searchFocus && !this.over(f, f5, f7, f6) ? "edit_box_indent" : "edit_box_indent_hover", f, f5, f7, f6)
            && !this.nine(var1, "edit_box_indent", f, f5, f7, f6)) {
            this.fillU(var1, f, f5, f7, f6, -10592674);
         }

         if (!this.image(var1, "orevistaNoImage", f + 3.0F, f5 + 3.5F, 9.0F, 9.0F)) {
            TogHover.searchGlyph(var1, this.px(f + 3.0F), this.px(f5 + 3.5F), this.px(9.0F), -3092272);
         }

         String s1 = this.search + (this.searchFocus && System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "");
         ZSel.mark(var1, this, this.searchFocus, this.font, s1, this.search, this.px(f + 15.0F), this.px(f5 + 8.5F - 4.0F), this.P);
         if (!s1.isEmpty()) {
            this.text(var1, s1, f + 15.0F, f5 + 8.5F, -1, false, false);
         }

         this.hit(f, f5, f7, f6, () -> {
            this.searchFocus = true;
            this.textInput(true);
         });
         f4 = this.cy0 + 37.0F;
      }

      int i1 = Math.max(1, (int)((f1 - f - 5.0F) / 18.0F));
      if (!this.creative) {
         float f10 = this.cx0 + 5.0F;
         float f11 = this.listX1() - 5.0F;
         this.fillU(var1, f10, f4, f11, f2, -10658467);
         this.fillU(var1, f10, f4 - 1.0F, f11, f4, -4210753);
         f = this.cx0 + 9.0F;
      } else if (!this.image(var1, "recipe_book_pane_bg", f, f4, i1 * 18, f2 - f4)) {
         this.fillU(var1, f, f4, f + i1 * 18, f2, -10658467);
      }

      int j1 = (this.items.size() + i1 - 1) / i1;
      int k1 = Math.max(1, (int)((f2 - f4) / 18.0F));
      float f12 = Math.max(0.0F, j1 - (f2 - f4) / 18.0F);
      this.scroll = Math.max(0.0F, Math.min(f12, this.scroll));
      var1.enableScissor(this.px(f), this.px(f4), this.px(f + i1 * 18), this.px(f2));
      int i = (int)Math.floor(this.scroll);

      for (int j = i; j < Math.min(j1, i + k1 + 2); j++) {
         for (int k = 0; k < i1; k++) {
            int l = j * i1 + k;
            if (l >= this.items.size()) {
               break;
            }

            float f8 = f + k * 18;
            float f9 = f4 + (j - this.scroll) * 18.0F;
            boolean flag = this.cellOpen.get(l);
            boolean flag1 = this.over(f8, Math.max(f9, f4), f8 + 18.0F, Math.min(f9 + 18.0F, f2));
            ZRecipes.Entry zrecipes$entry = !this.creative && l < this.recipes.size() ? this.recipes.get(l) : null;
            boolean flag2;
            if (zrecipes$entry != null && zrecipes$entry.current) {
               if (!this.nine(var1, "recipe_book_touch_cell_selected", f8, f9, f8 + 18.0F, f9 + 18.0F)) {
                  this.fillU(var1, f8, f9, f8 + 18.0F, f9 + 18.0F, -10785112);
                  this.fillU(var1, f8 + 1.0F, f9 + 1.0F, f8 + 17.0F, f9 + 17.0F, -4668178);
               }

               flag2 = this.cell(var1, f8, f9, 18.0F, flag1, false);
            } else if (zrecipes$entry != null && !zrecipes$entry.craftable) {
               if (!this.nine(var1, "cell_image_red", f8, f9, f8 + 18.0F, f9 + 18.0F)) {
                  this.fillU(var1, f8, f9, f8 + 18.0F, f9 + 18.0F, -9756897);
                  this.fillU(var1, f8 + 1.0F, f9 + 1.0F, f8 + 17.0F, f9 + 17.0F, -3127995);
               }

               flag2 = this.cell(var1, f8, f9, 18.0F, flag1, false);
            } else if (zrecipes$entry != null) {
               flag2 = this.nine(var1, "cell_image_normal", f8, f9, f8 + 18.0F, f9 + 18.0F)
                  ? this.cell(var1, f8, f9, 18.0F, flag1, false)
                  : this.cell(var1, f8, f9, 18.0F, flag1);
            } else {
               flag2 = flag && this.nine(var1, "cell_image_normal", f8, f9, f8 + 18.0F, f9 + 18.0F)
                  ? this.cell(var1, f8, f9, 18.0F, flag1, false)
                  : this.cell(var1, f8, f9, 18.0F, flag1);
            }

            ItemStack itemstack = this.items.get(l);
            this.itemAt(var1, itemstack, f8 + 9.0F, f9 + 9.0F, 16.0F, false);
            ZCreative.Group zcreative$group = this.cellGroup.get(l);
            if (zcreative$group != null
               && !this.image(var1, flag ? "recipe_book_collapse_icon" : "recipe_book_expand_icon", f8 + 11.0F, f9 + 11.0F, 7.0F, 7.0F)) {
               this.text(var1, flag ? "-" : "+", f8 + 14.5F, f9 + 14.5F, -1, true, true);
            }

            if (zrecipes$entry != null && zrecipes$entry.count > 0) {
               String s2 = zrecipes$entry.count > 99 ? "99+" : String.valueOf(zrecipes$entry.count);
               if (zrecipes$entry.count > 1 || zrecipes$entry.result.getCount() > 1) {
                  this.text(var1, s2, f8 + 18.0F - this.font.width(s2), f9 + 14.0F, -1, false, true);
               }
            }

            if (flag2) {
               this.hovered = itemstack;
               this.hoveredGroup = zcreative$group;
            }

            if (f9 + 18.0F > f4 && f9 < f2) {
               this.boxes
                  .add(new int[]{this.px(f8), this.px(Math.max(f9, f4)), this.px(f8 + 18.0F), this.px(Math.min(f9 + 18.0F, f2)), this.creative ? 0 : 3, l});
               this.actions.add(null);
            }
         }
      }

      var1.disableScissor();
      if (!this.creative) {
         float f13 = this.cx0 + 5.0F;
         float f15 = this.listX1() - 5.0F;
         this.fillU(var1, f13, f4, f15, f4 + 1.0F, -1657786320);
         this.fillU(var1, f13, f4 + 1.0F, f15, f4 + 2.0F, Integer.MIN_VALUE);
      }

      if (this.items.isEmpty()) {
         this.text(var1, L.t("No items found"), (f + f1) / 2.0F, (f4 + f2) / 2.0F, -3092272, true, false);
      }

      float f14 = f1 - 4.0F;
      if (f12 > 0.0F) {
         float f16 = f2 - f4;
         float f17 = Math.max(8.0F, f16 * k1 / Math.max(j1, 1));
         float f18 = f4 + (f16 - f17) * (this.scroll / f12);
         if (!this.nine(var1, "ScrollRail", f14 + 1.5F, f4, f14 + 2.5F, f2)) {
            this.fillU(var1, f14 + 1.5F, f4, f14 + 2.5F, f2, -12369085);
         }

         if (!this.nine(var1, "ScrollBox", f14, f18, f14 + 4.0F, f18 + f17)) {
            this.fillU(var1, f14, f18, f14 + 4.0F, f18 + f17, -2829100);
         }

         this.barGeom = new float[]{f14 - 2.0F, f4, f14 + 6.0F, f2, f16, f17, f12};
      } else {
         this.barGeom = null;
      }
   }

   /** filter_toggle: crafting table + switch, 29 x 17 (only the recipes you can make right now). */
    private void filterToggle(GuiGraphicsExtractor g, float x, float y) {
        boolean hov = over(x, y, x + 29, y + 17);
        String base = furnace > 0 ? "furnace_toggle_" : "craft_toggle_";
        String tex = base + (craftFilter ? "on" : "off") + (hov ? "_hover" : "");
        if (!image(g, tex, x + 1, y + 1, 27, 15) && !image(g, base + (craftFilter ? "on" : "off"), x + 1, y + 1, 27, 15)) {
            fillU(g, x + 1, y + 1, x + 28, y + 16, craftFilter ? 0xFF3C8527 : 0xFF5A5A5A);
            itemAt(g, icon(furnace > 0 ? "minecraft:furnace" : "minecraft:crafting_table"), x + 9, y + 8.5f, 12, false);
        }
        hit(x, y, x + 29, y + 17, () -> { craftFilter = !craftFilter; builtFor = null; });
    }

   /** player_inventory: 176 x 166, the same places as Java's inventory (armor + player + 2x2, or the 3x3 table). */
    private void inventoryPanel(GuiGraphicsExtractor g, float ix0) {
        float iy0 = cy0;
        if (table == null) {
            String[] ghosts = { "empty_armor_slot_helmet", "empty_armor_slot_chestplate", "empty_armor_slot_leggings", "empty_armor_slot_boots" };
            for (int i = 0; i < 4; i++) menuSlot(g, ARMOR0 + i, ix0 + 7, iy0 + 7 + i * 18, 18, ghosts[i]);
            menuSlot(g, OFFHAND, ix0 + 79, iy0 + 61, 18, "empty_armor_slot_shield");
            float bx0 = ix0 + 25, by0 = iy0 + 7;
            if (!nine(g, "player_preview_border", bx0, by0, bx0 + 54, by0 + 72)) fillU(g, bx0, by0, bx0 + 54, by0 + 72, 0xFF8B8B8B);
            fillU(g, bx0 + 1, by0 + 1, bx0 + 53, by0 + 71, 0xFF000000);
            if (!(perfOn == Boolean.TRUE && perfVariant == 1)) playerModel(g, bx0 + 1, by0 + 1, bx0 + 53, by0 + 71);
            // crafting_panel_2x2 (anchored at the middle): label, grid, arrow, output
            text(g, L.t("Crafting"), ix0 + 113, iy0 + 12, 0xFF4C4C4C, true, false);
            for (int i = 0; i < 4; i++) menuSlot(g, CRAFT0 + i, ix0 + 96 + (i % 2) * 18, iy0 + 18 + (i / 2) * 18, 18, null);
            if (!image(g, "arrow", ix0 + 134, iy0 + 29, 16, 13)) fillU(g, ix0 + 134, iy0 + 33, ix0 + 148, iy0 + 37, 0xFF8B8B8B);
            menuSlot(g, RESULT, ix0 + 152, iy0 + 26, 18, null);
        } else if (anvil) {
            anvilPanel(g, ix0, iy0);
        } else if (loom) {
            loomPanel(g, ix0, iy0);
        } else if (brew) {
            brewPanel(g, ix0, iy0);
        } else if (smith) {
            smithPanel(g, ix0, iy0);
        } else if (crafter) {
            crafterPanel(g, ix0, iy0);
        } else if (cutter) {
            cutterPanel(g, ix0, iy0);
        } else if (grind) {
            grindPanel(g, ix0, iy0);
        } else if (carto) {
            cartoPanel(g, ix0, iy0);
        } else if (furnace > 0) {
            // furnace_panel_top_half: title, ingredient over the flame over the fuel, arrow, 26 x 26 output
            // (places measured on Bedrock's own screen, in units of its 176 x 166 panel)
            text(g, getTitle().getString(), ix0 + 88, iy0 + 9f, 0xFF4C4C4C, true, false);   // 1.5 units lower than the crafting label, as on Bedrock
            menuSlot(g, 0, ix0 + 49.5f, iy0 + 13.5f, 18, null);
            menuSlot(g, 1, ix0 + 49.5f, iy0 + 52.5f, 18, null);
            furnaceGauges(g, ix0, iy0);
            menuSlot(g, RESULT, ix0 + 108.5f, iy0 + 29, 26, null);
            text(g, L.t("Inventory"), ix0 + 8, iy0 + 81, 0xFF4C4C4C, false, false);
        } else {
            // work_bench_panel_3x3 (offset 29): label, 3 x 3 grid, large arrow, 26 x 26 output, "Inventory"
            float wx = ix0 + 29;
            text(g, L.t("Crafting"), wx + 27, iy0 + 10, 0xFF4C4C4C, true, false);
            for (int i = 0; i < 9; i++) menuSlot(g, CRAFT0 + i, wx + (i % 3) * 18, iy0 + 16 + (i / 3) * 18, 18, null);
            if (!image(g, "arrow_large", wx + 61, iy0 + 35.5f, 22, 15)) fillU(g, wx + 61, iy0 + 41, wx + 80, iy0 + 45, 0xFF8B8B8B);
            menuSlot(g, RESULT, wx + 94, iy0 + 30, 26, null);
            text(g, L.t("Inventory"), ix0 + 8, iy0 + 76.5f, 0xFF4C4C4C, false, false);
        }
        if (!anvil && !loom && !brew && !smith && !crafter && !cutter && !grind && !carto) sortButtons(g, ix0 + 169, iy0 + (table == null ? 62 : furnace > 0 ? 66 : 68), 16);
        for (int i = 0; i < 27; i++) menuSlot(g, MAIN0 + i, ix0 + 7 + (i % 9) * 18, iy0 + 86 + extraH + (i / 9) * 18, 18, null);
        for (int i = 0; i < 9; i++) menuSlot(g, HOTBAR0 + i, ix0 + 7 + i * 18, iy0 + 143 + extraH, 18, null);
    }

   /** The armor stand that wears the result (like Java's and Bedrock's preview). */
    private Object armorStand(ItemStack result) {
        try {
            if (stand == null) {
                // the class Java's own smithing screen uses for its preview (wherever this version keeps it)
                Class<?> as = null;
                for (java.lang.reflect.Field f : Class.forName("net.minecraft.client.gui.screens.inventory.SmithingScreen").getDeclaredFields())
                    if (f.getType().getSimpleName().equals("ArmorStand")) { as = f.getType(); break; }
                if (as == null) as = Class.forName("net.minecraft.world.entity.decoration.ArmorStand");
                Object level = minecraft.getClass().getField("level").get(minecraft);
                for (java.lang.reflect.Constructor<?> c : as.getConstructors())
                    if (c.getParameterCount() == 4 && c.getParameterTypes()[1] == double.class) { stand = c.newInstance(level, 0d, 0d, 0d); break; }
                if (stand == null) { if (!standWarned) { standWarned = true; System.out.println("[Orevista/Smithing] no ArmorStand constructor in " + as); } return null; }
                rcall(stand, "setId", -0x0E0E);   // drawing it asks for an entity id; one no real entity uses
                rcall(stand, "setNoBasePlate", true);
                rcall(stand, "setShowArms", true);
            }
            boolean same = result.isEmpty() ? standShows.isEmpty() : !standShows.isEmpty() && ItemStack.isSameItemSameComponents(result, standShows);
            if (!same) {
                Class<?> es = Class.forName("net.minecraft.world.entity.EquipmentSlot");
                for (Object s : es.getEnumConstants()) rcall(stand, "setItemSlot", s, ItemStack.EMPTY);
                if (!result.isEmpty()) {
                    Object slot = null;
                    try {
                        Object comp = Class.forName("net.minecraft.core.component.DataComponents").getField("EQUIPPABLE").get(null);
                        Object eq = null;
                        for (Method m : result.getClass().getMethods()) if (m.getName().equals("get") && m.getParameterCount() == 1) { eq = m.invoke(result, comp); break; }
                        slot = rcall(eq, "slot");
                    } catch (Throwable ignored) {}
                    if (slot == null) for (Object s : es.getEnumConstants()) if (String.valueOf(s).equals("OFFHAND")) slot = s;
                    rcall(stand, "setItemSlot", slot, result.copy());
                }
                standShows = result.copy();
            }
            return stand;
        } catch (Throwable t) { System.out.println("[Orevista/Smithing] stand " + t); return null; }
    }

   /**
     * Bedrock's smithing table (measured on its screen): hammer icon and "Upgrade Gear", template + base +
     * addition -> result (red cross when they don't combine), and the armor stand wearing the result.
     */
    private void smithPanel(GuiGraphicsExtractor g, float ix0, float iy0) {
        if (!image(g, "smithing_icon", ix0 + 6, iy0 + 5, 30, 30)) itemAt(g, icon("minecraft:smithing_table"), ix0 + 21, iy0 + 20, 24, false);
        text(g, getTitle().getString(), ix0 + 48.2f, iy0 + 20, 0xFF4C4C4C, false, false);
        ItemStack tpl = menu().getSlot(0).getItem(), base = menu().getSlot(1).getItem(), add = menu().getSlot(2).getItem(), out = menu().getSlot(RESULT).getItem();
        boolean upgrade = !tpl.isEmpty() && String.valueOf(tpl.getItem()).contains("netherite_upgrade");
        menuSlot(g, 0, ix0 + 6, iy0 + 45.4f, 18, "templates_slot_overlay");
        menuSlot(g, 1, ix0 + 24.2f, iy0 + 45.4f, 18, tpl.isEmpty() ? null : upgrade ? "armors_and_tools_slot_overlay" : "armors_slot_overlay");
        menuSlot(g, 2, ix0 + 42.4f, iy0 + 45.4f, 18, tpl.isEmpty() ? null : upgrade ? "ingot_image" : "smithing_material_slot_overlay");
        if (!image(g, "arrow_large", ix0 + 69.5f, iy0 + 48.8f, 18, 12)) fillU(g, ix0 + 69.5f, iy0 + 53.5f, ix0 + 85, iy0 + 56.5f, 0xFF8B8B8B);
        if (!tpl.isEmpty() && !base.isEmpty() && !add.isEmpty() && out.isEmpty() && !image(g, "crossout", ix0 + 69.5f, iy0 + 48.8f, 18, 12))
            text(g, "x", ix0 + 78.5f, iy0 + 55, 0xFFFF3030, true, false);
        menuSlot(g, RESULT, ix0 + 97.2f, iy0 + 45.4f, 18, null);
        // the armor stand, turned a little like Bedrock's
        Object st = armorStand(out);
        if (st != null) {
            try {
                Class<?> invScreen = Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen");
                g.pose().pushMatrix();
                g.pose().scale(gs, gs);
                float x0 = ix0 + 117, y0 = iy0 + 14, x1 = ix0 + 169, y1 = iy0 + 84;   // a taller box (the tilted stand's feet were clipped), centred 4 units higher
                int gx0 = Math.round(px(x0) / (float) gs), gy0 = Math.round((px(y0) + slideY) / (float) gs), gx1 = Math.round(px(x1) / (float) gs), gy1 = Math.round((px(y1) + slideY) / (float) gs);
                int scale = Math.round(25 * P / (float) gs);
                float fx = (gx0 + gx1) / 2f - 400, fy = gy1 + 300;   // cursor far down-left: turned ~30 degrees left and tilted so its top shows, like Bedrock
                boolean drawn = false;
                for (Method m : invScreen.getMethods())
                    if (m.getName().equals("extractEntityInInventoryFollowsMouse") && m.getParameterCount() == 10) { m.invoke(null, g, gx0, gy0, gx1, gy1, scale, 0.0625f, fx, fy, st); drawn = true; break; }
                g.pose().popMatrix();
                if (!drawn && !standWarned) { standWarned = true; System.out.println("[Orevista/Smithing] no entity drawing method"); }
            } catch (Throwable t) {
                try { g.pose().popMatrix(); } catch (Throwable ignored) {}
                if (!standWarned) { standWarned = true; System.out.println("[Orevista/Smithing] stand draw " + (t.getCause() != null ? t.getCause() : t)); }
            }
        }
        text(g, L.t("Inventory"), ix0 + 8, iy0 + 81, 0xFF4C4C4C, false, false);
    }

   /**
     * Places from brewing_stand_screen.json (the top half is 176 x 71 from y 7) and checked on Bedrock's screen:
     * blaze powder slot top left with its pipe and coil, the bubbles over the fuel bar, the ingredient, the arrow
     * that fills downwards while brewing, and the three bottles on their pipes.
     */
    private void brewPanel(GuiGraphicsExtractor g, float ix0, float iy0) {
        text(g, getTitle().getString(), ix0 + 88, iy0 + 8, 0xFF4C4C4C, true, false);
        boolean xh = over(ix0 + 162, iy0 + 8, ix0 + 169, iy0 + 15);
        text(g, "x", ix0 + 165.5f, iy0 + 12, xh ? 0xFF000000 : 0xFF4C4C4C, true, false);
        hit(ix0 + 162, iy0 + 8, ix0 + 169, iy0 + 15, this::onClose);
        image(g, "brewing_fuel_pipes", ix0 + 26, iy0 + 26.5f, 30, 22);
        image(g, "brewing_pipes", ix0 + 73, iy0 + 32.5f, 30, 26);
        Object ft = rcall(table, "getFuel"), bt = rcall(table, "getBrewingTicks");
        int fuel = ft instanceof Number n ? n.intValue() : 0, ticks = bt instanceof Number n2 ? n2.intValue() : 0;
        // fuel bar under the bubbles: blaze powder left (20 brews per powder)
        image(g, "brewing_fuel_bar_empty", ix0 + 53, iy0 + 42.5f, 24, 6);
        float fw = 22 * Math.max(0, Math.min(20, fuel)) / 20f;
        if (fw > 0) {
            g.enableScissor(px(ix0 + 54), px(iy0 + 43.5f), px(ix0 + 54 + fw), px(iy0 + 47.5f));
            if (!image(g, "brewing_fuel_bar_full", ix0 + 54, iy0 + 43.5f, 22, 4)) fillU(g, ix0 + 54, iy0 + 43.5f, ix0 + 76, iy0 + 47.5f, 0xFFFFC020);
            g.disableScissor();
        }
        // bubbles rising while it brews (Java's own timing), from the bottom
        image(g, "bubbles_empty", ix0 + 59, iy0 + 13.5f, 12, 30);
        image(g, "brewing_arrow_empty", ix0 + 99.5f, iy0 + 14.5f, 9, 28);
        if (ticks > 0) {
            float bh = 30 * BUBBLES[ticks / 2 % 7] / 29f;
            if (bh > 0) {
                g.enableScissor(px(ix0 + 59), px(iy0 + 43.5f - bh), px(ix0 + 71), px(iy0 + 43.5f));
                image(g, "bubbles_full", ix0 + 59, iy0 + 13.5f, 12, 30);
                g.disableScissor();
            }
            // the arrow fills from the top (400 ticks per brew)
            float ah = 28 * (1f - ticks / 400f);
            if (ah > 0) {
                g.enableScissor(px(ix0 + 99.5f), px(iy0 + 14.5f), px(ix0 + 108.5f), px(iy0 + 14.5f + ah));
                image(g, "brewing_arrow_full", ix0 + 99.5f, iy0 + 14.5f, 9, 28);
                g.disableScissor();
            }
        }
        menuSlot(g, 4, ix0 + 8, iy0 + 15.5f, 18, "brewing_fuel_empty");
        menuSlot(g, 3, ix0 + 79, iy0 + 15.5f, 18, null);
        menuSlot(g, 0, ix0 + 56, iy0 + 49.5f, 18, "bottle_empty");
        menuSlot(g, 1, ix0 + 79, iy0 + 56.5f, 18, "bottle_empty");
        menuSlot(g, 2, ix0 + 102, iy0 + 49.5f, 18, "bottle_empty");
        text(g, L.t("Inventory"), ix0 + 8, iy0 + 81, 0xFF4C4C4C, false, false);
    }

   private static Object rcall(Object o, String m, Object... a) {
        if (o == null) return null;
        for (Method k : o.getClass().getMethods())
            if (k.getName().equals(m) && k.getParameterCount() == a.length) { try { return k.invoke(o, a); } catch (Throwable t) { return null; } }
        return null;
    }

   /** The loom menu's own (private) list for a pattern item; ItemStack.EMPTY = the patterns that need no item. */
    private java.util.List<?> patternsFor(ItemStack item) {
        try {
            for (Class<?> k = table.getClass(); k != null; k = k.getSuperclass())
                for (Method m : k.getDeclaredMethods())
                    if (m.getName().equals("getSelectablePatterns") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(item)) {
                        m.setAccessible(true);
                        Object r = m.invoke(table, item);
                        if (r instanceof java.util.List<?> l) return l;
                    }
        } catch (Throwable t) { System.out.println("[Orevista/Loom] patterns " + t); }
        return java.util.List.of();
    }

   /** "minecraft:creeper" for a pattern holder. */
    private static String patternId(Object holder) {
        Object pat = rcall(holder, "value");
        Object id = rcall(pat, "assetId");
        return id == null ? String.valueOf(holder) : id.toString();
    }

   private java.awt.image.BufferedImage loadPng(String ns, String path) {
        try {
            Object rm = minecraft.getResourceManager();
            Object opt = rm.getClass().getMethod("getResource", Identifier.class).invoke(rm, Identifier.fromNamespaceAndPath(ns, path));
            Object res = ((java.util.Optional<?>) opt).orElse(null);
            if (res == null) return null;
            try (java.io.InputStream in = (java.io.InputStream) res.getClass().getMethod("open").invoke(res)) { return javax.imageio.ImageIO.read(in); }
        } catch (Throwable t) { return null; }
    }

   /** The front of a banner pattern texture (20 x 40 at 1,1 of the 64 x 64 file), painted with a colour over img. */
    private void paintPattern(java.awt.image.BufferedImage img, String assetId, int rgb) {
        int c = assetId.indexOf(':');
        java.awt.image.BufferedImage src = loadPng(c < 0 ? "minecraft" : assetId.substring(0, c), "textures/entity/banner/" + assetId.substring(c + 1) + ".png");
        if (src == null) { if (!loomWarned) { loomWarned = true; System.out.println("[Orevista/Loom] no texture for " + assetId); } return; }
        float sx = src.getWidth() / 64f;
        int cr = rgb >> 16 & 255, cg = rgb >> 8 & 255, cb = rgb & 255;
        for (int y = 0; y < 40; y++) for (int x = 0; x < 20; x++) {
            int p = src.getRGB(Math.round((1 + x) * sx), Math.round((1 + y) * sx));
            int a = p >>> 24;
            if (a == 0) continue;
            int q = img.getRGB(x, y);
            float k = a / 255f;
            int r = Math.round((p >> 16 & 255) * cr / 255f * k + (q >> 16 & 255) * (1 - k));
            int gg = Math.round((p >> 8 & 255) * cg / 255f * k + (q >> 8 & 255) * (1 - k));
            int b = Math.round((p & 255) * cb / 255f * k + (q & 255) * (1 - k));
            img.setRGB(x, y, 0xFF000000 | r << 16 | gg << 8 | b);
        }
    }

   /** Bedrock's pattern icon: the pattern in white on a dark grey banner. */
    private ZFriends.Tex loomIcon(String assetId) {
        ZFriends.Tex t = loomIcons.get(assetId);
        if (t != null || loomIcons.containsKey(assetId)) return t;
        try {
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(20, 40, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 40; y++) for (int x = 0; x < 20; x++) img.setRGB(x, y, 0xFF434B4E);
            paintPattern(img, assetId, 0xF0F0F0);
            t = ZFriends.upload(img, "loom/" + assetId.replace(':', '_'));
        } catch (Throwable e) { System.out.println("[Orevista/Loom] icon " + e); t = null; }
        loomIcons.put(assetId, t);
        return t;
    }

   private static int dyeRgb(Object dye) {
        Object v = rcall(dye, "getTextureDiffuseColor");
        return v instanceof Number n ? n.intValue() & 0xFFFFFF : 0xFFFFFF;
    }

   /** The big banner on the right: the result with its base colour and every layer, or a dark grey banner. */
    private void loomBanner(GuiGraphicsExtractor g, float x0, float y0, ItemStack out) {
        fillU(g, x0, y0, x0 + 22.5f, y0 + 42.7f, 0xFF000000);
        if (out.isEmpty()) { fillU(g, x0 + 1, y0 + 1, x0 + 21.5f, y0 + 41.7f, 0xFF494949); return; }
        try {
            Object base = rcall(out.getItem(), "getColor");
            Object comp = Class.forName("net.minecraft.core.component.DataComponents").getField("BANNER_PATTERNS").get(null);
            Object layers = null;
            for (Method m : out.getClass().getMethods()) if (m.getName().equals("get") && m.getParameterCount() == 1) { layers = m.invoke(out, comp); break; }
            java.util.List<?> list = layers == null ? java.util.List.of() : (java.util.List<?>) rcall(layers, "layers");
            StringBuilder key = new StringBuilder(String.valueOf(base));
            for (Object l : list) key.append('|').append(patternId(rcall(l, "pattern"))).append(':').append(rcall(l, "color"));
            if (!key.toString().equals(loomPreviewKey)) {
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(20, 40, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < 40; y++) for (int x = 0; x < 20; x++) img.setRGB(x, y, 0xFF000000);
                paintPattern(img, "minecraft:base", dyeRgb(base));
                for (Object l : list) paintPattern(img, patternId(rcall(l, "pattern")), dyeRgb(rcall(l, "color")));
                loomPreview = ZFriends.upload(img, "loom/preview_" + (loomSeq++ % 8));
                loomPreviewKey = key.toString();
            }
            if (loomPreview != null) ZPlay.drawCover(g, loomPreview.id(), px(x0 + 1), px(y0 + 1), px(x0 + 21.5f) - px(x0 + 1), px(y0 + 41.7f) - px(y0 + 1), 20, 40);
        } catch (Throwable t) { fillU(g, x0 + 1, y0 + 1, x0 + 21.5f, y0 + 41.7f, 0xFF494949); }
    }

   /** loom panel: title, banner + dye + pattern -> result, and the big banner (measured on Bedrock's own screen). */
    private void loomPanel(GuiGraphicsExtractor g, float ix0, float iy0) {
        text(g, getTitle().getString(), ix0 + 88, iy0 + 8.2f, 0xFF4C4C4C, true, false);
        menuSlot(g, 0, ix0 + 19.5f, iy0 + 35.5f, 18, "loom_banner_empty");
        menuSlot(g, 1, ix0 + 40, iy0 + 35.5f, 18, "loom_dye_empty");
        menuSlot(g, 2, ix0 + 60.5f, iy0 + 35.5f, 18, "loom_pattern_item_empty");
        if (!image(g, "arrow_large", ix0 + 85, iy0 + 39.3f, 18, 12)) fillU(g, ix0 + 85, iy0 + 44, ix0 + 101, iy0 + 47, 0xFF8B8B8B);
        menuSlot(g, RESULT, ix0 + 109.5f, iy0 + 35.5f, 18, null);
        loomBanner(g, ix0 + 134, iy0 + 23.5f, menu().getSlot(RESULT).getItem());
        text(g, L.t("Inventory"), ix0 + 8, iy0 + 81, 0xFF4C4C4C, false, false);
    }

   /**
     * The pattern list (7 per row, 18-unit raised cells; the chosen one pressed in), sorted by name like Bedrock.
     * Bedrock lists every pattern; Java lets you pick only the ones of the pattern item when there is one, so a
     * click on any other does nothing then.
     */
    private void loomList(GuiGraphicsExtractor g) {
        float pl = cx0 + 4, pt = cy0 + 4, pr = listX1() - 4, pb = cy0 + 162;
        fillU(g, pl, pt, pr, pb, 0xFF5D5D5D);
        // what can be picked right now (Java fills it only with a banner and a dye in place)
        java.util.List<?> sel = (java.util.List<?>) rcall(table, "getSelectablePatterns");
        if (sel == null) sel = java.util.List.of();
        // Bedrock shows the list all the time: the patterns that need no item, plus those of the pattern item
        java.util.Map<String, Object> show = new java.util.TreeMap<>();
        if (loomCommon.isEmpty()) for (Object h : patternsFor(ItemStack.EMPTY)) loomCommon.put(patternId(h), h);
        show.putAll(loomCommon);
        ItemStack patItem = menu().getSlot(2).getItem();
        if (!patItem.isEmpty()) for (Object h : patternsFor(patItem)) show.put(patternId(h), h);
        for (Object h : sel) show.put(patternId(h), h);
        Object si = rcall(table, "getSelectedBannerPatternIndex");
        int selIdx = si instanceof Number n ? n.intValue() : -1;
        String realSel = selIdx >= 0 && selIdx < sel.size() ? patternId(sel.get(selIdx)) : null;
        // Bedrock: with nothing picked yet, the first pattern shows pressed
        String selId = realSel != null ? realSel : show.isEmpty() ? null : show.keySet().iterator().next();
        int cols = 7, i = 0;
        float x0 = cx0 + 8.2f, top = cy0 + 5.4f;
        int rows = (show.size() + cols - 1) / cols;
        float maxScroll = Math.max(0, rows - (pb - top) / 18f);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        g.enableScissor(px(pl), px(pt), px(pr), px(pb));
        for (java.util.Map.Entry<String, Object> en : show.entrySet()) {
            float x = x0 + (i % cols) * 18, y = top + (i / cols - scroll) * 18;
            i++;
            if (y + 18 < pt || y > pb) continue;
            boolean chosen = en.getKey().equals(selId), hov = over(x, Math.max(y, pt), x + 18, Math.min(y + 18, pb));
            if (chosen) {   // pressed in: dark edge top and left, darker face, light edge bottom and right
                fillU(g, x, y, x + 18, y + 18, 0xFFBCBCBC);
                fillU(g, x, y, x + 17, y + 17, 0xFF3A373A);
                fillU(g, x + 1, y + 1, x + 17, y + 17, 0xFF6E6E6E);
            } else {        // raised: light edges top and left, grey face, dark edge bottom and right
                fillU(g, x, y, x + 18, y + 18, 0xFF3A373A);
                fillU(g, x, y, x + 17, y + 17, 0xFFBCBCBC);
                fillU(g, x + 1, y + 1, x + 17, y + 17, 0xFFA6A5A5);
                fillU(g, x + 2, y + 2, x + 17, y + 17, hov ? 0xFF9C9C9C : 0xFF8A8A8A);
            }
            ZFriends.Tex t = loomIcon(en.getKey());
            if (t != null) ZPlay.drawCover(g, t.id(), px(x + 5.5f), px(y + 2), px(x + 12.5f) - px(x + 5.5f), px(y + 16) - px(y + 2), 20, 40);
            int idx = sel.indexOf(en.getValue());
            if (idx < 0) for (int k = 0; k < sel.size(); k++) if (patternId(sel.get(k)).equals(en.getKey())) { idx = k; break; }
            final int pick = idx;
            if (!en.getKey().equals(realSel) && pick >= 0) hit(x, Math.max(y, pt), x + 18, Math.min(y + 18, pb), () -> {
                if (Boolean.TRUE.equals(rcall(table, "clickMenuButton", minecraft.player, pick)))
                    if (rcall(minecraft.gameMode, "handleInventoryButtonClick", table.containerId, pick) == null && false) System.out.println("[Orevista/Loom] no button click");
            });
        }
        g.disableScissor();
    }

   // ---------------- crafter ----------------

    /** Turns a crafter slot on or off, like Java's crafter screen (the menu and the server both told). */
    private void crafterSlot(int idx, boolean enabled) {
        rcall(table, "setSlotState", idx, enabled);
        try { minecraft.gameMode.getClass().getMethod("handleSlotStateChanged", int.class, int.class, boolean.class).invoke(minecraft.gameMode, idx, table.containerId, enabled); }
        catch (Throwable t) { System.out.println("[Orevista/Crafter] " + t); }
        ZSound.click();
    }

   /** The close "x" inside the panel's top right corner (anvil style). */
    private void closeX(GuiGraphicsExtractor g, float ix0, float iy0) {
        boolean xh = over(ix0 + 162, iy0 + 9, ix0 + 169, iy0 + 16);
        text(g, "x", ix0 + 165.5f, iy0 + 12, xh ? 0xFF000000 : 0xFF4C4C4C, true, false);
        hit(ix0 + 162, iy0 + 9, ix0 + 169, iy0 + 16, this::onClose);
    }

   /**
     * Bedrock's crafter ("Crafter"): title, the 3 x 3 grid (a slot you turned off is a plain light square; click an
     * empty one with nothing in hand to turn it off, again to turn it on), the redstone arrow (red when powered) and
     * the result it would make in a framed box.
     */
    private void crafterPanel(GuiGraphicsExtractor g, float ix0, float iy0) {
        text(g, getTitle().getString(), ix0 + 88, iy0 + 9.3f, 0xFF4C4C4C, true, false);
        closeX(g, ix0, iy0);
        for (int i = 0; i < 9; i++) {
            float x = ix0 + 24.2f + (i % 3) * 18, y = iy0 + 19.4f + (i / 3) * 18;
            menuSlot(g, i, x, y, 18, null);
            if (Boolean.TRUE.equals(rcall(table, "isSlotDisabled", i)) && !image(g, over(x, y, x + 18, y + 18) ? "slot_disabled_hover" : "slot_disabled", x, y, 18, 18))
                fillU(g, x, y, x + 18, y + 18, 0xFFD0D0D0);
        }
        boolean powered = Boolean.TRUE.equals(rcall(table, "isPowered"));
        if (!image(g, powered ? "redstone_arrow_powered" : "redstone_arrow_unpowered", ix0 + 95, iy0 + 38.5f, 18, 18))
            fillU(g, ix0 + 96, iy0 + 46, ix0 + 112, iy0 + 49, powered ? 0xFFE02020 : 0xFF8B8B8B);
        float rx = ix0 + 129, ry = iy0 + 34;
        if (!image(g, "crafter_item_border", rx, ry, 26, 26)) {
            fillU(g, rx, ry, rx + 26, ry + 1, 0xFF8B8B8B); fillU(g, rx, ry + 25, rx + 26, ry + 26, 0xFF8B8B8B);
            fillU(g, rx, ry, rx + 1, ry + 26, 0xFF8B8B8B); fillU(g, rx + 25, ry, rx + 26, ry + 26, 0xFF8B8B8B);
        }
        ItemStack out = menu().getSlot(RESULT).getItem();
        itemAt(g, out, rx + 13, ry + 13, 16, true);
        count(g, out, rx + 22, ry + 22);
        if (over(rx, ry, rx + 26, ry + 26) && !out.isEmpty()) hovered = out;
        text(g, L.t("Inventory"), ix0 + 8, iy0 + 81, 0xFF4C4C4C, false, false);
    }

   // ---------------- stonecutter ----------------

    /** What the stonecutter can make from its input (Java's own list, in its order). */
    private java.util.List<ItemStack> cutterResults() {
        java.util.List<ItemStack> out = new ArrayList<>();
        try {
            Object set = rcall(table, "getVisibleRecipes");
            java.util.List<?> ents = (java.util.List<?>) rcall(set, "entries");
            if (ents == null) return out;
            Object level = minecraft.getClass().getField("level").get(minecraft);
            Object ctx = Class.forName("net.minecraft.world.item.crafting.display.SlotDisplayContext").getMethod("fromLevel", Class.forName("net.minecraft.world.level.Level")).invoke(null, level);
            for (Object en : ents) {
                Object disp = rcall(rcall(en, "recipe"), "optionDisplay");
                Object st = rcall(disp, "resolveForFirstStack", ctx);
                out.add(st instanceof ItemStack is ? is : ItemStack.EMPTY);
            }
        } catch (Throwable t) { System.out.println("[Orevista/Stonecutter] " + t); }
        return out;
    }

   /** The list on the left: what you can cut, 7 per row; the chosen one has a white frame. */
    private void cutterList(GuiGraphicsExtractor g) {
        float pl = cx0 + 4, pt = cy0 + 4, pr = listX1() - 4, pb = cy0 + 162;
        fillU(g, pl, pt, pr, pb, 0xFF5D5D5D);
        java.util.List<ItemStack> res = cutterResults();
        Object si = rcall(table, "getSelectedRecipeIndex");
        int sel = si instanceof Number n ? n.intValue() : -1;
        int cols = 7;
        float x0 = cx0 + 9.5f, top = cy0 + 6.5f;
        int rows = (res.size() + cols - 1) / cols;
        float maxScroll = Math.max(0, rows - (pb - top) / 18f);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        g.enableScissor(px(pl), px(pt), px(pr), px(pb));
        for (int i = 0; i < res.size(); i++) {
            float x = x0 + (i % cols) * 18, y = top + (i / cols - scroll) * 18;
            if (y + 18 < pt || y > pb) continue;
            boolean hov = cell(g, x, y, 18, over(x, Math.max(y, pt), x + 18, Math.min(y + 18, pb)));
            if (i == sel) {
                fillU(g, x, y, x + 18, y + 1, 0xFFFFFFFF); fillU(g, x, y + 17, x + 18, y + 18, 0xFFFFFFFF);
                fillU(g, x, y, x + 1, y + 18, 0xFFFFFFFF); fillU(g, x + 17, y, x + 18, y + 18, 0xFFFFFFFF);
            }
            ItemStack st = res.get(i);
            itemAt(g, st, x + 9, y + 9, 16, false);
            count(g, st, x + 18, y + 18);
            if (hov) hovered = st;
            final int pick = i;
            if (i != sel) hit(x, Math.max(y, pt), x + 18, Math.min(y + 18, pb), () -> {
                if (Boolean.TRUE.equals(rcall(table, "clickMenuButton", minecraft.player, pick)))
                    rcall(minecraft.gameMode, "handleInventoryButtonClick", table.containerId, pick);
            });
        }
        g.disableScissor();
    }

   /** Stonecutter panel: title, input -> arrow -> 26 x 26 result (measured on Bedrock's screen). */
    private void cutterPanel(GuiGraphicsExtractor g, float ix0, float iy0) {
        text(g, getTitle().getString(), ix0 + 88, iy0 + 9.3f, 0xFF4C4C4C, true, false);
        menuSlot(g, 0, ix0 + 42.5f, iy0 + 36.5f, 18, null);
        if (!image(g, "arrow_large", ix0 + 74.3f, iy0 + 38.5f, 18, 12)) fillU(g, ix0 + 74.3f, iy0 + 43, ix0 + 90, iy0 + 46, 0xFF8B8B8B);
        menuSlot(g, RESULT, ix0 + 107, iy0 + 32.5f, 26, null);
        text(g, L.t("Inventory"), ix0 + 8, iy0 + 81, 0xFF4C4C4C, false, false);
    }

   // ---------------- grindstone ----------------

    /** Grindstone ("Repair & Disenchant"): title on the left, two slots one over the other, arrow (crossed when
     *  nothing comes out), result. Places from grindstone_screen.json and Bedrock's own screen. */
    private void grindPanel(GuiGraphicsExtractor g, float ix0, float iy0) {
        text(g, getTitle().getString(), ix0 + 6.5f, iy0 + 12.3f, 0xFF4C4C4C, false, false);
        closeX(g, ix0, iy0);
        ItemStack a = menu().getSlot(0).getItem(), b = menu().getSlot(1).getItem(), out = menu().getSlot(RESULT).getItem();
        menuSlot(g, 0, ix0 + 42.3f, iy0 + 27.7f, 18, null);
        menuSlot(g, 1, ix0 + 42.3f, iy0 + 48.9f, 18, null);
        if (!image(g, "arrow_large", ix0 + 76.3f, iy0 + 39.9f, 22, 15)) fillU(g, ix0 + 76.3f, iy0 + 46, ix0 + 96, iy0 + 49, 0xFF8B8B8B);
        if ((!a.isEmpty() || !b.isEmpty()) && out.isEmpty() && !image(g, "crossout", ix0 + 79.8f, iy0 + 39.9f, 15, 15))
            text(g, "x", ix0 + 87.3f, iy0 + 47.4f, 0xFFFF3030, true, false);
        menuSlot(g, RESULT, ix0 + 114.9f, iy0 + 38.3f, 18, null);
        text(g, L.t("Inventory"), ix0 + 8, iy0 + 81, 0xFF4C4C4C, false, false);
    }

   /** The close / help tab on the right of the cartography table (behind its panel, like Bedrock). */
    private void cartoTab(GuiGraphicsExtractor g, float ix0) {
        float x0 = ix0 + 170, x1 = ix0 + 197.5f, y0 = cy0, y1 = cy0 + 43;
        if (!nine(g, "toolbar_background", x0, y0, x1, y1)) fillU(g, x0, y0, x1, y1, 0xFF484848);
        float bx = ix0 + 178.5f;
        boolean ch = over(bx, cy0 + 6.9f, bx + 15, cy0 + 21.9f);
        if (!image(g, ch ? "close_button_hover_light" : "close_button_default_light", bx, cy0 + 6.9f, 15, 15)) text(g, "x", bx + 7.5f, cy0 + 14.4f, 0xFFFFFFFF, true, false);
        hit(bx, cy0 + 6.9f, bx + 15, cy0 + 21.9f, this::onClose);
        boolean hh = over(bx, cy0 + 22.5f, bx + 15, cy0 + 37.5f);
        if (!image(g, hh ? "how_to_play_button_hover_light" : "how_to_play_button_default_light", bx, cy0 + 22.5f, 15, 15)) text(g, "?", bx + 7.5f, cy0 + 30f, 0xFFFFFFFF, true, false);
        hit(bx, cy0 + 22.5f, bx + 15, cy0 + 37.5f, () -> slide.close(() -> minecraft.gui.setScreen(new ZEncyclopedia(this, helpTopic()))));
    }

   /** A filled map's picture, from the map's own colours (128 x 128), or null. */
    private ZFriends.Tex mapPicture(ItemStack st) {
        try {
            Object comp = Class.forName("net.minecraft.core.component.DataComponents").getField("MAP_ID").get(null);
            Object id = null;
            for (Method m : st.getClass().getMethods()) if (m.getName().equals("get") && m.getParameterCount() == 1) { id = m.invoke(st, comp); break; }
            if (id == null) return null;
            Object level = minecraft.getClass().getField("level").get(minecraft);
            Object data = rcall(level, "getMapData", id);
            if (data == null) return null;
            byte[] cols = (byte[]) data.getClass().getField("colors").get(data);
            String key = id + ":" + java.util.Arrays.hashCode(cols);
            if (key.equals(mapKey) && mapTex != null) return mapTex;
            Method packed = Class.forName("net.minecraft.world.level.material.MapColor").getMethod("getColorFromPackedId", int.class);
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(128, 128, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < 128 * 128; i++) {
                int c = cols[i] & 0xFF;
                img.setRGB(i % 128, i / 128, c / 4 == 0 ? 0 : (Integer) packed.invoke(null, c) | 0xFF000000);
            }
            mapTex = ZFriends.upload(img, "cartography/map");
            mapKey = key;
            return mapTex;
        } catch (Throwable t) { return null; }
    }

   private static String idOf(ItemStack st) { return st == null || st.isEmpty() ? "" : ZCreative.itemId(st); }

   /**
     * Bedrock's cartography table: title, "Map name" with the map's name (Java can't rename here, so it only
     * shows it), map + extra (with "+" between) -> the big 66 x 66 picture of what happens -> result, and under the
     * picture what it does (rename, copy, zoom out, lock).
     */
    private void cartoPanel(GuiGraphicsExtractor g, float ix0, float iy0) {
        text(g, getTitle().getString(), ix0 + 88, iy0 + 10.8f, 0xFF4C4C4C, true, false);
        text(g, L.t("Map Name"), ix0 + 5, iy0 + 24.9f, 0xFF4C4C4C, false, false);
        ItemStack a = menu().getSlot(0).getItem(), b = menu().getSlot(1).getItem(), out = menu().getSlot(RESULT).getItem();
        float bx0 = ix0 + 5, by0 = iy0 + 30.5f, bx1 = ix0 + 170, by1 = iy0 + 50;
        fillU(g, bx0, by0, bx1, by1, 0xFF1E1E1E);
        fillU(g, bx0 + 1, by0 + 1, bx1 - 1, by1 - 1, 0xFF5E5E5E);
        if (!a.isEmpty()) text(g, a.getHoverName().getString(), bx0 + 3, (by0 + by1) / 2f, 0xFFFFFFFF, false, false);
        menuSlot(g, 0, ix0 + 6.3f, iy0 + 58.9f, 18, null);
        if (!image(g, "anvil-plus", ix0 + 8.8f, iy0 + 80.9f, 13, 13)) text(g, "+", ix0 + 15.3f, iy0 + 87.4f, 0xFF8B8B8B, true, false);
        menuSlot(g, 1, ix0 + 6.3f, iy0 + 98.2f, 18, null);
        if (!image(g, "arrow", ix0 + 31.2f, iy0 + 80.9f, 16, 13)) fillU(g, ix0 + 31.2f, iy0 + 86, ix0 + 47, iy0 + 89, 0xFF8B8B8B);
        // the picture
        String ia = idOf(a), ib = idOf(b), pic, what = null;
        if (a.isEmpty()) pic = "cartography_table_empty";
        else if (ib.equals("minecraft:paper")) { pic = "cartography_table_zoom"; what = L.t("Zoom Out Map"); }
        else if (ib.equals("minecraft:map")) { pic = "cartography_table_copy"; what = L.t("Copy Map"); }
        else if (ib.equals("minecraft:glass_pane")) { pic = "cartography_table_glass"; what = L.t("Lock Map"); }
        else { pic = "cartography_table_map"; what = L.t("Rename Map"); }
        float mx0 = ix0 + 54.7f, my0 = iy0 + 54.7f;
        if (!image(g, pic, mx0, my0, 66, 66)) fillU(g, mx0, my0, mx0 + 66, my0 + 66, 0xFF8A5A30);
        if (pic.equals("cartography_table_map") && ia.equals("minecraft:filled_map")) {
            ZFriends.Tex t = mapPicture(a);
            if (t != null) ZPlay.drawCover(g, t.id(), px(mx0 + 5), px(my0 + 5), px(mx0 + 61) - px(mx0 + 5), px(my0 + 61) - px(my0 + 5), 128, 128);
        }
        if (!image(g, "arrow", ix0 + 124, iy0 + 80.9f, 16, 13)) fillU(g, ix0 + 124, iy0 + 86, ix0 + 140, iy0 + 89, 0xFF8B8B8B);
        menuSlot(g, RESULT, ix0 + 143.3f, iy0 + 74.8f, 26, null);
        if (what != null) text(g, what, ix0 + 87.7f, iy0 + 125.7f, 0xFF4C4C4C, true, false);
        text(g, L.t("Inventory"), ix0 + 8, iy0 + 81 + extraH, 0xFF4C4C4C, false, false);
    }

   // ---------------- anvil ----------------

    private Object anvilCall(String m) { try { return table.getClass().getMethod(m).invoke(table); } catch (Throwable t) { return null; } }

   private static boolean hasComponent(ItemStack st, String field) {
        try {
            Object c = Class.forName("net.minecraft.core.component.DataComponents").getField(field).get(null);
            for (Method m : st.getClass().getMethods())
                if (m.getName().equals("has") && m.getParameterCount() == 1) return Boolean.TRUE.equals(m.invoke(st, c));
        } catch (Throwable ignored) {}
        return false;
    }

   /** Like Java's anvil: the new name goes to the menu and to the server (the item's own name = no rename). */
    private void sendRename() {
        try {
            ItemStack in = menu().getSlot(0).getItem();
            String s = rename;
            if (in.isEmpty() || (!hasComponent(in, "CUSTOM_NAME") && s.equals(in.getHoverName().getString()))) s = "";
            Object ok = table.getClass().getMethod("setItemName", String.class).invoke(table, s);
            if (Boolean.FALSE.equals(ok)) return;
            Object pkt = Class.forName("net.minecraft.network.protocol.game.ServerboundRenameItemPacket").getConstructor(String.class).newInstance(s);
            Object conn = minecraft.player.getClass().getField("connection").get(minecraft.player);
            for (Method m : conn.getClass().getMethods())
                if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(pkt)) { m.invoke(conn, pkt); break; }
        } catch (Throwable t) { System.out.println("[Orevista/Anvil] rename " + t); }
    }

   /**
     * Bedrock's anvil panel (places measured on its own screen): hammer icon, "Repair & Name" with a small x,
     * the name box, item + addition -> result (a red cross over the arrow when nothing comes out), and the cost in
     * green (red when you can't pay) on a grey strip.
     */
    private void anvilPanel(GuiGraphicsExtractor g, float ix0, float iy0) {
        ItemStack in = menu().getSlot(0).getItem(), add = menu().getSlot(1).getItem(), out = menu().getSlot(RESULT).getItem();
        boolean same = in.isEmpty() ? anvilSeen.isEmpty() : !anvilSeen.isEmpty() && ItemStack.isSameItemSameComponents(in, anvilSeen) && in.getCount() == anvilSeen.getCount();
        if (!same) {   // a new item in the first slot: its name in the box (like Java and Bedrock)
            anvilSeen = in.copy();
            rename = in.isEmpty() ? "" : in.getHoverName().getString();
            if (in.isEmpty() && renameFocus) { renameFocus = false; textInput(false); }
        }
        if (!image(g, "anvil_icon", ix0 + 6, iy0 + 10, 30, 30)) itemAt(g, icon("minecraft:anvil"), ix0 + 21, iy0 + 25, 24, false);
        text(g, getTitle().getString(), ix0 + 104.2f, iy0 + 13, 0xFF4C4C4C, true, false);
        boolean xh = over(ix0 + 162, iy0 + 9, ix0 + 169, iy0 + 16);
        text(g, "x", ix0 + 165.5f, iy0 + 12, xh ? 0xFF000000 : 0xFF4C4C4C, true, false);
        hit(ix0 + 162, iy0 + 9, ix0 + 169, iy0 + 16, this::onClose);
        // the name box (text_edit_box): grey and empty until there is an item
        float bx0 = ix0 + 39, by0 = iy0 + 20, bx1 = ix0 + 170.5f, by1 = iy0 + 40;
        boolean on = !in.isEmpty();
        fillU(g, bx0, by0, bx1, by1, on ? 0xFF000000 : 0xFF636363);
        fillU(g, bx0 + 1, by0 + 1, bx1 - 1, by1 - 1, on ? 0xFFB2B2B2 : 0xFFBCBCBC);
        fillU(g, bx0 + 1, by0 + 1, bx1 - 1, by1 - 2, on ? 0xFF464446 : 0xFF868586);
        fillU(g, bx0 + 1, by0 + 2, bx1 - 1, by1 - 2, on ? 0xFF5E5E5E : 0xFF929292);
        if (on) {
            String shown = rename + (renameFocus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
            while (font.width(shown) > bx1 - bx0 - 6 && shown.length() > 1) shown = shown.substring(1);
            ZSel.mark(g, this, renameFocus, font, shown, rename, px(bx0 + 3), px((by0 + by1) / 2f - 4), P);
            text(g, shown, bx0 + 3, (by0 + by1) / 2f, 0xFFFFFFFF, false, false);
            hit(bx0, by0, bx1, by1, () -> { renameFocus = true; textInput(true); });
        }
        // item + addition -> result
        menuSlot(g, 0, ix0 + 20, iy0 + 47, 18, null);
        if (!image(g, "anvil-plus", ix0 + 54.2f, iy0 + 49.6f, 13, 13)) text(g, "+", ix0 + 60.7f, iy0 + 56, 0xFF8B8B8B, true, false);
        menuSlot(g, 1, ix0 + 74.5f, iy0 + 47, 18, null);
        if (!image(g, "arrow_large", ix0 + 106.5f, iy0 + 49.3f, 18, 12)) fillU(g, ix0 + 106.5f, iy0 + 54, ix0 + 122, iy0 + 57, 0xFF8B8B8B);
        if ((!in.isEmpty() || !add.isEmpty()) && out.isEmpty() && !image(g, "crossout", ix0 + 106.5f, iy0 + 49.3f, 18, 12))
            text(g, "x", ix0 + 115.5f, iy0 + 55.3f, 0xFFFF3030, true, false);
        menuSlot(g, RESULT, ix0 + 129, iy0 + 47, 18, null);
        // the cost, right-aligned under the slots on a grey strip
        Object c = anvilCall("getCost");
        int cost = c instanceof Number n ? n.intValue() : 0;
        if (cost > 0) {
            boolean free = false;
            try { Object ab = minecraft.player.getClass().getMethod("getAbilities").invoke(minecraft.player); free = ab.getClass().getField("instabuild").getBoolean(ab); } catch (Throwable ignored) {}
            int lvl = 0;
            try { lvl = minecraft.player.getClass().getField("experienceLevel").getInt(minecraft.player); } catch (Throwable ignored) {}
            String msg; int col;
            if (cost >= 40 && !free) { msg = L.t("Too Expensive!"); col = 0xFFFF6060; }
            else if (out.isEmpty()) msg = null;
            else { msg = L.t("Enchantment Cost: %s").replace("%s", String.valueOf(cost)); col = free || lvl >= cost ? 0xFF7FFF1F : 0xFFFF6060; }
            if (msg != null) {
                int colour = cost >= 40 && !free ? 0xFFFF6060 : (free || lvl >= cost ? 0xFF7FFF1F : 0xFFFF6060);
                float tr = ix0 + 170.3f, tw = font.width(msg);
                fillU(g, tr - tw - 3.5f, iy0 + 66, Math.min(ix0 + 174, tr + 3.7f), iy0 + 76.5f, 0xFF8B8B8B);
                text(g, msg, tr - tw, iy0 + 71.2f, colour, false, true);
            }
        }
        text(g, L.t("Inventory"), ix0 + 8, iy0 + 81, 0xFF4C4C4C, false, false);
    }

   /**
     * The flame (13 x 13: burns down from the top as the fuel runs out, only smoke when it is out) and the arrow
     * (22 x 15: fills white from the left while an item cooks), with Bedrock's own pictures.
     */
    private void furnaceGauges(GuiGraphicsExtractor g, float ix0, float iy0) {
        float fx = ix0 + 51.7f, fy = iy0 + 35.1f;
        boolean lit = furnaceValue("isLit", 0) > 0;
        float litP = Math.max(0, Math.min(1, furnaceValue("getLitProgress", 0)));
        if (!image(g, "flame_empty_image", fx, fy, 13, 13)) fillU(g, fx + 4, fy + 2, fx + 9, fy + 12, 0x408B8B8B);
        if (lit && litP > 0) {
            float h = 13 * litP;
            g.enableScissor(px(fx), px(fy + 13 - h), px(fx + 13), px(fy + 13));
            if (!image(g, "flame_full_image", fx, fy, 13, 13)) fillU(g, fx + 3, fy + 3, fx + 10, fy + 13, 0xFFFFB000);
            g.disableScissor();
        }
        float ax = ix0 + 76.7f, ay = iy0 + 34.5f;
        float cook = Math.max(0, Math.min(1, furnaceValue("getBurnProgress", 0)));
        if (!image(g, "arrow_inactive", ax, ay, 22, 15)) fillU(g, ax, ay + 5.5f, ax + 18, ay + 9.5f, 0xFF8B8B8B);
        if (cook > 0) {
            g.enableScissor(px(ax), px(ay), px(ax + 22 * cook), px(ay + 15));
            if (!image(g, "arrow_active", ax, ay, 22, 15)) fillU(g, ax, ay + 5.5f, ax + 18, ay + 9.5f, 0xFFFFFFFF);
            g.disableScissor();
        }
    }

   /** The live player inside the black preview, looking at the cursor (vanilla's renderer, in GUI pixels). */
    private void playerModel(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1) {
        try {
            Class<?> invScreen = Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen");
            g.pose().pushMatrix();
            g.pose().scale(gs, gs);
            int gx0 = Math.round(px(x0) / (float) gs), gy0 = Math.round((px(y0) + slideY) / (float) gs), gx1 = Math.round(px(x1) / (float) gs), gy1 = Math.round((px(y1) + slideY) / (float) gs);
            int scale = Math.round(30 * P / (float) gs);
            for (Method m : invScreen.getMethods())
                if (m.getName().equals("extractEntityInInventoryFollowsMouse") && m.getParameterCount() == 10) {
                    m.invoke(null, g, gx0, gy0, gx1, gy1, scale, 0.0625f, (float) mx, (float) my, minecraft.player);
                    break;
                }
            g.pose().popMatrix();
        } catch (Throwable t) { try { g.pose().popMatrix(); } catch (Throwable ignored) {} }
    }

   private void tooltip(GuiGraphicsExtractor g, String name) {
        int tw = font.width(name);
        float mu = mxp / (float) P, mv = myp / (float) P;
        float x = mu + 6, y = mv - 9;
        if (x + tw + 8 > Wu) x = mu - tw - 14;
        if (!nine(g, "purpleBorder", x, y, x + tw + 8, y + 14)) {
            fillU(g, x, y, x + tw + 8, y + 14, 0xF0100010);
            fillU(g, x + 1, y + 1, x + tw + 7, y + 2, 0xFF2D0B60); fillU(g, x + 1, y + 12, x + tw + 7, y + 13, 0xFF2D0B60);
            fillU(g, x + 1, y + 1, x + 2, y + 13, 0xFF2D0B60); fillU(g, x + tw + 6, y + 1, x + tw + 7, y + 13, 0xFF2D0B60);
        }
        text(g, name, x + 4, y + 7.5f, 0xFFFFFFFF, false, true);
    }

   // ---------------- creative tabs ----------------

    private static Object call(Object o, String name, Object... args) {
        if (o == null) return null;
        for (Method m : o.getClass().getMethods())
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                try { return m.invoke(o, args); } catch (Throwable ignored) {}
            }
        return null;
    }

   private void rebuildTabs() {
        try {
            LocalPlayer p = minecraft.player;
            Object conn = p.getClass().getField("connection").get(p);
            Object flags = call(conn, "enabledFeatures");
            boolean op = false;
            try {
                Object opts = minecraft.getClass().getField("options").get(minecraft);
                op = Boolean.TRUE.equals(call(p, "canUseGameMasterBlocks")) && Boolean.TRUE.equals(call(call(opts, "operatorItemsTab"), "get"));
            } catch (Throwable ignored) {}
            Object level = minecraft.getClass().getField("level").get(minecraft);
            Object reg = call(level, "registryAccess");
            for (Method m : CreativeModeTabs.class.getMethods())
                if (m.getName().equals("tryRebuildTabContents") && m.getParameterCount() == 3) { m.invoke(null, flags, op, reg); break; }
        } catch (Throwable t) { System.out.println("[Orevista/Inventory] tabs " + t); }
    }

   private static String tabKey(CreativeModeTab t) {
        try {
            Object c = call(t.getDisplayName(), "getContents");
            Object k = call(c, "getKey");
            return k == null ? "" : k.toString();
        } catch (Throwable e) { return ""; }
    }

   private static int bedrockCategory(CreativeModeTab t) {
        Object type = call(t, "getType");
        if (type != null && !String.valueOf(type).equals("CATEGORY")) return -1;
        String k = tabKey(t);
        if (k.endsWith("buildingBlocks") || k.endsWith("coloredBlocks")) return T_BUILD;
        if (k.endsWith("combat") || k.endsWith("tools")) return T_EQUIP;
        if (k.endsWith("natural")) return T_NATURE;
        return T_ITEMS;
    }

   /** Search: the name, or any tooltip line (enchantment, effect...) for items with more than a name. */
    private boolean matches(ItemStack st, String f) {
        if (ZForm.norm(st.getHoverName().getString()).contains(f)) return true;
        String t = tipText.computeIfAbsent(st, k -> ZForm.norm(ZTip.plain(ZTip.lines(k))));
        return t.contains(f);
    }

   /** Bedrock category of an item: the one of the Java creative tab that lists it (unlisted: Objetos). */
    private int itemCategory(ItemStack st) {
        if (ITEM_CAT.isEmpty()) {
            try {
                for (CreativeModeTab t : CreativeModeTabs.allTabs()) {
                    int bc = bedrockCategory(t);
                    if (bc < 0) continue;
                    for (ItemStack s : t.getDisplayItems()) ITEM_CAT.putIfAbsent(s.getItem(), bc);
                }
            } catch (Throwable ignored) {}
        }
        return ITEM_CAT.getOrDefault(st.getItem(), T_ITEMS);
    }

   /** Survival: the recipes from Java's recipe book, sorted into Bedrock's tabs, red when you can't make them. */
    private void buildRecipes() {
        if (anvil || loom || brew || smith || crafter || cutter || grind || carto) return;
        try {
            if (recipesSig != invSig) {
                if (furnace > 0) allRecipes = ZRecipes.listFurnace(furnace, menu().getSlot(0).getItem());
                else {
                    List<ItemStack> grid = new ArrayList<>();
                    int n = table != null ? 9 : 4;
                    for (int i = 0; i < n; i++) grid.add(menu().getSlot(CRAFT0 + i).getItem());
                    allRecipes = ZRecipes.list(table != null ? 3 : 2, grid);
                }
                recipesSig = invSig;
                java.util.Arrays.fill(recipeTabCount, 0);
                for (ZRecipes.Entry e : allRecipes) recipeTabCount[category(e.result)]++;
                if (tab != T_ALL && recipeTabCount[tab] == 0) for (int t : TAB_ORDER) if (recipeTabCount[t] > 0) { tab = t; break; }
            }
            String f = ZForm.norm(search.trim());
            for (ZRecipes.Entry e : allRecipes) {
                if (craftFilter && !e.craftable) continue;
                if (tab == T_ALL ? !(f.isEmpty() || matches(e.result, f)) : category(e.result) != tab) continue;
                recipes.add(e);
                addCell(e.result, null, false);
            }
        } catch (Throwable t) { System.out.println("[Orevista/Inventory] recipes " + t); }
    }

   /** Changes whenever an item in the inventory or the crafting grid changes (the recipe list follows it). */
    private int inventorySignature() {
        int h = 1;
        try {
            for (Slot sl : menu().slots) {
                ItemStack st = sl.getItem();
                h = h * 31 + (st == null || st.isEmpty() ? 0 : System.identityHashCode(st.getItem()) * 67 + st.getCount());
            }
        } catch (Throwable ignored) {}
        return h;
    }

   private void addCell(ItemStack st, ZCreative.Group g, boolean open) { items.add(st); cellGroup.add(g); cellOpen.add(open); }

   private void refresh() {
        String view = tab + "|" + search + "|" + craftFilter;
        String key = creative ? view : view + "|" + invSig;
        if (key.equals(builtFor)) return;
        builtFor = key;
        if (view.equals(lastView)) keepScroll = true;   // only the inventory changed: stay where you were
        lastView = view;
        items.clear(); cellGroup.clear(); cellOpen.clear(); recipes.clear();
        if (!keepScroll) scroll = 0;
        keepScroll = false;
        if (!creative) { buildRecipes(); return; }
        if (tab == T_INV) return;
        try {
            // Java's creative items once each, with the Bedrock category each Java tab maps to
            List<ItemStack> all = new ArrayList<>();
            java.util.Map<ItemStack, Integer> catOf = new java.util.IdentityHashMap<>();
            java.util.Map<Object, List<ItemStack>> seen = new java.util.IdentityHashMap<>();
            for (CreativeModeTab t : CreativeModeTabs.allTabs()) {
                int bc = bedrockCategory(t);
                if (bc < 0) continue;
                for (ItemStack st : t.getDisplayItems()) {
                    List<ItemStack> same = seen.computeIfAbsent(st.getItem(), k -> new ArrayList<>());
                    boolean dup = false;
                    for (ItemStack o : same) if (ItemStack.isSameItemSameComponents(o, st)) { dup = true; break; }
                    if (dup) continue;
                    same.add(st);
                    all.add(st);
                    catOf.put(st, bc - T_BUILD);
                }
            }
            if (!ZPrefs.creativeBedrock) {   // Java's order, no groups
                String f = ZForm.norm(search.trim());
                for (ItemStack st : all)
                    if ((tab == T_ALL || catOf.getOrDefault(st, 2) == tab - T_BUILD) && (tab != T_ALL || f.isEmpty() || ZForm.norm(st.getHoverName().getString()).contains(f))) addCell(st, null, false);
                return;
            }
            List<ZCreative.Category> cats = ZCreative.categories(all, st -> catOf.getOrDefault(st, 2));
            if (tab == T_ALL) {   // Bedrock's search tab: every item in category order, groups opened, no buttons
                String f = ZForm.norm(search.trim());
                for (ZCreative.Category c : cats)
                    for (Object n : c.nodes) {
                        List<ItemStack> list = n instanceof ZCreative.Group g ? g.items : List.of((ItemStack) n);
                        for (ItemStack st : list)
                            if (f.isEmpty() || matches(st, f)) addCell(st, null, false);
                    }
                return;
            }
            ZCreative.Category c = cats.get(tab - T_BUILD);
            for (Object n : c.nodes) {
                if (n instanceof ZCreative.Group g) {
                    boolean open = openGroups.contains(g.key);
                    addCell(g.icon, g, open);
                    if (open) for (ItemStack st : g.items) addCell(st, null, true);
                } else addCell((ItemStack) n, null, false);
            }
        } catch (Throwable t) { System.out.println("[Orevista/Inventory] items " + t); }
    }

   // ---------------- helpers ----------------

    private AbstractContainerMenu menu() { return table != null ? table : minecraft.player.inventoryMenu; }

   private ItemStack carried() {
        if (!serverHeld()) return held;
        ItemStack c = menu().getCarried();
        return c == null ? ItemStack.EMPTY : c;
    }

   private static ItemStack stackOf(String id) {
        try {
            Object reg = Class.forName("net.minecraft.core.registries.BuiltInRegistries").getField("ITEM").get(null);
            Object item = call(reg, "getValue", Identifier.fromNamespaceAndPath("minecraft", id.substring(id.indexOf(':') + 1)));
            for (var c : ItemStack.class.getConstructors())
                if (c.getParameterCount() == 1 && c.getParameterTypes()[0].isInstance(item)) return (ItemStack) c.newInstance(item);
        } catch (Throwable ignored) {}
        return ItemStack.EMPTY;
    }

   static ItemStack icon(String id) { return ICONS.computeIfAbsent(id, ZInventory::stackOf); }

   // ---------------- input ----------------

    private Hit hitAt(double x, double y) {
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) {
                if (b.length > 4) return new Hit(b[4], b[5]);
                return new Hit(2, i);
            }
        }
        return null;
    }

   /** The item list panel on the left (creative list or recipe book), in screen pixels. */
    private boolean overList(double x, double y) {
        return showList() && x >= px(cx0) && x < px(listX1()) && y >= px(cy0) && y < px(cy0 + 166);
    }

   /** Creative: the item in the hand disappears. */
    private void deleteHeld() {
        if (carried().isEmpty()) return;
        if (serverHeld()) {   // the hand is the server's (a crafting table): put it in a free slot and empty that slot
            int tmp = firstEmpty();
            if (tmp >= 0) { input(tmp, 0, ContainerInput.PICKUP); setCreative(tmp, ItemStack.EMPTY); }
        } else held = ItemStack.EMPTY;
        origin = -1;
    }

   private boolean insideUi(double x, double y) {
        boolean in = false;
        if (showList()) in |= x >= px(cx0) && x < px(listX1()) && y >= px(cy0 - 23) && y < px(cy0 + 166);
        if (showInv()) in |= x >= px(invX0()) && x < px(invX0() + 176) && y >= px(cy0) && y < px(cy0 + 166 + extraH);
        if (carto) in |= x >= px(invX0() + 170) && x < px(invX0() + 198) && y >= px(cy0) && y < px(cy0 + 43);
        if (showList() && showInv()) in |= x >= px(cx0 + 146) && x < px(cx0 + 150) && y >= px(cy0) && y < px(cy0 + 166);
        in |= x >= px(toolbarX1() - toolbarW()) && x < px(toolbarX1()) && y >= px(cy0 - 23) && y < px(cy0);
        if (layoutMode == L_CREATIVE) in |= x >= px(cx0 + 76) && x < px(cx0 + 250) && y >= px(cy0 + 161) && y < px(cy0 + 189);
        return in;
    }

   /** Minecraft 26.x numbers mouse buttons like SDL (1 left, 2 middle, 3 right); older versions like GLFW (0, 2, 1). */
    static boolean rightButton(MouseButtonEvent e) {
        int b = e.button();
        if (RIGHT < 0) {
            try { RIGHT = Class.forName("com.mojang.blaze3d.platform.InputConstants").getField("MOUSE_BUTTON_RIGHT").getInt(null); } catch (Throwable t) { RIGHT = 1; }
        }
        return b == RIGHT;
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();   // a click lets go of a Ctrl+A selection
        if (minecraft.player == null || slide.closing()) return true;
        long now = System.currentTimeMillis();
        if (buttonDown && now - lastClick < 400) return true;   // the same press reported twice
        buttonDown = true; lastClick = now;
        int button = rightButton(e) ? 1 : 0;   // inside this screen: 0 = left, 1 = right (like the click packet)
        boolean shift = e.hasShiftDown();
        double ex = e.x() * gs, ey = e.y() * gs;
        if (barGeom != null && ex >= px(barGeom[0]) && ex < px(barGeom[2]) && ey >= px(barGeom[1]) && ey < px(barGeom[3])) { dragBar = true; dragScroll(ey); return true; }
        Hit h = hitAt(ex, ey);
        if (searchFocus && (h == null || h.kind != 2)) { searchFocus = false; textInput(false); }
        if (renameFocus && (h == null || h.kind != 2)) { renameFocus = false; textInput(false); }
        // creative: an item let go over the item list on the left is deleted (Bedrock)
        if (creative && !carried().isEmpty() && overList(ex, ey) && (h == null || h.kind == 0)) { deleteHeld(); return true; }
        if (h == null) {
            if (!insideUi(ex, ey)) dropHeld(button);
            else putBack();           // a click on the panel (not on a slot) lets go of the item
            return true;
        }
        if (h.kind == 2) { Runnable r = actions.get(h.index); if (r != null) { r.run(); ZSound.click(); } return true; }
        if (h.kind == 3) {   // a recipe: fill the crafting grid with it (Shift: as many as you can)
            if (h.index < recipes.size()) { ZRecipes.place(menu().containerId, recipes.get(h.index).id, shift); ZSound.click(); }
            return true;
        }
        // double click on a slot with the item in hand: gather every matching stack into the hand (like Java)
        if (h.kind == 1 && button == 0 && !shift && h.index == lastSlot && now - lastSlotAt < 300 && !carried().isEmpty()) {
            lastSlotAt = 0;
            gatherAll(h.index);
            return true;
        }
        if (crafter && h.kind == 1 && h.index < 9 && button == 0 && !shift && !menu().getSlot(h.index).hasItem()) {
            boolean dis = Boolean.TRUE.equals(rcall(table, "isSlotDisabled", h.index));
            if (dis) { crafterSlot(h.index, true); return true; }                       // a disabled slot: turned back on
            if (carried().isEmpty()) { crafterSlot(h.index, false); return true; }      // an empty slot, empty hand: turned off
        }
        if (h.kind == 1) { lastSlot = h.index; lastSlotAt = now; }
        // something in hand over a slot: wait to see if the mouse is dragged over more slots (spread the stack)
        if (h.kind == 1 && !shift && !carried().isEmpty() && h.index != RESULT) {
            qc = true; qcButton = button; qcSlots.clear(); qcStart = h.index;
            if (canSpreadTo(h.index)) qcSlots.add(h.index);
            return true;
        }
        boolean wasEmpty = carried().isEmpty();
        if (h.kind == 0) clickList(h.index, button, shift);
        else clickSlot(h.index, button, shift);
        if (wasEmpty && !carried().isEmpty()) origin = h.kind == 1 ? h.index : -1;
        // picked something up with this press: releasing over another slot drops it there (drag and drop)
        pressHit = wasEmpty && !shift && !carried().isEmpty() ? h : null;
        return true;
    }

   /** Back to the slot it came from (or the first free one); nothing free: drop it. */
    private void putBack() {
        ItemStack c = carried();
        if (c.isEmpty()) return;
        int target = -1;
        if (origin >= 0 && origin < menu().slots.size()) {
            ItemStack o = menu().getSlot(origin).getItem();
            if (o.isEmpty() || ItemStack.isSameItemSameComponents(o, c)) target = origin;
        }
        if (target < 0) target = firstEmpty();
        if (target < 0) { dropHeld(0); return; }
        if (serverHeld()) input(target, 0, ContainerInput.PICKUP);
        else clickSlot(target, 0, false);
        origin = -1;
    }

   private void clickList(int li, int button, boolean shift) {
        if (!creative || li >= items.size()) return;
        ZCreative.Group grp = cellGroup.get(li);
        if (grp != null && carried().isEmpty()) {
            if (!openGroups.remove(grp.key)) openGroups.add(grp.key);
            builtFor = null; keepScroll = true;
            return;
        }
        ItemStack st = items.get(li);
        int max = menu().getSlot(MAIN0).getMaxStackSize(st);
        // Bedrock: a click takes a full stack into the hand, Shift + click puts a full stack straight into the
        // inventory, a right click takes one (each one more adds one); a different item in the hand is thrown away
        ItemStack c = carried();
        if (shift && button == 0) {
            int tmp = firstEmpty();
            if (tmp >= 0) setCreative(tmp, st.copyWithCount(max));
            return;
        }
        boolean same = !c.isEmpty() && ItemStack.isSameItemSameComponents(c, st);
        if (!c.isEmpty() && !same) {
            if (serverHeld()) { int tmp = firstEmpty(); if (tmp >= 0) { input(tmp, 0, ContainerInput.PICKUP); setCreative(tmp, ItemStack.EMPTY); } }
            else held = ItemStack.EMPTY;
            return;
        }
        int n = button == 1 ? Math.min(max, (same ? c.getCount() : 0) + 1) : max;
        if (same && n == c.getCount()) return;
        if (serverHeld()) {
            // the held stack is the server's: build the new stack in a free slot with the creative packet and pick it up
            int tmp = firstEmpty();
            if (tmp < 0) return;
            if (same) input(tmp, 0, ContainerInput.PICKUP);       // put the current one down there first
            setCreative(tmp, st.copyWithCount(n));
            input(tmp, 0, ContainerInput.PICKUP);
            return;
        }
        held = st.copyWithCount(n);
    }

   private int firstEmpty() {
        for (int i = HOTBAR0; i < HOTBAR0 + 9; i++) if (menu().getSlot(i).getItem().isEmpty()) return i;
        for (int i = MAIN0; i < MAIN0 + 27; i++) if (menu().getSlot(i).getItem().isEmpty()) return i;
        return -1;
    }

   private void setCreative(int idx, ItemStack st) {
        Slot sl = menu().getSlot(idx);
        sl.set(st.copy());   // separate copies: the packet is written later on the network thread
        st = st.copy();
        int invIdx = table == null ? idx : brew ? idx + 4 : loom || smith ? idx + 5 : cutter ? idx + 7 : crafter ? idx : furnace > 0 || anvil || grind || carto ? idx + 6 : idx - 1;   // the creative packet always uses the inventory menu's numbers
        try { minecraft.gameMode.handleCreativeModeItemAdd(st, invIdx); } catch (Throwable t) { System.out.println("[Orevista/Inventory] set " + t); }
    }

   private void input(int idx, int button, ContainerInput in) {
        try { minecraft.gameMode.handleContainerInput(menu().containerId, idx, button, in, minecraft.player); }
        catch (Throwable t) { System.out.println("[Orevista/Inventory] click " + t); }
    }

   private void clickSlot(int idx, int button, boolean shift) {
        if (serverHeld()) {
            if (shift) { if (carried().isEmpty()) input(idx, 0, ContainerInput.QUICK_MOVE); return; }
            input(idx, button == 1 ? 1 : 0, ContainerInput.PICKUP);
            return;
        }
        if (shift || idx == RESULT) { if (carried().isEmpty()) input(idx, 0, ContainerInput.QUICK_MOVE); return; }
        // creative: the held stack is ours, slots are set with the creative packet
        Slot sl = menu().getSlot(idx);
        ItemStack in = sl.getItem();
        if (held.isEmpty()) {
            if (in.isEmpty()) return;
            if (button == 1) {
                int take = (in.getCount() + 1) / 2;
                held = in.copyWithCount(take);
                setCreative(idx, in.getCount() - take <= 0 ? ItemStack.EMPTY : in.copyWithCount(in.getCount() - take));
            } else { held = in.copy(); setCreative(idx, ItemStack.EMPTY); }
            return;
        }
        if (!sl.mayPlace(held)) return;
        int max = sl.getMaxStackSize(held);
        if (in.isEmpty()) {
            int put = button == 1 ? 1 : Math.min(max, held.getCount());
            setCreative(idx, held.copyWithCount(put));
            held = held.getCount() - put <= 0 ? ItemStack.EMPTY : held.copyWithCount(held.getCount() - put);
        } else if (ItemStack.isSameItemSameComponents(in, held)) {
            int room = max - in.getCount();
            if (room <= 0) return;
            int put = Math.min(room, button == 1 ? 1 : held.getCount());
            setCreative(idx, in.copyWithCount(in.getCount() + put));
            held = held.getCount() - put <= 0 ? ItemStack.EMPTY : held.copyWithCount(held.getCount() - put);
        } else if (held.getCount() <= max) {
            ItemStack old = in.copy();
            setCreative(idx, held.copy());
            held = old;
        }
    }

   private void dropHeld(int button) {
        if (!serverHeld()) {
            if (held.isEmpty()) return;
            ItemStack drop = button == 1 ? held.copyWithCount(1) : held;
            try { minecraft.gameMode.handleCreativeModeItemDrop(drop.copy()); } catch (Throwable ignored) {}
            held = button == 1 && held.getCount() > 1 ? held.copyWithCount(held.getCount() - 1) : ItemStack.EMPTY;
        } else if (!carried().isEmpty()) input(-999, button == 1 ? 1 : 0, ContainerInput.PICKUP);
    }

   private void dragScroll(double y) {
        if (barGeom == null) return;
        float top = barGeom[1], track = barGeom[4], thumb = barGeom[5], max = barGeom[6];
        float f = (float) (y / P - top - thumb / 2f) / Math.max(1, track - thumb);
        scroll = Math.max(0, Math.min(1, f)) * max;
    }

   @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragBar) dragScroll(e.y() * gs);
        else if (qc) {
            Hit h = hitAt(e.x() * gs, e.y() * gs);
            if (h != null && h.kind == 1 && !qcSlots.contains(h.index) && canSpreadTo(h.index) && carried().getCount() > qcSlots.size()) qcSlots.add(h.index);
        }
        return true;
    }

   /** A slot the held stack can be spread into: empty, or the same item with room. */
    private boolean canSpreadTo(int idx) {
        if (idx < 0 || idx >= menu().slots.size() || idx == RESULT) return false;
        ItemStack c = carried();
        if (c.isEmpty()) return false;
        Slot sl = menu().getSlot(idx);
        if (!sl.mayPlace(c)) return false;
        ItemStack in = sl.getItem();
        return in == null || in.isEmpty() || (ItemStack.isSameItemSameComponents(in, c) && in.getCount() < sl.getMaxStackSize(c));
    }

   /** Mouse up after pressing with something in hand: one slot = a normal click; more = spread the stack over them. */
    private void finishSpread() {
        qc = false;
        List<Integer> sl = new ArrayList<>(qcSlots);
        qcSlots.clear();
        if (sl.size() <= 1) { clickSlot(sl.isEmpty() ? qcStart : sl.get(0), qcButton, false); return; }
        int type = qcButton == 1 ? 1 : 0;
        if (serverHeld()) {
            input(-999, mask(0, type), ContainerInput.QUICK_CRAFT);
            for (int i : sl) input(i, mask(1, type), ContainerInput.QUICK_CRAFT);
            input(-999, mask(2, type), ContainerInput.QUICK_CRAFT);
            return;
        }
        // creative: the held stack is ours, so share it out here
        int per = type == 1 ? 1 : Math.max(1, held.getCount() / sl.size());
        for (int i : sl) {
            if (held.isEmpty()) break;
            Slot s = menu().getSlot(i);
            ItemStack in = s.getItem();
            int have = in == null || in.isEmpty() ? 0 : in.getCount();
            int put = Math.min(Math.min(per, held.getCount()), s.getMaxStackSize(held) - have);
            if (put <= 0) continue;
            setCreative(i, held.copyWithCount(have + put));
            held = held.getCount() - put <= 0 ? ItemStack.EMPTY : held.copyWithCount(held.getCount() - put);
        }
    }

   private static int mask(int header, int type) { return (header & 3) | ((type & 3) << 2); }

   /** Double click: every stack of the same item in the inventory comes to the hand, up to a full stack. */
    private void gatherAll(int idx) {
        if (serverHeld()) { input(idx, 0, ContainerInput.PICKUP_ALL); return; }
        int max = menu().getSlot(MAIN0).getMaxStackSize(held);
        for (int pass = 0; pass < 2 && held.getCount() < max; pass++)   // partial stacks first, then full ones (like Java)
            for (int i = 0; i < menu().slots.size() && held.getCount() < max; i++) {
                if (i == RESULT) continue;
                ItemStack in = menu().getSlot(i).getItem();
                if (in == null || in.isEmpty() || !ItemStack.isSameItemSameComponents(in, held)) continue;
                if (pass == 0 && in.getCount() >= max) continue;
                int take = Math.min(in.getCount(), max - held.getCount());
                held = held.copyWithCount(held.getCount() + take);
                setCreative(i, in.getCount() - take <= 0 ? ItemStack.EMPTY : in.copyWithCount(in.getCount() - take));
            }
    }

   @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragBar = false;
        buttonDown = false;
        if (qc) { if (minecraft.player != null) finishSpread(); else qc = false; return true; }
        Hit from = pressHit;
        pressHit = null;
        if (from == null || carried().isEmpty() || minecraft.player == null) return true;
        double rx = e.x() * gs, ry = e.y() * gs;
        // dragged from a slot onto the creative list: gone (picked from the list itself: it stays in the hand)
        if (creative && from.kind == 1 && overList(rx, ry)) { deleteHeld(); return true; }
        if (!insideUi(rx, ry)) { dropHeld(0); return true; }   // dragged out of the inventory: throw it
        Hit to = hitAt(rx, ry);
        if (to == null || to.kind == 2 || to.kind == 3 || (to.kind == from.kind && to.index == from.index)) return true;
        if (to.kind == 0) clickList(to.index, 0, false);
        else clickSlot(to.index, 0, false);
        return true;
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, scroll - (float) v);
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (slide.closing()) return true;
        int k = e.key();
        if (renameFocus) {
            if (ZSel.key(e, this, () -> rename, v -> { rename = v; sendRename(); })) return true;
            if (k == ZKeys.V && e.hasControlDown()) { for (int cp : ZSel.paste().codePoints().toArray()) if (rename.length() < 50) rename += new String(Character.toChars(cp)); sendRename(); return true; }
            if (k == ZKeys.ESC || ZKeys.enter(k)) { renameFocus = false; textInput(false); return true; }
            if (k == ZKeys.BACKSPACE) { if (!rename.isEmpty()) { rename = rename.substring(0, rename.length() - 1); sendRename(); } return true; }
            return true;
        }
        if (searchFocus) {
            if (ZSel.key(e, this, () -> search, v -> search = v)) return true;
            if (k == ZKeys.V && e.hasControlDown()) { for (int cp : ZSel.paste().codePoints().toArray()) if (search.length() < 40) search += new String(Character.toChars(cp)); return true; }
            if (k == ZKeys.ESC || ZKeys.enter(k)) { searchFocus = false; textInput(false); return true; }
            if (k == ZKeys.BACKSPACE) { if (!search.isEmpty()) search = search.substring(0, search.length() - 1); return true; }
            return true;
        }
        // the keys set in Controls (26.x numbers keys differently, so never fixed key codes)
        if (k == ZKeys.ESC || ZKeys.bound("keyInventory", e)) { onClose(); return true; }
        Hit h = hitAt(mxp, myp);
        int hb = ZKeys.hotbarKey(e);
        if (h != null && h.kind == 1 && hb >= 0) { input(h.index, hb, ContainerInput.SWAP); return true; }          // 1-9: swap with the hotbar
        if (h != null && h.kind == 1 && ZKeys.bound("keySwapOffhand", e)) { input(h.index, 40, ContainerInput.SWAP); return true; }   // F: off hand
        if (h != null && h.kind == 1 && ZKeys.bound("keyDrop", e)) { input(h.index, e.hasControlDown() ? 1 : 0, ContainerInput.THROW); return true; } // Q
        return super.keyPressed(e);
    }

   @Override
    public boolean charTyped(CharacterEvent e) {
        if (renameFocus) {
            int cp;
            try { cp = e.codepoint(); } catch (Throwable t) { return true; }
            if (cp >= 32 && cp != 127) ZSel.typed(this, v -> rename = v);
            if (cp >= 32 && cp != 127 && rename.length() < 50) { rename += new String(Character.toChars(cp)); sendRename(); }
            return true;
        }
        if (!searchFocus) return false;
        int cp;
        try { cp = e.codepoint(); } catch (Throwable t) { return true; }
        if (cp >= 32 && cp != 127) ZSel.typed(this, v -> search = v);
        if (cp >= 32 && cp != 127 && search.length() < 40) search += new String(Character.toChars(cp));
        return true;
    }

   private void textInput(boolean on) {
        try {
            for (Method m : minecraft.getClass().getMethods())
                if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2) { m.invoke(minecraft, this, on); return; }
        } catch (Throwable ignored) {}
    }

   @Override
    public void onClose() { slide.close(this::closeNow); }

   /** The encyclopedia topic Bedrock's "?" opens for this screen. */
    private String helpTopic() {
        if (anvil) return "anvil";
        if (loom) return "loom";
        if (brew) return "brewingStand";
        if (smith) return "smithing_table";
        if (carto) return "cartographyTable";
        if (grind) return "grindstone";
        if (cutter) return "stonecutter";
        if (crafter) return "crafter";
        if (furnace > 0) return "furnace";
        return "craftingTable";
    }

   private void closeNow() {
        LocalPlayer p = minecraft.player;
        if (p != null && !serverHeld() && !held.isEmpty()) {
            int dest = firstEmpty();
            if (dest >= 0) setCreative(dest, held); else try { minecraft.gameMode.handleCreativeModeItemDrop(held.copy()); } catch (Throwable ignored) {}
            held = ItemStack.EMPTY;
        }
        if (searchFocus) textInput(false);
        try { if (p != null) p.closeContainer(); } catch (Throwable ignored) {}
        minecraft.gui.setScreen(null);
    }

   private record Hit(int kind, int index) {
   }
}
