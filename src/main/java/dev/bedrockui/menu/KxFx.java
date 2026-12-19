package dev.bedrockui.menu;

import java.util.HashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

public final class KxFx {
   private static final int BORDER = -10855588;
   private static final long MARK_TTL = 30000000L;
   private static final long STALE = 300000000L;
   private static final long BOOT = 250000000L;
   private static boolean rowSet;
   private static long rowAt;
   private static float rowTop;
   private static float rowBottom;
   private static float rowRight;
   private static boolean forceNext;
   private static long lastAny;
   private static long epoch;
   private static final HashMap<Integer, KxFx.St> STATE = new HashMap<>();

   private KxFx() {
   }

   public static void fill(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var3, var4, var5);

      try {
         if (var5 == -10855588 && var1 == 0 && var4 - var2 == 2) {
            border(var0, var2, var4, var3);
         }
      } catch (Throwable throwable) {
      }
   }

   private static void border(GuiGraphicsExtractor var0, int var1, int var2, int var3) {
      long i = System.nanoTime();
      float[] afloat = xf(var0, 0.0F, var1);
      float[] afloat1 = xf(var0, var3, var2);
      if (rowSet && i - rowAt <= 30000000L && afloat[1] > rowTop + 2.0F) {
         rowBottom = afloat1[1];
      } else {
         rowSet = true;
         rowTop = afloat[1];
         rowBottom = -1.0F;
         rowRight = afloat1[0];
      }

      rowAt = i;
   }

   public static void markNext(boolean var0) {
      forceNext = var0;
   }

   public static void icon(GuiGraphicsExtractor var0, int var1, float var2, float var3, float var4, float var5) {
      try {
         long i = System.nanoTime();
         boolean flag = false;
         if (forceNext) {
            flag = true;
            forceNext = false;
         } else if (rowSet && i - rowAt <= 30000000L) {
            float[] afloat = xf(var0, var2, var3);
            float[] afloat1 = xf(var0, var2 + var4, var3 + var5);
            float f = rowBottom > rowTop ? rowBottom : rowTop + 4.0F * (afloat1[1] - afloat[1]);
            if (afloat[1] >= rowTop - 1.0F && afloat1[1] <= f + 1.0F && afloat[0] < rowRight) {
               flag = true;
               rowSet = false;
            }
         }

         if (flag) {
            selected(var0, var1, var2, var3, var4, var5, i);
         }
      } catch (Throwable throwable) {
      }
   }

   private static void selected(GuiGraphicsExtractor var0, int var1, float var2, float var3, float var4, float var5, long var6) {
      if (var6 - lastAny > 300000000L) {
         epoch = var6;
      }

      lastAny = var6;
      float[] afloat = xf(var0, var2, var3);
      float[] afloat1 = xf(var0, var2 + var4, var3 + var5);
      float f = Math.max(Math.abs(afloat1[0] - afloat[0]), Math.abs(afloat1[1] - afloat[1]));
      KxFx.St kxfx$st = STATE.get(var1);
      if (kxfx$st == null) {
         if (STATE.size() > 256) {
            STATE.clear();
         }

         kxfx$st = new KxFx.St();
         STATE.put(var1, kxfx$st);
         kxfx$st.seen = 0L;
      }

      boolean flag = kxfx$st.seen == 0L || var6 - kxfx$st.seen > 300000000L || Math.abs(afloat[0] - kxfx$st.sx) + Math.abs(afloat[1] - kxfx$st.sy) > 0.9F * f;
      if (flag) {
         kxfx$st.start = var6 - epoch < 250000000L ? 0L : var6;
      }

      kxfx$st.seen = var6;
      kxfx$st.sx = afloat[0];
      kxfx$st.sy = afloat[1];
      if (kxfx$st.start != 0L) {
         sparkle(var0, var2, var3, var4, var5, (float)(var6 - kxfx$st.start) / 1.0E9F);
      }
   }

   private static float[] xf(GuiGraphicsExtractor var0, float var1, float var2) {
      try {
         Matrix3x2fStack matrix3x2fstack = var0.pose();
         return new float[]{matrix3x2fstack.m00() * var1 + matrix3x2fstack.m20(), matrix3x2fstack.m11() * var2 + matrix3x2fstack.m21()};
      } catch (Throwable throwable) {
         return new float[]{var1, var2};
      }
   }

   private static void sparkle(GuiGraphicsExtractor var0, float var1, float var2, float var3, float var4, float var5) {
      KxFix.glint(var0, var1, var2, var3, var4, var5);
   }

   private static void box(GuiGraphicsExtractor var0, float var1, float var2, int var3, int var4) {
      int i = Math.round(var1);
      int j = Math.round(var2);
      var0.fill(i, j, i + var3, j + var4, -1);
   }

   public static void noSparkle(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, float var5) {
   }

   public static void kindIcon(GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5) {
      try {
         String s = var1 == ZEdit.IC_PACK
            ? "settings-mods-icon"
            : (var1 == ZSettings.IC_PACKS ? "chest" : (var1 == ZSettings.IC_VIDEO ? "painting" : (var1 == ZEdit.IC_ADV ? "data-packs-icon" : null)));
         ZFriends.Tex zfriends$tex = s == null ? null : BundledIcons.get(s);
         if (zfriends$tex != null) {
            double d0 = Math.max(0.5, ZText.guiScale());
            double d1 = Math.max(1L, Math.round(var5 * d0 / 24.0)) * 24.0;
            float f = (float)(d1 / d0);
            float f1 = var3 + (var5 - f) / 2.0F;
            float f2 = var4 + (var5 - f) / 2.0F;
            int i = (int)Math.round(Math.round(f1 * d0) / d0);
            int j = (int)Math.round(Math.round(f2 * d0) / d0);
            ZPlay.drawTexture(var0, zfriends$tex.id(), i, j, Math.round(f), Math.round(f));
            return;
         }
      } catch (Throwable throwable) {
      }

      ZPlay.drawIcon(var0, var1, var2, var3, var4, var5);
   }

   private static final class St {
      long seen;
      long start;
      float sx;
      float sy;
   }
}
