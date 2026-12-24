package com.astra;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Emotes everyone with astra sees and hears: Griddy, Twerk, Shout and Squad Kick. Each
 * has its own beat (made from Minecraft's note block and other game sounds — no music from other
 * games) and particle effects, played by every client at the dancing player. Shout and Squad Kick
 * are group emotes: look at someone doing one and press G to join in (up to 5 together).
 */
public final class Emotes {
   /**
    * seconds: how long it runs (looping ones run until stopped); bpm: tempo of its beat;
    * canMove: walking doesn't stop it (only a left click does); joinable: others can join with G.
    */
   public record Emote(String id, String name, float seconds, float bpm, boolean canMove, boolean joinable) {
   }

   public static final List<Emote> ALL = withFiles(List.of(
      new Emote("squadkick", "Squad Kick", 20.0F, 132.0F, false, true),
      new Emote("pray", "Pray", 30.0F, 60.0F, false, false),
      new Emote("chill", "Chilling", 60.0F, 70.0F, false, false),
      new Emote("storytime", "Storytime", 12.0F, 90.0F, false, false),
      new Emote("floss", "Floss", 12.0F, 120.0F, false, true),
      new Emote("orangejustice", "Orange Justice", 12.0F, 110.0F, false, true),
      new Emote("clubpenguin", "Club Penguin", 10.0F, 120.0F, false, true),
      new Emote("kazotsky", "Kazotsky Kick", 12.0F, 128.0F, false, true),
      new Emote("takethel", "Take the L", 8.0F, 120.0F, false, false),
      new Emote("narutorun", "Naruto Run", 60.0F, 160.0F, true, false),
      new Emote("deepbow", "Deep Bow", 4.0F, 60.0F, false, false),
      new Emote("hug", "Hug", 3.6F, 60.0F, false, false),
      new Emote("payrespects", "Pay Respects", 5.0F, 60.0F, false, true),
      new Emote("shrug", "Shrug", 2.4F, 60.0F, false, false),
      new Emote("headbang", "Headbang", 12.0F, 140.0F, false, true),
      new Emote("zombie", "Zombie", 30.0F, 70.0F, true, false),
      new Emote("tpose", "T-Pose", 10.0F, 60.0F, false, false),
      new Emote("robot", "Robot", 12.0F, 110.0F, false, false),
      // Troll emotes: you turn into something else for a moment.
      new Emote("bighead", "Big Head", 8.0F, 120.0F, true, false),
      // Body-changing emotes (EmotesExtra): your skin, another build.
      new Emote("golem", "Iron Golem", 12.0F, 60.0F, false, false),
      new Emote("minime", "Mini Me", 10.0F, 150.0F, false, false),
      new Emote("melt", "Melt", 6.0F, 60.0F, false, false),
      new Emote("noodle", "Noodle Arms", 10.0F, 60.0F, false, false),
      new Emote("helicopter", "Helicopter", 8.0F, 60.0F, false, false),
      new Emote("zen", "Zen Float", 30.0F, 60.0F, false, false),
      new Emote("chicken", "Chicken Dance", 12.0F, 120.0F, false, true),
      new Emote("airguitar", "Air Guitar", 12.0F, 130.0F, false, true),
      // Silly ones (1.37.3).
      new Emote("jellylegs", "Jelly Legs", 10.0F, 120.0F, false, false),
      new Emote("tpanic", "T-Pose Panic", 8.0F, 160.0F, false, false),
      new Emote("balloon", "Balloon Head", 12.0F, 60.0F, false, false),
      new Emote("owlhead", "Owl Head", 10.0F, 60.0F, false, false),
      new Emote("windmill", "Windmill", 10.0F, 140.0F, false, true),
      new Emote("stilts", "Stilts", 12.0F, 80.0F, false, false),
      new Emote("dabspam", "Dab Spam", 8.0F, 150.0F, false, true),
      new Emote("sneeze", "Sneeze", 9.6F, 60.0F, false, false)
   ));

   /** The built-in emotes plus the ones made in Blockbench (assets/astra/emotes, see EmoteFiles). */
   private static List<Emote> withFiles(List<Emote> base) {
      List<Emote> all = new java.util.ArrayList<>(base);
      for (Emote f : EmoteFiles.emotes()) {
         // a file emote with a built-in's id replaces it in its place (Floss, Take the L remade in 1.46)
         int at = -1;
         for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id.equals(f.id)) {
               at = i;
            }
         }

         if (at >= 0) {
            all.set(at, f);
         } else {
            all.add(f);
         }
      }

      return List.copyOf(all);
   }
   /** How many emotes fit on the wheel (key B). */
   public static final int SLOTS = 8;
   public static final int GROUP_MAX = 5;
   private static String[] slots;

   private static final class Playing {
      final Emote emote;
      final long start;
      final long serverAt;
      double lastBeat = -1.0;
      /** Your own sound for this emote while it plays (looped until the emote ends). */
      net.minecraft.client.resources.sounds.SoundInstance song;

      Playing(Emote emote, long start, long serverAt) {
         this.emote = emote;
         this.start = start;
         this.serverAt = serverAt;
      }

      float seconds(long now) {
         return (now - this.start) / 1000.0F;
      }
   }

   private static final Map<UUID, Playing> PLAYING = new ConcurrentHashMap<>();
   /** Which player each render state belongs to this frame (filled in HatMixin). */
   public static final Map<Object, UUID> STATE_OWNER = new WeakHashMap<>();
   private static CameraType perspectiveBefore;
   private static Vec3 startPos;
   private static boolean attackWasDown;

   private Emotes() {
   }

   // --- wheel ---------------------------------------------------------------------------------

   private static java.nio.file.Path slotsFile() {
      return Accounts.dataFile("emotes.json");
   }

   /** Another account is signed in: its own wheel is read next time. */
   public static synchronized void reloadForAccount() {
      slots = null;
   }

   /** The wheel has this many pages of SLOTS emotes (scroll or arrow keys on the wheel). */
   public static final int PAGES = 10;

   /** "Shocie" has every emote, all of them on the wheel (with as many pages as that needs). */
   public static boolean everything() {
      net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
      return mc.getUser() != null && "Shocie".equalsIgnoreCase(mc.getUser().getName());
   }

   /** Pages of this account's wheel. */
   public static int pages() {
      return everything() ? Math.max(PAGES, (ALL.size() + SLOTS - 1) / SLOTS) : PAGES;
   }

   private static synchronized void loadSlots() {
      if (slots != null) {
         return;
      }

      int total = SLOTS * pages();
      slots = new String[total];
      String[] saved = null;
      try {
         if (java.nio.file.Files.isRegularFile(slotsFile())) {
            com.google.gson.JsonArray a = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(slotsFile())).getAsJsonArray();
            saved = new String[total];
            boolean any = false;
            for (int i = 0; i < total && i < a.size(); i++) {
               saved[i] = a.get(i).isJsonNull() ? null : a.get(i).getAsString();
               any |= saved[i] != null && byId(saved[i]) != null;
            }

            // Wheels saved with the old emotes start over with the new ones.
            if (!any) {
               saved = null;
            } else if (a.size() <= SLOTS) {
               // A wheel from before pages: its 8 stay on page 1, the other emotes fill the next pages.
               fillRest(saved, SLOTS);
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read emotes.json: {}", e.toString());
         saved = null;
      }

      if (saved == null) {
         fillRest(slots, 0);
      } else {
         slots = saved;
      }

      if (everything()) {
         // every emote that isn't on the wheel yet goes into the free slots
         fillRest(slots, 0);
      }
   }

   /** Puts every emote that isn't on the wheel yet into the free slots from index from on. */
   private static void fillRest(String[] into, int from) {
      java.util.Set<String> on = new java.util.HashSet<>();
      for (String id : into) {
         if (id != null) {
            on.add(id);
         }
      }

      int k = from;
      for (Emote e : ALL) {
         if (on.contains(e.id)) {
            continue;
         }

         while (k < into.length && into[k] != null) {
            k++;
         }

         if (k >= into.length) {
            return;
         }

         into[k++] = e.id;
      }
   }

   /** The emotes on page 0 of your wheel. */
   public static Emote[] wheel() {
      return wheel(0);
   }

   /** The SLOTS emotes on one page of your wheel (a slot can be empty = null). */
   public static synchronized Emote[] wheel(int page) {
      loadSlots();
      Emote[] out = new Emote[SLOTS];
      for (int i = 0; i < SLOTS; i++) {
         String id = slots[page * SLOTS + i];
         out[i] = id == null ? null : byId(id);
      }

      return out;
   }

   /** Whether the emote sits anywhere on the wheel (any page). */
   public static synchronized boolean onWheel(Emote e) {
      loadSlots();
      for (String id : slots) {
         if (e != null && e.id.equals(id)) {
            return true;
         }
      }

      return false;
   }

   /** Pages that hold at least one emote, at least 1 (the wheel only flips through these). */
   public static synchronized int usedPages() {
      loadSlots();
      int last = 0;
      for (int i = 0; i < slots.length; i++) {
         if (slots[i] != null && byId(slots[i]) != null) {
            last = i / SLOTS;
         }
      }

      return last + 1;
   }

   /** slot counts over all pages: page * SLOTS + place. */
   public static synchronized void equip(int slot, Emote e) {
      loadSlots();
      slots[slot] = e == null ? null : e.id;
      try {
         com.google.gson.JsonArray a = new com.google.gson.JsonArray();
         for (String id : slots) {
            a.add(id);
         }

         java.nio.file.Files.createDirectories(slotsFile().getParent());
         com.astra.AtomicIo.writeString(slotsFile(), a.toString());
      } catch (Exception ex) {
         AstraClient.LOGGER.warn("Couldn't save emotes.json: {}", ex.toString());
      }
   }

   public static Emote byId(String id) {
      return ALL.stream().filter(e -> e.id.equals(id)).findFirst().orElse(null);
   }

   // --- playing -------------------------------------------------------------------------------

   /** Plays an emote on yourself and tells everyone else. */
   public static void play(Emote e) {
      if (e == null) {
         return;
      }

      if ( !Shop.owns("emote", e.id()) && Shop.loaded()) {
         return; // emotes have to be bought first (Cosmetics → Emotes)
      }

      playFrom(e, 0L);
   }

   /** offsetMs: start this far into the emote (joining someone keeps you in step with them). */
   private static void playFrom(Emote e, long offsetMs) {
      Minecraft c = Minecraft.getInstance();
      UUID me = c.getUser().getProfileId();
      if (me == null) {
         return;
      }

      PLAYING.put(me, new Playing(e, System.currentTimeMillis() - offsetMs, 0L));
      startPos = c.player == null ? null : c.player.position();
      attackWasDown = true; // the click that picked the emote doesn't cancel it
      // You can't see yourself in first person: look from behind (normal F5) while it plays.
      EmoteCam.set(e, System.currentTimeMillis() - offsetMs);
      if (!Effects.emoteFirstPerson && c.options.getCameraType() == CameraType.FIRST_PERSON) {
         perspectiveBefore = CameraType.FIRST_PERSON;
         c.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }

      share(me, e.id, offsetMs, e.seconds);
   }

   /** Stops your emote and tells the others. */
   public static void stop() {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      Playing gone = me == null ? null : PLAYING.remove(me);
      if (gone != null && gone.song != null) {
         Minecraft.getInstance().getSoundManager().stop(gone.song);
      }

      if (gone != null) {
         EmoteCam.set(null, 0L);
         share(me, "stop", 0L, 0.0F);
      }
   }

   public static boolean playing() {
      UUID me = Minecraft.getInstance().getUser().getProfileId();
      return me != null && PLAYING.containsKey(me);
   }

   private static void share(UUID me, String id, long offsetMs, float seconds) {
      if (Backend.URL.isEmpty()) {
         return;
      }

      JsonObject body = new JsonObject();
      body.addProperty("uuid", me.toString());
      body.addProperty("secret", Stats.badgeSecret());
      body.addProperty("emote", id);
      body.addProperty("offset", offsetMs);
      body.addProperty("seconds", seconds);
      HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/emote"))
         .timeout(Duration.ofSeconds(10L))
         .header("content-type", "application/json")
         .POST(BodyPublishers.ofString(body.toString()))
         .build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).exceptionally(x -> null);
   }

   /** From the backend's live feed: another player started (or stopped) an emote. */
   static void received(UUID player, String id, long at, long offsetMs) {
      if (id.equals("stop")) {
         Playing gone = PLAYING.remove(player);
         if (gone != null && gone.song != null) {
            Minecraft.getInstance().getSoundManager().stop(gone.song);
         }

         return;
      }

      Emote e = byId(id);
      Playing now = PLAYING.get(player);
      if (e != null && (now == null || now.serverAt != at)) {
         PLAYING.put(player, new Playing(e, System.currentTimeMillis() - Math.max(0L, offsetMs), at));
      }
   }

   /** Key G: join the group emote of the player you look at (Shout, Squad Kick), up to 5 together. */
   public static void tryJoin() {
      Minecraft c = Minecraft.getInstance();
      if (c.player == null || c.level == null) {
         return;
      }

      Player target = c.crosshairPickEntity instanceof Player p ? p : null;
      if (target == null) {
         // Nobody right under the crosshair: the closest player roughly in front of you.
         Vec3 eye = c.player.getEyePosition();
         Vec3 look = c.player.getLookAngle();
         double best = 0.95;
         for (Player p : c.level.players()) {
            if (p == c.player) {
               continue;
            }

            Vec3 to = p.position().add(0.0, 1.0, 0.0).subtract(eye);
            double dist = to.length();
            if (dist < 8.0 && to.normalize().dot(look) > best) {
               best = to.normalize().dot(look);
               target = p;
            }
         }
      }

      Playing theirs = target == null ? null : PLAYING.get(target.getUUID());
      if (theirs == null || !theirs.emote.joinable) {
         toast("Look at someone doing Shout or Squad Kick, then press G");
         return;
      }

      int together = 0;
      for (Player p : c.level.players()) {
         Playing q = PLAYING.get(p.getUUID());
         if (q != null && q.emote == theirs.emote && p.position().distanceToSqr(target.position()) < 144.0) {
            together++;
         }
      }

      if (together >= GROUP_MAX) {
         toast(theirs.emote.name + " is full (" + GROUP_MAX + "/" + GROUP_MAX + ")");
         return;
      }

      playFrom(theirs.emote, System.currentTimeMillis() - theirs.start);
      toast("You joined " + target.getName().getString() + "'s " + theirs.emote.name + " (" + (together + 1) + "/" + GROUP_MAX + ")");
   }

   private static void toast(String text) {
      Minecraft c = Minecraft.getInstance();
      if (c.player != null) {
         c.player.displayClientMessage(net.minecraft.network.chat.Component.literal(text), true);
      }
   }

   /** Test hook (gametest "emotejoints"): when >= 0, every running emote is drawn this many seconds in and never ends. */
   public static volatile float testTime = -1.0F;

   /** Test hook: another player (a stand-in in the test world) plays e, like one received from the live feed. */
   public static void playForTest(UUID who, Emote e) {
      if (e == null) {
         PLAYING.remove(who);
      } else {
         PLAYING.put(who, new Playing(e, System.currentTimeMillis(), 0L));
      }
   }

   public static void tick(Minecraft c) {
      long now = System.currentTimeMillis();
      PLAYING.values().removeIf(p -> {
         if (testTime >= 0.0F) {
            return false;
         }

         boolean over = now - p.start > p.emote.seconds * 1000L;
         if (over && p.song != null) {
            c.getSoundManager().stop(p.song);
         }

         return over;
      });
      UUID me = c.getUser().getProfileId();
      Playing mine = me == null ? null : PLAYING.get(me);
      // You can walk while you emote; a left click ends every one (walking too, if switched on).
      if (mine != null && c.player != null && c.screen == null) {
         var o = c.options;
         boolean attack = o.keyAttack.isDown();
         boolean moved = Effects.emoteWalkStops && !mine.emote.canMove
            && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown()
               || startPos != null && c.player.position().distanceToSqr(startPos) > 0.04);
         if (moved || attack && !attackWasDown) {
            stop();
         }

         attackWasDown = attack;
      }

      if (me == null || !PLAYING.containsKey(me)) {
         EmoteCam.set(null, 0L);
      }

      if (perspectiveBefore != null && (me == null || !PLAYING.containsKey(me))) {
         c.options.setCameraType(perspectiveBefore);
         perspectiveBefore = null;
      }

      // Beats and effects for everyone dancing near you (you hear and see the others too).
      if (c.level != null && !PLAYING.isEmpty()) {
         for (Player p : c.level.players()) {
            Playing q = PLAYING.get(p.getUUID());
            if (q != null) {
               beat(c, p, q, now, countNearby(c, p, q.emote));
            }
         }
      }
   }

   private static int countNearby(Minecraft c, Player who, Emote e) {
      int n = 0;
      for (Player p : c.level.players()) {
         Playing q = PLAYING.get(p.getUUID());
         if (q != null && q.emote == e && p.position().distanceToSqr(who.position()) < 144.0) {
            n++;
         }
      }

      return n;
   }

   // --- sound and effects ---------------------------------------------------------------------

   /** Emotes are silent (only moves and particles); the beat still times the effects. */
   private static void sound(Player p, String id, float volume, float pitch) {
   }

   /** Note block pitch for a semitone (0 = F#3 ... 24 = F#5), like in vanilla. */
   private static float note(int semitone) {
      return (float)Math.pow(2.0, (semitone - 12) / 12.0);
   }

   private static void fx(ParticleOptions type, Player p, double dx, double dy, double dz, double vx, double vy, double vz) {
      Vec3 at = p.position();
      Cosmetics.particle(type, at.x + dx, at.y + dy, at.z + dz, vx, vy, vz);
   }

   private static double yawX(Player p, double forward, double side) {
      double yaw = Math.toRadians(p.getYRot());
      return -Math.sin(yaw) * forward + Math.cos(yaw) * side;
   }

   private static double yawZ(Player p, double forward, double side) {
      double yaw = Math.toRadians(p.getYRot());
      return Math.cos(yaw) * forward + Math.sin(yaw) * side;
   }

   /** Runs the emote's beat: every eighth note that passed since last tick gets its sounds and effects. */
   private static void beat(Minecraft c, Player p, Playing q, long now, int group) {
      double eighths = q.seconds(now) * q.emote.bpm / 60.0 * 2.0;
      int from = (int)Math.floor(q.lastBeat) + 1;
      int to = (int)Math.floor(eighths);
      q.lastBeat = eighths;
      for (int b = from; b <= to; b++) {
         if (b < 0) {
            continue;
         }

         switch (q.emote.id) {
            case "griddy" -> griddyBeat(p, b);
            case "twerk" -> twerkBeat(p, b);
            case "shout" -> shoutBeat(p, b, group);
            case "squadkick" -> kickBeat(p, b, group);
            case "mindblown" -> {
               // the boom when the hands fly open (eighth 2 at 60 bpm = 1.0 s)
               if (b == 2) {
                  for (int i = 0; i < 18; i++) {
                     fx(ParticleTypes.POOF, p, 0.0, 2.0, 0.0, (Math.random() - 0.5) * 0.35, Math.random() * 0.25, (Math.random() - 0.5) * 0.35);
                  }

                  for (int i = 0; i < 10; i++) {
                     fx(ParticleTypes.CRIT, p, 0.0, 2.0, 0.0, (Math.random() - 0.5) * 0.6, Math.random() * 0.4, (Math.random() - 0.5) * 0.6);
                  }
               }
            }
            case "sleepy" -> {
               // little breath clouds while dozing off
               if (b % 3 == 0 && (b > 4 && b < 8 || b > 11 && b < 14)) {
                  fx(ParticleTypes.WHITE_ASH, p, yawX(p, 0.35, 0.0), 1.6, yawZ(p, 0.35, 0.0), 0.0, 0.02, 0.0);
                  fx(ParticleTypes.CLOUD, p, yawX(p, 0.4, 0.1), 1.95, yawZ(p, 0.4, 0.1), 0.0, 0.01, 0.0);
               }
            }
            case "flex" -> {
               if (b == 2 || b == 4) {
                  for (int s = -1; s <= 1; s += 2) {
                     fx(ParticleTypes.WAX_ON, p, yawX(p, 0.1, s * 0.55), 1.75, yawZ(p, 0.1, s * 0.55), 0.0, 0.0, 0.0);
                  }
               }
            }
            default -> {
            }
         }
      }
   }

   private static final int[] GRIDDY_BASS = {0, 0, 7, 0, 3, 0, 5, 7};

   private static void griddyBeat(Player p, int b) {
      int step = b % 16;
      if (step % 4 == 0) {
         sound(p, "block.note_block.basedrum", 0.9F, 1.0F);
      }

      if (step % 8 == 4) {
         sound(p, "block.note_block.snare", 0.8F, 1.0F);
      }

      sound(p, "block.note_block.hat", 0.35F, step % 2 == 0 ? 1.0F : 1.3F);
      if (step % 2 == 0) {
         sound(p, "block.note_block.bass", 0.7F, note(GRIDDY_BASS[step / 2 % GRIDDY_BASS.length]));
      }

      // Heel taps kick up a little dust; a note floats up on every beat.
      double side = step % 4 < 2 ? -0.15 : 0.15;
      fx(ParticleTypes.POOF, p, yawX(p, 0.25, side), 0.05, yawZ(p, 0.25, side), 0.0, 0.02, 0.0);
      if (step % 2 == 0) {
         fx(ParticleTypes.NOTE, p, 0.0, 2.2, 0.0, (step / 2 % 12) / 24.0, 0.0, 0.0);
      }
   }

   private static final int[] TWERK_BASS = {0, 0, 0, 3, 5, 5, 3, 2};

   private static void twerkBeat(Player p, int b) {
      int step = b % 16;
      if (step % 2 == 0) {
         sound(p, "block.note_block.basedrum", 1.0F, 0.9F);
         sound(p, "block.note_block.bass", 0.8F, note(TWERK_BASS[step / 2]));
      }

      if (step % 8 == 4) {
         sound(p, "block.note_block.snare", 0.9F, 1.1F);
         sound(p, "block.note_block.cow_bell", 0.3F, 1.2F);
      }

      if (step % 2 == 1) {
         sound(p, "block.note_block.hat", 0.3F, 1.4F);
      }

      if (step % 4 == 0) {
         fx(ParticleTypes.NOTE, p, yawX(p, -0.5, 0.0), 1.0, yawZ(p, -0.5, 0.0), (step / 4) / 4.0, 0.0, 0.0);
         fx(ParticleTypes.HEART, p, yawX(p, -0.6, 0.3 * (step / 4 % 2 == 0 ? 1 : -1)), 0.9, yawZ(p, -0.6, 0.0), 0.0, 0.0, 0.0);
      }
   }

   private static void shoutBeat(Player p, int b, int group) {
      // Eighths at 120 bpm: 4 per second. 0-1 s: cup hands and breathe in; 1 s: the shout; then fist pumps.
      if (b == 0) {
         sound(p, "entity.player.breath", 0.6F, 1.2F);
      } else if (b == 4) {
         sound(p, "item.goat_horn.sound.2", 0.9F, 1.15F);
         sound(p, "entity.firework_rocket.blast", 0.7F, 1.0F);
         // A shock ring flies out from the mouth; more players = a bigger one.
         int n = 14 + group * 6;
         for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            fx(ParticleTypes.CLOUD, p, yawX(p, 0.4, 0.0), 1.55, yawZ(p, 0.4, 0.0), Math.cos(a) * 0.25, Math.sin(a) * 0.12, Math.sin(a) * 0.25);
         }

         if (group >= 2) {
            sound(p, "entity.firework_rocket.large_blast", 0.9F, 1.0F);
            for (int i = 0; i < 20 * group; i++) {
               fx(ParticleTypes.FIREWORK, p, 0.0, 2.4, 0.0, (Math.random() - 0.5) * 0.5, Math.random() * 0.4, (Math.random() - 0.5) * 0.5);
            }
         }
      } else if (b > 5 && b % 2 == 0) {
         sound(p, "block.note_block.basedrum", 0.9F, 1.0F);
         sound(p, "block.note_block.bit", 0.4F, note(12 + b % 4 * 2));
         fx(ParticleTypes.CRIT, p, yawX(p, 0.2, 0.0), 2.3, yawZ(p, 0.2, 0.0), 0.0, 0.15, 0.0);
      }
   }

   /** Squad Kick plays the Can-Can (Offenbach, 1858: public domain) on the harp. */
   private static final int[] CANCAN = {
      7, -1, 7, 9, 12, 11, 9, 14, 14, 14, 16, 11, 12, 9, -1, 9, 9, 12, 11, 9, 7, 19, 18, 16, 14, 12, 11, 9, 7, -1, -1, -1
   };

   private static void kickBeat(Player p, int b, int group) {
      int n = CANCAN[b % CANCAN.length];
      if (n >= 0) {
         sound(p, "block.note_block.harp", 0.7F, note(n));
      }

      if (b % 2 == 0) {
         sound(p, "block.note_block.basedrum", 0.6F, 1.0F);
      } else {
         sound(p, "block.note_block.snare", 0.35F, 1.2F);
      }

      // Every kick throws up dust; a full squad gets sparks too.
      if (b % 4 == 0 || b % 4 == 2) {
         double side = b % 8 < 4 ? -0.15 : 0.15;
         for (int i = 0; i < 4; i++) {
            fx(ParticleTypes.POOF, p, yawX(p, 0.5, side), 0.6, yawZ(p, 0.5, side), (Math.random() - 0.5) * 0.08, 0.05, (Math.random() - 0.5) * 0.08);
         }

         if (group >= 3) {
            fx(ParticleTypes.END_ROD, p, yawX(p, 0.6, side), 0.8, yawZ(p, 0.6, side), 0.0, 0.08, 0.0);
         }
      }
   }

   // --- poses ---------------------------------------------------------------------------------

   // Keyframes: time in beats, then part name and its x/y/z rotation (radians). "y" moves the whole
   // body down (positive) or up in model pixels. Parts are eased between frames, and every part
   // trails a little behind the body, so the motion doesn't look stiff.
   record Frame(float t, Map<String, float[]> parts, String ease) {
      Frame(float t, Map<String, float[]> parts) {
         this(t, parts, null);
      }
   }

   private static Frame f(float t, Object... kv) {
      Map<String, float[]> m = new java.util.HashMap<>();
      String easing = null;
      for (int i = 0; i < kv.length; i += 2) {
         Object v = kv[i + 1];
         if ("e".equals(kv[i])) {
            // "e", "easeOutBack": how the parts move into this keyframe (GeckoLib / Blockbench names)
            easing = (String)v;
            continue;
         }

         m.put((String)kv[i], v instanceof float[] a ? a : new float[]{((Number)v).floatValue()});
      }

      return new Frame(t, m, easing);
   }

   private static float[] v(float x, float y, float z) {
      return new float[]{x, y, z};
   }

   // rab/lab = elbows, rlb/llb = knees, bb = waist (bend angle, negative = forwards like xRot).
   // rx/ry/rz turn the whole body around the hips (radians), px/py/pz move it (model pixels, py up = negative).
   private static final String[] PARTS = {"head", "body", "ra", "la", "rl", "ll", "y", "rab", "lab", "rlb", "llb", "bb", "rx", "ry", "rz", "px", "py", "pz"};
   private static final java.util.Set<String> SINGLE = java.util.Set.of("y", "rab", "lab", "rlb", "llb", "bb", "rx", "ry", "rz", "px", "py", "pz");
   private static final Map<String, Float> LAG = Map.ofEntries(
      Map.entry("head", 0.06F), Map.entry("body", 0.0F), Map.entry("ra", 0.04F), Map.entry("la", 0.04F), Map.entry("rl", 0.02F), Map.entry("ll", 0.02F),
      Map.entry("y", 0.0F), Map.entry("rab", 0.08F), Map.entry("lab", 0.08F), Map.entry("rlb", 0.04F), Map.entry("llb", 0.04F), Map.entry("bb", 0.03F),
      Map.entry("rx", 0.0F), Map.entry("ry", 0.0F), Map.entry("rz", 0.0F), Map.entry("px", 0.0F), Map.entry("py", 0.0F), Map.entry("pz", 0.0F)
   );

   private static final List<Frame> GRIDDY = List.of(
      f(0.0F, "rl", v(-0.7F, 0, 0.05F), "ll", v(0.35F, 0, -0.05F), "ra", v(-0.85F, 0.1F, 0.25F), "la", v(0.5F, -0.1F, -0.15F), "body", v(0.22F, 0.12F, 0.06F), "head", v(0.05F, -0.12F, 0), "y", 0.4F,
         "rlb", 0.15F, "llb", 0.9F, "rab", -1.1F, "lab", -0.5F, "bb", 0.1F),
      f(0.5F, "rl", v(-0.25F, 0, 0.05F), "ll", v(0.05F, 0, -0.05F), "ra", v(-0.45F, 0, 0.3F), "la", v(0.05F, 0, -0.25F), "body", v(0.28F, 0, 0), "head", v(0.12F, 0, 0), "y", 1.6F,
         "rlb", 0.6F, "llb", 0.6F, "rab", -1.3F, "lab", -1.3F, "bb", 0.15F),
      f(1.0F, "rl", v(0.35F, 0, 0.05F), "ll", v(-0.7F, 0, -0.05F), "ra", v(0.5F, 0.1F, 0.15F), "la", v(-0.85F, -0.1F, -0.25F), "body", v(0.22F, -0.12F, -0.06F), "head", v(0.05F, 0.12F, 0), "y", 0.4F,
         "rlb", 0.9F, "llb", 0.15F, "rab", -0.5F, "lab", -1.1F, "bb", 0.1F),
      f(1.5F, "rl", v(0.05F, 0, 0.05F), "ll", v(-0.25F, 0, -0.05F), "ra", v(0.05F, 0, 0.25F), "la", v(-0.45F, 0, -0.3F), "body", v(0.28F, 0, 0), "head", v(0.12F, 0, 0), "y", 1.6F,
         "rlb", 0.6F, "llb", 0.6F, "rab", -1.3F, "lab", -1.3F, "bb", 0.15F),
      f(2.0F, "rl", v(-0.7F, 0, 0.05F), "ll", v(0.35F, 0, -0.05F), "ra", v(-0.85F, 0.1F, 0.25F), "la", v(0.5F, -0.1F, -0.15F), "body", v(0.22F, 0.12F, 0.06F), "head", v(0.05F, -0.12F, 0), "y", 0.4F,
         "rlb", 0.15F, "llb", 0.9F, "rab", -1.1F, "lab", -0.5F, "bb", 0.1F)
   );
   /** Every other bar of the Griddy the hands go to the eyes like glasses. */
   private static final List<Frame> GRIDDY_GLASSES = List.of(
      f(0.0F, "ra", v(-1.6F, 0.75F, 0.35F), "la", v(-1.6F, -0.75F, -0.35F), "head", v(-0.08F, -0.1F, 0), "rab", -1.9F, "lab", -1.9F),
      f(1.0F, "ra", v(-1.5F, 0.7F, 0.38F), "la", v(-1.5F, -0.7F, -0.38F), "head", v(-0.08F, 0.1F, 0), "rab", -2.0F, "lab", -2.0F),
      f(2.0F, "ra", v(-1.6F, 0.75F, 0.35F), "la", v(-1.6F, -0.75F, -0.35F), "head", v(-0.08F, -0.1F, 0), "rab", -1.9F, "lab", -1.9F)
   );
   private static final List<Frame> TWERK = List.of(
      f(0.0F, "body", v(0.75F, 0, 0.06F), "head", v(-0.85F, 0, -0.04F), "ra", v(-0.8F, 0, 0.2F), "la", v(-0.8F, 0, -0.2F), "rl", v(-0.75F, 0, 0.28F), "ll", v(-0.75F, 0, -0.28F),
         "y", 2.6F, "rlb", 1.3F, "llb", 1.3F, "rab", -0.25F, "lab", -0.25F, "bb", -0.55F),
      f(0.25F, "body", v(0.62F, 0, -0.06F), "head", v(-0.72F, 0, 0.04F), "ra", v(-0.75F, 0, 0.18F), "la", v(-0.75F, 0, -0.18F), "rl", v(-0.85F, 0, 0.24F), "ll", v(-0.85F, 0, -0.24F),
         "y", 3.1F, "rlb", 1.5F, "llb", 1.5F, "rab", -0.3F, "lab", -0.3F, "bb", -0.95F),
      f(0.5F, "body", v(0.75F, 0, 0.06F), "head", v(-0.85F, 0, -0.04F), "ra", v(-0.8F, 0, 0.2F), "la", v(-0.8F, 0, -0.2F), "rl", v(-0.75F, 0, 0.28F), "ll", v(-0.75F, 0, -0.28F),
         "y", 2.6F, "rlb", 1.3F, "llb", 1.3F, "rab", -0.25F, "lab", -0.25F, "bb", -0.55F)
   );
   private static final List<Frame> SHOUT = List.of(
      f(0.0F),
      f(0.8F, "body", v(0.3F, 0, 0), "head", v(0.15F, 0, 0), "ra", v(-1.2F, 0.55F, 0.1F), "la", v(-1.2F, -0.55F, -0.1F), "y", 1.8F, "rab", -1.5F, "lab", -1.5F, "rlb", 0.5F, "llb", 0.5F, "bb", 0.2F),
      f(1.8F, "body", v(0.34F, 0, 0), "head", v(0.18F, 0, 0), "ra", v(-1.25F, 0.5F, 0.1F), "la", v(-1.25F, -0.5F, -0.1F), "y", 2.0F, "rab", -1.6F, "lab", -1.6F, "rlb", 0.6F, "llb", 0.6F, "bb", 0.25F),
      f(2.0F, "body", v(-0.18F, 0, 0), "head", v(-0.6F, 0, 0), "ra", v(-2.95F, 0, 0.45F), "la", v(-2.95F, 0, -0.45F), "rl", v(0, 0, 0.1F), "ll", v(0, 0, -0.1F), "y", -0.6F),
      f(2.6F, "body", v(-0.15F, 0, 0), "head", v(-0.55F, 0, 0), "ra", v(-2.9F, 0, 0.42F), "la", v(-2.9F, 0, -0.42F), "y", 0.0F),
      f(3.0F, "ra", v(-2.3F, 0, 0.3F), "la", v(-2.3F, 0, -0.3F), "head", v(-0.25F, 0, 0), "y", 0.8F, "rab", -1.2F, "lab", -1.2F, "rlb", 0.3F, "llb", 0.3F),
      f(3.5F, "ra", v(-2.9F, 0, 0.3F), "la", v(-2.9F, 0, -0.3F), "head", v(-0.4F, 0, 0), "y", 0.0F, "rab", -0.2F, "lab", -0.2F),
      f(4.0F, "ra", v(-2.3F, 0, 0.3F), "la", v(-2.3F, 0, -0.3F), "head", v(-0.25F, 0, 0), "y", 0.8F, "rab", -1.2F, "lab", -1.2F, "rlb", 0.3F, "llb", 0.3F),
      f(4.5F, "ra", v(-2.9F, 0, 0.3F), "la", v(-2.9F, 0, -0.3F), "head", v(-0.4F, 0, 0), "y", 0.0F, "rab", -0.2F, "lab", -0.2F),
      f(5.0F, "ra", v(-2.3F, 0, 0.3F), "la", v(-2.3F, 0, -0.3F), "head", v(-0.25F, 0, 0), "y", 0.8F, "rab", -1.2F, "lab", -1.2F, "rlb", 0.3F, "llb", 0.3F),
      f(5.5F, "ra", v(-2.9F, 0, 0.3F), "la", v(-2.9F, 0, -0.3F), "head", v(-0.4F, 0, 0), "y", 0.0F, "rab", -0.2F, "lab", -0.2F),
      f(6.0F, "ra", v(-2.3F, 0, 0.3F), "la", v(-2.3F, 0, -0.3F), "head", v(-0.25F, 0, 0), "y", 0.8F, "rab", -1.2F, "lab", -1.2F, "rlb", 0.3F, "llb", 0.3F),
      f(6.5F, "ra", v(-2.9F, 0, 0.3F), "la", v(-2.9F, 0, -0.3F), "head", v(-0.4F, 0, 0), "y", 0.0F, "rab", -0.2F, "lab", -0.2F),
      f(7.5F, "ra", v(-2.6F, 0, 0.3F), "la", v(-2.6F, 0, -0.3F)),
      f(9.0F)
   );
   private static final List<Frame> SQUAD_KICK = List.of(
      f(0.0F, "rl", v(-1.6F, 0, 0), "ll", v(0.05F, 0, 0), "body", v(-0.16F, 0, 0), "head", v(-0.1F, 0.05F, 0), "y", 0.2F, "rlb", 0.0F, "llb", 0.35F, "bb", -0.1F),
      f(0.5F, "rl", v(-0.9F, 0, 0), "body", v(-0.05F, 0, 0), "y", 1.0F, "rlb", 1.2F, "llb", 0.45F),
      f(1.0F, "rl", v(0.05F, 0, 0), "ll", v(0.05F, 0, 0), "body", v(0.04F, 0, 0), "head", v(0, 0, 0), "y", 1.6F, "rlb", 0.5F, "llb", 0.5F),
      f(1.5F, "ll", v(-0.9F, 0, 0), "y", 1.0F, "llb", 1.3F, "rlb", 0.45F),
      f(2.0F, "ll", v(-1.6F, 0, 0), "rl", v(0.05F, 0, 0), "body", v(-0.16F, 0, 0), "head", v(-0.1F, -0.05F, 0), "y", 0.2F, "llb", 0.0F, "rlb", 0.35F, "bb", -0.1F),
      f(2.5F, "ll", v(-0.9F, 0, 0), "body", v(-0.05F, 0, 0), "y", 1.0F, "llb", 1.2F, "rlb", 0.45F),
      f(3.0F, "rl", v(0.05F, 0, 0), "ll", v(0.05F, 0, 0), "body", v(0.04F, 0, 0), "y", 1.6F, "rlb", 0.5F, "llb", 0.5F),
      f(3.5F, "rl", v(-0.9F, 0, 0), "y", 1.0F, "rlb", 1.3F, "llb", 0.45F),
      f(4.0F, "rl", v(-1.6F, 0, 0), "ll", v(0.05F, 0, 0), "body", v(-0.16F, 0, 0), "head", v(-0.1F, 0.05F, 0), "y", 0.2F, "rlb", 0.0F, "llb", 0.35F, "bb", -0.1F)
   );

   private static final List<Frame> WAVE = List.of(
      f(0.0F),
      f(0.7F, "ra", v(-2.7F, 0, 0.35F), "rab", -0.9F, "head", v(-0.05F, -0.15F, 0.05F), "body", v(0, -0.05F, 0.03F)),
      f(1.2F, "ra", v(-2.75F, 0, 0.1F), "rab", -0.6F, "head", v(-0.05F, -0.12F, 0.08F)),
      f(1.7F, "ra", v(-2.75F, 0, 0.6F), "rab", -1.0F, "head", v(-0.05F, -0.18F, 0.02F)),
      f(2.2F, "ra", v(-2.75F, 0, 0.1F), "rab", -0.6F, "head", v(-0.05F, -0.12F, 0.08F)),
      f(2.7F, "ra", v(-2.75F, 0, 0.6F), "rab", -1.0F, "head", v(-0.05F, -0.18F, 0.02F)),
      f(3.2F, "ra", v(-2.7F, 0, 0.35F), "rab", -0.8F),
      f(4.4F)
   );
   private static final List<Frame> PRAY = List.of(
      f(0.0F),
      f(1.5F, "y", 4.5F, "rl", v(-1.45F, 0, 0.05F), "ll", v(0.15F, 0, -0.05F), "rlb", 1.5F, "llb", 1.55F, "body", v(0.12F, 0, 0), "head", v(0.35F, 0, 0),
         "ra", v(-1.05F, -0.55F, 0.05F), "la", v(-1.05F, 0.55F, -0.05F), "rab", -1.35F, "lab", -1.35F),
      f(3.0F, "y", 4.7F, "rl", v(-1.45F, 0, 0.05F), "ll", v(0.15F, 0, -0.05F), "rlb", 1.5F, "llb", 1.55F, "body", v(0.16F, 0, 0), "head", v(0.45F, 0, 0),
         "ra", v(-1.1F, -0.55F, 0.05F), "la", v(-1.1F, 0.55F, -0.05F), "rab", -1.4F, "lab", -1.4F),
      f(4.5F, "y", 4.5F, "rl", v(-1.45F, 0, 0.05F), "ll", v(0.15F, 0, -0.05F), "rlb", 1.5F, "llb", 1.55F, "body", v(0.12F, 0, 0), "head", v(0.35F, 0, 0),
         "ra", v(-1.05F, -0.55F, 0.05F), "la", v(-1.05F, 0.55F, -0.05F), "rab", -1.35F, "lab", -1.35F)
   );
   private static final List<Frame> FACEPALM = List.of(
      f(0.0F),
      f(1.0F, "ra", v(-2.0F, -0.55F, 0.1F), "rab", -2.1F, "head", v(0.35F, 0.1F, 0), "body", v(0.12F, 0, 0), "bb", 0.15F, "y", 0.4F),
      f(1.6F, "ra", v(-2.1F, -0.6F, 0.1F), "rab", -2.2F, "head", v(0.45F, -0.12F, 0.05F), "body", v(0.15F, 0, 0), "bb", 0.2F, "y", 0.5F),
      f(2.2F, "ra", v(-2.1F, -0.6F, 0.1F), "rab", -2.2F, "head", v(0.45F, 0.12F, -0.05F), "body", v(0.15F, 0, 0), "bb", 0.2F, "y", 0.5F),
      f(2.8F, "ra", v(-2.1F, -0.6F, 0.1F), "rab", -2.2F, "head", v(0.45F, -0.08F, 0.03F), "body", v(0.15F, 0, 0), "bb", 0.2F, "y", 0.5F),
      f(3.6F, "ra", v(-1.9F, -0.5F, 0.1F), "rab", -2.0F, "head", v(0.3F, 0, 0), "body", v(0.1F, 0, 0)),
      f(4.8F)
   );
   private static final List<Frame> CHILL = List.of(
      f(0.0F),
      f(1.5F, "y", 10.0F, "rl", v(-1.45F, 0.12F, 0.1F), "ll", v(-1.3F, -0.1F, -0.08F), "rlb", 0.35F, "llb", 0.9F, "body", v(-0.45F, 0, 0), "bb", -0.1F,
         "head", v(0.2F, 0.25F, 0), "ra", v(0.75F, 0, 0.35F), "la", v(0.75F, 0, -0.35F), "rab", -0.1F, "lab", -0.1F),
      f(4.5F, "y", 10.0F, "rl", v(-1.45F, 0.12F, 0.1F), "ll", v(-1.25F, -0.1F, -0.08F), "rlb", 0.35F, "llb", 1.0F, "body", v(-0.48F, 0, 0), "bb", -0.12F,
         "head", v(0.15F, -0.25F, 0), "ra", v(0.78F, 0, 0.35F), "la", v(0.78F, 0, -0.35F), "rab", -0.1F, "lab", -0.1F),
      f(7.5F, "y", 10.0F, "rl", v(-1.45F, 0.12F, 0.1F), "ll", v(-1.3F, -0.1F, -0.08F), "rlb", 0.35F, "llb", 0.9F, "body", v(-0.45F, 0, 0), "bb", -0.1F,
         "head", v(0.2F, 0.25F, 0), "ra", v(0.75F, 0, 0.35F), "la", v(0.75F, 0, -0.35F), "rab", -0.1F, "lab", -0.1F)
   );
   private static final List<Frame> CLAP = List.of(
      f(0.0F, "ra", v(-1.2F, -0.75F, 0.1F), "la", v(-1.2F, 0.75F, -0.1F), "rab", -0.9F, "lab", -0.9F, "head", v(0.05F, 0, 0), "y", 0.0F),
      f(0.5F, "ra", v(-1.25F, -0.15F, 0.1F), "la", v(-1.25F, 0.15F, -0.1F), "rab", -0.6F, "lab", -0.6F, "head", v(0.1F, 0, 0), "y", 0.6F, "rlb", 0.2F, "llb", 0.2F),
      f(1.0F, "ra", v(-1.2F, -0.75F, 0.1F), "la", v(-1.2F, 0.75F, -0.1F), "rab", -0.9F, "lab", -0.9F, "head", v(0.05F, 0, 0), "y", 0.0F)
   );
   private static final List<Frame> STORYTIME = List.of(
      f(0.0F, "ra", v(-0.9F, -0.2F, 0.2F), "la", v(-0.5F, 0.2F, -0.15F), "rab", -1.2F, "lab", -0.9F, "head", v(0, -0.1F, 0.04F), "body", v(0, -0.08F, 0)),
      f(1.0F, "ra", v(-1.3F, 0.3F, 0.4F), "la", v(-0.7F, 0.1F, -0.2F), "rab", -0.7F, "lab", -1.2F, "head", v(-0.08F, 0.15F, -0.03F), "body", v(0, 0.1F, 0)),
      f(2.0F, "ra", v(-0.6F, -0.1F, 0.15F), "la", v(-1.3F, -0.3F, -0.45F), "rab", -1.3F, "lab", -0.6F, "head", v(0.05F, -0.2F, 0.05F), "body", v(0, -0.12F, 0)),
      f(3.0F, "ra", v(-1.4F, 0.2F, 0.3F), "la", v(-1.4F, -0.2F, -0.3F), "rab", -0.5F, "lab", -0.5F, "head", v(-0.15F, 0, 0), "body", v(-0.05F, 0, 0), "y", -0.3F),
      f(4.0F, "ra", v(-0.9F, -0.2F, 0.2F), "la", v(-0.5F, 0.2F, -0.15F), "rab", -1.2F, "lab", -0.9F, "head", v(0, -0.1F, 0.04F), "body", v(0, -0.08F, 0))
   );

   // --- more emotes (astra's own moves) -----------------------------------------------------------
   private static final List<Frame> DAB = List.of(
      f(0.0F),
      f(0.45F, "e", "easeOutBack", "ra", v(-2.25F, 0.1F, 1.05F), "la", v(-1.75F, 0.55F, 0.6F), "lab", -1.9F, "head", v(0.55F, 0.45F, 0.1F), "body", v(0.18F, 0.2F, 0), "y", 0.4F, "rlb", 0.25F, "llb", 0.25F),
      f(2.3F, "ra", v(-2.3F, 0.1F, 1.1F), "la", v(-1.8F, 0.55F, 0.62F), "lab", -1.95F, "head", v(0.6F, 0.45F, 0.1F), "body", v(0.2F, 0.2F, 0), "y", 0.45F, "rlb", 0.3F, "llb", 0.3F),
      f(3.0F)
   );
   private static final List<Frame> FLOSS = List.of(
      f(0.0F, "ra", v(0.45F, 0, 0.45F), "la", v(-0.45F, 0, 0.3F), "body", v(0, 0, -0.14F), "rl", v(0, 0, -0.08F), "ll", v(0, 0, -0.08F), "y", 0.4F, "rlb", 0.15F, "llb", 0.25F),
      f(1.0F, "ra", v(-0.45F, 0, -0.3F), "la", v(0.45F, 0, -0.45F), "body", v(0, 0, 0.14F), "rl", v(0, 0, 0.08F), "ll", v(0, 0, 0.08F), "y", 0.4F, "rlb", 0.25F, "llb", 0.15F),
      f(2.0F, "ra", v(0.45F, 0, 0.45F), "la", v(-0.45F, 0, 0.3F), "body", v(0, 0, -0.14F), "rl", v(0, 0, -0.08F), "ll", v(0, 0, -0.08F), "y", 0.4F, "rlb", 0.15F, "llb", 0.25F)
   );
   private static final List<Frame> ORANGE_JUSTICE = List.of(
      f(0.0F, "ra", v(-0.95F, 0, 0.35F), "rab", -1.25F, "la", v(-0.3F, 0, -0.65F), "lab", -1.0F, "rl", v(0, 0, 0.38F), "body", v(0.08F, 0, 0.1F), "head", v(0, 0.15F, 0), "y", 0.5F, "llb", 0.45F),
      f(1.0F, "la", v(-0.95F, 0, -0.35F), "lab", -1.25F, "ra", v(-0.3F, 0, 0.65F), "rab", -1.0F, "ll", v(0, 0, -0.38F), "body", v(0.08F, 0, -0.1F), "head", v(0, -0.15F, 0), "y", 0.5F, "rlb", 0.45F),
      f(2.0F, "ra", v(-0.95F, 0, 0.35F), "rab", -1.25F, "la", v(-0.3F, 0, -0.65F), "lab", -1.0F, "rl", v(0, 0, 0.38F), "body", v(0.08F, 0, 0.1F), "head", v(0, 0.15F, 0), "y", 0.5F, "llb", 0.45F)
   );
   private static final List<Frame> CLUB_PENGUIN = List.of(
      f(0.0F, "ra", v(0, 0, 0.35F), "la", v(0, 0, -0.35F), "rl", v(-0.2F, 0, 0), "ll", v(0.2F, 0, 0), "y", 0.0F, "head", v(-0.05F, 0, 0)),
      f(0.5F, "ra", v(0, 0, 0.65F), "la", v(0, 0, -0.65F), "y", -1.2F, "head", v(-0.15F, 0, 0)),
      f(1.0F, "ra", v(0, 0, 0.35F), "la", v(0, 0, -0.35F), "rl", v(0.2F, 0, 0), "ll", v(-0.2F, 0, 0), "y", 0.0F, "head", v(-0.05F, 0, 0)),
      f(1.5F, "ra", v(0, 0, 0.65F), "la", v(0, 0, -0.65F), "y", -1.2F, "head", v(-0.15F, 0, 0)),
      f(2.0F, "ra", v(0, 0, 0.35F), "la", v(0, 0, -0.35F), "rl", v(-0.2F, 0, 0), "ll", v(0.2F, 0, 0), "y", 0.0F, "head", v(-0.05F, 0, 0))
   );
   private static final List<Frame> KAZOTSKY = List.of(
      f(0.0F, "y", 4.0F, "rl", v(-1.35F, 0, 0), "rlb", 0.1F, "ll", v(-0.6F, 0, 0), "llb", 1.7F, "ra", v(-1.3F, 0.6F, 0), "rab", -0.8F, "la", v(-1.3F, -0.6F, 0), "lab", -0.8F, "body", v(-0.1F, 0, 0)),
      f(0.5F, "y", 4.4F, "rl", v(-0.6F, 0, 0), "rlb", 1.7F, "ll", v(-0.6F, 0, 0), "llb", 1.7F, "ra", v(-1.3F, 0.6F, 0), "rab", -0.8F, "la", v(-1.3F, -0.6F, 0), "lab", -0.8F),
      f(1.0F, "y", 4.0F, "ll", v(-1.35F, 0, 0), "llb", 0.1F, "rl", v(-0.6F, 0, 0), "rlb", 1.7F, "ra", v(-1.3F, 0.6F, 0), "rab", -0.8F, "la", v(-1.3F, -0.6F, 0), "lab", -0.8F, "body", v(-0.1F, 0, 0)),
      f(1.5F, "y", 4.4F, "rl", v(-0.6F, 0, 0), "rlb", 1.7F, "ll", v(-0.6F, 0, 0), "llb", 1.7F, "ra", v(-1.3F, 0.6F, 0), "rab", -0.8F, "la", v(-1.3F, -0.6F, 0), "lab", -0.8F),
      f(2.0F, "y", 4.0F, "rl", v(-1.35F, 0, 0), "rlb", 0.1F, "ll", v(-0.6F, 0, 0), "llb", 1.7F, "ra", v(-1.3F, 0.6F, 0), "rab", -0.8F, "la", v(-1.3F, -0.6F, 0), "lab", -0.8F, "body", v(-0.1F, 0, 0))
   );
   private static final List<Frame> TAKE_THE_L = List.of(
      f(0.0F, "ra", v(-2.45F, -0.3F, -0.35F), "rab", -1.5F, "la", v(0, 0, -0.45F), "rl", v(-0.6F, 0, 0.55F), "rlb", 1.2F, "y", 0.2F, "head", v(0, -0.2F, 0)),
      f(1.0F, "ra", v(-2.45F, -0.3F, -0.35F), "rab", -1.5F, "la", v(0, 0, -0.25F), "ll", v(-0.6F, 0, -0.55F), "llb", 1.2F, "y", 0.2F, "head", v(0, 0.2F, 0)),
      f(2.0F, "ra", v(-2.45F, -0.3F, -0.35F), "rab", -1.5F, "la", v(0, 0, -0.45F), "rl", v(-0.6F, 0, 0.55F), "rlb", 1.2F, "y", 0.2F, "head", v(0, -0.2F, 0))
   );
   private static final List<Frame> NARUTO = List.of(
      f(0.0F, "body", v(0.6F, 0, 0), "head", v(-0.45F, 0, 0), "ra", v(1.25F, 0, 0.2F), "la", v(1.25F, 0, -0.2F), "rl", v(-0.9F, 0, 0), "rlb", 0.6F, "ll", v(0.7F, 0, 0), "llb", 0.9F, "y", 0.6F),
      f(1.0F, "body", v(0.6F, 0, 0), "head", v(-0.45F, 0, 0), "ra", v(1.25F, 0, 0.2F), "la", v(1.25F, 0, -0.2F), "ll", v(-0.9F, 0, 0), "llb", 0.6F, "rl", v(0.7F, 0, 0), "rlb", 0.9F, "y", 0.6F),
      f(2.0F, "body", v(0.6F, 0, 0), "head", v(-0.45F, 0, 0), "ra", v(1.25F, 0, 0.2F), "la", v(1.25F, 0, -0.2F), "rl", v(-0.9F, 0, 0), "rlb", 0.6F, "ll", v(0.7F, 0, 0), "llb", 0.9F, "y", 0.6F)
   );
   private static final List<Frame> PENGUIN = List.of(
      f(0.0F, "ra", v(0, 0, 0.4F), "la", v(0, 0, -0.4F), "body", v(0, 0, 0.12F), "head", v(0, 0, 0.1F), "rl", v(-0.15F, 0, 0), "ll", v(0.15F, 0, 0)),
      f(1.0F, "ra", v(0, 0, 0.4F), "la", v(0, 0, -0.4F), "body", v(0, 0, -0.12F), "head", v(0, 0, -0.1F), "rl", v(0.15F, 0, 0), "ll", v(-0.15F, 0, 0)),
      f(2.0F, "ra", v(0, 0, 0.4F), "la", v(0, 0, -0.4F), "body", v(0, 0, 0.12F), "head", v(0, 0, 0.1F), "rl", v(-0.15F, 0, 0), "ll", v(0.15F, 0, 0))
   );
   private static final List<Frame> BOW = List.of(
      f(0.0F),
      f(0.8F, "e", "easeInOutSine", "body", v(0.32F, 0, 0), "head", v(0.35F, 0, 0), "ra", v(-1.05F, 0.2F, -0.45F), "rab", -1.3F, "la", v(-0.15F, 0, -0.1F), "rl", v(-0.28F, 0, 0.05F), "ll", v(-0.28F, 0, -0.05F), "rlb", 0.5F, "llb", 0.5F, "y", 0.5F),
      f(2.2F, "body", v(0.32F, 0, 0), "head", v(0.35F, 0, 0), "ra", v(-1.05F, 0.2F, -0.45F), "rab", -1.3F, "la", v(-0.15F, 0, -0.1F), "rl", v(-0.28F, 0, 0.05F), "ll", v(-0.28F, 0, -0.05F), "rlb", 0.5F, "llb", 0.5F, "y", 0.5F),
      f(3.0F)
   );
   private static final List<Frame> DEEP_BOW = List.of(
      f(0.0F),
      f(1.0F, "body", v(0.42F, 0, 0), "head", v(0.45F, 0, 0), "ra", v(-0.3F, 0, 1.0F), "la", v(-0.3F, 0, -1.0F), "rl", v(-0.38F, 0, 0.05F), "ll", v(-0.38F, 0, -0.05F), "rlb", 0.7F, "llb", 0.7F, "y", 0.9F),
      f(3.0F, "body", v(0.45F, 0, 0), "head", v(0.5F, 0, 0), "ra", v(-0.25F, 0, 1.05F), "la", v(-0.25F, 0, -1.05F), "rl", v(-0.4F, 0, 0.05F), "ll", v(-0.4F, 0, -0.05F), "rlb", 0.75F, "llb", 0.75F, "y", 1.0F),
      f(4.0F)
   );
   private static final List<Frame> HEART_HANDS = List.of(
      f(0.0F),
      f(0.8F, "ra", v(-2.9F, 0, -0.35F), "rab", -1.1F, "la", v(-2.9F, 0, 0.35F), "lab", -1.1F, "head", v(-0.1F, 0, 0)),
      f(1.8F, "ra", v(-2.9F, 0, -0.35F), "rab", -1.1F, "la", v(-2.9F, 0, 0.35F), "lab", -1.1F, "head", v(-0.1F, 0, 0.1F), "body", v(0, 0, 0.08F)),
      f(2.8F, "ra", v(-2.9F, 0, -0.35F), "rab", -1.1F, "la", v(-2.9F, 0, 0.35F), "lab", -1.1F, "head", v(-0.1F, 0, -0.1F), "body", v(0, 0, -0.08F)),
      f(3.7F, "ra", v(-2.9F, 0, -0.35F), "rab", -1.1F, "la", v(-2.9F, 0, 0.35F), "lab", -1.1F, "head", v(-0.1F, 0, 0)),
      f(4.5F)
   );
   private static final List<Frame> HUG = List.of(
      f(0.0F),
      f(0.8F, "ra", v(-1.5F, 0, 0.85F), "la", v(-1.5F, 0, -0.85F), "body", v(0.05F, 0, 0), "head", v(-0.1F, 0, 0)),
      f(1.6F, "ra", v(-1.5F, -0.35F, 0.15F), "rab", -0.75F, "la", v(-1.5F, 0.35F, -0.15F), "lab", -0.75F, "body", v(0.12F, 0, 0), "head", v(0.1F, 0.1F, 0.08F)),
      f(2.8F, "ra", v(-1.5F, -0.35F, 0.15F), "rab", -0.75F, "la", v(-1.5F, 0.35F, -0.15F), "lab", -0.75F, "body", v(0.12F, 0, 0.06F), "head", v(0.1F, 0.1F, 0.12F)),
      f(3.6F)
   );
   private static final List<Frame> PAY_RESPECTS = List.of(
      f(0.0F),
      f(1.4F, "y", 4.5F, "rl", v(-1.45F, 0, 0.05F), "ll", v(0.15F, 0, -0.05F), "rlb", 1.5F, "llb", 1.55F, "body", v(0.15F, 0, 0), "head", v(0.45F, 0, 0),
         "ra", v(-0.75F, 0.25F, -0.55F), "rab", -1.45F, "la", v(0.1F, 0, -0.1F)),
      f(4.0F, "y", 4.6F, "rl", v(-1.45F, 0, 0.05F), "ll", v(0.15F, 0, -0.05F), "rlb", 1.5F, "llb", 1.55F, "body", v(0.18F, 0, 0), "head", v(0.55F, 0, 0),
         "ra", v(-0.75F, 0.25F, -0.55F), "rab", -1.45F, "la", v(0.1F, 0, -0.1F)),
      f(5.0F)
   );
   private static final List<Frame> SALUTE = List.of(
      f(0.0F),
      f(0.5F, "e", "easeOutBack", "ra", v(-2.25F, -0.2F, -0.55F), "rab", -2.0F, "head", v(-0.08F, 0, 0), "body", v(-0.05F, 0, 0)),
      f(2.4F, "ra", v(-2.25F, -0.2F, -0.55F), "rab", -2.0F, "head", v(-0.08F, 0, 0), "body", v(-0.05F, 0, 0)),
      f(3.0F)
   );
   private static final List<Frame> SHRUG = List.of(
      f(0.0F),
      f(0.5F, "e", "easeOutBack", "ra", v(-0.35F, 0.3F, 0.6F), "rab", -1.5F, "la", v(-0.35F, -0.3F, -0.6F), "lab", -1.5F, "head", v(0.05F, 0, 0.22F), "y", -0.3F),
      f(1.7F, "ra", v(-0.35F, 0.3F, 0.65F), "rab", -1.5F, "la", v(-0.35F, -0.3F, -0.65F), "lab", -1.5F, "head", v(0.05F, 0, 0.25F), "y", -0.3F),
      f(2.4F)
   );
   private static final List<Frame> HEADBANG = List.of(
      f(0.0F, "head", v(0.6F, 0, 0), "body", v(0.22F, 0, 0), "ra", v(-0.8F, 0.3F, 0.2F), "rab", -1.4F, "la", v(-1.0F, -0.8F, -0.3F), "lab", -0.6F, "y", 0.5F, "rlb", 0.3F, "llb", 0.3F),
      f(0.5F, "head", v(-0.25F, 0, 0), "body", v(0.02F, 0, 0), "ra", v(-0.8F, 0.3F, 0.2F), "rab", -0.6F, "la", v(-1.0F, -0.8F, -0.3F), "lab", -0.6F, "y", 0.2F),
      f(1.0F, "head", v(0.6F, 0, 0), "body", v(0.22F, 0, 0), "ra", v(-0.8F, 0.3F, 0.2F), "rab", -1.4F, "la", v(-1.0F, -0.8F, -0.3F), "lab", -0.6F, "y", 0.5F, "rlb", 0.3F, "llb", 0.3F)
   );
   private static final List<Frame> CHEER = List.of(
      f(0.0F, "ra", v(-2.9F, 0, 0.4F), "la", v(-2.9F, 0, -0.4F), "y", 0.6F, "rlb", 0.6F, "llb", 0.6F, "head", v(-0.2F, 0, 0)),
      f(0.5F, "ra", v(-3.0F, 0, 0.55F), "la", v(-3.0F, 0, -0.55F), "y", -1.8F, "head", v(-0.35F, 0, 0)),
      f(1.0F, "ra", v(-2.9F, 0, 0.4F), "la", v(-2.9F, 0, -0.4F), "y", 0.6F, "rlb", 0.6F, "llb", 0.6F, "head", v(-0.2F, 0, 0))
   );
   private static final List<Frame> ZOMBIE = List.of(
      f(0.0F, "ra", v(-1.55F, 0, 0.05F), "la", v(-1.5F, 0, -0.05F), "head", v(0.15F, 0, 0.25F), "body", v(0.08F, 0, 0.06F)),
      f(1.0F, "ra", v(-1.5F, 0, 0.05F), "la", v(-1.6F, 0, -0.05F), "head", v(0.2F, 0, 0.18F), "body", v(0.08F, 0, -0.04F)),
      f(2.0F, "ra", v(-1.55F, 0, 0.05F), "la", v(-1.5F, 0, -0.05F), "head", v(0.15F, 0, 0.25F), "body", v(0.08F, 0, 0.06F))
   );
   private static final List<Frame> TPOSE = List.of(
      f(0.0F),
      f(0.6F, "e", "easeOutElastic", "ra", v(0, 0, 1.57F), "la", v(0, 0, -1.57F)),
      f(9.4F, "ra", v(0, 0, 1.57F), "la", v(0, 0, -1.57F)),
      f(10.0F)
   );
   private static final List<Frame> THINK = List.of(
      f(0.0F),
      f(0.8F, "ra", v(-1.85F, -0.6F, 0.05F), "rab", -2.3F, "la", v(-0.6F, 0.55F, 0.3F), "lab", -1.6F, "head", v(0.12F, 0.2F, 0)),
      f(2.5F, "ra", v(-1.85F, -0.6F, 0.05F), "rab", -2.3F, "la", v(-0.6F, 0.55F, 0.3F), "lab", -1.6F, "head", v(0.05F, 0.35F, 0.06F)),
      f(4.2F, "ra", v(-1.85F, -0.6F, 0.05F), "rab", -2.3F, "la", v(-0.6F, 0.55F, 0.3F), "lab", -1.6F, "head", v(0.12F, 0.2F, 0)),
      f(5.0F)
   );
   private static final List<Frame> ROBOT = List.of(
      f(0.0F, "ra", v(-1.57F, 0, 0), "rab", -1.57F, "la", v(0, 0, 0), "lab", -1.57F, "head", v(0, 0.5F, 0)),
      f(1.0F, "ra", v(0, 0, 0), "rab", -1.57F, "la", v(-1.57F, 0, 0), "lab", -1.57F, "head", v(0, -0.5F, 0), "y", 0.3F),
      f(2.0F, "ra", v(-1.57F, 0, 0.6F), "rab", 0.0F, "la", v(-1.57F, 0, -0.6F), "lab", 0.0F, "head", v(0, 0, 0), "body", v(0, 0.3F, 0)),
      f(3.0F, "ra", v(0, 0, 0), "rab", -1.57F, "la", v(0, 0, 0), "lab", -1.57F, "head", v(0.2F, 0, 0), "body", v(0, -0.3F, 0), "y", 0.3F),
      f(4.0F, "ra", v(-1.57F, 0, 0), "rab", -1.57F, "la", v(0, 0, 0), "lab", -1.57F, "head", v(0, 0.5F, 0))
   );
   /** id -> frames and whether they loop, for the emotes above. */
   private static final Map<String, Map.Entry<List<Frame>, Boolean>> MORE = Map.ofEntries(
      Map.entry("dab", Map.entry(DAB, false)), Map.entry("floss", Map.entry(FLOSS, true)), Map.entry("orangejustice", Map.entry(ORANGE_JUSTICE, true)),
      Map.entry("clubpenguin", Map.entry(CLUB_PENGUIN, true)), Map.entry("kazotsky", Map.entry(KAZOTSKY, true)), Map.entry("takethel", Map.entry(TAKE_THE_L, true)),
      Map.entry("narutorun", Map.entry(NARUTO, true)), Map.entry("penguin", Map.entry(PENGUIN, true)), Map.entry("bow", Map.entry(BOW, false)),
      Map.entry("deepbow", Map.entry(DEEP_BOW, false)), Map.entry("hearthands", Map.entry(HEART_HANDS, false)), Map.entry("hug", Map.entry(HUG, false)),
      Map.entry("payrespects", Map.entry(PAY_RESPECTS, false)), Map.entry("salute", Map.entry(SALUTE, false)), Map.entry("shrug", Map.entry(SHRUG, false)),
      Map.entry("headbang", Map.entry(HEADBANG, true)), Map.entry("cheer", Map.entry(CHEER, true)), Map.entry("zombie", Map.entry(ZOMBIE, true)),
      Map.entry("tpose", Map.entry(TPOSE, false)), Map.entry("think", Map.entry(THINK, false)), Map.entry("robot", Map.entry(ROBOT, true))
   );

   private static float ease(float x) {
      return x * x * (3.0F - 2.0F * x);
   }

   /**
    * The value of one part at a time (beats); missing parts in a frame count as the neutral pose.
    * Keyframes are joined by a Catmull-Rom curve, so movements flow through the poses instead of
    * stopping at every keyframe; the start and end of a one-shot emote still ease in and out.
    */
   private static float[] sample(List<Frame> frames, String part, float t, boolean loop) {
      Frame first = frames.get(0);
      Frame last = frames.get(frames.size() - 1);
      int count = frames.size();
      if (loop) {
         float len = last.t - first.t;
         t = first.t + (((t - first.t) % len) + len) % len;
      } else {
         t = Math.max(first.t, Math.min(last.t, t));
      }

      int n = SINGLE.contains(part) ? 1 : 3;
      for (int i = 0; i < count - 1; i++) {
         Frame a = frames.get(i);
         Frame b = frames.get(i + 1);
         if (t >= a.t && t <= b.t) {
            float k = b.t == a.t ? 0.0F : (t - a.t) / (b.t - a.t);
            Frame pa = i > 0 ? frames.get(i - 1) : loop && count > 2 ? frames.get(count - 2) : a;
            Frame nb = i + 2 < count ? frames.get(i + 2) : loop && count > 2 ? frames.get(1) : b;
            float[] v0 = pa.parts.getOrDefault(part, new float[n]);
            float[] v1 = a.parts.getOrDefault(part, new float[n]);
            float[] v2 = b.parts.getOrDefault(part, new float[n]);
            float[] v3 = nb.parts.getOrDefault(part, new float[n]);
            boolean ends = !loop && (i == 0 || i == count - 2);
            float[] out = new float[n];
            if (b.ease != null) {
               float e = Easing.apply(b.ease, k);
               for (int j = 0; j < n; j++) {
                  out[j] = v1[j] + (v2[j] - v1[j]) * e;
               }

               return out;
            }

            for (int j = 0; j < n; j++) {
               if (ends) {
                  out[j] = v1[j] + (v2[j] - v1[j]) * ease(k);
               } else {
                  float k2 = k * k;
                  float k3 = k2 * k;
                  out[j] = 0.5F * (2.0F * v1[j] + (-v0[j] + v2[j]) * k + (2.0F * v0[j] - 5.0F * v1[j] + 4.0F * v2[j] - v3[j]) * k2 + (-v0[j] + 3.0F * v1[j] - 3.0F * v2[j] + v3[j]) * k3);
               }
            }

            return out;
         }
      }

      return last.parts.getOrDefault(part, new float[n]);
   }

   /** Menu preview: the emote shown on the "You" figure (only that render state, nobody really emotes). */
   private static volatile Emote menuPreview;
   private static long menuPreviewSince;
   private static final Map<Object, Emote> PREVIEW_STATES = java.util.Collections.synchronizedMap(new WeakHashMap<>());

   private static Emote lastPreviewed;

   /** An emote is shown on the menu figure right now (it may grow or fly: the figure is drawn smaller). */
   public static boolean menuPreviewing() {
      return menuPreview != null;
   }

   public static void setMenuPreview(Emote e) {
      if (e != null && e != lastPreviewed) {
         menuPreviewSince = System.currentTimeMillis();
         lastPreviewed = e;
      }

      menuPreview = e;
   }

   /** Called while the menu builds its preview figure. */
   public static void tagPreviewState(Object state) {
      Emote e = menuPreview;
      if (e != null) {
         PREVIEW_STATES.put(state, e);
      } else {
         PREVIEW_STATES.remove(state);
      }
   }

   /** Id of the emote a player is doing now, or null. */
   public static String runningId(UUID who) {
      Playing p = PLAYING.get(who);
      return p == null ? null : p.emote.id;
   }

   public static float runningSeconds(UUID who) {
      Playing p = PLAYING.get(who);
      return p == null ? 0.0F : p.seconds(System.currentTimeMillis());
   }

   /** Big Head: only your head, three times as big, hopping around where you stand. */
   private static void bigHead(PlayerModel model, float t) {
      for (ModelPart part : new ModelPart[]{model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg}) {
         part.visible = false;
      }

      ModelPart head = model.head;
      float hop = Math.abs((float)Math.sin(t * 6.0)) * 3.0F;
      head.x = 0.0F;
      head.y = 24.0F - hop;
      head.z = 0.0F;
      head.xRot = 0.0F;
      head.yRot = (float)Math.sin(t * 2.0) * 0.6F;
      head.zRot = (float)Math.sin(t * 6.0) * 0.12F;
      head.xScale = 3.0F;
      head.yScale = 3.0F;
      head.zScale = 3.0F;
   }

   /** Called after the player model posed itself: an emote takes over the whole body. */
   public static void pose(PlayerModel model, Object state) {
      // The model is shared and parts may have been hidden by a troll emote of another player.
      for (ModelPart part : new ModelPart[]{model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg}) {
         part.visible = true;
      }

      // The model is shared: the last player's whole-body turn (backflip, cartwheel...) must not stay.
      model.root().resetPose();
      // The player model is shared: forget the last player's bends before posing this one.
      Bend.clear(model.rightArm, model.leftArm, model.rightLeg, model.leftLeg, model.body,
         model.rightSleeve, model.leftSleeve, model.rightPants, model.leftPants, model.jacket);
      Emote shown = PREVIEW_STATES.get(state);
      if (shown != null) {
         // Loop the first seconds (long emotes like the Griddy would otherwise never restart).
         float len = Math.max(1.0F, Math.min(shown.seconds() - 0.3F, 6.0F));
         poseAt(model, shown, 0.25F + (System.currentTimeMillis() - menuPreviewSince) / 1000.0F % len);
         return;
      }

      UUID who = STATE_OWNER.get(state);
      Playing p = who == null ? null : PLAYING.get(who);
      if (p == null) {
         return;
      }

      poseAt(model, p.emote, testTime >= 0.0F ? testTime : p.seconds(System.currentTimeMillis()));
   }

   /** Poses the model as the emote looks t seconds in (also used to export previews for the admin panel). */
   public static void poseAt(PlayerModel model, Emote emote, float t) {
      driven = 0;
      poseRaw(model, emote, t);
      if (!NO_AUTO_JOINTS.contains(emote.id)) {
         float lin = Math.min(1.0F, Math.min(t, emote.seconds - t) / 0.35F);
         if (lin > 0.0F) {
            autoJoints(model, lin * lin * (3.0F - 2.0F * lin));
         }
      }
   }

   /** Emotes whose straight limbs are the point (rotor arms, T-pose, stilts, noodles bend themselves). */
   private static final java.util.Set<String> NO_AUTO_JOINTS = java.util.Set.of("helicopter", "bighead", "tpose", "stilts", "noodle", "golem");
   /** Joints the emote itself moves (bits: 1 right elbow, 2 left elbow, 4 right knee, 8 left knee). */
   private static int driven;

   private static int bit(String track) {
      return switch (track) {
         case "rab" -> 1;
         case "lab" -> 2;
         case "rlb" -> 4;
         case "llb" -> 8;
         default -> 0;
      };
   }

   /**
    * The jointed body for every emote: an elbow or knee the emote doesn't move itself still follows the limb like
    * a real one: arms are never locked straight (they bend more when raised in front or swung), a leg swung back
    * lifts its heel and a leg lifted in front folds at the knee. Sleeves, trousers and armour bend with it.
    */
   private static void autoJoints(PlayerModel model, float w) {
      ModelPart[][] arms = {{model.rightArm, model.rightSleeve}, {model.leftArm, model.leftSleeve}};
      for (int i = 0; i < 2; i++) {
         if ((driven & (1 << i)) != 0 || Bend.angle(arms[i][0]) != null) {
            continue;
         }

         ModelPart a = arms[i][0];
         float out = Math.min(1.0F, Math.abs(a.zRot) / 1.4F);
         float forward = Math.max(0.0F, Math.min(1.0F, -a.xRot / 1.6F));
         float back = Math.max(0.0F, Math.min(1.0F, a.xRot / 1.0F));
         // relaxed arm: a slight bend; reaching forward / up: more; held straight out to the side: almost none
         float bend = (0.16F + 0.42F * forward * (1.0F - forward * 0.5F) + 0.12F * back) * (1.0F - 0.75F * out);
         Bend.set(arms[i][0], -bend * w);
         Bend.set(arms[i][1], -bend * w);
      }

      ModelPart[][] legs = {{model.rightLeg, model.rightPants}, {model.leftLeg, model.leftPants}};
      for (int i = 0; i < 2; i++) {
         if ((driven & (4 << i)) != 0 || Bend.angle(legs[i][0]) != null) {
            continue;
         }

         ModelPart l = legs[i][0];
         // swung back: the heel comes up; lifted forward: the shin hangs down (bends back against the thigh)
         float back = Math.max(0.0F, l.xRot);
         float front = Math.max(0.0F, -l.xRot);
         float bend = Math.min(1.2F, back * 0.55F) + Math.min(1.4F, front * 0.6F) * Math.min(1.0F, front / 0.6F);
         Bend.set(legs[i][0], bend * w);
         Bend.set(legs[i][1], bend * w);
      }
   }

   private static void poseRaw(PlayerModel model, Emote emote, float t) {
      // Into and out of the emote: a soft S-curve over 0.35 s instead of a straight 0.2 s fade.
      float lin = Math.min(1.0F, Math.min(t, emote.seconds - t) / 0.35F);
      if (lin <= 0.0F) {
         return;
      }

      float w = lin * lin * (3.0F - 2.0F * lin);

      if (emote.id.equals("bighead")) {
         bigHead(model, t);
         return;
      }

      if (EmotesExtra.has(emote.id)) {
         EmotesExtra.pose(model, emote.id, t, w);
         return;
      }

      // A remade emote from a file wins over the old built-in frames with the same id.
      EmoteFiles.Clip remade = EmoteFiles.get(emote.id);
      if (remade != null) {
         poseClip(model, remade, t, w);
         return;
      }

      float beat = t * emote.bpm / 60.0F;
      List<Frame> frames;
      boolean loop;
      switch (emote.id) {
         case "griddy" -> {
            frames = GRIDDY;
            loop = true;
         }
         case "twerk" -> {
            frames = TWERK;
            loop = true;
         }
         case "shout" -> {
            frames = SHOUT;
            loop = false;
         }
         case "squadkick" -> {
            frames = SQUAD_KICK;
            loop = true;
         }
         case "wave" -> {
            frames = WAVE;
            loop = false;
         }
         case "pray" -> {
            frames = PRAY;
            loop = false;
         }
         case "facepalm" -> {
            frames = FACEPALM;
            loop = false;
         }
         case "chill" -> {
            frames = CHILL;
            loop = false;
         }
         case "clap" -> {
            frames = CLAP;
            loop = true;
         }
         case "storytime" -> {
            frames = STORYTIME;
            loop = true;
         }
         default -> {
            Map.Entry<List<Frame>, Boolean> more = MORE.get(emote.id);
            if (more == null) {
               EmoteFiles.Clip clip = EmoteFiles.get(emote.id);
               if (clip != null) {
                  poseClip(model, clip, t, w);
               }

               return;
            }

            frames = more.getKey();
            loop = more.getValue();
         }
      }

      Map<String, ModelPart> parts = Map.of(
         "head", model.head, "body", model.body, "ra", model.rightArm, "la", model.leftArm, "rl", model.rightLeg, "ll", model.leftLeg
      );
      float glasses = 0.0F;
      if (emote.id.equals("griddy")) {
         // Blend into the "glasses" arms on every other bar (8 beats), smoothly over half a beat.
         float inBar = beat % 16.0F;
         glasses = inBar < 8.0F ? 0.0F : ease(Math.min(1.0F, Math.min(inBar - 8.0F, 16.0F - inBar) * 2.0F));
      }

      for (Frame fr : frames) {
         for (String k : fr.parts.keySet()) {
            driven |= bit(k);
         }
      }

      float[] root = new float[6];
      for (String name : PARTS) {
         float[] val = sample(frames, name, beat - LAG.get(name), loop);
         if (glasses > 0.0F && (name.equals("ra") || name.equals("la") || name.equals("head"))) {
            float[] g = sample(GRIDDY_GLASSES, name, beat - LAG.get(name), true);
            for (int j = 0; j < 3; j++) {
               val[j] += (g[j] - val[j]) * glasses;
            }
         }

         int ri = ROOT_PARTS.indexOf(name);
         if (ri >= 0) {
            root[ri] = val[0] * w;
         } else if (name.length() == 3 || name.equals("bb")) {
            // Elbow / knee / waist: the limb and its second skin layer bend together.
            float angle = val[0] * w;
            switch (name) {
               case "rab" -> {
                  Bend.set(model.rightArm, angle);
                  Bend.set(model.rightSleeve, angle);
               }
               case "lab" -> {
                  Bend.set(model.leftArm, angle);
                  Bend.set(model.leftSleeve, angle);
               }
               case "rlb" -> {
                  Bend.set(model.rightLeg, angle);
                  Bend.set(model.rightPants, angle);
               }
               case "llb" -> {
                  Bend.set(model.leftLeg, angle);
                  Bend.set(model.leftPants, angle);
               }
               default -> {
                  Bend.set(model.body, angle);
                  Bend.set(model.jacket, angle);
               }
            }
         } else if (name.equals("y")) {
            // The whole body bounces: every part's pivot moves together.
            float dy = val[0] * w;
            model.head.y = dy;
            model.body.y = dy;
            model.rightArm.y = 2.0F + dy;
            model.leftArm.y = 2.0F + dy;
            model.rightLeg.y = 12.0F + dy;
            model.leftLeg.y = 12.0F + dy;
         } else {
            set(parts.get(name), w, val[0], val[1], val[2]);
         }
      }

      if (emote.id.equals("squadkick")) {
         // Arms stay out over the neighbours' shoulders, swaying a little with the kicks.
         float sway = (float)Math.sin(beat * Math.PI) * 0.08F;
         set(model.rightArm, w, 0.0F, sway, 1.45F);
         set(model.leftArm, w, 0.0F, sway, -1.45F);
      }

      alive(model, t, w, root);
      root(model, root[0], root[1], root[2], root[3], root[4], root[5]);
   }

   private static final List<String> ROOT_PARTS = List.of("rx", "ry", "rz", "px", "py", "pz");

   /**
    * Makes every keyframed emote feel less stiff: slow breathing in the chest and shoulders, the hips
    * turning and dropping with the legs (weight shift), and the head staying level against it.
    */
   private static void alive(PlayerModel model, float t, float w, float[] root) {
      float breath = (float)Math.sin(t * Math.PI * 0.55) * w;
      model.body.xRot += 0.025F * breath;
      model.head.xRot -= 0.02F * breath;
      model.rightArm.zRot += 0.03F * breath;
      model.leftArm.zRot -= 0.03F * breath;
      float twist = (model.rightLeg.xRot - model.leftLeg.xRot) * 0.07F * w;
      float drop = (bend(model.rightLeg) - bend(model.leftLeg)) * 0.045F * w;
      root[1] += twist;
      root[2] += drop;
      model.head.yRot -= twist * 0.7F;
      model.head.zRot -= drop * 0.6F;
      // Real people keep their eyes level: the head turns back against small tilts of the whole body
      // (not on flips and spins, where it would look odd).
      if (Math.abs(root[0]) < 0.6F && Math.abs(root[2]) < 0.6F) {
         model.head.xRot -= root[0] * 0.35F * w;
         model.head.zRot -= root[2] * 0.45F * w;
      }

      // Arms swinging one way twist the chest a little the other way (counter-rotation).
      float swing = (model.rightArm.xRot - model.leftArm.xRot) * 0.04F * w;
      model.body.yRot -= swing;
      // Nobody holds perfectly still: tiny, slow, never-repeating drift on head and arms.
      float n1 = drift(t * 0.9F, 1.3F);
      float n2 = drift(t * 0.7F, 4.1F);
      model.head.yRot += n1 * 0.035F * w;
      model.head.xRot += n2 * 0.025F * w;
      model.rightArm.zRot += drift(t * 1.1F, 7.7F) * 0.02F * w;
      model.leftArm.zRot += drift(t * 1.05F, 2.9F) * 0.02F * w;
   }

   /** Smooth noise in -1..1: three sines with unrelated speeds, so it never visibly repeats. */
   private static float drift(float t, float seed) {
      return (float)(Math.sin(t * 1.0 + seed) * 0.5 + Math.sin(t * 2.31 + seed * 1.7) * 0.3 + Math.sin(t * 4.07 + seed * 2.3) * 0.2);
   }

   private static float bend(ModelPart part) {
      Float a = Bend.angle(part);
      return a == null ? 0.0F : a;
   }

   /** Turns / moves the whole body around the hips (the model's root part, so everything follows). */
   static void root(PlayerModel model, float rx, float ry, float rz, float px, float py, float pz) {
      if (rx == 0.0F && ry == 0.0F && rz == 0.0F && px == 0.0F && py == 0.0F && pz == 0.0F) {
         return;
      }

      ModelPart r = model.root();
      // The root turns around its own pivot; shift it so the hips (12 px down) stay where they are.
      org.joml.Vector3f hip = new org.joml.Vector3f(0.0F, 12.0F, 0.0F);
      org.joml.Vector3f turned = new org.joml.Matrix3f().rotationZYX(rz, ry, rx).transform(new org.joml.Vector3f(hip));
      r.x = hip.x - turned.x + px;
      r.y = hip.y - turned.y + py;
      r.z = hip.z - turned.z + pz;
      r.xRot = rx;
      r.yRot = ry;
      r.zRot = rz;
   }

   /** An emote from a Blockbench / GeckoLib animation file: every part has its own keyframe track. */
   private static void poseClip(PlayerModel model, EmoteFiles.Clip clip, float t, float w) {
      Map<String, ModelPart> parts = Map.of(
         "head", model.head, "body", model.body, "ra", model.rightArm, "la", model.leftArm, "rl", model.rightLeg, "ll", model.leftLeg
      );
      float[] root = new float[6];
      for (Map.Entry<String, List<Frame>> track : clip.tracks().entrySet()) {
         String name = track.getKey();
         driven |= bit(name);
         // head and arms follow the body a moment later (follow-through); legs never lag: feet planted on the ground must not slide
         float lag = name.equals("rl") || name.equals("ll") || name.equals("rlb") || name.equals("llb") ? 0.0F : LAG.getOrDefault(name, 0.0F) * 0.85F;
         float[] val = sample(track.getValue(), name, t - lag, clip.loop());
         int ri = ROOT_PARTS.indexOf(name);
         if (ri >= 0) {
            root[ri] = val[0] * w;
         } else if (name.equals("rab") || name.equals("lab") || name.equals("rlb") || name.equals("llb") || name.equals("bb")) {
            float angle = val[0] * w;
            switch (name) {
               case "rab" -> {
                  Bend.set(model.rightArm, angle);
                  Bend.set(model.rightSleeve, angle);
               }
               case "lab" -> {
                  Bend.set(model.leftArm, angle);
                  Bend.set(model.leftSleeve, angle);
               }
               case "rlb" -> {
                  Bend.set(model.rightLeg, angle);
                  Bend.set(model.rightPants, angle);
               }
               case "llb" -> {
                  Bend.set(model.leftLeg, angle);
                  Bend.set(model.leftPants, angle);
               }
               default -> {
                  Bend.set(model.body, angle);
                  Bend.set(model.jacket, angle);
               }
            }
         } else if (parts.containsKey(name)) {
            set(parts.get(name), w, val[0], val[1], val[2]);
         }
      }

      alive(model, t, w * 0.6F, root);
      root(model, root[0], root[1], root[2], root[3], root[4], root[5]);
   }
   private static void set(ModelPart part, float w, float x, float y, float z) {
      part.xRot += (x - part.xRot) * w;
      part.yRot += (y - part.yRot) * w;
      part.zRot += (z - part.zRot) * w;
   }
}
