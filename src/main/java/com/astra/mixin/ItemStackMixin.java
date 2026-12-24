package com.astra.mixin;

import com.astra.AstraConfig;
import com.astra.Toggle;
import net.minecraft.world.item.ItemStack;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStack.class)
public class ItemStackMixin {
   @ModifyReturnValue(method = "hasFoil", at = @At("RETURN"))
   private boolean astra$noGlint(boolean original) {
      // Glint off: Blast Prot / Prot gear with its own glint colour (Visuals > Armor Glint) still shines.
      return original && (!AstraConfig.get(Toggle.NO_GLINT) || com.astra.studio.glow.BlastGlint.kind((ItemStack)(Object)this) != 0);
   }
}
