package dev.bedrockui.menu;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Keyboard / controller style focus for the hand drawn Bedrock screens (arrows or Tab to move, Enter to press). */
final class ZNav {
    int focus = -1;

    /** Returns true when the key was used. */
    boolean key(int k, List<int[]> boxes, List<Runnable> actions) {
        int n = boxes.size();
        if (n == 0) return false;
        if (k == ZKeys.TAB || k == ZKeys.DOWN || k == ZKeys.RIGHT) { focus = focus < 0 ? first(boxes) : (focus + 1) % n; return true; }
        if (k == ZKeys.UP || k == ZKeys.LEFT) { focus = focus <= 0 ? n - 1 : focus - 1; return true; }
        if ((ZKeys.enter(k) || k == ZKeys.SPACE) && focus >= 0 && focus < n) { ZSound.click(); actions.get(focus).run(); return true; }
        return false;
    }

    private static int first(List<int[]> boxes) {
        // start at the top-left most box
        int best = 0;
        for (int i = 1; i < boxes.size(); i++) {
            int[] a = boxes.get(i), b = boxes.get(best);
            if (a[1] < b[1] || (a[1] == b[1] && a[0] < b[0])) best = i;
        }
        return best;
    }

    /** White Bedrock focus frame around the focused box. */
    void draw(GuiGraphicsExtractor g, List<int[]> boxes, int t) {
        if (focus < 0 || focus >= boxes.size()) return;
        int[] b = boxes.get(focus);
        g.fill(b[0] - t, b[1] - t, b[2] + t, b[1], 0xFFFFFFFF);
        g.fill(b[0] - t, b[3], b[2] + t, b[3] + t, 0xFFFFFFFF);
        g.fill(b[0] - t, b[1], b[0], b[3], 0xFFFFFFFF);
        g.fill(b[2], b[1], b[2] + t, b[3], 0xFFFFFFFF);
    }
}
