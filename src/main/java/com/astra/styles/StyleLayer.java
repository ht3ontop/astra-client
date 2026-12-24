package com.astra.styles;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.item.Items;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.player.PlayerModel;
import com.mojang.math.Axis;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

public class StyleLayer
extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final float PX = 0.0625f;
    private static final int FULL_BRIGHT = 0xF000F0;
    private float limbNow;
    private static float bodyYawNow;
    private static final int BLADES = 10;

    public StyleLayer(RenderLayerParent<AvatarRenderState, PlayerModel> context) {
        super(context);
    }

    @Override
    public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float limbAngle, float limbDistance) {
        java.util.UUID owner = com.astra.Emotes.STATE_OWNER.get(state);
        if (owner == null || state.isInvisible || com.astra.PerfLimits.farCosmetic(state)) {
            return;
        }
        this.limbNow = Math.max(0.0f, Math.min(1.0f, state.walkAnimationSpeed));
        bodyYawNow = state.bodyRot;
        try {
            String head = key(state, owner, "hat");
            if (head != null) {
                this.head(matrices, queue, light, state, head);
            }
            String back = key(state, owner, "back");
            if (back != null) {
                this.back(matrices, queue, light, state, back);
            }
            // 3D wings (Dragon Wings 3D) sit in the Wings slot but are drawn like back items.
            String wings = key(state, owner, "wings");
            if (wings != null) {
                this.back(matrices, queue, light, state, wings);
            }
            String aura = key(state, owner, "aura");
            if (aura != null) {
                matrices.pushPose();
                StyleLayer.standUp(matrices, 24.0f);
                if (!OutlinePreview.hideName) {
                    matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(state.bodyRot));
                }
                Auras.draw(matrices, queue, light, state.ageInTicks, aura);
                matrices.popPose();
            }
        }
        catch (RuntimeException runtimeException) {
            // a broken model must never crash the frame
        }
    }

    /** The 3D model this player wears in that slot, or null (Astra cosmetics with "model3d" in their data). */
    private static String key(AvatarRenderState state, java.util.UUID owner, String kind) {
        com.astra.Cosmetics.Cosmetic c = com.astra.Cosmetics.wornFor(state, owner, kind);
        return c != null && c.data().has("model3d") ? c.data().get("model3d").getAsString() : null;
    }

    private static void vertex(PoseStack.Pose entry, VertexConsumer vc, float x, float y, float z, float u, float v, int color, int light, float nx, float ny, float nz) {
        org.joml.Vector3f n = com.astra.FastVerts.normal(entry, nx, ny, nz, com.astra.FastVerts.nrm());
        com.astra.FastVerts.vertex(vc, entry.pose(), x, y, z, color, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
    }

    private void head(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, String key) {
        matrices.pushPose();
        ((PlayerModel)this.getParentModel()).head.translateAndRotate(matrices);
        switch (key) {
            case "halo": {
                float bob = (float)Math.sin(state.ageInTicks * 0.08f) * 0.5f;
                matrices.translate(0.0f, (-11.5f + bob) * 0.0625f, 0.0f);
                matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(state.ageInTicks * 2.0f));
                int c = 0xFF000000 | StyleAssets.color();
                queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucentEmissive((Identifier)StyleAssets.WHITE), (entry, vc) -> {
                    StyleLayer.ring(entry, vc, 0.2125f, 0.2875f, 0.0f, c, 0xF000F0);
                    StyleLayer.ring(entry, vc, 0.2875f, 0.35f, 0.0f, 0x50000000 | c & 0xFFFFFF, 0xF000F0);
                });
                break;
            }
            case "crown": {
                queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE), (entry, vc) -> {
                    float[][] points;
                    int gold = -14276;
                    int dark = -3634146;
                    float r = 4.35f;
                    StyleLayer.box(entry, vc, -r, -9.6f, -r, r, -8.0f, -r + 0.6f, gold, light);
                    StyleLayer.box(entry, vc, -r, -9.6f, r - 0.6f, r, -8.0f, r, gold, light);
                    StyleLayer.box(entry, vc, -r, -9.6f, -r, -r + 0.6f, -8.0f, r, gold, light);
                    StyleLayer.box(entry, vc, r - 0.6f, -9.6f, -r, r, -8.0f, r, gold, light);
                    for (float[] p : points = new float[][]{{-r, -r}, {r - 0.9f, -r}, {-r, r - 0.9f}, {r - 0.9f, r - 0.9f}, {-0.45f, -r}, {-0.45f, r - 0.9f}, {-r, -0.45f}, {r - 0.9f, -0.45f}}) {
                        StyleLayer.box(entry, vc, p[0], -11.4f, p[1], p[0] + 0.9f, -9.6f, p[1] + 0.9f, dark, light);
                    }
                    StyleLayer.box(entry, vc, -0.6f, -9.2f, -r - 0.2f, 0.6f, -8.4f, -r + 0.2f, -2084774, light);
                    StyleLayer.box(entry, vc, -0.6f, -9.2f, r - 0.2f, 0.6f, -8.4f, r + 0.2f, -11886337, light);
                });
                break;
            }
            case "horns": {
                queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE), (entry, vc) -> {
                    for (int side = -1; side <= 1; side += 2) {
                        float[][] parts = new float[][]{{3.0f, -8.4f, 1.8f}, {3.7f, -9.9f, 1.4f}, {4.5f, -11.2f, 1.1f}, {5.4f, -12.2f, 0.8f}, {6.2f, -12.8f, 0.5f}};
                        for (int i = 0; i < parts.length; ++i) {
                            float[] p = parts[i];
                            float h = p[2] / 2.0f;
                            int col = 0xFF000000 | StyleAssets.mix(-7728092, -14810104, (float)i / (float)(parts.length - 1));
                            StyleLayer.box(entry, vc, (float)side * p[0] - h, p[1] - h, -1.5f - h, (float)side * p[0] + h, p[1] + h, -1.5f + h, col, light);
                        }
                    }
                });
                break;
            }
            case "ears": {
                queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE), (entry, vc) -> {
                    int fur = 0xFF000000 | StyleAssets.color();
                    int dark = 0xFF000000 | StyleAssets.mix(fur, -16777216, 0.35f);
                    for (int side = -1; side <= 1; side += 2) {
                        float x = (float)side * 2.6f;
                        StyleLayer.box(entry, vc, x - 1.5f, -9.4f, -0.5f, x + 1.5f, -8.0f, 0.5f, dark, light);
                        StyleLayer.box(entry, vc, x - 1.0f, -10.6f, -0.45f, x + 1.0f, -9.4f, 0.45f, fur, light);
                        StyleLayer.box(entry, vc, x - 0.5f, -11.5f, -0.4f, x + 0.5f, -10.6f, 0.4f, fur, light);
                        StyleLayer.box(entry, vc, x - 0.7f, -10.3f, -0.55f, x + 0.7f, -8.8f, -0.45f, -24892, light);
                    }
                });
                break;
            }
            case "tophat": {
                queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)StyleAssets.WHITE), (entry, vc) -> {
                    int black = -15198690;
                    int band = 0xFF000000 | StyleAssets.color();
                    StyleLayer.box(entry, vc, -5.5f, -8.7f, -5.5f, 5.5f, -8.0f, 5.5f, black, light);
                    StyleLayer.box(entry, vc, -3.6f, -15.2f, -3.6f, 3.6f, -8.7f, 3.6f, black, light);
                    StyleLayer.box(entry, vc, -3.75f, -10.2f, -3.75f, 3.75f, -8.9f, 3.75f, band, light);
                });
                break;
            }
            case "void_crown": {
                StyleLayer.standUp(matrices, 0.0f);
                matrices.translate(0.0f, (float)Math.sin(state.ageInTicks * 0.08f) * 0.35f * 0.0625f, 0.0f);
                matrices.mulPose((Quaternionfc)Axis.YP.rotation(state.ageInTicks * 0.025f));
                StyleLayer.model(matrices, queue, light, key, "main", -1, 0.85f + 0.15f * (float)Math.sin(state.ageInTicks * 0.1f));
                break;
            }
            case "demon_horns": 
            case "blood_crown": 
            case "thunder_crown": 
            case "shadow_flame": 
            case "rune_circle": {
                StyleLayer.standUp(matrices, 0.0f);
                Heads.draw(matrices, queue, light, key, state.ageInTicks);
                break;
            }
            case "storm_cloud": 
            case "kitsune_mask": 
            case "moon_kabuto": {
                StyleLayer.standUp(matrices, 24.0f);
                Scenes.draw(matrices, queue, light, key, state.ageInTicks);
                break;
            }
            default: {
                BbModels.draw(matrices, queue, light, key);
            }
        }
        matrices.popPose();
    }

    private static void faceViewer(PoseStack matrices) {
        if (OutlinePreview.hideName) {
            matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(180.0f - bodyYawNow));
            return;
        }
        Quaternionf current = matrices.last().pose().getNormalizedRotation(new Quaternionf());
        matrices.mulPose((Quaternionfc)current.invert());
        matrices.mulPose((Quaternionfc)Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
    }

    private static void box(PoseStack.Pose e, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
        int shade = color & 0xFF000000 | StyleAssets.mix(color, -16777216, 0.18f);
        // Pixels -> model units first (the decompiled version scaled half the corners only).
        x0 *= 0.0625f;
        y0 *= 0.0625f;
        z0 *= 0.0625f;
        x1 *= 0.0625f;
        y1 *= 0.0625f;
        z1 *= 0.0625f;
        StyleLayer.face(e, vc, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, color, light, 0.0f, 0.0f, -1.0f);
        StyleLayer.face(e, vc, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, color, light, 0.0f, 0.0f, 1.0f);
        StyleLayer.face(e, vc, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, shade, light, -1.0f, 0.0f, 0.0f);
        StyleLayer.face(e, vc, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, shade, light, 1.0f, 0.0f, 0.0f);
        StyleLayer.face(e, vc, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, color, light, 0.0f, -1.0f, 0.0f);
        StyleLayer.face(e, vc, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, shade, light, 0.0f, 1.0f, 0.0f);
    }

    private static void face(PoseStack.Pose e, VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int color, int light, float nx, float ny, float nz) {
        StyleLayer.vertex(e, vc, ax, ay, az, 0.0f, 0.0f, color, light, nx, ny, nz);
        StyleLayer.vertex(e, vc, bx, by, bz, 1.0f, 0.0f, color, light, nx, ny, nz);
        StyleLayer.vertex(e, vc, cx, cy, cz, 1.0f, 1.0f, color, light, nx, ny, nz);
        StyleLayer.vertex(e, vc, dx, dy, dz, 0.0f, 1.0f, color, light, nx, ny, nz);
    }

    private static void ring(PoseStack.Pose e, VertexConsumer vc, float r0, float r1, float y, int color, int light) {
        int seg = 32;
        for (int i = 0; i < seg; ++i) {
            double a0 = Math.PI * 2 * (double)i / (double)seg;
            double a1 = Math.PI * 2 * (double)(i + 1) / (double)seg;
            float c0 = (float)Math.cos(a0);
            float s0 = (float)Math.sin(a0);
            float c1 = (float)Math.cos(a1);
            float s1 = (float)Math.sin(a1);
            StyleLayer.face(e, vc, c0 * r0, y, s0 * r0, c1 * r0, y, s1 * r0, c1 * r1, y, s1 * r1, c0 * r1, y, s0 * r1, color, light, 0.0f, -1.0f, 0.0f);
        }
    }

    private static void standUp(PoseStack matrices, float y) {
        matrices.translate(0.0f, y * 0.0625f, 0.0f);
        matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(180.0f));
    }

    static void model(PoseStack matrices, SubmitNodeCollector queue, int light, String name, String part, int color, float shine) {
        VoxModels.Part p;
        VoxModels.Model m = VoxModels.get(name);
        VoxModels.Part part2 = p = m == null ? null : m.part(part);
        if (p == null) {
            return;
        }
        if (p.solid().length > 0) {
            queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)m.texture()), (e, vc) -> VoxModels.quads(e, vc, p.solid(), 0.0625f, color, light));
        }
        if (p.glow().length > 0) {
            queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull((Identifier)m.texture()), (e, vc) -> VoxModels.glow(e, vc, p.glow(), 0.0625f, color));
        }
        for (float[] s : p.spots()) {
            StyleLayer.spot(matrices, queue, s[0], s[1], s[2], s[3] / 2.0f, VoxModels.spotColor(s, shine));
        }
    }

    static void spot(PoseStack matrices, SubmitNodeCollector queue, float x, float y, float z, float half, int color) {
        matrices.pushPose();
        matrices.translate(x * 0.0625f, y * 0.0625f, z * 0.0625f);
        StyleLayer.faceViewer(matrices);
        queue.order(1).submitCustomGeometry(matrices, RenderTypes.dragonRays(), (e, vc) -> VoxModels.spot(e, vc, half * 0.0625f, color));
        matrices.popPose();
    }

    private void back(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, String key) {
        boolean cape;
        boolean elytra = state.chestEquipment.is(Items.ELYTRA);
        boolean bl = cape = state.showCape && state.skin != null && state.skin.cape() != null;
        if (elytra && "dragon_wings".equals(key)) {
            return;
        }
        float out = elytra ? 2.2f : (state.chestEquipment.isEmpty() ? (cape ? 1.2f : 0.0f) : (cape ? 2.2f : 1.1f));
        float age = state.ageInTicks;
        matrices.pushPose();
        ((PlayerModel)this.getParentModel()).body.translateAndRotate(matrices);
        StyleLayer.standUp(matrices, 24.0f);
        switch (key) {
            case "dragon_wings": {
                float flap = (float)Math.sin(age * 0.11f) * 0.2f - 0.12f * this.limbNow;
                for (int side = 1; side >= -1; side -= 2) {
                    matrices.pushPose();
                    matrices.translate((float)side * 1.1f * 0.0625f, 1.25f, (-2.5f - out) * 0.0625f);
                    matrices.mulPose((Quaternionfc)Axis.YP.rotation((float)side * (0.42f + flap)));
                    matrices.mulPose((Quaternionfc)Axis.ZP.rotation((float)side * (0.06f + flap * 0.25f)));
                    matrices.scale((float)side * 0.74f, 0.74f, 0.74f);
                    StyleLayer.model(matrices, queue, light, key, "wing", -1, 1.0f);
                    matrices.popPose();
                }
                break;
            }
            case "blade_halo": {
                int rgb = StyleAssets.color();
                int tint = 0xFF000000 | StyleAssets.mix(0xFF000000 | rgb, -1, 0.15f);
                matrices.translate(0.0f, 1.375f, (-5.0f - out) * 0.0625f);
                matrices.scale(0.8f, 0.8f, 0.8f);
                matrices.mulPose((Quaternionfc)Axis.ZP.rotation(age * 0.022f));
                StyleLayer.model(matrices, queue, light, key, "ring", tint, 1.0f);
                for (int i = 0; i < 10; ++i) {
                    matrices.pushPose();
                    matrices.mulPose((Quaternionfc)Axis.ZP.rotation(((float)i + 0.5f) / 10.0f * (float)Math.PI * 2.0f));
                    matrices.translate(0.0f, (8.2f + (float)Math.sin(age * 0.07f + (float)(i * 2)) * 0.6f) * 0.0625f, 0.0f);
                    StyleLayer.model(matrices, queue, light, key, "edge", tint, 1.0f);
                    StyleLayer.model(matrices, queue, light, key, "core", -1, 1.0f);
                    StyleLayer.spot(matrices, queue, 0.0f, 8.0f, 0.0f, 7.0f, 0x48000000 | rgb);
                    matrices.popPose();
                }
                break;
            }
            default: {
                matrices.translate(0.0f, 0.0f, -out * 0.0625f);
                Backs.draw(matrices, queue, light, key, age, this.limbNow);
            }
        }
        matrices.popPose();
    }
}
