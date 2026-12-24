package com.astra;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/**
 * Freeze watch: when the game stops ticking for 3 seconds while you are in a world, writes what the
 * game is busy with into the log (latest.log, "Astra freeze watch"), so a freeze can be traced to the
 * mod that causes it. Costs nothing while the game runs normally: one timestamp per tick.
 */
public final class FreezeWatch {
   private static volatile long lastTick;
   private static volatile boolean inWorld;
   private static Thread game;

   private FreezeWatch() {
   }

   public static void install() {
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (game == null) {
            game = Thread.currentThread();
         }

         lastTick = System.nanoTime();
         inWorld = mc.level != null && mc.getOverlay() == null;
      });
      Thread t = new Thread(FreezeWatch::watch, "Astra freeze watch");
      t.setDaemon(true);
      t.setPriority(Thread.MIN_PRIORITY);
      t.start();
   }

   private static void watch() {
      long reported = 0L;
      long shortAt = 0L;
      long shortTick = 0L;
      while (true) {
         try {
            Thread.sleep(250L);
         } catch (InterruptedException e) {
            return;
         }

         long last = lastTick;
         if (last == 0L || game == null || !inWorld) {
            continue;
         }

         long stuckMs = (System.nanoTime() - last) / 1_000_000L;
         // Short hitches (0.7 s and more) get one line with what the game was doing, at most once a minute.
         if (stuckMs >= 700L && stuckMs < 3000L && last != shortTick && System.currentTimeMillis() - shortAt > 60000L) {
            shortTick = last;
            shortAt = System.currentTimeMillis();
            StringBuilder sb = new StringBuilder();
            StackTraceElement[] st = game.getStackTrace();
            for (int i = 0; i < Math.min(30, st.length); i++) {
               sb.append("\n\tat ").append(st[i]);
            }

            AstraClient.LOGGER.info("Astra freeze watch: short hitch ({} ms). The game is busy with:{}", stuckMs, sb);
         }

         if (stuckMs < 3000L) {
            reported = 0L;
            continue;
         }

         // At most two reports per freeze (after 3 s and after 10 s).
         if (reported == 0L || reported < 10000L && stuckMs >= 10000L) {
            reported = stuckMs;
            StringBuilder sb = new StringBuilder();
            StackTraceElement[] st = game.getStackTrace();
            for (int i = 0; i < Math.min(40, st.length); i++) {
               sb.append("\n\tat ").append(st[i]);
            }

            AstraClient.LOGGER.warn("Astra freeze watch: the game has been stuck for {} s. It is busy with:{}", stuckMs / 1000L, sb);
         }
      }
   }
}
