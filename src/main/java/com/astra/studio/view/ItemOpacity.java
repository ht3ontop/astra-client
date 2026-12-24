package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;

public final class ItemOpacity {
   public static float current = 1.0F;

   public static void begin(ItemStack stack, ItemDisplayContext mode) {
      current = 1.0F;
      if (mode.firstPerson() && !stack.isEmpty() && AccessControl.isAllowed()) {
         ModConfig c = ModConfig.get();
         if (!c.itemOpacity.isEmpty()) {
            current = Math.max(0.05F, Math.min(1.0F, c.itemOpacity.getOrDefault(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), 1.0F)));
         }
      }
   }

   public static void end() {
      current = 1.0F;
   }

   private ItemOpacity() {
   }
}
