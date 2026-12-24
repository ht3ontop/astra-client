package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

/** Your own volume for every single sound (1 = normal, 0 = muted, up to 2 = twice as loud). Saved in config/astra/sounds.json. */
public final class SoundVolumes {
   private static final Map<String, Float> VOLUMES = new ConcurrentHashMap<>();
   private static boolean loaded;
   private static List<String> all;

   private SoundVolumes() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("sounds.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            o.entrySet().forEach(e -> VOLUMES.put(e.getKey(), e.getValue().getAsFloat()));
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read sounds.json: {}", e.toString());
      }
   }

   /** Reads sounds.json in the background at start, so the first sound never waits for the disk on the game thread. */
   public static void preload() {
      Thread t = new Thread(SoundVolumes::load, "Astra sound volumes");
      t.setDaemon(true);
      t.start();
   }

   public static float get(String id) {
      load();
      return VOLUMES.getOrDefault(id, 1.0F);
   }

   public static float factor(Identifier id) {
      if (id == null) {
         return 1.0F;
      }

      load();
      return VOLUMES.isEmpty() ? 1.0F : VOLUMES.getOrDefault(id.toString(), 1.0F);
   }

   public static void set(String id, float v) {
      load();
      float clamped = Math.max(0.0F, Math.min(2.0F, Math.round(v * 20.0F) / 20.0F));
      if (Math.abs(clamped - 1.0F) < 0.001F) {
         VOLUMES.remove(id);
      } else {
         VOLUMES.put(id, clamped);
      }
   }

   public static void resetAll() {
      load();
      VOLUMES.clear();
      save();
   }

   public static int changedCount() {
      load();
      return VOLUMES.size();
   }

   public static synchronized void save() {
      try {
         JsonObject o = new JsonObject();
         VOLUMES.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> o.addProperty(e.getKey(), e.getValue()));
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save sounds.json: {}", e.toString());
      }
   }

   /** Every sound the game knows, sorted by name. */
   public static synchronized List<String> all() {
      if (all == null) {
         List<String> ids = new ArrayList<>();
         for (Identifier id : BuiltInRegistries.SOUND_EVENT.keySet()) {
            ids.add(id.toString());
         }

         ids.sort(String::compareTo);
         all = List.copyOf(ids);
      }

      return all;
   }
}
