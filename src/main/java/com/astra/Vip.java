package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * VIP unlocks styles from your own resource packs. A key is redeemed once on the backend and is then
 * tied to the Minecraft account (UUID) that redeemed it. The last answer from the backend is kept in
 * config/astra/vip.json so VIP keeps working when the backend is briefly down.
 */
public final class Vip {
   private static volatile String cachedFor;
   private static volatile boolean cached;
   /** Unix seconds when VIP ends; 0 = forever. */
   private static volatile long until;
   /** Friend role (given in the admin panel): unlocks Fight Presets. */
   private static volatile boolean friend;
   /** Media role (streamers / creators): unlocks the media tools. */
   private static volatile boolean media;
   /** Admin role: everything above, VIP forever and the admin shield in front of your name. */
   private static volatile boolean admin;
   /** Rank overrides from the admin panel: module name -> all / vip / friend / media / none (see Ranks). */
   private static volatile JsonObject ranks = new JsonObject();
   private static boolean loaded;

   private Vip() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("vip.json");
   }

   private static UUID me() {
      return Minecraft.getInstance().getUser().getProfileId();
   }

   public static synchronized boolean active() {
      load();
      UUID me = me();
      return me != null && cached && me.toString().equals(cachedFor) && (until == 0L || until * 1000L > System.currentTimeMillis());
   }

   /** The friend role, for the logged-in account (kept from the last backend answer). */
   public static synchronized boolean friend() {
      if (Boolean.getBoolean("astra.testFriend")) {
         return true;
      }

      load();
      UUID me = me();
      return me != null && friend && me.toString().equals(cachedFor);
   }

   /** The media role, for the logged-in account. */
   public static synchronized boolean media() {
      if (Boolean.getBoolean("astra.testMedia")) {
         return true;
      }

      load();
      UUID me = me();
      return me != null && media && me.toString().equals(cachedFor);
   }

   /** Rank icons for yourself: the Media role itself and the owner role (see PlayerRanks). */
   static volatile boolean mediaRole;
   static volatile boolean owner;

   /** The owner role, for the logged-in account. */
   public static synchronized boolean owner() {
      load();
      UUID me = me();
      return me != null && owner && me.toString().equals(cachedFor);
   }

   /** The admin role, for the logged-in account. */
   public static synchronized boolean admin() {
      if (Boolean.getBoolean("astra.testAdmin")) {
         return true;
      }

      load();
      UUID me = me();
      return me != null && admin && me.toString().equals(cachedFor);
   }

   private static UUID lastAccount;
   /** Game test: how often an account switch was noticed. */
   public static int accountSwitchesForTest;

   /**
    * Every tick: another account logged in (Astra's account list, In-Game Account Switcher, ...)? Then the old
    * account's ranks don't count anymore - rank modules (Mouse Tweaks) go off right away, and the new account's
    * rank is asked for.
    */
   public static void watchAccount(Minecraft mc) {
      UUID now = mc.getUser() == null ? null : mc.getUser().getProfileId();
      if (java.util.Objects.equals(now, lastAccount)) {
         return;
      }

      boolean first = lastAccount == null;
      lastAccount = now;
      if (first) {
         return;
      }

      accountSwitchesForTest++;
      AstraClient.LOGGER.info("Astra: account switched - checking the rank again");
      // No check here: the old account's rank is still set. The backend's answer (refresh) decides.
      owner = false;
      mediaRole = false;
      admin = false;
      friend = false;
      media = false;
      ranks = new JsonObject();
      Tags.setMine(null);
      refresh();
   }

   /**
    * Rank modules (Mouse Tweaks) are blocked while the rank is missing (MouseTweaks.on() asks Ranks), but your own
    * switch is never turned off or saved as off: an account switch, a slow or offline backend or a not yet loaded
    * rank must not take Mouse Tweaks away from the owner for good.
    */
   public static void enforceRankModules() {
      // Without Astra+ the locked modules go off (checked with the backend, never from an old cache).
      com.astra.gui.MenuShell.lockedOff();
   }

   /** The admin panel's rank for a module, or null when it uses the client's default. */
   public static synchronized String rankOf(String module) {
      load();
      JsonObject r = ranks;
      return r.has(module) ? r.get(module).getAsString() : null;
   }

   /** What the account has, in a few words ("VIP forever · Friend", "No Astra+"). */
   public static String summary() {
      java.util.List<String> parts = new java.util.ArrayList<>();
      if (admin()) {
         parts.add("Admin");
      }

      if (active()) {
         parts.add(until == 0L ? "Astra+ forever" : "Astra+ until " + new java.text.SimpleDateFormat("dd.MM.yyyy").format(new java.util.Date(until * 1000L)));
      }

      if (friend()) {
         parts.add("Friend");
      }

      if (media()) {
         parts.add("Media");
      }

      return parts.isEmpty() ? "No Astra+" : String.join(" · ", parts);
   }

   /** Unix seconds VIP ends, 0 = forever (only meaningful while active()). */
   public static long until() {
      return until;
   }

   private static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            cachedFor = o.has("uuid") ? o.get("uuid").getAsString() : null;
            cached = o.has("vip") && o.get("vip").getAsBoolean();
            until = o.has("until") && !o.get("until").isJsonNull() ? o.get("until").getAsLong() : 0L;
            friend = o.has("friend") && o.get("friend").getAsBoolean();
            media = o.has("media") && o.get("media").getAsBoolean();
            admin = o.has("admin") && o.get("admin").getAsBoolean();
            mediaRole = o.has("media_role") && o.get("media_role").getAsBoolean();
            owner = o.has("owner") && o.get("owner").getAsBoolean();
            ranks = o.has("ranks") && o.get("ranks").isJsonObject() ? o.getAsJsonObject("ranks") : new JsonObject();
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read vip.json: {}", e.toString());
      }
   }

   private static synchronized void remember(String uuid, boolean vip, long ends) {
      boolean same = uuid.equals(cachedFor);
      remember(uuid, vip, ends, same && friend, same && media, same ? ranks : new JsonObject());
   }

   private static synchronized void remember(String uuid, boolean vip, long ends, boolean isFriend, boolean isMedia, JsonObject rankMap) {
      boolean changed = vip != cached || !uuid.equals(cachedFor);
      friend = isFriend;
      media = isMedia;
      ranks = rankMap;
      cachedFor = uuid;
      cached = vip;
      until = ends;
      try {
         Files.createDirectories(file().getParent());
         JsonObject o = new JsonObject();
         o.addProperty("uuid", uuid);
         o.addProperty("vip", vip);
         o.addProperty("until", ends);
         o.addProperty("friend", isFriend);
         o.addProperty("media", isMedia);
         o.addProperty("admin", admin);
         o.addProperty("media_role", mediaRole);
         o.addProperty("owner", owner);
         o.add("ranks", rankMap);
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save vip.json: {}", e.toString());
      }

      if (changed) {
         // The resource-pack styles appear or disappear with VIP.
         Minecraft.getInstance().execute(VariantRegistry::invalidate);
      }
   }

   /** Asks the backend whether this account is VIP. Runs in the background. */
   public static void refresh() {
      refresh(null);
   }

   /**
    * Asks the backend right now (Settings › About › VIP rank › Check); then calls back on the game
    * thread with true when the backend answered, false when it couldn't be reached.
    */
   /** When the backend last answered a rank check, and how often (game test). */
   public static volatile long checkedAt;
   public static volatile int checksForTest;

   public static void refresh(java.util.function.Consumer<Boolean> done) {
      checksForTest++;
      UUID me = me();
      if (Backend.URL.isEmpty() || me == null) {
         if (done != null) {
            Minecraft.getInstance().execute(() -> done.accept(false));
         }

         return;
      }

      JsonObject body = new JsonObject();
      body.addProperty("uuid", me.toString());
      // The PC check only exists for the owner's account (the backend binds owner + admin to one PC): only that
      // account reads the machine id; everyone else sends no hardware id at all.
      if (Hardware.OWNER_ACCOUNT.equals(me)) {
         body.addProperty("hw", Hardware.id());
      }
      // Our module names, so the admin panel can give each one a rank.
      com.google.gson.JsonArray names = new com.google.gson.JsonArray();
      Ranks.moduleNames().forEach(names::add);
      body.add("modules", names);
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/vip/status"))
         .timeout(Duration.ofSeconds(10L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
         boolean ok = r.statusCode() == 200;
         if (ok) {
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            admin = o.has("admin") && o.get("admin").getAsBoolean();
            // Rank icons: the real Media role (not "media because admin") and the owner.
            mediaRole = o.has("media_role") ? o.get("media_role").getAsBoolean() : o.has("media") && o.get("media").getAsBoolean() && !admin;
            owner = o.has("owner") && o.get("owner").getAsBoolean();
            Tags.setMine(o.has("tags") && o.get("tags").isJsonArray() ? o.getAsJsonArray("tags") : null);
            remember(me.toString(), o.has("vip") && o.get("vip").getAsBoolean(), untilOf(o), o.has("friend") && o.get("friend").getAsBoolean(),
               o.has("media") && o.get("media").getAsBoolean(), o.has("ranks") && o.get("ranks").isJsonObject() ? o.getAsJsonObject("ranks") : new JsonObject());
            // Mouse Tweaks is only for the Owner and Administrators: switched off for everyone else.
            Minecraft.getInstance().execute(Vip::enforceRankModules);
            if (admin || owner) {
               // staff accounts get their add-ons from the Astra server (it checks the role again)
               com.astra.api.AddonInstaller.check();
            }
            checkedAt = System.currentTimeMillis();
         }

         if (done != null) {
            Minecraft.getInstance().execute(() -> done.accept(ok));
         }
      }).exceptionally(e -> {
         if (done != null) {
            Minecraft.getInstance().execute(() -> done.accept(false));
         }

         return null;
      });
   }

   private static long untilOf(JsonObject o) {
      return o.has("until") && !o.get("until").isJsonNull() ? o.get("until").getAsLong() : 0L;
   }

   /** Redeems a key for the logged-in account. Completes with null on success, otherwise the reason. */
   public static CompletableFuture<String> redeem(String key) {
      UUID me = me();
      String clean = key.trim().toUpperCase();
      if (me == null) {
         return CompletableFuture.completedFuture("not logged in");
      }

      if (Backend.URL.isEmpty()) {
         return CompletableFuture.completedFuture("no backend set");
      }

      return CompletableFuture.supplyAsync(() -> {
         try {
            JsonObject body = new JsonObject();
            body.addProperty("uuid", me.toString());
            body.addProperty("secret", Stats.badgeSecret());
            body.addProperty("key", clean);
            JsonObject proof = Badges.proof(me.toString(), "vip");
            if (proof != null) {
               body.add("proof", proof);
            }

            HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/vip/redeem"))
               .timeout(Duration.ofSeconds(15L))
               .header("content-type", "application/json")
               .POST(BodyPublishers.ofString(body.toString()))
               .build();
            HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            if (r.statusCode() == 200 && o.has("vip") && o.get("vip").getAsBoolean()) {
               remember(me.toString(), true, untilOf(o));
               return null;
            }

            return o.has("error") ? o.get("error").getAsString() : "the backend said " + r.statusCode();
         } catch (Exception e) {
            return "couldn't reach the backend";
         }
      });
   }
}
