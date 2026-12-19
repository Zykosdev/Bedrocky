package dev.bedrockui.menu;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Delete" in the store: the file goes to the recycle bin (never deleted outright). A mod or pack the game
 * is using is locked on Windows, so it is sent there right after the game closes.
 */
final class ZTrash {
    private ZTrash() {}

    private static final Set<String> later = ConcurrentHashMap.newKeySet();
    private static boolean hooked;

    /** True when the file (or its turned-off copy) is waiting to go to the bin when the game closes. */
    static boolean pending(File f) {
        if (f == null) return false;
        String k = base(f.getAbsolutePath());
        for (String p : later) if (base(p).equals(k)) return true;
        return false;
    }
    private static String base(String p) { return p.replaceFirst("\\.disabled$", ""); }

    /** Mods deleted this session (their file may be gone already while Hotwire still lists them). */
    private static final Set<String> deletedIds = ConcurrentHashMap.newKeySet();
    static void deleted(String modId) { if (modId != null) deletedIds.add(modId); }
    static boolean isDeleted(String modId) { return modId != null && deletedIds.contains(modId); }

    /** Where deleted files wait for the recycle bin: out of mods/ (or the pack folder) at once, even while the game holds them. */
    private static File waitDir() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("orevista").resolve("papelera").toFile();
    }

    /** Takes f out of its folder right away and sends it to the recycle bin (now if Windows lets it go, else when the game
     *  closes or the next time it starts). Never deletes anything outright. Returns true once f is out of its folder. */
    static boolean trash(File f) {
        if (f == null || !f.exists()) return true;
        File box = new File(waitDir(), Long.toString(System.currentTimeMillis()));
        File moved = new File(box, f.getName());
        boolean out = false;
        try {
            box.mkdirs();
            java.nio.file.Files.move(f.toPath(), moved.toPath());   // a rename: works on Windows even for a mod the game is using
            out = true;
        } catch (Throwable t) { System.out.println("[Orevista/Trash] move " + f + ": " + t); }
        if (!out) {
            box.delete();   // the empty folder we just made
            later.add(f.getAbsolutePath());
            save();
            hook();
            retry(f);   // the game (or Hotwire) may let it go in a moment
            return false;
        }
        hook();
        Thread th = new Thread(() -> toBin(List.of(box), -1, true), "Orevista trash now");   // it may still be held: then at close / next start
        th.setDaemon(true);
        th.start();
        return true;
    }

    /** Keeps trying for a while to take a held file out of its folder (also its .disabled twin, if Hotwire renames it). */
    private static void retry(File f) {
        Thread th = new Thread(() -> {
            for (int i = 0; i < 40; i++) {
                try { Thread.sleep(1500); } catch (InterruptedException e) { return; }
                for (File c : new File[] { f, new File(base(f.getPath())), new File(base(f.getPath()) + ".disabled") }) {
                    if (!c.exists()) continue;
                    File box = new File(waitDir(), Long.toString(System.currentTimeMillis()));
                    try {
                        box.mkdirs();
                        java.nio.file.Files.move(c.toPath(), new File(box, c.getName()).toPath());
                        later.remove(f.getAbsolutePath());
                        save();
                        System.out.println("[Orevista/Trash] took out " + c.getName());
                        toBin(List.of(box), -1, true);
                        return;
                    } catch (Throwable t) { box.delete(); }
                }
                if (!f.exists() && !new File(base(f.getPath())).exists() && !new File(base(f.getPath()) + ".disabled").exists()) return;
            }
        }, "Orevista trash retry");
        th.setDaemon(true);
        th.start();
    }

    /** The list of files still waiting, kept on disk so a crash or a kill does not forget them. */
    private static File listFile() { return new File(waitDir().getParentFile(), "papelera.txt"); }
    private static synchronized void save() {
        try {
            listFile().getParentFile().mkdirs();
            java.nio.file.Files.write(listFile().toPath(), new ArrayList<>(later), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Throwable t) { System.out.println("[Orevista/Trash] save " + t); }
    }

    /** At start: whatever still waits in the papelera folder (nothing holds it now) goes to the recycle bin. */
    static void sweep() {
        doSavedRenames();   // renames the game held last time (public build)
        // files that were still held last time: the ones the game does not load now (.disabled, packs) leave right away
        try {
            if (listFile().exists()) for (String p : java.nio.file.Files.readAllLines(listFile().toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                if (p.isBlank()) continue;
                File f = new File(p), on = new File(base(p)), off = new File(base(p) + ".disabled");
                File c = off.exists() ? off : f.exists() ? f : on.exists() ? on : null;
                if (c == null) continue;
                File box = new File(waitDir(), Long.toString(System.nanoTime()));
                try { box.mkdirs(); java.nio.file.Files.move(c.toPath(), new File(box, c.getName()).toPath()); }
                catch (Throwable t) { box.delete(); later.add(c.getAbsolutePath()); hook(); }   // loaded again: when the game closes
            }
            save();
        } catch (Throwable t) { System.out.println("[Orevista/Trash] sweep " + t); }
        Thread th = new Thread(() -> {
            File[] boxes = waitDir().listFiles(File::isDirectory);
            if (boxes != null && boxes.length > 0) toBin(List.of(boxes), -1, true);
        }, "Orevista trash sweep");
        th.setDaemon(true);
        th.start();
    }

    /** Windows keeps files in use locked: a rename there fails. */
    private static boolean locked(File f) {
        File tmp = new File(f.getPath() + ".orevista-check");
        if (!f.renameTo(tmp)) return true;
        if (!tmp.renameTo(f)) { System.out.println("[Orevista/Trash] could not rename back " + tmp); return true; }
        return false;
    }

    private static final java.util.Map<String, String> renames = new ConcurrentHashMap<>();   // from -> to, done when the game closes

    /** Renames a file the game holds (a loaded mod jar on Windows) right after the game closes. Calling it again with the
     *  reverse rename cancels it. */
    static void renameAtExit(File from, File to) {
        String f = from.getAbsolutePath(), t = to.getAbsolutePath();
        if (t.equals(renames.get(f))) return;
        if (renames.containsKey(t) && renames.get(t).equals(f)) { renames.remove(t); return; }
        renames.put(f, t);
        hook();
    }

    /** The name the file will have once the game closes, or null. */
    static String renamedTo(File from) { return from == null ? null : renames.get(from.getAbsolutePath()); }

    private static synchronized void hook() {
        if (hooked) return;
        hooked = true;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            long pid = ProcessHandle.current().pid();
            boolean done = false;
            if (!renames.isEmpty() && windows())   // private build: after the game closes (ZNative)
                try { ZBuild.priv("ZNative", "renameAfterExit", new Class<?>[] { java.util.Map.class, Long.class }, renames, pid); done = true; }
                catch (Throwable t) { if (!ZBuild.PUBLIC) System.out.println("[Orevista/Trash] rename " + t); }
            if (!done) {   // public build (and other systems): rename now; what Windows still holds is done at the next start
                java.util.Map<String, String> left = new java.util.LinkedHashMap<>();
                for (var e : renames.entrySet()) if (!new File(e.getKey()).renameTo(new File(e.getValue()))) left.put(e.getKey(), e.getValue());
                saveRenames(left);
            }
            List<File> fs = new ArrayList<>();
            for (String p : later) { fs.add(new File(p)); fs.add(new File(p + ".disabled")); }
            try { File[] boxes = waitDir().listFiles(File::isDirectory); if (boxes != null) fs.addAll(List.of(boxes)); } catch (Throwable ignored) {}
            if (!fs.isEmpty()) toBin(fs, pid, false);
        }, "Orevista trash"));
    }

    private static boolean windows() { return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win"); }

    /** Renames still to do (the game held the files when it closed): kept on disk, done at the next start. */
    private static File renameFile() { return new File(waitDir().getParentFile(), "renombrar.txt"); }
    private static void saveRenames(java.util.Map<String, String> left) {
        try {
            if (left.isEmpty()) { java.nio.file.Files.deleteIfExists(renameFile().toPath()); return; }
            List<String> lines = new ArrayList<>();
            for (var e : left.entrySet()) lines.add(e.getKey() + "\t" + e.getValue());
            renameFile().getParentFile().mkdirs();
            java.nio.file.Files.write(renameFile().toPath(), lines, java.nio.charset.StandardCharsets.UTF_8);
        } catch (Throwable t) { System.out.println("[Orevista/Trash] renames " + t); }
    }
    private static void doSavedRenames() {
        try {
            if (!renameFile().exists()) return;
            java.util.Map<String, String> left = new java.util.LinkedHashMap<>();
            for (String l : java.nio.file.Files.readAllLines(renameFile().toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
                int t = l.indexOf('\t');
                if (t <= 0) continue;
                File from = new File(l.substring(0, t)), to = new File(l.substring(t + 1));
                if (from.exists() && !to.exists() && !from.renameTo(to)) left.put(from.getPath(), to.getPath());
            }
            saveRenames(left);
        } catch (Throwable t) { System.out.println("[Orevista/Trash] renames " + t); }
    }

    /** Moves the files to the recycle bin; with a pid, first waits for that process (the game) to end. */
    private static boolean toBin(List<File> files, long waitPid, boolean wait) {
        try {
            if (windows()) {   // private build: ZNative (PowerShell); the public build goes on below with Java's own
                try { return Boolean.TRUE.equals(ZBuild.priv("ZNative", "recycle", new Class<?>[] { List.class, Long.class, Boolean.class }, files, waitPid, wait)); }
                catch (Throwable t) { if (!ZBuild.PUBLIC) System.out.println("[Orevista/Trash] " + t); }
            }
            boolean all = true;
            for (File f : files) {
                if (!f.exists()) continue;
                boolean ok = false;
                try { ok = java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().moveToTrash(f); } catch (Throwable ignored) {}
                if (!ok && !windows()) try { ok = new ProcessBuilder("gio", "trash", f.getAbsolutePath()).start().waitFor() == 0; } catch (Throwable ignored) {}   // Linux
                // not possible (public build on Windows without the bin): it stays in config/orevista/papelera, never deleted
                all &= ok;
            }
            return all;
        } catch (Throwable t) { System.out.println("[Orevista/Trash] " + t); return false; }
    }
}
