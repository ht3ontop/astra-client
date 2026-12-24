package com.astra;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Keeps the account switcher's sign-in tokens unreadable for other Windows users and other PCs: they are locked
 * with Windows' own data protection for the current user (DPAPI, the same thing browsers use for saved logins)
 * before they go into config/astra/accounts.json. Only used when an account from the switcher is saved or
 * switched to, never at game start. Other systems have no DPAPI: there the file keeps them as before.
 */
final class SealedTokens {
   private SealedTokens() {
   }

   static boolean available() {
      return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).startsWith("windows");
   }

   /** The token locked for this Windows user (Base64), or null when that isn't possible here. */
   static String seal(String plain) {
      if (plain == null || !available()) {
         return null;
      }

      try {
         byte[] sealed = com.sun.jna.platform.win32.Crypt32Util.cryptProtectData(plain.getBytes(StandardCharsets.UTF_8));
         return Base64.getEncoder().encodeToString(sealed);
      } catch (Throwable e) {
         AstraClient.LOGGER.warn("Couldn't protect the saved sign-in: {}", e.getClass().getSimpleName());
         return null;
      }
   }

   /** The token again, or null when it can't be opened (another Windows user / another PC). */
   static String open(String sealed) {
      if (sealed == null || !available()) {
         return null;
      }

      try {
         byte[] plain = com.sun.jna.platform.win32.Crypt32Util.cryptUnprotectData(Base64.getDecoder().decode(sealed));
         return new String(plain, StandardCharsets.UTF_8);
      } catch (Throwable e) {
         AstraClient.LOGGER.warn("Couldn't open a saved sign-in: {}", e.getClass().getSimpleName());
         return null;
      }
   }
}
