package com.astra.studio.cosmetic;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.player.LocalPlayer;

public final class CosmeticMotion {
   private static boolean has;
   private static boolean wasGround = true;
   private static float lastBodyYaw;
   private static float fwd;
   private static float side;
   private static float vy;
   private static float turn;
   private static float lift = 0.12F;
   private static float liftV;
   private static float liftO = 0.12F;
   private static float bend;
   private static float bendV;
   private static float bendO;
   private static float sway;
   private static float swayV;
   private static float swayO;
   private static float flutter;
   private static float flutterO;
   private static float capePhase;
   private static float capePhaseO;
   private static float boost;
   private static float boostO;
   private static float glide;
   private static float glideO;
   private static float wingAge;
   private static float wingAgeO;
   public static Float testForward;
   public static Float testVertical;
   public static Float testSide;
   public static Boolean testGround;

   public static void tick(Minecraft mc) {
      LocalPlayer p = mc.player;
      if (p != null && !mc.isPaused()) {
         float bodyYaw = p.yBodyRot;
         if (!has) {
            has = true;
            lastBodyYaw = bodyYaw;
         }

         double dx = p.getX() - p.xo;
         double dy = p.getY() - p.yo;
         double dz = p.getZ() - p.zo;
         double rad = Math.toRadians(bodyYaw);
         double fx = -Math.sin(rad);
         double fz = Math.cos(rad);
         float forward = (float)(dx * fx + dz * fz);
         float sideways = (float)(dx * fz - dz * fx);
         float vertical = (float)dy;
         boolean ground = p.onGround();
         if (p.isPassenger() || p.getAbilities().flying) {
            vertical *= 0.3F;
         }

         if (testForward != null) {
            forward = testForward;
         }

         if (testVertical != null) {
            vertical = testVertical;
         }

         if (testSide != null) {
            sideways = testSide;
         }

         if (testGround != null) {
            ground = testGround;
         }

         float yawRate = Mth.wrapDegrees(bodyYaw - lastBodyYaw);
         lastBodyYaw = bodyYaw;
         fwd = fwd + (forward - fwd) * 0.5F;
         side = side + (sideways - side) * 0.5F;
         vy = vy + (vertical - vy) * 0.6F;
         turn = turn + (yawRate - turn) * 0.4F;
         float speed = Math.min(0.45F, (float)Math.sqrt(fwd * fwd + side * side));
         keep();
         float up = vy < 0.0F ? Math.min(0.75F, -vy * 1.2F) : -Math.min(0.25F, vy * 1.1F);
         float target = 0.12F + Math.min(0.8F, Math.max(0.0F, fwd) * 2.9F) + (ground ? 0.0F : up);
         target = Math.max(0.02F, Math.min(1.25F, target));
         liftV = liftV + (target - lift) * 0.32F;
         liftV *= 0.6F;
         lift = lift + liftV;
         float bendTarget = -liftV * 2.0F + Math.min(0.45F, speed * 1.0F) + (ground ? 0.0F : Math.max(0.0F, up) * 0.35F);
         bendV = bendV + (bendTarget - bend) * 0.3F;
         bendV *= 0.62F;
         bend = bend + bendV;
         float swayTarget = Math.max(-0.45F, Math.min(0.45F, -side * 3.2F + turn * 0.012F));
         swayV = swayV + (swayTarget - sway) * 0.25F;
         swayV *= 0.65F;
         sway = sway + swayV;
         float flutterTarget = 0.03F + speed * 0.3F + (ground ? 0.0F : Math.min(0.15F, Math.abs(vy) * 0.25F));
         flutter = flutter + (flutterTarget - flutter) * 0.2F;
         capePhase = capePhase + (1.0F + speed * 6.0F + (ground ? 0.0F : Math.abs(vy) * 4.0F));
         if (wasGround && !ground && vertical > 0.05F) {
            boost = 1.0F;
         } else {
            boost *= 0.88F;
         }

         float glideTarget = !ground && vy < -0.12F ? Math.min(1.0F, (-vy - 0.12F) * 2.2F) : 0.0F;
         glide = glide + (glideTarget - glide) * 0.18F;
         wingAge = wingAge + (1.0F + boost * 2.6F + glide * 1.4F);
         wasGround = ground;
      } else {
         if (p == null) {
            has = false;
         }

         keep();
      }
   }

   private static void keep() {
      liftO = lift;
      bendO = bend;
      swayO = sway;
      flutterO = flutter;
      capePhaseO = capePhase;
      boostO = boost;
      glideO = glide;
      wingAgeO = wingAge;
   }

   private static float partial(float age) {
      return age - (float)Math.floor(age);
   }

   private static float mix(float o, float n, float t) {
      return o + (n - o) * t;
   }

   public static CosmeticMotion.Cape cape(float age) {
      float t = partial(age);
      return new CosmeticMotion.Cape(mix(liftO, lift, t), mix(bendO, bend, t), mix(swayO, sway, t), mix(flutterO, flutter, t), mix(capePhaseO, capePhase, t));
   }

   public static float flapBoost(float age) {
      return mix(boostO, boost, partial(age));
   }

   public static float glide(float age) {
      return mix(glideO, glide, partial(age));
   }

   public static float wingAge(float age) {
      return mix(wingAgeO, wingAge, partial(age));
   }

   public static float turn() {
      return turn;
   }

   public static void resetForTest() {
      liftO = 0.12F;
      lift = 0.12F;
      swayV = 0.0F;
      swayO = 0.0F;
      sway = 0.0F;
      bendV = 0.0F;
      bendO = 0.0F;
      bend = 0.0F;
      liftV = 0.0F;
      glideO = 0.0F;
      glide = 0.0F;
      boostO = 0.0F;
      boost = 0.0F;
      flutterO = 0.0F;
      flutter = 0.0F;
      turn = 0.0F;
      vy = 0.0F;
      side = 0.0F;
      fwd = 0.0F;
   }

   private CosmeticMotion() {
   }

   public record Cape(float lift, float bend, float sway, float flutter, float phase) {
   }
}
