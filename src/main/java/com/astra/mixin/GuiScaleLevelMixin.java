package com.astra.mixin;

import com.astra.GuiScales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GUI scales: joining or leaving a world switches between the HUD and the menu scale. */
@Mixin(Minecraft.class)
public abstract class GuiScaleLevelMixin {
   @Inject(method = "setLevel", at = @At("TAIL"))
   private void astra$afterLevel(ClientLevel level, CallbackInfo ci) {
      if (GuiScales.active()) {
         GuiScales.refresh((Minecraft)(Object)this);
      }
   }
}
