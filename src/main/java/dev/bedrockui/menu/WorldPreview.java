package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

public final class WorldPreview {
   public static final String FILE = "ans_preview.png";
   private static long lastShot;
   private static boolean warned;

   private WorldPreview() {}

   public static void capture() {
        long now = System.currentTimeMillis();
        if (now - lastShot < 3000) return;
        lastShot = now;
        try {
            Minecraft mc = Minecraft.getInstance();
            Object server = mc.getClass().getMethod("getSingleplayerServer").invoke(mc);
            // singleplayer: next to the world's icon (for the Play screen) and as the last world; servers: the last world only
            Path dir = server == null ? null : worldDir(server);
            Path out = dir != null ? dir.resolve(FILE) : ZLastWorld.file();
            java.nio.file.Files.createDirectories(out.getParent());
            ZQuitFrame.reset();
            if (!shoot(mc, out, () -> { ZQuitFrame.load(out); if (dir != null) ZLastWorld.store(out); })) System.out.println("[Orevista/Preview] takeScreenshot(target, consumer) not found");
        } catch (Throwable t) { System.out.println("[Orevista/Preview] " + t); }
    }

   static boolean shoot(Minecraft var0, Path var1, Runnable var2) {
      try {
         Class oclass = Class.forName("net.minecraft.client.Screenshot");
         Consumer consumer = var2x -> KxFix.saveShot(var1, var2, var2x);

         for (Method method : oclass.getMethods()) {
            if (method.getName().equals("takeScreenshot") && Modifier.isStatic(method.getModifiers())) {
               Class[] aclass = method.getParameterTypes();
               Object[] aobject = new Object[aclass.length];
               boolean flag = true;
               boolean flag1 = false;

               for (int i = 0; i < aclass.length; i++) {
                  if (aclass[i] == Consumer.class) {
                     aobject[i] = consumer;
                     flag1 = true;
                  } else if (aclass[i] == int.class) {
                     aobject[i] = 1;
                  } else {
                     Object object = find(var0, aclass[i]);
                     if (object == null) {
                        object = viaGameRenderer(var0, aclass[i]);
                     }

                     if (object == null) {
                        flag = false;
                        break;
                     }

                     aobject[i] = object;
                  }
               }

               if (flag && flag1) {
                  renderWorldOnly(var0);
                  method.invoke(null, aobject);
                  return true;
               }
            }
         }
      } catch (Throwable throwable) {
         System.out.println("[Orevista/Preview] shot " + throwable);
      }

      return false;
   }

   /** Any no-arg getter or field of Minecraft whose value fits the wanted type (the main render target). */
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

   /** Draws the world once without taking a picture: the renderer sees this view and builds what it is missing. */
    static void warm(Minecraft mc) { renderWorldOnly(mc); }

   /** Redraws just the world (no HUD, hand or menu) into the main target, the same way Last World Panorama does. */
    private static void renderWorldOnly(Minecraft mc) {
        Object opts = null; java.lang.reflect.Field hide = null; boolean old = false;
        try {
            // "hide the HUD" (F1): on the options in older versions, elsewhere in newer ones; if it cannot be found
            // the world is still drawn (the menu is never in it anyway)
            Object[] owners = { mc.getClass().getField("options").get(mc), mc.gui, mc };
            for (Object o : owners) {
                if (o == null || hide != null) continue;
                for (Class<?> k = o.getClass(); k != null && hide == null; k = k.getSuperclass())
                    for (java.lang.reflect.Field f : k.getDeclaredFields())
                        if (f.getType() == boolean.class && f.getName().equals("hideGui") && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); hide = f; opts = o; break; }
            }
            if (hide != null) { old = hide.getBoolean(opts); hide.setBoolean(opts, true); }
            Object gr = null;
            for (java.lang.reflect.Field f : mc.getClass().getFields())
                if (f.getType().getName().endsWith("GameRenderer")) { gr = f.get(mc); break; }
            if (gr == null) return;
            Method hand = null;
            try { hand = gr.getClass().getMethod("setRenderHand", boolean.class); hand.invoke(gr, false); } catch (Throwable ignored) { hand = null; }
            Class<?> dtc = Class.forName("net.minecraft.client.DeltaTracker");
            Object one = dtc.getField("ONE").get(null);
            gr.getClass().getMethod("update", dtc).invoke(gr, one);
            gr.getClass().getMethod("extract", dtc, boolean.class).invoke(gr, one, true);
            // if the world draw fails half-way it leaves its matrices pushed: each failure tilted the real world a bit
            // more and after 16 the game crashed (max stack size) - so the stack is put back exactly as it was
            Object stack = null; java.lang.reflect.Field curr = null; int before = -1;
            try {
                stack = Class.forName("com.mojang.blaze3d.systems.RenderSystem").getMethod("getModelViewStack").invoke(null);
                curr = stack.getClass().getDeclaredField("curr"); curr.setAccessible(true); before = curr.getInt(stack);
            } catch (Throwable ignored) { curr = null; }
            // blocks that draw outlines (structure blocks, ...) need somewhere to put them, or the draw fails half-way:
            // a throwaway collector for just this picture
            AutoCloseable gizmos = null;
            try {
                Class<?> gc = Class.forName("net.minecraft.gizmos.GizmoCollector");
                Object col = Class.forName("net.minecraft.gizmos.SimpleGizmoCollector").getConstructor().newInstance();
                gizmos = (AutoCloseable) Class.forName("net.minecraft.gizmos.Gizmos").getMethod("withCollector", gc).invoke(null, col);
            } catch (Throwable ignored) {}
            try { gr.getClass().getMethod("renderLevel").invoke(gr); }
            finally {
                if (gizmos != null) try { gizmos.close(); } catch (Throwable ignored) {}
                if (hand != null) try { hand.invoke(gr, true); } catch (Throwable ignored) {}
                if (curr != null) try {
                    Method pop = stack.getClass().getMethod("popMatrix");
                    for (int n = 0; n < 32 && curr.getInt(stack) > before; n++) pop.invoke(stack);
                } catch (Throwable ignored) {}
            }
        } catch (Throwable t) {
            Throwable c = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            if (!warned) { warned = true; System.out.println("[Orevista/Preview] world-only render " + c); c.printStackTrace(System.out); }
        }
        finally { try { if (hide != null) hide.setBoolean(opts, old); } catch (Throwable ignored) {} }
    }

   /** 26.x keeps the main render target on GameRenderer.mainRenderTarget(). */
    private static Object viaGameRenderer(Minecraft mc, Class<?> type) {
        try {
            Object gr = null;
            for (java.lang.reflect.Field f : mc.getClass().getFields())
                if (f.getType().getName().endsWith("GameRenderer")) { gr = f.get(mc); break; }
            if (gr == null) { Method g = mc.getClass().getMethod("getGameRenderer"); gr = g.invoke(mc); }
            if (gr == null) return null;
            try { Object v = gr.getClass().getMethod("mainRenderTarget").invoke(gr); if (type.isInstance(v)) return v; } catch (Throwable ignored) {}
            for (Method m : gr.getClass().getMethods()) {
                if (m.getParameterCount() != 0 || !type.isAssignableFrom(m.getReturnType())) continue;
                Object v = m.invoke(gr); if (v != null) return v;
            }
        } catch (Throwable t) { System.out.println("[Orevista/Preview] gameRenderer " + t); }
        return null;
    }

   private static void save(Object img, Path out) {
        try {
            for (Method m : img.getClass().getMethods()) {
                if (m.getName().equals("writeToFile") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Path.class) {
                    m.invoke(img, out);
                    break;
                }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Preview] save " + t); }
        finally { try { ((AutoCloseable) img).close(); } catch (Throwable ignored) {} }
    }

   private static Path worldDir(Object server) {
        try {
            Class<?> lr = Class.forName("net.minecraft.world.level.storage.LevelResource");
            Object root = lr.getField("ROOT").get(null);
            Object p = server.getClass().getMethod("getWorldPath", lr).invoke(server, root);
            if (p instanceof Path path) return path.normalize();
        } catch (Throwable t) { System.out.println("[Orevista/Preview] world dir " + t); }
        return null;
    }
}
