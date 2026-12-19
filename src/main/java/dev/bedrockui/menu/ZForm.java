package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public abstract class ZForm extends Screen {
   protected int tab;
   protected float scroll;
   protected float leftScroll;
   protected int leftContentH;
   private int dragBar;
   private float dragGrab;
   protected String filter = "";
   protected int shownCount;
   private int contentH;
   private final List<int[]> hitBoxes = new ArrayList<>();
   private final List<Runnable> hitActions = new ArrayList<>();
   private final List<ZForm.Field> hitFields = new ArrayList<>();
   private ZForm.Field pendingField;
   protected ZForm.Field focused;
   private DoubleConsumer dragSlider;
   private int dragX0;
   private int dragW;
   protected volatile String status;
   protected volatile long statusUntil;
   protected int W;
   protected int H;
   protected int topH;
   protected int leftW;
   protected int pad;
   protected int rightX;
   protected int cx0;
   protected int cx1;
   protected int sp;
   protected int sepH;
   protected float ts;
   protected float lh;
   protected int mx;
   protected int my;

   protected static String norm(String s) {
        return java.text.Normalizer.normalize(s == null ? "" : s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(java.util.Locale.ROOT);
    }

   protected boolean shown(String... texts) {
        if (filter == null || filter.isBlank()) return true;
        String f = norm(filter.trim());
        for (String t : texts) if (t != null && norm(t).contains(f)) { shownCount++; return true; }
        return false;
    }

   /** Left edge of the left column's scrollbar (content must end before it). */
    protected int leftScrollbarX() { int bw = Math.max(4, Math.round(W * 0.008f)); return leftW - bw; }

   /** Show "Social (N)" at the right of the top bar. */
    protected boolean social() { return false; }

   protected ZForm(String title) { super(Component.literal(title)); }

   @Override
   public boolean isPauseScreen() {
      return true;
   }

   protected abstract String title();

   protected abstract void left(GuiGraphicsExtractor g);

   protected abstract int content(GuiGraphicsExtractor g, int y);

   protected abstract void back();

   @Override
    protected void init() {
        W = width; H = height;
        topH = Math.round(H * 0.083f);
        leftW = Math.round(W * 0.328f);
        pad = Math.round(W * 0.021f);
        rightX = leftW + Math.max(3, Math.round(W * 0.006f));
        cx0 = rightX + Math.round(W * 0.025f);
        cx1 = W - Math.round(W * 0.025f);
        sp = Math.round(H * 0.03f);
        sepH = Math.max(2, Math.round(H / 270f));
        ts = ZText.crisp(Math.max(0.75f, H / 330f));
        lh = 9 * ts;
    }

   // ---------- drawing helpers ----------

    protected void hit(int x0, int y0, int x1, int y1, Runnable r) {
        if (y1 <= topH + 3) return;
        hitBoxes.add(new int[] { x0, Math.max(y0, topH + 3), x1, y1 });
        hitActions.add(r);
        hitFields.add(pendingField);
        pendingField = null;
    }

   protected boolean over(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1 && my > topH + 3; }

   protected net.minecraft.client.gui.Font font() { return minecraft.font; }

   protected void text(GuiGraphicsExtractor g, String s, float x, float cy, float sc, int col, boolean center) {
        ZText.draw(g, font(), s, x, cy, sc, col, center, false);
    }

   protected void bold(GuiGraphicsExtractor g, String s, float x, float cy, float sc, int col, boolean center) {
        ZText.draw(g, font(), s, x, cy, sc, col, center, true);
    }

   protected void fit(GuiGraphicsExtractor g, String s, float x, float cy, float maxW, float sc, int col, boolean center) {
        ZText.fit(g, font(), s, x, cy, maxW, sc, col, center, false);
    }

   protected List<String> wrap(String s, float maxW, float sc) { return ZText.wrap(font(), s, maxW, ZText.crisp(sc)); }

   protected void button(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, int var7, Runnable var8) {
      PressFx.begin(var1, var2, var3, var4, var5, this.over(var2, var3, var2 + var4, var3 + var5));
      boolean flag = var8 != null && this.over(var2, var3, var2 + var4, var3 + var5);
      int i;
      int j;
      int k;
      int l;
      switch (var7) {
         case 1:
            i = flag ? -11887565 : -12810969;
            j = -14856941;
            k = -9649335;
            l = -1;
            break;
         case 2:
            i = flag ? -2078648 : -3130822;
            j = -8774628;
            k = -1544080;
            l = -1;
            break;
         case 3:
            i = -5131595;
            j = -7631987;
            k = -3749943;
            l = -9539728;
            break;
         case 4:
            i = -5131595;
            j = -5131595;
            k = -5131595;
            l = -9539728;
            break;
         case 5:
            i = flag ? -10724001 : -12039862;
            j = -13553101;
            k = -9605520;
            l = -1;
            break;
         case 6:
            i = -13553101;
            j = -13553101;
            k = -13553101;
            l = -1;
            break;
         case 7:
            i = -12810969;
            j = -12810969;
            k = -12810969;
            l = -1;
            break;
         case 8:
            i = flag ? -8298260 : -9353504;
            j = -12179302;
            k = -6520588;
            l = -1;
            break;
         default:
            i = flag ? -5131595 : -3092012;
            j = -10132379;
            k = -526345;
            l = -13948117;
      }

      int i1 = Math.max(1, Math.round(ZText.bevelUnits(var5)));
      boolean flag1 = var7 == 4 || var7 == 6 || var7 == 7;
      int j1 = flag1 ? var3 + i1 : var3;
      ZText.outline(var1, var2, var3, var2 + var4, var3 + var5, -14803425);
      if (flag1) {
         KxFx.fill(var1, var2, var3, var2 + var4, var3 + i1, -14803425);
      }

      KxFx.fill(var1, var2, j1, var2 + var4, var3 + var5, i);
      if (flag1) {
         TogHover.formBevel(var1, var2, j1, var2 + var4, var3 + var5, i, i);
      } else {
         TogHover.formBevel(var1, var2, j1, var2 + var4, var3 + var5, k, j);
      }

      float f = j1 + (var3 + var5 - (flag1 ? 0 : i1) - j1) / 2.0F;
      if (!var6.isEmpty()) {
         ZText.boxLabel(var1, this.font(), var6, var2 + var4 / 2.0F, f, var4 - Math.max(8.0F, var4 * 0.06F), var5 - i1 - 2, this.ts, l);
      }

      if (flag1) {
         int k1 = Math.round(Math.min(var4 * 0.25F, this.font().width(var6) * this.ts * 0.45F + 6.0F));
         KxFx.fill(var1, var2 + var4 / 2 - k1 / 2, var3 + var5 - i1 - 2, var2 + var4 / 2 + k1 / 2, var3 + var5 - 2, var7 == 4 ? -9539728 : -1);
      }

      if (var8 != null) {
         this.hit(var2, var3, var2 + var4, var3 + var5, var8);
      }

      PressFx.end(var1);
   }

   protected void toggle(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, boolean var6, boolean var7, boolean var8) {
      if (TogHover.formToggle(var1, var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var5 + 1, var6, var7, var8)) {
         int[] aint = ZToggle.knob(var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var5 + 1, var6);
         int[] aint1 = var7 ? new int[]{-9539728, -7631987, -5131595} : new int[]{-10987430, -7631987, -1644309};
         float f = Math.min(aint[2] - aint[0], aint[3] - aint[1]) * 0.8F;
         ZModIcons.drawIcon(var1, ZPlay.HEART, aint1, (aint[0] + aint[2]) / 2.0F - f / 2.0F, (aint[1] + aint[3]) / 2.0F - f / 2.0F, f);
      }
   }

   protected void sep(GuiGraphicsExtractor var1, int var2) {
      KxFx.fill(var1, this.rightX, var2, this.W, var2 + this.sepH, -13421515);
   }

   protected int label(GuiGraphicsExtractor g, String s, int y, int col) { return label(g, s, y, col, cx1 - cx0); }

   protected int label(GuiGraphicsExtractor g, String s, int y, int col, float maxW) {
        List<String> lines = wrap(s, maxW, ts);
        for (int i = 0; i < lines.size(); i++) {
            text(g, lines.get(i), cx0, y + lh / 2f, ts, col, false);
            if (i < lines.size() - 1) y += Math.round(lh * 1.3f);
        }
        return y + Math.round(lh);
    }

   protected int heading(GuiGraphicsExtractor g, String s, int y) { ZText.fit(g, font(), s.toUpperCase(java.util.Locale.ROOT), cx0, y + lh / 2f, cx1 - cx0, ts, 0xFFFFFFFF, false, true); return y + Math.round(lh); }

   protected int desc(GuiGraphicsExtractor g, String s, int y, float maxW) {
        for (String l : wrap(s, maxW, ts)) { text(g, l, cx0, y + lh / 2f, ts, 0xFFB0B0B0, false); y += Math.round(lh * 1.45f); }
        return y;
    }

   protected int banner(GuiGraphicsExtractor var1, String var2, int var3) {
      List<String> list = this.wrap(var2, (this.cx1 - this.cx0) * 0.92F, this.ts);
      int i = Math.round(list.size() * this.lh * 1.45F + this.sp * 1.2F);
      KxFx.fill(var1, this.cx0, var3, this.cx1, var3 + i, -13734939);
      float f = var3 + (i - list.size() * this.lh * 1.45F) / 2.0F + this.lh * 0.7F;

      for (String s : list) {
         this.text(var1, s, (this.cx0 + this.cx1) / 2.0F, f, this.ts, -1, true);
         f += this.lh * 1.45F;
      }

      return var3 + i;
   }

   protected int segments(GuiGraphicsExtractor var1, int var2, String[] var3, int var4, boolean var5, IntConsumer var6) {
      if (var5) {
         return TogHover.segDisabled(this, var1, var2, var3, var4, true, var6);
      } else {
         float f = this.H / 270.0F;
         int i = Math.max(1, Math.round(f));
         int j = var3.length;
         int k = var2 - i;
         int l = k + Math.round(30.0F * f);
         int i1 = this.cx1 - this.cx0 - i * (j - 1);

         for (int j1 = 0; j1 < 2; j1++) {
            for (int k1 = 0; k1 < j; k1++) {
               boolean flag = k1 == var4;
               if (flag == (j1 == 0)) {
                  int l1 = this.cx0 + k1 * (i1 / j + i);
                  int i2 = k1 == j - 1 ? this.cx1 : l1 + i1 / j;
                  if (flag) {
                     int j2 = k + 2 * i;
                     TogHover.nofill(var1, l1 - i, j2, i2 + i, l, -14803425);
                     TogHover.segGreen(var1, l1, j2 + i, i2, l - i, -11562692);
                     TogHover.nofill(var1, l1, j2 + i, i2 - i, l - 2 * i, -10248878);
                     TogHover.nofill(var1, l1 + i, j2 + 2 * i, i2 - i, l - 2 * i, -12810969);
                     int k2 = j2 + 2 * i + (l - 2 * i - (j2 + 2 * i)) / 2;
                     ZText.boxLabel(var1, this.font(), var3[k1], (l1 + i2) / 2.0F, k2, i2 - l1 - 8 * i, l - j2 - 4 * i, this.ts, -1);
                     int l2 = Math.round(24.0F * f);
                     int i3 = (l1 + i2) / 2 - l2 / 2;
                     TogHover.segUnder(var1, i3, l - 2 * i, i3 + l2, l - i, -1);
                  } else {
                     boolean flag1 = this.over(l1, k, i2, l);
                     TogHover.nofill(var1, l1 - i, k, i2 + i, l, -14803425);
                     TogHover.nofill(var1, l1, k + i, i2, l - i, -10987430);
                     TogHover.segLight(var1, l1, k + i, i2, l - 3 * i, flag1 ? -3749942 : -1842203);
                     TogHover.nofill(var1, l1, k + i, i2 - i, l - 4 * i, flag1 ? -3092012 : -1249810);
                     TogHover.nofill(var1, l1 + i, k + 2 * i, i2 - i, l - 4 * i, flag1 ? -5131595 : -3092012);
                     int j3 = k + 2 * i + (l - 4 * i - (k + 2 * i)) / 2;
                     ZText.boxLabel(var1, this.font(), var3[k1], (l1 + i2) / 2.0F, j3, i2 - l1 - 8 * i, l - k - 6 * i, this.ts, -14803425);
                     int k3 = k1;
                     this.hit(l1, k, i2, l, () -> var6.accept(k3));
                  }
               }
            }
         }

         return l - i;
      }
   }

   protected int segmentsOld(GuiGraphicsExtractor g, int y, String[] labels, int selected, boolean disabled, IntConsumer pick) {
        int n = labels.length, gap = 2, sw = (cx1 - cx0 - gap * (n - 1)) / n, h = Math.round(H * 0.1f);
        for (int i = 0; i < n; i++) {
            int x = cx0 + i * (sw + gap), ww = i == n - 1 ? cx1 - x : sw;
            final int k = i;
            int style = disabled ? (i == selected ? 4 : 3) : (i == selected ? 7 : 0);
            button(g, x, y, ww, h, labels[i], style, disabled || i == selected ? null : () -> pick.accept(k));
        }
        return y + h;
    }

   protected void field(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, ZForm.Field var6, boolean var7, String var8) {
      boolean flag = this.focused == var6;
      TogHover.fieldBorder(var1, var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var5 + 1, flag ? -1 : -14803426);
      TogHover.fieldBody(var1, var2, var3, var2 + var4, var3 + var5, var7 ? -5131595 : -13553101);
      String s = var6.secret ? "*".repeat(var6.value.codePointCount(0, var6.value.length())) : var6.value;
      boolean flag1 = s.isEmpty() && !flag;
      String s1 = flag1 ? var8 : s + (flag && System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "");

      while (this.font().width(s1) * ZText.crisp(this.ts) > var4 - this.W * 0.03F && s1.length() > 1) {
         s1 = flag1 ? ZText.ellipsize(this.font(), s1, (var4 - this.W * 0.03F) / ZText.crisp(this.ts)) : s1.substring(1);
      }

      ZSel.markText(var1, this, flag, this.font(), s1, s, var2 + this.W * 0.014F, var3 + var5 / 2.0F, this.ts);
      this.text(var1, s1, var2 + this.W * 0.014F, var3 + var5 / 2.0F, this.ts, var7 ? -9539728 : (flag1 ? -7631987 : -1), false);
      if (!var7) {
         this.pendingField = var6;
         this.hit(var2, var3, var2 + var4, var3 + var5, () -> this.focus(var6));
         this.pendingField = null;
      }
   }

   protected void slider(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, double var6, DoubleConsumer var8) {
      int i = TogHover.slider(this, var1, var2, var3, var4, var5, var6, var8);
      int j = var2 + i / 2;
      int k = var4 - i;
      this.hit(var2, var3, var2 + var4, var3 + var5, () -> {
         this.dragSlider = var8;
         this.dragX0 = j;
         this.dragW = k;
         var8.accept(Math.max(0.0, Math.min(1.0, (double)(this.mx - j) / k)));
      });
   }

   /** A titled row with a description on the left and a switch on the right. */
    protected int toggleRow(GuiGraphicsExtractor g, int y, String title, String description, boolean on, boolean disabled, Runnable flip) {
        if (!shown(title, description)) return y;
        int th = Math.round(H * 0.052f), tw = Math.round((th + 2) * 30f / 16f) - 2;   // the switch keeps its 30 x 16 shape (ZToggle)
        y += sp;
        int top = y;
        y = label(g, title, y, disabled ? 0xFFB0B0B0 : 0xFFFFFFFF, cx1 - cx0 - tw - W * 0.04f);
        y += Math.round(lh * 0.45f);
        y = desc(g, description, y, cx1 - cx0 - tw - W * 0.04f);
        int ty = top + (y - top) / 2 - th / 2;
        toggle(g, cx1 - tw, ty, tw, th, on, disabled, false);
        if (!disabled && flip != null) hit(cx1 - tw, ty, cx1, ty + th, flip);
        y += Math.round(sp * 0.4f);
        sep(g, y);
        return y + sepH;
    }

   protected void say(String s) { status = s; statusUntil = System.currentTimeMillis() + 4000; }

   protected void focus(Field f) {
        if (focused != null && focused != f) commit();
        focused = f;
        textInput(true);
    }

   /** Minecraft 26.x only sends typed characters while a text input is registered as focused. */
    protected void textInput(boolean on) {
        try {
            for (Method m : minecraft.getClass().getMethods())
                if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2) { m.invoke(minecraft, this, on); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Form] text input " + t); }
    }

   protected void commit() {
        Field f = focused;
        focused = null;
        if (f != null) textInput(false);
        if (f != null && f.commit != null) try { f.commit.accept(f.value); } catch (Throwable t) { System.out.println("[Orevista/Form] " + t); }
    }

   protected void category(GuiGraphicsExtractor g, int y, int h, String name, String[] icon, int[] pal, boolean sel, Runnable r) {
        category(g, y, h, name, null, icon, pal, sel, r);
    }

   protected void category(GuiGraphicsExtractor var1, int var2, int var3, String var4, String var5, String[] var6, int[] var7, boolean var8, Runnable var9) {
      var5 = ZModIcons.orAsset(var5, var6);
      boolean flag = !var8 && this.over(0, var2, this.leftW, var2 + var3);
      if (var8 || flag) {
         KxFx.fill(var1, 0, var2, this.leftW, var2 + var3, var8 ? -12039862 : -12829378);
         if (var8) {
            KxFx.fill(var1, 0, var2, this.leftW, var2 + 2, -10855588);
            KxFx.fill(var1, 0, var2 + var3 - 2, this.leftW, var2 + var3, -10855588);
         }
      }

      float f = var3 * 0.5F;
      ZFriends.Tex zfriends$tex = var5 == null ? null : ZFriends.assetExact(var5);
      double d0 = ZText.guiScale();
      int i = zfriends$tex != null ? zfriends$tex.w() : 24;
      float f1 = (float)(Math.max(1L, Math.round(f * d0 / i)) * i / d0);
      float f2 = this.W * 0.019F;
      float f3 = (float)(Math.round((var2 + var3 / 2.0F - f1 / 2.0F) * d0) / d0);
      if (zfriends$tex != null) {
         var1.pose().pushMatrix();
         var1.pose().translate(f2, f3);
         var1.pose().scale(f1 / i, f1 / i);
         ZPlay.drawTexture(var1, zfriends$tex.id(), 0, 0, i, i);
         var1.pose().popMatrix();
      } else {
         KxFx.fill(var1, Math.round(f2), Math.round(f3), Math.round(f2 + f1), Math.round(f3 + f1), -14803426);
         float f4 = f1 / 12.0F;
         ZModIcons.drawIcon(var1, var6, var7, f2 + f4, f3 + f4, f1 - 2.0F * f4);
      }

      this.fit(
         var1,
         var4,
         this.W * 0.019F + f1 + this.W * 0.012F,
         var2 + var3 / 2.0F,
         this.leftW - (this.W * 0.019F + f1 + this.W * 0.012F) - this.W * 0.012F,
         this.ts,
         -1,
         false
      );
      this.hit(0, var2, this.leftW, var2 + var3, var9);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.mx = var2;
      this.my = var3;
      this.clearHits();
      KxFx.fill(var1, this.rightX, this.topH, this.W, this.H, -12039862);
      int i = this.topH + 3;
      int j = Math.round(i - this.scroll);
      int k = this.content(var1, j);
      this.contentH = k - j;
      int l = this.H - i;
      if (this.contentH > l) {
         int i1 = Math.max(20, l * l / this.contentH);
         int j1 = i + Math.round((l - i1) * (this.scroll / (this.contentH - l)));
         int k1 = Math.max(4, Math.round(this.W * 0.006F));
         KxFx.fill(var1, this.W - k1 - 2, i, this.W - 1, this.H, -12829378);
         KxFx.fill(
            var1,
            this.W - k1 - 1,
            j1,
            this.W - 2,
            j1 + i1,
            this.dragBar != 1 && (this.mx < this.W - k1 - 4 || this.my < j1 || this.my >= j1 + i1) ? -1644309 : -1
         );
      }

      KxFx.fill(var1, 0, this.topH, this.leftW, this.H, -13553101);
      KxFx.fill(var1, this.leftW, this.topH, this.rightX, this.H, -14803426);
      float f4 = Math.max(0, this.leftContentH - l);
      this.leftScroll = Math.max(0.0F, Math.min(f4, this.leftScroll));
      this.left(var1);
      if (this.leftContentH > l) {
         int k2 = Math.max(4, Math.round(this.W * 0.008F));
         int i3 = this.leftW - k2;
         int l1 = Math.max(20, l * l / this.leftContentH);
         int i2 = i + Math.round((l - l1) * (this.leftScroll / Math.max(1.0F, f4)));
         KxFx.fill(var1, i3 - 1, i2 - 1, i3 + k2, i2 + l1 + 1, -14803426);
         KxFx.fill(var1, i3, i2, i3 + k2, i2 + l1, -1);
      }

      KxFx.fill(var1, 0, 0, this.W, this.topH, -1644309);
      KxFx.fill(var1, 0, this.topH, this.W, this.topH + 3, -5131595);
      int l2 = Math.round(this.W * 0.042F);
      if (this.my <= this.topH && this.mx < l2 && this.my >= 0) {
         KxFx.fill(var1, 0, 0, l2, this.topH, -3092012);
      }

      ZModIcons.drawIcon(var1, ZPlay.IC_BACK, ZPlay.IC_BACK_P, l2 / 2.0F - this.topH * 0.25F, this.topH * 0.25F, this.topH * 0.5F);
      this.hitBoxes.add(new int[]{0, 0, l2, this.topH});
      this.hitActions.add(this::back);
      this.hitFields.add(null);
      if (!ZTen.draw(var1, this.title(), this.W / 2.0F, this.topH / 2.0F, 7 * this.H / 270.0F, -14803425)) {
         ZText.fit(var1, this.font(), this.title(), this.W / 2.0F, this.topH / 2.0F, this.W * 0.6F, this.ts * 1.25F, -13948117, true, true);
      }

      if (this.social()) {
         int j3 = Math.round(this.W * 0.841F);
         KxFx.fill(var1, j3, 0, j3 + 2, this.topH, -5131595);
         boolean flag = this.my >= 0 && this.my <= this.topH && this.mx > j3;
         if (flag) {
            KxFx.fill(var1, j3 + 2, 0, this.W, this.topH, -3092012);
         }

         float f6 = this.topH * 0.42F;
         String s = L.t("Social (") + XboxLive.onlineCount() + ")";
         float f = this.font().width(s) * ZText.crisp(this.ts);
         float f1 = f6 + this.W * 0.006F + f;
         float f2 = j3 + 2 + (this.W - j3 - 2 - f1) / 2.0F;
         ZModIcons.drawIcon(var1, ZPlay.IC_SOCIAL, ZPlay.IC_SOCIAL_P, f2, this.topH / 2.0F - f6 / 2.0F, f6);
         this.text(var1, s, f2 + f6 + this.W * 0.006F, this.topH / 2.0F, this.ts, -13948117, false);
         this.hitBoxes.add(new int[]{j3, 0, this.W, this.topH});
         this.hitActions.add(ZFriends::open);
         this.hitFields.add(null);
      }

      String s1 = this.status;
      if (s1 != null && System.currentTimeMillis() < this.statusUntil) {
         float f5 = this.W - this.rightX - 48;
         List<String> list = ZText.wrap(this.font(), s1, f5, this.ts);
         float f7 = 0.0F;

         for (String s2 : list) {
            f7 = Math.max(f7, this.font().width(s2) * this.ts);
         }

         float f8 = f7 + 24.0F;
         float f9 = this.lh * list.size() + 16.0F;
         float f10 = this.rightX + (this.W - this.rightX - f8) / 2.0F;
         float f3 = this.H - f9 - 12.0F;
         KxFx.fill(var1, Math.round(f10), Math.round(f3), Math.round(f10 + f8), Math.round(f3 + f9), -300016098);

         for (int j2 = 0; j2 < list.size(); j2++) {
            this.text(var1, (String)list.get(j2), f10 + 12.0F, f3 + 8.0F + this.lh * (j2 + 0.5F), this.ts, -1, false);
         }
      }

      this.overlay(var1);
   }

   /** Extra layer on top (dialogs). */
    protected void overlay(GuiGraphicsExtractor g) {}

   /** A click catcher over the whole screen (under the hits added after it): for dialogs. */
    protected void hitAll(Runnable r) { hitBoxes.add(new int[] { 0, 0, W, H }); hitActions.add(r); hitFields.add(null); }

   protected void clearHits() { hitBoxes.clear(); hitActions.clear(); hitFields.clear(); }

   // ---------- input ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();   // a click lets go of a Ctrl+A selection
        double x = e.x(), y = e.y();
        // grab a scrollbar with the mouse (not only the wheel)
        int top = topH + 3, viewH = H - top;
        if (y > top && contentH > viewH && x >= W - Math.max(4, Math.round(W * 0.006f)) - 6) {
            int bh = Math.max(20, viewH * viewH / contentH), by = top + Math.round((viewH - bh) * (scroll / (contentH - viewH)));
            dragBar = 1; dragGrab = (y >= by && y < by + bh) ? (float) (y - by) : bh / 2f;
            mouseDragged(e, 0, 0);
            return true;
        }
        int lbw = Math.max(4, Math.round(W * 0.008f)), lbx = leftW - lbw;
        if (y > top && leftContentH > viewH && x >= lbx - 4 && x < leftW) {
            int bh = Math.max(20, viewH * viewH / leftContentH), by = top + Math.round((viewH - bh) * (leftScroll / Math.max(1f, leftContentH - viewH)));
            dragBar = 2; dragGrab = (y >= by && y < by + bh) ? (float) (y - by) : bh / 2f;
            mouseDragged(e, 0, 0);
            return true;
        }
        for (int i = hitBoxes.size() - 1; i >= 0; i--) {
            int[] b = hitBoxes.get(i);
            if (x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) {
                Field hf = hitFields.get(i);
                if (focused != null && hf != focused) commit();
                hitActions.get(i).run();
                if (hf == null) playClick();
                return true;
            }
        }
        if (focused != null) commit();
        return true;
    }

   @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragSlider != null) { dragSlider.accept(Math.max(0, Math.min(1, (e.x() - dragX0) / (double) Math.max(1, dragW)))); return true; }
        if (dragBar != 0) {
            int top = topH + 3, viewH = H - top;
            int ch = dragBar == 1 ? contentH : leftContentH;
            int bh = Math.max(20, viewH * viewH / Math.max(1, ch));
            float f = (float) ((e.y() - dragGrab - top) / Math.max(1, viewH - bh));
            float v = Math.max(0, Math.min(1, f)) * Math.max(0, ch - viewH);
            if (dragBar == 1) scroll = v; else leftScroll = v;
            return true;
        }
        return true;
    }

   @Override
    public boolean mouseReleased(MouseButtonEvent e) { dragSlider = null; dragBar = 0; return true; }

   protected void playClick() {
        ZSound.click();
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (x < rightX) {
            int viewH = H - topH - 3;
            leftScroll = Math.max(0, Math.min(Math.max(0, leftContentH - viewH), leftScroll - (float) v * H * 0.08f));
            return true;
        }
        int viewH = H - topH - 3;
        float max = Math.max(0, contentH - viewH);
        scroll = Math.max(0, Math.min(max, scroll - (float) v * H * 0.08f));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        Field f = focused;
        if (f != null) {
            if (ZSel.key(e, this, () -> f.value, v -> f.value = v)) return true;
            if (k == ZKeys.ESC || ZKeys.enter(k) || k == ZKeys.TAB) { commit(); return true; }
            if (k == ZKeys.BACKSPACE) { if (!f.value.isEmpty()) f.value = f.value.substring(0, f.value.offsetByCodePoints(f.value.length(), -1)); return true; }
            if (k == ZKeys.V && e.hasControlDown()) {
                try {
                    Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
                    String clip = String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replaceAll("[\\r\\n\\t]", "");
                    for (int i = 0; i < clip.length(); i++) type(f, clip.charAt(i));
                } catch (Throwable ignored) {}
                return true;
            }
            return true;
        }
        if (k == ZKeys.ESC) { back(); return true; }
        return super.keyPressed(e);
    }

   private static void type(Field f, int cp) {
        if (cp < 32 || cp == 127) return;
        if (f.digits && !(Character.isDigit(cp) || (cp == '-' && f.value.isEmpty()))) return;
        if (f.value.length() >= f.max) return;
        f.value = f.value + new String(Character.toChars(cp));
    }

   @Override
    public boolean charTyped(CharacterEvent e) {
        Field f = focused;
        if (f == null) return false;
        int cp;
        try { cp = e.codepoint(); } catch (Throwable t) { return true; }
        if (cp >= 32 && cp != 127) ZSel.typed(this, v -> f.value = v);
        type(f, cp);
        return true;
    }

   @Override
    public void onClose() { back(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (!NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }
   }

   public static final class Field {
      public String value;
      public final int max;
      public final boolean digits;
      public final Consumer<String> commit;
      public boolean secret;

      public Field(String v, int max, boolean digits, Consumer<String> commit) { value = v == null ? "" : v; this.max = max; this.digits = digits; this.commit = commit; }
   }
}
