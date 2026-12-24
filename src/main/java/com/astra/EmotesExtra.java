package com.astra;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Emotes that are moved by formulas instead of keyframes, mostly because they change the body
 * itself: Iron Golem (big, golem build, your own skin), Mini Me, Melt, Noodle Arms, Helicopter,
 * Zen Float, plus Chicken Dance, Air Guitar and the sitting emote ("Chilling", three postures in turn).
 * <p>Model space: y down (feet at 24), front = -z, the right arm is on -x.
 */
public final class EmotesExtra {
   private static final float FEET = 24.0F;
   /** Sitting: hips this much lower (legs flat on the ground). */
   private static final float SIT = 10.0F;

   /** Sitting postures, in turn: leaning back on the hands, cross-legged, hugging the knees. */
   private static final Posture LEAN;
   private static final Posture CROSS;
   private static final Posture HUG;

   private EmotesExtra() {
   }

   public static boolean has(String id) {
      // An animation file (assets/astra/emotes) replaces the old hand-coded version of the same emote.
      if (EmoteFiles.get(id) != null) {
         return false;
      }

      return switch (id) {
         case "golem", "minime", "melt", "noodle", "helicopter", "zen", "chicken", "airguitar", "chill" -> true;
         case "jellylegs", "tpanic", "balloon", "pancake", "owlhead", "windmill", "stilts", "dabspam", "sneeze", "crabrave" -> true;
         default -> false;
      };
   }

   /** Poses the model t seconds into the emote; w = blend in/out (0..1). */
   public static void pose(PlayerModel m, String id, float t, float w) {
      switch (id) {
         case "golem" -> golem(m, t, w);
         case "minime" -> miniMe(m, t, w);
         case "melt" -> melt(m, t, w);
         case "noodle" -> noodle(m, t, w);
         case "helicopter" -> helicopter(m, t, w);
         case "zen" -> zen(m, t, w);
         case "chicken" -> chicken(m, t, w);
         case "airguitar" -> airGuitar(m, t, w);
         case "chill" -> sit(m, t, w);
         case "jellylegs" -> jellyLegs(m, t, w);
         case "tpanic" -> tPanic(m, t, w);
         case "balloon" -> balloon(m, t, w);
         case "pancake" -> pancake(m, t, w);
         case "owlhead" -> owlHead(m, t, w);
         case "windmill" -> windmill(m, t, w);
         case "stilts" -> stilts(m, t, w);
         case "dabspam" -> dabSpam(m, t, w);
         case "sneeze" -> sneeze(m, t, w);
         case "crabrave" -> crab(m, t, w);
         default -> {
         }
      }
   }

   // --- the big and the small -----------------------------------------------------------------

   /** Iron Golem: one and a half times as tall, wide shoulders, long arms swinging, heavy steps. */
   private static void golem(PlayerModel m, float t, float w) {
      float step = (float)Math.sin(t * Math.PI * 0.9);
      float stomp = Math.abs(step);
      rot(m.rightLeg, w, -step * 0.35F, 0, 0);
      rot(m.leftLeg, w, step * 0.35F, 0, 0);
      rot(m.rightArm, w, step * 0.55F, 0, 0.08F);
      rot(m.leftArm, w, -step * 0.55F, 0, -0.08F);
      rot(m.body, w, 0.08F, 0, step * 0.05F);
      rot(m.head, w, 0.12F, (float)Math.sin(t * 0.7) * 0.35F, 0);
      lift(m, (1.0F - stomp) * 0.8F * w);
      float s = 1.0F + 0.5F * w;
      scaleAbout(m, s, s, s);
      // The golem build on top: broad chest, long thick arms, small head pushed forward, sturdy legs.
      float chest = 1.0F + 0.42F * w;
      m.body.xScale *= chest;
      m.body.zScale *= 1.0F + 0.35F * w;
      float armW = 1.0F + 0.3F * w;
      for (ModelPart arm : new ModelPart[]{m.rightArm, m.leftArm}) {
         arm.xScale *= armW;
         arm.zScale *= armW;
         arm.yScale *= 1.0F + 0.28F * w;
      }
      float inner = 4.0F * s * chest + 1.0F * s * armW;
      m.rightArm.x = -inner;
      m.leftArm.x = inner;
      m.head.xScale *= 1.0F - 0.18F * w;
      m.head.yScale *= 1.0F - 0.18F * w;
      m.head.zScale *= 1.0F - 0.18F * w;
      m.head.z -= 2.0F * w;
      for (ModelPart leg : new ModelPart[]{m.rightLeg, m.leftLeg}) {
         leg.xScale *= 1.0F + 0.25F * w;
         leg.zScale *= 1.0F + 0.2F * w;
      }
      m.rightLeg.x = -(1.9F + 1.2F * w) * s;
      m.leftLeg.x = (1.9F + 1.2F * w) * s;
   }

   /** Mini Me: tiny and bouncy, arms going up and down. */
   private static void miniMe(PlayerModel m, float t, float w) {
      float beat = t * 2.5F;
      float hop = Math.abs((float)Math.sin(beat * Math.PI));
      float side = (float)Math.sin(beat * Math.PI);
      rot(m.rightArm, w, -2.6F + side * 0.4F, 0, 0.3F);
      rot(m.leftArm, w, -2.6F - side * 0.4F, 0, -0.3F);
      rot(m.rightLeg, w, -0.2F * side, 0, 0.12F);
      rot(m.leftLeg, w, 0.2F * side, 0, -0.12F);
      rot(m.head, w, -0.15F, side * 0.4F, side * 0.15F);
      rot(m.body, w, 0, 0, side * 0.08F);
      lift(m, -hop * 6.0F * w);
      float s = 1.0F - 0.6F * w;
      scaleAbout(m, s, s, s);
   }

   /** Melt: you sink into a puddle, wobble a bit and pop back up. */
   private static void melt(PlayerModel m, float t, float w) {
      float sy;
      float sx;
      if (t < 2.4F) {
         float k = ease(t / 2.4F);
         sy = 1.0F - 0.92F * k;
         sx = 1.0F + 0.75F * k;
         rot(m.rightArm, 1.0F, 0, 0, 0.9F * k);
         rot(m.leftArm, 1.0F, 0, 0, -0.9F * k);
         rot(m.head, 1.0F, 0.4F * k, 0, 0);
      } else if (t < 4.2F) {
         float wob = (float)Math.sin((t - 2.4F) * 9.0F) * 0.06F;
         sy = 0.08F;
         sx = 1.75F + wob;
         rot(m.rightArm, 1.0F, 0, 0, 1.3F);
         rot(m.leftArm, 1.0F, 0, 0, -1.3F);
      } else {
         // Spring back: overshoot, then settle.
         float k = Math.min(1.0F, (t - 4.2F) / 0.9F);
         float spring = 1.0F - (float)(Math.cos(k * Math.PI * 2.5) * Math.exp(-k * 4.0));
         sy = 0.08F + 0.92F * spring;
         sx = 1.75F - 0.75F * spring;
         rot(m.rightArm, 1.0F, 0, 0, -2.4F * (1.0F - k));
         rot(m.leftArm, 1.0F, 0, 0, 2.4F * (1.0F - k));
      }
      scaleAbout(m, 1.0F + (sx - 1.0F) * w, 1.0F + (sy - 1.0F) * w, 1.0F + (sx - 1.0F) * w);
   }

   /** Noodle Arms: the arms grow long and wobble around like wet noodles. */
   private static void noodle(PlayerModel m, float t, float w) {
      float grow = Math.min(1.0F, t / 0.8F) * w;
      for (int i = 0; i < 2; i++) {
         ModelPart arm = i == 0 ? m.rightArm : m.leftArm;
         ModelPart sleeve = i == 0 ? m.rightSleeve : m.leftSleeve;
         float ph = i * 1.7F;
         float sgn = i == 0 ? 1.0F : -1.0F;
         rot(arm, w, (float)Math.sin(t * 3.1 + ph) * 0.7F - 0.2F, (float)Math.sin(t * 1.9 + ph) * 0.4F,
            sgn * (0.35F + (float)Math.sin(t * 2.3 + ph) * 0.35F));
         arm.yScale *= 1.0F + 1.3F * grow;
         float bend = (float)Math.sin(t * 4.7 + ph) * 1.1F * w;
         Bend.set(arm, bend);
         Bend.set(sleeve, bend);
      }
      rot(m.body, w, 0, 0, (float)Math.sin(t * 1.6) * 0.1F);
      rot(m.head, w, 0, (float)Math.sin(t * 1.6) * 0.3F, (float)Math.sin(t * 1.6) * -0.1F);
   }

   /** Helicopter: both arms go up over your head and become a spinning rotor; you lift off a little. */
   private static void helicopter(PlayerModel m, float t, float w) {
      float spin = t * Math.min(1.0F, t / 1.2F) * 16.0F;
      // Each arm points straight out (forward) from a pivot above the head and turns round the vertical axis.
      ModelPart[] blades = {m.rightArm, m.leftArm};
      for (int i = 0; i < 2; i++) {
         ModelPart arm = blades[i];
         rot(arm, w, -1.5708F, spin + i * (float)Math.PI, 0.0F);
         arm.x += (0.0F - arm.x) * w;
         arm.y += (-9.5F - arm.y) * w;
         arm.z += (0.0F - arm.z) * w;
      }
      float dangle = (float)Math.sin(t * 2.0) * 0.12F;
      rot(m.rightLeg, w, 0.15F + dangle, 0, 0.05F);
      rot(m.leftLeg, w, 0.1F - dangle, 0, -0.05F);
      rot(m.head, w, -0.1F, 0, 0);
      float up = Math.min(1.0F, Math.max(0.0F, (t - 0.8F) / 1.5F));
      lift(m, -(ease(up) * 9.0F + (float)Math.sin(t * 3.0) * 0.8F * up) * w);
   }

   /** Zen Float: cross-legged, palms up on the knees, rising off the ground and hovering. */
   private static void zen(PlayerModel m, float t, float w) {
      CROSS.apply(m, w);
      rot(m.rightArm, w, -0.75F, 0.25F, 0.42F);
      rot(m.leftArm, w, -0.75F, -0.25F, -0.42F);
      rot(m.head, w, 0.18F, 0, 0);
      float rise = ease(Math.min(1.0F, Math.max(0.0F, (t - 1.0F) / 2.0F)));
      float hover = (float)Math.sin(t * 1.4) * 1.2F * rise;
      lift(m, (SIT - rise * 16.0F + hover) * w);
   }

   // --- dances ----------------------------------------------------------------------------------

   /** Chicken Dance: elbows flapping like wings, head pecking, knees bobbing. */
   private static void chicken(PlayerModel m, float t, float w) {
      float beat = t * 2.0F;
      float flap = (float)Math.abs(Math.sin(beat * Math.PI));
      float peck = (float)Math.sin(beat * Math.PI * 2.0);
      rot(m.rightArm, w, -0.25F, 0, 0.25F + flap * 0.75F);
      rot(m.leftArm, w, -0.25F, 0, -0.25F - flap * 0.75F);
      Bend.set(m.rightArm, -2.3F * w);
      Bend.set(m.rightSleeve, -2.3F * w);
      Bend.set(m.leftArm, -2.3F * w);
      Bend.set(m.leftSleeve, -2.3F * w);
      rot(m.head, w, 0.15F + peck * 0.3F, 0, 0);
      m.head.z -= Math.max(0.0F, peck) * 1.5F * w;
      rot(m.body, w, 0.12F, 0, 0);
      float bob = (float)Math.abs(Math.sin(beat * Math.PI * 2.0));
      Bend.set(m.rightLeg, 0.5F * bob * w);
      Bend.set(m.leftLeg, 0.5F * bob * w);
      lift(m, bob * 1.5F * w);
   }

   /** Air Guitar: left hand on the neck, right hand strumming, head banging on the beat. */
   private static void airGuitar(PlayerModel m, float t, float w) {
      float beat = t * 130.0F / 60.0F;
      float strum = (float)Math.sin(beat * Math.PI * 2.0);
      float bang = (float)Math.abs(Math.sin(beat * Math.PI));
      rot(m.leftArm, w, -1.15F, 0.55F, -0.25F);
      Bend.set(m.leftArm, -0.45F * w);
      Bend.set(m.leftSleeve, -0.45F * w);
      rot(m.rightArm, w, -0.55F + strum * 0.28F, -0.35F, 0.1F);
      Bend.set(m.rightArm, -1.35F * w);
      Bend.set(m.rightSleeve, -1.35F * w);
      rot(m.head, w, 0.45F * bang - 0.15F, -0.25F, 0);
      rot(m.body, w, -0.12F, -0.2F, 0);
      rot(m.rightLeg, w, -0.15F, 0, 0.18F);
      rot(m.leftLeg, w, 0.1F, 0, -0.18F);
      Bend.set(m.rightLeg, 0.45F * w);
      Bend.set(m.leftLeg, 0.45F * w);
      lift(m, (1.5F + bang * 1.2F) * w);
   }

   // --- sitting -----------------------------------------------------------------------------------

   /** One sitting posture: rotations (xRot, yRot, zRot) and bends of every part. */
   private record Posture(float[] head, float[] body, float[] ra, float[] la, float[] rl, float[] ll, float rab, float lab, float rlb, float llb, float bb) {
      void apply(PlayerModel m, float w) {
         rot(m.head, w, this.head[0], this.head[1], this.head[2]);
         rot(m.body, w, this.body[0], this.body[1], this.body[2]);
         rot(m.rightArm, w, this.ra[0], this.ra[1], this.ra[2]);
         rot(m.leftArm, w, this.la[0], this.la[1], this.la[2]);
         rot(m.rightLeg, w, this.rl[0], this.rl[1], this.rl[2]);
         rot(m.leftLeg, w, this.ll[0], this.ll[1], this.ll[2]);
         bends(m, this.rab * w, this.lab * w, this.rlb * w, this.llb * w, this.bb * w);
      }

      static Posture mix(Posture a, Posture b, float k) {
         return new Posture(lerp(a.head, b.head, k), lerp(a.body, b.body, k), lerp(a.ra, b.ra, k), lerp(a.la, b.la, k), lerp(a.rl, b.rl, k), lerp(a.ll, b.ll, k),
            a.rab + (b.rab - a.rab) * k, a.lab + (b.lab - a.lab) * k, a.rlb + (b.rlb - a.rlb) * k, a.llb + (b.llb - a.llb) * k, a.bb + (b.bb - a.bb) * k);
      }
   }

   /** Chilling: sit down, then change posture every 8 seconds; breathing and looking around on top. */
   private static void sit(PlayerModel m, float t, float w) {
      Posture[] order = {LEAN, CROSS, HUG};
      float hold = 8.0F;
      float blend = 1.2F;
      int i = (int)(t / hold);
      float into = t - i * hold;
      Posture now = order[i % 3];
      Posture p = into > hold - blend ? Posture.mix(now, order[(i + 1) % 3], ease((into - (hold - blend)) / blend)) : now;
      p.apply(m, w);
      // Look around now and then, breathe.
      float look = (float)(Math.sin(t * 0.45) * 0.5 + Math.sin(t * 1.3) * 0.08);
      m.head.yRot += look * w;
      float breath = (float)Math.sin(t * 1.8) * 0.03F;
      m.body.xRot += breath * w;
      m.head.xRot += breath * 0.6F * w;
      // Hug the knees: rock back and forth a little.
      float rock = (i % 3 == 2 ? 1.0F : 0.0F) * (float)Math.sin(t * 1.5) * 0.06F * w;
      m.body.xRot += rock;
      m.rightArm.xRot += rock;
      m.leftArm.xRot += rock;
      lift(m, SIT * w);
   }

   // --- silly ones (1.37.3) -------------------------------------------------------------------

   /** Jelly Legs: the knees give way left and right, arms flail, the body wobbles. */
   private static void jellyLegs(PlayerModel m, float t, float w) {
      float a = (float)Math.sin(t * 7.0);
      float b = (float)Math.sin(t * 7.0 + 1.9);
      rot(m.rightLeg, w, 0.2F * a, 0, 0.18F + 0.15F * b);
      rot(m.leftLeg, w, -0.2F * a, 0, -0.18F - 0.15F * a);
      Bend.set(m.rightLeg, (0.6F + 0.5F * a) * w);
      Bend.set(m.rightPants, (0.6F + 0.5F * a) * w);
      Bend.set(m.leftLeg, (0.6F - 0.5F * a) * w);
      Bend.set(m.leftPants, (0.6F - 0.5F * a) * w);
      rot(m.rightArm, w, -2.2F + 0.6F * b, 0, 0.5F + 0.4F * a);
      rot(m.leftArm, w, -2.2F - 0.6F * a, 0, -0.5F - 0.4F * b);
      rot(m.body, w, 0.1F, 0, 0.12F * (float)Math.sin(t * 3.5));
      rot(m.head, w, 0, 0.25F * (float)Math.sin(t * 2.0), 0.2F * (float)Math.sin(t * 3.5 + 1));
      lift(m, (2.0F + 1.2F * Math.abs(a)) * w);
   }

   /** T-Pose Panic: a stiff T-pose that shakes like crazy while the head looks around wildly. */
   private static void tPanic(PlayerModel m, float t, float w) {
      float s = (float)Math.sin(t * 55.0) * 0.06F;
      float s2 = (float)Math.cos(t * 47.0) * 0.06F;
      rot(m.rightArm, w, s, 0, 1.5708F + s2);
      rot(m.leftArm, w, s2, 0, -1.5708F + s);
      rot(m.rightLeg, w, s2, 0, 0.05F);
      rot(m.leftLeg, w, s, 0, -0.05F);
      rot(m.body, w, s * 0.5F, 0, s2 * 0.5F);
      rot(m.head, w, s * 2.0F, (float)Math.sin(t * 6.0) * 1.1F, s2);
      for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
         p.x += s * 6.0F * w;
      }
   }

   /** Balloon Head: your head blows up like a balloon and floats you up, legs dangling. */
   private static void balloon(PlayerModel m, float t, float w) {
      float grow = ease(Math.min(1.0F, t / 2.5F));
      float k = 1.0F + 2.4F * grow * w;
      m.head.xScale *= k;
      m.head.yScale *= k;
      m.head.zScale *= k;
      rot(m.head, w, -0.15F, (float)Math.sin(t * 1.3) * 0.2F, (float)Math.sin(t * 1.7) * 0.15F);
      float up = ease(Math.min(1.0F, Math.max(0.0F, (t - 1.5F) / 3.0F)));
      float bob = (float)Math.sin(t * 1.5) * 1.5F * up;
      lift(m, -(up * 14.0F + bob) * w);
      float dangle = (float)Math.sin(t * 2.2);
      rot(m.rightLeg, w, 0.25F * dangle, 0, 0.08F);
      rot(m.leftLeg, w, -0.25F * dangle, 0, -0.08F);
      rot(m.rightArm, w, 0.1F, 0, 0.35F + 0.1F * dangle);
      rot(m.leftArm, w, 0.1F, 0, -0.35F - 0.1F * dangle);
   }

   /** Pancake: squashed flat into the ground, then BOING back up (and again). */
   private static void pancake(PlayerModel m, float t, float w) {
      float c = t % 3.0F;
      float flat;
      if (c < 0.5F) {
         flat = ease(c / 0.5F);
      } else if (c < 1.6F) {
         flat = 1.0F;
      } else if (c < 2.4F) {
         float k = (c - 1.6F) / 0.8F;
         // Pops back with a wobble.
         flat = (float)(Math.cos(k * Math.PI * 3.0) * Math.exp(-k * 4.0)) * (1.0F - k) * 0.6F;
      } else {
         flat = 0.0F;
      }

      float f = flat * w;
      scaleAbout(m, 1.0F + 0.7F * f, Math.max(0.12F, 1.0F - 0.85F * f), 1.0F + 0.7F * f);
      rot(m.rightArm, w, 0, 0, 0.2F + 1.2F * Math.max(0.0F, flat));
      rot(m.leftArm, w, 0, 0, -0.2F - 1.2F * Math.max(0.0F, flat));
   }

   /** Owl Head: the body stays perfectly still, the head turns all the way round. */
   private static void owlHead(PlayerModel m, float t, float w) {
      float turn = t * 1.6F;
      rot(m.head, w, 0.05F * (float)Math.sin(t * 3.0), turn % ((float)Math.PI * 2.0F), 0);
      rot(m.rightArm, w, 0, 0, 0.05F);
      rot(m.leftArm, w, 0, 0, -0.05F);
      rot(m.rightLeg, w, 0, 0, 0);
      rot(m.leftLeg, w, 0, 0, 0);
   }

   /** Windmill: both arms spin round in big circles, one forwards, one backwards. */
   private static void windmill(PlayerModel m, float t, float w) {
      float speed = Math.min(1.0F, t / 1.0F) * 9.0F;
      rot(m.rightArm, w, -t * speed, 0, 0.25F);
      rot(m.leftArm, w, t * speed + (float)Math.PI, 0, -0.25F);
      rot(m.body, w, 0.05F, (float)Math.sin(t * 4.0) * 0.15F, 0);
      rot(m.head, w, 0, (float)Math.sin(t * 2.0) * 0.3F, 0);
      float step = (float)Math.sin(t * 6.0);
      rot(m.rightLeg, w, step * 0.25F, 0, 0);
      rot(m.leftLeg, w, -step * 0.25F, 0, 0);
   }

   /** Stilts: your legs grow very long, you wobble on them and try to keep balance. */
   private static void stilts(PlayerModel m, float t, float w) {
      float grow = ease(Math.min(1.0F, t / 1.5F)) * w;
      float k = 1.0F + 1.4F * grow;
      m.rightLeg.yScale *= k;
      m.leftLeg.yScale *= k;
      for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
         p.y -= 12.0F * (k - 1.0F);
      }

      float sway = (float)Math.sin(t * 2.2);
      float step = (float)Math.sin(t * 3.0);
      rot(m.rightLeg, w, step * 0.15F, 0, 0.04F + sway * 0.04F);
      rot(m.leftLeg, w, -step * 0.15F, 0, -0.04F + sway * 0.04F);
      rot(m.body, w, 0, 0, sway * 0.12F);
      rot(m.rightArm, w, 0, 0, 1.3F + sway * 0.4F);
      rot(m.leftArm, w, 0, 0, -1.3F + sway * 0.4F);
      rot(m.head, w, 0, 0, -sway * 0.1F);
   }

   /** Dab Spam: dabs left, right, left, right... faster and faster. */
   private static void dabSpam(PlayerModel m, float t, float w) {
      float rate = 2.0F + Math.min(4.0F, t * 0.6F);
      boolean right = ((int)(t * rate)) % 2 == 0;
      float s = right ? 1.0F : -1.0F;
      ModelPart out = right ? m.rightArm : m.leftArm;
      ModelPart in = right ? m.leftArm : m.rightArm;
      ModelPart inSleeve = right ? m.leftSleeve : m.rightSleeve;
      rot(out, w, -2.2F, 0, s * 1.0F);
      rot(in, w, -1.7F, -s * 0.9F, 0);
      Bend.set(in, -1.6F * w);
      Bend.set(inSleeve, -1.6F * w);
      rot(m.head, w, 0.55F, -s * 0.5F, 0);
      rot(m.body, w, 0.15F, -s * 0.15F, 0);
   }

   /** Sneeze: aaah... aaaah... CHOO! (the whole body jolts), then again. */
   private static void sneeze(PlayerModel m, float t, float w) {
      float c = t % 3.2F;
      float build = c < 1.8F ? ease(c / 1.8F) : 0.0F;
      float choo = c >= 1.8F && c < 2.4F ? 1.0F - (c - 1.8F) / 0.6F : 0.0F;
      choo = choo * choo;
      float head = -0.55F * build + 0.9F * choo;
      rot(m.head, w, head, 0, 0);
      rot(m.body, w, -0.12F * build + 0.45F * choo, 0, 0);
      rot(m.rightArm, w, -0.5F * build - 1.4F * choo, 0, 0.15F);
      rot(m.leftArm, w, -0.5F * build - 1.4F * choo, 0, -0.15F);
      Bend.set(m.rightArm, -1.2F * Math.max(build, choo) * w);
      Bend.set(m.leftArm, -1.2F * Math.max(build, choo) * w);
      Bend.set(m.rightSleeve, -1.2F * Math.max(build, choo) * w);
      Bend.set(m.leftSleeve, -1.2F * Math.max(build, choo) * w);
      for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm}) {
         p.z -= 2.0F * choo * w;
      }
   }

   /** Crab Rave: claws up and snapping, legs wide, scuttling from side to side. */
   private static void crab(PlayerModel m, float t, float w) {
      float side = (float)Math.sin(t * 2.4);
      float snap = (float)Math.abs(Math.sin(t * 9.0));
      rot(m.rightArm, w, -2.6F, 0, 0.75F);
      rot(m.leftArm, w, -2.6F, 0, -0.75F);
      Bend.set(m.rightArm, (-1.0F - 0.8F * snap) * w);
      Bend.set(m.rightSleeve, (-1.0F - 0.8F * snap) * w);
      Bend.set(m.leftArm, (-1.0F - 0.8F * snap) * w);
      Bend.set(m.leftSleeve, (-1.0F - 0.8F * snap) * w);
      rot(m.rightLeg, w, 0, 0, 0.45F);
      rot(m.leftLeg, w, 0, 0, -0.45F);
      Bend.set(m.rightLeg, 0.6F * w);
      Bend.set(m.leftLeg, 0.6F * w);
      Bend.set(m.rightPants, 0.6F * w);
      Bend.set(m.leftPants, 0.6F * w);
      rot(m.body, w, 0.1F, 0, side * 0.12F);
      rot(m.head, w, 0, side * 0.3F, 0);
      for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
         p.x += side * 3.0F * w;
      }

      lift(m, (2.5F + snap * 0.6F) * w);
   }

   // --- helpers -----------------------------------------------------------------------------------

   private static void rot(ModelPart part, float w, float x, float y, float z) {
      part.xRot += (x - part.xRot) * w;
      part.yRot += (y - part.yRot) * w;
      part.zRot += (z - part.zRot) * w;
   }

   private static void bends(PlayerModel m, float rab, float lab, float rlb, float llb, float bb) {
      Bend.set(m.rightArm, rab);
      Bend.set(m.rightSleeve, rab);
      Bend.set(m.leftArm, lab);
      Bend.set(m.leftSleeve, lab);
      Bend.set(m.rightLeg, rlb);
      Bend.set(m.rightPants, rlb);
      Bend.set(m.leftLeg, llb);
      Bend.set(m.leftPants, llb);
      Bend.set(m.body, bb);
      Bend.set(m.jacket, bb);
   }

   /** Moves the whole body down (+) or up (-). */
   private static void lift(PlayerModel m, float dy) {
      for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
         p.y += dy;
      }
   }

   /** Scales the whole body round the point between the feet (it stays on the ground). */
   private static void scaleAbout(PlayerModel m, float sx, float sy, float sz) {
      for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
         p.x *= sx;
         p.y = FEET + (p.y - FEET) * sy;
         p.z *= sz;
         p.xScale *= sx;
         p.yScale *= sy;
         p.zScale *= sz;
      }
   }

   private static float ease(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private static float[] lerp(float[] a, float[] b, float k) {
      return new float[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k};
   }

   private static float[] v(float x, float y, float z) {
      return new float[]{x, y, z};
   }

   /** Rotations (xRot, yRot, zRot) that point a limb (hanging down along +y) along dir with no twist. */
   private static float[] aim(float dx, float dy, float dz) {
      float l = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      dx /= l;
      dy /= l;
      dz /= l;
      return v((float)Math.asin(dz), 0.0F, (float)Math.atan2(-dx, dy));
   }

   /**
    * Rotations for a leg along `dir` whose knee bends towards `fold` (perpendicular to dir): the
    * knee bends round the limb's own x axis, so x must end up along dir × fold... worked out as a
    * full rotation and turned into Minecraft's Z-Y-X angles.
    */
   private static float[] limb(Vector3f dir, Vector3f fold) {
      Vector3f y = new Vector3f(dir).normalize();
      Vector3f z = new Vector3f(fold).normalize();
      Vector3f x = new Vector3f(y).cross(z).normalize();
      z = new Vector3f(x).cross(y).normalize();
      Matrix3f r = new Matrix3f(x, y, z);
      Vector3f e = new Quaternionf().setFromNormalized(r).getEulerAnglesZYX(new Vector3f());
      return v(e.x, e.y, e.z);
   }

   static {
      // Leaning back on both hands, right leg out, left knee up.
      LEAN = new Posture(v(0.1F, 0, 0), v(-0.32F, 0, 0), v(0.75F, 0, 0.42F), v(0.75F, 0, -0.42F), v(-1.52F, 0.08F, 0.06F), v(-2.05F, -0.12F, -0.1F),
         -0.12F, -0.12F, 0.12F, 1.95F, -0.1F);
      // Cross-legged: thighs flat, out and forward, shins folded in front, hands on the knees.
      float[] rlx = limb(new Vector3f(-0.62F, 0.05F, -0.78F), new Vector3f(0.78F, 0.0F, -0.62F));
      float[] llx = limb(new Vector3f(0.62F, -0.02F, -0.78F), new Vector3f(-0.78F, 0.0F, -0.62F));
      CROSS = new Posture(v(0.12F, 0, 0), v(0.06F, 0, 0), aim(-4.1F, 10.0F, -9.6F), aim(4.1F, 10.0F, -9.6F), rlx, llx,
         -0.3F, -0.3F, 2.25F, 2.25F, 0.08F);
      // Knees pulled up, arms round the shins.
      HUG = new Posture(v(0.3F, 0, 0), v(0.28F, 0, 0), v(-1.05F, 0.45F, -0.2F), v(-1.05F, -0.45F, 0.2F), v(-2.35F, 0.12F, 0.04F), v(-2.35F, -0.12F, -0.04F),
         -1.25F, -1.25F, 2.3F, 2.3F, 0.25F);
   }
}
