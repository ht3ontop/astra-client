package com.astra.mixin;

import com.astra.carpet.CarpetPvp;
import com.astra.carpet.CarpetRules;
import net.minecraft.server.commands.RideCommand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Carpet PVP's editablePlayerNbt: /ride can mount players. */
@Mixin(RideCommand.class)
public abstract class CarpetRideCommandMixin {
   @Redirect(method = "mount", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getType()Lnet/minecraft/world/entity/EntityType;"))
   private static EntityType<?> astra$allowPlayerMounts(Entity entity) {
      EntityType<?> type = entity.getType();
      return type == EntityType.PLAYER && CarpetRules.editablePlayerNbt && CarpetPvp.on() ? EntityType.PIG : type;
   }
}
