// Client Kits by walksy / RedVortex, MIT License (resources/licenses/clientkits-MIT.txt) - rebuilt for Astra.
package com.astra.kits;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/** /ck - the Client Kits commands: save, load, delete, preview, copy, paste, list, ender ..., config. */
public final class KitCommands {
   private KitCommands() {
   }

   public static void register() {
      if (com.astra.MiniMods.installed("clientkits")) {
         return;
      }

      ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(ClientCommandManager.literal("ck")
         .then(ClientCommandManager.literal("save").then(ClientCommandManager.argument("name", StringArgumentType.word())
            .executes(c -> done(c, ClientKits.saveInventory(name(c)), "Saved kit: " + name(c)))))
         .then(ClientCommandManager.literal("load").then(kitArg(ClientKits.Kind.INVENTORY).executes(c -> done(c, ClientKits.loadKit(name(c)), null))))
         .then(ClientCommandManager.literal("delete").then(kitArg(ClientKits.Kind.INVENTORY).executes(c -> delete(c, ClientKits.Kind.INVENTORY))))
         .then(ClientCommandManager.literal("preview").then(kitArg(ClientKits.Kind.INVENTORY).executes(c -> {
            String n = name(c);
            Minecraft.getInstance().execute(() -> com.astra.gui.ClientKitsPanel.open(n));
            return 1;
         })))
         .then(ClientCommandManager.literal("copy").then(kitArg(ClientKits.Kind.INVENTORY).executes(c -> done(c, ClientKits.copy(ClientKits.Kind.INVENTORY, name(c)), "Copied '" + name(c) + "' - paste it anywhere to share it"))))
         .then(ClientCommandManager.literal("paste").executes(KitCommands::paste))
         .then(ClientCommandManager.literal("list").executes(c -> list(c, ClientKits.Kind.INVENTORY)))
         .then(ClientCommandManager.literal("ender")
            .then(ClientCommandManager.literal("save").then(ClientCommandManager.argument("name", StringArgumentType.word())
               .executes(c -> done(c, ClientKits.saveEnder(name(c)), "Saved ender chest kit: " + name(c)))))
            .then(ClientCommandManager.literal("load").then(kitArg(ClientKits.Kind.ENDER).executes(c -> done(c, ClientKits.loadEnder(name(c)), null))))
            .then(ClientCommandManager.literal("delete").then(kitArg(ClientKits.Kind.ENDER).executes(c -> delete(c, ClientKits.Kind.ENDER))))
            .then(ClientCommandManager.literal("copy").then(kitArg(ClientKits.Kind.ENDER).executes(c -> done(c, ClientKits.copy(ClientKits.Kind.ENDER, name(c)), "Copied '" + name(c) + "'"))))
            .then(ClientCommandManager.literal("paste").executes(KitCommands::paste))
            .then(ClientCommandManager.literal("list").executes(c -> list(c, ClientKits.Kind.ENDER))))
         .then(ClientCommandManager.literal("config").executes(c -> {
            Minecraft.getInstance().execute(() -> com.astra.gui.ClientKitsPanel.open(null));
            return 1;
         }))));
   }

   private static com.mojang.brigadier.builder.RequiredArgumentBuilder<FabricClientCommandSource, String> kitArg(ClientKits.Kind kind) {
      return ClientCommandManager.argument("name", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(ClientKits.names(kind), b));
   }

   private static String name(CommandContext<FabricClientCommandSource> c) {
      return StringArgumentType.getString(c, "name");
   }

   private static int done(CommandContext<FabricClientCommandSource> c, String error, String ok) {
      if (error != null) {
         say(c, error, ChatFormatting.RED);
         return 0;
      }

      if (ok != null) {
         say(c, ok, ChatFormatting.GREEN);
      }

      return 1;
   }

   private static int delete(CommandContext<FabricClientCommandSource> c, ClientKits.Kind kind) {
      if (ClientKits.get(kind, name(c)) == null) {
         return done(c, "No kit named '" + name(c) + "'", null);
      }

      ClientKits.delete(kind, name(c));
      return done(c, null, "Deleted kit: " + name(c));
   }

   private static int paste(CommandContext<FabricClientCommandSource> c) {
      String r = ClientKits.paste();
      return r.startsWith("!") ? done(c, r.substring(1), null) : done(c, null, "Imported kit: " + r);
   }

   private static int list(CommandContext<FabricClientCommandSource> c, ClientKits.Kind kind) {
      var names = ClientKits.names(kind);
      say(c, names.isEmpty() ? "No kits yet - /ck save <name>" : "Kits (" + names.size() + "): " + String.join(", ", names), names.isEmpty() ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
      return 1;
   }

   private static void say(CommandContext<FabricClientCommandSource> c, String text, ChatFormatting color) {
      c.getSource().sendFeedback(Component.empty()
         .append(Component.literal("Client Kits").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD))
         .append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY))
         .append(Component.literal(text).withStyle(color)));
   }
}
