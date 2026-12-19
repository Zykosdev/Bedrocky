package dev.bedrockui.menu;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

public final class BedCoins extends Screen {
   private static long balance = -1L;
   private static long gainAt;
   private static long gain;
   private final Screen parent;
   private int mx = -1;
   private int my = -1;
   private static final long[] CARD_COINS = new long[]{320L, 1020L, 1720L, 3500L, 8800L};
   private static final long[] BUNDLE_COINS = new long[]{1020L, 1720L};
   private static final String[] B_TITLE = new String[]{"Performance Starter Pack", "Visual Starter Pack"};
   private static final String[] B_LINE = new String[]{"Get 6 Mods FREE!", "Get 7 Packs FREE!"};
   private static final String[][] B_SLUGS = new String[][]{
      {"sodium", "lithium", "ferrite-core", "entityculling", "immediatelyfast", "modernfix"},
      {"iris", "complementary-reimagined", "fresh-animations", "faithful-32x", "continuity", "3dskinlayers", "entity-model-features"}
   };
   private static final Map<String, String> ICON = new ConcurrentHashMap<>();
   private static volatile boolean fetching;

   private static File file() {
      return new File("config/orevista/minecoins.txt");
   }

   public static long balance() {
      if (balance < 0L) {
         balance = 0L;

         try {
            File file1 = file();
            if (file1.isFile()) {
               balance = Math.max(0L, Long.parseLong(new String(Files.readAllBytes(file1.toPath()), StandardCharsets.UTF_8).trim()));
            }
         } catch (Throwable throwable) {
         }
      }

      return balance;
   }

   static void add(long var0) {
      balance = Math.min(999999999L, balance() + var0);

      try {
         File file1 = file();
         file1.getParentFile().mkdirs();
         Files.write(file1.toPath(), Long.toString(balance).getBytes(StandardCharsets.UTF_8));
      } catch (Throwable throwable) {
      }

      gainAt = System.currentTimeMillis();
      gain = var0;
   }

   public static int balWidth(Font var0, String var1) {
      return var0.width(Long.toString(balance()));
   }

   public static void balDraw(GuiGraphicsExtractor var0, Font var1, String var2, float var3, float var4, float var5, int var6, boolean var7, boolean var8) {
      ZText.draw(var0, var1, Long.toString(balance()), var3, var4, var5, var6, var7, var8);
   }

   public static void open(Object var0) {
      try {
         Minecraft minecraft = Minecraft.getInstance();
         minecraft.gui.setScreen(new BedCoins((Screen)var0));
      } catch (Throwable throwable) {
         System.out.println("[Orevista] buy minecoins: " + throwable);
      }
   }

   private BedCoins(Screen var1) {
      super(Component.literal("Buy Minecoins"));
      this.parent = var1;
   }

   @Override
   public boolean isPauseScreen() {
      return this.parent == null || this.parent.isPauseScreen();
   }

   @Override
   protected void init() {
      try {
         if (this.parent != null && (this.parent.width != this.width || this.parent.height != this.height)) {
            for (Method method : Screen.class.getMethods()) {
               Class[] aclass = method.getParameterTypes();
               if (method.getName().equals("resize") && aclass.length == 2 && aclass[0] == int.class && aclass[1] == int.class) {
                  method.invoke(this.parent, this.width, this.height);
                  break;
               }

               if (method.getName().equals("init") && aclass.length == 2 && aclass[0] == int.class && aclass[1] == int.class) {
                  method.invoke(this.parent, this.width, this.height);
                  break;
               }
            }
         }
      } catch (Throwable throwable) {
      }
   }

   @Override
   public void onClose() {
      try {
         Minecraft.getInstance().gui.setScreen(this.parent);
      } catch (Throwable throwable) {
      }
   }

   private double s() {
      return this.height / 1080.0;
   }

   private int[] cardBox(int var1) {
      double d0 = this.s();
      double d1 = 139.0 * d0;
      double d2 = this.width - 18.0 * d0;
      double d3 = (d2 - d1) / (1761.0 * d0);
      boolean flag = var1 == 1 || var1 == 3;
      double d4 = d1 + var1 * 356 * d0 * d3;
      double d5 = (flag ? 341 : 337) * d0 * d3;
      double d6 = (flag ? 120 : 152) * d0;
      double d7 = (flag ? 730 : 726) * d0;
      return new int[]{(int)Math.round(d4), (int)Math.round(d6), (int)Math.round(d4 + d5), (int)Math.round(d7)};
   }

   private int[] bundleBox(int var1) {
      double d0 = this.s();
      double d1 = 139.0 * d0;
      double d2 = this.width - 18.0 * d0;
      double d3 = (d2 - d1 - 19.0 * d0) / 2.0;
      double d4 = d1 + var1 * (d3 + 19.0 * d0);
      return new int[]{(int)Math.round(d4), (int)Math.round(753.0 * d0), (int)Math.round(d4 + d3), (int)Math.round(1014.0 * d0)};
   }

   private static boolean in(int[] var0, int var1, int var2) {
      return var1 >= var0[0] && var1 < var0[2] && var2 >= var0[1] && var2 < var0[3];
   }

   private static void tex(GuiGraphicsExtractor var0, String var1, int var2, int var3, int var4, int var5) {
      try {
         ZFriends.Tex zfriends$tex = BundledIcons.get(var1);
         if (zfriends$tex != null) {
            ZPlay.drawTexture(var0, zfriends$tex.id(), var2, var3, var4 - var2, var5 - var3);
         }
      } catch (Throwable throwable) {
      }
   }

   private static void frame(GuiGraphicsExtractor var0, int[] var1, int var2, int var3) {
      var0.fill(var1[0], var1[1], var1[2], var1[1] + var2, var3);
      var0.fill(var1[0], var1[3] - var2, var1[2], var1[3], var3);
      var0.fill(var1[0], var1[1], var1[0] + var2, var1[3], var3);
      var0.fill(var1[2] - var2, var1[1], var1[2], var1[3], var3);
   }

   private void text(GuiGraphicsExtractor var1, String var2, double var3, double var5, double var7, int var9, boolean var10) {
      Font font = Minecraft.getInstance().font;
      Matrix3x2fStack matrix3x2fstack = var1.pose();
      matrix3x2fstack.pushMatrix();

      try {
         double d0 = font.width(var2) * var7;
         float f = (float)(var10 ? var3 - d0 / 2.0 : var3);
         float f1 = (float)(var5 - 3.5 * var7);
         matrix3x2fstack.translate(f, f1);
         matrix3x2fstack.scale((float)var7, (float)var7);
         var1.text(font, var2, 0, 0, var9, false);
      } finally {
         matrix3x2fstack.popMatrix();
      }
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (this.parent != null) {
         try {
            this.parent.extractBackground(var1, -1, -1, var4);
         } catch (Throwable throwable) {
         }
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.mx = var2;
      this.my = var3;
      double d0 = this.s();
      int i = (int)Math.round(88.0 * d0);
      int j = (int)Math.round(120.0 * d0);
      var1.fill(0, i, this.width, this.height, -234486266);
      tex(var1, "coins-rail", 0, i, j, (int)Math.round(1080.0 * d0));
      int k = (int)Math.round(80.0 * d0);
      var1.fill(0, 0, this.width, k, -3815995);
      var1.fill(0, k, this.width, i, -11053992);
      tex(var1, "coins-title", 0, 0, (int)Math.round(420.0 * d0), k);
      int l = this.width;
      int i1 = l - (int)Math.round(535.0 * d0);
      int j1 = l - (int)Math.round(303.0 * d0);
      tex(var1, "coins-library", i1, 0, j1, k);
      int k1 = l - (int)Math.round(279.0 * d0);
      int l1 = l - (int)Math.round(91.0 * d0);
      var1.fill(k1, (int)Math.round(16.0 * d0), l1, (int)Math.round(68.0 * d0), -11974327);
      String s = Long.toString(balance());
      Font font = Minecraft.getInstance().font;
      double d1 = 3.6 * d0;
      double d2 = font.width(s) * d1;
      double d3 = l1 - 12.0 * d0 - d2;
      double d4 = 38.0 * d0;
      tex(var1, "minecoin", (int)Math.round(d3 - 6.0 * d0 - d4), (int)Math.round(23.0 * d0), (int)Math.round(d3 - 6.0 * d0), (int)Math.round(23.0 * d0 + d4));
      this.text(var1, s, d3, 42.0 * d0, d1, -400097, false);
      tex(var1, "coins-plus", l - (int)Math.round(91.0 * d0), (int)Math.round(8.0 * d0), l - (int)Math.round(23.0 * d0), (int)Math.round(76.0 * d0));
      long i2 = System.currentTimeMillis() - gainAt;
      if (i2 < 1400L && gain > 0L) {
         float f = i2 < 1000L ? 1.0F : 1.0F - (float)(i2 - 1000L) / 400.0F;
         int j2 = Math.max(4, Math.round(255.0F * f));
         this.text(var1, "+" + gain, (k1 + l1) / 2.0, 100.0 * d0 + i2 * 0.012 * d0, 3.6 * d0, j2 << 24 | 16377119, true);
      }

      double d6 = 4.0 * d0;

      for (int k2 = 0; k2 < 5; k2++) {
         int[] aint = this.cardBox(k2);
         tex(var1, "coins-card-" + k2, aint[0], aint[1], aint[2], aint[3]);
         boolean flag = k2 == 1 || k2 == 3;
         double d5 = (flag ? 700 : 698) * d0;
         this.text(var1, "FREE!", (aint[0] + aint[2]) / 2.0, d5, d6, -13291225, true);
         if (in(aint, this.mx, this.my)) {
            frame(var1, flag ? aint : new int[]{aint[0], aint[1], aint[2] - 1, aint[3]}, Math.max(1, (int)Math.round(4.0 * d0)), -1);
         }
      }

      for (int l2 = 0; l2 < 2; l2++) {
         int[] aint1 = this.bundleBox(l2);
         this.bundle(var1, l2, aint1, d0);
         if (in(aint1, this.mx, this.my)) {
            frame(var1, new int[]{aint1[0], aint1[1], aint1[2] - 1, aint1[3]}, Math.max(1, (int)Math.round(4.0 * d0)), -1);
         }
      }

      ZBundle.render(this, var1, var2, var3);
   }

   private static void fetchIcons() {
      if (!fetching) {
         fetching = true;
         Thread thread = new Thread(
            () -> {
               try {
                  HttpClient httpclient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8L)).build();
                  Pattern pattern = Pattern.compile("\"icon_url\"\\s*:\\s*\"([^\"]+)\"");

                  for (String[] astring : B_SLUGS) {
                     for (String s : astring) {
                        if (!ICON.containsKey(s)) {
                           try {
                              HttpRequest httprequest = HttpRequest.newBuilder(URI.create("https://api.modrinth.com/v2/project/" + s))
                                 .header("User-Agent", "orevista-bedrocky (minecoins page)")
                                 .timeout(Duration.ofSeconds(10L))
                                 .build();
                              String s1 = httpclient.send(httprequest, BodyHandlers.ofString()).body();
                              Matcher matcher = pattern.matcher(s1);
                              if (matcher.find()) {
                                 ICON.put(s, matcher.group(1).replace("\\/", "/"));
                              }
                           } catch (Throwable throwable) {
                           }
                        }
                     }
                  }
               } finally {
                  fetching = false;
               }
            },
            "orevista-minecoins-icons"
         );
         thread.setDaemon(true);
         thread.start();
      }
   }

   private void bundle(GuiGraphicsExtractor var1, int var2, int[] var3, double var4) {
      tex(var1, "coins-bundle-bg", var3[0], var3[1], var3[2], var3[3]);
      double d0 = (var3[2] - var3[0]) / 871.0;
      double d1 = var3[0];
      double d2 = var3[1];
      byte b0 = -1;
      this.text(var1, B_TITLE[var2], d1 + 18.0 * d0, d2 + 42.0 * var4, 3.4 * var4, b0, false);
      this.text(var1, "Buy", d1 + 18.0 * d0, d2 + 83.0 * var4, 4.3 * var4, b0, false);
      String s = Long.toString(BUNDLE_COINS[var2]);
      this.text(var1, s, d1 + 18.0 * d0, d2 + 123.0 * var4, 4.3 * var4, b0, false);
      Font font = Minecraft.getInstance().font;
      double d3 = d1 + 18.0 * d0 + font.width(s) * 4.3 * var4 + 22.0 * var4;
      tex(var1, "minecoin", (int)Math.round(d3), (int)Math.round(d2 + 103.0 * var4), (int)Math.round(d3 + 40.0 * var4), (int)Math.round(d2 + 143.0 * var4));
      this.text(var1, B_LINE[var2], d1 + 92.0 * d0, d2 + 163.0 * var4, 4.3 * var4, b0, false);
      int i = (int)Math.round(d1 + 525.0 * d0);
      int j = (int)Math.round(d2 + 22.0 * var4);
      int k = (int)Math.round(d1 + 845.0 * d0);
      int l = (int)Math.round(d2 + 190.0 * var4);
      var1.fill(i, j, k, l, -12961222);
      int i1 = Math.max(1, (int)Math.round(3.0 * var4));
      var1.fill(i + i1, j + i1, k - i1, l - i1, -15790320);
      String[] astring = B_SLUGS[var2];
      int j1 = astring.length;
      int k1 = j1 > 6 ? 4 : 3;
      int l1 = (j1 + k1 - 1) / k1;
      double d4 = 8.0 * var4;
      double d5 = Math.min((k - i - 2 * i1 - d4 * (k1 + 1)) / k1, (l - j - 2 * i1 - d4 * (l1 + 1)) / l1);
      boolean flag = false;

      for (int i2 = 0; i2 < j1; i2++) {
         int j2 = i2 / k1;
         int k2 = i2 % k1;
         int l2 = Math.min(k1, j1 - j2 * k1);
         double d6 = l2 * d5 + (l2 - 1) * d4;
         double d7 = (i + k) / 2.0 - d6 / 2.0 + k2 * (d5 + d4);
         double d8 = l1 * d5 + (l1 - 1) * d4;
         double d9 = (j + l) / 2.0 - d8 / 2.0 + j2 * (d5 + d4);
         int i3 = (int)Math.round(d7);
         int j3 = (int)Math.round(d9);
         int k3 = (int)Math.round(d7 + d5);
         int l3 = (int)Math.round(d9 + d5);
         String s1 = ICON.get(astring[i2]);
         ZFriends.Tex zfriends$tex = null;
         if (s1 != null) {
            try {
               zfriends$tex = ZStore.pic(s1);
            } catch (Throwable throwable) {
            }
         }

         if (zfriends$tex != null) {
            ZPlay.drawTexture(var1, zfriends$tex.id(), i3, j3, k3 - i3, l3 - j3);
         } else {
            var1.fill(i3, j3, k3, l3, -14013908);
            flag = flag || s1 == null;
         }
      }

      if (flag) {
         fetchIcons();
      }

      this.text(var1, "FREE!", (var3[0] + var3[2]) / 2.0, d2 + 233.0 * var4, 4.0 * var4, -13291225, true);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (ZBundle.clicked(var1)) {
         return true;
      } else {
         int i = (int)var1.x();
         int j = (int)var1.y();
         double d0 = this.s();
         if (j < 80.0 * d0 && i < 420.0 * d0) {
            this.onClose();
            return true;
         } else if (j < 80.0 * d0 && i >= this.width - 535.0 * d0 && i < this.width - 303.0 * d0) {
            this.onClose();
            return true;
         } else {
            for (int k = 0; k < 5; k++) {
               if (in(this.cardBox(k), i, j)) {
                  add(CARD_COINS[k]);
                  click();
                  return true;
               }
            }

            for (int l = 0; l < 2; l++) {
               if (in(this.bundleBox(l), i, j)) {
                  ZBundle.ask(BUNDLE_COINS[l]);
                  click();
                  return true;
               }
            }

            return super.mouseClicked(var1, var2);
         }
      }
   }

   private static void click() {
      try {
         ZSound.click();
      } catch (Throwable throwable) {
      }
   }
}
