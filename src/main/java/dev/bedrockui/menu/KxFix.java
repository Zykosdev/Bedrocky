package dev.bedrockui.menu;

import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

final class KxFix {
   private static Field fSlide;
   private static Field fShifted;
   private static Field fOut;
   private static boolean hid;
   private static ZSkins.Skin figure;
   private static final float[] GT = new float[]{0.0F, 0.033F, 0.1F, 0.167F, 0.233F, 0.3F, 0.367F};
   private static final float[] GH = new float[]{3.0F, 5.0F, 9.0F, 15.0F, 19.0F, 20.0F, 21.0F};
   private static final float[] GL = new float[]{3.0F, 4.0F, 4.0F, 8.0F, 14.0F, 19.0F, 21.0F};
   private static final float GEND = 0.4F;
   private static Method mSave;
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(var0 -> {
      Thread thread = new Thread(var0, "Bedrocky preview saver");
      thread.setDaemon(true);
      return thread;
   });

   private KxFix() {
   }

   static boolean menuLike(String var0) {
      return var0.startsWith("dev.bedrockui.menu.") || var0.startsWith("com.terraformersmc.modmenu.");
   }

   static void reshift(Screen var0, GuiGraphicsExtractor var1) {
      try {
         if (fSlide == null) {
            fSlide = ZAnim.class.getDeclaredField("slideScreen");
            fSlide.setAccessible(true);
            fShifted = ZAnim.class.getDeclaredField("shifted");
            fShifted.setAccessible(true);
         }

         if (fSlide.get(null) != var0) {
            return;
         }

         int i = Math.round(var1.pose().m20());
         if (i == 0) {
            return;
         }

         List<Object[]> list = (List<Object[]>)fShifted.get(null);

         label53:
         for (Object object : var0.children()) {
            if (object instanceof AbstractWidget abstractwidget && object.getClass().getName().contains("SkinWidget")) {
               for (Object[] aobject : list) {
                  if (aobject[0] == abstractwidget) {
                     continue label53;
                  }
               }

               list.add(new Object[]{abstractwidget, abstractwidget.getX()});
               abstractwidget.setX(abstractwidget.getX() + i);
            }
         }
      } catch (Throwable throwable) {
      }
   }

   static void hideUnder(Screen var0, GuiGraphicsExtractor var1) {
      hid = false;

      try {
         if (fOut == null) {
            fOut = ZAnim.class.getDeclaredField("outScreen");
            fOut.setAccessible(true);
         }

         if (fOut.get(null) instanceof Screen screen && screen != var0 && menuLike(screen.getClass().getName()) && ZBackFix.safeToRedraw(screen)) {
            var1.pose().pushMatrix();
            var1.pose().translate(100000.0F, 0.0F);
            hid = true;
         }
      } catch (Throwable throwable) {
      }
   }

   static void unhide(GuiGraphicsExtractor var0) {
      if (hid) {
         hid = false;

         try {
            var0.pose().popMatrix();
         } catch (Throwable throwable) {
         }
      }
   }

   static boolean plainReady(File var0) {
      try {
         if (var0.exists()) {
            return true;
         } else {
            if (var0.getParentFile() != null) {
               var0.getParentFile().mkdirs();
            }

            try (InputStream inputstream = KxFix.class.getResourceAsStream("/assets/orevista/bedrock_icons/blank_plain.png")) {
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

   private static ZSkins.Skin figureSkin() {
      if (figure == null) {
         try {
            File file1 = new File("config/orevista/blank_skin_bedrock.png");
            if (TogHover.blankSkinReady(file1)) {
               figure = new ZSkins.Skin("blank_fig", file1, false);
            }
         } catch (Throwable throwable) {
         }
      }

      return figure;
   }

   static void addFigureTail(GuiGraphicsExtractor var0, int var1, int var2, float var3, float var4, ZWardrobe var5) {
      addFigure(var5, var0, var1, var2, var3, var4);
   }

   static void addFigure(ZWardrobe var0, GuiGraphicsExtractor var1, int var2, int var3, float var4, float var5) {
      try {
         ZSkins.Skin zskins$skin = figureSkin();
         Identifier identifier = zskins$skin == null ? null : ZSkins.texture(zskins$skin);
         float f = var2 - 8.0F * var4;
         if (identifier != null) {
            ZWardrobe.front(var1, identifier, f, var3, var4, false);
            int i = Math.round((1.0F - var5) * 200.0F + var5 * 60.0F) << 24;
            var1.pose().pushMatrix();
            var1.pose().translate(f, var3);
            var1.pose().scale(var4, var4);
            var1.fill(4, 0, 12, 8, i);
            var1.fill(0, 8, 16, 20, i);
            var1.fill(4, 20, 12, 32, i);
            var1.pose().popMatrix();
         }

         float f1 = var0 == null ? 1.0F : var0.b.txt();
         ZText.draw(var1, Minecraft.getInstance().font, "[+]", var2, var3 + 12.0F * var4, f1, Math.round(var5 * 255.0F) << 24 | 14737632, true, false);
      } catch (Throwable throwable) {
      }
   }

   private static float lerp(float[] var0, float var1) {
      if (var1 <= GT[0]) {
         return var0[0];
      } else {
         for (int i = 1; i < GT.length; i++) {
            if (var1 <= GT[i]) {
               float f = (var1 - GT[i - 1]) / (GT[i] - GT[i - 1]);
               return var0[i - 1] + (var0[i] - var0[i - 1]) * f;
            }
         }

         return var0[var0.length - 1];
      }
   }

   static void glint(GuiGraphicsExtractor var0, float var1, float var2, float var3, float var4, float var5) {
      if (!(var5 < 0.0F) && !(var5 >= 0.4F)) {
         float f = var3 / 12.0F;
         float f1 = var4 / 12.0F;
         int i = 0;

         for (int j = 1; j < GT.length; j++) {
            if (var5 >= GT[j]) {
               i = j;
            }
         }

         int k1 = Math.round(GH[i]);
         int k = Math.round(GL[i]);

         for (int l = k; l <= k1; l++) {
            int i1;
            int j1;
            if (l <= 11) {
               i1 = l;
               j1 = 0;
            } else {
               i1 = 11;
               j1 = Math.min(11, l - 12);
            }

            cell(var0, var1, var2, f, f1, i1, j1);
            cell(var0, var1, var2, f, f1, j1, i1);
         }
      }
   }

   private static void cell(GuiGraphicsExtractor var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      int i = Math.round(var1 + var5 * var3);
      int j = Math.round(var1 + (var5 + 1) * var3);
      int k = Math.round(var2 + var6 * var4);
      int l = Math.round(var2 + (var6 + 1) * var4);
      if (j <= i) {
         j = i + 1;
      }

      if (l <= k) {
         l = k + 1;
      }

      var0.fill(i, k, j, l, -1);
   }

   static void saveShot(Path var0, Runnable var1, Object var2) {
      String s = var0 != null && var0.getFileName() != null ? var0.getFileName().toString() : "";
      boolean flag = s.equals("ans_preview.png") || s.equals("last_world.png");
      Runnable runnable = () -> {
         try {
            if (mSave == null) {
               mSave = WorldPreview.class.getDeclaredMethod("save", Object.class, Path.class);
               mSave.setAccessible(true);
            }

            mSave.invoke(null, var2, var0);
         } catch (Throwable throwable2) {
            try {
               ((AutoCloseable)var2).close();
            } catch (Throwable throwable1) {
            }
         }

         if (var1 != null) {
            try {
               var1.run();
            } catch (Throwable throwable) {
            }
         }
      };
      if (flag) {
         IO.execute(runnable);
      } else {
         runnable.run();
      }
   }
}
