package dev.bedrockui.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Bedrock Edition style loading screen: logo, light gray panel, dark tip box and segmented green bar. */
public final class ZLoading {
    private ZLoading() {}

    private static final LogoRenderer LOGO = new LogoRenderer(false);
    private static final Random RANDOM = new Random();
    private static final String[] TIPS = {
        "No tools at hand? In Creative mode you can break any block instantly.",
        "Before going down into a cave, bring torches: light stops monsters from spawning nearby.",
        "Villagers change profession based on the workstation next to them.",
        "Sneaking at the edge of a block keeps you from falling. Very handy when building bridges!",
        "A bed doesn't just skip the night: it also changes where you respawn.",
        "Cats scare away creepers and phantoms. A great companion for your base.",
        "Water puts out fire and turns lava into obsidian or stone. Use it carefully.",
        "Enchanting a tool with Silk Touch lets you collect blocks as they are.",
        "Chests store your items while you explore. Label them so you can find everything!",
        "If you get lost, a map or a compass will help you get back home.",
        "Bees pollinate nearby crops and make them grow faster.",
        "A shield blocks arrows and explosions if you raise it in time.",
        "Foxes pick up items from the ground. If one steals something, chase it!",
        "Combining two damaged tools on an anvil repairs them and keeps their enchantments.",
        "Night Vision potions turn dark caves into peaceful walks.",
        "Axolotls help fight aquatic mobs. Carry them in a bucket!",
        "Riding a horse is the fastest way to cross huge plains.",
        "Wool muffles sounds: sculk sensors can't detect it.",
        "Planting trees near your home gives you wood forever.",
        "Village bells warn villagers when there's danger."
    };
    private static final long TIP_MS = 5000L;
    private static int tip = -1;
    private static long tipAt, lastFrame;
    private static float shown;

    /** A box whose corners are rounded by a staircase of n steps of size s (Bedrock's panels nest 3, 2 and 1 steps). */
    private static void stepped(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int s, int n, int col) {
        for (int i = 0; i < n; i++) {
            int in = (n - i) * s;
            g.fill(x0 + in, y0 + i * s, x1 - in, y0 + (i + 1) * s, col);
            g.fill(x0 + in, y1 - (i + 1) * s, x1 - in, y1 - i * s, col);
        }
        g.fill(x0, y0 + n * s, x1, y1 - n * s, col);
    }

    // ---------------- Bedrock's world loading screen (progress_screen.json: world_modal_progress_panel) ----------------

    /** Bedrock's own texts (its .lang files): the "Loading%1" title, the tips, and the last line ("Create", "Survive", "Let's Go!"). */
    private static final java.util.Map<String, com.google.gson.JsonObject> TEXTS = new java.util.HashMap<>();

    /** Not packed (the public build): the same texts taken from the player's own Bedrock (.lang), or none. */
    private static com.google.gson.JsonObject fromBedrock() {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        java.util.Map<String, String> l = ZBedrockFiles.lang();
        if (l.isEmpty()) return o;
        String[][] one = { { "title", "progressScreen.title.loading" }, { "letsGo", "progressScreen.message.letsGo" },
            { "creative", "progressScreen.message.letsGoCreative" }, { "survival", "progressScreen.message.letsGoSurvival" } };
        for (String[] p : one) if (l.containsKey(p[1])) o.addProperty(p[0], l.get(p[1]));
        com.google.gson.JsonArray cr = new com.google.gson.JsonArray(), sv = new com.google.gson.JsonArray();
        for (int i = 1; l.containsKey("tips.creative." + i); i++) cr.add(l.get("tips.creative." + i));
        for (String pre : new String[] { "beginnerTips.", "midgameTips.", "lategameTips." })
            for (int i = 1; l.containsKey(pre + i); i++) sv.add(l.get(pre + i));
        if (cr.size() > 0) o.add("tipsCreative", cr);
        if (sv.size() > 0) o.add("tipsSurvival", sv);
        return o;
    }

    private static com.google.gson.JsonObject texts() {
        String code = L.lang();
        String file = code.equals("es_mx") || code.equals("es_es") || code.equals("en_us") ? code : code.startsWith("es") ? "es_es" : "en_us";
        return TEXTS.computeIfAbsent(file, f -> {
            try (java.io.InputStream in = ZLoading.class.getResourceAsStream("/assets/orevista/tips/" + f + ".json")) {
                if (in != null) return com.google.gson.JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Throwable t) { System.out.println("[Orevista/Loading] texts " + t); }
            return fromBedrock();
        });
    }

    private static String text(String key, String fallback) {
        com.google.gson.JsonObject o = texts();
        return o.has(key) ? o.get(key).getAsString() : fallback;
    }

    private static String mode = "";
    private static long modeAt;

    /** The game mode of the world being opened (CREATIVE, SURVIVAL...), or "" when it is not known (a server). */
    private static String mode() {
        long now = System.currentTimeMillis();
        if (!mode.isEmpty() || now - modeAt < 500L) return mode;
        modeAt = now;
        try {
            Minecraft mc = Minecraft.getInstance();
            Object srv = mc.getClass().getMethod("getSingleplayerServer").invoke(mc);
            if (srv != null) {
                Object wd = srv.getClass().getMethod("getWorldData").invoke(srv);
                Object gt = wd.getClass().getMethod("getGameType").invoke(wd);
                if (gt != null) mode = String.valueOf(gt);
            }
        } catch (Throwable ignored) {}
        return mode;
    }

    /** True for GenericMessageScreen while a world is being OPENED ("Reading world data"...), false while leaving one. */
    public static boolean entering(Screen screen) {
        String key = "";
        try {
            Object c = screen.getTitle().getClass().getMethod("getContents").invoke(screen.getTitle());
            key = String.valueOf(c.getClass().getMethod("getKey").invoke(c));
        } catch (Throwable ignored) {}
        if (key.startsWith("menu.saving") || key.contains("disconnect") || key.contains("quit")) return false;
        if (key.startsWith("selectWorld") || key.startsWith("connect") || key.startsWith("menu.loading")
            || key.startsWith("menu.generating") || key.startsWith("menu.preparing")) return true;
        try { Minecraft mc = Minecraft.getInstance(); return mc.getClass().getField("level").get(mc) == null; }
        catch (Throwable t) { return true; }
    }

    /**
     * Bedrock's world loading screen, measured from its files: the main menu's background (no shade), the logo
     * panel 10% down, and a 290 x 100 panel in the middle (dialog_background_hollow_3: a 23-unit grey header with
     * "Loading" and moving dots, a see-through dark box). In the box a tip from Bedrock's own list, and 24 units above
     * the bottom the green bar, 90% wide and 5 tall. At the end the tip turns into "Create" (creative), "Survive"
     * (survival) or "Let's Go!" and the bar goes away. False when Bedrock's panel texture is missing.
     */
    private static boolean bedrockScreen(GuiGraphicsExtractor g, Screen screen, float pt, Component title, boolean last, boolean background, long now) {
        if (ZBrUi.get("dialog_background_hollow_3") == null) return false;
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int W = g.guiWidth(), H = g.guiHeight();
        float u = H / 270f;
        double gs = ZText.guiScale();
        if (background) {
            boolean ok = false;
            try { ok = ZTitle.menuBackground(screen, g, pt); } catch (Throwable ignored) {}
            if (!ok) backdrop(g, screen, pt, 0x40000000);
        }
        try { ZTitle.drawLogo(g, W, H, H * 0.1f); } catch (Throwable ignored) {}

        float pw = 290 * u, ph = 100 * u, px = W / 2f - pw / 2f, py = H / 2f - ph / 2f;
        // the dark fill under the frame ("control" at 80%), 4 units in; the frame's hollow middle shows it
        g.fill(Math.round(px + 4 * u), Math.round(py + 4 * u), Math.round(px + pw - 4 * u), Math.round(py + ph - 4 * u), 0xCC090909);
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        ZBrUi.nine(g, "dialog_background_hollow_3", (int) Math.round(px * gs), (int) Math.round(py * gs), (int) Math.round(pw * gs), (int) Math.round(ph * gs), (float) (u * gs));
        g.pose().popMatrix();

        // header: "Loading" and its moving dots (Bedrock: "Loading%1", the label re-centred as the dots grow)
        int dots = (int) ((now / 400L) % 4);
        ZText.draw(g, font, text("title", L.t("Loading") + "%1").replace("%1", ".".repeat(dots)), W / 2f, py + 13 * u, u, 0xFF4C4C4C, true, false);

        // body: a tip, or the last step's word; one block centred, its lines starting at the same place
        String m = mode();
        boolean creative = m.equalsIgnoreCase("CREATIVE");
        String body;
        if (last) body = creative ? text("creative", "Create") : m.equalsIgnoreCase("SURVIVAL") ? text("survival", "Survive") : text("letsGo", "Let's Go!");
        else {
            com.google.gson.JsonArray list = texts().has(creative ? "tipsCreative" : "tipsSurvival") ? texts().getAsJsonArray(creative ? "tipsCreative" : "tipsSurvival") : null;
            if (list == null || list.size() == 0) body = L.t(TIPS[Math.max(0, tip) % TIPS.length]);
            else {
                if (tip < 0 || tip >= list.size() || now - tipAt > TIP_MS || creative != tipCreative) {
                    int n; do { n = RANDOM.nextInt(list.size()); } while (n == tip && list.size() > 1);
                    tip = n; tipAt = now; tipCreative = creative;
                }
                body = list.get(tip).getAsString();
            }
        }
        float sc = ZText.crisp(u);
        List<String> lines = ZText.wrap(font, body, 270 * u, sc);
        float bw = 0;
        for (String l : lines) bw = Math.max(bw, font.width(l) * sc);
        float lx = W / 2f - bw / 2f;
        for (int i = 0; i < lines.size() && i < 4; i++) ZText.draw(g, font, lines.get(i), lx, py + 31 * u + i * 10 * u, u, 0xFFFFFFFF, false, false);

        // the bar (fancy_progress_loading_bars)
        if (!last) {
            int bx0 = Math.round(W / 2f - 125.1f * u), bx1 = Math.round(W / 2f + 125.1f * u), by = Math.round(py + ph - 24 * u), bh = Math.max(3, Math.round(5 * u));
            if (!bedrockBar(g, bx0, bx1, by, bh, shown / 100f, gs)) {
                g.pose().pushMatrix();
                g.pose().scale((float) (1 / gs), (float) (1 / gs));
                int X0 = (int) Math.round(bx0 * gs), X1 = (int) Math.round(bx1 * gs), Y0 = (int) Math.round(by * gs), BH = (int) Math.max(6, Math.round(bh * gs));
                int segs = 23; float pitch = (X1 - X0) / (float) segs;
                int gap = Math.max(1, Math.round(pitch * 0.07f)), lit = (int) Math.floor(shown / 100f * segs + 0.001f);
                for (int i = 0; i < segs; i++) cell(g, X0 + Math.round(i * pitch), Y0, X0 + Math.round((i + 1) * pitch) - gap, Y0 + BH, i < lit);
                g.pose().popMatrix();
            }
        }
        return true;
    }

    private static boolean tipCreative;
    private static long fullAt;

    private static int previewPct = -1;

    /** For Orevista's settings preview: the world loading screen at "percent", without its own background. */
    public static void preview(GuiGraphicsExtractor g, Screen screen, int percent) {
        if (percent < previewPct) { shown = 0f; fullAt = 0; tip = -1; }
        previewPct = percent;
        render(g, screen, 0, 0, 0f, null, null, percent, false);
    }

    public static void render(GuiGraphicsExtractor g, Screen screen, int mx, int my, float pt,
                              Component title, Component subtitle, int percent, boolean background) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (now - lastFrame > 1500L) { shown = 0f; tip = -1; mode = ""; modeAt = 0; fullAt = 0; }
        float dt = Math.min(0.25f, (now - lastFrame) / 1000f);
        lastFrame = now;
        int target = Math.max(0, Math.min(100, percent));
        shown += (target - shown) * (1f - (float) Math.exp(-6f * dt));
        // no jump to full: the bar fills smoothly up to the real progress, like Bedrock's
        // the last step ("Create"...) only once the real progress is complete and the full bar has been seen a moment.
        // The title can't tell: the world loading always passes "Loading terrain...", from the first frame
        if (target >= 100) { if (fullAt == 0) fullAt = now; } else fullAt = 0;
        boolean last = fullAt != 0 && now - fullAt > 350L && shown >= 98f;
        if (ZPrefs.bedrockLoading && bedrockScreen(g, screen, pt, title, last, background, now)) return;

        if (background) backdrop(g, screen, pt, 0x40000000);
        int W = g.guiWidth(), H = g.guiHeight();
        Font font = mc.font;

        // outer light gray panel (Bedrock "form" look)
        int px0 = Math.round(W * 0.2f), px1 = Math.round(W * 0.8f);
        int py0 = Math.round(H * 0.318f), py1 = Math.round(H * 0.683f);
        int sh = Math.max(2, Math.round(H * 0.008f));

        // logo: exactly as wide as the panel, sitting just above it (Bedrock)
        try {
            float logoH = ZPrefs.orevistaLogo ? 256f * 337f / 1024f : 51f;   // Orevista's art, or MINECRAFT + Java Edition
            float gap = H * 0.012f;
            float ls = Math.min((px1 - px0) / 256f, (py0 - gap - H * 0.015f) / logoH);
            g.pose().pushMatrix();
            g.pose().translate(W / 2f, py0 - gap - logoH * ls);
            g.pose().scale(ls, ls);
            ZPlay.orevistaLogo(g, 0, 0);
            g.pose().popMatrix();
        } catch (Throwable ignored) {}

        // the panel, drawn in real pixels like Bedrock's (measured): thin black edge, a white band twice as thick on the top and
        // left, a grey band at the bottom, and corners rounded by a staircase of three small steps
        int pb = py1 + sh;
        // the dark box's place: the panel is drawn around it, not under it, so the box shows the world through
        int bx0 = Math.round(W * 0.213f), bx1 = Math.round(W * 0.787f);
        int by0 = Math.round(H * 0.396f), by1 = Math.round(H * 0.657f);
        int[][] around = { { 0, 0, W, by0 }, { 0, by1, W, H }, { 0, by0, bx0, by1 }, { bx1, by0, W, by1 } };
        for (int[] r : around) {
            g.enableScissor(r[0], r[1], r[2], r[3]);
            double gs = ZText.guiScale();
            int X0 = (int) Math.round(px0 * gs), Y0 = (int) Math.round(py0 * gs), X1 = (int) Math.round(px1 * gs), Y1 = (int) Math.round(pb * gs);
            int k = Math.max(1, Math.round((Y1 - Y0) / 104f));
            g.pose().pushMatrix();
            g.pose().scale((float) (1 / gs), (float) (1 / gs));
            stepped(g, X0 - k, Y0 - k, X1 + k, Y1 + k, k, 3, 0xFF131313);       // black edge: 3 steps
            stepped(g, X0, Y0, X1, Y1, k, 2, 0xFF8B8B8B);                       // grey bottom band: 2 steps
            stepped(g, X0, Y0, X1, Y1 - 2 * k, k, 2, 0xFFF7F7F7);               // white top and left band: 2 steps
            stepped(g, X0 + 2 * k, Y0 + 2 * k, X1 - k, Y1 - 2 * k, k, 1, 0xFFC6C6C6);   // face: 1 step
            g.pose().popMatrix();
            g.disableScissor();
        }

        float ts = H / 288f;
        // title
        String t = title == null ? "" : title.getString().replaceAll("[.…\\s]+$", "");
        if (t.isEmpty() || t.toLowerCase().contains("terreno") || t.toLowerCase().contains("terrain")) t = L.t("Loading");
        int dots = (int) ((now / 450L) % 3) + 1;
        String tt = t + ".".repeat(dots);
        drawScaled(g, font, t + "...", tt, W / 2f, py0 + (H * 0.034f), ts, 0xFF4C4C4C, true);

        // inner dark box
        {   // Bedrock's box: a grey edge half a band thick, nearly opaque black inside
            double gs = ZText.guiScale();
            int X0 = (int) Math.round(bx0 * gs), Y0 = (int) Math.round(by0 * gs), X1 = (int) Math.round(bx1 * gs), Y1 = (int) Math.round(by1 * gs);
            int e = Math.max(1, (int) Math.round((pb - py0) * gs / 104.0));
            g.pose().pushMatrix();
            g.pose().scale((float) (1 / gs), (float) (1 / gs));
            // the grey edge as four strips: a filled grey box under the black would show through it and turn it grey
            g.fill(X0 - e, Y0 - e, X1 + e, Y0, 0xFF5A5A5A);
            g.fill(X0 - e, Y1, X1 + e, Y1 + e, 0xFF5A5A5A);
            g.fill(X0 - e, Y0, X0, Y1, 0xFF5A5A5A);
            g.fill(X1, Y0, X1 + e, Y1, 0xFF5A5A5A);
            g.fill(X0, Y0, X1, Y1, 0xC4000000);   // black, a little see-through like Bedrock
            g.pose().popMatrix();
        }

        // tip text
        if (tip < 0 || now - tipAt > TIP_MS) {
            int n; do { n = RANDOM.nextInt(TIPS.length); } while (n == tip && TIPS.length > 1);
            tip = n; tipAt = now;
        }
        String sub = subtitle == null ? "" : subtitle.getString();
        String body = sub.isEmpty() || sub.matches("\\d+%?") ? L.t(TIPS[tip]) : sub;
        float pad = W * 0.0125f;
        float maxW = (bx1 - bx0 - pad * 2) / ts;
        List<String> lines = wrap(font, body, maxW);
        float lh = H * 0.037f;
        float ly = by0 + H * 0.025f;
        for (int i = 0; i < lines.size() && i < 4; i++)
            drawScaled(g, font, null, lines.get(i), bx0 + pad, ly + i * lh, ts, 0xFFFFFFFF, false);

        // segmented progress bar
        int segs = 23;
        int barX0 = Math.round(W * 0.24f), barX1 = Math.round(W * 0.76f);
        int barY = Math.round(H * 0.598f), barH = Math.max(3, Math.round(H * 0.016f));   // Bedrock's bar is a bit thicker than 0.0122
        // Bedrock's world loading bar, measured from Bedrock itself: one thin bar of 23 cells split by thin dark lines.
        // Every cell has the same 10-row shading (dark edge, bright line in the middle); lit cells are lime green,
        // the rest dark green. Drawn in real screen pixels so the shading stays sharp at any GUI scale.
        double gs = ZText.guiScale();
        // Bedrock's own bar when its textures are there (progress_screen.json, "fancy_progress_loading_bars"): the empty
        // bar, the full one cut from the left at the progress, and the "nub" marks tiled on top, 5 UI units high
        if (bedrockBar(g, barX0, barX1, barY, barH, shown / 100f, gs)) return;
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        int X0 = (int) Math.round(barX0 * gs), X1 = (int) Math.round(barX1 * gs), Y0 = (int) Math.round(barY * gs), BH = (int) Math.max(6, Math.round(barH * gs));
        float pitch = (X1 - X0) / (float) segs;
        int gap = Math.max(1, Math.round(pitch * 0.07f));
        int lit = (int) Math.floor(shown / 100f * segs + 0.001f);
        for (int i = 0; i < segs; i++) {
            int sx0 = X0 + Math.round(i * pitch), sx1 = X0 + Math.round((i + 1) * pitch) - gap;
            cell(g, sx0, Y0, sx1, Y0 + BH, i < lit);
            if (i < segs - 1) g.fill(sx1, Y0 + 1, sx1 + gap, Y0 + BH - 1, 0xFF2A2C24);
        }
        g.pose().popMatrix();
    }

    private static boolean bedrockBar(GuiGraphicsExtractor g, int x0, int x1, int y, int h, float ratio, double gs) {
        ZBrUi.Tex empty = ZBrUi.get("experiencebarempty"), full = ZBrUi.get("experiencebarfull"), nub = ZBrUi.get("experiencenub");
        if (empty == null || full == null) return false;
        ratio = Math.max(0f, Math.min(1f, ratio));
        // in real pixels, one Bedrock UI unit = the bar's height / 5
        int X0 = (int) Math.round(x0 * gs), X1 = (int) Math.round(x1 * gs), Y0 = (int) Math.round(y * gs), BH = (int) Math.max(5, Math.round(h * gs));
        float unit = BH / 5f;
        g.pose().pushMatrix();
        g.pose().scale((float) (1 / gs), (float) (1 / gs));
        ZBrUi.nine(g, "experiencebarempty", X0, Y0, X1 - X0, BH, unit);
        g.pose().popMatrix();
        int cut = x0 + Math.round((x1 - x0) * ratio);
        if (cut > x0) {
            g.enableScissor(x0, y - 1, cut, y + h + 2);
            g.pose().pushMatrix();
            g.pose().scale((float) (1 / gs), (float) (1 / gs));
            ZBrUi.nine(g, "experiencebarfull", X0, Y0, X1 - X0, BH, unit);
            g.pose().popMatrix();
            g.disableScissor();
        }
        if (nub != null) {
            // tiled at its own size, across the bar minus 5 units on each side
            g.pose().pushMatrix();
            g.pose().scale((float) (1 / gs), (float) (1 / gs));
            int tw = Math.max(1, Math.round(nub.baseW() * unit)), nx0 = X0 + Math.round(5 * unit), nx1 = X1 - Math.round(5 * unit);
            for (int nx = nx0; nx < nx1; nx += tw) {
                int w = Math.min(tw, nx1 - nx);
                ZBrUi.part(g, nub, nx, Y0, w, BH, 0, 0, Math.max(1, Math.round(nub.w() * w / (float) tw)), nub.h());
            }
            g.pose().popMatrix();
        }
        return true;
    }

    /**
     * Light, flat background: one picture and a shade. No blur, no extra layers: these screens are drawn while the
     * game is busy (creating, loading or saving a world), so they must cost almost nothing to draw.
     */
    private static void backdrop(GuiGraphicsExtractor g, Screen screen, float pt, int shade) {
        int W = g.guiWidth(), H = g.guiHeight();
        // the last world's turning cube. The game draws the panorama before everything else on the screen, so nothing
        // opaque may go under it here (a dark fill used to cover it completely: a black loading screen)
        boolean cube = false;
        try { cube = ZLastWorld.drawCube(screen, g, pt); } catch (Throwable ignored) {}
        if (!cube) {
            g.fill(0, 0, W, H, 0xFF1E1E1F);
            try {
                if (!ZLastWorld.draw(g, W, H)) {   // else its picture; Bedrock's own picture until there is one
                    ZFriends.Tex t = ZFriends.asset("preset-Overworld");
                    if (t != null) ZPlay.drawCover(g, t.id(), 0, 0, W, H, t.w(), t.h());
                }
            } catch (Throwable ignored) {}
        }
        g.fill(0, 0, W, H, shade);
    }

    /** Bedrock's small "Loading..." window (leaving a world): light panel, dark box, text with moving dots, wave of bars. */
    public static void small(GuiGraphicsExtractor g, Screen screen, int mx, int my, float pt) {
        Minecraft mc = Minecraft.getInstance();
        int W = g.guiWidth(), H = g.guiHeight();
        // Bedrock: the world stays frozen behind the window (the picture taken when the pause menu opened), dimmed
        if (ZPrefs.quitGray) {
            if (ZQuitFrame.draw(g, W, H)) g.fill(0, 0, W, H, 0x80202020);
            else g.fill(0, 0, W, H, 0xFF1E1E1F);
        }
        else backdrop(g, screen, pt, 0x80000000);
        Font font = mc.font;
        long now = System.currentTimeMillis();
        int px0 = Math.round(W * 0.29f), px1 = Math.round(W * 0.711f), py0 = Math.round(H * 0.243f), py1 = Math.round(H * 0.755f);
        int sh = Math.max(2, Math.round(H * 0.006f));
        int bx0 = Math.round(W * 0.303f), bx1 = Math.round(W * 0.698f), by0 = Math.round(H * 0.322f), by1 = Math.round(H * 0.607f);
        if (ZPrefs.quitGray) {
            // the light window as always, but the box with "Loading..." is see-through black: the frozen world shows
            // through it (the window is drawn around the box, not under it)
            int hx0 = bx0 - 2, hy0 = by0 - 2, hx1 = bx1 + 2, hy1 = by1 + 2;
            holed(g, px0 - 2, py0 - 2, px1 + 2, py1 + sh + 2, hx0, hy0, hx1, hy1, 0xFF1E1E1E);
            holed(g, px0, py0, px1, py1 + sh, hx0, hy0, hx1, hy1, 0xFF8B8B8B);
            holed(g, px0, py0, px1, py1, hx0, hy0, hx1, hy1, 0xFFC6C6C6);
            g.fill(px0, py0, px1, py0 + 2, 0xFFEDEDED);
            g.fill(px0, py0, px0 + 2, py1, 0xFFEDEDED);
            holed(g, hx0, hy0, hx1, hy1, bx0, by0, bx1, by1, 0xFFE6E6E6);
            g.fill(bx0, by0, bx1, by1, 0xA0000000);
        } else {
            g.fill(px0 - 2, py0 - 2, px1 + 2, py1 + sh + 2, 0xFF1E1E1E);
            g.fill(px0, py0, px1, py1 + sh, 0xFF8B8B8B);
            g.fill(px0, py0, px1, py1, 0xFFC6C6C6);
            g.fill(px0, py0, px1, py0 + 2, 0xFFEDEDED);
            g.fill(px0, py0, px0 + 2, py1, 0xFFEDEDED);
            g.fill(bx0 - 2, by0 - 2, bx1 + 2, by1 + 2, 0xFFE6E6E6);
            g.fill(bx0, by0, bx1, by1, 0xF0202021);
        }
        float ts = H / 288f;
        int dots = (int) ((now / 450L) % 3) + 1;
        drawScaled(g, font, L.t("Loading..."), L.t("Loading") + ".".repeat(dots), W / 2f, H * 0.375f, ts, 0xFFFFFFFF, true);
        // the wave of bars
        int n = 12, bw = Math.max(2, Math.round(W * 0.0055f)), gap = Math.max(1, Math.round(W * 0.0045f)), maxH = Math.round(H * 0.03f);
        int total = n * bw + (n - 1) * gap, x = W / 2 - total / 2, base = Math.round(H * 0.565f);
        float phase = (now % 1400L) / 1400f * n;
        for (int i = 0; i < n; i++) {
            float d = (i - phase) % n; if (d < 0) d += n;
            float k = Math.max(0f, 1f - d / 5f);   // tall at the head of the wave, fading behind it
            int h = Math.max(Math.max(1, Math.round(H * 0.003f)), Math.round(maxH * k));
            g.fill(x + i * (bw + gap), base - h, x + i * (bw + gap) + bw, base, 0xFFE6E6E6);
        }
    }

    /** A rectangle with a hole in it (four strips around the hole). */
    private static void holed(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int hx0, int hy0, int hx1, int hy1, int c) {
        g.fill(x0, y0, x1, hy0, c);
        g.fill(x0, hy1, x1, y1, c);
        g.fill(x0, hy0, hx0, hy1, c);
        g.fill(hx1, hy0, x1, hy1, c);
    }

    private static void drawScaled(GuiGraphicsExtractor g, Font font, String measure, String s, float x, float y,
                                   float scale, int color, boolean centered) {
        try {
            g.pose().pushMatrix();
            float w = centered ? font.width(measure != null ? measure : s) * scale : 0f;
            g.pose().translate(x - w / 2f, y);
            g.pose().scale(scale, scale);
            g.text(font, s, 0, 0, color, false);
            g.pose().popMatrix();
        } catch (Throwable ignored) {}
    }

    private static List<String> wrap(Font font, String text, float maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String test = line.length() == 0 ? word : line + " " + word;
            if (font.width(test) > maxW && line.length() > 0) { out.add(line.toString()); line = new StringBuilder(word); }
            else line = new StringBuilder(test);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    /** Bedrock's cell shading, top to bottom (10 rows, sampled from Bedrock's loading screen). */
    private static final int[] LIT = { 0xFF3C5E21, 0xFF669835, 0xFF669A3C, 0xFF85C25B, 0xFFA1E365, 0xFFA1E167, 0xFF78AF51, 0xFF5B8B35, 0xFF5B832D, 0xFF324D1A };
    private static final int[] OFF = { 0xFF1B2618, 0xFF273923, 0xFF243722, 0xFF172F19, 0xFF172D17, 0xFF142B14, 0xFF1E3420, 0xFF2C412F, 0xFF2A3F2E, 0xFF1D2A1C };

    /** One cell: the 10 shading rows stretched to its height; the corner pixels are left out (slightly rounded). */
    private static void cell(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean on) {
        int[] rows = on ? LIT : OFF;
        int h = y1 - y0;
        for (int r = 0; r < rows.length; r++) {
            int ry0 = y0 + Math.round(r * h / (float) rows.length), ry1 = y0 + Math.round((r + 1) * h / (float) rows.length);
            if (ry1 <= ry0) continue;
            int inset = (r == 0 || r == rows.length - 1) ? 1 : 0;
            g.fill(x0 + inset, ry0, x1 - inset, ry1, rows[r]);
        }
    }
}
