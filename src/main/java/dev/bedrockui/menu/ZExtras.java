package dev.bedrockui.menu;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Finds the buttons that other mods (or future Minecraft versions) add to a vanilla screen,
 * so the Bedrock style replacement can show them too instead of losing them.
 */
final class ZExtras {
    private ZExtras() {}

    record Extra(String label, Runnable press) {}

    /** Translation key of a widget's message, or its plain text when it is not translatable. */
    static String key(Object widget) {
        try {
            Object msg = widget.getClass().getMethod("getMessage").invoke(widget);
            if (msg == null) return "";
            Object contents = msg.getClass().getMethod("getContents").invoke(msg);
            if (contents != null) {
                for (Method m : contents.getClass().getMethods())
                    if (m.getName().equals("getKey") && m.getParameterCount() == 0 && m.getReturnType() == String.class)
                        return String.valueOf(m.invoke(contents));
            }
            return String.valueOf(msg.getClass().getMethod("getString").invoke(msg));
        } catch (Throwable t) { return ""; }
    }

    static String label(Object widget) {
        try {
            Object msg = widget.getClass().getMethod("getMessage").invoke(widget);
            return msg == null ? "" : String.valueOf(msg.getClass().getMethod("getString").invoke(msg)).trim();
        } catch (Throwable t) { return ""; }
    }

    static Runnable presser(Object widget) {
        return () -> {
            try {
                for (Method m : widget.getClass().getMethods())
                    if (m.getName().equals("onPress") && m.getParameterCount() == 1) { m.invoke(widget, new Object[] { null }); return; }
                for (Method m : widget.getClass().getMethods())
                    if (m.getName().equals("onPress") && m.getParameterCount() == 0) { m.invoke(widget); return; }
            } catch (Throwable t) { System.out.println("[Orevista] extra button failed: " + t); }
        };
    }

    /**
     * Clickable buttons of the vanilla screen whose message key is not one we already show.
     * known: exact keys or prefixes ending in '*'.
     */
    static List<Extra> collect(Object vanillaScreen, Set<String> known) {
        List<Extra> out = new ArrayList<>();
        if (vanillaScreen == null) return out;
        try {
            List<?> kids = (List<?>) vanillaScreen.getClass().getMethod("children").invoke(vanillaScreen);
            for (Object w : new ArrayList<>(kids)) {
                if (w == null) continue;
                boolean button = false;
                for (Method m : w.getClass().getMethods()) if (m.getName().equals("onPress")) { button = true; break; }
                if (!button) continue;
                try { Object vis = w.getClass().getMethod("isActive").invoke(w); if (Boolean.FALSE.equals(vis)) continue; } catch (Throwable ignored) {}
                try { Object vis = w.getClass().getField("visible").get(w); if (Boolean.FALSE.equals(vis)) continue; } catch (Throwable ignored) {}
                String k = key(w), label = label(w);
                if (label.isEmpty() || isKnown(k, known) || isKnown(label, known)) continue;
                out.add(new Extra(label, presser(w)));
            }
        } catch (Throwable t) { System.out.println("[Orevista] extra buttons: " + t); }
        return out;
    }

    private static boolean isKnown(String k, Set<String> known) {
        if (k == null) return true;
        for (String s : known) {
            if (s.endsWith("*") ? k.startsWith(s.substring(0, s.length() - 1)) : k.equalsIgnoreCase(s)) return true;
        }
        return false;
    }
}
