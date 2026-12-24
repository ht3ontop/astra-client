package com.astra.styles;

import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Quaternionfc;

abstract class Posed {
    static final float TAU = (float)Math.PI * 2;
    static final float PX = 0.0625f;
    static final int WHITE = -1;
    final PoseStack m;
    final SubmitNodeCollector queue;
    final int light;
    final String name;
    final float t;
    final float walk;

    Posed(PoseStack m, SubmitNodeCollector queue, int light, String name, float age, float walk) {
        this.m = m;
        this.queue = queue;
        this.light = light;
        this.name = name;
        this.t = age % 120.0f / 20.0f;
        this.walk = Math.max(0.0f, Math.min(1.0f, walk));
    }

    static float sin(float x) {
        return (float)Math.sin(x);
    }

    static float ease(float x) {
        return x <= 0.0f ? 0.0f : (x >= 1.0f ? 1.0f : x * x * (3.0f - 2.0f * x));
    }

    static float frac(float x) {
        return x - (float)Math.floor(x);
    }

    static float rnd(int i, int k) {
        return Posed.frac(Posed.sin((float)i * 12.9898f + (float)k * 78.233f) * 437.5453f);
    }

    final void at(float x, float y, float z, float rx, float ry, float rz) {
        this.m.pushPose();
        this.m.translate(x * 0.0625f, y * 0.0625f, z * 0.0625f);
        if (rx != 0.0f) {
            this.m.mulPose((Quaternionfc)Axis.XP.rotation(rx));
        }
        if (ry != 0.0f) {
            this.m.mulPose((Quaternionfc)Axis.YP.rotation(ry));
        }
        if (rz != 0.0f) {
            this.m.mulPose((Quaternionfc)Axis.ZP.rotation(rz));
        }
    }

    final void part(String part, int color) {
        StyleLayer.model(this.m, this.queue, this.light, this.name, part, color, 1.0f);
    }

    final void part(String part) {
        this.part(part, -1);
    }

    final void part(String part, float x, float y, float z, float rx, float ry, float rz, float scale) {
        this.at(x, y, z, rx, ry, rz);
        if (scale != 1.0f) {
            this.m.scale(scale, scale, scale);
        }
        this.part(part);
        this.m.popPose();
    }

    static int grey(float b) {
        int v = Math.max(0, Math.min(255, Math.round(b * 255.0f)));
        return 0xFF000000 | v << 16 | v << 8 | v;
    }

    final void spot(float x, float y, float z, float size, int rgb, float alpha) {
        StyleLayer.spot(this.m, this.queue, x, y, z, size / 2.0f, Math.max(0, Math.min(255, Math.round(alpha * 255.0f))) << 24 | rgb);
    }
}
