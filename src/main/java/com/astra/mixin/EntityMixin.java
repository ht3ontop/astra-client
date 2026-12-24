package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public class EntityMixin {
   @ModifyReturnValue(method = "getTeamColor", at = @At("RETURN"))
   private int astra$crystalOutlineColour(int original) {
      return Effects.crystalOutline && (Object)this instanceof EndCrystal ? Effects.outlineColor : original;
   }
}
