package com.astra.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class FrameProbeMixin {
   @Inject(method = "runTick", at = @At("HEAD"))
   private void astra$frameProbe(boolean render, CallbackInfo ci) {
      com.astra.FrameProbe.frame();
   }
}
