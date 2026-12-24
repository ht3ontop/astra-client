package com.astra.studio.mixin;

import com.astra.studio.ground.GroundItems;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({ItemEntityRenderState.class})
public class ItemEntityRenderStateMixin implements GroundItems.Holder {
   @Unique
   private float astra$groundScale = 1.0F;

   @Override
   public float astra$groundScale() {
      return this.astra$groundScale;
   }

   @Override
   public void astra$setGroundScale(float scale) {
      this.astra$groundScale = scale;
   }
}
