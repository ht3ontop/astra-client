package com.astra;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * A photo as the sky: drawn as a big round wall with a lid around the camera in place of the vanilla
 * sky colour, the same way the End sky is drawn. The photo runs half way round and back (no seam), the
 * lid and floor take its top and bottom rows. Sun, moon and stars still show.
 */
public final class PhotoSky {
   private static final Identifier ID = Identifier.fromNamespaceAndPath("astra", "photo_sky");
   private static DynamicTexture texture;
   private static GpuBuffer box;
   private static boolean tried;
   public static boolean enabled = true;

   private PhotoSky() {
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("photo_sky.png");
   }

   public static boolean has() {
      return Files.isRegularFile(file());
   }

   /** Makes a photo the sky. Returns null or what went wrong. */
   public static String set(Path photo) {
      try {
         ImageColours.Pixels px = ImageColours.read(photo);
         int w = Math.min(2048, px.w());
         int h = Math.max(1, (int)((long)px.h() * w / px.w()));
         int[] scaled = PhotoFill.sample(px, w, h);
         for (int i = 0; i < scaled.length; i++) {
            scaled[i] |= 0xFF000000;
         }

         try (NativeImage img = WornArmour.toImage(scaled, w, h)) {
            Files.createDirectories(file().getParent());
            img.writeToFile(file());
         }

         reload();
         enabled = true;
         return null;
      } catch (Exception e) {
         return e.getMessage() == null ? e.toString() : e.getMessage();
      }
   }

   public static void remove() {
      try {
         Files.deleteIfExists(file());
      } catch (Exception ignored) {
      }

      reload();
   }

   private static void reload() {
      tried = false;
      if (texture != null) {
         Minecraft.getInstance().getTextureManager().release(ID);
         texture = null;
      }
   }

   private static boolean ready() {
      // Inside Minecraft's sky pass (26.3) nothing may be uploaded: the photo is loaded on the tick.
      if (outerPass == null) {
         load();
      }

      return enabled && texture != null;
   }

   /** Every client tick: loads the photo outside of rendering (needed on 26.3). */
   public static void tick() {
      if (enabled) {
         load();
      }
   }

   /** The photo for the menu preview: id, width, height; null when there is none. */
   public static Object[] preview() {
      load();
      return texture == null ? null : new Object[]{ID, size[0], size[1]};
   }

   private static final int[] size = new int[2];

   private static void load() {
      if (!tried) {
         tried = true;
         if (has()) {
            try {
               NativeImage img = NativeImage.read(Files.readAllBytes(file()));
               size[0] = img.getWidth();
               size[1] = img.getHeight();
               texture = com.astra.compat.Gui.dynamicTexture("photo sky", img);
               Minecraft.getInstance().getTextureManager().register(ID, texture);
            } catch (Exception e) {
               AstraClient.LOGGER.warn("Couldn't load the photo sky: {}", e.toString());
               texture = null;
            }
         }
      }
   }

   /**
    * Minecraft's own sky render pass while it is open (26.3 draws the sky disc inside one and allows
    * no second pass meanwhile; SkyRenderingMixin sets it). Null = open an own pass.
    */
   public static RenderPass outerPass;

   /** Opens an own render pass, or uses Minecraft's open one (then it isn't closed here). */
   static RenderPass pass(String name, com.mojang.blaze3d.pipeline.RenderTarget target) {
      return outerPass != null ? outerPass : RenderSystem.getDevice()
         .createCommandEncoder()
         .createRenderPass(() -> name, target.getColorTextureView(), OptionalInt.empty(), target.getDepthTextureView(), OptionalDouble.empty());
   }

   static void done(RenderPass pass) {
      if (pass != outerPass) {
         pass.close();
      }
   }

   /** Draws the photo sky; returns false when there is none (then the vanilla sky draws as usual). */
   public static boolean render() {
      if (!ready()) {
         return false;
      }

      if (box == null) {
         box = buildBox();
      }

      RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
      GpuBuffer indexBuffer = indices.getBuffer(QUADS * 6);
      var target = Minecraft.getInstance().getMainRenderTarget();
      GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
         .writeTransform(RenderSystem.getModelViewMatrix(), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f());
      RenderPass pass = pass("Astra photo sky", target);
      try {
         pass.setPipeline(RenderPipelines.END_SKY);
         RenderSystem.bindDefaultUniforms(pass);
         pass.setUniform("DynamicTransforms", transforms);
         pass.bindTexture("Sampler0", texture.getTextureView(), texture.getSampler());
         pass.setVertexBuffer(0, box);
         pass.setIndexBuffer(indexBuffer, indices.type());
         pass.drawIndexed(0, 0, QUADS * 6, 1);
      } finally {
         done(pass);
      }

      return true;
   }

   private static final int SEGMENTS = 48;
   /** Quads in the sky mesh: the round wall, plus the lid and floor drawn from both sides. */
   private static final int QUADS = SEGMENTS * 5;

   private static GpuBuffer buildBox() {
      float r = 100.0F;
      float h = 60.0F;
      try (ByteBufferBuilder alloc = ByteBufferBuilder.exactlySized(QUADS * 4 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
         BufferBuilder b = new BufferBuilder(alloc, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
         Matrix4f m = new Matrix4f();
         int white = -1;
         for (int i = 0; i < SEGMENTS; i++) {
            double a0 = -Math.PI + 2.0 * Math.PI * i / SEGMENTS;
            double a1 = -Math.PI + 2.0 * Math.PI * (i + 1) / SEGMENTS;
            float x0 = (float)Math.cos(a0) * r;
            float z0 = (float)Math.sin(a0) * r;
            float x1 = (float)Math.cos(a1) * r;
            float z1 = (float)Math.sin(a1) * r;
            // Half way round the photo goes left to right, the other half back again, so there is no seam.
            float u0 = u(i);
            float u1 = u(i + 1);
            b.addVertex(m, x0, h, z0).setUv(u0, 0.0F).setColor(white);
            b.addVertex(m, x0, -h, z0).setUv(u0, 1.0F).setColor(white);
            b.addVertex(m, x1, -h, z1).setUv(u1, 1.0F).setColor(white);
            b.addVertex(m, x1, h, z1).setUv(u1, 0.0F).setColor(white);
            // Lid (top row of the photo) and floor (bottom row), each from both sides.
            for (int side = 0; side < 2; side++) {
               float y = side == 0 ? h : -h;
               float v = side == 0 ? 0.002F : 0.998F;
               b.addVertex(m, x0, y, z0).setUv(u0, v).setColor(white);
               b.addVertex(m, 0.0F, y, 0.0F).setUv(0.5F, v).setColor(white);
               b.addVertex(m, 0.0F, y, 0.0F).setUv(0.5F, v).setColor(white);
               b.addVertex(m, x1, y, z1).setUv(u1, v).setColor(white);
               if (side == 0) {
                  b.addVertex(m, x1, y, z1).setUv(u1, v).setColor(white);
                  b.addVertex(m, 0.0F, y, 0.0F).setUv(0.5F, v).setColor(white);
                  b.addVertex(m, 0.0F, y, 0.0F).setUv(0.5F, v).setColor(white);
                  b.addVertex(m, x0, y, z0).setUv(u0, v).setColor(white);
               }
            }

            b.addVertex(m, x1, -h, z1).setUv(u1, 0.998F).setColor(white);
            b.addVertex(m, 0.0F, -h, 0.0F).setUv(0.5F, 0.998F).setColor(white);
            b.addVertex(m, 0.0F, -h, 0.0F).setUv(0.5F, 0.998F).setColor(white);
            b.addVertex(m, x0, -h, z0).setUv(u0, 0.998F).setColor(white);
         }

         try (MeshData mesh = b.buildOrThrow()) {
            return RenderSystem.getDevice().createBuffer(() -> "Astra photo sky", 40, mesh.vertexBuffer());
         }
      }
   }

   private static float u(int segment) {
      float t = (float)segment / SEGMENTS * 2.0F;
      return t <= 1.0F ? t : 2.0F - t;
   }
}
