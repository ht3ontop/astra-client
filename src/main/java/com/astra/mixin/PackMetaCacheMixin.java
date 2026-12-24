package com.astra.mixin;

import com.astra.PackMetaCache;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Faster pack lists: pack.mcmeta of an unchanged pack file is not read again (see PackMetaCache). */
@Mixin(Pack.class)
public class PackMetaCacheMixin {
   @WrapOperation(
      method = "readMetaAndCreate",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/packs/repository/Pack;readPackMetadata(Lnet/minecraft/server/packs/PackLocationInfo;Lnet/minecraft/server/packs/repository/Pack$ResourcesSupplier;Lnet/minecraft/server/packs/metadata/pack/PackFormat;Lnet/minecraft/server/packs/PackType;)Lnet/minecraft/server/packs/repository/Pack$Metadata;"
      )
   )
   private static Pack.Metadata astra$cachedMeta(PackLocationInfo info, Pack.ResourcesSupplier supplier, PackFormat format, PackType type, Operation<Pack.Metadata> original) {
      return PackMetaCache.get(info, supplier, format, type, () -> original.call(info, supplier, format, type));
   }
}
