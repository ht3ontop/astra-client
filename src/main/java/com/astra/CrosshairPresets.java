package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

public final class CrosshairPresets {
   private static List<CrosshairPresets.Preset> cached;
   private static volatile boolean refreshing;

   private CrosshairPresets() {
   }

   private static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("presets").resolve("crosshair");
   }

   public static synchronized List<CrosshairPresets.Preset> list() {
      if (cached != null) {
         return cached;
      }

      List<CrosshairPresets.Preset> out = new ArrayList<>();

      try {
         Path index = dir().resolve("index.json");
         if (Files.isRegularFile(index)) {
            for (JsonElement e : JsonParser.parseString(Files.readString(index, StandardCharsets.UTF_8)).getAsJsonArray()) {
               JsonObject o = e.getAsJsonObject();
               CrosshairPresets.Preset p = new CrosshairPresets.Preset(o.get("id").getAsInt(), o.get("name").getAsString(), o.get("updated").getAsLong());
               if (Files.isRegularFile(image(p.id))) {
                  out.add(p);
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read crosshair presets: {}", e.toString());
      }

      cached = out;
      return out;
   }

   static Path image(int id) {
      return dir().resolve(id + ".png");
   }

   private static volatile long refreshedAt;

   /**
    * The preset list from the server, at most every 10 minutes: called when the Astra menu opens (not at game
    * start; a preset you picked is drawn from its saved copy, so nothing needs the server before that).
    */
   public static void refreshIfStale() {
      long now = System.currentTimeMillis();
      if (now - refreshedAt > 600_000L) {
         refreshedAt = now;
         refresh();
      }
   }

   public static void refresh() {
      if (!com.astra.Backend.URL.isEmpty() && !refreshing) {
         refreshing = true;
         Thread t = new Thread(
            () -> {
               try {
                  HttpRequest req = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/crosshairs")))
                     .timeout(Duration.ofSeconds(10L))
                     .build();
                  HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
                  if (r.statusCode() == 200) {
                     JsonArray arr = JsonParser.parseString(r.body()).getAsJsonArray();
                     Files.createDirectories(dir());
                     Set<Integer> keep = new HashSet<>();
                     List<CrosshairPresets.Preset> old = list();
                     boolean changed = old.size() != arr.size();

                     for (JsonElement e : arr) {
                        JsonObject o = e.getAsJsonObject();
                        CrosshairPresets.Preset p = new CrosshairPresets.Preset(
                           o.get("id").getAsInt(), o.get("name").getAsString(), o.get("updated").getAsLong()
                        );
                        keep.add(p.id);
                        if (!old.contains(p) || !Files.isRegularFile(image(p.id))) {
                           HttpRequest img = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/crosshairs/img/") + p.id))
                              .timeout(Duration.ofSeconds(10L))
                              .build();
                           byte[] png = Stats.HTTP.send(img, BodyHandlers.ofByteArray()).body();

                           label177:
                           try (NativeImage check = NativeImage.read(png)) {
                              if (check.getWidth() <= 64 && check.getHeight() <= 64) {
                                 break label177;
                              }
                              continue;
                           }

                           com.astra.AtomicIo.write(image(p.id), png);
                           changed = true;
                        }
                     }

                     try (Stream<Path> files = Files.list(dir())) {
                        for (Path f : files.toList()) {
                           String n = f.getFileName().toString();
                           if (n.endsWith(".png") && !keep.contains(Integer.parseInt(n.substring(0, n.length() - 4)))) {
                              Files.delete(f);
                              changed = true;
                           }
                        }
                     }

                     com.astra.AtomicIo.writeString(dir().resolve("index.json"), arr.toString(), StandardCharsets.UTF_8);
                     if (changed) {
                        synchronized (CrosshairPresets.class) {
                           cached = null;
                        }

                        VariantRegistry.invalidate();
                        AstraClient.LOGGER.info("Crosshair presets updated ({})", arr.size());
                     }

                     return;
                  }
               } catch (Exception e) {
                  AstraClient.LOGGER.debug("Crosshair presets: {}", e.toString());
                  return;
               } finally {
                  refreshing = false;
               }
            },
            "Astra crosshair presets"
         );
         t.setDaemon(true);
         t.start();
      }
   }

   public record Preset(int id, String name, long updated) {
   }

   public static final class PresetVariant extends Variant {
      private final int presetId;

      public PresetVariant(CrosshairPresets.Preset p) {
         super("preset:" + p.id(), p.name(), "Astra preset");
         this.presetId = p.id();
      }

      @Override
      public NativeImage loadImage(Category.Target target) throws IOException {
         Path f = CrosshairPresets.image(this.presetId);
         return Files.isRegularFile(f) ? NativeImage.read(Files.readAllBytes(f)) : null;
      }

      @Override
      public byte[] loadMeta(Category.Target target) {
         return null;
      }
   }
}
