package com.astra.mixin;

import java.util.List;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** LiveStyles: reloads only the parts of the game a style change touches (sky mod, shaders, atlases...). */
@Mixin(ReloadableResourceManager.class)
public interface ReloadableResourceManagerAccessor {
   @Accessor("listeners")
   List<PreparableReloadListener> astra$listeners();
}
