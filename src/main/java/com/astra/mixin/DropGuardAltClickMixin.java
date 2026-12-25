package com.astra.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Drop Guard: Alt + left click on an item in your inventory locks it (or unlocks it). */
@Mixin(AbstractContainerScreen.class)
public abstract class DropGuardAltClickMixin {
   @Shadow
   protected Slot hoveredSlot;

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
   private void astra$altLock(MouseButtonEvent event, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      Minecraft mc = Minecraft.getInstance();
      if (event.button() == 0 && com.astra.HoldKeys.down(com.astra.HoldKeys.dropGuardLock) && this.hoveredSlot != null && this.hoveredSlot.hasItem()
         && this.hoveredSlot.container instanceof net.minecraft.world.entity.player.Inventory
         && mc.player != null && mc.player.containerMenu.getCarried().isEmpty()
         && com.astra.DropGuard.altClick(this.hoveredSlot.getItem())) {
         cir.setReturnValue(true);
      }
   }
}
