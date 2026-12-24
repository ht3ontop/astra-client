package com.astra.studio.mixin;

import com.astra.studio.online.OnlineCosmetics;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({PlayerTabOverlay.class})
public abstract class TabBadgeMixin {
   @Inject(
      method = {"getNameForDisplay"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void astra$badge(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
      Component shown = (Component)cir.getReturnValue();
      Component with = OnlineCosmetics.tabName(info.getProfile().id(), info.getProfile().name(), shown);
      if (with != shown) {
         cir.setReturnValue(with);
      }
   }
}
