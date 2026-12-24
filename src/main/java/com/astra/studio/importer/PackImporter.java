package com.astra.studio.importer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import com.astra.studio.ButtonMaker;
import com.astra.studio.StyleCatalog;
import com.astra.studio.access.Vault;
import com.astra.studio.config.ModConfig;
import com.astra.studio.preview.PreviewTextures;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.level.validation.DirectoryValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PackImporter {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   public static final String FOLDER_PREFIX = "astra_";
   public static final String ID_PREFIX = "file/astra_";
   private static final String MARK = "imp_";
   private static final Map<StyleCatalog.Category, PackImporter.Spec> SPECS = new EnumMap<>(StyleCatalog.Category.class);
   private static final Map<String, String> OLD_ITEMS = Map.of(
      "golden_apple", "apple_golden", "enchanted_golden_apple", "apple_golden", "totem_of_undying", "totem", "firework_rocket", "fireworks"
   );
   private static final Map<String, String> OLD_BLOCKS = Map.of("cobweb", "web");
   private static final List<String> GENERIC = List.of(
      "item/generated",
      "item/handheld",
      "item/handheld_rod",
      "item/handheld_mace",
      "block/block",
      "block/cube",
      "block/cube_all",
      "block/cube_column",
      "block/cube_bottom_top",
      "block/cross",
      "block/thin_block",
      "block/cube_mirrored_all",
      "block/leaves"
   );
   private static int format;
   private static final Pattern VALID;
   private static final Pattern REF;
   public static final String IMPORT_DIR = "Astra Imports";
   public static final RepositorySource SOURCE;
   private static final String TEX = "assets/minecraft/textures/";
   private static final String EFFECT = "assets/minecraft/textures/gui/sprites/container/inventory/";
   private static final String[][] MOVED;
   private static final String[] MOON;
   private static boolean repaired;
   private static List<PackImporter.Imported> cache;

   private static PackImporter.Spec armor(String... materials) {
      List<String> tex = new ArrayList<>();
      List<String[]> conv = new ArrayList<>();

      for (String m : materials) {
         tex.add("entity/equipment/humanoid/" + m + ".png");
         tex.add("entity/equipment/humanoid_leggings/" + m + ".png");
         conv.add(new String[]{"textures/models/armor/" + m + "_layer_1.png", "textures/entity/equipment/humanoid/" + m + ".png"});
         conv.add(new String[]{"textures/models/armor/" + m + "_layer_2.png", "textures/entity/equipment/humanoid_leggings/" + m + ".png"});
         if (m.equals("leather")) {
            tex.add("entity/equipment/humanoid/leather_overlay.png");
            tex.add("entity/equipment/humanoid_leggings/leather_overlay.png");
            conv.add(new String[]{"textures/models/armor/leather_layer_1_overlay.png", "textures/entity/equipment/humanoid/leather_overlay.png"});
            conv.add(new String[]{"textures/models/armor/leather_layer_2_overlay.png", "textures/entity/equipment/humanoid_leggings/leather_overlay.png"});
         }
      }

      return new PackImporter.Spec(List.of(), List.of(), tex, List.of(), conv, null);
   }

   private static void put(String categoryId, PackImporter.Spec spec) {
      for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
         if (c.id.equals(categoryId)) {
            SPECS.put(c, spec);
         }
      }
   }

   public static List<PackImporter.Found> analyze(Path zipPath) throws IOException {
      List<PackImporter.Found> out = new ArrayList<>();

      try (ZipFile zip = open(zipPath)) {
         Map<String, String> entries = entries(zip);
         Map<String, Boolean> vanillaCache = new HashMap<>();

         for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
            PackImporter.Spec spec = SPECS.get(c);
            if (spec != null) {
               Map<String, String> files = categoryFiles(zip, entries, spec);
               files.keySet().removeIf(p -> p.endsWith(".png") && vanillaCache.computeIfAbsent(p, k -> sameAsVanilla(zip, k, files.get(k))));
               files.keySet().removeIf(p -> p.endsWith(".png.mcmeta") && !files.containsKey(p.substring(0, p.length() - ".mcmeta".length())));
               AppleSplit.trimFound(c, files, p -> {
                  try {
                     return read(zip, files.get(p));
                  } catch (IOException var4x) {
                     return null;
                  }
               });
               int images = (int)files.keySet().stream().filter(p -> p.endsWith(".png")).count();
               if (images > 0) {
                  out.add(new PackImporter.Found(c, files, images));
               }
            }
         }
      }

      return out;
   }

   public static List<PackImporter.Found> withoutKnown(Path zipPath, String displayName, List<PackImporter.Found> found) throws IOException {
      List<PackImporter.Found> out = new ArrayList<>();
      Map<String, Object> theirs = new HashMap<>();

      try (ZipFile zip = open(zipPath)) {
         for (PackImporter.Found f : found) {
            boolean known = list().stream().anyMatch(i -> i.category().equals(f.category().id) && i.name().equals(displayName));
            if (!known) {
               for (StyleCatalog.Style s : StyleCatalog.of(f.category())) {
                  Optional<Path> style = PreviewTextures.packRootOf(s.packName());
                  if (style.isPresent() && sameImages(zip, f, style.get(), theirs)) {
                     known = true;
                     break;
                  }
               }
            }

            if (!known) {
               out.add(f);
            }
         }
      }

      return out;
   }

   private static boolean sameImages(ZipFile zip, PackImporter.Found f, Path style, Map<String, Object> cache) throws IOException {
      for (Entry<String, String> e : f.files().entrySet()) {
         if (e.getKey().endsWith(".png")) {
            Path p = style.resolve(AppleSplit.target(f.category(), e.getKey(), f.files().keySet()));
            if (!Files.isRegularFile(p)) {
               return false;
            }

            byte[] mine = Vault.readAllBytes(p);
            byte[] theirs = (byte[])cache.computeIfAbsent(e.getValue(), k -> {
               try {
                  return readBytes(zip, k);
               } catch (IOException var3) {
                  return new byte[0];
               }
            });
            if (!Arrays.equals(mine, theirs)) {
               if (!sameSize(mine, theirs)) {
                  return false;
               }

               if (!(cache.computeIfAbsent("#img:" + e.getValue(), k -> decode(theirs)) instanceof BufferedImage other) || !samePixels(decode(mine), other)) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean sameSize(byte[] a, byte[] b) {
      if (a.length >= 24 && b.length >= 24) {
         for (int i = 16; i < 24; i++) {
            if (a[i] != b[i]) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static Object decode(byte[] png) {
      try {
         BufferedImage img = ImageIO.read(new ByteArrayInputStream(png));
         return img == null ? Boolean.FALSE : img;
      } catch (OutOfMemoryError | Exception var2) {
         return Boolean.FALSE;
      }
   }

   static boolean samePixels(Object a, BufferedImage y) {
      if (a instanceof BufferedImage x) {
         try {
            if (x.getWidth() == y.getWidth() && x.getHeight() == y.getHeight()) {
               int w = x.getWidth();
               int[] r1 = new int[w];
               int[] r2 = new int[w];

               for (int row = 0; row < x.getHeight(); row++) {
                  x.getRGB(0, row, w, 1, r1, 0, w);
                  y.getRGB(0, row, w, 1, r2, 0, w);

                  for (int i = 0; i < w; i++) {
                     int c1 = r1[i] >>> 24 == 0 ? 0 : r1[i];
                     int c2 = r2[i] >>> 24 == 0 ? 0 : r2[i];
                     if (c1 != c2) {
                        return false;
                     }
                  }
               }

               return true;
            } else {
               return false;
            }
         } catch (OutOfMemoryError | Exception var10) {
            return false;
         }
      } else {
         return false;
      }
   }

   private static ZipFile open(Path zipPath) throws IOException {
      try {
         return new ZipFile(zipPath.toFile());
      } catch (ZipException var2) {
         return new ZipFile(zipPath.toFile(), Charset.forName("IBM437"));
      }
   }

   private static Map<String, String> entries(ZipFile zip) throws IOException {
      Map<String, String> real = new LinkedHashMap<>();
      zip.stream().forEach(z -> {
         String nx = z.getName().replace('\\', '/');
         if (!nx.endsWith("/")) {
            real.put(nx, z.getName());
         }
      });
      List<String> all = new ArrayList<>(real.keySet());
      String meta = all.stream()
         .filter(nx -> nx.equals("pack.mcmeta") || nx.endsWith("/pack.mcmeta"))
         .min(Comparator.comparingInt(String::length))
         .orElse(null);
      String root = null;
      if (meta != null) {
         root = meta.substring(0, meta.length() - "pack.mcmeta".length());
      } else {
         root = all.stream()
            .filter(nx -> nx.contains("assets/minecraft/"))
            .map(nx -> nx.substring(0, nx.indexOf("assets/minecraft/")))
            .min(Comparator.comparingInt(String::length))
            .orElse(null);
      }

      Map<String, String> map = new LinkedHashMap<>();
      if (root == null) {
         return map;
      } else {
         for (String n : all) {
            if (n.startsWith(root) && n.startsWith("assets/", root.length())) {
               map.put(n.substring(root.length()), real.get(n));
            }
         }

         if (meta != null) {
            for (String dir : overlayDirs(read(zip, real.get(meta)), currentFormat())) {
               String op = root + dir + "/";

               for (String nx : all) {
                  if (nx.startsWith(op) && nx.startsWith("assets/", op.length())) {
                     map.put(nx.substring(op.length()), real.get(nx));
                  }
               }
            }
         }

         return map;
      }
   }

   private static List<String> overlayDirs(String json, int format) {
      List<String> dirs = new ArrayList<>();

      try {
         JsonObject obj = JsonParser.parseString(json.replace("\ufeff", "").replaceAll(",(\\s*[}\\]])", "$1")).getAsJsonObject();
         if (!obj.has("overlays")) {
            return dirs;
         }

         for (JsonElement el : obj.getAsJsonObject("overlays").getAsJsonArray("entries")) {
            JsonObject o = el.getAsJsonObject();
            Double min = null;
            Double max = null;
            JsonElement f = o.get("formats");
            if (f != null) {
               if (f.isJsonArray()) {
                  JsonArray a = f.getAsJsonArray();
                  min = a.get(0).getAsDouble();
                  max = a.get(a.size() - 1).getAsDouble();
               } else if (f.isJsonPrimitive()) {
                  min = max = f.getAsDouble();
               } else {
                  min = f.getAsJsonObject().get("min_inclusive").getAsDouble();
                  max = f.getAsJsonObject().get("max_inclusive").getAsDouble();
               }
            }

            if (o.has("min_format")) {
               min = firstNumber(o.get("min_format"));
            }

            if (o.has("max_format")) {
               max = firstNumber(o.get("max_format"));
            }

            if (min != null && max != null && format >= min && format <= max && o.has("directory")) {
               dirs.add(o.get("directory").getAsString());
            }
         }
      } catch (Exception var11) {
      }

      return dirs;
   }

   private static double firstNumber(JsonElement e) {
      return e.isJsonArray() ? e.getAsJsonArray().get(0).getAsDouble() : e.getAsDouble();
   }

   private static int currentFormat() {
      if (format < 0) {
         try {
            Matcher m = Pattern.compile("\"pack_format\"\\s*:\\s*(\\d+)").matcher(new String(builtinMcmeta(), StandardCharsets.UTF_8));
            format = m.find() ? Integer.parseInt(m.group(1)) : 75;
         } catch (IOException var1) {
            format = 75;
         }
      }

      return format;
   }

   private static Map<String, String> categoryFiles(ZipFile zip, Map<String, String> entries, PackImporter.Spec spec) throws IOException {
      Map<String, String> result = new LinkedHashMap<>();
      Deque<String> queue = new ArrayDeque<>();
      String mc = "assets/minecraft/";

      for (String id : spec.items()) {
         addIfPresent(entries, result, queue, mc + "items/" + id + ".json");
         addIfPresent(entries, result, queue, mc + "models/item/" + id + ".json");
         String tex = mc + "textures/item/" + id + ".png";
         if (entries.containsKey(tex)) {
            addIfPresent(entries, result, queue, tex);
         } else {
            String old = entries.get(mc + "textures/items/" + OLD_ITEMS.getOrDefault(id, id) + ".png");
            if (old != null) {
               add(entries, result, queue, tex, old);
            }
         }
      }

      for (String idx : spec.blocks()) {
         addIfPresent(entries, result, queue, mc + "blockstates/" + idx + ".json");
         addIfPresent(entries, result, queue, mc + "models/block/" + idx + ".json");
         String tex = mc + "textures/block/" + idx + ".png";
         if (entries.containsKey(tex)) {
            addIfPresent(entries, result, queue, tex);
         } else {
            String old = entries.get(mc + "textures/blocks/" + OLD_BLOCKS.getOrDefault(idx, idx) + ".png");
            if (old != null) {
               add(entries, result, queue, tex, old);
            }
         }
      }

      for (String t : spec.textures()) {
         addIfPresent(entries, result, queue, mc + "textures/" + t);
      }

      for (String d : spec.dirs()) {
         for (String k : entries.keySet()) {
            if ((spec.dirExclude() == null || !k.contains(spec.dirExclude())) && k.startsWith(d)) {
               add(entries, result, queue, k, entries.get(k));
            }
         }
      }

      for (String[] c : spec.convert()) {
         String target = mc + c[1];
         String src = entries.get(mc + c[0]);
         if (src != null && !result.containsKey(target)) {
            add(entries, result, queue, target, src);
            String meta = entries.get(mc + c[0] + ".mcmeta");
            if (meta != null) {
               result.put(target + ".mcmeta", meta);
            }
         }
      }

      while (!queue.isEmpty()) {
         String json = read(zip, result.get(queue.poll()));
         if (json != null) {
            json = json.replaceAll("\"particle\"\\s*:\\s*\"[^\"]*\"", "");
            Matcher m = REF.matcher(json);

            while (m.find()) {
               String ns = m.group(1) != null ? m.group(1) : "minecraft";
               String ref = m.group(2);
               if (ref.matches(".*\\.(png|json|properties)$")) {
                  addIfPresent(entries, result, queue, "assets/" + ns + "/" + ref);
                  if (ref.endsWith(".png")) {
                     addIfPresent(entries, result, queue, "assets/" + ns + "/textures/" + ref);
                  }
               } else if (ref.contains("/") && !GENERIC.contains(ref)) {
                  addIfPresent(entries, result, queue, "assets/" + ns + "/models/" + ref + ".json");
                  addIfPresent(entries, result, queue, "assets/" + ns + "/textures/" + ref + ".png");
               }
            }
         }
      }

      String keep = spec.blocks().contains("lever") ? "lever" : (spec.blocks().contains("tnt") ? "tnt" : null);
      if (keep != null) {
         result.keySet().removeIf(kx -> !kx.contains(keep));
      }

      return result;
   }

   private static void addIfPresent(Map<String, String> entries, Map<String, String> result, Deque<String> queue, String path) {
      String e = entries.get(path);
      if (e != null) {
         add(entries, result, queue, path, e);
      }
   }

   private static void add(Map<String, String> entries, Map<String, String> result, Deque<String> queue, String target, String entry) {
      if (!result.containsKey(target) && VALID.matcher(target).matches()) {
         result.put(target, entry);
         if (target.endsWith(".json")) {
            queue.add(target);
         }

         String meta = entries.get(target + ".mcmeta");
         if (target.endsWith(".png") && meta != null) {
            result.put(target + ".mcmeta", meta);
         }
      }
   }

   private static byte[] readBytes(ZipFile zip, String entry) throws IOException {
      if (entry == null) {
         return null;
      } else {
         ZipEntry z = zip.getEntry(entry);
         if (z == null) {
            return null;
         } else {
            byte[] var4;
            try (InputStream in = zip.getInputStream(z)) {
               var4 = in.readAllBytes();
            }

            return var4;
         }
      }
   }

   private static String read(ZipFile zip, String entry) throws IOException {
      byte[] b = readBytes(zip, entry);
      return b == null ? null : new String(b, StandardCharsets.UTF_8).replace("\ufeff", "");
   }

   private static boolean sameAsVanilla(ZipFile zip, String target, String entry) {
      try {
         String rest = target.substring("assets/".length());
         int slash = rest.indexOf(47);
         Identifier id = Identifier.fromNamespaceAndPath(rest.substring(0, slash), rest.substring(slash + 1));
         IoSupplier<InputStream> vanilla = Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, id);
         if (vanilla == null) {
            return false;
         } else {
            BufferedImage a;
            try (InputStream in = (InputStream)vanilla.get()) {
               a = ImageIO.read(in);
            }

            BufferedImage b = ImageIO.read(new ByteArrayInputStream(readBytes(zip, entry)));
            if (a != null && b != null && a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight()) {
               int[] pa = a.getRGB(0, 0, a.getWidth(), a.getHeight(), null, 0, a.getWidth());
               int[] pb = b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth());

               for (int i = 0; i < pa.length; i++) {
                  if ((pa[i] >>> 24 != 0 || pb[i] >>> 24 != 0) && pa[i] != pb[i]) {
                     return false;
                  }
               }

               return true;
            } else {
               return false;
            }
         }
      } catch (Exception var14) {
         return false;
      }
   }

   public static Path zipsDir() {
      return FabricLoader.getInstance().getGameDir().resolve("resourcepacks");
   }

   public static Path packsDir() {
      return zipsDir().resolve("Astra Imports");
   }

   static Path dirOf(String folder) {
      Path now = packsDir().resolve(folder);
      if (Files.isDirectory(now)) {
         return now;
      } else {
         Path old = zipsDir().resolve(folder);
         return Files.isDirectory(old) ? old : now;
      }
   }

   public static synchronized void migrate() {
      Path old = zipsDir();
      if (Files.isDirectory(old)) {
         int moved = 0;

         try (DirectoryStream<Path> s = Files.newDirectoryStream(old, "astra_*_imp_*")) {
            for (Path p : s) {
               if (Files.isDirectory(p) && Files.isRegularFile(p.resolve("pack.mcmeta"))) {
                  Path to = packsDir().resolve(p.getFileName().toString());
                  if (!Files.exists(to)) {
                     try {
                        Files.createDirectories(packsDir());
                        Files.move(p, to);
                        moved++;
                     } catch (Exception var8) {
                        LOGGER.warn(
                           "Import {} konnte nicht nach \"{}\" umziehen (bleibt am alten Platz): {}",
                           new Object[]{p.getFileName(), "Astra Imports", var8.toString()}
                        );
                     }
                  }
               }
            }
         } catch (Exception var10) {
            LOGGER.warn("Alte Importe konnten nicht gesucht werden: {}", var10.toString());
         }

         if (moved > 0) {
            cache = null;
            LOGGER.info("{} eigene Packs nach resourcepacks/{} verschoben", moved, "Astra Imports");
         }
      }
   }

   public static Component title(String packId) {
      if (packId != null && packId.startsWith("file/astra_")) {
         String folder = packId.substring("file/".length());

         for (PackImporter.Imported i : list()) {
            if (i.folder().equals(folder)) {
               for (StyleCatalog.Category c : StyleCatalog.Category.values()) {
                  if (c.id.equals(i.category())) {
                     return Component.literal(c.label + ": " + i.name());
                  }
               }

               return Component.literal(i.name());
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private static Path indexFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("imported.json");
   }

   public static String slug(String name) {
      String s = name.toLowerCase(Locale.ROOT).replaceAll("\\.zip$", "").replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
      if (s.isEmpty()) {
         s = "pack";
      }

      return s.length() > 40 ? s.substring(0, 40) : s;
   }

   public static String displayName(Path zip) {
      String n = zip.getFileName().toString().replaceAll("(?i)\\.zip$", "").replaceAll("§.", "").replaceAll("[_\\-]+", " ").trim();
      if (n.isEmpty()) {
         n = "Pack";
      }

      return n.length() > 32 ? n.substring(0, 32).trim() : n;
   }

   public static synchronized List<PackImporter.Imported> importPack(Path zipPath, String displayName, List<PackImporter.Found> chosen) throws IOException {
      List<PackImporter.Imported> added = new ArrayList<>();
      List<PackImporter.Imported> index = new ArrayList<>(list());
      String mcmeta = new String(builtinMcmeta(), StandardCharsets.UTF_8)
         .replaceFirst("\"description\"\\s*:\\s*\"[^\"]*\"", Matcher.quoteReplacement("\"description\": " + GSON.toJson("Astra Import: " + displayName)));

      try (ZipFile zip = open(zipPath)) {
         for (PackImporter.Found f : chosen) {
            String folder = uniqueFolder("astra_" + f.category().id + "_imp_" + slug(displayName));
            Path root = packsDir().resolve(folder);
            Files.createDirectories(root);
            Files.writeString(root.resolve("pack.mcmeta"), mcmeta, StandardCharsets.UTF_8);

            for (Entry<String, String> e : f.files().entrySet()) {
               ZipEntry z = zip.getEntry(e.getValue());
               if (z != null) {
                  Path target = root.resolve(e.getKey()).normalize();
                  if (target.startsWith(root)) {
                     Files.createDirectories(target.getParent());

                     try (InputStream in = zip.getInputStream(z)) {
                        Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                     }
                  }
               }
            }

            for (String p : f.files().keySet()) {
               if (p.endsWith(".png.mcmeta")) {
                  cleanFrames(root.resolve(p));
               }
            }

            copyMoved(root);
            AppleSplit.finish(root, f.category());
            PackImporter.Imported imp = new PackImporter.Imported(f.category().id, folder, displayName);
            index.add(imp);
            added.add(imp);
         }
      }

      save(index);
      return added;
   }

   private static void cleanFrames(Path meta) {
      try {
         Path png = meta.resolveSibling(meta.getFileName().toString().replaceFirst("\\.mcmeta$", ""));
         if (!Files.isRegularFile(meta)) {
            return;
         }

         if (!Files.isRegularFile(png)) {
            Files.delete(meta);
            return;
         }

         JsonObject json = JsonParser.parseString(Files.readString(meta, StandardCharsets.UTF_8)).getAsJsonObject();
         if (!json.has("animation") || !json.getAsJsonObject("animation").has("frames")) {
            return;
         }

         JsonObject anim = json.getAsJsonObject("animation");

         byte[] head;
         try (InputStream in = Files.newInputStream(png)) {
            head = in.readNBytes(24);
         }

         if (head.length < 24) {
            return;
         }

         ByteBuffer size = ByteBuffer.wrap(head);
         int w = size.getInt(16);
         int h = size.getInt(20);
         int fw = w;
         int fh = h;
         boolean own = anim.has("width") || anim.has("height");
         if (!own) {
            fw = fh = Math.min(w, h);
         }

         if (anim.has("width")) {
            fw = anim.get("width").getAsInt();
         }

         if (anim.has("height")) {
            fh = anim.get("height").getAsInt();
         }

         if (fw <= 0 || fh <= 0 || w % fw != 0 || h % fh != 0) {
            return;
         }

         int count = w / fw * (h / fh);
         JsonArray all = anim.getAsJsonArray("frames");
         JsonArray good = new JsonArray();

         for (JsonElement e : all) {
            int i = e.isJsonObject() ? e.getAsJsonObject().get("index").getAsInt() : e.getAsInt();
            if (i >= 0 && i < count) {
               good.add(e);
            }
         }

         if (good.size() == all.size()) {
            return;
         }

         if (!good.isEmpty() && count != 1) {
            anim.add("frames", good);
         } else {
            anim.remove("frames");
         }

         Files.writeString(meta, GSON.toJson(json), StandardCharsets.UTF_8);
      } catch (Exception var19) {
      }
   }

   private static void copyMoved(Path root) throws IOException {
      for (String[] m : MOVED) {
         copyIfMissing(root.resolve(m[0]), root.resolve(m[1]));
         if (m.length < 3) {
            copyIfMissing(root.resolve(m[1]), root.resolve(m[0]));
         }
      }

      Path sheet = root.resolve("assets/minecraft/textures/environment/moon_phases.png");
      Path moonDir = root.resolve("assets/minecraft/textures/environment/celestial/moon");
      if (Files.isRegularFile(sheet) && !Files.exists(moonDir)) {
         BufferedImage img;
         try (InputStream in = Files.newInputStream(sheet)) {
            img = ImageIO.read(in);
         }

         if (img != null && img.getWidth() >= 4 && img.getHeight() >= 2) {
            Files.createDirectories(moonDir);
            int w = img.getWidth() / 4;
            int h = img.getHeight() / 2;

            for (int i = 0; i < MOON.length; i++) {
               ImageIO.write(img.getSubimage(i % 4 * w, i / 4 * h, w, h), "png", moonDir.resolve(MOON[i] + ".png").toFile());
            }
         }
      }
   }

   public static synchronized void repairImports() {
      if (!repaired) {
         repaired = true;

         for (PackImporter.Imported imp : list()) {
            Path root = dirOf(imp.folder());
            if (Files.isDirectory(root)) {
               try {
                  copyMoved(root);
               } catch (Exception var4) {
                  LOGGER.warn("Import {}: Pfad-Ausgleich ging nicht: {}", imp.folder(), var4.toString());
               }
            }
         }
      }
   }

   public static void repairButtonBorders() {
      Path dir = packsDir();
      if (Files.isDirectory(dir)) {
         try (DirectoryStream<Path> packs = Files.newDirectoryStream(dir, "astra_gui_imp_*")) {
            for (Path root : packs) {
               Path widget = root.resolve("assets/minecraft/textures/gui/sprites/widget");
               if (Files.isDirectory(widget)) {
                  try (DirectoryStream<Path> metas = Files.newDirectoryStream(widget, "*.png.mcmeta")) {
                     for (Path meta : metas) {
                        String text = Files.readString(meta);
                        String fixed = ButtonMaker.fixBorder(text);
                        if (!fixed.equals(text)) {
                           Files.writeString(meta, fixed);
                           LOGGER.info("Knopf-Style {}: Rand in {} repariert", root.getFileName(), meta.getFileName());
                        }
                     }
                  }
               }
            }
         } catch (RuntimeException | IOException var14) {
            LOGGER.warn("Knopf-Styles reparieren ging nicht: {}", var14.toString());
         }
      }
   }

   private static void copyIfMissing(Path from, Path to) throws IOException {
      if (Files.isRegularFile(from) && !Files.exists(to)) {
         Files.createDirectories(to.getParent());
         Files.copy(from, to);
         if (to.getFileName().toString().equals("effect_background.png")) {
            Files.writeString(
               to.resolveSibling("effect_background.png.mcmeta"), "{\"gui\":{\"scaling\":{\"type\":\"nine_slice\",\"width\":32,\"height\":32,\"border\":4}}}"
            );
         }
      }
   }

   public static synchronized PackImporter.Imported importFiles(StyleCatalog.Category category, String displayName, Map<String, byte[]> files) throws IOException {
      List<PackImporter.Imported> index = new ArrayList<>(list());
      String mcmeta = new String(builtinMcmeta(), StandardCharsets.UTF_8)
         .replaceFirst("\"description\"\\s*:\\s*\"[^\"]*\"", Matcher.quoteReplacement("\"description\": " + GSON.toJson("Astra Import: " + displayName)));
      String folder = uniqueFolder("astra_" + category.id + "_imp_" + slug(displayName));
      Path root = packsDir().resolve(folder);
      Files.createDirectories(root);
      Files.writeString(root.resolve("pack.mcmeta"), mcmeta, StandardCharsets.UTF_8);

      for (Entry<String, byte[]> e : files.entrySet()) {
         if (VALID.matcher(e.getKey()).matches()) {
            Path target = root.resolve(e.getKey()).normalize();
            if (target.startsWith(root)) {
               Files.createDirectories(target.getParent());
               Files.write(target, e.getValue());
            }
         }
      }

      copyMoved(root);
      AppleSplit.finish(root, category);
      PackImporter.Imported imp = new PackImporter.Imported(category.id, folder, displayName);
      index.add(imp);
      save(index);
      return imp;
   }

   public static String packNameOf(PackImporter.Imported imp) {
      return imp.folder().substring("astra_".length());
   }

   private static String uniqueFolder(String base) {
      String name = base;

      for (int i = 2; Files.exists(packsDir().resolve(name)) || Files.exists(zipsDir().resolve(name)) || isKnownFolder(name); i++) {
         name = base + "_" + i;
      }

      return name;
   }

   private static boolean isKnownFolder(String folder) {
      return list().stream().anyMatch(i -> i.folder().equals(folder));
   }

   private static byte[] builtinMcmeta() throws IOException {
      ModContainer container = (ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow();

      for (StyleCatalog.Style s : StyleCatalog.ALL) {
         Optional<Path> p = container.findPath("resourcepacks/" + s.packName() + "/pack.mcmeta");
         if (p.isPresent()) {
            return Files.readAllBytes(p.get());
         }
      }

      throw new IOException("kein eingebautes pack.mcmeta gefunden");
   }

   public static synchronized List<PackImporter.Imported> list() {
      if (cache != null) {
         return cache;
      } else {
         cache = List.of();
         Path f = indexFile();
         if (!Files.isRegularFile(f)) {
            return cache;
         } else {
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
               List<PackImporter.Imported> all = (List<PackImporter.Imported>)GSON.fromJson(r, (new TypeToken<List<PackImporter.Imported>>() {}).getType());
               if (all != null) {
                  cache = all.stream()
                     .filter(
                        i -> i != null
                           && i.folder() != null
                           && i.category() != null
                           && i.name() != null
                           && i.folder().startsWith("astra_")
                           && Files.isDirectory(dirOf(i.folder()))
                     )
                     .toList();
               }
            } catch (Exception var6) {
               LOGGER.warn("Importierte Styles konnten nicht gelesen werden: {}", var6.toString());
            }

            return cache;
         }
      }
   }

   public static List<StyleCatalog.Style> styles(StyleCatalog.Category category) {
      List<StyleCatalog.Style> out = new ArrayList<>();
      String start = "astra_" + category.id + "_";

      for (PackImporter.Imported i : list()) {
         if (category.id.equals(i.category()) && i.folder().startsWith(start)) {
            out.add(new StyleCatalog.Style(category, i.folder().substring(start.length()), i.name(), true));
         }
      }

      return out;
   }

   public static boolean isImported(String packName) {
      String folder = "astra_" + packName;
      return list().stream().anyMatch(i -> i.folder().equals(folder));
   }

   public static Path folderOf(String packName) {
      return dirOf("astra_" + packName);
   }

   public static synchronized void delete(String folder) throws IOException {
      Path root = dirOf(folder).toAbsolutePath().normalize();
      Path dir = root.getParent();
      if (dir != null && (dir.equals(packsDir().toAbsolutePath().normalize()) || dir.equals(zipsDir().toAbsolutePath().normalize()))) {
         if (root.startsWith(dir) && !root.equals(dir) && folder.startsWith("astra_") && isKnownFolder(folder)) {
            if (Files.isDirectory(root)) {
               try (Stream<Path> walk = Files.walk(root)) {
                  for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) {
                     Files.deleteIfExists(p);
                  }
               }
            }

            List<PackImporter.Imported> index = new ArrayList<>(list());
            index.removeIf(i -> i.folder().equals(folder));
            save(index);
         }
      }
   }

   private static void save(List<PackImporter.Imported> index) throws IOException {
      ModConfig.writeSafely(indexFile(), GSON.toJson(index));
      cache = List.copyOf(index);
   }

   static int specCount() {
      return SPECS.size();
   }

   private PackImporter() {
   }

   static {
      put(
         "crystal",
         new PackImporter.Spec(List.of("end_crystal"), List.of(), List.of("entity/end_crystal/end_crystal.png", "entity/end_crystal/end_crystal_beam.png"))
      );
      put(
         "anchor",
         new PackImporter.Spec(
            List.of("respawn_anchor"),
            List.of("respawn_anchor"),
            List.of(
               "block/respawn_anchor_bottom.png",
               "block/respawn_anchor_side0.png",
               "block/respawn_anchor_side1.png",
               "block/respawn_anchor_side2.png",
               "block/respawn_anchor_side3.png",
               "block/respawn_anchor_side4.png",
               "block/respawn_anchor_top.png",
               "block/respawn_anchor_top_off.png"
            )
         )
      );
      put(
         "fire", new PackImporter.Spec(List.of(), List.of(), List.of("block/fire_0.png", "block/fire_1.png", "block/soul_fire_0.png", "block/soul_fire_1.png"))
      );
      put("netheritearmor", armor("netherite"));
      put("diamondarmor", armor("diamond"));
      put("armor", armor("iron", "gold", "chainmail", "leather", "copper", "turtle_scute"));
      put(
         "shield",
         new PackImporter.Spec(
            List.of("shield"),
            List.of(),
            List.of("entity/shield_base.png", "entity/shield_base_nopattern.png"),
            List.of("assets/minecraft/textures/entity/shield/"),
            List.<String[]>of(new String[]{"textures/entity/shield.png", "textures/entity/shield_base_nopattern.png"}),
            null
         )
      );
      put(
         "sky",
         new PackImporter.Spec(
            List.of(),
            List.of(),
            List.of(),
            List.of("assets/minecraft/optifine/sky/", "assets/minecraft/mcpatcher/sky/", "assets/fabricskyboxes/", "assets/celestial/", "assets/skybox/"),
            List.of(),
            null
         )
      );
      put(
         "glint",
         new PackImporter.Spec(
            List.of(),
            List.of(),
            List.of("misc/enchanted_glint_armor.png"),
            List.of(),
            List.of(
               new String[]{"textures/misc/enchanted_glint_entity.png", "textures/misc/enchanted_glint_armor.png"},
               new String[]{"textures/misc/enchanted_item_glint.png", "textures/misc/enchanted_glint_armor.png"}
            ),
            null
         )
      );
      put(
         "inventory",
         new PackImporter.Spec(
            List.of(),
            List.of(),
            List.of(),
            List.of("assets/minecraft/textures/gui/container/", "assets/minecraft/textures/gui/sprites/container/"),
            List.of(),
            null
         )
      );
      put("obsidian", new PackImporter.Spec(List.of(), List.of("obsidian"), List.of()));
      put("glowstone", new PackImporter.Spec(List.of("glowstone"), List.of("glowstone"), List.of()));
      put("cobweb", new PackImporter.Spec(List.of("cobweb"), List.of("cobweb"), List.of()));
      put("pearl", new PackImporter.Spec(List.of("ender_pearl"), List.of(), List.of()));
      put("xpbottle", new PackImporter.Spec(List.of("experience_bottle"), List.of(), List.of()));
      put("gapple", new PackImporter.Spec(List.of("golden_apple"), List.of(), List.of()));
      put("egapple", new PackImporter.Spec(List.of("enchanted_golden_apple"), List.of(), List.of("item/golden_apple.png")));
      put("totem", new PackImporter.Spec(List.of("totem_of_undying"), List.of(), List.of()));
      put("mace", new PackImporter.Spec(List.of("mace"), List.of(), List.of()));
      put("windcharge", new PackImporter.Spec(List.of("wind_charge"), List.of(), List.of("entity/projectiles/wind_charge.png")));
      put("firework", new PackImporter.Spec(List.of("firework_rocket"), List.of(), List.of()));

      for (String t : List.of("sword", "pickaxe", "axe", "shovel")) {
         put("netherite" + t, new PackImporter.Spec(List.of("netherite_" + t), List.of(), List.of()));
         put("diamond" + t, new PackImporter.Spec(List.of("diamond_" + t), List.of(), List.of()));
      }

      put(
         "grass",
         new PackImporter.Spec(
            List.of("grass_block"),
            List.of("grass_block"),
            List.of(
               "block/grass_block_top.png", "block/grass_block_side.png", "block/grass_block_side_overlay.png", "block/grass_block_snow.png", "block/snow.png"
            ),
            List.of(),
            List.of(
               new String[]{"textures/blocks/grass_top.png", "textures/block/grass_block_top.png"},
               new String[]{"textures/blocks/grass_side.png", "textures/block/grass_block_side.png"},
               new String[]{"textures/blocks/grass_side_overlay.png", "textures/block/grass_block_side_overlay.png"}
            ),
            null
         )
      );
      put("stone", new PackImporter.Spec(List.of("stone"), List.of("stone"), List.of()));
      put("snow", new PackImporter.Spec(List.of(), List.of(), List.of("block/snow.png", "block/powder_snow.png")));
      List<String> ores = new ArrayList<>();

      for (String o : List.of("coal", "iron", "copper", "gold", "redstone", "emerald", "lapis", "diamond")) {
         ores.add("block/" + o + "_ore.png");
         ores.add("block/deepslate_" + o + "_ore.png");
      }

      ores.add("block/nether_gold_ore.png");
      ores.add("block/nether_quartz_ore.png");
      put("ore", new PackImporter.Spec(List.of(), List.of(), ores));
      put("particle", new PackImporter.Spec(List.of(), List.of(), List.of(), List.of("assets/minecraft/textures/particle/"), List.of(), null));
      put(
         "arrow",
         new PackImporter.Spec(
            List.of("arrow", "spectral_arrow", "tipped_arrow"),
            List.of(),
            List.of(
               "item/tipped_arrow_base.png",
               "item/tipped_arrow_head.png",
               "entity/projectiles/arrow.png",
               "entity/projectiles/spectral_arrow.png",
               "entity/projectiles/tipped_arrow.png"
            )
         )
      );
      put(
         "liquid",
         new PackImporter.Spec(
            List.of(),
            List.of(),
            List.of("block/water_still.png", "block/water_flow.png", "block/water_overlay.png", "block/lava_still.png", "block/lava_flow.png")
         )
      );
      put("potion", new PackImporter.Spec(List.of("potion", "splash_potion", "lingering_potion"), List.of(), List.of("item/potion_overlay.png")));
      put("tnt", new PackImporter.Spec(List.of("tnt"), List.of("tnt"), List.of("block/tnt_top.png", "block/tnt_side.png", "block/tnt_bottom.png")));
      put("lever", new PackImporter.Spec(List.of("lever"), List.of("lever"), List.of("block/lever.png")));
      put("deepslate", new PackImporter.Spec(List.of("deepslate"), List.of("deepslate"), List.of("block/deepslate_top.png")));
      put("hearts", new PackImporter.Spec(List.of(), List.of(), List.of(), List.of("assets/minecraft/textures/gui/sprites/hud/heart/"), List.of(), null));
      put(
         "hotbar",
         new PackImporter.Spec(
            List.of(),
            List.of(),
            List.of(
               "gui/sprites/hud/hotbar.png",
               "gui/sprites/hud/hotbar_selection.png",
               "gui/sprites/hud/hotbar_offhand_left.png",
               "gui/sprites/hud/hotbar_offhand_right.png"
            )
         )
      );
      put("crosshair", new PackImporter.Spec(List.of(), List.of(), List.of("gui/sprites/hud/crosshair.png")));
      put(
         "gui",
         new PackImporter.Spec(
            List.of(),
            List.of(),
            List.of(
               "gui/menu_background.png",
               "gui/inworld_menu_background.png",
               "gui/menu_list_background.png",
               "gui/inworld_menu_list_background.png",
               "gui/header_separator.png",
               "gui/footer_separator.png",
               "gui/inworld_header_separator.png",
               "gui/inworld_footer_separator.png"
            ),
            List.of("assets/minecraft/textures/gui/sprites/widget/"),
            List.of(),
            null
         )
      );
      put("bow", new PackImporter.Spec(List.of("bow", "bow_pulling_0", "bow_pulling_1", "bow_pulling_2"), List.of(), List.of()));
      put(
         "crossbow",
         new PackImporter.Spec(
            List.of("crossbow", "crossbow_pulling_0", "crossbow_pulling_1", "crossbow_pulling_2", "crossbow_arrow", "crossbow_firework"),
            List.of(),
            List.of("item/crossbow_standby.png")
         )
      );
      put(
         "elytra",
         new PackImporter.Spec(
            List.of("elytra"),
            List.of(),
            List.of("entity/equipment/wings/elytra.png", "item/broken_elytra.png", "item/elytra_broken.png"),
            List.of(),
            List.<String[]>of(new String[]{"textures/entity/elytra.png", "textures/entity/equipment/wings/elytra.png"}),
            null
         )
      );
      put("trident", new PackImporter.Spec(List.of("trident"), List.of(), List.of("entity/trident.png", "entity/trident/trident.png")));
      List<String> stages = new ArrayList<>();

      for (int i = 0; i < 10; i++) {
         stages.add("block/destroy_stage_" + i + ".png");
      }

      put("blockbreak", new PackImporter.Spec(List.of(), List.of(), stages));
      put(
         "hunger",
         new PackImporter.Spec(
            List.of(),
            List.of(),
            List.of(
               "gui/sprites/hud/food_empty.png",
               "gui/sprites/hud/food_half.png",
               "gui/sprites/hud/food_full.png",
               "gui/sprites/hud/food_empty_hunger.png",
               "gui/sprites/hud/food_half_hunger.png",
               "gui/sprites/hud/food_full_hunger.png"
            )
         )
      );
      put(
         "font",
         new PackImporter.Spec(
            List.of(), List.of(), List.of(), List.of("assets/minecraft/textures/font/", "assets/minecraft/font/"), List.of(), "unicode_page_"
         )
      );
      format = -1;
      VALID = Pattern.compile("^assets/[a-z0-9_.-]+/[a-z0-9_./-]+$");
      REF = Pattern.compile("\"(?:([a-z0-9_.-]+):)?([a-z0-9_./-]+)\"");
      SOURCE = consumer -> {
         migrate();
         Minecraft mc = Minecraft.getInstance();
         DirectoryValidator validator = mc != null ? mc.directoryValidator() : new DirectoryValidator(p -> false);
         new FolderRepositorySource(packsDir(), PackType.CLIENT_RESOURCES, PackSource.DEFAULT, validator).loadPacks(consumer);
      };
      MOVED = new String[][]{
         {"assets/minecraft/textures/entity/shield_base_nopattern.png", "assets/minecraft/textures/entity/shield/shield_base_nopattern.png"},
         {"assets/minecraft/textures/entity/shield_base.png", "assets/minecraft/textures/entity/shield/shield_base.png"},
         {"assets/minecraft/textures/entity/trident.png", "assets/minecraft/textures/entity/trident/trident.png"},
         {"assets/minecraft/textures/environment/sun.png", "assets/minecraft/textures/environment/celestial/sun.png"},
         {
               "assets/minecraft/textures/gui/sprites/container/inventory/effect_background_small.png",
               "assets/minecraft/textures/gui/sprites/container/inventory/effect_background.png"
         },
         {"assets/minecraft/textures/item/broken_elytra.png", "assets/minecraft/textures/item/elytra_broken.png", "1"}
      };
      MOON = new String[]{"full_moon", "waning_gibbous", "third_quarter", "waning_crescent", "new_moon", "waxing_crescent", "first_quarter", "waxing_gibbous"};
      if (SPECS.size() != StyleCatalog.Category.values().length) {
         LOGGER.warn("Pack-Import: Regeln fehlen fuer {}", Arrays.stream(StyleCatalog.Category.values()).filter(c -> !SPECS.containsKey(c)).toList());
      }
   }

   public record Found(StyleCatalog.Category category, Map<String, String> files, int images) {
   }

   public record Imported(String category, String folder, String name) {
   }

   private record Spec(List<String> items, List<String> blocks, List<String> textures, List<String> dirs, List<String[]> convert, String dirExclude) {
      Spec(List<String> items, List<String> blocks, List<String> textures) {
         this(items, blocks, textures, List.of(), List.of(), null);
      }
   }
}
