package dev.bedrockui.menu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZDeath extends Screen {
   private final Screen vanilla;
   private final ZB b = new ZB();
   private boolean vanillaReady;
   private long opened;
   static final long TEXT_AT = 450L;
   static final long TEXT_MS = 350L;
   static final long BTN1_AT = 800L;
   static final long BTN2_AT = 1050L;
   static final long BTN_MS = 300L;
   static final long TINT_MS = 1500L;

   public ZDeath(Screen vanilla) {
        super(vanilla.getTitle());
        this.vanilla = vanilla;
    }

   /** Ours for Java's death screen, or null. */
    public static Screen replace(Screen s) {
        if (s == null || !ZPrefs.deathMenu || !s.getClass().getName().equals("net.minecraft.client.gui.screens.DeathScreen")) return null;
        return new ZDeath(s);
    }

   @Override public boolean isPauseScreen() { return false; }

   public boolean shouldCloseOnEsc() { return false; }

   @Override
    protected void init() {
        opened = System.currentTimeMillis();
        try {
            for (Method m : Screen.class.getMethods()) {
                if (m.getName().equals("init") && m.getParameterCount() == 2 && m.getParameterTypes()[0] == int.class) { m.invoke(vanilla, width, height); vanillaReady = true; return; }
            }
            for (Method m : Screen.class.getMethods()) {
                if (m.getName().equals("init") && m.getParameterCount() == 3 && m.getParameterTypes()[0].isInstance(minecraft)) { m.invoke(vanilla, minecraft, width, height); vanillaReady = true; return; }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Death] vanilla init " + t); }
    }

   /** Java's buttons, in order (respawn or spectate first, then title screen). */
    private List<Object> vanillaButtons() {
        List<Object> l = new ArrayList<>();
        if (!vanillaReady) return l;
        try {
            for (Object o : new ArrayList<>(vanilla.children())) {
                for (Method m : o.getClass().getMethods()) if (m.getName().equals("onPress") && m.getParameterCount() == 1) { l.add(o); break; }
            }
        } catch (Throwable ignored) {}
        return l;
    }

   private static String key(Object button) {
        try {
            Object msg = button.getClass().getMethod("getMessage").invoke(button);
            return String.valueOf(msg.getClass().getMethod("getContents").invoke(msg));
        } catch (Throwable t) { return ""; }
    }

   private static String label(Object button) {
        try { Object msg = button.getClass().getMethod("getMessage").invoke(button); return String.valueOf(msg.getClass().getMethod("getString").invoke(msg)); } catch (Throwable t) { return ""; }
    }

   private void press(Object button) {
        if (button == null) return;
        try {
            for (Method m : button.getClass().getMethods())
                if (m.getName().equals("onPress") && m.getParameterCount() == 1) { m.invoke(button, new Object[] { null }); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Death] press " + (t.getCause() != null ? t.getCause() : t)); }
    }

   private Object find(String... keys) {
        for (Object o : vanillaButtons()) { String k = key(o); for (String x : keys) if (k.contains(x)) return o; }
        return null;
    }

   /** Java's death message (the screen's Component field that is not its title). */
    private String cause() {
        for (Class<?> c = vanilla.getClass(); c != null && c != Screen.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (!Component.class.isAssignableFrom(f.getType()) || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                try { f.setAccessible(true); Object v = f.get(vanilla); if (v instanceof Component comp && v != vanilla.getTitle()) { String s = comp.getString(); if (!s.isBlank() && !s.startsWith("Score") && !s.contains(":")) return s; } } catch (Throwable ignored) {}
            }
        }
        return "";
    }

   private float since(long at, long ms) {
        float p = (System.currentTimeMillis() - opened - at) / (float) ms;
        p = Math.max(0f, Math.min(1f, p));
        return p * p * (3 - 2 * p);
    }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      float f = this.since(0L, 1000L);
      if (!(f <= 0.0F)) {
         var1.fill(0, 0, this.width, this.height, Math.round(77.0F * f) << 24);
         var1.fill(0, 0, this.width, this.height, Math.round(15.0F * f) << 24 | 9046538);
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      ZDeathCam.frame();
      this.b.begin(this.width, this.height, this.font, var2, var3);
      this.b.noBar = true;
      float f = ZAnim.alpha;

      try {
         float f1 = this.since(850L, 300L);
         if (f1 > 0.01F) {
            ZAnim.alpha = f1;
            String s = this.vanilla.getTitle().getString().toUpperCase(L.locale());
            ZDeathArt.draw(var1, this.font, s, this.width / 2.0F, this.height * 0.238F, this.b.big() * 1.55F, -1, true, true);
            String s1 = this.cause();
            float f2 = this.height * 0.291F;

            for (String s2 : ZText.wrap(this.font, s1, this.width * 0.33F, this.b.txt() * 0.94F)) {
               ZDeathArt.draw(var1, this.font, s2, this.width / 2.0F, f2, this.b.txt() * 0.94F, -1, true, false);
               f2 += this.height * 0.036F;
            }
         }

         int i = Math.round(this.width * 0.3333F);
         int j = Math.round(this.width * 0.6667F);
         Object object1 = this.find("deathScreen.respawn", "deathScreen.spectate");
         Object object2 = this.find("deathScreen.titleScreen", "menu.returnToMenu", "deathScreen.quit");
         if (object1 == null && !this.vanillaButtons().isEmpty()) {
            object1 = this.vanillaButtons().get(0);
         }

         String s3 = object1 != null && key(object1).contains("spectate") ? label(object1) : L.t("Respawn");
         Object object = object1;
         float f3 = this.since(1350L, 300L);
         float f4 = this.since(1750L, 300L);
         if (f3 > 0.01F) {
            ZAnim.alpha = f3;
            ZDeathArt.button(
               this.b,
               var1,
               i,
               Math.round(this.height * 0.6555F),
               j,
               Math.round(this.height * 0.744F),
               s3.toUpperCase(L.locale()),
               null,
               2,
               true,
               f3 >= 1.0F ? () -> this.press(object) : null
            );
         }

         if (f4 > 0.01F) {
            ZAnim.alpha = f4;
            ZDeathArt.button(
               this.b,
               var1,
               i,
               Math.round(this.height * 0.7523F),
               j,
               Math.round(this.height * 0.8408F),
               L.t("Game Menu"),
               null,
               object2 != null ? 0 : 3,
               false,
               f4 >= 1.0F ? () -> this.press(object2) : null
            );
         }
      } finally {
         ZAnim.alpha = f;
      }
   }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (b.click(e.x(), e.y())) return true;
        return true;
    }

   @Override
   public boolean keyPressed(KeyEvent var1) {
      if (var1.key() == ZKeys.ESC) {
         return true;
      } else if (ZKeys.enter(var1.key()) && System.currentTimeMillis() - this.opened > 1700L) {
         Object object = this.find("deathScreen.respawn", "deathScreen.spectate");
         if (object != null) {
            this.press(object);
         }

         return true;
      } else {
         return super.keyPressed(var1);
      }
   }
}
