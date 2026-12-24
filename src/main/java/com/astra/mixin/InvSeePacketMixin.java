package com.astra.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Player Totem Counter: Astra's own /invsee is opened as a menu without a screen (you never see it),
 * read when its contents arrive and closed right away. Every other screen is untouched.
 */
@Mixin(ClientPacketListener.class)
public class InvSeePacketMixin {
   @Inject(method = "handleOpenScreen", at = @At("HEAD"), cancellable = true)
   private void astra$silentOpen(ClientboundOpenScreenPacket packet, CallbackInfo ci) {
      Minecraft c = Minecraft.getInstance();
      // Packets arrive on the network thread first; vanilla hands them to the game thread and calls again.
      if (!c.isSameThread() || c.player == null || !com.astra.InvSee.swallowOpen(packet.getContainerId(), packet.getTitle().getString())) {
         return;
      }

      c.player.containerMenu = packet.getType().create(packet.getContainerId(), c.player.getInventory());
      ci.cancel();
   }

   @Inject(method = "handleContainerContent", at = @At("TAIL"))
   private void astra$silentContents(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
      Minecraft c = Minecraft.getInstance();
      int id = com.astra.InvSee.silentContainer();
      if (id >= 0 && c.player != null && packet.containerId() == id && c.player.containerMenu.containerId == id) {
         com.astra.InvSee.silentContents(c, c.player.containerMenu);
      }
   }
}
