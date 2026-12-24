package com.astra.gametest;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * ASTRA_ONLY=noprocess: the Windows features that used to start PowerShell / reg.exe / cmd now run
 * in-process (JNA). Checks: clipboard picture write + read back, media sessions (music widget and
 * Spotify overlay), app volume read, hardware id, and the after-exit file helper (checked from outside
 * after the game has closed: build/noprocess-swap/a.txt must have become b.txt).
 */
final class NoProcessTest {
   private NoProcessTest() {
   }

   static void run(ClientGameTestContext context) {
      // 1. hardware id from the registry (compare with the hash of `reg query ... MachineGuid` outside)
      System.out.println("[astra-test] noprocess hardware id: " + com.astra.Hardware.id());

      // 2. clipboard: a screenshot copied (as Windows bitmap + PNG) and read back by the image paste
      AtomicReference<String> savedText = new AtomicReference<>("");
      context.runOnClient(client -> savedText.set(client.keyboardHandler.getClipboard()));
      try {
         BufferedImage img = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
         for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 64; x++) {
               img.setRGB(x, y, 0xFF000000 | x * 4 << 16 | y * 8 << 8 | 0x40);
            }
         }

         Path png = Files.createTempFile("astra-noprocess", ".png");
         ImageIO.write(img, "png", png.toFile());
         boolean copied = com.astra.ScreenshotTool.copy(png);
         System.out.println("[astra-test] noprocess clipboard copy: " + copied);
         if (!copied) {
            throw new AssertionError("Copying a picture to the clipboard failed");
         }

         com.astra.win.WinClipboard.Content c = com.astra.win.WinClipboard.read();
         BufferedImage back = c.png() == null ? null : ImageIO.read(new ByteArrayInputStream(c.png()));
         if (back == null || back.getWidth() != 64 || back.getHeight() != 32 || (back.getRGB(10, 20) & 0xFFFFFF) != (img.getRGB(10, 20) & 0xFFFFFF)) {
            throw new AssertionError("Clipboard picture didn't come back: " + (back == null ? "none" : back.getWidth() + "x" + back.getHeight()));
         }

         // the DIB reader on its own (programs that only put a bitmap on the clipboard)
         java.lang.reflect.Method toDib = com.astra.win.WinClipboard.class.getDeclaredMethod("toDib", BufferedImage.class);
         java.lang.reflect.Method fromDib = com.astra.win.WinClipboard.class.getDeclaredMethod("fromDib", byte[].class);
         toDib.setAccessible(true);
         fromDib.setAccessible(true);
         BufferedImage viaDib = (BufferedImage)fromDib.invoke(null, toDib.invoke(null, img));
         if (viaDib == null || viaDib.getRGB(63, 0) != img.getRGB(63, 0) || viaDib.getRGB(0, 31) != img.getRGB(0, 31)) {
            throw new AssertionError("DIB round trip broke the picture");
         }

         // the image paste (Studio) path
         AtomicReference<com.astra.studio.ui.ClipboardImage.Result> got = new AtomicReference<>();
         context.runOnClient(client -> {
            client.keyboardHandler.setClipboard("");
            com.astra.studio.ui.ClipboardImage.fetch(got::set);
         });
         context.waitFor(client -> got.get() != null, 200);
         com.astra.studio.ui.ClipboardImage.Result r = got.get();
         System.out.println("[astra-test] noprocess clipboard paste: " + r.files() + " error=" + r.error());
         if (r.files().isEmpty()) {
            throw new AssertionError("Image paste found nothing: " + r.error());
         }

         Files.deleteIfExists(png);
      } catch (AssertionError e) {
         throw e;
      } catch (Exception e) {
         throw new AssertionError("Clipboard check failed", e);
      } finally {
         // give the tester their clipboard text back
         context.runOnClient(client -> client.keyboardHandler.setClipboard(savedText.get()));
      }

      // 3. media sessions straight from Windows
      List<com.astra.win.WinMedia.Session> sessions = com.astra.win.WinMedia.sessions(s -> true);
      System.out.println("[astra-test] noprocess media supported=" + com.astra.win.WinMedia.supported() + " sessions=" + sessions.size());
      for (com.astra.win.WinMedia.Session s : sessions) {
         System.out.println("[astra-test] noprocess session " + s.app() + " | " + s.title() + " | " + s.artist() + " | " + s.status() + " "
            + Math.round(s.position()) + "/" + Math.round(s.duration()) + "s current=" + s.current()
            + " cover=" + (s.thumbnail() == null ? 0 : s.thumbnail().length) + "B volume=" + com.astra.win.WinAudio.change(s.app(), 0.0F));
      }

      if (!com.astra.win.WinMedia.supported()) {
         throw new AssertionError("Windows media sessions didn't open");
      }

      // the music widget's reader: a few seconds on
      for (int i = 0; i < 60; i++) {
         context.runOnClient(client -> com.astra.studio.media.MediaSession.tick(client, true));
         context.waitTicks(1);
      }

      context.runOnClient(client -> {
         com.astra.studio.media.MediaSession.Track t = com.astra.studio.media.MediaSession.chosen();
         System.out.println("[astra-test] noprocess music widget: " + t + " coverReady=" + com.astra.studio.media.MediaSession.coverReady());
         com.astra.studio.media.MediaSession.tick(client, false);
      });

      // the Spotify overlay's reader
      context.runOnClient(client -> {
         com.astra.SpotifyOverlay.enabled = true;
         com.astra.SpotifyWatcher.start();
      });
      context.waitTicks(100);
      context.runOnClient(client -> System.out.println("[astra-test] noprocess spotify: " + com.astra.SpotifyWatcher.track()));

      // 4. the after-exit helper: moves a.txt to b.txt once this game has closed
      try {
         Path dir = Path.of(System.getProperty("user.dir")).resolve("noprocess-swap");
         Files.createDirectories(dir);
         Files.deleteIfExists(dir.resolve("b.txt"));
         Files.writeString(dir.resolve("a.txt"), "moved after exit");
         Files.writeString(dir.resolve("gone.txt"), "deleted after exit");
         com.astra.AfterExit.run(List.of(
            new String[]{"delete", dir.resolve("gone.txt").toString()},
            new String[]{"move", dir.resolve("a.txt").toString(), dir.resolve("b.txt").toString()}
         ));
         System.out.println("[astra-test] noprocess after-exit helper started for " + dir);
      } catch (Exception e) {
         throw new AssertionError("After-exit helper didn't start", e);
      }

      System.out.println("[astra-test] noprocess done");
   }
}
