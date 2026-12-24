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

/** Bad Optimizations: the light texture is rebuilt on every third frame at most. */
@Mixin(LightTexture.class)
public abstract class BadOptLightMixin {
   @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
   private void astra$slow(float partial, CallbackInfo ci) {
      if (Effects.badOpt && Effects.badSlowLightmap && ++com.astra.PerfLimits.lightFrame % 3 != 0) {
         ci.cancel();
      }
   }
}
