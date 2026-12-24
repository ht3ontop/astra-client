package com.astra.studio.cosmetic;

import net.minecraft.client.model.geom.ModelPart;

final class MonkeyPet {
   static final Cosmetics.Mat MONKEY = Cosmetics.dye(Cosmetics.m(-8762582, -10340066, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat MONKEY_FACE = Cosmetics.m(-1324640, -2510202, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat MONKEY_EAR = Cosmetics.m(-1922934, -3370896, Cosmetics.Pattern.NOISE);
   private static final float CYCLE = 300.0F;
   private static final float SIDE = 9.2F;
   private static final float SEAT = 6.0F;
   private static final float HANG_DROP = 6.2F;
   private static final float SCALE = 1.1F;

   static void register() {
      Cosmetics.Builder b = Cosmetics.pet("pet_monkey", "Monkey", "Affe")
         .group("pet", -6.0F, 0.0F, 0.3F, 0.0F, 0.0F, 0.0F)
         .child("body", "pet", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.4F, -3.4F, -1.0F, 2.8F, 3.4F, 2.0F, MONKEY)
         .box(-1.0F, -2.9F, -1.14F, 2.0F, 2.4F, 0.25F, MONKEY_FACE)
         .box(-0.12F, -1.2F, -1.18F, 0.24F, 0.24F, 0.1F, MONKEY_EAR)
         .child("head", "body", 0.0F, -3.4F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.5F, -2.8F, -1.4F, 3.0F, 2.8F, 2.6F, MONKEY)
         .box(-1.2F, -1.95F, -1.52F, 2.4F, 1.7F, 0.2F, MONKEY_FACE)
         .box(0.2F, -2.4F, -1.52F, 0.9F, 0.5F, 0.2F, MONKEY_FACE)
         .box(-1.1F, -2.4F, -1.52F, 0.9F, 0.5F, 0.2F, MONKEY_FACE)
         .box(-0.85F, -1.1F, -1.9F, 1.7F, 0.95F, 0.5F, MONKEY_FACE)
         .box(-0.5F, -0.55F, -1.96F, 1.0F, 0.13F, 0.1F, WalkingPets.MOUTH)
         .box(-0.25F, -0.95F, -1.95F, 0.16F, 0.16F, 0.1F, WalkingPets.MOUTH)
         .box(0.09F, -0.95F, -1.95F, 0.16F, 0.16F, 0.1F, WalkingPets.MOUTH)
         .box(-0.5F, -3.2F, -0.9F, 1.0F, 0.6F, 1.2F, MONKEY)
         .box(-0.25F, -3.5F, -0.6F, 0.5F, 0.5F, 0.6F, MONKEY)
         .box(1.45F, -2.2F, -0.35F, 0.8F, 1.2F, 0.6F, MONKEY)
         .box(-2.25F, -2.2F, -0.35F, 0.8F, 1.2F, 0.6F, MONKEY)
         .box(1.55F, -2.0F, -0.42F, 0.5F, 0.8F, 0.15F, MONKEY_EAR)
         .box(-2.05F, -2.0F, -0.42F, 0.5F, 0.8F, 0.15F, MONKEY_EAR)
         .child("eyes", "head", 0.0F, -1.7F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 0.2F, -0.4F, -1.55F, 0.8F, 0.9F, WalkingPets.BROWN_EYE);
      b.child("armL", "body", 1.4F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(0.0F, -0.4F, -0.4F, 0.8F, 3.6F, 0.8F, MONKEY)
         .box(-0.05F, 2.9F, -0.45F, 0.9F, 0.8F, 0.9F, MONKEY_FACE)
         .child("armR", "body", -1.4F, -3.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.8F, -0.4F, -0.4F, 0.8F, 3.6F, 0.8F, MONKEY)
         .box(-0.85F, 2.9F, -0.45F, 0.9F, 0.8F, 0.9F, MONKEY_FACE)
         .child("legL", "body", 0.75F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.45F, 0.0F, -0.45F, 0.9F, 2.4F, 0.9F, MONKEY)
         .box(-0.5F, 2.0F, -0.9F, 1.0F, 0.5F, 1.3F, MONKEY_FACE)
         .child("legR", "body", -0.75F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.45F, 0.0F, -0.45F, 0.9F, 2.4F, 0.9F, MONKEY)
         .box(-0.5F, 2.0F, -0.9F, 1.0F, 0.5F, 1.3F, MONKEY_FACE);
      b.child("t0", "body", 0.0F, -0.6F, 1.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.25F, -0.25F, -0.1F, 0.5F, 0.5F, 1.8F, MONKEY)
         .child("t1", "t0", 0.0F, 0.0F, 1.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.23F, -0.23F, -0.1F, 0.46F, 0.46F, 1.7F, MONKEY)
         .child("t2", "t1", 0.0F, 0.0F, 1.5F, 0.0F, 0.0F, 0.0F)
         .box(-0.21F, -0.21F, -0.1F, 0.42F, 0.42F, 1.5F, MONKEY)
         .child("t3", "t2", 0.0F, 0.0F, 1.3F, 0.0F, 0.0F, 0.0F)
         .box(-0.2F, -0.2F, -0.1F, 0.4F, 0.4F, 1.0F, MONKEY)
         .box(-0.28F, -0.28F, 0.8F, 0.56F, 0.56F, 0.6F, MONKEY_FACE);
      TailsAndPets.snore(b, -7.0F).anim(climb()).done();
   }

   private static MonkeyPet.Pose pose(float c, float age, float sh) {
      float half = (float) (Math.PI / 2);
      if (c < 70.0F) {
         return new MonkeyPet.Pose(-6.0F, sh, 0.3F, 0.0F, 0.0F, 0.0F, 0.0F);
      } else if (c < 100.0F) {
         float f = (c - 70.0F) / 30.0F;
         float e = smooth(f);
         float arc = (float)Math.sin(e * Math.PI);
         return new MonkeyPet.Pose(
            lerp(-6.0F, 9.2F, e),
            sh + 0.3F * e + 0.6F * arc,
            0.3F + 3.2F * arc,
            -half * smooth(f * 3.0F),
            0.6F * (float)Math.sin(f * Math.PI * 2.0) * (1.0F - 0.5F * f),
            smooth(f * 2.5F),
            0.0F
         );
      } else if (c < 160.0F) {
         float f = (c - 100.0F) / 60.0F;
         float env = (float)Math.sin(f * Math.PI);
         return new MonkeyPet.Pose(
            9.2F, sh + 0.3F, 0.3F, -half, 0.45F * (float)Math.sin((c - 100.0F) * 0.22F) * env, 1.0F, smooth(Math.min(f, 1.0F - f) * 6.0F)
         );
      } else if (c < 185.0F) {
         float f = (c - 160.0F) / 25.0F;
         float e = smooth(f);
         return new MonkeyPet.Pose(
            lerp(9.2F, 6.0F, e), lerp(sh + 0.3F, sh, e) - 1.2F * (float)Math.sin(e * Math.PI), 0.3F, lerp(-half, 0.0F, e), 0.0F, 1.0F - e, 0.0F
         );
      } else if (c < 240.0F) {
         return new MonkeyPet.Pose(6.0F, sh, 0.3F, 0.0F, 0.0F, 0.0F, 0.0F);
      } else if (c < 270.0F) {
         float f = (c - 240.0F) / 30.0F;
         float e = smooth(f);
         float arc = (float)Math.sin(e * Math.PI);
         return new MonkeyPet.Pose(
            lerp(6.0F, -9.2F, e),
            sh + 0.3F * e + 0.6F * arc,
            0.3F - 3.6F * arc,
            half * smooth(f * 3.0F),
            -0.6F * (float)Math.sin(f * Math.PI * 2.0) * (1.0F - 0.5F * f),
            smooth(f * 2.5F),
            0.0F
         );
      } else if (c < 285.0F) {
         float f = (c - 270.0F) / 15.0F;
         return new MonkeyPet.Pose(-9.2F, sh + 0.3F, 0.3F, half, -0.35F * (float)Math.sin(f * Math.PI * 2.0), 1.0F, 0.0F);
      } else {
         float f = (c - 285.0F) / 15.0F;
         float e = smooth(f);
         return new MonkeyPet.Pose(
            lerp(-9.2F, -6.0F, e), lerp(sh + 0.3F, sh, e) - 1.2F * (float)Math.sin(e * Math.PI), 0.3F, lerp(half, 0.0F, e), 0.0F, 1.0F - e, 0.0F
         );
      }
   }

   private static Cosmetics.Animator climb() {
      return (p, age, walk) -> {
         float sh = PetMood.chestArmor ? -1.0F : 0.0F;
         MonkeyPet.Pose q = pose(age % 300.0F, age, sh);
         float s = Cosmetics.live ? PetMood.sleep(age) : 0.0F;
         float lie = s * s * (3.0F - 2.0F * s);
         float sleepy = s > 0.8F ? (s - 0.8F) / 0.2F : 0.0F;
         float hang = q.hang() * (1.0F - lie);
         float sit = 1.0F - hang;
         ModelPart pet = p.get("pet");
         float x = lerp(q.x(), -6.0F, lie);
         float y = lerp(q.y(), sh, lie);
         float z = lerp(q.z(), 0.3F, lie);
         float yRot = lerp(q.yRot(), 0.0F, lie);
         float zRot = q.zRot() * (1.0F - lie);
         float hop = Cosmetics.live ? PetMood.hop(age) : -1.0F;
         if (hop >= 0.0F) {
            y -= (float)Math.sin(hop * Math.PI) * 3.5F;
            yRot += smooth(hop) * (float) Math.PI * 2.0F;
         }

         pet.x = x;
         pet.y = y;
         pet.z = z;
         pet.xRot = 0.12F * (float)Math.sin(age * 0.17F) * hang;
         pet.yRot = yRot;
         pet.zRot = zRot;
         pet.xScale = pet.yScale = pet.zScale = 1.1F;
         ModelPart body = p.get("body");
         body.resetPose();
         float breath = lie > 0.0F ? (float)Math.sin(age * 0.1F) * lie : 0.0F;
         body.y = hang * 6.2F;
         body.xRot = 0.35F * lie;
         body.yScale = 1.0F + breath * 0.04F;
         ModelPart armL = p.get("armL");
         ModelPart armR = p.get("armR");
         armL.resetPose();
         armR.resetPose();
         float sq = age % 110.0F;
         float scratch = sit > 0.9F && lie < 0.1F && sq < 26.0F ? (float)Math.sin(sq / 26.0F * Math.PI) : 0.0F;
         float reach = (float)Math.sin(age * 0.35F) * 0.25F;
         float restL = -0.45F - 0.6F * lie;
         float restR = -0.45F - 0.6F * lie - 2.2F * scratch;
         float upL = (float) Math.PI - reach;
         float upR = (float) Math.PI + reach;
         float freeR = 0.35F * (float)Math.sin(age * 0.3F) - 0.6F;
         armL.xRot = lerp(restL, upL, hang);
         armR.xRot = lerp(restR, lerp(upR, freeR, q.oneArm()), hang);
         armL.zRot = -0.15F * sit;
         armR.zRot = 0.15F * sit + 0.25F * scratch;
         ModelPart legL = p.get("legL");
         ModelPart legR = p.get("legR");
         legL.resetPose();
         legR.resetPose();
         float dangle = (float)Math.sin(age * 0.12F) * 0.18F;
         legL.xRot = lerp(-1.35F + dangle, -0.35F + 0.3F * (float)Math.sin(age * 0.21F), hang);
         legR.xRot = lerp(-1.35F - dangle, -0.35F - 0.3F * (float)Math.sin(age * 0.21F), hang);
         ModelPart head = p.get("head");
         head.resetPose();
         head.yRot = (float)Math.sin(age * 0.04F) * 0.6F * (1.0F - lie);
         head.xRot = 0.25F * hang + 0.5F * lie - 0.15F * scratch;
         head.zRot = (float)Math.sin(age * 0.07F) * 0.08F * sit;
         ModelPart eyes = p.get("eyes");
         if (eyes != null) {
            float blink = age % 89.0F < 3.0F ? 0.15F : 1.0F;
            eyes.yScale = Math.min(blink, 1.0F - 0.85F * sleepy);
         }

         for (int i = 0; i < 4; i++) {
            ModelPart t = p.get("t" + i);
            if (t != null) {
               t.resetPose();
               float wave = (float)Math.sin(age * 0.09F - i * 0.8F);
               t.xRot = (i == 0 ? -0.9F : 0.35F + 0.15F * i) * (1.0F - 0.5F * hang) + 0.15F * wave + (i == 0 ? 0.6F * hang : 0.0F);
               t.yRot = 0.25F * (float)Math.sin(age * 0.06F - i * 0.5F) * (1.0F - lie);
            }
         }

         TailsAndPets.snoring(p, age, sleepy, yRot);
      };
   }

   private static float smooth(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t * t * (3.0F - 2.0F * t);
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private MonkeyPet() {
   }

   private record Pose(float x, float y, float z, float yRot, float zRot, float hang, float oneArm) {
   }
}
