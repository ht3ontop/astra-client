package com.astra.studio.cosmetic;

import java.util.function.BiConsumer;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HurtProgress;
import com.astra.studio.online.OnlineCosmetics;
import com.astra.studio.perf.EntityCull;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.component.DataComponents;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   public CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
      super(parent);
   }

   public void submit(PoseStack matrices, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
      if (state instanceof HurtProgress p && !state.isInvisible) {
         if (p.astra$isSelf()) {
            this.draw(matrices, collector, light, state, null);
         } else {
            OnlineCosmetics.Remote remote = p.astra$remote();
            if (remote != null && ModConfig.get().seeOthersCosmetics) {
               if (!EntityCull.cosmeticsHidden(remote.id())) {
                  Cosmetics.drawing = remote;

                  try {
                     this.draw(matrices, collector, light, state, remote);
                  } finally {
                     Cosmetics.drawing = null;
                     PetWalk.remote(null, -1, 0.0F, null);
                  }
               }
            }
         }
      }
   }

   private void draw(PoseStack matrices, SubmitNodeCollector collector, int light, AvatarRenderState state, OnlineCosmetics.Remote remote) {
      PlayerModel model = (PlayerModel)this.getParentModel();
      boolean self = remote == null;
      float walk = Math.min(1.0F, state.walkAnimationSpeed);
      boolean cape = false;
      PetMood.chestArmor = !state.chestEquipment.isEmpty();
      boolean hideCape = ModConfig.get().capeHideElytra && state.chestEquipment.has(DataComponents.GLIDER);

      for (Cosmetics.Slot slot : Cosmetics.Slot.values()) {
         Cosmetics.Def def = Cosmetics.selected(slot);
         if (def != null) {
            if (slot == Cosmetics.Slot.BACK && def.group("cape") != null) {
               if (hideCape) {
                  continue;
               }

               cape = true;
            }

            if (slot != Cosmetics.Slot.AURA || !PartnerHearts.away(def.id(), self ? Minecraft.getInstance().player.getUUID() : remote.id())) {
               if (LightArmor.is(def.id())) {
                  matrices.pushPose();
                  model.root().translateAndRotate(matrices);
                  LightArmor.render(
                     def.id(),
                     model,
                     matrices,
                     state.ageInTicks,
                     !state.headEquipment.isEmpty(),
                     !state.chestEquipment.isEmpty(),
                     !state.legsEquipment.isEmpty(),
                     !state.feetEquipment.isEmpty(),
                     (m, type, geo) -> collector.order(1).submitCustomGeometry(m, type, geo::accept)
                  );
                  matrices.popPose();
               } else {
                  Cosmetics.Baked baked = Cosmetics.baked(def, false);
                  if (def.anchor() == Cosmetics.Anchor.GROUND) {
                     if (self) {
                        PetWalk.use(0);
                        PetWalk.prepare(state);
                        if (!PetWalk.inGui()) {
                           FirstPersonPet.layerDrew = true;
                        }
                     } else {
                        PetWalk.remote(remote.id(), 0, walk, state);
                     }
                  }

                  if (self) {
                     Cosmetics.animateLive(def, baked, state.ageInTicks, walk);
                  } else {
                     Cosmetics.animate(def, baked, state.ageInTicks, walk);
                  }

                  matrices.pushPose();
                  model.root().translateAndRotate(matrices);
                  if (def.anchor() == Cosmetics.Anchor.HEAD) {
                     model.head.translateAndRotate(matrices);
                  } else if (def.anchor() == Cosmetics.Anchor.BODY) {
                     model.body.translateAndRotate(matrices);
                  }

                  fitAroundArmor(def, state, matrices);
                  float lift = Cosmetics.height(def);
                  if (lift != 0.0F) {
                     matrices.translate(0.0F, -lift / 16.0F, 0.0F);
                  }

                  submit(collector, matrices, def, baked, light);
                  if (slot == Cosmetics.Slot.PET) {
                     petHat(collector, matrices, def, baked, light, state.ageInTicks, walk, state.scale);
                  }

                  Auras.Sink sink = (m, type, geo) -> collector.submitCustomGeometry(m, type, geo::accept);
                  if (!self) {
                     sink = Auras.far(sink, Sculpt.auraLevel(matrices));
                  }

                  if (def.slot() == Cosmetics.Slot.AURA) {
                     Auras.Sink late = (m, type, geo) -> collector.order(1).submitCustomGeometry(m, type, geo::accept);
                     Auras.render(def.id(), matrices, state.ageInTicks, self ? late : Auras.far(late, Sculpt.auraLevel(matrices)));
                  }

                  CapeFx.render(def, baked, matrices, state.ageInTicks, sink);
                  matrices.popPose();
               }
            }
         }
      }

      Cosmetics.Def second = Cosmetics.selectedSecond();
      if (second != null) {
         Cosmetics.Baked bakedx = Cosmetics.baked(second, false);
         boolean ground = second.anchor() == Cosmetics.Anchor.GROUND;
         if (ground && self) {
            PetWalk.use(1);
            PetWalk.prepare(state);
            if (!PetWalk.inGui()) {
               FirstPersonPet.layerDrew2 = true;
            }
         } else if (ground) {
            PetWalk.remote(remote.id(), 1, walk, state);
         }

         PetExtras.second = true;

         try {
            if (self) {
               Cosmetics.animateLive(second, bakedx, state.ageInTicks, walk);
            } else {
               Cosmetics.animate(second, bakedx, state.ageInTicks, walk);
            }
         } finally {
            PetExtras.second = false;
            PetWalk.use(0);
         }

         matrices.pushPose();
         model.root().translateAndRotate(matrices);
         if (second.anchor() == Cosmetics.Anchor.HEAD) {
            model.head.translateAndRotate(matrices);
         } else if (second.anchor() == Cosmetics.Anchor.BODY) {
            model.body.translateAndRotate(matrices);
         }

         if (!ground) {
            matrices.scale(-1.0F, 1.0F, 1.0F);
         }

         float liftx = Cosmetics.height(second);
         if (liftx != 0.0F) {
            matrices.translate(0.0F, -liftx / 16.0F, 0.0F);
         }

         submit(collector, matrices, second, bakedx, light);
         petHat(collector, matrices, second, bakedx, light, state.ageInTicks, walk, state.scale);
         matrices.popPose();
      }

      if (!self) {
         PocketPlayer.submitOther(matrices, collector, light, state, model, remote.id(), remote.pocket());
      } else {
         BackWeapons.submit(matrices, collector, light, state, model, cape);
         PocketPlayer.submit(matrices, collector, light, state, model);
      }
   }

   static void fitAroundArmor(Cosmetics.Def def, AvatarRenderState state, PoseStack matrices) {
      if (def.anchor() == Cosmetics.Anchor.HEAD) {
         if (!state.headEquipment.isEmpty()) {
            matrices.scale(1.18F, 1.18F, 1.18F);
         }
      } else if (def.slot() == Cosmetics.Slot.BACK && !state.chestEquipment.isEmpty()) {
         matrices.translate(0.0F, 0.0F, 0.06875F);
      } else if (def.slot() == Cosmetics.Slot.TAIL && (!state.chestEquipment.isEmpty() || !state.legsEquipment.isEmpty())) {
         matrices.translate(0.0F, 0.0F, 0.0625F);
      }
   }

   static void petHat(SubmitNodeCollector collector, PoseStack matrices, Cosmetics.Def pet, Cosmetics.Baked baked, int light, float age, float walk, float size) {
      PetExtras.drawHat(pet, baked, matrices, age, walk, false, (hat, b, m) -> submit(collector, m, hat, b, light));
      PetName.draw(collector, matrices, pet, baked, size);
   }

   static void submit(SubmitNodeCollector collector, PoseStack matrices, Cosmetics.Def def, Cosmetics.Baked baked, int light) {
      Cosmetics.render(def, baked, matrices, light, false, new Cosmetics.Painter() {
         @Override
         public void part(ModelPart part, PoseStack m, Identifier texture, boolean glow) {
            collector.submitModelPart(part, m, Compat.entityCutoutNoCull(texture), glow ? 15728880 : light, OverlayTexture.NO_OVERLAY, null);
         }

         @Override
         public void mesh(PoseStack m, Identifier texture, BiConsumer<Pose, VertexConsumer> geometry) {
            collector.submitCustomGeometry(m, Compat.entityCutoutNoCull(texture), geometry::accept);
         }
      });
   }
}
