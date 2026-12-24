package com.astra.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shulker Box Tooltip's lock: with Ctrl held the box's tooltip stays and its items can be hovered. */
@Mixin(AbstractContainerScreen.class)
public abstract class ShulkerLockMixin {
   @Shadow
   protected Slot hoveredSlot;

   @Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true)
   private void astra$lockedTooltip(GuiGraphics ctx, int mx, int my, CallbackInfo ci) {
      if (com.astra.ShulkerTooltip.renderLocked(ctx, Minecraft.getInstance().font, this.hoveredSlot == null ? null : this.hoveredSlot.getItem(), mx, my)) {
         ci.cancel();
      }
   }
}
