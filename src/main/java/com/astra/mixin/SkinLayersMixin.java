package com.astra.mixin;

import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3D Skin Layers: hands the outer skin layer over to the voxel layer. */
@Mixin(AvatarRenderer.class)
public class SkinLayersMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"), require = 1)
   private void astra$skinLayers(Avatar entity, AvatarRenderState state, float delta, CallbackInfo ci) {
      com.astra.SkinLayers3D.extracted(state);
   }
}
