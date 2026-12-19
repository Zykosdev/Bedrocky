package dev.bedrockui.menu;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

final class ZTen {
   private static Font base;
   private static boolean tried;
   private static int seq;
   private static final Map<String, ZTen.Pic> cache = new HashMap<>();

   private ZTen() {}

   private static java.awt.Font font() {
        if (tried) return base;
        tried = true;
        try (java.io.InputStream in = ZTen.class.getResourceAsStream("/assets/orevista/brui/minecraft-ten.ttf")) {
            if (in != null) base = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, in);
        } catch (Throwable t) { System.out.println("[Orevista/Ten] " + t); }
        if (base == null) try {   // not packed (the public build): the font of the player's own Bedrock
            java.io.File f = ZBedrockFiles.file("font/minecraft-ten.ttf");
            if (f != null) base = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, f);
        } catch (Throwable t) { System.out.println("[Orevista/Ten] " + t); }
        return base;
    }

   static boolean draw(GuiGraphicsExtractor var0, String var1, float var2, float var3, float var4, int var5) {
      if (ZPrefs.tenTitles && var1 != null && !var1.isEmpty() && font() != null) {
         try {
            double d0 = ZText.guiScale();
            int i = Math.max(5, (int)Math.round(var4 * d0));
            String s = var1 + "\u0000" + i + "\u0000" + var5;
            ZTen.Pic zten$pic = cache.get(s);
            if (zten$pic == null) {
               if (cache.size() > 512) {
                  clear();
               }

               Font font = base.deriveFont(i * 1000.0F / 700.0F);
               FontRenderContext fontrendercontext = new FontRenderContext(null, true, true);
               Rectangle2D rectangle2d = font.getStringBounds(var1, fontrendercontext);
               LineMetrics linemetrics = font.getLineMetrics(var1, fontrendercontext);
               int j = (int)Math.ceil(rectangle2d.getWidth()) + 2;
               int k = (int)Math.ceil(linemetrics.getAscent());
               int l = k + (int)Math.ceil(linemetrics.getDescent()) + 1;
               BufferedImage bufferedimage = new BufferedImage(j, l, 2);
               Graphics2D graphics2d = bufferedimage.createGraphics();
               graphics2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
               graphics2d.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
               graphics2d.setFont(font);
               graphics2d.setColor(new Color(var5, true));
               graphics2d.drawString(var1, 1, k);
               graphics2d.dispose();
               zten$pic = new ZTen.Pic(ZFriends.upload(bufferedimage, "ten_" + seq++), k);
               cache.put(s, zten$pic);
            }

            int i1 = (int)Math.round(var2 * d0 - zten$pic.tex().w() / 2.0);
            int j1 = (int)Math.round(var3 * d0 + i / 2.0) - zten$pic.ascent();
            var0.pose().pushMatrix();
            var0.pose().scale((float)(1.0 / d0), (float)(1.0 / d0));
            ZPlay.drawTexture(var0, zten$pic.tex().id(), i1, j1, zten$pic.tex().w(), zten$pic.tex().h());
            var0.pose().popMatrix();
            return true;
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Ten] " + throwable);
            return false;
         }
      } else {
         return false;
      }
   }

   private static void clear() {
        try {
            var tm = net.minecraft.client.Minecraft.getInstance().getTextureManager();
            for (Pic p : cache.values()) tm.getClass().getMethod("release", net.minecraft.resources.Identifier.class).invoke(tm, p.tex().id());
        } catch (Throwable ignored) {}
        cache.clear();
    }

   private record Pic(ZFriends.Tex tex, int ascent) {
   }
}
