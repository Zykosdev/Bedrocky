package dev.bedrockui.menu;

/** Bridge to the networking classes (compiled against Fabric's networking API). Missing API = emotes stay local. */
final class ZEmoteNet {
    private ZEmoteNet() {}
    private static java.lang.reflect.Method send;
    private static boolean looked;

    static void init() {
        try { Class.forName("dev.bedrockui.net.OrevistaNetClient").getMethod("init").invoke(null); } catch (Throwable t) { System.out.println("[Orevista] emotes stay local: " + t); }
    }

    private static java.lang.reflect.Method sendCape;
    static void sendCape(byte[] png) {
        try {
            if (sendCape == null) sendCape = Class.forName("dev.bedrockui.net.OrevistaNetClient").getMethod("sendCape", byte[].class);
            sendCape.invoke(null, (Object) png);
        } catch (Throwable ignored) {}
    }

    static void send(String id) {
        if (!looked) { looked = true; try { send = Class.forName("dev.bedrockui.net.OrevistaNetClient").getMethod("send", String.class); } catch (Throwable ignored) {} }
        try { if (send != null) send.invoke(null, id); } catch (Throwable ignored) {}
    }
}
