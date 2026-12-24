package com.astra.studio.ui;

import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ClipboardImage {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static volatile boolean busy;
   private static final List<Path> TEMP = new ArrayList<>();

   public static void fetch(Consumer<ClipboardImage.Result> onDone) {
      if (!busy) {
         busy = true;
         Minecraft client = Minecraft.getInstance();
         String text = client.keyboardHandler.getClipboard();
         Thread t = new Thread(() -> {
            ClipboardImage.Result r;
            try {
               r = read(text);
            } catch (Exception var5) {
               LOGGER.warn("Zwischenablage nicht lesbar: {}", var5.toString());
               r = new ClipboardImage.Result(List.of(), Lang.t("Could not read the clipboard.", "Konnte die Zwischenablage nicht lesen."));
            }

            ClipboardImage.Result result = r;
            client.execute(() -> {
               busy = false;
               onDone.accept(result);
            });
         }, "Astra Clipboard");
         t.setDaemon(true);
         t.start();
      }
   }

   public static boolean busy() {
      return busy;
   }

   private static boolean isImageName(String n) {
      n = n.toLowerCase(Locale.ROOT);
      return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".bmp") || n.endsWith(".gif");
   }

   private static ClipboardImage.Result read(String text) throws Exception {
      ClipboardImage.Result fromText = fromText(text);
      if (fromText != null) {
         return fromText;
      } else if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
         return windows();
      } else {
         return !GraphicsEnvironment.isHeadless()
            ? awt()
            : new ClipboardImage.Result(List.of(), Lang.t("No image in the clipboard.", "Kein Bild in der Zwischenablage."));
      }
   }

   private static ClipboardImage.Result fromText(String text) {
      if (text != null) {
         List<Path> paths = new ArrayList<>();

         for (String line : text.split("\\R")) {
            String s = line.strip();
            if (s.length() > 1 && s.startsWith("\"") && s.endsWith("\"")) {
               s = s.substring(1, s.length() - 1);
            }

            if (!s.isEmpty() && s.length() <= 400 && isImageName(s)) {
               try {
                  Path p = Path.of(s);
                  if (Files.isRegularFile(p)) {
                     paths.add(p);
                  }
               } catch (RuntimeException var8) {
               }
            }
         }

         if (!paths.isEmpty()) {
            return new ClipboardImage.Result(paths, null);
         }

         String lower = text.strip().toLowerCase(Locale.ROOT);
         if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return new ClipboardImage.Result(
               List.of(),
               Lang.t(
                  "That is a link. Right-click the image and pick \"Copy image\", then Ctrl+V.",
                  "Das ist ein Link. Rechtsklick aufs Bild und \"Bild kopieren\" wählen, dann Strg+V."
               )
            );
         }
      }

      return null;
   }

   private static ClipboardImage.Result windows() throws Exception {
      Path png = Files.createTempFile("astra-clipboard", ".png");
      synchronized (TEMP) {
         TEMP.add(png);
      }

      String target = png.toAbsolutePath().toString().replace("'", "''");
      String script = "[Console]::OutputEncoding=[Text.Encoding]::UTF8\nAdd-Type -AssemblyName System.Windows.Forms,System.Drawing\nif ([System.Windows.Forms.Clipboard]::ContainsImage()) {\n  $i=[System.Windows.Forms.Clipboard]::GetImage(); $i.Save('"
         + target
         + "',[System.Drawing.Imaging.ImageFormat]::Png); 'IMG'\n} elseif ([System.Windows.Forms.Clipboard]::ContainsFileDropList()) {\n  foreach ($f in [System.Windows.Forms.Clipboard]::GetFileDropList()) { 'FILE ' + $f }\n}\n";
      String encoded = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
      Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-STA", "-EncodedCommand", encoded).redirectErrorStream(true).start();
      p.getOutputStream().close();
      List<String> lines = new ArrayList<>();
      BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));

      String line;
      try {
         while ((line = r.readLine()) != null) {
            lines.add(line.strip().replace("\ufeff", ""));
         }
      } catch (Throwable var12) {
         try {
            r.close();
         } catch (Throwable var10) {
            var12.addSuppressed(var10);
         }

         throw var12;
      }

      r.close();
      if (!p.waitFor(15L, TimeUnit.SECONDS)) {
         p.destroyForcibly();
         return new ClipboardImage.Result(List.of(), Lang.t("The clipboard took too long.", "Die Zwischenablage hat zu lange gebraucht."));
      } else {
         List<Path> files = new ArrayList<>();

         for (String l : lines) {
            if (l.equals("IMG") && Files.size(png) > 0L) {
               files.add(png);
            } else if (l.startsWith("FILE ")) {
               String f = l.substring(5);
               if (isImageName(f) && Files.isRegularFile(Path.of(f))) {
                  files.add(Path.of(f));
               }
            }
         }

         return files.isEmpty()
            ? new ClipboardImage.Result(
               List.of(),
               Lang.t(
                  "No image in the clipboard. Copy an image first (e.g. right-click → Copy image).",
                  "Kein Bild in der Zwischenablage. Kopier erst ein Bild (z. B. Rechtsklick → Bild kopieren)."
               )
            )
            : new ClipboardImage.Result(files, null);
      }
   }

   private static ClipboardImage.Result awt() throws Exception {
      Clipboard cb = Toolkit.getDefaultToolkit().getSystemClipboard();
      if (cb.isDataFlavorAvailable(DataFlavor.imageFlavor)) {
         Image img = (Image)cb.getData(DataFlavor.imageFlavor);
         BufferedImage b = new BufferedImage(img.getWidth(null), img.getHeight(null), 2);
         b.getGraphics().drawImage(img, 0, 0, null);
         Path png = Files.createTempFile("astra-clipboard", ".png");
         synchronized (TEMP) {
            TEMP.add(png);
         }

         ImageIO.write(b, "png", png.toFile());
         return new ClipboardImage.Result(List.of(png), null);
      } else {
         return new ClipboardImage.Result(List.of(), Lang.t("No image in the clipboard.", "Kein Bild in der Zwischenablage."));
      }
   }

   public static void cleanup() {
      synchronized (TEMP) {
         for (Path p : TEMP) {
            try {
               Files.deleteIfExists(p);
            } catch (Exception var5) {
            }
         }

         TEMP.clear();
      }
   }

   public static ClipboardImage.Result readForTest(String text) {
      ClipboardImage.Result r = fromText(text);
      return r != null ? r : new ClipboardImage.Result(List.of(), "nichts erkannt");
   }

   private ClipboardImage() {
   }

   public record Result(List<Path> files, String error) {
   }
}
