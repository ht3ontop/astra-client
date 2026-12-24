package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astra.Effects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Nostalgia: potions shimmer with the enchantment glint again, like they used to. */
@Mixin(ItemStack.class)
public class ModuleItemStackMixin {
   @ModifyReturnValue(method = "hasFoil", at = @At("RETURN"))
   private boolean astra$potionGlint(boolean foil) {
      if (foil || !Effects.potionGlint) {
         return foil;
      }

      ItemStack self = (ItemStack)(Object)this;
      return self.is(Items.POTION) || self.is(Items.SPLASH_POTION) || self.is(Items.LINGERING_POTION);
   }
}
