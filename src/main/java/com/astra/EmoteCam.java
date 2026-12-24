package com.astra;

import net.minecraft.util.Mth;

/**
 * Your own emote seen in first person: the camera moves with the emote (nods on the beat, sways, bows, spins,
 * tilts...) - a view offset only, your real aim isn't touched. Blends in and out so it never snaps.
 */
public final class EmoteCam {
   private static String id;
   private static float bpm;
   private static float seconds;
   private static long start;
   private static long endedAt;
   private static boolean active;

   private EmoteCam() {
   }

   /** Called when your own emote starts (e) or ends (null). */
   public static void set(Emotes.Emote e, long startMs) {
      if (e != null) {
         id = e.id();
         bpm = e.bpm();
         seconds = e.seconds();
         start = startMs;
         active = true;
      } else if (active) {
         active = false;
         endedAt = System.currentTimeMillis();
      }
   }

   /**
    * First person: the view no longer turns with the emote (wish of the user, 2026-12-17). Only lying emotes
    * lower your eyes, so you see from down on the floor. How many blocks to lower the camera right now (0 = none).
    */
   public static float drop() {
      if (id == null || !Effects.emoteFirstPerson) {
         return 0.0F;
      }

      long now = System.currentTimeMillis();
      float t = (now - start) / 1000.0F;
      float target = switch (id) {
         // flat on the floor: eyes about a quarter block up
         case "pancake" -> 1.35F * ease(t / 1.2F);
         // melting slowly into the ground over the whole emote
         case "melt" -> 1.3F * ease(t / Math.max(1.0F, seconds * 0.8F));
         // lying in the hammock, a bit above the ground
         case "hammock" -> 0.95F * ease(t / 1.0F);
         default -> 0.0F;
      };
      if (target <= 0.0F) {
         if (!active) {
            id = null;
         }

         return 0.0F;
      }

      if (!active) {
         // getting up: back to normal height
         float out = 1.0F - (now - endedAt) / 450.0F;
         if (out <= 0.0F) {
            id = null;
            return 0.0F;
         }

         target *= ease(out);
      }

      return target;
   }

   /** {yaw, pitch, roll} the emote would turn the view (no longer used in first person; kept for the profiles). */
   public static float[] offset() {
      if (id == null || !Effects.emoteFirstPerson) {
         return null;
      }

      long now = System.currentTimeMillis();
      float t = (now - start) / 1000.0F;
      float k = Math.min(1.0F, t / 0.4F);
      if (!active) {
         float out = 1.0F - (now - endedAt) / 350.0F;
         if (out <= 0.0F) {
            id = null;
            return null;
         }

         k = Math.min(k, out);
      }

      k = k * k * (3.0F - 2.0F * k);
      float[] o = profile(id, t, bpm, seconds);
      o[0] *= k;
      o[1] *= k;
      o[2] *= k;
      return o;
   }

   private static float ease(float x) {
      x = Mth.clamp(x, 0.0F, 1.0F);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float sin(float v) {
      return Mth.sin(v);
   }

   private static float[] profile(String id, float t, float bpm, float len) {
      float b = t * bpm / 60.0F;
      float pi = (float)Math.PI;
      float beatSin = sin(pi * b);
      switch (id) {
         case "headbang": {
            float nod = sin(pi * b);
            return new float[]{0.0F, 20.0F * nod * nod - 4.0F, 2.5F * sin(pi * b * 0.5F)};
         }
         case "pray":
            return new float[]{0.0F, 32.0F * ease(t / 1.4F) + 1.5F * sin(t * 1.3F), 0.0F};
         case "deepbow":
            return new float[]{0.0F, 75.0F * sin(pi * Mth.clamp(t / len, 0.0F, 1.0F)), 0.0F};
         case "hug":
            return new float[]{0.0F, 14.0F * ease(t / 0.8F), 3.0F * sin(t * 6.0F) * ease(t / 0.8F)};
         case "shrug":
            return new float[]{0.0F, -7.0F * sin(pi * Mth.clamp(t / len, 0.0F, 1.0F)), 5.0F * sin(t * 5.0F)};
         case "tpose":
            return new float[]{0.0F, 0.0F, 0.0F};
         case "tpanic":
            return new float[]{2.0F * sin(t * 27.0F), 3.0F * sin(t * 33.0F), 7.0F * sin(t * 22.0F)};
         case "zombie":
            return new float[]{3.0F * sin(t * 1.1F), 9.0F + 4.0F * sin(t * 4.4F), 7.0F * sin(t * 2.2F)};
         case "zen":
            return new float[]{4.0F * sin(t * 0.3F), -12.0F + 5.0F * sin(t * 0.8F), 2.0F * sin(t * 0.5F)};
         case "chill":
            return new float[]{3.0F * sin(t * 0.4F), 6.0F + 1.5F * sin(t * 0.7F), 2.5F * sin(t * 0.9F)};
         case "storytime":
            return new float[]{9.0F * sin(t * 0.8F), 4.0F * sin(t * 1.6F), 1.5F * sin(t * 0.8F)};
         case "narutorun":
            return new float[]{0.0F, 15.0F + 1.2F * sin(t * 12.0F), 2.0F * sin(t * 6.0F)};
         case "takethel":
            return new float[]{0.0F, 7.0F * ease(t / 0.6F), -14.0F * ease(t / 0.6F)};
         case "melt":
            return new float[]{0.0F, 55.0F * ease(t / len), 18.0F * ease(t / len)};
         case "pancake":
            return new float[]{0.0F, 62.0F * ease(t / 1.2F), 0.0F};
         case "sneeze": {
            float wind = -22.0F * ease(t / 2.4F) * (1.0F - ease((t - 2.4F) / 0.15F));
            float snap = t > 2.5F ? 38.0F * (float)Math.exp(-(t - 2.5F) * 3.0F) : 0.0F;
            return new float[]{0.0F, wind + snap, 3.0F * sin(t * 40.0F) * (t > 2.5F && t < 3.2F ? 1.0F : 0.0F)};
         }
         case "jellylegs":
            return new float[]{0.0F, 3.5F * sin(t * 18.0F), 6.0F * sin(t * 9.0F)};
         case "stilts":
            return new float[]{0.0F, 2.0F * sin(t * 5.2F), 4.5F * sin(t * 2.6F)};
         case "helicopter":
            return new float[]{(t * 420.0F) % 360.0F, 6.0F, 0.0F};
         case "windmill":
            return new float[]{12.0F * sin(pi * b * 0.5F), 6.0F * sin(pi * b), 4.0F * sin(pi * b)};
         case "airguitar":
            return new float[]{4.0F * sin(pi * b * 0.5F), 9.0F * Math.abs(sin(pi * b)) + 3.0F, 6.0F * sin(pi * b * 0.5F)};
         case "chicken":
            return new float[]{0.0F, 8.0F * Math.abs(sin(pi * b)) - 1.0F, 2.0F * sin(pi * b)};
         case "robot":
            return new float[]{Math.round(6.0F * sin(pi * b * 0.5F) / 3.0F) * 3.0F, 0.0F, Math.round(2.0F * sin(pi * b))};
         case "dabspam":
            return new float[]{8.0F * sin(pi * b), 12.0F * Math.abs(sin(pi * b)), -9.0F * sin(pi * b)};
         case "crabrave":
            return new float[]{5.0F * sin(pi * b), 3.0F * Math.abs(sin(pi * b)), 8.0F * sin(pi * b * 0.5F)};
         case "squadkick", "kazotsky":
            return new float[]{4.0F * sin(pi * b * 0.5F), 5.0F * Math.abs(sin(pi * b)), 4.0F * beatSin};
         case "orangejustice", "floss", "clubpenguin":
            return new float[]{6.0F * sin(pi * b), 3.0F * sin(2.0F * pi * b), 6.5F * sin(pi * b)};
         case "trueheart":
            return new float[]{0.0F, 4.0F * ease(t / 1.5F), 2.0F * sin(t * 1.4F)};
         case "payrespects":
            return new float[]{0.0F, 26.0F * ease(t / 1.0F), 0.0F};
         default:
            return new float[]{1.2F * sin(t * 0.9F), 2.0F * sin(t * 1.1F), 1.8F * sin(t * 1.7F)};
      }
   }
}
