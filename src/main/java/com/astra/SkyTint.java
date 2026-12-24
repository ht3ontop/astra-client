package com.astra;

import com.astra.compat.Gui;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

public final class SkyTint {
   private static final Pattern SKY = Pattern.compile("^assets/[^/]+/(optifine/sky|mcpatcher/sky|fabricskyboxes|celestial|skyboxify)/.+\\.png$", 2);
   private static final List<String> VANILLA = List.of(
      "environment/end_sky.png",
      "environment/celestial/sun.png",
      "environment/celestial/moon/full_moon.png",
      "environment/celestial/moon/waning_gibbous.png",
      "environment/celestial/moon/third_quarter.png",
      "environment/celestial/moon/waning_crescent.png",
      "environment/celestial/moon/new_moon.png",
      "environment/celestial/moon/waxing_crescent.png",
      "environment/celestial/moon/first_quarter.png",
      "environment/celestial/moon/waxing_gibbous.png"
   );
   private static final int PREVIEW = 48;
   private static int[] previewBase;
   private static List<String> previewPacks;

   private SkyTint() {
   }

   public static IntUnaryOperator activeOp() {
      String id = AstraConfig.get(Category.SKY);
      if (id == null) {
         return null;
      }

      if (id.startsWith("recolour:")) {
         return opFor(Variant.RecolourVariant.of(id));
      }

      if (!id.startsWith("style:")) {
         return null;
      }

      Styles.Style s = Styles.byId(id.substring(6));
      return s == null ? null : s.op();
   }

   public static IntUnaryOperator opFor(Variant v) {
      if (v instanceof Variant.StyleVariant sv) {
         return sv.style.op();
      } else if (v instanceof Variant.RecolourVariant rv) {
         int target = rv.color;
         return c -> Variant.RecolourVariant.recolour(c, target);
      } else {
         return null;
      }
   }

   private static List<ExternalPack> enabledPacks() {
      Minecraft client = Minecraft.getInstance();
      Map<String, ExternalPack> byName = new LinkedHashMap<>();

      for (ExternalPack p : ExternalPack.scan(client.getResourcePackDirectory())) {
         byName.put(p.fileName, p);
      }

      return client.options
         .resourcePacks
         .stream()
         .filter(id -> id.startsWith("file/") && !id.equals("file/astra"))
         .map(id -> byName.get(id.substring(5)))
         .filter(Objects::nonNull)
         .toList();
   }

   public static Map<String, ExternalPack> skyFiles() {
      Map<String, ExternalPack> files = new LinkedHashMap<>();

      for (ExternalPack p : enabledPacks()) {
         for (String rel : p.list(r -> SKY.matcher(r).matches() || isVanillaSky(r))) {
            files.put(rel, p);
         }
      }

      return files;
   }

   private static boolean isVanillaSky(String rel) {
      return rel.startsWith("assets/minecraft/textures/") && VANILLA.contains(rel.substring("assets/minecraft/textures/".length()));
   }

   public static int write(Path packRoot, IntUnaryOperator op) {
      Map<String, ExternalPack> files = skyFiles();
      int n = 0;

      for (Entry<String, ExternalPack> e : files.entrySet()) {
         try {
            byte[] b = e.getValue().readFile(e.getKey());
            if (b != null && writeTinted(packRoot.resolve(e.getKey()), b, op)) {
               n++;
            }
         } catch (Exception ex) {
            AstraClient.LOGGER.warn("Couldn't recolour sky image {}: {}", e.getKey(), ex.toString());
         }
      }

      for (String v : VANILLA) {
         String rel = "assets/minecraft/textures/" + v;
         if (!files.containsKey(rel)) {
            try {
               byte[] b = Variant.readVanilla(v);
               if (b != null && writeTinted(packRoot.resolve(rel), b, op)) {
                  n++;
               }
            } catch (Exception ex) {
               AstraClient.LOGGER.warn("Couldn't recolour {}: {}", v, ex.toString());
            }
         }
      }

      return n;
   }

   private static boolean writeTinted(Path dest, byte[] png, IntUnaryOperator op) throws IOException {
      try (NativeImage img = NativeImage.read(png)) {
         tint(img, op);
         Files.createDirectories(dest.getParent());
         img.writeToFile(dest);
         return true;
      }
   }

   static void tint(NativeImage img, IntUnaryOperator op) {
      for (int y = 0; y < img.getHeight(); y++) {
         for (int x = 0; x < img.getWidth(); x++) {
            int c = Gui.px(img, x, y);
            if (c >>> 24 != 0) {
               Gui.setPx(img, x, y, op.applyAsInt(c));
            }
         }
      }
   }

   public static synchronized NativeImage preview(IntUnaryOperator op) {
      List<String> packs = List.copyOf(Minecraft.getInstance().options.resourcePacks);
      if (previewBase == null || !packs.equals(previewPacks)) {
         previewBase = sample();
         previewPacks = packs;
      }

      NativeImage out = new NativeImage(48, 48, true);

      for (int y = 0; y < 48; y++) {
         for (int x = 0; x < 48; x++) {
            int c = previewBase[y * 48 + x];
            Gui.setPx(out, x, y, op != null ? op.applyAsInt(c) : c);
         }
      }

      return out;
   }

   private static int[] sample() {
      int s = 48;
      int[] px = new int[s * s];
      NativeImage src = null;

      try {
         for (Entry<String, ExternalPack> e : skyFiles().entrySet()) {
            if (SKY.matcher(e.getKey()).matches()) {
               byte[] b = e.getValue().readFile(e.getKey());
               if (b != null) {
                  src = NativeImage.read(b);
                  break;
               }
            }
         }
      } catch (Exception var7) {
      }

      for (int y = 0; y < s; y++) {
         for (int x = 0; x < s; x++) {
            if (src != null) {
               int fw = Math.max(1, src.getWidth() / 3);
               int fh = Math.max(1, src.getHeight() / 2);
               px[y * s + x] = Gui.px(src, x * fw / s, y * fh / s) | 0xFF000000;
            } else {
               px[y * s + x] = lerp(-8869889, -4138753, (float)y / s);
            }
         }
      }

      if (src != null) {
         src.close();
      }

      return px;
   }

   private static int lerp(int a, int b, float f) {
      int r = (int)((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * f);
      int g = (int)((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * f);
      int bl = (int)((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * f);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }
}
