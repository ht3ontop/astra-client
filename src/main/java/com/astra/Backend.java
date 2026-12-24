package com.astra;

/** Where cosmetics, badges, news and shared looks live. Empty turns every online feature off. */
public final class Backend {
   /** Astra's server: the new one first, the old addresses after it (an address where nothing answers is skipped). */
   private static final String[] HOSTS = {
      "cybrancee-game-eu-78.cybrancee.com:50013",
      "89-167-106-73.nip.io:10004",
      "astra-client.duckdns.org:10004",
      "static.88-198-11-137.clients.your-server.de:10004",
   };
   public static final String URL = System.getProperty("astra.backend", "http://" + host()).replaceAll("/+$", "");

   private Backend() {
   }

   /** The first address where the server answers on its port (1.5 s each); the first one if none does. */
   private static String host() {
      for (String h : HOSTS) {
         try (java.net.Socket sock = new java.net.Socket()) {
            int colon = h.lastIndexOf(':');
            sock.connect(new java.net.InetSocketAddress(h.substring(0, colon), Integer.parseInt(h.substring(colon + 1))), 1500);
            return h;
         } catch (Exception ignored) {
         }
      }

      AstraClient.LOGGER.info("No Astra server answered, using {}", HOSTS[0]);
      return HOSTS[0];
   }
}
