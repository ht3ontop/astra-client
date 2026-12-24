package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Better Screens › remove recipe book shift: opening the recipe book leaves the inventory in the middle. */
@Mixin(RecipeBookComponent.class)
public abstract class BetterScreensRecipeMixin {
   @ModifyReturnValue(method = "updateScreenPosition", at = @At("RETURN"))
   private int astra$noShift(int x, int width, int imageWidth) {
      return com.astra.BetterScreens.on() && com.astra.Effects.bsNoRecipeShift ? (width - imageWidth) / 2 : x;
   }
}
