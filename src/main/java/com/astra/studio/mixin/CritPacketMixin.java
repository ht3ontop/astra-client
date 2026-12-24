package com.astra.studio.mixin;

import com.astra.studio.fun.CritEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientPacketListener.class})
public class CritPacketMixin {
   @Inject(
      method = {"handleAnimate"},
      cancellable = true,
      at = {@At(
         value = "INVOKE",
         shift = Shift.AFTER,
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"
      )}
   )
   private void astra$crit(ClientboundAnimatePacket packet, CallbackInfo ci) {
      int action = packet.getAction();
      if (action == 4 || action == 5) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            Entity target = mc.level.getEntity(packet.getId());
            if (target != null && CritEffects.onCrit(target, action == 5)) {
               ci.cancel();
            }
         }
      }
   }
}
