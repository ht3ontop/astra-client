package com.astra;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import org.joml.Quaternionf;

/**
 * Item Physics: dropped items lie flat on the ground (blocks stand still), tumble through the air and settle
 * smoothly when they land. The numbers are worked out when the render state is filled, the mixin applies them.
 */
public final class ItemPhysics {
   /** What the renderer needs per item, stored on its render state. */
   public interface Holder {
      float astra$ground();

      void astra$ground(float g);

      boolean astra$flat();

      void astra$flat(boolean flat);
   }

   private static final Map<Integer, float[]> GROUND = new HashMap<>();
   private static final Quaternionf A = new Quaternionf();
   private static final Quaternionf B = new Quaternionf();
   private static final float FLAT_Y = 0.045F;

   private ItemPhysics() {
   }

   public static boolean on() {
      return Effects.itemPhysics;
   }

   /** While the item's render state is filled (once per frame per item). */
   public static void extract(ItemEntity e, ItemEntityRenderState st, float partial) {
      if (!Effects.itemPhysics || !(st instanceof Holder h)) {
         return;
      }

      boolean flat = false;
      try {
         flat = Effects.itemPhysicsFlat && !st.item.isEmpty() && st.item.getModelBoundingBox().getZsize() < 0.2;
      } catch (RuntimeException ignored) {
         // a model without a box: treat it as a solid item
      }

      h.astra$flat(flat);
      float[] g = GROUND.get(e.getId());
      if (g == null) {
         if (GROUND.size() > 1024) {
            GROUND.clear();
         }

         g = new float[]{e.onGround() ? 1.0F : 0.0F, st.ageInTicks};
         GROUND.put(e.getId(), g);
      }

      float dt = Mth.clamp(st.ageInTicks - g[1], 0.0F, 3.0F);
      g[1] = st.ageInTicks;
      boolean settled = e.onGround() && !e.isInWater();
      float target = settled ? 1.0F : 0.0F;
      float step = dt * 0.35F;
      g[0] = g[0] < target ? Math.min(target, g[0] + step) : Math.max(target, g[0] - step);
      h.astra$ground(g[0]);
   }

   /** The item's turn (replaces the vanilla spin around the up axis). */
   public static Quaternionf rotation(ItemEntityRenderState st, float vanillaSpin) {
      Holder h = (Holder)st;
      float g = h.astra$ground();
      float yaw = st.bobOffset * 3.0F;
      if (Effects.itemPhysicsTumble) {
         float t = st.ageInTicks;
         A.rotationYXZ(yaw + t * 0.11F, t * 0.42F, t * 0.17F);
      } else {
         A.rotationYXZ(vanillaSpin, 0.0F, 0.0F);
      }

      B.rotationYXZ(yaw, h.astra$flat() ? -Mth.HALF_PI : 0.0F, 0.0F);
      return g >= 0.999F ? B : A.slerp(B, g);
   }

   /** The item's height above the ground (replaces the bobbing). */
   public static float height(ItemEntityRenderState st, float vanillaY) {
      Holder h = (Holder)st;
      float g = h.astra$ground();
      float bob = Mth.sin(st.ageInTicks / 10.0F + st.bobOffset) * 0.1F + 0.1F;
      float rest = h.astra$flat() ? FLAT_Y : vanillaY - bob;
      return vanillaY + (rest - vanillaY) * g;
   }
}
