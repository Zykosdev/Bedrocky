package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ZWardrobe extends Screen {
   private static final int HOME = 0;
   private static final int CLASSIC = 1;
   private static final int EMOTES = 2;
   private static final int CAPES = 3;
   private final Screen parent;
   final ZB b = new ZB();
   final ZNav nav = new ZNav();
   int tab = 0;
   int center;
   int selected = -1;
   private String note = "";
   private long noteAt;
   private boolean info;
   private boolean confirmDelete;
   private boolean drawer;
   private boolean full;
   private ZSkins.Cape selCape;
   private boolean selNone;
   private boolean addCape;
   private ZCapes.Custom selCustom;
   ZSkins.Skin chooseFor;
   private static final int IMPORT = -2;
   private float scroll;
   private float maxScroll;
   private AbstractWidget model;
   Object modelKey;
   private static final Object OWN = "own";
   private static final Object ADD = "add";
   private static final Object NO_CAPE = "nocape";
   private static ZSkins.Skin blank;
   private boolean capeWidget;
   private final long capeStart = System.nanoTime();
   private static final int[] SIDE_OFF = ZSkinType.sideOff();
   private static final float[] SIDE_X = ZSkinType.sideX();
   private final boolean[] side3d;
   private static final String[] LABELS = new String[]{"My Characters", "Classic Skins", "Emotes", "Capes"};
   boolean centered;
   private static final String INTRO = "Select items on the left to see how they look on your character!";
   private ZEmotes.Emote emoteSel;
   private ZEmotes.Emote equipFor;
   private long playStart;
   private final List<AbstractWidget> emoteWidgets;
   private final List<ZEmotes.Emote> emoteWidgetFor;
   private static final float TILE = 34.0F;
   private static final float TGAP = 2.3F;
   private static final float TX0 = 38.0F;
   private static final float OWN_Y = 69.2F;
   private static final float ALL_Y = 160.0F;
   static final float[][] CROSS = new float[][]{{212.6F, 62.6F}, {265.7F, 114.7F}, {212.6F, 167.5F}, {160.8F, 114.7F}, {212.6F, 114.7F}};
   static final float CROSS_S = 52.5F;
   static final float[][] BADGE = new float[][]{{239.6F, 50.4F}, {330.3F, 141.7F}, {239.6F, 232.4F}, {148.6F, 141.7F}};

   /** The "Dressing Room" buttons: Bedrocky's own Dressing Room, or Quick Skin's menu when that option is on and the mod is installed. */
    public static Screen open(Screen parent) {
        ZPrefs.load();
        if (ZPrefs.quickSkinWardrobe && net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("quickskin")) {
            try {
                return (Screen) Class.forName("com.quickskin.mod.client.gui.screen.PlayerSkinMenuScreen").getConstructor(Screen.class).newInstance(parent);
            } catch (Throwable t) { System.out.println("[Orevista] Quick Skin menu failed, opening the Vestidor: " + t); }
        }
        return new ZWardrobe(parent);
    }

   public ZWardrobe(Screen var1) {
      super(Component.literal(L.t("Dressing Room")));
      boolean[] aboolean = new boolean[3];
      this.side3d = new boolean[4];
      this.emoteWidgets = new ArrayList<>();
      this.emoteWidgetFor = new ArrayList<>();
      this.parent = var1;
      ZSkins.loadLibrary();
      ZSkins.loadProfile();
   }

   @Override public boolean isPauseScreen() { return parent == null || parent.isPauseScreen(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ZPlay.clearLwpDirt();
      if (this.minecraft != null && this.minecraft.player != null) {
         var1.fill(-2, -2, this.width + 2, this.height + 2, -1879048192);
      } else {
         try {
            if (this.parent != null) {
               this.parent.extractBackground(var1, -1, -1, var4);
            } else if (!NoBlur.bg(this, var1, var4)) {
               super.extractBackground(var1, var2, var3, var4);
            }
         } catch (Throwable throwable) {
         }

         var1.fill(-2, -2, this.width + 2, this.height + 2, -1342177280);
      }
   }

   private void close() {
      ZSkinType.onClose(this);
      this.minecraft.gui.setScreen(this.parent);
   }

   @Override public void onClose() { close(); }

   private void toast(String s) { note = s; noteAt = System.currentTimeMillis(); }

   // ---------------- the 3D model ----------------

    /** What the big model shows right now: "own", a ZSkins.Skin, or "cape". */
    private Object wantedModel() {
        if (tab == HOME) { Object e = entry(center); return e == ADD || e == null ? null : e; }
        if (tab == CLASSIC) {
            if (selected == IMPORT) return blank();
            return selected >= 0 && selected < ZSkins.library.size() ? ZSkins.library.get(selected) : OWN;
        }
        if (tab == EMOTES) return equipFor != null ? null : OWN;
        if (selCustom != null) return selCustom;
        if (selNone) return NO_CAPE;
        return selCape != null ? selCape : OWN;
    }

   private static ZSkins.Skin blank() {
      if (blank != null) {
         return blank;
      } else {
         try {
            File file1 = new File("config/orevista/blank_skin_plain.png");
            if (!KxFix.plainReady(file1)) {
               file1.getParentFile().mkdirs();
               BufferedImage bufferedimage = new BufferedImage(64, 64, 2);
               int[][] aint = new int[][]{{0, 0, 32, 16, -4605511}, {0, 16, 56, 16, -5395027}, {16, 48, 32, 16, -6052957}};

               for (int[] aint1 : aint) {
                  for (int i = aint1[0]; i < aint1[0] + aint1[2]; i++) {
                     for (int j = aint1[1]; j < aint1[1] + aint1[3]; j++) {
                        bufferedimage.setRGB(i, j, aint1[4]);
                     }
                  }
               }

               for (int k = 8; k < 16; k++) {
                  for (int l = 8; l < 16; l++) {
                     bufferedimage.setRGB(k, l, -3881788);
                  }
               }

               ImageIO.write(bufferedimage, "png", file1);
            }

            blank = new ZSkins.Skin("blank", file1, false);
         } catch (Throwable throwable) {
            blank = null;
         }

         return blank;
      }
   }

   private Supplier<?> supplierFor(Object key) {
        if (key == OWN) {
            Identifier body = ownTexture();
            if (body != null) {
                ZSkins.Cape c = ZSkins.activeCape();
                Identifier cape = ZCapes.activeTexture() != null ? ZCapes.activeTexture() : c == null ? null : ZSkins.urlTexture(c.url);
                boolean slim = ZSkins.currentVariant.equalsIgnoreCase("SLIM");
                return () -> ZSkin.playerSkin(body, cape, slim);
            }
            return ZSkin.ownSkin(minecraft);
        }
        if (key == NO_CAPE || key instanceof ZSkins.Cape || key instanceof ZCapes.Custom) {
            Identifier body = ownTexture();
            if (body == null) return ZSkin.ownSkin(minecraft);
            boolean slim = ZSkins.currentVariant.equalsIgnoreCase("SLIM");
            Identifier cape = key instanceof ZSkins.Cape c ? ZSkins.urlTexture(c.url) : key instanceof ZCapes.Custom cc ? ZCapes.texture(cc) : null;
            return () -> ZSkin.playerSkin(body, cape, slim);
        }
        if (key instanceof ZSkins.Skin s) {
            return () -> { Identifier t = ZSkins.texture(s); return t == null ? null : ZSkin.playerSkin(t, capeTex(), s.slim); };
        }
        return null;
    }

   /** The cape the big model shows on the Capas page. */
    private Identifier previewCape() {
        if (selNone) return null;
        if (selCustom != null) return ZCapes.texture(selCustom);
        if (selCape != null) return ZSkins.urlTexture(selCape.url);
        if (ZCapes.activeTexture() != null) return ZCapes.activeTexture();
        ZSkins.Cape c = ZSkins.activeCape();
        return c == null ? null : ZSkins.urlTexture(c.url);
    }

   /** The picture of the cape the Capas page previews (null = none / not downloaded yet). */
    private java.awt.image.BufferedImage previewCapeImage() {
        if (selNone) return null;
        if (selCustom != null) return ZCapes.image(selCustom);
        if (selCape != null) return ZSkins.image(selCape.url);
        if (ZCapes.active != null) return ZCapes.image(ZCapes.active);
        ZSkins.Cape c = ZSkins.activeCape();
        return c == null ? null : ZSkins.image(c.url);
    }

   private Identifier capeTex() {
        ZSkins.Cape c = ZSkins.activeCape();
        return c == null ? null : ZSkins.urlTexture(c.url);
    }

   private void syncModel() {
        Object want = wantedModel();
        if (want == OWN && ownTexture() != null) want = "own+";   // rebuild once the real skin has downloaded
        StringBuilder side = new StringBuilder();
        if (tab == HOME && !full) for (int o : SIDE_OFF) { Object e = entry(center + o); side.append(e == null ? "-" : e == OWN ? (ownTexture() != null ? "own+" : "own") : String.valueOf(System.identityHashCode(e))).append(e instanceof ZSkins.Skin k ? k.slim : "").append(','); }
        String capeReady = tab == CAPES ? (previewCapeImage() != null) + "" + (ZSkins.currentImg() != null) + "|" : "";
        String key = capeReady + side + "|" + (equipFor != null) + "|" + (want instanceof ZCapes.Custom cc ? "custom:" + cc.name : "") + "/" + (ZCapes.active == null ? "" : ZCapes.active.name) + (want instanceof ZSkins.Cape c ? "cape:" + c.id : String.valueOf(want)) + "/" + tab + "/" + full + "/" + (want instanceof ZSkins.Skin s ? s.slim : "") + "/" + width + "x" + height;
        if (key.equals(modelKey)) return;
        modelKey = key;
        init(width, height);
    }

   private void addSides() {
      Arrays.fill(this.side3d, false);
      if (this.tab == 0 && !this.full) {
         for (int i = 0; i < 4; i++) {
            Object object = this.entry(this.center + SIDE_OFF[i]);
            if (object != null && object != ADD) {
               Supplier supplier = this.supplierFor(object);
               if (supplier != null) {
                  int j = this.b.X(ZSkinType.sideW(i));
                  int k = this.b.Y(ZSkinType.sideH(i));
                  AbstractWidget abstractwidget = ZSkin.create(this.minecraft, j, k, supplier);
                  if (abstractwidget != null) {
                     ZSkin.setRotation(abstractwidget, -12.0F, i == 0 ? 0.0F : 0.0F);
                     abstractwidget.setX(Math.round(this.width * SIDE_X[i] / 480.0F) - j / 2);
                     abstractwidget.setY(Math.round(this.height * ZSkinType.sideY(i) / 270.0F));
                     this.addRenderableWidget(abstractwidget);
                     this.side3d[i] = true;
                  }
               }
            }
         }
      }
   }

   @Override
   protected void init() {
      this.model = null;
      this.b.begin(this.width, this.height, this.font, -1, -1);
      this.addSides();
      this.addEmoteWidgets();
      Object object = this.wantedModel();
      if (object != null) {
         Supplier supplier = ZSkinType.live(this, this.supplierFor(object));
         if (supplier != null) {
            int i;
            int j;
            int k;
            int l;
            if (this.full) {
               i = this.b.X(200.0F);
               j = this.b.Y(205.0F);
               k = Math.round(this.width * 255.0F / 480.0F) - i / 2;
               l = Math.round(this.height * 36.0F / 270.0F);
            } else if (this.tab == 0) {
               i = this.b.X(64.0F);
               j = this.b.Y(100.0F);
               k = Math.round(this.width * 253.6F / 480.0F) - i / 2;
               l = Math.round(this.height * 46.0F / 270.0F);
            } else {
               i = Math.round(this.width * 150.0F / 480.0F);
               j = Math.round(this.height * 148.0F / 270.0F);
               k = Math.round(this.width * 371.0F / 480.0F) - i / 2;
               l = Math.round(this.height * 27.0F / 270.0F);
            }

            if (i <= 0 || j <= 0) {
               i = Math.max(1, this.width / 10);
               j = Math.max(1, this.height / 3);
            }

            this.model = null;
            this.capeWidget = false;
            if (this.tab == 3) {
               BufferedImage bufferedimage = this.previewCapeImage();
               BufferedImage bufferedimage1 = ZSkins.currentImg();
               if (bufferedimage != null && bufferedimage1 != null) {
                  this.model = ZSkin.createWithCape(this.minecraft, i, j, bufferedimage1, bufferedimage, ZSkins.currentVariant.equalsIgnoreCase("SLIM"));
                  this.capeWidget = this.model != null;
               }
            }

            if (this.model == null) {
               this.model = ZSkinSlot.preview(this.minecraft, i, j, supplier);
            }

            if (this.model != null) {
               this.model.setX(k);
               this.model.setY(l);
               this.addRenderableWidget(this.model);
               if (this.tab == 3) {
                  ZSkin.setRotation(this.model, -5.0F, 205.0F);
               }
            }
         }
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ZFix.mouse(var2, var3);
      this.b.begin(this.width, this.height, this.font, -1, -1);
      this.syncModel();
      KxFix.reshift(this, var1);
      boolean flag = this.info || this.confirmDelete || this.chooseFor != null || this.drawer || this.equipFor != null;
      this.b.begin(this.width, this.height, this.font, flag ? -1 : var2, flag ? -1 : var3);
      this.b.noBar = true;
      float f = this.b.txt();
      if (this.tab != 0 && !this.full) {
         var1.fill(this.b.X(33.0F), this.b.Y(24.7F), this.b.X(266.0F), this.b.Y(268.0F), -14803425);
         var1.fill(this.b.X(33.7F), this.b.Y(25.4F), this.b.X(265.3F), this.b.Y(267.3F), -265935321);
      }

      if (this.equipFor != null) {
         this.emotesUnder(var1);
         this.drawEmotes(var1, f);
         this.drawSidebar(var1);
         this.drawTopBar(var1, f);
         this.equipUnder(var1);
         this.poseWidgets();
         super.extractRenderState(var1, var2, var3, var4);
         this.equipOver(var1, var2, var3);
         this.drawNote(var1, f);
      } else {
         if (this.tab == 2 && !this.full) {
            this.emotesUnder(var1);
         }

         this.poseWidgets();
         super.extractRenderState(var1, var2, var3, var4);
         if (this.full) {
            this.drawExpand(var1);
         } else if (this.tab == 0) {
            this.drawHome(var1, f);
         } else if (this.tab == 1) {
            this.drawClassic(var1, f);
         } else if (this.tab == 2) {
            this.drawEmotes(var1, f);
         } else {
            this.drawCapes(var1, f);
         }

         this.drawSidebar(var1);
         this.drawTopBar(var1, f);
         if (this.drawer) {
            this.drawDrawer(var1, var2, var3);
         } else if (this.info) {
            this.drawInfo(var1, var2, var3);
         } else if (this.confirmDelete) {
            this.drawConfirm(var1, var2, var3);
         } else if (this.chooseFor != null) {
            this.drawChooseModel(var1, var2, var3);
         } else {
            this.nav.draw(var1, this.b.boxes, Math.max(1, this.height / 270));
         }

         this.drawNote(var1, f);
      }
   }

   private void drawNote(GuiGraphicsExtractor g, float ts) {
        if (!note.isEmpty() && System.currentTimeMillis() - noteAt < 3500) {
            int w = Math.round(font.width(note) * ZText.crisp(ts)) + b.X(10);
            int x0 = width / 2 - w / 2, y0 = b.Y(244), y1 = b.Y(255.5f);
            g.fill(x0, y0, x0 + w, y1, 0xF0242526);
            ZText.draw(g, font, note, width / 2f, (y0 + y1) / 2f + 0.5f, ts, 0xFFFFFFFF, true, false);
        }
    }

   /** Bedrock's dark key badge with a number (equipped emotes, the selector). */
    static void numKey(GuiGraphicsExtractor g, ZB b, net.minecraft.client.gui.Font font, float cx, float cy, float size, String label) {
        int h = b.Y(size / 2), x0 = Math.round(cx) - h, y0 = Math.round(cy) - h, x1 = Math.round(cx) + h, y1 = Math.round(cy) + h;
        int c = Math.max(1, b.Y(1.2f)), e = Math.max(1, b.Y(0.7f));
        g.fill(x0 + c, y0, x1 - c, y1, 0xFF6E6E70);                 // light rim with cut corners
        g.fill(x0, y0 + c, x1, y1 - c, 0xFF6E6E70);
        g.fill(x0 + c, y0 + e, x1 - c, y1 - e, 0xFF1C1C1D);
        g.fill(x0 + e, y0 + c, x1 - e, y1 - c, 0xFF1C1C1D);
        g.fill(x0 + c, y0 + e, x1 - c, y1 - b.Y(size * 0.18f), 0xFF323233);   // key face, darker lip at the bottom
        g.fill(x0 + e, y0 + c, x1 - e, y1 - b.Y(size * 0.18f) - c + e, 0xFF323233);
        ZText.draw(g, font, label, cx, cy - b.Y(size * 0.08f), b.big() * Math.min(1.2f, size / 12f), 0xFFFFFFFF, true, false);
    }

   private void drawTopBar(GuiGraphicsExtractor var1, float var2) {
      var1.fill(0, 0, this.width, this.b.Y(19.4F), -3750202);
      var1.fill(0, this.b.Y(19.4F), this.width, this.b.Y(20.4F), -10790053);
      int i = this.b.X(20.0F);
      if (this.b.over(0, 0, i, this.b.Y(19.4F))) {
         var1.fill(0, 0, i, this.b.Y(19.4F), -5197648);
      }

      int j = TogHover.backN(4, this.b.Y(4.0F));
      int k = this.b.X(10.0F);
      int l = this.b.Y(9.7F);

      for (int i1 = 0; i1 < j; i1++) {
         TogHover.backFill(var1, k - j / 2 + i1, l - i1 - 1, k - j / 2 + i1 + 2, l - i1 + 1, -11776948);
         TogHover.backFill(var1, k - j / 2 + i1, l + i1 - 1, k - j / 2 + i1 + 2, l + i1 + 1, -11776948);
      }

      this.b.hit(0, 0, i, this.b.Y(20.0F), this::back);
      String s = this.tab == 0 ? L.t("Dressing Room") : (this.tab == 1 ? L.t("Classic Skins") : (this.tab == 2 ? L.t("Emotes") : L.t("Capes")));
      ZText.draw(var1, this.font, s, this.b.X(27.7F), this.b.Y(9.9F), this.b.big(), -11776948, false, false);
   }

   private void back() {
        if (equipFor != null) { equipFor = null; return; }
        if (drawer) { drawer = false; return; }
        if (full) { full = false; return; }
        if (tab != HOME) setTab(HOME); else close();
    }

   private void setTab(int var1) {
      ZSkinType.beforeTab(this, var1);
      this.tab = var1;
      this.selCustom = null;
      this.addCape = false;
      if (var1 == 3) {
         ZCapes.load();
      }

      this.emoteSel = null;
      this.equipFor = null;
      this.playStart = 0L;
      this.scroll = 0.0F;
      this.info = false;
      this.confirmDelete = false;
      this.drawer = false;
      this.full = false;
      this.selected = -1;
      this.selCape = null;
      this.selNone = false;
      ZSkinType.afterTab(this);
   }

   private void drawSidebar(GuiGraphicsExtractor var1) {
      int i = this.b.X(30.3F);
      var1.fill(0, this.b.Y(20.4F), i, this.height, -13948117);
      var1.fill(i, this.b.Y(20.4F), i + Math.max(1, this.b.X(0.7F)), this.height, -14803425);
      var1.fill(0, this.b.Y(20.4F), i, this.b.Y(46.0F), -13553101);
      int j = this.b.X(10.0F);
      int k = (i - j) / 2;
      int l = Math.max(1, this.b.Y(1.2F));
      if (this.b.over(0, this.b.Y(20.4F), i, this.b.Y(46.0F))) {
         var1.fill(0, this.b.Y(20.4F), i, this.b.Y(46.0F), -12039862);
      }

      for (int i1 = 0; i1 < 3; i1++) {
         int j1 = this.b.Y(28.5F) + i1 * this.b.Y(3.8F);
         var1.fill(k, j1, k + j, j1 + l, -1);
      }

      this.b.hit(0, this.b.Y(20.4F), i, this.b.Y(46.0F), () -> this.drawer = true);
      var1.fill(0, this.b.Y(46.0F), i, this.b.Y(46.6F), -14803425);
      String[] astring = LABELS;

      for (int i3 = 0; i3 < LABELS.length; i3++) {
         int k1 = this.b.Y(46.6F + i3 * 22.4F);
         int l1 = this.b.Y(46.6F + (i3 + 1) * 22.4F);
         boolean flag = this.tab == i3;
         boolean flag1 = this.b.over(0, k1, i, l1);
         if (flag || flag1) {
            var1.fill(0, k1, i, l1, flag ? -11908534 : -12961222);
         }

         int i2 = this.b.Y(12.0F);
         int j2 = (i - i2) / 2;
         int k2 = (k1 + l1) / 2 - i2 / 2;
         TogHover.sideIcon(this, var1, i3, j2, k2, i2);
         int l2 = i3;
         this.b.hit(0, k1, i, l1, () -> this.setTab(l2));
      }
   }

   private void sideIcon(GuiGraphicsExtractor g, int i, int ix, int iy, int is) {
        if (i == HOME) ZFriends.selfFace(g, ix, iy, is);
        else if (i == CLASSIC) { if (!ZFriends.icon(g, "hanger@0.5x.icon", ix, iy, is, is)) ZText.draw(g, font, "A", ix + is / 2f, iy + is / 2f, b.txt(), 0xFFFFFFFF, true, false); }
        else if (i == EMOTES) emoteIcon(g, ix, iy, is);
        else capeIcon(g, ix, iy, is);
    }

   /** Little waving figure (Bedrock's Gestos icon). */
    private void emoteIcon(GuiGraphicsExtractor g, int x, int y, int s) {
        int u = Math.max(1, s / 12);
        g.fill(x + 4 * u, y + u, x + 8 * u, y + 5 * u, 0xFFE0A46A);          // head
        g.fill(x + 4 * u, y + u, x + 8 * u, y + 2 * u, 0xFFF5C542);          // hair
        g.fill(x + 4 * u, y + 5 * u, x + 8 * u, y + 9 * u, 0xFF4CAF50);      // shirt
        g.fill(x + 2 * u, y + 5 * u, x + 4 * u, y + 8 * u, 0xFFE0A46A);      // arm down
        g.fill(x + 8 * u, y + 2 * u, x + 10 * u, y + 6 * u, 0xFFE0A46A);     // arm waving
        g.fill(x + 4 * u, y + 9 * u, x + 8 * u, y + 11 * u, 0xFF3F51B5);     // legs
    }

   private void drawDrawer(GuiGraphicsExtractor var1, int var2, int var3) {
      this.b.begin(this.width, this.height, this.font, var2, var3);
      this.b.noBar = true;
      int i = this.b.X(141.0F);
      var1.fill(i, this.b.Y(20.4F), this.width, this.height, -1610612736);
      var1.fill(0, this.b.Y(20.4F), i, this.height, -13948117);
      var1.fill(i, this.b.Y(20.4F), i + Math.max(1, this.b.X(0.7F)), this.height, -14803425);
      boolean flag = this.b.over(0, this.b.Y(20.4F), i, this.b.Y(46.0F));
      var1.fill(0, this.b.Y(20.4F), i, this.b.Y(46.0F), flag ? -10855588 : -12039862);
      int j = this.b.X(30.3F);
      int k = this.b.X(10.0F);
      int l = (j - k) / 2;
      int i1 = Math.max(1, this.b.Y(1.2F));

      for (int j1 = 0; j1 < 3; j1++) {
         int k1 = this.b.Y(28.5F) + j1 * this.b.Y(3.8F);
         var1.fill(l, k1, l + k, k1 + i1, -1);
      }

      this.b.hit(0, this.b.Y(20.4F), i, this.b.Y(46.0F), () -> this.drawer = false);
      var1.fill(0, this.b.Y(46.0F), i, this.b.Y(46.6F), -14803425);

      for (int i3 = 0; i3 < LABELS.length; i3++) {
         int k3 = this.b.Y(46.6F + i3 * 22.4F);
         int l1 = this.b.Y(46.6F + (i3 + 1) * 22.4F);
         boolean flag1 = this.tab == i3;
         boolean flag2 = this.b.over(0, k3, i, l1);
         if (flag1 || flag2) {
            var1.fill(0, k3, i, l1, flag2 ? -10855588 : -11908534);
         }

         int i2 = this.b.Y(12.0F);
         int j2 = (j - i2) / 2;
         int k2 = (k3 + l1) / 2 - i2 / 2;
         TogHover.sideIcon(this, var1, i3, j2, k2, i2);
         ZText.draw(var1, this.font, L.t(LABELS[i3]), j, (k3 + l1) / 2.0F + 0.5F, this.b.big(), -1, false, false);
         int l2 = i3;
         this.b.hit(0, k3, i, l1, () -> this.setTab(l2));
      }

      int j3 = this.b.Y(46.6F + LABELS.length * 22.4F);
      var1.fill(0, j3, i, j3 + Math.max(1, this.b.Y(0.7F)), -14803425);
      this.nav.draw(var1, this.b.boxes, Math.max(1, this.height / 270));
   }

   private void capeIcon(GuiGraphicsExtractor g, int x, int y, int s) {
        int u = Math.max(1, s / 12);
        g.fill(x + 2 * u, y + u, x + s - 2 * u, y + s - u, 0xFF1E1E1F);
        g.fill(x + 3 * u, y + 2 * u, x + s - 3 * u, y + s - 2 * u, 0xFFC0392B);
        g.fill(x + 3 * u, y + 2 * u, x + s - 3 * u, y + 4 * u, 0xFFE74C3C);
        g.fill(x + s / 2 - u, y + 5 * u, x + s / 2 + u, y + s - 4 * u, 0xFFF5F5F5);
    }

   // ---------- Dressing Room (carousel) ----------

    /** Carousel: your current look first (only if it is not already one of your skins), your skins, then [+]. No wrap-around, so nothing repeats. */
    private List<Object> entries() {
        List<Object> l = new ArrayList<>();
        if (ZSkins.activeSkin() == null) l.add(OWN);
        l.addAll(ZSkins.library);
        l.add(ADD);
        return l;
    }

   private int count() { return entries().size(); }

   private Object entry(int i) {
        List<Object> l = entries();
        return i < 0 || i >= l.size() ? null : l.get(i);
    }

   private boolean isCurrent(Object e) { return e == OWN || (e != null && e == ZSkins.activeSkin()); }

   private void centerOnCurrent() {
        List<Object> l = entries();
        Object a = ZSkins.activeSkin();
        int i = a == null ? 0 : l.indexOf(a);
        center = Math.max(0, i);
    }

   private void drawHome(GuiGraphicsExtractor var1, float var2) {
      int i = this.count();
      if (!this.centered) {
         this.centerOnCurrent();
      }

      this.center = Math.max(0, Math.min(this.center, i - 1));
      float[] afloat = new float[]{0.6F, 0.85F, 0.85F, 0.6F};

      for (int j = 0; j < 4; j++) {
         Object object = this.entry(this.center + SIDE_OFF[j]);
         if (!this.side3d[j]) {
            this.slot(var1, object, this.b.X(SIDE_X[j]), afloat[j]);
         }

         if (object != null) {
            int k = this.b.X(SIDE_X[j]);
            int l = SIDE_OFF[j];
            this.b.hit(k - this.b.X(18.0F), this.b.Y(48.0F), k + this.b.X(18.0F), this.b.Y(138.0F), () -> {
               this.center = Math.max(0, Math.min(this.count() - 1, this.center + l));
               this.centered = true;
            });
         }
      }

      Object object1 = this.entry(this.center);
      if (object1 == ADD) {
         this.slot(var1, ADD, this.b.X(253.6F), 1.0F);
      }

      int j3 = this.b.Y(75.8F);
      int k3 = this.b.Y(98.0F);
      this.arrow(var1, this.b.X(195.0F), j3, this.b.X(217.5F), k3, false, this.center > 0 ? () -> {
         this.center--;
         this.centered = true;
      } : null);
      this.arrow(var1, this.b.X(292.8F), j3, this.b.X(315.0F), k3, true, this.center < i - 1 ? () -> {
         this.center++;
         this.centered = true;
      } : null);
      int l3 = this.b.X(160.7F);
      int i1 = this.b.X(319.5F);
      int j1 = this.b.Y(149.2F);
      int k1 = this.b.Y(164.0F);
      var1.fill(l3, j1, i1, k1, -534897121);
      int l1 = this.b.Y(10.0F);
      if (!ZFriends.icon(var1, "hanger@0.5x.icon", l3 + this.b.X(3.0F), (j1 + k1) / 2 - l1 / 2, l1, l1)) {
         ZFriends.selfFace(var1, l3 + this.b.X(3.0F), (j1 + k1) / 2 - l1 / 2, l1);
      }

      boolean flag = ZSkinType.homeCurrent(this, object1);
      String s = flag ? ZBedrockFiles.t("This is your current Character") : (object1 == ADD ? L.t("Add a new skin") : ((ZSkins.Skin)object1).name);
      ZText.fit(var1, this.font, s, (l3 + i1) / 2.0F + this.b.X(6.0F), (j1 + k1) / 2.0F + 0.5F, i1 - l3 - this.b.X(20.0F), var2, -1, true, false);
      int i2 = this.b.Y(165.7F);
      int j2 = this.b.Y(186.0F);
      if (flag) {
         ZSkinType.homeButton(this.b, var1, this.b.X(160.4F), i2, this.b.X(291.2F), j2, L.t("Edit Character"), null, 0, false, () -> this.setTab(1));
      } else if (object1 == ADD) {
         ZSkinType.homeButton(this.b, var1, this.b.X(160.4F), i2, this.b.X(291.2F), j2, L.t("Import Skin"), null, 0, false, this::importSkin);
      } else {
         ZSkins.Skin zskins$skin = (ZSkins.Skin)object1;
         ZSkinType.homeButton(
            this.b,
            var1,
            this.b.X(160.4F),
            i2,
            this.b.X(291.2F),
            j2,
            ZSkins.busy ? L.t("Applying…") : L.t("Use This Skin"),
            null,
            ZSkins.busy ? 3 : 2,
            false,
            () -> this.apply(zskins$skin)
         );
      }

      int i4 = this.b.X(292.8F);
      int k2 = this.b.X(318.8F);
      boolean flag1 = object1 instanceof ZSkins.Skin && true;
      ZSkinType.homeElevated(this.b, var1, i4, i2, k2, j2, flag1 ? 0 : 3, flag1 && this.b.over(i4, i2, k2, j2));
      ZSkinType.homeTrash(this, var1, (i4 + k2) / 2, Math.round(this.b.midY(i2, j2)), this.b.Y(10.0F), flag1 ? -11776948 : -9605778);
      if (flag1) {
         this.b.hit(i4, i2, k2, j2, () -> this.confirmDelete = true);
      }

      int l2 = this.b.X(323.8F);
      int i3 = this.b.X(349.8F);
      ZSkinType.homeElevated(this.b, var1, l2, i2, i3, j2, 0, this.b.over(l2, i2, i3, j2));
      ZSkinType.homeBulb(this, var1, (l2 + i3) / 2, Math.round(this.b.midY(i2, j2)), this.b.Y(10.0F));
      this.b.hit(l2, i2, i3, j2, () -> this.info = true);
   }

   private void arrow(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, boolean var6, Runnable var7) {
      ZSkinType.arrow(this, var1, var2, var3, var4, var5, var6, var7);
   }

   private void slot(GuiGraphicsExtractor var1, Object var2, int var3, float var4) {
      int i = this.b.Y(50.0F);
      int j = this.b.Y(85.0F);
      float f = j / 32.0F;
      if (var2 != null) {
         if (var2 == ADD) {
            KxFix.addFigureTail(var1, var3, i, f, var4, this);
         } else {
            Identifier identifier;
            boolean flag;
            if (var2 == OWN) {
               identifier = this.ownTexture();
               flag = ZSkins.currentVariant.equalsIgnoreCase("SLIM");
            } else {
               ZSkins.Skin zskins$skin = (ZSkins.Skin)var2;
               identifier = ZSkins.texture(zskins$skin);
               flag = zskins$skin.slim;
            }

            if (identifier != null) {
               front(var1, identifier, var3 - 8.0F * f, i, f, flag);
               if (var4 < 1.0F) {
                  int l = Math.round((1.0F - var4) * 200.0F) << 24;
                  float f1 = var3 - 8.0F * f;
                  int k = flag ? 3 : 4;
                  float[][] afloat = new float[][]{
                     {4.0F, 0.0F, 8.0F, 8.0F}, {4.0F, 8.0F, 8.0F, 12.0F}, {4 - k, 8.0F, k, 12.0F}, {12.0F, 8.0F, k, 12.0F}, {4.0F, 20.0F, 8.0F, 12.0F}
                  };

                  for (float[] afloat1 : afloat) {
                     var1.fill(
                        Math.round(f1 + afloat1[0] * f),
                        Math.round(i + afloat1[1] * f),
                        Math.round(f1 + (afloat1[0] + afloat1[2]) * f),
                        Math.round(i + (afloat1[1] + afloat1[3]) * f),
                        l
                     );
                  }
               }
            }
         }
      }
   }

   private Identifier ownTexture() {
        Identifier t = ZSkins.urlTexture(ZSkins.currentUrl);
        return t;
    }

   /** Front of a 64x64 skin: head, body, arms, legs (+ hat and jacket layers). */
    static void front(GuiGraphicsExtractor g, Identifier tex, float x, float y, float px, boolean slim) {
        int aw = slim ? 3 : 4;
        float ax = (4 - aw) * px;
        ZPlay.blitRegion(g, tex, x + 4 * px, y, 8, 8, 8, 8, 64, 64, px);                 // head
        ZPlay.blitRegion(g, tex, x + 4 * px, y + 8 * px, 20, 20, 8, 12, 64, 64, px);      // body
        ZPlay.blitRegion(g, tex, x + ax, y + 8 * px, 44, 20, aw, 12, 64, 64, px);          // right arm
        ZPlay.blitRegion(g, tex, x + 12 * px, y + 8 * px, 36, 52, aw, 12, 64, 64, px);     // left arm
        ZPlay.blitRegion(g, tex, x + 4 * px, y + 20 * px, 4, 20, 4, 12, 64, 64, px);      // right leg
        ZPlay.blitRegion(g, tex, x + 8 * px, y + 20 * px, 20, 52, 4, 12, 64, 64, px);     // left leg
        ZPlay.blitRegion(g, tex, x + 4 * px, y, 40, 8, 8, 8, 64, 64, px);                 // hat
        ZPlay.blitRegion(g, tex, x + 4 * px, y + 8 * px, 20, 36, 8, 12, 64, 64, px);      // jacket
    }

   private void trashIcon(GuiGraphicsExtractor g, int cx, int cy, int s, int col) {
        int t = Math.max(1, s / 10);
        g.fill(cx - s / 2, cy - s / 2 + 2 * t, cx + s / 2, cy - s / 2 + 3 * t, col);
        g.fill(cx - s / 6, cy - s / 2, cx + s / 6, cy - s / 2 + 2 * t, col);
        int x0 = cx - s / 2 + 2 * t, x1 = cx + s / 2 - 2 * t, y0 = cy - s / 2 + 4 * t, y1 = cy + s / 2;
        g.fill(x0, y0, x0 + t, y1, col); g.fill(x1 - t, y0, x1, y1, col); g.fill(x0, y1 - t, x1, y1, col);
        for (int i = 1; i <= 2; i++) { int lx = x0 + (x1 - x0) * i / 3; g.fill(lx, y0 + t, lx + t, y1 - 2 * t, col); }
    }

   private void bulb(GuiGraphicsExtractor g, int cx, int cy, int s) {
        int r = s * 2 / 5;
        g.fill(cx - r, cy - s / 2, cx + r, cy + s / 6, 0xFF1E1E1F);
        g.fill(cx - r + 1, cy - s / 2 + 1, cx + r - 1, cy + s / 6 - 1, 0xFFF7E04A);
        g.fill(cx - r / 2, cy + s / 6, cx + r / 2, cy + s / 2, 0xFF1E1E1F);
        g.fill(cx - 1, cy - s / 4, cx + 1, cy + s / 8, 0xFF1E1E1F);
    }

   private void drawClassic(GuiGraphicsExtractor var1, float var2) {
      int i = this.b.X(36.0F);
      int j = this.b.X(262.0F);
      int k = this.b.Y(28.0F);
      int l = this.b.Y(266.0F);
      var1.enableScissor(this.b.X(34.0F), k, this.b.X(265.0F), l);
      this.b.clipTop = k;
      this.b.clipBottom = l;
      int i1 = k - Math.round(this.scroll);
      ZText.draw(var1, this.font, L.t("OWNED SKINS"), i, i1 + this.b.Y(8.0F), this.b.big(), -1, false, true);
      i1 += this.b.Y(17.0F);
      int j1 = this.b.X(42.8F);
      int k1 = this.b.Y(55.0F);
      int l1 = this.b.X(2.5F);
      int i2 = Math.max(1, (j - i + l1) / (j1 + l1));
      List list = ZSkins.library;
      int j2 = list.size() + 1;

      for (int k2 = 0; k2 < j2; k2++) {
         int l2 = k2 % i2;
         int i3 = k2 / i2;
         int j3 = i + l2 * (j1 + l1);
         int k3 = i1 + i3 * (k1 + l1);
         boolean flag = k2 == 0 ? this.selected == -2 : this.selected == k2 - 1;
         boolean flag1 = this.b.over(j3, k3, j3 + j1, k3 + k1) && k3 >= k;
         int l3 = Math.max(1, this.b.X(0.7F));
         TogHover.skinOuter(var1, j3, k3, j3 + j1, k3 + k1, flag ? (k2 == 0 ? -7543054 : -12810969) : -14803425);
         var1.fill(j3 + l3, k3 + l3, j3 + j1 - l3, k3 + k1 - l3, k2 == 0 ? (flag1 ? -9605778 : -10855588) : (flag1 ? -12039862 : -13553101));
         float f = (k1 - this.b.Y(10.0F)) / 32.0F;
         if (k2 == 0) {
            ZSkinSlot.draw(this, var1, j3 + j1 / 2.0F, k3 + this.b.Y(5.0F), f);
         } else {
            ZSkins.Skin zskins$skin = (ZSkins.Skin)list.get(k2 - 1);
            Identifier identifier = ZSkins.texture(zskins$skin);
            if (identifier != null) {
               ZSkinSlot.skin(var1, identifier, j3 + j1 / 2.0F - 8.0F * f, k3 + this.b.Y(5.0F), f, zskins$skin.slim);
            }
         }

         int index = k2;
         this.b.hit(j3, k3, j3 + j1, k3 + k1, () -> this.selected = index == 0 ? -2 : index - 1);
      }

      int k5 = (j2 + i2 - 1) / i2;
      i1 += k5 * (k1 + l1) + this.b.Y(6.0F);
      var1.fill(this.b.X(40.0F), i1, this.b.X(258.0F), i1 + this.b.Y(1.2F), -12959424);
      i1 += this.b.Y(6.0F);
      float f1 = i1 + Math.round(this.scroll) - k;
      this.b.clipTop = -1;
      this.b.clipBottom = Integer.MAX_VALUE;
      var1.disableScissor();
      this.maxScroll = Math.max(0.0F, f1 - (l - k));
      this.scroll = Math.max(0.0F, Math.min(this.scroll, this.maxScroll));
      this.scrollbar(var1, k, l, f1);
      this.expandButton(var1);
      ZSkins.Skin zskins$skin1 = this.selected >= 0 && this.selected < list.size() ? (ZSkins.Skin)list.get(this.selected) : null;
      int l5 = this.b.X(268.0F);
      int i6 = this.b.X(478.0F);
      int j6 = this.b.Y(196.0F);
      int k6 = this.b.Y(267.5F);
      this.panel(var1, l5, j6, i6, k6);
      if (this.selected == -2) {
         ZText.draw(var1, this.font, L.t("IMPORT SKIN"), l5 + this.b.X(4.0F), j6 + this.b.Y(7.5F), this.b.big(), -1, false, true);
         int l6 = this.b.Y(8.0F);
         this.bulb(var1, l5 + this.b.X(9.0F), j6 + this.b.Y(24.0F), l6);
         int j7 = j6 + this.b.Y(17.0F);

         for (String s2 : ZText.wrap(
            this.font,
            L.t("Import a png image (64x32 or 64x64) from your device to use as a skin. It will be set on your Minecraft Java account."),
            i6 - l5 - this.b.X(22.0F),
            var2
         )) {
            ZText.draw(var1, this.font, s2, l5 + this.b.X(17.0F), j7 + this.b.Y(5.0F), var2, -1, false, false);
            j7 += this.b.Y(10.0F);
         }

         int k7 = k6 - this.b.Y(21.0F);
         int i8 = k6 - this.b.Y(2.5F);
         this.b.button(var1, l5 + this.b.X(2.0F), k7, this.b.X(385.0F), i8, L.t("Choose New Skin"), null, 0, false, this::importSkin);
         int i4 = this.b.X(457.5F);
         int j4 = this.b.X(476.5F);
         this.b.elevated(var1, i4, k7, j4, i8, 0, this.b.over(i4, k7, j4, i8));
         this.bulb(var1, (i4 + j4) / 2, Math.round(this.b.midY(k7, i8)), this.b.Y(9.0F));
         this.b.hit(i4, k7, j4, i8, () -> this.info = true);
      } else if (zskins$skin1 == null) {
         ZText.draw(var1, this.font, L.t("GETTING STARTED"), l5 + this.b.X(4.0F), j6 + this.b.Y(7.5F), this.b.big(), -1, false, true);
         int i7 = j6 + this.b.Y(18.0F);

         for (String s1 : ZText.wrap(this.font, L.t("Select items on the left to see how they look on your character!"), i6 - l5 - this.b.X(10.0F), var2)) {
            ZText.draw(var1, this.font, s1, l5 + this.b.X(4.0F), i7 + this.b.Y(5.0F), var2, -1, false, false);
            i7 += this.b.Y(10.0F);
         }
      } else {
         String s = L.t("By You");
         float f2 = this.font.width(s) * ZText.crisp(this.b.big());
         ZText.draw(var1, this.font, s, i6 - this.b.X(4.0F) - f2, j6 + this.b.Y(7.5F), this.b.big(), -1, false, false);
         ZText.fit(
            var1,
            this.font,
            zskins$skin1.name.toUpperCase(),
            l5 + this.b.X(4.0F),
            j6 + this.b.Y(7.5F),
            i6 - l5 - f2 - this.b.X(14.0F),
            this.b.big(),
            -1,
            false,
            true
         );
         ZText.draw(var1, this.font, L.t("Model:"), l5 + this.b.X(8.0F), j6 + this.b.Y(25.0F), var2, -1, false, false);
         int l7 = l5 + this.b.X(50.0F);
         int j8 = j6 + this.b.Y(18.0F);
         int k8 = j6 + this.b.Y(32.0F);
         int l8 = this.b.X(60.0F);
         this.b.button(var1, l7, j8, l7 + l8, k8, L.t("Classic"), null, !zskins$skin1.slim ? 2 : 0, false, () -> ZSkins.setSlim(zskins$skin1, false));
         this.b
            .button(
               var1,
               l7 + l8 + this.b.X(3.0F),
               j8,
               l7 + 2 * l8 + this.b.X(3.0F),
               k8,
               L.t("Slim"),
               null,
               zskins$skin1.slim ? 2 : 0,
               false,
               () -> ZSkins.setSlim(zskins$skin1, true)
            );
         ZText.draw(var1, this.font, "✔", l5 + this.b.X(8.0F), j6 + this.b.Y(42.0F), var2, -9714097, false, false);
         ZText.draw(var1, this.font, L.t("Can be used in any world and server"), l5 + this.b.X(17.0F), j6 + this.b.Y(42.0F), var2, -1, false, false);
         int k4 = k6 - this.b.Y(21.0F);
         int l4 = k6 - this.b.Y(2.5F);
         ZSkinType.noButton(
            this.b,
            var1,
            l5 + this.b.X(2.0F),
            k4,
            this.b.X(453.0F),
            l4,
            ZSkins.busy ? L.t("Applying…") : L.t("Equip"),
            null,
            ZSkins.busy ? 3 : 2,
            false,
            () -> this.apply(zskins$skin1)
         );
         int i5 = this.b.X(457.5F);
         int j5 = this.b.X(476.5F);
         this.b.elevated(var1, i5, k4, j5, l4, 0, this.b.over(i5, k4, j5, l4));
         this.trashIcon(var1, (i5 + j5) / 2, Math.round(this.b.midY(k4, l4)), this.b.Y(10.0F), -11776948);
         this.b.hit(i5, k4, j5, l4, () -> this.confirmDelete = true);
      }
   }

   private void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(0.7f), y0 + b.Y(0.7f), x1 - b.X(0.7f), y1 - b.Y(0.7f), 0xF0262627);
        g.fill(x0 + b.X(0.7f), y0 + b.Y(0.7f), x1 - b.X(0.7f), y0 + b.Y(14.5f), 0xFF313233);
    }

   private void scrollbar(GuiGraphicsExtractor g, int top, int bottom, float content) {
        int x0 = b.X(259.5f), x1 = b.X(262.5f);
        g.fill(x0, top + b.Y(4), x1, bottom - b.Y(4), 0xFF313233);
        float view = bottom - top - b.Y(8);
        float h = content <= 0 ? view : Math.max(b.Y(12), view * Math.min(1f, (bottom - top) / content));
        float y = top + b.Y(4) + (maxScroll <= 0 ? 0 : (view - h) * scroll / maxScroll);
        g.fill(x0, Math.round(y), x1, Math.round(y + h), 0xFFC6C6C6);
    }

   /** The green "pantalla completa" button at the bottom right of the model. */
    private void expandButton(GuiGraphicsExtractor g) {
        int x0 = b.X(457), y0 = b.Y(156.5f), x1 = b.X(477), y1 = b.Y(177);
        boolean hov = b.over(x0, y0, x1, y1);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(0.7f), y0 + b.Y(0.7f), x1 - b.X(0.7f), y1 - b.Y(0.7f), hov ? 0xFFB1B2B5 : 0xFFD0D1D4);
        int cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, r = b.Y(6), t = Math.max(1, b.Y(1.4f));
        int col = 0xFF3C8527;
        for (int i = 0; i <= r; i++) {   // diagonal arrows to the four corners
            g.fill(cx - i - t / 2, cy - i - t / 2, cx - i + t, cy - i + t, col);
            g.fill(cx + i - t / 2, cy - i - t / 2, cx + i + t, cy - i + t, col);
            g.fill(cx - i - t / 2, cy + i - t / 2, cx - i + t, cy + i + t, col);
            g.fill(cx + i - t / 2, cy + i - t / 2, cx + i + t, cy + i + t, col);
        }
        int a = b.Y(3);
        g.fill(cx - r - t, cy - r - t, cx - r + a, cy - r, col); g.fill(cx - r - t, cy - r - t, cx - r, cy - r + a, col);
        g.fill(cx + r - a, cy - r - t, cx + r + t, cy - r, col); g.fill(cx + r, cy - r - t, cx + r + t, cy - r + a, col);
        g.fill(cx - r - t, cy + r, cx - r + a, cy + r + t, col); g.fill(cx - r - t, cy + r - a, cx - r, cy + r + t, col);
        g.fill(cx + r - a, cy + r, cx + r + t, cy + r + t, col); g.fill(cx + r, cy + r - a, cx + r + t, cy + r + t, col);
        b.hit(x0, y0, x1, y1, () -> full = !full);
    }

   /** Full-screen look at the model: only the model and the button to go back. */
    private void drawExpand(GuiGraphicsExtractor g) {
        expandButton(g);
    }

   private void slotMini(GuiGraphicsExtractor g, float cx, int top, float px) {
        g.fill(Math.round(cx - 4 * px), top, Math.round(cx + 4 * px), Math.round(top + 8 * px), 0xFF8B8B8D);
        g.fill(Math.round(cx - 4 * px), Math.round(top + 8 * px), Math.round(cx + 4 * px), Math.round(top + 20 * px), 0xFF7A7A7C);
        g.fill(Math.round(cx - 8 * px), Math.round(top + 8 * px), Math.round(cx - 4 * px), Math.round(top + 20 * px), 0xFF707072);
        g.fill(Math.round(cx + 4 * px), Math.round(top + 8 * px), Math.round(cx + 8 * px), Math.round(top + 20 * px), 0xFF707072);
        g.fill(Math.round(cx - 4 * px), Math.round(top + 20 * px), Math.round(cx + 4 * px), Math.round(top + 32 * px), 0xFF666668);
    }

   static int rarityColor(String r) {
        return switch (r) { case ZEmotes.UNCOMMON -> 0xFF3F8C4A; case ZEmotes.RARE -> 0xFF1F3F9E; case ZEmotes.EPIC -> 0xFF6A2E91; default -> 0xFF5E5F60; };
    }

   static int rarityBar(String r) {
        return switch (r) { case ZEmotes.UNCOMMON -> 0xFF6FD27E; case ZEmotes.RARE -> 0xFF6FA0FF; case ZEmotes.EPIC -> 0xFFC07BFF; default -> 0xFFFFFFFF; };
    }

   private int[] tileRect(boolean all, int i) {
        float x = TX0 + (i % 6) * (TILE + TGAP), y = (all ? ALL_Y : OWN_Y) + (i / 6) * (TILE + TGAP);
        return new int[] { b.X(x), b.Y(y), b.X(x + TILE), b.Y(y + TILE) };
    }

   /** One gray 3D figure per tile, posed like the emote (Bedrock's thumbnails). */
    private void addEmoteWidgets() {
        emoteWidgets.clear(); emoteWidgetFor.clear();
        if (tab != EMOTES || full || equipFor != null) {
            if (equipFor != null) addSlotWidgets();
            return;
        }
        Supplier<?> sup = ZEmotes.mannequinSkin();
        if (sup == null) return;
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < ZEmotes.ALL.size(); i++) {
                int[] r = tileRect(pass == 1, i);
                AbstractWidget w = ZSkin.create(minecraft, r[2] - r[0] - b.X(2), r[3] - r[1] - b.Y(4), sup);
                if (w == null) return;
                w.setX(r[0] + b.X(1)); w.setY(r[1] + b.Y(1));
                addRenderableWidget(w);
                emoteWidgets.add(w); emoteWidgetFor.add(ZEmotes.ALL.get(i));
            }
    }

   private void poseWidgets() {
      ZFix.update(this);

      for (int i = 0; i < this.emoteWidgets.size(); i++) {
         ZEmotes.Emote zemotes$emote = this.emoteWidgetFor.get(i);
         ZEmotes.applyToWidget(this.emoteWidgets.get(i), zemotes$emote == null ? null : ZPoses.thumb(zemotes$emote));
      }

      if (this.tab == 3 && this.model != null) {
         ZSkin.capeIdle(this.model, (float)(System.nanoTime() - this.capeStart) / 1.0E9F);
      }

      if (this.tab == 2 && this.model != null) {
         float[] afloat = null;
         if (this.emoteSel != null && this.playStart != 0L) {
            float f = (float)(System.nanoTime() - this.playStart) / 1.0E9F;
            if (f <= this.emoteSel.length) {
               afloat = ZEmotes.pose(this.emoteSel, f);
            } else {
               this.playStart = 0L;
            }
         }

         ZEmotes.applyToWidget(this.model, afloat);
      }
   }

   /** Tile backgrounds: drawn before the 3D figures. */
    private void emotesUnder(GuiGraphicsExtractor g) {
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < ZEmotes.ALL.size(); i++) {
                ZEmotes.Emote e = ZEmotes.ALL.get(i);
                int[] r = tileRect(pass == 1, i);
                boolean hov = equipFor == null && !drawer && b.over(r[0], r[1], r[2], r[3]);
                int c = pass == 0 ? 0xFF5E5F60 : rarityColor(e.rarity);   // "Owned" tiles are grey in Bedrock
                g.fill(r[0], r[1], r[2], r[3], 0xFF1E1E1F);
                g.fill(r[0] + b.X(0.5f), r[1] + b.Y(0.5f), r[2] - b.X(0.5f), r[3] - b.Y(0.5f), hov ? (c & 0xFFFFFF | 0xFF000000) + 0x00101010 : c);
            }
    }

   private void drawEmotes(GuiGraphicsExtractor var1, float var2) {
      int i = this.b.X(38.0F);
      int j = this.b.X(254.0F);
      ZText.draw(var1, this.font, L.t("OWNED EMOTES"), i, this.b.Y(38.0F), this.b.big(), -1, false, true);
      boolean flag = false;

      for (String s : ZEmotes.slots) {
         if (s != null) {
            flag = true;
         }
      }

      this.b.button(var1, i, this.b.Y(47.0F), j, this.b.Y(65.0F), L.t("Clear All"), null, flag ? 0 : 3, false, flag ? () -> {
         for (int k4 = 0; k4 < 4; k4++) {
            ZEmotes.setSlot(k4, null);
         }

         this.toast(L.t("Equipped emotes removed"));
      } : null);

      for (int i2 = 0; i2 < 2; i2++) {
         for (int k2 = 0; k2 < ZEmotes.ALL.size(); k2++) {
            ZEmotes.Emote zemotes$emote = ZEmotes.ALL.get(k2);
            int[] aint = this.tileRect(i2 == 1, k2);
            int k = this.b.Y(3.0F);
            var1.fill(aint[0] + this.b.X(0.5F), aint[3] - k - this.b.Y(0.5F), aint[2] - this.b.X(0.5F), aint[3] - this.b.Y(0.5F), -1879048192);
            int l = i2 != 0 && !zemotes$emote.rarity.equals("Common") ? this.b.X(11.0F) : this.b.X(4.0F);
            ZTileBar.draw(var1, aint[0] + this.b.X(2.0F), aint[3] - k, aint[0] + this.b.X(2.0F) + l, aint[3] - this.b.Y(1.2F), zemotes$emote.rarity);
            int i1 = ZEmotes.slotOf(zemotes$emote.id);
            if (zemotes$emote == this.emoteSel && i2 == 0) {
               this.frame(var1, aint, -12810969, this.b.X(1.0F));
            }

            if (i2 == 0 && i1 >= 0) {
               int j1 = this.b.X(5.0F);
               int k1 = Math.max(1, this.b.X(1.0F));
               int l1 = -2057666;
               var1.fill(aint[0], aint[1], aint[0] + j1, aint[1] + k1, l1);
               var1.fill(aint[0], aint[1], aint[0] + k1, aint[1] + j1, l1);
               var1.fill(aint[2] - j1, aint[1], aint[2], aint[1] + k1, l1);
               var1.fill(aint[2] - k1, aint[1], aint[2], aint[1] + j1, l1);
               var1.fill(aint[0], aint[3] - k1, aint[0] + j1, aint[3], l1);
               var1.fill(aint[0], aint[3] - j1, aint[0] + k1, aint[3], l1);
               var1.fill(aint[2] - j1, aint[3] - k1, aint[2], aint[3], l1);
               var1.fill(aint[2] - k1, aint[3] - j1, aint[2], aint[3], l1);
               numKey(var1, this.b, this.font, aint[2] - this.b.X(7.5F), aint[1] + this.b.Y(7.5F), 11.0F, String.valueOf(i1 + 1));
            }

            if ((zemotes$emote != this.emoteSel || i2 != 0) && this.b.over(aint[0], aint[1], aint[2], aint[3]) && this.equipFor == null && !this.drawer) {
               TogHover.hoverFrame(this, var1, aint, -1, this.b.X(0.7F));
            }

            this.b.hit(aint[0], aint[1], aint[2], aint[3], () -> {
               this.emoteSel = zemotes$emote;
               this.playStart = System.nanoTime();
            });
         }
      }

      int j2 = this.b.Y(143.79999F);
      var1.fill(this.b.X(40.0F), j2, this.b.X(252.0F), j2 + this.b.Y(1.2F), -12959424);
      ZText.draw(var1, this.font, L.t("ALL EMOTES"), i, this.b.Y(152.5F), this.b.big(), -1, false, true);
      this.scrollbar(var1, this.b.Y(28.0F), this.b.Y(266.0F), 0.0F);
      this.expandButton(var1);
      int l2 = this.b.X(268.0F);
      int i3 = this.b.X(478.0F);
      int j3 = this.b.Y(196.0F);
      int k3 = this.b.Y(267.5F);
      this.panel(var1, l2, j3, i3, k3);
      if (this.emoteSel != null) {
         float f = this.font.width(L.t(this.emoteSel.rarity)) * ZText.crisp(this.b.big());
         ZText.draw(var1, this.font, L.t(this.emoteSel.rarity), i3 - this.b.X(4.0F) - f, j3 + this.b.Y(7.5F), this.b.big(), -1, false, false);
         ZText.fit(
            var1,
            this.font,
            this.emoteSel.name().toUpperCase(),
            l2 + this.b.X(4.0F),
            j3 + this.b.Y(7.5F),
            i3 - l2 - f - this.b.X(14.0F),
            this.b.big(),
            -1,
            false,
            true
         );
         String s1 = L.t("By Orevista");
         ZText.draw(var1, this.font, s1, l2 + this.b.X(3.0F), j3 + this.b.Y(25.0F), this.b.big(), -1, false, false);
         var1.fill(
            l2 + this.b.X(3.0F),
            j3 + this.b.Y(29.5F),
            l2 + this.b.X(3.0F) + Math.round(this.font.width(s1) * ZText.crisp(this.b.big())),
            j3 + this.b.Y(30.2F),
            -1
         );
         int i4 = this.b.Y(246.5F);
         int j4 = this.b.Y(265.4F);
         ZEmotes.Emote zemotes$emote1 = this.emoteSel;
         this.b.button(var1, this.b.X(269.6F), i4, this.b.X(351.4F), j4, L.t("Equip"), null, 0, false, () -> this.equipFor = zemotes$emote1);
         this.b.button(var1, this.b.X(353.7F), i4, this.b.X(455.5F), j4, L.t("@media|Play"), null, 0, false, () -> this.playStart = System.nanoTime());
      } else {
         ZText.draw(var1, this.font, L.t("GETTING STARTED"), l2 + this.b.X(4.0F), j3 + this.b.Y(7.5F), this.b.big(), -1, false, true);
         int l3 = j3 + this.b.Y(18.0F);

         for (String s2 : ZText.wrap(this.font, L.t("Select items on the left to see how they look on your character!"), i3 - l2 - this.b.X(10.0F), var2)) {
            ZText.draw(var1, this.font, s2, l2 + this.b.X(4.0F), l3 + this.b.Y(5.0F), var2, -1, false, false);
            l3 += this.b.Y(10.0F);
         }
      }
   }

   private void frame(GuiGraphicsExtractor g, int[] r, int col, int t) {
        t = Math.max(1, t);
        g.fill(r[0], r[1], r[2], r[1] + t, col); g.fill(r[0], r[3] - t, r[2], r[3], col);
        g.fill(r[0], r[1], r[0] + t, r[3], col); g.fill(r[2] - t, r[1], r[2], r[3], col);
    }

   private void addSlotWidgets() {
        Supplier<?> sup = ZEmotes.mannequinSkin();
        if (sup == null) return;
        for (int i = 0; i < 4; i++) {
            ZEmotes.Emote e = ZEmotes.slots[i] == null ? null : ZEmotes.byId(ZEmotes.slots[i]);
            if (e == null) continue;
            AbstractWidget w = ZSkin.create(minecraft, b.X(CROSS_S - 8), b.Y(CROSS_S - 6), sup);
            if (w == null) return;
            w.setX(b.X(CROSS[i][0] + 4)); w.setY(b.Y(CROSS[i][1] + 3));
            addRenderableWidget(w);
            emoteWidgets.add(w); emoteWidgetFor.add(e);
        }
    }

   static void crossUnder(GuiGraphicsExtractor var0, ZB var1, int var2) {
      ZWheel.crossUnder(var0, var1, var2);
   }

   static void crossOver(GuiGraphicsExtractor var0, ZB var1, Font var2) {
      ZWheel.crossOver(var0, var1, var2);
   }

   private int crossHover() {
        for (int i = 0; i < 4; i++) if (b.over(b.X(CROSS[i][0]), b.Y(CROSS[i][1]), b.X(CROSS[i][0] + CROSS_S), b.Y(CROSS[i][1] + CROSS_S))) return i;
        return -1;
    }

   /** The equip window: grey title bar with ×, dark body, the cross of 4 slots. */
    private void equipUnder(GuiGraphicsExtractor g) {
        g.fill(0, 0, width, height, 0xB0000000);
        int x0 = b.X(98), y0 = b.Y(15), x1 = b.X(382), y1 = b.Y(254.5f);
        g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, 0xFF000000);
        g.fill(x0, y0, x1, y1, 0xFFC6C6C6);
        g.fill(b.X(103), b.Y(36), b.X(376.5f), b.Y(249.5f), 0xFF262627);
        g.fill(b.X(103), b.Y(249.5f), b.X(376.5f), b.Y(250.3f), 0xFFFFFFFF);
        crossUnder(g, b, crossHover());
    }

   private void equipOver(GuiGraphicsExtractor var1, int var2, int var3) {
      this.b.begin(this.width, this.height, this.font, var2, var3);
      this.b.noBar = true;
      crossOver(var1, this.b, this.font);
      ZEmotes.Emote zemotes$emote = this.equipFor;

      for (int i = 0; i < 4; i++) {
         int j = i;
         this.b.hit(this.b.X(CROSS[i][0]), this.b.Y(CROSS[i][1]), this.b.X(CROSS[i][0] + 52.5F), this.b.Y(CROSS[i][1] + 52.5F), () -> {
            ZEmotes.setSlot(j, zemotes$emote.id);
            this.equipFor = null;
            String unused = L.t("Emote equipped in slot ") + (j + 1);
            this.toast(ZWheel.equipMsg(zemotes$emote));
         });
      }

      int j1 = this.b.X(371.0F);
      int k1 = this.b.Y(26.0F);
      boolean flag = this.b.over(j1 - this.b.X(6.0F), k1 - this.b.Y(6.0F), j1 + this.b.X(6.0F), k1 + this.b.Y(6.0F));
      int k = this.b.Y(flag ? 6.0F : 5.0F);
      int l = Math.max(1, k / 4);

      for (int i1 = -k / 2; i1 < k / 2; i1++) {
         var1.fill(j1 + i1, k1 + i1, j1 + i1 + l, k1 + i1 + l, -13948117);
         var1.fill(j1 + i1, k1 - i1 - l, j1 + i1 + l, k1 - i1, -13948117);
      }

      this.b.hit(j1 - this.b.X(7.0F), k1 - this.b.Y(7.0F), j1 + this.b.X(7.0F), k1 + this.b.Y(7.0F), () -> this.equipFor = null);
      this.nav.draw(var1, this.b.boxes, Math.max(1, this.height / 270));
   }

   private void drawCapes(GuiGraphicsExtractor var1, float var2) {
      int i = this.b.X(36.0F);
      int j = this.b.X(262.0F);
      int k = this.b.Y(30.0F);
      ZText.draw(var1, this.font, L.t("OWNED CAPES"), i, k + this.b.Y(5.0F), this.b.big(), -1, false, true);
      k += this.b.Y(12.0F);
      ZSkins.Cape zskins$cape = ZSkins.activeCape();
      ZCapes.Custom zcapes$custom = ZCapes.active;
      boolean flag = zskins$cape != null || zcapes$custom != null;
      int l = k + this.b.Y(19.0F);
      this.b.button(var1, i, k, j, l, L.t("None"), null, flag ? 0 : 3, false, flag ? () -> {
         this.selNone = true;
         this.selCape = null;
         this.selCustom = null;
         this.addCape = false;
      } : null);
      k = l + this.b.Y(4.0F);
      List list = ZSkins.capes;
      int i1 = this.b.Y(34.0F);
      int j1 = this.b.X(2.5F);
      int k1 = Math.max(1, (j - i + j1) / (i1 + j1));

      for (int l1 = 0; l1 < list.size(); l1++) {
         ZSkins.Cape zskins$cape1 = (ZSkins.Cape)list.get(l1);
         int i2 = i + l1 % k1 * (i1 + j1);
         int j2 = k + l1 / k1 * (i1 + j1);
         boolean flag1 = this.b.over(i2, j2, i2 + i1, j2 + i1);
         boolean flag2 = zskins$cape1 == this.selCape;
         TogHover.capeTile(var1, zskins$cape1, i2, j2, i1, flag1, flag2);
         this.b.hit(i2, j2, i2 + i1, j2 + i1, () -> {
            this.selCape = zskins$cape1;
            this.selNone = false;
            this.selCustom = null;
            this.addCape = false;
         });
      }

      List list1 = ZCapes.list;

      for (int k4 = 0; k4 <= list1.size(); k4++) {
         int i5 = list.size() + k4;
         int k5 = i + i5 % k1 * (i1 + j1);
         int i6 = k + i5 / k1 * (i1 + j1);
         boolean flag3 = this.b.over(k5, i6, k5 + i1, i6 + i1);
         int k2 = Math.max(1, this.b.X(0.7F));
         if (k4 == list1.size()) {
            var1.fill(k5, i6, k5 + i1, i6 + i1, this.addCape ? -7543054 : -14803425);
            var1.fill(k5 + k2, i6 + k2, k5 + i1 - k2, i6 + i1 - k2, flag3 ? -9605778 : -10855588);
            int l2 = k5 + i1 / 2;
            int i3 = i6 + i1 / 2;
            int j3 = this.b.Y(7.0F);
            int k3 = Math.max(1, this.b.Y(1.6F));
            var1.fill(l2 - j3, i3 - k3 / 2, l2 + j3, i3 - k3 / 2 + k3, -1);
            var1.fill(l2 - k3 / 2, i3 - j3, l2 - k3 / 2 + k3, i3 + j3, -1);
            this.b.hit(k5, i6, k5 + i1, i6 + i1, () -> {
               this.addCape = true;
               this.selCape = null;
               this.selNone = false;
               this.selCustom = null;
            });
         } else {
            ZCapes.Custom zcapes$custom1 = (ZCapes.Custom)list1.get(k4);
            boolean flag4 = zcapes$custom1 == zcapes$custom;
            boolean flag5 = zcapes$custom1 == this.selCustom;
            TogHover.capeTileCustom(var1, zcapes$custom1, k5, i6, i1, flag3, flag5, flag4);
            this.b.hit(k5, i6, k5 + i1, i6 + i1, () -> {
               this.selCustom = zcapes$custom1;
               this.selCape = null;
               this.selNone = false;
               this.addCape = false;
            });
         }
      }

      int l4 = list.size() + list1.size() + 1;
      int j5 = (l4 + k1 - 1) / k1;
      k += j5 * (i1 + j1) + this.b.Y(4.0F);
      var1.fill(this.b.X(40.0F), k, this.b.X(258.0F), k + this.b.Y(1.2F), -12959424);
      this.scrollbar(var1, this.b.Y(28.0F), this.b.Y(266.0F), 0.0F);
      this.expandButton(var1);
      int l5 = this.b.X(268.0F);
      int j6 = this.b.X(478.0F);
      int k6 = this.b.Y(196.0F);
      int l6 = this.b.Y(267.5F);
      this.panel(var1, l5, k6, j6, l6);
      if (this.addCape) {
         ZText.draw(var1, this.font, L.t("ADD CAPE"), l5 + this.b.X(4.0F), k6 + this.b.Y(7.5F), this.b.big(), -1, false, true);
         this.bulb(var1, l5 + this.b.X(9.0F), k6 + this.b.Y(24.0F), this.b.Y(8.0F));
         int j7 = k6 + this.b.Y(17.0F);

         for (String s5 : ZText.wrap(
            this.font,
            L.t("Import a cape png image (64x32 or HD 128x64, 256x128…). You and players with Orevista on servers that have it will see it."),
            j6 - l5 - this.b.X(22.0F),
            var2
         )) {
            ZText.draw(var1, this.font, s5, l5 + this.b.X(17.0F), j7 + this.b.Y(5.0F), var2, -1, false, false);
            j7 += this.b.Y(10.0F);
         }

         this.b
            .button(
               var1,
               l5 + this.b.X(2.0F),
               l6 - this.b.Y(21.0F),
               j6 - this.b.X(2.0F),
               l6 - this.b.Y(2.5F),
               L.t("Choose New Cape"),
               null,
               0,
               false,
               this::importCape
            );
      } else if (this.selCustom != null) {
         ZCapes.Custom zcapes$custom2 = this.selCustom;
         String s3 = L.t("By You");
         float f = this.font.width(s3) * ZText.crisp(this.b.big());
         ZText.draw(var1, this.font, s3, j6 - this.b.X(4.0F) - f, k6 + this.b.Y(7.5F), this.b.big(), -1, false, false);
         ZText.fit(
            var1,
            this.font,
            zcapes$custom2.name.toUpperCase(),
            l5 + this.b.X(4.0F),
            k6 + this.b.Y(7.5F),
            j6 - l5 - f - this.b.X(14.0F),
            this.b.big(),
            -1,
            false,
            true
         );
         ZText.draw(var1, this.font, "✔", l5 + this.b.X(8.0F), k6 + this.b.Y(25.0F), var2, -9714097, false, false);
         ZText.draw(var1, this.font, L.t("Orevista PNG Cape"), l5 + this.b.X(17.0F), k6 + this.b.Y(25.0F), var2, -1, false, false);
         ZText.fit(
            var1,
            this.font,
            L.t("Players with Orevista can see it"),
            l5 + this.b.X(17.0F),
            k6 + this.b.Y(36.0F),
            j6 - l5 - this.b.X(22.0F),
            var2,
            -5131595,
            false,
            false
         );
         boolean flag7 = ZCapes.active == zcapes$custom2;
         int l7 = l6 - this.b.Y(21.0F);
         int i8 = l6 - this.b.Y(2.5F);
         this.b
            .button(
               var1,
               l5 + this.b.X(2.0F),
               l7,
               this.b.X(453.0F),
               i8,
               flag7 ? L.t("Equipped") : L.t("Equip"),
               null,
               flag7 ? 3 : 2,
               false,
               flag7 ? null : () -> {
                  ZCapes.setActive(zcapes$custom2);
                  this.toast(L.t("Now wearing ") + zcapes$custom2.name);
                  this.selCustom = null;
                  this.modelKey = null;
               }
            );
         int i4 = this.b.X(457.5F);
         int j4 = this.b.X(476.5F);
         this.b.elevated(var1, i4, l7, j4, i8, 0, this.b.over(i4, l7, j4, i8));
         this.trashIcon(var1, (i4 + j4) / 2, Math.round(this.b.midY(l7, i8)), this.b.Y(10.0F), -11776948);
         this.b.hit(i4, l7, j4, i8, () -> {
            ZCapes.delete(zcapes$custom2);
            this.selCustom = null;
            this.modelKey = null;
            this.toast(L.t("Cape removed"));
         });
      } else if (this.selCape == null && !this.selNone) {
         ZText.draw(var1, this.font, L.t("GETTING STARTED"), l5 + this.b.X(4.0F), k6 + this.b.Y(7.5F), this.b.big(), -1, false, true);
         int i7 = k6 + this.b.Y(18.0F);

         for (String s4 : ZText.wrap(this.font, L.t("Select items on the left to see how they look on your character!"), j6 - l5 - this.b.X(10.0F), var2)) {
            ZText.draw(var1, this.font, s4, l5 + this.b.X(4.0F), i7 + this.b.Y(5.0F), var2, -1, false, false);
            i7 += this.b.Y(10.0F);
         }
      } else {
         String s1 = this.selNone ? "NONE" : this.selCape.alias.toUpperCase();
         ZText.fit(var1, this.font, s1, l5 + this.b.X(4.0F), k6 + this.b.Y(7.5F), j6 - l5 - this.b.X(70.0F), this.b.big(), -1, false, true);
         String s2 = L.t("By Mojang");
         if (!this.selNone) {
            ZText.draw(
               var1, this.font, s2, j6 - this.b.X(4.0F) - this.font.width(s2) * ZText.crisp(this.b.big()), k6 + this.b.Y(7.5F), this.b.big(), -1, false, false
            );
         }

         ZText.draw(var1, this.font, "✔", l5 + this.b.X(8.0F), k6 + this.b.Y(25.0F), var2, -9714097, false, false);
         ZText.draw(
            var1,
            this.font,
            this.selNone ? L.t("Take off the cape you're wearing") : L.t("Cape from your Minecraft Java account"),
            l5 + this.b.X(17.0F),
            k6 + this.b.Y(25.0F),
            var2,
            -1,
            false,
            false
         );
         boolean flag6 = this.selNone ? !flag : this.selCape.active && zcapes$custom == null;
         int k7 = l6 - this.b.Y(21.0F);
         int l3 = l6 - this.b.Y(2.5F);
         String s = ZSkins.busy ? L.t("Applying…") : (flag6 ? L.t("Equipped") : (this.selNone ? L.t("Remove Cape") : L.t("Equip")));
         this.b
            .button(
               var1,
               l5 + this.b.X(2.0F),
               k7,
               j6 - this.b.X(2.0F),
               l3,
               s,
               null,
               !ZSkins.busy && !flag6 ? 2 : 3,
               false,
               () -> this.setCape(this.selNone ? null : this.selCape)
            );
      }
   }

   private void drawChooseModel(GuiGraphicsExtractor var1, int var2, int var3) {
      ZSkinType.draw(this, var1, var2, var3);
   }

   private void importCape() {
      this.toast(L.t("Choose the cape PNG file…"));
      ZSkins.pickFile(var1 -> this.minecraft.execute(() -> {
         if (var1 == null) {
            this.toast(L.t("No file was chosen"));
         } else {
            String s = ZCapes.importFile(var1);
            if (s != null) {
               this.toast(s);
            } else {
               this.addCape = false;
               this.selCustom = ZCapes.lastImported;
               this.modelKey = null;
               this.toast(L.t("Cape imported"));
            }
         }
      }));
   }

   private void importSkin() {
      this.toast(L.t("Choose the skin PNG file…"));
      ZSkins.pickFile(var1 -> {
         if (var1 == null) {
            this.minecraft.execute(() -> this.toast(L.t("No file was chosen")));
         } else {
            String s = ZSkins.importFile(var1);
            this.minecraft.execute(() -> {
               if (s != null) {
                  this.toast(s);
               } else {
                  ZSkins.Skin zskins$skin = ZSkins.lastImported;
                  this.selected = zskins$skin == null ? ZSkins.library.size() - 1 : ZSkins.library.indexOf(zskins$skin);
                  if (this.selected >= 0) {
                     this.chooseFor = ZSkins.library.get(this.selected);
                     this.center = this.entries().indexOf(this.chooseFor);
                     this.centered = true;
                  }

                  this.modelKey = null;
               }
            });
         }
      });
   }

   private void apply(ZSkins.Skin s) {
        if (ZLock.ON) return;
        if (ZSkins.busy) return;
        ZSkins.texture(s);
        ZSkins.upload(s, err -> {
            if (err != null) { toast(err); return; }
            toast(L.t("Done! You're now wearing this skin"));
            if (tab != HOME) tab = HOME;
            ZFriends.resetSelfFace();
            selected = -1; centered = false;
            modelKey = null;
        });
    }

   private void setCape(ZSkins.Cape c) {
        if (ZSkins.busy) return;
        if (ZCapes.active != null) {
            ZCapes.setActive(null);
            if (c == null || c.active) { toast(c == null ? L.t("You took off the cape") : L.t("Now wearing ") + c.alias); selCape = null; selNone = false; modelKey = null; if (c == null && ZSkins.activeCape() == null) return; if (c != null) return; }
        }
        ZSkins.setCape(c, err -> { toast(err != null ? err : c == null ? L.t("You took off the cape") : L.t("Now wearing ") + c.alias); selCape = null; selNone = false; modelKey = null; });
    }

   private void drawInfo(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        g.fill(0, 0, width, height, 0xB0000000);
        int x0 = b.X(122), x1 = b.X(358), y0 = b.Y(70), hy = b.Y(92), y1 = b.Y(176);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), hy, 0xFF48494A);
        g.fill(x0 + b.X(1), hy, x1 - b.X(1), y1 - b.Y(1), 0xFF313233);
        ZText.draw(g, font, L.t("How Skins Work"), (x0 + x1) / 2f, (y0 + hy) / 2f + 0.5f, b.txt(), 0xFFFFFFFF, true, false);
        ZFriends.drawCross(g, b.X(346), (y0 + hy) / 2, b.Y(7));
        b.hit(b.X(337), y0, x1, hy, () -> info = false);
        int ty = hy + b.Y(6);
        for (String line : ZText.wrap(font, L.t("Your current skin is the one on your Minecraft Java account. Import PNG skins, choose the arm model (classic or slim) and press \"Use This Skin\": it changes on your account just like on minecraft.net and every player will see it."), x1 - x0 - b.X(14), b.txt())) {
            ZText.draw(g, font, line, x0 + b.X(7), ty + b.Y(5), b.txt(), 0xFFFFFFFF, false, false);
            ty += b.Y(10);
        }
    }

   private void drawConfirm(GuiGraphicsExtractor var1, int var2, int var3) {
      ZSkinType.drawConfirm(this, var1, var2, var3);
   }

   // ---------------- input ----------------

    /** Dragging PNG files from the Explorer onto the Dressing Room imports them too. */
    public void onFilesDrop(List<java.nio.file.Path> paths) {
        String err = null; int ok = 0;
        for (java.nio.file.Path pth : paths) {
            if (!pth.toString().toLowerCase().endsWith(".png")) continue;
            String e = ZSkins.importFile(pth.toFile());
            if (e == null) ok++; else err = e;
        }
        if (ok > 0) {
            tab = CLASSIC; full = false;
            chooseFor = ZSkins.lastImported != null ? ZSkins.lastImported : ZSkins.library.get(ZSkins.library.size() - 1);
            selected = ZSkins.library.indexOf(chooseFor);
            modelKey = null;
            toast(ok == 1 ? L.t("Skin imported") : ok + L.t(" skins imported"));
        } else toast(err != null ? err : L.t("Drag a skin PNG file here"));
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (b.click(e.x(), e.y())) return true;
        if (equipFor != null) { equipFor = null; return true; }
        if (drawer) { drawer = false; return true; }
        if (chooseFor != null) return true;
        if (info || confirmDelete) { info = false; confirmDelete = false; return true; }
        return super.mouseClicked(e, dbl);   // drag-rotate the 3D model
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(18)));
        return true;
    }

   @Override
   public boolean keyPressed(KeyEvent var1) {
      int i = var1.key();
      if (this.equipFor == null) {
         if (!this.drawer && this.chooseFor == null && !this.info && !this.confirmDelete) {
            if (this.tab == 0 && !this.full && i == ZKeys.LEFT) {
               this.center = Math.max(0, this.center - 1);
               this.centered = true;
               return true;
            } else if (this.tab == 0 && !this.full && i == ZKeys.RIGHT) {
               this.center = Math.min(this.count() - 1, this.center + 1);
               this.centered = true;
               return true;
            } else if (this.nav.key(i, this.b.boxes, this.b.actions)) {
               return true;
            } else if (i == ZKeys.ESC) {
               this.back();
               return true;
            } else {
               return true;
            }
         } else {
            if (i == ZKeys.ESC) {
               this.drawer = false;
               this.info = false;
               this.confirmDelete = false;
               this.chooseFor = null;
               this.modelKey = null;
            } else {
               this.nav.key(i, this.b.boxes, this.b.actions);
            }

            return true;
         }
      } else {
         if (i == ZKeys.ESC) {
            this.equipFor = null;
         } else if (i >= 49 && i <= 52) {
            ZEmotes.setSlot(i - 49, this.equipFor.id);
            String unused = L.t("Emote equipped in slot ") + (i - 48);
            this.toast(ZWheel.equipMsg(this.equipFor));
            this.equipFor = null;
         } else {
            this.nav.key(i, this.b.boxes, this.b.actions);
         }

         return true;
      }
   }

   static {
      int[] aint = new int[]{-1, 1, 2};
      float[] afloat = new float[]{160.7F, 349.0F, 393.6F};
   }
}
