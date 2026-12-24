package com.astra;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.server.packs.repository.Pack;

/**
 * Faster pack lists: every reload (F3+T, the pack screen, a server pack, style changes) Minecraft opens every
 * pack in resourcepacks again to read its pack.mcmeta - with 150 zips that's a lot of opening. A pack whose file
 * didn't change (same size and time) keeps what was read last time.
 */
public final class PackMetaCache {
   private record Entry(String stamp, Pack.Metadata meta) {
   }

   private static final Map<String, Entry> CACHE = new ConcurrentHashMap<>();
   /** Game test: answers from the cache / read from the file. */
   public static int hitsForTest;
   public static int missesForTest;
   /** Game test: switch the cache off to measure without it. */
   public static boolean disabledForTest;

   private PackMetaCache() {
   }

   public static Pack.Metadata get(PackLocationInfo info, Pack.ResourcesSupplier supplier, PackFormat format, PackType type, Supplier<Pack.Metadata> read) {
      String stamp = disabledForTest ? null : stamp(supplier);
      if (stamp == null) {
         return read.get();
      }

      String key = type.name() + "|" + format + "|" + info.id();
      Entry e = CACHE.get(key);
      if (e != null && e.stamp.equals(stamp)) {
         hitsForTest++;
         return e.meta;
      }

      Pack.Metadata meta = read.get();
      missesForTest++;
      if (meta != null) {
         CACHE.put(key, new Entry(stamp, meta));
      } else {
         CACHE.remove(key);
      }

      return meta;
   }

   /** Where the pack is and when it last changed; null = not a pack file / folder (not cached). */
   private static String stamp(Pack.ResourcesSupplier supplier) {
      try {
         Path p;
         if (supplier instanceof com.astra.mixin.PackFileSupplierAccessor f) {
            p = f.astra$file().toPath();
         } else if (supplier instanceof com.astra.mixin.PackPathSupplierAccessor d) {
            // a folder: its pack.mcmeta decides (the folder's own time doesn't change when that file does)
            p = d.astra$path().resolve("pack.mcmeta");
         } else {
            return null;
         }

         if (!Files.isRegularFile(p)) {
            return null;
         }

         return p.toAbsolutePath() + "|" + Files.size(p) + "|" + Files.getLastModifiedTime(p).toMillis();
      } catch (Exception e) {
         return null;
      }
   }
}
