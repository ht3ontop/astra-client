package com.astra;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

/** Modules marked with the heart: shown in the Favorites tab. Saved in config/astra_favorites.txt, one name per line. */
public final class ModuleFavorites {
   private static final Set<String> NAMES = new LinkedHashSet<>();
   private static boolean loaded;

   private ModuleFavorites() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_favorites.txt");
   }

   private static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.exists(file())) {
            for (String l : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
               if (!l.isBlank()) {
                  NAMES.add(l.trim());
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read module favorites: {}", e.toString());
      }
   }

   public static boolean has(String name) {
      load();
      return NAMES.contains(name);
   }

   public static void toggle(String name) {
      load();
      if (!NAMES.remove(name)) {
         NAMES.add(name);
      }

      try {
         Files.createDirectories(file().getParent());
         Files.write(file(), String.join("\n", NAMES).getBytes(StandardCharsets.UTF_8));
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save module favorites: {}", e.toString());
      }
   }
}
