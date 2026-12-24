package com.astra.studio.mixin;

import com.astra.studio.glow.BlastGlint;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemStackRenderState.class})
public abstract class BlastGlintStateMixin implements BlastGlint.Marked {
   @Unique
   private int astra$glintKind;

   @Override
   public int astra$glintKind() {
      return this.astra$glintKind;
   }

   @Override
   public void astra$setGlintKind(int kind) {
      this.astra$glintKind = kind;
   }

   @Inject(
      method = {"clear"},
      at = {@At("HEAD")}
   )
   private void astra$clearBlast(CallbackInfo ci) {
      this.astra$glintKind = 0;
   }

   @Inject(
      method = {"submit"},
      at = {@At("HEAD")}
   )
   private void astra$submitBlast(PoseStack matrices, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo ci) {
      BlastGlint.submitting = BlastGlint.active() ? this.astra$glintKind : 0;
   }

   @Inject(
      method = {"submit"},
      at = {@At("RETURN")}
   )
   private void astra$submitBlastDone(PoseStack matrices, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo ci) {
      BlastGlint.submitting = 0;
   }
}
