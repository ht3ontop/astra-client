package com.astra.looks;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.math.Axis;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import org.joml.Quaternionfc;

public class ModelPreviewRenderer
extends PictureInPictureRenderer<ModelPreviewState> {
    private static final Identifier DIAMOND = Identifier.withDefaultNamespace((String)"textures/entity/equipment/humanoid/diamond.png");
    private static final Identifier DIAMOND_LEGS = Identifier.withDefaultNamespace((String)"textures/entity/equipment/humanoid_leggings/diamond.png");
    private EndCrystalModel crystal;
    private PlayerModel player;
    private HumanoidModel<?> helmet;
    private HumanoidModel<?> chestplate;
    private HumanoidModel<?> leggings;
    private HumanoidModel<?> boots;
    private PlayerModel slimPlayer;

    //#if MC >= 26.1
    //$$ private MultiBufferSource.BufferSource bufferSource;
    //$$
    //$$ public ModelPreviewRenderer() {
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void renderToTexture(ModelPreviewState state, PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector collector) {
    //$$    this.bufferSource = MultiBufferSource.of(collector);
    //$$    this.renderToTexture(state, matrices);
    //$$ }
    //#else
    public ModelPreviewRenderer(MultiBufferSource.BufferSource vertexConsumers) {
        super(vertexConsumers);
    }
    //#endif

    private void drawModel(Model<?> model, Object renderState, PoseStack matrices, RenderType layer, int overlay, int tint) {
        model.renderToBuffer(matrices, this.bufferSource.getBuffer(layer), 0xF000F0, overlay, tint);
    }

    private void drawCustom(PoseStack matrices, RenderType layer, BiConsumer<PoseStack.Pose, VertexConsumer> draw) {
        draw.accept(matrices.last(), this.bufferSource.getBuffer(layer));
    }

    public Class<ModelPreviewState> getRenderStateClass() {
        return ModelPreviewState.class;
    }

    protected String getTextureLabel() {
        return "astra look preview";
    }

    protected float getTranslateY(int height, int windowScaleFactor) {
        return (float)height / 2.0f;
    }

    protected void renderToTexture(ModelPreviewState state, PoseStack matrices) {
        Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        switch (state.kind()) {
            case CRYSTAL: {
                this.renderCrystal(state, matrices);
                break;
            }
            case ARMOR: {
                this.renderArmor(state, matrices);
                break;
            }
            case GLINT: {
                this.renderGlint(state, matrices);
                break;
            }
            case HIT: {
                this.renderHit(state, matrices);
                break;
            }
            case COSMETIC: {
                this.renderCosmetic(state, matrices);
                break;
            }
            case EMOTE: {
                this.renderEmote(state, matrices);
            }
        }
    }

    private void renderCosmetic(ModelPreviewState state, PoseStack matrices) {
        matrices.translate(0.0f, 0.22f, 0.0f);
        this.poseFigure(state, matrices, OverlayTexture.NO_OVERLAY, state.hover(), state.tint() == 1 ? this.slimPlayer() : null);
    }

    private void renderEmote(ModelPreviewState state, PoseStack matrices) {
        this.renderCosmetic(state, matrices);
    }

    private PlayerModel slimPlayer() {
        if (this.slimPlayer == null) {
            this.slimPlayer = new PlayerModel(ModelPreviewRenderer.models().bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        return this.slimPlayer;
    }

    private void drawPart(ModelPart part, PoseStack matrices, RenderType layer) {
        part.render(matrices, this.bufferSource.getBuffer(layer), 0xF000F0, OverlayTexture.NO_OVERLAY);
    }

    private void renderHit(ModelPreviewState state, PoseStack matrices) {
        float cycle = state.time() % 1.5f;
        boolean hurt = cycle < 0.5f;
        int hurtUv = OverlayTexture.pack(OverlayTexture.u(0.0f), OverlayTexture.v(true));
        this.poseFigure(state, matrices, hurt ? hurtUv : OverlayTexture.NO_OVERLAY);
        this.drawArmorSet(matrices, DIAMOND, DIAMOND_LEGS, RenderTypes::armorCutoutNoCull, -1, OverlayTexture.NO_OVERLAY);
    }

    private void renderCrystal(ModelPreviewState state, PoseStack matrices) {
        if (this.crystal == null) {
            this.crystal = new EndCrystalModel(ModelPreviewRenderer.models().bakeLayer(ModelLayers.END_CRYSTAL));
        }
        EndCrystalRenderState rs = new EndCrystalRenderState();
        rs.ageInTicks = state.time() * 20.0f;
        rs.showsBottom = false;
        this.crystal.setupAnim(rs);
        matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(168.0f));
        matrices.translate(0.0f, -1.0f, 0.0f);
        this.drawModel((Model<?>)this.crystal, rs, matrices, RenderTypes.entityCutoutNoCull(state.texture()), OverlayTexture.NO_OVERLAY, -1);
    }

    private void renderArmor(ModelPreviewState state, PoseStack matrices) {
        this.poseFigure(state, matrices, OverlayTexture.NO_OVERLAY);
        this.drawArmorSet(matrices, state.texture(), state.texture2(), RenderTypes::armorCutoutNoCull, state.tint(), OverlayTexture.NO_OVERLAY);
    }

    private void renderGlint(ModelPreviewState state, PoseStack matrices) {
        this.poseFigure(state, matrices, OverlayTexture.NO_OVERLAY);
        this.drawArmorSet(matrices, DIAMOND, DIAMOND_LEGS, RenderTypes::armorCutoutNoCull, -1, OverlayTexture.NO_OVERLAY);
        float offset = state.time() * 0.12f;
        RenderType glint = RenderTypes.energySwirl(state.texture(), offset, offset * 0.6f);
        this.drawArmorSet(matrices, DIAMOND, DIAMOND_LEGS, id -> glint, -1, OverlayTexture.NO_OVERLAY);
    }

    private void poseFigure(ModelPreviewState state, PoseStack matrices, int overlay) {
        this.poseFigure(state, matrices, overlay, 25.0f + (float)Math.sin(state.time() * 0.9f) * 30.0f, null);
    }

    private void poseFigure(ModelPreviewState state, PoseStack matrices, int overlay, float yaw, PlayerModel figure) {
        this.loadModels();
        matrices.mulPose((Quaternionfc)Axis.XP.rotationDegrees(-8.0f));
        matrices.mulPose((Quaternionfc)Axis.YP.rotationDegrees(yaw));
        matrices.translate(0.0f, -0.5f, 0.0f);
        if (state.skin() != null) {
            Object avatar = null;
            this.drawModel((Model<?>)(figure != null ? figure : this.player), avatar, matrices, RenderTypes.entityCutoutNoCull(state.skin()), overlay, -1);
        }
    }

    private void loadModels() {
        if (this.player != null) {
            return;
        }
        EntityModelSet m = ModelPreviewRenderer.models();
        this.player = new PlayerModel(m.bakeLayer(ModelLayers.PLAYER), false);
        this.helmet = new HumanoidModel(m.bakeLayer((ModelLayerLocation)ModelLayers.PLAYER_ARMOR.head()));
        this.chestplate = new HumanoidModel(m.bakeLayer((ModelLayerLocation)ModelLayers.PLAYER_ARMOR.chest()));
        this.leggings = new HumanoidModel(m.bakeLayer((ModelLayerLocation)ModelLayers.PLAYER_ARMOR.legs()));
        this.boots = new HumanoidModel(m.bakeLayer((ModelLayerLocation)ModelLayers.PLAYER_ARMOR.feet()));
    }

    private void drawArmorSet(PoseStack matrices, Identifier armor, Identifier legs, Function<Identifier, RenderType> layer, int tint, int overlay) {
        if (legs != null) {
            this.renderPart(this.leggings, matrices, layer.apply(legs), tint, overlay, p -> {
                p.body.visible = true;
                p.rightLeg.visible = true;
                p.leftLeg.visible = true;
            });
        }
        if (armor != null) {
            this.renderPart(this.boots, matrices, layer.apply(armor), tint, overlay, p -> {
                p.rightLeg.visible = true;
                p.leftLeg.visible = true;
            });
            this.renderPart(this.chestplate, matrices, layer.apply(armor), tint, overlay, p -> {
                p.body.visible = true;
                p.rightArm.visible = true;
                p.leftArm.visible = true;
            });
            this.renderPart(this.helmet, matrices, layer.apply(armor), tint, overlay, p -> {
                p.head.visible = true;
                p.hat.visible = true;
            });
        }
    }

    private void renderPart(HumanoidModel<?> model, PoseStack matrices, RenderType layer, int tint, int overlay, Consumer<HumanoidModel<?>> show) {
        model.head.visible = false;
        model.hat.visible = false;
        model.body.visible = false;
        model.rightArm.visible = false;
        model.leftArm.visible = false;
        model.rightLeg.visible = false;
        model.leftLeg.visible = false;
        show.accept(model);
        Object figure = null;
        this.drawModel((Model<?>)model, figure, matrices, layer, overlay, tint);
    }

    private static EntityModelSet models() {
        return Minecraft.getInstance().getEntityModels();
    }
}
