package com.astra.mixin;

import com.astra.Effects;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Elytra Tweaks: an elytra in your hand can't be put on an armor stand (the click is swallowed, nothing is sent). */
@Mixin(MultiPlayerGameMode.class)
public abstract class ElytraStandMixin {
   @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
   private void astra$noStandAt(Player player, Entity target, EntityHitResult hit, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (Effects.elytraTweaks && Effects.elytraNoStand && target instanceof ArmorStand && player.getItemInHand(hand).is(Items.ELYTRA)) {
         cir.setReturnValue(InteractionResult.CONSUME);
      }
   }

   @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
   private void astra$noStand(Player player, Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      if (Effects.elytraTweaks && Effects.elytraNoStand && target instanceof ArmorStand && player.getItemInHand(hand).is(Items.ELYTRA)) {
         cir.setReturnValue(InteractionResult.CONSUME);
      }
   }
}
