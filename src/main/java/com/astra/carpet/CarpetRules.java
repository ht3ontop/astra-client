package com.astra.carpet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.astra.AstraClient;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/**
 * The Carpet PVP rules Astra brings along (same names and defaults as Carpet PVP), changed with
 * /carpet &lt;rule&gt; &lt;value&gt; or in Practice Bot's settings. Kept in config/astra/carpet.json.
 * Carpet PVP: MIT, gnembon, TheobaldTheBird, HerobaneNair (resources/licenses/carpet-pvp-MIT.txt).
 */
public final class CarpetRules {
   /** Enables shield-stunning, where the entity can be damaged immediately after the shield is disabled. */
   public static boolean shieldStunning = false;
   /** Enables editing player nbt, so you can directly edit values within a player's data. */
   public static boolean editablePlayerNbt = false;
   /** Spawn offline players in online mode if online-mode player with specified name does not exist. */
   public static boolean allowSpawningOfflinePlayers = true;
   /** Allows listing fake players on the multiplayer screen. */
   public static boolean allowListingFakePlayers = false;
   /** Enables /player command to control/spawn players: ops, true or false. */
   public static String commandPlayer = "ops";
   private static final Map<String, String> DESC = new LinkedHashMap<>();
   private static boolean loaded;

   static {
      DESC.put("shieldStunning", "Enables shield-stunning, where the entity can be damaged immediately after the shield is disabled.");
      DESC.put("editablePlayerNbt", "Enables editing player nbt, so you can directly edit values within a player's data.");
      DESC.put("allowSpawningOfflinePlayers", "Spawn offline players in online mode if online-mode player with specified name does not exist");
      DESC.put("allowListingFakePlayers", "Allows listing fake players on the multiplayer screen");
      DESC.put("commandPlayer", "Enables /player command to control/spawn players (ops, true, false)");
   }

   private CarpetRules() {
   }

   public static String get(String rule) {
      load();
      return switch (rule) {
         case "shieldStunning" -> String.valueOf(shieldStunning);
         case "editablePlayerNbt" -> String.valueOf(editablePlayerNbt);
         case "allowSpawningOfflinePlayers" -> String.valueOf(allowSpawningOfflinePlayers);
         case "allowListingFakePlayers" -> String.valueOf(allowListingFakePlayers);
         case "commandPlayer" -> commandPlayer;
         default -> null;
      };
   }

   /** Null when it worked, otherwise why not. */
   public static String set(String rule, String value) {
      load();
      boolean bool = value.equalsIgnoreCase("true");
      if (!rule.equals("commandPlayer") && !bool && !value.equalsIgnoreCase("false")) {
         return "Use true or false";
      }

      switch (rule) {
         case "shieldStunning" -> shieldStunning = bool;
         case "editablePlayerNbt" -> editablePlayerNbt = bool;
         case "allowSpawningOfflinePlayers" -> allowSpawningOfflinePlayers = bool;
         case "allowListingFakePlayers" -> allowListingFakePlayers = bool;
         case "commandPlayer" -> {
            String v = value.toLowerCase(java.util.Locale.ROOT);
            if (!v.equals("ops") && !v.equals("true") && !v.equals("false")) {
               return "Use ops, true or false";
            }

            commandPlayer = v;
         }
         default -> {
            return "Unknown rule " + rule;
         }
      }

      save();
      return null;
   }

   /** Like Carpet's CommandHelper.canUseCommand: "true" everyone, "ops" level 2, "false" nobody. */
   public static boolean canUse(CommandSourceStack source, String option) {
      return switch (option) {
         case "true" -> true;
         case "ops" -> op(source);
         default -> false;
      };
   }

   /** Permission level 2 (cheats on in singleplayer). */
   public static boolean op(CommandSourceStack source) {
      return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(source);
   }

   public static void register(CommandDispatcher<CommandSourceStack> d) {
      var root = Commands.literal("carpet").requires(CarpetRules::op).executes(c -> {
         load();
         for (String rule : DESC.keySet()) {
            c.getSource().sendSuccess(() -> Component.literal(rule + ": " + get(rule)), false);
         }

         return 1;
      });
      for (String rule : DESC.keySet()) {
         root.then(Commands.literal(rule).executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal(rule + " = " + get(rule) + "\n" + DESC.get(rule)), false);
            return 1;
         }).then(Commands.argument("value", StringArgumentType.word())
            .suggests((c, b) -> SharedSuggestionProvider.suggest(rule.equals("commandPlayer") ? new String[]{"ops", "true", "false"} : new String[]{"true", "false"}, b))
            .executes(c -> {
               String err = set(rule, StringArgumentType.getString(c, "value"));
               if (err != null) {
                  c.getSource().sendFailure(Component.literal(err));
                  return 0;
               }

               c.getSource().sendSuccess(() -> Component.literal(rule + " is now " + get(rule)), true);
               return 1;
            })));
      }

      d.register(root);
   }

   // --- storage -----------------------------------------------------------------------------------

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("carpet.json");
   }

   public static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.isRegularFile(file())) {
            JsonObject o = JsonParser.parseString(Files.readString(file(), StandardCharsets.UTF_8)).getAsJsonObject();
            shieldStunning = o.has("shieldStunning") && o.get("shieldStunning").getAsBoolean();
            editablePlayerNbt = o.has("editablePlayerNbt") && o.get("editablePlayerNbt").getAsBoolean();
            allowSpawningOfflinePlayers = !o.has("allowSpawningOfflinePlayers") || o.get("allowSpawningOfflinePlayers").getAsBoolean();
            allowListingFakePlayers = o.has("allowListingFakePlayers") && o.get("allowListingFakePlayers").getAsBoolean();
            commandPlayer = o.has("commandPlayer") ? o.get("commandPlayer").getAsString() : "ops";
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't read carpet.json: {}", e.toString());
      }
   }

   public static void save() {
      try {
         JsonObject o = new JsonObject();
         o.addProperty("shieldStunning", shieldStunning);
         o.addProperty("editablePlayerNbt", editablePlayerNbt);
         o.addProperty("allowSpawningOfflinePlayers", allowSpawningOfflinePlayers);
         o.addProperty("allowListingFakePlayers", allowListingFakePlayers);
         o.addProperty("commandPlayer", commandPlayer);
         Files.createDirectories(file().getParent());
         com.astra.AtomicIo.writeString(file(), o.toString(), StandardCharsets.UTF_8);
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't save carpet.json: {}", e.toString());
      }
   }
}
