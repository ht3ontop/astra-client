package com.astra.studio.emote;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.BigPets;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.online.DiscordLink;
import com.astra.studio.online.OnlineCosmetics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.KeyMapping.Category;
import com.mojang.blaze3d.platform.InputConstants.Type;

public final class Seat {
   private static final int FIGHT = 160;
   private static final float WOLF = 7.6F;
   private static final float TIGER = 5.9F;
   private static final float DRAGON = 6.4F;
   private static final Map<UUID, Seat.State> STATES = new HashMap<>();
   private static KeyMapping key;
   public static int stillForTest;

   private Seat() {
   }

   public static void register(Category category) {
      key = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.astrax.ride", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
   }

   public static KeyMapping key() {
      return key;
   }

   public static boolean riding() {
      ModConfig c = ModConfig.get();
      return c.petRide && c.petRiding && DiscordLink.has(16) && bigPet() >= 0;
   }

   public static int throneAfter() {
      ModConfig c = ModConfig.get();
      return c.idleThrone && DiscordLink.has(16) ? Math.max(5, Math.min(60, c.idleThroneSeconds)) : 0;
   }

   public static boolean toggle() {
      ModConfig c = ModConfig.get();
      if (c.petRide && DiscordLink.has(16) && bigPet() >= 0) {
         c.petRiding = !c.petRiding;
         c.saveCosmeticsOnly();
         return true;
      } else {
         return false;
      }
   }

   private static int bigPet() {
      Cosmetics.Def a = Cosmetics.selected(Cosmetics.Slot.PET);
      if (a != null && BigPets.is(a.id())) {
         return 0;
      } else {
         Cosmetics.Def b = Cosmetics.selectedSecond();
         return b != null && BigPets.is(b.id()) ? 1 : -1;
      }
   }

   private static float hip(Cosmetics.Def pet) {
      String var2 = pet.id();

      float base = switch (var2) {
         case "vip_tiger" -> 5.9F;
         case "vip_drache" -> 6.4F;
         default -> 7.6F;
      };
      return (base + 12.0F) * Cosmetics.size(pet) - 12.0F + Cosmetics.height(pet);
   }

   public static void tick(Minecraft mc) {
      while (key != null && com.astra.KeyCombo.consumeClick(key)) {
         if (mc.screen == null) {
            toggle();
         }
      }

      if (mc.level == null || mc.player == null) {
         STATES.clear();
      } else if (!mc.isPaused()) {
         Set<UUID> seen = new HashSet<>();
         boolean allowed = AccessControl.isAllowed();
         if (mc.player.isCrouching() && riding()) {
            toggle();
         }

         if (allowed) {
            step(mc.player, riding(), throneAfter(), seen);
         }

         for (AbstractClientPlayer other : mc.level.players()) {
            if (allowed && other != mc.player && !other.isRemoved() && !(other.distanceToSqr(mc.player) > 9216.0)) {
               OnlineCosmetics.Remote look = OnlineCosmetics.look(other.getUUID());
               if (look != null && (look.vip().ride() || look.vip().throne() != 0 || STATES.containsKey(other.getUUID()))) {
                  Cosmetics.drawing = look;

                  try {
                     step(other, look.vip().ride(), look.vip().throne(), seen);
                  } finally {
                     Cosmetics.drawing = null;
                  }
               }
            }
         }

         STATES.keySet().retainAll(seen);
      }
   }

   private static void step(Player p, boolean ride, int throne, Set<UUID> seen) {
      Seat.State s = STATES.computeIfAbsent(p.getUUID(), k -> new Seat.State());
      if (s.who != p) {
         s.who = p;
         s.still = 0;
         s.x = p.getX();
         s.y = p.getY();
         s.z = p.getZ();
      }

      s.rideO = s.ride;
      s.throneO = s.throne;
      s.bobO = s.bob;
      double dx = p.getX() - s.x;
      double dy = p.getY() - s.y;
      double dz = p.getZ() - s.z;
      s.x = p.getX();
      s.y = p.getY();
      s.z = p.getZ();
      boolean swings = Emotes.swings(p);
      boolean free = p.isAlive()
         && !p.isPassenger()
         && !p.isSleeping()
         && !p.isFallFlying()
         && !p.isSwimming()
         && !p.isInWater()
         && !p.isInLava()
         && !p.isAutoSpinAttack()
         && !p.isSpectator()
         && !p.isInvisible()
         && !p.onClimbable()
         && !p.getAbilities().flying;
      if (swings || p.hurtTime > 0 || p.isUsingItem()) {
         s.fight = 160;
      } else if (s.fight > 0) {
         s.fight--;
      }

      int big = ride ? bigPet() : -1;
      boolean sits = big >= 0 && free && s.fight == 0 && !p.isCrouching();
      if (sits) {
         s.index = big;
         s.hip = hip(big == 0 ? Cosmetics.selected(Cosmetics.Slot.PET) : Cosmetics.selectedSecond());
      }

      s.ride = Math.max(0.0F, Math.min(1.0F, s.ride + (sits ? 0.12F : -0.2F)));
      double moved = Math.sqrt(dx * dx + dz * dz);
      s.bob = s.bob + (float)Math.min(1.2, moved * 3.4);
      boolean quiet = free && !swings && p.hurtTime == 0 && !p.isUsingItem() && !p.isCrouching() && p.onGround() && moved < 0.01 && Math.abs(dy) < 0.01;
      s.still = quiet ? s.still + 1 : 0;
      boolean onThrone = throne > 0 && s.ride <= 0.0F && Math.max(s.still, quiet ? stillForTest : 0) >= throne * 20;
      s.throne = Math.max(0.0F, Math.min(1.0F, s.throne + (onThrone ? 0.07F : -0.2F)));
      s.throneTicks = s.throne > 0.0F ? s.throneTicks + 1 : 0;
      if (ride || throne > 0 || s.ride > 0.0F || s.throne > 0.0F) {
         seen.add(p.getUUID());
      }
   }

   public static float mounted(Player p, int index) {
      Seat.State s = p != null && !STATES.isEmpty() ? STATES.get(p.getUUID()) : null;
      return s != null && s.index == index ? s.ride : 0.0F;
   }

   static Pose.Shot shot(LivingEntity e, float pt, float yaw, float pitch) {
      Seat.State s = !STATES.isEmpty() && e instanceof Player ? STATES.get(e.getUUID()) : null;
      if (s != null && AccessControl.isAllowed()) {
         float r = ease(Mth.lerp(pt, s.rideO, s.ride));
         if (r > 0.0F) {
            Pose p = new Pose();
            float bob = Mth.lerp(pt, s.bobO, s.bob);
            float go = Math.min(1.0F, (s.bob - s.bobO) * 3.0F);
            p.legR.set(34.0F, 0.0F, 33.0F);
            p.legL.set(34.0F, 0.0F, 33.0F);
            p.right.set(38.0F + 5.0F * Mth.sin(bob) * go, 14.0F, 6.0F);
            p.left.set(38.0F - 5.0F * Mth.sin(bob) * go, 14.0F, 6.0F);
            p.bend = 4.0F + 5.0F * go;
            p.nod = pitch - 4.0F - 5.0F * go;
            p.look = Math.max(-70.0F, Math.min(70.0F, yaw));
            p.free = 1.0F;
            p.hip = s.hip + 0.7F * Math.abs(Mth.sin(bob)) * go;
            return new Pose.Shot(p, r, -p.hip * 0.9375F / 16.0F, null);
         } else {
            float t = ease(Mth.lerp(pt, s.throneO, s.throne));
            return t <= 0.0F ? null : Emotes.shot(EmoteMoves.byId("v_throne"), (s.throneTicks + pt) / 20.0F, yaw, pitch, t, null);
         }
      } else {
         return null;
      }
   }

   static void eachThrone(float pt, Seat.Visitor v) {
      for (Entry<UUID, Seat.State> e : STATES.entrySet()) {
         Seat.State s = e.getValue();
         float w = ease(Mth.lerp(pt, s.throneO, s.throne));
         if (!(w <= 0.0F) && s.who != null && !s.who.isRemoved() && !Emotes.active(e.getKey())) {
            OnlineCosmetics.Remote look = s.who == Minecraft.getInstance().player ? null : OnlineCosmetics.of(e.getKey());
            v.see(s.who, (s.throneTicks + pt) / 20.0F, w, look == null ? ModConfig.get().idleThroneColor & 16777215 : look.vip().throneColor());
         }
      }
   }

   static boolean anyone() {
      return !STATES.isEmpty();
   }

   private static float ease(float x) {
      return x * x * (3.0F - 2.0F * x);
   }

   public static String stateForTest(UUID id) {
      Seat.State s = STATES.get(id);
      return s == null ? "-" : "reitet=" + s.ride + " thron=" + s.throne + " still=" + s.still + " kampf=" + s.fight;
   }

   private static final class State {
      float ride;
      float rideO;
      float throne;
      float throneO;
      int still;
      int fight;
      int throneTicks;
      int index;
      double x;
      double y;
      double z;
      float hip;
      float bob;
      float bobO;
      Player who;
   }

   @FunctionalInterface
   interface Visitor {
      void see(Player var1, float var2, float var3, int var4);
   }
}
