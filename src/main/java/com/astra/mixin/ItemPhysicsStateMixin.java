package com.astra.mixin;

import com.astra.ItemPhysics;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Item Physics: the render state carries how settled an item is and whether it is a flat item. */
@Mixin(ItemEntityRenderState.class)
public abstract class ItemPhysicsStateMixin implements ItemPhysics.Holder {
   @Unique
   private float astra$ground;
   @Unique
   private boolean astra$flat;

   @Override
   public float astra$ground() {
      return this.astra$ground;
   }

   @Override
   public void astra$ground(float g) {
      this.astra$ground = g;
   }

   @Override
   public boolean astra$flat() {
      return this.astra$flat;
   }

   @Override
   public void astra$flat(boolean flat) {
      this.astra$flat = flat;
   }
}
