package dev.bedrockui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

final class BedrockButtons {
   private BedrockButtons() {
   }

   private static void rect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int rgb, int a) {
      if (a > 0 && x2 > x1 && y2 > y1) {
         g.fill(x1, y1, x2, y2, Math.min(a, 255) << 24 | rgb);
      }
   }

   static void draw(GuiGraphicsExtractor g, Font font, AbstractWidget w, int mx, int my, float alpha) {
      int i = (int)(255.0F * Math.max(0.0F, Math.min(1.0F, alpha)));
      if (i > 4) {
         Component component = w.getMessage();
         int j = w.getX();
         int k = w.getY();
         int l = w.getWidth();
         int i1 = w.getHeight();
         boolean flag = w.active && mx >= j && mx < j + l && my >= k && my < k + i1;
         if (flag) {
            rect(g, j - 1, k - 1, j + l + 1, k + i1 + 1, 1973791, i);
            rect(g, j, k, j + l, k + i1, 16777215, i);
            rect(g, j + 2, k + 2, j + l - 2, k + i1 - 2, 3966247, i);
            rect(g, j + 2, k + 2, j + l - 2, k + 4, 6009662, i);
            rect(g, j + 2, k + i1 - 5, j + l - 2, k + i1 - 2, 2778140, i);
         } else {
            int j1 = w.active ? 13685204 : 9342608;
            int k1 = w.active ? 15592943 : 10790054;
            int l1 = w.active ? 9145488 : 7237232;
            rect(g, j - 1, k - 1, j + l + 1, k + i1 + 1, 1973791, i);
            rect(g, j, k, j + l, k + i1, j1, i);
            rect(g, j, k, j + l, k + 2, k1, i);
            rect(g, j, k + i1 - 3, j + l, k + i1, l1, i);
         }

         int i2 = flag ? 16777215 : (w.active ? 3815996 : 5263440);
         if (component != null) {
            int j2 = font.width(component);
            g.text(font, component, j + (l - j2) / 2, k + (i1 - 8) / 2, i << 24 | i2, false);
         }
      }
   }
}
