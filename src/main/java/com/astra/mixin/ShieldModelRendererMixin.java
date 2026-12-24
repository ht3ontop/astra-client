package com.astra.mixin;

import com.astra.ShieldDisabled;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.component.DataComponentMap;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShieldSpecialRenderer.class)
public class ShieldModelRendererMixin {
   @ModifyExpressionValue(
      method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/resources/model/ModelBakery;SHIELD_BASE:Lnet/minecraft/client/resources/model/Material;")
   )
   private Material astra$disabledBase(Material original, @Local(argsOnly = true) DataComponentMap data) {
      return data != null && ShieldDisabled.isMarked(data) ? ShieldDisabled.SPRITE : original;
   }

   @ModifyExpressionValue(
      method = "submit(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V",
      at = @At(value = "FIELD", target = "Lnet/minecraft/client/resources/model/ModelBakery;NO_PATTERN_SHIELD:Lnet/minecraft/client/resources/model/Material;")
   )
   private Material astra$disabledNoPattern(Material original, @Local(argsOnly = true) DataComponentMap data) {
      return data != null && ShieldDisabled.isMarked(data) ? ShieldDisabled.SPRITE_NOPATTERN : original;
   }
}
