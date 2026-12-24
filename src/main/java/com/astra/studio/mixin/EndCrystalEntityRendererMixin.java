package com.astra.studio.mixin;

import com.astra.studio.compat.Compat;
import com.astra.studio.glow.CrystalGlow;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EndCrystalRenderer.class})
public abstract class EndCrystalEntityRendererMixin {
   @Unique
   private CrystalGlow.CoreModel[] astra$glow;

   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")}
   )
   private void astra$createGlow(Context context, CallbackInfo ci) {
      this.astra$glow = new CrystalGlow.CoreModel[CrystalGlow.LAYERS];

      for (int i = 0; i < CrystalGlow.LAYERS; i++) {
         this.astra$glow[i] = new CrystalGlow.CoreModel(context.bakeLayer(ModelLayers.END_CRYSTAL), i);
      }
   }

   @Inject(
      method = {"submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V"},
      at = {@At("HEAD")}
   )
   private void astra$renderGlow(EndCrystalRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera, CallbackInfo ci) {
      float intensity = CrystalGlow.intensity();
      if (!(intensity <= 0.01F) && this.astra$glow != null) {
         RenderType layer = Compat.energySwirl(CrystalGlow.TEXTURE, 0.0F, 0.0F);
         matrices.pushPose();
         matrices.scale(2.0F, 2.0F, 2.0F);
         matrices.translate(0.0F, -0.5F, 0.0F);

         for (int i = 0; i < this.astra$glow.length; i++) {
            queue.submitModel(
               this.astra$glow[i], state, matrices, layer, 15728880, OverlayTexture.NO_OVERLAY, CrystalGlow.tint(i, intensity), null, 0, null
            );
         }

         matrices.popPose();
         float centerY = 2.0F + EndCrystalRenderer.getY(state.ageInTicks);
         float radius = CrystalGlow.haloRadius(intensity);
         int color = CrystalGlow.haloTint(CrystalGlow.worldColor(), intensity);
         matrices.pushPose();
         matrices.translate(0.0F, centerY, 0.0F);
         matrices.mulPose(camera.orientation);
         queue.submitCustomGeometry(matrices, Compat.glow(CrystalGlow.HALO), (entry, vc) -> CrystalGlow.halo(vc, entry, radius, color));
         matrices.popPose();
      }
   }
}
