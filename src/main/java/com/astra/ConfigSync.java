package com.astra;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

public final class ConfigSync {
   private static final String ID = "astra";
   private static final List<String> FILES = List.of(
      "astra.json", "astra_effects.json", "astra_configs.json", "astra_stats.json"
   );
   private static final String STAMP = "astra_synced.txt";

   private ConfigSync() {
   }

   private static Path shared() {
      String test = System.getProperty("astra.shared");
      return test != null ? Path.of(test) : Path.of(System.getProperty("user.home")).resolve(".astra");
   }

   private static boolean devWithoutTestFolder() {
      return FabricLoader.getInstance().isDevelopmentEnvironment() && System.getProperty("astra.shared") == null;
   }

   private static Path local() {
      return FabricLoader.getInstance().getConfigDir();
   }

   private static long stamp(Path dir) {
      try {
         Path f = dir.resolve("astra_synced.txt");
         return Files.isRegularFile(f) ? Long.parseLong(Files.readString(f).trim()) : 0L;
      } catch (Exception e) {
         return 0L;
      }
   }

   private static void writeStamp(Path dir, long t) throws IOException {
      Files.createDirectories(dir);
      com.astra.AtomicIo.writeString(dir.resolve("astra_synced.txt"), Long.toString(t));
   }

   public static boolean pull() {
      if (devWithoutTestFolder()) {
         return false;
      }

      try {
         Path from = shared();
         Path to = local();
         if (!Files.isRegularFile(from.resolve("astra.json"))) {
            return false;
         }

         long theirs = stamp(from);
         long ours = stamp(to);
         boolean fresh = !Files.isRegularFile(to.resolve("astra.json"));
         if (!fresh && theirs <= ours) {
            return false;
         }

         mirror(from, to);
         writeStamp(to, theirs);
         AstraClient.LOGGER.info("Took your Astra setup from {} (newer than this install's)", from);
         return true;
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't take the shared Astra setup", e);
         return false;
      }
   }

   public static synchronized void push() {
      if (!devWithoutTestFolder()) {
         try {
            Path from = local();
            Path to = shared();
            if (!Files.isRegularFile(from.resolve("astra.json"))) {
               return;
            }

            // Sign-ins are never shared: drop the copy older versions put into the shared folder (every start,
            // also when nothing else is shared; this install keeps its own config/astra/accounts.json).
            Files.deleteIfExists(to.resolve("astra").resolve("accounts.json"));

            // Nothing changed here since the last sync: don't share. Otherwise an older install (another launcher
            // profile) that is only opened and closed again would overwrite the newer setup everywhere.
            if (Files.isRegularFile(to.resolve("astra.json")) && newest(from) <= stamp(from)) {
               return;
            }

            mirror(from, to);
            long now = System.currentTimeMillis();
            writeStamp(to, now);
            writeStamp(from, now);
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't share the Astra setup", e);
         }
      }
   }

   /** When the setup here was last changed (the setting files and the top level of config/astra). */
   private static long newest(Path dir) {
      long t = 0L;
      try {
         for (String f : FILES) {
            Path p = dir.resolve(f);
            if (Files.isRegularFile(p)) {
               t = Math.max(t, Files.getLastModifiedTime(p).toMillis());
            }
         }

         Path sub = dir.resolve("astra");
         if (Files.isDirectory(sub)) {
            try (Stream<Path> list = Files.list(sub)) {
               for (Path p : list.toList()) {
                  if (Files.isRegularFile(p) && !cache(sub.relativize(p))) {
                     t = Math.max(t, Files.getLastModifiedTime(p).toMillis());
                  }
               }
            }
         }
      } catch (IOException e) {
         return Long.MAX_VALUE; // unsure: share as before
      }

      return t;
   }

   private static void mirror(Path from, Path to) throws IOException {
      Files.createDirectories(to);

      for (String f : FILES) {
         Path a = from.resolve(f);
         Path b = to.resolve(f);
         if (Files.isRegularFile(a)) {
            copyIfChanged(a, b);
         }
      }

      Path dirA = from.resolve("astra");
      Path dirB = to.resolve("astra");
      if (Files.isDirectory(dirA)) {
         // Skips the cache folders without even listing them (the browser profile alone has thousands of files).
         List<Path> files = new java.util.ArrayList<>();
         Files.walkFileTree(dirA, new java.nio.file.SimpleFileVisitor<Path>() {
            @Override
            public java.nio.file.FileVisitResult preVisitDirectory(Path d, java.nio.file.attribute.BasicFileAttributes at) {
               return !d.equals(dirA) && cache(dirA.relativize(d)) ? java.nio.file.FileVisitResult.SKIP_SUBTREE : java.nio.file.FileVisitResult.CONTINUE;
            }

            @Override
            public java.nio.file.FileVisitResult visitFile(Path f, java.nio.file.attribute.BasicFileAttributes at) {
               if (at.isRegularFile() && !cache(dirA.relativize(f))) {
                  files.add(f);
               }

               return java.nio.file.FileVisitResult.CONTINUE;
            }
         });
         for (Path a : files) {
            if (!privateFile(dirA.relativize(a))) {
               copyIfChanged(a, dirB.resolve(dirA.relativize(a).toString()));
            }
         }

         if (Files.isDirectory(dirB)) {
            // Caches in the shared folder (older versions copied them there) go away. Caches of this install are
            // never touched when taking the shared setup: the old Style Cloud looks (can't be downloaded again) and
            // the built-in browser's sign-ins were wiped every time another install's setup was newer.
            boolean intoShared = to.equals(shared());
            List<Path> all = new java.util.ArrayList<>();
            Files.walkFileTree(dirB, new java.nio.file.SimpleFileVisitor<Path>() {
               @Override
               public java.nio.file.FileVisitResult preVisitDirectory(Path d, java.nio.file.attribute.BasicFileAttributes at) {
                  if (!intoShared && !d.equals(dirB) && cache(dirB.relativize(d))) {
                     return java.nio.file.FileVisitResult.SKIP_SUBTREE;
                  }

                  all.add(d);
                  return java.nio.file.FileVisitResult.CONTINUE;
               }

               @Override
               public java.nio.file.FileVisitResult visitFile(Path f, java.nio.file.attribute.BasicFileAttributes at) {
                  all.add(f);
                  return java.nio.file.FileVisitResult.CONTINUE;
               }
            });
            all.sort(Comparator.reverseOrder());
            for (Path b : all) {
               if (b.equals(dirB)) {
                  continue;
               }

               Path a = dirA.resolve(dirB.relativize(b).toString());
               String rel = dirB.relativize(b).toString().replace(java.io.File.separatorChar, '/');
               boolean keep = rel.equals("accounts.json") || rel.equals("accounts") || rel.startsWith("accounts/") || rel.equals("update.json")
                  || rel.equals("changelog_seen.txt") || rel.equals("discord.json");
               boolean isCache = cache(dirB.relativize(b));
               if (!intoShared && isCache) {
                  continue;
               }

               if (!keep && (isCache || !Files.exists(a))) {
                  try {
                     Files.delete(b);
                  } catch (java.nio.file.DirectoryNotEmptyException kept) {
                     // still holds something of this install that stays (a cache)
                  }
               }
            }
         }
      }
   }

   /**
    * Caches that are not your setup: the built-in browser's profile (80+ MB, changes all the time) and the Style Cloud
    * downloads. Copying them on every Apply hammered the disk and froze the game.
    */
   /** The account switcher's sign-ins (Microsoft tokens) stay in this install only; every install has its own list. */
   private static boolean privateFile(Path rel) {
      String r = rel.toString().replace(java.io.File.separatorChar, '/');
      return r.equals("accounts.json") || r.equals("swap_dir.txt");
   }

   private static boolean cache(Path rel) {
      String r = rel.toString().replace(java.io.File.separatorChar, '/');
      return r.startsWith("browser-profile") || r.startsWith("style_cloud") || r.startsWith("cloud_styles") || r.endsWith(".tmp");
   }

   private static void copyIfChanged(Path a, Path b) throws IOException {
      if (!Files.isRegularFile(b) || Files.size(a) != Files.size(b) || !Files.getLastModifiedTime(a).equals(Files.getLastModifiedTime(b))) {
         Files.createDirectories(b.getParent());
         AtomicIo.write(b, Files.readAllBytes(a));
         Files.setLastModifiedTime(b, Files.getLastModifiedTime(a));
      }
   }
}
