package com.astra;

/** Style changes reload the packs; for a few seconds after Astra starts one the loading screen is not drawn. */
public final class QuietReload {
   private static volatile long until;
   /** Game test: Minecraft's own loading screen times, to compare. */
   public static boolean vanillaTimesForTest;

   private QuietReload() {
   }

   public static void begin() {
      until = System.currentTimeMillis() + 20000L;
   }

   /** The quiet reload is done: later reloads (F3+T, the pack screen) show normally again (a reload right after it still counts). */
   public static void end() {
      until = Math.min(until, System.currentTimeMillis() + 1500L);
   }

   public static boolean active() {
      return System.currentTimeMillis() < until;
   }
}
