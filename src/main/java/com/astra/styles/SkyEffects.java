package com.astra.styles;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.multiplayer.ClientLevel;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class SkyEffects {
    public static final String[][] EFFECTS = new String[][]{{"shooting", "Shooting Stars"}, {"shower", "Meteor Shower"}, {"aurora", "Aurora"}, {"milky", "Milky Way"}, {"twinkle", "Twinkle"}, {"comet", "Comet"}, {"constellations", "Constellations"}, {"blood", "Blood Moon"}, {"fireworks", "Fireworks"}, {"sleigh", "Santa's Sleigh"}, {"snow", "Snow Glitter"}, {"planet", "Ringed Planet"}, {"nebula", "Nebula"}, {"lanterns", "Sky Lanterns"}, {"halo", "Moon Halo"}};
    private static long previewUntil;
    private static int timeBefore;
    private static final List<Streak> STREAKS;
    private static final Random RANDOM;
    private static long nextShooting;
    private static long nextShowerMeteor;
    private static long showerStart;
    private static final long SHOWER_EVERY = 180000L;
    private static final long SHOWER_LENGTH = 30000L;
    private static final float RADIANT_AZ = 65.0f;
    private static final float RADIANT_EL = 58.0f;
    static final long STILL = Long.MAX_VALUE;
    private static final Mesh MILKY;
    private static final Mesh TWINKLE;
    private static final Mesh PICTURE;
    private static final Mesh COMET;
    private static final Mesh AURORA;
    private static final Mesh LIVE;
    private static final Mesh BLOOD;
    private static final Vector3f LOOK;
    private static final Vector3f STAR_LOOK;
    private static float wide;
    private static final float[] SINES;
    private static long stormStart;
    private static long nextStorm;
    private static long lastAuroraMs;
    private static float rayPhase;
    private static float[] milky;
    private static float[] twinkles;
    private static float[][] filaments;
    private static float[][] dust;
    private static final float[][][] PICTURES;
    private static final int[][][] LINES;
    private static final float[][] PLACES;

    private SkyEffects() {
    }

    public static boolean on(String key) {
        return switch (key) {
            case "shooting" -> SkyConfig.skyShooting;
            case "shower" -> SkyConfig.skyShower;
            case "aurora" -> SkyConfig.skyAurora;
            case "milky" -> SkyConfig.skyMilky;
            case "twinkle" -> SkyConfig.skyTwinkle;
            case "comet" -> SkyConfig.skyComet;
            case "constellations" -> SkyConfig.skyConstellations;
            case "blood" -> SkyConfig.skyBlood;
            case "fireworks" -> SkyConfig.skyFireworks;
            case "sleigh" -> SkyConfig.skySleigh;
            case "snow" -> SkyConfig.skySnow;
            case "planet" -> SkyConfig.skyPlanet;
            case "nebula" -> SkyConfig.skyNebula;
            case "lanterns" -> SkyConfig.skyLanterns;
            case "halo" -> SkyConfig.skyHalo;
            default -> false;
        };
    }

    public static void toggle(String key) {
        switch (key) {
            case "shooting": {
                SkyConfig.skyShooting = !SkyConfig.skyShooting;
                break;
            }
            case "shower": {
                SkyConfig.skyShower = !SkyConfig.skyShower;
                break;
            }
            case "aurora": {
                SkyConfig.skyAurora = !SkyConfig.skyAurora;
                break;
            }
            case "milky": {
                SkyConfig.skyMilky = !SkyConfig.skyMilky;
                break;
            }
            case "twinkle": {
                SkyConfig.skyTwinkle = !SkyConfig.skyTwinkle;
                break;
            }
            case "comet": {
                SkyConfig.skyComet = !SkyConfig.skyComet;
                break;
            }
            case "constellations": {
                SkyConfig.skyConstellations = !SkyConfig.skyConstellations;
                break;
            }
            case "blood": {
                SkyConfig.skyBlood = !SkyConfig.skyBlood;
                break;
            }
            case "fireworks": {
                SkyConfig.skyFireworks = !SkyConfig.skyFireworks;
                break;
            }
            case "sleigh": {
                SkyConfig.skySleigh = !SkyConfig.skySleigh;
                break;
            }
            case "snow": {
                SkyConfig.skySnow = !SkyConfig.skySnow;
                break;
            }
            case "planet": {
                SkyConfig.skyPlanet = !SkyConfig.skyPlanet;
                break;
            }
            case "nebula": {
                SkyConfig.skyNebula = !SkyConfig.skyNebula;
                break;
            }
            case "lanterns": {
                SkyConfig.skyLanterns = !SkyConfig.skyLanterns;
                break;
            }
            case "halo": {
                SkyConfig.skyHalo = !SkyConfig.skyHalo;
                break;
            }
            default: {
                return;
            }
        }
        SkyConfig.save();
    }

    public static int count() {
        int n = 0;
        for (String[] e : EFFECTS) {
            if (!SkyEffects.on(e[0])) continue;
            ++n;
        }
        return n;
    }

    public static void preview() {
        boolean classics;
        previewUntil = System.currentTimeMillis() + 12000L;
        if (timeBefore == Integer.MIN_VALUE) {
            timeBefore = SkyConfig.timeOverride;
        }
        SkyConfig.timeOverride = 18000;
        boolean bl = classics = SkyEffects.count() == 0;
        if (classics || SkyConfig.skyShooting) {
            for (int i = 0; i < 3; ++i) {
                SkyEffects.spawnShooting(0.25f * (float)i);
            }
        }
        showerStart = System.currentTimeMillis();
        stormStart = System.currentTimeMillis() - 2500L;
        nextStorm = System.currentTimeMillis() + 60000L;
        SkyExtras.preview();
    }

    public static long previewLength() {
        return 12500L;
    }

    private static void spawnShooting(float delay) {
        float az = RANDOM.nextFloat() * 360.0f;
        float el = 25.0f + RANDOM.nextFloat() * 45.0f;
        double dir = RANDOM.nextDouble() * Math.PI * 2.0;
        float speed = 28.0f + RANDOM.nextFloat() * 22.0f;
        STREAKS.add(new Streak(System.currentTimeMillis() + (long)(delay * 1000.0f), az, el, (float)Math.cos(dir) * speed, -Math.abs((float)Math.sin(dir)) * speed * 0.8f - 6.0f, 0.7f + RANDOM.nextFloat() * 0.5f, 1.0f, 0xFFFFFF, 12574975));
    }

    private static void spawnShowerMeteor() {
        double ang = RANDOM.nextDouble() * Math.PI * 2.0;
        float off = 6.0f + RANDOM.nextFloat() * 22.0f;
        float daz = (float)Math.cos(ang);
        float del = (float)Math.sin(ang);
        float speed = 35.0f + RANDOM.nextFloat() * 30.0f;
        boolean warm = RANDOM.nextFloat() < 0.6f;
        STREAKS.add(new Streak(System.currentTimeMillis(), 65.0f + daz * off, 58.0f + del * off, daz * speed, del * speed, 0.5f + RANDOM.nextFloat() * 0.5f, 0.8f, 0xFFFFFF, warm ? 16761466 : 10149119));
    }

    private static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (!com.astra.Effects.skyFx && now > previewUntil) {
            STREAKS.clear();
            return;
        }
        if (timeBefore != Integer.MIN_VALUE && now > previewUntil) {
            if (SkyConfig.timeOverride == 18000) {
                SkyConfig.timeOverride = timeBefore;
            }
            timeBefore = Integer.MIN_VALUE;
        }
        STREAKS.removeIf(s -> (float)(now - s.born()) > (s.life() + 0.5f) * 1000.0f);
        if (mc.level == null || SkyEffects.night(mc.level, 1.0f) < 0.25f) {
            return;
        }
        boolean preview = now < previewUntil && SkyEffects.count() == 0;
        SkyExtras.tick(mc, now, SkyEffects.skyAngle(mc.level) * 360.0f);
        if ((SkyConfig.skyShooting || preview) && now > nextShooting) {
            if (nextShooting != 0L) {
                SkyEffects.spawnShooting(0.0f);
            }
            nextShooting = now + (long)(now < previewUntil ? 900 : 6000 + RANDOM.nextInt(12000));
        }
        if (SkyConfig.skyShower || preview) {
            if (showerStart == 0L || now - showerStart > 180000L) {
                showerStart = now;
            }
            if (now - showerStart < 30000L && now > nextShowerMeteor && STREAKS.size() < 40) {
                SkyEffects.spawnShowerMeteor();
                nextShowerMeteor = now + 200L + (long)RANDOM.nextInt(500);
            }
        }
    }

    public static void register() {
        com.astra.SafeTick.end(SkyEffects::tick);
        com.astra.SafeTick.afterEntities(context -> {
            try {
                SkyEffects.render(context.matrices(), context.consumers());
            }
            catch (Throwable e) {
                com.astra.AstraClient.LOGGER.warn("Sky effect could not be drawn: {}", (Object)e.toString());
            }
        });
    }

    private static float skyAngle(ClientLevel world) {
        double d = ((double)(world.getDayTime() % 24000L) / 24000.0 - 0.25) % 1.0;
        if (d < 0.0) {
            d += 1.0;
        }
        double e = 0.5 - Math.cos(d * Math.PI) / 2.0;
        return (float)((d * 2.0 + e) / 3.0);
    }

    private static float night(ClientLevel world, float tick) {
        float sun = (float)Math.cos((double)SkyEffects.skyAngle(world) * Math.PI * 2.0);
        float n = Math.max(0.0f, Math.min(1.0f, (0.12f - sun) / 0.38f));
        return n * (1.0f - world.getRainLevel(tick) * 0.9f);
    }

    private static void render(PoseStack matrices, MultiBufferSource consumers) {
        if (!com.astra.Effects.skyFx && System.currentTimeMillis() > previewUntil) {
            return;
        }

        boolean preview;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel world = mc.level;
        if (world == null || matrices == null || consumers == null || world.dimensionType().skybox() != DimensionType.Skybox.OVERWORLD) {
            return;
        }
        boolean bl = preview = System.currentTimeMillis() < previewUntil;
        if (SkyEffects.count() == 0 && !preview) {
            return;
        }
        float tick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float night = SkyEffects.night(world, tick);
        if (night <= 0.01f) {
            return;
        }
        float r = Math.max(60.0f, Math.min(180.0f, (float)(mc.options.getEffectiveRenderDistance() * 16) * 0.75f));
        float time = (float)(System.currentTimeMillis() % 3600000L) / 1000.0f;
        float angle = SkyEffects.skyAngle(world) * 360.0f;
        SkyEffects.look(mc, angle);
        if (SkyConfig.skyBlood) {
            SkyEffects.bloodMoon(matrices, consumers, r, angle, night);
        }
        if (SkyExtras.anySolid()) {
            SkyExtras.solid(consumers.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE)), matrices, r, angle, night, time);
        }
        matrices.pushPose();
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(-90.0f));
        matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(angle));
        Matrix4f stars = new Matrix4f((Matrix4fc)matrices.last().pose());
        matrices.popPose();
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        if (SkyConfig.skyMilky) {
            SkyEffects.show(MILKY, Long.MAX_VALUE, glow, stars, true, r, night, b -> SkyEffects.milkyWay(b, null, r, night));
        }
        if (SkyConfig.skyTwinkle) {
            SkyEffects.show(TWINKLE, 16L, glow, stars, true, r, night, b -> SkyEffects.twinkle(b, null, r, night, time));
        }
        if (SkyConfig.skyConstellations) {
            SkyEffects.show(PICTURE, Long.MAX_VALUE, glow, stars, true, r, night, b -> SkyEffects.constellations(b, null, r, night));
        }
        if (SkyConfig.skyComet) {
            SkyEffects.show(COMET, 60L, glow, m, false, r, night, b -> SkyEffects.comet(b, null, r, night, time));
        }
        if (SkyConfig.skyAurora || preview && SkyEffects.count() == 0) {
            SkyEffects.show(AURORA, 45L, glow, m, false, r, night, b -> SkyEffects.aurora(b, null, r, night, time));
        }
        if (!STREAKS.isEmpty()) {
            SkyEffects.show(LIVE, 0L, glow, m, false, r, night, b -> SkyEffects.streaks(b, null, r, night));
        }
        SkyExtras.glow(glow, m, stars, r, angle, night, time, tick);
    }

    private static void look(Minecraft mc, float angle) {
        double yaw = Math.toRadians(mc.gameRenderer.getMainCamera().yRot());
        double pitch = Math.toRadians(mc.gameRenderer.getMainCamera().xRot());
        LOOK.set((float)(-Math.sin(yaw) * Math.cos(pitch)), (float)(-Math.sin(pitch)), (float)(Math.cos(yaw) * Math.cos(pitch)));
        STAR_LOOK.set((Vector3fc)LOOK).rotateY((float)Math.toRadians(90.0)).rotateX((float)Math.toRadians(-angle));
        double fov = Math.min(150.0, (double)((Integer)mc.options.fov().get()).intValue() * 1.3);
        double aspect = (double)mc.getWindow().getWidth() / (double)Math.max(1, mc.getWindow().getHeight());
        double corner = Math.atan(Math.tan(Math.toRadians(fov / 2.0)) * Math.sqrt(1.0 + aspect * aspect));
        wide = (float)Math.cos(Math.min(Math.PI, corner + Math.toRadians(20.0)));
    }

    static boolean inView(Vector3f p, float size) {
        double to = Math.acos(Math.max(-1.0f, Math.min(1.0f, p.dot((Vector3fc)STAR_LOOK) / p.length())));
        return to < Math.acos(wide) + Math.toRadians(size);
    }

    static boolean ahead(float x, float y, float z, float dist) {
        return x * SkyEffects.LOOK.x + y * SkyEffects.LOOK.y + z * SkyEffects.LOOK.z > wide * dist;
    }

    static boolean stale(Mesh mesh, long every, float r, float night) {
        long now = System.currentTimeMillis();
        if (mesh.at != 0L && mesh.r == r && Math.abs(mesh.night - night) < 0.01f && now >= mesh.at && now - mesh.at < every) {
            return false;
        }
        mesh.n = 0;
        mesh.at = now;
        mesh.r = r;
        mesh.night = night;
        return true;
    }

    static void show(Mesh mesh, long every, VertexConsumer b, Matrix4f m, boolean stars, float r, float night, Fill fill) {
        if (SkyEffects.stale(mesh, every, r, night)) {
            fill.fill(mesh);
            mesh.sent = false;
        }
        if (every > 0L && mesh.drawKept(m, true, 1.0f)) {
            return;
        }
        mesh.draw(b, m, stars ? STAR_LOOK : LOOK, wide);
    }

    static float sin(double a) {
        double x = a * 651.8986469044033;
        double f = Math.floor(x);
        int i = (int)((long)f & 0xFFFL);
        return SINES[i] + (SINES[i + 1] - SINES[i]) * (float)(x - f);
    }

    static float cos(double a) {
        return SkyEffects.sin(a + 1.5707963267948966);
    }

    static Vector3f dir(float az, float el) {
        double a = Math.toRadians(az);
        double e = Math.toRadians(el);
        return new Vector3f(SkyEffects.sin(a) * SkyEffects.cos(e), SkyEffects.sin(e), -SkyEffects.cos(a) * SkyEffects.cos(e));
    }

    private static void streaks(Mesh b, Matrix4f m, float r, float night) {
        long now = System.currentTimeMillis();
        for (Streak s : STREAKS) {
            float t = (float)(now - s.born()) / 1000.0f;
            if (t < 0.0f || t > s.life()) continue;
            float fade = (float)Math.sin(Math.PI * (double)t / (double)s.life()) * night;
            int seg = 14;
            Vector3f prev = null;
            for (int k = 0; k <= seg; ++k) {
                float tt = Math.max(0.0f, t - (float)k * 0.022f);
                Vector3f p = SkyEffects.dir(s.az() + s.daz() * tt, s.el() + s.del() * tt).mul(r);
                if (prev != null) {
                    float f0 = 1.0f - (float)(k - 1) / (float)seg;
                    float f1 = 1.0f - (float)k / (float)seg;
                    int c0 = SkyEffects.argb(fade * f0, k == 1 ? s.head() : s.tail());
                    int c1 = SkyEffects.argb(fade * f1 * f1, s.tail());
                    SkyEffects.ribbon(b, m, prev, p, r * 0.0042f * s.width() * f0, r * 0.0042f * s.width() * f1, c0, c1);
                }
                prev = p;
            }
            Vector3f head = SkyEffects.dir(s.az() + s.daz() * t, s.el() + s.del() * t).mul(r);
            SkyEffects.billboard(b, m, head, r * 0.012f, SkyEffects.argb(0.6f * fade, s.head()), SkyEffects.argb(0.0f, s.tail()));
        }
    }

    private static float substorm() {
        float t;
        long now = System.currentTimeMillis();
        if (nextStorm == 0L) {
            nextStorm = now + 15000L;
        }
        if (now > nextStorm) {
            stormStart = now;
            nextStorm = now + 45000L + (long)RANDOM.nextInt(45000);
        }
        return (t = (float)(now - stormStart) / 10000.0f) < 0.0f || t > 1.0f ? 0.0f : (float)Math.sin(Math.PI * (double)t);
    }

    private static void aurora(Mesh b, Matrix4f m, float r, float night, float time) {
        float storm = SkyEffects.substorm();
        long now = System.currentTimeMillis();
        float dt = lastAuroraMs == 0L ? 0.0f : Math.min(0.2f, (float)(now - lastAuroraMs) / 1000.0f);
        lastAuroraMs = now;
        rayPhase += dt * (1.0f + 3.0f * storm);
        SkyEffects.corona(b, m, r, night, time, storm);
        float[][] curtains = new float[][]{{-90.0f, 20.0f, 11.0f, 34.0f, 0.0f, 1.0f, 0.0f}, {-5.0f, 110.0f, 14.0f, 30.0f, 1.3f, 0.95f, 1.0f}, {85.0f, 200.0f, 12.0f, 35.0f, 2.6f, 0.95f, 0.0f}, {175.0f, 290.0f, 15.0f, 29.0f, 3.9f, 0.95f, 2.0f}, {260.0f, 375.0f, 11.0f, 33.0f, 5.2f, 0.95f, 1.0f}, {-40.0f, 70.0f, 26.0f, 30.0f, 0.7f, 0.5f, 2.0f}};
        float[] at = new float[]{0.0f, 0.02f, 0.06f, 0.14f, 0.3f, 0.5f, 0.75f, 1.0f};
        float[] alpha = new float[]{0.0f, 0.3f, 0.55f, 0.5f, 0.34f, 0.2f, 0.1f, 0.0f};
        int[][] sets = new int[][]{{16730815, 16739024, 10158024, 4911242, 2805898, 2273424, 11546698, 15219290}, {16726666, 16743112, 13172704, 5959848, 4769976, 3836648, 12602088, 15223488}, {10509055, 13142783, 12120319, 5953776, 3191016, 3828448, 8014568, 11553512}};
        for (int n = curtains.length - 1; n >= 0; --n) {
            float[] c = curtains[n];
            int[] col = sets[(int)c[6]];
            float cr = r * (0.86f + 0.02f * (float)n);
            SkyEffects.auroraHaze(b, m, c, cr * 1.01f, night);
            for (int sheet = 1; sheet >= 0; --sheet) {
                float sr = cr * (sheet == 0 ? 1.0f : 1.006f);
                float dEl = (float)sheet * 1.6f;
                float dAz = (float)sheet * 0.8f;
                float dim = sheet == 0 ? 1.0f : 0.35f;
                int cols = 240;
                float span = c[1] - c[0];
                Vector3f[] lo = null;
                float[] lastI = null;
                for (int i = 0; i <= cols; ++i) {
                    int j;
                    float u = (float)i / (float)cols;
                    float az = c[0] + span * u + dAz;
                    double ra = Math.toRadians(az);
                    double f1 = ra * 3.0 + (double)(time * 0.08f) + (double)c[4];
                    double f2 = ra * 7.0 - (double)(time * 0.13f) + (double)(c[4] * 2.0f);
                    double f3 = ra * 17.0 + (double)(time * 0.21f) + (double)c[4];
                    float base = c[2] + dEl + 5.0f * SkyEffects.sin(f1) + 2.5f * SkyEffects.sin(f2) + 1.1f * SkyEffects.sin(f3);
                    float slope = (float)Math.abs((double)(15.0f * SkyEffects.cos(f1)) + 17.5 * (double)SkyEffects.cos(f2) + 18.700000000000003 * (double)SkyEffects.cos(f3)) / 40.0f;
                    float fold = 0.8f + 0.35f * Math.min(1.0f, slope);
                    float fine = 0.5f + 0.5f * SkyEffects.sin(ra * 160.0 + (double)(rayPhase * 0.6f) + (double)(2.0f * SkyEffects.sin(ra * 9.0 + (double)(time * 0.2f))));
                    float bundle = 0.5f + 0.5f * SkyEffects.sin(ra * 41.0 - (double)(rayPhase * 0.35f) + (double)c[4]);
                    float shimmer = 0.88f + 0.12f * SkyEffects.sin(ra * 230.0 + (double)(rayPhase * 4.5f) + (double)c[4]);
                    float ray = (0.55f + 0.45f * fine * (0.4f + 0.6f * bundle)) * shimmer;
                    double ph = ((double)az / 360.0 * 3.0 - (double)time * 0.035 + (double)c[4]) % 1.0;
                    if (ph < 0.0) {
                        ph += 1.0;
                    }
                    float pulse = (float)Math.exp(-(ph - 0.5) * (ph - 0.5) * 70.0);
                    float h = c[3] * (0.75f + 0.2f * SkyEffects.sin(ra * 2.0 + (double)(time * 0.05f) + (double)c[4]) + 0.2f * ray);
                    float edge = Math.min(1.0f, Math.min(u, 1.0f - u) * 5.0f);
                    float k = night * c[5] * dim * edge * edge * (3.0f - 2.0f * edge) * fold * (0.85f + 0.3f * pulse) * (1.0f + 0.65f * storm);
                    float sa = SkyEffects.sin(ra);
                    float ca = SkyEffects.cos(ra);
                    Vector3f[] pts = new Vector3f[at.length];
                    float[] in = new float[at.length];
                    for (j = 0; j < at.length; ++j) {
                        double el = Math.toRadians(base + h * at[j]);
                        float flat = SkyEffects.cos(el) * sr;
                        pts[j] = new Vector3f(sa * flat, SkyEffects.sin(el) * sr, -ca * flat);
                        in[j] = Math.min(1.0f, k * alpha[j] * (j >= 3 ? ray : 0.75f + 0.25f * ray));
                    }
                    if (lo != null) {
                        for (j = 0; j < at.length - 1; ++j) {
                            SkyEffects.quad(b, m, lo[j], SkyEffects.argb(lastI[j], col[j]), pts[j], SkyEffects.argb(in[j], col[j]), pts[j + 1], SkyEffects.argb(in[j + 1], col[j + 1]), lo[j + 1], SkyEffects.argb(lastI[j + 1], col[j + 1]));
                        }
                    }
                    lo = pts;
                    lastI = in;
                }
            }
        }
    }

    private static void corona(Mesh b, Matrix4f m, float r, float night, float time, float storm) {
        float a = night * (0.35f + 0.65f * storm);
        if (a < 0.02f) {
            return;
        }
        float cr = r * 0.84f;
        int rays = 220;
        for (int i = 0; i < rays; ++i) {
            float az = (float)i * 360.0f / (float)rays + SkyEffects.sin((double)i * 7.31) * 1.5f;
            double ra = Math.toRadians(az);
            float glow = 0.5f + 0.5f * SkyEffects.sin(ra * 13.0 + (double)(rayPhase * 0.7f) + (double)(SkyEffects.sin((double)i * 3.7) * 3.0f));
            glow *= 0.5f + 0.5f * SkyEffects.sin(ra * 37.0 - (double)(rayPhase * 1.3f));
            glow *= glow;
            float lo = 46.0f + 6.0f * SkyEffects.sin(ra * 3.0 + (double)(time * 0.1f));
            float hi = 82.0f + 4.0f * SkyEffects.sin(ra * 5.0 - (double)(time * 0.07f));
            Vector3f p0 = SkyEffects.dir(az, lo).mul(cr);
            Vector3f p1 = SkyEffects.dir(az, lo + (hi - lo) * 0.3f).mul(cr);
            Vector3f p2 = SkyEffects.dir(az, hi).mul(cr);
            float k = a * glow * 0.16f;
            SkyEffects.ribbon(b, m, p0, p1, r * 0.016f, r * 0.012f, SkyEffects.argb(0.0f, 3858570), SkyEffects.argb(k, 4911264));
            SkyEffects.ribbon(b, m, p1, p2, r * 0.012f, r * 0.003f, SkyEffects.argb(k, 4911264), SkyEffects.argb(0.0f, 9063144));
        }
    }

    private static void auroraHaze(Mesh b, Matrix4f m, float[] c, float r, float night) {
        float span = c[1] - c[0];
        Vector3f[] haze = null;
        for (int i = 0; i <= 40; ++i) {
            float az = c[0] + span * (float)i / 40.0f;
            Vector3f[] hp = new Vector3f[]{SkyEffects.dir(az, c[2] - 7.0f).mul(r), SkyEffects.dir(az, c[2] + c[3] * 0.5f).mul(r), SkyEffects.dir(az, c[2] + c[3] * 1.6f).mul(r)};
            float e = (float)Math.sin(Math.PI * (double)i / 40.0);
            float g = 0.08f * night * c[5] * e;
            if (haze != null) {
                SkyEffects.quad(b, m, haze[0], SkyEffects.argb(0.0f, 3858570), hp[0], SkyEffects.argb(0.0f, 3858570), hp[1], SkyEffects.argb(g, 3858570), haze[1], SkyEffects.argb(g, 3858570));
                SkyEffects.quad(b, m, haze[1], SkyEffects.argb(g * 0.6f, 8014552), hp[1], SkyEffects.argb(g * 0.6f, 8014552), hp[2], SkyEffects.argb(0.0f, 14170778), haze[2], SkyEffects.argb(0.0f, 14170778));
            }
            haze = hp;
        }
    }

    private static void milkyWay(Mesh b, Matrix4f m, float r, float night) {
        int i;
        if (milky == null) {
            Random rnd = new Random(42L);
            int n = 2600;
            milky = new float[n * 5];
            for (int i2 = 0; i2 < n; ++i2) {
                double a = rnd.nextDouble() * Math.PI * 2.0;
                double off = rnd.nextGaussian() * 0.11 * (0.6 + 0.4 * Math.cos(a * 2.0));
                Vector3f p = new Vector3f((float)Math.cos(a), (float)off, (float)Math.sin(a)).normalize();
                p.rotateX((float)Math.toRadians(62.0)).rotateZ((float)Math.toRadians(28.0));
                SkyEffects.milky[i2 * 5] = p.x;
                SkyEffects.milky[i2 * 5 + 1] = p.y;
                SkyEffects.milky[i2 * 5 + 2] = p.z;
                SkyEffects.milky[i2 * 5 + 3] = (float)(0.25 + 0.75 * Math.pow(rnd.nextDouble(), 3.0));
                SkyEffects.milky[i2 * 5 + 4] = rnd.nextFloat();
            }
        }
        for (i = 0; i < milky.length; i += 5) {
            Vector3f p = new Vector3f(milky[i], milky[i + 1], milky[i + 2]).mul(r);
            float bright = milky[i + 3];
            int c = milky[i + 4] < 0.2f ? 16766704 : (milky[i + 4] < 0.45f ? 13623551 : 0xFFFFFF);
            SkyEffects.billboard(b, m, p, r * (0.0016f + 0.0022f * bright), SkyEffects.argb(night * (0.35f + 0.6f * bright), c), SkyEffects.argb(0.0f, c));
        }
        for (i = 0; i < 64; ++i) {
            double a = (double)i / 64.0 * Math.PI * 2.0;
            Vector3f p = new Vector3f((float)Math.cos(a), 0.0f, (float)Math.sin(a));
            p.rotateX((float)Math.toRadians(62.0)).rotateZ((float)Math.toRadians(28.0)).mul(r * 1.01f);
            int c = i % 3 == 0 ? 8018648 : 5929688;
            SkyEffects.billboard(b, m, p, r * 0.09f, SkyEffects.argb(night * 0.06f, c), SkyEffects.argb(0.0f, c));
        }
    }

    private static void twinkle(Mesh b, Matrix4f m, float r, float night, float time) {
        Vector3f p;
        int i;
        if (twinkles == null) {
            Random rnd = new Random(7L);
            twinkles = new float[660];
            for (i = 0; i < 110; ++i) {
                p = new Vector3f((float)rnd.nextGaussian(), (float)rnd.nextGaussian(), (float)rnd.nextGaussian()).normalize();
                SkyEffects.twinkles[i * 6] = p.x;
                SkyEffects.twinkles[i * 6 + 1] = p.y;
                SkyEffects.twinkles[i * 6 + 2] = p.z;
                SkyEffects.twinkles[i * 6 + 3] = 1.0f + rnd.nextFloat() * 3.0f;
                SkyEffects.twinkles[i * 6 + 4] = rnd.nextFloat() * 6.28f;
                SkyEffects.twinkles[i * 6 + 5] = rnd.nextFloat();
            }
        }
        int own = StyleAssets.color();
        for (i = 0; i < twinkles.length; i += 6) {
            p = new Vector3f(twinkles[i], twinkles[i + 1], twinkles[i + 2]).mul(r);
            float s = 0.5f + 0.5f * (float)Math.sin(time * twinkles[i + 3] + twinkles[i + 4]);
            s *= s;
            int c = twinkles[i + 5] < 0.3f ? own : 0xFFFFFF;
            float a = night * (0.35f + 0.65f * s);
            SkyEffects.billboard(b, m, p, r * 0.0035f, SkyEffects.argb(a, 0xFFFFFF), SkyEffects.argb(a * 0.6f, c));
            if (!(twinkles[i + 5] < 0.55f)) continue;
            SkyEffects.sparkle(b, m, p, r * (0.006f + 0.01f * s), r * 9.0E-4f, SkyEffects.argb(a * 0.9f, c));
        }
    }

    private static Vector3f cometPath(float u) {
        return SkyEffects.dir(75.0f + 170.0f * u, -4.0f + 76.0f * (float)Math.sin(Math.PI * (double)u));
    }

    private static void comet(Mesh b, Matrix4f m, float r, float night, float time) {
        float u = 0.55f;
        float show = night;
        SkyEffects.cometTail(b, m, r, show, u, 0.0f, 60, 1.0f, time);
        if (u > 0.45f) {
            float split = (u - 0.45f) / 0.55f;
            SkyEffects.cometTail(b, m, r, show * Math.min(1.0f, split * 4.0f), u - 0.003f, -0.28f * split, 34, 0.35f, time);
        }
    }

    private static Vector3f cometSide(float u) {
        Vector3f a = SkyEffects.cometPath(u);
        Vector3f along = SkyEffects.cometPath(u + 0.01f).sub((Vector3fc)a);
        return new Vector3f((Vector3fc)a).cross((Vector3fc)along).normalize();
    }

    private static void cometTail(Mesh b, Matrix4f m, float r, float a, float u, float off, int steps, float size, float time) {
        if (filaments == null) {
            int i;
            Random rnd = new Random(11L);
            filaments = new float[30][];
            for (i = 0; i < filaments.length; ++i) {
                float across = -1.0f + (float)(2 * i) / (float)(filaments.length - 1) + (float)rnd.nextGaussian() * 0.03f;
                SkyEffects.filaments[i] = new float[]{across, 0.3f + 0.7f * rnd.nextFloat(), 0.6f + rnd.nextFloat() * 1.2f};
            }
            dust = new float[140][];
            for (i = 0; i < dust.length; ++i) {
                SkyEffects.dust[i] = new float[]{rnd.nextFloat(), (float)rnd.nextGaussian() * 0.9f, 0.4f + rnd.nextFloat(), rnd.nextFloat() * 6.28f};
            }
        }
        Vector3f[] pts = new Vector3f[steps + 1];
        Vector3f[] sides = new Vector3f[steps + 1];
        for (int k = 0; k <= steps; ++k) {
            float uk = u - (float)k * 0.0085f * Math.max(0.5f, size);
            Vector3f p = SkyEffects.cometPath(uk);
            sides[k] = SkyEffects.cometSide(uk);
            if (off != 0.0f) {
                float f = (float)k / (float)steps;
                p.add((Vector3fc)new Vector3f((Vector3fc)sides[k]).mul(off * (1.0f - f * 0.7f)));
            }
            pts[k] = p.normalize().mul(r);
        }
        float spread = r * 0.22f * size;
        for (int k = steps; k >= 2; k -= 2) {
            float f = (float)k / (float)steps;
            float w = spread * (float)Math.pow(f, 0.85);
            float fade = 1.0f - f;
            Vector3f blue = new Vector3f((Vector3fc)pts[k]).add((Vector3fc)new Vector3f((Vector3fc)sides[k]).mul(w * 0.45f));
            Vector3f pink = new Vector3f((Vector3fc)pts[k]).sub((Vector3fc)new Vector3f((Vector3fc)sides[k]).mul(w * 0.55f));
            SkyEffects.glowDisc(b, m, blue.mul(1.01f), w * 0.8f + r * 0.01f, SkyEffects.argb(a * 0.1f * fade, 3828479), SkyEffects.argb(0.0f, 2767576));
            SkyEffects.glowDisc(b, m, pink.mul(1.01f), w * 0.65f + r * 0.01f, SkyEffects.argb(a * 0.09f * fade, 13650648), SkyEffects.argb(0.0f, 9054936));
        }
        for (int fi = 0; fi < filaments.length; ++fi) {
            float[] fl = filaments[fi];
            float depth = 1.0f - (float)fi * 9.0E-4f;
            float across = fl[0];
            int col = across > 0.55f ? 4881151 : (across > 0.1f ? 8050943 : (across > -0.35f ? 0xF0FCFF : (across > -0.7f ? 16743128 : 11557631)));
            float bright = fl[1] * (across > -0.35f && across < 0.1f ? 1.3f : 1.0f);
            for (int k = 0; k < steps; ++k) {
                float f0 = (float)k / (float)steps;
                float f1 = (float)(k + 1) / (float)steps;
                Vector3f p0 = new Vector3f((Vector3fc)pts[k]).add((Vector3fc)new Vector3f((Vector3fc)sides[k]).mul(spread * (float)Math.pow(f0, 0.85) * across));
                Vector3f p1 = new Vector3f((Vector3fc)pts[k + 1]).add((Vector3fc)new Vector3f((Vector3fc)sides[k + 1]).mul(spread * (float)Math.pow(f1, 0.85) * across));
                float a0 = a * bright * (float)Math.pow(1.0f - f0, 1.3) * 0.75f;
                float a1 = a * bright * (float)Math.pow(1.0f - f1, 1.3) * 0.75f;
                float w0 = r * size * 0.0018f * fl[2] * (1.0f + f0 * 2.5f);
                float w1 = r * size * 0.0018f * fl[2] * (1.0f + f1 * 2.5f);
                SkyEffects.ribbon(b, m, p0.mul(depth), p1.mul(depth), w0, w1, SkyEffects.argb(a0, col), SkyEffects.argb(a1, col));
            }
        }
        int count = size < 1.0f ? dust.length / 3 : dust.length;
        for (int i = 0; i < count; ++i) {
            float[] d = dust[i];
            float f = (d[0] + time * 0.015f * d[2]) % 1.0f;
            int k = Math.min(steps, Math.round(f * (float)steps));
            float w = spread * (float)Math.pow(f, 0.85);
            Vector3f p = new Vector3f((Vector3fc)pts[k]).add((Vector3fc)new Vector3f((Vector3fc)sides[k]).mul(w * d[1]));
            float tw = 0.5f + 0.5f * (float)Math.sin(time * 3.0f * d[2] + d[3]);
            int c = d[1] > 0.3f ? 12576511 : (d[1] < -0.3f ? 16763120 : 0xFFFFFF);
            SkyEffects.billboard(b, m, p, r * size * 0.0026f, SkyEffects.argb(a * tw * (1.0f - f), 0xFFFFFF), SkyEffects.argb(0.0f, c));
        }
        if (size >= 1.0f) {
            SkyEffects.ionTail(b, m, r, a, u, pts[0], time);
        }
        float beat = 0.85f + 0.15f * (float)Math.sin(time * 2.2f);
        SkyEffects.glowDisc(b, m, pts[0], r * size * 0.15f, SkyEffects.argb(0.16f * a, 5963728), SkyEffects.argb(0.0f, 2793672));
        SkyEffects.glowDisc(b, m, pts[0], r * size * 0.07f, SkyEffects.argb(0.35f * a, 9105663), SkyEffects.argb(0.0f, 3828479));
        SkyEffects.glowDisc(b, m, pts[0], r * size * 0.026f, SkyEffects.argb(0.85f * a, 15399167), SkyEffects.argb(0.0f, 10149119));
        SkyEffects.glowDisc(b, m, pts[0], r * size * 0.009f, SkyEffects.argb(a, 0xFFFFFF), SkyEffects.argb(0.8f * a, 0xFFFFFF));
        SkyEffects.sparkle(b, m, pts[0], r * size * 0.11f * beat, r * size * 0.0019f, SkyEffects.argb(0.95f * a, 0xFFFFFF));
        Vector3f view = new Vector3f((Vector3fc)pts[0]).normalize();
        Vector3f right = new Vector3f((Vector3fc)view).cross(0.0f, 1.0f, 0.0f).normalize();
        Vector3f up = new Vector3f((Vector3fc)right).cross((Vector3fc)view).normalize();
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vector3f d = new Vector3f((Vector3fc)right).add((Vector3fc)new Vector3f((Vector3fc)up).mul((float)sgn)).normalize().mul(r * size * 0.045f * (2.0f - beat));
            Vector3f q0 = new Vector3f((Vector3fc)pts[0]).sub((Vector3fc)d);
            Vector3f q1 = new Vector3f((Vector3fc)pts[0]).add((Vector3fc)d);
            SkyEffects.ribbon(b, m, q0, pts[0], r * size * 3.0E-4f, r * size * 0.0012f, SkyEffects.argb(0.0f, 0xFFFFFF), SkyEffects.argb(0.7f * a, 0xDFF4FF));
            SkyEffects.ribbon(b, m, pts[0], q1, r * size * 0.0012f, r * size * 3.0E-4f, SkyEffects.argb(0.7f * a, 0xDFF4FF), SkyEffects.argb(0.0f, 0xFFFFFF));
        }
    }

    private static void ionTail(Mesh b, Matrix4f m, float r, float a, float u, Vector3f head, float time) {
        Vector3f h = new Vector3f((Vector3fc)head).normalize();
        Vector3f back = SkyEffects.cometPath(u - 0.02f).sub((Vector3fc)SkyEffects.cometPath(u)).normalize();
        Vector3f side = SkyEffects.cometSide(u);
        Vector3f dir = new Vector3f((Vector3fc)back).mul(0.97f).add((Vector3fc)new Vector3f((Vector3fc)side).mul(0.24f)).normalize();
        int steps = 40;
        float len = 0.95f;
        Vector3f[] pts = new Vector3f[steps + 1];
        for (int k = 0; k <= steps; ++k) {
            pts[k] = new Vector3f((Vector3fc)h).add((Vector3fc)new Vector3f((Vector3fc)dir).mul(len * (float)k / (float)steps)).normalize().mul(r * 0.995f);
        }
        Vector3f across = new Vector3f((Vector3fc)h).cross((Vector3fc)dir).normalize();
        for (int k = steps; k >= 1; k -= 2) {
            float f = (float)k / (float)steps;
            SkyEffects.glowDisc(b, m, pts[k], r * (0.01f + 0.03f * f), SkyEffects.argb(a * 0.09f * (1.0f - f), 3836671), SkyEffects.argb(0.0f, 2771672));
        }
        float[] lanes = new float[]{-1.0f, -0.5f, 0.0f, 0.5f, 1.0f};
        for (int li = 0; li < lanes.length; ++li) {
            float lane = lanes[li];
            float wave = (float)Math.sin(time * 1.5f + (float)li * 1.3f) * 0.15f;
            for (int k = 0; k < steps; ++k) {
                float f0 = (float)k / (float)steps;
                float f1 = (float)(k + 1) / (float)steps;
                Vector3f p0 = new Vector3f((Vector3fc)pts[k]).add((Vector3fc)new Vector3f((Vector3fc)across).mul(r * 0.012f * f0 * (lane + wave * f0)));
                Vector3f p1 = new Vector3f((Vector3fc)pts[k + 1]).add((Vector3fc)new Vector3f((Vector3fc)across).mul(r * 0.012f * f1 * (lane + wave * f1)));
                float k0 = a * (lane == 0.0f ? 0.9f : 0.5f) * (1.0f - f0);
                float k1 = a * (lane == 0.0f ? 0.9f : 0.5f) * (1.0f - f1);
                SkyEffects.ribbon(b, m, p0, p1, r * 0.0012f * (1.0f + f0), r * 0.0012f * (1.0f + f1), SkyEffects.argb(k0, lane == 0.0f ? 0xCFF0FF : 5945599), SkyEffects.argb(k1, 3832575));
            }
        }
    }

    /*
     * WARNING - void declaration
     */
    private static void constellations(Mesh b, Matrix4f stars, float r, float night) {
        float a = night * night;
        for (int s = 0; s < PICTURES.length; ++s) {
            int var8_10 = 0;
            float[][] pts = PICTURES[s];
            Vector3f[] p = new Vector3f[pts.length];
            while (var8_10 < pts.length) {
                p[var8_10] = SkyEffects.dir(PLACES[s][0] + pts[var8_10][0], PLACES[s][1] + pts[var8_10][1]).mul(r);
                ++var8_10;
            }
            for (int[] l : LINES[s]) {
                SkyEffects.ribbon(b, stars, p[l[0]], p[l[1]], r * 0.0012f, r * 0.0012f, SkyEffects.argb(0.22f * a, 10141439), SkyEffects.argb(0.22f * a, 10141439));
            }
            for (Vector3f q : p) {
                SkyEffects.billboard(b, stars, q, r * 0.005f, SkyEffects.argb(a, 0xFFFFFF), SkyEffects.argb(0.3f * a, 12572927));
                SkyEffects.sparkle(b, stars, q, r * 0.01f, r * 8.0E-4f, SkyEffects.argb(0.6f * a, 0xFFFFFF));
            }
        }
    }

    private static void bloodMoon(PoseStack matrices, MultiBufferSource consumers, float r, float angle, float night) {
        matrices.pushPose();
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(-90.0f));
        matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(angle));
        float d = r * 0.97f;
        float s = r * 0.17f;
        VertexConsumer vc = consumers.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE));
        PoseStack.Pose e = matrices.last();
        SkyEffects.disk(e, vc, 0.0f, -d, 0.0f, s, -3652306, -8775148);
        VertexConsumer glow = consumers.getBuffer(RenderTypes.lightning());
        Matrix4f m = matrices.last().pose();
        Vector3f centre = new Vector3f(0.0f, -d * 1.005f, 0.0f);
        SkyEffects.BLOOD.n = 0;
        SkyEffects.glowDisc(BLOOD, null, centre, s * 1.5f, SkyEffects.argb(0.5f * night, 16734768), SkyEffects.argb(0.0f, 16726560));
        SkyEffects.glowDisc(BLOOD, null, centre, s * 3.2f, SkyEffects.argb(0.32f * night, 15216670), SkyEffects.argb(0.0f, 13115418));
        SkyEffects.glowDisc(BLOOD, null, centre, s * 6.5f, SkyEffects.argb(0.14f * night, 13115418), SkyEffects.argb(0.0f, 9048080));
        BLOOD.draw(glow, m, LOOK, -2.0f);
        matrices.popPose();
        m = matrices.last().pose();
        float big = r * 0.99f;
        int tint = SkyEffects.argb(0.045f * night, 16722458);
        int[][] faces = new int[][]{{-1, 1, -1, 1, 1, -1, 1, 1, 1, -1, 1, 1}, {-1, -1, -1, 1, -1, -1, 1, 1, -1, -1, 1, -1}, {-1, -1, 1, 1, -1, 1, 1, 1, 1, -1, 1, 1}, {-1, -1, -1, -1, -1, 1, -1, 1, 1, -1, 1, -1}, {1, -1, -1, 1, -1, 1, 1, 1, 1, 1, 1, -1}};
        SkyEffects.BLOOD.n = 0;
        for (int[] f : faces) {
            SkyEffects.quad(BLOOD, null, new Vector3f((float)f[0], (float)f[1], (float)f[2]).mul(big), tint, new Vector3f((float)f[3], (float)f[4], (float)f[5]).mul(big), tint, new Vector3f((float)f[6], (float)f[7], (float)f[8]).mul(big), tint, new Vector3f((float)f[9], (float)f[10], (float)f[11]).mul(big), tint);
        }
        BLOOD.draw(glow, m, LOOK, -2.0f);
    }

    private static void disk(PoseStack.Pose e, VertexConsumer vc, float cx, float y, float cz, float rad, int inner, int rim) {
        int seg = 32;
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float x0 = cx + (float)Math.cos(a0) * rad;
            float z0 = cz + (float)Math.sin(a0) * rad;
            float x1 = cx + (float)Math.cos(a1) * rad;
            float z1 = cz + (float)Math.sin(a1) * rad;
            float[][] p = new float[][]{{cx, cz}, {x0, z0}, {x1, z1}, {cx, cz}};
            int[] c = new int[]{inner, rim, rim, inner};
            for (int k = 0; k < 4; ++k) {
                vc.addVertex(e, p[k][0], y, p[k][1]).setColor(c[k]).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(e, 0.0f, 1.0f, 0.0f);
            }
        }
    }

    static void billboard(Mesh b, Matrix4f m, Vector3f p, float s, int c, int edge) {
        Vector3f view = new Vector3f((Vector3fc)p).normalize();
        Vector3f right = new Vector3f((Vector3fc)view).cross(0.0f, 1.0f, 0.0f);
        if (right.lengthSquared() < 1.0E-6f) {
            right.set(1.0f, 0.0f, 0.0f);
        }
        right.normalize().mul(s);
        Vector3f up = new Vector3f((Vector3fc)right).cross((Vector3fc)view).normalize().mul(s);
        Vector3f a = new Vector3f((Vector3fc)p).sub((Vector3fc)right).sub((Vector3fc)up);
        Vector3f bb = new Vector3f((Vector3fc)p).add((Vector3fc)right).sub((Vector3fc)up);
        Vector3f cc = new Vector3f((Vector3fc)p).add((Vector3fc)right).add((Vector3fc)up);
        Vector3f d = new Vector3f((Vector3fc)p).sub((Vector3fc)right).add((Vector3fc)up);
        SkyEffects.quad(b, m, p, c, a, edge, bb, edge, p, c);
        SkyEffects.quad(b, m, p, c, bb, edge, cc, edge, p, c);
        SkyEffects.quad(b, m, p, c, cc, edge, d, edge, p, c);
        SkyEffects.quad(b, m, p, c, d, edge, a, edge, p, c);
    }

    static void glowDisc(Mesh b, Matrix4f m, Vector3f p, float rad, int c, int edge) {
        Vector3f view = new Vector3f((Vector3fc)p).normalize();
        Vector3f right = new Vector3f((Vector3fc)view).cross(0.0f, 1.0f, 0.0f);
        if (right.lengthSquared() < 1.0E-6f) {
            right.set(1.0f, 0.0f, 0.0f);
        }
        right.normalize();
        Vector3f up = new Vector3f((Vector3fc)right).cross((Vector3fc)view).normalize();
        int seg = 28;
        float in = 0.42f;
        int ca = c >>> 24;
        int ea = edge >>> 24;
        int midRgb = 0;
        for (int sh = 0; sh <= 16; sh += 8) {
            midRgb |= ((c >> sh & 0xFF) + (edge >> sh & 0xFF)) / 2 << sh;
        }
        int mid = Math.round((float)ca * 0.32f + (float)ea * 0.68f) << 24 | midRgb;
        Vector3f prevIn = null;
        Vector3f prevOut = null;
        for (int i = 0; i <= seg; ++i) {
            double a = Math.PI * 2 * (double)i / (double)seg;
            float cs = SkyEffects.cos(a);
            float sn = SkyEffects.sin(a);
            Vector3f qOut = new Vector3f((Vector3fc)p).add(right.x * cs * rad + up.x * sn * rad, right.y * cs * rad + up.y * sn * rad, right.z * cs * rad + up.z * sn * rad);
            Vector3f qIn = new Vector3f((Vector3fc)p).add(right.x * cs * rad * in + up.x * sn * rad * in, right.y * cs * rad * in + up.y * sn * rad * in, right.z * cs * rad * in + up.z * sn * rad * in);
            if (prevOut != null) {
                SkyEffects.quad(b, m, p, c, prevIn, mid, qIn, mid, p, c);
                SkyEffects.quad(b, m, prevIn, mid, prevOut, edge, qOut, edge, qIn, mid);
            }
            prevIn = qIn;
            prevOut = qOut;
        }
    }

    static void sparkle(Mesh b, Matrix4f m, Vector3f p, float len, float w, int c) {
        Vector3f view = new Vector3f((Vector3fc)p).normalize();
        Vector3f right = new Vector3f((Vector3fc)view).cross(0.0f, 1.0f, 0.0f);
        if (right.lengthSquared() < 1.0E-6f) {
            right.set(1.0f, 0.0f, 0.0f);
        }
        right.normalize();
        Vector3f up = new Vector3f((Vector3fc)right).cross((Vector3fc)view).normalize();
        for (Vector3f axis : new Vector3f[]{right, up}) {
            Vector3f a = new Vector3f((Vector3fc)p).sub((Vector3fc)new Vector3f((Vector3fc)axis).mul(len));
            Vector3f e = new Vector3f((Vector3fc)p).add((Vector3fc)new Vector3f((Vector3fc)axis).mul(len));
            SkyEffects.ribbon(b, m, a, p, w * 0.2f, w, c & 0xFFFFFF, c);
            SkyEffects.ribbon(b, m, p, e, w, w * 0.2f, c, c & 0xFFFFFF);
        }
    }

    static void ribbon(Mesh b, Matrix4f m, Vector3f a, Vector3f e, float w0, float w1, int c0, int c1) {
        Vector3f along = new Vector3f((Vector3fc)e).sub((Vector3fc)a);
        Vector3f side = along.cross((Vector3fc)a, new Vector3f());
        if (side.lengthSquared() < 1.0E-8f) {
            return;
        }
        side.normalize();
        SkyEffects.quad(b, m, new Vector3f((Vector3fc)a).add((Vector3fc)new Vector3f((Vector3fc)side).mul(w0)), c0, new Vector3f((Vector3fc)a).sub((Vector3fc)new Vector3f((Vector3fc)side).mul(w0)), c0, new Vector3f((Vector3fc)e).sub((Vector3fc)new Vector3f((Vector3fc)side).mul(w1)), c1, new Vector3f((Vector3fc)e).add((Vector3fc)new Vector3f((Vector3fc)side).mul(w1)), c1);
    }

    static void quad(Mesh b, Matrix4f m, Vector3f p1, int c1, Vector3f p2, int c2, Vector3f p3, int c3, Vector3f p4, int c4) {
        b.face(p1, c1, p2, c2, p3, c3, p4, c4);
    }

    static int argb(float alpha, int rgb) {
        int a = Math.round(Math.max(0.0f, Math.min(1.0f, alpha)) * 255.0f);
        return a << 24 | rgb & 0xFFFFFF;
    }

    static {
        timeBefore = Integer.MIN_VALUE;
        STREAKS = new ArrayList<Streak>();
        RANDOM = new Random();
        MILKY = new Mesh();
        TWINKLE = new Mesh();
        PICTURE = new Mesh();
        COMET = new Mesh();
        AURORA = new Mesh();
        LIVE = new Mesh();
        BLOOD = new Mesh();
        LOOK = new Vector3f();
        STAR_LOOK = new Vector3f();
        SINES = new float[4097];
        for (int i = 0; i < SINES.length; ++i) {
            SkyEffects.SINES[i] = (float)Math.sin((double)i * Math.PI * 2.0 / 4096.0);
        }
        PICTURES = new float[][][]{new float[][]{{0.0f, 0.0f}, {6.0f, 6.0f}, {12.0f, 12.0f}, {15.0f, 15.0f}, {11.0f, 17.0f}, {17.0f, 11.0f}, {17.0f, 17.0f}}, new float[][]{{0.0f, 8.0f}, {6.0f, 14.0f}, {0.0f, 20.0f}, {-6.0f, 14.0f}, {0.0f, 14.0f}}, new float[][]{{0.0f, 0.0f}, {4.0f, 0.0f}, {12.0f, 0.0f}, {16.0f, 0.0f}, {6.0f, 6.0f}, {10.0f, 6.0f}, {6.0f, 12.0f}, {10.0f, 12.0f}, {2.0f, 14.0f}, {14.0f, 14.0f}}};
        LINES = new int[][][]{new int[][]{{0, 1}, {1, 2}, {2, 3}, {4, 5}, {3, 6}}, new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {0, 4}, {4, 2}}, new int[][]{{0, 1}, {2, 3}, {4, 5}, {4, 6}, {5, 7}, {6, 8}, {7, 9}}};
        PLACES = new float[][]{{40.0f, 35.0f}, {150.0f, 55.0f}, {250.0f, 40.0f}};
    }

    private record Streak(long born, float az, float el, float daz, float del, float life, float width, int head, int tail) {
    }

    static final class Mesh {
        private float[] pos = new float[3072];
        private int[] col = new int[1024];
        private int n;
        private long at;
        private float r;
        private float night;
        private final SkyGpu.Shape shape = new SkyGpu.Shape();
        private boolean sent;

        Mesh() {
        }

        void changed() {
            this.sent = false;
        }

        boolean drawKept(Matrix4f m, boolean glow, float bright) {
            if (!SkyGpu.usable()) {
                return false;
            }
            if (!this.sent) {
                this.shape.upload(this.pos, this.col, this.n);
                this.sent = true;
            }
            return SkyGpu.draw(this.shape, m, glow, bright);
        }

        void face(Vector3f p1, int c1, Vector3f p2, int c2, Vector3f p3, int c3, Vector3f p4, int c4) {
            if ((c1 | c2 | c3 | c4) >>> 24 == 0) {
                return;
            }
            float ax = p3.x - p1.x;
            float ay = p3.y - p1.y;
            float az = p3.z - p1.z;
            float bx = p4.x - p2.x;
            float by = p4.y - p2.y;
            float bz = p4.z - p2.z;
            float nx = ay * bz - az * by;
            float ny = az * bx - ax * bz;
            float nz = ax * by - ay * bx;
            float d = -(nx * p1.x + ny * p1.y + nz * p1.z);
            float edgeOn = 4.0E-4f * (nx * nx + ny * ny + nz * nz) * (p1.x * p1.x + p1.y * p1.y + p1.z * p1.z);
            if (d > 0.0f || d * d < edgeOn) {
                this.put(p1, c1, p2, c2, p3, c3, p4, c4);
            }
            if (d <= 0.0f || d * d < edgeOn) {
                this.put(p4, c4, p3, c3, p2, c2, p1, c1);
            }
        }

        void put(Vector3f p1, int c1, Vector3f p2, int c2, Vector3f p3, int c3, Vector3f p4, int c4) {
            this.corner(p1.x, p1.y, p1.z, c1, 0);
            this.corner(p2.x, p2.y, p2.z, c2, 1);
            this.corner(p3.x, p3.y, p3.z, c3, 2);
            this.corner(p4.x, p4.y, p4.z, c4, 3);
            ++this.n;
        }

        private void corner(float x, float y, float z, int c, int k) {
            int i = this.n * 4 + k;
            if (i >= this.col.length) {
                this.col = Arrays.copyOf(this.col, this.col.length * 2);
                this.pos = Arrays.copyOf(this.pos, this.pos.length * 2);
            }
            this.col[i] = c;
            this.pos[i * 3] = x;
            this.pos[i * 3 + 1] = y;
            this.pos[i * 3 + 2] = z;
        }

        void solid(float x, float y, float z, int c, int k) {
            this.corner(x, y, z, c, k);
            if (k == 3) {
                ++this.n;
            }
        }

        void draw(VertexConsumer b, Matrix4f m, Vector3f look, float wide) {
            float lx = look.x;
            float ly = look.y;
            float lz = look.z;
            float[] pos = this.pos;
            int[] col = this.col;
            for (int q = 0; q < this.n; ++q) {
                int i = q * 12;
                float far = wide * (float)Math.sqrt(pos[i] * pos[i] + pos[i + 1] * pos[i + 1] + pos[i + 2] * pos[i + 2]);
                if (pos[i] * lx + pos[i + 1] * ly + pos[i + 2] * lz < far && pos[i + 6] * lx + pos[i + 7] * ly + pos[i + 8] * lz < far && pos[i + 3] * lx + pos[i + 4] * ly + pos[i + 5] * lz < far && pos[i + 9] * lx + pos[i + 10] * ly + pos[i + 11] * lz < far) continue;
                for (int k = 0; k < 4; ++k) {
                    b.addVertex((Matrix4fc)m, pos[i + k * 3], pos[i + k * 3 + 1], pos[i + k * 3 + 2]).setColor(col[q * 4 + k]);
                }
            }
        }

        void drawSolid(VertexConsumer vc, PoseStack.Pose e) {
            for (int i = 0; i < this.n * 4; ++i) {
                vc.addVertex(e, this.pos[i * 3], this.pos[i * 3 + 1], this.pos[i * 3 + 2]).setColor(this.col[i]).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(e, 0.0f, 1.0f, 0.0f);
            }
        }
    }

    static interface Fill {
        public void fill(Mesh var1);
    }
}
