package com.astra.styles;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

final class Auras {
    private static final float PX = 0.0625f;
    private static final float TURN = (float)Math.PI * 2;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float LOOP = 110.0f;
    private static final int SEGMENTS = 60;
    private static final int TRAIL = 22;
    private static final int[] PINKS = new int[]{-15144, -25152, -7188};
    private static final float[][] PETAL = new float[][]{{0.0f, -1.0f, 0.0f}, {0.95f, 0.1f, 0.28f}, {0.45f, 1.1f, 0.1f}, {0.0f, 0.75f, 0.0f}};
    private static final Object[][] PLANETS = new Object[][]{{"mars", Float.valueOf(10.5f), 2, Float.valueOf(0.0f)}, {"earth", Float.valueOf(14.0f), 1, Float.valueOf(2.3f)}, {"saturn", Float.valueOf(18.0f), 1, Float.valueOf(4.6f)}};
    private static final float[][] CUBE = new float[][]{{-1.0f, -1.0f, 1.0f, 1.0f, -1.0f, 1.0f, 1.0f, 1.0f, 1.0f, -1.0f, 1.0f, 1.0f}, {1.0f, -1.0f, -1.0f, -1.0f, -1.0f, -1.0f, -1.0f, 1.0f, -1.0f, 1.0f, 1.0f, -1.0f}, {1.0f, -1.0f, 1.0f, 1.0f, -1.0f, -1.0f, 1.0f, 1.0f, -1.0f, 1.0f, 1.0f, 1.0f}, {-1.0f, -1.0f, -1.0f, -1.0f, -1.0f, 1.0f, -1.0f, 1.0f, 1.0f, -1.0f, 1.0f, -1.0f}, {-1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.0f, -1.0f, -1.0f, 1.0f, -1.0f}, {-1.0f, -1.0f, -1.0f, 1.0f, -1.0f, -1.0f, 1.0f, -1.0f, 1.0f, -1.0f, -1.0f, 1.0f}};

    private Auras() {
    }

    static void draw(PoseStack matrices, SubmitNodeCollector queue, int light, float age, String key) {
        if (Scenes.has(key)) {
            Scenes.draw(matrices, queue, light, key, age);
            return;
        }
        float t = age % 110.0f / 110.0f;
        switch (key) {
            case "spirit_dragon": {
                Auras.dragon(matrices, queue, light, t);
                break;
            }
            case "lost_souls": {
                Auras.souls(matrices, queue, t);
                break;
            }
            case "cherry_petals": {
                Auras.petals(matrices, queue, light, t);
                break;
            }
            case "planets": {
                Auras.planets(matrices, queue, light, t);
                break;
            }
            case "snow": {
                Auras.snow(matrices, queue, t);
                break;
            }
        }
    }

    private static float rnd(int i, int n) {
        int h = i * 374761393 + n * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return (float)((h ^ h >>> 16) >>> 1) / 2.1474836E9f;
    }

    private static float sin(float a) {
        return (float)Math.sin(a);
    }

    private static float cos(float a) {
        return (float)Math.cos(a);
    }

    private static float frac(float x) {
        return x - (float)Math.floor(x);
    }

    private static void at(PoseStack matrices, Vector3f p, Vector3f target) {
        Vector3f z = new Vector3f((Vector3fc)target).sub((Vector3fc)p).normalize();
        Vector3f x = new Vector3f(0.0f, 1.0f, 0.0f).cross((Vector3fc)z).normalize();
        Vector3f y = new Vector3f((Vector3fc)z).cross((Vector3fc)x);
        matrices.translate(p.x * 0.0625f, p.y * 0.0625f, p.z * 0.0625f);
        matrices.mulPose((Quaternionfc)new Quaternionf().setFromNormalized((Matrix3fc)new Matrix3f((Vector3fc)x, (Vector3fc)y, (Vector3fc)z)));
    }

    static PoseStack from(PoseStack.Pose e) {
        PoseStack m = new PoseStack();
        m.last().pose().set((Matrix4fc)e.pose());
        m.last().normal().set((Matrix3fc)e.normal());
        return m;
    }

    private static Vector3f dragonPath(float u, float t) {
        float a = -u * ((float)Math.PI * 2) * 1.55f - t * ((float)Math.PI * 2) + 1.9f;
        float r = 11.2f + Auras.sin(u * 9.0f - t * ((float)Math.PI * 2) * 2.0f) * 0.5f;
        return new Vector3f(Auras.cos(a) * r, 5.0f + u * 20.0f + Auras.sin(u * 8.0f + t * ((float)Math.PI * 2) * 2.0f) * 1.2f, Auras.sin(a) * r);
    }

    private static void dragon(PoseStack matrices, SubmitNodeCollector queue, int light, float t) {
        VoxModels.Model model = VoxModels.get("spirit_dragon");
        if (model == null) {
            return;
        }
        queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)model.texture()), (e, vc) -> Auras.dragonParts(Auras.from(e), vc, model, light, t, false));
        queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucentEmissive((Identifier)model.texture()), (e, vc) -> Auras.dragonParts(Auras.from(e), vc, model, light, t, true));
    }

    private static void dragonParts(PoseStack m, VertexConsumer vc, VoxModels.Model model, int light, float t, boolean glow) {
        for (int i = 0; i <= 60; ++i) {
            float u;
            boolean head = i == 60;
            float f = u = head ? 0.972f : (float)i / 60.0f * 0.955f;
            Object name = head ? "head" : (i % 3 == 0 && i > 6 ? "f" : "s") + Math.min(5, i / 4);
            VoxModels.Part part = model.part((String)name);
            if (part == null || (glow ? part.glow() : part.solid()).length == 0) continue;
            m.pushPose();
            Auras.at(m, Auras.dragonPath(u, t), Auras.dragonPath(u + 0.004f, t));
            float size = (head ? 1.05f : 0.72f) * 0.0625f;
            if (glow) {
                VoxModels.glow(m.last(), vc, part.glow(), size, -1);
            } else {
                VoxModels.quads(m.last(), vc, part.solid(), size, -1, light);
            }
            m.popPose();
        }
    }

    private static Vector3f soulPath(int i, float t) {
        float a = t * ((float)Math.PI * 2) + (float)i * ((float)Math.PI * 2) / 3.0f;
        return new Vector3f(Auras.cos(a) * 12.0f, (float)(15 + (i == 0 ? 7 : (i == 1 ? -6 : 1))) + Auras.sin(a * 2.0f + (float)i) * 2.5f, Auras.sin(a) * 12.0f);
    }

    private static void souls(PoseStack matrices, SubmitNodeCollector queue, float t) {
        VoxModels.Part skull;
        VoxModels.Model model = VoxModels.get("soul");
        VoxModels.Part part = skull = model == null ? null : model.part("main");
        if (skull == null) {
            return;
        }
        queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)model.texture()), (e, vc) -> {
            PoseStack m = Auras.from(e);
            for (int i = 0; i < 3; ++i) {
                m.pushPose();
                Auras.at(m, Auras.soulPath(i, t), Auras.soulPath(i, t + 0.01f));
                VoxModels.glow(m.last(), vc, skull.solid(), 0.0625f, -1);
                m.popPose();
            }
        });
        queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucentEmissive((Identifier)model.texture()), (e, vc) -> {
            PoseStack m = Auras.from(e);
            for (int i = 0; i < 3; ++i) {
                m.pushPose();
                Auras.at(m, Auras.soulPath(i, t), Auras.soulPath(i, t + 0.01f));
                VoxModels.glow(m.last(), vc, skull.glow(), 0.0625f, -1);
                m.popPose();
            }
        });
        queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE), (e, vc) -> {
            for (int i = 0; i < 3; ++i) {
                for (int j = 0; j < 22; ++j) {
                    Vector3f p = Auras.soulPath(i, t - 0.012f - (float)j * 0.0062f);
                    float w = 1.0f - (float)j / 22.0f;
                    float n = Auras.frac(Auras.rnd(i * 50 + j, 3) + t * 6.0f);
                    float s = (0.4f + 1.5f * w) * (1.0f - n * 0.4f) / 2.0f;
                    int rgb = StyleAssets.mix(-3539969, -16030760, 1.0f - w) & 0xFFFFFF;
                    Auras.cube(e, vc, p.x + (Auras.rnd(i * 50 + j, 1) - 0.5f) * 1.8f, p.y + (Auras.rnd(i * 50 + j, 2) - 0.5f) * 1.8f + n * 1.2f, p.z + (Auras.rnd(i * 50 + j, 4) - 0.5f) * 1.8f, s, 0xBF000000 | rgb);
                }
            }
        });
    }

    private static void petals(PoseStack matrices, SubmitNodeCollector queue, int light, float t) {
        queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE), (e, vc) -> {
            PoseStack m = Auras.from(e);
            for (int i = 0; i < 90; ++i) {
                float u = Auras.frac((float)i / 90.0f + t);
                float a = u * ((float)Math.PI * 2) * 2.0f + (Auras.rnd(i, 1) - 0.5f) * 0.5f;
                float r = 10.5f + (Auras.rnd(i, 2) - 0.5f) * 2.4f + u * 1.5f;
                float s = (0.72f + 0.35f * Auras.rnd(i, 7)) * Math.min(1.0f, Math.min(u, 1.0f - u) * 9.0f) * 0.0625f;
                m.pushPose();
                m.translate(Auras.cos(a) * r * 0.0625f, (u * 35.0f + (Auras.rnd(i, 3) - 0.5f) * 2.6f) * 0.0625f, Auras.sin(a) * r * 0.0625f);
                m.mulPose((Quaternionfc)new Quaternionf().rotationXYZ(Auras.rnd(i, 4) * 6.0f + t * ((float)Math.PI * 2), Auras.rnd(i, 5) * 6.0f + t * ((float)Math.PI * 2) * (float)(i % 2 == 0 ? 1 : -1), Auras.rnd(i, 6) * 6.0f));
                PoseStack.Pose p = m.last();
                for (int side = 1; side >= -1; side -= 2) {
                    float[] q = new float[12];
                    for (int k = 0; k < 4; ++k) {
                        q[k * 3] = PETAL[k][0] * (float)side * s;
                        q[k * 3 + 1] = PETAL[k][1] * s;
                        q[k * 3 + 2] = PETAL[k][2] * s;
                    }
                    Auras.thin(p, vc, q, PINKS[i % 3], light);
                }
                m.popPose();
            }
        });
    }

    private static void planets(PoseStack matrices, SubmitNodeCollector queue, int light, float t) {
        VoxModels.Model model = VoxModels.get("planets");
        if (model == null) {
            return;
        }
        matrices.pushPose();
        matrices.translate(0.0f, 1.0f, 0.0f);
        matrices.mulPose((Quaternionfc)Axis.XP.rotation(0.26f));
        matrices.mulPose((Quaternionfc)Axis.ZP.rotation(-0.16f));
        queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)model.texture()), (e, vc) -> {
            PoseStack m = Auras.from(e);
            for (Object[] planet : PLANETS) {
                VoxModels.Part part = model.part((String)planet[0]);
                if (part == null) continue;
                float a = ((Float)planet[3]).floatValue() + t * ((float)Math.PI * 2) * (float)((Integer)planet[2]).intValue();
                float r = ((Float)planet[1]).floatValue();
                m.pushPose();
                m.translate(Auras.cos(a) * r * 0.0625f, 0.0f, Auras.sin(a) * r * 0.0625f);
                m.mulPose((Quaternionfc)Axis.YP.rotation(t * ((float)Math.PI * 2) * 2.0f));
                VoxModels.quads(m.last(), vc, part.solid(), 0.0625f, -1, light);
                m.popPose();
            }
        });
        queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE), (e, vc) -> {
            for (Object[] planet : PLANETS) {
                float r0 = (((Float)planet[1]).floatValue() - 0.12f) * 0.0625f;
                float r1 = (((Float)planet[1]).floatValue() + 0.12f) * 0.0625f;
                for (int i = 0; i < 72; ++i) {
                    float a0 = (float)i / 72.0f * ((float)Math.PI * 2);
                    float a1 = (float)(i + 1) / 72.0f * ((float)Math.PI * 2);
                    int c = -2136032001;
                    Auras.vertex(e, vc, Auras.cos(a0) * r0, 0.0f, Auras.sin(a0) * r0, c, 0xF000F0, 0.0f, 1.0f, 0.0f);
                    Auras.vertex(e, vc, Auras.cos(a0) * r1, 0.0f, Auras.sin(a0) * r1, c, 0xF000F0, 0.0f, 1.0f, 0.0f);
                    Auras.vertex(e, vc, Auras.cos(a1) * r1, 0.0f, Auras.sin(a1) * r1, c, 0xF000F0, 0.0f, 1.0f, 0.0f);
                    Auras.vertex(e, vc, Auras.cos(a1) * r0, 0.0f, Auras.sin(a1) * r0, c, 0xF000F0, 0.0f, 1.0f, 0.0f);
                }
            }
        });
        matrices.popPose();
    }

    private static void snow(PoseStack matrices, SubmitNodeCollector queue, float t) {
        queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE), (e, vc) -> {
            PoseStack m = Auras.from(e);
            for (int i = 0; i < 68; ++i) {
                boolean flake = i < 24;
                float u = Auras.frac(Auras.rnd(i, 1) - t);
                float a = (float)i * 2.4f + Auras.sin(t * ((float)Math.PI * 2) + (float)i) * 0.18f;
                float r = 9.5f + Auras.rnd(i, 3) * 6.5f;
                float fade = Math.min(1.0f, Math.min(u, 1.0f - u) * 8.0f);
                float x = Auras.cos(a) * r;
                float y = u * 37.0f - 1.0f;
                float z = Auras.sin(a) * r;
                if (!flake) {
                    Auras.cube(e, vc, x, y, z, 0.18f * fade, -1);
                    continue;
                }
                m.pushPose();
                m.translate(x * 0.0625f, y * 0.0625f, z * 0.0625f);
                m.mulPose((Quaternionfc)new Quaternionf().rotationYXZ(0.28f + Auras.sin(t * ((float)Math.PI * 2) + (float)i) * 0.5f + (float)i, 0.0f, t * ((float)Math.PI * 2) * (float)(i % 2 == 0 ? 1 : -1) + (float)i));
                Auras.flake(m.last(), vc, (1.0f + 0.8f * Auras.rnd(i, 2)) * fade, i % 2 == 0);
                m.popPose();
            }
        });
    }

    private static void flake(PoseStack.Pose e, VertexConsumer vc, float r, boolean rich) {
        for (int i = 0; i < 6; ++i) {
            float a = (float)i * ((float)Math.PI * 2) / 6.0f;
            float dx = Auras.cos(a);
            float dy = Auras.sin(a);
            Auras.bar(e, vc, 0.0f, 0.0f, dx * r, dy * r, 0.13f);
            for (int k = 0; k < (rich ? 2 : 1); ++k) {
                float from = r * (rich ? (k == 0 ? 0.45f : 0.72f) : 0.58f);
                float len = r * (rich ? (k == 0 ? 0.42f : 0.28f) : 0.38f);
                for (int side = -1; side <= 1; side += 2) {
                    float b = a + (float)side * ((float)Math.PI * 2) / 6.0f;
                    Auras.bar(e, vc, dx * from, dy * from, dx * from + Auras.cos(b) * len, dy * from + Auras.sin(b) * len, 0.1f);
                }
            }
        }
    }

    private static void bar(PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float x1, float y1, float half) {
        float l = (float)Math.hypot(x1 - x0, y1 - y0);
        if (l < 0.001f) {
            return;
        }
        float nx = -(y1 - y0) / l * half;
        float ny = (x1 - x0) / l * half;
        int c = -1115393;
        Auras.thin(e, vc, new float[]{(x0 + nx) * 0.0625f, (y0 + ny) * 0.0625f, 0.0f, (x0 - nx) * 0.0625f, (y0 - ny) * 0.0625f, 0.0f, (x1 - nx) * 0.0625f, (y1 - ny) * 0.0625f, 0.0f, (x1 + nx) * 0.0625f, (y1 + ny) * 0.0625f, 0.0f}, c, 0xF000F0);
    }

    private static void thin(PoseStack.Pose e, VertexConsumer vc, float[] q, int color, int light) {
        boolean turn = false;
        if (!OutlinePreview.hideName) {
            Vector3f c;
            Vector3f a = e.pose().transformPosition(new Vector3f(q[0], q[1], q[2]));
            Vector3f b = e.pose().transformPosition(new Vector3f(q[3], q[4], q[5])).sub((Vector3fc)a);
            turn = b.cross((Vector3fc)(c = e.pose().transformPosition(new Vector3f(q[6], q[7], q[8])).sub((Vector3fc)a))).dot((Vector3fc)a) > 0.0f;
        }
        for (int i = 0; i < 4; ++i) {
            int k = (turn ? 3 - i : i) * 3;
            Auras.vertex(e, vc, q[k], q[k + 1], q[k + 2], color, light, 0.0f, 1.0f, 0.0f);
        }
    }

    private static void cube(PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, float half, int color) {
        for (float[] f : CUBE) {
            for (int i = 0; i < 12; i += 3) {
                Auras.vertex(e, vc, (x + f[i] * half) * 0.0625f, (y + f[i + 1] * half) * 0.0625f, (z + f[i + 2] * half) * 0.0625f, color, 0xF000F0, 0.0f, 1.0f, 0.0f);
            }
        }
    }

    private static void vertex(PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, int color, int light, float nx, float ny, float nz) {
        vc.addVertex(e, x, y, z).setColor(color).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(nx, ny, nz);
    }
}
