package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ItemTextures {
   private static List<ItemTextures.Entry> all;
   private static final Map<String, ItemTextures.Entry> BY_ID = new HashMap<>();
   private static Set<String> drawn;
   private static List<ItemTextures.Entry> everything;
   private static final Map<String, ItemTextures.Entry> EVERY_BY_ID = new HashMap<>();
   private static List<ItemTextures.Entry> blocks;
   private static final Map<String, String> NAMES = new ConcurrentHashMap<>();
   private static final Map<String, List<ItemTextures.Face>> FACES = new ConcurrentHashMap<>();
   private static final String[][] SUFFIXES = new String[][]{
      {"top", "Top"}, {"bottom", "Bottom"}, {"side", "Side"}, {"front", "Front"}, {"back", "Back"}, {"end", "Ends"}
   };

   private ItemTextures() {
   }

   public static synchronized List<ItemTextures.Entry> all() {
      if (all != null) {
         return all;
      }

      List<ItemTextures.Entry> list = new ArrayList<>();
      List<ItemTextures.Entry> every = new ArrayList<>();

      for (Item item : BuiltInRegistries.ITEM) {
         Identifier id = BuiltInRegistries.ITEM.getKey(item);
         if (item != Items.AIR && id.getNamespace().equals("minecraft")) {
            String p = id.getPath();

            for (String tex : List.of(
               "item/" + p, "block/" + p, "item/" + p + "_standby", "block/" + p + "_front", "block/" + p + "_side", "block/" + p + "_top"
            )) {
               if (exists(tex + ".png")) {
                  ItemTextures.Entry e = new ItemTextures.Entry(p, tex + ".png", item);
                  every.add(e);
                  EVERY_BY_ID.put(p, e);
                  if (categoryFor(p) == null && !item.getDescriptionId().startsWith("block.")) {
                     list.add(e);
                     BY_ID.put(p, e);
                  }
                  break;
               }
            }
         }
      }

      everything = List.copyOf(every);
      all = List.copyOf(list);
      return all;
   }

   public static synchronized List<ItemTextures.Entry> blocks() {
      if (blocks == null) {
         blocks = everything().stream().filter(BlockDrawings::isBlock).toList();
      }

      return blocks;
   }

   public static synchronized List<ItemTextures.Entry> everything() {
      all();
      return everything;
   }

   public static ItemTextures.Entry anyItem(String id) {
      everything();
      return EVERY_BY_ID.get(id);
   }

   public static String searchName(ItemTextures.Entry e) {
      return NAMES.computeIfAbsent(e.id(), k -> new ItemStack(e.item()).getHoverName().getString().toLowerCase(Locale.ROOT));
   }

   static void searchNames() {
      for (ItemTextures.Entry e : all()) {
         searchName(e);
      }
   }

   public static ItemTextures.Entry get(String id) {
      all();
      return BY_ID.get(id);
   }

   public static List<ItemTextures.Face> faces(ItemTextures.Entry e) {
      return FACES.computeIfAbsent(e.id(), k -> {
         List<ItemTextures.Face> out = new ArrayList<>();
         if (!e.texture().startsWith("block/")) {
            return List.of(new ItemTextures.Face("main", "Item", e.texture()));
         }

         String main = e.texture();
         String mainLabel = "All sides";

         for (String[] s : SUFFIXES) {
            if (main.equals("block/" + e.id() + "_" + s[0] + ".png")) {
               mainLabel = s[1];
            }
         }

         out.add(new ItemTextures.Face("main", mainLabel, main));

         for (String[] s : SUFFIXES) {
            String t = "block/" + e.id() + "_" + s[0] + ".png";
            if (!t.equals(main) && exists(t)) {
               out.add(new ItemTextures.Face(s[0], s[1], t));
            }
         }

         if (out.size() > 1 && mainLabel.equals("All sides")) {
            out.set(0, new ItemTextures.Face("main", "Sides", main));
         }

         if (out.size() == 1 && main.equals("block/" + e.id() + ".png") && isCubeAll(e.id())) {
            out.set(0, new ItemTextures.Face("main", "Sides", main));
            out.add(new ItemTextures.Face("top", "Top", null));
            out.add(new ItemTextures.Face("bottom", "Bottom", null));
         }

         return List.copyOf(out);
      });
   }

   static boolean isCubeAll(String id) {
      try {
         byte[] b = Variant.readVanillaAsset("models/block/" + id + ".json");
         return b != null && new String(b, StandardCharsets.UTF_8).contains("\"minecraft:block/cube_all\"");
      } catch (IOException ex) {
         return false;
      }
   }

   public static String newFaceTexture(String id, String key) {
      return "block/ape_" + id + "_" + key + ".png";
   }

   private static boolean isFaceKey(String key) {
      for (String[] s : SUFFIXES) {
         if (s[0].equals(key)) {
            return true;
         }
      }

      return false;
   }

   static Path faceFile(String id, String key) {
      return dir().resolve(id + "." + key + ".png");
   }

   public static NativeImage loadFace(String id, String key) throws IOException {
      Path f = faceFile(id, key);
      return Files.isRegularFile(f) ? NativeImage.read(Files.readAllBytes(f)) : null;
   }

   public static void saveFace(String id, String key, NativeImage img) throws IOException {
      Files.createDirectories(dir());
      img.writeToFile(faceFile(id, key));
      drawn = null;
   }

   private static boolean exists(String texture) {
      return Minecraft.getInstance().getVanillaPackResources().getResource(PackType.CLIENT_RESOURCES, Identifier.withDefaultNamespace("textures/" + texture)) != null;
   }

   public static NativeImage loadVanilla(ItemTextures.Entry e) throws IOException {
      byte[] b = Variant.readVanillaAsset("textures/" + e.texture());
      return b == null ? null : NativeImage.read(b);
   }

   private static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("drawings").resolve("items");
   }

   public static Category categoryFor(String itemId) {
      for (Category c : Category.values()) {
         for (Category.Target t : c.targets) {
            String p = t.path();
            if (p.equals("item/" + itemId + ".png")
               || p.equals("block/" + itemId + ".png")
               || p.startsWith("block/" + itemId + "_side")
               || p.startsWith("block/" + itemId + "_top")) {
               return c;
            }
         }
      }

      return null;
   }

   static void moveToOwnTabs() {
      if (Files.isDirectory(dir())) {
         List<String> moved = new ArrayList<>();

         try (Stream<Path> files = Files.list(dir())) {
            for (Path f : files.toList()) {
               String n = f.getFileName().toString();
               if (n.endsWith(".png") && !n.endsWith(".worn.png")) {
                  String id = n.substring(0, n.length() - 4);
                  Category c = categoryFor(id);
                  if (c != null) {
                     String main = c.targets.get(0).path();
                     if (main.equals("item/" + id + ".png") || main.equals("block/" + id + ".png")) {
                        String name = Drawings.cleanName("From Items");

                        for (int i = 2; Drawings.list(c).contains(name); i++) {
                           name = Drawings.cleanName("From Items " + i);
                        }

                        Path to = Drawings.dir(c);
                        Files.createDirectories(to);
                        Files.move(f, to.resolve(name + ".png"));
                        Path worn = dir().resolve(id + ".worn.png");
                        Path anim = dir().resolve(id + ".anim");
                        if (Files.exists(worn)) {
                           Files.move(worn, to.resolve(name + ".worn.png"));
                        }

                        if (Files.exists(anim)) {
                           Files.move(anim, to.resolve(name + ".anim"));
                        }

                        AstraConfig.select(c, "drawn:" + name);
                        moved.add(id + " -> " + c.displayName);
                     }
                  }
               }
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Could not move item drawings to their tabs", e);
         }

         if (!moved.isEmpty()) {
            drawn = null;
            AstraClient.LOGGER.info("Moved item drawings to their own tabs: {}", moved);
         }
      }
   }

   public static Set<String> drawn() {
      if (drawn != null) {
         return drawn;
      }

      Set<String> ids = new LinkedHashSet<>();
      if (Files.isDirectory(dir())) {
         try (Stream<Path> files = Files.list(dir())) {
            for (Path f : files.sorted().toList()) {
               String n = f.getFileName().toString();
               if (n.endsWith(".png")) {
                  String base = n.substring(0, n.length() - 4);
                  int dot = base.indexOf(46);
                  if (dot < 0 || isFaceKey(base.substring(dot + 1))) {
                     String id = dot < 0 ? base : base.substring(0, dot);
                     if (categoryFor(id) == null) {
                        ids.add(id);
                     }
                  }
               }
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Could not list item drawings", e);
         }
      }

      drawn = ids;
      return ids;
   }

   public static void invalidate() {
      drawn = null;
   }

   public static boolean isDrawn(String id) {
      return drawn().contains(id);
   }

   static Path file(String id) {
      return dir().resolve(id + ".png");
   }

   public static NativeImage load(String id) throws IOException {
      Path f = file(id);
      return Files.isRegularFile(f) ? NativeImage.read(Files.readAllBytes(f)) : null;
   }

   public static NativeImage loadWorn(String id) throws IOException {
      Path f = dir().resolve(id + ".worn.png");
      return Files.isRegularFile(f) ? NativeImage.read(Files.readAllBytes(f)) : null;
   }

   public static void save(String id, NativeImage img, NativeImage worn) throws IOException {
      Files.createDirectories(dir());
      img.writeToFile(file(id));
      Path wf = dir().resolve(id + ".worn.png");
      if (worn != null) {
         worn.writeToFile(wf);
      } else {
         Files.deleteIfExists(wf);
      }

      drawn = null;
   }

   public static int frameTime(String id) {
      return Drawings.readFrameTime(dir().resolve(id + ".anim"));
   }

   public static void saveFrameTime(String id, int ticks) throws IOException {
      Drawings.writeFrameTime(dir().resolve(id + ".anim"), ticks);
   }

   public static void delete(String id) throws IOException {
      Files.deleteIfExists(file(id));
      Files.deleteIfExists(dir().resolve(id + ".anim"));
      Files.deleteIfExists(dir().resolve(id + ".worn.png"));

      for (String[] s : SUFFIXES) {
         Files.deleteIfExists(faceFile(id, s[0]));
      }

      drawn = null;
   }

   static Variant wornVariant(String itemId, Category.Target worn) {
      return new Variant("item:" + itemId, itemId, "Your drawing") {
         @Override
         public NativeImage loadImage(Category.Target target) throws IOException {
            return WornArmour.wornImage(worn, ItemTextures.loadWorn(itemId), ItemTextures.load(itemId));
         }
      };
   }

   public record Entry(String id, String texture, Item item) {
   }

   public record Face(String key, String label, String texture) {
   }
}
