package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.astra.GuiScales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** GUI Tweaks: the chat at its own GUI scale (its text size and where clicks land both use this). */
@Mixin(ChatComponent.class)
public class ModuleChatScaleMixin {
   @ModifyReturnValue(method = "getScale", at = @At("RETURN"))
   private double astra$chatScale(double original) {
      return original * GuiScales.chat(Minecraft.getInstance());
   }
}
