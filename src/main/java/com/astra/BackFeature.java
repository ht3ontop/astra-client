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

/**
 * Back cosmetics (kind "back", data "model3d"): things worn on the body — a winter scarf around the
 * neck with an end that sways, and blades on the back with sparks / embers. They move with the body.
 * Body space: x -0.25..0.25, y 0 (shoulders) .. 0.75 (hips), z -0.125 (chest) .. 0.125 (back); y points down.
 */
public class BackFeature extends RenderLayer<AvatarRenderState, PlayerModel> {
   private static final int FULL = Companions.FULL;

   public BackFeature(RenderLayerParent<AvatarRenderState, PlayerModel> ctx) {
      super(ctx);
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

      Cosmetics.Cosmetic c = Cosmetics.wornFor(state, owner, "back");
      if (c == null || !c.data().has("model3d")) {
         return;
      }

      double t = (System.nanoTime() % 1_000_000_000_000L) / 1.0E9 + (owner.hashCode() & 255) * 0.07;
      String model = c.data().get("model3d").getAsString();
      // A chestplate makes the body thicker: everything moves out a little.
      float armour = state.chestEquipment.isEmpty() ? 0.0F : 0.065F;
      float walk = Math.min(1.0F, state.walkAnimationSpeed);
      matrices.pushPose();
      this.getParentModel().body.translateAndRotate(matrices);
      CosmeticPhysics.Motion motion = CosmeticPhysics.of(owner);
      if (!model.equals("scarf")) {
         // Blades on the back hang from the shoulders: they lag a little and sway in the breeze.
         CosmeticPhysics.swing(matrices, motion, 0.35F);
         matrices.translate(0.0F, motion.dragY * 0.25F, 0.0F);
      }

      int tint = Extras.tintOf(owner, "back");
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(SongPanel.white()), (entry, vc) -> Companions.tinted(tint, () -> {
         Matrix4f m = entry.pose();
         switch (model) {
            case "scarf" -> scarf(m, entry, vc, light, t, armour, walk, motion);
            case "yinyang" -> yinyang(m, entry, vc, light, t, armour);
            case "pumpkin" -> pumpkinBlade(m, entry, vc, light, t, armour);
            default -> {
            }
         }
      }));
      matrices.popPose();
   }

   // --- winter scarf -------------------------------------------------------------------------------

   private static final int SCARF_RED = 0xFFD12C4A;
   private static final int SCARF_WHITE = 0xFFF4ECE6;

   private static void scarf(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t, float armour, float walk, CosmeticPhysics.Motion mo) {
      float o = armour;
      Quaternionf q = new Quaternionf();
      // Collar: stripes of red and white all round the neck.
      float y0 = -0.03F;
      float y1 = 0.085F;
      int seg = 0;
      for (float x = -0.29F - o; x < 0.29F + o - 0.001F; x += 0.0725F) {
         float x1 = Math.min(0.29F + o, x + 0.0725F);
         int col = seg++ % 2 == 0 ? SCARF_RED : SCARF_WHITE;
         Companions.box(m, e, vc, q, x, y0, -0.175F - o, x1, y1, -0.125F - o, col, light);
         Companions.box(m, e, vc, q, x, y0, 0.125F + o, x1, y1, 0.175F + o, col, light);
      }

      for (int s = -1; s <= 1; s += 2) {
         float xa = s < 0 ? -0.29F - o : 0.25F + o;
         Companions.box(m, e, vc, q, xa, y0, -0.175F - o, xa + 0.04F, y1, 0.175F + o, s < 0 ? SCARF_WHITE : SCARF_RED, light);
      }

      // The knot at the front left, then the end hanging down and swaying (more while walking).
      Companions.box(m, e, vc, q, -0.17F, 0.02F, -0.2F - o, -0.05F, 0.12F, -0.16F - o, SCARF_RED, light);
      Matrix4f end = new Matrix4f(m).translate(-0.11F, 0.11F, -0.185F - o);
      // The end is a chain of 7 links: the body's lag (starting, stopping, turning, jumping) and the
      // wind bend it a little more at every link, with a flutter running down it.
      float flut = mo.flutter; // only from your own movement now (no idle ripple)
      for (int i = 0; i < 7; i++) {
         float k = (i + 1) / 7.0F;
         float wave = (float)Math.sin(t * (3.0 + flut * 2.0) - i * 0.7);
         // It hangs on the chest, so it can only swing out (any push lifts it off the body), never into it.
         float pitchLink = Math.min(0.0F, (-Math.abs(mo.pitch) * 0.5F - Math.abs(mo.windFwd) * 0.06F) * (0.35F + k) + wave * 0.05F * flut * k);
         float rollLink = (-mo.roll * 0.6F + mo.windSide * 0.12F + mo.yaw * 0.5F) * (0.35F + k) + (float)Math.sin(t * 1.9 - i * 0.6) * 0.04F * flut * k;
         end.rotateX(pitchLink / 3.0F).rotateZ(rollLink / 3.0F);
         int col = i % 2 == 0 ? SCARF_WHITE : SCARF_RED;
         Companions.box(end, e, vc, q, -0.05F, 0.0F, -0.016F, 0.05F, 0.062F, 0.016F, col, light);
         end.translate(0.0F, 0.06F, 0.0F);
      }

      // Fringe at the end.
      for (int k = 0; k < 5; k++) {
         float x = -0.042F + k * 0.021F;
         Companions.box(end, e, vc, q, x - 0.006F, 0.0F, -0.008F, x + 0.006F, 0.035F, 0.008F, SCARF_RED, light);
      }
   }

   // --- blades on the back --------------------------------------------------------------------------

   /** One sword pointing down along +y from the hilt at the origin (blade length len). */
   private static void sword(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, int blade, int edge, boolean edgeGlow, int grip, int guard, float len) {
      Quaternionf q = new Quaternionf();
      // Grip, pommel, guard.
      Companions.box(m, e, vc, q, -0.02F, -0.17F, -0.02F, 0.02F, 0.0F, 0.02F, grip, light);
      for (int i = 0; i < 4; i++) {
         float y = -0.15F + i * 0.04F;
         Companions.box(m, e, vc, q, -0.023F, y, -0.023F, 0.023F, y + 0.012F, 0.023F, guard, light);
      }

      Companions.box(m, e, vc, q, -0.03F, -0.21F, -0.03F, 0.03F, -0.17F, 0.03F, guard, light);
      Companions.box(m, e, vc, q, -0.075F, 0.0F, -0.028F, 0.075F, 0.03F, 0.028F, guard, light);
      // Blade with a bright edge along one side, narrowing to the tip.
      int steps = 8;
      for (int i = 0; i < steps; i++) {
         float y0 = 0.03F + len * i / steps;
         float y1 = 0.03F + len * (i + 1) / steps;
         float w = 0.032F * (i < steps - 2 ? 1.0F : (steps - i) / 3.0F);
         Companions.box(m, e, vc, q, -w, y0, -0.009F, w * 0.4F, y1, 0.009F, blade, light);
         Companions.box(m, e, vc, q, w * 0.4F, y0, -0.007F, w, y1, 0.007F, edge, edgeGlow ? FULL : light);
      }
   }

   /** Sparks / embers drifting off a blade lying from (x0, y0) to (x1, y1) on the back. */
   private static void sparks(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, double t, float x0, float y0, float x1, float y1, float z, int[] cols, float rise, int n, int seed) {
      for (int i = 0; i < n; i++) {
         double life = (t * 0.55 + i * 0.37 + seed * 0.13) % 1.0;
         float along = (float)((i * 0.618 + seed * 0.21) % 1.0);
         float x = x0 + (x1 - x0) * along + (float)Math.sin(t * 2 + i) * 0.03F;
         float y = y0 + (y1 - y0) * along - rise * (float)life;
         float zz = z + 0.02F + 0.12F * (float)life;
         int alpha = (int)(255 * Math.min(1.0, Math.min(life * 6, (1 - life) * 2.5)));
         float s = 0.012F * (1.0F - (float)life * 0.5F);
         Quaternionf spin = new Quaternionf().rotateXYZ((float)(t * 3 + i), (float)(t * 2 + i), 0.0F);
         Companions.box(new Matrix4f(m).translate(x, y, zz), e, vc, spin, -s, -s, -s, s, s, s, alpha << 24 | cols[i % cols.length] & 0xFFFFFF, FULL);
      }
   }

   private static void yinyang(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t, float armour) {
      float z = 0.2F + armour;
      // Two crossed swords: hilts over the shoulders, blades down to the hips.
      for (int s = -1; s <= 1; s += 2) {
         boolean dark = s < 0;
         Matrix4f sw = new Matrix4f(m).translate(s * 0.24F, -0.22F, z + (dark ? 0.0F : 0.03F)).rotateZ(s * 0.62F).scale(1.9F, 1.0F, 1.5F);
         sword(sw, e, vc, light, dark ? 0xFF16161A : 0xFFEDEDF2, dark ? 0xFFF4F4F8 : 0xFF202026, !dark, dark ? 0xFF3A1E1E : 0xFF6B3A2E,
            dark ? 0xFFDADADF : 0xFF2A2A30, 0.78F);
      }

      sparks(m, e, vc, t, -0.2F, -0.05F, 0.25F, 0.65F, z, new int[]{0xFFFFFFFF, 0xFF1A1A1E}, 0.35F, 9, 1);
      sparks(m, e, vc, t, 0.2F, -0.05F, -0.25F, 0.65F, z, new int[]{0xFF1A1A1E, 0xFFFFFFFF}, 0.35F, 9, 2);
   }

   private static void pumpkinBlade(Matrix4f m, PoseStack.Pose e, VertexConsumer vc, int light, double t, float armour) {
      float z = 0.2F + armour;
      Matrix4f sw = new Matrix4f(m).translate(0.25F, -0.24F, z).rotateZ(0.6F).scale(1.9F, 1.0F, 1.5F);
      sword(sw, e, vc, light, 0xFF6E7480, 0xFFFF8A1A, true, 0xFF1D1410, 0xFFE8731C, 0.82F);
      // The guard is a little pumpkin with ribs and a green stem.
      Quaternionf q = new Quaternionf();
      Companions.box(sw, e, vc, q, -0.055F, -0.03F, -0.05F, 0.055F, 0.06F, 0.05F, 0xFFF08A24, light);
      for (int i = -1; i <= 1; i++) {
         Companions.box(sw, e, vc, q, i * 0.03F - 0.006F, -0.032F, -0.052F, i * 0.03F + 0.006F, 0.062F, 0.052F, 0xFFC4621A, light);
      }

      Companions.box(sw, e, vc, q, -0.012F, -0.06F, -0.012F, 0.012F, -0.03F, 0.012F, 0xFF4E8A2E, light);
      // Jack-o-lantern face glowing on the guard.
      Companions.box(sw, e, vc, q, -0.03F, 0.0F, -0.056F, -0.012F, 0.016F, -0.051F, 0xFFFFE07A, FULL);
      Companions.box(sw, e, vc, q, 0.012F, 0.0F, -0.056F, 0.03F, 0.016F, -0.051F, 0xFFFFE07A, FULL);
      Companions.box(sw, e, vc, q, -0.03F, 0.03F, -0.056F, 0.03F, 0.042F, -0.051F, 0xFFFFE07A, FULL);
      sparks(m, e, vc, t, 0.21F, -0.08F, -0.25F, 0.7F, z, new int[]{0xFFFF9A2E, 0xFFFFD25C, 0xFFFF5A1A}, 0.45F, 12, 3);
   }
}
