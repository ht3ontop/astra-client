package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astra.Effects;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Renders: the glow outline around other players in your colour (instead of their team colour). */
@Mixin(Entity.class)
public class ModuleGlowColorMixin {
   @ModifyReturnValue(method = "getTeamColor", at = @At("RETURN"))
   private int astra$glowColour(int colour) {
      Object self = this;
      if (Effects.glowPlayers && Effects.glowStyle != 1 && self instanceof net.minecraft.world.entity.player.Player p && (p != net.minecraft.client.Minecraft.getInstance().player || Effects.glowSelf)) {
         return com.astra.Looks.outline(p.getId());
      }

      return colour;
   }
}
