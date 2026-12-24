package com.astra.mixin;

import net.minecraft.world.level.LevelSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Fast Quit (FastQuit port): renaming a world that is still saving. */
@Mixin(LevelSettings.class)
public interface FastQuitLevelSettingsAccessor {
   @Mutable
   @Accessor("levelName")
   void astra$fastquitSetLevelName(String name);
}
