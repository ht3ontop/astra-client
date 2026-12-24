package com.astra.mixin;

import com.astra.CombatTracker;
import com.astra.ShieldDisabled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPlayNetworkHandlerMixin {
   @Inject(method = "handleSoundEvent", at = @At("RETURN"))
   private void astra$sound(ClientboundSoundPacket packet, CallbackInfo ci) {
      ShieldDisabled.onSound(packet.getSound(), packet.getX(), packet.getY(), packet.getZ());
      CombatTracker.onSound(packet.getSound(), packet.getX(), packet.getY(), packet.getZ());
   }

   @Inject(method = "handleEntityEvent", at = @At("RETURN"))
   private void astra$status(ClientboundEntityEventPacket packet, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         CombatTracker.onStatus(packet.getEntity(mc.level), packet.getEventId());
      }
   }
}
