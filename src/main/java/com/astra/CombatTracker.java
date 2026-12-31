package com.astra;

import com.astra.compat.Game;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.FireworkExplosion.Shape;
import net.minecraft.world.phys.Vec3;

public final class CombatTracker {
   private static final Map<UUID, Integer> POPS = new HashMap<>();
   /** Entities you hit lately (id -> game time), so quick kills on several players in a row all count. */
   private static final Map<Integer, Long> HITS = new HashMap<>();
   private static long lastCrystalHitTime = -1000L;

   private CombatTracker() {
   }

   /** For the game test. */
   public static void popsForTest(UUID player, int pops) {
      POPS.put(player, pops);
   }

   /** Everyone who popped, for the HUD list. */
   public static Map<UUID, Integer> allPops() {
      return java.util.Collections.unmodifiableMap(POPS);
   }

   /** The player you hit last and when (game time), for the Totem Pop Counter HUD panel. */
   private static UUID lastTarget;
   private static long lastTargetTime = -100000L;

   /** The player you hit within the last 30 seconds, or null. */
   public static UUID lastTarget() {
      Minecraft mc = Minecraft.getInstance();
      if (lastTarget == null || mc.level == null || mc.level.getGameTime() - lastTargetTime > 600L || mc.level.getGameTime() < lastTargetTime) {
         return null;
      }

      return lastTarget;
   }

   public static int pops(UUID player) {
      return player == null ? 0 : POPS.getOrDefault(player, 0);
   }

   private static final net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId RESET_TOAST = new net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId(2500L);

   public static void resetPops() {
      int players = POPS.size();
      int total = POPS.values().stream().mapToInt(Integer::intValue).sum();
      POPS.clear();
      // A toast at the top right; pressing again updates it instead of stacking more.
      Social.toastOnce(RESET_TOAST, "Pop counter reset", total == 0 ? "No pops were counted" : total + " pop" + (total == 1 ? "" : "s") + " from " + players + " player" + (players == 1 ? "" : "s") + " cleared");
   }

   public static void onStatus(Entity e, byte status) {
      if (e != null) {
         Minecraft mc = Minecraft.getInstance();
         if (status == 35 && e instanceof Player p && Effects.popChams && (p != mc.player || Effects.popChamsSelf)) {
            popChams(p);
         }

         if (status == 35 && e instanceof Player popper) {
            InvSee.onPop(popper);
         }

         if (status == 35 && e instanceof Player p && Effects.popCounter) {
            POPS.merge(p.getUUID(), 1, Integer::sum);
         } else if (status == 3 && e instanceof Player p) {
            POPS.remove(p.getUUID());
            if (p != mc.player && mc.level != null && killedByYou(p, mc.level.getGameTime()) && once(p.getName().getString())) {
               killEffect(p);
               AutoText.onKill();
            }
         }
      }
   }

   /** The pop chams ghost where this player is (also used by the preview). */
   static void popChams(Player p) {
      PopChams.capture(p);
   }

   private static boolean killedByYou(Player p, long now) {
      Long hit = HITS.remove(p.getId());
      if (hit != null && now - hit <= 100L) {
         return true;
      }

      Minecraft mc = Minecraft.getInstance();
      long dc = now - lastCrystalHitTime;
      return dc >= 0L && dc <= 40L && mc.player != null && p.distanceToSqr(mc.player) < 256.0;
   }

   public static void onAttack(Entity target) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (target instanceof EndCrystal) {
            lastCrystalHitTime = mc.level.getGameTime();
         } else {
            long now = mc.level.getGameTime();
            HITS.put(target.getId(), now);
            if (target instanceof Player hitPlayer) {
               lastTarget = hitPlayer.getUUID();
               lastTargetTime = now;
            }
            if (HITS.size() > 16) {
               HITS.values().removeIf(t -> now - t > 100L);
            }
         }
      }
   }

   /** Victim name -> when their kill effect last played (a kill can be seen twice: death event and chat line). */
   private static final Map<String, Long> DONE = new HashMap<>();

   private static boolean once(String name) {
      long now = System.currentTimeMillis();
      DONE.values().removeIf(t -> now - t > 2500L);
      return DONE.putIfAbsent(name, now) == null;
   }

   /**
    * Your kill seen another way than a death event (health 0, or a server's own kill line in chat - duel servers like
    * DuelPrac don't let players really die): the kill effect / sound play there once. at = where they were.
    */
   public static void externalKill(String name, Vec3 at, float height) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || at == null || name == null || !once(name)) {
         return;
      }

      Effects.KillEffect k = Effects.killEffect;
      KillSounds.onKill();
      AutoText.onKill();
      if (k != Effects.KillEffect.OFF) {
         if (k == Effects.KillEffect.LIGHTNING || k == Effects.KillEffect.BOTH) {
            Game.cosmeticLightning(mc.level, at);
         }

         if (k == Effects.KillEffect.FIREWORK || k == Effects.KillEffect.BOTH) {
            FireworkExplosion burst = new FireworkExplosion(Shape.LARGE_BALL, IntList.of(Effects.killColor), IntList.of(16777215), true, true);
            mc.level.createFireworks(at.x, at.y + 1.5, at.z, 0.0, 0.0, 0.0, List.of(burst));
         }

         KillEffects.play(mc.level, k, at, height, 0.0F);
      }

      try {
         com.astra.studio.fun.Killstreak.onExternalKill(name, at, height);
      } catch (RuntimeException e) {
         AstraClient.LOGGER.warn("Kill effect (studio): {}", e.toString());
      }
   }

   /** The chosen kill effect on that player (also used by the preview). */
   static void killEffect(Player p) {
      Effects.KillEffect k = Effects.killEffect;
      Minecraft mc = Minecraft.getInstance();
      KillSounds.onKill();
      if (p.getId() != -424242) {
         // Silver Moment: only on a real kill of yours, never on the effect preview's stand-in.
         SilverMoment.trigger(p.position());
      }

      if (k != Effects.KillEffect.OFF && mc.level != null) {
         Vec3 pos = new Vec3(p.getX(), p.getY(), p.getZ());
         if (k == Effects.KillEffect.LIGHTNING || k == Effects.KillEffect.BOTH) {
            Game.cosmeticLightning(mc.level, pos);
         }

         if (k == Effects.KillEffect.FIREWORK || k == Effects.KillEffect.BOTH) {
            int c = Effects.killColor;
            FireworkExplosion burst = new FireworkExplosion(Shape.LARGE_BALL, IntList.of(c), IntList.of(16777215), true, true);
            mc.level.createFireworks(pos.x, pos.y + 1.5, pos.z, 0.0, 0.0, 0.0, List.of(burst));
         }

         KillEffects.play(mc.level, k, pos, p.getBbHeight(), p.yBodyRot);
      }
   }

   public static void onSound(Holder<SoundEvent> sound, double x, double y, double z) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Identifier id = Game.soundId(sound);
         boolean heavy = id.equals(Game.soundId(SoundEvents.MACE_SMASH_GROUND_HEAVY));
         boolean ground = heavy || id.equals(Game.soundId(SoundEvents.MACE_SMASH_GROUND));
         if (ground || id.equals(Game.soundId(SoundEvents.MACE_SMASH_AIR))) {
            StunSlamStreak.onSmashSound(x, y, z);
         }

         if (ground && !StunSlamStreak.replacesMace()) {
            maceSmash(x, y, z, heavy);
         }
      }
   }

   /** The mace smash ring (and the heavy boom) where a smash landed. */
   static void maceSmash(double x, double y, double z, boolean heavy) {
      Minecraft mc = Minecraft.getInstance();
      Vec3 at = new Vec3(x, Math.floor(y + 0.01), z);
      if (Effects.maceRing) {
         if (Effects.maceStyle == 0) {
            WorldFx.add(heavy ? "mace_heavy" : "mace", at, heavy ? 1.1F : 0.8F, Effects.maceColor, 0.0F);
         } else {
            // The other styles: height 1 = heavy smash.
            String kind = "mace_" + Effects.MACE_STYLES[Effects.maceStyle].toLowerCase(java.util.Locale.ROOT);
            WorldFx.add(kind, at, Effects.maceStyle == 11 ? 2.0F : (heavy ? 1.3F : 1.0F) * (Effects.maceStyle == 3 ? 1.2F : 1.0F), Effects.maceColor, heavy ? 1.0F : 0.0F, heavy ? 38 + (int)(Math.random() * 24) : 9 + (int)(Math.random() * 16));
            if (mc.level != null) {
               switch (Effects.maceStyle) {
                  case 1 -> {
                     Game.playSound(mc.level, x, y, z, SoundEvents.GLASS_BREAK, 0.6F, 1.6F);
                     for (int i = 0; i < 20; i++) {
                        mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.SNOWFLAKE, true, true, x, y + 0.2, z, (Math.random() - 0.5) * 0.6, Math.random() * 0.3, (Math.random() - 0.5) * 0.6);
                     }
                  }
                  case 2 -> Game.playSound(mc.level, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.25F, 1.6F);
                  case 3 -> Game.playSound(mc.level, x, y, z, SoundEvents.PORTAL_TRIGGER, 0.35F, 1.9F);
                  case 4 -> {
                     Game.playSound(mc.level, x, y, z, SoundEvents.LAVA_POP, 1.0F, 0.8F);
                     for (int i = 0; i < 12; i++) {
                        mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.LAVA, true, true, x, y + 0.1, z, 0, 0, 0);
                     }
                  }
                  case 5 -> Game.playSound(mc.level, x, y, z, SoundEvents.GRAVEL_BREAK, 1.0F, 0.6F);
                  case 6 -> Game.playSound(mc.level, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.4F, 1.8F);
                  case 7 -> Game.playSound(mc.level, x, y, z, SoundEvents.BEACON_POWER_SELECT, 0.8F, 1.4F);
                  case 8 -> Game.playSound(mc.level, x, y, z, SoundEvents.GLASS_BREAK, 0.9F, 1.0F);
                  case 9 -> Game.playSound(mc.level, x, y, z, SoundEvents.FIRECHARGE_USE, 1.0F, 0.6F);
                  case 10 -> Game.playSound(mc.level, x, y, z, SoundEvents.PLAYER_ATTACK_STRONG, 0.8F, 1.2F);
                  case 11 -> {
                     Game.playSound(mc.level, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.5F);
                     Game.playSound(mc.level, x, y, z, SoundEvents.BELL_RESONATE, 0.35F, 1.6F);
                  }
                  default -> {
                  }
               }
            }
         }
      }

      if (heavy && Effects.maceBoom && mc.level != null) {
         WorldFx.add("boom", at, 1.2F, Effects.maceColor, 0.0F);
         Game.playSound(mc.level, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), 0.7F, 1.6F);
         Game.playSound(mc.level, x, y, z, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2F, 0.7F);
      }
   }

   public static void tick(Minecraft mc) {
      if (mc.level == null) {
         WorldFx.clear();
         PopChams.clear();
      }
   }

   public static void clear() {
      POPS.clear();
      WorldFx.clear();
      PopChams.clear();
      HITS.clear();
      lastCrystalHitTime = -1000L;
   }
}
