package com.astra;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The six "prestige" cosmetics built from the approved drafts (2026-12-24): Eclipse Wings, Gravity Aura, Silk Aura,
 * Void Greatsword (back), Crown of Blades (hat) and Kintsugi Mask (face). Data "model3d" names the model.
 * Everything is drawn in the drafts' own space: 1 unit = 1 skin pixel, y up, +z = the player's front; for the head
 * the neck is y 0 and the face z 4, for the body and auras the feet are y 0 and the neck y 24.
 * Static meshes come from assets/astra/prestige/*.bin (tools/gen_prestige.py, painted reflections baked in);
 * ribbons, tiles and rings are made here. Nothing is allocated per vertex; the Gravity Aura only reads blocks
 * and draws copies of them, the world itself is never touched.
 */
public class PrestigeCosmetics extends RenderLayer<AvatarRenderState, PlayerModel> {
   public static final String ECLIPSE = "eclipse_wings";
   public static final String GRAVITY = "gravity_aura";
   public static final String SILK = "silk_aura";
   public static final String SWORD = "void_greatsword";
   public static final String CROWN = "crown_of_blades";
   public static final String MASK = "kintsugi_mask";
   private static final String[] KINDS = {"hat", "face", "back", "wings", "aura"};
   private static final int FULL = 0xF000F0;
   private static final float TAU = (float)(Math.PI * 2);
   /** Game test: a fixed animation time in seconds (negative = the clock). */
   public static double testTime = -1.0;

   public PrestigeCosmetics(RenderLayerParent<AvatarRenderState, PlayerModel> ctx) {
      super(ctx);
   }

   public static boolean has(Cosmetics.Cosmetic c) {
      if (c == null || !c.data().has("model3d")) {
         return false;
      }

      String m = c.data().get("model3d").getAsString();
      return m.equals(ECLIPSE) || m.equals(GRAVITY) || m.equals(SILK) || m.equals(SWORD) || m.equals(CROWN) || m.equals(MASK);
   }

   /** How much closer (above 1) or farther the Wardrobe card camera goes for this item than for its kind. */
   public static float cardScale(Cosmetics.Cosmetic c) {
      if (!has(c)) {
         return 1.0F;
      }

      return switch (c.data().get("model3d").getAsString()) {
         case ECLIPSE -> 0.66F;
         case SWORD -> 0.72F;
         case MASK -> 1.45F;
         case GRAVITY -> 0.82F;
         case CROWN -> 0.92F;
         default -> 1.0F;
      };
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yaw, float pitch) {
      if (com.astra.PerfLimits.farCosmetic(state)) {
         return;
      }

      UUID owner = com.astra.AstraRenderState.owner(state);
      if (owner == null || state.isInvisible) {
         return;
      }

      double t = testTime >= 0.0 ? testTime : (System.nanoTime() % 1_000_000_000_000L) / 1.0E9 + (owner.hashCode() & 255) * 0.07;
      try {
         for (String kind : KINDS) {
            Cosmetics.Cosmetic c = Cosmetics.wornFor(state, owner, kind);
            if (has(c)) {
               this.draw(c.data().get("model3d").getAsString(), matrices, queue, light, state, owner, (float)t);
            }
         }
      } catch (RuntimeException e) {
         // a broken model must never crash the frame
      }
   }

   private void draw(String model, PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, UUID owner, float t) {
      boolean card = Cosmetics.PREVIEW_STATE.containsKey(state);
      matrices.pushPose();
      switch (model) {
         case CROWN, MASK -> {
            this.getParentModel().head.translateAndRotate(matrices);
            if (!state.headEquipment.isEmpty()) {
               matrices.translate(0.0F, -0.07F, 0.0F);
               matrices.scale(1.14F, 1.14F, 1.14F);
            }

            matrices.scale(0.0625F, -0.0625F, -0.0625F);
            if (model.equals(CROWN)) {
               crown(matrices, queue, light, t);
            } else {
               mask(matrices, queue, light, t, state.distanceToCameraSq > 256.0);
            }
         }
         case ECLIPSE, SWORD -> {
            if (model.equals(ECLIPSE) && state.chestEquipment.is(Items.ELYTRA)) {
               break;
            }

            this.getParentModel().body.translateAndRotate(matrices);
            CosmeticPhysics.Motion motion = CosmeticPhysics.of(owner);
            CosmeticPhysics.swing(matrices, motion, model.equals(SWORD) ? 0.35F : 0.25F);
            matrices.scale(0.0625F, -0.0625F, -0.0625F);
            boolean cape = state.showCape && state.skin != null && state.skin.cape() != null || Cosmetics.wornFor(state, owner, "cape") != null;
            float out = (state.chestEquipment.isEmpty() ? 0.0F : 1.1F) + (cape ? 1.3F : 0.0F);
            matrices.translate(0.0F, -24.0F, -out);
            if (model.equals(ECLIPSE)) {
               eclipse(matrices, queue, light, t);
            } else {
               sword(matrices, queue, light, t);
            }
         }
         case SILK -> {
            matrices.scale(0.0625F, -0.0625F, -0.0625F);
            matrices.translate(0.0F, -24.0F, 0.0F);
            silk(matrices, queue, light, t);
         }
         case GRAVITY -> {
            matrices.scale(0.0625F, -0.0625F, -0.0625F);
            matrices.translate(0.0F, -24.0F, 0.0F);
            gravity(matrices, queue, light, t, state, owner, card);
         }
         default -> {
         }
      }

      matrices.popPose();
   }

   // ------------------------------------------------------------------------------------------------------
   // Drawing helpers: a part transform (M for points, N for normals) on top of the entry, set per part.

   private static final Matrix4f M = new Matrix4f();
   private static final Matrix3f N = new Matrix3f();
   private static final Vector3f P = new Vector3f();
   private static final Vector3f NV = new Vector3f();

   private static void begin(PoseStack.Pose e) {
      M.set(e.pose());
      N.set(e.normal());
   }

   private static void move(float x, float y, float z) {
      M.translate(x, y, z);
   }

   /** Three.js order: rotation XYZ (matrix Rx * Ry * Rz). */
   private static void turn(float rx, float ry, float rz) {
      M.rotateXYZ(rx, ry, rz);
      N.rotateXYZ(rx, ry, rz);
   }

   private static void mirrorX(float s) {
      M.scale(s, 1.0F, 1.0F);
      N.scale(s, 1.0F, 1.0F);
   }

   private static void vert(VertexConsumer vc, float x, float y, float z, int col, float u, float v, int light, float nx, float ny, float nz) {
      M.transformPosition(x, y, z, P);
      N.transform(nx, ny, nz, NV);
      float l = NV.length();
      if (l > 1.0E-6F) {
         NV.div(l);
      }

      vc.addVertex(P.x, P.y, P.z, col, u, v, OverlayTexture.NO_OVERLAY, light, NV.x, NV.y, NV.z);
   }

   /** A vertex lit only by the light map (its normal points straight up in the world: full cardinal light). */
   private static void flat(VertexConsumer vc, float x, float y, float z, int col, float u, float v, int light) {
      M.transformPosition(x, y, z, P);
      vc.addVertex(P.x, P.y, P.z, col, u, v, OverlayTexture.NO_OVERLAY, light, 0.0F, 1.0F, 0.0F);
   }

   private static void quad(VertexConsumer vc, float[] a, int col, int light) {
      for (int i = 0; i < 4; i++) {
         flat(vc, a[i * 3], a[i * 3 + 1], a[i * 3 + 2], col, 0.5F, 0.5F, light);
      }
   }

   /** All triangles of a mesh (as quads with the last corner twice). */
   private static void mesh(VertexConsumer vc, Mesh m, int light) {
      float[] p = m.p;
      float[] n = m.n;
      for (int i = 0; i < m.count; i += 3) {
         for (int k = 0; k < 4; k++) {
            int j = i + Math.min(k, 2);
            vert(vc, p[j * 3], p[j * 3 + 1], p[j * 3 + 2], m.c[j], m.uv[j * 2], m.uv[j * 2 + 1], light, n[j * 3], n[j * 3 + 1], n[j * 3 + 2]);
         }
      }
   }

   /** A mesh with one colour per vertex given by the caller (dynamic light), lit by the light map only. */
   private static void meshColored(VertexConsumer vc, Mesh m, int[] cols, int light) {
      float[] p = m.p;
      for (int i = 0; i < m.count; i += 3) {
         for (int k = 0; k < 4; k++) {
            int j = i + Math.min(k, 2);
            flat(vc, p[j * 3], p[j * 3 + 1], p[j * 3 + 2], cols[j], 0.5F, 0.5F, light);
         }
      }
   }

   /** A ring (torus) of glow round the y axis (flat = horizontal) or round z (upright). */
   private static void ring(VertexConsumer vc, float r, float tw, float th, int segs, boolean upright, int col) {
      for (int i = 0; i < segs; i++) {
         float a0 = TAU * i / segs;
         float a1 = TAU * (i + 1) / segs;
         for (int k = 0; k < 4; k++) {
            float b0 = TAU * k / 4;
            float b1 = TAU * (k + 1) / 4;
            ringPt(vc, r, tw, th, a0, b0, upright, col);
            ringPt(vc, r, tw, th, a1, b0, upright, col);
            ringPt(vc, r, tw, th, a1, b1, upright, col);
            ringPt(vc, r, tw, th, a0, b1, upright, col);
         }
      }
   }

   private static void ringPt(VertexConsumer vc, float r, float tw, float th, float a, float b, boolean upright, int col) {
      float rr = r + tw * (float)Math.cos(b);
      float h = th * (float)Math.sin(b);
      float c = (float)Math.cos(a);
      float s = (float)Math.sin(a);
      if (upright) {
         flat(vc, rr * c, rr * s, h, col, 0.5F, 0.5F, FULL);
      } else {
         flat(vc, rr * c, h, rr * s, col, 0.5F, 0.5F, FULL);
      }
   }

   /** A soft light (glow texture) as a square in the xy plane (upright) or xz plane. */
   private static void soft(VertexConsumer vc, float x, float y, float z, float size, boolean upright, int col) {
      float h = size / 2.0F;
      if (upright) {
         flat(vc, x - h, y - h, z, col, 0.0F, 1.0F, FULL);
         flat(vc, x + h, y - h, z, col, 1.0F, 1.0F, FULL);
         flat(vc, x + h, y + h, z, col, 1.0F, 0.0F, FULL);
         flat(vc, x - h, y + h, z, col, 0.0F, 0.0F, FULL);
      } else {
         flat(vc, x - h, y, z - h, col, 0.0F, 1.0F, FULL);
         flat(vc, x + h, y, z - h, col, 1.0F, 1.0F, FULL);
         flat(vc, x + h, y, z + h, col, 1.0F, 0.0F, FULL);
         flat(vc, x - h, y, z + h, col, 0.0F, 0.0F, FULL);
      }
   }

   /** Additive colour: rgb scaled by k (the glow pipeline adds it). */
   private static int add(int rgb, float k) {
      k = Math.max(0.0F, Math.min(1.0F, k));
      int r = Math.round((rgb >> 16 & 0xFF) * k);
      int g = Math.round((rgb >> 8 & 0xFF) * k);
      int b = Math.round((rgb & 0xFF) * k);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static int mix(int a, int b, float k) {
      k = Math.max(0.0F, Math.min(1.0F, k));
      int r = Math.round((a >> 16 & 0xFF) * (1 - k) + (b >> 16 & 0xFF) * k);
      int g = Math.round((a >> 8 & 0xFF) * (1 - k) + (b >> 8 & 0xFF) * k);
      int bl = Math.round((a & 0xFF) * (1 - k) + (b & 0xFF) * k);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   private static float clamp(float x) {
      return Math.max(0.0F, Math.min(1.0F, x));
   }

   private static float ease(float x) {
      x = clamp(x);
      return x * x * (3 - 2 * x);
   }

   private static float sin(float x) {
      return (float)Math.sin(x);
   }

   private static float cos(float x) {
      return (float)Math.cos(x);
   }

   // ------------------------------------------------------------------------------------------------------
   // Textures and render types

   private static Identifier white() {
      return SongPanel.white();
   }

   private static RenderType solid() {
      return RenderTypes.entityCutoutNoCull(white());
   }

   private static RenderType glow() {
      return com.astra.studio.glow.AdditiveGlow.of(white());
   }

   private static RenderType shadeType;

   /** Plain alpha blend that writes no depth (the Eclipse moon disc): it may darken what is behind it, never hide it. */
   private static RenderType shade() {
      if (shadeType == null) {
         RenderPipeline pipe = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET).withLocation("pipeline/astra_prestige_shade")
            .withCull(false).withDepthWrite(false).withBlend(BlendFunction.TRANSLUCENT).build();
         shadeType = RenderType.create("astra_prestige_shade", RenderSetup.builder(pipe).withTexture("Sampler0", white()).useLightmap().useOverlay().sortOnUpload().createRenderSetup());
      }

      return shadeType;
   }

   private static Identifier softTex;
   private static Identifier coronaTex;

   private static RenderType softGlow() {
      if (softTex == null) {
         NativeImage img = new NativeImage(64, 64, false);
         for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
               float d = (float)Math.hypot(x + 0.5 - 32, y + 0.5 - 32) / 32.0F;
               // the drafts' sprite: white, 53% at a quarter of the radius, gone at the edge
               float v = d >= 1.0F ? 0.0F : (d < 0.25F ? 1.0F - (1.0F - 0.53F) * d / 0.25F : 0.53F * (1.0F - (d - 0.25F) / 0.75F));
               int c = Math.round(v * v * 255.0F);
               com.astra.compat.Gui.setPx(img, x, y, c << 24 | c << 16 | c << 8 | c);
            }
         }

         softTex = Identifier.fromNamespaceAndPath("astra", "prestige_soft");
         Minecraft.getInstance().getTextureManager().register(softTex, com.astra.studio.compat.Compat.smoothTexture("Astra prestige soft", img));
      }

      return com.astra.studio.glow.AdditiveGlow.soft(softTex);
   }

   /** The eclipse's corona: rays streaming out of a thin ring (as in the draft), premultiplied pale gold. */
   private static RenderType corona() {
      if (coronaTex == null) {
         int w = 128;
         NativeImage img = new NativeImage(w, w, false);
         float c = w / 2.0F;
         float r0 = c * 0.5F;
         for (int y = 0; y < w; y++) {
            for (int x = 0; x < w; x++) {
               float dx = x + 0.5F - c;
               float dy = y + 0.5F - c;
               float d = (float)Math.hypot(dx, dy) / r0;
               float a = (float)Math.atan2(dy, dx);
               float ray = 0.62F + 0.2F * sin(a * 2 + 0.6F) + 0.12F * sin(a * 7 + 1) + 0.06F * sin(a * 19);
               float v = d < 1 ? (float)Math.exp((d - 1) * 38) * 0.5F : (float)Math.exp(-(d - 1) * 4.0F) * ray * 1.5F * clamp((2 - d) * 3);
               v = clamp(v);
               int al = Math.round(v * 255);
               com.astra.compat.Gui.setPx(img, x, y, al << 24 | Math.round(v * 255) << 16 | Math.round(v * 226) << 8 | Math.round(v * 170));
            }
         }

         coronaTex = Identifier.fromNamespaceAndPath("astra", "prestige_corona");
         Minecraft.getInstance().getTextureManager().register(coronaTex, com.astra.studio.compat.Compat.smoothTexture("Astra prestige corona", img));
      }

      return com.astra.studio.glow.AdditiveGlow.soft(coronaTex);
   }

   // ------------------------------------------------------------------------------------------------------
   // Meshes from the jar

   static final class Mesh {
      String role;
      int layer;
      float[] meta = new float[4];
      int count;
      float[] p;
      float[] n;
      int[] c;
      float[] uv;
   }

   private static final Map<String, List<Mesh>> MESHES = new HashMap<>();

   static List<Mesh> meshes(String name) {
      return MESHES.computeIfAbsent(name, k -> {
         List<Mesh> out = new ArrayList<>();
         try (InputStream raw = PrestigeCosmetics.class.getResourceAsStream("/assets/astra/prestige/" + k + ".bin")) {
            if (raw == null) {
               return out;
            }

            DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new GZIPInputStream(raw)));
            int n = in.readInt();
            for (int i = 0; i < n; i++) {
               Mesh m = new Mesh();
               m.role = in.readUTF();
               m.layer = in.readByte();
               for (int j = 0; j < 4; j++) {
                  m.meta[j] = in.readFloat();
               }

               m.count = in.readInt();
               m.p = new float[m.count * 3];
               m.n = new float[m.count * 3];
               m.c = new int[m.count];
               m.uv = new float[m.count * 2];
               for (int v = 0; v < m.count; v++) {
                  for (int j = 0; j < 3; j++) {
                     m.p[v * 3 + j] = in.readFloat();
                  }

                  for (int j = 0; j < 3; j++) {
                     m.n[v * 3 + j] = in.readFloat();
                  }

                  m.c[v] = in.readInt();
                  m.uv[v * 2] = in.readFloat();
                  m.uv[v * 2 + 1] = in.readFloat();
               }

               out.add(m);
            }
         } catch (Exception e) {
            AstraClient.LOGGER.warn("Couldn't read the prestige model {}: {}", k, e.toString());
         }

         return out;
      });
   }

   // ------------------------------------------------------------------------------------------------------
   // Crown of Blades: 26 slim steel points float over a thin ice-white ring, highest at the front, in a slow wave.

   private static void crown(PoseStack matrices, SubmitNodeCollector queue, int light, float t) {
      List<Mesh> blades = meshes("crown");
      float cy = 6.75F + sin(t * TAU / 6) * 0.18F;
      queue.submitCustomGeometry(matrices, solid(), (e, vc) -> {
         for (Mesh m : blades) {
            float a = m.meta[0];
            float w = (1 + cos(a - t * TAU / 6)) / 2;
            begin(e);
            move(0.0F, cy, 0.0F);
            turn(-0.05F, 0.0F, 0.0F);
            turn(0.0F, a, 0.0F);
            move(0.0F, 0.45F + w * w * 1.35F, 7.2F);
            turn(0.1F, 0.0F, 0.0F);
            mesh(vc, m, light);
         }
      });
      queue.submitCustomGeometry(matrices, glow(), (e, vc) -> {
         begin(e);
         move(0.0F, cy, 0.0F);
         turn(-0.05F, 0.0F, 0.0F);
         ring(vc, 7.2F, 0.075F, 0.075F, 64, false, 0xFFEAF3FF);
         ring(vc, 7.2F, 0.2F, 0.3F, 64, false, add(0x7FB0FF, 0.32F));
      });
   }

   // ------------------------------------------------------------------------------------------------------
   // Kintsugi Mask: black lacquer half mask, raised gold seams; light runs along the gold every 6 s.

   private static int[] runCols = new int[0];
   private static int[] softCols = new int[0];

   private static float runGrad(float x) {
      // 0..0.3 dark, 0.46 deep gold, 0.5 pale gold, 0.54 deep gold, 0.7.. dark (clamped at the ends)
      x = clamp(x);
      if (x <= 0.3F || x >= 0.7F) {
         return 0.0F;
      }

      float d = Math.abs(x - 0.5F);
      return d < 0.04F ? 1.0F - d / 0.04F * 0.55F : 0.45F * (1.0F - (d - 0.04F) / 0.16F);
   }

   private static int runColor(float k) {
      // dark gold (8a4d10) to pale (fff3cf) along the brightness
      return k < 0.45F ? add(0x8A4D10, k / 0.45F) : mix(0x8A4D10, 0xFFF3CF, (k - 0.45F) / 0.55F);
   }

   private static void mask(PoseStack matrices, SubmitNodeCollector queue, int light, float t, boolean far) {
      List<Mesh> parts = meshes("mask");
      queue.submitCustomGeometry(matrices, solid(), (e, vc) -> {
         begin(e);
         for (Mesh m : parts) {
            if (m.layer == 0 && !(far && m.role.equals("rim"))) {
               mesh(vc, m, light);
            }
         }
      });
      if (far) {
         return;
      }

      float k = (float)(t % 6.0) / 6.0F;
      float off = 0.8F - clamp(k / 0.7F) * 1.6F;
      queue.submitCustomGeometry(matrices, glow(), (e, vc) -> {
         begin(e);
         for (Mesh m : parts) {
            if (m.role.equals("run")) {
               if (runCols.length < m.count) {
                  runCols = new int[m.count];
               }

               for (int v = 0; v < m.count; v++) {
                  runCols[v] = runColor(runGrad(m.uv[v * 2] + off));
               }

               meshColored(vc, m, runCols, FULL);
            } else if (m.role.equals("soft")) {
               if (softCols.length < m.count) {
                  softCols = new int[m.count];
               }

               for (int v = 0; v < m.count; v++) {
                  float across = 1.0F - Math.abs(m.uv[v * 2 + 1] - 0.5F) * 2.0F;
                  int c = runColor(runGrad(m.uv[v * 2] + off));
                  softCols[v] = add(c & 0xFFFFFF, 0.42F * across);
               }

               meshColored(vc, m, softCols, FULL);
            }
         }
      });
   }

   // ------------------------------------------------------------------------------------------------------
   // Eclipse Wings: broken obsidian plates with a gold rim, a thin pale gold ring and corona behind the shoulders;
   // the shards breathe apart and together over 8 s.

   private static final float ECL_C = 23.0F;

   private static void eclipse(PoseStack matrices, SubmitNodeCollector queue, int light, float t) {
      List<Mesh> shards = meshes("eclipse");
      float w = TAU / 8.0F;
      float br = 0.5F - 0.5F * cos(t * w);
      for (int layer = 0; layer < 2; layer++) {
         int ly = layer;
         // the gold edges are opaque in the draft too: drawn solid at full brightness so they read in daylight
         queue.submitCustomGeometry(matrices, solid(), (e, vc) -> {
            for (int s = 1; s >= -1; s -= 2) {
               for (Mesh m : shards) {
                  if (m.layer != ly) {
                     continue;
                  }

                  int i = (int)m.meta[0];
                  float cx = m.meta[1];
                  float cy = m.meta[2];
                  boolean big = m.meta[3] > 0.5F;
                  float l = (float)Math.hypot(cx, cy - ECL_C);
                  float k = 0.5F - 0.5F * cos(t * w - i * 0.22F);
                  float d = k * (big ? 2.2F : 2.6F) - 0.5F;
                  begin(e);
                  move(0.0F, 0.0F, -4.6F);
                  turn(0.0F, s * (0.16F + 0.05F * sin(t * w)), 0.0F);
                  mirrorX(s);
                  move(cx + cx / l * d, cy + (cy - ECL_C) / l * d, -k * (i % 2 == 1 ? 0.9F : 0.2F));
                  turn(0.05F * k * (i % 2 == 1 ? 1 : -1), 0.1F * k * (i % 3 - 1), 0.035F * k * (i % 2 == 1 ? 1 : -1));
                  mesh(vc, m, ly == 0 ? light : FULL);
               }
            }
         });
      }

      float ry = ECL_C + 0.25F * sin(t * w);
      float op = 0.85F + 0.15F * br;
      float spin = 0.12F * sin(t * w);
      // the darkened disc inside the ring (the "moon"). It must not write depth: seen from behind it sits between the
      // camera and the player, and a depth-writing disc hid the armour layers drawn after it (bare skin showed).
      queue.submitCustomGeometry(matrices, shade(), (e, vc) -> {
         begin(e);
         move(0.0F, ry, -6.5F);
         for (int i = 0; i < 32; i++) {
            float a0 = TAU * i / 32;
            float a1 = TAU * (i + 1) / 32;
            int col = 0x4708070B;
            flat(vc, 0, 0, 0, col, 0.5F, 0.5F, light);
            flat(vc, 9.6F * cos(a0), 9.6F * sin(a0), 0, col, 0.5F, 0.5F, light);
            flat(vc, 9.6F * cos(a1), 9.6F * sin(a1), 0, col, 0.5F, 0.5F, light);
            flat(vc, 9.6F * cos(a1), 9.6F * sin(a1), 0, col, 0.5F, 0.5F, light);
         }
      });
      queue.submitCustomGeometry(matrices, corona(), (e, vc) -> {
         begin(e);
         move(0.0F, ry, -6.7F);
         turn(0.0F, 0.0F, spin);
         int c = add(0xFFFFFF, op);
         // twice: one additive pass of the corona vanished against a daytime sky
         soft(vc, 0, 0, 0, 38.4F, true, c);
         soft(vc, 0, 0, 0, 34.0F, true, c);
      });
      // the ring: an opaque cream core (as in the draft) with a warm additive halo round it
      queue.submitCustomGeometry(matrices, solid(), (e, vc) -> {
         begin(e);
         move(0.0F, ry, -7.0F);
         ring(vc, 9.6F, 0.22F, 0.22F, 72, true, 0xFFFFE6B0);
      });
      queue.submitCustomGeometry(matrices, glow(), (e, vc) -> {
         begin(e);
         move(0.0F, ry, -7.05F);
         ring(vc, 9.6F, 0.5F, 0.5F, 72, true, add(0xFFC878, 0.55F));
      });
   }

   // ------------------------------------------------------------------------------------------------------
   // Void Greatsword: a huge faceted obsidian blade worn diagonally, one hairline crack, violet-white light
   // travelling along it every 6 s.

   private static int[] crackCols = new int[0];
   private static int[] haloCols = new int[0];
   private static float[] crackCentres;

   private static void swordFrame(PoseStack.Pose e, float t) {
      begin(e);
      move(0.0F, 18.0F, -3.9F);
      turn(0.0F, (float)Math.PI, 0.0F);
   }

   private static void swordBlade(PoseStack.Pose e, float t) {
      swordFrame(e, t);
      move(2.6F, -1.1F, 0.0F);
      turn(0.0F, 0.0F, (float)Math.PI * 0.728F + sin(t * (float)Math.PI / 3) * 0.008F);
      move(0.0F, -11.5F, 0.0F);
   }

   private static void sword(PoseStack matrices, SubmitNodeCollector queue, int light, float t) {
      List<Mesh> parts = meshes("sword");
      queue.submitCustomGeometry(matrices, solid(), (e, vc) -> {
         for (Mesh m : parts) {
            if (m.layer == 0) {
               if (m.role.equals("strap")) {
                  swordFrame(e, t);
               } else {
                  swordBlade(e, t);
               }

               mesh(vc, m, light);
            }
         }
      });
      float y = -9.0F + 73.0F * (float)(t % 6.0) / 6.0F;
      queue.submitCustomGeometry(matrices, glow(), (e, vc) -> {
         swordBlade(e, t);
         for (Mesh m : parts) {
            switch (m.role) {
               case "edge" -> meshColored(vc, m, fill(m, 0xFFB8B6CE), FULL);
               case "crack", "crackhalo" -> {
                  boolean halo = m.role.equals("crackhalo");
                  int[] cols = halo ? haloCols : crackCols;
                  if (cols.length < m.count) {
                     cols = new int[m.count];
                     if (halo) {
                        haloCols = cols;
                     } else {
                        crackCols = cols;
                     }
                  }

                  for (int v = 0; v < m.count; v++) {
                     float d = v / 6 - y;
                     float k = d > 0 ? (float)Math.exp(-d * d / 5) : (float)Math.exp(-d * d / 130);
                     cols[v] = halo ? add(mix(0x1C1238, 0x6B4FD0, k) & 0xFFFFFF, Math.max(k, 0.12F)) : mix(0x8A72D8, 0xFFFFFF, Math.min(1, 0.16F + k));
                  }

                  meshColored(vc, m, cols, FULL);
                  if (!halo && crackCentres == null) {
                     int segs = m.count / 6;
                     float[] c = new float[segs * 2];
                     for (int s = 0; s < segs; s++) {
                        float sx = 0;
                        float sy = 0;
                        for (int j = 0; j < 6; j++) {
                           sx += m.p[(s * 6 + j) * 3];
                           sy += m.p[(s * 6 + j) * 3 + 1];
                        }

                        c[s * 2] = sx / 6;
                        c[s * 2 + 1] = sy / 6;
                     }

                     crackCentres = c;
                  }
               }
               default -> {
               }
            }
         }
      });
      // the travelling spark and its violet light on the blade
      float f = ease((y + 4) / 8) * (1 - ease((y - 40) / 8));
      if (f > 0.01F && crackCentres != null) {
         float[] c = crackCentres;
         int segs = c.length / 2;
         float v = Math.max(0.0F, Math.min(segs - 1.001F, y));
         int n = (int)v;
         float q = v - n;
         float gx = c[n * 2] + (c[n * 2 + 2] - c[n * 2]) * q;
         float gy = c[n * 2 + 1] + (c[n * 2 + 3] - c[n * 2 + 1]) * q;
         queue.submitCustomGeometry(matrices, softGlow(), (e, vc) -> {
            swordBlade(e, t);
            soft(vc, gx, gy, 1.8F, 7.0F, true, add(0x8F6CFF, 0.38F * f));
            soft(vc, gx, gy, 1.6F, 24.0F, true, add(0xA78BFF, 0.22F * f));
         });
      }
   }

   private static int[] fillCols = new int[0];

   private static int[] fill(Mesh m, int col) {
      if (fillCols.length < m.count) {
         fillCols = new int[m.count];
      }

      java.util.Arrays.fill(fillCols, 0, m.count, col);
      return fillCols;
   }

   // ------------------------------------------------------------------------------------------------------
   // Silk Aura: two ivory ribbons with a gold hem wind slowly round the player, open tips above the head.

   private static final int RN = 96;
   private static final float[] RU = {-1.0F, -0.86F, -0.52F, -0.17F, 0.17F, 0.52F, 0.86F, 1.0F};
   private static final float[] HALO = {-2.3F, -1.1F, 0.0F, 1.1F, 2.3F};
   private static final float[] HL = {0.0F, 0.5F, 1.0F, 0.5F, 0.0F};
   private static final float[] RC = new float[(RN + 3) * 3];
   private static final float[] RW = new float[(RN + 1) * 3];
   private static final float[] RS = new float[RN + 1];
   private static final float[] RG = new float[RN + 1];
   private static final float[] RQ = new float[RN + 1];

   private static void ribbonPath(float side, float ph, float lift, float t) {
      for (int i = 0; i < RN + 3; i++) {
         float s = (i - 1) / (float)RN;
         float w = t * 0.55F + ph;
         float an = -1.25F + s * 6.35F + 0.13F * sin(s * 5 - w);
         float r = 16.6F - 4.2F * sin((float)Math.PI * Math.min(1, s * 1.18F)) + 1.1F * sin(s * 9 - w * 1.3F) + s * s * 2.2F;
         RC[i * 3] = side * sin(an) * r;
         RC[i * 3 + 1] = 2.6F + lift + 34 * (s * 0.55F + s * s * (3 - 2 * s) * 0.45F) + 1.25F * sin(s * 11 - w * 1.6F) * (0.4F + s);
         RC[i * 3 + 2] = cos(an) * r;
      }

      for (int i = 0; i <= RN; i++) {
         float s = i / (float)RN;
         int j = (i + 1) * 3;
         float tx = RC[j + 3] - RC[j - 3];
         float ty = RC[j + 4] - RC[j - 2];
         float tz = RC[j + 5] - RC[j - 1];
         float l = 1 / (float)Math.sqrt(tx * tx + ty * ty + tz * tz);
         tx *= l;
         ty *= l;
         tz *= l;
         l = 1 / (float)Math.sqrt(RC[j] * RC[j] + RC[j + 2] * RC[j + 2]);
         float nx = RC[j] * l;
         float nz = RC[j + 2] * l;
         float bx = ty * nz;
         float by = tz * nx - tx * nz;
         float bz = -ty * nx;
         l = 1 / (float)Math.sqrt(bx * bx + by * by + bz * bz);
         bx *= l;
         by *= l;
         bz *= l;
         float tw = 0.2F + 0.95F * sin(s * 8.6F - t * 0.42F + ph * 1.7F) + 0.24F * sin(s * 21 - t * 0.8F);
         float c = cos(tw);
         float d = sin(tw);
         float wx = bx * c + nx * d;
         float wy = by * c;
         float wz = bz * c + nz * d;
         float h = 1.95F * (float)Math.pow(Math.max(0, sin((float)Math.PI * s)), 0.6) + 0.05F;
         RW[i * 3] = wx * h;
         RW[i * 3 + 1] = wy * h;
         RW[i * 3 + 2] = wz * h;
         float fx = ty * wz - tz * wy;
         float fy = tz * wx - tx * wz;
         float fz = tx * wy - ty * wx;
         float f = Math.abs(fx * 0.35F + fy * 0.62F + fz * 0.7F);
         RS[i] = 0.74F + 0.2F * f + 0.22F * (float)Math.pow(f, 7);
         RG[i] = (float)Math.pow(0.5 + 0.5 * Math.sin(s * 8 - t * 0.75F + ph), 10);
         RQ[i] = 0.17F * Math.min(1, h) * (0.55F + 0.45F * f + RG[i] * 0.8F);
      }
   }

   private static void ribbonCloth(VertexConsumer vc, float t, int light) {
      for (int i = 0; i < RN; i++) {
         int a = (i + 1) * 3;
         int b = a + 3;
         int e = i * 3;
         int f = e + 3;
         for (int k = 0; k < 7; k++) {
            float u = RU[k];
            float w = RU[k + 1];
            float fold = 0.86F + 0.2F * sin(k * 1.15F + i * 0.09F * 150 / RN - t * 0.5F);
            boolean hem = k == 0 || k == 6;
            float sh = RS[i] * (hem ? 1.05F : fold) * (0.975F + 0.025F * ((i * 7 + k * 3) % 4) / 3.0F) + RG[i] * 0.2F;
            float r = Math.min(1, sh * (hem ? 0.9F : 1.0F));
            float g = Math.min(1, sh * (hem ? 0.68F : 0.95F));
            float bl = Math.min(1, sh * (hem ? 0.36F : 0.86F) + (hem ? 0 : 0.04F));
            int col = 0xFF000000 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(bl * 255);
            float[] q = QD;
            for (int c = 0; c < 3; c++) {
               q[c] = RC[a + c] + RW[e + c] * u;
               q[3 + c] = RC[a + c] + RW[e + c] * w;
               q[6 + c] = RC[b + c] + RW[f + c] * w;
               q[9 + c] = RC[b + c] + RW[f + c] * u;
            }

            twoSided(vc, q, col, light);
         }
      }
   }

   private static void ribbonHalo(VertexConsumer vc) {
      for (int i = 0; i < RN; i++) {
         int a = (i + 1) * 3;
         int b = a + 3;
         for (int k = 0; k < 4; k++) {
            int c0 = haloCol(RQ[i] * HL[k]);
            int c1 = haloCol(RQ[i] * HL[k + 1]);
            int c2 = haloCol(RQ[i + 1] * HL[k + 1]);
            int c3 = haloCol(RQ[i + 1] * HL[k]);
            float h0 = HALO[k];
            float h1 = HALO[k + 1];
            int e = i * 3;
            int f = e + 3;
            flat(vc, RC[a] + RW[e] * h0, RC[a + 1] + RW[e + 1] * h0, RC[a + 2] + RW[e + 2] * h0, c0, 0.5F, 0.5F, FULL);
            flat(vc, RC[a] + RW[e] * h1, RC[a + 1] + RW[e + 1] * h1, RC[a + 2] + RW[e + 2] * h1, c1, 0.5F, 0.5F, FULL);
            flat(vc, RC[b] + RW[f] * h1, RC[b + 1] + RW[f + 1] * h1, RC[b + 2] + RW[f + 2] * h1, c2, 0.5F, 0.5F, FULL);
            flat(vc, RC[b] + RW[f] * h0, RC[b + 1] + RW[f + 1] * h0, RC[b + 2] + RW[f + 2] * h0, c3, 0.5F, 0.5F, FULL);
         }
      }
   }

   private static final float[] QD = new float[12];

   /**
    * Both windings of a light-map-only quad, for a culling render type: whichever side faces the camera is drawn,
    * always lit as if facing up (no-cull types light back faces darker, which turned half of a ribbon grey).
    */
   private static void twoSided(VertexConsumer vc, float[] q, int col, int light) {
      for (int i = 0; i < 4; i++) {
         flat(vc, q[i * 3], q[i * 3 + 1], q[i * 3 + 2], col, 0.5F, 0.5F, light);
      }

      for (int i = 3; i >= 0; i--) {
         flat(vc, q[i * 3], q[i * 3 + 1], q[i * 3 + 2], col, 0.5F, 0.5F, light);
      }
   }

   private static RenderType solidCulled() {
      return RenderTypes.entityCutout(white());
   }

   private static int haloCol(float q) {
      q = clamp(q);
      return 0xFF000000 | Math.round(q * 255) << 16 | Math.round(q * 0.8F * 255) << 8 | Math.round(q * 0.5F * 255);
   }

   private static void silk(PoseStack matrices, SubmitNodeCollector queue, int light, float t) {
      queue.submitCustomGeometry(matrices, solidCulled(), (e, vc) -> {
         begin(e);
         ribbonPath(1.0F, 0.0F, 0.0F, t);
         ribbonCloth(vc, t, light);
         ribbonPath(-1.0F, 2.4F, -1.4F, t);
         ribbonCloth(vc, t, light);
      });
      queue.submitCustomGeometry(matrices, glow(), (e, vc) -> {
         begin(e);
         ribbonPath(1.0F, 0.0F, 0.0F, t);
         ribbonHalo(vc);
         ribbonPath(-1.0F, 2.4F, -1.4F, t);
         ribbonHalo(vc);
      });
      queue.submitCustomGeometry(matrices, softGlow(), (e, vc) -> {
         begin(e);
         soft(vc, 0, 0.1F, 0, 58.0F, false, add(0xD8B274, 0.2F));
      });
   }

   // ------------------------------------------------------------------------------------------------------
   // Gravity Aura: floor tiles (copies of the block under them, with its texture) and obsidian splinters lift,
   // hang, turn and sink back over 16 s, faint ice-blue light under them. Hidden in the air and on uneven ground.

   private static final int ACC = 0x86A9FF;
   private static final float LOOP = 16.0F;
   /** x, z, size, height, phase */
   private static final float[][] TILES = {
      {-17, -6, 4.8F, 17, 0}, {18, -9, 5.2F, 23, 0.05F}, {-11, -20, 4.4F, 28, 0.1F}, {10, -21, 4, 14, -0.04F}, {-23, 7, 3.8F, 8, 0.08F},
      {21, 6, 4, 9, -0.02F}, {-12, 16, 2.8F, 3.6F, 0.04F}, {10.5F, 9.5F, 2.3F, 2.6F, 0.12F}, {-29, -9, 3.4F, 25, 0.13F}, {30, -4, 3, 17, 0.09F}
   };
   /** x, z, width, length, height, phase */
   private static final float[][] SPLINTERS = {
      {-29, -20, 2.6F, 17, 17, 0.02F}, {25, -21, 2.8F, 19, 19, 0.07F}, {-18, -14, 1.5F, 9, 30, 0.12F}, {15, -15, 1.6F, 10, 31, 0.0F},
      {-28, 1, 1.5F, 9, 17, 0.1F}, {31, 7, 1.2F, 7, 12, 0.05F}, {-2, -25, 1.8F, 12, 36, 0.06F}, {-19, 12, 1, 6, 11, -0.03F},
      {19, 12, 1, 5.5F, 13, 0.11F}, {-37, -6, 1.4F, 8, 10, 0.15F}, {32, -13, 1.5F, 9, 29, 0.13F}
   };
   private static final float[][] TILE_PTS = new float[TILES.length][];
   private static final Mesh[] SPLINTER_MESH = new Mesh[SPLINTERS.length];
   private static final float[][] DEBRIS = new float[16][];

   private static float rnd(int i, int s) {
      double v = Math.sin(i * 127.1 + s * 311.7) * 43758.5453;
      return (float)(v - Math.floor(v));
   }

   static {
      for (int i = 0; i < TILES.length; i++) {
         float s = TILES[i][2];
         TILE_PTS[i] = switch (i % 3) {
            case 0 -> new float[]{-s, -s, s, -s, s, s * 0.35F, s * 0.4F, s, -s, s};
            case 1 -> new float[]{-s, -s * 0.5F, -s * 0.45F, -s, s, -s, s, s, -s, s};
            default -> new float[]{-s, -s, s * 0.55F, -s, s, -s * 0.4F, s, s, -s * 0.3F, s, -s, s * 0.5F};
         };
      }

      for (int i = 0; i < SPLINTERS.length; i++) {
         SPLINTER_MESH[i] = splinter(SPLINTERS[i][2], SPLINTERS[i][3], i + 1);
      }

      for (int i = 0; i < 16; i++) {
         float an = 1 + rnd(i, 6) * 4.28F;
         float r = 17 + 15 * rnd(i, 1);
         DEBRIS[i] = new float[]{sin(an) * r, cos(an) * r - 3, 4 + 26 * rnd(i, 3), rnd(i, 4) * 0.2F, 0.45F + 0.5F * rnd(i, 2)};
      }
   }

   /** Obsidian splinter: a stretched, uneven five-sided crystal with flat facets (as in the draft). */
   private static Mesh splinter(float w, float h, int seed) {
      int n = 5;
      float[][] a = new float[n][];
      float[][] b = new float[n][];
      for (int i = 0; i < n; i++) {
         float an = i / (float)n * TAU;
         float r = w * (0.7F + 0.5F * rnd(i, seed));
         a[i] = new float[]{cos(an) * r, h * (-0.12F + 0.1F * rnd(i, seed + 3)), sin(an) * r * 0.62F};
         b[i] = new float[]{cos(an) * r * 0.72F, h * (0.2F + 0.12F * rnd(i, seed + 5)), sin(an) * r * 0.45F};
      }

      float[] lo = {0, -h * 0.5F, 0};
      float[] hi = {w * 0.25F, h * 0.5F, 0};
      List<float[]> tris = new ArrayList<>();
      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         tris.add(lo);
         tris.add(a[i]);
         tris.add(a[j]);
         tris.add(a[i]);
         tris.add(b[i]);
         tris.add(b[j]);
         tris.add(a[i]);
         tris.add(b[j]);
         tris.add(a[j]);
         tris.add(b[i]);
         tris.add(hi);
         tris.add(b[j]);
      }

      Mesh m = new Mesh();
      m.count = tris.size();
      m.p = new float[m.count * 3];
      m.n = new float[m.count * 3];
      m.c = new int[m.count];
      m.uv = new float[m.count * 2];
      for (int t = 0; t < m.count; t += 3) {
         float[] p0 = tris.get(t);
         float[] p1 = tris.get(t + 1);
         float[] p2 = tris.get(t + 2);
         Vector3f nn = new Vector3f(p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]).cross(p2[0] - p0[0], p2[1] - p0[1], p2[2] - p0[2]).normalize();
         // dark obsidian, cold sheen on the facets that face up and to the light strips
         float spec = (float)Math.pow(Math.max(0, nn.dot(-0.4F, 0.8F, 0.45F)), 6);
         float rim = (float)Math.pow(Math.max(0, nn.y), 2) * 0.25F;
         int col = mix(0x20212B, 0x8390BD, Math.min(1, spec * 0.9F + rim));
         for (int k = 0; k < 3; k++) {
            float[] p = tris.get(t + k);
            System.arraycopy(p, 0, m.p, (t + k) * 3, 3);
            m.n[(t + k) * 3] = nn.x;
            m.n[(t + k) * 3 + 1] = nn.y;
            m.n[(t + k) * 3 + 2] = nn.z;
            m.c[t + k] = col;
         }
      }

      return m;
   }

   private static float wave(float f) {
      return f < 0.3F ? ease(f / 0.3F) : f < 0.68F ? 1.0F : 1.0F - ease((f - 0.68F) / 0.32F);
   }

   /** What a player's Gravity Aura can show this frame: one block picture per tile, which parts stand on level ground. */
   static final class Grav {
      float fade;
      final TextureAtlasSprite[] sprite = new TextureAtlasSprite[TILES.length];
      final int[] tint = new int[TILES.length];
      final boolean[] ok = new boolean[TILES.length + SPLINTERS.length + 16];
      Identifier atlas;
   }

   private static final Map<UUID, Grav> GRAV = new HashMap<>();
   private static final Map<BlockState, Object[]> TOPS = new HashMap<>();

   /** The top picture of a block and whether it takes the biome colour. */
   private static Object[] top(BlockState bs) {
      return TOPS.computeIfAbsent(bs, s -> {
         try {
            //#if MC >= 26.1
            //$$ var mc = Minecraft.getInstance();
            //$$ var model = mc.getModelManager().getBlockStateModelSet().get(s);
            //$$ List<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart> parts = new ArrayList<>();
            //$$ model.collectParts(RandomSource.create(42L), parts);
            //$$ for (var part : parts) {
            //$$    for (var q : part.getQuads(Direction.UP)) {
            //$$       return new Object[]{q.materialInfo().sprite(), q.materialInfo().tintIndex() >= 0};
            //$$    }
            //$$ }
            //$$ return new Object[]{mc.getModelManager().getBlockStateModelSet().getParticleMaterial(s).sprite(), false};
            //#else
            var model = Minecraft.getInstance().getBlockRenderer().getBlockModel(s);
            for (var part : model.collectParts(RandomSource.create(42L))) {
               for (var q : part.getQuads(Direction.UP)) {
                  return new Object[]{q.sprite(), q.tintIndex() >= 0};
               }
            }

            return new Object[]{model.particleIcon(), false};
            //#endif
         } catch (RuntimeException e) {
            return null;
         }
      });
   }

   private static void gravity(PoseStack matrices, SubmitNodeCollector queue, int light, float t, AvatarRenderState state, UUID owner, boolean card) {
      Grav g = GRAV.computeIfAbsent(owner, k -> new Grav());
      if (GRAV.size() > 64) {
         GRAV.keySet().removeIf(u -> u != owner);
      }

      Minecraft mc = Minecraft.getInstance();
      net.minecraft.client.multiplayer.ClientLevel level = mc.level;
      boolean world = !card && level != null;
      boolean ground = true;
      int fy = 0;
      if (world) {
         fy = (int)Math.floor(state.y + 0.001);
         BlockPos under = BlockPos.containing(state.x, fy - 1, state.z);
         ground = state.y - fy < 0.02 && level.getBlockState(under).isCollisionShapeFullBlock(level, under);
      }

      g.fade = Math.max(0.0F, Math.min(1.0F, g.fade + (ground ? 0.08F : -0.15F)));
      if (card) {
         g.fade = 1.0F;
      }

      if (g.fade <= 0.0F) {
         return;
      }

      float fade = g.fade;
      float b = (float)Math.toRadians(state.bodyRot);
      float cb = cos(b);
      float sb = sin(b);
      Object[] def = top(Blocks.POLISHED_DEEPSLATE.defaultBlockState());
      if (def == null) {
         return;
      }
      for (int i = 0; i < g.ok.length; i++) {
         float x;
         float z;
         if (i < TILES.length) {
            x = TILES[i][0];
            z = TILES[i][1];
         } else if (i < TILES.length + SPLINTERS.length) {
            x = SPLINTERS[i - TILES.length][0];
            z = SPLINTERS[i - TILES.length][1];
         } else {
            x = DEBRIS[i - TILES.length - SPLINTERS.length][0];
            z = DEBRIS[i - TILES.length - SPLINTERS.length][1];
         }

         Object[] top = def;
         boolean ok = true;
         if (world) {
            double wx = state.x + (x * cb - z * sb) / 16.0;
            double wz = state.z + (x * sb + z * cb) / 16.0;
            BlockPos floor = BlockPos.containing(wx, fy - 1, wz);
            BlockPos above = floor.above();
            BlockState fs = level.getBlockState(floor);
            ok = fs.isCollisionShapeFullBlock(level, floor) && level.getBlockState(above).getCollisionShape(level, above).isEmpty();
            if (ok && i < TILES.length) {
               Object[] own = top(fs);
               if (own != null) {
                  top = own;
                  // tinted tops (grass, leaves ...) take the biome's grass colour
                  g.tint[i] = (Boolean)top[1] ? net.minecraft.client.renderer.BiomeColors.getAverageGrassColor(level, floor) : -1;
               } else {
                  g.tint[i] = -1;
               }
            }
         } else if (i < TILES.length) {
            g.tint[i] = -1;
         }

         g.ok[i] = ok;
         if (i < TILES.length) {
            g.sprite[i] = (TextureAtlasSprite)top[0];
         }
      }

      g.atlas = g.sprite[0].atlasLocation();
      // the lifted tiles: their top is the block's own picture
      queue.submitCustomGeometry(matrices, RenderTypes.entityCutoutNoCull(g.atlas), (e, vc) -> {
         for (int i = 0; i < TILES.length; i++) {
            float w = tileWave(i, t);
            if (!g.ok[i] || w <= 0.004F) {
               continue;
            }

            tileFrame(e, i, t, w);
            tileTop(vc, i, g.sprite[i], g.tint[i], light);
         }
      });
      queue.submitCustomGeometry(matrices, solid(), (e, vc) -> {
         for (int i = 0; i < TILES.length; i++) {
            float w = tileWave(i, t);
            if (!g.ok[i] || w <= 0.004F) {
               continue;
            }

            // the hole left in the floor (dark, a little above the real floor)
            begin(e);
            move(TILES[i][0], 0.08F, TILES[i][1]);
            poly(vc, TILE_PTS[i], 0.864F, 0.0F, 0xFF07080D, light, true);
            tileFrame(e, i, t, w);
            tileSides(vc, i, light);
         }

         for (int i = 0; i < SPLINTERS.length; i++) {
            float[] s = SPLINTERS[i];
            float f = phase(t, s[5]);
            float w = wave(f);
            if (!g.ok[TILES.length + i] || w <= (card ? 0.25F : 0.004F)) {
               continue;
            }

            float sp = TAU * f;
            float dr = w * sin(sp * 2 + i) * 0.7F;
            float rest = -s[3] * 0.62F;
            begin(e);
            move(s[0], rest + (s[4] + dr - rest) * w, s[1]);
            turn(w * (0.28F * sin(i * 3.1F) + 0.1F * sin(sp + i)), TAU * ease(f) + i, w * (0.34F * cos(i * 2.3F) + 0.1F * cos(sp + i)));
            mesh(vc, SPLINTER_MESH[i], light);
         }

         for (int i = 0; i < 16; i++) {
            float[] d = DEBRIS[i];
            float f = phase(t, d[3]);
            float w = wave(f);
            if (i % 5 == 0 || !g.ok[TILES.length + SPLINTERS.length + i] || w <= (card ? 0.25F : 0.004F)) {
               continue;
            }

            cube(e, vc, d, i, f, w, 0xFF50536A, light);
         }
      });
      queue.submitCustomGeometry(matrices, glow(), (e, vc) -> {
         for (int i = 0; i < TILES.length; i++) {
            float w = tileWave(i, t);
            if (!g.ok[i] || w <= 0.004F) {
               continue;
            }

            // ice-blue rim round the hole, glow under the tile
            begin(e);
            move(TILES[i][0], 0.06F, TILES[i][1]);
            poly(vc, TILE_PTS[i], 0.96F, 0.864F, add(ACC, 0.9F * fade), FULL, false);
            tileFrame(e, i, t, w);
            move(0.0F, -0.8F, 0.0F);
            poly(vc, TILE_PTS[i], 0.8F, 0.0F, add(ACC, 0.75F * fade), FULL, true);
         }

         for (int i = 0; i < 16; i += 5) {
            float[] d = DEBRIS[i];
            float f = phase(t, d[3]);
            float w = wave(f);
            if (!g.ok[TILES.length + SPLINTERS.length + i] || w <= (card ? 0.25F : 0.004F)) {
               continue;
            }

            cube(e, vc, d, i, f, w, add(ACC, fade), FULL);
         }
      });
      queue.submitCustomGeometry(matrices, softGlow(), (e, vc) -> {
         begin(e);
         soft(vc, 0, 0.06F, 0, 64.0F, false, add(ACC, 0.13F * fade));
         for (int i = 0; i < TILES.length; i++) {
            float w = tileWave(i, t);
            if (!g.ok[i] || w <= 0.004F) {
               continue;
            }

            soft(vc, TILES[i][0], 0.2F, TILES[i][1], TILES[i][2] * 4.6F, false, add(ACC, 0.5F * Math.min(1, w * 3) * (1 - 0.45F * w) * fade));
         }
      });
   }

   private static float phase(float t, float ph) {
      float f = (t / LOOP - ph + 0.15F) % 1.0F;
      return f < 0 ? f + 1 : f;
   }

   private static float tileWave(int i, float t) {
      return wave(phase(t, TILES[i][4]));
   }

   private static void tileFrame(PoseStack.Pose e, int i, float t, float w) {
      float[] tl = TILES[i];
      float f = phase(t, tl[4]);
      float s = TAU * f;
      float dr = w * sin(s * 2 + i) * 0.7F;
      begin(e);
      move(tl[0] * (1 + 0.06F * w), -0.5F + (tl[3] + dr) * w, tl[1] * (1 + 0.06F * w));
      turn(w * w * (0.34F * sin(i * 2.1F + 1) + 0.14F * sin(s + i)), w * (0.5F * sin(s + i * 1.7F)), w * w * (0.36F * cos(i * 1.7F) + 0.14F * cos(s + i)));
   }

   /** Plate points (px, py) lie in the floor: x = px, z = -py (the draft turns its plates by -90 degrees round x). */
   private static void tileTop(VertexConsumer vc, int i, TextureAtlasSprite sp, int tint, int light) {
      float[] p = TILE_PTS[i];
      int col = tint == -1 ? -1 : 0xFF000000 | tint;
      int n = p.length / 2;
      for (int k = 1; k < n - 1; k++) {
         int[] idx = {0, k, k + 1, k + 1};
         for (int j : idx) {
            float x = p[j * 2];
            float z = -p[j * 2 + 1];
            vert(vc, x, 0.75F, z, col, sp.getU((x + 8) / 16.0F), sp.getV((z + 8) / 16.0F), light, 0, 1, 0);
         }
      }
   }

   private static void tileSides(VertexConsumer vc, int i, int light) {
      float[] p = TILE_PTS[i];
      int n = p.length / 2;
      for (int k = 0; k < n; k++) {
         int j = (k + 1) % n;
         float x0 = p[k * 2];
         float z0 = -p[k * 2 + 1];
         float x1 = p[j * 2];
         float z1 = -p[j * 2 + 1];
         float nx = z1 - z0;
         float nz = -(x1 - x0);
         vert(vc, x0, 0.75F, z0, 0xFF3C3E4B, 0.5F, 0.5F, light, nx, 0, nz);
         vert(vc, x1, 0.75F, z1, 0xFF3C3E4B, 0.5F, 0.5F, light, nx, 0, nz);
         vert(vc, x1, -0.75F, z1, 0xFF30313C, 0.5F, 0.5F, light, nx, 0, nz);
         vert(vc, x0, -0.75F, z0, 0xFF30313C, 0.5F, 0.5F, light, nx, 0, nz);
      }

      // underside
      for (int k = 1; k < n - 1; k++) {
         int[] idx = {0, k + 1, k, k};
         for (int j : idx) {
            vert(vc, p[j * 2], -0.75F, -p[j * 2 + 1], 0xFF2A2B35, 0.5F, 0.5F, light, 0, -1, 0);
         }
      }
   }

   /** A flat polygon in the floor plane, scaled to outer (filled) or a band from inner to outer. */
   private static void poly(VertexConsumer vc, float[] p, float outer, float inner, int col, int light, boolean filled) {
      int n = p.length / 2;
      if (filled) {
         for (int k = 1; k < n - 1; k++) {
            int[] idx = {0, k, k + 1, k + 1};
            for (int j : idx) {
               flat(vc, p[j * 2] * outer, 0.0F, -p[j * 2 + 1] * outer, col, 0.5F, 0.5F, light);
            }
         }
      } else {
         for (int k = 0; k < n; k++) {
            int j = (k + 1) % n;
            flat(vc, p[k * 2] * outer, 0.0F, -p[k * 2 + 1] * outer, col, 0.5F, 0.5F, light);
            flat(vc, p[j * 2] * outer, 0.0F, -p[j * 2 + 1] * outer, col, 0.5F, 0.5F, light);
            flat(vc, p[j * 2] * inner, 0.0F, -p[j * 2 + 1] * inner, col, 0.5F, 0.5F, light);
            flat(vc, p[k * 2] * inner, 0.0F, -p[k * 2 + 1] * inner, col, 0.5F, 0.5F, light);
         }
      }
   }

   private static void cube(PoseStack.Pose e, VertexConsumer vc, float[] d, int i, float f, float w, int col, int light) {
      float sp = TAU * f;
      float dr = w * sin(sp * 2 + i) * 0.7F;
      float rest = -2 * 0.62F;
      begin(e);
      move(d[0], rest + (d[2] + dr - rest) * w, d[1]);
      turn(w * (0.28F * sin(i * 3.1F) + 0.1F * sin(sp + i)), TAU * ease(f) + i, w * (0.34F * cos(i * 2.3F) + 0.1F * cos(sp + i)));
      float h = d[4] / 2;
      for (int face = 0; face < 6; face++) {
         int ax = face / 2;
         float sg = face % 2 == 0 ? 1 : -1;
         float shade = ax == 1 ? (sg > 0 ? 1.0F : 0.55F) : 0.78F;
         int c = col | 0xFF000000;
         c = mix(0, c, shade);
         for (int k = 0; k < 4; k++) {
            float u = (k == 1 || k == 2) ? h : -h;
            float v = k >= 2 ? h : -h;
            float x = ax == 0 ? sg * h : u;
            float y = ax == 1 ? sg * h : (ax == 0 ? u : v);
            float z = ax == 2 ? sg * h : (ax == 0 ? v : v);
            if (ax == 1) {
               x = u;
               z = v;
            }

            vert(vc, x, y, z, c, 0.5F, 0.5F, light, ax == 0 ? sg : 0, ax == 1 ? sg : 0, ax == 2 ? sg : 0);
         }
      }
   }
}
