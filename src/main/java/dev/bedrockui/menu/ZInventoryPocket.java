package dev.bedrockui.menu;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

public class ZInventoryPocket extends Screen {
   private static final int T_ALL = 0;
   private static final int T_BUILD = 1;
   private static final int T_EQUIP = 2;
   private static final int T_ITEMS = 3;
   private static final int T_NATURE = 4;
   private static final int T_INV = 5;
   private static final String[] TITLES = new String[]{"All items", "Construction", "Equipment", "Items", "Nature", "Inventory"};
   private static final int R_FULL = 0;
   private static final int R_CRAFT = 1;
   private static final int R_ARMOR = 2;
   private static int lastTab = 0;
   private static int lastRight = 0;
   private static int lastSurvivalRight = 1;
   private static final int RESULT = 0;
   private static final int CRAFT0 = 1;
   private static final int ARMOR0 = 5;
   private static final int OFFHAND = 45;
   private int MAIN0 = 9;
   private int HOTBAR0 = 36;
   private final AbstractContainerMenu table;
   private int tab;
   private int right;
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
   private ItemStack held = ItemStack.EMPTY;
   private boolean dragBar;
   private final List<int[]> boxes = new ArrayList<>();
   private final List<Runnable> actions = new ArrayList<>();
   private int gs = 2;
   private float P = 3.0F;
   private float Wu = 485.0F;
   private float Hu = 273.0F;
   private int mxp;
   private int myp;
   private ItemStack hovered;
   private String sortTip;
   private ZCreative.Group hoveredGroup;
   private float[] barGeom;
   private static final Map<ItemStack, String> tipText = new WeakHashMap<>();
   private static final Map<String, ItemStack> ICONS = new HashMap<>();
   private boolean buttonDown;
   private long lastClick;
   private static int RIGHT = -1;
   private ZInventoryPocket.Hit pressHit;
   private int origin = -1;
   private final ZSlideUp slide = new ZSlideUp();
   private int slideY;

   public ZInventoryPocket() { this(null); }

   /** Bedrock's crafting table screen: same layout with the 3 x 3 grid on the right. */
    public ZInventoryPocket(AbstractContainerMenu craftingTable) {
        super(Component.literal(L.t("Inventory")));
        table = craftingTable;
        if (table != null) { MAIN0 = 10; HOTBAR0 = 37; }
    }

   /** Pixels per item texture pixel for the 24-unit item boxes. */
    private int itemK() { return Math.max(1, Math.round(24 * P / 16f)); }

   /** True when the held stack lives on the server (survival, or any container that is not the inventory). */
    private boolean serverHeld() { return table != null || !creative; }

   @Override public boolean isPauseScreen() { return false; }

   @Override
    protected void init() {
        LocalPlayer p = minecraft.player;
        creative = p != null && p.hasInfiniteMaterials();
        tab = creative ? lastTab : T_INV;
        right = creative ? lastRight : lastSurvivalRight;
        if (!creative && right == R_FULL) right = R_CRAFT;
        if (table != null) right = R_CRAFT;
        if (creative) rebuildTabs();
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
        P = Math.max(1f, Math.min(hpx / 270f, wpx / 440f));
        Wu = wpx / (float) P;
        Hu = hpx / (float) P;
    }

   private int px(float u) { return Math.round(u * P); }

   private boolean over(float x0, float y0, float x1, float y1) { return mxp >= px(x0) && mxp < px(x1) && myp >= px(y0) && myp < px(y1); }

   private void fillU(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int col) { g.fill(px(x0), px(y0), px(x1), px(y1), col); }

   private boolean nine(GuiGraphicsExtractor g, String tex, float x0, float y0, float x1, float y1) { return ZBrUi.nine(g, tex, px(x0), px(y0), px(x1) - px(x0), px(y1) - px(y0), P); }

   private boolean image(GuiGraphicsExtractor g, String tex, float x0, float y0, float w, float h) { return ZBrUi.image(g, tex, px(x0), px(y0), px(x0 + w) - px(x0), px(y0 + h) - px(y0)); }

   private void hit(float x0, float y0, float x1, float y1, Runnable r) { boxes.add(new int[] { px(x0), px(y0), px(x1), px(y1) }); actions.add(r); }

   // geometry
    private float panelTop() { return 3.33f; }

   private float panelBottom() { return Hu - 37.33f; }

   private float rightX0() { return (Wu - 2 - 31) - ((Wu - 4) / 2f - 31); }

   private float leftR() { return right == R_FULL ? Wu - 34.67f : rightX0() - 6.67f; }

   private float wellL() { return 39.33f; }

   private float wellR() { return leftR() - 4f; }

   private float wellB() { return panelBottom() - 5f; }

   /** Bedrock's text: one font pixel = one UI unit. */
    private void text(GuiGraphicsExtractor g, String str, float x, float cy, int col, boolean center, boolean shadow) {
        int w = font.width(str);
        g.pose().pushMatrix();
        g.pose().translate(px(center ? x - w / 2f : x), px(cy - 4));
        g.pose().scale(P, P);
        g.text(font, str, 0, 0, col, shadow);
        g.pose().popMatrix();
    }

   /** An item filling a box of size units; snapped so each texture pixel covers whole screen pixels. */
    private void itemAt(GuiGraphicsExtractor g, ItemStack st, float cx, float cy, float size, boolean decorations) {
        if (st == null || st.isEmpty()) return;
        int k = size >= 20 ? itemK() : Math.max(1, Math.round(size * P / 16f));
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
        text(g, n, x1 - 1 - font.width(n), y1 - 4.5f, 0xFFFFFFFF, false, true);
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

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        if (minecraft.player == null) return;
        boolean nowCreative = minecraft.player.hasInfiniteMaterials();
        if (nowCreative != creative) { creative = nowCreative; init(); }
        layout();
        ZInventory.setAtlas(16 * itemK());
        mx = mouseX; my = mouseY;
        mxp = mouseX * gs; myp = mouseY * gs;
        boxes.clear(); actions.clear();
        hovered = null; hoveredGroup = null; sortTip = null;
        refresh();
        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        slideY = Math.round(slide.offset(height * gs));
        g.pose().translate(0f, slideY);   // rises from the bottom / sinks when closing
        try { drawAll(g); } finally { g.pose().popMatrix(); }
    }

   private void drawAll(GuiGraphicsExtractor var1) {
      boolean flag = this.right != 0;
      float f = this.panelTop();
      float f1 = this.panelBottom();

      for (int i = 0; i < 2; i++) {
         boolean flag1 = i == 1;
         if (flag1) {
            if (flag && !this.nine(var1, "recipe_back_panel", this.rightX0() - 10.67F, f + 0.67F, this.rightX0() + 1.33F, f1 - 0.67F)) {
               this.fillU(var1, this.rightX0() - 8.0F, f, this.rightX0(), f1, -12961222);
            }

            this.panel(var1, 34.67F, f, this.leftR(), f1);
            if (flag) {
               this.panel(var1, this.rightX0(), f, this.Wu - 34.67F, f1);
            }
         }

         if (this.creative) {
            String[] astring = new String[]{"orevistaSearch", "icon_recipe_construction", "icon_recipe_equipment", "icon_recipe_item", "icon_recipe_nature"};

            for (int j = 0; j < 5; j++) {
               if (this.tab == j == flag1) {
                  this.leftTab(var1, j, f + j * 29.05F, f + j * 29.05F + 26.67F, astring[j], j == 0);
               }
            }
         }

         if (this.tab == 5 == flag1) {
            this.leftTab(var1, 5, f1 - 27.33F, f1, null, false);
         }

         if (this.creative && this.right == 0 == flag1) {
            this.rightTab(var1, 0, f1 - 86.67F, f1 - 59.67F, "icon_expand");
         }

         if (this.right == 1 == flag1) {
            this.rightTab(var1, 1, f1 - 56.33F, f1 - 29.67F, "icon_crafting");
         }

         if (this.right == 2 == flag1) {
            this.rightTab(var1, 2, f1 - 27.33F, f1, "icon_armor");
         }
      }

      this.closeTab(var1);
      this.text(var1, L.t(TITLES[this.tab]), 42.0F, 17.67F, -11776948, false, false);
      if (this.tab == 5) {
         this.inventoryGrid(var1);
      } else {
         this.listGrid(var1);
      }

      if (flag) {
         if (this.right == 2) {
            this.armorPanel(var1);
         } else {
            this.craftPanel(var1);
         }
      }

      this.hotbar(var1);
      ItemStack itemstack = this.carried();
      if (itemstack != null && !itemstack.isEmpty()) {
         float f2 = this.mxp / this.P;
         float f3 = this.myp / this.P;
         this.itemAt(var1, itemstack, f2, f3, 24.0F, true);
         this.count(var1, itemstack, f2 + 14.0F, f3 + 14.0F);
      } else if (this.sortTip != null) {
         this.tooltip(var1, this.sortTip);
      } else if (this.hoveredGroup != null) {
         this.tooltip(var1, this.hoveredGroup.name());
      } else if (this.hovered != null) {
         ZTip.draw(var1, this.font, ZTip.lines(this.hovered), this.P, this.mxp / this.P, this.myp / this.P, this.Wu, this.Hu);
      }
   }

   private void panel(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1) {
        if (nine(g, "dialog_background_opaque", x0, y0, x1, y1)) return;
        fillU(g, x0, y0, x1, y1, 0xFF000000);
        fillU(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFFC6C6C6);
    }

   private void leftTab(GuiGraphicsExtractor g, int t, float y0, float y1, String icon, boolean topMost) {
        boolean sel = tab == t, hov = !sel && over(2.67f, y0, 34.67f, y1);
        boolean bottom = t == T_INV;
        String tex = "TabLeft" + (sel ? "Front" : "Back") + (topMost ? "TopMost" : bottom ? "BottomMost" : "") + (hov ? "Hover" : "");
        float x1 = 38.67f;   // the tab textures keep their last 4 (back) or 1-2 (front) columns transparent: the visible part ends at the panel edge
        if (!nine(g, tex, 2.67f, y0, x1, y1)) fillU(g, 2.67f, y0, x1, y1, sel ? 0xFFC6C6C6 : hov ? 0xFF218306 : 0xFF626262);
        float cx = 19f, cy = (y0 + y1) / 2f;
        if (icon != null) { if (!image(g, icon, cx - 8.5f, cy - 8.5f, 17, 17)) itemAt(g, icon("minecraft:bricks"), cx, cy, 16, false); }
        else itemAt(g, icon("minecraft:chest"), cx, cy, 16, false);
        if (!sel) hit(2.67f, y0, 34.67f, y1, () -> { tab = t; if (creative) lastTab = t; builtFor = null; searchFocus = false; });
    }

   private void rightTab(GuiGraphicsExtractor g, int r, float y0, float y1, String icon) {
        boolean sel = right == r, hov = !sel && over(Wu - 34.67f, y0, Wu - 3.33f, y1);
        boolean bottom = r == R_ARMOR;
        String tex = "TabRight" + (sel ? "Front" : "Back") + (bottom ? "BottomMost" : "") + (hov ? "Hover" : "");
        float x0 = Wu - 38.67f;
        if (!nine(g, tex, x0, y0, Wu - 2.67f, y1)) fillU(g, x0, y0, Wu - 2.67f, y1, sel ? 0xFFC6C6C6 : hov ? 0xFF218306 : 0xFF626262);
        float cx = Wu - 18.33f, cy = (y0 + y1) / 2f;
        if (!image(g, icon, cx - 8.5f, cy - 8.5f, 17, 17)) itemAt(g, icon(r == R_CRAFT ? "minecraft:crafting_table" : "minecraft:iron_helmet"), cx, cy, 16, false);
        if (!sel) hit(Wu - 34.67f, y0, Wu - 3.33f, y1, () -> { right = r; if (creative) lastRight = r; else lastSurvivalRight = r; scroll = 0; });
    }

   private void closeTab(GuiGraphicsExtractor g) {
        float x0 = Wu - 38.67f, y0 = panelTop(), x1 = Wu - 2.67f, y1 = y0 + 26.67f;
        if (!nine(g, "TabRightBackTopMost", x0, y0, x1, y1)) fillU(g, x0, y0, x1, y1, 0xFF606060);
        boolean hov = over(x0 + 4, y0, x1, y1);
        float cx = (x0 + 4 + x1) / 2f + 1, cy = (y0 + y1) / 2f;
        if (!image(g, hov ? "close_button_hover_light" : "close_button_default_light", cx - 7.5f, cy - 7.5f, 15, 15)) text(g, "x", cx, cy, 0xFFFFFFFF, true, false);
        hit(x0 + 4, y0, x1, y1, this::onClose);
    }

   /** A Bedrock cell (cell_image) with hover highlight; size in units. */
    private boolean cell(GuiGraphicsExtractor g, float x, float y, float size, boolean hov) { return cell(g, x, y, size, hov, true); }

   private boolean cell(GuiGraphicsExtractor g, float x, float y, float size, boolean hov, boolean background) {
        if (background && !nine(g, "cell_image", x, y, x + size, y + size)) {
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

   private void menuSlot(GuiGraphicsExtractor g, int idx, float x, float y, float size, String ghost) { menuSlot(g, menu(), idx, x, y, size, ghost, true); }

   private void menuSlot(GuiGraphicsExtractor g, AbstractContainerMenu m, int idx, float x, float y, float size, String ghost, boolean clickable) {
        Slot sl = m.getSlot(idx);
        boolean hov = cell(g, x, y, size, over(x, y, x + size, y + size));
        ItemStack st = sl.getItem();
        if ((st == null || st.isEmpty()) && ghost != null) image(g, ghost, x + (size - 24) / 2f, y + (size - 24) / 2f, 24, 24);
        itemAt(g, st, x + size / 2f, y + size / 2f, 24, true);
        count(g, st, x + size, y + size);
        if (hov && st != null && !st.isEmpty()) hovered = st;
        if (!clickable) return;
        boxes.add(new int[] { px(x), px(y), px(x + size), px(y + size), 1, idx });
        actions.add(null);
    }

   private float gridX0(float wellL, float wellR, int cols) { return wellL + (wellR - 7 - wellL - cols * 28) / 2f; }

   private void well(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1) {
        fillU(g, x0, y0, x1, y1, 0xFF5B5B5B);
    }

   private void inventoryGrid(GuiGraphicsExtractor g) {
        float wl = wellL(), wr = wellR(), wt = 28.33f, wb = wellB();
        well(g, wl, wt, wr, wb);
        int cols = Math.max(1, (int) ((wr - 7 - wl) / 28));
        float x0 = gridX0(wl, wr, cols);
        for (int i = 0; i < 27; i++) menuSlot(g, MAIN0 + i, x0 + (i % cols) * 28, wt + 1 + (i / cols) * 28, 28, null);
        sortButtons(g, wr, 8.67f, 18);
        barGeom = null;
    }

   private void listGrid(GuiGraphicsExtractor var1) {
      float f = this.wellL();
      float f1 = this.wellR();
      float f2 = 28.33F;
      float f3 = this.wellB();
      if (this.tab == 0) {
         if (!this.nine(var1, !this.searchFocus && !this.over(f, 29.0F, f1, 43.67F) ? "edit_box_indent" : "edit_box_indent_hover", f, 29.0F, f1, 43.67F)) {
            this.fillU(var1, f, 29.0F, f1, 43.67F, -11645362);
         }

         if (!this.image(var1, "orevistaNoImage", f + 3.0F, 32.33F, 8.0F, 8.0F)) {
            TogHover.searchGlyph(var1, this.px(f + 3.0F), this.px(32.33F), this.px(8.0F), -3092272);
         }

         String s = this.search + (this.searchFocus && System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "");
         ZSel.mark(var1, this, this.searchFocus, this.font, s, this.search, this.px(f + 14.0F), this.px(32.33F), this.P);
         if (!s.isEmpty()) {
            this.text(var1, s, f + 14.0F, 36.33F, -1, false, false);
         }

         this.hit(f, 29.0F, f1, 43.67F, () -> {
            this.searchFocus = true;
            this.textInput(true);
         });
         f2 = 45.0F;
      }

      this.well(var1, f, f2, f1, f3);
      int k1 = Math.max(1, (int)((f1 - 7.0F - f) / 28.0F));
      float f4 = this.gridX0(f, f1, k1);
      float f5 = f2 + 1.0F;
      int i = (this.items.size() + k1 - 1) / k1;
      int j = Math.max(1, (int)((f3 - f5) / 28.0F));
      float f6 = Math.max(0.0F, i - j + 0.1F);
      this.scroll = Math.max(0.0F, Math.min(f6, this.scroll));
      var1.enableScissor(this.px(f), this.px(f2), this.px(f1), this.px(f3));
      int k = (int)Math.floor(this.scroll);

      for (int l = k; l < Math.min(i, k + j + 2); l++) {
         for (int i1 = 0; i1 < k1; i1++) {
            int j1 = l * k1 + i1;
            if (j1 >= this.items.size()) {
               break;
            }

            float f7 = f4 + i1 * 28;
            float f8 = f5 + (l - this.scroll) * 28.0F;
            boolean flag = this.cellOpen.get(j1);
            boolean flag1 = this.over(f7, Math.max(f8, f2), f7 + 28.0F, Math.min(f8 + 28.0F, f3));
            boolean flag2 = flag && this.nine(var1, "cell_image_normal", f7, f8, f7 + 28.0F, f8 + 28.0F)
               ? this.cell(var1, f7, f8, 28.0F, flag1, false)
               : this.cell(var1, f7, f8, 28.0F, flag1);
            ItemStack itemstack = this.items.get(j1);
            this.itemAt(var1, itemstack, f7 + 14.0F, f8 + 14.0F, 24.0F, false);
            ZCreative.Group zcreative$group = this.cellGroup.get(j1);
            if (zcreative$group != null
               && !this.image(var1, flag ? "recipe_book_collapse_icon" : "recipe_book_expand_icon", f7 + 19.0F, f8 + 19.0F, 7.0F, 7.0F)) {
               this.text(var1, flag ? "-" : "+", f7 + 23.0F, f8 + 23.0F, -1, true, true);
            }

            if (flag2) {
               this.hovered = itemstack;
               this.hoveredGroup = zcreative$group;
            }

            if (f8 + 28.0F > f2 && f8 < f3) {
               this.boxes.add(new int[]{this.px(f7), this.px(Math.max(f8, f2)), this.px(f7 + 28.0F), this.px(Math.min(f8 + 28.0F, f3)), 0, j1});
               this.actions.add(null);
            }
         }
      }

      var1.disableScissor();
      if (this.items.isEmpty()) {
         this.text(var1, L.t("No items found"), (f + f1) / 2.0F, (f2 + f3) / 2.0F, -3092272, true, false);
      }

      float f9 = f1 - 6.0F;
      if (f6 > 0.0F) {
         float f10 = f2 + 1.0F;
         float f11 = f3 - 1.0F;
         float f12 = f11 - f10;
         float f13 = Math.max(10.0F, f12 * j / i);
         float f14 = f10 + (f12 - f13) * (this.scroll / f6);
         if (!this.nine(var1, "ScrollRail", f9 + 1.0F, f10, f9 + 4.0F, f11)) {
            this.fillU(var1, f9 + 1.0F, f10, f9 + 4.0F, f11, -12369085);
         }

         if (!this.nine(var1, "ScrollHandle", f9, f14, f9 + 5.0F, f14 + f13)) {
            this.fillU(var1, f9, f14, f9 + 5.0F, f14 + f13, -3750202);
         }

         this.barGeom = new float[]{f9 - 2.0F, f10, f9 + 7.0F, f11, f12, f13, f6};
      } else {
         this.barGeom = null;
      }
   }

   private void armorPanel(GuiGraphicsExtractor g) {
        float x0 = rightX0() + 6.67f, x1 = Wu - 34.67f - 6, top = panelTop() + 6, bot = panelBottom() - 6;
        float eqTop = bot - 140, labelMid = (top + eqTop) / 2f;
        text(g, L.t("Armor"), (x0 + x1) / 2f, labelMid - 10, 0xFF4C4C4C, true, false);
        // armor points (Bedrock's armor_renderer: 10 chestplates)
        int armor = 0;
        try { armor = minecraft.player.getArmorValue(); } catch (Throwable ignored) {}
        float ax = (x0 + x1) / 2f - 40, ay = labelMid + 5 - 4;
        for (int i = 0; i < 10; i++) {
            String tx = armor >= i * 2 + 2 ? "armor_full" : armor == i * 2 + 1 ? "armor_half" : "armor_empty";
            if (!image(g, tx, ax + i * 8, ay, 9, 9)) fillU(g, ax + i * 8 + 1, ay + 1, ax + i * 8 + 8, ay + 8, armor > i * 2 ? 0xFFB0B0B0 : 0xFF3A3A3A);
        }
        String[] ghosts = { "empty_armor_slot_helmet", "empty_armor_slot_chestplate", "empty_armor_slot_leggings", "empty_armor_slot_boots" };
        AbstractContainerMenu inv = minecraft.player.inventoryMenu;
        for (int i = 0; i < 4; i++) menuSlot(g, inv, ARMOR0 + i, x0, eqTop + i * 28, 28, ghosts[i], table == null);
        menuSlot(g, inv, OFFHAND, x0, bot - 28, 28, "empty_armor_slot_shield", table == null);
        // player on black inside the preview border
        float bx0 = x0 + 28, by0 = eqTop, bx1 = x1, by1 = bot;
        if (!nine(g, "player_preview_border", bx0, by0, bx1, by1)) fillU(g, bx0, by0, bx1, by1, 0xFF8B8B8B);
        fillU(g, bx0 + 1, by0 + 1, bx1 - 1, by1 - 1, 0xFF000000);
        try {
            Class<?> invScreen = Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen");
            g.pose().pushMatrix();
            g.pose().scale(gs, gs);   // back to GUI pixels for the vanilla entity renderer
            int gx0 = Math.round(px(bx0 + 1) / (float) gs), gy0 = Math.round((px(by0 + 1) + slideY) / (float) gs), gx1 = Math.round(px(bx1 - 1) / (float) gs), gy1 = Math.round((px(by1 - 1) + slideY) / (float) gs);
            int scale = Math.round(56 * P / (float) gs);
            for (Method m : invScreen.getMethods())
                if (m.getName().equals("extractEntityInInventoryFollowsMouse") && m.getParameterCount() == 10) {
                    m.invoke(null, g, gx0, gy0, gx1, gy1, scale, 0.0625f, (gx0 + gx1) / 2f, gy0 + (gy1 - gy0) * 0.25f, minecraft.player);
                    break;
                }
            g.pose().popMatrix();
        } catch (Throwable t) { try { g.pose().popMatrix(); } catch (Throwable ignored) {} }
    }

   private void craftPanel(GuiGraphicsExtractor g) {
        float x0 = rightX0(), x1 = Wu - 34.67f, top = panelTop(), bot = panelBottom(), cx = (x0 + x1) / 2f;
        if (table != null) {   // survival_panel_crafting_pocket: 3 x 3 grid with its label, arrow at 65%, output at the bottom
            text(g, L.t("Crafting"), cx, top + 13.4f, 0xFF4C4C4C, true, false);
            for (int i = 0; i < 9; i++) menuSlot(g, CRAFT0 + i, cx - 42 + (i % 3) * 28, top + 20 + (i / 3) * 28, 28, null);
            float ay = top + (bot - top) * 0.65f - 4;
            if (!image(g, "arrow_down", cx - 10, ay, 20, 30)) fillU(g, cx - 2, ay, cx + 2, ay + 24, 0xFFB7B7B7);
            menuSlot(g, RESULT, cx - 14, bot - 34.33f, 28, null);
            return;
        }
        text(g, L.t("Crafting"), cx, top + 35, 0xFF4C4C4C, true, false);
        for (int i = 0; i < 4; i++) menuSlot(g, CRAFT0 + i, cx - 28 + (i % 2) * 28, top + 41 + (i / 2) * 28, 28, null);
        float ay = top + (bot - top) * 0.55f;
        if (!image(g, "arrow_down", cx - 10, ay, 20, 30)) fillU(g, cx - 2, ay, cx + 2, ay + 24, 0xFFB7B7B7);
        menuSlot(g, RESULT, cx - 14, bot - 18 - 28, 28, null);
    }

   private void hotbar(GuiGraphicsExtractor g) {
        float x0 = Wu / 2f - 130, y0 = Hu - 35.33f;
        panel(g, x0, y0, x0 + 260, y0 + 33);
        for (int i = 0; i < 9; i++) menuSlot(g, HOTBAR0 + i, x0 + 4 + i * 28, y0 + 2.5f, 28, null);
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

   private void addCell(ItemStack st, ZCreative.Group g, boolean open) { items.add(st); cellGroup.add(g); cellOpen.add(open); }

   private void refresh() {
        String key = tab + "|" + search;
        if (key.equals(builtFor)) return;
        builtFor = key;
        items.clear(); cellGroup.clear(); cellOpen.clear();
        if (!keepScroll) scroll = 0;
        keepScroll = false;
        if (!creative || tab == T_INV) return;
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

   private static ItemStack icon(String id) { return ICONS.computeIfAbsent(id, ZInventoryPocket::stackOf); }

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

   private boolean insideUi(double x, double y) {
        return (x >= px(2.67f) && x < px(Wu - 2.67f) && y >= px(panelTop()) && y < px(panelBottom())) || (x >= px(Wu / 2f - 130) && x < px(Wu / 2f + 130) && y >= px(Hu - 35.33f) && y < px(Hu - 2));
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
        if (h == null) {
            if (!insideUi(ex, ey)) dropHeld(button);
            else putBack();           // a click on the panel (not on a slot) lets go of the item
            return true;
        }
        if (h.kind == 2) { Runnable r = actions.get(h.index); if (r != null) { r.run(); ZSound.click(); } return true; }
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
        // Bedrock: a click takes one, each click adds one more, Shift + click takes the whole stack;
        // a different item in the hand is thrown away on the list
        ItemStack c = carried();
        boolean same = !c.isEmpty() && ItemStack.isSameItemSameComponents(c, st);
        if (!c.isEmpty() && !same) {
            if (serverHeld()) { int tmp = firstEmpty(); if (tmp >= 0) { input(tmp, 0, ContainerInput.PICKUP); setCreative(tmp, ItemStack.EMPTY); } }
            else held = ItemStack.EMPTY;
            return;
        }
        int n = shift ? max : Math.min(max, (same ? c.getCount() : 0) + 1);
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
        int invIdx = table != null ? idx - 1 : idx;   // the creative packet always uses the inventory menu's numbers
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

   @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (dragBar) dragScroll(e.y() * gs); return true; }

   @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragBar = false;
        buttonDown = false;
        Hit from = pressHit;
        pressHit = null;
        if (from == null || carried().isEmpty() || minecraft.player == null) return true;
        double rx = e.x() * gs, ry = e.y() * gs;
        if (!insideUi(rx, ry)) { dropHeld(0); return true; }   // dragged out of the inventory: throw it
        Hit to = hitAt(rx, ry);
        if (to == null || to.kind == 2 || (to.kind == from.kind && to.index == from.index)) return true;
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
