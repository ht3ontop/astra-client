package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Screenshots: after F2 a small preview in the corner (and, if wanted, the picture copied to the
 * clipboard). The screenshots folder is checked once a second for a new picture.
 */
public final class ScreenshotTool {
   private static final Identifier PREVIEW = Identifier.fromNamespaceAndPath("astra", "screenshot_preview");
   private static long newestSeen = System.currentTimeMillis();
   private static int tick;
   private static long shownAt;
   private static int texW;
   private static int texH;
   private static boolean hasTexture;
   private static String shownName = "";
   private static Path shownPath;
   private static boolean copied;
   private static boolean copying;
   /** Where the preview card was drawn last (gui pixels), for clicks; null = not shown. */
   private static int[] rect;
   private static final long SHOW_MS = 8000L;
   private static final int CARD_W = 168;

   private ScreenshotTool() {
   }

   public static Path folder() {
      return Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
   }

   /** All screenshots, newest first. */
   public static List<Path> all() {
      if (!Files.isDirectory(folder())) {
         return List.of();
      }

      try (Stream<Path> s = Files.list(folder())) {
         // Each file's time read once (not on every comparison of the sort).
         return s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
            .map(p -> java.util.Map.entry(p, mtime(p)))
            .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
            .map(java.util.Map.Entry::getKey)
            .toList();
      } catch (Exception e) {
         return List.of();
      }
   }

   static long mtime(Path p) {
      try {
         return Files.getLastModifiedTime(p).toMillis();
      } catch (Exception e) {
         return 0L;
      }
   }

   private static long lastFolderTime = Long.MIN_VALUE;
   private static int waitTries;

   public static boolean pngCompleteForTest(Path p) {
      return pngComplete(p);
   }

   /** For the game test: the file name of the picture in the preview card, or "-". */
   public static String shownName() {
      return shownPath == null ? "-" : shownPath.getFileName().toString();
   }

   /** True when the file ends with the PNG end marker (IEND), i.e. it's fully written. */
   static boolean pngComplete(Path p) {
      try (java.nio.channels.FileChannel ch = java.nio.channels.FileChannel.open(p, java.nio.file.StandardOpenOption.READ)) {
         long size = ch.size();
         if (size < 20) {
            return false;
         }

         java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(8);
         ch.read(b, size - 8);
         byte[] a = b.array();
         return a[0] == 'I' && a[1] == 'E' && a[2] == 'N' && a[3] == 'D' && (a[4] & 0xFF) == 0xAE && (a[5] & 0xFF) == 0x42 && (a[6] & 0xFF) == 0x60 && (a[7] & 0xFF) == 0x82;
      } catch (Exception e) {
         return false;
      }
   }
   private static java.util.concurrent.ScheduledExecutorService watcher;
   /** For the game test: how long the last tick took (ns). */
   public static long lastTickNanos;

   /**
    * Every client tick. Never touches the disk here: on a slow disk (or a virus scanner) even asking for the
    * folder's time froze the game for seconds. A background thread checks the folder once a second.
    */
   public static void tick(Minecraft mc) {
      long t0 = System.nanoTime();
      if ((Effects.screenshotPreview || Effects.screenshotCopy) && watcher == null) {
         watcher = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Astra screenshot watcher");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
         });
         watcher.scheduleWithFixedDelay(() -> {
            try {
               poll(Minecraft.getInstance());
            } catch (Throwable e) {
               AstraClient.LOGGER.debug("Screenshot watcher: {}", e.toString());
            }
         }, 1L, 1L, java.util.concurrent.TimeUnit.SECONDS);
      }

      lastTickNanos = System.nanoTime() - t0;
   }

   /** On the watcher thread: a new screenshot in the folder gets the preview / is copied. */
   private static void poll(Minecraft mc) {
      if (!Effects.screenshotPreview && !Effects.screenshotCopy) {
         return;
      }

      // Nothing new in the folder (adding a file changes its time): no scan.
      long dir = mtime(folder());
      if (dir == lastFolderTime) {
         return;
      }

      lastFolderTime = dir;
      {
         List<Path> list = all();
         if (list.isEmpty()) {
            return;
         }

         Path newest = list.get(0);
         long m = mtime(newest);
         if (m <= newestSeen) {
            return;
         }

         // Minecraft may still be writing it (a slow disk took 20 s once): wait until the PNG is complete.
         if (!pngComplete(newest) && ++waitTries < 60) {
            lastFolderTime = Long.MIN_VALUE;
            return;
         }

         waitTries = 0;
         newestSeen = m;
         // the preview first (copying takes a moment), then the clipboard
         if (Effects.screenshotPreview) {
            try (InputStream in = Files.newInputStream(newest)) {
               NativeImage img = shrink(NativeImage.read(in), cardPixels(mc));
               boolean willCopy = Effects.screenshotCopy;
               mc.execute(() -> show(img, newest, willCopy));
            } catch (Exception e) {
               AstraClient.LOGGER.info("Screenshot preview failed: {}", e.toString());
            }
         }

         if (Effects.screenshotCopy) {
            boolean ok = copy(newest);
            mc.execute(() -> {
               if (newest.equals(shownPath)) {
                  copying = false;
                  copied = ok;
               }
            });
         }
      }
   }

   /** How many real pixels wide the card picture is drawn (so it's made exactly that big: sharp, no jagged edges). */
   private static int cardPixels(Minecraft mc) {
      return (int)Math.ceil(CARD_W * Math.max(1.0, mc.getWindow().getGuiScale()));
   }

   /** The picture made smaller: every new pixel is the average of the screenshot pixels under it (smooth). */
   public static NativeImage shrink(NativeImage img, int targetW) {
      int sw = img.getWidth();
      int sh = img.getHeight();
      if (sw <= targetW) {
         return img;
      }

      int w = Math.max(1, targetW);
      int h = Math.max(1, (int)Math.round(sh * (double)w / sw));
      NativeImage out = new NativeImage(w, h, true);
      for (int y = 0; y < h; y++) {
         int y0 = y * sh / h;
         int y1 = Math.max(y0 + 1, (y + 1) * sh / h);
         for (int x = 0; x < w; x++) {
            int x0 = x * sw / w;
            int x1 = Math.max(x0 + 1, (x + 1) * sw / w);
            long a = 0;
            long r = 0;
            long g = 0;
            long b = 0;
            int n = 0;
            for (int yy = y0; yy < y1; yy++) {
               for (int xx = x0; xx < x1; xx++) {
                  int c = Gui.px(img, xx, yy);
                  a += c >>> 24 & 255;
                  r += c >> 16 & 255;
                  g += c >> 8 & 255;
                  b += c & 255;
                  n++;
               }
            }

            Gui.setPx(out, x, y, (int)(a / n) << 24 | (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n));
         }
      }

      img.close();
      return out;
   }

   public static boolean previewShown() {
      return hasTexture && shownPath != null && System.currentTimeMillis() - shownAt <= SHOW_MS;
   }

   /** The screenshot from the preview, big in Astra's screenshot view. */
   public static void openShown() {
      Minecraft mc = Minecraft.getInstance();
      if (shownPath == null) {
         return;
      }

      Path p = shownPath;
      shownAt = 0L;
      rect = null;
      mc.setScreen(new com.astra.gui.ScreenshotsScreen(mc.screen, p));
   }

   /** Menus (chat, inventory, pause...): the preview is drawn over them too and can be clicked. */
   public static void register() {
      net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
         if (screen instanceof com.astra.gui.ScreenshotsScreen) {
            return;
         }

         net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> draw(ctx, mx, my, true));
         net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> !click(click.x(), click.y()));
      });
   }

   /** A click in a menu: on the preview card it opens the screenshot (true = handled). */
   public static boolean click(double x, double y) {
      int[] r = rect;
      if (previewShown() && r != null && x >= r[0] && x < r[2] && y >= r[1] && y < r[3]) {
         openShown();
         return true;
      }

      return false;
   }

   /** Game test: show a picture as if it was just taken. */
   public static void showForTest(Path png, boolean wasCopied) throws java.io.IOException {
      try (InputStream in = Files.newInputStream(png)) {
         show(shrink(NativeImage.read(in), cardPixels(Minecraft.getInstance())), png, false);
         copied = wasCopied;
      }
   }

   public static int[] rectForTest() {
      return rect;
   }

   private static void show(NativeImage img, Path path, boolean willCopy) {
      String name = path.getFileName().toString();
      boolean wasCopied = false;
      shownPath = path;
      copying = willCopy;
      Minecraft mc = Minecraft.getInstance();
      if (hasTexture) {
         mc.getTextureManager().release(PREVIEW);
      }

      texW = img.getWidth();
      texH = img.getHeight();
      DynamicTexture tex = Gui.dynamicTexture("Astra screenshot preview", img);
      mc.getTextureManager().register(PREVIEW, tex);
      hasTexture = true;
      shownAt = System.currentTimeMillis();
      shownName = name;
      copied = wasCopied;
   }

   /** The preview card at the bottom right after a screenshot (in game; over menus see register). */
   public static void render(GuiGraphics ctx) {
      if (Minecraft.getInstance().screen == null) {
         draw(ctx, -1, -1, false);
      }
   }

   private static void draw(GuiGraphics ctx, int mx, int my, boolean inMenu) {
      long age = System.currentTimeMillis() - shownAt;
      if (!hasTexture || age > SHOW_MS) {
         rect = null;
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      int w = CARD_W;
      int h = Math.max(1, w * texH / Math.max(1, texW));
      int pad = 4;
      int cw = w + pad * 2;
      int cardH = h + pad * 2 + 22;
      int[] last = rect;
      boolean hover = inMenu && last != null && mx >= last[0] && mx < last[2] && my >= last[1] && my < last[3];
      if (hover && age > SHOW_MS - 1500L) {
         // stays while you point at it
         shownAt = System.currentTimeMillis() - (SHOW_MS - 1500L);
         age = SHOW_MS - 1500L;
      }

      float t = age < 220L ? (220L - age) / 220.0F : age > SHOW_MS - 350L ? (age - (SHOW_MS - 350L)) / 350.0F : 0.0F;
      int x = ctx.guiWidth() - cw - 10 + (int)(t * t * (cw + 30));
      int y = ctx.guiHeight() - cardH - 36;
      rect = new int[]{x, y, x + cw, y + cardH};
      int accent = MenuTheme.accent() | 0xFF000000;
      com.astra.gui.AstraScreen.round(ctx, x + 2, y + 3, cw, cardH, 0x50000000);
      com.astra.gui.AstraScreen.round(ctx, x, y, cw, cardH, hover ? 0xF0221B33 : 0xE8121019);
      com.astra.gui.AstraScreen.outline(ctx, x, y, cw, cardH, hover ? accent : accent & 0xFFFFFF | 0x90000000);
      Gui.texture(ctx, PREVIEW, x + pad, y + pad, w, h, w, h, -1);
      ctx.fill(x + pad, y + pad + h, x + pad + w, y + pad + h + 1, accent & 0xFFFFFF | 0x80000000);
      String status = copying ? "Copying\u2026" : copied ? "\u2714 Copied to the clipboard" : "\u2714 Saved";
      ctx.drawString(mc.font, mc.font.plainSubstrByWidth(status, w), x + pad, y + pad + h + 4, copied ? 0xFF7CE38B : 0xFFE6E6EE, false);
      String key = com.astra.AstraClient.screenshotKeyName();
      String hint = inMenu ? "Click to open it" : key.isEmpty() ? "Open the chat and click it" : key + ": open \u00b7 or click it in a menu";
      ctx.drawString(mc.font, mc.font.plainSubstrByWidth(hint, w), x + pad, y + pad + h + 14, 0xFF9A96AA, false);
      float left = 1.0F - Math.min(1.0F, age / (float)SHOW_MS);
      ctx.fill(x + 3, y + cardH - 2, x + 3 + (int)((cw - 6) * left), y + cardH - 1, accent);
   }

   /** Puts the picture on the clipboard (Windows). */
   public static boolean copy(Path png) {
      if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
         return false;
      }

      // Straight onto the Windows clipboard (JNA, in-process): no helper program.
      try {
         byte[] bytes = java.nio.file.Files.readAllBytes(png);
         java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(bytes));
         if (img == null) {
            return false;
         }

         // the game window owns the clipboard entry (Windows wants an owner window to accept the data)
         return com.astra.win.WinClipboard.write(img, bytes, com.astra.win.WinClipboard.gameWindow());
      } catch (Exception e) {
         AstraClient.LOGGER.info("Couldn't copy the screenshot: {}", e.toString());
         return false;
      }
   }
}
