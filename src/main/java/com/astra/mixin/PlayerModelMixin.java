package com.astra.mixin;

import com.astra.Bend;
import com.astra.Emotes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public class PlayerModelMixin {
   // After vanilla posed the player (walking, swinging...), a running emote takes over.
   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
   private void astra$emote(AvatarRenderState state, CallbackInfo ci) {
      Emotes.pose((PlayerModel)(Object)this, state);
   }

   // An emote bent the elbow: the held item goes with the forearm (the arm box is bent at its middle, 4 px below the pivot).
   @Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"))
   private void astra$handFollowsElbow(AvatarRenderState state, HumanoidArm arm, PoseStack pose, CallbackInfo ci) {
      PlayerModel self = (PlayerModel)(Object)this;
      ModelPart part = arm == HumanoidArm.LEFT ? self.leftArm : self.rightArm;
      Float angle = Bend.angle(part);
      if (angle != null) {
         pose.translate(0.0F, Bend.ELBOW / 16.0F, 0.0F);
         pose.mulPose(Axis.XP.rotation(angle));
         pose.translate(0.0F, -Bend.ELBOW / 16.0F, 0.0F);
      }
   }
}
