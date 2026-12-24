package com.astra.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Fast Quit (FastQuit port): keep the client running while waiting for a world to finish saving. */
@Mixin(Minecraft.class)
public interface FastQuitMinecraftAccessor {
   @Invoker("runTick")
   void astra$fastquitRunTick(boolean advanceGameTime);
}
