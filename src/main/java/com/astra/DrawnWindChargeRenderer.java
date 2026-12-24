package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.AbstractWindCharge;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class DrawnWindChargeRenderer extends EntityRenderer<AbstractWindCharge, ThrownItemRenderState> {
   private static final ItemStack WIND_CHARGE = new ItemStack(Items.WIND_CHARGE);
   private final ItemModelResolver itemModelManager;

   public DrawnWindChargeRenderer(Context ctx) {
      super(ctx);
      this.itemModelManager = ctx.getItemModelResolver();
   }

   public ThrownItemRenderState createRenderState() {
      return new ThrownItemRenderState();
   }

   public void extractRenderState(AbstractWindCharge entity, ThrownItemRenderState state, float tickDelta) {
      super.extractRenderState(entity, state, tickDelta);
      this.itemModelManager.updateForNonLiving(state.item, WIND_CHARGE, ItemDisplayContext.GROUND, entity);
   }

   public void submit(ThrownItemRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
      matrices.pushPose();
      matrices.mulPose(camera.orientation);
      state.item.submit(matrices, queue, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
      matrices.popPose();
      super.submit(state, matrices, queue, camera);
   }
}
