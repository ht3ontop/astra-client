package com.astra.carpet;

import com.astra.mixin.CarpetCooldownInstanceAccessor;
import com.astra.mixin.CarpetItemCooldownsAccessor;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.UseCooldown;

/** Carpet PVP's /player ... itemCd: ask, reset or set item cooldowns (shield included). */
public final class ItemCooldown {
   private ItemCooldown() {
   }

   public static int itemCdClearAll(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
      int total = 0;
      for (ServerPlayer p : players) {
         int reset = clearAll(p);
         ctx.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + " reset " + (reset > 0 ? reset : "no") + " item cooldown" + (reset == 1 ? "" : "s")), false);
         total += reset;
      }

      return total;
   }

   public static int itemCdAsk(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
      Item item = item(ctx);
      String itemName = BuiltInRegistries.ITEM.getKey(item).getPath();
      int last = 0;
      for (ServerPlayer p : players) {
         int left = getRemaining(p, item);
         last = left;
         ctx.getSource().sendSuccess(() -> Component.literal(p.getName().getString() + " " + itemName + " cd: " + (left > 0 ? left + " ticks remaining" : "ready")), false);
      }

      return last;
   }

   public static int itemCdReset(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
      Item item = item(ctx);
      String itemName = BuiltInRegistries.ITEM.getKey(item).getPath();
      for (ServerPlayer p : players) {
         p.getCooldowns().removeCooldown(group(item));
         ctx.getSource().sendSuccess(() -> Component.literal("Reset " + p.getName().getString() + "'s " + itemName + " cooldown"), false);
      }

      return players.size();
   }

   public static int itemCdSetDefault(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
      Item item = item(ctx);
      String itemName = BuiltInRegistries.ITEM.getKey(item).getPath();
      for (ServerPlayer p : players) {
         boolean done = setDefault(p, item);
         ctx.getSource().sendSuccess(() -> Component.literal(done ? "Applied default cooldown to " + p.getName().getString() + "'s " + itemName : itemName + " has no default cooldown"), false);
      }

      return players.size();
   }

   public static int itemCdSetCustom(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
      Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
      Item item = item(ctx);
      int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
      String itemName = BuiltInRegistries.ITEM.getKey(item).getPath();
      for (ServerPlayer p : players) {
         if (item == Items.SHIELD) {
            shieldDisabler(p, item, ticks);
         } else {
            p.getCooldowns().addCooldown(group(item), ticks);
         }

         ctx.getSource().sendSuccess(() -> Component.literal("Applied cooldown of " + ticks + " to " + p.getName().getString() + "'s " + itemName), false);
      }

      return players.size();
   }

   private static int clearAll(ServerPlayer player) {
      ItemCooldowns cooldowns = player.getCooldowns();
      List<Identifier> ids = List.copyOf(((CarpetItemCooldownsAccessor)cooldowns).astra$cooldowns().keySet());
      for (Identifier id : ids) {
         cooldowns.removeCooldown(id);
      }

      return ids.size();
   }

   private static int getRemaining(ServerPlayer player, Item item) {
      CarpetItemCooldownsAccessor accessor = (CarpetItemCooldownsAccessor)player.getCooldowns();
      Object inst = accessor.astra$cooldowns().get(group(item));
      if (inst == null) {
         return 0;
      }

      return Math.max(0, ((CarpetCooldownInstanceAccessor)inst).astra$endTime() - accessor.astra$tickCount());
   }

   private static boolean setDefault(ServerPlayer player, Item item) {
      if (item == Items.SHIELD) {
         shieldDisabler(player, item, 100);
         return true;
      }

      UseCooldown cd = new ItemStack(item).get(DataComponents.USE_COOLDOWN);
      if (cd == null) {
         return false;
      }

      player.getCooldowns().addCooldown(cd.cooldownGroup().orElse(BuiltInRegistries.ITEM.getKey(item)), cd.ticks());
      return true;
   }

   private static void shieldDisabler(ServerPlayer player, Item item, int ticks) {
      player.getCooldowns().addCooldown(group(item), ticks);
      if (player.isUsingItem()) {
         ItemStack shield = player.getUseItem();
         BlocksAttacks blocks = shield.get(DataComponents.BLOCKS_ATTACKS);
         if (blocks != null) {
            blocks.disable(player.level(), player, ticks / 20.0F, shield);
         }
      }
   }

   private static Item item(CommandContext<CommandSourceStack> ctx) {
      //#if MC >= 26.1
      //$$ return ItemArgument.getItem(ctx, "item").item().value();
      //#else
      return ItemArgument.getItem(ctx, "item").getItem();
      //#endif
   }

   private static Identifier group(Item item) {
      return BuiltInRegistries.ITEM.getKey(item);
   }
}
