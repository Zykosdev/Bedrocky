package dev.bedrockui.menu.mixin;

import dev.bedrockui.menu.ZGameTab;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "dev.bedrockui.menu.ZSettings", remap = false)
public abstract class WorldGameTabMixin {
   @Unique
   private Object bedrocky$worldOptions;
   @Unique
   private Object bedrocky$worldNameField;
   @Unique
   private static final ConcurrentHashMap<String, Field> BEDROCKY_GAME_FIELDS = new ConcurrentHashMap<>();
   @Unique
   private static final ConcurrentHashMap<String, Method> BEDROCKY_GAME_METHODS = new ConcurrentHashMap<>();

   @Inject(method = "<init>", at = @At("TAIL"), remap = false, require = 1)
   private void bedrocky$createWorldOptions(Screen var1, CallbackInfo var2) {
      try {
         Class oclass = Class.forName("dev.bedrockui.menu.ZWorldOptions");
         Method method = oclass.getDeclaredMethod("singleplayer");
         method.setAccessible(true);
         Object object = method.invoke(null);
         if (object == null) {
            return;
         }

         Constructor constructor = null;

         for (Constructor constructor1 : oclass.getDeclaredConstructors()) {
            if (constructor1.getParameterCount() == 2 && constructor1.getParameterTypes()[1] == Object.class) {
               constructor = constructor1;
               break;
            }
         }

         if (constructor == null) {
            throw new NoSuchMethodException("ZWorldOptions(Screen, Object)");
         }

         constructor.setAccessible(true);
         this.bedrocky$worldOptions = constructor.newInstance(var1, object);
         Object object2 = Class.forName("net.minecraft.client.Minecraft").getMethod("getInstance").invoke(null);
         bedrocky$setObject(this.bedrocky$worldOptions, "minecraft", object2);
         Object object3 = bedrocky$call(this.bedrocky$worldOptions, "worldData");
         Object object4 = bedrocky$call(object3, "getLevelName");
         String s = object4 == null ? "My World" : String.valueOf(object4);
         Object object1 = this.bedrocky$worldOptions;
         Consumer<String> consumer = var1x -> {
            Object object5 = bedrocky$call(object1, "worldData");
            Runnable runnable = () -> {
               try {
                  bedrocky$renameWorldName(object5, var1x);
               } catch (Throwable throwable1) {
                  System.err.println("[Bedrocky] Could not update the current world name: " + throwable1);
               }
            };
            bedrocky$call(object1, "onServer", runnable);
         };
         Class oclass1 = Class.forName("dev.bedrockui.menu.ZForm$Field");
         Constructor constructor2 = oclass1.getConstructor(String.class, int.class, boolean.class, Consumer.class);
         this.bedrocky$worldNameField = constructor2.newInstance(s, 128, false, consumer);
         bedrocky$call(this, "openTab", 10);
         System.out.println("[Bedrocky] In-game Settings defaulted to World > Game (tab 10).");
      } catch (Throwable throwable) {
         System.err.println("[Bedrocky] Could not initialize the in-game Game settings page: " + throwable);
      }
   }

   @Inject(method = "content", at = @At("HEAD"), cancellable = true, remap = false, require = 1)
   private void bedrocky$renderGamePage(GuiGraphicsExtractor var1, int var2, CallbackInfoReturnable<Integer> var3) {
      if (bedrocky$getInt(this, "tab", 0) == 10) {
         Object object = bedrocky$getObject(this, "filter");
         if (object == null || String.valueOf(object).isBlank()) {
            Object object1 = bedrocky$getObject(this, "bedrocky$worldOptions");
            if (object1 != null) {
               try {
                  var3.setReturnValue(bedrocky$drawGamePage(this, object1, var1, var2));
               } catch (Throwable throwable) {
                  System.err.println("[Bedrocky] In-game Game page renderer failed; using the original content: " + throwable);
               }
            }
         }
      }
   }

   private static int bedrocky$drawGamePage(Object var0, Object var1, Object var2, int var3) throws Exception {
      return ZGameTab.draw(var0, var1, var2, var3);
   }

   @Unique
   private static void bedrocky$renameWorldName(Object var0, String var1) throws Exception {
      if (var0 == null) {
         throw new IllegalStateException("World data is unavailable");
      } else if (var1 != null && !var1.isBlank()) {
         try {
            Method method1 = bedrocky$findMethod(var0.getClass(), "setLevelName", new Object[]{var1});
            method1.invoke(var0, var1);
         } catch (NoSuchMethodException nosuchmethodexception) {
            Object object = bedrocky$getObject(var0, "wrapped");
            if (object != null && object != var0) {
               try {
                  bedrocky$renameWorldName(object, var1);
                  return;
               } catch (NoSuchMethodException | NoSuchFieldException nosuchfieldexception1) {
               }
            }

            Method method = bedrocky$findMethod(var0.getClass(), "getLevelSettings", new Object[0]);
            Object object1 = method.invoke(var0);
            if (object1 == null) {
               throw new IllegalStateException("World settings are unavailable");
            } else {
               Class oclass = object1.getClass();
               Object object2 = bedrocky$call(object1, "gameType");
               Object object3 = bedrocky$call(object1, "difficultySettings");
               Object object4 = bedrocky$call(object1, "allowCommands");
               Object object5 = bedrocky$call(object1, "dataConfiguration");
               Object object6 = bedrocky$call(object1, "lifecycle");
               Object object7 = null;

               for (Constructor constructor : oclass.getDeclaredConstructors()) {
                  Class[] aclass = constructor.getParameterTypes();
                  if (aclass.length == 6 && aclass[0] == String.class && aclass[3] == boolean.class) {
                     constructor.setAccessible(true);
                     object7 = constructor.newInstance(var1, object2, object3, Boolean.TRUE.equals(object4), object5, object6);
                     break;
                  }
               }

               if (object7 == null) {
                  throw new NoSuchMethodException("LevelSettings six-component constructor");
               } else {
                  for (Class oclass1 = var0.getClass(); oclass1 != null; oclass1 = oclass1.getSuperclass()) {
                     try {
                        Field field = oclass1.getDeclaredField("settings");
                        field.setAccessible(true);
                        field.set(var0, object7);
                        return;
                     } catch (NoSuchFieldException nosuchfieldexception) {
                     }
                  }

                  throw new NoSuchFieldException("PrimaryLevelData.settings");
               }
            }
         }
      }
   }

   @Unique
   private static Object bedrocky$call(Object var0, String var1, Object... var2) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Method method = bedrocky$findMethod(var0.getClass(), var1, var2);
            return method.invoke(var0, var2);
         } catch (Throwable throwable) {
            return null;
         }
      }
   }

   @Unique
   private static void bedrocky$callQuiet(Object var0, String var1, Object... var2) {
      bedrocky$call(var0, var1, var2);
   }

   @Unique
   private static Method bedrocky$findMethod(Class<?> var0, String var1, Object[] var2) throws Exception {
      StringBuilder stringbuilder = new StringBuilder(var0.getName()).append('#').append(var1).append('/');

      for (Object object : var2) {
         stringbuilder.append(object == null ? "null" : object.getClass().getName()).append(';');
      }

      String s = stringbuilder.toString();
      Method method1 = BEDROCKY_GAME_METHODS.get(s);
      if (method1 != null) {
         return method1;
      } else {
         for (Class oclass1 = var0; oclass1 != null; oclass1 = oclass1.getSuperclass()) {
            for (Method method : oclass1.getDeclaredMethods()) {
               if (method.getName().equals(var1) && method.getParameterCount() == var2.length) {
                  Class[] aclass = method.getParameterTypes();
                  boolean flag = true;

                  for (int i = 0; i < aclass.length; i++) {
                     if (var2[i] != null) {
                        Class oclass = var2[i].getClass();
                        if ((
                              !aclass[i].isPrimitive()
                                 || (aclass[i] != int.class || oclass != Integer.class)
                                    && (aclass[i] != boolean.class || oclass != Boolean.class)
                                    && (aclass[i] != float.class || oclass != Float.class)
                                    && (aclass[i] != double.class || oclass != Double.class)
                                    && (aclass[i] != long.class || oclass != Long.class)
                           )
                           && !aclass[i].isAssignableFrom(oclass)) {
                           flag = false;
                           break;
                        }
                     }
                  }

                  if (flag) {
                     method.setAccessible(true);
                     BEDROCKY_GAME_METHODS.putIfAbsent(s, method);
                     return method;
                  }
               }
            }
         }

         throw new NoSuchMethodException(var1);
      }
   }

   @Unique
   private static int bedrocky$int(Object var0, String var1, Object... var2) {
      try {
         return ((Number)bedrocky$findMethod(var0.getClass(), var1, var2).invoke(var0, var2)).intValue();
      } catch (Throwable throwable) {
         throw new IllegalStateException("Cannot call " + var1, throwable);
      }
   }

   @Unique
   private static int bedrocky$intValue(Object var0, int var1) {
      return var0 instanceof Number number ? number.intValue() : var1;
   }

   @Unique
   private static Object bedrocky$getObject(Object var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         try {
            String s = var0.getClass().getName() + "#" + var1;
            Field field = BEDROCKY_GAME_FIELDS.get(s);
            if (field == null) {
               for (Class oclass = var0.getClass(); oclass != null; oclass = oclass.getSuperclass()) {
                  try {
                     field = oclass.getDeclaredField(var1);
                     BEDROCKY_GAME_FIELDS.putIfAbsent(s, field);
                     break;
                  } catch (NoSuchFieldException nosuchfieldexception) {
                  }
               }
            }

            if (field != null) {
               field.setAccessible(true);
               return field.get(var0);
            }
         } catch (Throwable throwable) {
         }

         return null;
      }
   }

   @Unique
   private static void bedrocky$setObject(Object var0, String var1, Object var2) throws Exception {
      String s = var0.getClass().getName() + "#" + var1;
      Field field = BEDROCKY_GAME_FIELDS.get(s);
      if (field == null) {
         for (Class oclass = var0.getClass(); oclass != null; oclass = oclass.getSuperclass()) {
            try {
               field = oclass.getDeclaredField(var1);
               BEDROCKY_GAME_FIELDS.putIfAbsent(s, field);
               break;
            } catch (NoSuchFieldException nosuchfieldexception) {
            }
         }
      }

      if (field == null) {
         throw new NoSuchFieldException(var1);
      } else {
         field.setAccessible(true);
         field.set(var0, var2);
      }
   }

   @Unique
   private static int bedrocky$getInt(Object var0, String var1, int var2) {
      try {
         String s = var0.getClass().getName() + "#" + var1;
         Field field = BEDROCKY_GAME_FIELDS.get(s);
         if (field == null) {
            for (Class oclass = var0.getClass(); oclass != null; oclass = oclass.getSuperclass()) {
               try {
                  field = oclass.getDeclaredField(var1);
                  BEDROCKY_GAME_FIELDS.putIfAbsent(s, field);
                  break;
               } catch (NoSuchFieldException nosuchfieldexception) {
               }
            }
         }

         if (field == null) {
            return var2;
         } else {
            field.setAccessible(true);
            return field.getInt(var0);
         }
      } catch (Throwable throwable) {
         return var2;
      }
   }
}
