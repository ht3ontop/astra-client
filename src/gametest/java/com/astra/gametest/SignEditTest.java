package com.astra.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/** Sign editor: open it (like a server does after joining), type, close - must not crash. */
final class SignEditTest {
   private SignEditTest() {
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      String me = context.computeOnClient(client -> client.player.getGameProfile().name());
      sp.getServer().runCommand("tp " + me + " 40 -60 40 0 0");
      context.waitTicks(10);
      String[] blocks = {"oak_sign", "oak_hanging_sign", "oak_wall_sign"};
      for (int i = 0; i < blocks.length; i++) {
         int x = 40 + i;
         sp.getServer().runCommand("setblock " + x + " -59 42 minecraft:stone");
         sp.getServer().runCommand("setblock " + x + " -60 42 " + (blocks[i].contains("hanging") ? "minecraft:" + blocks[i] : "minecraft:" + blocks[i]));
      }
      context.waitTicks(20);
      for (int i = 0; i < blocks.length; i++) {
         int x = 40 + i;
         for (boolean front : new boolean[]{true, false}) {
            context.runOnClient(client -> {
               var be = client.level.getBlockEntity(new BlockPos(x, -60, 42));
               if (!(be instanceof SignBlockEntity sign)) {
                  throw new AssertionError("no sign at " + x);
               }
               client.player.openTextEdit(sign, front);
            });
            context.waitTicks(5);
            for (char c : "Astra 123".toCharArray()) {
               context.runOnClient(client -> client.screen.charTyped(new net.minecraft.client.input.CharacterEvent(c, 0)));
            }
            context.waitTicks(5);
            context.takeScreenshot("astra-sign-" + blocks[i] + (front ? "-front" : "-back"));
            context.runOnClient(client -> client.screen.onClose());
            context.waitTicks(5);
         }
      }
      // like the server's mod check: lines full of translation keys and key binds (vanilla, other clients, Astra)
      sp.getServer().runCommand("setblock 44 -59 42 minecraft:stone");
      sp.getServer().runCommand("setblock 44 -60 42 minecraft:oak_sign");
      context.waitTicks(10);
      sp.getServer().runOnServer(server -> {
         var be = (SignBlockEntity)server.overworld().getBlockEntity(new BlockPos(44, -60, 42));
         String[][] lines = {
            {"k:key.meteor-client.open-gui", "k:key.meteor-client.open-commands", "t:menu.singleplayer", "k:key.jump"},
            {"t:description.wurst.hack.aimassist", "t:key.astra.open", "k:key.astra.open", "t:key.astra.module.fullbright"},
            {"k:key.astra.module.fullbright", "k:key.astra.emotes", "t:key.category.astra.main", "k:key.astra.name_skin.menu"},
            {"t:liquidbounce.module.killaura.description", "k:key.astra.tiertagger_mode", "t:key.attack", "k:key.sprint"}};
         var msgs = new net.minecraft.network.chat.Component[4];
         for (int l = 0; l < 4; l++) {
            var line = net.minecraft.network.chat.Component.empty();
            for (String part : lines[l]) {
               line.append(net.minecraft.network.chat.Component.literal("[cg_69f21b8a61fa]"));
               line.append(part.startsWith("k:") ? net.minecraft.network.chat.Component.keybind(part.substring(2)) : net.minecraft.network.chat.Component.translatable(part.substring(2)));
            }
            msgs[l] = line;
         }
         be.setText(new net.minecraft.world.level.block.entity.SignText(msgs, msgs, net.minecraft.world.item.DyeColor.BLACK, false), true);
         be.setChanged();
         server.overworld().sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), 3);
      });
      context.waitTicks(10);
      // the server opens it (like after joining): no editor pops up, a vanilla answer goes back after a short pause
      sp.getServer().runCommand("tp " + me + " 44 -60 40 0 0");
      context.waitTicks(10);
      int before = context.computeOnClient(client -> com.astra.SignProbeGuard.answeredForTest);
      sp.getServer().runOnServer(server -> {
         var player = server.getPlayerList().getPlayerByName(me);
         var probe = (SignBlockEntity)server.overworld().getBlockEntity(new BlockPos(44, -60, 42));
         probe.setAllowedPlayerEditor(player.getUUID()); // what the server does when it opens the editor
         player.openTextEdit(probe, true);
      });
      context.waitTicks(4);
      boolean editor = context.computeOnClient(client -> client.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen);
      context.takeScreenshot("astra-sign-probe");
      if (editor) {
         throw new AssertionError("check sign opened the editor");
      }
      context.waitTicks(40);
      int after = context.computeOnClient(client -> com.astra.SignProbeGuard.answeredForTest);
      String sent = context.computeOnClient(client -> com.astra.SignProbeGuard.lastAnswerForTest == null ? "" : String.join(" | ", com.astra.SignProbeGuard.lastAnswerForTest));
      String[] serverLines = new String[1];
      sp.getServer().runOnServer(server -> {
         var be = (SignBlockEntity)server.overworld().getBlockEntity(new BlockPos(44, -60, 42));
         var line = be.getFrontText().getMessage(1, false);
         serverLines[0] = line.getContents() instanceof net.minecraft.network.chat.contents.PlainTextContents p ? p.text() : "(not plain: " + line + ")";
      });
      System.out.println("[astra-test] sign probe answered " + (after - before) + "x: " + sent + " / server line 2: " + serverLines[0]);
      if (after - before != 1 || sent.contains("Open astra") || sent.contains("Astra Client") || sent.contains("Fullbright") || sent.contains("Emotes")
            || !sent.contains("key.astra.open") || !sent.contains("key.meteor-client.open-gui") || !sent.contains("Singleplayer") || !sent.contains("Space")
            || !serverLines[0].contains("key.astra.open")) {
         throw new AssertionError("check sign not answered like vanilla: " + sent + " / " + serverLines[0]);
      }
      System.out.println("[astra-test] sign editor ok");
      // a server that sends hundreds of check signs at once (froze the game while logging each one)
      long t0 = System.currentTimeMillis();
      sp.getServer().runOnServer(server -> {
         var player = server.getPlayerList().getPlayerByName(me);
         var probe = (SignBlockEntity)server.overworld().getBlockEntity(new BlockPos(44, -60, 42));
         for (int n = 0; n < 500; n++) {
            probe.setAllowedPlayerEditor(player.getUUID());
            player.openTextEdit(probe, true);
         }
      });
      context.waitTicks(10);
      System.out.println("[astra-test] sign flood 500 handled in " + (System.currentTimeMillis() - t0) + " ms");
   }
}
