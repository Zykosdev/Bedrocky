package dev.bedrockui.menu;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

public final class ZAnim {
   static final long SLIDE_IN_MS = 560L;
   static final long SLIDE_OUT_MS = 460L;
   static final long FADE_IN_MS = 360L;
   static final long FADE_OUT_MS = 320L;
   static final long POP_MS = 560L;
   static final float SLIDE_FROM = 1.0F;
   public static volatile float alpha = 1.0F;
   private static Screen slideScreen;
   private static long slideStart;
   private static Screen outScreen;
   private static long outStart;
   private static Screen fadeScreen;
   private static long fadeStart;
   private static final List<WeakReference<Screen>> history = new ArrayList<>();
   private static boolean registered;
   private static Screen headOld;
   private static boolean headSet;
   private static long headTime;
   private static final Map<Screen, Object> hookedEvent = new WeakHashMap<>();
   private static boolean pushed;
   private static final List<Object[]> shifted = new ArrayList<>();
   private static final Set<String> BROKEN = ConcurrentHashMap.newKeySet();

   private ZAnim() {}

   static void init() {
        if (registered) return;
        registered = true;
        try {
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> hook(screen));
        } catch (Throwable t) { System.out.println("[Orevista/Anim] no Fabric screen events: " + t); }
    }

   private static void hook(Screen s) {
        if (s == null) return;
        try {
            Object ev = net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.beforeExtract(s);
            if (ev == null || hookedEvent.get(s) == ev) return;
            hookedEvent.put(s, ev);
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.beforeExtract(s).register((sc, g, mx, my, d) -> before(sc, g));
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterExtract(s).register((sc, g, mx, my, d) -> after(sc, g, d));
        } catch (Throwable t) { System.out.println("[Orevista/Anim] hook " + t); }
    }

   private static long now() {
      return TogHover.animNanos() / 1000000L;
   }

   // ---------------- which change is it ----------------

    /** Gui.setScreen HEAD (the screen that is open before the change). */
    public static void beforeSet(Screen old) {
        // Orevista swaps some screens inside setScreen: the first call of a change keeps the screen we came from
        long now = System.nanoTime();
        if (!headSet || now - headTime > 100_000_000L) { headOld = old; headSet = true; }
        headTime = now;
    }

   /** Gui.setScreen RETURN: the screen that really ended up open. */
    public static void afterSet(Screen now) {
        if (!headSet) return;
        Screen old = headOld;
        headOld = null; headSet = false;
        if (old == now) return;
        try { changed(old, now); } catch (Throwable t) { System.out.println("[Orevista/Anim] " + t); }
    }

   private static boolean menu(Screen s) {
        if (s == null) return false;
        String n = s.getClass().getName();
        String l = n.toLowerCase(java.util.Locale.ROOT);
        if (s instanceof ZEmoteWheel) return false;
        for (String no : new String[] { "loading", "progress", "connect", "message", "saving", "chat", "death", "winscreen", "inventory", "container", "receiving", "dirt", "overlay", "toast", "credits", "bedrockpausescreen", "zfriends" })
            if (l.contains(no)) return false;
        return true;
    }

   private static int indexOf(Screen var0) {
      for (int i = history.size() - 1; i >= 0; i--) {
         Screen screen = history.get(i).get();
         if (screen == var0) {
            return i;
         }
      }

      if (!var0.getClass().getName().startsWith("dev.bedrockui.menu.")) {
         for (int j = history.size() - 1; j >= 0; j--) {
            Screen screen1 = history.get(j).get();
            if (screen1 != null && screen1.getClass() == var0.getClass()) {
               return j;
            }
         }
      }

      return -1;
   }

   private static boolean playTab(Screen s) { return s instanceof ZPlay || s instanceof ZRealms || s instanceof ZServers; }

   private static void changed(Screen old, Screen now) {
        hook(now);
        if (now == null) { history.clear(); slideScreen = null; outScreen = null; return; }
        // the pause menu opened from the game: fade + the player pops up
        if (now instanceof ZPause zp && (old == null || old.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("pause"))) {
            history.clear();
            // only the first time this pause menu opens: back from a screen opened on it (Social...), it is just there
            if (ZPrefs.pauseFade && !zp.fadedIn) { fadeScreen = now; fadeStart = 0; }
            zp.fadedIn = true;
            return;
        }
        if (now instanceof ZPause zp) zp.fadedIn = true;
        if (old == null || !ZPrefs.menuSlide) { history.clear(); return; }
        if (!menu(old) || !menu(now)) { history.clear(); return; }
        // Social is a drawer over the screen it opened from (it draws that screen behind it): sliding it would carry the
        // menu behind along, so the menu's buttons seemed to vanish for a moment. The drawer has its own animation.
        if (now instanceof ZFriends || old instanceof ZFriends) { slideScreen = null; outScreen = null; return; }
        // Worlds / Realms / Servers are tabs of one page (PLAY): switching just swaps them, no slide
        if (playTab(old) && playTab(now)) { slideScreen = null; outScreen = null; return; }
        int i = indexOf(now);
        if (i >= 0) {
            // going back: what we leave slides out to the right, on top of where we return to
            while (history.size() > i) history.remove(history.size() - 1);
            outScreen = old; outStart = 0;
            slideScreen = null;
        } else {
            // a new menu: it slides in from the right
            history.add(new WeakReference<>(old));
            if (history.size() > 30) history.remove(0);
            slideScreen = now; slideStart = 0;
            outScreen = null;
        }
    }

   private static void before(Screen var0, GuiGraphicsExtractor var1) {
      alpha = Math.min(alpha, ZFix.cap(var0, outScreen));
      pushed = false;
      long i = now();
      if (var0 == slideScreen) {
         if (slideStart == 0L) {
            slideStart = i;
         }

         float f = Math.min(1.0F, (float)(i - slideStart) / 560.0F);
         if (f >= 1.0F) {
            slideScreen = null;
         } else {
            float f1 = 1.0F - f;
            float f2 = 1.0F * f1 * f1 * f1;
            var1.pose().pushMatrix();
            var1.pose().translate(f2 * var0.width, 0.0F);
            pushed = true;
            shiftModels(var0, Math.round(f2 * var0.width));
         }
      }

      if (var0 == fadeScreen) {
         if (fadeStart == 0L) {
            fadeStart = i;
         }

         float f3 = Math.min(1.0F, (float)(i - fadeStart) / 360.0F);
         alpha = f3 >= 1.0F ? 1.0F : (float)Math.sin(f3 * Math.PI / 2.0);
         if (i - fadeStart >= Math.max(360L, 560L)) {
            fadeScreen = null;
         }
      }

      if (var0 instanceof ZPause zpause && zpause.closing()) {
         alpha = Math.min(alpha, zpause.closeAlpha());
      }

      KxFix.hideUnder(var0, var1);
   }

   private static void after(Screen var0, GuiGraphicsExtractor var1, float var2) {
      KxFix.unhide(var1);
      ZFix.restore(var0);
      if (pushed) {
         var1.pose().popMatrix();
         pushed = false;
      }

      unshiftModels();
      alpha = 1.0F;

      try {
         ZShotFx.draw(var1);
      } catch (Throwable throwable3) {
      }

      Screen screen = outScreen;
      if (screen != null && !safeToRedraw(screen)) {
         outScreen = null;
      } else {
         if (screen != null && screen != var0) {
            long i = now();
            if (outStart == 0L) {
               outStart = i;
            }

            float f = Math.min(1.0F, (float)(i - outStart) / 460.0F);
            if (f >= 1.0F) {
               outScreen = null;
               fadeScreen = var0;
               fadeStart = 0L;
               NoBlur.cover(var0, var1, var2);
               return;
            }

            float f1 = f < 0.5F ? 4.0F * f * f * f : 1.0F - (float)Math.pow(-2.0F * f + 2.0F, 3.0) / 2.0F;
            Object object = null;

            try {
               object = Class.forName("org.joml.Matrix3x2f").getConstructor(Class.forName("org.joml.Matrix3x2fc")).newInstance(var1.pose());
            } catch (Throwable throwable2) {
            }

            NoBlur.cover(var0, var1, var2);
            var1.pose().pushMatrix();
            var1.pose().translate(f1 * var0.width, 0.0F);

            try {
               shiftModels(screen, Math.round(f1 * var0.width));
               screen.extractBackground(var1, -1, -1, var2);
               screen.extractRenderState(var1, -1, -1, var2);
               unshiftModels();
            } catch (Throwable throwable1) {
               unshiftModels();
               outScreen = null;
               BROKEN.add(screen.getClass().getName());
               System.out.println("[Orevista/Anim] old screen " + throwable1);
            }

            var1.pose().popMatrix();
            if (object != null) {
               try {
                  var1.pose().getClass().getMethod("set", Class.forName("org.joml.Matrix3x2fc")).invoke(var1.pose(), object);
               } catch (Throwable throwable) {
               }
            }
         }
      }
   }

   private static void shiftModels(Screen s, int dx) {
        if (dx == 0) return;
        try {
            for (Object o : s.children())
                if (o instanceof net.minecraft.client.gui.components.AbstractWidget w && o.getClass().getName().contains("SkinWidget")) {
                    shifted.add(new Object[] { w, w.getX() });
                    w.setX(w.getX() + dx);
                }
        } catch (Throwable ignored) {}
    }

   private static void unshiftModels() {
        for (Object[] o : shifted) try { ((net.minecraft.client.gui.components.AbstractWidget) o[0]).setX((Integer) o[1]); } catch (Throwable ignored) {}
        shifted.clear();
    }

   private static boolean safeToRedraw(Screen var0) {
      return ZBackFix.safeToRedraw(var0);
   }

   static float pop(Screen var0) {
      if (var0 == fadeScreen || var0 instanceof ZPause zpause && zpause.closing()) {
         if (var0 instanceof ZPause zpause1 && zpause1.closing()) {
            float f5 = zpause1.closeAlpha();
            return 0.0F + 1.0F * f5 * f5;
         } else if (fadeStart == 0L) {
            return 0.0F;
         } else {
            float f4 = Math.min(1.0F, (float)(now() - fadeStart) / 560.0F);
            float f = 1.2F;
            float f1 = f + 1.0F;
            float f2 = f4 - 1.0F;
            float f3 = 1.0F + f1 * f2 * f2 * f2 + f * f2 * f2;
            return 0.0F + 1.0F * f3;
         }
      } else {
         return 1.0F;
      }
   }

   public static int fade(int var0) {
      float f = alpha;
      if (f >= 1.0F) {
         return var0;
      } else {
         int i = var0 >>> 24;
         return Math.round(i * Math.max(0.0F, f)) << 24 | var0 & 16777215;
      }
   }
}
