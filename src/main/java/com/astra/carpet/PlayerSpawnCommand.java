package com.astra.carpet;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.GameModeArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Carpet PVP's /playerspawn &lt;name&gt; [at &lt;pos&gt; [in &lt;gamemode&gt; [on &lt;dimension&gt;]]]. */
public final class PlayerSpawnCommand {
   private PlayerSpawnCommand() {
   }

   public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext ctx) {
      dispatcher.register(Commands.literal("playerspawn")
         .requires(CarpetRules::op)
         .then(Commands.argument("player", StringArgumentType.word())
            .suggests((c, b) -> SharedSuggestionProvider.suggest(names(c.getSource()), b))
            .executes(PlayerSpawnCommand::spawn)
            .then(Commands.literal("at").then(Commands.argument("position", Vec3Argument.vec3())
               .executes(PlayerSpawnCommand::spawn)
               .then(Commands.literal("in").then(Commands.argument("gamemode", GameModeArgument.gameMode())
                  .executes(PlayerSpawnCommand::spawn)
                  .then(Commands.literal("on").then(Commands.argument("dimension", DimensionArgument.dimension())
                     .executes(PlayerSpawnCommand::spawn)))))))));
   }

   private static Set<String> names(CommandSourceStack source) {
      Set<String> names = new LinkedHashSet<>();
      names.add("Steve");
      names.add("Alex");
      names.add("TheobaldTheBot");
      names.addAll(source.getOnlinePlayerNames());
      return names;
   }

   private static boolean has(CommandContext<CommandSourceStack> c, String node) {
      return c.getNodes().stream().anyMatch(n -> n.getNode().getName().equals(node));
   }

   private static int spawn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
      String name = StringArgumentType.getString(context, "player");
      CommandSourceStack source = context.getSource();
      MinecraftServer server = source.getServer();
      if (server.getPlayerList().getPlayerByName(name) != null || FakePlayer.isSpawningPlayer(name) || name.length() > maxNameLength(server)) {
         return 0;
      }

      Vec3 pos = has(context, "position") ? Vec3Argument.getVec3(context, "position") : source.getPosition();
      GameType mode = has(context, "gamemode") ? GameModeArgument.getGameMode(context, "gamemode") : GameType.CREATIVE;
      ResourceKey<Level> dim = has(context, "dimension") ? DimensionArgument.getDimension(context, "dimension").dimension() : source.getLevel().dimension();
      if (!Level.isInSpawnableBounds(BlockPos.containing(pos))) {
         return 0;
      }

      return FakePlayer.createFake(name, server, pos, source.getRotation().y, source.getRotation().x, dim, mode, true) ? 1 : 0;
   }

   private static int maxNameLength(MinecraftServer server) {
      return server.getPort() >= 0 ? SharedConstants.MAX_PLAYER_NAME_LENGTH : 40;
   }
}
