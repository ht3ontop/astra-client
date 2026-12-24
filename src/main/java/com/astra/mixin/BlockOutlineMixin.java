package com.astra.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Block Overlay (like Simple Block Overlay): when the block outline shows at all. */
@Mixin(GameRenderer.class)
public abstract class BlockOutlineMixin {
   @ModifyReturnValue(method = "shouldRenderBlockOutline", at = @At("RETURN"))
   private boolean astra$blockOverlayWhen(boolean original) {
      return com.astra.BlockOverlay.shouldRender(original);
   }
}
