package com.astra.mixin;

import com.astra.TotemCustomizer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem Customizer: the size of the totem in your hand, and no dip when one comes into your hand. */
@Mixin(ItemInHandRenderer.class)
public class TotemCustomizerHandMixin {
   @ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
   private float astra$totemNoDip(float equip, AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand) {
      if (!TotemCustomizer.on() || !TotemCustomizer.noEquipDip || Minecraft.getInstance().player == null) {
         return equip;
      }

      return Minecraft.getInstance().player.getItemInHand(hand).is(Items.TOTEM_OF_UNDYING) ? 0.0F : equip;
   }

   @Inject(
      method = "renderArmWithItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"
      )
   )
   private void astra$totemHeldSize(AbstractClientPlayer player, float tickDelta, float pitch, InteractionHand hand, float swingProgress, ItemStack item,
                                    float equipProgress, PoseStack matrices, SubmitNodeCollector queue, int light, CallbackInfo ci) {
      if (TotemCustomizer.on() && item.is(Items.TOTEM_OF_UNDYING)) {
         float s = TotemCustomizer.held();
         if (s != 1.0F) {
            matrices.scale(s, s, s);
         }
      }
   }
}
