package com.astra.shield;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.MaterialSet;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

/**
 * Draws a shield tinted with its Shield Status colour (handle and plate on the plain shield texture, banner
 * patterns on top). Port of ShieldSpecialSubmitter from ShieldStatus by Walksy (MIT License);
 * the custom banner texture overlay of the original is not ported.
 */
public final class ShieldStatusRenderer {
   private ShieldStatusRenderer() {
   }

   public static void submit(ShieldModel model, MaterialSet materials, ItemDisplayContext context, DataComponentMap components,
                             PoseStack poseStack, SubmitNodeCollector collector, int light, int overlay, boolean hasFoil) {
      ShieldStatus.checkDisplayContext(context);
      Identifier sheet = ShieldStatus.shieldSheet();
      int color = ShieldStatus.seeThrough(ShieldStatus.getColor(ShieldStatus.getFocusedPlayer()));
      collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(sheet),
         (pose, consumer) -> submitShieldModel(model, materials, pose, components, light, overlay, hasFoil, color, sheet));
   }

   private static void submitShieldModel(ShieldModel model, MaterialSet materials, PoseStack.Pose pose, DataComponentMap components,
                                         int light, int overlay, boolean hasFoil, int color, Identifier sheet) {
      PoseStack poseStack = new PoseStack();
      poseStack.last().set(pose);
      poseStack.pushPose();
      BannerPatternLayers patterns = components != null ? components.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY) : BannerPatternLayers.EMPTY;
      DyeColor baseColor = components != null ? components.get(DataComponents.BASE_COLOR) : null;
      boolean hasPatterns = !patterns.layers().isEmpty() || baseColor != null;
      RenderType renderType = RenderTypes.entityTranslucent(sheet);
      MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
      VertexConsumer consumer = ItemRenderer.getFoilBuffer(buffers, renderType, false, hasFoil);
      model.handle().render(poseStack, consumer, light, overlay, color);
      model.plate().render(poseStack, consumer, light, overlay, color);
      if (hasPatterns) {
         submitPatternLayer(model, materials, Sheets.SHIELD_BASE, buffers, poseStack, light, overlay, Objects.requireNonNullElse(baseColor, DyeColor.WHITE));
         for (int i = 0; i < 16 && i < patterns.layers().size(); i++) {
            BannerPatternLayers.Layer layer = patterns.layers().get(i);
            submitPatternLayer(model, materials, Sheets.getShieldMaterial(layer.pattern()), buffers, poseStack, light, overlay, layer.color());
         }
      }
      poseStack.popPose();
      buffers.endBatch();
   }

   private static void submitPatternLayer(ShieldModel model, MaterialSet materials, Material sprite, MultiBufferSource.BufferSource buffers,
                                          PoseStack poseStack, int light, int overlay, DyeColor color) {
      model.plate().render(poseStack, sprite.buffer(materials, buffers, RenderTypes::entityTranslucent), light, overlay, ShieldStatus.seeThrough(color.getTextureDiffuseColor()));
   }
}
