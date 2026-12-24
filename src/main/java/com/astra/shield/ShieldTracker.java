package com.astra.shield;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.phys.AABB;

/**
 * Shield state of every player the client can see: raising / blocking / disabled (cooldown).
 * <p>
 * ShieldStatus and ShieldFixes (both by Walksy, MIT) read this state from WalksyLib's shield state tracker.
 * WalksyLib is not bundled, so this is a rebuild of what those mods need from it:
 * <ul>
 *    <li>how long each player has been holding up a blocking item (counted per client tick, because the
 *    server only syncs the "using an item" flag for other players, not the use time);</li>
 *    <li>whether a player's shield is disabled: your own from your item cooldowns, other players' from the
 *    shield-disable sound / entity event 30 (5 seconds, the axe value).</li>
 * </ul>
 * Only does work while Shield Status or Shield Fixes is active.
 */
public final class ShieldTracker {
   /** How long another player's shield counts as disabled after the disable sound (axe: 5 s). */
   public static final int REMOTE_DISABLE_TICKS = 100;
   /** Holding the shield up this long (ticks) right after a "disabled" guess proves it was not disabled. */
   private static final int WRONG_GUESS_TICKS = 8;
   private static final Map<Integer, Integer> USE_TICKS = new HashMap<>();
   private static final Map<Integer, Long> DISABLED_UNTIL = new HashMap<>();

   private ShieldTracker() {
   }

   public static boolean enabled() {
      return ShieldStatus.active() || ShieldFixes.fixesActive() || ShieldFixes.extensionsActive();
   }

   /** Once per client tick (called by ShieldFixesLocalPlayerMixin). */
   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || !enabled()) {
         USE_TICKS.clear();
         DISABLED_UNTIL.clear();
         return;
      }

      long now = mc.level.getGameTime();
      DISABLED_UNTIL.values().removeIf(until -> until <= now);
      Set<Integer> seen = new HashSet<>();
      for (Player p : mc.level.players()) {
         int id = p.getId();
         seen.add(id);
         if (!blockingStack(p).isEmpty()) {
            int held = USE_TICKS.merge(id, 1, Integer::sum);
            // A really disabled shield can't be raised: if the shield has been held up for a while since the "disabled"
            // guess (sound / event 30 can come from a hit that didn't disable it), the guess was wrong - it works.
            if (held >= WRONG_GUESS_TICKS && p != mc.player) {
               DISABLED_UNTIL.remove(id);
            }
         } else {
            USE_TICKS.remove(id);
         }
      }

      USE_TICKS.keySet().retainAll(seen);
   }

   /** The blocking item (shield) the player is holding up right now, or EMPTY. */
   public static ItemStack blockingStack(Player player) {
      if (!player.isUsingItem()) {
         return ItemStack.EMPTY;
      }
      ItemStack stack = player.getItemInHand(player.getUsedItemHand());
      return stack.has(DataComponents.BLOCKS_ATTACKS) ? stack : ItemStack.EMPTY;
   }

   /** A shield (any blocking item) in either hand. */
   public static boolean isHoldingUsableShield(Player player) {
      return player.getMainHandItem().has(DataComponents.BLOCKS_ATTACKS) || player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS);
   }

   /** Ticks the player has been holding the shield up. */
   public static int shieldUseTicks(Player player) {
      if (player == Minecraft.getInstance().player) {
         return blockingStack(player).isEmpty() ? 0 : player.getTicksUsingItem();
      }
      return USE_TICKS.getOrDefault(player.getId(), 0);
   }

   /**
    * The player holds a shield up. With {@code delay}, only once vanilla's raise delay (shield: 5 ticks) is over,
    * i.e. when it really blocks.
    */
   public static boolean isUsingShield(Player player, boolean delay) {
      ItemStack stack = blockingStack(player);
      if (stack.isEmpty() || isCoolingDown(player)) {
         return false;
      }
      if (!delay) {
         return true;
      }
      BlocksAttacks blocks = stack.get(DataComponents.BLOCKS_ATTACKS);
      return shieldUseTicks(player) >= (blocks == null ? 0 : blocks.blockDelayTicks());
   }

   private static ItemStack cooldownStack(Player player) {
      if (player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS)) {
         return player.getOffhandItem();
      }
      if (player.getMainHandItem().has(DataComponents.BLOCKS_ATTACKS)) {
         return player.getMainHandItem();
      }
      return Items.SHIELD.getDefaultInstance();
   }

   /** The player's shield is disabled (axe hit). */
   public static boolean isCoolingDown(Player player) {
      Minecraft mc = Minecraft.getInstance();
      if (player == mc.player) {
         return player.getCooldowns().isOnCooldown(cooldownStack(player));
      }
      Long until = DISABLED_UNTIL.get(player.getId());
      return until != null && mc.level != null && mc.level.getGameTime() < until;
   }

   /** How much of the disable cooldown is left: 1 right after the hit, 0 when it is over. */
   public static float getCooldownProgress(Player player) {
      Minecraft mc = Minecraft.getInstance();
      if (player == mc.player) {
         return player.getCooldowns().getCooldownPercent(cooldownStack(player), 0.0F);
      }
      Long until = DISABLED_UNTIL.get(player.getId());
      if (until == null || mc.level == null) {
         return 0.0F;
      }
      long left = until - mc.level.getGameTime();
      return left <= 0L ? 0.0F : Math.min(1.0F, left / (float)REMOTE_DISABLE_TICKS);
   }

   /** The item in the player's main hand disables shields (axes). */
   public static boolean disablesShield(Player player) {
      Weapon weapon = player.getMainHandItem().get(DataComponents.WEAPON);
      return weapon != null && weapon.disableBlockingForSeconds() > 0.0F;
   }

   /** Entity event 30 (shield disabled), sent by some servers. */
   public static void onShieldDisabled(LivingEntity entity) {
      Minecraft mc = Minecraft.getInstance();
      if (!enabled() || mc.level == null || !(entity instanceof Player) || entity == mc.player) {
         return;
      }
      DISABLED_UNTIL.put(entity.getId(), mc.level.getGameTime() + REMOTE_DISABLE_TICKS);
      USE_TICKS.remove(entity.getId());
   }

   /** A sound packet: the shield-disable sound tells us whose shield an axe just disabled. */
   public static void onSound(Holder<SoundEvent> sound, double x, double y, double z) {
      Minecraft mc = Minecraft.getInstance();
      if (!enabled() || mc.level == null || sound == null || !sound.value().location().equals(SoundEvents.SHIELD_BREAK.value().location())) {
         return;
      }
      Player nearest = null;
      double best = 4.0;
      AABB area = new AABB(x - 2.0, y - 2.0, z - 2.0, x + 2.0, y + 2.0, z + 2.0);
      for (Player p : mc.level.getEntitiesOfClass(Player.class, area, p -> p != mc.player)) {
         double d = p.distanceToSqr(x, y, z);
         if (d < best) {
            best = d;
            nearest = p;
         }
      }
      if (nearest != null) {
         onShieldDisabled(nearest);
      }
   }
}
