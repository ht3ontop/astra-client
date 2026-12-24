package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Performance › Block Entity Distance: chests, signs, banners, heads… further away than this aren't drawn. */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class PerfBlockEntityMixin {
   @Shadow
   private Vec3 cameraPos;

   @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
   //#if MC >= 26.1
   //$$ private void astra$distance(BlockEntity be, float f, ModelFeatureRenderer.CrumblingOverlay o, boolean b, CallbackInfoReturnable<Object> cir) {
   //#else
   private void astra$distance(BlockEntity be, float f, ModelFeatureRenderer.CrumblingOverlay o, CallbackInfoReturnable<Object> cir) {
   //#endif
      int max = Effects.perfBlockEntityDistance;
      if (max < Effects.PERF_BE_OFF && this.cameraPos != null && be.getBlockPos().distToCenterSqr(this.cameraPos) > (double)max * max) {
         cir.setReturnValue(null);
      }
   }
}
