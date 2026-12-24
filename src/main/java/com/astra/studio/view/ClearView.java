package com.astra.studio.view;

import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.material.FogType;

public final class ClearView {
   private static FogType fluid() {
      Minecraft mc = Minecraft.getInstance();
      return mc.gameRenderer == null ? FogType.NONE : mc.gameRenderer.getMainCamera().getFluidInCamera();
   }

   public static boolean removeFog() {
      if (!AccessControl.isAllowed()) {
         return false;
      } else {
         ModConfig c = ModConfig.get();

         return switch (fluid()) {
            case WATER -> c.clearWater;
            case LAVA -> c.clearLava;
            case NONE, ATMOSPHERIC -> c.noFog;
            default -> false;
         };
      }
   }

   public static boolean clearWater() {
      return ModConfig.get().clearWater && AccessControl.isAllowed();
   }

   public static boolean skyUnderwater() {
      return fluid() == FogType.WATER && clearWater();
   }

   public static boolean effectBlocksSky() {
      return Minecraft.getInstance().getCameraEntity() instanceof LivingEntity le
         && (le.hasEffect(MobEffects.BLINDNESS) || le.hasEffect(MobEffects.DARKNESS));
   }

   private ClearView() {
   }
}
