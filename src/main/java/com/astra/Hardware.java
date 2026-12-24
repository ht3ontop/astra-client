package com.astra;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * A hash of this computer's id (Windows MachineGuid / Linux machine-id). Only the hash ever leaves the PC, and only
 * for the owner's account (admin binding, see {@link Vip#refresh}); nobody else's game ever reads it.
 */
public final class Hardware {
   private static volatile String id;
   /** The owner's Minecraft account: the backend binds its admin rights to one PC, so only it ever needs {@link #id()}. */
   public static final java.util.UUID OWNER_ACCOUNT = java.util.UUID.fromString("03e70bfe-2454-4a81-bab8-3b78efde6105");

   private Hardware() {
   }

   public static String id() {
      String v = id;
      if (v == null) {
         id = v = compute();
      }

      return v;
   }

   interface Advapi32 extends com.sun.jna.Library {
      int RegGetValueW(com.sun.jna.Pointer key, com.sun.jna.WString subKey, com.sun.jna.WString value, int flags, com.sun.jna.ptr.IntByReference type, char[] data, com.sun.jna.ptr.IntByReference size);
   }

   /** HKLM\SOFTWARE\Microsoft\Cryptography\MachineGuid, read with the normal Windows registry function (JNA, no reg.exe). */
   private static String machineGuid() {
      Advapi32 api = com.sun.jna.Native.load("advapi32", Advapi32.class);
      // HKEY_LOCAL_MACHINE; RRF_RT_REG_SZ | RRF_SUBKEY_WOW6464KEY (the 64-bit view, also from a 32-bit Java)
      com.sun.jna.Pointer hklm = new com.sun.jna.Pointer(0xFFFFFFFF80000002L);
      char[] buf = new char[128];
      com.sun.jna.ptr.IntByReference size = new com.sun.jna.ptr.IntByReference(buf.length * 2);
      int err = api.RegGetValueW(hklm, new com.sun.jna.WString("SOFTWARE\\Microsoft\\Cryptography"), new com.sun.jna.WString("MachineGuid"), 0x00010002, null, buf, size);
      if (err != 0) {
         return null;
      }

      int len = Math.max(0, size.getValue() / 2 - 1);
      return new String(buf, 0, Math.min(len, buf.length)).trim();
   }

   private static String compute() {
      String raw = null;
      try {
         if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            raw = machineGuid();
         } else {
            for (String f : new String[]{"/etc/machine-id", "/var/lib/dbus/machine-id"}) {
               if (Files.isRegularFile(Path.of(f))) {
                  raw = Files.readString(Path.of(f)).trim();
                  break;
               }
            }
         }
      } catch (Throwable e) {
         AstraClient.LOGGER.debug("No hardware id: {}", e.toString());
      }

      if (raw == null || raw.isBlank()) {
         return "";
      }

      try {
         byte[] h = MessageDigest.getInstance("SHA-256").digest(("astra-hw|" + raw.trim().toLowerCase()).getBytes(StandardCharsets.UTF_8));
         return HexFormat.of().formatHex(h);
      } catch (Exception e) {
         return "";
      }
   }
}
