package com.astra;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;

public final class ExternalPack {
   public final String fileName;
   public final String displayName;
   public final String key;
   private final Path path;

   private static final Map<Path, java.nio.file.FileSystem> ZIP_FS = new ConcurrentHashMap<>();

   /** The pack's top folder as a path (a zip is opened read-only once and kept open); null if it can't be read. */
   public Path root() {
      if (this.zipEntries == null) {
         return this.path;
      }

      try {
         java.nio.file.FileSystem fs = ZIP_FS.computeIfAbsent(this.path, z -> {
            try {
               return java.nio.file.FileSystems.newFileSystem(z);
            } catch (IOException e) {
               throw new java.io.UncheckedIOException(e);
            }
         });
         return fs.getPath("/" + this.prefix);
      } catch (Exception e) {
         return null;
      }
   }

   public Path path() {
      return this.path;
   }
   private final String prefix;
   private final Map<String, String> zipEntries;
   public final boolean bundled;
   public boolean userAdded;
   /** Found in the game's resourcepacks folder (a VIP perk): always listed, curated lists don't filter it. */
   public boolean fromFolder;
   private static final Map<Path, ExternalPack.Cached> ZIP_CACHE = new ConcurrentHashMap<>();

   private ExternalPack(Path path, String prefix, Map<String, String> zipEntries) {
      this(path, path.getFileName().toString(), prefix, zipEntries, false);
   }

   private ExternalPack(Path path, String name, String prefix, Map<String, String> zipEntries, boolean bundled) {
      this.bundled = bundled;
      this.path = path;
      this.fileName = name;
      this.displayName = cleanName(this.fileName);
      this.key = key(this.fileName);
      this.prefix = prefix;
      this.zipEntries = zipEntries;
   }

   public static String key(String name) {
      String n = name.replaceAll("[§õ].", "").toLowerCase(Locale.ROOT).trim();
      if (n.endsWith(".disabled")) {
         n = n.substring(0, n.length() - 9);
      }

      if (n.endsWith(".zip")) {
         n = n.substring(0, n.length() - 4);
      }

      StringBuilder sb = new StringBuilder();
      n.codePoints().filter(Character::isLetterOrDigit).forEach(sb::appendCodePoint);
      return sb.toString();
   }

   /**
    * Every pack in a resourcepacks folder: folders and zips, also inside sub-folders (up to three
    * levels) and packs the launcher switched off (".zip.disabled").
    */
   public static List<ExternalPack> scan(Path dir) {
      List<ExternalPack> packs = new ArrayList<>();
      if (Files.isDirectory(dir)) {
         scanInto(dir, packs, 0);
      }

      return packs;
   }

   /** Broken packs already reported (path + size + time), so a rescan doesn't warn about them again. */
   private static final java.util.Set<String> UNREADABLE_WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

   private static String stampOf(Path p) {
      try {
         return Files.size(p) + "@" + Files.getLastModifiedTime(p).toMillis();
      } catch (IOException e) {
         return "?";
      }
   }

   private static void scanInto(Path dir, List<ExternalPack> packs, int depth) {
      try (Stream<Path> children = Files.list(dir)) {
         for (Path child : children.sorted().toList()) {
            String name = child.getFileName().toString();
            String lower = name.toLowerCase(Locale.ROOT);
            if (depth == 0 && name.equals("astra")) {
               continue;
            }

            try {
               if (Files.isDirectory(child)) {
                  if (Files.isRegularFile(child.resolve("pack.mcmeta"))) {
                     ExternalPack p = new ExternalPack(child, "", null);
                     p.fromFolder = true;
                     packs.add(p);
                  } else if (depth < 3) {
                     scanInto(child, packs, depth + 1);
                  }
               } else if (lower.endsWith(".zip") || lower.endsWith(".zip.disabled")) {
                  ExternalPack p = openZip(child);
                  if (p != null) {
                     p.fromFolder = true;
                     packs.add(p);
                  }
               }
            } catch (Exception e) {
               // Once per broken file: the pack list is rescanned often, and a broken zip used to fill the log.
               if (UNREADABLE_WARNED.add(child.toAbsolutePath() + "|" + stampOf(child))) {
                  AstraClient.LOGGER.warn("Skipping unreadable pack {}: {}", name, e.toString());
               }
            }
         }
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Could not list resource packs in {}", dir, e);
      }
   }

   public static List<ExternalPack> bundled() {
      List<ExternalPack> packs = new ArrayList<>();
      FabricLoader.getInstance().getModContainer("astra").flatMap(mod -> mod.findPath("assets/astra/bundled")).ifPresent(root -> {
         try (Stream<Path> children = Files.list(root)) {
            for (Path dir : children.sorted().toList()) {
               if (Files.isDirectory(dir)) {
                  String name = dir.getFileName().toString().replace("/", "");
                  packs.add(new ExternalPack(dir, name, "", null, true));
               }
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Could not list bundled packs", e);
         }
      });
      return packs;
   }

   /** A pack inside the mod (assets/astra/<folder>), e.g. Astra's own skies; null if it isn't there. */
   public static ExternalPack builtIn(String folder, String name) {
      return FabricLoader.getInstance().getModContainer("astra").flatMap(mod -> mod.findPath("assets/astra/" + folder))
         .map(dir -> new ExternalPack(dir, name, "", null, true)).orElse(null);
   }

   private static ExternalPack openZip(Path zip) throws IOException {
      long modified = Files.getLastModifiedTime(zip).toMillis();
      long size = Files.size(zip);
      ExternalPack.Cached c = ZIP_CACHE.get(zip);
      if (c != null && c.modified == modified && c.size == size) {
         return c.pack;
      }

      ExternalPack p = readZip(zip);
      ZIP_CACHE.put(zip, new ExternalPack.Cached(modified, size, p));
      return p;
   }

   private static ExternalPack readZip(Path zip) throws IOException {
      Map<String, String> entries = new HashMap<>();
      String prefix = null;

      try (ZipFile zf = new ZipFile(zip.toFile())) {
         Enumeration<? extends ZipEntry> en = zf.entries();

         while (en.hasMoreElements()) {
            String raw = en.nextElement().getName();
            String n = raw.replace('\\', '/');
            entries.put(n, raw);
            if (n.endsWith("pack.mcmeta") && (n.equals("pack.mcmeta") || n.endsWith("/pack.mcmeta"))) {
               String pre = n.substring(0, n.length() - "pack.mcmeta".length());
               if (prefix == null || pre.length() < prefix.length()) {
                  prefix = pre;
               }
            }
         }
      }

      return prefix == null ? null : new ExternalPack(zip, prefix, entries);
   }

   public String find(List<String> texturePaths) {
      for (String p : texturePaths) {
         if (this.has(rel(cutOff(p)))) {
            return p;
         }
      }

      return null;
   }

   public byte[] readTexture(String texturePath) throws IOException {
      return this.read(rel(cutOff(texturePath)));
   }

   /** "gui/widgets.png#0,0,182,22" -> "gui/widgets.png" (the part after # says what to cut out). */
   public static String cutOff(String path) {
      int i = path.indexOf('#');
      return i < 0 ? path : path.substring(0, i);
   }

   public byte[] readTextureMeta(String texturePath) throws IOException {
      String r = rel(cutOff(texturePath)) + ".mcmeta";
      return this.has(r) ? this.read(r) : null;
   }

   public List<String> list(Predicate<String> match) {
      List<String> out = new ArrayList<>();
      if (this.zipEntries != null) {
         for (String n : this.zipEntries.keySet()) {
            if (n.startsWith(this.prefix) && !n.endsWith("/")) {
               String rel = n.substring(this.prefix.length());
               if (match.test(rel)) {
                  out.add(rel);
               }
            }
         }

         return out;
      } else {
         try (Stream<Path> walk = Files.walk(this.path)) {
            for (Path p : walk.filter(x$0 -> Files.isRegularFile(x$0)).toList()) {
               String rel = this.path.relativize(p).toString().replace('\\', '/');
               if (match.test(rel)) {
                  out.add(rel);
               }
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Could not list {}", this.fileName, e);
         }

         return out;
      }
   }

   public byte[] readFile(String rel) throws IOException {
      return this.has(rel) ? this.read(rel) : null;
   }

   public byte[] readAsset(String assetPath) throws IOException {
      String r = "assets/minecraft/" + assetPath;
      return this.has(r) ? this.read(r) : null;
   }

   private static String rel(String texturePath) {
      return "assets/minecraft/textures/" + texturePath;
   }

   public boolean hasFile(String rel) {
      return this.has(rel);
   }

   private boolean has(String rel) {
      return this.zipEntries != null ? this.zipEntries.containsKey(this.prefix + rel) : Files.isRegularFile(this.path.resolve(rel));
   }

   private byte[] read(String rel) throws IOException {
      if (this.zipEntries == null) {
         return Files.readAllBytes(this.path.resolve(rel));
      }

      try (ZipFile zf = new ZipFile(this.path.toFile())) {
         String raw = this.zipEntries.get(this.prefix + rel);
         ZipEntry e = raw == null ? null : zf.getEntry(raw);
         if (e == null) {
            return null;
         }

         try (InputStream in = zf.getInputStream(e)) {
            return in.readAllBytes();
         }
      }
   }

   private static String cleanName(String fileName) {
      String n = fileName;
      if (n.toLowerCase().endsWith(".disabled")) {
         n = n.substring(0, n.length() - 9);
      }

      if (n.toLowerCase().endsWith(".zip")) {
         n = n.substring(0, n.length() - 4);
      }

      n = n.replaceAll("[§õ].", "").replace('_', ' ').trim();

      while (n.startsWith("!")) {
         n = n.substring(1).trim();
      }

      return n.isEmpty() ? fileName : n;
   }

   private record Cached(long modified, long size, ExternalPack pack) {
   }
}
