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
    private static final Identifier NETHERITE = Identifier.withDefaultNamespace("textures/entity/equipment/humanoid/netherite.png");
    private static final Identifier NETHERITE_LEGS = Identifier.withDefaultNamespace("textures/entity/equipment/humanoid_leggings/netherite.png");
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
        VertexConsumer out = this.bufferSource.getBuffer(layer);
        if (layer == this.glintSource && layer != null) {
            this.glintUv.to = out;
            out = this.glintUv;
        }
        model.renderToBuffer(matrices, out, 0xF000F0, overlay, tint);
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
            case ARMOR_GLINT: {
                this.renderArmorGlint(state, matrices);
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

    /**
     * Visuals > Armor Glint: a netherite set with the worn-armour glint of kind 1 (Blast Prot) or 2 (Prot). Same texture,
     * scale (0.16), 10 degree turn and scroll speed as Minecraft's armour glint, drawn additive (Minecraft's own glint
     * pipeline draws nothing inside a menu picture).
     */
    private void renderArmorGlint(ModelPreviewState state, PoseStack matrices) {
        this.poseFigure(state, matrices, OverlayTexture.NO_OVERLAY, 30.0f + (float)Math.sin(state.time() * 0.7f) * 28.0f, null);
        // netherite: a coloured glint shows clearly on it (on bright diamond red and blue wash out to white)
        // the steady Blast Prot glow colours the armour itself like in the world (-1 otherwise)
        this.drawArmorSet(matrices, NETHERITE, NETHERITE_LEGS, RenderTypes::armorCutoutNoCull, com.astra.studio.glow.BlastGlint.previewArmorColor(state.tint()), OverlayTexture.NO_OVERLAY);
        Identifier tex = com.astra.studio.glow.BlastGlint.previewArmorTexture(state.tint());
        if (tex == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long l = (long)(net.minecraft.util.Util.getMillis() * mc.options.glintSpeed().get() * 8.0);
        float f = (float)(l % 110000L) / 110000.0f;
        float g = (float)(l % 30000L) / 30000.0f;
        float c = (float)Math.cos(0.17453292f) * 0.16f;
        float sn = (float)Math.sin(0.17453292f) * 0.16f;
        this.glintUv.set(c, sn, -f, g);
        int grey = Math.round(255.0f * Math.min(1.0f, mc.options.glintStrength().get().floatValue()));
        int tint = 0xFF000000 | grey << 16 | grey << 8 | grey;
        if (tex != this.glintTex) {
            // one render type per glint texture (it only changes with the setting)
            this.glintTex = tex;
            this.glintType = RenderTypes.energySwirl(tex, 0.0f, 0.0f);
        }
        this.glintSource = this.glintType;
        // a hair bigger than the armour, so the glint lies on top of it instead of flickering with it
        matrices.pushPose();
        matrices.scale(1.012f, 1.006f, 1.012f);
        this.drawArmorSet(matrices, NETHERITE, NETHERITE_LEGS, this.glintLayerFn, tint, OverlayTexture.NO_OVERLAY);
        matrices.popPose();
        this.glintSource = null;
    }

    /** Set while the glint layer is drawn: drawModel then writes through glintUv (the glint's texture turn and scroll). */
    private RenderType glintSource;
    private Identifier glintTex;
    private RenderType glintType;
    private final Function<Identifier, RenderType> glintLayerFn = id -> this.glintSource;
    private final GlintUv glintUv = new GlintUv();

    /** Passes vertices on, with the texture coordinates turned, scaled and scrolled like Minecraft's glint texturing. */
    private static final class GlintUv implements VertexConsumer {
        VertexConsumer to;
        private float c;
        private float s;
        private float du;
        private float dv;

        void set(float c, float s, float du, float dv) {
            this.c = c;
            this.s = s;
            this.du = du;
            this.dv = dv;
        }

        public VertexConsumer addVertex(float x, float y, float z) {
            this.to.addVertex(x, y, z);
            return this;
        }

        public VertexConsumer setColor(int r, int g, int b, int a) {
            this.to.setColor(r, g, b, a);
            return this;
        }

        public VertexConsumer setColor(int color) {
            this.to.setColor(color);
            return this;
        }

        public VertexConsumer setUv(float u, float v) {
            this.to.setUv(this.c * u - this.s * v + this.du, this.s * u + this.c * v + this.dv);
            return this;
        }

        public VertexConsumer setUv1(int u, int v) {
            this.to.setUv1(u, v);
            return this;
        }

        public VertexConsumer setUv2(int u, int v) {
            this.to.setUv2(u, v);
            return this;
        }

        //#if MC >= 26.3
        //$$ public VertexConsumer setUv3(float u, float v) {
        //$$     this.to.setUv3(u, v);
        //$$     return this;
        //$$ }
        //#endif

        public VertexConsumer setNormal(float x, float y, float z) {
            this.to.setNormal(x, y, z);
            return this;
        }

        public VertexConsumer setLineWidth(float width) {
            this.to.setLineWidth(width);
            return this;
        }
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
