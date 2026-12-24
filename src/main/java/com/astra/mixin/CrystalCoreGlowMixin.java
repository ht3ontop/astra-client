package com.astra.mixin;

import com.astra.CrystalGlow;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Styles › Crystal › Glow (see CrystalGlow): swirling light on the core and a halo around it. */
@Mixin(EndCrystalRenderer.class)
public abstract class CrystalCoreGlowMixin {
   @Unique
   private CrystalGlow.CoreModel[] astra$glow;

   @Inject(method = "<init>", at = @At("TAIL"))
   private void astra$bakeCore(EntityRendererProvider.Context ctx, CallbackInfo ci) {
      this.astra$glow = new CrystalGlow.CoreModel[CrystalGlow.LAYERS];
      for (int i = 0; i < CrystalGlow.LAYERS; i++) {
         this.astra$glow[i] = new CrystalGlow.CoreModel(ctx.bakeLayer(ModelLayers.END_CRYSTAL), i);
      }
   }

   @Inject(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/EndCrystalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V",
      at = @At("HEAD")
   )
   private void astra$glowCore(EndCrystalRenderState state, PoseStack pose, SubmitNodeCollector queue, CameraRenderState camera, CallbackInfo ci) {
      float intensity = CrystalGlow.intensity();
      if (intensity <= 0.01F || this.astra$glow == null || state.isInvisible) {
         return;
      }
      RenderType layer = RenderTypes.energySwirl(CrystalGlow.TEXTURE, 0.0F, 0.0F);
      pose.pushPose();
      pose.scale(2.0F, 2.0F, 2.0F);
      pose.translate(0.0F, -0.5F, 0.0F);
      for (int i = 0; i < this.astra$glow.length; i++) {
         queue.submitModel(this.astra$glow[i], state, pose, layer, 0xF000F0, OverlayTexture.NO_OVERLAY, CrystalGlow.tint(i, intensity), null, 0, null);
      }
      pose.popPose();
      float centerY = 2.0F + EndCrystalRenderer.getY(state.ageInTicks);
      float radius = CrystalGlow.haloRadius(intensity);
      int color = CrystalGlow.haloTint(CrystalGlow.coreColor(), intensity);
      pose.pushPose();
      pose.translate(0.0F, centerY, 0.0F);
      pose.mulPose(camera.orientation);
      queue.submitCustomGeometry(pose, RenderTypes.eyes(CrystalGlow.HALO), (entry, vc) -> CrystalGlow.halo(vc, entry, radius, color));
      pose.popPose();
   }
}
