package com.astra.mixin;

import com.mojang.blaze3d.audio.Channel;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** OpenAL caps a source at gain 1 unless told otherwise; lets sounds set above 100 % really get louder. */
@Mixin(Channel.class)
public class SoundSourceMixin {
   @Shadow
   @Final
   private int source;

   @Inject(method = "setVolume", at = @At("HEAD"))
   private void astra$allowLouder(float volume, CallbackInfo ci) {
      if (volume > 1.0F) {
         AL10.alSourcef(this.source, AL10.AL_MAX_GAIN, 2.0F);
      }
   }
}
