package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;

/**
 * Bedrock's armor stands: always with arms, and crouch + use cycles their 13 poses (pose_index 0..12 of Bedrock's
 * controller.animation.armor_stand.pose, angles from its animations/armor_stand.animation.json; they are the same
 * degrees as Java's Pose NBT: Bedrock's default_pose is exactly Java's default).
 * In your own world (the integrated server) the stands really change (saved in the world, everyone sees them);
 * on other servers the arms are only drawn on your side and the poses are left alone.
 * Off (ZPrefs.armorStandBedrock): Java's armor stands, and the arms Orevista gave are taken back.
 */
public final class ZArmorStand {
    private ZArmorStand() {}

    static final String[] NAMES = { "default", "none", "solemn", "athena", "brandish", "honor", "entertain", "salute", "riposte", "zombie", "cancan_a", "cancan_b", "hero" };
    /** Per pose: head, body, left arm, right arm, left leg, right leg (x, y, z degrees). */
    static final float[][][] POSES = {
        { { 0, 0, 0 }, { 0, 0, 0 }, { -10, 0, -10 }, { -15, 0, 10 }, { -1, 0, -1 }, { 1, 0, 1 } },         // default
        { { 0, 0, 0 }, { 0, 0, 0 }, { 0, 0, 0 }, { 0, 0, 0 }, { 0, 0, 0 }, { 0, 0, 0 } },                   // none
        { { 15, 0, 0 }, { 0, 0, 2 }, { -30, 15, 15 }, { -60, -20, -10 }, { -1, 0, -1 }, { 1, 0, 1 } },      // solemn
        { { -5, 0, 0 }, { 0, 0, 2 }, { 10, 0, -5 }, { -60, 20, -10 }, { -3, -3, -3 }, { 3, 3, 3 } },        // athena
        { { -15, 0, 0 }, { 0, 0, -2 }, { 20, 0, -10 }, { -110, 50, 0 }, { 5, -3, -3 }, { -5, 3, 3 } },      // brandish
        { { -15, 0, 0 }, { 0, 0, 0 }, { -110, 35, 0 }, { -110, -35, 0 }, { 5, -3, -3 }, { -5, 3, 3 } },     // honor
        { { -15, 0, 0 }, { 0, 0, 0 }, { -110, -35, 0 }, { -110, 35, 0 }, { 5, -3, -3 }, { -5, 3, 3 } },     // entertain
        { { 0, 0, 0 }, { 0, 0, 0 }, { 10, 0, -5 }, { -70, -40, 0 }, { -1, 0, -1 }, { 1, 0, 1 } },           // salute
        { { 16, 20, 0 }, { 0, 0, 0 }, { 4, 8, 237 }, { 246, 0, 89 }, { -14, -18, -16 }, { 8, 20, 4 } },     // riposte
        { { -10, 0, -5 }, { 0, 0, 0 }, { -105, 0, 0 }, { -100, 0, 0 }, { 7, 0, 0 }, { -46, 0, 0 } },        // zombie
        { { -5, 18, 0 }, { 0, 22, 0 }, { 8, 0, -114 }, { 0, 84, 111 }, { -111, 55, 0 }, { 0, 23, -13 } },   // cancan_a
        { { -10, -20, 0 }, { 0, -18, 0 }, { 0, 0, -112 }, { 8, 90, 111 }, { 0, 0, 13 }, { -119, -42, 0 } }, // cancan_b
        { { -4, 67, 0 }, { 0, 8, 0 }, { 16, 32, -8 }, { -99, 63, 0 }, { 0, -75, -8 }, { 4, 63, 8 } },       // hero
    };
    private static final String[] KEYS = { "Head", "Body", "LeftArm", "RightArm", "LeftLeg", "RightLeg" };

    // ---- Orevista's settings preview: a stand made only for the picture (it needs a world) ----
    private static Object pvBedrock, pvJava, pvLevel;

    /** The preview's stand: Bedrock's with arms going through the 13 poses (smoothly), or Java's: no arms, standing still. */
    public static Object previewStand(boolean bedrock, long now) {
        try {
            Minecraft mc = Minecraft.getInstance();
            Object level = mc.getClass().getField("level").get(mc);
            if (level == null) return null;
            if (level != pvLevel) { pvBedrock = pvJava = null; pvLevel = level; }
            Object st = bedrock ? pvBedrock : pvJava;
            if (st == null) {
                Class<?> as = Class.forName("net.minecraft.world.entity.decoration.ArmorStand");
                for (java.lang.reflect.Constructor<?> c : as.getConstructors())
                    if (c.getParameterCount() == 4 && c.getParameterTypes()[1] == double.class) { st = c.newInstance(level, 0d, 0d, 0d); break; }
                if (st == null) return null;
                call(st, "setId", bedrock ? -0x0E0F : -0x0E10);
                call(st, "setShowArms", bedrock);
                write(st, POSES[0]);
                if (bedrock) pvBedrock = st; else pvJava = st;
            }
            if (bedrock) {   // a new pose every 1.6 s, moving into it in 300 ms like when you change it in the world
                int p = (int) ((now / 1600L) % POSES.length), q = (p + POSES.length - 1) % POSES.length;
                float t = Math.min(1f, (now % 1600L) / 300f), e = t * t * (3 - 2 * t);
                float[][] v = new float[6][3];
                for (int i = 0; i < 6; i++) for (int k = 0; k < 3; k++) {
                    float a = POSES[q][i][k], b = POSES[p][i][k], d = ((b - a) % 360 + 540) % 360 - 180;
                    v[i][k] = a + d * e;
                }
                write(st, v);
            }
            return st;
        } catch (Throwable t) { return null; }
    }

    /** The name of the pose the preview shows now ("Pose 3 of 13: athena"). */
    public static String previewPoseName(long now) {
        int p = (int) ((now / 1600L) % POSES.length);
        return (p + 1) + " / " + POSES.length + " · " + NAMES[p];
    }

    private static final Map<String, Integer> pose = new HashMap<>();
    private static final Set<Integer> armed = new HashSet<>();   // stands given arms on our side only (other servers)
    private static int ticks;
    private static long lastPose; private static Object lastTarget;
    private static boolean wasOn = true;

    private static Object server(Minecraft mc) {
        try { return mc.getClass().getMethod("getSingleplayerServer").invoke(mc); } catch (Throwable t) { return null; }
    }

    private static Object call(Object o, String name, Object... args) {
        if (o == null) return null;
        for (Method m : o.getClass().getMethods())
            if (m.getName().equals(name) && m.getParameterCount() == args.length)
                try { return m.invoke(o, args); } catch (Throwable ignored) {}
        return null;
    }

    private static Object field(Object o, String n) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass())
            try { java.lang.reflect.Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (Throwable ignored) {}
        return null;
    }

    private static boolean isStand(Object e) {
        for (Class<?> c = e == null ? null : e.getClass(); c != null; c = c.getSuperclass())
            if (c.getSimpleName().equals("ArmorStand")) return true;
        return false;
    }

    /** Runs a command on your world's server without any chat feedback. */
    private static void run(Object server, String... cmds) {
        try {
            Runnable r = () -> {
                try {
                    Object commands = call(server, "getCommands");
                    Object src = call(server, "createCommandSourceStack");
                    Object quiet = call(src, "withSuppressedOutput");
                    if (quiet != null) src = quiet;
                    Method perf = null;
                    for (Method m : commands.getClass().getMethods())
                        if (m.getName().equals("performPrefixedCommand") && m.getParameterCount() == 2) { perf = m; break; }
                    if (perf != null) for (String c : cmds) perf.invoke(commands, src, c);
                } catch (Throwable t) { System.out.println("[Orevista/ArmorStand] " + t); }
            };
            server.getClass().getMethod("execute", Runnable.class).invoke(server, r);
        } catch (Throwable t) { System.out.println("[Orevista/ArmorStand] " + t); }
    }

    private static final String SEL = "@e[type=minecraft:armor_stand";

    public static void tick(Minecraft mc) {
        Object level = field(mc, "level");
        if (mc.player == null || level == null) { pose.clear(); armed.clear(); return; }
        boolean on = ZPrefs.armorStandBedrock;
        frame("tick");   // also here, in case the per-frame hook is missing in this version
        Object server = server(mc);
        if (server != null) {
            if (++ticks % 20 != 0 && on == wasOn) return;
            wasOn = on;
            if (on) run(server,
                "tag " + SEL + ",nbt={ShowArms:0b},nbt=!{Marker:1b}] add orevista_arms",
                "execute as " + SEL + ",tag=orevista_arms,nbt={ShowArms:0b}] run data merge entity @s {ShowArms:1b}");
            else run(server,
                "execute as " + SEL + ",tag=orevista_arms] run data merge entity @s {ShowArms:0b}",
                "tag " + SEL + ",tag=orevista_arms] remove orevista_arms");
            return;
        }
        // another server: draw the arms on our side only
        try {
            Object all = call(level, "entitiesForRendering");
            if (!(all instanceof Iterable<?> it)) return;
            for (Object e : it) {
                if (!isStand(e)) continue;
                int id = (Integer) call(e, "getId");
                boolean arms = Boolean.TRUE.equals(call(e, "showArms")) || Boolean.TRUE.equals(call(e, "isShowArms"));
                if (on && !arms && !Boolean.TRUE.equals(call(e, "isMarker"))) { call(e, "setShowArms", true); armed.add(id); }
                else if (!on && armed.remove(id)) call(e, "setShowArms", false);
            }
        } catch (Throwable ignored) {}
    }

    // ---------------- smooth pose changes ----------------
    // Java snaps a stand into its new pose; Bedrock blends into it. Every frame each stand's six joints are eased from
    // what was shown towards the pose the game has for it (from the server), shortest way round, like Bedrock's
    // blend_via_shortest_path; what is drawn is what we write back into the stand on our side.
    static final String[] GETS = { "getHeadPose", "getBodyPose", "getLeftArmPose", "getRightArmPose", "getLeftLegPose", "getRightLegPose" };
    static final String[] SETS = { "setHeadPose", "setBodyPose", "setLeftArmPose", "setRightArmPose", "setLeftLegPose", "setRightLegPose" };
    static final long BLEND_MS = 300;

    private static final class Blend { float[][] from, to, shown; long start; }
    private static final Map<Object, Blend> blends = new java.util.WeakHashMap<>();
    private static java.lang.reflect.Constructor<?> rotC;
    private static long lastFrameCheck;

    private static float[] rot(Object r) {
        if (r == null) return null;
        Object x = call(r, "x"), y = call(r, "y"), z = call(r, "z");
        if (x == null) { x = call(r, "getX"); y = call(r, "getY"); z = call(r, "getZ"); }
        if (!(x instanceof Float) || !(y instanceof Float) || !(z instanceof Float)) return null;
        return new float[] { (Float) x, (Float) y, (Float) z };
    }

    private static float[][] read(Object e) {
        float[][] out = new float[6][];
        for (int i = 0; i < 6; i++) { out[i] = rot(call(e, GETS[i])); if (out[i] == null) return null; }
        return out;
    }

    private static void write(Object e, float[][] v) {
        try {
            for (int i = 0; i < 6; i++) {
                Object r = null;
                if (rotC == null) {
                    Object cur = call(e, GETS[i]);
                    if (cur != null) { rotC = cur.getClass().getConstructor(float.class, float.class, float.class); }
                }
                if (rotC != null) r = rotC.newInstance(v[i][0], v[i][1], v[i][2]);
                if (r != null) call(e, SETS[i], r);
            }
        } catch (Throwable ignored) {}
    }

    private static boolean same(float[][] a, float[][] b) {
        for (int i = 0; i < 6; i++) for (int k = 0; k < 3; k++) if (Math.abs(((a[i][k] - b[i][k]) % 360 + 540) % 360 - 180) > 0.01f) return false;
        return true;
    }

    private static boolean setOnServer(Object server, Object uuid, int p) {
        try {
            Object levels = call(server, "getAllLevels");
            if (!(levels instanceof Iterable<?> it)) return false;
            for (Object lv : it) {
                Object e = null;
                for (Method m : lv.getClass().getMethods())
                    if (m.getName().equals("getEntity") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == java.util.UUID.class) { e = m.invoke(lv, uuid); break; }
                if (e == null || !isStand(e)) continue;
                call(e, "setShowArms", true);
                write(e, POSES[p]);
                float[][] now = read(e);
                return now != null && same(now, POSES[p]);
            }
        } catch (Throwable t) { System.out.println("[Orevista/ArmorStand] " + t); }
        return false;
    }

    /** Which of Bedrock's poses a stand is in (-1: none of them). */
    static int poseOf(Object e) {
        Blend b = blends.get(e);
        float[][] v = b != null ? b.to : read(e);
        if (v == null) return -1;
        for (int p = 0; p < POSES.length; p++) {
            boolean ok = true;
            for (int i = 0; i < 6 && ok; i++) for (int k = 0; k < 3; k++) if (Math.abs(((v[i][k] - POSES[p][i][k]) % 360 + 540) % 360 - 180) > 0.5f) { ok = false; break; }
            if (ok) return p;
        }
        return -1;
    }

    /** Called before each frame is drawn. */
    private static final Set<String> hooks = new HashSet<>();

    /** Called before each frame is drawn, when a stand's data arrives, and every tick; src says from where (logged once). */
    public static void frame(String src) {
        if (hooks.add(src)) System.out.println("[Orevista/ArmorStand] smooth poses from " + src);
        frame();
    }

    public static void frame() {
        if (!ZPrefs.armorStandBedrock) { blends.clear(); return; }
        try {
            Minecraft mc = Minecraft.getInstance();
            Object level = mc == null ? null : field(mc, "level");
            if (level == null) { blends.clear(); return; }
            Object all = call(level, "entitiesForRendering");
            if (!(all instanceof Iterable<?> it)) return;
            long now = System.currentTimeMillis();
            for (Object e : it) {
                if (!isStand(e)) continue;
                float[][] cur = read(e);
                if (cur == null) continue;
                Blend b = blends.get(e);
                if (b == null) { b = new Blend(); b.from = b.to = b.shown = cur; b.start = 0; blends.put(e, b); continue; }
                if (!same(cur, b.shown)) {   // the game changed it: a new pose to blend into, from what was on screen
                    b.from = b.shown; b.to = cur; b.start = now;
                }
                if (b.start == 0) continue;
                float p = Math.min(1f, (now - b.start) / (float) BLEND_MS);
                float t = p * p * (3 - 2 * p);   // eases in and out, like a body moving
                float[][] v = new float[6][3];
                for (int i = 0; i < 6; i++) for (int k = 0; k < 3; k++) {
                    float d = ((b.to[i][k] - b.from[i][k]) % 360 + 540) % 360 - 180;   // shortest way round
                    v[i][k] = p >= 1f ? b.to[i][k] : b.from[i][k] + d * t;
                }
                if (p >= 1f) b.start = 0;
                b.shown = v;
                write(e, v);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Crouch + use on an armor stand (called before Java's own interaction): in your world, the next Bedrock pose,
     * and Java's interaction (taking or putting items) is skipped. Returns the result to answer with, or null for Java's.
     */
    public static Object interact() {
        try {
            if (!ZPrefs.armorStandBedrock) return null;
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.player == null || !Boolean.TRUE.equals(call(mc.player, "isShiftKeyDown"))) return null;
            Object server = server(mc);
            if (server == null) return null;
            Object entity = call(field(mc, "hitResult"), "getEntity");
            if (!isStand(entity)) return null;
            Object ok = Class.forName("net.minecraft.world.InteractionResult").getField("SUCCESS").get(null);
            long now = System.currentTimeMillis();
            if (entity == lastTarget && now - lastPose < 150) return ok;   // interactAt + interact: one click, one pose
            lastTarget = entity; lastPose = now;
            String uuid = String.valueOf(call(entity, "getUUID"));
            int cur = pose.getOrDefault(uuid, -1);
            if (cur < 0) cur = poseOf(entity);
            int next = (Math.max(cur, 0) + 1) % POSES.length;
            pose.put(uuid, next);
            StringBuilder nbt = new StringBuilder("{ShowArms:1b,Pose:{");
            for (int i = 0; i < KEYS.length; i++) {
                float[] r = POSES[next][i];
                if (i > 0) nbt.append(',');
                nbt.append(KEYS[i]).append(":[").append(r[0]).append("f,").append(r[1]).append("f,").append(r[2]).append("f]");
            }
            nbt.append("}}");
            Object id = call(entity, "getUUID");
            final int np = next;
            // set on your world's stand directly: "data merge" reloads the whole stand (it blinked)
            server.getClass().getMethod("execute", Runnable.class).invoke(server, (Runnable) () -> {
                if (!setOnServer(server, id, np)) run(server, "data merge entity " + uuid + " " + nbt);
            });
            try { call(mc.player, "swing", Class.forName("net.minecraft.world.InteractionHand").getField("MAIN_HAND").get(null)); } catch (Throwable ignored) {}
            return ok;
        } catch (Throwable t) { System.out.println("[Orevista/ArmorStand] " + t); return null; }
    }
}
