package com.astra.studio.cosmetic;

import net.minecraft.client.model.geom.ModelPart;

final class FreshCosmetics {
   static final Cosmetics.Mat HS_BODY = Cosmetics.m(-15263972, -14013901, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat HS_PAD = Cosmetics.m(-13948109, -12961212, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat HS_RING = Cosmetics.dye(Cosmetics.glow(-16718337, -8630785, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat MIC_FOAM = Cosmetics.m(-15856110, -14935006, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BUCKET = Cosmetics.dye(Cosmetics.m(-1516350, -2701142, Cosmetics.Pattern.STITCH));
   static final Cosmetics.Mat BUCKET_BAND = Cosmetics.m(-12895420, -14013903, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat BERET = Cosmetics.dye(Cosmetics.m(-14734780, -14010794, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat BERET_DARK = Cosmetics.m(-15459796, -14933192, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat SHROOM = Cosmetics.dye(Cosmetics.m(-2937041, -4776932, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat SHROOM_SPOT = Cosmetics.m(-330002, -1449260, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SHROOM_GILL = Cosmetics.m(-1385536, -3294310, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat VISOR = Cosmetics.dye(Cosmetics.glow(-15138817, -14059009, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat VISOR_SCAN = Cosmetics.glow(-1, -2033665, Cosmetics.Pattern.FLAT);
   static final Cosmetics.Mat BANDANA = Cosmetics.dye(Cosmetics.m(-3790808, -723724, Cosmetics.Pattern.STARS));
   static final Cosmetics.Mat GUITAR = Cosmetics.dye(Cosmetics.m(-1754827, -8454144, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat PICKGUARD = Cosmetics.m(-657931, -2039584, Cosmetics.Pattern.FLAT);
   static final Cosmetics.Mat FRETBOARD = Cosmetics.m(-12703965, -13952233, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat STRINGS = Cosmetics.m(-2039584, -4342339, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat DECK = Cosmetics.m(-7508381, -9614271, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat DECK_ART = Cosmetics.dye(Cosmetics.m(-8630785, -16718337, Cosmetics.Pattern.ZIGZAG));
   static final Cosmetics.Mat GRIP = Cosmetics.m(-15066594, -14013904, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat WHEEL = Cosmetics.m(-2659, -8062, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat UFO_METAL = Cosmetics.m(-5194043, -8875876, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat UFO_DARK = Cosmetics.m(-12232092, -13154481, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat UFO_GLOW = Cosmetics.dye(Cosmetics.glow(-8978685, -16718218, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat UFO_DOME = Cosmetics.glow(-8331542, -5051406, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat ALIEN = Cosmetics.m(-8604862, -9920712, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat ALIEN_EYE = Cosmetics.m(-16053489, -14737622, Cosmetics.Pattern.SHINE);

   static void register() {
      hats();
      faces();
      backs();
      pets();
   }

   private static void hats() {
      Cosmetics.hat("gaming_headset", "Gaming Headset", "Gaming-Headset")
         .box(-4.6F, -9.3F, -1.2F, 9.2F, 1.1F, 2.4F, HS_BODY)
         .box(-3.6F, -8.5F, -1.0F, 7.2F, 0.5F, 2.0F, HS_PAD)
         .box(-5.2F, -8.4F, -1.1F, 1.0F, 3.4F, 2.2F, HS_BODY)
         .box(4.2F, -8.4F, -1.1F, 1.0F, 3.4F, 2.2F, HS_BODY)
         .box(-6.1F, -5.6F, -2.3F, 1.9F, 4.4F, 4.6F, HS_BODY)
         .box(4.2F, -5.6F, -2.3F, 1.9F, 4.4F, 4.6F, HS_BODY)
         .box(-4.6F, -5.3F, -2.0F, 0.4F, 3.8F, 4.0F, HS_PAD)
         .box(4.2F, -5.3F, -2.0F, 0.4F, 3.8F, 4.0F, HS_PAD)
         .box(-6.25F, -5.0F, -1.7F, 0.15F, 3.2F, 0.5F, HS_RING)
         .box(-6.25F, -5.0F, 1.2F, 0.15F, 3.2F, 0.5F, HS_RING)
         .box(-6.25F, -5.0F, -1.2F, 0.15F, 0.5F, 2.4F, HS_RING)
         .box(-6.25F, -2.3F, -1.2F, 0.15F, 0.5F, 2.4F, HS_RING)
         .box(6.1F, -5.0F, -1.7F, 0.15F, 3.2F, 0.5F, HS_RING)
         .box(6.1F, -5.0F, 1.2F, 0.15F, 3.2F, 0.5F, HS_RING)
         .box(6.1F, -5.0F, -1.2F, 0.15F, 0.5F, 2.4F, HS_RING)
         .box(6.1F, -2.3F, -1.2F, 0.15F, 0.5F, 2.4F, HS_RING)
         .group("mic", 5.1F, -2.6F, -2.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.3F, -0.3F, -3.4F, 0.6F, 0.6F, 3.6F, HS_BODY)
         .box(-2.7F, -0.25F, -3.7F, 2.7F, 0.5F, 0.5F, HS_BODY)
         .box(-3.7F, -0.55F, -3.95F, 1.1F, 1.1F, 1.0F, MIC_FOAM)
         .box(-3.75F, -0.15F, -4.0F, 0.15F, 0.3F, 0.3F, HS_RING)
         .anim((p, age, walk) -> p.get("mic").xRot = (float)Math.sin(age * 0.6F) * 0.05F * walk)
         .done();
      BlockWear.bucket(Cosmetics.hat("bucket_hat", "Bucket Hat", "Fischerhut"), BUCKET, BUCKET_BAND);
      BlockWear.beret(Cosmetics.hat("beret", "Beret", "Baskenmütze"), BERET, BERET_DARK);
      BlockWear.mushroom(Cosmetics.hat("mushroom_cap", "Mushroom Cap", "Pilz-Hut"), SHROOM, SHROOM_SPOT, SHROOM_GILL);
   }

   private static void faces() {
      Cosmetics.face("neon_visor", "Neon Visor", "Neon-Visier")
         .box(-4.6F, -5.4F, -4.75F, 9.2F, 1.8F, 0.4F, VISOR)
         .box(-4.9F, -5.75F, -4.85F, 9.8F, 0.35F, 0.5F, Cosmetics.FRAME)
         .box(-4.9F, -3.6F, -4.85F, 9.8F, 0.35F, 0.5F, Cosmetics.FRAME)
         .box(-4.9F, -5.4F, -4.6F, 0.35F, 0.6F, 4.6F, Cosmetics.FRAME)
         .box(4.55F, -5.4F, -4.6F, 0.35F, 0.6F, 4.6F, Cosmetics.FRAME)
         .group("scan", 0.0F, -4.5F, -4.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.6F, -0.75F, -0.08F, 1.2F, 1.5F, 0.1F, VISOR_SCAN)
         .anim((p, age, walk) -> {
            ModelPart scan = p.get("scan");
            scan.x = (float)Math.sin(age * 0.11F) * 3.5F;
         })
         .done();
   }

   private static void backs() {
      Cosmetics.back("guitar_back", "Electric Guitar", "E-Gitarre")
         .group("guitar", 0.0F, 6.5F, 2.6F, 0.0F, 0.0F, -0.6F)
         .box(-3.0F, 0.0F, 0.0F, 6.0F, 4.6F, 1.2F, GUITAR)
         .box(-2.3F, -1.3F, 0.0F, 4.6F, 1.4F, 1.2F, GUITAR)
         .box(-2.7F, -2.8F, 0.0F, 5.4F, 1.6F, 1.2F, GUITAR)
         .box(-1.6F, -0.6F, 1.2F, 3.2F, 3.6F, 0.1F, PICKGUARD)
         .box(-1.2F, -0.2F, 1.25F, 2.4F, 0.4F, 0.12F, Cosmetics.METAL)
         .box(-1.2F, 1.2F, 1.25F, 2.4F, 0.4F, 0.12F, Cosmetics.METAL)
         .box(-1.0F, 3.0F, 1.25F, 2.0F, 0.5F, 0.12F, Cosmetics.METAL)
         .box(1.6F, 2.5F, 1.25F, 0.5F, 0.5F, 0.15F, Cosmetics.GOLD)
         .box(1.6F, 3.4F, 1.25F, 0.5F, 0.5F, 0.15F, Cosmetics.GOLD)
         .box(-0.45F, -11.6F, 0.3F, 0.9F, 8.8F, 0.6F, Cosmetics.WOOD)
         .box(-0.45F, -11.6F, 0.9F, 0.9F, 8.8F, 0.1F, FRETBOARD)
         .box(-0.3F, -11.6F, 1.0F, 0.6F, 15.0F, 0.04F, STRINGS)
         .box(-0.75F, -13.6F, 0.2F, 1.5F, 2.0F, 0.8F, GUITAR)
         .box(-1.0F, -13.3F, 0.4F, 0.25F, 0.4F, 0.4F, Cosmetics.METAL)
         .box(0.75F, -12.6F, 0.4F, 0.25F, 0.4F, 0.4F, Cosmetics.METAL)
         .box(-1.0F, -12.4F, 0.4F, 0.25F, 0.4F, 0.4F, Cosmetics.METAL)
         .box(0.75F, -13.5F, 0.4F, 0.25F, 0.4F, 0.4F, Cosmetics.METAL)
         .box(-3.4F, -4.0F, -4.9F, 0.9F, 9.0F, 0.3F, Cosmetics.STRAP)
         .done();
      Cosmetics.Builder board = Cosmetics.back("skateboard_back", "Skateboard", "Skateboard")
         .box(-3.0F, 0.0F, -2.3F, 1.0F, 6.0F, 0.3F, Cosmetics.STRAP)
         .box(2.0F, 0.0F, -2.3F, 1.0F, 6.0F, 0.3F, Cosmetics.STRAP)
         .group("board", 0.0F, 0.6F, 2.3F, 0.0F, 0.0F, 0.08F)
         .box(-2.4F, 0.9F, 0.0F, 4.8F, 10.0F, 0.5F, DECK)
         .box(-2.1F, -0.3F, 0.25F, 4.2F, 1.3F, 0.5F, DECK)
         .box(-2.1F, 10.8F, 0.25F, 4.2F, 1.3F, 0.5F, DECK)
         .box(-2.2F, 1.6F, 0.5F, 4.4F, 8.6F, 0.08F, DECK_ART)
         .box(-2.3F, 1.0F, -0.05F, 4.6F, 9.8F, 0.05F, GRIP)
         .box(-1.8F, 2.0F, 0.55F, 3.6F, 0.6F, 0.6F, Cosmetics.METAL)
         .box(-1.8F, 9.0F, 0.55F, 3.6F, 0.6F, 0.6F, Cosmetics.METAL);
      float[][] wheels = new float[][]{{-2.2F, 2.3F}, {2.2F, 2.3F}, {-2.2F, 9.3F}, {2.2F, 9.3F}};

      for (int i = 0; i < wheels.length; i++) {
         board.child("w" + i, "board", wheels[i][0], wheels[i][1], 1.25F, 0.0F, 0.0F, 0.0F).box(-0.45F, -0.5F, -0.5F, 0.9F, 1.0F, 1.0F, WHEEL);
      }

      board.anim((p, age, walk) -> {
         float spin = age * walk * 0.9F;

         for (int ix = 0; ix < 4; ix++) {
            p.get("w" + ix).xRot = spin;
         }
      }).done();
   }

   private static void pets() {
      Cosmetics.Builder ufo = TailsAndPets.pet("pet_ufo", "Mini UFO", "Mini-UFO")
         .child("saucer", "pet", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-3.0F, -0.5F, -3.0F, 6.0F, 1.0F, 6.0F, UFO_METAL)
         .box(-2.2F, -1.1F, -2.2F, 4.4F, 0.6F, 4.4F, UFO_METAL)
         .box(-2.2F, 0.5F, -2.2F, 4.4F, 0.5F, 4.4F, UFO_DARK)
         .box(-1.2F, 1.0F, -1.2F, 2.4F, 0.4F, 2.4F, UFO_GLOW)
         .box(-1.5F, -1.5F, -1.5F, 3.0F, 0.4F, 3.0F, UFO_DOME)
         .box(-3.1F, -0.25F, -0.3F, 0.15F, 0.5F, 0.6F, UFO_GLOW)
         .box(2.95F, -0.25F, -0.3F, 0.15F, 0.5F, 0.6F, UFO_GLOW)
         .box(-0.3F, -0.25F, -3.1F, 0.6F, 0.5F, 0.15F, UFO_GLOW)
         .box(-0.3F, -0.25F, 2.95F, 0.6F, 0.5F, 0.15F, UFO_GLOW)
         .box(-2.3F, -0.25F, -2.3F, 0.4F, 0.5F, 0.4F, UFO_DOME)
         .box(1.9F, -0.25F, 1.9F, 0.4F, 0.5F, 0.4F, UFO_DOME)
         .box(1.9F, -0.25F, -2.3F, 0.4F, 0.5F, 0.4F, UFO_DOME)
         .box(-2.3F, -0.25F, 1.9F, 0.4F, 0.5F, 0.4F, UFO_DOME)
         .child("alien", "pet", 0.0F, -1.4F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.8F, -1.5F, -0.8F, 1.6F, 1.5F, 1.6F, ALIEN)
         .box(-1.05F, -1.75F, -0.95F, 2.1F, 1.2F, 1.9F, ALIEN)
         .box(-0.95F, -1.45F, -1.02F, 0.8F, 0.85F, 0.15F, ALIEN_EYE)
         .box(0.15F, -1.45F, -1.02F, 0.8F, 0.85F, 0.15F, ALIEN_EYE)
         .box(-0.88F, -1.38F, -1.07F, 0.3F, 0.3F, 0.1F, WalkingPets.EYE_GLINT)
         .box(0.22F, -1.38F, -1.07F, 0.3F, 0.3F, 0.1F, WalkingPets.EYE_GLINT)
         .box(-0.25F, -0.45F, -0.86F, 0.5F, 0.13F, 0.1F, ALIEN_EYE)
         .box(-0.75F, -2.4F, -0.1F, 0.2F, 0.8F, 0.2F, ALIEN)
         .box(0.55F, -2.4F, -0.1F, 0.2F, 0.8F, 0.2F, ALIEN)
         .box(-0.9F, -2.75F, -0.25F, 0.5F, 0.45F, 0.5F, UFO_GLOW)
         .box(0.4F, -2.75F, -0.25F, 0.5F, 0.45F, 0.5F, UFO_GLOW);
      TailsAndPets.snore(ufo, -3.0F).anim(TailsAndPets.hover(1.1F, 0.07F, 0.3F, 1.4F, 1.6F, (p, age, walk) -> {
         float calm = TailsAndPets.calm();
         p.get("saucer").yRot = age * (0.02F + 0.07F * calm);
         p.get("alien").yRot = (float)Math.sin(age * 0.045F) * 0.7F * calm;
      })).done();
   }

   private FreshCosmetics() {
   }
}
