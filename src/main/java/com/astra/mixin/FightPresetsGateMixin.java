package com.astra.mixin;

import com.astra.Vip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fight Presets (bundled) only works for accounts with the friend role. */
@Pseudo
@Mixin(targets = "wtf.ht3ontop.fightpresets.FightPresets", remap = false)
public class FightPresetsGateMixin {
   @Inject(method = {"onTick", "onScreenInit", "openMenu", "toggleOverlay"}, at = @At("HEAD"), cancellable = true, remap = false)
   private static void astra$friendsOnly(CallbackInfo ci) {
      if (!com.astra.Ranks.friend("Fight Presets")) {
         ci.cancel();
      }
   }
}
