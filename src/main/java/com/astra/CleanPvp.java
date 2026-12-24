package com.astra;

import net.minecraft.client.Minecraft;

/** Clean PvP: one switch for a calm screen in fights (all of these are also single switches). */
public final class CleanPvp {
   private CleanPvp() {
   }

   public static boolean on() {
      return Effects.noHurtCam && Effects.noVignette && !Effects.perfExplosionParticles;
   }

   public static void set(boolean v) {
      Effects.noHurtCam = v;
      Effects.noVignette = v;
      Effects.noPumpkin = v;
      Effects.perfExplosionParticles = !v;
      Effects.perfBlockBreakParticles = !v;
      setNoBobbing(v);
      Effects.save();
   }

   public static boolean noBobbing() {
      Minecraft mc = Minecraft.getInstance();
      return mc.options != null && !mc.options.bobView().get();
   }

   public static void setNoBobbing(boolean v) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.options != null) {
         mc.options.bobView().set(!v);
         mc.options.save();
      }
   }
}
