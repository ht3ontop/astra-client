package com.astra;

import com.astra.compat.Gui;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.Signature;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Base64.Encoder;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.ProfileKeyPair;
import net.minecraft.world.entity.player.ProfilePublicKey.Data;

public final class Badges {
   private static final Component LOGO = Component.literal("\ue000")
      .setStyle(Gui.font(Style.EMPTY, Identifier.fromNamespaceAndPath("astra", "badge")));
   /** VIP players get a gold pixel crown instead of the Astra star. */
   private static final Component VIP_LOGO = Component.literal("\ue001")
      .setStyle(Gui.font(Style.EMPTY, Identifier.fromNamespaceAndPath("astra", "badge")));
   /** The Astra logo as a white text glyph: tint it with withColor (menu header, footer, buttons). */
   public static net.minecraft.network.chat.MutableComponent mark(int colour) {
      return Component.literal("\ue006").setStyle(Gui.font(Style.EMPTY, Identifier.fromNamespaceAndPath("astra", "badge")).withColor(colour & 0xFFFFFF));
   }

   /** In chat the rank is written out in front of the name: "Astra Client Owner Name: hi". */
   static final String STAFF_CHAT = "Astra Client ";
   private static final long REGISTER_EVERY = 1800000L;
   private static final long LOOKUP_AGAIN = 90000L;
   private static final long LOOKUP_GAP = 30000L;
   private static final long BACK_OFF = 300000L;
   private static volatile long backOffUntil;
   private static final Map<UUID, Badges.Known> KNOWN = new ConcurrentHashMap<>();
   private static volatile UUID registeredFor;
   private static long lastRegister = -1800000L;
   private static long lastLookup;
   private static volatile UUID triedFor;
   private static volatile boolean busy;
   /** Last change number seen from the backend; -1 until the first lookup tells us (old backends never do). */
   private static volatile long rev = -1L;
   private static volatile boolean watching;
   private static volatile long watchAgainAt;

   private Badges() {
   }

   public static boolean has(UUID id) {
      if (id == null) {
         return false;
      }

      Minecraft c = Minecraft.getInstance();
      if (id.equals(c.getUser().getProfileId())) {
         // Your own star shows right away; it doesn't wait for the backend to confirm you.
         return Stats.badgeEnabled();
      }

      Badges.Known k = KNOWN.get(id);
      return k != null && k.has;
   }

   public static boolean vip(UUID id) {
      if (id == null) {
         return false;
      }

      if (id.equals(Minecraft.getInstance().getUser().getProfileId())) {
         return Vip.active() || Boolean.getBoolean("astra.testVip");
      }

      Badges.Known k = KNOWN.get(id);
      return k != null && k.vip;
   }

   public static boolean admin(UUID id) {
      if (id == null) {
         return false;
      }

      if (id.equals(Minecraft.getInstance().getUser().getProfileId())) {
         return Vip.admin();
      }

      Badges.Known k = KNOWN.get(id);
      return k != null && k.admin;
   }

   private static Component logoFor(UUID id) {
      // A creator code turns the icon into that creator's head.
      Component own = CreatorIcons.text(Extras.creatorIconOf(id));
      if (own != null) {
         return own;
      }

      String head = Extras.creatorHeadOf(id);
      if (!head.isEmpty()) {
         return Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(net.minecraft.world.item.component.ResolvableProfile.createUnresolved(head), true));
      }

      // The coloured "A": a rank first (Owner red, Administrator blue, Bug Hunter green, Media pink),
      // then VIP (yellow with a plus), else purple.
      PlayerRanks.Rank rank = PlayerRanks.top(id);
      if (rank != null) {
         return rank.badge();
      }

      return vip(id) ? VIP_LOGO : LOGO;
   }

   public static boolean logoOn() {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      return Stats.badgeEnabled() && me != null && me.equals(registeredFor);
   }

   public static int logosSeen() {
      ClientPacketListener net = Minecraft.getInstance().getConnection();
      if (net == null) {
         return 0;
      }

      int n = 0;

      for (PlayerInfo e : net.getOnlinePlayers()) {
         Badges.Known k = KNOWN.get(Gui.profileId(e));
         if (k != null && k.has) {
            n++;
         }
      }

      return n;
   }

   /**
    * Everyone worth asking about: players actually in the world first (many big servers fill the tab
    * list with fake entries from plugins like TAB), then the tab list. Never yourself.
    */
   private static Set<UUID> around(Minecraft client) {
      UUID self = client.getUser().getProfileId();
      Set<UUID> ids = new java.util.LinkedHashSet<>();
      if (client.level != null) {
         for (net.minecraft.world.entity.player.Player p : client.level.players()) {
            ids.add(p.getUUID());
         }
      }

      ClientPacketListener net = client.getConnection();
      if (net != null) {
         for (PlayerInfo e : net.getOnlinePlayers()) {
            UUID id = Gui.profileId(e);
            if (id != null) {
               ids.add(id);
            }
         }
      }

      ids.remove(self);
      return ids;
   }

   /** Just the icon (and Owner / Admin), for players whose nametag the server hides. */
   public static Component logoOnly(UUID id) {
      return has(id) ? withStaff(id, logoFor(id)) : null;
   }

   /** The nametag with "Owner" / "Admin" right after the name; everyone else's stays as it is. */
   public static Component withStaff(UUID id, Component name) {
      PlayerRanks.Rank staff = name == null ? null : PlayerRanks.staff(id);
      return staff == null ? name : Component.empty().append(name).append(PlayerRanks.staffText(" ", staff));
   }

   /**
    * May the written rank go in front of the name at this spot? Only for the sender: not when another online
    * player or a "name: " comes first (someone writing an admin's name must not look like that admin).
    */
   private static boolean isSender(String flat, int at, ClientPacketListener net) {
      String before = flat.substring(0, at);
      if (before.contains(": ") || before.startsWith("[Astra")) {
         return false;
      }

      if (net != null && !before.isBlank()) {
         Set<String> words = new HashSet<>(List.of(before.split("[^A-Za-z0-9_]+")));
         for (PlayerInfo e : net.getOnlinePlayers()) {
            if (words.contains(e.getProfile().name())) {
               return false;
            }
         }
      }

      return true;
   }

   public static Component withLogo(UUID id, Component name) {
      if (name != null && has(id)) {
         MutableComponent t = Component.empty().append(logoFor(id)).append(Component.literal(" "));
         return t.append(name);
      } else {
         return name;
      }
   }

   /**
    * Puts the star in front of a astra player's name in a chat line. Servers format chat however they
    * like, so this looks for the name of anyone on the tab list who has the badge within the first
    * part of the line (where the sender's name sits) and inserts the star there, keeping every style.
    */
   public static Component inChat(Component msg) {
      if (msg == null || !Stats.badgeEnabled()) {
         return msg;
      }

      Minecraft c = Minecraft.getInstance();
      ClientPacketListener net = c.getConnection();
      List<String> names = new ArrayList<>();
      List<UUID> owners = new ArrayList<>();
      if (c.getUser().getProfileId() != null && has(c.getUser().getProfileId())) {
         names.add(c.getUser().getName());
         owners.add(c.getUser().getProfileId());
      }

      if (net != null) {
         for (PlayerInfo e : net.getOnlinePlayers()) {
            UUID id = Gui.profileId(e);
            if (id != null && !id.equals(c.getUser().getProfileId()) && has(id)) {
               names.add(e.getProfile().name());
               owners.add(id);
            }
         }
      }

      if (names.isEmpty()) {
         return msg;
      }

      List<Style> styles = new ArrayList<>();
      List<String> parts = new ArrayList<>();
      msg.visit((style, text) -> {
         styles.add(style);
         parts.add(text);
         return Optional.empty();
      }, Style.EMPTY);
      String flat = String.join("", parts);
      if (flat.contains("") || flat.contains("")) {
         return msg;
      }

      int at = -1;
      UUID who = null;
      int whoLen = 0;
      for (int ni = 0; ni < names.size(); ni++) {
         String n = names.get(ni);
         int i = -1;
         while ((i = flat.indexOf(n, i + 1)) >= 0 && i <= 48) {
            boolean before = i == 0 || !Character.isLetterOrDigit(flat.charAt(i - 1)) && flat.charAt(i - 1) != '_';
            int end = i + n.length();
            boolean after = end >= flat.length() || !Character.isLetterOrDigit(flat.charAt(end)) && flat.charAt(end) != '_';
            if (before && after) {
               if (at < 0 || i < at) {
                  at = i;
                  who = owners.get(ni);
                  whoLen = n.length();
               }

               break;
            }
         }
      }

      if (at < 0) {
         return msg;
      }

      // VIP nametag colours on the sender's name too (as it was when the message came).
      Component styled = Extras.styleNameIn(msg, who, at, whoLen);
      if (styled != msg) {
         styles.clear();
         parts.clear();
         styled.visit((style, text) -> {
            styles.add(style);
            parts.add(text);
            return Optional.empty();
         }, Style.EMPTY);
      }

      MutableComponent out = Component.empty();
      int pos = 0;
      boolean done = false;
      for (int k = 0; k < parts.size(); k++) {
         String p = parts.get(k);
         if (!done && at >= pos && at <= pos + p.length() && (at < pos + p.length() || k == parts.size() - 1)) {
            int cut = at - pos;
            if (cut > 0) {
               out.append(Component.literal(p.substring(0, cut)).setStyle(styles.get(k)));
            }

            out.append(logoFor(who)).append(Component.literal(" ").setStyle(styles.get(k)));
            PlayerRanks.Rank staff = isSender(flat, at, net) ? PlayerRanks.staff(who) : null;
            if (staff != null) {
               out.append(PlayerRanks.staffText(STAFF_CHAT, staff)).append(Component.literal(" ").setStyle(styles.get(k)));
            }

            out.append(Component.literal(p.substring(cut)).setStyle(styles.get(k)));
            done = true;
         } else {
            out.append(Component.literal(p).setStyle(styles.get(k)));
         }

         pos += p.length();
      }

      return out;
   }

   /** Sends the new look to the backend shortly; picks in quick succession only send the last one. */
   /** Signs in to the backend right away (also from the main menu), so friends work everywhere. */
   public static void registerNow() {
      Minecraft c = Minecraft.getInstance();
      if (!com.astra.Backend.URL.isEmpty() && c.getUser().getProfileId() != null) {
         lastRegister = System.currentTimeMillis();
         triedFor = c.getUser().getProfileId();
         register(c.getUser(), !Stats.badgeEnabled());
      }
   }

   /** When this game last asked the backend to register the account (any reason). */
   static long lastRegisterAt() {
      return lastRegister;
   }

   public static void registerSoon() {
      lastRegister = System.currentTimeMillis() - 1800000L + 750L;
      triedFor = null;
   }

   public static void tick(Minecraft client) {
      if (!com.astra.Backend.URL.isEmpty()) {
         ClientPacketListener net = client.getConnection();
         if (net != null && client.player != null) {
            long now = System.currentTimeMillis();
            UUID me = client.getUser().getProfileId();
            boolean switched = me != null && !me.equals(registeredFor) && !me.equals(triedFor);
            if (me != null && Stats.badgeEnabled() && (switched || !me.equals(registeredFor) && now - lastRegister > 300000L || now - lastRegister > 1800000L)) {
               triedFor = me;
               lastRegister = now;
               register(client.getUser(), false);
            }

            if (!busy && now - lastLookup >= 3000L && now >= backOffUntil) {
               UUID self = client.getUser().getProfileId();
               List<String> ask = new ArrayList<>();

               for (UUID id : around(client)) {
                  Badges.Known k = KNOWN.get(id);
                  if (k == null || now - k.at > 90000L) {
                     ask.add(id.toString());
                  }

                  if (ask.size() >= 100) {
                     break;
                  }
               }

               if (!ask.isEmpty()) {
                  lastLookup = now;
                  lookup(ask, now);
               }
            }

            if (!watching && rev >= 0L && now >= watchAgainAt && now >= backOffUntil) {
               watch(client);
            }
         }
      }
   }

   private static void lookup(List<String> ids, long now) {
      busy = true;
      JsonObject body = new JsonObject();
      JsonArray arr = new JsonArray();
      ids.forEach(arr::add);
      body.add("ids", arr);
      HttpRequest req = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/badge/lookup")))
         .timeout(Duration.ofSeconds(10L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
         if (r.statusCode() != 200) {
            backOffUntil = System.currentTimeMillis() + 300000L;
         } else {
            Set<String> have = new HashSet<>();
            Set<String> vips = new HashSet<>();
            Set<String> admins = new HashSet<>();
            JsonObject res = JsonParser.parseString(r.body()).getAsJsonObject();

            for (JsonElement e : res.getAsJsonArray("have")) {
               have.add(e.getAsString());
            }

            if (res.has("vip") && res.get("vip").isJsonArray()) {
               for (JsonElement e : res.getAsJsonArray("vip")) {
                  vips.add(e.getAsString());
               }
            }

            if (res.has("admin") && res.get("admin").isJsonArray()) {
               for (JsonElement e : res.getAsJsonArray("admin")) {
                  admins.add(e.getAsString());
               }
            }

            Set<String> medias = strings(res, "media");
            Set<String> owners = strings(res, "owner");
            if (res.has("rev") && rev < 0L) {
               rev = res.get("rev").getAsLong();
            }

            // Emotes already running when you first see someone (you join in at the right spot).
            if (res.has("emotes") && res.get("emotes").isJsonObject()) {
               for (var en : res.getAsJsonObject("emotes").entrySet()) {
                  JsonObject em = en.getValue().getAsJsonObject();
                  Emotes.received(UUID.fromString(en.getKey()), em.get("id").getAsString(), (long)(em.get("at").getAsDouble() * 1000.0), em.has("offset") ? em.get("offset").getAsLong() : 0L);
               }
            }

            JsonObject cos = res.has("cosmetics") && res.get("cosmetics").isJsonObject() ? res.getAsJsonObject("cosmetics") : new JsonObject();
            JsonObject extras = res.has("extra") && res.get("extra").isJsonObject() ? res.getAsJsonObject("extra") : new JsonObject();

            for (String id : ids) {
               KNOWN.put(UUID.fromString(id), new Badges.Known(have.contains(id), vips.contains(id), admins.contains(id), medias.contains(id), owners.contains(id), now));
               JsonObject picks = cos.has(id) && cos.get(id).isJsonObject() ? cos.getAsJsonObject(id) : null;
               Cosmetics.setOthers(UUID.fromString(id), picks);
               PhotoCapes.setOther(UUID.fromString(id), picks != null && picks.has("photo") ? picks.get("photo").getAsString() : null);
               Extras.set(UUID.fromString(id), extras.has(id) && extras.get(id).isJsonObject() ? extras.getAsJsonObject(id) : null);
               JsonObject tagMap = res.has("tags") && res.get("tags").isJsonObject() ? res.getAsJsonObject("tags") : null;
               Tags.set(UUID.fromString(id), tagMap != null && tagMap.has(id) && tagMap.get(id).isJsonArray() ? tagMap.getAsJsonArray(id) : null);
            }
         }
      }).whenComplete((v, e) -> {
         if (e != null) {
            backOffUntil = System.currentTimeMillis() + 300000L;
         }

         busy = false;
      });
   }

   /**
    * Asks the backend to answer as soon as anyone on the tab list changes their look (it holds the
    * request open for up to 20 s), so other players' new cosmetics show up right away.
    */
   private static void watch(Minecraft client) {
      JsonArray arr = new JsonArray();
      for (UUID id : around(client)) {
         if (arr.size() < 100) {
            arr.add(id.toString());
         }
      }

      if (arr.isEmpty()) {
         watchAgainAt = System.currentTimeMillis() + 2000L;
         return;
      }

      watching = true;
      JsonObject body = new JsonObject();
      body.add("ids", arr);
      body.addProperty("since", rev);
      body.addProperty("wait", 20);
      HttpRequest req = HttpRequest.newBuilder(URI.create(com.astra.Backend.URL + "/api/badge/changes"))
         .timeout(Duration.ofSeconds(30L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
         if (r.statusCode() != 200) {
            if (r.statusCode() == 404) {
               rev = -1L; // old backend without the change feed: stop asking
            }

            watchAgainAt = System.currentTimeMillis() + 10000L;
            return;
         }

         JsonObject res = JsonParser.parseString(r.body()).getAsJsonObject();
         long now = System.currentTimeMillis();
         JsonObject changed = res.getAsJsonObject("changed");
         for (String id : changed.keySet()) {
            JsonObject p = changed.getAsJsonObject(id);
            KNOWN.put(UUID.fromString(id), new Badges.Known(p.get("badge").getAsBoolean(), p.get("vip").getAsBoolean(), p.has("admin") && p.get("admin").getAsBoolean(),
               p.has("media") && p.get("media").getAsBoolean(), p.has("owner") && p.get("owner").getAsBoolean(), now));
            JsonObject picks = p.has("cosmetics") && p.get("cosmetics").isJsonObject() ? p.getAsJsonObject("cosmetics") : null;
            Cosmetics.setOthers(UUID.fromString(id), picks);
            PhotoCapes.setOther(UUID.fromString(id), picks != null && picks.has("photo") ? picks.get("photo").getAsString() : null);
            Extras.set(UUID.fromString(id), p.has("extra") && p.get("extra").isJsonObject() ? p.getAsJsonObject("extra") : null);
            Tags.set(UUID.fromString(id), p.has("tags") && p.get("tags").isJsonArray() ? p.getAsJsonArray("tags") : null);
            if (p.has("emote") && p.get("emote").isJsonObject()) {
               JsonObject em = p.getAsJsonObject("emote");
               Emotes.received(UUID.fromString(id), em.get("id").getAsString(), (long)(em.get("at").getAsDouble() * 1000.0), em.has("offset") ? em.get("offset").getAsLong() : 0L);
            }
         }

         rev = Math.max(rev, res.get("rev").getAsLong());
      }).whenComplete((v, e) -> {
         if (e != null) {
            watchAgainAt = System.currentTimeMillis() + 5000L;
         }

         watching = false;
      });
   }

   private static String where() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.hasSingleplayerServer()) {
         return "Singleplayer";
      }

      net.minecraft.client.multiplayer.ServerData server = mc.getCurrentServer();
      return server == null ? "Menu" : server.ip;
   }

   private static void register(User session, boolean remove) {
      if (!FabricLoader.getInstance().isDevelopmentEnvironment() && session.getProfileId() != null) {
         Thread t = new Thread(
            () -> {
               String uuid = session.getProfileId().toString();
               JsonObject body = new JsonObject();
               body.addProperty("uuid", uuid);
               body.addProperty("secret", Stats.badgeSecret());
               body.addProperty("remove", remove);
               body.addProperty("name", session.getName());
               body.add("cosmetics", Cosmetics.mineJson());
               // For the admins' "playing now" list: which Astra version and where.
               body.addProperty("version", Announcements.installedVersion());
               body.addProperty("server", where());

               JsonObject proof = proof(uuid, remove ? "remove" : "add");
               if (proof != null) {
                  body.add("proof", proof);
               }

               try {
                  HttpRequest req = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/api/badge/register")))
                     .timeout(Duration.ofSeconds(15L))
                     .header("content-type", "application/json")
                     .POST(BodyPublishers.ofString(body.toString()))
                     .build();
                  HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
                  if (r.statusCode() == 200) {
                     registeredFor = remove ? null : session.getProfileId();
                     AstraClient.LOGGER
                        .info("Logo by my name: {} ({})", remove ? "removed" : "on", body.has("proof") ? "confirmed with Mojang's key" : "install code");
                  } else {
                     AstraClient.LOGGER.info("Logo by my name: the website said {} {}", r.statusCode(), r.body());
                  }
               } catch (Exception e) {
                  AstraClient.LOGGER.info("Logo by my name: couldn't reach the website ({})", e.toString());
               }
            },
            "Astra badge"
         );
         t.setDaemon(true);
         t.start();
      }
   }

   /**
    * Signs "medc-badge|uuid|time|action" with the chat key Mojang gave this account, so the backend
    * can tell the request really comes from that player. Null when the account has no key (offline).
    * Blocks for up to five seconds: call it off the render thread.
    */
   static JsonObject proof(String uuid, String action) {
      try {
         Optional<ProfileKeyPair> keys = Minecraft.getInstance().getProfileKeyPairManager().prepareKeyPair().get(5L, TimeUnit.SECONDS);
         if (keys.isEmpty()) {
            return null;
         }

         Data data = keys.get().publicKey().data();
         // "medc-badge" is the protocol name the backend checks (proof_ok); the 1.40 rename to "astra-badge" made
         // every signed request fail with "Mojang signature didn't check out" on a backend that can verify signatures.
         String payload = "medc-badge|" + uuid + "|" + System.currentTimeMillis() + "|" + action;
         Signature sig = Signature.getInstance("SHA256withRSA");
         sig.initSign(keys.get().privateKey());
         sig.update(payload.getBytes(StandardCharsets.UTF_8));
         Encoder enc = Base64.getEncoder();
         JsonObject proof = new JsonObject();
         proof.addProperty("payload", payload);
         proof.addProperty("expiresAt", data.expiresAt().toEpochMilli());
         proof.addProperty("publicKey", enc.encodeToString(data.key().getEncoded()));
         proof.addProperty("keySignature", enc.encodeToString(data.keySignature()));
         proof.addProperty("signature", enc.encodeToString(sig.sign()));
         return proof;
      } catch (Exception e) {
         return null;
      }
   }

   private record Known(boolean has, boolean vip, boolean admin, boolean media, boolean owner, long at) {
   }

   private static Set<String> strings(JsonObject res, String key) {
      Set<String> out = new HashSet<>();
      if (res.has(key) && res.get(key).isJsonArray()) {
         for (JsonElement e : res.getAsJsonArray(key)) {
            out.add(e.getAsString());
         }
      }

      return out;
   }

   /** Media role of another player (backend 1.36+; your own comes from Vip). */
   public static boolean media(UUID id) {
      Badges.Known k = id == null ? null : KNOWN.get(id);
      return k != null && k.media;
   }

   /** Owner role of another player (your own comes from Vip). */
   public static boolean owner(UUID id) {
      Badges.Known k = id == null ? null : KNOWN.get(id);
      return k != null && k.owner;
   }
}
