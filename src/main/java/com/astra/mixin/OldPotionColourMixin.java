package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Old Potions: effects keep their pre-1.19.4 colours (potions, tipped arrows, particles). */
@Mixin(MobEffect.class)
public abstract class OldPotionColourMixin {
   @ModifyReturnValue(method = "getColor", at = @At("RETURN"))
   private int astra$oldColour(int colour) {
      Integer old = com.astra.OldPotionColours.of((MobEffect)(Object)this);
      return old == null ? colour : old;
   }
}
