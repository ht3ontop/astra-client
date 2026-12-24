package com.astra.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;

/**
 * ASTRA_ONLY=emotejoints: every emote (or the ids in ASTRA_EMOTES, comma separated) on three players at once,
 * frozen at exact moments (Emotes.testTime): you from the front (third person front view), a stand-in from the
 * side and a slim-armed stand-in at three quarters. You wear armour and hold a sword, so items and armour are
 * checked too. Screenshots: ej-&lt;id&gt;-&lt;n&gt; (tools/emote_sheet.py turns them into one sheet per emote).
 * ASTRA_EMOTE_FRAMES = frames per emote (default 6).
 */
final class EmoteJointsTest {
   private EmoteJointsTest() {
   }

   static void run(ClientGameTestContext context) {
      String only = System.getenv("ASTRA_EMOTES");
      List<String> ids = new ArrayList<>();
      if (only != null && !only.isBlank()) {
         for (String s : only.split(",")) {
            if (!s.isBlank()) {
               ids.add(s.trim());
            }
         }
      } else {
         for (com.astra.Emotes.Emote e : com.astra.Emotes.ALL) {
            ids.add(e.id());
         }
      }

      int frames = Integer.getInteger("astra.emoteFrames", 6);
      String fe = System.getenv("ASTRA_EMOTE_FRAMES");
      if (fe != null && !fe.isBlank()) {
         frames = Integer.parseInt(fe.trim());
      }

      UUID side = UUID.fromString("6d1f6a52-3a51-4b7e-9d5e-2f6a0e1c0b01");
      UUID[] slim = {null};
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("time set noon");
         sp.getServer().runCommand("gamerule doDaylightCycle false");
         sp.getServer().runCommand("item replace entity @a armor.chest with iron_chestplate");
         sp.getServer().runCommand("item replace entity @a armor.feet with golden_boots");
         sp.getServer().runCommand("item replace entity @a weapon.mainhand with diamond_sword");
         context.waitTicks(20);
         context.runOnClient(client -> {
            com.astra.Effects.emoteHideItems = false;
            com.astra.Effects.emoteHideCosmetics = false;
            com.astra.Effects.emoteFirstPerson = false;
            client.getWindow().setWindowed(1280, 720);
            client.options.hideGui = true;
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            var me = client.player;
            me.setYRot(0.0F);
            me.setXRot(0.0F);
            me.yBodyRot = 0.0F;
            me.yBodyRotO = 0.0F;
            me.yHeadRot = 0.0F;
            me.yHeadRotO = 0.0F;
            // a stand-in seen from the side, one with slim arms at three quarters
            UUID s = null;
            for (int i = 0; i < 400 && s == null; i++) {
               UUID u = new UUID(0x51D0000000000000L + i, 0x1234L + i * 7919L);
               if (net.minecraft.client.resources.DefaultPlayerSkin.get(u).model() == net.minecraft.world.entity.player.PlayerModelType.SLIM) {
                  s = u;
               }
            }

            slim[0] = s;
            var a = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(side, "Side"));
            a.snapTo(me.getX() + 1.9, me.getY(), me.getZ() + 0.6, 90.0F, 0.0F);
            a.yBodyRot = 90.0F;
            a.yHeadRot = 90.0F;
            client.level.addEntity(a);
            var b = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(s, "Slim"));
            b.snapTo(me.getX() - 1.9, me.getY(), me.getZ() + 0.6, -35.0F, 0.0F);
            b.yBodyRot = -35.0F;
            b.yHeadRot = -35.0F;
            client.level.addEntity(b);
         });
         context.waitTicks(10);
         for (String id : ids) {
            com.astra.Emotes.Emote e = com.astra.Emotes.byId(id);
            if (e == null) {
               System.out.println("[astra-test] emotejoints unknown " + id);
               continue;
            }

            context.runOnClient(client -> {
               com.astra.Emotes.testTime = 0.0F;
               com.astra.Emotes.playForTest(client.player.getUUID(), e);
               com.astra.Emotes.playForTest(side, e);
               com.astra.Emotes.playForTest(slim[0], e);
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            float len = e.seconds();
            float span = Math.min(len - 0.4F, Math.max(3.0F, Math.min(len, 8.0F)));
            for (int n = 0; n < frames; n++) {
               float t = 0.45F + (span - 0.45F) * n / Math.max(1, frames - 1);
               context.runOnClient(client -> com.astra.Emotes.testTime = t);
               context.waitTicks(2);
               context.takeScreenshot("ej-" + id + "-" + n);
            }

            context.runOnClient(client -> {
               com.astra.Emotes.testTime = -1.0F;
               com.astra.Emotes.playForTest(client.player.getUUID(), null);
               com.astra.Emotes.playForTest(side, null);
               com.astra.Emotes.playForTest(slim[0], null);
            });
            context.waitTicks(2);
         }

         context.runOnClient(client -> client.options.hideGui = false);
      }
   }
}
