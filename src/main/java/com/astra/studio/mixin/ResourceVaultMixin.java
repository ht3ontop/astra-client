package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.io.IOException;
import java.io.InputStream;
import com.astra.studio.access.Vault;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({Resource.class})
public abstract class ResourceVaultMixin {
   @Shadow
   public abstract PackResources source();

   @ModifyReturnValue(
      method = {"open"},
      at = {@At("RETURN")}
   )
   private InputStream astra$decrypt(InputStream in) throws IOException {
      PackResources pack = this.source();
      return pack != null && pack.packId().contains("astrax") ? Vault.wrap(in) : in;
   }
}
