package dev.bedrockui.menu;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;

/**
 * Bridge between Kangetsu Visuals and Actions & Beyond (switch "kangetsuBridge").
 *
 * A&B replaces the player model with its own GeckoLib model, so the layers Kangetsu adds to Minecraft's normal
 * player (CosmeticsLayer: hats, wings, auras...) and the cape Kangetsu gives the normal player never show.
 * Same method A&B itself uses for WaveyCapes and Essential (EssentialCosmetics):
 *  - while A&B gathers the frame data (addRenderData), Minecraft's own player renderer builds its normal render
 *    state for the player (so Kangetsu's mixins fill it in, cape included), and each of A&B's bones (head, body,
 *    arms, legs) is turned into the normal model's part position with A&B's own EssentialCosmetics.frame/toJava;
 *  - when A&B draws (our GeckoLib layer), the normal model gets those part positions (EssentialCosmetics.write)
 *    and Kangetsu's layers draw on it, in A&B's model space. The normal cape layer is added only when the cape
 *    comes from Kangetsu (A&B already draws the player's own cape).
 * Everything is reflection: nothing here is loaded unless both mods are installed (ZCompatPlugin).
 */
public final class ZKangetsuBridge {
    private ZKangetsuBridge() {}

    private static final String[][] PARTS = { { "head", "head" }, { "body", "body" }, { "rightarm", "rightArm" },
            { "leftarm", "leftArm" }, { "rightleg", "rightLeg" }, { "leftleg", "leftLeg" } };

    /** What one frame of one player needs to draw: the normal renderer's model, layers, state and part poses. */
    private record Data(Object model, Object root, Object[] parts, List<Object> layers, Object state, float[] poses, boolean[] has) {}

    private static final Map<Object, Data> FRAMES = new WeakHashMap<>();
    private static boolean failed, ready;
    private static int errors;
    private static long lastLog;
    private static int calls, drawn;

    /** Short report in the log every 20 s while players are drawn: helps tell which step stops. */
    private static void report(String what) {
        long now = System.currentTimeMillis();
        if (now - lastLog < 20000) return;
        lastLog = now;
        System.out.println("[Orevista/Kangetsu] " + what + " (frames " + calls + ", drawn " + drawn + ")");
    }
    private static Object ticket;
    private static Method getData, framePose, boneOf, frameOf, toJava, write, javaRenderer, getGeoModel, createState, getModel, submit, skinCape, playerSkin;
    private static Field fInvisible, fShowCape, layersField, skinField, fYRot, fXRot, fx, fy, fz, fxr, fyr, fzr;

    /** Called by the mixin at the end of A&B's PlayerRenderer constructor: adds our layer to it. */
    public static void attach(Object renderer) {
        try {
            ZPrefs.load();
            Object layer = new ZKangetsuLayer(cast(renderer));
            Method with = null;
            for (Class<?> c = renderer.getClass(); c != null && with == null; c = c.getSuperclass())
                for (Method m : c.getDeclaredMethods())
                    if (m.getName().equals("withRenderLayer") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(layer)) { with = m; break; }
            if (with == null) { System.out.println("[Orevista/Kangetsu] A&B renderer has no withRenderLayer"); return; }
            with.setAccessible(true);
            with.invoke(renderer, layer);
            System.out.println("[Orevista/Kangetsu] cosmetics layer added to Actions & Beyond's player");
        } catch (Throwable t) { System.out.println("[Orevista/Kangetsu] attach failed: " + t); }
    }

    @SuppressWarnings("unchecked")
    private static <T> T cast(Object o) { return (T) o; }

    private static void init() throws Exception {
        ClassLoader cl = ZKangetsuBridge.class.getClassLoader();
        Class<?> frame = Class.forName("com.ans.client.bedrock.FrameResult", false, cl);
        ticket = frame.getField("TICKET").get(null);
        framePose = frame.getMethod("pose");
        Class<?> ticketC = Class.forName("com.geckolib.constant.dataticket.DataTicket", false, cl);
        getData = Class.forName("com.geckolib.renderer.base.GeoRenderState", false, cl).getMethod("getGeckolibData", ticketC);
        Class<?> geoModel = Class.forName("com.geckolib.model.GeoModel", false, cl);
        Class<?> pr = Class.forName("com.ans.client.mob.player.PlayerRenderer", false, cl);
        boneOf = pr.getDeclaredMethod("bone", geoModel, frame, String.class);
        boneOf.setAccessible(true);
        getGeoModel = pr.getMethod("getGeoModel");
        Class<?> ec = Class.forName("com.ans.client.mob.player.EssentialCosmetics", false, cl);
        Class<?> geoBone = Class.forName("com.geckolib.cache.model.GeoBone", false, cl);
        Class<?> mobPose = Class.forName("com.ans.client.bedrock.MobPose", false, cl);
        Class<?> mat = Class.forName("org.joml.Matrix4f");
        Class<?> part = Class.forName("net.minecraft.client.model.geom.ModelPart");
        Class<?> acp = Class.forName("net.minecraft.client.player.AbstractClientPlayer");
        frameOf = ec.getDeclaredMethod("frame", geoBone, mobPose);
        toJava = ec.getDeclaredMethod("toJava", mat, float[].class, int.class);
        write = ec.getDeclaredMethod("write", part, float[].class, int.class);
        javaRenderer = ec.getDeclaredMethod("javaRenderer", acp);
        for (Method m : new Method[] { frameOf, toJava, write, javaRenderer }) m.setAccessible(true);
        Class<?> er = Class.forName("net.minecraft.client.renderer.entity.EntityRenderer");
        createState = er.getMethod("createRenderState", Class.forName("net.minecraft.world.entity.Entity"), float.class);
        Class<?> ler = Class.forName("net.minecraft.client.renderer.entity.LivingEntityRenderer");
        getModel = ler.getMethod("getModel");
        layersField = ler.getDeclaredField("layers");
        layersField.setAccessible(true);
        Class<?> layerC = Class.forName("net.minecraft.client.renderer.entity.layers.RenderLayer");
        Class<?> ers = Class.forName("net.minecraft.client.renderer.entity.state.EntityRenderState");
        submit = layerC.getMethod("submit", PoseStack.class, SubmitNodeCollector.class, int.class, ers, float.class, float.class);
        Class<?> living = Class.forName("net.minecraft.client.renderer.entity.state.LivingEntityRenderState");
        fInvisible = ers.getField("isInvisible");
        fShowCape = Class.forName("net.minecraft.client.renderer.entity.state.AvatarRenderState").getField("showCape");
        fYRot = living.getField("yRot");
        fXRot = living.getField("xRot");
        skinField = Class.forName("net.minecraft.client.renderer.entity.state.AvatarRenderState").getField("skin");
        Class<?> skin = Class.forName("net.minecraft.world.entity.player.PlayerSkin");
        skinCape = skin.getMethod("cape");
        playerSkin = acp.getMethod("getSkin");
        fx = part.getField("x"); fy = part.getField("y"); fz = part.getField("z");
        fxr = part.getField("xRot"); fyr = part.getField("yRot"); fzr = part.getField("zRot");
        ready = true;
    }

    /** Called by the mixin in A&B's addRenderData (player version), right before its WaveyCapes step. */
    public static void extract(Object aRenderer, Object player, Object aState, float partialTick) {
        if (failed || !ZPrefs.kangetsuBridge || player == null || aState == null) return;
        try {
            if (!ready) init();
            calls++;
            FRAMES.remove(aState);
            Object frame = getData.invoke(aState, ticket);
            if (frame == null) { report("no A&B frame yet"); return; }
            Object renderer = javaRenderer.invoke(null, player);
            if (renderer == null) { report("no normal player renderer"); return; }
            Object model = getModel.invoke(renderer);
            if (model == null) return;

            // the layers to draw: Kangetsu's own, plus the normal cape when only Kangetsu gives one
            Object vState = createState.invoke(renderer, player, partialTick);
            // the normal state can come back hidden (another mod hides the normal player when A&B draws it):
            // it takes A&B's own visibility, which is what is really on screen
            boolean vHidden = fInvisible.getBoolean(vState);
            fInvisible.setBoolean(vState, fInvisible.getBoolean(aState));
            Object vSkin = skinField.get(vState);
            Object ownSkin = playerSkin.invoke(player);
            boolean kangetsuCape = vSkin != null && skinCape.invoke(vSkin) != null && (ownSkin == null || skinCape.invoke(ownSkin) == null);
            List<Object> layers = new ArrayList<>();
            for (Object l : (List<?>) layersField.get(renderer)) {
                String n = l.getClass().getName();
                if (n.startsWith("dev.kangetsu.")) layers.add(l);
                else if (kangetsuCape && n.toLowerCase(java.util.Locale.ROOT).contains("cape")) {
                    // WaveyCapes takes the cape picture from the player's own skin, not from the render state where
                    // Kangetsu puts its cape: for Kangetsu's cape use the normal cape layer WaveyCapes keeps aside
                    // without WaveyCapes, A&B draws Kangetsu's cape on its own cape bone (see cape()), so nothing here
                    if (n.startsWith("dev.tr7zw.waveycapes.")) { Object cape = vanillaCape(); if (cape != null) layers.add(cape); }
                }
            }
            StringBuilder names = new StringBuilder();
            for (Object l : (List<?>) layersField.get(renderer)) names.append(l.getClass().getSimpleName()).append(' ');
            report("layers to draw " + layers.size() + ", cape from Kangetsu " + kangetsuCape + ", normal state hidden " + vHidden + ", A&B hidden " + fInvisible.getBoolean(aState) + ", showCape " + fShowCape.getBoolean(vState) + ", normal layers: " + names);
            if (layers.isEmpty()) return;

            // A&B's bones -> positions of the normal model's parts
            Object geo = getGeoModel.invoke(aRenderer);
            Object pose = framePose.invoke(frame);
            float[] poses = new float[PARTS.length * 9];
            boolean[] has = new boolean[PARTS.length];
            Object[] parts = new Object[PARTS.length];
            for (int i = 0; i < PARTS.length; i++) {
                Field pf = field(model.getClass(), PARTS[i][1]);
                parts[i] = pf == null ? null : pf.get(model);
                Object bone = boneOf.invoke(null, geo, frame, PARTS[i][0]);
                if (bone == null || parts[i] == null) continue;
                toJava.invoke(null, frameOf.invoke(null, bone, pose), poses, i * 9);
                has[i] = true;
            }
            Object root = model.getClass().getMethod("root").invoke(model);
            FRAMES.put(aState, new Data(model, root, parts, layers, vState, poses, has));
        } catch (Throwable t) { error(t); }
    }

    private static Object vanillaCapeLayer;
    private static boolean vanillaCapeLooked;

    /** The normal Minecraft cape layer that WaveyCapes keeps (WaveyCapesBase.getCapeLayer), or null. */
    private static Object vanillaCape() {
        if (vanillaCapeLayer != null || vanillaCapeLooked) return vanillaCapeLayer;
        try {
            Class<?> base = Class.forName("dev.tr7zw.waveycapes.WaveyCapesBase", true, ZKangetsuBridge.class.getClassLoader());
            Object inst = base.getMethod("getINSTANCE").invoke(null);
            vanillaCapeLayer = inst == null ? null : base.getMethod("getCapeLayer").invoke(inst);
        } catch (Throwable t) { System.out.println("[Orevista/Kangetsu] no WaveyCapes cape layer: " + t); }
        if (vanillaCapeLayer != null) vanillaCapeLooked = true;
        return vanillaCapeLayer;
    }

    private static Field field(Class<?> c, String name) {
        for (; c != null; c = c.getSuperclass())
            try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) {}
        return null;
    }

    /** Our GeckoLib layer on A&B's player: draws Kangetsu's layers on the normal model posed like A&B's. */
    static void submit(ZKangetsuLayer layer, com.geckolib.renderer.base.RenderPassInfo<?> info, SubmitNodeCollector collector) {
        if (failed || !ZPrefs.kangetsuBridge || !ready) return;
        try {
            Data d = FRAMES.get(info.renderState());
            if (d == null) return;
            drawn++;
            PoseStack ps = info.poseStack();
            PoseStack.Pose modelPose = info.getModelRenderMatrixPose();
            if (ps == null || modelPose == null) return;
            for (Field f : new Field[] { fx, fy, fz, fxr, fyr, fzr }) f.setFloat(d.root(), 0f);
            for (int i = 0; i < PARTS.length; i++) if (d.has()[i]) write.invoke(null, d.parts()[i], d.poses(), i * 9);
            ps.pushPose();
            try {
                ps.last().set(modelPose);
                ps.translate(0f, 1.501f, 0f);
                ps.scale(-1f, -1f, 1f);
                float yRot = fYRot.getFloat(d.state()), xRot = fXRot.getFloat(d.state());
                for (Object l : d.layers()) {
                    ps.pushPose();
                    try { submit.invoke(l, ps, collector, info.packedLight(), d.state(), yRot, xRot); }
                    catch (Throwable t) { error(t); }
                    finally { ps.popPose(); }
                }
            } finally { ps.popPose(); }
        } catch (Throwable t) { error(t); }
    }

    private static void error(Throwable t) {
        Throwable c = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
        if (!ready) { failed = true; System.out.println("[Orevista/Kangetsu] bridge disabled: " + c); return; }
        if (errors++ < 5) { System.out.println("[Orevista/Kangetsu] error: " + c); c.printStackTrace(); }
        if (errors > 200) { failed = true; System.out.println("[Orevista/Kangetsu] too many errors, bridge off until restart"); }
    }

    // ---------- capes ----------
    private static boolean capeFailed, capeReady;
    private static Field cosField, stateSkin, stateShowCape;
    private static Method cfgGet, looksOf, forLooks, skinBody, skinElytra, skinModel, skinSecure;
    private static java.lang.reflect.Constructor<?> skinCtor;

    /** Called at the start of A&B's addCape (only used when WaveyCapes is not installed): A&B's own cape gets Kangetsu's cape. */
    public static void cape(Object player, Object state) {
        if (capeFailed || !ZPrefs.kangetsuBridge || player == null || state == null) return;
        try {
            if (!capeReady) {
                ClassLoader cl = ZKangetsuBridge.class.getClassLoader();
                Class<?> cfg = Class.forName("dev.kangetsu.kme.config.KangetsuConfig", true, cl);
                cfgGet = cfg.getMethod("get");
                cosField = cfg.getField("cosmetics");
                Class<?> cos = cosField.getType();
                looksOf = Class.forName("dev.kangetsu.kme.net.KNet", true, cl).getMethod("looksOf", java.util.UUID.class);
                forLooks = Class.forName("dev.kangetsu.kme.cosmetics.Capes", true, cl).getMethod("forLooks", cos, boolean.class);
                Class<?> skin = Class.forName("net.minecraft.world.entity.player.PlayerSkin");
                skinBody = skin.getMethod("body"); skinElytra = skin.getMethod("elytra");
                skinModel = skin.getMethod("model"); skinSecure = skin.getMethod("secure");
                for (java.lang.reflect.Constructor<?> k : skin.getConstructors()) if (k.getParameterCount() == 5) skinCtor = k;
                stateSkin = state.getClass().getField("skin");
                stateShowCape = state.getClass().getField("showCape");
                if (skinCtor == null) throw new IllegalStateException("PlayerSkin constructor");
                capeReady = true;
            }
            Object mc = net.minecraft.client.Minecraft.getInstance();
            Object me = mc.getClass().getField("player").get(mc);
            boolean mine = player == me;
            Object looks = mine ? cosField.get(cfgGet.invoke(null))
                    : looksOf.invoke(null, (java.util.UUID) player.getClass().getMethod("getUUID").invoke(player));
            if (looks == null) return;
            Object tex = forLooks.invoke(null, looks, mine);
            if (tex == null) return;
            Object old = stateSkin.get(state);
            if (old == null) return;
            Object elytra = skinElytra.invoke(old);
            stateSkin.set(state, skinCtor.newInstance(skinBody.invoke(old), tex, elytra != null ? elytra : tex, skinModel.invoke(old), skinSecure.invoke(old)));
            stateShowCape.setBoolean(state, true);
        } catch (Throwable t) {
            capeFailed = true;
            Throwable c = t instanceof java.lang.reflect.InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            System.out.println("[Orevista/Kangetsu] cape bridge disabled: " + c);
        }
    }
}
