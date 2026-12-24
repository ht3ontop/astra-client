package com.astra.studio.perf;

import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.UUID;
import net.fabricmc.loader.api.FabricLoader;
import com.astra.studio.config.ModConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.core.BlockPos.MutableBlockPos;

public final class EntityCull {
   private static final double NEAR = 6.0;
   private static final int AGAIN = 8;
   private static final int MAX_RAYS = 4000;
   private static final boolean OTHER_MOD = FabricLoader.getInstance().isModLoaded("entityculling");
   private static final Int2LongOpenHashMap STATE = new Int2LongOpenHashMap();
   private static final Int2LongOpenHashMap COSMETICS = new Int2LongOpenHashMap();
   private static final Long2LongOpenHashMap BLOCKS = new Long2LongOpenHashMap();
   private static final MutableBlockPos POS = new MutableBlockPos();
   private static ClientLevel world;
   private static long tick;
   private static int rays;
   private static final double NEAR_BLOCK = 3.0;
   public static int hiddenForTest;
   public static int blocksHiddenForTest;

   public static void tick(Minecraft mc) {
      tick++;
      rays = 0;
      if (mc.level != world || STATE.size() > 5000 || BLOCKS.size() > 20000 || tick % 1200L == 0L) {
         STATE.clear();
         COSMETICS.clear();
         BLOCKS.clear();
         world = mc.level;
      }
   }

   public static boolean hidden(Entity e) {
      if (OTHER_MOD || !ModConfig.get().fpsBooster || world == null || e.level() != world) {
         return false;
      } else if (!(e instanceof Player) && !(e instanceof EndCrystal) && !(e instanceof Projectile) && !(e instanceof Display)) {
         long s = STATE.get(e.getId());
         if (s >> 1 > tick) {
            return (s & 1L) == 1L;
         } else {
            boolean hide = check(e);
            STATE.put(e.getId(), tick + (hide ? 1 : 8) << 1 | (hide ? 1 : 0));
            if (hide) {
               hiddenForTest++;
            }

            return hide;
         }
      } else {
         return false;
      }
   }

   private static boolean check(Entity e) {
      if (rays <= 4000 && !e.isCurrentlyGlowing() && !e.hasCustomName() && !e.isVehicle() && !e.isPassenger()) {
         AABB b = e.getBoundingBox();
         if (!(b.getXsize() < 0.1) && !(b.getXsize() > 3.0) && !(b.getYsize() > 4.0)) {
            Vec3 eye = eye();
            return b.distanceToSqr(eye) < 36.0 ? false : covered(eye, b.inflate(0.3, 0.2, 0.3));
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static Vec3 eye() {
      return Minecraft.getInstance().gameRenderer.getMainCamera().position();
   }

   private static boolean covered(Vec3 eye, AABB b) {
      if (clear(eye, (b.minX + b.maxX) / 2.0, (b.minY + b.maxY) / 2.0, (b.minZ + b.maxZ) / 2.0)) {
         return false;
      } else {
         for (int i = 0; i < 8; i++) {
            if (clear(eye, (i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.maxY : b.minY, (i & 4) == 0 ? b.minZ : b.maxZ)) {
               return false;
            }
         }

         return true;
      }
   }

   public static boolean cosmeticsHidden(UUID id) {
      if (ModConfig.get().fpsBooster && world != null) {
         Player p = world.getPlayerByUUID(id);
         if (p != null && !p.isCurrentlyGlowing()) {
            long s = COSMETICS.get(p.getId());
            if (s >> 1 > tick) {
               return (s & 1L) == 1L;
            } else {
               boolean hide = false;
               if (rays <= 4000) {
                  Vec3 eye = eye();
                  AABB b = p.getBoundingBox().inflate(2.5, 1.5, 2.5);
                  hide = b.distanceToSqr(eye) > 9.0 && covered(eye, b);
               }

               COSMETICS.put(p.getId(), tick + (hide ? 1 : 8) << 1 | (hide ? 1 : 0));
               if (hide) {
                  hiddenForTest++;
               }

               return hide;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean blockHidden(BlockEntity be) {
      if (!OTHER_MOD && ModConfig.get().fpsBooster && world != null && be.getLevel() == world) {
         boolean banner = be instanceof BannerBlockEntity;
         if (!banner
            && !(be instanceof ChestBlockEntity)
            && !(be instanceof EnderChestBlockEntity)
            && !(be instanceof ShulkerBoxBlockEntity)
            && !(be instanceof SignBlockEntity)
            && !(be instanceof SkullBlockEntity)
            && !(be instanceof DecoratedPotBlockEntity)
            && !(be instanceof LecternBlockEntity)
            && !(be instanceof CampfireBlockEntity)
            && !(be instanceof EnchantingTableBlockEntity)
            && !(be instanceof BrushableBlockEntity)) {
            return false;
         } else {
            BlockPos at = be.getBlockPos();
            long key = at.asLong();
            long s = BLOCKS.get(key);
            if (s >> 1 > tick) {
               return (s & 1L) == 1L;
            } else {
               boolean hide = false;
               if (rays <= 4000) {
                  Vec3 eye = eye();
                  AABB b = new AABB(
                     at.getX() + 0.05,
                     at.getY() + (banner ? -0.95 : 0.05),
                     at.getZ() + 0.05,
                     at.getX() + 0.95,
                     at.getY() + (banner ? 1.95 : 0.95),
                     at.getZ() + 0.95
                  );
                  hide = b.distanceToSqr(eye) > 9.0 && covered(eye, b);
               }

               BLOCKS.put(key, tick + (hide ? 1 : 8) << 1 | (hide ? 1 : 0));
               if (hide) {
                  blocksHiddenForTest++;
               }

               return hide;
            }
         }
      } else {
         return false;
      }
   }

   private static boolean clear(Vec3 eye, double tx, double ty, double tz) {
      rays++;
      Level level = world;
      double dx = tx - eye.x;
      double dy = ty - eye.y;
      double dz = tz - eye.z;
      int x = floor(eye.x);
      int y = floor(eye.y);
      int z = floor(eye.z);
      int sx = dx > 0.0 ? 1 : -1;
      int sy = dy > 0.0 ? 1 : -1;
      int sz = dz > 0.0 ? 1 : -1;
      double ix = dx == 0.0 ? 9.0 : Math.abs(1.0 / dx);
      double iy = dy == 0.0 ? 9.0 : Math.abs(1.0 / dy);
      double iz = dz == 0.0 ? 9.0 : Math.abs(1.0 / dz);
      double nx = dx == 0.0 ? 9.0 : (dx > 0.0 ? x + 1 - eye.x : eye.x - x) * ix;
      double ny = dy == 0.0 ? 9.0 : (dy > 0.0 ? y + 1 - eye.y : eye.y - y) * iy;
      double nz = dz == 0.0 ? 9.0 : (dz > 0.0 ? z + 1 - eye.z : eye.z - z) * iz;

      for (int i = 0; i < 400; i++) {
         double t = Math.min(nx, Math.min(ny, nz));
         if (t >= 1.0) {
            return true;
         }

         if (t == nx) {
            x += sx;
            nx += ix;
         } else if (t == ny) {
            y += sy;
            ny += iy;
         } else {
            z += sz;
            nz += iz;
         }

         if (level.getBlockState(POS.set(x, y, z)).isSolidRender()) {
            return false;
         }
      }

      return true;
   }

   private static int floor(double v) {
      return (int)Math.floor(v);
   }

   private EntityCull() {
   }
}
