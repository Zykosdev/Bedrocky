package dev.bedrockui.menu;

import java.lang.reflect.Method;

/** Bedrock's "random.click" (Java ui.button.click) for buttons we draw ourselves. */
final class ZSound {
    private ZSound() {}
    private static Method forUi, play, mgr;
    private static Object click;
    private static boolean tried;
    private static long last;

    static void click() {
        if (!ZPrefs.sounds) return;
        long now = System.currentTimeMillis();
        if (now - last < 40) return;   // one click per press, even if two handlers fire
        last = now;
        try {
            if (!tried) {
                tried = true;
                click = Class.forName("net.minecraft.sounds.SoundEvents").getField("UI_BUTTON_CLICK").get(null);
                Class<?> holder = Class.forName("net.minecraft.core.Holder");
                forUi = Class.forName("net.minecraft.client.resources.sounds.SimpleSoundInstance").getMethod("forUI", holder, float.class);
                mgr = net.minecraft.client.Minecraft.class.getMethod("getSoundManager");
                Class<?> inst = Class.forName("net.minecraft.client.resources.sounds.SoundInstance");
                play = Class.forName("net.minecraft.client.sounds.SoundManager").getMethod("play", inst);
            }
            if (forUi == null) return;
            Object sm = mgr.invoke(net.minecraft.client.Minecraft.getInstance());
            play.invoke(sm, forUi.invoke(null, click, 1.0f));
        } catch (Throwable t) { forUi = null; System.out.println("[Orevista] click sound " + t); }
    }

    /** Bedrock plays random.chestopen when the Social drawer slides in. */
    static void chestOpen() {
        try {
            Object ev = Class.forName("net.minecraft.sounds.SoundEvents").getField("CHEST_OPEN").get(null);
            Class<?> se = Class.forName("net.minecraft.sounds.SoundEvent");
            Object inst = Class.forName("net.minecraft.client.resources.sounds.SimpleSoundInstance")
                .getMethod("forUI", se, float.class, float.class).invoke(null, ev, 1.0f, 0.5f);
            Object sm = net.minecraft.client.Minecraft.class.getMethod("getSoundManager").invoke(net.minecraft.client.Minecraft.getInstance());
            Class<?> si = Class.forName("net.minecraft.client.resources.sounds.SoundInstance");
            Class.forName("net.minecraft.client.sounds.SoundManager").getMethod("play", si).invoke(sm, inst);
        } catch (Throwable t) { System.out.println("[Orevista] chest sound " + t); }
    }
}
