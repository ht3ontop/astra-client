package com.astra.mixin;

import com.astra.CombatTracker;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class ClientPlayerInteractionManagerMixin {
   /** Drop Guard: Q over a locked item in a container screen does nothing (dragging it out still works). */
   @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
   private void astra$dropGuard(int containerId, int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
      if (type == ClickType.THROW && com.astra.DropGuard.blocksSlot(player, containerId, slotId)) {
         ci.cancel();
      }
   }

   @Inject(method = "attack", at = @At("HEAD"))
   private void astra$rememberHit(Player player, Entity target, CallbackInfo ci) {
      CombatTracker.onAttack(target);
      com.astra.MaceGuard.onAttack(target);
   }
}
