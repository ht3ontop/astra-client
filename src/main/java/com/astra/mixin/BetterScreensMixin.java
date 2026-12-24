package com.astra.mixin;

import com.astra.Effects;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Better Screens (behaviour like the mod, own code): label colours and clicking next to a container closes it. */
@Mixin(AbstractContainerScreen.class)
public abstract class BetterScreensMixin {
   @Shadow
   protected int leftPos;
   @Shadow
   protected int topPos;

   @Shadow
   protected abstract boolean hasClickedOutside(double x, double y, int left, int top);

   @ModifyExpressionValue(method = "renderLabels", at = @At(value = "CONSTANT", args = "intValue=-12566464", ordinal = 0))
   private int astra$titleColour(int original) {
      return com.astra.BetterScreens.on() ? 0xFF000000 | Effects.bsLabelColor : original;
   }

   @ModifyExpressionValue(method = "renderLabels", at = @At(value = "CONSTANT", args = "intValue=-12566464", ordinal = 1))
   private int astra$inventoryColour(int original) {
      return com.astra.BetterScreens.on() ? 0xFF000000 | Effects.bsInvLabelColor : original;
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void astra$clickOut(MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
      if (!com.astra.BetterScreens.on() || !Effects.bsClickOut) {
         return;
      }

      AbstractContainerScreen<?> self = (AbstractContainerScreen<?>)(Object)this;
      var mc = net.minecraft.client.Minecraft.getInstance();
      boolean carrying = mc.player != null && !self.getMenu().getCarried().isEmpty();
      if (!carrying && self.getChildAt(click.x(), click.y()).isEmpty() && this.hasClickedOutside(click.x(), click.y(), this.leftPos, this.topPos)) {
         self.onClose();
         cir.setReturnValue(true);
      }
   }
}
