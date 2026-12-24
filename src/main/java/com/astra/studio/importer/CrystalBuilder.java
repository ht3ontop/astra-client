package com.astra.studio.importer;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import com.astra.studio.StyleCatalog;
import com.astra.studio.access.Vault;
import com.astra.studio.fun.StyleColors;
import net.minecraft.client.Minecraft;

public final class CrystalBuilder {
   public static final String TEXTURE = "assets/minecraft/textures/entity/end_crystal/end_crystal.png";
   public static final String BEAM = "assets/minecraft/textures/entity/end_crystal/end_crystal_beam.png";

   public static BufferedImage texture(StyleCatalog.Style style) {
      try {
         if (style != null) {
            Path root = StyleColors.root(style);
            Path p = root == null ? null : root.resolve("assets/minecraft/textures/entity/end_crystal/end_crystal.png");
            if (p != null && Files.isRegularFile(p)) {
               try (InputStream in = Vault.open(p)) {
                  BufferedImage img = ImageIO.read(in);
                  if (img != null) {
                     return firstFrame(img);
                  }
               }
            }
         }

         try (InputStream inx = Minecraft.class.getResourceAsStream("/assets/minecraft/textures/entity/end_crystal/end_crystal.png")) {
            return inx != null ? firstFrame(ImageIO.read(inx)) : null;
         }
      } catch (Exception var10) {
         return null;
      }
   }

   private static BufferedImage firstFrame(BufferedImage img) {
      int h = img.getWidth() / 2;
      return img.getHeight() > h && h > 0 ? img.getSubimage(0, 0, img.getWidth(), h) : img;
   }

   public static BufferedImage combine(BufferedImage frame, BufferedImage core) {
      int w = Math.max(frame.getWidth(), core.getWidth());
      w = Math.max(64, w);
      int h = w / 2;
      BufferedImage out = new BufferedImage(w, h, 2);
      Graphics2D g = out.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
      g.drawImage(frame, 0, 0, w, h, null);
      g.setComposite(AlphaComposite.Clear);
      g.fillRect(w / 2, 0, w / 2, h / 2);
      g.setComposite(AlphaComposite.SrcOver);
      int cw = core.getWidth();
      int ch = core.getHeight();
      g.drawImage(core, w / 2, 0, w, h / 2, cw / 2, 0, cw, ch / 2, null);
      g.dispose();
      return out;
   }

   public static Map<String, byte[]> files(BufferedImage combined, StyleCatalog.Style frame, StyleCatalog.Style iconFrom) throws IOException {
      Map<String, byte[]> out = new LinkedHashMap<>();
      Path frameRoot = frame == null ? null : StyleColors.root(frame);
      if (frameRoot != null && Files.isRegularFile(frameRoot.resolve("assets/minecraft/textures/entity/end_crystal/end_crystal_beam.png"))) {
         out.put(
            "assets/minecraft/textures/entity/end_crystal/end_crystal_beam.png",
            Vault.readAllBytes(frameRoot.resolve("assets/minecraft/textures/entity/end_crystal/end_crystal_beam.png"))
         );
      }

      Path iconRoot = iconFrom == null ? null : StyleColors.root(iconFrom);
      if (iconRoot != null) {
         try (Stream<Path> files = Files.walk(iconRoot)) {
            for (Path p : (Iterable<Path>)files::iterator) {
               if (Files.isRegularFile(p)) {
                  String rel = iconRoot.relativize(p).toString().replace('\\', '/');
                  if (rel.startsWith("assets/") && !rel.startsWith("assets/minecraft/textures/entity/end_crystal/")) {
                     out.put(rel, Vault.readAllBytes(p));
                  }
               }
            }
         }
      }

      ByteArrayOutputStream png = new ByteArrayOutputStream();
      ImageIO.write(combined, "png", png);
      out.put("assets/minecraft/textures/entity/end_crystal/end_crystal.png", png.toByteArray());
      return out;
   }

   private CrystalBuilder() {
   }
}
