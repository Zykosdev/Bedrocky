package dev.bedrockui.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ZTitle extends Screen {
   public static boolean classic;
   private final Screen vanilla;
   private final LogoRenderer logo = new LogoRenderer(false);
   private final List<int[]> boxes = new ArrayList<>();
   private final List<Runnable> actions = new ArrayList<>();
   private AbstractWidget skin;
   private int mx;
   private int my;
   private float ts;
   private List<ZExtras.Extra> extras = List.of();
   private static String splash;
   private static final Identifier EDITION = Identifier.withDefaultNamespace("textures/gui/title/edition.png");
   private boolean confirmQuit;
   private static boolean lwpLoaded;
   private static Method panorama;
   private static boolean panoramaWarned;
   private final ZSkin.Look look = new ZSkin.Look();
   private final ZSkin.Look look2 = new ZSkin.Look();
   private boolean preview;
   private static ZTitle previewScreen;
   private static Screen previewJava;
   private static int previewW;
   private static int previewH;
   private final ZNav nav = new ZNav();
   private boolean askHotwire;
   static final String HOTWIRE_PAGE = "https://modrinth.com/mod/irenehotwire";
   private static volatile String hwStatus;
   private static volatile boolean hwFailed;
   private boolean spinning;
   private double spinLastX;
   static final String[] IC_DOOR = new String[]{
      "................",
      "...aaaaaaaaa....",
      "...abbbbbbba....",
      "...abbbbbbba....",
      "...abbbbbbba....",
      "...abbbbbbba....",
      "...abbbbbcba....",
      "...abbbbbbba....",
      "...abbbbbbba....",
      "...abbbbbbba....",
      "...abbbbbbba....",
      "...abbbbbbba....",
      "...aaaaaaaaa....",
      "................",
      "................",
      "................"
   };
   static final int[] IC_DOOR_P = new int[]{-13948117, -7710166, -2047904};
   static final String[] IC_FACE = new String[]{
      "................",
      "..aaaaaaaaaaaa..",
      "..abbbbbbbbbba..",
      "..abccccccccba..",
      "..accccccccccа..".replace('а', 'a'),
      "..accddccddcca..",
      "..accddccddcca..",
      "..accccccccccа..".replace('а', 'a'),
      "..acccceecccca..",
      "..acccccccccca..",
      "..aaaaaaaaaaaa..",
      "................",
      "................",
      "................",
      "................",
      "................"
   };
   static final int[] IC_FACE_P = new int[]{-14803426, -10864102, -1527686, -12948784, -5218240};

   public ZTitle(Screen vanilla) {
        super(Component.literal("Minecraft"));
        this.vanilla = vanilla;
    }

   @Override public boolean isPauseScreen() { return false; }

   @Override
    protected void init() {
        if (!preview) ZLastWorld.refresh();   // a resource reload puts the normal panorama back
        ts = ZText.crisp(Math.max(1f, height / 300f));
        // let the real title screen set itself up too (Last World Panorama loads the panorama there)
        if (vanilla != null) {
            Compat.quietBedrockUi();
            ZGuard.quiet(() -> {
                try { Screen.class.getMethod("init", int.class, int.class).invoke(vanilla, width, height); }
                catch (Throwable t) { System.out.println("[Orevista/Title] vanilla init " + (t.getCause() != null ? t.getCause() : t)); }
            });
        }
        lwpFirstLoad();
        if (XboxLive.state == XboxLive.State.READY && XboxLive.friendsAt == 0) XboxLive.refreshFriends();   // for "Social (n)"
        Compat.lwpUnlock();
        if (ZPrefs.marketButton) ZMarket.preload();
        skin = null;
        // wide box: the player's size comes from the height only, and a narrow box cut off the head when it turned.
        // Size and place measured on Bedrock (start_screen.json skin_panel): ~74 units tall, feet ~194 of 270, centred
        // in the right column (50% - 75 wide)
        float u = height / 270f;
        int sw = Math.round(width * 0.16f), sh = Math.round(75.7f * u);
        AbstractWidget w = ZSkin.create(minecraft, sw, sh);
        if (w != null) {
            w.setX(Math.round(rightColumnX(width, u) - sw / 2f));
            w.setY(Math.round(120.5f * u));
            skin = addRenderableWidget(w);
            if (ZPrefs.playerLean) ZSkin.setRotation(w, -5f, -ZSkin.LEAN);   // Bedrock's resting pose: turned a little to the left
        }
        // HashSet, not Set.of: L.t("Friends") is "Friends" in English and Set.of throws on duplicates
        extras = ZExtras.collect(vanilla, new java.util.HashSet<>(java.util.Arrays.asList("menu.singleplayer", "menu.multiplayer", "menu.online", "menu.options",
            "menu.quit", "menu.playdemo", "menu.resetdemo", "narrator.button.accessibility", "narrator.button.language",
            "title.credits", "modmenu*", L.t("Mods"), L.t("Realms"), "options.*", "narrator.*", "difficulty.*", "accessibility.*",
            "gui.friends*", L.t("Friends"), "Friends", "menu.social*", L.t("Social"),
            "A&B", "ans.*")));   // Actions & Beyond's hub: opened from Mods, not from the home screen
        for (ZExtras.Extra e : extras) System.out.println("[Orevista/Title] extra button: " + e.label());
    }

   // ---------- Bedrock's small buttons (start_screen.json, friendsbutton) ----------

    /** Social, top right 5 units in: Bedrock's friends icon (12 units) and "Social (online friends)", 78 x 24 or wider. */
    private void socialButton(GuiGraphicsExtractor g, int W, float u) {
        if (!XboxLive.enabled()) return;   // Social needs the Xbox sign-in
        String soc = L.t("Social");
        if (XboxLive.state == XboxLive.State.READY && XboxLive.friendsAt > 0) {
            int on = 0;
            for (XboxLive.Person p : XboxLive.friends) if (p.online) on++;
            soc += " (" + on + ")";
        }
        float tw = font.width(soc) * ZText.crisp(ts);
        int w = Math.round(Math.max(78 * u, 30.5f * u + tw)), h = Math.round(24 * u), x = Math.round(W - 5 * u - w), y = Math.round(5 * u);
        if (ZBrUi.get("social-default-icon") == null) { button(g, x, y, w, h, soc, 0, ZPlay.IC_SOCIAL, ZPlay.IC_SOCIAL_P, ZFriends::open); return; }
        boolean hov = over(x, y, x + w, y + h);
        int col = buttonBack(g, x, y, w, h, u, 0, hov);
        ZBrUi.image(g, hov ? "social-hover-icon" : "social-default-icon", Math.round(x + 8 * u), Math.round(y + 6 * u), Math.round(12 * u), Math.round(12 * u));
        ZText.draw(g, font, soc, x + 25.5f * u, y + h / 2f, ts, col, false, false);
        hit(x, y, x + w, y + h, ZFriends::open);
    }

   /**
     * Bedrock's inbox button (24 x 24, 16-unit icon): the letter (icon_mail) with the red dot poking out of its
     * top-right corner while there are unread messages, the bell (icon_bell) when there are none. Opens the inbox.
     */
    private boolean bellButton(GuiGraphicsExtractor g, int x, int y, int sq, float u) {
        if (ZBrUi.get("icon_bell") == null) return false;
        boolean hov = over(x, y, x + sq, y + sq);
        buttonBack(g, x, y, sq, sq, u, 0, hov);
        boolean unread = ZInbox.unread() > 0;
        String icon = unread && ZBrUi.get("icon_mail") != null ? "icon_mail" : "icon_bell";
        ZBrUi.image(g, icon, Math.round(x + 4 * u), Math.round(y + 4 * u), Math.round(16 * u), Math.round(16 * u));
        if (unread) ZBrUi.image(g, "red_dot", Math.round(x + 19 * u), Math.round(y - 3 * u), Math.round(7 * u), Math.round(8 * u));
        hit(x, y, x + sq, y + sq, () -> ZInbox.open(this));
        return true;
    }

   private static String orevistaVersion() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("orevista")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

   /** Perfil: Alex's face in an 18-unit black-edged box 3 units in, the label 4 units after it, 6 units of room at the end. */
    private boolean profileButton(GuiGraphicsExtractor g, int x, int y, int h, float u) {
        if (ZBrUi.get("icon_alex") == null) return false;
        String label = L.t("Profile");
        int w = Math.round(31 * u + font.width(label) * ZText.crisp(ts));
        boolean hov = over(x, y, x + w, y + h);
        int col = buttonBack(g, x, y, w, h, u, 0, hov);
        int gx = Math.round(x + 3 * u), gy = Math.round(y + 3 * u), gs = Math.round(18 * u), e = Math.max(1, Math.round(u));
        g.fill(gx, gy, gx + gs, gy + gs, 0xFF131313);
        ZBrUi.image(g, "icon_alex", gx + e, gy + e, gs - 2 * e, gs - 2 * e);
        ZText.draw(g, font, label, gx + gs + 4 * u, y + h / 2f, ts, col, false, false);
        hit(x, y, x + w, y + h, () -> minecraft.gui.setScreen(new ZProfile(this, null)));
        return true;
    }

   /** Centre of Bedrock's right column (skin_panel: 50% - 75 units wide, against the right edge). */
    private static float rightColumnX(int W, float u) { return W - (W / 2f - 75f * u) / 2f; }

   /** One of Bedrock's own splash texts (packed in the mod), picked once per game start. */
    private static String splash() {
        if (splash != null) return splash;
        splash = "";
        try (java.io.InputStream in = ZTitle.class.getResourceAsStream("/assets/orevista/splashes.json")) {
            if (in != null) {
                com.google.gson.JsonArray a = com.google.gson.JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("splashes");
                if (a.size() > 0) splash = a.get(new java.util.Random().nextInt(a.size())).getAsString();
            }
        } catch (Throwable t) { System.out.println("[Orevista/Title] splash " + t); }
        if (splash.isEmpty()) try {   // not packed (the public build): the splash texts of the player's own Bedrock
            java.io.File f = ZBedrockFiles.file("splashes.json");
            if (f != null) {
                com.google.gson.JsonArray a = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(f.toPath())).getAsJsonObject().getAsJsonArray("splashes");
                if (a != null && a.size() > 0) splash = a.get(new java.util.Random().nextInt(a.size())).getAsString();
            }
        } catch (Throwable t) { System.out.println("[Orevista/Title] splash " + t); }
        return splash;
    }

   /** Yellow, tilted and pulsing like Java's, at Bedrock's size and place (the logo panel's right middle, -8, +10). */
    private void drawSplash(GuiGraphicsExtractor g, float x, float y, float u) {
        String s = splash();
        if (s.isEmpty()) return;
        float pulse = (float) Math.abs(Math.sin((System.currentTimeMillis() % 1000L) / 1000f * Math.PI * 2));
        float sc = u * (1.05f - pulse * 0.05f);
        // like Bedrock: full-size letters, long phrases go on two or more lines (about 64 units wide)
        java.util.List<String> lines = ZText.wrap(font, s, 64f * u, u);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().rotate((float) Math.toRadians(-20));
        g.pose().scale(sc, sc);
        float lh = 10f, y0 = -lines.size() * lh / 2f + 1f;
        for (int i = 0; i < lines.size(); i++)
            g.text(font, lines.get(i), -font.width(lines.get(i)) / 2, Math.round(y0 + i * lh), 0xFFFFFF00, true);
        g.pose().popMatrix();
    }

   private void openHub() {
        try {
            Class<?> c = Class.forName("com.ans.perfutil.AnsHubScreen");
            minecraft.gui.setScreen((Screen) c.getConstructor(Screen.class, String.class).newInstance(this, "general"));
        } catch (Throwable t) { System.out.println("[Orevista/Title] hub failed " + t); }
    }

   // ---------- actions ----------

    private void open(String cls) {
        try {
            Class<?> c = Class.forName(cls);
            for (java.lang.reflect.Constructor<?> k : c.getConstructors())
                if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isInstance(this)) { minecraft.gui.setScreen((Screen) k.newInstance(this)); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Title] " + cls + " " + t); }
    }

   private void play() { open("net.minecraft.client.gui.screens.worldselection.SelectWorldScreen"); }

   private void settings() {
        try {
            Object opts = minecraft.getClass().getField("options").get(minecraft);
            Class<?> c = Class.forName("net.minecraft.client.gui.screens.options.OptionsScreen");
            for (java.lang.reflect.Constructor<?> k : c.getConstructors())
                if (k.getParameterCount() == 2) { minecraft.gui.setScreen((Screen) k.newInstance(this, opts)); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Title] settings " + t); }
        minecraft.gui.setScreen(new ZSettings(this));
    }

   private void quit() { if (ZPrefs.quitConfirm) confirmQuit = true; else quitNow(); }

   private void quitNow() {
        try { minecraft.getClass().getMethod("stop").invoke(minecraft); } catch (Throwable t) { System.out.println("[Orevista/Title] quit " + t); }
    }

   /** Last World Panorama normally loads its picture when the vanilla title screen opens; do the same here. */
    private static void lwpFirstLoad() {
        if (lwpLoaded) return;
        lwpLoaded = true;
        try {
            Class<?> h = Class.forName("me.slovuka.MainHandler");
            Object loaded = h.getField("IsPanoramaLoaded").get(null);
            if (!Boolean.TRUE.equals(loaded)) h.getMethod("firstPanoramaInit").invoke(null);
        } catch (ClassNotFoundException ignored) {
        } catch (Throwable t) { System.out.println("[Orevista/Title] panorama " + (t.getCause() != null ? t.getCause() : t)); }
    }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (!menuBackground(this, var1, var4)) {
         if (this.vanilla != null) {
            try {
               this.vanilla.extractBackground(var1, var2, var3, var4);
               return;
            } catch (Throwable throwable) {
            }
         }

         if (!NoBlur.bg(this, var1, var4)) {
            super.extractBackground(var1, var2, var3, var4);
         }
      }
   }

   /**
     * The main menu's background on any screen (the loading screen uses it too, like Bedrock): the last world (our cube
     * in the game's panorama, else its picture) or the game's panorama. False if nothing could be drawn.
     */
    static boolean menuBackground(Screen s, GuiGraphicsExtractor g, float pt) {
        ZPlay.clearLwpDirt();
        ZLastWorld.tickCube();
        if (!ZLastWorld.lwp() && !ZLastWorld.cubeReady() && ZLastWorld.draw(g, s.width, s.height)) return true;
        try {
            if (panorama == null) {
                panorama = Screen.class.getDeclaredMethod("extractPanorama", GuiGraphicsExtractor.class, float.class);
                panorama.setAccessible(true);
            }
            panorama.invoke(s, g, pt);
            return true;
        } catch (Throwable t) {
            if (!panoramaWarned) { panoramaWarned = true; System.out.println("[Orevista/Title] panorama draw " + (t.getCause() != null ? t.getCause() : t)); }
            return false;
        }
    }

   /**
     * Bedrock's logo panel (title_panel_win10): 55% of the width (limited by the height on very wide screens),
     * 18.85% of that tall, its top at panelTop; Bedrock's title picture keeps its shape inside it, with Java's
     * "Java Edition" badge over its bottom edge. Without Bedrock's picture, Orevista's or Java's logo in the same place.
     */
    static void drawLogo(GuiGraphicsExtractor g, int W, int H, float panelTop) {
        float titleW = Math.min(W * 0.55f, H * 0.978f);
        drawLogoAt(g, W / 2f, panelTop, titleW, titleW * 0.1885f);
    }

   /** The same logo centred on cx, titleW wide, in a panel titleH tall starting at panelTop. */
    static void drawLogoAt(GuiGraphicsExtractor g, float cx, float panelTop, float titleW, float titleH) {
        boolean drawn = false;
        if (ZPrefs.bedrockLogo) {
            ZBrUi.Tex t = ZBrUi.get("title");
            if (t != null) {
                float lh = titleW * t.h() / (float) t.w();
                float ly = panelTop + (titleH - lh) / 2f;
                drawn = ZBrUi.image(g, "title", Math.round(cx - titleW / 2f), Math.round(ly), Math.round(titleW), Math.round(lh));
                // Bedrock's logo alone: no "Java Edition" under it (Bedrock has none)
            }
        }
        if (!drawn) {
            float ls = titleW / 256f;
            g.pose().pushMatrix();
            g.pose().translate(cx, Math.round(panelTop));
            g.pose().scale(ls, ls);
            ZPlay.orevistaLogo(g, 0, -6);
            g.pose().popMatrix();
        }
    }

   private void hit(int x0, int y0, int x1, int y1, Runnable r) { boxes.add(new int[] { x0, y0, x1, y1 }); actions.add(r); }

   private boolean over(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1; }

   /** One Bedrock UI unit in real pixels (at least 1): the thickness of a button's outline, light edge and shade. */
    private static int edgePx(float u) { return (int) Math.max(1, Math.round(u * ZText.guiScale())); }

   /**
     * Bedrock's button frame, all INSIDE the box like its textures (so 2-unit gaps stay visible): a 1-unit black
     * outline, then a 1-unit light edge on the top and left and a 1-unit shade on the bottom and right.
     */
    private static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, float u, int face, int top, int shade, int outline) {
        double gs = ZText.guiScale();
        int t = edgePx(u);
        int x0 = (int) Math.round(x * gs), y0 = (int) Math.round(y * gs), x1 = (int) Math.round((x + w) * gs), y1 = (int) Math.round((y + h) * gs);
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        g.fill(x0, y0, x1, y1, outline);
        g.fill(x0 + t, y0 + t, x1 - t, y1 - t, face);
        g.fill(x0 + t, y0 + t, x1 - t, y0 + 2 * t, top);
        g.fill(x0 + t, y0 + t, x0 + 2 * t, y1 - t, top);
        g.fill(x0 + t, y1 - 2 * t, x1 - t, y1 - t, shade);
        g.fill(x1 - 2 * t, y0 + t, x1 - t, y1 - t, shade);
        g.pose().popMatrix();
    }

   private void button(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, int var7, String[] var8, int[] var9, Runnable var10) {
      PressFx.begin(var1, var2, var3, var4, var5, this.over(var2, var3, var2 + var4, var3 + var5));
      boolean flag = this.over(var2, var3, var2 + var4, var3 + var5);
      float f = this.height / 270.0F;
      int i = buttonBack(var1, var2, var3, var4, var5, f, var7, flag);
      float f1 = var3 + var5 / 2.0F;
      float f2 = var8 == null ? 0.0F : (var5 - 2.0F * f) * 0.6F;
      if (var6.isEmpty()) {
         if (var8 != null) {
            ZPlay.drawIcon(var1, var8, var9, var2 + (var4 - f2) / 2.0F, f1 - f2 / 2.0F, f2);
         }
      } else if (var8 != null) {
         float f3 = f2 * 0.4F;
         float f4 = var4 - f2 - f3 - 12.0F;
         float f5 = Math.min(f4, this.font.width(var6) * this.ts);
         float f6 = var2 + (var4 - f2 - f3 - f5) / 2.0F;
         ZPlay.drawIcon(var1, var8, var9, f6, f1 - f2 / 2.0F, f2);
         ZText.fit(var1, this.font, var6, f6 + f2 + f3, f1, f4, this.ts, i, false, false);
      } else {
         ZText.boxLabel(var1, this.font, var6, var2 + var4 / 2.0F, f1, var4 - 12, var5 - 2.0F * f - 2.0F, this.ts, i);
      }

      this.hit(var2, var3, var2 + var4, var3 + var5, var10);
      PressFx.end(var1);
   }

   /**
     * Bedrock's button (common_buttons: new_ui_button_panel): a 1-unit border tinted dark (white with the cursor on
     * it) and inside it the state's texture, nine-sliced: button_borderless_light / _lighthover (green) for normal
     * buttons, realms_button_borderless_default / _hover for Realms. Returns the label colour (dark grey, white on
     * hover). Without Bedrock's textures it paints the same colours.
     */
    static int buttonBack(GuiGraphicsExtractor g, int x, int y, int w, int h, float u, int style, boolean hov) {
        double gs = ZText.guiScale();
        int t = edgePx(u);
        int x0 = (int) Math.round(x * gs), y0 = (int) Math.round(y * gs), x1 = (int) Math.round((x + w) * gs), y1 = (int) Math.round((y + h) * gs);
        String tex = style == 1 ? (hov ? "realms_button_borderless_hover" : "realms_button_borderless_default")
            : style == 0 ? (hov ? "button_borderless_lighthover" : "button_borderless_light") : null;
        boolean drawn = false;
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        if (tex != null && ZBrUi.get(tex) != null) {
            g.fill(x0, y0, x1, y1, hov ? 0xFFFFFFFF : 0xFF131313);
            drawn = ZBrUi.nine(g, tex, x0 + t, y0 + t, x1 - x0 - 2 * t, y1 - y0 - 2 * t, t);
        }
        g.pose().popMatrix();
        if (!drawn) {
            int face, shade, top;
            if (style == 1) { face = hov ? 0xFF5D2CC6 : 0xFF7345E5; shade = hov ? 0xFFAD69EE : 0xFF4A1CAC; top = hov ? 0xFF270E6B : 0xFFA164F2; }
            else if (style == 2) { face = hov ? 0xFFF08A2E : 0xFFE5761C; shade = 0xFF9C4A0C; top = 0xFFF6A55C; }
            else if (hov) { face = 0xFF218306; shade = 0xFF004E00; top = 0xFF17CD07; }
            else { face = 0xFFC6C6C6; shade = 0xFF656465; top = 0xFFF7F7F7; }
            frame(g, x, y, w, h, u, face, top, shade, hov ? 0xFFFFFFFF : 0xFF131313);
        }
        return style == 0 && !hov ? 0xFF4C4C4C : 0xFFFFFFFF;
    }

   /**
     * Bedrock's Marketplace button: the animated art of a Marketplace campaign from the player's Bedrock cache (another
     * campaign on hover, a new pick every game start) with the "Sale!" ribbon. Opens the Dressing Room. Without the art it
     * is a plain button.
     */
    /** With Hotwire installed, Marketplace opens Hotwire's own screen (its mod store) through Hotwire's public API. */
    static boolean openHotwire() {
        if (!ZPrefs.marketHotwire || !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("hotwire")) return false;
        // Bedrock's Marketplace look on top of Hotwire's store
        if (ZPrefs.marketStore && ZStore.available()) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            mc.gui.setScreen(new ZStore(mc.gui.screen()));
            return true;
        }
        try {
            Class<?> api = Class.forName("dev.moon.hotwire.api.HotwireApi");
            Object hw = api.getMethod("getInstance").invoke(null);
            if (hw == null) return false;
            api.getMethod("openScreen").invoke(hw);
            return true;
        } catch (Throwable t) { System.out.println("[Orevista/Title] Hotwire " + (t.getCause() != null ? t.getCause() : t)); return false; }
    }

   private void marketButton(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Runnable r = () -> {
            if (openHotwire()) return;
            if (ZPrefs.hotwireWarn && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("hotwire")) askHotwire = true;
            else minecraft.gui.setScreen(ZWardrobe.open(this));
        };
        boolean hov = over(x, y, x + w, y + h);
        // ZMarket puts the art's outline one unit OUTSIDE the box it gets: give it the box minus that unit, so the art
        // fills exactly the 148 x 30 button like Bedrock and the 2-unit gaps above and below stay
        int e = Math.max(1, Math.round(height / 270f));
        int col = ZMarket.drawBack(g, x + e, y + e, w - 2 * e, h - 2 * e, hov);
        if (col == 0) { button(g, x, y, w, h, L.t("Marketplace"), 0, null, null, r); return; }
        // Bedrock's 1-unit border around the art: dark, white under the cursor (with the white label)
        {
            double gs = ZText.guiScale();
            int t = edgePx(height / 270f);
            int x0 = (int) Math.round(x * gs), y0 = (int) Math.round(y * gs), x1 = (int) Math.round((x + w) * gs), y1 = (int) Math.round((y + h) * gs);
            int bc = hov ? 0xFFFFFFFF : 0xFF131313;
            g.pose().pushMatrix();
            g.pose().scale((float) (1 / gs), (float) (1 / gs));
            g.fill(x0, y0, x1, y0 + t, bc); g.fill(x0, y1 - t, x1, y1, bc);
            g.fill(x0, y0 + t, x0 + t, y1 - t, bc); g.fill(x1 - t, y0 + t, x1, y1 - t, bc);
            g.pose().popMatrix();
        }
        if ((col >>> 24) > 8) ZText.boxLabel(g, font, L.t("Marketplace"), x + w / 2f, y + h / 2f, w - 12, h - 2, ts, col);   // art with its own word: no label
        ZMarket.drawFront(g, x + e, y + e, w - 2 * e, h - 2 * e, hov);
        ZMarket.drawSale(g, font, x, y, w, h, ts);
        hit(x, y, x + w, y + h, r);
    }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.mx = var2;
      this.my = var3;
      if (this.preview) {
         this.spinning = false;
      }

      if (this.spinning && this.skin != null) {
         ZSkin.setRotation(this.skin, ZSkin.rotationX(this.skin), ZSkin.rotationY(this.skin) + (float)(var2 - this.spinLastX) * 2.5F);
         this.spinLastX = var2;
      }

      if (this.skin != null) {
         if (ZPrefs.titleHeadFollow) {
            float f = this.skin.getX() + this.skin.getWidth() / 2.0F;
            float f1 = this.skin.getY() + this.skin.getHeight() * 0.15F;
            float f2 = ZSkin.wrap(ZSkin.rotationY(this.skin));
            float f3 = (float)Math.cos(Math.toRadians(f2));
            float[] afloat = this.look.follow(f, f1, var2, var3, this.height, 0.0F);
            ZSkin.headLook(this.skin, Math.max(-45.0F, Math.min(45.0F, afloat[0] * f3 + f2 * 0.6F * Math.max(0.0F, f3))), afloat[1]);
         } else {
            ZSkin.headLook(this.skin, 0.0F, 0.0F);
         }
      }

      this.boxes.clear();
      this.actions.clear();
      int l2 = this.width;
      int i3 = this.height;
      float f18 = i3 / 270.0F;
      float f19 = Math.min(l2 * 0.55F, i3 * 0.978F);
      float f20 = f19 * 0.1885F;
      float f4 = i3 * 0.12F;
      float f5 = f4 + f20 * 0.1F;

      try {
         boolean flag = ZPrefs.bedrockLogo && ZBrUi.get("title") != null;
         boolean flag1 = !flag && ZPrefs.orevistaLogo && true;
         drawLogo(var1, l2, i3, flag1 ? f5 - f19 * 15.0F / 264.0F : f5);
         if (ZPrefs.titleSplash) {
            this.drawSplash(var1, l2 / 2.0F + f19 / 2.0F - 8.0F * f18, f5 + f20 / 2.0F + 10.0F * f18, f18);
         }
      } catch (Throwable throwable) {
      }

      boolean flag2 = false;
      flag2 = ZTitleRow.extraRow();
      boolean flag3 = ZPrefs.marketButton;
      int i = 3 + (flag3 ? 1 : 0) + (flag2 ? 1 : 0);
      float f6 = 32.0F * f18;
      float f7 = f4 + f20;
      float f8 = f7 + Math.max(0.0F, (i3 - f7 - i * f6 - 10.0F * f18) / 2.0F);
      int j = Math.round(l2 / 2.0F - 74.0F * f18);
      int k = Math.round(148.0F * f18);
      int l = Math.round(30.0F * f18);
      int i1 = 0;
      this.button(var1, j, Math.round(f8 + i1++ * f6 + f18), k, l, L.t("Play"), 0, null, null, this::play);
      this.button(var1, j, Math.round(f8 + i1++ * f6 + f18), k, l, L.t("Settings"), 0, null, null, this::settings);
      this.button(var1, j, Math.round(f8 + i1++ * f6 + f18), k, l, L.t("Realms"), 1, null, null, () -> this.open("com.mojang.realmsclient.RealmsMainScreen"));
      int j1 = flag3 ? Math.round(f8 + i1++ * f6 + f18) : -1;
      if (flag2) {
         ZTitleRow.row(this, var1, j, Math.round(f8 + i1++ * f6 + f18), k, l, "A&B", 2, null, null, this::openHub);
      }

      if (flag3) {
         this.marketButton(var1, j, j1, k, l);
      }

      this.socialButton(var1, l2, f18);
      float f9 = i3 * 0.9F;
      int k1 = Math.round(f9 - 28.0F * f18);
      int l1 = Math.round(24.0F * f18);
      int i2 = Math.round(5.0F * f18);
      if (!ZPrefs.titleBell || !this.bellButton(var1, i2, k1, l1, f18)) {
         this.button(var1, i2, k1, l1, l1, "", 0, IC_DOOR, IC_DOOR_P, this::quit);
      }

      int j2 = Math.max(Math.round(58.0F * f18), Math.round(this.font.width(L.t("Profile")) * ZText.crisp(this.ts) + 31.0F * f18));
      if (!this.profileButton(var1, i2 + l1 + Math.round(7.0F * f18), k1, l1, f18)) {
         this.button(
            var1,
            i2 + l1 + Math.round(7.0F * f18),
            k1,
            j2,
            l1,
            L.t("Profile"),
            0,
            IC_FACE,
            IC_FACE_P,
            () -> this.minecraft.gui.setScreen(new ZProfile(this, null))
         );
      }

      float f10 = rightColumnX(l2, f18);
      String s = this.playerName();
      if (!s.isEmpty()) {
         float f11 = 110.5F * f18;
         float f12 = Math.min(l2 * 0.2F, this.font.width(s) * ZText.crisp(this.ts));
         var1.fill(
            Math.round(f10 - f12 / 2.0F - 2.0F * f18),
            Math.round(f11 - 5.0F * f18),
            Math.round(f10 + f12 / 2.0F + 2.0F * f18),
            Math.round(f11 + 5.0F * f18),
            1711276032
         );
         ZText.fit(var1, this.font, s, f10, f11, l2 * 0.2F, this.ts, -1, true, false);
      }

      int j3 = Math.round(25.0F * f18);
      int k3 = Math.round(f9 - 4.0F * f18 - 24.5F * f18);
      int k2 = Math.round(this.font.width(L.t("Dressing Room")) * ZText.crisp(this.ts) + Math.max(14.0F, 14.0F * f18));
      this.button(var1, Math.round(f10 - k2 / 2.0F), k3, k2, j3, L.t("Dressing Room"), 0, null, null, () -> this.minecraft.gui.setScreen(ZWardrobe.open(this)));
      float f13 = ZText.crisp(this.ts * 0.9F);
      float f14 = i3 - 7.0F * f18;
      String s1 = "Java 26.3";
      float f15 = this.font.width("©Mojang AB") * f13;
      float f16 = this.font.width(s1) * f13;
      float f17 = l2 - f18 - f16;
      var1.fill(0, Math.round(i3 - 12.0F * f18), Math.round(f18 + f15 + 3.0F * f18), i3, -1728053248);
      var1.fill(Math.round(f17 - 2.0F * f18), Math.round(i3 - 12.0F * f18), l2, i3, -1728053248);
      ZText.draw(var1, this.font, "©Mojang AB", f18, f14, this.ts * 0.9F, -1, false, false);
      ZText.draw(var1, this.font, s1, f17, f14, this.ts * 0.9F, -1, false, false);
      super.extractRenderState(var1, var2, var3, var4);
      if (this.confirmQuit) {
         this.quitDialog(var1);
      } else if (this.askHotwire) {
         this.hotwireDialog(var1);
      }

      if (!this.preview) {
         this.nav.draw(var1, this.boxes, Math.max(1, this.height / 270));
      }
   }

   /**
     * The title screen drawn small for the settings' preview panel: Orevista's (with the current options; quit = with
     * its "quit Minecraft?" question open) or, when java, Java's own. Drawn at the real screen size W x H, scaled by
     * the caller's pose; the background is the last world's picture or the first face of the normal panorama.
     */
    static void drawPreview(GuiGraphicsExtractor g, int W, int H, boolean java, boolean quit) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (previewScreen == null || previewW != W || previewH != H) {
            previewScreen = new ZTitle(null);
            previewScreen.preview = true;
            previewJava = null;
            previewW = W; previewH = H;
            try { Screen.class.getMethod("init", int.class, int.class).invoke(previewScreen, W, H); } catch (Throwable t) { System.out.println("[Orevista/Title] preview " + t); }
        }
        if (java && previewJava == null) {
            try {
                previewJava = (Screen) Class.forName("net.minecraft.client.gui.screens.TitleScreen").getConstructor().newInstance();
                Compat.quietBedrockUi();
                Screen.class.getMethod("init", int.class, int.class).invoke(previewJava, W, H);
            } catch (Throwable t) { previewJava = null; System.out.println("[Orevista/Title] java preview " + t); }
        }
        g.fill(0, 0, W, H, 0xFF4A6A8A);
        if (!(ZPrefs.lastWorldBg && !java && ZLastWorld.draw(g, W, H))) {
            // the normal panorama's front face, stretched over the screen
            net.minecraft.resources.Identifier pano = net.minecraft.resources.Identifier.withDefaultNamespace("textures/gui/title/background/panorama_0.png");
            float s = Math.max(W, H) / 256f;
            g.pose().pushMatrix();
            g.pose().translate((W - 256 * s) / 2f, (H - 256 * s) / 2f);
            g.pose().scale(s, s);
            ZPlay.drawTexture(g, pano, 0, 0, 256, 256);
            g.pose().popMatrix();
        }
        Screen sc = java ? previewJava : previewScreen;
        if (sc == null) return;
        if (sc == previewScreen) {
            previewScreen.confirmQuit = quit;
            // the player is drawn by the settings themselves (a model can't be drawn scaled down)
            if (previewScreen.skin != null) try { AbstractWidget.class.getField("visible").setBoolean(previewScreen.skin, false); } catch (Throwable ignored) {}
        }
        int mx = Math.round(W * 0.72f), my = Math.round(H * 0.3f);   // a cursor up and to the left of the player, for the head
        try { sc.extractRenderState(g, mx, my, 0f); } catch (Throwable t) { System.out.println("[Orevista/Title] preview draw " + t); }
    }

   /** Where the player stands on the previewed title screen (x, y, w, h at the real screen size), or null. */
    static int[] previewSkinBox() {
        AbstractWidget k = previewScreen == null ? null : previewScreen.skin;
        return k == null ? null : new int[] { k.getX(), k.getY(), k.getWidth(), k.getHeight() };
    }

   /** Forget the preview screens (an option changed what they set up at init, like the player's lean). */
    static void resetPreview() { previewScreen = null; previewJava = null; }

   /** Bedrock's quit box (measured from Bedrock at 1920 x 1080): light frame, black message box, Aceptar and Cancel. */
    private void quitDialog(GuiGraphicsExtractor g) {
        boxes.clear(); actions.clear();   // only the box takes clicks and keys now
        int W = width, H = height;
        int x0 = Math.round(W * 0.279f), x1 = Math.round(W * 0.721f), y0 = Math.round(H * 0.181f), y1 = Math.round(H * 0.824f);
        int o = Math.max(1, Math.round(H / 270f));
        g.fill(x0 - o, y0 - o, x1 + o, y1 + o, 0xFF5A5A5C);
        g.fill(x0, y0, x1, y1, 0xFFFFFFFF);
        g.fill(x0 + 2 * o, y0 + 2 * o, x1 - o, y1 - o, 0xFFC6C6C6);
        g.fill(x1 - 2 * o, y0 + 2 * o, x1, y1, 0xFF8B8B8D);
        g.fill(x0 + 2 * o, y1 - 2 * o, x1, y1, 0xFF8B8B8D);
        int ix0 = Math.round(W * 0.292f), ix1 = Math.round(W * 0.708f);
        int ty0 = Math.round(H * 0.258f), ty1 = Math.round(H * 0.545f);
        g.fill(ix0 - o, ty0 - o, ix1 + o, ty1 + o, 0xFF5A5A5C);
        g.fill(ix0, ty0, ix1, ty1, 0xFF0A0A0A);
        ZText.fit(g, font, L.t("Do you want to quit Minecraft?"), ix0 + W * 0.01f, ty0 + H * 0.034f, ix1 - ix0 - W * 0.02f, ts, 0xFFFFFFFF, false, false);
        int bh = Math.round(H * 0.112f);
        int b1 = Math.round(H * 0.563f), b2 = Math.round(H * 0.686f);
        button(g, ix0, b1, ix1 - ix0, bh, L.t("OK"), 0, null, null, this::quitNow);
        button(g, ix0, b2, ix1 - ix0, bh, L.t("Cancel"), 0, null, null, () -> confirmQuit = false);
    }

   /** Marketplace without Hotwire: the same box as the quit question, saying what is missing and where to get it. */
    private void hotwireDialog(GuiGraphicsExtractor g) {
        boxes.clear(); actions.clear();   // only the box takes clicks and keys now
        int W = width, H = height;
        int x0 = Math.round(W * 0.279f), x1 = Math.round(W * 0.721f), y0 = Math.round(H * 0.13f), y1 = Math.round(H * 0.87f);
        int o = Math.max(1, Math.round(H / 270f));
        g.fill(x0 - o, y0 - o, x1 + o, y1 + o, 0xFF5A5A5C);
        g.fill(x0, y0, x1, y1, 0xFFFFFFFF);
        g.fill(x0 + 2 * o, y0 + 2 * o, x1 - o, y1 - o, 0xFFC6C6C6);
        g.fill(x1 - 2 * o, y0 + 2 * o, x1, y1, 0xFF8B8B8D);
        g.fill(x0 + 2 * o, y1 - 2 * o, x1, y1, 0xFF8B8B8D);
        int ix0 = Math.round(W * 0.292f), ix1 = Math.round(W * 0.708f);
        int ty0 = Math.round(H * 0.16f), ty1 = Math.round(H * 0.5f);
        g.fill(ix0 - o, ty0 - o, ix1 + o, ty1 + o, 0xFF5A5A5C);
        g.fill(ix0, ty0, ix1, ty1, 0xFF0A0A0A);
        float tx = ix0 + W * 0.01f, tw = ix1 - ix0 - W * 0.02f, ty = ty0 + H * 0.034f, lh = 11 * ZText.crisp(ts);
        ZText.fit(g, font, L.t("Hotwire is missing"), tx, ty, tw, ts * 1.15f, 0xFFFFE15A, false, false);
        ty += lh * 1.6f;
        for (String line : ZText.wrap(font, L.t("Orevista's Marketplace needs the Hotwire mod to search, install and turn on mods, resource packs and shaders. You don't have it installed."), tw, ts)) {
            if (ty > ty1 - lh * 0.5f) break;
            ZText.fit(g, font, line, tx, ty, tw, ts, 0xFFFFFFFF, false, false); ty += lh;
        }
        ty += lh * 0.5f;
        for (String line : ZText.wrap(font, L.t("Press Install Hotwire: it downloads from its official Modrinth page into your mods folder. Then restart the game."), tw, ts)) {
            if (ty > ty1 - lh * 0.5f) break;
            ZText.fit(g, font, line, tx, ty, tw, ts, 0xFFB0B0B0, false, false); ty += lh;
        }
        int bh = Math.round(H * 0.1f), gap = Math.round(H * 0.017f);
        int b1 = Math.round(H * 0.52f), b2 = b1 + bh + gap, b3 = b2 + bh + gap;
        String hs = hwStatus;
        if (ZBuild.PUBLIC)   // the public build never writes mods into the mods folder itself: it opens Hotwire's page
            button(g, ix0, b1, ix1 - ix0, bh, L.t("See Hotwire on Modrinth"), 0, null, null, () -> ZPrefs.confirmLink(this, "https://modrinth.com/mod/irenehotwire"));
        else
            button(g, ix0, b1, ix1 - ix0, bh, hs != null ? hs : L.t("Install Hotwire"), 0, null, null, () -> { if (hwStatus == null || hwFailed) installHotwire(); });
        button(g, ix0, b2, ix1 - ix0, bh, L.t("Go to Dressing Room"), 0, null, null, () -> { askHotwire = false; minecraft.gui.setScreen(ZWardrobe.open(this)); });
        button(g, ix0, b3, ix1 - ix0, bh, L.t("Cancel"), 0, null, null, () -> askHotwire = false);
    }

   /** Downloads Hotwire's official file from Modrinth (the version made for this Minecraft) into the mods folder.
     *  Nothing of Hotwire is shipped inside Orevista: the player's game fetches it from Hotwire's own page, on request. */
    private static void installHotwire() {
        if (ZBuild.PUBLIC) return;
        hwStatus = L.t("Downloading Hotwire…"); hwFailed = false;
        Thread th = new Thread(() -> {
            try {
                var fl = net.fabricmc.loader.api.FabricLoader.getInstance();
                String mcv = fl.getModContainer("minecraft").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("26.3");
                String q = "?loaders=" + java.net.URLEncoder.encode("[\"fabric\"]", java.nio.charset.StandardCharsets.UTF_8)
                    + "&game_versions=" + java.net.URLEncoder.encode("[\"" + mcv + "\"]", java.nio.charset.StandardCharsets.UTF_8);
                var http = java.net.http.HttpClient.newBuilder().followRedirects(java.net.http.HttpClient.Redirect.NORMAL).connectTimeout(java.time.Duration.ofSeconds(15)).build();
                var req = java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://api.modrinth.com/v2/project/irenehotwire/version" + q)).header("User-Agent", "Bedrocky (Minecraft mod)").build();
                String js = http.send(req, java.net.http.HttpResponse.BodyHandlers.ofString()).body();
                var arr = com.google.gson.JsonParser.parseString(js).getAsJsonArray();
                if (arr.size() == 0) throw new IllegalStateException(L.t("there is no version for your Minecraft"));
                var files = arr.get(0).getAsJsonObject().getAsJsonArray("files");
                com.google.gson.JsonObject file = files.get(0).getAsJsonObject();
                for (var f : files) if (f.getAsJsonObject().get("primary").getAsBoolean()) { file = f.getAsJsonObject(); break; }
                String url = file.get("url").getAsString(), name = file.get("filename").getAsString();
                String sha1 = file.getAsJsonObject("hashes").get("sha1").getAsString();
                if (!java.net.URI.create(url).getHost().endsWith("modrinth.com") || name.contains("/") || name.contains("\\") || !name.endsWith(".jar"))
                    throw new IllegalStateException("unexpected download");
                byte[] jar = http.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(url)).header("User-Agent", "Bedrocky (Minecraft mod)").build(), java.net.http.HttpResponse.BodyHandlers.ofByteArray()).body();
                StringBuilder hex = new StringBuilder();
                for (byte x : java.security.MessageDigest.getInstance("SHA-1").digest(jar)) hex.append(String.format("%02x", x));
                if (!hex.toString().equalsIgnoreCase(sha1)) throw new IllegalStateException(L.t("the file arrived damaged"));
                java.nio.file.Path mods = fl.getGameDir().resolve("mods");
                java.nio.file.Files.createDirectories(mods);
                java.nio.file.Path tmp = mods.resolve(name + ".part");
                java.nio.file.Files.write(tmp, jar);
                java.nio.file.Files.move(tmp, mods.resolve(name), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                System.out.println("[Orevista/Title] Hotwire installed: " + name);
                hwStatus = L.t("Done: restart the game");
            } catch (Throwable t) {
                System.out.println("[Orevista/Title] Hotwire install " + t);
                hwFailed = true;
                hwStatus = L.t("Failed, click to try again");
            }
        }, "Orevista Hotwire install");
        th.setDaemon(true);
        th.start();
    }

   @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
        if (askHotwire && e.key() == ZKeys.ESC) { askHotwire = false; return true; }

        // Esc: Bedrock asks if you want to quit; Esc again closes the question
        if (e.key() == ZKeys.ESC && ZPrefs.quitConfirm) { confirmQuit = !confirmQuit; return true; }
        if (e.key() == ZKeys.ESC) return true;
        if (nav.key(e.key(), boxes, actions)) return true;
        return super.keyPressed(e);
    }

   private String playerName() {
        try {
            Object user = minecraft.getClass().getMethod("getUser").invoke(minecraft);
            return String.valueOf(user.getClass().getMethod("getName").invoke(user));
        } catch (Throwable t) { return ""; }
    }

   @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (spinning && ZInventory.rightButton(e)) { spinning = false; return true; }
        return super.mouseReleased(e);
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (ZPrefs.titleSpin && skin != null && ZInventory.rightButton(e) && !confirmQuit && !askHotwire
                && e.x() >= skin.getX() && e.x() < skin.getX() + skin.getWidth() && e.y() >= skin.getY() && e.y() < skin.getY() + skin.getHeight()) {
            spinning = true; spinLastX = e.x();
            return true;
        }
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (e.x() >= b[0] && e.x() < b[2] && e.y() >= b[1] && e.y() < b[3]) {
                playClick();
                actions.get(i).run();
                return true;
            }
        }
        if (confirmQuit || askHotwire) return true;   // a question box is open: nothing behind it takes clicks
        return super.mouseClicked(e, dbl);
    }

   private void playClick() {
        ZSound.click();
    }

   @Override public void onClose() {}
}
