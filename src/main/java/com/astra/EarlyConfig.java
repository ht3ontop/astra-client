package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Settings needed before Astra has loaded (while the window is made); touches no Minecraft class. */
public final class EarlyConfig {
   private EarlyConfig() {
   }

   /** Performance › NVIDIA Threaded Optimization (on unless switched off). */
   public static boolean nvidiaThreaded() {
      try {
         Path f = FabricLoader.getInstance().getConfigDir().resolve("astra_effects.json");
         if (Files.isRegularFile(f)) {
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            return !o.has("perf_nvidia_threaded") || o.get("perf_nvidia_threaded").getAsBoolean();
         }
      } catch (Exception ignored) {
      }

      return true;
   }
}
