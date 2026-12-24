package com.astra.mixin;

import com.astra.carpet.CarpetPvp;
import com.astra.carpet.CarpetRules;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.commands.data.EntityDataAccessor;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Carpet PVP's editablePlayerNbt: /data merge works on players too. */
@Mixin(EntityDataAccessor.class)
public abstract class CarpetPlayerNbtMixin {
   @Shadow
   @Final
   private Entity entity;

   @Inject(method = "setData", at = @At("HEAD"), cancellable = true)
   private void astra$allowPlayerNbtSet(CompoundTag nbt, CallbackInfo ci) {
      if (CarpetRules.editablePlayerNbt && CarpetPvp.on() && this.entity instanceof Player) {
         UUID uuid = this.entity.getUUID();
         try (ProblemReporter.ScopedCollector collector = new ProblemReporter.ScopedCollector(this.entity.problemPath(), com.astra.AstraClient.LOGGER)) {
            this.entity.load(TagValueInput.create(collector, this.entity.registryAccess(), nbt));
            this.entity.setUUID(uuid);
         }

         ci.cancel();
      }
   }
}
