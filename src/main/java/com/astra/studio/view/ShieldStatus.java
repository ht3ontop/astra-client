package com.astra.studio.view;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.client.Minecraft;

public final class ShieldStatus {
   private static final Map<Integer, Long> DISABLED = new ConcurrentHashMap<>();
   public static int holderTint;
   public static boolean firstPersonNow;

   public static boolean active() {
      return ModConfig.get().shieldTint && AccessControl.isAllowed();
   }

   public static boolean blocked() {
      Player p = Minecraft.getInstance().player;
      if (p == null) {
         return false;
      } else {
         ItemStack s = p.getOffhandItem().is(Items.SHIELD) ? p.getOffhandItem() : p.getMainHandItem();
         return s.is(Items.SHIELD) && p.getCooldowns().isOnCooldown(s);
      }
   }

   public static int tint() {
      ModConfig c = ModConfig.get();
      return (blocked() ? c.shieldBlockedColor : c.shieldReadyColor) | 0xFF000000;
   }

   public static int tintFor(LivingEntity e) {
      if (active() && (e.getMainHandItem().is(Items.SHIELD) || e.getOffhandItem().is(Items.SHIELD))) {
         Minecraft mc = Minecraft.getInstance();
         if (e == mc.player) {
            return tint();
         } else {
            ModConfig c = ModConfig.get();
            if (!c.shieldTintOthers) {
               return 0;
            } else {
               boolean off = DISABLED.getOrDefault(e.getId(), 0L) > Util.getMillis();
               return (off ? c.shieldBlockedColor : c.shieldReadyColor) | 0xFF000000;
            }
         }
      } else {
         return 0;
      }
   }

   public static void shieldBreakSound(double x, double y, double z) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && active()) {
         LivingEntity best = null;
         double bestD = 4.0;

         for (Entity e : mc.level.getEntities((Entity)null, new AABB(x - 2.0, y - 2.0, z - 2.0, x + 2.0, y + 2.0, z + 2.0))) {
            if (e instanceof LivingEntity l && (l.getMainHandItem().is(Items.SHIELD) || l.getOffhandItem().is(Items.SHIELD))) {
               double d = e.distanceToSqr(x, y, z);
               if (d < bestD) {
                  bestD = d;
                  best = l;
               }
            }
         }

         if (best != null) {
            DISABLED.put(best.getId(), Util.getMillis() + Math.round(ModConfig.get().shieldOthersSeconds * 1000.0F));
         }

         DISABLED.values().removeIf(t -> t < Util.getMillis() - 60000L);
      }
   }

   private ShieldStatus() {
   }
}
