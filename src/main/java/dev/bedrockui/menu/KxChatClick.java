package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class KxChatClick {
   private static final Map<Object, Object[]> tags = Collections.synchronizedMap(new WeakHashMap<>());
   private static final List<Object[]> drawn = new ArrayList<>();
   private static boolean mappedChecked;
   private static boolean mapped;
   private static boolean logged;
   private static Method kmForName;
   private static Method kmGetMethod;

   private KxChatClick() {
   }

   public static void tag(Object var0, Object var1, List<?> var2, int var3) {
      if (var0 != null) {
         tags.put(var0, new Object[]{var1, var2, var3});
      }
   }

   public static void begin() {
      synchronized (drawn) {
         drawn.clear();
      }
   }

   public static void drawn(Object var0, int var1, double var2, float var4, Object var5) {
      Object[] aobject = tags.get(var0);
      if (aobject != null) {
         synchronized (drawn) {
            drawn.add(new Object[]{var0, var1, var2, var4, var5, aobject});
         }
      }
   }

   private static void mapCheck() {
      if (!mappedChecked) {
         mappedChecked = true;

         try {
            Class oclass = Class.forName("dev.bedrockui.menu.KxMap");
            kmForName = oclass.getMethod("forName", String.class);
            kmGetMethod = oclass.getMethod("getMethod", Class.class, String.class, Class[].class);
            mapped = true;
         } catch (Throwable throwable) {
         }
      }
   }

   private static Class<?> cls(String var0) throws Exception {
      mapCheck();
      return mapped ? (Class)kmForName.invoke(null, var0) : Class.forName(var0, false, KxChatClick.class.getClassLoader());
   }

   private static Method method(Class<?> var0, String var1, Class<?>... var2) throws Exception {
      mapCheck();
      Method method = mapped ? (Method)kmGetMethod.invoke(null, var0, var1, var2) : var0.getMethod(var1, var2);
      method.setAccessible(true);
      return method;
   }

   private static String str(Object var0) throws Exception {
      return String.valueOf(method(var0.getClass(), "getString").invoke(var0));
   }

   public static boolean click(Object var0, double var1, double var3) {
      try {
         Object[] aobject = null;
         synchronized (drawn) {
            for (Object[] aobject1 : drawn) {
               double d0 = (Double)aobject1[2];
               float f = (Float)aobject1[3];
               int i = (Integer)aobject1[1];
               double d1 = (var1 - f) / d0;
               double d2 = var3 / d0;
               if (d2 >= i && d2 < i + 11 && d1 >= 3.0) {
                  aobject = aobject1;
                  break;
               }
            }
         }

         if (aobject == null) {
            return false;
         } else {
            Object[] aobject2 = (Object[])aobject[5];
            Object object = aobject2[0];
            List list = (List)aobject2[1];
            int j1 = (Integer)aobject2[2];
            String s = String.valueOf(list.get(j1));
            double d3 = (var1 - ((Float)aobject[3]).floatValue()) / (Double)aobject[2] - 3.0;
            Object object1 = aobject[4];
            Method method = method(object1.getClass(), "width", String.class);
            int k1 = -1;

            for (int j = 0; j < s.length(); j++) {
               int k = (Integer)method.invoke(object1, s.substring(0, j));
               int l = (Integer)method.invoke(object1, s.substring(0, j + 1));
               if (d3 >= k && d3 < l) {
                  k1 = j;
                  break;
               }
            }

            if (k1 < 0) {
               return false;
            } else {
               String s2 = str(object);
               int l1 = 0;

               for (int i2 = 0; i2 < j1; i2++) {
                  String s1 = String.valueOf(list.get(i2));
                  int i1 = s2.indexOf(s1, l1);
                  if (i1 >= 0) {
                     l1 = i1 + s1.length();
                  }
               }

               int j2 = s2.indexOf(s, l1);
               if (j2 < 0) {
                  j2 = s2.indexOf(s);
               }

               if (j2 < 0) {
                  return false;
               } else {
                  Object object2 = eventAt(object, j2 + k1);
                  return object2 == null ? false : run(var0, object2);
               }
            }
         }
      } catch (Throwable throwable) {
         if (!logged) {
            logged = true;
            System.out.println("[Orevista/Chat] click " + throwable);
         }

         return false;
      }
   }

   private static Object eventAt(Object var0, int var1) throws Exception {
      Class oclass = cls("net.minecraft.network.chat.Style");
      Class oclass1 = cls("net.minecraft.network.chat.ClickEvent");
      String s = str(var0);
      List list = null;

      for (Method method : var0.getClass().getMethods()) {
         if (method.getParameterCount() == 0 && List.class.isAssignableFrom(method.getReturnType())) {
            try {
               method.setAccessible(true);
               List list1 = (List)method.invoke(var0);
               StringBuilder stringbuilder = new StringBuilder();

               for (Object object : list1) {
                  stringbuilder.append(str(object));
               }

               if (stringbuilder.toString().equals(s) && (list == null || list1.size() > list.size())) {
                  list = list1;
               }
            } catch (Throwable throwable) {
            }
         }
      }

      if (list == null) {
         return null;
      } else {
         int i = 0;

         for (Object object1 : list) {
            String s1 = str(object1);
            if (var1 >= i && var1 < i + s1.length()) {
               Object object2 = null;

               for (Method method1 : object1.getClass().getMethods()) {
                  if (method1.getParameterCount() == 0 && method1.getReturnType() == oclass) {
                     method1.setAccessible(true);
                     object2 = method1.invoke(object1);
                     break;
                  }
               }

               if (object2 == null) {
                  return null;
               }

               for (Method method2 : oclass.getMethods()) {
                  if (method2.getParameterCount() == 0 && oclass1.isAssignableFrom(method2.getReturnType())) {
                     method2.setAccessible(true);
                     return method2.invoke(object2);
                  }
               }

               return null;
            }

            i += s1.length();
         }

         return null;
      }
   }

   private static Object first(Object var0) throws Exception {
      RecordComponent[] arecordcomponent = var0.getClass().getRecordComponents();
      if (arecordcomponent != null && arecordcomponent.length != 0) {
         Method method = arecordcomponent[0].getAccessor();
         method.setAccessible(true);
         return method.invoke(var0);
      } else {
         return null;
      }
   }

   private static boolean run(Object var0, Object var1) throws Exception {
      if (cls("net.minecraft.network.chat.ClickEvent$RunCommand").isInstance(var1)) {
         String s = String.valueOf(first(var1)).trim();
         if (s.startsWith("/")) {
            s = s.substring(1);
         }

         if (s.isEmpty()) {
            return false;
         } else {
            Method method2 = ZChat.class.getDeclaredMethod("run", cls("net.minecraft.client.gui.screens.Screen"), String.class);
            method2.setAccessible(true);
            method2.invoke(null, var0, "/" + s);
            ZSound.click();
            return true;
         }
      } else if (cls("net.minecraft.network.chat.ClickEvent$SuggestCommand").isInstance(var1)) {
         Method method1 = ZChat.class.getDeclaredMethod("type", cls("net.minecraft.client.gui.screens.Screen"), String.class);
         method1.setAccessible(true);
         method1.invoke(null, var0, String.valueOf(first(var1)));
         ZSound.click();
         return true;
      } else if (cls("net.minecraft.network.chat.ClickEvent$OpenUrl").isInstance(var1)) {
         Class oclass = cls("net.minecraft.client.gui.screens.Screen");
         Method method = method(cls("net.minecraft.client.gui.screens.ConfirmLinkScreen"), "confirmLinkNow", oclass, String.class);
         method.invoke(null, var0, String.valueOf(first(var1)));
         ZSound.click();
         return true;
      } else if (cls("net.minecraft.network.chat.ClickEvent$CopyToClipboard").isInstance(var1)) {
         if (copy(String.valueOf(first(var1)))) {
            ZSound.click();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean copy(String var0) {
      try {
         Class oclass = cls("net.minecraft.client.Minecraft");
         Object object = method(oclass, "getInstance").invoke(null);
         Object object1 = method(oclass, "getWindow").invoke(object);
         long i = 0L;

         for (String s : new String[]{"handle", "getWindow"}) {
            try {
               i = ((Number)method(object1.getClass(), s).invoke(object1)).longValue();
               if (i != 0L) {
                  break;
               }
            } catch (Throwable throwable) {
            }
         }

         if (i == 0L) {
            for (Method method : object1.getClass().getMethods()) {
               if (method.getParameterCount() == 0 && method.getReturnType() == long.class) {
                  i = (Long)method.invoke(object1);
                  if (i != 0L) {
                     break;
                  }
               }
            }
         }

         Class oclass1 = Class.forName("org.lwjgl.glfw.GLFW", true, KxChatClick.class.getClassLoader());
         oclass1.getMethod("glfwSetClipboardString", long.class, CharSequence.class).invoke(null, i, var0);
         return true;
      } catch (Throwable throwable1) {
         return false;
      }
   }
}
