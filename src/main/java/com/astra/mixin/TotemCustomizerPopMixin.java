package com.astra.mixin;

import com.astra.TotemCustomizer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem Customizer: how long, how big, how still and where the pop on your screen is. */
@Mixin(ScreenEffectRenderer.class)
public class TotemCustomizerPopMixin {
   @Shadow
   private int itemActivationTicks;
   @Shadow
   private float itemActivationOffX;
   @Shadow
   private float itemActivationOffY;

   @Inject(method = "displayItemActivation", at = @At("TAIL"))
   private void astra$totemStart(ItemStack stack, RandomSource random, CallbackInfo ci) {
      if (!TotemCustomizer.on() || this.itemActivationTicks <= 0) {
         return;
      }

      this.itemActivationTicks = TotemCustomizer.popOn ? TotemCustomizer.popTicks : 0;
      if (TotemCustomizer.centred) {
         this.itemActivationOffX = 0.0F;
         this.itemActivationOffY = 0.0F;
      }
   }

   @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(intValue = 40))
   private int astra$totemLengthTicks(int ticks) {
      return TotemCustomizer.on() ? TotemCustomizer.popTicks : ticks;
   }

   @ModifyConstant(method = "renderItemActivationAnimation", constant = @Constant(floatValue = 40.0F))
   private float astra$totemLength(float ticks) {
      return TotemCustomizer.on() ? TotemCustomizer.popTicks : ticks;
   }

   @ModifyConstant(method = "renderItemActivationAnimation", constant = {@Constant(floatValue = 900.0F), @Constant(floatValue = 6.0F)})
   private float astra$totemSpin(float degrees) {
      return TotemCustomizer.on() && TotemCustomizer.noSpin ? 0.0F : degrees;
   }

   @WrapOperation(method = "renderItemActivationAnimation", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
   private void astra$totemSize(PoseStack pose, float x, float y, float z, Operation<Void> original) {
      float k = TotemCustomizer.on() ? TotemCustomizer.popSize : 1.0F;
      original.call(pose, x * k, y * k, z * k);
   }

   @ModifyArg(method = "renderItemActivationAnimation", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 2)
   private float astra$totemDepth(float z) {
      // a fixed distance: the pop doesn't fly towards you and grow
      return TotemCustomizer.on() && TotemCustomizer.fixedSize ? -1.0F : z;
   }
}
