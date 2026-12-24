package com.astra;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Random Pause: on eu.applepvp.com (and only there) the pause menu opens at random times, every 30 s to 3 min.
 * A normal module, on by default, can be switched off. Never runs in singleplayer, on LAN or on any other server.
 */
public final class RandomPause {
   private static final long MIN_MS = 30_000L;
   private static final long MAX_MS = 180_000L;
   /** When the next pause is due; 0 = not on the server (timer off). */
   private static long next;

   private RandomPause() {
   }

   /** True only for eu.applepvp.com (any port, any case, optional trailing dot). */
   public static boolean isTarget(String address) {
      if (address == null) {
         return false;
      }

      String host = address.trim().toLowerCase(Locale.ROOT);
      int colon = host.lastIndexOf(':');
      if (colon > 0 && host.indexOf(':') == colon) {
         host = host.substring(0, colon);
      }

      if (host.endsWith(".")) {
         host = host.substring(0, host.length() - 1);
      }

      return host.equals("eu.applepvp.com");
   }

   /** On the right server right now: a multiplayer connection (not singleplayer, not LAN) to eu.applepvp.com. */
   public static boolean active(Minecraft mc) {
      if (!Effects.randomPause || mc.player == null || mc.getConnection() == null || mc.isLocalServer() || mc.hasSingleplayerServer()) {
         return false;
      }

      ServerData server = mc.getCurrentServer();
      return server != null && !server.isLan() && isTarget(server.ip);
   }

   public static void tick(Minecraft mc) {
      if (!active(mc)) {
         next = 0L;
         return;
      }

      long now = System.currentTimeMillis();
      if (next == 0L) {
         next = now + delay();
         return;
      }

      if (now < next) {
         return;
      }

      next = now + delay();
      if (mc.screen == null) {
         mc.pauseGame(false);
      }
   }

   private static long delay() {
      return ThreadLocalRandom.current().nextLong(MIN_MS, MAX_MS + 1);
   }

   /** Game test: force the next pause to be due now. */
   public static void dueNowForTest() {
      next = 1L;
   }
}
