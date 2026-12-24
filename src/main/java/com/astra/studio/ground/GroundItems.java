package com.astra.studio.ground;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

public final class GroundItems {
   public static float scale(ItemStack stack) {
      if (!stack.isEmpty() && AccessControl.isAllowed()) {
         ModConfig c = ModConfig.get();
         float own = c.groundItemSizes.isEmpty()
            ? 1.0F
            : c.groundItemSizes.getOrDefault(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), 1.0F);
         return Math.max(0.05F, own) * c.groundItemSize;
      } else {
         return 1.0F;
      }
   }

   public static float faceYaw(double itemX, double itemZ, double camX, double camZ) {
      return ModConfig.get().items3d && AccessControl.isAllowed() ? (float)Math.atan2(camX - itemX, camZ - itemZ) : Float.NaN;
   }

   public static float facePitch(double itemX, double itemY, double itemZ, double camX, double camY, double camZ) {
      double dx = camX - itemX;
      double dz = camZ - itemZ;
      return (float)(-Math.atan2(camY - itemY, Math.sqrt(dx * dx + dz * dz)));
   }

   private GroundItems() {
   }

   public interface Holder {
      float astra$groundScale();

      void astra$setGroundScale(float var1);
   }
}
