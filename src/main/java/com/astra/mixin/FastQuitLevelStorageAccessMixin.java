package com.astra.mixin;

import com.astra.fastquit.FastQuit;
import com.astra.fastquit.WorldInfo;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.serialization.Dynamic;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.DirectoryLock;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.storage.PlayerDataStorage;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fast Quit (FastQuit port): a world session can be shared between a server that is still saving and
 * the world list (rename, delete, backup). FastQuit makes these methods {@code synchronized} with a mixin
 * config plugin; here the same is done with {@link WrapMethod} wrappers that lock on the session, and
 * only while Fast Quit is engaged (otherwise the vanilla methods run unchanged).
 */
@Mixin(LevelStorageSource.LevelStorageAccess.class)
public abstract class FastQuitLevelStorageAccessMixin {
   @Shadow
   @Final
   private String levelId;

   @Unique
   private Optional<IntegratedServer> astra$fastquitSavingWorld() {
      return FastQuit.getSavingWorld((LevelStorageSource.LevelStorageAccess) (Object) this);
   }

   // ---- synchronized access (FastQuit's @Synchronized) ----

   @WrapMethod(method = "createPlayerStorage")
   private PlayerDataStorage astra$fastquitSyncCreatePlayerStorage(Operation<PlayerDataStorage> original) {
      if (!FastQuit.engaged()) {
         return original.call();
      }
      synchronized (this) {
         return original.call();
      }
   }

   @WrapMethod(method = "getSummary")
   private LevelSummary astra$fastquitSyncGetSummary(Dynamic<?> dynamic, Operation<LevelSummary> original) {
      if (!FastQuit.engaged()) {
         return original.call(dynamic);
      }
      synchronized (this) {
         return original.call(dynamic);
      }
   }

   @WrapMethod(method = "getDataTag(Z)Lcom/mojang/serialization/Dynamic;")
   private Dynamic<?> astra$fastquitSyncGetDataTag(boolean fallback, Operation<Dynamic<?>> original) {
      if (!FastQuit.engaged()) {
         return original.call(fallback);
      }
      synchronized (this) {
         return original.call(fallback);
      }
   }

   @WrapMethod(method = "saveDataTag(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/storage/WorldData;Lnet/minecraft/nbt/CompoundTag;)V")
   private void astra$fastquitSyncSaveDataTag(RegistryAccess registries, WorldData worldData, CompoundTag playerTag, Operation<Void> original) {
      if (!FastQuit.engaged()) {
         original.call(registries, worldData, playerTag);
         return;
      }
      synchronized (this) {
         original.call(registries, worldData, playerTag);
      }
   }

   @WrapMethod(method = "saveLevelData")
   private void astra$fastquitSyncSaveLevelData(CompoundTag tag, Operation<Void> original) {
      if (!FastQuit.engaged()) {
         original.call(tag);
         return;
      }
      synchronized (this) {
         original.call(tag);
      }
   }

   /** Backup of a world that is still saving: wait for it first (FastQuit waits at HEAD of the method). */
   @WrapMethod(method = "makeWorldBackup")
   private long astra$fastquitSyncMakeWorldBackup(Operation<Long> original) {
      if (!FastQuit.engaged()) {
         return original.call();
      }
      // waits before taking the session monitor, so the saving server can still use the session meanwhile
      this.astra$fastquitSavingWorld().ifPresent(FastQuit::wait);
      synchronized (this) {
         return original.call();
      }
   }

   @WrapMethod(method = "deleteLevel")
   private void astra$fastquitSyncDeleteLevel(Operation<Void> original) {
      if (!FastQuit.engaged()) {
         original.call();
         return;
      }
      synchronized (this) {
         original.call();
      }
   }

   @WrapMethod(method = "modifyLevelDataWithoutDatafix")
   private void astra$fastquitSyncModifyLevelData(Consumer<CompoundTag> modifier, Operation<Void> original) {
      if (!FastQuit.engaged()) {
         original.call(modifier);
         return;
      }
      synchronized (this) {
         original.call(modifier);
      }
   }

   @WrapMethod(method = "restoreLevelDataFromOld")
   private boolean astra$fastquitSyncRestoreLevelData(Operation<Boolean> original) {
      if (!FastQuit.engaged()) {
         return original.call();
      }
      synchronized (this) {
         return original.call();
      }
   }

   @WrapMethod(method = "close")
   private void astra$fastquitSyncClose(Operation<Void> original) {
      if (!FastQuit.engaged()) {
         original.call();
         return;
      }
      synchronized (this) {
         original.call();
      }
   }

   // ---- FastQuit's injections ----

   /** Renaming a world that is still saving: rename the running server's level too, or it would write the old name back. */
   @Inject(method = "renameLevel(Ljava/lang/String;)V", at = @At("TAIL"))
   private void astra$fastquitRenameSavingWorld(String name, CallbackInfo ci) {
      if (!FastQuit.engaged()) {
         return;
      }
      this.astra$fastquitSavingWorld().ifPresent(server -> {
         if (server.getWorldData() instanceof PrimaryLevelData data) {
            ((FastQuitLevelSettingsAccessor) (Object) ((FastQuitPrimaryLevelDataAccessor) data).astra$fastquitSettings()).astra$fastquitSetLevelName(name);
         }
      });
   }

   /** Deleting a world that is still saving: tell the server to stop writing it. */
   @Inject(method = "deleteLevel", at = @At("TAIL"))
   private void astra$fastquitDeleteSavingWorld(CallbackInfo ci) {
      if (!FastQuit.engaged()) {
         return;
      }
      this.astra$fastquitSavingWorld().map(FastQuit.savingWorlds::get).ifPresent((WorldInfo info) -> info.deleted = true);
   }

   /** A session borrowed from a saving server must not release the server's lock when the world list closes it. */
   @WrapWithCondition(method = "close", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/DirectoryLock;close()V"))
   private boolean astra$fastquitKeepBorrowedLock(DirectoryLock lock) {
      if (!FastQuit.engaged()) {
         return true;
      }
      return !FastQuit.occupiedSessions.remove((LevelStorageSource.LevelStorageAccess) (Object) this);
   }

   @Inject(method = "checkLock", at = @At("HEAD"))
   private void astra$fastquitWarnUnsynchronizedAccess(CallbackInfo ci) {
      if (!FastQuit.engaged() || Thread.holdsLock(this)) {
         return;
      }
      this.astra$fastquitSavingWorld().ifPresent(server -> {
         FastQuit.warn("Un-synchronized access to \"" + this.levelId + "\" session!");
         if (!server.isSameThread()) {
            FastQuit.wait(server);
         }
      });
   }
}
