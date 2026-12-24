package com.astra;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.filter.AbstractFilter;

/**
 * Drops a few log lines that servers and the pack folder scan write thousands of times per session.
 * Every log line is a disk write on the game thread; when the disk (or a virus scanner) hangs for a
 * moment, the whole game freezes with it. Only these exact messages are dropped, nothing else.
 */
public final class LogQuiet {
   private static final String[] NOISE = {
      "Ignoring player info update for unknown player",
      "Found non-pack entry",
   };

   private LogQuiet() {
   }

   public static void install() {
      try {
         LoggerContext ctx = (LoggerContext)LogManager.getContext(false);
         ctx.getConfiguration().getRootLogger().addFilter(new AbstractFilter() {
            @Override
            public Result filter(LogEvent event) {
               if (event.getLevel().isMoreSpecificThan(Level.ERROR) || event.getMessage() == null) {
                  return Result.NEUTRAL;
               }

               String m = event.getMessage().getFormat();
               if (m != null) {
                  for (String n : NOISE) {
                     if (m.startsWith(n)) {
                        return Result.DENY;
                     }
                  }
               }

               return Result.NEUTRAL;
            }
         });
         ctx.updateLoggers();
      } catch (Throwable t) {
         AstraClient.LOGGER.debug("Log filter not installed: {}", t.toString());
      }
   }
}
