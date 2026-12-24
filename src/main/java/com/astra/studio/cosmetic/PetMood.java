package com.astra.studio.cosmetic;

import java.util.Random;
import com.astra.studio.config.ModConfig;
import com.astra.studio.emote.Seat;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public final class PetMood {
   static final float SLEEP_TICKS = 40.0F;
   static final float WAKE_TICKS = 12.0F;
   static final float HOP_TICKS = 20.0F;
   private static final Random RANDOM = new Random();
   private static LocalPlayer last;
   private static int lastTick;
   private static double lx;
   private static double ly;
   private static double lz;
   private static float lyRot;
   private static float lxRot;
   private static boolean lShift;
   private static boolean has;
   private static int still;
   private static boolean asleep;
   private static float sleepAt = -1000000.0F;
   private static float wakeAt = -1000000.0F;
   private static float wakeFrom;
   private static float hopAt = -1000000.0F;
   private static PetMood.Spot spot = PetMood.Spot.SHOULDER;
   static boolean chestArmor;
   public static PetMood.Spot testSleep;

   public static boolean active() {
      ModConfig c = ModConfig.get();
      return c.petReact && c.cosmeticsOn && !c.cosmeticPet.isEmpty();
   }

   public static void tick(Minecraft mc) {
      LocalPlayer p = mc.player;
      if (p != null && active()) {
         if (!mc.isPaused()) {
            if (p != last || p.tickCount < lastTick) {
               last = p;
               has = false;
               asleep = false;
               hopAt = -1000000.0F;
               wakeAt = -1000000.0F;
               sleepAt = -1000000.0F;
            }

            lastTick = p.tickCount;
            float now = p.tickCount;
            if (testSleep != null) {
               if (!asleep || spot != testSleep) {
                  asleep = true;
                  spot = testSleep;
                  sleepAt = now - 40.0F - 20.0F;
               }
            } else {
               boolean moved = false;
               if (has) {
                  double dx = p.getX() - lx;
                  double dy = p.getY() - ly;
                  double dz = p.getZ() - lz;
                  moved = dx * dx + dy * dy + dz * dz > 1.0E-4
                     || Math.abs(p.getYRot() - lyRot) > 0.3F
                     || Math.abs(p.getXRot() - lxRot) > 0.3F
                     || p.isShiftKeyDown() != lShift;
               }

               moved |= Seat.riding();
               has = true;
               lx = p.getX();
               ly = p.getY();
               lz = p.getZ();
               lyRot = p.getYRot();
               lxRot = p.getXRot();
               lShift = p.isShiftKeyDown();
               moved |= p.isUsingItem()
                  || p.hurtTime > 0
                  || mc.options.keyAttack.isDown()
                  || mc.options.keyUse.isDown()
                  || mc.options.keyJump.isDown()
                  || p.isDeadOrDying();
               still = moved ? 0 : still + 1;
               if (asleep && moved) {
                  wakeFrom = sleep(now);
                  wakeAt = now;
                  asleep = false;
               } else if (!asleep && still >= ModConfig.get().petSleepSeconds * 20) {
                  asleep = true;
                  sleepAt = now;
                  spot = choose(p);
               }
            }
         }
      } else {
         if (p == null) {
            last = null;
         }

         asleep = false;
         still = 0;
         has = false;
      }
   }

   private static PetMood.Spot choose(LocalPlayer p) {
      boolean ground = p.onGround() && !p.isInWater() && !p.isPassenger() && !p.isShiftKeyDown() && !p.getAbilities().flying && freeInFront(p);
      return ground && RANDOM.nextBoolean() ? PetMood.Spot.GROUND : PetMood.Spot.SHOULDER;
   }

   private static boolean freeInFront(LocalPlayer p) {
      Level level = p.level();
      double rad = Math.toRadians(p.yBodyRot);
      double fx = -Math.sin(rad);
      double fz = Math.cos(rad);
      double x = p.getX() + fx * 0.56 - fz * 0.22;
      double z = p.getZ() + fz * 0.56 + fx * 0.22;
      BlockPos at = BlockPos.containing(x, p.getY() + 0.1, z);
      BlockPos below = at.below();
      return level.getBlockState(at).getCollisionShape(level, at).isEmpty() && !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
   }

   public static void onKill() {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p != null && active()) {
         hopAt = p.tickCount;
         still = 0;
         if (asleep && testSleep == null) {
            wakeFrom = sleep(p.tickCount);
            wakeAt = p.tickCount;
            asleep = false;
         }
      }
   }

   static void onPet() {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p != null) {
         hopAt = p.tickCount;
         still = 0;
         if (asleep && testSleep == null) {
            wakeFrom = sleep(p.tickCount);
            wakeAt = p.tickCount;
            asleep = false;
         }
      }
   }

   public static void hopForTest() {
      LocalPlayer p = Minecraft.getInstance().player;
      if (p != null) {
         hopAt = p.tickCount;
      }
   }

   public static void resetForTest() {
      testSleep = null;
      asleep = false;
      still = 0;
      hopAt = -1000000.0F;
      wakeAt = -1000000.0F;
      sleepAt = -1000000.0F;
   }

   static float sleep(float age) {
      return asleep ? clamp((age - sleepAt) / 40.0F) : wakeFrom * (1.0F - clamp((age - wakeAt) / 12.0F));
   }

   static float waking(float age) {
      if (!asleep && !(wakeFrom <= 0.0F)) {
         float t = (age - wakeAt) / 12.0F;
         return t >= 0.0F && t <= 1.0F ? t : -1.0F;
      } else {
         return -1.0F;
      }
   }

   static float hop(float age) {
      float t = (age - hopAt) / 20.0F;
      return t >= 0.0F && t <= 1.0F ? t : -1.0F;
   }

   static PetMood.Spot spot() {
      return spot;
   }

   private static float clamp(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private PetMood() {
   }

   public static enum Spot {
      GROUND,
      SHOULDER;
   }
}
