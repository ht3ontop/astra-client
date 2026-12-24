package com.astra;

/** The longest frame since mark() and how many frames were slow (for tests and lag hunting; one clock read a frame). */
public final class FrameProbe {
   private static long last;
   public static volatile float maxMs;
   public static volatile int over50;
   public static volatile int over25;
   public static volatile int frames;
   public static volatile double sumMs;
   /** Counts every frame (for per-frame caches). */
   public static long frameNo;
   /** Benchmarks: every frame time (ms) is written here while set (null = off). */
   public static volatile float[] rec;
   public static volatile int recN;

   private FrameProbe() {
   }

   public static void frame() {
      frameNo++;
      long now = System.nanoTime();
      if (last != 0L) {
         float dt = (now - last) / 1.0E6F;
         frames++;
         sumMs += dt;
         if (dt > maxMs) {
            maxMs = dt;
         }

         if (dt > 25.0F) {
            over25++;
         }

         if (dt > 50.0F) {
            over50++;
         }

         float[] r = rec;
         if (r != null && recN < r.length) {
            r[recN++] = dt;
         }
      }

      last = now;
   }

   public static void mark() {
      maxMs = 0.0F;
      over50 = 0;
      over25 = 0;
      frames = 0;
      sumMs = 0.0;
   }

   public static String summary() {
      return String.format(java.util.Locale.ROOT, "frames %d, avg %.1f ms, worst %.0f ms, over 25 ms %d, over 50 ms %d", frames, frames == 0 ? 0.0 : sumMs / frames, maxMs, over25, over50);
   }
}
