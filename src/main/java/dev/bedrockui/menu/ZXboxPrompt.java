package dev.bedrockui.menu;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ZXboxPrompt extends Screen {
   private static final Path SEEN = Path.of("config", "orevista_welcome.txt");
   private static boolean checked;
   private final Screen parent;
   private final ZB b = new ZB();
   private final ZNav nav = new ZNav();

   /** Called from the client tick: shows the dialog once, the first time the title screen opens. */
    static void maybeShow(net.minecraft.client.Minecraft mc, Screen current) {
        if (checked || !XboxLive.enabled() || !ZPrefs.xboxPrompt || !(current instanceof ZTitle)) return;
        checked = true;
        try {
            if (Files.exists(SEEN) || XboxLive.hasSession()) return;
            Files.createDirectories(SEEN.getParent());
            Files.writeString(SEEN, "shown");
        } catch (Throwable t) { return; }
        mc.gui.setScreen(new ZXboxPrompt(current));
    }

   public ZXboxPrompt(Screen parent) {
        super(Component.literal(L.t("Xbox Live")));
        this.parent = parent;
    }

   @Override public boolean isPauseScreen() { return false; }

   @Override
    protected void init() {
        try { if (parent != null && (parent.width != width || parent.height != height)) parent.init(width, height); } catch (Throwable ignored) {}
    }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      try {
         if (this.parent != null) {
            this.parent.extractBackground(var1, -1, -1, var4);
            return;
         }
      } catch (Throwable throwable) {
      }

      if (!NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }
   }

   private void later() { ZSound.click(); minecraft.gui.setScreen(parent); }

   private void signIn() {
        XboxLive.startSignIn();
        minecraft.gui.setScreen(parent);
        ZFriends.open();   // the drawer shows the code and the "Open browser" button
    }

   @Override public void onClose() { later(); }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        if (parent != null) try { parent.extractRenderState(g, -1, -1, pt); } catch (Throwable ignored) {}
        g.fill(0, 0, width, height, 0xB0000000);
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        float ts = b.txt();
        int x0 = b.X(110), x1 = b.X(370), y0 = b.Y(62), hy = b.Y(86), y1 = b.Y(208);
        g.fill(x0, y0, x1, y1, 0xFF1E1E1F);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), hy, 0xFF48494A);
        g.fill(x0 + b.X(1), y0 + b.Y(1), x1 - b.X(1), y0 + b.Y(2), 0xFF5A5B5C);
        g.fill(x0 + b.X(1), hy, x1 - b.X(1), b.Y(176), 0xFF313233);
        g.fill(x0 + b.X(1), b.Y(176), x1 - b.X(1), y1 - b.Y(1), 0xFF48494A);
        ZText.draw(g, font, L.t("Sign In with Xbox"), width / 2f, (y0 + hy) / 2f + 0.5f, b.big(), 0xFFFFFFFF, true, true);
        boolean art = ZFriends.art(g, b, "Sign-in_Prompts_Friends-", width / 2, b.Y(128), 100f);
        int ty = art ? b.Y(132) : b.Y(100);
        for (String line : ZText.wrap(font, L.t("Sign in with your Microsoft account to see your Xbox friends, who's online and create parties. You only do this once."), x1 - x0 - b.X(24), ts)) {
            ZText.draw(g, font, line, width / 2f, ty + b.Y(5), ts, 0xFFD0D1D4, true, false);
            ty += b.Y(10);
        }
        int by0 = b.Y(182), by1 = b.Y(203);
        b.button(g, x0 + b.X(8), by0, (x0 + x1) / 2 - b.X(2), by1, L.t("Sign In Later"), null, ZB.LIGHT, false, this::later);
        b.button(g, (x0 + x1) / 2 + b.X(2), by0, x1 - b.X(8), by1, L.t("Sign In"), null, ZB.GREEN, false, this::signIn);
        nav.draw(g, b.boxes, Math.max(1, height / 270));
    }

   @Override public boolean mouseClicked(MouseButtonEvent e, boolean dbl) { b.click(e.x(), e.y()); return true; }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (nav.key(k, b.boxes, b.actions)) return true;
        if (k == ZKeys.ESC) { later(); return true; }
        return true;
    }
}
