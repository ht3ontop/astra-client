package com.astra.studio.preview;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import com.astra.studio.compat.Compat;
import com.astra.studio.cosmetic.Auras;
import com.astra.studio.cosmetic.CapeFx;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.LightArmor;
import com.astra.studio.cosmetic.PetExtras;
import com.astra.studio.cosmetic.PocketPlayer;
import com.astra.studio.emote.EmoteProps;
import com.astra.studio.emote.Emotes;
import com.astra.studio.glow.CrystalGlow;
import com.astra.studio.hit.HitColor;
import com.astra.studio.hit.HurtProgress;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.math.Axis;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import com.mojang.blaze3d.platform.Lighting.Entry;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;

public class ModelPreviewRenderer extends PictureInPictureRenderer<ModelPreviewState> {
   private static final Identifier DIAMOND = Identifier.withDefaultNamespace("textures/entity/equipment/humanoid/diamond.png");
   private static final Identifier DIAMOND_LEGS = Identifier.withDefaultNamespace("textures/entity/equipment/humanoid_leggings/diamond.png");
   private EndCrystalModel crystal;
   private CrystalGlow.CoreModel[] crystalGlow;
   private PlayerModel player;
   private HumanoidModel<?> helmet;
   private HumanoidModel<?> chestplate;
   private HumanoidModel<?> leggings;
   private HumanoidModel<?> boots;
   private final Cosmetics.Painter painter = new Cosmetics.Painter() {
      @Override
      public void part(ModelPart part, PoseStack m, Identifier texture, boolean glow) {
         ModelPreviewRenderer.this.drawPart(part, m, Compat.entityCutoutNoCull(texture));
      }

      @Override
      public void mesh(PoseStack m, Identifier texture, BiConsumer<Pose, VertexConsumer> geometry) {
         geometry.accept(m.last(), ModelPreviewRenderer.this.bufferSource.getBuffer(Compat.entityCutoutNoCull(texture)));
      }
   };
   private PlayerModel slimPlayer;

   //#if MC >= 26.1
   //$$ private BufferSource bufferSource;
   //$$
   //$$ public ModelPreviewRenderer() {
   //$$ }
   //$$
   //$$ @Override
   //$$ protected void renderToTexture(ModelPreviewState state, PoseStack matrices, net.minecraft.client.renderer.SubmitNodeCollector collector) {
   //$$    this.bufferSource = com.astra.compat.MultiBufferSource.of(collector);
   //$$    this.renderToTexture(state, matrices);
   //$$ }
   //#else
   public ModelPreviewRenderer(BufferSource vertexConsumers) {
      super(vertexConsumers);
   }
   //#endif

   private void drawModel(Model<?> model, Object renderState, PoseStack matrices, RenderType layer, int overlay, int tint) {
      model.renderToBuffer(matrices, this.bufferSource.getBuffer(layer), 15728880, overlay, tint);
   }

   private void drawCustom(PoseStack matrices, RenderType layer, BiConsumer<Pose, VertexConsumer> draw) {
      draw.accept(matrices.last(), this.bufferSource.getBuffer(layer));
   }

   public Class<ModelPreviewState> getRenderStateClass() {
      return ModelPreviewState.class;
   }

   protected String getTextureLabel() {
      return "astra model preview";
   }

   protected float getTranslateY(int height, int windowScaleFactor) {
      return height / 2.0F;
   }

   protected void renderToTexture(ModelPreviewState state, PoseStack matrices) {
      Minecraft.getInstance().gameRenderer.getLighting().setupFor(Entry.ENTITY_IN_UI);
      switch (state.kind()) {
         case CRYSTAL:
            this.renderCrystal(state, matrices);
            break;
         case ARMOR:
            this.renderArmor(state, matrices);
            break;
         case GLINT:
            this.renderGlint(state, matrices);
            break;
         case HIT:
            this.renderHit(state, matrices);
            break;
         case COSMETIC:
            this.renderCosmetic(state, matrices);
            break;
         case EMOTE:
            this.renderEmote(state, matrices);
      }
   }

   private void renderCosmetic(ModelPreviewState state, PoseStack matrices) {
      boolean slim = state.tint() == 1;
      String ids = state.extra() == null ? "" : state.extra();
      if (ids.startsWith("%")) {
         this.renderPetHead(state, matrices, ids.substring(1));
      } else {
         boolean closeUp = ids.startsWith("!");
         if (closeUp) {
            ids = ids.substring(1);
         }

         boolean tall = ids.startsWith("^");
         if (tall) {
            ids = ids.substring(1);
         }

         matrices.translate(0.0F, closeUp ? 0.95F : (tall ? 0.45F : 0.22F), 0.0F);
         PlayerModel figure = slim ? this.slimPlayer() : null;
         // close-up (the Wardrobe cards): only the cosmetic, posed where it sits, without the player around it
         this.poseFigure(state, matrices, OverlayTexture.NO_OVERLAY, state.hover(), figure, !closeUp);
         PlayerModel model = figure != null ? figure : this.player;
         // Where the head's middle sits on the card: a close-up puts the cosmetic's middle there instead.
         org.joml.Vector3f target = null;
         if (closeUp) {
            matrices.pushPose();
            model.head.translateAndRotate(matrices);
            target = matrices.last().pose().transformPosition(new org.joml.Vector3f(0.0F, -0.25F, 0.0F));
            // the 4th value: how long half a block (the head) is on the card, the size a close-up may fill
            org.joml.Vector3f top = matrices.last().pose().transformPosition(new org.joml.Vector3f(0.0F, -0.5F, 0.0F));
            org.joml.Vector3f bottom = matrices.last().pose().transformPosition(new org.joml.Vector3f(0.0F, 0.0F, 0.0F));
            this.headSize = top.distance(bottom);
            // the head's middle sits a bit under the card's middle: lift the close-up's middle onto it
            target.add(new org.joml.Vector3f(top).sub(bottom).mul(0.42F));
            matrices.popPose();
         }

         if (!ids.isEmpty()) {
            for (String id : ids.split(",")) {
               if (id.equals("#pocket")) {
                  PocketPlayer.preview(matrices, model, slim, state.time() * 20.0F, (part, layer) -> this.drawPart(part, matrices, layer));
               } else {
                  boolean second = id.startsWith("~");
                  if (second) {
                     id = id.substring(1);
                  }

                  Cosmetics.Def def = Cosmetics.byId(id);
                  if (def != null) {
                     if (LightArmor.is(def.id())) {
                        LightArmor.render(def.id(), model, matrices, state.time() * 20.0F, false, false, false, false, (m, type, raw) -> {
                           BiConsumer<Pose, VertexConsumer> geo = Auras.menu(raw);
                           geo.accept(m.last(), this.bufferSource.getBuffer(type));
                        });
                     } else {
                        Cosmetics.Baked baked = Cosmetics.bakedPreviewSoon(def);
                        if (baked == null) {
                           continue; // baked in a later frame (bake budget per frame)
                        }
                        Cosmetics.animate(def, baked, state.time() * 20.0F, 0.0F);
                        matrices.pushPose();
                        if (def.anchor() == Cosmetics.Anchor.HEAD) {
                           model.head.translateAndRotate(matrices);
                        } else if (def.anchor() == Cosmetics.Anchor.BODY) {
                           model.body.translateAndRotate(matrices);
                        }

                        if (second) {
                           matrices.scale(-1.0F, 1.0F, 1.0F);
                        }

                        float lift = Cosmetics.height(def);
                        if (lift != 0.0F) {
                           matrices.translate(0.0F, -lift / 16.0F, 0.0F);
                        }

                        if (target != null) {
                           centre(baked, matrices, target);
                        }

                        Cosmetics.render(def, baked, matrices, 15728880, true, this.painter);
                        if (def.slot() == Cosmetics.Slot.PET) {
                           PetExtras.drawHat(
                              def, baked, matrices, state.time() * 20.0F, 0.0F, true, (hat, b, m) -> Cosmetics.render(hat, b, m, 15728880, true, this.painter)
                           );
                        }

                        if (def.slot() == Cosmetics.Slot.AURA) {
                           Auras.render(def.id(), matrices, state.time() * 20.0F, (m, type, raw) -> {
                              BiConsumer<Pose, VertexConsumer> geo = Auras.menu(raw);
                              geo.accept(m.last(), this.bufferSource.getBuffer(type));
                           });
                        }

                        CapeFx.render(def, baked, matrices, state.time() * 20.0F, (m, type, raw) -> {
                           BiConsumer<Pose, VertexConsumer> geo = Auras.menu(raw);
                           geo.accept(m.last(), this.bufferSource.getBuffer(type));
                        });
                        matrices.popPose();
                     }
                  }
               }
            }
         }
      }
   }

   private void renderPetHead(ModelPreviewState state, PoseStack matrices, String ids) {
      String[] p = ids.split("\\|", -1);
      Cosmetics.Def pet = Cosmetics.byId(p[0]);
      if (pet != null) {
         Cosmetics.Def hat = p.length > 1 && !p[1].isEmpty() ? Cosmetics.byId(p[1]) : null;
         Cosmetics.Def extra = p.length > 2 && !p[2].isEmpty() ? Cosmetics.byId(p[2]) : null;
         float age = state.time() * 20.0F;
         Cosmetics.Baked baked = Cosmetics.baked(pet, true);
         Cosmetics.animate(pet, baked, age, 0.0F);
         float[] head = PetExtras.headPoint(pet, baked);
         if (head != null) {
            matrices.mulPose(Axis.XP.rotationDegrees(-14.0F));
            matrices.mulPose(Axis.YP.rotationDegrees(state.hover()));
            float k = 1.0F / Math.max(0.05F, head[3]);
            matrices.scale(k, k, k);
            matrices.translate(-head[0], -head[1], -head[2]);
            Cosmetics.render(pet, baked, matrices, 15728880, true, this.painter);
            PetExtras.drawHatAs(pet, hat, extra, baked, matrices, age, 0.0F, true, (h, b, m) -> Cosmetics.render(h, b, m, 15728880, true, this.painter));
         }
      }
   }

   private void renderEmote(ModelPreviewState state, PoseStack matrices) {
      this.loadModels();
      PlayerModel figure = state.tint() == 1 ? this.slimPlayer() : this.player;
      AvatarRenderState avatar = new AvatarRenderState();
      ((HurtProgress)avatar).astra$setEmote(Emotes.preview(state.extra(), state.time()));
      matrices.translate(0.0F, 0.2F, 0.0F);
      matrices.mulPose(Axis.XP.rotationDegrees(-8.0F));
      matrices.mulPose(Axis.YP.rotationDegrees(state.hover()));
      matrices.translate(0.0F, -0.5F, 0.0F);
      figure.setupAnim(avatar);
      this.drawModel(figure, avatar, matrices, Compat.entityCutoutNoCull(state.skin()), OverlayTexture.NO_OVERLAY, -1);
      figure.resetPose();
      EmoteProps.preview(state.extra(), state.time(), matrices, (m, type, raw) -> {
         BiConsumer<Pose, VertexConsumer> geo = Auras.menu(raw);
         geo.accept(m.last(), this.bufferSource.getBuffer(type));
      });
   }

   private PlayerModel slimPlayer() {
      if (this.slimPlayer == null) {
         this.slimPlayer = new PlayerModel(models().bakeLayer(ModelLayers.PLAYER_SLIM), true);
      }

      return this.slimPlayer;
   }

   private void drawPart(ModelPart part, PoseStack matrices, RenderType layer) {
      part.render(matrices, this.bufferSource.getBuffer(layer), 15728880, OverlayTexture.NO_OVERLAY);
   }

   /**
    * The kill / death / mace effect previews: the player (your skin) stands, gets hit (red), falls over like a
    * player dying, and is gone when the effect plays. extra "die" or "mace:<lift>"; time = seconds into the loop.
    */
   private void renderVictim(ModelPreviewState state, PoseStack matrices) {
      this.loadModels();
      PlayerModel figure = state.tint() == 1 ? this.slimPlayer() : this.player;
      String ex = state.extra();
      int overlay = OverlayTexture.NO_OVERLAY;
      if (ex.startsWith("die")) {
         float after = state.time() - 0.45F;
         if (after > 0.8F) {
            return;
         }

         if (after >= 0.0F && after < 0.45F) {
            overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), HitColor.row(1.0F));
         }

         float fall = after <= 0.0F ? 0.0F : Math.min(1.0F, after / 0.4F);
         fall = fall * fall;
         matrices.mulPose(Axis.XP.rotationDegrees(-8.0F));
         matrices.mulPose(Axis.YP.rotationDegrees(state.hover()));
         matrices.translate(0.0F, -0.5F, 0.0F);
         matrices.translate(0.0F, 1.5F, 0.0F);
         matrices.mulPose(Axis.ZP.rotationDegrees(fall * 90.0F));
         matrices.translate(0.0F, -1.5F, 0.0F);
      } else {
         float lift = 0.0F;
         try {
            lift = Float.parseFloat(ex.substring(ex.indexOf(':') + 1));
         } catch (RuntimeException ignored) {
         }

         matrices.mulPose(Axis.XP.rotationDegrees(-8.0F));
         matrices.mulPose(Axis.YP.rotationDegrees(state.hover()));
         matrices.translate(0.0F, -0.5F - lift, 0.0F);
      }

      AvatarRenderState avatar = new AvatarRenderState();
      figure.setupAnim(avatar);
      this.drawModel(figure, avatar, matrices, Compat.entityCutoutNoCull(state.skin()), overlay, -1);
      figure.resetPose();
   }

   private void renderHit(ModelPreviewState state, PoseStack matrices) {
      if (state.extra() != null && (state.extra().startsWith("die") || state.extra().startsWith("mace"))) {
         this.renderVictim(state, matrices);
         return;
      }

      float cycle = state.time() % 1.5F;
      boolean hurt = cycle < 0.5F;
      int hurtUv = OverlayTexture.pack(OverlayTexture.u(0.0F), HitColor.row(1.0F - cycle / 0.5F));
      this.poseFigure(state, matrices, hurt && HitColor.previewBody() ? hurtUv : OverlayTexture.NO_OVERLAY);
      boolean armor = hurt && HitColor.previewArmor();
      this.drawArmorSet(
         matrices, DIAMOND, DIAMOND_LEGS, armor ? Compat::entityCutoutNoCull : Compat::armorCutoutNoCull, -1, armor ? hurtUv : OverlayTexture.NO_OVERLAY
      );
   }

   private void renderCrystal(ModelPreviewState state, PoseStack matrices) {
      if (this.crystal == null) {
         this.crystal = new EndCrystalModel(models().bakeLayer(ModelLayers.END_CRYSTAL));
      }

      EndCrystalRenderState rs = new EndCrystalRenderState();
      rs.ageInTicks = state.time() * 20.0F;
      rs.showsBottom = false;
      this.crystal.setupAnim(rs);
      matrices.mulPose(Axis.XP.rotationDegrees(168.0F));
      matrices.translate(0.0F, -1.0F, 0.0F);
      this.drawModel(this.crystal, rs, matrices, Compat.entityCutoutNoCull(state.texture()), OverlayTexture.NO_OVERLAY, -1);
      float glow = CrystalGlow.intensity();
      if (glow > 0.01F) {
         if (this.crystalGlow == null) {
            this.crystalGlow = new CrystalGlow.CoreModel[CrystalGlow.LAYERS];

            for (int i = 0; i < CrystalGlow.LAYERS; i++) {
               this.crystalGlow[i] = new CrystalGlow.CoreModel(models().bakeLayer(ModelLayers.END_CRYSTAL), i);
            }
         }

         for (int i = 0; i < this.crystalGlow.length; i++) {
            this.crystalGlow[i].setupAnim(rs);
            this.drawModel(
               this.crystalGlow[i], rs, matrices, Compat.energySwirl(state.texture(), 0.0F, 0.0F), OverlayTexture.NO_OVERLAY, CrystalGlow.tint(i, glow)
            );
         }

         matrices.pushPose();
         matrices.translate(0.0F, this.crystal.outerGlass.y / 16.0F, 0.0F);
         matrices.mulPose(Axis.XP.rotationDegrees(-168.0F));
         int color = CrystalGlow.haloTint(CrystalGlow.previewColor(state.texture()), glow);
         float radius = CrystalGlow.haloRadius(glow) / 2.0F;
         this.drawCustom(matrices, Compat.glow(CrystalGlow.HALO), (pose, consumer) -> CrystalGlow.halo(consumer, pose, radius, color));
         matrices.popPose();
      }
   }

   private void renderArmor(ModelPreviewState state, PoseStack matrices) {
      this.poseFigure(state, matrices, OverlayTexture.NO_OVERLAY);
      this.drawArmorSet(matrices, state.texture(), state.texture2(), Compat::armorCutoutNoCull, state.tint(), OverlayTexture.NO_OVERLAY);
   }

   private void renderGlint(ModelPreviewState state, PoseStack matrices) {
      this.poseFigure(state, matrices, OverlayTexture.NO_OVERLAY);
      this.drawArmorSet(matrices, DIAMOND, DIAMOND_LEGS, Compat::armorCutoutNoCull, -1, OverlayTexture.NO_OVERLAY);
      float offset = state.time() * 0.12F;
      RenderType glint = Compat.energySwirl(state.texture(), offset, offset * 0.6F);
      this.drawArmorSet(matrices, DIAMOND, DIAMOND_LEGS, id -> glint, -1, OverlayTexture.NO_OVERLAY);
   }

   /** Close-up card: moves (and if big, shrinks) the cosmetic so its middle sits on the card's middle, whatever part it is worn on. */
   private float headSize = 1.0F;

   private void centre(Cosmetics.Baked baked, PoseStack matrices, org.joml.Vector3f target) {
      float headSize = this.headSize;
      float[] b = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
      org.joml.Vector3f v = new org.joml.Vector3f();
      baked.normal.visit(matrices, (pose, path, index, cube) -> {
         for (int i = 0; i < 8; i++) {
            v.set((i & 1) == 0 ? cube.minX : cube.maxX, (i & 2) == 0 ? cube.minY : cube.maxY, (i & 4) == 0 ? cube.minZ : cube.maxZ).div(16.0F);
            pose.pose().transformPosition(v);
            b[0] = Math.min(b[0], v.x);
            b[1] = Math.min(b[1], v.y);
            b[2] = Math.min(b[2], v.z);
            b[3] = Math.max(b[3], v.x);
            b[4] = Math.max(b[4], v.y);
            b[5] = Math.max(b[5], v.z);
         }
      });
      if (b[0] > b[3]) {
         return;
      }

      // Fill the card (CardPreview): as tall as the card allows (a cape ~38 of the 44 px), and as wide; the width
      // is taken over x and z together so the size doesn't pulse while the card sways. Small items grow too.
      float tall = Math.max(1.0E-4F, b[4] - b[1]);
      float wide = Math.max(1.0E-4F, (float)Math.hypot(b[3] - b[0], b[5] - b[2]));
      // 2.2 head sizes tall (was 2.5: tall items like the top hat and the kitten lost their tops on the card)
      float k = Math.min(Math.min(headSize * 2.2F / tall, headSize * 3.4F / wide), 3.0F);
      org.joml.Matrix4f m = matrices.last().pose();
      m.translateLocal(-(b[0] + b[3]) / 2.0F, -(b[1] + b[4]) / 2.0F, -(b[2] + b[5]) / 2.0F);
      m.scaleLocal(k);
      m.translateLocal(target.x, target.y, target.z);
   }

   private void poseFigure(ModelPreviewState state, PoseStack matrices, int overlay) {
      this.poseFigure(state, matrices, overlay, 25.0F + (float)Math.sin(state.time() * 0.9F) * 30.0F, null);
   }

   private void poseFigure(ModelPreviewState state, PoseStack matrices, int overlay, float yaw, PlayerModel figure) {
      this.poseFigure(state, matrices, overlay, yaw, figure, true);
   }

   private void poseFigure(ModelPreviewState state, PoseStack matrices, int overlay, float yaw, PlayerModel figure, boolean body) {
      this.loadModels();
      matrices.mulPose(Axis.XP.rotationDegrees(-8.0F));
      matrices.mulPose(Axis.YP.rotationDegrees(yaw));
      matrices.translate(0.0F, -0.5F, 0.0F);
      if (body && state.skin() != null) {
         Object avatar = null;
         this.drawModel(figure != null ? figure : this.player, avatar, matrices, Compat.entityCutoutNoCull(state.skin()), overlay, -1);
      }
   }

   private void loadModels() {
      if (this.player == null) {
         EntityModelSet m = models();
         this.player = new PlayerModel(m.bakeLayer(ModelLayers.PLAYER), false);
         this.helmet = new HumanoidModel(m.bakeLayer((ModelLayerLocation)ModelLayers.PLAYER_ARMOR.head()));
         this.chestplate = new HumanoidModel(m.bakeLayer((ModelLayerLocation)ModelLayers.PLAYER_ARMOR.chest()));
         this.leggings = new HumanoidModel(m.bakeLayer((ModelLayerLocation)ModelLayers.PLAYER_ARMOR.legs()));
         this.boots = new HumanoidModel(m.bakeLayer((ModelLayerLocation)ModelLayers.PLAYER_ARMOR.feet()));
      }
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
      this.drawModel(model, figure, matrices, layer, overlay, tint);
   }

   private static EntityModelSet models() {
      return Minecraft.getInstance().getEntityModels();
   }
}
