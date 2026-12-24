package com.astra.studio.mixin;

import com.astra.studio.view.ShieldStatus;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ClientPacketListener.class})
public class ShieldSoundMixin {
   @Inject(
      method = {"handleSoundEvent"},
      at = {@At(
         value = "INVOKE",
         shift = Shift.AFTER,
         target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"
      )}
   )
   private void astra$shieldBreak(ClientboundSoundPacket packet, CallbackInfo ci) {
      if (((SoundEvent)packet.getSound().value()).location().getPath().equals("item.shield.break")) {
         ShieldStatus.shieldBreakSound(packet.getX(), packet.getY(), packet.getZ());
      }
   }
}
