package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hide Inventory Model: no player figure in the inventory. */
@Mixin(InventoryScreen.class)
public class ModuleInventoryMixin {
   @Inject(method = "renderEntityInInventoryFollowsMouse", at = @At("HEAD"), cancellable = true)
   private static void astra$hideModel(GuiGraphics ctx, int x0, int y0, int x1, int y1, int size, float yOffset, float mouseX, float mouseY, LivingEntity entity, CallbackInfo ci) {
      if (Effects.hideInventoryModel) {
         ci.cancel();
      }
   }
}
