package com.astra.studio.cosmetic;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.ModelPart;

final class ClimbingPets {
   static final Cosmetics.Mat SQUIRREL = Cosmetics.dye(Cosmetics.m(-4890582, -6928100, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat SQUIRREL_LIGHT = Cosmetics.m(-728378, -1782102, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat NUT = Cosmetics.m(-6657480, -8498136, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat NUT_CAP = Cosmetics.m(-9811414, -10863584, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat SLOTH = Cosmetics.dye(Cosmetics.m(-7439774, -8886704, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat SLOTH_LIGHT = Cosmetics.m(-1648964, -2833756, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SLOTH_DARK = Cosmetics.m(-12701146, -11648974, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BAT = Cosmetics.dye(Cosmetics.m(-12964038, -13884372, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat BAT_WING = Cosmetics.m(-10860970, -12175809, Cosmetics.Pattern.VEINS);
   static final Cosmetics.Mat BAT_FLUFF = Cosmetics.m(-9743002, -10860970, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BAT_IRIS = Cosmetics.m(-4963026, -4963026, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat HORN = TailsAndPets.HORN;
   static final Cosmetics.Mat BAT_SNOUT = Cosmetics.m(-4158838, -5737870, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat KOALA = Cosmetics.dye(Cosmetics.m(-6380888, -7696748, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat KOALA_EAR = Cosmetics.m(-855828, -2040104, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat KOALA_NOSE = Cosmetics.m(-14013904, -12829628, Cosmetics.Pattern.SHINE);
   static final int FLY_BAT = 0;
   static final int FLY_OWL = 1;
   static final int FLY_DRAGON = 2;
   private static final float[][] SQ_PLAN = new float[][]{
      {0.0F, 0.0F, 45.0F},
      {0.0F, 1.0F, 10.0F},
      {1.0F, 1.0F, 30.0F},
      {1.0F, 2.0F, 10.0F},
      {2.0F, 2.0F, 40.0F},
      {2.0F, 3.0F, 10.0F},
      {3.0F, 3.0F, 40.0F},
      {3.0F, 0.0F, 10.0F},
      {0.0F, 0.0F, 65.0F}
   };
   private static float batHang;
   private static float batLastAge = -1.0F;

   static void register() {
      squirrel();
      sloth();
      bat();
      koala();
   }

   private static void koala() {
      Cosmetics.Builder b = Cosmetics.pet("pet_koala", "Koala", "Koala")
         .group("pet", -5.6F, 2.2F, 3.4F, 0.0F, 0.0F, 0.0F)
         .child("body", "pet", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.6F, -1.6F, -0.9F, 3.2F, 3.6F, 2.0F, KOALA)
         .box(-1.0F, -1.2F, -1.05F, 2.0F, 2.6F, 0.3F, KOALA_EAR)
         .box(-1.4F, 0.4F, 0.8F, 2.8F, 1.5F, 0.6F, KOALA)
         .child("head", "body", 0.0F, -1.6F, -0.4F, 0.0F, 0.0F, 0.0F)
         .box(-1.7F, -2.9F, -1.4F, 3.4F, 2.9F, 2.6F, KOALA)
         .box(-0.5F, -1.75F, -1.75F, 1.0F, 1.2F, 0.45F, KOALA_NOSE)
         .box(-0.5F, -0.4F, -1.47F, 1.0F, 0.14F, 0.1F, WalkingPets.MOUTH)
         .box(-1.9F, -1.2F, -1.1F, 3.8F, 1.1F, 1.5F, KOALA)
         .box(-1.1F, -0.55F, -1.5F, 2.2F, 0.5F, 0.3F, KOALA_EAR)
         .box(-2.9F, -3.3F, -0.7F, 1.4F, 1.6F, 0.9F, KOALA)
         .box(1.5F, -3.3F, -0.7F, 1.4F, 1.6F, 0.9F, KOALA)
         .box(-2.65F, -3.0F, -0.82F, 0.95F, 1.1F, 0.2F, KOALA_EAR)
         .box(1.7F, -3.0F, -0.82F, 0.95F, 1.1F, 0.2F, KOALA_EAR)
         .box(-3.15F, -2.5F, -0.6F, 0.4F, 0.9F, 0.6F, KOALA_EAR)
         .box(2.75F, -2.5F, -0.6F, 0.4F, 0.9F, 0.6F, KOALA_EAR)
         .child("eyes", "head", 0.0F, -1.9F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 0.6F, -0.4F, -1.4F, 0.75F, 0.85F, WalkingPets.BROWN_EYE);
      b.child("leaf", "head", 0.0F, -0.9F, -1.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.08F, -0.08F, -1.0F, 0.16F, 0.16F, 1.0F, Cosmetics.LEAF)
         .box(-0.8F, -0.06F, -1.7F, 1.6F, 0.12F, 0.9F, Cosmetics.LEAF);
      b.child("armL", "body", 1.2F, -1.0F, -0.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.4F, -0.4F, -2.4F, 0.8F, 0.8F, 2.4F, KOALA)
         .child("armR", "body", -1.2F, -1.0F, -0.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.4F, -0.4F, -2.4F, 0.8F, 0.8F, 2.4F, KOALA)
         .child("legL", "body", 1.0F, 1.8F, -0.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.45F, -0.3F, -1.6F, 0.9F, 0.7F, 1.6F, KOALA)
         .child("legR", "body", -1.0F, 1.8F, -0.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.45F, -0.3F, -1.6F, 0.9F, 0.7F, 1.6F, KOALA);
      TailsAndPets.snore(b, -5.0F).anim(koalaAnim()).done();
   }

   private static Cosmetics.Animator koalaAnim() {
      return (p, age, walk) -> {
         float s = Cosmetics.live ? PetMood.sleep(age) : 0.0F;
         float nq = age % 800.0F;
         float nap = nq < 640.0F ? 0.0F : (nq < 660.0F ? (nq - 640.0F) / 20.0F : (nq < 760.0F ? 1.0F : 1.0F - (nq - 760.0F) / 40.0F));
         float sl = Math.max(smooth(s), smooth(nap));
         float sleepy = sl > 0.8F ? (sl - 0.8F) / 0.2F : 0.0F;
         ModelPart pet = p.get("pet");
         float breath = (float)Math.sin(age * 0.08F);
         pet.x = -5.6F;
         pet.y = 2.2F;
         pet.z = 3.4F + (PetMood.chestArmor ? 1.0F : 0.0F);
         pet.xRot = 0.04F * breath;
         pet.yRot = 0.0F;
         pet.zRot = 0.0F;
         float hop = Cosmetics.live ? PetMood.hop(age) : -1.0F;
         if (hop >= 0.0F) {
            pet.y = pet.y - (float)Math.sin(hop * Math.PI) * 2.2F;
         }

         pet.xScale = pet.yScale = pet.zScale = 1.1F;
         ModelPart body = p.get("body");
         body.resetPose();
         body.yScale = 1.0F + breath * 0.02F;
         boolean chewing = age % 300.0F < 180.0F && sl < 0.5F;
         ModelPart leaf = p.get("leaf");
         leaf.resetPose();
         leaf.visible = chewing;
         float chew = chewing ? (float)Math.sin(age * 0.6F) : 0.0F;
         leaf.zRot = 0.15F * chew;
         ModelPart head = p.get("head");
         head.resetPose();
         head.yRot = 0.5F * (float)Math.sin(age * 0.02F) * (1.0F - sl);
         head.xRot = 0.45F * sl + 0.05F * chew;

         for (String n : new String[]{"armL", "armR"}) {
            ModelPart a = p.get(n);
            a.resetPose();
            a.xRot = 0.08F * breath + 0.25F * sl;
         }

         ModelPart eyes = p.get("eyes");
         if (eyes != null) {
            float blink = age % 110.0F < 5.0F ? 0.15F : 1.0F;
            eyes.yScale = Math.min(blink, 1.0F - 0.85F * sleepy);
         }

         TailsAndPets.snoring(p, age, sleepy, 0.0F);
      };
   }

   private static void squirrel() {
      Cosmetics.Builder b = Cosmetics.pet("pet_squirrel", "Squirrel", "Eichhörnchen")
         .group("pet", -6.0F, 0.0F, 0.3F, 0.0F, 0.0F, 0.0F)
         .child("body", "pet", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.0F, -2.6F, -0.8F, 2.0F, 2.6F, 1.6F, SQUIRREL)
         .box(-0.7F, -2.2F, -0.95F, 1.4F, 1.9F, 0.3F, SQUIRREL_LIGHT)
         .box(-1.15F, -1.2F, -0.6F, 2.3F, 1.2F, 1.6F, SQUIRREL)
         .child("head", "body", 0.0F, -2.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.0F, -2.0F, -1.1F, 2.0F, 2.0F, 2.0F, SQUIRREL)
         .box(-0.6F, -0.9F, -1.35F, 1.2F, 0.8F, 0.4F, SQUIRREL_LIGHT)
         .box(-0.22F, -1.05F, -1.47F, 0.44F, 0.32F, 0.2F, Cosmetics.PINK)
         .box(-0.2F, -0.2F, -1.3F, 0.4F, 0.32F, 0.1F, WalkingPets.TOOTH)
         .box(-1.12F, -0.85F, -0.9F, 2.24F, 0.75F, 1.0F, SQUIRREL_LIGHT)
         .box(0.4F, -2.6F, -0.3F, 0.6F, 0.8F, 0.45F, SQUIRREL)
         .box(-1.0F, -2.6F, -0.3F, 0.6F, 0.8F, 0.45F, SQUIRREL)
         .box(0.55F, -3.1F, -0.22F, 0.32F, 0.6F, 0.3F, SQUIRREL)
         .box(-0.87F, -3.1F, -0.22F, 0.32F, 0.6F, 0.3F, SQUIRREL)
         .box(0.52F, -2.4F, -0.36F, 0.36F, 0.5F, 0.1F, Cosmetics.PINK)
         .box(-0.88F, -2.4F, -0.36F, 0.36F, 0.5F, 0.1F, Cosmetics.PINK)
         .child("eyes", "head", 0.0F, -1.3F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 0.25F, -0.35F, -1.1F, 0.62F, 0.72F, WalkingPets.BROWN_EYE);
      b.child("armL", "body", 0.7F, -2.0F, -0.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.25F, 0.0F, -0.25F, 0.5F, 1.2F, 0.5F, SQUIRREL)
         .child("armR", "body", -0.7F, -2.0F, -0.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.25F, 0.0F, -0.25F, 0.5F, 1.2F, 0.5F, SQUIRREL)
         .child("nut", "body", 0.0F, -1.3F, -1.4F, 0.0F, 0.0F, 0.0F)
         .box(-0.45F, -0.45F, -0.4F, 0.9F, 0.9F, 0.8F, NUT)
         .box(-0.5F, -0.7F, -0.45F, 1.0F, 0.3F, 0.9F, NUT_CAP)
         .child("legL", "body", 0.6F, -0.4F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, 0.0F, -0.9F, 0.7F, 0.5F, 1.3F, SQUIRREL)
         .child("legR", "body", -0.6F, -0.4F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, 0.0F, -0.9F, 0.7F, 0.5F, 1.3F, SQUIRREL);
      b.child("t0", "body", 0.0F, -0.4F, 0.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.7F, -0.7F, -0.1F, 1.4F, 1.4F, 1.6F, SQUIRREL)
         .child("t1", "t0", 0.0F, 0.0F, 1.4F, 0.0F, 0.0F, 0.0F)
         .box(-0.9F, -0.9F, -0.1F, 1.8F, 1.8F, 2.0F, SQUIRREL)
         .child("t2", "t1", 0.0F, 0.0F, 1.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.95F, -0.95F, -0.1F, 1.9F, 1.9F, 1.5F, SQUIRREL)
         .box(-0.6F, -0.6F, 1.2F, 1.2F, 1.2F, 0.8F, SQUIRREL);
      TailsAndPets.snore(b, -5.5F).anim(squirrelAnim()).done();
   }

   private static ClimbingPets.Spot spot(int i, float sh) {
      return switch (i) {
         case 0 -> new ClimbingPets.Spot(-6.0F, sh, 0.3F, 0.0F, 0.0F);
         case 1 -> new ClimbingPets.Spot(0.0F, -8.2F, 0.2F, 0.0F, 0.0F);
         case 2 -> new ClimbingPets.Spot(6.0F, sh, 0.3F, 0.0F, 0.0F);
         default -> new ClimbingPets.Spot(0.0F, 3.5F, 2.7F, 0.0F, 1.0F);
      };
   }

   private static Cosmetics.Animator squirrelAnim() {
      return (p, age, walk) -> {
         float sh = PetMood.chestArmor ? -1.0F : 0.0F;
         float s = Cosmetics.live ? PetMood.sleep(age) : 0.0F;
         float lie = smooth(s);
         float sleepy = s > 0.8F ? (s - 0.8F) / 0.2F : 0.0F;
         float c = age % 260.0F;
         float from = 0.0F;
         int a = 0;
         int b = 0;
         float f = 0.0F;

         for (float[] step : SQ_PLAN) {
            if (c < from + step[2]) {
               a = (int)step[0];
               b = (int)step[1];
               f = (c - from) / step[2];
               break;
            }

            from += step[2];
         }

         ClimbingPets.Spot sa = spot(a, sh);
         ClimbingPets.Spot sb = spot(b, sh);
         float e = smooth(f);
         float dash = a != b ? (float)Math.sin(e * Math.PI) : 0.0F;
         float x = lerp(sa.x(), sb.x(), e);
         float y = lerp(sa.y(), sb.y(), e) - 2.5F * dash;
         float z = lerp(sa.z(), sb.z(), e);
         if (a != b && (a == 3 || b == 3)) {
            z += 1.5F * dash;
         }

         float cling = lerp(sa.cling(), sb.cling(), e);
         float yRot = 0.0F;
         if (a != b) {
            float dx = sb.x() - sa.x();
            float dz = sb.z() - sa.z();
            yRot = (float)Math.atan2(-dx, -dz) * dash;
         }

         x = lerp(x, -6.0F, lie);
         y = lerp(y, sh, lie);
         z = lerp(z, 0.3F, lie);
         yRot *= 1.0F - lie;
         cling *= 1.0F - lie;
         float hop = Cosmetics.live ? PetMood.hop(age) : -1.0F;
         if (hop >= 0.0F) {
            y -= (float)Math.sin(hop * Math.PI) * 3.0F;
            yRot += smooth(hop) * (float) Math.PI * 2.0F;
         }

         ModelPart pet = p.get("pet");
         pet.x = x;
         pet.y = y;
         pet.z = z;
         pet.yRot = yRot;
         pet.xRot = -0.9F * dash;
         pet.zRot = 0.0F;
         pet.xScale = pet.yScale = pet.zScale = 1.1F;
         ModelPart body = p.get("body");
         body.resetPose();
         body.xRot = 0.3F * lie;
         ModelPart nut = p.get("nut");
         ModelPart armL = p.get("armL");
         ModelPart armR = p.get("armR");
         boolean sitting = dash < 0.05F && cling < 0.5F;
         nut.visible = sitting && lie < 0.5F;
         armL.resetPose();
         armR.resetPose();
         float nibble = sitting ? (float)Math.sin(age * 1.4F) * 0.12F : 0.0F;
         float run = (float)Math.sin(age * 1.8F) * 0.9F * dash;
         armL.xRot = (sitting ? -1.2F : -0.3F + run) - 0.6F * cling + nibble;
         armR.xRot = (sitting ? -1.2F : -0.3F - run) - 0.6F * cling + nibble;
         ModelPart legL = p.get("legL");
         ModelPart legR = p.get("legR");
         legL.resetPose();
         legR.resetPose();
         legL.xRot = -run * 0.8F + 0.4F * cling;
         legR.xRot = run * 0.8F + 0.4F * cling;
         ModelPart head = p.get("head");
         head.resetPose();
         head.xRot = (sitting ? 0.25F + nibble * 1.5F : -0.3F * dash) - 0.4F * cling + 0.5F * lie;
         head.yRot = (float)Math.sin(age * 0.09F) * 0.5F * (1.0F - dash) * (1.0F - lie);
         ModelPart eyes = p.get("eyes");
         if (eyes != null) {
            eyes.yScale = Math.min(age % 73.0F < 3.0F ? 0.15F : 1.0F, 1.0F - 0.85F * sleepy);
         }

         float flick = age % 55.0F < 6.0F ? (float)Math.sin(age % 55.0F / 6.0F * Math.PI) * 0.5F : 0.0F;
         float[] up = new float[]{1.25F, 0.55F, -0.7F};

         for (int i = 0; i < 3; i++) {
            ModelPart t = p.get("t" + i);
            if (t != null) {
               t.resetPose();
               t.xRot = lerp(up[i] + (i == 2 ? flick : 0.0F), i == 0 ? 0.2F : 0.0F, dash);
               t.yRot = 0.15F * (float)Math.sin(age * 0.2F - i);
            }
         }

         TailsAndPets.snoring(p, age, sleepy, yRot);
      };
   }

   private static void sloth() {
      Cosmetics.Builder b = Cosmetics.pet("pet_sloth", "Sloth", "Faultier")
         .group("pet", -9.6F, 0.4F, 0.2F, 0.0F, 0.0F, 0.0F)
         .child("body", "pet", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.4F, 0.4F, -1.0F, 2.8F, 4.4F, 2.0F, SLOTH)
         .box(-1.0F, 1.0F, -1.12F, 2.0F, 3.2F, 0.25F, SLOTH_LIGHT)
         .box(-1.2F, 1.2F, 0.8F, 2.4F, 2.8F, 0.5F, SLOTH)
         .child("head", "body", 0.0F, 4.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.3F, 0.0F, -1.2F, 2.6F, 2.4F, 2.4F, SLOTH)
         .box(-1.1F, 0.25F, -1.32F, 2.2F, 1.9F, 0.2F, SLOTH_LIGHT)
         .box(-0.35F, 0.75F, -1.55F, 0.7F, 0.4F, 0.3F, SLOTH_DARK)
         .box(-0.55F, 0.45F, -1.38F, 1.1F, 0.13F, 0.1F, WalkingPets.MOUTH)
         .box(-1.15F, 1.0F, -1.38F, 0.95F, 0.75F, 0.12F, SLOTH_DARK)
         .box(0.2F, 1.0F, -1.38F, 0.95F, 0.75F, 0.12F, SLOTH_DARK)
         .box(-1.32F, 0.8F, -1.2F, 0.4F, 0.6F, 0.2F, SLOTH_DARK)
         .box(0.92F, 0.8F, -1.2F, 0.4F, 0.6F, 0.2F, SLOTH_DARK)
         .box(-0.8F, 2.3F, -0.9F, 1.6F, 0.4F, 1.6F, SLOTH)
         .child("eyes", "head", 0.0F, 1.35F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.95F, -0.25F, -1.46F, 0.55F, 0.55F, 0.1F, TailsAndPets.DARK_EYE)
         .box(0.4F, -0.25F, -1.46F, 0.55F, 0.55F, 0.1F, TailsAndPets.DARK_EYE)
         .box(-0.9F, 0.04F, -1.5F, 0.22F, 0.22F, 0.1F, WalkingPets.EYE_GLINT)
         .box(0.45F, 0.04F, -1.5F, 0.22F, 0.22F, 0.1F, WalkingPets.EYE_GLINT);
      b.child("legL", "body", 0.8F, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, -1.6F, -0.35F, 0.7F, 1.7F, 0.7F, SLOTH)
         .box(-0.4F, -2.0F, -0.4F, 0.8F, 0.4F, 0.8F, SLOTH_DARK)
         .child("legR", "body", -0.8F, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, -1.6F, -0.35F, 0.7F, 1.7F, 0.7F, SLOTH)
         .box(-0.4F, -2.0F, -0.4F, 0.8F, 0.4F, 0.8F, SLOTH_DARK)
         .child("armL", "body", 1.4F, 3.8F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(0.0F, 0.0F, -0.3F, 0.6F, 2.8F, 0.6F, SLOTH)
         .box(-0.05F, 2.7F, -0.35F, 0.7F, 0.4F, 0.7F, SLOTH_DARK)
         .child("armR", "body", -1.4F, 3.8F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.6F, 0.0F, -0.3F, 0.6F, 2.8F, 0.6F, SLOTH)
         .box(-0.65F, 2.7F, -0.35F, 0.7F, 0.4F, 0.7F, SLOTH_DARK);
      TailsAndPets.snore(b, -2.5F).anim(slothAnim()).done();
   }

   private static Cosmetics.Animator slothAnim() {
      return (p, age, walk) -> {
         float s = Cosmetics.live ? PetMood.sleep(age) : 0.0F;
         float nq = age % 500.0F;
         float nap = nq < 200.0F ? 0.0F : (nq < 230.0F ? (nq - 200.0F) / 30.0F : (nq < 450.0F ? 1.0F : 1.0F - (nq - 450.0F) / 50.0F));
         float sl = Math.max(smooth(s), smooth(nap));
         float sleepy = sl > 0.8F ? (sl - 0.8F) / 0.2F : 0.0F;
         ModelPart pet = p.get("pet");
         pet.x = -9.6F;
         pet.y = PetMood.chestArmor ? -0.6F : 0.4F;
         pet.z = 0.2F;
         pet.zRot = 0.12F + 0.1F * (float)Math.sin(age * 0.025F) * (1.0F - 0.6F * sl);
         pet.xRot = 0.1F * (float)Math.sin(age * 0.02F);
         pet.yRot = 0.15F * (float)Math.sin(age * 0.012F);
         float hop = Cosmetics.live ? PetMood.hop(age) : -1.0F;
         pet.xScale = pet.yScale = pet.zScale = 1.1F;
         ModelPart head = p.get("head");
         head.resetPose();
         head.yRot = 0.6F * (float)Math.sin(age * 0.015F) * (1.0F - sl);
         head.xRot = -0.25F * sl;
         ModelPart armL = p.get("armL");
         ModelPart armR = p.get("armR");
         armL.resetPose();
         armR.resetPose();
         armL.xRot = 0.3F * (float)Math.sin(age * 0.02F) * (1.0F - sl);
         armR.xRot = 0.3F * (float)Math.sin(age * 0.02F + 2.0F) * (1.0F - sl) + (hop >= 0.0F ? -2.2F * (float)Math.sin(hop * Math.PI) : 0.0F);
         armL.zRot = -0.15F - 0.2F * sl;
         armR.zRot = 0.15F + 0.2F * sl;
         ModelPart eyes = p.get("eyes");
         if (eyes != null) {
            eyes.yScale = 1.0F - 0.85F * sleepy;
         }

         TailsAndPets.snoring(p, age, sleepy, pet.yRot);
      };
   }

   private static void bat() {
      Cosmetics.Builder b = Cosmetics.pet("pet_bat", "Baby Bat", "Fledermaus-Baby")
         .group("pet", -8.0F, -10.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.9F, -1.0F, -0.8F, 1.8F, 2.2F, 1.6F, BAT)
         .child("head", "pet", 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.0F, -1.8F, -1.0F, 2.0F, 1.8F, 1.8F, BAT)
         .box(-0.4F, -0.85F, -1.2F, 0.8F, 0.5F, 0.3F, BAT_SNOUT)
         .box(-0.32F, -0.38F, -1.06F, 0.16F, 0.3F, 0.1F, WalkingPets.TOOTH)
         .box(0.16F, -0.38F, -1.06F, 0.16F, 0.3F, 0.1F, WalkingPets.TOOTH)
         .box(-1.1F, 0.0F, -0.95F, 2.2F, 0.6F, 1.8F, BAT_FLUFF)
         .box(0.3F, -3.0F, -0.3F, 0.7F, 1.3F, 0.5F, BAT)
         .box(-1.0F, -3.0F, -0.3F, 0.7F, 1.3F, 0.5F, BAT)
         .box(0.45F, -2.75F, -0.33F, 0.4F, 0.9F, 0.05F, Cosmetics.PINK)
         .box(-0.85F, -2.75F, -0.33F, 0.4F, 0.9F, 0.05F, Cosmetics.PINK)
         .child("eyes", "head", 0.0F, -1.2F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 0.18F, -0.4F, -1.0F, 0.7F, 0.75F, BAT_IRIS);
      b.child("wingL", "pet", 0.9F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(0.0F, -0.08F, -1.2F, 1.4F, 0.16F, 2.0F, BAT_WING)
         .box(1.4F, -0.08F, -1.2F, 1.0F, 0.16F, 2.6F, BAT_WING)
         .box(2.4F, -0.08F, -1.2F, 1.0F, 0.16F, 1.8F, BAT_WING)
         .box(1.3F, -0.11F, -1.1F, 0.2F, 0.22F, 2.8F, BAT)
         .box(2.35F, -0.11F, -1.1F, 0.2F, 0.22F, 2.2F, BAT)
         .box(3.2F, -0.12F, -1.6F, 0.3F, 0.24F, 0.5F, HORN)
         .box(0.0F, -0.12F, -1.25F, 3.4F, 0.24F, 0.3F, BAT)
         .child("wingR", "pet", -0.9F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.4F, -0.08F, -1.2F, 1.4F, 0.16F, 2.0F, BAT_WING)
         .box(-2.4F, -0.08F, -1.2F, 1.0F, 0.16F, 2.6F, BAT_WING)
         .box(-3.4F, -0.08F, -1.2F, 1.0F, 0.16F, 1.8F, BAT_WING)
         .box(-1.5F, -0.11F, -1.1F, 0.2F, 0.22F, 2.8F, BAT)
         .box(-2.55F, -0.11F, -1.1F, 0.2F, 0.22F, 2.2F, BAT)
         .box(-3.5F, -0.12F, -1.6F, 0.3F, 0.24F, 0.5F, HORN)
         .box(-3.4F, -0.12F, -1.25F, 3.4F, 0.24F, 0.3F, BAT)
         .child("feet", "pet", 0.0F, 1.2F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.6F, 0.0F, -0.2F, 0.3F, 0.6F, 0.3F, BAT)
         .box(0.3F, 0.0F, -0.2F, 0.3F, 0.6F, 0.3F, BAT);
      TailsAndPets.snore(b, -4.5F).anim(flyer(true)).done();
   }

   static Cosmetics.Animator flyer(boolean bat) {
      return flyer(bat ? 0 : 1);
   }

   static Cosmetics.Animator flyer(int kind) {
      boolean bat = kind == 0;
      boolean dragon = kind == 2;
      return (p, age, walk) -> {
         float sh = PetMood.chestArmor ? -1.0F : 0.0F;
         float s = Cosmetics.live ? PetMood.sleep(age) : 0.0F;
         float lie = smooth(s);
         float sleepy = s > 0.8F ? (s - 0.8F) / 0.2F : 0.0F;
         float ang = bat ? age * 0.09F + 0.6F * (float)Math.sin(age * 0.13F) : age * (dragon ? 0.055F : 0.045F) + 0.2F * (float)Math.sin(age * 0.03F);
         float r = bat ? 11.0F + 2.0F * (float)Math.sin(age * 0.21F) : (dragon ? 14.0F : 16.0F) + 3.0F * (float)Math.sin(age * 0.05F);
         float fy = bat ? -9.0F + 2.5F * (float)Math.sin(age * 0.17F) + 1.2F * (float)Math.sin(age * 0.5F) : -11.0F + 2.0F * (float)Math.sin(age * 0.08F);
         float fx = (float)Math.cos(ang) * r;
         float fz = (float)Math.sin(ang) * r;
         float tx = -((float)Math.sin(ang));
         float tz = (float)Math.cos(ang);
         float fyaw = (float)Math.atan2(-tx, -tz);
         float perch;
         if (bat) {
            boolean night = Minecraft.getInstance().level != null && Minecraft.getInstance().level.isDarkOutside();
            float target = Cosmetics.live && night ? 1.0F : 0.0F;
            if (Cosmetics.live) {
               float d = batLastAge < 0.0F ? 0.0F : Math.max(0.0F, Math.min(2.0F, age - batLastAge));
               batLastAge = age;
               batHang = target > batHang ? Math.min(target, batHang + d * 0.04F) : Math.max(target, batHang - d * 0.04F);
               perch = smooth(batHang);
            } else {
               perch = 0.0F;
            }
         } else {
            float c = age % 400.0F;
            perch = c < 260.0F ? 0.0F : (c < 285.0F ? smooth((c - 260.0F) / 25.0F) : (c < 375.0F ? 1.0F : 1.0F - smooth((c - 375.0F) / 25.0F)));
         }

         perch = Math.max(perch, lie);
         float scaleFly = 1.1F;
         float scalePerch = bat ? 1.0F : (dragon ? 0.9F : 0.85F);
         float sc = lerp(scaleFly, scalePerch, perch);
         float px = -6.0F;
         float py = bat ? sh + 2.0F : sh - (dragon ? 1.7F : 2.6F) * sc;
         float pz = bat ? -2.6F : 0.3F;
         float arc = (float)Math.sin(perch * Math.PI);
         float x = lerp(fx, px, perch);
         float y = lerp(fy, py, perch) - arc * 3.0F;
         float z = lerp(fz, pz, perch);
         float yRot = wrap(fyaw) * (1.0F - perch);
         float bank = (bat ? -0.45F : -0.3F) * (1.0F - perch);
         float flip = bat ? (float) Math.PI * perch : 0.0F;
         if (!bat) {
            yRot += 0.6F * (float)Math.sin(age * 0.04F) * perch * (1.0F - lie);
         }

         float xRot = 0.0F;
         float hop = Cosmetics.live ? PetMood.hop(age) : -1.0F;
         if (hop >= 0.0F) {
            if (bat) {
               y -= (float)Math.sin(hop * Math.PI) * 3.0F;
            } else {
               xRot -= smooth(hop) * (float) Math.PI * 2.0F;
            }
         }

         y += (1.0F - perch) * (float)Math.sin(age * (bat ? 0.9F : 0.3F)) * (bat ? 0.8F : 0.5F);
         ModelPart pet = p.get("pet");
         pet.x = x;
         pet.y = y;
         pet.z = z;
         pet.yRot = yRot;
         pet.xRot = xRot + (bat ? 0.0F : 0.15F * (1.0F - perch));
         pet.zRot = bank + flip;
         pet.xScale = pet.yScale = pet.zScale = sc;
         ModelPart wingL = p.get("wingL");
         ModelPart wingR = p.get("wingR");
         wingL.resetPose();
         wingR.resetPose();
         float fly = 1.0F - perch;
         if (bat) {
            float flap = 0.2F + 0.9F * (float)Math.sin(age * 1.5F);
            wingL.zRot = lerp(-flap, 1.35F, perch);
            wingR.zRot = lerp(flap, -1.35F, perch);
         } else if (dragon) {
            float glide = age % 120.0F < 35.0F ? 1.0F : 0.0F;
            float flap = 0.2F + 0.7F * (float)Math.sin(age * 0.6F) * (1.0F - 0.8F * glide);
            wingL.zRot = lerp(-flap, 0.55F, perch);
            wingR.zRot = lerp(flap, -0.55F, perch);
         } else {
            float glide = 0.5F + 0.5F * (float)Math.sin(age * 0.03F);
            float flap = 0.55F * (float)Math.sin(age * 0.45F) * (0.2F + 0.8F * glide);
            float spread = 1.45F + flap;
            float ruffle = perch > 0.9F && age % 90.0F < 8.0F ? (float)Math.sin(age % 90.0F / 8.0F * Math.PI) * 0.5F : 0.0F;
            wingL.zRot = -(spread * fly + ruffle * (1.0F - lie));
            wingR.zRot = spread * fly + ruffle * (1.0F - lie);
         }

         ModelPart eyes = p.get("eyes");
         if (eyes != null) {
            float blink = age % 91.0F < 3.0F ? 0.15F : 1.0F;
            eyes.yScale = Math.min(blink, 1.0F - 0.85F * sleepy);
         }

         TailsAndPets.snoring(p, age, sleepy, yRot);
      };
   }

   private static float wrap(float a) {
      return (float)Math.toRadians(Mth.wrapDegrees((float)Math.toDegrees(a)));
   }

   private static float smooth(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t * t * (3.0F - 2.0F * t);
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private ClimbingPets() {
   }

   private record Spot(float x, float y, float z, float yRot, float cling) {
   }
}
