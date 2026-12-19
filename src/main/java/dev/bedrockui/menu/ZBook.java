package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

/**
 * Bedrock's book screen (book_screen.json): the open book 320 x 207 with two pages side by side, "Page X of Y" on each
 * page, the page arrows at the bottom corners and the close button in the top right. Used for written books and for
 * the lectern (which also gets a "Take Book" button under the book, like Java's, and tells the lectern the page).
 */
public class ZBook extends Screen {
    private List<Component> pages;
    private final AbstractContainerMenu lectern;   // null: a book in your hand
    private int left;                              // the left page shown (always even)
    private ItemStack seenBook;

    // book and quill: the pages as text, the page being written, signing (the cover with the title)
    private List<String> edit;          // null: only reading
    private int slot;                   // the inventory slot of the book (40 = off hand)
    private int focus;
    private boolean signing;
    private String bookTitle = "";
    private String author = "";
    private boolean selAll;             // Ctrl+A: the whole page (or the title) is selected

    private int gs = 2, P = 3;
    private float Wu = 485, Hu = 273, bx, by;
    private int mxp, myp;
    private final List<int[]> boxes = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();

    public ZBook(List<Component> pages, int page, AbstractContainerMenu lectern) {
        super(Component.translatable("book.view.title"));
        this.pages = pages == null ? List.of() : pages;
        this.lectern = lectern;
        this.left = Math.max(0, page - page % 2);
    }

    /** Bedrock's book and quill: both pages written in place, the page buttons, "Firmar" and its cover. */
    public ZBook(List<String> pages, int slot, String author) {
        this(List.<Component>of(), 0, (AbstractContainerMenu) null);
        this.edit = new ArrayList<>(pages == null ? List.of() : pages);
        if (edit.isEmpty()) edit.add("");
        this.slot = slot;
        this.author = author == null ? "" : author;
    }

    /** Orevista's book for a Java book screen (BookViewScreen or LecternScreen), or null. */
    public static Screen replace(Screen java) {
        try {
            String n = java.getClass().getName();
            if (n.equals("net.minecraft.client.gui.screens.inventory.LecternScreen")) {
                AbstractContainerMenu m = (AbstractContainerMenu) java.getClass().getMethod("getMenu").invoke(java);
                Object pg = m.getClass().getMethod("getPage").invoke(m);
                return new ZBook(pagesOf((ItemStack) m.getClass().getMethod("getBook").invoke(m)), pg instanceof Number p ? p.intValue() : 0, m);
            }
            if (n.equals("net.minecraft.client.gui.screens.inventory.BookEditScreen")) {
                List<String> pg = new ArrayList<>(); Object hand = null; Object owner = null;
                for (java.lang.reflect.Field f : java.getClass().getDeclaredFields()) {
                    f.setAccessible(true);
                    if (f.getName().equals("pages")) for (Object o : (List<?>) f.get(java)) pg.add(String.valueOf(o));
                    if (f.getName().equals("hand")) hand = f.get(java);
                    if (f.getName().equals("owner")) owner = f.get(java);
                }
                int slot = 40;
                if (hand != null && String.valueOf(hand).equals("MAIN_HAND")) {
                    Object inv = owner.getClass().getMethod("getInventory").invoke(owner);
                    slot = (Integer) inv.getClass().getMethod("getSelectedSlot").invoke(inv);
                }
                String who = "";
                try { who = ((Component) owner.getClass().getMethod("getName").invoke(owner)).getString(); } catch (Throwable ignored) {}
                return new ZBook(pg, slot, who);
            }
            if (n.equals("net.minecraft.client.gui.screens.inventory.BookViewScreen")) {
                Object access = null; int page = 0;
                for (java.lang.reflect.Field f : java.getClass().getDeclaredFields()) {
                    f.setAccessible(true);
                    if (f.getName().equals("bookAccess")) access = f.get(java);
                    if (f.getName().equals("currentPage")) page = f.getInt(java);
                }
                return new ZBook(pagesOfAccess(access), page, null);
            }
        } catch (Throwable t) { System.out.println("[Orevista/Book] " + t); }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<Component> pagesOfAccess(Object access) {
        try { return (List<Component>) access.getClass().getMethod("pages").invoke(access); } catch (Throwable t) { return List.of(); }
    }

    private static List<Component> pagesOf(ItemStack book) {
        try {
            Class<?> ba = Class.forName("net.minecraft.client.gui.screens.inventory.BookViewScreen$BookAccess");
            for (Method m : ba.getMethods())
                if (m.getName().equals("fromItem")) return pagesOfAccess(m.invoke(null, book));
        } catch (Throwable ignored) {}
        return List.of();
    }

    @Override public boolean isPauseScreen() { return false; }

    /** Writing: the game only sends typed letters while a screen says it takes text (26.x's text input). */
    public boolean isInputCaptured() { return edit != null; }

    /** 26.x (SDL) only sends typed letters after the text input is started for someone: the book, while writing. */
    private void textInput(boolean on) {
        try {
            Object tim = minecraft.getClass().getMethod("textInputManager").invoke(minecraft);
            if (on) tim.getClass().getMethod("startTextInput", Object.class).invoke(tim, this);
            else tim.getClass().getMethod("stopTextInput", Object.class).invoke(tim, this);
        } catch (Throwable t) { if (!tiWarned) { tiWarned = true; System.out.println("[Orevista/Book] text input " + t); } }
    }
    private boolean tiWarned;

    // ---------------- layout ----------------

    private void layout() {
        try {
            Object w = minecraft.getClass().getMethod("getWindow").invoke(minecraft);
            Object v = w.getClass().getMethod("getGuiScale").invoke(w);
            gs = v instanceof Number num && num.intValue() > 0 ? num.intValue() : 2;
        } catch (Throwable t) { gs = 2; }
        int wpx = width * gs, hpx = height * gs;
        P = Math.max(1, Math.min(hpx / 270, wpx / 346));
        while (P > 1 && (hpx / P < 231 || wpx / P < 334)) P--;
        Wu = wpx / (float) P;
        Hu = hpx / (float) P;
        bx = Math.round((Wu - 320) / 2f);
        by = Math.round((Hu - 231) / 2f);
    }

    private int px(float u) { return Math.round(u * P); }
    private boolean over(float a, float b, float c, float d) { return mxp >= px(a) && mxp < px(c) && myp >= px(b) && myp < px(d); }
    private void fillU(GuiGraphicsExtractor g, float a, float b, float c, float d, int col) { g.fill(px(a), px(b), px(c), px(d), col); }
    private boolean nine(GuiGraphicsExtractor g, String tex, float a, float b, float c, float d) { return ZBrUi.nine(g, tex, px(a), px(b), px(c) - px(a), px(d) - px(b), P); }
    private boolean image(GuiGraphicsExtractor g, String tex, float a, float b, float w, float h) { return ZBrUi.image(g, tex, px(a), px(b), px(a + w) - px(a), px(b + h) - px(b)); }
    private void hit(float a, float b, float c, float d, Runnable r) { boxes.add(new int[] { px(a), px(b), px(c), px(d) }); actions.add(r); }

    private void label(GuiGraphicsExtractor g, String s, float x, float y, int col) {
        g.pose().pushMatrix();
        g.pose().translate(px(x), px(y));
        g.pose().scale(P, P);
        g.text(font, s, 0, 0, col, false);
        g.pose().popMatrix();
    }

    // ---------------- render ----------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        g.fill(0, 0, width, height, 0x66000000);   // $screen_background_alpha 0.4
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        layout();
        if (edit != null && !ZOrevista.previewing) textInput(true);
        mxp = mouseX * gs; myp = mouseY * gs;
        boxes.clear(); actions.clear();
        if (lectern != null) {   // the book on the lectern may change (or be taken by someone else)
            try {
                ItemStack b = (ItemStack) lectern.getClass().getMethod("getBook").invoke(lectern);
                if (b != seenBook) { seenBook = b; pages = pagesOf(b); }
            } catch (Throwable ignored) {}
        }
        int count = edit != null ? edit.size() : pages.size();
        if (left >= count && left > 0) left = Math.max(0, count - 1 - (count - 1) % 2);
        g.pose().pushMatrix();
        g.pose().scale(1f / gs, 1f / gs);
        try { draw(g); } finally { g.pose().popMatrix(); }
    }

    /** The cover's leather between its corners (Bedrock's book nine-slices have no middle row / column). */
    private void leather(GuiGraphicsExtractor g, float a, float b, float c, float d, int center) {
        int[] band = { 0xFF1D1607, 0xFF492B16, 0xFF603A22, 0xFF6F462A };
        for (int i = 0; i < band.length; i++) {
            float k = i * 0.5f;
            fillU(g, a + 14, b + k, c - 14, b + 8, band[i]);
            fillU(g, a + 14, d - 8, c - 14, d - k, band[i]);
            fillU(g, a + k, b + 14, a + 8, d - 14, band[i]);
            fillU(g, c - 8, b + 14, c - k, d - 14, band[i]);
        }
        if (center != 0) fillU(g, a + 7, b + 7, c - 7, d - 7, center);
    }

    private void draw(GuiGraphicsExtractor g) {
        if (signing) { cover(g); return; }
        float X1 = bx + 320, Y1 = by + 207;
        leather(g, bx, by, X1, Y1, 0);
        if (!nine(g, "book_back", bx, by, X1, Y1)) {
            fillU(g, bx, by, X1, Y1, 0xFF2A1A0E);
            fillU(g, bx + 2, by + 2, X1 - 2, Y1 - 2, 0xFF7A4A28);
            fillU(g, bx + 8, by + 6, X1 - 8, Y1 - 6, 0xFFFDF8EC);
        }
        // the paper: Bedrock's page edges and creases have no middle (it stretches their inner pixels), so the pages are filled first
        fillU(g, bx + 8, by + 6, X1 - 8, by + 200, 0xFFFDF8EC);
        if (!nine(g, "book_spine", bx + 156, by + 1, bx + 164, Y1 - 1)) fillU(g, bx + 158, by + 1, bx + 162, Y1 - 1, 0xFF9A8468);
        nine(g, "book_pageedge_left", bx + 7, by + 7, bx + 160, by + 198);
        nine(g, "book_pageedge_right", bx + 160, by + 7, bx + 313, by + 198);
        nine(g, "book_pagecrease_left", bx + 40, by + 5, bx + 160, by + 198);
        nine(g, "book_pagecrease_right", bx + 160, by + 5, bx + 280, by + 198);
        page(g, left, bx + 85);
        page(g, left + 1, bx + 235);

        // close (14 x 14, top right)
        float cx = X1 - 28, cy = by + 7;
        boolean ch = over(cx, cy, cx + 14, cy + 14);
        if (!image(g, ch ? "close_button_hover" : "close_button_default", cx, cy, 14, 14)) label(g, "x", cx + 7 - font.width("x") / 2f, cy + 3, 0xFF000000);
        hit(cx, cy, cx + 14, cy + 14, this::onClose);
        // page arrows (24 x 24, bottom corners)
        int count = edit != null ? edit.size() : pages.size();
        if (left > 0) arrow(g, "book_pageleft", bx + 7, by + 174, () -> turn(left - 2));
        if (left + 2 < count || (edit != null && count < 100)) arrow(g, "book_pageright", bx + 289, by + 174, () -> {
            if (edit != null) while (edit.size() < Math.min(100, left + 3)) edit.add("");   // writing on: new pages
            turn(left + 2);
        });
        if (lectern != null) takeButton(g);
        if (edit != null) {
            pageButtons(g, left, bx + 85);
            pageButtons(g, left + 1, bx + 235);
            lightButton(g, Component.translatable("book.signButton").getString(), by + 209, 100, () -> { signing = true; });
        }
    }

    /** One page: "Page X of Y" and its text (book_screen.json: label 13 down, text box 128 x 149 from 23 down). */
    private void page(GuiGraphicsExtractor g, int idx, float cx) {
        int count = edit != null ? edit.size() : pages.size();
        if (idx < 0 || idx >= count) return;
        String num = Component.translatable("book.pageIndicator", idx + 1, Math.max(count, 1)).getString();
        label(g, num, cx - font.width(num) / 2f, by + 13, 0xFFBCA387);
        float tx = cx - 64 + 3, ty = by + 23 + 3;
        try {
            Method split = null, text = null;
            for (Method m : font.getClass().getMethods()) if (m.getName().equals("split") && m.getParameterCount() == 2) split = m;
            for (Method m : g.getClass().getMethods())
                if (m.getName().equals("text") && m.getParameterCount() == 6 && m.getParameterTypes()[1].getName().endsWith("FormattedCharSequence")) text = m;
            Component body = edit != null ? Component.literal(edit.get(idx) + (idx == focus && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "")) : pages.get(idx);
            if (edit != null) {   // the page you write on: Bedrock's hover box, a click puts you there
                final int at = idx;
                if (over(cx - 64, by + 23, cx + 64, by + 172)) nine(g, "book_texteditbox_hover", cx - 64, by + 23, cx + 64, by + 172);
                hit(cx - 64, by + 23, cx + 64, by + 168, () -> focus = at);
            }
            List<?> lines = (List<?>) split.invoke(font, body, 122);
            int max = Math.min(lines.size(), 14);
            if (selAll && !signing && idx == focus && edit != null && !edit.get(idx).isEmpty()) {   // Ctrl+A: Bedrock's blue selection
                Method w = null;
                for (Method m : font.getClass().getMethods())
                    if (m.getName().equals("width") && m.getParameterCount() == 1 && m.getParameterTypes()[0].getName().endsWith("FormattedCharSequence")) w = m;
                for (int i = 0; i < max; i++) {
                    int lw = w == null ? 122 : (Integer) w.invoke(font, lines.get(i));
                    fillU(g, tx - 0.5f, ty + i * 10 - 1, tx + lw + 0.5f, ty + i * 10 + 9, 0xFF8EB8F0);
                }
            }
            for (int i = 0; i < max; i++) {
                g.pose().pushMatrix();
                g.pose().translate(px(tx), px(ty + i * 10));
                g.pose().scale(P, P);
                text.invoke(g, font, lines.get(i), 0, 0, 0xFF000000, false);
                g.pose().popMatrix();
            }
        } catch (Throwable t) { label(g, edit != null ? edit.get(idx) : pages.get(idx).getString(), tx, ty, 0xFF000000); }
    }

    private void arrow(GuiGraphicsExtractor g, String tex, float x, float y, Runnable r) {
        boolean hov = over(x, y, x + 24, y + 24);
        if (!image(g, tex + (hov ? "_hover" : "_default"), x, y, 24, 24))
            label(g, tex.endsWith("left") ? "<" : ">", x + 10, y + 8, hov ? 0xFF6A4A28 : 0xFFBCA387);
        hit(x, y, x + 24, y + 24, r);
    }

    private void takeButton(GuiGraphicsExtractor g) {
        lightButton(g, Component.translatable("lectern.take_book").getString(), by + 209, 100, () -> lecternButton(3));
    }

    /** Bedrock's light text button (at least min wide), centred under the book. */
    private void lightButton(GuiGraphicsExtractor g, String t, float y, float min, Runnable r) { lightButton(g, t, bx + 160, y, min, r); }

    private void lightButton(GuiGraphicsExtractor g, String t, float cxm, float y, float min, Runnable r) {
        float w = Math.max(min, font.width(t) + 12), h = 20, x = cxm - w / 2f;
        boolean hov = over(x, y, x + w, y + h);
        if (!nine(g, hov ? "button_borderless_lighthover" : "button_borderless_light", x, y, x + w, y + h)) {
            fillU(g, x, y, x + w, y + h, 0xFF1E1E1E);
            fillU(g, x + 0.5f, y + 0.5f, x + w - 0.5f, y + h - 0.5f, hov ? 0xFFDCDCDC : 0xFFC6C6C6);
        }
        label(g, t, x + w / 2f - font.width(t) / 2f, y + 6, 0xFF4C4C4C);
        hit(x, y, x + w, y + h, r);
    }

    /** A page's buttons while writing (book_screen.json page_buttons_panel): move left, add a page, delete it, move right. */
    private void pageButtons(GuiGraphicsExtractor g, int idx, float cx) {
        if (edit == null || idx >= edit.size()) return;
        boolean l = idx > 0, r = idx + 1 < edit.size();
        float w = (l ? 25 : 0) + 18 + 18 + (r ? 25 : 0), x = cx - w / 2f, y = by + 171;
        if (l) { iconButton(g, "book_shiftleft", x, y, 23, 16, "<", () -> { swap(idx, idx - 1); }); x += 25; }
        iconButton(g, "book_addtextpage", x, y, 16, 16, "+", () -> { if (edit.size() < 100) { edit.add(idx + 1, ""); focus = idx + 1; } }); x += 18;
        iconButton(g, "book_trash", x, y, 16, 16, "-", () -> {
            if (edit.size() > 1) edit.remove(idx); else edit.set(0, "");
            focus = Math.min(focus, edit.size() - 1);
        }); x += 18;
        if (r) iconButton(g, "book_shiftright", x, y, 23, 16, ">", () -> { swap(idx, idx + 1); });
    }

    private void swap(int a, int b) {
        String t = edit.get(a); edit.set(a, edit.get(b)); edit.set(b, t);
        focus = b;
        if (b < left || b > left + 1) turn(b);
    }

    private void iconButton(GuiGraphicsExtractor g, String tex, float x, float y, float w, float h, String alt, Runnable r) {
        boolean hov = over(x, y, x + w, y + h);
        String name = tex.equals("book_trash") ? (hov ? "trash_hover" : "book_trash_default") : tex + (hov ? "_hover" : "_default");
        if (!image(g, name, x, y, w, h)) label(g, alt, x + w / 2f - font.width(alt) / 2f, y + 4, hov ? 0xFF6A4A28 : 0xFFBCA387);
        hit(x, y, x + w, y + h, r);
    }

    /** Signing: the leather cover with the title box, the "by" author line, the warning, Sign and Close / Cancel. */
    private void cover(GuiGraphicsExtractor g) {
        float x0 = bx + 80, X1 = x0 + 160, Y1 = by + 207;
        leather(g, x0, by, X1, Y1, 0xFF6F462A);
        nine(g, "book_cover", x0, by, X1, Y1);
        float cx = x0 + 80;
        String head = Component.translatable("book.editTitle").getString();
        label(g, head, cx - font.width(head) / 2f, by + 30, 0xFFE8D7B0);
        boolean hov = over(x0 + 10, by + 46, X1 - 10, by + 60);
        fillU(g, x0 + 10, by + 46, X1 - 10, by + 60, hov ? 0x44FFFFFF : 0x22000000);
        String t = bookTitle.isEmpty() ? L.t("Type a title") : bookTitle;
        String shown = bookTitle.isEmpty() ? t : bookTitle + ((System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        if (selAll && !bookTitle.isEmpty()) fillU(g, cx - font.width(bookTitle) / 2f - 1, by + 48, cx + font.width(bookTitle) / 2f + 1, by + 58, 0xFF3A6EB5);
        label(g, shown, cx - font.width(t) / 2f, by + 49, bookTitle.isEmpty() ? 0xFFB09A78 : 0xFFFFFFFF);
        String by0 = Component.translatable("book.byAuthor", author).getString();
        label(g, by0, x0 + 13, by + 66, 0xFFE8D7B0);
        try {
            Method split = null;
            for (Method m : font.getClass().getMethods()) if (m.getName().equals("split") && m.getParameterCount() == 2) split = m;
            List<?> lines = (List<?>) split.invoke(font, Component.translatable("book.finalizeWarning"), 130);
            Method text = null;
            for (Method m : g.getClass().getMethods())
                if (m.getName().equals("text") && m.getParameterCount() == 6 && m.getParameterTypes()[1].getName().endsWith("FormattedCharSequence")) text = m;
            for (int i = 0; i < lines.size(); i++) {
                g.pose().pushMatrix();
                g.pose().translate(px(x0 + 15), px(by + 86 + i * 10));
                g.pose().scale(P, P);
                text.invoke(g, font, lines.get(i), 0, 0, 0xFFC8B8A0, false);
                g.pose().popMatrix();
            }
        } catch (Throwable ignored) {}
        float cbx = X1 - 19, cby = by + 5;
        boolean ch = over(cbx, cby, cbx + 14, cby + 14);
        if (!image(g, ch ? "close_button_hover" : "close_button_default", cbx, cby, 14, 14)) label(g, "x", cbx + 4, cby + 3, 0xFFFFFFFF);
        hit(cbx, cby, cbx + 14, cby + 14, () -> signing = false);
        lightButton(g, Component.translatable("book.finalizeButton").getString(), bx + 105, by + 211, 100, () -> {
            if (!bookTitle.isBlank()) { textInput(false); save(java.util.Optional.of(bookTitle.trim())); minecraft.gui.setScreen(null); }
        });
        lightButton(g, Component.translatable("gui.cancel").getString(), bx + 215, by + 211, 100, () -> signing = false);
    }

    /** Sends the pages (and the title when signing) like Java's book screen: trailing empty pages dropped. */
    private void save(java.util.Optional<String> title) {
        if (edit == null || ZOrevista.previewing) return;
        List<String> out = new ArrayList<>(edit);
        while (out.size() > 1 && out.get(out.size() - 1).isEmpty()) out.remove(out.size() - 1);
        try {
            Object pk = Class.forName("net.minecraft.network.protocol.game.ServerboundEditBookPacket").getConstructor(int.class, List.class, java.util.Optional.class).newInstance(slot, out, title);
            Object conn = minecraft.getClass().getMethod("getConnection").invoke(minecraft);
            for (Method m : conn.getClass().getMethods())
                if (m.getName().equals("send") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(pk)) { m.invoke(conn, pk); break; }
        } catch (Throwable t) { System.out.println("[Orevista/Book] save " + t); }
    }

    /** Would the page still fit (14 lines of the page's width) with this text? */
    private boolean fits(String text) {
        try {
            for (Method m : font.getClass().getMethods())
                if (m.getName().equals("split") && m.getParameterCount() == 2) return ((List<?>) m.invoke(font, Component.literal(text + "_"), 122)).size() <= 14 && text.length() <= 1024;
        } catch (Throwable ignored) {}
        return text.length() <= 256;
    }

    private void type(String add) {
        if (selAll) { clearSelected(); }
        if (signing) { if (bookTitle.length() + add.length() <= 15) bookTitle += add; return; }
        if (edit == null || focus >= edit.size()) return;
        String t = edit.get(focus) + add;
        if (fits(t)) edit.set(focus, t);
    }

    private String selectedText() { return signing ? bookTitle : edit != null && focus < edit.size() ? edit.get(focus) : ""; }

    private void clearSelected() {
        selAll = false;
        if (signing) bookTitle = "";
        else if (edit != null && focus < edit.size()) edit.set(focus, "");
    }

    private void clipboard(String set) {
        try {
            Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
            kh.getClass().getMethod("setClipboard", String.class).invoke(kh, set);
        } catch (Throwable ignored) {}
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (edit == null) return false;
        int cp;
        try { cp = e.codepoint(); } catch (Throwable t) { return true; }
        if (cp < 32 || cp == 127 || cp == 167) return true;
        type(new String(Character.toChars(cp)));
        return true;
    }

    private void lecternButton(int id) {
        if (lectern == null || ZOrevista.previewing) return;
        try {
            for (Method m : minecraft.gameMode.getClass().getMethods())
                if (m.getName().equals("handleInventoryButtonClick") && m.getParameterCount() == 2) { m.invoke(minecraft.gameMode, lectern.containerId, id); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Lectern] " + t); }
    }

    private void turn(int to) {
        if (to < 0 || to >= Math.max(1, edit != null ? edit.size() : pages.size())) return;
        left = to - to % 2;
        if (edit != null && (focus < left || focus > left + 1)) focus = left;
        lecternButton(100 + left);   // the lectern remembers the page (and redstone reads it)
    }

    // ---------------- input ----------------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        selAll = false;
        double ex = e.x() * gs, ey = e.y() * gs;
        for (int i = boxes.size() - 1; i >= 0; i--) {
            int[] b = boxes.get(i);
            if (ex >= b[0] && ex < b[2] && ey >= b[1] && ey < b[3]) { actions.get(i).run(); ZSound.click(); return true; }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy > 0) turn(left - 2); else if (dy < 0) turn(left + 2);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (edit != null) {
            if (k == ZKeys.ESC) { if (signing) signing = false; else onClose(); return true; }
            if (e.hasControlDown() && k == ZKeys.A) { selAll = !selectedText().isEmpty(); return true; }        // Ctrl+A: select everything
            if (e.hasControlDown() && (k == ZKeys.C || k == ZKeys.X)) {                                              // Ctrl+C / Ctrl+X
                if (selAll) { clipboard(selectedText()); if (k == ZKeys.X) clearSelected(); }
                return true;
            }
            if (selAll && (k == ZKeys.BACKSPACE || k == ZKeys.DELETE)) { clearSelected(); return true; }                        // delete the selection
            if (k == ZKeys.DELETE) return true;
            if (k == ZKeys.BACKSPACE) {   // backspace
                if (signing) { if (!bookTitle.isEmpty()) bookTitle = bookTitle.substring(0, bookTitle.length() - 1); }
                else if (focus < edit.size() && !edit.get(focus).isEmpty()) { String t = edit.get(focus); edit.set(focus, t.substring(0, t.offsetByCodePoints(t.length(), -1))); }
                return true;
            }
            if (ZKeys.enter(k) && !signing) { type("\n"); return true; }   // enter: new line
            boolean nav = k == ZKeys.RIGHT || k == ZKeys.LEFT || k == ZKeys.DOWN || k == ZKeys.UP || k == ZKeys.PAGEUP || k == ZKeys.PAGEDOWN || k == ZKeys.HOME || k == ZKeys.END;
            if (nav) selAll = false;
            if (k == ZKeys.V && e.hasControlDown()) {   // ctrl+V
                try { Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft); type(String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replace("\r", "").replace("§", "")); } catch (Throwable ignored) {}
                return true;
            }
            if (signing) return true;
            if (k == ZKeys.PAGEUP) { turn(left - 2); return true; }
            if (k == ZKeys.PAGEDOWN) { turn(left + 2); return true; }
            return true;
        }
        if (k == ZKeys.ESC || k == ZKeys.E) { onClose(); return true; }
        if (k == ZKeys.PAGEUP || k == ZKeys.LEFT) { turn(left - 2); return true; }   // page up, left
        if (k == ZKeys.PAGEDOWN || k == ZKeys.RIGHT) { turn(left + 2); return true; }   // page down, right
        return super.keyPressed(e);
    }

    @Override
    public void onClose() {
        if (edit != null) { textInput(false); save(java.util.Optional.empty()); }   // like Java: closing keeps what you wrote
        if (lectern != null) try { if (minecraft.player != null) minecraft.player.closeContainer(); } catch (Throwable ignored) {}
        minecraft.gui.setScreen(null);
    }
}
