package com.astra.carpet;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameModeArgument;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * Carpet PVP's /player: make fake players use, attack, jump, swing, drop, swap hands, move, look,
 * select a hotbar slot, set item cooldowns, mount, die or leave. Also "/player &lt;name&gt; spawn" like
 * plain Carpet. Carpet PVP: MIT, gnembon, TheobaldTheBird, HerobaneNair.
 */
public final class PlayerCommand {
   private static final SimpleCommandExceptionType NOT_FAKE = new SimpleCommandExceptionType(Component.literal("Only fake players can be targeted"));

   private PlayerCommand() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext ctx) {
      dispatcher.register(Commands.literal("player")
         .requires(src -> CarpetRules.canUse(src, CarpetRules.commandPlayer))
         .then(Commands.argument("targets", EntityArgument.players())
            .then(Commands.literal("stop").executes(manipulation(ActionPack::stopAll)))
            .then(Commands.literal("use")
               .executes(manipulation(ActionPack::stopUse))
               .then(Commands.literal("once").executes(manipulation(ap -> ap.start(ActionPack.ActionType.USE, ActionPack.Action.once()))))
               .then(Commands.literal("continuous").executes(manipulation(ap -> ap.start(ActionPack.ActionType.USE, ActionPack.Action.continuous()))))
               .then(Commands.literal("interval").then(Commands.argument("ticks", IntegerArgumentType.integer(1))
                  .executes(c -> manipulate(c, ap -> ap.start(ActionPack.ActionType.USE, ActionPack.Action.interval(IntegerArgumentType.getInteger(c, "ticks"))))))))
            .then(makeActionCommand("jump", ActionPack.ActionType.JUMP))
            .then(makeActionCommand("attack", ActionPack.ActionType.ATTACK))
            .then(makeActionCommand("drop", ActionPack.ActionType.DROP_ITEM))
            .then(makeActionCommand("dropStack", ActionPack.ActionType.DROP_STACK))
            .then(makeActionCommand("swapHands", ActionPack.ActionType.SWAP_HANDS))
            .then(Commands.literal("swing")
               .executes(manipulation(ActionPack::stopSwing))
               .then(Commands.literal("once").executes(manipulation(ap -> ap.start(ActionPack.ActionType.SWING, ActionPack.Action.once()))))
               .then(Commands.literal("continuous").executes(manipulation(ap -> ap.start(ActionPack.ActionType.SWING, ActionPack.Action.continuous()))))
               .then(Commands.literal("interval").then(Commands.argument("ticks", IntegerArgumentType.integer(1))
                  .executes(c -> manipulate(c, ap -> ap.start(ActionPack.ActionType.SWING, ActionPack.Action.interval(IntegerArgumentType.getInteger(c, "ticks"))))))))
            .then(Commands.literal("itemCd")
               .executes(ItemCooldown::itemCdClearAll)
               .then(Commands.argument("item", ItemArgument.item(ctx))
                  .executes(ItemCooldown::itemCdAsk)
                  .then(Commands.literal("reset").executes(ItemCooldown::itemCdReset))
                  .then(Commands.literal("set")
                     .executes(ItemCooldown::itemCdSetDefault)
                     .then(Commands.argument("ticks", IntegerArgumentType.integer(0)).executes(ItemCooldown::itemCdSetCustom)))))
            .then(Commands.literal("hotbar").then(Commands.argument("slot", IntegerArgumentType.integer(1, 9))
               .executes(c -> manipulate(c, ap -> ap.setSlot(IntegerArgumentType.getInteger(c, "slot"))))))
            .then(Commands.literal("kill").executes(PlayerCommand::kill))
            .then(Commands.literal("disconnect").executes(PlayerCommand::disconnect))
            .then(Commands.literal("shadow").executes(PlayerCommand::shadow))
            .then(Commands.literal("mount")
               .executes(manipulation(ap -> ap.mount(true)))
               .then(Commands.literal("anything").executes(manipulation(ap -> ap.mount(false)))))
            .then(Commands.literal("dismount").executes(manipulation(ActionPack::dismount)))
            .then(Commands.literal("sneak").executes(manipulation(ap -> ap.setSneaking(true))))
            .then(Commands.literal("unsneak").executes(manipulation(ap -> ap.setSneaking(false))))
            .then(Commands.literal("sprint").executes(manipulation(ap -> ap.setSprinting(true))))
            .then(Commands.literal("unsprint").executes(manipulation(ap -> ap.setSprinting(false))))
            .then(Commands.literal("move")
               .executes(manipulation(ActionPack::stopMovement))
               .then(Commands.literal("forward").executes(manipulation(ap -> ap.setForward(1.0F))))
               .then(Commands.literal("backward").executes(manipulation(ap -> ap.setForward(-1.0F))))
               .then(Commands.literal("left").executes(manipulation(ap -> ap.setStrafing(1.0F))))
               .then(Commands.literal("right").executes(manipulation(ap -> ap.setStrafing(-1.0F)))))
            .then(Commands.literal("turn")
               .then(Commands.literal("left").executes(manipulation(ap -> ap.turn(-90.0F, 0.0F))))
               .then(Commands.literal("right").executes(manipulation(ap -> ap.turn(90.0F, 0.0F))))
               .then(Commands.literal("back").executes(manipulation(ap -> ap.turn(180.0F, 0.0F))))
               .then(Commands.argument("rotation", RotationArgument.rotation())
                  .executes(c -> manipulate(c, ap -> ap.turn(RotationArgument.getRotation(c, "rotation").getRotation(c.getSource()))))))
            .then(Commands.literal("look")
               .then(Commands.literal("north").executes(manipulation(ap -> ap.look(Direction.NORTH))))
               .then(Commands.literal("south").executes(manipulation(ap -> ap.look(Direction.SOUTH))))
               .then(Commands.literal("east").executes(manipulation(ap -> ap.look(Direction.EAST))))
               .then(Commands.literal("west").executes(manipulation(ap -> ap.look(Direction.WEST))))
               .then(Commands.literal("up").executes(manipulation(ap -> ap.look(Direction.UP))))
               .then(Commands.literal("down").executes(manipulation(ap -> ap.look(Direction.DOWN))))
               .then(Commands.literal("upon").then(Commands.argument("entity", EntityArgument.entity())
                  .executes(c -> lookUpon(c, LookMode.EYES))
                  .then(Commands.literal("eyes").executes(c -> lookUpon(c, LookMode.EYES)))
                  .then(Commands.literal("feet").executes(c -> lookUpon(c, LookMode.FEET)))
                  .then(Commands.literal("closest").executes(c -> lookUpon(c, LookMode.CLOSEST)))))
               .then(Commands.literal("at").then(Commands.argument("position", Vec3Argument.vec3())
                  .executes(c -> manipulate(c, ap -> ap.lookAt(Vec3Argument.getVec3(c, "position"))))))
               .then(Commands.argument("direction", RotationArgument.rotation())
                  .executes(c -> manipulate(c, ap -> ap.look(RotationArgument.getRotation(c, "direction").getRotation(c.getSource()))))))
            // Plain Carpet's spawn (worlds made for it call "/player <name> spawn").
            .then(Commands.literal("spawn")
               .executes(PlayerCommand::spawn)
               .then(Commands.literal("at").then(Commands.argument("position", Vec3Argument.vec3())
                  .executes(PlayerCommand::spawn)
                  .then(Commands.literal("facing").then(Commands.argument("direction", RotationArgument.rotation())
                     .executes(PlayerCommand::spawn)
                     .then(Commands.literal("in").then(Commands.argument("dimension", DimensionArgument.dimension())
                        .executes(PlayerCommand::spawn)
                        .then(Commands.literal("in").then(Commands.argument("gamemode", GameModeArgument.gameMode())
                           .executes(PlayerCommand::spawn)))))))))
               .then(Commands.literal("in").then(Commands.argument("gamemode", GameModeArgument.gameMode())
                  .executes(PlayerCommand::spawn))))));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> makeActionCommand(String name, ActionPack.ActionType type) {
      return Commands.literal(name)
         .executes(manipulation(ap -> ap.start(type, ActionPack.Action.once())))
         .then(Commands.literal("once").executes(manipulation(ap -> ap.start(type, ActionPack.Action.once()))))
         .then(Commands.literal("continuous").executes(manipulation(ap -> ap.start(type, ActionPack.Action.continuous()))))
         .then(Commands.literal("interval").then(Commands.argument("ticks", IntegerArgumentType.integer(1))
            .executes(c -> manipulate(c, ap -> ap.start(type, ActionPack.Action.interval(IntegerArgumentType.getInteger(c, "ticks")))))));
   }

   private static List<FakePlayer> requireFakeTargets(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
      List<FakePlayer> fakes = new ArrayList<>();
      for (ServerPlayer p : players) {
         if (!(p instanceof FakePlayer fake)) {
            throw NOT_FAKE.create();
         }

         fakes.add(fake);
      }

      if (fakes.isEmpty()) {
         throw NOT_FAKE.create();
      }

      return fakes;
   }

   private static int manipulate(CommandContext<CommandSourceStack> context, Consumer<ActionPack> action) throws CommandSyntaxException {
      for (FakePlayer fake : requireFakeTargets(context)) {
         action.accept(ActionPack.of(fake));
      }

      return 1;
   }

   private static Command<CommandSourceStack> manipulation(Consumer<ActionPack> action) {
      return c -> manipulate(c, action);
   }

   private static int kill(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      for (FakePlayer fake : requireFakeTargets(context)) {
         fake.kill(fake.level());
      }

      return 1;
   }

   private static int disconnect(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      for (FakePlayer fake : requireFakeTargets(context)) {
         fake.fakePlayerDisconnect(Component.literal(""));
      }

      return 1;
   }

   private static int shadow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      requireFakeTargets(context);
      return 0;
   }

   private static int lookUpon(CommandContext<CommandSourceStack> context, LookMode mode) throws CommandSyntaxException {
      Entity target = EntityArgument.getEntity(context, "entity");
      Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "targets");
      for (ServerPlayer player : players) {
         Vec3 eyePos = player.getEyePosition();
         Vec3 lookTarget = switch (mode) {
            case EYES -> target.getEyePosition();
            case FEET -> target.position();
            case CLOSEST -> closestPointToBox(eyePos, target.getBoundingBox());
         };
         ActionPack.of(player).lookAt(lookTarget);
      }

      return players.size();
   }

   private static Vec3 closestPointToBox(Vec3 eye, AABB box) {
      return new Vec3(Mth.clamp(eye.x, box.minX, box.maxX), Mth.clamp(eye.y, box.minY, box.maxY), Mth.clamp(eye.z, box.minZ, box.maxZ));
   }

   private static boolean has(CommandContext<CommandSourceStack> c, String node) {
      for (ParsedCommandNode<CommandSourceStack> n : c.getNodes()) {
         if (n.getNode().getName().equals(node)) {
            return true;
         }
      }

      return false;
   }

   /** "/player Name spawn ...": the name is what was typed for the target. */
   private static int spawn(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
      String name = null;
      for (ParsedCommandNode<CommandSourceStack> n : c.getNodes()) {
         if (n.getNode().getName().equals("targets")) {
            name = n.getRange().get(c.getInput());
         }
      }

      CommandSourceStack source = c.getSource();
      if (name == null || !name.matches("[A-Za-z0-9_]{1,40}")) {
         source.sendFailure(Component.literal("Use a player name"));
         return 0;
      }

      if (source.getServer().getPlayerList().getPlayerByName(name) != null || FakePlayer.isSpawningPlayer(name)) {
         source.sendFailure(Component.literal("Player " + name + " is already logged on"));
         return 0;
      }

      Vec3 pos = has(c, "position") ? Vec3Argument.getVec3(c, "position") : source.getPosition();
      Vec2 facing = has(c, "direction") ? RotationArgument.getRotation(c, "direction").getRotation(source) : source.getRotation();
      var dim = has(c, "dimension") ? DimensionArgument.getDimension(c, "dimension").dimension() : source.getLevel().dimension();
      GameType mode = has(c, "gamemode") ? GameModeArgument.getGameMode(c, "gamemode")
         : source.getPlayer() != null ? source.getPlayer().gameMode.getGameModeForPlayer() : GameType.CREATIVE;
      if (!Level.isInSpawnableBounds(BlockPos.containing(pos))) {
         source.sendFailure(Component.literal("Player " + name + " cannot be placed outside of the world"));
         return 0;
      }

      if (!FakePlayer.createFake(name, source.getServer(), pos, facing.y, facing.x, dim, mode, false)) {
         source.sendFailure(Component.literal("Player " + name + " doesn't exist and cannot spawn in online mode. Turn the server offline or the allowSpawningOfflinePlayers on to spawn non-existing players"));
         return 0;
      }

      return 1;
   }

   private enum LookMode {
      EYES,
      FEET,
      CLOSEST
   }
}
