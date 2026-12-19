package dev.bedrockui.menu;

/**
 * The inventory's Bedrock entrance: it rises from the bottom of the screen when it opens and sinks back down when it
 * closes. Only how it is drawn moves; the screen itself is closed once the slide down has finished.
 */
final class ZSlideUp {
    static final long IN_MS = 260, OUT_MS = 200;
    private long openAt, closeAt;
    private boolean closing;
    private Runnable whenDown;

    /** Vertical offset in pixels for this frame (0 = in place, height = fully below the screen). */
    float offset(float height) {
        // on Spatial GUI's 3D panel the panel itself animates: no slide on it
        if (!ZPrefs.invSlide || ZSpatial.hookedNow()) { finishIfClosing(); return 0f; }
        long now = System.currentTimeMillis();
        if (openAt == 0) openAt = now;
        if (closing) {
            float p = Math.min(1f, (now - closeAt) / (float) OUT_MS);
            if (p >= 1f) { finishIfClosing(); return height; }
            return height * p * p * p;                        // slow first, then fast (ease in)
        }
        float p = Math.min(1f, (now - openAt) / (float) IN_MS);
        float e = 1f - (float) Math.pow(1f - p, 3);            // fast first, soft landing (ease out)
        return height * (1f - e);
    }

    /** Starts the slide down; then runs close (the real closing). Without the animation it closes at once. */
    void close(Runnable close) {
        if (closing) return;
        if (!ZPrefs.invSlide || ZSpatial.hookedNow()) { close.run(); return; }
        closing = true; closeAt = System.currentTimeMillis(); whenDown = close;
    }

    boolean closing() { return closing; }

    /** Back on screen (coming back from a screen opened over it, like the encyclopedia): rises again from the bottom. */
    void reset() { closing = false; whenDown = null; openAt = 0; }

    private void finishIfClosing() {
        if (!closing || whenDown == null) return;
        Runnable r = whenDown; whenDown = null;
        // closed on the game thread after this frame, not in the middle of drawing it
        try { net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance(); mc.getClass().getMethod("execute", Runnable.class).invoke(mc, r); }
        catch (Throwable t) { r.run(); }
    }
}
