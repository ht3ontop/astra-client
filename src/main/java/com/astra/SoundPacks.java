package com.astra;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Sound Packs: pick the sound of a hit, crit, explosion, totem pop... like any other style. Styles are Astra's own
 * sounds (in the jar, astra_sounds/<slot>/<name>.ogg), sound packs from the Astra server (style kinds snd_hit,
 * snd_crit... downloaded by AstraStyles: a .zip with assets/minecraft/sounds/...ogg) and your own .zip packs in
 * config/astra/sound_packs/<slot>/. "Off" mutes that sound. The picked files are copied into Astra's resource pack
 * when it is built; the game then reloads only its sounds (LiveStyles).
 */
public final class SoundPacks {
   public static final String DEFAULT = "Default";
   public static final String OFF = "Off";
   private static final long MAX_FILE = 8L * 1024 * 1024;

   public enum Slot {
      HIT("hit", "Hit", "entity/player/attack/strong1",
         new String[]{"entity/player/attack/strong", "entity/player/attack/weak", "entity/player/attack/knockback", "damage/hit"},
         new String[]{"entity.player.attack.strong", "entity.player.attack.weak", "entity.player.attack.knockback"},
         files("entity/player/attack/strong", 6, "entity/player/attack/weak", 4, "entity/player/attack/knockback", 4, "damage/hit", 3),
         "Bass", "Click", "Pling", "Punch"),
      CRIT("crit", "Crit", "entity/player/attack/crit1", new String[]{"entity/player/attack/crit"}, new String[]{"entity.player.attack.crit"},
         files("entity/player/attack/crit", 3), "Glitter", "Clink", "Pling", "Zap"),
      EXPLODE("explode", "Explosion", "random/explode1", new String[]{"random/explode"}, new String[]{"entity.generic.explode"},
         files("random/explode", 4), "Thunder", "Thud", "Bang"),
      TOTEM("totem", "Totem Pop", "item/totem/use_totem", new String[]{"item/totem/"}, new String[]{"item.totem.use"},
         new String[]{"item/totem/use_totem"}, "Chime", "Bell", "Pop"),
      MACE("mace", "Mace", "item/mace/smash_ground1", new String[]{"item/mace/"},
         new String[]{"item.mace.smash_air", "item.mace.smash_ground", "item.mace.smash_ground_heavy"},
         concat(files("item/mace/smash_air", 3, "item/mace/smash_ground", 4), "item/mace/smash_ground_heavy"), "Thunder", "Metal", "Slam"),
      EAT("eat", "Eating", "random/eat1", new String[]{"random/eat"}, new String[]{"entity.generic.eat"}, files("random/eat", 3), "Click"),
      BOW("bow", "Bow", "random/bow", new String[]{"random/bow"}, new String[]{"entity.arrow.shoot"}, new String[]{"random/bow"}, "Zap"),
      BREAK("break", "Item Break", "random/break", new String[]{"random/break"}, new String[]{"entity.item.break", "item.shield.break"},
         new String[]{"random/break"}, "Clink");

      public final String id;
      public final String label;
      /** Minecraft's own file for the Play button of "Default". */
      public final String sample;
      /** Sound files (under assets/minecraft/sounds/) a style of this slot may replace. */
      public final String[] prefixes;
      /** The sound events "Off" mutes. */
      public final String[] events;
      /** The files one of Astra's own sounds replaces (without .ogg). */
      public final String[] targets;
      /** Astra's own sounds of this slot (astra_sounds/<slot>/<lower case name>.ogg in the jar). */
      public final String[] builtIn;

      Slot(String id, String label, String sample, String[] prefixes, String[] events, String[] targets, String... builtIn) {
         this.id = id;
         this.label = label;
         this.sample = sample;
         this.prefixes = prefixes;
         this.events = events;
         this.targets = targets;
         this.builtIn = builtIn;
      }

      /** The style kind (server folder) of this slot. */
      public String kind() {
         return "snd_" + this.id;
      }

      boolean takes(String rel) {
         for (String p : this.prefixes) {
            if (rel.startsWith(p)) {
               return true;
            }
         }

         return false;
      }
   }

   private static String[] files(Object... nameCount) {
      List<String> out = new ArrayList<>();
      for (int i = 0; i < nameCount.length; i += 2) {
         for (int n = 1; n <= (Integer)nameCount[i + 1]; n++) {
            out.add(nameCount[i] + "" + n);
         }
      }

      return out.toArray(String[]::new);
   }

   private static String[] concat(String[] a, String... b) {
      String[] out = java.util.Arrays.copyOf(a, a.length + b.length);
      System.arraycopy(b, 0, out, a.length, b.length);
      return out;
   }

   /** One sound style. Default and Off have neither zip nor res; res = Astra's own sound in the jar; own = your own folder. */
   public record Style(String name, Path zip, String res, boolean own) {
   }

   private static Map<Slot, String> picks;
   // A HashMap, not an EnumMap: Slot's constants call files() here, so Slot is not ready while this class starts.
   private static final Map<Slot, List<Style>> CACHE = new java.util.HashMap<>();
   private static long cachedAt;

   private SoundPacks() {
   }

   private static Path config() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("sound_packs.json");
   }

   /** Your own sound packs: config/astra/sound_packs/<slot>/<name>.zip. */
   public static Path ownDir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("sound_packs");
   }

   private static synchronized Map<Slot, String> picks() {
      if (picks == null) {
         picks = new EnumMap<>(Slot.class);
         try {
            if (Files.isRegularFile(config())) {
               JsonObject o = JsonParser.parseString(Files.readString(config())).getAsJsonObject();
               for (Slot s : Slot.values()) {
                  if (o.has(s.id) && o.get(s.id).isJsonPrimitive()) {
                     picks.put(s, o.get(s.id).getAsString());
                  }
               }
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't read the sound pack choices: {}", e.toString());
         }
      }

      return picks;
   }

   public static synchronized String picked(Slot s) {
      return picks().getOrDefault(s, DEFAULT);
   }

   /** Picks a style for a slot and rebuilds Astra's pack (only the sounds reload). */
   public static void pick(Slot s, String name) {
      synchronized (SoundPacks.class) {
         if (name == null || DEFAULT.equals(name)) {
            picks().remove(s);
         } else {
            picks().put(s, name);
         }

         save();
      }

      rebuild();
   }

   private static synchronized void save() {
      try {
         JsonObject o = new JsonObject();
         picks().forEach((k, v) -> o.addProperty(k.id, v));
         Files.createDirectories(config().getParent());
         AtomicIo.writeString(config(), o.toString());
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save the sound pack choices: {}", e.toString());
      }
   }

   /** Rebuilds Astra's pack with the current looks so the sound change loads. */
   public static void rebuild() {
      Minecraft.getInstance().execute(() -> PackBuilder.applyAsync(
         AstraConfig.all(), VariantRegistry.get(), AstraConfig.toggles(), AstraConfig.shieldColor(), AstraConfig.disabledShieldColor(), AstraConfig.cobwebOpacity()
      ));
   }

   /** Default, Off, Astra's own sounds, the Astra server's packs, then your own (cached 2 s - the menu asks every frame). */
   public static synchronized List<Style> styles(Slot s) {
      long now = System.currentTimeMillis();
      if (now - cachedAt > 2000L) {
         CACHE.clear();
         cachedAt = now;
      }

      return CACHE.computeIfAbsent(s, k -> {
         List<Style> out = new ArrayList<>();
         out.add(new Style(DEFAULT, null, null, false));
         out.add(new Style(OFF, null, null, false));
         for (String n : k.builtIn) {
            out.add(new Style(n, null, "/astra_sounds/" + k.id + "/" + n.toLowerCase(Locale.ROOT) + ".ogg", false));
         }

         addZips(out, AstraStyles.dir().resolve(k.kind()), false);
         addZips(out, ownDir().resolve(k.id), true);
         return List.copyOf(out);
      });
   }

   private static void addZips(List<Style> out, Path dir, boolean own) {
      if (!Files.isDirectory(dir)) {
         return;
      }

      try (Stream<Path> files = Files.list(dir)) {
         for (Path f : files.sorted().toList()) {
            String n = f.getFileName().toString();
            if (Files.isRegularFile(f) && n.toLowerCase(Locale.ROOT).endsWith(".zip")) {
               String name = n.substring(0, n.length() - 4);
               if (out.stream().noneMatch(x -> x.name().equalsIgnoreCase(name))) {
                  out.add(new Style(name, f, null, own));
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.debug("Sound packs in {}: {}", dir, e.toString());
      }
   }

   public static Style find(Slot s, String name) {
      for (Style st : styles(s)) {
         if (st.name().equals(name)) {
            return st;
         }
      }

      return null;
   }

   /** Copies a .zip you dropped on the page into your own folder of that slot. Returns null or what's wrong. */
   public static String addOwn(Slot s, Path zip) {
      try {
         String n = zip.getFileName().toString();
         if (!n.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            return "Only .zip sound packs";
         }

         if (soundFiles(zip, s).isEmpty()) {
            return "No " + s.label.toLowerCase(Locale.ROOT) + " sounds in that pack";
         }

         Path dir = ownDir().resolve(s.id);
         Files.createDirectories(dir);
         Files.copy(zip, dir.resolve(n.replaceAll("[^A-Za-z0-9 _()+&'.-]", "_")), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
         rescan();
         return null;
      } catch (Exception e) {
         return e.getMessage() == null ? e.toString() : e.getMessage();
      }
   }

   /** The sound files of a style zip this slot uses: path under assets/minecraft/sounds/ (with .ogg). */
   static List<String> soundFiles(Path zip, Slot s) throws java.io.IOException {
      List<String> out = new ArrayList<>();
      try (ZipFile z = new ZipFile(zip.toFile())) {
         Enumeration<? extends ZipEntry> en = z.entries();
         while (en.hasMoreElements()) {
            String rel = rel(en.nextElement());
            if (rel != null && s.takes(rel)) {
               out.add(rel);
            }
         }
      }

      return out;
   }

   private static String rel(ZipEntry e) {
      String n = e.getName().replace('\\', '/');
      String head = "assets/minecraft/sounds/";
      if (e.isDirectory() || !n.startsWith(head) || !n.toLowerCase(Locale.ROOT).endsWith(".ogg") || n.contains("..") || n.contains("/._") || e.getSize() > MAX_FILE) {
         return null;
      }

      String rel = n.substring(head.length());
      return rel.matches("[a-z0-9_/.-]+") ? rel : null;
   }

   private static boolean ogg(byte[] b) {
      return b != null && b.length >= 4 && b.length <= MAX_FILE && b[0] == 'O' && b[1] == 'g' && b[2] == 'g' && b[3] == 'S';
   }

   private static byte[] readRes(String res) throws java.io.IOException {
      try (InputStream in = SoundPacks.class.getResourceAsStream(res)) {
         return in == null ? null : in.readNBytes((int)MAX_FILE + 1);
      }
   }

   /** Called while Astra's pack is built: copies the picked sounds in and mutes the slots set to Off. */
   static void writeInto(Path root) {
      waiting = false;
      rescan();
      try {
         List<String> muted = new ArrayList<>();
         Path sounds = root.resolve("assets/minecraft/sounds");
         for (Slot s : Slot.values()) {
            String name = picked(s);
            if (DEFAULT.equals(name)) {
               continue;
            }

            if (OFF.equals(name)) {
               muted.addAll(List.of(s.events));
               continue;
            }

            Style st = find(s, name);
            if (st == null) {
               waiting = true;
               continue; // not downloaded yet (or removed): Minecraft's own sound
            }

            try {
               if (st.res() != null) {
                  byte[] bytes = readRes(st.res());
                  if (ogg(bytes)) {
                     for (String t : s.targets) {
                        Path dest = sounds.resolve(t + ".ogg");
                        Files.createDirectories(dest.getParent());
                        Files.write(dest, bytes);
                     }
                  }
               } else if (st.zip() != null) {
                  try (ZipFile z = new ZipFile(st.zip().toFile())) {
                     Enumeration<? extends ZipEntry> en = z.entries();
                     while (en.hasMoreElements()) {
                        ZipEntry e = en.nextElement();
                        String rel = rel(e);
                        if (rel == null || !s.takes(rel)) {
                           continue;
                        }

                        byte[] bytes;
                        try (InputStream in = z.getInputStream(e)) {
                           bytes = in.readNBytes((int)MAX_FILE + 1);
                        }

                        if (ogg(bytes)) {
                           Path dest = sounds.resolve(rel);
                           Files.createDirectories(dest.getParent());
                           Files.write(dest, bytes);
                        }
                     }
                  }
               }
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Couldn't use the sound style {} ({}): {}", name, s.label, e.toString());
            }
         }

         if (!muted.isEmpty()) {
            // Merged with what CustomSounds wrote (your own totem sound wins over Off).
            Path json = root.resolve("assets/minecraft/sounds.json");
            JsonObject o = Files.isRegularFile(json) ? JsonParser.parseString(Files.readString(json)).getAsJsonObject() : new JsonObject();
            for (String ev : muted) {
               if (!o.has(ev)) {
                  JsonObject entry = new JsonObject();
                  entry.addProperty("replace", true);
                  entry.add("sounds", new JsonArray());
                  o.add(ev, entry);
               }
            }

            Files.createDirectories(json.getParent());
            AtomicIo.writeString(json, o.toString());
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't add the sound styles to the pack: {}", e.toString());
      }
   }

   /** The Play button: plays a sound of that style once (also before it is picked). */
   public static void preview(Slot s, Style st) {
      if (st == null || OFF.equals(st.name())) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      Thread t = new Thread(() -> {
         try {
            byte[] bytes = null;
            if (st.res() != null) {
               bytes = readRes(st.res());
            } else if (st.zip() != null) {
               bytes = fromZip(s, st.zip());
            } else {
               // Default: Minecraft's own file (from the game itself, not from Astra's pack).
               var res = mc.getVanillaPackResources().getResource(net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                  Identifier.withDefaultNamespace("sounds/" + s.sample + ".ogg"));
               if (res != null) {
                  try (InputStream in = res.get()) {
                     bytes = in.readNBytes((int)MAX_FILE + 1);
                  }
               }
            }

            if (ogg(bytes)) {
               playBytes(bytes);
            } else if (st.zip() == null && st.res() == null) {
               mc.execute(() -> playEvent(s));
            }
         } catch (Exception e) {
            AstraClient.LOGGER.info("Sound preview failed: {}", e.toString());
         }
      }, "Astra sound preview");
      t.setDaemon(true);
      t.start();
   }

   private static byte[] fromZip(Slot s, Path zip) throws java.io.IOException {
      try (ZipFile z = new ZipFile(zip.toFile())) {
         List<ZipEntry> fit = new ArrayList<>();
         List<ZipEntry> first = new ArrayList<>();
         Enumeration<? extends ZipEntry> en = z.entries();
         while (en.hasMoreElements()) {
            ZipEntry e = en.nextElement();
            String rel = rel(e);
            if (rel != null && s.takes(rel)) {
               fit.add(e);
               if (rel.startsWith(s.prefixes[0])) {
                  first.add(e);
               }
            }
         }

         List<ZipEntry> from = first.isEmpty() ? fit : first;
         if (from.isEmpty()) {
            return null;
         }

         try (InputStream in = z.getInputStream(from.get(ThreadLocalRandom.current().nextInt(from.size())))) {
            return in.readNBytes((int)MAX_FILE + 1);
         }
      }
   }

   private static void playBytes(byte[] ogg) throws java.io.IOException {
      Path tmp = ownDir().resolve(".preview.ogg");
      Files.createDirectories(tmp.getParent());
      Files.write(tmp, ogg);
      com.astra.studio.sound.OwnSounds.Pcm pcm = com.astra.studio.sound.OwnSounds.decode(tmp);
      Minecraft.getInstance().execute(() -> {
         com.astra.studio.sound.OwnSounds.setPreview(pcm.samples(), pcm.rate());
         com.astra.studio.sound.SoundStyles.playOnce(com.astra.studio.sound.OwnSounds.previewStyle(), 1.0F, 1.0F);
      });
   }

   private static void playEvent(Slot s) {
      SoundEvent ev = SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(s.events[0]));
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, 1.0F, 1.0F));
   }

   private static volatile boolean waiting;

   /** After new downloads: builds the pack again when a picked sound wasn't here at the last build. */
   public static void retryMissing() {
      if (waiting) {
         rebuild();
      }
   }

   /** Drops the cached style lists (new downloads, a dropped pack, the game test). */
   public static synchronized void rescan() {
      cachedAt = 0L;
   }
}
