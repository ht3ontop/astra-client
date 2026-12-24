package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.astra.studio.view.ItemOpacity;
import com.astra.studio.view.ShieldStatus;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ShieldSpecialRenderer.class})
public abstract class ShieldTintMixin {
   @Unique
   private static boolean astra$firstPerson;
   private static final String SUBMIT = "submit(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V";

   @Inject(
      method = {"submit(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V"},
      at = {@At("HEAD")}
   )
   private void astra$context(
      DataComponentMap components, ItemDisplayContext context, PoseStack matrices, SubmitNodeCollector collector, int light, int overlay, boolean glint, int outline, CallbackInfo ci
   ) {
      astra$firstPerson = context.firstPerson();
   }

   @Unique
   private static int astra$tintFor(int tint) {
      int out = tint;
      if (astra$firstPerson && ShieldStatus.active()) {
         out = ShieldStatus.tint();
      } else if (!astra$firstPerson && ShieldStatus.holderTint != 0) {
         out = ShieldStatus.holderTint;
      }

      float opacity = ItemOpacity.current;
      if (opacity < 1.0F) {
         out = out & 16777215 | Math.round(Math.max(0.05F, opacity) * 255.0F) << 24;
      }

      return out;
   }

   @WrapOperation(
      method = {"submit(Lnet/minecraft/core/component/DataComponentMap;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIZI)V"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModelPart(Lnet/minecraft/client/model/geom/ModelPart;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ZZILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;I)V"
      )}
   )
   private void astra$tint(
      SubmitNodeCollector collector,
      ModelPart part,
      PoseStack matrices,
      RenderType type,
      int light,
      int overlay,
      TextureAtlasSprite sprite,
      boolean sheeted,
      boolean foil,
      int tint,
      CrumblingOverlay crumbling,
      int outline,
      Operation<Void> original
   ) {
      original.call(new Object[]{collector, part, matrices, type, light, overlay, sprite, sheeted, foil, astra$tintFor(tint), crumbling, outline});
   }
}
