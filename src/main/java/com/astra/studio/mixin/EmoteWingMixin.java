package com.astra.studio.mixin;

import com.astra.studio.emote.Pose;
import com.astra.studio.hit.HurtProgress;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ElytraModel.class})
public abstract class EmoteWingMixin {
   @Shadow
   @Final
   private ModelPart rightWing;
   @Shadow
   @Final
   private ModelPart leftWing;

   @Inject(
      method = {"setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"},
      at = {@At("TAIL")}
   )
   private void astra$emote(HumanoidRenderState state, CallbackInfo ci) {
      if (state instanceof HurtProgress p) {
         Pose.Shot shot = p.astra$emote();
         if (shot != null) {
            shot.wing(this.rightWing);
            shot.wing(this.leftWing);
         }
      }
   }
}
