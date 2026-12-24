package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bad Optimizations: no shadow for entities further away than 24 blocks. */
@Mixin(EntityRenderer.class)
public abstract class BadOptShadowMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("TAIL"))
   private void astra$farShadows(Entity entity, EntityRenderState state, float partial, CallbackInfo ci) {
      if (Effects.badOpt && Effects.badNoFarShadows && state.distanceToCameraSq > 576.0) {
         state.shadowRadius = 0.0F;
         state.shadowPieces.clear();
      }
   }
}
