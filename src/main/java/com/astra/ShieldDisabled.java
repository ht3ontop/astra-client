package com.astra;

import com.astra.compat.Game;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public final class ShieldDisabled {
   public static final Material SPRITE = sprite("entity/shield/astra_disabled.png");
   public static final Material SPRITE_NOPATTERN = sprite("entity/shield/astra_disabled_nopattern.png");
   private static final int MARKER = -4280389;
   public static LivingEntity renderingEntity;
   private static final int DISABLE_TICKS = 100;
   private static final Map<Integer, Long> OTHERS = new HashMap<>();
   /** Game time since when a player with a "disabled" shield has been holding it up. */
   private static final Map<Integer, Long> HELD = new HashMap<>();
   /** Holding the shield up this long (ticks) after a disable sound proves it was not really disabled. */
   private static final int WRONG_GUESS_TICKS = 8;

   private ShieldDisabled() {
   }

   private static Material sprite(String texture) {
      return new Material(Sheets.SHIELD_SHEET, Identifier.withDefaultNamespace(texture.substring(0, texture.length() - ".png".length())));
   }

   public static boolean appliesTo(LivingEntity e, ItemStack stack) {
      if (AstraConfig.disabledShieldColor() < 0) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (e == null || mc.level == null) {
            return false;
         } else if (e == mc.player) {
            return Game.isCoolingDown(mc.player, stack);
         } else {
            Long until = OTHERS.get(e.getId());
            if (until == null) {
               return false;
            } else if (mc.level.getGameTime() >= until) {
               OTHERS.remove(e.getId());
               HELD.remove(e.getId());
               return false;
            } else if (e instanceof net.minecraft.world.entity.player.Player p && !com.astra.shield.ShieldTracker.blockingStack(p).isEmpty()) {
               // The sound can come from a hit that did not disable it: a shield that is held up and works was not disabled.
               long since = HELD.computeIfAbsent(e.getId(), k -> mc.level.getGameTime());
               if (mc.level.getGameTime() - since >= WRONG_GUESS_TICKS) {
                  OTHERS.remove(e.getId());
                  HELD.remove(e.getId());
                  return false;
               }

               return true;
            } else {
               HELD.remove(e.getId());
               return true;
            }
         }
      }
   }

   public static void onSound(Holder<SoundEvent> sound, double x, double y, double z) {
      if (Game.soundId(sound).equals(Game.soundId(SoundEvents.SHIELD_BREAK))) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            LivingEntity nearest = null;
            double best = 4.0;
            AABB area = new AABB(x - 2.0, y - 2.0, z - 2.0, x + 2.0, y + 2.0, z + 2.0);

            for (LivingEntity p : mc.level.getEntitiesOfClass(LivingEntity.class, area, l -> l != mc.player)) {
               double d = p.distanceToSqr(x, y, z);
               if (d < best) {
                  best = d;
                  nearest = p;
               }
            }

            if (nearest != null) {
               OTHERS.put(nearest.getId(), mc.level.getGameTime() + 100L);
               HELD.remove(nearest.getId());
               MaceGuard.onShieldBreak(nearest);
               StunSlamStreak.onShieldBreak(nearest);
               CrosshairAddons.onShieldBreak(nearest);
            }
         }
      }
   }

   public static DataComponentMap mark(DataComponentMap data) {
      return DataComponentMap.builder().addAll(data).set(DataComponents.REPAIR_COST, -4280389).build();
   }

   public static boolean isMarked(DataComponentMap data) {
      Integer v = data.get(DataComponents.REPAIR_COST);
      return v != null && v == -4280389;
   }
}
