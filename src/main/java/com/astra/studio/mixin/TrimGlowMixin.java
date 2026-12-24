package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.astra.studio.glow.AdditiveGlow;
import com.astra.studio.glow.TrimGlow;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.model.Model;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({EquipmentLayerRenderer.class})
public abstract class TrimGlowMixin {
   private static final String RENDER = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V";

   @WrapOperation(
      method = {"renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/OrderedSubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"
      )}
   )
   private void astra$trimGlow(
      OrderedSubmitNodeCollector collector,
      Model model,
      Object state,
      PoseStack matrices,
      RenderType layer,
      int light,
      int overlay,
      int color,
      TextureAtlasSprite sprite,
      int outline,
      CrumblingOverlay crumbling,
      Operation<Void> original
   ) {
      boolean trim = layer == Sheets.armorTrimsSheet(false) || layer == Sheets.armorTrimsSheet(true);
      if (trim && TrimGlow.active()) {
         original.call(new Object[]{collector, model, state, matrices, layer, 15728880, overlay, color, sprite, outline, crumbling});
         RenderType glow = AdditiveGlow.of(Sheets.ARMOR_TRIMS_SHEET);
         int glowColor = TrimGlow.colorFor(sprite.contents().name().getPath());

         for (int i = 0; i < TrimGlow.passes(); i++) {
            collector.submitModel(model, state, matrices, glow, 15728880, overlay, TrimGlow.tint(i, glowColor), sprite, 0, null);
         }
      } else {
         original.call(new Object[]{collector, model, state, matrices, layer, light, overlay, color, sprite, outline, crumbling});
      }
   }
}
