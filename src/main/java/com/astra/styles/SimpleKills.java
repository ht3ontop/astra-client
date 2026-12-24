package com.astra.styles;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class SimpleKills {
    private static final float TAU = (float)Math.PI * 2;
    private static final float[][] BLACK_GLOW = new float[][]{{1.9f, 0.6f}, {3.2f, 0.25f}};
    private static final float[][] STORM_GLOW = new float[][]{{2.1f, 0.4f}, {3.8f, 0.22f}};
    private static final float[][] FROST_GLOW = new float[][]{{2.1f, 0.4f}, {3.8f, 0.2f}};
    private static final String[] SPIKES = new String[]{"a", "b", "c"};

    private SimpleKills() {
    }

    static void draw(String type, PoseStack m, MultiBufferSource c, float s, Quaternionf look, float yaw) {
        m.pushPose();
        m.scale(0.0625f, 0.0625f, 0.0625f);
        switch (type) {
            case "blacklightning": {
                SimpleKills.black(m, c, s, look);
                break;
            }
            case "thunderstorm": {
                SimpleKills.storm(m, c, s, look);
                break;
            }
            case "frostbolt": {
                SimpleKills.frost(m, c, s, look);
                break;
            }
            default: {
                SimpleKills.sword(m, c, s, look, yaw);
            }
        }
        m.popPose();
    }

    private static void black(PoseStack m, MultiBufferSource c, float s, Quaternionf look) {
        float a = SimpleKills.flick(s);
        int seed = s < 0.13f ? 3 : 8;
        SimpleKills.spot(m, c, look, 0.0f, 10.0f, 0.0f, 65.0f * a, SimpleKills.argb(a * 0.7f, 10103807));
        VertexConsumer light = c.getBuffer(RenderTypes.dragonRays());
        Matrix4f p = m.last().pose();
        SimpleKills.bolt(light, p, 0.0f, 0.0f, seed, a, 3.6f, 15.0f, 6, 0, BLACK_GLOW, 11541759, 6951112);
        SimpleKills.cracks(light, p, 9, 46.0f, SimpleKills.argb(SimpleKills.clamp(1.35f - s) * 0.9f, 11877375), 4, SimpleKills.outCubic(s / 0.18f));
        float r = SimpleKills.outCubic(s / 0.45f) * 44.0f;
        SimpleKills.ring(light, p, 0.6f, r - 5.0f, r, SimpleKills.argb(SimpleKills.clamp(1.0f - s / 0.5f) * 0.8f, 9053439));
        if (a > 0.0f) {
            SimpleKills.bolt(null, p, 0.0f, 0.0f, seed, s < 0.3f ? 1.0f : a, 3.6f, 15.0f, 6, 327944, BLACK_GLOW, 0, 0, m.last(), SimpleKills.solid(c));
        }
        SimpleKills.debris(m, SimpleKills.solid(c), s, 22, new int[]{1181212, 2755908, 11877375}, 60.0f, 7);
    }

    private static void storm(PoseStack m, MultiBufferSource c, float s, Quaternionf look) {
        for (int i = 0; i < 7; ++i) {
            float t = s - (float)i * 0.085f;
            if (t < 0.0f || t > 0.7f) continue;
            boolean big = i == 6;
            float an = (float)i / 6.0f * ((float)Math.PI * 2);
            float far = big ? 0.0f : 26.0f;
            float x = (float)Math.cos(an) * far;
            float z = (float)Math.sin(an) * far;
            float a = t < 0.16f ? 1.0f : SimpleKills.clamp(1.0f - (t - 0.16f) / 0.16f);
            SimpleKills.spot(m, c, look, x, 4.0f, z, big ? 60.0f : 22.0f, SimpleKills.argb(a * 0.8f, 5938431));
            VertexConsumer light = c.getBuffer(RenderTypes.dragonRays());
            Matrix4f p = m.last().pose();
            SimpleKills.bolt(light, p, x, z, i + 20, a, big ? 2.8f : 1.5f, big ? 16.0f : 10.0f, big ? 5 : 1, 0xFFFFFF, STORM_GLOW, 7320831, 2976767);
            m.pushPose();
            m.translate(x, 0.0f, z);
            SimpleKills.ring(light, m.last().pose(), 0.6f, 0.0f, 5.0f + t * 10.0f, SimpleKills.argb(SimpleKills.clamp(0.7f - t) * 0.6f, 5938431));
            m.popPose();
        }
        float b = s - 0.51f;
        if (b > 0.0f) {
            float r = SimpleKills.outCubic(b / 0.4f) * 50.0f;
            SimpleKills.ring(c.getBuffer(RenderTypes.dragonRays()), m.last().pose(), 0.7f, r - 6.0f, r, SimpleKills.argb(SimpleKills.clamp(1.0f - b / 0.45f), 12574975));
            SimpleKills.debris(m, SimpleKills.solid(c), b, 16, new int[]{0xFFFFFF, 8371455}, 70.0f, 3);
        }
    }

    private static void frost(PoseStack m, MultiBufferSource c, float s, Quaternionf look) {
        float size = SimpleKills.outCubic(s / 0.22f) * SimpleKills.clamp((1.45f - s) / 0.3f);
        for (int i = 0; i < 9 && size > 0.01f; ++i) {
            float an = (float)i / 9.0f * ((float)Math.PI * 2) + 0.3f;
            float r = 11 + i % 3 * 4;
            float cos = (float)Math.cos(an);
            float sin = (float)Math.sin(an);
            m.pushPose();
            m.translate(cos * r, -2.0f, sin * r);
            m.mulPose((Quaternionfc)Axis.XP.rotation(sin * 0.5f));
            m.mulPose((Quaternionfc)Axis.ZP.rotation(-cos * 0.5f));
            m.mulPose((Quaternionfc)Axis.YP.rotationDegrees((float)(i * 77)));
            KillEffect.model(m, c, "ice_spike", SPIKES[i * 2 % 3], size, -1);
            m.popPose();
        }
        float a = SimpleKills.flick(s);
        SimpleKills.spot(m, c, look, 0.0f, 12.0f, 0.0f, 60.0f * a, SimpleKills.argb(a * 0.7f, 9430783));
        SimpleKills.bolt(c.getBuffer(RenderTypes.dragonRays()), m.last().pose(), 0.0f, 0.0f, s < 0.13f ? 12 : 15, a, 2.5f, 15.0f, 4, 0xFFFFFF, FROST_GLOW, 9430783, 3778815);
        VertexConsumer snow = SimpleKills.solid(c);
        float fade = SimpleKills.clamp(1.5f - s);
        for (int i = 0; i < 26; ++i) {
            float an = (float)i * 2.4f;
            float d = SimpleKills.outCubic(s / 0.9f) * (18.0f + SimpleKills.rnd(i, 1) * 38.0f);
            SimpleKills.cube(m, snow, (float)Math.cos(an) * d, 14.0f + SimpleKills.outCubic(s / 0.5f) * SimpleKills.rnd(i, 2) * 44.0f - s * s * 14.0f, (float)Math.sin(an) * d, 1.4f + SimpleKills.rnd(i, 3) * 1.4f, SimpleKills.argb(fade, 0xFFFFFF), s * 2.0f + (float)i);
        }
    }

    private static void sword(PoseStack m, MultiBufferSource c, float s, Quaternionf look, float yaw) {
        float shake;
        float high = s < 0.2f ? (1.0f - s / 0.2f) * 200.0f : 0.0f;
        float fade = SimpleKills.clamp((1.35f - s) / 0.25f);
        float k = s - 0.2f;
        float f = shake = k > 0.0f ? (float)(Math.sin(k * 45.0f) * Math.exp(-k * 9.0f) * 0.07) : 0.0f;
        if (fade > 0.0f) {
            m.pushPose();
            m.translate(0.0f, high - 7.0f, 0.0f);
            m.mulPose((Quaternionfc)Axis.YP.rotationDegrees(yaw + 20.0f));
            m.mulPose((Quaternionfc)Axis.ZP.rotation(shake));
            KillEffect.model(m, c, "giant_sword", "all", 1.0f, SimpleKills.argb(fade, 0xFFFFFF));
            m.popPose();
        }
        SimpleKills.spot(m, c, look, 0.0f, 26.0f, 0.0f, 47.0f, SimpleKills.argb(0.35f * fade, 5941503));
        VertexConsumer light = c.getBuffer(RenderTypes.dragonRays());
        Matrix4f p = m.last().pose();
        if (high > 0.0f) {
            SimpleKills.bar(light, p, 0.0f, high + 60.0f, 0.0f, 0.0f, high + 180.0f, 0.0f, 3.5f, SimpleKills.argb(0.35f, 8176895));
        }
        if (k > 0.0f) {
            float r = SimpleKills.outCubic(k / 0.4f) * 52.0f;
            SimpleKills.ring(light, p, 0.6f, r - 7.0f, r, SimpleKills.argb(SimpleKills.clamp(1.0f - k / 0.45f), 11066623));
            SimpleKills.cracks(light, p, 8, 40.0f, SimpleKills.argb(SimpleKills.clamp(1.1f - k) * 0.9f, 8176895), 9, SimpleKills.outCubic(k / 0.12f));
            SimpleKills.spot(m, c, look, 0.0f, 4.0f, 0.0f, 65.0f, SimpleKills.argb(SimpleKills.clamp(1.0f - k / 0.18f), 12575999));
            SimpleKills.debris(m, SimpleKills.solid(c), k, 22, new int[]{6120560, 8752539, 11066623}, 64.0f, 2);
        }
    }

    private static void bolt(VertexConsumer light, Matrix4f m, float x, float z, int seed, float a, float w, float wild, int branches, int core, float[][] glow, int near, int far) {
        SimpleKills.bolt(light, m, x, z, seed, a, w, wild, branches, core, glow, near, far, null, null);
    }

    private static void bolt(VertexConsumer light, Matrix4f m, float x, float z, int seed, float a, float w, float wild, int branches, int core, float[][] glow, int near, int far, PoseStack.Pose entry, VertexConsumer solid) {
        if (a <= 0.0f) {
            return;
        }
        int n = 13;
        float[][] line = new float[n + 1][];
        line[0] = new float[]{x, 0.0f, z};
        for (int i = 1; i <= n; ++i) {
            float k = Math.min(1.0f, (float)i / 4.0f) * wild * (1.0f + (float)i * 0.13f);
            line[i] = new float[]{x + (SimpleKills.rnd(seed, i) - 0.5f) * k, 230.0f * (float)i / (float)n, z + (SimpleKills.rnd(seed, i + 50) - 0.5f) * k};
        }
        SimpleKills.strip(light, m, line, w, a, core, glow, near, far, entry, solid);
        for (int b = 0; b < branches; ++b) {
            float[] from = line[2 + (int)(SimpleKills.rnd(seed, b + 90) * (float)(n - 4))];
            float an = SimpleKills.rnd(seed, b + 70) * ((float)Math.PI * 2);
            float[][] side = new float[4][];
            side[0] = from;
            for (int k = 1; k < 4; ++k) {
                side[k] = new float[]{from[0] + (float)Math.cos(an) * (float)k * 9.0f + (SimpleKills.rnd(seed, b * 9 + k) - 0.5f) * 6.0f, from[1] - (float)(k * 9) - SimpleKills.rnd(seed, b * 7 + k) * 5.0f, from[2] + (float)Math.sin(an) * (float)k * 9.0f};
            }
            SimpleKills.strip(light, m, side, w * 0.5f, a, core, glow, near, far, entry, solid);
        }
    }

    private static void strip(VertexConsumer light, Matrix4f m, float[][] line, float w, float a, int core, float[][] glow, int near, int far, PoseStack.Pose entry, VertexConsumer solid) {
        for (int i = 1; i < line.length; ++i) {
            float[] p = line[i - 1];
            float[] q = line[i];
            if (solid != null) {
                SimpleKills.solidBar(entry, solid, p, q, w / 2.0f, SimpleKills.argb(a * 0.97f, core));
                continue;
            }
            for (int g = 0; g < glow.length; ++g) {
                SimpleKills.bar(light, m, p[0], p[1], p[2], q[0], q[1], q[2], w * glow[g][0] / 2.0f, SimpleKills.argb(glow[g][1] * a, g == 0 ? near : far));
            }
            if (core == 0) continue;
            SimpleKills.bar(light, m, p[0], p[1], p[2], q[0], q[1], q[2], w / 2.0f, SimpleKills.argb(a, core));
        }
    }

    private static void cracks(VertexConsumer light, Matrix4f m, int n, float length, int color, int seed, float grow) {
        for (int i = 0; i < n; ++i) {
            float an = (float)i / (float)n * ((float)Math.PI * 2) + SimpleKills.rnd(seed, i) * 0.5f;
            float step = length * (0.6f + SimpleKills.rnd(seed, i + 20) * 0.5f) / 4.0f;
            float x = 0.0f;
            float z = 0.0f;
            for (int k = 0; k < 4 && grow * 4.0f >= (float)k; ++k) {
                float nx = x + (float)Math.cos(an += (SimpleKills.rnd(seed, i * 5 + k) - 0.5f) * 1.1f) * step;
                float nz = z + (float)Math.sin(an) * step;
                SimpleKills.bar(light, m, x, 0.8f, z, nx, 0.8f, nz, (2.2f - (float)k * 0.45f) / 2.0f, color);
                x = nx;
                z = nz;
            }
        }
    }

    private static void debris(PoseStack m, VertexConsumer vc, float s, int n, int[] colors, float speed, int seed) {
        for (int i = 0; i < n; ++i) {
            float an = SimpleKills.rnd(seed, i) * ((float)Math.PI * 2);
            float v = speed * (0.4f + SimpleKills.rnd(seed, i + 40) * 0.8f);
            float y = (70.0f + SimpleKills.rnd(seed, i + 80) * 70.0f) * s - 170.0f * s * s;
            if (!(y > -1.0f)) continue;
            SimpleKills.cube(m, vc, (float)Math.cos(an) * v * s, y + 2.0f, (float)Math.sin(an) * v * s, (2.0f + SimpleKills.rnd(seed, i + 9) * 2.0f) * SimpleKills.clamp(1.5f - s * 1.3f), 0xFF000000 | colors[i % colors.length], s * 6.0f + (float)i);
        }
    }

    private static void cube(PoseStack m, VertexConsumer vc, float x, float y, float z, float size, int color, float turn) {
        if (size < 0.05f || color >>> 24 < 4) {
            return;
        }
        float h = size / 2.0f;
        m.pushPose();
        m.translate(x, y, z);
        m.mulPose((Quaternionfc)Axis.XP.rotation(turn));
        m.mulPose((Quaternionfc)Axis.YP.rotation(turn * 1.3f));
        PoseStack.Pose e = m.last();
        int side = SimpleKills.shade(color, 0.9f);
        int dark = SimpleKills.shade(color, 0.78f);
        SimpleKills.face(e, vc, -h, h, -h, h, h, -h, h, h, h, -h, h, h, color);
        SimpleKills.face(e, vc, -h, -h, h, h, -h, h, h, -h, -h, -h, -h, -h, dark);
        SimpleKills.face(e, vc, -h, -h, -h, h, -h, -h, h, h, -h, -h, h, -h, side);
        SimpleKills.face(e, vc, h, -h, h, -h, -h, h, -h, h, h, h, h, h, side);
        SimpleKills.face(e, vc, -h, -h, h, -h, -h, -h, -h, h, -h, -h, h, h, dark);
        SimpleKills.face(e, vc, h, -h, -h, h, -h, h, h, h, h, h, h, -h, dark);
        m.popPose();
    }

    private static int shade(int color, float k) {
        return color & 0xFF000000 | Math.round((float)(color >> 16 & 0xFF) * k) << 16 | Math.round((float)(color >> 8 & 0xFF) * k) << 8 | Math.round((float)(color & 0xFF) * k);
    }

    private static void face(PoseStack.Pose e, VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int c) {
        SimpleKills.corner(e, vc, dx, dy, dz, c);
        SimpleKills.corner(e, vc, cx, cy, cz, c);
        SimpleKills.corner(e, vc, bx, by, bz, c);
        SimpleKills.corner(e, vc, ax, ay, az, c);
    }

    private static void corner(PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, int c) {
        vc.addVertex(e, x, y, z).setColor(c).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0.0f, 1.0f, 0.0f);
    }

    private static VertexConsumer solid(MultiBufferSource c) {
        return c.getBuffer(RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE));
    }

    private static void spot(PoseStack m, MultiBufferSource c, Quaternionf look, float x, float y, float z, float half, int color) {
        if (half > 0.5f && color >>> 24 > 2) {
            KillEffect.lightSpot(m, c, look, x, y, z, half, color);
        }
    }

    private static Vector3f[] corners(float ax, float ay, float az, float bx, float by, float bz, float h) {
        Vector3f d = new Vector3f(bx - ax, by - ay, bz - az).normalize();
        Vector3f u = (Math.abs(d.y) > 0.9f ? new Vector3f(1.0f, 0.0f, 0.0f) : new Vector3f(0.0f, 1.0f, 0.0f)).cross((Vector3fc)d).normalize();
        Vector3f v = new Vector3f((Vector3fc)d).cross((Vector3fc)u);
        Vector3f[] out = new Vector3f[8];
        for (int i = 0; i < 4; ++i) {
            float su = i == 0 || i == 3 ? -h : h;
            float sv = i < 2 ? -h : h;
            float ox = u.x * su + v.x * sv;
            float oy = u.y * su + v.y * sv;
            float oz = u.z * su + v.z * sv;
            out[i] = new Vector3f(ax + ox, ay + oy, az + oz);
            out[i + 4] = new Vector3f(bx + ox, by + oy, bz + oz);
        }
        return out;
    }

    private static void bar(VertexConsumer b, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float h, int c) {
        if (c >>> 24 < 3) {
            return;
        }
        Vector3f[] p = SimpleKills.corners(ax, ay, az, bx, by, bz, h);
        for (int i = 0; i < 4; ++i) {
            int j = (i + 1) % 4;
            SimpleKills.tri(b, m, p[i], p[j], p[j + 4], c);
            SimpleKills.tri(b, m, p[i], p[j + 4], p[i + 4], c);
        }
    }

    private static void tri(VertexConsumer b, Matrix4f m, Vector3f p, Vector3f q, Vector3f r, int c) {
        b.addVertex((Matrix4fc)m, p.x, p.y, p.z).setColor(c);
        b.addVertex((Matrix4fc)m, q.x, q.y, q.z).setColor(c);
        b.addVertex((Matrix4fc)m, r.x, r.y, r.z).setColor(c);
    }

    private static void solidBar(PoseStack.Pose e, VertexConsumer vc, float[] from, float[] to, float h, int c) {
        Vector3f[] p = SimpleKills.corners(from[0], from[1], from[2], to[0], to[1], to[2], h);
        for (int i = 0; i < 4; ++i) {
            int j = (i + 1) % 4;
            for (Vector3f q : new Vector3f[]{p[i], p[j], p[j + 4], p[i + 4]}) {
                SimpleKills.corner(e, vc, q.x, q.y, q.z, c);
            }
        }
    }

    private static void ring(VertexConsumer b, Matrix4f m, float y, float r0, float r1, int c) {
        if (c >>> 24 < 3 || r1 <= 0.0f) {
            return;
        }
        r0 = Math.max(0.0f, r0);
        int seg = 40;
        for (int i = 0; i < seg; ++i) {
            float a0 = (float)Math.PI * 2 * (float)i / (float)seg;
            float a1 = (float)Math.PI * 2 * (float)(i + 1) / (float)seg;
            float c0 = (float)Math.cos(a0);
            float s0 = (float)Math.sin(a0);
            float c1 = (float)Math.cos(a1);
            float s1 = (float)Math.sin(a1);
            Vector3f p = new Vector3f(c0 * r0, y, s0 * r0);
            Vector3f q = new Vector3f(c1 * r0, y, s1 * r0);
            Vector3f r = new Vector3f(c1 * r1, y, s1 * r1);
            Vector3f s = new Vector3f(c0 * r1, y, s0 * r1);
            SimpleKills.tri(b, m, p, q, r, c);
            SimpleKills.tri(b, m, p, r, s, c);
            SimpleKills.tri(b, m, r, q, p, c);
            SimpleKills.tri(b, m, s, r, p, c);
        }
    }

    private static float flick(float s) {
        return s < 0.09f ? 1.0f : (s < 0.13f ? 0.35f : (s < 0.3f ? 1.0f : SimpleKills.clamp(1.0f - (s - 0.3f) / 0.22f)));
    }

    private static float rnd(int a, int b) {
        double v = Math.sin((double)a * 127.1 + (double)b * 311.7) * 43758.5453;
        return (float)(v - Math.floor(v));
    }

    private static float clamp(float x) {
        return Math.max(0.0f, Math.min(1.0f, x));
    }

    private static float outCubic(float x) {
        float k = 1.0f - SimpleKills.clamp(x);
        return 1.0f - k * k * k;
    }

    private static int argb(float alpha, int rgb) {
        return Math.round(SimpleKills.clamp(alpha) * 255.0f) << 24 | rgb & 0xFFFFFF;
    }
}
