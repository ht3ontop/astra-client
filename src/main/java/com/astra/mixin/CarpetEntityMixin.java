package com.astra.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.astra.carpet.CarpetPvp;
import com.astra.carpet.CarpetRules;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carpet PVP's editablePlayerNbt: players can ride players, and both sides see it right away. */
@Mixin(Entity.class)
public abstract class CarpetEntityMixin {
   @Unique
   private static boolean astra$nbt() {
      return CarpetRules.editablePlayerNbt && CarpetPvp.on();
   }

   @Unique
   private void astra$syncPassengers(Entity passenger) {
      Entity self = (Entity)(Object)this;
      if (!passenger.level().isClientSide() && passenger instanceof ServerPlayer sp) {
         sp.connection.send(new ClientboundSetPassengersPacket(passenger));
      }

      if (!self.level().isClientSide() && self instanceof ServerPlayer sp) {
         sp.connection.send(new ClientboundSetPassengersPacket(self));
      }
   }

   @Inject(method = "removePassenger", at = @At("TAIL"))
   private void astra$removePassengerForce(Entity passenger, CallbackInfo ci) {
      if (astra$nbt()) {
         this.astra$syncPassengers(passenger);
      }
   }

   @Inject(method = "addPassenger", at = @At("TAIL"))
   private void astra$addPassengerForce(Entity passenger, CallbackInfo ci) {
      if (astra$nbt()) {
         this.astra$syncPassengers(passenger);
      }
   }

   @WrapOperation(method = "startRiding(Lnet/minecraft/world/entity/Entity;ZZ)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;canSerialize()Z"))
   private boolean astra$allowPlayerRiding(EntityType<?> type, Operation<Boolean> original) {
      return astra$nbt() && type == EntityType.PLAYER || original.call(type);
   }
}
