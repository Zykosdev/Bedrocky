package dev.bedrockui.menu;

import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class ZEmotes {
   public static final String COMMON = "Common";
   public static final String UNCOMMON = "Uncommon";
   public static final String RARE = "Rare";
   public static final String EPIC = "Epic";
   private static final int HX = 1;
   private static final int HY = 2;
   private static final int HZ = 3;
   private static final int BX = 4;
   private static final int BY = 5;
   private static final int BZ = 6;
   private static final int RAX = 7;
   private static final int RAY = 8;
   private static final int RAZ = 9;
   private static final int LAX = 10;
   private static final int LAY = 11;
   private static final int LAZ = 12;
   private static final int RLX = 13;
   private static final int RLY = 14;
   private static final int RLZ = 15;
   private static final int LLX = 16;
   private static final int LLY = 17;
   private static final int LLZ = 18;
   private static final int DY = 19;
   public static final List<ZEmotes.Emote> ALL = new ArrayList<>();
   private static Identifier mannequin;
   private static final File SLOTS = new File("config", "orevista_emotes.txt");
   public static final String[] slots = new String[4];
   private static final Map<Integer, ZEmotes.Playing> playing;
   private static Object savedCamera;
   private static double lastX;
   private static double lastZ;
   private static final String[] FIELDS;
   private static final String[] CHILDREN;
   private static Field fx;
   private static Field fy;
   private static Field fz;
   private static Field fpy;
   private static final Map<Class<?>, Field[]> modelFields;
   private static final float RAD = (float) (Math.PI / 180.0);

   private ZEmotes() {}

   private static float[] k(float t, float... v) {
        float[] r = new float[20];
        r[0] = t;
        System.arraycopy(v, 0, r, 1, Math.min(19, v.length));
        return r;
    }

   /** Builds a keyframe from "part=value" pairs, everything else at rest. */
    private static float[] f(float t, Object... kv) {
        float[] r = new float[20];
        r[0] = t;
        for (int i = 0; i + 1 < kv.length; i += 2) r[(Integer) kv[i]] = ((Number) kv[i + 1]).floatValue();
        return r;
    }

   public static Emote byId(String id) { for (Emote e : ALL) if (e.id.equals(id)) return e; return null; }

   /** Pose of an emote at time t (seconds): 19 values (18 rotations in degrees + bounce). Smooth between keys. */
    public static float[] pose(Emote e, float t) {
        float[][] ks = e.keys;
        float[] out = new float[19];
        if (t <= ks[0][0]) { System.arraycopy(ks[0], 1, out, 0, 19); return out; }
        for (int i = 0; i + 1 < ks.length; i++) {
            float[] a = ks[i], b = ks[i + 1];
            if (t <= b[0]) {
                float u = (t - a[0]) / Math.max(1e-4f, b[0] - a[0]);
                u = u * u * (3 - 2 * u);
                for (int j = 0; j < 19; j++) out[j] = a[j + 1] + (b[j + 1] - a[j + 1]) * u;
                return out;
            }
        }
        System.arraycopy(ks[ks.length - 1], 1, out, 0, 19);
        return out;
    }

   /** A representative still pose for thumbnails. */
    public static float[] thumb(Emote e) { return pose(e, e.keys.length > 2 ? e.keys[1][0] : e.length / 2); }

   static Supplier<?> mannequinSkin() {
      if (mannequin == null) {
         try {
            BufferedImage bufferedimage = new BufferedImage(64, 64, 2);
            int i = -5658199;
            int j = -1184275;
            int k = -14277082;
            fill(bufferedimage, 0, 0, 32, 16, i);
            fill(bufferedimage, 8, 8, 8, 8, -4934476);
            fill(bufferedimage, 16, 16, 24, 16, j);
            fill(bufferedimage, 40, 16, 16, 16, i);
            fill(bufferedimage, 32, 48, 16, 16, i);
            fill(bufferedimage, 0, 16, 16, 16, i);
            fill(bufferedimage, 16, 48, 16, 16, i);
            fill(bufferedimage, 0, 20, 16, 4, k);
            fill(bufferedimage, 16, 52, 16, 4, k);
            fill(bufferedimage, 4, 16, 4, 4, k);
            fill(bufferedimage, 20, 48, 4, 4, k);
            fill(bufferedimage, 16, 28, 24, 4, k);
            mannequin = ZSkinArt.upload(bufferedimage, "emote_mannequin").id();
         } catch (Throwable throwable) {
            return null;
         }
      }

      Identifier identifier = mannequin;
      return () -> ZSkin.playerSkin(identifier, null, false);
   }

   private static void fill(java.awt.image.BufferedImage img, int x, int y, int w, int h, int c) {
        for (int i = x; i < x + w; i++) for (int j = y; j < y + h; j++) img.setRGB(i, j, c);
    }

   public static void setSlot(int i, String id) {
        for (int j = 0; j < 4; j++) if (id != null && id.equals(slots[j])) slots[j] = null;   // one emote per slot
        slots[i] = id;
        try { SLOTS.getParentFile().mkdirs(); Files.writeString(SLOTS.toPath(), String.join("\n", java.util.Arrays.stream(slots).map(s -> s == null ? "-" : s).toList())); } catch (Throwable ignored) {}
    }

   public static int slotOf(String id) { for (int i = 0; i < 4; i++) if (id.equals(slots[i])) return i; return -1; }

   /** Plays an emote on your own player (third person while it plays, like Bedrock you see yourself). */
    public static void playSelf(Emote e) {
        if (ZLock.ON) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || e == null) return;
        playing.put(mc.player.getId(), new Playing(e, System.nanoTime()));
        lastX = pos(mc.player, "getX"); lastZ = pos(mc.player, "getZ");
        try {
            Object opts = mc.getClass().getField("options").get(mc);
            Method get = opts.getClass().getMethod("getCameraType");
            Object cur = get.invoke(opts);
            if (savedCamera == null) savedCamera = cur;
            Class<?> ct = Class.forName("net.minecraft.client.CameraType");
            Object front = ct.getField("THIRD_PERSON_FRONT").get(null);
            opts.getClass().getMethod("setCameraType", ct).invoke(opts, front);
        } catch (Throwable ignored) {}
        ZEmoteNet.send(e.id);
    }

   /** Another player started an emote (from the server). */
    public static void playOn(int entityId, String id) {
        Emote e = ZPrefs.othersEmotes ? byId(id) : null;
        if (e == null) playing.remove(entityId); else playing.put(entityId, new Playing(e, System.nanoTime()));
    }

   public static void stopSelf() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && playing.remove(mc.player.getId()) != null) ZEmoteNet.send("");
        restoreCamera();
    }

   private static void restoreCamera() {
        if (savedCamera == null) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            Object opts = mc.getClass().getField("options").get(mc);
            opts.getClass().getMethod("setCameraType", Class.forName("net.minecraft.client.CameraType")).invoke(opts, savedCamera);
        } catch (Throwable ignored) {}
        savedCamera = null;
    }

   /** Client tick: end finished emotes; walking or jumping cancels yours (like Bedrock). */
    public static void tick(Minecraft mc) {
        if (mc.player == null) { playing.clear(); savedCamera = null; return; }
        long now = System.nanoTime();
        playing.entrySet().removeIf(en -> (now - en.getValue().start) / 1e9f > en.getValue().e.length);
        Playing mine = playing.get(mc.player.getId());
        if (mine == null) { restoreCamera(); return; }
        double dx = pos(mc.player, "getX") - lastX, dz = pos(mc.player, "getZ") - lastZ;
        if (dx * dx + dz * dz > 0.0025) stopSelf();
    }

   private static double pos(Object e, String m) { try { return (Double) e.getClass().getMethod(m).invoke(e); } catch (Throwable t) { return 0; } }

   /** Current pose for an entity, or null. */
    public static float[] poseFor(int entityId) {
        Playing p = playing.get(entityId);
        if (p == null) return null;
        return pose(p.e, (System.nanoTime() - p.start) / 1e9f);
    }

   private static void partFields(Object part) throws Exception {
        if (fx != null) return;
        Class<?> c = part.getClass();
        fx = c.getField("xRot"); fy = c.getField("yRot"); fz = c.getField("zRot"); fpy = c.getField("y");
    }

   private static void set(Object part, int i, float[] p, boolean absolute) throws Exception {
        if (part == null) return;
        partFields(part);
        fx.setFloat(part, p[i * 3] * RAD);
        fy.setFloat(part, p[i * 3 + 1] * RAD);
        fz.setFloat(part, p[i * 3 + 2] * RAD);
        if (absolute && p[18] != 0) fpy.setFloat(part, fpy.getFloat(part) + p[18]);
    }

   /** In-game: called at the end of PlayerModel.setupAnim. */
    public static void applyToModel(Object model, int entityId) {
        float[] p = poseFor(entityId);
        if (p == null) return;
        try {
            Field[] fs = modelFields.computeIfAbsent(model.getClass(), c -> {
                Field[] r = new Field[6];
                for (int i = 0; i < 6; i++) try { r[i] = c.getField(FIELDS[i]); } catch (Throwable ignored) {}
                return r;
            });
            for (int i = 0; i < 6; i++) if (fs[i] != null) set(fs[i].get(model), i, p, true);
        } catch (Throwable ignored) {}
    }

   /** Menu previews: poses both models of a PlayerSkinWidget (null pose = stand still). */
    public static void applyToWidget(Object widget, float[] p) {
        if (widget == null) return;
        float[] pose = p == null ? new float[19] : p;
        for (String fname : new String[] { "wideModel", "slimModel" }) try {
            Field f = widget.getClass().getDeclaredField(fname);
            f.setAccessible(true);
            Object model = f.get(widget);
            model.getClass().getMethod("resetPose").invoke(model);
            Object root = model.getClass().getMethod("root").invoke(model);
            Method child = root.getClass().getMethod("getChild", String.class);
            for (int i = 0; i < 6; i++) {
                Object part;
                try { part = child.invoke(root, CHILDREN[i]); } catch (Throwable t) { continue; }
                set(part, i, pose, true);
            }
        } catch (Throwable ignored) {}
    }

   static {
      ALL.add(
         new ZEmotes.Emote(
            "wave",
            "Wave",
            "Common",
            2.0F,
            new float[][]{
               f(0.0F),
               f(0.25F, 9, 150, 3, -5),
               f(0.5F, 9, 170, 3, -5),
               f(0.75F, 9, 135, 3, -5),
               f(1.0F, 9, 170, 3, -5),
               f(1.25F, 9, 135, 3, -5),
               f(1.5F, 9, 160, 3, -5),
               f(2.0F)
            }
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "follow",
            "Follow Me",
            "Common",
            2.2F,
            new float[][]{
               f(0.0F),
               f(0.3F, 7, -95, 8, -10, 2, 15, 5, 8),
               f(0.6F, 7, -150, 8, -10, 2, 15, 5, 8),
               f(0.9F, 7, -90, 8, -10, 2, 15, 5, 8),
               f(1.2F, 7, -150, 8, -10, 2, 15, 5, 8),
               f(1.5F, 7, -95, 8, -10, 2, 15, 5, 8),
               f(2.2F)
            }
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "point",
            "Over There!",
            "Common",
            1.9F,
            new float[][]{f(0.0F), f(0.3F, 7, -92, 8, -35, 2, -30, 5, -10), f(1.4F, 7, -95, 8, -35, 2, -32, 5, -10), f(1.9F)}
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "clap",
            "Simple Clap",
            "Common",
            2.0F,
            new float[][]{
               f(0.0F),
               f(0.2F, 7, -70, 8, -15, 10, -70, 11, 15),
               f(0.35F, 7, -72, 8, -32, 10, -72, 11, 32),
               f(0.55F, 7, -70, 8, -12, 10, -70, 11, 12),
               f(0.75F, 7, -72, 8, -32, 10, -72, 11, 32),
               f(0.95F, 7, -70, 8, -12, 10, -70, 11, 12),
               f(1.15F, 7, -72, 8, -32, 10, -72, 11, 32),
               f(1.35F, 7, -70, 8, -12, 10, -70, 11, 12),
               f(1.55F, 7, -72, 8, -32, 10, -72, 11, 32),
               f(2.0F)
            }
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "shrug",
            "Shrug",
            "Common",
            1.8F,
            new float[][]{
               f(0.0F), f(0.3F, 7, -35, 9, 35, 10, -35, 12, -35, 3, 12, 19, -0.6F), f(1.2F, 7, -35, 9, 38, 10, -35, 12, -38, 3, 12, 19, -0.6F), f(1.8F)
            }
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "dance",
            "Little Dance",
            "Uncommon",
            3.2F,
            new float[][]{
               f(0.0F),
               f(0.2F, 9, 120, 12, -20, 6, -6, 15, 8, 3, 8, 19, -1),
               f(0.4F, 9, 20, 12, -120, 6, 6, 18, -8, 3, -8, 19, 0),
               f(0.6F, 9, 120, 12, -20, 6, -6, 15, 8, 3, 8, 19, -1),
               f(0.8F, 9, 20, 12, -120, 6, 6, 18, -8, 3, -8, 19, 0),
               f(1.0F, 7, -160, 10, -160, 19, -1.5F),
               f(1.2F, 7, -100, 10, -100, 19, 0),
               f(1.4F, 7, -160, 10, -160, 19, -1.5F),
               f(1.6F, 9, 120, 12, -20, 6, -6, 15, 8, 3, 8, 19, -1),
               f(1.8F, 9, 20, 12, -120, 6, 6, 18, -8, 3, -8, 19, 0),
               f(2.0F, 9, 120, 12, -20, 6, -6, 15, 8, 3, 8, 19, -1),
               f(2.2F, 9, 20, 12, -120, 6, 6, 18, -8, 3, -8, 19, 0),
               f(2.5F, 9, 90, 12, -90, 19, -2),
               f(3.2F)
            }
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "bow",
            "Bow",
            "Uncommon",
            2.2F,
            new float[][]{f(0.0F), f(0.4F, 1, 45, 7, -55, 8, -40, 10, 20, 12, -10), f(1.4F, 1, 48, 7, -55, 8, -40, 10, 20, 12, -10), f(2.2F)}
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "think",
            "Thinking",
            "Rare",
            2.6F,
            new float[][]{
               f(0.0F),
               f(0.35F, 7, -125, 8, -28, 10, -45, 11, 42, 1, 8, 2, 12, 3, 6),
               f(1.3F, 7, -128, 8, -30, 10, -45, 11, 42, 1, 14, 2, 12, 3, -6),
               f(2.0F, 7, -125, 8, -28, 10, -45, 11, 42, 1, 8, 2, 12, 3, 6),
               f(2.6F)
            }
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "facepalm",
            "Facepalm",
            "Rare",
            2.2F,
            new float[][]{
               f(0.0F),
               f(0.35F, 7, -150, 8, -32, 1, 25),
               f(0.8F, 7, -152, 8, -32, 1, 28, 2, -8),
               f(1.2F, 7, -152, 8, -32, 1, 28, 2, 8),
               f(1.6F, 7, -150, 8, -32, 1, 25),
               f(2.2F)
            }
         )
      );
      ALL.add(
         new ZEmotes.Emote(
            "victory",
            "Victory",
            "Epic",
            2.4F,
            new float[][]{
               f(0.0F),
               f(0.25F, 9, 160, 12, -160, 19, -2.5F, 13, -20, 16, 15),
               f(0.45F, 9, 140, 12, -140, 19, 0),
               f(0.7F, 9, 165, 12, -165, 19, -2.5F, 13, 15, 16, -20),
               f(0.9F, 9, 140, 12, -140, 19, 0),
               f(1.15F, 9, 165, 12, -165, 19, -2.5F, 13, -20, 16, 15),
               f(1.4F, 9, 150, 12, -150, 1, -15, 19, 0),
               f(1.9F, 9, 150, 12, -150, 1, -15),
               f(2.4F)
            }
         )
      );
      String[] astring = new String[]{"wave", "follow", "point", "clap"};

      try {
         List list = Files.readAllLines(SLOTS.toPath());

         for (int i = 0; i < 4; i++) {
            slots[i] = i < list.size() && !((String)list.get(i)).isBlank() && !((String)list.get(i)).trim().equals("-") ? ((String)list.get(i)).trim() : null;
         }
      } catch (Throwable throwable) {
         System.arraycopy(astring, 0, slots, 0, 4);
      }

      playing = new ConcurrentHashMap<>();
      FIELDS = new String[]{"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg"};
      CHILDREN = new String[]{"head", "body", "right_arm", "left_arm", "right_leg", "left_leg"};
      modelFields = new ConcurrentHashMap<>();
   }

   public static final class Emote {
      public final String id;
      public final String es;
      public final String rarity;
      final float length;
      final float[][] keys;

      public String name() { return L.t(es); }

      Emote(String id, String name, String rarity, float length, float[][] keys) { this.id = id; this.es = name; this.rarity = rarity; this.length = length; this.keys = keys; }
   }

   private record Playing(ZEmotes.Emote e, long start) {
   }
}
