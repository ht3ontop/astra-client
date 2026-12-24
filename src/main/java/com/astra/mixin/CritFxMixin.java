package com.astra.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crit Effects: Astra's own particles on critical hits; the vanilla stars can be hidden. */
@Mixin(ClientPacketListener.class)
public abstract class CritFxMixin {
   @Inject(
      method = "handleAnimate",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V", shift = At.Shift.AFTER),
      cancellable = true
   )
   private void astra$critFx(ClientboundAnimatePacket packet, CallbackInfo ci) {
      int action = packet.getAction();
      if (action != ClientboundAnimatePacket.CRITICAL_HIT && action != ClientboundAnimatePacket.MAGIC_CRITICAL_HIT) {
         return;
      }

      var level = net.minecraft.client.Minecraft.getInstance().level;
      Entity e = level == null ? null : level.getEntity(packet.getId());
      if (com.astra.PvpFx.onCrit(e, action == ClientboundAnimatePacket.MAGIC_CRITICAL_HIT)) {
         ci.cancel();
      }
   }
}
