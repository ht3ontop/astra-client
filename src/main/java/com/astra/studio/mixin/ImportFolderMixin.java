package com.astra.studio.mixin;

import java.util.LinkedHashSet;
import java.util.Set;
import com.astra.studio.importer.PackImporter;
import net.minecraft.client.resources.ClientPackSource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PackRepository.class})
public abstract class ImportFolderMixin {
   @Shadow
   @Final
   @Mutable
   private Set<RepositorySource> sources;

   @Inject(
      method = {"<init>"},
      at = {@At("RETURN")}
   )
   private void astra$importFolder(RepositorySource[] given, CallbackInfo ci) {
      for (RepositorySource s : given) {
         if (s instanceof ClientPackSource) {
            Set<RepositorySource> all = new LinkedHashSet<>(this.sources);
            all.add(PackImporter.SOURCE);
            this.sources = all;
            return;
         }
      }
   }
}
