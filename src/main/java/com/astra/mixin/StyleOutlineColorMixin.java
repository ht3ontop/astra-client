package com.astra.mixin;

import com.astra.styles.PlayerOutline;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** the player outline: its own colour. */
@Mixin(EntityRenderer.class)
public class StyleOutlineColorMixin {
   @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
   private int astra$styleOutlineColor(Entity entity, Operation<Integer> original) {
      return PlayerOutline.outlines(entity) ? PlayerOutline.color() : original.call(entity);
   }
}
