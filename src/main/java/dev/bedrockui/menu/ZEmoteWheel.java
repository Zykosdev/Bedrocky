package dev.bedrockui.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZEmoteWheel extends Screen {
   private final ZB b = new ZB();
   private final List<AbstractWidget> figs = new ArrayList<>();
   private final List<ZEmotes.Emote> figFor = new ArrayList<>();

   public ZEmoteWheel() { super(Component.literal(L.t("Emotes"))); }

   @Override public boolean isPauseScreen() { return false; }

   @Override
   protected void init() {
      this.figs.clear();
      this.figFor.clear();
      this.b.begin(this.width, this.height, this.font, -1, -1);
      Supplier supplier = ZEmotes.mannequinSkin();
      if (supplier != null) {
         for (int i = 0; i < 4; i++) {
            ZEmotes.Emote zemotes$emote = ZEmotes.slots[i] == null ? null : ZEmotes.byId(ZEmotes.slots[i]);
            if (zemotes$emote != null) {
               AbstractWidget abstractwidget = ZSkin.create(this.minecraft, this.b.X(37.0F), this.b.Y(39.0F), supplier);
               if (abstractwidget == null) {
                  return;
               }

               abstractwidget.setX(this.b.X(ZWheel.WHEEL[i][0] + 4.0F));
               abstractwidget.setY(this.b.Y(ZWheel.WHEEL[i][1] + 3.0F));
               this.addRenderableWidget(abstractwidget);
               this.figs.add(abstractwidget);
               this.figFor.add(zemotes$emote);
            }
         }
      }
   }

   @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {}

   private int hover() {
      for (int i = 0; i < 4; i++) {
         float[] afloat = ZWheel.WHEEL[i];
         if (this.b.over(this.b.X(afloat[0]), this.b.Y(afloat[1]), this.b.X(afloat[0] + 45.0F), this.b.Y(afloat[1] + 45.0F))) {
            return i;
         }
      }

      return -1;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.b.begin(this.width, this.height, this.font, var2, var3);
      this.b.noBar = true;
      var1.fill(0, 0, this.width, this.height, 0);
      ZWardrobe.crossUnder(var1, this.b, this.hover());

      for (int i = 0; i < this.figs.size(); i++) {
         ZEmotes.applyToWidget(this.figs.get(i), ZPoses.thumb(this.figFor.get(i)));
      }

      super.extractRenderState(var1, var2, var3, var4);
      this.b.begin(this.width, this.height, this.font, var2, var3);
      this.b.noBar = true;
      ZWardrobe.crossOver(var1, this.b, this.font);
      int j = this.hover();
      String s = j >= 0 && ZEmotes.slots[j] != null && ZEmotes.byId(ZEmotes.slots[j]) != null ? ZEmotes.byId(ZEmotes.slots[j]).name() : L.t("Choose an Emote");
      ZWheel.label(var1, this.font, s, this.width / 2.0F, this.b.Y(255.0F), this.b.big(), -1, true, false);
   }

   private void pick(int i) {
        ZEmotes.Emote e = ZEmotes.slots[i] == null ? null : ZEmotes.byId(ZEmotes.slots[i]);
        minecraft.gui.setScreen(null);
        if (e != null) { ZSound.click(); ZEmotes.playSelf(e); }
    }

   @Override
   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (ZWheel.clicked(this, var1)) {
         return true;
      } else {
         int i = this.hover();
         if (i >= 0) {
            this.pick(i);
         } else {
            this.minecraft.gui.setScreen(null);
         }

         return true;
      }
   }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k >= 49 && k <= 52) { pick(k - 49); return true; }
        if (k == ZKeys.ESC || k == 66) { minecraft.gui.setScreen(null); return true; }
        return super.keyPressed(e);
    }

   @Override
   public void removed() {
      super.removed();
      ZWheel.closed();
   }
}
