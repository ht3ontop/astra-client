package com.astra.mixin;

import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3D Crystals: an end crystal item outside the inventory is drawn with the crystal's entity model (see Crystal3D). */
@Mixin(ItemModelResolver.class)
public abstract class Crystal3DMixin {
   @Inject(method = "appendItemLayers", at = @At("HEAD"), cancellable = true, require = 0)
   private void astra$crystal3d(ItemStackRenderState output, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
      if (com.astra.Crystal3D.active(stack, context)) {
         com.astra.studio.glow.BlastGlint.resolving = 0;
         com.astra.Crystal3D.append(output, context);
         ci.cancel();
      }
   }
}
