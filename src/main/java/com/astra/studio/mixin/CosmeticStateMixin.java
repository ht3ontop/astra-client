package com.astra.studio.mixin;

import com.astra.studio.hit.HurtProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only what the studio cosmetics need: which render state is you, and other players' looks. */
@Mixin(LivingEntityRenderer.class)
public abstract class CosmeticStateMixin {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
      at = @At("TAIL")
   )
   private void astra$cosmeticState(LivingEntity entity, LivingEntityRenderState state, float tickDelta, CallbackInfo ci) {
      HurtProgress p = (HurtProgress)state;
      Minecraft mc = Minecraft.getInstance();
      p.astra$setSelf(entity == mc.player);
      // Other players' studio cosmetics (sent through the Astra server): without this nobody saw them.
      p.astra$setRemote(entity != mc.player && entity instanceof net.minecraft.world.entity.player.Player
         ? com.astra.studio.online.OnlineCosmetics.of(entity.getUUID()) : null);
      p.astra$setHidden(false);
      p.astra$setEmote(null);
   }
}
