package com.astra.studio.cosmetic;

import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.ModelPart;

public final class BigPets {
   static final float SCALE = 2.1F;
   private static final Cosmetics.Mat WOLF = Cosmetics.dye(Cosmetics.m(-8616557, -10327175, Cosmetics.Pattern.NOISE));
   private static final Cosmetics.Mat WOLF_DARK = Cosmetics.dye(Cosmetics.m(-11906722, -12959668, Cosmetics.Pattern.NOISE));
   private static final Cosmetics.Mat WOLF_LIGHT = Cosmetics.m(-1117707, -2762014, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat WOLF_EYE = Cosmetics.glow(-10825473, -2033409, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat INK = Cosmetics.m(-15263972, -14408660, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat TONGUE = Cosmetics.m(-1013096, -2067324, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat TIGER = Cosmetics.dye(Cosmetics.m(-1013204, -2395112, Cosmetics.Pattern.NOISE));
   private static final Cosmetics.Mat TIGER_LIGHT = Cosmetics.m(-2328, -1056568, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat STRIPE = Cosmetics.m(-14805484, -13885412, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat TIGER_EYE = Cosmetics.glow(-1519046, -2128, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat TIGER_NOSE = Cosmetics.m(-1537390, -2985860, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat SCALES = Cosmetics.dye(Cosmetics.m(-12965274, -14017202, Cosmetics.Pattern.STITCH));
   private static final Cosmetics.Mat PLATES = Cosmetics.m(-4611864, -7441212, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat HORN = Cosmetics.m(-1647416, -4675448, Cosmetics.Pattern.STRIPES);
   private static final Cosmetics.Mat SKIN = Cosmetics.dye(Cosmetics.m(-9812288, -11652966, Cosmetics.Pattern.VEINS));
   private static final Cosmetics.Mat DRAGON_EYE = Cosmetics.glow(-42272, -9992, Cosmetics.Pattern.SHINE);
   private static final Cosmetics.Mat FIRE = Cosmetics.glow(-3650817, -7937, Cosmetics.Pattern.GRADIENT);

   private BigPets() {
   }

   static boolean hasBelly(String id) {
      return "vip_drache".equals(id);
   }

   static boolean belly(String id, Cosmetics.Mat mat) {
      return mat == PLATES && hasBelly(id);
   }

   public static boolean is(String id) {
      return id != null && (id.equals("vip_wolf") || id.equals("vip_tiger") || id.equals("vip_drache"));
   }

   static void register() {
      wolf();
      tiger();
      dragon();
   }

   private static Cosmetics.Builder start(String id, String en, String de, float bh) {
      return Cosmetics.walker(id, en, de).group("pet", -24.0F, 24.0F, 4.0F, 0.0F, 0.0F, 0.0F).child("body", "pet", 0.0F, -bh, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   private static void wolf() {
      Cosmetics.Builder b = start("vip_wolf", "Big Wolf", "Großer Wolf", 6.3F)
         .box(-2.0F, -1.9F, -1.2F, 4.0F, 3.7F, 5.6F, WOLF)
         .box(-2.35F, -2.3F, -4.2F, 4.7F, 4.5F, 3.4F, WOLF)
         .box(-1.4F, -2.15F, -1.0F, 2.8F, 0.5F, 5.3F, WOLF_DARK)
         .box(-1.5F, -2.55F, -4.0F, 3.0F, 0.6F, 3.2F, WOLF_DARK)
         .box(-1.5F, 1.55F, -1.1F, 3.0F, 0.4F, 5.2F, WOLF_LIGHT)
         .box(-1.8F, 0.2F, -4.45F, 3.6F, 2.2F, 1.4F, WOLF_LIGHT)
         .box(-2.6F, -2.0F, -4.0F, 5.2F, 3.4F, 1.0F, WOLF)
         .box(-2.5F, -1.5F, -2.6F, 5.0F, 2.4F, 0.7F, WOLF_DARK)
         .box(-2.7F, -0.4F, -3.2F, 5.4F, 1.1F, 0.8F, WOLF)
         .box(-2.65F, 0.9F, -3.9F, 5.3F, 1.0F, 0.7F, WOLF_DARK)
         .box(-1.4F, 2.1F, -4.7F, 0.9F, 0.9F, 1.0F, WOLF_LIGHT)
         .box(0.5F, 2.1F, -4.7F, 0.9F, 0.9F, 1.0F, WOLF_LIGHT)
         .box(-0.5F, 2.2F, -4.75F, 1.0F, 1.2F, 1.0F, WOLF_LIGHT)
         .box(-1.2F, -0.6F, -4.7F, 2.4F, 2.8F, 0.5F, WOLF_LIGHT)
         .box(-0.45F, -3.0F, -3.6F, 0.9F, 0.6F, 0.9F, WOLF_DARK)
         .box(-0.45F, -2.95F, -2.2F, 0.9F, 0.6F, 0.9F, WOLF_DARK)
         .box(-0.4F, -2.5F, -0.6F, 0.8F, 0.5F, 0.9F, WOLF_DARK)
         .box(1.3F, -1.1F, 2.3F, 1.1F, 2.9F, 2.0F, WOLF)
         .box(-2.4F, -1.1F, 2.3F, 1.1F, 2.9F, 2.0F, WOLF);
      WalkingPets.legs(b, 1.35F, -3.0F, 3.3F, 1.5F, 1.35F, 4.1F, 0.75F, WOLF, WOLF_LIGHT, null);
      b.child("head", "body", 0.0F, -1.7F, -4.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.6F, -1.6F, -1.2F, 3.2F, 2.8F, 2.0F, WOLF)
         .box(-2.1F, -3.5F, -3.7F, 4.2F, 3.6F, 3.4F, WOLF)
         .box(-2.45F, -1.7F, -3.2F, 4.9F, 1.9F, 1.7F, WOLF_LIGHT)
         .box(-1.7F, -3.65F, -3.6F, 3.4F, 0.4F, 3.2F, WOLF_DARK)
         .box(-0.35F, -3.4F, -3.8F, 0.7F, 1.4F, 0.2F, WOLF_DARK)
         .box(-1.15F, -1.75F, -6.1F, 2.3F, 1.2F, 2.5F, WOLF)
         .box(-1.0F, -0.65F, -5.9F, 2.0F, 0.75F, 2.4F, WOLF_LIGHT)
         .box(-1.2F, -0.95F, -5.95F, 2.4F, 0.4F, 2.3F, WOLF_LIGHT)
         .box(-0.5F, -1.9F, -6.3F, 1.0F, 0.75F, 0.5F, WalkingPets.DOG_NOSE)
         .box(0.55F, -0.65F, -5.85F, 0.25F, 0.55F, 0.25F, WalkingPets.EYE_GLINT)
         .box(-0.8F, -0.65F, -5.85F, 0.25F, 0.55F, 0.25F, WalkingPets.EYE_GLINT);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(0.5F, 1.4F, side), -2.95F, -3.85F, 1.4F, 0.35F, 0.3F, WOLF_DARK);
      }

      b.child("eyes", "head", 0.0F, -2.2F, 0.0F, 0.0F, 0.0F, 0.0F);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(0.5F, 1.4F, side), -0.55F, -3.8F, 1.4F, 1.05F, 0.16F, INK)
            .box(WalkingPets.mx(0.62F, 1.15F, side), -0.4F, -3.86F, 1.15F, 0.75F, 0.12F, WOLF_EYE)
            .box(WalkingPets.mx(0.9F, 0.5F, side), -0.4F, -3.9F, 0.5F, 0.75F, 0.1F, INK)
            .box(WalkingPets.mx(0.9F, 0.5F, side) + 0.04F, -0.34F, -3.94F, 0.24F, 0.24F, 0.1F, WalkingPets.EYE_GLINT);
      }

      for (int side = -1; side <= 1; side += 2) {
         b.child(side > 0 ? "earL" : "earR", "head", side * 1.35F, -3.4F, -1.5F, 0.0F, 0.0F, 0.0F)
            .box(-0.75F, -1.1F, -0.45F, 1.5F, 1.3F, 0.9F, WOLF)
            .box(-0.55F, -2.0F, -0.4F, 1.1F, 1.0F, 0.75F, WOLF)
            .box(-0.3F, -2.7F, -0.3F, 0.6F, 0.8F, 0.55F, WOLF_DARK)
            .box(-0.45F, -1.5F, -0.52F, 0.9F, 1.5F, 0.15F, WOLF_LIGHT);
      }

      b.child("tongue", "head", 0.0F, 0.05F, -5.2F, 0.0F, 0.0F, 0.0F).box(-0.45F, 0.0F, -0.6F, 0.9F, 1.1F, 0.35F, TONGUE);
      b.child("t0", "body", 0.0F, -1.4F, 4.2F, 0.0F, 0.0F, 0.0F)
         .box(-0.7F, -0.6F, -0.2F, 1.4F, 1.4F, 2.0F, WOLF)
         .child("t1", "t0", 0.0F, 0.0F, 1.7F, 0.0F, 0.0F, 0.0F)
         .box(-1.0F, -0.85F, -0.2F, 2.0F, 2.0F, 2.3F, WOLF)
         .box(-0.7F, -1.0F, 0.0F, 1.4F, 0.3F, 2.0F, WOLF_DARK)
         .child("t2", "t1", 0.0F, 0.0F, 2.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.85F, -0.7F, -0.2F, 1.7F, 1.7F, 1.6F, WOLF_DARK)
         .box(-0.55F, -0.45F, 1.3F, 1.1F, 1.1F, 0.9F, WOLF_LIGHT);
      TailsAndPets.snore(b, -13.0F).anim(quietTail(WalkingPets.gait(6.3F, 1.9F, 1, 2.1F), 0.75F, true)).done();
   }

   private static void tiger() {
      Cosmetics.Builder b = start("vip_tiger", "Big Tiger", "Großer Tiger", 5.7F)
         .box(-2.3F, -2.0F, -4.2F, 4.6F, 4.1F, 8.8F, TIGER)
         .box(-2.55F, -2.25F, -4.1F, 5.1F, 4.2F, 2.8F, TIGER)
         .box(-1.8F, 1.85F, -3.9F, 3.6F, 0.45F, 8.2F, TIGER_LIGHT)
         .box(-1.7F, -0.5F, -4.4F, 3.4F, 2.5F, 0.4F, TIGER_LIGHT)
         .box(1.6F, -1.2F, 2.5F, 1.0F, 3.1F, 2.1F, TIGER)
         .box(-2.6F, -1.2F, 2.5F, 1.0F, 3.1F, 2.1F, TIGER);
      float[][] stripes = new float[][]{
         {-3.5F, 1.9F, 2.62F},
         {-2.5F, 2.6F, 2.62F},
         {-1.0F, 2.1F, 2.37F},
         {0.1F, 2.9F, 2.37F},
         {1.2F, 1.9F, 2.37F},
         {2.1F, 2.8F, 2.37F},
         {3.1F, 2.0F, 2.67F},
         {4.0F, 2.6F, 2.67F}
      };

      for (int i = 0; i < stripes.length; i++) {
         float z = stripes[i][0];
         float len = stripes[i][1];
         float w = stripes[i][2];
         float top = i < 2 ? -2.32F : -2.07F;
         b.box(-w + 0.3F, top, z, (w - 0.3F) * 2.0F, 0.15F, 0.4F, STRIPE);

         for (int side = -1; side <= 1; side += 2) {
            b.box(WalkingPets.mx(w - 0.08F, 0.12F, side), top + 0.1F, z, 0.12F, len * 0.7F, 0.42F, STRIPE)
               .box(WalkingPets.mx(w - 0.08F, 0.12F, side), top + 0.1F + len * 0.7F, z + 0.12F, 0.12F, len * 0.4F, 0.25F, STRIPE);
         }
      }

      WalkingPets.legs(b, 1.45F, -3.1F, 3.4F, 1.5F, 1.6F, 3.5F, 0.8F, TIGER, TIGER_LIGHT, null);
      b.child("head", "body", 0.0F, -1.5F, -4.1F, 0.0F, 0.0F, 0.0F)
         .box(-2.55F, -3.6F, -3.8F, 5.1F, 4.4F, 4.1F, TIGER)
         .box(-2.9F, -1.5F, -3.0F, 5.8F, 2.2F, 1.6F, TIGER_LIGHT)
         .box(-1.5F, -1.4F, -5.1F, 3.0F, 1.3F, 1.4F, TIGER_LIGHT)
         .box(-1.1F, -0.2F, -4.8F, 2.2F, 0.8F, 1.2F, TIGER_LIGHT)
         .box(-0.75F, -2.3F, -4.9F, 1.5F, 1.0F, 1.3F, TIGER)
         .box(-0.55F, -1.75F, -5.25F, 1.1F, 0.6F, 0.4F, TIGER_NOSE)
         .box(-0.08F, -1.15F, -5.18F, 0.16F, 0.7F, 0.12F, INK)
         .box(0.6F, -0.2F, -5.0F, 0.25F, 0.7F, 0.25F, WalkingPets.EYE_GLINT)
         .box(-0.85F, -0.2F, -5.0F, 0.25F, 0.7F, 0.25F, WalkingPets.EYE_GLINT)
         .box(-0.9F, -3.3F, -3.9F, 1.8F, 0.25F, 0.15F, STRIPE)
         .box(-0.6F, -2.85F, -3.9F, 1.2F, 0.25F, 0.15F, STRIPE)
         .box(-0.15F, -3.65F, -3.9F, 0.3F, 1.1F, 0.14F, STRIPE)
         .box(-0.9F, -3.72F, -2.9F, 1.8F, 0.16F, 0.35F, STRIPE)
         .box(-1.3F, -3.72F, -1.9F, 2.6F, 0.16F, 0.35F, STRIPE);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(2.5F, 0.12F, side), -2.6F, -2.9F, 0.12F, 1.3F, 0.35F, STRIPE)
            .box(WalkingPets.mx(2.5F, 0.12F, side), -3.2F, -1.7F, 0.12F, 1.9F, 0.35F, STRIPE)
            .box(WalkingPets.mx(2.85F, 0.12F, side), -0.7F, -2.6F, 0.12F, 0.9F, 0.3F, STRIPE)
            .box(WalkingPets.mx(1.2F, 1.1F, side), -0.95F, -3.95F, 1.1F, 0.25F, 0.2F, STRIPE);
      }

      b.child("eyes", "head", 0.0F, -2.1F, 0.0F, 0.0F, 0.0F, 0.0F);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(0.8F, 1.45F, side), -0.5F, -3.9F, 1.45F, 1.05F, 0.16F, INK)
            .box(WalkingPets.mx(0.92F, 1.2F, side), -0.4F, -3.95F, 1.2F, 0.8F, 0.12F, TIGER_EYE)
            .box(WalkingPets.mx(1.25F, 0.5F, side), -0.4F, -3.99F, 0.5F, 0.8F, 0.1F, INK)
            .box(WalkingPets.mx(1.25F, 0.5F, side) + 0.05F, -0.34F, -4.03F, 0.24F, 0.24F, 0.1F, WalkingPets.EYE_GLINT)
            .box(WalkingPets.mx(0.85F, 1.0F, side), -1.1F, -3.86F, 1.0F, 0.45F, 0.15F, TIGER_LIGHT)
            .box(WalkingPets.mx(2.6F, 0.45F, side), 0.5F, -2.8F, 0.45F, 1.6F, 1.4F, TIGER_LIGHT)
            .box(WalkingPets.mx(1.5F, 1.9F, side), 1.1F, -4.6F, 1.9F, 0.1F, 0.1F, TIGER_LIGHT)
            .box(WalkingPets.mx(1.5F, 1.6F, side), 1.5F, -4.6F, 1.6F, 0.1F, 0.1F, TIGER_LIGHT)
            .box(WalkingPets.mx(0.8F, 1.5F, side), -0.62F, -3.96F, 1.5F, 0.2F, 0.2F, INK);
      }

      for (int side = -1; side <= 1; side += 2) {
         b.child(side > 0 ? "earL" : "earR", "head", side * 1.9F, -3.3F, -1.2F, 0.0F, 0.0F, 0.0F)
            .box(-0.95F, -1.3F, -0.4F, 1.9F, 1.5F, 0.8F, TIGER)
            .box(-0.65F, -1.65F, -0.35F, 1.3F, 0.45F, 0.7F, STRIPE)
            .box(-0.6F, -1.0F, -0.48F, 1.2F, 1.0F, 0.12F, TIGER_LIGHT);
      }

      b.child("t0", "body", 0.0F, -1.3F, 4.5F, 0.0F, 0.0F, 0.0F)
         .box(-0.5F, -0.5F, -0.2F, 1.0F, 1.0F, 2.6F, TIGER)
         .box(-0.54F, -0.54F, 1.2F, 1.08F, 1.08F, 0.5F, STRIPE);

      for (int i = 1; i < 4; i++) {
         b.child("t" + i, "t" + (i - 1), 0.0F, 0.0F, 2.3F, 0.0F, 0.0F, 0.0F).box(-0.45F, -0.45F, -0.2F, 0.9F, 0.9F, 2.5F, i == 3 ? STRIPE : TIGER);
         if (i < 3) {
            b.box(-0.49F, -0.49F, 0.3F, 0.98F, 0.98F, 0.5F, STRIPE).box(-0.49F, -0.49F, 1.4F, 0.98F, 0.98F, 0.5F, STRIPE);
         }
      }

      TailsAndPets.snore(b, -12.0F).anim(quietTail(WalkingPets.gait(5.7F, 2.0F, 0, 2.1F), 0.55F, false)).done();
   }

   private static void dragon() {
      Cosmetics.Builder b = start("vip_drache", "Big Dragon", "Großer Drache", 5.9F)
         .box(-2.2F, -2.0F, -3.8F, 4.4F, 4.1F, 8.0F, SCALES)
         .box(-2.5F, -2.2F, -3.9F, 5.0F, 4.2F, 2.8F, SCALES)
         .box(-1.6F, 1.8F, -3.6F, 3.2F, 0.5F, 7.6F, PLATES)
         .box(-1.5F, -0.9F, -4.1F, 3.0F, 2.9F, 0.4F, PLATES)
         .box(1.5F, -1.2F, 2.2F, 1.2F, 3.2F, 2.2F, SCALES)
         .box(-2.7F, -1.2F, 2.2F, 1.2F, 3.2F, 2.2F, SCALES);
      b.box(-0.45F, 0.0F, -4.35F, 0.9F, 0.9F, 0.4F, DRAGON_EYE).box(-0.25F, -0.3F, -4.3F, 0.5F, 1.5F, 0.35F, DRAGON_EYE);

      for (int i = 0; i < 4; i++) {
         for (int side = -1; side <= 1; side += 2) {
            b.box(WalkingPets.mx(2.17F, 0.1F, side), -0.7F + i % 2 * 0.6F, -0.8F + i * 0.75F, 0.1F, 0.4F, 0.4F, FIRE)
               .box(WalkingPets.mx(2.45F, 0.1F, side), -1.2F + i * 0.55F, -3.4F + i % 2 * 0.8F, 0.1F, 0.4F, 0.4F, FIRE);
         }
      }

      for (int i = 0; i < 5; i++) {
         b.box(-0.3F, -3.1F + Math.abs(i - 1) * 0.12F, -3.2F + i * 1.6F, 0.6F, 1.3F, 0.9F, HORN);
      }

      WalkingPets.legs(b, 1.45F, -2.9F, 3.1F, 1.5F, 1.6F, 3.7F, 0.8F, SCALES, HORN, null);
      b.child("neck", "body", 0.0F, -1.4F, -3.3F, 0.7F, 0.0F, 0.0F)
         .box(-1.35F, -3.3F, -1.5F, 2.7F, 3.9F, 2.6F, SCALES)
         .box(-1.0F, -3.2F, -1.7F, 2.0F, 3.6F, 0.4F, PLATES)
         .box(-0.25F, -2.8F, 1.0F, 0.5F, 0.9F, 0.7F, HORN)
         .box(-0.25F, -1.2F, 1.0F, 0.5F, 0.9F, 0.7F, HORN);
      b.child("head", "body", 0.0F, -4.1F, -5.6F, 0.0F, 0.0F, 0.0F)
         .box(-1.9F, -2.5F, -3.0F, 3.8F, 3.1F, 3.6F, SCALES)
         .box(-1.35F, -1.5F, -6.0F, 2.7F, 1.4F, 3.2F, SCALES)
         .box(-1.0F, -1.75F, -5.9F, 0.6F, 0.4F, 0.7F, SCALES)
         .box(0.4F, -1.75F, -5.9F, 0.6F, 0.4F, 0.7F, SCALES)
         .box(-0.9F, -1.6F, -6.05F, 0.4F, 0.3F, 0.15F, INK)
         .box(0.5F, -1.6F, -6.05F, 0.4F, 0.3F, 0.15F, INK)
         .box(-0.2F, -2.8F, -2.6F, 0.4F, 0.5F, 2.8F, HORN);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(0.9F, 0.9F, side), -3.3F, -0.6F, 0.9F, 1.1F, 1.3F, HORN)
            .box(WalkingPets.mx(1.1F, 0.75F, side), -3.8F, 0.4F, 0.75F, 0.9F, 1.7F, HORN)
            .box(WalkingPets.mx(1.3F, 0.5F, side), -4.0F, 1.9F, 0.5F, 0.6F, 1.4F, HORN)
            .box(WalkingPets.mx(1.8F, 0.5F, side), -1.2F, -0.6F, 0.5F, 0.6F, 1.8F, HORN)
            .box(WalkingPets.mx(1.8F, 0.4F, side), -0.3F, -0.8F, 0.4F, 0.45F, 1.3F, HORN)
            .box(WalkingPets.mx(0.8F, 1.3F, side), -2.35F, -3.15F, 1.3F, 0.4F, 1.0F, SCALES)
            .box(WalkingPets.mx(0.95F, 0.3F, side), -0.15F, -5.8F, 0.3F, 0.5F, 0.3F, WalkingPets.EYE_GLINT)
            .box(WalkingPets.mx(0.95F, 0.3F, side), -0.15F, -4.6F, 0.3F, 0.4F, 0.3F, WalkingPets.EYE_GLINT);
      }

      b.child("djaw2", "head", 0.0F, -0.1F, -2.9F, 0.0F, 0.0F, 0.0F).box(-1.15F, 0.0F, -2.9F, 2.3F, 0.6F, 3.2F, PLATES);
      b.child("flame", "head", 0.0F, -0.1F, -5.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.5F, -0.4F, -2.2F, 1.0F, 0.9F, 2.2F, FIRE)
         .box(-0.8F, -0.7F, -4.6F, 1.6F, 1.5F, 2.5F, FIRE)
         .box(-0.45F, -0.4F, -6.0F, 0.9F, 0.9F, 1.5F, FIRE);
      b.child("eyes", "head", 0.0F, -1.6F, 0.0F, 0.0F, 0.0F, 0.0F);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(0.85F, 1.1F, side), -0.5F, -3.06F, 1.1F, 0.95F, 1.0F, INK)
            .box(WalkingPets.mx(0.98F, 1.0F, side), -0.38F, -3.12F, 1.0F, 0.72F, 0.95F, DRAGON_EYE)
            .box(WalkingPets.mx(1.3F, 0.32F, side), -0.38F, -3.17F, 0.32F, 0.72F, 0.1F, INK)
            .box(WalkingPets.mx(1.62F, 0.22F, side), -0.32F, -3.18F, 0.22F, 0.22F, 0.1F, WalkingPets.EYE_GLINT);
      }

      for (int side = -1; side <= 1; side += 2) {
         String n = side > 0 ? "L" : "R";
         b.child("dw" + n, "body", side * 2.0F, -2.0F, -2.2F, 0.0F, 0.0F, 0.0F)
            .box(WalkingPets.mx(0.0F, 4.2F, side), -0.4F, -0.4F, 4.2F, 0.8F, 0.8F, SCALES)
            .box(WalkingPets.mx(0.2F, 2.0F, side), -0.1F, 0.3F, 2.0F, 0.2F, 4.8F, SKIN)
            .box(WalkingPets.mx(2.2F, 2.0F, side), -0.1F, 0.3F, 2.0F, 0.2F, 5.6F, SKIN)
            .child("dx" + n, "dw" + n, side * 4.1F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
            .box(WalkingPets.mx(0.0F, 5.0F, side), -0.35F, -0.35F, 5.0F, 0.7F, 0.7F, SCALES)
            .box(WalkingPets.mx(0.0F, 1.8F, side), -0.1F, 0.3F, 1.8F, 0.2F, 5.6F, SKIN)
            .box(WalkingPets.mx(1.8F, 1.7F, side), -0.1F, 0.3F, 1.7F, 0.2F, 4.5F, SKIN)
            .box(WalkingPets.mx(3.5F, 1.5F, side), -0.1F, 0.3F, 1.5F, 0.2F, 3.0F, SKIN)
            .box(WalkingPets.mx(1.7F, 0.3F, side), -0.2F, 0.2F, 0.3F, 0.4F, 5.8F, SCALES)
            .box(WalkingPets.mx(3.4F, 0.3F, side), -0.2F, 0.2F, 0.3F, 0.4F, 4.6F, SCALES)
            .box(WalkingPets.mx(-0.3F, 0.6F, side), -0.5F, -1.4F, 0.6F, 0.7F, 1.2F, HORN)
            .box(WalkingPets.mx(4.8F, 0.5F, side), -0.25F, -0.2F, 0.5F, 0.5F, 1.4F, HORN);
      }

      b.child("t0", "body", 0.0F, -0.6F, 4.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.3F, -1.1F, -0.3F, 2.6F, 2.4F, 2.8F, SCALES)
         .box(-0.25F, -1.9F, 0.6F, 0.5F, 0.9F, 0.8F, HORN)
         .child("t1", "t0", 0.0F, 0.1F, 2.4F, 0.0F, 0.0F, 0.0F)
         .box(-0.95F, -0.8F, -0.2F, 1.9F, 1.8F, 2.8F, SCALES)
         .box(-0.22F, -1.5F, 0.7F, 0.44F, 0.8F, 0.8F, HORN)
         .child("t2", "t1", 0.0F, 0.1F, 2.5F, 0.0F, 0.0F, 0.0F)
         .box(-0.65F, -0.55F, -0.2F, 1.3F, 1.3F, 2.8F, SCALES)
         .box(-0.2F, -1.1F, 0.8F, 0.4F, 0.7F, 0.7F, HORN)
         .child("t3", "t2", 0.0F, 0.05F, 2.5F, 0.0F, 0.0F, 0.0F)
         .box(-0.4F, -0.3F, -0.2F, 0.8F, 0.8F, 2.0F, SCALES)
         .box(-1.2F, -0.1F, 1.5F, 2.4F, 0.35F, 1.1F, HORN)
         .box(-0.6F, -0.1F, 2.5F, 1.2F, 0.35F, 1.0F, HORN);
      Cosmetics.Animator walkAnim = quietTail(WalkingPets.gait(5.9F, 2.0F, 0, 2.1F), 0.15F, false);
      TailsAndPets.snore(b, -14.0F)
         .anim(
            (p, age, walk) -> {
               walkAnim.pose(p, age, walk);
               PetWalk.Frame f = Cosmetics.live ? PetWalk.frame(age) : PetWalk.demo(age);
               float stretch = (age + 40.0F) % 260.0F;
               float open = Mth.clamp(
                  Math.max(f.air(), Math.max(f.ride(), stretch < 60.0F ? Mth.sin(stretch / 60.0F * (float) Math.PI) * 0.85F : 0.0F)),
                  0.0F,
                  1.0F
               );
               float beat = Mth.sin(age * 0.55F) * 0.5F * Math.max(f.air(), f.ride()) + Mth.sin(age * 0.08F) * 0.05F;

               for (int side = -1; side <= 1; side += 2) {
                  String nx = side > 0 ? "L" : "R";
                  ModelPart w = p.get("dw" + nx);
                  ModelPart x = p.get("dx" + nx);
                  w.resetPose();
                  x.resetPose();
                  w.yRot = side * Mth.lerp(open, -1.05F, -0.15F);
                  w.zRot = side * (Mth.lerp(open, -0.95F, -0.45F) - beat);
                  x.yRot = side * Mth.lerp(open, -0.35F, -0.1F);
                  x.zRot = side * (Mth.lerp(open, 0.75F, 0.35F) - beat * 0.6F);
               }

               float fq = (age + 130.0F) % 300.0F;
               float fire = !(fq < 34.0F) || Cosmetics.live && PetMood.sleep(age) > 0.0F ? 0.0F : Mth.sin(fq / 34.0F * (float) Math.PI);
               ModelPart jaw = p.get("djaw2");
               jaw.resetPose();
               jaw.xRot = 0.55F * Math.min(1.0F, fire * 1.6F) + 0.03F * Mth.sin(age * 0.1F);
               ModelPart flame = p.get("flame");
               flame.visible = fire > 0.12F;
               flame.zScale = Math.max(0.05F, fire * (1.0F + 0.12F * Mth.sin(age * 2.3F)));
               flame.xScale = flame.yScale = 0.55F + 0.5F * fire + 0.08F * Mth.sin(age * 1.7F);
            }
         )
         .done();
   }

   static Cosmetics.Animator quietTail(Cosmetics.Animator base, float down, boolean wag) {
      return (p, age, walk) -> {
         base.pose(p, age, walk);
         ModelPart t0 = p.get("t0");
         if (t0 != null) {
            t0.xRot -= down;
            if (wag) {
               t0.yRot *= 0.5F;
            }
         }

         for (String n : new String[]{"earL", "earR"}) {
            ModelPart e = p.get(n);
            if (e != null) {
               float twitch = (age + (n.equals("earL") ? 0.0F : 43.0F)) % 110.0F;
               e.zRot = (n.equals("earL") ? 1.0F : -1.0F) * 0.12F
                  + (twitch < 6.0F ? Mth.sin(twitch / 6.0F * (float) Math.PI) * 0.25F : 0.0F);
            }
         }
      };
   }
}
