package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Tier Tagger / Tiers: the tier next to a player's name (nametag, chat names), client side only. */
@Mixin(Player.class)
public abstract class TierNameMixin {
   @ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"))
   private Component astra$tiers(Component name) {
      Player self = (Player)(Object)this;
      if (!self.level().isClientSide()) {
         return name;
      }

      // Name & Skin Changer: the profile's name and made-up tier instead of the real ones.
      var disguise = com.astra.disguise.Disguises.on(self.getUUID());
      return disguise != null ? com.astra.disguise.Disguises.displayName(disguise, name) : com.astra.TierLists.decorate(self.getUUID(), name, false);
   }
}
