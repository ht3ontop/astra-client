package com.astra.shield;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;

/** Small JSON helpers shared by the shield module settings. */
final class ShieldSettingsIo {
   private ShieldSettingsIo() {
   }

   static boolean bool(JsonObject o, String key, boolean def) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonPrimitive() ? e.getAsBoolean() : def;
   }

   static int integer(JsonObject o, String key, int def) {
      JsonElement e = o.get(key);
      try {
         return e != null && e.isJsonPrimitive() ? (int)e.getAsLong() : def;
      } catch (NumberFormatException ex) {
         return def;
      }
   }

   static String str(JsonObject o, String key, String def) {
      JsonElement e = o.get(key);
      return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
   }

   static void write(Path file, String json) {
      try {
         Files.createDirectories(file.getParent());
         com.astra.AtomicIo.writeString(file, json);
      } catch (Exception e) {
         System.err.println("[Astra] Could not write " + file.getFileName() + ": " + e);
      }
   }
}
