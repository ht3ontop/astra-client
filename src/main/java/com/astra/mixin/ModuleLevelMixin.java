package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astra.Effects;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Time Changer and Weather Changer: only what you see changes (the client's world), not the server. */
@Mixin(Level.class)
public class ModuleLevelMixin {
   //#if MC < 26.1
   // (26.x: the time of day comes from the world clocks, see ModuleClockMixin in ports/override-26)
   @ModifyReturnValue(method = "getDayTime", at = @At("RETURN"))
   private long astra$time(long time) {
      if ((Object)this instanceof ClientLevel && com.astra.styles.SkyConfig.timeOverride >= 0) {
         return com.astra.styles.SkyConfig.timeOverride;
      }

      return Effects.timeChanger && (Object)this instanceof ClientLevel ? com.astra.TimeMoon.apply(time) : time;
   }
   //#endif

   @ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
   private float astra$rain(float rain) {
      return Effects.weatherChanger && (Object)this instanceof ClientLevel ? (Effects.weatherMode >= 1 ? Effects.rainStrength / 100.0F : 0.0F) : rain;
   }

   @ModifyReturnValue(method = "getThunderLevel", at = @At("RETURN"))
   private float astra$thunder(float thunder) {
      return Effects.weatherChanger && (Object)this instanceof ClientLevel ? (Effects.weatherMode == 2 ? Effects.thunderStrength / 100.0F : 0.0F) : thunder;
   }
}
