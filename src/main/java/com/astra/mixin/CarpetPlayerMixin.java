package com.astra.mixin;

import com.astra.carpet.CarpetPvp;
import com.astra.carpet.CarpetRules;
import com.astra.carpet.FakePlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Carpet PVP on players: a hit fake player keeps its knockback (no client gets it sent and resets it),
 * and with shieldStunning a disabled shield lets the next hit through right away.
 */
@Mixin(Player.class)
public abstract class CarpetPlayerMixin extends LivingEntity {
   protected CarpetPlayerMixin(EntityType<? extends LivingEntity> type, Level level) {
      super(type, level);
   }

   @Redirect(method = "causeExtraKnockback", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;hurtMarked:Z", ordinal = 0))
   private boolean astra$keepFakeKnockback(Entity target) {
      return target.hurtMarked && !(target instanceof FakePlayer && CarpetPvp.on());
   }

   @Inject(method = "blockUsingItem", at = @At("HEAD"))
   //#if MC >= 26.3
   //$$ private void astra$shieldStun(ServerLevel level, LivingEntity attacker, net.minecraft.world.damagesource.DamageSource source, float damage, boolean flag, CallbackInfo ci) {
   //#elseif MC >= 26.1
   //$$ private void astra$shieldStun(ServerLevel level, LivingEntity attacker, net.minecraft.world.damagesource.DamageSource source, float damage, CallbackInfo ci) {
   //#else
   private void astra$shieldStun(ServerLevel level, LivingEntity attacker, CallbackInfo ci) {
   //#endif
      if (!CarpetRules.shieldStunning || !CarpetPvp.on() || (Object)this instanceof FakePlayer) {
         return;
      }

      ItemStack itemStack = this.getItemBlockingWith();
      BlocksAttacks blocks = itemStack != null ? itemStack.get(DataComponents.BLOCKS_ATTACKS) : null;
      if (attacker.getSecondsToDisableBlocking() > 0.0F && blocks != null) {
         this.invulnerableTime = 20;
         level.getServer().execute(() -> this.invulnerableTime = 0);
      }
   }
}
