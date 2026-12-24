package com.astra;

/**
 * Notices when the game freezes (no client tick for over 1.5 s) and writes what the game thread is
 * doing into the log, so a freeze can be traced to the mod or the code that causes it.
 */
public final class StallWatch {
   private static volatile Thread game;
   private static volatile long lastTick;
   private static volatile long lastFrame;
   private static volatile String sample;
   private static volatile String sample2;
   private static long loggedSlow;

   private StallWatch() {
   }

   /** Every client tick, on the game thread. */
   public static void alive() {
      if (game == null) {
         game = Thread.currentThread();
      }

      lastTick = System.currentTimeMillis();
   }

   /** Every rendered frame, on the game thread: a frame over 200 ms is logged with where the game thread was during it. */
   public static void frame() {
      if (!ON) {
         return;
      }

      long now = System.currentTimeMillis();
      long dt = lastFrame == 0L ? 0L : now - lastFrame;
      lastFrame = now;
      String a = sample;
      String b = sample2;
      sample = null;
      sample2 = null;
      if (dt >= 200L && dt < 1500L && a != null && now - loggedSlow > 1000L) {
         loggedSlow = now;
         AstraClient.LOGGER.warn("Slow frame: {} ms. The game thread was at:{}{}", dt, a, b != null && !b.equals(a) ? "\n  ...and later at:" + b : "");
      }
   }

   private static String top(Thread g) {
      StringBuilder sb = new StringBuilder();
      int n = 0;
      for (StackTraceElement e : g.getStackTrace()) {
         sb.append("\n    at ").append(e);
         if (++n >= 16) {
            break;
         }
      }

      return sb.toString();
   }

   /** Only on when asked for (-Dastra.lagLog=true): the log lines worried players and reading the stack costs a little. */
   private static final boolean ON = Boolean.getBoolean("astra.lagLog");

   public static void start() {
      if (!ON) {
         return;
      }

      Thread t = new Thread(() -> {
         long reported = 0L;
         while (true) {
            try {
               Thread.sleep(100L);
            } catch (InterruptedException e) {
               return;
            }

            Thread g = game;
            long frameGap = System.currentTimeMillis() - lastFrame;
            if (g != null && lastFrame != 0L && frameGap >= 200L && frameGap < 1500L) {
               if (sample == null) {
                  sample = top(g);
               } else {
                  sample2 = top(g);
               }
            }

            long since = System.currentTimeMillis() - lastTick;
            if (g == null || since < 1500L) {
               reported = 0L;
               continue;
            }

            // Once when it starts and once more if it still hangs.
            if (reported == 0L || reported < 4000L && since >= 4000L) {
               reported = since;
               StringBuilder sb = new StringBuilder();
               for (StackTraceElement e : g.getStackTrace()) {
                  sb.append("\n    at ").append(e);
               }

               AstraClient.LOGGER.warn("Game frozen for {} ms, the game thread is at:{}", since, sb);
            }
         }
      }, "Astra stall watch");
      t.setDaemon(true);
      t.start();
   }
}
