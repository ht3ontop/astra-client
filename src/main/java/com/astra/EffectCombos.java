package com.astra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Effect combos: your own named sets of everything in the Effects tab (Trails, Renders, kill effect + sound,
 * mace effect, totem pop particles) with one click to put them all back. Saved in config/astra_effect_combos.json.
 */
public final class EffectCombos {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static final Map<String, JsonObject> COMBOS = new LinkedHashMap<>();
   private static boolean loaded;

   private EffectCombos() {
   }

   /** The settings that belong to the Effects tab. */
   private static boolean mine(String key) {
      return key.startsWith("trails") || key.startsWith("kill_") || key.startsWith("glow_") || key.startsWith("hand_")
         || key.equals("mace_ring") || key.equals("mace_color") || key.equals("mace_boom") || key.equals("mace_style") || key.equals("mace_size")
         || key.equals("vanilla_fx") || key.equals("custom_totem") || key.equals("pop_animation")
         || key.equals("totem_particles") || key.equals("totem_color") || key.equals("totem_color2") || key.equals("totem_amount")
         || key.equals("totem_model") || key.equals("totem_style");
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra_effect_combos.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         Path f = file();
         if (Files.isRegularFile(f)) {
            JsonObject root = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.entrySet()) {
               if (e.getValue().isJsonObject()) {
                  COMBOS.put(e.getKey(), e.getValue().getAsJsonObject());
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read the effect combos: {}", e.toString());
      }
   }

   private static synchronized void write() {
      JsonObject root = new JsonObject();
      COMBOS.forEach(root::add);
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), GSON.toJson(root), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.error("Couldn't save the effect combos", e);
      }
   }

   public static synchronized List<String> names() {
      load();
      return new ArrayList<>(COMBOS.keySet());
   }

   /** Saves what the Effects tab has on now under this name. */
   public static synchronized void save(String name) {
      load();
      JsonObject all = Effects.toJson();
      JsonObject o = new JsonObject();
      for (Map.Entry<String, JsonElement> e : all.entrySet()) {
         if (mine(e.getKey())) {
            o.add(e.getKey(), e.getValue());
         }
      }

      COMBOS.put(name, o);
      write();
   }

   /** Puts a combo on. */
   public static synchronized boolean use(String name) {
      load();
      JsonObject o = COMBOS.get(name);
      if (o == null) {
         return false;
      }

      Effects.apply(o);
      Effects.save();
      return true;
   }

   /** A short line about what the combo has: "Kill: Black Hole · Mace: Thunder · Trails". */
   public static synchronized String summary(String name) {
      load();
      JsonObject o = COMBOS.get(name);
      if (o == null) {
         return "";
      }

      List<String> parts = new ArrayList<>();
      String kill = o.has("kill_effect") ? o.get("kill_effect").getAsString() : "OFF";
      if (!kill.equals("OFF")) {
         try {
            parts.add("Kill: " + Effects.KillEffect.valueOf(kill).label.replaceAll("^[✦❄]\\s*", ""));
         } catch (IllegalArgumentException e) {
            parts.add("Kill");
         }
      }

      if (o.has("mace_ring") && o.get("mace_ring").getAsBoolean()) {
         int st = o.has("mace_style") ? Math.floorMod(o.get("mace_style").getAsInt(), Effects.MACE_STYLES.length) : 0;
         parts.add("Mace: " + Effects.MACE_STYLES[st]);
      }

      if (o.has("trails") && o.get("trails").getAsBoolean()) {
         parts.add("Trails");
      }

      if (o.has("glow_players") && o.get("glow_players").getAsBoolean() || o.has("hand_chams") && o.get("hand_chams").getAsBoolean()) {
         parts.add("Renders");
      }

      if (o.has("kill_sound") && o.get("kill_sound").getAsInt() != 0) {
         parts.add("Sound");
      }

      if (o.has("totem_particles") && o.get("totem_particles").getAsBoolean()) {
         parts.add("Totem");
      }

      return parts.isEmpty() ? "Everything off" : String.join(" · ", parts);
   }

   public static synchronized void delete(String name) {
      load();
      if (COMBOS.remove(name) != null) {
         write();
      }
   }

   /** Game test: forget what was read so the file is read again. */
   public static synchronized void reloadForTest() {
      COMBOS.clear();
      loaded = false;
   }
}
