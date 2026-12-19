package dev.bedrockui.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntConsumer;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ZEdit extends Screen {
   private final ZPlay play;
   private final ZPlay.World w;
   private final Path dir;
   private int tab;
   private int packTab;
   private float scroll;
   private int contentH;
   private final List<int[]> hitBoxes = new ArrayList<>();
   private final List<Runnable> hitActions = new ArrayList<>();
   private String name;
   private boolean editing;
   private boolean confirmDelete;
   private boolean changed;
   private volatile boolean busy;
   private volatile String status;
   private volatile long statusUntil;
   private volatile ZEdit.Info info;
   private boolean dirty;
   private boolean modeChanged;
   private int W;
   private int H;
   private int topH;
   private int leftW;
   private int pad;
   private int rightX;
   private int cx0;
   private int cx1;
   private int sp;
   private int sepH;
   private float ts;
   private float lh;
   private int mx;
   private int my;
   private boolean picker;
   private float pickScroll;
   private int pickContentH;
   private volatile List<Path> shots;
   private final Map<Path, ZFriends.Tex> thumbs = new ConcurrentHashMap<>();
   private final Map<Path, BufferedImage> small = new ConcurrentHashMap<>();
   private int editNum;
   private String numBuf = "";
   private final Runnable numAction = () -> {};
   private final Runnable fieldAction = () -> {
      this.editing = true;
      this.textInput(true);
   };
   static final String[] IC_GEAR = new String[]{
      "................",
      ".aaaaaaaaaaaaaa.",
      ".acccccccccccca.",
      ".acbccbccbaaaca.",
      ".acbccbccainaca.",
      ".adddbddajmadda.",
      ".addddeafgadeda.",
      ".adeedafgadddda.",
      ".adddafgaddddda.",
      ".addafgadddedda.",
      ".adahladdedddda.",
      ".aakhadddddeeda.",
      ".adaaddeeddddda.",
      ".adddddddddddda.",
      ".aaaaaaaaaaaaaa.",
      "................"
   };
   static final String[] IC_PICTURE = new String[]{
      "...........aa...",
      "..........aaaa..",
      "aaaaaaaa.aaaa...",
      "a......aaaaa....",
      "a.....aaaaa.....",
      "a.....aaaa..a...",
      "a.....aa....a...",
      "a...........a...",
      "a..a........a...",
      "a.aaa....a..a...",
      "aaaaaa..aaa.a...",
      "aaaaaaaaaaaaa...",
      "aaaaaaaaaaaaa...",
      "aaaaaaaaaaaaa...",
      "................",
      "................"
   };
   static final int[] IC_PICTURE_P = new int[]{-1};
   static final int[] IC_GEAR_P = new int[]{
      -14803426, -11567325, -9129936, -7710164, -9812959, -538310, -2517220, -861000, -1544065, -3618356, -11184806, -2969480, -7368556, -3911585
   };
   static final String[] IC_ADV = new String[]{
      "................",
      ".aaaaaaaaaaaaaa.",
      ".abbbbbbbbbbbba.",
      ".abccccccccccba.",
      ".abbbbbbbbbbbba.",
      ".abaaaaaaaaaaba.",
      ".abaddddddddaba.",
      ".abaddddddddaba.",
      ".abaddeeeeddaba.",
      ".abadeeffeedaba.",
      ".abaeeffffeeaba.",
      ".abaaaaaaaaaaba.",
      ".abbbbbbbbbbbba.",
      ".aaaaaaaaaaaaaa.",
      "................",
      "................"
   };
   static final int[] IC_ADV_P = new int[]{-14803426, -6645092, -10855844, -13948117, -1007584, -8080};
   static final String[] IC_PACK = new String[]{
      "................",
      ".aaaaaaaaaaaaaa.",
      ".abbbbbbbbbbbba.",
      ".abccbbbbbbccba.",
      ".abccbbbbbbccba.",
      ".abbbbbbbbbbbba.",
      ".abbbbccccbbbba.",
      ".abbbccccccbbba.",
      ".abbbccbbccbbba.",
      ".abbbbbbbbbbbba.",
      ".abbbbbbbbbbbba.",
      ".aaaaaaaaaaaaaa.",
      "................",
      "................",
      "................",
      "................"
   };
   static final int[] IC_PACK_P = new int[]{-12968118, -6262592, -10867088};

   public ZEdit(ZPlay play, ZPlay.World w) {
        super(Component.literal(L.t("Edit World")));
        this.play = play;
        this.w = w;
        this.name = w.name;
        this.dir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("saves").resolve(w.id);
        Thread t = new Thread(this::loadInfo, "ans-edit-world");
        t.setDaemon(true);
        t.start();
    }

   @Override public boolean isPauseScreen() { return false; }

   // ---------- data ----------

    private void loadInfo() {
        Info in = new Info();
        try {
            Object gm = call(w.summary, "getGameMode");
            if (gm != null) in.gameMode = String.valueOf(call(gm, "name") != null ? call(gm, "name") : gm).toUpperCase();
            Object cmd = call(w.summary, "hasCommands");
            if (cmd instanceof Boolean b) in.commands = b;
            Object level = null;
            for (String f : new String[] { "level.dat", "level.dat_old" }) {
                Path p = dir.resolve(f);
                if (Files.isRegularFile(p)) { try { level = readNbt(p); break; } catch (Throwable ignored) {} }
            }
            if (level != null) {
                Object seed = findKey(level, "seed", Long.class);
                if (seed != null) in.seed = String.valueOf(seed);
                Object d = findKey(level, "Difficulty", Byte.class);
                if (d instanceof Byte b) in.difficulty = new String[] { "PEACEFUL", "EASY", "NORMAL", "HARD" }[Math.max(0, Math.min(3, b))];
                if (in.difficulty == null) { Object ds = findKey(level, "difficulty", String.class); if (ds != null) in.difficulty = String.valueOf(ds).toUpperCase(); }
                if (in.gameMode == null) {
                    Object gt = findKey(level, "GameType", Integer.class);
                    if (gt instanceof Integer i) in.gameMode = new String[] { "SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR" }[Math.max(0, Math.min(3, i))];
                }
                Object dp = findKey(level, "DataPacks", Map.class);
                if (dp instanceof Map<?, ?> m) {
                    if (m.get("Enabled") instanceof List<?> l) for (Object o : l) in.enabled.add(String.valueOf(o));
                    if (m.get("Disabled") instanceof List<?> l) for (Object o : l) in.disabled.add(String.valueOf(o));
                }
            }
            if (in.seed == null) {
                Path data = dir.resolve("data");
                if (Files.isDirectory(data)) try (var s = Files.walk(data, 3)) {
                    for (Path p : (Iterable<Path>) s.filter(x -> x.toString().endsWith(".dat") && x.getFileName().toString().contains("gen"))::iterator) {
                        try { Object v = findKey(readNbt(p), "seed", Long.class); if (v != null) { in.seed = String.valueOf(v); break; } } catch (Throwable ignored) {}
                    }
                }
            }
            loadSettings(in);
        } catch (Throwable t) { System.out.println("[Orevista/Edit] info " + t); }
        info = in;
        try (var s = Files.walk(dir)) {
            in.size = s.filter(Files::isRegularFile).mapToLong(p -> { try { return Files.size(p); } catch (IOException e) { return 0; } }).sum();
        } catch (Throwable t) { in.size = 0; }
    }

   private void loadSettings(Info in) {
        try {
            ZNbt.Tag data = ZNbt.at(ZNbt.read(dir.resolve("level.dat")), "Data");
            ZNbt.Tag gt = ZNbt.at(data, "GameType");
            if (gt != null && gt.value instanceof Integer i) { in.gameType = i; in.gameMode = new String[] { "SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR" }[Math.max(0, Math.min(3, i))]; }
            ZNbt.Tag ac = ZNbt.at(data, "allowCommands");
            if (ac != null && ac.value instanceof Byte b) in.commands = b != 0;
            ZNbt.Tag u = ZNbt.at(data, "singleplayer_uuid");
            if (u != null && u.value instanceof int[] a && a.length == 4) {
                java.util.UUID id = new java.util.UUID(((long) a[0] << 32) | (a[1] & 0xFFFFFFFFL), ((long) a[2] << 32) | (a[3] & 0xFFFFFFFFL));
                in.player = id + ".dat";
            }
        } catch (Throwable t) { System.out.println("[Orevista/Edit] level " + t); }
        try {
            Path gr = dir.resolve("data").resolve("minecraft").resolve("game_rules.dat");
            if (Files.isRegularFile(gr)) {
                ZNbt.Tag d = ZNbt.at(ZNbt.read(gr), "data");
                if (d != null && d.type == 10) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    for (Map.Entry<String, ZNbt.Tag> e : d.map().entrySet()) m.put(e.getKey(), e.getValue().value);
                    in.rules = m;
                }
            }
        } catch (Throwable t) { System.out.println("[Orevista/Edit] rules " + t); }
        try {
            Path ej = dir.resolve("orevista.json");
            if (Files.isRegularFile(ej)) {
                com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(Files.readString(ej)).getAsJsonObject();
                in.coords = o.has("coords") && o.get("coords").getAsBoolean();
                in.days = o.has("days") && o.get("days").getAsBoolean();
                in.alwaysDay = o.has("alwaysDay") && o.get("alwaysDay").getAsBoolean();
            }
        } catch (Throwable t) { System.out.println("[Orevista/Edit] extras " + t); }
    }

   private boolean rb(String n, boolean def) { Info in = info; Object v = in == null || in.rules == null ? null : in.rules.get("minecraft:" + n); return v instanceof Byte b ? b != 0 : def; }

   private int ri(String n, int def) { Info in = info; Object v = in == null || in.rules == null ? null : in.rules.get("minecraft:" + n); return v instanceof Integer i ? i : def; }

   private boolean rulesOk() { Info in = info; return in != null && in.rules != null; }

   private void setB(String n, boolean v) { if (!rulesOk()) return; info.rules.put("minecraft:" + n, (byte) (v ? 1 : 0)); dirty = true; }

   private void setI(String n, int v) { if (!rulesOk()) return; info.rules.put("minecraft:" + n, v); dirty = true; }

   private void flipB(String n, boolean def) { setB(n, !rb(n, def)); }

   private void saveSettings() {
      ZEdit.Info zedit$info = this.info;
      if (this.dirty && zedit$info != null) {
         this.dirty = false;

         try {
            Path path = this.dir.resolve("level.dat");
            ZNbt.Tag znbt$tag = ZNbt.read(path);
            ZNbt.Tag znbt$tag1 = ZNbt.at(znbt$tag, "Data");
            if (znbt$tag1 != null) {
               if (zedit$info.gameType >= 0) {
                  znbt$tag1.map().put("GameType", new ZNbt.Tag((byte)3, zedit$info.gameType));
               }

               znbt$tag1.map().put("allowCommands", new ZNbt.Tag((byte)1, (byte)(zedit$info.commands ? 1 : 0)));
               String s = zedit$info.difficulty == null ? null : zedit$info.difficulty.toLowerCase(Locale.ROOT);
               ZNbt.Tag znbt$tag2 = ZNbt.at(znbt$tag1, "difficulty_settings");
               if (s != null && znbt$tag2 != null && znbt$tag2.type == 10) {
                  znbt$tag2.map().put("difficulty", new ZNbt.Tag((byte)8, s));
               } else if (s != null) {
                  int i = List.of("peaceful", "easy", "normal", "hard").indexOf(s);
                  if (i >= 0) {
                     znbt$tag1.map().put("Difficulty", new ZNbt.Tag((byte)1, (byte)i));
                  }
               }

               ZNbt.save(path, znbt$tag);
            }
         } catch (Throwable throwable3) {
            System.out.println("[Orevista/Edit] save level " + throwable3);
            this.say(L.t("The settings couldn't be saved"));
         }

         if (zedit$info.rules != null) {
            try {
               Path path1 = this.dir.resolve("data").resolve("minecraft").resolve("game_rules.dat");
               ZNbt.Tag znbt$tag3 = ZNbt.read(path1);
               ZNbt.Tag znbt$tag5 = ZNbt.at(znbt$tag3, "data");
               if (znbt$tag5 != null) {
                  for (Entry entry : zedit$info.rules.entrySet()) {
                     Object object = entry.getValue();
                     if (object instanceof Byte obyte) {
                        znbt$tag5.map().put((String)entry.getKey(), new ZNbt.Tag((byte)1, obyte));
                     } else if (object instanceof Integer integer) {
                        znbt$tag5.map().put((String)entry.getKey(), new ZNbt.Tag((byte)3, integer));
                     }
                  }

                  ZNbt.save(path1, znbt$tag3);
               }
            } catch (Throwable throwable2) {
               System.out.println("[Orevista/Edit] save rules " + throwable2);
            }
         }

         if (this.modeChanged && zedit$info.player != null && zedit$info.gameType >= 0) {
            try {
               Path path2 = this.dir.resolve("players").resolve("data").resolve(zedit$info.player);
               if (Files.isRegularFile(path2)) {
                  ZNbt.Tag znbt$tag4 = ZNbt.read(path2);
                  znbt$tag4.map().put("playerGameType", new ZNbt.Tag((byte)3, zedit$info.gameType));
                  ZNbt.save(path2, znbt$tag4);
               }
            } catch (Throwable throwable1) {
               System.out.println("[Orevista/Edit] save player " + throwable1);
            }
         }

         try {
            Path path3 = this.dir.resolve("orevista.json");
            JsonObject jsonobject = Files.isRegularFile(path3) ? JsonParser.parseString(Files.readString(path3)).getAsJsonObject() : new JsonObject();
            jsonobject.addProperty("coords", zedit$info.coords);
            jsonobject.addProperty("days", zedit$info.days);
            jsonobject.addProperty("alwaysDay", zedit$info.alwaysDay);
            Files.writeString(path3, jsonobject.toString());
         } catch (Throwable throwable) {
            System.out.println("[Orevista/Edit] save extras " + throwable);
         }

         this.changed = true;
      }
   }

   private static Object call(Object o, String n) {
        if (o == null) return null;
        try { return o.getClass().getMethod(n).invoke(o); } catch (Throwable t) { return null; }
    }

   // Minimal read-only NBT reader (level.dat is gzip compressed NBT)
    static Object readNbt(Path p) throws IOException {
        try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new java.util.zip.GZIPInputStream(Files.newInputStream(p))))) {
            byte t = in.readByte();
            if (t == 0) return null;
            in.readUTF();
            return tag(in, t);
        }
    }

   private static Object tag(DataInputStream in, byte t) throws IOException {
        switch (t) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: { int n = in.readInt(); in.skipNBytes(n); return "bytes"; }
            case 8: return in.readUTF();
            case 9: { byte et = in.readByte(); int n = in.readInt(); List<Object> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(tag(in, et)); return l; }
            case 10: { Map<String, Object> m = new LinkedHashMap<>(); while (true) { byte ct = in.readByte(); if (ct == 0) break; String k = in.readUTF(); m.put(k, tag(in, ct)); } return m; }
            case 11: { int n = in.readInt(); in.skipNBytes(4L * n); return "ints"; }
            case 12: { int n = in.readInt(); in.skipNBytes(8L * n); return "longs"; }
            default: throw new IOException("bad nbt tag " + t);
        }
    }

   private static Object findKey(Object node, String key, Class<?> type) {
        if (node instanceof Map<?, ?> m) {
            for (Map.Entry<?, ?> e : m.entrySet())
                if (String.valueOf(e.getKey()).equalsIgnoreCase(key) && type.isInstance(e.getValue())) return e.getValue();
            for (Object v : m.values()) { Object r = findKey(v, key, type); if (r != null) return r; }
        } else if (node instanceof List<?> l) {
            for (Object v : l) { Object r = findKey(v, key, type); if (r != null) return r; }
        }
        return null;
    }

   // ---------- actions ----------

    private Object access(String id) throws Exception {
        Object source = minecraft.getClass().getMethod("getLevelSource").invoke(minecraft);
        for (String n : new String[] { "validateAndCreateAccess", "createAccess" }) {
            for (Method m : source.getClass().getMethods())
                if (m.getName().equals(n) && m.getParameterCount() == 1 && m.getParameterTypes()[0] == String.class) return m.invoke(source, id);
        }
        throw new NoSuchMethodException("createAccess");
    }

   private static void close(Object a) { try { if (a instanceof AutoCloseable c) c.close(); } catch (Throwable ignored) {} }

   private void say(String s) { status = s; statusUntil = System.currentTimeMillis() + 4000; }

   private void saveName() {
        editing = false;
        String n = name.trim();
        if (n.isEmpty()) { name = w.name; return; }
        if (n.equals(w.name)) return;
        Object a = null;
        try {
            a = access(w.id);
            a.getClass().getMethod("renameLevel", String.class).invoke(a, n);
            w.name = n; name = n; changed = true;
            say(L.t("Name saved"));
        } catch (Throwable t) { System.out.println("[Orevista/Edit] rename " + t); say(L.t("Couldn't rename the world")); name = w.name; }
        finally { close(a); }
    }

   private void back() {
        if (editing) saveName();
        commitNum();
        saveSettings();
        if (changed) play.refresh();
        minecraft.gui.setScreen(play);
    }

   private void playWorld() {
        if (editing) saveName();
        commitNum();
        saveSettings();
        play.playWorld(w);
    }

   private void copySeed() {
        Info in = info;
        if (in == null || in.seed == null) return;
        try {
            Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
            kh.getClass().getMethod("setClipboard", String.class).invoke(kh, in.seed);
            say(L.t("Seed copied"));
        } catch (Throwable t) { System.out.println("[Orevista/Edit] clipboard " + t); }
    }

   private void openFolder(Path p) {
        ZPrefs.openFolder(p.toFile());
    }

   private void exportWorld() {
        if (busy) return;
        busy = true; say(L.t("Exporting world…"));
        Thread t = new Thread(() -> {
            Object a = null;
            try {
                a = access(w.id);
                Method m = null;
                for (Method k : a.getClass().getMethods()) if (k.getName().equals("makeWorldBackup") && k.getParameterCount() == 0) m = k;
                if (m == null) throw new NoSuchMethodException("makeWorldBackup");
                m.invoke(a);
                say(L.t(".zip copy saved to the \"backups\" folder"));
            } catch (Throwable e) { System.out.println("[Orevista/Edit] export " + e); say(L.t("Couldn't export the world")); }
            finally { close(a); busy = false; }
        }, "ans-export-world");
        t.setDaemon(true); t.start();
    }

   private void duplicateWorld() {
        if (busy) return;
        busy = true; say(L.t("Copying world…"));
        Thread t = new Thread(() -> {
            try {
                Path saves = dir.getParent();
                String base = w.id + L.t(" (copy)");
                String id = base; int i = 2;
                while (Files.exists(saves.resolve(id))) id = base + " " + i++;
                Path target = saves.resolve(id);
                try (var s = Files.walk(dir)) {
                    for (Path src : (Iterable<Path>) s::iterator) {
                        if (src.getFileName().toString().equals("session.lock")) continue;
                        Path dst = target.resolve(dir.relativize(src).toString());
                        if (Files.isDirectory(src)) Files.createDirectories(dst);
                        else Files.copy(src, dst, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
                    }
                }
                final String newId = id;
                ((java.util.concurrent.Executor) (Object) minecraft).execute(() -> {
                    Object a = null;
                    try { a = access(newId); a.getClass().getMethod("renameLevel", String.class).invoke(a, w.name + L.t(" (copy)")); }
                    catch (Throwable e) { System.out.println("[Orevista/Edit] rename copy " + e); }
                    finally { close(a); }
                });
                changed = true;
                say(L.t("World copied: ") + w.name + L.t(" (copy)"));
            } catch (Throwable e) { System.out.println("[Orevista/Edit] duplicate " + e); say(L.t("Couldn't duplicate the world")); }
            finally { busy = false; }
        }, "ans-duplicate-world");
        t.setDaemon(true); t.start();
    }

   private void deleteWorld() {
        confirmDelete = false;
        Object a = null;
        try {
            a = access(w.id);
            a.getClass().getMethod("deleteLevel").invoke(a);
            close(a); a = null;
            play.refresh();
            minecraft.gui.setScreen(play);
        } catch (Throwable t) { System.out.println("[Orevista/Edit] delete " + t); say(L.t("Couldn't delete the world")); }
        finally { close(a); }
    }

   @Override
    protected void init() {
        W = width; H = height;
        topH = Math.round(H * 0.083f);
        leftW = Math.round(W * 0.328f);
        pad = Math.round(W * 0.021f);
        rightX = leftW + Math.max(3, Math.round(W * 0.006f));
        cx0 = rightX + Math.round(W * 0.025f);
        cx1 = W - Math.round(W * 0.025f);
        sp = Math.round(H * 0.03f);
        sepH = Math.max(2, Math.round(H / 270f));
        ts = ZText.crisp(Math.max(0.75f, H / 330f));
        lh = 9 * ts;
    }

   private void hit(int x0, int y0, int x1, int y1, Runnable r) {
        if (y1 <= topH + 3) return;
        hitBoxes.add(new int[] { x0, Math.max(y0, topH + 3), x1, y1 });
        hitActions.add(r);
    }

   private boolean over(int x0, int y0, int x1, int y1) { return mx >= x0 && mx < x1 && my >= y0 && my < y1 && my > topH + 3; }

   private void text(GuiGraphicsExtractor g, String s, float x, float cy, float sc, int col, boolean center) {
        ZText.draw(g, font(), s, x, cy, sc, col, center, false);
    }

   private void bold(GuiGraphicsExtractor g, String s, float x, float cy, float sc, int col, boolean center) {
        ZText.draw(g, font(), s, x, cy, sc, col, center, true);
    }

   private net.minecraft.client.gui.Font font() { return minecraft.font; }

   private List<String> wrap(String s, float maxW, float sc) { return ZText.wrap(font(), s, maxW, ZText.crisp(sc)); }

   private void button(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, String var6, int var7, Runnable var8) {
      boolean flag = var8 != null && this.over(var2, var3, var2 + var4, var3 + var5) && !this.confirmDelete;
      int i;
      int j;
      int k;
      int l;
      switch (var7) {
         case 1:
            i = flag ? -11887565 : -12810969;
            j = -14856941;
            k = -9649335;
            l = -1;
            break;
         case 2:
            i = flag ? -2078648 : -3130822;
            j = -8774628;
            k = -1544080;
            l = -1;
            break;
         case 3:
            i = -5131595;
            j = -7631987;
            k = -3749943;
            l = -9539728;
            break;
         case 4:
            i = -5131595;
            j = -5131595;
            k = -5131595;
            l = -9539728;
            break;
         case 5:
            i = flag ? -10724001 : -12039862;
            j = -13553101;
            k = -9605520;
            l = -1;
            break;
         case 6:
            i = -13553101;
            j = -13553101;
            k = -13553101;
            l = -1;
            break;
         case 7:
            i = -12810969;
            j = -12810969;
            k = -12810969;
            l = -1;
            break;
         default:
            i = flag ? -5131595 : -3092012;
            j = -10987430;
            k = -723207;
            l = -13948117;
      }

      int i1 = Math.max(2, var5 / 14);
      boolean flag1 = var7 == 4 || var7 == 6 || var7 == 7;
      int j1 = flag1 ? var3 + i1 : var3;
      KxFx.fill(var1, var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var5 + 1, -14803426);
      if (flag1) {
         KxFx.fill(var1, var2, var3, var2 + var4, var3 + i1, -14803426);
      }

      KxFx.fill(var1, var2, j1, var2 + var4, var3 + var5, j);
      KxFx.fill(var1, var2, j1, var2 + var4, var3 + var5 - (flag1 ? 0 : i1), i);
      KxFx.fill(var1, var2, j1, var2 + var4, j1 + 1, k);
      float f = j1 + (var3 + var5 - (flag1 ? 0 : i1) - j1) / 2.0F;
      ZText.boxLabel(var1, this.font(), var6, var2 + var4 / 2.0F, f, var4 - Math.max(8.0F, var4 * 0.06F), var5 - i1 - 2, this.ts, l);
      if (flag1) {
         int k1 = Math.round(Math.min(var4 * 0.25F, this.font().width(var6) * this.ts * 0.45F + 6.0F));
         KxFx.fill(var1, var2 + var4 / 2 - k1 / 2, var3 + var5 - Math.max(2, i1 / 1) - 2, var2 + var4 / 2 + k1 / 2, var3 + var5 - 2, var7 == 4 ? -9539728 : -1);
      }

      if (var8 != null) {
         this.hit(var2, var3, var2 + var4, var3 + var5, var8);
      }
   }

   private void toggle(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, boolean var6, boolean var7, boolean var8) {
      ZToggle.draw(var1, var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var5 + 1, var6, var7);
      if (var8) {
         int[] aint = ZToggle.knob(var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var5 + 1, var6);
         int[] aint1 = var7 ? new int[]{-9539728, -7631987, -5131595} : new int[]{-10987430, -7631987, -1644309};
         float f = Math.min(aint[2] - aint[0], aint[3] - aint[1]) * 0.8F;
         ZModIcons.drawIcon(var1, ZPlay.HEART, aint1, (aint[0] + aint[2]) / 2.0F - f / 2.0F, (aint[1] + aint[3]) / 2.0F - f / 2.0F, f);
      }
   }

   private void sep(GuiGraphicsExtractor var1, int var2) {
      KxFx.fill(var1, this.rightX, var2, this.W, var2 + this.sepH, -13421515);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      this.mx = var2;
      this.my = var3;
      this.hitBoxes.clear();
      this.hitActions.clear();
      KxFx.fill(var1, this.rightX, this.topH, this.W, this.H, -12039862);
      int i = this.topH + 3;
      int j = Math.round(i - this.scroll);

      int k = switch (this.tab) {
         case 1 -> this.advanced(var1, j);
         case 2 -> this.cheats(var1, j);
         default -> this.general(var1, j);
      };
      this.contentH = k - j;
      int l = this.H - i;
      if (this.contentH > l) {
         int i1 = Math.max(20, l * l / this.contentH);
         int j1 = i + Math.round((l - i1) * (this.scroll / (this.contentH - l)));
         KxFx.fill(var1, this.W - 5, j1, this.W - 1, j1 + i1, -1644309);
      }

      this.left(var1);
      KxFx.fill(var1, 0, 0, this.W, this.topH, -1644309);
      KxFx.fill(var1, 0, this.topH, this.W, this.topH + 3, -5131595);
      int k1 = Math.round(this.W * 0.042F);
      if (this.over(0, -1, k1, this.topH) || this.my <= this.topH && this.mx < k1) {
         KxFx.fill(var1, 0, 0, k1, this.topH, -3092012);
      }

      ZModIcons.drawIcon(var1, ZPlay.IC_BACK, ZPlay.IC_BACK_P, k1 / 2.0F - this.topH * 0.25F, this.topH * 0.25F, this.topH * 0.5F);
      this.hitBoxes.add(new int[]{0, 0, k1, this.topH});
      this.hitActions.add(this::back);
      ZText.fit(var1, this.font(), L.t("EDIT WORLD"), this.W / 2.0F, this.topH / 2.0F, this.W * 0.6F, this.ts * 1.25F, -13948117, true, true);
      String s = this.status;
      if (s != null && (this.busy || System.currentTimeMillis() < this.statusUntil)) {
         float f = this.font().width(s) * this.ts + 24.0F;
         float f1 = this.lh + 16.0F;
         float f2 = this.rightX + (this.W - this.rightX - f) / 2.0F;
         float f3 = this.H - f1 - 12.0F;
         KxFx.fill(var1, Math.round(f2), Math.round(f3), Math.round(f2 + f), Math.round(f3 + f1), -300016098);
         this.text(var1, s, f2 + 12.0F, f3 + f1 / 2.0F, this.ts, -1, false);
      }

      if (this.confirmDelete) {
         this.confirm(var1);
      } else if (this.picker) {
         this.picker(var1);
      }
   }

   private Path shotsDir() { return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("screenshots"); }

   private void openPicker() {
        if (editing) saveName();
        commitNum();
        picker = true; pickScroll = 0;
        if (shots != null) return;
        Thread t = new Thread(() -> {   // the newest 30 screenshots, made small for the list
            List<Path> l = new ArrayList<>();
            try (var st = Files.list(shotsDir())) {
                st.filter(p -> { String n = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT); return n.endsWith(".png") || n.endsWith(".jpg"); })
                  .sorted((a, b) -> { try { return Files.getLastModifiedTime(b).compareTo(Files.getLastModifiedTime(a)); } catch (IOException e) { return 0; } })
                  .limit(30).forEach(l::add);
            } catch (Throwable ignored) {}
            shots = l;
            for (Path p : l) {
                try {
                    java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(p.toFile());
                    if (img == null) continue;
                    int tw = 320, th = Math.max(1, Math.round(img.getHeight() * 320f / img.getWidth()));
                    java.awt.image.BufferedImage sm = new java.awt.image.BufferedImage(tw, th, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                    java.awt.Graphics2D gr = sm.createGraphics();
                    gr.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    gr.drawImage(img, 0, 0, tw, th, null); gr.dispose();
                    small.put(p, sm);
                } catch (Throwable ignored) {}
            }
        }, "ans-world-pictures");
        t.setDaemon(true); t.start();
    }

   private void picker(GuiGraphicsExtractor var1) {
      KxFx.fill(var1, 0, 0, this.W, this.H, -1442840576);
      this.hitBoxes.clear();
      this.hitActions.clear();
      this.hitBoxes.add(new int[]{0, 0, this.W, this.H});
      this.hitActions.add(() -> {});
      int i = Math.round(this.W * 0.62F);
      int j = Math.round(this.H * 0.78F);
      int k = (this.W - i) / 2;
      int l = (this.H - j) / 2;
      int i1 = Math.round(this.H * 0.085F);
      KxFx.fill(var1, k - 1, l - 1, k + i + 1, l + j + 1, -14803426);
      KxFx.fill(var1, k, l, k + i, l + j, -12039862);
      KxFx.fill(var1, k, l, k + i, l + i1, -1644309);
      KxFx.fill(var1, k, l + i1, k + i, l + i1 + 2, -5131595);
      this.bold(var1, L.t("Choose the world picture"), k + i / 2.0F, l + i1 / 2.0F, this.ts * 1.1F, -13948117, true);
      int j1 = Math.round(i1 * 0.22F);
      int k1 = k + i - i1 / 2;
      int l1 = l + i1 / 2;
      boolean flag = this.mx >= k + i - i1 && this.mx < k + i && this.my >= l && this.my < l + i1;
      if (flag) {
         KxFx.fill(var1, k + i - i1, l, k + i, l + i1, -3092012);
      }

      for (int i2 = -j1; i2 <= j1; i2++) {
         KxFx.fill(var1, k1 + i2, l1 + i2 - 1, k1 + i2 + 2, l1 + i2 + 1, -13948117);
         KxFx.fill(var1, k1 + i2, l1 - i2 - 1, k1 + i2 + 2, l1 - i2 + 1, -13948117);
      }

      this.hitBoxes.add(new int[]{k + i - i1, l, k + i, l + i1});
      this.hitActions.add(() -> this.picker = false);
      int k4 = l + i1 + 2;
      int j2 = Math.round(this.W * 0.012F);
      List list = this.shots;
      if (list == null) {
         this.text(var1, L.t("Loading…"), k + i / 2.0F, k4 + (j - i1) / 2.0F, this.ts, -1, true);
      } else if (list.isEmpty()) {
         float f = k4 + (l + j - k4) / 2.0F - this.lh;

         for (String s : this.wrap(
            L.t("You don't have any screenshots yet. Press F2 in game to take one and it will show up here."), i * 0.85F, this.ts
         )) {
            this.text(var1, s, k + i / 2.0F, f, this.ts, -1, true);
            f += this.lh * 1.45F;
         }
      } else {
         byte b0 = 3;
         int k2 = (i - j2 * (b0 + 1)) / b0;
         int l2 = Math.round(k2 * 9.0F / 16.0F);
         int i3 = k4 + j2;
         int j3 = l + j - j2;
         this.pickContentH = (list.size() + b0 - 1) / b0 * (l2 + j2);
         this.pickScroll = Math.max(0.0F, Math.min((float)Math.max(0, this.pickContentH - (j3 - i3)), this.pickScroll));
         var1.enableScissor(k, i3, k + i, j3);

         for (int k3 = 0; k3 < list.size(); k3++) {
            Path path = (Path)list.get(k3);
            int l3 = k + j2 + k3 % b0 * (k2 + j2);
            int i4 = i3 + k3 / b0 * (l2 + j2) - Math.round(this.pickScroll);
            if (i4 + l2 >= i3 && i4 <= j3) {
               boolean flag1 = this.mx >= l3 && this.mx < l3 + k2 && this.my >= i4 && this.my < i4 + l2 && this.my >= i3 && this.my < j3;
               KxFx.fill(var1, l3 - 2, i4 - 2, l3 + k2 + 2, i4 + l2 + 2, flag1 ? -1 : -14803426);
               ZFriends.Tex zfriends$tex = this.thumbs.get(path);
               if (zfriends$tex == null) {
                  BufferedImage bufferedimage = this.small.remove(path);
                  if (bufferedimage != null) {
                     zfriends$tex = ZFriends.upload(bufferedimage, "ans_shot_" + Integer.toHexString(path.hashCode()));
                     if (zfriends$tex != null) {
                        this.thumbs.put(path, zfriends$tex);
                     }
                  }
               }

               if (zfriends$tex != null) {
                  ZPlay.drawCover(var1, zfriends$tex.id(), l3, i4, k2, l2, zfriends$tex.w(), zfriends$tex.h());
               } else {
                  KxFx.fill(var1, l3, i4, l3 + k2, i4 + l2, -13553101);
               }

               int l4 = Math.max(i4, i3);
               int j4 = Math.min(i4 + l2, j3);
               if (j4 > l4) {
                  this.hitBoxes.add(new int[]{l3, l4, l3 + k2, j4});
                  this.hitActions.add(() -> this.choose(path));
               }
            }
         }

         var1.disableScissor();
      }
   }

   /** The screenshot becomes the world's big picture (ans_preview.png) and its 64 x 64 icon (icon.png); old ones are kept as copies. */
    private void choose(Path shot) {
        picker = false;
        if (busy) return;
        busy = true; say(L.t("Saving picture…"));
        Thread t = new Thread(() -> {
            try {
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(shot.toFile());
                if (img == null) throw new IOException("unreadable");
                Path big = dir.resolve(WorldPreview.FILE), icon = dir.resolve("icon.png");
                for (Path f : new Path[] { big, icon })
                    if (Files.isRegularFile(f)) Files.copy(f, f.resolveSibling(f.getFileName() + ".orevista-respaldo"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                javax.imageio.ImageIO.write(img, "png", big.toFile());
                int side = Math.min(img.getWidth(), img.getHeight());
                java.awt.image.BufferedImage ic = new java.awt.image.BufferedImage(64, 64, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D gr = ic.createGraphics();
                gr.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int sx = (img.getWidth() - side) / 2, sy = (img.getHeight() - side) / 2;
                gr.drawImage(img, 0, 0, 64, 64, sx, sy, sx + side, sy + side, null); gr.dispose();
                javax.imageio.ImageIO.write(ic, "png", icon.toFile());
                ((java.util.concurrent.Executor) (Object) minecraft).execute(() -> {
                    w.preview = big; w.icon = icon; w.texTried = false;   // reloaded on the next frame
                    changed = true;
                });
                say(L.t("World picture changed"));
            } catch (Throwable e) { System.out.println("[Orevista/Edit] picture " + e); say(L.t("The picture couldn't be changed")); }
            finally { busy = false; }
        }, "ans-world-picture");
        t.setDaemon(true); t.start();
    }

   private void left(GuiGraphicsExtractor var1) {
      KxFx.fill(var1, 0, this.topH, this.leftW, this.H, -13553101);
      KxFx.fill(var1, this.leftW, this.topH, this.rightX, this.H, -14803426);
      int i = this.pad;
      int j = this.leftW - this.pad * 2;
      int k = this.topH + Math.round(this.H * 0.04F);
      int l = Math.round(j * 0.56F);
      int i1 = this.w.hardcore ? Math.max(2, Math.round(l / 95.0F)) : 1;
      KxFx.fill(var1, i - 1, k - 1, i + j + 1, k + l + 1, -14803426);
      KxFx.fill(var1, i, k, i + j, k + l, this.w.hardcore ? -3003605 : -14803426);
      KxFx.fill(var1, i + i1, k + i1, i + j - i1, k + l - i1, -12961222);
      Identifier identifier = this.play.texture(this.w);
      if (identifier != null) {
         ZPlay.drawCover(var1, identifier, i + i1, k + i1, j - 2 * i1, l - 2 * i1, this.w.iw, this.w.ih);
      }

      if (this.w.hardcore) {
         float f = j * 0.06F;
         ZPlay.hardcoreHeart(var1, i + j / 2.0F - f / 2.0F, k + l - i1 - f * 1.25F, f);
      }

      int i3 = Math.round(l * 0.26F);
      int j1 = Math.round(l * 0.045F);
      int k1 = i + i1 + j1;
      int l1 = k + l - i1 - i3 - j1;
      boolean flag = this.over(k1, l1, k1 + i3, l1 + i3) && !this.confirmDelete && !this.picker;
      int i2 = Math.max(1, Math.round(i3 / 30.0F));
      KxFx.fill(var1, k1 - i2, l1 - i2, k1 + i3 + i2, l1 + i3 + i2, -14803426);
      KxFx.fill(var1, k1, l1, k1 + i3, l1 + i3, flag ? -10855588 : -12039862);
      KxFx.fill(var1, k1, l1, k1 + i3, l1 + i2, flag ? -8750212 : -10592415);
      KxFx.fill(var1, k1, l1, k1 + i2, l1 + i3, flag ? -8750212 : -10592415);
      float f1 = i3 * 0.55F;
      ZModIcons.drawIcon(var1, IC_PICTURE, IC_PICTURE_P, k1 + (i3 - f1) / 2.0F, l1 + (i3 - f1) / 2.0F, f1);
      this.hit(k1, l1, k1 + i3, l1 + i3, this::openPicker);
      i3 = k + l + Math.round(this.H * 0.025F);
      j1 = Math.round(this.H * 0.085F);
      this.button(var1, i, i3, j, j1, "", 1, this::playWorld);
      this.bold(var1, L.t("PLAY"), i + j / 2.0F, i3 + (j1 - Math.max(2, j1 / 14)) / 2.0F, this.ts * 1.2F, -1, true);
      k1 = i3 + j1 + Math.round(this.H * 0.035F);
      l1 = Math.round(this.H * 0.089F);
      String[] astring = new String[]{L.t("General"), L.t("Advanced"), L.t("Cheats")};
      String[][] astring1 = new String[][]{IC_GEAR, IC_ADV, ZCreate.IC_CHEATS};
      int[][] aint = new int[][]{IC_GEAR_P, IC_ADV_P, ZCreate.IC_CHEATS_P};

      for (int j2 = 0; j2 < astring.length; j2++) {
         int k2 = k1 + j2 * l1;
         boolean flag1 = this.tab == j2;
         boolean flag2 = !flag1 && this.over(0, k2, this.leftW, k2 + l1) && !this.confirmDelete;
         if (flag1 || flag2) {
            KxFx.fill(var1, 0, k2, this.leftW, k2 + l1, flag1 ? -12039862 : -12829378);
            if (flag1) {
               KxFx.fill(var1, 0, k2, this.leftW, k2 + 2, -10855588);
               KxFx.fill(var1, 0, k2 + l1 - 2, this.leftW, k2 + l1, -10855588);
            }
         }

         float f2 = l1 * 0.5F;
         KxFx.fill(
            var1,
            Math.round(this.W * 0.019F) - 1,
            Math.round(k2 + l1 / 2.0F - f2 / 2.0F) - 1,
            Math.round(this.W * 0.019F + f2) + 1,
            Math.round(k2 + l1 / 2.0F + f2 / 2.0F) + 1,
            -14803426
         );
         ZModIcons.drawIcon(var1, astring1[j2], aint[j2], this.W * 0.019F, k2 + l1 / 2.0F - f2 / 2.0F, f2);
         ZText.fit(
            var1,
            this.font(),
            astring[j2],
            this.W * 0.019F + f2 + this.W * 0.012F,
            k2 + l1 / 2.0F,
            this.leftW - (this.W * 0.019F + f2 + this.W * 0.024F),
            this.ts,
            -1,
            false,
            false
         );
         int l2 = j2;
         this.hit(0, k2, this.leftW, k2 + l1, () -> {
            if (this.tab != l2) {
               this.tab = l2;
               this.scroll = 0.0F;
               if (this.editing) {
                  this.saveName();
               }

               this.commitNum();
            }
         });
      }
   }

   private int label(GuiGraphicsExtractor g, String s, int y, int col) { text(g, s, cx0, y + lh / 2f, ts, col, false); return y + Math.round(lh); }

   private int desc(GuiGraphicsExtractor g, String s, int y, float maxW) {
        for (String l : wrap(s, maxW, ts)) { text(g, l, cx0, y + lh / 2f, ts, 0xFFB0B0B0, false); y += Math.round(lh * 1.45f); }
        return y;
    }

   private int banner(GuiGraphicsExtractor var1, String var2, int var3) {
      List<String> list = this.wrap(var2, (this.cx1 - this.cx0) * 0.92F, this.ts);
      int i = Math.round(list.size() * this.lh * 1.45F + this.sp * 1.2F);
      KxFx.fill(var1, this.cx0, var3, this.cx1, var3 + i, -13734939);
      float f = var3 + (i - list.size() * this.lh * 1.45F) / 2.0F + this.lh * 0.7F;

      for (String s : list) {
         this.text(var1, s, (this.cx0 + this.cx1) / 2.0F, f, this.ts, -1, true);
         f += this.lh * 1.45F;
      }

      return var3 + i;
   }

   /** Bedrock's row of choices: the chosen one green and pressed; grey when it can't be changed (pick null). */
    private int segments(GuiGraphicsExtractor g, int y, String[] labels, int selected, java.util.function.IntConsumer pick) {
        int n = labels.length, gap = 2, sw = (cx1 - cx0 - gap * (n - 1)) / n, h = Math.round(H * 0.1f);
        for (int i = 0; i < n; i++) {
            int x = cx0 + i * (sw + gap), ww = i == n - 1 ? cx1 - x : sw;
            final int k = i;
            if (pick == null) button(g, x, y, ww, h, labels[i], i == selected ? 4 : 3, null);
            else if (i == selected) button(g, x, y, ww, h, labels[i], 7, null);
            else button(g, x, y, ww, h, labels[i], 0, () -> pick.accept(k));
        }
        return y + h;
    }

   /** Title, grey description and a switch on the right, then a line. */
    private int toggleRow(GuiGraphicsExtractor g, int y, String title, String description, boolean on, boolean disabled, Runnable flip) {
        int th = Math.round(H * 0.052f), tw = Math.round((th + 2) * 30f / 16f) - 2;   // the switch keeps its 30 x 16 shape (ZToggle)
        y += sp;
        int top = y;
        y = label(g, title, y, disabled ? 0xFFB0B0B0 : 0xFFFFFFFF);
        y += Math.round(lh * 0.45f);
        y = desc(g, description, y, cx1 - cx0 - tw - W * 0.04f);
        int ty = top + (y - top) / 2 - th / 2;
        toggle(g, cx1 - tw, ty, tw, th, on, disabled, false);
        if (!disabled && flip != null) hit(cx1 - tw, ty, cx1, ty + th, flip);
        y += Math.round(sp * 0.4f);
        sep(g, y);
        return y + sepH;
    }

   private void numField(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, int var6, int var7, boolean var8) {
      boolean flag = this.editNum == var6;
      KxFx.fill(var1, var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var5 + 1, flag ? -1 : -14803426);
      KxFx.fill(var1, var2, var3, var2 + var4, var3 + var5, var8 ? -12039862 : -13553101);
      String s = flag ? this.numBuf + (System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "") : String.valueOf(var7);
      ZText.fit(var1, this.font(), s, var2 + this.W * 0.015F, var3 + var5 / 2.0F, var4 - this.W * 0.03F, this.ts, var8 ? -7631987 : -1, false, false);
      if (!var8) {
         this.hit(var2, var3, var2 + var4, var3 + var5, () -> {
            if (this.editNum != var6) {
               this.commitNum();
               this.editNum = var6;
               this.numBuf = String.valueOf(var6 == 1 ? this.ri("respawn_radius", 10) : this.ri("random_tick_speed", 3));
               this.textInput(true);
            }
         });
      }
   }

   private void commitNum() {
        if (editNum == 0) return;
        int which = editNum;
        editNum = 0;
        textInput(false);
        try {
            int v = Integer.parseInt(numBuf.trim());
            if (which == 1) setI("respawn_radius", Math.max(0, Math.min(128, v)));
            else setI("random_tick_speed", Math.max(0, Math.min(4096, v)));
        } catch (NumberFormatException ignored) {}
    }

   private int general(GuiGraphicsExtractor var1, int var2) {
      ZEdit.Info zedit$info = this.info;
      if (this.w.hardcore) {
         var2 += this.sp;
         var2 = this.banner(var1, L.t("Some settings are disabled because you selected Hardcore mode when you created this world."), var2);
         var2 += this.sp;
         this.sep(var1, var2);
         var2 += this.sepH;
      }

      var2 += this.sp;
      var2 = this.label(var1, L.t("World name"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      int i = Math.round(this.H * 0.088F);
      KxFx.fill(var1, this.cx0 - 1, var2 - 1, this.cx1 + 1, var2 + i + 1, this.editing ? -1 : -14803426);
      KxFx.fill(var1, this.cx0, var2, this.cx1, var2 + i, -13553101);
      String s = this.name + (this.editing && System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "");
      ZSel.markText(var1, this, this.editing, this.font(), s, this.name, this.cx0 + this.W * 0.015F, var2 + i / 2.0F, this.ts);
      ZText.fit(var1, this.font(), s, this.cx0 + this.W * 0.015F, var2 + i / 2.0F, this.cx1 - this.cx0 - this.W * 0.03F, this.ts, -1, false, false);
      this.hit(this.cx0, var2, this.cx1, var2 + i, this.fieldAction);
      var2 += i + this.sp;
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      boolean flag = zedit$info != null && !this.w.hardcore;
      var2 = this.label(var1, L.t("Game mode"), var2, flag ? -1 : -5197648);
      var2 += Math.round(this.sp * 0.5F);
      String s1 = zedit$info != null && zedit$info.gameMode != null ? zedit$info.gameMode : "SURVIVAL";
      boolean flag1 = s1.contains("SPECTATOR");
      String[] astring = flag1
         ? new String[]{L.t("Survival"), L.t("Creative"), L.t("Adventure"), L.t("Spectator")}
         : new String[]{L.t("Survival"), L.t("Creative"), L.t("Adventure")};
      int j = s1.contains("CREATIVE") ? 1 : (s1.contains("ADVENTURE") ? 2 : (flag1 ? 3 : 0));
      var2 = this.segments(var1, var2, astring, j, flag ? var2x -> {
         zedit$info.gameType = var2x;
         zedit$info.gameMode = new String[]{"SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR"}[var2x];
         this.dirty = true;
         this.modeChanged = true;
      } : null);
      var2 += Math.round(this.sp * 0.5F);
      String[] astring1 = new String[]{
         ZBedrockFiles.t("Survive: gather resources, craft tools and face the monsters of a world waiting to be discovered."),
         L.t("Unlimited resources. Free flying. Destroy blocks instantly."),
         ZBedrockFiles.t("Play maps made by others, following their creator's rules."),
         ZBedrockFiles.t("Pass through blocks and watch the world without touching anything.")
      };
      var2 = this.desc(var1, astring1[j], var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.6F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.label(var1, L.t("Difficulty"), var2, flag ? -1 : -5197648);
      var2 += Math.round(this.sp * 0.5F);
      String s2 = zedit$info != null && zedit$info.difficulty != null ? zedit$info.difficulty : (this.w.hardcore ? "HARD" : "NORMAL");
      int k = s2.contains("PEACEFUL") ? 0 : (s2.contains("EASY") ? 1 : (s2.contains("HARD") ? 3 : 2));
      var2 = this.segments(var1, var2, new String[]{L.t("Peaceful"), L.t("Easy"), L.t("Normal"), L.t("Hard")}, k, flag ? var2x -> {
         zedit$info.difficulty = new String[]{"PEACEFUL", "EASY", "NORMAL", "HARD"}[var2x];
         this.dirty = true;
      } : null);
      var2 += Math.round(this.sp * 0.5F);
      String[] astring2 = new String[]{
         L.t("No hostile mobs spawn and you regain health quickly."),
         L.t("Hostile mobs spawn but deal less damage. The hunger bar depletes and drains health down to 5 hearts."),
         L.t("Hostile mobs spawn and deal standard damage. The hunger bar depletes and drains health down to half a heart."),
         L.t("Hostile mobs spawn and deal more damage. The hunger bar depletes and drains all health.")
      };
      var2 = this.desc(var1, astring2[k], var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.6F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      int l = Math.round(this.H * 0.052F);
      int i1 = Math.round((l + 2) * 30.0F / 16.0F) - 2;
      int l1 = this.label(var1, L.t("Hardcore"), var2, -5197648);
      int i2 = l1 + Math.round(this.lh * 0.45F);
      int j2 = this.desc(var1, L.t("You can't respawn if you die. Good luck! You'll need it."), i2, this.cx1 - this.cx0 - i1 - this.W * 0.04F);
      this.toggle(var1, this.cx1 - i1, var2 + (j2 - var2) / 2 - l / 2, i1, l, this.w.hardcore, true, this.w.hardcore);
      var2 = j2 + Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.label(var1, L.t("File Management"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      int j1 = Math.round(this.H * 0.085F);
      int k1 = (this.cx1 - this.cx0 - Math.round(this.W * 0.01F)) / 2;
      this.button(var1, this.cx0, var2, k1, j1, L.t("Copy World"), 0, this::duplicateWorld);
      this.button(var1, this.cx1 - k1, var2, k1, j1, L.t("Delete World"), 2, () -> this.confirmDelete = true);
      var2 += j1 + Math.round(this.sp * 0.45F);
      this.button(var1, this.cx0, var2, this.cx1 - this.cx0, j1, L.t("Export World"), 0, this::exportWorld);
      var2 += j1 + Math.round(this.sp * 0.7F);
      String s3 = zedit$info != null && zedit$info.size >= 0L ? human(zedit$info.size) : L.t("calculating…");
      var2 = this.desc(var1, L.t("Size: ") + s3 + L.t(". Last saved: ") + this.lastSaved(), var2, this.cx1 - this.cx0);
      return var2 + this.sp;
   }

   private int advanced(GuiGraphicsExtractor var1, int var2) {
      ZEdit.Info zedit$info = this.info;
      var2 += this.sp;
      var2 = this.label(var1, L.t("World seed"), var2, -1);
      var2 += Math.round(this.sp * 0.5F);
      int i = Math.round(this.H * 0.088F);
      int j = Math.round(this.W * 0.165F);
      int k = Math.round(this.W * 0.01F);
      KxFx.fill(var1, this.cx0 - 1, var2 - 1, this.cx1 - j - k + 1, var2 + i + 1, -14803426);
      KxFx.fill(var1, this.cx0, var2, this.cx1 - j - k, var2 + i, -5131595);
      String s = zedit$info == null ? "…" : (zedit$info.seed == null ? L.t("Not available") : zedit$info.seed);
      ZText.fit(
         var1, this.font(), s, this.cx0 + this.W * 0.013F, var2 + i / 2.0F, this.cx1 - j - k - this.cx0 - this.W * 0.026F, this.ts, -9539728, false, false
      );
      this.button(var1, this.cx1 - j, var2, j, i, L.t("Copy Seed"), 0, zedit$info != null && zedit$info.seed != null ? this::copySeed : null);
      var2 += i + Math.round(this.sp * 0.5F);
      var2 = this.desc(var1, L.t("Guides the algorithm that magically creates your world"), var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      boolean flag = this.rulesOk();
      var2 = this.toggleRow(
         var1, var2, L.t("Show coordinates"), L.t("Shows your current location"), zedit$info != null && zedit$info.coords, zedit$info == null, () -> {
            zedit$info.coords = !zedit$info.coords;
            this.dirty = true;
         }
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Show days played"),
         L.t("Shows the number of in-game days played"),
         zedit$info != null && zedit$info.days,
         zedit$info == null,
         () -> {
            zedit$info.days = !zedit$info.days;
            this.dirty = true;
         }
      );
      int l = this.ri("fire_spread_radius_around_player", 128);
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Fire spreads"),
         L.t("Fire can spread between entities"),
         l != 0,
         !flag,
         () -> this.setI("fire_spread_radius_around_player", l != 0 ? 0 : 128)
      );
      var2 = this.toggleRow(
         var1, var2, L.t("TNT explodes"), L.t("The red box goes \"Boom\""), this.rb("tnt_explodes", true), !flag, () -> this.flipB("tnt_explodes", true)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Mob loot"),
         ZBedrockFiles.t("Mobs leave their items behind when they die"),
         this.rb("mob_drops", true),
         !flag,
         () -> this.flipB("mob_drops", true)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Natural regeneration"),
         ZBedrockFiles.t("Your health goes up or down depending on your hunger bar"),
         this.rb("natural_health_regeneration", true),
         !flag,
         () -> this.flipB("natural_health_regeneration", true)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Tile drops"),
         L.t("Blocks drop items when broken"),
         this.rb("block_drops", true),
         !flag,
         () -> this.flipB("block_drops", true)
      );
      int i1 = this.ri("players_sleeping_percentage", 100);
      boolean flag1 = i1 <= 100;
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Skip night by sleeping"),
         ZBedrockFiles.t("Sleeping in a bed at night skips to the morning"),
         flag1,
         !flag,
         () -> this.setI("players_sleeping_percentage", flag1 ? 101 : 100)
      );
      var2 = this.toggleRow(
         var1,
         var2,
         L.t("Immediate respawn"),
         L.t("Skip the \"You Died!\" screen and respawn immediately"),
         this.rb("immediate_respawn", false),
         !flag,
         () -> this.flipB("immediate_respawn", false)
      );
      var2 += this.sp;
      var2 = this.label(var1, L.t("Respawn radius"), var2, flag ? -1 : -5197648);
      var2 += Math.round(this.sp * 0.5F);
      this.numField(var1, this.cx0, var2, this.cx1 - this.cx0, i, 1, this.ri("respawn_radius", 10), !flag);
      var2 += i + Math.round(this.sp * 0.5F);
      var2 = this.desc(
         var1,
         L.t("When you die with no spawn point set, you respawn within this block radius (max. 128)"),
         var2,
         this.cx1 - this.cx0
      );
      var2 += Math.round(this.sp * 0.4F);
      this.sep(var1, var2);
      var2 += this.sepH;
      var2 += this.sp;
      var2 = this.label(var1, L.t("World Folder"), var2, -1);
      var2 += Math.round(this.lh * 0.45F);
      var2 = this.desc(var1, L.t("Opens this world's folder on your PC (saves/") + this.w.id + ").", var2, this.cx1 - this.cx0);
      var2 += Math.round(this.sp * 0.4F);
      int j1 = Math.round(this.H * 0.085F);
      this.button(var1, this.cx0, var2, this.cx1 - this.cx0, j1, L.t("Open World Folder"), 0, () -> this.openFolder(this.dir));
      return var2 + j1 + this.sp;
   }

   private int cheats(GuiGraphicsExtractor g, int y) {
        Info in = info;
        boolean on = in != null && in.commands, ok = rulesOk();
        y = toggleRow(g, y, L.t("Cheats"), w.hardcore ? L.t("Can't be turned on in hardcore mode") : L.t("Customize the game with cheat settings"),
            on, in == null || w.hardcore, () -> { in.commands = !in.commands; dirty = true; });
        y += sp;
        ZText.fit(g, font(), L.t("Cheat Settings").toUpperCase(L.locale()), cx0, y + lh / 2f, cx1 - cx0, ts, 0xFFFFFFFF, false, true);
        y += Math.round(lh) + Math.round(sp * 0.4f); sep(g, y); y += sepH;
        boolean off = !on || !ok;
        boolean runs = rb("advance_time", true);
        int day = runs ? 0 : in != null && in.alwaysDay ? 1 : 2;
        y += sp;
        y = label(g, L.t("Daylight cycle"), y, off ? 0xFFB0B0B0 : 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        y = segments(g, y, new String[] { L.t("Normal"), L.t("Always day"), L.t("Lock time") }, day,
            off ? null : i -> { in.alwaysDay = i == 1; setB("advance_time", i == 0); dirty = true; });
        y += Math.round(sp * 0.5f);
        String[] dayDesc = { L.t("In-game time passes normally, from day to night"), L.t("It's always day; the sun doesn't move"), L.t("Time stops at the current hour") };
        y = desc(g, dayDesc[day], y, cx1 - cx0);
        y += Math.round(sp * 0.6f); sep(g, y); y += sepH;
        y = toggleRow(g, y, L.t("Keep inventory"), ZBedrockFiles.t("You lose nothing from your inventory when you die"), rb("keep_inventory", false), off, () -> flipB("keep_inventory", false));
        y = toggleRow(g, y, L.t("Mob spawning"), L.t("Mobs spawn naturally"), rb("spawn_mobs", true), off, () -> flipB("spawn_mobs", true));
        y = toggleRow(g, y, L.t("Mob griefing"), L.t("Mobs can move and destroy blocks in your world"), rb("mob_griefing", true), off, () -> flipB("mob_griefing", true));
        y = toggleRow(g, y, L.t("Entities drop loot"), ZBedrockFiles.t("Paintings, boats and other non-mob entities drop their item when broken"), rb("entity_drops", true), off, () -> flipB("entity_drops", true));
        y = toggleRow(g, y, L.t("Weather cycle"), L.t("The chance of getting rain, snow and thunderstorms"), rb("advance_weather", true), off, () -> flipB("advance_weather", true));
        y = toggleRow(g, y, L.t("Command blocks"), L.t("Use commands to program these blocks"), rb("command_blocks_work", true), off, () -> flipB("command_blocks_work", true));
        int fh = Math.round(H * 0.088f), bw = Math.round(W * 0.165f), gap = Math.round(W * 0.01f);
        y += sp;
        y = label(g, L.t("Random tick speed"), y, off ? 0xFFB0B0B0 : 0xFFFFFFFF);
        y += Math.round(sp * 0.5f);
        numField(g, cx0, y, cx1 - cx0 - bw - gap, fh, 2, ri("random_tick_speed", 3), off);
        button(g, cx1 - bw, y, bw, fh, L.t("Reset"), off ? 3 : 0, off ? null : () -> { if (editNum == 2) { editNum = 0; textInput(false); } setI("random_tick_speed", 3); });
        y += fh + Math.round(sp * 0.5f);
        y = desc(g, L.t("Affects the behavior of certain blocks, like how fast plants grow and decay (maximum 4096)"), y, cx1 - cx0);
        y += Math.round(sp * 0.4f); sep(g, y);
        return y + sepH + sp;
    }

   private int packs(GuiGraphicsExtractor var1, int var2) {
      ZEdit.Info zedit$info = this.info;
      var2 += this.sp;
      int i = Math.round(this.H * 0.08F);
      int j = (this.cx1 - this.cx0) / 2;
      this.button(var1, this.cx0, var2, j - 1, i, L.t("Active"), this.packTab == 0 ? 6 : 5, () -> this.packTab = 0);
      this.button(var1, this.cx0 + j + 1, var2, this.cx1 - this.cx0 - j - 1, i, L.t("Available"), this.packTab == 1 ? 6 : 5, () -> this.packTab = 1);
      var2 += i + Math.round(this.sp * 0.6F);
      ArrayList<String> arraylist = new ArrayList<>();
      if (zedit$info != null) {
         for (String s : this.packTab == 0 ? zedit$info.enabled : zedit$info.disabled) {
            if (!s.equals("vanilla") && !s.startsWith("fabric")) {
               arraylist.add(s);
            }
         }
      }

      if (arraylist.isEmpty()) {
         int k = Math.round(this.H * 0.17F);
         KxFx.fill(var1, this.cx0 - 1, var2 - 1, this.cx1 + 1, var2 + k + 1, -14803426);
         KxFx.fill(var1, this.cx0, var2, this.cx1, var2 + k, -13553101);
         this.text(
            var1,
            this.packTab == 0 ? L.t("No active behavior packs") : L.t("No behavior packs available"),
            (this.cx0 + this.cx1) / 2.0F,
            var2 + k * 0.33F,
            this.ts * 1.05F,
            -1,
            true
         );
         List<String> list = this.wrap(
            L.t("Put data packs (.zip or folders) in the folder below and they'll load when you enter the world."), (this.cx1 - this.cx0) * 0.9F, this.ts
         );
         float f = var2 + k * 0.58F;

         for (String s1 : list) {
            this.text(var1, s1, (this.cx0 + this.cx1) / 2.0F, f, this.ts, -5197648, true);
            f += this.lh * 1.45F;
         }

         var2 += k;
      } else {
         int l = Math.round(this.H * 0.13F);

         for (String s2 : arraylist) {
            KxFx.fill(var1, this.cx0 - 1, var2 - 1, this.cx1 + 1, var2 + l + 1, -14803426);
            KxFx.fill(var1, this.cx0, var2, this.cx1, var2 + l, -12039862);
            KxFx.fill(var1, this.cx0, var2, this.cx1, var2 + 1, -10855588);
            float f1 = l * 0.72F;
            KxFx.fill(
               var1,
               Math.round(this.cx0 + l * 0.14F) - 1,
               Math.round(var2 + l * 0.14F) - 1,
               Math.round(this.cx0 + l * 0.14F + f1) + 1,
               Math.round(var2 + l * 0.14F + f1) + 1,
               -14803426
            );
            ZModIcons.drawIcon(var1, IC_PACK, IC_PACK_P, this.cx0 + l * 0.14F, var2 + l * 0.14F, f1);
            String s3 = s2.startsWith("file/") ? s2.substring(5) : s2;
            if (s3.endsWith(".zip")) {
               s3 = s3.substring(0, s3.length() - 4);
            }

            ZText.fit(
               var1,
               this.font(),
               s3,
               this.cx0 + l * 0.14F + f1 + this.W * 0.012F,
               var2 + l / 2.0F,
               this.cx1 - (this.cx0 + l * 0.14F + f1 + this.W * 0.024F),
               this.ts,
               -1,
               false,
               false
            );
            var2 += l + 2;
         }
      }

      var2 += Math.round(this.sp * 0.8F);
      int i1 = Math.round(this.H * 0.085F);
      this.button(var1, this.cx0, var2, this.cx1 - this.cx0, i1, L.t("Open Data Packs Folder"), 0, () -> this.openFolder(this.dir.resolve("datapacks")));
      var2 += i1 + Math.round(this.sp * 0.5F);
      var2 = this.desc(
         var1,
         L.t("Packs are turned on or off inside the world with /datapack. They're shown as they were the last time you played."),
         var2,
         this.cx1 - this.cx0
      );
      return var2 + this.sp;
   }

   private void confirm(GuiGraphicsExtractor var1) {
      KxFx.fill(var1, 0, 0, this.W, this.H, -1442840576);
      int i = Math.round(this.W * 0.42F);
      int j = Math.round(this.H * 0.42F);
      int k = (this.W - i) / 2;
      int l = (this.H - j) / 2;
      KxFx.fill(var1, k - 1, l - 1, k + i + 1, l + j + 1, -14803426);
      KxFx.fill(var1, k, l, k + i, l + j, -12039862);
      KxFx.fill(var1, k, l, k + i, l + Math.round(this.H * 0.08F), -1644309);
      this.bold(var1, L.t("Delete World?"), k + i / 2.0F, l + this.H * 0.04F, this.ts * 1.1F, -13948117, true);
      float f = l + this.H * 0.13F;

      for (String s : this.wrap(L.f("\"%s\" will be deleted forever. This can't be undone.", this.w.name), i * 0.88F, this.ts)) {
         this.text(var1, s, k + i / 2.0F, f, this.ts, -1, true);
         f += this.lh * 1.45F;
      }

      int k1 = Math.round(this.H * 0.085F);
      int l1 = Math.round(this.W * 0.015F);
      int i1 = (i - l1 * 3) / 2;
      int j1 = l + j - k1 - l1;
      boolean flag = this.confirmDelete;
      this.confirmDelete = false;
      this.hitBoxes.clear();
      this.hitActions.clear();
      this.button(var1, k + l1, j1, i1, k1, L.t("Cancel"), 0, () -> this.confirmDelete = false);
      this.button(var1, k + i - l1 - i1, j1, i1, k1, L.t("@erase|Delete"), 2, this::deleteWorld);
      this.confirmDelete = flag;
   }

   private static String human(long b) {
        if (b < 1024) return b + "B";
        double k = b / 1024.0;
        if (k < 1024) return String.format(java.util.Locale.ROOT, "%.1fKB", k);
        double m = k / 1024.0;
        if (m < 1024) return String.format(java.util.Locale.ROOT, "%.1fMB", m);
        return String.format(java.util.Locale.ROOT, "%.2fGB", m / 1024.0);
    }

   private String lastSaved() {
        Object v = call(w.summary, "getLastPlayed");
        long ms = v instanceof Long l ? l : 0;
        if (ms <= 0) return "—";
        String s = new java.text.SimpleDateFormat("d MMM yyyy", L.locale()).format(new java.util.Date(ms)).replace(".", "");
        return s;
    }

   /** Minecraft 26.x only sends typed characters while a text input is registered as focused. */
    private void textInput(boolean on) {
        try {
            for (java.lang.reflect.Method m : minecraft.getClass().getMethods())
                if (m.getName().equals("onTextInputFocusChange") && m.getParameterCount() == 2) { m.invoke(minecraft, this, on); return; }
        } catch (Throwable t) { System.out.println("[Orevista/Edit] text input " + t); }
    }

   @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ZSel.clear();   // a click lets go of a Ctrl+A selection
        double x = e.x(), y = e.y();
        for (int i = hitBoxes.size() - 1; i >= 0; i--) {
            int[] b = hitBoxes.get(i);
            if (x >= b[0] && x < b[2] && y >= b[1] && y < b[3]) {
                Runnable r = hitActions.get(i);
                if (editing && r != fieldAction) saveName();
                commitNum();
                r.run();
                if (r != fieldAction) playClick();
                return true;
            }
        }
        commitNum();
        if (editing) saveName();
        return true;
    }

   private void playClick() {
        ZSound.click();
    }

   @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (picker) { pickScroll = Math.max(0, pickScroll - (float) v * H * 0.12f); return true; }
        if (confirmDelete || x < rightX) return true;
        int viewH = H - topH - 3;
        float max = Math.max(0, contentH - viewH);
        scroll = Math.max(0, Math.min(max, scroll - (float) v * H * 0.08f));
        return true;
    }

   @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (confirmDelete) { if (k == ZKeys.ESC) confirmDelete = false; return true; }
        if (picker) { if (k == ZKeys.ESC) picker = false; return true; }
        if (editNum != 0) {
            if (k == ZKeys.ESC) { editNum = 0; textInput(false); return true; }
            if (ZKeys.enter(k)) { commitNum(); return true; }
            if (k == ZKeys.BACKSPACE) { if (!numBuf.isEmpty()) numBuf = numBuf.substring(0, numBuf.length() - 1); return true; }
            if (ZSel.key(e, this, () -> numBuf, v -> numBuf = v.replaceAll("[^0-9]", ""))) return true;
            return true;
        }
        if (editing) {
            if (ZSel.key(e, this, () -> name, v -> name = v)) return true;
            if (k == ZKeys.ESC) { name = w.name; editing = false; textInput(false); return true; }
            if (ZKeys.enter(k)) { saveName(); textInput(false); return true; }
            if (k == ZKeys.BACKSPACE) { if (!name.isEmpty()) name = name.substring(0, name.offsetByCodePoints(name.length(), -1)); return true; }
            if (k == ZKeys.V && e.hasControlDown()) {
                try {
                    Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft);
                    String clip = String.valueOf(kh.getClass().getMethod("getClipboard").invoke(kh)).replaceAll("[\\r\\n\\t]", "");
                    name = (name + clip);
                    if (name.length() > 64) name = name.substring(0, 64);
                } catch (Throwable ignored) {}
                return true;
            }
            return true;
        }
        if (k == ZKeys.ESC) { back(); return true; }
        return super.keyPressed(e);
    }

   @Override
    public boolean charTyped(CharacterEvent e) {
        if (editNum != 0) {
            try { int c = e.codepoint(); if (c >= '0' && c <= '9' && numBuf.length() < 4) { ZSel.typed(this, v -> numBuf = v); numBuf += (char) c; } } catch (Throwable ignored) {}
            return true;
        }
        if (!editing) return false;
        int cp;
        try { cp = e.codepoint(); }
        catch (Throwable t) { try { cp = (int) e.getClass().getMethods()[0].invoke(e); } catch (Throwable t2) { return true; } }
        if (cp < 32 || cp == 127) return true;
        ZSel.typed(this, v -> name = v);
        if (name.length() < 64) name = name + new String(Character.toChars(cp));
        return true;
    }

   @Override
    public void onClose() { back(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (!NoBlur.bg(this, var1, var4)) {
         super.extractBackground(var1, var2, var3, var4);
      }
   }

   static final class Info {
      String seed;
      String difficulty;
      String gameMode;
      boolean commands;
      Map<String, Object> rules;
      int gameType = -1;
      boolean coords;
      boolean days;
      boolean alwaysDay;
      String player;
      volatile long size = -1L;
      List<String> enabled = new ArrayList<>();
      List<String> disabled = new ArrayList<>();
   }
}
