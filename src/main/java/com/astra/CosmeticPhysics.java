package com.astra;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;

/**
 * One small shared physics helper for everything a player wears that should not be bolted on stiffly:
 * back items, scarves, wings, hats, mini figures, floating pets. Per player there is one "bob" — a
 * point on a damped spring that chases the player's body (so it lags when you start, stop, turn, jump
 * or fall, and settles smoothly without bouncing) and is pushed by a gentle wind. Every cosmetic
 * reads the same {@link Motion} and scales it with its own gain, so they all move consistently.
 *
 * Cheap on purpose: one step per player per frame, a fixed handful of doubles per player, no
 * allocations while drawing, nothing at all for players further than {@link #RANGE} blocks away.
 * Time comes from the game clock (not the wall clock), so a paused game freezes it and a test is repeatable.
 */
public final class CosmeticPhysics {
   /** Beyond this (blocks from the camera) a player's cosmetics don't simulate: they just hang still. */
   public static final double RANGE = 48.0;
   /** Horizontal spring: critically damped, so it follows smoothly and settles without bouncing. */
   private static final double KH = 160.0;
   private static final double CH = 2.0 * Math.sqrt(KH);
   /** Vertical spring: stiffer and critically damped too (no bounce on jumping or landing). */
   private static final double KV = 220.0;
   private static final double CV = 2.0 * Math.sqrt(KV);
   /** How far the bob may stray from the body (blocks). */
   private static final double MAX_OFF = 0.25;
   /** Pendulum length for the swing angle: longer = calmer swing. */
   private static final double PENDULUM = 1.1;
   /** Strength of the wind pushing cosmetics: 0 = none (movement only). */
   private static final double WIND = 0.0;
   private static final float SWAY = 0.0F;
   private static final Map<UUID, Motion> MOTIONS = new HashMap<>();
   private static final Motion IDLE = new Motion();
   private static final Quaternionf Q = new Quaternionf();
   private static long lastClean;

   private CosmeticPhysics() {
   }

   /** What a cosmetic reads. Angles in radians, offsets in blocks, all in the player's body frame (+x = their left, -z = forward). */
   public static final class Motion {
      /** Swing about x: positive = the hanging end swings backwards (lagging behind when you run forward). */
      public float pitch;
      /** Swing about z: positive = the hanging end swings to the player's right. */
      public float roll;
      /** The hanging end drifts sideways round the vertical axis (turning). */
      public float yaw;
      /** Where a loose thing lags: x = to the left, y = down, z = back (blocks). */
      public float dragX;
      public float dragY;
      public float dragZ;
      /** Wind in the body frame, 0 = calm, about 1 = a good breeze: fwd = from the front. */
      public float windFwd;
      public float windSide;
      /** Strength of the gusts, 0..1 (for fluttering parts). */
      public float flutter;
      /** Game time in seconds (for idle waves). */
      public float time;
      // --- simulation state (world frame, doubles) ---
      double px;
      double py;
      double pz;
      double vx;
      double vy;
      double vz;
      float lastTime = Float.NaN;
      float lastBodyYaw = Float.NaN;
      float yawV;
      float yawOff;
      float phase;
      long used;

      void reset() {
         this.pitch = this.roll = this.yaw = 0.0F;
         this.dragX = this.dragY = this.dragZ = 0.0F;
         this.windFwd = this.windSide = this.flutter = 0.0F;
         this.vx = this.vy = this.vz = 0.0;
         this.yawOff = this.yawV = 0.0F;
         this.lastTime = Float.NaN;
      }
   }

   /** The motion of that player this frame (steps the physics the first time it's asked in a frame). */
   public static Motion of(UUID owner) {
      Minecraft mc = Minecraft.getInstance();
      if (!Effects.cosmeticPhysics) {
         return IDLE;
      }

      Player p = mc.level == null || owner == null ? null : mc.level.getPlayerByUUID(owner);
      Motion m = MOTIONS.get(owner);
      if (m == null) {
         m = new Motion();
         m.phase = (owner == null ? 0 : (owner.hashCode() & 1023)) * 0.0137F;
         if (owner != null) {
            MOTIONS.put(owner, m);
         }
      }

      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      float now = mc.level == null ? (float)(System.nanoTime() % 1_000_000_000_000L / 1.0E9) : (mc.level.getGameTime() + pt) * 0.05F;
      m.time = now + m.phase;
      m.used = System.nanoTime();
      clean(m.used);
      if (p == null || mc.gameRenderer.getMainCamera() == null || p.distanceToSqr(mc.gameRenderer.getMainCamera().position()) > RANGE * RANGE) {
         // Menu preview, or far away: idle sway only.
         m.reset();
         idle(m, 0.0F);
         return m;
      }

      if (now == m.lastTime) {
         return m; // same frame (several layers ask)
      }

      step(m, p, pt, now);
      return m;
   }

   private static void clean(long nowNs) {
      if (nowNs - lastClean < 5_000_000_000L) {
         return;
      }

      lastClean = nowNs;
      MOTIONS.values().removeIf(x -> nowNs - x.used > 10_000_000_000L);
   }

   private static void step(Motion m, Player p, float pt, float now) {
      double ax = p.xo + (p.getX() - p.xo) * pt;
      double ay = p.yo + (p.getY() - p.yo) * pt + 1.0;
      double az = p.zo + (p.getZ() - p.zo) * pt;
      float bodyYaw = p.yBodyRotO + (p.yBodyRot - p.yBodyRotO) * pt;
      double yr = Math.toRadians(bodyYaw);
      double sn = Math.sin(yr);
      double cs = Math.cos(yr);
      // The hang point sits a bit behind the body, so turning swings it round.
      ax += sn * 0.3;
      az -= cs * 0.3;
      float dt = now - m.lastTime;
      if (dt < 0.0F && !Float.isNaN(m.lastTime)) {
         return; // the clock stepped back (a partial tick wobbling): wait for it to catch up
      }

      if (Float.isNaN(m.lastTime) || dt > 0.5F || (m.px - ax) * (m.px - ax) + (m.pz - az) * (m.pz - az) > 16.0) {
         // First frame, a pause, a teleport: start calm at the body.
         m.px = ax;
         m.py = ay;
         m.pz = az;
         m.vx = m.vy = m.vz = 0.0;
         m.lastBodyYaw = bodyYaw;
         m.yawOff = m.yawV = 0.0F;
         m.lastTime = now;
         idle(m, 0.0F);
         return;
      }

      if (dt < 1.0E-4F) {
         return;
      }

      m.lastTime = now;
      boolean water = p.isInWater();
      double sprint = p.isSprinting() ? 1.25 : 1.0;
      // Wind: slow turning direction, gusts that travel with the position; none under water.
      double t = now;
      double dirA = 0.05 * t + 1.3 * Math.sin(0.021 * t + 1.7) + 0.4 * Math.sin(0.11 * t);
      double gust = 0.5 + 0.5 * Math.sin(0.8 * t + 0.09 * ax + 0.07 * az) * Math.sin(0.37 * t - 0.05 * ax + 0.4);
      // Wind is switched off (WIND = 0): cosmetics only react to your own movement, not to a breeze.
      double speed = water ? 0.0 : (0.8 + 1.5 * gust) * sprint * WIND;
      double wx = Math.cos(dirA) * speed;
      double wz = Math.sin(dirA) * speed;
      double wy = water ? 0.0 : 0.25 * Math.sin(1.7 * t + 0.3 * ax) * WIND;
      float flutter = (float)(speed / 2.3 + Math.min(1.0, p.getDeltaMovement().length() * 2.5) * 0.6) * 0.6F;
      m.flutter = Math.min(1.0F, flutter);
      double cWater = water ? 3.0 : 1.0;
      double h = Math.min(dt, 0.1F);
      int n = Math.max(1, (int)Math.ceil(h / (1.0 / 90.0)));
      double sdt = h / n;
      for (int i = 0; i < n; i++) {
         double ex = ax - m.px;
         double ey = ay - m.py;
         double ez = az - m.pz;
         m.vx += (KH * ex - CH * cWater * (m.vx - wx)) * sdt;
         m.vy += (KV * ey - CV * cWater * (m.vy - wy)) * sdt;
         m.vz += (KH * ez - CH * cWater * (m.vz - wz)) * sdt;
         m.px += m.vx * sdt;
         m.py += m.vy * sdt;
         m.pz += m.vz * sdt;
      }

      double ox = m.px - ax;
      double oy = m.py - ay;
      double oz = m.pz - az;
      double len = Math.sqrt(ox * ox + oz * oz);
      if (len > MAX_OFF) {
         double s = MAX_OFF / len;
         ox *= s;
         oz *= s;
         m.px = ax + ox;
         m.pz = az + oz;
      }

      oy = Math.max(-MAX_OFF, Math.min(MAX_OFF, oy));
      m.py = ay + oy;
      // World offset -> body frame (yaw): forward = (-sin, cos), left = (cos, sin).
      double fwd = -sn * ox + cs * oz;
      double left = cs * ox + sn * oz;
      double up = oy;
      // Lying (swimming, gliding): the body is tipped forward, so "down the back" points elsewhere.
      double phi = 0.0;
      if (p.isFallFlying()) {
         phi = Math.min(1.0, p.getFallFlyingTicks() * p.getFallFlyingTicks() / 100.0) * Math.toRadians(90.0 + p.getXRot());
      } else if (p.isSwimming()) {
         phi = Math.toRadians(90.0 + p.getXRot());
      }

      double cp = Math.cos(phi);
      double sp = Math.sin(phi);
      double lf = fwd * cp - up * sp;
      double lu = up * cp + fwd * sp;
      m.dragX = (float)left;
      m.dragY = (float)-lu;
      m.dragZ = (float)-lf;
      // A pendulum about 0.6 blocks long: angle = offset / length.
      m.pitch = (float)Math.max(-0.5, Math.min(0.5, -lf / PENDULUM));
      m.roll = (float)Math.max(-0.5, Math.min(0.5, -left / PENDULUM));
      // Turning: the body yaw runs ahead, the hanging end follows with a lag and a small overshoot.
      float dy = bodyYaw - m.lastBodyYaw;
      m.lastBodyYaw = bodyYaw;
      dy = ((dy + 180.0F) % 360.0F + 360.0F) % 360.0F - 180.0F;
      float turnRate = dy / dt;
      m.yawV += ((float)Math.toRadians(-turnRate) * 0.2F - 40.0F * m.yawOff - 13.0F * m.yawV) * dt;
      m.yawOff = Math.max(-0.35F, Math.min(0.35F, m.yawOff + m.yawV * dt));
      m.yaw = m.yawOff;
      // Wind in the body frame.
      m.windFwd = (float)((-sn * wx + cs * wz) * -1.0 / 2.3);
      m.windSide = (float)((cs * wx + sn * wz) / 2.3);
      idle(m, 1.0F);
   }

   /** A slow, small sway so nothing is ever frozen; the swing in m is left as it is. */
   private static void idle(Motion m, float add) {
      float t = m.time;
      float k = add > 0.0F ? 1.0F : 0.0F;
      // The idle sway looked like wind blowing, so it is off (SWAY = 0): standing still = hanging still.
      float ip = SWAY * (0.035F * (float)Math.sin(t * 1.3 + 1.0) + 0.02F * (float)Math.sin(t * 0.7));
      float ir = SWAY * (0.04F * (float)Math.sin(t * 0.9) + 0.015F * (float)Math.sin(t * 2.1 + 2.0));
      if (k == 0.0F) {
         m.pitch = ip;
         m.roll = ir;
         m.yaw = SWAY * 0.03F * (float)Math.sin(t * 0.8);
         m.flutter = 0.0F;
         return;
      }

      m.pitch += ip;
      m.roll += ir;
   }

   /**
    * Swings what you draw next about the origin of the current pose (hang point: the neck for back
    * items, the hips for belts...). Gain 1 = a full swing, ~0.3 for stiff things.
    */
   public static void swing(PoseStack ms, Motion m, float gain) {
      Q.identity().rotateX(m.pitch * gain).rotateZ(m.roll * gain).rotateY(m.yaw * gain * 0.6F);
      ms.mulPose(Q);
   }

   /** Like {@link #swing} about a hang point {@code y} blocks below the current origin (body space: y points down). */
   public static void swingAbout(PoseStack ms, Motion m, float gain, float y) {
      ms.translate(0.0F, y, 0.0F);
      swing(ms, m, gain);
      ms.translate(0.0F, -y, 0.0F);
   }

   /** Moves what you draw next by the lag of a loose, floating thing (gain 1 = the full lag). */
   public static void drift(PoseStack ms, Motion m, float gain) {
      ms.translate(m.dragX * gain, m.dragY * gain, m.dragZ * gain);
   }
}
