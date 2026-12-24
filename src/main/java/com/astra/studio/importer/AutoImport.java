package com.astra.studio.importer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.StyleCatalog;
import com.astra.studio.StylesScreen;
import com.astra.studio.config.ModConfig;
import com.astra.studio.ui.Lang;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AutoImport {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final AtomicBoolean RUNNING = new AtomicBoolean();
   private static final Set<String> FAILED = new HashSet<>();
   private static final int RULES = 2;
   private static final Set<StyleCatalog.Category> NEW_IN_RULES_2 = Set.of(
      StyleCatalog.Category.TRIDENT, StyleCatalog.Category.BLOCKBREAK, StyleCatalog.Category.HUNGER
   );
   private static final String RULES_LINE = "#rules=";

   public static boolean running() {
      return RUNNING.get();
   }

   public static void run(Minecraft client) {
      if (ModConfig.get().autoImportPacks && RUNNING.compareAndSet(false, true)) {
         Thread t = new Thread(() -> {
            int styles = 0;

            try {
               styles = importNew();
            } catch (Exception var3) {
               LOGGER.warn("Auto-Import: {}", var3.toString());
            }

            int count = styles;
            client.execute(() -> {
               RUNNING.set(false);
               if (count > 0) {
                  finished(client, count);
               }
            });
         }, "Astra auto import");
         t.setDaemon(true);
         t.start();
      }
   }

   private static void finished(Minecraft client, int count) {
      client.getResourcePackRepository().reload();
      if (client.screen instanceof StylesScreen menu) {
         menu.onImportsChanged();
      }

      if (client.player != null) {
         Component text = Component.literal(
            Lang.t(
               count + " new style(s) from your resourcepacks folder",
               count + (count == 1 ? " neuer Style" : " neue Styles") + " aus deinem resourcepacks-Ordner"
            )
         );
         client.player.displayClientMessage(text, true);
      }
   }

   private static int importNew() throws IOException {
      Path dir = PackImporter.zipsDir();
      if (!Files.isDirectory(dir)) {
         return 0;
      } else {
         PackImporter.repairImports();
         Set<String> done = readDone();
         int rules = 1;

         for (String line : done) {
            if (line.startsWith("#rules=")) {
               try {
                  rules = Integer.parseInt(line.substring("#rules=".length()).trim());
               } catch (NumberFormatException var13) {
               }
            }
         }

         List<Path> zips;
         try (Stream<Path> s = Files.list(dir)) {
            zips = s.filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".zip")).sorted().toList();
         }

         int styles = 0;

         for (Path zip : zips) {
            String key = key(zip);
            boolean seen = done.contains(key);
            if ((!seen || rules < 2) && !FAILED.contains(key) && !forbidden(zip)) {
               try {
                  String name = name(zip);
                  List<PackImporter.Found> found = PackImporter.analyze(zip);
                  if (seen) {
                     found = found.stream().filter(f -> NEW_IN_RULES_2.contains(f.category())).toList();
                  }

                  found = PackImporter.withoutKnown(zip, name, found);
                  int added = found.isEmpty() ? 0 : PackImporter.importPack(zip, name, found).size();
                  styles += added;
                  done.add(key);
                  writeDone(done);
                  if (added > 0 || !seen) {
                     LOGGER.info("Auto-Import: {} -> {} Styles", name, added);
                  }
               } catch (Exception var15) {
                  FAILED.add(key);
                  LOGGER.warn("Auto-Import: {} ging nicht: {}", zip.getFileName(), var15.toString());
               }
            }
         }

         if (rules < 2) {
            done.removeIf(l -> l.startsWith("#rules="));
            done.add("#rules=2");
            writeDone(done);
         }

         return styles;
      }
   }

   private static boolean forbidden(Path zip) {
      String n = zip.getFileName().toString().toLowerCase(Locale.ROOT);
      return n.contains(new StringBuilder("ooluab").reverse().toString()) || n.contains("gilded") && n.contains("matralys");
   }

   private static String name(Path zip) {
      String n = zip.getFileName()
         .toString()
         .replaceAll("(?i)\\.zip$", "")
         .replaceAll("§.", "")
         .replaceAll("[_\\-]+", " ")
         .replaceAll("^[^\\p{L}\\p{N}]+", "")
         .replaceAll("\\s*\\(\\d+\\)$", "")
         .trim();
      if (n.isEmpty()) {
         return "Pack";
      } else {
         return n.length() > 32 ? n.substring(0, 32).trim() : n;
      }
   }

   private static String key(Path zip) throws IOException {
      return zip.getFileName() + "|" + Files.size(zip);
   }

   private static Path doneFile() {
      return FabricLoader.getInstance().getConfigDir().resolve("astrax").resolve("auto-import.txt");
   }

   private static Set<String> readDone() throws IOException {
      Path f = doneFile();
      return Files.isRegularFile(f) ? new HashSet<>(Files.readAllLines(f, StandardCharsets.UTF_8)) : new HashSet<>();
   }

   private static void writeDone(Set<String> done) throws IOException {
      StringBuilder sb = new StringBuilder();

      for (String line : new ArrayList<>(done)) {
         sb.append(line).append(System.lineSeparator());
      }

      ModConfig.writeSafely(doneFile(), sb.toString());
   }

   private AutoImport() {
   }
}
