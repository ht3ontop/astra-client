package com.astra.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No Item Swap Animation: the hand doesn't dip when you switch items. Port of HeldItemRendererMixin from the
 * No Item Swap Animation mod (MIT, licenses/no-item-swap-animation-MIT.txt): before the renderer's tick the
 * "item in hand" it compares with is already the current one (so it sees no change), after it the hand is up again.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemSwapAnimationMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   private ItemStack mainHandItem;
   @Shadow
   private ItemStack offHandItem;
   @Shadow
   private float mainHandHeight;
   @Shadow
   private float offHandHeight;

   @Inject(method = "tick", at = @At("HEAD"))
   private void astra$noSwapHead(CallbackInfo ci) {
      if (this.minecraft.player != null && com.astra.MiniMods.noSwapOn()) {
         if (com.astra.Effects.noSwapMain) {
            this.mainHandItem = this.minecraft.player.getMainHandItem();
         }

         if (com.astra.Effects.noSwapOff) {
            this.offHandItem = this.minecraft.player.getOffhandItem();
         }
      }
   }

   @Inject(method = "tick", at = @At("TAIL"))
   private void astra$noSwapTail(CallbackInfo ci) {
      if (this.minecraft.player != null && com.astra.MiniMods.noSwapOn()) {
         if (com.astra.Effects.noSwapMain) {
            this.mainHandHeight = 1.0F;
         }

         if (com.astra.Effects.noSwapOff) {
            this.offHandHeight = 1.0F;
         }
      }
   }
}
