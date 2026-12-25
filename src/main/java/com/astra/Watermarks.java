package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Settings › General › Watermarks (owners and admins only): switches off Astra's branding drawn over the game and
 * its menus - the logo + "Astra Client" in the corner of inventories, the big logo on the title screen, the faint
 * logo in the menu background and the "Astra version" chip on the pause screen. For everyone else the setting is
 * not shown and the watermarks always stay. Saved in config/astra/watermarks.json.
 */
public final class Watermarks {
   private static boolean off;
   private static boolean loaded;

   private Watermarks() {
   }

   /** Owner or admin of Astra (the roles the backend gives this account). */
   public static boolean allowed() {
      return Vip.owner() || Vip.admin();
   }

   /** Whether Astra's watermarks are drawn: always, unless an owner / admin switched them off. */
   public static boolean shown() {
      load();
      return !off || !allowed();
   }

   /** The switch as set (for the setting row): true = watermarks on. */
   public static boolean enabled() {
      load();
      return !off;
   }

   public static void setEnabled(boolean on) {
      load();
      off = !on;
      save();
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("watermarks.json");
   }

   private static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         Path f = file();
         if (Files.isRegularFile(f)) {
            JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            off = o.has("off") && o.get("off").getAsBoolean();
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read watermarks.json: {}", e.toString());
      }
   }

   private static void save() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("off", off);
         Files.createDirectories(file().getParent());
         AtomicIo.writeString(file(), o.toString());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save watermarks.json: {}", e.toString());
      }
   }

   /** Game test: forget the loaded value (reads the file again). */
   public static void reloadForTest() {
      loaded = false;
      off = false;
   }
}
