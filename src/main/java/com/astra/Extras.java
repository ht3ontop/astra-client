package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Per-player extras that go through the backend next to the cosmetics: the skin your mini figure
 * wears (any Minecraft name) and, for VIPs, the Spotify song you're listening to, shown under your
 * nametag for everyone with astra. Also builds the styled VIP nametags.
 */
public final class Extras {
   private static final Map<UUID, JsonObject> OTHERS = new ConcurrentHashMap<>();
   private static String miniSkin = "";
   private static boolean shareSong = true;
   private static boolean showSongs = true;
   private static float overlaySpeed = 1.0F;
   private static int overlayOpacity = 100;
   private static String tagAnim = "none";
   private static String holoText = "";
   private static String petHead = "";
   private static float petSpeed = 1.0F;
   private static float petSize = 1.0F;
   /** How big your wings are (on top of the wings' own size), for everybody who sees you. */
   private static float wingSize = 1.0F;
   /** Sidekick: the animal walking next to you ("" = none), see Sidekicks. */
   private static String sidekick = "";
   /** The name over your sidekick (everyone with Astra sees it). */
   private static String sidekickName = "";
   private static final Map<String, String> TINTS = new ConcurrentHashMap<>();
   private static boolean trailParticles = true;
   private static String creator = "";
   private static boolean loaded;
   private static String lastSongKey = "";
   private static long lastSongSent;
   private static boolean songSent;
   private static long lastTick;

   private Extras() {
   }

   private static Path file() {
      return Accounts.dataFile("extras.json");
   }

   /** Another account is signed in: back to the defaults, then this account's own file. */
   public static synchronized void reloadForAccount() {
      miniSkin = "";
      shareSong = true;
      showSongs = true;
      overlaySpeed = 1.0F;
      overlayOpacity = 100;
      tagAnim = "none";
      petHead = "";
      petSpeed = 1.0F;
      petSize = 1.0F;
      wingSize = 1.0F;
      sidekick = "";
      sidekickName = "";
      trailParticles = true;
      creator = "";
      creatorHead = "";
      creatorIcon = "";
      TINTS.clear();
      loaded = false;
      load();
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
            miniSkin = o.has("mini_skin") ? o.get("mini_skin").getAsString() : "";
            shareSong = !o.has("share_song") || o.get("share_song").getAsBoolean();
            showSongs = !o.has("show_songs") || o.get("show_songs").getAsBoolean();
            overlaySpeed = o.has("overlay_speed") ? o.get("overlay_speed").getAsFloat() : 1.0F;
            overlayOpacity = o.has("overlay_opacity") ? o.get("overlay_opacity").getAsInt() : 100;
            tagAnim = o.has("tag_anim") ? o.get("tag_anim").getAsString() : "none";
            holoText = o.has("holo") ? o.get("holo").getAsString() : "";
            petHead = o.has("pet_head") ? o.get("pet_head").getAsString() : "";
            petSpeed = o.has("pet_speed") ? o.get("pet_speed").getAsFloat() : 1.0F;
            petSize = o.has("pet_size") ? o.get("pet_size").getAsFloat() : 1.0F;
            wingSize = o.has("wing_size") ? Math.max(0.3F, Math.min(1.5F, o.get("wing_size").getAsFloat())) : 1.0F;
            sidekick = o.has("sidekick") ? o.get("sidekick").getAsString() : "";
            sidekickName = o.has("sidekick_name") ? o.get("sidekick_name").getAsString() : "";
            trailParticles = !o.has("trail_particles") || o.get("trail_particles").getAsBoolean();
            creator = o.has("creator") ? o.get("creator").getAsString() : "";
            creatorHead = o.has("creator_head") ? o.get("creator_head").getAsString() : "";
            if (o.has("tint") && o.get("tint").isJsonObject()) {
               for (var en : o.getAsJsonObject("tint").entrySet()) {
                  TINTS.put(en.getKey(), en.getValue().getAsString());
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read extras.json: {}", e.toString());
      }
   }

   private static void save() {
      JsonObject o = new JsonObject();
      o.addProperty("mini_skin", miniSkin);
      o.addProperty("share_song", shareSong);
      o.addProperty("show_songs", showSongs);
      o.addProperty("overlay_speed", overlaySpeed);
      o.addProperty("overlay_opacity", overlayOpacity);
      o.addProperty("tag_anim", tagAnim);
      o.addProperty("holo", holoText);
      o.addProperty("pet_head", petHead);
      o.addProperty("pet_speed", petSpeed);
      o.addProperty("pet_size", petSize);
      o.addProperty("wing_size", wingSize);
      o.addProperty("sidekick", sidekick);
      o.addProperty("sidekick_name", sidekickName);
      o.addProperty("trail_particles", trailParticles);
      o.addProperty("creator", creator);
      o.addProperty("creator_head", creatorHead);
      JsonObject tints = new JsonObject();
      TINTS.forEach(tints::addProperty);
      o.add("tint", tints);
      try {
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save extras.json: {}", e.toString());
      }
   }

   public static String miniSkin() {
      load();
      return miniSkin;
   }

   public static void setMiniSkin(String name) {
      load();
      miniSkin = name == null ? "" : name.trim();
      save();
      JsonObject b = new JsonObject();
      b.addProperty("mini_skin", miniSkin);
      post(b);
   }

   public static boolean shareSong() {
      load();
      return shareSong;
   }

   public static void setShareSong(boolean on) {
      load();
      shareSong = on;
      save();
      lastSongKey = "";
   }

   public static boolean showSongs() {
      load();
      return showSongs;
   }

   public static void setShowSongs(boolean on) {
      load();
      showSongs = on;
      save();
   }

   private static String studioSent = null;
   private static long studioAt = 0L;

   /**
    * The newer cosmetics and pets you wear (wings, hats, companions...) go to the Astra server too, so every
    * Astra player sees them. Sent when they change (checked every 3 s) and again every 10 minutes.
    */
   private static void shareStudio(long now) {
      if (now - studioAt < 3000L || Minecraft.getInstance().getUser().getProfileId() == null) {
         return;
      }

      String look;
      try {
         look = com.astra.studio.online.OnlineCosmetics.ownLook().toString();
      } catch (RuntimeException e) {
         return;
      }

      if (!look.equals(studioSent) || now - studioAt > 600000L) {
         studioSent = look;
         JsonObject b = new JsonObject();
         b.add("studio", com.google.gson.JsonParser.parseString(look));
         post(b);
      }

      studioAt = now;
   }

   /** From the backend (lookup or live feed). */
   public static void set(UUID id, JsonObject extra) {
      com.astra.studio.online.OnlineCosmetics.fromAstra(id,
         extra != null && extra.has("studio") && extra.get("studio").isJsonObject() ? extra.getAsJsonObject("studio") : null);
      if (extra == null) {
         OTHERS.remove(id);
      } else {
         OTHERS.put(id, extra);
      }
   }

   /** The skin name a player's mini figure wears ("" = their own skin). */
   public static String miniSkinOf(UUID id) {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      if (id.equals(me)) {
         return miniSkin();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("mini_skin") ? o.get("mini_skin").getAsString() : "";
   }

   // --- Spotify under the nametag -----------------------------------------------------------------

   /** Called every client tick: sends your song (VIP + sharing on) when it changes, and every 15 s. */
   public static void tick() {
      long now = System.currentTimeMillis();
      if (now - lastTick < 1000L) {
         return;
      }

      lastTick = now;
      load();
      shareStudio(now);
      if (shareSong && Vip.active()) {
         SpotifyWatcher.start();
      }

      SpotifyWatcher.Track t = shareSong && Vip.active() ? SpotifyWatcher.track() : null;
      String key = t == null ? "" : t.key() + "|" + t.playing();
      if (t == null) {
         if (songSent) {
            JsonObject b = new JsonObject();
            b.add("song", com.google.gson.JsonNull.INSTANCE);
            post(b);
            songSent = false;
         }

         lastSongKey = "";
         return;
      }

      if (!key.equals(lastSongKey) || now - lastSongSent > 15000L) {
         lastSongKey = key;
         lastSongSent = now;
         JsonObject s = new JsonObject();
         s.addProperty("title", t.title());
         s.addProperty("artist", t.artist());
         s.addProperty("pos", SpotifyWatcher.positionSeconds());
         s.addProperty("len", t.lengthSeconds());
         s.addProperty("playing", t.playing());
         JsonObject b = new JsonObject();
         b.add("song", s);
         post(b);
         songSent = true;
      }
   }


   // --- skin overlay speed / opacity, nametag animation (synced through the backend) --------------

   public static final String[] TAG_ANIMS = {"none", "pulse", "bounce", "shake", "sway", "float", "spin", "heartbeat", "wave"};

   public static float overlaySpeed() {
      load();
      return overlaySpeed;
   }

   public static int overlayOpacity() {
      load();
      return overlayOpacity;
   }

   public static String tagAnim() {
      load();
      return tagAnim;
   }

   public static void setOverlay(float speed, int opacity) {
      load();
      overlaySpeed = Math.max(0.0F, Math.min(5.0F, speed));
      overlayOpacity = Math.max(5, Math.min(100, opacity));
      save();
      JsonObject b = new JsonObject();
      b.addProperty("overlay_speed", overlaySpeed);
      b.addProperty("overlay_opacity", overlayOpacity);
      post(b);
   }

   public static String petHead() {
      load();
      return petHead;
   }

   public static float petSpeed() {
      load();
      return petSpeed;
   }

   public static float petSize() {
      load();
      return petSize;
   }

   public static float wingSize() {
      load();
      return wingSize;
   }

   /** While the slider moves: just your own screen (it is sent when the screen closes). */
   public static void setWingSizeLocal(float size) {
      load();
      wingSize = Math.max(0.3F, Math.min(1.5F, size));
   }

   public static void setWingSize(float size) {
      load();
      wingSize = Math.max(0.3F, Math.min(1.5F, size));
      save();
      JsonObject b = new JsonObject();
      b.addProperty("wing_size", wingSize);
      post(b);
   }

   public static float wingSizeOf(UUID id) {
      if (id == null) {
         return 1.0F;
      }

      if (isMe(id)) {
         return wingSize();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("wing_size") ? Math.max(0.3F, Math.min(1.5F, o.get("wing_size").getAsFloat())) : 1.0F;
   }

   /** Pet settings: whose head the head pet shows, how fast and how big pets are. */
   public static void setPet(String head, float speed, float size) {
      load();
      petHead = head == null ? "" : head.trim();
      petSpeed = Math.max(0.2F, Math.min(3.0F, speed));
      petSize = Math.max(0.5F, Math.min(2.0F, size));
      save();
      JsonObject b = new JsonObject();
      b.addProperty("pet_head", petHead);
      b.addProperty("pet_speed", petSpeed);
      b.addProperty("pet_size", petSize);
      post(b);
   }

   // --- colour for every cosmetic -------------------------------------------------------------------

   /** Your colour for a cosmetic kind ("rrggbb"), or "" for its own colours. */
   public static String tint(String kind) {
      load();
      return TINTS.getOrDefault(kind, "");
   }

   public static void setTint(String kind, String hex) {
      load();
      if (hex == null || hex.isEmpty()) {
         TINTS.remove(kind);
      } else {
         TINTS.put(kind, hex);
      }

      save();
      JsonObject t = new JsonObject();
      TINTS.forEach(t::addProperty);
      JsonObject b = new JsonObject();
      b.add("tint", t);
      post(b);
   }

   /** A player's colour for a kind as 0xRRGGBB, or -1 for the cosmetic's own colours. */
   public static int tintOf(UUID id, String kind) {
      String hex;
      if (isMe(id)) {
         hex = tint(kind);
      } else {
         JsonObject o = OTHERS.get(id);
         hex = o != null && o.has("tint") && o.get("tint").isJsonObject() && o.getAsJsonObject("tint").has(kind)
            ? o.getAsJsonObject("tint").get(kind).getAsString() : "";
      }

      try {
         return hex.isEmpty() ? -1 : Integer.parseInt(hex, 16) & 0xFFFFFF;
      } catch (NumberFormatException e) {
         return -1;
      }
   }

   /** Keeps a colour's brightness but gives it the tint's hue (white turns pastel, dark stays dark). */
   public static int colorize(int argb, int tint) {
      if (tint < 0) {
         return argb;
      }

      float[] hsb = java.awt.Color.RGBtoHSB(argb >> 16 & 255, argb >> 8 & 255, argb & 255, null);
      float[] t = java.awt.Color.RGBtoHSB(tint >> 16 & 255, tint >> 8 & 255, tint & 255, null);
      float sat = t[1] * (0.35F + 0.65F * hsb[1]);
      float bri = t[1] < 0.1F ? hsb[2] * (0.4F + 0.6F * t[2]) : hsb[2];
      return argb & 0xFF000000 | java.awt.Color.HSBtoRGB(t[0], sat, bri) & 0xFFFFFF;
   }

   // --- trail particles (only on this PC) -----------------------------------------------------------

   public static boolean trailParticles() {
      load();
      return trailParticles;
   }

   public static void setTrailParticles(boolean on) {
      load();
      trailParticles = on;
      save();
   }

   // --- creator codes ----------------------------------------------------------------------------------

   // Which codes exist is only known to the backend (the admin panel adds them); the client just
   // asks whether a code is real and gets back the creator's Minecraft name for the head icon.
   private static String creatorHead = "";

   public static String creator() {
      load();
      return creator;
   }

   /** Minecraft name of your creator (their head is your icon), or "". */
   public static String creatorHead() {
      load();
      return creatorHead;
   }

   /** Sets your creator code; `done` gets null when the backend accepted it, else the reason. */
   public static void setCreator(String code, java.util.function.Consumer<String> done) {
      load();
      String c = code == null ? "" : code.trim().toLowerCase();
      if (!c.isEmpty() && !c.matches("[a-z0-9_]{1,24}")) {
         done.accept("Unknown creator code");
         return;
      }

      UUID me = Minecraft.getInstance().getUser().getProfileId();
      JsonObject body = new JsonObject();
      body.addProperty("uuid", me == null ? "" : me.toString());
      body.addProperty("secret", Stats.badgeSecret());
      body.addProperty("creator", c);
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/profile/extra"))
         .timeout(Duration.ofSeconds(10L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).whenComplete((r, e) -> Minecraft.getInstance().execute(() -> {
         if (e != null || r == null) {
            done.accept("Can't reach the Astra website");
            return;
         }

         if (r.statusCode() != 200) {
            done.accept("Unknown creator code");
            return;
         }

         String head = "";
         try {
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            head = o.has("creator_head") ? o.get("creator_head").getAsString() : "";
            creatorIcon = o.has("creator_icon") ? o.get("creator_icon").getAsString() : "";
         } catch (Exception ignored) {
         }

         creator = c;
         creatorHead = c.isEmpty() ? "" : head;
         save();
         done.accept(null);
      }));
   }

   /** Gametest: a creator without asking the backend. */
   public static void creatorForTest(String code, String head) {
      load();
      creator = code;
      creatorHead = head;
   }

   private static String creatorIcon = "";

   /** The own icon of a player's creator (uploaded in the admin panel), or "" for their head. */
   public static String creatorIconOf(UUID id) {
      if (isMe(id)) {
         return creator().isEmpty() ? "" : creatorIcon;
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("creator_icon") ? o.get("creator_icon").getAsString() : "";
   }

   /** Minecraft name of the creator a player supports (their head replaces the Astra icon), or "". */
   private static final java.util.regex.Pattern NAME = java.util.regex.Pattern.compile("[A-Za-z0-9_]{1,16}");

   public static String creatorHeadOf(UUID id) {
      if (isMe(id)) {
         return creator().isEmpty() ? "" : creatorHead();
      }

      JsonObject o = OTHERS.get(id);
      String h = o != null && o.has("creator_head") ? o.get("creator_head").getAsString() : "";
      return NAME.matcher(h).matches() ? h : "";
   }

   public static String sidekick() {
      load();
      return sidekick;
   }

   /** Your sidekick (everyone with Astra sees it walk next to you). */
   public static void setSidekick(String kind) {
      load();
      sidekick = kind == null ? "" : kind;
      save();
      JsonObject b = new JsonObject();
      b.addProperty("sidekick", sidekick);
      post(b);
   }

   public static String sidekickName() {
      load();
      return sidekickName;
   }

   /** Names your sidekick: letters, numbers, spaces and a few signs, at most 24 characters. */
   public static void setSidekickName(String name) {
      load();
      String clean = name == null ? "" : name.replaceAll("[^A-Za-z0-9 _.'!?&äöüÄÖÜß-]", "").trim();
      sidekickName = clean.length() > 24 ? clean.substring(0, 24).trim() : clean;
      save();
      JsonObject b = new JsonObject();
      b.addProperty("sidekick_name", sidekickName);
      post(b);
   }

   public static String sidekickNameOf(UUID id) {
      if (isMe(id)) {
         return sidekickName();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("sidekick_name") ? o.get("sidekick_name").getAsString() : "";
   }

   public static String sidekickOf(UUID id) {
      if (isMe(id)) {
         return sidekick();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("sidekick") ? o.get("sidekick").getAsString() : "";
   }

   public static String petHeadOf(UUID id) {
      if (isMe(id)) {
         return petHead();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("pet_head") ? o.get("pet_head").getAsString() : "";
   }

   public static float petSpeedOf(UUID id) {
      if (isMe(id)) {
         return petSpeed();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("pet_speed") ? o.get("pet_speed").getAsFloat() : 1.0F;
   }

   public static float petSizeOf(UUID id) {
      if (isMe(id)) {
         return petSize();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("pet_size") ? o.get("pet_size").getAsFloat() : 1.0F;
   }

   public static void setTagAnim(String anim) {
      load();
      tagAnim = anim == null ? "none" : anim;
      save();
      JsonObject b = new JsonObject();
      b.addProperty("tag_anim", tagAnim);
      post(b);
   }

   /** Your own hologram text (Media and up), "" = none. */
   public static String holoText() {
      load();
      return holoText;
   }

   public static void setHoloText(String text) {
      load();
      holoText = text == null ? "" : text.replaceAll("[\\p{Cntrl}§]", "").trim();
      if (holoText.length() > 40) {
         holoText = holoText.substring(0, 40);
      }

      save();
      JsonObject b = new JsonObject();
      b.addProperty("holo", holoText);
      post(b);
   }

   /** The hologram text above a player's nametag, or "" (yours needs the Media rank; others come from the server). */
   public static String holoOf(UUID id) {
      if (isMe(id)) {
         return Ranks.media("Hologram Text") ? holoText() : "";
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("holo") ? o.get("holo").getAsString() : "";
   }

   private static boolean isMe(UUID id) {
      return Cosmetics.isMe(id);
   }

   public static float overlaySpeedOf(UUID id) {
      if (isMe(id)) {
         return overlaySpeed();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("overlay_speed") ? o.get("overlay_speed").getAsFloat() : 1.0F;
   }

   public static int overlayOpacityOf(UUID id) {
      if (isMe(id)) {
         return overlayOpacity();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("overlay_opacity") ? o.get("overlay_opacity").getAsInt() : 100;
   }

   public static String tagAnimOf(UUID id) {
      if (isMe(id)) {
         return tagAnim();
      }

      JsonObject o = OTHERS.get(id);
      return o != null && o.has("tag_anim") ? o.get("tag_anim").getAsString() : "none";
   }

   /** A song as shown in the frame under a nametag. */
   public record Song(String title, String artist, double pos, double len, boolean playing) {
   }

   /** Gametest hook: pretend this is playing for you. */
   public static volatile Song testSong;

   /** What a player is listening to right now (VIP, shared), or null. */
   public static Song song(UUID id) {
      if (!showSongs()) {
         return null;
      }

      if (isMe(id) && testSong != null) {
         return testSong;
      }

      if (isMe(id)) {
         SpotifyWatcher.Track t = shareSong && Vip.active() ? SpotifyWatcher.track() : null;
         return t == null ? null : new Song(t.title(), t.artist(), SpotifyWatcher.positionSeconds(), t.lengthSeconds(), t.playing());
      }

      JsonObject o = OTHERS.get(id);
      if (o == null || !o.has("song") || !o.get("song").isJsonObject() || !Badges.vip(id)) {
         return null;
      }

      JsonObject s = o.getAsJsonObject("song");
      double len = s.get("len").getAsDouble();
      boolean playing = !s.has("playing") || s.get("playing").getAsBoolean();
      // The backend stamped when the position was read; count on from there.
      double at = s.get("at").getAsDouble();
      double pos = s.get("pos").getAsDouble() + (playing ? Math.max(0.0, System.currentTimeMillis() / 1000.0 - at) : 0.0);
      if (len > 0) {
         pos = Math.min(pos, len);
      }

      return new Song(s.get("title").getAsString(), s.get("artist").getAsString(), pos, len, playing);
   }

   static String cut(String s, int n) {
      return s.length() <= n ? s : s.substring(0, n - 1) + "…";
   }

   // --- styled VIP nametags -----------------------------------------------------------------------

   public static final String[] STYLES = {"rainbow", "gradient", "metallic", "fire", "ocean", "toxic", "gold", "shimmer", "chromatic", "blinking", "fade", "glowing", "aurora", "candy", "lava", "frost", "galaxy", "sunset"};

   /** Re-colours a nametag letter by letter (animated) for the given style. */
   public static Component styled(Component name, String style, boolean bold) {
      String s = name.getString();
      if (s.isEmpty()) {
         return name;
      }

      double t = System.currentTimeMillis() / 1000.0;
      MutableComponent out = Component.literal("");
      int n = s.length();
      for (int i = 0; i < n; i++) {
         double f = n <= 1 ? 0.0 : i / (double)(n - 1);
         int c = colour(style, f, i, t);
         Style st = Style.EMPTY.withColor(c & 0xFFFFFF).withBold(bold || style.equals("glowing"));
         out.append(Component.literal(String.valueOf(s.charAt(i))).setStyle(st));
      }

      return out;
   }

   /** The VIP nametag style a player wears ({style, "bold"/""}), or null. */
   private static String[] nametagStyle(java.util.UUID id) {
      if (id == null || !Badges.vip(id)) {
         return null;
      }

      Cosmetics.Cosmetic tag = Cosmetics.worn(id, "nametag");
      if (tag == null || !tag.data().has("style")) {
         return null;
      }

      return new String[]{tag.data().get("style").getAsString(), tag.data().has("bold") && tag.data().get("bold").getAsBoolean() ? "bold" : ""};
   }

   /** Finds name as a whole word in the text (first time), -1 if it isn't there. */
   public static int findName(String flat, String name) {
      int i = -1;
      while ((i = flat.indexOf(name, i + 1)) >= 0) {
         boolean before = i == 0 || !Character.isLetterOrDigit(flat.charAt(i - 1)) && flat.charAt(i - 1) != '_';
         int end = i + name.length();
         boolean after = end >= flat.length() || !Character.isLetterOrDigit(flat.charAt(end)) && flat.charAt(end) != '_';
         if (before && after) {
            return i;
         }
      }

      return -1;
   }

   /**
    * The tab list / chat version of the VIP nametag: only the letters of the name (at index at, len
    * long) get the style's colours; ranks, prefixes and the server's colours around it stay.
    */
   public static Component styleNameIn(Component msg, java.util.UUID id, int at, int len) {
      String[] st = nametagStyle(id);
      if (msg == null || st == null || at < 0 || len <= 0) {
         return msg;
      }

      java.util.List<Style> styles = new java.util.ArrayList<>();
      java.util.List<String> parts = new java.util.ArrayList<>();
      msg.visit((style, text) -> {
         styles.add(style);
         parts.add(text);
         return java.util.Optional.empty();
      }, Style.EMPTY);
      double t = System.currentTimeMillis() / 1000.0;
      boolean bold = !st[1].isEmpty() || st[0].equals("glowing");
      MutableComponent out = Component.literal("");
      int pos = 0;
      for (int k = 0; k < parts.size(); k++) {
         String p = parts.get(k);
         int from = Math.max(at, pos);
         int to = Math.min(at + len, pos + p.length());
         if (from >= to) {
            out.append(Component.literal(p).setStyle(styles.get(k)));
         } else {
            if (from > pos) {
               out.append(Component.literal(p.substring(0, from - pos)).setStyle(styles.get(k)));
            }

            for (int c = from; c < to; c++) {
               int i = c - at;
               double f = len <= 1 ? 0.0 : i / (double)(len - 1);
               Style cs = styles.get(k).withColor(colour(st[0], f, i, t) & 0xFFFFFF).withBold(bold || styles.get(k).isBold());
               out.append(Component.literal(String.valueOf(p.charAt(c - pos))).setStyle(cs));
            }

            if (to < pos + p.length()) {
               out.append(Component.literal(p.substring(to - pos)).setStyle(styles.get(k)));
            }
         }

         pos += p.length();
      }

      return out;
   }

   /** Tab list: styles the player's own name inside whatever the server shows there. */
   public static Component styleNameIn(Component msg, java.util.UUID id, String name) {
      if (msg == null || name == null || nametagStyle(id) == null) {
         return msg;
      }

      return styleNameIn(msg, id, findName(msg.getString(), name), name.length());
   }

   private static int colour(String style, double f, int i, double t) {
      switch (style) {
         case "rainbow":
            return hsv((f * 0.6 + t * 0.35) % 1.0, 0.75, 1.0);
         case "gradient":
            return mix(0xFF4FD8, 0x7A5CFF, 0.5 + 0.5 * Math.sin(f * Math.PI * 2 - t * 2.0));
         case "metallic": {
            double shine = Math.max(0.0, 1.0 - Math.abs(f - ((t * 0.6) % 1.6 - 0.3)) * 5.0);
            return mix(mix(0x8C96A8, 0xD9E0EA, f), 0xFFFFFF, shine);
         }
         case "fire":
            return mix(0xFF3A00, 0xFFD23F, 0.5 + 0.5 * Math.sin(i * 1.7 + t * 9.0) * Math.cos(i * 0.9 - t * 5.0));
         case "ocean":
            return mix(0x0E6BA8, 0x7FE7FF, 0.5 + 0.5 * Math.sin(f * 6.0 - t * 3.0));
         case "toxic":
            return mix(0x39FF14, 0x0B7A3B, 0.5 + 0.5 * Math.sin(i * 2.1 + t * 6.0));
         case "gold":
            return mix(0xB8860B, 0xFFE680, 0.5 + 0.5 * Math.sin(f * 4.0 - t * 2.5));
         case "shimmer": {
            double shine = Math.max(0.0, 1.0 - Math.abs(f - ((t * 0.8) % 1.8 - 0.4)) * 4.0);
            return mix(0xC9C9C9, 0xFFFFFF, shine);
         }
         case "chromatic":
            return hsv((t * 0.5 + i * 0.04) % 1.0, 0.55, 1.0);
         case "blinking":
            return (long)(t * 2.0) % 2 == 0 ? 0xFFFFFF : 0x555555;
         case "fade":
            return mix(0x222222, 0xFFFFFF, 0.5 + 0.5 * Math.sin(t * 2.0 - f * 3.0));
         case "glowing":
            return mix(0xFFF6B0, 0xFFFFFF, 0.5 + 0.5 * Math.sin(t * 4.0));
         case "aurora":
            return mix(mix(0x3DFFA8, 0x2AD7FF, 0.5 + 0.5 * Math.sin(f * 5.0 - t * 1.6)), 0xB06CFF, 0.5 + 0.5 * Math.sin(f * 3.0 + t * 1.1) - 0.3);
         case "candy":
            return ((i + (long)(t * 4.0)) % 2 == 0) ? 0xE8243C : 0xFFF4F0;
         case "lava": {
            double glow = 0.5 + 0.5 * Math.sin(i * 1.3 - t * 3.0) * Math.sin(i * 0.7 + t * 1.7);
            return mix(0x7A1004, 0xFF9A1E, glow * glow);
         }
         case "frost": {
            double shine = Math.max(0.0, 1.0 - Math.abs(f - ((t * 0.5) % 1.6 - 0.3)) * 5.0);
            return mix(mix(0x7FDBFF, 0xCFF2FF, f), 0xFFFFFF, shine);
         }
         case "galaxy": {
            double twinkle = Math.max(0.0, Math.sin(i * 12.9898 + t * 5.0) * 43758.5453 % 1.0 - 0.85) * 6.0;
            return mix(mix(0x3A1C8C, 0xC04AFF, 0.5 + 0.5 * Math.sin(f * 4.0 - t * 1.5)), 0xFFFFFF, twinkle);
         }
         case "sunset":
            return mix(mix(0xFF5E62, 0xFF9966, f), 0xFFD86F, 0.5 + 0.5 * Math.sin(f * 3.0 - t * 2.0) - 0.2);
         default:
            return 0xFFFFFF;
      }
   }

   private static int mix(int a, int b, double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * t);
      return r << 16 | g << 8 | bl;
   }

   private static int hsv(double h, double s, double v) {
      return java.awt.Color.HSBtoRGB((float)h, (float)s, (float)v) & 0xFFFFFF;
   }

   // --- backend -------------------------------------------------------------------------------------

   private static void post(JsonObject extra) {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      if (me == null) {
         return;
      }

      JsonObject body = new JsonObject();
      body.addProperty("uuid", me.toString());
      body.addProperty("secret", Stats.badgeSecret());
      extra.entrySet().forEach(e -> body.add(e.getKey(), e.getValue()));
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/profile/extra"))
         .timeout(Duration.ofSeconds(10L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).exceptionally(x -> null);
   }
}
