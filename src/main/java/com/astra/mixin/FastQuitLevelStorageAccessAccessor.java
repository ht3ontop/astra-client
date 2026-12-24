package com.astra.mixin;

import net.minecraft.util.DirectoryLock;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Fast Quit (FastQuit port): lock and directory of a world session. */
@Mixin(LevelStorageSource.LevelStorageAccess.class)
public interface FastQuitLevelStorageAccessAccessor {
   @Accessor("lock")
   DirectoryLock astra$fastquitLock();

   @Accessor("levelDirectory")
   LevelStorageSource.LevelDirectory astra$fastquitLevelDirectory();
}
