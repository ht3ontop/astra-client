package com.astra;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.player.Player;

/**
 * How a player's wings are posed this frame. They always look the same — half spread, beating slowly
 * at one fixed speed — no matter whether the player stands, walks or flies. A beat still follows a
 * figure eight (the downstroke reaches forward, the upstroke folds elbow and hand in) and the hand
 * lags a little behind the arm.
 */
public final class WingMotion {
   /**
    * Angles in degrees. sweep: 0 = straight out, 90 = along the back. lift: up is positive; bank is
    * added to the right wing and taken from the left. elbow/wrist: folding back at those joints.
    * tipLift: the hand bends up. twist: leading edge up (positive) towards the tip. flutter: 0..1
    * trailing-edge shiver from the air. camber: how much the wing is cupped.
    */
   public record Pose(float sweep, float lift, float bank, float elbow, float wrist, float tipLift, float twist, float flutter, float camber) {
   }

   // The pose per render state: AstraRenderState.wingPose(state) (filled in HatMixin).

   private WingMotion() {
   }

   public static Pose update(Player player, float speed) {
      return update(player, speed, false);
   }

   /**
    * Always the same: wings half spread, beating slowly at one fixed speed — whether you stand,
    * walk, sprint or fly (wish of the user, 2026-10-19). Only the time moves them, so every client
    * sees the same thing.
    */
   public static Pose update(Player player, float speed, boolean insect) {
      double secs = System.nanoTime() / 1.0E9 + (player.getUUID().hashCode() & 1023) * 0.013;
      double p = secs * 0.55 % 1.0;
      if (insect) {
         float open = (float)(0.5 - 0.5 * Math.cos(p * Math.PI * 2.0));
         return new Pose(12.0F + open * 50.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.15F, 0.3F);
      }

      float stroke = stroke(p);
      float handStroke = stroke((p - 0.07 + 1.0) % 1.0);
      float down = p < 0.45 ? (float)Math.sin(Math.PI * p / 0.45) : 0.0F;
      float up = p >= 0.45 ? (float)Math.sin(Math.PI * (p - 0.45) / 0.55) : 0.0F;
      float amp = 16.0F;
      return new Pose(
         24.0F - down * amp * 0.3F + up * amp * 0.4F,
         6.0F + stroke * amp,
         0.0F,
         10.0F + up * amp * 0.7F,
         14.0F + up * amp * 0.9F,
         2.0F + (handStroke - stroke) * amp * 0.9F + down * 4.0F,
         -down * 10.0F + up * 12.0F,
         0.25F,
         0.9F
      );
   }

   /** Wing height over one beat: 1 at the top, -1 at the bottom; 45% of the beat goes down, 55% up. */
   private static float stroke(double p) {
      return p < 0.45 ? (float)Math.cos(Math.PI * p / 0.45) : (float)-Math.cos(Math.PI * (p - 0.45) / 0.55);
   }
}
