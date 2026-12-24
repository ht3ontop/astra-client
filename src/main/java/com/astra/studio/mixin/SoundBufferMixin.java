package com.astra.studio.mixin;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import com.astra.studio.sound.OwnSounds;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.audio.SoundBuffer;
import net.minecraft.client.sounds.SoundBufferLibrary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({SoundBufferLibrary.class})
public abstract class SoundBufferMixin {
   @Shadow
   @Final
   private Map<Identifier, CompletableFuture<SoundBuffer>> cache;

   @Inject(
      method = {"getCompleteBuffer"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$own(Identifier path, CallbackInfoReturnable<CompletableFuture<SoundBuffer>> cir) {
      Identifier key = OwnSounds.bufferKey(path);
      if (key != null) {
         cir.setReturnValue(this.cache.computeIfAbsent(key, k -> CompletableFuture.supplyAsync(() -> OwnSounds.buffer(k))));
      }
   }
}
