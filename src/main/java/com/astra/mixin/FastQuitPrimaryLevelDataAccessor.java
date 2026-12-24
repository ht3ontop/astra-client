package com.astra.mixin;

import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Fast Quit (FastQuit port): renaming a world that is still saving. */
@Mixin(PrimaryLevelData.class)
public interface FastQuitPrimaryLevelDataAccessor {
   @Accessor("settings")
   LevelSettings astra$fastquitSettings();
}
