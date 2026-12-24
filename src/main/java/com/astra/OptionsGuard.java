package com.astra;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Keeps your video settings safe. Minecraft writes options.txt in place: if the game is closed or crashes right while
 * it saves, the file is left empty or cut off and the next start falls back to the default settings. Before Minecraft
 * reads anything (preLaunch), Astra puts the last good copy back in that case, and keeps a fresh copy otherwise.
 * The same for Sodium's video settings. Loads no Minecraft classes.
 */
public final class OptionsGuard {
   private OptionsGuard() {
   }

   public static void run(Path game, Path config) {
      // the test / dev game keeps its copy inside its own folder (never over your real settings)
      boolean dev = net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment();
      run(game, config, dev ? config.resolve("astra").resolve("options_backup_home") : Path.of(System.getProperty("user.home")).resolve(".astra").resolve("options_backup"));
   }

   public static void run(Path game, Path config, Path home) {
      Path keep = config.resolve("astra").resolve("options_backup");
      Path options = game.resolve("options.txt");
      // A new instance (or a fresh options file): your last video settings and keys from any Astra install
      fillMissing(options, keep.resolve("options.txt"), home.resolve("options.txt"));
      fillMissing(config.resolve("sodium-options.json"), keep.resolve("sodium-options.json"), home.resolve("sodium-options.json"));
      // Astra taken out and put back: Minecraft dropped Astra's key bindings meanwhile - they come back
      restoreAstraKeys(options, keep.resolve("options.txt"));
      guard(options, keep.resolve("options.txt"), "renderDistance:", 40);
      guard(config.resolve("sodium-options.json"), keep.resolve("sodium-options.json"), "\"quality\"", 3);
      // and a copy outside the instance, so even a new instance gets them
      copyIfHealthy(options, home.resolve("options.txt"), "renderDistance:", 40);
      copyIfHealthy(config.resolve("sodium-options.json"), home.resolve("sodium-options.json"), "\"quality\"", 3);
   }

   private static void fillMissing(Path live, Path... from) {
      try {
         if (Files.exists(live)) {
            return;
         }
         for (Path f : from) {
            if (Files.isRegularFile(f) && Files.size(f) > 20) {
               Files.createDirectories(live.toAbsolutePath().getParent());
               Files.copy(f, live);
               System.out.println("[astra] " + live.getFileName() + " was missing - took your last settings");
               return;
            }
         }
      } catch (Exception e) {
         System.out.println("[astra] settings backup: " + e);
      }
   }

   private static void copyIfHealthy(Path live, Path to, String mustHave, int minLines) {
      try {
         if (healthy(live, mustHave, minLines)) {
            Files.createDirectories(to.getParent());
            Files.copy(live, to, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (Exception e) {
         System.out.println("[astra] settings backup: " + e);
      }
   }

   /** Lines "key_key.astra.*" that are in the backup but not in options.txt any more are put back. */
   static void restoreAstraKeys(Path live, Path copy) {
      try {
         if (!Files.isRegularFile(live) || !Files.isRegularFile(copy)) {
            return;
         }
         java.nio.charset.Charset cs = java.nio.charset.StandardCharsets.UTF_8;
         java.util.List<String> now = new java.util.ArrayList<>(Files.readAllLines(live, cs));
         java.util.Set<String> have = new java.util.HashSet<>();
         for (String l : now) {
            int i = l.indexOf(':');
            if (i > 0) {
               have.add(l.substring(0, i));
            }
         }
         int added = 0;
         for (String l : Files.readAllLines(copy, cs)) {
            int i = l.indexOf(':');
            if (i > 0 && l.startsWith("key_key.astra.") && !have.contains(l.substring(0, i))) {
               now.add(l);
               added++;
            }
         }
         if (added > 0) {
            Files.write(live, now, cs);
            System.out.println("[astra] put back " + added + " Astra key bindings");
         }
      } catch (Exception e) {
         System.out.println("[astra] settings backup: " + e);
      }
   }

   private static void guard(Path live, Path copy, String mustHave, int minLines) {
      try {
         boolean healthy = healthy(live, mustHave, minLines);
         if (healthy) {
            Files.createDirectories(copy.getParent());
            Files.copy(live, copy, StandardCopyOption.REPLACE_EXISTING);
         } else if (Files.isRegularFile(copy) && healthy(copy, mustHave, minLines)) {
            if (Files.exists(live)) {
               Files.copy(live, live.resolveSibling(live.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            }

            Files.copy(copy, live, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("[astra] " + live.getFileName() + " was empty or cut off (game closed while saving?) - put your last settings back");
         }
      } catch (Exception e) {
         System.out.println("[astra] settings backup: " + e);
      }
   }

   private static boolean healthy(Path p, String mustHave, int minLines) {
      try {
         if (!Files.isRegularFile(p) || Files.size(p) < 20) {
            return false;
         }

         String s = new String(Files.readAllBytes(p), java.nio.charset.StandardCharsets.ISO_8859_1);
         return s.contains(mustHave) && s.lines().count() >= minLines;
      } catch (Exception e) {
         return false;
      }
   }
}
