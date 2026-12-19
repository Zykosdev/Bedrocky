package dev.bedrockui.menu;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

public class ZPause extends Screen {
   private final PauseScreen vanilla;
   private final LogoRenderer logo = new LogoRenderer(false);
   private int panelW;
   private int colX;
   private int colW;
   private int logoY;
   private float logoScale;
   private float logoTop;
   private int nameX;
   private int nameY;
   private boolean vanillaReady;
   private long closeStart;
   boolean fadedIn;
   private boolean worldShot;
   private int shotHide;
   private boolean spinning;
   private double spinLastX;
   private float spin;
   private final List<ZTile> iconTiles = new ArrayList<>();
   private int tagX0;
   private int tagX1;
   private int tagY;
   private int tagH;
   private int socialX;
   private int socialW;
   private final ZSkin.Look look = new ZSkin.Look();
   private AbstractWidget skinW;
   private int dollX0;
   private int dollY0;
   private int dollX1;
   private int dollY1;
   private int dollScale;
   boolean preview;
   private boolean dollFailed;
   private static Method STATE_M;
   private static Method DRAW_M;
   private static boolean drawLooked;
   private static boolean headFailed;
   private static Object[] SLOTS;
   private static Method GET_SLOT;
   private static Method SET_SLOT;
   private static Object EMPTY;
   private static Object CUSTOM_ACC;
   private static final String[] TURN = new String[]{"yBodyRot", "yBodyRotO", "yHeadRot", "yHeadRotO", "yRot", "yRotO", "xRot", "xRotO"};
   private static Method ANS_BEGIN;
   private static Method ANS_END;
   private static Field ANS_TURN;
   private static boolean ansLooked;
   private static Method ENTITY_M;
   private static boolean entityLooked;
   static final String[] AB = new String[]{
      "................",
      ".aaaaaaaaaaaaaa.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".abcbbbcbbccbba.",
      ".acbcbcbcbcbcba.",
      ".acccbbcbbccbba.",
      ".acbcbcbcbcbcba.",
      ".acbcbbccbccbba.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".aaaaaaaaaaaaaa.",
      "................"
   };
   static final int[] AB_P = new int[]{-14803426, -1739236, -1};
   static final String[] HELP = new String[]{
      "................",
      "................",
      ".....aaaaaa.....",
      "....abbbbbba....",
      "...abbaaaabba...",
      "...abba..abba...",
      "....aa..abba....",
      ".......abba.....",
      "......abba......",
      "......abba......",
      "......aaaa......",
      "................",
      "......abba......",
      "......abba......",
      "......aaaa......",
      "................"
   };
   static final int[] HELP_P = new int[]{-13948117, -9539984};
   private static final String VN_SCREEN = "dev.sealiee.villagernews.client.gui.VnSettingsScreen";

   public ZPause(PauseScreen vanilla) {
        super(Component.literal(L.t("Game is paused")));
        this.vanilla = vanilla;
    }

   @Override public boolean isPauseScreen() { return true; }

   private void initVanilla() { Compat.quietBedrockUi(); ZGuard.quiet(this::initVanilla0); }

   private void initVanilla0() {
        try {
            for (Method m : Screen.class.getMethods()) {
                if (m.getName().equals("init") && m.getParameterCount() == 2 && m.getParameterTypes()[0] == int.class) {
                    m.invoke(vanilla, width, height);
                    vanillaReady = true;
                    return;
                }
            }
            for (Method m : Screen.class.getMethods()) {
                if (!m.getName().equals("init") || m.getParameterCount() != 3) continue;
                Class<?>[] p = m.getParameterTypes();
                if (!p[0].isInstance(minecraft)) continue;
                m.invoke(vanilla, minecraft, width, height);
                vanillaReady = true;
                return;
            }
        } catch (Throwable t) { System.out.println("[Orevista] pause: vanilla init failed " + t); }
    }

   private Object findVanilla(String... keys) {
        if (!vanillaReady) return null;
        try {
            for (Object o : new ArrayList<>(vanilla.children())) {
                Object msg = o.getClass().getMethod("getMessage").invoke(o);
                Object contents = msg.getClass().getMethod("getContents").invoke(msg);
                String s = String.valueOf(contents).toLowerCase();
                for (String k : keys) if (s.contains(k)) return o;
            }
        } catch (Throwable ignored) {}
        return null;
    }

   private void press(String... keys) {
        Object w = findVanilla(keys);
        if (w == null) { System.out.println("[Orevista] pause: vanilla button not found " + String.join("/", keys)); return; }
        try {
            for (Method m : w.getClass().getMethods()) {
                if (!m.getName().equals("onPress") || m.getParameterCount() != 1) continue;
                m.invoke(w, new Object[]{null});
                return;
            }
        } catch (Throwable t) { System.out.println("[Orevista] pause: press failed " + t); }
    }

   private void openHub() {
        try {
            Class<?> c = Class.forName("com.ans.perfutil.AnsHubScreen");
            Object s = c.getConstructor(Screen.class, String.class).newInstance(this, "general");
            minecraft.gui.setScreen((Screen) s);
        } catch (Throwable t) { System.out.println("[Orevista] pause: hub failed " + t); }
    }

   /** "Explore add-ons!": the store, like Bedrock (the main menu's Marketplace: Hotwire's store with Bedrock's look); without it, the mods. */
    private void openStore() {
        if (ZTitle.openHotwire()) return;
        if (Compat.ansHub()) openHub(); else openMods();
    }

   private void openMods() {
        ZMods.open(this);   // Orevista's own mod manager
    }

   private static Object field(Object o, String n) throws Exception {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass()) {
            try { java.lang.reflect.Field f = k.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(n);
    }

   private static Object newScreen(String cls, Object... args) throws Exception {
        Class<?> c = Class.forName(cls);
        for (java.lang.reflect.Constructor<?> k : c.getConstructors()) {
            if (k.getParameterCount() != args.length) continue;
            Class<?>[] p = k.getParameterTypes(); boolean ok = true;
            for (int i = 0; i < p.length; i++) if (args[i] != null && !p[i].isInstance(args[i])) { ok = false; break; }
            if (ok) return k.newInstance(args);
        }
        throw new NoSuchMethodException(cls);
    }

   private void screenshot() {
        if (!ZPrefs.shotFx) { minecraft.gui.setScreen(new ZShots(this, ZShots.GALLERY)); return; }
        shotHide = 2;
    }

   private boolean hiddenForShot() {
      if (this.shotHide <= 0) {
         return false;
      } else {
         if (--this.shotHide == 0) {
            this.minecraft.execute(() -> {
               if (!ZShotFx.take()) {
                  this.minecraft.gui.setScreen(new ZShots(this, 0));
               }
            });
         }

         return true;
      }
   }

   /** True while the menu fades out before the game continues. */
    boolean closing() { return closeStart != 0; }

   float closeAlpha() {
        if (closeStart == 0) return 1f;
        float p = Math.min(1f, (System.currentTimeMillis() - closeStart) / (float) ZAnim.FADE_OUT_MS);
        return p >= 1f ? 0f : (float) Math.cos(p * Math.PI / 2);   // soft start, soft end
    }

   @Override public void onClose() { resume(); }

   @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent e, boolean dbl) {
        if (closing()) return true;
        // right button held on the player: it turns with the mouse, like on the main menu
        if (ZPrefs.titleSpin && ZInventory.rightButton(e) && e.x() >= dollX0 && e.x() < dollX1 && e.y() >= dollY0 && e.y() < dollY1) {
            spinning = true; spinLastX = e.x();
            return true;
        }
        return super.mouseClicked(e, dbl);
    }

   @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent e) {
        if (spinning && ZInventory.rightButton(e)) { spinning = false; return true; }
        return super.mouseReleased(e);
    }

   private void resume() {
        // Bedrock: the menu fades out first, then the game continues
        if (ZPrefs.pauseFade && closeStart == 0) { closeStart = System.currentTimeMillis(); return; }
        if (closeStart != 0 && closeAlpha() > 0f) return;
        resumeNow();
    }

   private void resumeNow() {
        closeStart = 0;
        try { minecraft.gui.setScreen(null); } catch (Throwable t) { press("returntogame"); }
        try { Object mh = field(minecraft, "mouseHandler"); mh.getClass().getMethod("grabMouse").invoke(mh); } catch (Throwable ignored) {}
    }

   private void options() {
        try { minecraft.gui.setScreen((Screen) newScreen("net.minecraft.client.gui.screens.options.OptionsScreen", this, field(minecraft, "options"))); }
        catch (Throwable t) { System.out.println("[Orevista] pause: options " + t); press("menu.options"); }
    }

   private void advancements() {
        // Bedrock: LOGROS, your real Minecraft achievements (Xbox Live). Not signed in: Java's advancements
        if (XboxLive.state == XboxLive.State.READY && XboxLive.myXuid != null && !XboxLive.myXuid.isEmpty()) {
            try { minecraft.gui.setScreen(new ZAchievements(this, XboxLive.myXuid, ZStats.total == null ? 0 : ZStats.total[0])); return; }
            catch (Throwable t) { System.out.println("[Orevista] pause: achievements " + t); }
        }
        try {
            Object player = minecraft.player;
            Object conn = player.getClass().getField("connection").get(player);
            Object adv = conn.getClass().getMethod("getAdvancements").invoke(conn);
            minecraft.gui.setScreen((Screen) newScreen("net.minecraft.client.gui.screens.advancements.AdvancementsScreen", adv, this));
        } catch (Throwable t) { System.out.println("[Orevista] pause: advancements " + t); press("advancements"); }
    }

   private void stats() {
        try {
            Object player = minecraft.player;
            Object st = player.getClass().getMethod("getStats").invoke(player);
            minecraft.gui.setScreen((Screen) newScreen("net.minecraft.client.gui.screens.achievement.StatsScreen", this, st));
        } catch (Throwable t) { System.out.println("[Orevista] pause: stats " + t); press("stats"); }
    }

   @Override
    protected void init() {
        // the world's picture is taken once, when the pause menu opens; coming back to it (from Social, Settings...)
        // must not take it again: the screenshot made the buttons vanish for a moment
        if (!worldShot && !preview) { worldShot = true; WorldPreview.capture(); }
        initVanilla();
        iconTiles.clear();
        int W = width, H = height;
        // measured on Bedrock's own pause menu (and pause_screen.json), in Bedrock UI units: the screen is 270 tall
        float u = H / 270f;
        panelW = Math.round(W * 0.557f);
        colW = Math.round(167.5f * u);
        colX = Math.round(W * 0.2927f - colW / 2f);
        int cx = colX + colW / 2;
        int btnH = Math.round(28 * u), pitch = Math.round(31 * u);   // pause_button_template: 28 tall, 3 units apart
        int y = Math.round(76.8f * u);
        // the logo exactly as wide as the buttons, 41 units down (Bedrock's title picture, 28.8 tall at this width)
        logoScale = colW / 256f;
        logoTop = 41.2f * u;
        // Bedrock: exactly these four buttons and three icons
        boolean hub = Compat.ansHub();
        String[] labels = { L.t("Resume Game"), L.t("Settings"), L.t("Browse Add-ons!"), L.t("Save & Quit") };
        Runnable[] acts = { this::resume, this::options, this::openStore, this::quit };
        for (int i = 0; i < labels.length; i++)
            addRenderableWidget(new ZTile(colX, y + i * pitch, colW, btnH, labels[i], ZTile.Style.GRAY, acts[i]));
        int mainRows = labels.length;
        // Bedrock: exactly three small buttons, Achievements / How to Play / Take Screenshot, with Bedrock's own icons
        // (Mods is in "Explore add-ons!", like Bedrock's add-ons)
        java.util.List<String[]> icL = new java.util.ArrayList<>(java.util.List.of(PixelIcons.BOOK, HELP, PixelIcons.CAMERA));
        java.util.List<int[]> paL = new java.util.ArrayList<>(java.util.List.of(PixelIcons.BOOK_P, HELP_P, PixelIcons.CAMERA_P));
        java.util.List<String> tiL = new java.util.ArrayList<>(java.util.List.of(L.t("Achievements"), L.t("How to Play"), L.t("Take Screenshot")));
        java.util.List<Runnable> acL = new java.util.ArrayList<>(java.util.List.of(this::advancements, this::help, this::screenshot));
        String[] brIcons = { "achievements_pause_menu_icon", "how_to_play_button_default", "camera-yo" };
        float[][] brSize = { { 26, 14 }, { 14, 14 }, { 24, 12 } };
        String[][] icons = icL.toArray(new String[0][]);
        int[][] pals = paL.toArray(new int[0][]);
        String[] tips = tiL.toArray(new String[0]);
        Runnable[] iacts = acL.toArray(new Runnable[0]);
        // 22.5-unit squares, 31.4 units apart, centred under the buttons, 4.6 units below the last one
        int sz = Math.round(22.5f * u);
        int iy = y + (mainRows - 1) * pitch + btnH + Math.round(4.6f * u);
        int n = icons.length;
        float ip = 31.4f * u;
        float ix = cx - ((n - 1) * ip + sz) / 2f;
        for (int i = 0; i < n; i++) {
            ZTile t = new ZTile(Math.round(ix + i * ip), iy, sz, sz, tips[i], ZTile.Style.GRAY, iacts[i]);
            t.icon = icons[i]; t.palette = pals[i]; t.tooltip = tips[i];
            if (i < brIcons.length) { t.brIcon = brIcons[i]; t.brW = brSize[i][0]; t.brH = brSize[i][1]; }
            iconTiles.add(t);
            addRenderableWidget(t);
        }
        // top right: Social (78 x 24, 5 units in) and, 16 units to its left, the black "Game is paused" tag
        // (paused_text_panel: 24 tall, as wide as its text + 16)
        tagY = Math.round(5 * u); tagH = Math.round(24 * u);
        socialW = Math.round(78 * u); socialX = W - Math.round(5 * u) - socialW;
        float tagTw = font.width(L.t("Game is paused")) * ZText.crisp(u);
        tagX1 = socialX - Math.round(16 * u); tagX0 = Math.round(tagX1 - tagTw - 16 * u);
        if (XboxLive.enabled()) addRenderableWidget(new ZTile(socialX, tagY, socialW, tagH, "", ZTile.Style.GRAY, ZFriends::open));   // no Social in the public build
        // right column (50% - 75 wide): the player 125 units tall, the name above, "Dressing Room" fitted to its text below
        int pcx = Math.round(W - (W / 2f - 75 * u) / 2f);
        int vH = Math.round(25 * u);
        int vW = Math.round(font.width(L.t("Dressing Room")) * ZText.crisp(Math.max(1f, H / 300f)) + 9 * u);
        int vY = Math.round(204.4f * u);
        int py = Math.round(H * 0.268f), ph = Math.round(H * 0.478f), pw = Math.round(ph / 2.1f);
        nameX = pcx; nameY = Math.round(57.5f * u);
        // Bedrock's size (measured): the player fills from just under the name to just above "Dressing Room"; the box is a bit
        // taller than that so the head and feet are never cut, with the same middle
        int padY = Math.round(ph * 0.08f), padX = Math.round(pw * 0.9f);   // wide: a block in the hand or a turned head is not cut
        dollX0 = pcx - pw / 2 - padX; dollY0 = py - padY; dollX1 = pcx + pw / 2 + padX; dollY1 = py + ph + padY;
        dollScale = Math.round(ph * 0.51f * 0.96f);   // Bedrock's player is 125 units tall
        int down = Math.round(3.4f * u);                // and its middle a little lower
        dollY0 += down; dollY1 += down;
        // Bedrock's pause menu shows just your skin (no armor, items or cape) with the head following the cursor: the
        // same skin model as the title screen. The real in-game player is only the fallback (other mods, like Actions &
        // Beyond, change that one and its head)
        skinW = null;
        if (!preview) {
            try {
                net.minecraft.client.gui.components.AbstractWidget skin = ZSkin.create(minecraft, pw, ph);
                if (skin != null) {
                    skin.setX(pcx - pw / 2); skin.setY(py);
                    if (ZPrefs.playerLean) ZSkin.setRotation(skin, -5f, -ZSkin.LEAN);   // Bedrock's resting pose
                    skinW = addRenderableWidget(skin);
                }
            } catch (Throwable t) { System.out.println("[Orevista] pause: skin failed " + t); }
        }
        addRenderableWidget(new ZTile(pcx - vW / 2, vY, vW, vH, L.t("Dressing Room"), ZTile.Style.GRAY, () -> minecraft.gui.setScreen(ZWardrobe.open(this))));
    }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (this.shotHide <= 0) {
         boolean flag = false;

         try {
            flag = this.minecraft.gui.screen() != this;
         } catch (Throwable throwable1) {
         }

         if (flag) {
            int j1 = Math.max(40, this.height / 8);
            var1.fill(-j1, -j1, this.width + j1, this.height + j1, -2013265920);
         } else {
            int i = Math.max(40, this.height / 8);
            var1.fill(-i, -i, this.panelW, this.height + i, -2013265920);
            var1.fill(this.panelW, -i, this.width + i, this.height + i, 570425344);
            Method method = entityMethod();
            if (this.skinW != null) {
               if (this.spinning) {
                  ZSkin.setRotation(this.skinW, ZSkin.rotationX(this.skinW), ZSkin.rotationY(this.skinW) + (float)(var2 - this.spinLastX) * 2.5F);
                  this.spinLastX = var2;
               }

               if (ZPrefs.titleHeadFollow) {
                  float f = this.skinW.getX() + this.skinW.getWidth() / 2.0F;
                  float f1 = this.skinW.getY() + this.skinW.getHeight() * 0.15F;
                  float f2 = ZSkin.wrap(ZSkin.rotationY(this.skinW));
                  float f3 = (float)Math.cos(Math.toRadians(f2));
                  float[] afloat = this.look.follow(f, f1, var2, var3, this.height, 0.0F);
                  ZSkin.headLook(this.skinW, Math.max(-45.0F, Math.min(45.0F, afloat[0] * f3 + f2 * 0.6F * Math.max(0.0F, f3))), afloat[1]);
               } else {
                  ZSkin.headLook(this.skinW, 0.0F, 0.0F);
               }
            } else if (method != null && this.minecraft.player != null && !this.dollFailed) {
               try {
                  float f5 = TogHover.pausePop(this);
                  int k1 = Math.max(1, Math.round(this.dollScale * f5));
                  float f6 = (this.dollX0 + this.dollX1) / 2.0F;
                  float f7 = TogHover.dollCy(this, f5);
                  float f8 = (this.dollX1 - this.dollX0) / 2.0F;
                  float f4 = (this.dollY1 - this.dollY0) / 2.0F;
                  int j = f5 >= 0.999F ? this.dollX0 : Math.round(f6 - f8);
                  int k = f5 >= 0.999F ? this.dollY0 : Math.round(f7 - f4);
                  int l = f5 >= 0.999F ? this.dollX1 : Math.round(f6 + f8);
                  int i1 = f5 >= 0.999F ? this.dollY1 : Math.round(f7 + f4);
                  if (!this.headOnly(var1, j, k, l, i1, k1, var2, var3, this.minecraft.player)) {
                     method.invoke(null, var1, j, k, l, i1, k1, 0.0625F, (float)var2, (float)var3, this.minecraft.player);
                  }
               } catch (Throwable throwable) {
                  this.dollFailed = true;
                  System.out.println("[Orevista] pause: player render failed " + throwable);
               }
            }
         }
      }
   }

   /** Where the player stands (x, y, w, h) and how wide the darkened left part is, for the settings' preview. */
    int[] previewBox() { return new int[] { dollX0, dollY0, dollX1 - dollX0, dollY1 - dollY0 }; }

   int shadeWidth() { return panelW; }

   /**
     * Java's "follows the mouse" turns the body and tilts the whole player; Bedrock only turns the head. Done the way
     * Java does it underneath: take the player's render state, set the body straight and only the head's yaw and pitch
     * towards the cursor, then draw it with the GUI's own entity call (no tilt of the model).
     */
    private boolean headOnly(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int scale, int mx, int my, Object e) {
        if (headFailed) return false;
        try {
            if (!drawLooked) {
                drawLooked = true;
                for (java.lang.reflect.Method mm : Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen").getDeclaredMethods())
                    if (mm.getName().equals("extractRenderState") && mm.getParameterCount() == 1 && java.lang.reflect.Modifier.isStatic(mm.getModifiers())) { mm.setAccessible(true); STATE_M = mm; }
                // the GUI's entity call, found by what it takes (an entity render state), whatever its name and order
                Class<?> ers = Class.forName("net.minecraft.client.renderer.entity.state.EntityRenderState");
                StringBuilder seen = new StringBuilder();
                for (java.lang.reflect.Method mm : GuiGraphicsExtractor.class.getMethods()) {
                    Class<?>[] p = mm.getParameterTypes();
                    boolean has = false;
                    for (Class<?> c : p) if (c.isAssignableFrom(ers) || ers.isAssignableFrom(c)) has = true;
                    if (!has) continue;
                    seen.append(mm.getName()).append(java.util.Arrays.toString(p)).append("; ");
                    if (DRAW_M == null || p.length > DRAW_M.getParameterCount()) DRAW_M = mm;
                }
                if (STATE_M == null || DRAW_M == null) System.out.println("[Orevista] pause: head-only drawing not found (" + STATE_M + ") among " + seen);
                else System.out.println("[Orevista] pause: head-only player with " + DRAW_M.getName() + java.util.Arrays.toString(DRAW_M.getParameterTypes()));
            }
            if (STATE_M == null || DRAW_M == null) { headFailed = true; return false; }
            float cx = (x0 + x1) / 2f, cy = (y0 + y1) / 2f;
            float[] hl = look.follow(cx, cy, mx, my, height, 0f);
            if (spinning) { spin += (float) (mx - spinLastX) * 2.5f; spinLastX = mx; }
            float lean = ZPrefs.playerLean ? ZSkin.LEAN : 0f;   // Bedrock's resting pose: turned a little to the left
            float bodyRot = 180f + lean - spin;                // body facing you (turned a little with the lean, and by hand)
            // a natural neck (at most ~40 degrees from the body): facing you it turns towards the cursor and a bit back
            // towards you from the lean; turned away it still follows the cursor's side, never all the way round
            float b = ZSkin.wrap(lean - spin), c = (float) Math.cos(Math.toRadians(b));
            // smoothed and kept inside the neck's limits (ZSkin.Look)
            float lim = ZSkin.Look.MAX_YAW;
            float headYaw = Math.max(-lim, Math.min(lim, hl[0] * c - b * 0.6f * Math.max(0f, c))), headPitch = hl[1];
            // The pose goes on the player itself while its picture is taken (as Java's own inventory doll does), so models
            // that read the player rather than the picture (Actions & Beyond's) turn the same way as the armor on top
            // (Actions & Beyond's own "paper doll" mode is not used: it keeps the head still)
            float[] was = turn(e, bodyRot, bodyRot + headYaw, headPitch);
            // Bedrock's pause menu shows just you: no armor, items, elytra or cape, whatever you wear. Taken off for this
            // picture only and put back straight after (nothing is sent to the server)
            Object[] worn = strip(e);
            Object st;
            try { st = STATE_M.invoke(null, e); }
            finally { wear(e, worn); if (was != null) unturn(e, was); }
            for (String f : new String[] { "headEquipment", "chestEquipment", "legsEquipment", "feetEquipment" }) setO(st, f, emptyStack());
            setZ(st, "showCape", false);
            setF(st, "bodyRot", bodyRot);
            setF(st, "yRot", headYaw);
            setF(st, "xRot", headPitch);     // and up / down
            Class<?> qc = Class.forName("org.joml.Quaternionf"), vc = Class.forName("org.joml.Vector3f");
            Object pose = qc.getConstructor().newInstance();
            qc.getMethod("rotateZ", float.class).invoke(pose, (float) Math.PI);
            Object cam = qc.getConstructor().newInstance();
            float bb = getF(st, "boundingBoxHeight", 1.8f);
            Object tr = vc.getConstructor(float.class, float.class, float.class).newInstance(0f, bb / 2f + 0.0625f, 0f);
            // arguments filled by type, in the order the call wants them
            Class<?>[] p = DRAW_M.getParameterTypes();
            Object[] a = new Object[p.length];
            int[] ints = { x0, y0, x1, y1 }; int ii = 0, qi = 0;
            // (types matched by what they accept: the game asks for Vector3fc / Quaternionfc, the read-only interfaces)
            for (int k = 0; k < p.length; k++) {
                if (p[k].isInstance(st)) a[k] = st;
                else if (p[k] == float.class) a[k] = (float) scale;
                else if (p[k] == int.class) a[k] = ii < 4 ? ints[ii++] : scale;
                else if (!p[k].isPrimitive() && p[k].isInstance(tr)) a[k] = tr;
                else if (!p[k].isPrimitive() && p[k].isInstance(pose)) a[k] = qi++ == 0 ? pose : cam;
                else a[k] = null;
            }
            // never hand the game an empty value: it would only fail later, while drawing the frame (a crash)
            for (int k = 0; k < p.length; k++)
                if (a[k] == null) { headFailed = true; System.out.println("[Orevista] pause: head-only player, unknown argument " + p[k]); return false; }
            if (ii < 4) { headFailed = true; System.out.println("[Orevista] pause: head-only player, no room for the box"); return false; }
            DRAW_M.invoke(g, a);
            return true;
        } catch (Throwable t) {
            headFailed = true;
            System.out.println("[Orevista] pause: head-only player " + (t.getCause() != null ? t.getCause() : t));
            return false;
        }
    }

   private static Object emptyStack() {
        try { if (EMPTY == null) EMPTY = Class.forName("net.minecraft.world.item.ItemStack").getField("EMPTY").get(null); } catch (Throwable ignored) {}
        return EMPTY;
    }

   /** Takes off everything the player wears or holds, and hides the cape; returns what to put back (null entries: nothing). */
    private static Object[] strip(Object e) {
        Object[] out = new Object[2];
        try {
            if (SLOTS == null) {
                Class<?> es = Class.forName("net.minecraft.world.entity.EquipmentSlot");
                SLOTS = es.getEnumConstants();
                Class<?> le = Class.forName("net.minecraft.world.entity.LivingEntity");
                GET_SLOT = le.getMethod("getItemBySlot", es);
                SET_SLOT = le.getMethod("setItemSlot", es, Class.forName("net.minecraft.world.item.ItemStack"));
            }
            Object empty = emptyStack();
            Object[] items = new Object[SLOTS.length];
            for (int i = 0; i < SLOTS.length; i++) {
                Object it = GET_SLOT.invoke(e, SLOTS[i]);
                if (it == null || it == empty || (Boolean) it.getClass().getMethod("isEmpty").invoke(it)) continue;
                items[i] = it;
                SET_SLOT.invoke(e, SLOTS[i], empty);
            }
            out[0] = items;
        } catch (Throwable t) { System.out.println("[Orevista] pause: strip " + t); }
        try {   // the cape: the "cape" bit of the player's skin options, off for the picture
            if (CUSTOM_ACC == null) {
                java.lang.reflect.Field f = Class.forName("net.minecraft.world.entity.Avatar").getDeclaredField("DATA_PLAYER_MODE_CUSTOMISATION");
                f.setAccessible(true); CUSTOM_ACC = f.get(null);
            }
            Object data = e.getClass().getMethod("getEntityData").invoke(e);
            Class<?> acc = Class.forName("net.minecraft.network.syncher.EntityDataAccessor");
            byte v = (Byte) data.getClass().getMethod("get", acc).invoke(data, CUSTOM_ACC);
            if ((v & 1) != 0) { data.getClass().getMethod("set", acc, Object.class).invoke(data, CUSTOM_ACC, (byte) (v & ~1)); out[1] = v; }
        } catch (Throwable ignored) {}
        return out;
    }

   /** Puts back what strip took off (the very same items). */
    private static void wear(Object e, Object[] worn) {
        if (worn == null) return;
        try {
            Object[] items = (Object[]) worn[0];
            if (items != null) for (int i = 0; i < items.length; i++) if (items[i] != null) SET_SLOT.invoke(e, SLOTS[i], items[i]);
        } catch (Throwable t) { System.out.println("[Orevista] pause: wear " + t); }
        try {
            if (worn[1] != null) {
                Object data = e.getClass().getMethod("getEntityData").invoke(e);
                Class<?> acc = Class.forName("net.minecraft.network.syncher.EntityDataAccessor");
                data.getClass().getMethod("set", acc, Object.class).invoke(data, CUSTOM_ACC, worn[1]);
            }
        } catch (Throwable ignored) {}
    }

   private static void setO(Object o, String n, Object v) {
        if (v == null) return;
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(n); f.setAccessible(true); f.set(o, v); return; } catch (Throwable ignored) {}
    }

   private static void setZ(Object o, String n, boolean v) {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(n); f.setAccessible(true); f.setBoolean(o, v); return; } catch (Throwable ignored) {}
    }

   /** Sets the player's body, head and look for one picture; returns what they were (null if it could not). */
    private static float[] turn(Object e, float body, float head, float pitch) {
        try {
            float[] old = new float[TURN.length];
            for (int i = 0; i < TURN.length; i++) old[i] = getF(e, TURN[i], Float.NaN);
            for (float f : old) if (Float.isNaN(f)) return null;
            float[] now = { body, body, head, head, head, head, pitch, pitch };
            for (int i = 0; i < TURN.length; i++) setF(e, TURN[i], now[i]);
            return old;
        } catch (Throwable t) { return null; }
    }

   private static void unturn(Object e, float[] old) {
        for (int i = 0; i < TURN.length; i++) setF(e, TURN[i], old[i]);
    }

   /** Actions & Beyond's UI mode on (true) / off: its player model is then the inventory "paper doll" one. */
    private static boolean ansUi(boolean on) {
        try {
            if (!ansLooked) {
                ansLooked = true;
                Class<?> u = Class.forName("com.ans.client.render.UiRender");
                ANS_BEGIN = u.getMethod("begin"); ANS_END = u.getMethod("end");
                try { ANS_TURN = u.getField("dollTurn"); } catch (Throwable ignored) {}
            }
            if (ANS_BEGIN == null) return false;
            if (on) { if (ANS_TURN != null) ANS_TURN.setFloat(null, 0f); ANS_BEGIN.invoke(null); }   // the body stays still (Bedrock)
            else ANS_END.invoke(null);
            return true;
        } catch (Throwable t) { return false; }
    }

   private static void setF(Object o, String n, float v) {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(n); f.setAccessible(true); f.setFloat(o, v); return; } catch (Throwable ignored) {}
    }

   private static float getF(Object o, String n, float def) {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(n); f.setAccessible(true); return f.getFloat(o); } catch (Throwable ignored) {}
        return def;
    }

   private static java.lang.reflect.Method entityMethod() {
        if (!entityLooked) {
            entityLooked = true;
            try {
                ENTITY_M = Class.forName("net.minecraft.client.gui.screens.inventory.InventoryScreen").getMethod(
                    "extractEntityInInventoryFollowsMouse", GuiGraphicsExtractor.class, int.class, int.class, int.class, int.class, int.class,
                    float.class, float.class, float.class, Class.forName("net.minecraft.world.entity.LivingEntity"));
            } catch (Throwable t) { System.out.println("[Orevista] pause: entity render unavailable " + t); }
        }
        return ENTITY_M;
    }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (this.closeStart != 0L && this.closeAlpha() <= 0.0F) {
         this.closeStart = -1L;
         this.minecraft.execute(this::resumeNow);
      }

      if (!this.hiddenForShot()) {
         try {
            ZQuitFrame.prepare();
         } catch (Throwable throwable5) {
         }

         int[] aint = null;
         float f = 1.0F;

         try {
            f = TogHover.pausePop(this);
         } catch (Throwable throwable4) {
         }

         if (this.skinW != null && f < 0.999F) {
            aint = new int[]{this.skinW.getX(), this.skinW.getY(), this.skinW.getWidth(), this.skinW.getHeight()};
            int i = Math.max(1, Math.round(aint[2] * f));
            int j = Math.max(1, Math.round(aint[3] * f));

            try {
               this.skinW.setWidth(i);
               this.skinW.setHeight(j);
               this.skinW.setX(aint[0] + (aint[2] - i) / 2);
               this.skinW.setY(aint[1] + (aint[3] - j));
            } catch (Throwable throwable3) {
            }
         }

         try {
            super.extractRenderState(var1, var2, var3, var4);
         } finally {
            if (aint != null) {
               try {
                  this.skinW.setWidth(aint[2]);
                  this.skinW.setHeight(aint[3]);
                  this.skinW.setX(aint[0]);
                  this.skinW.setY(aint[1]);
               } catch (Throwable throwable) {
               }
            }
         }

         try {
            ZTitle.drawLogoAt(var1, this.colX + this.colW / 2.0F, this.logoTop, this.colW, this.colW * 333.0F / 1937.0F);
         } catch (Throwable throwable2) {
         }

         var1.fill(this.tagX0, this.tagY, this.tagX1, this.tagY + this.tagH, -872415232);
         ZText.draw(
            var1,
            this.minecraft.font,
            L.t("Game is paused"),
            (this.tagX0 + this.tagX1) / 2.0F,
            this.tagY + this.tagH / 2.0F,
            ZText.crisp(this.height / 270.0F),
            -1,
            true,
            false
         );

         for (ZTile ztile : this.iconTiles) {
            if (ztile.hovered() && ztile.tooltip != null) {
               int k = this.minecraft.font.width(ztile.tooltip) + 12;
               byte b0 = 16;
               int l = Math.max(2, ztile.getX() + ztile.getWidth() / 2 - k / 2);
               int i1 = ztile.getY() + ztile.getHeight() + 4;
               var1.fill(l, i1, l + k, i1 + b0, -10867311);
               var1.fill(l + 1, i1 + 1, l + k - 1, i1 + b0 - 1, -15070674);
               var1.text(this.minecraft.font, Component.literal(ztile.tooltip), l + 6, i1 + 4, -1);
            }
         }

         String s = "";

         try {
            s = this.minecraft.player != null
               ? String.valueOf(this.minecraft.player.getClass().getMethod("getScoreboardName").invoke(this.minecraft.player))
               : "";
         } catch (Throwable throwable1) {
         }

         if (XboxLive.myGamertag != null && !XboxLive.myGamertag.isEmpty()) {
            s = XboxLive.myGamertag;
         }

         if (XboxLive.enabled()) {
            String s1 = L.t("Social (") + XboxLive.onlineCount() + ")";
            float f2 = Math.max(1.0F, this.height / 300.0F);
            float f3 = this.tagH * 0.45F;
            float f4 = this.minecraft.font.width(s1) * ZText.crisp(f2);
            float f5 = this.width * 0.008F;
            float f1 = this.socialX + (this.socialW - (f3 + f5 + f4)) / 2.0F;
            ZPlay.drawIcon(var1, ZPlay.IC_SOCIAL, ZPlay.IC_SOCIAL_P, f1, this.tagY + (this.tagH - f3) / 2.0F - this.tagH * 0.03F, f3);
            ZText.draw(var1, this.minecraft.font, s1, f1 + f3 + f5, this.tagY + this.tagH / 2.0F - this.tagH * 0.03F, f2, -11776948, false, false);
         }

         if (!s.isEmpty()) {
            int j1 = this.minecraft.font.width(s) + 8;
            var1.fill(this.nameX - j1 / 2, this.nameY - 2, this.nameX + j1 / 2, this.nameY + 10, -2013265920);
            var1.centeredText(this.minecraft.font, Component.literal(s), this.nameX, this.nameY, -1);
         }
      }
   }

   /** "?" — How to Play: Minecraft's help pages (asks before opening the browser). */
    private void help() {
        ZPrefs.confirmLink(this, "https://help.minecraft.net/");
    }

   private static boolean vnAvailable() {
        try { Class.forName(VN_SCREEN, false, ZPause.class.getClassLoader()); return true; }
        catch (Throwable t) {
            try { net.fabricmc.loader.api.FabricLoader fl = net.fabricmc.loader.api.FabricLoader.getInstance(); if (fl.isModLoaded("villagernews")) return true; } catch (Throwable ignored) {}
            System.out.println("[Orevista] pause: Villager News not found " + t); return false;
        }
    }

   private void openVillagerNews() {
        try {
            Object s = Class.forName(VN_SCREEN).getConstructor(Screen.class).newInstance(this);
            minecraft.gui.setScreen((Screen) s);
        } catch (Throwable t) { System.out.println("[Orevista] Villager News: " + t); }
    }

   /** "Save & Quit": vanilla button first, then the vanilla disconnect logic directly. */
    /** After the world is gone (Last World Panorama delays the disconnect to take its photo), make sure we land on the title. */
    private void titleLater() {
        final net.minecraft.client.Minecraft mc = minecraft;
        Thread th = new Thread(() -> {
            for (int i = 0; i < 400; i++) {   // every 50 ms (it used to wait up to half a second more on "Loading...")
                try { Thread.sleep(50); } catch (InterruptedException e) { return; }
                final boolean[] done = {false};
                ((java.util.concurrent.Executor) (Object) mc).execute(() -> {
                    try { java.lang.reflect.Field lf = mc.getClass().getField("level"); if (lf.get(mc) != null) return; } catch (Throwable ignored) {}
                    Object sc = mc.gui.screen();
                    String n = sc == null ? "" : sc.getClass().getName();
                    if (sc == null || n.contains("GenericMessage") || n.contains("Progress") || n.contains("Saving")) toTitle();
                    done[0] = true;
                });
                if (done[0]) return;
            }
        }, "ans-quit-title");
        th.setDaemon(true); th.start();
    }

   private void quit() {
        Compat.lwpUnlock();
        ZLastWorld.grabPanorama();   // the world all around you, for the menus' panorama (Bedrock)
        if (!vanillaReady) initVanilla();
        Object w = findVanilla("returntomenu", "disconnect", "save_and_quit", "saveandquit", "quit");
        if (w == null) w = findByText("salir", "quit", "desconectar", "disconnect");
        if (w != null) {
            try {
                for (Method m : w.getClass().getMethods()) {
                    if (!m.getName().equals("onPress") || m.getParameterCount() != 1) continue;
                    m.invoke(w, new Object[]{null});
                    return;
                }
            } catch (Throwable t) { System.out.println("[Orevista] pause: quit press failed " + t); }
        }
        // Minecraft.disconnectFromWorld first: Last World Panorama hooks it to photograph the world before leaving
        for (Method m : minecraft.getClass().getMethods()) {
            if (!m.getName().equals("disconnectFromWorld") || m.getParameterCount() != 1 || !m.getParameterTypes()[0].getName().endsWith("Component")) continue;
            try {
                m.invoke(minecraft, Component.translatable("menu.savingLevel"));
                System.out.println("[Orevista] pause: quit via Minecraft.disconnectFromWorld");
                titleLater();
                return;
            } catch (Throwable t) { System.out.println("[Orevista] pause: disconnectFromWorld failed " + t); }
        }
        // Vanilla PauseScreen disconnect method (name differs between versions)
        for (Class<?> k = vanilla.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                String n = m.getName().toLowerCase();
                if (!n.contains("disconnect")) continue;
                try {
                    m.setAccessible(true);
                    Object[] args = new Object[m.getParameterCount()];
                    Class<?>[] p = m.getParameterTypes();
                    boolean ok = true;
                    for (int i = 0; i < p.length; i++) {
                        if (p[i].isInstance(minecraft)) args[i] = minecraft;
                        else if (p[i].isAssignableFrom(Component.class) || p[i].getName().endsWith("Component")) args[i] = Component.translatable("menu.savingLevel");
                        else if (p[i] == boolean.class) args[i] = Boolean.FALSE;
                        else { ok = false; break; }
                    }
                    if (!ok) continue;
                    m.invoke(java.lang.reflect.Modifier.isStatic(m.getModifiers()) ? null : vanilla, args);
                    System.out.println("[Orevista] pause: quit via " + k.getSimpleName() + "." + m.getName());
                    toTitle();
                    return;
                } catch (Throwable t) { System.out.println("[Orevista] pause: " + m.getName() + " failed " + t); }
            }
        }
        // Last resort: Minecraft's own disconnect helpers
        for (Method m : minecraft.getClass().getMethods()) {
            String n = m.getName();
            if (!n.equals("disconnectFromWorld") && !n.equals("disconnectWithSavingScreen")) continue;
            try {
                Object[] args = new Object[m.getParameterCount()];
                Class<?>[] p = m.getParameterTypes();
                boolean ok = true;
                for (int i = 0; i < p.length; i++) {
                    if (p[i].getName().endsWith("Component")) args[i] = Component.translatable("menu.savingLevel");
                    else { ok = false; break; }
                }
                if (!ok) continue;
                m.invoke(minecraft, args);
                System.out.println("[Orevista] pause: quit via Minecraft." + n);
                toTitle();
                return;
            } catch (Throwable t) { System.out.println("[Orevista] pause: Minecraft." + n + " failed " + t); }
        }
        StringBuilder sb = new StringBuilder();
        for (Class<?> k = vanilla.getClass(); k != null && k != Object.class; k = k.getSuperclass())
            for (Method m : k.getDeclaredMethods()) sb.append(k.getSimpleName()).append('.').append(m.getName()).append(' ');
        System.out.println("[Orevista] pause: no way to quit found. Methods: " + sb);
    }

   private Object findByText(String... words) {
        if (!vanillaReady) return null;
        StringBuilder seen = new StringBuilder();
        try {
            for (Object o : new ArrayList<>(vanilla.children())) {
                Object msg = o.getClass().getMethod("getMessage").invoke(o);
                String s = String.valueOf(msg.getClass().getMethod("getString").invoke(msg)).toLowerCase();
                seen.append('[').append(s).append(']');
                for (String k : words) if (s.contains(k)) return o;
            }
        } catch (Throwable ignored) {}
        System.out.println("[Orevista] pause: vanilla buttons " + seen);
        return null;
    }

   /** Singleplayer world that is not open to LAN yet. */
    private boolean canOpenLan() {
        try {
            Object mc = minecraft;
            if (!(boolean) mc.getClass().getMethod("hasSingleplayerServer").invoke(mc)) return false;
            Object server = mc.getClass().getMethod("getSingleplayerServer").invoke(mc);
            if (server == null) return false;
            return true; // also when already open to LAN: the button then just (re)grants commands
        } catch (Throwable t) { return false; }
    }

   private void openLan() {
        String[] names = {
            "net.minecraft.client.gui.screens.ShareToLanScreen",
            "net.minecraft.client.gui.screens.multiplayer.ShareToLanScreen",
            "net.minecraft.client.gui.screens.worldselection.ShareToLanScreen",
            "net.minecraft.client.gui.screens.options.ShareToLanScreen",
            "net.minecraft.client.gui.screens.social.ShareToLanScreen"
        };
        for (String n : names) {
            try {
                minecraft.gui.setScreen((Screen) newScreen(n, this));
                return;
            } catch (ClassNotFoundException ignored) {
            } catch (Throwable t) { System.out.println("[Orevista] pause: LAN screen " + n + " " + t); }
        }
        // No LAN screen found: open the world to LAN directly, with cheats on (like ticking "Allow cheats")
        try {
            Object server = minecraft.getClass().getMethod("getSingleplayerServer").invoke(minecraft);
            Class<?> gameType = Class.forName("net.minecraft.world.level.GameType");
            Object mode = gameType.getField("SURVIVAL").get(null);
            try {
                Object gm = field(minecraft, "gameMode");
                for (Method m : gm.getClass().getMethods())
                    if (m.getParameterCount() == 0 && gameType.isAssignableFrom(m.getReturnType()) && m.getName().toLowerCase().contains("player")) { Object md = m.invoke(gm); if (md != null) mode = md; break; }
            } catch (Throwable ignored) {}
            int port = 25565;
            try { port = (int) Class.forName("net.minecraft.util.HttpUtil").getMethod("getAvailablePort").invoke(null); } catch (Throwable ignored) {}
            boolean ok = false;
            StringBuilder sigs = new StringBuilder();
            for (Method m : server.getClass().getMethods()) {
                if (!m.getName().equals("publishServer")) continue;
                sigs.append(java.util.Arrays.toString(m.getParameterTypes())).append(' ');
                Class<?>[] pt = m.getParameterTypes();
                Object[] args = new Object[pt.length];
                boolean usedPort = false, fits = true;
                for (int i = 0; i < pt.length; i++) {
                    if (pt[i].isAssignableFrom(gameType)) args[i] = mode;
                    else if (pt[i] == boolean.class || pt[i] == Boolean.class) args[i] = true;
                    else if (pt[i] == int.class && !usedPort) { args[i] = port; usedPort = true; }
                    else if (pt[i] == int.class) args[i] = 4;
                    else if (pt[i].isEnum()) args[i] = mostPermissive(pt[i]);
                    else { args[i] = permissionObject(pt[i]); if (args[i] == null) fits = false; }
                }
                if (!fits) continue;
                try {
                    Object r = m.invoke(server, args);
                    ok = !(r instanceof Boolean b) || b;
                    break;
                } catch (Throwable t) { System.out.println("[Orevista] pause: publishServer " + java.util.Arrays.toString(pt) + " " + t); }
            }
            if (!ok) System.out.println("[Orevista] pause: publishServer signatures " + sigs);
            ok |= grantCommands(server);
            String msg = ok ? L.t("Cheats enabled. You can now use commands, for example /gamemode creative")
                            : L.t("Couldn't open the world to LAN");
            Object player = minecraft.player;
            for (Method m : player.getClass().getMethods())
                if (m.getName().equals("displayClientMessage") && m.getParameterCount() == 2) {
                    m.invoke(player, Component.literal(msg), false); break;
                }
            System.out.println("[Orevista] pause: LAN published=" + ok + " port=" + port);
            minecraft.gui.setScreen(null);
        } catch (Throwable t) { System.out.println("[Orevista] pause: LAN publish failed " + t); }
    }

   /** After disconnecting, vanilla opens the title screen itself; we have to do it too or "Saving world" stays forever. */
    private void toTitle() {
        try {
            Screen title = (Screen) Class.forName("net.minecraft.client.gui.screens.TitleScreen").getConstructor().newInstance();
            minecraft.gui.setScreen(title);
        } catch (Throwable t) {
            System.out.println("[Orevista] pause: title screen " + t);
            try { minecraft.gui.setScreen(null); } catch (Throwable ignored) {}
        }
    }

   private static Object mostPermissive(Class<?> e) {
        Object[] cs = e.getEnumConstants();
        for (Object c : cs) {
            String n = ((Enum<?>) c).name();
            if (n.contains("OWNER") || n.contains("ADMIN") || n.contains("ALL") || n.contains("GAMEMASTER")) return c;
        }
        return cs[cs.length - 1];
    }

   /** A permission object (newer versions): try static fields named like owner/admin/all, then the "highest" one. */
    private static Object permissionObject(Class<?> c) {
        Object last = null;
        for (java.lang.reflect.Field f : c.getFields()) {
            if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) || !c.isAssignableFrom(f.getType())) continue;
            try {
                Object v = f.get(null);
                String n = f.getName();
                if (n.contains("OWNER") || n.contains("ADMIN") || n.contains("ALL") || n.contains("GAMEMASTER")) return v;
                last = v;
            } catch (Throwable ignored) {}
        }
        return last;
    }

   /** Turn commands on for everyone on the integrated server and resend the permission level to the players. */
    private static boolean grantCommands(Object server) {
        boolean any = false;
        StringBuilder log = new StringBuilder();
        try {
            Object pl = server.getClass().getMethod("getPlayerList").invoke(server);
            for (Method m : pl.getClass().getMethods()) {
                String n = m.getName().toLowerCase();
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == boolean.class
                        && n.startsWith("set") && (n.contains("command") || n.contains("cheat"))) {
                    try { m.invoke(pl, true); any = true; log.append(m.getName()).append(' '); } catch (Throwable ignored) {}
                }
            }
            java.util.List<?> players = (java.util.List<?>) pl.getClass().getMethod("getPlayers").invoke(pl);
            for (Object p : players) {
                // op the player too
                try {
                    Object profile = null;
                    for (String g : new String[] { "nameAndId", "getGameProfile" }) {
                        try { profile = p.getClass().getMethod(g).invoke(p); break; } catch (NoSuchMethodException ignored) {}
                    }
                    if (profile != null) for (Method m : pl.getClass().getMethods())
                        if (m.getName().equals("op") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(profile)) {
                            m.invoke(pl, profile); any = true; log.append("op "); break;
                        }
                } catch (Throwable t) { log.append("op-fail:").append(t).append(' '); }
                for (Method m : pl.getClass().getMethods())
                    if (m.getName().toLowerCase().contains("sendplayerpermission") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(p)) {
                        try { m.invoke(pl, p); log.append(m.getName()).append(' '); } catch (Throwable ignored) {}
                    }
            }
        } catch (Throwable t) { log.append("fail ").append(t); }
        System.out.println("[Orevista] pause: commands -> " + log);
        return any;
    }
}
