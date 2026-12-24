package com.astra.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Fast Quit (FastQuit port): the session of a server. */
@Mixin(MinecraftServer.class)
public interface FastQuitMinecraftServerAccessor {
   @Accessor("storageSource")
   LevelStorageSource.LevelStorageAccess astra$fastquitStorageSource();
}
