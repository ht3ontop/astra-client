package com.astra.studio.cosmetic;

import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.ModelPart;

final class NewPets {
   static final Cosmetics.Mat CAPY = Cosmetics.dye(Cosmetics.m(-6656443, -8103370, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat CAPY_DARK = Cosmetics.m(-10731479, -11783135, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat CAPY_LID = Cosmetics.dye(Cosmetics.m(-7708614, -7708614, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat ORANGE = Cosmetics.m(-26081, -1016052, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat LEAF = Cosmetics.m(-10506694, -11890640, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat AXO = Cosmetics.dye(Cosmetics.m(-412474, -1008462, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat AXO_LIGHT = Cosmetics.m(-7962, -405286, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat AXO_GILL = Cosmetics.m(-1813892, -3589016, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat UNI = Cosmetics.dye(Cosmetics.m(-527365, -1515278, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat UNI_NOSE = Cosmetics.m(-602147, -1327922, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat HOOF = Cosmetics.m(-4744480, -6126384, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat HORN = Cosmetics.glow(-10406, -3144, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat[] MANE = new Cosmetics.Mat[]{
      Cosmetics.m(-28736, -690514, Cosmetics.Pattern.NOISE),
      Cosmetics.m(-4617230, -5999388, Cosmetics.Pattern.NOISE),
      Cosmetics.m(-8407302, -9920534, Cosmetics.Pattern.NOISE),
      Cosmetics.m(-8395836, -10039121, Cosmetics.Pattern.NOISE)
   };
   private static final Cosmetics.Mat UNI_EYE = Cosmetics.m(-8761408, -7051048, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat LION = Cosmetics.dye(Cosmetics.m(-1724841, -2909628, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat LION_LIGHT = Cosmetics.m(-267317, -1321298, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat LION_MANE = Cosmetics.m(-6663132, -8634600, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat LION_MANE_LIGHT = Cosmetics.m(-3901648, -5414108, Cosmetics.Pattern.NOISE);
   private static final Cosmetics.Mat LION_EYE = Cosmetics.m(-871376, -9094, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat RED = Cosmetics.dye(Cosmetics.m(-3910102, -5356002, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat RED_DARK = Cosmetics.m(-13426404, -14149356, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat RED_WHITE = Cosmetics.m(-265756, -1253942, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SHARK = Cosmetics.dye(Cosmetics.m(-9663064, -10847595, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat SHARK_WHITE = Cosmetics.m(-919815, -2234387, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SHARK_GILL = Cosmetics.m(-12625038, -12625038, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat GUM = Cosmetics.m(-4700582, -6276532, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BUBBLE = Cosmetics.m(-3739905, -1377537, Cosmetics.Pattern.NOISE);
   private static final float STAND_TILT = 1.25F;
   private static final float STAND_Y = -5.8F;

   private NewPets() {
   }

   static void register() {
      capybara();
      axolotl();
      unicorn();
      lion();
      redPanda();
      shark();
   }

   private static Cosmetics.Builder start(String id, String en, String de, float bh) {
      return Cosmetics.walker(id, en, de).group("pet", -13.0F, 24.0F, 2.0F, 0.0F, 0.0F, 0.0F).child("body", "pet", 0.0F, -bh, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   private static PetWalk.Frame frame(float age) {
      return Cosmetics.live ? PetWalk.frame(age) : PetWalk.demo(age);
   }

   private static void capybara() {
      Cosmetics.Builder b = start("pet_capybara", "Capybara", "Capybara", 4.5F)
         .box(-2.3F, -2.1F, -3.8F, 4.6F, 4.1F, 8.0F, CAPY)
         .box(-1.9F, -2.5F, -2.8F, 3.8F, 0.5F, 6.2F, CAPY)
         .box(-2.55F, -1.4F, 1.1F, 5.1F, 3.2F, 2.7F, CAPY)
         .box(-1.8F, 1.85F, -3.2F, 3.6F, 0.3F, 6.6F, CAPY);
      WalkingPets.legs(b, 1.4F, -2.7F, 2.8F, 1.7F, 1.4F, 2.8F, 0.6F, CAPY, CAPY_DARK, null);
      b.child("head", "body", 0.0F, -1.2F, -3.4F, 0.0F, 0.0F, 0.0F)
         .box(-2.0F, -3.7F, -3.1F, 4.0F, 4.2F, 3.9F, CAPY)
         .box(-1.6F, -2.0F, -5.5F, 3.2F, 2.5F, 2.6F, CAPY)
         .box(-1.35F, -2.15F, -5.65F, 2.7F, 1.2F, 0.9F, CAPY_DARK)
         .box(0.35F, -1.75F, -5.72F, 0.5F, 0.35F, 0.1F, WalkingPets.MOUTH)
         .box(-0.85F, -1.75F, -5.72F, 0.5F, 0.35F, 0.1F, WalkingPets.MOUTH)
         .box(-0.08F, -0.95F, -5.56F, 0.16F, 0.6F, 0.1F, WalkingPets.MOUTH)
         .box(-0.8F, -0.38F, -5.56F, 1.6F, 0.15F, 0.1F, WalkingPets.MOUTH)
         .box(1.2F, -1.5F, -3.2F, 0.75F, 0.5F, 0.15F, WalkingPets.BLUSH)
         .box(-1.95F, -1.5F, -3.2F, 0.75F, 0.5F, 0.15F, WalkingPets.BLUSH);

      for (int side = -1; side <= 1; side += 2) {
         b.child(side > 0 ? "hearL" : "hearR", "head", side * 1.5F, -3.6F, -0.1F, 0.0F, 0.0F, 0.0F)
            .box(-0.5F, -0.8F, -0.35F, 1.0F, 1.0F, 0.7F, CAPY)
            .box(-0.3F, -0.55F, -0.42F, 0.6F, 0.6F, 0.1F, CAPY_DARK);
      }

      b.child("eyes", "head", 0.0F, -2.65F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 0.65F, -0.5F, -3.1F, 1.05F, 1.05F, WalkingPets.BROWN_EYE);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(0.58F, 1.2F, side), -0.62F, -3.28F, 1.2F, 0.42F, 0.3F, CAPY_LID);
      }

      b.child("orange", "head", 0.0F, -3.7F, -1.2F, 0.0F, 0.0F, 0.0F)
         .box(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F, ORANGE)
         .box(-1.2F, -1.65F, -0.75F, 2.4F, 1.3F, 1.5F, ORANGE)
         .box(-0.75F, -1.65F, -1.2F, 1.5F, 1.3F, 2.4F, ORANGE)
         .box(-0.15F, -2.4F, -0.15F, 0.3F, 0.5F, 0.3F, CAPY_DARK)
         .box(0.05F, -2.5F, -0.35F, 1.1F, 0.2F, 0.7F, LEAF);
      b.child("t0", "body", 0.0F, -0.6F, 3.7F, 0.0F, 0.0F, 0.0F).box(-0.5F, -0.3F, -0.2F, 1.0F, 0.9F, 0.6F, CAPY);
      Cosmetics.Animator base = WalkingPets.gait(4.5F, 2.1F, 5, 1.0F);
      TailsAndPets.snore(b, -12.5F).anim((p, age, walk) -> {
         base.pose(p, age, walk);
         PetWalk.Frame f = frame(age);
         ModelPart o = p.get("orange");
         o.resetPose();
         Cosmetics.Def hat = PetExtras.hat(Cosmetics.byId("pet_capybara"));
         o.visible = hat == null || PetHats.place(hat.id()) != PetHats.Place.TOP;
         o.zRot = 0.1F * Mth.sin(age * 0.07F) + 0.16F * Mth.sin(f.step()) * f.amp();
         o.y = o.y - (Math.abs(Mth.sin(f.step())) * 0.35F * f.amp() + 1.4F * f.air());
      }).done();
   }

   private static void axolotl() {
      Cosmetics.Builder b = start("pet_axolotl", "Axolotl", "Axolotl", 2.0F)
         .box(-1.7F, -1.1F, -2.8F, 3.4F, 2.2F, 5.8F, AXO)
         .box(-1.4F, 0.95F, -2.5F, 2.8F, 0.25F, 5.2F, AXO_LIGHT)
         .box(-0.2F, -1.75F, -0.8F, 0.4F, 0.8F, 3.8F, AXO_GILL);
      WalkingPets.legs(b, 1.6F, -1.9F, 2.0F, 0.4F, 0.95F, 1.6F, 0.35F, AXO, AXO_LIGHT, null);
      b.child("head", "body", 0.0F, -0.2F, -2.6F, 0.0F, 0.0F, 0.0F)
         .box(-2.4F, -2.2F, -3.1F, 4.8F, 3.0F, 3.4F, AXO)
         .box(-1.9F, -2.6F, -2.6F, 3.8F, 0.5F, 2.6F, AXO)
         .box(-2.0F, 0.55F, -2.9F, 4.0F, 0.35F, 2.9F, AXO_LIGHT)
         .box(-0.8F, -0.1F, -3.17F, 1.6F, 0.16F, 0.1F, WalkingPets.MOUTH)
         .box(0.75F, -0.35F, -3.17F, 0.3F, 0.3F, 0.1F, WalkingPets.MOUTH)
         .box(-1.05F, -0.35F, -3.17F, 0.3F, 0.3F, 0.1F, WalkingPets.MOUTH)
         .box(1.45F, -0.5F, -3.17F, 0.7F, 0.45F, 0.1F, AXO_GILL)
         .box(-2.15F, -0.5F, -3.17F, 0.7F, 0.45F, 0.1F, AXO_GILL);

      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < 3; i++) {
            float len = i == 1 ? 2.7F : 2.3F;
            b.child("gill" + (side > 0 ? "L" : "R") + i, "head", side * 2.25F, -1.9F + i * 0.9F, -0.7F, 0.0F, 0.0F, 0.0F)
               .box(WalkingPets.mx(0.0F, len, side), -0.25F, -0.25F, len, 0.5F, 0.5F, AXO_GILL)
               .box(WalkingPets.mx(0.7F, 0.5F, side), -0.7F, -0.15F, 0.5F, 1.4F, 0.3F, AXO_GILL)
               .box(WalkingPets.mx(1.6F, 0.5F, side), -0.65F, -0.15F, 0.5F, 1.3F, 0.3F, AXO_GILL);
         }
      }

      b.child("eyes", "head", 0.0F, -1.15F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 1.0F, -0.5F, -3.1F, 0.95F, 1.05F, null);
      b.child("t0", "body", 0.0F, -0.1F, 2.9F, 0.0F, 0.0F, 0.0F)
         .box(-1.0F, -0.8F, -0.2F, 2.0F, 1.6F, 1.9F, AXO)
         .box(-0.2F, -1.6F, -0.2F, 0.4F, 0.9F, 2.0F, AXO_GILL)
         .child("t1", "t0", 0.0F, 0.0F, 1.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.65F, -0.6F, -0.2F, 1.3F, 1.2F, 1.9F, AXO)
         .box(-0.2F, -1.6F, -0.1F, 0.4F, 2.6F, 2.0F, AXO_GILL)
         .child("t2", "t1", 0.0F, 0.0F, 1.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, -0.4F, -0.2F, 0.7F, 0.8F, 1.4F, AXO)
         .box(-0.2F, -1.3F, -0.1F, 0.4F, 2.1F, 1.5F, AXO_GILL)
         .box(-0.2F, -0.7F, 1.3F, 0.4F, 1.1F, 0.7F, AXO_GILL);
      Cosmetics.Animator base = WalkingPets.gait(2.0F, 1.2F, 17, 1.0F);
      TailsAndPets.snore(b, -7.5F)
         .anim(
            (p, age, walk) -> {
               base.pose(p, age, walk);
               PetWalk.Frame f = frame(age);
               float busy = Math.max(f.amp(), f.swim());

               for (int ix = 0; ix < 3; ix++) {
                  for (int side = -1; side <= 1; side += 2) {
                     ModelPart g = p.get("gill" + (side > 0 ? "L" : "R") + ix);
                     g.resetPose();
                     float w = Mth.sin(age * 0.1F - ix * 0.8F);
                     g.zRot = side * ((ix - 1) * 0.5F + 0.1F * w);
                     g.yRot = -side * (0.25F + 0.35F * busy + 0.14F * w);
                  }

                  ModelPart t = p.get("t" + ix);
                  t.resetPose();
                  t.yRot = Mth.sin(age * 0.09F - ix * 0.8F) * 0.16F * (1.0F - busy)
                     + Mth.sin(age * 0.32F - ix * 0.8F) * 0.4F * busy;
               }
            }
         )
         .done();
   }

   private static void unicorn() {
      Cosmetics.Builder b = start("pet_unicorn", "Unicorn", "Einhorn", 6.0F)
         .box(-1.9F, -1.8F, -3.3F, 3.8F, 3.5F, 6.8F, UNI)
         .box(-2.05F, -1.3F, 1.2F, 4.1F, 2.6F, 2.2F, UNI);
      WalkingPets.legs(b, 1.2F, -2.4F, 2.6F, 1.4F, 1.25F, 4.6F, 1.0F, UNI, HOOF, null);
      b.child("head", "body", 0.0F, -1.2F, -2.6F, 0.0F, 0.0F, 0.0F)
         .box(-1.6F, -5.9F, -2.7F, 3.2F, 3.3F, 3.5F, UNI)
         .box(-1.05F, -3.2F, -1.3F, 2.1F, 4.1F, 2.3F, UNI)
         .box(-1.15F, -4.0F, -4.4F, 2.3F, 1.7F, 2.0F, UNI_NOSE)
         .box(0.35F, -3.6F, -4.47F, 0.35F, 0.35F, 0.1F, WalkingPets.MOUTH)
         .box(-0.7F, -3.6F, -4.47F, 0.35F, 0.35F, 0.1F, WalkingPets.MOUTH)
         .box(-0.6F, -2.8F, -4.47F, 1.2F, 0.14F, 0.1F, WalkingPets.MOUTH)
         .box(1.2F, -4.05F, -2.78F, 0.4F, 0.4F, 0.12F, WalkingPets.BLUSH)
         .box(-1.6F, -4.05F, -2.78F, 0.4F, 0.4F, 0.12F, WalkingPets.BLUSH);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(0.75F, 0.85F, side), -7.0F, -0.6F, 0.85F, 1.2F, 0.6F, UNI)
            .box(WalkingPets.mx(0.95F, 0.45F, side), -6.75F, -0.67F, 0.45F, 0.85F, 0.1F, Cosmetics.PINK);
      }

      b.child("mane", "head", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.7F, -6.35F, -2.5F, 1.4F, 0.6F, 2.4F, MANE[0])
         .box(-1.5F, -6.15F, -2.95F, 1.3F, 1.1F, 0.5F, MANE[0])
         .box(-0.6F, -6.3F, 0.4F, 1.2F, 1.9F, 1.2F, MANE[0])
         .box(-0.65F, -4.6F, 0.65F, 1.3F, 1.7F, 1.3F, MANE[1])
         .box(-0.65F, -3.1F, 0.7F, 1.3F, 1.6F, 1.3F, MANE[2])
         .box(-0.55F, -1.7F, 0.7F, 1.1F, 1.4F, 1.1F, MANE[3])
         .box(-1.65F, -4.9F, 0.1F, 0.6F, 2.0F, 1.2F, MANE[1])
         .box(-1.5F, -3.2F, 0.0F, 0.6F, 1.8F, 1.1F, MANE[2])
         .box(-1.4F, -1.6F, 0.0F, 0.5F, 1.2F, 0.9F, MANE[3]);
      b.child("horn", "head", 0.0F, -5.8F, -1.7F, 0.28F, 0.0F, 0.0F)
         .box(-0.5F, -1.2F, -0.5F, 1.0F, 1.3F, 1.0F, HORN)
         .box(-0.35F, -2.3F, -0.35F, 0.7F, 1.2F, 0.7F, HORN)
         .box(-0.2F, -3.2F, -0.2F, 0.4F, 1.0F, 0.4F, HORN);
      b.child("eyes", "head", 0.0F, -4.65F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 0.45F, -0.6F, -2.7F, 1.0F, 1.2F, UNI_EYE);
      b.child("t0", "body", 0.0F, -1.1F, 3.3F, 0.0F, 0.0F, 0.0F)
         .box(-0.6F, -0.5F, -0.2F, 1.2F, 1.2F, 1.6F, MANE[0])
         .child("t1", "t0", 0.0F, 0.0F, 1.2F, 0.0F, 0.0F, 0.0F)
         .box(-0.8F, -0.7F, -0.2F, 1.6F, 1.5F, 1.7F, MANE[1])
         .child("t2", "t1", 0.0F, 0.0F, 1.4F, 0.0F, 0.0F, 0.0F)
         .box(-0.75F, -0.65F, -0.2F, 1.5F, 1.4F, 1.6F, MANE[2])
         .child("t3", "t2", 0.0F, 0.0F, 1.3F, 0.0F, 0.0F, 0.0F)
         .box(-0.5F, -0.45F, -0.2F, 1.0F, 1.0F, 1.4F, MANE[3]);
      Cosmetics.Animator base = WalkingPets.gait(6.0F, 1.8F, 16, 1.0F);
      TailsAndPets.snore(b, -15.0F).anim((p, age, walk) -> {
         base.pose(p, age, walk);
         PetWalk.Frame f = frame(age);
         float high = Mth.clamp((-p.get("body").y - 2.2F) / 3.0F, 0.0F, 1.0F) * (1.0F - 0.6F * f.amp()) * (1.0F - f.swim());

         for (int i = 0; i < 4; i++) {
            ModelPart t = p.get("t" + i);
            t.xRot = (i == 0 ? -0.7F : -0.22F) * high - (i == 0 ? 0.08F : 0.0F);
            t.yRot *= 0.6F;
         }

         p.get("mane").resetPose();
         ModelPart var10000 = p.get("mane");
         var10000.z = var10000.z + 0.15F * Mth.sin(f.step()) * f.amp();
      }).done();
   }

   private static void lion() {
      Cosmetics.Builder b = start("pet_lion", "Little Lion", "Mini-Löwe", 5.0F)
         .box(-2.0F, -1.8F, -3.5F, 4.0F, 3.7F, 7.4F, LION)
         .box(-1.6F, 1.65F, -3.0F, 3.2F, 0.35F, 6.4F, LION_LIGHT)
         .box(-2.2F, -0.9F, 1.4F, 4.4F, 2.7F, 2.2F, LION)
         .box(-2.1F, -1.9F, -4.0F, 4.2F, 3.6F, 1.7F, LION_MANE)
         .box(-1.2F, 1.5F, -3.9F, 2.4F, 0.8F, 1.3F, LION_MANE);
      WalkingPets.legs(b, 1.25F, -2.4F, 2.6F, 1.6F, 1.5F, 3.4F, 0.7F, LION, LION_LIGHT, null);
      b.child("head", "body", 0.0F, -1.4F, -3.6F, 0.0F, 0.0F, 0.0F)
         .box(-2.2F, -3.6F, -3.6F, 4.4F, 4.0F, 3.7F, LION)
         .box(-1.4F, -1.5F, -4.8F, 2.8F, 1.3F, 1.4F, LION_LIGHT)
         .box(-0.6F, -2.1F, -4.6F, 1.2F, 0.8F, 1.2F, LION)
         .box(-0.6F, -1.75F, -4.95F, 1.2F, 0.65F, 0.4F, WalkingPets.DOG_NOSE)
         .box(-0.08F, -1.1F, -4.87F, 0.16F, 0.7F, 0.1F, WalkingPets.MOUTH)
         .child("jaw", "head", 0.0F, -0.2F, -3.2F, 0.0F, 0.0F, 0.0F)
         .box(-1.1F, 0.0F, -1.4F, 2.2F, 0.65F, 1.7F, LION_LIGHT)
         .box(-0.8F, -0.04F, -1.3F, 1.6F, 0.1F, 1.2F, Cosmetics.PINK);
      b.child("mane", "head", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-3.0F, -4.4F, -2.5F, 6.0F, 5.6F, 1.2F, LION_MANE_LIGHT)
         .box(-3.6F, -4.9F, -1.6F, 7.2F, 6.6F, 2.4F, LION_MANE)
         .box(-2.9F, -4.4F, 0.6F, 5.8F, 5.6F, 1.2F, LION_MANE);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(2.0F, 1.3F, side), -5.4F, -1.2F, 1.3F, 0.7F, 1.5F, LION_MANE)
            .box(WalkingPets.mx(3.4F, 0.7F, side), -3.6F, -1.2F, 0.7F, 1.5F, 1.5F, LION_MANE)
            .box(WalkingPets.mx(3.4F, 0.7F, side), -1.2F, -1.2F, 0.7F, 1.7F, 1.5F, LION_MANE)
            .box(WalkingPets.mx(1.3F, 1.4F, side), 1.5F, -1.4F, 1.4F, 0.8F, 1.5F, LION_MANE)
            .box(WalkingPets.mx(2.8F, 0.6F, side), -2.4F, -2.2F, 0.6F, 1.4F, 0.8F, LION_MANE_LIGHT);
      }

      b.box(-0.8F, -5.5F, -1.4F, 1.6F, 0.8F, 1.6F, LION_MANE).box(-0.9F, 1.5F, -1.8F, 1.8F, 1.2F, 1.5F, LION_MANE);

      for (int side = -1; side <= 1; side += 2) {
         b.child(side > 0 ? "earL" : "earR", "head", side * 2.0F, -4.0F, -2.5F, 0.0F, 0.0F, 0.0F)
            .box(-0.75F, -1.2F, -0.35F, 1.5F, 1.4F, 0.7F, LION)
            .box(-0.45F, -0.85F, -0.43F, 0.9F, 0.9F, 0.1F, LION_LIGHT);
      }

      b.child("eyes", "head", 0.0F, -2.2F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.slitEyes(b, 0.6F, -0.65F, -3.6F, 1.25F, 1.2F, LION_EYE);
      b.child("t0", "body", 0.0F, -1.2F, 3.8F, 0.0F, 0.0F, 0.0F)
         .box(-0.4F, -0.4F, -0.2F, 0.8F, 0.8F, 2.0F, LION)
         .child("t1", "t0", 0.0F, 0.0F, 1.7F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, -0.35F, -0.2F, 0.7F, 0.7F, 2.0F, LION)
         .child("t2", "t1", 0.0F, 0.0F, 1.7F, 0.0F, 0.0F, 0.0F)
         .box(-0.35F, -0.35F, -0.2F, 0.7F, 0.7F, 1.8F, LION)
         .child("t3", "t2", 0.0F, 0.0F, 1.5F, 0.0F, 0.0F, 0.0F)
         .box(-0.8F, -0.8F, -0.2F, 1.6F, 1.6F, 1.6F, LION_MANE)
         .box(-0.45F, -0.45F, 1.3F, 0.9F, 0.9F, 0.7F, LION_MANE);
      TailsAndPets.snore(b, -12.5F).anim(BigPets.quietTail(WalkingPets.gait(5.0F, 1.9F, 0, 1.0F), 0.5F, false)).done();
   }

   private static void redPanda() {
      Cosmetics.Builder b = start("pet_red_panda", "Red Panda", "Roter Panda", 4.4F)
         .box(-2.1F, -1.8F, -3.5F, 4.2F, 3.5F, 7.2F, RED)
         .box(-1.8F, 1.45F, -3.2F, 3.6F, 0.35F, 6.6F, RED_DARK)
         .box(-1.5F, -0.4F, -3.75F, 3.0F, 2.0F, 0.5F, RED_DARK)
         .box(-2.3F, -0.8F, 1.2F, 4.6F, 2.5F, 2.2F, RED);
      WalkingPets.legs(b, 1.25F, -2.4F, 2.5F, 1.4F, 1.45F, 3.0F, 0.0F, RED_DARK, null, null);
      b.child("head", "body", 0.0F, -1.0F, -3.4F, 0.0F, 0.0F, 0.0F)
         .box(-2.5F, -3.4F, -3.4F, 5.0F, 3.8F, 3.6F, RED)
         .box(-1.1F, -1.4F, -4.7F, 2.2F, 1.4F, 1.5F, RED_WHITE)
         .box(-0.45F, -1.55F, -4.88F, 0.9F, 0.6F, 0.3F, WalkingPets.DOG_NOSE)
         .box(-0.07F, -0.95F, -4.76F, 0.14F, 0.4F, 0.1F, WalkingPets.MOUTH)
         .box(-0.5F, -0.58F, -4.76F, 1.0F, 0.14F, 0.1F, WalkingPets.MOUTH)
         .box(-3.0F, -1.4F, -2.9F, 6.0F, 1.5F, 1.5F, RED_WHITE);

      for (int side = -1; side <= 1; side += 2) {
         b.box(WalkingPets.mx(0.75F, 1.1F, side), -3.1F, -3.5F, 1.1F, 0.5F, 0.15F, RED_WHITE)
            .box(WalkingPets.mx(1.2F, 1.6F, side), -4.5F, -1.8F, 1.6F, 1.5F, 0.9F, RED_WHITE)
            .box(WalkingPets.mx(1.5F, 1.0F, side), -4.15F, -1.9F, 1.0F, 1.1F, 0.15F, RED_DARK)
            .box(WalkingPets.mx(1.3F, 1.4F, side), -4.4F, -0.95F, 1.4F, 1.4F, 0.3F, RED);
      }

      b.child("eyes", "head", 0.0F, -1.95F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 0.6F, -0.5F, -3.4F, 1.05F, 1.05F, WalkingPets.BROWN_EYE);
      b.child("t0", "body", 0.0F, -0.8F, 3.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.95F, -0.95F, -0.2F, 1.9F, 1.9F, 2.0F, RED)
         .child("t1", "t0", 0.0F, 0.0F, 1.8F, 0.0F, 0.0F, 0.0F)
         .box(-1.3F, -1.3F, -0.2F, 2.6F, 2.6F, 2.2F, RED)
         .child("t2", "t1", 0.0F, 0.0F, 1.9F, 0.0F, 0.0F, 0.0F)
         .box(-1.35F, -1.35F, -0.2F, 2.7F, 2.7F, 2.2F, RED)
         .child("t3", "t2", 0.0F, 0.0F, 1.9F, 0.0F, 0.0F, 0.0F)
         .box(-1.0F, -1.0F, -0.2F, 2.0F, 2.0F, 1.4F, RED_DARK);
      Cosmetics.Animator base = WalkingPets.gait(4.4F, 1.8F, 2, 1.0F);
      TailsAndPets.snore(b, -11.0F).anim((p, age, walk) -> {
         base.pose(p, age, walk);
         PetWalk.Frame f = frame(age);
         float q = (age + 20.0F) % 280.0F;
         float play = q < 60.0F ? Mth.clamp(Math.min(q, 60.0F - q) / 9.0F, 0.0F, 1.0F) * f.sit() : 0.0F;
         float s = Math.max(f.alarm(), play) * (1.0F - Math.max(f.ride(), f.swim())) * (Cosmetics.live ? 1.0F - PetMood.sleep(age) : 1.0F);
         if (!(s <= 0.001F)) {
            s = s * s * (3.0F - 2.0F * s);
            ModelPart body = p.get("body");
            body.xRot = Mth.lerp(s, body.xRot, -1.25F);
            body.y = Mth.lerp(s, body.y, -5.8F);
            float wave = 0.16F * Mth.sin(age * 0.5F);

            for (String n : new String[]{"legFL", "legFR", "legBL", "legBR"}) {
               ModelPart leg = p.get(n);
               boolean front = n.charAt(3) == 'F';
               leg.xRot = Mth.lerp(s, leg.xRot, front ? -1.15F : 1.25F);
               leg.yScale = Mth.lerp(s, leg.yScale, 1.0F);
               if (front) {
                  leg.zRot = s * (n.charAt(4) == 'L' ? -1.0F : 1.0F) * (0.35F + wave);
               }
            }

            ModelPart head = p.get("head");
            head.xRot = Mth.lerp(s, head.xRot, 1.15F);
            p.get("t0").xRot = Mth.lerp(s, p.get("t0").xRot, 0.85F);
         }
      }).done();
   }

   private static void shark() {
      Cosmetics.Builder b = TailsAndPets.pet("pet_shark", "Little Shark", "Mini-Hai")
         .box(-1.75F, -1.5F, -1.6F, 3.5F, 3.0F, 4.2F, SHARK)
         .box(-1.4F, 1.3F, -1.4F, 2.8F, 0.5F, 3.6F, SHARK_WHITE)
         .box(-1.25F, -1.15F, 2.4F, 2.5F, 2.4F, 1.3F, SHARK)
         .box(-0.3F, -2.3F, -0.8F, 0.6F, 1.0F, 2.2F, SHARK)
         .box(-0.25F, -3.1F, -0.1F, 0.5F, 0.9F, 1.6F, SHARK)
         .box(-0.2F, -3.7F, 0.6F, 0.4F, 0.7F, 1.0F, SHARK);

      for (int side = -1; side <= 1; side += 2) {
         for (int i = 0; i < 3; i++) {
            b.box(WalkingPets.mx(1.72F, 0.1F, side), -0.7F, -1.2F + i * 0.6F, 0.1F, 1.1F, 0.25F, SHARK_GILL);
         }
      }

      b.child("head", "pet", 0.0F, 0.0F, -1.5F, 0.0F, 0.0F, 0.0F)
         .box(-1.95F, -2.0F, -3.2F, 3.9F, 2.9F, 3.4F, SHARK)
         .box(-1.5F, -0.8F, -4.3F, 3.0F, 1.2F, 1.3F, SHARK)
         .box(-1.4F, 0.35F, -4.2F, 2.8F, 0.3F, 1.2F, SHARK_WHITE)
         .box(0.4F, -0.5F, -4.37F, 0.35F, 0.25F, 0.1F, SHARK_GILL)
         .box(-0.75F, -0.5F, -4.37F, 0.35F, 0.25F, 0.1F, SHARK_GILL)
         .box(1.35F, -0.65F, -3.28F, 0.5F, 0.4F, 0.12F, WalkingPets.BLUSH)
         .box(-1.85F, -0.65F, -3.28F, 0.5F, 0.4F, 0.12F, WalkingPets.BLUSH)
         .box(-1.2F, 0.6F, -3.6F, 2.4F, 0.35F, 3.2F, GUM);

      for (int i = 0; i < 4; i++) {
         b.box(-1.15F + i * 0.62F, 0.62F, -4.1F, 0.42F, 0.5F, 0.3F, WalkingPets.TOOTH);
      }

      b.child("sjaw", "head", 0.0F, 0.95F, -0.2F, 0.0F, 0.0F, 0.0F)
         .box(-1.5F, 0.0F, -3.4F, 3.0F, 0.7F, 3.5F, SHARK_WHITE)
         .box(-1.2F, -0.04F, -3.2F, 2.4F, 0.1F, 2.9F, GUM);

      for (int i = 0; i < 3; i++) {
         b.box(-0.9F + i * 0.7F, -0.35F, -3.35F, 0.4F, 0.4F, 0.3F, WalkingPets.TOOTH);
      }

      b.child("eyes", "head", 0.0F, -1.25F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(b, 0.5F, -0.55F, -3.2F, 1.1F, 1.1F, null);

      for (int side = -1; side <= 1; side += 2) {
         b.child(side > 0 ? "finL" : "finR", "pet", side * 1.6F, 0.7F, -0.4F, 0.0F, 0.0F, 0.0F)
            .box(WalkingPets.mx(0.0F, 1.5F, side), -0.2F, -0.8F, 1.5F, 0.4F, 1.8F, SHARK)
            .box(WalkingPets.mx(1.4F, 1.1F, side), -0.17F, -0.2F, 1.1F, 0.34F, 1.4F, SHARK);
      }

      b.child("tail0", "pet", 0.0F, 0.0F, 3.5F, 0.0F, 0.0F, 0.0F)
         .box(-0.85F, -0.75F, -0.1F, 1.7F, 1.6F, 1.8F, SHARK)
         .child("tail1", "tail0", 0.0F, 0.0F, 1.6F, 0.0F, 0.0F, 0.0F)
         .box(-0.5F, -0.45F, -0.1F, 1.0F, 1.0F, 1.3F, SHARK)
         .box(-0.25F, -1.6F, 0.8F, 0.5F, 1.8F, 1.2F, SHARK)
         .box(-0.2F, -2.6F, 1.5F, 0.4F, 1.2F, 1.0F, SHARK)
         .box(-0.25F, 0.2F, 0.8F, 0.5F, 1.1F, 1.1F, SHARK)
         .box(-0.2F, 1.1F, 1.4F, 0.4F, 0.7F, 0.8F, SHARK);

      for (int i = 0; i < 3; i++) {
         float w = 0.9F - i * 0.2F;
         b.child("bub" + i, "pet", i - 1.0F, -2.4F, -4.6F, 0.0F, 0.0F, 0.0F).box(-w / 2.0F, -w / 2.0F, -w / 2.0F, w, w, w, BUBBLE);
      }

      TailsAndPets.snore(b, -3.6F).anim(TailsAndPets.hover(1.2F, 0.06F, 0.35F, 1.9F, 0.6F, (p, age, walk) -> {
         float calm = TailsAndPets.calm();
         float sw = age * 0.22F;
         float far = (0.25F + 0.75F * calm) * (1.0F + 0.5F * walk);
         ModelPart var10000 = p.get("pet");
         var10000.yRot = var10000.yRot + 0.1F * Mth.sin(sw) * far;
         p.get("head").yRot = -0.1F * Mth.sin(sw) * far;
         p.get("tail0").yRot = 0.34F * Mth.sin(sw - 0.9F) * far;
         p.get("tail1").yRot = 0.45F * Mth.sin(sw - 1.7F) * far;

         for (int side = -1; side <= 1; side += 2) {
            ModelPart fin = p.get(side > 0 ? "finL" : "finR");
            fin.zRot = side * (0.35F + 0.16F * Mth.sin(age * 0.12F) * far);
            fin.yRot = -side * 0.2F;
         }

         float q = age % 150.0F;
         float bite = q < 24.0F ? Math.abs(Mth.sin(q / 24.0F * (float) (Math.PI * 2))) * calm : 0.0F;
         p.get("sjaw").xRot = 0.06F + 0.5F * bite;

         for (int ix = 0; ix < 3; ix++) {
            ModelPart bub = p.get("bub" + ix);
            bub.resetPose();
            float t = (age * 0.012F + ix / 3.0F) % 1.0F;
            bub.visible = calm > 0.5F && t < 0.85F;
            bub.y -= t * 5.0F;
            bub.x = bub.x + 0.5F * Mth.sin(age * 0.1F + ix * 2.0F);
            bub.xScale = bub.yScale = bub.zScale = 0.45F + 0.6F * t;
         }
      })).done();
   }
}
