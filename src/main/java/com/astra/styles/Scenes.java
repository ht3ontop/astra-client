package com.astra.styles;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

final class Scenes
extends Posed {
    private static final float PI = (float)Math.PI;
    private static final float[] STRIKES = new float[]{2.5f, 0.3f, 4.3f, 1.5f, 5.4f};
    private final Pass pass;
    private final VoxModels.Model model;
    private final VertexConsumer out;

    private Scenes(PoseStack m, SubmitNodeCollector queue, int light, String name, float age, Pass pass, VoxModels.Model model, VertexConsumer out) {
        super(m, queue, light, name, age, 0.0f);
        this.pass = pass;
        this.model = model;
        this.out = out;
    }

    static boolean has(String key) {
        return switch (key) {
            case "crow_flock", "red_storm", "autumn_wind", "storm_cloud", "kitsune_mask", "moon_kabuto" -> true;
            default -> false;
        };
    }

    static void draw(PoseStack m, SubmitNodeCollector queue, int light, String key, float age) {
        VoxModels.Model model = VoxModels.get(key);
        if (model == null) {
            return;
        }
        new Scenes(m, queue, light, key, age, Pass.LIGHTS, model, null).pose();
        queue.submitCustomGeometry(m, RenderTypes.entityCutoutNoCull((Identifier)model.texture()), (e, vc) -> new Scenes(Auras.from(e), null, light, key, age, Pass.SOLID, model, vc).pose());
        if ("red_storm".equals(key) || "autumn_wind".equals(key)) {
            queue.submitCustomGeometry(m, RenderTypes.entityTranslucentEmissive((Identifier)model.texture()), (e, vc) -> new Scenes(Auras.from(e), null, light, key, age, Pass.SOFT, model, vc).pose());
        }
    }

    private void pose() {
        switch (this.name) {
            case "crow_flock": {
                this.crows();
                break;
            }
            case "red_storm": {
                this.storm();
                break;
            }
            case "autumn_wind": {
                this.autumn();
                break;
            }
            case "storm_cloud": {
                this.cloud();
                break;
            }
            case "kitsune_mask": {
                this.kitsune();
                break;
            }
            case "moon_kabuto": {
                this.kabuto();
                break;
            }
        }
    }

    private static float cos(float x) {
        return (float)Math.cos(x);
    }

    private void put(String part) {
        VoxModels.Part p;
        VoxModels.Part part2 = p = this.pass == Pass.SOLID ? this.model.part(part) : null;
        if (p != null) {
            VoxModels.quads(this.m.last(), this.out, p.solid(), 0.0625f, -1, this.light);
            VoxModels.glow(this.m.last(), this.out, p.glow(), 0.0625f, -1);
        }
    }

    private void put(String part, float x, float y, float z, float rx, float ry, float rz, float scale) {
        if (this.pass == Pass.SOLID && scale > 0.02f) {
            this.at(x, y, z, rx, ry, rz);
            this.m.scale(scale, scale, scale);
            this.put(part);
            this.m.popPose();
        }
    }

    private void soft(String part, float x, float y, float z, float rx, float ry, float rz, float scale, float alpha) {
        VoxModels.Part p;
        VoxModels.Part part2 = p = this.pass == Pass.SOFT && alpha > 0.02f ? this.model.part(part) : null;
        if (p != null) {
            this.at(x, y, z, rx, ry, rz);
            this.m.scale(scale, scale, scale);
            VoxModels.glow(this.m.last(), this.out, p.glow(), 0.0625f, Math.round(Math.min(1.0f, alpha) * 255.0f) << 24 | 0xFFFFFF);
            this.m.popPose();
        }
    }

    private void shine(float x, float y, float z, float size, int rgb, float alpha) {
        if (this.pass == Pass.LIGHTS) {
            this.spot(x, y, z, size, rgb, alpha);
        }
    }

    private void crows() {
        int i;
        for (i = 0; i < 6; ++i) {
            float a = (float)i * 1.047f + (i % 2 == 1 ? 0.4f : 0.0f) + this.t * ((float)Math.PI * 2) / 6.0f;
            float r = 13.5f + (float)(i % 3) * 1.8f + Scenes.sin(this.t * ((float)Math.PI * 2) / 3.0f + (float)i) * 0.8f;
            float beat = Scenes.sin(this.t * ((float)Math.PI * 2) / 3.0f + (float)i * 2.1f) > 0.45f ? 0.12f : Scenes.sin(this.t * ((float)Math.PI * 2) * 2.0f + (float)i * 1.3f) * 0.75f;
            this.at(Scenes.cos(a) * r, 9.0f + (float)i * 5.2f + Scenes.sin(this.t * ((float)Math.PI * 2) / 3.0f + (float)i * 1.7f) * 1.8f, Scenes.sin(a) * r, 0.0f, -a, 0.38f);
            this.put("body");
            for (int side = 1; side >= -1; side -= 2) {
                this.m.pushPose();
                this.m.scale((float)side, 1.0f, 1.0f);
                this.put("wing", 0.5f, 0.5f, 0.4f, 0.0f, 0.0f, beat, 1.0f);
                this.m.popPose();
            }
            this.m.popPose();
        }
        for (i = 0; i < 9; ++i) {
            float q = Scenes.frac(this.t / 6.0f + (float)i * 0.618f);
            float a = (float)i * 2.4f + q * 2.0f;
            float r = 9 + i % 4;
            this.put("feather", Scenes.cos(a) * r, 36.0f - q * 35.0f, Scenes.sin(a) * r, Scenes.sin(q * 14.0f + (float)i) * 0.8f, q * 7.0f + (float)i, 0.3f, Math.min(1.0f, Scenes.sin(q * (float)Math.PI) * 3.0f));
        }
    }

    private void storm() {
        float a;
        int i;
        int f = (int)(this.t * 12.0f + 0.001f);
        this.shine(0.0f, 1.0f, 0.0f, 34.0f, 16719926, 0.12f);
        for (i = 0; i < 5; ++i) {
            int g = f + i * 7;
            if (Scenes.rnd(g, i + 11) < 0.35f) continue;
            a = Scenes.rnd(g >> 1, i + 22) * ((float)Math.PI * 2);
            this.at(Scenes.cos(a) * 8.4f, 4.0f + Scenes.rnd(g >> 1, i + 33) * 28.0f, Scenes.sin(a) * 8.4f, 0.0f, -a - 1.5707964f, (Scenes.rnd(g, i + 44) - 0.5f) * 1.2f);
            this.put("a" + g % 6, -3.6f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f);
            this.m.popPose();
        }
        for (i = 0; i < 16; ++i) {
            float p = Scenes.frac(this.t / 2.0f + (float)i * 0.618f);
            a = Scenes.rnd(i, 5) * ((float)Math.PI * 2) + p;
            float r = 8.0f + Scenes.rnd(i, 6) * 4.0f;
            this.put(i % 3 != 0 ? "spark" : "spark2", Scenes.cos(a) * r, p * 34.0f, Scenes.sin(a) * r, p * 6.0f, p * 4.0f, 0.0f, 1.2f * Scenes.sin(p * (float)Math.PI));
        }
        for (i = 0; i < STRIKES.length; ++i) {
            float fade;
            float q = this.t - (float)i * 1.2f;
            float x = Scenes.cos(STRIKES[i]) * 12.0f;
            float z = Scenes.sin(STRIKES[i]) * 10.0f;
            if (q < 0.0f || q > 1.1f) continue;
            float f2 = fade = q < 0.34f ? 1.0f : 1.0f - (q - 0.34f) / 0.76f;
            if (q < 0.09f || q > 0.15f && q < 0.34f) {
                this.put("b" + i % 4, x, 0.0f, z, 0.0f, i, 0.0f, 1.0f);
                this.shine(x, 20.0f, z, 34.0f, 16719926, 0.35f);
            }
            this.soft("crack", x, 0.2f, z, 0.0f, i, 0.0f, 1.1f, fade);
            this.shine(x, 1.0f, z, 14.0f, 16719926, 0.75f * fade);
            for (int k = 0; k < 9; ++k) {
                float b = (float)k * 2.4f;
                float p = q / 1.1f;
                this.put(k % 2 == 1 ? "spark" : "spark2", x + Scenes.cos(b) * p * 5.0f, 0.5f + Scenes.sin(p * (float)Math.PI) * (2.5f + Scenes.rnd(k, i + 3) * 4.0f), z + Scenes.sin(b) * p * 5.0f, p * 5.0f, b, 0.0f, 1.0f - p);
            }
        }
    }

    private void autumn() {
        int i;
        for (i = 0; i < 4; ++i) {
            this.soft("arc", 0.0f, (float)(3 + i * 7) + Scenes.sin(this.t * ((float)Math.PI * 2) / 6.0f + (float)i) * 1.5f, 0.0f, i % 2 == 1 ? 0.12f : -0.1f, -this.t * ((float)Math.PI * 2) / 3.0f + (float)i * 1.9f, 0.0f, 0.86f + 0.1f * (float)(i % 2), 0.55f * (0.5f + 0.5f * Scenes.sin(this.t * ((float)Math.PI * 2) / 3.0f + (float)i * 1.6f)));
        }
        for (i = 0; i < 40; ++i) {
            float q = Scenes.frac(this.t / 6.0f + (float)i / 40.0f);
            float a = (float)i * 2.714f - q * ((float)Math.PI * 2) * 2.0f;
            float r = 8.6f + 5.4f * Scenes.sin(q * (float)Math.PI) + (Scenes.rnd(i, 1) - 0.5f) * 3.0f;
            this.put("l" + i % 3, Scenes.cos(a) * r, 1.0f + q * 36.0f + Scenes.sin(q * 20.0f + (float)i), Scenes.sin(a) * r, q * 13.0f + (float)i, a, q * 9.0f + (float)i, (0.85f + Scenes.rnd(i, 4) * 0.45f) * Math.min(1.0f, Scenes.sin(q * (float)Math.PI) * 4.0f));
        }
    }

    private void cloud() {
        float y = 37.6f + Scenes.sin(this.t * ((float)Math.PI * 2) / 3.0f) * 0.5f;
        this.put("cloud", Scenes.sin(this.t * ((float)Math.PI * 2) / 6.0f) * 0.4f, y, 0.0f, 0.0f, Scenes.sin(this.t * ((float)Math.PI * 2) / 6.0f) * 0.1f, 0.0f, 1.0f);
        float q0 = this.t % 3.0f - 0.7f;
        if (q0 >= 0.0f && q0 < 0.1f || q0 > 0.18f && q0 < 0.42f) {
            int side = this.t < 3.0f ? 1 : -1;
            this.put("bolt", (float)side * 5.2f, y - 0.6f, side, 0.0f, (float)side * 0.3f, 0.0f, 1.15f);
            this.shine(side * 5, y, 1.0f, 15.0f, 16722493, 0.6f);
            this.shine(0.0f, y + 2.0f, 0.0f, 20.0f, 16734820, 0.3f);
        }
        for (int i = 0; i < 38; ++i) {
            float q = Scenes.frac(this.t / 1.5f + (float)i * 0.618f);
            float a = Scenes.rnd(i, 7) * ((float)Math.PI * 2);
            float r = 5.2f + Scenes.rnd(i, 1) * 2.0f;
            float x = Scenes.cos(a) * r * 1.05f;
            float z = Scenes.sin(a) * r * 0.9f;
            if (!(z <= 4.0f) && !(Math.abs(x) >= 4.0f)) continue;
            this.put("rain", x, y - 1.2f - q * 13.0f, z, 0.0f, 0.0f, 0.0f, Math.min(1.0f, (1.0f - q) * 5.0f));
        }
    }

    private void kitsune() {
        this.put("cord", 0.0f, 28.4f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f);
        this.at(4.4f, 30.2f, 1.6f, 0.0f, 0.86f, 0.0f);
        this.put("mask", 0.0f, 0.0f, 0.2f, -0.14f, 0.0f, -0.2f, 0.84f);
        this.m.popPose();
        for (int s = 0; s < 2; ++s) {
            this.put("tas", 4.9f, 27.8f, -3.4f - (float)s * 1.1f, Scenes.sin(this.t * ((float)Math.PI * 2) / 3.0f - (float)s) * 0.14f, 0.0f, 0.1f + Scenes.sin(this.t * ((float)Math.PI * 2) / 2.0f - (float)s * 0.8f) * 0.1f, s == 1 ? 0.85f : 1.0f);
        }
        for (int k = 0; k < 3; ++k) {
            float a = (float)k / 3.0f * ((float)Math.PI * 2) + this.t * ((float)Math.PI * 2) / 6.0f;
            float x = Scenes.cos(a) * 8.6f;
            float z = Scenes.sin(a) * 8.6f;
            float y = 35.0f + Scenes.sin(this.t * ((float)Math.PI * 2) / 3.0f + (float)(k * 2)) * 0.8f;
            this.shine(x, y, z, 5.0f, 5222655, 0.55f);
            for (int i = 0; i < 7; ++i) {
                float q = Scenes.frac(this.t * 1.5f + (float)i / 7.0f + (float)k * 0.2f);
                this.put(i % 2 == 1 ? "flame" : "flame2", x + Scenes.sin(q * 8.0f + (float)i) * 0.4f, y - 0.6f + q * 2.6f, z, q * 3.0f, q * 4.0f, 0.0f, 1.9f * (1.0f - q));
            }
        }
    }

    private void kabuto() {
        this.put("bowl", 0.0f, 29.2f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f);
        this.put("neck", 0.0f, 29.4f, -0.2f, 0.0f, 0.0f, 0.0f, 1.0f);
        this.at(0.0f, 38.3f, 6.2f, -0.1f, 0.0f, 0.0f);
        this.put("moon");
        this.shine(0.0f, -2.0f, 0.6f, 15.0f, 16765534, 0.13f + 0.06f * Scenes.sin(this.t * ((float)Math.PI * 2) / 3.0f));
        float q = this.t % 3.0f / 0.9f;
        if (q < 1.0f) {
            float a = 3.2915928f + q * 2.8415928f;
            float x = Scenes.cos(a) * 6.6f;
            float y = Scenes.sin(a) * 6.6f;
            this.put("glint", x, y, 1.0f, 0.0f, 0.0f, q * 2.0f, 1.5f * Scenes.sin(q * (float)Math.PI));
            this.shine(x, y, 1.0f, 6.0f, 16774084, 0.7f * Scenes.sin(q * (float)Math.PI));
        }
        this.m.popPose();
    }

    private static enum Pass {
        LIGHTS,
        SOLID,
        SOFT;

    }
}
