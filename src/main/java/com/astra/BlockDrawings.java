package com.astra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

public final class BlockDrawings {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static Map<String, String> picks;
   private static boolean migrated;

   private BlockDrawings() {
   }

   private static Path root() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("drawings").resolve("blocks");
   }

   static Path dir(String block) {
      return root().resolve(block);
   }

   private static Path picksFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("blocks.json");
   }

   public static boolean isBlock(ItemTextures.Entry e) {
      return e.item().getDescriptionId().startsWith("block.") && ItemTextures.categoryFor(e.id()) == null;
   }

   public static List<String> list(String block) {
      List<String> names = new ArrayList<>();
      Path d = dir(block);
      if (!Files.isDirectory(d)) {
         return names;
      }

      try (Stream<Path> files = Files.list(d)) {
         for (Path f : files.sorted(Comparator.comparing(p -> {
            try {
               return Files.getLastModifiedTime(p).toMillis();
            } catch (IOException e) {
               return 0L;
            }
         })).toList()) {
            String n = f.getFileName().toString();
            String base = n.endsWith(".png") ? n.substring(0, n.length() - 4) : null;
            if (base != null && !base.contains(".")) {
               names.add(base);
            }
         }
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Could not list block drawings", e);
      }

      return names;
   }

   public static NativeImage load(String block, String name) throws IOException {
      Path f = dir(block).resolve(name + ".png");
      return Files.isRegularFile(f) ? NativeImage.read(Files.readAllBytes(f)) : null;
   }

   static Path faceFile(String block, String name, String face) {
      return dir(block).resolve(name + "." + face + ".png");
   }

   public static NativeImage loadFace(String block, String name, String face) throws IOException {
      Path f = faceFile(block, name, face);
      return Files.isRegularFile(f) ? NativeImage.read(Files.readAllBytes(f)) : null;
   }

   public static void save(String block, String name, NativeImage img, int frameTime) throws IOException {
      Files.createDirectories(dir(block));
      img.writeToFile(dir(block).resolve(name + ".png"));
      Drawings.writeFrameTime(dir(block).resolve(name + ".anim"), frameTime);
   }

   public static void saveFace(String block, String name, String face, NativeImage img) throws IOException {
      Files.createDirectories(dir(block));
      img.writeToFile(faceFile(block, name, face));
   }

   public static int frameTime(String block, String name) {
      return Drawings.readFrameTime(dir(block).resolve(name + ".anim"));
   }

   public static void delete(String block, String name) throws IOException {
      Path d = dir(block);
      if (Files.isDirectory(d)) {
         try (Stream<Path> files = Files.list(d)) {
            for (Path f : files.toList()) {
               String n = f.getFileName().toString();
               if (n.equals(name + ".png") || n.equals(name + ".anim") || n.startsWith(name + ".") && n.endsWith(".png")) {
                  Files.delete(f);
               }
            }
         }
      }

      if (name.equals(picked(block))) {
         pick(block, null);
      }
   }

   public static String newName(String block) {
      List<String> taken = list(block);
      int i = taken.size() + 1;

      while (taken.contains("Drawing " + i)) {
         i++;
      }

      return "Drawing " + i;
   }

   private static synchronized Map<String, String> picks() {
      if (picks != null) {
         return picks;
      }

      picks = new LinkedHashMap<>();

      try {
         if (Files.isRegularFile(picksFile())) {
            JsonObject o = (JsonObject)GSON.fromJson(Files.readString(picksFile(), StandardCharsets.UTF_8), JsonObject.class);

            for (String k : o.keySet()) {
               picks.put(k, o.get(k).getAsString());
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read blocks.json", e);
      }

      return picks;
   }

   public static synchronized String picked(String block) {
      String n = picks().get(block);
      return n != null && Files.isRegularFile(dir(block).resolve(n + ".png")) ? n : null;
   }

   public static synchronized void pick(String block, String name) {
      if (name == null) {
         picks().remove(block);
      } else {
         picks().put(block, name);
      }

      try {
         JsonObject o = new JsonObject();
         picks().forEach(o::addProperty);
         Files.createDirectories(picksFile().getParent());
         com.astra.AtomicIo.writeString(picksFile(), GSON.toJson(o), StandardCharsets.UTF_8);
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Couldn't save blocks.json", e);
      }
   }

   public static synchronized Map<String, String> allPicked() {
      Map<String, String> out = new LinkedHashMap<>();

      for (String b : picks().keySet()) {
         String n = picked(b);
         if (n != null) {
            out.put(b, n);
         }
      }

      return out;
   }

   public static synchronized void ensureMigrated() {
      if (!migrated) {
         migrated = true;
         moveFromItems();
      }
   }

   static void moveFromItems() {
      Path items = FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("drawings").resolve("items");
      if (Files.isDirectory(items)) {
         List<String> moved = new ArrayList<>();

         try (Stream<Path> files = Files.list(items)) {
            for (Path f : files.toList()) {
               String n = f.getFileName().toString();
               if (n.endsWith(".png") && !n.substring(0, n.length() - 4).contains(".")) {
                  String id = n.substring(0, n.length() - 4);
                  ItemTextures.Entry e = ItemTextures.anyItem(id);
                  if (e != null && isBlock(e)) {
                     String name = list(id).contains("My drawing") ? newName(id) : "My drawing";
                     Files.createDirectories(dir(id));
                     Files.move(f, dir(id).resolve(name + ".png"));
                     Path anim = items.resolve(id + ".anim");
                     if (Files.exists(anim)) {
                        Files.move(anim, dir(id).resolve(name + ".anim"));
                     }

                     for (ItemTextures.Face face : ItemTextures.faces(e)) {
                        Path ff = items.resolve(id + "." + face.key() + ".png");
                        if (Files.exists(ff)) {
                           Files.move(ff, faceFile(id, name, face.key()));
                        }
                     }

                     pick(id, name);
                     moved.add(id);
                  }
               }
            }
         } catch (IOException e) {
            AstraClient.LOGGER.warn("Couldn't move block drawings to the Blocks tab", e);
         }

         if (!moved.isEmpty()) {
            AstraClient.LOGGER.info("Moved block drawings from Items to Blocks: {}", moved);
         }
      }
   }
}
