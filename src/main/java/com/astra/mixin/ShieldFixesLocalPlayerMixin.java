package com.astra.mixin;

import com.astra.shield.ShieldFixes;
import com.astra.shield.ShieldTracker;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield Fixes / Shield Status: once per client tick, update the shield tracker and give other players who
 * hold their shield up a real use item (port of LocalPlayerMixin from ShieldFixes by Walksy, MIT).
 */
@Mixin(LocalPlayer.class)
public class ShieldFixesLocalPlayerMixin {
   @Inject(method = "tick", at = @At("HEAD"))
   private void astra$shieldTick(CallbackInfo ci) {
      ShieldTracker.tick();
      if (ShieldFixes.fixesActive()) {
         ShieldFixes.syncRemoteShieldUse();
      }
   }
}
