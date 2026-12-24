package com.astra.mixin;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An Astra cape worn as an elytra: the wings are drawn thin. The vanilla box is 4 pixels thick and
 * only looks thin because its edges are see-through; a cape fills them, so it looked like a slab.
 */
@Mixin(ElytraModel.class)
public abstract class ElytraThinMixin {
   // Wings now have their real shape (Cosmetics.withElytra), so they are drawn as thick as the vanilla ones.
   private static final float THIN = 1.0F;

   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
   private void astra$thinWings(HumanoidRenderState state, CallbackInfo ci) {
      boolean astraCape = state instanceof AvatarRenderState avatar && avatar.skin != null && avatar.skin.elytra() != null
         && avatar.skin.elytra().texturePath().getNamespace().equals("astra");
      float z = astraCape ? THIN : 1.0F;
      ModelPart root = ((Model<?>)(Object)this).root();
      root.getChild("left_wing").zScale = z;
      root.getChild("right_wing").zScale = z;
   }
}
