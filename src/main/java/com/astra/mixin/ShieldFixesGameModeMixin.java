package com.astra.mixin;

import com.astra.shield.ShieldFixes;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield Fixes: client-side shield sounds when you hit a blocking target (ShieldFixes by Walksy, MIT, plus the
 * rebuilt ShieldExtensions behaviour). Plays at most one sound per hit; does nothing while inactive.
 */
@Mixin(MultiPlayerGameMode.class)
public class ShieldFixesGameModeMixin {
   @Inject(method = "attack", at = @At("TAIL"))
   private void astra$shieldHitSound(Player player, Entity target, CallbackInfo ci) {
      if (ShieldFixes.fixesActive() || ShieldFixes.extensionsActive()) {
         ShieldFixes.onAttack(player, target);
      }
   }
}
