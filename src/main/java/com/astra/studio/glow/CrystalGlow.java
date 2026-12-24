package com.astra.studio.glow;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.fun.Killstreak;
import com.astra.studio.perf.FpsSaver;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.Util;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import com.mojang.blaze3d.vertex.PoseStack.Pose;

public final class CrystalGlow {
   public static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/end_crystal/end_crystal.png");
   public static final Identifier HALO = Identifier.fromNamespaceAndPath("astrax", "textures/misc/crystal_glow.png");
   private static final int FALLBACK_COLOR = -39200;
   private static final float[] SCALES = new float[]{1.0F, 1.06F};
   private static final float[] STRENGTH = new float[]{0.6F, 0.25F};
   public static final int LAYERS = SCALES.length;
   private static int worldColor = -39200;
   private static String worldKey = "";
   private static int tickCounter;
   private static final Map<Identifier, Integer> PREVIEW_COLORS = new ConcurrentHashMap<>();

   public static float intensity() {
      ModConfig c = ModConfig.get();
      float base = AccessControl.isAllowed() && c.crystalGlowOn && !FpsSaver.off("glow") ? c.crystalGlow : 0.0F;
      if (Killstreak.crystalTint()) {
         float k = Killstreak.level() == 3 ? 1.3F + 0.3F * (float)Math.sin(Util.getMillis() / 180.0) : 1.25F;
         return Math.max(base, k);
      } else {
         return base;
      }
   }

   public static int tint(int layer, float intensity) {
      float f = Math.min(1.0F, STRENGTH[layer] * intensity);
      if (Killstreak.crystalTint()) {
         int k = Killstreak.color();
         return 0xFF000000 | Math.round((k >> 16 & 0xFF) * f) << 16 | Math.round((k >> 8 & 0xFF) * f) << 8 | Math.round((k & 0xFF) * f);
      } else {
         int c = Math.round(f * 255.0F);
         return 0xFF000000 | c << 16 | c << 8 | c;
      }
   }

   public static int haloTint(int coreColor, float intensity) {
      int alpha = Math.round(Math.min(1.0F, 0.9F * intensity) * 255.0F);
      return alpha << 24 | coreColor & 16777215;
   }

   public static float haloRadius(float intensity) {
      return 0.85F + 0.35F * Math.min(2.0F, intensity);
   }

   public static int worldColor() {
      return Killstreak.crystalTint() ? Killstreak.color() : worldColor;
   }

   public static int previewColor(Identifier texture) {
      return PREVIEW_COLORS.getOrDefault(texture, -39200);
   }

   public static void rememberPreviewColor(Identifier texture, NativeImage image) {
      PREVIEW_COLORS.put(texture, coreColor(image));
   }

   public static void forgetPreviewColors() {
      PREVIEW_COLORS.clear();
   }

   public static void tick(Minecraft client) {
      if (++tickCounter % 40 == 0 && client.getOverlay() == null) {
         String key = String.join(",", client.getResourcePackRepository().getSelectedIds());
         if (!key.equals(worldKey)) {
            worldKey = key;
            worldColor = client.getResourceManager().getResource(TEXTURE).map(r -> {
               try {
                  Integer x2;
                  try (InputStream in = r.open()) {
                     NativeImage img = NativeImage.read(in);

                     try {
                        x2 = coreColor(img);
                     } catch (Throwable var7) {
                        if (img != null) {
                           try {
                              img.close();
                           } catch (Throwable var6) {
                              var7.addSuppressed(var6);
                           }
                        }

                        throw var7;
                     }

                     if (img != null) {
                        img.close();
                     }
                  }

                  return x2;
               } catch (Exception var9) {
                  return -39200;
               }
            }).orElse(-39200);
         }
      }
   }

   static int coreColor(NativeImage img) {
      int s = Math.max(1, img.getWidth() / 64);
      double r = 0.0;
      double g = 0.0;
      double b = 0.0;
      double total = 0.0;

      for (int y = 0; y < 16 * s && y < img.getHeight(); y++) {
         for (int x = 32 * s; x < 64 * s && x < img.getWidth(); x++) {
            int c = img.getPixel(x, y);
            if (c >>> 24 >= 128) {
               int cr = c >> 16 & 0xFF;
               int cg = c >> 8 & 0xFF;
               int cb = c & 0xFF;
               int max = Math.max(cr, Math.max(cg, cb));
               int min = Math.min(cr, Math.min(cg, cb));
               double w = (max - min) / 255.0 * (max / 255.0) + 0.02;
               r += cr * w;
               g += cg * w;
               b += cb * w;
               total += w;
            }
         }
      }

      if (total < 0.5) {
         return -39200;
      } else {
         double max = Math.max(r, Math.max(g, b)) / total;
         if (max < 1.0) {
            return -39200;
         } else {
            double k = 255.0 / max;
            return 0xFF000000 | (int)Math.min(255.0, r / total * k) << 16 | (int)Math.min(255.0, g / total * k) << 8 | (int)Math.min(255.0, b / total * k);
         }
      }
   }

   public static void halo(VertexConsumer vc, Pose entry, float r, int color) {
      float[][] corners = new float[][]{{-r, -r, 0.0F, 1.0F}, {r, -r, 1.0F, 1.0F}, {r, r, 1.0F, 0.0F}, {-r, r, 0.0F, 0.0F}};

      for (int side = 0; side < 2; side++) {
         for (int i = 0; i < 4; i++) {
            float[] p = corners[side == 0 ? i : 3 - i];
            vc.addVertex(entry, p[0], p[1], 0.0F)
               .setColor(color)
               .setUv(p[2], p[3])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(entry, 0.0F, 0.0F, side == 0 ? 1.0F : -1.0F);
         }
      }
   }

   private CrystalGlow() {
   }

   public static final class CoreModel extends EndCrystalModel {
      private final int layer;

      public CoreModel(ModelPart root, int layer) {
         super(root);
         this.layer = layer;
      }

      public void setupAnim(EndCrystalRenderState state) {
         super.setupAnim(state);
         this.base.visible = false;
         this.outerGlass.skipDraw = true;
         this.innerGlass.skipDraw = true;
         this.cube.xScale = this.cube.xScale * CrystalGlow.SCALES[this.layer];
         this.cube.yScale = this.cube.yScale * CrystalGlow.SCALES[this.layer];
         this.cube.zScale = this.cube.zScale * CrystalGlow.SCALES[this.layer];
      }
   }
}
