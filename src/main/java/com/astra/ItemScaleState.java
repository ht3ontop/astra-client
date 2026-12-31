package com.astra;

/** The dropped item's size, kept in its render state (ItemScaleStateMixin); 1 = normal. */
public interface ItemScaleState {
   float astra$itemScale();

   void astra$setItemScale(float scale);
}
