package com.astra.studio.sound;

import java.util.List;
import java.util.regex.Pattern;

public final class SoundCatalog {
   public static final List<SoundCatalog.SoundStyle> ALL = List.of(
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION,
         "k1rbe_x_vanilla_enhanced_1",
         "Black 2",
         new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION, "pigblack", "Dark Gray 3", new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION,
         "swetsy_gray_pack",
         "Dusty Rose 2",
         new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION,
         "fwm_txp_service_3_2",
         "Extra 1",
         new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION,
         "pvp_essentials_plus_christmas_edition",
         "Extra 3",
         new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION,
         "cpvp_private_32x",
         "Lavender 3",
         new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION,
         "kesie_blueberry",
         "Lavender 5",
         new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION,
         "pink_distortion",
         "Light Pink 5",
         new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EXPLOSION, "dsakura_1", "Lilac", new String[]{"random/explode1", "random/explode2", "random/explode3", "random/explode4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.HIT,
         "swetsy_s_private_pack",
         "Extra 6",
         new String[]{"entity/player/attack/weak1", "entity/player/attack/weak2", "entity/player/attack/weak3", "entity/player/attack/weak4"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.HIT,
         "hsmonki_s_fortnite_pack_2",
         "Gray 2",
         new String[]{
            "entity/player/attack/crit1",
            "entity/player/attack/crit2",
            "entity/player/attack/crit3",
            "entity/player/attack/knockback1",
            "entity/player/attack/knockback2",
            "entity/player/attack/knockback3",
            "entity/player/attack/knockback4",
            "entity/player/attack/sweep1",
            "entity/player/attack/sweep2",
            "entity/player/attack/sweep3",
            "entity/player/attack/sweep4",
            "entity/player/attack/sweep5",
            "entity/player/attack/sweep6",
            "entity/player/attack/sweep7"
         }
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.HIT,
         "h1rx57_1_21_8",
         "Lavender 13",
         new String[]{
            "entity/player/attack/crit1",
            "entity/player/attack/crit2",
            "entity/player/attack/crit3",
            "entity/player/attack/sweep1",
            "entity/player/attack/sweep2",
            "entity/player/attack/sweep3",
            "entity/player/attack/sweep4",
            "entity/player/attack/sweep5",
            "entity/player/attack/sweep6",
            "entity/player/attack/sweep7"
         }
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.HIT,
         "dsakura_1",
         "Lilac",
         new String[]{
            "entity/player/attack/crit1",
            "entity/player/attack/crit2",
            "entity/player/attack/crit3",
            "entity/player/attack/knockback1",
            "entity/player/attack/knockback2",
            "entity/player/attack/knockback3",
            "entity/player/attack/knockback4",
            "entity/player/attack/strong1",
            "entity/player/attack/strong2",
            "entity/player/attack/strong3",
            "entity/player/attack/strong4",
            "entity/player/attack/strong5",
            "entity/player/attack/strong6",
            "entity/player/attack/sweep1",
            "entity/player/attack/sweep2",
            "entity/player/attack/sweep3",
            "entity/player/attack/sweep4",
            "entity/player/attack/sweep5",
            "entity/player/attack/sweep6",
            "entity/player/attack/sweep7",
            "entity/player/attack/weak1",
            "entity/player/attack/weak2",
            "entity/player/attack/weak3",
            "entity/player/attack/weak4"
         }
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.HURT,
         "pvp_essentials_plus_christmas_edition",
         "Extra 3",
         new String[]{"damage/fallsmall", "damage/hit1", "damage/hit2", "damage/hit3"}
      ),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.HURT, "pink_distortion", "Light Pink 5", new String[]{"damage/hit1", "damage/hit2", "damage/hit3"}),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.HURT, "dsakura_1", "Lilac", new String[]{"damage/fallbig", "damage/fallsmall", "damage/hit1", "damage/hit2", "damage/hit3"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.HURT, "bxzn_purple", "Lilac 6", new String[]{"damage/fallbig", "damage/fallsmall", "damage/hit1", "damage/hit2", "damage/hit3"}
      ),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.HURT, "fallen_angel", "Sky Blue 2", new String[]{"damage/hit1", "damage/hit2", "damage/hit3"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.PEARL, "anaturalist_cpvp", "Red", new String[]{"mob/endermen/portal", "mob/endermen/portal2"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.THROW, "pvp_essentials_plus_christmas_edition", "Extra 3", new String[]{"random/bow"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.THROW, "hsmonki_s_fortnite_pack_2", "Gray 2", new String[]{"random/bow"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.TOTEM, "pigblack", "Dark Gray 3", new String[]{"item/totem/use_totem"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.TOTEM, "scroutopia_v2", "Extra 2", new String[]{"item/totem/use_totem"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.TOTEM, "pvp_essentials_plus_christmas_edition", "Extra 3", new String[]{"item/totem/use_totem"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.TOTEM, "doge_gray_priv", "Extra 5", new String[]{"item/totem/use_totem"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.TOTEM, "dagga_edit", "Extra 8", new String[]{"item/totem/use_totem"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.TOTEM, "hsmonki_s_fortnite_pack_2", "Gray 2", new String[]{"item/totem/use_totem"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.TOTEM, "dsakura_1", "Lilac", new String[]{"item/totem/use_totem"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.TOTEM, "turks", "Lilac 4", new String[]{"item/totem/use_totem"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.EAT, "scroutopia_v2", "Extra 2", new String[]{"random/eat1", "random/eat2", "random/eat3"}),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EAT,
         "pvp_essentials_plus_christmas_edition",
         "Extra 3",
         new String[]{"random/drink", "random/eat1", "random/eat2", "random/eat3"}
      ),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.EAT, "hsmonki_s_fortnite_pack_2", "Gray 2", new String[]{"random/burp"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.EAT, "pink_distortion", "Light Pink 5", new String[]{"random/eat1", "random/eat2", "random/eat3"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.EAT, "dsakura_1", "Lilac", new String[]{"random/eat1", "random/eat2", "random/eat3"}),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.EAT, "turks", "Lilac 4", new String[]{"random/burp", "random/drink", "random/eat1", "random/eat2", "random/eat3"}
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.MACE,
         "testmasterpriv",
         "Extra 7",
         new String[]{
            "item/mace/smash_air1",
            "item/mace/smash_air2",
            "item/mace/smash_air3",
            "item/mace/smash_ground_heavy",
            "item/mace/smash_ground1",
            "item/mace/smash_ground2",
            "item/mace/smash_ground3",
            "item/mace/smash_ground4"
         }
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.MACE,
         "hsmonki_s_fortnite_pack_2",
         "Gray 2",
         new String[]{
            "item/mace/smash_air1",
            "item/mace/smash_air2",
            "item/mace/smash_air3",
            "item/mace/smash_ground_heavy",
            "item/mace/smash_ground1",
            "item/mace/smash_ground2",
            "item/mace/smash_ground3",
            "item/mace/smash_ground4"
         }
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.MACE,
         "cowarted_vanilla",
         "Lavender 2",
         new String[]{
            "item/mace/smash_air1",
            "item/mace/smash_air2",
            "item/mace/smash_air3",
            "item/mace/smash_ground_heavy",
            "item/mace/smash_ground1",
            "item/mace/smash_ground2",
            "item/mace/smash_ground3",
            "item/mace/smash_ground4"
         }
      ),
      new SoundCatalog.SoundStyle(
         SoundCatalog.Category.ANCHOR,
         "anaturalist_cpvp",
         "Red",
         new String[]{"block/respawn_anchor/charge1", "block/respawn_anchor/charge2", "block/respawn_anchor/charge3"}
      ),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.BREAKING, "hsmonki_s_fortnite_pack_2", "Gray 2", new String[]{"random/break"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.BREAKING, "cowarted_vanilla", "Lavender 2", new String[]{"random/break"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.XP, "05_25", "Extra 4", new String[]{"random/orb"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.XP, "h1rx57_1_21_8", "Lavender 13", new String[]{"random/levelup"}),
      new SoundCatalog.SoundStyle(SoundCatalog.Category.XP, "dsakura_1", "Lilac", new String[]{"random/levelup", "random/orb"})
   );

   private SoundCatalog() {
   }

   public static enum Category {
      EXPLOSION("explosion", "Explosion", "Explosion", "^random/explode\\d$"),
      HIT("hit", "Hit", "Schlagen", "^entity/player/attack/"),
      HURT("hurt", "Getting Hurt", "Getroffen werden", "^damage/"),
      PEARL("pearl", "Pearl Teleport", "Perlen-Teleport", "^mob/endermen/portal"),
      THROW("throw", "Throw (Pearl & Bow)", "Werfen (Perle & Bogen)", "^random/bow$"),
      TOTEM("totem", "Totem Pop", "Totem", "^item/totem/"),
      EAT("eat", "Eating & Drinking", "Essen & Trinken", "^random/(eat\\d|burp|drink)$"),
      MACE("mace", "Mace", "Mace", "^item/mace/"),
      SHIELD("shield", "Shield", "Schild", "^item/shield/"),
      ANCHOR("anchor", "Respawn Anchor", "Respawn Anchor", "^block/respawn_anchor/"),
      BREAKING("breaking", "Breaking", "Zerbrechen", "^(random/(break|glass\\d)|dig/glass\\d)$"),
      FIRE("fire", "Fire", "Feuer", "^fire/"),
      WEATHER("weather", "Rain & Thunder", "Regen & Donner", "^ambient/weather/"),
      CAVE("cave", "Cave Sounds", "Höhlen-Geräusche", "^ambient/cave/"),
      XP("xp", "XP & Level-Up", "XP & Level-Up", "^random/(orb|levelup)$"),
      OTHER("other", "Other Sounds", "Andere Sounds", ".");

      public final String id;
      public final String en;
      public final String de;
      public final Pattern pattern;

      private Category(String id, String en, String de, String pattern) {
         this.id = id;
         this.en = en;
         this.de = de;
         this.pattern = Pattern.compile(pattern);
      }

      public static SoundCatalog.Category of(String path) {
         for (SoundCatalog.Category c : values()) {
            if (c.pattern.matcher(path).find()) {
               return c;
            }
         }

         return OTHER;
      }
   }

   public record SoundStyle(SoundCatalog.Category category, String id, String name, String[] files) {
   }
}
