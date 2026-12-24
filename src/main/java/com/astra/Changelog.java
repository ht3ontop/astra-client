package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/**
 * What changed in each version (assets/astra/changelog.json, newest first). Shown once after an
 * update on the title screen, and any time from Settings → About.
 */
public final class Changelog {
   /** title: a named update ("❄ Winter Update"), shown above its changes; empty for normal versions. */
   public record Entry(String version, String date, String title, List<String> lines) {
   }

   private static List<Entry> entries;

   private Changelog() {
   }

   public static synchronized List<Entry> all() {
      if (entries == null) {
         entries = new ArrayList<>();
         try (InputStream in = Changelog.class.getResourceAsStream("/assets/astra/changelog.json")) {
            if (in != null) {
               JsonArray a = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonArray();
               for (JsonElement e : a) {
                  JsonObject o = e.getAsJsonObject();
                  List<String> lines = new ArrayList<>();
                  for (JsonElement l : o.getAsJsonArray("changes")) {
                     lines.add(l.getAsString());
                  }

                  entries.add(new Entry(o.get("version").getAsString(), o.has("date") ? o.get("date").getAsString() : "", o.has("title") ? o.get("title").getAsString() : "", lines));
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't read the changelog: {}", e.toString());
         }
      }

      return entries;
   }

   private static Path seenFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("changelog_seen.txt");
   }

   /** True when this version's changes weren't shown yet (not on the very first start). */
   public static boolean unseen() {
      String now = Announcements.installedVersion();
      try {
         if (!Files.isRegularFile(seenFile())) {
            markSeen();
            return false;
         }

         // Only bigger updates have a changelog entry: small ones don't pop anything up.
         return !now.equals(Files.readString(seenFile(), StandardCharsets.UTF_8).trim()) && !all().isEmpty() && all().get(0).version().equals(now);
      } catch (Exception e) {
         return false;
      }
   }

   public static void markSeen() {
      try {
         Files.createDirectories(seenFile().getParent());
         com.astra.AtomicIo.writeString(seenFile(), Announcements.installedVersion(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.info("Couldn't save the changelog state: {}", e.toString());
      }
   }
}
