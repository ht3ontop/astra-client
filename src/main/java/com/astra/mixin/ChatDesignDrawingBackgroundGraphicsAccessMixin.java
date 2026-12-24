package com.astra.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Chat Design: the chat background in your own colour and opacity. */
@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent$DrawingBackgroundGraphicsAccess")
public class ChatDesignDrawingBackgroundGraphicsAccessMixin {
   @ModifyVariable(method = "fill", at = @At("HEAD"), ordinal = 4, argsOnly = true)
   private int astra$colour(int colour) {
      return com.astra.ChatDesign.background(colour);
   }
}
