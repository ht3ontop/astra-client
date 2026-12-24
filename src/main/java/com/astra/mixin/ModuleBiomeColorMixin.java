package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astra.Effects;
import net.minecraft.client.renderer.BiomeColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Ambience: your own colours for water, grass and leaves. */
@Mixin(BiomeColors.class)
public class ModuleBiomeColorMixin {
   @ModifyReturnValue(method = "getAverageWaterColor", at = @At("RETURN"))
   private static int astra$water(int c) {
      return Effects.ambience ? 0xFF000000 | Effects.waterColor : c;
   }

   @ModifyReturnValue(method = "getAverageGrassColor", at = @At("RETURN"))
   private static int astra$grass(int c) {
      return Effects.ambience ? 0xFF000000 | Effects.grassColor : c;
   }

   @ModifyReturnValue(method = "getAverageFoliageColor", at = @At("RETURN"))
   private static int astra$foliage(int c) {
      return Effects.ambience ? 0xFF000000 | Effects.foliageColor : c;
   }
}
