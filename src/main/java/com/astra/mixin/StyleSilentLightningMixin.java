package com.astra.mixin;

import com.astra.styles.KillEffect;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lightning made by a kill effect makes no thunder sound. */
@Mixin(LightningBolt.class)
public class StyleSilentLightningMixin {
   @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
   private void astra$styleSilent(Level level, double x, double y, double z, SoundEvent sound, SoundSource source, float volume, float pitch, boolean distance, Operation<Void> original) {
      if (!KillEffect.SILENT.contains((Object)this)) {
         original.call(level, x, y, z, sound, source, volume, pitch, distance);
      }
   }
}
