package com.astra;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * Show all items: dropped items lying in or right next to each other are drawn spread out a little (a small
 * spiral around the first one), so you see every item instead of one on top of the other. Only the drawing moves,
 * the items stay where they are (pick-up works as normal).
 */
public final class ItemSpread {
   private static final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap CELLS = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
   private static long frame = -1L;

   private ItemSpread() {
   }

   public static void apply(ItemEntity item, ItemEntityRenderState state) {
      if (!Effects.itemSpread) {
         return;
      }

      if (frame != FrameProbe.frameNo) {
         frame = FrameProbe.frameNo;
         CELLS.clear();
      }

      // cells of half a block: items closer than that share a cell
      long cx = (long)Math.floor(state.x * 2.0);
      long cy = (long)Math.floor(state.y * 2.0);
      long cz = (long)Math.floor(state.z * 2.0);
      long key = (cx & 0x1FFFFF) << 42 | (cy & 0x1FFFFF) << 21 | cz & 0x1FFFFF;
      int n = CELLS.addTo(key, 1);
      if (n == 0) {
         return;
      }

      double r = Math.min(0.6, 0.3 * Math.sqrt(n));
      double a = n * 2.39996; // golden angle: an even spiral
      state.x += Math.cos(a) * r;
      state.z += Math.sin(a) * r;
   }
}
