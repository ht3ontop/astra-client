package com.astra.shield;

import com.astra.Effects;
import com.astra.MiniMods;
import com.astra.mixin.ShieldFixesLivingEntityAccessorMixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Shield Fixes: makes other players' shields look and sound right.
 * <ul>
 *    <li>Port of ShieldFixes by Walksy (MIT License, see licenses/shieldfixes-MIT.txt): other players' shields
 *    show the blocking pose/model while they block (their use item and use time are rebuilt from the synced
 *    "using" flag), the shield-disable sound for entity event 30, and an instant block sound when you hit a
 *    player who blocks. Gate: {@link #fixesActive()}.</li>
 *    <li>ShieldExtensions behaviour (rebuilt from its description; none of its code was used, it has no
 *    licence): a shield indicator under the crosshair while you raise / block, optional raise-delay progress,
 *    a disabled icon, and client sounds when you hit a blocking target. Gate: {@link #extensionsActive()}.</li>
 * </ul>
 */
public final class ShieldFixes {
   private static final int IDLE_USE_TIME = 72000;
   private static final int RAISE_TICKS = 5;
   private static boolean loaded;

   private ShieldFixes() {
   }

   private static boolean module() {
      if (!loaded) {
         loaded = true;
         ShieldFixesSettings.load();
      }
      return Effects.shieldFixes;
   }

   /** The ShieldFixes part is on (and the ShieldFixes mod is not installed). */
   public static boolean fixesActive() {
      return module() && !MiniMods.installed("shieldfixes");
   }

   /** The ShieldExtensions part is on (and the Shield Extensions mod is not installed). */
   public static boolean extensionsActive() {
      return module() && !MiniMods.installed("shield_extensions");
   }

   // --- ShieldFixes port -------------------------------------------------------------------------------

   /** Gives other players who hold their shield up a real use item and use time, so vanilla draws them blocking. */
   public static void syncRemoteShieldUse() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }
      for (Player player : mc.level.players()) {
         if (player == mc.player || !ShieldTracker.isUsingShield(player, false)) {
            continue;
         }
         ShieldFixesLivingEntityAccessorMixin acc = (ShieldFixesLivingEntityAccessorMixin)player;
         acc.astra$setUseItem(player.getItemInHand(player.getUsedItemHand()));
         acc.astra$setUseItemRemaining(IDLE_USE_TIME - ShieldTracker.shieldUseTicks(player));
      }
   }

   /** Using the shield and facing {@code source} (null: any direction). */
   public static boolean isUsingShield(Player player, Vec3 source, boolean delay) {
      if (!ShieldTracker.isUsingShield(player, delay)) {
         return false;
      }
      return source == null || facing(player, source);
   }

   private static boolean facing(LivingEntity entity, Vec3 source) {
      Vec3 view = entity.getViewVector(1.0F);
      Vec3 to = source.vectorTo(entity.position()).normalize();
      return new Vec3(to.x, 0.0, to.z).dot(view) < 0.0;
   }

   /** Entity event 30: the shield of {@code entity} was disabled. Vanilla 1.21.11 ignores this event. */
   public static void onDisable(LivingEntity entity) {
      ShieldTracker.onShieldDisabled(entity);
      if (fixesActive()) {
         playAt(entity, SoundEvents.SHIELD_BREAK.value());
      }
   }

   private static void playAt(Entity entity, SoundEvent sound) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }
      float pitch = 0.8F + mc.level.getRandom().nextFloat() * 0.4F;
      mc.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundSource(), 1.0F, pitch, false);
   }

   /** After you attacked {@code target}: at most one client-side shield sound. */
   public static void onAttack(Player attacker, Entity target) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || attacker != mc.player || !(target instanceof LivingEntity living)) {
         return;
      }

      // Shield Extensions behaviour: the target blocks and faces you → disable sound with an axe, block sound otherwise.
      if (extensionsActive() && living.isBlocking() && facing(living, attacker.trackingPosition())) {
         float pitch = 0.8F + mc.level.getRandom().nextFloat() * 0.4F;
         if (ShieldTracker.disablesShield(attacker)) {
            // No guessed disable sound: the server decides whether the shield broke (its sound/event plays it).
            return;
         } else if (ShieldFixesSettings.blockedSound) {
            attacker.playSound(SoundEvents.SHIELD_BLOCK.value(), 1.0F, pitch);
         }
         return;
      }

      // ShieldFixes: another player blocks your hit (after the raise delay) and you can't disable it → block sound.
      if (fixesActive() && target instanceof Player player && player != mc.player
         && isUsingShield(player, attacker.position(), true) && !ShieldTracker.disablesShield(attacker)) {
         playAt(player, SoundEvents.SHIELD_BLOCK.value());
      }
   }

   // --- Shield indicator (ShieldExtensions behaviour, own drawing) ----------------------------------------

   /**
    * The shield indicator under the crosshair (16x14 at (w/2-8, h/2-7+23)): outline while raising (filling up
    * when "show raise delay" is on), full while blocking, a "!" while your shield is disabled.
    * Call from the HUD render after the crosshair.
    */
   public static void renderHud(GuiGraphics g) {
      if (!extensionsActive()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || mc.options == null || mc.options.hideGui || !mc.options.getCameraType().isFirstPerson() || player.isSpectator()) {
         return;
      }

      int x = g.guiWidth() / 2 - 8;
      int y = g.guiHeight() / 2 - 7 + 23;
      int color = ShieldFixesSettings.indicatorColor;

      if (player.getCooldowns().isOnCooldown(Items.SHIELD.getDefaultInstance()) && showCooldown(player)) {
         ShieldIcon.drawDisabled(g, x, y, color);
         return;
      }

      ItemStack using = player.getUseItem();
      boolean raising = player.isUsingItem() && !using.isEmpty() && using.has(DataComponents.BLOCKS_ATTACKS);
      boolean blocking = player.isBlocking();
      if (!ShieldFixesSettings.crosshairIcon || !raising && !blocking) {
         return;
      }

      int ticks = Math.min(player.getTicksUsingItem(), RAISE_TICKS);
      if (blocking || !ShieldFixesSettings.showDelay || ticks >= RAISE_TICKS) {
         ShieldIcon.drawFull(g, x, y, color);
      } else {
         ShieldIcon.drawProgress(g, x, y, color, ticks / (float)RAISE_TICKS);
      }
   }

   private static boolean showCooldown(LocalPlayer player) {
      return switch (ShieldFixesSettings.cooldownMode) {
         case NEVER -> false;
         case OFFHAND -> player.getOffhandItem().is(Items.SHIELD);
         case ALWAYS -> true;
      };
   }
}
