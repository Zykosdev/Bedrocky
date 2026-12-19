package dev.bedrockui.menu;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class ZShotFx {
   private static long flashStart = -1L;
   private static long toastStart = -1L;
   static final long FLASH_IN = 60L;
   static final long FLASH_HOLD = 160L;
   static final long FLASH_OUT = 480L;
   static final long TOAST_DELAY = 520L;
   static final long TOAST_SLIDE = 260L;
   static final long TOAST_STAY = 4200L;
   private static boolean hud;

   private ZShotFx() {}

   public static void onGrab() {
      ZShot2.onGrab();
   }

   static boolean flashing() {
      return ZShot2.flashing();
   }

   public static void draw(GuiGraphicsExtractor var0) {
      ZShot2.draw(var0);
   }

   public static void preview(GuiGraphicsExtractor var0, int var1, int var2, long var3) {
      ZShot2.preview(var0, var1, var2, var3);
   }

   private static float ease(float p) { p = Math.max(0f, Math.min(1f, p)); return 1f - (1f - p) * (1f - p) * (1f - p); }

   private static void toast(GuiGraphicsExtractor g, int W, int H, float shown) {
        Minecraft mc = Minecraft.getInstance();
        String msg = ZBedrockFiles.t("Screenshot saved. You can find it in the screenshot gallery.");
        int x0 = Math.round(W * 0.0536f), x1 = Math.round(W * 0.9464f);
        float sc = ZText.crisp(H / 400f);
        float padX = W * 0.0096f, lh = H * 0.038f;
        java.util.List<String> lines = ZText.wrap(mc.font, msg, x1 - x0 - 2 * padX - W * 0.01f, sc);
        int border = Math.max(2, Math.round(H * 0.0073f));
        int h = Math.round(border * 2 + H * 0.016f + lines.size() * lh);
        int top = Math.round(H * 0.0024f), y0 = Math.round(top - (h + top) * (1f - shown)), y1 = y0 + h;
        int o = Math.max(1, Math.round((float) (1 / ZText.guiScale())));
        g.fill(x0 + o, y0, x1 - o, y1, 0xFF020202);
        g.fill(x0, y0 + o, x1, y1 - o, 0xFF020202);
        g.fill(x0 + o, y0 + o, x1 - o, y1 - o, 0xFF555555);
        g.fill(x0 + o + border, y0 + o + border, x1 - o - border, y1 - o - border, 0xFF212121);
        float ty = y0 + o + border + H * 0.008f + lh / 2f;
        for (String l : lines) { ZText.draw(g, mc.font, l, x0 + o + border + padX * 0.6f, ty, sc, 0xFFFFFFFF, false, false); ty += lh; }
    }

   // ---------------- HUD (no menu open: F2 while playing) ----------------

    static void registerHud() {
        if (hud) return;
        hud = true;
        try {
            Class<?> el = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement");
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(ZShotFx.class.getClassLoader(), new Class<?>[] { el }, (p, m, args) -> {
                if (m.getName().equals("extractRenderState") && args != null && args.length >= 1) {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.gui == null || mc.gui.screen() == null) draw((GuiGraphicsExtractor) args[0]);
                }
                else if (m.getName().equals("hashCode")) return System.identityHashCode(p);
                else if (m.getName().equals("equals")) return p == args[0];
                else if (m.getName().equals("toString")) return "Orevista screenshot flash";
                return null;
            });
            Class<?> reg = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry");
            reg.getMethod("addLast", net.minecraft.resources.Identifier.class, el).invoke(null, net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", "screenshot_flash"), proxy);
        } catch (Throwable t) { System.out.println("[Orevista/Shot] HUD " + t); }
    }

   // ---------------- taking a screenshot (camera button) ----------------

    /** Saves a screenshot like F2 does (Screenshot.grab with the game folder and the main picture). */
    static boolean take() {
        Minecraft mc = Minecraft.getInstance();
        try {
            Class<?> shot = Class.forName("net.minecraft.client.Screenshot");
            java.util.function.Consumer<Object> cb = msg -> {
                try { System.out.println("[Orevista/Shot] " + msg.getClass().getMethod("getString").invoke(msg)); } catch (Throwable ignored) {}
            };
            for (Method m : shot.getMethods()) {
                if (!m.getName().equals("grab") || !java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
                Class<?>[] p = m.getParameterTypes();
                Object[] args = new Object[p.length];
                boolean ok = true;
                for (int i = 0; i < p.length; i++) {
                    if (p[i] == java.util.function.Consumer.class) args[i] = cb;
                    else if (p[i] == java.io.File.class) args[i] = gameDir(mc);
                    else if (p[i] == java.nio.file.Path.class) { java.io.File f = gameDir(mc); args[i] = f == null ? null : f.toPath(); }
                    else if (p[i] == String.class) args[i] = null;
                    else if (p[i] == int.class) args[i] = 1;
                    else { Object v = find(mc, p[i]); if (v == null) { ok = false; break; } args[i] = v; }
                    if (args[i] == null && p[i] != String.class) { ok = false; break; }
                }
                if (!ok) continue;
                m.invoke(null, args);
                return true;
            }
        } catch (Throwable t) { System.out.println("[Orevista/Shot] " + (t.getCause() != null ? t.getCause() : t)); }
        return false;
    }

   private static java.io.File gameDir(Minecraft mc) {
        try { Object f = mc.getClass().getField("gameDirectory").get(mc); if (f instanceof java.io.File file) return file; } catch (Throwable ignored) {}
        return new java.io.File(".");
    }

   private static Object find(Minecraft mc, Class<?> type) {
        for (Class<?> k = mc.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                if (m.getParameterCount() != 0 || !type.isAssignableFrom(m.getReturnType()) || java.lang.reflect.Modifier.isStatic(m.getModifiers())) continue;
                try { m.setAccessible(true); Object v = m.invoke(mc); if (v != null) return v; } catch (Throwable ignored) {}
            }
            for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                if (!type.isAssignableFrom(f.getType()) || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                try { f.setAccessible(true); Object v = f.get(mc); if (v != null) return v; } catch (Throwable ignored) {}
            }
        }
        return null;
    }
}
