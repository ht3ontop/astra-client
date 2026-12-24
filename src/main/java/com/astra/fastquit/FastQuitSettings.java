package com.astra.fastquit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/** FastQuit's own options (config/astra/fastquit.json). Defaults as in FastQuit 3.1.3. */
public final class FastQuitSettings {
   /** Render the vanilla "Saving world" screen while the client clears its chunk storage. */
   public static boolean renderSavingScreen = false;
   /** Show a toast when a world finishes saving. */
   public static boolean showToasts = true;
   /** Show how long saving took / takes, on toasts and in the world list. */
   public static ShowSavingTime showSavingTime = ShowSavingTime.TRUE;
   /** Thread priority of a server saving in the background, 0 (= off, don't change) .. 10. */
   public static int backgroundPriority = 2;
   /** Allow joining a new world while another one is still saving. */
   public static boolean allowMultipleServers = true;

   /** Mods FastQuit disables "allow multiple running worlds" for. */
   private static final List<String> MODS_THAT_CONFLICT_WITH_MULTIPLE_SERVERS = Stream.of("quilt_biome", "fastback", "ixeris")
      .map(id -> FabricLoader.getInstance().getModContainer(id))
      .flatMap(Optional::stream)
      .map(ModContainer::getMetadata)
      .map(m -> m.getName())
      .toList();

   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   private FastQuitSettings() {
   }

   public enum ShowSavingTime {
      FALSE("Off"),
      TOAST_ONLY("Toasts only"),
      TRUE("On");

      public final String label;

      ShowSavingTime(String label) {
         this.label = label;
      }

      public ShowSavingTime next() {
         return values()[(ordinal() + 1) % values().length];
      }
   }

   /** Effective value: forced off when a mod that conflicts with two running servers is installed. */
   public static boolean allowMultipleServers() {
      return MODS_THAT_CONFLICT_WITH_MULTIPLE_SERVERS.isEmpty() && allowMultipleServers;
   }

   /** Names of installed mods that force "allow multiple running worlds" off (empty when none). */
   public static List<String> conflictingMods() {
      return MODS_THAT_CONFLICT_WITH_MULTIPLE_SERVERS;
   }

   /** Label for the background priority slider, as in FastQuit. */
   public static String priorityLabel(int value) {
      return switch (value) {
         case 0 -> "Off";
         case 1 -> "1 (Minimum)";
         case 2 -> "2 (Recommended)";
         case 5 -> "5 (Default)";
         case 10 -> "10 (Maximum)";
         default -> Integer.toString(value);
      };
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("fastquit.json");
   }

   public static void load() {
      Path f = file();
      if (!Files.isRegularFile(f)) {
         return;
      }
      try {
         JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
         renderSavingScreen = bool(o, "renderSavingScreen", renderSavingScreen);
         showToasts = bool(o, "showToasts", showToasts);
         allowMultipleServers = bool(o, "allowMultipleServers", allowMultipleServers);
         if (o.has("backgroundPriority")) {
            backgroundPriority = Math.max(0, Math.min(10, o.get("backgroundPriority").getAsInt()));
         }
         if (o.has("showSavingTime")) {
            try {
               showSavingTime = ShowSavingTime.valueOf(o.get("showSavingTime").getAsString());
            } catch (IllegalArgumentException ignored) {
            }
         }
      } catch (Exception e) {
         FastQuit.error("Failed to load " + f, e);
      }
   }

   public static void save() {
      Path f = file();
      try {
         JsonObject o = new JsonObject();
         o.addProperty("renderSavingScreen", renderSavingScreen);
         o.addProperty("showToasts", showToasts);
         o.addProperty("showSavingTime", showSavingTime.name());
         o.addProperty("backgroundPriority", backgroundPriority);
         o.addProperty("allowMultipleServers", allowMultipleServers);
         Files.createDirectories(f.getParent());
         com.astra.AtomicIo.writeString(f, GSON.toJson(o), StandardCharsets.UTF_8);
      } catch (Exception e) {
         FastQuit.error("Failed to save " + f, e);
      }
   }

   private static boolean bool(JsonObject o, String key, boolean def) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonPrimitive() ? e.getAsBoolean() : def;
   }
}
