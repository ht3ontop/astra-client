package com.astra.studio.cosmetic;

import java.util.Set;

final class PixelWear {
   static final Set<String> IDS = Set.of(
      "bee_hat",
      "bear_hat",
      "fox_hat",
      "axolotl_hat",
      "chick_nest",
      "cat_ears",
      "bunny_ears",
      "fox_ears",
      "wolf_ears",
      "panda_ears",
      "fox_tail",
      "cat_tail",
      "wolf_tail",
      "dragon_tail",
      "devil_tail",
      "bunny_tail",
      "sombrero",
      "top_hat",
      "cowboy_hat",
      "cap",
      "crown",
      "halo",
      "party_hat",
      "wizard_hat",
      "santa_hat",
      "chef_hat",
      "viking_helmet",
      "devil_horns",
      "headphones",
      "beanie",
      "pirate_hat",
      "graduation_cap",
      "propeller_cap",
      "antennae",
      "energy_ring",
      "snapback_back",
      "trapper_hat",
      "jewel_crown",
      "gaming_headset",
      "bucket_hat",
      "beret",
      "mushroom_cap",
      "pumpkin_head",
      "witch_hat",
      "ice_cream_hat",
      "vip_crown",
      "vip_kaiser_crown",
      "vip_daemon_crown",
      "vip_galaxie_crown",
      "vip_eis_crown",
      "sunglasses",
      "glasses_3d",
      "ski_goggles",
      "monocle",
      "eye_patch",
      "clown_nose",
      "mustache",
      "ninja_mask",
      "heart_glasses",
      "star_glasses",
      "round_glasses",
      "shutter_shades",
      "masquerade",
      "cyber_visor",
      "nerd_glasses",
      "aviator_glasses",
      "pixel_glasses",
      "neon_visor",
      "bandana_mask",
      "skull_mask",
      "snorkel",
      "vip_shades",
      "backpack",
      "jetpack",
      "quiver",
      "sword",
      "guitar_back",
      "skateboard_back",
      "scythe_back",
      "egg_basket",
      "surfboard_back",
      "vip_back_swords",
      "vip_back_axe",
      "vip_back_mace",
      "prem_pet_king",
      "prem_pet_cap",
      "prem_pet_shades",
      "prem_pet_scarf",
      "prem_pet_bow",
      "prem_pet_halo",
      "flower_crown",
      "blossom_crown",
      "swim_ring",
      "flamingo_ring"
   );
   private static final Cosmetics.Mat PANDA_INNER = Cosmetics.m(-11909552, -12830654, Cosmetics.Pattern.NOISE);

   private PixelWear() {
   }

   private static Cosmetics.Builder dome(Cosmetics.Builder b, Cosmetics.Mat m) {
      return b.box(-4.25F, -11.6F, -4.25F, 8.5F, 0.6F, 8.5F, m);
   }

   private static Cosmetics.Builder blush(Cosmetics.Builder b, float in, float y, float z) {
      return b.box(in, y, z - 0.06F, 1.3F, 0.7F, 0.12F, WalkingPets.BLUSH).box(-in - 1.3F, y, z - 0.06F, 1.3F, 0.7F, 0.12F, WalkingPets.BLUSH);
   }

   private static Cosmetics.Builder smile(Cosmetics.Builder b, float y, float z, float half, Cosmetics.Mat m) {
      return b.box(-half, y, z - 0.07F, 2.0F * half, 0.35F, 0.14F, m)
         .box(-half - 0.35F, y - 0.35F, z - 0.07F, 0.35F, 0.35F, 0.14F, m)
         .box(half, y - 0.35F, z - 0.07F, 0.35F, 0.35F, 0.14F, m);
   }

   static void bee(Cosmetics.Builder b) {
      dome(b, MoreCosmetics.BEE);
      WalkingPets.eyes(b, 1.5F, -10.1F, -5.0F, 1.5F, 1.9F, null);
      blush(b, 3.1F, -8.1F, -5.0F);
      smile(b, -7.7F, -5.0F, 0.55F, WalkingPets.MOUTH);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s * 1.7F - 0.25F, -13.2F, -3.5F, 0.5F, 1.8F, 0.5F, MoreCosmetics.BLACK)
            .box(s * 1.9F - 0.25F, -13.9F, -4.1F, 0.5F, 0.9F, 0.9F, MoreCosmetics.BLACK)
            .box(s * 2.0F - 0.55F, -14.6F, -4.8F, 1.1F, 1.1F, 1.1F, MoreCosmetics.BLACK);
      }

      b.group("left", -1.0F, -11.6F, 1.4F, 0.0F, 0.0F, 0.35F)
         .box(-5.2F, -0.15F, -2.2F, 5.2F, 0.3F, 3.2F, MoreCosmetics.BEE_WING)
         .box(-3.8F, -0.15F, 1.0F, 3.2F, 0.3F, 2.0F, MoreCosmetics.BEE_WING)
         .group("right", 1.0F, -11.6F, 1.4F, 0.0F, 0.0F, -0.35F)
         .box(0.0F, -0.15F, -2.2F, 5.2F, 0.3F, 3.2F, MoreCosmetics.BEE_WING)
         .box(0.6F, -0.15F, 1.0F, 3.2F, 0.3F, 2.0F, MoreCosmetics.BEE_WING)
         .anim((p, age, walk) -> {
            float f = (float)Math.sin(age * 1.1F) * 0.2F;
            p.get("left").zRot = 0.35F + f;
            p.get("right").zRot = -0.35F - f;
         })
         .done();
   }

   static void bear(Cosmetics.Builder b) {
      dome(b, MoreCosmetics.BEAR);

      for (int s = -1; s <= 1; s += 2) {
         b.box(s * 3.9F - 1.5F, -13.2F, -1.4F, 3.0F, 2.6F, 1.5F, MoreCosmetics.BEAR)
            .box(s * 3.9F - 1.0F, -13.6F, -1.3F, 2.0F, 0.4F, 1.3F, MoreCosmetics.BEAR)
            .box(s * 3.9F - 0.85F, -12.7F, -1.6F, 1.7F, 1.7F, 0.2F, MoreCosmetics.BEAR_LIGHT);
      }

      b.box(-2.0F, -9.0F, -6.6F, 4.0F, 2.6F, 1.6F, MoreCosmetics.BEAR_LIGHT)
         .box(-0.9F, -9.2F, -6.9F, 1.8F, 1.1F, 0.6F, MoreCosmetics.EYE_BLACK)
         .box(-0.15F, -8.1F, -6.68F, 0.3F, 0.8F, 0.1F, WalkingPets.MOUTH)
         .box(-0.95F, -7.4F, -6.68F, 1.9F, 0.3F, 0.1F, WalkingPets.MOUTH);
      WalkingPets.eyes(b, 2.1F, -10.2F, -5.0F, 1.3F, 1.5F, WalkingPets.BROWN_EYE);
      blush(b, 3.2F, -8.2F, -5.0F).done();
   }

   static void fox(Cosmetics.Builder b) {
      dome(b, MoreCosmetics.FOX_ORANGE);
      b.box(-1.7F, -9.1F, -7.6F, 3.4F, 1.3F, 2.6F, MoreCosmetics.FOX_ORANGE)
         .box(-1.7F, -7.8F, -7.6F, 3.4F, 1.0F, 2.6F, MoreCosmetics.SNOW)
         .box(-0.7F, -9.4F, -7.95F, 1.4F, 1.0F, 0.7F, MoreCosmetics.EYE_BLACK)
         .box(-5.7F, -8.4F, -4.4F, 0.9F, 2.0F, 2.4F, MoreCosmetics.SNOW)
         .box(4.8F, -8.4F, -4.4F, 0.9F, 2.0F, 2.4F, MoreCosmetics.SNOW);
      WalkingPets.slitEyes(b, 1.9F, -10.1F, -5.0F, 1.5F, 1.4F, TailsAndPets.OWL_EYE);

      for (int s = -1; s <= 1; s += 2) {
         float x = s * 3.4F;
         b.box(x - 1.6F, -13.1F, -1.4F, 3.2F, 1.8F, 1.5F, MoreCosmetics.FOX_ORANGE)
            .box(x - 1.15F, -14.5F, -1.3F, 2.3F, 1.4F, 1.3F, MoreCosmetics.FOX_ORANGE)
            .box(x - 0.65F, -15.6F, -1.2F, 1.3F, 1.1F, 1.1F, TailsAndPets.FOX_TIP)
            .box(x - 0.95F, -13.9F, -1.6F, 1.9F, 2.2F, 0.2F, TailsAndPets.FOX_INNER);
      }

      b.done();
   }

   static void axolotl(Cosmetics.Builder b) {
      dome(b, MoreCosmetics.AXO);

      for (int s = -1; s <= 1; s += 2) {
         float x = s < 0 ? -4.4F : 3.1F;
         b.box(x, -9.9F, -5.08F, 1.3F, 1.5F, 0.16F, MoreCosmetics.AXO_EYE)
            .box(x + 0.15F, -9.75F, -5.12F, 0.5F, 0.5F, 0.1F, WalkingPets.EYE_GLINT)
            .box(x + 0.75F, -8.95F, -5.12F, 0.3F, 0.3F, 0.1F, WalkingPets.EYE_GLINT);
      }

      blush(b, 2.9F, -7.9F, -5.0F);
      smile(b, -7.7F, -5.0F, 1.5F, MoreCosmetics.AXO_MOUTH);
      float[] y = new float[]{-10.4F, -8.9F, -7.4F};
      float[] turn = new float[]{0.6F, 0.15F, -0.3F};
      float[] len = new float[]{4.2F, 4.6F, 3.6F};

      for (int i = 0; i < 3; i++) {
         float l = len[i];
         b.group("gl" + i, 4.6F, y[i], 0.5F + i * 0.5F, 0.0F, -0.3F, -turn[i])
            .box(0.0F, -0.45F, -0.45F, l, 0.9F, 0.9F, MoreCosmetics.AXO)
            .box(0.9F, -1.2F, -0.2F, l - 0.5F, 2.4F, 0.4F, MoreCosmetics.AXO_GILL)
            .box(l - 0.1F, -0.6F, -0.3F, 0.9F, 1.2F, 0.6F, MoreCosmetics.AXO_GILL);
         b.group("gr" + i, -4.6F, y[i], 0.5F + i * 0.5F, 0.0F, 0.3F, turn[i])
            .box(-l, -0.45F, -0.45F, l, 0.9F, 0.9F, MoreCosmetics.AXO)
            .box(-l - 0.4F, -1.2F, -0.2F, l - 0.5F, 2.4F, 0.4F, MoreCosmetics.AXO_GILL)
            .box(-l - 0.8F, -0.6F, -0.3F, 0.9F, 1.2F, 0.6F, MoreCosmetics.AXO_GILL);
      }

      b.anim((p, age, walk) -> {
         for (int ix = 0; ix < 3; ix++) {
            float f = (float)Math.sin(age * 0.09F + ix * 0.8F) * 0.07F + walk * 0.1F;
            p.get("gl" + ix).zRot = -turn[ix] + f;
            p.get("gr" + ix).zRot = turn[ix] - f;
         }
      }).done();
   }

   static Cosmetics.Builder nest(Cosmetics.Builder b) {
      Cosmetics.Mat chick = SeasonCosmetics.CHICK;
      b.box(-4.6F, -9.0F, -4.6F, 9.2F, 1.4F, 9.2F, Cosmetics.STRAW)
         .box(-5.2F, -9.8F, -5.2F, 10.4F, 1.2F, 2.0F, Cosmetics.STRAW_STRAND)
         .box(-5.2F, -9.8F, 3.2F, 10.4F, 1.2F, 2.0F, Cosmetics.STRAW_STRAND)
         .box(-5.2F, -9.8F, -3.2F, 2.0F, 1.2F, 6.4F, Cosmetics.STRAW_STRAND)
         .box(3.2F, -9.8F, -3.2F, 2.0F, 1.2F, 6.4F, Cosmetics.STRAW_STRAND)
         .box(-5.9F, -9.5F, -4.4F, 3.0F, 0.4F, 0.4F, Cosmetics.STRAW_LIGHT)
         .box(3.6F, -9.1F, -5.7F, 0.4F, 0.4F, 2.4F, Cosmetics.STRAW_LIGHT)
         .box(3.4F, -9.6F, 4.2F, 2.8F, 0.4F, 0.4F, Cosmetics.STRAW_LIGHT)
         .box(-4.3F, -10.2F, 3.8F, 2.6F, 0.4F, 0.4F, Cosmetics.STRAW_LIGHT)
         .box(-1.2F, -10.1F, -4.9F, 2.8F, 0.4F, 0.4F, Cosmetics.STRAW_LIGHT)
         .box(-3.0F, -10.4F, 0.8F, 1.8F, 2.0F, 1.8F, SeasonCosmetics.EGG_B)
         .box(1.4F, -10.4F, 1.0F, 1.8F, 2.0F, 1.8F, SeasonCosmetics.EGG_A)
         .group("chick", 0.0F, -9.4F, -0.8F, 0.0F, 0.0F, 0.0F)
         .box(-1.7F, -2.6F, -1.6F, 3.4F, 2.6F, 3.4F, chick)
         .box(-0.6F, -2.2F, 1.7F, 1.2F, 1.0F, 0.7F, chick)
         .child("wl", "chick", 1.7F, -2.0F, 0.0F, 0.0F, 0.0F, -0.2F)
         .box(0.0F, 0.0F, -0.9F, 0.5F, 1.4F, 1.8F, chick)
         .child("wr", "chick", -1.7F, -2.0F, 0.0F, 0.0F, 0.0F, 0.2F)
         .box(-0.5F, 0.0F, -0.9F, 0.5F, 1.4F, 1.8F, chick)
         .child("chead", "chick", 0.0F, -2.5F, -0.5F, 0.0F, 0.0F, 0.0F)
         .box(-1.4F, -2.5F, -1.4F, 2.8F, 2.6F, 2.8F, chick)
         .box(-0.55F, -1.2F, -2.1F, 1.1F, 0.6F, 0.8F, SeasonCosmetics.BEAK)
         .box(-0.2F, -3.2F, -0.3F, 0.4F, 0.8F, 0.4F, chick)
         .box(0.2F, -2.9F, -0.1F, 0.4F, 0.5F, 0.4F, chick);
      WalkingPets.eyes(b, 0.45F, -1.95F, -1.4F, 0.75F, 0.85F, null);
      return b;
   }

   static void catEars(Cosmetics.Builder b) {
      for (int s = -1; s <= 1; s += 2) {
         float x = s * 2.75F;
         b.box(x - 1.45F, -9.7F, -1.5F, 2.9F, 1.9F, 1.1F, Cosmetics.FUR_DARK)
            .box(x - 1.0F, -10.9F, -1.45F, 2.0F, 1.2F, 1.0F, Cosmetics.FUR_DARK)
            .box(x - 0.5F, -11.8F, -1.4F, 1.0F, 0.9F, 0.9F, Cosmetics.FUR_DARK)
            .box(x - 0.85F, -10.4F, -1.65F, 1.7F, 2.4F, 0.2F, Cosmetics.PINK)
            .box(x - 0.4F, -11.0F, -1.6F, 0.8F, 0.6F, 0.2F, Cosmetics.PINK)
            .box(x - s * 0.75F - 0.35F, -9.0F, -1.8F, 0.7F, 1.0F, 0.2F, Cosmetics.FUR_DARK);
      }

      b.done();
   }

   static Cosmetics.Builder bunnyEars(Cosmetics.Builder b) {
      for (int s = -1; s <= 1; s += 2) {
         b.group(s < 0 ? "left" : "right", s * 2, -8.0F, 0.0F, 0.0F, 0.0F, s * 0.12F)
            .box(-1.1F, -6.4F, -0.5F, 2.2F, 6.4F, 1.0F, Cosmetics.BUNNY)
            .box(-0.7F, -7.3F, -0.45F, 1.4F, 0.9F, 0.9F, Cosmetics.BUNNY)
            .box(-0.6F, -6.2F, -0.7F, 1.2F, 5.4F, 0.2F, Cosmetics.PINK)
            .box(-1.4F, -0.9F, -0.8F, 2.8F, 0.9F, 1.6F, Cosmetics.BUNNY);
      }

      return b;
   }

   static Cosmetics.Builder foxEars(Cosmetics.Builder b) {
      for (int s = -1; s <= 1; s += 2) {
         b.group(s < 0 ? "right" : "left", s * 2.7F, -8.0F, 0.0F, 0.0F, 0.0F, s * 0.25F)
            .box(-1.6F, -1.6F, -0.6F, 3.2F, 1.6F, 1.2F, TailsAndPets.FOX_FUR)
            .box(-1.15F, -2.9F, -0.55F, 2.3F, 1.3F, 1.1F, TailsAndPets.FOX_FUR)
            .box(-0.7F, -3.9F, -0.5F, 1.4F, 1.0F, 1.0F, TailsAndPets.FOX_TIP)
            .box(-0.3F, -4.5F, -0.4F, 0.6F, 0.6F, 0.8F, TailsAndPets.FOX_TIP)
            .box(-0.95F, -2.5F, -0.8F, 1.9F, 2.4F, 0.2F, TailsAndPets.FOX_INNER)
            .box(-1.1F, -0.9F, -0.95F, 0.7F, 0.9F, 0.2F, TailsAndPets.FOX_INNER)
            .box(0.4F, -0.9F, -0.95F, 0.7F, 0.9F, 0.2F, TailsAndPets.FOX_INNER);
      }

      return b;
   }

   static Cosmetics.Builder wolfEars(Cosmetics.Builder b) {
      for (int s = -1; s <= 1; s += 2) {
         b.group(s < 0 ? "right" : "left", s * 2.8F, -8.0F, 0.3F, -0.08F, 0.0F, s * 0.15F)
            .box(-1.5F, -1.9F, -0.6F, 3.0F, 1.9F, 1.2F, TailsAndPets.WOLF_FUR)
            .box(-1.1F, -3.4F, -0.55F, 2.2F, 1.5F, 1.1F, TailsAndPets.WOLF_FUR)
            .box(-0.7F, -4.6F, -0.5F, 1.4F, 1.2F, 1.0F, TailsAndPets.WOLF_FUR)
            .box(-0.3F, -5.2F, -0.4F, 0.6F, 0.6F, 0.8F, TailsAndPets.WOLF_FUR)
            .box(-0.85F, -3.2F, -0.8F, 1.7F, 3.0F, 0.2F, TailsAndPets.WOLF_INNER)
            .box(-0.35F, -1.2F, -0.95F, 0.7F, 1.2F, 0.2F, TailsAndPets.WOLF_TIP);
      }

      return b;
   }

   static Cosmetics.Builder pandaEars(Cosmetics.Builder b) {
      for (int s = -1; s <= 1; s += 2) {
         b.group(s < 0 ? "right" : "left", s * 3.3F, -8.0F, 0.0F, 0.0F, 0.0F, s * 0.2F)
            .box(-1.5F, -2.3F, -0.6F, 3.0F, 2.2F, 1.2F, TailsAndPets.PANDA)
            .box(-1.05F, -2.8F, -0.55F, 2.1F, 0.5F, 1.1F, TailsAndPets.PANDA)
            .box(-0.8F, -1.9F, -0.75F, 1.6F, 1.5F, 0.2F, PANDA_INNER);
      }

      return b;
   }
}
