package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * The quick start guide on the very first start with Astra (colour, then five cards, then the tour if wanted).
 * Shown once: the answer lives in config/astra/quickstart.json (written atomically). Players who already used an
 * older Astra never see it: their config folder was there before this game started.
 */
public final class QuickStart {
   /** null = not decided yet this game start. */
   private static Boolean due;
   /** Game test: show it although the dev environment never does. */
   public static boolean forceForTest;
   /** How long the guide waits for the owner's notice (it shows first) before it gives up waiting. */
   private static final long NOTICE_WAIT_MS = 8000L;

   private QuickStart() {
   }

   private static Path dir() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra");
   }

   private static Path file() {
      return dir().resolve("quickstart.json");
   }

   /** Whether the guide still has to come (decided once per game start, cheap after that). */
   public static synchronized boolean due() {
      if (due == null) {
         due = decide();
      }

      return due && (forceForTest || !FabricLoader.getInstance().isDevelopmentEnvironment());
   }

   private static boolean decide() {
      Path f = file();
      if (Files.isRegularFile(f)) {
         try {
            JsonObject o = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject();
            return o.has("shown") && !o.get("shown").getAsBoolean();
         } catch (Exception e) {
            // A broken file never nags anybody.
            return false;
         }
      }

      String why = existingReason(FabricLoader.getInstance().getConfigDir(), gameStart());
      boolean existing = why != null;
      save(existing, existing ? "existing" : "new");
      AstraClient.LOGGER.info("Quick start guide: {} player{}", existing ? "existing" : "new", existing ? " (" + why + ")" : "");
      return !existing;
   }

   /** When this game (the Java process) started, in ms; files older than that were written by an earlier start. */
   static long gameStart() {
      try {
         return ProcessHandle.current().info().startInstant().map(java.time.Instant::toEpochMilli)
            .orElseGet(() -> java.lang.management.ManagementFactory.getRuntimeMXBean().getStartTime());
      } catch (Throwable t) {
         return java.lang.management.ManagementFactory.getRuntimeMXBean().getStartTime();
      }
   }

   public static boolean existingUser(Path cfg, long startMs) {
      return existingReason(cfg, startMs) != null;
   }

   /**
    * Why Astra ran here before this game start, or null for a new player: a file only older versions write (the old
    * tour, the changelog, notices), saved styles / packs / presets, or any Astra config file or folder from before
    * the game started.
    */
   public static String existingReason(Path cfg, long startMs) {
      long before = startMs - 2000L;
      Path astra = cfg.resolve("astra");
      String[] marks = {"astra/tour_done.txt", "astra/changelog_seen.txt", "astra_notices.json"};
      for (String m : marks) {
         if (Files.exists(cfg.resolve(m))) {
            return m;
         }
      }

      // Saved styles, packs and presets from an earlier start (new folders made by this start don't count).
      for (String d : new String[]{"astra_styles", "packs", "presets"}) {
         if (olderFileDeep(astra.resolve(d), before)) {
            return "astra/" + d;
         }
      }

      try {
         if (Files.isDirectory(astra) && Files.readAttributes(astra, BasicFileAttributes.class).creationTime().toMillis() < before) {
            return "config/astra folder";
         }
      } catch (Exception ignored) {
      }

      if (olderFile(cfg, before, true) || olderFile(astra, before, false)) {
         return "older config file";
      }

      return null;
   }

   private static boolean olderFileDeep(Path d, long before) {
      if (!Files.isDirectory(d)) {
         return false;
      }

      try (Stream<Path> s = Files.walk(d, 3)) {
         return s.anyMatch(p -> {
            try {
               return Files.isRegularFile(p) && Files.getLastModifiedTime(p).toMillis() < before;
            } catch (Exception e) {
               return false;
            }
         });
      } catch (Exception e) {
         return false;
      }
   }

   /** A file in the folder (only astra* names when astraOnly) last changed before the given time. */
   private static boolean olderFile(Path d, long before, boolean astraOnly) {
      if (!Files.isDirectory(d)) {
         return false;
      }

      try (Stream<Path> s = Files.list(d)) {
         return s.anyMatch(p -> {
            String n = p.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
            if (astraOnly && !n.startsWith("astra")) {
               return false;
            }

            try {
               return Files.isRegularFile(p) && Files.getLastModifiedTime(p).toMillis() < before;
            } catch (Exception e) {
               return false;
            }
         });
      } catch (Exception e) {
         return false;
      }
   }

   private static void save(boolean shown, String who) {
      JsonObject o = new JsonObject();
      o.addProperty("shown", shown);
      o.addProperty("player", who);
      o.addProperty("version", Announcements.installedVersion());
      try {
         Files.createDirectories(dir());
         AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
         if (shown) {
            // Older Astra versions look at this file: no old tour after a downgrade either.
            AtomicIo.writeString(dir().resolve("tour_done.txt"), "1", StandardCharsets.UTF_8);
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Could not save the quick start state: {}", e.toString());
      }
   }

   /** Game test: forget the decision, as on a fresh game start (the next due() decides again from the files). */
   public static synchronized void resetForTest() {
      due = null;
   }

   /** Game test: act as if the guide still has to come (true) or was already shown (false), without saving. */
   public static synchronized void dueForTest(boolean d) {
      due = d;
   }

   /** Game test: the saved state ("shown" true/false), or null without a file. */
   public static Boolean savedShownForTest() {
      try {
         JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
         return o.get("shown").getAsBoolean();
      } catch (Exception e) {
         return null;
      }
   }

   public static long gameStartForTest() {
      return gameStart();
   }

   /** The guide opened: never again by itself (it stays under Settings › About). */
   public static synchronized void markShown() {
      due = false;
      save(true, "new");
   }

   /**
    * From the title screen hook: waits (on that screen's own ticks) until the start-up notice is through, then opens
    * the colour pick and the guide. Nothing runs once the guide was shown.
    */
   public static void onTitle(Minecraft client, TitleScreen title) {
      if (!due()) {
         return;
      }

      long since = System.currentTimeMillis();
      net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterTick(title).register(s -> {
         if (!due() || client.screen != title || client.getOverlay() != null || client.level != null) {
            return;
         }

         if (Notices.busy() && System.currentTimeMillis() - since < NOTICE_WAIT_MS) {
            return;
         }

         markShown();
         // A brand-new player doesn't need "What's new" right after the guide.
         Changelog.markSeen();
         client.setScreen(new com.astra.gui.ColourSetupScreen(title, true));
      });
   }
}
