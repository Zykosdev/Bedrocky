package dev.bedrockui.menu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Bedrock Edition menus: title, Play, Realms, servers, settings, pause, chat and the Xbox friends drawer. */
public final class MenuClient implements ClientModInitializer {
    private static int quietTick;
    private static java.lang.reflect.Method keyDown;
    private static boolean bWasDown;
    private static int xboxTick;

    @Override
    public void onInitializeClient() {
        // the classic Bedrock UI title/pause screens are replaced by the new ones
        Compat.quietBedrockUi();
        ZPrefs.load();
        ZTrash.sweep();   // deleted files that waited for the game to close
        ZAnim.init();
        ZShotFx.registerHud();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if ((++quietTick % 20) == 0) Compat.quietBedrockUi();
            // safety net: if a plain vanilla title screen ever ends up open, swap in the Bedrock one
            try {
                net.minecraft.client.gui.screens.Screen sc = mc.gui == null ? null : mc.gui.screen();
                ZXboxPrompt.maybeShow(mc, sc);
                if (sc != null && !ZTitle.classic && ZPrefs.titleScreen() && sc.getClass().getName().equals("net.minecraft.client.gui.screens.TitleScreen")) {
                    System.out.println("[Orevista/Title] vanilla title was open, replacing it");
                    mc.gui.setScreen(new ZTitle(sc));
                }
            } catch (Throwable ignored) {}
        });
        // Enter opens the chat (like Bedrock), T still works as usual
        ClientTickEvents.END_CLIENT_TICK.register(ZChat::tick);
        // SDL text input: let go once the screen with the focused box is gone
        ClientTickEvents.END_CLIENT_TICK.register(ZInput::tick);
        // servers and Realms keep your stats: save their numbers while you play there
        ClientTickEvents.END_CLIENT_TICK.register(ZStats::tick);
        // emotes: playback, and B opens the selector like Bedrock
        ZEmoteNet.init();
        ZWorldExtras.registerHud();
        ZInfoHud.registerHud();   // position, FPS, days and direction, each where you put it
        // Xbox: resume the saved session at startup (friends, achievements, gamertag ready everywhere)
        if (ZPrefs.xboxAuto) try { XboxLive.wake(); } catch (Throwable ignored) {}
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ZEmotes.tick(mc);
            ZDeathCam.tick(mc);
            ZCapes.tick(mc);
            ZWorldExtras.tick(mc);
            ZArmorStand.tick(mc);
            if ((++xboxTick % 1200) == 0 && ZPrefs.xboxAuto) try { XboxLive.wake(); } catch (Throwable ignored) {}
            boolean down = false;
            try {
                if (keyDown == null) keyDown = Class.forName("com.mojang.blaze3d.platform.InputConstants").getMethod("isKeyDown", int.class);
                down = (Boolean) keyDown.invoke(null, 66);
            } catch (Throwable ignored) {}
            try {
                boolean free = mc.player != null && (mc.gui == null || mc.gui.screen() == null);
                if (down && !bWasDown && free && ZPrefs.emoteKey) mc.gui.setScreen(new ZEmoteWheel());
            } catch (Throwable ignored) {}
            bWasDown = down;
        });
        System.out.println("[Orevista] Bedrock Edition menus on");
    }
}
