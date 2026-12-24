package com.astra;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Writes log lines on a background thread. The game writes every chat line to latest.log right away; when the
 * disk is busy (another program, Windows, a big download) that write can take seconds and the whole game stands
 * still. Lines handed in here go out in the same order, just not on the game's own thread. When the disk is so
 * slow that thousands pile up, new ones are dropped instead of the game waiting.
 */
public final class AsyncLog {
   private static final BlockingQueue<Runnable> QUEUE = new ArrayBlockingQueue<>(4096);
   private static volatile Thread worker;

   private AsyncLog() {
   }

   public static void run(Runnable write) {
      ensureWorker();
      QUEUE.offer(write);
   }

   private static void ensureWorker() {
      if (worker != null) {
         return;
      }

      synchronized (AsyncLog.class) {
         if (worker == null) {
            Thread t = new Thread(() -> {
               while (true) {
                  try {
                     QUEUE.take().run();
                  } catch (InterruptedException e) {
                     return;
                  } catch (Throwable ignored) {
                     // a log line that can't be written is not worth anything else
                  }
               }
            }, "Astra log writer");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            t.start();
            worker = t;
         }
      }
   }
}
