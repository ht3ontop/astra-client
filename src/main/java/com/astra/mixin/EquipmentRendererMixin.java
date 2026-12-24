package com.astra.mixin;

import com.astra.DamageTint;
import com.astra.Effects;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//#if MC < 26.3
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
//#endif
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
//#if MC < 26.3
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//#endif
import net.minecraft.resources.Identifier;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EquipmentLayerRenderer.class)
public class EquipmentRendererMixin {
   private static final String RENDER = "render(Lnet/minecraft/client/render/entity/equipment/EquipmentModel$LayerType;Lnet/minecraft/registry/RegistryKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/util/Identifier;II)V";
   @Unique
   private RenderType astra$hurtLayer;

   @Unique
   private static boolean astra$tints(Object state) {
      return Effects.damageTint && Effects.tintTarget != Effects.TintTarget.PLAYER && state instanceof LivingEntityRenderState living && living.hasRedOverlay;
   }

   @WrapOperation(
      method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;")
   )
   private RenderType astra$hurtArmourLayer(Identifier texture, Operation<RenderType> original, @Local(argsOnly = true) Object state) {
      if (!astra$tints(state)) {
         this.astra$hurtLayer = null;
         return (RenderType)original.call(new Object[]{texture});
      } else {
         this.astra$hurtLayer = RenderTypes.entityCutoutNoCullZOffset(texture);
         return this.astra$hurtLayer;
      }
   }

   @WrapOperation(
      method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"
      )
   )
   private void astra$hurtArmourOverlay(
      OrderedSubmitNodeCollector queue,
      Model<?> model,
      Object state,
      PoseStack matrices,
      RenderType layer,
      int light,
      int overlay,
      int color,
      //#if MC >= 26.3
      //$$ net.minecraft.client.renderer.texture.UvMapping sprite,
      //$$ int outline,
      //#else
      TextureAtlasSprite sprite,
      int outline,
      CrumblingOverlay crumbling,
      //#endif
      Operation<Void> original
   ) {
      if (layer != null && layer == this.astra$hurtLayer) {
         int g = DamageTint.currentGradient;
         overlay = g >= 0 ? g : OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(true));
      }

      //#if MC >= 26.3
      //$$ original.call(new Object[]{queue, model, state, matrices, layer, light, overlay, color, sprite, outline});
      //#else
      original.call(new Object[]{queue, model, state, matrices, layer, light, overlay, color, sprite, outline, crumbling});
      //#endif
   }
}
