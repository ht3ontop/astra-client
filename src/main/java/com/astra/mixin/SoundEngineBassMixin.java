package com.astra.mixin;

import com.astra.BassBoost;
import java.util.Map;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bass boost: puts a new sound on the bass effect when you picked it. */
@Mixin(SoundEngine.class)
public abstract class SoundEngineBassMixin {
   @Shadow
   @Final
   private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

   @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;", at = @At("RETURN"))
   private void astra$bassBoost(SoundInstance instance, CallbackInfoReturnable<?> cir) {
      Sound sound = instance.getSound();
      if (sound == null) {
         return;
      }
      boolean wanted = BassBoost.wanted(sound.getLocation(), instance.getSource());
      if (!wanted && BassBoost.unused()) {
         return;
      }
      ChannelAccess.ChannelHandle handle = this.instanceToChannel.get(instance);
      if (handle != null) {
         handle.execute(channel -> BassBoost.attach(channel.source, wanted));
      }
   }
}
