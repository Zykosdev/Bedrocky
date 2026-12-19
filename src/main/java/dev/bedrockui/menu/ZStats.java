package dev.bedrockui.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;

/**
 * Your Java statistics, as complete as Java allows (Java keeps them per world, not per account):
 *  - every single-player world on this PC: this instance, all other Prism instances and the official launcher;
 *  - servers and Realms: the server's own numbers for you, saved while you play there (from when you install this).
 * Values: { play ticks, blocks mined, mobs killed, blocks travelled }.
 */
final class ZStats {
    private ZStats() {}

    private static final File SERVERS = new File("config", "orevista_server_stats.json");
    static volatile long[] total;
    static volatile long at;
    static volatile int worlds, servers;

    // ---------------- totals ----------------

    static void load(String uuid) {
        if (total != null && System.currentTimeMillis() - at < 30_000) return;
        Thread t = new Thread(() -> {
            long[] sum = new long[4];
            Set<String> seen = new HashSet<>();
            int w = 0;
            for (File saves : saveFolders()) {
                File[] list = saves.listFiles(File::isDirectory);
                if (list == null) continue;
                for (File world : list) {
                    boolean counted = false;
                    for (String sub : new String[] { "players/stats", "stats" }) {
                        File[] fs = new File(world, sub).listFiles((d, n) -> n.endsWith(".json") && (uuid == null || n.startsWith(uuid)));
                        if (fs == null) continue;
                        for (File f : fs) {
                            try {
                                byte[] data = Files.readAllBytes(f.toPath());
                                if (!seen.add(hash(data))) continue;          // a copied world is only counted once
                                add(sum, JsonParser.parseString(new String(data, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("stats"));
                                counted = true;
                            } catch (Throwable ignored) {}
                        }
                    }
                    if (counted) w++;
                }
            }
            int sv = 0;
            JsonObject srv = readServers();
            for (Map.Entry<String, JsonElement> e : srv.entrySet()) {
                JsonArray a = e.getValue().getAsJsonArray();
                for (int i = 0; i < 4 && i < a.size(); i++) sum[i] += a.get(i).getAsLong();
                sv++;
            }
            total = sum; worlds = w; servers = sv;
            at = System.currentTimeMillis();
        }, "Orevista stats");
        t.setDaemon(true);
        t.start();
    }

    private static String hash(byte[] d) {
        try { return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(d)); } catch (Throwable t) { return String.valueOf(java.util.Arrays.hashCode(d)); }
    }

    private static void add(long[] sum, JsonObject o) {
        if (o == null) return;
        JsonObject custom = o.getAsJsonObject("minecraft:custom");
        if (custom != null) for (Map.Entry<String, JsonElement> e : custom.entrySet()) {
            String k = e.getKey();
            if (k.equals("minecraft:play_time") || k.equals("minecraft:play_one_minute")) sum[0] += e.getValue().getAsLong();
            else if (k.endsWith("_one_cm")) sum[3] += e.getValue().getAsLong() / 100;
        }
        sum[1] += total(o.getAsJsonObject("minecraft:mined"));
        sum[2] += total(o.getAsJsonObject("minecraft:killed"));
    }

    private static long total(JsonObject o) {
        long s = 0;
        if (o != null) for (Map.Entry<String, JsonElement> e : o.entrySet()) try { s += e.getValue().getAsLong(); } catch (Throwable ignored) {}
        return s;
    }

    /** saves folders: this instance, every other Prism instance, the official launcher. */
    static List<File> saveFolders() {
        List<File> l = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        try {
            File game = new File(".").getCanonicalFile();
            addSaves(l, seen, new File(game, "saves"));
            File instances = game.getParentFile() == null ? null : game.getParentFile().getParentFile();
            if (instances != null && instances.isDirectory()) {
                File[] ins = instances.listFiles(File::isDirectory);
                if (ins != null) for (File i : ins) {
                    addSaves(l, seen, new File(i, "minecraft/saves"));
                    addSaves(l, seen, new File(i, ".minecraft/saves"));
                }
            }
            String appdata = System.getenv("APPDATA");
            if (appdata != null) addSaves(l, seen, new File(appdata, ".minecraft/saves"));
            addSaves(l, seen, new File(System.getProperty("user.home"), ".minecraft/saves"));
            addSaves(l, seen, new File(System.getProperty("user.home"), "Library/Application Support/minecraft/saves"));
        } catch (Throwable ignored) {}
        return l;
    }

    private static void addSaves(List<File> l, Set<String> seen, File f) {
        try { if (f.isDirectory() && seen.add(f.getCanonicalPath())) l.add(f); } catch (Throwable ignored) {}
    }

    // ---------------- servers and Realms (live) ----------------

    private static JsonObject readServers() {
        try { return JsonParser.parseString(Files.readString(SERVERS.toPath())).getAsJsonObject(); } catch (Throwable t) { return new JsonObject(); }
    }

    private static int ticks;
    private static Object statCustom, statMined, statKilled;
    private static Field mapField;

    /** Client tick: on a server, ask it for your stats every few minutes and keep its numbers for that server. */
    static void tick(Minecraft mc) {
        try {
            if (mc.player == null || (Boolean) mc.getClass().getMethod("hasSingleplayerServer").invoke(mc)) { ticks = 0; return; }
            ticks++;
            if (ticks == 100 || ticks % 6000 == 0) requestStats(mc);
            if (ticks % 200 == 0) snapshot(mc);
        } catch (Throwable ignored) {}
    }

    private static void requestStats(Minecraft mc) throws Exception {
        Class<?> act = Class.forName("net.minecraft.network.protocol.game.ServerboundClientCommandPacket$Action");
        Object packet = Class.forName("net.minecraft.network.protocol.game.ServerboundClientCommandPacket").getConstructor(act).newInstance(act.getField("REQUEST_STATS").get(null));
        Object conn = mc.getClass().getMethod("getConnection").invoke(mc);
        for (Method m : conn.getClass().getMethods())
            if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(packet)) { m.invoke(conn, packet); return; }
    }

    private static void snapshot(Minecraft mc) throws Exception {
        Object stats = mc.player.getClass().getMethod("getStats").invoke(mc.player);
        if (mapField == null) {
            mapField = Class.forName("net.minecraft.stats.StatsCounter").getDeclaredField("stats");
            mapField.setAccessible(true);
            Class<?> s = Class.forName("net.minecraft.stats.Stats");
            statCustom = s.getField("CUSTOM").get(null);
            statMined = s.getField("BLOCK_MINED").get(null);
            statKilled = s.getField("ENTITY_KILLED").get(null);
        }
        Map<?, ?> map = (Map<?, ?>) mapField.get(stats);
        long play = 0, mined = 0, killed = 0, cm = 0;
        for (Map.Entry<?, ?> e : map.entrySet()) {
            Object stat = e.getKey();
            long v = ((Number) e.getValue()).longValue();
            Object type = stat.getClass().getMethod("getType").invoke(stat);
            if (type == statMined) mined += v;
            else if (type == statKilled) killed += v;
            else if (type == statCustom) {
                String id = String.valueOf(stat.getClass().getMethod("getValue").invoke(stat));
                if (id.endsWith("play_time") || id.endsWith("play_one_minute")) play += v;
                else if (id.endsWith("_one_cm")) cm += v;
            }
        }
        if (play <= 0) return;   // the server has not answered yet
        Object sd = mc.getClass().getMethod("getCurrentServer").invoke(mc);
        String key = L.t("server");
        if (sd != null) try { key = String.valueOf(sd.getClass().getField("ip").get(sd)); } catch (Throwable t) { key = String.valueOf(sd.getClass().getField("name").get(sd)); }
        JsonObject all = readServers();
        JsonArray a = new JsonArray();
        a.add(play); a.add(mined); a.add(killed); a.add(cm / 100);
        all.add(key.toLowerCase(), a);
        try { SERVERS.getParentFile().mkdirs(); Files.writeString(SERVERS.toPath(), all.toString()); } catch (Throwable ignored) {}
        at = 0;   // totals change: recount next time the profile opens
    }
}
