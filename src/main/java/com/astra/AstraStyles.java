package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Astra's own styles from the Astra server: there is a folder for every kind of style
 * (medc_data/styles/obsidian, crystal, ... lever). Whatever is in them is downloaded here
 * (config/astra/astra_styles/<kind>/) and listed in that kind's styles - files taken away on the
 * server go away here too. A .png is one picture (the texture of that thing), a .zip a resource pack.
 * Runs in the background when the menu opens, then every 10 minutes in a world (never at game start).
 */
public final class AstraStyles {
   private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9 _()+&'-]{0,60}$");
   private static final long MAX = 95L * 1024 * 1024;
   private static volatile boolean busy;
   private static volatile long last;

   /** Which style lists each server folder fills. */
   private static final Map<String, List<Category>> KINDS = new HashMap<>();
   /** Where a single picture of that kind goes (texture paths under assets/minecraft/textures/). */
   private static final Map<String, List<String>> PNG = new HashMap<>();

   static {
      kind("obsidian", List.of(Category.OBSIDIAN), "block/obsidian.png");
      kind("crystal", List.of(Category.END_CRYSTAL), "entity/end_crystal/end_crystal.png");
      kind("anchor", List.of(Category.RESPAWN_ANCHOR));
      kind("glowstone", List.of(Category.GLOWSTONE), "block/glowstone.png");
      kind("blocks", List.of(Category.DEEPSLATE, Category.STONE, Category.SNOW, Category.RAILS, Category.COBBLESTONE, Category.GRASS_BLOCK));
      kind("totem", List.of(Category.TOTEM), "item/totem_of_undying.png");
      kind("pearl", List.of(Category.ENDER_PEARL), "item/ender_pearl.png");
      kind("xp_bottle", List.of(Category.XP_BOTTLE), "item/experience_bottle.png");
      kind("golden_apple", List.of(Category.GOLDEN_APPLE), "item/golden_apple.png");
      kind("netherite_tools", List.of(Category.NETHERITE_SWORD, Category.NETHERITE_PICKAXE, Category.NETHERITE_AXE, Category.NETHERITE_SHOVEL, Category.NETHERITE_SPEAR,
         Category.DIAMOND_SWORD, Category.DIAMOND_PICKAXE, Category.DIAMOND_AXE, Category.DIAMOND_SHOVEL, Category.DIAMOND_SPEAR));
      kind("mace", List.of(Category.MACE), "item/mace.png");
      kind("trident", List.of(Category.TRIDENT), "item/trident.png");
      kind("bow", List.of(Category.BOW), "item/bow.png");
      kind("wind_charge", List.of(Category.WIND_CHARGE), "item/wind_charge.png");
      kind("cobweb", List.of(Category.COBWEB), "block/cobweb.png");
      kind("block_breaking", List.of(Category.BLOCK_BREAKING));
      kind("fire", List.of(Category.FIRE), "block/fire_0.png", "block/fire_1.png");
      kind("armor", List.of(Category.NETHERITE_HELMET, Category.NETHERITE_CHESTPLATE, Category.NETHERITE_LEGGINGS, Category.NETHERITE_BOOTS,
         Category.DIAMOND_HELMET, Category.DIAMOND_CHESTPLATE, Category.DIAMOND_LEGGINGS, Category.DIAMOND_BOOTS));
      kind("elytra", List.of(Category.ELYTRA), "entity/equipment/wings/elytra.png");
      kind("glint", List.of(Category.GLINT), "misc/enchanted_glint_item.png");
      kind("shield", List.of(Category.SHIELD), "entity/shield_base_nopattern.png");
      kind("inventory", List.of(Category.GUI), "gui/container/inventory.png");
      kind("gui_buttons", List.of(Category.BUTTONS));
      kind("hotbar", List.of(Category.HOTBAR), "gui/sprites/hud/hotbar.png");
      kind("hearts", List.of(Category.HEARTS), "gui/sprites/hud/heart/full.png");
      kind("hunger", List.of(Category.HUNGER), "gui/sprites/hud/food_full.png");
      kind("crosshair", List.of(Category.CROSSHAIR), "gui/sprites/hud/crosshair.png");
      kind("font", List.of(Category.FONT));
      kind("sky", List.of(Category.SKY));
      kind("textures", List.of(Category.ORES, Category.WATER_LAVA, Category.ARROWS, Category.POTIONS, Category.PARTICLES, Category.FIREWORK_ROCKET, Category.FISHING_ROD));
      kind("tnt", List.of(Category.TNT, Category.TNT_MINECART));
      kind("lever", List.of(Category.LEVER), "block/lever.png");
      // Whole texture packs: every part found in them becomes a style of its own kind.
      kind("packs", List.of());
      // Sound styles (.zip with assets/minecraft/sounds/...ogg): listed on Looks > Sound Packs, not in the texture lists.
      for (String s : new String[]{"hit", "crit", "explode", "totem", "mace", "eat", "bow", "break"}) {
         kind("snd_" + s, List.of());
      }
   }

   private AstraStyles() {
   }

   private static void kind(String id, List<Category> cats, String... png) {
      KINDS.put(id, cats);
      if (png.length > 0) {
         PNG.put(id, List.of(png));
      }
   }

   public static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("astra_styles");
   }

   /** The styles that are here now, for the style lists (each only in the lists of its kind). */
   public static List<ExternalPack> packs() {
      List<ExternalPack> out = new ArrayList<>();
      for (String k : KINDS.keySet()) {
         if (k.startsWith("snd_")) {
            continue; // sound styles: SoundPacks
         }

         Path d = dir().resolve(k);
         if (Files.isDirectory(d)) {
            for (ExternalPack p : ExternalPack.scan(d)) {
               if (p.path() != null && p.path().getFileName().toString().endsWith(".part")) {
                  continue; // a download not finished (or cut off): never a style
               }

               p.fromFolder = true;
               out.add(p);
            }
         }
      }

      return out;
   }

   /** False for a style of the server folders that belongs to another kind than this list. */
   public static boolean allows(ExternalPack p, Category c) {
      Path path = p.path();
      Path root = dir();
      if (path == null || !path.startsWith(root)) {
         return true;
      }

      Path rel = root.relativize(path);
      if (rel.getNameCount() < 2) {
         return false;
      }

      String kind = rel.getName(0).toString();
      if (kind.equals("packs")) {
         return true;
      }

      List<Category> cats = KINDS.get(kind);
      return cats != null && cats.contains(c);
   }

   /** Checks the server for new or removed styles (at most once a minute unless forced). */
   /** The menu was opened this session: only then are the lists kept fresh in the background. */
   private static volatile boolean used;

   /** The 10-minute refresh in a world: only after the menu was opened (nothing is fetched for players who never look). */
   public static void refreshIfUsed() {
      if (used) {
         refresh(true);
      }
   }

   /** For the game test: a check with the server is running. */
   public static boolean syncing() {
      return busy;
   }

   public static void refresh(boolean force) {
      used = true;
      long now = System.currentTimeMillis();
      if (busy || Backend.URL.isEmpty() || !force && now - last < 60000L) {
         return;
      }

      busy = true;
      last = now;
      Thread t = new Thread(AstraStyles::sync, "Astra styles");
      t.setDaemon(true);
      t.start();
   }

   private static void sync() {
      boolean changed = false;
      long listedAt = System.currentTimeMillis();
      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/astrastyles")).timeout(Duration.ofSeconds(15L)).build();
         HttpResponse<String> r = Stats.HTTP.send(req, HttpResponse.BodyHandlers.ofString());
         if (r.statusCode() != 200) {
            return;
         }

         JsonArray a = JsonParser.parseString(r.body()).getAsJsonArray();
         Map<String, String> sums = readSums();
         Set<String> keep = new HashSet<>();
         for (JsonElement e : a) {
            JsonObject o = e.getAsJsonObject();
            String kind = o.get("kind").getAsString();
            String file = o.get("file").getAsString();
            String sha = o.has("sha1") ? o.get("sha1").getAsString() : "";
            long size = o.has("size") ? o.get("size").getAsLong() : 0L;
            boolean png = file.toLowerCase(java.util.Locale.ROOT).endsWith(".png");
            String name = file.substring(0, file.length() - 4);
            if (!KINDS.containsKey(kind) || !NAME.matcher(name).matches() || size > MAX || png && !PNG.containsKey(kind)) {
               continue;
            }

            String local = kind + "/" + (png ? name : name + ".zip");
            keep.add(local);
            Path target = dir().resolve(kind).resolve(png ? name : name + ".zip");
            if (sha.equals(sums.get(local)) && Files.exists(target)) {
               continue;
            }

            try {
               byte[] bytes = download(kind, file, sha);
               delete(target);
               Files.createDirectories(target.getParent());
               if (png) {
                  writePicturePack(target, name, PNG.get(kind), bytes);
               } else {
                  Path part = target.resolveSibling(target.getFileName() + ".part");
                  Files.write(part, bytes);
                  Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
               }

               sums.put(local, sha);
               changed = true;
               // A first download takes minutes: the lists show what is here already (every few seconds).
               if (System.currentTimeMillis() - listedAt > 8000L) {
                  listedAt = System.currentTimeMillis();
                  writeSums(sums);
                  VariantRegistry.rescanSoon();
               }
            } catch (Exception ex) {
               AstraClient.LOGGER.warn("Couldn't load the Astra style {}/{}: {}", kind, file, ex.toString());
            }
         }

         // Styles taken away on the server go away here too.
         for (String k : KINDS.keySet()) {
            Path d = dir().resolve(k);
            if (!Files.isDirectory(d)) {
               continue;
            }

            try (Stream<Path> files = Files.list(d)) {
               for (Path f : files.toList()) {
                  String local = k + "/" + f.getFileName();
                  if (!keep.contains(local)) {
                     // A style that is in use can be locked (Windows): skip it this time instead of giving up on
                     // the rest, which also lost the checksums and downloaded everything again next time.
                     try {
                        delete(f);
                        sums.remove(local);
                        changed = true;
                     } catch (java.io.IOException ex) {
                        AstraClient.LOGGER.info("Couldn't remove the old Astra style {}: {}", local, ex.toString());
                     }
                  }
               }
            }
         }

         sums.keySet().retainAll(keep);
         writeSums(sums);
      } catch (Exception e) {
         AstraClient.LOGGER.debug("Astra styles: {}", e.toString());
      } finally {
         busy = false;
      }

      if (changed) {
         AstraClient.LOGGER.info("Astra styles updated from the server");
         SoundPacks.rescan();
         SoundPacks.retryMissing();
         try {
            // Scanned here (a background thread) so a picked style that was missing goes on right away.
            PackBuilder.retryMissing(VariantRegistry.reloadNow());
         } catch (RuntimeException e) {
            VariantRegistry.rescanSoon();
         }
      }
   }

   private static byte[] download(String kind, String file, String sha) throws Exception {
      String url = Backend.URL + "/api/astrastyles/" + kind + "/" + URLEncoder.encode(file, StandardCharsets.UTF_8).replace("+", "%20");
      HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(5L)).build();
      HttpResponse<InputStream> r = Stats.HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
      if (r.statusCode() != 200) {
         throw new java.io.IOException("server said " + r.statusCode());
      }

      byte[] bytes;
      try (InputStream in = r.body()) {
         bytes = in.readNBytes((int)MAX + 1);
      }

      if (bytes.length > MAX) {
         throw new java.io.IOException("too big");
      }

      String got = java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(bytes));
      if (!sha.isEmpty() && !got.equals(sha)) {
         throw new java.io.IOException("the file didn't check out");
      }

      return bytes;
   }

   /** A picture becomes a little pack: pack.mcmeta and the picture where Minecraft's own one is. */
   private static void writePicturePack(Path folder, String name, List<String> textures, byte[] png) throws Exception {
      if (png.length < 8 || png[0] != (byte)0x89 || png[1] != 'P' || png[2] != 'N' || png[3] != 'G') {
         throw new java.io.IOException("not a PNG picture");
      }

      Path tmp = folder.resolveSibling(folder.getFileName() + ".part");
      delete(tmp);
      for (String t : textures) {
         Path f = tmp.resolve("assets/minecraft/textures").resolve(t);
         Files.createDirectories(f.getParent());
         Files.write(f, png);
      }

      String meta = "{\n  \"pack\": {\n    \"description\": \"" + name.replace("\"", "") + " (Astra style)\",\n    \"pack_format\": 75,\n    \"min_format\": 75,\n    \"max_format\": 75\n  }\n}\n";
      Files.writeString(tmp.resolve("pack.mcmeta"), meta);
      Files.move(tmp, folder, StandardCopyOption.REPLACE_EXISTING);
   }

   private static void delete(Path p) throws java.io.IOException {
      if (!Files.exists(p)) {
         return;
      }

      if (Files.isDirectory(p)) {
         try (Stream<Path> all = Files.walk(p)) {
            for (Path x : all.sorted(java.util.Comparator.reverseOrder()).toList()) {
               Files.deleteIfExists(x);
            }
         }
      } else {
         Files.deleteIfExists(p);
      }
   }

   private static Path sumsFile() {
      return dir().resolve("sums.json");
   }

   private static Map<String, String> readSums() {
      Map<String, String> m = new HashMap<>();
      try {
         if (Files.isRegularFile(sumsFile())) {
            JsonObject o = JsonParser.parseString(Files.readString(sumsFile())).getAsJsonObject();
            for (var e : o.entrySet()) {
               m.put(e.getKey(), e.getValue().getAsString());
            }
         }
      } catch (Exception ignored) {
      }

      return m;
   }

   private static void writeSums(Map<String, String> m) {
      try {
         JsonObject o = new JsonObject();
         m.forEach(o::addProperty);
         Files.createDirectories(dir());
         AtomicIo.writeString(sumsFile(), o.toString());
      } catch (Exception ignored) {
      }
   }
}
