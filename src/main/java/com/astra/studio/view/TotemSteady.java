package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class TotemSteady {
   private static float swayX;
   private static float swayY;
   private static boolean zeroed;

   private TotemSteady() {
   }

   public static float swayX(float angle) {
      swayX = angle;
      zeroed = AccessControl.isAllowed() && ModConfig.get().totemSteady;
      return zeroed ? 0.0F : angle;
   }

   public static float swayY(float angle) {
      swayY = angle;
      return zeroed ? 0.0F : angle;
   }

   public static void arm(PoseStack pose, ItemStack item) {
      if (zeroed && !item.is(Items.TOTEM_OF_UNDYING)) {
         pose.mulPose(Axis.XP.rotationDegrees(swayX));
         pose.mulPose(Axis.YP.rotationDegrees(swayY));
      }
   }

   public static float lastSwayY() {
      return swayY;
   }

   public static void done() {
      zeroed = false;
   }
}
