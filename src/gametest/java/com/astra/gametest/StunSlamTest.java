package com.astra.gametest;

import com.astra.StunSlamStreak;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * ASTRA_ONLY=stunslam: real stun slams on a second player who holds up a shield (counted, a missed one ends the streak, a mace
 * hit without the axe doesn't count), then the six levels frozen at several moments and the module page.
 * ASTRA_FILM=1: also every frame of all levels (stunfilm-level-frame), for a video.
 */
final class StunSlamTest {
   private static Vec3 spot;

   private StunSlamTest() {
   }

   /** The other player: a real player on the server (without a game behind it) who keeps the shield up. */
   private static ServerPlayer opponent;

   private static void join(net.minecraft.server.MinecraftServer server) {
      try {
         var profile = new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("Opponent".getBytes()), "Opponent");
         Connection connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override
            public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> protocol, T listener) {
            }

            @Override
            public void send(Packet<?> packet) {
            }

            @Override
            public void send(Packet<?> packet, io.netty.channel.ChannelFutureListener listener) {
            }

            @Override
            public void send(Packet<?> packet, io.netty.channel.ChannelFutureListener listener, boolean flush) {
            }
         };
         for (var field : Connection.class.getDeclaredFields()) {
            if (field.getType() == io.netty.channel.Channel.class) {
               field.setAccessible(true);
               field.set(connection, new io.netty.channel.embedded.EmbeddedChannel());
            }
         }

         opponent = new ServerPlayer(server, server.overworld(), profile, ClientInformation.createDefault());
         server.getPlayerList().placeNewPlayer(connection, opponent, CommonListenerCookie.createInitial(profile, false));
         opponent.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
      } catch (ReflectiveOperationException e) {
         throw new AssertionError(e);
      }

      // No client sends its movement: its own tick (using the shield, cooldowns) is run here.
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> {
         if (opponent != null && !opponent.hasDisconnected()) {
            opponent.doTick();
         }
      });
   }

   private static LivingEntity victim(Minecraft mc) {
      for (var p : mc.level.players()) {
         if (p != mc.player) {
            return p;
         }
      }

      throw new AssertionError("no opponent");
   }

   private static void immune(TestSingleplayerContext sp, boolean on) {
      sp.getServer().runOnServer(server -> {
         opponent.setInvulnerable(on);
         opponent.setHealth(opponent.getMaxHealth());
      });
   }

   private static void raiseShield(TestSingleplayerContext sp) {
      sp.getServer().runOnServer(server -> {
         opponent.getCooldowns().removeCooldown(opponent.getCooldowns().getCooldownGroup(opponent.getOffhandItem()));
         opponent.startUsingItem(InteractionHand.OFF_HAND);
      });
   }

   /** Falls onto the opponent; axe first (when wanted), then the mace. missed: they can't be hurt by the smash. */
   private static void slam(ClientGameTestContext context, TestSingleplayerContext sp, boolean axe, boolean missed) {
      sp.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp Opponent %.2f %.2f %.2f 180 0", spot.x, spot.y, spot.z));
      immune(sp, false);
      raiseShield(sp);
      sp.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @a[name=!Opponent,limit=1] %.2f %.2f %.2f 0 80", spot.x, spot.y + 7.5, spot.z - 0.9));
      context.waitTicks(3);
      context.waitFor(mc -> mc.player.getEyePosition().distanceTo(victim(mc).position().add(0, 1.6, 0)) < 2.8 && mc.player.fallDistance > 1.6, 80);
      context.runOnClient(mc -> {
         LivingEntity z = victim(mc);
         if (!z.isBlocking()) {
            throw new AssertionError("the opponent doesn't block");
         }

         if (axe) {
            mc.player.getInventory().setSelectedSlot(0);
            mc.gameMode.attack(mc.player, z);
         }
      });
      if (missed) {
         immune(sp, true);
      }

      context.runOnClient(mc -> {
         mc.player.getInventory().setSelectedSlot(1);
         mc.gameMode.attack(mc.player, victim(mc));
      });
      context.waitTicks(missed ? 40 : 8);
   }

   /** Breaks the shield with the axe and does nothing after it. */
   private static void axeOnly(ClientGameTestContext context, TestSingleplayerContext sp, boolean falling) {
      sp.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp Opponent %.2f %.2f %.2f 180 0", spot.x, spot.y, spot.z));
      immune(sp, false);
      raiseShield(sp);
      sp.getServer().runCommand(String.format(java.util.Locale.ROOT, "tp @a[name=!Opponent,limit=1] %.2f %.2f %.2f 0 %d", spot.x, spot.y + (falling ? 7.5 : 0.0), spot.z - 1.5, falling ? 80 : 0));
      context.waitTicks(8);
      if (falling) {
         context.waitFor(mc -> mc.player.getEyePosition().distanceTo(victim(mc).position().add(0, 1.6, 0)) < 2.8 && mc.player.fallDistance > 1.6, 80);
      }

      context.runOnClient(mc -> {
         if (!victim(mc).isBlocking()) {
            throw new AssertionError("the opponent doesn't block");
         }

         mc.player.getInventory().setSelectedSlot(0);
         mc.gameMode.attack(mc.player, victim(mc));
      });
      context.waitTicks(35);
   }

   private static void expect(ClientGameTestContext context, String what, int streak) {
      int now = context.computeOnClient(mc -> StunSlamStreak.streak());
      System.out.println("[astra-test] stun slam streak, " + what + ": " + now);
      if (now != streak) {
         throw new AssertionError(what + ": streak " + now + ", expected " + streak);
      }
   }

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         var server = sp.getServer();
         server.runCommand("time set 14500");
         server.runCommand("weather clear");
         server.runCommand("gamerule advance_time false");
         server.runCommand("gamerule spawn_mobs false");
         server.runCommand("gamerule fall_damage false");
         server.runCommand("kill @e[type=!player]");
         server.runCommand("gamemode survival @a[name=!Opponent,limit=1]");
         sp.getServer().runOnServer(StunSlamTest::join);
         server.runCommand("gamemode survival @a");
         server.runCommand("execute at @a[name=!Opponent,limit=1] run tp Opponent ~ ~ ~6 180 0");
         server.runCommand("attribute Opponent max_health base set 1000");
         server.runCommand("item replace entity Opponent weapon.offhand with shield");
         server.runCommand("item replace entity Opponent armor.head with netherite_helmet");
         server.runCommand("item replace entity Opponent armor.chest with netherite_chestplate");
         server.runCommand("item replace entity Opponent armor.legs with netherite_leggings");
         server.runCommand("item replace entity Opponent armor.feet with netherite_boots");
         server.runCommand("item replace entity @a[name=!Opponent,limit=1] hotbar.0 with netherite_axe");
         server.runCommand("item replace entity @a[name=!Opponent,limit=1] hotbar.1 with mace");
         context.waitTicks(30);
         context.runOnClient(mc -> {
            spot = victim(mc).position();
            StunSlamStreak.set(true);
            StunSlamStreak.best = 0;
            com.astra.Effects.maceRing = true;
            com.astra.Effects.maceStyle = 11;
         });

         if (System.getenv("ASTRA_FILM") == null) {
            slam(context, sp, false, false);
            expect(context, "mace into the shield without an axe", 0);
            slam(context, sp, true, false);
            expect(context, "first stun slam", 1);
            context.runOnClient(mc -> {
               if (com.astra.WorldFx.activeForTest("mace_moonfall")) {
                  throw new AssertionError("the mace effect plays on top of the stun slam effect");
               }
            });
            context.takeScreenshot("stunslam-real-1");
            slam(context, sp, true, false);
            expect(context, "second stun slam", 2);
            slam(context, sp, true, false);
            expect(context, "third stun slam", 3);
            slam(context, sp, true, true);
            expect(context, "a slam that did no damage", 0);
            slam(context, sp, true, false);
            expect(context, "a new streak", 1);
            axeOnly(context, sp, false);
            expect(context, "a normal axe hit from the ground", 1);
            axeOnly(context, sp, true);
            expect(context, "shield broken while falling, but no smash", 0);
            slam(context, sp, true, false);
            expect(context, "again a new streak", 1);
            server.runCommand("kill @a[name=!Opponent,limit=1]");
            context.waitTicks(10);
            expect(context, "own death", 0);
            context.runOnClient(mc -> mc.player.respawn());
            context.waitTicks(20);
            context.runOnClient(mc -> {
               StunSlamStreak.set(false);
               mc.setScreen(null);
            });
            server.runCommand("item replace entity @a[name=!Opponent,limit=1] hotbar.0 with netherite_axe");
            server.runCommand("item replace entity @a[name=!Opponent,limit=1] hotbar.1 with mace");
            slam(context, sp, true, false);
            expect(context, "module off", 0);
            context.runOnClient(mc -> {
               if (StunSlamStreak.best != 3) {
                  throw new AssertionError("best " + StunSlamStreak.best);
               }

               StunSlamStreak.set(true);
            });
         }

         // --- the looks ---------------------------------------------------------------------------
         server.runCommand("time set 13100");
         context.runOnClient(mc -> {
            com.astra.WorldFx.clear();
            com.astra.Effects.waypoints = false;
         });
         server.runCommand(String.format(java.util.Locale.ROOT, "tp Opponent %.2f %.2f %.2f 180 0", spot.x, spot.y, spot.z));
         server.runCommand("clear @a[name=!Opponent,limit=1]");
         server.runCommand("item replace entity @a[name=!Opponent,limit=1] hotbar.1 with mace");
         context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(1));
         server.runCommand(String.format(java.util.Locale.ROOT, "tp @a[name=!Opponent,limit=1] %.2f %.2f %.2f 0 6", spot.x, spot.y, spot.z - 5.0));
         context.waitTicks(60);
         context.runOnClient(mc -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.gui.getChat().clearMessages(true);
         });
         int[] counts = {1, 2, 3, 5, 7, 10};
         boolean film = System.getenv("ASTRA_FILM") != null;
         for (int l = 1; l <= 6; l++) {
            int count = counts[l - 1];
            context.runOnClient(mc -> {
               StunSlamStreak.resetForTest();
               StunSlamStreak.freezeForTest(0.0);
               StunSlamStreak.showForTest(count, spot);
            });
            if (film) {
               for (int i = 0; i < 48; i++) {
                  double s = i / 20.0;
                  context.runOnClient(mc -> StunSlamStreak.freezeForTest(s));
                  context.waitTicks(1);
                  context.takeScreenshot(String.format("stunfilm-%d-%02d", l, i));
               }
            } else {
               for (double s : new double[]{0.06, 0.2, 0.45, 0.9}) {
                  context.runOnClient(mc -> StunSlamStreak.freezeForTest(s));
                  context.waitTicks(1);
                  context.takeScreenshot("stunslam-" + l + "-" + s);
               }
            }
         }

         if (!film) {
            // By day, and as close as you really stand after a slam.
            server.runCommand("time set noon");
            server.runCommand(String.format(java.util.Locale.ROOT, "tp @a[name=!Opponent,limit=1] %.2f %.2f %.2f 0 25", spot.x, spot.y, spot.z - 1.8));
            context.waitTicks(20);
            for (int l : new int[]{1, 4, 6}) {
               context.runOnClient(mc -> {
                  StunSlamStreak.resetForTest();
                  StunSlamStreak.freezeForTest(0.2);
                  StunSlamStreak.showForTest(counts[l - 1], spot);
               });
               context.waitTicks(1);
               context.takeScreenshot("stunslam-close-" + l);
            }

            context.runOnClient(mc -> {
               StunSlamStreak.freezeForTest(-1.0);
               StunSlamStreak.resetForTest();
               mc.setScreen(new com.astra.gui.AstraScreen(null));
            });
            context.waitTicks(5);
            context.runOnClient(mc -> ((com.astra.gui.AstraScreen)mc.screen).openModuleForTest("Stun Slam Streak"));
            context.waitTicks(25);
            context.takeScreenshot("stunslam-page");
            context.runOnClient(mc -> mc.setScreen(null));
         }

         context.runOnClient(mc -> {
            StunSlamStreak.freezeForTest(-1.0);
            StunSlamStreak.resetForTest();
         });
      }
   }
}
