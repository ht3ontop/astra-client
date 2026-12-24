package com.astra.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Better Screens › prevent closing screens: the server closing a container doesn't close your chat / menu. */
@Mixin(ClientPacketListener.class)
public abstract class BetterScreensNetMixin {
   @Inject(method = "handleContainerClose", at = @At("HEAD"), cancellable = true)
   private void astra$keepScreen(ClientboundContainerClosePacket packet, CallbackInfo ci) {
      if (com.astra.BetterScreens.keepScreenOnClose()) {
         ci.cancel();
         net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
         mc.execute(() -> {
            if (mc.player != null) {
               mc.player.containerMenu = mc.player.inventoryMenu;
            }
         });
      }
   }
}
