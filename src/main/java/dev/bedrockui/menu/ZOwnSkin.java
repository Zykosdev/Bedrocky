package dev.bedrockui.menu;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class ZOwnSkin {
   private static Method mBody;
   private static Method mCape;
   private static Method mElytra;
   private static Method mModel;
   private static Method mSecure;
   private static Constructor<?> ctor;
   private static Constructor<?> dl;
   private static Class<?> modelType;
   private static Class<?> skinClass;
   private static Object lastIn;
   private static Identifier lastTex;
   private static boolean lastSlim;
   private static Object lastOut;
   private static Field stateId;
   private static Field stateSkin;
   private static Object patchedInfo;
   private static Identifier patchedTex;
   private static boolean patchedSlim;
   private static volatile long noticeUntil;
   private static boolean refreshLogged;

   private ZOwnSkin() {
   }

   private static Identifier newTex() {
      return ZSkins.changed ? ZSkins.currentTex : null;
   }

   private static boolean slim() {
      return "SLIM".equalsIgnoreCase(ZSkins.currentVariant);
   }

   private static void init(Class<?> var0) throws Exception {
      if (ctor == null) {
         mBody = var0.getMethod("body");
         mCape = var0.getMethod("cape");
         mElytra = var0.getMethod("elytra");
         mModel = var0.getMethod("model");
         mSecure = var0.getMethod("secure");
         Class oclass = Class.forName("net.minecraft.core.ClientAsset$Texture");
         modelType = mModel.getReturnType();
         ctor = var0.getConstructor(oclass, oclass, oclass, modelType, boolean.class);
         dl = Class.forName("net.minecraft.core.ClientAsset$DownloadedTexture").getConstructor(Identifier.class, String.class);
         skinClass = var0;
      }
   }

   private static Object rebuild(Object var0, Identifier var1, boolean var2) throws Exception {
      if (var0 == lastIn && var1 == lastTex && var2 == lastSlim && lastOut != null) {
         return lastOut;
      } else {
         init(var0.getClass());
         Object object = dl.newInstance(var1, "");
         Object object1 = modelType.getField(var2 ? "SLIM" : "WIDE").get(null);
         Object object2 = ctor.newInstance(object, mCape.invoke(var0), mElytra.invoke(var0), object1, mSecure.invoke(var0));
         lastIn = var0;
         lastTex = var1;
         lastSlim = var2;
         lastOut = object2;
         return object2;
      }
   }

   private static boolean alreadyNew(Object var0, Identifier var1) {
      try {
         init(var0.getClass());
         Object object = mBody.invoke(var0);
         Method method = object.getClass().getMethod("texturePath");
         return var1.equals(method.invoke(object));
      } catch (Throwable throwable) {
         return false;
      }
   }

   public static Object ownSkin(Object var0, Object var1) {
      Object object = ZCapes.ownSkin(var0, var1);

      try {
         Minecraft minecraft = Minecraft.getInstance();
         Identifier identifier = newTex();
         return object != null && identifier != null && minecraft.player != null && var0 == minecraft.player ? rebuild(object, identifier, slim()) : object;
      } catch (Throwable throwable) {
         return object;
      }
   }

   public static void apply(Object var0) {
      ZCapes.apply(var0);

      try {
         Minecraft minecraft = Minecraft.getInstance();
         Identifier identifier = newTex();
         if (identifier == null || minecraft.player == null) {
            return;
         }

         if (stateId == null) {
            stateId = var0.getClass().getField("id");
            stateSkin = var0.getClass().getField("skin");
         }

         if (stateId.getInt(var0) != minecraft.player.getId()) {
            return;
         }

         Object object = stateSkin.get(var0);
         if (object != null && !alreadyNew(object, identifier)) {
            stateSkin.set(var0, rebuild(object, identifier, slim()));
         }
      } catch (Throwable throwable) {
      }
   }

   public static void tick() {
      try {
         Identifier identifier = newTex();
         Minecraft minecraft = Minecraft.getInstance();
         if (identifier == null || minecraft.player == null) {
            return;
         }

         Object object = minecraft.getClass().getMethod("getConnection").invoke(minecraft);
         if (object == null) {
            return;
         }

         UUID uuid = (UUID)minecraft.player.getClass().getMethod("getUUID").invoke(minecraft.player);
         Object object1 = object.getClass().getMethod("getPlayerInfo", UUID.class).invoke(object, uuid);
         boolean flag = slim();
         if (object1 == null || object1 == patchedInfo && identifier == patchedTex && flag == patchedSlim) {
            return;
         }

         for (Class oclass = object1.getClass(); oclass != null && oclass != Object.class; oclass = oclass.getSuperclass()) {
            for (Field field : oclass.getDeclaredFields()) {
               if (!Modifier.isStatic(field.getModifiers()) && Supplier.class.isAssignableFrom(field.getType())) {
                  field.setAccessible(true);
                  Supplier supplier = (Supplier)field.get(object1);
                  Object object2 = supplier == null ? null : supplier.get();
                  if (object2 != null) {
                     if (skinClass == null) {
                        if (!object2.getClass().getName().equals("net.minecraft.world.entity.player.PlayerSkin")) {
                           continue;
                        }

                        init(object2.getClass());
                     }

                     if (skinClass.isInstance(object2)) {
                        Object object3 = rebuild(object2, identifier, flag);
                        field.set(object1, (Supplier<Object>)() -> object3);
                        patchedInfo = object1;
                        patchedTex = identifier;
                        patchedSlim = flag;
                        return;
                     }
                  }
               }
            }
         }

         patchedInfo = object1;
         patchedTex = identifier;
         patchedSlim = flag;
      } catch (Throwable throwable) {
      }
   }

   public static void changed() {
      noticeUntil = System.currentTimeMillis() + 9000L;
      patchedInfo = null;
      tick();
   }

   public static void drawNotice(GuiGraphicsExtractor var0) {
      long i = noticeUntil - System.currentTimeMillis();
      if (i > 0L) {
         try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null) {
               return;
            }

            float f = Math.min(1.0F, (float)i / 600.0F);
            int j = Math.max(8, Math.round(f * 255.0F));
            String s = L.t("Skin changed");
            String s1 = L.t("Still see the old one? Respawn or rejoin the world");
            int k = Math.max(minecraft.font.width(s), minecraft.font.width(s1));
            int l = var0.guiWidth();
            int i1 = var0.guiHeight();
            int j1 = l - 4;
            int k1 = j1 - k - 10;
            int l1 = i1 - 4;
            int i2 = l1 - 26;
            var0.fill(k1, i2, j1, l1, Math.round(f * 176.0F) << 24 | 1052688);
            var0.fill(k1, i2, k1 + 2, l1, j << 24 | 3966247);
            ZText.draw(var0, minecraft.font, s, k1 + 6, i2 + 8, 1.0F, j << 24 | 16777215, false, false);
            ZText.draw(var0, minecraft.font, s1, k1 + 6, i2 + 19, 1.0F, j << 24 | 13158600, false, false);
         } catch (Throwable throwable) {
         }
      }
   }

   public static void refreshCaches(Object var0) {
      try {
         Object object = var0.getClass().getMethod("getSkinManager").invoke(var0);

         for (Class oclass = object.getClass(); oclass != null && oclass != Object.class; oclass = oclass.getSuperclass()) {
            for (Field field : oclass.getDeclaredFields()) {
               if (!Modifier.isStatic(field.getModifiers()) && !field.getType().isPrimitive()) {
                  Object object1;
                  try {
                     field.setAccessible(true);
                     object1 = field.get(object);
                  } catch (Throwable throwable) {
                     continue;
                  }

                  if (object1 != null) {
                     Method method = publicNoArg(object1.getClass(), "invalidateAll");
                     if (method != null) {
                        method.invoke(object1);
                     }
                  }
               }
            }
         }
      } catch (Throwable throwable1) {
         if (!refreshLogged) {
            refreshLogged = true;
            System.out.println("[Orevista] skin refresh " + throwable1);
         }
      }
   }

   private static Method publicNoArg(Class<?> var0, String var1) {
      ArrayDeque arraydeque = new ArrayDeque();
      HashSet hashset = new HashSet();
      arraydeque.add(var0);

      while (!arraydeque.isEmpty()) {
         Class oclass = (Class)arraydeque.poll();
         if (hashset.add(oclass)) {
            if (Modifier.isPublic(oclass.getModifiers())) {
               try {
                  Method method = oclass.getMethod(var1);
                  if (Modifier.isPublic(method.getDeclaringClass().getModifiers())) {
                     return method;
                  }
               } catch (NoSuchMethodException nosuchmethodexception) {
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

      return null;
   }
}
