package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Server list extras: a search box (name, address or tag) and one coloured tag per server, set with
 * the small tag button on the right of each server. Saved in config/astra/server_tags.json by address.
 */
public final class ServerTags {
   public record Tag(String name, int colour) {
   }

   public static final int[] COLOURS = {0xFF5C5C, 0xFF9F43, 0xFFD25C, 0x36E08A, 0x2DD4D4, 0x3D9BFF, 0x9D7BFF, 0xFF8FC7};
   private static final Map<String, Tag> TAGS = new ConcurrentHashMap<>();
   private static boolean loaded;
   /** What is typed in the search box of the open server list ("" = show all). */
   public static String query = "";

   private ServerTags() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("server_tags.json");
   }

   private static String key(ServerData d) {
      return d == null || d.ip == null ? "" : d.ip.trim().toLowerCase(Locale.ROOT);
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : o.entrySet()) {
               JsonObject t = e.getValue().getAsJsonObject();
               TAGS.put(e.getKey(), new Tag(t.has("name") ? t.get("name").getAsString() : "", t.has("colour") ? t.get("colour").getAsInt() : COLOURS[0]));
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read server_tags.json: {}", e.toString());
      }
   }

   private static synchronized void save() {
      try {
         JsonObject o = new JsonObject();
         TAGS.forEach((k, t) -> {
            JsonObject j = new JsonObject();
            j.addProperty("name", t.name());
            j.addProperty("colour", t.colour());
            o.add(k, j);
         });
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save server_tags.json: {}", e.toString());
      }
   }

   /** The tag of this server, or null. */
   public static Tag of(ServerData d) {
      load();
      return TAGS.get(key(d));
   }

   /** Sets (or with null removes) the tag of a server. */
   public static void set(ServerData d, Tag t) {
      load();
      String k = key(d);
      if (k.isEmpty()) {
         return;
      }

      if (t == null) {
         TAGS.remove(k);
      } else {
         TAGS.put(k, new Tag(t.name().length() > 16 ? t.name().substring(0, 16) : t.name(), t.colour()));
      }

      save();
   }

   /** Does the server match the search (name, address or tag name; empty search = everything)? */
   public static boolean matches(ServerData d) {
      String q = query.trim().toLowerCase(Locale.ROOT);
      if (q.isEmpty() || d == null) {
         return true;
      }

      Tag t = of(d);
      return d.name != null && d.name.toLowerCase(Locale.ROOT).contains(q)
         || d.ip != null && d.ip.toLowerCase(Locale.ROOT).contains(q)
         || t != null && t.name().toLowerCase(Locale.ROOT).contains(q);
   }
}
