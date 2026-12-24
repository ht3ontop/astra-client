package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Troll emote "Washing Machine": the player is hidden (Emotes.pose) and a washing machine stands
 * there instead, shaking through its spin cycle with laundry turning behind the round door.
 * Model space: y points down, the feet are at y 1.5, the front of the player is -z.
 */
public class TrollFeature extends RenderLayer<AvatarRenderState, PlayerModel> {
   public TrollFeature(RenderLayerParent<AvatarRenderState, PlayerModel> ctx) {
      super(ctx);
   }

   @Override
   public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yaw, float pitch) {
      if (com.astra.PerfLimits.farCosmetic(state)) {
         return;
      }

      java.util.UUID owner = Emotes.STATE_OWNER.get(state);
      if (owner == null || !"washer".equals(Emotes.runningId(owner))) {
         return;
      }

      float t = Emotes.runningSeconds(owner);
      queue.submitCustomGeometry(matrices, RenderTypes.entityTranslucent(SongPanel.white()), (e, vc) -> washer(e.pose(), e, vc, light, t));
   }

   private static void washer(Matrix4f base, PoseStack.Pose e, com.mojang.blaze3d.vertex.VertexConsumer vc, int light, float t) {
      // Calm wash for 3 s, then the spin: the machine rattles and hops a little.
      boolean spin = t > 3.0F;
      float shake = spin ? (float)Math.sin(t * 55.0) * 0.025F : (float)Math.sin(t * 9.0) * 0.006F;
      float hop = spin ? Math.abs((float)Math.sin(t * 27.0)) * 0.02F : 0.0F;
      Matrix4f m = new Matrix4f(base).translate(shake, -hop, 0.0F);
      Quaternionf none = new Quaternionf();
      // Body, top panel, buttons.
      Companions.box(m, e, vc, none, -0.42F, 0.36F, -0.4F, 0.42F, 1.5F, 0.4F, 0xFFEDEFF2, light);
      Companions.box(m, e, vc, none, -0.42F, 0.36F, -0.405F, 0.42F, 0.5F, -0.4F, 0xFFC9CDD4, light);
      Companions.box(m, e, vc, none, 0.18F, 0.4F, -0.41F, 0.34F, 0.46F, -0.405F, 0xFF2E3440, light);
      Companions.box(m, e, vc, none, -0.34F, 0.4F, -0.41F, -0.28F, 0.46F, -0.405F, spin ? 0xFFFF5555 : 0xFF55FF7A, light);
      Companions.box(m, e, vc, none, -0.24F, 0.4F, -0.41F, -0.18F, 0.46F, -0.405F, 0xFF8C93A0, light);
      // Round door on the front (rings in the x/y plane).
      Matrix4f door = new Matrix4f(m).translate(0.0F, 1.0F, -0.432F).rotateX((float)Math.PI / 2.0F);
      Companions.ring(door, e, vc, 0.24F, 0.31F, 0xFFAEB4BE, 0.0F);
      Companions.ring(door, e, vc, 0.0F, 0.24F, 0xB0385E8C, 0.002F);
      // Laundry tumbling behind the glass.
      float turn = t * (spin ? 14.0F : 3.0F);
      int[] cols = {0xFFE05555, 0xFF4F8BFF, 0xFFFFD25C, 0xFFFFFFFF};
      for (int i = 0; i < 4; i++) {
         double a = turn + i * Math.PI / 2.0;
         float r = 0.13F;
         float x = (float)Math.cos(a) * r;
         float y = 1.0F + (float)Math.sin(a) * r;
         Companions.box(m, e, vc, none, x - 0.05F, y - 0.035F, -0.428F, x + 0.05F, y + 0.035F, -0.405F, cols[i], light);
      }
   }
}
