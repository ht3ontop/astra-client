package com.astra.studio.mixin;

import com.astra.studio.glow.BlastGlint;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemModelResolver.class})
public abstract class BlastGlintResolverMixin {
   @Inject(
      method = {"appendItemLayers"},
      at = {@At("HEAD")}
   )
   private void astra$markBlast(ItemStackRenderState output, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
      int kind = BlastGlint.kind(stack);
      BlastGlint.resolving = kind;
      if (kind != 0) {
         ((BlastGlint.Marked)output).astra$setGlintKind(kind);
      }
   }

   @Inject(
      method = {"appendItemLayers"},
      at = {@At("RETURN")}
   )
   private void astra$markDone(ItemStackRenderState output, ItemStack stack, ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
      BlastGlint.resolving = 0;
   }
}
