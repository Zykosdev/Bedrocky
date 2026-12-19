package dev.bedrockui.menu;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

final class ToggleAnim {
   static final long MS = 140L;
   private static final int[] PAL_ON = new int[]{0, -15198183, -1249810, -723723, -3092012, -1842203, -9459881, -11630538, -1, -10987430, -8670109, -10185648};
   private static final String[] ART_ON = new String[]{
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
   private static final int[] PAL_OFF = new int[]{-15198183, 0, -723723, -1249810, -1842203, -3092012, -5986905, -5131596, -7565936, -6315870, -10987430};
   private static final String[] ART_OFF = new String[]{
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
   private static final Map<Long, ToggleAnim.St> STATE = new HashMap<>();

   private ToggleAnim() {
   }

   private static long now() {
      return System.nanoTime() / 1000000L;
   }

   static boolean draw(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6) {
      try {
         long i = now();
         long j = (long)var1 << 40 ^ (long)(var3 - var1) << 24 ^ var2 & 16777215L;
         ToggleAnim.St toggleanim$st = STATE.get(j);
         if (toggleanim$st == null) {
            if (STATE.size() > 512) {
               STATE.clear();
            }

            toggleanim$st = new ToggleAnim.St();
            toggleanim$st.on = var5;
            toggleanim$st.seen = i;
            STATE.put(j, toggleanim$st);
            return false;
         } else {
            if (toggleanim$st.on != var5) {
               if (i - toggleanim$st.seen < 150L) {
                  toggleanim$st.start = i;
               }

               toggleanim$st.on = var5;
            }

            toggleanim$st.seen = i;
            if (toggleanim$st.start >= 0L && !var6) {
               float f = (float)(i - toggleanim$st.start) / 140.0F;
               if (f >= 1.0F) {
                  toggleanim$st.start = -1L;
                  return false;
               } else {
                  float f1 = 1.0F - (1.0F - f) * (1.0F - f) * (1.0F - f);
                  float f2 = var5 ? f1 : 1.0F - f1;
                  render(var0, var1, var2, var3, var4, f2);
                  return true;
               }
            } else {
               return false;
            }
         }
      } catch (Throwable throwable) {
         return false;
      }
   }

   private static void render(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, float var5) {
      float f = (var3 - var1) / 30.0F;
      float f1 = (var4 - var2) / 16.0F;
      int i = Math.round(var5 * 14.0F);
      boolean flag = var5 >= 0.5F;

      for (int j = 0; j < 16; j++) {
         int k = var2 + Math.round(j * f1);
         int l = var2 + Math.round((j + 1) * f1);
         if (l > k) {
            for (int i1 = 0; i1 < 30; i1++) {
               int j1;
               if (i1 >= i && i1 <= i + 15) {
                  int k1 = i1 - i;
                  j1 = flag ? PAL_ON[ART_ON[j].charAt(14 + k1) - 'a'] : PAL_OFF[ART_OFF[j].charAt(k1) - 'a'];
               } else if (i1 < i) {
                  j1 = PAL_ON[ART_ON[j].charAt(i1) - 'a'];
               } else {
                  j1 = PAL_OFF[ART_OFF[j].charAt(i1) - 'a'];
               }

               if (j1 != 0) {
                  int i2 = var1 + Math.round(i1 * f);
                  int l1 = var1 + Math.round((i1 + 1) * f);
                  if (l1 > i2) {
                     var0.fill(i2, k, l1, l, j1);
                  }
               }
            }
         }
      }
   }

   private static final class St {
      boolean on;
      long seen;
      long start = -1L;
   }
}
