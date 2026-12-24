package com.astra;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Astra 1.40 renamed everything from "medc" to "astra". At the first start of 1.40 the old settings move
 * over before anything reads them: config/medc -> config/astra, config/medc*.json -> astra*.json,
 * resourcepacks/medc -> resourcepacks/astra (and its entry in options.txt), the key bindings in
 * options.txt and the shared folder ~/.medc -> ~/.astra. Runs first (preLaunch), loads no Minecraft classes.
 */
public final class Migration implements PreLaunchEntrypoint {
   @Override
   public void onPreLaunch() {
      OptionsGuard.run(FabricLoader.getInstance().getGameDir(), FabricLoader.getInstance().getConfigDir());
      try {
         run(FabricLoader.getInstance().getConfigDir(), FabricLoader.getInstance().getGameDir(), Path.of(System.getProperty("user.home")));
      } catch (Exception e) {
         System.out.println("[astra] migration from medc failed: " + e);
      }
   }

   /** Moves everything over (only what isn't there yet under the new name). */
   public static void run(Path config, Path game, Path home) throws IOException {
      int moved = 0;
      // config/medc -> config/astra
      moved += move(config.resolve("medc"), config.resolve("astra"));
      // config/medc.json, config/medc_effects.json ... -> astra*
      if (Files.isDirectory(config)) {
         try (DirectoryStream<Path> files = Files.newDirectoryStream(config, "medc*")) {
            for (Path f : files) {
               if (Files.isRegularFile(f)) {
                  moved += move(f, f.resolveSibling("astra" + f.getFileName().toString().substring(4)));
               }
            }
         }
      }

      // Astra's own resource pack folder
      Path pack = game.resolve("resourcepacks").resolve("astra");
      int packMoved = move(game.resolve("resourcepacks").resolve("medc"), pack);
      moved += packMoved;
      if (packMoved > 0) {
         // Inside the pack: its own namespace folder and the "medc:" names in its models / item files.
         move(pack.resolve("assets").resolve("medc"), pack.resolve("assets").resolve("astra"));
         fixIds(pack.resolve("assets"));
      }
      // shared settings folder across instances
      moved += move(home.resolve(".medc"), home.resolve(".astra"));
      // options.txt: the pack entry and the key bindings
      Path options = game.resolve("options.txt");
      if (Files.isRegularFile(options)) {
         String s = Files.readString(options, StandardCharsets.UTF_8);
         String n = s.replace("\"file/medc\"", "\"file/astra\"").replace("key_key.medc.", "key_key.astra.");
         if (!n.equals(s)) {
            com.astra.AtomicIo.writeString(options, n, StandardCharsets.UTF_8);
            moved++;
         }
      }

      // Saved values that name Astra's own textures ("medc:...") inside the moved settings.
      if (moved > 0) {
         fixIds(config.resolve("astra"));
         try (DirectoryStream<Path> files = Files.newDirectoryStream(config, "astra*.json")) {
            for (Path f : files) {
               fixIds(f);
            }
         }

         System.out.println("[astra] moved " + moved + " old medc settings over to Astra");
      }
   }

   private static int move(Path from, Path to) throws IOException {
      if (!Files.exists(from) || Files.exists(to)) {
         return 0;
      }

      try {
         Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);
      } catch (IOException e) {
         Files.move(from, to);
      }

      return 1;
   }

   private static void fixIds(Path p) throws IOException {
      if (!Files.exists(p)) {
         return;
      }

      if (Files.isDirectory(p)) {
         try (Stream<Path> all = Files.walk(p)) {
            for (Path f : (Iterable<Path>)all.filter(x -> x.toString().endsWith(".json") && Files.isRegularFile(x))::iterator) {
               fixIds(f);
            }
         }

         return;
      }

      String s = Files.readString(p, StandardCharsets.UTF_8);
      String n = s.replace("\"medc:", "\"astra:").replace("\"theme\": \"medc\"", "\"theme\": \"astra\"").replace("\"theme\":\"medc\"", "\"theme\":\"astra\"");
      if (!n.equals(s)) {
         com.astra.AtomicIo.writeString(p, n, StandardCharsets.UTF_8);
      }
   }
}
