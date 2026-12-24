package com.astra.studio.sound;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.resources.sounds.Sound.Type;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;

public final class SoundStyles {
   private static volatile Map<Identifier, Identifier> active = Map.of();
   private static boolean bypass;
   private static volatile Set<SoundCatalog.Category> styled = Set.of();
   private static final Map<String, Integer> HIT_GROUPS = Map.of("strong", 6, "weak", 4, "crit", 3, "knockback", 4, "sweep", 7, "nodamage", 4);
   private static final Map<String, List<String>> HIT_FALLBACK = Map.of(
      "strong",
      List.of("knockback", "crit", "sweep", "weak"),
      "weak",
      List.of("strong", "knockback", "crit", "sweep"),
      "crit",
      List.of("strong", "knockback", "sweep"),
      "knockback",
      List.of("strong", "crit", "sweep"),
      "sweep",
      List.of("strong", "knockback", "crit"),
      "nodamage",
      List.of("weak", "strong", "knockback", "crit")
   );
   private static final Map<Identifier, SoundCatalog.Category> CATEGORY_CACHE = new ConcurrentHashMap<>();

   public static List<SoundCatalog.SoundStyle> of(SoundCatalog.Category category) {
      List<SoundCatalog.SoundStyle> out = new ArrayList<>();

      for (SoundCatalog.SoundStyle s : SoundCatalog.ALL) {
         if (s.category() == category) {
            out.add(s);
         }
      }

      out.addAll(OwnSounds.styles(category));
      return out;
   }

   public static String[] ownFiles(SoundCatalog.Category category) {
      if (category != SoundCatalog.Category.HIT) {
         TreeSet<String> files = new TreeSet<>();

         for (SoundCatalog.SoundStyle s : SoundCatalog.ALL) {
            if (s.category() == category) {
               files.addAll(List.of(s.files()));
            }
         }

         return files.toArray(String[]::new);
      } else {
         List<String> out = new ArrayList<>();

         for (Entry<String, Integer> g : HIT_GROUPS.entrySet()) {
            for (int i = 1; i <= g.getValue(); i++) {
               out.add("entity/player/attack/" + g.getKey() + i);
            }
         }

         return out.toArray(String[]::new);
      }
   }

   public static SoundCatalog.SoundStyle selected(SoundCatalog.Category category) {
      String id = ModConfig.get().soundStyles.get(category.id);
      if (id == null) {
         return null;
      } else {
         for (SoundCatalog.SoundStyle s : of(category)) {
            if (s.id().equals(id)) {
               return s;
            }
         }

         return null;
      }
   }

   public static void select(SoundCatalog.Category category, SoundCatalog.SoundStyle style) {
      if (style == null) {
         ModConfig.get().soundStyles.remove(category.id);
      } else {
         ModConfig.get().soundStyles.put(category.id, style.id());
      }

      refresh();
   }

   public static void refresh() {
      Map<Identifier, Identifier> map = new HashMap<>();
      Set<SoundCatalog.Category> withStyle = EnumSet.noneOf(SoundCatalog.Category.class);

      for (SoundCatalog.Category c : SoundCatalog.Category.values()) {
         SoundCatalog.SoundStyle s = selected(c);
         if (s != null) {
            withStyle.add(c);

            for (String f : s.files()) {
               map.put(Identifier.withDefaultNamespace(f), file(s, f));
            }

            if (c == SoundCatalog.Category.HIT) {
               fillMissingHits(s, map);
            }
         }
      }

      active = Map.copyOf(map);
      styled = Set.copyOf(withStyle);
   }

   public static boolean muteMinecraft(SoundCatalog.Category category) {
      return !ModConfig.get().soundKeepMinecraft.contains(category.id);
   }

   public static void setMuteMinecraft(SoundCatalog.Category category, boolean mute) {
      List<String> keep = ModConfig.get().soundKeepMinecraft;
      keep.remove(category.id);
      if (!mute) {
         keep.add(category.id);
      }
   }

   private static void fillMissingHits(SoundCatalog.SoundStyle s, Map<Identifier, Identifier> map) {
      Map<String, List<String>> have = new HashMap<>();

      for (String f : s.files()) {
         String name = f.substring(f.lastIndexOf(47) + 1).replaceAll("\\d+$", "");
         have.computeIfAbsent(name, k -> new ArrayList<>()).add(f);
      }

      for (Entry<String, Integer> g : HIT_GROUPS.entrySet()) {
         if (!have.containsKey(g.getKey())) {
            List<String> from = null;

            for (String alt : HIT_FALLBACK.get(g.getKey())) {
               if (have.containsKey(alt)) {
                  from = have.get(alt);
                  break;
               }
            }

            if (from != null) {
               for (int i = 1; i <= g.getValue(); i++) {
                  map.put(Identifier.withDefaultNamespace("entity/player/attack/" + g.getKey() + i), file(s, from.get((i - 1) % from.size())));
               }
            }
         }
      }
   }

   public static boolean hasStyle(SoundCatalog.Category category) {
      return selected(category) != null && AccessControl.isAllowed();
   }

   private static Identifier file(SoundCatalog.SoundStyle style, String file) {
      return Identifier.fromNamespaceAndPath("astrax", "s/" + style.category().id + "/" + style.id() + "/" + file);
   }

   public static Identifier replacement(Identifier soundId) {
      return !bypass && AccessControl.isAllowed() ? active.get(soundId) : null;
   }

   public static float volume(Identifier soundId) {
      if (!AccessControl.isAllowed()) {
         return 1.0F;
      } else {
         Map<String, Float> volumes = ModConfig.get().soundVolumes;
         if (volumes.isEmpty() && styled.isEmpty()) {
            return 1.0F;
         } else {
            SoundCatalog.Category c = categoryOf(soundId);
            if (c != null && c != SoundCatalog.Category.OTHER) {
               return !bypass && styled.contains(c) && soundId.getNamespace().equals("minecraft") && !active.containsKey(soundId) && muteMinecraft(c)
                  ? 0.0F
                  : volumes.getOrDefault(c.id, 1.0F);
            } else {
               return 1.0F;
            }
         }
      }
   }

   public static SoundCatalog.Category categoryOf(Identifier id) {
      if (id.getNamespace().equals("astrax")) {
         String[] parts = id.getPath().split("/", 3);
         if (parts.length >= 3 && parts[0].equals("s")) {
            for (SoundCatalog.Category c : SoundCatalog.Category.values()) {
               if (c.id.equals(parts[1])) {
                  return c;
               }
            }

            return null;
         } else {
            return null;
         }
      } else {
         return !id.getNamespace().equals("minecraft") ? null : CATEGORY_CACHE.computeIfAbsent(id, i -> SoundCatalog.Category.of(i.getPath()));
      }
   }

   private static List<String> vanillaFiles(SoundCatalog.Category category) {
      TreeSet<String> files = new TreeSet<>();

      for (SoundCatalog.SoundStyle s : of(category)) {
         files.addAll(List.of(s.files()));
      }

      return new ArrayList<>(files);
   }

   public static void preview(SoundCatalog.Category category, SoundCatalog.SoundStyle style) {
      Minecraft client = Minecraft.getInstance();
      List<String> files = style != null ? List.of(style.files()) : vanillaFiles(category);
      if (!files.isEmpty()) {
         String f = files.get(ThreadLocalRandom.current().nextInt(files.size()));
         Identifier id = style != null ? file(style, f) : Identifier.withDefaultNamespace(f);
         Sound sound = new Sound(id, r -> 1.0F, r -> 1.0F, 1, Type.FILE, false, false, 16);
         bypass = style == null;

         try {
            client.getSoundManager().play(new SoundStyles.Preview(sound));
         } finally {
            bypass = false;
         }
      }
   }

   public static void playOnce(SoundCatalog.SoundStyle style, float volume, float pitch) {
      String[] files = style.files();
      if (files.length != 0) {
         Identifier id = file(style, files[ThreadLocalRandom.current().nextInt(files.length)]);
         Minecraft.getInstance()
            .getSoundManager()
            .play(new SoundStyles.Preview(new Sound(id, r -> volume, r -> pitch, 1, Type.FILE, false, false, 16)));
      }
   }

   private SoundStyles() {
   }

   private static final class Preview extends AbstractSoundInstance {
      private final Sound fixed;

      Preview(Sound sound) {
         super(sound.getLocation(), SoundSource.MASTER, SoundInstance.createUnseededRandom());
         this.fixed = sound;
         this.sound = sound;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
      }

      public WeighedSoundEvents resolve(SoundManager soundManager) {
         this.sound = this.fixed;
         return new WeighedSoundEvents(this.identifier, null);
      }
   }
}
