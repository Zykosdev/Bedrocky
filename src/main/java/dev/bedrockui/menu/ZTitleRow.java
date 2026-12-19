package dev.bedrockui.menu;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class ZTitleRow {
   private static Boolean on;
   private static Method buttonM;

   private ZTitleRow() {
   }

   private static boolean ans() {
      return FabricLoader.getInstance().isModLoaded("ans");
   }

   private static boolean modMenu() {
      return FabricLoader.getInstance().isModLoaded("modmenu");
   }

   public static boolean extraRow() {
      return enabled() && (ans() || modMenu());
   }

   public static void row(
      Object var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, int var7, String[] var8, int[] var9, Runnable var10
   ) {
      boolean flag = ans();
      boolean flag1 = modMenu();
      Runnable runnable = () -> openMods(var0);
      if (flag && flag1) {
         int i = Math.max(2, Math.round(var1.guiHeight() / 270.0F * 4.0F));
         int j = (var4 - i) / 2;
         button(var0, var1, var2, var3, j, var5, "A&B", 2, var10);
         button(var0, var1, var2 + var4 - j, var3, j, var5, L.t("Mods"), 0, runnable);
      } else if (flag) {
         button(var0, var1, var2, var3, var4, var5, "A&B", 2, var10);
      } else if (flag1) {
         button(var0, var1, var2, var3, var4, var5, L.t("Mods"), 0, runnable);
      }
   }

   private static void button(Object var0, GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, int var7, Runnable var8) {
      try {
         if (buttonM == null) {
            buttonM = var0.getClass()
               .getDeclaredMethod(
                  "button",
                  GuiGraphicsExtractor.class,
                  int.class,
                  int.class,
                  int.class,
                  int.class,
                  String.class,
                  int.class,
                  String[].class,
                  int[].class,
                  Runnable.class
               );
            buttonM.setAccessible(true);
         }

         buttonM.invoke(var0, var1, var2, var3, var4, var5, var6, var7, null, null, var8);
      } catch (Throwable throwable) {
         System.out.println("[Bedrocky/Title] button " + throwable);
      }
   }

   private static void openMods(Object var0) {
      try {
         Class oclass = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
         Screen screen = (Screen)oclass.getConstructor(Screen.class).newInstance(var0);
         Minecraft.getInstance().gui.setScreen(screen);
      } catch (Throwable throwable) {
         System.out.println("[Bedrocky/Title] Mod Menu: " + throwable);
      }
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("bedrocky-extra.properties");
   }

   private static Properties load() {
      Properties properties = new Properties();

      try {
         Path path = file();
         if (Files.exists(path)) {
            try (BufferedReader bufferedreader = Files.newBufferedReader(path)) {
               properties.load(bufferedreader);
            }
         }
      } catch (Throwable throwable1) {
      }

      return properties;
   }

   public static boolean enabled() {
      if (on == null) {
         on = Boolean.parseBoolean(load().getProperty("titleModButtons", "true"));
      }

      return on;
   }

   public static Runnable toggle() {
      return () -> {
         on = !enabled();

         try {
            Properties properties = load();
            properties.setProperty("titleModButtons", String.valueOf(on));

            try (BufferedWriter bufferedwriter = Files.newBufferedWriter(file())) {
               properties.store(bufferedwriter, "Bedrocky extra settings");
            }
         } catch (Throwable throwable1) {
            System.out.println("[Bedrocky] save extra settings: " + throwable1);
         }
      };
   }

   public static String title() {
      return L.t("Mods button under Marketplace");
   }

   public static String desc() {
      return L.t("With Mod Menu installed, the title screen gets a Mods button under Marketplace");
   }
}
