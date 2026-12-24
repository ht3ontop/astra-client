package com.astra.studio.view;

import java.io.InputStream;
import java.util.Set;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.hit.HitColor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class AncientColor {
   private static final Set<String> SPRITES = Set.of("minecraft:block/ancient_debris_side", "minecraft:block/ancient_debris_top");
   private static final Identifier SIDE = Identifier.withDefaultNamespace("textures/block/ancient_debris_side.png");
   private static final Identifier PREVIEW_ORIGINAL = Identifier.fromNamespaceAndPath("astrax", "ancient_preview_original");
   private static final Identifier PREVIEW_COLORED = Identifier.fromNamespaceAndPath("astrax", "ancient_preview_colored");
   public static final HitColor.Choice[] CHOICES = new HitColor.Choice[]{
      new HitColor.Choice(-53714, "Red", "Rot"),
      new HitColor.Choice(-30166, "Orange", "Orange"),
      new HitColor.Choice(-11205, "Gold", "Gold"),
      new HitColor.Choice(-12131494, "Green", "Grün"),
      new HitColor.Choice(-13639440, "Cyan", "Cyan"),
      new HitColor.Choice(-12747777, "Blue", "Blau"),
      new HitColor.Choice(-6595329, "Purple", "Lila"),
      new HitColor.Choice(-45136, "Pink", "Pink"),
      new HitColor.Choice(-1, "White", "Weiß")
   };
   private static volatile String builtKey;
   private static String previewKey = "";
   private static int previewW = 16;
   private static int previewH = 16;

   public static boolean active() {
      return ModConfig.get().ancientOn && AccessControl.isAllowed();
   }

   private static String key() {
      ModConfig c = ModConfig.get();
      return active() ? Integer.toHexString(c.ancientColor & 16777215) + "/" + Math.round(c.ancientStrength * 100.0F) : "off";
   }

   public static void onSpriteLoaded(Identifier name, NativeImage image) {
      if (SPRITES.contains(name.toString())) {
         builtKey = key();
         if (active()) {
            ModConfig c = ModConfig.get();
            recolor(image, c.ancientColor, c.ancientStrength);
         }
      }
   }

   public static boolean needsReload() {
      String built = builtKey;
      return built != null && !built.equals(key());
   }

   static void recolor(NativeImage img, int color, float strength) {
      int w = img.getWidth();
      int h = img.getHeight();
      double sum = 0.0;
      int n = 0;

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int p = img.getPixel(x, y);
            if (p >>> 24 >= 16) {
               sum += lum(p);
               n++;
            }
         }
      }

      double k = 0.72 / Math.max(0.05, n == 0 ? 0.5 : sum / n);
      int cr = color >> 16 & 0xFF;
      int cg = color >> 8 & 0xFF;
      int cb = color & 0xFF;

      for (int y = 0; y < h; y++) {
         for (int xx = 0; xx < w; xx++) {
            int p = img.getPixel(xx, y);
            int a = p >>> 24;
            if (a != 0) {
               double v = lum(p) * k;
               double r;
               double g;
               double b;
               if (v <= 1.0) {
                  r = cr * v;
                  g = cg * v;
                  b = cb * v;
               } else {
                  double t = Math.min(1.0, (v - 1.0) * 0.9);
                  r = cr + (255 - cr) * t;
                  g = cg + (255 - cg) * t;
                  b = cb + (255 - cb) * t;
               }

               int or = p >> 16 & 0xFF;
               int og = p >> 8 & 0xFF;
               int ob = p & 0xFF;
               r = or + (r - or) * strength;
               g = og + (g - og) * strength;
               b = ob + (b - ob) * strength;
               img.setPixel(xx, y, a << 24 | clamp(r) << 16 | clamp(g) << 8 | clamp(b));
            }
         }
      }
   }

   private static double lum(int p) {
      return (0.299 * (p >> 16 & 0xFF) + 0.587 * (p >> 8 & 0xFF) + 0.114 * (p & 0xFF)) / 255.0;
   }

   private static int clamp(double v) {
      return (int)Math.max(0L, Math.min(255L, Math.round(v)));
   }

   public static void drawPreview(GuiGraphics ctx, int x, int y, int size, int gap) {
      Minecraft mc = Minecraft.getInstance();
      ModConfig c = ModConfig.get();
      String k = Integer.toHexString(c.ancientColor) + "/" + Math.round(c.ancientStrength * 100.0F) + "/" + String.join(",", mc.getResourcePackRepository().getSelectedIds());
      if (!k.equals(previewKey)) {
         previewKey = k;
         NativeImage original = load(mc);
         NativeImage colored = load(mc);
         if (original == null || colored == null) {
            return;
         }

         previewW = original.getWidth();
         previewH = original.getHeight();
         recolor(colored, c.ancientColor, c.ancientStrength);
         mc.getTextureManager().register(PREVIEW_ORIGINAL, Compat.previewTexture("ancient original", original));
         mc.getTextureManager().register(PREVIEW_COLORED, Compat.previewTexture("ancient colored", colored));
      }

      int frame = Math.min(previewW, previewH);
      ctx.blit(RenderPipelines.GUI_TEXTURED, PREVIEW_ORIGINAL, x, y, 0.0F, 0.0F, size, size, frame, frame, previewW, previewH);
      ctx.blit(RenderPipelines.GUI_TEXTURED, PREVIEW_COLORED, x + size + gap, y, 0.0F, 0.0F, size, size, frame, frame, previewW, previewH);
   }

   private static NativeImage load(Minecraft mc) {
      return mc.getResourceManager().getResource(SIDE).map(r -> {
         try {
            NativeImage t$;
            try (InputStream in = r.open()) {
               t$ = NativeImage.read(in);
            }

            return t$;
         } catch (Exception var6) {
            return null;
         }
      }).orElse(null);
   }

   private AncientColor() {
   }
}
