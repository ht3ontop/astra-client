package com.astra.studio.cosmetic;

final class MoreCosmetics {
   static final Cosmetics.Mat BEE = Cosmetics.m(-868050, -14017006, Cosmetics.Pattern.BANDS);
   static final Cosmetics.Mat BEE_CUFF = Cosmetics.m(-5720, -863622, Cosmetics.Pattern.WEAVE);
   static final Cosmetics.Mat BEE_WING = Cosmetics.m(-721921, -3152139, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat BLACK = Cosmetics.m(-15066594, -14013904, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat EYE_WHITE = Cosmetics.m(-460552, -1776412, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat EYE_BLACK = Cosmetics.m(-15592940, -14277076, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BEAR = Cosmetics.m(-9747930, -11193575, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BEAR_DARK = Cosmetics.m(-11916265, -12967408, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BEAR_LIGHT = Cosmetics.m(-5866670, -7445440, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat FOX_ORANGE = Cosmetics.m(-1542870, -3580132, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SNOW = Cosmetics.m(-592138, -2302756, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat AXO = Cosmetics.dye(Cosmetics.m(-677944, -1668430, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat AXO_CUFF = Cosmetics.dye(Cosmetics.m(-7954, -673581, Cosmetics.Pattern.STRIPES));
   static final Cosmetics.Mat AXO_GILL = Cosmetics.dye(Cosmetics.m(-3646818, -2065736, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat AXO_EYE = Cosmetics.m(-14019536, -12705210, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat AXO_MOUTH = Cosmetics.dye(Cosmetics.m(-5225092, -7063446, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat ENERGY = Cosmetics.dye(Cosmetics.glow(-7651841, -2045697, Cosmetics.Pattern.VEINS));
   static final Cosmetics.Mat LEAVES = Cosmetics.m(-11556795, -13270993, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BLOSSOM = Cosmetics.dye(Cosmetics.m(-19503, -7956, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat BLOSSOM_CENTER = Cosmetics.m(-11205, -3958, Cosmetics.Pattern.SHINE);

   static void register() {
      PixelWear.bee(animalHat("bee_hat", "Bee Hat", "Bienen-Mütze", BEE, BEE_CUFF));
      PixelWear.bear(animalHat("bear_hat", "Bear Hat", "Bären-Mütze", BEAR, BEAR_DARK));
      PixelWear.fox(animalHat("fox_hat", "Fox Hat", "Fuchs-Mütze", FOX_ORANGE, SNOW));
      PixelWear.axolotl(animalHat("axolotl_hat", "Axolotl Hat", "Axolotl-Mütze", AXO, AXO_CUFF));
      BlockWear.energyRing(Cosmetics.hat("energy_ring", "Energy Ring", "Energie-Ring"));
      Cosmetics.Builder blossom = Cosmetics.hat("blossom_crown", "Blossom Crown", "Blüten-Kranz")
         .box(-4.75F, -7.6F, -4.75F, 9.5F, 0.9F, 0.6F, LEAVES)
         .box(-4.75F, -7.6F, 4.15F, 9.5F, 0.9F, 0.6F, LEAVES)
         .box(-4.75F, -7.6F, -4.15F, 0.6F, 0.9F, 8.3F, LEAVES)
         .box(4.15F, -7.6F, -4.15F, 0.6F, 0.9F, 8.3F, LEAVES);

      for (float x : new float[]{-3.0F, 0.0F, 3.0F}) {
         flowerFront(blossom, x, -7.6F, -4.9F, -1);
      }

      for (float x : new float[]{-2.0F, 2.0F}) {
         flowerFront(blossom, x, -7.6F, 4.9F, 1);
      }

      for (float z : new float[]{-1.5F, 2.0F}) {
         flowerSide(blossom, -4.9F, -7.6F, z, -1);
      }

      for (float z : new float[]{-2.0F, 1.5F}) {
         flowerSide(blossom, 4.9F, -7.6F, z, 1);
      }

      blossom.done();
      Cosmetics.artWings(
         "golden_wings", "Golden Wings", "Goldene Flügel", -1527760, c -> ArtWings.upwardFeathers(c, -1527760, -7710192, -5728), false, 0.28F, 0.1F, 0.1F
      );
      Cosmetics.artWings(
         "frost_dragon_wings",
         "Frost Dragon Wings",
         "Frost-Drachenflügel",
         -13722656,
         c -> ArtWings.dragon(c, -13722656, -7346433, -15443302, true, -6294785),
         false,
         0.35F,
         0.2F,
         0.07F
      );
      Cosmetics.artWings(
         "demon_wings", "Demon Wings", "Dämonenflügel", -7729136, c -> ArtWings.dragon(c, -7729136, -2080726, -15071738, false, 0), false, 0.35F, 0.2F, 0.07F
      );
      Cosmetics.artWings(
         "fairy_wings", "Fairy Wings", "Feenflügel", -8404737, c -> ArtWings.butterfly(c, -8404737, -14786616, -15451014, -871334, 1), false, 0.25F, 0.3F, 0.2F
      );
      Cosmetics.artWings(
         "lightning_wings",
         "Lightning Wings",
         "Blitzflügel",
         -10870872,
         c -> ArtWings.butterfly(c, -10870872, -14808512, -15596246, -1, 2),
         true,
         0.25F,
         0.3F,
         0.2F
      );
      Cosmetics.artWings(
         "phoenix_wings", "Phoenix Wings", "Phönixflügel", -38370, c -> ArtWings.upwardFeathers(c, -38370, -7726586, -8054), true, 0.28F, 0.14F, 0.12F
      );
      Cosmetics.artWings(
         "shadow_wings",
         "Shadow Wings",
         "Schattenflügel",
         -14013900,
         c -> ArtWings.spreadFeathers(c, -14013900, -16119282, -7705896),
         false,
         0.3F,
         0.12F,
         0.12F
      );
      Cosmetics.artWings("cosmic_wings", "Cosmic Wings", "Kosmos-Flügel", -12965238, ArtWings::cosmicFeathers, true, 0.3F, 0.12F, 0.12F);
      Cosmetics.artWings("crystal_wings", "Crystal Wings", "Kristallflügel", -9445121, c -> ArtWings.crystalShards(c, -9445121), false, 0.28F, 0.1F, 0.1F);
      Cosmetics.artCape("cape_rune", "Rune Cape", "Runen-Cape", -16110548, ArtCapes::rune, true);
      BlockGear.hearts(Cosmetics.face("heart_glasses", "Heart Glasses", "Herzbrille"));
      BlockGear.stars(Cosmetics.face("star_glasses", "Star Glasses", "Sternbrille"));
      BlockGear.round(Cosmetics.face("round_glasses", "Round Glasses", "Runde Brille"));
      BlockGear.shutter(Cosmetics.face("shutter_shades", "Shutter Shades", "Shutter-Brille"));
      BlockGear.masquerade(Cosmetics.face("masquerade", "Masquerade Mask", "Maskenball-Maske"));
      BlockGear.cyberVisor(Cosmetics.face("cyber_visor", "Cyber Visor", "Cyber-Visier"));
      Cosmetics.artWings("rainbow_wings", "Rainbow Wings", "Regenbogenflügel", -49088, ArtExtra::rainbowFeathers, false, 0.3F, 0.12F, 0.12F);
      Cosmetics.artWings("leaf_wings", "Leaf Wings", "Blattflügel", -12605371, ArtExtra::leafWings, false, 0.3F, 0.12F, 0.12F);
      Cosmetics.artWings("sakura_wings", "Sakura Wings", "Kirschblütenflügel", -544561, ArtExtra::sakuraWings, false, 0.3F, 0.12F, 0.12F);
      Cosmetics.artWings("mecha_wings", "Mecha Wings", "Mecha-Flügel", -6641992, ArtExtra::mechaWings, false, 0.32F, 0.08F, 0.1F);
      Cosmetics.artCape("cape_aurora", "Aurora Cape", "Polarlicht-Cape", -16378838, ArtExtra::aurora, true);
      Cosmetics.artCape("cape_sunset", "Sunset Cape", "Sonnenuntergang-Cape", -14017974, ArtExtra::sunset, true);
      Cosmetics.artCape("cape_neon_city", "Neon City Cape", "Neon-Stadt-Cape", -15464918, ArtExtra::neonCity, true);
      Cosmetics.artCape("cape_snowflakes", "Snowflake Cape", "Schneeflocken-Cape", -13997384, ArtExtra::snowflakes, true);
      Cosmetics.artCape("cape_wave", "Wave Cape", "Wellen-Cape", -14791030, ArtExtra::wave, true);
      Cosmetics.artCape("cape_pink_nebula", "Pink Nebula Cape", "Pinker-Nebel-Cape", -15070678, ArtExtra::pinkNebula, true);
      Cosmetics.artCape("cape_liquid", "Liquid Cape", "Liquid-Cape", -15070662, ArtExtra::liquid, true);
      Cosmetics.artCape("cape_hearts", "Hearts Cape", "Herzen-Cape", -41056, ArtExtra::hearts, true);
   }

   private static Cosmetics.Builder animalHat(String id, String en, String de, Cosmetics.Mat body, Cosmetics.Mat cuff) {
      return Cosmetics.hat(id, en, de).box(-5.0F, -11.0F, -5.0F, 10.0F, 5.5F, 10.0F, body).box(-5.25F, -6.75F, -5.25F, 10.5F, 1.5F, 10.5F, cuff);
   }

   private static void flowerFront(Cosmetics.Builder b, float x, float y, float z, int dir) {
      float zc = dir < 0 ? z - 0.6F : z;
      float zp = dir < 0 ? z - 0.4F : z;
      b.box(x - 0.5F, y - 0.5F, zc, 1.0F, 1.0F, 0.6F, BLOSSOM_CENTER)
         .box(x - 0.5F, y - 1.5F, zp, 1.0F, 1.0F, 0.4F, BLOSSOM)
         .box(x - 0.5F, y + 0.5F, zp, 1.0F, 1.0F, 0.4F, BLOSSOM)
         .box(x - 1.5F, y - 0.5F, zp, 1.0F, 1.0F, 0.4F, BLOSSOM)
         .box(x + 0.5F, y - 0.5F, zp, 1.0F, 1.0F, 0.4F, BLOSSOM);
   }

   private static void flowerSide(Cosmetics.Builder b, float x, float y, float z, int dir) {
      float xc = dir < 0 ? x - 0.6F : x;
      float xp = dir < 0 ? x - 0.4F : x;
      b.box(xc, y - 0.5F, z - 0.5F, 0.6F, 1.0F, 1.0F, BLOSSOM_CENTER)
         .box(xp, y - 1.5F, z - 0.5F, 0.4F, 1.0F, 1.0F, BLOSSOM)
         .box(xp, y + 0.5F, z - 0.5F, 0.4F, 1.0F, 1.0F, BLOSSOM)
         .box(xp, y - 0.5F, z - 1.5F, 0.4F, 1.0F, 1.0F, BLOSSOM)
         .box(xp, y - 0.5F, z + 0.5F, 0.4F, 1.0F, 1.0F, BLOSSOM);
   }

   private MoreCosmetics() {
   }
}
