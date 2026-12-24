package com.astra.mixin;

import com.astra.shield.ShieldStatus;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shield Status: shield icons in the GUI are redrawn every frame (marked animated), so their colour follows
 * your shield state instead of staying cached in the item atlas.
 * Port of GuiRendererMixin from ShieldStatus by Walksy (MIT). Does nothing while inactive.
 */
@Mixin(GuiRenderer.class)
public class ShieldStatusGuiRendererMixin {
   @Inject(method = "method_71055", at = @At("HEAD"))
   private void astra$animateShieldIcons(MutableBoolean hasOversizedItems, int guiScale, int atlasSize, MutableBoolean atlasChanged,
                                         PoseStack poseStack, GuiItemRenderState itemState, CallbackInfo ci) {
      if (!ShieldStatus.active()) {
         return;
      }
      TrackingItemStackRenderState state = itemState.itemStackRenderState();
      Object identity = state.getModelIdentity();
      if (identity != null && String.valueOf(identity).toLowerCase(Locale.ROOT).contains("shield")) {
         state.setAnimated();
      }
   }
}
