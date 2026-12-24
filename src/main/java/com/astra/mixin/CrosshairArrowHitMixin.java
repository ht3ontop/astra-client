package com.astra.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crosshair Addons: the server's "your arrow hit a player" shows the hitmarker. */
@Mixin(ClientPacketListener.class)
public abstract class CrosshairArrowHitMixin {
   @Inject(method = "handleGameEvent", at = @At("HEAD"))
   private void astra$arrowHit(ClientboundGameEventPacket packet, CallbackInfo ci) {
      if (packet.getEvent() == ClientboundGameEventPacket.PLAY_ARROW_HIT_SOUND) {
         net.minecraft.client.Minecraft.getInstance().execute(com.astra.CrosshairAddons::onArrowHit);
      }
   }
}
