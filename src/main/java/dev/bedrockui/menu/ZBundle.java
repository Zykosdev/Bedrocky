package dev.bedrockui.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ZBundle {
   private static final long[] COINS = new long[]{1020L, 1720L};
   private static final String[] TITLE = new String[]{"Performance Starter Pack", "Visual Starter Pack"};
   private static final String[][][] ITEMS = new String[][][]{
      {
            {"sodium", "0", "sodium", "Sodium"},
            {"lithium", "0", "lithium", "Lithium"},
            {"ferrite-core", "0", "ferritecore", "FerriteCore"},
            {"entityculling", "0", "entityculling", "Entity Culling"},
            {"immediatelyfast", "0", "immediatelyfast", "ImmediatelyFast"},
            {"modernfix", "0", "modernfix", "ModernFix"}
      },
      {
            {"iris", "0", "iris", "Iris"},
            {"complementary-reimagined", "2", "", "Complementary Reimagined"},
            {"fresh-animations", "1", "", "Fresh Animations"},
            {"faithful-32x", "1", "", "Faithful 32x"},
            {"continuity", "0", "continuity", "Continuity"},
            {"3dskinlayers", "0", "skinlayers3d", "3D Skin Layers"},
            {"entity-model-features", "0", "entity_model_features", "Entity Model Features"}
      }
   };
   private static int pending = -1;
   private static Object owner;
   private static int[][] boxes = new int[2][];

   private ZBundle() {
   }

   public static void ask(long var0) {
      pending = var0 == COINS[1] ? 1 : 0;
      owner = Minecraft.getInstance().gui.screen();
      click();
   }

   private static void click() {
      try {
         ZSound.click();
      } catch (Throwable throwable) {
      }
   }

   private static boolean active() {
      if (pending < 0) {
         return false;
      } else if (owner != Minecraft.getInstance().gui.screen()) {
         pending = -1;
         return false;
      } else {
         return true;
      }
   }

   public static boolean clicked(Object var0) {
      if (ZWarn.clicked(var0)) {
         return true;
      } else if (!active()) {
         return false;
      } else {
         try {
            Class oclass = var0.getClass();
            double d0 = (Double)oclass.getMethod("x").invoke(var0);
            double d1 = (Double)oclass.getMethod("y").invoke(var0);
            int i = pending;
            if (in(boxes[1], d0, d1)) {
               pending = -1;
               click();
               BedCoins.add(COINS[i]);
               if (!ZWarn.ask(() -> install(i))) {
                  install(i);
               }
            } else if (in(boxes[0], d0, d1)) {
               pending = -1;
               click();
               BedCoins.add(COINS[i]);
            }
         } catch (Throwable throwable) {
            pending = -1;
         }

         return true;
      }
   }

   private static boolean in(int[] var0, double var1, double var3) {
      return var0 != null && var1 >= var0[0] && var1 < var0[2] && var3 >= var0[1] && var3 < var0[3];
   }

   public static void render(Object var0, GuiGraphicsExtractor var1, int var2, int var3) {
      if (!active()) {
         ZWarn.render(var1, var2, var3);
      } else {
         Font font = Minecraft.getInstance().font;
         int i = var1.guiWidth();
         int j = var1.guiHeight();
         float f = j / 270.0F;
         var1.fill(0, 0, i, j, -1342177280);
         int k = Math.round(250.0F * f);
         int l = Math.round(132.0F * f);
         int i1 = (i - k) / 2;
         int j1 = (j - l) / 2;
         int k1 = i1 + k;
         int l1 = j1 + l;
         int i2 = Math.max(1, Math.round(f));
         var1.fill(i1, j1, k1, l1, -16777216);
         var1.fill(i1 + i2, j1 + i2, k1 - i2, l1 - i2, -1);
         var1.fill(i1 + 3 * i2, j1 + 3 * i2, k1 - i2, l1 - i2, -11184811);
         var1.fill(i1 + 3 * i2, j1 + 3 * i2, k1 - 3 * i2, l1 - 3 * i2, -3750202);
         ZText.draw(var1, font, L.t("Install add-ons?"), (i1 + k1) / 2.0F, j1 + 11.0F * f, ZText.crisp(f), -11776948, true, false);
         int j2 = i1 + Math.round(7.0F * f);
         int k2 = k1 - Math.round(7.0F * f);
         int l2 = j1 + Math.round(20.0F * f);
         int i3 = l1 - Math.round(7.0F * f);
         var1.fill(j2 - i2, l2 - i2, k2 + i2, i3 + i2, -13027015);
         var1.fill(j2, l2, k2, i3, -14606047);
         int j3 = pending;
         float f1 = j2 + 7.0F * f;
         float f2 = l2 + 9.0F * f;
         float f3 = ZText.crisp(0.8F * f);
         float f4 = k2 - j2 - 14.0F * f;

         for (String s : ZText.wrap(font, String.format(L.t("The %s comes with:"), L.t(TITLE[j3])), f4, f3)) {
            ZText.draw(var1, font, s, f1, f2, f3, -1, false, false);
            f2 += 10.0F * f;
         }

         StringBuilder stringbuilder = new StringBuilder();

         for (String[] astring : ITEMS[j3]) {
            if (stringbuilder.length() > 0) {
               stringbuilder.append(", ");
            }

            stringbuilder.append(astring[3]);
         }

         for (String s1 : ZText.wrap(font, stringbuilder.toString(), f4, f3)) {
            ZText.draw(var1, font, s1, f1, f2, f3, -4868683, false, false);
            f2 += 9.0F * f;
         }

         f2 += 3.0F * f;

         for (String s2 : ZText.wrap(font, L.t("Install the ones you don't have yet? Either way you get the Minecoins."), f4, f3)) {
            ZText.draw(var1, font, s2, f1, f2, f3, -1, false, false);
            f2 += 10.0F * f;
         }

         int l3 = i3 - Math.round(6.0F * f);
         int i4 = l3 - Math.round(24.0F * f);
         int j4 = (j2 + k2) / 2;
         boxes[0] = new int[]{j2 + Math.round(6.0F * f), i4, j4 - Math.round(3.0F * f), l3};
         boxes[1] = new int[]{j4 + Math.round(3.0F * f), i4, k2 - Math.round(6.0F * f), l3};
         String[] astring1 = new String[]{L.t("No"), L.t("Yes")};

         for (int k3 = 0; k3 < 2; k3++) {
            int[] aint = boxes[k3];
            boolean flag = in(aint, var2, var3);
            button(var1, aint, flag, i2);
            ZText.draw(var1, font, astring1[k3], (aint[0] + aint[2]) / 2.0F, (aint[1] + aint[3]) / 2.0F, ZText.crisp(f), flag ? -1 : -11776948, true, false);
         }
      }
   }

   private static void button(GuiGraphicsExtractor var0, int[] var1, boolean var2, int var3) {
      var0.fill(var1[0], var1[1], var1[2], var1[3], var2 ? -1 : -15592942);
      int i = var1[0] + var3;
      int j = var1[1] + var3;
      int k = var1[2] - var3;
      int l = var1[3] - var3;
      var0.fill(i, j, k, l, var2 ? -14248440 : -3750202);
      int i1 = var2 ? -14291700 : -592138;
      int j1 = var2 ? -16426496 : -10197916;
      var0.fill(i, j, k, j + var3, i1);
      var0.fill(i, j, i + var3, l, i1);
      var0.fill(i, l - var3, k, l, j1);
      var0.fill(k - var3, j, k, l, j1);
   }

   private static Object call(Object var0, String var1, Object... var2) throws Exception {
      return ZHot.call(var0, var1, var2);
   }

   private static Object api() throws Exception {
      return Class.forName("dev.moon.hotwire.api.HotwireApi").getMethod("getInstance").invoke(null);
   }

   private static Object kind(int var0) throws Exception {
      Class oclass = Class.forName("dev.moon.hotwire.api.StoreKind");
      return oclass.getField(new String[]{"MOD", "RESOURCE_PACK", "SHADER", "DATA_PACK"}[var0]).get(null);
   }

   private static void banner(String var0) {
      Minecraft.getInstance().execute(() -> {
         try {
            ZBanner.show(var0);
         } catch (Throwable throwable) {
         }
      });
   }

   private static void install(int var0) {
      Thread thread = new Thread(
         () -> {
            try {
               Object object = api();
               ArrayList<String[]> arraylist = new ArrayList<>();
               ArrayList<String[]> arraylist1 = new ArrayList<>();

               for (String[] astring : ITEMS[var0]) {
                  int i = Integer.parseInt(astring[1]);
                  if (i != 0) {
                     int l = -1;

                     try {
                        l = ((Enum)call(object, "findPackState", kind(i), astring[0])).ordinal();
                     } catch (Throwable throwable4) {
                     }

                     if (l != 2 && l != 3) {
                        arraylist1.add(astring);
                     }
                  } else {
                     boolean flag = !astring[2].isEmpty() && FabricLoader.getInstance().isModLoaded(astring[2]);
                     if (!flag) {
                        try {
                           flag = ((Optional)call(object, "findMod", astring[0])).isPresent()
                              || !astring[2].isEmpty() && ((Optional)call(object, "findMod", astring[2])).isPresent();
                        } catch (Throwable throwable5) {
                        }
                     }

                     if (!flag) {
                        arraylist.add(astring);
                     }
                  }
               }

               if (arraylist.isEmpty() && arraylist1.isEmpty()) {
                  banner(L.t("You already have everything in this pack"));
                  return;
               }

               banner(String.format(L.t("Installing %d add-ons…"), arraylist.size() + arraylist1.size()));
               int j = 0;
               boolean flag1 = false;

               for (String[] astring1 : arraylist1) {
                  try {
                     Object object3 = ((CompletableFuture)call(object, "fetchPack", kind(Integer.parseInt(astring1[1])), astring1[0]))
                        .get(10L, TimeUnit.MINUTES);
                     String s1 = String.valueOf(call(object3, "kind"));
                     if (!s1.equals("DONE") && !s1.equals("NEEDS_REOPEN")) {
                        j++;
                        System.out.println("[Bedrocky/Bundle] " + astring1[0] + " -> " + s1 + " " + call(object3, "message"));
                     }
                  } catch (Throwable throwable3) {
                     j++;
                     System.out.println("[Bedrocky/Bundle] " + astring1[0] + " -> " + throwable3);
                  }
               }

               int k = 0;

               for (String[] astring2 : arraylist) {
                  banner(String.format(L.t("Installing %s (%d/%d)…"), astring2[3], ++k, arraylist.size()));

                  try {
                     Object object4 = Class.forName("dev.moon.hotwire.api.ChangeRequest").getConstructor().newInstance();
                     object4 = call(object4, "add", astring2[0]);
                     Object object1 = ((CompletableFuture)call(object, "planChange", object4)).get(5L, TimeUnit.MINUTES);
                     Object object2;
                     if ((Boolean)call(object1, "canApply")) {
                        object2 = ((CompletableFuture)call(object1, "accept")).get(10L, TimeUnit.MINUTES);
                     } else if ((Boolean)call(object1, "canWaitForNextStart")) {
                        object2 = ((CompletableFuture)call(object1, "acceptAtNextStart")).get(10L, TimeUnit.MINUTES);
                        flag1 = true;
                     } else {
                        object2 = null;
                        j++;
                        System.out.println("[Bedrocky/Bundle] " + astring2[0] + ": " + call(object1, "getReason"));
                     }

                     if (object2 != null) {
                        String s = String.valueOf(call(object2, "kind"));
                        if (s.equals("NEEDS_REOPEN")) {
                           flag1 = true;
                        } else if (!s.equals("DONE")) {
                           j++;
                           System.out.println("[Bedrocky/Bundle] " + astring2[0] + " -> " + s + " " + call(object2, "message"));
                        } else {
                           try {
                              List list = (List)call(object2, "atNextStart");
                              if (list != null && !list.isEmpty()) {
                                 flag1 = true;
                              }
                           } catch (Throwable throwable1) {
                           }
                        }
                     }

                     try {
                        ((CompletableFuture)call(object, "awaitIdle")).get(5L, TimeUnit.MINUTES);
                     } catch (Throwable throwable) {
                     }
                  } catch (Throwable throwable2) {
                     j++;
                     System.out.println("[Bedrocky/Bundle] " + astring2[0] + " -> " + throwable2);
                  }
               }

               if (j > 0) {
                  banner(String.format(L.t("%d add-ons could not be installed"), j));
               } else if (flag1) {
                  banner(L.t("Installed: restart the game to finish"));
               } else {
                  banner(L.t("Everything is installed!"));
               }
            } catch (Throwable throwable6) {
               System.out.println("[Bedrocky/Bundle] " + throwable6);
               banner(L.t("Hotwire is needed to install add-ons"));
            }
         },
         "bedrocky-starter-pack"
      );
      thread.setDaemon(true);
      thread.start();
   }

   public static Runnable clearCoins() {
      return () -> {
         long i = BedCoins.balance();
         if (i > 0L) {
            BedCoins.add(-i);
         }

         click();

         try {
            ZBanner.show(L.t("All Minecoins deleted"));
         } catch (Throwable throwable) {
         }
      };
   }
}
