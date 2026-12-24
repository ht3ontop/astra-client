package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import com.astra.studio.compat.Compat;
import com.astra.studio.view.ItemOpacity;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.Direction;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   targets = {"net/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState"}
)
public abstract class ItemOpacityMixin {
   private static final String SUBMIT = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V";
   private static final String SUBMIT_ITEM = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitItem";

   @WrapOperation(
      method = {"submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemDisplayContext;III[ILjava/util/List;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;)V"
      )}
   )
   private void astra$opacity(
      SubmitNodeCollector collector,
      PoseStack matrices,
      ItemDisplayContext context,
      int light,
      int overlay,
      int outline,
      int[] tints,
      List<BakedQuad> quads,
      RenderType type,
      FoilType foil,
      Operation<Void> original
   ) {
      if (!(ItemOpacity.current >= 1.0F) && !quads.isEmpty()) {
         astra$glass(collector, matrices, tints, quads, light, overlay);
      } else {
         original.call(new Object[]{collector, matrices, context, light, overlay, outline, tints, quads, type, foil});
      }
   }

   @Unique
   private static void astra$glass(SubmitNodeCollector collector, PoseStack matrices, int[] tints, List<BakedQuad> quads, int light, int overlay) {
      float opacity = ItemOpacity.current;
      TextureAtlasSprite sprite = quads.get(0).sprite();
      RenderType type = Compat.translucent(sprite.atlasLocation());
      collector.submitCustomGeometry(matrices, type, (pose, buffer) -> {
         Vector3f normal = new Vector3f();
         Vector3f at = new Vector3f();

         for (BakedQuad q : quads) {
            Direction side = q.direction();
            pose.transformNormal(side.getStepX(), side.getStepY(), side.getStepZ(), normal);
            Vector3fc corner = q.position0();
            pose.pose().transformPosition(corner.x(), corner.y(), corner.z(), at);
            if (!(normal.dot(at) >= 0.0F)) {
               int index = q.isTinted() ? q.tintIndex() : -1;
               int tint = index >= 0 && tints != null && index < tints.length ? tints[index] : -1;
               buffer.putBulkData(pose, q, (tint >> 16 & 0xFF) / 255.0F, (tint >> 8 & 0xFF) / 255.0F, (tint & 0xFF) / 255.0F, opacity, light, overlay);
            }
         }
      });
   }
}
