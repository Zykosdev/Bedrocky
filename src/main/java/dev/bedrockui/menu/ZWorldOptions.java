package dev.bedrockui.menu;

import java.lang.reflect.Method;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Bedrock's world settings while playing ("Edit World" from inside the world, measured from Bedrock at 1456 x 819):
 * General (game modes, difficulty, hardcore), Advanced (seed, coordinates, days, the world rules, sleeping, respawn,
 * simulation distance) and Cheats (cheats, day cycle and the cheat rules). Everything is applied at once on the
 * world's own server, so it works in singleplayer without typing commands. Replaces Java's World Options screen.
 */
public class ZWorldOptions extends ZForm {
    private final Screen parent;
    private final Object server;   // the integrated server (singleplayer)
    private final Field respawn, tick;
    private boolean simOpen;

    private ZWorldOptions(Screen parent, Object server) {
        super(L.t("Edit World"));
        this.parent = parent;
        this.server = server;
        respawn = new Field(String.valueOf(intRule(GameRules.RESPAWN_RADIUS, 10)), 3, true, v -> setInt(GameRules.RESPAWN_RADIUS, v, 0, 128));
        tick = new Field(String.valueOf(intRule(GameRules.RANDOM_TICK_SPEED, 3)), 4, true, v -> setInt(GameRules.RANDOM_TICK_SPEED, v, 0, 4096));
    }

    /** Ours while playing in singleplayer, or null (then Java's screen stays). */
    public static Screen open(Screen parent) {
        Object s = singleplayer();
        return s == null ? null : new ZWorldOptions(parent, s);
    }

    /** For Java's World Options screen: ours instead, back to where Java's would go back to. */
    public static Screen replace(Screen java) {
        if (java == null || !ZPrefs.worldMenu || !java.getClass().getName().equals("net.minecraft.client.gui.screens.WorldOptionsScreen")) return null;
        Screen back = null;
        try { java.lang.reflect.Field f = java.getClass().getDeclaredField("lastScreen"); f.setAccessible(true); back = (Screen) f.get(java); } catch (Throwable ignored) {}
        return open(back);
    }

    static Object singleplayer() {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null) return null;
            return mc.getClass().getMethod("getSingleplayerServer").invoke(mc);
        } catch (Throwable t) { return null; }
    }

    @Override protected String title() { return L.t("EDIT WORLD"); }
    @Override public boolean isPauseScreen() { return true; }

    @Override
    protected void back() {
        commit();
        minecraft.gui.setScreen(parent);
    }

    // ---------- the world, on its server ----------

    private static Object call(Object o, String m, Object... a) {
        if (o == null) return null;
        for (Method k : o.getClass().getMethods())
            if (k.getName().equals(m) && k.getParameterCount() == a.length) {
                try { return k.invoke(o, a); } catch (Throwable t) { return null; }
            }
        return null;
    }

    /** Runs on the world's server thread (where the world may be changed). */
    private void onServer(Runnable r) {
        try { server.getClass().getMethod("execute", Runnable.class).invoke(server, r); }
        catch (Throwable t) { System.out.println("[Orevista/WorldOptions] " + t); }
    }

    private GameRules rules() { return (GameRules) call(server, "getGameRules"); }
    private boolean rule(GameRule<Boolean> r) { try { Boolean b = rules().get(r); return b != null && b; } catch (Throwable t) { return false; } }
    private int intRule(GameRule<Integer> r, int def) { try { Integer i = rules().get(r); return i == null ? def : i; } catch (Throwable t) { return def; } }
    private <T> void set(GameRule<T> r, T v) {
        onServer(() -> { try { rules().set(r, v, (net.minecraft.server.MinecraftServer) server); } catch (Throwable t) { System.out.println("[Orevista/WorldOptions] rule " + t); } });
    }
    private void flip(GameRule<Boolean> r) { set(r, !rule(r)); }
    private void setInt(GameRule<Integer> r, String v, int min, int max) {
        try { set(r, Math.max(min, Math.min(max, Integer.parseInt(v.trim())))); } catch (NumberFormatException e) { /* keep old */ }
    }

    private Object worldData() { return call(server, "getWorldData"); }
    private boolean hardcore() { return Boolean.TRUE.equals(call(server, "isHardcore")); }
    private boolean cheats() { return Boolean.TRUE.equals(call(worldData(), "isAllowCommands")); }
    private Difficulty difficulty() { Object d = call(worldData(), "getDifficulty"); return d instanceof Difficulty x ? x : Difficulty.NORMAL; }

    private static final String[] MODES = { "SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR" };

    private int ordinal(Object gameType) { return gameType instanceof Enum<?> e ? e.ordinal() : 0; }

    private Object gameType(int i) {
        try { return Class.forName("net.minecraft.world.level.GameType").getField(MODES[i]).get(null); } catch (Throwable t) { return null; }
    }

    private int worldMode() { return ordinal(call(server, "getDefaultGameType")); }

    private int personalMode() {
        try { return ordinal(minecraft.gameMode.getClass().getMethod("getPlayerMode").invoke(minecraft.gameMode)); } catch (Throwable t) { return worldMode(); }
    }

    /** A command run by the world itself (no cheats needed), like Bedrock changing its settings. */
    private void command(String cmd) {
        onServer(() -> {
            try {
                Object commands = server.getClass().getMethod("getCommands").invoke(server);
                Object src = server.getClass().getMethod("createCommandSourceStack").invoke(server);
                for (Method m : commands.getClass().getMethods())
                    if (m.getName().equals("performPrefixedCommand") && m.getParameterCount() == 2) { m.invoke(commands, src, cmd); return; }
            } catch (Throwable t) { System.out.println("[Orevista/WorldOptions] " + cmd + " " + t); }
        });
    }

    private void setWorldMode(int i) {
        Object gt = gameType(i);
        onServer(() -> call(server, "setDefaultGameType", gt));
    }

    private void setPersonalMode(int i) {
        Object nm = call(minecraft.player, "getScoreboardName");
        String name = nm == null ? "@a" : String.valueOf(nm);
        command("gamemode " + MODES[i].toLowerCase(java.util.Locale.ROOT) + " " + name);
    }

    private void setDifficulty(int i) {
        Difficulty d = Difficulty.values()[i];
        onServer(() -> call(server, "setDifficulty", d, true));
    }

    private void setCheats(boolean on) {
        onServer(() -> {
            Object r = call(server, "setWorldAllowCommands", on);
            if (r == null) call(worldData(), "setAllowCommands", on);
            try {   // the player gets (or loses) the right to use commands right away
                Object pl = server.getClass().getMethod("getPlayerList").invoke(server);
                for (Object p : (java.util.List<?>) pl.getClass().getMethod("getPlayers").invoke(pl))
                    call(pl, "sendPlayerPermissionLevel", p);
            } catch (Throwable ignored) {}
        });
    }

    // ---------- left column ----------

    private static final String[] CATS = { "General", "Advanced", "Cheats" };
    private static final String[] CAT_ASSETS = { "general-icon", "advanced-icon", "cheats-icon" };

    @Override
    protected void left(GuiGraphicsExtractor g) {
        int y0 = topH + 3 + Math.round(H * 0.012f) - Math.round(leftScroll), y = y0;
        int catH = Math.round(H * 0.089f);
        String[][] icons = { ZEdit.IC_GEAR, ZEdit.IC_ADV, ZCreate.IC_CHEATS };
        int[][] pals = { ZEdit.IC_GEAR_P, ZEdit.IC_ADV_P, ZCreate.IC_CHEATS_P };
        for (int i = 0; i < CATS.length; i++) {
            final int t = i;
            category(g, y, catH, L.t(CATS[i]), CAT_ASSETS[i], icons[i], pals[i], tab == i, () -> { if (tab != t) { commit(); tab = t; scroll = 0; simOpen = false; } });
            y += catH;
        }
        leftContentH = y - y0 + Math.round(H * 0.02f);
    }

    // ---------- right column ----------

    @Override
    protected int content(GuiGraphicsExtractor g, int y) {
        return switch (tab) { case 1 -> advanced(g, y); case 2 -> cheatsTab(g, y); default -> general(g, y); };
    }

    private int general(GuiGraphicsExtractor g, int y) {
        boolean hc = hardcore();
        int wm = worldMode();
        y += sp;
        y = label(g, L.t("Game mode"), y, hc ? 0xFFB0B0B0 : 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        y = segments(g, y, new String[] { L.t("Survival"), L.t("Creative"), L.t("Adventure") }, wm < 3 ? wm : -1, hc, this::setWorldMode);
        y += Math.round(sp * 0.5f);
        String[] modeDesc = {   // Bedrock's own texts
            ZBedrockFiles.t("Survive: gather resources, craft tools and face the monsters of a world waiting to be discovered."),
            ZBedrockFiles.t("Build and explore with every block and item. You can fly and nothing can hurt you."),
            ZBedrockFiles.t("Play maps made by others, following their creator's rules."),
            ZBedrockFiles.t("Pass through blocks and watch the world without touching anything.") };
        y = desc(g, modeDesc[Math.min(3, wm)], y, cx1 - cx0);
        y += Math.round(sp * 0.6f); sep(g, y); y += sepH;

        int pm = personalMode();
        y += sp;
        y = label(g, L.t("Personal game mode"), y, 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        y = segments(g, y, new String[] { L.t("Survival"), L.t("Creative"), L.t("Adventure"), L.t("Spectator") }, pm, false, this::setPersonalMode);
        y += Math.round(sp * 0.5f);
        y = desc(g, L.t("Only changes your game mode, not the world's"), y, cx1 - cx0);
        y += Math.round(sp * 0.6f); sep(g, y); y += sepH;

        Difficulty d = hc ? Difficulty.HARD : difficulty();
        y += sp;
        y = label(g, L.t("Difficulty"), y, hc ? 0xFFB0B0B0 : 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        y = segments(g, y, new String[] { L.t("Peaceful"), L.t("Easy"), L.t("Normal"), L.t("Hard") }, d.ordinal(), hc, this::setDifficulty);
        y += Math.round(sp * 0.5f);
        String[] dDesc = {   // Bedrock's own texts (options.difficulty.description.*)
            ZBedrockFiles.t("No monsters and only some neutral mobs. You never get hungry and health refills on its own."),
            ZBedrockFiles.t("Monsters appear but deal less damage. When hunger runs out, you lose health down to 5 hearts."),
            ZBedrockFiles.t("Monsters appear with normal damage. When hunger runs out, you lose health down to half a heart."),
            ZBedrockFiles.t("Monsters appear and deal more damage. When hunger runs out, you can lose all your health.") };
        y = desc(g, dDesc[d.ordinal()], y, cx1 - cx0);
        y += Math.round(sp * 0.6f); sep(g, y); y += sepH;

        // hardcore: chosen when the world was made, shown like Bedrock (grey, can't be switched)
        int tw = Math.round(W * 0.062f), th = Math.round(H * 0.052f);
        y += sp;
        int top = y;
        y = label(g, L.t("Hardcore"), y, 0xFFB0B0B0, cx1 - cx0 - tw - W * 0.04f);
        y += Math.round(lh * 0.45f);
        y = desc(g, L.t("You can't respawn if you die. Good luck! You'll need it."), y, cx1 - cx0 - tw - W * 0.04f);
        toggle(g, cx1 - tw, top + (y - top) / 2 - th / 2, tw, th, hc, true, true);
        y += Math.round(sp * 0.4f); sep(g, y);
        return y + sepH + sp;
    }

    private static final int[] SIM = { 5, 6, 8, 10, 12 };

    private Object simOption() {
        try {
            Object opts = minecraft.getClass().getField("options").get(minecraft);
            return opts.getClass().getMethod("simulationDistance").invoke(opts);
        } catch (Throwable t) { return null; }
    }

    private int simDistance() { Object v = call(simOption(), "get"); return v instanceof Integer i ? i : 8; }

    private void setSimDistance(int v) {
        try {
            Object oi = simOption();
            oi.getClass().getMethod("set", Object.class).invoke(oi, v);
            Object opts = minecraft.getClass().getField("options").get(minecraft);
            opts.getClass().getMethod("save").invoke(opts);
        } catch (Throwable t) { System.out.println("[Orevista/WorldOptions] sim " + t); }
    }

    private ZWorldExtras.Extras extras() { return ZWorldExtras.live(); }

    private int advanced(GuiGraphicsExtractor g, int y) {
        // seed (read only) + copy
        String seedText = "";
        try { seedText = String.valueOf(call(call(server, "overworld"), "getSeed")); } catch (Throwable ignored) {}
        final String seedV = seedText;
        y += sp;
        y = label(g, L.t("World seed"), y, 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        int fh = Math.round(H * 0.088f), bw = Math.round(W * 0.165f), gap = Math.round(W * 0.01f);
        g.fill(cx0, y, cx1 - bw - gap, y + fh, 0xFF1E1E1E);
        g.fill(cx0 + 2, y + 2, cx1 - bw - gap - 2, y + fh - 2, 0xFFA2A3A6);
        fit(g, seedV, cx0 + W * 0.014f, y + fh / 2f, cx1 - bw - gap - cx0 - W * 0.03f, ts, 0xFF5A5B5C, false);
        button(g, cx1 - bw, y, bw, fh, L.t("Copy Seed"), 0, () -> {
            try {
                Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
                kh.getClass().getMethod("setClipboard", String.class).invoke(kh, seedV);
                say(L.t("Seed copied"));
            } catch (Throwable ignored) {}
        });
        y += fh + Math.round(sp * 0.5f);
        y = desc(g, L.t("Guides the algorithm that magically creates your world"), y, cx1 - cx0);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;

        ZWorldExtras.Extras ex = extras();
        y = toggleRow(g, y, L.t("Show coordinates"), L.t("Shows your current location"), ex != null && ex.coords, ex == null,
            () -> { ex.coords = !ex.coords; ZWorldExtras.save(); });
        y = toggleRow(g, y, L.t("Show days played"), L.t("Shows the number of in-game days played"), ex != null && ex.days, ex == null,
            () -> { ex.days = !ex.days; ZWorldExtras.save(); });
        int fire = intRule(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, 128);
        y = toggleRow(g, y, L.t("Fire spreads"), L.t("Fire can spread between entities"), fire != 0, false,
            () -> set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, fire != 0 ? 0 : 128));
        y = toggleRow(g, y, L.t("TNT explodes"), L.t("The red box goes \"Boom\""), rule(GameRules.TNT_EXPLODES), false, () -> flip(GameRules.TNT_EXPLODES));
        y = toggleRow(g, y, L.t("Mob loot"), ZBedrockFiles.t("Mobs leave their items behind when they die"), rule(GameRules.MOB_DROPS), false, () -> flip(GameRules.MOB_DROPS));
        y = toggleRow(g, y, L.t("Natural regeneration"), ZBedrockFiles.t("Your health goes up or down depending on your hunger bar"), rule(GameRules.NATURAL_HEALTH_REGENERATION), false, () -> flip(GameRules.NATURAL_HEALTH_REGENERATION));
        y = toggleRow(g, y, L.t("Tile drops"), L.t("Blocks drop items when broken"), rule(GameRules.BLOCK_DROPS), false, () -> flip(GameRules.BLOCK_DROPS));

        // sleeping
        int p = intRule(GameRules.PLAYERS_SLEEPING_PERCENTAGE, 100);
        boolean sleep = p <= 100;
        y = toggleRow(g, y, L.t("Skip night by sleeping"), ZBedrockFiles.t("Sleeping in a bed at night skips to the morning"), sleep, false,
            () -> set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, sleep ? 101 : 100));
        y += sp;
        int rowTop = y;
        String pv = !sleep ? "—" : p >= 100 ? L.t("Everyone (100%)") : p <= 0 ? L.t("None (0%)") : p + "%";
        float pvw = font().width(pv) * ZText.crisp(ts);
        y = label(g, L.t("Required Sleeping Players"), y, sleep ? 0xFFFFFFFF : 0xFFB0B0B0, cx1 - cx0 - pvw - W * 0.02f);
        text(g, pv, cx1 - pvw, rowTop + lh / 2f, ts, 0xFFFFFFFF, false);
        y += Math.round(lh * 0.45f);
        y = desc(g, L.t("How many players need to be sleeping to skip the night?"), y, cx1 - cx0);
        y += Math.round(sp * 0.5f);
        int sh = Math.round(H * 0.06f);
        if (sleep) slider(g, cx0, y, cx1 - cx0, sh, Math.min(100, Math.max(0, p)) / 100.0, v -> set(GameRules.PLAYERS_SLEEPING_PERCENTAGE, (int) Math.round(v * 100)));
        else g.fill(cx0, y + sh / 2 - 2, cx1, y + sh / 2 + 2, 0xFF6E6F70);
        y += sh + sp; sep(g, y); y += sepH;

        y = toggleRow(g, y, L.t("Immediate respawn"), L.t("Skip the \"You Died!\" screen and respawn immediately"), rule(GameRules.IMMEDIATE_RESPAWN), false, () -> flip(GameRules.IMMEDIATE_RESPAWN));

        y += sp;
        y = label(g, L.t("Respawn radius"), y, 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        field(g, cx0, y, cx1 - cx0, fh, respawn, false, "10");
        y += fh + Math.round(sp * 0.5f);
        y = desc(g, L.t("When you die with no spawn point set, you respawn within this block radius (max. 128)"), y, cx1 - cx0);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;

        // simulation distance (dropdown)
        y += sp;
        y = label(g, L.t("Simulation distance"), y, 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        int cur = simDistance();
        button(g, cx0, y, cx1 - cx0, fh, "", 0, () -> simOpen = !simOpen);
        text(g, cur + L.t(" Pieces"), cx0 + W * 0.014f, y + (fh - Math.max(2, fh / 14)) / 2f, ts, 0xFF2B2B2B, false);
        y += fh;
        if (simOpen) {
            for (int v : SIM) {
                int ih = Math.round(H * 0.07f);
                boolean sel = v == cur, hov = over(cx0, y, cx1, y + ih);
                g.fill(cx0, y, cx1, y + ih, sel ? 0xFF3C8527 : hov ? 0xFF5A5B5C : 0xFF313233);
                text(g, v + L.t(" Pieces"), cx0 + W * 0.014f, y + ih / 2f, ts, 0xFFFFFFFF, false);
                final int vv = v;
                hit(cx0, y, cx1, y + ih, () -> { setSimDistance(vv); simOpen = false; });
                y += ih;
            }
        }
        y += Math.round(sp * 0.5f);
        int blocks = cur * 16;
        y = desc(g, L.t("The game loads and updates things within a range of ") + blocks + "x" + blocks + L.t(" blocks from the player"), y, cx1 - cx0);
        y += Math.round(sp * 0.4f); sep(g, y);
        return y + sepH + sp;
    }

    private int cheatsTab(GuiGraphicsExtractor g, int y) {
        boolean hc = hardcore(), on = cheats();
        y = toggleRow(g, y, L.t("Cheats"), hc ? L.t("Can't be turned on in hardcore mode") : L.t("Customize the game with cheat settings"), on, hc,
            () -> setCheats(!on));
        y += sp;
        y = heading(g, L.t("Cheat Settings"), y);
        y += Math.round(sp * 0.4f); sep(g, y); y += sepH;
        boolean off = !on;

        // day cycle: Normal / Always day / Lock time (Java: the time either runs or stands still)
        boolean runs = rule(GameRules.ADVANCE_TIME);
        ZWorldExtras.Extras ex = extras();
        int day = runs ? 0 : ex != null && ex.alwaysDay ? 1 : 2;
        y += sp;
        y = label(g, L.t("Daylight cycle"), y, off ? 0xFFB0B0B0 : 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        y = segments(g, y, new String[] { L.t("Normal"), L.t("Always day"), L.t("Lock time") }, day, off, i -> {
            if (ex != null) { ex.alwaysDay = i == 1; ZWorldExtras.save(); }
            if (i == 1) command("time set day");
            set(GameRules.ADVANCE_TIME, i == 0);
        });
        y += Math.round(sp * 0.5f);
        String[] dayDesc = {
            L.t("In-game time passes normally, from day to night"),
            L.t("It's always day; the sun doesn't move"),
            L.t("Time stops at the current hour") };
        y = desc(g, dayDesc[day], y, cx1 - cx0);
        y += Math.round(sp * 0.6f); sep(g, y); y += sepH;

        y = toggleRow(g, y, L.t("Keep inventory"), ZBedrockFiles.t("You lose nothing from your inventory when you die"), rule(GameRules.KEEP_INVENTORY), off, () -> flip(GameRules.KEEP_INVENTORY));
        y = toggleRow(g, y, L.t("Mob spawning"), L.t("Mobs spawn naturally"), rule(GameRules.SPAWN_MOBS), off, () -> flip(GameRules.SPAWN_MOBS));
        y = toggleRow(g, y, L.t("Mob griefing"), L.t("Mobs can move and destroy blocks in your world"), rule(GameRules.MOB_GRIEFING), off, () -> flip(GameRules.MOB_GRIEFING));
        y = toggleRow(g, y, L.t("Entities drop loot"), ZBedrockFiles.t("Paintings, boats and other non-mob entities drop their item when broken"), rule(GameRules.ENTITY_DROPS), off, () -> flip(GameRules.ENTITY_DROPS));
        y = toggleRow(g, y, L.t("Weather cycle"), L.t("The chance of getting rain, snow and thunderstorms"), rule(GameRules.ADVANCE_WEATHER), off, () -> flip(GameRules.ADVANCE_WEATHER));
        y = toggleRow(g, y, L.t("Command blocks"), L.t("Use commands to program these blocks"), rule(GameRules.COMMAND_BLOCKS_WORK), off, () -> flip(GameRules.COMMAND_BLOCKS_WORK));

        // random tick speed + reset
        int fh = Math.round(H * 0.088f), bw = Math.round(W * 0.165f), gap = Math.round(W * 0.01f);
        y += sp;
        y = label(g, L.t("Random tick speed"), y, off ? 0xFFB0B0B0 : 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        field(g, cx0, y, cx1 - cx0 - bw - gap, fh, tick, off, "3");
        button(g, cx1 - bw, y, bw, fh, L.t("Reset"), off ? 3 : 0, off ? null : () -> { tick.value = "3"; set(GameRules.RANDOM_TICK_SPEED, 3); });
        y += fh + Math.round(sp * 0.5f);
        y = desc(g, L.t("Affects the behavior of certain blocks, like how fast plants grow and decay (maximum 4096)"), y, cx1 - cx0);
        y += Math.round(sp * 0.4f); sep(g, y);
        return y + sepH + sp;
    }
}
