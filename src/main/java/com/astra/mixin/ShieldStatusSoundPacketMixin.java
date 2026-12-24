package com.astra.mixin;

import com.astra.shield.ShieldTracker;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield Status / Shield Fixes: the shield-disable sound tells the shield tracker whose shield was disabled
 * (rebuild of the WalksyLib tracker the Walksy mods use). Only reads the packet; ShieldTracker ignores it while
 * both modules are off.
 */
@Mixin(ClientPacketListener.class)
public class ShieldStatusSoundPacketMixin {
   @Inject(method = "handleSoundEvent", at = @At("RETURN"))
   private void astra$shieldSound(ClientboundSoundPacket packet, CallbackInfo ci) {
      ShieldTracker.onSound(packet.getSound(), packet.getX(), packet.getY(), packet.getZ());
   }
}
