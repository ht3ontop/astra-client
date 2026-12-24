package com.astra.mixin;

import com.astra.fastquit.FastQuit;
import com.astra.fastquit.WorldInfo;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fast Quit (FastQuit port): a server saving in the background shows a toast when it is done, and
 * stops writing the world when it was deleted meanwhile.
 */
@Mixin(MinecraftServer.class)
public abstract class FastQuitMinecraftServerMixin {
   @Shadow
   @Final
   private static Logger LOGGER;

   @Inject(method = "onServerExit", at = @At("RETURN"))
   private void astra$fastquitFinishSaving(CallbackInfo ci) {
      if (FastQuit.engaged() && (Object) this instanceof IntegratedServer server) {
         FastQuit.onServerExit(server);
      }
   }

   @WrapWithCondition(method = "stopServer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;saveAll()V"))
   private boolean astra$fastquitSkipPlayersIfDeleted(PlayerList playerList) {
      if (this.astra$fastquitDeleted()) {
         LOGGER.info("Cancelled saving players because level was deleted");
         return false;
      }
      return true;
   }

   @Inject(method = "saveAllChunks", cancellable = true, at = {
      @At(value = "INVOKE", target = "Ljava/util/Iterator;next()Ljava/lang/Object;"),
      @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;saveDataTag(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/storage/WorldData;Lnet/minecraft/nbt/CompoundTag;)V")
   })
   private void astra$fastquitSkipChunksIfDeleted(CallbackInfoReturnable<Boolean> cir) {
      if (this.astra$fastquitDeleted()) {
         LOGGER.info("Cancelled saving worlds because level was deleted");
         cir.setReturnValue(false);
      }
   }

   @Unique
   private boolean astra$fastquitDeleted() {
      if (FastQuit.REPLACED || FastQuit.savingWorlds.isEmpty()) {
         return false;
      }
      WorldInfo info = FastQuit.savingWorlds.get(this);
      return info != null && info.deleted;
   }
}
