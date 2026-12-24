package com.astra.compat;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

public final class Game {
   private Game() {
   }

   public static void cosmeticLightning(ClientLevel world, Vec3 pos) {
      LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(world, EntitySpawnReason.TRIGGERED);
      if (bolt != null) {
         bolt.snapTo(pos);
         bolt.setVisualOnly(true);
         world.addEntity(bolt);
      }
   }

   public static Identifier soundId(Holder<SoundEvent> sound) {
      return sound.value().location();
   }

   public static Identifier soundId(SoundEvent sound) {
      return sound.location();
   }

   public static void playSound(ClientLevel world, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
      world.playLocalSound(x, y, z, sound, SoundSource.PLAYERS, volume, pitch, false);
   }

   public static ParticleOptions dust(int rgb, float size) {
      return new DustParticleOptions(rgb, size);
   }

   public static void particle(ClientLevel world, ParticleOptions effect, double x, double y, double z, double vx, double vy, double vz) {
      world.addParticle(effect, x, y, z, vx, vy, vz);
   }

   public static boolean isCoolingDown(Player p, ItemStack stack) {
      return p.getCooldowns().isOnCooldown(stack);
   }

   public static float lungeCharge(Player p, float tickDelta) {
      ItemStack s = p.getMainHandItem();
      if (s.get(DataComponents.PIERCING_WEAPON) == null) {
         return -1.0F;
      }

      boolean lunge = false;

      for (Holder<Enchantment> e : s.getEnchantments().keySet()) {
         if (e.is(Enchantments.LUNGE)) {
            lunge = true;
         }
      }

      if (!lunge) {
         return -1.0F;
      }

      float needed = s.getOrDefault(DataComponents.MINIMUM_ATTACK_CHARGE, 0.0F);
      if (needed <= 0.0F) {
         needed = 1.0F;
      }

      return Math.min(1.0F, p.getAttackStrengthScale(tickDelta) / needed);
   }
}
