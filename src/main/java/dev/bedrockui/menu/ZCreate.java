package dev.bedrockui.menu;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.WorldTypeEntry;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

public class ZCreate extends ZForm {
   public static boolean classic;
   private static ZCreate current;
   private final Screen cws;
   private final WorldCreationUiState ui;
   private final ZForm.Field name;
   private final ZForm.Field seed;
   private final ZForm.Field respawn;
   private final ZForm.Field tick;
   private boolean cwsReady;
   private static final Identifier PREVIEW = Identifier.withDefaultNamespace("textures/gui/title/background/panorama_0.png");
   private static final String[] CAT_NAMES = new String[]{
      "General", "Advanced", "Multiplayer", "Cheats", "Resource packs", "Behavior packs", "Experiments"
   };
   private static final String[] CAT_ASSETS = new String[]{
      "general-icon", "advanced-icon", "multiplayer-icon", "cheats-icon", "resource-packs-icon", "behaviour-packs-icon", "experimental-features-icon"
   };
   private long hcSince;
   private final ZWorldExtras.Extras extras = new ZWorldExtras.Extras();
   private boolean simOpen;
   private int flatCache = -1;
   private long flatAt;
   private boolean flatList;
   private static final int[] SIM = new int[]{5, 6, 8, 10, 12};
   private boolean packsActive;
   private LinkedHashSet<String> resSel;
   private Object dataRepo;
   private Set<Object> handledRules;
   private final Map<Object, ZForm.Field> ruleFields = new HashMap<>();
   static final String[] IC_PLAYER = new String[]{
      "aaaaaaaaaaaaaaaa",
      "abbbbbbbbbbbbbba",
      "abbbbbbbbbbbbbba",
      "abccccccccccccba",
      "acccccccccccccca",
      "accddccccccddcca",
      "accdecccccceddca",
      "acccccffffccccca",
      "acccccffffccccca",
      "accccggggggcccca",
      "acccccccccccccca",
      "aaaaaaaaaaaaaaaa",
      "................",
      "................",
      "................",
      "................"
   };
   static final int[] IC_PLAYER_P = new int[]{-14803426, -10864102, -2056080, -1, -12948784, -4161456, -7714262};
   static final String[] IC_CHEATS = new String[]{
      "aa............aa",
      "aabbbbbbbbbbbbaa",
      ".bbccccccccccbb.",
      ".bcccddddddcccb.",
      ".bccddddddddccb.",
      ".bcddddeeddddcb.",
      ".bcdddeeeedddcb.",
      ".bcddeeeeeeddcb.",
      ".bcddeeeeeeddcb.",
      ".bcdddeeeedddcb.",
      ".bcddddeeddddcb.",
      ".bccddddddddccb.",
      ".bcccddddddcccb.",
      ".bbccccccccccbb.",
      "aabbbbbbbbbbbbaa",
      "aa............aa"
   };
   static final int[] IC_CHEATS_P = new int[]{-12525360, -14803426, -10876390, -7726550, -5232070};
   static final String[] IC_EXP = new String[]{
      "................",
      "......aaaa......",
      "....aabbbbaa....",
      "...abbccccbba...",
      "..abccaaaaccba..",
      "..abcaddddacba..",
      ".abcadeeeedacba.",
      ".abcadeffedacba.",
      ".abcadeffedacba.",
      ".abcadeeeedacba.",
      "..abcaddddacba..",
      "..abccaaaaccba..",
      "...abbccccbba...",
      "....aabbbbaa....",
      "......aaaa......",
      "................"
   };
   static final int[] IC_EXP_P = new int[]{-14018043, -1013216, -16320, -7714288, -8064, -1};

   public static Screen wrap(Screen vanilla) {
        if (current != null && current.cws == vanilla) return current;
        try { current = new ZCreate(vanilla); return current; }
        catch (Throwable t) { System.out.println("[Orevista/Create] " + t); return vanilla; }
    }

   /** For Orevista's settings preview: a separate copy on "Advanced" with Flat World turned on. */
    public static Screen previewFlat(Screen vanilla) {
        try { ZCreate z = new ZCreate(vanilla); z.tab = 1; z.scroll = 0; z.setFlat(true); return z; }
        catch (Throwable t) { System.out.println("[Orevista/Create] preview " + t); return null; }
    }

   private ZCreate(Screen cws) throws Exception {
        super(L.t("Create New World"));
        this.cws = cws;
        this.ui = (WorldCreationUiState) cws.getClass().getMethod("getUiState").invoke(cws);
        name = new Field(ui.getName(), 64, false, v -> { if (!v.trim().isEmpty()) ui.setName(v.trim()); });
        seed = new Field(ui.getSeed(), 32, false, ui::setSeed);
        respawn = new Field(String.valueOf(rules().get(GameRules.RESPAWN_RADIUS)), 3, true, v -> setInt(GameRules.RESPAWN_RADIUS, v, 0, 128));
        tick = new Field(String.valueOf(rules().get(GameRules.RANDOM_TICK_SPEED)), 4, true, v -> setInt(GameRules.RANDOM_TICK_SPEED, v, 0, 4096));
    }

   @Override protected String title() { return L.t("CREATE NEW WORLD"); }

   // ---------- settings ----------

    private GameRules rules() { return ui.getGameRules(); }

   private boolean rule(GameRule<Boolean> r) { Boolean b = rules().get(r); return b != null && b; }

   private <T> void set(GameRule<T> r, T v) { GameRules g = rules(); g.set(r, v, null); ui.setGameRules(g); }

   private void flip(GameRule<Boolean> r) { set(r, !rule(r)); }

   private void setInt(GameRule<Integer> r, String v, int min, int max) {
        try { set(r, Math.max(min, Math.min(max, Integer.parseInt(v.trim())))); } catch (NumberFormatException e) { /* keep old */ }
    }

   private boolean hardcore() { return ui.getGameMode() == SelectedGameMode.HARDCORE; }

   private void setHardcore(boolean on) {
        ui.setGameMode(on ? SelectedGameMode.HARDCORE : SelectedGameMode.SURVIVAL);
    }

   // ---------- actions ----------

    @Override
    protected void back() {
        commit();
        readyVanilla();
        current = null;
        try { cws.getClass().getMethod("popScreen").invoke(cws); }
        catch (Throwable t) { System.out.println("[Orevista/Create] back " + t); }
    }

   /** The vanilla screen needs init (minecraft, font, tabs) before onCreate can run. */
    private void readyVanilla() {
        if (cwsReady) return;
        cwsReady = true;
        ZGuard.quiet(() -> {
            try { Screen.class.getMethod("init", int.class, int.class).invoke(cws, width, height); }
            catch (Throwable t) { System.out.println("[Orevista/Create] vanilla init " + (t.getCause() != null ? t.getCause() : t)); }
        });
    }

   private void create() {
        if (ZLock.ON) { say(L.t("Not available in this version")); return; }
        commit();
        applyResourcePacks();
        readyVanilla();
        try { ZWorldExtras.created((String) ui.getClass().getMethod("getTargetFolder").invoke(ui), extras); } catch (Throwable t) { System.out.println("[Orevista/Create] extras " + t); }
        try {
            Method m = cws.getClass().getDeclaredMethod("onCreate");
            m.setAccessible(true);
            m.invoke(cws);
            current = null;
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t;
            System.out.println("[Orevista/Create] create " + c);
            c.printStackTrace(System.out);
            say(L.t("Couldn't create the world"));
        }
    }

   private void vanillaPacks(String method) {
        commit();
        try {
            Object cfg = ui.getSettings().dataConfiguration();
            for (Method m : cws.getClass().getDeclaredMethods())
                if (m.getName().equals(method) && m.getParameterCount() == 1) { m.setAccessible(true); m.invoke(cws, cfg); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Create] " + method + " " + t); }
    }

   @Override protected boolean social() { return true; }

   @Override
   protected void left(GuiGraphicsExtractor var1) {
      int i = this.topH + 3;
      int j = Math.round(i - this.leftScroll);
      int k = this.leftScrollbarX() - Math.round(this.W * 0.008F);
      int l = Math.round(this.W * 0.019F);
      int i1 = k - l - Math.round(this.W * 0.004F);
      int j1 = j + Math.round(this.H * 0.034F);
      int k1 = Math.round(this.H * 0.3F);
      boolean flag = this.hardcore();
      if (flag && this.hcSince == 0L) {
         this.hcSince = System.nanoTime();
      }

      if (!flag) {
         this.hcSince = 0L;
      }

      int l1 = flag ? Math.max(3, Math.round(this.H * 0.006F)) : 2;
      KxFx.fill(var1, l - l1, j1 - l1, l + i1 + l1, j1 + k1 + l1, flag ? -3003605 : -14803426);
      if (flag) {
         KxFx.fill(var1, l - 1, j1 - 1, l + i1 + 1, j1 + k1 + 1, -10876406);
      }

      ZFriends.Tex zfriends$tex = ZFriends.asset(this.previewPic());
      if (zfriends$tex != null) {
         ZPlay.drawCover(var1, zfriends$tex.id(), l, j1, i1, k1, zfriends$tex.w(), zfriends$tex.h());
      } else {
         KxPatch.previewCover(var1, PREVIEW, l, j1, i1, k1, 1, 1);
      }

      if (flag) {
         float f = k1 * 0.13F;
         float f1 = (float)(System.nanoTime() - this.hcSince) / 1.0E9F;
         float f2 = l + i1 / 2.0F - f / 2.0F;
         float f3 = j1 + k1 - f - k1 * 0.06F;
         if (f1 < 1.2F) {
            ZPlay.hardcoreHeartAppear(var1, f2, f3, f, f1);
         } else {
            TogHover.hcHeartPulse(var1, f2, f3, f);
         }
      }

      int i2 = j1 + k1 + Math.round(this.H * 0.02F);
      int j2 = Math.round(this.H * 0.08F);
      this.button(var1, l, i2, i1, j2, "", 1, this::create);
      float f10 = this.H / 270.0F;
      float f11 = l + i1 / 2.0F;
      float f4 = i2 + (j2 - Math.max(2, j2 / 14)) / 2.0F;
      if (!ZTen.draw(var1, L.t("CREATE"), f11, f4 + f10, 7.0F * f10, 1174405120) || !ZTen.draw(var1, L.t("CREATE"), f11, f4, 7.0F * f10, -1)) {
         this.bold(var1, L.t("CREATE"), f11, f4, this.ts * 1.2F, -1, true);
      }

      int k2 = i2 + j2 + Math.round(this.H * 0.016F);
      this.button(var1, l, k2, i1, j2, L.t("Create on Realms"), 0, this::realms);
      int l2 = 0;
      if (this.achievementsOff()) {
         f4 = this.H / 270.0F;
         l2 = Math.round(16.0F * f4);
         String s = L.t("Achievements disabled");
         float f5 = this.font().width(s) * ZText.crisp(this.ts);
         float f6 = 8.6F * f4;
         float f7 = 3.0F * f4;
         float f8 = l + i1 / 2.0F - (f6 + f7 + f5) / 2.0F;
         float f9 = k2 + j2 + 11.0F * f4;
         ZFriends.icon(var1, "icon-info-", Math.round(f8), Math.round(f9 - f6 / 2.0F), Math.round(f6), Math.round(f6));
         this.text(var1, s, f8 + f6 + f7, f9, this.ts, -1, false);
      }

      int i3 = k2 + j2 + Math.round(this.H * 0.022F) + l2;
      int j3 = Math.round(this.H * 0.089F);
      KxFx.fill(var1, 0, i3 - Math.round(this.H * 0.006F), this.leftW, i3, -14803426);

      for (int k3 = 0; k3 < CAT_NAMES.length; k3++) {
         int l3 = k3;
         this.cat(var1, i3 + k3 * j3, j3, k3, this.tab == k3, () -> {
            if (this.tab != l3) {
               this.tab = l3;
               this.scroll = 0.0F;
               this.simOpen = false;
            }
         });
      }

      this.leftContentH = i3 + CAT_NAMES.length * j3 - j;
   }

   private void cat(GuiGraphicsExtractor var1, int var2, int var3, int var4, boolean var5, Runnable var6) {
      int i;
      boolean flag1;
      label33: {
         i = this.leftScrollbarX() - Math.round(this.W * 0.006F);
         if (!var5) {
            this.over(0, var2, i, var2 + var3);
            if (false) {
               flag1 = true;
               break label33;
            }
         }

         flag1 = false;
      }

      boolean flag = flag1;
      if (var5 || flag) {
         KxFx.fill(var1, 0, var2, i, var2 + var3, var5 ? -12039862 : -12829378);
      }

      if (var5) {
         KxFx.fill(var1, 0, var2, i, var2 + 2, -10855588);
         KxFx.fill(var1, 0, var2 + var3 - 2, i, var2 + var3, -10855588);
      }

      float f = var3 * 0.5F;
      int j = Math.round(this.W * 0.019F);
      int k = Math.round(var2 + var3 / 2.0F - f / 2.0F);
      if (!KxPatch.catIcon(var1, CAT_ASSETS[var4], j, k, Math.round(f), Math.round(f), var5)) {
         String[][] astring = new String[][]{ZEdit.IC_GEAR, ZEdit.IC_ADV, IC_PLAYER, IC_CHEATS, ZEdit.IC_PACK, ZEdit.IC_PACK, IC_EXP};
         int[][] aint = new int[][]{ZEdit.IC_GEAR_P, ZEdit.IC_ADV_P, IC_PLAYER_P, IC_CHEATS_P, ZEdit.IC_PACK_P, ZEdit.IC_PACK_P, IC_EXP_P};
         ZPlay.drawIcon(var1, astring[var4], aint[var4], j, k, f);
      }

      float f1 = j + f + this.W * 0.012F;
      this.fit(var1, L.t(CAT_NAMES[var4]), f1, var2 + var3 / 2.0F, i - f1 - this.W * 0.008F, this.ts, -1, false);
      this.hit(0, var2, i, var2 + var3, var6);
   }

   private boolean achievementsOff() {
        try { return ui.getGameMode() == SelectedGameMode.CREATIVE || (!hardcore() && ui.isAllowCommands()); } catch (Throwable t) { return false; }
    }

   private void realms() {
        commit();
        try {
            Class<?> c = Class.forName("com.mojang.realmsclient.RealmsMainScreen");
            for (java.lang.reflect.Constructor<?> k : c.getConstructors())
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isInstance(this)) { minecraft.gui.setScreen((Screen) k.newInstance(this)); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Create] realms " + t); }
        say(L.t("Realms isn't available"));
    }

   @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        return switch (tab) {
            case 1 -> advanced(g, y); case 2 -> multiplayer(g, y); case 3 -> cheats(g, y);
            case 4 -> resourcePacks(g, y); case 5 -> dataPacks(g, y, false); case 6 -> dataPacks(g, y, true);
            default -> general(g, y);
        };
    }

   private int general(GuiGraphicsExtractor var1, int var2) {
      boolean flag = this.hardcore();
      var2 += this.sp;
      var2 = this.label(var1, L.t("World name"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      int i = Math.round(this.H * 0.088F);
      this.field(var1, this.cx0, var2, this.cx1 - this.cx0, i, this.name, false, L.t("My World"));
      var2 += i + this.sp;
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = TogHover.hcLabel(this, var1, L.t("Game mode"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      boolean flag1 = this.ui.getGameMode() == SelectedGameMode.CREATIVE;
      var2 = this.segments(
         var1,
         var2,
         new String[]{L.t("Survival"), L.t("Creative")},
         flag1 ? 1 : 0,
         flag,
         var2x -> this.ui.setGameMode(var2x == 1 ? SelectedGameMode.CREATIVE : (flag ? SelectedGameMode.HARDCORE : SelectedGameMode.SURVIVAL))
      );
      var2 += Math.round(this.sp * 0.5F);
      var2 = this.desc(
         var1,
         flag1
            ? ZBedrockFiles.t("Build and explore with every block and item. You can fly and nothing can hurt you.")
            : ZBedrockFiles.t("Survive: gather resources, craft tools and face the monsters of a world waiting to be discovered."),
         var2,
         this.cx1 - this.cx0
      );
      var2 += Math.round(this.sp * 0.6F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.label(var1, L.t("Difficulty"), var2, flag ? -3092012 : -1);
      var2 += Math.round(this.sp * 0.5F);
      Difficulty difficulty = flag ? Difficulty.HARD : this.ui.getDifficulty();
      var2 = this.segments(
         var1,
         var2,
         new String[]{L.t("Peaceful"), L.t("Easy"), L.t("Normal"), L.t("Hard")},
         difficulty.ordinal(),
         flag,
         var1x -> this.ui.setDifficulty(Difficulty.values()[var1x])
      );
      var2 += Math.round(this.sp * 0.5F);
      String[] astring = new String[]{
         ZBedrockFiles.t("No monsters and only some neutral mobs. You never get hungry and health refills on its own."),
         ZBedrockFiles.t("Monsters appear but deal less damage. When hunger runs out, you lose health down to 5 hearts."),
         ZBedrockFiles.t("Monsters appear with normal damage. When hunger runs out, you lose health down to half a heart."),
         ZBedrockFiles.t("Monsters appear and deal more damage. When hunger runs out, you can lose all your health.")
      };
      var2 = this.desc(var1, astring[difficulty.ordinal()], var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.6F);
      this.sep(var1, var2);
      var2 += this.sepH;
      int j = Math.round(this.W * 0.062F);
      int k = Math.round(this.H * 0.052F);
      var2 += this.sp;
      int i1 = this.label(var1, L.t("Hardcore"), var2, flag1 ? -3092012 : -1, this.cx1 - this.cx0 - j - this.W * 0.04F);
      int j1 = i1 + Math.round(this.lh * 0.45F);
      int k1 = this.desc(var1, L.t("You can't respawn if you die. Good luck! You'll need it."), j1, this.cx1 - this.cx0 - j - this.W * 0.04F);
      int l = var2 + (k1 - var2) / 2 - k / 2;
      this.toggle(var1, this.cx1 - j, l, j, k, flag, flag1, true);
      if (!flag1) {
         this.hit(this.cx1 - j, l, this.cx1, l + k, () -> TogHover.hcSet(this, !flag));
      }

      var2 = k1 + Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      return var2 + this.sepH + this.sp;
   }

   private String previewPic() {
        if (!flat()) return "world-preview-default";
        int i = ZPrefs.flatPresets ? flatIdx() : 0;
        return ZFlat.PICS[Math.max(0, i)];
    }

   private int flatIdx() {
        long now = System.currentTimeMillis();
        if (now - flatAt > 300) { flatAt = now; flatCache = ZFlat.current(ui); }
        return flatCache;
    }

   private int flatSection(GuiGraphicsExtractor var1, int var2) {
      int i = this.flatIdx();
      var2 += this.sp;
      var2 = this.label(var1, L.t("Flat World Presets"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      int j = Math.round(this.H * 0.088F);
      String s = i >= 0 ? ZFlat.label(i) : L.t("Custom");
      this.button(var1, this.cx0, var2, this.cx1 - this.cx0, j, "", 0, () -> this.flatList = true);
      this.fit(var1, s, this.cx0 + this.W * 0.018F, var2 + (j - Math.max(2, j / 14)) / 2.0F, this.cx1 - this.cx0 - this.W * 0.06F, this.ts, -13948117, false);
      this.chevron(var1, this.cx1 - Math.round(this.W * 0.03F), var2 + (j - Math.max(2, j / 14)) / 2, Math.max(4, Math.round(this.H * 0.012F)), false);
      var2 += j + Math.round(this.sp * 0.6F);
      var2 = this.desc(var1, L.t("The layers of blocks that make up your flat world"), var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.5F);
      int k = Math.round(this.H * 0.04F);
      int l = Math.round(this.font().width(L.t("Capes")) * this.ts + this.W * 0.024F);
      KxFx.fill(var1, this.cx0, var2, this.cx0 + l, var2 + k, -12039862);
      KxFx.fill(var1, this.cx0, var2, this.cx0 + l, var2 + 2, -10855588);
      this.fit(var1, L.t("Capes"), this.cx0 + this.W * 0.01F, var2 + k / 2.0F, l, this.ts * 0.9F, -1, false);
      var2 += k;
      List<Object[]> list = ZFlat.layers(this.ui);
      int i1 = Math.round(this.H * 0.089F);
      int j1 = Math.round(this.H * 0.07F);
      int k1 = var2 + j1 + i1 * list.size() + Math.round(this.sp * 0.5F);
      KxFx.fill(var1, this.cx0, var2, this.cx1, k1, -14803426);
      KxFx.fill(var1, this.cx0 + 2, var2 + 2, this.cx1 - 2, k1 - 2, -13553101);
      this.fit(var1, L.t("Material"), this.cx0 + this.W * 0.014F, var2 + j1 / 2.0F, (this.cx1 - this.cx0) / 2.0F, this.ts * 0.9F, -3092012, false);
      String s1 = L.t("Height");
      this.fit(
         var1,
         s1,
         this.cx1 - this.W * 0.014F - this.font().width(s1) * this.ts * 0.9F,
         var2 + j1 / 2.0F,
         (this.cx1 - this.cx0) / 3.0F,
         this.ts * 0.9F,
         -3092012,
         false
      );
      var2 += j1;

      for (Object[] aobject : list) {
         float f = i1 * 0.8F;
         ZFlat.icon(var1, aobject[0], this.cx0 + this.W * 0.014F, var2 + (i1 - f) / 2.0F, f);
         this.fit(
            var1,
            String.valueOf(aobject[1]),
            this.cx0 + this.W * 0.014F + f + this.W * 0.01F,
            var2 + i1 / 2.0F,
            (this.cx1 - this.cx0) * 0.6F,
            this.ts,
            -1,
            false
         );
         String s2 = String.valueOf(aobject[2]);
         this.fit(var1, s2, this.cx1 - this.W * 0.014F - this.font().width(s2) * this.ts, var2 + i1 / 2.0F, this.W * 0.1F, this.ts, -1, false);
         var2 += i1;
      }

      return k1 + Math.round(this.sp * 0.4F);
   }

   @Override
   protected void overlay(GuiGraphicsExtractor var1) {
      if (this.flatList) {
         KxFx.fill(var1, 0, 0, this.W, this.H, -1442840576);
         this.hitAll(() -> {});
         int i = this.flatIdx();
         int j = Math.round(this.W * 0.49F);
         int k = (this.W - j) / 2;
         int l = Math.round(this.H * 0.089F);
         int i1 = Math.round(this.H * 0.09F);
         int j1 = i1 + l * ZFlat.IDS.length + 8;
         int k1 = Math.max(4, (this.H - j1) / 2);
         KxFx.fill(var1, k - 2, k1 - 2, k + j + 2, k1 + j1 + 2, -14803426);
         KxFx.fill(var1, k, k1, k + j, k1 + i1, -12039862);
         ZText.fit(var1, this.font(), L.t("Flat World Presets"), this.W / 2.0F, k1 + i1 / 2.0F, j * 0.8F, this.ts, -1, true, false);
         int l1 = Math.round(i1 * 0.32F);
         int i2 = k + j - i1 / 2;
         int j2 = k1 + i1 / 2;
         boolean flag = this.over(i2 - i1 / 2, k1, k + j, k1 + i1);

         for (int k2 = -l1 / 2; k2 <= l1 / 2; k2++) {
            KxFx.fill(var1, i2 + k2, j2 + k2 - 1, i2 + k2 + 2, j2 + k2 + 1, flag ? -1 : -3092012);
            KxFx.fill(var1, i2 + k2, j2 - k2 - 1, i2 + k2 + 2, j2 - k2 + 1, flag ? -1 : -3092012);
         }

         this.hit(i2 - i1 / 2, k1, k + j, k1 + i1, () -> this.flatList = false);
         int j4 = k1 + i1 + 4;
         KxFx.fill(var1, k, j4 - 4, k + j, k1 + j1, -13553101);

         for (int l2 = 0; l2 < ZFlat.IDS.length; l2++) {
            int i3 = l2;
            boolean flag1 = this.over(k + 2, j4, k + j - 2, j4 + l - 2);
            KxFx.fill(var1, k + 2, j4, k + j - 2, j4 + l - 2, flag1 ? -12039862 : -10987430);
            this.fit(var1, ZFlat.label(l2), k + this.W * 0.018F, j4 + l / 2.0F, j * 0.75F, this.ts, -1, false);
            if (l2 == i) {
               int j3 = k + j - Math.round(this.W * 0.03F);
               int k3 = j4 + l / 2;
               int l3 = Math.max(4, Math.round(this.H * 0.012F));

               for (int i4 = 0; i4 < l3; i4++) {
                  KxFx.fill(var1, j3 - l3 + i4, k3 + i4 - l3 / 2, j3 - l3 + i4 + 2, k3 + i4 - l3 / 2 + 2, -1);
               }

               for (int k4 = 0; k4 < 2 * l3; k4++) {
                  KxFx.fill(var1, j3 + k4, k3 + l3 / 2 - k4, j3 + k4 + 2, k3 + l3 / 2 - k4 + 2, -1);
               }
            }

            this.hit(k + 2, j4, k + j - 2, j4 + l - 2, () -> {
               if (ZFlat.apply(this.ui, i3)) {
                  this.flatAt = 0L;
               }

               this.flatList = false;
            });
            j4 += l;
         }
      }
   }

   @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if (flatList && e.key() == ZKeys.ESC) { flatList = false; return true; }
        return super.keyPressed(e);
    }

   private static String presetName(WorldTypeEntry e) {
        String k = String.valueOf(e.preset().unwrapKey().orElse(null));
        if (k.contains("large_biomes")) return L.t("Large Biomes");
        if (k.contains("amplified")) return L.t("Amplified");
        if (k.contains("single_biome")) return L.t("Single Biome");
        if (k.contains("flat")) return L.t("Flat");
        if (k.contains("debug")) return L.t("Debug");
        if (k.contains("normal") || k.contains("default")) return L.t("Normal");
        String s = k.substring(k.lastIndexOf(':') + 1).replace("]", "").replace('_', ' ');
        return s.isEmpty() ? "?" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

   @SuppressWarnings("unchecked")
    private WorldTypeEntry presetBy(String name) {
        java.util.List<WorldTypeEntry> all = new java.util.ArrayList<>();
        try { all.addAll(ui.getNormalPresetList()); } catch (Throwable ignored) {}
        try { all.addAll((java.util.List<WorldTypeEntry>) ui.getClass().getMethod("getAltPresetList").invoke(ui)); } catch (Throwable ignored) {}
        for (WorldTypeEntry e : all) if (presetName(e).equals(name)) return e;
        return null;
    }

   private boolean flat() { WorldTypeEntry w = ui.getWorldType(); return w != null && presetName(w).equals(L.t("Flat")); }

   private void setFlat(boolean on) {
        WorldTypeEntry e = presetBy(on ? L.t("Flat") : L.t("Normal"));
        if (e != null) ui.setWorldType(e);
    }

   private int simDistance() {
        try {
            Object opts = minecraft.getClass().getField("options").get(minecraft);
            Object oi = opts.getClass().getMethod("simulationDistance").invoke(opts);
            return (Integer) oi.getClass().getMethod("get").invoke(oi);
        } catch (Throwable t) { return 8; }
    }

   private void setSimDistance(int v) {
        try {
            Object opts = minecraft.getClass().getField("options").get(minecraft);
            Object oi = opts.getClass().getMethod("simulationDistance").invoke(opts);
            oi.getClass().getMethod("set", Object.class).invoke(oi, v);
            opts.getClass().getMethod("save").invoke(opts);
        } catch (Throwable t) { System.out.println("[Orevista/Create] sim " + t); }
    }

   private int advanced(GuiGraphicsExtractor var1, int var2) {
      var2 += this.sp;
      var2 = this.label(var1, L.t("World seed"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      int i = Math.round(this.H * 0.088F);
      int j = Math.round(this.W * 0.165F);
      int k = Math.round(this.W * 0.01F);
      this.field(var1, this.cx0, var2, this.cx1 - this.cx0 - j - k, i, this.seed, false, "");
      this.button(var1, this.cx1 - j, var2, j, i, L.t("Templates"), 0, () -> {
         this.commit();
         this.minecraft.gui.setScreen(new ZSeedTemplates(this, var1x -> {
            this.seed.value = var1x;
            this.ui.setSeed(var1x);
         }));
      });
      var2 += i + Math.round(this.sp * 0.5F);
      var2 = this.desc(var1, L.t("Guides the algorithm that magically creates your world"), var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 = this.toggleRow(var1, var2, L.t("Flat world"), ZBedrockFiles.t("Completely flat land, great for building"), this.flat(), false, () -> {
         this.setFlat(!this.flat());
         this.flatAt = 0L;
      });
      if (this.flat() && ZPrefs.flatPresets) {
         var2 = this.flatSection(var1, var2);
         this.sep(var1, var2);
         var2 += this.sepH;
      }

      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Starting map"),
         ZBedrockFiles.t("You start with an empty map that fills in as you explore"),
         this.extras.startMap,
         false,
         () -> this.extras.startMap = !this.extras.startMap
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Bonus chest"),
         L.t("Spawn near a chest with items to help you get started"),
         this.ui.isBonusChest(),
         false,
         () -> this.ui.setBonusChest(!this.ui.isBonusChest())
      );
      var2 = this.toggleRow(
         var1, var2, L.t("Show coordinates"), L.t("Shows your current location"), this.extras.coords, false, () -> this.extras.coords = !this.extras.coords
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Show days played"),
         L.t("Shows the number of in-game days played"),
         this.extras.days,
         false,
         () -> this.extras.days = !this.extras.days
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Recipe unlocking"),
         L.t("Collect materials to unlock recipes in the recipe book"),
         this.extras.recipeUnlock,
         false,
         () -> this.extras.recipeUnlock = !this.extras.recipeUnlock
      );
      Integer integer = this.rules().get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
      int l = GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER.defaultValue();
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Fire spreads"),
         L.t("Fire can spread between entities"),
         integer != null && integer != 0,
         false,
         () -> this.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, integer != null && integer != 0 ? 0 : (l != 0 ? l : 128))
      );
      var2 = this.toggleRow(
         var1, var2, L.t("TNT explodes"), L.t("The red box goes \"Boom\""), this.rule(GameRules.TNT_EXPLODES), false, () -> this.flip(GameRules.TNT_EXPLODES)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Mob loot"),
         ZBedrockFiles.t("Mobs leave their items behind when they die"),
         this.rule(GameRules.MOB_DROPS),
         false,
         () -> this.flip(GameRules.MOB_DROPS)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Natural regeneration"),
         ZBedrockFiles.t("Your health goes up or down depending on your hunger bar"),
         this.rule(GameRules.NATURAL_HEALTH_REGENERATION),
         false,
         () -> this.flip(GameRules.NATURAL_HEALTH_REGENERATION)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Tile drops"),
         L.t("Blocks drop items when broken"),
         this.rule(GameRules.BLOCK_DROPS),
         false,
         () -> this.flip(GameRules.BLOCK_DROPS)
      );
      Integer integer1 = this.rules().get(GameRules.PLAYERS_SLEEPING_PERCENTAGE);
      int i1 = integer1 == null ? 100 : integer1;
      boolean flag = i1 <= 100;
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Skip night by sleeping"),
         ZBedrockFiles.t("Sleeping in a bed at night skips to the morning"),
         flag,
         false,
         () -> this.set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, flag ? 101 : 100)
      );
      var2 += this.sp;
      String s = !flag ? "—" : (i1 >= 100 ? L.t("Everyone (100%)") : (i1 <= 0 ? L.t("None (0%)") : i1 + "%"));
      float f = this.font().width(s) * ZText.crisp(this.ts);
      int k2 = this.label(var1, L.t("Required Sleeping Players"), var2, flag ? -1 : -3092012, this.cx1 - this.cx0 - f - this.W * 0.02F);
      this.text(var1, s, this.cx1 - f, var2 + this.lh / 2.0F, this.ts, -1, false);
      var2 = k2 + Math.round(this.lh * 0.45F);
      var2 = this.desc(var1, L.t("How many players need to be sleeping to skip the night?"), var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.5F);
      int j1 = Math.round(this.H * 0.06F);
      if (flag) {
         this.slider(
            var1,
            this.cx0,
            var2,
            this.cx1 - this.cx0,
            j1,
            Math.min(100, Math.max(0, i1)) / 100.0,
            var1x -> this.set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, (int)Math.round(var1x * 100.0))
         );
      } else {
         KxFx.fill(var1, this.cx0, var2 + j1 / 2 - 2, this.cx1, var2 + j1 / 2 + 2, -9539728);
      }

      var2 += j1 + this.sp;
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Immediate respawn"),
         L.t("Skip the \"You Died!\" screen and respawn immediately"),
         this.rule(GameRules.IMMEDIATE_RESPAWN),
         false,
         () -> this.flip(GameRules.IMMEDIATE_RESPAWN)
      );
      var2 += this.sp;
      var2 = this.label(var1, L.t("Respawn radius"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      this.field(var1, this.cx0, var2, this.cx1 - this.cx0, i, this.respawn, false, "10");
      var2 += i + Math.round(this.sp * 0.5F);
      var2 = this.desc(
         var1,
         L.t("When you die with no spawn point set, you respawn within this block radius (max. 128)"),
         var2,
         this.cx1 - this.cx0
      );
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.label(var1, L.t("Simulation distance"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      int k1 = this.simDistance();
      this.button(var1, this.cx0, var2, this.cx1 - this.cx0, i, "", 0, () -> this.simOpen = !this.simOpen);
      this.text(var1, k1 + L.t(" Pieces"), this.cx0 + this.W * 0.014F, var2 + (i - Math.max(2, i / 14)) / 2.0F, this.ts, -13948117, false);
      this.chevron(var1, this.cx1 - Math.round(this.W * 0.025F), var2 + (i - Math.max(2, i / 14)) / 2, Math.round(this.H * 0.012F), this.simOpen);
      var2 += i;
      if (this.simOpen) {
         for (int l1 : SIM) {
            int i2 = Math.round(this.H * 0.07F);
            boolean flag1 = l1 == k1;
            boolean flag2 = this.over(this.cx0, var2, this.cx1, var2 + i2);
            KxFx.fill(var1, this.cx0, var2, this.cx1, var2 + i2, flag1 ? -12810969 : (flag2 ? -10855588 : -13553101));
            this.text(var1, l1 + L.t(" Pieces"), this.cx0 + this.W * 0.014F, var2 + i2 / 2.0F, this.ts, -1, false);
            int j2 = l1;
            this.hit(this.cx0, var2, this.cx1, var2 + i2, () -> {
               this.setSimDistance(j2);
               this.simOpen = false;
            });
            var2 += i2;
         }
      }

      var2 += Math.round(this.sp * 0.5F);
      int l2 = k1 * 16;
      var2 = this.desc(
         var1, L.t("The game loads and updates things within a range of ") + l2 + "x" + l2 + L.t(" blocks from the player"), var2, this.cx1 - this.cx0
      );
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.heading(var1, L.t("Java Edition Only"), var2);
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      List list = this.ui.getNormalPresetList();
      if (list != null && !list.isEmpty()) {
         var2 += this.sp;
         var2 = this.label(var1, L.t("World Type"), var2, -1);
         var2 += Math.round(this.sp * 0.5F);
         String[] astring = new String[list.size()];
         int i3 = -1;

         for (int j3 = 0; j3 < astring.length; j3++) {
            astring[j3] = presetName((WorldTypeEntry)list.get(j3));
            if (((WorldTypeEntry)list.get(j3)).equals(this.ui.getWorldType())) {
               i3 = j3;
            }
         }

         var2 = this.segments(var1, var2, astring, Math.max(i3, this.flat() ? -1 : 0), false, var2x -> this.ui.setWorldType((WorldTypeEntry)list.get(var2x)));
         var2 += Math.round(this.sp * 0.6F);
         this.sep(var1, var2);
         var2 += this.sepH;
      }

      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Generate Structures"),
         L.t("Villages, temples, strongholds and other structures"),
         this.ui.isGenerateStructures(),
         false,
         () -> this.ui.setGenerateStructures(!this.ui.isGenerateStructures())
      );
      return var2 + this.sp;
   }

   private void chevron(GuiGraphicsExtractor var1, int var2, int var3, int var4, boolean var5) {
      int i = Math.max(1, var4 / 4);

      for (int j = 0; j < var4; j++) {
         int k = var5 ? var3 + var4 / 2 - j : var3 - var4 / 2 + j;
         KxFx.fill(var1, var2 - var4 + j, k, var2 - var4 + j + i + 1, k + i + 1, -13948117);
         KxFx.fill(var1, var2 + var4 - j - i - 1, k, var2 + var4 - j, k + i + 1, -13948117);
      }
   }

   private int multiplayer(GuiGraphicsExtractor var1, int var2) {
      boolean flag = this.extras.multiplayer;
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Multiplayer game"),
         L.t("Other players can join your world"),
         flag,
         false,
         () -> this.extras.multiplayer = !this.extras.multiplayer
      );
      var2 += this.sp;
      var2 = this.heading(var1, L.t("Settings"), var2);
      var2 += Math.round(this.sp * 0.5F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.label(var1, L.t("Player access"), var2, flag ? -1 : -3092012);
      var2 += Math.round(this.sp * 0.5F);
      var2 = this.segments(
         var1,
         var2,
         new String[]{L.t("Invited players"), L.t("Friends"), L.t("Friends of friends")},
         this.extras.access,
         !flag,
         var1x -> this.extras.access = var1x
      );
      var2 += Math.round(this.sp * 0.5F);
      String[] astring = new String[]{
         L.t("Only players you invite can join"),
         L.t("Anyone you've added as a friend in Minecraft can join"),
         L.t("Your friends and their friends can join")
      };
      var2 = this.desc(var1, astring[this.extras.access], var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.label(var1, L.t("Default player permissions"), var2, flag ? -1 : -3092012);
      var2 += Math.round(this.sp * 0.5F);
      var2 = this.segments(
         var1, var2, new String[]{L.t("Visitor"), L.t("Member"), L.t("Operator")}, this.extras.permission, !flag, var1x -> this.extras.permission = var1x
      );
      var2 += Math.round(this.sp * 0.5F);
      String[] astring1 = new String[]{
         L.t("Visitors can explore your world but can't build, mine, or attack."),
         L.t("Members can build and mine, and attack players and mobs. They can also interact with items and entities."),
         L.t("Operators can do everything members can, and also use commands.")
      };
      var2 = this.desc(var1, astring1[this.extras.permission], var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Visible to LAN players"),
         L.t("Players on your local network can join your world"),
         flag && this.extras.lan,
         !flag,
         () -> this.extras.lan = !this.extras.lan
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Friendly fire"),
         ZBedrockFiles.t("Lets players attack each other"),
         this.rule(GameRules.PVP),
         false,
         () -> this.flip(GameRules.PVP)
      );
      var2 += this.sp;
      var2 = this.label(var1, L.t("Player waypoints"), var2, -1);
      var2 += Math.round(this.lh * 0.45F);
      var2 = this.desc(var1, L.t("Choose which players appear as waypoints on the locator bar"), var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.4F);
      boolean flag1 = this.rule(GameRules.LOCATOR_BAR);
      var2 = this.segments(
         var1, var2, new String[]{L.t("@no|Off"), L.t("Everyone")}, flag1 ? 1 : 0, false, var1x -> this.set(GameRules.LOCATOR_BAR, var1x == 1)
      );
      var2 += Math.round(this.sp * 0.5F);
      var2 = this.desc(
         var1,
         flag1 ? L.t("Adds other players as waypoints on the locator bar") : L.t("The locator bar doesn't show other players"),
         var2,
         this.cx1 - this.cx0
      );
      return var2 + this.sp;
   }

   private int cheats(GuiGraphicsExtractor var1, int var2) {
      boolean flag = this.hardcore();
      if (flag) {
         var2 += this.sp;
         var2 = this.banner(var1, L.t("All cheats are disabled because you selected Hardcore mode."), var2);
         var2 += this.sp;
         this.sep(var1, var2);
         var2 += this.sepH;
      }

      boolean flag1 = !flag && this.ui.isAllowCommands();
      boolean flag2 = !flag1;
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Cheats"),
         L.t("Customize the game with cheat settings"),
         flag1,
         flag,
         () -> this.ui.setAllowCommands(!this.ui.isAllowCommands())
      );
      var2 += this.sp;
      var2 = this.heading(var1, L.t("Cheat Settings"), var2);
      var2 += this.sp;
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.label(var1, L.t("Daylight cycle"), var2, flag2 ? -3092012 : -1);
      var2 += Math.round(this.sp * 0.5F);
      boolean flag3 = this.rule(GameRules.ADVANCE_TIME);
      var2 = this.segments(
         var1, var2, new String[]{L.t("Normal"), L.t("Always day")}, flag3 ? 0 : 1, flag2, var1x -> this.set(GameRules.ADVANCE_TIME, var1x == 0)
      );
      var2 += Math.round(this.sp * 0.5F);
      var2 = this.desc(
         var1,
         flag3 ? L.t("In-game time passes normally, from day to night") : L.t("The sun stands still: it's always day"),
         var2,
         this.cx1 - this.cx0
      );
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Keep inventory"),
         ZBedrockFiles.t("You lose nothing from your inventory when you die"),
         this.rule(GameRules.KEEP_INVENTORY),
         flag2,
         () -> this.flip(GameRules.KEEP_INVENTORY)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Mob spawning"),
         L.t("Mobs spawn naturally"),
         this.rule(GameRules.SPAWN_MOBS),
         flag2,
         () -> this.flip(GameRules.SPAWN_MOBS)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Mob griefing"),
         L.t("Mobs can move and destroy blocks in your world"),
         this.rule(GameRules.MOB_GRIEFING),
         flag2,
         () -> this.flip(GameRules.MOB_GRIEFING)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Entities drop loot"),
         ZBedrockFiles.t("Paintings, boats and other non-mob entities drop their item when broken"),
         this.rule(GameRules.ENTITY_DROPS),
         flag2,
         () -> this.flip(GameRules.ENTITY_DROPS)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Weather cycle"),
         L.t("The chance of getting rain, snow and thunderstorms"),
         this.rule(GameRules.ADVANCE_WEATHER),
         flag2,
         () -> this.flip(GameRules.ADVANCE_WEATHER)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Command blocks"),
         L.t("Use commands to program these blocks"),
         this.rule(GameRules.COMMAND_BLOCKS_WORK),
         flag2,
         () -> this.flip(GameRules.COMMAND_BLOCKS_WORK)
      );
      var2 += this.sp;
      var2 = this.label(var1, L.t("Random tick speed"), var2, flag2 ? -3092012 : -1);
      var2 += Math.round(this.sp * 0.5F);
      int i = Math.round(this.H * 0.088F);
      int j = Math.round(this.W * 0.165F);
      int k = Math.round(this.W * 0.01F);
      this.field(var1, this.cx0, var2, this.cx1 - this.cx0 - j - k, i, this.tick, flag2, "3");
      this.button(var1, this.cx1 - j, var2, j, i, L.t("Reset"), flag2 ? 3 : 0, flag2 ? null : () -> {
         int l = GameRules.RANDOM_TICK_SPEED.defaultValue();
         this.set(GameRules.RANDOM_TICK_SPEED, l);
         this.tick.value = String.valueOf(l);
      });
      var2 += i + Math.round(this.sp * 0.5F);
      var2 = this.desc(
         var1,
         L.t("Affects the behavior of certain blocks, like how fast plants grow and decay (maximum 4096)"),
         var2,
         this.cx1 - this.cx0
      );
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      return this.moreRules(var1, var2);
   }

   // ---------- packs (Bedrock: Activo / Disponible) ----------

    private Object resRepo() { try { return minecraft.getClass().getMethod("getResourcePackRepository").invoke(minecraft); } catch (Throwable t) { return null; } }

   private static String title(Object pack) {
        try { Object c = pack.getClass().getMethod("getTitle").invoke(pack); return String.valueOf(c.getClass().getMethod("getString").invoke(c)); } catch (Throwable t) { return "?"; }
    }

   private static String descr(Object pack) {
        try { Object c = pack.getClass().getMethod("getDescription").invoke(pack); String s = String.valueOf(c.getClass().getMethod("getString").invoke(c)); int n = s.indexOf('\n'); return n >= 0 ? s.substring(0, n) : s; } catch (Throwable t) { return ""; }
    }

   private static String id(Object pack) { try { return (String) pack.getClass().getMethod("getId").invoke(pack); } catch (Throwable t) { return ""; } }

   private static boolean required(Object pack) { try { return (Boolean) pack.getClass().getMethod("isRequired").invoke(pack); } catch (Throwable t) { return false; } }

   private static boolean feature(Object pack) {
        try {
            Object src = pack.getClass().getMethod("getPackSource").invoke(pack);
            return src == Class.forName("net.minecraft.server.packs.repository.PackSource").getField("FEATURE").get(null);
        } catch (Throwable t) { return false; }
    }

   @SuppressWarnings("unchecked")
    private java.util.Collection<Object> packs(Object repo) {
        try { return (java.util.Collection<Object>) repo.getClass().getMethod("getAvailablePacks").invoke(repo); } catch (Throwable t) { return java.util.List.of(); }
    }

   @SuppressWarnings("unchecked")
    private java.util.Collection<String> selectedIds(Object repo) {
        try { return (java.util.Collection<String>) repo.getClass().getMethod("getSelectedIds").invoke(repo); } catch (Throwable t) { return java.util.List.of(); }
    }

   private int packTabs(GuiGraphicsExtractor g, int y) {
        int h = Math.round(H * 0.085f), x0 = rightX + Math.round(W * 0.012f), x1 = W - Math.round(W * 0.012f), mid = (x0 + x1) / 2;
        button(g, x0, y, mid - x0 - 2, h, L.t("Active"), packsActive ? 6 : 5, () -> { packsActive = true; scroll = 0; });
        button(g, mid + 2, y, x1 - mid - 2, h, L.t("Available"), packsActive ? 5 : 6, () -> { packsActive = false; scroll = 0; });
        return y + h + Math.round(sp * 0.6f);
    }

   private int packRow(GuiGraphicsExtractor var1, int var2, String var3, String var4, boolean var5, boolean var6, Runnable var7) {
      int i = this.rightX + Math.round(this.W * 0.012F);
      int j = this.W - Math.round(this.W * 0.012F);
      int k = Math.round(this.H * 0.078F);
      int l = Math.round(this.W * 0.044F);
      KxFx.fill(var1, i - 1, var2 - 1, j + 1, var2 + k + 1, -14803426);
      KxFx.fill(var1, i, var2, j - l - 2, var2 + k, -13553101);
      int i1 = Math.round(k * 0.74F);
      int j1 = i + Math.round(k * 0.13F);
      int k1 = var2 + (k - i1) / 2;
      KxFx.fill(var1, j1 - 1, k1 - 1, j1 + i1 + 1, k1 + i1 + 1, -14803426);
      if (!ZFriends.icon(var1, var6 ? "behaviour-packs-icon" : "resource-packs-icon", j1, k1, i1, i1)) {
         KxFx.fill(var1, j1, k1, j1 + i1, k1 + i1, -10855588);
      }

      float f = j1 + i1 + this.W * 0.012F;
      this.fit(var1, var3, f, var2 + k * 0.36F, j - l - f - this.W * 0.02F, this.ts, -1, false);
      if (!var4.isEmpty()) {
         this.fit(var1, var4, f, var2 + k * 0.7F, j - l - f - this.W * 0.02F, this.ts * 0.85F, -3092012, false);
      }

      int l1 = j - l;
      boolean flag = var7 != null && this.over(l1, var2, j, var2 + k);
      KxFx.fill(var1, l1, var2, j, var2 + k, flag ? -10855588 : -12039862);
      String s = var5 ? (var6 ? "remove-resource-pack" : "remove-resource-pack") : (var6 ? "add-behaviour-pack" : "add-resource-pack");
      int i2 = Math.round(k * 0.38F);
      if (!ZFriends.icon(var1, s, l1 + (l - i2) / 2, var2 + Math.round(k * 0.14F), i2, i2)) {
         this.text(var1, var5 ? "−" : "+", l1 + l / 2.0F, var2 + k * 0.32F, this.ts * 1.4F, -1, true);
      }

      this.fit(var1, var5 ? L.t("Deactivate") : L.t("Activate"), l1 + l / 2.0F, var2 + k * 0.78F, l - 4, this.ts * 0.7F, -1, true);
      if (var7 != null) {
         this.hit(l1, var2, j, var2 + k, var7);
      }

      return var2 + k + 2;
   }

   private int emptyNote(GuiGraphicsExtractor g, int y, String s) {
        y += sp;
        y = desc(g, s, y, cx1 - cx0);
        return y + sp;
    }

   private int resourcePacks(GuiGraphicsExtractor g, int y) {
        Object repo = resRepo();
        if (resSel == null) resSel = new java.util.LinkedHashSet<>(selectedIds(repo));
        y += Math.round(sp * 0.6f);
        y = packTabs(g, y);
        int n = 0;
        for (Object p : packs(repo)) {
            String pid = id(p);
            if (required(p) || pid.equals("vanilla")) continue;
            boolean act = resSel.contains(pid);
            if (act != packsActive) continue;
            n++;
            y = packRow(g, y, title(p), descr(p), act, false, () -> { if (act) resSel.remove(pid); else resSel.add(pid); });
        }
        if (n == 0) y = emptyNote(g, y, packsActive ? L.t("No active resource packs.") : L.t("No more resource packs. Put them in the resourcepacks folder."));
        y += sp;
        y = desc(g, L.t("Java resource packs apply to the whole game. They'll load when you press CREATE."), y, cx1 - cx0);
        return y + sp;
    }

   /** The world's data packs (behaviour packs) or its experiments, through the vanilla screen's own pack repository. */
    private Object dataRepo() {
        if (dataRepo != null) return dataRepo;
        try {
            Object cfg = ui.getSettings().dataConfiguration();
            for (Method m : cws.getClass().getDeclaredMethods())
                if (m.getName().equals("getDataPackSelectionSettings")) {
                    m.setAccessible(true);
                    Object pair = m.invoke(cws, cfg);
                    if (pair == null) return null;
                    dataRepo = pair.getClass().getMethod("getSecond").invoke(pair);
                    return dataRepo;
                }
        } catch (Throwable t) { System.out.println("[Orevista/Create] data packs " + t); }
        return null;
    }

   private void applyData(Object repo, java.util.Collection<String> ids) {
        try {
            repo.getClass().getMethod("setSelected", java.util.Collection.class).invoke(repo, ids);
            readyVanilla();
            for (Method m : cws.getClass().getDeclaredMethods())
                if (m.getName().equals("tryApplyNewDataPacks") && m.getParameterCount() == 3) {
                    m.setAccessible(true);
                    java.util.function.Consumer<Object> noop = c -> {};
                    m.invoke(cws, repo, true, noop);
                    break;
                }
            dataRepo = null;   // fresh view after applying
            minecraft.gui.setScreen(this);
        } catch (Throwable t) { System.out.println("[Orevista/Create] apply packs " + (t.getCause() != null ? t.getCause() : t)); say(L.t("Couldn't apply the packs")); }
    }

   private int dataPacks(GuiGraphicsExtractor g, int y, boolean experiments) {
        Object repo = dataRepo();
        if (experiments) {
            y += Math.round(sp * 0.6f);
            y = banner(g, L.t("Experiments are potential new features. Be careful, as things might break."), y);
            y += sp;
            y = heading(g, L.t("Game"), y);
            y += Math.round(lh * 0.2f);
            y = desc(g, L.t("Change how your world works"), y, cx1 - cx0);
            y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        } else {
            y += Math.round(sp * 0.6f);
            y = packTabs(g, y);
        }
        if (repo == null) return emptyNote(g, y, L.t("Couldn't read this world's packs."));
        java.util.List<String> sel = new java.util.ArrayList<>(selectedIds(repo));
        int n = 0;
        for (Object p : packs(repo)) {
            String pid = id(p);
            if (required(p) || pid.equals("vanilla") || feature(p) != experiments) continue;
            boolean act = sel.contains(pid);
            Runnable flip = () -> {
                java.util.List<String> ids = new java.util.ArrayList<>(sel);
                if (act) ids.remove(pid); else ids.add(pid);
                applyData(repo, ids);
            };
            if (experiments) { y = toggleRow(g, y, title(p), descr(p), act, false, flip); n++; continue; }
            if (act != packsActive) continue;
            n++;
            y = packRow(g, y, title(p), descr(p), act, true, flip);
        }
        if (n == 0) y = emptyNote(g, y, experiments ? L.t("There are no experiments in this version.") : packsActive ? L.t("No active behavior packs.") : L.t("No more behavior packs (data packs)."));
        return y + sp;
    }

   /** Resource packs chosen here are loaded when the world is created. */
    private void applyResourcePacks() {
        if (resSel == null) return;
        try {
            Object repo = resRepo();
            java.util.List<String> now = new java.util.ArrayList<>(selectedIds(repo));
            java.util.List<String> want = new java.util.ArrayList<>();
            for (String s : now) if (resSel.contains(s) || !s.isEmpty() && isRequiredId(repo, s)) want.add(s);
            for (String s : resSel) if (!want.contains(s)) want.add(s);
            if (want.equals(now)) return;
            repo.getClass().getMethod("setSelected", java.util.Collection.class).invoke(repo, want);
            Object opts = minecraft.getClass().getField("options").get(minecraft);
            opts.getClass().getMethod("updateResourcePacks", repo.getClass()).invoke(opts, repo);
        } catch (Throwable t) { System.out.println("[Orevista/Create] resource packs " + t); }
    }

   private boolean isRequiredId(Object repo, String id) {
        try { Object p = repo.getClass().getMethod("getPack", String.class).invoke(repo, id); return p != null && required(p) || "vanilla".equals(id); } catch (Throwable t) { return false; }
    }

   private java.util.Set<Object> handledRules() {
        if (handledRules == null) {
            handledRules = new java.util.HashSet<>(java.util.Arrays.asList(GameRules.ADVANCE_TIME, GameRules.ADVANCE_WEATHER, GameRules.BLOCK_DROPS, GameRules.COMMAND_BLOCKS_WORK, GameRules.ENTITY_DROPS, GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, GameRules.IMMEDIATE_RESPAWN, GameRules.KEEP_INVENTORY, GameRules.LOCATOR_BAR, GameRules.MOB_DROPS, GameRules.MOB_GRIEFING, GameRules.NATURAL_HEALTH_REGENERATION, GameRules.PLAYERS_SLEEPING_PERCENTAGE, GameRules.PVP, GameRules.RANDOM_TICK_SPEED, GameRules.RESPAWN_RADIUS, GameRules.SPAWN_MOBS, GameRules.TNT_EXPLODES));
            handledRules.remove(null);
        }
        return handledRules;
    }

   private static String trKey(String key) {
        try {
            Object c = net.minecraft.network.chat.Component.translatable(key);
            return String.valueOf(c.getClass().getMethod("getString").invoke(c));
        } catch (Throwable t) { return key; }
    }

   @SuppressWarnings({"unchecked", "rawtypes"})
    private int moreRules(GuiGraphicsExtractor g, int y) {
        List<Object> rest = new java.util.ArrayList<>();
        try {
            Object stream = rules().getClass().getMethod("availableRules").invoke(rules());
            ((java.util.stream.Stream<Object>) stream).forEach(r -> { if (!handledRules().contains(r)) rest.add(r); });
        } catch (Throwable t) { return y + sp; }
        if (rest.isEmpty()) return y + sp;
        y += sp;
        y = heading(g, L.t("More Game Rules"), y);
        y += Math.round(sp * 0.6f); sep(g, y); y += sepH;
        rest.sort((a, b) -> name(a).compareToIgnoreCase(name(b)));
        for (Object r : rest) {
            try {
                Class<?> vc = (Class<?>) r.getClass().getMethod("valueClass").invoke(r);
                String label = name(r);
                Object v = rules().get((GameRule) r);
                if (vc == Boolean.class) {
                    boolean b = Boolean.TRUE.equals(v);
                    y = toggleRow(g, y, label, ruleId(r), b, false, () -> set((GameRule) r, !b));
                } else if (vc == Integer.class) {
                    Field f = ruleFields.computeIfAbsent(r, k -> new Field(String.valueOf(v), 9, true, val -> {
                        try { set((GameRule) r, Integer.parseInt(val.trim())); } catch (NumberFormatException ignored) {}
                    }));
                    if (focused != f) f.value = String.valueOf(v);
                    y += sp;
                    y = label(g, label, y, 0xFFFFFFFF);
                    y += Math.round(sp * 0.4f);
                    int fh = Math.round(H * 0.075f);
                    field(g, cx0, y, cx1 - cx0, fh, f, false, "0");
                    y += fh + Math.round(sp * 0.4f);
                    y = desc(g, ruleId(r), y, cx1 - cx0);
                    y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
                }
            } catch (Throwable ignored) {}
        }
        return y + sp;
    }

   private static String ruleId(Object r) {
        try { return String.valueOf(r.getClass().getMethod("id").invoke(r)); } catch (Throwable t) { return ""; }
    }

   private static String name(Object r) {
        try { return trKey(String.valueOf(r.getClass().getMethod("getDescriptionId").invoke(r))); } catch (Throwable t) { return ruleId(r); }
    }
}
