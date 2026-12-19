package dev.bedrockui;

import dev.bedrockui.menu.L;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class BedrockLoading {
   private static final LogoRenderer LOGO = new LogoRenderer(false);
   private static final String[] TIPS = new String[]{
      "Place a bed and sleep to skip the night.",
      "Sprinting makes you hungrier, so carry food.",
      "A crafting table unlocks many more recipes.",
      "Torches keep monsters from spawning around them.",
      "A water bucket can break a long fall.",
      "Hold Shift while walking to avoid falling off edges.",
      "Pickaxes mine stone, axes chop wood and shovels dig dirt faster.",
      "Furnaces smelt ores and cook food.",
      "Eating refills your hunger bar and helps you heal.",
      "Wolves are tamed with bones.",
      "Sleeping in a bed sets your respawn point.",
      "Diamonds are usually found deep underground.",
      "You can trade with villagers using emeralds.",
      "Chests keep your items while you explore."
   };
   private static final long TIP_MS = 6500L;
   private static final Random RANDOM = new Random();
   private static int tipIndex = -1;
   private static long tipTime;
   private static long appearStart;
   private static long lastRender;
   private static float shown;

   private BedrockLoading() {
   }

   private static void text(GuiGraphicsExtractor g, Minecraft mc, Component c, int x, int y, int rgb, int alpha) {
      if (alpha >= 8) {
         g.centeredText(mc.font, c, x, y, Math.min(alpha, 255) << 24 | rgb);
      }
   }

   private static void rect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int rgb, int alpha) {
      if (alpha > 0 && x2 > x1 && y2 > y1) {
         g.fill(x1, y1, x2, y2, Math.min(alpha, 255) << 24 | rgb);
      }
   }

   public static void render(GuiGraphicsExtractor g, Screen self, int mx, int my, float partial, Component title, Component subtitle, int progress) {
      render(g, self, mx, my, partial, title, subtitle, progress, false);
   }

   public static void render(
      GuiGraphicsExtractor g, Screen self, int mx, int my, float partial, Component title, Component subtitle, int progress, boolean overlayOnly
   ) {
      Minecraft minecraft = Minecraft.getInstance();
      long i = System.currentTimeMillis();
      if (i - lastRender > 400L) {
         appearStart = i;
         shown = Math.max(0, progress);
         tipIndex = -1;
      }

      float f = Math.min(0.1F, (float)(i - lastRender) / 1000.0F);
      lastRender = i;
      float f1 = (float)(i - appearStart) / 1000.0F;
      if (!overlayOnly) {
         SafeBackground.extractBackground(self, g, mx, my, partial);
      }

      int j = minecraft.getWindow().getGuiScaledWidth();
      int k = minecraft.getWindow().getGuiScaledHeight();
      float f2 = Math.min(1.0F, f1 / 0.45F);
      int l = (int)(255.0F * (1.0F - (1.0F - f2) * (1.0F - f2)));
      int i1 = Math.round((float)Math.sin(f1 * 1.6) * 2.5F);
      LOGO.extractRenderState(g, j, f2, Math.max(8, k / 2 - 90) + i1);
      int j1 = k / 2 - 6;
      if (title != null) {
         text(g, minecraft, title, j / 2, j1, 16777215, l);
      }

      if (progress >= 0) {
         shown = shown + (progress - shown) * (1.0F - (float)Math.exp(-f * 7.0F));
      }

      int k1 = Math.min(220, j - 40);
      int l1 = (j - k1) / 2;
      int i2 = j1 + 14;
      int j2 = 8;
      rect(g, l1 - 1, i2 - 1, l1 + k1 + 1, i2 + j2 + 1, 0, l);
      rect(g, l1, i2, l1 + k1, i2 + j2, 3947580, l);
      if (progress >= 0) {
         int k2 = Math.round(k1 * Math.min(100.0F, shown) / 100.0F);
         rect(g, l1, i2, l1 + k2, i2 + j2, 4175935, l);
         rect(g, l1, i2 + j2 - 2, l1 + k2, i2 + j2, 2787882, l);
         float f3 = 0.65F + 0.35F * (float)Math.sin(f1 * 5.0F);
         rect(g, l1, i2, l1 + k2, i2 + 2, 8118395, (int)(l * f3));
         if (k2 > 6) {
            int l2 = 14;
            int i3 = l1 + (int)(f1 * 0.7F % 1.0F * (k2 + l2)) - l2;
            int j3 = Math.max(l1, i3);
            int k3 = Math.min(l1 + k2, i3 + l2);
            rect(g, j3, i2, k3, i2 + j2, 16777215, (int)(l * 0.28F));
         }
      } else {
         int l3 = k1 / 4;
         float f4 = (float)((i - appearStart) % 1500L) / 1500.0F;
         int k4 = (int)(f4 * (k1 + l3)) - l3;
         int l4 = Math.max(0, k4);
         int j5 = Math.min(k1, k4 + l3);
         rect(g, l1 + l4, i2, l1 + j5, i2 + j2, 4175935, l);
         rect(g, l1 + l4, i2, l1 + j5, i2 + 2, 8118395, l);
      }

      Component component = (Component)(progress >= 0 ? Component.literal(Math.round(shown) + "%") : subtitle);
      if (component != null) {
         text(g, minecraft, component, j / 2, i2 + j2 + 6, 13158600, l);
      }

      for (int i4 = 0; i4 < 3 && !overlayOnly; i4++) {
         float f5 = Math.abs((float)Math.sin(f1 * 4.2F - i4 * 0.55F));
         int i5 = j / 2 - 12 + i4 * 10;
         int k5 = i2 + j2 + 22 - Math.round(f5 * 5.0F);
         rect(g, i5, k5, i5 + 4, k5 + 4, 8118395, (int)(l * (0.45F + 0.55F * f5)));
      }

      if (tipIndex < 0 || i - tipTime > 6500L) {
         tipIndex = RANDOM.nextInt(TIPS.length);
         tipTime = i;
      }

      long j4 = i - tipTime;
      float f6 = Math.min(1.0F, (float)j4 / 450.0F) * Math.min(1.0F, (float)(6500L - j4) / 450.0F);
      text(g, minecraft, Component.literal(L.t("Tip: ") + L.t(TIPS[tipIndex])), j / 2, k - 34, 13158600, (int)(l * Math.max(0.0F, f6)));
   }
}
