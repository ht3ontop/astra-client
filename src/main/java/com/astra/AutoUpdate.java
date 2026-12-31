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
import java.util.List;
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
   /** Release signature (base64) and SHA-256 of that jar from /api/latest2 (null on a server without them). */
   private static volatile String latestSig;
   private static volatile String latestSha;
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
            latestSig = o.has("sig") && !o.get("sig").isJsonNull() ? o.get("sig").getAsString() : null;
            latestSha = o.has("sha256") && !o.get("sha256").isJsonNull() ? o.get("sha256").getAsString() : null;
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

   /** The jar for this Minecraft version: astra-X.jar on 1.21.11, astra-X+mc26.2.jar on 26.2 and so on. */
   static String expectedFile(String version) {
      String mc = net.minecraft.SharedConstants.getCurrentVersion().name();
      return "astra-" + version + ("1.21.11".equals(mc) ? "" : "+mc" + mc) + ".jar";
   }

   private static void download() {
      if (!FabricLoader.getInstance().isDevelopmentEnvironment() && !com.astra.Backend.URL.isEmpty() && !downloading) {
         String version = newest();
         if (version != null && version.matches("[0-9.]{3,20}")) {
            Path current = ownJar();
            if (current != null) {
               // Only the jar made for this Minecraft version (the website's file name must be exactly that one)
               String name = expectedFile(version);
               String file = latestFile;
               boolean fromLatest = version.equals(latestJar) && name.equals(file);
               String knownSig = fromLatest ? latestSig : null;
               String knownSha = fromLatest && UpdateSignature.validSha(latestSha) ? latestSha : null;
               Path target = current.resolveSibling(name);
               Path pending = current.resolveSibling(name + ".update");
               if (!target.equals(current)) {
                  downloading = true;
                  Thread t = new Thread(
                     () -> {
                        try {
                           String sig = knownSig != null ? knownSig : fetchSig(name);
                           boolean havePending = false;
                           if (Files.isRegularFile(pending)) {
                              // left from an earlier start: kept only if it still checks out
                              havePending = sig != null && UpdateSignature.check(pending, name, version, sig, knownSha) == null && isOurJar(pending, version);
                              if (!havePending) {
                                 Files.deleteIfExists(pending);
                              }
                           }

                           if (!havePending) {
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

                              // Nothing in the download is opened or loaded before the release signature checks out
                              String why = UpdateSignature.check(tmp, name, version, sig, knownSha);
                              if (why == null && !isOurJar(tmp, version)) {
                                 why = "not an Astra " + version + " jar";
                              }

                              if (why != null) {
                                 Files.deleteIfExists(tmp);
                                 AstraClient.LOGGER.warn("Update {} could not be verified ({}), skipped", version, why);
                                 notVerified();
                                 return;
                              }

                              Files.move(tmp, pending, StandardCopyOption.REPLACE_EXISTING);
                           }

                           ready = version;
                           swapOnExit(current, pending, target);
                           AstraClient.LOGGER.info("Update {} downloaded and verified, it's used from the next start", version);
                           Minecraft mc = Minecraft.getInstance();
                           mc.execute(
                              () -> {
                                 if (com.astra.gui.lab.Lab.on()) {
                                    com.astra.gui.AstraToast.show(null, "Astra " + version + " downloaded", "It's used next time you start Minecraft");
                                    return;
                                 }

                                 SystemToast.add(
                                 mc.getToastManager(),
                                 SystemToastId.PERIODIC_NOTIFICATION,
                                 Component.literal("Astra " + version + " downloaded").withStyle(ChatFormatting.LIGHT_PURPLE),
                                 Component.literal("It's used next time you start Minecraft")
                              );
                              }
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

   /** The detached release signature next to the jar (/downloads/<jar>.sig, base64), or null when there is none. */
   private static String fetchSig(String name) {
      try {
         HttpRequest req = HttpRequest.newBuilder(URI.create(com.astra.Backend.URL + "/downloads/" + name + ".sig"))
            .header("User-Agent", "astra-autoupdate")
            .timeout(Duration.ofSeconds(20L))
            .build();
         HttpResponse<String> r = Stats.HTTP.send(req, BodyHandlers.ofString());
         String s = r.body() == null ? "" : r.body().trim();
         return r.statusCode() == 200 && s.matches("[A-Za-z0-9+/=]{40,200}") ? s : null;
      } catch (Exception e) {
         return null;
      }
   }

   private static void notVerified() {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (com.astra.gui.lab.Lab.on()) {
            com.astra.gui.AstraToast.show(null, "Astra update", "Update could not be verified, skipped");
            return;
         }

         SystemToast.add(mc.getToastManager(), SystemToastId.PERIODIC_NOTIFICATION,
            Component.literal("Astra update").withStyle(ChatFormatting.RED), Component.literal("Update could not be verified, skipped"));
      });
   }

   private static final String MOD = "astra";

   /** Old "astra-X.jar.update" files that were never installed (a launcher that closes the game hard skips the swap). */
   private static void cleanLeftovers() {
      AfterExit.cleanup();
      Path current = ownJar();
      if (current == null) {
         return;
      }

      try (java.util.stream.Stream<Path> files = Files.list(current.getParent())) {
         for (Path f : (Iterable<Path>)files::iterator) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("astra-([0-9.]{3,20})(?:\\+mc[0-9.]{3,12})?\\.jar\\.(?:update|part)").matcher(f.getFileName().toString());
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
                           // Windows keeps the running jar locked until the game is gone: a small Java helper
                           // (AfterExit / FileSwapper) deletes the old jar and puts the new one in its place then
                           AfterExit.run(List.of(new String[]{"delete", current.toString()}, new String[]{"move", pending.toString(), target.toString()}));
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
