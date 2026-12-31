package com.astra.mixin;

import com.astra.ItemScaleState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Item Scale: the size of a dropped item stored in its render state (made new every frame), not in a map. */
@Mixin(ItemEntityRenderState.class)
public abstract class ItemScaleStateMixin implements ItemScaleState {
   @Unique
   private float astra$itemScale = 1.0F;

   @Override
   public float astra$itemScale() {
      return this.astra$itemScale;
   }

   @Override
   public void astra$setItemScale(float scale) {
      this.astra$itemScale = scale;
   }
}
