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

/** Bad Optimizations: entities further than 48 blocks are ticked every second tick only. */
@Mixin(ClientLevel.class)
public abstract class BadOptTickMixin {
   @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
   private void astra$farTicks(Entity entity, CallbackInfo ci) {
      if (!Effects.badOpt || !Effects.badFarEntityTicks || entity instanceof Player || entity.isVehicle() || entity.isPassenger()) {
         return;
      }

      var me = Minecraft.getInstance().player;
      if (me != null && (((ClientLevel)(Object)this).getGameTime() & 1L) == 1L && entity.distanceToSqr(me) > 2304.0) {
         ci.cancel();
      }
   }
}
