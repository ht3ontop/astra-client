package com.astra.studio.mixin;

import com.astra.studio.glow.TrimGlow;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin({ItemStackRenderState.class})
public abstract class TrimItemStateMixin implements TrimGlow.TrimState {
   @Shadow
   private int activeLayerCount;
   @Shadow
   private LayerRenderState[] layers;

   @Override
   public boolean astra$hasTrim() {
      for (int i = 0; i < this.activeLayerCount; i++) {
         if (((TrimGlow.TrimLayer)(Object)this.layers[i]).astra$hasTrim()) {
            return true;
         }
      }

      return false;
   }
}
