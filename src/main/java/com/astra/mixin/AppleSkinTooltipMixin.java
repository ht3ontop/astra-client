package com.astra.mixin;

import com.astra.AppleSkinTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** AppleSkin's tooltip line becomes its drumstick / saturation image (same trick as the AppleSkin mod). */
@Mixin(ClientTooltipComponent.class)
public interface AppleSkinTooltipMixin {
   @Inject(method = "create(Lnet/minecraft/util/FormattedCharSequence;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;", at = @At("HEAD"), cancellable = true)
   private static void astra$appleSkinLine(FormattedCharSequence text, CallbackInfoReturnable<ClientTooltipComponent> cir) {
      if (text instanceof com.astra.TooltipImageLine line) {
         cir.setReturnValue(line.image());
      }
   }

   @Inject(method = "create(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;", at = @At("HEAD"), cancellable = true)
   private static void astra$appleSkinData(TooltipComponent data, CallbackInfoReturnable<ClientTooltipComponent> cir) {
      if (data instanceof AppleSkinTooltip.Overlay overlay) {
         cir.setReturnValue(overlay);
      }
   }
}
