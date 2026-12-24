package com.astra.styles;

import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;

final class Backs
extends Posed {
    private Backs(PoseStack m, SubmitNodeCollector queue, int light, String name, float age, float walk) {
        super(m, queue, light, name, age, walk);
    }

    static boolean draw(PoseStack m, SubmitNodeCollector queue, int light, String key, float age, float walk) {
        Backs b = new Backs(m, queue, light, key, age, walk);
        switch (key) {
            case "twin_katanas": {
                b.katanas();
                break;
            }
            case "spell_book": {
                b.book();
                break;
            }
            case "soul_lantern": {
                b.lantern();
                break;
            }
            case "penguin_pack": {
                b.penguin();
                break;
            }
            default: {
                return false;
            }
        }
        return true;
    }

    private void katanas() {
        for (int n = 0; n < 2; ++n) {
            int k;
            int side = n == 0 ? 1 : -1;
            int glow = n == 0 ? 16747100 : 5820671;
            float q = Backs.frac(this.t / 6.0f + (float)n * 0.5f) * 6.0f;
            float pull = q < 0.5f ? Backs.ease(q / 0.5f) : (q < 1.5f ? 1.0f : (q < 1.62f ? 1.0f - (q - 1.5f) / 0.12f : 0.0f));
            float flash = q > 1.58f && q < 2.1f ? 1.0f - (q - 1.58f) / 0.52f : 0.0f;
            float jolt = Backs.sin(flash * 14.0f) * flash * 0.25f;
            this.at((float)side * 2.4f, 20.6f, -3.3f - (float)n * 1.1f, 0.0f, 0.0f, (float)side * -0.72f);
            this.at(0.0f, jolt, 0.0f, 0.0f, 0.0f, 0.0f);
            this.part("sheath" + n);
            for (k = 0; k < 6; ++k) {
                float wave = (float)Math.pow(0.5f + 0.5f * Backs.sin(this.t * ((float)Math.PI * 2) / 3.0f - (float)k * 0.9f + (float)(n * 2)), 3.0);
                float burst = flash > 0.0f ? Math.max(0.0f, 1.0f - Math.abs((1.0f - flash) * 6.0f - (float)k) * 0.5f) : 0.0f;
                this.part("rune" + n + k, Backs.grey(0.25f + 0.75f * Math.max(wave, burst)));
            }
            for (k = 0; k < 4; ++k) {
                this.at(k == 0 ? -1.2f : 0.0f, k == 0 ? 2.0f : -1.5f, k == 0 ? 0.5f : 0.0f, Backs.sin(this.t * ((float)Math.PI * 2) / 2.0f - (float)k * 0.9f) * 0.12f, 0.0f, Backs.sin(this.t * ((float)Math.PI * 2) / 3.0f - (float)k * 0.8f + (float)n) * (0.28f + 0.1f * this.walk) + (float)side * 0.18f);
                this.part("tie" + n);
            }
            for (k = 0; k < 5; ++k) {
                this.m.popPose();
            }
            this.at(0.0f, pull * 5.6f + jolt, 0.0f, 0.0f, 0.0f, 0.0f);
            this.part("grip" + n);
            if (pull > 0.02f) {
                this.part("blade" + n, 0.0f, 0.0f, -0.1f, 0.0f, 0.0f, 0.0f, 1.0f);
            }
            this.m.popPose();
            if (flash > 0.0f) {
                this.spot(0.0f, 3.2f, -1.5f, 13.0f * flash + 3.0f, glow, 0.8f * flash);
            } else if (pull > 0.5f) {
                this.spot(0.0f, 5.6f, -1.0f, 8.0f, glow, 0.3f);
            }
            this.m.popPose();
        }
    }

    private void book() {
        float open = 0.24f;
        this.at(0.0f, 18.4f + Backs.sin(this.t * ((float)Math.PI * 2) / 3.0f) * 0.45f, -4.1f, 0.12f, Backs.sin(this.t * ((float)Math.PI * 2) / 6.0f) * 0.1f, Backs.sin(this.t * ((float)Math.PI * 2) / 6.0f + 1.0f) * 0.05f);
        this.part("spine", 0.0f, 0.0f, 0.1f, 0.0f, 0.0f, 0.0f, 1.0f);
        for (int side = 1; side >= -1; side -= 2) {
            this.at(0.0f, 0.0f, 0.0f, 0.0f, (float)side * open, 0.0f);
            this.m.pushPose();
            this.m.scale((float)side, 1.0f, 1.0f);
            this.part("cover");
            this.part("page", 0.2f, 0.0f, -0.75f, 0.0f, 0.0f, 0.0f, 1.0f);
            this.m.popPose();
            this.at(side > 0 ? 0.2f : -4.6f, 0.0f, -0.75f, 0.0f, 0.0f, 0.0f);
            this.part(side > 0 ? "ink0" : "ink1", Backs.grey(0.75f + 0.25f * Backs.sin(this.t * ((float)Math.PI * 2) / 1.5f)));
            this.m.popPose();
            this.m.popPose();
        }
        float turn = Backs.frac(this.t / 2.0f) / 0.55f;
        if (turn < 1.0f) {
            this.at(0.0f, 0.0f, -0.8f, 0.0f, open + 0.04f + Backs.ease(turn) * ((float)Math.PI - 2.0f * open - 0.08f), 0.0f);
            this.part("page", 0.1f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f);
            this.m.popPose();
        }
        for (int i = 0; i < 9; ++i) {
            float p = Backs.frac(this.t / 3.0f + (float)i * 0.618f);
            this.part("spark", (Backs.rnd(i, 1) - 0.5f) * 9.0f + Backs.sin(this.t * ((float)Math.PI * 2) / 3.0f + (float)i) * 0.6f, -2.0f + p * 10.0f, -1.6f - Backs.rnd(i, 2) * 2.0f, p * 3.0f, p * 5.0f, 0.0f, Math.max(0.01f, 1.3f * Backs.sin(p * (float)Math.PI)));
        }
        this.spot(0.0f, 0.0f, -2.0f, 15.0f, 9063935, 0.28f + 0.08f * Backs.sin(this.t * ((float)Math.PI * 2) / 1.5f));
        this.m.popPose();
    }

    private void lantern() {
        this.part("hook", 0.0f, 23.6f, -2.5f, 0.0f, 0.0f, 0.0f, 1.0f);
        this.at(0.0f, 23.0f, -5.4f, Backs.sin(this.t * ((float)Math.PI * 2) / 3.0f + 1.0f) * 0.07f, 0.0f, Backs.sin(this.t * ((float)Math.PI * 2) / 2.0f) * (0.2f + 0.1f * this.walk));
        this.part("body");
        this.part("f" + (int)(this.t * 8.0f) % 3, 0.0f, -8.2f, 0.0f, 0.0f, 0.0f, 0.0f, 0.92f + 0.1f * Backs.sin(this.t * ((float)Math.PI * 2) * 2.5f) * Backs.sin(this.t * ((float)Math.PI * 2)));
        this.spot(0.0f, -5.8f, -1.0f, 15.0f + Backs.sin(this.t * ((float)Math.PI * 2) * 2.0f) * 1.2f, 2807039, 0.5f);
        this.m.popPose();
        for (int i = 0; i < 4; ++i) {
            float p = Backs.frac(this.t / 3.0f + (float)i / 4.0f);
            this.part("wisp", Backs.sin(p * 7.0f + (float)(i * 2)) * 1.8f, 18.0f + p * 9.0f, -5.6f + Backs.sin(p * 5.0f + (float)i), 0.0f, p * 4.0f, 0.0f, Math.max(0.01f, 1.9f * (1.0f - p) * Backs.ease(p * 5.0f)));
        }
    }

    private void penguin() {
        float hop = Math.abs(Backs.sin(this.t * ((float)Math.PI * 2) / 1.5f)) * (0.35f + 0.35f * this.walk);
        float look = this.t < 1.6f ? 0.0f : (this.t < 2.0f ? Backs.ease((this.t - 1.6f) / 0.4f) : (this.t < 3.0f ? 1.0f : (this.t < 3.5f ? 1.0f - 2.0f * Backs.ease((this.t - 3.0f) / 0.5f) : (this.t < 4.3f ? -1.0f : (look = this.t < 4.7f ? -1.0f + Backs.ease((this.t - 4.3f) / 0.4f) : 0.0f)))));
        float wave = this.t > 4.8f ? Backs.ease((this.t - 4.8f) / 0.3f) : (this.t < 1.3f ? 1.0f : 1.0f - Backs.ease((this.t - 1.3f) / 0.3f));
        boolean blink = Backs.frac(this.t / 2.0f) > 0.95f;
        this.at(0.0f, 12.2f, -2.1f, Backs.sin(this.t * ((float)Math.PI * 2) / 3.0f) * 0.015f, 0.0f, 0.0f);
        this.part("pack");
        this.at(0.0f, 1.8f + hop, -1.8f, 0.0f, 0.0f, Backs.sin(this.t * ((float)Math.PI * 2) / 1.5f) * 0.04f);
        this.part("body");
        this.at(0.0f, 6.2f, -0.2f, 0.0f, look * 0.75f, Backs.sin(this.t * ((float)Math.PI * 2) / 3.0f) * 0.06f);
        this.part("head");
        this.part(blink ? "shut" : "eyes", 0.0f, 0.0f, -0.06f, 0.0f, 0.0f, 0.0f, 1.0f);
        this.m.popPose();
        float rest = 0.45f + hop * 0.5f;
        this.part("wing", 2.3f, 5.2f, -0.3f, 0.0f, 0.0f, rest, 1.0f);
        this.part("wing", -2.3f, 5.2f, -0.3f, 0.0f, 0.0f, -rest + wave * (-2.35f + Backs.sin(this.t * ((float)Math.PI * 2) * 2.0f) * 0.35f + rest), 1.0f);
        this.m.popPose();
        this.m.popPose();
    }
}
