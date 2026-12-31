package com.astra;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Checks that an update jar is exactly the one the release PC signed, before the updater keeps it.
 * The release PC signs "astra-release-v1|file|version|sha256" with its own Ed25519 release key (a different key
 * from the add-on key): the SHA-256 ties the signature to every byte of the jar, the file name ties it to the
 * Minecraft version (astra-X+mc26.2.jar) and the version stops an older signed jar from being passed off as a newer one.
 * Plain Java (no Minecraft classes), so it can be checked on its own.
 */
public final class UpdateSignature {
   /** Public half of the release key (deploy/release_signing_key.pem on the release PC; the private half never leaves it). */
   public static final String RELEASE_KEY = "MCowBQYDK2VwAyEAjO4bprkIGH9aW0rmCbFVfBlqQcbbMfAQAHrwT/4P6nE=";
   private static final Pattern SHA = Pattern.compile("[0-9a-f]{64}");

   private UpdateSignature() {
   }

   /** What the release PC signs for one jar. */
   public static String statement(String file, String version, String sha256) {
      return "astra-release-v1|" + file + "|" + version + "|" + sha256;
   }

   /** Null when the jar checks out with the release key, otherwise why not. */
   public static String check(Path jar, String file, String version, String sigBase64, String expectedSha) {
      return check(jar, file, version, sigBase64, expectedSha, RELEASE_KEY);
   }

   /** Null when the jar checks out with the given public key (X.509, base64), otherwise why not. */
   public static String check(Path jar, String file, String version, String sigBase64, String expectedSha, String publicKey) {
      if (sigBase64 == null || sigBase64.isBlank()) {
         return "no signature";
      }

      if (file == null || version == null || !version.matches("[0-9.]{3,20}")
         || !file.matches("(?:astra|medc)-" + Pattern.quote(version) + "(?:\\+mc[0-9.]{3,12})?\\.jar")) {
         return "file name doesn't fit the version";
      }

      if (jar == null || !Files.isRegularFile(jar) || !jar.getFileName().toString().startsWith(file)) {
         return "no file";
      }

      try {
         String sha = sha256(jar);
         if (expectedSha != null && !expectedSha.isBlank() && !sha.equals(expectedSha.trim().toLowerCase(Locale.ROOT))) {
            return "checksum doesn't match";
         }

         byte[] sig = Base64.getDecoder().decode(sigBase64.trim());
         PublicKey key = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(publicKey)));
         Signature v = Signature.getInstance("Ed25519");
         v.initVerify(key);
         v.update(statement(file, version, sha).getBytes(StandardCharsets.UTF_8));
         return v.verify(sig) ? null : "signature is not Astra's";
      } catch (Exception e) {
         return "signature check failed (" + e.getClass().getSimpleName() + ")";
      }
   }

   public static boolean validSha(String s) {
      return s != null && SHA.matcher(s).matches();
   }

   public static String sha256(Path file) throws Exception {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      try (InputStream in = Files.newInputStream(file)) {
         byte[] buf = new byte[65536];
         int n;
         while ((n = in.read(buf)) > 0) {
            md.update(buf, 0, n);
         }
      }

      return HexFormat.of().formatHex(md.digest());
   }
}
