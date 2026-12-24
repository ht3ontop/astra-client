package com.astra.mixin;

import java.io.File;
import net.minecraft.server.packs.FilePackResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The zip a pack comes from (PackMetaCache). */
@Mixin(FilePackResources.FileResourcesSupplier.class)
public interface PackFileSupplierAccessor {
   @Accessor("content")
   File astra$file();
}
