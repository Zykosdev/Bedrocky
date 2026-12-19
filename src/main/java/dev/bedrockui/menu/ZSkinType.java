package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class ZSkinType {
   private static Method blankM;
   private static Method capeM;
   private static Method entryM;
   private static Method toastM;
   private static Field addF;
   private static Field pushedF;
   static volatile ZSkins.Skin committed;
   private static volatile ZSkins.Skin queued;
   private static volatile Thread waiter;
   private static final int BLACK = -16777216;
   private static final int WHITE = -1;
   private static final int GREY = -3815995;
   private static final int GREY_SHADOW = -11184811;
   private static final int TITLE = -11776948;
   private static final int PANEL = -14671840;
   private static final int PANEL_EDGE = -13027015;
   private static final int BTN_OUT = -15592942;
   private static final int BTN_HI = -592138;
   private static final int BTN_FILL = -3815995;
   private static final int BTN_LO = -10197916;
   private static Field confirmF;

   private ZSkinType() {
   }

   public static boolean pipActive() {
      if (ZOrevista.previewing) {
         return true;
      } else {
         try {
            if (pushedF == null) {
               pushedF = Class.forName("dev.bedrockui.ContainerAnim").getDeclaredField("pushed");
               pushedF.setAccessible(true);
            }

            return pushedF.getBoolean(null);
         } catch (Throwable throwable) {
            return false;
         }
      }
   }

   static Supplier<?> live(ZWardrobe var0, Supplier<?> var1) {
      if (var0.tab != 1) {
         return var1;
      } else {
         Object[] aobject = new Object[4];
         return () -> {
            try {
               Identifier identifier = null;
               boolean flag = false;
               Identifier identifier1 = null;
               int i = var0.selected;
               List list = ZSkins.library;
               if (i >= 0 && i < list.size()) {
                  ZSkins.Skin zskins$skin1 = (ZSkins.Skin)list.get(i);
                  identifier = ZSkins.texture(zskins$skin1);
                  flag = zskins$skin1.slim;
                  identifier1 = cape(var0);
               } else if (i == -2) {
                  ZSkins.Skin zskins$skin = blank();
                  identifier = zskins$skin == null ? null : ZSkins.texture(zskins$skin);
               }

               if (identifier == null) {
                  return var1 == null ? null : var1.get();
               } else {
                  if (aobject[3] == null || aobject[0] != identifier || !Objects.equals(aobject[1], identifier1) || !Boolean.valueOf(flag).equals(aobject[2])) {
                     aobject[0] = identifier;
                     aobject[1] = identifier1;
                     aobject[2] = flag;
                     aobject[3] = ZSkin.playerSkin(identifier, identifier1, flag);
                  }

                  return aobject[3] != null ? aobject[3] : (var1 == null ? null : var1.get());
               }
            } catch (Throwable throwable) {
               return var1 == null ? null : var1.get();
            }
         };
      }
   }

   private static ZSkins.Skin blank() {
      try {
         if (blankM == null) {
            blankM = ZWardrobe.class.getDeclaredMethod("blank");
            blankM.setAccessible(true);
         }

         return (ZSkins.Skin)blankM.invoke(null);
      } catch (Throwable throwable) {
         return null;
      }
   }

   private static Identifier cape(ZWardrobe var0) {
      try {
         if (capeM == null) {
            capeM = ZWardrobe.class.getDeclaredMethod("capeTex");
            capeM.setAccessible(true);
         }

         return (Identifier)capeM.invoke(var0);
      } catch (Throwable throwable) {
         return null;
      }
   }

   static boolean homeCurrent(ZWardrobe var0, Object var1) {
      if (var1 == null) {
         return false;
      } else {
         try {
            if (addF == null) {
               addF = ZWardrobe.class.getDeclaredField("ADD");
               addF.setAccessible(true);
            }

            return var1 != addF.get(null);
         } catch (Throwable throwable) {
            return true;
         }
      }
   }

   static void noButton(
      ZB var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, String[] var7, int var8, boolean var9, Runnable var10
   ) {
   }

   static void beforeTab(ZWardrobe var0, int var1) {
      commit(var0);
   }

   static void afterTab(ZWardrobe var0) {
      if (var0.tab == 1) {
         ZSkins.Skin zskins$skin = committed != null ? committed : ZSkins.activeSkin();
         int i = zskins$skin == null ? -1 : ZSkins.library.indexOf(zskins$skin);
         var0.selected = i;
      } else if (var0.tab == 0) {
         var0.centered = false;
         ZSkins.Skin zskins$skin1 = committed;
         if (zskins$skin1 != null) {
            int j = entries(var0).indexOf(zskins$skin1);
            if (j >= 0) {
               var0.center = j;
               var0.centered = true;
            }
         }
      }
   }

   static void onClose(ZWardrobe var0) {
      commit(var0);
   }

   private static List<Object> entries(ZWardrobe var0) {
      try {
         Method method = ZWardrobe.class.getDeclaredMethod("entries");
         method.setAccessible(true);
         return (List<Object>)method.invoke(var0);
      } catch (Throwable throwable) {
         return List.of();
      }
   }

   private static ZSkins.Skin pending(ZWardrobe var0) {
      try {
         if (var0.tab == 1) {
            int i = var0.selected;
            List list = ZSkins.library;
            return i >= 0 && i < list.size() ? (ZSkins.Skin)list.get(i) : null;
         }

         if (var0.tab == 0) {
            if (entryM == null) {
               entryM = ZWardrobe.class.getDeclaredMethod("entry", int.class);
               entryM.setAccessible(true);
            }

            return entryM.invoke(var0, var0.center) instanceof ZSkins.Skin zskins$skin ? zskins$skin : null;
         }
      } catch (Throwable throwable) {
      }

      return null;
   }

   static void commit(ZWardrobe var0) {
      ZSkins.Skin zskins$skin = pending(var0);
      if (zskins$skin != null && ZSkins.library.contains(zskins$skin)) {
         ZSkins.Skin zskins$skin1 = committed != null ? committed : ZSkins.activeSkin();
         boolean flag = committed != null ? committed.slim : "SLIM".equalsIgnoreCase(ZSkins.currentVariant);
         if (zskins$skin != zskins$skin1 || zskins$skin.slim != flag) {
            committed = zskins$skin;
            send(var0, zskins$skin);
         }
      }
   }

   private static void send(ZWardrobe var0, ZSkins.Skin var1) {
      if (!ZSkins.busy) {
         ZSkins.texture(var1);
         ZSkins.upload(var1, var2x -> {
            if (var2x == null) {
               if (committed == var1) {
                  committed = null;
               }

               ZFriends.resetSelfFace();
               ZOwnSkin.changed();
               if (var0.tab == 0) {
                  int i = entries(var0).indexOf(var1);
                  if (i >= 0) {
                     var0.center = i;
                     var0.centered = true;
                  }
               }

               toast(var0, L.t("Done! You're now wearing this skin"));
            } else {
               if (committed == var1) {
                  committed = null;
               }

               toast(var0, var2x);
            }
         });
      } else {
         queued = var1;
         if (waiter == null || !waiter.isAlive()) {
            Thread thread = new Thread(() -> {
               try {
                  for (int i = 0; i < 600 && ZSkins.busy; i++) {
                     Thread.sleep(100L);
                  }
               } catch (InterruptedException interruptedexception) {
                  return;
               }

               Minecraft.getInstance().execute(() -> {
                  ZSkins.Skin zskins$skin = queued;
                  queued = null;
                  if (zskins$skin != null) {
                     send(var0, zskins$skin);
                  }
               });
            }, "Bedrocky skin apply");
            thread.setDaemon(true);
            waiter = thread;
            thread.start();
         }
      }
   }

   private static void toast(ZWardrobe var0, String var1) {
      try {
         if (toastM == null) {
            toastM = ZWardrobe.class.getDeclaredMethod("toast", String.class);
            toastM.setAccessible(true);
         }

         toastM.invoke(var0, var1);
      } catch (Throwable throwable) {
         System.out.println("[Bedrocky] " + var1);
      }
   }

   static void draw(ZWardrobe var0, GuiGraphicsExtractor var1, int var2, int var3) {
      ZSkins.Skin zskins$skin = var0.chooseFor;
      if (zskins$skin != null) {
         ZB zb = var0.b;
         Font font = Minecraft.getInstance().font;
         zb.begin(var0.width, var0.height, font, var2, var3);
         zb.noBar = true;
         box(var1, zb, 144.0F, 34.0F, 336.0F, 234.0F, -16777216);
         box(var1, zb, 145.0F, 35.0F, 335.0F, 233.0F, -1);
         box(var1, zb, 147.0F, 37.0F, 335.0F, 233.0F, -11184811);
         box(var1, zb, 147.0F, 37.0F, 333.0F, 231.0F, -3815995);
         ZText.draw(var1, font, L.t("SKIN TYPE"), zb.X(240.0F), zb.Y(46.5F), zb.big() * 0.93F, -11776948, true, true);
         box(var1, zb, 151.0F, 56.0F, 327.0F, 229.0F, -1);
         box(var1, zb, 151.0F, 56.0F, 326.0F, 228.0F, -13027015);
         box(var1, zb, 152.0F, 57.0F, 326.0F, 228.0F, -14671840);
         float f = zb.big();
         int i = 0;

         for (String s : ZText.wrap(font, L.t("Choose the correct model type for your skin"), zb.X(162.0F), f)) {
            ZText.draw(var1, font, s, zb.X(160.0F), zb.Y(68.0F + 10.0F * i), f, -1, false, false);
            i++;
         }

         Identifier identifier = ZSkins.texture(zskins$skin);
         button(var0, var1, zb, identifier, zskins$skin, 156.0F, 100.0F, 235.0F, 222.0F, true);
         button(var0, var1, zb, identifier, zskins$skin, 244.0F, 100.0F, 323.0F, 222.0F, false);
         var0.nav.draw(var1, zb.boxes, Math.max(1, var0.height / 270));
      }
   }

   private static void button(
      ZWardrobe var0, GuiGraphicsExtractor var1, ZB var2, Identifier var3, ZSkins.Skin var4, float var5, float var6, float var7, float var8, boolean var9
   ) {
      int i = var2.X(var5);
      int j = var2.Y(var6);
      int k = var2.X(var7);
      int l = var2.Y(var8);
      box(var1, var2, var5, var6, var7, var8, -15592942);
      box(var1, var2, var5 + 1.0F, var6 + 1.0F, var7 - 1.0F, var8 - 1.0F, -592138);
      box(var1, var2, var5 + 2.0F, var6 + 2.0F, var7 - 1.0F, var8 - 1.0F, -10197916);
      box(var1, var2, var5 + 2.0F, var6 + 2.0F, var7 - 2.0F, var8 - 2.0F, -3815995);
      if (var3 != null) {
         float f = var2.Y(1000.0F) / 1000.0F * 2.84F;
         float f1 = (i + k) / 2.0F;
         float f2 = var2.Y(var6 + 16.5F);
         figure(var1, var3, f1 - 8.0F * f, f2, f, var9);
      }

      var2.hit(i, j, k, l, () -> {
         ZSkins.setSlim(var4, var9);
         var0.chooseFor = null;
         var0.modelKey = null;
      });
   }

   private static void figure(GuiGraphicsExtractor var0, Identifier var1, float var2, float var3, float var4, boolean var5) {
      int i = var5 ? 3 : 4;
      float f = 4 - i;
      part(var0, var1, var2, var3, var4, 4.0F, 0.0F, 8, 8, 8, 8, 0.0F);
      part(var0, var1, var2, var3, var4, 4.0F, 8.0F, 20, 20, 8, 12, 0.0F);
      part(var0, var1, var2, var3, var4, f, 8.0F, 44, 20, i, 12, 0.0F);
      part(var0, var1, var2, var3, var4, 12.0F, 8.0F, 36, 52, i, 12, 0.0F);
      part(var0, var1, var2, var3, var4, 4.0F, 20.0F, 4, 20, 4, 12, 0.0F);
      part(var0, var1, var2, var3, var4, 8.0F, 20.0F, 20, 52, 4, 12, 0.0F);
      part(var0, var1, var2, var3, var4, 4.0F, 20.0F, 4, 36, 4, 12, 0.25F);
      part(var0, var1, var2, var3, var4, 8.0F, 20.0F, 4, 52, 4, 12, 0.25F);
      part(var0, var1, var2, var3, var4, 4.0F, 8.0F, 20, 36, 8, 12, 0.25F);
      part(var0, var1, var2, var3, var4, f, 8.0F, 44, 36, i, 12, 0.25F);
      part(var0, var1, var2, var3, var4, 12.0F, 8.0F, 52, 52, i, 12, 0.25F);
      part(var0, var1, var2, var3, var4, 4.0F, 0.0F, 40, 8, 8, 8, 0.5F);
   }

   private static void part(
      GuiGraphicsExtractor var0,
      Identifier var1,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      int var7,
      int var8,
      int var9,
      int var10,
      float var11
   ) {
      if (var11 == 0.0F) {
         ZPlay.blitRegion(var0, var1, var2 + var5 * var4, var3 + var6 * var4, var7, var8, var9, var10, 64, 64, var4);
      } else {
         float f = var4 * (var9 + 2.0F * var11) / var9;
         float f1 = var4 * (var10 + 2.0F * var11) / var10;
         var0.pose().pushMatrix();
         var0.pose().translate(var2 + (var5 - var11) * var4, var3 + (var6 - var11) * var4);
         var0.pose().scale(f / var4, f1 / var4);
         ZPlay.blitRegion(var0, var1, 0.0F, 0.0F, var7, var8, var9, var10, 64, 64, var4);
         var0.pose().popMatrix();
      }
   }

   private static void box(GuiGraphicsExtractor var0, ZB var1, float var2, float var3, float var4, float var5, int var6) {
      var0.fill(var1.X(var2), var1.Y(var3), var1.X(var4), var1.Y(var5), var6);
   }

   public static int[] sideOff() {
      return new int[]{-2, -1, 1, 2};
   }

   public static float[] sideX() {
      return new float[]{117.0F, 160.7F, 349.0F, 393.6F};
   }

   private static boolean outer(int var0) {
      return var0 == 0 || var0 == 3;
   }

   public static float sideW(int var0) {
      return outer(var0) ? 35.0F : 40.0F;
   }

   public static float sideH(int var0) {
      return outer(var0) ? 81.0F : 92.0F;
   }

   public static float sideY(int var0) {
      return outer(var0) ? 52.0F : 47.0F;
   }

   static void classicButton(ZB var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, boolean var6, boolean var7) {
      int i = Math.max(1, var0.Y(1.0F));
      int j = Math.max(1, var0.X(1.0F));
      var1.fill(var2, var3, var4, var5, var6 ? -1 : -15592942);
      int k = var2 + j;
      int l = var3 + i;
      int i1 = var4 - j;
      int j1 = var5 - i;
      int k1 = var6 ? -14248440 : -3750202;
      int l1 = var6 ? -14291700 : -592138;
      int i2 = var6 ? -16426496 : -10197916;
      var1.fill(k, l, i1, j1, k1);
      var1.fill(k, l, i1, l + i, l1);
      var1.fill(k, l, k + j, j1, l1);
      var1.fill(k, j1 - i, i1, j1, i2);
      var1.fill(i1 - j, l, i1, j1, i2);
      if (var7) {
         var1.fill(var2, var3, var4, var5, 1711276032);
      }
   }

   static void homeButton(
      ZB var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, String[] var7, int var8, boolean var9, Runnable var10
   ) {
      var2 = var0.X(160.1F);
      var4 = var0.X(292.3F);
      var3 = var0.Y(164.0F);
      var5 = var0.Y(187.0F);
      boolean flag = var8 == 3 || var10 == null;
      boolean flag1 = !flag && var0.over(var2, var3, var4, var5);
      classicButton(var0, var1, var2, var3, var4, var5, flag1, flag);
      Font font = Minecraft.getInstance().font;
      ZText.draw(var1, font, var6, (var2 + var4) / 2.0F, (var3 + var5) / 2.0F, var0.big(), flag1 ? -1 : -11776948, true, false);
      if (!flag) {
         var0.hit(var2, var3, var4, var5, var10);
      }
   }

   private static int homeBox(ZB var0, int var1) {
      if (Math.abs(var1 - var0.X(292.8F)) <= 1) {
         return 1;
      } else {
         return Math.abs(var1 - var0.X(323.8F)) <= 1 ? 2 : 0;
      }
   }

   static void homeElevated(ZB var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, int var6, boolean var7) {
      int i = homeBox(var0, var2);
      if (i == 1) {
         var2 = var0.X(292.3F);
         var4 = var0.X(320.6F);
      } else if (i == 2) {
         var2 = var0.X(323.6F);
         var4 = var0.X(350.6F);
      }

      if (i != 0) {
         var3 = var0.Y(164.0F);
         var5 = var0.Y(187.0F);
         var7 = var6 != 3 && var0.over(var2, var3, var4, var5);
      }

      classicButton(var0, var1, var2, var3, var4, var5, var7, var6 == 3);
   }

   private static void drawPic(ZB var0, GuiGraphicsExtractor var1, String var2, float var3, float var4, float var5, float var6) {
      ZFriends.Tex zfriends$tex = BundledIcons.get(var2);
      if (zfriends$tex != null) {
         int i = var0.X(var3);
         int j = var0.Y(var4);
         ZPlay.drawTexture(var1, zfriends$tex.id(), i, j, Math.max(1, var0.X(var3 + var5) - i), Math.max(1, var0.Y(var4 + var6) - j));
      }
   }

   static void arrow(ZWardrobe var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, boolean var6, Runnable var7) {
      ZB zb = var0.b;
      boolean flag = var7 != null && zb.over(var2, var3, var4, var5);
      classicButton(zb, var1, var2, var3, var4, var5, flag, false);
      TogHover.arrowGlyph(var1, var2, var3, var4, var5, var6);
      if (var7 == null) {
         int i = Math.max(1, zb.X(2.0F));
         int j = Math.max(1, zb.Y(2.0F));
         var1.fill(var2 + i, var3 + j, var4 - i, var5 - j, -1715026234);
      } else {
         zb.hit(var2, var3, var4, var5, var7);
      }
   }

   static void homeTrash(ZWardrobe var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5) {
      drawPic(var0.b, var1, "wardrobe-trash", 299.8F, 169.0F, 13.0F, 14.0F);
   }

   static void homeBulb(ZWardrobe var0, GuiGraphicsExtractor var1, int var2, int var3, int var4) {
      drawPic(var0.b, var1, "wardrobe-info", 331.6F, 169.0F, 11.5F, 14.0F);
   }

   private static void setConfirm(ZWardrobe var0, boolean var1) {
      try {
         if (confirmF == null) {
            confirmF = ZWardrobe.class.getDeclaredField("confirmDelete");
            confirmF.setAccessible(true);
         }

         confirmF.setBoolean(var0, var1);
      } catch (Throwable throwable) {
      }
   }

   private static Object entryOf(ZWardrobe var0, int var1) {
      try {
         if (entryM == null) {
            entryM = ZWardrobe.class.getDeclaredMethod("entry", int.class);
            entryM.setAccessible(true);
         }

         return entryM.invoke(var0, var1);
      } catch (Throwable throwable) {
         return null;
      }
   }

   private static void toastOf(ZWardrobe var0, String var1) {
      try {
         if (toastM == null) {
            toastM = ZWardrobe.class.getDeclaredMethod("toast", String.class);
            toastM.setAccessible(true);
         }

         toastM.invoke(var0, var1);
      } catch (Throwable throwable) {
      }
   }

   static void drawConfirm(ZWardrobe var0, GuiGraphicsExtractor var1, int var2, int var3) {
      ZSkins.Skin zskins$skin;
      if (var0.tab == 0) {
         zskins$skin = entryOf(var0, var0.center) instanceof ZSkins.Skin zskins$skin1 ? zskins$skin1 : null;
      } else {
         zskins$skin = var0.selected >= 0 && var0.selected < ZSkins.library.size() ? ZSkins.library.get(var0.selected) : null;
      }

      if (zskins$skin == null) {
         setConfirm(var0, false);
      } else {
         ZB zb = var0.b;
         Font font = Minecraft.getInstance().font;
         zb.begin(var0.width, var0.height, font, var2, var3);
         zb.noBar = true;
         var1.fill(0, 0, var0.width, var0.height, -1342177280);
         float f = 110.0F;
         float f1 = 69.0F;
         drawPic(zb, var1, "delete-dialog", f, f1, 260.0F, 130.0F);
         float[][] afloat = new float[][]{{f + 12.25F, f1 + 90.0F, f + 127.25F, f1 + 118.0F}, {f + 132.25F, f1 + 90.0F, f + 247.25F, f1 + 118.0F}};
         String[] astring = new String[]{L.t("Cancel"), L.t("Confirm")};
         Runnable[] arunnable = new Runnable[]{() -> setConfirm(var0, false), () -> {
            ZSkins.delete(zskins$skin);
            setConfirm(var0, false);
            var0.selected = -1;
            var0.centered = false;
            var0.modelKey = null;
            toastOf(var0, L.t("The Character has been deleted"));
         }};

         for (int i = 0; i < 2; i++) {
            int j = zb.X(afloat[i][0]);
            int k = zb.Y(afloat[i][1]);
            int l = zb.X(afloat[i][2]);
            int i1 = zb.Y(afloat[i][3]);
            if (zb.over(j, k, l, i1)) {
               classicButton(zb, var1, j, k, l, i1, true, false);
               ZText.draw(var1, font, astring[i], (j + l) / 2.0F, (k + i1) / 2.0F, zb.big(), -1, true, false);
            }

            zb.hit(j, k, l, i1, arunnable[i]);
         }
      }
   }

   static int skipRow(
      ZOrevista var0, GuiGraphicsExtractor var1, int var2, String var3, String var4, String var5, String var6, boolean var7, Runnable var8, Boolean var9
   ) {
      return var2;
   }
}
