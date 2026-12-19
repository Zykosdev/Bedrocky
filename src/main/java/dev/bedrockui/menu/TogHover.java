package dev.bedrockui.menu;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import org.joml.Matrix3x2fStack;

public final class TogHover {
   private static boolean init;
   private static boolean broken;
   private static int[] zOff;
   private static int[] zOn;
   private static int[] kOff;
   private static int[] kOn;
   private static Field mouseField;
   private static Method xpos;
   private static Method ypos;
   private static Method getWindow;
   private static Method guiScale;
   private static Object mc;
   private static Class<?> mcClass;
   private static final String[] ART_OFF = new String[]{
      "aaaaaaaaaaaaaaaabbbbbbbbbbbbbb",
      "acccccccccccccdabbbbbbbbbbbbbb",
      "aceeeeeeeeeeeefaaaaaaaaaaaaaaa",
      "aceeeeeeeeeeeefaggggggggggggha",
      "aceeeeeeeeeeeefaiiiiiiiiiiiija",
      "aceeeeeeeeeeeefaiiiiiiiiiiiija",
      "aceeeeeeeeeeeefaiiiiaaaaiiiija",
      "aceeeeeeeeeeeefaiiiaiiiiaiiija",
      "aceeeeeeeeeeeefaiiiaiiiiaiiija",
      "aceeeeeeeeeeeefaiiiaiiiiaiiija",
      "aceeeeeeeeeeeefaiiiaiiiiaiiija",
      "aceeeeeeeeeeeefaiiiiaaaaiiiija",
      "adfffffffffffffaiiiiiiiiiiiija",
      "akkkkkkkkkkkkkkaiiiiiiiiiiiija",
      "akkkkkkkkkkkkkkajjjjjjjjjjjjja",
      "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
   };
   private static final int[] NORMAL = new int[]{-14803425, 0, -1249810, -723723, -3092012, -1842203, -6052698, -5460561, -7565936, -6776677, -10987430};
   private static final int[] HOVER = new int[]{-14803425, 0, -1052432, -394759, -5131595, -2039583, -6052698, -5460561, -7565936, -6776677, -10987430};
   private static final int[] MAG_PAL = new int[]{
      -12632513, -8939852, -7686432, -12764099, -6828546, -5975042, -6894338, -7025410, -14148085, -13226464, -10793934, -5723992
   };
   private static final String[] MAG = new String[]{
      "..aaaaaaa.......",
      ".aaabcbbdd......",
      "aaaabcbbdd......",
      "aaaceffcbdd.....",
      "deeeefeecbd.....",
      "deeeeefeebd.....",
      "dggeeeeeeed.....",
      "dggggegggcd.....",
      "dddhhhgggdd.....",
      ".dddhhhhddi.....",
      "...ddddddjkii...",
      "..........jii...",
      "..........jjki..",
      "............jkjj",
      ".............jlj",
      ".............jjj"
   };
   private static final String[] SOCIAL = new String[]{
      "..aaaa.......",
      ".a...........",
      ".a....aaaa...",
      ".a...a....a..",
      ".a...a....a..",
      "..a..a....a..",
      ".a...a....a..",
      "a.....a..a...",
      "a....a....a..",
      "....a......a.",
      "....a......a."
   };
   private static final int[] SIDE_PAL = new int[]{
      -14803425,
      -1730233,
      -13547223,
      -4989805,
      -861251,
      -14723039,
      -1,
      -9659307,
      -1596007,
      -3432856,
      -3177422,
      -11566008,
      -7565976,
      -8735369,
      -14076894,
      -6641060,
      -12760531,
      -11569890,
      -12764899,
      -14212586,
      -678835,
      -6201,
      -1919361,
      -1132884,
      -7842763,
      -5131855,
      -8618884,
      -12114654,
      -3978935,
      -2178882
   };
   private static final String[][] SIDE = new String[][]{
      {
            "000000000000",
            "011112232220",
            "011112332220",
            "044113333320",
            "044412332220",
            "045642232220",
            "044442227220",
            "084442227720",
            "044442777770",
            "09::;;227720",
            "0<=1==227220",
            "000000000000"
      },
      {
            "000000000000",
            "0>>????????0",
            "0>>???@@???0",
            "0A>??@??@??0",
            "0A>????@???0",
            "0A>??@@@@??0",
            "0A>?@????@?0",
            "0A>?@@@@@@?0",
            "0A>????????0",
            "0A>>>>>>>>>0",
            "0AAAAAAAA>>0",
            "000000000000"
      },
      {
            "000000000000",
            "0BCDDDDDCBB0",
            "0BCDDEEDCCC0",
            "0BCDEEEEFFC0",
            "0CCDEGGEFFC0",
            "0FF=====CCC0",
            "0FF=====CBB0",
            "0CC=HHHHHIC0",
            "0BCHHHHHHIC0",
            "0BCHHHCCCCC0",
            "0BCJIICBBBB0",
            "000000000000"
      },
      {
            "000000000000",
            "0KLKKKKKKLK0",
            "0KLLKKKKLLK0",
            "0KLLLLLLLLK0",
            "0KLLLLLMLLK0",
            "0KLLMMMLMLK0",
            "0KLMLLLMMLK0",
            "0KLMLLLLLLK0",
            "0KLMLLLLMLK0",
            "0KLLMMMMLLK0",
            "0KLLLLLLLLK0",
            "000000000000"
      }
   };
   private static final String[] STAT_NAMES = new String[]{"IconClockGrey", "IconPickaxeGrey", "IconSwordGrey", "IconBootsGrey"};
   private static final String[][] STAT_ART = new String[][]{
      {
            "...######...",
            "..#......#..",
            ".#........#.",
            "#....#.....#",
            "#....#.....#",
            "#....#.....#",
            "#....#.....#",
            "#.....#....#",
            "#......#...#",
            ".#........#.",
            "..#......#..",
            "...######..."
      },
      {
            "....#####...",
            "...#.....##.",
            "....###...#.",
            ".......#...#",
            "......#.#..#",
            ".....#.#.#.#",
            "....#.#..#.#",
            "...#.#...#.#",
            "..#.#.....#.",
            ".#.#........",
            "#.#.........",
            "##.........."
      },
      {
            ".........###",
            "........#..#",
            ".......#...#",
            ".##...#...#.",
            ".#.#.#...#..",
            "..#.#...#...",
            "..#....#....",
            "...#..#.....",
            "..#.#..#....",
            "##.#.##.#...",
            "#.#....##...",
            "###........."
      },
      {
            "............",
            ".###..###...",
            ".#..#.#..#..",
            ".#..#.#..#..",
            ".#..#.#..#..",
            ".#..#.#..#..",
            ".#..#....#..",
            ".#...#....#.",
            ".#....#....#",
            "..#...#....#",
            "...####.####",
            "............"
      }
   };
   private static final String[] BACK = new String[]{"...#", "..#.", ".#..", "#...", ".#..", "..#.", "...#"};
   private static float backUnit = 1.0F;
   private static boolean inboxSel;
   private static Method dtGet;
   private static Method dtPartial;
   private static final Map<String, Method> OLD_CALL = new ConcurrentHashMap<>();
   private static final Map<String, Method> NEW_CALL = new ConcurrentHashMap<>();
   private static final Map<Class<?>, Method> OLD_BG = new ConcurrentHashMap<>();
   private static final Method NONE;
   private static Field HOVER_F;
   private static Method HOVER_M;
   private static boolean hoverLooked;
   private static final Map<Class<?>, Method> TEX_REG;
   private static Class<?> pipeType;
   private static boolean pipeLooked;
   private static final Map<Class<?>, Method> HUD_NEW;
   public static final String[] IC_MGEAR;
   public static final int[] IC_MGEAR_P;
   public static final String[] IC_FOLDER;
   public static final int[] IC_FOLDER_P;
   public static final String[] IC_MGLOBE;
   public static final int[] IC_MGLOBE_P;
   public static final String[] IC_MPUZZLE;
   public static final int[] IC_MPUZZLE_P;
   public static final String[] IC_SLIDERS;
   public static final int[] IC_SLIDERS_P;
   public static final String[] IC_REFRESH;
   public static final int[] IC_REFRESH_P;
   public static final String[] IC_UNDO;
   public static final int[] IC_UNDO_P;
   public static final String[] IC_CHECK;
   public static final int[] IC_CHECK_P;
   public static final String[] IC_EXIT;
   public static final int[] IC_EXIT_P;
   private static Field scrF;
   private static Object mcI;
   public static final String[] IC_CHATGEAR;
   public static final int[] IC_CHATGEAR_P;
   static final String[] SEND;
   static final int[] SEND_P;
   private static Method winHeight;
   static final String[] BPENCIL;
   public static final String[] IC_BPENCIL;
   public static final int[] IC_BPENCIL_P;
   static final String[] BIMPORT;
   public static final String[] IC_BIMPORT;
   public static final int[] IC_BIMPORT_P;
   static boolean hcKnob;
   private static String[] zArtOn0;
   private static String[] zArtOff0;
   private static String[] kArtOn0;
   private static String[] kArtOff0;
   private static final Map<String[], String[]> HC_ART;
   private static final String[] HEART;
   private static Long hcKey;
   private static Field tstateF;
   private static int HC_ART_LEN;
   private static Method setHc;
   private static Field fCx0;
   private static Field fCx1;
   private static Field fH;
   private static Field fTs;
   private static Method mFont;
   private static Method mHard;
   private static Method mLabel;
   private static final String[] HC_RED;
   private static final String[] HC_WHT;
   private static long hcPulseT0;
   private static long hcPulseLast;
   private static final int[][] HC_FRAMES;
   private static final Map<Object, long[]> POP_T;
   private static Field guiF;
   private static Field mcScreenF;
   private static Method guiScreenM;
   private static Object mcObj;
   private static final Object NO_SCREEN_INFO;
   private static Method dbgGet;
   private static Method dbgShow;
   private static boolean dbgLooked;
   private static Field dollY0;
   private static Field dollY1;
   private static Field dollScaleF;
   private static boolean dollWarned;
   private static final String[] BTN_SEARCH;
   private static final String[] BTN_PLUS;
   private static final String[] QGLYPH;
   private static Field dragSliderF;
   public static volatile int infoBottom;
   public static volatile long infoAt;
   private static volatile int hcLx;
   private static volatile int hcLy;
   private static volatile long hcLt;
   private static long vClock;
   private static long lastReal;
   static final String[] SEARCH_ART;
   private static Method coverBlit;
   private static Method coverBlitColor;
   private static Object coverPipe;
   private static boolean coverLooked;
   private static Method frTextInput;
   private static Field frClosingAt;
   private static final int CYAN = -7474689;
   private static final int TILE_EDGE = -14803425;
   private static final int BG_GOLD = -12108020;
   private static final int BG_GRAY = -12698048;
   private static Class<?> m3c;
   private static Constructor<?> m3new;
   private static Method poseMul;
   private static Field wbField;
   private static final String[] JAVA_ONLY_CAPES;
   private static Method wbBlank;
   private static Field wbB;
   public static volatile float uiF;
   private static int uiPctCache;
   private static Method segRowM;

   private TogHover() {
   }

   private static void drawMono(GuiGraphicsExtractor var0, String[] var1, double var2, double var4, double var6, int var8) {
      Matrix3x2fStack matrix3x2fstack = var0.pose();
      matrix3x2fstack.pushMatrix();

      try {
         matrix3x2fstack.translate((float)var2, (float)var4);
         matrix3x2fstack.scale((float)var6, (float)var6);

         for (int i = 0; i < var1.length; i++) {
            String s = var1[i];
            int j = 0;

            while (j < s.length()) {
               if (s.charAt(j) != '#') {
                  j++;
               } else {
                  int k = j + 1;

                  while (k < s.length() && s.charAt(k) == '#') {
                     k++;
                  }

                  var0.fill(j, i, k, i + 1, var8);
                  j = k;
               }
            }
         }
      } finally {
         matrix3x2fstack.popMatrix();
      }
   }

   public static boolean statIcon(GuiGraphicsExtractor var0, String var1, int var2, int var3, int var4, int var5) {
      for (int i = 0; i < STAT_NAMES.length; i++) {
         if (STAT_NAMES[i].equals(var1)) {
            double d0 = guiScale() * Math.abs(var0.pose().m00());
            double d1 = Math.min(var4, var5) / 12.0;
            if (d0 > 0.0) {
               d1 = Math.max(1L, Math.round(d1 * d0)) / d0;
            }

            double d2 = var2 + (var4 - 12.0 * d1) / 2.0;
            double d3 = var3 + (var5 - 12.0 * d1) / 2.0;
            if (d0 > 0.0) {
               d2 = Math.round(d2 * d0) / d0;
               d3 = Math.round(d3 * d0) / d0;
            }

            drawMono(var0, STAT_ART[i], d2, d3, d1, -5131595);
            return true;
         }
      }

      return ZFriends.icon(var0, var1, var2, var3, var4, var5);
   }

   private static void backAt(GuiGraphicsExtractor var0, double var1, double var3, double var5, int var7) {
      double d0 = guiScale() * Math.abs(var0.pose().m00());
      double d1 = var5;
      if (d0 > 0.0) {
         d1 = Math.max(1L, Math.round(var5 * d0)) / d0;
      }

      double d2 = var1 - 2.0 * d1;
      double d3 = var3 - 3.5 * d1;
      if (d0 > 0.0) {
         d2 = Math.round(d2 * d0) / d0;
         d3 = Math.round(d3 * d0) / d0;
      }

      drawMono(var0, BACK, d2, d3, d1, var7);
   }

   public static boolean iconHook(GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5) {
      if (var1 == ZPlay.IC_SOCIAL) {
         social(var0, var2, var3, var4, var5);
         return true;
      } else if (var1 == IC_BIMPORT) {
         bedrockImport(var0, var3, var4, var5, var2 != null && var2.length > 0 ? var2[0] : -14803425);
         return true;
      } else if (var1 == IC_BPENCIL) {
         bedrockPencil(var0, var3, var4, var5, var2 != null && var2.length > 0 ? var2[0] : -1);
         return true;
      } else if (var1 != ZPlay.IC_BACK) {
         return false;
      } else {
         int i = var2 != null && var2.length > 0 ? var2[0] : -14803425;
         float f = var5 / 16.0F;
         backAt(var0, var3 + 7.0F * f, var4 + 8.0F * f, f, i);
         return true;
      }
   }

   public static void realmsBack(Object var0, GuiGraphicsExtractor var1, int var2, int var3, int var4) {
      backAt(var1, var2, var3, Math.max(0.25, var4 / 3.4), -14803425);
   }

   public static void inboxRow(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var3, var4, var5);
      inboxSel = var5 == -12039862;
   }

   public static boolean inboxIcon(GuiGraphicsExtractor var0, String var1, int var2, int var3, int var4, int var5) {
      boolean flag = ZFriends.icon(var0, var1, var2, var3, var4, var5);
      boolean flag1 = inboxSel;
      inboxSel = false;

      try {
         if (flag1) {
            KxFx.markNext(true);
         }

         KxFx.icon(var0, var1 == null ? 0 : var1.hashCode(), var2, var3, var4, var5);
      } catch (Throwable throwable) {
      }

      return flag;
   }

   public static int mx() {
      try {
         if (!init) {
            setup();
         }

         Object object = mouseField.get(mc);
         double d0 = guiScale();
         if (d0 <= 0.0) {
            d0 = 1.0;
         }

         return (int)Math.floor(((Number)xpos.invoke(object)).doubleValue() / d0);
      } catch (Throwable throwable) {
         return 0;
      }
   }

   public static int my() {
      try {
         if (!init) {
            setup();
         }

         Object object = mouseField.get(mc);
         double d0 = guiScale();
         if (d0 <= 0.0) {
            d0 = 1.0;
         }

         return (int)Math.floor(((Number)ypos.invoke(object)).doubleValue() / d0);
      } catch (Throwable throwable) {
         return 0;
      }
   }

   public static float pt() {
      try {
         if (!init) {
            setup();
         }

         if (dtGet == null) {
            dtGet = mcClass.getMethod("getDeltaTracker");
         }

         Object object = dtGet.invoke(mc);
         if (dtPartial == null) {
            dtPartial = object.getClass().getMethod("getGameTimeDeltaPartialTick", boolean.class);
         }

         return ((Number)dtPartial.invoke(object, true)).floatValue();
      } catch (Throwable throwable) {
         return 1.0F;
      }
   }

   private static void callRender(String var0, Object var1, GuiGraphicsExtractor var2, int var3, int var4, float var5) {
      if (var1 != null) {
         Class oclass = var1.getClass();
         String s = oclass.getName() + "#" + var0;
         Method method = OLD_CALL.computeIfAbsent(s, var2x -> {
            for (Class oclass1 = oclass; oclass1 != null; oclass1 = oclass1.getSuperclass()) {
               if (oclass1.getName().startsWith("dev.bedrockui.")) {
                  try {
                     Method method2 = oclass1.getDeclaredMethod(var0, GuiGraphicsExtractor.class, int.class, int.class, float.class);
                     method2.setAccessible(true);
                     return method2;
                  } catch (Throwable throwable2) {
                  }
               }
            }

            return NONE;
         });

         try {
            if (method != NONE) {
               method.invoke(var1, var2, var3, var4, var5);
               return;
            }
         } catch (Throwable throwable1) {
            return;
         }

         Method method1 = NEW_CALL.computeIfAbsent(s, var2x -> {
            for (Class oclass1 = oclass; oclass1 != null; oclass1 = oclass1.getSuperclass()) {
               try {
                  Method method2 = oclass1.getDeclaredMethod(var0, GuiGraphicsExtractor.class);
                  method2.setAccessible(true);
                  return method2;
               } catch (Throwable throwable3) {
               }
            }

            try {
               return oclass.getMethod(var0, GuiGraphicsExtractor.class);
            } catch (Throwable throwable2) {
               return NONE;
            }
         });

         try {
            if (method1 != NONE) {
               method1.invoke(var1, var2);
            }
         } catch (Throwable throwable) {
         }
      }
   }

   public static void callExtractRenderState(Object var0, GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      callRender("extractRenderState", var0, var1, var2, var3, var4);
   }

   public static void callExtractContents(Object var0, GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      callRender("extractContents", var0, var1, var2, var3, var4);
   }

   public static void callExtractWidgetRenderState(Object var0, GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      callRender("extractWidgetRenderState", var0, var1, var2, var3, var4);
   }

   public static void callExtractRenderStateWithTooltipAndSubtitles(Object var0, GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      callRender("extractRenderStateWithTooltipAndSubtitles", var0, var1, var2, var3, var4);
   }

   public static void bgCall(Object var0, GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      callRender("extractBackground", var0, var1, var2, var3, var4);
   }

   public static void bgCallOld(Object var0, GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (var0 != null) {
         Method method = OLD_BG.computeIfAbsent(var0.getClass(), var0x -> {
            for (Class oclass = var0x; oclass != null; oclass = oclass.getSuperclass()) {
               if (oclass.getName().startsWith("dev.bedrockui.")) {
                  try {
                     Method method1 = oclass.getDeclaredMethod("extractBackground", GuiGraphicsExtractor.class, int.class, int.class, float.class);
                     method1.setAccessible(true);
                     return method1;
                  } catch (Throwable throwable1) {
                  }
               }
            }

            return NONE;
         });

         try {
            if (method != NONE) {
               method.invoke(var0, var1, var2, var3, var4);
               return;
            }
         } catch (Throwable throwable) {
         }

         ((Screen)var0).extractBackground(var1, var2, var3, var4);
      }
   }

   public static Slot hoveredSlot(Object var0) {
      try {
         if (!hoverLooked) {
            hoverLooked = true;

            label69:
            for (Class oclass = var0.getClass(); oclass != null && HOVER_F == null && HOVER_M == null; oclass = oclass.getSuperclass()) {
               Field[] afield = oclass.getDeclaredFields();
               int i = afield.length;
               int j = 0;

               while (true) {
                  if (j < i) {
                     Field field = afield[j];
                     if (!field.getName().equals("hoveredSlot") || !Slot.class.isAssignableFrom(field.getType())) {
                        j++;
                        continue;
                     }

                     field.setAccessible(true);
                     HOVER_F = field;
                  }

                  if (HOVER_F == null) {
                     for (Method method : oclass.getDeclaredMethods()) {
                        if (method.getParameterCount() == 0 && method.getName().equals("getHoveredSlot") && Slot.class.isAssignableFrom(method.getReturnType())
                           )
                         {
                           method.setAccessible(true);
                           HOVER_M = method;
                           continue label69;
                        }
                     }
                  }
                  break;
               }
            }
         }

         if (HOVER_F != null) {
            return (Slot)HOVER_F.get(var0);
         }

         if (HOVER_M != null) {
            return (Slot)HOVER_M.invoke(var0);
         }
      } catch (Throwable throwable) {
      }

      return null;
   }

   public static float popOne(Screen var0) {
      return 1.0F;
   }

   public static void texRegister(Object var0, Object var1, Object var2) {
      if (var0 != null && var2 != null) {
         try {
            Method method = TEX_REG.computeIfAbsent(
               var2.getClass(),
               var2x -> {
                  for (Method method1 : var0.getClass().getMethods()) {
                     if (method1.getName().equals("register")
                        && method1.getParameterCount() == 2
                        && method1.getParameterTypes()[0].isInstance(var1)
                        && method1.getParameterTypes()[1].isAssignableFrom((Class<?>)var2x)) {
                        return method1;
                     }
                  }

                  return NONE;
               }
            );
            if (method != NONE) {
               method.invoke(var0, var1, var2);
            }
         } catch (Throwable throwable) {
         }
      }
   }

   private static Class<?> pipelineType() {
      if (pipeLooked) {
         return pipeType;
      } else {
         pipeLooked = true;

         try {
            for (Method method : GuiGraphicsExtractor.class.getMethods()) {
               Class[] aclass = method.getParameterTypes();
               if (method.getName().equals("blit") && aclass.length >= 2 && aclass[1].getName().endsWith("Identifier") && !aclass[0].isPrimitive()) {
                  pipeType = aclass[0];
                  break;
               }
            }
         } catch (Throwable throwable) {
         }

         return pipeType;
      }
   }

   private static Class<?> pipeHolder(String var0) {
      String[] astring = new String[]{
         "net.minecraft.client.renderer.RenderPipelines",
         "net.minecraft.client.gui.render.GuiPipeline",
         "net.minecraft.client.gui.GuiPipeline",
         "net.minecraft.client.renderer.GuiPipeline",
         "com.mojang.blaze3d.pipeline.GuiPipeline"
      };
      Class oclass = pipelineType();
      if (oclass != null && findPipeField(oclass, var0) != null) {
         return oclass;
      } else {
         for (String s : astring) {
            try {
               Class oclass1 = Class.forName(s);
               if (findPipeField(oclass1, var0) != null) {
                  return oclass1;
               }
            } catch (Throwable throwable) {
            }
         }

         return null;
      }
   }

   private static Field findPipeField(Class<?> var0, String var1) {
      String[] astring = new String[]{var1, var1.startsWith("GUI_") ? var1.substring(4) : "GUI_" + var1};

      for (String s : astring) {
         try {
            Field field = var0.getField(s);
            if (Modifier.isStatic(field.getModifiers())) {
               return field;
            }
         } catch (Throwable throwable) {
         }
      }

      return null;
   }

   public static Class<?> pipeClass(String var0) throws ClassNotFoundException {
      try {
         Class oclass = Class.forName(var0);
         if (findPipeField(oclass, "GUI_TEXTURED") != null) {
            return oclass;
         }
      } catch (Throwable throwable) {
      }

      Class oclass1 = pipeHolder("GUI_TEXTURED");
      return oclass1 != null ? oclass1 : Class.forName(var0);
   }

   public static Field pipeField(Class<?> var0, String var1) throws NoSuchFieldException {
      Field field = findPipeField(var0, var1);
      if (field != null) {
         return field;
      } else {
         Class oclass = pipeHolder(var1);
         if (oclass != null) {
            field = findPipeField(oclass, var1);
            if (field != null) {
               return field;
            }
         }

         return var0.getField(var1);
      }
   }

   public static RenderPipeline guiTextured() {
      try {
         Class oclass = pipeHolder("GUI_TEXTURED");
         if (oclass != null) {
            return (RenderPipeline)findPipeField(oclass, "GUI_TEXTURED").get(null);
         }
      } catch (Throwable throwable) {
      }

      return null;
   }

   public static void hudCall(Object var0, GuiGraphicsExtractor var1, Object var2) {
      if (var0 != null) {
         try {
            Method method = HUD_NEW.computeIfAbsent(var0.getClass(), var0x -> {
               for (Method method1 : var0x.getMethods()) {
                  if (method1.getName().equals("extractRenderState") && method1.getParameterCount() == 1) {
                     method1.setAccessible(true);
                     return method1;
                  }
               }

               for (Method method2 : var0x.getMethods()) {
                  if (method2.getName().equals("extractRenderState") && method2.getParameterCount() == 2) {
                     method2.setAccessible(true);
                     return method2;
                  }
               }

               return NONE;
            });
            if (method == NONE) {
               return;
            }

            if (method.getParameterCount() == 1) {
               method.invoke(var0, var1);
            } else {
               method.invoke(var0, var1, var2);
            }
         } catch (Throwable throwable) {
         }
      }
   }

   static boolean chatScreenOpen() {
      try {
         if (scrF == null) {
            Class oclass = Class.forName("net.minecraft.client.Minecraft");
            mcI = oclass.getMethod("getInstance").invoke(null);
            scrF = oclass.getField("screen");
         }

         Object object = scrF.get(mcI);
         return object != null && object.getClass().getName().contains("ChatScreen");
      } catch (Throwable throwable) {
         return false;
      }
   }

   public static int chatBg(int var0) {
      if ((var0 & 16777215) != 0) {
         return var0;
      } else if (chatScreenOpen()) {
         return 0;
      } else {
         int i = var0 >>> 24;
         i = Math.min(255, Math.round(i * 1.4F));
         return i << 24;
      }
   }

   public static void hdrBorder(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2 - 1, var3, var2, -3618357);
      var0.fill(var1, var2, var3, var2 + 2, -10987943);
      var0.fill(var1, var2 + 2, var3, var2 + 3, -16382458);
   }

   public static void inOuter(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var3, var4, -1);
   }

   public static void inHi(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var3, var4, -12172218);
   }

   public static void inBody(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1 - 1, var2, var3 + 1, var4, -10592674);
   }

   public static void btnFace(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var3, var4, var5);
      if (var3 - var1 > 4) {
         var0.fill(var1, var2, var1 + 1, var4, -526345);
         var0.fill(var3 - 1, var2, var3, var4, -10132379);
      }
   }

   static void drawArt(GuiGraphicsExtractor var0, String[] var1, int[] var2, float var3, float var4, float var5) {
      var0.pose().pushMatrix();
      var0.pose().translate(var3, var4);
      var0.pose().scale(var5, var5);

      for (int i = 0; i < var1.length; i++) {
         String s = var1[i];
         int j = 0;

         while (j < s.length()) {
            char c0 = s.charAt(j);
            if (c0 == '.') {
               j++;
            } else {
               int k = j;

               while (k < s.length() && s.charAt(k) == c0) {
                  k++;
               }

               var0.fill(j, i, k, i + 1, var2[c0 - 'a']);
               j = k;
            }
         }
      }

      var0.pose().popMatrix();
   }

   public static void chatSend(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5) {
      try {
         float f = var4 / 24.0F;
         float f1 = 21.0F * f;
         float f2 = 18.0F * f;
         float f3 = var1 + (var3 - f1) / 2.0F;
         float f4 = var2 + (var4 - f2) / 2.0F + f;
         drawArt(var0, SEND, SEND_P, Math.round(f3 * 2.0F) / 2.0F, Math.round(f4 * 2.0F) / 2.0F, f);
      } catch (Throwable throwable) {
      }
   }

   static double gs(GuiGraphicsExtractor var0) {
      double d0 = guiScale();
      if (d0 <= 0.0) {
         d0 = 1.0;
      }

      return d0 * Math.abs(var0.pose().m00());
   }

   static int winH() {
      try {
         if (!init) {
            setup();
         }

         Object object = getWindow.invoke(mc);
         if (winHeight == null) {
            winHeight = object.getClass().getMethod("getHeight");
         }

         return ((Number)winHeight.invoke(object)).intValue();
      } catch (Throwable throwable) {
         return 1080;
      }
   }

   static int bu() {
      return Math.max(1, (int)Math.round(4.0 * winH() / 1080.0));
   }

   static void px(GuiGraphicsExtractor var0, TogHover.PxPainter var1) {
      double d0 = gs(var0);
      var0.pose().pushMatrix();
      var0.pose().scale((float)(1.0 / d0), (float)(1.0 / d0));

      try {
         var1.paint(new TogHover.PxG(var0, d0));
      } finally {
         var0.pose().popMatrix();
      }
   }

   public static void flatBevel(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      int i;
      int j;
      int k;
      boolean flag;
      if (var5 == -9649335) {
         i = -10248878;
         j = -11562691;
         k = -14856941;
         flag = true;
      } else if (var5 == -9605520) {
         i = -9868950;
         j = -12698049;
         k = -12698049;
         flag = false;
      } else {
         i = -1249810;
         j = -1842203;
         k = -10987430;
         flag = true;
      }

      int l = bu();
      px(var0, var9x -> {
         int i1 = var9x.X(var1);
         int j1 = var9x.X(var2);
         int k1 = var9x.X(var3);
         int l1 = var9x.X(var4);
         int i2 = flag ? 2 * l : 0;
         var9x.f(i1, l1 - i2, k1, l1, k);
         var9x.f(i1, l1 - i2 - l, k1, l1 - i2, j);
         var9x.f(k1 - l, j1, k1, l1 - i2, j);
         var9x.f(i1, j1, k1 - l, j1 + l, i);
         var9x.f(i1, j1, i1 + l, l1 - i2 - l, i);
      });
   }

   public static float flatText(Object var0) {
      try {
         double d0 = guiScale();
         if (d0 <= 0.0) {
            d0 = 1.0;
         }

         int i = Math.max(1, (int)Math.round(2.75 * winH() / 1080.0));
         return (float)(i / d0);
      } catch (Throwable throwable) {
         return 1.0F;
      }
   }

   public static int importMargin(Object var0) {
      try {
         int i = var0.getClass().getField("width").getInt(var0);
         return Math.round(i * 0.0396F);
      } catch (Throwable throwable) {
         return 8;
      }
   }

   static void worldPanel(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6, boolean var7) {
      int i = bu();
      px(var0, var8x -> {
         int j = Math.max(1, (int)Math.round(var8x.G));
         int k = Math.max(0, i - j);
         int l = var8x.X(var1);
         int i1 = var8x.X(var2);
         int j1 = var8x.X(var1 + var3);
         int k1 = var8x.X(var2 + var4);
         var8x.f(var6 ? l - k : l, i1, var7 ? j1 + k : j1, k1 + k, -14803425);
         int l1 = var6 ? l + j : l;
         int i2 = var7 ? j1 - j : j1;
         int j2 = i1 + k;
         int k2 = k1 - j;
         var8x.f(l1, j2, i2, k2, var5 ? -10724001 : -12039862);
         var8x.f(l1, j2, i2, j2 + i, -10855588);
         var8x.f(l1, j2, l1 + i, k2, -10855588);
         var8x.f(i2 - i, j2 + i, i2, k2, -13487308);
         var8x.f(l1 + i, k2 - i, i2, k2, -13487308);
      });
   }

   public static void tileInfo(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5) {
      worldPanel(var0, var1, var2, var3, var4, var5, true, false);
   }

   public static void tileEdit(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5) {
      worldPanel(var0, var1, var2, var3, var4, var5, false, true);
   }

   public static void cardOuter(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      int i = bu();
      px(var0, var6x -> {
         int j = Math.max(1, (int)Math.round(var6x.G));
         int k = Math.max(0, i - j);
         int l = var6x.X(var1 + 1);
         int i1 = var6x.X(var2 + 1);
         int j1 = var6x.X(var3 - 1);
         int k1 = var6x.X(var4);
         var6x.f(l - k, i1 - k, j1 + k, k1, var5);
      });
   }

   public static void cardLabel(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      int i = bu();
      px(var0, var5x -> {
         int j = var5x.X(var1);
         int k = var5x.X(var2);
         int l = var5x.X(var3);
         int i1 = var5x.X(var4);
         var5x.f(j, k, l, i1, -14803425);
         var5x.f(j, k + i, l - i, i1, -13553101);
      });
   }

   static void bedrockPencil(GuiGraphicsExtractor var0, float var1, float var2, float var3, int var4) {
      int i = bu();
      px(var0, var5x -> {
         int j = var5x.X(var1 + var3 / 2.0F);
         int k = var5x.X(var2 + var3 / 2.0F);
         int l = j - 5 * i;
         int i1 = k - 5 * i;

         for (int j1 = 0; j1 < 10; j1++) {
            for (int k1 = 0; k1 < 10; k1++) {
               if (BPENCIL[j1].charAt(k1) != '.') {
                  var5x.f(l + k1 * i, i1 + j1 * i, l + (k1 + 1) * i, i1 + (j1 + 1) * i, var4);
               }
            }
         }
      });
   }

   static void bedrockImport(GuiGraphicsExtractor var0, float var1, float var2, float var3, int var4) {
      int i = bu();
      px(var0, var5x -> {
         int j = var5x.X(var1 + var3);
         int k = var5x.X(var2 + var3 / 2.0F);
         int l = j - 9 * i;
         int i1 = k - 5 * i;

         for (int j1 = 0; j1 < 10; j1++) {
            for (int k1 = 0; k1 < 9; k1++) {
               if (BIMPORT[j1].charAt(k1) != '.') {
                  var5x.f(l + k1 * i, i1 + j1 * i, l + (k1 + 1) * i, i1 + (j1 + 1) * i, var4);
               }
            }
         }
      });
   }

   private static void keepHcState(int var0, int var1) {
      try {
         long i = (long)var0 << 40 ^ 503316480L ^ var1 & 16777215L;
         if (hcKey != null && hcKey != i) {
            if (tstateF == null) {
               tstateF = Class.forName("dev.bedrockui.menu.KxPatch").getDeclaredField("TSTATE");
               tstateF.setAccessible(true);
            }

            Map map = (Map)tstateF.get(null);
            Object object = map.get(hcKey);
            if (object != null) {
               map.remove(hcKey);
               map.put(i, object);
            }
         }

         hcKey = i;
      } catch (Throwable throwable) {
      }
   }

   public static boolean formToggle(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6, boolean var7) {
      if (var7) {
         keepHcState(var1, var2);
      }

      hcKnob = var7;

      try {
         ZToggle.draw(var0, var1, var2, var3, var4, var5, var6);
      } finally {
         hcKnob = false;
      }

      return false;
   }

   private static void arts() throws Exception {
      if (zArtOn0 == null) {
         if (!init) {
            setup();
         }

         Class oclass = Class.forName("dev.bedrockui.menu.ZToggle");
         Class oclass1 = Class.forName("dev.bedrockui.menu.KxPatch");
         zArtOn0 = strs(oclass, "ART_ON");
         zArtOff0 = strs(oclass, "ART_OFF");
         kArtOn0 = strs(oclass1, "T_ART_ON");
         kArtOff0 = strs(oclass1, "T_ART_OFF");
      }
   }

   private static String[] hcArt(String[] var0, int var1, int var2) {
      String[] astring = HC_ART.get(var0);
      if (astring != null && astring.length == var0.length && astring[0].length() == var0[0].length() + 0 && HC_ART_LEN == var2) {
         return astring;
      } else {
         astring = (String[])var0.clone();
         char c0 = (char)(97 + var2);
         char c1 = (char)(97 + var2 + 1);

         for (int i = 0; i < HEART.length; i++) {
            char[] achar = astring[2 + i].toCharArray();

            for (int j = 0; j < HEART[i].length(); j++) {
               char c2 = HEART[i].charAt(j);
               int k = var1 + 2 + j;
               if (k < achar.length) {
                  if (c2 == 'D') {
                     achar[k] = c0;
                  } else if (c2 == 'H') {
                     achar[k] = c1;
                  }
               }
            }

            astring[2 + i] = new String(achar);
         }

         HC_ART.put(var0, astring);
         HC_ART_LEN = var2;
         return astring;
      }
   }

   private static int[] hcPal(int[] var0) {
      int[] aint = Arrays.copyOf(var0, var0.length + 2);
      aint[var0.length] = -10921893;
      aint[var0.length + 1] = -7434864;
      return aint;
   }

   public static String[] zArtOn() {
      try {
         arts();
         return hcKnob ? hcArt(zArtOn0, 14, zOn.length) : zArtOn0;
      } catch (Throwable throwable) {
         return zArtOn0;
      }
   }

   public static String[] zArtOff() {
      try {
         arts();
         return hcKnob ? hcArt(zArtOff0, 0, zOff.length) : zArtOff0;
      } catch (Throwable throwable) {
         return zArtOff0;
      }
   }

   public static int[] zPalOn() {
      try {
         arts();
         return hcKnob ? hcPal(zOn) : zOn;
      } catch (Throwable throwable) {
         return zOn;
      }
   }

   public static int[] zPalOff() {
      try {
         arts();
         return hcKnob ? hcPal(zOff) : zOff;
      } catch (Throwable throwable) {
         return zOff;
      }
   }

   public static String[] kArtOn() {
      try {
         arts();
         return hcKnob ? hcArt(kArtOn0, 14, kOn.length) : kArtOn0;
      } catch (Throwable throwable) {
         return kArtOn0;
      }
   }

   public static String[] kArtOff() {
      try {
         arts();
         return hcKnob ? hcArt(kArtOff0, 0, kOff.length) : kArtOff0;
      } catch (Throwable throwable) {
         return kArtOff0;
      }
   }

   public static int[] kPalOn() {
      try {
         arts();
         return hcKnob ? hcPal(kOn) : kOn;
      } catch (Throwable throwable) {
         return kOn;
      }
   }

   public static int[] kPalOff() {
      try {
         arts();
         return hcKnob ? hcPal(kOff) : kOff;
      } catch (Throwable throwable) {
         return kOff;
      }
   }

   public static void hcSet(Object var0, boolean var1) {
      try {
         if (setHc == null) {
            setHc = var0.getClass().getDeclaredMethod("setHardcore", boolean.class);
            setHc.setAccessible(true);
         }

         setHc.invoke(var0, var1);
      } catch (Throwable throwable1) {
         System.out.println("[Orevista] hardcore toggle: " + throwable1);
      }

      if (var1) {
         try {
            ZToasts.play("ui.hardcore");
         } catch (Throwable throwable) {
         }
      }
   }

   static int formUp() {
      double d0 = guiScale();
      if (d0 <= 0.0) {
         d0 = 1.0;
      }

      return Math.max(1, (int)Math.round(winH() / d0 / 270.0));
   }

   public static void nofill(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
   }

   public static void segLight(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      int i = formUp();
      int j = bu();
      boolean flag = var5 == -3749942;
      int k = flag ? -3092012 : -1249810;
      int l = flag ? -5131595 : -3092012;
      int i1 = flag ? -3749942 : -1842203;
      px(var0, var9x -> {
         int j1 = var9x.X(var1);
         int k1 = var9x.X(var3);
         int l1 = var9x.X(var2 - i);
         int i2 = var9x.X(var4 + 3 * i);
         var9x.f(j1 - j, l1, k1 + j, i2, -14803425);
         int j2 = l1 + j;
         int k2 = i2 - j;
         var9x.f(j1, k2 - 2 * j, k1, k2, -10987430);
         var9x.f(j1, k2 - 3 * j, k1, k2 - 2 * j, i1);
         var9x.f(k1 - j, j2, k1, k2 - 3 * j, i1);
         var9x.f(j1, j2, k1 - j, j2 + j, k);
         var9x.f(j1, j2 + j, j1 + j, k2 - 3 * j, k);
         var9x.f(j1 + j, j2 + j, k1 - j, k2 - 3 * j, l);
      });
   }

   public static void segGreen(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      int i = formUp();
      int j = bu();
      px(var0, var6x -> {
         int k = var6x.X(var1);
         int l = var6x.X(var3);
         int i1 = var6x.X(var2 - i);
         int j1 = var6x.X(var4 + i);
         var6x.f(k - j, i1, l + j, j1, -14803425);
         int k1 = i1 + j;
         int l1 = j1 - j;
         var6x.f(k, l1 - j, l, l1, -11562691);
         var6x.f(l - j, k1, l, l1 - j, -11562691);
         var6x.f(k, k1, l - j, k1 + j, -10248878);
         var6x.f(k, k1 + j, k + j, l1 - j, -10248878);
         var6x.f(k + j, k1 + j, l - j, l1 - j, -12810969);
      });
   }

   public static void segUnder(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      int i = formUp();
      int j = bu();
      px(var0, var6x -> {
         int k = var6x.X(var4 + i);
         var6x.f(var6x.X(var1), k - 2 * j, var6x.X(var3), k - j, var5);
      });
   }

   public static void formBevel(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (var5 != var6) {
         int i;
         int j;
         int k;
         if (var5 == -9649335) {
            i = -10248878;
            j = -11562691;
            k = -14856941;
         } else if (var5 == -526345) {
            i = -1249810;
            j = -1842203;
            k = -10987430;
         } else if (var5 == -9605520) {
            i = -9868950;
            j = -12698049;
            k = -13553101;
         } else {
            i = var5;
            j = var6;
            k = var6;
         }

         int l = bu();
         px(var0, var8x -> {
            int i1 = var8x.X(var1);
            int j1 = var8x.X(var2);
            int k1 = var8x.X(var3);
            int l1 = var8x.X(var4);
            var8x.f(i1, l1 - 2 * l, k1, l1, k);
            var8x.f(i1, l1 - 3 * l, k1, l1 - 2 * l, j);
            var8x.f(k1 - l, j1, k1, l1 - 2 * l, j);
            var8x.f(i1, j1, k1 - l, j1 + l, i);
            var8x.f(i1, j1 + l, i1 + l, l1 - 3 * l, i);
         });
      }
   }

   public static void fieldBorder(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      int i = bu();
      px(var0, var6x -> var6x.f(var6x.X(var1 + 1) - i, var6x.X(var2 + 1) - i, var6x.X(var3 - 1) + i, var6x.X(var4 - 1) + i, var5));
   }

   public static void fieldBody(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      int i = bu();
      px(var0, var6x -> {
         int j = var6x.X(var1);
         int k = var6x.X(var2);
         int l = var6x.X(var3);
         int i1 = var6x.X(var4);
         var6x.f(j, k, l, i1, var5);
         if (var5 == -13553101) {
            var6x.f(j, k, l, k + 2 * i, -14408667);
         }
      });
   }

   private static void formRefl(Object var0) throws Exception {
      if (fCx0 == null) {
         Class oclass = Class.forName("dev.bedrockui.menu.ZForm");
         fCx0 = oclass.getDeclaredField("cx0");
         fCx1 = oclass.getDeclaredField("cx1");
         fH = oclass.getDeclaredField("H");
         fTs = oclass.getDeclaredField("ts");
         mFont = oclass.getDeclaredMethod("font");

         for (AccessibleObject accessibleobject : new AccessibleObject[]{fCx0, fCx1, fH, fTs, mFont}) {
            accessibleobject.setAccessible(true);
         }
      }
   }

   public static int segDisabled(Object var0, GuiGraphicsExtractor var1, int var2, String[] var3, int var4, boolean var5, IntConsumer var6) {
      try {
         formRefl(var0);
         int i = fCx0.getInt(var0);
         int j = fCx1.getInt(var0);
         int k = fH.getInt(var0);
         float f = fTs.getFloat(var0);
         Font font = (Font)mFont.invoke(var0);
         float f1 = k / 270.0F;
         int l = Math.max(1, Math.round(f1));
         int i1 = var3.length;
         int j1 = var2 - l;
         int k1 = j1 + Math.round(30.0F * f1);
         int l1 = j - i - l * (i1 - 1);
         int i2 = bu();

         for (int j2 = 0; j2 < 2; j2++) {
            for (int k2 = 0; k2 < i1; k2++) {
               boolean flag = k2 == var4;
               if (j2 == 1 == flag) {
                  int l2 = i + k2 * (l1 / i1 + l);
                  int i3 = k2 == i1 - 1 ? j : l2 + l1 / i1;
                  px(var1, var6x -> {
                     int i4 = var6x.X(l2);
                     int j4 = var6x.X(i3);
                     int k4 = var6x.X(j1) + (flag ? 2 * i2 : 0);
                     int l4 = var6x.X(k1);
                     var6x.f(i4 - i2, k4, j4 + i2, l4, -10987430);
                     var6x.f(i4, k4 + i2, j4, l4 - i2, -5131595);
                     if (!flag) {
                        var6x.f(i4, l4 - 3 * i2, j4, l4 - i2, -7565936);
                     }
                  });
                  float f2;
                  float f3;
                  if (flag) {
                     int j3 = j1 + 2 * l;
                     f2 = j3 + 2 * l + (k1 - 2 * l - (j3 + 2 * l)) / 2;
                     f3 = k1 - j3 - 4 * l;
                  } else {
                     f2 = j1 + 2 * l + (k1 - 4 * l - (j1 + 2 * l)) / 2;
                     f3 = k1 - j1 - 6 * l;
                  }

                  ZText.boxLabel(var1, font, var3[k2], (l2 + i3) / 2.0F, f2, i3 - l2 - 8 * l, f3, f, -10987430);
                  if (flag) {
                     int l3 = Math.round(24.0F * f1);
                     int k3 = (l2 + i3) / 2 - l3 / 2;
                     px(var1, var4x -> {
                        int i4 = var4x.X(k1);
                        var4x.f(var4x.X(k3), i4 - 2 * i2, var4x.X(k3 + l3), i4 - i2, -10987430);
                     });
                  }
               }
            }
         }

         return k1 - l;
      } catch (Throwable throwable) {
         System.out.println("[Orevista] disabled segments: " + throwable);
         return var2 + 40;
      }
   }

   public static int hcLabel(Object var0, GuiGraphicsExtractor var1, String var2, int var3, int var4) {
      try {
         if (mHard == null) {
            mHard = var0.getClass().getDeclaredMethod("hardcore");
            mHard.setAccessible(true);
         }

         if (mLabel == null) {
            mLabel = Class.forName("dev.bedrockui.menu.ZForm").getDeclaredMethod("label", GuiGraphicsExtractor.class, String.class, int.class, int.class);
            mLabel.setAccessible(true);
         }

         boolean flag = (Boolean)mHard.invoke(var0);
         return (Integer)mLabel.invoke(var0, var1, var2, var3, flag ? -3092012 : var4);
      } catch (Throwable throwable) {
         return var3;
      }
   }

   private static int hcCol(char var0) {
      switch (var0) {
         case 'D':
            return 5836810;
         case 'M':
            return 11217184;
         case 'P':
            return 15636086;
         case 'R':
            return 15152937;
         case 'W':
            return 16777214;
         case 'e':
            return 15094828;
         case 'o':
            return 2039067;
         default:
            return 0;
      }
   }

   private static int lerp(int var0, int var1, float var2) {
      int i = Math.round((var0 >> 16 & 0xFF) + ((var1 >> 16 & 0xFF) - (var0 >> 16 & 0xFF)) * var2);
      int j = Math.round((var0 >> 8 & 0xFF) + ((var1 >> 8 & 0xFF) - (var0 >> 8 & 0xFF)) * var2);
      int k = Math.round((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var2);
      return 0xFF000000 | i << 16 | j << 8 | k;
   }

   public static void hcHeartPulse(GuiGraphicsExtractor var0, float var1, float var2, float var3) {
      long i = System.nanoTime();
      if (i - hcPulseLast > 200000000L) {
         hcPulseT0 = i;
      }

      hcPulseLast = i;
      double d0 = (i - hcPulseT0) / 1.0E9 % 2.24;
      byte b0;
      if (d0 < 0.8) {
         b0 = 0;
      } else if (d0 < 0.94) {
         b0 = 1;
      } else if (d0 < 1.1) {
         b0 = 2;
      } else if (d0 < 1.9) {
         b0 = 3;
      } else if (d0 < 2.07) {
         b0 = 2;
      } else {
         b0 = 1;
      }

      int[] aint = HC_FRAMES[b0];
      px(var0, var4x -> {
         int j = Math.max(1, (int)Math.round(var3 * var4x.G / 11.25));
         int k = var4x.X(var1 + var3 / 15.0F);
         int l = var4x.X(var2 + var3 / 15.0F);

         for (int i1 = 0; i1 < 81; i1++) {
            int j1 = aint[i1];
            if (j1 != 0) {
               int k1 = i1 / 9;
               int l1 = i1 % 9;
               var4x.f(k + l1 * j, l + k1 * j, k + (l1 + 1) * j, l + (k1 + 1) * j, j1);
            }
         }
      });
   }

   private static String titleKey(Object var0) {
      try {
         Object object = var0.getClass().getMethod("getTitle").invoke(var0);
         if (object == null) {
            return "";
         } else {
            Object object1 = object.getClass().getMethod("getContents").invoke(object);
            if (object1 != null) {
               try {
                  return String.valueOf(object1.getClass().getMethod("getKey").invoke(object1));
               } catch (NoSuchMethodException nosuchmethodexception1) {
                  try {
                     return String.valueOf(object1.getClass().getMethod("key").invoke(object1));
                  } catch (NoSuchMethodException nosuchmethodexception) {
                  }
               }
            }

            return String.valueOf(object.getClass().getMethod("getString").invoke(object));
         }
      } catch (Throwable throwable) {
         return "";
      }
   }

   private static void later(Runnable var0) {
      try {
         Class oclass = Class.forName("net.minecraft.client.Minecraft");
         Object object = oclass.getMethod("getInstance").invoke(null);
         oclass.getMethod("execute", Runnable.class).invoke(object, var0);
      } catch (Throwable throwable) {
         var0.run();
      }
   }

   public static boolean skipExperimental(Object var0) {
      if (var0 == null) {
         return false;
      } else {
         try {
            String s = var0.getClass().getName();
            boolean flag = s.endsWith("BackupConfirmScreen");
            boolean flag1 = s.endsWith(".ConfirmScreen");
            if (!flag && !flag1) {
               return false;
            }

            String s1 = titleKey(var0).toLowerCase(Locale.ROOT);
            if (!s1.contains("experimental")) {
               return false;
            }

            for (Class oclass = var0.getClass(); oclass != null && oclass != Object.class; oclass = oclass.getSuperclass()) {
               for (Field field : oclass.getDeclaredFields()) {
                  if (!Modifier.isStatic(field.getModifiers())) {
                     Class oclass1 = field.getType();
                     if (oclass1.isInterface()) {
                        field.setAccessible(true);
                        Object object = field.get(var0);
                        if (object != null) {
                           if (flag) {
                              for (Method method1 : oclass1.getMethods()) {
                                 if (method1.getParameterCount() == 2
                                    && method1.getParameterTypes()[0] == boolean.class
                                    && method1.getParameterTypes()[1] == boolean.class) {
                                    later(() -> {
                                       try {
                                          method1.invoke(object, false, false);
                                       } catch (Throwable throwable1) {
                                          System.out.println("[Orevista] experimental skip: " + throwable1);
                                       }
                                    });
                                    System.out.println("[Orevista] skipped experimental-settings warning (" + s1 + ")");
                                    return true;
                                 }
                              }
                           } else {
                              for (Method method : oclass1.getMethods()) {
                                 if (method.getName().equals("accept") && method.getParameterCount() == 1 && method.getParameterTypes()[0] == boolean.class) {
                                    later(() -> {
                                       try {
                                          method.invoke(object, true);
                                       } catch (Throwable throwable1) {
                                          System.out.println("[Orevista] experimental skip: " + throwable1);
                                       }
                                    });
                                    System.out.println("[Orevista] skipped experimental-settings warning (" + s1 + ")");
                                    return true;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         } catch (Throwable throwable) {
            System.out.println("[Orevista] experimental skip failed: " + throwable);
         }

         return false;
      }
   }

   private static Object currentScreen() {
      try {
         if (mcObj == null) {
            Class oclass = Class.forName("net.minecraft.client.Minecraft");
            mcObj = oclass.getMethod("getInstance").invoke(null);
         }

         if (guiScreenM == null && mcScreenF == null) {
            try {
               guiF = mcObj.getClass().getField("gui");
               guiScreenM = guiF.getType().getMethod("screen");
            } catch (Throwable throwable) {
               mcScreenF = mcObj.getClass().getField("screen");
            }
         }

         return guiScreenM != null ? guiScreenM.invoke(guiF.get(mcObj)) : mcScreenF.get(mcObj);
      } catch (Throwable throwable1) {
         return NO_SCREEN_INFO;
      }
   }

   public static float pausePop(Screen var0) {
      try {
         ZPause zpause = (ZPause)var0;
         if (zpause.closing()) {
            float f4 = zpause.closeAlpha();
            return f4 * f4;
         } else {
            long i = System.nanoTime();
            long j = animNanos();
            long[] along = POP_T.get(var0);
            if (along == null || i - along[1] > 500000000L) {
               along = new long[]{j, i};
               POP_T.put(var0, along);
            }

            along[1] = i;
            Object object = currentScreen();
            if (object != NO_SCREEN_INFO && object != var0) {
               return 0.0F;
            } else {
               float f = Math.min(1.0F, (float)(j - along[0]) / 5.6E8F);
               float f1 = 1.2F;
               float f2 = f1 + 1.0F;
               float f3 = f - 1.0F;
               return 1.0F + f2 * f3 * f3 * f3 + f1 * f3 * f3;
            }
         }
      } catch (Throwable throwable) {
         return ZAnim.pop(var0);
      }
   }

   public static boolean debugOpen() {
      try {
         if (!init) {
            setup();
         }

         if (!dbgLooked) {
            dbgLooked = true;

            for (Method method : mcClass.getMethods()) {
               if (method.getName().equals("getDebugOverlay") && method.getParameterCount() == 0) {
                  dbgGet = method;
                  break;
               }
            }

            if (dbgGet != null) {
               for (Method method1 : dbgGet.getReturnType().getMethods()) {
                  if (method1.getName().equals("showDebugScreen") && method1.getParameterCount() == 0) {
                     dbgShow = method1;
                     break;
                  }
               }
            }
         }

         return dbgGet != null && dbgShow != null ? Boolean.TRUE.equals(dbgShow.invoke(dbgGet.invoke(mc))) : false;
      } catch (Throwable throwable) {
         return false;
      }
   }

   public static float dollCy(Object var0, float var1) {
      try {
         if (dollY0 == null || dollScaleF == null) {
            Class oclass = var0.getClass();
            dollY0 = oclass.getDeclaredField("dollY0");
            dollY0.setAccessible(true);
            dollY1 = oclass.getDeclaredField("dollY1");
            dollY1.setAccessible(true);
            dollScaleF = oclass.getDeclaredField("dollScale");
            dollScaleF.setAccessible(true);
         }

         int l = dollY0.getInt(var0);
         int i = dollY1.getInt(var0);
         int j = dollScaleF.getInt(var0);
         float f = (l + i) / 2.0F;
         int k = Math.max(1, Math.round(j * var1));
         float f1 = 1.8F;

         try {
            Class oclass1 = Class.forName("net.minecraft.client.Minecraft");
            Object object = oclass1.getMethod("getInstance").invoke(null);
            Object object1 = oclass1.getField("player").get(object);
            if (object1 != null) {
               f1 = ((Number)object1.getClass().getMethod("getBbHeight").invoke(object1)).floatValue();
            }
         } catch (Throwable throwable1) {
         }

         return f + (f1 / 2.0F + 0.0625F) * (j - k);
      } catch (Throwable throwable2) {
         if (!dollWarned) {
            dollWarned = true;
            System.out.println("[Orevista] pause doll anchor failed: " + throwable2);
         }

         try {
            return (dollY0.getInt(var0) + dollY1.getInt(var0)) / 2.0F;
         } catch (Throwable throwable) {
            return 0.0F;
         }
      }
   }

   private static int btnColor(char var0, boolean var1) {
      switch (var0) {
         case '#':
            return -11776948;
         case 'B':
            return -15527149;
         case 'S':
            return -10132379;
         case 'W':
            return -526345;
         case 'a':
            return -65794;
         case 'b':
            return -4145216;
         case 'c':
            return -10922151;
         default:
            return var1 ? -2302756 : -3750202;
      }
   }

   private static void popButton(GuiGraphicsExtractor var0, double var1, int var3, double var4, double var6, String[] var8, boolean var9) {
      if (!(var6 <= 0.0)) {
         Matrix3x2fStack matrix3x2fstack = var0.pose();
         double d0 = guiScale() * Math.abs(matrix3x2fstack.m00());
         double d1 = var6;
         if (d0 > 0.0) {
            d1 = Math.max(1L, Math.round(var6 * d0)) / d0;
         }

         double d2 = var3 == 0 ? var1 : var1 - 17.0 * d1;
         double d3 = var4 - 17.0 * d1 / 2.0;
         if (d0 > 0.0) {
            d2 = Math.round(d2 * d0) / d0;
            d3 = Math.round(d3 * d0) / d0;
         }

         matrix3x2fstack.pushMatrix();

         try {
            matrix3x2fstack.translate((float)d2, (float)d3);
            matrix3x2fstack.scale((float)d1, (float)d1);

            for (int i = 0; i < 17; i++) {
               String s = var8[i];
               int j = 0;

               while (j < 17) {
                  char c0 = s.charAt(j);
                  int k = j + 1;

                  while (k < 17 && s.charAt(k) == c0) {
                     k++;
                  }

                  var0.fill(j, i, k, i + 1, btnColor(c0, var9));
                  j = k;
               }
            }
         } finally {
            matrix3x2fstack.popMatrix();
         }
      }
   }

   public static void storeSearchBtn(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      double d0 = var4 - var2 + 2;
      popButton(var0, var3, 1, (var2 + var4) / 2.0, d0 / 15.0, BTN_SEARCH, var5 == -2039584);
   }

   public static void noEdge(Object var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, int var6, boolean var7) {
   }

   public static void noStrip(Object var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, int var6, boolean var7, int var8) {
   }

   public static void noGlyph(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4) {
   }

   public static void noFill(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
   }

   public static void coinPlus(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      double d0 = var4 - var2;
      popButton(var0, var1, 0, (var2 + var4) / 2.0, d0 / 13.0, BTN_PLUS, false);
   }

   public static int backN(int var0, int var1) {
      backUnit = Math.max(0.25F, var1 / 4.0F);
      return 1;
   }

   public static void backFill(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      backAt(var0, var1, var2 + 1, backUnit, var5);
   }

   public static void sideIcon(Object var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5) {
      if (var2 >= 0 && var2 < SIDE.length && var5 > 0) {
         String[] astring = SIDE[var2];
         Matrix3x2fStack matrix3x2fstack = var1.pose();
         matrix3x2fstack.pushMatrix();

         try {
            matrix3x2fstack.translate(var3, var4);
            matrix3x2fstack.scale(var5 / 12.0F, var5 / 12.0F);

            for (int i = 0; i < 12; i++) {
               String s = astring[i];
               int j = 0;

               while (j < 12) {
                  char c0 = s.charAt(j);
                  int k = j + 1;

                  while (k < 12 && s.charAt(k) == c0) {
                     k++;
                  }

                  var1.fill(j, i, k, i + 1, SIDE_PAL[c0 - '0']);
                  j = k;
               }
            }
         } finally {
            matrix3x2fstack.popMatrix();
         }
      }
   }

   public static void social(GuiGraphicsExtractor var0, int[] var1, float var2, float var3, float var4) {
      if (!(var4 <= 0.0F)) {
         int i = var1 != null && var1.length > 0 ? var1[0] : -13948117;
         Matrix3x2fStack matrix3x2fstack = var0.pose();
         matrix3x2fstack.pushMatrix();

         try {
            double d0 = var4 / 9.0;
            double d1 = guiScale() * Math.abs(matrix3x2fstack.m00());
            if (d1 > 0.0) {
               d0 = Math.max(1L, Math.round(d0 * d1)) / d1;
            }

            double d2 = 13.0 * d0;
            double d3 = 11.0 * d0;
            double d4 = var2 + var4 - d2;
            double d5 = var3 + var4 / 2.0 - d3 / 2.0;
            if (d1 > 0.0) {
               d4 = Math.round(d4 * d1) / d1;
               d5 = Math.round(d5 * d1) / d1;
            }

            matrix3x2fstack.translate((float)d4, (float)d5);
            matrix3x2fstack.scale((float)d0, (float)d0);

            for (int j = 0; j < SOCIAL.length; j++) {
               String s = SOCIAL[j];
               int k = 0;

               while (k < s.length()) {
                  if (s.charAt(k) == '.') {
                     k++;
                  } else {
                     int l = k + 1;

                     while (l < s.length() && s.charAt(l) != '.') {
                        l++;
                     }

                     var0.fill(k, j, l, j + 1, i);
                     k = l;
                  }
               }
            }
         } finally {
            matrix3x2fstack.popMatrix();
         }
      }
   }

   public static void socialDivider(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      int i = Math.max(1, var3 - var1);
      var0.fill(var1, var2, var1 + i, var4, -6184283);
      var0.fill(var1 + i, var2, var1 + 2 * i, var4, -1);
   }

   public static void searchGlyph(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4) {
      if (var3 > 0) {
         Matrix3x2fStack matrix3x2fstack = var0.pose();
         matrix3x2fstack.pushMatrix();

         try {
            double d0 = var3 / 9.0;
            double d1 = guiScale() * Math.abs(matrix3x2fstack.m00());
            if (d1 > 0.0) {
               d0 = Math.max(1L, Math.round(d0 * d1)) / d1;
            }

            double d2 = var1;
            double d3 = var2 + d0;
            if (d1 > 0.0) {
               d2 = Math.round(d2 * d1) / d1;
               d3 = Math.round(d3 * d1) / d1;
            }

            matrix3x2fstack.translate((float)d2, (float)d3);
            matrix3x2fstack.scale((float)d0, (float)d0);

            for (int i = 0; i < 7; i++) {
               String s = QGLYPH[i];
               int j = 0;

               while (j < 7) {
                  if (s.charAt(j) != '#') {
                     j++;
                  } else {
                     int k = j + 1;

                     while (k < 7 && s.charAt(k) == '#') {
                        k++;
                     }

                     var0.fill(j, i, k, i + 1, -3750202);
                     j = k;
                  }
               }
            }
         } finally {
            matrix3x2fstack.popMatrix();
         }
      }
   }

   private static int[] ints(Class<?> var0, String var1) throws Exception {
      Field field = var0.getDeclaredField(var1);
      field.setAccessible(true);
      return (int[])field.get(null);
   }

   private static String[] strs(Class<?> var0, String var1) throws Exception {
      Field field = var0.getDeclaredField(var1);
      field.setAccessible(true);
      return (String[])field.get(null);
   }

   private static void setup() throws Exception {
      init = true;
      Class oclass = Class.forName("dev.bedrockui.menu.ZToggle");
      Class oclass1 = Class.forName("dev.bedrockui.menu.KxPatch");
      zOff = ints(oclass, "PAL_OFF");
      zOn = ints(oclass, "PAL_ON");
      kOff = ints(oclass1, "T_PAL_OFF");
      kOn = ints(oclass1, "T_PAL_ON");
      String[] astring = strs(oclass, "ART_OFF");
      String[] astring1 = strs(oclass1, "T_ART_OFF");

      for (int i = 0; i < 16; i++) {
         astring[i] = ART_OFF[i];
         astring1[i] = ART_OFF[i];
      }

      mcClass = Class.forName("net.minecraft.client.Minecraft");
      mc = mcClass.getMethod("getInstance").invoke(null);
      mouseField = mcClass.getField("mouseHandler");
      Class oclass2 = mouseField.getType();
      xpos = oclass2.getMethod("xpos");
      ypos = oclass2.getMethod("ypos");
      getWindow = mcClass.getMethod("getWindow");
   }

   private static double guiScale() {
      try {
         if (!init) {
            setup();
         }

         Object object = getWindow.invoke(mc);
         if (guiScale == null) {
            guiScale = object.getClass().getMethod("getGuiScale");
         }

         return ((Number)guiScale.invoke(object)).doubleValue();
      } catch (Throwable throwable) {
         return 0.0;
      }
   }

   public static void begin(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4) {
      apply(var1, var2, var3, var4);
      Matrix3x2fStack matrix3x2fstack = var0.pose();
      matrix3x2fstack.pushMatrix();

      try {
         float f = var3 - var1;
         float f1 = var4 - var2;
         double d0 = Math.min(f / 30.0, f1 / 16.0);
         if (d0 <= 0.0) {
            d0 = 1.0;
         }

         double d1 = guiScale() * Math.abs(matrix3x2fstack.m00());
         if (d1 > 0.0) {
            long i = Math.max(1L, Math.round(d0 * d1));
            d0 = i / d1;
         }

         double d3 = (f - 30.0 * d0) / 2.0;
         double d2 = (f1 - 16.0 * d0) / 2.0;
         if (d1 > 0.0) {
            d3 = Math.round(d3 * d1) / d1;
            d2 = Math.round(d2 * d1) / d1;
         }

         matrix3x2fstack.translate((float)(var1 + d3), (float)(var2 + d2));
         matrix3x2fstack.scale((float)d0, (float)d0);
         matrix3x2fstack.translate(-var1, -var2);
      } catch (Throwable throwable) {
      }
   }

   public static void end(GuiGraphicsExtractor var0) {
      var0.pose().popMatrix();
   }

   public static boolean gate(String var0) {
      return ZPrefs.bedrockTextures || var0 != null && var0.startsWith("orevista");
   }

   public static void apply(int var0, int var1, int var2, int var3) {
      if (!broken) {
         try {
            if (!init) {
               setup();
            }

            boolean flag = false;
            Object object = mouseField.get(mc);
            Object object1 = getWindow.invoke(mc);
            if (guiScale == null) {
               guiScale = object1.getClass().getMethod("getGuiScale");
            }

            double d0 = ((Number)guiScale.invoke(object1)).doubleValue();
            if (d0 <= 0.0) {
               d0 = 1.0;
            }

            double d1 = ((Number)xpos.invoke(object)).doubleValue() / d0;
            double d2 = ((Number)ypos.invoke(object)).doubleValue() / d0;
            flag = d1 >= var0 && d1 < var2 && d2 >= var1 && d2 < var3;
            int[] aint = flag ? HOVER : NORMAL;
            System.arraycopy(aint, 0, zOff, 0, 11);
            System.arraycopy(aint, 0, kOff, 0, 11);

            for (int i = 2; i <= 5; i++) {
               int j = i == 2 ? aint[2] : (i == 3 ? aint[3] : (i == 4 ? aint[4] : aint[5]));
               zOn[i] = j;
               kOn[i] = j;
            }
         } catch (Throwable throwable) {
            broken = true;
         }
      }
   }

   public static int slider(Object var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, double var6, DoubleConsumer var8) {
      int i = bu();
      double d0 = gs(var1);
      double d1 = Math.max(0.0, Math.min(1.0, Double.isNaN(var6) ? 0.0 : var6));
      double d2 = 16.0 * i / d0;
      boolean flag = false;

      try {
         ZForm zform = (ZForm)var0;
         double d3 = var2 + (var4 - d2) * d1;
         double d4 = var3 + var5 / 2.0;
         flag = zform.mx >= d3 && zform.mx < d3 + d2 && zform.my >= d4 - d2 / 2.0 && zform.my < d4 + d2 / 2.0;
         if (dragSliderF == null) {
            dragSliderF = ZForm.class.getDeclaredField("dragSlider");
            dragSliderF.setAccessible(true);
         }

         Object object = dragSliderF.get(var0);
         if (object != null && object == var8) {
            flag = true;
         }
      } catch (Throwable throwable) {
      }

      boolean flag1 = flag;
      px(var1, var8x -> {
         int j = var8x.X(var2);
         int k = var8x.X(var2 + var4);
         int l = var8x.X(var3 + var5 / 2.0);
         int i1 = 16 * i;
         int j1 = j + (int)Math.round((k - j - i1) * d1);
         int k1 = l - 3 * i;
         int l1 = l + 3 * i;
         var8x.f(j, k1, k, l1, -14803426);
         int i2 = j + i;
         int j2 = j1 + i;
         if (j2 > i2) {
            var8x.f(i2, k1 + i, j2, l1 - i, -12811227);
            var8x.f(i2, k1 + i, j2, k1 + 2 * i, -10183854);
            var8x.f(i2, k1 + i, i2 + i, l1 - i, -10183854);
            var8x.f(i2 + i, l1 - 2 * i, j2, l1 - i, -11759305);
         }

         int k2 = j1 + i1 - i;
         int l2 = k - i;
         if (l2 > k2) {
            var8x.f(k2, k1 + i, l2, l1 - i, -7697522);
            var8x.f(k2, k1 + i, l2, k1 + 2 * i, -5987164);
            var8x.f(k2, l1 - 2 * i, l2, l1 - i, -6908007);
            var8x.f(l2 - i, k1 + i, l2, l1 - i, -6776935);
         }

         int i3 = l - 8 * i;
         var8x.f(j1, i3, j1 + i1, i3 + i1, -14803426);
         int j3 = j1 + i;
         int k3 = j1 + i1 - i;
         var8x.f(j3, l + 5 * i, k3, l + 7 * i, -10987432);
         var8x.f(j3, l - 7 * i, k3, l + 5 * i, flag1 ? -5066062 : -3157805);
         var8x.f(j3, l - 7 * i, k3, l - 6 * i, flag1 ? -1052689 : -1250068);
         var8x.f(j3, l - 7 * i, j3 + i, l + 5 * i, -1381394);
         var8x.f(k3 - i, l - 7 * i, k3, l + 5 * i, -1842459);
         var8x.f(j3 + i, l + 4 * i, k3 - i, l + 5 * i, -1973531);
      });
      return Math.max(1, (int)Math.round(d2));
   }

   public static List<?> infoHud(GuiGraphicsExtractor var0, int var1, int var2, boolean[] var3, boolean var4, String var5) {
      List list = ZInfoHud.draw(var0, var1, var2, var3, var4, var5);

      try {
         int i = 0;
         if (list != null) {
            for (Object object : list) {
               ZInfoHud.Box zinfohud$box = (ZInfoHud.Box)object;
               if (zinfohud$box.x0() < var1 * 0.45 && zinfohud$box.y0() < var2 * 0.6) {
                  i = Math.max(i, zinfohud$box.y1());
               }
            }
         }

         infoBottom = i;
         infoAt = System.currentTimeMillis();
      } catch (Throwable throwable) {
      }

      return list;
   }

   public static int textColorHook(int var0, int var1, int var2, String var3) {
      if (var3 != null && var3.length() < 20) {
         String s = var3.trim().toLowerCase(Locale.ROOT);
         if (s.equals("hardcore") || s.equals("hardcore mode") || s.equals("extremo") || s.equals("modo extremo")) {
            hcLx = var1;
            hcLy = var2;
            hcLt = System.currentTimeMillis();
         }
      }

      return ZModStyle.textColor(var0, var1, var2, var3);
   }

   public static void modToggle(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5, boolean var6) {
      int i = Math.max(1, var4 - var2);
      boolean flag = System.currentTimeMillis() - hcLt < 600L && hcLx < var1 && hcLy >= var2 - 3 * i && hcLy <= var4;
      hcKnob = flag;

      try {
         ZToggle.draw(var0, var1, var2, var3, var4, var5, var6);
      } finally {
         hcKnob = false;
      }
   }

   public static synchronized long animNanos() {
      long i = System.nanoTime();
      if (lastReal == 0L) {
         lastReal = i;
         vClock = i;
         return i;
      } else {
         long j = i - lastReal;
         lastReal = i;
         if (j < 0L) {
            j = 0L;
         }

         if (j > 100000000L) {
            j = 16000000L;
         }

         vClock += j;
         return vClock;
      }
   }

   public static void searchArt(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4) {
      try {
         int i = var4 == 0 ? -1 : var4;
         px(var0, var4x -> {
            int j = Math.max(1, (int)Math.round(var3 * var4x.G / 12.0));
            int k = (int)Math.round(var1 * var4x.G + (var3 * var4x.G - 12 * j) / 2.0);
            int l = (int)Math.round(var2 * var4x.G + (var3 * var4x.G - 12 * j) / 2.0);

            for (int i1 = 0; i1 < 12; i1++) {
               String s = SEARCH_ART[i1];
               int j1 = 0;

               while (j1 < 12) {
                  if (s.charAt(j1) != '#') {
                     j1++;
                  } else {
                     int k1 = j1;

                     while (k1 < 12 && s.charAt(k1) == '#') {
                        k1++;
                     }

                     var4x.f(k + j1 * j, l + i1 * j, k + k1 * j, l + (i1 + 1) * j, i);
                     j1 = k1;
                  }
               }
            }
         });
      } catch (Throwable throwable) {
      }
   }

   public static void drawCover(GuiGraphicsExtractor var0, Object var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      try {
         float f = ZAnim.alpha;
         if (f <= 0.004F || var4 <= 0 || var5 <= 0) {
            return;
         }

         if (var6 <= 0 || var7 <= 0) {
            ZPlay.drawTexture(var0, (Identifier)var1, var2, var3, var4, var5);
            return;
         }

         if (!coverLooked) {
            coverLooked = true;
            coverPipe = Class.forName("net.minecraft.client.renderer.RenderPipelines").getField("GUI_TEXTURED").get(null);

            for (Method method : var0.getClass().getMethods()) {
               if (method.getName().equals("blit")) {
                  Class[] aclass = method.getParameterTypes();
                  if (aclass.length >= 2 && aclass[1].getName().endsWith("Identifier") && aclass[0].isInstance(coverPipe)) {
                     if (aclass.length == 10 && aclass[4] == float.class) {
                        coverBlit = method;
                     }

                     if (aclass.length == 11 && aclass[4] == float.class && aclass[10] == int.class) {
                        coverBlitColor = method;
                     }
                  }
               }
            }
         }

         float f1 = Math.max((float)var4 / var6, (float)var5 / var7);
         int i = Math.max(var4, Math.round(var6 * f1));
         int j = Math.max(var5, Math.round(var7 * f1));
         float f2 = (i - var4) / 2.0F;
         float f3 = (j - var5) / 2.0F;
         if (f < 1.0F && coverBlitColor != null) {
            coverBlitColor.invoke(var0, coverPipe, var1, var2, var3, f2, f3, var4, var5, i, j, ZAnim.fade(-1));
         } else if (f >= 0.5F && coverBlit != null) {
            coverBlit.invoke(var0, coverPipe, var1, var2, var3, f2, f3, var4, var5, i, j);
         } else if (coverBlit == null && coverBlitColor != null) {
            coverBlitColor.invoke(var0, coverPipe, var1, var2, var3, f2, f3, var4, var5, i, j, ZAnim.fade(-1));
         }
      } catch (Throwable throwable1) {
         try {
            ZPlay.drawTexture(var0, (Identifier)var1, var2, var3, var4, var5);
         } catch (Throwable throwable) {
         }
      }
   }

   public static void friendsClose(Object var0, boolean var1) {
      try {
         if (frTextInput == null) {
            frTextInput = var0.getClass().getDeclaredMethod("textInput", boolean.class);
            frTextInput.setAccessible(true);
         }

         frTextInput.invoke(var0, var1);
      } catch (Throwable throwable1) {
      }

      try {
         if (frClosingAt == null) {
            frClosingAt = var0.getClass().getDeclaredField("closingAt");
            frClosingAt.setAccessible(true);
         }

         if (frClosingAt.getLong(var0) == 0L) {
            chestClose();
         }
      } catch (Throwable throwable) {
      }
   }

   static void chestClose() {
      try {
         Object object = Class.forName("net.minecraft.sounds.SoundEvents").getField("CHEST_CLOSE").get(null);
         Class oclass = Class.forName("net.minecraft.sounds.SoundEvent");
         Object object1 = Class.forName("net.minecraft.client.resources.sounds.SimpleSoundInstance")
            .getMethod("forUI", oclass, float.class, float.class)
            .invoke(null, object, 1.0F, 0.5F);
         Object object2 = Class.forName("net.minecraft.client.Minecraft")
            .getMethod("getSoundManager")
            .invoke(Class.forName("net.minecraft.client.Minecraft").getMethod("getInstance").invoke(null));
         Class.forName("net.minecraft.client.sounds.SoundManager")
            .getMethod("play", Class.forName("net.minecraft.client.resources.sounds.SoundInstance"))
            .invoke(object2, object1);
      } catch (Throwable throwable) {
         System.out.println("[Orevista] chest close sound: " + throwable);
      }
   }

   private static void affine(GuiGraphicsExtractor var0, float var1, float var2, float var3, float var4, float var5, float var6) throws Exception {
      if (m3new == null) {
         Class oclass = Class.forName("org.joml.Matrix3x2f");
         m3c = Class.forName("org.joml.Matrix3x2fc");
         m3new = oclass.getConstructor(float.class, float.class, float.class, float.class, float.class, float.class);
         poseMul = var0.pose().getClass().getMethod("mul", m3c);
      }

      poseMul.invoke(var0.pose(), m3new.newInstance(var1, var2, var3, var4, var5, var6));
   }

   private static void bundledTex(GuiGraphicsExtractor var0, String var1, float var2, float var3, float var4, float var5) {
      try {
         ZFriends.Tex zfriends$tex = BundledIcons.get(var1);
         if (zfriends$tex == null) {
            return;
         }

         var0.pose().pushMatrix();

         try {
            var0.pose().translate(var2, var3);
            var0.pose().scale((var4 - var2) / zfriends$tex.w(), (var5 - var3) / zfriends$tex.h());
            ZPlay.drawTexture(var0, zfriends$tex.id(), 0, 0, zfriends$tex.w(), zfriends$tex.h());
         } finally {
            var0.pose().popMatrix();
         }
      } catch (Throwable throwable) {
      }
   }

   private static void capeTileDraw(
      GuiGraphicsExtractor var0,
      Identifier var1,
      int var2,
      int var3,
      int var4,
      int var5,
      int var6,
      int var7,
      boolean var8,
      boolean var9,
      boolean var10,
      boolean var11
   ) {
      float f = var7 / 137.0F;
      float f1 = Math.max(1.0F, Math.round(4.0F * f * 2.0F) / 2.0F);
      int i = Math.max(1, Math.round(f1));
      var0.fill(var5, var6, var5 + var7, var6 + var7, !var8 && !var9 ? -14803425 : -7474689);
      float f2 = var5 + i;
      float f3 = var6 + i;
      float f4 = var7 - 2 * i;
      float f5 = f4 / 129.0F;
      var0.fill((int)f2, (int)f3, (int)(f2 + f4), (int)(f3 + f4), var11 ? -12108020 : -12698048);
      bundledTex(var0, "cape-mannequin", f2, f3, f2 + f4, f3 + 120.0F * f5);
      if (var1 != null) {
         for (int j = 0; j < 2; j++) {
            var0.pose().pushMatrix();

            try {
               if (j == 0) {
                  affine(var0, 3.5F * f5, -1.0F * f5, 0.5F * f5, 5.9F * f5, f2 + 51.5F * f5, f3 + 31.0F * f5);
               } else {
                  affine(var0, 5.4F * f5, -0.55F * f5, 0.5F * f5, 5.9F * f5, f2 + 55.0F * f5, f3 + 30.0F * f5);
               }

               int k = j == 0 ? 0 : var4;
               int l = j == 0 ? var4 : 10 * var4;
               ZPlay.blitRegion(var0, var1, 0.0F, 0.0F, k, var4, l, 16 * var4, var2, var3, 1.0F / var4);
               if (j == 0) {
                  var0.fill(0, 0, 1, 16, 1509949440);
               }
            } catch (Throwable throwable) {
            } finally {
               var0.pose().popMatrix();
            }
         }
      }

      bundledTex(var0, var11 ? "cape-bar-gold" : "cape-bar-gray", f2, f3 + 120.0F * f5, f2 + f4, f3 + f4);
      if (var10) {
         String[] astring = new String[]{"......GG", ".....GGd", "G...GGd.", "GG.GGd..", "dGGGd...", ".dGd...."};
         float f7 = Math.max(1.0F, (float)Math.round(var7 / 34.0F));
         float f8 = var5 + var7 - i - 10.0F * f7;
         float f6 = var6 + i + 2.0F * f7;

         for (int i1 = 0; i1 < astring.length; i1++) {
            for (int j1 = 0; j1 < 8; j1++) {
               char c0 = astring[i1].charAt(j1);
               if (c0 != '.') {
                  int k1 = c0 == 'G' ? -9714097 : -14992110;
                  var0.fill(Math.round(f8 + j1 * f7), Math.round(f6 + i1 * f7), Math.round(f8 + (j1 + 1) * f7), Math.round(f6 + (i1 + 1) * f7), k1);
               }
            }
         }
      }
   }

   public static void capeTile(GuiGraphicsExtractor var0, Object var1, int var2, int var3, int var4, boolean var5, boolean var6) {
      try {
         ZSkins.Cape zskins$cape = (ZSkins.Cape)var1;
         Identifier identifier = ZSkins.urlTexture(zskins$cape.url);
         capeTileDraw(var0, identifier, 64, 32, 1, var2, var3, var4, var5, var6, zskins$cape.active, rareCape(zskins$cape.alias));
      } catch (Throwable throwable) {
         var0.fill(var2, var3, var2 + var4, var3 + var4, -14803425);
      }
   }

   public static void capeTileCustom(GuiGraphicsExtractor var0, Object var1, int var2, int var3, int var4, boolean var5, boolean var6, boolean var7) {
      try {
         ZCapes.Custom zcapes$custom = (ZCapes.Custom)var1;
         Identifier identifier = ZCapes.texture(zcapes$custom);
         int i = Math.max(1, zcapes$custom.w / 64);
         capeTileDraw(var0, identifier, zcapes$custom.w, zcapes$custom.h, i, var2, var3, var4, var5, var6, var7, false);
      } catch (Throwable throwable) {
         var0.fill(var2, var3, var2 + var4, var3 + var4, -14803425);
      }
   }

   static boolean wardrobeOver(int var0, int var1, int var2, int var3) {
      try {
         Object object = currentScreen();
         if (!(object instanceof ZWardrobe)) {
            return false;
         } else {
            if (wbField == null) {
               wbField = ZWardrobe.class.getDeclaredField("b");
               wbField.setAccessible(true);
            }

            return ((ZB)wbField.get(object)).over(var0, var1, var2, var3);
         }
      } catch (Throwable throwable) {
         return false;
      }
   }

   public static void skinOuter(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, int var5) {
      if (var5 == -14803425 && wardrobeOver(var1, var2, var3, var4)) {
         var5 = -7474689;
      }

      var0.fill(var1, var2, var3, var4, var5);
   }

   public static void hoverFrame(Object var0, GuiGraphicsExtractor var1, int[] var2, int var3, int var4) {
      int i = Math.max(1, Math.max(var4, Math.round(var4 / 0.7F)));
      var1.fill(var2[0], var2[1], var2[2], var2[1] + i, -7474689);
      var1.fill(var2[0], var2[3] - i, var2[2], var2[3], -7474689);
      var1.fill(var2[0], var2[1], var2[0] + i, var2[3], -7474689);
      var1.fill(var2[2] - i, var2[1], var2[2], var2[3], -7474689);
   }

   public static boolean blankSkinReady(File var0) {
      try {
         if (var0.exists()) {
            return true;
         } else {
            File file1 = var0.getParentFile();
            if (file1 != null) {
               file1.mkdirs();
            }

            try (InputStream inputstream = TogHover.class.getResourceAsStream("/assets/orevista/bedrock_icons/blank_skin.png")) {
               if (inputstream == null) {
                  return false;
               }

               Files.copy(inputstream, var0.toPath());
            }

            return true;
         }
      } catch (Throwable throwable1) {
         return var0.exists();
      }
   }

   static boolean rareCape(String var0) {
      if (var0 == null) {
         return true;
      } else {
         String s = var0.toLowerCase(Locale.ROOT).replace(" ", "");

         for (String s1 : JAVA_ONLY_CAPES) {
            if (s.contains(s1)) {
               return false;
            }
         }

         return true;
      }
   }

   public static void addFigure(GuiGraphicsExtractor var0, int var1, int var2, float var3, float var4) {
      try {
         if (wbBlank == null) {
            wbBlank = ZWardrobe.class.getDeclaredMethod("blank");
            wbBlank.setAccessible(true);
         }

         ZSkins.Skin zskins$skin = (ZSkins.Skin)wbBlank.invoke(null);
         Identifier identifier = zskins$skin == null ? null : ZSkins.texture(zskins$skin);
         if (identifier != null) {
            ZWardrobe.front(var0, identifier, var1 - 8.0F * var3, var2, var3, false);
            int i = Math.round((1.0F - var4) * 200.0F + var4 * 60.0F) << 24;
            float[][] afloat = new float[][]{
               {4.0F, 0.0F, 8.0F, 8.0F}, {4.0F, 8.0F, 8.0F, 12.0F}, {0.0F, 8.0F, 4.0F, 12.0F}, {12.0F, 8.0F, 4.0F, 12.0F}, {4.0F, 20.0F, 8.0F, 12.0F}
            };
            float f = var1 - 8.0F * var3;

            for (float[] afloat1 : afloat) {
               var0.fill(
                  Math.round(f + afloat1[0] * var3),
                  Math.round(var2 + afloat1[1] * var3),
                  Math.round(f + (afloat1[0] + afloat1[2]) * var3),
                  Math.round(var2 + (afloat1[1] + afloat1[3]) * var3),
                  i
               );
            }
         }

         Object object = currentScreen();
         float f1 = 1.0F;
         if (object instanceof ZWardrobe) {
            if (wbB == null) {
               wbB = ZWardrobe.class.getDeclaredField("b");
               wbB.setAccessible(true);
            }

            f1 = ((ZB)wbB.get(object)).txt();
         }

         ZText.draw(var0, Minecraft.getInstance().font, "[+]", var1, var2 + 12.0F * var3, f1, Math.round(var4 * 255.0F) << 24 | 14737632, true, false);
      } catch (Throwable throwable) {
      }
   }

   public static void arrowGlyph(GuiGraphicsExtractor var0, int var1, int var2, int var3, int var4, boolean var5) {
      try {
         double d0 = var4 - var2;
         double d1 = Math.max(0.25, d0 / 21.0);
         double d2 = (var1 + var3) / 2.0;
         double d3 = (var2 + var4) / 2.0 - d1;
         double d4 = guiScale() * Math.abs(var0.pose().m00());
         double d5 = d1;
         if (d4 > 0.0) {
            d5 = Math.max(1L, Math.round(d1 * d4)) / d4;
         }

         double d6 = d2 - 2.0 * d5;
         double d7 = d3 - 3.5 * d5;
         if (d4 > 0.0) {
            d6 = Math.round(d6 * d4) / d4;
            d7 = Math.round(d7 * d4) / d4;
         }

         String[] astring = BACK;
         if (var5) {
            astring = new String[BACK.length];

            for (int i = 0; i < BACK.length; i++) {
               astring[i] = new StringBuilder(BACK[i]).reverse().toString();
            }
         }

         drawMono(var0, astring, d6, d7, d5, -11776948);
      } catch (Throwable throwable) {
      }
   }

   private static File uiFile() {
      return new File("config/orevista/ui_scale.txt");
   }

   static int uiPct() {
      if (uiPctCache < 0) {
         int i = 100;

         try {
            File file1 = uiFile();
            if (file1.isFile()) {
               i = Integer.parseInt(new String(Files.readAllBytes(file1.toPath())).trim());
            }
         } catch (Throwable throwable) {
         }

         uiPctCache = i <= 50 ? 50 : (i <= 75 ? 75 : 100);
      }

      return uiPctCache;
   }

   static void setUiPct(int var0) {
      uiPctCache = var0;

      try {
         File file1 = uiFile();
         file1.getParentFile().mkdirs();
         Files.write(file1.toPath(), Integer.toString(var0).getBytes());
      } catch (Throwable throwable) {
      }
   }

   public static int uiScaleAdjust(int var0) {
      try {
         if (!init) {
            setup();
         }

         Object object = getWindow.invoke(mc);
         int i = Math.max(1, ZScale.bedrockScale(object));
         int j = uiPct();
         int k = Math.max(1, Math.round(i * j / 100.0F));
         uiF = Math.max(0.25F, Math.min(1.0F, (float)k / i));
         return k;
      } catch (Throwable throwable) {
         uiF = 1.0F;
         return var0;
      }
   }

   public static int uiScaleRow(Object var0, GuiGraphicsExtractor var1, int var2, String var3, String var4, String[] var5, int var6, IntConsumer var7) {
      try {
         if (segRowM == null) {
            segRowM = var0.getClass()
               .getDeclaredMethod("segRow", GuiGraphicsExtractor.class, int.class, String.class, String.class, String[].class, int.class, IntConsumer.class);
            segRowM.setAccessible(true);
         }

         int i = uiPct();
         int j = i == 50 ? 0 : (i == 75 ? 1 : 2);
         IntConsumer intconsumer = var0x -> {
            int k = var0x == 0 ? 50 : (var0x == 1 ? 75 : 100);
            setUiPct(k);

            try {
               if (!init) {
                  setup();
               }

               Object object = mc;
               object.getClass().getMethod("execute", Runnable.class).invoke(object, (Runnable)() -> {
                  try {
                     int l = uiScaleAdjust(0);
                     if (l > 0) {
                        Object object1 = object.getClass().getField("options").get(object);
                        Object object2 = object1.getClass().getMethod("guiScale").invoke(object1);
                        Method[] amethod = object2.getClass().getMethods();
                        int i1 = amethod.length;
                        int j1 = 0;

                        while (true) {
                           if (j1 < i1) {
                              Method method = amethod[j1];
                              if (!method.getName().equals("set") || method.getParameterCount() != 1) {
                                 j1++;
                                 continue;
                              }

                              method.invoke(object2, l);
                           }

                           try {
                              object1.getClass().getMethod("save").invoke(object1);
                           } catch (Throwable throwable2) {
                           }
                           break;
                        }
                     }

                     object.getClass().getMethod("resizeGui").invoke(object);
                  } catch (Throwable throwable3) {
                     System.out.println("[Orevista] ui scale: " + throwable3);
                  }
               });
            } catch (Throwable throwable1) {
            }
         };
         return (Integer)segRowM.invoke(var0, var1, var2, var3, var4, new String[]{"50%", "75%", "100%"}, j, intconsumer);
      } catch (Throwable throwable) {
         return var2;
      }
   }

   static {
      Method method = null;

      try {
         method = Object.class.getMethod("hashCode");
      } catch (Throwable throwable) {
      }

      NONE = method;
      TEX_REG = new ConcurrentHashMap<>();
      HUD_NEW = new ConcurrentHashMap<>();
      IC_MGEAR = new String[]{
         "................",
         "......aaaa......",
         "...aa.abba.aa...",
         "..abba.bb.abba..",
         "..abbbbbbbbbca..",
         "...abbbccbbbca..",
         ".aabbbca..acbbaa",
         ".abbbca....acbca",
         ".abbbca....acbca",
         ".aabbbca..acbcaa",
         "...abbbccbbcca..",
         "..abbbbbbbccca..",
         "..abca.cc.acca..",
         "...aa.acca.aa...",
         "......aaaa......",
         "................"
      };
      IC_MGEAR_P = new int[]{-14803426, -3092268, -7697776};
      IC_FOLDER = new String[]{
         "................",
         "................",
         ".aaaaa..........",
         ".abbbba.........",
         ".abbbbbaaaaaaaa.",
         ".abbbbbbbbbbbba.",
         ".aaaaaaaaaaaaaa.",
         ".acccccccccccca.",
         ".acddddddddddca.",
         ".acddddddddddca.",
         ".acddddddddddca.",
         ".acddddddddddca.",
         ".acddddddddddca.",
         ".aeeeeeeeeeeeea.",
         ".aaaaaaaaaaaaaa.",
         "................"
      };
      IC_FOLDER_P = new int[]{-14803426, -3631570, -7542, -868018, -5080546};
      IC_MGLOBE = new String[]{
         "................",
         ".....aaaaaa.....",
         "...aaddcdddaa...",
         "..adddccdddbba..",
         "..adccccdddbba..",
         ".addcccdddccbba.",
         ".adddcddcccbbba.",
         ".adddddcccccbba.",
         ".addddddcccbbba.",
         ".addccdddccbbba.",
         "..adcccdddbbba..",
         "..addcccdbbbba..",
         "...aabbcbbbaa...",
         ".....aaaaaa.....",
         "................",
         "................"
      };
      IC_MGLOBE_P = new int[]{-14803426, -13668424, -10964918, -11887640};
      IC_MPUZZLE = new String[]{
         "................",
         "......aaa.......",
         ".....abbba......",
         ".....abbca......",
         "..aaaabbcaaaa...",
         "..abbbbbbbbba...",
         "..abbbbbbbbbaaa.",
         "..abbbbbbbbbbbba",
         "..abbbbbbbbbbcca",
         "..abbbbbbbbbccca",
         "..abbbbbbbbbaaa.",
         "..abbbbbbbbca...",
         "..abccccccccca..",
         "..aaaaaaaaaaaa..",
         "................",
         "................"
      };
      IC_MPUZZLE_P = new int[]{-14803426, -9649335, -12678614};
      IC_SLIDERS = new String[]{
         "................",
         "..aaaaa.........",
         "..abbba.........",
         ".cabbbacccccccc.",
         "..abbba.........",
         "..aaaaa.........",
         "........aaaaa...",
         "........abbba...",
         ".cccccccabbbacc.",
         "........abbba...",
         "........aaaaa...",
         "....aaaaa.......",
         "....abbba.......",
         ".cccabbbacccccc.",
         "....abbba.......",
         "....aaaaa......."
      };
      IC_SLIDERS_P = new int[]{-14803426, -855310, -5197644};
      IC_REFRESH = new String[]{
         "................",
         ".....aaaaaa.....",
         "...aaabbbbaaa...",
         "..aabbbbbbbba...",
         ".aabbbaaaabbaaaa",
         ".abbbaa.abbbbbba",
         ".abbaa..aabbbbaa",
         ".abba....aabbaa.",
         ".abba.....aaaaa.",
         ".abbaa....aabba.",
         ".abbbaa..aabbba.",
         ".aabbbaaaabbbaa.",
         "..aabbbbbbbbaa..",
         "...aaabbbbaaa...",
         ".....aaaaaa.....",
         "................"
      };
      IC_REFRESH_P = new int[]{-14856941, -9649335};
      IC_UNDO = new String[]{
         "................",
         ".....aaaaaa.....",
         "...aaabbbbaaa...",
         "...abbbbbbbbaa..",
         "aaaabbaaaabbbaa.",
         "abbbbbba.aabbba.",
         "aabbbbaa..aabba.",
         ".aabbaa....abba.",
         ".aaaaa.....abba.",
         ".abbaa....aabba.",
         ".abbbaa..aabbba.",
         ".aabbbaaaabbbaa.",
         "..aabbbbbbbbaa..",
         "...aaabbbbaaa...",
         ".....aaaaaa.....",
         "................"
      };
      IC_UNDO_P = new int[]{-14856941, -9649335};
      IC_CHECK = new String[]{
         "................",
         "................",
         "................",
         "...........aaaa.",
         "..........aabba.",
         ".........aabbba.",
         ".aaaa...aabbbaa.",
         ".abbaa.aabbbaa..",
         ".abbbaaabbbaa...",
         ".aabbbabbbaa....",
         "..aabbbbbaa.....",
         "...aabbbaa......",
         "....aabaa.......",
         ".....aaa........",
         "................",
         "................"
      };
      IC_CHECK_P = new int[]{-14856941, -9649335};
      IC_EXIT = new String[]{
         "................",
         ".aaaaaaaa.......",
         ".acccccca.......",
         ".acddddca.aaa...",
         ".acddddca.abaa..",
         ".acddddca.abbaa.",
         ".acddddcaaabbbaa",
         ".acddddcbbbbbbba",
         ".acddedcbbbbbbba",
         ".acddddcaaabbbaa",
         ".acddddca.abbaa.",
         ".acddddca.abaa..",
         ".acddddca.aaa...",
         ".acccccca.......",
         ".aaaaaaaa.......",
         "................"
      };
      IC_EXIT_P = new int[]{-14803426, -855310, -8760784, -6262722, -868018};
      IC_CHATGEAR = new String[]{
         "................",
         ".......aa.......",
         "....aaabbaaa....",
         "...abbaccabba...",
         "..abccccccccba..",
         "..adcccddcccda..",
         "..aaccdaadccaa..",
         ".abccca..acccba.",
         ".adccca..acccda.",
         "..aaccbaabccaa..",
         "..abcccbbcccba..",
         "..adccccccccda..",
         "...addaccadda...",
         "....aaaddaaa....",
         ".......aa.......",
         "................"
      };
      IC_CHATGEAR_P = new int[]{-12632257, -2760972, -4536083, -5850904};
      SEND = new String[]{
         "..aaaaaaaaaaaaaaaaa..",
         ".abbbbbbbbbbbbbbbbba.",
         "abbbbbbbbbbbbbbbbbbba",
         "abbbbbbbbbbbbbbbbbbba",
         "abbbbbbbbbbbbbbbbbbba",
         "abbbbbbbbbcbbbbbbbbba",
         "abbbbbbbbbccbbbbbbbba",
         "abbbbbbbbbcccbbbbbbba",
         "abbbbcccccccccbbbbbba",
         "abbbbbbbbbcccbbbbbbba",
         "abbbbbbbbbccbbbbbbbba",
         "abbbbbbbbbcbbbbbbbbba",
         "abbbbbbbbbbbbbbbbbbba",
         "abbbbbbbbbbbbbbbbbbba",
         ".abbbbbbbbbbbbbbbbba.",
         "..abbbaaaaaaaaaaaaa..",
         ".abbba...............",
         ".aaaa................"
      };
      SEND_P = new int[]{-12632257, -723984, -7434601};
      BPENCIL = new String[]{
         "......aa..", ".....aaaa.", "....a.aaaa", "...a...aaa", "..a.....a.", ".a.....a..", "a.a...a...", "a..a.a....", "a...a.....", "aaaa......"
      };
      IC_BPENCIL = new String[]{
         "................",
         "................",
         "................",
         ".........aa.....",
         "........aaaa....",
         ".......a.aaaa...",
         "......a...aaa...",
         ".....a.....a....",
         "....a.....a.....",
         "...a.a...a......",
         "...a..a.a.......",
         "...a...a........",
         "...aaaa.........",
         "................",
         "................",
         "................"
      };
      IC_BPENCIL_P = new int[]{-1};
      BIMPORT = new String[]{"....a....", "....a....", "....a....", "aa..a..aa", "a...a...a", "a.a.a.a.a", "a..aaa..a", "a...a...a", "a.......a", "aaaaaaaaa"};
      IC_BIMPORT = new String[]{
         "................",
         "................",
         "................",
         ".......a........",
         ".......a........",
         ".......a........",
         "...aa..a..aa....",
         "...a...a...a....",
         "...a.a.a.a.a....",
         "...a..aaa..a....",
         "...a...a...a....",
         "...a.......a....",
         "...aaaaaaaaa....",
         "................",
         "................",
         "................"
      };
      IC_BIMPORT_P = new int[]{-14803425};
      HC_ART = new IdentityHashMap<>();
      HEART = new String[]{
         "...DD.DD...", "..DHHHHHD..", ".DH.HHH.HD.", ".HH..H..HH.", ".HHD.H.DHH.", "..HHDHDHH..", "...HHHHH...", "....HHH....", ".....H....."
      };
      HC_ART_LEN = -1;
      HC_RED = new String[]{"..oo.oo..", ".oRRoRRo.", "oRDRRRDRo", "oRDDRDDRo", "oMRDRDRMo", ".oMRRRMo.", "..oMRMo..", "...oMo...", "....o...."};
      HC_WHT = new String[]{"..ee.ee..", ".eWWeWWe.", "eWPWWWPWe", "eWPPWPPWe", "eWWPWPWWe", ".eWWWWWe.", "..eWWWe..", "...eWe...", "....e...."};
      HC_FRAMES = new int[][]{
         {
               0,
               0,
               -14672357,
               -14738405,
               0,
               -14803430,
               -14803687,
               0,
               0,
               0,
               -14672612,
               -1755096,
               -1820374,
               -14476773,
               -1755093,
               -1755091,
               -14607079,
               0,
               -14737899,
               -1690070,
               -11071477,
               -1558999,
               -1624280,
               -1493464,
               -11005685,
               -1755348,
               -14868965,
               -14541797,
               -1493464,
               -11136758,
               -10874871,
               -1558490,
               -10874615,
               -11005942,
               -1624536,
               -14672613,
               -14607330,
               -5625823,
               -1755100,
               -10874870,
               -1493466,
               -10809336,
               -1755097,
               -5494239,
               -14607330,
               0,
               -14803429,
               -5822173,
               -1624534,
               -1559254,
               -1558742,
               -5690849,
               -14737893,
               0,
               0,
               0,
               -14737893,
               -5428962,
               -1427672,
               -5429219,
               -14672613,
               0,
               0,
               0,
               0,
               0,
               -14672614,
               -5560289,
               -14541797,
               0,
               0,
               0,
               0,
               0,
               0,
               0,
               -14672872,
               0,
               0,
               0,
               0
         },
         {
               0,
               0,
               -11071220,
               -11136759,
               0,
               -11136503,
               -11202295,
               0,
               0,
               0,
               -11071733,
               -1140357,
               -1271430,
               -11005941,
               -1337221,
               -1075586,
               -11005429,
               0,
               -11333109,
               -1010054,
               -5756894,
               -1140875,
               -878980,
               -1140872,
               -5822175,
               -944517,
               -11201530,
               -11267830,
               -944517,
               -5691103,
               -5756641,
               -1141126,
               -5887457,
               -5691360,
               -1075334,
               -11202037,
               -11136757,
               -1624532,
               -1140871,
               -5691104,
               -944519,
               -5625571,
               -1075077,
               -1624534,
               -11137014,
               0,
               -11136758,
               -1820886,
               -1009800,
               -1009797,
               -944518,
               -1755348,
               -11071475,
               0,
               0,
               0,
               -11005684,
               -1820890,
               -1141128,
               -1755096,
               -11136758,
               0,
               0,
               0,
               0,
               0,
               -11201780,
               -1624535,
               -11201781,
               0,
               0,
               0,
               0,
               0,
               0,
               0,
               -11005942,
               0,
               0,
               0,
               0
         },
         {
               0,
               0,
               -5032930,
               -5032672,
               0,
               -5032673,
               -4967137,
               0,
               0,
               0,
               -5229279,
               -259,
               -66566,
               -4966880,
               -258,
               -772,
               -4967137,
               0,
               -5163747,
               -131846,
               -1550547,
               -131590,
               -262,
               -259,
               -1616594,
               -257,
               -4901601,
               -5294561,
               -257,
               -1616341,
               -1681621,
               -66054,
               -1681620,
               -1616341,
               -257,
               -5229280,
               -5229281,
               -1140613,
               -774,
               -1485781,
               -131843,
               -1485780,
               -769,
               -1075078,
               -5229280,
               0,
               -5163487,
               -1140869,
               -1287,
               -1028,
               -773,
               -1075332,
               -5163484,
               0,
               0,
               0,
               -5097954,
               -1140353,
               -66307,
               -1271942,
               -5163490,
               0,
               0,
               0,
               0,
               0,
               -5097951,
               -1140358,
               -5228767,
               0,
               0,
               0,
               0,
               0,
               0,
               0,
               -5032671,
               0,
               0,
               0,
               0
         },
         {
               0,
               0,
               -1551316,
               -1682128,
               0,
               -1682132,
               -1682386,
               0,
               0,
               0,
               -1682389,
               -3,
               -65793,
               -1944273,
               -65797,
               -262,
               -1682388,
               0,
               -1747923,
               -260,
               -1141128,
               -66050,
               -65540,
               -257,
               -1075850,
               -259,
               -1681876,
               -1682642,
               -259,
               -813448,
               -1010311,
               -131329,
               -1010059,
               -1075595,
               -1,
               -1682642,
               -1682132,
               -257,
               -131589,
               -1009802,
               -197377,
               -1140617,
               -264,
               -66305,
               -1682390,
               0,
               -1681617,
               -261,
               -131587,
               -327681,
               -262,
               -516,
               -1485266,
               0,
               0,
               0,
               -1485777,
               -66306,
               -131331,
               -197379,
               -1551058,
               0,
               0,
               0,
               0,
               0,
               -1616853,
               -262150,
               -1354197,
               0,
               0,
               0,
               0,
               0,
               0,
               0,
               -1812691,
               0,
               0,
               0,
               0
         }
      };
      POP_T = new WeakHashMap<>();
      NO_SCREEN_INFO = new Object();
      BTN_SEARCH = new String[]{
         "BBBBBBBBBBBBBBBBB",
         "BaWWWWWWWWWWWWWbB",
         "BW.............SB",
         "BW.............SB",
         "BW....###......SB",
         "BW...#...#.....SB",
         "BW..#.....#....SB",
         "BW..#.....#....SB",
         "BW..#.....#....SB",
         "BW...#...#.....SB",
         "BW....###.#....SB",
         "BW.........#...SB",
         "BW..........#..SB",
         "BW.............SB",
         "BW.............SB",
         "BbSSSSSSSSSSSSScB",
         "BBBBBBBBBBBBBBBBB"
      };
      BTN_PLUS = new String[]{
         "BBBBBBBBBBBBBBBBB",
         "BaWWWWWWWWWWWWWbB",
         "BW.............SB",
         "BW.............SB",
         "BW.............SB",
         "BW......#......SB",
         "BW......#......SB",
         "BW......#......SB",
         "BW...#######...SB",
         "BW......#......SB",
         "BW......#......SB",
         "BW......#......SB",
         "BW.............SB",
         "BW.............SB",
         "BW.............SB",
         "BbSSSSSSSSSSSSScB",
         "BBBBBBBBBBBBBBBBB"
      };
      QGLYPH = new String[]{"..####.", "##..##.", "#....#.", "#....#.", "##..##.", ".######", ".....##"};
      SEARCH_ART = new String[]{
         "..#####.....",
         ".#.....#....",
         "#.......#...",
         "#.......#...",
         "#.......#...",
         "#.......#...",
         "#.......#...",
         ".#.....#....",
         "..#####.#...",
         ".........#..",
         "..........#.",
         "...........#"
      };
      JAVA_ONLY_CAPES = new String[]{
         "minecon",
         "mojang",
         "mojira",
         "translator",
         "cobalt",
         "scrolls",
         "turtle",
         "valentine",
         "birthday",
         "prismarine",
         "millionth",
         "db",
         "snowman",
         "spade",
         "realms",
         "mapmaker",
         "special",
         "test",
         "bacon",
         "cheapsh0t",
         "migrator",
         "vanilla"
      };
      uiF = 1.0F;
      uiPctCache = -1;
   }

   static final class PxG {
      final GuiGraphicsExtractor g;
      final double G;

      PxG(GuiGraphicsExtractor var1, double var2) {
         this.g = var1;
         this.G = var2;
      }

      int X(double var1) {
         return (int)Math.round(var1 * this.G);
      }

      void f(int var1, int var2, int var3, int var4, int var5) {
         if (var3 > var1 && var4 > var2) {
            this.g.fill(var1, var2, var3, var4, var5);
         }
      }
   }

   interface PxPainter {
      void paint(TogHover.PxG var1);
   }
}
