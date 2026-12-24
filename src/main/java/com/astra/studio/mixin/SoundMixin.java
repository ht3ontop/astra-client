package com.astra.studio.mixin;

import com.astra.studio.sound.SoundStyles;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.resources.Identifier;
import net.minecraft.util.valueproviders.SampledFloat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Sound.class})
public abstract class SoundMixin {
   @Shadow
   public abstract Identifier getLocation();

   @Inject(
      method = {"getPath"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$replace(CallbackInfoReturnable<Identifier> cir) {
      Identifier replacement = SoundStyles.replacement(this.getLocation());
      if (replacement != null) {
         cir.setReturnValue(Sound.SOUND_LISTER.idToFile(replacement));
      }
   }

   @Inject(
      method = {"getVolume"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void astra$volume(CallbackInfoReturnable<SampledFloat> cir) {
      float factor = SoundStyles.volume(this.getLocation());
      if (factor < 0.999F) {
         SampledFloat base = (SampledFloat)cir.getReturnValue();
         cir.setReturnValue((SampledFloat)random -> base.sample(random) * factor);
      }
   }
}
