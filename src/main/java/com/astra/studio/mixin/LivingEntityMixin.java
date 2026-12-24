package com.astra.studio.mixin;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.swing.SwingAnimations;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntity.class})
public abstract class LivingEntityMixin {
   @Shadow
   public InteractionHand swingingArm;

   @Inject(
      method = {"getCurrentSwingDuration"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void astra$swingSpeed(CallbackInfoReturnable<Integer> cir) {
      this.astra$applySpeed(this.swingingArm, cir);
   }

   private void astra$applySpeed(InteractionHand hand, CallbackInfoReturnable<Integer> cir) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && (Object)(Object)this == client.player && AccessControl.isAllowed()) {
         float speed = ModConfig.get().swingSpeed;
         if (!(Math.abs(speed - 1.0F) < 0.01F)) {
            ItemStack stack = client.player.getItemInHand(hand != null ? hand : InteractionHand.MAIN_HAND);
            if (SwingAnimations.appliesTo(stack)) {
               cir.setReturnValue(Math.max(2, Math.round(((Integer)cir.getReturnValue()).intValue() / speed)));
            }
         }
      }
   }
}
