package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astra.SoundVolumes;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundEngine.class)
public class SoundSystemMixin {
   // Sounds that keep playing (music, minecarts...) get their volume from here every tick.
   @ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
   private float astra$soundVolume(float volume, SoundInstance sound) {
      return volume * SoundVolumes.factor(sound.getIdentifier());
   }

   // Every other sound gets its volume once when it starts playing (play() skips calculateVolume).
   @ModifyExpressionValue(method = "play", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
   private float astra$startVolume(float volume, SoundInstance sound) {
      return volume * SoundVolumes.factor(sound.getIdentifier());
   }
}
