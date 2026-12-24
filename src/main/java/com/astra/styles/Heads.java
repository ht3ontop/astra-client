package com.astra.styles;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class Heads
extends Posed {
    private static final float PI = (float)Math.PI;
    private static final float[][] FLAMES = new float[][]{{0.0f, -0.6f, 1.15f}, {2.3f, 1.6f, 0.72f}, {-2.4f, 1.5f, 0.8f}, {2.5f, -2.3f, 0.92f}, {-2.5f, -2.4f, 0.86f}, {0.2f, 3.1f, 0.5f}, {0.0f, -3.7f, 0.82f}, {3.8f, -0.3f, 0.58f}, {-3.8f, -0.4f, 0.62f}, {3.6f, 3.4f, 0.42f}, {-3.6f, 3.4f, 0.45f}, {1.3f, 0.6f, 0.95f}, {-1.4f, 0.2f, 0.9f}};

    private Heads(PoseStack m, SubmitNodeCollector queue, int light, String name, float age) {
        super(m, queue, light, name, age, 0.0f);
    }

    static boolean draw(PoseStack m, SubmitNodeCollector queue, int light, String key, float age) {
        Heads h = new Heads(m, queue, light, key, age);
        h.at(0.0f, -24.0f, 0.0f, 0.0f, 0.0f, 0.0f);
        boolean known = true;
        switch (key) {
            case "demon_horns": {
                h.horns();
                break;
            }
            case "blood_crown": {
                h.blood();
                break;
            }
            case "thunder_crown": {
                h.thunder();
                break;
            }
            case "shadow_flame": {
                h.flame();
                break;
            }
            case "rune_circle": {
                h.runes();
                break;
            }
            default: {
                known = false;
            }
        }
        m.popPose();
        return known;
    }

    private static float cos(float x) {
        return (float)Math.cos(x);
    }

    private void lit(String part, float scale, float bright) {
        this.m.pushPose();
        this.m.scale(scale, scale, scale);
        this.part(part, Heads.grey(bright));
        this.m.popPose();
    }

    private void bit(String part, float x, float y, float z, float turn, float turn2, float scale) {
        if (scale > 0.02f) {
            this.part(part, x, y, z, turn, turn2, 0.0f, scale);
        }
    }

    private void horns() {
        float p = 0.55f + 0.45f * Heads.sin(this.t * ((float)Math.PI * 2) / 2.0f);
        for (int side = 1; side >= -1; side -= 2) {
            this.m.pushPose();
            this.m.scale((float)side, 1.0f, 1.0f);
            this.at(2.1f, 30.9f, 0.6f, 0.0f, 0.0f, -0.12f);
            this.part("horn");
            this.lit("lava", 1.01f, 0.4f + 0.6f * p);
            this.m.popPose();
            this.m.popPose();
            this.spot(side * 5, 35.0f, 0.0f, 12.0f, 16734746, 0.12f + 0.2f * p);
        }
        for (int i = 0; i < 12; ++i) {
            float q = Heads.frac(this.t / 3.0f + (float)i * 0.618f);
            this.bit("ember", (float)(i % 2 == 0 ? -1 : 1) * (3.0f + Heads.rnd(i, 1) * 3.0f + Heads.sin(q * 5.0f + (float)i) * 0.5f), 33.0f + q * 9.0f, (Heads.rnd(i, 2) - 0.5f) * 3.0f, q * 5.0f, q * 3.0f, 1.4f * Heads.sin(q * (float)Math.PI));
        }
    }

    private void blood() {
        float p = (float)Math.pow(0.5f + 0.5f * Heads.sin(this.t * ((float)Math.PI * 2) / 2.0f), 2.0);
        this.at(0.0f, 32.0f, -0.2f, -0.1f, 0.0f, 0.0f);
        this.part("iron");
        this.lit("vein", 1.012f, 0.3f + 0.7f * p);
        this.spot(0.0f, 2.0f, 0.0f, 22.0f, 16718389, 0.14f + 0.3f * p);
        for (int i = 0; i < 14; ++i) {
            float q = Heads.frac(this.t / 3.0f + (float)i * 0.618f);
            float a = Heads.rnd(i, 3) * ((float)Math.PI * 2);
            float r = 5.4f - q * 2.0f;
            this.bit("drop", Heads.cos(a + q) * r, 3.0f + q * 9.0f, Heads.sin(a + q) * r, q * 4.0f, q * 2.0f, 1.6f * Heads.sin(q * (float)Math.PI));
        }
        this.m.popPose();
    }

    private void thunder() {
        int n = 6;
        int k = (int)(this.t * 12.0f);
        for (int i = 0; i < n; ++i) {
            float[] p = this.shard(i, n);
            float[] q = this.shard(i + 1, n);
            this.at(p[0], p[1], p[2], 0.0f, -p[3] + 1.5707964f, 0.0f);
            this.at(0.0f, 0.0f, 0.0f, 0.12f, 0.0f, 0.0f);
            this.part("shard");
            this.lit("gem", 1.0f, Heads.rnd(k, i) > 0.3f ? 1.0f : 0.4f);
            this.m.popPose();
            this.m.popPose();
            if (!(Heads.rnd(k, i + 20) > 0.35f)) continue;
            this.zap(p[0] * 1.02f, p[1] + 4.4f, p[2] * 1.02f, q[0] * 1.02f, q[1] + 4.4f, q[2] * 1.02f, k * 7 + i, 1.3f, 34, 0.13f, Heads.rnd(k, i + 40) > 0.5f ? 0xE6F6FF : 8175871);
        }
        if (Heads.frac(this.t / 2.0f) < 0.22f) {
            float[] p = this.shard((int)(this.t / 2.0f) * 2 + 1, n);
            this.zap(p[0], p[1] + 4.6f, p[2], p[0] * 0.3f, 46.2f, p[2] * 0.3f, k * 5, 2.2f, 46, 0.17f, 0xE6F6FF);
            this.zap(p[0], p[1] + 4.6f, p[2], p[0] * 0.3f + 2.5f, 43.2f, p[2] * 0.3f, k * 9, 2.0f, 38, 0.12f, 8175871);
            this.spot(0.0f, 40.2f, 0.0f, 30.0f, 5086719, 0.5f);
        }
        this.spot(0.0f, 36.2f, 0.0f, 22.0f, 5086719, 0.2f + 0.1f * Heads.rnd(k, 1));
    }

    private float[] shard(int i, int n) {
        float a = (float)i / (float)n * ((float)Math.PI * 2) + 0.5235988f + this.t * ((float)Math.PI * 2) / 6.0f;
        return new float[]{Heads.cos(a) * 5.5f, 33.2f + Heads.sin(this.t * ((float)Math.PI * 2) / 3.0f + (float)(i % n) * 1.05f) * 0.35f, Heads.sin(a) * 5.5f, a};
    }

    private void zap(float ax, float ay, float az, float bx, float by, float bz, int seed, float wild, int n, float half, int rgb) {
        this.queue.submitCustomGeometry(this.m, RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE), (e, vc) -> {
            for (int i = 0; i <= n; ++i) {
                float u = (float)i / (float)n;
                float out = Heads.sin(u * (float)Math.PI) * wild * 2.0f;
                float f = u * 4.99f;
                int j = (int)f;
                f -= (float)j;
                float[] off = new float[3];
                for (int d = 0; d < 3; ++d) {
                    off[d] = ((Heads.rnd(seed + j, d + 5) - 0.5f) * (1.0f - f) + (Heads.rnd(seed + j + 1, d + 5) - 0.5f) * f) * out;
                }
                Heads.cube(e, vc, ax + (bx - ax) * u + off[0], ay + (by - ay) * u + off[1], az + (bz - az) * u + off[2], half, 0xFF000000 | rgb);
            }
        });
    }

    private static void cube(PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, float h, int c) {
        for (int axis = 0; axis < 3; ++axis) {
            for (int side = -1; side <= 1; side += 2) {
                for (int k = 0; k < 4; ++k) {
                    float u = (k == 0 || k == 3 ? -h : h) * (float)side;
                    float v = k < 2 ? -h : h;
                    float w = h * (float)side;
                    float px = axis == 0 ? w : (axis == 1 ? v : u);
                    float py = axis == 0 ? u : (axis == 1 ? w : v);
                    float pz = axis == 0 ? v : (axis == 1 ? u : w);
                    vc.addVertex(e, (x + px) * 0.0625f, (y + py) * 0.0625f, (z + pz) * 0.0625f).setColor(c).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0.0f, 1.0f, 0.0f);
                }
            }
        }
    }

    private void flame() {
        int i;
        int k = (int)(this.t * 8.0f);
        this.spot(0.0f, 35.0f, 0.0f, 26.0f, 9055231, 0.38f + 0.06f * Heads.sin(this.t * ((float)Math.PI * 2)));
        for (i = 0; i < FLAMES.length; ++i) {
            float[] f = FLAMES[i];
            this.part("f" + (k + i * 3) % 4, f[0], 31.7f, f[1], -0.14f, (float)i * 1.3f, 0.0f, f[2] * (1.0f + 0.13f * Heads.sin(this.t * ((float)Math.PI * 2) * 1.5f + (float)(i * 2))));
        }
        for (i = 0; i < 16; ++i) {
            float q = Heads.frac(this.t / 3.0f * (float)(i % 2 == 1 ? 1 : 2) + (float)i * 0.618f);
            float a = (float)i * 2.4f;
            float r = 3.5f - q * 1.5f;
            this.bit(i % 3 == 0 ? "dark" : "ash", Heads.cos(a) * r + Heads.sin(q * 6.0f + (float)i) * 0.6f, 34.0f + q * 10.0f, Heads.sin(a) * r - q * 2.0f, q * 4.0f, q * 6.0f, 1.7f * Heads.sin(q * (float)Math.PI));
        }
    }

    private void runes() {
        int i;
        float lead = this.t % 3.0f / 3.0f * 12.0f;
        this.at(0.0f, 36.2f + Heads.sin(this.t * ((float)Math.PI * 2) / 3.0f) * 0.35f, -0.4f, 0.5f, 0.0f, 0.08f);
        this.at(0.0f, 0.0f, 0.0f, 0.0f, this.t * ((float)Math.PI * 2) / 6.0f, 0.0f);
        this.part("outer", Heads.grey(0.85f));
        for (i = 0; i < 12; ++i) {
            float a = (float)i / 12.0f * ((float)Math.PI * 2);
            float b = Math.max(0.25f, 1.0f - (lead - (float)i + 24.0f) % 12.0f / 5.0f);
            this.at(Heads.cos(a) * 5.6f, 0.05f, Heads.sin(a) * 5.6f, 0.0f, -a - 1.5707964f, 0.0f);
            this.lit("r" + i % 6, 1.0f + Math.max(0.0f, b - 0.7f) * 0.7f, b);
            this.m.popPose();
        }
        this.m.popPose();
        this.at(0.0f, 0.7f, 0.0f, 0.0f, -this.t * ((float)Math.PI * 2) / 3.0f, 0.0f);
        this.part("star", Heads.grey(0.95f));
        this.m.popPose();
        this.spot(0.0f, 0.3f, 0.0f, 24.0f, 2091162, 0.3f);
        for (i = 0; i < 12; ++i) {
            float p = Heads.frac(this.t / 2.0f + (float)i * 0.618f);
            float a = (float)i * 2.4f;
            float r = 2.0f + Heads.rnd(i, 5) * 4.4f;
            this.bit("up", Heads.cos(a) * r, p * 7.0f, Heads.sin(a) * r, 0.0f, 0.0f, Heads.sin(p * (float)Math.PI) * 1.2f);
        }
        this.m.popPose();
    }
}
