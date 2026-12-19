package dev.bedrockui.menu;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Bedrocky's own translations. The texts in the code are written in English and the English text itself is
 * the key. For another language Bedrocky reads /assets/orevista/i18n/&lt;code&gt;.json
 * ({"English text": "translation"}) and follows the language picked in Minecraft's Language settings.
 * Every Spanish variant (es_mx, es_ar, ...) uses es_es.json. A language without a file (or a text missing
 * from it) stays in English.
 *
 * Keys may carry a context so the same English word can be translated twice: "@weather|Clear".
 * Leading and trailing spaces are kept, so " of " and "of" share one entry.
 */
public final class L {
    private L() {}

    private static final Map<String, Map<String, String>> FILES = new HashMap<>();
    private static volatile String code = "en_us";
    private static volatile Map<String, String> table = null;
    private static long checkedAt;

    /** Minecraft's selected language code, e.g. "en_us" or "es_es". */
    public static String lang() {
        long now = System.currentTimeMillis();
        if (now - checkedAt > 250) {
            checkedAt = now;
            try {
                Object mc = Class.forName("net.minecraft.client.Minecraft").getMethod("getInstance").invoke(null);
                Object opts = mc.getClass().getField("options").get(mc);
                Object c = opts == null ? null : opts.getClass().getField("languageCode").get(opts);
                String s = c == null ? "en_us" : c.toString().toLowerCase(Locale.ROOT);
                if (!s.equals(code)) { code = s; table = null; }
            } catch (Throwable ignored) {}
            if (table == null) table = load(code);
        }
        return code;
    }

    public static boolean english() { return lang().startsWith("en"); }

    /** Locale for dates and numbers that follows the game language. */
    public static Locale locale() {
        String c = lang();
        int u = c.indexOf('_');
        return u < 0 ? Locale.forLanguageTag(c) : Locale.forLanguageTag(c.substring(0, u) + "-" + c.substring(u + 1).toUpperCase(Locale.ROOT));
    }

        /** The mod's shown name (inside it is still "orevista": id, folders, settings). */
    public static final String BRAND = "Bedrocky";

    /** Translate an English text to the game language. */
    public static String t(String en) {
        String v = t0(en);
        return v == null || (v.indexOf("revista") < 0 && v.indexOf("REVISTA") < 0) ? v : v.replace("Orevista", BRAND).replace("OREVISTA", BRAND.toUpperCase(java.util.Locale.ROOT));
    }

    private static String t0(String en) {
        if (en == null || en.isEmpty()) return en;
        lang();
        Map<String, String> m = table;
        String plain = en;
        if (en.charAt(0) == '@') { int bar = en.indexOf('|'); if (bar > 0) plain = en.substring(bar + 1); }
        if (m == null || m.isEmpty()) return plain;
        String v = m.get(en);
        if (v != null) return v;
        int a = 0, b = en.length();
        while (a < b && en.charAt(a) == ' ') a++;
        while (b > a && en.charAt(b - 1) == ' ') b--;
        if (a == 0 && b == en.length()) return plain;
        v = m.get(en.substring(a, b));
        return v == null ? plain : en.substring(0, a) + v + en.substring(b);
    }

    /** Translate, then String.format with the arguments ("%s", "%d"...). */
    public static String f(String en, Object... args) {
        try { return String.format(locale(), t(en), args); } catch (Throwable e) { return t(en); }
    }

    private static Map<String, String> load(String c) {
        synchronized (FILES) {
            if (c.startsWith("es")) c = "es_es";
            Map<String, String> m = FILES.get(c);
            if (m != null) return m;
            m = new HashMap<>();
            try (InputStream in = L.class.getResourceAsStream("/assets/orevista/i18n/" + c + ".json")) {
                if (in != null) parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), m);
            } catch (Throwable t) { System.out.println("[Orevista] i18n " + c + ": " + t); }
            FILES.put(c, m);
            return m;
        }
    }

    // ---- tiny JSON reader for a flat {"key": "value"} object ----
    private static void parse(String s, Map<String, String> out) {
        int[] p = { s.indexOf('{') + 1 };
        while (true) {
            skip(s, p);
            if (p[0] >= s.length() || s.charAt(p[0]) == '}') return;
            String k = str(s, p);
            skip(s, p); p[0]++; skip(s, p);   // ':'
            String v = str(s, p);
            out.put(k, v);
            skip(s, p);
            if (p[0] < s.length() && s.charAt(p[0]) == ',') p[0]++;
        }
    }

    private static void skip(String s, int[] p) { while (p[0] < s.length() && Character.isWhitespace(s.charAt(p[0]))) p[0]++; }

    private static String str(String s, int[] p) {
        StringBuilder b = new StringBuilder();
        int i = p[0] + 1;   // past the opening quote
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') break;
            if (c == '\\' && i < s.length()) {
                char e = s.charAt(i++);
                switch (e) {
                    case 'n' -> b.append('\n');
                    case 't' -> b.append('\t');
                    case 'r' -> b.append('\r');
                    case 'b' -> b.append('\b');
                    case 'f' -> b.append('\f');
                    case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                    default -> b.append(e);
                }
            } else b.append(c);
        }
        p[0] = i;
        return b.toString();
    }
}
