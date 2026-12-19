package dev.bedrockui.menu;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public final class ZHot {
   private static final Set<String> QUEUED = Set.of("planChange", "accept", "acceptAtNextStart", "fetchPack", "togglePack");
   private static CompletableFuture<?> tail = CompletableFuture.completedFuture(null);

   private ZHot() {
   }

   private static List<Class<?>> publicTypes(Class<?> var0) {
      ArrayList arraylist = new ArrayList();
      HashSet hashset = new HashSet();
      ArrayDeque arraydeque = new ArrayDeque();
      arraydeque.add(var0);

      while (!arraydeque.isEmpty()) {
         Class oclass = (Class)arraydeque.poll();
         if (oclass != null && hashset.add(oclass)) {
            if (Modifier.isPublic(oclass.getModifiers()) && !oclass.isHidden()) {
               if (oclass.isInterface()) {
                  arraylist.add(0, oclass);
               } else {
                  arraylist.add(oclass);
               }
            }

            if (oclass.getSuperclass() != null) {
               arraydeque.add(oclass.getSuperclass());
            }

            for (Class oclass1 : oclass.getInterfaces()) {
               arraydeque.add(oclass1);
            }
         }
      }

      return arraylist;
   }

   private static boolean fits(Method var0, String var1, Object[] var2) {
      if (var0.getName().equals(var1) && var0.getParameterCount() == var2.length) {
         Class[] aclass = var0.getParameterTypes();

         for (int i = 0; i < var2.length; i++) {
            if (var2[i] != null && !aclass[i].isPrimitive() && !aclass[i].isInstance(var2[i])) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public static Object call(Object var0, String var1, Object... var2) throws Exception {
      if (var2 == null) {
         var2 = new Object[0];
      }

      if (QUEUED.contains(var1) && var0.getClass().getName().startsWith("dev.moon.hotwire")) {
         Object[] aobject = var2;
         synchronized (ZHot.class) {
            CompletableFuture completablefuture = tail.<Object>handle((var0x, var1x) -> null)
               .thenCompose(
                  var3x -> {
                     try {
                        Object object = direct(var0, var1, aobject);
                        return object instanceof CompletableFuture completablefuture1
                           ? completablefuture1.thenApply(var0xx -> var0xx)
                           : CompletableFuture.completedFuture(object);
                     } catch (Throwable throwable1) {
                        Throwable throwable = throwable1 instanceof InvocationTargetException ? throwable1.getCause() : throwable1;
                        return CompletableFuture.failedFuture(throwable);
                     }
                  }
               );
            tail = completablefuture;
            return completablefuture;
         }
      } else {
         return direct(var0, var1, var2);
      }
   }

   static Object direct(Object var0, String var1, Object... var2) throws Exception {
      for (Class oclass : publicTypes(var0.getClass())) {
         for (Method method : oclass.getMethods()) {
            if (fits(method, var1, var2) && Modifier.isPublic(method.getDeclaringClass().getModifiers())) {
               try {
                  return method.invoke(var0, var2);
               } catch (IllegalAccessException illegalaccessexception) {
               }
            }
         }
      }

      for (Method method1 : var0.getClass().getMethods()) {
         if (fits(method1, var1, var2)) {
            method1.setAccessible(true);
            return method1.invoke(var0, var2);
         }
      }

      throw new NoSuchMethodException(var0.getClass().getName() + "." + var1);
   }
}
