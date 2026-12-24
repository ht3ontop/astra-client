package com.astra.studio.mixin;

import com.astra.studio.emote.Pose;
import com.astra.studio.hit.HurtProgress;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.model.HumanoidModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HumanoidModel.class})
public abstract class EmotePoseMixin {
   @Inject(
      method = {"setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V"},
      at = {@At("TAIL")}
   )
   private void astra$emote(HumanoidRenderState state, CallbackInfo ci) {
      if (state instanceof HurtProgress p) {
         Pose.Shot shot = p.astra$emote();
         if (shot != null) {
            shot.apply((HumanoidModel<?>)(Object)this);
         }
      }
   }
}
