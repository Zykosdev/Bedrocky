package dev.bedrockui.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

final class ZSkin {
   private static Object capeModel;
   private static Method skinDraw;
   private static final Map<String, Object> capeModels = new ConcurrentHashMap<>();
   private static int atlasSeq;
   static final float LEAN = 25.0F;
   private static volatile boolean adopted;
   private static volatile Thread adopting;

   private ZSkin() {}

   static AbstractWidget create(Minecraft mc, int w, int h) {
        try {
            Object models = mc.getClass().getMethod("getEntityModels").invoke(mc);
            Object lookup = ownSkin(mc);
            if (lookup == null) return null;
            Class<?> c = Class.forName("net.minecraft.client.gui.components.PlayerSkinWidget");
            for (Constructor<?> k : c.getConstructors()) {
                Class<?>[] p = k.getParameterTypes();
                if (p.length == 4 && p[0] == int.class && p[1] == int.class && p[2].isInstance(models) && p[3].isInstance(lookup))
                    return (AbstractWidget) k.newInstance(w, h, models, lookup);
            }
        } catch (Throwable t) { System.out.println("[Orevista] skin preview unavailable: " + (t.getCause() != null ? t.getCause() : t)); }
        return null;
    }

   /** A rotating 3D preview for any skin supplier (Supplier of PlayerSkin, kept raw so this compiles without the game classes). */
    static AbstractWidget create(Minecraft mc, int w, int h, java.util.function.Supplier<?> skin) {
        try {
            Object models = mc.getClass().getMethod("getEntityModels").invoke(mc);
            Class<?> c = Class.forName("net.minecraft.client.gui.components.PlayerSkinWidget");
            for (Constructor<?> k : c.getConstructors()) {
                Class<?>[] p = k.getParameterTypes();
                if (p.length == 4 && p[0] == int.class && p[1] == int.class && p[2].isInstance(models)) return (AbstractWidget) k.newInstance(w, h, models, skin);
            }
        } catch (Throwable t) { System.out.println("[Orevista] skin preview unavailable: " + (t.getCause() != null ? t.getCause() : t)); }
        return null;
    }

   /** The cape as its own 3D model (the skin preview widget only draws the body). */
    private static Object capeModel(Minecraft mc) throws Exception {
        if (capeModel != null) return capeModel;
        Object models = mc.getClass().getMethod("getEntityModels").invoke(mc);
        Object layer = Class.forName("net.minecraft.client.model.geom.ModelLayers").getField("PLAYER_CAPE").get(null);
        Object part = null;
        for (Method m : models.getClass().getMethods()) if (m.getName().equals("bakeLayer") && m.getParameterCount() == 1) { part = m.invoke(models, layer); break; }
        Method rt = Class.forName("net.minecraft.client.renderer.rendertype.RenderTypes").getMethod("entityTranslucent", net.minecraft.resources.Identifier.class);
        java.util.function.Function<Object, Object> fn = id -> { try { return rt.invoke(null, id); } catch (Throwable t) { throw new RuntimeException(t); } };
        Class<?> simple = Class.forName("net.minecraft.client.model.Model$Simple");
        capeModel = simple.getConstructor(Class.forName("net.minecraft.client.model.geom.ModelPart"), java.util.function.Function.class).newInstance(part, fn);
        return capeModel;
    }

   /** Draws a cape on a skin preview, turned the same way (call after the widget). Only when you see the back. */
    static void drawCape(net.minecraft.client.gui.GuiGraphicsExtractor g, AbstractWidget w, net.minecraft.resources.Identifier cape) {
        if (w == null || cape == null) return;
        try {
            float rx = 0, ry = 0;
            for (Class<?> c = w.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                try {
                    java.lang.reflect.Field fx = c.getDeclaredField("rotationX"), fy = c.getDeclaredField("rotationY");
                    fx.setAccessible(true); fy.setAccessible(true);
                    rx = fx.getFloat(w); ry = fy.getFloat(w);
                    break;
                } catch (NoSuchFieldException ignored) {}
            }
            float a = ((ry % 360) + 360) % 360;
            if (a < 95 || a > 265) return;   // facing you: the cape is hidden behind the body
            Object model = capeModel(Minecraft.getInstance());
            if (skinDraw == null) for (Method m : g.getClass().getMethods()) if (m.getName().equals("skin") && m.getParameterCount() == 10) skinDraw = m;
            float scale = 0.97f * w.getHeight() / 2.125f;
            skinDraw.invoke(g, model, cape, scale, rx, ry, -1.0625f, w.getX(), w.getY(), w.getX() + w.getWidth(), w.getY() + w.getHeight());
        } catch (Throwable t) { }
    }

   /**
     * A preview of body + cape as ONE model (so the cape is right from every side): the skin and the cape share a
     * 128×64 texture (cape on the right half), and the cape hangs from the back like the real one.
     */
    static AbstractWidget createWithCape(Minecraft mc, int w, int h, java.awt.image.BufferedImage skin, java.awt.image.BufferedImage cape, boolean slim) {
        try {
            int f = Math.max(1, Math.min(8, cape.getWidth() / 64));
            java.awt.image.BufferedImage atlas = new java.awt.image.BufferedImage(128 * f, 64 * f, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g2 = atlas.createGraphics();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g2.drawImage(skin, 0, 0, 64 * f, 64 * f, null);
            int cw = cape.getWidth() == 22 ? 64 : cape.getWidth(), ch = cape.getWidth() == 22 ? 32 : cape.getHeight();
            g2.drawImage(cape, 64 * f, 0, 64 * f + 64 * f * cape.getWidth() / cw, 32 * f * cape.getHeight() / ch, 0, 0, cape.getWidth(), cape.getHeight(), null);
            g2.dispose();
            net.minecraft.resources.Identifier tex = ZFriends.upload(atlas, "cape_atlas_" + (atlasSeq++)).id();

            Object model = capeModels.computeIfAbsent(slim ? "slim" : "wide", k -> {
                try {
                    Class<?> defC = Class.forName("net.minecraft.client.model.geom.builders.CubeDeformation");
                    Object none = defC.getField("NONE").get(null);
                    Object mesh = Class.forName("net.minecraft.client.model.player.PlayerModel").getMethod("createMesh", defC, boolean.class).invoke(null, none, slim);
                    Object root = mesh.getClass().getMethod("getRoot").invoke(mesh);
                    Object body = root.getClass().getMethod("getChild", String.class).invoke(root, "body");
                    Class<?> cl = Class.forName("net.minecraft.client.model.geom.builders.CubeListBuilder");
                    Object cubes = cl.getMethod("create").invoke(null);
                    cubes = cl.getMethod("texOffs", int.class, int.class).invoke(cubes, 64, 0);
                    cubes = cl.getMethod("addBox", float.class, float.class, float.class, float.class, float.class, float.class, defC).invoke(cubes, -5f, 0f, -1f, 10f, 16f, 1f, none);
                    Class<?> poseC = Class.forName("net.minecraft.client.model.geom.PartPose");
                    Object pose = poseC.getMethod("offsetAndRotation", float.class, float.class, float.class, float.class, float.class, float.class).invoke(null, 0f, 0f, 2f, 0f, (float) Math.PI, 0f);
                    body.getClass().getMethod("addOrReplaceChild", String.class, cl, poseC).invoke(body, "cape", cubes, pose);
                    Class<?> meshC = Class.forName("net.minecraft.client.model.geom.builders.MeshDefinition");
                    Object layer = Class.forName("net.minecraft.client.model.geom.builders.LayerDefinition").getMethod("create", meshC, int.class, int.class).invoke(null, mesh, 128, 64);
                    Object part = layer.getClass().getMethod("bakeRoot").invoke(layer);
                    Method rt = Class.forName("net.minecraft.client.renderer.rendertype.RenderTypes").getMethod("entityTranslucent", net.minecraft.resources.Identifier.class);
                    java.util.function.Function<Object, Object> fn = id -> { try { return rt.invoke(null, id); } catch (Throwable t) { throw new RuntimeException(t); } };
                    return Class.forName("net.minecraft.client.model.Model$Simple").getConstructor(Class.forName("net.minecraft.client.model.geom.ModelPart"), java.util.function.Function.class).newInstance(part, fn);
                } catch (Throwable t) { System.out.println("[Orevista] cape model " + t); return null; }
            });
            if (model == null) return null;
            AbstractWidget wid = create(mc, w, h, () -> playerSkin(tex, null, slim));
            if (wid == null) return null;
            for (String fname : new String[] { "wideModel", "slimModel" }) {
                java.lang.reflect.Field fd = wid.getClass().getDeclaredField(fname);
                fd.setAccessible(true);
                fd.set(wid, model);
            }
            return wid;
        } catch (Throwable t) { System.out.println("[Orevista] cape preview " + t); return null; }
    }

   /** Capas page idle animation: the cape sways, the head turns to look back at it, arms breathe. */
    static void capeIdle(AbstractWidget w, float t) {
        if (w == null) return;
        for (String fname : new String[] { "wideModel", "slimModel" }) try {
            java.lang.reflect.Field fd = w.getClass().getDeclaredField(fname);
            fd.setAccessible(true);
            Object model = fd.get(w);
            model.getClass().getMethod("resetPose").invoke(model);
            Object root = model.getClass().getMethod("root").invoke(model);
            Method child = root.getClass().getMethod("getChild", String.class);
            float r = (float) Math.PI / 180f;
            Object head = child.invoke(root, "head"), body = child.invoke(root, "body");
            Object ra = child.invoke(root, "right_arm"), la = child.invoke(root, "left_arm");
            float look = (float) Math.sin(t * 0.7f);
            setRot(head, (-8 + 4 * (float) Math.sin(t * 0.9f)) * r, 38 * look * r, 0);
            setRot(ra, 0, 0, (3 + 2 * (float) Math.sin(t * 1.3f)) * r);
            setRot(la, 0, 0, -(3 + 2 * (float) Math.sin(t * 1.3f)) * r);
            try {
                Object cape = body.getClass().getMethod("getChild", String.class).invoke(body, "cape");
                java.lang.reflect.Field fx = cape.getClass().getField("xRot");
                fx.setFloat(cape, -(10 + 5 * (float) Math.sin(t * 1.6f)) * r);   // negative = the bottom swings away from the back
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
    }

   private static void setRot(Object part, float x, float y, float z) throws Exception {
        Class<?> c = part.getClass();
        c.getField("xRot").setFloat(part, x); c.getField("yRot").setFloat(part, y); c.getField("zRot").setFloat(part, z);
    }

   /** Only the head turns (yaw, pitch in degrees, relative to the body); the rest of the preview stays as it is. */
    static void headLook(AbstractWidget w, float yaw, float pitch) {
        if (w == null) return;
        float r = (float) Math.PI / 180f;
        for (String fname : new String[] { "wideModel", "slimModel" }) try {
            java.lang.reflect.Field fd = w.getClass().getDeclaredField(fname);
            fd.setAccessible(true);
            Object model = fd.get(w);
            Object root = model.getClass().getMethod("root").invoke(model);
            Object head = root.getClass().getMethod("getChild", String.class).invoke(root, "head");
            setRot(head, pitch * r, yaw * r, 0);
        } catch (Throwable ignored) {}
    }

   static float wrap(float d) { d %= 360f; if (d >= 180f) d -= 360f; if (d < -180f) d += 360f; return d; }

   static float rotationX(AbstractWidget w) { return rot(w, "rotationX"); }

   static float rotationY(AbstractWidget w) { return rot(w, "rotationY"); }

   private static float rot(AbstractWidget w, String name) {
        for (Class<?> c = w.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try { java.lang.reflect.Field f = c.getDeclaredField(name); f.setAccessible(true); return f.getFloat(w); }
            catch (Throwable ignored) {}
        }
        return 0f;
    }

   /** Turns a preview: x = look up/down, y = turn left/right (0 = facing you). */
    static void setRotation(AbstractWidget w, float rx, float ry) {
        for (Class<?> c = w.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field fx = c.getDeclaredField("rotationX"), fy = c.getDeclaredField("rotationY");
                fx.setAccessible(true); fy.setAccessible(true);
                fx.setFloat(w, rx); fy.setFloat(w, ry);
                return;
            } catch (Throwable ignored) {}
        }
    }

   /** Builds a PlayerSkin from our own texture ids (body, optional cape) and arm model. */
    static Object playerSkin(net.minecraft.resources.Identifier body, net.minecraft.resources.Identifier cape, boolean slim) {
        try {
            Class<?> dl = Class.forName("net.minecraft.core.ClientAsset$DownloadedTexture");
            Constructor<?> k = dl.getConstructor(net.minecraft.resources.Identifier.class, String.class);
            Object b = k.newInstance(body, "");
            Object c = cape == null ? null : k.newInstance(cape, "");
            Class<?> type = Class.forName("net.minecraft.world.entity.player.PlayerModelType");
            Object model = type.getField(slim ? "SLIM" : "WIDE").get(null);
            Class<?> tex = Class.forName("net.minecraft.core.ClientAsset$Texture");
            return Class.forName("net.minecraft.world.entity.player.PlayerSkin").getMethod("insecure", tex, tex, tex, type).invoke(null, b, c, c, model);
        } catch (Throwable t) { System.out.println("[Orevista] skin build " + t); return null; }
    }

   /**
     * Your own skin. Normally the game's own lookup; after you changed your skin in this session (until the game's
     * profile has caught up, see adoptNewSkin) the skin you just put on, keeping the game's cape.
     */
    static java.util.function.Supplier<?> ownSkin(Minecraft mc) {
        java.util.function.Supplier<?> base = gameLookup(mc);
        return () -> {
            Object s = base == null ? null : base.get();
            if (!ZSkins.changed || adopted) return s;
            net.minecraft.resources.Identifier body = ZSkins.currentTex;
            if (body == null) body = ZSkins.urlTexture(ZSkins.currentUrl);
            if (body == null) return s;
            Object cape = s == null ? null : call(s, "cape"), elytra = s == null ? null : call(s, "elytra");
            Object mine = playerSkinAssets(body, cape, elytra, ZSkins.currentVariant.equalsIgnoreCase("SLIM"));
            return mine != null ? mine : s;
        };
    }

   /** The game's own lookup for the logged-in profile. */
    private static java.util.function.Supplier<?> gameLookup(Minecraft mc) {
        try {
            Object skins = mc.getClass().getMethod("getSkinManager").invoke(mc);
            Object profile = mc.getClass().getMethod("getGameProfile").invoke(mc);
            for (Method m : skins.getClass().getMethods())
                if (m.getName().equals("createLookup") && m.getParameterCount() == 2) return (java.util.function.Supplier<?>) m.invoke(skins, profile, false);
        } catch (Throwable t) { System.out.println("[Orevista] own skin " + t); }
        return null;
    }

   private static Object call(Object o, String name) {
        try { return o.getClass().getMethod(name).invoke(o); } catch (Throwable t) { return null; }
    }

   /** PlayerSkin from our body texture plus the game's own cape / elytra assets (either may be null). */
    private static Object playerSkinAssets(net.minecraft.resources.Identifier body, Object cape, Object elytra, boolean slim) {
        try {
            Class<?> dl = Class.forName("net.minecraft.core.ClientAsset$DownloadedTexture");
            Object b = dl.getConstructor(net.minecraft.resources.Identifier.class, String.class).newInstance(body, "");
            Class<?> type = Class.forName("net.minecraft.world.entity.player.PlayerModelType");
            Object model = type.getField(slim ? "SLIM" : "WIDE").get(null);
            Class<?> tex = Class.forName("net.minecraft.core.ClientAsset$Texture");
            return Class.forName("net.minecraft.world.entity.player.PlayerSkin").getMethod("insecure", tex, tex, tex, type).invoke(null, b, cape, elytra, model);
        } catch (Throwable t) { System.out.println("[Orevista] skin build " + t); return null; }
    }

   static void adoptNewSkin(Minecraft var0, String var1) {
      adopted = false;
      Thread thread = adopting;
      if (thread != null) {
         thread.interrupt();
      }

      Thread thread1 = new Thread(() -> {
         try {
            for (int i = 0; i < 30; i++) {
               Thread.sleep(i == 0 ? 1500L : 5000L);

               Object object;
               try {
                  object = fetchProfile(var0);
               } catch (Throwable throwable) {
                  System.out.println("[Orevista] profile fetch " + throwable);
                  continue;
               }

               if (object != null) {
                  String s = skinUrl(call(object, "profile"));
                  if (s != null && var1 != null && !var1.isEmpty() && sameTexture(s, var1)) {
                     if (swapProfile(var0, object)) {
                        adopted = true;
                        var0.execute(() -> {
                           refreshOwn(var0);
                           rebuildOwnPreview(var0);
                        });
                        System.out.println("[Orevista] the game's profile has your new skin now");
                     } else {
                        System.out.println("[Orevista] could not hand the new skin to the game; it shows after a restart");
                     }

                     return;
                  }
               }
            }

            System.out.println("[Orevista] Mojang still had your old skin; it shows after a restart");
         } catch (InterruptedException interruptedexception) {
         } catch (Throwable throwable1) {
            System.out.println("[Orevista] skin adopt " + throwable1);
         }
      }, "Orevista skin");
      thread1.setDaemon(true);
      adopting = thread1;
      thread1.start();
   }

   /** Texture URLs may differ in http/https; compare the hash at the end. */
    private static boolean sameTexture(String a, String b) {
        return a.substring(a.lastIndexOf('/') + 1).equalsIgnoreCase(b.substring(b.lastIndexOf('/') + 1));
    }

   /** sessionService.fetchProfile(your uuid, true): a ProfileResult with fresh, signed textures. */
    private static Object fetchProfile(Minecraft mc) throws Exception {
        Object user = mc.getClass().getMethod("getUser").invoke(mc);
        java.util.UUID id = (java.util.UUID) user.getClass().getMethod("getProfileId").invoke(user);
        Object service = null;
        try { service = mc.getClass().getMethod("getMinecraftSessionService").invoke(mc); } catch (NoSuchMethodException ignored) {}
        if (service == null) {
            Object services = mc.getClass().getMethod("services").invoke(mc);
            service = services.getClass().getMethod("sessionService").invoke(services);
        }
        for (Method m : service.getClass().getMethods())
            if (m.getName().equals("fetchProfile") && m.getParameterCount() == 2 && m.getParameterTypes()[0] == java.util.UUID.class)
                return m.invoke(service, id, true);
        return null;
    }

   /** The skin URL inside a GameProfile's "textures" property (base64 JSON), or null. */
    private static String skinUrl(Object profile) {
        if (profile == null) return null;
        try {
            Object props = call(profile, "properties");
            if (props == null) props = call(profile, "getProperties");
            Object list = null;
            for (Method m : props.getClass().getMethods())
                if (m.getName().equals("get") && m.getParameterCount() == 1) { list = m.invoke(props, "textures"); break; }
            for (Object p : (Iterable<?>) list) {
                Object v = call(p, "value");
                if (v == null) v = call(p, "getValue");
                String json = new String(java.util.Base64.getDecoder().decode(String.valueOf(v)), java.nio.charset.StandardCharsets.UTF_8);
                com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                return o.getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString();
            }
        } catch (Throwable t) { System.out.println("[Orevista] skin url " + t); }
        return null;
    }

   /** Replaces the game's finished profile future (what getGameProfile() returns) with the fresh result. */
    private static boolean swapProfile(Minecraft mc, Object result) {
        for (Class<?> c = mc.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                if (f.getType() != java.util.concurrent.CompletableFuture.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    java.util.concurrent.CompletableFuture<?> cf = (java.util.concurrent.CompletableFuture<?>) f.get(mc);
                    if (cf == null || !cf.isDone()) continue;
                    Object old = cf.getNow(null);
                    if (old == null || !old.getClass().isInstance(result)) continue;
                    f.set(mc, java.util.concurrent.CompletableFuture.completedFuture(result));
                    return true;
                } catch (Throwable t) { System.out.println("[Orevista] profile swap " + f.getName() + ": " + t); }
            }
        }
        return false;
    }

   /** Rebuilds the open screen if it shows your player (title / pause), so its preview uses the new profile. */
    private static void rebuildOwnPreview(Minecraft mc) {
        try {
            Object s = mc.gui.screen();
            if (s instanceof ZTitle || s instanceof ZPause) {
                net.minecraft.client.gui.screens.Screen sc = (net.minecraft.client.gui.screens.Screen) s;
                net.minecraft.client.gui.screens.Screen.class.getMethod("init", int.class, int.class).invoke(sc, sc.width, sc.height);
            }
        } catch (Throwable t) { System.out.println("[Orevista] preview rebuild " + t); }
    }

   static void refreshOwn(Minecraft var0) {
      ZOwnSkin.refreshCaches(var0);
   }

   static final class Look {
      static final float MAX_YAW = 45.0F;
      static final float MAX_UP = 25.0F;
      static final float MAX_DOWN = 30.0F;
      private float yaw;
      private float pitch;
      private long last;
      private boolean ready;

      /** Head angles for the cursor at (mx, my) seen from the head at (hx, hy); screenH sets how far is "far". extraYaw adds a turn (lean / body), still kept inside the limit. */
        float[] follow(float hx, float hy, double mx, double my, float screenH, float extraYaw) {
            float d = Math.max(40f, screenH * 0.3f);
            float ty = (float) (Math.atan((hx - mx) / d) / (Math.PI / 2)) * MAX_YAW * 1.6f + extraYaw;
            float tp = (float) (Math.atan((hy - my) / d) / (Math.PI / 2)) * MAX_UP * 1.6f;
            ty = Math.max(-MAX_YAW, Math.min(MAX_YAW, ty));
            tp = Math.max(-MAX_UP, Math.min(MAX_DOWN, -tp));
            return step(ty, tp);
        }

      float[] step(float ty, float tp) {
            long now = System.nanoTime();
            if (!ready) { yaw = ty; pitch = tp; ready = true; last = now; return new float[] { yaw, pitch }; }
            float dt = Math.min(0.1f, (now - last) / 1e9f); last = now;
            // Bedrock (filmed at 60 fps): the head is where the cursor says within about a tenth of a second, just
            // without the jitter, so a short glide of ~40 ms
            float k = 1f - (float) Math.exp(-dt * 25f);
            yaw += (ty - yaw) * k; pitch += (tp - pitch) * k;
            return new float[] { yaw, pitch };
        }
   }
}
