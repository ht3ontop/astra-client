package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

/** Hide Grass: grass, ferns and bushes aren't drawn (only on your screen; they're still there). */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class ModuleGrassMixin {
   @Shadow
   public abstract Block getBlock();

   // ModifyReturnValue, not a cancellable inject: this runs for every block while chunks are built.
   @ModifyReturnValue(method = "getRenderShape", at = @At("RETURN"))
   private RenderShape astra$hideGrass(RenderShape shape) {
      if (Effects.hideGrass) {
         Block b = this.getBlock();
         if (b == Blocks.SHORT_GRASS || b == Blocks.TALL_GRASS || b == Blocks.FERN || b == Blocks.LARGE_FERN
            || b == Blocks.SHORT_DRY_GRASS || b == Blocks.TALL_DRY_GRASS || b == Blocks.BUSH || b == Blocks.DEAD_BUSH
            || Effects.hideSeagrass && (b == Blocks.SEAGRASS || b == Blocks.TALL_SEAGRASS)) {
            return RenderShape.INVISIBLE;
         }
      }

      return shape;
   }
}
