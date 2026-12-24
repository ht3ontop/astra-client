package com.astra.studio.fun;

import java.util.ArrayList;
import java.util.List;
import com.astra.studio.config.ModConfig;
import com.astra.studio.sound.OwnSounds;
import com.astra.studio.sound.SoundCatalog;
import com.astra.studio.sound.SoundStyles;
import com.astra.studio.ui.Lang;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;

public final class KillSounds {
   public static final List<KillSounds.Choice> MINECRAFT = List.of(
      vanilla("levelup", "Level up", "Level-Up", "entity.player.levelup", 1.0F),
      vanilla("xp", "XP ding", "XP-Ding", "entity.experience_orb.pickup", 1.0F),
      vanilla("pling", "Pling", "Pling", "block.note_block.pling", 1.5F),
      vanilla("bell", "Bell", "Glocke", "block.bell.use", 1.0F),
      vanilla("chime", "Crystal", "Kristall", "block.amethyst_block.chime", 1.0F),
      vanilla("anvil", "Anvil", "Amboss", "block.anvil.land", 0.9F),
      vanilla("totem", "Totem", "Totem", "item.totem.use", 1.0F),
      vanilla("thunder", "Thunder", "Donner", "entity.lightning_bolt.thunder", 1.0F),
      vanilla("explode", "Explosion", "Explosion", "entity.generic.explode", 1.0F),
      vanilla("firework", "Firework", "Feuerwerk", "entity.firework_rocket.large_blast", 1.0F),
      vanilla("wither", "Wither", "Wither", "entity.wither.death", 1.0F),
      vanilla("dragon", "Dragon", "Drache", "entity.ender_dragon.growl", 1.0F),
      vanilla("horn", "Horn", "Horn", "event.raid.horn", 1.0F),
      vanilla("portal", "End portal", "Endportal", "block.end_portal.spawn", 1.0F),
      vanilla("enderman", "Teleport", "Teleport", "entity.enderman.teleport", 1.0F),
      vanilla("crit", "Crit", "Crit", "entity.player.attack.crit", 1.0F),
      vanilla("villager", "Villager", "Dorfbewohner", "entity.villager.no", 1.0F)
   );
   public static final List<KillSounds.Choice> FROM_PACKS = fromPacks();
   public static int playsForTest;

   private static KillSounds.Choice vanilla(String id, String en, String de, String event, float pitch) {
      return new KillSounds.Choice(id, en, de, event, pitch, null);
   }

   private static List<KillSounds.Choice> fromPacks() {
      List<KillSounds.Choice> out = new ArrayList<>();

      for (SoundCatalog.Category c : List.of(SoundCatalog.Category.EXPLOSION, SoundCatalog.Category.HIT, SoundCatalog.Category.TOTEM)) {
         for (SoundCatalog.SoundStyle s : SoundStyles.of(c)) {
            if (!OwnSounds.isOwn(s)) {
               out.add(new KillSounds.Choice("pack:" + c.id + ":" + s.id(), c.en + " " + s.name(), c.de + " " + s.name(), null, 1.0F, s));
            }
         }
      }

      return List.copyOf(out);
   }

   public static boolean active() {
      return ModConfig.get().killSoundOn;
   }

   public static boolean mobs() {
      return active() && ModConfig.get().killSoundMobs;
   }

   public static void onKill() {
      if (active()) {
         play();
      }
   }

   public static KillSounds.Choice selected() {
      String id = ModConfig.get().killSound;

      for (KillSounds.Choice c : MINECRAFT) {
         if (c.id().equals(id)) {
            return c;
         }
      }

      for (KillSounds.Choice cx : FROM_PACKS) {
         if (cx.id().equals(id)) {
            return cx;
         }
      }

      for (KillSounds.Choice cxx : own()) {
         if (cxx.id().equals(id)) {
            return cxx;
         }
      }

      return MINECRAFT.get(0);
   }

   public static List<KillSounds.Choice> own() {
      List<KillSounds.Choice> out = new ArrayList<>();

      for (OwnSounds.Entry e : OwnSounds.list()) {
         out.add(new KillSounds.Choice("own:" + e.id, "★ " + e.name, "★ " + e.name, null, 1.0F, OwnSounds.playStyle(e)));
      }

      return out;
   }

   public static void play() {
      playsForTest++;
      ModConfig c = ModConfig.get();
      KillSounds.Choice choice = selected();
      float volume = c.killSoundVolume;
      float pitch = c.killSoundPitch * choice.pitch();
      if (!(volume <= 0.0F)) {
         if (choice.style() != null) {
            SoundStyles.playOnce(choice.style(), volume, pitch);
         } else {
            Minecraft.getInstance()
               .getSoundManager()
               .play(
                  new SimpleSoundInstance(
                     Identifier.withDefaultNamespace(choice.event()),
                     SoundSource.MASTER,
                     volume,
                     pitch,
                     SoundInstance.createUnseededRandom(),
                     false,
                     0,
                     Attenuation.NONE,
                     0.0,
                     0.0,
                     0.0,
                     true
                  )
               );
         }
      }
   }

   private KillSounds() {
   }

   public record Choice(String id, String en, String de, String event, float pitch, SoundCatalog.SoundStyle style) {
      public String label() {
         return Lang.t(this.en, this.de);
      }
   }
}
