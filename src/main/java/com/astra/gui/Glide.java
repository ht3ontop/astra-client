package com.astra.gui;

/**
 * Smooth scrolling: the drawn position glides after the real (target) position, quick at first and
 * gently at the end — about 120 ms, the same at any frame rate.
 */
public final class Glide {
   /** How fast the gap closes per second (22 = 95 % in about 0.13 s). */
   static final double SPEED = 22.0;
   private double pos;
   private long last;

   /** The position to draw this frame, one step closer to {@code goal}. */
   public int follow(int goal) {
      long t = System.nanoTime();
      if (this.last == 0L || t - this.last > 250_000_000L) {
         // First frame or the page was not drawn for a while: no sliding in from somewhere old.
         this.pos = goal;
      } else {
         double k = 1.0 - Math.exp(-(t - this.last) / 1.0E9 * SPEED);
         this.pos += (goal - this.pos) * k;
         if (Math.abs(goal - this.pos) < 0.5) {
            this.pos = goal;
         }
      }

      this.last = t;
      return (int)Math.round(this.pos);
   }

   /** Jump straight there (a new page starts at its top, not sliding up). */
   public void jump(int to) {
      this.pos = to;
   }

   /**
    * Easing factor for this frame at the shared speed, measured from the last call with the same
    * {@code clock} (one {@code new long[1]} per list), for lists that keep their own float scroll.
    */
   public static float frame(long[] clock) {
      long t = System.nanoTime();
      long dt = clock[0] == 0L ? 1_000_000_000L : t - clock[0];
      clock[0] = t;
      return step(dt);
   }

   /** Easing factor for one frame of {@code dtNanos} at the shared speed (for hover fades). */
   public static float step(long dtNanos) {
      return (float)Math.max(0.02, Math.min(1.0, 1.0 - Math.exp(-dtNanos / 1.0E9 * SPEED)));
   }
}
