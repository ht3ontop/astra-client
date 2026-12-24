package com.astra.studio.ui;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Backgrounds {
   private static final Logger LOGGER = LoggerFactory.getLogger("Astra");
   private static final int MAX_SIZE = 2048;
   public static final List<Backgrounds.Builtin> BUILTIN = List.of(
      new Backgrounds.Builtin("builtin:abendrot", "Sunset", "Abendrot"),
      new Backgrounds.Builtin("builtin:sternennacht", "Starry Night", "Sternennacht"),
      new Backgrounds.Builtin("builtin:polarlicht", "Aurora", "Polarlicht"),
      new Backgrounds.Builtin("builtin:nebel", "Astra Nebula", "Astra Nebel"),
      new Backgrounds.Builtin("builtin:blauer_himmel", "Blue Sky", "Blauer Himmel")
   );
   private static final Object LOADING = new Object();
   private static final Object FAILED = new Object();
   private static final Map<String, Object> CACHE = new ConcurrentHashMap<>();
   private static final AtomicInteger COUNTER = new AtomicInteger();
   private static final ExecutorService LOADER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Astra Background");
      t.setDaemon(true);
      return t;
   });
   public static final String STICKER = "sticker:";

   public static boolean isBuiltin(String name) {
      return name.startsWith("builtin:");
   }

   public static List<String> list() {
      Path dir = ModConfig.backgroundsDir();
      if (!Files.isDirectory(dir)) {
         return List.of();
      } else {
         try {
            List var2;
            try (Stream<Path> files = Files.list(dir)) {
               var2 = files.filter(Backgrounds::isImage).sorted(Comparator.comparingLong(Backgrounds::modified)).map(p -> p.getFileName().toString()).toList();
            }

            return var2;
         } catch (IOException var6) {
            return List.of();
         }
      }
   }

   public static boolean isImage(Path p) {
      String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
      return Files.isRegularFile(p) && (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg"));
   }

   private static long modified(Path p) {
      try {
         return Files.getLastModifiedTime(p).toMillis();
      } catch (IOException var2) {
         return 0L;
      }
   }

   public static List<String> importFiles(List<Path> files) {
      List<String> added = new ArrayList<>();

      try {
         Files.createDirectories(ModConfig.backgroundsDir());
      } catch (IOException var9) {
         LOGGER.warn("Hintergrund-Ordner fehlt: {}", var9.toString());
         return added;
      }

      for (Path src : files) {
         if (isImage(src)) {
            String name = src.getFileName().toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
            Path target = ModConfig.backgroundsDir().resolve(name);
            int i = 2;

            while (Files.exists(target)) {
               int dot = name.lastIndexOf(46);
               target = ModConfig.backgroundsDir().resolve(name.substring(0, dot) + "_" + i++ + name.substring(dot));
            }

            try {
               Files.copy(src, target, StandardCopyOption.COPY_ATTRIBUTES);
               Files.setLastModifiedTime(target, FileTime.fromMillis(System.currentTimeMillis()));
               added.add(target.getFileName().toString());
            } catch (IOException var8) {
               LOGGER.warn("Bild {} konnte nicht importiert werden: {}", src, var8.toString());
            }
         }
      }

      return added;
   }

   public static List<String> importStickers(List<Path> files) {
      List<String> added = new ArrayList<>();
      Path dir = ModConfig.stickersDir();

      try {
         Files.createDirectories(dir);
      } catch (IOException var10) {
         LOGGER.warn("Deko-Ordner fehlt: {}", var10.toString());
         return added;
      }

      for (Path src : files) {
         if (isImage(src)) {
            String name = src.getFileName().toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
            Path target = dir.resolve(name);
            int i = 2;

            while (Files.exists(target)) {
               int dot = name.lastIndexOf(46);
               target = dir.resolve(name.substring(0, dot) + "_" + i++ + name.substring(dot));
            }

            try {
               Files.copy(src, target, StandardCopyOption.COPY_ATTRIBUTES);
               added.add("sticker:" + target.getFileName().toString());
            } catch (IOException var9) {
               LOGGER.warn("Bild {} konnte nicht importiert werden: {}", src, var9.toString());
            }
         }
      }

      return added;
   }

   private static Path fileOf(String name) {
      return name.startsWith("sticker:") ? ModConfig.stickersDir().resolve(name.substring("sticker:".length())) : ModConfig.backgroundsDir().resolve(name);
   }

   public static void delete(String name) {
      try {
         Files.deleteIfExists(fileOf(name));
      } catch (IOException var3) {
         LOGGER.warn("Bild {} konnte nicht geloescht werden: {}", name, var3.toString());
      }

      if (CACHE.remove(name) instanceof Backgrounds.Image img) {
         Minecraft.getInstance().getTextureManager().release(img.id());
      }
   }

   public static Backgrounds.Image get(String name) {
      Object cached = CACHE.get(name);
      if (cached instanceof Backgrounds.Image img) {
         return img;
      } else if (cached != null) {
         return null;
      } else {
         CACHE.put(name, LOADING);
         LOADER.execute(() -> load(name));
         return null;
      }
   }

   public static boolean failed(String name) {
      return CACHE.get(name) == FAILED;
   }

   private static void load(String name) {
      NativeImage image;
      try {
         image = decode(readBytes(name));
      } catch (Exception var3) {
         LOGGER.warn("Bild {} konnte nicht geladen werden: {}", name, var3.toString());
         CACHE.put(name, FAILED);
         return;
      }

      Minecraft client = Minecraft.getInstance();
      client.execute(() -> {
         Identifier id = Identifier.fromNamespaceAndPath("astrax", "background/" + COUNTER.incrementAndGet());
         client.getTextureManager().register(id, Compat.smoothTexture(name, image));
         CACHE.put(name, new Backgrounds.Image(id, image.getWidth(), image.getHeight()));
      });
   }

   private static byte[] readBytes(String name) throws IOException {
      if (!isBuiltin(name)) {
         return Files.readAllBytes(fileOf(name));
      } else {
         String path = "assets/astrax/backgrounds/" + name.substring("builtin:".length()) + ".jpg";
         Path p = (Path)((ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow())
            .findPath(path)
            .orElseThrow(() -> new IOException("fehlt: " + path));
         return Files.readAllBytes(p);
      }
   }

   private static NativeImage decode(byte[] bytes) throws IOException {
      ByteBuffer data = MemoryUtil.memAlloc(bytes.length);

      NativeImage var36;
      try {
         MemoryStack stack = MemoryStack.stackPush();

         try {
            data.put(bytes).flip();
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer comp = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(data, w, h, comp, 4);
            if (pixels == null) {
               throw new IOException(STBImage.stbi_failure_reason());
            }

            try {
               int sw = w.get(0);
               int sh = h.get(0);
               float f = Math.min(1.0F, Math.min(2048.0F / sw, 2048.0F / sh));
               int tw = Math.max(1, Math.round(sw * f));
               int th = Math.max(1, Math.round(sh * f));
               NativeImage out = new NativeImage(tw, th, false);

               for (int y = 0; y < th; y++) {
                  int sy = Math.min(sh - 1, (int)(y / f));

                  for (int x = 0; x < tw; x++) {
                     int sx = Math.min(sw - 1, (int)(x / f));
                     int i = (sy * sw + sx) * 4;
                     int r = pixels.get(i) & 255;
                     int g = pixels.get(i + 1) & 255;
                     int b = pixels.get(i + 2) & 255;
                     int a = pixels.get(i + 3) & 255;
                     out.setPixel(x, y, a << 24 | r << 16 | g << 8 | b);
                  }
               }

               var36 = out;
            } finally {
               STBImage.stbi_image_free(pixels);
            }
         } catch (Throwable var34) {
            if (stack != null) {
               try {
                  stack.close();
               } catch (Throwable var32) {
                  var34.addSuppressed(var32);
               }
            }

            throw var34;
         }

         if (stack != null) {
            stack.close();
         }
      } finally {
         MemoryUtil.memFree(data);
      }

      return var36;
   }

   public static void drawCover(GuiGraphics ctx, Backgrounds.Image img, int x, int y, int w, int h) {
      drawCover(ctx, img, x, y, w, h, -1);
   }

   public static void drawCover(GuiGraphics ctx, Backgrounds.Image img, int x, int y, int w, int h, int color) {
      float boxAspect = (float)w / h;
      float imgAspect = (float)img.width() / img.height();
      int u = 0;
      int v = 0;
      int rw = img.width();
      int rh = img.height();
      if (imgAspect > boxAspect) {
         rw = Math.max(1, Math.round(img.height() * boxAspect));
         u = (img.width() - rw) / 2;
      } else {
         rh = Math.max(1, Math.round(img.width() / boxAspect));
         v = (img.height() - rh) / 2;
      }

      ctx.blit(RenderPipelines.GUI_TEXTURED, img.id(), x, y, u, v, w, h, rw, rh, img.width(), img.height(), color);
   }

   public static void drawInPanel(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
      ModConfig c = ModConfig.get();
      if (!c.background.isEmpty()) {
         Backgrounds.Image img = get(c.background);
         if (img != null) {
            int cut = 10;
            drawClipped(ctx, img, c.darken, x1, y1, x2, y2, x1 + 1, y1 + cut, x2 - 1, y2 - cut);

            for (int i = 0; i < cut; i++) {
               drawClipped(ctx, img, c.darken, x1, y1, x2, y2, x1 + cut - i, y1 + i, x2 - 1, y1 + i + 1);
               drawClipped(ctx, img, c.darken, x1, y1, x2, y2, x1 + 1, y2 - 1 - i, x2 - (cut - i), y2 - i);
            }
         }
      }
   }

   private static void drawClipped(GuiGraphics ctx, Backgrounds.Image img, float darken, int x1, int y1, int x2, int y2, int sx1, int sy1, int sx2, int sy2) {
      if (sx2 > sx1 && sy2 > sy1) {
         ctx.enableScissor(sx1, sy1, sx2, sy2);
         drawCover(ctx, img, x1, y1, x2 - x1, y2 - y1);
         if (darken > 0.005F) {
            ctx.fill(x1, y1, x2, y2, Theme.withAlpha(-16777216, darken));
         }

         ctx.disableScissor();
      }
   }

   private Backgrounds() {
   }

   public record Builtin(String key, String label, String labelDe) {
   }

   public record Image(Identifier id, int width, int height) {
   }
}
