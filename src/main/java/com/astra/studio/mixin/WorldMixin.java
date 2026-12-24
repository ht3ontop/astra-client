package com.astra.studio.mixin;

import com.astra.studio.view.CobwebFrame;
import com.astra.studio.view.WorldTweaks;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Level.class})
public abstract class WorldMixin {
   @Shadow
   public abstract boolean isClientSide();

   @Inject(
      method = {"setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z"},
      at = {@At("RETURN")}
   )
   private void astra$blockChanged(BlockPos pos, BlockState state, int flags, int depth, CallbackInfoReturnable<Boolean> cir) {
      if (this.isClientSide() && cir.getReturnValueZ()) {
         CobwebFrame.onBlock((Level)(Object)(Object)this, pos, state);
      }
   }

   @Inject(
      method = {"getRainLevel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$noRain(float delta, CallbackInfoReturnable<Float> cir) {
      if (this.isClientSide() && WorldTweaks.hideWeather()) {
         cir.setReturnValue(0.0F);
      }
   }

   @Inject(
      method = {"getThunderLevel"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$noThunder(float delta, CallbackInfoReturnable<Float> cir) {
      if (this.isClientSide() && WorldTweaks.hideWeather()) {
         cir.setReturnValue(0.0F);
      }
   }

   @Inject(
      method = {"getDayTime"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$fixedTime(CallbackInfoReturnable<Long> cir) {
      if (this.isClientSide()) {
         long time = WorldTweaks.fixedTime();
         if (time >= 0L) {
            cir.setReturnValue(time);
         }
      }
   }
}
