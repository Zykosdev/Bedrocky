package dev.bedrockui.menu;

import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;

/**
 * Bedrock's death camera (seen in Bedrock): the moment you die the camera leaves your eyes, glides back and up to a
 * third-person view looking down at your body while it falls, and stays there until you respawn. Your camera mode
 * and view angle come back as they were when you respawn.
 */
public final class ZDeathCam {
    private ZDeathCam() {}

    static final long GLIDE_MS = 4000;   // the slow drift away after switching to third person
    static final double EXTRA = 1.5;      // how much further it ends (blocks): stays close to the body
    static final float VIEW_PITCH = 22f;  // Bedrock: always from behind and a little above, wherever you were looking
    static final long PITCH_MS = 700;     // how long the view takes to level out to that angle
    private static boolean dead;
    private static long deadAt;
    private static Object savedCamera;
    private static float startPitch;
    private static Object deadPlayer;

    static void tick(Minecraft mc) {
        if (!ZPrefs.deathCam) { if (dead) restore(mc); return; }
        Object p = mc.player;
        boolean now = p != null && Boolean.TRUE.equals(call(p, "isDeadOrDying"));
        if (now && !dead) start(mc, p);
        else if (!now && dead) restore(mc);
    }

    private static void start(Minecraft mc, Object p) {
        dead = true;
        deadAt = System.currentTimeMillis();
        deadPlayer = p;
        baseDistance = -1;
        Object x = call(p, "getXRot");
        startPitch = x instanceof Float f ? f : 0f;
        frame();
        try {
            Object opts = mc.getClass().getField("options").get(mc);
            savedCamera = opts.getClass().getMethod("getCameraType").invoke(opts);
            Class<?> ct = Class.forName("net.minecraft.client.CameraType");
            opts.getClass().getMethod("setCameraType", ct).invoke(opts, ct.getField("THIRD_PERSON_BACK").get(null));
        } catch (Throwable t) { System.out.println("[Orevista/DeathCam] " + t); }
    }

    private static void restore(Minecraft mc) {
        dead = false;
        // back to the normal distance on the dead player and on the new one (it may have copied the far one)
        double d = baseDistance >= 0 ? baseDistance : defaultDistance();
        for (Object pl : new Object[] { deadPlayer, mc.player }) { if (pl == null) continue; Object inst = cameraAttr(pl); if (inst != null) call(inst, "setBaseValue", d); }
        baseDistance = -1;
        deadPlayer = null;
        if (savedCamera == null) return;
        try {
            Object opts = mc.getClass().getField("options").get(mc);
            opts.getClass().getMethod("setCameraType", Class.forName("net.minecraft.client.CameraType")).invoke(opts, savedCamera);
        } catch (Throwable ignored) {}
        savedCamera = null;
    }

    private static float progress() {
        float p = Math.min(1f, (System.currentTimeMillis() - deadAt) / (float) GLIDE_MS);
        return 1f - (1f - p) * (1f - p) * (1f - p);   // ease-out: keeps moving away, slower and slower until it stops
    }

    /**
     * Every frame while dead: moves the camera out through the player's own "camera_distance" attribute (Java's
     * third-person distance, 4 blocks), changed only on your screen, from almost 0 to its normal value.
     */
    public static void frame() {
        if (!dead || deadPlayer == null) return;
        float e = progress();
        Object inst = cameraAttr(deadPlayer);
        attrOk = inst != null;
        if (inst != null) {
            // start from the game's own default distance (4 blocks), never from the current value: the respawned
            // player copies the attributes of the dead one, so reading it would pile up a bit more on every death
            if (baseDistance < 0) baseDistance = defaultDistance();
            // third person at the normal distance at once, then it keeps drifting away slowly up to a limit
            call(inst, "setBaseValue", baseDistance + EXTRA * e);
        }
        // the view angle does not depend on where you were looking (looking at the ground no longer puts the camera
        // in the sky): it eases from your angle to a fixed one, from behind and slightly above
        float q = Math.min(1f, (System.currentTimeMillis() - deadAt) / (float) PITCH_MS);
        q = q * q * (3f - 2f * q);
        float pitch = startPitch + (VIEW_PITCH - startPitch) * q;
        call(deadPlayer, "setXRot", pitch);
        try { java.lang.reflect.Field f = field(deadPlayer.getClass(), "xRotO"); if (f != null) f.setFloat(deadPlayer, pitch); } catch (Throwable ignored) {}
    }

    private static double baseDistance = -1;
    private static boolean attrOk;

    /** For the camera mixin: only used when the attribute is not there (older games). */
    public static float mixinZoom() { return dead && !attrOk ? (float) (1 + EXTRA / 4.0 * progress()) : 1f; }

    private static double defaultDistance() {
        try {
            Object holder = Class.forName("net.minecraft.world.entity.ai.attributes.Attributes").getField("CAMERA_DISTANCE").get(null);
            Object attr = call(holder, "value");
            Object d = attr == null ? null : call(attr, "getDefaultValue");
            if (d instanceof Number n && n.doubleValue() > 0 && n.doubleValue() < 16) return n.doubleValue();
        } catch (Throwable ignored) {}
        return 4.0;
    }

    private static Object cameraAttr(Object player) {
        try {
            Object holder = Class.forName("net.minecraft.world.entity.ai.attributes.Attributes").getField("CAMERA_DISTANCE").get(null);
            for (Method m : player.getClass().getMethods())
                if (m.getName().equals("getAttribute") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(holder)) return m.invoke(player, holder);
        } catch (Throwable ignored) {}
        return null;
    }

    /**
     * Camera distance factor (0 = in your head, 1 = Java's normal third-person distance), asked by the camera every
     * frame; it also tilts the view down towards the body while gliding out.
     */
    public static float zoom() {
        if (!dead) return 1f;
        float e = progress();
        Object p = deadPlayer;
        if (p != null) {
            float pitch = startPitch + (VIEW_PITCH - startPitch) * e;
            call(p, "setXRot", pitch);
            try { java.lang.reflect.Field f = field(p.getClass(), "xRotO"); if (f != null) f.setFloat(p, pitch); } catch (Throwable ignored) {}
        }
        return Math.max(0.02f, e);
    }

    public static boolean active() { return dead; }

    private static java.lang.reflect.Field field(Class<?> c, String n) {
        for (Class<?> k = c; k != null; k = k.getSuperclass())
            try { java.lang.reflect.Field f = k.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) {}
        return null;
    }

    private static Object call(Object o, String name, Object... args) {
        try {
            for (Method m : o.getClass().getMethods()) if (m.getName().equals(name) && m.getParameterCount() == args.length) return m.invoke(o, args);
        } catch (Throwable ignored) {}
        return null;
    }
}
