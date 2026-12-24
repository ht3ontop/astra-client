package com.astra.mixin;

import com.astra.Effects;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Numerical Enchantments: "Sharpness V" is shown as "Sharpness 5". */
@Mixin(Enchantment.class)
public class NumericalEnchantMixin {
   @WrapOperation(method = "getFullname", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
   private static MutableComponent astra$number(String key, Operation<MutableComponent> original) {
      if (Effects.numericalEnchants && key.startsWith("enchantment.level.")) {
         return Component.literal(key.substring("enchantment.level.".length()));
      }

      return original.call(key);
   }
}
