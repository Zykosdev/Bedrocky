package dev.bedrockui.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Desktop;
import java.awt.Desktop.Action;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public class ZResourcePacks extends Screen {
   private final Screen parent;
   private final Object repo;
   private final Consumer<Object> output;
   private final Path packDir;
   private final ZB b = new ZB();
   private final List<String> sel = new ArrayList<>();
   private final List<String> initial;
   private static boolean openActive;
   private static boolean openMine;
   private static boolean openMore;
   private String picked;
   private String iconPage;
   private float pageScroll;
   private final Set<String> more = new HashSet<>();
   private float scroll;
   private float maxScroll;
   private boolean dragging;
   private String toast;
   private long toastUntil;
   private static List<Method> hiddenMethods;
   private static final Map<String, Object> modrinth = new ConcurrentHashMap<>();
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).followRedirects(Redirect.NORMAL).build();
   private volatile boolean updating;
   private final List<Path> pendingAside = new ArrayList<>();
   private String infoId;
   private boolean confirmDelete;
   private float infoScroll;
   private float infoMax;
   private static final Map<String, String> formats = new ConcurrentHashMap<>();
   private static final Map<String, Object> icons = new ConcurrentHashMap<>();
   private static final Map<String, String> sizes = new ConcurrentHashMap<>();
   private static int texSeq;
   static final File ICON_DIR = new File("config/orevista/pack-icons");
   private static final Map<String, String> iconSource = new ConcurrentHashMap<>();
   private static boolean loggedReader;
   private static Path dirNow;
   private static final Identifier UNKNOWN = Identifier.fromNamespaceAndPath("minecraft", "textures/misc/unknown_pack.png");
   private static Object grass;
   private static Object book;
   private static final int BG = -13618639;
   private static final int DARK_TXT = -11842741;
   private static final int LINE = -10324875;
   private static final float ICON = 42.0F;
   private static final Map<File, ZFriends.Tex> shotTex = new ConcurrentHashMap<>();
   private static final Map<File, BufferedImage> shotReady = new ConcurrentHashMap<>();
   private static final Set<File> shotAsked = ConcurrentHashMap.newKeySet();

   private ZResourcePacks(Screen parent, Object repo, Consumer<Object> output, Path packDir) {
        super(Component.literal(L.t("Global Resources")));
        this.parent = parent;
        this.repo = repo;
        this.output = output;
        this.packDir = packDir;
        dirNow = packDir;
        try { repo.getClass().getMethod("reload").invoke(repo); } catch (Throwable ignored) {}   // new files in the folder
        sel.addAll(selectedIds());
        initial = new ArrayList<>(sel);
    }

   /** Orevista's screen instead of vanilla's resource pack screen (not the data pack one), or null. */
    @SuppressWarnings("unchecked")
    public static Screen replace(Screen s, Screen parent) {
        if (s == null || !ZPrefs.packsMenu || !s.getClass().getName().equals("net.minecraft.client.gui.screens.packs.PackSelectionScreen")) return null;
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            Object clientRepo = mc.getClass().getMethod("getResourcePackRepository").invoke(mc);
            Object[] found = new Object[3];   // repo, output, dir
            scan(s, found, 0);
            if (found[0] == null || found[0] != clientRepo) return null;
            Path dir = found[2] instanceof Path p ? p : (Path) mc.getClass().getMethod("getResourcePackDirectory").invoke(mc);
            return new ZResourcePacks(parent, clientRepo, (Consumer<Object>) found[1], dir);
        } catch (Throwable t) { System.out.println("[Orevista/Packs] " + t); return null; }
    }

   private static void scan(Object o, Object[] found, int depth) throws IllegalAccessException {
        List<Field> fs = new ArrayList<>();
        for (Class<?> c = o.getClass(); c != null && c != Object.class && c != Screen.class; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields()) if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())) fs.add(f);
        // the model first: its Consumer is the screen's output
        if (depth == 0) for (Field f : fs) if (f.getType().getName().endsWith("PackSelectionModel")) { f.setAccessible(true); Object m = f.get(o); if (m != null) scan(m, found, 1); }
        for (Field f : fs) {
            String tn = f.getType().getName();
            if (tn.endsWith("PackRepository")) { f.setAccessible(true); if (found[0] == null) found[0] = f.get(o); }
            else if (f.getType() == Consumer.class) {
                // the model has two Consumers: "output" takes the PackRepository, the other one takes a list entry
                f.setAccessible(true);
                String fn = f.getName().toLowerCase(java.util.Locale.ROOT);
                if (fn.contains("output") || fn.contains("apply")) found[1] = f.get(o);
                else if (found[1] == null && !fn.contains("change") && !fn.contains("entry")) found[1] = f.get(o);
            }
            else if (f.getType() == Path.class) { f.setAccessible(true); if (found[2] == null) found[2] = f.get(o); }
            else if (depth == 0 && tn.contains("Watcher")) {
                // the vanilla screen's folder watcher: it is never shown, so close it now
                try { f.setAccessible(true); Object w = f.get(o); if (w instanceof AutoCloseable ac) ac.close(); } catch (Throwable ignored) {}
            }
        }
    }

   // ---------------- packs (reflection on Mojang's PackRepository / Pack) ----------------

    @SuppressWarnings("unchecked")
    private List<String> selectedIds() {
        try { return new ArrayList<>((java.util.Collection<String>) repo.getClass().getMethod("getSelectedIds").invoke(repo)); } catch (Throwable t) { return new ArrayList<>(); }
    }

   @SuppressWarnings("unchecked")
    private List<Object> available() {
        try { return new ArrayList<>((java.util.Collection<Object>) repo.getClass().getMethod("getAvailablePacks").invoke(repo)); } catch (Throwable t) { return new ArrayList<>(); }
    }

   private Object pack(String id) { try { return repo.getClass().getMethod("getPack", String.class).invoke(repo, id); } catch (Throwable t) { return null; } }

   private static Object call(Object o, String m) { try { return o.getClass().getMethod(m).invoke(o); } catch (Throwable t) { return null; } }

   private static String str(Object comp) { try { return comp == null ? "" : String.valueOf(comp.getClass().getMethod("getString").invoke(comp)); } catch (Throwable t) { return ""; } }

   static String id(Object p) { Object o = call(p, "getId"); return o == null ? "" : (String) o; }

   private static String title(Object p) { String s = str(call(p, "getTitle")); return s.isBlank() ? id(p) : s; }

   private static String descr(Object p) { return str(call(p, "getDescription")).replace("\r", "").trim(); }

   private static boolean required(Object p) { return Boolean.TRUE.equals(call(p, "isRequired")); }

   private static boolean fixed(Object p) { return Boolean.TRUE.equals(call(p, "isFixedPosition")); }

   /** Packs the vanilla screen does not list: Fabric's per-mod packs (its own "hidden" flag, whatever it is called). */
    private static boolean hidden(Object p) {
        if (hiddenMethods == null) {
            hiddenMethods = new ArrayList<>();
            for (Method m : p.getClass().getMethods())
                if (m.getParameterCount() == 0 && (m.getReturnType() == boolean.class || m.getReturnType() == Boolean.class) && m.getName().toLowerCase(java.util.Locale.ROOT).contains("hidden")) hiddenMethods.add(m);
        }
        for (Method m : hiddenMethods) try { if (Boolean.TRUE.equals(m.invoke(p))) return true; } catch (Throwable ignored) {}
        // no flag found: the packs that come inside mods are required and can't be changed, so they stay out of the lists
        String id = id(p);
        return required(p) && !isVanilla(id) && !"fabric".equals(id) && !id.startsWith("file/");
    }

   private static boolean topFixed(Object p) { return fixed(p) && "TOP".equals(String.valueOf(call(p, "getDefaultPosition"))); }

   private static boolean compatible(Object p) {
        Object c = call(p, "getCompatibility");
        Object ok = c == null ? null : call(c, "isCompatible");
        return ok == null || Boolean.TRUE.equals(ok);
    }

   private static boolean isVanilla(String id) { return "vanilla".equals(id); }

   /** What Java says is wrong with a pack (Bedrock's "Error list"). */
    static List<String> errors(Object p) {
        List<String> l = new ArrayList<>();
        Object c = call(p, "getCompatibility");
        String n = c == null ? "" : String.valueOf(c);
        if (n.contains("OLD")) l.add(L.t("This pack was made for an older version of Minecraft. Some textures may not show."));
        else if (n.contains("NEW")) l.add(L.t("This pack was made for a newer version of Minecraft. Some textures may not show."));
        else if (!compatible(p)) l.add(L.t("This pack is not compatible with this version of Minecraft."));
        return l;
    }

   private boolean changed() { return !sel.equals(initial); }

   private void activate(String var1) {
      if (!this.sel.contains(var1)) {
         int i;
         for (i = this.sel.size(); i > 0; i--) {
            Object object = this.pack(this.sel.get(i - 1));
            if (object == null || !topFixed(object)) {
               break;
            }
         }

         this.sel.add(i, var1);
         this.picked = var1;
         ZPackUi.changed(this, var1, true);
      }
   }

   private void deactivate(String var1) {
      Object object = this.pack(var1);
      if (object != null && required(object)) {
         this.say(L.t("This pack is required and can't be deactivated"));
      } else {
         this.sel.remove(var1);
         this.picked = var1;
         ZPackUi.changed(this, var1, false);
      }
   }

   /** dir +1 = up (more priority), -1 = down. */
    private void move(String id, int dir) {
        int i = sel.indexOf(id), j = i + dir;
        if (i < 0 || j < 0 || j >= sel.size()) return;
        Object a = pack(id), c = pack(sel.get(j));
        if (a == null || c == null || fixed(a) || fixed(c)) return;
        sel.set(i, sel.get(j));
        sel.set(j, id);
    }

   private void commit() {
        try { commitPacks(); }
        finally {
            if (!pendingAside.isEmpty()) {
                List<Path> l = new ArrayList<>(pendingAside);
                pendingAside.clear();
                // after the reload the game no longer reads the old zip
                Thread t = new Thread(() -> { try { Thread.sleep(8000); } catch (InterruptedException ignored) {} for (Path f : l) moveAside(f, "packs-antiguos"); }, "Orevista old packs");
                t.setDaemon(true);
                t.start();
            }
        }
    }

   private void commitPacks() {
        try {
            if (changed()) repo.getClass().getMethod("setSelected", java.util.Collection.class).invoke(repo, new ArrayList<>(sel));
        } catch (Throwable t) { System.out.println("[Orevista/Packs] select " + t); }
        if (output != null) {
            try { output.accept(repo); return; } catch (Throwable t) { System.out.println("[Orevista/Packs] apply " + t); }
        }
        // same as vanilla's output: save the list in options.txt and reload if it changed
        boolean done = false;
        try {
            Object opts = minecraft.getClass().getField("options").get(minecraft);
            Object before = null;
            try { before = new ArrayList<>((java.util.Collection<?>) opts.getClass().getField("resourcePacks").get(opts)); } catch (Throwable ignored) {}
            for (Method m : opts.getClass().getMethods())
                if (m.getName().equals("updateResourcePacks") && m.getParameterCount() == 1) { m.invoke(opts, repo); done = true; break; }
            Object after = null;
            try { after = new ArrayList<>((java.util.Collection<?>) opts.getClass().getField("resourcePacks").get(opts)); } catch (Throwable ignored) {}
            // the list changed but nothing reloaded it: reload now
            if (done && changed() && before != null && before.equals(after)) done = false;
        } catch (Throwable t) { System.out.println("[Orevista/Packs] update " + t); }
        if (!done && changed()) {
            try {
                Object opts = minecraft.getClass().getField("options").get(minecraft);
                Object list = opts.getClass().getField("resourcePacks").get(opts);
                if (list instanceof java.util.List<?> l) { @SuppressWarnings("unchecked") java.util.List<String> ls = (java.util.List<String>) l; ls.clear(); for (String id : sel) if (pack(id) != null && !required(pack(id))) ls.add(id); }
                opts.getClass().getMethod("save").invoke(opts);
            } catch (Throwable t) { System.out.println("[Orevista/Packs] save " + t); }
            try { minecraft.getClass().getMethod("reloadResourcePacks").invoke(minecraft); } catch (Throwable t) { System.out.println("[Orevista/Packs] reload " + t); }
        }
        minecraft.gui.setScreen(parent);
    }

   private void reload() {
        icons.clear(); iconSource.clear(); sizes.clear();
        try { repo.getClass().getMethod("reload").invoke(repo); } catch (Throwable t) { System.out.println("[Orevista/Packs] reload " + t); }
        sel.removeIf(id -> pack(id) == null);
    }

   private void openFolder() {
        try {
            Files.createDirectories(packDir);
            Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, packDir.toUri());
        } catch (Throwable t) {
            try { java.awt.Desktop.getDesktop().open(packDir.toFile()); } catch (Throwable t2) { say(L.t("Couldn't open the folder")); }
        }
    }

   private void openUrl(String url) {
        try { Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, java.net.URI.create(url)); }
        catch (Throwable t) { say(L.t("Couldn't open the browser")); }
    }

   private static java.net.http.HttpRequest.Builder req(String url) {
        return java.net.http.HttpRequest.newBuilder(java.net.URI.create(url)).timeout(java.time.Duration.ofSeconds(20)).header("User-Agent", "Bedrocky (Minecraft mod; resource packs)");
    }

   private static String httpGet(String url) throws Exception {
        java.net.http.HttpResponse<String> r = HTTP.send(req(url).header("Accept", "application/json").GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString());
        return r.statusCode() / 100 == 2 ? r.body() : null;
    }

   private static String sha1(Path f) throws Exception {
        java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
        try (java.io.InputStream in = new java.io.BufferedInputStream(Files.newInputStream(f))) {
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) md.update(buf, 0, n);
        }
        StringBuilder hex = new StringBuilder();
        for (byte x : md.digest()) hex.append(String.format("%02x", x));
        return hex.toString();
    }

   private Path fileOf(String id) { return id.startsWith("file/") ? packDir.resolve(id.substring(5)) : null; }

   /** Looked up once per pack, in the background; null while unknown. */
    private Modrinth modrinth(String id) {
        Object o = modrinth.get(id);
        if (o instanceof Modrinth m) return m;
        if (o != null) return null;
        Path f = fileOf(id);
        if (f == null || !Files.isRegularFile(f)) { modrinth.put(id, new Modrinth(null, null, null, null)); return null; }
        modrinth.put(id, Boolean.TRUE);
        Thread t = new Thread(() -> {
            String h = null;
            try {
                h = sha1(f);
                String v = httpGet("https://api.modrinth.com/v2/version_file/" + h + "?algorithm=sha1");
                if (v != null) {
                    com.google.gson.JsonObject o2 = com.google.gson.JsonParser.parseString(v).getAsJsonObject();
                    modrinth.put(id, new Modrinth(o2.get("project_id").getAsString(), o2.get("id").getAsString(), o2.get("version_number").getAsString(), h));
                    return;
                }
            } catch (Throwable e) { System.out.println("[Orevista/Packs] modrinth " + e); }
            modrinth.put(id, new Modrinth(null, null, null, h));
        }, "Orevista pack lookup");
        t.setDaemon(true);
        t.start();
        return null;
    }

   private static String gameVersion() {
        try {
            Object v = Class.forName("net.minecraft.SharedConstants").getMethod("getCurrentVersion").invoke(null);
            for (String m : new String[] { "name", "getName", "id", "getId" }) try { Object r = v.getClass().getMethod(m).invoke(v); if (r instanceof String str && !str.isBlank()) return str; } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        return null;
    }

   private void update(String var1) {
      if (!this.updating) {
         Path path = this.fileOf(var1);
         if (path != null && Files.isRegularFile(path)) {
            this.updating = true;
            this.say(L.t("Looking for updates…"));
            Thread thread = new Thread(
               () -> {
                  String s;
                  try {
                     String s1 = sha1(path);
                     String s2 = gameVersion();
                     String s3 = "{\"loaders\":[\"minecraft\"]" + (s2 != null ? ",\"game_versions\":[\"" + s2 + "\"]" : "") + "}";
                     HttpResponse httpresponse = HTTP.send(
                        req("https://api.modrinth.com/v2/version_file/" + s1 + "/update?algorithm=sha1")
                           .header("Content-Type", "application/json")
                           .header("Accept", "application/json")
                           .POST(BodyPublishers.ofString(s3))
                           .build(),
                        BodyHandlers.ofString()
                     );
                     if (httpresponse.statusCode() == 404) {
                        s = L.t("This pack is not on Modrinth or has no version for this Minecraft");
                     } else if (httpresponse.statusCode() / 100 != 2) {
                        s = L.t("Modrinth didn't respond. Try again later.");
                     } else {
                        JsonObject jsonobject = JsonParser.parseString((String)httpresponse.body()).getAsJsonObject();
                        JsonObject jsonobject1 = null;

                        for (JsonElement jsonelement : jsonobject.getAsJsonArray("files")) {
                           JsonObject jsonobject2 = jsonelement.getAsJsonObject();
                           if (jsonobject1 == null || jsonobject2.has("primary") && jsonobject2.get("primary").getAsBoolean()) {
                              jsonobject1 = jsonobject2;
                           }
                        }

                        String s7 = jsonobject1 == null ? null : jsonobject1.getAsJsonObject("hashes").get("sha1").getAsString();
                        if (jsonobject1 != null && !s1.equalsIgnoreCase(s7)) {
                           String s8 = jsonobject1.get("filename").getAsString().replaceAll("[\\\\/:*?\"<>|]", "_");
                           Path path1 = this.packDir.resolve(s8);
                           if (Files.exists(path1)) {
                              path1 = this.packDir
                                 .resolve(
                                    s8.replaceFirst("(\\.zip)?$", "")
                                       + "-"
                                       + jsonobject.get("version_number").getAsString().replaceAll("[^A-Za-z0-9._-]", "_")
                                       + ".zip"
                                 );
                           }

                           HttpResponse httpresponse1 = HTTP.send(req(jsonobject1.get("url").getAsString()).GET().build(), BodyHandlers.ofFile(path1));
                           if (httpresponse1.statusCode() / 100 == 2) {
                              String s4 = "file/" + path1.getFileName();
                              String s5 = jsonobject.get("version_number").getAsString();
                              this.minecraft.execute(() -> this.swapAfterUpdate(var1, s4, path, s5));
                              this.updating = false;
                              return;
                           }

                           try {
                              Files.deleteIfExists(path1);
                           } catch (Throwable throwable) {
                           }

                           s = L.t("Couldn't download the update");
                        } else {
                           s = L.t("You already have the latest version");
                        }
                     }
                  } catch (Throwable throwable1) {
                     System.out.println("[Orevista/Packs] update " + throwable1);
                     s = L.t("Couldn't look for updates");
                  }

                  String s6 = s;
                  this.updating = false;
                  this.minecraft.execute(() -> this.say(s6));
               },
               "Orevista pack update"
            );
            thread.setDaemon(true);
            thread.start();
         } else {
            this.say(L.t("Only .zip packs downloaded from Modrinth can be updated"));
         }
      }
   }

   /** The new file takes the old one's place in the list; the old file goes to config/orevista/packs-antiguos. */
    private void swapAfterUpdate(String oldId, String newId, Path oldFile, String version) {
        reload();
        int i = sel.indexOf(oldId);
        if (i >= 0 && pack(newId) != null) sel.set(i, newId);
        modrinth.remove(oldId); modrinth.remove(newId);
        if (oldId.equals(picked)) picked = newId;
        if (oldId.equals(infoId)) infoId = newId;
        String note = "";
        if (i < 0) note = moveAside(oldFile, "packs-antiguos") ? "" : L.t(" (the old file is still in the folder)");
        else { pendingAside.add(oldFile); note = L.t(" (the old file will be moved aside when you leave)"); }
        say(L.t("Updated to version ") + version + note);
    }

   private static boolean moveAside(Path f, String folder) {
        try {
            Path d = java.nio.file.Paths.get("config", "orevista", folder);
            Files.createDirectories(d);
            Path to = d.resolve(f.getFileName());
            if (Files.exists(to)) to = d.resolve(System.currentTimeMillis() + "-" + f.getFileName());
            Files.move(f, to);
            return true;
        } catch (Throwable t) { System.out.println("[Orevista/Packs] move " + t); return false; }
    }

   /** Bedrock's "Delete": the pack goes to the Recycle Bin (or config/orevista/packs-eliminados), never deleted for good. */
    private void remove(String id) {
        Path f = fileOf(id);
        if (f == null || !Files.exists(f)) { say(L.t("This pack comes with the game or a mod and can't be deleted")); return; }
        boolean wasActive = sel.remove(id);
        boolean ok = false;
        try { if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.MOVE_TO_TRASH)) ok = java.awt.Desktop.getDesktop().moveToTrash(f.toFile()); } catch (Throwable ignored) {}
        boolean trash = ok;
        if (!ok) ok = moveAside(f, "packs-eliminados");
        if (!ok) {
            if (wasActive) sel.add(id);
            say(L.t("Couldn't delete it: the game is using it. Deactivate it, leave this screen and try again."));
            return;
        }
        infoId = null; confirmDelete = false;
        if (id.equals(picked)) picked = null;
        reload();
        say(trash ? L.t("Pack deleted (it's in the Recycle Bin)") : L.t("Pack deleted (it's in config/orevista/packs-eliminados)"));
    }

   private void openInfo(String id) { infoId = id; confirmDelete = false; infoScroll = 0; modrinth(id); }

   private static String format(Object var0) {
      String s = id(var0);
      String s1 = formats.get(s);
      if (s1 != null) {
         return s1;
      } else {
         String s2 = "";

         try {
            byte[] abyte = rootFile(var0, "pack.mcmeta");
            if (abyte != null) {
               JsonObject jsonobject = JsonParser.parseString(new String(abyte, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("pack");
               if (jsonobject.has("min_format") && jsonobject.has("max_format")) {
                  s2 = jsonobject.get("min_format") + " – " + jsonobject.get("max_format");
               } else if (jsonobject.has("pack_format")) {
                  s2 = jsonobject.get("pack_format").toString();
               }
            }
         } catch (Throwable throwable) {
         }

         formats.put(s, s2);
         return s2;
      }
   }

   private String location(Object p) {
        String id = id(p);
        Path f = fileOf(id);
        if (f != null) return f.toAbsolutePath().normalize().toString().replace('\\', '/');
        if (isVanilla(id)) return L.t("Inside the game");
        return L.t("Inside a mod (") + id + ")";
    }

   private void copy(String s) {
        try { Object kh = minecraft.getClass().getField("keyboardHandler").get(minecraft); kh.getClass().getMethod("setClipboard", String.class).invoke(kh, s); say(L.t("Copied")); }
        catch (Throwable t) { say(L.t("Couldn't copy")); }
    }

   /** One "LABEL: value" row of the info box, with the teal line under it. Returns the bottom. */
    private int infoRow(GuiGraphicsExtractor g, int x0, int x1, int y, String label, String value) {
        float sc = u(0.8f), lab = font.width(label) * ZText.crisp(sc) + u(3);
        List<String> lines = ZText.wrap(font, value, x1 - x0 - lab, u(0.75f));
        if (lines.isEmpty()) lines = List.of("—");
        float lh = u(14.5f), cy = y + u(9);
        ZText.draw(g, font, label, x0, cy, sc, 0xFFFFFFFF, false, true);
        for (String l : lines) { ZText.draw(g, font, l, x0 + lab, cy, u(0.75f), 0xFFE6E6E6, false, false); cy += lh; }
        int bottom = Math.round(y + u(4) + lines.size() * lh);
        g.fill(x0, bottom, x1, bottom + px(1), LINE);
        return bottom + px(1);
    }

   private void infoDialog(GuiGraphicsExtractor g) {
        Object p = pack(infoId);
        if (p == null) { infoId = null; return; }
        String pid = infoId;
        g.fill(0, 0, width, height, 0xB0000000);
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        b.hit(0, 0, width, height, () -> {});   // the list behind does not take clicks
        int dx0 = b.X(57), dx1 = b.X(422.5f), dy0 = b.Y(26), dy1 = b.Y(242.5f);
        // frame: light outline, grey title bar, dark body
        g.fill(dx0, dy0, dx1, dy1, 0xFF8B8B8D);
        g.fill(dx0 + px(1), dy0 + px(1), dx1 - px(1), dy1 - px(1), 0xFFFFFFFF);
        g.fill(dx0 + px(2), dy0 + px(2), dx1 - px(2), dy1 - px(2), 0xFFC6C6C6);
        int ty1 = b.Y(47);
        ZText.draw(g, font, confirmDelete ? L.t("Delete Pack") : L.t("Pack Information"), (dx0 + dx1) / 2f, (dy0 + ty1) / 2f + px(1), u(0.92f), 0xFF3C3C3C, true, false);
        int cxs = px(6), ccx = dx1 - px(10), ccy = (dy0 + ty1) / 2 + px(1);
        boolean ch = b.over(ccx - px(7), ccy - px(7), ccx + px(7), ccy + px(7));
        if (ch) g.fill(ccx - px(7), ccy - px(7), ccx + px(7), ccy + px(7), 0xFFB1B2B5);
        for (int i = -cxs / 2; i <= cxs / 2; i++) { g.fill(ccx + i, ccy + i, ccx + i + px(1), ccy + i + px(1), 0xFF3C3C3C); g.fill(ccx + i, ccy - i, ccx + i + px(1), ccy - i + px(1), 0xFF3C3C3C); }
        b.hit(ccx - px(7), ccy - px(7), ccx + px(7), ccy + px(7), () -> { if (confirmDelete) confirmDelete = false; else infoId = null; });
        int bx0 = dx0 + b.X(5.5f), bx1 = dx1 - b.X(5.5f), by0 = ty1, by1 = dy1 - b.Y(5.5f);
        g.fill(bx0 - px(1), by0, bx1 + px(1), by1 + px(1), 0xFF5A5A5C);
        g.fill(bx0, by0 + px(1), bx1, by1, 0xFF121212);

        if (confirmDelete) {
            int y = by0 + px(14);
            y = paragraph(g, bx0 + px(8), bx1 - px(8), y, L.t("Are you sure you want to delete \"") + title(p) + L.t("\"? It will be moved to the Recycle Bin, so you can get it back."));
            y += px(10);
            int bw = (bx1 - bx0 - px(24)) / 2;
            lightButton(g, bx0 + px(8), y, bx0 + px(8) + bw, y + px(17), L.t("Cancel"), true, () -> confirmDelete = false);
            redButton(g, bx1 - px(8) - bw, y, bx1 - px(8), y + px(17), L.t("Delete"), () -> remove(pid));
            return;
        }

        g.enableScissor(bx0, by0 + px(1), bx1, by1);
        b.clipTop = by0 + px(1); b.clipBottom = by1;
        int cx0 = bx0 + px(7), cx1 = bx1 - px(9);
        int y0 = by0 + px(11) - Math.round(infoScroll), y = y0;
        // pack card: icon (click = change its picture), name, description, Actualizar / Eliminar
        int cardTop = y, is = px(44);
        int btnW = px(77), btnH = px(17.5f);
        boolean file = fileOf(pid) != null;
        g.fill(cx0, y, cx0 + is + px(2), y + is + px(2), 0xFF2B2B2B);
        drawIcon(g, p, cx0 + px(1), y + px(1), is);
        boolean ih = b.over(cx0, y, cx0 + is + px(2), y + is + px(2));
        if (ih) {
            int ps = Math.max(8, is / 3);
            g.fill(cx0 + px(1) + is - ps, y + px(1) + is - ps, cx0 + px(1) + is, y + px(1) + is, 0xE01E1E1E);
            ZPlay.drawIcon(g, ZPlay.IC_PENCIL, ZPlay.IC_PENCIL_P, cx0 + px(1) + is - ps + 2, y + px(1) + is - ps + 2, ps - 4);
        }
        b.hit(cx0, y, cx0 + is + px(2), y + is + px(2), () -> { infoId = null; iconPage = pid; pageScroll = scroll; scroll = 0; });
        float tx = cx0 + is + px(4);
        float tRoom = cx1 - btnW - px(6) - tx;
        ZText.fit(g, font, title(p), tx, y + u(6.5f), tRoom, u(0.88f), 0xFFFFFFFF, false, false);
        float ly = y + u(19);
        int dl = 0;
        for (String l : descr(p).split("\n")) for (String w : ZText.wrap(font, l, tRoom, u(0.75f))) { if (dl++ < 3) { ZText.draw(g, font, w, tx, ly, u(0.75f), 0xFFE6E6E6, false, false); ly += u(11); } }
        int btx = cx1 - btnW - px(4);
        lightButton(g, btx, y + px(5), btx + btnW, y + px(5) + btnH, updating ? L.t("Searching…") : L.t("Update"), file && !updating, () -> update(pid));
        lightButton(g, btx, y + px(30), btx + btnW, y + px(30) + btnH, L.t("Delete"), file, () -> confirmDelete = true);
        if (!file) {
            // why both are grey: the pack is part of the game or of a mod
            String why = isVanilla(pid) || pid.equals("programmer_art") || pid.equals("high_contrast") ? L.t("Comes with the game: it updates with Minecraft.") : L.t("Comes inside a mod: it is updated or removed with that mod.");
            float wy = y + px(52) + u(5);
            for (String w : ZText.wrap(font, why, btnW + px(8), u(0.6f))) { ZText.draw(g, font, w, btx - px(4), wy, u(0.6f), 0xFFB0B0B0, false, false); wy += u(8); }
        }
        y += Math.max(is + px(2), file ? px(52) : px(70)) + px(2);
        // rows
        Modrinth m = modrinth(pid);
        String ver = m == null ? (file ? L.t("Searching…") : "—") : m.version != null ? m.version + " (Modrinth)" : "—";
        y = infoRow(g, cx0 + px(4), cx1 - px(4), y, L.t("Pack ID").toUpperCase(L.locale()) + ":", pid);
        y = infoRow(g, cx0 + px(4), cx1 - px(4), y, L.t("Pack Version").toUpperCase(L.locale()) + ":", ver);
        String fmt = format(p);
        y = infoRow(g, cx0 + px(4), cx1 - px(4), y, L.t("Pack Format").toUpperCase(L.locale()) + ":", fmt.isEmpty() ? "—" : fmt);
        String sz = size(pid);
        if (!sz.isEmpty()) y = infoRow(g, cx0 + px(4), cx1 - px(4), y, L.t("Size").toUpperCase(L.locale()) + ":", sz);
        y = infoRow(g, cx0 + px(4), cx1 - px(4), y, L.t("File Location").toUpperCase(L.locale()) + ":", location(p));
        // card outline
        int o = px(1);
        g.fill(cx0 - px(2), cardTop - px(2), cx1, cardTop - px(2) + o, 0xFF2B2B2B);
        g.fill(cx0 - px(2), y + px(2), cx1, y + px(2) + o, 0xFF2B2B2B);
        g.fill(cx0 - px(2), cardTop - px(2), cx0 - px(2) + o, y + px(3), 0xFF2B2B2B);
        g.fill(cx1 - o, cardTop - px(2), cx1, y + px(3), 0xFF2B2B2B);
        y += px(10);
        // error list
        ZText.draw(g, font, L.t("Error List").toUpperCase(L.locale()), cx0, y + u(5), u(0.88f), 0xFFFFFFFF, false, true);
        y += px(13);
        List<String> errs = errors(p);
        int ey0 = y;
        if (errs.isEmpty()) { y = paragraph(g, cx0 + px(4), cx1 - px(4), y + px(3), L.t("This pack has no errors.")) + px(3); }
        else {
            int cb = px(23);
            for (String e : errs) {
                ZText.draw(g, font, L.t("Error"), cx0 + px(4), y + u(11), u(0.9f), 0xFFE5595B, false, false);
                g.fill(cx0 + px(2), y + px(22), cx1 - cb - px(6), y + px(23), LINE);
                y = paragraph(g, cx0 + px(4), cx1 - cb - px(8), y + px(25), e) + px(4);
            }
            String all = title(p) + " (" + pid + ")\n" + String.join("\n", errs);
            int bx = cx1 - cb - px(3), byy = ey0 + px(3);
            lightButton(g, bx, byy, bx + cb, byy + cb, "", true, () -> copy(all));
            // two sheets: Bedrock's copy glyph
            int q = Math.max(1, px(1)), sw = Math.round(cb * 0.36f), sh = Math.round(cb * 0.46f), ox = bx + Math.round(cb * 0.26f), oy = byy + Math.round(cb * 0.2f);
            for (int k = 1; k >= 0; k--) {
                int xx = ox + k * Math.round(cb * 0.14f), yy = oy + (1 - k) * Math.round(cb * 0.14f);
                g.fill(xx, yy, xx + sw, yy + sh, 0xFF3C3C3C);
                g.fill(xx + q, yy + q, xx + sw - q, yy + sh - q, 0xFFE6E6E6);
                for (int ln = 1; ln <= 3; ln++) g.fill(xx + 2 * q, yy + ln * sh / 4, xx + sw - 2 * q, yy + ln * sh / 4 + q, 0xFF3C3C3C);
            }
        }
        g.fill(cx0 - px(2), ey0 - px(1), cx1, ey0, 0xFF2B2B2B);
        g.fill(cx0 - px(2), y, cx1, y + px(1), 0xFF2B2B2B);
        y += px(8);
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();
        infoMax = Math.max(0, (y - y0) - (by1 - by0 - px(12)));
        infoScroll = Math.max(0, Math.min(infoScroll, infoMax));
        if (infoMax > 0) {
            int sx0 = bx1 - px(5), sx1 = bx1 - px(2), t0 = by0 + px(4), t1 = by1 - px(4);
            g.fill(sx0, t0, sx1, t1, 0xFF424242);
            int th = Math.max(px(16), Math.round((t1 - t0) * (by1 - by0) / (float) (y - y0)));
            int tyy = t0 + Math.round((t1 - t0 - th) * infoScroll / infoMax);
            g.fill(sx0, tyy, sx1, tyy + th, 0xFFC6C6C6);
        }
    }

   private void redButton(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, String label, Runnable r) {
        boolean hov = b.over(x0, y0, x1, y1);
        int o = Math.max(1, Math.round(u(0.66f))), e = px(1);
        g.fill(x0, y0, x1, y1, hov ? 0xFFFAFAFA : 0xFF121212);
        g.fill(x0 + o, y0 + o, x1 - o, y1 - o, hov ? 0xFFCF4A4A : 0xFFCA3636);
        g.fill(x0 + o, y1 - o - e, x1 - o, y1 - o, 0xFFAD1D1D);
        g.fill(x0 + o, y0 + o, x1 - o, y0 + o + e, 0xFFD55E5E);
        ZText.fit(g, font, label, (x0 + x1) / 2f, (y0 + y1 - e) / 2f + 0.5f, x1 - x0 - u(8), u(0.85f), 0xFFFFFFFF, true, false);
        b.hit(x0, y0, x1, y1, r);
    }

   private void openModrinth() {
        try { Class.forName("com.mojang.blaze3d.Blaze3D").getMethod("openUri", java.net.URI.class).invoke(null, java.net.URI.create("https://modrinth.com/resourcepacks")); }
        catch (Throwable t) { say(L.t("Couldn't open the browser")); }
    }

   @Override
    public void onFilesDrop(List<Path> files) {
        int n = 0;
        for (Path p : files) {
            try {
                String name = p.getFileName().toString();
                if (!(name.toLowerCase(java.util.Locale.ROOT).endsWith(".zip") || Files.isDirectory(p))) continue;
                Path to = packDir.resolve(name);
                if (Files.exists(to)) continue;
                if (Files.isDirectory(p)) {
                    try (java.util.stream.Stream<Path> w = Files.walk(p)) {
                        for (Path q : (Iterable<Path>) w::iterator) {
                            Path d = to.resolve(p.relativize(q).toString());
                            if (Files.isDirectory(q)) Files.createDirectories(d); else Files.copy(q, d);
                        }
                    }
                } else Files.copy(p, to);
                n++;
            } catch (Throwable t) { System.out.println("[Orevista/Packs] drop " + t); }
        }
        if (n > 0) { reload(); openMine = true; }
        say(n > 0 ? L.t("Packs added: ") + n : L.t("Drop resource pack .zip files"));
    }

   private void say(String s) { toast = s; toastUntil = System.currentTimeMillis() + 3500; }

   static String key(String id) { return id.replaceAll("[^A-Za-z0-9._-]", "_"); }

   static java.io.File custom(String id) { return new java.io.File(ICON_DIR, key(id) + ".png"); }

   static String sourceOf(String id) { return iconSource.getOrDefault(id, ""); }

   /** Forget the picture so it is loaded again (after changing your own image). */
    static void forget(String id) { icons.remove(id); iconSource.remove(id); }

   /** The picture of a pack: your own image, its pack.png, the icon of the mod it comes from, or nothing (null). */
    static ZFriends.Tex icon(Object p) {
        String id = id(p);
        Object o = icons.get(id);
        if (o instanceof ZFriends.Tex t) return t;
        if (o instanceof java.awt.image.BufferedImage img) {
            try { ZFriends.Tex t = ZFriends.upload(img, "pack_icon_" + (texSeq++)); icons.put(id, t); return t; } catch (Throwable e) { icons.put(id, Boolean.FALSE); return null; }
        }
        if (o == null) {
            icons.put(id, Boolean.TRUE);
            String title = title(p);
            Thread th = new Thread(() -> {
                java.awt.image.BufferedImage img = null;
                try {
                    java.io.File c = custom(id);
                    if (c.isFile()) { img = javax.imageio.ImageIO.read(c); if (img != null) iconSource.put(id, L.t("your image")); }
                } catch (Throwable ignored) {}
                if (img == null) { img = packPng(p); if (img != null) iconSource.put(id, L.t("the pack itself (pack.png)")); }
                if (img == null) { img = modIcon(id, title); if (img != null) iconSource.put(id, L.t("the mod's icon")); }
                if (img != null) icons.put(id, ZShaderIcons.square(img, 128));
                else icons.put(id, Boolean.FALSE);
            }, "Orevista pack icon");
            th.setDaemon(true);
            th.start();
        }
        return null;
    }

   /** pack.png: straight from the .zip / folder, from the game's own built-in packs, or through the game's pack reader. */
    private static byte[] rootFile(Object p, String name) {
        String id = id(p);
        // 1) packs in the resourcepacks folder: read the file ourselves
        Path f = id.startsWith("file/") && dirNow != null ? dirNow.resolve(id.substring(5)) : null;
        if (f != null) {
            try {
                if (Files.isDirectory(f)) {
                    Path png = f.resolve(name);
                    if (Files.isRegularFile(png)) try (java.io.InputStream in = Files.newInputStream(png)) { return in.readAllBytes(); }
                } else if (Files.isRegularFile(f)) {
                    try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(f.toFile())) {
                        java.util.zip.ZipEntry e = z.getEntry(name);
                        if (e == null) for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                            java.util.zip.ZipEntry x = en.nextElement();
                            if (x.getName().endsWith("/" + name) && x.getName().indexOf('/') == x.getName().length() - name.length() - 1) { e = x; break; }   // zipped inside one folder
                        }
                        if (e != null) try (java.io.InputStream in = z.getInputStream(e)) { return in.readAllBytes(); }
                    }
                }
            } catch (Throwable t) { System.out.println("[Orevista/Packs] " + name + " " + id + " " + t); }
        }
        // 2) the game's own packs (Default, Programmer Art, High Contrast) live in the game jar
        String[] res = isVanilla(id) ? new String[] { name, "assets/minecraft/" + name } : new String[] { "resourcepacks/" + id + "/" + name, "assets/minecraft/resourcepacks/" + id + "/" + name };
        for (String r : res) {
            for (ClassLoader cl : new ClassLoader[] { Pack0.loader(), Thread.currentThread().getContextClassLoader(), ZResourcePacks.class.getClassLoader() }) {
                if (cl == null) continue;
                try (java.io.InputStream in = cl.getResourceAsStream(r)) { if (in != null) return in.readAllBytes(); } catch (Throwable ignored) {}
            }
        }
        // 3) through the game's pack reader (any method that opens the pack, any root-resource reader)
        Object pr = null;
        try {
            for (Method m : p.getClass().getMethods())
                if (m.getParameterCount() == 0 && m.getReturnType().getName().endsWith("PackResources")) { pr = m.invoke(p); break; }
            if (pr != null) {
                Class<?> prc = Class.forName("net.minecraft.server.packs.PackResources");
                for (Method m : prc.getMethods()) {
                    if (m.getParameterCount() != 1 || m.getParameterTypes()[0] != String[].class) continue;
                    Object sup = m.invoke(pr, (Object) new String[] { name });
                    if (sup == null) continue;
                    for (Method g2 : sup.getClass().getInterfaces().length > 0 ? sup.getClass().getInterfaces()[0].getMethods() : new Method[0]) {
                        if (g2.getParameterCount() == 0 && java.io.InputStream.class.isAssignableFrom(g2.getReturnType())) {
                            try (java.io.InputStream in = (java.io.InputStream) g2.invoke(sup)) { return in.readAllBytes(); }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            if (!loggedReader) { loggedReader = true; System.out.println("[Orevista/Packs] pack reader " + id + " " + (t.getCause() != null ? t.getCause() : t)); }
        } finally {
            if (pr instanceof AutoCloseable ac) try { ac.close(); } catch (Throwable ignored) {}
        }
        return null;
    }

   private static java.awt.image.BufferedImage packPng(Object p) {
        byte[] d = rootFile(p, "pack.png");
        try { return d == null ? null : javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(d)); } catch (Throwable t) { return null; }
    }

   /** Packs that come inside a mod (Fabric Mod "X", modid/name, modid:name): the mod's own icon. */
    private static java.awt.image.BufferedImage modIcon(String id, String title) {
        try {
            Class<?> fl = Class.forName("net.fabricmc.loader.api.FabricLoader"), mc = Class.forName("net.fabricmc.loader.api.ModContainer"), mm = Class.forName("net.fabricmc.loader.api.metadata.ModMetadata");
            Object loader = fl.getMethod("getInstance").invoke(null);
            Method getMeta = mc.getMethod("getMetadata"), iconPath = mm.getMethod("getIconPath", int.class), name = mm.getMethod("getName"), mid = mm.getMethod("getId"), find = mc.getMethod("findPath", String.class);
            java.util.Collection<?> mods = (java.util.Collection<?>) fl.getMethod("getAllMods").invoke(loader);
            List<String> want = new ArrayList<>();
            String bare = id.startsWith("file/") ? "" : id;
            for (String part : bare.split("[:/]")) if (!part.isBlank()) want.add(part.toLowerCase(java.util.Locale.ROOT));
            java.util.regex.Matcher q = java.util.regex.Pattern.compile("\"([^\"]+)\"").matcher(title);
            String quoted = q.find() ? q.group(1).toLowerCase(java.util.Locale.ROOT) : null;
            Object hit = null;
            for (Object m : mods) {
                Object meta = getMeta.invoke(m);
                String i = String.valueOf(mid.invoke(meta)).toLowerCase(java.util.Locale.ROOT), n = String.valueOf(name.invoke(meta)).toLowerCase(java.util.Locale.ROOT);
                if (want.contains(i) || (quoted != null && (quoted.equals(n) || quoted.equals(i)))) { hit = m; if (want.isEmpty() || want.get(0).equals(i) || quoted != null) break; }
            }
            if (hit == null) return null;
            java.util.Optional<?> ip = (java.util.Optional<?>) iconPath.invoke(getMeta.invoke(hit), 128);
            if (ip.isEmpty()) return null;
            java.util.Optional<?> path = (java.util.Optional<?>) find.invoke(hit, String.valueOf(ip.get()));
            if (path.isEmpty()) return null;
            try (java.io.InputStream in = Files.newInputStream((Path) path.get())) { return javax.imageio.ImageIO.read(in); }
        } catch (Throwable t) { return null; }
    }

   static void drawIcon(GuiGraphicsExtractor g, Object p, int x, int y, int s) {
        ZFriends.Tex t = icon(p);
        if (t != null) ZPlay.drawTexture(g, t.id(), x, y, s, s);
        else ZPlay.drawTexture(g, UNKNOWN, x, y, s, s);
    }

   static boolean setCustom(String id, java.io.File image) {
        try {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(image);
            if (img == null) return false;
            ICON_DIR.mkdirs();
            javax.imageio.ImageIO.write(ZShaderIcons.square(img, 128), "png", custom(id));
            forget(id);
            return true;
        } catch (Throwable t) { System.out.println("[Orevista/Packs] custom icon " + t); return false; }
    }

   /** Your image is moved aside (to pack-icons/quitadas), never deleted. */
    static void removeCustom(String id) {
        try {
            java.io.File c = custom(id);
            if (c.isFile()) {
                java.io.File d = new java.io.File(ICON_DIR, "quitadas");
                d.mkdirs();
                Files.move(c.toPath(), new java.io.File(d, key(id) + "-" + System.currentTimeMillis() + ".png").toPath());
            }
        } catch (Throwable t) { System.out.println("[Orevista/Packs] remove icon " + t); }
        forget(id);
    }

   /** "33.6MB" for packs in the resourcepacks folder, "" for built-in ones. */
    private String size(String id) {
        if (!id.startsWith("file/")) return "";
        String s = sizes.get(id);
        if (s != null) return s;
        sizes.put(id, "");
        Path f = packDir.resolve(id.substring(5));
        Thread th = new Thread(() -> {
            long n = 0;
            try {
                if (Files.isDirectory(f)) { try (java.util.stream.Stream<Path> w = Files.walk(f)) { n = w.filter(Files::isRegularFile).mapToLong(q -> { try { return Files.size(q); } catch (Throwable e) { return 0; } }).sum(); } }
                else n = Files.size(f);
            } catch (Throwable ignored) {}
            double mb = n / 1048576.0;
            sizes.put(id, mb >= 100 ? String.format(java.util.Locale.ROOT, "%.0fMB", mb) : mb >= 0.01 ? String.format(java.util.Locale.ROOT, "%.2fMB", mb).replaceAll("(\\.\\d)0MB$", "$1MB") : String.format(java.util.Locale.ROOT, "%.0fKB", n / 1024.0));
        }, "Orevista pack size");
        th.setDaemon(true);
        th.start();
        return "";
    }

   private static Object stack(String item) {
        try {
            Object it = Class.forName("net.minecraft.world.item.Items").getField(item).get(null);
            return Class.forName("net.minecraft.world.item.Item").getMethod("getDefaultInstance").invoke(it);
        } catch (Throwable t) {
            try {
                Object it = Class.forName("net.minecraft.world.item.Items").getField(item).get(null);
                for (java.lang.reflect.Constructor<?> k : Class.forName("net.minecraft.world.item.ItemStack").getConstructors())
                    if (k.getParameterCount() == 1 && k.getParameterTypes()[0].isInstance(it)) return k.newInstance(it);
            } catch (Throwable ignored) {}
            System.out.println("[Orevista/Packs] item " + item + " " + t);
            return null;
        }
    }

   private void item(GuiGraphicsExtractor g, Object st, float x, float y, float size) {
        if (!(st instanceof net.minecraft.world.item.ItemStack s)) return;
        g.pose().pushMatrix();
        g.pose().translate(ZText.snap(x), ZText.snap(y));
        g.pose().scale(size / 16f, size / 16f);
        g.item(s, 0, 0);
        g.pose().popMatrix();
    }

   @Override public boolean isPauseScreen() { return false; }

   @Override public void onClose() { commit(); }

   @Override
   public void extractBackground(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      try {
         if (!NoBlur.bg(this, var1, var4)) {
            super.extractBackground(var1, var2, var3, var4);
         }
      } catch (Throwable throwable) {
      }

      var1.fill(0, 0, this.width, this.height, -13618639);
   }

   private float u(float v) { return v * b.uy(); }

   private int px(float v) { return Math.max(1, Math.round(v * b.uy())); }

   /** Bedrock's collapsible light bar (green with a white outline when hovered). */
    private void bar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean hov) {
        int o = Math.max(1, Math.round(u(0.66f))), e = px(1);
        g.fill(x0, y0, x1, y1, hov ? 0xFFFAFAFA : 0xFF121212);
        int ix0 = x0 + o, iy0 = y0 + o, ix1 = x1 - o, iy1 = y1 - o;
        g.fill(ix0, iy0, ix1, iy1, hov ? 0xFF208305 : 0xFFC6C6C6);
        g.fill(ix0, iy1 - e, ix1, iy1, hov ? 0xFF004E00 : 0xFF636363);
        g.fill(ix1 - e, iy0, ix1, iy1, hov ? 0xFF004B00 : 0xFF636363);
        g.fill(ix0, iy0, ix1 - e, iy0 + e, hov ? 0xFF19CC0E : 0xFFF8F8F8);
        g.fill(ix0, iy0, ix0 + e, iy1 - e, hov ? 0xFF19CC0E : 0xFFF8F8F8);
    }

   /** Light button inside the action bar ("Activate"). */
    private void lightButton(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, String label, boolean enabled, Runnable r) {
        boolean hov = enabled && b.over(x0, y0, x1, y1);
        int o = Math.max(1, Math.round(u(0.66f))), e = px(1);
        g.fill(x0, y0, x1, y1, hov ? 0xFFFAFAFA : 0xFF121212);
        int ix0 = x0 + o, iy0 = y0 + o, ix1 = x1 - o, iy1 = y1 - o;
        int face = !enabled ? 0xFF8B8B8D : hov ? 0xFF208305 : 0xFFC6C6C6;
        g.fill(ix0, iy0, ix1, iy1, face);
        g.fill(ix0, iy1 - e, ix1, iy1, !enabled ? 0xFF58585A : hov ? 0xFF004E00 : 0xFF6C6C6C);
        g.fill(ix0, iy0, ix1, iy0 + e, !enabled ? 0xFF9A9A9C : hov ? 0xFF19CC0E : 0xFFF7F7F7);
        g.fill(ix0, iy0, ix0 + e, iy1 - e, !enabled ? 0xFF9A9A9C : hov ? 0xFF19CC0E : 0xFFF7F7F7);
        ZText.fit(g, font, label, (x0 + x1) / 2f, (iy0 + iy1 - e) / 2f + 0.5f, x1 - x0 - u(8), u(0.85f), !enabled ? 0xFF5A5A5C : hov ? 0xFFFFFFFF : DARK_TXT, true, false);
        if (enabled && r != null) b.hit(x0, y0, x1, y1, r);
    }

   private void plusMinus(GuiGraphicsExtractor g, float cx, float cy, boolean minus, int col) {
        int w = px(10), t = px(2);
        int x = Math.round(cx - w / 2f), y = Math.round(cy - t / 2f);
        g.fill(x, y, x + w, y + t, col);
        if (!minus) { int vx = Math.round(cx - t / 2f), vy = Math.round(cy - w / 2f); g.fill(vx, vy, vx + t, vy + w, col); }
    }

   private int header(GuiGraphicsExtractor var1, int var2, int var3, int var4, String var5, Object var6, String var7, boolean var8, Runnable var9) {
      int i = this.px(19.5F);
      int j = var4 + i;
      boolean flag = this.b.over(var2, var4, var3, j) && this.b.my >= this.b.Y(23.0F);
      this.bar(var1, var2, var4, var3, j, flag);
      int k = flag ? -1 : -11842741;
      float f = var4 + (i - this.px(1.0F)) / 2.0F + 0.5F;
      TenFont.draw(var1, this.font, var5.toUpperCase(L.locale()), var2 + this.u(6.0F), f, this.u(0.84F), k, false, true);
      float f1 = var3 - this.u(12.5F);
      this.plusMinus(var1, f1, f, var8, k);
      float f2 = f1 - this.u(10.5F);
      if (var7 != null && !var7.isEmpty()) {
         float f3 = this.font.width(var7) * ZText.crisp(this.u(0.84F));
         TenFont.draw(var1, this.font, var7, f2 - f3, f, this.u(0.84F), k, false, true);
         f2 -= f3 + this.u(4.5F);
      }

      if (var6 != null) {
         this.item(var1, var6, f2 - this.u(9.2F), f - this.u(4.6F), this.u(9.2F));
      }

      this.b.hit(var2, var4, var3, j, var9);
      return j;
   }

   /** One pack: icon, name, description, size, "Read more"; picked = white outline + action bar under it. */
    private int packRow(GuiGraphicsExtractor g, int x0, int x1, int y, Object p, boolean active, int index, int count) {
        String pid = id(p);
        boolean open = more.contains(pid);
        String d = descr(p);
        String[] lines = d.split("\n");
        float descSc = u(0.75f), lh = u(12f);
        List<String> wrapped = new ArrayList<>();
        float tx = x0 + u(ICON + 4.6f), room = x1 - tx - u(4);
        for (String l : lines) wrapped.addAll(ZText.wrap(font, l, room - u(30), descSc));
        boolean canMore = wrapped.size() > 2;
        int errs = errors(p).size();
        int shown = open ? wrapped.size() : Math.min(errs > 0 ? 1 : 2, wrapped.size());
        int h = Math.max(px(46), Math.round(u(13.5f) + (shown + (errs > 0 ? 1 : 0)) * lh + u(14)));
        boolean isPicked = pid.equals(picked);
        boolean hov = b.over(x0, y, x1, y + h) && b.my >= b.Y(23);
        if (isPicked || hov) {
            int o = Math.max(1, Math.round(u(0.66f)));
            g.fill(x0, y, x1, y + h, isPicked ? 0xFFFFFFFF : 0xFF8B8B8D);
            g.fill(x0 + o, y + o, x1 - o, y + h - o, BG);
        }
        // icon
        int ix = x0 + px(1), iy = y + px(1), is = px(ICON);
        drawIcon(g, p, ix, iy, is);
        boolean iconHov = b.over(ix, iy, ix + is, iy + is) && b.my >= b.Y(23);
        if (iconHov) {
            // pencil corner: this picture can be changed
            int ps = Math.max(8, is / 3), o = Math.max(1, Math.round(u(0.66f)));
            g.fill(ix - o, iy - o, ix + is + o, iy, 0xFFFFFFFF); g.fill(ix - o, iy + is, ix + is + o, iy + is + o, 0xFFFFFFFF);
            g.fill(ix - o, iy, ix, iy + is, 0xFFFFFFFF); g.fill(ix + is, iy, ix + is + o, iy + is, 0xFFFFFFFF);
            g.fill(ix + is - ps, iy + is - ps, ix + is, iy + is, 0xE01E1E1E);
            ZPlay.drawIcon(g, ZPlay.IC_PENCIL, ZPlay.IC_PENCIL_P, ix + is - ps + 2, iy + is - ps + 2, ps - 4);
        }
        // texts
        String sz = size(pid);
        float szW = sz.isEmpty() ? 0 : font.width(sz) * ZText.crisp(descSc);
        float dot = !isVanilla(pid) && (active || ZPrefs.packRedDots) ? u(6) : 0;   // green: on; red: off
        if (!sz.isEmpty()) ZText.draw(g, font, sz, x1 - u(1.5f) - dot - szW, y + u(7.5f), descSc, 0xFFE6E6E6, false, false);
        if (dot > 0) { int r = px(4.5f), cx = Math.round(x1 - u(1.5f) - r), cyy = Math.round(y + u(7.2f) - r / 2f); g.fill(cx, cyy, cx + r, cyy + r, 0xFF1E1E1F); g.fill(cx + 1, cyy + 1, cx + r - 1, cyy + r - 1, active ? 0xFF3BD12E : 0xFFE0352B); }
        ZText.fit(g, font, title(p), tx, y + u(5.8f), x1 - tx - szW - dot - u(6), u(0.88f), 0xFFFFFFFF, false, false);
        float ly = y + u(17.5f);
        if (errs > 0) {
            // Bedrock: "ERRORES:1" in red under the name
            String el = L.t("Errors").toUpperCase(L.locale()) + ":";
            ZText.draw(g, font, el, tx + u(0.5f), ly, descSc, 0xFFE8231C, false, true);
            ZText.draw(g, font, String.valueOf(errs), tx + u(0.5f) + font.width(el) * ZText.crisp(descSc) + u(1), ly, descSc, 0xFFFFFFFF, false, true);
            ly += lh;
        }
        for (int i = 0; i < shown; i++) { ZText.draw(g, font, wrapped.get(i), tx + u(0.5f), ly, descSc, 0xFFE0E0E0, false, false); ly += lh; }
        // "Read more"
        if (canMore || open) {
            String lm = open ? L.t("Read less") : L.t("Read more");
            float ls = u(0.62f), lw = font.width(lm) * ZText.crisp(ls);
            float lx = x1 - u(4) - lw, lyy = y + h - u(7.5f);
            boolean lh2 = b.over(Math.round(lx), Math.round(lyy - u(4)), Math.round(lx + lw), Math.round(lyy + u(4)));
            ZText.draw(g, font, lm, lx, lyy, ls, lh2 ? 0xFFFFFFFF : 0xFFD0D0D0, false, false);
            g.fill(Math.round(lx), Math.round(lyy + u(3.2f)), Math.round(lx + lw), Math.round(lyy + u(3.2f)) + 1, lh2 ? 0xFFFFFFFF : 0xFFD0D0D0);
            b.hit(x0, y, x1, y + h, () -> picked = pid.equals(picked) ? null : pid);
            b.hit(Math.round(lx - u(3)), Math.round(lyy - u(5)), x1, Math.round(lyy + u(5)), () -> { if (!more.remove(pid)) more.add(pid); });
        } else b.hit(x0, y, x1, y + h, () -> picked = pid.equals(picked) ? null : pid);
        b.hit(ix, iy, ix + is, iy + is, () -> openInfo(pid));   // after the row: the icon opens the pack's information
        y += h;
        if (isPicked) y = actionBar(g, x0, x1, y + px(4), p, active, index, count) + px(4);
        else { g.fill(x0, y, x1 - px(5), y + px(1), LINE); y += px(1); }
        return y + px(4);
    }

   /** Bedrock's bar under the picked pack: [Activar] or [Desactivar], Ver en Modrinth, up / down, and (!) or (i). */
    private int actionBar(GuiGraphicsExtractor g, int x0, int x1, int y, Object p, boolean active, int index, int count) {
        String pid = id(p);
        int h = px(23), o = px(1);
        g.fill(x0, y, x1, y + h, LINE);
        g.fill(x0 + o, y + o, x1 - o, y + h - o, 0xFF424646);
        int bx0 = x0 + px(4.3f), by0 = y + px(3.3f), by1 = y + h - px(3.3f), cell = px(19);
        int right = x1 - px(3);
        // (!) errors or (i) information: always the last cell
        boolean err = !errors(p).isEmpty();
        right -= cell;
        infoButton(g, right, by0, right + cell, by1, err, () -> openInfo(pid));
        if (active) {
            boolean canUp = !fixed(p) && index > 0, canDown = !fixed(p) && index < count - 1;
            if (canDown) { g.fill(right - px(1), by0 + px(1), right, by1 - px(1), LINE); right -= cell + px(1); arrowButton(g, right, by0, right + cell, by1, false, true, () -> move(pid, -1)); }
            if (canUp) { g.fill(right - px(1), by0 + px(1), right, by1 - px(1), LINE); right -= cell + px(1); arrowButton(g, right, by0, right + cell, by1, true, true, () -> move(pid, 1)); }
        }
        Modrinth m = modrinth(pid);
        if (m != null && m.project != null) {
            int vw = px(70);
            right -= vw + px(3);
            lightButton(g, right, by0, right + vw, by1, L.t("View on Modrinth"), true, () -> openUrl("https://modrinth.com/project/" + m.project));
        }
        right -= px(3);
        if (!active) lightButton(g, bx0, by0, right, by1, L.t("Activate"), true, () -> activate(pid));
        else {
            boolean req = required(p);
            lightButton(g, bx0, by0, right, by1, req ? L.t("Required") : L.t("Deactivate"), !req, () -> deactivate(pid));
        }
        return y + h;
    }

   /** Bedrock's red (!) when the pack has errors, an (i) otherwise. */
    private void infoButton(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean error, Runnable r) {
        boolean hov = b.over(x0, y0, x1, y1);
        if (hov) g.fill(x0, y0, x1, y1, 0xFF5A5B5C);
        int w = px(9), h = px(14), cx = (x0 + x1) / 2, cy = (y0 + y1) / 2;
        if (error) {
            g.fill(cx - w / 2 - px(1), cy - h / 2 - px(1), cx + w / 2 + px(1), cy + h / 2 + px(1), 0xFF121212);
            g.fill(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, 0xFFE8231C);
            int t = px(2);
            g.fill(cx - t / 2, cy - h / 2 + px(2), cx - t / 2 + t, cy + h / 2 - px(5), 0xFF121212);
            g.fill(cx - t / 2, cy + h / 2 - px(3.5f), cx - t / 2 + t, cy + h / 2 - px(1.5f), 0xFF121212);
        } else {
            int s = px(13);
            g.fill(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2, 0xFFE6E6E6);
            g.fill(cx - s / 2 + px(1), cy - s / 2 + px(1), cx + s / 2 - px(1), cy + s / 2 - px(1), 0xFF2E6BE5);
            int t = px(2);
            g.fill(cx - t / 2, cy - px(4), cx - t / 2 + t, cy - px(2), 0xFFFFFFFF);
            g.fill(cx - t / 2, cy - px(1), cx - t / 2 + t, cy + px(4.5f), 0xFFFFFFFF);
        }
        b.hit(x0, y0, x1, y1, r);
    }

   private void arrowButton(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, boolean up, boolean enabled, Runnable r) {
        boolean hov = enabled && b.over(x0, y0, x1, y1);
        if (hov) g.fill(x0, y0, x1, y1, 0xFF5A5B5C);
        int col = !enabled ? 0xFF6A6E6E : 0xFFFFFFFF, s = px(1.4f), n = 5;
        float cx = (x0 + x1) / 2f, cy = (y0 + y1) / 2f;
        for (int i = 0; i < n; i++) {
            int w = (2 * i + 1) * s, yy = Math.round(up ? cy - n * s / 2f + i * s : cy + n * s / 2f - (i + 1) * s);
            g.fill(Math.round(cx - w / 2f), yy, Math.round(cx + w / 2f), yy + s, col);
        }
        if (enabled) b.hit(x0, y0, x1, y1, r);
    }

   private int paragraph(GuiGraphicsExtractor g, int x0, int x1, int y, String text) {
        float sc = u(0.75f), lh = u(13.3f);
        for (String line : ZText.wrap(font, text, x1 - x0, sc)) { ZText.draw(g, font, line, x0, y + lh / 2f, sc, 0xFFE6E6E6, false, false); y += Math.round(lh); }
        return y;
    }

   @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float pt) {
        b.begin(width, height, font, mouseX, mouseY);
        b.noBar = true;
        if (grass == null) grass = stack("GRASS_BLOCK");
        if (book == null) book = stack("BOOK");
        int top = b.Y(23);
        boolean bar = maxScroll > 0;
        int x0 = b.X(50), x1 = bar ? b.X(422.5f) : b.X(430);
        g.enableScissor(0, top, width, height);
        b.clipTop = top; b.clipBottom = height;
        int y0 = b.Y(29) - Math.round(scroll), y = y0;
        if (iconPage != null) { y = iconPage(g, x0, x1, y); }
        else {
        // ---- ACTIVO ----
        List<String> act = new ArrayList<>(sel);
        java.util.Collections.reverse(act);   // top first, like Bedrock
        List<Object> actPacks = new ArrayList<>();
        Object vanilla = null;
        for (String id : act) { Object p = pack(id); if (p == null || hidden(p)) continue; if (isVanilla(id)) vanilla = p; else actPacks.add(p); }
        Object firstErr = null;
        for (Object ap : actPacks) if (!errors(ap).isEmpty()) { firstErr = ap; break; }
        int hy = y;
        y = header(g, x0, firstErr != null ? x1 - px(25) : x1, y, L.t("Active"), grass, String.valueOf(actPacks.size() + (vanilla != null ? 1 : 0)), openActive, () -> openActive = !openActive);
        if (firstErr != null) {
            // Bedrock's red (!) next to ACTIVO when an active pack has errors
            int ex0 = x1 - px(23);
            boolean eh = b.over(ex0, hy, x1, y);
            bar(g, ex0, hy, x1, y, eh);
            String fid = id(firstErr);
            infoButton(g, ex0 + px(1), hy + px(1), x1 - px(1), y - px(2), true, () -> openInfo(fid));
        }
        if (openActive) {
            y += px(6.5f);
            for (int i = 0; i < actPacks.size(); i++) y = packRow(g, x0, x1, y, actPacks.get(i), true, i, actPacks.size());
            if (vanilla != null) {
                // the game's own pack at the bottom, like Bedrock's "Minecraft Texture Pack"
                int ix = x0 + px(1), is = px(ICON);
                drawIcon(g, vanilla, ix, y + px(1), is);
                float tx = x0 + u(ICON + 2.4f);
                ZText.fit(g, font, title(vanilla), tx, y + u(5.8f), x1 - tx, u(0.88f), 0xFFFFFFFF, false, false);
                String vd = descr(vanilla).split("\n")[0];
                ZText.fit(g, font, vd, tx + u(5), y + u(18.5f), x1 - tx - u(6), u(0.75f), 0xFFE6E6E6, false, false);
                y += px(ICON + 1) + px(5);
            }
            y = paragraph(g, x0, x1, y, L.t("Resource packs are applied bottom to top, which means any texture that is in two packs will be overridden by the higher one. These global packs are only for you: no one else will see the resources you set up here. Resource packs from servers will be applied on top of these global resources."));
            y += px(11);
        } else y += px(6.3f);

        // ---- MIS PACKS ----
        List<Object> mine = new ArrayList<>();
        for (Object p : available()) { String id = id(p); if (!sel.contains(id) && !hidden(p) && !isVanilla(id)) mine.add(p); }
        mine.sort((a, c) -> title(a).compareToIgnoreCase(title(c)));
        y = header(g, x0, x1, y, L.t("My Packs"), book, String.valueOf(mine.size()), openMine, () -> openMine = !openMine);
        if (openMine) {
            y += px(6.5f);
            if (mine.isEmpty()) y = paragraph(g, x0, x1, y, L.t("You don't have any more resource packs. Put .zip files in the resourcepacks folder or drag them onto this window."));
            for (Object p : mine) y = packRow(g, x0, x1, y, p, false, 0, 0);
            y += px(7);
        } else y += px(6.3f);

        // ---- OBTENER MÁS PACKS ----
        y = header(g, x0, x1, y, L.t("Get More Packs"), grass, "", openMore, () -> openMore = !openMore);
        if (openMore) {
            y += px(2);
            int bh = px(13);
            lightButton(g, x0, y, x1, y + bh, L.t("See More Packs on Modrinth"), true, this::openModrinth);
            y += bh + px(3);
            lightButton(g, x0, y, x1, y + bh, L.t("Open Resource Packs Folder"), true, this::openFolder);
            y += bh + px(3);
            lightButton(g, x0, y, x1, y + bh, L.t("Refresh List"), true, () -> { reload(); say(L.t("List updated")); });
            y += bh;
        }
        }
        y += px(8);

        float content = y - y0;
        maxScroll = Math.max(0, content - (height - b.Y(29)));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        b.clipTop = -1; b.clipBottom = Integer.MAX_VALUE;
        g.disableScissor();

        // scrollbar (Bedrock: dark 4u track, light thumb with black outline)
        if (maxScroll > 0) {
            int sx0 = b.X(425.5f), sx1 = b.X(430), ty0 = b.Y(25), ty1 = height - b.Y(2);
            g.fill(sx0, ty0, sx1, ty1, 0xFF2F2F2F);
            g.fill(sx0 + px(0.7f), ty0, sx1 - px(0.7f), ty1, 0xFF424242);
            int track = ty1 - ty0, th = Math.max(b.Y(16), Math.round(track * (height - b.Y(29)) / content));
            int ty = ty0 + Math.round((track - th) * scroll / maxScroll);
            g.fill(sx0, ty, sx1, ty + th, 0xFF121212);
            g.fill(sx0 + px(0.7f), ty + px(0.7f), sx1 - px(0.7f), ty + th - px(0.7f), 0xFFC6C6C6);
        }

        // top bar: "< Settings" on the left, the title over the content
        g.fill(0, 0, width, b.Y(20.5f), 0xFFC6C6C6);
        g.fill(0, b.Y(20.5f), width, b.Y(22.4f), 0xFF5A5A5C);
        g.fill(0, b.Y(22.4f), width, b.Y(23), 0xFF121212);
        String back = iconPage != null ? L.t("Global Resources") : parentName();
        float bs = u(0.94f), bw = u(18) + font.width(back) * ZText.crisp(bs) + u(6);
        boolean bh = b.over(0, 0, Math.round(bw), b.Y(20.5f));
        if (bh) g.fill(0, 0, Math.round(bw), b.Y(20.5f), 0xFFB1B2B5);
        int ch = px(1), cs = px(3.4f), ccx = b.X(8), ccy = b.Y(10.2f);
        for (int i = 0; i <= cs; i += ch) {
            g.fill(ccx + i, ccy - i - ch, ccx + i + ch, ccy - i + ch / 2, 0xFF3C3C3C);
            g.fill(ccx + i, ccy + i - ch / 2, ccx + i + ch, ccy + i + ch, 0xFF3C3C3C);
        }
        ZText.draw(g, font, back, u(17.5f), b.Y(10.2f), bs, 0xFF3C3C3C, false, false);
        b.hit(0, 0, Math.round(bw), b.Y(20.5f), () -> { if (iconPage != null) closePage(); else onClose(); });
        ZText.draw(g, font, iconPage != null ? L.t("Pack Icon") : L.t("Global Resources"), b.X(336), b.Y(10.2f), u(0.92f), 0xFF3C3C3C, true, false);

        if (changed()) ZText.draw(g, font, L.t("Changes will be applied when you leave"), width - u(8) - font.width(L.t("Changes will be applied when you leave")) * ZText.crisp(u(0.6f)), height - u(5), u(0.6f), 0xFFB0B0B0, false, false);
        if (infoId != null) infoDialog(g);
        if (toast != null && System.currentTimeMillis() < toastUntil) {
            float ts = u(0.75f), tw = font.width(toast) * ZText.crisp(ts);
            int tx0 = Math.round(width / 2f - tw / 2f - u(6)), tx1 = Math.round(width / 2f + tw / 2f + u(6)), ty1 = height - b.Y(12), ty0 = ty1 - b.Y(16);
            g.fill(tx0 - 1, ty0 - 1, tx1 + 1, ty1 + 1, 0xFF121212);
            g.fill(tx0, ty0, tx1, ty1, 0xF0313233);
            ZText.draw(g, font, toast, width / 2f, (ty0 + ty1) / 2f + 0.5f, ts, 0xFFFFFFFF, true, false);
        }
    }

   private void closePage() { iconPage = null; scroll = pageScroll; }

   private static List<java.io.File> screenshots() {
        java.io.File[] fs = new java.io.File("screenshots").listFiles((d, n) -> { String l = n.toLowerCase(java.util.Locale.ROOT); return l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg"); });
        if (fs == null) return List.of();
        List<java.io.File> l = new ArrayList<>(List.of(fs));
        l.sort((a, c) -> Long.compare(c.lastModified(), a.lastModified()));
        return l.size() > 30 ? l.subList(0, 30) : l;
    }

   private static ZFriends.Tex thumb(java.io.File f) {
        java.awt.image.BufferedImage img = shotReady.remove(f);
        if (img != null) try { shotTex.put(f, ZFriends.upload(img, "pack_shot_" + (texSeq++))); } catch (Throwable ignored) {}
        if (shotAsked.add(f)) {
            Thread t = new Thread(() -> {
                try { java.awt.image.BufferedImage i = javax.imageio.ImageIO.read(f); if (i != null) shotReady.put(f, ZShaderIcons.square(i, 96)); } catch (Throwable ignored) {}
            }, "Orevista pack shot");
            t.setDaemon(true);
            t.start();
        }
        return shotTex.get(f);
    }

   private int iconPage(GuiGraphicsExtractor var1, int var2, int var3, int var4) {
      String s = this.iconPage;
      Object object = this.pack(s);
      if (object == null) {
         this.iconPage = null;
         return var4;
      } else {
         int i = this.px(60.0F);
         var1.fill(var2, var4, var2 + i + 2, var4 + i + 2, -15592942);
         drawIcon(var1, object, var2 + 1, var4 + 1, i);
         float f = var2 + i + this.u(8.0F);
         ZText.fit(var1, this.font, title(object), f, var4 + this.u(7.0F), var3 - f, this.u(0.88F), -1, false, false);
         String s1 = sourceOf(s);
         String s2 = s1.isEmpty() ? L.t("This pack has no picture. Use one from your PC or from your screenshots.") : L.t("Picture: ") + s1;
         float f1 = var4 + this.u(20.0F);

         for (String s3 : ZText.wrap(this.font, s2, var3 - f, this.u(0.75F))) {
            ZText.draw(var1, this.font, s3, f, f1, this.u(0.75F), -2039584, false, false);
            f1 += this.u(12.0F);
         }

         var4 += i + this.px(8.0F);
         int l1 = this.px(16.0F);
         int i2 = this.px(4.0F);
         int j = (var3 - var2 - i2) / 2;
         this.lightButton(
            var1,
            var2,
            var4,
            var2 + j,
            var4 + l1,
            L.t("Choose an Image from Your PC"),
            true,
            () -> ZSkins.pickFile(L.t("Choose pack icon"), L.t("Images (*.png, *.jpg)|*.png;*.jpg;*.jpeg"), "png jpg jpeg", var2x -> {
               if (var2x != null) {
                  boolean flag2 = setCustom(s, var2x);
                  this.minecraft.execute(() -> this.say(flag2 ? L.t("Icon changed") : L.t("Couldn't read that image")));
               }
            })
         );
         boolean flag = custom(s).isFile();
         this.lightButton(var1, var2 + j + i2, var4, var3, var4 + l1, L.t("Remove Your Image"), flag, () -> {
            removeCustom(s);
            this.say(L.t("Image removed"));
         });
         var4 += l1 + this.px(10.0F);
         var4 = this.header(var1, var2, var3, var4, L.t("Use One of Your Screenshots"), null, "", true, () -> {});
         var4 += this.px(6.0F);
         List list = screenshots();
         if (list.isEmpty()) {
            return this.paragraph(var1, var2, var3, var4, L.t("You don't have any screenshots. Press F2 in game to take one."));
         } else {
            byte b0 = 6;
            int k = this.px(4.0F);
            int l = (var3 - var2 - k * (b0 - 1)) / b0;

            for (int i1 = 0; i1 < list.size(); i1++) {
               File file1 = (File)list.get(i1);
               int j1 = var2 + i1 % b0 * (l + k);
               int k1 = var4 + i1 / b0 * (l + k);
               boolean flag1 = this.b.over(j1, k1, j1 + l, k1 + l) && this.b.my >= this.b.Y(23.0F);
               var1.fill(j1 - 1, k1 - 1, j1 + l + 1, k1 + l + 1, flag1 ? -1 : -15592942);
               var1.fill(j1, k1, j1 + l, k1 + l, -14803425);
               ZFriends.Tex zfriends$tex = thumb(file1);
               if (zfriends$tex != null) {
                  ZPlay.drawTexture(var1, zfriends$tex.id(), j1, k1, l, l);
               }

               this.b.hit(j1, k1, j1 + l, k1 + l, () -> this.say(setCustom(s, file1) ? L.t("Icon changed") : L.t("Couldn't read that image")));
            }

            return var4 + (list.size() + b0 - 1) / b0 * (l + k);
         }
      }
   }

   /** "Settings" (or whatever screen we came from). */
    private String parentName() {
        if (parent instanceof ZSettings) return L.t("Settings");
        String t = parent == null ? "" : parent.getTitle().getString();
        return t == null || t.isBlank() || t.length() > 24 ? L.t("@previous|Back") : t;
    }

   // ---------------- input ----------------

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (infoId == null && maxScroll > 0 && e.x() >= b.X(424) && e.x() <= b.X(432) && e.y() > b.Y(23)) { dragging = true; drag(e.y()); return true; }
        b.click(e.x(), e.y());
        return true;
    }

   private void drag(double y) {
        int t0 = b.Y(25), t1 = height - b.Y(2);
        scroll = (float) Math.max(0, Math.min(1, (y - t0) / (t1 - t0))) * maxScroll;
    }

   @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (dragging) drag(e.y()); return true; }

   @Override public boolean mouseReleased(MouseButtonEvent e) { dragging = false; return true; }

   @Override public boolean mouseScrolled(double x, double y, double h, double v) { if (infoId != null) { infoScroll = Math.max(0, Math.min(infoMax, infoScroll - (float) v * b.Y(24))); return true; } scroll = Math.max(0, Math.min(maxScroll, scroll - (float) v * b.Y(24))); return true; }

   @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == ZKeys.ESC) { if (infoId != null) { if (confirmDelete) confirmDelete = false; else infoId = null; return true; } if (iconPage != null) { closePage(); return true; } if (picked != null) { picked = null; return true; } onClose(); return true; }
        return super.keyPressed(e);
    }

   record Modrinth(String project, String versionId, String version, String sha1) {
   }

   private static final class Pack0 {
      static ClassLoader loader() { try { return Class.forName("net.minecraft.client.Minecraft").getClassLoader(); } catch (Throwable t) { return null; } }
   }
}
