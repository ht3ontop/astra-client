package com.astra.carpet;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Carpet PVP's EntityPlayerActionPack: what /player makes a player do every tick (use, attack, jump,
 * drop, swap hands, swing, move, look), with Carpet PVP's fall-distance tracking for crits.
 * Carpet PVP: MIT, gnembon, TheobaldTheBird, HerobaneNair.
 */
public class ActionPack {
   private final ServerPlayer player;
   private final Map<ActionType, Action> actions = new EnumMap<>(ActionType.class);
   private BlockPos currentBlock;
   private int blockHitDelay;
   private boolean isHittingBlock;
   private float curBlockDamageMP;
   private boolean sneaking;
   private boolean sprinting;
   private float forward;
   private float strafing;
   private int itemUseCooldown;
   private double fakeFallDistance;
   private double lastY;

   public ActionPack(ServerPlayer playerIn) {
      this.player = playerIn;
      this.lastY = this.player.getY();
      this.stopAll();
   }

   static ActionPack of(ServerPlayer player) {
      return ((ActionPackHolder)player).astra$getActionPack();
   }

   public void copyFrom(ActionPack other) {
      this.actions.putAll(other.actions);
      this.currentBlock = other.currentBlock;
      this.blockHitDelay = other.blockHitDelay;
      this.isHittingBlock = other.isHittingBlock;
      this.curBlockDamageMP = other.curBlockDamageMP;
      this.sneaking = other.sneaking;
      this.sprinting = other.sprinting;
      this.forward = other.forward;
      this.strafing = other.strafing;
      this.itemUseCooldown = other.itemUseCooldown;
   }

   public ActionPack start(ActionType type, Action action) {
      if (action.isContinuous) {
         Action current = this.actions.get(type);
         if (current != null) {
            return this;
         }
      }

      Action previous = this.actions.remove(type);
      if (previous != null) {
         type.stop(this.player, previous);
      }

      if (action != null) {
         this.actions.put(type, action);
         type.start(this.player, action);
      }

      return this;
   }

   public ActionPack stopSwing() {
      Action swing = this.actions.remove(ActionType.SWING);
      if (swing != null) {
         ActionType.SWING.stop(this.player, swing);
      }

      return this;
   }

   public ActionPack stopUse() {
      Action use = this.actions.remove(ActionType.USE);
      if (use != null) {
         ActionType.USE.stop(this.player, use);
      }

      this.itemUseCooldown = 0;
      this.player.releaseUsingItem();
      return this;
   }

   public ActionPack setSneaking(boolean doSneak) {
      this.sneaking = doSneak;
      this.player.setShiftKeyDown(doSneak);
      return this;
   }

   public ActionPack setSprinting(boolean doSprint) {
      this.sprinting = doSprint;
      this.player.setSprinting(doSprint);
      return this;
   }

   public ActionPack setForward(float value) {
      this.forward = value;
      return this;
   }

   public ActionPack setStrafing(float value) {
      this.strafing = value;
      return this;
   }

   public ActionPack look(Direction direction) {
      return switch (direction) {
         case NORTH -> this.look(180.0F, 0.0F);
         case SOUTH -> this.look(0.0F, 0.0F);
         case EAST -> this.look(-90.0F, 0.0F);
         case WEST -> this.look(90.0F, 0.0F);
         case UP -> this.look(this.player.getYRot(), -90.0F);
         case DOWN -> this.look(this.player.getYRot(), 90.0F);
      };
   }

   public ActionPack look(Vec2 rotation) {
      return this.look(rotation.x, rotation.y);
   }

   public ActionPack look(float yaw, float pitch) {
      this.player.setYRot(yaw % 360.0F);
      this.player.setXRot(Mth.clamp(pitch, -90.0F, 90.0F));
      return this;
   }

   public ActionPack lookAt(Vec3 position) {
      this.player.lookAt(EntityAnchorArgument.Anchor.EYES, position);
      return this;
   }

   public ActionPack turn(float yaw, float pitch) {
      return this.look(this.player.getYRot() + yaw, this.player.getXRot() + pitch);
   }

   public ActionPack turn(Vec2 rotation) {
      return this.turn(rotation.x, rotation.y);
   }

   public ActionPack stopMovement() {
      this.setSneaking(false);
      this.setSprinting(false);
      this.forward = 0.0F;
      this.strafing = 0.0F;
      return this;
   }

   public ActionPack stopAll() {
      for (ActionType type : this.actions.keySet()) {
         type.stop(this.player, this.actions.get(type));
      }

      this.actions.clear();
      return this.stopMovement();
   }

   public ActionPack mount(boolean onlyRideables) {
      List<Entity> entities = onlyRideables
         ? this.player.level().getEntities(this.player, this.player.getBoundingBox().inflate(3.0, 1.0, 3.0), e -> e instanceof AbstractMinecart || e instanceof AbstractBoat || e instanceof AbstractHorse)
         : this.player.level().getEntities(this.player, this.player.getBoundingBox().inflate(3.0, 1.0, 3.0));
      if (entities.isEmpty()) {
         return this;
      }

      Entity closest = null;
      double distance = Double.POSITIVE_INFINITY;
      Entity currentVehicle = this.player.getVehicle();
      for (Entity e : entities) {
         if (e == this.player || currentVehicle == e) {
            continue;
         }

         double dd = this.player.distanceToSqr(e);
         if (dd < distance) {
            distance = dd;
            closest = e;
         }
      }

      if (closest == null) {
         return this;
      }

      if (closest instanceof AbstractHorse horse && onlyRideables) {
         horse.mobInteract(this.player, InteractionHand.MAIN_HAND);
      } else {
         this.player.startRiding(closest, true, true);
      }

      return this;
   }

   public ActionPack dismount() {
      this.player.stopRiding();
      return this;
   }

   public void onUpdate() {
      // Carpet PVP: the fall distance a client would have (crits need it), also while gliding.
      double y = this.player.getY();
      double dy = y - this.lastY;
      if (this.player.onGround() || this.player.isInWater() || this.player.onClimbable() || this.player.isPassenger()) {
         this.fakeFallDistance = 0.0;
      } else if (this.player.isFallFlying()) {
         Vec3 motion = this.player.getDeltaMovement();
         Vec3 look = this.player.getLookAngle();
         float f = this.player.getXRot() * (float)(Math.PI / 180.0);
         double d = Math.sqrt(look.x * look.x + look.z * look.z);
         double e = motion.horizontalDistance();
         double g = this.player.getGravity();
         double h = Mth.square(Math.cos(f));
         double predictedY = motion.y + g * (-1.0 + h * 0.75);
         if (predictedY < 0.0 && d > 0.0) {
            predictedY += predictedY * -0.1 * h;
         }

         if (f < 0.0F && d > 0.0) {
            predictedY += e * -Mth.sin(f) * 0.04 * 3.2;
         }

         if (predictedY < 0.0) {
            this.fakeFallDistance += -predictedY;
         } else {
            this.fakeFallDistance = Math.max(0.0, this.fakeFallDistance - predictedY);
         }
      } else if (dy < 0.0) {
         this.fakeFallDistance += -dy;
      } else {
         this.fakeFallDistance = 0.0;
      }

      this.lastY = y;
      if (this.player instanceof FakePlayer) {
         this.player.fallDistance = this.fakeFallDistance;
      }

      Map<ActionType, Boolean> actionAttempts = new HashMap<>();
      this.actions.values().removeIf(ex -> ex.done);
      for (Map.Entry<ActionType, Action> ex : this.actions.entrySet()) {
         ActionType type = ex.getKey();
         Action action = ex.getValue();
         // Skipping attack if use was successful.
         if (!actionAttempts.getOrDefault(ActionType.USE, false) || type != ActionType.ATTACK) {
            Boolean actionStatus = action.tick(this, type);
            if (actionStatus != null) {
               actionAttempts.put(type, actionStatus);
            }
         }

         // Optionally retrying use after successful attack and unsuccessful use.
         if (type == ActionType.ATTACK && actionAttempts.getOrDefault(ActionType.ATTACK, false) && !actionAttempts.getOrDefault(ActionType.USE, true)) {
            Action using = this.actions.get(ActionType.USE);
            if (using != null) {
               using.retry(this, ActionType.USE);
            }
         }
      }

      float vel = this.sneaking ? 0.3F : 1.0F;
      vel *= this.player.isUsingItem() ? 0.2F : 1.0F;
      // The != 0 checks let real players steer minecarts; fakes stop right away.
      if (this.forward != 0.0F || this.player instanceof FakePlayer) {
         this.player.zza = this.forward * vel;
      }

      if (this.strafing != 0.0F || this.player instanceof FakePlayer) {
         this.player.xxa = this.strafing * vel;
      }
   }

   static HitResult getTarget(ServerPlayer player) {
      double blockReach = player.gameMode.isCreative() ? 5.0 : 4.5;
      double entityReach = player.gameMode.isCreative() ? 5.0 : 3.0;
      HitResult hit = Tracer.rayTrace(player, 1.0F, blockReach, false);
      return hit.getType() == HitResult.Type.BLOCK ? hit : Tracer.rayTrace(player, 1.0F, entityReach, false);
   }

   private void dropItemFromSlot(int slot, boolean dropAll) {
      Inventory inv = this.player.getInventory();
      if (!inv.getItem(slot).isEmpty()) {
         this.player.drop(inv.removeItem(slot, dropAll ? inv.getItem(slot).getCount() : 1), false, true);
      }
   }

   public void drop(int selectedSlot, boolean dropAll) {
      Inventory inv = this.player.getInventory();
      if (selectedSlot == -2) {
         for (int i = inv.getContainerSize(); i >= 0; i--) {
            this.dropItemFromSlot(i, dropAll);
         }
      } else {
         this.dropItemFromSlot(selectedSlot == -1 ? inv.getSelectedSlot() : selectedSlot, dropAll);
      }
   }

   public void setSlot(int slot) {
      this.player.getInventory().setSelectedSlot(slot - 1);
      this.player.connection.send(new ClientboundSetHeldSlotPacket(slot - 1));
   }

   public static class Action {
      public boolean done = false;
      public final int limit;
      public final int interval;
      public final int offset;
      public final InteractionHand hand;
      private int count;
      private int next;
      private final boolean isContinuous;

      private Action(int limit, int interval, int offset, boolean continuous, InteractionHand hand) {
         this.limit = limit;
         this.interval = interval;
         this.offset = offset;
         this.hand = hand;
         this.next = interval + offset;
         this.isContinuous = continuous;
      }

      public static Action once() {
         return new Action(1, 1, 0, false, null);
      }

      public static Action continuous() {
         return new Action(-1, 1, 0, true, null);
      }

      public static Action interval(int interval) {
         return new Action(-1, interval, 0, false, null);
      }

      public static Action interval(int interval, int offset) {
         return new Action(-1, interval, offset, false, null);
      }

      Boolean tick(ActionPack actionPack, ActionType type) {
         this.next--;
         Boolean cancel = null;
         if (this.next <= 0) {
            // Actions run at 20 tps: clear the state mid-tick so the entity can process it (bows).
            if (this.interval == 1 && !this.isContinuous && (!type.preventSpectator || !actionPack.player.isSpectator())) {
               type.inactiveTick(actionPack.player, this);
            }

            if (!type.preventSpectator || !actionPack.player.isSpectator()) {
               cancel = type.execute(actionPack.player, this);
            }

            this.count++;
            if (this.count == this.limit) {
               type.stop(actionPack.player, null);
               this.done = true;
               return cancel;
            }

            this.next = this.interval;
         } else if (!type.preventSpectator || !actionPack.player.isSpectator()) {
            type.inactiveTick(actionPack.player, this);
         }

         return cancel;
      }

      void retry(ActionPack actionPack, ActionType type) {
         if (!type.preventSpectator || !actionPack.player.isSpectator()) {
            type.execute(actionPack.player, this);
         }

         this.count++;
         if (this.count == this.limit) {
            type.stop(actionPack.player, null);
            this.done = true;
         }
      }
   }

   public enum ActionType {
      USE(true) {
         @Override
         boolean execute(ServerPlayer player, Action action) {
            ActionPack ap = of(player);
            if (ap.itemUseCooldown > 0) {
               ap.itemUseCooldown--;
               return true;
            }

            if (player.isUsingItem()) {
               return true;
            }

            HitResult hit = getTarget(player);
            for (InteractionHand hand : InteractionHand.values()) {
               switch (hit.getType()) {
                  case BLOCK -> {
                     player.resetLastActionTime();
                     ServerLevel world = player.level();
                     BlockHitResult blockHit = (BlockHitResult)hit;
                     BlockPos pos = blockHit.getBlockPos();
                     Direction side = blockHit.getDirection();
                     if (pos.getY() < world.getMaxY() - (side == Direction.UP ? 1 : 0) && world.mayInteract(player, pos)) {
                        InteractionResult result = player.gameMode.useItemOn(player, world, player.getItemInHand(hand), hand, blockHit);
                        player.swing(hand);
                        if (result instanceof InteractionResult.Success) {
                           ap.itemUseCooldown = 3;
                           return true;
                        }
                     }
                  }
                  case ENTITY -> {
                     player.resetLastActionTime();
                     EntityHitResult entityHit = (EntityHitResult)hit;
                     Entity entity = entityHit.getEntity();
                     boolean handWasEmpty = player.getItemInHand(hand).isEmpty();
                     boolean itemFrameEmpty = entity instanceof ItemFrame frame && frame.getItem().isEmpty();
                     Vec3 relativeHitPos = entityHit.getLocation().subtract(entity.getX(), entity.getY(), entity.getZ());
                     //#if MC >= 26.1
                     //$$ // Item frames say CONSUME even when nothing happened.
                     //$$ if (player.interactOn(entity, hand, relativeHitPos).consumesAction() && !(handWasEmpty && itemFrameEmpty)) {
                     //#else
                     if (entity.interactAt(player, relativeHitPos, hand).consumesAction()) {
                        ap.itemUseCooldown = 3;
                        return true;
                     }

                     // Item frames say CONSUME even when nothing happened.
                     if (player.interactOn(entity, hand).consumesAction() && !(handWasEmpty && itemFrameEmpty)) {
                     //#endif
                        ap.itemUseCooldown = 3;
                        return true;
                     }
                  }
                  default -> {
                  }
               }

               ItemStack handItem = player.getItemInHand(hand);
               if (player.gameMode.useItem(player, player.level(), handItem, hand).consumesAction()) {
                  ap.itemUseCooldown = 3;
                  return true;
               }
            }

            return false;
         }

         @Override
         void inactiveTick(ServerPlayer player, Action action) {
            of(player).itemUseCooldown = 0;
            player.releaseUsingItem();
         }
      },
      ATTACK(true) {
         @Override
         boolean execute(ServerPlayer player, Action action) {
            HitResult hit = getTarget(player);
            switch (hit.getType()) {
               case BLOCK: {
                  ActionPack ap = of(player);
                  if (ap.blockHitDelay > 0) {
                     ap.blockHitDelay--;
                     return false;
                  }

                  BlockHitResult blockHit = (BlockHitResult)hit;
                  BlockPos pos = blockHit.getBlockPos();
                  Direction side = blockHit.getDirection();
                  ServerLevel level = player.level();
                  if (player.blockActionRestricted(level, pos, player.gameMode.getGameModeForPlayer())) {
                     return false;
                  }

                  if (ap.currentBlock != null && level.getBlockState(ap.currentBlock).isAir()) {
                     ap.currentBlock = null;
                     return false;
                  }

                  BlockState state = level.getBlockState(pos);
                  boolean blockBroken = false;
                  if (player.gameMode.getGameModeForPlayer().isCreative()) {
                     player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, side, level.getMaxY(), -1);
                     ap.blockHitDelay = 5;
                     blockBroken = true;
                  } else if (ap.currentBlock != null && ap.currentBlock.equals(pos)) {
                     ap.curBlockDamageMP += state.getDestroyProgress(player, level, pos);
                     if (ap.curBlockDamageMP >= 1.0F) {
                        player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, side, level.getMaxY(), -1);
                        ap.currentBlock = null;
                        ap.blockHitDelay = 5;
                        blockBroken = true;
                     }

                     level.destroyBlockProgress(-1, pos, (int)(ap.curBlockDamageMP * 10.0F));
                  } else {
                     if (ap.currentBlock != null) {
                        player.gameMode.handleBlockBreakAction(ap.currentBlock, ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, side, level.getMaxY(), -1);
                     }

                     player.gameMode.handleBlockBreakAction(pos, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, side, level.getMaxY(), -1);
                     boolean notAir = !state.isAir();
                     if (notAir && ap.curBlockDamageMP == 0.0F) {
                        state.attack(level, pos, player);
                     }

                     if (notAir && state.getDestroyProgress(player, level, pos) >= 1.0F) {
                        ap.currentBlock = null;
                        blockBroken = true;
                     } else {
                        ap.currentBlock = pos;
                        ap.curBlockDamageMP = 0.0F;
                     }
                  }

                  player.resetLastActionTime();
                  player.swing(InteractionHand.MAIN_HAND);
                  return blockBroken;
               }
               case ENTITY: {
                  EntityHitResult entityHit = (EntityHitResult)hit;
                  if (!action.isContinuous) {
                     player.fallDistance = of(player).fakeFallDistance;
                     player.attack(entityHit.getEntity());
                     player.swing(InteractionHand.MAIN_HAND);
                  }

                  player.resetAttackStrengthTicker();
                  player.resetLastActionTime();
                  return true;
               }
               default: {
                  if (!action.isContinuous) {
                     player.swing(InteractionHand.MAIN_HAND);
                  }

                  player.resetAttackStrengthTicker();
                  player.resetLastActionTime();
                  return false;
               }
            }
         }

         @Override
         void inactiveTick(ServerPlayer player, Action action) {
            ActionPack ap = of(player);
            if (ap.currentBlock != null) {
               player.level().destroyBlockProgress(-1, ap.currentBlock, -1);
               player.gameMode.handleBlockBreakAction(ap.currentBlock, ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, Direction.DOWN, player.level().getMaxY(), -1);
               ap.currentBlock = null;
            }
         }
      },
      JUMP(true) {
         @Override
         boolean execute(ServerPlayer player, Action action) {
            if (action.limit == 1) {
               if (player.onGround()) {
                  player.jumpFromGround();
               }

               if (!player.onGround()) {
                  player.tryToStartFallFlying();
               }
            } else {
               if (!player.onGround()) {
                  player.tryToStartFallFlying();
               }

               player.setJumping(true);
            }

            return false;
         }

         @Override
         void inactiveTick(ServerPlayer player, Action action) {
            player.setJumping(false);
         }
      },
      DROP_ITEM(true) {
         @Override
         boolean execute(ServerPlayer player, Action action) {
            player.resetLastActionTime();
            player.drop(false);
            return false;
         }
      },
      DROP_STACK(true) {
         @Override
         boolean execute(ServerPlayer player, Action action) {
            player.resetLastActionTime();
            player.drop(true);
            return false;
         }
      },
      SWAP_HANDS(true) {
         @Override
         boolean execute(ServerPlayer player, Action action) {
            player.resetLastActionTime();
            ItemStack off = player.getItemInHand(InteractionHand.OFF_HAND);
            player.setItemInHand(InteractionHand.OFF_HAND, player.getItemInHand(InteractionHand.MAIN_HAND));
            player.setItemInHand(InteractionHand.MAIN_HAND, off);
            return false;
         }
      },
      SWING(false) {
         @Override
         boolean execute(ServerPlayer player, Action action) {
            player.swing(action.hand == null ? InteractionHand.MAIN_HAND : action.hand);
            player.resetLastActionTime();
            return false;
         }
      };

      public final boolean preventSpectator;

      ActionType(boolean preventSpectator) {
         this.preventSpectator = preventSpectator;
      }

      void start(ServerPlayer player, Action action) {
      }

      abstract boolean execute(ServerPlayer player, Action action);

      void inactiveTick(ServerPlayer player, Action action) {
      }

      void stop(ServerPlayer player, Action action) {
         this.inactiveTick(player, action);
      }
   }
}
