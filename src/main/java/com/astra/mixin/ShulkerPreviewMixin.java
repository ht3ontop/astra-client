package com.astra.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Simple Shulker Preview: the mini item and fill bar on shulker box icons, under the count. */
@Mixin(GuiGraphics.class)
public abstract class ShulkerPreviewMixin {
   @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("HEAD"))
   private void astra$shulkerPreview(Font font, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
      com.astra.ShulkerPreview.draw((GuiGraphics)(Object)this, stack, x, y);
   }
}
