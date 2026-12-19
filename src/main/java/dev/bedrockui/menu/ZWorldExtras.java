package dev.bedrockui.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

public final class ZWorldExtras {
   static volatile String pendingFolder;
   static volatile ZWorldExtras.Extras pending;
   private static String openedFolder;
   private static ZWorldExtras.Extras current;
   private static int wait;
   private static boolean hudRegistered;

   private ZWorldExtras() {}

   static void created(String folder, Extras e) { pendingFolder = folder; pending = e; }

   /** The open world's extras (coordinates, days), made empty if the world never had any; null outside a world. */
    public static Extras live() {
        if (current == null && openedFolder != null) current = new Extras();
        return current;
    }

   /** Writes the open world's extras next to its level.dat. */
    public static void save() {
        Extras e = current;
        if (e == null) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            Object server = mc.getClass().getMethod("getSingleplayerServer").invoke(mc);
            if (server != null) write(worldDir(server).resolve("orevista.json").toFile(), e);
        } catch (Throwable t) { System.out.println("[Orevista/World] save " + t); }
    }

   private static Path worldDir(Object server) throws Exception {
        Object root = Class.forName("net.minecraft.world.level.storage.LevelResource").getField("ROOT").get(null);
        Path p = (Path) server.getClass().getMethod("getWorldPath", root.getClass()).invoke(server, root);
        return p.toAbsolutePath().normalize();
    }

   public static void tick(Minecraft mc) {
        Object server = null;
        try { server = mc.getClass().getMethod("getSingleplayerServer").invoke(mc); } catch (Throwable ignored) {}
        if (server == null || mc.player == null) { openedFolder = null; current = null; wait = 0; return; }
        if (openedFolder != null) return;
        if (++wait < 40) return;   // let the world settle (2 s)
        try {
            Path dir = worldDir(server);
            String folder = dir.getFileName().toString();
            openedFolder = folder;
            File f = dir.resolve("orevista.json").toFile();
            Extras e = null;
            boolean first = false;
            if (pending != null && folder.equals(pendingFolder)) { e = pending; pending = null; first = true; }
            else if (f.isFile()) e = read(f);
            current = e;
            if (e == null) return;
            if (e.alwaysDay) run(server, "time set day");   // "Always Day": the stopped clock stands at day
            if (first) {
                write(f, e);
                if (e.startMap) run(server, "give @a minecraft:map 1");
                if (!e.recipeUnlock) run(server, "recipe give @a *");
                if (e.multiplayer && e.lan) openLan(mc, server, e);
            }
        } catch (Throwable t) { System.out.println("[Orevista/World] " + t); }
    }

   private static Extras read(File f) {
        try {
            JsonObject o = JsonParser.parseString(Files.readString(f.toPath())).getAsJsonObject();
            Extras e = new Extras();
            e.coords = o.has("coords") && o.get("coords").getAsBoolean();
            e.days = o.has("days") && o.get("days").getAsBoolean();
            e.alwaysDay = o.has("alwaysDay") && o.get("alwaysDay").getAsBoolean();
            return e;
        } catch (Throwable t) { return null; }
    }

   private static void write(File var0, ZWorldExtras.Extras var1) {
      JsonObject jsonobject = new JsonObject();
      jsonobject.addProperty("coords", var1.coords);
      jsonobject.addProperty("days", var1.days);
      jsonobject.addProperty("alwaysDay", var1.alwaysDay);
      jsonobject.addProperty("startMap", var1.startMap);
      jsonobject.addProperty("recipeUnlock", var1.recipeUnlock);
      jsonobject.addProperty("multiplayer", var1.multiplayer);
      jsonobject.addProperty("lan", var1.lan);
      jsonobject.addProperty("access", var1.access);
      jsonobject.addProperty("permission", var1.permission);

      try {
         Files.writeString(var0.toPath(), jsonobject.toString());
      } catch (Throwable throwable) {
      }
   }

   private static void run(Object server, String cmd) {
        try {
            Runnable r = () -> {
                try {
                    Object commands = server.getClass().getMethod("getCommands").invoke(server);
                    Object src = server.getClass().getMethod("createCommandSourceStack").invoke(server);
                    for (Method m : commands.getClass().getMethods())
                        if (m.getName().equals("performPrefixedCommand") && m.getParameterCount() == 2) { m.invoke(commands, src, cmd); return; }
                } catch (Throwable t) { System.out.println("[Orevista/World] " + cmd + " " + t); }
            };
            server.getClass().getMethod("execute", Runnable.class).invoke(server, r);
        } catch (Throwable t) { System.out.println("[Orevista/World] " + t); }
    }

   private static void openLan(Minecraft mc, Object server, Extras e) {
        try {
            if ((Boolean) server.getClass().getMethod("isPublished").invoke(server)) return;
            int port = (Integer) Class.forName("net.minecraft.util.HttpUtil").getMethod("getAvailablePort").invoke(null);
            Class<?> scopeC = Class.forName("net.minecraft.server.MinecraftServer$MultiplayerScope");
            Object lan = scopeC.getField("LAN").get(null);
            boolean ok = (Boolean) server.getClass().getMethod("publishServer", scopeC, boolean.class, int.class).invoke(server, lan, e.permission == 2, port);
            if (ok && e.permission == 0) run(server, "defaultgamemode adventure");
            say(mc, ok ? L.t("Your world is open to LAN (port ") + port + ")" : L.t("Couldn't open the world to the local network"));
        } catch (Throwable t) { System.out.println("[Orevista/World] LAN " + t); }
    }

   private static void say(Minecraft mc, String s) {
        try {
            Object c = net.minecraft.network.chat.Component.literal(s);
            for (Method m : mc.player.getClass().getMethods())
                if (m.getName().equals("displayClientMessage") && m.getParameterCount() == 2) { m.invoke(mc.player, c, false); return; }
        } catch (Throwable ignored) {}
    }

   static void registerHud() {
        if (hudRegistered) return;
        hudRegistered = true;
        try {
            Class<?> el = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement");
            Object proxy = java.lang.reflect.Proxy.newProxyInstance(ZWorldExtras.class.getClassLoader(), new Class<?>[] { el }, (p, m, args) -> {
                if (m.getName().equals("extractRenderState") && args != null && args.length >= 1) draw((net.minecraft.client.gui.GuiGraphicsExtractor) args[0]);
                else if (m.getName().equals("hashCode")) return System.identityHashCode(p);
                else if (m.getName().equals("equals")) return p == args[0];
                else if (m.getName().equals("toString")) return "Orevista HUD";
                return null;
            });
            Class<?> reg = Class.forName("net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry");
            reg.getMethod("addLast", net.minecraft.resources.Identifier.class, el).invoke(null, net.minecraft.resources.Identifier.fromNamespaceAndPath("orevista", "world_info"), proxy);
        } catch (Throwable t) { System.out.println("[Orevista/World] HUD " + t); }
    }

   private static void draw(net.minecraft.client.gui.GuiGraphicsExtractor g) {
        Extras e = current;
        Minecraft mc = Minecraft.getInstance();
        if (e == null || !ZPrefs.worldHud || (!e.coords && !e.days) || mc.player == null) return;
        try {
            java.util.List<String> lines = new java.util.ArrayList<>();
            if (e.coords) {
                int x = (int) Math.floor((Double) mc.player.getClass().getMethod("getX").invoke(mc.player));
                int y = (int) Math.floor((Double) mc.player.getClass().getMethod("getY").invoke(mc.player));
                int z = (int) Math.floor((Double) mc.player.getClass().getMethod("getZ").invoke(mc.player));
                lines.add(L.t("Position: ") + x + ", " + y + ", " + z);
            }
            if (e.days) {
                Object level = mc.getClass().getField("level").get(mc);
                long t = (Long) level.getClass().getMethod("getDayTime").invoke(level);
                lines.add(L.t("Days played: ") + (t / 24000L));
            }
            var font = mc.font;
            int y = 4;
            for (String s : lines) {
                int w = font.width(s);
                g.fill(2, y - 2, 2 + w + 6, y + 10, 0x90000000);
                g.text(font, s, 5, y, 0xFFFFFFFF, false);
                y += 13;
            }
        } catch (Throwable ignored) {}
    }

   public static final class Extras {
      public boolean startMap;
      public boolean coords;
      public boolean days;
      public boolean recipeUnlock = true;
      public boolean multiplayer = true;
      public boolean lan = true;
      public boolean alwaysDay;
      public int access = 1;
      public int permission = 1;
   }
}
