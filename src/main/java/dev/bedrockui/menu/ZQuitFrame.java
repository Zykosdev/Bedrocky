package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The world frozen behind the "Loading..." window when you leave it, like Bedrock. It is the picture of just the
 * world (no HUD, hand or menu) that WorldPreview takes when the pause menu opens, so it is ready before you quit.
 */
public final class ZQuitFrame {
    private ZQuitFrame() {}

    private static volatile BufferedImage pending;
    private static ZFriends.Tex tex;
    private static int seq;

    /** The pause menu is taking a new picture: forget the old one (it could be another world). */
    static void reset() { pending = null; tex = null; }

    /** Called on the screenshot thread once the picture is written. */
    static void load(Path f) {
        try (var in = Files.newInputStream(f)) {
            BufferedImage img = javax.imageio.ImageIO.read(in);
            if (img != null) pending = img;
        } catch (Throwable t) { System.out.println("[Orevista/QuitFrame] " + t); }
    }

    /** Uploads a new picture to the GPU (called from the pause menu, so leaving does not wait for it). */
    static void prepare() {
        BufferedImage p = pending;
        if (p == null) return;
        pending = null;
        try { tex = ZFriends.upload(p, "quitframe/" + (seq++)); } catch (Throwable t) { System.out.println("[Orevista/QuitFrame] " + t); }
    }

    /** Draws the frozen world over the whole screen. False if there is no picture. */
    static boolean draw(GuiGraphicsExtractor g, int W, int H) {
        prepare();
        ZFriends.Tex t = tex;
        if (t == null) return false;
        ZPlay.drawCover(g, t.id(), 0, 0, W, H, t.w(), t.h());
        return true;
    }
}
