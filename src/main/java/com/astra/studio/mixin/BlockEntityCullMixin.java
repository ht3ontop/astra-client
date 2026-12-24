package com.astra.studio.mixin;

import com.astra.studio.perf.EntityCull;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({BlockEntityRenderDispatcher.class})
public class BlockEntityCullMixin {
   @Inject(
      method = {"tryExtractRenderState"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$cull(BlockEntity be, float partialTick, CrumblingOverlay crumbling, CallbackInfoReturnable<BlockEntityRenderState> cir) {
      if (EntityCull.blockHidden(be)) {
         cir.setReturnValue(null);
      }
   }
}
