package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Real 3D hats (same look as the pets): built from shaded cylinders, cones, bent tips and boxes, with
 * glowing parts (gems, LEDs, halos) drawn at full brightness. They sit on the head and turn with it.
 * Head space: the head box is x/z -0.25..0.25 and y -0.5 (top) .. 0 (neck); y points down, -z is the face.
 * A hat cosmetic uses this when its data has "model3d".
 */
public class Hats3D extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final int FULL = Companions.FULL;

   public Hats3D(RenderLayerParent<AvatarRenderState, PlayerModel> ctx) {
      super(ctx);
   }

   public static boolean has(Cosmetics.Cosmetic c) {
      return c != null && c.data().has("model3d");
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yaw, float pitch) {
      if (com.astra.PerfLimits.farCosmetic(state)) {
         return;
      }

      java.util.UUID owner = com.astra.AstraRenderState.owner(state);
      if (owner == null || state.isInvisible) {
         return;
      }

      Cosmetics.Cosmetic c = Cosmetics.wornFor(state, owner, "hat");
      if (!has(c)) {
         return;
      }

      double t = (System.nanoTime() % 1_000_000_000_000L) / 1.0E9 + (owner.hashCode() & 255) * 0.07;
      String model = c.data().get("model3d").getAsString();
      var data = c.data();
      boolean helmet = !state.headEquipment.isEmpty();
      matrices.pushPose();
      this.getParentModel().head.translateAndRotate(matrices);
      // A helmet on the head: everything goes over it (bigger and a bit higher).
      if (helmet && !model.equals("bandana")) {
         matrices.translate(0.0F, -0.07F, 0.0F);
         matrices.scale(1.14F, 1.14F, 1.14F);
      }

      // Hats ride a little on their own: jumps and landings make them bob and tilt a touch, wind tugs them.
      CosmeticPhysics.Motion motion = CosmeticPhysics.of(owner);
      CosmeticPhysics.swing(matrices, motion, 0.22F);
      matrices.translate(0.0F, motion.dragY * 0.2F, 0.0F);
      int tint = Extras.tintOf(owner, "hat");
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(SongPanel.white()), (entry, vc) -> Companions.tinted(tint, () -> {
         if (model.equals("bandana")) {
            bandana(entry.pose(), entry, vc, light, t, data, helmet);
         } else {
            draw(model, entry.pose(), entry, vc, light, t);
         }
      }));
      matrices.popPose();
   }

   private static void draw(String model, Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      switch (model) {
         case "crown" -> crown(m, e, vc, light, t);
         case "halo" -> halo(m, e, vc, t);
         case "headphones" -> headphones(m, e, vc, light, t);
         case "tophat" -> tophat(m, e, vc, light);
         case "witch" -> witch(m, e, vc, light, t);
         case "viking" -> viking(m, e, vc, light);
         case "party" -> party(m, e, vc, light, t);
         case "santa" -> santa(m, e, vc, light, t);
         case "catears" -> catears(m, e, vc, light, t);
         case "horns" -> horns(m, e, vc, light);
         case "propeller" -> propeller(m, e, vc, light, t);
         case "flowers" -> flowers(m, e, vc, light);
         case "sakura" -> sakura(m, e, vc, light, t);
         case "shades" -> shades(m, e, vc, light, t);
         case "hearts" -> hearts(m, e, vc, light, t);
         case "strawhat" -> strawHat(m, e, vc, light, t);
         default -> {
         }
      }
   }

   // --- hats -------------------------------------------------------------------------------------

   private static void crown(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      int gold = 0xFFF2C230;
      tube(m, e, vc, 0.0F, 0.0F, 0.245F, 0.245F, -0.54F, -0.47F, 20, 0xFF9B1B30, light, true, false);
      for (int i = 0; i < 4; i++) {
         float a = (float)(i * Math.PI / 2 + Math.PI / 4);
         arc(m, e, vc, a, 0.2F, -0.54F, -0.66F, 0xFF8C1528, light);
      }

      tube(m, e, vc, 0.0F, 0.0F, 0.275F, 0.27F, -0.6F, -0.47F, 24, gold, light, true, true);
      tube(m, e, vc, 0.0F, 0.0F, 0.282F, 0.282F, -0.5F, -0.47F, 24, 0xFFD9A21E, light, false, false);
      for (int i = 0; i < 8; i++) {
         double a = i * Math.PI / 4;
         float x = (float)Math.cos(a) * 0.27F;
         float z = (float)Math.sin(a) * 0.27F;
         float h = i % 2 == 0 ? 0.16F : 0.1F;
         tube(m, e, vc, x, z, 0.0F, 0.04F, -0.6F - h, -0.6F, 4, gold, light, false, false);
         ball(m, e, vc, x, -0.6F - h - 0.012F, z, 0.018F, 0xFFFFF1A8, light);
         int gem = i % 2 == 0 ? 0xFFE0234E : 0xFF2F7BFF;
         float gx = (float)Math.cos(a) * 0.285F;
         float gz = (float)Math.sin(a) * 0.285F;
         float pulse = 0.85F + 0.15F * (float)Math.sin(t * 3 + i);
         Companions.box(m, e, vc, new Quaternionf(), gx - 0.012F, -0.555F, gz - 0.012F, gx + 0.012F, -0.515F, gz + 0.012F, scale(gem, pulse), FULL);
      }

      // Little cross on top.
      Companions.box(m, e, vc, new Quaternionf(), -0.012F, -0.86F, -0.012F, 0.012F, -0.7F, 0.012F, gold, light);
      Companions.box(m, e, vc, new Quaternionf(), -0.05F, -0.82F, -0.012F, 0.05F, -0.79F, 0.012F, gold, light);
      ball(m, e, vc, 0.0F, -0.68F, 0.0F, 0.03F, gold, light);
   }

   private static void halo(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, double t) {
      float y = -0.78F + (float)Math.sin(t * 2.0) * 0.025F;
      Matrix4f r = new Matrix4f(m).translate(0, y, 0).rotateY((float)(t * 0.8)).rotateX(0.12F);
      for (int i = 0; i < 32; i++) {
         float a = (float)(i * Math.PI * 2 / 32);
         Quaternionf q = new Quaternionf().rotateY(-a);
         Vector3f c = new Vector3f((float)Math.cos(a) * 0.21F, 0, (float)Math.sin(a) * 0.21F);
         Companions.box(new Matrix4f(r).translate(c), e, vc, q, -0.012F, -0.014F, -0.024F, 0.012F, 0.014F, 0.024F, 0xFFFFF2A0, FULL);
      }

      float glow = 0.6F + 0.4F * (float)Math.sin(t * 3.0);
      Companions.ring(r, e, vc, 0.15F, 0.28F, ((int)(70 * glow) << 24) | 0xFFE680, 0.0F);
      Companions.ring(r, e, vc, 0.19F, 0.235F, ((int)(150 * glow) << 24) | 0xFFFFFF, -0.001F);
   }

   private static void headphones(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      int band = 0xFF26282E;
      for (int i = 0; i <= 14; i++) {
         double a = Math.PI * i / 14;
         float x = (float)Math.cos(a) * 0.3F;
         float y = -0.24F - (float)Math.sin(a) * 0.33F;
         Companions.box(m, e, vc, new Quaternionf().rotateZ((float)(a - Math.PI / 2)), x - 0.035F, y - 0.02F, -0.05F, x + 0.035F, y + 0.02F, 0.05F, band, light);
      }

      Companions.box(m, e, vc, new Quaternionf(), -0.12F, -0.6F, -0.045F, 0.12F, -0.575F, 0.045F, 0xFF3A3D45, light);
      int led = 0xFF000000 | Companions.hsv((t * 0.15) % 1.0);
      for (int s = -1; s <= 1; s += 2) {
         float x = s * 0.3F;
         Companions.box(m, e, vc, new Quaternionf(), x - 0.05F, -0.36F, -0.12F, x + 0.05F, -0.1F, 0.12F, 0xFF1C1D22, light);
         Companions.box(m, e, vc, new Quaternionf(), s * 0.255F - 0.008F, -0.34F, -0.1F, s * 0.255F + 0.008F, -0.12F, 0.1F, 0xFF55585F, light);
         float ox = x + s * 0.052F;
         Companions.box(m, e, vc, new Quaternionf(), ox - 0.006F, -0.31F, -0.07F, ox + 0.006F, -0.15F, 0.07F, led, FULL);
         Companions.box(m, e, vc, new Quaternionf(), ox - 0.007F, -0.27F, -0.03F, ox + 0.007F, -0.19F, 0.03F, 0xFF101114, light);
      }
   }

   private static void tophat(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light) {
      tube(m, e, vc, 0.0F, 0.0F, 0.37F, 0.37F, -0.525F, -0.5F, 28, 0xFF17171C, light, true, true);
      tube(m, e, vc, 0.0F, 0.0F, 0.21F, 0.225F, -0.95F, -0.52F, 24, 0xFF1C1C22, light, true, false);
      tube(m, e, vc, 0.0F, 0.0F, 0.228F, 0.231F, -0.63F, -0.53F, 24, 0xFFB3122E, light, false, false);
      Companions.box(m, e, vc, new Quaternionf(), -0.045F, -0.62F, -0.24F, 0.045F, -0.54F, -0.226F, 0xFFE8C04A, light);
      Companions.box(m, e, vc, new Quaternionf(), -0.025F, -0.6F, -0.245F, 0.025F, -0.56F, -0.235F, 0xFF17171C, light);
   }

   private static void witch(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      int cloth = 0xFF3B1F5C;
      tube(m, e, vc, 0.0F, 0.0F, 0.43F, 0.42F, -0.52F, -0.5F, 28, 0xFF2F184A, light, true, true);
      // Cone that bends backwards and droops a bit at the tip.
      float sway = (float)Math.sin(t * 1.3) * 0.02F;
      Vector3f prev = new Vector3f(0, -0.5F, 0);
      float pr = 0.23F;
      for (int i = 1; i <= 8; i++) {
         float k = i / 8.0F;
         Vector3f c = new Vector3f(sway * k * k, -0.5F - 0.62F * k + 0.18F * k * k * k, 0.32F * k * k);
         float r = 0.23F * (1 - k) + 0.008F;
         frustum(m, e, vc, prev, pr, c, r, 16, cloth, light);
         prev = c;
         pr = r;
      }

      tube(m, e, vc, 0.0F, 0.0F, 0.228F, 0.215F, -0.62F, -0.52F, 20, 0xFF8BC34A, light, false, false);
      Companions.box(m, e, vc, new Quaternionf(), -0.05F, -0.61F, -0.235F, 0.05F, -0.53F, -0.22F, 0xFFE8C04A, light);
      Companions.box(m, e, vc, new Quaternionf(), -0.028F, -0.595F, -0.24F, 0.028F, -0.545F, -0.232F, 0xFF2F184A, light);
   }

   private static void viking(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light) {
      int metal = 0xFF8A8F99;
      float prevR = 0.285F;
      float prevY = -0.38F;
      for (int i = 1; i <= 6; i++) {
         double a = i / 6.0 * Math.PI / 2;
         float r = 0.285F * (float)Math.cos(a) + 0.01F;
         float y = -0.38F - 0.27F * (float)Math.sin(a);
         tube(m, e, vc, 0.0F, 0.0F, r, prevR, y, prevY, 22, metal, light, i == 6, false);
         prevR = r;
         prevY = y;
      }

      tube(m, e, vc, 0.0F, 0.0F, 0.295F, 0.295F, -0.44F, -0.38F, 22, 0xFF6E727B, light, false, false);
      for (int i = 0; i < 10; i++) {
         double a = i / 10.0 * Math.PI * 2;
         ball(m, e, vc, (float)Math.cos(a) * 0.298F, -0.41F, (float)Math.sin(a) * 0.298F, 0.014F, 0xFFC9A24A, light);
      }

      Companions.box(m, e, vc, new Quaternionf(), -0.025F, -0.4F, -0.31F, 0.025F, -0.16F, -0.285F, 0xFF6E727B, light);
      for (int s = -1; s <= 1; s += 2) {
         Vector3f prev = new Vector3f(s * 0.27F, -0.5F, 0.0F);
         float pr = 0.06F;
         for (int i = 1; i <= 8; i++) {
            float k = i / 8.0F;
            Vector3f c = new Vector3f(s * (0.27F + 0.2F * k), -0.5F - 0.32F * k * k - 0.05F * k, -0.03F * k);
            float r = 0.06F * (1 - k) + 0.006F;
            frustum(m, e, vc, prev, pr, c, r, 10, mix(0xFFEFE6CF, 0xFFB9A97E, k), light);
            prev = c;
            pr = r;
         }
      }
   }

   private static void party(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      Matrix4f r = new Matrix4f(m).translate(0.06F, -0.5F, 0.0F).rotateZ(-0.18F);
      int[] cols = {0xFF3A86FF, 0xFFFFBE0B, 0xFFFF006E, 0xFF8338EC};
      for (int i = 0; i < 6; i++) {
         float k0 = i / 6.0F;
         float k1 = (i + 1) / 6.0F;
         tube(r, e, vc, 0.0F, 0.0F, 0.17F * (1 - k1) + 0.004F, 0.17F * (1 - k0) + 0.004F, -0.5F * k1, -0.5F * k0, 16, cols[i % 4], light, false, i == 0);
      }

      for (int i = 0; i < 7; i++) {
         float a = (float)(t * 2 + i);
         ball(r, e, vc, (float)Math.cos(a) * 0.035F, -0.53F + (float)Math.sin(a * 1.3) * 0.02F, (float)Math.sin(a) * 0.035F, 0.03F, i % 2 == 0 ? 0xFFFFFFFF : 0xFFFF77C8, light);
      }
   }

   private static void santa(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      float sway = (float)Math.sin(t * 1.8) * 0.03F;
      Vector3f prev = new Vector3f(0, -0.52F, 0);
      float pr = 0.25F;
      Vector3f tip = prev;
      for (int i = 1; i <= 9; i++) {
         float k = i / 9.0F;
         Vector3f c = new Vector3f(0.36F * k * k + sway * k, -0.52F - 0.32F * k + 0.42F * k * k * k, 0.08F * k);
         float r = 0.25F * (1 - k) + 0.02F;
         frustum(m, e, vc, prev, pr, c, r, 16, mix(0xFFD4161F, 0xFFAA0F17, k), light);
         prev = c;
         pr = r;
         tip = c;
      }

      tube(m, e, vc, 0.0F, 0.0F, 0.28F, 0.28F, -0.6F, -0.46F, 22, 0xFFF4F4F4, light, true, true);
      fluff(m, e, vc, tip.x, tip.y + 0.02F, tip.z, 0.07F, light);
   }

   private static void catears(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      float twitch = (float)Math.max(0, Math.sin(t * 0.9) - 0.9) * 3.0F;
      for (int s = -1; s <= 1; s += 2) {
         Matrix4f r = new Matrix4f(m).translate(s * 0.15F, -0.5F, 0.02F).rotateZ(s * (0.25F + twitch * 0.2F)).rotateY(s * 0.3F);
         pyramid(r, e, vc, 0.11F, 0.05F, 0.2F, 0xFF2B2B2B, light, 0.0F);
         pyramid(r, e, vc, 0.07F, 0.025F, 0.15F, 0xFFFF9EC7, light, -0.03F);
      }
   }

   private static void horns(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light) {
      for (int s = -1; s <= 1; s += 2) {
         Vector3f prev = new Vector3f(s * 0.14F, -0.5F, -0.08F);
         float pr = 0.06F;
         for (int i = 1; i <= 9; i++) {
            float k = i / 9.0F;
            Vector3f c = new Vector3f(s * (0.14F + 0.12F * k), -0.5F - 0.26F * k, -0.08F + 0.16F * k * k);
            float r = 0.06F * (1 - k) + 0.004F;
            frustum(m, e, vc, prev, pr, c, r, 10, mix(0xFFB3122E, 0xFF1A0004, k * k), light);
            prev = c;
            pr = r;
         }
      }
   }

   private static void propeller(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      int[] cols = {0xFFE53935, 0xFFFDD835, 0xFF1E88E5, 0xFF43A047};
      float prevR = 0.27F;
      float prevY = -0.42F;
      for (int i = 1; i <= 5; i++) {
         double a = i / 5.0 * Math.PI / 2;
         float r = 0.27F * (float)Math.cos(a) + 0.01F;
         float y = -0.42F - 0.15F * (float)Math.sin(a);
         tube(m, e, vc, 0.0F, 0.0F, r, prevR, y, prevY, 16, cols[i % 4], light, i == 5, false);
         prevR = r;
         prevY = y;
      }

      Companions.box(m, e, vc, new Quaternionf(), -0.2F, -0.43F, -0.42F, 0.2F, -0.41F, -0.2F, 0xFFE53935, light);
      Companions.box(m, e, vc, new Quaternionf(), -0.012F, -0.66F, -0.012F, 0.012F, -0.57F, 0.012F, 0xFF888888, light);
      Matrix4f p = new Matrix4f(m).translate(0, -0.665F, 0).rotateY((float)(t * 14.0));
      Companions.box(p, e, vc, new Quaternionf().rotateX(0.2F), -0.22F, -0.006F, -0.03F, 0.0F, 0.006F, 0.03F, 0xFF1E88E5, light);
      Companions.box(p, e, vc, new Quaternionf().rotateX(-0.2F), 0.0F, -0.006F, -0.03F, 0.22F, 0.006F, 0.03F, 0xFFFDD835, light);
      ball(p, e, vc, 0, 0, 0, 0.022F, 0xFFE53935, light);
   }

   private static void flowers(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light) {
      tube(m, e, vc, 0.0F, 0.0F, 0.27F, 0.27F, -0.5F, -0.47F, 24, 0xFF4E7A2E, light, false, false);
      int[] petals = {0xFFFFB3D1, 0xFFFFFFFF, 0xFFFFD84D, 0xFFB39DFF};
      for (int i = 0; i < 10; i++) {
         double a = i / 10.0 * Math.PI * 2;
         Matrix4f f = new Matrix4f(m).translate((float)Math.cos(a) * 0.275F, -0.5F, (float)Math.sin(a) * 0.275F).rotateY((float)-a).rotateZ(0.5F);
         int pc = petals[i % 4];
         for (int k = 0; k < 5; k++) {
            float pa = (float)(k * Math.PI * 2 / 5);
            Companions.box(f, e, vc, new Quaternionf().rotateX(pa), -0.008F, -0.07F, -0.022F, 0.008F, -0.02F, 0.022F, pc, light);
         }

         Companions.box(f, e, vc, new Quaternionf(), -0.014F, -0.02F, -0.02F, 0.014F, 0.02F, 0.02F, 0xFFFFC107, light);
         Matrix4f l = new Matrix4f(m).translate((float)Math.cos(a + 0.31) * 0.28F, -0.49F, (float)Math.sin(a + 0.31) * 0.28F).rotateY((float)(-a - 0.31));
         Companions.box(l, e, vc, new Quaternionf().rotateZ(0.6F), -0.006F, -0.05F, -0.012F, 0.006F, 0.0F, 0.012F, 0xFF66BB6A, light);
      }
   }

   /** One cherry blossom facing out along the local x axis: five pink petals, white tips, a yellow heart. */
   private static void blossom(Matrix4f f, PoseStack.Pose e, VertexConsumer vc, int light, float size) {
      for (int k = 0; k < 5; k++) {
         Quaternionf q = new Quaternionf().rotateX((float)(k * Math.PI * 2 / 5));
         // Petals are lit evenly (thin leaves, shading them made them look brown).
         Companions.box(f, e, vc, q, -0.006F, -0.075F * size, -0.026F * size, 0.006F, -0.018F * size, 0.026F * size, 0xFFFF9EC2, light);
         Companions.box(f, e, vc, q, -0.007F, -0.085F * size, -0.018F * size, 0.007F, -0.06F * size, 0.018F * size, 0xFFFFE8F1, light);
      }

      Companions.box(f, e, vc, new Quaternionf(), -0.012F, -0.018F * size, -0.018F * size, 0.012F, 0.018F * size, 0.018F * size, 0xFFFFD54F, light);
   }

   /** Sakura Crown: a ring of cherry blossoms, a little branch at the side, petals drifting down around the head. */
   private static void sakura(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      Companions.UP_NORMALS = true;
      try {
         sakuraParts(m, e, vc, light, t);
      } finally {
         Companions.UP_NORMALS = false;
      }
   }

   private static void sakuraParts(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      tube(m, e, vc, 0.0F, 0.0F, 0.272F, 0.272F, -0.5F, -0.47F, 24, 0xFF4A2A26, light, false, false);
      for (int i = 0; i < 9; i++) {
         double a = i / 9.0 * Math.PI * 2;
         float bob = (float)Math.sin(t * 1.5 + i) * 0.006F;
         Matrix4f f = new Matrix4f(m).translate((float)Math.cos(a) * 0.282F, -0.5F + bob, (float)Math.sin(a) * 0.282F).rotateY((float)-a).rotateZ(0.45F);
         blossom(f, e, vc, light, i % 3 == 0 ? 1.25F : 1.0F);
         Matrix4f l = new Matrix4f(m).translate((float)Math.cos(a + 0.35) * 0.285F, -0.49F, (float)Math.sin(a + 0.35) * 0.285F).rotateY((float)(-a - 0.35));
         Companions.box(l, e, vc, new Quaternionf().rotateZ(0.7F), -0.005F, -0.045F, -0.011F, 0.005F, 0.0F, 0.011F, 0xFF7CB342, light);
      }

      // A small branch sticking up at the right side with three blossoms.
      Matrix4f br = new Matrix4f(m).translate(0.26F, -0.52F, -0.05F).rotateZ(-0.6F);
      Companions.box(br, e, vc, new Quaternionf(), -0.012F, -0.22F, -0.012F, 0.012F, 0.0F, 0.012F, 0xFF4A2A26, light);
      for (int k = 0; k < 3; k++) {
         Matrix4f f = new Matrix4f(br).translate(k == 1 ? 0.03F : -0.02F, -0.08F - k * 0.07F, k == 2 ? 0.02F : -0.015F).rotateY(k * 1.3F).rotateZ(0.3F);
         blossom(f, e, vc, light, 0.85F);
      }

      // Petals falling around the head, swaying, and starting over at the top.
      for (int i = 0; i < 8; i++) {
         double life = (t * 0.32 + i * 0.125) % 1.0;
         double a = i * 2.4 + t * 0.4;
         float r = 0.34F + 0.06F * (float)Math.sin(t + i);
         float x = (float)Math.cos(a) * r + (float)Math.sin(t * 2.0 + i) * 0.05F;
         float z = (float)Math.sin(a) * r;
         float y = -0.95F + (float)life * 1.0F;
         int col = (int)(255 * Math.min(1.0, Math.min(life * 5, (1 - life) * 4)));
         Quaternionf spin = new Quaternionf().rotateXYZ((float)(t * 3 + i), (float)(t * 2 + i * 2), (float)(t * 1.5));
         Companions.box(new Matrix4f(m).translate(x, y, z), e, vc, spin, -0.022F, -0.004F, -0.016F, 0.022F, 0.004F, 0.016F, col << 24 | 0xFFA6C9, FULL);
      }
   }

   /** Farmer's straw hat: wide woven brim, red band with white dots, a wheat ear, and a chick that bobs. */
   private static void strawHat(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      int straw = 0xFFF0CC85;
      int dark = 0xFFCFA25A;
      // Brim: woven rings, light and dark.
      for (int i = 0; i < 6; i++) {
         float r0 = 0.27F + i * 0.04F;
         float r1 = r0 + 0.04F;
         int col = i % 2 == 0 ? straw : dark;
         tube(m, e, vc, 0.0F, 0.0F, r1, r1, -0.485F, -0.47F, 28, col, light, false, false);
         ringFlat(m, e, vc, r0, r1, -0.485F, col, light);
         ringFlat(m, e, vc, r0, r1, -0.47F, mix(col, 0xFF000000, 0.25F), light);
      }

      // Crown: a bit flattened box shape, woven stripes.
      tube(m, e, vc, 0.0F, 0.0F, 0.275F, 0.25F, -0.485F, -0.68F, 4, straw, light, false, true);
      for (int i = 0; i < 4; i++) {
         float y = -0.53F - i * 0.04F;
         tube(m, e, vc, 0.0F, 0.0F, 0.272F - i * 0.006F, 0.27F - i * 0.006F, y, y - 0.012F, 4, dark, light, false, false);
      }

      // Red band with white dots.
      tube(m, e, vc, 0.0F, 0.0F, 0.283F, 0.283F, -0.485F, -0.535F, 4, 0xFFC62F2F, light, false, false);
      for (int i = 0; i < 12; i++) {
         double a = i * Math.PI * 2 / 12 + Math.PI / 4;
         float x = (float)Math.cos(a) * 0.29F;
         float z = (float)Math.sin(a) * 0.29F;
         Companions.box(m, e, vc, new Quaternionf(), x - 0.013F, -0.518F, z - 0.013F, x + 0.013F, -0.502F, z + 0.013F, 0xFFFFF5F0, light);
      }

      // A wheat ear sticking up at the back left.
      Matrix4f w = new Matrix4f(m).translate(-0.12F, -0.66F, 0.12F).rotateZ(0.25F + (float)Math.sin(t * 1.4) * 0.05F);
      Companions.box(w, e, vc, new Quaternionf(), -0.008F, -0.26F, -0.008F, 0.008F, 0.0F, 0.008F, 0xFFD9B060, light);
      for (int k = 0; k < 4; k++) {
         float y = -0.25F + k * 0.045F;
         for (int s = -1; s <= 1; s += 2) {
            Companions.box(w, e, vc, new Quaternionf().rotateZ(s * 0.5F), s * 0.012F - 0.014F, y - 0.02F, -0.01F, s * 0.012F + 0.014F, y + 0.01F, 0.01F, 0xFFE9C46A, light);
         }
      }

      // The chick sitting on the brim at the front right, bobbing and turning its head.
      float bob = (float)Math.abs(Math.sin(t * 3.0)) * 0.018F;
      Matrix4f ch = new Matrix4f(m).translate(0.3F, -0.49F - bob, -0.22F).rotateY(0.6F);
      Quaternionf q = new Quaternionf();
      Companions.box(ch, e, vc, q, -0.055F, -0.09F, -0.05F, 0.055F, 0.0F, 0.06F, 0xFFFFD43B, light);
      Companions.box(ch, e, vc, q, -0.06F, -0.06F, -0.03F, -0.05F, -0.02F, 0.04F, 0xFFF2B825, light);
      Companions.box(ch, e, vc, q, 0.05F, -0.06F, -0.03F, 0.06F, -0.02F, 0.04F, 0xFFF2B825, light);
      Matrix4f head = new Matrix4f(ch).translate(0.0F, -0.09F, -0.01F).rotateY((float)Math.sin(t * 1.1) * 0.5F).rotateX((float)Math.sin(t * 3.0) * 0.12F);
      Companions.box(head, e, vc, q, -0.042F, -0.075F, -0.04F, 0.042F, 0.0F, 0.04F, 0xFFFFDD55, light);
      Companions.box(head, e, vc, q, -0.016F, -0.04F, -0.07F, 0.016F, -0.022F, -0.04F, 0xFFFF8A1A, light);
      Companions.box(head, e, vc, q, -0.032F, -0.058F, -0.043F, -0.018F, -0.044F, -0.039F, 0xFF161616, light);
      Companions.box(head, e, vc, q, 0.018F, -0.058F, -0.043F, 0.032F, -0.044F, -0.039F, 0xFF161616, light);
      // Tuft on top.
      Companions.box(head, e, vc, q, -0.004F, -0.1F, -0.004F, 0.004F, -0.075F, 0.012F, 0xFFF2B825, light);
   }

   /** A flat ring (annulus) at height y, facing up and down. */
   private static void ringFlat(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float r0, float r1, float y, int argb, int light) {
      int sides = 28;
      for (int i = 0; i < sides; i++) {
         double a0 = i * Math.PI * 2 / sides;
         double a1 = (i + 1) * Math.PI * 2 / sides;
         Vector3f p0 = new Vector3f((float)Math.cos(a0) * r0, y, (float)Math.sin(a0) * r0);
         Vector3f p1 = new Vector3f((float)Math.cos(a1) * r0, y, (float)Math.sin(a1) * r0);
         Vector3f p2 = new Vector3f((float)Math.cos(a1) * r1, y, (float)Math.sin(a1) * r1);
         Vector3f p3 = new Vector3f((float)Math.cos(a0) * r1, y, (float)Math.sin(a0) * r1);
         Companions.quad(m, e, vc, p0, p1, p2, p3, argb, 1.0F, light);
      }
   }

   private static void shades(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      float z = -0.262F;
      Companions.box(m, e, vc, new Quaternionf(), -0.24F, -0.31F, z - 0.01F, 0.24F, -0.29F, z, 0xFF111114, light);
      for (int s = -1; s <= 1; s += 2) {
         float cx = s * 0.12F;
         Companions.box(m, e, vc, new Quaternionf(), cx - 0.1F, -0.3F, z - 0.012F, cx + 0.1F, -0.2F, z - 0.002F, 0xFF16161A, light);
         Companions.box(m, e, vc, new Quaternionf(), cx - 0.085F, -0.29F, z - 0.016F, cx + 0.085F, -0.21F, z - 0.01F, 0xE0101828, light);
         // A light glint sliding over the lenses.
         float g = (float)((t * 0.5) % 2.0) - 0.5F;
         if (g > -0.1F && g < 1.1F) {
            float gx = cx - 0.085F + g * 0.17F;
            Companions.box(m, e, vc, new Quaternionf().rotateZ(0.5F), gx - 0.006F, -0.285F, z - 0.018F, gx + 0.006F, -0.22F, z - 0.016F, 0x90FFFFFF, FULL);
         }

         Companions.box(m, e, vc, new Quaternionf(), s * 0.24F - 0.01F, -0.3F, z, s * 0.24F + 0.01F, -0.28F, z + 0.27F, 0xFF111114, light);
      }
   }

   private static void hearts(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t) {
      float z = -0.262F;
      float beat = 1.0F + 0.08F * (float)Math.max(0, Math.sin(t * 6.0));
      String[] heart = {".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."};
      for (int s = -1; s <= 1; s += 2) {
         float cx = s * 0.12F;
         float px = 0.026F * beat;
         for (int row = 0; row < heart.length; row++) {
            for (int col = 0; col < 7; col++) {
               if (heart[row].charAt(col) != 'X') {
                  continue;
               }

               boolean rim = row == 0 || col == 0 || col == 6 || heart[row].charAt(Math.max(0, col - 1)) != 'X' || heart[row].charAt(Math.min(6, col + 1)) != 'X'
                  || row + 1 < heart.length && heart[row + 1].charAt(col) != 'X';
               float x0 = cx + (col - 3.5F) * px;
               float y0 = -0.33F + row * px;
               Companions.box(m, e, vc, new Quaternionf(), x0, y0, z - 0.014F, x0 + px, y0 + px, z - 0.002F, rim ? 0xFFFFE0EE : 0xD0FF4D8D, light);
            }
         }

         Companions.box(m, e, vc, new Quaternionf(), s * 0.24F - 0.01F, -0.3F, z, s * 0.24F + 0.01F, -0.28F, z + 0.27F, 0xFFFFE0EE, light);
      }

      Companions.box(m, e, vc, new Quaternionf(), -0.03F, -0.29F, z - 0.01F, 0.03F, -0.27F, z, 0xFFFFE0EE, light);
   }

   /**
    * A bandana tied round the upper forehead with a knot and two ends that flutter at the back. Over
    * a helmet it sits wider and higher, so it's always on top. data: base / glow colours.
    */
   private static void bandana(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t, com.google.gson.JsonObject data, boolean helmet) {
      int base = 0xFF000000 | Integer.parseInt(data.has("base") ? data.get("base").getAsString() : "c2185b", 16);
      int glow = 0xFF000000 | Integer.parseInt(data.has("glow") ? data.get("glow").getAsString() : "ffffff", 16);
      boolean lightning = !data.has("lightning") || data.get("lightning").getAsBoolean();
      // Square, like the head: four flat sides just outside it (over a helmet: outside that).
      float r = helmet ? 0.325F : 0.262F;
      float y0 = helmet ? -0.53F : -0.47F;
      float y1 = y0 + 0.085F;
      float th = 0.018F;
      Quaternionf id = new Quaternionf();
      Companions.box(m, e, vc, id, -r - th, y0, -r - th, r + th, y1, -r, base, light);
      Companions.box(m, e, vc, id, -r - th, y0, r, r + th, y1, r + th, base, light);
      Companions.box(m, e, vc, id, -r - th, y0, -r, -r, y1, r, base, light);
      Companions.box(m, e, vc, id, r, y0, -r, r + th, y1, r, base, light);
      // Glowing edges top and bottom.
      float g = 0.002F;
      for (float yy : new float[]{y0, y1 - 0.012F}) {
         Companions.box(m, e, vc, id, -r - th - g, yy, -r - th - g, r + th + g, yy + 0.012F, -r - th, glow, FULL);
         Companions.box(m, e, vc, id, -r - th - g, yy, r + th, r + th + g, yy + 0.012F, r + th + g, glow, FULL);
         Companions.box(m, e, vc, id, -r - th - g, yy, -r - th, -r - th, yy + 0.012F, r + th, glow, FULL);
         Companions.box(m, e, vc, id, r + th, yy, -r - th, r + th + g, yy + 0.012F, r + th, glow, FULL);
      }

      if (lightning) {
         // Zigzag lightning round the four sides, flickering.
         int n = 9;
         for (int side = 0; side < 4; side++) {
            Matrix4f f = new Matrix4f(m).rotateY((float)(side * Math.PI / 2)).translate(0, 0, -r - th - 0.003F);
            for (int i = 0; i < n; i++) {
               float x = -r + (2 * r) * (i + 0.5F) / n;
               float yy = y0 + 0.03F + (i % 2 == 0 ? 0.0F : 0.025F);
               float on = (int)(t * 6 + i * 0.7 + side * 3) % 9 == 0 ? 1.3F : 1.0F;
               Companions.box(new Matrix4f(f).translate(x, yy, 0), e, vc, new Quaternionf().rotateZ(i % 2 == 0 ? 0.7F : -0.7F),
                  -0.03F, -0.004F, -0.002F, 0.03F, 0.004F, 0.0F, scale(glow, on), FULL);
            }
         }
      }

      // Knot at the back of the head and the two ends.
      float kz = r + th + 0.02F;
      float ky = (y0 + y1) / 2;
      ball(m, e, vc, 0.0F, ky, kz, 0.045F, base, light);
      for (int s = -1; s <= 1; s += 2) {
         float flap = (float)Math.sin(t * 5.0 + s) * 0.25F;
         Matrix4f tail = new Matrix4f(m).translate(s * 0.03F, ky, kz + 0.01F).rotateX(0.45F + flap).rotateZ(s * 0.25F);
         Companions.box(tail, e, vc, new Quaternionf(), -0.028F, 0.0F, -0.006F, 0.028F, 0.2F, 0.006F, base, light);
         Companions.box(tail, e, vc, new Quaternionf(), -0.03F, 0.188F, -0.008F, 0.03F, 0.2F, 0.008F, glow, FULL);
      }
   }

   // --- shapes -----------------------------------------------------------------------------------

   /** Vertical cylinder / cone piece around (cx, cz): radius r0 at y0, r1 at y1, with optional caps. */
   static void tube(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float cx, float cz, float r0, float r1, float y0, float y1, int sides, int argb, int light, boolean cap0, boolean cap1) {
      frustum(m, e, vc, new Vector3f(cx, y0, cz), r0, new Vector3f(cx, y1, cz), r1, sides, argb, light);
      if (cap0 && r0 > 0) {
         disc(m, e, vc, cx, y0, cz, r0, sides, argb, light, 1.0F);
      }

      if (cap1 && r1 > 0) {
         disc(m, e, vc, cx, y1, cz, r1, sides, argb, light, 0.55F);
      }
   }

   /** A ring of side faces between two horizontal circles (can lean: that's how tips bend). */
   static void frustum(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, Vector3f c0, float r0, Vector3f c1, float r1, int sides, int argb, int light) {
      for (int i = 0; i < sides; i++) {
         double a0 = i * Math.PI * 2 / sides;
         double a1 = (i + 1) * Math.PI * 2 / sides;
         Vector3f p0 = new Vector3f(c0.x + (float)Math.cos(a0) * r0, c0.y, c0.z + (float)Math.sin(a0) * r0);
         Vector3f p1 = new Vector3f(c0.x + (float)Math.cos(a1) * r0, c0.y, c0.z + (float)Math.sin(a1) * r0);
         Vector3f p2 = new Vector3f(c1.x + (float)Math.cos(a1) * r1, c1.y, c1.z + (float)Math.sin(a1) * r1);
         Vector3f p3 = new Vector3f(c1.x + (float)Math.cos(a0) * r1, c1.y, c1.z + (float)Math.sin(a0) * r1);
         // Daylight from the front-left-top: brighter faces turned to it.
         double mid = (a0 + a1) / 2;
         float shade = light == FULL ? 1.0F : 0.6F + 0.4F * (float)Math.max(0, Math.cos(mid - 4.2));
         Companions.quad(m, e, vc, p0, p1, p2, p3, argb, shade, light);
      }
   }

   private static void disc(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float cx, float y, float cz, float r, int sides, int argb, int light, float shade) {
      Vector3f c = new Vector3f(cx, y, cz);
      for (int i = 0; i < sides; i++) {
         double a0 = i * Math.PI * 2 / sides;
         double a1 = (i + 1) * Math.PI * 2 / sides;
         Vector3f p0 = new Vector3f(cx + (float)Math.cos(a0) * r, y, cz + (float)Math.sin(a0) * r);
         Vector3f p1 = new Vector3f(cx + (float)Math.cos(a1) * r, y, cz + (float)Math.sin(a1) * r);
         Companions.quad(m, e, vc, c, p0, p1, c, argb, light == FULL ? 1.0F : shade, light);
      }
   }

   private static void ball(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, float r, int argb, int light) {
      tube(m, e, vc, x, z, r * 0.6F, r, y - r, y - r * 0.4F, 8, argb, light, true, false);
      tube(m, e, vc, x, z, r, r, y - r * 0.4F, y + r * 0.4F, 8, argb, light, false, false);
      tube(m, e, vc, x, z, r, r * 0.6F, y + r * 0.4F, y + r, 8, argb, light, false, true);
   }

   private static void fluff(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float x, float y, float z, float r, int light) {
      ball(m, e, vc, x, y, z, r, 0xFFF4F4F4, light);
      for (int i = 0; i < 6; i++) {
         double a = i * Math.PI / 3;
         ball(m, e, vc, x + (float)Math.cos(a) * r * 0.6F, y + (i % 2 == 0 ? -1 : 1) * r * 0.3F, z + (float)Math.sin(a) * r * 0.6F, r * 0.55F, 0xFFFFFFFF, light);
      }
   }

   /** Upright 4-sided pyramid (an ear): base w × d, height h, standing on y=0 going up. */
   private static void pyramid(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float w, float d, float h, int argb, int light, float z) {
      Vector3f tip = new Vector3f(0, -h, z);
      Vector3f a = new Vector3f(-w, 0, -d + z);
      Vector3f b = new Vector3f(w, 0, -d + z);
      Vector3f c = new Vector3f(w, 0, d + z);
      Vector3f dd = new Vector3f(-w, 0, d + z);
      Companions.quad(m, e, vc, a, b, tip, tip, argb, 1.0F, light);
      Companions.quad(m, e, vc, b, c, tip, tip, argb, 0.8F, light);
      Companions.quad(m, e, vc, c, dd, tip, tip, argb, 0.7F, light);
      Companions.quad(m, e, vc, dd, a, tip, tip, argb, 0.8F, light);
   }

   /** A thin arch from the band to the top of the crown (velvet cap ribs). */
   private static void arc(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, float angle, float r, float y0, float y1, int argb, int light) {
      Vector3f prev = null;
      for (int i = 0; i <= 6; i++) {
         float k = i / 6.0F;
         float rr = r * (float)Math.cos(k * Math.PI / 2);
         Vector3f p = new Vector3f((float)Math.cos(angle) * rr, y0 + (y1 - y0) * (float)Math.sin(k * Math.PI / 2), (float)Math.sin(angle) * rr);
         if (prev != null) {
            frustum(m, e, vc, prev, 0.02F, p, 0.02F, 6, argb, light);
         }

         prev = p;
      }
   }

   private static int mix(int a, int b, float t) {
      t = Math.max(0, Math.min(1, t));
      int r = (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
      int g = (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
      int bl = (int)((a & 255) + ((b & 255) - (a & 255)) * t);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   private static int scale(int argb, float k) {
      int r = Math.min(255, (int)((argb >> 16 & 255) * k));
      int g = Math.min(255, (int)((argb >> 8 & 255) * k));
      int b = Math.min(255, (int)((argb & 255) * k));
      return argb & 0xFF000000 | r << 16 | g << 8 | b;
   }
}
