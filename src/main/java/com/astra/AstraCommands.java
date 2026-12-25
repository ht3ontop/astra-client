package com.astra;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

/**
 * Astra's own client commands, all as /astra:&lt;name&gt; (only on your side, the server never sees them).
 * New commands: add a literal in {@link #register()}.
 */
public final class AstraCommands {
   private AstraCommands() {
   }

   public static void register() {
      ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
         dispatcher.register(ClientCommandManager.literal("astra:ping").executes(c -> ping(c.getSource())));
         dispatcher.register(ClientCommandManager.literal("astra:clan").executes(c -> clan(c.getSource())));
         // Totem Customizer: try the pop with your settings
         dispatcher.register(ClientCommandManager.literal("astra:pop").executes(c -> {
            TotemCustomizer.testPop();
            return 1;
         }));
         // Open the menu (/astra) or straight on its Looks tab (/astra looks, /astra:looks, /looks)
         // + the admin commands (announce, online, survey, dm, tokens, plus, confirm): only shown to admins / owners,
         // the backend checks the role on every call
         dispatcher.register(AstraAdmin.addTo(ClientCommandManager.literal("astra").executes(c -> ask("MODULES"))
            .then(ClientCommandManager.literal("looks").executes(c -> ask("LOOKS")))));
         dispatcher.register(ClientCommandManager.literal("astra:looks").executes(c -> ask("LOOKS")));
         dispatcher.register(ClientCommandManager.literal("looks").executes(c -> ask("LOOKS")));
      });
      // The chat screen closes right after a command runs, so the menu opens on the next tick.
      SafeTick.end(client -> {
         String nav = askedNav;
         if (nav != null && client.screen == null) {
            askedNav = null;
            com.astra.gui.AstraScreen s = new com.astra.gui.AstraScreen(null);
            client.setScreen(s);
            if (!"MODULES".equals(nav)) {
               s.goNavForTest(nav);
            }
         }
      });
   }

   /** The menu tab a command asked for (opened on the next tick), or null. */
   private static volatile String askedNav;

   private static int ask(String nav) {
      askedNav = nav;
      return 1;
   }

   private static Component prefix() {
      return Component.literal("[Astra] ").withStyle(s -> s.withColor(MenuTheme.accent() & 0xFFFFFF));
   }

   /**
    * /astra:clan - what the server tells us about every player's clan.
    *
    * Servers put the clan tag in different places; when the rows stay missing this
    * says which place carries it here (or that none does).
    */
   static int clan(FabricClientCommandSource src) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.getConnection() == null) {
         src.sendFeedback(prefix().copy().append(Component.literal("Not on a server.").withStyle(ChatFormatting.GRAY)));
         return 0;
      }

      int found = 0;
      int shown = 0;
      for (PlayerInfo info : mc.getConnection().getListedOnlinePlayers()) {
         java.util.UUID id = info.getProfile().id();
         String clan = com.astra.Tags.clanFor(null, id);
         if (clan != null) {
            found++;
         }
         if (shown < 8) {
            shown++;
            src.sendFeedback(Component.literal(info.getProfile().name() + ": ")
               .withStyle(ChatFormatting.GRAY)
               .append(Component.literal(com.astra.Tags.debugFor(id))
                  .withStyle(clan != null ? ChatFormatting.GREEN : ChatFormatting.RED)));
         }
      }

      src.sendFeedback(prefix().copy().append(Component.literal(
         found + " of " + mc.getConnection().getListedOnlinePlayers().size() + " players carry a clan tag.")
         .withStyle(found > 0 ? ChatFormatting.GREEN : ChatFormatting.RED)));
      if (found == 0) {
         src.sendFeedback(Component.literal(
            "Nothing found - send this output over, then the pattern can be fixed.")
            .withStyle(ChatFormatting.YELLOW));
      }
      return found;
   }

   /** /astra:ping - your ping to the server. */
   static int ping(FabricClientCommandSource src) {
      Minecraft mc = Minecraft.getInstance();
      PlayerInfo info = mc.getConnection() == null || mc.player == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
      if (info == null) {
         src.sendFeedback(prefix().copy().append(Component.literal("No ping here (singleplayer or not in the tab list).").withStyle(ChatFormatting.GRAY)));
         return 0;
      }

      int ms = info.getLatency();
      src.sendFeedback(prefix().copy().append(Component.literal("Your ping: ").withStyle(ChatFormatting.GRAY))
         .append(Component.literal(ms + "ms").withStyle(s -> s.withColor(Modules.pingColour(ms)))));
      return ms;
   }

   /** For the game test. */
   public static int pingForTest(FabricClientCommandSource src) {
      return ping(src);
   }
}
