package com.astra;

import static com.astra.WorldFx.alpha;
import static com.astra.WorldFx.cube;
import static com.astra.WorldFx.rnd;

import com.astra.compat.Game;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Seven kill effects in Astra's blocky look: four beams from the sky (Sky, Orbital, Void, Ice), Snow Cloud, Stardust and Fire Ring.
 * Same space as WorldFx: y up, the origin at the feet of the player who died.
 */
final class BeamKillFx {
   private static final Quaternionf NONE = new Quaternionf();

   private BeamKillFx() {
   }

   /** Called from the end of the WorldFx draw chain; false = not one of ours. */
   static boolean draw(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      switch (f.kind()) {
         // outer colour, core colour, ring around the foot, spark colour
         case "sky_beam" -> beam(f, t, s, m, e, vc, 0xFFDDE7FF, 0xFFFFFFFF, false, 0xFFFFFFFF, 0.22F);
         case "orbital_beam" -> beam(f, t, s, m, e, vc, 0xFFFFFFFF, 0xFF9CCBFF, true, 0xFFE0F0FF, 0.32F);
         case "void_beam" -> beam(f, t, s, m, e, vc, 0xFFB04DFF, 0xFFF0D8FF, true, 0xFFE0B0FF, 0.32F);
         case "ice_beam" -> beam(f, t, s, m, e, vc, 0xFFCFF4FF, 0xFF4FC3FF, true, 0xFFFFFFFF, 0.32F);
         case "snow_cloud" -> snowCloud(f, t, s, m, e, vc);
         case "stardust" -> stardust(f, t, s, m, e, vc);
         case "fire_ring" -> fireRing(f, t, s, m, e, vc);
         default -> {
            return false;
         }
      }

      return true;
   }

   /** The sound each one makes when it starts. */
   static void sound(Effects.KillEffect k, ClientLevel w, double x, double y, double z) {
      switch (k) {
         case SKY_BEAM -> Game.playSound(w, x, y, z, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.6F);
         case ORBITAL_BEAM -> {
            Game.playSound(w, x, y, z, SoundEvents.TRIDENT_THUNDER.value(), 0.6F, 1.4F);
            Game.playSound(w, x, y, z, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.2F);
         }
         case VOID_BEAM -> {
            Game.playSound(w, x, y, z, SoundEvents.TRIDENT_THUNDER.value(), 0.6F, 0.8F);
            Game.playSound(w, x, y, z, SoundEvents.PORTAL_TRIGGER, 0.4F, 1.6F);
         }
         case ICE_BEAM -> {
            Game.playSound(w, x, y, z, SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 1.7F);
            Game.playSound(w, x, y, z, SoundEvents.GLASS_BREAK, 0.7F, 1.4F);
         }
         case SNOW_CLOUD -> Game.playSound(w, x, y, z, SoundEvents.POWDER_SNOW_BREAK, 1.0F, 0.7F);
         case STARDUST -> Game.playSound(w, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.5F);
         case FIRE_RING -> {
            Game.playSound(w, x, y, z, SoundEvents.FIRECHARGE_USE, 1.0F, 0.7F);
            Game.playSound(w, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.4F, 1.6F);
         }
         default -> {
         }
      }
   }

   private static float clamp(float x) {
      return Math.max(0.0F, Math.min(1.0F, x));
   }

   private static float ease(float x) {
      x = clamp(x);
      return 1.0F - (1.0F - x) * (1.0F - x);
   }

   /**
    * A beam crashes down from the sky onto the body, a flash and (for the orbital ones) a ring wall
    * spreads at its foot, sparks circle up, then the beam thins out and fades.
    */
   private static void beam(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc,
                            int outer, int core, boolean wall, int spark, float width) {
      float strike = ease(s / 0.18F);
      float thin = t < 0.6F ? 1.0F : 1.0F - clamp((t - 0.6F) / 0.4F);
      float a = Math.min(1.0F, s / 0.06F) * (t < 0.75F ? 1.0F : 1.0F - clamp((t - 0.75F) / 0.25F));
      float top = 48.0F;
      float bottom = top * (1.0F - strike);
      float w = width * (0.35F + 0.65F * thin);
      // Wide soft beam and a bright core.
      Companions.cone(m, e, vc, w * 0.5F, w * 0.5F, bottom, top, alpha(core, a));
      Companions.cone(m, e, vc, w, w, bottom, top, alpha(outer, a * 0.3F));
      if (strike < 1.0F) {
         return;
      }

      float since = s - 0.18F;
      // Flash disc at the foot.
      float flash = clamp(1.0F - since / 0.5F);
      if (flash > 0.0F) {
         Companions.ring(m, e, vc, 0.0F, 0.4F + 1.2F * ease(since / 0.25F), alpha(0xFFFFFFFF, flash * 0.6F), 0.03F);
      }

      if (wall) {
         float r = 0.6F + 0.65F * ease(since / 0.9F);
         float wa = a * (1.0F - clamp(since / 1.6F) * 0.8F);
         Companions.cone(m, e, vc, r, r, 0.0F, 0.2F, alpha(outer, wa * 0.55F));
         Companions.ring(m, e, vc, r * 0.82F, r, alpha(core, wa * 0.8F), 0.02F);
      } else {
         Companions.ring(m, e, vc, 0.25F, 0.45F, alpha(outer, a * 0.6F), 0.02F);
      }

      // Sparks: circle the beam and drift up.
      int n = wall ? 10 : 14;
      for (int i = 0; i < n; i++) {
         float life = (since * 0.7F + rnd(f.seed(), i, 0)) % 1.0F;
         double ang = i * 2.399 + since * 4.0;
         float r = wall ? 0.55F + 0.3F * (float)Math.sin(since * 3 + i) : 0.2F + 0.4F * rnd(f.seed(), i, 1);
         float y = life * (wall ? 2.2F : 3.2F);
         float sa = a * (float)Math.sin(life * Math.PI);
         cube(m, e, vc, NONE, (float)Math.cos(ang) * r, y, (float)Math.sin(ang) * r, 0.035F, alpha(spark, sa));
      }
   }

   /** A thick cloud of snow bursts out of the body and slowly drifts down and apart. */
   private static void snowCloud(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float h = Math.max(1.0F, f.height());
      float puff = ease(s / 0.25F);
      for (int i = 0; i < 140; i++) {
         float rx = rnd(f.seed(), i, 1) - 0.5F;
         float ry = rnd(f.seed(), i, 2);
         float rz = rnd(f.seed(), i, 3) - 0.5F;
         float spread = 0.4F + puff * (0.9F + 0.6F * t);
         float x = rx * spread * 1.6F + (float)Math.sin(s * 1.7F + i) * 0.05F;
         float z = rz * spread * 1.6F + (float)Math.cos(s * 1.3F + i) * 0.05F;
         float y = 0.1F + ry * h * (0.6F + 0.5F * puff) - t * t * (0.6F + rnd(f.seed(), i, 4) * 0.8F);
         if (y < 0.02F) {
            y = 0.02F;
         }

         float life = 1.0F - clamp((t - 0.35F - rnd(f.seed(), i, 5) * 0.3F) / 0.35F);
         int col = i % 5 == 0 ? 0xFFDDEBFF : 0xFFFFFFFF;
         cube(m, e, vc, NONE, x, y, z, 0.03F + rnd(f.seed(), i, 6) * 0.02F, alpha(col, life * Math.min(1.0F, s / 0.08F)));
      }
   }

   /** Golden dust spirals up around the body, gathers into a ring and then scatters and fades. */
   private static void stardust(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      float h = Math.max(1.0F, f.height());
      int[] gold = {0xFFFFD54A, 0xFFFFB300, 0xFFFFF2A0, 0xFFFF9A1A};
      for (int i = 0; i < 90; i++) {
         float k = rnd(f.seed(), i, 0);
         float rise = ease(t * 1.6F - k * 0.3F);
         double ang = k * Math.PI * 2 + s * (2.2F + k);
         float r = 0.35F + 0.4F * rise + (t > 0.6F ? (t - 0.6F) * 2.5F * rnd(f.seed(), i, 1) : 0.0F);
         float y = 0.1F + rise * h * (0.4F + 0.6F * rnd(f.seed(), i, 2)) - (t > 0.6F ? (t - 0.6F) * (t - 0.6F) * 4.0F : 0.0F);
         float a = Math.min(1.0F, s / 0.1F) * (1.0F - clamp((t - 0.55F - k * 0.2F) / 0.3F));
         float tw = 0.75F + 0.25F * (float)Math.sin(s * 14.0F + i * 1.7F);
         cube(m, e, vc, NONE, (float)Math.cos(ang) * r, Math.max(0.02F, y), (float)Math.sin(ang) * r, 0.028F + 0.018F * rnd(f.seed(), i, 3), alpha(gold[i & 3], a * tw));
      }
   }

   /** A ring of fire shoots out along the ground from the body, with sparks that rise and fade. */
   private static void fireRing(WorldFx.Fx f, float t, float s, Matrix4f m, PoseStack.Pose e, VertexConsumer vc) {
      int[] fire = {0xFFFFD23A, 0xFFFF9A1A, 0xFFFF6A00, 0xFFFFF0A0};
      float flash = clamp(1.0F - s / 0.25F);
      if (flash > 0.0F) {
         Companions.ring(m, e, vc, 0.0F, 0.6F + s * 3.0F, alpha(0xFFFFE08A, flash * 0.5F), 0.03F);
      }

      for (int i = 0; i < 120; i++) {
         float k = rnd(f.seed(), i, 0);
         double ang = i / 120.0 * Math.PI * 2 + (k - 0.5F) * 0.08;
         float speed = 0.75F + 0.5F * rnd(f.seed(), i, 1);
         float r = 0.3F + 2.8F * ease(t * speed * 1.3F);
         float y = 0.05F + rnd(f.seed(), i, 2) * 0.35F + t * rnd(f.seed(), i, 3) * 0.9F;
         float a = (1.0F - clamp((t - 0.4F - k * 0.25F) / 0.35F)) * Math.min(1.0F, s / 0.05F);
         int col = fire[i & 3];
         if (t > 0.6F && i % 3 == 0) {
            col = 0xFF6A5A50;
         }

         cube(m, e, vc, NONE, (float)Math.cos(ang) * r, y, (float)Math.sin(ang) * r, 0.04F + 0.02F * rnd(f.seed(), i, 4), alpha(col, a));
      }
   }
}
