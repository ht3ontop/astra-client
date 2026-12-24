package com.astra.mixin;

import com.astra.Effects;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FOV Changer: how much your field of view changes, per situation - sprinting/speed, flying, pulling a
 * bow. 0 % = the view stays still, 100 % = vanilla.
 */
@Mixin(AbstractClientPlayer.class)
public class FovChangerMixin {
   @ModifyReturnValue(method = "getFieldOfViewModifier", at = @At("RETURN"))
   private float astra$fov(float mod) {
      if (!Effects.fovChanger) {
         return mod;
      }

      AbstractClientPlayer p = (AbstractClientPlayer)(Object)this;
      int pct;
      if (p.isUsingItem() && (p.getUseItem().is(Items.BOW) || p.getUseItem().is(Items.CROSSBOW))) {
         pct = Effects.fovBow;
      } else if (p.getAbilities().flying || p.isFallFlying()) {
         pct = Effects.fovFly;
      } else {
         pct = Effects.fovSprint;
      }

      return 1.0F + (mod - 1.0F) * Math.max(0, Math.min(150, pct)) / 100.0F;
   }
}
