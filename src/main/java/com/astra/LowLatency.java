package com.astra;

/**
 * Performance › Low Input Delay: Sodium lets the CPU get up to N frames ahead of the screen (its
 * "CPU render-ahead limit", 3 by default, up to 9). Every queued frame is input delay you feel on
 * the mouse. On, Astra keeps it at 1 — set live through Sodium's own options, so it works at once.
 * Without Sodium there is no such queue and nothing to do.
 */
public final class LowLatency {
   private static final String SODIUM = "net.caffeinemc.mods.sodium.client.SodiumClientMod";
   private static final int LOW = 1;
   private static final int SODIUM_DEFAULT = 3;

   private LowLatency() {
   }

   /** Sodium's current limit, or -1 without Sodium. */
   public static int renderAhead() {
      try {
         Object advanced = advanced();
         return advanced == null ? -1 : advanced.getClass().getField("cpuRenderAheadLimit").getInt(advanced);
      } catch (Throwable e) {
         return -1;
      }
   }

   /** Astra no longer changes Sodium's own settings (players found it caused lag and crashes): does nothing. */
   public static void apply() {
   }

   private static Object advanced() throws Exception {
      if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sodium")) {
         return null;
      }

      Object options = Class.forName(SODIUM).getMethod("options").invoke(null);
      return options == null ? null : options.getClass().getField("advanced").get(options);
   }
}
