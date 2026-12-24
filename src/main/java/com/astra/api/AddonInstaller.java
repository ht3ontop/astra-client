package com.astra.api;

import com.astra.AstraClient;
import com.astra.Shop;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/**
 * Add-ons the Astra server gives to an account (staff tools: the server decides by the account's role, checked
 * against the install's secret). Each add-on is a normal mod jar: Astra downloads it from the Astra server, checks
 * its SHA-256 and the Astra release signature (Ed25519, public key below), puts it in the mods folder and says so in
 * the game; it starts with the next launch. An add-on that is already there and up to date is left alone.
 */
public final class AddonInstaller {
   /** Public half of the key Astra releases are signed with (the private half never leaves the release PC). */
   private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEAhjYqrb/rU7VwsTkOfM5hWBNugatEOf4bnW5NSUehdFE=";
   private static volatile boolean checked;

   private AddonInstaller() {
   }

   /** Once per game start, after the account's roles are known. */
   public static void check() {
      if (checked) {
         return;
      }

      checked = true;
      JsonObject b = new JsonObject();
      b.addProperty("mc", net.minecraft.SharedConstants.getCurrentVersion().name());
      Shop.call("/api/addons", b).thenAccept(o -> {
         JsonArray list = o.has("addons") && o.get("addons").isJsonArray() ? o.getAsJsonArray("addons") : new JsonArray();
         for (JsonElement el : list) {
            try {
               offer(el.getAsJsonObject());
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Astra add-on check failed: {}", e.toString());
            }
         }
      }).exceptionally(e -> {
         AstraClient.LOGGER.info("Astra add-on check: {}", e.toString());
         return null;
      });
   }

   private static void offer(JsonObject a) throws Exception {
      String id = a.get("id").getAsString();
      String version = a.get("version").getAsString();
      String sha = a.get("sha256").getAsString().toLowerCase(java.util.Locale.ROOT);
      if (!id.matches("[a-z0-9_-]{2,40}") || !sha.matches("[0-9a-f]{64}")) {
         return;
      }

      var have = FabricLoader.getInstance().getModContainer(id);
      if (have.isPresent() && have.get().getMetadata().getVersion().getFriendlyString().equals(version)) {
         return;
      }

      Path mods = FabricLoader.getInstance().getGameDir().resolve("mods");
      String file = id + "-" + version.replaceAll("[^0-9A-Za-z.+_-]", "") + ".jar";
      Path target = mods.resolve(file);
      if (Files.isRegularFile(target) && sha.equals(sha256(Files.readAllBytes(target)))) {
         return; // already downloaded, starts with the next launch
      }

      JsonObject b = new JsonObject();
      b.addProperty("id", id);
      b.addProperty("mc", net.minecraft.SharedConstants.getCurrentVersion().name());
      JsonObject got = Shop.call("/api/addons/get", b).join();
      byte[] jar = Base64.getDecoder().decode(got.get("data").getAsString());
      // the file must be exactly the one the release PC signed
      if (!sha.equals(sha256(jar)) || !sha.equals(got.get("sha256").getAsString().toLowerCase(java.util.Locale.ROOT))) {
         AstraClient.LOGGER.warn("Astra add-on {}: download didn't match its checksum, not installed", id);
         return;
      }

      byte[] sig = Base64.getDecoder().decode(a.get("signature").getAsString());
      if (!signed(id, version, sha, sig)) {
         AstraClient.LOGGER.warn("Astra add-on {}: signature is not Astra's, not installed", id);
         return;
      }

      Files.createDirectories(mods);
      Path tmp = mods.resolve(file + ".part");
      Files.write(tmp, jar);
      if (have.isPresent()) {
         // the running one can't be replaced now: it is swapped when the game closes
         Path old = have.get().getOrigin().getPaths().stream().findFirst().orElse(null);
         Path pending = mods.resolve(file + ".update");
         Files.move(tmp, pending, StandardCopyOption.REPLACE_EXISTING);
         swapOnExit(old, pending, target);
      } else {
         Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
      }

      String name = a.has("name") ? a.get("name").getAsString() : id;
      AstraClient.LOGGER.info("Astra add-on installed: {} {} -> {}", id, version, target);
      Minecraft.getInstance().execute(() -> com.astra.Social.toast("Add-on " + (have.isPresent() ? "updated" : "installed") + ": " + name,
         "Your account gets it from Astra. Restart Minecraft to use it."));
   }

   /** The release PC signs "id|version|sha256" with its Ed25519 key. */
   static boolean signed(String id, String version, String sha, byte[] sig) {
      try {
         PublicKey key = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY)));
         Signature v = Signature.getInstance("Ed25519");
         v.initVerify(key);
         v.update((id + "|" + version + "|" + sha).getBytes(StandardCharsets.UTF_8));
         return v.verify(sig);
      } catch (Exception e) {
         return false;
      }
   }

   private static String sha256(byte[] data) throws Exception {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
   }

   private static void swapOnExit(Path current, Path pending, Path target) {
      Runtime.getRuntime().addShutdownHook(new Thread(() -> {
         try {
            if (System.getProperty("os.name", "").toLowerCase().contains("win") && current != null) {
               String script = "@echo off\r\nfor /l %%i in (1,1,40) do (if exist \"" + current + "\" (del /f /q \"" + current
                  + "\" >nul 2>&1 & ping -n 2 127.0.0.1 >nul))\r\nif not exist \"" + current + "\" move /y \"" + pending + "\" \"" + target
                  + "\" >nul\r\ndel \"%~f0\"\r\n";
               Path bat = Files.createTempFile("astra-addon", ".cmd");
               Files.writeString(bat, script, java.nio.charset.Charset.defaultCharset());
               new ProcessBuilder("cmd", "/c", bat.toString()).start();
            } else {
               if (current != null) {
                  Files.deleteIfExists(current);
               }

               Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't update the add-on: {}", e.toString());
         }
      }, "Astra add-on update"));
   }
}
