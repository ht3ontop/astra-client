package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Public Styles: resource packs on the Astra server that everybody can install (Astra Menu > My Packs > Public Packs).
 * An installed pack is a normal zip in config/astra/public_packs, so its textures show up in the styles like any pack.
 */
public final class PublicPacks {
   public record Entry(String id, String name, long size, String sha1) {
      public String fileName() {
         return name.replaceAll("[^A-Za-z0-9 .+\\-()\\[\\]&]", "_").trim() + ".zip";
      }
   }

   private static final java.util.regex.Pattern ID = java.util.regex.Pattern.compile("^[0-9a-f]{12}$");
   private static final java.util.regex.Pattern SHA1 = java.util.regex.Pattern.compile("^[0-9a-f]{40}$");
   private static final long MAX_SIZE = 512L * 1024 * 1024;
   private static volatile List<Entry> entries = List.of();
   private static volatile String status = "Loading…";
   /** Downloads running: id -> bytes so far (-1 = failed). */
   private static final Map<String, Long> PROGRESS = new ConcurrentHashMap<>();

   private PublicPacks() {
   }

   public static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("public_packs");
   }

   public static List<Entry> entries() {
      return entries;
   }

   public static String status() {
      return status;
   }

   public static boolean installed(Entry e) {
      return Files.isRegularFile(dir().resolve(e.fileName()));
   }

   /** Bytes downloaded so far, -1 when it failed, null when nothing is running for this pack. */
   public static Long progress(Entry e) {
      return PROGRESS.get(e.id());
   }

   /** Installed public packs, for the style lists. */
   public static List<ExternalPack> scan() {
      List<ExternalPack> packs = ExternalPack.scan(dir());
      packs.forEach(p -> p.userAdded = true);
      return packs;
   }

   /** Game test: a list without the server. */
   public static void setForTest(List<Entry> list) {
      entries = list;
      status = "";
   }

   public static void refresh() {
      if (!entries.isEmpty() && "".equals(status) && Boolean.getBoolean("astra.testPacks")) {
         return;
      }

      if (Backend.URL.isEmpty()) {
         status = "No connection to the Astra server";
         return;
      }

      status = "Loading…";
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/publicpacks")).timeout(Duration.ofSeconds(15L)).build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
         if (r.statusCode() != 200) {
            status = "The Astra server said " + r.statusCode();
            return;
         }

         List<Entry> list = new ArrayList<>();
         JsonArray a = JsonParser.parseString(r.body()).getAsJsonArray();
         for (JsonElement e : a) {
            try {
               JsonObject o = e.getAsJsonObject();
               String id = o.get("id").getAsString();
               String sha1 = o.get("sha1").getAsString();
               long size = o.get("size").getAsLong();
               // The server names each pack after its checksum: skip entries without a proper id or checksum.
               if (ID.matcher(id).matches() && SHA1.matcher(sha1).matches() && sha1.startsWith(id) && size > 0 && size <= MAX_SIZE) {
                  list.add(new Entry(id, o.get("name").getAsString(), size, sha1));
               }
            } catch (Exception bad) {
               // not a usable entry
            }
         }

         entries = List.copyOf(list);
         status = list.isEmpty() ? "No public packs yet" : "";
      }).exceptionally(ex -> {
         status = "Couldn't reach the Astra server";
         return null;
      });
   }

   public static void install(Entry e, Runnable done) {
      if (e == null || e.id() == null || !ID.matcher(e.id()).matches() || e.sha1() == null || !SHA1.matcher(e.sha1()).matches()) {
         return;
      }

      if (PROGRESS.containsKey(e.id()) && PROGRESS.get(e.id()) >= 0) {
         return;
      }

      PROGRESS.put(e.id(), 0L);
      Thread t = new Thread(() -> {
         Path part = null;
         try {
            Files.createDirectories(dir());
            part = dir().resolve(e.fileName() + ".part");
            HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/packs/" + e.id() + ".zip")).timeout(Duration.ofMinutes(10L)).build();
            HttpResponse<InputStream> r = Stats.HTTP.send(req, BodyHandlers.ofInputStream());
            if (r.statusCode() != 200) {
               throw new java.io.IOException("server said " + r.statusCode());
            }

            MessageDigest md = MessageDigest.getInstance("SHA-1");
            long total = 0L;
            try (InputStream in = r.body(); java.io.OutputStream out = Files.newOutputStream(part)) {
               byte[] buf = new byte[1 << 16];
               int n;
               while ((n = in.read(buf)) > 0) {
                  total += n;
                  if (total > e.size()) {
                     throw new java.io.IOException("the file is bigger than announced");
                  }

                  out.write(buf, 0, n);
                  md.update(buf, 0, n);
                  PROGRESS.put(e.id(), total);
               }
            }

            String got = java.util.HexFormat.of().formatHex(md.digest());
            if (total != e.size() || !got.equals(e.sha1())) {
               throw new java.io.IOException("the file didn't check out");
            }

            Files.move(part, dir().resolve(e.fileName()), StandardCopyOption.REPLACE_EXISTING);
            PROGRESS.remove(e.id());
         } catch (Exception ex) {
            AstraClient.LOGGER.warn("Couldn't download the public pack {}: {}", e.name(), ex.toString());
            PROGRESS.put(e.id(), -1L);
            try {
               if (part != null) {
                  Files.deleteIfExists(part);
               }
            } catch (Exception ignored) {
            }
         }

         VariantRegistry.invalidate();
         net.minecraft.client.Minecraft.getInstance().execute(done);
      }, "Astra public pack");
      t.setDaemon(true);
      t.start();
   }

   public static void remove(Entry e) {
      try {
         Files.deleteIfExists(dir().resolve(e.fileName()));
      } catch (Exception ex) {
         AstraClient.LOGGER.warn("Couldn't remove {}: {}", e.name(), ex.toString());
      }

      PROGRESS.remove(e.id());
      VariantRegistry.invalidate();
   }
}
