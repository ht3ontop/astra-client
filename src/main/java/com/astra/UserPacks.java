package com.astra;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;

public final class UserPacks {
   private UserPacks() {
   }

   public static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("packs");
   }

   public static List<ExternalPack> scan() {
      List<ExternalPack> packs = ExternalPack.scan(dir());
      packs.forEach(p -> p.userAdded = true);
      return packs;
   }

   public static String add(Path source) throws IOException {
      if (Files.isDirectory(source) && !Files.isRegularFile(source.resolve("pack.mcmeta"))) {
         try (Stream<Path> kids = Files.list(source)) {
            List<Path> packs = kids.filter(k -> Files.isRegularFile(k.resolve("pack.mcmeta"))).toList();
            if (packs.size() == 1) {
               source = packs.get(0);
            }
         }
      }

      String name = source.getFileName().toString();
      Files.createDirectories(dir());
      Path dest = dir().resolve(name);
      Path src = source.toAbsolutePath().normalize();
      Path dst = dest.toAbsolutePath().normalize();
      if (src.equals(dst)) {
         // already in My Packs: copying it onto itself first deleted the pack
         return name;
      }

      if (dst.startsWith(src) || src.startsWith(dst)) {
         throw new IOException("'" + name + "' can't be added from inside Astra's own packs folder");
      }

      if (Files.isDirectory(source)) {
         if (!Files.isRegularFile(source.resolve("pack.mcmeta"))) {
            throw new IOException("'" + name + "' isn't a resource pack (no pack.mcmeta inside)");
         }

         deleteRecursively(dest);

         try (Stream<Path> walk = Files.walk(source)) {
            for (Path p : walk.toList()) {
               Path target = dest.resolve(source.relativize(p).toString());
               if (Files.isDirectory(p)) {
                  Files.createDirectories(target);
               } else {
                  Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
               }
            }
         }

         return name;
      } else {
         if (!name.toLowerCase().endsWith(".zip")) {
            throw new IOException("'" + name + "' isn't a .zip resource pack");
         }

         try (ZipFile zip = new ZipFile(source.toFile())) {
            boolean hasMeta = zip.stream().anyMatch(ex -> ex.getName().replace('\\', '/').endsWith("pack.mcmeta"));
            if (!hasMeta) {
               throw new IOException("'" + name + "' isn't a resource pack (no pack.mcmeta)");
            }
         } catch (IOException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("'")) {
               throw e;
            }

            throw new IOException("'" + name + "' couldn't be opened as a .zip");
         }

         Files.copy(source, dest, StandardCopyOption.REPLACE_EXISTING);
         return name;
      }
   }

   public static void remove(String fileName) throws IOException {
      deleteRecursively(dir().resolve(fileName));
   }

   private static void deleteRecursively(Path p) throws IOException {
      if (Files.exists(p)) {
         try (Stream<Path> walk = Files.walk(p)) {
            for (Path q : walk.sorted(Comparator.reverseOrder()).toList()) {
               Files.delete(q);
            }
         }
      }
   }
}
