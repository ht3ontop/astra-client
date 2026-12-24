package com.astra.studio.mixin;

import com.astra.studio.glow.TrimGlow;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({CustomFeatureRenderer.class})
public abstract class TrimFlushMixin {
   @Inject(
      method = {"render"},
      at = {@At("HEAD")}
   )
   private void astra$flushBeforeTrimGlow(SubmitNodeCollection collection, BufferSource buffers, CallbackInfo ci) {
      if (TrimGlow.flushPending) {
         TrimGlow.flushPending = false;
         buffers.endBatch();
      }
   }
}
