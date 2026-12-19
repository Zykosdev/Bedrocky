package dev.bedrockui.menu;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

final class KxPatch {
   private static String selName;
   private static long selAt;
   private static long lastSelDraw;
   private static int bx0;
   private static int by0;
   private static int bx1;
   private static int by1;
   private static int bCount;
   private static final int[] T_PAL_ON = new int[]{
      0, -15198183, -1249810, -723723, -3092012, -1842203, -9459881, -11630538, -1, -10987430, -8670109, -10185648
   };
   private static final String[] T_ART_ON = new String[]{
      "aaaaaaaaaaaaaabbbbbbbbbbbbbbbb",
      "aaaaaaaaaaaaaabcccccccccccccdb",
      "bbbbbbbbbbbbbbbceeeeeeeeeeeefb",
      "bgggggggggggggbceeeeeeeeeeeefb",
      "bghhhhhhhhhhhhbceeeeeeeeeeeefb",
      "bghhhhhhhhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhihhhhhhbceeeeeeeeeeeefb",
      "bghhhhhhhhhhhhbdfffffffffffffb",
      "bghhhhhhhhhhhhbjjjjjjjjjjjjjjb",
      "bkllllllllllllbjjjjjjjjjjjjjjb",
      "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbb"
   };
   private static final int[] T_PAL_OFF = new int[]{-15198183, 0, -723723, -1249810, -1842203, -3092012, -5986905, -5131596, -7565936, -6315870, -10987430};
   private static final String[] T_ART_OFF = new String[]{
      "aaaaaaaaaaaaaaaabbbbbbbbbbbbbb",
      "acdddddddddddddabbbbbbbbbbbbbb",
      "aeffffffffffffdaaaaaaaaaaaaaaa",
      "aeffffffffffffdaggggggggggggha",
      "aeffffffffffffdaiiiiiiiiiiiija",
      "aeffffffffffffdaiiiiiiiiiiiija",
      "aeffffffffffffdaiiiiaaaaiiiija",
      "aeffffffffffffdaiiiaiiiiaiiija",
      "aeffffffffffffdaiiiaiiiiaiiija",
      "aeffffffffffffdaiiiaiiiiaiiija",
      "aeffffffffffffdaiiiaiiiiaiiija",
      "aeffffffffffffdaiiiiaaaaiiiija",
      "aeeeeeeeeeeeeecaiiiiiiiiiiiija",
      "akkkkkkkkkkkkkkaiiiiiiiiiiiija",
      "akkkkkkkkkkkkkkajjjjjjjjjjjjja",
      "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
   };
   private static final Map<Long, KxPatch.TSt> TSTATE = new HashMap<>();

   private KxPatch() {
   }

   private static ZFriends.Tex tex(String var0) {
      ZFriends.Tex zfriends$tex = BundledIcons.get(var0);
      return zfriends$tex != null ? zfriends$tex : ZFriends.asset(var0);
   }

   static boolean catIcon(GuiGraphicsExtractor var0, String var1, int var2, int var3, int var4, int var5, boolean var6) {
      ZFriends.Tex zfriends$tex = tex(var1);
      if (zfriends$tex == null) {
         return false;
      } else {
         ZPlay.drawTexture(var0, zfriends$tex.id(), var2, var3, var4, var5);
         if (var6) {
            long i = System.nanoTime();
            boolean flag = i - lastSelDraw > 400000000L;
            lastSelDraw = i;
            if (!var1.equals(selName)) {
               selName = var1;
               selAt = flag ? 0L : i;
            }

            if (selAt != 0L) {
               KxFx.noSparkle(var0, var2, var3, var4, var5, (float)(i - selAt) / 1.0E9F);
            }
         }

         return true;
      }
   }

   private static void sparkle(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, float var5) {
      float f = var3 / 12.0F;
      int i = Math.max(1, Math.round(f));
      if (var5 < 0.27F) {
         box(var0, var1 + 3.0F * f, var2, i, i, -1);
         box(var0, var1, var2 + 3.0F * f, i, i, -1);
      } else if (var5 < 0.3F) {
         box(var0, var1 + var3 - f, var2 + 1.6F * f, i, Math.round(6.0F * f), -1);
         box(var0, var1 + 1.9F * f, var2 + var4 - f, Math.round(6.0F * f), i, -1);
      } else if (var5 < 0.37F) {
         box(var0, var1 + var3 - f, var2 + 6.5F * f, i, Math.round(2.0F * f), -1);
         box(var0, var1 + 5.5F * f, var2 + var4 - f, Math.round(2.0F * f), i, -1);
      } else if (var5 < 0.53F) {
         box(var0, var1 + var3 - f, var2 + 9.0F * f, i, i, -1);
         box(var0, var1 + 9.0F * f, var2 + var4 - f, i, i, -1);
      }
   }

   private static void box(GuiGraphicsExtractor var0, float var1, float var2, int var3, int var4, int var5) {
      int i = Math.round(var1);
      int j = Math.round(var2);
      var0.fill(i, j, i + var3, j + var4, var5);
   }

   static void previewCover(GuiGraphicsExtractor var0, Identifier var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      ZFriends.Tex zfriends$tex = BundledIcons.get("world-preview");
      if (zfriends$tex != null) {
         ZPlay.drawCover(var0, zfriends$tex.id(), var2, var3, var4, var5, zfriends$tex.w(), zfriends$tex.h());
      } else {
         ZPlay.drawCover(var0, var1, var2, var3, var4, var5, var6, var7);
      }
   }

   static void coinBox(
      GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5, int var6, int var7, int var8, int var9, int var10
   ) {
      bx0 = var6;
      by0 = var7;
      bx1 = var8;
      by1 = var9;
      bCount = var10;
   }

   static void coinText(Object var0, GuiGraphicsExtractor var1, String var2, float var3, float var4, float var5, float var6, int var7) {
      Font font = Minecraft.getInstance().font;
      int i = by1 - by0;
      if (i > 4) {
         int j = bx1 - i;
         int k = Math.max(1, Math.round(i / 21.0F));
         TogHover.coinPlus(var1, j, by0, bx1, by1, -15527149);
         TogHover.noFill(var1, j + k, by0 + k, bx1 - k, by1 - k, -3750202);
         TogHover.noFill(var1, j + k, by0 + k, bx1 - k, by0 + 2 * k, -526345);
         TogHover.noFill(var1, j + k, by0 + k, j + 2 * k, by1 - k, -526345);
         TogHover.noFill(var1, j + k, by1 - 3 * k, bx1 - k, by1 - k, -7631989);
         int l = (j + bx1) / 2;
         int i1 = (by0 + by1) / 2 - k;
         int j1 = Math.round(i * 0.26F);
         int k1 = Math.max(1, Math.round(i * 0.06F));
         TogHover.noFill(var1, l - j1, i1 - k1, l + j1, i1 + k1, -12961222);
         TogHover.noFill(var1, l - k1, i1 - j1, l + k1, i1 + j1, -12961222);
         float f = var6 * 1.25F;
         String s = "0";
         float f1 = BedCoins.balWidth(font, s) * ZText.crisp(f);
         float f2 = i * 0.18F;
         float f3 = j - f2 - f1;
         BedCoins.balDraw(var1, font, s, f3, (by0 + by1) / 2.0F, f, -1060830, false, false);
         int l1 = Math.round(i * 0.62F);
         int i2 = Math.round(f3 - i * 0.1F - l1);
         int j2 = (by0 + by1) / 2 - l1 / 2;
         ZFriends.Tex zfriends$tex = BundledIcons.get("minecoin");
         if (zfriends$tex != null) {
            ZPlay.drawTexture(var1, zfriends$tex.id(), i2, j2, l1, l1);
         }

         if (bCount > 0) {
            float f4 = i2 - bx0 - i * 0.3F;
            if (f4 > 10.0F) {
               ZText.fit(var1, font, var2, bx0 + i * 0.25F, (by0 + by1) / 2.0F, f4, var6 * 0.9F, -1, false, false);
            }
         }
      }
   }

   static void libIcon(GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5, int var6, int var7, int var8) {
      ZFriends.Tex zfriends$tex = BundledIcons.get("library-icon");
      if (zfriends$tex == null) {
         ZPlay.drawIcon(var0, var1, var2, var3, var4, var5);
      } else {
         int i = var8 - var7;
         int j = Math.round(i * 68.0F / 52.0F);
         ZPlay.drawTexture(var0, zfriends$tex.id(), var6, (var7 + var8) / 2 - j / 2, j, j);
      }
   }

   private static long ms() {
      return System.nanoTime() / 1000000L;
   }

   static boolean toggle(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6) {
      try {
         long i = ms();
         long j = (long)var1 << 40 ^ (long)(var3 - var1) << 24 ^ var2 & 16777215L;
         KxPatch.TSt kxpatch$tst = TSTATE.get(j);
         if (kxpatch$tst == null) {
            if (TSTATE.size() > 512) {
               TSTATE.clear();
            }

            kxpatch$tst = new KxPatch.TSt();
            kxpatch$tst.on = var5;
            kxpatch$tst.seen = i;
            TSTATE.put(j, kxpatch$tst);
            return false;
         } else {
            if (kxpatch$tst.on != var5) {
               if (i - kxpatch$tst.seen < 150L) {
                  kxpatch$tst.changed = i;
                  kxpatch$tst.released = -1L;
               }

               kxpatch$tst.on = var5;
            }

            kxpatch$tst.seen = i;
            if (kxpatch$tst.changed >= 0L && !var6) {
               if (kxpatch$tst.released < 0L) {
                  boolean flag = PressFx.leftDown() && i - kxpatch$tst.changed < 600L;
                  if (!flag) {
                     kxpatch$tst.released = i;
                  }
               }

               int i1 = var5 ? 0 : 14;
               int k = var5 ? 14 : 0;
               int l = var5 ? 1 : -1;
               float f;
               if (kxpatch$tst.released < 0L) {
                  f = i1 + l;
               } else {
                  float f1 = (float)(i - kxpatch$tst.released);
                  float f2 = i1 + l;
                  if (f1 < 75.0F) {
                     float f3 = f1 / 75.0F;
                     f3 = 1.0F - (1.0F - f3) * (1.0F - f3);
                     f = f2 + (k + l - f2) * f3;
                  } else {
                     if (!(f1 < 150.0F)) {
                        kxpatch$tst.changed = -1L;
                        kxpatch$tst.released = -1L;
                        return false;
                     }

                     float f4 = (f1 - 75.0F) / 75.0F;
                     f4 = f4 * f4 * (3.0F - 2.0F * f4);
                     f = k + l - l * f4;
                  }
               }

               renderToggle(var0, var1, var2, var3, var4, Math.round(f), var5);
               return true;
            } else {
               return false;
            }
         }
      } catch (Throwable throwable) {
         return false;
      }
   }

   private static void renderToggle(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5, boolean var6) {
      float f = (var3 - var1) / 30.0F;
      float f1 = (var4 - var2) / 16.0F;
      boolean flag = var6;

      for (int i = 0; i < 16; i++) {
         int j = var2 + Math.round(i * f1);
         int k = var2 + Math.round((i + 1) * f1);
         if (k > j) {
            for (int l = -1; l <= 30; l++) {
               int i1;
               if (l >= var5 && l <= var5 + 15) {
                  int j1 = l - var5;
                  i1 = flag ? TogHover.kPalOn()[TogHover.kArtOn()[i].charAt(14 + j1) - 'a'] : TogHover.kPalOff()[TogHover.kArtOff()[i].charAt(j1) - 'a'];
               } else {
                  if (l < 0 || l > 29) {
                     continue;
                  }

                  if (l < var5) {
                     i1 = T_PAL_ON[T_ART_ON[i].charAt(l) - 'a'];
                  } else {
                     i1 = T_PAL_OFF[T_ART_OFF[i].charAt(l) - 'a'];
                  }
               }

               if (i1 != 0) {
                  int l1 = var1 + Math.round(l * f);
                  int k1 = var1 + Math.round((l + 1) * f);
                  if (k1 > l1) {
                     var0.fill(l1, j, k1, k, i1);
                  }
               }
            }
         }
      }
   }

   static void tabIcon(GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5) {
      String s = var1 == ZPlay.IC_WORLD ? "play-worlds" : (var1 == ZPlay.IC_REALMS ? "play-realms" : (var1 == ZPlay.IC_GLOBE ? "play-servers" : null));
      ZFriends.Tex zfriends$tex = s == null ? null : BundledIcons.get(s);
      if (zfriends$tex == null) {
         ZPlay.drawIcon(var0, var1, var2, var3, var4, var5);
      } else {
         int i = Math.round(var5);
         ZPlay.drawTexture(var0, zfriends$tex.id(), Math.round(var3), Math.round(var4), i, i);
      }
   }

   private static final class TSt {
      boolean on;
      long seen;
      long changed = -1L;
      long released = -1L;
   }
}
