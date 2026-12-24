package com.astra.studio.cosmetic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.glow.AdditiveGlow;
import com.astra.studio.online.OnlineCosmetics;
import com.astra.studio.view.DeathGhost;
import com.astra.studio.view.GroundFx;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class PartnerHearts {
   public static final String LEFT = "heart_left";
   public static final String RIGHT = "heart_right";
   private static final double NEAR = 2.8;
   private static final double HOLD = 3.6;
   private static List<PartnerHearts.Pair> pairs = List.of();
   private static Set<UUID> joined = Set.of();
   private static int ticks;
   public static final Map<UUID, String> FOR_TEST = new HashMap<>();

   public static void tick(Minecraft mc) {
      if (mc.level != null && mc.player != null && AccessControl.isAllowed()) {
         ticks++;
         if (ticks % 5 == 0) {
            search(mc);
         }

         if (!pairs.isEmpty() && !mc.isPaused() && ticks % 14 == 0) {
            for (PartnerHearts.Pair p : pairs) {
               Vec3 at = middle(p, 1.0F);
               mc.level
                  .addParticle(
                     ParticleTypes.HEART,
                     at.x + (mc.level.getRandom().nextDouble() - 0.5) * 0.6,
                     at.y + 0.35,
                     at.z + (mc.level.getRandom().nextDouble() - 0.5) * 0.6,
                     0.0,
                     0.05,
                     0.0
                  );
            }
         }
      } else {
         pairs = List.of();
         joined = Set.of();
      }
   }

   private static void search(Minecraft mc) {
      List<PartnerHearts.Half> left = new ArrayList<>();
      List<PartnerHearts.Half> right = new ArrayList<>();

      for (Player p : mc.level.players()) {
         if (!p.isInvisible() && !p.isSpectator() && !p.isDeadOrDying()) {
            OnlineCosmetics.Remote remote = p == mc.player ? null : OnlineCosmetics.look(p.getUUID());
            if (p == mc.player || remote != null || FOR_TEST.containsKey(p.getUUID())) {
               Integer color = null;
               OnlineCosmetics.Remote before = Cosmetics.drawing;
               Cosmetics.drawing = remote;

               Cosmetics.Def def;
               try {
                  def = FOR_TEST.containsKey(p.getUUID()) ? Cosmetics.byId(FOR_TEST.get(p.getUUID())) : Cosmetics.selected(Cosmetics.Slot.AURA);
                  if (def != null) {
                     color = Cosmetics.color(def);
                  }
               } finally {
                  Cosmetics.drawing = before;
               }

               if (def != null) {
                  PartnerHearts.Half half = new PartnerHearts.Half(p, color == null ? SeasonCosmetics.HEART.base() & 16777215 : color & 16777215);
                  if (def.id().equals("heart_left")) {
                     left.add(half);
                  } else if (def.id().equals("heart_right")) {
                     right.add(half);
                  }
               }
            }
         }
      }

      if (!left.isEmpty() && !right.isEmpty()) {
         List<PartnerHearts.Pair> next = new ArrayList<>();
         Set<UUID> used = new HashSet<>();

         for (PartnerHearts.Half l : left) {
            PartnerHearts.Half best = null;
            double dist = 3.6;
            long since = Util.getMillis();

            for (PartnerHearts.Half r : right) {
               if (!used.contains(r.player.getUUID())) {
                  long old = since(l, r);
                  double d = l.player.distanceTo(r.player);
                  if (d < dist && (old > 0L || d < 2.8)) {
                     dist = d;
                     best = r;
                     since = old > 0L ? old : Util.getMillis();
                  }
               }
            }

            if (best != null) {
               used.add(l.player.getUUID());
               used.add(best.player.getUUID());
               next.add(new PartnerHearts.Pair(l, best, since));
            }
         }

         pairs = next;
         joined = used;
      } else {
         pairs = List.of();
         joined = Set.of();
      }
   }

   private static long since(PartnerHearts.Half l, PartnerHearts.Half r) {
      for (PartnerHearts.Pair p : pairs) {
         if (p.left.player.getUUID().equals(l.player.getUUID()) && p.right.player.getUUID().equals(r.player.getUUID())) {
            return p.since;
         }
      }

      return 0L;
   }

   static boolean away(String cosmetic, UUID person) {
      return (cosmetic.equals("heart_left") || cosmetic.equals("heart_right")) && joined.contains(person);
   }

   public static int countForTest() {
      return pairs.size();
   }

   private static Vec3 middle(PartnerHearts.Pair p, float tickDelta) {
      Vec3 a = p.left.player.getPosition(tickDelta);
      Vec3 b = p.right.player.getPosition(tickDelta);
      double flat = Math.hypot(a.x - b.x, a.z - b.z);
      return new Vec3(
         (a.x + b.x) / 2.0,
         (a.y + b.y) / 2.0 + 1.45 + Math.max(0.0, Math.min(1.0, 1.5 - flat)) * 0.95,
         (a.z + b.z) / 2.0
      );
   }

   public static void render(PoseStack matrices, SubmitNodeCollector collector) {
      if (!pairs.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            Vec3 cam = mc.gameRenderer.getMainCamera().position();
            float delta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            long now = Util.getMillis();

            for (PartnerHearts.Pair p : pairs) {
               Vec3 at = middle(p, delta);
               Vec3 a = p.left.player.getPosition(delta);
               Vec3 b = p.right.player.getPosition(delta);
               float t = (float)(now - p.since) / 1000.0F;
               float come = Math.min(1.0F, t / 0.45F);
               come = 1.0F - (1.0F - come) * (1.0F - come);
               float beat = t % 1.1F / 1.1F;
               float pulse = come < 1.0F ? 0.0F : (float)(Math.exp(-Math.pow((beat - 0.1) / 0.06, 2.0)) + 0.7 * Math.exp(-Math.pow((beat - 0.32) / 0.06, 2.0)));
               float size = 0.052F * (1.0F + 0.14F * pulse);
               float gap = (1.0F - come) * 14.0F;
               matrices.pushPose();
               matrices.translate(at.x - cam.x, at.y - cam.y + 0.03 * Math.sin(t * 2.0F), at.z - cam.z);
               matrices.mulPose(Axis.YP.rotation((float)Math.atan2(-(b.z - a.z), b.x - a.x)));
               matrices.scale(size, size, size);

               for (int shell = 1; shell >= 0; shell--) {
                  float g = shell == 0 ? 0.0F : 0.5F + 0.5F * pulse;
                  boolean solid = shell == 0;
                  collector.submitCustomGeometry(
                     matrices,
                     solid ? Compat.entityCutoutNoCull(DeathGhost.white()) : AdditiveGlow.of(DeathGhost.white()),
                     (pose, vc) -> {
                        for (int y = 0; y < SeasonCosmetics.HEART_ROWS.length; y++) {
                           String row = SeasonCosmetics.HEART_ROWS[y];

                           for (int side = 0; side < 2; side++) {
                              String part = row.substring(side * 5, side * 5 + 5);
                              int from = part.indexOf(35);
                              int to = part.lastIndexOf(35) + 1;
                              float x0 = side * 5 - 5 + from + (side == 0 ? -gap : gap);
                              float x1 = side * 5 - 5 + to + (side == 0 ? -gap : gap);
                              int rgb = side == 0 ? p.left.rgb : p.right.rgb;
                              GroundFx.box(
                                 vc,
                                 pose,
                                 x0 - g,
                                 4 - y - 1 - g,
                                 -0.8F - g,
                                 x1 + g,
                                 4 - y + g,
                                 0.8F + g,
                                 solid ? GroundFx.argb(rgb, 1.0F) : GroundFx.light(rgb, 0.16F + 0.1F * pulse)
                              );
                           }
                        }

                        if (solid) {
                           GroundFx.box(vc, pose, -3.6F - gap, 1.6F, -0.95F, -2.2F - gap, 3.0F, 0.95F, -7190);
                        }
                     }
                  );
               }

               matrices.popPose();
            }
         }
      }
   }

   private PartnerHearts() {
   }

   private record Half(Player player, int rgb) {
   }

   private record Pair(PartnerHearts.Half left, PartnerHearts.Half right, long since) {
   }
}
