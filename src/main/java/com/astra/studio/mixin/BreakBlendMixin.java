package com.astra.studio.mixin;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.Optional;
import com.astra.studio.view.BreakColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({RenderPipeline.class})
public abstract class BreakBlendMixin {
   @Unique
   private int astra$crumbling;

   @Unique
   private boolean astra$isCrumbling() {
      if (this.astra$crumbling == 0) {
         String location = String.valueOf(((RenderPipeline)(Object)this).getLocation());
         this.astra$crumbling = location.equals("minecraft:pipeline/crumbling") ? 1 : 2;
      }

      return this.astra$crumbling == 1;
   }

   @Inject(
      method = {"getBlendFunction()Ljava/util/Optional;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$flatBlend(CallbackInfoReturnable<Optional<BlendFunction>> cir) {
      if (this.astra$isCrumbling() && BreakColor.flat()) {
         cir.setReturnValue(Optional.of(BlendFunction.TRANSLUCENT));
      }
   }
}
