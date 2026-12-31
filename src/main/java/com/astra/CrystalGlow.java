package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Styles › Crystal › Glow: two copies of the crystal's core drawn as moving light (energy swirl, the second one a
 * bit bigger) plus a soft halo facing the camera in the core's colour. The colour comes from the crystal texture you
 * use (Auto), or the one you picked. Strength 0-100% = intensity 0-2.
 */
public final class CrystalGlow {
   public static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/end_crystal/end_crystal.png");
   public static final Identifier HALO = Identifier.fromNamespaceAndPath("astra", "textures/misc/crystal_glow.png");
   private static final int FALLBACK_COLOR = 0xFFFF6CE0;
   private static final float[] SCALES = {1.0F, 1.06F};
   private static final float[] STRENGTH = {0.6F, 0.25F};
   public static final int LAYERS = SCALES.length;
   private static int worldColor = FALLBACK_COLOR;
   private static int tickCounter;
   /** The texture's colour must be read again (set at start and by every resource reload, see AstraClient). */
   private static volatile boolean dirty = true;

   private CrystalGlow() {
   }

   public static float intensity() {
      if (!Effects.crystalCoreGlow || !Plus.allowed(Group.END_CRYSTALS, null)) {
         return 0.0F;
      }
      return Math.max(0, Math.min(100, Effects.crystalCoreStrength)) / 50.0F;
   }

   /** The picked colour, or the crystal texture's own (Auto). */
   public static int coreColor() {
      return (Effects.crystalCoreColor & 0xFFFFFF) == 0 ? worldColor : 0xFF000000 | Effects.crystalCoreColor;
   }

   public static int tint(int layer, float intensity) {
      float f = Math.min(1.0F, STRENGTH[layer] * intensity);
      if ((Effects.crystalCoreColor & 0xFFFFFF) != 0) {
         int k = Effects.crystalCoreColor;
         return 0xFF000000 | Math.round((k >> 16 & 0xFF) * f) << 16 | Math.round((k >> 8 & 0xFF) * f) << 8 | Math.round((k & 0xFF) * f);
      }
      int c = Math.round(f * 255.0F);
      return 0xFF000000 | c << 16 | c << 8 | c;
   }

   public static int haloTint(int coreColor, float intensity) {
      int alpha = Math.round(Math.min(1.0F, 0.9F * intensity) * 255.0F);
      return alpha << 24 | coreColor & 0xFFFFFF;
   }

   public static float haloRadius(float intensity) {
      return 0.85F + 0.35F * Math.min(2.0F, intensity);
   }

   /** A resource reload happened (crystal styles and packs change the texture only that way): read its colour again. */
   public static void markDirty() {
      dirty = true;
   }

   /** Every 2 seconds: the core colour of the crystal texture in use, read again only after a resource reload. */
   public static void tick(Minecraft client) {
      if (++tickCounter % 40 != 0 || client.getOverlay() != null || !Effects.crystalCoreGlow || !dirty) {
         return;
      }
      dirty = false;
      worldColor = client.getResourceManager().getResource(TEXTURE).map(r -> {
         try (InputStream in = r.open(); NativeImage img = NativeImage.read(in)) {
            return coreColor(img);
         } catch (Exception e) {
            return FALLBACK_COLOR;
         }
      }).orElse(FALLBACK_COLOR);
   }

   public static int colourOf(NativeImage img) {
      return coreColor(img);
   }

   static int coreColor(NativeImage img) {
      int s = Math.max(1, img.getWidth() / 64);
      double r = 0.0, g = 0.0, b = 0.0, total = 0.0;
      for (int y = 0; y < 16 * s && y < img.getHeight(); y++) {
         for (int x = 32 * s; x < 64 * s && x < img.getWidth(); x++) {
            int c = img.getPixel(x, y);
            if (c >>> 24 < 128) {
               continue;
            }
            int cr = c >> 16 & 0xFF, cg = c >> 8 & 0xFF, cb = c & 0xFF;
            int max = Math.max(cr, Math.max(cg, cb));
            int min = Math.min(cr, Math.min(cg, cb));
            double w = (max - min) / 255.0 * (max / 255.0) + 0.02;
            r += cr * w;
            g += cg * w;
            b += cb * w;
            total += w;
         }
      }
      if (total < 0.5) {
         return FALLBACK_COLOR;
      }
      double max = Math.max(r, Math.max(g, b)) / total;
      if (max < 1.0) {
         return FALLBACK_COLOR;
      }
      double k = 255.0 / max;
      return 0xFF000000 | (int)Math.min(255.0, r / total * k) << 16 | (int)Math.min(255.0, g / total * k) << 8 | (int)Math.min(255.0, b / total * k);
   }

   public static void halo(VertexConsumer vc, PoseStack.Pose entry, float r, int color) {
      float[][] corners = {{-r, -r, 0.0F, 1.0F}, {r, -r, 1.0F, 1.0F}, {r, r, 1.0F, 0.0F}, {-r, r, 0.0F, 0.0F}};
      for (int side = 0; side < 2; side++) {
         for (int i = 0; i < 4; i++) {
            float[] p = corners[side == 0 ? i : 3 - i];
            vc.addVertex(entry, p[0], p[1], 0.0F).setColor(color).setUv(p[2], p[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0)
               .setNormal(entry, 0.0F, 0.0F, side == 0 ? 1.0F : -1.0F);
         }
      }
   }

   /** Only the core of the crystal (no base, no glass frames), a bit bigger for the outer layer. */
   public static final class CoreModel extends EndCrystalModel {
      private final int layer;

      public CoreModel(ModelPart root, int layer) {
         super(root);
         this.layer = layer;
      }

      @Override
      public void setupAnim(EndCrystalRenderState state) {
         super.setupAnim(state);
         this.base.visible = false;
         this.outerGlass.skipDraw = true;
         this.innerGlass.skipDraw = true;
         this.cube.xScale *= SCALES[this.layer];
         this.cube.yScale *= SCALES[this.layer];
         this.cube.zScale *= SCALES[this.layer];
      }
   }
}
