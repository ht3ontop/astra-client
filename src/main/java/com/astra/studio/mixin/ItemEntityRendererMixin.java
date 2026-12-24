package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ground.GroundItems;
import com.astra.studio.ground.ItemGlow;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemEntityRenderer.class})
public class ItemEntityRendererMixin {
   @Unique
   private static float astra$faceYaw = Float.NaN;
   @Unique
   private static float astra$facePitch;
   @Unique
   private static float astra$centerY;
   @Unique
   private static PoseStack astra$pose;
   private static final String RENDER = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V";

   @Inject(
      method = {"extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V"},
      at = {@At("TAIL")}
   )
   private void astra$groundScale(ItemEntity entity, ItemEntityRenderState state, float tickProgress, CallbackInfo ci) {
      ((GroundItems.Holder)state).astra$setGroundScale(GroundItems.scale(entity.getItem()));
      int glow = ItemGlow.outline();
      if (glow != 0) {
         state.outlineColor = glow;
      }

      if (!ModConfig.get().groundItemShadow && AccessControl.isAllowed()) {
         state.shadowRadius = 0.0F;
      }
   }

   @Inject(
      method = {"submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"},
      at = {@At("HEAD")}
   )
   private void astra$scaleStart(ItemEntityRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera, CallbackInfo ci) {
      astra$faceYaw = camera != null && camera.pos != null
         ? GroundItems.faceYaw(state.x, state.z, camera.pos.x, camera.pos.z)
         : Float.NaN;
      if (!Float.isNaN(astra$faceYaw)) {
         AABB box = state.item.getModelBoundingBox();
         astra$centerY = (float)((box.minY + box.maxY) / 2.0);
         float size = ((GroundItems.Holder)state).astra$groundScale();
         astra$facePitch = GroundItems.facePitch(
            state.x,
            state.y + 0.3 * size,
            state.z,
            camera.pos.x,
            camera.pos.y,
            camera.pos.z
         );
         astra$pose = matrices;
      }

      float s = ((GroundItems.Holder)state).astra$groundScale();
      if (s != 1.0F) {
         matrices.pushPose();
         matrices.scale(s, s, s);
      }
   }

   @WrapOperation(
      method = {"submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"
      )}
   )
   private float astra$faceYou(float age, float bobOffset, Operation<Float> original) {
      if (Float.isNaN(astra$faceYaw)) {
         return (Float)original.call(new Object[]{age, bobOffset});
      } else {
         PoseStack m = astra$pose;
         if (m == null) {
            return astra$faceYaw;
         } else {
            m.mulPose(Axis.YP.rotation(astra$faceYaw));
            m.translate(0.0F, astra$centerY, 0.0F);
            m.mulPose(Axis.XP.rotation(astra$facePitch));
            m.translate(0.0F, -astra$centerY, 0.0F);
            return 0.0F;
         }
      }
   }

   @Inject(
      method = {"submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"},
      at = {@At("RETURN")}
   )
   private void astra$scaleEnd(ItemEntityRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera, CallbackInfo ci) {
      astra$pose = null;
      if (((GroundItems.Holder)state).astra$groundScale() != 1.0F) {
         matrices.popPose();
      }
   }
}
