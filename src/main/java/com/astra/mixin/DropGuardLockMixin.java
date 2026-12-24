package com.astra.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Drop Guard: a small padlock on every locked item (inventory, hotbar, containers). */
@Mixin(GuiGraphics.class)
public abstract class DropGuardLockMixin {
   @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
   private void astra$lock(Font font, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
      if (com.astra.Effects.dropGuardIcon && !(com.astra.DropGuard.inHotbar && !com.astra.Effects.dropGuardIconHotbar) && com.astra.DropGuard.isLocked(stack)) {
         com.astra.DropGuard.drawLock((GuiGraphics)(Object)this, x + 11, y);
      }
   }
}
