package com.astra.mixin;

import com.astra.ShieldDisabled;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpecialModelWrapper.class)
public class SpecialItemModelMixin {
   @WrapOperation(
      method = "update",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/special/SpecialModelRenderer;extractArgument(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/Object;")
   )
   private Object astra$markDisabledShield(
      SpecialModelRenderer<?> renderer, ItemStack stack, Operation<Object> original, @Local(argsOnly = true) ItemOwner holder
   ) {
      Object data = original.call(new Object[]{renderer, stack});
      return renderer instanceof ShieldSpecialRenderer
            && data instanceof DataComponentMap map
            && ShieldDisabled.appliesTo(holder == null ? null : holder.asLivingEntity(), stack)
         ? ShieldDisabled.mark(map)
         : data;
   }
}
