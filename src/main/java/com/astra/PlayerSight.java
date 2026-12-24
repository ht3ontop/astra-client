package com.astra;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Renders › Glowing players, style "Shader": only players you could actually see get the outline (no
 * seeing through walls). A player counts as seen when the camera has a clear line to their eyes, chest,
 * feet or a side of their hitbox. Worked out once per tick per player.
 */
public final class PlayerSight {
   private static final Map<Integer, Boolean> SEEN = new ConcurrentHashMap<>();
   private static volatile long tick = -1;

   private PlayerSight() {
   }

   public static boolean seen(Entity e) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return false;
      }

      // Other mods (entity culling) ask from their own threads: those get the last answer (or "seen") and never touch the world
      if (!mc.isSameThread()) {
         Boolean known = SEEN.get(e.getId());
         return known == null || known;
      }

      long now = mc.level.getGameTime();
      if (now != tick) {
         tick = now;
         SEEN.clear();
      }

      Boolean known = SEEN.get(e.getId());
      if (known == null) {
         known = look(mc, e);
         SEEN.put(e.getId(), known);
      }

      return known;
   }

   private static boolean look(Minecraft mc, Entity e) {
      Vec3 from = mc.gameRenderer.getMainCamera().position();
      AABB b = e.getBoundingBox();
      double cx = (b.minX + b.maxX) / 2.0;
      double cz = (b.minZ + b.maxZ) / 2.0;
      Vec3[] points = {
         e.getEyePosition(), new Vec3(cx, (b.minY + b.maxY) / 2.0, cz), new Vec3(cx, b.minY + 0.1, cz),
         new Vec3(b.minX, b.maxY - 0.2, cz), new Vec3(b.maxX, b.maxY - 0.2, cz), new Vec3(cx, b.maxY - 0.2, b.minZ), new Vec3(cx, b.maxY - 0.2, b.maxZ)
      };
      for (Vec3 to : points) {
         HitResult hit = mc.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
         if (hit.getType() == HitResult.Type.MISS) {
            return true;
         }
      }

      return false;
   }
}
