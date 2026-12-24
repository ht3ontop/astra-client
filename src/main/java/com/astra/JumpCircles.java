package com.astra;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Jump Circles: a ring spreads out on the ground where you (or, if wanted, anyone) jump off. */
public final class JumpCircles {
   private static final Map<UUID, Boolean> ON_GROUND = new HashMap<>();

   private JumpCircles() {
   }

   /** Every client tick. */
   public static void tick(Minecraft mc) {
      if (!Effects.jumpCircles || mc.level == null || mc.player == null) {
         ON_GROUND.clear();
         return;
      }

      if (Effects.jumpCirclesAll) {
         for (Player p : mc.level.players()) {
            if (p.distanceToSqr(mc.player) < 64 * 64) {
               check(p);
            }
         }

         if (mc.level.getGameTime() % 100 == 0) {
            ON_GROUND.keySet().removeIf(u -> mc.level.getPlayerByUUID(u) == null);
         }
      } else {
         check(mc.player);
      }
   }

   private static void check(Player p) {
      boolean ground = p.onGround();
      Boolean was = ON_GROUND.put(p.getUUID(), ground);
      // Left the ground going up: a jump (not walking off an edge, not knockback down).
      if (Boolean.TRUE.equals(was) && !ground && p.getDeltaMovement().y > 0.2 && !p.isSpectator() && !p.isInvisible()) {
         Vec3 at = new Vec3(p.getX(), p.getY() - p.getDeltaMovement().y, p.getZ());
         if (Effects.vanillaFx && p.level() instanceof net.minecraft.client.multiplayer.ClientLevel w) {
            // A ring of Minecraft dust in your colour, spreading out.
            var dust = com.astra.compat.Game.dust(Effects.jumpCircleColor, 0.9F);
            for (int i = 0; i < 20; i++) {
               double a = i / 20.0 * Math.PI * 2;
               w.addParticle(dust, at.x + Math.cos(a) * 0.3, at.y + 0.05, at.z + Math.sin(a) * 0.3, Math.cos(a) * 0.15, 0.0, Math.sin(a) * 0.15);
            }
         } else {
            WorldFx.add("jump", at, 0.7F, Effects.jumpCircleColor, 0.0F);
         }
      }
   }
}
