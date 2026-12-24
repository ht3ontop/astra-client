package com.astra;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Dynamic Lights: torches, lanterns, glowstone, lava buckets and burning things light up the world
 * around them while you (or others) hold or carry them - only on your screen, the real light level
 * (mob spawning etc.) doesn't change. Works with and without Sodium.
 */
public final class DynamicLights {
   public static final String[] SPEEDS = {"Realtime", "Fast", "Slow"};
   /** x, y, z, level for every light right now (read by the chunk builder threads). */
   private static volatile float[] sources = new float[0];
   /** Per entity: last block position and level, to know which chunks need redrawing. */
   private static final Map<Integer, long[]> LAST = new HashMap<>();
   private static long lastUpdate;

   private DynamicLights() {
   }

   public static void register() {
      com.astra.SafeTick.end(DynamicLights::tick);
   }

   /** How bright an item is when held or dropped (0 = not a light). */
   public static int itemLight(ItemStack s) {
      if (s.isEmpty()) {
         return 0;
      }

      Item it = s.getItem();
      if (it == Items.LAVA_BUCKET) {
         return 15;
      }

      if (it == Items.BLAZE_ROD || it == Items.BLAZE_POWDER) {
         return 10;
      }

      if (it == Items.GLOWSTONE_DUST || it == Items.GLOW_INK_SAC || it == Items.GLOW_BERRIES || it == Items.NETHER_STAR) {
         return 8;
      }

      if (it == Items.SPECTRAL_ARROW || it == Items.PRISMARINE_CRYSTALS || it == Items.GLOW_ITEM_FRAME) {
         return 6;
      }

      if (it instanceof BlockItem b) {
         return b.getBlock().defaultBlockState().getLightEmission();
      }

      return 0;
   }

   private static int entityLight(Entity e) {
      int l = 0;
      if (e.isOnFire() && Effects.dynLightsFire) {
         l = 15;
      }

      if (e instanceof LivingEntity le && Effects.dynLightsHeld) {
         l = Math.max(l, Math.max(itemLight(le.getMainHandItem()), itemLight(le.getOffhandItem())));
         if (e instanceof net.minecraft.world.entity.monster.Blaze) {
            l = Math.max(l, 10);
         } else if (e instanceof net.minecraft.world.entity.monster.MagmaCube) {
            l = Math.max(l, 8);
         } else if (e instanceof net.minecraft.world.entity.animal.squid.GlowSquid) {
            l = Math.max(l, 6);
         }
      } else if (e instanceof ItemEntity ie && Effects.dynLightsItems) {
         l = Math.max(l, itemLight(ie.getItem()));
      } else if (e instanceof PrimedTnt && Effects.dynLightsFire) {
         l = Math.max(l, 10);
      } else if (e instanceof net.minecraft.world.entity.projectile.FireworkRocketEntity || e instanceof net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile) {
         l = Math.max(l, Effects.dynLightsFire ? 12 : 0);
      }

      return l;
   }

   private static net.minecraft.client.multiplayer.ClientLevel lastLevel;
   /** Another dynamic lights mod is installed: two at once fight over the same chunks, so Astra's stays off. */
   private static final boolean OTHER_MOD = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("lambdynlights")
      || net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("lambdynlights_runtime")
      || net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("ryoamiclights");

   public static boolean active() {
      return Effects.dynLights && !OTHER_MOD;
   }

   private static void tick(Minecraft mc) {
      if (mc.level != lastLevel) {
         // A new world or server (or none while switching): the old lights belong to a world that is gone.
         // Redrawing their chunks then would hit a renderer that has no world (that crashed the game).
         lastLevel = mc.level;
         LAST.clear();
         sources = new float[0];
      }

      if (mc.level == null || mc.player == null || !Effects.dynLights || OTHER_MOD) {
         if (sources.length > 0) {
            if (mc.level != null) {
               for (long[] old : LAST.values()) {
                  dirty(mc, old[0], (int)old[1]);
               }
            }

            LAST.clear();
            sources = new float[0];
         }

         return;
      }

      long now = System.currentTimeMillis();
      // at least 50 ms between updates: every update makes the renderer rebuild chunk sections
      long every = Effects.dynLightsSpeed == 2 ? 250L : Effects.dynLightsSpeed == 1 ? 100L : 50L;
      if (now - lastUpdate < every) {
         return;
      }

      lastUpdate = now;
      float[] next = new float[256];
      int n = 0;
      Map<Integer, long[]> seen = new HashMap<>();
      double range = Effects.dynLightsRange;
      for (Entity e : mc.level.entitiesForRendering()) {
         if (n >= next.length || e.distanceToSqr(mc.player) > range * range) {
            continue;
         }

         if (e == mc.player && mc.options.getCameraType().isFirstPerson() && !Effects.dynLightsSelf) {
            continue;
         }

         int l = entityLight(e);
         if (l <= 0) {
            continue;
         }

         var p = e.getEyePosition().add(0.0, -0.3, 0.0);
         next[n++] = (float)p.x;
         next[n++] = (float)p.y;
         next[n++] = (float)p.z;
         next[n++] = l;
         long key = BlockPos.asLong((int)Math.floor(p.x), (int)Math.floor(p.y), (int)Math.floor(p.z));
         long[] old = LAST.get(e.getId());
         if (old == null || old[0] != key || old[1] != l) {
            if (old != null) {
               dirty(mc, old[0], (int)old[1]);
            }

            dirty(mc, key, l);
         }

         seen.put(e.getId(), new long[]{key, l});
      }

      for (Map.Entry<Integer, long[]> gone : LAST.entrySet()) {
         if (!seen.containsKey(gone.getKey())) {
            dirty(mc, gone.getValue()[0], (int)gone.getValue()[1]);
         }
      }

      LAST.clear();
      LAST.putAll(seen);
      sources = java.util.Arrays.copyOf(next, n);
   }

   /** Redraw the chunk sections a light of this level at this block can reach. */
   private static void dirty(Minecraft mc, long pos, int level) {
      if (mc.levelRenderer == null || mc.level == null) {
         return;
      }

      int x = BlockPos.getX(pos);
      int y = BlockPos.getY(pos);
      int z = BlockPos.getZ(pos);
      try {
         //#if MC >= 26.1
         //$$ mc.levelExtractor.setBlocksDirty(x - level, y - level, z - level, x + level, y + level, z + level);
         //#else
         mc.levelRenderer.setSectionRangeDirty((x - level) >> 4, (y - level) >> 4, (z - level) >> 4, (x + level) >> 4, (y + level) >> 4, (z + level) >> 4);
         //#endif
      } catch (RuntimeException e) {
         // The world renderer (or another mod's, like Sodium's) is between worlds: skip this redraw, never crash.
      }
   }

   /** The dynamic block light at a block (0..15). */
   public static int at(BlockPos pos) {
      float[] s = sources;
      if (s.length == 0) {
         return 0;
      }

      double cx = pos.getX() + 0.5;
      double cy = pos.getY() + 0.5;
      double cz = pos.getZ() + 0.5;
      double best = 0.0;
      for (int i = 0; i < s.length; i += 4) {
         double l = s[i + 3];
         double dx = s[i] - cx;
         double dy = s[i + 1] - cy;
         double dz = s[i + 2] - cz;
         double d2 = dx * dx + dy * dy + dz * dz;
         if (d2 >= l * l) {
            continue;
         }

         double v = l - Math.sqrt(d2);
         if (v > best) {
            best = v;
         }
      }

      return (int)Math.round(Math.min(15.0, best * Effects.dynLightsStrength / 100.0));
   }

   /** Packed light (sky << 20 | block << 4) with the dynamic block light added. */
   public static int pack(int packed, BlockPos pos) {
      int dyn = at(pos);
      if (dyn <= 0) {
         return packed;
      }

      int block = (packed >> 4) & 0xF;
      if (dyn <= block) {
         return packed;
      }

      return packed & ~0xF0 | dyn << 4;
   }

   public static int countForTest() {
      return sources.length / 4;
   }
}
