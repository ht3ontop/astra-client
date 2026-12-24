package com.astra;

/** Where cosmetics, badges, news and shared looks live. Empty turns every online feature off. */
public final class Backend {
   /** Astra's server (Cybrancee). The addresses of earlier servers are gone: nothing answers there any more. */
   private static final String HOST = "cybrancee-game-eu-78.cybrancee.com:50013";
   public static final String URL = System.getProperty("astra.backend", "http://" + HOST).replaceAll("/+$", "");

   private Backend() {
   }
}
