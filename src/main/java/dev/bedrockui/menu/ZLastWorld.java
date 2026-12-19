package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/**
 * Bedrock shows the last world you played behind its menus and loading screen. The picture is taken (world only,
 * no HUD) when the pause menu opens, kept in config/orevista/last_world.png, and drawn here with a slow drift.
 */
final class ZLastWorld {
    private ZLastWorld() {}

    private static ZFriends.Tex tex;
    private static volatile BufferedImage pending;
    private static volatile boolean loading;
    private static long seenMtime = -1, checkedAt, sourceTime;
    private static int seq;

    private static Boolean lwp;

    /** Last World Panorama installed: its real 360° panorama is used on the menus instead of ours. */
    static boolean lwp() {
        if (lwp == null) { try { Class.forName("me.slovuka.MainHandler", false, ZLastWorld.class.getClassLoader()); lwp = true; } catch (Throwable t) { lwp = false; } }
        return lwp;
    }

    static Path file() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("orevista").resolve("last_world.png");
    }

    /** The picture, reloaded when the file changes (checked once a second, read on a worker thread). */
    static ZFriends.Tex get() {
        BufferedImage p = pending;
        if (p != null) {
            pending = null;
            try { tex = ZFriends.upload(p, "lastworld/" + (seq++)); } catch (Throwable t) { System.out.println("[Orevista/LastWorld] " + t); }
        }
        long now = System.currentTimeMillis();
        if (now - checkedAt > 2000 && !loading) {
            checkedAt = now;
            try {
                Path f = source();
                sourceTime = f == null ? 0 : Files.getLastModifiedTime(f).toMillis();
                long m = f == null ? -1 : Files.getLastModifiedTime(f).toMillis() ^ f.hashCode();
                if (m != seenMtime) {
                    seenMtime = m;
                    if (m < 0) tex = null;
                    else {
                        loading = true;
                        final Path f0 = f;
                        Thread th = new Thread(() -> {
                            try (var in = Files.newInputStream(f0)) { BufferedImage img = javax.imageio.ImageIO.read(in); if (img != null) pending = img; }
                            catch (Throwable t) { System.out.println("[Orevista/LastWorld] read " + t); }
                            finally { loading = false; }
                        }, "Orevista last world");
                        th.setDaemon(true);
                        th.start();
                    }
                }
            } catch (Throwable ignored) {}
        }
        return tex;
    }

    /** The newest picture of a world: the last one saved here, or a world's own picture in saves/ (the world played last),
     *  so it is right even for worlds played before this existed. */
    private static Path source() {
        Path best = null; long bestT = Long.MIN_VALUE;
        try {
            Path f = file();
            if (Files.exists(f)) { best = f; bestT = Files.getLastModifiedTime(f).toMillis(); }
            Path saves = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("saves");
            if (Files.isDirectory(saves)) try (var ds = Files.newDirectoryStream(saves)) {
                for (Path w : ds) {
                    Path lvl = w.resolve("level.dat");
                    if (!Files.exists(lvl)) continue;
                    long played = Files.getLastModifiedTime(lvl).toMillis();   // saved when you leave the world
                    if (played <= bestT) continue;
                    Path pic = Files.exists(w.resolve(WorldPreview.FILE)) ? w.resolve(WorldPreview.FILE) : Files.exists(w.resolve("icon.png")) ? w.resolve("icon.png") : null;
                    if (pic == null) continue;
                    best = pic; bestT = played;
                }
            }
        } catch (Throwable ignored) {}
        return best;
    }

    /** Draws the last world over the whole screen with a slow side-to-side drift. False if it is off or there is no picture yet. */
    static boolean draw(GuiGraphicsExtractor g, int W, int H) {
        if (!ZPrefs.lastWorldBg) return false;
        ZFriends.Tex t = get();
        if (t == null) return false;
        float s = 1.12f;
        double ph = (System.nanoTime() % 90_000_000_000L) / 90e9 * Math.PI * 2;   // one slow sweep every 90 s, like a panorama
        int w = Math.round(W * s), h = Math.round(H * s);
        // moved with a fractional offset (not whole GUI units, which jump several screen pixels at a time) so it glides
        float x = -(w - W) / 2f + (float) Math.sin(ph) * (w - W) / 2f, y = -(h - H) / 2f;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        ZPlay.drawCover(g, t.id(), 0, 0, w, h, t.w(), t.h());
        g.pose().popMatrix();
        return true;
    }

    private static Method blur; private static boolean blurLooked;

    /** Java's own blur of the menu background, when the game has one we can call (once per frame at most). */
    static void blur(Screen s, GuiGraphicsExtractor g) {
        try {
            if (!blurLooked) {
                blurLooked = true;
                for (Method m : Screen.class.getDeclaredMethods())
                    if (m.getName().toLowerCase(java.util.Locale.ROOT).contains("blur") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(g)) { m.setAccessible(true); blur = m; break; }
            }
            if (blur != null) blur.invoke(s, g);
        } catch (Throwable t) { blur = null; }
    }

    /** Called with the world picture just written for a singleplayer world, or straight from a server's screenshot. */
    static void store(Path from) {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Files.copy(from, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable t) { System.out.println("[Orevista/LastWorld] store " + t); }
    }

    // ---------- the 360° panorama: a real cube, shown by Minecraft's own panorama (written for Orevista) ----------
    //
    // When you leave a world, 6 pictures are taken around you (front, right, back, left, up, down) with a 90° view,
    // the middle square of each is kept, and they are loaded into the game's title panorama texture. Minecraft's own
    // panorama then turns them as a cube, so there are no seams and it looks up and down too.

    private static final String PANO_ID = "textures/gui/title/background/panorama";
    private static volatile boolean cubeWanted = true;      // apply on the next menu frame
    private static boolean cubeOn;                           // our cube is in the game's panorama right now
    private static long cubeFacesTime = -1;
    private static volatile boolean rebuilding;

    static Path panoDir() { return file().resolveSibling("pano"); }
    private static Path face(int i) { return panoDir().resolve("face_" + i + ".png"); }

    /** Our cube is showing as the game's panorama (the menus then draw the panorama instead of the flat picture). */
    static boolean cubeReady() { return cubeOn && ZPrefs.lastWorldBg && !lwp(); }

    /** Asks for the cube to be loaded again (opening the title screen: a resource reload puts the normal one back). */
    static void refresh() { cubeWanted = true; }

    /** Each menu frame: load the 6 faces into the game's panorama texture when they are new or were replaced. */
    static void tickCube() {
        if (!ZPrefs.lastWorldBg || lwp()) {
            if (cubeOn) {   // turned off while our cube was in: the game's own panorama back right away
                try { loadCube(true); System.out.println("[Orevista/LastWorld] normal panorama back"); } catch (Throwable e) { System.out.println("[Orevista/LastWorld] restore " + e); }
                cubeFacesTime = -1;
            }
            cubeOn = false; return;
        }
        try {
            long t = 0, t0 = Long.MAX_VALUE;
            for (int i = 0; i < 6; i++) { Path f = face(i); if (!Files.exists(f)) { cubeOn = false; return; } long m = Files.getLastModifiedTime(f).toMillis(); t = Math.max(t, m); t0 = Math.min(t0, m); }
            // faces from two different exits (the game closed while they were being written): never mix two worlds.
            // Rebuild them from the 6 shots if those belong together, else show the flat picture
            if (t - t0 > 20_000L) {
                if (cubeOn) cubeOn = false;
                if (!rebuilding) {
                    long s0 = Long.MAX_VALUE, s1 = 0; boolean all = true;
                    for (int i = 0; i < 6; i++) { Path pf = panoDir().resolve("shot_" + i + ".png"); if (!Files.exists(pf)) { all = false; break; } long m = Files.getLastModifiedTime(pf).toMillis(); s0 = Math.min(s0, m); s1 = Math.max(s1, m); }
                    if (all && s1 - s0 < 20_000L && s1 > t0) {
                        rebuilding = true;
                        final long start = s0;
                        Thread th = new Thread(() -> { try { buildFaces(panoDir(), start); } finally { rebuilding = false; } }, "Orevista panorama");
                        th.start();
                    }
                }
                return;
            }
            if (!cubeWanted && t == cubeFacesTime) return;
            if (t + 180_000L < sourceTime) { cubeOn = false; cubeWanted = false; return; }   // an older world's cube: use the picture
            cubeWanted = false; cubeFacesTime = t;
            cubeOn = loadCube();
            if (cubeOn) System.out.println("[Orevista/LastWorld] panorama cube loaded");
        } catch (Throwable e) { cubeOn = false; cubeWanted = false; System.out.println("[Orevista/LastWorld] cube " + e); }
    }

    /** Has the game's own cube-map texture read our 6 faces, through a tiny resource source that hands it our files. */
    private static boolean loadCube() throws Exception { return loadCube(false); }

    /** normal: give the game back its own panorama (read from its resources again), after the option is turned off. */
    private static boolean loadCube(boolean normal) throws Exception {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        Object tm = mc.getTextureManager();
        Object id = net.minecraft.resources.Identifier.withDefaultNamespace(PANO_ID);
        Object tex = null;
        for (Method m : tm.getClass().getMethods())
            if (m.getName().equals("getTexture") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(id)) { tex = m.invoke(tm, id); break; }
        Class<?> cube = Class.forName("net.minecraft.client.renderer.texture.CubeMapTexture");
        if (!cube.isInstance(tex)) return false;
        Class<?> rmc = Class.forName("net.minecraft.server.packs.resources.ResourceManager");
        Object rm = normal ? mc.getClass().getMethod("getResourceManager").invoke(mc) : java.lang.reflect.Proxy.newProxyInstance(rmc.getClassLoader(), new Class<?>[] { rmc }, (proxy, m, args) -> {
            Path f = args != null && args.length == 1 && args[0] != null ? faceFor(String.valueOf(args[0])) : null;
            Class<?> r = m.getReturnType();
            if (r == java.util.Optional.class) return java.util.Optional.ofNullable(f == null ? null : resource(f));
            if (r == java.io.InputStream.class) { if (f == null) throw new java.io.FileNotFoundException(String.valueOf(args[0])); return Files.newInputStream(f); }
            if (r.getName().endsWith(".Resource")) { if (f == null) throw new java.io.FileNotFoundException(String.valueOf(args[0])); return resource(f); }
            if (r == boolean.class) return false;
            if (r == int.class || r == long.class) return 0;
            if (java.util.List.class.isAssignableFrom(r)) return java.util.List.of();
            if (java.util.Set.class.isAssignableFrom(r)) return java.util.Set.of();
            if (java.util.Map.class.isAssignableFrom(r)) return java.util.Map.of();
            if (java.util.stream.Stream.class.isAssignableFrom(r)) return java.util.stream.Stream.empty();
            if (m.getName().equals("toString")) return "Orevista panorama";
            if (m.getName().equals("hashCode")) return System.identityHashCode(proxy);
            if (m.getName().equals("equals")) return proxy == args[0];
            return null;
        });
        Method load = null, doLoad = null;
        for (Class<?> k = tex.getClass(); k != null && (load == null || doLoad == null); k = k.getSuperclass())
            for (Method m : k.getDeclaredMethods()) {
                if (m.getParameterCount() != 1) continue;
                if (load == null && m.getName().equals("loadContents") && m.getParameterTypes()[0].isAssignableFrom(rmc)) load = m;
                if (doLoad == null && m.getName().equals("doLoad") && m.getParameterTypes()[0].getName().endsWith("NativeImage")) doLoad = m;
            }
        if (load == null || doLoad == null) { System.out.println("[Orevista/LastWorld] cube: no loadContents/doLoad"); return false; }
        load.setAccessible(true); doLoad.setAccessible(true);
        Object contents = load.invoke(tex, rm);
        Object img = contents.getClass().getMethod("image").invoke(contents);
        doLoad.invoke(tex, img);
        return true;
    }

    /** ".../panorama_3.png" -> our face 3. */
    private static Path faceFor(String id) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("panorama_(\\d)\\.png$").matcher(id);
        if (!m.find()) return null;
        Path f = face(Integer.parseInt(m.group(1)));
        return Files.exists(f) ? f : null;
    }

    /** A game "Resource" that reads one of our files. */
    private static Object resource(Path f) throws Exception {
        Class<?> res = Class.forName("net.minecraft.server.packs.resources.Resource");
        Class<?> io = Class.forName("net.minecraft.server.packs.resources.IoSupplier");
        Object streams = java.lang.reflect.Proxy.newProxyInstance(io.getClassLoader(), new Class<?>[] { io }, (p, m, a) -> {
            if (m.getName().equals("get")) return Files.newInputStream(f);
            if (m.getName().equals("hashCode")) return System.identityHashCode(p);
            if (m.getName().equals("equals")) return p == a[0];
            return null;
        });
        java.lang.reflect.Constructor<?> best = null;
        for (java.lang.reflect.Constructor<?> c : res.getConstructors()) if (best == null || c.getParameterCount() < best.getParameterCount()) best = c;
        if (best == null) throw new IllegalStateException("no Resource constructor");
        Object[] args = new Object[best.getParameterCount()];
        Class<?>[] pt = best.getParameterTypes();
        boolean usedStream = false;
        for (int i = 0; i < pt.length; i++) {
            if (pt[i] == io && !usedStream) { args[i] = streams; usedStream = true; }
            else if (pt[i] == io) {   // the metadata supplier: no metadata
                Object empty = Class.forName("net.minecraft.server.packs.resources.ResourceMetadata").getField("EMPTY").get(null);
                args[i] = java.lang.reflect.Proxy.newProxyInstance(io.getClassLoader(), new Class<?>[] { io }, (p, m, a) -> m.getName().equals("get") ? empty : null);
            }
            else args[i] = null;   // the pack it came from: none
        }
        return best.newInstance(args);
    }

    /** Takes the 6 pictures around you as you leave the world (no HUD, hand or view bobbing). */
    static void grabPanorama() {
        if (!ZPrefs.lastWorldBg || lwp()) return;   // Last World Panorama takes its own photos as you leave
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        Object pl = mc.player;
        if (pl == null) return;
        Object fov = null, oldFov = null, bob = null, oldBob = null, cam = null, oldView = null, optsRef = null;
        float yaw = 0, pitch = 0;
        try {
            Path dir = panoDir();
            Files.createDirectories(dir);
            yaw = (Float) pl.getClass().getMethod("getYRot").invoke(pl);
            pitch = (Float) pl.getClass().getMethod("getXRot").invoke(pl);
            Object opts = mc.getClass().getField("options").get(mc);
            optsRef = opts;
            try {   // the photos are taken from your eyes: in third person the camera sits behind you (in blocks, or seeing only sky)
                oldView = opts.getClass().getMethod("getCameraType").invoke(opts);
                Object first = Class.forName("net.minecraft.client.CameraType").getField("FIRST_PERSON").get(null);
                if (oldView != first) opts.getClass().getMethod("setCameraType", first.getClass()).invoke(opts, first); else oldView = null;
            } catch (Throwable t) { oldView = null; }
            try { fov = opts.getClass().getMethod("fov").invoke(opts); oldFov = fov.getClass().getMethod("get").invoke(fov); fov.getClass().getMethod("set", Object.class).invoke(fov, 90); } catch (Throwable t) { fov = null; }
            try { bob = opts.getClass().getMethod("bobView").invoke(opts); oldBob = bob.getClass().getMethod("get").invoke(bob); bob.getClass().getMethod("set", Object.class).invoke(bob, Boolean.FALSE); } catch (Throwable t) { bob = null; }
            try {   // the game's panoramic camera mode: exactly 90°, nothing that moves the view
                Object gr = null;
                for (java.lang.reflect.Field f : mc.getClass().getFields()) if (f.getType().getName().endsWith("GameRenderer")) { gr = f.get(mc); break; }
                if (gr != null) for (Method m : gr.getClass().getMethods())
                    if (m.getParameterCount() == 0 && m.getReturnType().getName().equals("net.minecraft.client.Camera")) { cam = m.invoke(gr); break; }
                if (cam != null) cam.getClass().getMethod("enablePanoramicMode").invoke(cam);
            } catch (Throwable t) { cam = null; }
            long start = System.currentTimeMillis();
            float[][] rot = { { 0, 0 }, { 90, 0 }, { 180, 0 }, { -90, 0 }, { 0, -90 }, { 0, 90 } };   // the game's face order
            // The renderer (Sodium above all) only builds the chunks it has been asked to show: look all around first and
            // give it time to build them, or the sides and back come out with missing chunks (cut, floating land)
            for (int pass = 0; pass < 3; pass++) {
                for (int i = 0; i < 6; i++) { look(pl, yaw + rot[i][0], rot[i][1]); WorldPreview.warm(mc); }
                Thread.sleep(250);
            }
            int ok = 0;
            for (int i = 0; i < 6; i++) {
                look(pl, yaw + rot[i][0], rot[i][1]);
                WorldPreview.warm(mc); WorldPreview.warm(mc);   // what finished meanwhile goes up before the picture
                if (WorldPreview.shoot(mc, dir.resolve("shot_" + i + ".png"), null)) ok++;
            }
            if (ok == 6) {
                // not a daemon: closing the game right after leaving the world still lets it finish the 6 faces
                Thread th = new Thread(() -> buildFaces(dir, start), "Orevista panorama");
                th.setDaemon(false);
                th.start();
            }
        } catch (Throwable t) { System.out.println("[Orevista/LastWorld] panorama " + (t.getCause() != null ? t.getCause() : t)); }
        finally {
            try { look(pl, yaw, pitch); } catch (Throwable ignored) {}
            if (cam != null) try { cam.getClass().getMethod("disablePanoramicMode").invoke(cam); } catch (Throwable ignored) {}
            if (fov != null) try { fov.getClass().getMethod("set", Object.class).invoke(fov, oldFov); } catch (Throwable ignored) {}
            if (bob != null) try { bob.getClass().getMethod("set", Object.class).invoke(bob, oldBob); } catch (Throwable ignored) {}
            if (oldView != null) try { optsRef.getClass().getMethod("setCameraType", oldView.getClass()).invoke(optsRef, oldView); } catch (Throwable ignored) {}   // your view as it was
        }
    }

    /** Turns the player's view (now and the previous tick, so nothing is blended in between). */
    private static void look(Object pl, float yaw, float pitch) throws Exception {
        pl.getClass().getMethod("setYRot", float.class).invoke(pl, yaw);
        pl.getClass().getMethod("setXRot", float.class).invoke(pl, pitch);
        for (Class<?> k = pl.getClass(); k != null; k = k.getSuperclass()) {
            for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                if (f.getType() != float.class) continue;
                if (f.getName().equals("yRotO")) { f.setAccessible(true); f.setFloat(pl, yaw); }
                if (f.getName().equals("xRotO")) { f.setAccessible(true); f.setFloat(pl, pitch); }
            }
        }
    }

    /** Waits for the 6 shots, keeps the middle square of each (exactly 90° each way) as a 512-pixel face. */
    private static void buildFaces(Path dir, long start) {
        try {
            for (int tries = 0; tries < 120; tries++) {   // up to 30 s
                boolean all = true;
                for (int i = 0; i < 6; i++) { Path pf = dir.resolve("shot_" + i + ".png"); if (!Files.exists(pf) || Files.getLastModifiedTime(pf).toMillis() < start - 1000) { all = false; break; } }
                if (all) break;
                Thread.sleep(250);
            }
            Thread.sleep(500);   // let the last file finish writing
            int N = 512;
            // read all 6 first (a shot still being written is retried); if one can't be read, no face is touched,
            // so the cube never ends up half from one world and half from another
            BufferedImage[] srcs = new BufferedImage[6];
            for (int i = 0; i < 6; i++) {
                for (int tries = 0; tries < 15 && srcs[i] == null; tries++) {
                    try { srcs[i] = javax.imageio.ImageIO.read(dir.resolve("shot_" + i + ".png").toFile()); } catch (Throwable ignored) {}
                    if (srcs[i] == null) Thread.sleep(200);
                }
                if (srcs[i] == null) { System.out.println("[Orevista/LastWorld] faces: shot " + i + " unreadable, cube kept as it was"); return; }
            }
            Path[] tmps = new Path[6];
            for (int i = 0; i < 6; i++) {
                BufferedImage src = srcs[i];
                int side = Math.min(src.getWidth(), src.getHeight()), cx = (src.getWidth() - side) / 2, cy = (src.getHeight() - side) / 2;
                BufferedImage s = new BufferedImage(N, N, BufferedImage.TYPE_INT_RGB);
                var g2 = s.createGraphics();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(src, 0, 0, N, N, cx, cy, cx + side, cy + side, null);
                g2.dispose();
                Path tmp = dir.resolve("face_" + i + ".tmp.png");
                javax.imageio.ImageIO.write(s, "png", tmp.toFile());
                tmps[i] = tmp;
            }
            for (int i = 0; i < 6; i++) {
                for (int tries = 0; ; tries++) {
                    try { Files.move(tmps[i], face(i), java.nio.file.StandardCopyOption.REPLACE_EXISTING); break; }
                    catch (Throwable e) { if (tries >= 10) throw e; Thread.sleep(100); }   // the game reading that face right now
                }
            }
            cubeWanted = true;
            System.out.println("[Orevista/LastWorld] panorama faces ready");
        } catch (Throwable t) { System.out.println("[Orevista/LastWorld] faces " + t); }
    }

    private static Method panorama;

    /** Minecraft's own turning panorama (now our cube), drawn for any screen; false if it cannot be drawn. */
    static boolean drawCube(net.minecraft.client.gui.screens.Screen s, GuiGraphicsExtractor g, float pt) {
        tickCube();
        if (!cubeReady() || s == null) return false;
        try {
            if (panorama == null) { panorama = Screen.class.getDeclaredMethod("extractPanorama", GuiGraphicsExtractor.class, float.class); panorama.setAccessible(true); }
            panorama.invoke(s, g, pt);
            return true;
        } catch (Throwable t) { return false; }
    }
}
