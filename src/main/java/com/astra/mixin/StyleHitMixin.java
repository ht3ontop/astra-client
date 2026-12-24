package com.astra.mixin;

import com.astra.styles.KillEffect;
import com.astra.styles.MaceEffect;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** the kill effects (only your kills) and mace effects: who you hit last. */
@Mixin(MultiPlayerGameMode.class)
public class StyleHitMixin {
   @Inject(method = "attack", at = @At("HEAD"))
   private void astra$styleHit(Player player, Entity target, CallbackInfo ci) {
      KillEffect.onAttack(target);
      MaceEffect.onAttack(target);
   }
}
