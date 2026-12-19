package dev.bedrockui.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.components.toasts.Toast.Visibility;
import net.minecraft.sounds.SoundEvent;

public final class ZBanner implements Toast {
   private final String text;
   private long shownAt = -1L;
   private Visibility vis = Visibility.SHOW;

   private ZBanner(String text) { this.text = text; }

   public static void show(String var0) {
      if (!ZPackUi.skipBanner(var0)) {
         try {
            Minecraft minecraft = Minecraft.getInstance();
            Object object = minecraft.gui.getClass().getMethod("toastManager").invoke(minecraft.gui);
            ((ToastManager)object).addToast(new ZBanner(var0));
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Banner] " + throwable);
         }
      }
   }

   public Toast.Visibility getWantedVisibility() { return vis; }

   public void update(ToastManager m, long time) {
        if (shownAt < 0) shownAt = time;
        double mul = 1;
        try { mul = m.getNotificationDisplayTimeMultiplier(); } catch (Throwable ignored) {}
        vis = time - shownAt >= 4000 * mul ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }

   public int width() {
        try {
            Object w = Minecraft.class.getMethod("getWindow").invoke(Minecraft.getInstance());
            return Math.round((Integer) w.getClass().getMethod("getGuiScaledWidth").invoke(w) * 0.894f);
        } catch (Throwable t) { return 400; }
    }

   public int height() { return 31; }

   public float xPos(int sw, float p) { ZToasts.portion = p; return (sw - width()) / 2f; }

   public net.minecraft.sounds.SoundEvent getSoundEvent() { return ZToasts.event("ui.toast"); }

   public void extractRenderState(GuiGraphicsExtractor g, Font font, long t) {
        int w = width(), h = height();
        ZToasts.slide(g, h);
        ZToasts.frame(g, w, h);
        String s = text;
        int max = w - 12;
        if (font.width(s) > max) { while (s.length() > 1 && font.width(s + "…") > max) s = s.substring(0, s.length() - 1); s += "…"; }
        g.text(font, s, 5, 8, 0xFFFFFFFF, false);
    }
}
