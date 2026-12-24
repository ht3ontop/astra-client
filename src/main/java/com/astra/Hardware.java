package com.astra;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

/** A hash of this computer's id (Windows MachineGuid / Linux machine-id). Only the hash ever leaves the PC. */
public final class Hardware {
   private static volatile String id;

   private Hardware() {
   }

   public static String id() {
      String v = id;
      if (v == null) {
         id = v = compute();
      }

      return v;
   }

   private static String compute() {
      String raw = null;
      try {
         if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
            Process p = new ProcessBuilder("reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid").redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            p.waitFor(5, TimeUnit.SECONDS);
            for (String line : out.split("\\R")) {
               if (line.contains("MachineGuid")) {
                  String[] parts = line.trim().split("\\s+");
                  raw = parts[parts.length - 1];
               }
            }
         } else {
            for (String f : new String[]{"/etc/machine-id", "/var/lib/dbus/machine-id"}) {
               if (Files.isRegularFile(Path.of(f))) {
                  raw = Files.readString(Path.of(f)).trim();
                  break;
               }
            }
         }
      } catch (Exception e) {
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
