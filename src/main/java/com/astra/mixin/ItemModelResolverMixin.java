package com.astra.mixin;

import com.astra.LiveModels;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Item sizes changed live (LiveModels): the new held positions go on the layers this item adds. */
@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {
   @Unique
   private int astra$firstLayer;

   @Inject(method = "appendItemLayers", at = @At("HEAD"))
   private void astra$before(ItemStackRenderState state, ItemStack stack, ItemDisplayContext ctx, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
      this.astra$firstLayer = ((ItemStackRenderStateAccessor)state).astra$activeLayerCount();
   }

   @Inject(method = "appendItemLayers", at = @At("TAIL"))
   private void astra$liveTransforms(ItemStackRenderState state, ItemStack stack, ItemDisplayContext ctx, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
      if (stack.isEmpty() || LiveModels.none()) {
         return;
      }

      String model = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
      if (model.equals("shield")) {
         LivingEntity holder = owner == null ? null : owner.asLivingEntity();
         boolean noPose = com.astra.Effects.noShieldAnimation && holder == net.minecraft.client.Minecraft.getInstance().player;
         if (holder != null && !noPose && holder.isUsingItem() && holder.getUseItem() == stack) {
            model = "shield_blocking";
         }
      }

      ItemTransform t = LiveModels.get(model, ctx);
      if (t == null) {
         return;
      }

      ItemStackRenderStateAccessor acc = (ItemStackRenderStateAccessor)state;
      ItemStackRenderState.LayerRenderState[] layers = acc.astra$layers();
      for (int i = this.astra$firstLayer; i < acc.astra$activeLayerCount() && i < layers.length; i++) {
         layers[i].setTransform(t);
      }
   }
}
