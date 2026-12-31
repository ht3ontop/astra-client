package com.astra;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ExplodeParticle;
import net.minecraft.client.particle.HugeExplosionParticle;
import net.minecraft.client.particle.HugeExplosionSeedParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Astra's FPS limits (the Sodium "Astra" page and the Performance modules): entity distances per
 * kind, hiding entities behind walls, and fewer particles. Ported from ht3-fps (own code).
 */
public final class PerfLimits {
   /** Entity id -> (game time << 1 | blocked) of the last wall check (no boxing, no arrays). */
   private static final it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap SEEN = new it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap();

   static {
      SEEN.defaultReturnValue(Long.MIN_VALUE);
   }

   private static long lastPrune;
   /** Bad Optimizations: frame counter of the light texture. */
   public static int lightFrame;

   private PerfLimits() {
   }

   // --- FPS Settings ------------------------------------------------------------------------------

   private static boolean autoLow;
   private static long autoCheck;
   private static long autoSince;

   /** Auto low-FPS mode: after a few seconds under the target the savers get stricter, and relax again once FPS recover. */
   public static boolean autoLow() {
      if (!Effects.fpsSettings || !Effects.fpsAuto) {
         autoLow = false;
         return false;
      }

      long now = System.currentTimeMillis();
      if (now - autoCheck >= 500L) {
         autoCheck = now;
         int fps = Minecraft.getInstance().getFps();
         boolean low = fps < Effects.fpsAutoTarget;
         boolean fine = fps > Effects.fpsAutoTarget * 1.4;
         if (autoLow ? fine : low) {
            if (autoSince == 0L) {
               autoSince = now;
            } else if (now - autoSince >= 3000L) {
               autoLow = !autoLow;
               autoSince = 0L;
            }
         } else {
            autoSince = 0L;
         }
      }

      return autoLow;
   }

   private static double limit(boolean on, int dist) {
      double d = on ? dist : 0.0;
      if (autoLow()) {
         d = d > 0.0 ? Math.min(d, 20.0) : 20.0;
      }

      return d > 0.0 ? Math.max(8.0, d) : 0.0;
   }

   /** Astra's player cosmetics (wings, hats, auras, trails, looks...) are skipped for players further away than this. */
   public static boolean farCosmetic(net.minecraft.client.renderer.entity.state.AvatarRenderState state) {
      if (!Effects.fpsSettings) {
         return false;
      }

      double d = limit(Effects.fpsCosmeticLod, Effects.fpsCosmeticDist);
      return d > 0.0 && state.distanceToCameraSq > d * d;
   }

   /** Nametags, holograms and bubbles of players further away than this are not drawn. */
   public static boolean farTag(net.minecraft.client.renderer.entity.state.AvatarRenderState state) {
      if (Effects.perfTagDistance > 0 && state.distanceToCameraSq > (double)Effects.perfTagDistance * Effects.perfTagDistance) {
         return true;
      }

      if (!Effects.fpsSettings) {
         return false;
      }

      double d = limit(Effects.fpsTagLod, Effects.fpsTagDist);
      return d > 0.0 && state.distanceToCameraSq > d * d;
   }

   /** Particles behind you (outside the view) are not even created. */
   private static boolean behind(Particle p) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return false;
      }

      var b = p.getBoundingBox();
      Vec3 eye = mc.player.getEyePosition();
      double dx = (b.minX + b.maxX) * 0.5 - eye.x;
      double dy = (b.minY + b.maxY) * 0.5 - eye.y;
      double dz = (b.minZ + b.maxZ) * 0.5 - eye.z;
      double len2 = dx * dx + dy * dy + dz * dz;
      if (len2 < 16.0) {
         return false;
      }

      Vec3 look = mc.player.getViewVector(1.0F);
      double dot = (dx * look.x + dy * look.y + dz * look.z) / Math.sqrt(len2);
      return dot < -0.35;
   }

   /** True when the entity shouldn't be drawn this frame. */
   public static boolean cullEntity(Entity entity, double camX, double camY, double camZ) {
      return cullEntityEarly(entity, camX, camY, camZ) || cullEntityHidden(entity, camX, camY, camZ);
   }

   private static boolean exempt(Entity entity) {
      Minecraft mc = Minecraft.getInstance();
      return entity == mc.getCameraEntity() || entity == mc.player || mc.player != null && entity.hasPassenger(mc.player);
   }

   /** The checks without rays (asked for every entity, also the ones off screen: the pile count needs them all). */
   public static boolean cullEntityEarly(Entity entity, double camX, double camY, double camZ) {
      if (exempt(entity)) {
         return false;
      }

      if (WorldFx5.hides(entity)) {
         // Obsidian Cut: the glass figure stands where the body was.
         return true;
      }

      if (entity instanceof Display) {
         // Servers build borders, holograms and scenery from these. One can be huge while its position is far away
         // or inside a block, so neither the distance nor the wall check fits. The server sets their view range.
         return false;
      }

      if (Effects.perfItemPiles && (entity instanceof ItemEntity || entity instanceof ExperienceOrb) && crowded(entity)) {
         return true;
      }

      if (Effects.perfEntityLimits) {
         double d2 = entity.distanceToSqr(camX, camY, camZ);
         int limit = limitFor(entity);
         if (limit > 0 && d2 > (double)limit * limit) {
            return true;
         }
      }

      return false;
   }

   /** Hidden behind blocks (two rays, cached): only asked for entities that would be drawn otherwise. */
   public static boolean cullEntityHidden(Entity entity, double camX, double camY, double camZ) {
      if (!Effects.perfEntityCulling || exempt(entity) || entity instanceof Display || MiniMods.installed("entityculling")) {
         // Display entities: their position says nothing about where they show (see cullEntityEarly).
         return false;
      }

      return entity.distanceToSqr(camX, camY, camZ) > 64.0 && hidden(entity, new Vec3(camX, camY, camZ));
   }

   private static final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap PILE = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
   private static long pileFrame = -1L;

   /** The 4th and later item (or orb) in the same block this frame: not drawn. A pile still shows up. */
   private static final it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap PILE_SEEN = new it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap();

   private static boolean crowded(Entity e) {
      if (pileFrame != FrameProbe.frameNo) {
         pileFrame = FrameProbe.frameNo;
         PILE.clear();
         PILE_SEEN.clear();
      }

      if (PILE_SEEN.containsKey(e.getId())) {
         return PILE_SEEN.get(e.getId()); // asked twice in one frame: same answer
      }

      boolean out = pile(e);
      PILE_SEEN.put(e.getId(), out);
      return out;
   }

   private static boolean pile(Entity e) {
      long key = net.minecraft.core.BlockPos.asLong(net.minecraft.util.Mth.floor(e.getX()), net.minecraft.util.Mth.floor(e.getY()), net.minecraft.util.Mth.floor(e.getZ())) * 2L + (e instanceof ItemEntity ? 0L : 1L);
      return PILE.addTo(key, 1) >= 3;
   }

   private static int limitFor(Entity e) {
      if (e instanceof Player) {
         return Effects.perfPlayerDistance;
      } else if (e instanceof ItemEntity) {
         return Effects.perfItemDistance;
      } else if (e instanceof ExperienceOrb) {
         return Effects.perfXpDistance;
      } else if (e instanceof ArmorStand) {
         return Effects.perfArmorStandDistance;
      } else if (e instanceof BlockAttachedEntity) {
         return Effects.perfDecorationDistance;
      } else {
         return e instanceof Projectile ? Effects.perfProjectileDistance : Effects.perfMobDistance;
      }
   }

   /** Behind blocks? Two rays (body centre, head) from the camera, checked at most every 4 ticks per entity. */
   private static boolean hidden(Entity e, Vec3 cam) {
      if (e.level() == null) {
         return false;
      }

      long now = e.level().getGameTime();
      long c = SEEN.get(e.getId());
      if (c != Long.MIN_VALUE) {
         long age = now - (c >> 1);
         // at most 4 ticks old as before; re-checked in the entity's own slot of 4 so not all of them re-cast on the same tick
         if (age >= 0L && age < 4L && (age == 0L || (now + e.getId() & 3L) != 0L)) {
            return (c & 1L) == 1L;
         }
      }

      Vec3 mid = e.getBoundingBox().getCenter();
      Vec3 top = new Vec3(mid.x, e.getBoundingBox().maxY - 0.05, mid.z);
      boolean blocked = ray(e, cam, mid) && ray(e, cam, top);
      SEEN.put(e.getId(), now << 1 | (blocked ? 1L : 0L));
      if (now - lastPrune > 200L || SEEN.size() > 4096) {
         lastPrune = now;
         SEEN.int2LongEntrySet().removeIf(en -> now - (en.getLongValue() >> 1) > 100L);
      }

      return blocked;
   }

   private static boolean ray(Entity e, Vec3 from, Vec3 to) {
      return e.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.BLOCK;
   }

   /** Further than d blocks from you. */
   private static boolean far(Particle p, double d) {
      var b = p.getBoundingBox();
      return far((b.minX + b.maxX) * 0.5, (b.minY + b.maxY) * 0.5, (b.minZ + b.maxZ) * 0.5, d);
   }

   /** The point (x, y, z) is further than d blocks from you. Also used by the game test. */
   public static boolean far(double x, double y, double z, double d) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return false;
      }

      double dx = x - mc.player.getX();
      double dy = y - mc.player.getY();
      double dz = z - mc.player.getZ();
      return dx * dx + dy * dy + dz * dz > d * d;
   }

   /** True when a new particle should be dropped. */
   public static boolean dropParticle(Particle p) {
      if (Effects.perfFarParticles && far(p, Effects.perfFarParticleDistance)) {
         return true;
      }

      if (Effects.badOpt && Effects.badFarParticles) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            var b = p.getBoundingBox();
            double dx = (b.minX + b.maxX) * 0.5 - mc.player.getX();
            double dy = (b.minY + b.maxY) * 0.5 - mc.player.getY();
            double dz = (b.minZ + b.maxZ) * 0.5 - mc.player.getZ();
            double d = Effects.badFarParticleDistance;
            if (dx * dx + dy * dy + dz * dz > d * d) {
               return true;
            }
         }
      }

      if (Effects.fpsSettings && (Effects.fpsConeParticles && behind(p) || autoLow() && ThreadLocalRandom.current().nextBoolean())) {
         return true;
      }

      if (!Effects.perfBlockBreakParticles && p instanceof TerrainParticle) {
         return true;
      } else if (!Effects.perfExplosionParticles && (p instanceof HugeExplosionParticle || p instanceof HugeExplosionSeedParticle || p instanceof ExplodeParticle)) {
         return true;
      } else {
         int amount = Effects.perfParticleAmount;
         return amount < 100 && (amount <= 0 || ThreadLocalRandom.current().nextInt(100) >= amount);
      }
   }
}
