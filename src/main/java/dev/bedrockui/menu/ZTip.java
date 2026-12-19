package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Bedrock-style item tooltip with the item's full lines (enchantments, effects, ...), drawn in Bedrock UI units. */
final class ZTip {
    private ZTip() {}

    private static Method getLines, ctxOf, textComp, widthComp;
    private static Object normalFlag;

    /** The item's tooltip lines (name first, then enchantments, potion effects, ...). */
    static List<Object> lines(ItemStack st) {
        List<Object> out = new ArrayList<>();
        try {
            Minecraft mc = Minecraft.getInstance();
            if (getLines == null) {
                for (Method m : st.getClass().getMethods()) if (m.getName().equals("getTooltipLines") && m.getParameterCount() == 3) { getLines = m; break; }
                Class<?> ctx = Class.forName("net.minecraft.world.item.Item$TooltipContext");
                Class<?> level = Class.forName("net.minecraft.world.level.Level");
                ctxOf = ctx.getMethod("of", level);
                normalFlag = Class.forName("net.minecraft.world.item.TooltipFlag").getField("NORMAL").get(null);
            }
            Object lvl = mc.getClass().getField("level").get(mc);
            Object ctx = ctxOf.invoke(null, lvl);
            Object flag = normalFlag;
            try {   // advanced tooltips (F3 + H) like vanilla
                Object opts = mc.getClass().getField("options").get(mc);
                Object adv = opts.getClass().getField("advancedItemTooltips").get(opts);
                if (Boolean.TRUE.equals(adv)) flag = Class.forName("net.minecraft.world.item.TooltipFlag").getField("ADVANCED").get(null);
            } catch (Throwable ignored) {}
            Object res = getLines.invoke(st, ctx, mc.player, flag);
            if (res instanceof List<?> l) out.addAll(l);
        } catch (Throwable t) { /* fall back to the name */ }
        if (out.isEmpty()) out.add(st.getHoverName());
        return out;
    }

    static String plain(List<Object> lines) {
        StringBuilder b = new StringBuilder();
        for (Object o : lines) if (o instanceof Component c) b.append(c.getString()).append('\n');
        return b.toString();
    }

    private static int width(Font font, Object line) {
        try {
            if (widthComp == null)
                for (Method m : font.getClass().getMethods())
                    if (m.getName().equals("width") && m.getParameterCount() == 1 && m.getParameterTypes()[0].getName().endsWith("FormattedText")) { widthComp = m; break; }
            return (Integer) widthComp.invoke(font, line);
        } catch (Throwable t) { return line instanceof Component c ? font.width(c.getString()) : 0; }
    }

    private static void text(GuiGraphicsExtractor g, Font font, Object line, int col) {
        try {
            if (textComp == null)
                for (Method m : g.getClass().getMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (m.getName().equals("text") && p.length == 6 && p[1] == Component.class) { textComp = m; break; }
                }
            textComp.invoke(g, font, line, 0, 0, col, true);
        } catch (Throwable t) { if (line instanceof Component c) g.text(font, c.getString(), 0, 0, col, true); }
    }

    /** Draws the box next to the mouse (mu, mv in units); P = pixels per unit, Wu/Hu = screen size in units. */
    static void draw(GuiGraphicsExtractor g, Font font, List<Object> lines, float P, float mu, float mv, float Wu, float Hu) {
        if (lines.isEmpty()) return;
        int tw = 0;
        for (Object l : lines) tw = Math.max(tw, width(font, l));
        float h = lines.size() * 10 + 4;
        float x = mu + 6, y = mv - 9;
        if (x + tw + 8 > Wu) x = mu - tw - 14;
        if (y + h > Hu) y = Hu - h;
        if (y < 0) y = 0;
        fill(g, P, x, y, x + tw + 8, y + h, 0xF0100010);
        fill(g, P, x + 1, y + 1, x + tw + 7, y + 2, 0xFF2D0B60);
        fill(g, P, x + 1, y + h - 2, x + tw + 7, y + h - 1, 0xFF2D0B60);
        fill(g, P, x + 1, y + 1, x + 2, y + h - 1, 0xFF2D0B60);
        fill(g, P, x + tw + 6, y + 1, x + tw + 7, y + h - 1, 0xFF2D0B60);
        for (int i = 0; i < lines.size(); i++) {
            g.pose().pushMatrix();
            g.pose().translate(Math.round((x + 4) * P), Math.round((y + 3 + i * 10) * P));
            g.pose().scale(P, P);
            text(g, font, lines.get(i), i == 0 ? 0xFFFFFFFF : 0xFFAAAAAA);
            g.pose().popMatrix();
        }
    }

    private static void fill(GuiGraphicsExtractor g, float P, float x0, float y0, float x1, float y1, int c) {
        g.fill(Math.round(x0 * P), Math.round(y0 * P), Math.round(x1 * P), Math.round(y1 * P), c);
    }
}
