package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;

/**
 * Fast Items: dropped items drawn like in Lunar / Badlion. Flat items (swords, potions...) turn into a
 * flat card without side edges, and every item faces the camera instead of spinning. Inspired by the
 * Fast Items mod (CC0); written for Astra.
 */
public final class FastItems {
   private FastItems() {
   }

   /** Does Fast Items change this item (blocks only with "3D items" on)? */
   public static boolean applies(ItemEntityRenderState state) {
      return Effects.fastItems && state.item != null && !state.item.isEmpty() && (Effects.fastItems3d || !state.item.usesBlockLight());
   }

   /** Right before the item is drawn: face the camera, flat items without their sides. */
   public static void face(ItemEntityRenderState state, PoseStack matrices, CameraRenderState camera) {
      if (!applies(state)) {
         return;
      }

      //#if MC >= 26.3
      //$$ matrices.rotate(camera.orientation);
      //$$ matrices.rotateDegrees(Axis.YP, 180.0F);
      //#else
      matrices.mulPose(camera.orientation);
      matrices.mulPose(Axis.YP.rotationDegrees(180.0F));
      //#endif
      if (!state.item.usesBlockLight() && !Effects.fastItemsSides) {
         matrices.scale(1.0F, 1.0F, 0.01F);
      }
   }
}
