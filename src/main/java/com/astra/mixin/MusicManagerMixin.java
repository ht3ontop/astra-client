package com.astra.mixin;

import com.astra.McMusic;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
public class MusicManagerMixin {
   // Music Player: while Minecraft's music is stopped by hand, no new track starts by itself.
   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void astra$paused(CallbackInfo ci) {
      if (McMusic.paused || McMusic.customPlaying() || McMusic.holdAcrossWorlds()) {
         ci.cancel();
      }
   }
}
