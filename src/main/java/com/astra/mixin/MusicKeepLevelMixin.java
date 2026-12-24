package com.astra.mixin;

import com.astra.McMusic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public class MusicKeepLevelMixin {
   // Changing level (join, server switch, transfer) stops all sounds: everything but the background music still stops.
   @WrapOperation(method = "updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;stop()V"))
   private void astra$keepMusic(SoundManager sm, Operation<Void> original) {
      McMusic.stopSoundsKeepMusic(sm);
   }
}
