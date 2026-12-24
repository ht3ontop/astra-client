package com.astra.carpet;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

/**
 * Carpet PVP inside Astra (MIT, gnembon, TheobaldTheBird, HerobaneNair; licence in
 * resources/licenses/carpet-pvp-MIT.txt): /player, /playerspawn and /carpet for its rules, in every
 * singleplayer world (and LAN). Turned off when the real Carpet mod is installed, so they don't clash.
 */
public final class CarpetPvp {
   private CarpetPvp() {
   }

   /** The real Carpet, Carpet PVP or HeroBot is installed: it brings all of this itself (Astra's Carpet mixins are off then). */
   public static boolean carpetInstalled() {
      return com.astra.AstraMixinPlugin.otherCarpet();
   }

   public static boolean on() {
      return !carpetInstalled();
   }

   public static void register() {
      CarpetRules.load();
      if (carpetInstalled()) {
         return;
      }

      CommandRegistrationCallback.EVENT.register((dispatcher, ctx, env) -> {
         PlayerCommand.register(dispatcher, ctx);
         PlayerSpawnCommand.register(dispatcher, ctx);
         CarpetRules.register(dispatcher);
      });
   }
}
