package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.crystal.EndCrystalModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * 3D Crystals: an end crystal item in your hand, on the ground or in an item frame is drawn as the real spinning
 * crystal (the entity model, with your crystal style's texture and the crystal glow). The hotbar and inventory keep
 * their icon. Items with their own model (custom model data / another item model from a pack or server) stay as
 * they are.
 */
public final class Crystal3D implements SpecialModelRenderer<ItemDisplayContext> {
   private static final Crystal3D INSTANCE = new Crystal3D();
   private static final Vector3f[] EXTENTS = {new Vector3f(0.28F, 0.28F, 0.28F), new Vector3f(0.72F, 0.72F, 0.72F)};
   private EndCrystalModel model;
   private CrystalGlow.CoreModel[] glow;

   private Crystal3D() {
   }

   /** Should this stack be drawn as the 3D crystal here? */
   public static boolean active(ItemStack stack, ItemDisplayContext context) {
      return Effects.crystal3d
         && context != ItemDisplayContext.GUI
         && stack.is(Items.END_CRYSTAL)
         && !stack.has(DataComponents.CUSTOM_MODEL_DATA)
         && Objects.equals(stack.get(DataComponents.ITEM_MODEL), stack.getPrototype().get(DataComponents.ITEM_MODEL));
   }

   /** Fills the item's render state with one layer that draws the crystal model. */
   public static void append(ItemStackRenderState output, ItemDisplayContext context) {
      ItemStackRenderState.LayerRenderState layer = output.newLayer();
      layer.setExtents(() -> EXTENTS);
      layer.setupSpecialModel(INSTANCE, context);
      output.appendModelIdentityElement(INSTANCE);
      output.setAnimated();
   }

   @Override
   //#if MC >= 26.2
   //$$ public void submit(ItemDisplayContext context, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
   //#else
   public void submit(ItemDisplayContext context, ItemDisplayContext mode, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
   //#endif
      if (this.model == null) {
         EntityModelSet models = Minecraft.getInstance().getEntityModels();
         this.model = new EndCrystalModel(models.bakeLayer(ModelLayers.END_CRYSTAL));
         this.glow = new CrystalGlow.CoreModel[CrystalGlow.LAYERS];
         for (int i = 0; i < this.glow.length; i++) {
            this.glow[i] = new CrystalGlow.CoreModel(models.bakeLayer(ModelLayers.END_CRYSTAL), i);
         }
      }

      EndCrystalRenderState state = new EndCrystalRenderState();
      state.ageInTicks = (float)(Util.getMillis() % 3600000L) / 50.0F;
      state.showsBottom = false;
      pose.pushPose();
      pose.translate(0.5F, 0.5F, 0.5F);
      float size;
      if (context != null && context.firstPerson()) {
         pose.translate(0.0F, 0.2F, 0.0F);
         size = 0.5F;
      } else if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
         pose.translate(0.0F, 0.19F, 0.06F);
         size = 0.55F;
      } else if (context == ItemDisplayContext.GROUND) {
         pose.translate(0.0F, 0.125F, 0.0F);
         size = 0.55F;
      } else {
         size = 0.9F;
      }

      pose.scale(size, size, size);
      // the model's own bob (the crystal floats and turns like the real one), centred on the item
      pose.translate(0.0F, -((2.0F + EndCrystalRenderer.getY(state.ageInTicks)) / 2.0F + 0.5F), 0.0F);
      float opacity = com.astra.studio.view.ItemOpacity.current;
      RenderType type = opacity < 1.0F ? RenderTypes.entityTranslucent(CrystalGlow.TEXTURE) : RenderTypes.entityCutoutNoCull(CrystalGlow.TEXTURE);
      int tint = Math.round(opacity * 255.0F) << 24 | 0xFFFFFF;
      collector.submitModel(this.model, state, pose, type, light, overlay, tint, null, outline, null);
      float intensity = CrystalGlow.intensity() * opacity;
      if (intensity > 0.01F) {
         RenderType swirl = RenderTypes.energySwirl(CrystalGlow.TEXTURE, 0.0F, 0.0F);
         for (int i = 0; i < this.glow.length; i++) {
            collector.submitModel(this.glow[i], state, pose, swirl, 0xF000F0, OverlayTexture.NO_OVERLAY, CrystalGlow.tint(i, intensity), null, 0, null);
         }
      }

      pose.popPose();
   }

   @Override
   public void getExtents(Consumer<Vector3fc> output) {
      for (Vector3f v : EXTENTS) {
         output.accept(v);
      }
   }

   @Override
   public ItemDisplayContext extractArgument(ItemStack stack) {
      return null;
   }
}
