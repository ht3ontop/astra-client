package com.astra;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Log Cleaner: at start, old packed game logs (logs/*.log.gz) older than the set number of days are
 * deleted in the background. latest.log, debug logs and crash reports are never touched.
 */
public final class LogCleaner {
   private static volatile int lastDeleted = -1;

   private LogCleaner() {
   }

   public static void start(Path gameDir) {
      if (!Effects.logCleaner) {
         return;
      }

      Thread t = new Thread(() -> lastDeleted = clean(gameDir.resolve("logs"), Effects.logCleanerDays), "Astra log cleaner");
      t.setDaemon(true);
      t.setPriority(Thread.MIN_PRIORITY);
      t.start();
   }

   /** Deletes old *.log.gz files in dir; returns how many. */
   public static int clean(Path dir, int days) {
      if (!Files.isDirectory(dir)) {
         return 0;
      }

      FileTime cut = FileTime.from(Instant.now().minus(Math.max(1, days), ChronoUnit.DAYS));
      int n = 0;
      try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "*.log.gz")) {
         for (Path f : files) {
            try {
               if (Files.isRegularFile(f) && Files.getLastModifiedTime(f).compareTo(cut) < 0) {
                  Files.delete(f);
                  n++;
               }
            } catch (IOException ignored) {
            }
         }
      } catch (IOException e) {
         AstraClient.LOGGER.warn("Log cleaner: {}", e.toString());
      }

      if (n > 0) {
         AstraClient.LOGGER.info("Log cleaner removed {} old log files", n);
      }

      return n;
   }

   public static int lastDeletedForTest() {
      return lastDeleted;
   }
}
