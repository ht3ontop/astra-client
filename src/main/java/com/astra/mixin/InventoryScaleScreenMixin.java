package com.astra.mixin;

import com.astra.GuiScales;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** GUI scales: a new screen or world can mean another scale (HUD, chat, inventory, menu). */
@Mixin(value = Minecraft.class, priority = 2000)
public abstract class InventoryScaleScreenMixin {
   @Inject(method = "setScreen", at = @At("TAIL"))
   private void astra$afterScreen(Screen screen, CallbackInfo ci) {
      GuiScales.afterScreen(Minecraft.getInstance());
   }
}
