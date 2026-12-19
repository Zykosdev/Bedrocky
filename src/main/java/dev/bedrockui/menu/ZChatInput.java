package dev.bedrockui.menu;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.WeakHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.Screen;

public final class ZChatInput {
   private static Method mValue;
   private static Method mCursor;
   private static Method mFocused;
   private static Field fHighlight;
   private static Field fSuggestion;
   private static boolean looked;
   private static int scrollStart;
   private static Class<?> lastChecked;
   private static boolean lastWasChat;
   private static Field fValue;
   private static Field fCursor;
   private static Field fFocused;
   private static boolean logged;
   private static Object zoomed;
   private static Field fTextX;
   private static Field fTextY;
   private static final WeakHashMap<Object, Float> zoomedY = new WeakHashMap<>();
   private static final WeakHashMap<Object, Float> ZOOM = new WeakHashMap<>();
   private static final WeakHashMap<Object, Float> OWN_ZOOM = new WeakHashMap<>();
   private static Field fPreedit;
   private static Field fDisplayPos;
   private static Method mPreeditPos;
   private static Boolean small;

   private ZChatInput() {
   }

   public static boolean drawingChat() {
      return false;
   }

   public static boolean draw(Object var0, Object var1) {
      if (smallChat()) {
         return false;
      } else {
         Float f = ZOOM.get(var0);
         if (f != null && var1 instanceof GuiGraphicsExtractor guigraphicsextractor && ZHotbarCompat.vcraft()) {
            try {
               Screen screen1 = Minecraft.getInstance().gui.screen();
               if (screen1 != null && isChat(screen1) && ZChat.input(screen1) == var0 && var0 instanceof AbstractWidget abstractwidget1) {
                  vcraftScaled(abstractwidget1, guigraphicsextractor, screen1);
                  if (zoomed == var0) {
                     return false;
                  }
               }

               guigraphicsextractor.pose().pushMatrix();
               guigraphicsextractor.pose().scale(f, f);
               zoomed = var0;
            } catch (Throwable throwable) {
               zoomed = null;
            }

            return false;
         } else {
            try {
               if (!(ZPrefs.chat() && var0 instanceof AbstractWidget abstractwidget && var1 instanceof GuiGraphicsExtractor guigraphicsextractor1)) {
                  return false;
               } else if (ZHotbarCompat.vcraft()) {
                  vcraftScaled(abstractwidget, guigraphicsextractor1, Minecraft.getInstance().gui.screen());
                  return false;
               } else {
                  Minecraft minecraft = Minecraft.getInstance();
                  Screen screen = minecraft.gui.screen();
                  if (screen != null && isChat(screen) && ZChat.input(screen) == var0) {
                     lookup(var0);
                     Font font = minecraft.font;
                     float f1 = ZText.crisp(Math.max(1.0F, screen.height / 270.0F));
                     int i = Math.round(screen.width * 0.119F);
                     int j = ZChat.inputX1(screen) - Math.round(screen.width * 0.006F);
                     int k = Math.max(10, Math.round((j - i) / f1));
                     int l = Math.round(i / f1);
                     abstractwidget.setX(l);
                     abstractwidget.setWidth(k);
                     if (fTextX == null) {
                        fTextX = field(abstractwidget.getClass(), "textX");
                        fTextY = field(abstractwidget.getClass(), "textY");
                     }

                     if (fTextX != null) {
                        fTextX.setInt(abstractwidget, l);
                     }

                     OWN_ZOOM.put(abstractwidget, f1);
                     String s = value(var0);
                     int i1 = s.length();
                     int j1 = clamp(cursor(var0, i1), 0, i1);
                     int k1 = fHighlight == null ? j1 : clamp(fHighlight.getInt(var0), 0, i1);
                     boolean flag = focused(var0);
                     scrollStart = clamp(scrollStart, 0, i1);
                     if (j1 < scrollStart) {
                        scrollStart = j1;
                     }

                     while (scrollStart < j1 && font.width(s.substring(scrollStart, j1)) > k - 6) {
                        scrollStart++;
                     }

                     if (font.width(s) <= k - 6) {
                        scrollStart = 0;
                     }

                     int l1 = scrollStart;

                     while (l1 < i1 && font.width(s.substring(scrollStart, l1 + 1)) <= k) {
                        l1++;
                     }

                     String s1 = s.substring(scrollStart, l1);
                     float f2 = abstractwidget.getY() + 4.0F;
                     int i2 = Math.round(f2 - 6.0F * f1);
                     int j2 = Math.round(f2 + 7.0F * f1);
                     guigraphicsextractor1.enableScissor(i - 1, i2, j + 1, j2);
                     guigraphicsextractor1.pose().pushMatrix();

                     try {
                        guigraphicsextractor1.pose().translate(i, f2);
                        guigraphicsextractor1.pose().scale(f1, f1);
                        if (k1 != j1) {
                           int k2 = clamp(Math.min(k1, j1), scrollStart, l1);
                           int l2 = clamp(Math.max(k1, j1), scrollStart, l1);
                           if (l2 > k2) {
                              int i3 = font.width(s.substring(scrollStart, k2));
                              int j3 = font.width(s.substring(scrollStart, l2));
                              guigraphicsextractor1.fill(i3, -5, j3, 5, -12810969);
                           }
                        }

                        if (!s1.isEmpty()) {
                           guigraphicsextractor1.text(font, s1, 0, -4, -1, false);
                        }

                        if (fSuggestion != null && j1 == i1 && l1 == i1 && fSuggestion.get(var0) instanceof String s2 && !s2.isEmpty()) {
                           guigraphicsextractor1.text(font, s2, font.width(s1), -4, -8355712, false);
                        }

                        if (flag && System.currentTimeMillis() / 300L % 2L == 0L && j1 >= scrollStart && j1 <= l1) {
                           int k3 = font.width(s.substring(scrollStart, j1));
                           if (j1 == i1) {
                              guigraphicsextractor1.text(font, "_", k3, -4, -1, false);
                           } else {
                              guigraphicsextractor1.fill(k3, -5, k3 + 1, 5, -1);
                           }
                        }
                     } finally {
                        guigraphicsextractor1.pose().popMatrix();
                        guigraphicsextractor1.disableScissor();
                     }

                     ZModStyle.widgetEnd();
                     return true;
                  } else {
                     return false;
                  }
               }
            } catch (Throwable throwable1) {
               if (!logged) {
                  logged = true;
                  System.out.println("[Bedrocky] chat input drawing failed, using the normal text box: " + throwable1);
               }

               return false;
            }
         }
      }
   }

   private static Field field(Class<?> var0, String var1) {
      for (Class oclass = var0; oclass != null && oclass != Object.class; oclass = oclass.getSuperclass()) {
         try {
            Field field = oclass.getDeclaredField(var1);
            field.setAccessible(true);
            return field;
         } catch (Throwable throwable) {
         }
      }

      return null;
   }

   private static Method method(Class<?> var0, String var1) {
      try {
         Method method = var0.getMethod(var1);
         method.setAccessible(true);
         return method;
      } catch (Throwable throwable) {
         return null;
      }
   }

   private static void lookup(Object var0) {
      if (!looked) {
         Class oclass = var0.getClass();
         fValue = field(oclass, "value");
         fCursor = field(oclass, "cursorPos");
         fHighlight = field(oclass, "highlightPos");
         fSuggestion = field(oclass, "suggestion");
         fFocused = field(oclass, "focused");
         mValue = method(oclass, "getValue");
         mCursor = method(oclass, "getCursorPosition");
         mFocused = method(oclass, "isFocused");
         looked = true;
      }
   }

   private static String value(Object var0) throws Exception {
      Object object = fValue != null ? fValue.get(var0) : (mValue != null ? mValue.invoke(var0) : null);
      return object == null ? "" : String.valueOf(object);
   }

   private static int cursor(Object var0, int var1) throws Exception {
      if (fCursor != null) {
         return fCursor.getInt(var0);
      } else {
         return mCursor != null ? (Integer)mCursor.invoke(var0) : var1;
      }
   }

   private static boolean focused(Object var0) {
      try {
         return mFocused != null ? (Boolean)mFocused.invoke(var0) : fFocused == null || fFocused.getBoolean(var0);
      } catch (Throwable throwable) {
         return true;
      }
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static boolean isChat(Screen var0) {
      Class oclass = var0.getClass();
      if (oclass == lastChecked) {
         return lastWasChat;
      } else {
         boolean flag = false;

         for (Class oclass1 = oclass; oclass1 != null; oclass1 = oclass1.getSuperclass()) {
            if (oclass1.getName().equals("net.minecraft.client.gui.screens.ChatScreen")) {
               flag = true;
               break;
            }
         }

         lastChecked = oclass;
         lastWasChat = flag;
         return flag;
      }
   }

   private static void vcraftScaled(AbstractWidget var0, GuiGraphicsExtractor var1, Screen var2) {
      zoomed = null;
      if (var2 != null && isChat(var2) && ZChat.input(var2) == var0) {
         try {
            float f = ZText.crisp(Math.max(1.0F, var2.height / 270.0F));
            int i = Math.round(var2.width * 0.119F);
            int j = ZChat.inputX1(var2) - Math.round(var2.width * 0.006F);
            float f1 = var0.getY() + 4.0F;
            if (zoomedY.containsKey(var0)) {
               f1 = zoomedY.get(var0);
            } else {
               zoomedY.put(var0, f1);
            }

            int k = Math.round(i / f);
            int l = Math.round(f1 / f - 4.0F);
            var0.setX(k);
            var0.setY(l);
            var0.setWidth(Math.max(10, Math.round((j - i) / f)));
            if (fTextX == null) {
               fTextX = field(var0.getClass(), "textX");
               fTextY = field(var0.getClass(), "textY");
            }

            if (fTextX != null) {
               fTextX.setInt(var0, k);
            }

            if (fTextY != null) {
               fTextY.setInt(var0, l);
            }

            var1.pose().pushMatrix();
            var1.pose().scale(f, f);
            zoomed = var0;
            ZOOM.put(var0, f);
         } catch (Throwable throwable) {
            zoomed = null;
         }
      }
   }

   public static float zoomOf(Object var0) {
      if (var0 == null) {
         return 1.0F;
      } else if (smallChat()) {
         return 1.0F;
      } else {
         Float f = ZHotbarCompat.vcraft() ? ZOOM.get(var0) : OWN_ZOOM.get(var0);
         return f != null && !(f <= 0.0F) ? f : 1.0F;
      }
   }

   public static void suggestRender(Screen var0, Object var1, GuiGraphicsExtractor var2, int var3, int var4) {
      float f = zoomOf(ZChat.input(var0));
      int i = ZChat.suggestShift(var0);
      var2.pose().pushMatrix();

      try {
         if (f == 1.0F) {
            var2.pose().translate(0.0F, i);
            ((CommandSuggestions)var1).extractRenderState(var2, var3, var4 - i);
         } else {
            float f1 = suggestTy(var0, f, i);
            var2.pose().translate(0.0F, f1);
            var2.pose().scale(f, f);
            ((CommandSuggestions)var1).extractRenderState(var2, Math.round(var3 / f), Math.round((var4 - f1) / f));
         }
      } finally {
         var2.pose().popMatrix();
      }
   }

   private static float suggestTy(Screen var0, float var1, int var2) {
      float f = var0.height - 14 + var2;
      return f - var1 * (var0.height - 14);
   }

   public static boolean suggestClick(Screen var0, Object var1, Object var2) {
      try {
         float f = zoomOf(ZChat.input(var0));
         int i = ZChat.suggestShift(var0);
         Class oclass = var2.getClass();
         double d0 = (Double)oclass.getMethod("x").invoke(var2);
         double d1 = (Double)oclass.getMethod("y").invoke(var2);
         Object object = oclass.getMethod("buttonInfo").invoke(var2);
         double d2;
         double d3;
         if (f == 1.0F) {
            d2 = d0;
            d3 = d1 - i;
         } else {
            float f1 = suggestTy(var0, f, i);
            d2 = d0 / f;
            d3 = (d1 - f1) / f;
         }

         Object object1 = oclass.getConstructors()[0].newInstance(d2, d3, object);

         for (Method method : var1.getClass().getMethods()) {
            if (method.getName().equals("mouseClicked") && method.getParameterCount() == 1) {
               return (Boolean)method.invoke(var1, object1);
            }
         }
      } catch (Throwable throwable) {
         System.out.println("[Bedrocky/Chat] suggestion click " + throwable);
      }

      return false;
   }

   private static void fixPreedit(AbstractWidget var0, float var1) {
      try {
         if (fPreedit == null) {
            fPreedit = field(var0.getClass(), "preeditOverlay");
            fDisplayPos = field(var0.getClass(), "displayPos");
         }

         Object object = fPreedit == null ? null : fPreedit.get(var0);
         if (object == null) {
            return;
         }

         if (mPreeditPos == null || mPreeditPos.getDeclaringClass() != object.getClass()) {
            mPreeditPos = null;

            for (Class oclass = object.getClass(); oclass != null && mPreeditPos == null; oclass = oclass.getSuperclass()) {
               for (Method method : oclass.getDeclaredMethods()) {
                  if (method.getName().equals("updateInputPosition") && method.getParameterCount() == 2) {
                     method.setAccessible(true);
                     mPreeditPos = method;
                     break;
                  }
               }
            }
         }

         if (mPreeditPos == null) {
            return;
         }

         lookup(var0);
         String s = value(var0);
         int k = s.length();
         int l = clamp(cursor(var0, k), 0, k);
         int i1 = fDisplayPos == null ? 0 : clamp(fDisplayPos.getInt(var0), 0, l);
         Font font = Minecraft.getInstance().font;
         int i = fTextX != null ? fTextX.getInt(var0) : var0.getX();
         int j = fTextY != null ? fTextY.getInt(var0) : var0.getY();
         float f = i + font.width(s.substring(i1, l)) + 1;
         mPreeditPos.invoke(object, Math.round(f * var1), Math.round(j * var1));
      } catch (Throwable throwable) {
      }
   }

   public static void end(Object var0, Object var1) {
      if (zoomed != null && zoomed == var0) {
         zoomed = null;

         try {
            ((GuiGraphicsExtractor)var1).pose().popMatrix();
         } catch (Throwable throwable) {
         }

         Float f = ZOOM.get(var0);
         if (f != null && var0 instanceof AbstractWidget abstractwidget) {
            fixPreedit(abstractwidget, f);
         }
      }
   }

   private static Path extraFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("bedrocky-extra.properties");
   }

   public static boolean smallChat() {
      if (small == null) {
         small = false;

         try {
            Properties properties = new Properties();
            Path path = extraFile();
            if (Files.exists(path)) {
               try (BufferedReader bufferedreader = Files.newBufferedReader(path)) {
                  properties.load(bufferedreader);
               }

               small = Boolean.parseBoolean(properties.getProperty("vcraftSmallChat", "false"));
            }
         } catch (Throwable throwable1) {
         }
      }

      return small;
   }

   public static Runnable smallToggle() {
      return () -> {
         small = !smallChat();

         try {
            Properties properties = new Properties();
            Path path = extraFile();
            if (Files.exists(path)) {
               try (BufferedReader bufferedreader = Files.newBufferedReader(path)) {
                  properties.load(bufferedreader);
               }
            }

            properties.setProperty("vcraftSmallChat", String.valueOf(small));

            try (BufferedWriter bufferedwriter = Files.newBufferedWriter(path)) {
               properties.store(bufferedwriter, "Bedrocky extra settings");
            }
         } catch (Throwable throwable2) {
            System.out.println("[Bedrocky] save extra settings: " + throwable2);
         }
      };
   }

   public static String smallTitle() {
      return L.t("Chat fix");
   }

   public static String smallDesc() {
      return L.t("Turn this on if you're experiencing issues with chat");
   }
}
