package com.astra.gui;

import java.time.LocalDate;
import java.util.Map;

/**
 * Modules that are new: a small "NEW" tag and pinned on top - for two weeks after they came out, even when you have
 * already opened or used them.
 */
public final class NewModules {
   private static final int DAYS = 14;
   /**
    * Cleared in 2.0.59: everything up to then counts as known. Add a line here (name, date) for each
    * module that comes out from now on.
    */
   private static final Map<String, LocalDate> ADDED = Map.ofEntries(
      Map.entry("Stun Slam Streak", LocalDate.of(2026, 12, 26))
   );


   private NewModules() {
   }

   public static boolean isNew(String name) {
      LocalDate added = ADDED.get(name);
      return added != null && LocalDate.now().isBefore(added.plusDays(DAYS));
   }

   /** Opening a module no longer ends its NEW tag (kept so callers stay simple). */
   public static void markSeen(String name) {
   }
}
