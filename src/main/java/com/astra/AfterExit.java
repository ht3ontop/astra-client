package com.astra;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs {@link FileSwapper} after the game has closed, for file moves Windows refuses while the game still
 * has the files open (an update replacing the running jar, mods switched off before the game started).
 *
 * The helper is Astra's own class, started with the same Java the game runs on (javaw.exe from
 * java.home, so no console window); its command line lists exactly what it moves or deletes. On other
 * systems the files can be changed directly, so nothing is started there.
 */
public final class AfterExit {
   private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("Astra");

   private AfterExit() {
   }

   /** One step: {"move", from, to} or {"delete", file}. */
   public static void run(List<String[]> steps) throws Exception {
      if (steps.isEmpty()) {
         return;
      }

      Path home = Path.of(System.getProperty("java.home"));
      Path java = home.resolve("bin").resolve("javaw.exe");
      if (!Files.isRegularFile(java)) {
         java = home.resolve("bin").resolve("java.exe");
      }

      // a copy of the one helper class, so it doesn't keep the Astra jar itself open
      Path dir = Files.createTempDirectory("astra-swap");
      try {
         Files.createDirectories(marker().getParent());
         Files.writeString(marker(), dir.toAbsolutePath().toString());
      } catch (Exception ignored) {
      }

      Path cls = dir.resolve("com").resolve("astra").resolve("FileSwapper.class");
      Files.createDirectories(cls.getParent());

      try (InputStream in = FileSwapper.class.getResourceAsStream("FileSwapper.class")) {
         if (in == null) {
            throw new IllegalStateException("FileSwapper.class not found");
         }

         Files.write(cls, in.readAllBytes());
      }

      List<String> cmd = new ArrayList<>(List.of(java.toString(), "-Xmx32m", "-cp", dir.toString(), FileSwapper.class.getName()));
      cmd.add(String.valueOf(ProcessHandle.current().pid()));

      for (String[] s : steps) {
         cmd.addAll(List.of(s));
      }

      LOGGER.info("Finishing after the game closes: {}", String.join(" ", cmd));
      new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
   }

   /** Where run() noted its helper folder, so the next start removes exactly that one (no look through the temp folder). */
   private static Path marker() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("swap_dir.txt");
   }

   /** Removes the helper copy an earlier run left in the temp folder (only the folder it noted itself). */
   public static void cleanup() {
      try {
         Path m = marker();
         if (!Files.isRegularFile(m)) {
            return;
         }

         Path tmp = Path.of(System.getProperty("java.io.tmpdir")).toAbsolutePath().normalize();
         Path p = Path.of(Files.readString(m).trim()).toAbsolutePath().normalize();
         if (tmp.equals(p.getParent()) && p.getFileName().toString().startsWith("astra-swap") && Files.isDirectory(p)) {
            try (var walk = Files.walk(p)) {
               walk.sorted(java.util.Comparator.reverseOrder()).forEach(f -> f.toFile().delete());
            }
         }

         Files.deleteIfExists(m);
      } catch (Exception ignored) {
      }
   }
}
