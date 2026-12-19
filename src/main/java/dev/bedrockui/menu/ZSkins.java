package dev.bedrockui.menu;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.lang.reflect.Method;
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
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

final class ZSkins {
   static final File DIR = new File("config/orevista/skins");
   static volatile List<ZSkins.Skin> library = List.of();
   static volatile List<ZSkins.Cape> capes = List.of();
   static volatile String currentUrl = "";
   static volatile String currentVariant = "CLASSIC";
   static volatile boolean loading;
   static volatile boolean busy;
   static volatile Identifier currentTex;
   static volatile boolean changed;
   static volatile ZSkins.Skin lastImported;
   static final Map<String, BufferedImage> images = new ConcurrentHashMap<>();
   private static final File ACTIVE = new File(DIR, "activo.txt");
   private static volatile BufferedImage currentImg;
   private static volatile String matchedUrl;
   private static volatile ZSkins.Skin matched;
   private static final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15L)).followRedirects(Redirect.NORMAL).build();
   private static final ExecutorService worker = Executors.newSingleThreadExecutor(var0 -> {
      Thread thread = new Thread(var0, "Orevista skins");
      thread.setDaemon(true);
      return thread;
   });
   private static final Map<String, Object> pending = new ConcurrentHashMap<>();
   private static int seq;
   public static volatile boolean capeChanged;
   public static volatile String capeUrl;

   private ZSkins() {}

   /** The downloaded picture behind a skin/cape URL (null until it has arrived). */
    static BufferedImage image(String url) {
        if (url == null || url.isEmpty()) return null;
        BufferedImage i = images.get(url);
        if (i == null) urlTexture(url);
        return i;
    }

   static BufferedImage skinImage(Skin s) {
        try { BufferedImage i = javax.imageio.ImageIO.read(s.file); return i == null ? null : legacyTo64(i); } catch (Throwable t) { return null; }
    }

   static BufferedImage currentImg() { String u = currentUrl; if (currentImg == null && u != null && !u.isEmpty()) urlTexture(u); return currentImg; }

   static BufferedImage to64(BufferedImage i) { return legacyTo64(i); }

   /** The library skin you are wearing right now (null if your account skin is not in the library). */
    static Skin activeSkin() {
        String url = currentUrl;
        if (url == null || url.isEmpty()) return null;
        if (url.equals(matchedUrl)) return matched != null && library.contains(matched) ? matched : null;
        Skin found = null;
        try {   // remembered when we uploaded it
            List<String> l = Files.readAllLines(ACTIVE.toPath());
            if (l.size() >= 2 && l.get(0).trim().equals(url)) for (Skin k : library) if (k.name.equals(l.get(1).trim())) found = k;
        } catch (Throwable ignored) {}
        if (found == null) {   // same pixels as a library skin
            BufferedImage cur = currentImg;
            if (cur == null) { urlTexture(url); return null; }
            for (Skin k : library) try {
                BufferedImage img = javax.imageio.ImageIO.read(k.file);
                if (img != null && samePixels(legacyTo64(img), cur)) { found = k; break; }
            } catch (Throwable ignored) {}
        }
        matched = found; matchedUrl = url;
        return found;
    }

   private static boolean samePixels(BufferedImage a, BufferedImage b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return false;
        for (int y = 0; y < a.getHeight(); y++) for (int x = 0; x < a.getWidth(); x++) {
            int p = a.getRGB(x, y), q = b.getRGB(x, y);
            if ((p >>> 24) == 0 && (q >>> 24) == 0) continue;
            if (p != q) return false;
        }
        return true;
    }

   // ---------------- library ----------------

    static void loadLibrary() {
        DIR.mkdirs();
        File[] fs = DIR.listFiles((d, n) -> n.toLowerCase().endsWith(".png"));
        List<Skin> l = new ArrayList<>();
        if (fs != null) {
            java.util.Arrays.sort(fs, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
            for (File f : fs) {
                String base = f.getName().substring(0, f.getName().length() - 4);
                boolean slim = false;
                try { slim = Files.readString(new File(DIR, base + ".txt").toPath()).trim().equalsIgnoreCase("slim"); } catch (Throwable ignored) {}
                for (Skin old : library) if (old.file.equals(f)) { old.slim = slim; l.add(old); f = null; break; }
                if (f != null) l.add(new Skin(base, f, slim));
            }
        }
        library = l;
    }

   static void setSlim(Skin s, boolean slim) {
        s.slim = slim;
        try { Files.writeString(new File(DIR, s.name + ".txt").toPath(), slim ? "slim" : "classic"); } catch (Throwable ignored) {}
    }

   /** Copies a picked PNG into the library; returns an error message or null. */
    static String importFile(File src) {
        try {
            BufferedImage img = javax.imageio.ImageIO.read(src);
            if (img == null) return L.t("That file isn't a PNG image.");
            if (img.getWidth() != 64 || (img.getHeight() != 64 && img.getHeight() != 32)) return L.t("The skin must be 64×64 or 64×32 pixels.");
            DIR.mkdirs();
            String base = src.getName().replaceAll("(?i)\\.png$", "").replaceAll("[^A-Za-z0-9_ -]", "_");
            if (base.isBlank()) base = "skin";
            File dst = new File(DIR, base + ".png");
            for (int i = 2; dst.exists(); i++) dst = new File(DIR, base + " " + i + ".png");
            Files.copy(src.toPath(), dst.toPath());
            dst.setLastModified(System.currentTimeMillis());   // Windows keeps the old date when copying: the new skin goes last
            boolean slim = guessSlim(img);
            String name = dst.getName().substring(0, dst.getName().length() - 4);
            Files.writeString(new File(DIR, name + ".txt").toPath(), slim ? "slim" : "classic");
            loadLibrary();
            lastImported = null;
            for (Skin k : library) if (k.file.equals(dst)) lastImported = k;
            return null;
        } catch (Throwable t) { return L.t("Couldn't import: ") + t.getMessage(); }
    }

   /** Slim skins leave the 4th column of the arm transparent. */
    private static boolean guessSlim(BufferedImage img) {
        if (img.getHeight() != 64) return false;
        int a = img.getRGB(54, 20) >>> 24, b = img.getRGB(55, 31) >>> 24;
        return a == 0 && b == 0;
    }

   static void delete(Skin s) {
        s.file.delete();
        new File(DIR, s.name + ".txt").delete();
        loadLibrary();
    }

   static void pickFile(Consumer<File> var0) {
      ZPngPicker.pickFile(L.t("Choose New Skin"), L.t("Minecraft Skin (*.png)|*.png"), "png", var0);
   }

   /** Any file: title, Windows filter ("Text|*.a;*.b"), extensions for macOS/Linux. */
    static void pickFile(String title, String winFilter, String exts, Consumer<File> done) {
        Thread t = new Thread(() -> {
            File f = null;
            if (exts.equals("png")) try { f = pickTinyfd(); } catch (Throwable ignored) {}
            if (f == null) try { f = pickNative(title, winFilter, exts); } catch (Throwable e) { System.out.println("[Orevista/Skins] picker " + e); }
            done.accept(f);
        }, "Orevista file picker");
        t.setDaemon(true);
        t.start();
    }

   private static File pickTinyfd() throws Exception { return pickTinyfd(L.t("Choose Skin (PNG 64x64)")); }

   /** Minecraft's own file dialog (LWJGL tinyfd), any file type. */
    private static File pickTinyfd(String title) throws Exception {
        Class<?> td = Class.forName("org.lwjgl.util.tinyfd.TinyFileDialogs");
        for (java.lang.reflect.Method m : td.getMethods())
            if (m.getName().equals("tinyfd_openFileDialog") && m.getParameterCount() == 5 && m.getParameterTypes()[0] == CharSequence.class) {
                Object r = m.invoke(null, title, System.getProperty("user.home") + File.separator, null, null, false);
                return r == null ? null : new File(r.toString());
            }
        return null;
    }

   /** The system's file picker: the private build's ZNative (PowerShell on Windows); the public build uses tinyfd. */
    private static File pickNative(String title, String winFilter, String exts) throws Exception {
        try { return (File) ZBuild.priv("ZNative", "pick", new Class<?>[] { String.class, String.class, String.class }, title, winFilter, exts); }
        catch (UnsupportedOperationException | ClassNotFoundException e) { return pickTinyfd(title); }
    }

   // ---------------- textures ----------------

    static Identifier texture(Skin s) {
        if (s.tex != null) return s.tex;
        try {
            BufferedImage img = javax.imageio.ImageIO.read(s.file);
            if (img == null) return null;
            s.tex = ZFriends.upload(legacyTo64(img), "skin_" + (seq++)).id();
        } catch (Throwable t) { System.out.println("[Orevista/Skins] texture " + t); }
        return s.tex;
    }

   /** Old 64×32 skins get the bottom half filled like the game does (mirrored arm and leg). */
    private static BufferedImage legacyTo64(BufferedImage img) {
        if (img.getHeight() == 64) return img;
        BufferedImage n = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = n.createGraphics();
        g.drawImage(img, 0, 0, null);
        g.drawImage(img.getSubimage(0, 16, 16, 16), 16, 48, null);
        g.drawImage(img.getSubimage(40, 16, 16, 16), 32, 48, null);
        g.dispose();
        return n;
    }

   /** Downloads a texture from a URL once and registers it (null until ready). */
    static Identifier urlTexture(String url) {
        if (url == null || url.isEmpty()) return null;
        Object o = pending.get(url);
        if (o instanceof Identifier id) return id;
        if (o instanceof BufferedImage img) {
            images.put(url, img);
            if (url.equals(currentUrl)) currentImg = legacyTo64(img);
            try { Identifier id = ZFriends.upload(img, "skin_url_" + (seq++)).id(); pending.put(url, id); return id; }
            catch (Throwable t) { pending.put(url, Boolean.FALSE); return null; }
        }
        if (o == null) {
            pending.put(url, Boolean.TRUE);
            worker.execute(() -> {
                try {
                    byte[] b = http.send(HttpRequest.newBuilder(URI.create(url.replace("http://", "https://"))).GET().build(), HttpResponse.BodyHandlers.ofByteArray()).body();
                    BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(b));
                    pending.put(url, img == null ? Boolean.FALSE : img);
                } catch (Throwable t) { pending.put(url, Boolean.FALSE); }
            });
        }
        return null;
    }

   // ---------------- Mojang profile API ----------------

    private static String token() {
        try {
            Minecraft mc = Minecraft.getInstance();
            Object user = mc.getClass().getMethod("getUser").invoke(mc);
            return String.valueOf(user.getClass().getMethod("getAccessToken").invoke(user));
        } catch (Throwable t) { return ""; }
    }

   private static HttpRequest.Builder api(String path) {
        return HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com" + path)).timeout(Duration.ofSeconds(25))
            .header("Authorization", "Bearer " + token()).header("Accept", "application/json");
    }

   /** Reads your Java skin and capes. */
    static void loadProfile() {
        if (loading) return;
        loading = true;
        worker.execute(() -> {
            try {
                HttpResponse<String> r = http.send(api("/minecraft/profile").GET().build(), HttpResponse.BodyHandlers.ofString());
                if (r.statusCode() / 100 == 2) parseProfile(r.body());
                else System.out.println("[Orevista/Skins] profile HTTP " + r.statusCode());
            } catch (Throwable t) { System.out.println("[Orevista/Skins] profile " + t); }
            loading = false;
        });
    }

   private static void parseProfile(String body) {
        JsonObject o = JsonParser.parseString(body).getAsJsonObject();
        if (o.has("skins")) for (JsonElement e : o.getAsJsonArray("skins")) {
            JsonObject s = e.getAsJsonObject();
            if (s.has("state") && s.get("state").getAsString().equals("ACTIVE")) {
                currentUrl = s.get("url").getAsString();
                currentVariant = s.has("variant") ? s.get("variant").getAsString() : "CLASSIC";
            }
        }
        List<Cape> l = new ArrayList<>();
        if (o.has("capes")) for (JsonElement e : o.getAsJsonArray("capes")) {
            JsonObject c = e.getAsJsonObject();
            Cape cp = new Cape();
            cp.id = c.get("id").getAsString();
            cp.alias = c.has("alias") ? c.get("alias").getAsString() : L.t("Cape");
            cp.url = c.has("url") ? c.get("url").getAsString() : "";
            cp.active = c.has("state") && c.get("state").getAsString().equals("ACTIVE");
            l.add(cp);
        }
        capes = l;
    }

   static void upload(ZSkins.Skin var0, Consumer<String> var1) {
      busy = true;
      worker.execute(
         () -> {
            String s = null;

            try {
               String s1 = "----orevista" + System.nanoTime();
               ByteArrayOutputStream bytearrayoutputstream = new ByteArrayOutputStream();
               String s2 = "--"
                  + s1
                  + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n"
                  + (var0.slim ? "slim" : "classic")
                  + "\r\n--"
                  + s1
                  + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n";
               bytearrayoutputstream.write(s2.getBytes(StandardCharsets.UTF_8));
               bytearrayoutputstream.write(Files.readAllBytes(var0.file.toPath()));
               bytearrayoutputstream.write(("\r\n--" + s1 + "--\r\n").getBytes(StandardCharsets.UTF_8));
               HttpRequest httprequest = api("/minecraft/profile/skins")
                  .header("Content-Type", "multipart/form-data; boundary=" + s1)
                  .POST(BodyPublishers.ofByteArray(bytearrayoutputstream.toByteArray()))
                  .build();
               HttpResponse httpresponse = http.send(httprequest, BodyHandlers.ofString());
               if (httpresponse.statusCode() / 100 == 2) {
                  parseProfile((String)httpresponse.body());
                  currentTex = var0.tex;
                  changed = true;

                  try {
                     Files.writeString(ACTIVE.toPath(), currentUrl + "\n" + var0.name);
                  } catch (Throwable throwable) {
                  }

                  matched = var0;
                  matchedUrl = currentUrl;
               } else {
                  s = httpresponse.statusCode() == 401
                     ? L.t("Your Minecraft session expired. Restart the game from the launcher.")
                     : L.t("Mojang replied ") + httpresponse.statusCode();
               }
            } catch (Throwable throwable1) {
               s = L.t("Couldn't change the skin: ") + throwable1.getMessage();
            }

            busy = false;
            String s3 = s;
            Minecraft.getInstance().execute(() -> {
               if (s3 == null) {
                  ZSkin.refreshOwn(Minecraft.getInstance());
                  ZSkin.adoptNewSkin(Minecraft.getInstance(), currentUrl);
               }

               var1.accept(s3);
            });
         }
      );
   }

   static void setCape(ZSkins.Cape var0, Consumer<String> var1) {
      busy = true;
      worker.execute(
         () -> {
            String s = null;

            try {
               HttpRequest httprequest = var0 == null
                  ? api("/minecraft/profile/capes/active").DELETE().build()
                  : api("/minecraft/profile/capes/active")
                     .header("Content-Type", "application/json")
                     .PUT(BodyPublishers.ofString("{\"capeId\":\"" + var0.id + "\"}"))
                     .build();
               HttpResponse httpresponse = http.send(httprequest, BodyHandlers.ofString());
               if (httpresponse.statusCode() / 100 == 2) {
                  parseProfile((String)httpresponse.body());
                  capeUrl = var0 == null ? null : var0.url;
                  capeChanged = true;
               } else {
                  s = L.t("Mojang replied ") + httpresponse.statusCode();
               }
            } catch (Throwable throwable) {
               s = L.t("Couldn't change the cape: ") + throwable.getMessage();
            }

            busy = false;
            String s1 = s;
            Minecraft.getInstance().execute(() -> {
               if (s1 == null) {
                  ZSkin.refreshOwn(Minecraft.getInstance());
               }

               var1.accept(s1);
            });
         }
      );
   }

   static Cape activeCape() { for (Cape c : capes) if (c.active) return c; return null; }

   static final class Cape {
      String id;
      String alias;
      String url;
      boolean active;
      volatile Identifier tex;
   }

   static final class Skin {
      final String name;
      final File file;
      volatile boolean slim;
      volatile Identifier tex;

      Skin(String name, File file, boolean slim) { this.name = name; this.file = file; this.slim = slim; }
   }
}
