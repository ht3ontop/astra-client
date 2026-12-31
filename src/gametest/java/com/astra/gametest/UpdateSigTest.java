package com.astra.gametest;

import com.astra.UpdateSignature;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * ASTRA_ONLY=updsig: the auto-updater's release signature check (UpdateSignature) with a throw-away key:
 * a correctly signed jar passes, a changed jar / missing signature / wrong name / wrong version / wrong checksum /
 * other key fail, the real release key is a valid Ed25519 key. Plain Java, so it also runs without the game:
 * java -cp build/classes/java/main;build/classes/java/gametest com.astra.gametest.UpdateSigTest [fixture dir from tools/test_release_signing.py]
 */
public final class UpdateSigTest {
   private UpdateSigTest() {
   }

   /** Every failed check (empty = all passed). A fixture folder (jar + .sig + public.txt signed by deploy.py's code) is checked too. */
   public static List<String> run(Path fixture) throws Exception {
      List<String> fails = new ArrayList<>();
      Path dir = Files.createTempDirectory("astra-updsig");
      try {
         KeyPairGenerator g = KeyPairGenerator.getInstance("Ed25519");
         KeyPair kp = g.generateKeyPair();
         KeyPair other = g.generateKeyPair();
         String pub = Base64.getEncoder().encodeToString(kp.getPublic().getEncoded());
         String file = "astra-9.9.1+mc26.2.jar";
         Path jar = dir.resolve(file + ".part");
         byte[] bytes = new byte[4096];
         new java.util.Random(7).nextBytes(bytes);
         Files.write(jar, bytes);
         String sha = UpdateSignature.sha256(jar);
         String sig = sign(kp, UpdateSignature.statement(file, "9.9.1", sha));

         expect(fails, "signed jar passes", UpdateSignature.check(jar, file, "9.9.1", sig, null, pub), true);
         expect(fails, "signed jar passes with its sha256", UpdateSignature.check(jar, file, "9.9.1", sig, sha, pub), true);
         expect(fails, "missing signature fails", UpdateSignature.check(jar, file, "9.9.1", null, null, pub), false);
         expect(fails, "empty signature fails", UpdateSignature.check(jar, file, "9.9.1", "", null, pub), false);
         expect(fails, "garbage signature fails", UpdateSignature.check(jar, file, "9.9.1", "AAAA", null, pub), false);
         expect(fails, "wrong sha256 fails", UpdateSignature.check(jar, file, "9.9.1", sig, "0".repeat(64), pub), false);
         expect(fails, "other key fails", UpdateSignature.check(jar, file, "9.9.1", sign(other, UpdateSignature.statement(file, "9.9.1", sha)), null, pub), false);
         expect(fails, "release key rejects a test-key signature", UpdateSignature.check(jar, file, "9.9.1", sig, null), false);
         expect(fails, "wrong version fails", UpdateSignature.check(jar, file, "9.9.2", sig, null, pub), false);
         Path renamed = dir.resolve("astra-9.9.1.jar.part");
         Files.copy(jar, renamed);
         expect(fails, "same jar under another Minecraft version's name fails", UpdateSignature.check(renamed, "astra-9.9.1.jar", "9.9.1", sig, null, pub), false);
         expect(fails, "name not fitting the version fails", UpdateSignature.check(jar, "astra-9.9.3+mc26.2.jar", "9.9.3", sig, null, pub), false);
         bytes[100] ^= 1;
         Files.write(jar, bytes);
         expect(fails, "tampered jar (1 bit) fails", UpdateSignature.check(jar, file, "9.9.1", sig, null, pub), false);
         Files.write(jar, java.util.Arrays.copyOf(bytes, bytes.length + 1));
         expect(fails, "tampered jar (1 byte longer) fails", UpdateSignature.check(jar, file, "9.9.1", sig, null, pub), false);
         expect(fails, "missing jar fails", UpdateSignature.check(dir.resolve("nothing.jar"), file, "9.9.1", sig, null, pub), false);
         try {
            java.security.KeyFactory.getInstance("Ed25519").generatePublic(new java.security.spec.X509EncodedKeySpec(Base64.getDecoder().decode(UpdateSignature.RELEASE_KEY)));
         } catch (Exception e) {
            fails.add("release public key is not a valid Ed25519 key: " + e);
         }

         if (fixture != null && Files.isDirectory(fixture)) {
            // signed by deploy.py sign_release (Python) with a throw-away key: Java must accept exactly that
            String fpub = Files.readString(fixture.resolve("public.txt")).trim();
            String fsig = Files.readString(fixture.resolve("astra-9.9.1.jar.sig")).trim();
            Path fjar = dir.resolve("astra-9.9.1.jar");
            Files.copy(fixture.resolve("astra-9.9.1.jar"), fjar);
            expect(fails, "deploy.py-signed jar passes", UpdateSignature.check(fjar, "astra-9.9.1.jar", "9.9.1", fsig, null, fpub), true);
            Files.write(fjar, "x".getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.APPEND);
            expect(fails, "deploy.py-signed jar, changed, fails", UpdateSignature.check(fjar, "astra-9.9.1.jar", "9.9.1", fsig, null, fpub), false);
         }
      } finally {
         try (var s = Files.list(dir)) {
            for (Path p : (Iterable<Path>)s::iterator) {
               Files.deleteIfExists(p);
            }
         }

         Files.deleteIfExists(dir);
      }

      return fails;
   }

   private static String sign(KeyPair kp, String msg) throws Exception {
      Signature s = Signature.getInstance("Ed25519");
      s.initSign(kp.getPrivate());
      s.update(msg.getBytes(StandardCharsets.UTF_8));
      return Base64.getEncoder().encodeToString(s.sign());
   }

   private static void expect(List<String> fails, String name, String why, boolean pass) {
      boolean ok = pass == (why == null);
      System.out.println("[astra-test] updsig " + (ok ? "PASS " : "FAIL ") + name + (why != null ? " (" + why + ")" : ""));
      if (!ok) {
         fails.add(name);
      }
   }

   public static void main(String[] args) throws Exception {
      List<String> fails = run(args.length > 0 ? Path.of(args[0]) : null);
      System.out.println(fails.isEmpty() ? "ALL PASSED" : fails.size() + " FAILED: " + fails);
      System.exit(fails.isEmpty() ? 0 : 1);
   }
}
