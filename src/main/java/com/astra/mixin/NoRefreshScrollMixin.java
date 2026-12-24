package com.astra.mixin;

import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No Refresh Scroll: after "Refresh" the server list stays where you had scrolled to. */
@Mixin(JoinMultiplayerScreen.class)
public class NoRefreshScrollMixin {
   @Shadow
   protected ServerSelectionList serverSelectionList;
   @Unique
   private static double astra$scroll = -1.0;

   @Inject(method = "refreshServerList", at = @At("HEAD"))
   private void astra$remember(CallbackInfo ci) {
      astra$scroll = com.astra.Effects.noRefreshScroll && this.serverSelectionList != null ? this.serverSelectionList.scrollAmount() : -1.0;
   }

   @Inject(method = "init", at = @At("TAIL"))
   private void astra$restore(CallbackInfo ci) {
      if (astra$scroll >= 0.0 && this.serverSelectionList != null) {
         this.serverSelectionList.setScrollAmount(astra$scroll);
      }

      astra$scroll = -1.0;
   }
}
