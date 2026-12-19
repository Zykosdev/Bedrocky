package dev.bedrockui.menu;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Bedrock's "Seed Templates" for Java. Bedrock's seeds do not make the same worlds in Java, so the cards are
 * real Java seeds: a new random one and the seeds of the worlds you already have (with their pictures).
 */
public class ZSeedTemplates extends Screen {
    private record Card(String name, String seed, ZFriends.Tex pic) {}

    private final Screen parent;
    private final Consumer<String> pick;
    private final List<Card> cards = new ArrayList<>();
    private final ZB b = new ZB();
    private float scroll, maxScroll;
    private boolean dragging;

    public ZSeedTemplates(Screen parent, Consumer<String> pick) {
        super(Component.literal(L.t("Seed templates")));
        this.parent = parent;
        this.pick = pick;
        cards.add(new Card(L.t("Random Seed"), String.valueOf(new java.util.Random().nextLong()), null));
        load();
    }

    private void load() {
        File saves = new File("saves");
        File[] ws = saves.listFiles(File::isDirectory);
        if (ws == null) return;
        java.util.Arrays.sort(ws, (a, c) -> Long.compare(c.lastModified(), a.lastModified()));
        for (File w : ws) {
            String seed = seedOf(w);
            if (seed == null) continue;
            ZFriends.Tex pic = null;
            File icon = new File(w, "icon.png");
            if (icon.isFile()) try {
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(icon);
                if (img != null) pic = ZFriends.upload(img, "seed_card_" + (ZFriends.texSeq++));
            } catch (Throwable ignored) {}
            cards.add(new Card(w.getName(), seed, pic));
            if (cards.size() > 40) break;
        }
    }

    /** Reads the seed from level.dat (or the world-gen data file of newer versions). */
    static String seedOf(File world) {
        for (String f : new String[] { "level.dat", "data/minecraft/world_gen_settings.dat", "data/world_gen_settings.dat" }) {
            File file = new File(world, f);
            if (!file.isFile()) continue;
            try {
                Class<?> io = Class.forName("net.minecraft.nbt.NbtIo"), acc = Class.forName("net.minecraft.nbt.NbtAccounter");
                Object quota = acc.getMethod("unlimitedHeap").invoke(null);
                Object tag = io.getMethod("readCompressed", java.nio.file.Path.class, acc).invoke(null, file.toPath(), quota);
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\bseed\\s*:\\s*(-?\\d+)L?").matcher(String.valueOf(tag));
                if (m.find()) return m.group(1);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {
        try { parent.extractBackground(g, -1, -1, pt); } catch (Throwable t) { super.extractBackground(g, mx, my, pt); }
    }

    private int cardW() { return b.X(150.5f); }
    private int cardH() { return b.Y(106.5f); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        int top = b.Y(24.5f);
        int x0 = b.X(10), gap = b.X(6.5f), cw = cardW(), ch = cardH(), gy = b.Y(8.5f);
        int rows = (cards.size() + 2) / 3;
        float content = rows * (ch + gy) + b.Y(8);
        maxScroll = Math.max(0, content - (height - top));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        g.enableScissor(0, top, width, height);
        b.clipTop = top; b.clipBottom = height;
        for (int i = 0; i < cards.size(); i++) {
            Card c = cards.get(i);
            int x = x0 + (i % 3) * (cw + gap), y = top + b.Y(8) + (i / 3) * (ch + gy) - Math.round(scroll);
            boolean hov = b.over(x, y, x + cw, y + ch) && mouseY > top;
            g.fill(x - 1, y - 1, x + cw + 1, y + ch + 1, hov ? 0xFFFFFFFF : 0xFF1E1E1F);
            int ih = Math.round(ch * 0.8f);
            g.fill(x, y, x + cw, y + ih, 0xFF313233);
            if (c.pic != null) ZPlay.drawCover(g, c.pic.id(), x, y, cw, ih, c.pic.w(), c.pic.h());
            else if (i == 0) ZText.draw(g, font, "?", x + cw / 2f, y + ih / 2f, b.big() * 3, 0xFF8B8B8D, true, true);
            else ZFriends.icon(g, "preset-Overworld", x, y, cw, ih);
            g.fill(x, y + ih, x + cw, y + ch, 0xFF48494A);
            g.fill(x, y + ch - b.Y(1.5f), x + cw, y + ch, 0xFF313233);
            ZText.fit(g, font, c.name, x + b.X(4), y + ih + (ch - ih) / 2f, cw - b.X(8), b.txt(), 0xFFFFFFFF, false, false);
            b.hit(x, y, x + cw, y + ch, () -> { pick.accept(c.seed); minecraft.gui.setScreen(parent); });
        }
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        if (maxScroll > 0) {
            int vh = height - top, bh = Math.max(b.Y(14), Math.round(vh * vh / content)), by = top + Math.round((vh - bh) * scroll / maxScroll);
            g.fill(width - b.X(3), by, width - b.X(1), by + bh, 0xFFE6E8EB);
        }
        // top bar
        g.fill(0, 0, width, b.Y(21), 0xFFE6E8EB);
        g.fill(0, b.Y(21), width, b.Y(22.5f), 0xFFB1B2B5);
        int bw = b.X(20);
        if (b.over(0, 0, bw, b.Y(21))) g.fill(0, 0, bw, b.Y(21), 0xFFD0D1D4);
        ZPlay.drawIcon(g, ZPlay.IC_BACK, ZPlay.IC_BACK_P, bw / 2f - b.Y(5), b.Y(5.5f), b.Y(10));
        b.hit(0, 0, bw, b.Y(21), this::onClose);
        ZText.draw(g, font, L.t("SEED TEMPLATES"), width / 2f, b.Y(10.5f), b.big() * 1.1f, 0xFF2B2B2B, true, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (maxScroll > 0 && e.x() >= width - b.X(5) && e.y() > b.Y(24.5f)) { dragging = true; drag(e.y()); return true; }
        if (b.click(e.x(), e.y())) { ZSound.click(); return true; }
        return true;
    }

    private void drag(double y) {
        int top = b.Y(24.5f), vh = height - top;
        scroll = (float) Math.max(0, Math.min(1, (y - top) / vh)) * maxScroll;
    }

    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (dragging) drag(e.y()); return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { dragging = false; return true; }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(30))); return true; }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == ZKeys.ESC) { onClose(); return true; }
        return super.keyPressed(e);
    }
}
