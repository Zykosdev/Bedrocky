package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Matrix3x2fStack;

public final class BedChat {
   private static Field allF;
   private static Method contentM;
   private static Method addedM;
   private static Method hiddenM;
   private static Object mc;
   private static Method windowM;
   private static Method guiScaledW;
   private static Method guiScaledH;
   private static Method winHeightM;
   private static Method guiScaleM;
   private static final int BOX_W = 189;
   private static final int LINE_H = 11;
   private static final int MAX_LINES = 10;
   private static boolean warned;
   private static Field guiF;
   private static Method screenM;
   private static Class<?> chatScreenC;
   private static Field scrollF;
   private static Method progM;
   private static Field pushedF;
   private static Field valueF;
   private static Field cursorF;
   private static Field displayF;
   private static Field focusedTimeF;
   private static boolean cWarned;

   private BedChat() {
   }

   private static Object mc() throws Exception {
      if (mc == null) {
         Class oclass = Class.forName("net.minecraft.client.Minecraft");
         mc = oclass.getMethod("getInstance").invoke(null);
      }

      return mc;
   }

   private static Object window() throws Exception {
      Object object = mc();
      if (windowM == null) {
         windowM = object.getClass().getMethod("getWindow");
      }

      return windowM.invoke(object);
   }

   static int guiW() {
      try {
         Object object = window();
         if (guiScaledW == null) {
            guiScaledW = object.getClass().getMethod("getGuiScaledWidth");
         }

         return ((Number)guiScaledW.invoke(object)).intValue();
      } catch (Throwable throwable) {
         return 640;
      }
   }

   static int guiH() {
      try {
         Object object = window();
         if (guiScaledH == null) {
            guiScaledH = object.getClass().getMethod("getGuiScaledHeight");
         }

         return ((Number)guiScaledH.invoke(object)).intValue();
      } catch (Throwable throwable) {
         return 360;
      }
   }

   static int winH() {
      try {
         Object object = window();
         if (winHeightM == null) {
            winHeightM = object.getClass().getMethod("getHeight");
         }

         return ((Number)winHeightM.invoke(object)).intValue();
      } catch (Throwable throwable) {
         return 1080;
      }
   }

   static double gs() {
      int i = guiH();
      return i > 0 ? (double)winH() / i : 3.0;
   }

   static int bu() {
      return Math.max(1, (int)Math.round(4.0 * winH() / 1080.0 * TogHover.uiF));
   }

   public static boolean hud(Object var0, GuiGraphicsExtractor var1, Font var2, int var3) {
      try {
         if (!ZPrefs.chat()) {
            return false;
         } else {
            Object object = chatScreen();
            if (object != null) {
               float f = chatProgress();
               if (f < 1.0F) {
                  drawHud(var0, var1, var2, var3, 1.0F - f);
               }

               drawInScreen(var0, var1, var2, (Screen)object, f);
               return true;
            } else {
               drawHud(var0, var1, var2, var3, 1.0F);
               return true;
            }
         }
      } catch (Throwable throwable) {
         if (!warned) {
            warned = true;
            System.out.println("[Orevista] bedrock chat HUD: " + throwable);
         }

         return false;
      }
   }

   static Object chatScreen() {
      try {
         Object object = mc();
         Object object1 = null;

         try {
            if (guiF == null) {
               guiF = object.getClass().getField("gui");
            }

            Object object2 = guiF.get(object);
            if (screenM == null) {
               screenM = object2.getClass().getMethod("screen");
            }

            object1 = screenM.invoke(object2);
         } catch (Throwable throwable) {
            object1 = object.getClass().getField("screen").get(object);
         }

         if (object1 == null) {
            return null;
         } else {
            if (chatScreenC == null) {
               chatScreenC = Class.forName("net.minecraft.client.gui.screens.ChatScreen");
            }

            return chatScreenC.isInstance(object1) ? object1 : null;
         }
      } catch (Throwable throwable1) {
         return null;
      }
   }

   private static List<BedChat.Line> collect(Object var0, Font var1, int var2, int var3, boolean var4, int var5) throws Exception {
      if (allF == null) {
         allF = var0.getClass().getDeclaredField("allMessages");
         allF.setAccessible(true);
      }

      List list = (List)allF.get(var0);
      ArrayList arraylist = new ArrayList();
      if (list == null) {
         return arraylist;
      } else {
         for (Object object : list) {
            if (contentM == null) {
               contentM = object.getClass().getMethod("content");
               contentM.setAccessible(true);
               addedM = object.getClass().getMethod("addedTime");
               addedM.setAccessible(true);
            }

            float f = 1.0F;
            if (var4) {
               int i = var2 - ((Number)addedM.invoke(object)).intValue();
               if (i >= 200) {
                  break;
               }

               double d0 = 1.0 - i / 200.0;
               d0 *= 10.0;
               d0 = Math.max(0.0, Math.min(1.0, d0));
               f = (float)(d0 * d0);
            }

            Object object1 = contentM.invoke(object);
            String s = String.valueOf(object1.getClass().getMethod("getString").invoke(object1));
            List list1 = wrap(var1, s, var3);

            for (int j = list1.size() - 1; j >= 0; j--) {
               BedChat.Line bedchat$line = new BedChat.Line((String)list1.get(j), f);
               KxChatClick.tag(bedchat$line, object1, list1, j);
               arraylist.add(bedchat$line);
            }

            if (arraylist.size() >= var5) {
               break;
            }
         }

         return arraylist;
      }
   }

   private static boolean hidden(Object var0) {
      try {
         if (hiddenM == null) {
            hiddenM = var0.getClass().getDeclaredMethod("isChatHidden");
            hiddenM.setAccessible(true);
         }

         return (Boolean)hiddenM.invoke(var0);
      } catch (Throwable throwable) {
         return false;
      }
   }

   private static void drawHud(Object var0, GuiGraphicsExtractor var1, Font var2, int var3, float var4) throws Exception {
      if (!hidden(var0)) {
         List list = collect(var0, var2, var3, 187, true, 10);
         if (!list.isEmpty()) {
            int i = Math.min(10, list.size());
            double d0 = gs();
            double d1 = bu() / d0;
            int j = (int)Math.round(0.185 * winH() / bu());

            try {
               if (System.currentTimeMillis() - TogHover.infoAt < 400L && TogHover.infoBottom > 0) {
                  j = Math.max(j, (int)Math.ceil(TogHover.infoBottom / d1) + 3);
               }
            } catch (Throwable throwable) {
            }

            Matrix3x2fStack matrix3x2fstack = var1.pose();
            matrix3x2fstack.pushMatrix();

            try {
               matrix3x2fstack.scale((float)d1, (float)d1);

               for (int k = 0; k < i; k++) {
                  BedChat.Line bedchat$line = (BedChat.Line)list.get(i - 1 - k);
                  float f = bedchat$line.a * var4;
                  if (!(f <= 0.004F)) {
                     int l = j + k * 11;
                     var1.fill(0, l, 189, l + 11, Math.round(179.0F * f) << 24);
                     int i1 = Math.max(4, Math.round(255.0F * f));
                     matrix3x2fstack.pushMatrix();
                     matrix3x2fstack.translate(1.0F, 1.5F);
                     var1.text(var2, bedchat$line.s, 0, l, i1 << 24 | 16777215, false);
                     matrix3x2fstack.popMatrix();
                  }
               }
            } finally {
               matrix3x2fstack.popMatrix();
            }
         }
      }
   }

   private static void drawInScreen(Object var0, GuiGraphicsExtractor var1, Font var2, Screen var3, float var4) throws Exception {
      if (!(var4 <= 0.004F)) {
         double d0 = gs();
         double d1 = bu() / d0;

         int i;
         try {
            i = var3.getClass().getField("width").getInt(var3);
         } catch (Throwable throwable1) {
            i = guiW();
         }

         int j = ZChat.barY(var3);
         int k = ZChat.topH(var3);
         byte b0 = 3;
         int l = (int)Math.floor(i / d1) - b0 * 2;
         int i1 = (int)Math.floor(j / d1) - 3;
         int j1 = (int)Math.ceil(k / d1) + 2;
         int k1 = Math.max(1, (i1 - j1) / 11);
         int l1 = 0;

         try {
            if (scrollF == null) {
               scrollF = var0.getClass().getDeclaredField("chatScrollbarPos");
               scrollF.setAccessible(true);
            }

            l1 = Math.max(0, scrollF.getInt(var0));
         } catch (Throwable throwable) {
         }

         List list = collect(var0, var2, 0, l, false, k1 + l1 + 1);
         if (!list.isEmpty()) {
            l1 = Math.min(l1, Math.max(0, list.size() - k1));
            int i2 = Math.max(4, Math.round(255.0F * var4));
            Matrix3x2fStack matrix3x2fstack = var1.pose();
            matrix3x2fstack.pushMatrix();

            try {
               matrix3x2fstack.translate(slideX(var4), 0.0F);
               matrix3x2fstack.scale((float)d1, (float)d1);
               KxChatClick.begin();

               for (int j2 = 0; j2 < k1; j2++) {
                  int k2 = l1 + j2;
                  if (k2 >= list.size()) {
                     break;
                  }

                  int l2 = i1 - (j2 + 1) * 11;
                  var1.text(var2, ((BedChat.Line)list.get(k2)).s, b0, l2 + 2, i2 << 24 | 16777215, false);
                  KxChatClick.drawn(list.get(k2), l2, d1, slideX(var4), var2);
               }
            } finally {
               matrix3x2fstack.popMatrix();
            }
         }
      }
   }

   static List<String> wrap(Font var0, String var1, int var2) {
      ArrayList arraylist = new ArrayList();
      int i = var0.width("-");
      StringBuilder stringbuilder = new StringBuilder();
      int j = 0;
      int k = var1.length();

      while (j < k) {
         int l = j;
         boolean flag = var1.charAt(j) == ' ';

         while (l < k && var1.charAt(l) == ' ' == flag) {
            l++;
         }

         String object = var1.substring(j, l);
         if (flag) {
            if (stringbuilder.length() > 0 && var0.width(stringbuilder + object) <= var2) {
               stringbuilder.append(object);
            } else if (stringbuilder.length() > 0) {
               arraylist.add(stringbuilder.toString());
               stringbuilder.setLength(0);
            }

            j = l;
         } else if (var0.width(stringbuilder + object) <= var2) {
            stringbuilder.append(object);
            j = l;
         } else if (stringbuilder.length() > 0 && var0.width(object) <= var2) {
            arraylist.add(stringbuilder.toString().replaceAll(" +$", ""));
            stringbuilder.setLength(0);
         } else {
            int i1;
            for (i1 = j; i1 < l && var0.width(stringbuilder.toString() + var1.charAt(i1)) + i <= var2; i1++) {
               stringbuilder.append(var1.charAt(i1));
            }

            if (i1 == j && stringbuilder.length() == 0) {
               stringbuilder.append(var1.charAt(i1));
               i1++;
            }

            if (i1 < l) {
               if (i1 > j) {
                  stringbuilder.append('-');
               }

               arraylist.add(stringbuilder.toString());
               stringbuilder.setLength(0);
            }

            j = i1;
         }
      }

      if (stringbuilder.length() > 0) {
         arraylist.add(stringbuilder.toString());
      }

      if (arraylist.isEmpty()) {
         arraylist.add("");
      }

      return arraylist;
   }

   static float chatProgress() {
      try {
         if (progM == null) {
            progM = ChatAnimation.class.getDeclaredMethod("progress");
            progM.setAccessible(true);
         }

         return ((Number)progM.invoke(null)).floatValue();
      } catch (Throwable throwable) {
         return 1.0F;
      }
   }

   public static float slideX(float var0) {
      return (1.0F - var0) * 0.3F * guiW();
   }

   public static void overlay(Screen var0, GuiGraphicsExtractor var1) {
      ZChat.overlay(var0, var1);

      try {
         cursor(var0, var1);
      } catch (Throwable throwable) {
         if (!cWarned) {
            cWarned = true;
            System.out.println("[Orevista] chat cursor: " + throwable);
         }
      }
   }

   private static Field fld(Class<?> var0, String var1) throws NoSuchFieldException {
      for (Class oclass = var0; oclass != null; oclass = oclass.getSuperclass()) {
         try {
            Field field = oclass.getDeclaredField(var1);
            field.setAccessible(true);
            return field;
         } catch (NoSuchFieldException nosuchfieldexception) {
         }
      }

      throw new NoSuchFieldException(var1);
   }

   private static void cursor(Screen var0, GuiGraphicsExtractor var1) throws Exception {
      if (ZPrefs.chat()) {
         Object object = ZChat.input(var0);
         if (object != null) {
            Class oclass = object.getClass();
            if (valueF == null) {
               valueF = fld(oclass, "value");
               cursorF = fld(oclass, "cursorPos");
               displayF = fld(oclass, "displayPos");
               focusedTimeF = fld(oclass, "focusedTime");
            }

            boolean flag = (Boolean)oclass.getMethod("isFocused").invoke(object);
            if (flag) {
               String s = (String)valueF.get(object);
               int i = cursorF.getInt(object);
               int j = displayF.getInt(object);
               Font font = Class.forName("net.minecraft.client.Minecraft").getField("font").get(mc()) instanceof Font font1 ? font1 : null;
               if (font != null) {
                  int l2 = ((Number)oclass.getMethod("getX").invoke(object)).intValue();
                  int i3 = ((Number)oclass.getMethod("getY").invoke(object)).intValue();
                  int k = ((Number)oclass.getMethod("getWidth").invoke(object)).intValue();
                  if (j > s.length()) {
                     j = s.length();
                  }

                  int l = Math.min(Math.max(i, j), s.length());
                  String s1 = s.substring(j, l);
                  int i1 = l2 + font.width(s1);
                  if (i1 > l2 + k) {
                     i1 = l2 + k;
                  }

                  boolean flag1 = i >= s.length();
                  long j1 = focusedTimeF.getLong(object);
                  long k1 = System.nanoTime() / 1000000L;
                  boolean flag2 = (k1 - j1) / 300L % 2L == 0L;
                  float f = 0.0F;

                  try {
                     if (pushedF == null) {
                        pushedF = ChatAnimation.class.getDeclaredField("pushed");
                        pushedF.setAccessible(true);
                     }

                     if (!pushedF.getBoolean(null)) {
                        f = slideX(chatProgress());
                     }
                  } catch (Throwable throwable) {
                  }

                  Matrix3x2fStack matrix3x2fstack = var1.pose();
                  matrix3x2fstack.pushMatrix();

                  try {
                     if (f != 0.0F) {
                        matrix3x2fstack.translate(f, 0.0F);
                     }

                     if (flag1) {
                        var1.fill(i1, i3 + 6, i1 + 7, i3 + 10, -10592674);
                     }

                     if (flag2) {
                        double d0 = gs();
                        int l1 = bu();
                        matrix3x2fstack.pushMatrix();
                        matrix3x2fstack.scale((float)(1.0 / d0), (float)(1.0 / d0));
                        int i2 = (int)Math.round(i1 * d0);
                        int j2 = (int)Math.round((i3 - 1) * d0);
                        int k2 = (int)Math.round((i3 + 8) * d0);
                        var1.fill(i2, j2, i2 + l1, k2, -15466740);
                        matrix3x2fstack.popMatrix();
                     }
                  } finally {
                     matrix3x2fstack.popMatrix();
                  }
               }
            }
         }
      }
   }

   private static final class Line {
      final String s;
      final float a;

      Line(String var1, float var2) {
         this.s = var1;
         this.a = var2;
      }
   }
}
