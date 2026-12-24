package com.astra.mixin;

import java.nio.file.Path;
import net.minecraft.server.packs.PathPackResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The folder a pack comes from (PackMetaCache). */
@Mixin(PathPackResources.PathResourcesSupplier.class)
public interface PackPathSupplierAccessor {
   @Accessor("content")
   Path astra$path();
}
