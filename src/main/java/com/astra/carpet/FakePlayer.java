package com.astra.carpet;

import com.astra.AstraClient;
import com.astra.mixin.CarpetLivingEntityAccessor;
import com.mojang.authlib.GameProfile;
import it.unimi.dsi.fastutil.doubles.DoubleDoubleImmutablePair;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Carpet PVP's fake player (EntityPlayerMPFake), for Astra's Minecraft versions: a player on the
 * integrated server that /player controls. It takes hits, knockback and shield stuns like Carpet PVP's
 * bots, respawns right where it was spawned, and never drops off for idling.
 * Carpet PVP: MIT, gnembon, TheobaldTheBird, HerobaneNair.
 */
public class FakePlayer extends ServerPlayer {
   private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(r -> {
      Thread t = new Thread(r, "Astra fake players");
      t.setDaemon(true);
      return t;
   });
   private static final Set<String> SPAWNING = new HashSet<>();
   public boolean isAShadow;
   public Vec3 spawnPos = Vec3.ZERO;
   public double spawnYaw;
   public double fakeFallDistance;
   /** Carpet PVP's bots get up again right away; Practice Bot's bots stay down (the round ends). */
   protected boolean respawnInPlace = true;

   /** False when it couldn't be spawned (no such player and offline players aren't allowed). */
   public static boolean createFake(String username, MinecraftServer server, Vec3 pos, double yaw, double pitch, ResourceKey<Level> dimensionId, GameType gamemode, boolean flying) {
      ServerLevel worldIn = server.getLevel(dimensionId);
      // The cache stores offline names in lower case; keep the name as it was typed then.
      GameProfile known = server.services().nameToIdCache().get(username)
         .map(n -> new GameProfile(n.id(), n.name().equals(username.toLowerCase(java.util.Locale.ROOT)) ? username : n.name())).orElse(null);
      if (known == null) {
         if (!CarpetRules.allowSpawningOfflinePlayers) {
            return false;
         }

         known = new GameProfile(UUIDUtil.createOfflinePlayerUUID(username), username);
      }

      GameProfile finalGP = known;
      String name = known.name();
      SPAWNING.add(name);
      // The skin: looked up online in the background, the player appears when that's done.
      fetchGameProfile(server, name).whenCompleteAsync((p, t) -> {
         SPAWNING.remove(name);
         if (t != null) {
            return;
         }

         GameProfile current = p.isPresent() ? p.get() : finalGP;
         FakePlayer instance = new FakePlayer(server, worldIn, current, ClientInformation.createDefault(), false);
         place(server, worldIn, instance, current, pos, (float)yaw, (float)pitch, gamemode);
      }, server);
      return true;
   }

   private static CompletableFuture<Optional<GameProfile>> fetchGameProfile(MinecraftServer server, String name) {
      return CompletableFuture.supplyAsync(() -> {
         try {
            return server.services().profileResolver().fetchByName(name);
         } catch (Exception e) {
            return Optional.<GameProfile>empty();
         }
      }, EXECUTOR);
   }

   /** Puts a fake player into the world (also used by Practice Bot for its bots). */
   public static <T extends FakePlayer> T place(MinecraftServer server, ServerLevel world, T instance, GameProfile profile, Vec3 pos, float yaw, float pitch, GameType gamemode) {
      try {
         instance.snapTo(pos.x, pos.y, pos.z, yaw, pitch);
         server.getPlayerList().placeNewPlayer(new FakeConnection(), instance, CommonListenerCookie.createInitial(profile, false));
         // Without a client it would stay unhurtable ("still loading") forever.
         ((com.astra.mixin.ServerGamePacketListenerInvoker)instance.connection).astra$markClientLoaded();
         instance.teleportTo(world, pos.x, pos.y, pos.z, Set.of(), yaw, pitch, true);
         instance.setHealth(20.0F);
         instance.unsetRemoved();
         instance.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(0.6F);
         instance.setGameMode(gamemode);
         instance.spawnPos = pos;
         instance.spawnYaw = yaw;
         server.getPlayerList().broadcastAll(new ClientboundRotateHeadPacket(instance, (byte)(instance.yHeadRot * 256.0F / 360.0F)), world.dimension());
         server.getPlayerList().broadcastAll(ClientboundEntityPositionSyncPacket.of(instance), world.dimension());
         // Show all model layers (incl. capes).
         instance.getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte)0x7F);
         instance.getAbilities().mayfly = gamemode.isCreative() || gamemode == GameType.SPECTATOR;
         instance.getAbilities().flying = gamemode.isCreative() || gamemode == GameType.SPECTATOR;
         instance.onUpdateAbilities();
         server.execute(() -> {
            instance.setOnGround(false);
            instance.setDeltaMovement(0.0, instance.getDeltaMovement().y, 0.0);
         });
         return instance;
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't spawn fake player {}", profile.name(), e);
         return null;
      }
   }

   public static FakePlayer respawnFake(MinecraftServer server, ServerLevel level, GameProfile profile, ClientInformation cli) {
      return new FakePlayer(server, level, profile, cli, false);
   }

   public static boolean isSpawningPlayer(String username) {
      return SPAWNING.contains(username);
   }

   protected FakePlayer(MinecraftServer server, ServerLevel worldIn, GameProfile profile, ClientInformation cli, boolean shadow) {
      super(server, worldIn, profile, cli);
      this.isAShadow = shadow;
   }

   @Override
   public void onEquipItem(EquipmentSlot slot, ItemStack previous, ItemStack stack) {
      if (!this.isUsingItem()) {
         super.onEquipItem(slot, previous, stack);
      }
   }

   @Override
   public void kill(ServerLevel level) {
      this.kill(Component.literal("Killed"));
      DamageSource dmgSource = level.damageSources().fellOutOfWorld();
      this.die(dmgSource);
   }

   public void kill(Component reason) {
      this.shakeOff();
      if (reason.getContents() instanceof TranslatableContents text && text.getKey().equals("multiplayer.disconnect.duplicate_login")) {
         this.connection.onDisconnect(new DisconnectionDetails(reason));
      }
   }

   public void fakePlayerDisconnect(Component reason) {
      MinecraftServer server = this.level().getServer();
      server.schedule(new TickTask(server.getTickCount(), () -> this.connection.onDisconnect(new DisconnectionDetails(reason))));
   }

   @Override
   public void tick() {
      if (this.level().getServer().getTickCount() % 10 == 0) {
         this.connection.resetPosition();
         this.level().getChunkSource().move(this);
      }

      try {
         super.tick();
         this.doTick();
      } catch (NullPointerException ignored) {
      }
   }

   private void shakeOff() {
      if (this.getVehicle() instanceof Player) {
         this.stopRiding();
      }

      for (Entity passenger : this.getIndirectPassengers()) {
         if (passenger instanceof Player) {
            passenger.stopRiding();
         }
      }
   }

   /** Carpet PVP's bots get up again right away, where they were spawned. */
   @Override
   public void die(DamageSource cause) {
      this.shakeOff();
      super.die(cause);
      if (!this.respawnInPlace) {
         return;
      }

      this.kill(this.getCombatTracker().getDeathMessage());
      this.setHealth(20.0F);
      this.foodData = new FoodData();
      this.giveExperienceLevels(-(this.experienceLevel + 1));
      this.teleportTo(this.spawnPos.x, this.spawnPos.y, this.spawnPos.z);
      MinecraftServer server = this.level().getServer();
      EXECUTOR.schedule(() -> server.execute(() -> this.setDeltaMovement(0.0, 0.0, 0.0)), 1L, TimeUnit.MILLISECONDS);
   }

   @Override
   public String getIpAddress() {
      return "127.0.0.1";
   }

   @Override
   public boolean allowsListing() {
      return CarpetRules.allowListingFakePlayers;
   }

   /** The server moves vehicles a fake player rides (nobody's client does). */
   @Override
   public boolean isClientAuthoritative() {
      return false;
   }

   @Override
   public ServerPlayer teleport(TeleportTransition transition) {
      super.teleport(transition);
      if (this.wonGame) {
         this.connection.handleClientCommand(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
      }

      // If that respawned it, *this* has been replaced; the new one sits on our connection.
      if (this.connection.player.isChangingDimension()) {
         this.connection.player.hasChangedDimension();
      }

      return this.connection.player;
   }

   @Override
   public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
      return super.isInvulnerableTo(level, source) || this.isChangingDimension() && !source.is(DamageTypes.ENDER_PEARL) || !this.connection.hasClientLoaded();
   }

   /**
    * LivingEntity.hurtServer with Carpet PVP's changes: no knockback through a shield, no hurt sound when
    * a shield stun lands, snowballs / eggs / pearls do nothing.
    */
   @Override
   public boolean hurtServer(ServerLevel level, DamageSource source, float f) {
      if (this.gameMode.getGameModeForPlayer() == GameType.CREATIVE || this.gameMode.getGameModeForPlayer() == GameType.SPECTATOR) {
         return false;
      }

      if (source.getDirectEntity() instanceof ThrowableItemProjectile) {
         return false;
      }

      if (this.isInvulnerableTo(level, source)) {
         return false;
      } else if (this.isDeadOrDying()) {
         return false;
      } else if (source.is(DamageTypeTags.IS_FIRE) && this.hasEffect(MobEffects.FIRE_RESISTANCE)) {
         return false;
      }

      CarpetLivingEntityAccessor self = (CarpetLivingEntityAccessor)this;
      if (this.isSleeping()) {
         this.stopSleeping();
      }

      this.noActionTime = 0;
      if (f < 0.0F) {
         f = 0.0F;
      }

      float g = f;
      ItemStack using = this.getUseItem();
      float h = this.applyItemBlocking(level, source, f);
      f -= h;
      boolean blocked = h > 0.0F;
      //#if MC >= 26.1
      //$$ if (source.is(DamageTypeTags.IS_FREEZING) && this.is(EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES)) {
      //#else
      if (source.is(DamageTypeTags.IS_FREEZING) && this.getType().is(EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES)) {
      //#endif
         f *= 5.0F;
      }

      if (source.is(DamageTypeTags.DAMAGES_HELMET) && !this.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
         this.hurtHelmet(source, f);
         f *= 0.75F;
      }

      if (Float.isNaN(f) || Float.isInfinite(f)) {
         f = Float.MAX_VALUE;
      }

      boolean fresh = true;
      if (this.invulnerableTime > 10.0F && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
         if (f <= this.lastHurt) {
            return false;
         }

         this.actuallyHurt(level, source, f - this.lastHurt);
         this.lastHurt = f;
         fresh = false;
      } else {
         this.lastHurt = f;
         this.invulnerableTime = 20;
         this.actuallyHurt(level, source, f);
         this.hurtDuration = 10;
         this.hurtTime = this.hurtDuration;
      }

      this.resolveMobResponsibleForDamage(source);
      this.resolvePlayerResponsibleForDamage(source);
      if (fresh) {
         BlocksAttacks blocks = using.get(DataComponents.BLOCKS_ATTACKS);
         if (blocked && blocks != null) {
            blocks.onBlocked(level, this);
         } else {
            level.broadcastDamageEvent(this, source);
         }

         if (!source.is(DamageTypeTags.NO_IMPACT) && (!blocked || f > 0.0F)) {
            this.markHurt();
         }

         //#if MC >= 26.1
         //$$ // Carpet PVP: knockback only when the hit wasn't blocked.
         //$$ if (!source.is(DamageTypeTags.NO_KNOCKBACK) && !blocked) {
         //$$    this.dealDefaultKnockback(source, f, false);
         //$$ }
         //#else
         if (!source.is(DamageTypeTags.NO_KNOCKBACK)) {
            double d = 0.0;
            double e = 0.0;
            if (source.getDirectEntity() instanceof Projectile projectile) {
               DoubleDoubleImmutablePair dir = projectile.calculateHorizontalHurtKnockbackDirection(this, source);
               d = -dir.leftDouble();
               e = -dir.rightDouble();
            } else if (source.getSourcePosition() != null) {
               d = source.getSourcePosition().x() - this.getX();
               e = source.getSourcePosition().z() - this.getZ();
            }

            // Carpet PVP: knockback only when the hit wasn't blocked.
            if (!blocked) {
               this.knockback(0.4F, d, e);
               this.indicateDamage(d, e);
            }
         }
         //#endif
      }

      if (this.isDeadOrDying()) {
         if (!self.astra$checkTotemDeathProtection(source)) {
            if (fresh) {
               this.makeSound(this.getDeathSound());
               self.astra$playSecondaryHurtSound(source);
            }

            this.die(source);
         }
      } else if (fresh && (!CarpetRules.shieldStunning || !blocked)) {
         this.playHurtSound(source);
         self.astra$playSecondaryHurtSound(source);
      }

      boolean hurt = !blocked || f > 0.0F;
      if (hurt) {
         self.astra$setLastDamageSource(source);
         self.astra$setLastDamageStamp(this.level().getGameTime());
         for (MobEffectInstance effect : this.getActiveEffects()) {
            effect.onMobHurt(level, this, source, f);
         }
      }

      CriteriaTriggers.ENTITY_HURT_PLAYER.trigger(this, source, g, f, blocked);
      if (h > 0.0F && h < 3.4028235E37F) {
         this.awardStat(Stats.DAMAGE_BLOCKED_BY_SHIELD, Math.round(h * 10.0F));
      }

      if (source.getEntity() instanceof ServerPlayer attacker) {
         CriteriaTriggers.PLAYER_HURT_ENTITY.trigger(attacker, this, source, g, f, blocked);
      }

      return hurt;
   }

   /** Shield disabled by an axe: Carpet PVP's own handling (vanilla's would knock it back wrongly). */
   @Override
   //#if MC >= 26.3
   //$$ protected void blockUsingItem(ServerLevel level, LivingEntity attacker, DamageSource source, float damage, boolean flag) {
   //#elseif MC >= 26.1
   //$$ protected void blockUsingItem(ServerLevel level, LivingEntity attacker, DamageSource source, float damage) {
   //#else
   protected void blockUsingItem(ServerLevel level, LivingEntity attacker) {
   //#endif
      ItemStack itemStack = this.getItemBlockingWith();
      BlocksAttacks blocks = itemStack != null ? itemStack.get(DataComponents.BLOCKS_ATTACKS) : null;
      float f = attacker.getSecondsToDisableBlocking();
      if (f > 0.0F && blocks != null) {
         blocks.disable(level, this, f, itemStack);
         this.invulnerableTime = 20;
         if (CarpetRules.shieldStunning) {
            MinecraftServer server = level.getServer();
            EXECUTOR.schedule(() -> server.execute(() -> this.invulnerableTime = 0), 1L, TimeUnit.MILLISECONDS);
         }
      }
   }
}
