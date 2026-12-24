package com.astra.studio.cosmetic;

import net.minecraft.client.model.geom.ModelPart;

final class SeasonCosmetics {
   static final Cosmetics.Mat PUMPKIN = Cosmetics.dye(Cosmetics.m(-1082086, -2989812, Cosmetics.Pattern.STRIPES));
   static final Cosmetics.Mat PUMPKIN_DARK = Cosmetics.m(-4631541, -6536185, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat PUMPKIN_FACE = Cosmetics.glow(-10934, -3160, Cosmetics.Pattern.GRADIENT);
   static final Cosmetics.Mat STEM = Cosmetics.m(-10780885, -12361443, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat WITCH = Cosmetics.dye(Cosmetics.m(-13951681, -12965802, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat WITCH_BAND = Cosmetics.dye(Cosmetics.m(-7453460, -9819200, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat SKULL = Cosmetics.m(-922144, -2501954, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SKULL_DARK = Cosmetics.m(-15329765, -14408660, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SKULL_EYE = Cosmetics.dye(Cosmetics.glow(-49859, -24438, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat SCYTHE_POLE = Cosmetics.m(-12965344, -14017259, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat SCYTHE_BLADE = Cosmetics.m(-3550500, -7563357, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat SCYTHE_EDGE = Cosmetics.dye(Cosmetics.glow(-5215233, -1849089, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat CHICK = Cosmetics.dye(Cosmetics.m(-8115, -538322, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat BEAK = Cosmetics.m(-26066, -1671662, Cosmetics.Pattern.FLAT);
   static final Cosmetics.Mat EYE = Cosmetics.m(-15461350, -13619142, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat EGG_A = Cosmetics.dye(Cosmetics.m(-28744, -1, Cosmetics.Pattern.ZIGZAG));
   static final Cosmetics.Mat EGG_B = Cosmetics.m(-8599297, -1, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat EGG_C = Cosmetics.m(-4854134, -3462, Cosmetics.Pattern.STARS);
   static final Cosmetics.Mat SHELL = Cosmetics.m(-1814, -1319486, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat GRASS = Cosmetics.m(-9648572, -11821525, Cosmetics.Pattern.FEATHER);
   static final Cosmetics.Mat RING_A = Cosmetics.dye(Cosmetics.m(-42406, -1950146, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat RING_B = Cosmetics.m(-1, -1774347, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat FLAMINGO = Cosmetics.dye(Cosmetics.m(-32848, -41830, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat DIVE_RUBBER = Cosmetics.dye(Cosmetics.m(-14776091, -15374912, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat DIVE_GLASS = Cosmetics.m(-4198401, -1, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat BOARD = Cosmetics.dye(Cosmetics.m(-15219762, -6547, Cosmetics.Pattern.WAVES));
   static final Cosmetics.Mat BOARD_STRIPE = Cosmetics.m(-1, -986896, Cosmetics.Pattern.FLAT);
   static final Cosmetics.Mat WAFFLE = Cosmetics.m(-2055080, -4096203, Cosmetics.Pattern.WEAVE);
   static final Cosmetics.Mat ICE_PINK = Cosmetics.dye(Cosmetics.m(-24892, -31053, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat ICE_MINT = Cosmetics.m(-5639983, -7610179, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SPRINKLE = Cosmetics.m(-8115, -10827521, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat HEART = Cosmetics.dye(Cosmetics.glow(-50325, -34148, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat HEART_LIGHT = Cosmetics.glow(-11297, -1, Cosmetics.Pattern.FLAT);
   static final String[] HEART_ROWS = new String[]{
      ".###..###.", "##########", "##########", "##########", ".########.", "..######..", "...####...", "....##...."
   };

   static void register() {
      halloween();
      easter();
      summer();
      hearts();
   }

   private static void halloween() {
      Cosmetics.hat("pumpkin_head", "Pumpkin Head", "Kürbiskopf")
         .box(-5.0F, -9.0F, -5.0F, 10.0F, 9.4F, 10.0F, PUMPKIN)
         .box(-5.5F, -8.0F, -3.4F, 11.0F, 7.4F, 6.8F, PUMPKIN)
         .box(-3.4F, -8.0F, -5.5F, 6.8F, 7.4F, 11.0F, PUMPKIN)
         .box(-3.2F, -9.6F, -3.2F, 6.4F, 0.8F, 6.4F, PUMPKIN_DARK)
         .box(-0.9F, -11.6F, -0.9F, 1.8F, 2.2F, 1.8F, STEM)
         .box(-0.9F, -12.2F, -1.9F, 1.8F, 1.0F, 1.8F, STEM)
         .group("face", 0.0F, 0.0F, -5.6F, 0.0F, 0.0F, 0.0F)
         .box(-3.4F, -5.4F, 0.0F, 2.6F, 0.7F, 0.2F, PUMPKIN_FACE)
         .box(-3.0F, -6.1F, 0.0F, 1.8F, 0.7F, 0.2F, PUMPKIN_FACE)
         .box(-2.5F, -6.8F, 0.0F, 0.8F, 0.7F, 0.2F, PUMPKIN_FACE)
         .box(0.8F, -5.4F, 0.0F, 2.6F, 0.7F, 0.2F, PUMPKIN_FACE)
         .box(1.2F, -6.1F, 0.0F, 1.8F, 0.7F, 0.2F, PUMPKIN_FACE)
         .box(1.7F, -6.8F, 0.0F, 0.8F, 0.7F, 0.2F, PUMPKIN_FACE)
         .box(-0.5F, -4.3F, 0.0F, 1.0F, 0.8F, 0.2F, PUMPKIN_FACE)
         .box(-3.4F, -3.0F, 0.0F, 0.9F, 0.9F, 0.2F, PUMPKIN_FACE)
         .box(2.5F, -3.0F, 0.0F, 0.9F, 0.9F, 0.2F, PUMPKIN_FACE)
         .box(-2.8F, -2.4F, 0.0F, 5.6F, 1.0F, 0.2F, PUMPKIN_FACE)
         .box(-2.0F, -1.5F, 0.0F, 1.0F, 0.6F, 0.2F, PUMPKIN_FACE)
         .box(-0.4F, -1.5F, 0.0F, 1.0F, 0.6F, 0.2F, PUMPKIN_FACE)
         .box(1.2F, -1.5F, 0.0F, 1.0F, 0.6F, 0.2F, PUMPKIN_FACE)
         .done();
      Cosmetics.hat("witch_hat", "Witch Hat", "Hexenhut")
         .box(-7.2F, -8.4F, -7.2F, 14.4F, 0.6F, 14.4F, WITCH)
         .box(-6.2F, -8.7F, -6.2F, 12.4F, 0.4F, 12.4F, WITCH)
         .box(-4.4F, -11.0F, -4.4F, 8.8F, 2.6F, 8.8F, WITCH)
         .box(-4.6F, -9.9F, -4.6F, 9.2F, 1.2F, 9.2F, WITCH_BAND)
         .box(-1.1F, -10.2F, -4.85F, 2.2F, 1.8F, 0.3F, Cosmetics.GOLD)
         .box(-0.5F, -9.7F, -4.95F, 1.0F, 0.8F, 0.3F, WITCH_BAND)
         .group("tip", 0.0F, -11.0F, 0.2F, -0.14F, 0.0F, 0.0F)
         .box(-3.3F, -2.6F, -3.3F, 6.6F, 2.8F, 6.6F, WITCH)
         .child("tip2", "tip", 0.0F, -2.5F, 0.4F, -0.3F, 0.0F, 0.06F)
         .box(-2.2F, -2.6F, -2.2F, 4.4F, 2.8F, 4.4F, WITCH)
         .child("tip3", "tip2", 0.0F, -2.5F, 0.3F, -0.5F, 0.0F, 0.1F)
         .box(-1.2F, -2.6F, -1.2F, 2.4F, 2.8F, 2.4F, WITCH)
         .child("star", "tip3", 0.0F, -2.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.1F, 0.0F, -0.1F, 0.2F, 1.4F, 0.2F, Cosmetics.GOLD)
         .box(-0.7F, 1.3F, -0.25F, 1.4F, 1.4F, 0.5F, Cosmetics.HALO)
         .anim((p, age, walk) -> {
            float sway = (float)Math.sin(age * 0.12F) * 0.05F + walk * 0.12F;
            p.get("tip2").xRot = -0.3F - sway;
            p.get("tip3").xRot = -0.5F - sway * 1.6F;
            p.get("star").xRot = 0.9F + (float)Math.sin(age * 0.2F) * 0.25F;
         })
         .done();
      Cosmetics.Builder skull = Cosmetics.face("skull_mask", "Skull Mask", "Totenkopf-Maske")
         .box(-4.3F, -8.2F, -4.6F, 8.6F, 2.6F, 0.6F, SKULL)
         .box(-4.3F, -5.6F, -4.5F, 8.6F, 2.4F, 0.4F, SKULL_DARK)
         .box(-4.3F, -5.6F, -4.65F, 0.8F, 2.4F, 0.6F, SKULL)
         .box(3.5F, -5.6F, -4.65F, 0.8F, 2.4F, 0.6F, SKULL)
         .box(-0.7F, -5.6F, -4.75F, 1.4F, 1.6F, 0.7F, SKULL)
         .box(-4.3F, -3.4F, -4.65F, 8.6F, 1.2F, 0.6F, SKULL)
         .box(-0.6F, -4.0F, -4.6F, 1.2F, 0.9F, 0.4F, SKULL_DARK)
         .box(-3.2F, -2.2F, -4.5F, 6.4F, 1.8F, 0.4F, SKULL_DARK)
         .box(-4.5F, -7.6F, -4.3F, 0.3F, 0.8F, 8.6F, SKULL_DARK)
         .box(4.2F, -7.6F, -4.3F, 0.3F, 0.8F, 8.6F, SKULL_DARK)
         .box(-4.3F, -7.6F, 4.2F, 8.6F, 0.8F, 0.3F, SKULL_DARK);

      for (int i = 0; i < 5; i++) {
         skull.box(-2.9F + i * 1.2F, -2.2F, -4.65F, 0.95F, 0.85F, 0.5F, SKULL).box(-2.9F + i * 1.2F, -1.2F, -4.65F, 0.95F, 0.8F, 0.5F, SKULL);
      }

      skull.group("eyes", 0.0F, -4.6F, -4.65F, 0.0F, 0.0F, 0.0F)
         .box(-2.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.2F, SKULL_EYE)
         .box(1.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.2F, SKULL_EYE)
         .anim((p, age, walk) -> {
            float t = age % 90.0F;
            p.get("eyes").yScale = t < 5.0F ? Math.abs(t - 2.5F) / 2.5F : 1.0F;
         })
         .done();
      Cosmetics.back("scythe_back", "Reaper Scythe", "Sense")
         .box(-3.4F, 0.0F, -2.4F, 0.9F, 12.0F, 0.3F, Cosmetics.STRAP)
         .group("scythe", 0.0F, 5.5F, 2.9F, 0.0F, 0.0F, 0.55F)
         .box(-0.5F, -15.0F, 0.0F, 1.0F, 26.0F, 1.0F, SCYTHE_POLE)
         .box(-0.7F, -13.6F, -0.2F, 1.4F, 0.8F, 1.4F, Cosmetics.GOLD)
         .box(-0.7F, 10.4F, -0.2F, 1.4F, 0.8F, 1.4F, Cosmetics.GOLD)
         .box(0.5F, 1.5F, 0.2F, 2.2F, 0.7F, 0.6F, SCYTHE_POLE)
         .box(-1.0F, -16.2F, -0.1F, 4.2F, 2.6F, 1.2F, SCYTHE_BLADE)
         .box(3.0F, -15.7F, 0.1F, 3.2F, 2.2F, 0.8F, SCYTHE_BLADE)
         .box(6.0F, -14.8F, 0.2F, 2.4F, 2.0F, 0.6F, SCYTHE_BLADE)
         .box(8.2F, -13.6F, 0.3F, 1.6F, 1.8F, 0.4F, SCYTHE_BLADE)
         .box(9.4F, -12.2F, 0.35F, 0.9F, 1.6F, 0.3F, SCYTHE_BLADE)
         .box(0.6F, -13.6F, 0.2F, 2.8F, 0.45F, 0.6F, SCYTHE_EDGE)
         .box(3.2F, -13.5F, 0.25F, 3.0F, 0.45F, 0.5F, SCYTHE_EDGE)
         .box(6.0F, -12.8F, 0.3F, 2.3F, 0.45F, 0.4F, SCYTHE_EDGE)
         .box(8.1F, -11.8F, 0.35F, 1.4F, 0.45F, 0.3F, SCYTHE_EDGE)
         .done();
   }

   private static void easter() {
      PixelWear.nest(Cosmetics.hat("chick_nest", "Chick Nest", "Küken-Nest")).anim((p, age, walk) -> {
         ModelPart head = p.get("chead");
         head.yRot = (float)Math.sin(age * 0.05F) * 0.7F;
         head.xRot = (float)Math.max(0.0, Math.sin(age * 0.13F) - 0.8F) * 2.5F;
         boolean flap = age % 110.0F < 16.0F || walk > 0.5F;
         float f = flap ? Math.abs((float)Math.sin(age * 0.9F)) * 1.1F : 0.0F;
         p.get("wl").zRot = -0.2F - f;
         p.get("wr").zRot = 0.2F + f;
         p.get("chick").y = -9.4F - (flap ? Math.abs((float)Math.sin(age * 0.45F)) * 0.5F : 0.0F);
      }).done();
      Cosmetics.back("egg_basket", "Easter Basket", "Osterkorb")
         .box(-3.0F, 0.0F, -2.3F, 1.0F, 7.0F, 0.3F, Cosmetics.STRAP)
         .box(2.0F, 0.0F, -2.3F, 1.0F, 7.0F, 0.3F, Cosmetics.STRAP)
         .box(-3.8F, 3.4F, 2.3F, 7.6F, 6.8F, 4.6F, Cosmetics.STRAW)
         .box(-4.2F, 2.8F, 2.0F, 8.4F, 1.0F, 5.2F, Cosmetics.STRAW_STRAND)
         .box(-4.0F, 9.6F, 2.15F, 8.0F, 0.8F, 4.9F, Cosmetics.STRAW_STRAND)
         .box(-3.4F, 2.2F, 2.5F, 6.8F, 0.9F, 4.2F, GRASS)
         .box(-3.1F, 0.6F, 3.0F, 2.0F, 2.4F, 2.0F, EGG_A)
         .box(-0.9F, 0.1F, 3.6F, 2.1F, 2.7F, 2.1F, EGG_B)
         .box(1.4F, 0.8F, 2.9F, 1.9F, 2.2F, 1.9F, EGG_C)
         .box(-1.5F, 5.0F, 6.85F, 3.0F, 0.8F, 0.3F, Cosmetics.RIBBON_RED)
         .box(-0.5F, 4.6F, 6.95F, 1.0F, 1.6F, 0.4F, Cosmetics.RIBBON_RED)
         .done();
      Cosmetics.Builder egg = TailsAndPets.pet("pet_egg", "Easter Egg", "Osterei")
         .child("shell", "pet", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.8F, 1.8F, -1.8F, 3.6F, 0.7F, 3.6F, SHELL)
         .box(-2.3F, -1.0F, -2.3F, 4.6F, 2.9F, 4.6F, EGG_A)
         .box(-2.3F, -1.6F, -2.3F, 1.2F, 0.6F, 4.6F, SHELL)
         .box(1.1F, -1.6F, -2.3F, 1.2F, 0.6F, 4.6F, SHELL)
         .box(-0.5F, -1.5F, 1.2F, 1.0F, 0.6F, 1.1F, SHELL)
         .box(-0.9F, -1.35F, -2.32F, 0.7F, 0.4F, 0.5F, SHELL)
         .box(0.3F, -1.45F, -2.32F, 0.6F, 0.5F, 0.5F, SHELL)
         .child("chick", "pet", 0.0F, -1.2F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.3F, -2.2F, -1.3F, 2.6F, 2.6F, 2.6F, CHICK)
         .box(-0.5F, -1.1F, -1.95F, 1.0F, 0.6F, 0.8F, BEAK)
         .box(-1.15F, -1.75F, -1.36F, 0.75F, 0.85F, 0.2F, EYE)
         .box(0.4F, -1.75F, -1.36F, 0.75F, 0.85F, 0.2F, EYE)
         .box(-1.08F, -1.68F, -1.4F, 0.32F, 0.32F, 0.1F, WalkingPets.EYE_GLINT)
         .box(0.47F, -1.68F, -1.4F, 0.32F, 0.32F, 0.1F, WalkingPets.EYE_GLINT)
         .box(0.75F, -0.8F, -1.36F, 0.5F, 0.35F, 0.1F, WalkingPets.BLUSH)
         .box(-1.25F, -0.8F, -1.36F, 0.5F, 0.35F, 0.1F, WalkingPets.BLUSH)
         .box(1.25F, -0.7F, -0.6F, 0.4F, 0.9F, 1.2F, CHICK)
         .box(-1.65F, -0.7F, -0.6F, 0.4F, 0.9F, 1.2F, CHICK)
         .child("lid", "chick", 0.0F, -2.2F, 0.0F, 0.0F, 0.0F, 0.12F)
         .box(-1.6F, -0.9F, -1.6F, 3.2F, 1.0F, 3.2F, EGG_A)
         .box(-1.0F, -1.5F, -1.0F, 2.0F, 0.7F, 2.0F, SHELL);
      TailsAndPets.snore(egg, -5.0F).anim(TailsAndPets.hover(1.0F, 0.08F, 0.35F, 2.5F, 0.0F, (p, age, walk) -> {
         float calm = TailsAndPets.calm();
         ModelPart chick = p.get("chick");
         float t = age % 160.0F;
         float duck = t < 24.0F ? (float)Math.sin(t / 24.0F * Math.PI) : 0.0F;
         chick.y = -1.2F + Math.max(duck, 1.0F - calm) * 2.0F;
         chick.yRot = (float)Math.sin(age * 0.06F) * 0.6F * calm;
         p.get("lid").zRot = 0.12F + (float)Math.sin(age * 0.1F) * 0.05F;
      })).done();
   }

   private static void summer() {
      Cosmetics.Builder ring = Cosmetics.tail("swim_ring", "Swim Ring", "Schwimmreifen").group("ring", 0.0F, 9.6F, 0.0F, 0.0F, 0.0F, 0.0F);
      ring(ring, RING_A, RING_B);
      ring.anim((p, age, walk) -> bob(p.get("ring"), age, walk)).done();
      Cosmetics.Builder bird = Cosmetics.tail("flamingo_ring", "Flamingo Ring", "Flamingo-Reifen").group("ring", 0.0F, 9.6F, 0.0F, 0.0F, 0.0F, 0.0F);
      ring(bird, FLAMINGO, FLAMINGO);
      bird.box(-1.2F, -2.2F, 8.4F, 2.4F, 2.4F, 1.4F, FLAMINGO)
         .box(-0.8F, -3.2F, 8.9F, 1.6F, 1.6F, 1.2F, FLAMINGO)
         .child("neck", "ring", 0.0F, -1.0F, -8.2F, 0.0F, 0.0F, 0.0F)
         .box(-0.9F, -6.6F, -0.9F, 1.8F, 7.2F, 1.8F, FLAMINGO)
         .box(-1.1F, -8.6F, -2.2F, 2.2F, 2.2F, 3.2F, FLAMINGO)
         .box(-0.6F, -7.9F, -3.4F, 1.2F, 1.2F, 1.3F, BOARD_STRIPE)
         .box(-0.55F, -7.5F, -4.0F, 1.1F, 1.4F, 0.9F, EYE)
         .box(-1.2F, -8.1F, -1.5F, 0.15F, 0.6F, 0.6F, EYE)
         .box(1.05F, -8.1F, -1.5F, 0.15F, 0.6F, 0.6F, EYE)
         .anim((p, age, walk) -> {
            bob(p.get("ring"), age, walk);
            p.get("neck").xRot = (float)Math.sin(age * 0.1F) * 0.06F + walk * (float)Math.sin(age * 0.6F) * 0.08F;
         })
         .done();
      Cosmetics.face("snorkel", "Snorkel", "Taucherbrille")
         .box(-4.5F, -6.5F, -4.9F, 9.0F, 3.8F, 0.9F, DIVE_RUBBER)
         .box(-3.9F, -6.0F, -5.05F, 3.6F, 2.7F, 0.2F, DIVE_GLASS)
         .box(0.3F, -6.0F, -5.05F, 3.6F, 2.7F, 0.2F, DIVE_GLASS)
         .box(-1.0F, -3.4F, -5.2F, 2.0F, 1.2F, 1.2F, DIVE_RUBBER)
         .box(-4.5F, -5.5F, -4.4F, 0.3F, 1.2F, 8.8F, DIVE_RUBBER)
         .box(4.2F, -5.5F, -4.4F, 0.3F, 1.2F, 8.8F, DIVE_RUBBER)
         .box(-4.4F, -5.5F, 4.2F, 8.8F, 1.2F, 0.3F, DIVE_RUBBER)
         .box(4.6F, -11.0F, -2.6F, 1.0F, 9.6F, 1.0F, RING_A)
         .box(4.55F, -11.6F, -2.65F, 1.1F, 1.2F, 1.1F, BOARD_STRIPE)
         .box(4.6F, -1.9F, -4.8F, 1.0F, 0.9F, 3.0F, RING_A)
         .box(0.6F, -1.9F, -5.2F, 5.0F, 0.9F, 0.9F, RING_A)
         .box(-0.9F, -2.0F, -5.0F, 1.8F, 1.1F, 0.8F, SKULL_DARK)
         .done();
      Cosmetics.back("surfboard_back", "Surfboard", "Surfbrett")
         .box(-3.4F, 0.0F, -2.4F, 0.9F, 11.0F, 0.3F, Cosmetics.STRAP)
         .group("board", 0.0F, 4.5F, 2.6F, 0.0F, 0.0F, 0.28F)
         .box(-2.9F, -6.5F, 0.0F, 5.8F, 13.5F, 0.7F, BOARD)
         .box(-2.3F, -9.0F, 0.0F, 4.6F, 2.5F, 0.7F, BOARD)
         .box(-1.5F, -10.8F, 0.0F, 3.0F, 1.8F, 0.7F, BOARD)
         .box(-0.7F, -11.8F, 0.0F, 1.4F, 1.0F, 0.7F, BOARD)
         .box(-2.2F, 7.0F, 0.0F, 4.4F, 2.2F, 0.7F, BOARD)
         .box(-1.3F, 9.2F, 0.0F, 2.6F, 1.0F, 0.7F, BOARD)
         .box(-0.3F, -11.4F, 0.68F, 0.6F, 21.2F, 0.08F, BOARD_STRIPE)
         .box(-0.2F, 6.6F, 0.7F, 0.4F, 2.4F, 1.6F, RING_A)
         .done();
      Cosmetics.hat("ice_cream_hat", "Ice Cream Hat", "Eis-Hut")
         .box(-4.8F, -9.4F, -4.8F, 9.6F, 1.6F, 9.6F, ICE_PINK)
         .box(-5.0F, -8.0F, -3.2F, 0.6F, 2.0F, 1.6F, ICE_PINK)
         .box(-5.0F, -8.0F, 1.2F, 0.6F, 1.3F, 1.4F, ICE_PINK)
         .box(4.4F, -8.0F, -1.6F, 0.6F, 2.4F, 1.6F, ICE_PINK)
         .box(-2.6F, -8.0F, -5.0F, 1.6F, 1.5F, 0.6F, ICE_PINK)
         .box(1.6F, -8.0F, 4.4F, 1.6F, 2.0F, 0.6F, ICE_PINK)
         .box(-3.8F, -12.2F, -3.8F, 7.6F, 2.9F, 7.6F, ICE_PINK)
         .box(-2.0F, -12.4F, -3.95F, 0.8F, 0.3F, 0.3F, SPRINKLE)
         .box(1.4F, -11.2F, -3.95F, 0.3F, 0.8F, 0.3F, SPRINKLE)
         .box(-0.6F, -10.6F, -3.95F, 0.8F, 0.3F, 0.3F, SPRINKLE)
         .box(3.7F, -11.4F, 0.6F, 0.3F, 0.3F, 0.8F, SPRINKLE)
         .group("cone", 0.0F, -12.0F, 0.2F, -0.12F, 0.0F, 0.1F)
         .box(-3.2F, -2.4F, -3.2F, 6.4F, 2.6F, 6.4F, ICE_MINT)
         .box(-2.7F, -4.6F, -2.7F, 5.4F, 2.3F, 5.4F, WAFFLE)
         .box(-1.9F, -6.8F, -1.9F, 3.8F, 2.3F, 3.8F, WAFFLE)
         .box(-1.0F, -8.8F, -1.0F, 2.0F, 2.1F, 2.0F, WAFFLE)
         .box(-0.4F, -9.8F, -0.4F, 0.8F, 1.1F, 0.8F, WAFFLE)
         .done();
   }

   private static void ring(Cosmetics.Builder b, Cosmetics.Mat a, Cosmetics.Mat c) {
      b.box(-2.8F, -1.5F, -8.4F, 5.6F, 3.0F, 3.0F, a)
         .box(-2.8F, -1.5F, 5.4F, 5.6F, 3.0F, 3.0F, a)
         .box(-8.4F, -1.5F, -2.8F, 3.0F, 3.0F, 5.6F, a)
         .box(5.4F, -1.5F, -2.8F, 3.0F, 3.0F, 5.6F, a);

      for (int x = -1; x <= 1; x += 2) {
         for (int z = -1; z <= 1; z += 2) {
            b.box(x < 0 ? -5.8F : 2.8F, -1.45F, z < 0 ? -7.6F : 4.4F, 3.0F, 2.9F, 3.2F, c)
               .box(x < 0 ? -7.6F : 4.4F, -1.4F, z < 0 ? -5.8F : 2.8F, 3.2F, 2.8F, 3.0F, c);
         }
      }
   }

   private static void bob(ModelPart ring, float age, float walk) {
      ring.y = 9.6F + (float)Math.sin(age * 0.09F) * 0.15F - Math.abs((float)Math.sin(age * 0.33F)) * walk * 0.7F;
      ring.zRot = (float)Math.sin(age * 0.33F) * walk * 0.09F;
      ring.xRot = (float)Math.sin(age * 0.07F) * 0.02F;
   }

   private static void hearts() {
      half("heart_left", "Half Heart (Left)", "Halbes Herz (links)", 0);
      half("heart_right", "Half Heart (Right)", "Halbes Herz (rechts)", 5);
   }

   private static void half(String id, String en, String de, int from) {
      float px = 0.8F;
      float centre = from == 0 ? 10.5F : -10.5F;
      Cosmetics.Builder b = new Cosmetics.Builder(id, Cosmetics.Slot.AURA, Cosmetics.Anchor.BODY, en, de).group("heart", centre, -5.0F, 0.0F, 0.0F, 0.0F, 0.0F);

      for (int y = 0; y < HEART_ROWS.length; y++) {
         String row = HEART_ROWS[y].substring(from, from + 5);
         int a = row.indexOf(35);
         int e = row.lastIndexOf(35) + 1;
         b.box((a - 2.5F) * px, (y - 4) * px, -0.6F, (e - a) * px, px, 1.2F, HEART);
      }

      b.box((from == 0 ? -1.4F : 0.2F) * px, -2.9F * px, -0.7F, 1.2F * px, px, 1.4F, HEART_LIGHT);
      b.anim((p, age, walk) -> {
         ModelPart h = p.get("heart");
         h.y = -5.0F + (float)Math.sin(age * 0.09F) * 0.6F;
         h.yRot = (float)Math.sin(age * 0.05F) * 0.35F;
         float beat = age % 30.0F;
         float s = beat < 4.0F ? 1.0F + 0.12F * (float)Math.sin(beat / 4.0F * Math.PI) : 1.0F;
         h.xScale = h.yScale = h.zScale = s;
      }).done();
   }

   private SeasonCosmetics() {
   }
}
