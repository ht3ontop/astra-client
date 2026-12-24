package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class InGameOverlayRendererMixin {
   @Shadow
   private int itemActivationTicks;
   @Shadow
   private ItemStack itemActivationItem;

   @Inject(method = "displayItemActivation", at = @At("HEAD"), cancellable = true)
   private void astra$noPop(ItemStack stack, RandomSource random, CallbackInfo ci) {
      if (Effects.popAnimation == Effects.PopAnimation.NONE && stack.is(Items.TOTEM_OF_UNDYING)) {
         ci.cancel();
      }
   }

   /** The totem pop shows another model (Custom Totem Particle); remembered so "Short" still applies. */
   @org.spongepowered.asm.mixin.Unique
   private boolean astra$totemPop;

   @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "displayItemActivation", at = @At("HEAD"), argsOnly = true)
   private ItemStack astra$popModel(ItemStack stack) {
      this.astra$totemPop = stack.is(Items.TOTEM_OF_UNDYING);
      // With "None" the totem stays a totem, so astra$noPop still cancels it.
      if (!this.astra$totemPop || !Effects.customTotem || Effects.totemModel == 0 || Effects.popAnimation == Effects.PopAnimation.NONE) {
         return stack;
      }

      return com.astra.TotemFx.popModel();
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void astra$shortPop(CallbackInfo ci) {
      if (Effects.popAnimation == Effects.PopAnimation.SHORT && this.itemActivationTicks > 0) {
         if (this.itemActivationItem != null && (this.astra$totemPop || this.itemActivationItem.is(Items.TOTEM_OF_UNDYING))) {
            if (--this.itemActivationTicks == 0) {
               this.itemActivationItem = null;
            }
         }
      }
   }
}
