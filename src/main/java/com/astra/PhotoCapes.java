package com.astra;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * "Photo cape": a cape made from a photo. Yours lives in config/astra/photo_cape.png and is sent to
 * the backend, which hands it to everyone who sees you. Each player's photo cape becomes its own
 * cosmetic (a negative id made from the player and the picture), so the usual cape code loads it.
 */
public final class PhotoCapes {
   /** The id you pick in the cape list (and that others see in your picks). */
   public static final int ID = 8990;
   public static final Cosmetics.Cosmetic ENTRY = new Cosmetics.Cosmetic(ID, "cape", "📷 Photo cape", new JsonObject(), 0L);
   /** 8x the vanilla cape sheet, so the photo has 80 x 128 pixels on the back. */
   private static final int SCALE = 8;
   private static final Map<UUID, String> OTHERS = new ConcurrentHashMap<>();
   private static final Set<String> FETCHING = ConcurrentHashMap.newKeySet();
   private static volatile String mineHash;
   /** What the admins said about your uploaded photo: "pending", "approved", "rejected", "none" or "" (not asked yet). */
   public static volatile String review = "";
   private static volatile long reviewAsked;

   private PhotoCapes() {
   }

   private static Path mineFile() {
      return Accounts.dataFile("photo_cape.png");
   }

   /** Another account is signed in: its own photo (or none). */
   static void reloadForAccount() {
      mineHash = null;
      mineCheckedAt = 0L;
      review = "";
      reviewAsked = 0L;
   }

   public static boolean hasMine() {
      return Files.isRegularFile(mineFile());
   }

   /** The list entry stands for your own photo cape; everything else stays as it is. */
   static Cosmetics.Cosmetic resolve(Cosmetics.Cosmetic c) {
      if (c == null || c.id() != ID) {
         return c;
      }

      return of(Minecraft.getInstance().getUser().getProfileId());
   }

   private static Cosmetics.Cosmetic cosmetic(UUID player, String hash) {
      int id = -1 - Math.floorMod((player + hash).hashCode(), 1_000_000_000);
      return new Cosmetics.Cosmetic(id, "cape", "Photo cape", new JsonObject(), 0L);
   }

   /** That player's photo cape, or null while there is none (or it is still downloading). */
   static Cosmetics.Cosmetic of(UUID player) {
      if (player == null) {
         return null;
      }

      boolean me = Cosmetics.isMe(player);
      String hash = me ? mineHash() : OTHERS.get(player);
      if (hash == null) {
         return null;
      }

      Cosmetics.Cosmetic c = cosmetic(player, hash);
      // Asked every frame for every player: only look at the disk until the picture is there.
      if (READY.contains(hash)) {
         return c;
      }

      Path file = Cosmetics.capeFile(c);
      if (Files.isRegularFile(file)) {
         READY.add(hash);
         return c;
      }

      if (me) {
         try {
            Files.createDirectories(file.getParent());
            Files.copy(mineFile(), file);
            return c;
         } catch (Exception e) {
            return null;
         }
      }

      fetch(player, hash, file);
      return null;
   }

   private static final java.util.Map<String, Long> FAILED = new java.util.concurrent.ConcurrentHashMap<>();

   /** Pictures known to be on disk (by hash). */
   private static final java.util.Set<String> READY = java.util.concurrent.ConcurrentHashMap.newKeySet();
   private static long mineCheckedAt;

   private static String mineHash() {
      // Without a photo cape, look for the file at most once a second (this runs every frame).
      long now = System.currentTimeMillis();
      if (mineHash == null && now - mineCheckedAt > 1000L) {
         mineCheckedAt = now;
         if (hasMine()) {
            try {
               mineHash = hash(Files.readAllBytes(mineFile()));
            } catch (Exception ignored) {
            }
         }
      }

      return mineHash;
   }

   static String hash(byte[] data) throws Exception {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data)).substring(0, 12);
   }

   /** From the backend's lookup: which picture that player's photo cape is (null = none). */
   static void setOther(UUID player, String hash) {
      if (hash == null || hash.isEmpty()) {
         OTHERS.remove(player);
      } else {
         OTHERS.put(player, hash);
      }
   }

   private static void fetch(UUID player, String hash, Path file) {
      Long retry = FAILED.get(player + hash);
      if (Backend.URL.isEmpty() || retry != null && System.currentTimeMillis() < retry || !FETCHING.add(player + hash)) {
         return;
      }

      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/photo/" + player + "?h=" + hash)).timeout(Duration.ofSeconds(20L)).build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofByteArray()).thenAccept(r -> {
         if (r.statusCode() != 200 || r.body().length <= 8) {
            // Not there (rejected, removed): ask again in a minute, not on the next frame.
            FAILED.put(player + hash, System.currentTimeMillis() + 60_000L);
         }

         if (r.statusCode() == 200 && r.body().length > 8) {
            try {
               Files.createDirectories(file.getParent());
               com.astra.AtomicIo.write(file, r.body());
            } catch (Exception e) {
               AstraClient.LOGGER.info("Couldn't save a photo cape: {}", e.toString());
            }
         }
      }).whenComplete((v, e) -> {
         if (e != null) {
            FAILED.put(player + hash, System.currentTimeMillis() + 15_000L);
         }

         FETCHING.remove(player + hash);
      });
   }

   /** Makes your photo cape from a picture, wears it and sends it to the backend. Returns a message. */
   public static String make(Path photo) {
      try {
         ImageColours.Pixels px = ImageColours.read(photo);
         int[] sheet = PhotoFill.capeSheet(px, SCALE);
         byte[] png;
         try (NativeImage img = WornArmour.toImage(sheet, 64 * SCALE, 32 * SCALE)) {
            Files.createDirectories(mineFile().getParent());
            img.writeToFile(mineFile());
            png = Files.readAllBytes(mineFile());
         }

         mineHash = hash(png);
         Cosmetics.pick("cape", ID);
         upload(png);
         return null;
      } catch (Exception e) {
         return e.getMessage() == null ? e.toString() : e.getMessage();
      }
   }

   private static void upload(byte[] png) {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      if (Backend.URL.isEmpty() || me == null) {
         return;
      }

      JsonObject body = new JsonObject();
      body.addProperty("uuid", me.toString());
      body.addProperty("secret", Stats.badgeSecret());
      body.addProperty("png", Base64.getEncoder().encodeToString(png));
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/photo/upload"))
         .timeout(Duration.ofSeconds(30L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      review = "pending";
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
         if (r.statusCode() != 200) {
            review = "";
            AstraClient.LOGGER.info("Photo cape upload: the website said {} {}", r.statusCode(), r.body());
         }
      }).exceptionally(e -> {
         AstraClient.LOGGER.info("Photo cape upload failed: {}", e.toString());
         return null;
      });
   }

   /** Asks the backend (at most every 20 s) whether an admin has checked your photo cape yet. */
   public static void refreshReview() {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      long now = System.currentTimeMillis();
      if (Backend.URL.isEmpty() || me == null || now - reviewAsked < 20_000L) {
         return;
      }

      reviewAsked = now;
      JsonObject body = new JsonObject();
      body.addProperty("uuid", me.toString());
      body.addProperty("secret", Stats.badgeSecret());
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/photo/status"))
         .timeout(Duration.ofSeconds(10L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
         if (r.statusCode() == 200) {
            review = com.google.gson.JsonParser.parseString(r.body()).getAsJsonObject().get("status").getAsString();
         }
      }).exceptionally(e -> null);
   }

   /** One line for the Photo page, or null when there's nothing to say. */
   public static String reviewText() {
      return switch (review) {
         case "pending" -> "⏳ Waiting for an admin — others see it once it's checked";
         case "approved" -> "✔ Checked — everyone with Astra sees it";
         case "rejected" -> "✖ Not allowed — choose another photo";
         default -> null;
      };
   }
}
