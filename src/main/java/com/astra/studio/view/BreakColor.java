package com.astra.studio.view;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.mixin.RenderTypeAccessor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.LoggerFactory;

public final class BreakColor {
   private static final String PREFIX = "textures/block/destroy_stage_";
   private static volatile int generation;
   private static Boolean lastFlat;
   private static RenderPipeline ownPipeline;
   private static final RenderType[] OWN_TYPES = new RenderType[10];
   private static int builtKey;
   private static boolean built;

   public static boolean flat() {
      return ModConfig.get().breakColorOn && AccessControl.isAllowed();
   }

   public static void tick() {
      boolean now = flat();
      if (lastFlat != null && lastFlat != now) {
         refresh();
      }

      lastFlat = now;
   }

   public static void tint(Identifier id, NativeImage image) {
      if (id.getNamespace().equals("minecraft") && id.getPath().startsWith("textures/block/destroy_stage_")) {
         generation++;
         if (flat()) {
            int rgb = ModConfig.get().breakColor & 16777215;

            for (int y = 0; y < image.getHeight(); y++) {
               for (int x = 0; x < image.getWidth(); x++) {
                  int a = image.getPixel(x, y) >>> 24;
                  image.setPixel(x, y, a < 26 ? 0 : 0xFF000000 | rgb);
               }
            }
         }
      }
   }

   public static RenderType own(RenderType original) {
      if (!flat()) {
         return original;
      } else {
         int stage = ModelBakery.DESTROY_TYPES.indexOf(original);
         if (stage < 0) {
            return original;
         } else {
            try {
               if (!ensureOwnTextures()) {
                  return original;
               } else {
                  if (OWN_TYPES[stage] == null) {
                     if (ownPipeline == null) {
                        ownPipeline = RenderPipeline.builder(new Snippet[]{RenderPipelines.MATRICES_PROJECTION_SNIPPET})
                           .withLocation(Identifier.fromNamespaceAndPath("astrax", "pipeline/crumbling_flat"))
                           .withVertexShader("core/rendertype_crumbling")
                           .withFragmentShader(Identifier.fromNamespaceAndPath("astrax", "core/crumbling_flat"))
                           .withSampler("Sampler0")
                           .withBlend(BlendFunction.TRANSLUCENT)
                           .withDepthWrite(false)
                           .withVertexFormat(DefaultVertexFormat.BLOCK, Mode.QUADS)
                           .withDepthBias(-1.0F, -10.0F)
                           .build();
                     }

                     OWN_TYPES[stage] = RenderTypeAccessor.astra$create(
                        "astrax_crumbling_flat",
                        RenderSetup.builder(ownPipeline).withTexture("Sampler0", ownTexture(stage)).sortOnUpload().createRenderSetup()
                     );
                  }

                  return OWN_TYPES[stage];
               }
            } catch (RuntimeException var3) {
               LoggerFactory.getLogger("Astra").warn("[Astra] Eigene Abbau-Risse gehen nicht, nehme Minecrafts: {}", var3.toString());
               return original;
            }
         }
      }
   }

   private static Identifier ownTexture(int stage) {
      return Identifier.fromNamespaceAndPath("astrax", "break_flat/stage_" + stage);
   }

   private static boolean ensureOwnTextures() {
      Minecraft mc = Minecraft.getInstance();
      int key = 31 * (31 * (ModConfig.get().breakColor | 0xFF000000) + generation) + mc.getResourcePackRepository().getSelectedIds().hashCode();
      if (built && key == builtKey) {
         return true;
      } else {
         int rgb = ModConfig.get().breakColor & 16777215;
         NativeImage[] images = new NativeImage[10];

         try {
            for (int i = 0; i < 10; i++) {
               Optional<Resource> resource = mc.getResourceManager().getResource(Identifier.withDefaultNamespace("textures/block/destroy_stage_" + i + ".png"));
               if (resource.isEmpty()) {
                  for (NativeImage img : images) {
                     if (img != null) {
                        img.close();
                     }
                  }

                  return built;
               }

               try (InputStream in = resource.get().open()) {
                  images[i] = NativeImage.read(in);
               }

               NativeImage imgx = images[i];

               for (int y = 0; y < imgx.getHeight(); y++) {
                  for (int x = 0; x < imgx.getWidth(); x++) {
                     int a = imgx.getPixel(x, y) >>> 24;
                     imgx.setPixel(x, y, a < 26 ? 0 : 0xFF000000 | rgb);
                  }
               }
            }
         } catch (RuntimeException | IOException var12) {
            for (NativeImage imgx : images) {
               if (imgx != null) {
                  imgx.close();
               }
            }

            LoggerFactory.getLogger("Astra").warn("[Astra] Riss-Bilder nicht lesbar: {}", var12.toString());
            return built;
         }

         for (int i = 0; i < 10; i++) {
            mc.getTextureManager().register(ownTexture(i), Compat.previewTexture("break " + i, images[i]));
         }

         if (!built) {
            LoggerFactory.getLogger("Astra").info("[Astra] Eigene einfarbige Abbau-Risse aktiv (#{})", String.format("%06x", rgb));
         }

         builtKey = key;
         built = true;
         return true;
      }
   }

   public static void refresh() {
      generation++;
      Minecraft mc = Minecraft.getInstance();

      for (int i = 0; i < 10; i++) {
         mc.getTextureManager().release(Identifier.withDefaultNamespace("textures/block/destroy_stage_" + i + ".png"));
      }
   }

   public static int previewColor() {
      ModConfig c = ModConfig.get();
      return c.breakColorOn ? c.breakColor | 0xFF000000 : -1;
   }

   private BreakColor() {
   }
}
