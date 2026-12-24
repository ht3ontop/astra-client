package com.astra.styles;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.multiplayer.ClientLevel;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public final class SkyExtras {
    private static final Random RANDOM;
    private static final SkyEffects.Mesh NEBULA;
    private static final SkyEffects.Mesh PLANET_GLOW;
    private static final SkyEffects.Mesh PLANET_BODY;
    private static final SkyEffects.Mesh HALO;
    private static final SkyEffects.Mesh MOVING;
    private static final SkyEffects.Mesh SNOW;
    private static final Vector3f LOOK_ALL;
    private static Vec3 snowAt;
    private static final long RISE_MS = 1150L;
    private static final int TYPES = 6;
    private static final int PEONY = 0;
    private static final int RING = 1;
    private static final int WILLOW = 2;
    private static final int HEART = 3;
    private static final int GLITTER = 4;
    private static final int PALM = 5;
    private static final int[][] PALETTES;
    private static final List<Burst> BURSTS;
    private static long nextRocket;
    private static final long SLEIGH_MS = 11500L;
    private static long sleighStart;
    private static long nextSleigh;
    private static float sAz0;
    private static float sAz1;
    private static float sEl0;
    private static float sEl1;
    private static Vector3f nose;
    private static final String[] SANTA;
    private static final String[] DEER_A;
    private static final String[] DEER_B;
    private static final int SB = 18;
    private static final float SH = 30.0f;
    private static float[] flakes;
    private static int[] tops;
    private static int topsX;
    private static int topsZ;
    private static int topsAge;
    private static final Vector3f PLANET;
    private static final float TILT = -0.38f;
    private static final int[] BANDS;
    private static final int P_RINGS = 34;
    private static final int P_SEGS = 96;
    private static final int R_STEPS = 44;
    private static final int R_SEGS = 120;
    private static final float[] P_COS;
    private static final float[] P_SIN;
    private static final float[] R_COS;
    private static final float[] R_SIN;
    private static final int[] P_COL;
    private static float pcx;
    private static float pcy;
    private static float pcz;
    private static float prx;
    private static float pry;
    private static float prz;
    private static float pux;
    private static float puy;
    private static float puz;
    private static float pCt;
    private static float pSt;
    private static float pSpin;
    private static float pLx;
    private static float pLy;
    private static float pLz;
    private static final Vector3f NEB;
    private static final int[] NEB_COLS;
    private static float[][] nebStars;
    private static final int NG_A = 132;
    private static final int NG_C = 40;
    private static final float NEB_A = 110.0f;
    private static final float NEB_C = 34.0f;
    private static int[] nebRgb;
    private static float[] nebAlpha;
    private static float[] nebPhase;
    private static Vector3f[] nebDir;
    private static Vector3f[] nebPos;
    private static float nebR;
    private static final List<Lantern> LANTERNS;
    private static long nextGroup;
    private static boolean lanternsSeeded;
    private static final float[] HALO_R;
    private static final int[] HALO_C;
    private static final float[] HALO_A;

    private SkyExtras() {
    }

    private static float hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13;
        h *= 1540483477;
        h ^= h >>> 15;
        return (float)(h & 0xFFFFFF) / 1.6777216E7f;
    }

    private static float smooth(float e0, float e1, float x) {
        float t = Math.max(0.0f, Math.min(1.0f, (x - e0) / (e1 - e0)));
        return t * t * (3.0f - 2.0f * t);
    }

    private static int mix(int c0, int c1, float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        int r = Math.round((float)(c0 >> 16 & 0xFF) * (1.0f - t) + (float)(c1 >> 16 & 0xFF) * t);
        int g = Math.round((float)(c0 >> 8 & 0xFF) * (1.0f - t) + (float)(c1 >> 8 & 0xFF) * t);
        int b = Math.round((float)(c0 & 0xFF) * (1.0f - t) + (float)(c1 & 0xFF) * t);
        return r << 16 | g << 8 | b;
    }

    private static int shade(int c, float k) {
        int r = Math.min(255, Math.round((float)(c >> 16 & 0xFF) * k));
        int g = Math.min(255, Math.round((float)(c >> 8 & 0xFF) * k));
        int b = Math.min(255, Math.round((float)(c & 0xFF) * k));
        return r << 16 | g << 8 | b;
    }

    private static Vector3f moonDir(float angle) {
        Quaternionf q = new Quaternionf().rotateY((float)Math.toRadians(-90.0)).rotateX((float)Math.toRadians(angle));
        return q.transform(new Vector3f(0.0f, -1.0f, 0.0f));
    }

    private static float azOf(Vector3f d) {
        return (float)Math.toDegrees(Math.atan2(d.x, -d.z));
    }

    private static float elOf(Vector3f d) {
        return (float)Math.toDegrees(Math.asin(Math.max(-1.0f, Math.min(1.0f, d.y))));
    }

    private static float lookAz(Minecraft mc) {
        return mc.gameRenderer.getMainCamera().yRot() + 180.0f;
    }

    private static void solidQuad(PoseStack.Pose e, VertexConsumer vc, Vector3f p1, int c1, Vector3f p2, int c2, Vector3f p3, int c3, Vector3f p4, int c4) {
        Vector3f[] p = new Vector3f[]{p1, p2, p3, p4};
        int[] c = new int[]{c1, c2, c3, c4};
        for (int k = 0; k < 4; ++k) {
            vc.addVertex(e, p[k].x, p[k].y, p[k].z).setColor(c[k]).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(e, 0.0f, 1.0f, 0.0f);
        }
    }

    private static void pixel(PoseStack.Pose e, VertexConsumer vc, Vector3f c, Vector3f right, Vector3f up, float h, int argb) {
        Vector3f rx = new Vector3f((Vector3fc)right).mul(h);
        Vector3f uy = new Vector3f((Vector3fc)up).mul(h);
        SkyExtras.solidQuad(e, vc, new Vector3f((Vector3fc)c).sub((Vector3fc)rx).sub((Vector3fc)uy), argb, new Vector3f((Vector3fc)c).add((Vector3fc)rx).sub((Vector3fc)uy), argb, new Vector3f((Vector3fc)c).add((Vector3fc)rx).add((Vector3fc)uy), argb, new Vector3f((Vector3fc)c).sub((Vector3fc)rx).add((Vector3fc)uy), argb);
    }

    private static Vector3f[] upright(Vector3f p) {
        Vector3f view = new Vector3f((Vector3fc)p).normalize();
        Vector3f right = new Vector3f((Vector3fc)view).cross(0.0f, 1.0f, 0.0f);
        if (right.lengthSquared() < 1.0E-6f) {
            right.set(1.0f, 0.0f, 0.0f);
        }
        right.normalize();
        Vector3f up = new Vector3f((Vector3fc)right).cross((Vector3fc)view).normalize();
        return new Vector3f[]{right, up};
    }

    public static boolean anySolid() {
        return SkyConfig.skyPlanet || SkyConfig.skyLanterns || SkyConfig.skySleigh && sleighStart != 0L;
    }

    public static void preview() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        float look = SkyExtras.lookAz(mc);
        if (SkyConfig.skyFireworks) {
            for (int i = 0; i < 4; ++i) {
                SkyExtras.launch(look + ((float)i - 1.5f) * 22.0f + (RANDOM.nextFloat() - 0.5f) * 10.0f, now + (long)i * 450L, RANDOM.nextInt(6));
            }
            nextRocket = now + 2400L;
        }
        if (SkyConfig.skySleigh) {
            SkyExtras.startSleigh(now, look, Float.NaN);
        }
        if (SkyConfig.skyLanterns) {
            SkyExtras.lanternGroup(now, look, true);
        }
    }

    static void tick(Minecraft mc, long now, float angle) {
        BURSTS.removeIf(b -> now > b.launch + 1150L + (long)(b.life * 1000.0f) + 300L);
        if (!SkyConfig.skyFireworks) {
            BURSTS.clear();
        } else if (now > nextRocket) {
            SkyExtras.fireworksSchedule(mc, now);
        }
        if (!SkyConfig.skySleigh) {
            sleighStart = 0L;
        } else if (sleighStart != 0L && now - sleighStart > 15500L) {
            sleighStart = 0L;
        }
        if (SkyConfig.skySleigh && sleighStart == 0L && now > nextSleigh) {
            if (nextSleigh != 0L && mc.level != null) {
                SkyExtras.startSleigh(now, SkyExtras.lookAz(mc), angle);
            }
            nextSleigh = now + 70000L + (long)RANDOM.nextInt(80000);
        }
        if (!SkyConfig.skyLanterns) {
            LANTERNS.clear();
            lanternsSeeded = false;
        } else {
            LANTERNS.removeIf(l -> now - l.born > 150000L);
            if (!lanternsSeeded) {
                SkyExtras.seedLanterns(now);
                lanternsSeeded = true;
                nextGroup = now + 20000L;
            }
            if (now > nextGroup && LANTERNS.size() < 70) {
                SkyExtras.lanternGroup(now, RANDOM.nextFloat() * 360.0f, false);
                nextGroup = now + 28000L + (long)RANDOM.nextInt(18000);
            }
        }
    }

    static void solid(VertexConsumer vc, PoseStack matrices, float r, float angle, float night, float time) {
        PoseStack.Pose e = matrices.last();
        if (SkyConfig.skyLanterns) {
            SkyExtras.lanternBodies(vc, e, r, night);
        }
        if (SkyConfig.skySleigh) {
            SkyExtras.sleighBody(vc, e, r, night, time);
        }
        if (SkyConfig.skyPlanet && SkyEffects.inView(PLANET, 30.0f)) {
            matrices.pushPose();
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(-90.0f));
            matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(angle));
            if (SkyEffects.stale(PLANET_BODY, 70L, r, night)) {
                SkyExtras.planetBody(PLANET_BODY, r, night, time);
                PLANET_BODY.changed();
            }
            Vector3f up = matrices.last().pose().transformDirection(new Vector3f(0.0f, 1.0f, 0.0f));
            float sun = Math.max(0.0f, (0.2f * up.x + up.y - 0.7f * up.z) / 1.237f) + Math.max(0.0f, (-0.2f * up.x + up.y + 0.7f * up.z) / 1.237f);
            if (!PLANET_BODY.drawKept(matrices.last().pose(), false, Math.min(1.0f, 0.44f + 0.6f * sun))) {
                PLANET_BODY.drawSolid(vc, matrices.last());
            }
            matrices.popPose();
        }
    }

    static void glow(VertexConsumer vc, Matrix4f m, Matrix4f stars, float r, float angle, float night, float time, float tick) {
        if (SkyConfig.skyNebula) {
            SkyEffects.show(NEBULA, 60L, vc, stars, true, r, night, b -> SkyExtras.nebula(b, null, r, night, time));
        }
        if (SkyConfig.skyPlanet) {
            SkyEffects.show(PLANET_GLOW, 55L, vc, stars, true, r, night, b -> SkyExtras.planetGlow(b, null, r, night, time));
        }
        if (SkyConfig.skyHalo) {
            SkyEffects.show(HALO, 37L, vc, m, false, r, night, b -> SkyExtras.halo(b, null, r, angle, night, time));
        }
        if (SkyConfig.skyLanterns || SkyConfig.skySleigh || SkyConfig.skyFireworks) {
            SkyEffects.show(MOVING, 0L, vc, m, false, r, night, b -> {
                if (SkyConfig.skyLanterns) {
                    SkyExtras.lanternGlow(b, null, r, night);
                }
                if (SkyConfig.skySleigh) {
                    SkyExtras.sleighGlow(b, null, r, night, time);
                }
                if (SkyConfig.skyFireworks) {
                    SkyExtras.fireworks(b, null, r, night);
                }
            });
        }
        Minecraft mc = Minecraft.getInstance();
        if (SkyConfig.skySnow && mc.player != null) {
            Matrix4f moved;
            Vec3 cam = mc.player.getEyePosition(tick);
            if (SkyEffects.stale(SNOW, 16L, r, night)) {
                SkyExtras.snow(SNOW, null, night, time, tick);
                SNOW.changed();
                snowAt = cam;
            }
            if (!SNOW.drawKept(moved = new Matrix4f((Matrix4fc)m).translate((float)(SkyExtras.snowAt.x - cam.x), (float)(SkyExtras.snowAt.y - cam.y), (float)(SkyExtras.snowAt.z - cam.z)), true, 1.0f)) {
                SNOW.draw(vc, moved, LOOK_ALL, -2.0f);
            }
        }
    }

    private static int partyLevel() {
        boolean day1;
        LocalDateTime t = LocalDateTime.now();
        int mins = t.getHour() * 60 + t.getMinute();
        boolean eve = t.getMonthValue() == 12 && t.getDayOfMonth() == 31;
        boolean bl = day1 = t.getMonthValue() == 1 && t.getDayOfMonth() == 1;
        if (eve && mins >= 1438 || day1 && mins < 10) {
            return 2;
        }
        return eve && mins >= 1200 || day1 && mins < 180 ? 1 : 0;
    }

    private static void fireworksSchedule(Minecraft mc, long now) {
        int party = SkyExtras.partyLevel();
        float base = RANDOM.nextFloat() * 360.0f;
        int rockets = RANDOM.nextFloat() < (party > 0 ? 0.5f : 0.28f) ? 2 + RANDOM.nextInt(party > 0 ? 3 : 2) : 1;
        int type = RANDOM.nextInt(6);
        for (int i = 0; i < rockets; ++i) {
            SkyExtras.launch(base + (RANDOM.nextFloat() - 0.5f) * 40.0f, now + (long)i * (250L + (long)RANDOM.nextInt(250)), RANDOM.nextFloat() < 0.7f ? type : RANDOM.nextInt(6));
        }
        nextRocket = now + (switch (party) {
            case 2 -> 220 + RANDOM.nextInt(300);
            case 1 -> 700 + RANDOM.nextInt(1200);
            default -> 2600 + RANDOM.nextInt(4200);
        });
    }

    private static void launch(float az, long when, int type) {
        int n;
        if (BURSTS.size() > 14) {
            return;
        }
        Burst b = new Burst();
        b.launch = when;
        b.type = type;
        b.seed = RANDOM.nextInt(0x100000);
        float el = 24.0f + RANDOM.nextFloat() * 26.0f;
        b.to = SkyEffects.dir(az, el);
        b.from = SkyEffects.dir(az + (RANDOM.nextFloat() - 0.5f) * 6.0f, -1.0f);
        int[] pal = PALETTES[RANDOM.nextInt(PALETTES.length)];
        b.c1 = pal[0];
        b.c2 = pal[1];
        b.size = 0.11f + RANDOM.nextFloat() * 0.07f;
        switch (type) {
            case 1: {
                n = 54;
                b.life = 1.8f;
                b.gravity = 0.08f;
                break;
            }
            case 2: {
                n = 64;
                b.life = 3.4f;
                b.gravity = 0.24f;
                b.c1 = 16756800;
                b.c2 = 16773316;
                break;
            }
            case 3: {
                n = 46;
                b.life = 2.3f;
                b.gravity = 0.04f;
                b.c1 = RANDOM.nextBoolean() ? 16730762 : 16726618;
                b.c2 = 16767208;
                break;
            }
            case 4: {
                n = 84;
                b.life = 2.6f;
                b.gravity = 0.12f;
                break;
            }
            case 5: {
                n = 9;
                b.life = 2.8f;
                b.gravity = 0.2f;
                b.size *= 1.25f;
                break;
            }
            default: {
                n = 74;
                b.life = 2.0f;
                b.gravity = 0.1f;
            }
        }
        b.v = new float[n * 3];
        Vector3f view = new Vector3f((Vector3fc)b.to);
        Vector3f[] ru = SkyExtras.upright(view);
        Vector3f tilt = new Vector3f((Vector3fc)view).add((RANDOM.nextFloat() - 0.5f) * 0.9f, (RANDOM.nextFloat() - 0.5f) * 0.9f, (RANDOM.nextFloat() - 0.5f) * 0.9f).normalize();
        Vector3f[] ringBasis = SkyExtras.upright(tilt);
        for (int i = 0; i < n; ++i) {
            Vector3f v;
            switch (type) {
                case 1: {
                    double a = Math.PI * 2 * (double)i / (double)n;
                    v = new Vector3f((Vector3fc)ringBasis[0]).mul((float)Math.cos(a)).add((Vector3fc)new Vector3f((Vector3fc)ringBasis[1]).mul((float)Math.sin(a)));
                    break;
                }
                case 3: {
                    double t = Math.PI * 2 * (double)i / (double)n;
                    float x = (float)(16.0 * Math.pow(Math.sin(t), 3.0)) / 17.0f;
                    float y = (float)(13.0 * Math.cos(t) - 5.0 * Math.cos(2.0 * t) - 2.0 * Math.cos(3.0 * t) - Math.cos(4.0 * t)) / 17.0f;
                    v = new Vector3f((Vector3fc)ru[0]).mul(x).add((Vector3fc)new Vector3f((Vector3fc)ru[1]).mul(y + 0.15f));
                    break;
                }
                case 5: {
                    double a = Math.PI * 2 * (double)i / (double)n + (double)RANDOM.nextFloat() * 0.3;
                    v = new Vector3f((Vector3fc)ru[0]).mul((float)Math.cos(a)).add((Vector3fc)new Vector3f((Vector3fc)ru[1]).mul((float)Math.sin(a) * 0.8f + 0.25f)).add((Vector3fc)new Vector3f((Vector3fc)view).mul(-0.3f + RANDOM.nextFloat() * 0.6f)).normalize();
                    break;
                }
                default: {
                    v = new Vector3f((float)RANDOM.nextGaussian(), (float)RANDOM.nextGaussian(), (float)RANDOM.nextGaussian()).normalize();
                    v.mul(type == 2 ? 0.65f + RANDOM.nextFloat() * 0.3f : 0.86f + RANDOM.nextFloat() * 0.14f);
                }
            }
            b.v[i * 3] = v.x;
            b.v[i * 3 + 1] = v.y;
            b.v[i * 3 + 2] = v.z;
        }
        if (type == 5) {
            b.c1 = 16758856;
            b.c2 = 16773840;
        }
        BURSTS.add(b);
    }

    private static Vector3f spark(Burst b, int i, float t, Vector3f centre, float s) {
        float drag = b.type == 2 || b.type == 5 ? 2.2f : 3.4f;
        float d = 1.0f - (float)Math.exp(-drag * t);
        return new Vector3f(b.v[i * 3], b.v[i * 3 + 1], b.v[i * 3 + 2]).mul(s * d).add((Vector3fc)centre).sub(0.0f, s * b.gravity * t * t, 0.0f);
    }

    private static void fireworks(SkyEffects.Mesh vb, Matrix4f m, float r, float night) {
        long now = System.currentTimeMillis();
        float R = r * 0.86f;
        for (Burst b : BURSTS) {
            float since = (float)(now - b.launch) / 1000.0f;
            if (since < 0.0f) continue;
            Vector3f centre = new Vector3f((Vector3fc)b.to).mul(R);
            if (since < 1.15f) {
                SkyExtras.rocket(vb, m, b, since / 1.15f, R, r, night);
                continue;
            }
            float t = since - 1.15f;
            if (t > b.life) continue;
            float s = b.size * r;
            float life = 1.0f - t / b.life;
            float a = night * (float)Math.pow(life, 1.3);
            if (t < 0.35f) {
                float f = 1.0f - t / 0.35f;
                SkyEffects.glowDisc(vb, m, new Vector3f((Vector3fc)centre).mul(1.004f), s * (0.35f + 0.5f * f), SkyEffects.argb(night * 0.75f * f, 0xFFFFFF), SkyEffects.argb(0.0f, b.c2));
            }
            SkyEffects.glowDisc(vb, m, new Vector3f((Vector3fc)centre).mul(1.01f), s * 2.4f, SkyEffects.argb(a * 0.11f, b.c1), SkyEffects.argb(0.0f, b.c1));
            int n = b.v.length / 3;
            boolean longTrail = b.type == 2 || b.type == 5;
            int segs = longTrail ? 9 : 5;
            float step = longTrail ? 0.12f : 0.045f;
            for (int i = 0; i < n; ++i) {
                float flick = 1.0f;
                if (b.type == 4 && t > 0.55f) {
                    float f = flick = SkyExtras.hash(b.seed + i, (int)(t * 22.0f)) > 0.45f ? 1.25f : 0.08f;
                }
                if (b.type == 0 && t > b.life * 0.7f) {
                    float f = flick = SkyExtras.hash(b.seed + i, (int)(t * 14.0f)) > 0.3f ? 1.0f : 0.2f;
                }
                int head = b.type == 2 || b.type == 5 ? b.c2 : (i % 3 == 0 ? b.c2 : SkyExtras.mix(b.c2, b.c1, Math.min(1.0f, t * 1.4f)));
                Vector3f prev = SkyExtras.spark(b, i, t, centre, s);
                for (int k = 1; k <= segs; ++k) {
                    float tk = Math.max(0.0f, t - (float)k * step);
                    Vector3f p = SkyExtras.spark(b, i, tk, centre, s);
                    float f0 = 1.0f - (float)(k - 1) / (float)segs;
                    float f1 = 1.0f - (float)k / (float)segs;
                    float w = r * (longTrail ? 0.0034f : 0.0026f) * (b.type == 5 ? 1.8f : 1.0f);
                    SkyEffects.ribbon(vb, m, prev, p, w * f0, w * f1, SkyEffects.argb(a * flick * f0 * 0.85f, b.c1), SkyEffects.argb(a * flick * f1 * f1 * 0.6f, b.c1));
                    prev = p;
                    if (tk == 0.0f) break;
                }
                Vector3f tip = SkyExtras.spark(b, i, t, centre, s);
                SkyEffects.billboard(vb, m, tip, r * (b.type == 5 ? 0.007f : 0.0042f), SkyEffects.argb(a * flick, head), SkyEffects.argb(0.0f, b.c1));
                if (b.type != 5 || !(t < b.life * 0.8f)) continue;
                for (int k = 0; k < 6; ++k) {
                    float tk = Math.max(0.0f, t - (float)k * 0.18f);
                    Vector3f c = SkyExtras.spark(b, i, tk, centre, s).sub(0.0f, s * 0.05f * (float)k * (float)k * 0.1f, 0.0f);
                    float tw = SkyExtras.hash(b.seed + i * 7 + k, (int)(t * 16.0f)) > 0.5f ? 1.0f : 0.15f;
                    SkyEffects.billboard(vb, m, c, r * 0.0025f, SkyEffects.argb(a * tw * (1.0f - (float)k / 6.0f), 0xFFF0C0), SkyEffects.argb(0.0f, 16756800));
                }
            }
        }
    }

    private static void rocket(SkyEffects.Mesh vb, Matrix4f m, Burst b, float u, float R, float r, float night) {
        float uk;
        Function<Float, Vector3f> at = x -> {
            float e = 1.0f - (1.0f - x.floatValue()) * (1.0f - x.floatValue());
            Vector3f p = new Vector3f((Vector3fc)b.from).lerp((Vector3fc)b.to, e).normalize().mul(R);
            Vector3f[] ru = SkyExtras.upright(p);
            return p.add((Vector3fc)ru[0].mul((float)Math.sin(x.floatValue() * 19.0f + (float)b.seed) * r * 0.0025f));
        };
        Vector3f head = at.apply(Float.valueOf(u));
        Vector3f tail = at.apply(Float.valueOf(Math.max(0.0f, u - 0.12f)));
        SkyEffects.ribbon(vb, m, head, tail, r * 0.0022f, r * 4.0E-4f, SkyEffects.argb(night * 0.95f, 16773840), SkyEffects.argb(0.0f, 16747050));
        SkyEffects.billboard(vb, m, head, r * 0.0055f, SkyEffects.argb(night, 0xFFFFFF), SkyEffects.argb(0.0f, 16756816));
        for (int k = 1; k <= 12 && !((uk = u - (float)k * 0.03f) < 0.0f); ++k) {
            float age = (float)k * 0.035f;
            Vector3f p = at.apply(Float.valueOf(uk)).sub(0.0f, r * 0.012f * age * age * 40.0f, 0.0f);
            float tw = SkyExtras.hash(b.seed + k, (int)(u * 60.0f)) > 0.4f ? 1.0f : 0.2f;
            SkyEffects.billboard(vb, m, p, r * 0.0022f, SkyEffects.argb(night * tw * (1.0f - (float)k / 12.0f), 16767120), SkyEffects.argb(0.0f, 16742944));
        }
    }

    private static void startSleigh(long now, float look, float angle) {
        Vector3f mo;
        float mel;
        float centre = look;
        float el = 30.0f;
        boolean byMoon = false;
        if (!Float.isNaN(angle) && (mel = SkyExtras.elOf(mo = SkyExtras.moonDir(angle))) > 10.0f && mel < 68.0f) {
            centre = SkyExtras.azOf(mo);
            el = mel;
            byMoon = true;
        }
        int side = RANDOM.nextBoolean() ? 1 : -1;
        sAz0 = centre - (float)(side * 62);
        sAz1 = centre + (float)(side * 62);
        sEl0 = byMoon ? el - 6.0f : el - 5.0f;
        sEl1 = byMoon ? el : el + 5.0f;
        sleighStart = now;
    }

    private static Vector3f sleighPath(float u) {
        float az = sAz0 + (sAz1 - sAz0) * u;
        float el = sEl0 + (sEl1 - sEl0) * u + 4.0f * (float)Math.sin(Math.PI * (double)Math.max(0.0f, Math.min(1.0f, u)));
        return SkyEffects.dir(az, el);
    }

    private static float sleighFade(float u) {
        return SkyExtras.smooth(0.0f, 0.06f, u) * (1.0f - SkyExtras.smooth(0.94f, 1.0f, u));
    }

    private static Vector3f sprite(PoseStack.Pose e, VertexConsumer vc, String[] rows, Vector3f centre, Vector3f right, Vector3f up, float px, boolean mirror, float a, boolean lead) {
        int h = rows.length;
        int w = rows[0].length();
        Vector3f noseAt = null;
        boolean deer = rows[0].length() == 14;
        for (int j = 0; j < h; ++j) {
            for (int i = 0; i < w; ++i) {
                char ch = rows[j].charAt(i);
                if (ch == '.') continue;
                int body = deer ? (j <= 2 ? 13149306 : (j >= 7 ? 4861468 : 8015406)) : (j >= 9 ? 14723130 : (j == 6 ? 14723130 : 9050654));
                int col = switch (ch) {
                    case 'r' -> 13114926;
                    case 'w' -> 16051942;
                    case 's' -> 15251608;
                    case 'n' -> {
                        if (lead) {
                            yield 0xFF2A2A;
                        }
                        yield body;
                    }
                    default -> body;
                };
                float x = ((float)i - (float)w / 2.0f + 0.5f) * px * (float)(mirror ? -1 : 1);
                float y = ((float)h / 2.0f - (float)j - 0.5f) * px;
                Vector3f c = new Vector3f((Vector3fc)centre).add((Vector3fc)new Vector3f((Vector3fc)right).mul(x)).add((Vector3fc)new Vector3f((Vector3fc)up).mul(y));
                SkyExtras.pixel(e, vc, c, right, up, px * 0.52f, SkyEffects.argb(a, col));
                if (ch != 'n' || !lead) continue;
                noseAt = c;
            }
        }
        return noseAt;
    }

    private static void sleighBody(VertexConsumer vc, PoseStack.Pose e, float r, float night, float time) {
        if (sleighStart == 0L) {
            return;
        }
        float u = (float)(System.currentTimeMillis() - sleighStart) / 11500.0f;
        nose = null;
        if (u < 0.0f || u > 1.0f) {
            return;
        }
        float a = night * SkyExtras.sleighFade(u);
        float R = r * 0.9f;
        boolean mirror = sAz1 > sAz0;
        float span = Math.abs(sAz1 - sAz0);
        float px = R * 0.0105f;
        Vector3f sl = SkyExtras.sleighPath(u).mul(R);
        Vector3f[] ru = SkyExtras.upright(sl);
        Vector3f bob = new Vector3f((Vector3fc)ru[1]).mul((float)Math.sin(time * 6.0f) * px * 0.4f);
        SkyExtras.sprite(e, vc, SANTA, new Vector3f((Vector3fc)sl).add((Vector3fc)bob), ru[0], ru[1], px, mirror, a, false);
        Vector3f last = new Vector3f((Vector3fc)sl).add((Vector3fc)new Vector3f((Vector3fc)ru[0]).mul(px * 7.0f * (float)(mirror ? 1 : -1))).add((Vector3fc)new Vector3f((Vector3fc)ru[1]).mul(px * 2.0f));
        for (int k = 0; k < 3; ++k) {
            float uk = u + (12.2f + (float)k * 9.6f) / span;
            Vector3f p = SkyExtras.sleighPath(uk).mul(R);
            Vector3f[] q = SkyExtras.upright(p);
            p.add((Vector3fc)new Vector3f((Vector3fc)q[1]).mul((float)Math.sin(time * 9.0f + (float)k * 1.4f) * px * 0.7f));
            boolean legs = (int)(time * 7.0f + (float)k * 0.6f) % 2 == 0;
            Vector3f n = SkyExtras.sprite(e, vc, legs ? DEER_A : DEER_B, p, q[0], q[1], px, mirror, a, k == 2);
            if (n != null) {
                nose = n;
            }
            Vector3f chest = new Vector3f((Vector3fc)p).add((Vector3fc)new Vector3f((Vector3fc)q[0]).mul(px * 4.5f * (float)(mirror ? 1 : -1))).add((Vector3fc)new Vector3f((Vector3fc)q[1]).mul(px * 0.5f));
            Vector3f back = new Vector3f((Vector3fc)p).add((Vector3fc)new Vector3f((Vector3fc)q[0]).mul(px * 5.0f * (float)(mirror ? -1 : 1))).add((Vector3fc)new Vector3f((Vector3fc)q[1]).mul(px * 0.5f));
            SkyExtras.rein(vc, e, last, back, q[1], px * 0.22f, a);
            last = chest;
        }
    }

    private static void rein(VertexConsumer vc, PoseStack.Pose e, Vector3f from, Vector3f to, Vector3f up, float w, float a) {
        int c = SkyEffects.argb(a, 12092974);
        Vector3f d = new Vector3f((Vector3fc)up).mul(w);
        SkyExtras.solidQuad(e, vc, new Vector3f((Vector3fc)from).sub((Vector3fc)d), c, new Vector3f((Vector3fc)to).sub((Vector3fc)d), c, new Vector3f((Vector3fc)to).add((Vector3fc)d), c, new Vector3f((Vector3fc)from).add((Vector3fc)d), c);
    }

    private static void sleighGlow(SkyEffects.Mesh b, Matrix4f m, float r, float night, float time) {
        int n;
        if (sleighStart == 0L) {
            return;
        }
        long now = System.currentTimeMillis();
        float elapsed = (float)(now - sleighStart) / 1000.0f;
        float R = r * 0.9f;
        float span = Math.abs(sAz1 - sAz0);
        float back = -4.0f / span;
        int every = 40;
        int newest = (int)((now - sleighStart) / (long)every);
        for (int j = 0; j < 110 && (n = newest - j) >= 0; ++j) {
            float age;
            float ue = (float)(n * every) / 11500.0f;
            if (ue > 1.0f || (age = elapsed - (float)(n * every) / 1000.0f) > 4.2f) continue;
            Vector3f d = SkyExtras.sleighPath(ue + back);
            float az = SkyExtras.azOf(d) + (SkyExtras.hash(n, 1) - 0.5f) * 3.2f * age;
            float el = SkyExtras.elOf(d) - 0.4f - age * 0.9f - age * age * 0.35f + (SkyExtras.hash(n, 2) - 0.5f) * 1.6f * age;
            Vector3f p = SkyEffects.dir(az, el).mul(R * 1.002f);
            float life = 1.0f - age / 4.2f;
            float tw = SkyExtras.hash(n, (int)(now / 85L)) > 0.35f ? 1.0f : 0.25f;
            float fade = night * SkyExtras.sleighFade(ue) * life * life * tw;
            int c = SkyExtras.hash(n, 3) < 0.3f ? 0xFFFFFF : 16766058;
            SkyEffects.billboard(b, m, p, r * (0.0022f + 0.0022f * life), SkyEffects.argb(fade, c), SkyEffects.argb(0.0f, 16751146));
            if (n % 9 != 0) continue;
            SkyEffects.sparkle(b, m, p, r * 0.009f * life, r * 8.0E-4f, SkyEffects.argb(fade * 0.9f, 16773832));
        }
        if (nose != null) {
            float u = (float)(now - sleighStart) / 11500.0f;
            float pulse = 0.75f + 0.25f * (float)Math.sin(time * 7.0f);
            Vector3f p = new Vector3f((Vector3fc)nose).mul(0.995f);
            float a = night * SkyExtras.sleighFade(u);
            SkyEffects.glowDisc(b, m, p, r * 0.011f * pulse, SkyEffects.argb(a * 0.9f, 16730682), SkyEffects.argb(0.0f, 0xFF1A1A));
            SkyEffects.glowDisc(b, m, p, r * 0.03f * pulse, SkyEffects.argb(a * 0.25f, 16726570), SkyEffects.argb(0.0f, 0xFF1A1A));
        }
    }

    private static void snow(SkyEffects.Mesh b, Matrix4f m, float night, float time, float tick) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel world = mc.level;
        if (mc.player == null || world == null) {
            return;
        }
        if (flakes == null) {
            Random rnd = new Random(23L);
            int n = 1300;
            flakes = new float[n * 8];
            for (int i = 0; i < n; ++i) {
                SkyExtras.flakes[i * 8] = rnd.nextFloat();
                SkyExtras.flakes[i * 8 + 1] = rnd.nextFloat();
                SkyExtras.flakes[i * 8 + 2] = rnd.nextFloat();
                SkyExtras.flakes[i * 8 + 3] = 0.45f + rnd.nextFloat() * 0.7f;
                SkyExtras.flakes[i * 8 + 4] = 0.2f + rnd.nextFloat() * 0.6f;
                SkyExtras.flakes[i * 8 + 5] = 0.4f + rnd.nextFloat() * 1.1f;
                SkyExtras.flakes[i * 8 + 6] = 0.04f + (float)Math.pow(rnd.nextFloat(), 2.0) * 0.08f;
                SkyExtras.flakes[i * 8 + 7] = rnd.nextFloat() * 6.28f;
            }
        }
        Vec3 cam = mc.player.getEyePosition(tick);
        int cx = (int)Math.floor(cam.x);
        int cz = (int)Math.floor(cam.z);
        int side = 37;
        if (tops == null || cx != topsX || cz != topsZ || ++topsAge > 40) {
            if (tops == null) {
                tops = new int[side * side];
            }
            for (int dx = -18; dx <= 18; ++dx) {
                for (int dz = -18; dz <= 18; ++dz) {
                    SkyExtras.tops[(dx + 18) * side + dz + 18] = world.getHeight(Heightmap.Types.MOTION_BLOCKING, cx + dx, cz + dz);
                }
            }
            topsX = cx;
            topsZ = cz;
            topsAge = 0;
        }
        float box = 36.0f;
        for (int i = 0; i < flakes.length; i += 8) {
            float a;
            float ph = flakes[i + 7];
            double x = (double)(flakes[i] * box + SkyEffects.sin(time * flakes[i + 5] + ph) * flakes[i + 4]) + (double)time * 0.18;
            double z = flakes[i + 2] * box + SkyEffects.cos((double)(time * flakes[i + 5]) * 0.8 + (double)ph) * flakes[i + 4];
            double y = flakes[i + 1] * 30.0f - time * flakes[i + 3];
            double lx = ((x - cam.x) % (double)box + (double)box) % (double)box - 18.0;
            double lz = ((z - cam.z) % (double)box + (double)box) % (double)box - 18.0;
            double ly = ((y - cam.y) % 30.0 + 30.0) % 30.0 - 10.5;
            double hd = Math.sqrt(lx * lx + lz * lz);
            double dist = Math.sqrt(hd * hd + ly * ly);
            if (dist < 0.7) continue;
            int bx = (int)Math.floor(cam.x + lx) - cx + 18;
            int bz = (int)Math.floor(cam.z + lz) - cz + 18;
            if (bx < 0 || bz < 0 || bx >= side || bz >= side || cam.y + ly < (double)tops[bx * side + bz] || !SkyEffects.ahead((float)lx, (float)ly, (float)lz, (float)dist) || (a = night * Math.min(1.0f, (float)(dist - 0.7)) * (1.0f - SkyExtras.smooth(9.900001f, 18.0f, (float)hd))) < 0.02f) continue;
            Vector3f p = new Vector3f((float)lx, (float)ly, (float)lz);
            float size = flakes[i + 6];
            int idx = i / 8;
            SkyExtras.softDot(b, m, p, size * 1.6f, SkyEffects.argb(a, 0xF4FAFF), SkyEffects.argb(0.0f, 12575487));
            float g = SkyExtras.hash(idx, (int)(time * 6.0f + ph));
            if (!(g > 0.86f)) continue;
            float k = (g - 0.86f) / 0.14f;
            SkyEffects.sparkle(b, m, p, size * (3.0f + 4.0f * k), size * 0.35f, SkyEffects.argb(a * k, idx % 3 == 0 ? 13625599 : 0xFFFFFF));
        }
    }

    private static void softDot(SkyEffects.Mesh b, Matrix4f m, Vector3f p, float rad, int c, int edge) {
        Vector3f[] ru = SkyExtras.upright(p);
        Vector3f prev = null;
        for (int i = 0; i <= 8; ++i) {
            double a = Math.PI * 2 * (double)i / 8.0;
            float cs = SkyEffects.cos(a) * rad;
            float sn = SkyEffects.sin(a) * rad;
            Vector3f q = new Vector3f(p.x + ru[0].x * cs + ru[1].x * sn, p.y + ru[0].y * cs + ru[1].y * sn, p.z + ru[0].z * cs + ru[1].z * sn);
            if (prev != null) {
                SkyEffects.quad(b, m, p, c, prev, edge, q, edge, p, c);
            }
            prev = q;
        }
    }

    private static Vector3f[] planetBasis() {
        Vector3f right = new Vector3f((Vector3fc)PLANET).cross(1.0f, 0.0f, 0.0f).normalize();
        Vector3f up = new Vector3f((Vector3fc)right).cross((Vector3fc)PLANET).normalize();
        return new Vector3f[]{right, up};
    }

    private static void pv(SkyEffects.Mesh vc, float x, float y, float depth, int argb, int k) {
        vc.solid(pcx * depth + prx * x + pux * y, pcy * depth + pry * x + puy * y, pcz * depth + prz * x + puz * y, argb, k);
    }

    private static void pq(SkyEffects.Mesh vc, float depth, float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        SkyExtras.pv(vc, x0, y0, depth, c0, 0);
        SkyExtras.pv(vc, x1, y1, depth, c1, 1);
        SkyExtras.pv(vc, x2, y2, depth, c2, 2);
        SkyExtras.pv(vc, x3, y3, depth, c3, 3);
    }

    private static int planetColour(float x, float y) {
        float v = -x * pSt + y * pCt;
        float u = x * pCt + y * pSt;
        float rr = Math.min(1.0f, x * x + y * y);
        float z = (float)Math.sqrt(1.0f - rr);
        float lon = (float)Math.atan2(u, z) + pSpin;
        float band = (float)Math.sin((double)(v * 8.5f) + (double)0.7f * Math.sin(lon * 2.0f + v * 4.0f));
        int base = band < -0.2f ? SkyExtras.mix(BANDS[2], BANDS[0], SkyExtras.smooth(-0.75f, -0.2f, band)) : (band < 0.3f ? SkyExtras.mix(BANDS[0], BANDS[3], SkyExtras.smooth(-0.2f, 0.3f, band)) : SkyExtras.mix(BANDS[3], BANDS[1], SkyExtras.smooth(0.3f, 0.85f, band)));
        base = SkyExtras.mix(base, 13150392, SkyExtras.smooth(0.72f, 0.95f, Math.abs(v)));
        double dl = Math.IEEEremainder((double)lon - 1.0, Math.PI * 2);
        float storm = (float)(dl * dl / 0.1 + ((double)v + 0.32) * ((double)v + 0.32) / 0.012);
        base = SkyExtras.mix(base, 14176314, (1.0f - SkyExtras.smooth(0.55f, 1.15f, storm)) * SkyExtras.smooth(0.02f, 0.2f, z));
        float lam = x * pLx + y * pLy + z * pLz;
        float sh = (0.18f + 1.2f * SkyExtras.smooth(-0.15f, 1.0f, lam)) * (0.76f + 0.24f * z);
        return SkyExtras.shade(base, sh *= 1.0f - 0.45f * (1.0f - SkyExtras.smooth(0.03f, 0.08f, Math.abs(v + 0.12f))) * SkyExtras.smooth(-0.75f, -0.45f, u));
    }

    private static int ringColour(float rho, float u, float v, boolean front, float a) {
        float dens = SkyExtras.smooth(1.29f, 1.39f, rho) * (1.0f - SkyExtras.smooth(2.06f, 2.17f, rho));
        dens *= 0.42f + 0.58f * SkyExtras.smooth(1.45f, 1.56f, rho);
        dens *= 1.0f - 0.95f * SkyExtras.smooth(1.64f, 1.665f, rho) * (1.0f - SkyExtras.smooth(1.715f, 1.74f, rho));
        dens *= 0.78f + 0.22f * (float)Math.sin(rho * 83.0f + 1.3f);
        float lit = 0.74f + 0.26f * (float)Math.sin(rho * 31.0f);
        if (!front) {
            lit *= 1.0f - 0.6f * SkyExtras.smooth(0.0f, 0.3f, u) * (1.0f - SkyExtras.smooth(0.32f, 0.55f, Math.abs(v)));
        }
        int col = SkyExtras.mix(11837624, 15390392, SkyExtras.smooth(1.35f, 1.85f, rho));
        return SkyEffects.argb(a * 0.95f * dens, SkyExtras.shade(col, lit));
    }

    private static void ringHalf(SkyEffects.Mesh vc, float a, boolean front, float depth) {
        float r0 = 1.28f;
        float r1 = 2.18f;
        int from = front ? 0 : 60;
        int to = front ? 60 : 120;
        for (int k = 0; k < 44; ++k) {
            float ra = r0 + (r1 - r0) * (float)k / 44.0f;
            float rb = r0 + (r1 - r0) * (float)(k + 1) / 44.0f;
            for (int j = from; j < to; ++j) {
                int cd;
                int cc;
                int cb;
                float ua = ra * R_COS[j];
                float va = 0.27f * ra * R_SIN[j];
                float ub = rb * R_COS[j];
                float vb = 0.27f * rb * R_SIN[j];
                float uc = rb * R_COS[j + 1];
                float vc2 = 0.27f * rb * R_SIN[j + 1];
                float ud = ra * R_COS[j + 1];
                float vd = 0.27f * ra * R_SIN[j + 1];
                int ca = SkyExtras.ringColour(ra, ua, va, front, a);
                if ((ca | (cb = SkyExtras.ringColour(rb, ub, vb, front, a)) | (cc = SkyExtras.ringColour(rb, uc, vc2, front, a)) | (cd = SkyExtras.ringColour(ra, ud, vd, front, a))) >>> 24 < 20) continue;
                SkyExtras.pq(vc, depth, ua * pCt - va * pSt, ua * pSt + va * pCt, ca, ub * pCt - vb * pSt, ub * pSt + vb * pCt, cb, uc * pCt - vc2 * pSt, uc * pSt + vc2 * pCt, cc, ud * pCt - vd * pSt, ud * pSt + vd * pCt, cd);
            }
        }
    }

    private static void moonDisc(SkyEffects.Mesh vc, float mX, float mY, float a, float depth) {
        float rad = 0.17f;
        int segs = 28;
        float[] ss = new float[]{0.0f, 0.55f, 0.85f, 1.0f};
        for (int k = 0; k < ss.length - 1; ++k) {
            for (int j = 0; j < segs; ++j) {
                float c0 = (float)Math.cos(Math.PI * 2 * (double)j / (double)segs);
                float s0 = (float)Math.sin(Math.PI * 2 * (double)j / (double)segs);
                float c1 = (float)Math.cos(Math.PI * 2 * (double)(j + 1) / (double)segs);
                float s1 = (float)Math.sin(Math.PI * 2 * (double)(j + 1) / (double)segs);
                float sa = ss[k];
                float sb = ss[k + 1];
                SkyExtras.pq(vc, depth, mX + c0 * sa * rad, mY + s0 * sa * rad, SkyExtras.moonColour(c0 * sa, s0 * sa, a), mX + c0 * sb * rad, mY + s0 * sb * rad, SkyExtras.moonColour(c0 * sb, s0 * sb, a), mX + c1 * sb * rad, mY + s1 * sb * rad, SkyExtras.moonColour(c1 * sb, s1 * sb, a), mX + c1 * sa * rad, mY + s1 * sa * rad, SkyExtras.moonColour(c1 * sa, s1 * sa, a));
            }
        }
    }

    private static int moonColour(float x, float y, float a) {
        float z = (float)Math.sqrt(Math.max(0.0f, 1.0f - x * x - y * y));
        float lam = x * pLx + y * pLy + z * pLz;
        return SkyEffects.argb(a, SkyExtras.shade(13157584, 0.16f + 0.84f * SkyExtras.smooth(-0.1f, 1.0f, lam)));
    }

    private static void planetBody(SkyEffects.Mesh vc, float r, float night, float time) {
        int k;
        boolean moonFront;
        float a = Math.min(1.0f, night * night * 1.6f);
        if (a < 0.02f) {
            return;
        }
        Vector3f[] ru = SkyExtras.planetBasis();
        float D = r * 0.19f;
        pcx = SkyExtras.PLANET.x * r;
        pcy = SkyExtras.PLANET.y * r;
        pcz = SkyExtras.PLANET.z * r;
        prx = ru[0].x * D;
        pry = ru[0].y * D;
        prz = ru[0].z * D;
        pux = ru[1].x * D;
        puy = ru[1].y * D;
        puz = ru[1].z * D;
        pCt = (float)Math.cos(-0.38f);
        pSt = (float)Math.sin(-0.38f);
        pSpin = time * 0.05f;
        float lx = -0.62f;
        float ly = 0.4f;
        float lz = 0.67f;
        float ll = (float)Math.sqrt(lx * lx + ly * ly + lz * lz);
        pLx = lx / ll;
        pLy = ly / ll;
        pLz = lz / ll;
        float phi = time * 0.16f;
        float mu = (float)Math.cos(phi) * 2.65f;
        float mv = (float)Math.sin(phi) * 0.6f;
        float mX = mu * pCt - mv * pSt;
        float mY = mu * pSt + mv * pCt;
        boolean bl = moonFront = Math.sin(phi) > 0.0;
        if (!moonFront) {
            SkyExtras.moonDisc(vc, mX, mY, a, 0.996f);
        }
        SkyExtras.ringHalf(vc, a, false, 0.995f);
        for (k = 0; k <= 34; ++k) {
            float s = (float)Math.sin(1.5707963267948966 * (double)k / 34.0);
            for (int j = 0; j < 96; ++j) {
                SkyExtras.P_COL[k * 96 + j] = SkyEffects.argb(a, SkyExtras.planetColour(s * P_COS[j], s * P_SIN[j]));
            }
        }
        for (k = 0; k < 34; ++k) {
            float sa = (float)Math.sin(1.5707963267948966 * (double)k / 34.0);
            float sb = (float)Math.sin(1.5707963267948966 * (double)(k + 1) / 34.0);
            for (int j = 0; j < 96; ++j) {
                int j1 = (j + 1) % 96;
                SkyExtras.pq(vc, 0.99f, sa * P_COS[j], sa * P_SIN[j], P_COL[k * 96 + j], sb * P_COS[j], sb * P_SIN[j], P_COL[(k + 1) * 96 + j], sb * P_COS[j + 1], sb * P_SIN[j + 1], P_COL[(k + 1) * 96 + j1], sa * P_COS[j + 1], sa * P_SIN[j + 1], P_COL[k * 96 + j1]);
            }
        }
        for (int j = 0; j < 96; ++j) {
            int j1 = (j + 1) % 96;
            int c0 = P_COL[3264 + j];
            int c1 = P_COL[3264 + j1];
            float o = 1.018f;
            SkyExtras.pq(vc, 0.99f, P_COS[j], P_SIN[j], c0, o * P_COS[j], o * P_SIN[j], c0 & 0xFFFFFF, o * P_COS[j + 1], o * P_SIN[j + 1], c1 & 0xFFFFFF, P_COS[j + 1], P_SIN[j + 1], c1);
        }
        SkyExtras.ringHalf(vc, a, true, 0.985f);
        if (moonFront) {
            SkyExtras.moonDisc(vc, mX, mY, a, 0.982f);
        }
    }

    private static void planetGlow(SkyEffects.Mesh b, Matrix4f stars, float r, float night, float time) {
        float a = night * night;
        Vector3f[] ru = SkyExtras.planetBasis();
        float D = r * 0.19f;
        SkyEffects.glowDisc(b, stars, new Vector3f((Vector3fc)PLANET).mul(r * 0.998f), D * 1.5f, SkyEffects.argb(a * 0.14f, 16751216), SkyEffects.argb(0.0f, 13130378));
        SkyEffects.glowDisc(b, stars, new Vector3f((Vector3fc)PLANET).mul(r * 0.998f), D * 3.2f, SkyEffects.argb(a * 0.05f, 13134490), SkyEffects.argb(0.0f, 6961864));
        float ct = (float)Math.cos(-0.38f);
        float st = (float)Math.sin(-0.38f);
        for (int k = 0; k < 28; ++k) {
            float tw;
            float phi = (float)k * 6.2832f / 28.0f + time * 0.05f * (1.0f + (float)(k % 3) * 0.35f);
            float rho = 1.38f + 0.72f * SkyExtras.hash(k, 3);
            float u = (float)Math.cos(phi) * rho;
            float v = (float)Math.sin(phi) * rho * 0.27f;
            float x = u * ct - v * st;
            float y = u * st + v * ct;
            if (v < 0.0f && x * x + y * y < 1.05f || (tw = SkyExtras.hash(k, (int)(time * 5.0f + (float)k))) < 0.55f) continue;
            Vector3f p = new Vector3f((Vector3fc)PLANET).mul(r * 0.98f).add((Vector3fc)new Vector3f((Vector3fc)ru[0]).mul(x * D)).add((Vector3fc)new Vector3f((Vector3fc)ru[1]).mul(y * D));
            float k2 = (tw - 0.55f) / 0.45f;
            SkyEffects.sparkle(b, stars, p, r * 0.008f * k2, r * 7.0E-4f, SkyEffects.argb(a * k2, 16774368));
        }
    }

    private static float vnoise(float x, float y, int seed) {
        int xi = (int)Math.floor(x);
        int yi = (int)Math.floor(y);
        float fx = x - (float)xi;
        float fy = y - (float)yi;
        fx = fx * fx * (3.0f - 2.0f * fx);
        fy = fy * fy * (3.0f - 2.0f * fy);
        int sx = xi + seed * 1013;
        float n00 = SkyExtras.hash(sx, yi);
        float n10 = SkyExtras.hash(sx + 1, yi);
        float n01 = SkyExtras.hash(sx, yi + 1);
        float n11 = SkyExtras.hash(sx + 1, yi + 1);
        return n00 + (n10 - n00) * fx + (n01 + (n11 - n01) * fx - (n00 + (n10 - n00) * fx)) * fy;
    }

    private static float fbm(float x, float y, int seed, int octaves) {
        float sum = 0.0f;
        float amp = 0.5f;
        float norm = 0.0f;
        for (int o = 0; o < octaves; ++o) {
            sum += SkyExtras.vnoise(x, y, seed + o * 7) * amp;
            norm += amp;
            amp *= 0.5f;
            x *= 2.03f;
            y *= 2.03f;
        }
        return sum / norm;
    }

    private static float nebMid(float A) {
        return 6.0f * (float)Math.sin(A / 22.0f) + 3.0f * (float)Math.sin(A / 9.0f + 1.0f);
    }

    private static Vector3f nebAt(Vector3f along, Vector3f across, float A, float C, Vector3f out) {
        double a = Math.toRadians(A);
        double c = Math.toRadians(C);
        float ca = (float)Math.cos(a);
        float sa = (float)Math.sin(a);
        float cc = (float)Math.cos(c);
        float sc = (float)Math.sin(c);
        return out.set(SkyExtras.NEB.x * ca * cc + along.x * sa * cc + across.x * sc, SkyExtras.NEB.y * ca * cc + along.y * sa * cc + across.y * sc, SkyExtras.NEB.z * ca * cc + along.z * sa * cc + across.z * sc);
    }

    private static void nebulaField(Vector3f along, Vector3f across) {
        int n = 5453;
        nebRgb = new int[n];
        nebAlpha = new float[n];
        nebPhase = new float[n];
        nebDir = new Vector3f[n];
        nebPos = new Vector3f[n];
        for (int jc = 0; jc <= 40; ++jc) {
            for (int ja = 0; ja <= 132; ++ja) {
                float A = -110.0f + 220.0f * (float)ja / 132.0f;
                float C = -34.0f + 68.0f * (float)jc / 40.0f;
                float off = C - SkyExtras.nebMid(A);
                float n1 = SkyExtras.fbm(A * 0.045f, C * 0.08f, 1, 4);
                float n2 = SkyExtras.fbm(A * 0.1f + 5.0f, C * 0.14f, 2, 3);
                float width = 7.5f + 5.0f * SkyExtras.fbm(A * 0.03f + 9.0f, 0.0f, 6, 2) + 4.0f * (float)Math.exp(-(A / 40.0f) * (A / 40.0f));
                float core = (float)Math.exp(-(off / width) * (off / width));
                float halo = (float)Math.exp(-(off / (width * 2.0f)) * (off / (width * 2.0f)));
                float ends = (1.0f - SkyExtras.smooth(68.0f, 108.0f, Math.abs(A))) * (1.0f - SkyExtras.smooth(21.0f, 33.0f, Math.abs(C)));
                float clouds = SkyExtras.smooth(0.25f, 0.8f, n1 * 0.7f + n2 * 0.4f);
                float roff = (off - 1.5f * (float)Math.sin(A / 15.0f)) / (1.6f + 1.6f * n2);
                float rift = (float)Math.exp(-roff * roff) * SkyExtras.smooth(0.42f, 0.68f, SkyExtras.fbm(A * 0.05f + 30.0f, C * 0.05f, 7, 3));
                float dens = ends * (core * (0.3f + 0.9f * clouds) + halo * 0.32f * (0.5f + 0.5f * n1)) * (1.0f - 0.72f * rift);
                float knots = ends * core * SkyExtras.smooth(0.7f, 0.9f, SkyExtras.fbm(A * 0.12f + 40.0f, C * 0.2f, 5, 3)) * (1.0f - rift);
                float heart = (float)Math.exp(-(A * A / 220.0f + off * off / 40.0f));
                int col = SkyExtras.mix(5913292, 10111216, SkyExtras.smooth(0.15f, 0.7f, core * clouds));
                col = SkyExtras.mix(col, 15751880, SkyExtras.smooth(-2.0f, 8.0f, off) * (0.35f + 0.65f * n2) * core);
                col = SkyExtras.mix(col, 4875007, SkyExtras.smooth(2.0f, -9.0f, off) * (0.3f + 0.5f * (1.0f - n2)));
                col = SkyExtras.mix(col, 16747224, knots);
                col = SkyExtras.mix(col, 0xFFD2F2, heart * 0.7f);
                int i = jc * 133 + ja;
                SkyExtras.nebRgb[i] = col;
                SkyExtras.nebAlpha[i] = Math.min(1.0f, dens * 1.1f + knots * 0.5f + heart * 0.3f);
                SkyExtras.nebPhase[i] = n2 * 9.0f;
                SkyExtras.nebDir[i] = SkyExtras.nebAt(along, across, A, C, new Vector3f());
                SkyExtras.nebPos[i] = new Vector3f();
            }
        }
    }

    private static void nebula(SkyEffects.Mesh b, Matrix4f stars, float r, float night, float time) {
        Vector3f e1 = new Vector3f((Vector3fc)NEB).cross(1.0f, 0.0f, 0.0f).normalize();
        Vector3f e2 = new Vector3f((Vector3fc)NEB).cross((Vector3fc)e1).normalize();
        Vector3f along = new Vector3f((Vector3fc)e1).mul(0.87f).add((Vector3fc)new Vector3f((Vector3fc)e2).mul(0.5f)).normalize();
        Vector3f across = new Vector3f((Vector3fc)NEB).cross((Vector3fc)along).normalize();
        if (nebRgb == null) {
            SkyExtras.nebulaField(along, across);
            Random rnd = new Random(77L);
            nebStars = new float[420][];
            for (int i = 0; i < nebStars.length; ++i) {
                float A = (float)Math.max(-95.0, Math.min(95.0, rnd.nextGaussian() * 42.0));
                float C = (float)rnd.nextGaussian() * 6.5f + SkyExtras.nebMid(A);
                SkyExtras.nebStars[i] = new float[]{A, C, rnd.nextFloat(), rnd.nextFloat() * 6.28f, 1.0f + rnd.nextFloat() * 2.5f};
            }
        }
        float a = night * night;
        float R = r * 0.985f;
        if (R != nebR) {
            nebR = R;
            for (int i = 0; i < nebDir.length; ++i) {
                nebPos[i].set((Vector3fc)nebDir[i]).mul(R);
            }
        }
        int w = 133;
        float[] al = new float[nebAlpha.length];
        for (int i = 0; i < al.length; ++i) {
            al[i] = a * nebAlpha[i] * (0.82f + 0.18f * (float)Math.sin(time * 0.21f + nebPhase[i]));
        }
        for (int jc = 0; jc < 40; ++jc) {
            for (int ja = 0; ja < 132; ++ja) {
                int i0 = jc * w + ja;
                int i1 = i0 + 1;
                int i2 = i0 + w + 1;
                int i3 = i0 + w;
                if (al[i0] + al[i1] + al[i2] + al[i3] < 0.012f) continue;
                SkyEffects.quad(b, stars, nebPos[i0], SkyEffects.argb(al[i0], nebRgb[i0]), nebPos[i1], SkyEffects.argb(al[i1], nebRgb[i1]), nebPos[i2], SkyEffects.argb(al[i2], nebRgb[i2]), nebPos[i3], SkyEffects.argb(al[i3], nebRgb[i3]));
            }
        }
        float beat = 0.8f + 0.2f * (float)Math.sin(time * 0.5f);
        SkyEffects.glowDisc(b, stars, new Vector3f((Vector3fc)NEB).mul(R * 0.999f), R * 0.09f, SkyEffects.argb(a * 0.2f * beat, 16763120), SkyEffects.argb(0.0f, 13130472));
        SkyEffects.glowDisc(b, stars, new Vector3f((Vector3fc)NEB).mul(R * 0.999f), R * 0.028f, SkyEffects.argb(a * 0.38f * beat, 0xFFFFFF), SkyEffects.argb(0.0f, 16759024));
        Vector3f p = new Vector3f();
        for (int i = 0; i < nebStars.length; ++i) {
            float[] s = nebStars[i];
            SkyExtras.nebAt(along, across, s[0], s[1], p).mul(R * 0.997f);
            float tw = 0.5f + 0.5f * (float)Math.sin(time * s[4] + s[3]);
            float k = a * (0.35f + 0.65f * tw) * (0.4f + 0.6f * s[2]);
            int c = s[2] < 0.25f ? 16765172 : (s[2] < 0.5f ? 13623551 : 0xFFFFFF);
            SkyEffects.billboard(b, stars, p, r * (0.0014f + 0.0018f * s[2]), SkyEffects.argb(k, c), SkyEffects.argb(0.0f, c));
            if (i >= 10) continue;
            SkyEffects.sparkle(b, stars, p, r * (0.012f + 0.01f * tw), r * 8.0E-4f, SkyEffects.argb(a * (0.6f + 0.4f * tw), 14478335));
            SkyEffects.glowDisc(b, stars, p, r * 0.012f, SkyEffects.argb(a * 0.3f, 12572927), SkyEffects.argb(0.0f, 6982399));
        }
    }

    private static Lantern newLantern(long born, float az, float el, float wind) {
        Lantern l = new Lantern();
        l.born = born;
        l.az = az;
        l.el = el;
        l.dist = 0.5f + RANDOM.nextFloat() * 0.45f;
        l.size = (0.5f + RANDOM.nextFloat() * 0.22f) / l.dist;
        l.rise = (0.42f + RANDOM.nextFloat() * 0.3f) * (0.75f / l.dist);
        l.wind = wind * (0.8f + RANDOM.nextFloat() * 0.4f);
        l.ph = RANDOM.nextFloat() * 6.28f;
        return l;
    }

    private static void seedLanterns(long now) {
        float wind = (float)(RANDOM.nextBoolean() ? 1 : -1) * (0.1f + RANDOM.nextFloat() * 0.12f);
        float centre = RANDOM.nextFloat() * 360.0f;
        for (int i = 0; i < 22; ++i) {
            float age = 5.0f + RANDOM.nextFloat() * 50.0f;
            Lantern l = SkyExtras.newLantern(0L, centre + (float)RANDOM.nextGaussian() * 50.0f, 0.0f, wind);
            l.born = now - (long)(age * 1000.0f);
            l.el = 4.0f + RANDOM.nextFloat() * 40.0f - l.rise * age;
            LANTERNS.add(l);
        }
    }

    private static void lanternGroup(long now, float centre, boolean preview) {
        float wind = (float)(RANDOM.nextBoolean() ? 1 : -1) * (0.1f + RANDOM.nextFloat() * 0.14f);
        int n = 10 + RANDOM.nextInt(7);
        for (int i = 0; i < n && LANTERNS.size() < 80; ++i) {
            long born = now + (long)(RANDOM.nextFloat() * (float)(preview ? 2500 : 8000));
            float el = preview ? 4.0f + RANDOM.nextFloat() * 18.0f : -5.0f + RANDOM.nextFloat() * 5.0f;
            LANTERNS.add(SkyExtras.newLantern(born, centre + (float)RANDOM.nextGaussian() * (float)(preview ? 20 : 14), el, wind));
        }
    }

    private static float[] lanternAt(Lantern l, long now) {
        float t = (float)(now - l.born) / 1000.0f;
        if (t < 0.0f) {
            return null;
        }
        float el = l.el + l.rise * t;
        float az = l.az + l.wind * t + 0.6f * (float)Math.sin(t * 0.33f + l.ph);
        float fade = Math.min(1.0f, t / 2.5f) * (1.0f - SkyExtras.smooth(48.0f, 62.0f, el));
        if (fade <= 0.01f) {
            return null;
        }
        float flick = 0.84f + 0.16f * (float)(Math.sin(t * 11.0f + l.ph * 3.0f) * Math.sin((double)t * 5.3 + (double)l.ph));
        float sway = 0.07f * (float)Math.sin(t * 0.9f + l.ph);
        return new float[]{az, el, fade, flick, sway};
    }

    private static void lanternBodies(VertexConsumer vc, PoseStack.Pose e, float r, float night) {
        long now = System.currentTimeMillis();
        for (Lantern l : LANTERNS) {
            float[] s = SkyExtras.lanternAt(l, now);
            if (s == null) continue;
            float R = r * l.dist;
            Vector3f p = SkyEffects.dir(s[0], s[1]).mul(R);
            Vector3f[] ru = SkyExtras.upright(p);
            Vector3f right = new Vector3f((Vector3fc)ru[0]).mul((float)Math.cos(s[4])).add((Vector3fc)new Vector3f((Vector3fc)ru[1]).mul((float)Math.sin(s[4])));
            Vector3f up = new Vector3f((Vector3fc)ru[1]).mul((float)Math.cos(s[4])).sub((Vector3fc)new Vector3f((Vector3fc)ru[0]).mul((float)Math.sin(s[4])));
            float w = R * (float)Math.tan(Math.toRadians(l.size));
            float a = night * s[2];
            float f = s[3];
            int top = SkyEffects.argb(a, SkyExtras.shade(11026458, 0.9f + 0.1f * f));
            int bot = SkyEffects.argb(a, SkyExtras.shade(16760418, f));
            Vector3f bl = new Vector3f((Vector3fc)p).sub((Vector3fc)new Vector3f((Vector3fc)right).mul(w * 0.72f)).sub((Vector3fc)new Vector3f((Vector3fc)up).mul(w * 1.2f));
            Vector3f br = new Vector3f((Vector3fc)p).add((Vector3fc)new Vector3f((Vector3fc)right).mul(w * 0.72f)).sub((Vector3fc)new Vector3f((Vector3fc)up).mul(w * 1.2f));
            Vector3f tr = new Vector3f((Vector3fc)p).add((Vector3fc)new Vector3f((Vector3fc)right).mul(w)).add((Vector3fc)new Vector3f((Vector3fc)up).mul(w * 1.2f));
            Vector3f tl = new Vector3f((Vector3fc)p).sub((Vector3fc)new Vector3f((Vector3fc)right).mul(w)).add((Vector3fc)new Vector3f((Vector3fc)up).mul(w * 1.2f));
            SkyExtras.solidQuad(e, vc, bl, bot, br, bot, tr, top, tl, top);
            Vector3f q = new Vector3f((Vector3fc)p).mul(0.997f);
            int core = SkyEffects.argb(a * f * 0.9f, 16773832);
            int fadeTop = SkyEffects.argb(0.0f, 16756832);
            SkyExtras.solidQuad(e, vc, new Vector3f((Vector3fc)q).sub((Vector3fc)new Vector3f((Vector3fc)right).mul(w * 0.42f)).sub((Vector3fc)new Vector3f((Vector3fc)up).mul(w * 1.05f)), core, new Vector3f((Vector3fc)q).add((Vector3fc)new Vector3f((Vector3fc)right).mul(w * 0.42f)).sub((Vector3fc)new Vector3f((Vector3fc)up).mul(w * 1.05f)), core, new Vector3f((Vector3fc)q).add((Vector3fc)new Vector3f((Vector3fc)right).mul(w * 0.6f)).add((Vector3fc)new Vector3f((Vector3fc)up).mul(w * 0.4f)), fadeTop, new Vector3f((Vector3fc)q).sub((Vector3fc)new Vector3f((Vector3fc)right).mul(w * 0.6f)).add((Vector3fc)new Vector3f((Vector3fc)up).mul(w * 0.4f)), fadeTop);
        }
    }

    private static void lanternGlow(SkyEffects.Mesh b, Matrix4f m, float r, float night) {
        long now = System.currentTimeMillis();
        for (Lantern l : LANTERNS) {
            float[] s = SkyExtras.lanternAt(l, now);
            if (s == null) continue;
            float R = r * l.dist;
            Vector3f p = SkyEffects.dir(s[0], s[1]).mul(R * 0.995f);
            Vector3f[] ru = SkyExtras.upright(p);
            float w = R * (float)Math.tan(Math.toRadians(l.size));
            float a = night * s[2];
            SkyEffects.glowDisc(b, m, p, w * 3.4f, SkyEffects.argb(a * 0.2f * s[3], 16751162), SkyEffects.argb(0.0f, 16738842));
            Vector3f flame = new Vector3f((Vector3fc)p).sub((Vector3fc)new Vector3f((Vector3fc)ru[1]).mul(w * 0.95f));
            SkyEffects.billboard(b, m, flame, w * 0.45f, SkyEffects.argb(a * s[3], 16774872), SkyEffects.argb(0.0f, 16752704));
        }
    }

    private static Vector3f onRing(Vector3f mo, Vector3f e1, Vector3f e2, float theta, double phi) {
        double t = Math.toRadians(theta);
        return new Vector3f((Vector3fc)mo).mul((float)Math.cos(t)).add((Vector3fc)new Vector3f((Vector3fc)e1).mul((float)(Math.cos(phi) * Math.sin(t)))).add((Vector3fc)new Vector3f((Vector3fc)e2).mul((float)(Math.sin(phi) * Math.sin(t))));
    }

    private static void halo(SkyEffects.Mesh b, Matrix4f m, float r, float angle, float night, float time) {
        double phi;
        Vector3f mo = SkyExtras.moonDir(angle);
        if (mo.y < -0.4f) {
            return;
        }
        Vector3f e1 = new Vector3f((Vector3fc)mo).cross(0.0f, 1.0f, 0.0f);
        if (e1.lengthSquared() < 1.0E-4f) {
            e1.set(1.0f, 0.0f, 0.0f);
        }
        e1.normalize();
        Vector3f e2 = new Vector3f((Vector3fc)e1).cross((Vector3fc)mo).normalize();
        float R = r * 0.97f;
        float a = night * (0.85f + 0.15f * (float)Math.sin(time * 0.45f));
        int seg = 128;
        Vector3f[] last = null;
        float lastK = 0.0f;
        for (int s = 0; s <= seg; ++s) {
            int j;
            phi = Math.PI * 2 * (double)s / (double)seg;
            double top = Math.IEEEremainder(phi - 1.5707963267948966, Math.PI * 2);
            double sides = Math.min(Math.abs(Math.IEEEremainder(phi, Math.PI * 2)), Math.abs(Math.IEEEremainder(phi - Math.PI, Math.PI * 2)));
            float k = 0.75f + 0.15f * (float)Math.sin(phi * 2.0 + (double)(time * 0.12f)) + 0.1f * (float)Math.sin(phi * 5.0 - (double)(time * 0.21f)) + 0.35f * (float)Math.exp(-top * top * 5.0) + 0.3f * (float)Math.exp(-sides * sides * 14.0);
            Vector3f[] pts = new Vector3f[HALO_R.length];
            for (j = 0; j < HALO_R.length; ++j) {
                pts[j] = SkyExtras.onRing(mo, e1, e2, HALO_R[j], phi).mul(R);
            }
            if (last != null) {
                for (j = 0; j < HALO_R.length - 1; ++j) {
                    SkyEffects.quad(b, m, last[j], SkyEffects.argb(a * HALO_A[j] * lastK, HALO_C[j]), pts[j], SkyEffects.argb(a * HALO_A[j] * k, HALO_C[j]), pts[j + 1], SkyEffects.argb(a * HALO_A[j + 1] * k, HALO_C[j + 1]), last[j + 1], SkyEffects.argb(a * HALO_A[j + 1] * lastK, HALO_C[j + 1]));
                }
            }
            last = pts;
            lastK = k;
        }
        for (int side = 0; side < 2; ++side) {
            phi = (double)side * Math.PI;
            float[] th = new float[]{21.9f, 22.7f, 23.6f, 24.8f};
            int[] cols = new int[]{16734778, 16769162, 10143999, 8030975};
            for (int j = 0; j < th.length; ++j) {
                SkyEffects.glowDisc(b, m, SkyExtras.onRing(mo, e1, e2, th[j], phi).mul(R * 0.999f), r * 0.022f, SkyEffects.argb(a * 0.16f, cols[j]), SkyEffects.argb(0.0f, cols[j]));
            }
            SkyEffects.glowDisc(b, m, SkyExtras.onRing(mo, e1, e2, 22.6f, phi).mul(R * 0.998f), r * 0.009f, SkyEffects.argb(a * 0.45f, 0xFFFFFF), SkyEffects.argb(0.0f, 0xFFF0D0));
        }
        for (int k = 0; k < 60; ++k) {
            phi = (double)SkyExtras.hash(k, 1) * Math.PI * 2.0 + (double)(time * 0.01f);
            float th = 21.4f + SkyExtras.hash(k, 2) * 2.6f;
            float tw = SkyExtras.hash(k, (int)(time * 6.0f + (float)k * 0.37f));
            if (tw < 0.72f) continue;
            float g = (tw - 0.72f) / 0.28f;
            Vector3f p = SkyExtras.onRing(mo, e1, e2, th, phi).mul(R * 0.997f);
            SkyEffects.sparkle(b, m, p, r * 0.008f * g, r * 7.0E-4f, SkyEffects.argb(a * g, 0xFFFFFF));
        }
        Vector3f c = new Vector3f((Vector3fc)mo).mul(R * 1.0f);
        SkyEffects.glowDisc(b, m, c, r * 0.24f, SkyEffects.argb(a * 0.1f, 13162751), SkyEffects.argb(0.0f, 5925560));
        SkyEffects.glowDisc(b, m, c, r * 0.1f, SkyEffects.argb(a * 0.13f, 15266047), SkyEffects.argb(0.0f, 9085160));
        SkyEffects.glowDisc(b, m, c, r * 0.05f, SkyEffects.argb(a * 0.1f, 16769228), SkyEffects.argb(0.0f, 13154559));
    }

    static {
        int j;
        RANDOM = new Random();
        NEBULA = new SkyEffects.Mesh();
        PLANET_GLOW = new SkyEffects.Mesh();
        PLANET_BODY = new SkyEffects.Mesh();
        HALO = new SkyEffects.Mesh();
        MOVING = new SkyEffects.Mesh();
        SNOW = new SkyEffects.Mesh();
        LOOK_ALL = new Vector3f(0.0f, 1.0f, 0.0f);
        snowAt = Vec3.ZERO;
        PALETTES = new int[][]{{16726618, 16762064}, {3848447, 15005439}, {16762938, 16774344}, {7012186, 14745556}, {13130495, 16046335}, {16742954, 16770216}, {0xFFFFFF, 10148095}, {16730832, 16769270}};
        BURSTS = new ArrayList<Burst>();
        SANTA = new String[]{"......rr........", ".....rrrw.......", ".....wss........", "....rrrrr.....##", "#...rrwrrr...###", "##..rrrrrr..####", "################", ".##############.", "..############..", "#..............#", ".##############."};
        DEER_A = new String[]{"#.#...........", ".#.#..........", "..##..........", "n###..........", "..############", "...###########", "...##########.", "...#.#....#.#.", "..#...#..#...#"};
        DEER_B = new String[]{"#.#...........", ".#.#..........", "..##..........", "n###..........", "..############", "...###########", "...##########.", "....##....##..", "....#......#.."};
        topsX = Integer.MIN_VALUE;
        PLANET = new Vector3f(0.709f, -0.574f, 0.41f).normalize();
        BANDS = new int[]{15911840, 14717016, 11033194, 16312012};
        P_COS = new float[97];
        P_SIN = new float[97];
        R_COS = new float[121];
        R_SIN = new float[121];
        P_COL = new int[3360];
        for (j = 0; j <= 96; ++j) {
            SkyExtras.P_COS[j] = (float)Math.cos(Math.PI * 2 * (double)j / 96.0);
            SkyExtras.P_SIN[j] = (float)Math.sin(Math.PI * 2 * (double)j / 96.0);
        }
        for (j = 0; j <= 120; ++j) {
            SkyExtras.R_COS[j] = (float)Math.cos(Math.PI * 2 * (double)j / 120.0);
            SkyExtras.R_SIN[j] = (float)Math.sin(Math.PI * 2 * (double)j / 120.0);
        }
        NEB = new Vector3f(0.22f, -0.766f, -0.604f).normalize();
        NEB_COLS = new int[]{9059048, 15219368, 3828479, 3856639};
        nebR = -1.0f;
        LANTERNS = new ArrayList<Lantern>();
        HALO_R = new float[]{20.6f, 21.5f, 22.3f, 23.7f, 26.2f, 30.0f};
        HALO_C = new int[]{10502186, 15235658, 16184042, 12112127, 6982376, 3824344};
        HALO_A = new float[]{0.0f, 0.15f, 0.21f, 0.08f, 0.018f, 0.0f};
    }

    private static final class Burst {
        long launch;
        Vector3f from;
        Vector3f to;
        int type;
        int c1;
        int c2;
        float size;
        float life;
        float gravity;
        float[] v;
        int seed;

        private Burst() {
        }
    }

    private static final class Lantern {
        long born;
        float az;
        float el;
        float dist;
        float size;
        float rise;
        float wind;
        float ph;

        private Lantern() {
        }
    }
}
