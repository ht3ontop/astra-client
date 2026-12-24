package com.astra.mixin;

import com.astra.PackFolders;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.validation.DirectoryValidator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Pack folders: resource packs inside a sub folder of resourcepacks (one level deep) are found too,
 * with the id "file/Folder/pack.zip". Only for resource packs, not data packs.
 */
@Mixin(FolderRepositorySource.class)
public abstract class PackFoldersSourceMixin {
   @Shadow
   @Final
   private Path folder;
   @Shadow
   @Final
   private PackType packType;
   @Shadow
   @Final
   private PackSource packSource;
   @Shadow
   @Final
   private DirectoryValidator validator;
   @Shadow
   @Final
   private static PackSelectionConfig DISCOVERED_PACK_SELECTION_CONFIG;

   @Inject(method = "loadPacks", at = @At("TAIL"))
   private void astra$subFolders(Consumer<Pack> out, CallbackInfo ci) {
      if (this.packType != PackType.CLIENT_RESOURCES || !Files.isDirectory(this.folder)) {
         return;
      }

      if (com.astra.MiniMods.installed("pack_folder")) {
         return; // the Pack folder mod finds them itself
      }

      // Every folder below resourcepacks that isn't a pack itself, any depth (like the Pack folder mod).
      List<Path> dirs = new java.util.ArrayList<>();
      Path top = this.folder;
      try {
         Files.walkFileTree(top, java.util.EnumSet.noneOf(java.nio.file.FileVisitOption.class), 16, new java.nio.file.SimpleFileVisitor<Path>() {
            @Override
            public java.nio.file.FileVisitResult preVisitDirectory(Path dir, java.nio.file.attribute.BasicFileAttributes attrs) {
               if (dir.equals(top)) {
                  return java.nio.file.FileVisitResult.CONTINUE;
               }

               // A pack (or a hidden folder): don't look inside.
               if (PackFolders.isPackDir(dir) || dir.getFileName().toString().startsWith(".")) {
                  return java.nio.file.FileVisitResult.SKIP_SUBTREE;
               }

               dirs.add(dir);
               return java.nio.file.FileVisitResult.CONTINUE;
            }

            @Override
            public java.nio.file.FileVisitResult visitFileFailed(Path file, java.io.IOException e) {
               return java.nio.file.FileVisitResult.CONTINUE;
            }
         });
      } catch (Exception e) {
         return;
      }

      Path root = this.folder.toAbsolutePath().normalize();
      for (Path dir : dirs) {
         try {
            FolderRepositorySource.discoverPacks(dir, this.validator, (path, supplier) -> {
               StringBuilder rel = new StringBuilder();
               for (Path seg : root.relativize(path.toAbsolutePath().normalize())) {
                  if (!rel.isEmpty()) {
                     rel.append('/');
                  }

                  rel.append(seg);
               }

               String name = rel.toString();
               PackLocationInfo info = new PackLocationInfo("file/" + name, Component.literal(name), this.packSource, Optional.empty());
               Pack pack = Pack.readMetaAndCreate(info, supplier, this.packType, DISCOVERED_PACK_SELECTION_CONFIG);
               if (pack != null) {
                  out.accept(pack);
               }
            });
         } catch (Exception e) {
            com.astra.AstraClient.LOGGER.warn("Couldn't list packs in {}: {}", dir, e.toString());
         }
      }
   }
}
