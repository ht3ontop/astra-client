package com.astra.studio.mixin;

import java.util.Map;
import com.astra.studio.sound.BassBoost;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEngine.PlayResult;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({SoundEngine.class})
public abstract class SoundEngineBassMixin {
   @Shadow
   @Final
   private Map<SoundInstance, ChannelHandle> instanceToChannel;

   @Inject(
      method = {"play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;"},
      at = {@At("RETURN")}
   )
   private void astra$bassBoost(SoundInstance instance, CallbackInfoReturnable<PlayResult> cir) {
      Sound sound = instance.getSound();
      if (sound != null) {
         boolean wanted = BassBoost.wanted(sound.getLocation(), instance.getSource());
         if (wanted || !BassBoost.unused()) {
            ChannelHandle handle = this.instanceToChannel.get(instance);
            if (handle != null) {
               handle.execute(channel -> BassBoost.attach(((ChannelSourceAccessor)channel).astra$source(), wanted));
            }
         }
      }
   }
}
