package com.astra;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.network.chat.Component;

public final class AutoUpdate {
   private static volatile String ready;
   private static boolean hooked;
   /** Newest jar on the website (from /api/latest), or null. */
   private static volatile String latestJar;
   /** File name of that jar on the website (astra-x.jar or astra-x.jar). */
   private static volatile String latestFile;
   /** null = not asked yet, then the player's answer. Saved in config/astra/update.json. */
   private static Boolean auto;
   private static boolean loaded;
   private static volatile boolean downloading;
   /** null = not asked yet; true/false = whether the last question to the website worked. */
   private static volatile Boolean lastCheckOk;

   public static Boolean lastCheckOk() {
      return lastCheckOk;
   }

   private static Path settings() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("update.json");
   }

   private static synchronized void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(settings())) {
            JsonObject o = JsonParser.parseString(Files.readString(settings(), StandardCharsets.UTF_8)).getAsJsonObject();
            auto = o.has("auto") ? o.get("auto").getAsBoolean() : null;
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read update.json: {}", e.toString());
      }
   }

   /** True once the player answered the "auto-update?" question. */
   public static boolean decided() {
      load();
      return auto != null;
   }

   public static boolean enabled() {
      load();
      return Boolean.TRUE.equals(auto);
   }

   public static synchronized void setEnabled(boolean on) {
      load();
      auto = on;
      try {
         JsonObject o = new JsonObject();
         o.addProperty("auto", on);
         Files.createDirectories(settings().getParent());
         com.astra.AtomicIo.writeString(settings(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save update.json: {}", e.toString());
      }

      if (on) {
         check();
      }
   }

   /** Asks the website which jar is newest; runs `then` on the game thread afterwards. */
   public static void fetchLatest(Runnable then) {
      if (com.astra.Backend.URL.isEmpty()) {
         return;
      }

      HttpRequest req = HttpRequest.newBuilder(URI.create(com.astra.Backend.URL + "/api/latest2?mc=" + net.minecraft.SharedConstants.getCurrentVersion().name()
         + "&v=" + java.net.URLEncoder.encode(ownVersion(), StandardCharsets.UTF_8))).timeout(Duration.ofSeconds(10L)).build();
      Stats.HTTP.sendAsync(req, BodyHandlers.ofString()).thenAccept(r -> {
         lastCheckOk = r.statusCode() == 200;
         if (r.statusCode() == 200) {
            JsonObject o = JsonParser.parseString(r.body()).getAsJsonObject();
            latestJar = o.has("version") && !o.get("version").isJsonNull() ? o.get("version").getAsString() : null;
            latestFile = o.has("file") && !o.get("file").isJsonNull() ? o.get("file").getAsString() : null;
         }
      }).whenComplete((v, e) -> {
         if (e != null) {
            lastCheckOk = false;
         }

         Minecraft.getInstance().execute(then);
      });
   }

   /** The newest version that is newer than this one (from the news or the uploaded jars), or null. */
   public static String newest() {
      String news = Announcements.newerVersion();
      String jar = latestJar != null && Announcements.compare(latestJar, Announcements.installedVersion()) > 0 ? latestJar : null;
      if (news == null) {
         return jar;
      } else if (jar == null) {
         return news;
      } else {
         return Announcements.compare(news, jar) >= 0 ? news : jar;
      }
   }

   public static boolean downloading() {
      return downloading;
   }

   /** Downloads the newest version now, even with auto-update off (the title screen button). */
   public static void downloadNow() {
      download();
   }

   private AutoUpdate() {
   }

   public static String ready() {
      return ready;
   }

   /** Downloads the newest version in the background when auto-update is on. */
   public static void check() {
      cleanLeftovers();
      if (enabled()) {
         download();
      }
   }

   private static void download() {
      if (!FabricLoader.getInstance().isDevelopmentEnvironment() && !com.astra.Backend.URL.isEmpty() && !downloading) {
         String version = newest();
         if (version != null && version.matches("[0-9.]{3,20}")) {
            Path current = ownJar();
            if (current != null) {
               String file = latestFile;
               String name = file != null && version.equals(latestJar) && file.matches("(astra|astra)-[0-9.]{3,20}\\.jar") ? file : "astra-" + version + ".jar";
               Path target = current.resolveSibling(name);
               Path pending = current.resolveSibling(name + ".update");
               if (!target.equals(current)) {
                  downloading = true;
                  Thread t = new Thread(
                     () -> {
                        try {
                           if (!Files.isRegularFile(pending) || !isOurJar(pending, version)) {
                              HttpRequest req = HttpRequest.newBuilder(URI.create((com.astra.Backend.URL + "/downloads/") + name))
                                 .header("User-Agent", "astra-autoupdate")
                                 .timeout(Duration.ofSeconds(60L))
                                 .build();
                              HttpResponse<InputStream> r = Stats.HTTP.send(req, BodyHandlers.ofInputStream());
                              if (r.statusCode() != 200) {
                                 r.body().close();
                                 AstraClient.LOGGER.info("Update {} isn't on the website for this Minecraft version yet", version);
                                 return;
                              }

                              Path tmp = current.resolveSibling(name + ".part");

                              try (InputStream in = r.body()) {
                                 Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
                              }

                              if (!isOurJar(tmp, version)) {
                                 Files.deleteIfExists(tmp);
                                 AstraClient.LOGGER.warn("The downloaded update {} didn't check out, skipped", version);
                                 return;
                              }

                              Files.move(tmp, pending, StandardCopyOption.REPLACE_EXISTING);
                           }

                           ready = version;
                           swapOnExit(current, pending, target);
                           AstraClient.LOGGER.info("Update {} downloaded, it's used from the next start", version);
                           Minecraft mc = Minecraft.getInstance();
                           mc.execute(
                              () -> SystemToast.add(
                                 mc.getToastManager(),
                                 SystemToastId.PERIODIC_NOTIFICATION,
                                 Component.literal("Astra " + version + " downloaded").withStyle(ChatFormatting.LIGHT_PURPLE),
                                 Component.literal("It's used next time you start Minecraft")
                              )
                           );
                        } catch (Exception e) {
                           AstraClient.LOGGER.warn("Couldn't download the update: {}", e.toString());
                        } finally {
                           downloading = false;
                        }
                     },
                     "Astra updater"
                  );
                  t.setDaemon(true);
                  t.start();
               }
            }
         }
      }
   }

   private static final String MOD = "astra";

   /** Old "astra-X.jar.update" files that were never installed (a launcher that closes the game hard skips the swap). */
   private static void cleanLeftovers() {
      Path current = ownJar();
      if (current == null) {
         return;
      }

      try (java.util.stream.Stream<Path> files = Files.list(current.getParent())) {
         for (Path f : (Iterable<Path>)files::iterator) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("astra-([0-9.]{3,20})\\.jar\\.update").matcher(f.getFileName().toString());
            if (m.matches() && Announcements.compare(m.group(1), ownVersion()) <= 0) {
               Files.deleteIfExists(f);
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.info("Couldn't clean the old update files: {}", e.toString());
      }
   }

   private static Path ownJar() {
      return FabricLoader.getInstance()
         .getModContainer("astra")
         .flatMap(m -> m.getOrigin().getPaths().stream().findFirst())
         .filter(p -> p.getFileName().toString().endsWith(".jar") && Files.isRegularFile(p))
         .orElse(null);
   }

   /** This Astra's own version (sent with the update check: the backend gives old versions a bridge). */
   private static String ownVersion() {
      return FabricLoader.getInstance().getModContainer(MOD).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("0");
   }

   private static boolean isOurJar(Path jar, String version) {
      try (ZipFile z = new ZipFile(jar.toFile())) {
         ZipEntry e = z.getEntry("fabric.mod.json");
         if (e == null) {
            return false;
         }

         JsonObject meta;
         try (InputStream in = z.getInputStream(e)) {
            meta = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
         }

         // Astra's mod id was "astra" up to 1.39, "astra" from 1.40 on: both are Astra.
         String id = meta.get("id").getAsString();
         return ("medc".equals(id) || "astra".equals(id)) && version.equals(meta.get("version").getAsString());
      } catch (Exception ex) {
         return false;
      }
   }

   private static synchronized void swapOnExit(Path current, Path pending, Path target) {
      if (!hooked) {
         hooked = true;
         Runtime.getRuntime()
            .addShutdownHook(
               new Thread(
                  () -> {
                     try {
                        if (System.getProperty("os.name", "").toLowerCase().contains("win")) {
                           String script = "@echo off\r\nfor /l %%i in (1,1,40) do (if exist \""
                              + current
                              + "\" (del /f /q \""
                              + current
                              + "\" >nul 2>&1 & ping -n 2 127.0.0.1 >nul))\r\nif not exist \""
                              + current
                              + "\" move /y \""
                              + pending
                              + "\" \""
                              + target
                              + "\" >nul\r\ndel \"%~f0\"\r\n";
                           Path bat = Files.createTempFile("astra-update", ".cmd");
                           Files.writeString(bat, script, Charset.defaultCharset());
                           new ProcessBuilder("cmd", "/c", bat.toString()).start();
                        } else {
                           Files.deleteIfExists(current);
                           Files.move(pending, target, StandardCopyOption.REPLACE_EXISTING);
                        }
                     } catch (Exception e) {
                        AstraClient.LOGGER.warn("Couldn't install the update: {}", e.toString());
                     }
                  },
                  "Astra update installer"
               )
            );
      }
   }
}
