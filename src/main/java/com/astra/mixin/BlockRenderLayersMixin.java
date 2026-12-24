package com.astra.mixin;

import com.astra.AstraConfig;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemBlockRenderTypes.class)
public class BlockRenderLayersMixin {
   @ModifyReturnValue(method = "getChunkRenderType", at = @At("RETURN"))
   private static ChunkSectionLayer astra$seeThroughCobwebs(ChunkSectionLayer original, BlockState state) {
      return AstraConfig.cobwebOpacity() < 100 && state.is(Blocks.COBWEB) ? ChunkSectionLayer.TRANSLUCENT : original;
   }
}
