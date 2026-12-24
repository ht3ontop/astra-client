package com.astra.studio.cosmetic;

import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;

final class TailsAndPets {
   static final Cosmetics.Mat FOX_FUR = Cosmetics.dye(Cosmetics.m(-1542870, -3580132, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat FOX_INNER = Cosmetics.m(-594202, -1911094, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat FOX_TIP = Cosmetics.m(-14016476, -12963788, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat WOLF_FUR = Cosmetics.dye(Cosmetics.m(-7433316, -9143934, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat WOLF_INNER = Cosmetics.m(-11644326, -10591638, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat PANDA = Cosmetics.m(-14803422, -13882318, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat CAT_FUR = Cosmetics.dye(Cosmetics.m(-13948109, -12763833, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat WOLF_TAIL = Cosmetics.dye(Cosmetics.m(-7433316, -9538692, Cosmetics.Pattern.FEATHER));
   static final Cosmetics.Mat WOLF_TIP = Cosmetics.m(-1184275, -2697514, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SCALES = Cosmetics.dye(Cosmetics.m(-9822288, -11791232, Cosmetics.Pattern.STITCH));
   static final Cosmetics.Mat SPIKE = Cosmetics.m(-14021050, -12838814, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat DEVIL_SKIN = Cosmetics.dye(Cosmetics.m(-4186070, -7728616, Cosmetics.Pattern.GRADIENT));
   static final Cosmetics.Mat COTTON = Cosmetics.m(-460552, -1776412, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat GHOST = Cosmetics.dye(Cosmetics.glow(-854785, -2695950, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat DARK_EYE = Cosmetics.m(-15461352, -14277076, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat DRAKE = Cosmetics.dye(Cosmetics.m(-8699952, -10868066, Cosmetics.Pattern.STITCH));
   static final Cosmetics.Mat DRAKE_BELLY = Cosmetics.m(-992864, -2309756, Cosmetics.Pattern.STRIPES);
   static final Cosmetics.Mat DRAKE_WING = Cosmetics.dye(Cosmetics.m(-4617488, -7447338, Cosmetics.Pattern.VEINS));
   static final Cosmetics.Mat HORN = Cosmetics.m(-1186872, -3556200, Cosmetics.Pattern.GRADIENT);
   static final Cosmetics.Mat WISP_CORE = Cosmetics.dye(Cosmetics.glow(-9441025, -1, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat WISP_RING = Cosmetics.dye(Cosmetics.glow(-12928769, -4656897, Cosmetics.Pattern.STRIPES));
   static final Cosmetics.Mat BEE_BODY = Cosmetics.m(-868050, -14017006, Cosmetics.Pattern.BANDS);
   static final Cosmetics.Mat BEE_WING = Cosmetics.m(-721921, -3152139, Cosmetics.Pattern.STITCH);
   static final Cosmetics.Mat ROBOT = Cosmetics.dye(Cosmetics.m(-4668724, -7695202, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat ROBOT_DARK = Cosmetics.m(-13024692, -14011846, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat VISOR = Cosmetics.glow(-13242113, -3604481, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat LAMP = Cosmetics.glow(-50358, -16186, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat JET = Cosmetics.glow(-19712, -43230, Cosmetics.Pattern.GRADIENT);
   static final Cosmetics.Mat CRYSTAL = Cosmetics.dye(Cosmetics.glow(-6591489, -1648385, Cosmetics.Pattern.SHINE));
   static final Cosmetics.Mat OWL = Cosmetics.dye(Cosmetics.m(-7710156, -9550812, Cosmetics.Pattern.FEATHER));
   static final Cosmetics.Mat OWL_FACE = Cosmetics.m(-1453394, -2704752, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat OWL_EYE = Cosmetics.m(-11718, -3936, Cosmetics.Pattern.SHINE);
   static final Cosmetics.Mat BEAK = Cosmetics.m(-1013218, -3642864, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SLIME = Cosmetics.dye(Cosmetics.m(-9645734, -11555264, Cosmetics.Pattern.NOISE));
   static final Cosmetics.Mat SLIME_SHINE = Cosmetics.m(-2949180, -2949180, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat GHOST_IRIS = Cosmetics.m(-11180360, -11180360, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat GHOST_BLUSH = Cosmetics.m(-607796, -607796, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat BEE_FLUFF = Cosmetics.m(-8590, -866744, Cosmetics.Pattern.NOISE);
   static final Cosmetics.Mat SLIME_DARK = Cosmetics.m(-13731290, -12808654, Cosmetics.Pattern.NOISE);
   private static final float TAIL_Y = 10.5F;
   private static final float TAIL_Z = 2.1F;
   private static final float PET_X = -11.5F;
   private static final float PET_Y = -4.5F;
   private static final float PET_Z = 2.5F;
   private static final float PET_SCALE = 1.3F;
   static final Cosmetics.Mat SNORE = Cosmetics.glow(-722945, -2300161, Cosmetics.Pattern.NOISE);
   private static float calm = 1.0F;
   private static final float SHOULDER_X = -6.0F;
   private static final float SHOULDER_Z = 0.3F;
   private static final float SHOULDER_SCALE = 0.85F;
   private static final float GROUND_X = -3.5F;
   private static final float GROUND_Y = 24.0F;
   private static final float GROUND_Z = -9.0F;
   private static final float GROUND_SCALE = 1.1F;

   static void register() {
      ears();
      tails();
      WalkingPets.register();
      MonkeyPet.register();
      ClimbingPets.register();
      pets();
   }

   private static void ears() {
      PixelWear.foxEars(Cosmetics.hat("fox_ears", "Fox Ears", "Fuchsohren")).anim(twitch(0.25F, 0.12F)).done();
      PixelWear.wolfEars(Cosmetics.hat("wolf_ears", "Wolf Ears", "Wolfsohren")).anim(twitch(0.15F, 0.1F)).done();
      PixelWear.pandaEars(Cosmetics.hat("panda_ears", "Panda Ears", "Pandaohren")).anim(twitch(0.2F, 0.06F)).done();
   }

   private static Cosmetics.Animator twitch(float base, float amount) {
      return (p, age, walk) -> {
         ModelPart l = p.get("left");
         ModelPart r = p.get("right");
         if (l != null) {
            l.zRot = base + twitchAt(age, 0) * amount + walk * 0.05F;
         }

         if (r != null) {
            r.zRot = -base - twitchAt(age, 37) * amount - walk * 0.05F;
         }

         if (l != null) {
            l.xRot = -walk * 0.15F;
         }

         if (r != null) {
            r.xRot = -walk * 0.15F;
         }
      };
   }

   private static float twitchAt(float age, int offset) {
      float t = (age + offset) % 90.0F;
      return t < 5.0F ? (float)Math.sin(t / 5.0F * Math.PI) : 0.0F;
   }

   static void foxTail() {
      float[] r = new float[]{0.75F, 1.2F, 1.55F, 1.5F, 1.05F};
      chainTail("fox_tail", "Fox Tail", "Fuchsschwanz", 5, 1.8F, i -> r[i], i -> Cosmetics.FOX, null)
         .anim(chain(5, 1.8F, -0.75F, new float[]{0.08F, 0.12F, 0.16F, 0.16F}, 0.16F, 0.1F, 0.5F))
         .done();
   }

   private static void tails() {
      chainTail("cat_tail", "Cat Tail", "Katzenschwanz", 8, 1.35F, i -> i == 7 ? 0.5F : 0.62F, i -> CAT_FUR, null)
         .anim(chain(8, 1.35F, 0.1F, new float[]{0.12F, 0.16F, 0.2F, 0.22F, 0.22F, 0.2F, 0.18F}, 0.16F, 0.11F, 0.25F))
         .done();
      float[] wolfR = new float[]{0.8F, 1.15F, 1.4F, 1.3F, 0.9F};
      chainTail("wolf_tail", "Wolf Tail", "Wolfsschwanz", 5, 1.7F, i -> wolfR[i], i -> WOLF_TAIL, null)
         .anim(chain(5, 1.7F, -0.8F, new float[]{0.1F, 0.1F, 0.12F, 0.12F}, 0.12F, 0.09F, 0.55F))
         .done();
      chainTail("dragon_tail", "Dragon Tail", "Drachenschwanz", 8, 1.7F, i -> 1.05F - i * 0.09F, i -> SCALES, SPIKE)
         .anim(chain(8, 1.7F, -1.05F, new float[]{0.16F, 0.18F, 0.18F, 0.16F, 0.12F, 0.08F, 0.05F}, 0.09F, 0.06F, 0.25F))
         .done();
      Cosmetics.Builder devil = chainTail("devil_tail", "Devil Tail", "Teufelsschwanz", 7, 1.45F, i -> 0.3F, i -> DEVIL_SKIN, null);
      devil.child("tip", "t6", 0.0F, 0.0F, 1.45F, 0.0F, 0.0F, 0.0F)
         .box(-1.2F, -0.2F, 0.1F, 2.4F, 0.4F, 0.8F, DEVIL_SKIN)
         .box(-0.8F, -0.2F, 0.9F, 1.6F, 0.4F, 0.7F, DEVIL_SKIN)
         .box(-0.35F, -0.2F, 1.6F, 0.7F, 0.4F, 0.6F, DEVIL_SKIN);
      devil.anim(chain(7, 1.45F, -0.55F, new float[]{0.35F, 0.3F, -0.1F, -0.35F, -0.25F, 0.2F}, 0.2F, 0.13F, 0.3F)).done();
      Cosmetics.tail("bunny_tail", "Bunny Tail", "Hasenschwänzchen")
         .group("t0", 0.0F, 10.5F, 2.1F, 0.0F, 0.0F, 0.0F)
         .box(-1.4F, -1.4F, -0.2F, 2.8F, 2.8F, 2.2F, COTTON)
         .box(-1.0F, -1.8F, 0.1F, 2.0F, 3.6F, 1.6F, COTTON)
         .box(-1.8F, -1.0F, 0.1F, 3.6F, 2.0F, 1.6F, COTTON)
         .box(-1.0F, -1.0F, 1.8F, 2.0F, 2.0F, 0.6F, COTTON)
         .anim((p, age, walk) -> {
            ModelPart t = p.get("t0");
            t.yRot = (float)Math.sin(age * 0.5F) * (0.06F + walk * 0.25F);
            t.y = 10.5F + (float)Math.abs(Math.sin(age * 0.25F)) * walk * 0.6F;
         })
         .done();
   }

   private static Cosmetics.Builder chainTail(
      String id, String en, String de, int n, float len, TailsAndPets.Radius r, TailsAndPets.MatOf mat, Cosmetics.Mat spikes
   ) {
      Cosmetics.Builder b = Cosmetics.tail(id, en, de);

      for (int i = 0; i < n; i++) {
         float rad = r.of(i);
         b.group("t" + i, 0.0F, 10.5F, 2.1F, 0.0F, 0.0F, 0.0F).box(-rad, -rad, -0.2F, 2.0F * rad, 2.0F * rad, len + 0.4F, mat.of(i));
         if (spikes != null) {
            if (i < n - 1) {
               b.box(-0.25F, -rad - 0.55F, len * 0.1F, 0.5F, 0.6F, 1.1F, spikes).box(-0.2F, -rad - 1.0F, len * 0.4F, 0.4F, 0.5F, 0.6F, spikes);
            }

            b.box(-rad * 0.6F, rad - 0.1F, 0.0F, rad * 1.2F, 0.25F, len * 0.9F, DRAKE_BELLY);
         }
      }

      return b;
   }

   private static Cosmetics.Animator chain(int n, float len, float basePitch, float[] curls, float sway, float swaySpeed, float walkLift) {
      return (p, age, walk) -> {
         float x = 0.0F;
         float y = 10.5F;
         float z = 2.1F;
         float pitch = basePitch + walk * walkLift;
         float yaw = 0.0F;
         float turn = Cosmetics.live ? Math.max(-6.0F, Math.min(6.0F, CosmeticMotion.turn())) * 0.02F : 0.0F;

         for (int i = 0; i < n; i++) {
            ModelPart part = p.get("t" + i);
            if (part != null) {
               if (i > 0) {
                  pitch += curls[Math.min(i - 1, curls.length - 1)];
               }

               yaw += (float)Math.sin(age * swaySpeed - i * 0.6F) * sway * (0.4F + (float)i / n) * (1.0F + walk * 1.5F) / n * 2.0F + turn / n;
               part.x = x;
               part.y = y;
               part.z = z;
               part.xRot = pitch;
               part.yRot = yaw;
               part.zRot = 0.0F;
               float cp = (float)Math.cos(pitch);
               x += len * cp * (float)Math.sin(yaw);
               y -= len * (float)Math.sin(pitch);
               z += len * cp * (float)Math.cos(yaw);
            }
         }
      };
   }

   private static void pets() {
      Cosmetics.Builder ghost = pet("pet_ghost", "Little Ghost", "Mini-Geist")
         .box(-2.2F, -2.6F, -2.2F, 4.4F, 4.6F, 4.4F, GHOST)
         .box(-1.7F, -3.2F, -1.7F, 3.4F, 0.6F, 3.4F, GHOST)
         .box(-2.2F, 2.0F, -2.2F, 1.2F, 1.1F, 4.4F, GHOST)
         .box(-0.6F, 2.0F, -2.2F, 1.2F, 0.7F, 4.4F, GHOST)
         .box(1.0F, 2.0F, -2.2F, 1.2F, 1.1F, 4.4F, GHOST)
         .box(-0.35F, 0.25F, -2.35F, 0.7F, 0.75F, 0.2F, DARK_EYE)
         .box(-0.2F, 0.7F, -2.4F, 0.4F, 0.26F, 0.1F, Cosmetics.PINK)
         .box(1.35F, 0.15F, -2.3F, 0.65F, 0.45F, 0.15F, GHOST_BLUSH)
         .box(-2.0F, 0.15F, -2.3F, 0.65F, 0.45F, 0.15F, GHOST_BLUSH)
         .box(2.1F, -0.2F, -1.2F, 0.9F, 0.9F, 1.2F, GHOST)
         .box(-3.0F, -0.2F, -1.2F, 0.9F, 0.9F, 1.2F, GHOST)
         .box(-0.4F, -3.8F, -0.2F, 0.8F, 0.7F, 1.0F, GHOST)
         .child("eyes", "pet", 0.0F, -0.7F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(ghost, 0.5F, -0.75F, -2.25F, 1.1F, 1.5F, GHOST_IRIS);
      snore(ghost, -3.2F).anim(hover(1.4F, 0.07F, 0.25F, 3.1F, 0.8F, null)).done();
      Cosmetics.Builder dragon = pet("pet_dragon", "Baby Dragon", "Mini-Drache")
         .box(-1.5F, -1.0F, -2.0F, 3.0F, 2.6F, 4.4F, DRAKE)
         .box(-1.1F, 0.9F, -1.6F, 2.2F, 0.8F, 3.6F, DRAKE_BELLY)
         .box(-1.5F, -3.0F, -4.6F, 3.0F, 2.6F, 2.8F, DRAKE)
         .box(-1.0F, -2.0F, -5.6F, 2.0F, 1.4F, 1.1F, DRAKE)
         .box(-0.7F, -2.06F, -5.66F, 0.3F, 0.3F, 0.2F, DARK_EYE)
         .box(0.4F, -2.06F, -5.66F, 0.3F, 0.3F, 0.2F, DARK_EYE)
         .box(-0.9F, -0.95F, -5.66F, 1.8F, 0.14F, 0.1F, WalkingPets.MOUTH)
         .box(-0.7F, -0.9F, -5.64F, 0.22F, 0.32F, 0.1F, WalkingPets.TOOTH)
         .box(0.48F, -0.9F, -5.64F, 0.22F, 0.32F, 0.1F, WalkingPets.TOOTH)
         .box(-0.22F, -3.5F, -3.9F, 0.44F, 0.7F, 0.7F, HORN)
         .box(-0.22F, -3.4F, -2.7F, 0.44F, 0.6F, 0.6F, HORN)
         .box(-0.22F, -1.6F, -1.2F, 0.44F, 0.8F, 0.7F, HORN)
         .box(-0.22F, -1.6F, 0.1F, 0.44F, 0.8F, 0.7F, HORN)
         .box(-0.22F, -1.5F, 1.4F, 0.44F, 0.7F, 0.6F, HORN)
         .box(-1.4F, 1.4F, -1.7F, 0.9F, 1.0F, 1.0F, DRAKE)
         .box(0.5F, 1.4F, -1.7F, 0.9F, 1.0F, 1.0F, DRAKE)
         .box(-1.4F, 1.4F, 1.0F, 0.9F, 1.0F, 1.0F, DRAKE)
         .box(0.5F, 1.4F, 1.0F, 0.9F, 1.0F, 1.0F, DRAKE)
         .box(-0.8F, 0.3F, 5.8F, 1.6F, 0.4F, 0.9F, HORN)
         .box(-0.35F, 0.3F, 6.6F, 0.7F, 0.4F, 0.5F, HORN)
         .box(-1.2F, -4.0F, -3.4F, 0.5F, 1.1F, 0.5F, HORN)
         .box(0.7F, -4.0F, -3.4F, 0.5F, 1.1F, 0.5F, HORN)
         .box(-0.5F, 0.0F, 2.3F, 1.0F, 1.0F, 2.6F, DRAKE)
         .box(-0.3F, 0.2F, 4.8F, 0.6F, 0.6F, 1.4F, DRAKE)
         .child("eyes", "pet", 0.0F, -2.25F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(dragon, 0.4F, -0.55F, -4.65F, 1.0F, 1.05F, OWL_EYE);

      for (int side = -1; side <= 1; side += 2) {
         dragon.child(side > 0 ? "wingL" : "wingR", "pet", side * 1.4F, -0.9F, -0.6F, 0.0F, 0.0F, 0.0F)
            .box(WalkingPets.mx(0.0F, 4.4F, side), -0.25F, -1.75F, 4.4F, 0.5F, 0.5F, DRAKE)
            .box(WalkingPets.mx(0.0F, 1.5F, side), -0.12F, -1.4F, 1.5F, 0.24F, 3.0F, DRAKE_WING)
            .box(WalkingPets.mx(1.5F, 1.4F, side), -0.12F, -1.4F, 1.4F, 0.24F, 3.6F, DRAKE_WING)
            .box(WalkingPets.mx(2.9F, 1.4F, side), -0.12F, -1.4F, 1.4F, 0.24F, 2.4F, DRAKE_WING)
            .box(WalkingPets.mx(1.4F, 0.22F, side), -0.2F, -1.4F, 0.22F, 0.4F, 3.8F, DRAKE)
            .box(WalkingPets.mx(2.8F, 0.22F, side), -0.2F, -1.4F, 0.22F, 0.4F, 3.0F, DRAKE)
            .box(WalkingPets.mx(4.2F, 0.4F, side), -0.2F, -2.2F, 0.4F, 0.4F, 0.8F, HORN);
      }

      snore(dragon, -4.0F).anim(ClimbingPets.flyer(2)).done();
      Cosmetics.Builder wisp = pet("pet_wisp", "Wisp", "Leuchtkugel")
         .box(-1.3F, -1.3F, -1.3F, 2.6F, 2.6F, 2.6F, WISP_CORE)
         .box(-0.8F, -1.8F, -0.8F, 1.6F, 3.6F, 1.6F, WISP_CORE)
         .box(-1.8F, -0.8F, -0.8F, 3.6F, 1.6F, 1.6F, WISP_CORE)
         .box(-0.85F, -0.55F, -1.95F, 0.4F, 0.8F, 0.2F, DARK_EYE)
         .box(0.45F, -0.55F, -1.95F, 0.4F, 0.8F, 0.2F, DARK_EYE)
         .box(-0.8F, -0.48F, -2.0F, 0.2F, 0.28F, 0.1F, WalkingPets.EYE_GLINT)
         .box(0.5F, -0.48F, -2.0F, 0.2F, 0.28F, 0.1F, WalkingPets.EYE_GLINT)
         .box(-0.2F, 0.3F, -1.9F, 0.4F, 0.14F, 0.12F, DARK_EYE)
         .box(-0.8F, -0.8F, -1.85F, 1.6F, 1.6F, 3.7F, WISP_CORE)
         .child("ring", "pet", 0.0F, 0.0F, 0.0F, 0.35F, 0.0F, 0.2F)
         .box(-3.2F, -0.2F, -3.2F, 6.4F, 0.4F, 0.5F, WISP_RING)
         .box(-3.2F, -0.2F, 2.7F, 6.4F, 0.4F, 0.5F, WISP_RING)
         .box(-3.2F, -0.2F, -2.7F, 0.5F, 0.4F, 5.4F, WISP_RING)
         .box(2.7F, -0.2F, -2.7F, 0.5F, 0.4F, 5.4F, WISP_RING);
      snore(wisp, -2.4F).anim(hover(1.6F, 0.06F, 0.35F, 1.8F, 1.6F, (p, age, walk) -> p.get("ring").yRot = age * (0.03F + 0.09F * calm))).done();
      Cosmetics.Builder bee = pet("pet_bee", "Little Bee", "Mini-Biene")
         .box(-1.6F, -1.6F, -2.2F, 3.2F, 3.2F, 4.4F, BEE_BODY)
         .box(-1.25F, -1.25F, 2.1F, 2.5F, 2.5F, 0.7F, BEE_BODY)
         .box(-0.2F, -0.1F, 2.7F, 0.4F, 0.4F, 0.8F, DARK_EYE)
         .box(-1.8F, -1.8F, -0.9F, 3.6F, 3.6F, 0.9F, BEE_FLUFF)
         .box(-0.95F, -2.6F, -2.0F, 0.3F, 1.1F, 0.3F, DARK_EYE)
         .box(0.65F, -2.6F, -2.0F, 0.3F, 1.1F, 0.3F, DARK_EYE)
         .box(-1.05F, -2.95F, -2.35F, 0.5F, 0.45F, 0.6F, DARK_EYE)
         .box(0.55F, -2.95F, -2.35F, 0.5F, 0.45F, 0.6F, DARK_EYE)
         .box(-1.1F, 1.5F, -1.2F, 0.3F, 0.7F, 0.3F, DARK_EYE)
         .box(0.8F, 1.5F, -1.2F, 0.3F, 0.7F, 0.3F, DARK_EYE)
         .box(-1.1F, 1.5F, 0.4F, 0.3F, 0.7F, 0.3F, DARK_EYE)
         .box(0.8F, 1.5F, 0.4F, 0.3F, 0.7F, 0.3F, DARK_EYE)
         .box(-0.3F, 0.55F, -2.28F, 0.6F, 0.15F, 0.1F, WalkingPets.MOUTH)
         .box(1.05F, 0.45F, -2.28F, 0.5F, 0.4F, 0.1F, WalkingPets.BLUSH)
         .box(-1.55F, 0.45F, -2.28F, 0.5F, 0.4F, 0.1F, WalkingPets.BLUSH)
         .child("eyes", "pet", 0.0F, -0.1F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(bee, 0.35F, -0.7F, -2.2F, 0.95F, 1.15F, WalkingPets.BROWN_EYE);
      bee.child("wingL", "pet", 0.6F, -1.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(0.0F, -0.1F, -1.4F, 2.6F, 0.2F, 2.0F, BEE_WING)
         .box(0.2F, -0.08F, 0.6F, 1.7F, 0.16F, 1.1F, BEE_WING)
         .box(2.5F, -0.08F, -1.1F, 0.5F, 0.16F, 1.4F, BEE_WING)
         .child("wingR", "pet", -0.6F, -1.6F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-2.6F, -0.1F, -1.4F, 2.6F, 0.2F, 2.0F, BEE_WING)
         .box(-1.9F, -0.08F, 0.6F, 1.7F, 0.16F, 1.1F, BEE_WING)
         .box(-3.0F, -0.08F, -1.1F, 0.5F, 0.16F, 1.4F, BEE_WING);
      snore(bee, -2.6F).anim(hover(0.9F, 0.13F, 0.3F, 1.6F, 0.0F, (p, age, walk) -> {
         float f = (float)Math.sin(age * 2.4F) * 0.45F * calm;
         p.get("wingL").zRot = -0.35F - f + 0.3F * (1.0F - calm);
         p.get("wingR").zRot = 0.35F + f - 0.3F * (1.0F - calm);
      })).done();
      Cosmetics.Builder robot = pet("pet_robot", "Mini Robot", "Mini-Roboter")
         .box(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, ROBOT)
         .box(-2.2F, -0.6F, -1.0F, 0.2F, 1.6F, 2.0F, ROBOT_DARK)
         .box(2.0F, -0.6F, -1.0F, 0.2F, 1.6F, 2.0F, ROBOT_DARK)
         .box(-0.2F, -3.4F, -0.2F, 0.4F, 1.4F, 0.4F, ROBOT_DARK)
         .box(-0.45F, -4.0F, -0.45F, 0.9F, 0.9F, 0.9F, LAMP)
         .box(-1.0F, 2.0F, -1.0F, 2.0F, 0.5F, 2.0F, ROBOT_DARK)
         .box(-1.75F, -1.4F, -2.12F, 3.5F, 1.8F, 0.2F, ROBOT_DARK)
         .box(-0.5F, -0.1F, -2.2F, 1.0F, 0.16F, 0.1F, VISOR)
         .box(-0.8F, 0.85F, -2.08F, 1.6F, 0.2F, 0.12F, ROBOT_DARK)
         .box(-0.8F, 1.25F, -2.08F, 1.6F, 0.2F, 0.12F, ROBOT_DARK)
         .box(-1.7F, 1.35F, -2.08F, 0.35F, 0.35F, 0.12F, ROBOT_DARK)
         .box(1.35F, 1.35F, -2.08F, 0.35F, 0.35F, 0.12F, ROBOT_DARK)
         .box(-1.6F, -2.2F, -1.6F, 3.2F, 0.3F, 3.2F, ROBOT_DARK)
         .box(2.1F, 0.9F, -1.6F, 0.5F, 0.5F, 1.8F, ROBOT)
         .box(-2.6F, 0.9F, -1.6F, 0.5F, 0.5F, 1.8F, ROBOT)
         .box(2.0F, 0.8F, -2.1F, 0.7F, 0.7F, 0.5F, ROBOT_DARK)
         .box(-2.7F, 0.8F, -2.1F, 0.7F, 0.7F, 0.5F, ROBOT_DARK)
         .child("eyes", "pet", 0.0F, -0.75F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.25F, -0.4F, -2.2F, 0.8F, 0.8F, 0.12F, VISOR)
         .box(0.45F, -0.4F, -2.2F, 0.8F, 0.8F, 0.12F, VISOR)
         .child("jet", "pet", 0.0F, 2.5F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.6F, 0.0F, -0.6F, 1.2F, 1.6F, 1.2F, JET);
      snore(robot, -4.0F)
         .anim(
            hover(0.8F, 0.08F, 0.5F, 2.5F, 0.0F, (p, age, walk) -> p.get("jet").yScale = calm * (0.55F + 0.45F * (float)Math.abs(Math.sin(age * 0.9F))))
         )
         .done();
      Cosmetics.Builder crystal = pet("pet_crystal", "Floating Crystal", "Schwebender Kristall")
         .child("gem", "pet", 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.7F, -3.4F, -0.7F, 1.4F, 1.0F, 1.4F, CRYSTAL)
         .box(-1.4F, -2.4F, -1.4F, 2.8F, 1.2F, 2.8F, CRYSTAL)
         .box(-2.0F, -1.2F, -2.0F, 4.0F, 1.6F, 4.0F, CRYSTAL)
         .box(-1.4F, 0.4F, -1.4F, 2.8F, 1.3F, 2.8F, CRYSTAL)
         .box(-0.8F, 1.7F, -0.8F, 1.6F, 1.1F, 1.6F, CRYSTAL)
         .box(-0.3F, 2.8F, -0.3F, 0.6F, 0.7F, 0.6F, CRYSTAL)
         .box(1.5F, -2.3F, 0.2F, 1.0F, 2.2F, 1.0F, CRYSTAL)
         .box(-2.4F, -1.9F, -1.0F, 1.0F, 2.2F, 1.0F, CRYSTAL)
         .box(0.2F, -2.1F, -2.4F, 0.9F, 1.9F, 0.9F, CRYSTAL)
         .box(2.6F, 0.9F, -1.2F, 0.6F, 1.0F, 0.6F, CRYSTAL)
         .box(-3.1F, 1.3F, 0.6F, 0.5F, 0.9F, 0.5F, CRYSTAL)
         .box(-1.2F, -3.4F, 2.0F, 0.5F, 0.8F, 0.5F, CRYSTAL);
      snore(crystal, -3.6F).anim(hover(1.3F, 0.06F, 0.0F, 3.5F, 1.2F, (p, age, walk) -> p.get("gem").yRot = age * (0.012F + 0.038F * calm))).done();
      Cosmetics.Builder owl = pet("pet_owl", "Little Owl", "Kleine Eule")
         .box(-2.0F, -2.2F, -1.6F, 4.0F, 4.8F, 3.2F, OWL)
         .box(-1.8F, -1.9F, -1.8F, 1.7F, 2.0F, 0.3F, OWL_FACE)
         .box(0.1F, -1.9F, -1.8F, 1.7F, 2.0F, 0.3F, OWL_FACE)
         .box(-0.5F, -1.3F, -1.75F, 1.0F, 1.7F, 0.25F, OWL_FACE)
         .box(-0.35F, -0.5F, -2.15F, 0.7F, 0.5F, 0.5F, BEAK)
         .box(-0.2F, -0.05F, -2.05F, 0.4F, 0.4F, 0.35F, BEAK)
         .box(-1.4F, 0.5F, -1.75F, 2.8F, 2.0F, 0.3F, OWL_FACE)
         .box(0.2F, -2.3F, -1.95F, 1.7F, 0.5F, 0.5F, OWL)
         .box(-1.9F, -2.3F, -1.95F, 1.7F, 0.5F, 0.5F, OWL)
         .box(0.4F, 2.5F, -1.7F, 1.0F, 0.4F, 1.2F, BEAK)
         .box(-1.4F, 2.5F, -1.7F, 1.0F, 0.4F, 1.2F, BEAK)
         .box(-1.0F, 1.8F, 1.4F, 2.0F, 0.5F, 1.6F, OWL)
         .box(-1.75F, -3.6F, -0.4F, 0.5F, 0.7F, 0.6F, OWL)
         .box(1.25F, -3.6F, -0.4F, 0.5F, 0.7F, 0.6F, OWL)
         .box(-2.0F, -3.0F, -0.6F, 0.9F, 0.9F, 1.0F, OWL)
         .box(1.1F, -3.0F, -0.6F, 0.9F, 0.9F, 1.0F, OWL)
         .child("eyes", "pet", 0.0F, -1.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-1.5F, -0.6F, -1.9F, 1.2F, 1.2F, 0.2F, OWL_EYE)
         .box(0.3F, -0.6F, -1.9F, 1.2F, 1.2F, 0.2F, OWL_EYE)
         .box(-1.25F, -0.35F, -2.0F, 0.75F, 0.75F, 0.2F, DARK_EYE)
         .box(0.5F, -0.35F, -2.0F, 0.75F, 0.75F, 0.2F, DARK_EYE)
         .box(-1.17F, -0.28F, -2.05F, 0.3F, 0.3F, 0.1F, WalkingPets.EYE_GLINT)
         .box(0.58F, -0.28F, -2.05F, 0.3F, 0.3F, 0.1F, WalkingPets.EYE_GLINT)
         .child("wingL", "pet", 2.0F, -1.2F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(0.0F, 0.0F, -1.2F, 0.5F, 2.4F, 2.6F, OWL)
         .box(0.0F, 2.3F, -0.6F, 0.42F, 1.2F, 2.2F, OWL)
         .child("wingR", "pet", -2.0F, -1.2F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-0.5F, 0.0F, -1.2F, 0.5F, 2.4F, 2.6F, OWL)
         .box(-0.42F, 2.3F, -0.6F, 0.42F, 1.2F, 2.2F, OWL);
      snore(owl, -3.0F).anim(ClimbingPets.flyer(false)).done();
      Cosmetics.Builder slime = pet("pet_slime", "Mini Slime", "Mini-Slime")
         .child("blob", "pet", 0.0F, 2.2F, 0.0F, 0.0F, 0.0F, 0.0F)
         .box(-2.2F, -4.4F, -2.2F, 4.4F, 4.4F, 4.4F, SLIME)
         .box(-0.5F, -1.8F, -2.32F, 1.0F, 0.55F, 0.2F, SLIME_DARK)
         .box(-0.7F, -1.95F, -2.32F, 0.25F, 0.3F, 0.2F, SLIME_DARK)
         .box(0.45F, -1.95F, -2.32F, 0.25F, 0.3F, 0.2F, SLIME_DARK)
         .box(-0.28F, -1.5F, -2.37F, 0.56F, 0.24F, 0.1F, Cosmetics.PINK)
         .box(-1.8F, -4.75F, -1.8F, 3.6F, 0.4F, 3.6F, SLIME)
         .box(-1.5F, -4.8F, -1.5F, 0.9F, 0.1F, 0.9F, SLIME_SHINE)
         .box(1.2F, -2.1F, -2.3F, 0.6F, 0.4F, 0.15F, SLIME_DARK)
         .box(-1.8F, -2.1F, -2.3F, 0.6F, 0.4F, 0.15F, SLIME_DARK)
         .box(-2.6F, -0.6F, -1.6F, 5.2F, 0.6F, 3.0F, SLIME)
         .box(-1.2F, -0.45F, -2.6F, 2.6F, 0.45F, 5.2F, SLIME)
         .child("eyes", "blob", 0.0F, -2.95F, 0.0F, 0.0F, 0.0F, 0.0F);
      WalkingPets.eyes(slime, 0.4F, -0.65F, -2.25F, 1.1F, 1.25F, SLIME_DARK);
      snore(slime, -2.4F).anim(hover(0.4F, 0.05F, 0.2F, 2.2F, 0.0F, (p, age, walk) -> {
         float t = age % 24.0F / 24.0F;
         float jump = (float)Math.max(0.0, Math.sin(t * Math.PI * 2.0)) * 2.2F * calm;
         ModelPart blob = p.get("blob");
         blob.y = 2.2F - jump;
         float squash = t > 0.5F ? 1.0F - (float)Math.sin((t - 0.5F) * Math.PI * 2.0) * 0.18F * calm : 1.0F + jump * 0.04F;
         blob.yScale = squash;
         blob.xScale = blob.zScale = 2.0F - squash;
      })).done();
   }

   static Cosmetics.Builder pet(String id, String en, String de) {
      return Cosmetics.pet(id, en, de).group("pet", -11.5F, -4.5F, 2.5F, 0.0F, 0.0F, 0.0F);
   }

   static Cosmetics.Builder snore(Cosmetics.Builder b, float top) {
      for (int i = 1; i <= 3; i++) {
         b.child("z" + i, "pet", 0.0F, top - 1.0F, 0.0F, 0.0F, 0.0F, 0.0F)
            .box(-1.0F, -1.0F, -0.15F, 2.0F, 0.4F, 0.3F, SNORE)
            .box(-1.0F, 0.6F, -0.15F, 2.0F, 0.4F, 0.3F, SNORE)
            .child("z" + i + "d", "z" + i, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.675F)
            .box(-1.28F, -0.2F, -0.15F, 2.56F, 0.4F, 0.3F, SNORE);
      }

      return b;
   }

   static float calm() {
      return calm;
   }

   static Cosmetics.Animator hover(float bob, float speed, float look, float bottom, float floatGap, Cosmetics.Animator extra) {
      return (p, age, walk) -> {
         ModelPart pet = p.get("pet");
         float turn = Cosmetics.live ? Math.max(-12.0F, Math.min(12.0F, CosmeticMotion.turn())) : 0.0F;
         float x = -11.5F + (float)Math.sin(age * speed * 0.45F) * 0.7F - Math.abs(turn) * 0.08F;
         float y = -4.5F + (float)Math.sin(age * speed) * bob;
         float z = 2.5F + (float)Math.cos(age * speed * 0.45F) * 0.7F + walk * 1.5F;
         float yRot = (float)Math.sin(age * 0.021F) * look - turn * 0.03F;
         float xRot = walk * 0.15F;
         float zRot = (float)Math.sin(age * speed * 0.8F) * 0.06F;
         float scale = 1.3F;
         float s = Cosmetics.live ? PetMood.sleep(age) : 0.0F;
         float sleepy = s > 0.8F ? (s - 0.8F) / 0.2F : 0.0F;
         if (s > 0.0F) {
            float e = s * s * (3.0F - 2.0F * s);
            boolean ground = PetMood.spot() == PetMood.Spot.GROUND;
            float sc = ground ? 1.1F : 0.85F;
            float gap = (ground ? floatGap : floatGap * 0.4F) + (floatGap > 0.0F ? (float)Math.sin(age * 0.05F) * 0.3F : 0.0F);
            float tx = ground ? -3.5F : -6.0F;
            float ty = (ground ? 24.0F : (PetMood.chestArmor ? -1.0F : 0.0F)) - (bottom + gap) * sc;
            float tz = ground ? -9.0F : 0.3F;
            float arc = (float)Math.sin(e * Math.PI);
            x = x + (tx - x) * e - arc * (ground ? 3.0F : 1.0F);
            y = y + (ty - y) * e - arc * (ground ? 0.0F : 2.5F);
            z += (tz - z) * e;
            yRot += ((ground ? 2.6F : 0.25F) - yRot) * e;
            xRot += (0.14F - xRot) * e;
            zRot += ((ground ? 0.0F : 0.16F) - zRot) * e;
            scale += (sc - scale) * e;
         }

         float hop = Cosmetics.live ? PetMood.hop(age) : -1.0F;
         if (hop >= 0.0F) {
            y -= (float)Math.sin(hop * Math.PI) * 4.5F;
            float spin = hop * hop * (3.0F - 2.0F * hop);
            yRot += spin * (float) Math.PI * 2.0F;
         }

         float wake = Cosmetics.live ? PetMood.waking(age) : -1.0F;
         if (wake >= 0.0F && wake < 0.5F) {
            y -= (float)Math.sin(wake * 2.0F * Math.PI) * 1.5F;
         }

         pet.x = x;
         pet.y = y;
         pet.z = z;
         pet.yRot = yRot;
         pet.xRot = xRot;
         pet.zRot = zRot;
         float breath = s > 0.0F ? (float)Math.sin(age * 0.1F) * s : 0.0F;
         pet.yScale = scale * (1.0F + breath * 0.035F);
         pet.xScale = pet.zScale = scale * (1.0F - breath * 0.015F);
         ModelPart eyes = p.get("eyes");
         if (eyes != null) {
            eyes.yScale = 1.0F - 0.85F * sleepy;
         }

         snoring(p, age, sleepy, yRot);
         calm = 1.0F - s;

         try {
            if (extra != null) {
               extra.pose(p, age, walk);
            }
         } finally {
            calm = 1.0F;
         }
      };
   }

   static void snoring(Map<String, ModelPart> p, float age, float sleepy, float petYRot) {
      Minecraft mc = Minecraft.getInstance();
      boolean fromFront = mc.screen != null || mc.options.getCameraType().isMirrored();
      float face = fromFront ? 0.0F : (float) Math.PI;

      for (int i = 1; i <= 3; i++) {
         ModelPart z = p.get("z" + i);
         if (z != null) {
            z.visible = sleepy > 0.5F;
            if (z.visible) {
               float t = (age * 0.018F + i / 3.0F) % 1.0F;
               float size = (0.35F + t * 0.55F) * (t > 0.85F ? (1.0F - t) / 0.15F : 1.0F) * Math.min(1.0F, (sleepy - 0.5F) * 2.0F);
               z.resetPose();
               z.x += 1.5F + t * 2.6F;
               z.y -= t * 6.0F;
               z.yRot = -petYRot + face;
               z.xScale = z.yScale = z.zScale = Math.max(0.01F, size);
            }
         }
      }
   }

   private TailsAndPets() {
   }

   private interface MatOf {
      Cosmetics.Mat of(int var1);
   }

   private interface Radius {
      float of(int var1);
   }
}
