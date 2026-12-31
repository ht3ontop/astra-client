package com.astra.gametest;

import com.astra.Cosmetics;
import com.astra.Effects;
import com.astra.KillEffects;
import com.astra.MenuTheme;
import com.astra.gui.AstraScreen;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.world.phys.Vec3;

/**
 * Boots the real client and screenshots the things a player sees: cosmetics from behind and from the
 * front, every menu tab, a second theme, the pause menu and a few kill effects. It also times frames
 * with the cosmetics page open, which used to drop to single-digit FPS.
 *
 * ./gradlew runClientGameTest   (screenshots land in build/run/clientGameTest/screenshots)
 */
public final class CosmeticsGameTest implements FabricClientGameTest {
   private static final int[][] SETS = {
      // cape, hat, wings, trail
      {9075, 9159, 9402, 9330},
      {9032, 9161, 9409, 9331},
      {9080, 9162, 9403, 9332},
      {9074, 9163, 9417, 9302},
      {9048, 9160, 9404, 9333},
   };

   /** ASTRA_ONLY from the environment, or from the file astra_only.txt in the project (the env var doesn't always reach the game on Windows). */
   private static String only() {
      String v = System.getenv("ASTRA_ONLY");
      if (v != null && !v.isEmpty()) {
         return v;
      }

      try {
         java.nio.file.Path f = java.nio.file.Path.of("C:/Users/ht3ontop/Claude/medc/astra_only.txt");
         if (!java.nio.file.Files.exists(f)) {
            f = java.nio.file.Path.of("astra_only.txt");
         }

         return java.nio.file.Files.exists(f) ? java.nio.file.Files.readString(f).trim() : null;
      } catch (Exception e) {
         return null;
      }
   }

   @Override
   public void runTest(ClientGameTestContext context) {
      // The test drives every screen itself, standing in for you: ScreenGuard (chat / inventory don't close without a
      // key or click from you) would otherwise keep them open after context.setScreen(() -> null) and hide later
      // screenshots. Only the screenguard mode checks the guard itself.
      if (!"screenguard".equals(only())) {
         net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(client -> com.astra.ScreenGuard.input());
      }
      // ASTRA_ONLY=bench: repeatable performance benchmark (PerfBench): frame times, allocations, tick time, Astra's share, menus.
      if ("profshot".equals(only())) {
         PerfBench.profilesShots(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=macefx2 (or azbmace): real mace smashes with the second set of mace effects (MaceArtTest).
      if ("macefx2".equals(only()) || "azbmace".equals(only())) {
         MaceArtTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=borderless: Fullscreen Mode Borderless / Exclusive, window checks and FPS in both (BorderlessTest).
      if ("borderless".equals(only())) {
         context.runOnClient(client -> com.astra.Effects.lagSpikeGuard = false);
         BorderlessTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=killfx25: the seven 2.5 kill effects, played on a killed armor stand (KillFx25Test).
      if ("killfx25".equals(only())) {
         context.runOnClient(client -> com.astra.Effects.lagSpikeGuard = false);
         KillFx25Test.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=styleedge: inventory style Apply with a pack above Astra's, Astra's pack off, a missing style (StyleEdgeTest).
      if ("styleedge".equals(only())) {
         context.runOnClient(client -> com.astra.Effects.lagSpikeGuard = false);
         StyleEdgeTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=stylestuck: Apply of inventory styles while another mod's overlay stays up (StyleStuckOverlayTest).
      if ("stylestuck".equals(only())) {
         context.runOnClient(client -> com.astra.Effects.lagSpikeGuard = false);
         StyleStuckOverlayTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=styleapplyall: every Looks style applied and checked on the GPU (StyleApplyAllTest).
      if ("styleapplyall".equals(only())) {
         context.runOnClient(client -> com.astra.Effects.lagSpikeGuard = false);
         StyleApplyAllTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=updsig: the auto-updater's release signature check (UpdateSigTest), signed / tampered / missing sig.
      if ("updsig".equals(only())) {
         java.util.List<String> fails;
         try {
            fails = UpdateSigTest.run(null);
         } catch (Exception e) {
            throw new AssertionError("updsig: " + e, e);
         }

         if (!fails.isEmpty()) {
            throw new AssertionError("updsig failed: " + fails);
         }

         System.out.println("[astra-test] updsig ALL PASSED");
         return;
      }

      // ASTRA_ONLY=wishes: watermark switch, module hold keys, Style Combos first, Design colours (ClientWishesTest).
      // ASTRA_ONLY=armortext: Armor HUD Hotbar and Simple styles with durability in percent and as a number.
      if ("armortext".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            sp.getServer().runCommand("gamemode survival @a");
            context.waitTicks(10);
            context.runOnClient(client -> {
               net.minecraft.world.item.Item[] it = {net.minecraft.world.item.Items.DIAMOND_HELMET, net.minecraft.world.item.Items.DIAMOND_CHESTPLATE, net.minecraft.world.item.Items.NETHERITE_LEGGINGS, net.minecraft.world.item.Items.IRON_BOOTS};
               net.minecraft.world.entity.EquipmentSlot[] sl = {net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};
               float[] dmg = {0.0F, 0.35F, 0.7F, 0.93F};
               for (int i = 0; i < 4; i++) {
                  var st = new net.minecraft.world.item.ItemStack(it[i]);
                  st.setDamageValue(Math.round(st.getMaxDamage() * dmg[i]));
                  client.player.setItemSlot(sl[i], st);
               }
               client.player.setXRot(-20.0F);
               Effects.armorHud = true;
            });
            String[][] cases = {{"4", "0", "hotbar-percent"}, {"4", "1", "hotbar-number"}, {"5", "0", "simple-percent"}, {"5", "1", "simple-number"}, {"4", "2", "hotbar-bar"}};
            for (String[] c : cases) {
               context.runOnClient(client -> {
                  Effects.armorHudMode = Integer.parseInt(c[0]);
                  Effects.armorHudText = Integer.parseInt(c[1]);
               });
               context.waitTicks(6);
               context.takeScreenshot("armortext-" + c[2]);
            }
            context.runOnClient(client -> {
               Effects.armorHud = false;
               Effects.armorHudMode = 0;
               Effects.armorHudText = 2;
            });
         }
         return;
      }

      // ASTRA_ONLY=pinset: Settings with "Check for update" and "Check for rank" pinned at the very top.
      if ("pinset".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.setScreen(() -> new AstraScreen(null));
            context.waitForScreen(AstraScreen.class);
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("SETTINGS", null));
            context.waitTicks(10);
            context.takeScreenshot("pinset-settings");
         }
         return;
      }

      if ("wishes".equals(only())) {
         ClientWishesTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=combotweaks: GUI Tweaks saved in and put back by style combos (ComboGuiTweaksTest).
      if ("combotweaks".equals(only())) {
         ComboGuiTweaksTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=quickstart: the first-start quick start guide and the guided tour (QuickStartTest).
      if ("quickstart".equals(only())) {
         QuickStartTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      if ("bench".equals(only())) {
         PerfBench.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=emotejoints: every emote frozen at exact moments on three players (EmoteJointsTest); runs first, on its own.
      if ("emotejoints".equals(only())) {
         context.waitFor(client -> client.getOverlay() == null);
         context.runOnClient(client -> com.astra.Effects.lagSpikeGuard = false);
         EmoteJointsTest.run(context);
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      if (!"lag".equals(only())) {
         // The test client uses a copy of the real settings; the file checks read right after writing, so save straight away.
         context.runOnClient(client -> com.astra.Effects.lagSpikeGuard = false);
      }
      context.runOnClient(client -> {
         if (Cosmetics.ofKind("wings").size() < 5 || Cosmetics.ofKind("cape").stream().noneMatch(c -> c.id() == 9048)) {
            throw new AssertionError("Built-in cosmetics didn't load: " + Cosmetics.all().size());
         }

         // Someone else on a server who wears nothing: this crashed the game on joining once.
         for (String kind : Cosmetics.KINDS) {
            if (Cosmetics.worn(java.util.UUID.randomUUID(), kind) != null) {
               throw new AssertionError("A stranger wears a " + kind);
            }
         }
      });

      if ("newpanels".equals(only())) {
         // ASTRA_ONLY=newpanels: menu panels (PanelBase) in Glass / Graphite / Classic, Watch Together at 1280x720 and 854x480.
         context.waitFor(client -> client.getOverlay() == null);
         newPanelShots(context);
         return;
      }

      if ("guihunt".equals(only())) {
         // ASTRA_ONLY=guihunt: every menu page in all three looks, from the title screen (no world) and in a world, at two window sizes.
         context.waitFor(client -> client.getOverlay() == null);
         guiHuntShots(context);
         return;
      }

      if ("studiostyle".equals(only())) {
         // ASTRA_ONLY=studiostyle: every studio screen (and the tour) in Glass / Graphite (new font) and Classic.
         context.waitFor(client -> client.getOverlay() == null);
         studioStyleShots(context);
         return;
      }

      if ("notices".equals(only())) {
         // ASTRA_ONLY=notices: the start-up announcement / vote / survey window (fake notices, no network) in all three looks.
         context.waitFor(client -> client.getOverlay() == null);
         noticeShots(context);
         return;
      }

      if ("newstyle".equals(only())) {
         // ASTRA_ONLY=newstyle: screens and popups restyled to the Glass / Graphite look (and Classic unchanged).
         context.waitFor(client -> client.getOverlay() == null);
         newStyleShots(context);
         return;
      }

      if ("scroll".equals(only())) {
         // ASTRA_ONLY=scroll: smooth scrolling on a few pages, and clicks after scrolling hit what is drawn (ScrollTest).
         context.waitFor(client -> client.getOverlay() == null);
         ScrollTest.run(context);
         return;
      }

      if ("loadwings".equals(only())) {

         // ASTRA_ONLY=loadwings: the new launch / reload screens and the Noir wings (on you and in the wardrobe).
         context.waitFor(client -> client.getOverlay() == null);
         loadWingsShots(context);
         return;
      }

      if ("styleupdate".equals(only())) {
         // ASTRA_ONLY=styleupdate: 3D crystals, Blast Prot / Prot glint, Drop Guard Alt+click, duel-server kill on Minimal, /astra looks.
         context.waitFor(client -> client.getOverlay() == null);
         StyleUpdateTest.run(context);
         return;
      }

      if ("blastglint".equals(only())) {
         // ASTRA_ONLY=blastglint: Steady Blast Protection glow off / on, on armour stands, the player and in the preview.
         context.waitFor(client -> client.getOverlay() == null);
         BlastGlintTest.run(context);
         return;
      }

      if ("armorprev".equals(only())) {
         // ASTRA_ONLY=armorprev: Armor Glint module preview, studio glint settings, Looks armour and glint cards.
         context.waitFor(client -> client.getOverlay() == null);
         ArmorPreviewTest.run(context);
         return;
      }

      if ("azbsounds".equals(only())) {
         // ASTRA_ONLY=azbsounds: Looks > Sound Packs - Astra's own sound, your own pack and Off go into the game (AzbSoundsTest).
         context.waitFor(client -> client.getOverlay() == null);
         AzbSoundsTest.run(context);
         return;
      }

      if ("corefix".equals(only())) {
         // ASTRA_ONLY=corefix: config sync keeps caches, My Packs self-add, unreadable settings kept (CoreFixTest).
         context.waitFor(client -> client.getOverlay() == null);
         CoreFixTest.run(context);
         return;
      }

      if ("announce".equals(only())) {
         // ASTRA_ONLY=announce: an admin announcement and a private Astra message arriving in chat, once per id (AnnounceTest).
         context.waitFor(client -> client.getOverlay() == null);
         AnnounceTest.run(context);
         return;
      }

      if ("staffrank".equals(only())) {
         // ASTRA_ONLY=staffrank: Owner / Admin next to the nametag and in chat, group emotes gone (StaffRankTest).
         context.waitFor(client -> client.getOverlay() == null);
         StaffRankTest.run(context);
         return;
      }

      if ("crashfix".equals(only())) {
         // ASTRA_ONLY=crashfix: tab list lookup off the game thread, saving a locked file (CrashFixTest).
         context.waitFor(client -> client.getOverlay() == null);
         CrashFixTest.run(context);
         return;
      }

      if ("noprocess".equals(only())) {
         // ASTRA_ONLY=noprocess: clipboard, media sessions, app volume, hardware id without helper programs (NoProcessTest).
         context.waitFor(client -> client.getOverlay() == null);
         NoProcessTest.run(context);
         return;
      }

      // Key O opens the astra menu on the title screen and in the server list too.
      // The test's own screenshots land in the screenshots folder: no preview popping up in them.
      context.runOnClient(client -> {
         com.astra.Effects.screenshotPreview = false;
         // The drawn effects (the tests look for them); "Minecraft particles" is tried on its own.
         com.astra.Effects.vanillaFx = false;
      });
      context.waitFor(client -> client.getOverlay() == null);
      // ASTRA_ONLY=watch: Watch Together plays a YouTube video (menu picture), then the screen goes on a wall (projector).
      if ("watch".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("fill -8 -60 -10 8 -48 -10 minecraft:stone");
            sp.getServer().runCommand("tp @a 0 -60 0 180 -10");
            context.waitTicks(20);
            // The dev client doesn't register with the backend by itself: do it here (backend calls need it).
            context.runOnClient(client -> {
               try {
                  var m = com.astra.Stats.class.getDeclaredMethod("badgeSecret");
                  m.setAccessible(true);
                  String body = "{\"uuid\":\"" + client.getUser().getProfileId() + "\",\"secret\":\"" + m.invoke(null) + "\",\"name\":\"" + client.getUser().getName() + "\"}";
                  var res = java.net.http.HttpClient.newHttpClient().send(java.net.http.HttpRequest.newBuilder(java.net.URI.create(com.astra.Backend.URL + "/api/badge/register"))
                     .header("content-type", "application/json").POST(java.net.http.HttpRequest.BodyPublishers.ofString(body)).build(), java.net.http.HttpResponse.BodyHandlers.ofString());
                  System.out.println("[astra-test] watch register: " + res.statusCode() + " " + res.body());
               } catch (Exception e) {
                  System.out.println("[astra-test] watch register failed: " + e);
               }
            });
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               com.astra.WatchTogether.start("https://www.youtube.com/watch?v=aqz-KE-bpKQ");
            });
            context.waitTicks(5);
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_WATCH));
            for (int i = 0; i < 40; i++) {
               context.waitTicks(20);
               boolean done = context.computeOnClient(client -> com.astra.WatchTogether.active() && com.astra.WatchTogether.frame() != null);
               if (i % 5 == 0 || done) {
                  String st = context.computeOnClient(client -> "active=" + com.astra.WatchTogether.active() + " code=" + com.astra.WatchTogether.code()
                     + " status=" + com.astra.WatchTogether.status() + " hint=" + com.astra.WatchTogether.hint() + " t=" + com.astra.WatchTogether.now());
                  System.out.println("[astra-test] watch " + i + "s: " + st + " :: " + com.astra.browser.BrowserHost.debug());
               }

               if (done) {
                  break;
               }
            }

            context.waitTicks(200);
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_WATCH));
            context.waitTicks(5);
            context.takeScreenshot("watch-menu");
            System.out.println("[astra-test] watch menu: t=" + context.computeOnClient(client -> com.astra.WatchTogether.now() + " hint=" + com.astra.WatchTogether.hint()));
            context.runOnClient(client -> client.setScreen(null));
            context.waitTicks(10);
            context.takeScreenshot("watch-hud-window");
            String placed = context.computeOnClient(client -> com.astra.WatchTogether.placeOnWall());
            System.out.println("[astra-test] watch wall: " + placed + " " + context.computeOnClient(client -> String.valueOf(com.astra.WatchTogether.wall())));
            context.waitTicks(60);
            context.takeScreenshot("watch-wall");
            context.runOnClient(client -> com.astra.WatchTogether.resizeWall(12, 7));
            context.runOnClient(client -> client.player.setXRot(-15.0F));
            context.waitTicks(100);
            context.takeScreenshot("watch-wall-big");
            System.out.println("[astra-test] watch end: t=" + context.computeOnClient(client -> com.astra.WatchTogether.now() + " playing=" + com.astra.WatchTogether.playing()));
            context.runOnClient(client -> {
               com.astra.WatchTogether.removeWall();
               com.astra.WatchTogether.leave();
            });
            context.waitTicks(10);
         }
         return;
      }

      //#if MC >= 26.1
      //$$ // 26.x asks about the friends list once on the first start; that dialog comes after the title screen.
      //$$ int[] ticks = {0};
      //$$ context.waitFor(client -> client.gui.screen() instanceof net.minecraft.client.gui.screens.friends.FriendsListConfirmScreen || ++ticks[0] > 100);
      //#endif
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      context.waitTicks(5);
      context.takeScreenshot("astra-title-screen");
      // "GUI: Normal" switch (if the title screen still has it): Minecraft's own title screen, then back to Astra's.
      if (false) { // the "GUI: Normal" switch is gone since 2.2.4 (Astra's title screen is always on)
      // "GUI: Normal" switch: Minecraft's own title screen, then back to Astra's.
      context.runOnClient(client -> {
         var toggle = net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen).stream()
            .filter(b -> b.getMessage().getString().startsWith("GUI: ")).findFirst().orElseThrow(() -> new AssertionError("no GUI switch on the title screen"));
         ((net.minecraft.client.gui.components.Button)toggle).onPress(null);
         if (com.astra.Effects.customTitle) {
            throw new AssertionError("GUI switch didn't switch");
         }
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-title-normal-gui");
      context.runOnClient(client -> {
         int[] c = com.astra.gui.TitleWardrobe.cardForTest();
         if (c == null) {
            throw new AssertionError("No wardrobe card on the normal title screen");
         }
         if (!com.astra.gui.TitleWardrobe.click(client.screen, c[0] + c[2] / 2.0, c[1] + c[3] - 14)) {
            throw new AssertionError("The Wardrobe button didn't take the click (normal GUI)");
         }
         if (!(client.screen instanceof AstraScreen)) {
            throw new AssertionError("Wardrobe didn't open from the normal title screen: " + client.screen);
         }
      });
      }
      context.waitTicks(3);
      context.runOnClient(client -> {
         com.astra.Effects.customTitle = true;
         client.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
      });
      context.waitTicks(5);
      // Every aurora scene once (the default rotates through them).
      for (int sc = 1; sc <= 2; sc++) {
         int scene = sc;
         context.runOnClient(client -> com.astra.MenuTheme.titleScene = scene);
         context.waitTicks(2);
         context.takeScreenshot("astra-title-scene-" + sc);
      }
      context.runOnClient(client -> com.astra.MenuTheme.titleScene = 0);
      // Wardrobe card right of the buttons: its button opens Astra's wardrobe.
      context.waitFor(client -> client.getOverlay() == null, 1200);
      context.waitTicks(5);
      context.takeScreenshot("astra-title-wardrobe");
      context.runOnClient(client -> {
         int[] c = com.astra.gui.TitleWardrobe.cardForTest();
         if (c == null) {
            throw new AssertionError("No wardrobe card on the title screen");
         }
         if (!com.astra.gui.TitleWardrobe.click(client.screen, c[0] + c[2] / 2.0, c[1] + c[3] - 14)) {
            throw new AssertionError("The Wardrobe button didn't take the click");
         }
      });
      context.waitTicks(3);
      context.takeScreenshot("astra-title-wardrobe-opened");
      context.runOnClient(client -> {
         if (!(client.screen instanceof AstraScreen)) {
            throw new AssertionError("Wardrobe didn't open the Astra menu: " + client.screen);
         }
      });
      // Astra's menu keeps GUI scale 2 whatever the game's GUI scale is (here 1).
      int oldScale = context.computeOnClient(client -> client.options.guiScale().get());
      context.runOnClient(client -> client.options.guiScale().set(1));
      context.runOnClient(client -> client.resizeDisplay());
      context.waitTicks(2);
      context.setScreen(() -> new AstraScreen(null));
      context.waitTicks(3);
      context.runOnClient(client -> {
         int fb = client.getWindow().getWidth();
         int scaled = client.getWindow().getGuiScaledWidth();
         if (Math.abs(scaled - Math.ceil(fb / 2.0)) > 1) {
            throw new AssertionError("Astra menu isn't at GUI scale 2 with GUI scale 1: " + scaled + " of " + fb);
         }
      });
      context.takeScreenshot("astra-menu-scale-fixed");
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      context.waitTicks(3);
      context.runOnClient(client -> {
         int fb = client.getWindow().getWidth();
         if (client.getWindow().getGuiScaledWidth() != fb) {
            throw new AssertionError("Title screen didn't go back to GUI scale 1: " + client.getWindow().getGuiScaledWidth());
         }
      });
      context.runOnClient(client -> client.options.guiScale().set(oldScale));
      context.runOnClient(client -> client.resizeDisplay());
      context.waitTicks(2);
      if (TrailsTest.run(context)) {
         return;
      }

      if (RendersTest.run(context)) {
         return;
      }

      if (LunarModulesTest.run(context)) {
         return;
      }

      // ASTRA_ONLY=keybinds: how fast is Options > Controls > Key Binds? (prints the frames per second)
      if ("keybinds".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(null, client.options)));
            context.waitTicks(100);
            context.runOnClient(client -> System.out.println("ASTRA-KEYBINDS fps=" + client.getFps() + " binds=" + client.options.keyMappings.length));
            context.takeScreenshot("astra-keybinds");
            context.runOnClient(client -> client.setScreen(null));
         }

         return;
      }

      // ASTRA_ONLY=stunslam: Stun Slam Streak: real slams on a blocking player, then every level frozen at several moments (StunSlamTest).
      if ("stunslam".equals(only())) {
         StunSlamTest.run(context);
         return;
      }

      // ASTRA_ONLY=edlefx: Obsidian Cut, Moonfall and Silver Moment frozen at several moments (EdleFxTest).
      if ("edlefx".equals(only())) {
         EdleFxTest.run(context);
         return;
      }

      // ASTRA_ONLY=critrise: real crits on a husk with each new rise crit style (CritStylesTest).
      if ("critrise".equals(only())) {
         context.runOnClient(client -> com.astra.Effects.lagSpikeGuard = false);
         CritStylesTest.run(context);
         return;
      }

      // ASTRA_ONLY=prestige: the six prestige cosmetics on you (back / front / side, a few animation times) and their Wardrobe cards.
      if ("prestigearmor".equals(only())) {
         PrestigeTest.armour(context);
         return;
      }

      if ("prestige".equals(only())) {
         PrestigeTest.run(context);
         return;
      }


      // ASTRA_ONLY=styles3d: the imported head / back / aura models on your own player, third person from the front.
      if ("styles3d".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            Object[][] shots = {{"hat", 9900, "void-crown"}, {"hat", 9906, "halo"}, {"hat", 9908, "strawhat"}, {"hat", 9910, "kitsune"},
               {"back", 9912, "dragon-wings"}, {"back", 9917, "penguin"}, {"aura", 9918, "spirit-dragon"}, {"aura", 9921, "planets"}};
            for (Object[] shot : shots) {
               context.runOnClient(client -> {
                  for (String k : new String[]{"hat", "back", "aura"}) {
                     Cosmetics.pick(k, 0);
                  }

                  Cosmetics.pick((String)shot[0], (Integer)shot[1]);
               });
               context.waitTicks(25);
               context.takeScreenshot("styles3d-" + shot[2]);
            }

            context.runOnClient(client -> {
               for (String k : new String[]{"hat", "back", "aura"}) {
                  Cosmetics.pick(k, 0);
               }

               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         return;
      }

      // ASTRA_ONLY=animcapes: Astra's own animated capes (tools/make_anim_capes.py) without the server: the zips from
      // build/anim_capes are put in AnimCapes' cache (as if downloaded), then each cape is worn in third person and shot
      // three times 1/4 s apart. One cape is shown first without its frames: the still picture from the jar stands in.
      if ("animcapes".equals(only())) {
         java.nio.file.Path zips = java.nio.file.Path.of(System.getProperty("astra.animcapes", "C:/Users/ht3ontop/Claude/medc/build/anim_capes"));
         java.nio.file.Path cache = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra/anim_capes");
         java.util.List<Cosmetics.Cosmetic> capes = new java.util.ArrayList<>();
         for (Cosmetics.Cosmetic c : Cosmetics.all()) {
            if (com.astra.styles.AnimCapes.is(c)) {
               capes.add(c);
            }
         }
         System.out.println("[astra-test] animcapes: " + capes.size() + " animated capes in the list");
         String stillKey = capes.isEmpty() ? "" : capes.get(0).data().get("anim_cape").getAsString();
         java.util.function.Consumer<Cosmetics.Cosmetic> seed = c -> {
            String key = c.data().get("anim_cape").getAsString();
            java.nio.file.Path zip = zips.resolve(key + ".zip");
            java.nio.file.Path dir = cache.resolve(key);
            try {
               byte[] bytes = java.nio.file.Files.readAllBytes(zip);
               String sha = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
               boolean ok = sha.equals(c.data().get("sha256").getAsString()) && bytes.length == c.data().get("size").getAsLong();
               java.nio.file.Files.createDirectories(dir);
               int n = 0;
               try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(bytes))) {
                  java.util.zip.ZipEntry e;
                  while ((e = in.getNextEntry()) != null) {
                     if (e.getName().matches("f[0-9]{2}\\.jpg")) {
                        java.nio.file.Files.write(dir.resolve(e.getName()), in.readAllBytes());
                        n++;
                     }
                  }
               }
               java.nio.file.Files.writeString(dir.resolve("sha256"), c.data().get("sha256").getAsString());
               System.out.println("[astra-test] animcapes seed " + key + " frames=" + n + " shaMatchesIndex=" + ok);
            } catch (Exception ex) {
               System.out.println("[astra-test] animcapes seed " + key + " failed " + ex);
            }
         };
         try {
            for (Cosmetics.Cosmetic c : capes) {
               String key = c.data().get("anim_cape").getAsString();
               // a clean cache: nothing left over from an earlier run
               java.nio.file.Path dir = cache.resolve(key);
               if (java.nio.file.Files.isDirectory(dir)) {
                  try (var files = java.nio.file.Files.list(dir)) {
                     for (java.nio.file.Path f : files.toList()) {
                        java.nio.file.Files.delete(f);
                     }
                  }
               }
               if (!key.equals(stillKey)) {
                  seed.accept(c);
               }
            }
         } catch (Exception ex) {
            System.out.println("[astra-test] animcapes cache failed " + ex);
         }

         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               client.options.hideGui = true;
               if (client.player != null) {
                  client.player.setYRot(180F);
                  client.player.setXRot(10F);
               }
            });
            if (!capes.isEmpty()) {
               Cosmetics.Cosmetic first = capes.get(0);
               context.runOnClient(client -> {
                  Cosmetics.preview = first;
                  Cosmetics.capeTexture(first);
               });
               context.waitTicks(60);
               context.runOnClient(client -> System.out.println("[astra-test] animcapes still " + stillKey + " width=" + Cosmetics.capeSheetWidth(first)
                  + " texture=" + Cosmetics.capeTexture(first)));
               context.takeScreenshot("animcapes-00-still-" + stillKey);
            }

            for (int i = 1; i < capes.size(); i++) {
               Cosmetics.Cosmetic c = capes.get(i);
               String key = c.data().get("anim_cape").getAsString();
               context.runOnClient(client -> {
                  Cosmetics.preview = c;
                  Cosmetics.capeTexture(c);
               });
               boolean[] ok = {true};
               try {
                  context.waitFor(cl -> Cosmetics.capeSheetWidth(c) == com.astra.styles.AnimCapes.SHEET, 400);
               } catch (Throwable th) {
                  ok[0] = false;
               }
               System.out.println("[astra-test] animcapes " + key + " animated=" + ok[0]);
               context.waitTicks(4);
               for (int shot = 0; shot < 3; shot++) {
                  context.takeScreenshot(String.format("animcapes-%02d-%s-%d", i, key, shot));
                  context.waitTicks(5);
               }
            }

            // the first one again, now with its frames (it failed once: AnimCapes waits 30 s before it tries again)
            if (!capes.isEmpty()) {
               Cosmetics.Cosmetic first = capes.get(0);
               seed.accept(first);
               context.runOnClient(client -> Cosmetics.preview = first);
               boolean[] ok = {true};
               try {
                  context.waitFor(cl -> Cosmetics.capeSheetWidth(first) == com.astra.styles.AnimCapes.SHEET, 1000);
               } catch (Throwable th) {
                  ok[0] = false;
               }
               System.out.println("[astra-test] animcapes " + stillKey + " animated=" + ok[0]);
               for (int shot = 0; shot < 3; shot++) {
                  context.takeScreenshot(String.format("animcapes-%02d-%s-%d", capes.size(), stillKey, shot));
                  context.waitTicks(5);
               }
            }

            // the Wardrobe cards
            context.runOnClient(client -> {
               Cosmetics.preview = null;
               client.options.hideGui = false;
               AstraScreen a = new AstraScreen(null);
               client.setScreen(a);
               a.openGroup(com.astra.Group.COSMETIC_CAPES);
            });
            context.waitTicks(60);
            context.takeScreenshot("animcapes-wardrobe");
            context.runOnClient(client -> {
               client.setScreen(null);
               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         return;
      }

      // ASTRA_ONLY=mccape: an original Minecraft cape (fetched from Mojang) on your own player, from behind.
      if ("mccape".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               Cosmetics.pick("cape", 9950);
            });
            context.waitTicks(160);
            context.runOnClient(client -> {
               var c = Cosmetics.byId(9950);
               System.out.println("[astra-test] mc cape: isMc=" + Cosmetics.isMcCape(c) + " texture=" + Cosmetics.capeTexture(c) + " ownerOnly=" + !com.astra.Vip.owner());
            });
            context.takeScreenshot("mccape-2011");
            context.runOnClient(client -> {
               Cosmetics.pick("cape", 0);
               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         return;
      }

      // ASTRA_ONLY=titlevanilla: the title screen (vanilla buttons, other mods' icon buttons lined up) in all three looks at
      // 1280x720 and 854x480. Run with ASTRA_EXTRA_MODS=<folder with IAS, ToadLib, Mod Menu> to see the player's real mods.
      if ("titlevanilla".equals(only())) {
         context.waitFor(client -> client.getOverlay() == null);
         String[] looks = {"glass", "graphite", "classic"};
         for (int[] size : new int[][]{{1280, 720}, {854, 480}}) {
            for (int look = 0; look < 3; look++) {
               int lk = look;
               context.runOnClient(client -> {
                  client.getWindow().setWindowed(size[0], size[1]);
                  client.options.guiScale().set(0);
                  client.resizeDisplay();
                  com.astra.MenuTheme.menuLook = lk;
                  com.astra.Effects.customTitle = true;
                  com.astra.Effects.titleWardrobe = true;
                  client.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
                  if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("modmenu")) {
                     // Like Mod Menu: "Mods" in place of Realms.
                     var list = net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen);
                     for (int i = 0; i < list.size(); i++) {
                        if (list.get(i) instanceof net.minecraft.client.gui.components.AbstractWidget r && com.astra.GlassMenus.key(r).equals("menu.online")) {
                           list.set(i, net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("Mods"), b -> { })
                              .bounds(r.getX(), r.getY(), r.getWidth(), r.getHeight()).build());
                           break;
                        }
                     }
                  }
                  if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("toadlib")) {
                     // Like ToadLib's config button (a 20x20 icon at Minecraft's old spot right of the first row).
                     var screen = client.screen;
                     net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(
                        new net.minecraft.client.gui.components.Button.Builder(net.minecraft.network.chat.Component.literal("T"), b -> { })
                           .bounds(screen.width / 2 + 104, screen.height / 4 + 48, 20, 20).build());
                  }
                  if (!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("ias")) {
                     // Like In-Game Account Switcher (not in the test game): its 20x20 button at width/2+104, height/4+72
                     // (moved right past any widget it would sit in) and its "Current Account" line at height/4+164.
                     var screen = client.screen;
                     var list = net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen);
                     int bx = screen.width / 2 + 104;
                     int by = screen.height / 4 + 72;
                     for (int i = 0; i < 64; i++) {
                        boolean moved = false;
                        for (var o : list) {
                           int x0 = o.getX() - 4, y0 = o.getY() - 4, x1 = o.getX() + o.getWidth() + 4, y1 = o.getY() + o.getHeight() + 4;
                           if (bx >= x0 && by >= y0 && bx + 20 <= x1 && by + 20 <= y1) {
                              bx = Math.max(bx, x1);
                              moved = true;
                           }
                        }
                        if (!moved) {
                           break;
                        }
                     }
                     list.add(new net.minecraft.client.gui.components.Button.Builder(net.minecraft.network.chat.Component.literal("\u21c4"), b -> { })
                        .bounds(bx, by, 20, 20).build());
                     net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((s, ctx, mx, my, d) -> {
                        String t = "Current Account: " + client.getUser().getName();
                        ctx.drawString(client.font, t, (s.width - client.font.width(t)) / 2, s.height / 4 + 164, 0xFFCC8888);
                     });
                  }
               });
               context.waitTicks(60);
               context.runOnClient(client -> {
                  for (var e : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
                     if (e instanceof net.minecraft.client.gui.components.AbstractWidget w && w.visible) {
                        System.out.println("[astra-test] titlevanilla " + size[0] + " " + looks[lk] + " widget '" + w.getMessage().getString() + "' "
                           + w.getClass().getName() + " " + w.getX() + "," + w.getY() + " " + w.getWidth() + "x" + w.getHeight());
                     }
                  }
               });
               context.takeScreenshot("titlevanilla-" + size[0] + "-" + looks[look]);
            }
         }

         context.runOnClient(client -> {
            com.astra.MenuTheme.menuLook = 0;
            client.getWindow().setWindowed(1280, 720);
            client.resizeDisplay();
         });
         return;
      }

      // ASTRA_ONLY=titlesmall: the title screen's buttons as small as the escape menu's, in every look, with and
      // without the wardrobe card, with a late "Mods" button (like Mod Menu) and a foreign icon button; then the escape menu.
      if ("titlesmall".equals(only())) {
         String[] looks = {"glass", "graphite", "classic"};
         for (int look = 0; look < 3; look++) {
            for (int v = 0; v < 3; v++) {
               int lk = look;
               boolean card = v != 1;
               boolean foreign = v != 2;
               context.runOnClient(client -> {
                  com.astra.MenuTheme.menuLook = lk;
                  com.astra.Effects.titleWardrobe = card;
                  client.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
                  if (foreign) {
                     // like Mod Menu ("Mods" in place of Realms, added after Astra) and a mod's icon at Minecraft's old spot
                     var list = net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen);
                     for (int i = 0; i < list.size(); i++) {
                        if (list.get(i) instanceof net.minecraft.client.gui.components.AbstractWidget r && com.astra.GlassMenus.key(r).equals("menu.online")) {
                           list.set(i, net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("Mods"), b -> { })
                              .bounds(r.getX(), r.getY(), r.getWidth(), r.getHeight()).build());
                           list.add(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("T"), b -> { })
                              .bounds(client.screen.width / 2 + 104, r.getY(), 20, 20).build());
                           break;
                        }
                     }
                  }
               });
               context.waitTicks(40);
               String bad = context.computeOnClient(client -> {
                  StringBuilder out = new StringBuilder();
                  var ws = new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();
                  for (var e : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
                     if (e instanceof net.minecraft.client.gui.components.AbstractWidget w && w.visible) {
                        ws.add(w);
                        System.out.println("[astra-test] titlesmall widget " + w.getMessage().getString() + " " + w.getX() + "," + w.getY() + " " + w.getWidth() + "x" + w.getHeight());
                     }
                  }
                  int[] c = com.astra.gui.TitleWardrobe.cardForTest();
                  System.out.println("[astra-test] titlesmall card " + java.util.Arrays.toString(c));
                  for (int i = 0; i < ws.size(); i++) {
                     var a = ws.get(i);
                     for (int j = i + 1; j < ws.size(); j++) {
                        var b = ws.get(j);
                        if (a.getX() < b.getX() + b.getWidth() && a.getX() + a.getWidth() > b.getX() && a.getY() < b.getY() + b.getHeight() && a.getY() + a.getHeight() > b.getY()) {
                           out.append(a.getMessage().getString()).append(" / ").append(b.getMessage().getString()).append("; ");
                        }
                     }
                     if (a.getHeight() > 20) {
                        out.append(a.getMessage().getString()).append(" is ").append(a.getHeight()).append(" high; ");
                     }
                  }
                  return out.toString();
               });
               context.takeScreenshot("titlesmall-" + looks[look] + (card ? "-card" : "-nocard") + (foreign ? "-mods" : "-plain"));
               if (!bad.isEmpty()) {
                  throw new AssertionError("Title screen buttons overlap: " + bad);
               }
            }
         }

         context.runOnClient(client -> com.astra.Effects.titleWardrobe = true);
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            for (int look = 0; look < 3; look++) {
               int lk = look;
               context.runOnClient(client -> {
                  com.astra.MenuTheme.menuLook = lk;
                  com.astra.Effects.customTitle = true;
                  client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
               });
               context.waitTicks(25);
               context.takeScreenshot("titlesmall-pause-" + looks[look]);
            }

            context.runOnClient(client -> {
               com.astra.MenuTheme.menuLook = 0;
               client.setScreen(null);
            });
         }
         return;
      }

      // ASTRA_ONLY=wardrobebtn: the Wardrobe button in the escape menu (both GUIs) and the title card next to a foreign button.
      if ("wardrobebtn".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            for (boolean astraGui : new boolean[]{false, true}) {
               context.runOnClient(client -> {
                  com.astra.Effects.customTitle = astraGui;
                  client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
               });
               context.waitTicks(25);
               context.takeScreenshot("wardrobebtn-pause-" + (astraGui ? "astra" : "normal"));
            }

            context.runOnClient(client -> {
               com.astra.Effects.customTitle = false;
               client.setScreen(null);
            });
         }

         context.runOnClient(client -> {
            com.astra.Effects.customTitle = false;
            client.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
         });
         context.waitTicks(30);
         context.runOnClient(client -> {
            int[] c = com.astra.gui.TitleWardrobe.cardForTest();
            System.out.println("[astra-test] card before: " + java.util.Arrays.toString(c));
            if (c != null) {
               // a foreign mod's button right where the card sits
               net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen).add(
                  net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.literal("Other mod"), b -> { })
                     .bounds(c[0] + 10, c[1] + 40, 40, 40).build());
            }
         });
         context.waitTicks(10);
         context.runOnClient(client -> System.out.println("[astra-test] card after: " + java.util.Arrays.toString(com.astra.gui.TitleWardrobe.cardForTest())));
         context.takeScreenshot("wardrobebtn-title-foreign-button");
         return;
      }

      // ASTRA_ONLY=skyfx: sky effects preview at night.
      if ("skyfx".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.Effects.skyFx = true;
               com.astra.styles.SkyConfig.skyAurora = true;
               com.astra.styles.SkyConfig.skyMilky = true;
               com.astra.styles.SkyConfig.skyPlanet = true;
               com.astra.styles.SkyConfig.skyNebula = true;
               com.astra.styles.SkyConfig.skyComet = true;
               com.astra.styles.SkyConfig.skyConstellations = true;
               com.astra.styles.SkyConfig.skyHalo = true;
               com.astra.styles.SkyEffects.preview();
               if (client.player != null) {
                  client.player.setXRot(-35.0F);
               }
            });
            context.waitTicks(60);
            context.takeScreenshot("skyfx-1");
            context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 120.0F));
            context.waitTicks(20);
            context.takeScreenshot("skyfx-2");
            context.runOnClient(client -> com.astra.Effects.skyFx = false);
         }

         return;
      }

      // ASTRA_ONLY=quietreload: a style reload must not show the loading screen.
      if ("quietreload".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.QuietReload.begin();
               client.reloadResourcePacks();
            });
            context.takeScreenshot("quietreload-during");
            System.out.println("[astra-test] overlay during reload: " + context.computeOnClient(c -> String.valueOf(c.getOverlay())));
            context.waitFor(c -> c.getOverlay() == null);
            context.takeScreenshot("quietreload-after");
         }

         return;
      }

      // ASTRA_ONLY=reloadtime: how long an in-game pack reload keeps the loading screen up.
      if ("reloadtime".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(40);
            for (int i = 0; i < 4; i++) {
               boolean vanilla = i >= 2;
               context.runOnClient(client -> com.astra.QuietReload.vanillaTimesForTest = vanilla);
               long t0 = System.currentTimeMillis();
               context.runOnClient(client -> client.reloadResourcePacks());
               context.waitFor(c -> c.getOverlay() == null, 2400);
               System.out.println("[astra-test] reload with screen" + (vanilla ? " (vanilla times)" : "") + ": " + (System.currentTimeMillis() - t0) + " ms");
               context.waitTicks(20);
            }

            context.runOnClient(client -> com.astra.QuietReload.vanillaTimesForTest = false);
            for (boolean astraGui : new boolean[]{false, true}) {
               context.runOnClient(client -> {
                  com.astra.Effects.customTitle = astraGui;
                  com.astra.Effects.pauseWardrobe = true;
                  client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
               });
               context.waitTicks(25);
               context.takeScreenshot("pausecard-" + (astraGui ? "astra" : "normal"));
            }

            context.runOnClient(client -> {
               com.astra.Effects.pauseWardrobe = false;
               client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
            });
            context.waitTicks(25);
            context.takeScreenshot("pausecard-off");
            context.runOnClient(client -> {
               com.astra.Effects.pauseWardrobe = true;
               com.astra.Effects.customTitle = false;
               client.setScreen(null);
            });
         }

         return;
      }

      // ASTRA_ONLY=menufps: what costs time in the right-shift menu (render thread sampled).
      if ("menufps".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(60);
            System.out.println("[astra-test] fps no menu: " + context.computeOnClient(c -> c.getFps()));
            for (String nav : new String[]{"default", "THEME", "MOD_SKY_FX"}) {
               context.runOnClient(client -> {
                  client.setScreen(new AstraScreen(null));
                  if (!nav.equals("default")) {
                     ((AstraScreen)client.screen).openGroup(com.astra.Group.valueOf(nav));
                  }
               });
               context.waitTicks(60);
               Thread render = context.computeOnClient(c -> Thread.currentThread());
               java.util.Map<String, Integer> hits = new java.util.HashMap<>();
               java.util.Map<String, Integer> self = new java.util.HashMap<>();
               int[] count = {0};
               Thread sampler = new Thread(() -> {
                  long end = System.currentTimeMillis() + 5000;
                  while (System.currentTimeMillis() < end) {
                     StackTraceElement[] st = render.getStackTrace();
                     count[0]++;
                     if (st.length > 0) {
                        self.merge(st[0].getClassName() + "." + st[0].getMethodName(), 1, Integer::sum);
                     }
                     java.util.Set<String> seen = new java.util.HashSet<>();
                     for (StackTraceElement e : st) {
                        String k = e.getClassName() + "." + e.getMethodName();
                        if ((e.getClassName().startsWith("com.astra") || e.getClassName().startsWith("net.minecraft.client.gui") || e.getClassName().contains("blaze3d")) && seen.add(k)) {
                           hits.merge(k, 1, Integer::sum);
                        }
                     }
                     try { Thread.sleep(2); } catch (InterruptedException ie) { }
                  }
               });
               sampler.start();
               context.waitTicks(110);
               try { sampler.join(); } catch (InterruptedException ie) { }
               int n = count[0];
               final int total = n;
               System.out.println("[astra-test] menu " + nav + " fps: " + context.computeOnClient(c -> c.getFps()) + " samples " + total);
               hits.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(40)
                  .forEach(e -> System.out.println("[astra-test]   " + (100 * e.getValue() / total) + "% " + e.getKey()));
               self.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(10)
                  .forEach(e -> System.out.println("[astra-test]   self " + (100 * e.getValue() / total) + "% " + e.getKey()));
               context.runOnClient(client -> client.setScreen(null));
               context.waitTicks(10);
            }
         }

         return;
      }

      // ASTRA_ONLY=applystay: after Apply (pack reload) the menu stays where it was.
      if ("applystay".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.TOTEMS);
            });
            context.waitTicks(60);
            context.getInput().setCursorPos(560, 330);
            context.getInput().scroll(-1);
            context.waitTicks(10);
            context.getInput().pressMouse(org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(5);
            context.takeScreenshot("applystay-1-before");
            Object before = context.computeOnClient(c -> c.screen);
            context.getInput().setCursorPos(742, 440);
            context.getInput().pressMouse(org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitTicks(3);
            context.takeScreenshot("applystay-2-during");
            context.waitTicks(100);
            context.takeScreenshot("applystay-3-after");
            System.out.println("[astra-test] same screen object after apply: " + (before == context.computeOnClient(c -> c.screen)) + " screen=" + context.computeOnClient(c -> String.valueOf(c.screen)));
         }

         return;
      }

      // ASTRA_ONLY=newkills: the 2.0.63 kill animations, two moments each.
      if ("newkills".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
            context.waitTicks(20);
            for (String fx : new String[]{"fireworks", "nova", "halo", "vortex", "cage", "heart"}) {
               context.runOnClient(client -> {
                  com.astra.styles.StyleFx.killEffect = fx;
                  com.astra.styles.KillEffect.test();
               });
               context.waitTicks(12);
               context.takeScreenshot("newkill-" + fx + "-a");
               context.waitTicks(16);
               context.takeScreenshot("newkill-" + fx + "-b");
               context.waitTicks(40);
            }
         }

         return;
      }

      // ASTRA_ONLY=stylekill: the kill and mace effects (preview).
      if ("stylekill".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(30);
            for (String fx : new String[]{"blackhole", "dragon", "reaper", "lightning"}) {
               context.runOnClient(client -> {
                  com.astra.styles.StyleFx.killEffect = fx;
                  com.astra.styles.KillEffect.test();
               });
               context.waitTicks(16);
               context.takeScreenshot("stylekill-" + fx);
               context.waitTicks(60);
            }

            for (String fx : new String[]{"anime", "crater", "meteor"}) {
               context.runOnClient(client -> {
                  com.astra.styles.StyleFx.maceEffect = fx;
                  com.astra.styles.MaceEffect.test();
               });
               context.waitTicks(8);
               context.takeScreenshot("stylemace-" + fx);
               context.waitTicks(40);
            }

            context.runOnClient(client -> {
               com.astra.styles.StyleFx.killEffect = "off";
               com.astra.styles.StyleFx.maceEffect = "off";
            });
         }

         return;
      }

      // ASTRA_ONLY=styleoutline: the player outline (third person) and social badge (inventory).
      if ("styleoutline".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(30);
            context.runOnClient(client -> {
               com.astra.styles.StyleFx.outline = true;
               com.astra.styles.StyleFx.outlineSelf = true;
               com.astra.styles.StyleFx.outlineWidth = 3;
               com.astra.styles.StyleFx.outlineColor = 0xFF5AC8;
               client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            });
            context.waitTicks(20);
            context.takeScreenshot("style-outline");
            context.runOnClient(client -> {
               com.astra.styles.StyleFx.outline = false;
               client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
               com.astra.styles.StyleFx.socialLogo = "tiktok";
               com.astra.styles.StyleFx.socialName = "ht3ontop";
               client.gameMode.setLocalMode(net.minecraft.world.level.GameType.SURVIVAL);
               client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
            });
            context.waitTicks(20);
            context.takeScreenshot("style-badge");
            context.runOnClient(client -> {
               com.astra.styles.StyleFx.socialLogo = "off";
               client.setScreen(null);
            });
         }

         return;
      }

      // ASTRA_ONLY=overserver: the "Styles over server packs" sorts astra above a server pack.
      if ("overserver".equals(only())) {
         context.runOnClient(client -> {
            java.util.function.BiFunction<String, net.minecraft.server.packs.repository.PackSource, net.minecraft.server.packs.repository.Pack> make = (id, src) -> new net.minecraft.server.packs.repository.Pack(
               new net.minecraft.server.packs.PackLocationInfo(id, net.minecraft.network.chat.Component.literal(id), src, java.util.Optional.empty()),
               null,
               new net.minecraft.server.packs.repository.Pack.Metadata(net.minecraft.network.chat.Component.empty(), net.minecraft.server.packs.repository.PackCompatibility.COMPATIBLE, net.minecraft.world.flag.FeatureFlagSet.of(), java.util.List.of()),
               new net.minecraft.server.packs.PackSelectionConfig(src == net.minecraft.server.packs.repository.PackSource.SERVER, net.minecraft.server.packs.repository.Pack.Position.TOP, src == net.minecraft.server.packs.repository.PackSource.SERVER));
            net.minecraft.server.packs.repository.PackRepository repo = new net.minecraft.server.packs.repository.PackRepository(consumer -> {
               consumer.accept(make.apply("vanilla", net.minecraft.server.packs.repository.PackSource.BUILT_IN));
               consumer.accept(make.apply("file/astra", net.minecraft.server.packs.repository.PackSource.DEFAULT));
               consumer.accept(make.apply("server/test", net.minecraft.server.packs.repository.PackSource.SERVER));
            });
            repo.reload();
            com.astra.styles.StyleFx.stylesOverServer = false;
            repo.setSelected(java.util.List.of("vanilla", "file/astra", "server/test"));
            System.out.println("[astra-test] off: " + repo.getSelectedIds());
            com.astra.styles.StyleFx.stylesOverServer = true;
            repo.setSelected(new java.util.ArrayList<>(repo.getSelectedIds()));
            System.out.println("[astra-test] on: " + repo.getSelectedIds());
            com.astra.styles.StyleFx.stylesOverServer = false;
         });
         return;
      }

      // ASTRA_ONLY=previews: every preview grid (Looks style categories, cosmetic pages, Wardrobe tabs, emotes,
      // effects, design, studio) opened, timed until every picture is there, scrolled to the end, screenshotted.
      if ("previews".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.runOnClient(client -> {
               client.options.framerateLimit().set(260);
               client.options.enableVsync().set(false);
               client.getWindow().updateVsync(false);
               client.options.guiScale().set(2);
               // the AFK limit (30 fps after a minute without input) made every later page measure 33 ms frames
               client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
               client.resizeDisplay();
               net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((cl, screen, w, h) ->
                  net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((s, g, mx, my, d) -> com.astra.PreviewStats.frame()));
               com.astra.PreviewStats.on = true;
            });
            context.waitTicks(60);
            String sel = System.getenv("ASTRA_PREVIEW_PAGES");
            java.util.List<Object[]> pages = new java.util.ArrayList<>();
            for (com.astra.Category c : com.astra.Category.values()) {
               pages.add(new Object[]{"look-" + c.name().toLowerCase(), (Runnable)() -> astraScreen().showCategoryForTest(c)});
            }
            for (com.astra.Group g : com.astra.Group.values()) {
               if (g.cosmeticKind() != null || g.name().startsWith("STUDIO_") || g.name().startsWith("EFFECTS_") || g == com.astra.Group.EMOTES || g == com.astra.Group.ANIMATIONS
                  || g == com.astra.Group.ITEMS || g == com.astra.Group.BLOCKS || g == com.astra.Group.THEME || g == com.astra.Group.PACK_SKY || g == com.astra.Group.MOD_RENDERS
                  || g == com.astra.Group.MOD_STYLE_KILL || g == com.astra.Group.MOD_STYLE_MACE || g == com.astra.Group.CUSTOM_LOOK || g == com.astra.Group.STYLE_COMBOS) {
                  pages.add(new Object[]{"grp-" + g.name().toLowerCase(), (Runnable)() -> astraScreen().showGroupForTest(g)});
               }
            }
            for (String t : new String[]{"Capes", "Wings", "Head", "Face", "Back", "Tail", "Waist", "Companion", "Pocket Player", "Aura", "Trail", "Costume", "Overlay", "Nametag"}) {
               pages.add(new Object[]{"wardrobe-" + t.toLowerCase().replace(' ', '_'), (Runnable)() -> {
                  com.astra.gui.WardrobePageTest.tab(t);
                  astraScreen().showNavForTest("WARDROBE", null);
               }});
            }
            pages.add(new Object[]{"nav-design", (Runnable)() -> astraScreen().showNavForTest("DESIGN", null)});
            pages.add(new Object[]{"nav-effects", (Runnable)() -> astraScreen().showNavForTest("EFFECTS", null)});
            pages.add(new Object[]{"nav-looks", (Runnable)() -> astraScreen().showNavForTest("LOOKS", null)});
            pages.add(new Object[]{"studio-styles", (Runnable)() -> net.minecraft.client.Minecraft.getInstance().setScreen(new com.astra.studio.StylesScreen(null))});
            pages.add(new Object[]{"studio-cosmetics", (Runnable)() -> net.minecraft.client.Minecraft.getInstance().setScreen(new com.astra.studio.CosmeticsScreen(null))});
            int done = 0;
            for (Object[] p : pages) {
               String name = (String)p[0];
               if (sel != null && !sel.isBlank() && java.util.Arrays.stream(sel.split(",")).noneMatch(name::startsWith)) {
                  continue;
               }
               Runnable open = (Runnable)p[1];
               long t0 = System.nanoTime();
               String err = context.computeOnClient(client -> {
                  com.astra.PreviewStats.reset();
                  try {
                     if (!(client.screen instanceof AstraScreen) && !name.startsWith("studio")) {
                        client.setScreen(new AstraScreen(null));
                     }
                     open.run();
                     return null;
                  } catch (Throwable e) {
                     return e.toString();
                  }
               });
               if (err != null) {
                  System.out.println("[astra-prev] " + name + " OPEN FAILED " + err);
                  continue;
               }
               context.waitTicks(2);
               int ticks = 0;
               while (ticks < 300 && context.computeOnClient(c -> com.astra.PreviewStats.pending() + com.astra.looks.PreviewTextures.loadingForTest() + com.astra.studio.preview.PreviewTextures.loadingForTest()) > 0) {
                  context.waitTicks(1);
                  ticks++;
               }
               long loadMs = (System.nanoTime() - t0) / 1_000_000L;
               context.waitTicks(10);
               System.out.println("[astra-prev] " + name + " open allLoadedMs=" + loadMs + (ticks >= 300 ? " (TIMEOUT)" : "") + " " + context.computeOnClient(c -> com.astra.PreviewStats.summary()));
               java.util.List<String> miss = context.computeOnClient(c -> com.astra.PreviewStats.missingKeys());
               if (!miss.isEmpty()) {
                  System.out.println("[astra-prev]   missing " + miss.stream().distinct().limit(12).toList());
               }
               context.takeScreenshot("prev-" + name + "-a");
               // scroll: find a spot where the wheel moves something, then go to the end
               String before = context.computeOnClient(c -> scrollState(c));
               double[][] spots = {{0.72, 0.6}, {0.5, 0.6}, {0.3, 0.6}, {0.85, 0.5}};
               double[] spot = null;
               for (double[] s : spots) {
                  context.runOnClient(c -> scrollAt(c, s[0], s[1], -1));
                  context.waitTicks(1);
                  String now = context.computeOnClient(c -> scrollState(c));
                  if (!now.equals(before)) {
                     spot = s;
                     break;
                  }
               }
               if (spot == null) {
                  System.out.println("[astra-prev] " + name + " no scroll (state " + before + ")");
               } else {
                  context.runOnClient(c -> com.astra.PreviewStats.reset());
                  Thread render = context.computeOnClient(c -> Thread.currentThread());
                  java.util.Map<String, Integer> hits = new java.util.concurrent.ConcurrentHashMap<>();
                  int[] samples = {0};
                  boolean[] stop = {false};
                  Thread sampler = new Thread(() -> {
                     while (!stop[0]) {
                        java.util.Set<String> seen = new java.util.HashSet<>();
                        for (StackTraceElement e : render.getStackTrace()) {
                           String k = e.getClassName() + "." + e.getMethodName();
                           if (e.getClassName().startsWith("com.astra") && seen.add(k)) {
                              hits.merge(k, 1, Integer::sum);
                           }
                        }
                        samples[0]++;
                        try { Thread.sleep(3); } catch (InterruptedException ie) { }
                     }
                  });
                  sampler.setDaemon(true);
                  sampler.start();
                  long s0 = System.nanoTime();
                  final double[] sp2 = spot;
                  String last = "";
                  int steps = 0;
                  for (; steps < 120; steps++) {
                     context.runOnClient(c -> scrollAt(c, sp2[0], sp2[1], -1));
                     context.waitTicks(2);
                     String now = context.computeOnClient(c -> scrollState(c));
                     if (now.equals(last)) {
                        break;
                     }
                     last = now;
                  }
                  int t2 = 0;
                  while (t2 < 300 && context.computeOnClient(c -> com.astra.PreviewStats.pending()) > 0) {
                     context.waitTicks(1);
                     t2++;
                  }
                  context.waitTicks(10);
                  stop[0] = true;
                  final int tot = Math.max(1, samples[0]);
                  String top = hits.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(7)
                     .map(e -> (100 * e.getValue() / tot) + "% " + e.getKey().replace("com.astra.", "")).collect(java.util.stream.Collectors.joining(", "));
                  System.out.println("[astra-prev]   hot " + top);
                  System.out.println("[astra-prev] " + name + " scroll steps=" + steps + " ms=" + (System.nanoTime() - s0) / 1_000_000L + " " + context.computeOnClient(c -> com.astra.PreviewStats.summary()));
                  context.takeScreenshot("prev-" + name + "-z");
               }
               done++;
            }
            System.out.println("[astra-prev] pages " + done);
            context.runOnClient(client -> {
               com.astra.PreviewStats.on = false;
               client.setScreen(null);
            });
         }
         return;
      }

      // ASTRA_ONLY=cospreview: every cosmetic page (do the previews load?) and the NEW tags on Modules.
      if ("cospreview".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.options.guiScale().set(1);
               client.resizeDisplay();
               client.setScreen(new AstraScreen(null));
            });
            context.waitTicks(40);
            context.takeScreenshot("cospreview-start");
            for (com.astra.Group g : new com.astra.Group[]{com.astra.Group.COSMETIC_CAPES, com.astra.Group.COSMETIC_HATS, com.astra.Group.COSMETIC_AURAS, com.astra.Group.COSMETIC_WINGS, com.astra.Group.COSMETIC_BACK, com.astra.Group.COSMETIC_PETS, com.astra.Group.COSMETIC_FACE, com.astra.Group.COSMETIC_COSTUMES}) {
               context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(g));
               context.waitTicks(200);
               context.takeScreenshot("cospreview-" + g.name().toLowerCase());
            }
         }

         return;
      }

      // ASTRA_ONLY=diskwrites: how often Astra writes files while you just play (2 minutes in a world).
      if ("diskwrites".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(100);
            context.runOnClient(client -> {
               com.astra.AtomicIo.WRITES.set(0);
               com.astra.AtomicIo.WRITTEN.clear();
            });
            for (int i = 0; i < 12; i++) {
               context.getInput().holdKeyFor(org.lwjgl.glfw.GLFW.GLFW_KEY_W, 100);
               context.getInput().pressKey(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE);
               context.waitTicks(100);
            }
            System.out.println("[astra-test] writes in 2 min: " + com.astra.AtomicIo.WRITES.get() + " " + com.astra.AtomicIo.WRITTEN);
         }

         return;
      }

      // ASTRA_ONLY=menusfps: fps (uncapped) without a menu and in every kind of menu, where the time goes.
      if ("menusfps".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.runOnClient(client -> {
               client.options.framerateLimit().set(260);
               client.options.enableVsync().set(false);
               client.getWindow().updateVsync(false);
            });
            context.waitTicks(80);
            String[] names = {"none", "inventory", "pause", "chat", "options", "astra"};
            for (String nm : names) {
               context.runOnClient(client -> client.setScreen(switch (nm) {
                  case "inventory" -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player);
                  case "pause" -> new net.minecraft.client.gui.screens.PauseScreen(true);
                  case "chat" -> new net.minecraft.client.gui.screens.ChatScreen("", false);
                  case "options" -> new net.minecraft.client.gui.screens.options.OptionsScreen(null, client.options);
                  case "astra" -> new AstraScreen(null);
                  default -> null;
               }));
               context.waitTicks(60);
               context.getInput().setCursorPos(300 + names.length, 200);
               context.getInput().setCursorPos(310, 210);
               Thread render = context.computeOnClient(c -> Thread.currentThread());
               java.util.Map<String, Integer> hits = new java.util.HashMap<>();
               int[] count = {0};
               Thread sampler = new Thread(() -> {
                  long end = System.currentTimeMillis() + 4000;
                  while (System.currentTimeMillis() < end) {
                     StackTraceElement[] st = render.getStackTrace();
                     count[0]++;
                     java.util.Set<String> seen = new java.util.HashSet<>();
                     for (StackTraceElement e : st) {
                        String k = e.getClassName() + "." + e.getMethodName();
                        if ((e.getClassName().startsWith("com.astra") || nm.equals("astra")) && seen.add(k)) {
                           hits.merge(k, 1, Integer::sum);
                        }
                     }
                     try { Thread.sleep(2); } catch (InterruptedException ie) { }
                  }
               });
               sampler.start();
               context.waitTicks(90);
               try { sampler.join(); } catch (InterruptedException ie) { }
               final int total = Math.max(1, count[0]);
               System.out.println("[astra-test] " + nm + " fps: " + context.computeOnClient(c -> c.getFps()) + " active=" + context.computeOnClient(c -> c.isWindowActive()) + " limit=" + context.computeOnClient(c -> c.getFramerateLimitTracker().getFramerateLimit()) + " why=" + context.computeOnClient(c -> String.valueOf(c.getFramerateLimitTracker().getThrottleReason())));
               hits.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(nm.equals("astra") ? 45 : 6)
                  .forEach(e -> System.out.println("[astra-test]     " + (100 * e.getValue() / total) + "% " + e.getKey()));
            }
         }

         return;
      }

      // ASTRA_ONLY=scanfix: sign-ins are not shared, only the real server, no download without a proper id.
      if ("scanfix".equals(only())) {
         try {
            java.nio.file.Path shared = java.nio.file.Files.createTempDirectory("astra-shared");
            java.nio.file.Path cfg = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
            java.nio.file.Files.createDirectories(cfg.resolve("astra"));
            java.nio.file.Path acc = cfg.resolve("astra/accounts.json");
            boolean hadAccounts = java.nio.file.Files.exists(acc);
            if (!hadAccounts) {
               java.nio.file.Files.writeString(acc, "[]");
            }
            java.nio.file.Files.writeString(cfg.resolve("astra/keep_me.json"), "{}");
            if (!java.nio.file.Files.exists(cfg.resolve("astra.json"))) {
               java.nio.file.Files.writeString(cfg.resolve("astra.json"), "{}");
            }
            java.nio.file.Files.createDirectories(shared.resolve("astra"));
            java.nio.file.Files.writeString(shared.resolve("astra/accounts.json"), "[]");
            System.setProperty("astra.shared", shared.toString());
            com.astra.ConfigSync.push();
            System.clearProperty("astra.shared");
            System.out.println("[astra-test] scanfix sync: keep=" + java.nio.file.Files.exists(shared.resolve("astra/keep_me.json"))
               + " sharedAccounts=" + java.nio.file.Files.exists(shared.resolve("astra/accounts.json")) + " localAccounts=" + java.nio.file.Files.exists(acc));
            if (!hadAccounts) {
               java.nio.file.Files.deleteIfExists(acc);
            }
         } catch (Exception e) {
            System.out.println("[astra-test] scanfix sync failed " + e);
         }

         System.out.println("[astra-test] scanfix backend=" + com.astra.Backend.URL);
         java.util.concurrent.atomic.AtomicBoolean ran = new java.util.concurrent.atomic.AtomicBoolean();
         com.astra.PublicPacks.install(new com.astra.PublicPacks.Entry(null, "Bad", 10L, ""), () -> ran.set(true));
         com.astra.PublicPacks.install(new com.astra.PublicPacks.Entry("null", "Bad", 10L, "x"), () -> ran.set(true));
         context.waitTicks(20);
         System.out.println("[astra-test] scanfix badPackStarted=" + ran.get());
         com.google.gson.JsonObject bad = new com.google.gson.JsonObject();
         bad.addProperty("anim_cape", "../x");
         bad.addProperty("sha256", "00");
         bad.addProperty("size", 1);
         com.google.gson.JsonObject good = new com.google.gson.JsonObject();
         good.addProperty("anim_cape", "flame_1");
         good.addProperty("sha256", "0".repeat(64));
         good.addProperty("size", 1);
         System.out.println("[astra-test] scanfix animCape bad=" + com.astra.styles.AnimCapes.isData(bad) + " good=" + com.astra.styles.AnimCapes.isData(good));
         try {
            // Saved sign-ins are locked for the Windows user (DPAPI) and open again; the code link is always Microsoft's.
            Class<?> st = Class.forName("com.astra.SealedTokens");
            java.lang.reflect.Method seal = st.getDeclaredMethod("seal", String.class);
            java.lang.reflect.Method open = st.getDeclaredMethod("open", String.class);
            seal.setAccessible(true);
            open.setAccessible(true);
            String sealed = (String)seal.invoke(null, "test-token-123");
            String back = (String)open.invoke(null, sealed);
            java.lang.reflect.Method link = com.astra.Accounts.class.getDeclaredMethod("officialLink", String.class);
            link.setAccessible(true);
            System.out.println("[astra-test] scanfix sealed=" + (sealed != null && !sealed.contains("test-token")) + " roundtrip=" + "test-token-123".equals(back)
               + " linkOk=" + "https://www.microsoft.com/link".equals(link.invoke(null, "https://www.microsoft.com/link"))
               + " linkBad=" + link.invoke(null, "https://evil.example/link"));
         } catch (Exception e) {
            System.out.println("[astra-test] scanfix sealed failed " + e);
         }
         return;
      }

      // ASTRA_ONLY=polish: NEW tags, smooth buttons, pause glass, aura cards, quiet style change, config sync skips caches.
      if ("polish".equals(only())) {
         try {
            java.nio.file.Path shared = java.nio.file.Files.createTempDirectory("astra-shared");
            java.nio.file.Path cfg = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
            java.nio.file.Files.createDirectories(cfg.resolve("astra/browser-profile/Cache"));
            java.nio.file.Files.writeString(cfg.resolve("astra/browser-profile/Cache/data_0"), "x");
            java.nio.file.Files.createDirectories(cfg.resolve("astra/style_cloud"));
            java.nio.file.Files.writeString(cfg.resolve("astra/style_cloud/p.png"), "x");
            java.nio.file.Files.writeString(cfg.resolve("astra/keep_me.json"), "{}");
            if (!java.nio.file.Files.exists(cfg.resolve("astra.json"))) {
               java.nio.file.Files.writeString(cfg.resolve("astra.json"), "{}");
            }
            System.setProperty("astra.shared", shared.toString());
            com.astra.ConfigSync.push();
            System.clearProperty("astra.shared");
            System.out.println("[astra-test] sync: keep=" + java.nio.file.Files.exists(shared.resolve("astra/keep_me.json")) + " browser=" + java.nio.file.Files.exists(shared.resolve("astra/browser-profile")) + " cloud=" + java.nio.file.Files.exists(shared.resolve("astra/style_cloud")));
         } catch (Exception e) {
            System.out.println("[astra-test] sync failed " + e);
         }

         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(30);
            context.runOnClient(client -> client.setScreen(new AstraScreen(null)));
            context.waitTicks(40);
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_STYLE_KILL));
            context.waitTicks(30);
            context.takeScreenshot("polish-new-tags");
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.COSMETIC_AURAS));
            context.waitTicks(80);
            context.takeScreenshot("polish-auras");
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
            context.waitTicks(30);
            context.takeScreenshot("polish-pause");
            context.runOnClient(client -> client.setScreen(null));
            context.waitTicks(10);
            // A style change: the reload must not show anything.
            context.runOnClient(client -> {
               com.astra.QuietReload.begin();
               client.reloadResourcePacks();
            });
            context.waitTicks(4);
            context.takeScreenshot("polish-reload-1");
            context.waitTicks(10);
            context.takeScreenshot("polish-reload-2");
            boolean[] overlay = {false};
            for (int i = 0; i < 40; i++) {
               context.waitTicks(5);
               if (context.computeOnClient(c -> c.getOverlay() == null)) {
                  break;
               }
            }
            System.out.println("[astra-test] overlay gone after reload: " + context.computeOnClient(c -> c.getOverlay() == null) + " quiet still: " + com.astra.QuietReload.active());
         }

         return;
      }

      // ASTRA_ONLY=newtags: the NEW modules pinned on top of Modules and Looks.
      if ("newtags".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(30);
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).showNavForTest("MODULES", "All");
            });
            context.waitTicks(40);
            context.takeScreenshot("newtags-modules");
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("LOOKS", "All"));
            context.waitTicks(40);
            context.takeScreenshot("newtags-looks");
         }

         return;
      }

      // ASTRA_ONLY=farwings: wing cards while you are far from 0 0 0 with the FPS settings' far-cosmetics limit on.
      if ("farwings".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(30);
            sp.getServer().runCommand("tp @a 20000 100 -50000");
            sp.getServer().runCommand("item replace entity @a armor.chest with diamond_chestplate");
            sp.getServer().runCommand("item replace entity @a armor.head with diamond_helmet");
            context.waitTicks(80);
            context.runOnClient(client -> {
               com.astra.Effects.fpsSettings = true;
               com.astra.Effects.fpsCosmeticLod = true;
               com.astra.Effects.fpsCosmeticDist = 32;
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.COSMETIC_WINGS);
            });
            context.waitTicks(100);
            context.takeScreenshot("farwings");
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.COSMETIC_AURAS));
            context.waitTicks(60);
            context.takeScreenshot("farauras");
            context.runOnClient(client -> com.astra.Effects.fpsSettings = false);
         }

         return;
      }

      // ASTRA_ONLY=plainstyles: the crystal list, the Looks page and the renamed modules.
      if ("plainstyles".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.END_CRYSTALS);
            });
            context.waitTicks(40);
            context.getInput().setCursorPos(560, 330);
            for (int i = 0; i < 8; i++) {
               context.getInput().scroll(-10);
               context.waitTicks(2);
            }
            context.waitTicks(200);
            context.takeScreenshot("plain-crystals");
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("LOOKS", "All"));
            context.waitTicks(30);
            context.takeScreenshot("plain-looks");
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", "All"));
            context.waitTicks(30);
            context.takeScreenshot("plain-modules");
         }

         return;
      }

      // ASTRA_ONLY=tiles: style cards with the stage + shadow, choice tiles, menu shadows.
      if ("tiles".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.NETHERITE_TOOLS);
            });
            context.waitTicks(80);
            context.takeScreenshot("tiles-swords");
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", "All"));
            context.waitTicks(30);
            context.takeScreenshot("tiles-menu");
            context.runOnClient(client -> {
               String[][] fx = com.astra.styles.KillEffect.EFFECTS;
               String[] names = new String[fx.length];
               for (int i = 0; i < fx.length; i++) names[i] = fx[i][1];
               client.setScreen(new com.astra.gui.ChoiceListScreen(client.screen, "Effect", names, 3, i -> {}));
            });
            context.waitTicks(30);
            context.takeScreenshot("tiles-choices");
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.COSMETIC_WINGS);
            });
            context.waitTicks(100);
            context.takeScreenshot("tiles-wings");
         }

         return;
      }

      // ASTRA_ONLY=worn: top hats, 3D dragon wings and footprint trail on you in third person.
      if ("worn".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(30);
            sp.getServer().runCommand("time set noon");
            context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            for (int id : new int[]{9907}) {
               context.runOnClient(client -> com.astra.Cosmetics.preview = com.astra.Cosmetics.byId(id));
               context.waitTicks(30);
               context.takeScreenshot("worn-" + id);
            }

            context.runOnClient(client -> {
               com.astra.Cosmetics.preview = null;
               com.astra.Cosmetics.pick("trail", 9330);
               client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
               client.player.setXRot(70.0F);
               client.player.setYRot(-90.0F);
            });
            for (int i = 0; i < 24; i++) {
               context.runOnClient(client -> {
                  client.player.setPos(client.player.getX() + 0.22, client.player.getY(), client.player.getZ());
                  client.player.setYRot(-90.0F);
                  client.player.setXRot(70.0F);
               });
               context.waitTicks(1);
            }

            context.takeScreenshot("worn-trail");
            context.runOnClient(client -> com.astra.Cosmetics.pick("trail", 0));
            context.runOnClient(client -> {
               client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.COSMETIC_HATS);
            });
            context.waitTicks(80);
            context.takeScreenshot("worn-hatcards");
            context.runOnClient(client -> {
               String[][] fx = com.astra.styles.KillEffect.EFFECTS;
               String[] names = new String[fx.length];
               for (int i = 0; i < fx.length; i++) names[i] = fx[i][1];
               client.setScreen(new com.astra.gui.ChoiceListScreen(client.screen, "Effect", names, 3, i -> {}));
            });
            context.waitTicks(30);
            context.takeScreenshot("worn-choices");
         }

         return;
      }

      // ASTRA_ONLY=inline: the kill / mace animation tiles right on the module page.
      if ("inline".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_STYLE_KILL);
            });
            context.waitTicks(40);
            context.takeScreenshot("inline-kill");
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_STYLE_MACE));
            context.waitTicks(40);
            context.takeScreenshot("inline-mace");
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.EFFECTS_COMBAT));
            context.waitTicks(40);
            context.takeScreenshot("inline-combat");
         }

         return;
      }

      // ASTRA_ONLY=skins: skin history per account, skin by player name, the new Skin page.
      if ("skins".equals(only())) {
         context.runOnClient(client -> {
            try {
               java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra/skin_history.json");
               java.nio.file.Files.createDirectories(f.getParent());
               java.nio.file.Files.writeString(f, "[{\"url\":\"https://textures.minecraft.net/texture/legacyone\",\"slim\":false,\"seen\":1}]");
            } catch (Exception e) {
               throw new RuntimeException(e);
            }
         });
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            String[] got = new String[2];
            context.runOnClient(client -> {
               com.astra.Accounts.skinOfName("Notch").thenAccept(e -> got[0] = e.url()).exceptionally(e -> { got[0] = "ERR " + e; return null; });
               com.astra.Accounts.skinOfName("jeb_").thenAccept(e -> got[1] = e.url()).exceptionally(e -> { got[1] = "ERR " + e; return null; });
            });
            context.waitFor(c -> got[0] != null && got[1] != null, 400);
            context.runOnClient(client -> {
               String me = com.astra.SkinHistory.account();
               System.out.println("ASTRA-TEST skins me=" + me + " legacy-in-me=" + com.astra.SkinHistory.all().size() + " notch=" + got[0] + " jeb=" + got[1]);
               com.astra.SkinHistory.record("00000000-0000-0000-0000-0000000000bb", got[1], false);
               com.astra.SkinHistory.record(got[0], false);
               System.out.println("ASTRA-TEST skins mine=" + com.astra.SkinHistory.all().stream().map(com.astra.SkinHistory.Entry::url).toList()
                  + " current=" + com.astra.SkinHistory.current() + " jebInMine=" + com.astra.SkinHistory.all().stream().anyMatch(e -> e.url().equals(got[1])));
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.SKIN);
            });
            context.waitTicks(100);
            context.takeScreenshot("skins-page");
         }

         return;
      }

      // ASTRA_ONLY=newfps: FPS on the pages with the new previews, and where the time goes; animated capes load.
      if ("newfps".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.runOnClient(client -> {
               client.options.framerateLimit().set(260);
               client.options.enableVsync().set(false);
               client.getWindow().updateVsync(false);
            });
            context.waitTicks(60);
            String[] names = {"modules", "kill", "capes", "swords", "skin", "choices"};
            for (String nm : names) {
               context.runOnClient(client -> {
                  if (nm.equals("choices")) {
                     String[][] fx = com.astra.styles.KillEffect.EFFECTS;
                     String[] n2 = new String[fx.length];
                     for (int i = 0; i < fx.length; i++) n2[i] = fx[i][1];
                     client.setScreen(new com.astra.gui.ChoiceListScreen(null, "Effect", n2, 3, i -> {}));
                     return;
                  }
                  AstraScreen a = new AstraScreen(null);
                  client.setScreen(a);
                  switch (nm) {
                     case "modules" -> a.showNavForTest("MODULES", "All");
                     case "kill" -> a.openGroup(com.astra.Group.MOD_STYLE_KILL);
                     case "capes" -> a.openGroup(com.astra.Group.COSMETIC_CAPES);
                     case "swords" -> a.openGroup(com.astra.Group.NETHERITE_TOOLS);
                     case "skin" -> a.openGroup(com.astra.Group.SKIN);
                     default -> { }
                  }
               });
               context.waitTicks(40);
               Thread render = context.computeOnClient(c -> Thread.currentThread());
               java.util.Map<String, Integer> hits = new java.util.HashMap<>();
               int[] count = {0};
               Thread sampler = new Thread(() -> {
                  long end = System.currentTimeMillis() + 3000;
                  while (System.currentTimeMillis() < end) {
                     StackTraceElement[] st = render.getStackTrace();
                     count[0]++;
                     java.util.Set<String> seen = new java.util.HashSet<>();
                     for (StackTraceElement e : st) {
                        String k = e.getClassName() + "." + e.getMethodName();
                        if (e.getClassName().startsWith("com.astra") && seen.add(k)) {
                           hits.merge(k, 1, Integer::sum);
                        }
                     }
                     try { Thread.sleep(2); } catch (InterruptedException ie) { }
                  }
               });
               sampler.start();
               for (int k = 0; k < 30; k++) {
                  context.getInput().setCursorPos(400 + (k % 2) * 3, 300);
                  context.waitTicks(2);
               }
               try { sampler.join(); } catch (InterruptedException ie) { }
               final int total = Math.max(1, count[0]);
               System.out.println("[astra-test] " + nm + " fps: " + context.computeOnClient(c -> c.getFps()) + " why=" + context.computeOnClient(c -> String.valueOf(c.getFramerateLimitTracker().getThrottleReason())));
               hits.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8)
                  .forEach(e -> System.out.println("[astra-test]     " + (100 * e.getValue() / total) + "% " + e.getKey()));
            }

            context.runOnClient(client -> {
               client.setScreen(null);
               client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
               com.astra.Cosmetics.preview = com.astra.Cosmetics.byId(9081);
               com.astra.Cosmetics.capeTexture(com.astra.Cosmetics.byId(9081));
            });
            context.waitFor(c -> com.astra.Cosmetics.capeTexture(com.astra.Cosmetics.byId(9081)) != null, 1200);
            context.waitTicks(20);
            context.takeScreenshot("newfps-crimson");
            context.runOnClient(client -> {
               client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
               com.astra.Cosmetics.preview = com.astra.Cosmetics.byId(9923);
            });
            context.waitTicks(40);
            context.takeScreenshot("newfps-crows");
            context.runOnClient(client -> com.astra.Cosmetics.preview = null);
         }

         return;
      }

      // ASTRA_ONLY=restore: chat restore keeps 100 messages, does not grow, does not log again.
      if ("restore".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.Effects.chatRestore = true;
               com.astra.Effects.chatTools = true;
               var cl0 = ((com.astra.mixin.ChatComponentAccessor)client.gui.getChat()).astra$allMessages(); System.out.println("ASTRA-TEST start=" + cl0.size());
               var chat = client.gui.getChat();
               for (int i = 0; i < 500; i++) {
                  chat.addMessage(net.minecraft.network.chat.Component.literal("line " + i));
               }
               for (int round = 0; round < 3; round++) {
                  chat.clearMessages(false);
                  com.astra.ChatToolsX.restore();
                  int n = ((com.astra.mixin.ChatComponentAccessor)chat).astra$allMessages().size();
                  long marks = ((com.astra.mixin.ChatComponentAccessor)chat).astra$allMessages().stream().filter(m -> m.content().getString().contains("Restored")).count();
                  System.out.println("ASTRA-TEST restore round " + round + " messages=" + n + " marks=" + marks + " chatTools=" + com.astra.MiniMods.chatTools());
               }
            });
         }

         return;
      }

      // ASTRA_ONLY=mccapes: the official Minecraft capes, only for admins.
      if ("mccapes".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            for (String admin : new String[]{"false", "true"}) {
               context.runOnClient(client -> {
                  System.setProperty("astra.testAdmin", admin);
                  com.astra.gui.AstraScreen a = new com.astra.gui.AstraScreen(null);
                  client.setScreen(a);
                  a.openGroup(com.astra.Group.COSMETIC_CAPES);
               });
               context.waitTicks(30);
               context.runOnClient(client -> {
                  try {
                     var f = com.astra.gui.AstraScreen.class.getDeclaredField("cosList");
                     f.setAccessible(true);
                     java.util.List<?> l = (java.util.List<?>)f.get(client.screen);
                     long mc = l.stream().filter(o -> com.astra.Cosmetics.isMcCape((com.astra.Cosmetics.Cosmetic)o)).count();
                     System.out.println("ASTRA-TEST mccapes admin=" + admin + " shown=" + mc + " owns9971=" + com.astra.Shop.owns("cape", 9971));
                  } catch (Exception e) {
                     System.out.println("ASTRA-TEST mccapes fail " + e);
                  }
               });
            }
            context.waitTicks(60);
            context.takeScreenshot("mccapes-list");
            context.runOnClient(client -> {
               client.setScreen(null);
               client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
               com.astra.Cosmetics.preview = com.astra.Cosmetics.byId(9971);
               com.astra.Cosmetics.capeTexture(com.astra.Cosmetics.byId(9971));
            });
            context.waitFor(c -> com.astra.Cosmetics.capeTexture(com.astra.Cosmetics.byId(9971)) != null, 600);
            context.waitTicks(20);
            context.takeScreenshot("mccapes-experience");
            context.runOnClient(client -> com.astra.Cosmetics.preview = com.astra.Cosmetics.byId(9974));
            context.waitFor(c -> com.astra.Cosmetics.capeTexture(com.astra.Cosmetics.byId(9974)) != null, 600);
            context.waitTicks(20);
            context.takeScreenshot("mccapes-moonlight");
            context.runOnClient(client -> com.astra.Cosmetics.preview = null);
         }

         return;
      }

      // ASTRA_ONLY=killsnd: the styles' kill sound in the kill sound list.
      if ("killsnd".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               int i = java.util.Arrays.asList(com.astra.KillSounds.NAMES).indexOf("Style Kill");
               var id = net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "style_kill");
               System.out.println("ASTRA-TEST killsnd index=" + i + " registered=" + (client.getSoundManager().getSoundEvent(id) != null));
               com.astra.Effects.killSound = i;
               com.astra.KillSounds.test();
            });
            context.waitTicks(5);
            context.runOnClient(client -> System.out.println("ASTRA-TEST killsnd playing=" + client.getSoundManager().isActive(null)));
         }

         return;
      }

      // ASTRA_ONLY=fxprev: kill/mace preview hides the menu and brings it back; mace size.
      if ("fxprev".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.styles.StyleFx.load();
               com.astra.styles.StyleFx.killEffect = "shockwave";
               AstraScreen a = new AstraScreen(null);
               client.setScreen(a);
               a.openGroup(com.astra.Group.MOD_STYLE_KILL);
               com.astra.gui.PreviewHide.play(com.astra.styles.KillEffect::test, com.astra.styles.KillEffect.testLength());
            });
            context.waitTicks(8);
            context.takeScreenshot("fxprev-kill");
            context.runOnClient(client -> System.out.println("ASTRA-TEST fxprev during screen=" + client.screen));
            context.waitTicks(80);
            context.runOnClient(client -> System.out.println("ASTRA-TEST fxprev after screen=" + (client.screen == null ? null : client.screen.getClass().getSimpleName())));
            for (int size : new int[]{100, 300}) {
               context.runOnClient(client -> {
                  client.setScreen(null);
                  com.astra.styles.StyleFx.maceEffect = "ring";
                  com.astra.styles.StyleFx.maceSize = size;
                  com.astra.styles.MaceEffect.test();
               });
               context.waitTicks(10);
               context.takeScreenshot("fxprev-mace-" + size);
               context.waitTicks(40);
            }
            context.runOnClient(client -> { com.astra.styles.StyleFx.maceSize = 100; com.astra.styles.StyleFx.save(); });
         }

         return;
      }

      // ASTRA_ONLY=rename: settings move over from an older *_fx.json; mace effect only when the target is hurt; 3D cosmetic still drawn.
      if ("rename".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               try {
                  java.nio.file.Path dir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra");
                  java.nio.file.Files.deleteIfExists(dir.resolve("style_fx.json"));
                  java.nio.file.Files.writeString(dir.resolve("old_fx.json"), "{\"mace_effect\":\"ring\",\"mace_size\":200}");
                  var f = com.astra.styles.StyleFx.class.getDeclaredField("loaded");
                  f.setAccessible(true);
                  f.set(null, false);
                  com.astra.styles.StyleFx.load();
                  System.out.println("ASTRA-TEST rename maceSize=" + com.astra.styles.StyleFx.maceSize + " oldGone=" + !java.nio.file.Files.exists(dir.resolve("old_fx.json")));
               } catch (Exception e) {
                  System.out.println("ASTRA-TEST rename fail " + e);
               }
               var id = net.minecraft.resources.Identifier.fromNamespaceAndPath("astra", "style_kill");
               System.out.println("ASTRA-TEST rename killSound=" + (client.getSoundManager().getSoundEvent(id) != null));
            });
            sp.getServer().runCommand("execute at @p run summon minecraft:cow ~3 ~ ~ {NoAI:1b,PersistenceRequired:1b,Health:200f,Attributes:[{id:\"minecraft:max_health\",base:200}]}");
            sp.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:mace");
            context.waitTicks(20);
            for (boolean hurt : new boolean[]{false, true}) {
               context.runOnClient(client -> {
                  var z = client.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, client.player.getBoundingBox().inflate(10), e -> e != client.player).get(0);
                  client.player.fallDistance = 6.0;
                  com.astra.styles.StyleFx.maceEffect = "ring";
                  com.astra.styles.MaceEffect.onAttack(z);
                  try { var pf = com.astra.styles.MaceEffect.class.getDeclaredField("pending"); pf.setAccessible(true);
                     System.out.println("ASTRA-TEST rename target=" + z.getType() + " d=" + z.distanceTo(client.player) + " mace=" + client.player.getMainHandItem() + " pending=" + pf.get(null) + " eff=" + com.astra.styles.StyleFx.maceEffect);
                  } catch (Exception e) { }
               });
               if (hurt) {
                  sp.getServer().runCommand("damage @e[type=cow,limit=1] 2 minecraft:player_attack");
               }
               context.waitTicks(3);
               context.runOnClient(client -> {
                  var z = client.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, client.player.getBoundingBox().inflate(10), e -> e != client.player).get(0);
                  System.out.println("ASTRA-TEST rename hurtTime=" + z.hurtTime + " health=" + z.getHealth());
               });
               context.waitTicks(5);
               context.runOnClient(client -> {
                  try {
                     var f = com.astra.styles.MaceEffect.class.getDeclaredField("FX");
                     f.setAccessible(true);
                     java.util.List<?> fx = (java.util.List<?>)f.get(null);
                     System.out.println("ASTRA-TEST rename mace hurt=" + hurt + " effects=" + fx.size());
                     fx.clear();
                  } catch (Exception e) {
                     System.out.println("ASTRA-TEST rename fail " + e);
                  }
               });
               context.waitTicks(20);
            }
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               Cosmetics.pick("aura", 9923);
               Cosmetics.pick("hat", 9900);
            });
            context.waitTicks(40);
            context.takeScreenshot("rename-3d");
            context.runOnClient(client -> { Cosmetics.pick("aura", 0); Cosmetics.pick("hat", 0); com.astra.styles.StyleFx.maceSize = 100; com.astra.styles.StyleFx.save(); });
         }

         return;
      }

      // ASTRA_ONLY=cleanlog: the startup changelog without the removed style-feature lines.
      if ("cleanlog".equals(only())) {
         context.runOnClient(client -> System.out.println("[astra-test] cleanlog entries " + com.astra.Changelog.all().size() + " first " + com.astra.Changelog.all().get(0).version()));
         context.setScreen(() -> new com.astra.gui.ChangelogScreen(new net.minecraft.client.gui.screens.TitleScreen()));
         context.waitTicks(5);
         context.takeScreenshot("astra-cleanlog");
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         context.waitTicks(3);
      }
      // ASTRA_ONLY=shotwait: a screenshot still being written (half a PNG) gets no broken preview; once complete it does.
      if ("shotwait".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.takeScreenshot("astra-shotwait-src");
            context.waitTicks(5);
            final byte[][] png = new byte[1][];
            final java.nio.file.Path[] target = new java.nio.file.Path[1];
            context.runOnClient(client -> {
               com.astra.Effects.screenshotPreview = true;
               com.astra.Effects.screenshotCopy = false;
               try (var st = java.nio.file.Files.list(com.astra.ScreenshotTool.folder())) {
                  java.nio.file.Path src = st.filter(f -> f.getFileName().toString().contains("astra-shotwait-src")).findFirst().orElseThrow();
                  png[0] = java.nio.file.Files.readAllBytes(src);
                  target[0] = com.astra.ScreenshotTool.folder().resolve("zz-writing.png");
               } catch (Exception e) {
                  throw new AssertionError(e);
               }
            });
            context.waitTicks(80); // the watcher takes the src shot first
            context.runOnClient(client -> {
               try {
                  java.nio.file.Files.write(target[0], java.util.Arrays.copyOf(png[0], png[0].length / 2));
               } catch (Exception e) {
                  throw new AssertionError(e);
               }
            });
            context.waitTicks(70);
            context.runOnClient(client -> System.out.println("[astra-test] shotwait half: complete=" + com.astra.ScreenshotTool.pngCompleteForTest(target[0]) + " shown=" + com.astra.ScreenshotTool.shownName()));
            context.runOnClient(client -> {
               try {
                  java.nio.file.Files.write(target[0], png[0]);
               } catch (Exception e) {
                  throw new AssertionError(e);
               }
            });
            context.waitTicks(70);
            context.runOnClient(client -> System.out.println("[astra-test] shotwait full: complete=" + com.astra.ScreenshotTool.pngCompleteForTest(target[0]) + " shown=" + com.astra.ScreenshotTool.shownName()));
            context.takeScreenshot("astra-shotwait-preview");
            context.runOnClient(client -> {
               try {
                  java.nio.file.Files.deleteIfExists(target[0]);
               } catch (Exception e) {
               }
            });
         }
      }
      // ASTRA_ONLY=popchams: the pop cham is a frozen copy of the real player model (fill + wireframe), and falls apart with disperse.
      if ("popchams".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               com.astra.Effects.popChams = true;
               com.astra.Effects.popChamsFill = true;
               com.astra.Effects.popChamsWire = true;
               com.astra.Effects.popChamsFade = false;
               com.astra.Effects.popChamsDisperse = false;
               com.astra.Effects.popChamsLife = 6.0;
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               client.player.setXRot(15.0F);
               client.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
               com.astra.PopChams.capture(client.player);
               // Step aside so the cham stands next to you.
               client.player.setPos(client.player.getX() + 1.2, client.player.getY(), client.player.getZ());
               System.out.println("[astra-test] popchams count " + com.astra.PopChams.count());
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-popchams");
            context.runOnClient(client -> {
               com.astra.PopChams.clear();
               com.astra.Effects.popChamsDisperse = true;
               com.astra.Effects.popChamsSpeed = 4.0;
               com.astra.Effects.popChamsDistance = 1.0;
               client.player.setPos(client.player.getX() - 1.2, client.player.getY(), client.player.getZ());
            });
            context.waitTicks(2);
            context.runOnClient(client -> {
               com.astra.PopChams.capture(client.player);
               client.player.setPos(client.player.getX() + 1.2, client.player.getY(), client.player.getZ());
            });
            context.waitTicks(25);
            context.takeScreenshot("astra-popchams-disperse");
            context.runOnClient(client -> {
               com.astra.Effects.popChamsDisperse = false;
               com.astra.Effects.popChamsFade = true;
               com.astra.Effects.popChamsLife = 0.5;
            });
            context.waitTicks(30);
            context.runOnClient(client -> System.out.println("[astra-test] popchams after life " + com.astra.PopChams.count()));
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
         }
      }
      // ASTRA_ONLY=cmdkeys: Command Keys - F3 debug keys don't block, / is the chat key, a command macro really runs.
      if ("cmdkeys".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.options.keyMappings[0].getName();
               System.out.println("[astra-test] cmdkeys B blocked by " + com.astra.CommandKeys.conflictForTest(66)
                  + ", slash opens chat " + com.astra.CommandKeys.opensChatForTest(47) + ", W blocked by " + com.astra.CommandKeys.conflictForTest(87));
               com.astra.CommandKeys.Macro m = new com.astra.CommandKeys.Macro();
               m.messages.add(new com.astra.CommandKeys.Msg("/time set 18000", 0));
               com.astra.CommandKeys.runForTest(m);
            });
            context.waitTicks(10);
            context.runOnClient(client -> System.out.println("[astra-test] cmdkeys daytime " + (client.level.getDayTime() % 24000L)));
            context.takeScreenshot("astra-cmdkeys");
         }
      }
      // ASTRA_ONLY=keycombo: Astra keys fire only when pressed alone - not in F3 + key, not with a foreign modifier.
      if ("keycombo".equals(only())) {
         // The rule itself, fed with made-up key states (GLFW codes: B 66, F3 292, LCtrl 341, RCtrl 345, LShift 340).
         java.util.function.IntPredicate none = k -> false;
         int f3 = 292;
         StringBuilder logic = new StringBuilder();
         logic.append(" B=").append(com.astra.KeyCombo.clean(66, -1, none, f3, none));
         logic.append(" F3+B=").append(com.astra.KeyCombo.clean(66, -1, k -> k == 292, f3, none));
         logic.append(" RCtrl+B=").append(com.astra.KeyCombo.clean(66, -1, k -> k == 345, f3, none));
         logic.append(" RCtrl+B(bind RCtrl+B)=").append(com.astra.KeyCombo.clean(66, 345, k -> k == 345, f3, none));
         logic.append(" LCtrl+B(bind RCtrl+B)=").append(com.astra.KeyCombo.clean(66, 345, k -> k == 341, f3, none));
         logic.append(" LCtrl+B(LCtrl=sprint)=").append(com.astra.KeyCombo.clean(66, -1, k -> k == 341, f3, k -> k == 341));
         logic.append(" bind=LShift,held=LShift=").append(com.astra.KeyCombo.clean(340, -1, k -> k == 340, f3, none));
         logic.append(" bind=F3=").append(com.astra.KeyCombo.clean(292, -1, k -> k == 292, f3, none));
         System.out.println("[astra-test] keycombo logic" + logic);
         // Edges: F3 down, B down, F3 up, B up -> neither press nor release counts.
         com.astra.KeyCombo.Edge edge = new com.astra.KeyCombo.Edge();
         int e1 = edge.update(true, false);
         int e2 = edge.update(true, true);
         int e3 = edge.update(false, true);
         int e4 = edge.update(true, true);
         int e5 = edge.update(false, true);
         System.out.println("[astra-test] keycombo edges f3-combo " + e1 + "," + e2 + "," + e3 + " alone " + e4 + "," + e5 + " (1=press 2=release)");

         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            com.astra.CommandKeys.Macro[] mm = new com.astra.CommandKeys.Macro[2];
            context.runOnClient(client -> {
               // Nothing else on B in this test (Astra's emote wheel is B by default).
               for (net.minecraft.client.KeyMapping km : client.options.keyMappings) {
                  if (km.getName().equals("key.astra.emotes")) {
                     km.setKey(com.mojang.blaze3d.platform.InputConstants.UNKNOWN);
                  }
               }

               net.minecraft.client.KeyMapping.resetMapping();
               com.astra.Effects.commandKeys = true;
               com.astra.CommandKeys.load();
               com.astra.CommandKeys.Macro m = new com.astra.CommandKeys.Macro();
               m.key = 66;
               m.activation = 1;
               m.submit = false;
               m.messages.add(new com.astra.CommandKeys.Msg("/time query daytime", 0));
               com.astra.CommandKeys.MACROS.add(m);
               mm[0] = m;
            });
            var in = context.getInput();
            String[] names = {"B alone", "F3+B", "F3 down,B down,F3 up,B up", "RCtrl+B", "LCtrl(sprint)+B"};
            for (int sc = 0; sc < names.length; sc++) {
               int before = com.astra.CommandKeys.runsForTest;
               switch (sc) {
                  case 0 -> { in.holdKey(66); context.waitTicks(3); in.releaseKey(66); }
                  case 1 -> { in.holdKey(292); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(66); context.waitTicks(2); in.releaseKey(292); }
                  case 2 -> { in.holdKey(292); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(292); context.waitTicks(3); in.releaseKey(66); }
                  case 3 -> { in.holdKey(345); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(66); context.waitTicks(2); in.releaseKey(345); }
                  default -> { in.holdKey(341); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(66); context.waitTicks(2); in.releaseKey(341); }
               }

               context.waitTicks(4);
               System.out.println("[astra-test] keycombo press-macro " + names[sc] + " -> runs " + (com.astra.CommandKeys.runsForTest - before));
            }

            // The same macro on release, and as RCtrl + B.
            context.runOnClient(client -> mm[0].activation = 2);
            for (int sc = 0; sc < 3; sc++) {
               int before = com.astra.CommandKeys.runsForTest;
               switch (sc) {
                  case 0 -> { in.holdKey(66); context.waitTicks(3); in.releaseKey(66); }
                  case 1 -> { in.holdKey(292); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(66); context.waitTicks(2); in.releaseKey(292); }
                  default -> { in.holdKey(292); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(292); context.waitTicks(3); in.releaseKey(66); }
               }

               context.waitTicks(4);
               System.out.println("[astra-test] keycombo release-macro " + names[sc] + " -> runs " + (com.astra.CommandKeys.runsForTest - before));
            }

            context.runOnClient(client -> { mm[0].activation = 1; mm[0].limitKey = 345; });
            for (int sc = 0; sc < 2; sc++) {
               int before = com.astra.CommandKeys.runsForTest;
               if (sc == 0) {
                  in.holdKey(345); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(66); context.waitTicks(2); in.releaseKey(345);
               } else {
                  in.holdKey(345); in.holdKey(292); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(66); context.waitTicks(2); in.releaseKey(292); in.releaseKey(345);
               }

               context.waitTicks(4);
               System.out.println("[astra-test] keycombo bind-RCtrl+B " + (sc == 0 ? "RCtrl+B" : "RCtrl+F3+B") + " -> runs " + (com.astra.CommandKeys.runsForTest - before));
            }

            // Debug Keys: "Show hitboxes" on B. F3 + B must toggle once (vanilla), not twice; B alone toggles too.
            context.runOnClient(client -> {
               com.astra.CommandKeys.MACROS.remove(mm[0]);
               com.astra.DebugKeys.bind(com.astra.DebugKeys.ALL.stream().filter(x -> x.id().equals("hitboxes")).findFirst().orElseThrow(), 66);
            });
            boolean[] hb = new boolean[3];
            context.runOnClient(client -> hb[0] = client.debugEntries.isCurrentlyEnabled(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES));
            in.holdKey(292); context.waitTicks(2); in.holdKey(66); context.waitTicks(3); in.releaseKey(66); context.waitTicks(2); in.releaseKey(292);
            context.waitTicks(4);
            context.runOnClient(client -> hb[1] = client.debugEntries.isCurrentlyEnabled(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES));
            in.holdKey(66); context.waitTicks(3); in.releaseKey(66);
            context.waitTicks(4);
            context.runOnClient(client -> {
               hb[2] = client.debugEntries.isCurrentlyEnabled(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES);
               com.astra.DebugKeys.bind(com.astra.DebugKeys.ALL.stream().filter(x -> x.id().equals("hitboxes")).findFirst().orElseThrow(), -1);
               System.out.println("[astra-test] keycombo debugkeys hitboxes start " + hb[0] + " after F3+B " + hb[1] + " after B alone " + hb[2]);
            });
         }
      }
      // ASTRA_ONLY=presets: Design presets (Astra, Clan, Studio, Frost) - the cards, the big preview and the real menu in each look.
      if ("presets".equals(only())) {
         context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(5);
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("DESIGN", null));
         context.waitTicks(8);
         context.takeScreenshot("astra-presets-page");
         context.runOnClient(client -> AstraScreen.tipForTest("preset:Clan"));
         context.waitTicks(4);
         context.takeScreenshot("astra-presets-tip-clan");
         context.runOnClient(client -> AstraScreen.tipForTest(null));
         for (String name : new String[]{"Clan", "Studio", "Frost", "Astra"}) {
            context.runOnClient(client -> {
               com.astra.MenuTheme.apply(com.astra.MenuTheme.PRESETS.stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow());
               System.out.println("[astra-test] presets " + name + " active=" + com.astra.MenuTheme.PRESETS.stream().filter(p -> p.name().equals(name)).findFirst().orElseThrow().active());
               ((AstraScreen)client.screen).showNavForTest("MODULES", "All");
            });
            context.waitTicks(8);
            context.takeScreenshot("astra-presets-menu-" + name.toLowerCase());
         }

         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("DESIGN", null));
         context.waitTicks(8);
         context.takeScreenshot("astra-presets-page-after");
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      }
      // ASTRA_ONLY=shieldicon: Shield Fixes "Crosshair icon" switch - saved and read back, shown on the module page.
      if ("shieldicon".equals(only())) {
         context.runOnClient(client -> {
            com.astra.Effects.shieldFixes = true;
            com.astra.shield.ShieldFixesSettings.crosshairIcon = false;
            com.astra.shield.ShieldFixesSettings.save();
            com.astra.shield.ShieldFixesSettings.crosshairIcon = true;
            com.astra.shield.ShieldFixesSettings.load();
            System.out.println("[astra-test] shieldicon afterOffReload=" + com.astra.shield.ShieldFixesSettings.crosshairIcon);
            client.getWindow().setWindowed(1280, 720);
         });
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(5);
         context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Shield Fixes"));
         context.waitTicks(8);
         context.takeScreenshot("astra-shieldicon-module");
         context.runOnClient(client -> {
            com.astra.shield.ShieldFixesSettings.crosshairIcon = true;
            com.astra.shield.ShieldFixesSettings.save();
         });
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      }
      // ASTRA_ONLY=perf: a world with the configs in run/config/astra, the camera turning for 40 s; prints frame times.
      if ("perf".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
            for (int round = 0; round < 2; round++) {
               long start = System.nanoTime();
               for (int t = 0; t < 400; t++) {
                  final int tt = t;
                  context.runOnClient(client -> {
                     client.player.setYRot(tt * 3.0F);
                     client.player.setXRot((float)Math.sin(tt * 0.05) * 30.0F);
                  });
                  context.waitTick();
               }

               double secs = (System.nanoTime() - start) / 1e9;
               context.runOnClient(client -> System.out.println("[astra-test] perf fps=" + client.getFps() + " secs=" + String.format("%.1f", secs)));
            }
         }
      }
      // ASTRA_ONLY=perfmods: Lag Spike Guard (background saves), Low Memory Mode, Nametag Distance, Hide Far Particles.
      if ("perfmods".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               java.nio.file.Path f = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra_effects.json");
               com.astra.Effects.lagSpikeGuard = true;
               com.astra.Effects.perfTagDistance = 17;
               long t0 = System.nanoTime();
               try {
                  com.astra.AtomicIo.writeString(f.resolveSibling("astra_guard_test.json"), "{\"perf_tag_distance\": 17}");
               } catch (Exception e) {
                  System.out.println("[astra-test] perfmods write failed " + e);
               }
               long ms = (System.nanoTime() - t0) / 1_000_000L;
               System.out.println("[astra-test] perfmods guardOn pendingRightAfter=" + com.astra.AtomicIo.pendingForTest() + " saveMs=" + ms);
            });
            context.waitTicks(20);
            context.runOnClient(client -> {
               try {
                  String txt = java.nio.file.Files.readString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra_guard_test.json"));
                  System.out.println("[astra-test] perfmods guardOn pendingLater=" + com.astra.AtomicIo.pendingForTest() + " fileHas17=" + txt.contains("\"perf_tag_distance\": 17"));
               } catch (Exception e) {
                  System.out.println("[astra-test] perfmods read failed " + e);
               }

               com.astra.Effects.lagSpikeGuard = false;
               try {
                  com.astra.AtomicIo.writeString(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra_guard_test.json"), "{}");
               } catch (Exception e) {
                  System.out.println("[astra-test] perfmods write failed " + e);
               }
               System.out.println("[astra-test] perfmods guardOff pendingRightAfter=" + com.astra.AtomicIo.pendingForTest());
               // Far Items: entity distance 50 %, an item 20 blocks away
               client.options.entityDistanceScaling().set(0.5);
               net.minecraft.world.entity.Entity.setViewScale(0.5);
               var item = new net.minecraft.world.entity.item.ItemEntity(client.level, client.player.getX() + 20, client.player.getY(), client.player.getZ(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));
               com.astra.Effects.farItems = false;
               boolean vanilla20 = item.shouldRenderAtSqrDistance(400.0);
               com.astra.Effects.farItems = true;
               com.astra.Effects.farItemDistance = 64;
               boolean far20 = item.shouldRenderAtSqrDistance(400.0);
               boolean far100 = item.shouldRenderAtSqrDistance(10000.0);
               System.out.println("[astra-test] perfmods farItems vanillaAt20=" + vanilla20 + " astraAt20=" + far20 + " astraAt100=" + far100);
               com.astra.Effects.lagSpikeGuard = true;
               // Nametag Distance
               var st = new net.minecraft.client.renderer.entity.state.AvatarRenderState();
               com.astra.Effects.perfTagDistance = 32;
               st.distanceToCameraSq = 20 * 20;
               boolean near = com.astra.PerfLimits.farTag(st);
               st.distanceToCameraSq = 40 * 40;
               boolean far = com.astra.PerfLimits.farTag(st);
               com.astra.Effects.perfTagDistance = 0;
               boolean off = com.astra.PerfLimits.farTag(st);
               System.out.println("[astra-test] perfmods tag near=" + near + " far=" + far + " off=" + off);
               // Hide Far Particles
               double px = client.player.getX();
               double py = client.player.getY();
               double pz = client.player.getZ();
               System.out.println("[astra-test] perfmods particles 10=" + com.astra.PerfLimits.far(px + 10, py, pz, 32) + " 50=" + com.astra.PerfLimits.far(px + 50, py, pz, 32));
               client.getWindow().setWindowed(1280, 720);
            });
            context.setScreen(() -> new AstraScreen(null));
            context.waitTicks(5);
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("LOOKS", null));
            context.waitTicks(40);
            context.setScreen(() -> null);
            context.runOnClient(client -> {
               com.astra.Effects.lowMemory = true;
               com.astra.MemoryTrim.dueNowForTest();
            });
            context.waitTicks(3);
            context.setScreen(() -> new AstraScreen(null));
            context.waitTicks(5);
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("LOOKS", null));
            context.waitTicks(40);
            context.takeScreenshot("astra-perfmods-looks-after-free");
            context.runOnClient(client -> {
               com.astra.Effects.lowMemory = false;
               ((AstraScreen)client.screen).showModuleForTest("Far Items");
            });
            context.waitTicks(8);
            context.takeScreenshot("astra-perfmods-module");
            context.setScreen(() -> null);
         }
      }
      // ASTRA_ONLY=guiscale: inventory scale 4, something re-sets the GUI scale while the inventory is open - the normal scale must stay.
      if ("guiscale".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               client.options.guiScale().set(2);
               client.resizeDisplay();
               com.astra.Effects.guiInventoryScale = 4.0;
               com.astra.Effects.guiMenuScale = 2.0;
               com.astra.Effects.guiHudScale = 0.0;
               System.out.println("[astra-test] guiscale before w=" + client.getWindow().getGuiScaledWidth() + " vanilla=" + com.astra.GuiScales.vanillaForTest());
               client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
               System.out.println("[astra-test] guiscale inventory w=" + client.getWindow().getGuiScaledWidth() + " scale=" + client.getWindow().getGuiScale());
               // like a mod / reload that sets the scale it just read
               client.getWindow().setGuiScale(client.getWindow().getGuiScale());
               client.resizeDisplay();
            });
            context.runOnClient(client -> {
               com.astra.ScreenGuard.input();
               client.setScreen(null);
               System.out.println("[astra-test] guiscale screenRightAfterClose=" + client.screen);
               if (client.screen != null) {
                  new Throwable("who reopened").printStackTrace(System.out);
               }
            });
            context.waitTicks(3);
            context.runOnClient(client -> System.out.println("[astra-test] guiscale after w=" + client.getWindow().getGuiScaledWidth() + " vanilla=" + com.astra.GuiScales.vanillaForTest()
               + " scaleFor=" + com.astra.GuiScales.scaleFor(client) + " mode=" + com.astra.GuiScales.modeFor(client) + " winScale=" + client.getWindow().getGuiScale() + " screen=" + client.screen + " active=" + com.astra.GuiScales.active()));
            context.runOnClient(client -> {
               client.setScreen(null);
               com.astra.GuiScales.refresh(client);
               System.out.println("[astra-test] guiscale afterRefresh w=" + client.getWindow().getGuiScaledWidth());
            });
            context.takeScreenshot("astra-guiscale-after");
         }
      }
      // ASTRA_ONLY=quietblack: a style-change reload in a world must keep the world on screen (was black).
      if ("quietblack".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               com.astra.QuietReload.begin();
               client.reloadResourcePacks();
            });
            for (int i = 0; i < 6; i++) {
               context.waitTicks(2);
               context.runOnClient(client -> System.out.println("[astra-test] quietblack overlay=" + (client.getOverlay() != null) + " pause=" + (client.getOverlay() != null && client.getOverlay().isPauseScreen())));
            }

            context.takeScreenshot("astra-quietblack-during");
            context.waitTicks(100);
         }
      }
      // ASTRA_ONLY=listrest: Quick Swap, taskbar icon, Cursor Center Fix, module hover text, Ores looks.
      if ("listrest".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runOnServer(server -> {
               var sp0 = server.getPlayerList().getPlayers().get(0);
               sp0.getInventory().setItem(3, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
               sp0.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);
            });
            context.waitTicks(5);
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               com.astra.Effects.windowLogo = false;
               com.astra.WindowIcon.apply();
               String off = com.astra.WindowIcon.shownForTest();
               com.astra.Effects.windowLogo = true;
               com.astra.WindowIcon.apply();
               System.out.println("[astra-test] listrest icon off=" + off + " on=" + com.astra.WindowIcon.shownForTest());
               com.astra.Effects.cursorCenter = true;
               client.mouseHandler.grabMouse();
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
               com.astra.ScreenGuard.input();
               client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
               System.out.println("[astra-test] listrest cursor x=" + client.mouseHandler.xpos() + " y=" + client.mouseHandler.ypos() + " window=" + client.getWindow().getScreenWidth() + "x" + client.getWindow().getScreenHeight());
               com.astra.ScreenGuard.input();
            });
            context.setScreen(() -> new AstraScreen(null));
            context.waitTicks(5);
            context.runOnClient(client -> {
               var font = client.font;
               for (String n : new String[]{"Far Items", "Fullbright"}) {
                  StringBuilder sb = new StringBuilder();
                  for (var line : AstraScreen.moduleTipForTest(font, n)) {
                     line.accept((i, st, cp) -> {
                        sb.appendCodePoint(cp);
                        return true;
                     });
                     sb.append(" | ");
                  }

                  System.out.println("[astra-test] listrest tip " + sb);
               }

               ((AstraScreen)client.screen).showModuleForTest("Ores");
            });
            context.waitTicks(60);
            context.takeScreenshot("astra-listrest-ores");
            context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Fullbright"));
            context.waitTicks(8);
            context.takeScreenshot("astra-listrest-quickswap");
            context.setScreen(() -> null);
         }
      }
      // ASTRA_ONLY=essential: with ASTRA_EXTRA_MODS pointing at Essential - wait on the title screen and look around.
      if ("essential".equals(only())) {
         context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
         for (int i = 0; i < 6; i++) {
            context.waitTicks(300);
            final int n = i;
            context.runOnClient(client -> System.out.println("[astra-test] essential t=" + (n + 1) * 15 + "s screen=" + (client.screen == null ? "none" : client.screen.getClass().getName())));
            context.takeScreenshot("astra-essential-" + i);
         }
      }
      // ASTRA_ONLY=emotecam: first person while emoting - the view doesn't turn; melt lowers the eyes.
      if ("emotecam".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            for (String id : new String[]{"headbang", "melt"}) {
               context.runOnClient(client -> {
                  client.getWindow().setWindowed(1280, 720);
                  client.options.setCameraType(CameraType.FIRST_PERSON);
                  client.player.setXRot(10.0F);
                  com.astra.Effects.emoteFirstPerson = true;
                  com.astra.Emotes.play(com.astra.Emotes.ALL.stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow());
               });
               context.waitTicks(50);
               context.runOnClient(client -> {
                  var cam = client.gameRenderer.getMainCamera();
                  System.out.println("[astra-test] emotecam " + id + " eyeAbovePlayer=" + String.format("%.2f", cam.position().y - client.player.getY())
                     + " camPitch=" + String.format("%.1f", cam.xRot()) + " playerPitch=" + client.player.getXRot() + " drop=" + com.astra.EmoteCam.drop());
               });
               context.takeScreenshot("astra-emotecam-" + id);
               context.runOnClient(client -> com.astra.Emotes.stop());
               context.waitTicks(30);
            }
         }
      }
      // ASTRA_ONLY=oneclient: Freelook, Loot Beams, Saturation, Numerical Enchantments, Mount Opacity, Dark Graph, FOV Changer, Log Cleaner.
      if ("oneclient".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runOnServer(server -> {
               var p = server.getPlayerList().getPlayers().get(0);
               var lvl = p.level();
               for (var it : new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.DIAMOND, net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE, net.minecraft.world.item.Items.DIRT}) {
                  var e = new net.minecraft.world.entity.item.ItemEntity(lvl, p.getX() + 3, p.getY(), p.getZ() + (it == net.minecraft.world.item.Items.DIRT ? -2 : 2), new net.minecraft.world.item.ItemStack(it));
                  e.setNeverPickUp();
                  lvl.addFreshEntity(e);
               }
            });
            context.waitTicks(20);
            // Freelook: the camera turns, the player does not.
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               client.options.setCameraType(CameraType.FIRST_PERSON);
               client.player.setYRot(0.0F);
               client.player.setXRot(0.0F);
               com.astra.Effects.freelook = true;
               com.astra.Freelook.forceForTest = true;
            });
            context.waitTicks(3);
            context.runOnClient(client -> client.player.turn(600.0, 100.0));
            context.waitTicks(3);
            context.runOnClient(client -> {
               var cam = client.gameRenderer.getMainCamera();
               System.out.println("[astra-test] oneclient freelook active=" + com.astra.Freelook.active() + " camType=" + client.options.getCameraType() + " playerYaw=" + client.player.getYRot() + " camYaw=" + cam.yRot() + " camPitch=" + cam.xRot());
               com.astra.Freelook.forceForTest = false;
            });
            context.waitTicks(3);
            context.runOnClient(client -> System.out.println("[astra-test] oneclient freelook after camType=" + client.options.getCameraType() + " active=" + com.astra.Freelook.active()));
            // Loot beams + saturation in one picture.
            context.runOnClient(client -> {
               client.player.setYRot(-90.0F);
               client.player.setXRot(15.0F);
               client.options.setCameraType(CameraType.FIRST_PERSON);
               com.astra.Effects.lootBeams = true;
               com.astra.Effects.lootBeamsRareOnly = false;
               com.astra.Effects.colorSaturationOn = true;
               com.astra.Effects.colorSaturation = 180;
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-oneclient-beams");
            context.runOnClient(client -> {
               System.out.println("[astra-test] oneclient beams drawn=" + com.astra.LootBeams.drawnForTest() + " saturationRan=" + com.astra.ColorSaturation.workedForTest());
               com.astra.Effects.lootBeamsRareOnly = true;
            });
            context.waitTicks(3);
            context.runOnClient(client -> {
               System.out.println("[astra-test] oneclient beams rareOnly drawn=" + com.astra.LootBeams.drawnForTest());
               com.astra.Effects.colorSaturation = 0;
            });
            context.waitTicks(5);
            context.takeScreenshot("astra-oneclient-grey");
            context.runOnClient(client -> {
               com.astra.Effects.colorSaturationOn = false;
               com.astra.Effects.lootBeams = false;
               // Numerical enchantments
               var reg = client.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
               var sharp = reg.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS);
               com.astra.Effects.numericalEnchants = true;
               String on = net.minecraft.world.item.enchantment.Enchantment.getFullname(sharp, 5).getString();
               com.astra.Effects.numericalEnchants = false;
               String off = net.minecraft.world.item.enchantment.Enchantment.getFullname(sharp, 5).getString();
               com.astra.Effects.numericalEnchants = true;
               System.out.println("[astra-test] oneclient enchant on='" + on + "' off='" + off + "'");
               // FOV changer: sprinting with 0 % = no change.
               client.player.setSprinting(true);
               com.astra.Effects.fovChanger = false;
               float vanilla = client.player.getFieldOfViewModifier(true, 1.0F);
               com.astra.Effects.fovChanger = true;
               com.astra.Effects.fovSprint = 0;
               float none = client.player.getFieldOfViewModifier(true, 1.0F);
               com.astra.Effects.fovSprint = 100;
               com.astra.Effects.fovChanger = false;
               client.player.setSprinting(false);
               System.out.println("[astra-test] oneclient fov vanilla=" + vanilla + " zero=" + none);
               // Log cleaner on a temp folder.
               try {
                  var dir = java.nio.file.Files.createTempDirectory("astralogs");
                  var old = dir.resolve("2020-01-01-1.log.gz");
                  var young = dir.resolve("2026-12-17-1.log.gz");
                  var latest = dir.resolve("latest.log");
                  for (var f : new java.nio.file.Path[]{old, young, latest}) {
                     java.nio.file.Files.writeString(f, "x");
                  }
                  java.nio.file.Files.setLastModifiedTime(old, java.nio.file.attribute.FileTime.from(java.time.Instant.now().minus(30, java.time.temporal.ChronoUnit.DAYS)));
                  java.nio.file.Files.setLastModifiedTime(latest, java.nio.file.attribute.FileTime.from(java.time.Instant.now().minus(30, java.time.temporal.ChronoUnit.DAYS)));
                  int n = com.astra.LogCleaner.clean(dir, 14);
                  System.out.println("[astra-test] oneclient logs deleted=" + n + " old=" + java.nio.file.Files.exists(old) + " young=" + java.nio.file.Files.exists(young) + " latest=" + java.nio.file.Files.exists(latest));
               } catch (Exception e) {
                  System.out.println("[astra-test] oneclient logs error " + e);
               }
               com.astra.Effects.darkGraph = true;
               client.debugEntries.setOverlayVisible(true);
               if (!client.getDebugOverlay().showFpsCharts()) {
                  client.getDebugOverlay().toggleFpsCharts();
               }
            });
            context.waitTicks(40);
            context.takeScreenshot("astra-oneclient-f3");
            context.runOnClient(client -> client.debugEntries.setOverlayVisible(false));
            // Mount opacity: ride a horse, third person.
            sp.getServer().runOnServer(server -> {
               var p = server.getPlayerList().getPlayers().get(0);
               var h = new net.minecraft.world.entity.animal.equine.Horse(net.minecraft.world.entity.EntityType.HORSE, p.level());
               h.setPos(p.getX(), p.getY(), p.getZ());
               h.setTamed(true);
               p.level().addFreshEntity(h);
               p.startRiding(h, true, true);
            });
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.Effects.mountOpacity = true;
               com.astra.Effects.mountOpacityValue = 30;
               client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               client.player.setXRot(20.0F);
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-oneclient-mount");
            context.runOnClient(client -> {
               System.out.println("[astra-test] oneclient mount riding=" + (client.player.getVehicle() != null));
               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }
      }
      // ASTRA_ONLY=v58: Design styles, pause cards look, AFK screen, totem pop settings, account switch animation.
      // ASTRA_ONLY=v59: the new advent calendar (doors from a made-up state), its reward card, the mod-gate
      // window, and the new 2.0.59 cosmetics on your own player.
      // ASTRA_ONLY=v59b: the pause menu in a Design theme, the merged Kill / Mace Effects pages.
      if ("v59b".equals(only())) {
         context.runOnClient(client -> {
            client.getWindow().setWindowed(1280, 720);
            client.options.guiScale().set(2);
            client.resizeDisplay();
         });
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            for (int t : new int[]{0, 3, 6}) {
               context.runOnClient(client -> {
                  com.astra.MenuTheme.set(com.astra.MenuTheme.THEMES.get(t));
                  com.astra.MenuTheme.btnColor = 0;
                  client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
               });
               context.waitTicks(15);
               context.takeScreenshot("astra-v59b-pause-theme" + t);
            }

            context.runOnClient(client -> {
               com.astra.MenuTheme.set(com.astra.MenuTheme.THEMES.get(0));
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).showModuleForTest("Kill Effects");
            });
            context.waitTicks(40);
            context.takeScreenshot("astra-v59b-kill");
            context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Mace Effects"));
            context.waitTicks(40);
            context.takeScreenshot("astra-v59b-mace");
            context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Totem"));
            context.waitTicks(30);
            context.takeScreenshot("astra-v59b-looks-totems");
            context.runOnClient(client -> client.setScreen(null));
         }

         return;
      }

      if ("v59".equals(only())) {
         context.runOnClient(client -> {
            client.getWindow().setWindowed(1280, 720);
            client.options.guiScale().set(2);
            client.resizeDisplay();
            com.astra.Advent.apply(adventStateForTest());
         });
         context.setScreen(() -> new com.astra.gui.AdventScreen(null));
         context.waitTicks(30);
         context.runOnClient(client -> com.astra.Advent.apply(adventStateForTest()));
         context.takeScreenshot("astra-v59-advent");
         context.runOnClient(client -> ((com.astra.gui.AdventScreen)client.screen).showCardForTest(9, "✔ Door 9: Reindeer Antlers, 100 Coins"));
         context.waitTicks(10);
         context.takeScreenshot("astra-v59-advent-card");
         context.setScreen(() -> null);
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            Object[][] looks = {{9219, 9767, 9805, 9256, "a"}, {9220, 9768, 9806, 9257, "b"}, {9221, 9769, 9805, 9258, "c"},
               {9222, 0, 0, 0, "d"}, {9223, 0, 0, 0, "e"}, {9224, 0, 0, 0, "f"}};
            for (Object[] l : looks) {
               context.runOnClient(client -> {
                  Cosmetics.pick("hat", (Integer)l[0]);
                  Cosmetics.pick("face", (Integer)l[1]);
                  Cosmetics.pick("waist", (Integer)l[2]);
                  Cosmetics.pick("aura", (Integer)l[3]);
               });
               context.waitTicks(25);
               context.takeScreenshot("astra-v59-front-" + l[4]);
            }

            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            Object[][] backs = {{9618, 9120}, {9619, 9121}, {9620, 9122}, {0, 9123}, {0, 9124}};
            for (Object[] b : backs) {
               context.runOnClient(client -> {
                  Cosmetics.pick("back", (Integer)b[0]);
                  Cosmetics.pick("cape", (Integer)b[1]);
               });
               context.waitTicks(25);
               context.takeScreenshot("astra-v59-back-" + b[0] + "-" + b[1]);
            }

            context.runOnClient(client -> {
               for (String k : new String[]{"hat", "face", "waist", "aura", "back", "cape"}) {
                  Cosmetics.pick(k, 0);
               }

               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         return;
      }

      if ("v58".equals(only())) {
         context.runOnClient(client -> {
            client.getWindow().setWindowed(1280, 720);
            client.options.guiScale().set(2);
            client.resizeDisplay();
         });
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(5);
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("DESIGN", null));
         context.waitTicks(8);
         context.takeScreenshot("astra-v58-styles");
         context.runOnClient(client -> {
            com.astra.MenuTheme.apply(com.astra.MenuTheme.STYLES.get(1));
            System.out.println("[astra-test] v58 style active=" + com.astra.MenuTheme.STYLES.get(1).active());
         });
         context.waitTicks(6);
         context.takeScreenshot("astra-v58-styles-picked");
         context.runOnClient(client -> com.astra.AccountSwitchFx.play("Steve", "Alex"));
         context.waitTicks(20);
         context.takeScreenshot("astra-v58-switch");
         context.setScreen(() -> null);
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               com.astra.Effects.pauseCards = true;
               com.astra.Effects.pauseCardsMusic = true;
               com.astra.PauseCards.testTrack = new com.astra.SpotifyWatcher.Track("Midnight Drive", "Astra Radio", 74, 212, true);
               client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
            });
            context.waitTicks(20);
            context.takeScreenshot("astra-v58-pause");
            context.runOnClient(client -> {
               com.astra.PauseCards.testTrack = null;
               client.setScreen(null);
               com.astra.AfkScreen.openForTest(client);
            });
            context.waitTicks(30);
            context.takeScreenshot("astra-v58-afk");
            context.runOnClient(client -> {
               client.setScreen(null);
               com.astra.TotemCustomizer.load();
               com.astra.TotemCustomizer.enabled = true;
               com.astra.TotemCustomizer.popSize = 0.5F;
               com.astra.TotemCustomizer.noSpin = true;
               com.astra.TotemCustomizer.centred = true;
               com.astra.TotemCustomizer.testPop();
            });
            context.waitTicks(8);
            context.takeScreenshot("astra-v58-pop");
            context.runOnClient(client -> {
               com.astra.TotemCustomizer.enabled = false;
               System.out.println("[astra-test] v58 done");
            });
         }
      }
      // ASTRA_ONLY=pausecards: music, Social bar, profile and quick buttons in the pause menu.
      if ("pausecards".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               com.astra.Effects.pauseCards = true;
               com.astra.Effects.pauseCardsMusic = true;
               com.astra.PauseCards.testTrack = new com.astra.SpotifyWatcher.Track("Freddihd23", "#krank streamen mit allen", 187, 420, true);
               client.options.guiScale().set(2);
               client.resizeDisplay();
               client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
            });
            context.waitTicks(20);
            context.takeScreenshot("astra-pausecards");
            context.runOnClient(client -> {
               int[] b = com.astra.PauseCards.boxForTest(client.screen);
               System.out.println("[astra-test] pausecards box=" + (b == null ? "none" : b[0] + "," + b[1] + "," + b[2] + "," + b[3]) + " screen=" + client.screen.width + "x" + client.screen.height);
               com.astra.PauseCards.testTrack = null;
               com.astra.ScreenGuard.input();
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-pausecards-nomusic");
            context.setScreen(() -> null);
         }
      }
      // ASTRA_ONLY=poly: nametag look, time & moon, weather strength, crosshair on mobs, hitbox colours, hand blur.
      if ("poly".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runOnServer(server -> {
               var p = server.getPlayerList().getPlayers().get(0);
               var z = new net.minecraft.world.entity.monster.zombie.Zombie(p.level());
               z.setPos(p.getX() + 3, p.getY(), p.getZ());
               z.setNoAi(true);
               z.setCustomName(net.minecraft.network.chat.Component.literal("Big Tag"));
               z.setCustomNameVisible(true);
               p.level().addFreshEntity(z);
            });
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               client.options.setCameraType(CameraType.FIRST_PERSON);
               client.player.setYRot(-90.0F);
               client.player.setXRot(-5.0F);
               com.astra.Effects.nametagStyle = true;
               com.astra.Effects.nametagScale = 200;
               com.astra.Effects.nametagHeight = 30;
               com.astra.Effects.nametagBg = true;
               com.astra.Effects.nametagBgColor = 0x3355FF;
               com.astra.Effects.nametagBgOpacity = 70;
               com.astra.Effects.nametagShadow = true;
               com.astra.Effects.crosshairAddons = true;
               com.astra.Effects.xhairMobs = true;
               com.astra.Effects.hitboxHurtColour = true;
               com.astra.Effects.hitboxAimColour = true;
               client.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.IN_OVERLAY);
               client.debugEntries.setOverlayVisible(false);
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-poly-tag");
            context.runOnClient(client -> {
               System.out.println("[astra-test] poly xhair tint=" + Integer.toHexString(com.astra.CustomCrosshair.targetTint()) + " pick=" + client.crosshairPickEntity);
               // time & moon
               com.astra.Effects.timeChanger = true;
               com.astra.Effects.timeMode = 0;
               com.astra.Effects.timeValue = 18000;
               com.astra.Effects.moonPhase = 6;
               long t1 = client.level.getDayTime();
               com.astra.Effects.timeMode = 1;
               long t2 = client.level.getDayTime();
               com.astra.Effects.moonPhase = 1;
               long t3 = client.level.getDayTime();
               System.out.println("[astra-test] poly time fixed=" + (t1 % 24000) + " real=" + (t2 % 24000) + " realMoon=" + com.astra.TimeMoon.moon() + " now=" + java.time.LocalTime.now());
               com.astra.Effects.timeMode = 0;
               com.astra.Effects.moonPhase = 2;
               com.astra.Effects.weatherChanger = true;
               com.astra.Effects.weatherMode = 1;
               com.astra.Effects.rainStrength = 40;
               System.out.println("[astra-test] poly rain=" + client.level.getRainLevel(1.0F));
               com.astra.Effects.motionBlur = true;
               com.astra.Effects.motionBlurHand = false;
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-poly-night");
            context.runOnClient(client -> {
               System.out.println("[astra-test] poly blurNoHand=" + com.astra.MotionBlur.workedForTest());
               com.astra.Effects.motionBlur = false;
               com.astra.Effects.motionBlurHand = true;
               com.astra.Effects.weatherChanger = false;
               com.astra.Effects.timeChanger = false;
               com.astra.Effects.moonPhase = 0;
               com.astra.Effects.nametagStyle = false;
               client.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES, net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.NEVER);
            });
         }
      }
      // ASTRA_ONLY=menuanim: pause menu, chat and tab list open smoothly.
      if ("menuanim".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               com.astra.Effects.menuAnim = true;
               com.astra.Effects.menuAnimStyle = 2;
               com.astra.Effects.menuAnimMillis = 800;
               client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
            });
            context.waitTicks(4);
            context.takeScreenshot("astra-menuanim-pause-mid");
            context.runOnClient(client -> System.out.println("[astra-test] menuanim pause mid=" + com.astra.MenuAnim.progressForTest(client.screen)));
            context.waitTicks(20);
            context.runOnClient(client -> {
               System.out.println("[astra-test] menuanim pause done=" + com.astra.MenuAnim.progressForTest(client.screen));
               com.astra.ScreenGuard.input();
               client.setScreen(null);
            });
            context.waitTicks(5);
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false)));
            context.waitTicks(4);
            context.takeScreenshot("astra-menuanim-chat-mid");
            context.runOnClient(client -> {
               System.out.println("[astra-test] menuanim chat mid=" + com.astra.MenuAnim.progressForTest(client.screen));
               com.astra.ScreenGuard.input();
               client.setScreen(null);
               client.gui.getTabList().setVisible(true);
            });
            context.waitTicks(4);
            context.takeScreenshot("astra-menuanim-tab-mid");
            context.runOnClient(client -> {
               client.gui.getTabList().setVisible(false);
               com.astra.Effects.menuAnimMillis = 220;
            });
         }
      }
      // ASTRA_ONLY=oneclient2: better grass, chat design, effect bars, tooltip scroll.
      if ("oneclient2".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runOnServer(server -> {
               var level = server.overworld();
               var p = server.getPlayerList().getPlayers().get(0);
               var base = p.blockPosition();
               for (int dx = 2; dx < 9; dx++) {
                  for (int dz = -4; dz < 5; dz++) {
                     for (int h = 0; h < 9 - dx; h++) {
                        level.setBlockAndUpdate(base.offset(dx, h, dz), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState());
                     }
                  }
               }
               p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 1200));
               p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 400));
               p.teleportTo(level, base.getX() + 0.5, base.getY(), base.getZ() + 0.5, java.util.Set.of(), -90.0F, 10.0F, true);
            });
            context.waitTicks(10);
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               com.astra.Effects.betterGrass = true;
               com.astra.Effects.betterGrassMode = 0;
               com.astra.BetterGrass.refresh();
            });
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(30);
            context.takeScreenshot("astra-oc2-grass-fancy");
            context.runOnClient(client -> {
               com.astra.Effects.betterGrass = false;
               com.astra.BetterGrass.refresh();
            });
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(30);
            context.takeScreenshot("astra-oc2-grass-off");
            context.runOnClient(client -> {
               for (int i = 0; i < 6; i++) {
                  client.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("<Player" + i + "> hello there number " + i));
               }
               var bars = client.player.getActiveEffects().stream().map(e -> e.getEffect().getRegisteredName() + "=" + com.astra.EffectBars.fill(e)).toList();
               System.out.println("[astra-test] oc2 bars " + bars + " chatSlide=" + com.astra.ChatDesign.slide());
            });
            context.waitTicks(20);
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.ChatScreen("typing here", false)));
            context.waitTicks(20);
            context.takeScreenshot("astra-oc2-chat");
            context.runOnClient(client -> {
               com.astra.ScreenGuard.input();
               client.setScreen(null);
            });
            context.waitTicks(5);
            context.runOnClient(client -> {
               java.util.List<net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent> l = new java.util.ArrayList<>();
               com.astra.TooltipScroll.offset(l);
               boolean took = com.astra.TooltipScroll.scroll(-2.0);
               com.astra.TooltipScroll.offset(l);
               System.out.println("[astra-test] oc2 tooltip scrolled=" + took + " y=" + com.astra.TooltipScroll.yForTest());
            });
         }
      }
      // ASTRA_ONLY=skylyrics: lyrics big in the sky, word by word.
      if ("skylyrics".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               client.player.setXRot(-12.0F);
               com.astra.Effects.lyrics = true;
               com.astra.Effects.lyricsPlace = 0;
               com.astra.Effects.lyricsColor = 0xFFB36B;
               com.astra.LyricsHud.startDemo(java.util.List.of(new com.astra.Lyrics.Line(0L, "Von hier an blind"), new com.astra.Lyrics.Line(2600L, "Wir sind die Helden heute Nacht"), new com.astra.Lyrics.Line(6000L, "End")));
            });
            context.waitTicks(3);
            context.takeScreenshot("astra-sky-a");
            context.waitTicks(5);
            context.takeScreenshot("astra-sky-b");
            context.waitTicks(30);
            context.takeScreenshot("astra-sky-c");
            context.waitTicks(15);
            context.takeScreenshot("astra-sky-d");
            context.waitTicks(4);
            context.takeScreenshot("astra-sky-e");
            context.waitTicks(30);
            context.takeScreenshot("astra-sky-f");
         }

         return;
      }

      // ASTRA_ONLY=titlewardrobe: the wardrobe card left of the title screen buttons.
      if ("titlewardrobe".equals(only())) {
         context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
         for (boolean astraGui : new boolean[]{true, false}) {
            context.runOnClient(client -> {
               com.astra.Effects.customTitle = astraGui;
               com.astra.Effects.titleWardrobe = true;
               client.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
            });
            context.waitTicks(60);
            context.takeScreenshot("titlewardrobe-" + (astraGui ? "astra" : "normal"));
            int[] c = context.computeOnClient(cl -> com.astra.gui.TitleWardrobe.cardForTest());
            System.out.println("[astra-test] titlewardrobe card=" + (c == null ? "none" : c[0] + "," + c[1] + "," + c[2] + "," + c[3]));
         }

         return;
      }

      // ASTRA_ONLY=pausewardrobe: the wardrobe card left of the escape menu buttons.
      if ("pausewardrobe".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
            for (boolean astraGui : new boolean[]{true, false}) {
               context.runOnClient(client -> {
                  com.astra.Effects.customTitle = astraGui;
                  com.astra.Effects.pauseWardrobe = true;
                  client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
               });
               context.waitTicks(25);
               context.takeScreenshot("pausewardrobe-" + (astraGui ? "astra" : "normal"));
               int[] c = context.computeOnClient(cl -> com.astra.gui.TitleWardrobe.cardForTest());
               System.out.println("[astra-test] pausewardrobe card=" + (c == null ? "none" : c[0] + "," + c[1] + "," + c[2] + "," + c[3]));
            }
         }

         return;
      }

      // ASTRA_ONLY=menufx: Rainy, Sakura and Polar Lights behind the menu.
      if ("menufx".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
            for (int m = 1; m <= 3; m++) {
               int mode = m;
               context.runOnClient(client -> {
                  com.astra.MenuTheme.apply(com.astra.MenuTheme.STYLES.get(mode - 1));
                  client.setScreen(new AstraScreen(null));
                  ((AstraScreen)client.screen).goNavForTest("MODULES");
               });
               context.waitTicks(25);
               context.takeScreenshot("menufx-" + mode + "-a");
               context.waitTicks(30);
               context.takeScreenshot("menufx-" + mode + "-b");
            }

            context.runOnClient(client -> ((AstraScreen)client.screen).goNavForTest("DESIGN"));
            context.waitTicks(30);
            context.takeScreenshot("menufx-design");
            context.runOnClient(client -> com.astra.Ambience.pick(0));
         }

         return;
      }

      // ASTRA_ONLY=genprev: the previews drawn by Astra (no stand-in in the world).
      if ("genprev".equals(only())) {
         context.runOnClient(client -> System.out.println("[astra-test] removed hugo modules still listed: " + AstraScreen.moduleNamesForTest().stream()
            .filter(n -> n.matches(".*(Price Calculator|Price Pings|Anti Leak|Calculator|Player Totem Counter|RRLS).*")).toList()));
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
            context.waitTicks(10);
            String[][] shots = {{"Kill Effects", "blackhole"}, {"Kill Effects", "lightning"}, {"Kill Effects", "heart"}, {"Mace Effects", ""}, {"Pop Chams", ""}, {"Renders", ""}};
            for (String[] sh : shots) {
               context.runOnClient(client -> {
                  if (!sh[1].isEmpty()) {
                     com.astra.styles.StyleFx.killEffect = sh[1];
                  }
                  client.setScreen(new AstraScreen(null));
                  ((AstraScreen)client.screen).showModuleForTest(sh[0]);
               });
               context.waitTicks(13);
               context.takeScreenshot("genprev-" + sh[0].replace(" ", "") + sh[1] + "-a");
               context.waitTicks(9);
               context.takeScreenshot("genprev-" + sh[0].replace(" ", "") + sh[1] + "-b");
               System.out.println("[astra-test] genprev entities=" + context.computeOnClient(c -> {
                  int n = 0;
                  for (var e : c.level.entitiesForRendering()) {
                     n++;
                  }
                  return n;
               }));
            }
         }

         return;
      }

      // ASTRA_ONLY=v61: Active / Favorites tabs with hearts, Key lookup, wardrobe try-on, the preview behind a wall.
      if ("v61".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               if (!com.astra.ModuleFavorites.has("TNT Timer")) {
                  com.astra.ModuleFavorites.toggle("TNT Timer");
               }
               if (!com.astra.ModuleFavorites.has("Zoom")) {
                  com.astra.ModuleFavorites.toggle("Zoom");
               }
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).showNavForTest("MODULES", "Active");
            });
            context.waitTicks(20);
            context.takeScreenshot("astra-v61-active");
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", "Favorites"));
            context.waitTicks(20);
            context.takeScreenshot("astra-v61-favorites");
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", "All"));
            context.waitTicks(20);
            context.takeScreenshot("astra-v61-all");
            context.runOnClient(client -> {
               var s = new com.astra.gui.KeyLookupScreen(null);
               client.setScreen(s);
               s.lookupForTest(com.mojang.blaze3d.platform.InputConstants.getKey(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_F, 0, 0)));
               System.out.println("[astra-test] v61 keylookup F found=" + s.foundForTest());
            });
            context.waitTicks(20);
            context.takeScreenshot("astra-v61-keylookup");
            context.runOnClient(client -> {
               var wings = com.astra.Cosmetics.all().stream().filter(c -> c.kind().equals("wings")).findFirst().orElse(null);
               System.out.println("[astra-test] v61 tryon " + (wings == null ? "none" : wings.name()));
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).goNavForTest("WARDROBE");
               com.astra.Cosmetics.tryOn = wings;
            });
            context.waitTicks(20);
            context.takeScreenshot("astra-v61-tryon");
            // a wall right in front: the effect preview shows the stage instead
            sp.getServer().runOnServer(server -> {
               var p = server.getPlayerList().getPlayers().get(0);
               var lvl = p.level();
               p.teleportTo(lvl, p.getX(), p.getY(), p.getZ(), java.util.Set.of(), -90.0F, 0.0F, true);
               for (int dy = 0; dy < 4; dy++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     lvl.setBlockAndUpdate(net.minecraft.core.BlockPos.containing(p.getX() + 2, p.getY() + dy, p.getZ() + dz), net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState());
                  }
               }
            });
            context.waitTicks(10);
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).showModuleForTest("Pop Chams");
            });
            context.waitTicks(40);
            context.takeScreenshot("astra-v61-preview-wall");
            context.runOnClient(client -> client.setScreen(null));
         }

         return;
      }

      // ASTRA_ONLY=sodiumgui (run with -PwithSodium): menus and Dynamic Lights with Sodium installed.
      if ("sodiumgui".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runOnServer(server -> {
               var p = server.getPlayerList().getPlayers().get(0);
               p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH));
            });
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               com.astra.Effects.dynLights = true;
               com.astra.Effects.dynLightsSpeed = 0;
            });
            for (int i = 0; i < 6; i++) {
               int k = i;
               sp.getServer().runOnServer(server -> {
                  var p = server.getPlayerList().getPlayers().get(0);
                  p.teleportTo(p.level(), p.getX() + 3, p.getY(), p.getZ(), java.util.Set.of(), k * 30.0F, 0.0F, true);
               });
               context.waitTicks(10);
            }

            context.takeScreenshot("astra-sodium-dynlights");
            for (String nav : new String[]{"MODULES", "EFFECTS", "LOOKS", "DESIGN", "SETTINGS", "WARDROBE"}) {
               context.runOnClient(client -> {
                  if (!(client.screen instanceof AstraScreen)) {
                     client.setScreen(new AstraScreen(null));
                  }
                  ((AstraScreen)client.screen).goNavForTest(nav);
               });
               context.waitTicks(25);
               context.takeScreenshot("astra-sodium-" + nav.toLowerCase());
            }

            context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Pop Chams"));
            context.waitTicks(40);
            context.takeScreenshot("astra-sodium-popchams");
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
            context.waitTicks(15);
            context.takeScreenshot("astra-sodium-pause");
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.options.VideoSettingsScreen(client.screen, client, client.options)));
            context.waitTicks(15);
            context.takeScreenshot("astra-sodium-video");
            context.runOnClient(client -> client.setScreen(null));
         }

         return;
      }

      // ASTRA_ONLY=shadow: Item Shadows off and on.
      if ("shadow".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("tp @a 0 -60 0 0 40");
            for (int k = 0; k < 4; k++) {
               sp.getServer().runCommand("execute at @p run summon minecraft:item ~" + (k - 1.5) + " ~ ~3 {Item:{id:\"minecraft:totem_of_undying\",count:1},PickupDelay:32767,Age:-32768}");
            }
            context.runOnClient(client -> com.astra.Effects.itemShadows = false);
            context.waitTicks(40);
            context.takeScreenshot("shadow-off");
            context.runOnClient(client -> com.astra.Effects.itemShadows = true);
            context.waitTicks(5);
            context.takeScreenshot("shadow-on");
         }

         return;
      }

      // ASTRA_ONLY=upgrade: an update keeps every setting; locked modules come back once the rank is back.
      if ("upgrade".equals(only())) {
         context.runOnClient(client -> {
            com.google.gson.JsonObject before = com.astra.Effects.toJson();
            // Flip every switch, as an old install with other settings would have them.
            com.google.gson.JsonObject old = before.deepCopy();
            for (String k : before.keySet()) {
               if (before.get(k).isJsonPrimitive() && before.get(k).getAsJsonPrimitive().isBoolean()) {
                  old.addProperty(k, !before.get(k).getAsBoolean());
               }
            }
            com.astra.Effects.apply(old);
            com.google.gson.JsonObject after = com.astra.Effects.toJson();
            java.util.Set<String> ground = java.util.Set.of("item_spread", "item_physics", "item_scale", "item_shadows", "far_items", "loot_beams",
               "item_highlight_ground", "perf_item_piles", "dyn_lights_items");
            java.util.List<String> lost = new java.util.ArrayList<>();
            for (String k : old.keySet()) {
               if (!ground.contains(k) && !java.util.Objects.equals(old.get(k), after.get(k))) {
                  lost.add(k + " " + old.get(k) + "->" + after.get(k));
               }
            }
            System.out.println("[astra-test] upgrade lost " + lost.size() + " " + lost);
            com.astra.Effects.apply(before);

            // Locked while the rank is missing, back on once it is there.
            com.astra.Effects.popCounter = true;
            com.astra.Plus.lockedForTest = true;
            com.astra.gui.MenuShell.lockedOff();
            boolean offWhileLocked = !com.astra.Effects.popCounter;
            com.astra.Plus.lockedForTest = false;
            com.astra.gui.MenuShell.lockedOff();
            System.out.println("[astra-test] upgrade locked off=" + offWhileLocked + " back=" + com.astra.Effects.popCounter
               + " remembered=" + com.astra.Effects.lockedOff);
            com.astra.Effects.apply(before);
         });
         return;
      }

      // ASTRA_ONLY=fxpreviews: the effect previews (kill, death, kill streak, mace) and Pack Skies.
      if ("fxpreviews".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.runOnClient(client -> {
            com.astra.PvpFx.load();
            com.astra.PvpFx.deathEffect = "lightning";
            com.astra.PvpFx.streakStyle = 1;
         });
         for (String mod : new String[]{"Kill Effects", "Death Effects", "Killstreak Styles", "Mace Effects", "Pack Skies"}) {
            context.runOnClient(client -> System.out.println("[astra-test] open " + mod + " " + ((AstraScreen)client.screen).openModuleForTest(mod)));
            for (int k = 0; k < 3; k++) {
               context.waitTicks(k == 0 ? 20 : 9);
               context.takeScreenshot("fx-" + mod.toLowerCase().replace(' ', '_') + "-" + k);
            }
         }
         return;
         }
      }

      // ASTRA_ONLY=menuopen: opening the Astra menu with thousands of server styles never waits for the pack scan.
      if ("menuopen".equals(only())) {
         for (int i = 0; i < 4; i++) {
            final int n = i;
            context.runOnClient(client -> {
               if (n == 2) {
                  com.astra.VariantRegistry.invalidate();
               }
               long t0 = System.nanoTime();
               client.setScreen(new AstraScreen(null));
               long ms = (System.nanoTime() - t0) / 1_000_000L;
               int styles = 0;
               for (var l : com.astra.VariantRegistry.get().values()) {
                  styles += l.size();
               }
               System.out.println("[astra-test] menuopen " + n + " took " + ms + " ms, variants=" + styles + " gen=" + com.astra.VariantRegistry.generation());
            });
            context.waitTicks(10);
            context.takeScreenshot("menuopen-" + n);
            context.setScreen(() -> null);
            context.waitTicks(n == 0 ? 600 : 100);
         }
         return;
      }

      // ASTRA_ONLY=totempop: the pop counter's look on a nametag, Styles > Totem with the pop particles, the module pages.
      if ("totempop".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         java.util.UUID other = java.util.UUID.fromString("2b636163-421b-45b5-ac70-8e0cbc1c8c71");
         context.runOnClient(client -> {
            var friend = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(other, "Shocie"));
            friend.snapTo(client.player.getX(), client.player.getY(), client.player.getZ() + 3, 180.0F, 0.0F);
            client.level.addEntity(friend);
            com.astra.CombatTracker.popsForTest(other, 4);
            com.astra.Effects.popCounter = true;
            com.astra.Effects.popNametag = true;
            com.astra.Effects.popIcon = 1;
            com.astra.Effects.popFormat = 0;
            client.player.setYRot(0.0F);
            client.player.setXRot(0.0F);
            System.out.println("[astra-test] totempop itemPhysics=" + com.astra.Effects.itemPhysics);
         });
         context.waitTicks(20);
         context.takeScreenshot("totempop-nametag-right");
         context.runOnClient(client -> {
            com.astra.Effects.popIcon = 3;
            com.astra.Effects.popFormat = 4;
            com.astra.Effects.popLeft = true;
            com.astra.Effects.popItalic = true;
         });
         context.waitTicks(5);
         context.takeScreenshot("totempop-nametag-left");
         context.runOnClient(client -> {
            var s = new com.astra.gui.AstraScreen(null);
            client.setScreen(s);
            s.openGroup(com.astra.Group.TOTEMS);
         });
         context.waitTicks(20);
         context.takeScreenshot("totempop-styles-totem");
         context.runOnClient(client -> {
            var s = (com.astra.gui.AstraScreen)client.screen;
            s.showModuleForTest("Custom Totem Pop Particle");
         });
         context.waitTicks(20);
         context.takeScreenshot("totempop-particles");
         context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).showModuleForTest("Totem Pop Counter"));
         context.waitTicks(20);
         context.takeScreenshot("totempop-counter-page");
         context.runOnClient(client -> client.setScreen(null));
         }
         return;
      }

      // ASTRA_ONLY=fxlook: Renders looks on a player in the world, and the Effects pages' previews (on and off).
      if ("fxlook".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.Effects.glowPlayers = true;
               com.astra.Effects.glowSelf = true;
               com.astra.Effects.glowSeeThrough = false;
               com.astra.Effects.glowColor = 0xFF5AB4;
               com.astra.Effects.glowColor2 = 0x55D6FF;
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            String fxStyles = System.getenv("ASTRA_FX_STYLES");
            for (int style = 0; style < com.astra.Looks.PLAYER_STYLES.length; style++) {
               if (fxStyles != null && !fxStyles.isEmpty() && !("," + fxStyles + ",").contains("," + style + ",")) {
                  continue;
               }
               int st = style;
               context.runOnClient(client -> com.astra.Effects.glowStyle = st);
               context.waitTicks(8);
               context.takeScreenshot("fxlook-world-" + st);
            }

            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.FIRST_PERSON);
               com.astra.Effects.glowSelf = false;
               com.astra.Effects.glowPlayers = false;
               com.astra.Effects.glowStyle = 7;
               com.astra.Effects.killEffect = com.astra.Effects.KillEffect.OFF;
               com.astra.Effects.maceRing = false;
               com.astra.Effects.popChams = false;
               com.astra.Trails.on = false;
               client.setScreen(new AstraScreen(null));
            });
            context.waitTicks(10);
            String[][] pages = {{"Renders", "off"}, {"Kill Effects", "off"}, {"Mace Effects", "off"}, {"Pop Chams", "off"}, {"Trails", "off"},
               {"Renders", "on"}, {"Kill Effects", "on"}, {"Mace Effects", "on"}, {"Pop Chams", "on"}, {"Trails", "on"}};
            for (String[] pg : pages) {
               boolean on = pg[1].equals("on");
               context.runOnClient(client -> {
                  if (on) {
                     com.astra.Effects.glowPlayers = true;
                     com.astra.Effects.glowStyle = 9;
                     com.astra.Effects.killEffect = com.astra.Effects.KillEffect.BLACK_HOLE;
                     com.astra.Effects.maceRing = true;
                     com.astra.Effects.popChams = true;
                     com.astra.Trails.on = true;
                  }
                  com.astra.gui.MenuShell.labTest(0, "EFFECTS", pg[0]);
               });
               String nm = pg[0].toLowerCase(java.util.Locale.ROOT).replace(' ', '-');
               context.waitTicks(30);
               context.takeScreenshot("fxlook-" + nm + "-" + pg[1] + "-a");
               context.waitTicks(17);
               context.takeScreenshot("fxlook-" + nm + "-" + pg[1] + "-b");
            }

            context.runOnClient(client -> {
               com.astra.Effects.glowPlayers = false;
               com.astra.Effects.killEffect = com.astra.Effects.KillEffect.OFF;
               com.astra.Effects.maceRing = false;
               com.astra.Effects.popChams = false;
               com.astra.Trails.on = false;
               com.astra.gui.MenuShell.labTest(0, "MODULES", null);
               client.setScreen(null);
            });
         }
         return;
      }

      // ASTRA_ONLY=helpers: menu background, groups, totem pop settings + panel, unified previews.
      if ("helpers".equals(only())) {
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen())));
         context.waitTicks(30);
         context.takeScreenshot("helpers-serverlist");
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.TitleScreen()));
         context.waitTicks(30);
         context.takeScreenshot("helpers-title");
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> client.setScreen(new AstraScreen(null)));
            context.waitTicks(10);
            context.runOnClient(client -> com.astra.gui.MenuShell.labTest(0, "MODULES", "Totem Pop Counter"));
            context.waitTicks(25);
            context.takeScreenshot("helpers-totem-page");
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.GROUPS));
            context.waitTicks(25);
            context.takeScreenshot("helpers-groups");
            context.runOnClient(client -> com.astra.gui.MenuShell.labTest(0, "WARDROBE", null));
            context.waitTicks(40);
            context.takeScreenshot("helpers-wardrobe");
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.TOTEMS));
            context.waitTicks(40);
            context.takeScreenshot("helpers-styles-totem");
            context.runOnClient(client -> {
               com.astra.gui.MenuShell.labTest(0, "MODULES", null);
               client.setScreen(null);
               com.astra.Effects.popCounter = true;
               com.astra.Effects.popPanel = true;
               com.astra.Effects.popPanelStyle = 0;
               com.astra.Effects.popPanelWho = 1;
               com.astra.Effects.popIcon = 1;
            });
            context.waitTicks(20);
            context.takeScreenshot("helpers-hud-panel");
            context.runOnClient(client -> com.astra.Effects.popPanel = false);
         }
         return;
      }

      // ASTRA_ONLY=buttons: vanilla buttons and sliders in the Glass / Graphite look (hover, sliders, off switch).
      if ("buttons".equals(only())) {
         context.runOnClient(client -> {
            com.astra.MenuTheme.themedButtons = true;
            com.astra.MenuTheme.menuLook = 0;
         });
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.TitleScreen()));
         context.waitTicks(40);
         context.takeScreenshot("buttons-title");
         buttonsHover(context, "menu.singleplayer");
         context.takeScreenshot("buttons-title-hover");
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.options.OptionsScreen(new net.minecraft.client.gui.screens.TitleScreen(), client.options)));
         context.waitTicks(20);
         context.takeScreenshot("buttons-options");
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen())));
         context.waitTicks(30);
         context.takeScreenshot("buttons-serverlist");
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> client.setScreen(new PauseScreen(true)));
            context.waitTicks(30);
            context.takeScreenshot("buttons-pause");
            buttonsHover(context, "menu.options");
            context.takeScreenshot("buttons-pause-hover");
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.options.VideoSettingsScreen(new PauseScreen(true), client, client.options)));
            context.waitTicks(20);
            context.takeScreenshot("buttons-video");
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.options.SoundOptionsScreen(new PauseScreen(true), client.options)));
            context.waitTicks(20);
            context.takeScreenshot("buttons-sound");
            context.runOnClient(client -> com.astra.MenuTheme.menuLook = 1);
            context.runOnClient(client -> client.setScreen(new PauseScreen(true)));
            context.waitTicks(20);
            context.takeScreenshot("buttons-pause-graphite");
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.options.VideoSettingsScreen(new PauseScreen(true), client, client.options)));
            context.waitTicks(20);
            context.takeScreenshot("buttons-video-graphite");
            context.runOnClient(client -> {
               com.astra.MenuTheme.menuLook = 2;
               client.setScreen(new PauseScreen(true));
            });
            context.waitTicks(20);
            context.takeScreenshot("buttons-pause-classic");
            context.runOnClient(client -> {
               com.astra.MenuTheme.menuLook = 0;
               com.astra.MenuTheme.themedButtons = false;
               client.setScreen(new PauseScreen(true));
            });
            context.waitTicks(20);
            context.takeScreenshot("buttons-pause-off");
            context.runOnClient(client -> {
               com.astra.MenuTheme.themedButtons = true;
               client.setScreen(null);
            });
         }
         return;
      }

      // ASTRA_ONLY=freemods: without Astra+ every module in the list is open.
      if ("looktabs".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> client.setScreen(new AstraScreen(null)));
            context.waitTicks(5);
            for (int look = 0; look < 3; look++) {
               int lk = look;
               context.runOnClient(client -> {
                  com.astra.gui.MenuShell.labTest(lk, "MODULES", null);
                  ((AstraScreen)client.screen).goNavForTest("LOOKS");
               });
               context.waitTicks(30);
               context.takeScreenshot("looktabs-" + look + "-a");
               context.runOnClient(client -> {
                  float[] r = com.astra.gui.MenuShell.lookTabsForTest();
                  for (int i = 0; i < 6; i++) {
                     client.screen.mouseScrolled(r[0] + r[2] / 2.0F, r[1] + r[3] / 2.0F, 0.0, -1.0);
                  }
                  System.out.println("[astra-test] looktabs look=" + lk + " row=" + java.util.Arrays.toString(r));
               });
               context.waitTicks(30);
               context.runOnClient(client -> System.out.println("[astra-test] looktabs look=" + lk + " afterWheel=" + java.util.Arrays.toString(com.astra.gui.MenuShell.lookTabsForTest())));
               context.takeScreenshot("looktabs-" + look + "-b");
               context.runOnClient(client -> {
                  float[] r = com.astra.gui.MenuShell.lookTabsForTest();
                  client.screen.mouseScrolled(r[0] + r[2] / 2.0F, r[1] + r[3] / 2.0F, 2.0, 0.0);
               });
               context.waitTicks(30);
               context.runOnClient(client -> System.out.println("[astra-test] looktabs look=" + lk + " afterSwipe=" + java.util.Arrays.toString(com.astra.gui.MenuShell.lookTabsForTest())));
            }
            context.runOnClient(client -> {
               com.astra.gui.MenuShell.labTest(0, "MODULES", null);
               client.setScreen(null);
            });
         }
         return;
      }

      if ("labmenu".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> client.setScreen(new AstraScreen(null)));
            context.waitTicks(5);
            String[][] shots = {{"0", "MODULES", ""}, {"1", "MODULES", ""}, {"0", "SETTINGS", ""}, {"0", "MODULES", "Totem Pop Counter"}, {"0", "WARDROBE", ""}, {"1", "DESIGN", ""}, {"2", "MODULES", ""}};
            for (String[] s : shots) {
               context.runOnClient(client -> com.astra.gui.MenuShell.labTest(Integer.parseInt(s[0]), s[1], s[2].isEmpty() ? null : s[2]));
               context.waitTicks(25);
               context.takeScreenshot("lab-" + s[0] + "-" + s[1].toLowerCase() + (s[2].isEmpty() ? "" : "-module"));
            }

            for (int look = 0; look < 2; look++) {
               int lk = look;
               context.runOnClient(client -> {
                  com.astra.gui.MenuShell.labTest(lk, "MODULES", null);
                  ((AstraScreen)client.screen).goNavForTest("LOOKS");
               });
               context.waitTicks(30);
               context.takeScreenshot("lab-" + look + "-looks");
            }
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.SHIELDS));
            context.waitTicks(30);
            context.takeScreenshot("lab-1-looks-shield");
            context.runOnClient(client -> com.astra.gui.MenuShell.labTest(0, "WARDROBE", null));
            context.waitTicks(20);
            context.runOnClient(client -> com.astra.Plus.lockedForTest = true);
            context.waitTicks(40);
            context.takeScreenshot("lab-0-wardrobe-locked");
            context.runOnClient(client -> {
               com.astra.Plus.lockedForTest = false;
               com.astra.gui.MenuShell.labTest(0, "MODULES", null);
               client.setScreen(null);
            });
         }
         return;
      }

      if ("freemods".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.Plus.lockedForTest = true;
               int locked = 0;
               for (String n : com.astra.gui.MenuShell.moduleNamesForTest()) {
                  if (!com.astra.Plus.allowed(com.astra.gui.MenuShell.groupOfForTest(n), n)) {
                     locked++;
                     System.out.println("[astra-test] freemods locked " + n);
                  }
               }
               System.out.println("[astra-test] freemods has=" + com.astra.Plus.has() + " locked=" + locked + " wardrobeOpen=" + com.astra.Plus.allowed(com.astra.Group.COSMETIC_CAPES, null));
               var s = new AstraScreen(null);
               client.setScreen(s);
            });
            context.waitTicks(20);
            context.takeScreenshot("freemods");
            context.runOnClient(client -> {
               client.setScreen(null);
               com.astra.Plus.lockedForTest = false;
            });
         }
         return;
      }

      // ASTRA_ONLY=servertag: servers that draw their own nametags (hidden vanilla tag + text displays), like duelprac.
      if ("servertag".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(40);
            java.util.UUID a = java.util.UUID.fromString("2b636163-421b-45b5-ac70-8e0cbc1c8c71");
            java.util.UUID b = java.util.UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");
            context.runOnClient(client -> {
               client.options.hideGui = false;
               var sb = client.level.getScoreboard();
               var team = sb.addPlayerTeam("srv_hidden");
               team.setNameTagVisibility(net.minecraft.world.scores.Team.Visibility.NEVER);
               // A: vanilla tag hidden, the server's two lines ride the player
               var pa = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(a, "Shocie"));
               pa.snapTo(client.player.getX() - 1.2, client.player.getY(), client.player.getZ() + 4, 180.0F, 0.0F);
               client.level.addEntity(pa);
               sb.addPlayerToTeam("Shocie", team);
               var da = new net.minecraft.world.entity.Display.TextDisplay(net.minecraft.world.entity.EntityType.TEXT_DISPLAY, client.level);
               da.setText(net.minecraft.network.chat.Component.literal("§c[Ranked] §fShocie\n§7ELO §e1520"));
               da.setBillboardConstraints(net.minecraft.world.entity.Display.BillboardConstraints.CENTER);
               da.setTransformation(new com.mojang.math.Transformation(new org.joml.Vector3f(0.0F, 0.15F, 0.0F), null, null, null));
               da.snapTo(pa.getX(), pa.getY() + 1.8, pa.getZ(), 0.0F, 0.0F);
               client.level.addEntity(da);
               da.startRiding(pa, true, false);
               // B: vanilla name shown, the server adds a line floating over it
               var pb = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(b, "Notch"));
               pb.snapTo(client.player.getX() + 1.2, client.player.getY(), client.player.getZ() + 4, 180.0F, 0.0F);
               client.level.addEntity(pb);
               var db = new net.minecraft.world.entity.Display.TextDisplay(net.minecraft.world.entity.EntityType.TEXT_DISPLAY, client.level);
               db.setText(net.minecraft.network.chat.Component.literal("§b✦ Season 4 ✦"));
               db.setBillboardConstraints(net.minecraft.world.entity.Display.BillboardConstraints.CENTER);
               db.snapTo(pb.getX(), pb.getY() + 2.35, pb.getZ(), 0.0F, 0.0F);
               client.level.addEntity(db);
               com.astra.CombatTracker.popsForTest(a, 3);
               com.astra.CombatTracker.popsForTest(b, 5);
               com.astra.Effects.popCounter = true;
               com.astra.Effects.popNametag = true;
               client.player.setYRot(0.0F);
               client.player.setXRot(-8.0F);
            });
            context.waitTicks(30);
            context.runOnClient(client -> {
               for (var e : client.level.entitiesForRendering()) {
                  if (e instanceof net.minecraft.world.entity.player.Player p && p != client.player) {
                     System.out.println("[astra-test] servertag " + p.getName().getString() + " top=" + com.astra.ServerNametags.top(p));
                  }
               }
            });
            context.takeScreenshot("servertag");
            // C: the server hides a name with no tag of its own (vanished / hidden on purpose): Astra adds nothing
            context.runOnClient(client -> {
               for (var e : client.level.entitiesForRendering()) {
                  if (e instanceof net.minecraft.world.entity.Display.TextDisplay d) {
                     d.discard();
                  }
               }
            });
            context.waitTicks(10);
            context.takeScreenshot("servertag-hidden");
         }
         return;
      }

      // ASTRA_ONLY=addon (with -PwithAddon): the add-on's sidebar entry, its own menu and one of its pages.
      if ("addon".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.Ranks.ownerOrAdminForTest = true;
               client.setScreen(new AstraScreen(null));
            });
            context.waitTicks(20);
            context.takeScreenshot("astra-addon-sidebar");
            context.runOnClient(client -> {
               var e = com.astra.api.Addons.menuEntry();
               System.out.println("[astra-test] addon entry=" + (e == null ? "none" : e.label()) + " loaded=" + com.astra.api.Addons.loaded());
               if (e != null) {
                  e.open().run();
               }
            });
            context.waitTicks(40);
            context.takeScreenshot("astra-addon-menu");
            context.getInput().setCursorPos(context.getInput() == null ? 0 : 200, 150);
            context.waitTicks(10);
            context.takeScreenshot("astra-addon-menu-hover");
            context.runOnClient(client -> {
               try {
                  var f = client.screen.getClass().getDeclaredField("cards");
                  f.setAccessible(true);
                  var cards = (java.util.List<?>)f.get(client.screen);
                  var open = cards.get(0).getClass().getDeclaredMethod("open");
                  open.setAccessible(true);
                  ((Runnable)open.invoke(cards.get(0))).run();
               } catch (Exception ex) {
                  throw new RuntimeException(ex);
               }
            });
            context.waitTicks(30);
            context.takeScreenshot("astra-addon-ahsell");
            context.runOnClient(client -> System.out.println("[astra-test] addon page screen=" + client.screen.getClass().getSimpleName()));
            context.runOnClient(client -> client.setScreen(null));
            com.astra.Ranks.ownerOrAdminForTest = null;
         }
         return;
      }

      // ASTRA_ONLY=switchfx: account switch loads the new profile; the switch animation, the switcher list and the reload screen.
      if ("switchfx".equals(only())) {
         context.runOnClient(client -> {
            System.out.println("[astra-test] switchfx before=" + client.getGameProfile().name());
            try {
               var f = com.astra.gui.AccountSwitcher.class.getDeclaredField("open");
               f.setAccessible(true);
               f.set(null, true);
            } catch (Exception e) {
               throw new RuntimeException(e);
            }
         });
         context.waitTicks(20);
         context.takeScreenshot("astra-switcher-open");
         context.runOnClient(client -> {
            var other = new net.minecraft.client.User("Notch", java.util.UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5"), "0", java.util.Optional.empty(), java.util.Optional.empty());
            try {
               var m = com.astra.Accounts.class.getDeclaredMethod("apply", net.minecraft.client.User.class);
               m.setAccessible(true);
               m.invoke(null, other);
            } catch (Exception e) {
               throw new RuntimeException(e);
            }
            System.out.println("[astra-test] switchfx after=" + client.getGameProfile().name() + " user=" + client.getUser().getName());
            com.astra.AccountSwitchFx.play("Player", "Notch");
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-switchfx-1");
         context.waitTicks(10);
         context.takeScreenshot("astra-switchfx-2");
         context.waitTicks(14);
         context.takeScreenshot("astra-switchfx-3");
         context.waitTicks(60);
         context.runOnClient(client -> System.out.println("[astra-test] switchfx later=" + client.getGameProfile().name()));
         context.runOnClient(client -> client.reloadResourcePacks());
         context.waitTicks(3);
         context.takeScreenshot("astra-reload-1");
         context.waitTicks(6);
         context.takeScreenshot("astra-reload-2");
         context.waitTicks(200);
         return;
      }

      // ASTRA_ONLY=accountcos: studio cosmetics are saved per Minecraft account.
      if ("accountcos".equals(only())) {
         context.runOnClient(client -> {
            var cfg = com.astra.studio.config.ModConfig.get();
            var me = client.getUser();
            cfg.cosmeticAura = "gold";
            cfg.cosmeticBack = "angel_wings";
            cfg.save();
            var mine = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra/accounts/" + me.getProfileId() + "/studio_cosmetics.json");
            System.out.println("[astra-test] accountcos A file=" + java.nio.file.Files.exists(mine) + " aura=" + cfg.cosmeticAura + " back=" + cfg.cosmeticBack);
            var acc = (com.astra.mixin.MinecraftClientAccessor)client;
            var other = new net.minecraft.client.User("Other", java.util.UUID.fromString("11111111-2222-3333-4444-555555555555"), "0", java.util.Optional.empty(), java.util.Optional.empty());
            acc.astra$setUser(other);
            cfg = com.astra.studio.config.ModConfig.get();
            System.out.println("[astra-test] accountcos B aura=" + cfg.cosmeticAura + " back=" + cfg.cosmeticBack);
            cfg.cosmeticAura = "red";
            cfg.save();
            acc.astra$setUser(me);
            cfg = com.astra.studio.config.ModConfig.get();
            System.out.println("[astra-test] accountcos A2 aura=" + cfg.cosmeticAura + " back=" + cfg.cosmeticBack);
            acc.astra$setUser(other);
            cfg = com.astra.studio.config.ModConfig.get();
            System.out.println("[astra-test] accountcos B2 aura=" + cfg.cosmeticAura + " back=" + cfg.cosmeticBack);
            acc.astra$setUser(me);
            com.astra.studio.config.ModConfig.get();
         });
         return;
      }

      // ASTRA_ONLY=grounditems: dropped items lie still like in normal Minecraft (Fast Items switched off once).
      if ("grounditems".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         context.runOnClient(client -> {
            System.out.println("[astra-test] grounditems fastItems=" + com.astra.Effects.fastItems);
            var items = new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.TOTEM_OF_UNDYING, net.minecraft.world.item.Items.END_CRYSTAL, net.minecraft.world.item.Items.OBSIDIAN, net.minecraft.world.item.Items.GOLDEN_APPLE};
            for (int i = 0; i < items.length; i++) {
               var e = new net.minecraft.world.entity.item.ItemEntity(client.level, client.player.getX() - 1.5 + i, client.player.getY(), client.player.getZ() + 3, new net.minecraft.world.item.ItemStack(items[i]));
               e.setDeltaMovement(0, 0, 0);
               client.level.addEntity(e);
            }
            client.player.setYRot(0.0F);
            client.player.setXRot(35.0F);
         });
         context.waitTicks(20);
         context.takeScreenshot("grounditems-a");
         context.runOnClient(client -> client.player.setYRot(25.0F));
         context.waitTicks(5);
         context.takeScreenshot("grounditems-b");
         }
         return;
      }

      // ASTRA_ONLY=totemsize: Styles > Totem > "40% smaller" makes the held totem smaller.
      if ("totemsize".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         context.runOnClient(client -> {
            client.player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING, 1));
            client.player.getInventory().setSelectedSlot(0);
            client.player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING, 1));
         });
         for (String size : new String[]{"vanilla", "size:pct:40", "size:pct:80"}) {
            context.runOnClient(client -> {
               var vars = com.astra.VariantRegistry.get();
               var sel = new java.util.EnumMap<com.astra.Category, String>(com.astra.Category.class);
               sel.putAll(com.astra.AstraConfig.all());
               sel.put(com.astra.Category.TOTEM_SIZE, size);
               sel.put(com.astra.Category.TOTEM, "pack:Freddi Christmas-Purple.zip");
               String fid = vars.get(com.astra.Category.TOTEM).stream().filter(v -> (v.id + v.name).toLowerCase().contains("freddi")).map(v -> v.id).findFirst().orElse("none:" + vars.get(com.astra.Category.TOTEM).size());
               sel.put(com.astra.Category.TOTEM, fid);
               System.out.println("[astra-test] totemsize pack " + fid + " dir " + client.getResourcePackDirectory() + " vip " + com.astra.Vip.active());
               com.astra.PackBuilder.applyAsync(sel, vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(), com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
            });
            context.waitTicks(100);
            context.takeScreenshot("totemsize-" + size.replace(':', '_'));
            context.runOnClient(client -> client.gameRenderer.displayItemActivation(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)));
            context.waitTicks(12);
            context.takeScreenshot("totemsize-pop-" + size.replace(':', '_'));
            context.waitTicks(40);
            context.runOnClient(client -> System.out.println("[astra-test] totemsize " + size + " live " + com.astra.LiveStyles.liveCount + " parts " + com.astra.LiveStyles.partReloads + " (" + com.astra.LiveStyles.lastParts + ") full " + com.astra.LiveStyles.hiddenReloads));
         }
         }
         return;
      }

      // ASTRA_ONLY=studiosee: a second player in the world wears studio cosmetics sent through the Astra server.
      if ("studiosee".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         java.util.UUID other = java.util.UUID.fromString("2b636163-421b-45b5-ac70-8e0cbc1c8c71");
         context.runOnClient(client -> {
            var friend = new net.minecraft.client.player.RemotePlayer(client.level, new com.mojang.authlib.GameProfile(other, "Shocie"));
            friend.snapTo(client.player.getX() + 2.5, client.player.getY(), client.player.getZ() + 2.5, 135.0F, 0.0F);
            friend.setYHeadRot(135.0F);
            friend.yBodyRot = 135.0F;
            client.level.addEntity(friend);
            // The old cosmetics server knows nothing about this player (what it answers for most Astra players).
            com.astra.studio.online.OnlineCosmetics.injectForTest(other, "{}");
            com.astra.Extras.set(other, com.google.gson.JsonParser.parseString(
               "{\"studio\":{\"s\":{\"head\":\"chick_nest\",\"face\":\"\",\"back\":\"prem_wings_angel\",\"tail\":\"\",\"pet\":\"\",\"aura\":\"prem_aura_gold\",\"pet2\":\"\"},\"c\":{},\"h\":{},\"z\":{},\"wl\":{},\"wr\":{},\"b\":{\"c\":16777214,\"r\":0,\"z\":1,\"f\":0},\"e\":{\"o\":0}}}").getAsJsonObject());
            client.player.setYRot(-45.0F);
            client.player.setXRot(10.0F);
            var r = com.astra.studio.online.OnlineCosmetics.of(other);
            System.out.println("[astra-test] studiosee enabled=" + com.astra.studio.online.OnlineCosmetics.enabled() + " plus=" + com.astra.Plus.has()
               + " remote=" + (r == null ? "null" : r.slots()));
         });
         context.waitTicks(60);
         context.takeScreenshot("studiosee-friend");
         context.runOnClient(client -> {
            var r = com.astra.studio.online.OnlineCosmetics.of(other);
            System.out.println("[astra-test] studiosee after 3s remote=" + (r == null ? "null" : r.slots()));
         });
         context.runOnClient(client -> {
            var f = client.level.getPlayerByUUID(other);
            f.setYRot(-45.0F);
            f.setYHeadRot(-45.0F);
            f.yBodyRot = -45.0F;
            f.yBodyRotO = -45.0F;
            f.yHeadRotO = -45.0F;
         });
         context.waitTicks(20);
         context.takeScreenshot("studiosee-friend-back");
         for (String[] v : new String[][]{{"angel_wings", "aura_flame", "normal"}, {"prem_wings_angel", "prem_aura_gold", "lod0"}}) {
            context.runOnClient(client -> {
               if (v[2].equals("lod0")) {
                  com.astra.studio.cosmetic.SculptTest.maxLevel(0);
               }
               com.astra.Extras.set(other, com.google.gson.JsonParser.parseString(
                  "{\"studio\":{\"s\":{\"head\":\"\",\"back\":\"" + v[0] + "\",\"aura\":\"" + v[1] + "\"}}}").getAsJsonObject());
               var r = com.astra.studio.online.OnlineCosmetics.of(other);
               System.out.println("[astra-test] studiosee " + v[2] + " remote=" + (r == null ? "null" : r.slots()));
            });
            context.waitTicks(40);
            context.takeScreenshot("studiosee-friend-" + v[2]);
         }
         context.runOnClient(client -> {
            var c = com.astra.studio.config.ModConfig.get();
            c.cosmeticHead = "chick_nest";
            c.cosmeticBack = "prem_wings_angel";
            c.cosmeticAura = "prem_aura_gold";
            client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
            client.player.setYRot(180.0F);
         });
         context.waitTicks(30);
         context.takeScreenshot("studiosee-self-back");
         }
         return;
      }

      // ASTRA_ONLY=studiosync: another Astra player's newer cosmetics arrive through the Astra server feed.
      if ("studiosync".equals(only())) {
         context.waitTicks(20);
         context.runOnClient(client -> {
            java.util.UUID other = java.util.UUID.fromString("11111111-2222-4333-8444-555555555555");
            com.google.gson.JsonObject extra = com.google.gson.JsonParser.parseString(
               "{\"studio\":" + com.astra.studio.online.OnlineCosmetics.ownLook().toString().replace("\"head\":\"\"", "\"head\":\"chick_nest\"").replace("\"aura\":\"\"", "\"aura\":\"prem_aura_gold\"") + "}").getAsJsonObject();
            com.astra.Extras.set(other, extra);
            var r = com.astra.studio.online.OnlineCosmetics.of(other);
            System.out.println("[astra-test] studiosync own=" + com.astra.studio.online.OnlineCosmetics.ownLook()
               + " remote=" + (r == null ? "null" : r.slots()));
         });
         return;
      }

      // ASTRA_ONLY=capecheck: the Capes tab and a cape on you with other back things.
      if ("capecheck".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.runOnClient(client -> {
            com.astra.gui.WardrobePageTest.tab("Capes");
            ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
         });
         context.waitTicks(30);
         context.takeScreenshot("capecheck-tab");
         for (String t : new String[]{"Wings", "Head", "Face", "Back", "Tail", "Companion", "Pocket Player", "Aura", "Nametag"}) {
            context.runOnClient(client -> {
               com.astra.gui.WardrobePageTest.tab(t);
               ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
            });
            context.waitTicks(25);
            context.takeScreenshot("capecheck-" + t.toLowerCase());
         }
         context.setScreen(() -> null);
         context.runOnClient(client -> {
            com.astra.Cosmetics.pick("cape", 9018);
            client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(40);
         context.takeScreenshot("capecheck-back");
         context.runOnClient(client -> com.astra.Cosmetics.pick("back", 9603));
         context.waitTicks(30);
         context.takeScreenshot("capecheck-backpack");
         context.runOnClient(client -> {
            com.astra.Cosmetics.pick("back", 0);
            com.astra.Cosmetics.pick("wings", 9403);
         });
         context.waitTicks(30);
         context.takeScreenshot("capecheck-wings");
         context.runOnClient(client -> {
            com.astra.Cosmetics.pick("wings", 0);
            com.astra.studio.cosmetic.Cosmetics.toggle(com.astra.studio.cosmetic.Cosmetics.ALL.stream().filter(d -> d.id().contains("cape") && d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.BACK).findFirst().get());
         });
         context.waitTicks(30);
         context.takeScreenshot("capecheck-studio");
         context.runOnClient(client -> {
            com.astra.studio.cosmetic.Cosmetics.clearAll();
            com.astra.Cosmetics.pick("cape", 0);
            client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
         });
         }
         return;
      }

      // ASTRA_ONLY=wardrobeall: every Wardrobe tab scrolled to the end (every preview drawn), then every studio cosmetic worn.
      if ("wardrobeall".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         String[] tabs = {"Capes", "Wings", "Head", "Face", "Back", "Tail", "Waist", "Companion", "Pocket Player", "Aura", "Trail", "Costume", "Overlay", "Nametag"};
         for (String t : tabs) {
            context.runOnClient(client -> {
               com.astra.gui.WardrobePageTest.tab(t);
               ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
            });
            context.waitTicks(6);
            int last = -1;
            for (int step = 0; step < 200; step++) {
               int[] now = new int[1];
               context.runOnClient(client -> now[0] = com.astra.gui.WardrobePageTest.scrollNow());
               if (now[0] == last) {
                  break;
               }
               last = now[0];
               context.runOnClient(client -> com.astra.gui.WardrobePageTest.scroll(1));
               context.waitTicks(3);
            }
            System.out.println("[astra-test] wardrobe tab " + t + " rows " + last);
         }
         context.takeScreenshot("wardrobeall-last");
         context.setScreen(() -> null);
         context.runOnClient(client -> client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
         int worn = 0;
         for (com.astra.studio.cosmetic.Cosmetics.Def d : com.astra.studio.cosmetic.Cosmetics.ALL) {
            context.runOnClient(client -> {
               com.astra.studio.cosmetic.Cosmetics.clearAll();
               com.astra.studio.cosmetic.Cosmetics.toggle(d);
            });
            context.waitTicks(3);
            worn++;
         }
         context.takeScreenshot("wardrobeall-worn");
         context.runOnClient(client -> {
            client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            com.astra.studio.cosmetic.Cosmetics.clearAll();
         });
         System.out.println("[astra-test] wardrobeall worn " + worn + " done");
         }
         return;
      }

      // ASTRA_ONLY=wardrobe: the new Wardrobe page, studio cosmetics on you.
      if ("wardrobe".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         context.runOnClient(client -> {
            java.util.Map<String, Integer> n = new java.util.TreeMap<>();
            for (com.astra.studio.cosmetic.Cosmetics.Def d : com.astra.studio.cosmetic.Cosmetics.ALL) {
               n.merge(d.slot().name(), 1, Integer::sum);
            }
            System.out.println("[astra-test] studio cosmetics " + com.astra.studio.cosmetic.Cosmetics.ALL.size() + " " + n);
         });
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         for (String t : new String[]{"Capes", "Head", "Wings", "Companion", "Tail"}) {
            context.runOnClient(client -> {
               com.astra.gui.WardrobePageTest.tab(t);
               ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
            });
            context.waitTicks(25);
            context.takeScreenshot("wardrobe-" + t.toLowerCase());
            if (t.equals("Capes")) {
               context.runOnClient(client -> com.astra.gui.WardrobePageTest.scroll(2));
               context.waitTicks(15);
               context.takeScreenshot("wardrobe-capes2");
               context.runOnClient(client -> com.astra.gui.WardrobePageTest.scroll(-2));
            }
         }

         // Astra's own shop cosmetics (not owned here): only the cosmetic on each card, long names readable.
         // In armour (the cards used to put your armour on their stand-in, a body around the cosmetic).
         context.runOnClient(client -> {
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET));
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS));
            com.astra.gui.WardrobePageTest.filter(2);
         });
         for (String t : new String[]{"Capes", "Wings", "Head", "Face", "Back", "Companion", "Pocket Player", "Aura", "Nametag"}) {
            context.runOnClient(client -> {
               com.astra.gui.WardrobePageTest.tab(t);
               ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
               com.astra.gui.WardrobePageTest.filter(2);
               System.out.println("[astra-test] locked " + t + " " + com.astra.gui.WardrobePageTest.names());
            });
            context.waitTicks(25);
            context.takeScreenshot("wardrobe-locked-" + t.toLowerCase().replace(' ', '-'));
            if (t.equals("Capes")) {
               context.runOnClient(client -> com.astra.gui.WardrobePageTest.scroll(2));
               context.waitTicks(15);
               context.takeScreenshot("wardrobe-locked-capes2");
            }
         }
         context.runOnClient(client -> com.astra.gui.WardrobePageTest.filter(0));

         // Emotes: a click keeps the page (frame, tabs, you on the left), you do the emote.
         context.runOnClient(client -> {
            com.astra.gui.WardrobePageTest.tab("Emotes");
            ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
         });
         context.waitTicks(20);
         context.takeScreenshot("wardrobe-emotes");
         for (int n = 0; n < 2; n++) {
            int nn = n;
            context.runOnClient(client -> {
               String name = com.astra.gui.WardrobePageTest.click(nn);
               System.out.println("[astra-test] emote click " + name + " -> " + com.astra.gui.WardrobePageTest.navState() + " screen=" + client.screen.getClass().getSimpleName());
            });
            context.waitTicks(30);
            context.takeScreenshot("wardrobe-emote-click-" + n);
            context.runOnClient(client -> System.out.println("[astra-test] emote after " + com.astra.gui.WardrobePageTest.navState()));
         }

         context.runOnClient(client -> {
            com.astra.studio.cosmetic.Cosmetics.toggle(com.astra.studio.cosmetic.Cosmetics.byId("straw_hat"));
            com.astra.studio.cosmetic.Cosmetics.Def wing = com.astra.studio.cosmetic.Cosmetics.ALL.stream().filter(d -> d.wings()).findFirst().orElse(null);
            if (wing != null) com.astra.studio.cosmetic.Cosmetics.toggle(wing);
            com.astra.studio.cosmetic.Cosmetics.Def pet = com.astra.studio.cosmetic.Cosmetics.ALL.stream().filter(d -> d.slot() == com.astra.studio.cosmetic.Cosmetics.Slot.PET).findFirst().orElse(null);
            if (pet != null) com.astra.studio.cosmetic.Cosmetics.toggle(pet);
            System.out.println("[astra-test] wearing " + com.astra.studio.cosmetic.Cosmetics.selectedId(com.astra.studio.cosmetic.Cosmetics.Slot.HEAD) + " / " + com.astra.studio.cosmetic.Cosmetics.selectedId(com.astra.studio.cosmetic.Cosmetics.Slot.BACK) + " / " + com.astra.studio.cosmetic.Cosmetics.selectedId(com.astra.studio.cosmetic.Cosmetics.Slot.PET));
            com.astra.gui.WardrobePageTest.tab("Head");
            ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
         });
         context.waitTicks(25);
         context.takeScreenshot("wardrobe-wearing");
         context.setScreen(() -> null);
         context.runOnClient(client -> {
            client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(40);
         context.takeScreenshot("wardrobe-on-player");
         context.runOnClient(client -> {
            client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            com.astra.studio.cosmetic.Cosmetics.clearAll();
         });
         }
         return;
      }

      // ASTRA_ONLY=ring: the emote ring with cards, and page 2.
      if ("ring".equals(only())) {
         context.setScreen(() -> new com.astra.gui.EmoteScreen(0));
         context.waitTicks(30);
         context.takeScreenshot("emote-ring");
         context.runOnClient(client -> client.screen.mouseMoved(client.screen.width / 2.0 + 140, client.screen.height / 2.0));
         context.runOnClient(client -> client.screen.mouseMoved(client.screen.width / 2.0 + 150, client.screen.height / 2.0));
         context.waitTicks(20);
         context.takeScreenshot("emote-ring-hover");
         context.runOnClient(client -> {
            System.out.println("[astra-test] emote pages: " + com.astra.Emotes.usedPages() + " of " + com.astra.Emotes.pages());
            client.screen.mouseScrolled(client.screen.width / 2.0, client.screen.height / 2.0, 0.0, -1.0);
         });
         context.waitTicks(10);
         context.takeScreenshot("emote-ring-page2");
         context.setScreen(() -> null);
         // F3+T / pack reload: the Astra loading screen instead of the red Mojang one.
         context.runOnClient(client -> client.reloadResourcePacks());
         context.waitTicks(4);
         context.takeScreenshot("reload-astra-screen");
         context.waitTicks(200);
         return;
      }

      // ASTRA_ONLY=combos: Looks starts with Style Combos.
      if ("combos".equals(only())) {
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("LOOKS", null));
         context.waitTicks(10);
         context.takeScreenshot("looks-combos-top");
         context.runOnClient(client -> {
            com.astra.MenuTheme.apply(com.astra.MenuTheme.STYLES.get(4));
            com.astra.MenuTheme.apply(com.astra.MenuTheme.STYLES.get(0));
            System.out.println("[astra-test] clean style " + com.astra.MenuTheme.STYLES.get(0).name() + " active=" + com.astra.MenuTheme.STYLES.get(0).active() + " clean=" + com.astra.MenuTheme.clean());
            ((AstraScreen)client.screen).showNavForTest("DESIGN", null);
         });
         context.waitTicks(10);
         context.takeScreenshot("design-clean-style");
         context.runOnClient(client -> client.setScreen(null));
         return;
      }

      // ASTRA_ONLY=studio: the Studio screens (styles, settings, cosmetics, emotes) open and draw.
      if ("studio".equals(only())) {
         context.runOnClient(client -> client.setScreen(new AstraScreen(null)));
         context.waitTicks(40);
         context.takeScreenshot("clean-astra-menu");
         context.runOnClient(client -> {
            com.astra.studio.config.ModConfig.get().tourDone = true;
            client.setScreen(new com.astra.studio.StylesScreen(null));
         });
         context.waitTicks(40);
         context.takeScreenshot("studio-styles");
         String bridge = context.computeOnClient(c -> {
            var list = com.astra.studio.AstraBridge.styles(com.astra.studio.StyleCatalog.Category.CRYSTAL);
            if (list.size() < 2) {
               var vs = com.astra.VariantRegistry.get().get(com.astra.Category.END_CRYSTAL);
               StringBuilder sb = new StringBuilder("crystals " + list.size() + " gen " + com.astra.VariantRegistry.generation() + " variants " + vs.size());
               for (int i = 0; i < Math.min(6, vs.size()); i++) {
                  var v = vs.get(i);
                  sb.append(" | ").append(v.getClass().getSimpleName()).append(' ').append(v.id);
                  if (v instanceof com.astra.Variant.PackVariant pv) sb.append(" root=").append(pv.pack.root());
               }
               return sb.toString();
            }
            var pick = list.get(1);
            com.astra.studio.StyleSwitcher.select(c, com.astra.studio.StyleCatalog.Category.CRYSTAL, pick);
            return "crystals " + list.size() + " picked " + pick.label() + " -> " + com.astra.AstraConfig.get(com.astra.Category.END_CRYSTAL)
               + " active=" + com.astra.studio.StyleSwitcher.activeIn(c, com.astra.studio.StyleCatalog.Category.CRYSTAL);
         });
         System.out.println("[astra-studio] " + bridge);
         context.waitTicks(100);
         context.runOnClient(client -> client.setScreen(new com.astra.studio.StylesScreen(null)));
         context.waitTicks(60);
         context.takeScreenshot("studio-styles-picked");
         context.runOnClient(client -> client.setScreen(new com.astra.studio.SettingsScreen(null)));
         context.waitTicks(40);
         context.takeScreenshot("studio-settings");
         context.runOnClient(client -> client.setScreen(new com.astra.studio.CosmeticsScreen(null)));
         context.waitTicks(40);
         context.takeScreenshot("studio-cosmetics");
         context.runOnClient(client -> client.setScreen(new com.astra.studio.emote.EmoteScreen()));
         context.waitTicks(30);
         context.takeScreenshot("studio-emotes");
         context.runOnClient(client -> client.setScreen(null));
         return;
      }

      // ASTRA_ONLY=setups: the creator setups screen (with sample entries) and a Load of a share code.
      if ("setups".equals(only())) {
         context.runOnClient(client -> {
            AstraScreen menu = new AstraScreen(null);
            client.setScreen(menu);
            var scr = new com.astra.gui.CreatorSetupsScreen(menu);
            client.setScreen(scr);
            scr.showForTest(java.util.List.of(
               new com.astra.CreatorSetups.Setup("a", "y3vg", "", "x", "Crimson PvP"),
               new com.astra.CreatorSetups.Setup("b", "Thenry0811", "media", "x", ""),
               new com.astra.CreatorSetups.Setup("c", "Someone", "vip", "x", "Sakura set")), true);
         });
         context.waitTicks(10);
         context.takeScreenshot("setups-list");
         context.runOnClient(client -> client.setScreen(null));
         return;
      }

      // ASTRA_ONLY=automatch: pick each crystal style, see which anchor and fire get picked with it.
      if ("automatch".equals(only())) {
         var reg = context.computeOnClient(c -> com.astra.VariantRegistry.get());
         System.out.println("[astra-match] anchors " + reg.get(com.astra.Category.RESPAWN_ANCHOR).size() + ", fires " + reg.get(com.astra.Category.FIRE).size());
         for (var v : reg.get(com.astra.Category.END_CRYSTAL)) {
            if (!com.astra.StyleArchive.canArchive(v)) continue;
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).autoMatchForTest(v);
            });
            context.waitTicks(20);
            String line = context.computeOnClient(c -> {
               AstraScreen m = (AstraScreen)c.screen;
               return String.format("#%06X anchor=%s fire=%s", com.astra.AutoMatch.colour(com.astra.Category.END_CRYSTAL, v) & 0xFFFFFF,
                  m.pendingForTest(com.astra.Category.RESPAWN_ANCHOR), m.pendingForTest(com.astra.Category.FIRE));
            });
            System.out.println("[astra-match] " + v.name + " " + line);
         }
         context.runOnClient(client -> client.setScreen(null));
         return;
      }

      // ASTRA_ONLY=archive: hide a style, it leaves the list; "hidden" in the search shows it; show it again.
      if ("archive".equals(only())) {
         context.runOnClient(client -> {
            AstraScreen menu = new AstraScreen(null);
            client.setScreen(menu);
            for (com.astra.Category c : com.astra.Category.values()) {
               var all = com.astra.VariantRegistry.get().get(c);
               if (all == null) continue;
               var v = all.stream().filter(com.astra.StyleArchive::canArchive).findFirst().orElse(null);
               if (v == null) continue;
               int before = menu.listForTest(c, "").size();
               com.astra.StyleArchive.toggle(c, v);
               int after = menu.listForTest(c, "").size();
               boolean inHidden = menu.listForTest(c, "hidden").stream().anyMatch(x -> x.id.equals(v.id));
               com.astra.StyleArchive.toggle(c, v);
               int back = menu.listForTest(c, "").size();
               System.out.println("[astra-archive] " + c + " " + v.name + ": " + before + " -> " + after + " -> " + back + ", in hidden list " + inHidden);
               if (after != before - 1 || back != before || !inHidden) throw new AssertionError("archive broken");
               break;
            }
            client.setScreen(null);
         });
         return;
      }

      // ASTRA_ONLY=spread: 10 different items dropped on one spot, drawn on top of each other vs spread out.
      if ("spread".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(40);
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("gamerule doMobSpawning false");
            sp.getServer().runCommand("tp @a 0 -60 0 0 35");
            String[] items = {"diamond_sword", "golden_apple", "ender_pearl", "totem_of_undying", "diamond", "emerald", "netherite_ingot", "cooked_beef", "arrow", "end_crystal"};
            for (int i = 0; i < items.length; i++) {
               sp.getServer().runCommand("summon item " + (i < 6 ? "0.5" : "1.4") + " -60 " + (i < 6 ? "3.5" : "3.6") + " {Item:{id:\"minecraft:" + items[i] + "\",count:1},PickupDelay:32767,Motion:[0.0,0.0,0.0]}");
            }
            context.waitTicks(40);
            sp.getServer().runCommand("tick freeze");
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> { com.astra.Effects.itemSpread = false; com.astra.Effects.perfItemPiles = false; });
            context.waitTicks(3);
            context.takeScreenshot("spread-off");
            context.runOnClient(client -> com.astra.Effects.itemSpread = true);
            context.waitTicks(3);
            context.takeScreenshot("spread-on");
            sp.getServer().runCommand("tick unfreeze");
         }
         return;
      }

      // ASTRA_ONLY=bass: bass boost on an explosion sound (works if the audio driver has effects).
      if ("bass".equals(only())) {
         context.runOnClient(client -> {
            com.astra.Effects.bassBoost = 3;
            client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.02); // the test copy is muted: barely audible
            client.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, 1.0F));
         });
         context.waitTicks(20);
         System.out.println("[astra-bass] wanted explode: " + com.astra.BassBoost.wanted(net.minecraft.resources.Identifier.withDefaultNamespace("random/explode1"), net.minecraft.sounds.SoundSource.BLOCKS)
            + ", wanted step (hits only): " + context.computeOnClient(c -> { com.astra.Effects.bassBoost = 1; return com.astra.BassBoost.wanted(net.minecraft.resources.Identifier.withDefaultNamespace("step/stone1"), net.minecraft.sounds.SoundSource.PLAYERS); })
            + ", efx usable: " + com.astra.BassBoost.usableForTest() + ", slot made: " + !com.astra.BassBoost.unused());
         context.runOnClient(client -> {
            com.astra.Effects.bassBoost = 0;
            client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
         });
         return;
      }

      // ASTRA_ONLY=deco: every menu decoration on the title screen.
      if ("deco".equals(only())) {
         for (int k = 0; k < com.astra.MenuDeco.NAMES.length; k++) {
            int kk = k;
            context.runOnClient(client -> {
               com.astra.Effects.winterSnow = true;
               com.astra.Effects.menuDeco = kk;
               client.getFramerateLimitTracker().onInputReceived();
            });
            context.waitTicks(30);
            context.takeScreenshot("deco-" + com.astra.MenuDeco.NAMES[k].toLowerCase());
         }
         context.runOnClient(client -> com.astra.Effects.menuDeco = 0);
         return;
      }

      // ASTRA_ONLY=v83: Cobweb frame in the world, FPS check dots on the crystal style cards.
      if ("v83".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(40);
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("tp @a 0 -60 0 0 20");
            for (int i = -2; i <= 2; i++) {
               sp.getServer().runCommand("setblock " + i + " -60 4 minecraft:cobweb");
            }
            sp.getServer().runCommand("setblock 0 -59 4 minecraft:cobweb");
            context.runOnClient(client -> com.astra.AstraConfig.setToggle(com.astra.Toggle.COBWEB_FRAME, true));
            context.waitTicks(30);
            sp.getClientWorld().waitForChunksRender();
            System.out.println("[astra-v83] cobwebs framed: " + context.computeOnClient(c -> com.astra.CobwebFrame.countForTest()));
            context.takeScreenshot("v83-cobweb-frame");
            context.runOnClient(client -> com.astra.AstraConfig.setToggle(com.astra.Toggle.COBWEB_FRAME, false));
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.END_CRYSTALS);
            });
            context.getInput().setCursorPos(5, 5);
            context.waitTicks(80);
            context.takeScreenshot("v83-fps-check");
            context.runOnClient(client -> client.setScreen(null));
         }

         return;
      }

      // ASTRA_ONLY=glowores: ores in a dark cave, Glowing ores off and on.
      if ("glowores".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(40);
            sp.getServer().runCommand("time set midnight");
            sp.getServer().runCommand("fill -6 -64 2 6 -56 12 minecraft:stone");
            sp.getServer().runCommand("fill -5 -62 3 5 -58 11 minecraft:air");
            String[] ores = {"diamond_ore", "deepslate_diamond_ore", "gold_ore", "iron_ore", "redstone_ore", "emerald_ore", "lapis_ore", "coal_ore", "copper_ore"};
            for (int i = 0; i < ores.length; i++) {
               sp.getServer().runCommand("setblock " + (i - 4) + " -61 11 minecraft:" + ores[i]);
               sp.getServer().runCommand("setblock " + (i - 4) + " -60 11 minecraft:" + ores[(i + 3) % ores.length]);
            }
            sp.getServer().runCommand("tp @a 0 -62 4 0 10");
            sp.getServer().runCommand("effect clear @a");
            context.runOnClient(c -> { c.options.gamma().set(0.0); com.astra.Effects.fullbright = false; });
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               AstraScreen m = new AstraScreen(null);
               client.setScreen(m);
               System.out.println("[astra-test] ore bar: " + m.oreBarForTest(null) + " | after Max: " + m.oreBarForTest("Max"));
            });
            context.waitTicks(5);
            context.takeScreenshot("glowores-menu");
            context.runOnClient(client -> client.setScreen(null));
            for (int lv = 0; lv <= 4; lv++) {
               int level = lv;
               boolean on = lv > 0;
               context.runOnClient(client -> {
                  if (level > 0) {
                     com.astra.Effects.glowOreLevel = level;
                  }
                  com.astra.AstraConfig.setToggle(com.astra.Toggle.GLOW_ORES, on);
                  com.astra.PackBuilder.applyAsync(com.astra.AstraConfig.all(), com.astra.VariantRegistry.get(), com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(), com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
               });
               context.waitTicks(200);
               sp.getClientWorld().waitForChunksRender();
               context.takeScreenshot("glowores-" + level);
            }
            context.runOnClient(client -> { com.astra.AstraConfig.setToggle(com.astra.Toggle.GLOW_ORES, false); com.astra.Effects.glowOreLevel = 3; });
         }

         return;
      }

      // ASTRA_ONLY=glass: the Glass design setting (sheen on cards, shine on the hovered card), off vs strong.
      if ("glass".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(40);
            for (int g : new int[]{0, 3}) {
               context.runOnClient(client -> {
                  com.astra.MenuTheme.glass = g;
                  client.setScreen(new AstraScreen(null));
               });
               context.waitTicks(30);
               context.getInput().setCursorPos(context.computeOnClient(c -> c.getWindow().getScreenWidth() / 2), context.computeOnClient(c -> c.getWindow().getScreenHeight() * 2 / 5));
               context.waitTicks(12);
               context.takeScreenshot("glass-" + g);
            }
            context.runOnClient(client -> { com.astra.MenuTheme.glass = 0; client.setScreen(null); });
         }

         return;
      }

      // ASTRA_ONLY=lag: frame times, stutters, garbage and where Astra spends render-thread time, in several situations.
      if ("lag".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.runOnClient(client -> {
               client.options.framerateLimit().set(260);
               client.options.enableVsync().set(false);
               client.getWindow().updateVsync(false);
            });
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(100);
            Thread render = context.computeOnClient(c -> Thread.currentThread());
            var threads = (com.sun.management.ThreadMXBean) java.lang.management.ManagementFactory.getThreadMXBean();
            String[] phases = System.getenv("ASTRA_LAG") != null ? System.getenv("ASTRA_LAG").split(",") : new String[]{"walk", "mobs", "items", "pause", "inventory", "chat", "astra"};
            for (String ph : phases) {
               if (ph.equals("mobs")) {
                  for (int i = 0; i < 40; i++) {
                     sp.getServer().runCommand("summon minecraft:zombie " + (i % 8 * 2 - 8) + " -60 " + (6 + i / 8 * 2) + " {NoAI:1b}");
                  }
                  sp.getServer().runCommand("particle minecraft:flame 0 -58 8 3 1 3 0.01 400 force");
               }

               if (ph.equals("items") || ph.equals("itemsoff")) {
                  com.astra.Effects.perfItemPiles = ph.equals("items");
               }

               if (ph.equals("items")) {
                  sp.getServer().runCommand("kill @e[type=zombie]");
                  for (int i = 0; i < 60; i++) {
                     sp.getServer().runCommand("summon minecraft:item " + (i % 10 - 5) + " -59 " + (5 + i / 10) + " {Item:{id:\"minecraft:" + (i % 3 == 0 ? "cobblestone" : i % 3 == 1 ? "diamond_sword" : "golden_apple") + "\",count:1},PickupDelay:32767,Age:-32768}");
                  }
                  for (int i = 0; i < 25; i++) {
                     sp.getServer().runCommand("execute as @e[type=item] at @s run summon minecraft:item ~0.3 ~ ~0.2 {Item:{id:\"minecraft:dirt\",count:1},PickupDelay:32767,Age:-32768}");
                     if (sp.getServer().computeOnServer(srv -> srv.overworld().getEntities(net.minecraft.world.entity.EntityType.ITEM, e -> true).size()) > 3000) {
                        break;
                     }
                  }
                  sp.getServer().runCommand("tick freeze");
                  System.out.println("[astra-lag] items: " + sp.getServer().computeOnServer(srv -> srv.overworld().getEntities(net.minecraft.world.entity.EntityType.ITEM, e -> true).size()));
               }

               context.runOnClient(client -> client.setScreen(switch (ph) {
                  case "inventory" -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player);
                  case "pause" -> new net.minecraft.client.gui.screens.PauseScreen(true);
                  case "chat" -> new net.minecraft.client.gui.screens.ChatScreen("", false);
                  case "astra" -> new AstraScreen(null);
                  default -> null;
               }));
               for (int t = 0; t < 40; t++) {
                  context.runOnClient(client -> client.getFramerateLimitTracker().onInputReceived());
                  context.waitTick();
               }
               long gcN0 = 0, gcT0 = 0;
               for (var gc : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) { gcN0 += gc.getCollectionCount(); gcT0 += gc.getCollectionTime(); }
               long alloc0 = threads.getThreadAllocatedBytes(render.threadId());
               long cpu0 = threads.getThreadCpuTime(render.threadId());
               java.util.Map<String, Integer> hits = new java.util.HashMap<>();
               int[] count = {0};
               long until = System.currentTimeMillis() + 8000;
               Thread sampler = new Thread(() -> {
                  while (System.currentTimeMillis() < until) {
                     StackTraceElement[] st = render.getStackTrace();
                     count[0]++;
                     java.util.Set<String> seen = new java.util.HashSet<>();
                     for (StackTraceElement e : st) {
                        String k = e.getClassName() + "." + e.getMethodName();
                        if (e.getClassName().startsWith("com.astra") && seen.add(k)) {
                           hits.merge(k, 1, Integer::sum);
                        }
                     }
                     if (System.getenv("ASTRA_LAG_ALL") != null) {
                        for (int d = 0; d < Math.min(st.length, 14); d++) {
                           String k = "  d" + d + " " + st[d].getClassName().replaceAll(".*\\.", "") + "." + st[d].getMethodName();
                           hits.merge(k, 1, Integer::sum);
                        }
                     }
                     try { Thread.sleep(3); } catch (InterruptedException ie) { }
                  }
               });
               context.runOnClient(c -> com.astra.FrameProbe.mark());
               sampler.start();
               long t0 = System.nanoTime();
               for (int t = 0; t < 160; t++) {
                  final int tt = t;
                  context.runOnClient(client -> client.getFramerateLimitTracker().onInputReceived());
                  if (ph.equals("walk") || ph.equals("mobs") || ph.startsWith("items")) {
                     context.runOnClient(client -> {
                        client.player.setYRot(tt * 2.5F);
                        client.player.setXRot((float)Math.sin(tt * 0.05) * 25.0F);
                     });
                  }
                  context.waitTick();
               }
               try { sampler.join(); } catch (InterruptedException ie) { }
               double secs = (System.nanoTime() - t0) / 1e9;
               long gcN = -gcN0, gcT = -gcT0;
               for (var gc : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) { gcN += gc.getCollectionCount(); gcT += gc.getCollectionTime(); }
               double mbs = (threads.getThreadAllocatedBytes(render.threadId()) - alloc0) / 1048576.0 / secs;
               double cpu = (threads.getThreadCpuTime(render.threadId()) - cpu0) / 1e9 / secs * 100;
               String probe = context.computeOnClient(c -> com.astra.FrameProbe.summary());
               int fps = context.computeOnClient(c -> c.getFps());
               context.takeScreenshot("lag-" + ph);
               System.out.println(String.format(java.util.Locale.ROOT, "[astra-lag] %-9s fps %d, %s, render garbage %.0f MB/s, render cpu %.0f%%, GC %d x / %d ms", ph, fps, probe, mbs, cpu, gcN, gcT));
               final int total = Math.max(1, count[0]);
               hits.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(System.getenv("ASTRA_LAG_ALL") != null ? 60 : 12)
                  .forEach(e -> System.out.println("[astra-lag]     " + (100 * e.getValue() / total) + "% " + e.getKey()));
            }
            context.runOnClient(client -> client.setScreen(null));
         }

         return;
      }

      // ASTRA_ONLY=anim: animated style previews (float, turn, light band).
      // ASTRA_ONLY=swap: every style category once, how it goes on (live / part reload / full reload) and the worst frame.
      if ("swap".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(60);
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("tp @a 0 -60 0 0 30");
            sp.getServer().runCommand("setblock 0 -60 3 minecraft:netherrack");
            sp.getServer().runCommand("setblock 0 -59 3 minecraft:fire");
            sp.getServer().runCommand("setblock 1 -60 3 minecraft:lava");
            sp.getServer().runCommand("setblock -1 -60 3 minecraft:respawn_anchor[charges=4]");
            context.waitTicks(20);
            context.takeScreenshot("swap-before");
            for (com.astra.Category cat : com.astra.Category.values()) {
               String[] picked = new String[1];
               int[] before = new int[3];
               if (System.getenv("ASTRA_SWAP") != null && !(","+System.getenv("ASTRA_SWAP")+",").contains(","+cat.name()+",")) {
                  continue;
               }

               context.runOnClient(client -> {
                  var vars = com.astra.VariantRegistry.get();
                  var list = vars.get(cat);
                  if (list == null) {
                     return;
                  }

                  String cur = com.astra.AstraConfig.all().getOrDefault(cat, "vanilla");
                  picked[0] = list.stream().filter(v -> !v.isVanilla() && !v.id.equals(cur) && v instanceof com.astra.Variant.PackVariant).findFirst()
                     .or(() -> list.stream().filter(v -> !v.isVanilla() && !v.id.equals(cur)).findFirst()).map(v -> v.id).orElse(null);
                  if (picked[0] == null) {
                     return;
                  }

                  var sel = new java.util.EnumMap<com.astra.Category, String>(com.astra.Category.class);
                  sel.putAll(com.astra.AstraConfig.all());
                  sel.put(cat, picked[0]);
                  before[0] = com.astra.LiveStyles.liveCount;
                  before[1] = com.astra.LiveStyles.partReloads;
                  before[2] = com.astra.LiveStyles.hiddenReloads;
                  com.astra.FrameProbe.mark();
                  com.astra.PackBuilder.applyAsync(sel, vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(), com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
               });
               if (picked[0] == null) {
                  continue;
               }

               context.waitTicks(60);
               if (System.getenv("ASTRA_SWAP") != null) {
                  context.takeScreenshot("swap-" + cat.name().toLowerCase());
               }
               context.runOnClient(client -> System.out.println("[astra-swap] " + cat + " -> " + picked[0] + ": live " + (com.astra.LiveStyles.liveCount - before[0])
                  + ", part " + (com.astra.LiveStyles.partReloads - before[1]) + " " + com.astra.LiveStyles.lastParts
                  + ", full " + (com.astra.LiveStyles.hiddenReloads - before[2]) + " (" + com.astra.LiveStyles.lastRefusal + "), " + com.astra.FrameProbe.summary()));
            }
         }

         return;
      }

      if ("plus".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               com.astra.Plus.lockedForTest = true;
               client.setScreen(new AstraScreen(null));
            });
            context.getInput().setCursorPos(5, 5);
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_ZOOM));
            context.waitTicks(30);
            context.takeScreenshot("plus-0-free");
            context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.OBSIDIAN));
            context.waitTicks(30);
            context.takeScreenshot("plus-1-locked");
            context.runOnClient(client -> {
               StringBuilder open = new StringBuilder(), shut = new StringBuilder();
               for (com.astra.Group g : com.astra.Group.values()) {
                  (com.astra.Plus.allowed(g, null) ? open : shut).append(g.name()).append(' ');
               }
               System.out.println("[astra-plus] open: " + open);
               System.out.println("[astra-plus] astra+: " + shut);
               ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_COMBO);
            });
            context.waitTicks(30);
            context.takeScreenshot("plus-2-normal-module");
            for (String n : new String[]{"LOOKS", "EFFECTS"}) {
               context.runOnClient(client -> ((AstraScreen)client.screen).goNavForTest(n));
               context.waitTicks(30);
               context.runOnClient(client -> System.out.println("[astra-plus] clicked " + n + " -> nav " + com.astra.gui.MenuShell.navName() + ", page " + ((AstraScreen)client.screen).currentGroup()));
               context.takeScreenshot("plus-3-" + n.toLowerCase());
            }
            context.runOnClient(client -> com.astra.Plus.lockedForTest = false);
         }

         return;
      }

      if ("anim".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
            });
            context.getInput().setCursorPos(5, 5);
            int k = 0;
            for (com.astra.Group g : new com.astra.Group[]{com.astra.Group.END_CRYSTALS, com.astra.Group.OBSIDIAN, com.astra.Group.TOTEMS, com.astra.Group.CROSSHAIR, com.astra.Group.GUI_BUTTONS, com.astra.Group.HOTBARS, com.astra.Group.HEARTS, com.astra.Group.BLOCK_BREAKING, com.astra.Group.NETHERITE_ARMOUR, com.astra.Group.NETHERITE_TOOLS, com.astra.Group.ELYTRAS, com.astra.Group.FIRE, com.astra.Group.FONTS, com.astra.Group.SKY, com.astra.Group.GLINT, com.astra.Group.SHIELDS, com.astra.Group.INVENTORY}) {
               context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(g));
               context.waitTicks(80);
               context.takeScreenshot("anim-" + (k++) + "-" + g.name().toLowerCase());
            }
         }

         return;
      }

      // ASTRA_ONLY=v74: the new Styles list and pages, crystal glow in the world, Clean Glass, killstreak + crits.
      if ("v74".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(20);
            sp.getServer().runCommand("time set midnight");
            sp.getServer().runCommand("gamerule doDaylightCycle false");
            sp.getServer().runCommand("tp @a 0 -60 0 0 0");
            sp.getServer().runCommand("summon minecraft:end_crystal 0 -60 4 {ShowBottom:1b}");
            sp.getServer().runCommand("summon minecraft:end_crystal 2.5 -60 5 {ShowBottom:0b}");
            context.runOnClient(client -> {
               com.astra.Effects.crystalCoreGlow = false;
            });
            context.waitTicks(40);
            context.takeScreenshot("v74-crystal-plain");
            context.runOnClient(client -> {
               com.astra.Effects.crystalCoreGlow = true;
               com.astra.Effects.crystalCoreColor = 0xFF4FD8;
               com.astra.Effects.crystalCoreStrength = 100;
            });
            context.waitTicks(10);
            context.takeScreenshot("v74-crystal-glow");
            context.runOnClient(client -> com.astra.Effects.crystalCoreStrength = 35);
            context.waitTicks(5);
            context.takeScreenshot("v74-crystal-glow-weak");
            context.runOnClient(client -> { com.astra.Effects.crystalCoreColor = 0; com.astra.Effects.crystalCoreStrength = 50; });
            context.waitTicks(45);
            context.takeScreenshot("v74-crystal-glow-auto");
            context.runOnClient(client -> System.out.println("[astra-test] crystal auto colour " + Integer.toHexString(com.astra.CrystalGlow.coreColor())));
            context.runOnClient(client -> {
               com.astra.PvpFx.load();
               com.astra.PvpFx.streakStyle = 3;
               com.astra.PvpFx.preview(3);
            });
            context.waitTicks(10);
            context.takeScreenshot("v74-killstreak-fire");
            context.runOnClient(client -> {
               com.astra.PvpFx.streakStyle = 2;
               com.astra.PvpFx.preview(5);
               com.astra.PvpFx.critStyle = 1;
               com.astra.PvpFx.spawnCrit(client.player.getEyePosition().add(client.player.getViewVector(1.0F).scale(2.0)), 0.6F);
            });
            context.waitTicks(4);
            context.takeScreenshot("v74-killstreak-neon-crit");
            context.runOnClient(client -> {
               com.astra.PvpFx.streakStyle = 0;
               com.astra.PvpFx.critStyle = 0;
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).showNavForTest("LOOKS", "All");
            });
            context.waitTicks(30);
            context.takeScreenshot("v74-looks");
            context.runOnClient(client -> System.out.println("[astra-test] looks order " + AstraScreen.moduleNamesForTest().stream().filter(n -> java.util.List.of("Obsidian", "Crystal", "Anchor", "Blocks", "Mace", "Bow", "Block Breaking", "GUI & Buttons", "Hotbar", "Hearts", "Hunger", "Textures", "Lever").contains(n)).toList()));
            for (com.astra.Group g : new com.astra.Group[]{com.astra.Group.END_CRYSTALS, com.astra.Group.BLOCK_BREAKING, com.astra.Group.GUI_BUTTONS, com.astra.Group.TEXTURES, com.astra.Group.BOWS, com.astra.Group.LEVERS, com.astra.Group.BLOCK_LOOKS, com.astra.Group.MOD_CLEAN_PVP, com.astra.Group.MOD_KILLSTREAK, com.astra.Group.MOD_CRIT_FX, com.astra.Group.MOD_DEATH_FX, com.astra.Group.MOD_SMOOTH_HOTBAR, com.astra.Group.MOD_TRIM_GLOW, com.astra.Group.COSMETIC_PETS}) {
               context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(g));
               context.waitTicks(80);
               context.takeScreenshot("v74-page-" + g.name().toLowerCase());
            }
            context.runOnClient(client -> {
               com.astra.MenuTheme.apply(com.astra.MenuTheme.STYLES.stream().filter(st -> st.name().equals("Clean Glass")).findFirst().orElseThrow());
               ((AstraScreen)client.screen).showNavForTest("MODULES", "All");
            });
            context.waitTicks(30);
            context.takeScreenshot("v74-clean-glass");
            context.runOnClient(client -> com.astra.MenuTheme.apply(com.astra.MenuTheme.STYLES.get(3)));
            context.runOnClient(client -> com.astra.MenuTheme.set(com.astra.MenuTheme.THEMES.get(0)));
            context.runOnClient(client -> {
               client.setScreen(null);
               client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
               client.player.setXRot(10.0F);
            });
            sp.getServer().runCommand("kill @e[type=minecraft:end_crystal]");
            sp.getServer().runCommand("time set noon");
            for (int id : new int[]{9670, 9671, 9672, 9673, 9674, 9675}) {
               context.runOnClient(client -> com.astra.Cosmetics.preview = com.astra.Cosmetics.byId(id));
               context.waitTicks(25);
               context.takeScreenshot("v74-worn-" + id);
            }

            context.runOnClient(client -> com.astra.Cosmetics.preview = null);
         }

         return;
      }

      // ASTRA_ONLY=modset: only the modules with index lo..hi-1 (astra_range.txt "lo hi") on, then the later tests run.
      if ("modset".equals(only())) {
         context.runOnClient(client -> {
            try {
               String[] r = java.nio.file.Files.readString(java.nio.file.Path.of("C:/Users/ht3ontop/Claude/medc/astra_range.txt")).trim().split(" ");
               int lo = Integer.parseInt(r[0]);
               int hi = Integer.parseInt(r[1]);
               var names = AstraScreen.moduleNamesForTest();
               AstraScreen.setAllModulesForTest(false, java.util.Set.of());
               java.util.Set<String> skip = new java.util.HashSet<>();
               for (int i = 0; i < names.size(); i++) {
                  if (i < lo || i >= hi) {
                     skip.add(names.get(i));
                  }
               }

               AstraScreen.setAllModulesForTest(true, skip);
               if (java.nio.file.Files.exists(java.nio.file.Path.of("C:/Users/ht3ontop/Claude/medc/astra_windowed.txt"))) {
                  client.getWindow().setWindowed(1280, 720);
               }
               System.out.println("[astra-test] modset " + lo + ".." + hi + " of " + names.size() + ": " + names.subList(Math.min(lo, names.size()), Math.min(hi, names.size())));
            } catch (Exception e) {
               throw new RuntimeException(e);
            }
         });
         return;
      }

      // ASTRA_ONLY=modcompat: run with ASTRA_EXTRA_MODS=<popular mods>: every module on, every menu page,
      // worlds and dimensions; prints the longest frame gap (a freeze shows up there).
      if ("modcompat".equals(only())) {
         long[] worst = {0L};
         String[] where = {""};
         long[] last = {System.nanoTime()};
         java.util.function.Consumer<String> step = label -> {
            long now = System.nanoTime();
            long gap = (now - last[0]) / 1_000_000L;
            if (gap > worst[0]) {
               worst[0] = gap;
               where[0] = label;
            }
            last[0] = now;
         };
         context.runOnClient(client -> System.out.println("[astra-test] modcompat modules on=" + AstraScreen.setAllModulesForTest(true, java.util.Set.of())
            + " mods=" + net.fabricmc.loader.api.FabricLoader.getInstance().getAllMods().size()));
         for (int round = 0; round < 2; round++) {
            try (var sp = context.worldBuilder().create()) {
               sp.getClientWorld().waitForChunksRender();
               context.runOnClient(client -> client.getWindow().setWindowed(1280, 720));
               sp.getServer().runOnServer(server -> {
                  var level = server.overworld();
                  var p = server.getPlayerList().getPlayers().get(0);
                  for (int i = 0; i < 6; i++) {
                     var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                     z.setPos(p.getX() + 2 + i, p.getY(), p.getZ() + 1);
                     level.addFreshEntity(z);
                  }
                  p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH));
               });
               context.runOnClient(client -> last[0] = System.nanoTime());
               for (int k = 0; k < 60; k++) {
                  context.waitTicks(1);
                  int kk = k;
                  context.runOnClient(client -> step.accept("world tick " + kk));
               }

               for (String nav : new String[]{"MODULES", "EFFECTS", "LOOKS", "DESIGN", "SETTINGS", "SOCIAL", "WARDROBE", "PROFILES"}) {
                  context.runOnClient(client -> {
                     if (!(client.screen instanceof AstraScreen)) {
                        client.setScreen(new AstraScreen(null));
                     }

                     ((AstraScreen)client.screen).goNavForTest(nav);
                     step.accept("open " + nav);
                  });
                  for (int k = 0; k < 15; k++) {
                     context.waitTicks(1);
                     context.runOnClient(client -> step.accept("menu " + nav));
                  }

                  if (round == 0) {
                     context.takeScreenshot("astra-modcompat-" + nav.toLowerCase());
                  }
               }

               context.runOnClient(client -> client.setScreen(null));
               for (var dim : java.util.List.of(net.minecraft.world.level.Level.NETHER, net.minecraft.world.level.Level.END, net.minecraft.world.level.Level.OVERWORLD)) {
                  sp.getServer().runOnServer(server -> {
                     var p = server.getPlayerList().getPlayers().get(0);
                     p.teleportTo(server.getLevel(dim), 0.5, 100, 0.5, java.util.Set.of(), 0.0F, 0.0F, true);
                  });
                  context.waitTicks(40);
               }

               context.runOnClient(client -> last[0] = System.nanoTime());
               for (int k = 0; k < 60; k++) {
                  context.waitTicks(1);
                  context.runOnClient(client -> step.accept("after dims"));
               }

               context.takeScreenshot("astra-modcompat-world-" + round);
            }

            context.waitTicks(5);
         }

         context.runOnClient(client -> System.out.println("[astra-test] modcompat done worstGapMs=" + worst[0] + " at " + where[0] + " fps=" + client.getFps()));
         return;
      }

      // ASTRA_ONLY=worldswitch: every module on, then worlds and dimensions are switched again and again.
      if ("worldswitch".equals(only())) {
         context.runOnClient(client -> System.out.println("[astra-test] worldswitch modules on=" + AstraScreen.setAllModulesForTest(true, java.util.Set.of())));
         for (int round = 0; round < 3; round++) {
            try (var sp = context.worldBuilder().create()) {
               sp.getClientWorld().waitForChunksRender();
               sp.getServer().runOnServer(server -> {
                  var level = server.overworld();
                  var p = server.getPlayerList().getPlayers().get(0);
                  for (int i = 0; i < 4; i++) {
                     var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                     z.setPos(p.getX() + 2 + i, p.getY(), p.getZ() + 1);
                     level.addFreshEntity(z);
                  }
                  p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH));
               });
               context.waitTicks(40);
               for (var dim : java.util.List.of(net.minecraft.world.level.Level.NETHER, net.minecraft.world.level.Level.END, net.minecraft.world.level.Level.OVERWORLD)) {
                  sp.getServer().runOnServer(server -> {
                     var p = server.getPlayerList().getPlayers().get(0);
                     var to = server.getLevel(dim);
                     p.teleportTo(to, 0.5, 100, 0.5, java.util.Set.of(), 0.0F, 0.0F, true);
                  });
                  context.waitTicks(40);
               }

               context.takeScreenshot("astra-worldswitch-" + round);
            }

            context.waitTicks(5);
         }

         context.runOnClient(client -> System.out.println("[astra-test] worldswitch done, level=" + client.level));
         return;
      }

      // ASTRA_ONLY=nohealth: the health displays of others are gone; an old config with their keys (and a Target HUD
      // entry in hud.json) still loads, and the menu, module search and HUD editor open without errors.
      if ("nohealth".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               try {
                  com.google.gson.JsonObject old = new com.google.gson.JsonObject();
                  old.addProperty("target_hud2", true);
                  old.addProperty("nametag_health", true);
                  old.addProperty("glow_health", true);
                  old.addProperty("xhair_health", true);
                  old.addProperty("nametag_ping", true);
                  com.astra.Effects.apply(old);
                  System.out.println("[astra-test] nohealth old config applied, ping=" + com.astra.Effects.nametagPing);
                  java.nio.file.Path hud = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("hud.json");
                  java.nio.file.Files.createDirectories(hud.getParent());
                  java.nio.file.Files.writeString(hud, "{\"targethud\":{\"x\":0.3,\"y\":0.4,\"s\":1.5},\"combo\":{\"x\":0.5,\"y\":0.6}}");
                  var f = com.astra.HudLayout.class.getDeclaredField("loaded");
                  f.setAccessible(true);
                  f.setBoolean(null, false);
                  System.out.println("[astra-test] nohealth hud targethud moved=" + com.astra.HudLayout.moved("targethud") + " combo moved=" + com.astra.HudLayout.moved("combo"));
               } catch (Exception e) {
                  throw new RuntimeException(e);
               }
               java.util.List<String> names = com.astra.gui.AstraScreen.moduleNamesForTest();
               boolean bad = names.stream().anyMatch(n -> n.toLowerCase(java.util.Locale.ROOT).contains("target hud"));
               System.out.println("[astra-test] nohealth target hud module present=" + bad + " modules=" + names.size());
               client.setScreen(new com.astra.gui.AstraScreen(null));
            });
            context.waitTicks(20);
            context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).searchForTest("health"));
            context.waitTicks(15);
            context.takeScreenshot("astra-nohealth-search");
            context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).searchForTest("target"));
            context.waitTicks(15);
            context.takeScreenshot("astra-nohealth-search-target");
            context.runOnClient(client -> ((com.astra.gui.AstraScreen)client.screen).openGroup(com.astra.Group.MOD_NAMETAGS));
            context.waitTicks(15);
            context.takeScreenshot("astra-nohealth-nametags");
            context.runOnClient(client -> client.setScreen(new com.astra.gui.HudEditorScreen(null)));
            context.waitTicks(20);
            context.takeScreenshot("astra-nohealth-hudeditor");
            context.runOnClient(client -> {
               System.out.println("[astra-test] nohealth hud seen=" + com.astra.HudLayout.SEEN.keySet());
               client.setScreen(null);
            });
            context.waitTicks(5);
            System.out.println("[astra-test] nohealth done");
         }

         return;
      }

      // ASTRA_ONLY=pvp2: 3D skin layers, combo, cooldowns, low health.
      if ("pvp2".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runOnServer(server -> {
               var level = server.overworld();
               var p = server.getPlayerList().getPlayers().get(0);
               p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
               var z = net.minecraft.world.entity.EntityType.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
               z.setPos(p.getX() + 2.5, p.getY(), p.getZ());
               z.setNoAi(true);
               level.addFreshEntity(z);
               p.setHealth(5.0F);
               p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL, 16));
               p.getCooldowns().addCooldown(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL), 200);
               p.teleportTo(level, p.getX(), p.getY(), p.getZ(), java.util.Set.of(), -90.0F, 0.0F, true);
            });
            context.waitTicks(15);
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               var z = client.level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, client.player.getBoundingBox().inflate(6)).get(0);
               com.astra.PvpHud.hitForTest(z);
               com.astra.PvpHud.hitForTest(z);
               com.astra.PvpHud.hitForTest(z);
               System.out.println("[astra-test] pvp2 combo=" + com.astra.PvpHud.comboForTest());
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-pvp2-hud");
            sp.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityType.ZOMBIE, z -> true).forEach(z -> z.discard()));
            context.waitTicks(3);
            context.runOnClient(client -> {
               client.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
               client.options.fov().set(30);
               client.options.hideGui = true;
               client.player.setYRot(-60.0F);
               client.player.setXRot(15.0F);
               System.out.println("[astra-test] pvp2 skinlayers on=" + com.astra.Effects.skinLayers3d + " skin=" + client.player.getSkin().body().texturePath());
            });
            context.waitTicks(15);
            context.takeScreenshot("astra-pvp2-skin3d");
            context.runOnClient(client -> System.out.println("[astra-test] pvp2 quads=" + com.astra.SkinLayers3D.meshCountForTest()));
            context.runOnClient(client -> com.astra.Effects.skinLayers3d = false);
            context.waitTicks(5);
            context.takeScreenshot("astra-pvp2-skinflat");
            context.runOnClient(client -> {
               com.astra.Effects.skinLayers3d = true;
               client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            });
         }
      }
      // ASTRA_ONLY=dynlights: a held torch lights up a dark room.
      if ("dynlights".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runOnServer(server -> {
               var level = server.overworld();
               var p = server.getPlayerList().getPlayers().get(0);
               var b = p.blockPosition();
               level.setDayTime(18000);
               // a stone box around the player, dark inside
               for (int dx = -6; dx <= 6; dx++) {
                  for (int dz = -6; dz <= 6; dz++) {
                     for (int dy = -1; dy <= 5; dy++) {
                        boolean wall = Math.abs(dx) == 6 || Math.abs(dz) == 6 || dy == -1 || dy == 5;
                        level.setBlockAndUpdate(b.offset(dx, dy, dz), wall ? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                     }
                  }
               }
               p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH));
               p.teleportTo(level, b.getX() + 0.5, b.getY(), b.getZ() + 0.5, java.util.Set.of(), -90.0F, 20.0F, true);
            });
            context.runOnClient(client -> {
               client.getWindow().setWindowed(1280, 720);
               client.options.gamma().set(0.0);
               com.astra.Effects.fullbright = false;
               com.astra.Effects.dynLights = false;
            });
            context.waitTicks(20);
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.takeScreenshot("astra-dyn-off");
            context.runOnClient(client -> com.astra.Effects.dynLights = true);
            context.waitTicks(10);
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.runOnClient(client -> System.out.println("[astra-test] dyn sources=" + com.astra.DynamicLights.countForTest() + " here=" + com.astra.DynamicLights.at(client.player.blockPosition()) + " far=" + com.astra.DynamicLights.at(client.player.blockPosition().offset(5, 0, 0))));
            context.takeScreenshot("astra-dyn-on");
         }
      }
      // ASTRA_ONLY=setup: the first-time colour setup.
      if ("setup".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> client.setScreen(new com.astra.gui.ColourSetupScreen(null, true)));
            context.waitTicks(10);
            context.takeScreenshot("astra-setup");
            context.runOnClient(client -> client.setScreen(null));
         }

         return;
      }

      // ASTRA_ONLY=title: the title screen's smooth glass buttons and the wardrobe card.
      if ("title".equals(only())) {
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         context.waitTicks(60);
         context.takeScreenshot("title-smooth");
         return;
      }

      // ASTRA_ONLY=menu: the Astra menu and the Auto Librarian panel with several picks.
      if ("menu".equals(only())) {
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(25);
         context.takeScreenshot("menu-main");
         context.runOnClient(client -> {
            com.astra.Effects.glowPlayers = true;
            com.astra.Effects.glowStyle = 5;
            ((AstraScreen)client.screen).showModuleForTest("Renders");
         });
         context.waitTicks(15);
         context.takeScreenshot("menu-librarian");
         // A big window, like a real desktop: the gallery's wide layout.
         context.runOnClient(client -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(client.getWindow().handle(), 1700, 960));
         context.waitTicks(15);
         for (String mod : new String[]{"Trails", "Kill Effects", "Mace Effects"}) {
            context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest(mod));
            context.waitTicks(12);
            context.takeScreenshot("menu-effects-" + mod.toLowerCase().replace(' ', '-'));
         }
         context.runOnClient(client -> {
            com.astra.EffectCombos.reloadForTest();
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.FLAMES;
            com.astra.EffectCombos.save("Test combo");
            ((AstraScreen)client.screen).showModuleForTest("Effect Combos");
         });
         context.waitTicks(10);
         context.takeScreenshot("menu-effects-combos");
         context.runOnClient(client -> {
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.OFF;
            com.astra.EffectCombos.use("Test combo");
            if (com.astra.Effects.killEffect != com.astra.Effects.KillEffect.FLAMES) {
               throw new AssertionError("Effect combo didn't put the kill effect back");
            }
            com.astra.EffectCombos.delete("Test combo");
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.FLAMES;
            ((AstraScreen)client.screen).showModuleForTest("Kill Effects");
         });
         context.waitTicks(10);
         context.takeScreenshot("menu-effects-kill-icons");
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("EFFECTS", null));
         context.waitTicks(10);
         context.takeScreenshot("menu-effects-tab");
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         context.waitTicks(5);
         return;
      }

      if ("pausedrag".equals(only())) {
         pauseDrag(context);
         return;
      }

      // ASTRA_ONLY=lyrics: the lyrics HUD in every look, with made-up lines.
      if ("lyrics".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> {
               java.util.List<com.astra.Lyrics.Line> l = new java.util.ArrayList<>();
               String[] t = {"Walking through the night", "Stars are falling down on me", "I can hear the music play", "Never gonna let it go", "Dancing in the neon light"};
               for (int i = 0; i < 40; i++) {
                  l.add(new com.astra.Lyrics.Line(i * 2500L, t[i % t.length]));
               }

               com.astra.Effects.lyrics = true;
               com.astra.Effects.lyricsLines = 1;
               com.astra.Effects.lyricsCorner = 4;
               com.astra.LyricsHud.startDemo(l);
            });
            for (int st = 0; st < com.astra.LyricsHud.STYLES.length; st++) {
               final int style = st;
               context.runOnClient(client -> com.astra.Effects.lyricsStyle = style);
               context.waitTicks(20);
               context.takeScreenshot("astra-lyrics-" + st);
            }

            context.runOnClient(client -> com.astra.Effects.lyrics = false);
         }

         return;
      }

      // ASTRA_ONLY=xhair: the drawn crosshair, solid and then with the vanilla see-through blend.
      if ("xhair".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> {
               com.astra.Effects.xhairStyle = 1;
               com.astra.Effects.xhairColor = 0xFFD25C;
               com.astra.Effects.xhairLength = 8;
               com.astra.Effects.xhairThickness = 3;
               com.astra.Effects.xhairVanillaBlend = false;
            });
            context.waitTicks(5);
            context.takeScreenshot("astra-xhair-solid");
            context.runOnClient(client -> com.astra.Effects.xhairVanillaBlend = true);
            context.waitTicks(5);
            context.takeScreenshot("astra-xhair-blend");
            context.runOnClient(client -> com.astra.Effects.xhairStyle = 0);
         }

         return;
      }

      // ASTRA_ONLY=wings: Yin-Yang Wings in three sizes, seen from behind.
      if ("wings".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            for (int id : new int[]{9402, 9403, 9404, 9405, 9409, 9417, 9418, 9420, 9421, 9422, 9430, 9431}) {
               context.runOnClient(client -> com.astra.Cosmetics.pick("wings", id));
               context.waitTicks(25);
               context.takeScreenshot("astra-wings-" + id);
            }

            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            for (int id : new int[]{9404, 9402}) {
               context.runOnClient(client -> com.astra.Cosmetics.pick("wings", id));
               context.waitTicks(25);
               context.takeScreenshot("astra-wings-front-" + id);
            }

            context.runOnClient(client -> {
               com.astra.Cosmetics.pick("wings", 0);
               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         return;
      }

      // ASTRA_ONLY=clanname: the clan is read out of the name HugoSMP renders.
      if ("clanname".equals(only())) {
         String[][] cases = {
            {"032x [VTL]", "VTL"},
            {"032x [VTL4] yassin1918", "VTL4"},
            {"[VTL1]Name", "VTL1"},
            {"[ VTL 3 ] Name", "VTL3"},
            {"[vtl2] kleingeschrieben", "VTL2"},
            {"[VTL5]", "VTL5"},
            // Must NOT match:
            {"Nur Text ohne Clan", null},
            {"[MVP] AnderesPrefix", null},
            {"VTL4 ohne Klammern", null},
            {"[VTL6] gibt es nicht", null},
            {"[SVTL4] fremder Tag", null},
         };
         StringBuilder bad = new StringBuilder();
         for (String[] c : cases) {
            String got = com.astra.Tags.clanInName(net.minecraft.network.chat.Component.literal(c[0]));
            boolean ok = c[1] == null ? got == null : c[1].equals(got);
            System.out.println("[clanname] " + (ok ? "OK   " : "FEHLT") + " \"" + c[0] + "\" -> " + got);
            if (!ok) {
               bad.append("\n  \"").append(c[0]).append("\" ergab ").append(got)
                  .append(", erwartet ").append(c[1]);
            }
         }
         if (bad.length() > 0) {
            throw new AssertionError("Clan-Erkennung stimmt nicht:" + bad);
         }

         // And it really shows up over a name carrying the tag.
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> {
               com.astra.Tags.setMineForTest();       // no backend tags at all
               com.astra.Effects.showTags = true;
               com.astra.Effects.ownNametag = true;
               // The server puts the clan in front via a scoreboard team prefix -
               // that is what actually reaches state.nameTag, so test it that way.
               var sb = client.level.getScoreboard();
               var team = sb.addPlayerTeam("vtlclan");
               team.setPlayerPrefix(net.minecraft.network.chat.Component.literal("032x [VTL4] "));
               sb.addPlayerToTeam(client.player.getScoreboardName(), team);
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            context.waitTicks(14);
            context.takeScreenshot("astra-clanname-live");

            // The case that matters: nothing in the name handed to us, the tag only
            // on the server side. Passing null stands for "the name over the head
            // carries no clan" - it must still come out of the tab list or the team.
            context.runOnClient(client -> {
               String got = com.astra.Tags.clanFor(null, client.player.getUUID());
               System.out.println("[clanname] without the rendered name -> " + got);
               if (!"VTL4".equals(got)) {
                  throw new AssertionError(
                     "clan must be found from the tab list / team as well, got: " + got);
               }
            });
            context.runOnClient(client -> {
               var sb2 = client.level.getScoreboard();
               var t2 = sb2.getPlayerTeam("vtlclan");
               if (t2 != null) {
                  sb2.removePlayerTeam(t2);
               }
               com.astra.Effects.ownNametag = false;
               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         return;
      }

      // ASTRA_ONLY=clantag: the clan lines stack over the own nametag (F5):
      // "Offizielles Clan-Mitglied" on top, the clan right under it.
      if ("clantag".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> {
               com.astra.Tags.setMineForTest("Offizielles Clan-Mitglied", "VTL4");
               com.astra.Effects.showTags = true;
               com.astra.Effects.ownNametag = true;
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            context.waitTicks(14);
            context.takeScreenshot("astra-clantag-two");

            // One row only - the line must not leave a gap where the rank was.
            context.runOnClient(client -> com.astra.Tags.setMineForTest("Offizielles Clan-Mitglied"));
            context.waitTicks(10);
            context.takeScreenshot("astra-clantag-one");

            // Every rank, to check the colours.
            context.runOnClient(client ->
               com.astra.Tags.setMineForTest("Offizielles Clan-Mitglied", "VTL1"));
            context.waitTicks(10);
            context.takeScreenshot("astra-clantag-vtl1");

            // Beta and 100 Hours must NOT appear over the head - only the clan lines do.
            context.runOnClient(client ->
               com.astra.Tags.setMineForTest("Beta", "100 Hours", "Offizielles Clan-Mitglied", "VTL5"));
            context.waitTicks(10);
            context.takeScreenshot("astra-clantag-only");

            // No clan at all: nothing over the head.
            context.runOnClient(client -> com.astra.Tags.setMineForTest("Beta", "Bug Hunter"));
            context.waitTicks(10);
            context.takeScreenshot("astra-clantag-none");

            context.runOnClient(client -> {
               com.astra.Tags.setMineForTest();
               com.astra.Effects.ownNametag = false;
               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         return;
      }

      // ASTRA_ONLY=publicpacks: the Public Packs screen with made-up entries.
      if ("publicpacks".equals(only())) {
         System.setProperty("astra.testPacks", "true");
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> {
               java.util.List<com.astra.PublicPacks.Entry> l = new java.util.ArrayList<>();
               for (int i = 1; i <= 14; i++) {
                  l.add(new com.astra.PublicPacks.Entry("00000000000" + (i % 10), "Example Pack " + i, i * 3_000_000L, ""));
               }

               com.astra.PublicPacks.setForTest(l);
               client.setScreen(new com.astra.gui.PublicPacksScreen(null));
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-publicpacks");
            context.runOnClient(client -> client.setScreen(null));
         }

         return;
      }

      // ASTRA_ONLY=holo: the Hologram Text floats above the own nametag (F5) for a media account.
      if ("holo".equals(only())) {
         System.setProperty("astra.testMedia", "true");
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> {
               com.astra.Extras.setHoloText("twitch.tv/example");
               com.astra.Effects.ownNametag = true;
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            context.waitTicks(12);
            context.takeScreenshot("astra-holo-a");
            context.waitTicks(15);
            context.takeScreenshot("astra-holo-b");
            context.runOnClient(client -> {
               com.astra.Extras.setHoloText("");
               com.astra.Effects.ownNametag = false;
               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         return;
      }

      // ASTRA_ONLY=tagpreview: the nametag animation screen shows a live preview (wave worn).
      if ("tagpreview".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            context.waitTicks(10);
            context.runOnClient(client -> com.astra.Extras.setTagAnim("wave"));
            context.runOnClient(client -> client.setScreen(new com.astra.gui.CosmeticSettingsScreen(null, "nametag")));
            context.waitTicks(10);
            context.takeScreenshot("astra-tagpreview-a");
            context.waitTicks(9);
            context.takeScreenshot("astra-tagpreview-b");
            context.runOnClient(client -> {
               client.setScreen(null);
               com.astra.Extras.setTagAnim("none");
            });
         }

         return;
      }

      if ("dropguard".equals(only())) {
         dropGuardOnly(context);
         return;
      }

      // ASTRA_ONLY=shot: the screenshot opened big from the preview must be sharp (full resolution), not the small grid picture.
      if ("shot".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(20);
            context.takeScreenshot("astra-shot-source");
         }

         context.waitTicks(5);
         context.runOnClient(client -> {
            java.nio.file.Path latest = null;
            try (var st = java.nio.file.Files.list(java.nio.file.Path.of("screenshots"))) {
               latest = st.filter(f -> f.getFileName().toString().contains("astra-shot-source")).findFirst().orElse(null);
            } catch (Exception e) {
               throw new AssertionError(e);
            }

            if (latest == null) {
               throw new AssertionError("no source screenshot");
            }

            client.setScreen(new com.astra.gui.ScreenshotsScreen(null, latest));
         });
         context.waitTicks(40);
         context.takeScreenshot("astra-shot-big");
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=fallaura: the textured falling auras (sakura, maple, snow, feather) seen from the front.
      if ("fallaura".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            for (int id = 9252; id <= 9255; id++) {
               int cid = id;
               context.runOnClient(client -> {
                  Cosmetics.pick("aura", cid);
                  client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                  client.player.setXRot(10.0F);
               });
               context.waitTicks(40);
               context.takeScreenshot("astra-fallaura-" + cid);
            }

            context.runOnClient(client -> Cosmetics.pick("aura", 0));
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=browser: the Astra Browser opens a local page, a click and typing reach it, and the HUD window shows it.
      if ("browser".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            String page = "data:text/html,%3Cbody%20style%3D%22background%3A%23123;color%3Awhite;font%3A40px%20sans-serif%22%3E%3Ch1%20id%3Dh%3EAstra%20Browser%20works%3C%2Fh1%3E"
               + "%3Cbutton%20style%3D%22position%3Afixed;left%3A100px;top%3A300px;width%3A300px;height%3A100px;font-size%3A40px%22%20onclick%3D%22h.textContent%3D'Clicked!'%22%3EClick%20me%3C%2Fbutton%3E"
               + "%3Cinput%20style%3D%22position%3Afixed;left%3A100px;top%3A450px;width%3A600px;height%3A60px;font-size%3A40px%22%3E";
            context.runOnClient(client -> {
               com.astra.Effects.browserHome = page;
               com.astra.Effects.browserHud = true;
               client.setScreen(new com.astra.gui.BrowserScreen(null));
            });
            for (int i = 0; i < 40 && com.astra.browser.BrowserHost.active() == null; i++) {
               context.waitTicks(10);
            }

            context.waitTicks(60);
            context.takeScreenshot("astra-browser-1-open");
            context.runOnClient(client -> {
               var t = com.astra.browser.BrowserHost.active();
               com.astra.browser.BrowserHost.mouse(t, "mousePressed", 200, 350, 0, 1);
               com.astra.browser.BrowserHost.mouse(t, "mouseReleased", 200, 350, 0, 1);
               com.astra.browser.BrowserHost.mouse(t, "mousePressed", 300, 480, 0, 1);
               com.astra.browser.BrowserHost.mouse(t, "mouseReleased", 300, 480, 0, 1);
               for (char c : "hello".toCharArray()) {
                  com.astra.browser.BrowserHost.typed(t, String.valueOf(c));
               }
            });
            context.waitTicks(40);
            context.takeScreenshot("astra-browser-2-input");
            context.runOnClient(client -> ((com.astra.gui.BrowserScreen)client.screen).menuForTest(1));
            context.waitTicks(3);
            context.takeScreenshot("astra-browser-2b-bookmarks");
            context.runOnClient(client -> ((com.astra.gui.BrowserScreen)client.screen).menuForTest(2));
            context.waitTicks(3);
            context.takeScreenshot("astra-browser-2c-menu");
            context.runOnClient(client -> client.setScreen(null));
            context.waitTicks(20);
            context.takeScreenshot("astra-browser-3-hud");
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_BROWSER);
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-browser-4-panel");
            context.runOnClient(client -> com.astra.browser.BrowserHost.stop());
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=screenguard: chat / inventory closed with no key or click from you stay open; your own close works.
      if ("screenguard".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            boolean[] r = new boolean[4];
            context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
            context.waitTicks(30);
            context.runOnClient(client -> {
               client.setScreen(null); // nobody pressed anything: must be blocked
               r[0] = client.screen instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen;
               com.astra.ScreenGuard.input(); // you press E
               client.setScreen(null);
               r[1] = client.screen == null;
               client.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false));
            });
            context.waitTicks(30);
            context.runOnClient(client -> {
               client.setScreen(null);
               r[2] = client.screen instanceof net.minecraft.client.gui.screens.ChatScreen;
               com.astra.ScreenGuard.input();
               client.setScreen(null);
               r[3] = client.screen == null;
            });
            System.out.println("ASTRA-SCREENGUARD " + java.util.Arrays.toString(r));
            if (!(r[0] && r[1] && r[2] && r[3])) {
               throw new AssertionError("screen guard failed: " + java.util.Arrays.toString(r));
            }
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=musickeep: a picked track keeps playing when the world is left (level change must not stop the music).
      if ("musickeep".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.runOnClient(client -> {
               client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.01);
               com.astra.McMusic.play("game_key", "Key");
            });
            context.waitTicks(20);
            boolean[] in = new boolean[1];
            context.runOnClient(client -> in[0] = com.astra.McMusic.customPlaying());
            context.runOnClient(client -> client.player.connection.send(new net.minecraft.network.protocol.game.ServerboundChatCommandPacket("stopsound")));
            context.waitTicks(5);
            System.out.println("ASTRA-MUSICKEEP playing-in-world=" + in[0]);
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         context.waitTicks(40);
         boolean[] out = new boolean[1];
         context.runOnClient(client -> out[0] = com.astra.McMusic.customPlaying());
         context.runOnClient(client -> client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0));
         System.out.println("ASTRA-MUSICKEEP playing-after-leaving=" + out[0]);
         if (!out[0]) {
            throw new AssertionError("music was cut off when the world was left");
         }

         return;
      }

      // ASTRA_ONLY=fullbright: Fullbright stays bright at midnight even with the Darkness effect (Warden) on.
      if ("fullbright".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runCommand("time set midnight");
            sp.getServer().runCommand("effect give @a minecraft:darkness 60 0 true");
            context.waitTicks(80);
            context.runOnClient(client -> com.astra.Effects.fullbright = false);
            context.waitTicks(10);
            context.takeScreenshot("astra-fullbright-off-darkness");
            context.runOnClient(client -> com.astra.Effects.fullbright = true);
            context.waitTicks(10);
            context.takeScreenshot("astra-fullbright-on-darkness");
            context.runOnClient(client -> com.astra.Effects.fullbright = false);
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=mcmusic: the Music Player page with the Minecraft music controls; skip and stop / resume really work.
      if ("mcmusic".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.runOnClient(client -> client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0));
            context.runOnClient(client -> com.astra.McMusic.skip());
            context.waitTicks(10);
            boolean[] ok = new boolean[3];
            context.runOnClient(client -> ok[0] = client.getMusicManager().getCurrentMusicTranslationKey() != null);
            context.runOnClient(client -> com.astra.McMusic.togglePause());
            context.waitTicks(5);
            context.runOnClient(client -> ok[1] = com.astra.McMusic.paused && client.getMusicManager().getCurrentMusicTranslationKey() == null);
            context.runOnClient(client -> com.astra.McMusic.togglePause());
            context.waitTicks(10);
            context.runOnClient(client -> ok[2] = !com.astra.McMusic.paused && client.getMusicManager().getCurrentMusicTranslationKey() != null);
            context.runOnClient(client -> {
               client.setScreen(new AstraScreen(null));
               ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_MUSIC);
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-mcmusic-panel");
            context.runOnClient(client -> client.screen.mouseScrolled(300.0, 200.0, 0.0, -10.0));
            context.waitTicks(5);
            context.takeScreenshot("astra-mcmusic-panel-scrolled");
            // pick one exact track from the list: it plays (at master volume 0.01 so the engine really starts it) and shows as playing
            context.runOnClient(client -> {
               client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.01);
               com.astra.McMusic.play("game_key", "Key");
            });
            context.waitTicks(20);
            boolean[] pick = new boolean[1];
            context.runOnClient(client -> pick[0] = com.astra.McMusic.customPlaying() && "Key".equals(com.astra.McMusic.nowPlaying()));
            context.runOnClient(client -> client.setScreen(new com.astra.gui.McTrackScreen(null)));
            context.waitTicks(5);
            context.takeScreenshot("astra-mcmusic-tracklist");
            context.runOnClient(client -> client.screen.mouseScrolled(300.0, 200.0, 0.0, -6.0));
            context.waitTicks(3);
            context.takeScreenshot("astra-mcmusic-tracklist-scrolled");
            context.runOnClient(client -> client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0));
            System.out.println("ASTRA-MCMUSIC skip=" + ok[0] + " stop=" + ok[1] + " resume=" + ok[2] + " pick=" + pick[0]);
            if (!pick[0]) {
               throw new AssertionError("picked track did not play");
            }

            if (!(ok[0] && ok[1] && ok[2])) {
               throw new AssertionError("mc music controls failed: " + java.util.Arrays.toString(ok));
            }
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=kill8: the eight newest kill effects, each early and late in its run, 4.5 blocks in front.
      if ("kill8".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.FIRST_PERSON);
               client.player.setYRot(0.0F);
               client.player.setXRot(-8.0F);
               client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
            });
            context.waitTicks(3);
            com.astra.Effects.KillEffect[] all = com.astra.Effects.KillEffect.values();
            for (com.astra.Effects.KillEffect k : java.util.Arrays.copyOfRange(all, all.length - 8, all.length)) {
               for (int[] shot : new int[][]{{14, 1}, {42, 2}, {66, 3}}) {
                  if (shot[1] == 1) {
                     context.runOnClient(client -> {
                        net.minecraft.world.phys.Vec3 p = client.player.position();
                        com.astra.KillEffects.play(client.level, k, new net.minecraft.world.phys.Vec3(p.x, p.y, p.z + 4.5), 1.8, 180.0F);
                     });
                     context.waitTicks(shot[0]);
                  } else {
                     context.waitTicks(shot[0] - (shot[1] == 2 ? 14 : 42));
                  }

                  context.takeScreenshot("astra-kill8-" + k.render + "-" + shot[1]);
               }

               context.runOnClient(client -> com.astra.WorldFx.clear());
            }
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=minime: the new Mini Me spots, and Mini Me next to hat / wings (it must move out of the way).
      if ("minime".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               client.player.setXRot(10.0F);
            });
            String[] names = {"shoulder_r", "hover", "buddy", "hip"};
            for (int i = 0; i < 4; i++) {
               int id = 9666 + i;
               context.runOnClient(client -> Cosmetics.pick("mini", id));
               context.waitTicks(i == 0 ? 25 : 10);
               context.takeScreenshot("astra-minime-" + names[i]);
            }

            // the Buddy walks (legs swing) while you walk
            context.runOnClient(client -> {
               Cosmetics.pick("mini", 9668);
               client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               client.options.keyUp.setDown(true);
            });
            context.waitTicks(14);
            context.takeScreenshot("astra-minime-buddy-walk");
            context.runOnClient(client -> {
               client.options.keyUp.setDown(false);
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            // head mini + hat -> hovers above the hat; piggyback + wings -> right shoulder; orbit + wings -> wider circle
            context.runOnClient(client -> {
               Cosmetics.pick("hat", 9180);
               Cosmetics.pick("mini", 9652);
            });
            context.waitTicks(15);
            context.takeScreenshot("astra-minime-head-hat");
            context.runOnClient(client -> {
               Cosmetics.pick("hat", 0);
               Cosmetics.pick("wings", 9402);
               Cosmetics.pick("mini", 9656);
            });
            context.waitTicks(15);
            context.takeScreenshot("astra-minime-back-wings");
            context.runOnClient(client -> Cosmetics.pick("mini", 9658));
            context.waitTicks(15);
            context.takeScreenshot("astra-minime-orbit-wings");
            context.runOnClient(client -> {
               Cosmetics.pick("wings", 0);
               Cosmetics.pick("mini", 0);
            });
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=hudlayer: totem counter + armor HUD lie under action bar / title text; own nametag in F5 not doubled by a server tag; totem line on a hidden-nametag player.
      if ("hudlayer".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.runOnClient(client -> {
               com.astra.Effects.totemHud = true;
               com.astra.Effects.totemHudPos = 0;
               com.astra.Effects.totemHudNumber = 0;
               com.astra.Effects.armorHud = true;
               com.astra.Effects.armorHudMode = 0;
               com.astra.Effects.armorHudVertical = false;
               client.player.getInventory().setItem(8, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING, 5));
               client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_HELMET));
               client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_CHESTPLATE));
               // push both elements up under the text lines
               com.astra.Effects.totemHudY = -38;
               client.gui.setOverlayMessage(net.minecraft.network.chat.Component.literal("ACTIONBAR TEXT OVER THE TOTEM AND ARMOR ICONS ACTIONBAR TEXT"), false);
               client.gui.setTimes(0, 400, 0);
               client.gui.setTitle(net.minecraft.network.chat.Component.literal("TITLE"));
            });
            context.waitTicks(8);
            context.takeScreenshot("astra-hudlayer-text-over");
            context.runOnClient(client -> {
               com.astra.Effects.totemHudY = 0;
               com.astra.Effects.armorHud = false;
               com.astra.Effects.totemHud = false;
               client.gui.resetTitleTimes();
               client.gui.setOverlayMessage(null, false);
               com.astra.Effects.ownNametag = true;
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-f5-own-nametag");
            context.runOnClient(client -> {
               net.minecraft.world.entity.decoration.ArmorStand as = new net.minecraft.world.entity.decoration.ArmorStand(client.level, client.player.getX(), client.player.getY() + client.player.getBbHeight() - 0.2, client.player.getZ());
               as.setInvisible(true);
               as.setCustomName(net.minecraft.network.chat.Component.literal("SERVER NAMETAG"));
               as.setCustomNameVisible(true);
               client.level.addEntity(as);
               if (!com.astra.ServerNametags.hasServerTag(client.player)) {
                  throw new AssertionError("server tag not detected");
               }
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-f5-server-nametag");
            context.runOnClient(client -> {
               com.astra.Effects.ownNametag = false;
               client.options.setCameraType(CameraType.FIRST_PERSON);
            });
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=eat: the ht3ontop module shows EAT! under the crosshair below 4 hearts (and not above).
      if ("eat".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            context.runOnClient(client -> com.astra.Effects.ht3ontop = true);
            context.takeScreenshot("astra-eat-full");
            context.runOnClient(client -> client.player.setHealth(6.0F));
            context.waitTicks(6);
            context.takeScreenshot("astra-eat-low");
            context.runOnClient(client -> com.astra.Effects.ht3ontop = false);
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=advent: the calendar screen with made-up state (3 opened, 2 can be opened, the rest locked).
      if ("advent".equals(only())) {
         com.google.gson.JsonObject st = new com.google.gson.JsonObject();
         com.google.gson.JsonArray days = new com.google.gson.JsonArray();
         String[] rew = {"250 tokens", "Emote: Floss", "", "Nametag: Rainbow", "1 day Astra+"};
         for (int d = 1; d <= 24; d++) {
            com.google.gson.JsonObject o = new com.google.gson.JsonObject();
            o.addProperty("day", d);
            boolean opened = d <= 2 || d == 4;
            o.addProperty("opened", opened);
            o.addProperty("can_open", !opened && d <= 5);
            com.google.gson.JsonArray r = new com.google.gson.JsonArray();
            if (opened) {
               r.add(rew[d - 1]);
            }

            o.add("rewards", r);
            days.add(o);
         }

         st.add("days", days);
         st.addProperty("today", 5);
         context.runOnClient(client -> com.astra.Advent.apply(st));
         context.setScreen(() -> new com.astra.gui.AdventScreen(new net.minecraft.client.gui.screens.TitleScreen()));
         context.waitTicks(10);
         context.takeScreenshot("astra-advent");
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=fmon: the Frame Monitor panel after a few seconds in a world.
      if ("fmon".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               com.astra.Effects.frameMonitor = true;
               com.astra.FrameMonitor.reset();
            });
            context.waitTicks(260);
            context.takeScreenshot("astra-fmon");
            context.runOnClient(client -> com.astra.Effects.frameMonitor = false);
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=physics: back item, wings, hat, mini figure and sidekicks while the player strafes, stops, jumps and turns.
      // Screenshots astra-phys-*; the log lines "PHYS" give the swing angles per step so the lag and settling can be read as numbers.
      if ("physics".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               client.options.soundDevice().set("");
               client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
               Cosmetics.pick("back", 9615);
               Cosmetics.pick("hat", 9186);
               Cosmetics.pick("wings", 9402);
               Cosmetics.pick("mini", 9653);
               com.astra.Extras.setSidekick("allay");
            });
            context.waitTicks(40);
            String[] names = {"idle", "start", "run", "stop1", "stop2", "stop3", "settled", "jump-up", "jump-top", "land", "land2", "turn1", "turn2", "turn3"};
            int[] waits = {0, 4, 14, 2, 3, 5, 25, 0, 6, 8, 4, 0, 2, 4};
            for (int i = 0; i < names.length; i++) {
               String n = names[i];
               final int step = i;
               context.runOnClient(client -> {
                  switch (n) {
                     case "start" -> client.options.keyLeft.setDown(true);
                     case "stop1" -> client.options.keyLeft.setDown(false);
                     case "jump-up" -> client.options.keyJump.setDown(true);
                     case "jump-top" -> client.options.keyJump.setDown(false);
                     case "turn1" -> client.player.setYRot(client.player.getYRot() + 70.0F);
                     default -> {
                     }
                  }
               });
               context.waitTicks(waits[i]);
               context.runOnClient(client -> {
                  var m = com.astra.CosmeticPhysics.of(client.player.getUUID());
                  com.astra.AstraClient.LOGGER.info("PHYS {} pitch={} roll={} yaw={} dragY={} flutter={}", n, m.pitch, m.roll, m.yaw, m.dragY, m.flutter);
               });
               context.takeScreenshot("astra-phys-" + String.format("%02d", step) + "-" + n);
            }

            context.runOnClient(client -> {
               client.options.keyLeft.setDown(false);
               client.options.keyJump.setDown(false);
               Cosmetics.pick("back", 0);
               Cosmetics.pick("hat", 0);
               Cosmetics.pick("wings", 0);
               Cosmetics.pick("mini", 0);
               com.astra.Extras.setSidekick("");
            });
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=newemotes: the 2.0.58 emotes, three moments each, seen from the front.
      if ("newemotes".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            String[] ids = System.getProperty("astra.emotes", "flex,sprinkler,jumpingjacks,pushups,salute,mindblown,sleepy,shadowbox").split(",");
            for (String em : ids) {
               context.runOnClient(client -> {
                  client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                  com.astra.Emotes.play(com.astra.Emotes.byId(em));
               });
               context.waitTicks(10);
               context.takeScreenshot("astra-new-" + em + "-a");
               context.waitTicks(12);
               context.takeScreenshot("astra-new-" + em + "-b");
               context.waitTicks(20);
               context.takeScreenshot("astra-new-" + em + "-c");
               context.runOnClient(client -> com.astra.Emotes.stop());
               context.waitTicks(8);
            }
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=emotes: a few reworked emotes played in a world, seen from the front (checks the engine plays the files).
      if ("emotes".equals(only())) {
         try (var sp = context.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            context.waitTicks(10);
            for (String em : new String[]{"twerk", "orangejustice", "backflip", "kazotsky", "hug", "pray"}) {
               context.runOnClient(client -> {
                  client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                  com.astra.Emotes.play(com.astra.Emotes.byId(em));
               });
               context.waitTicks(em.equals("chill") ? 60 : 40);
               context.takeScreenshot("astra-emote4-" + em);
               context.runOnClient(client -> com.astra.Emotes.stop());
               context.waitTicks(6);
            }
         }

         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         return;
      }

      // ASTRA_ONLY=emotefilm: every emote's joint angles per frame (tools/emote_film.py draws them).
      if ("emotefilm".equals(only())) {
         context.runOnClient(client -> {
            try {
               int n = com.astra.EmotePreviews.exportFilm(java.nio.file.Path.of("..", "..", "emote_film.json").toAbsolutePath().normalize(), 20.0F, 12.0F);
               System.out.println("[astra-test] emote film: " + n);
            } catch (Exception e) {
               throw new AssertionError("Emote film export failed", e);
            }
         });
         return;
      }

      // ASTRA_ONLY=pause: just the escape menu editor (a world, the pause menu, a button of your own, moving, saving).
      if ("pause".equals(only())) {
         pauseOnly(context);
         return;
      }
      // ASTRA_ONLY=launch: just the start-up animation, at five moments.
      if ("launch".equals(only())) {
         launchOnly(context);
         return;
      }
      // ASTRA_ONLY=design: just the Design page and its pop-up pictures (a minute instead of the whole suite).
      if ("design".equals(only())) {
         designOnly(context);
         return;
      }
      // ASTRA_ONLY=menulook: the redesigned menu (modules, hover, search, looks, settings, small window, in a world).
      if ("menulook".equals(only())) {
         menuLook(context);
         return;
      }
      // ASTRA_ONLY=menu: quick runs for menu design work stop after the title screen parts.
      if ("menu".equals(only())) {
         menuOnly(context);
         return;
      }
      // Account switcher: the card at the top left opens the list.
      context.waitFor(client -> client.getOverlay() == null);
      context.waitTicks(5);
      context.runOnClient(client -> com.astra.gui.AccountSwitcher.click(client.screen, 20, 18));
      context.waitTicks(3);
      context.takeScreenshot("astra-account-switcher");
      context.runOnClient(client -> com.astra.gui.AccountSwitcher.click(client.screen, 20, 18));
      context.getInput().pressKey(com.astra.compat.Keys.of(344));
      context.waitTicks(5);
      context.runOnClient(client -> {
         if (!(client.screen instanceof AstraScreen)) {
            throw new AssertionError("Right Shift didn't open astra on the title screen: " + client.screen);
         }
      });
      context.setScreen(() -> new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen()));
      context.waitTicks(5);
      context.takeScreenshot("astra-server-list");
      context.getInput().pressKey(com.astra.compat.Keys.of(344));
      context.waitTicks(5);
      context.runOnClient(client -> {
         if (!(client.screen instanceof AstraScreen)) {
            throw new AssertionError("O didn't open astra in the server list: " + client.screen);
         }
      });
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      context.waitTicks(3);

      context.waitFor(client -> client.getOverlay() == null);
      context.setScreen(() -> new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new net.minecraft.client.gui.screens.TitleScreen()));
      context.waitTicks(20);
      context.takeScreenshot("astra-multiplayer");
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      context.waitTicks(3);
      try (TestSingleplayerContext sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("gamemode creative @a");
         sp.getServer().runCommand("time set noon");
         sp.getServer().runCommand("weather clear");
         sp.getServer().runCommand("gamerule doDaylightCycle false");
         context.waitTicks(20);
         SignEditTest.run(context, sp);
         if ("sign".equals(only())) {
            Package152Test.run(context, sp);
            Package156Test.run(context, sp);
            return;
         }

         // Inventory GUI scale 1 (the test window is too small for 4): the inventory is built and drawn at that scale, and the normal one comes back.
         context.runOnClient(client -> {
            com.astra.Effects.guiInventoryScale = 1;
            client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
         });
         context.waitTicks(10);
         context.runOnClient(client -> {
            var w = client.getWindow();
            System.out.println("[astra-test] inventory scale: window=" + w.getGuiScale() + " screen=" + client.screen.width + "x" + client.screen.height
               + " expected=" + (int)Math.ceil(w.getWidth() / (double)w.getGuiScale()) + "x" + (int)Math.ceil(w.getHeight() / (double)w.getGuiScale()));
         });
         context.takeScreenshot("astra-inventory-scale");
         // GUI scales between the steps (after Precise GUI Scale): inventory at 1.5, laid out for exactly that.
         context.runOnClient(client -> {
            com.astra.Effects.guiInventoryScale = 1.5;
            com.astra.GuiScales.refresh(client);
         });
         context.waitTicks(5);
         context.runOnClient(client -> {
            var w = client.getWindow();
            // 1.5 on 1.21.11; 26.x rounds to whole steps (no fractional GUI projection there).
            int want = (int)Math.ceil(w.getWidth() / com.astra.GuiScales.scaleFor(client));
            System.out.println("[astra-test] fractional scale: screen=" + client.screen.width + " want=" + want + " gui=" + w.getGuiScale());
            if (client.screen.width != want) {
               throw new AssertionError("fractional inventory scale: " + client.screen.width + " != " + want);
            }
         });
         context.takeScreenshot("astra-inventory-scale-1.5");
         // ScreenGuard blocks an inventory close with no key / click from you: count this close as yours.
         context.runOnClient(client -> {
            com.astra.ScreenGuard.input();
            client.setScreen(null);
         });
         context.waitTicks(5);
         context.runOnClient(client -> {
            System.out.println("[astra-test] inventory scale closed: window=" + client.getWindow().getGuiScale());
            com.astra.Effects.guiInventoryScale = 0;
         });

         // GUI Tweaks › Crosshair: every drawn style once.
         for (int style = 1; style < com.astra.CustomCrosshair.STYLES.length; style++) {
            int st = style;
            context.runOnClient(client -> {
               client.player.setXRot(10.0F);
               com.astra.Effects.xhairStyle = st;
               com.astra.Effects.xhairColor = st % 2 == 0 ? 0x55FF55 : 0xFF5555;
            });
            context.waitTicks(3);
            context.takeScreenshot("astra-crosshair-" + com.astra.CustomCrosshair.STYLES[st].toLowerCase().replace(" + ", "-"));
         }

         // Crosshair size: the drawn one at size 2, the normal one at size 4.
         context.runOnClient(client -> {
            com.astra.Effects.xhairStyle = 3;
            com.astra.AstraConfig.setCrosshairSize(2);
         });
         context.waitTicks(3);
         context.takeScreenshot("astra-crosshair-size2-drawn");
         context.runOnClient(client -> {
            com.astra.Effects.xhairStyle = 0;
            com.astra.AstraConfig.setCrosshairSize(4);
         });
         context.waitTicks(3);
         context.takeScreenshot("astra-crosshair-size4-normal");
         context.runOnClient(client -> com.astra.AstraConfig.setCrosshairSize(0));

         for (int i = 0; i < SETS.length; i++) {
            int[] s = SETS[i];
            context.runOnClient(client -> {
               Cosmetics.pick("cape", s[0]);
               Cosmetics.pick("hat", s[1]);
               Cosmetics.pick("wings", s[2]);
               Cosmetics.pick("trail", s[3]);
               Cosmetics.pick("aura", 0);
               client.player.setXRot(0.0F);
            });
            context.waitTicks(i == 0 ? 200 : 60);
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.waitTicks(20);
            context.takeScreenshot("astra-set" + (i + 1) + "-back");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(20);
            context.takeScreenshot("astra-set" + (i + 1) + "-front");
         }

         // A photo as cape and as sky (a made-up photo: sunset gradient with a sun and stripes).
         java.nio.file.Path photo = testPhoto();
         context.runOnClient(client -> {
            String capeErr = com.astra.PhotoCapes.make(photo);
            String skyErr = com.astra.PhotoSky.set(photo);
            if (capeErr != null || skyErr != null) {
               throw new AssertionError("photo cape: " + capeErr + ", photo sky: " + skyErr);
            }

            Cosmetics.pick("wings", 0);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            client.player.setXRot(-20.0F);
         });
         context.waitTicks(40);
         context.takeScreenshot("astra-photo-cape-sky");
         context.runOnClient(client -> client.player.setXRot(-60.0F));
         context.waitTicks(10);
         context.takeScreenshot("astra-photo-sky-up");
         context.runOnClient(client -> {
            com.astra.PhotoSky.remove();
            client.player.setXRot(0.0F);
         });

         // Wings in the air: flying makes them beat instead of resting.
         context.runOnClient(client -> {
            Cosmetics.pick("wings", 9402);
            client.player.getAbilities().flying = true;
            client.player.setPos(client.player.getX(), client.player.getY() + 3.0, client.player.getZ());
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         for (int f = 0; f < 3; f++) {
            context.waitTicks(f == 0 ? 40 : 4);
            context.takeScreenshot("astra-wings-flying-" + f);
         }

         context.runOnClient(client -> {
            client.player.getAbilities().flying = false;
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(40);

         // Wings at rest: folded along the back; then from the side.
         context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
         context.waitTicks(40);
         context.takeScreenshot("astra-wings-folded-back");
         context.runOnClient(client -> {
            var pl = client.player;
            float yaw = pl.getYRot() + 90.0F;
            pl.yBodyRot = yaw;
            pl.yBodyRotO = yaw;
            pl.yHeadRot = yaw;
            pl.yHeadRotO = yaw;
         });
         context.waitTicks(2);
         context.takeScreenshot("astra-wings-folded-side");
         context.runOnClient(client -> {
            client.player.getAbilities().flying = true;
            client.player.setPos(client.player.getX(), client.player.getY() + 2.0, client.player.getZ());
         });
         for (int f = 0; f < 3; f++) {
            context.waitTicks(f == 0 ? 30 : 3);
            context.takeScreenshot("astra-wings-flying-side-" + f);
         }

         context.runOnClient(client -> {
            client.player.getAbilities().flying = false;
            Cosmetics.pick("wings", 9409);
         });
         context.waitTicks(30);
         context.takeScreenshot("astra-wings-butterfly");

         // Skin overlays and the mini figure (wearing the skin of the name "test").
         context.runOnClient(client -> {
            Cosmetics.pick("wings", 0);
            Cosmetics.pick("cape", 0);
            Cosmetics.pick("hat", 9170);
            Cosmetics.pick("overlay", 9601);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(40);
         context.takeScreenshot("astra-overlay-glint-bandana");
         context.runOnClient(client -> Cosmetics.pick("overlay", 9602));
         context.waitTicks(20);
         context.takeScreenshot("astra-overlay-creeper");
         context.runOnClient(client -> Cosmetics.pick("overlay", 9601));
         context.waitTicks(20);
         context.takeScreenshot("astra-overlay-aurora");
         context.runOnClient(client -> {
            Cosmetics.pick("overlay", 0);
            Cosmetics.pick("hat", 0);
            Cosmetics.pick("mini", 9651);
            com.astra.Extras.setMiniSkin("test");
         });
         context.waitTicks(100);
         context.takeScreenshot("astra-mini-shoulder");
         context.runOnClient(client -> Cosmetics.pick("mini", 9653));
         context.waitTicks(20);
         context.takeScreenshot("astra-mini-float");
         // Mini figure riding the arm while walking forward.
         double[] walkFrom = new double[3];
         context.runOnClient(client -> {
            walkFrom[0] = client.player.getX();
            walkFrom[1] = client.player.getY();
            walkFrom[2] = client.player.getZ();
            Cosmetics.pick("mini", 9651);
            client.options.keyUp.setDown(true);
         });
         context.waitTicks(12);
         context.takeScreenshot("astra-mini-walking");
         // Walking forward puts a block between you and the front camera, which then sits on your face and hides the
         // next shots (pets, hats, auras): back to where the walk started.
         context.runOnClient(client -> {
            client.options.keyUp.setDown(false);
            client.player.setPos(walkFrom[0], walkFrom[1], walkFrom[2]);
            client.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
         });

         // Pets flying around you.
         for (int[] pet : new int[][]{{9661, 0}, {9662, 1}, {9663, 2}, {9664, 3}}) {
            context.runOnClient(client -> {
               Cosmetics.pick("pet", pet[0]);
               Cosmetics.pick("mini", 9651);
            });
            context.waitTicks(25);
            context.takeScreenshot("astra-pet-" + new String[]{"ufo", "drone", "orb", "planet"}[pet[1]]);
         }

         context.runOnClient(client -> {
            Cosmetics.pick("pet", 0);
            Cosmetics.pick("mini", 0);
         });
         // Real 3D hats, from the front and a little to the side.
         // (The old server hats 9180-9193 are gone from the catalog: these are built-in model / geo hats.)
         int[] hatIds = {9900, 9906, 9907, 9908, 9911, 9934, 9196, 9198, 9205, 9207, 9211, 9219, 9220, 9224};
         for (int h = 0; h < hatIds.length; h++) {
            int id = hatIds[h];
            context.runOnClient(client -> Cosmetics.pick("hat", id));
            context.waitTicks(h == 0 ? 20 : 6);
            Cosmetics.Cosmetic hc = Cosmetics.byId(id);
            context.takeScreenshot("astra-hat3d-" + (hc == null ? String.valueOf(id) : hc.name().toLowerCase().replace(' ', '_').replace("'", "")));
         }

         context.runOnClient(client -> Cosmetics.pick("hat", 0));
         // Bandana over an iron helmet; head pet with someone's skin, big and slow.
         sp.getServer().runCommand("item replace entity @a armor.head with iron_helmet");
         // (The bandana 9170 is gone from the catalog: the Aviator Cap over the helmet instead.)
         context.runOnClient(client -> Cosmetics.pick("hat", 9221));
         context.waitTicks(15);
         context.takeScreenshot("astra-bandana-helmet");
         sp.getServer().runCommand("item replace entity @a armor.head with air");
         context.runOnClient(client -> {
            Cosmetics.pick("hat", 0);
            com.astra.Extras.setPet("test", 0.6F, 1.6F);
            Cosmetics.pick("pet", 9665);
         });
         context.waitTicks(80);
         context.takeScreenshot("astra-pet-head");
         context.runOnClient(client -> {
            Cosmetics.pick("pet", 0);
            com.astra.Extras.setPet("", 1.0F, 1.0F);
         });
         for (int[] mini : new int[][]{{9655, 0}, {9656, 1}, {9657, 2}, {9658, 3}}) {
            context.runOnClient(client -> Cosmetics.pick("mini", mini[0]));
            context.waitTicks(15);
            context.takeScreenshot("astra-mini-" + new String[]{"necklace", "piggyback", "belt", "orbit"}[mini[1]]);
         }

         context.runOnClient(client -> Cosmetics.pick("mini", 0));
         for (int[] au : new int[][]{{9230, 0}, {9232, 1}, {9234, 2}, {9235, 3}, {9238, 4}, {9237, 5}}) {
            context.runOnClient(client -> Cosmetics.pick("aura", au[0]));
            context.waitTicks(12);
            context.takeScreenshot("astra-aura3d-" + new String[]{"runes", "crystals", "flames", "energy", "saturn", "orbs"}[au[1]]);
         }

         context.runOnClient(client -> {
            Cosmetics.pick("aura", 0);
            Cosmetics.pick("trail", 9330);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            client.options.keyUp.setDown(true);
         });
         context.waitTicks(14);
         context.takeScreenshot("astra-trail-ribbon");
         context.runOnClient(client -> {
            client.options.keyUp.setDown(false);
            client.player.setPos(walkFrom[0], walkFrom[1], walkFrom[2]);
            client.player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            Cosmetics.pick("trail", 0);
            Cosmetics.pick("wings", 9421);
         });
         context.waitTicks(15);
         context.takeScreenshot("astra-wings-obsidian");
         context.runOnClient(client -> {
            Cosmetics.pick("wings", 9418);
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-wings-fire");
         context.runOnClient(client -> {
            Cosmetics.pick("wings", 0);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });

         // Colours: red cape, blue wings, green crown; then the palette screen.
         context.runOnClient(client -> {
            com.astra.Extras.setTint("cape", "ff3b3b");
            com.astra.Extras.setTint("wings", "3b6bff");
            com.astra.Extras.setTint("hat", "1bd96a");
            Cosmetics.pick("cape", 9075);
            Cosmetics.pick("wings", 9402);
            Cosmetics.pick("hat", 9900);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(25);
         context.takeScreenshot("astra-tinted-back");
         context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
         context.waitTicks(10);
         context.takeScreenshot("astra-tinted-front");
         context.runOnClient(client -> {
            com.astra.Extras.setTint("cape", "");
            com.astra.Extras.setTint("wings", "");
            com.astra.Extras.setTint("hat", "");
            Cosmetics.pick("wings", 0);
            Cosmetics.pick("hat", 0);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         // Galaxy cape: two moments, the stars should have moved.
         context.waitTicks(20);
         context.takeScreenshot("astra-cape-galaxy-a");
         context.waitTicks(30);
         context.takeScreenshot("astra-cape-galaxy-b");
         // Emote previews for the admin panel (deploy uploads build/emote_previews.json).
         context.runOnClient(client -> {
            try {
               int n = com.astra.EmotePreviews.export(java.nio.file.Path.of("..", "..", "emote_previews.json").toAbsolutePath().normalize());
               System.out.println("[astra-test] emote previews: " + n);
            } catch (Exception e) {
               throw new AssertionError("Emote preview export failed", e);
            }
         });

         // Live styles: obsidian (a block picture) changes without a reload; a totem with another outline reloads hidden.
         context.runOnClient(client -> {
            client.player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING, 1));
            client.player.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OBSIDIAN, 1));
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-live-style-before");
         for (com.astra.Category cat : new com.astra.Category[]{com.astra.Category.OBSIDIAN, com.astra.Category.TOTEM}) {
            context.runOnClient(client -> {
               var vars = com.astra.VariantRegistry.get();
               String id = vars.get(cat).stream().filter(v -> !v.isVanilla()).skip(1).findFirst().map(v -> v.id).orElse("vanilla");
               var sel = new java.util.EnumMap<com.astra.Category, String>(com.astra.Category.class);
               sel.putAll(com.astra.AstraConfig.all());
               sel.put(cat, id);
               System.out.println("[astra-test] live style " + cat + " -> " + id + " (live " + com.astra.LiveStyles.liveCount + ", hidden reloads " + com.astra.LiveStyles.hiddenReloads + ")");
               com.astra.PackBuilder.applyAsync(sel, vars, com.astra.AstraConfig.toggles(), com.astra.AstraConfig.shieldColor(), com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-live-style-" + cat.name().toLowerCase());
            context.waitTicks(80);
            context.runOnClient(client -> System.out.println("[astra-test] after " + cat + ": live " + com.astra.LiveStyles.liveCount + ", hidden reloads " + com.astra.LiveStyles.hiddenReloads + ", overlay " + client.getOverlay()));
         }

         // No full reload any more: smaller gapples (a switch), a totem size and an animated fire.
         int[] fullBefore = new int[1];
         context.runOnClient(client -> {
            fullBefore[0] = com.astra.LiveStyles.hiddenReloads;
            client.player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE, 1));
            client.player.getInventory().setSelectedSlot(0);
         });
         for (String step : new String[]{"gaps", "totem_size", "fire"}) {
            context.runOnClient(client -> {
               var vars = com.astra.VariantRegistry.get();
               var sel = new java.util.EnumMap<com.astra.Category, String>(com.astra.Category.class);
               sel.putAll(com.astra.AstraConfig.all());
               var tg = new java.util.EnumMap<com.astra.Toggle, Boolean>(com.astra.Toggle.class);
               tg.putAll(com.astra.AstraConfig.toggles());
               if (step.equals("gaps")) {
                  tg.put(com.astra.Toggle.SMALLER_GAPS, !tg.getOrDefault(com.astra.Toggle.SMALLER_GAPS, false));
               } else {
                  com.astra.Category cat = step.equals("fire") ? com.astra.Category.FIRE : com.astra.Category.TOTEM_SIZE;
                  String cur = sel.getOrDefault(cat, "vanilla");
                  sel.put(cat, vars.get(cat).stream().filter(v -> !v.isVanilla() && !v.id.equals(cur)).findFirst().map(v -> v.id).orElse("vanilla"));
                  System.out.println("[astra-test] no-reload " + cat + " -> " + sel.get(cat));
               }

               com.astra.PackBuilder.applyAsync(sel, vars, tg, com.astra.AstraConfig.shieldColor(), com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
            });
            context.waitTicks(60);
            context.takeScreenshot("astra-no-reload-" + step);
            context.runOnClient(client -> System.out.println("[astra-test] no-reload " + step + ": live " + com.astra.LiveStyles.liveCount + ", parts " + com.astra.LiveStyles.partReloads
               + " (" + com.astra.LiveStyles.lastParts + "), full reloads " + (com.astra.LiveStyles.hiddenReloads - fullBefore[0])));
         }

         // A pack of the player's own above Astra's: a style change still goes on live (no full reload
         // just to move Astra's pack back to the top).
         boolean[] below = new boolean[1];
         context.runOnClient(client -> {
            var repo = client.getResourcePackRepository();
            var ids = new java.util.ArrayList<>(repo.getSelectedIds());
            if (ids.remove("file/astra") && ids.size() > 1) {
               ids.add(ids.size() - 1, "file/astra");
               repo.setSelected(ids);
            }

            var order = new java.util.ArrayList<>(repo.getSelectedIds());
            below[0] = order.contains("file/astra") && !order.get(order.size() - 1).equals("file/astra");
            fullBefore[0] = com.astra.LiveStyles.hiddenReloads;
            var vars = com.astra.VariantRegistry.get();
            var sel = new java.util.EnumMap<com.astra.Category, String>(com.astra.Category.class);
            sel.putAll(com.astra.AstraConfig.all());
            var tg = new java.util.EnumMap<com.astra.Toggle, Boolean>(com.astra.Toggle.class);
            tg.putAll(com.astra.AstraConfig.toggles());
            tg.put(com.astra.Toggle.SMALLER_GAPS, !tg.getOrDefault(com.astra.Toggle.SMALLER_GAPS, false));
            System.out.println("[astra-test] pack order " + order + ", Astra below another pack " + below[0]);
            com.astra.PackBuilder.applyAsync(sel, vars, tg, com.astra.AstraConfig.shieldColor(), com.astra.AstraConfig.disabledShieldColor(), com.astra.AstraConfig.cobwebOpacity());
         });
         context.waitTicks(60);
         context.runOnClient(client -> {
            int full = com.astra.LiveStyles.hiddenReloads - fullBefore[0];
            System.out.println("[astra-test] style change with Astra below another pack: full reloads " + full + ", live " + com.astra.LiveStyles.liveCount + ", order now " + client.getResourcePackRepository().getSelectedIds());
            if (below[0] && full != 0) {
               throw new AssertionError("a style change reloaded everything because Astra's pack wasn't on top");
            }
         });

         // Carpet PVP: /carpet rules, /playerspawn, /player actions, item cooldowns, distanceH, kill = up again in place.
         // Survival, so the fake's hit counts.
         sp.getServer().runCommand("gamemode survival @a");
         int[] carpet = new int[8];
         // Room to stand: earlier tests leave blocks around (a block at head height makes the fake crawl).
         // Run on the server thread: world access from the client thread waits for the paused server.
         int[] room = context.computeOnClient(c -> new int[]{c.player.getBlockX(), c.player.getBlockY(), c.player.getBlockZ()});
         sp.getServer().runCommand("fill " + (room[0] - 3) + " " + room[1] + " " + (room[2] - 3) + " " + (room[0] + 4) + " " + (room[1] + 3) + " " + (room[2] + 3) + " minecraft:air");
         // Hits by the fake on you, counted when they happen (health comes back quickly with full saturation).
         java.util.concurrent.atomic.AtomicInteger fakeHits = new java.util.concurrent.atomic.AtomicInteger();
         net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (!(entity instanceof com.astra.carpet.FakePlayer) && source.getEntity() instanceof com.astra.carpet.FakePlayer && taken > 0.0F) {
               fakeHits.incrementAndGet();
            }
         });
         context.runOnClient(client -> {
            var server = client.getSingleplayerServer();
            var src = server.createCommandSourceStack().withSuppressedOutput();
            var you = server.getPlayerList().getPlayers().get(0);
            server.getCommands().performPrefixedCommand(src, "carpet shieldStunning true");
            String at = (you.getX() + 2.0) + " " + you.getY() + " " + you.getZ();
            server.getCommands().performPrefixedCommand(src.withPosition(you.position()), "playerspawn CarpetSteve at " + at + " in survival");
         });
         context.waitTicks(40);
         context.runOnClient(client -> {
            var server = client.getSingleplayerServer();
            var src = server.createCommandSourceStack().withSuppressedOutput();
            var you = server.getPlayerList().getPlayers().stream().filter(p -> !(p instanceof com.astra.carpet.FakePlayer)).findFirst().orElseThrow();
            var fake = server.getPlayerList().getPlayerByName("CarpetSteve");
            if (!(fake instanceof com.astra.carpet.FakePlayer)) {
               throw new AssertionError("/playerspawn didn't make a fake player: " + fake);
            }

            var d = server.getCommands().getDispatcher();
            java.util.function.ToIntFunction<String> run = cmd -> {
               try {
                  return d.execute(cmd, src);
               } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                  System.out.println("[astra-test] carpet command '" + cmd + "': " + e.getMessage());
                  return -1;
               }
            };
            fake.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD));
            run.applyAsInt("player CarpetSteve hotbar 1");
            run.applyAsInt("player CarpetSteve look at " + you.getX() + " " + you.getEyeY() + " " + you.getZ());
            carpet[0] = (int)Math.round(you.getHealth());
            run.applyAsInt("player CarpetSteve attack once");
            carpet[1] = run.applyAsInt("player CarpetSteve itemCd minecraft:ender_pearl set 40");
            carpet[2] = run.applyAsInt("player CarpetSteve itemCd minecraft:ender_pearl");
            carpet[3] = run.applyAsInt("execute positioned " + fake.getX() + " " + (fake.getY() + 30) + " " + fake.getZ() + " if entity @a[name=CarpetSteve,distanceH=..3]");
            carpet[4] = Math.max(0, run.applyAsInt("execute positioned " + (fake.getX() + 20) + " " + fake.getY() + " " + fake.getZ() + " if entity @a[name=CarpetSteve,distanceH=..3]"));
            System.out.println("[astra-test] carpet positions: you " + you.position() + ", fake " + fake.position());
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-carpet-fake-player");
         // Renders › Glowing players, style Shader: outline + fill on a player you see, nothing through a wall.
         context.runOnClient(client -> {
            Effects.glowPlayers = true;
            Effects.glowStyle = 2;
            Effects.glowOutline = true;
            Effects.glowColor = 0xFFFFFF;
            // Look at CarpetSteve (2 blocks east), so the screenshot shows the look.
            client.player.setYRot(-90.0F);
            client.player.setXRot(10.0F);
         });
         context.waitTicks(5);
         context.runOnClient(client -> {
            var fake = client.level.players().stream().filter(p -> p.getName().getString().equals("CarpetSteve")).findFirst().orElseThrow();
            if (!com.astra.PlayerSight.seen(fake) || !client.shouldEntityAppearGlowing(fake)) {
               throw new AssertionError("shader glow: visible player not outlined");
            }
         });
         context.takeScreenshot("astra-glow-shader");
         int[] wall = new int[3];
         context.runOnClient(client -> {
            // A thin wall right between you and CarpetSteve (he stands 2 blocks east of you).
            wall[0] = (int)Math.floor(client.player.getX() + 1.0);
            wall[1] = (int)Math.floor(client.player.getY());
            wall[2] = (int)Math.floor(client.player.getZ());
         });
         // On the server's own thread (from the render thread a fill locked the game up).
         sp.getServer().runCommand("fill " + wall[0] + " " + wall[1] + " " + (wall[2] - 3) + " " + wall[0] + " " + (wall[1] + 3) + " " + (wall[2] + 3) + " stone");
         context.waitTicks(10);
         context.runOnClient(client -> {
            var fake = client.level.players().stream().filter(p -> p.getName().getString().equals("CarpetSteve")).findFirst().orElseThrow();
            if (client.shouldEntityAppearGlowing(fake)) {
               throw new AssertionError("shader glow: player behind a wall is outlined");
            }
         });
         context.takeScreenshot("astra-glow-shader-wall");
         sp.getServer().runCommand("fill " + wall[0] + " " + wall[1] + " " + (wall[2] - 3) + " " + wall[0] + " " + (wall[1] + 3) + " " + (wall[2] + 3) + " air");
         context.runOnClient(client -> { Effects.glowPlayers = false; Effects.glowOutline = false; });
         context.waitTicks(5);
         context.runOnClient(client -> {
            var server = client.getSingleplayerServer();
            var src = server.createCommandSourceStack().withSuppressedOutput();
            var you = server.getPlayerList().getPlayers().stream().filter(p -> !(p instanceof com.astra.carpet.FakePlayer)).findFirst().orElseThrow();
            var fake = server.getPlayerList().getPlayerByName("CarpetSteve");
            // Hit by the fake (health may already be back: full saturation heals fast).
            carpet[5] = fakeHits.get() > 0 ? carpet[0] - 1 : carpet[0];
            server.getCommands().performPrefixedCommand(src, "player CarpetSteve move forward");
            server.getCommands().performPrefixedCommand(src, "player CarpetSteve kill");
            carpet[6] = fake != null && server.getPlayerList().getPlayerByName("CarpetSteve") != null && fake.isAlive() && fake.getHealth() == 20.0F ? 1 : 0;
         });
         context.waitTicks(10);
         context.runOnClient(client -> {
            var server = client.getSingleplayerServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "player CarpetSteve disconnect");
         });
         context.waitTicks(5);
         context.runOnClient(client -> {
            var server = client.getSingleplayerServer();
            carpet[7] = server.getPlayerList().getPlayerByName("CarpetSteve") == null ? 1 : 0;
            System.out.println("[astra-test] carpet: hp " + carpet[0] + " -> " + carpet[5] + ", itemCd set " + carpet[1] + " left " + carpet[2] + ", distanceH above " + carpet[3]
               + " far " + carpet[4] + ", up again after kill " + carpet[6] + ", gone after disconnect " + carpet[7] + ", shieldStunning " + com.astra.carpet.CarpetRules.shieldStunning);
            com.astra.carpet.CarpetRules.set("shieldStunning", "false");
            if (carpet[5] >= carpet[0] || carpet[2] <= 0 || carpet[3] != 1 || carpet[4] != 0 || carpet[6] != 1 || carpet[7] != 1) {
               throw new AssertionError("Carpet PVP port is off");
            }
         });
         sp.getServer().runCommand("gamemode creative @a");
         sp.getServer().runCommand("clear @a");
         sp.getServer().runCommand("tp @a 0 -60 0");

         context.runOnClient(client -> {
            if (com.astra.LiveStyles.hiddenReloads != fullBefore[0]) {
               throw new AssertionError("a style change still reloaded everything: " + (com.astra.LiveStyles.hiddenReloads - fullBefore[0]));
            }
         });

         // Sakura set: night cape + sakura wings + crown + petal trail; the petals move between shots.
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 9077);
            Cosmetics.pick("wings", 9420);
            Cosmetics.pick("hat", 9193);
            Cosmetics.pick("trail", 9335);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(25);
         context.takeScreenshot("astra-sakura-back-a");
         context.waitTicks(15);
         context.takeScreenshot("astra-sakura-back-b");
         for (int step = 0; step < 12; step++) {
            context.runOnClient(client -> client.player.setPos(client.player.getX() + 0.2, client.player.getY(), client.player.getZ()));
            context.waitTicks(1);
         }

         context.takeScreenshot("astra-sakura-trail");
         context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
         context.waitTicks(10);
         context.takeScreenshot("astra-sakura-front");
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 9070);
            Cosmetics.pick("wings", 9422);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(20);
         context.takeScreenshot("astra-sakura-branch-butterfly");
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 9078);
            Cosmetics.pick("wings", 0);
         });
         context.waitTicks(15);
         context.takeScreenshot("astra-sakura-bloom");
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 9075);
            Cosmetics.pick("hat", 0);
            Cosmetics.pick("trail", 0);
         });
         context.setScreen(() -> new com.astra.gui.CosmeticSettingsScreen(null, "cape"));
         context.waitTicks(5);
         context.takeScreenshot("astra-colour-palette");
         context.setScreen(() -> new com.astra.gui.CosmeticSettingsScreen(null, "trail"));
         context.waitTicks(5);
         context.takeScreenshot("astra-trail-settings");
         context.setScreen(() -> null);
         // Creator code: your icon becomes y3vg's head.
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 0);
            com.astra.Extras.creatorForTest("y3vg", "y3vg");
            System.setProperty("astra.ownTag", "true");
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-creator-icon");
         context.runOnClient(client -> {
            System.setProperty("astra.ownTag", "false");
            com.astra.Extras.creatorForTest("", "");
         });

         // Drawn kill effects + mace smash, 4 blocks in front of the player (looking south).
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setYRot(0.0F);
            client.player.setXRot(10.0F);
         });
         context.waitTicks(3);
         for (com.astra.Effects.KillEffect k : com.astra.Effects.KillEffect.values()) {
            if (k.render == null) {
               continue;
            }

            context.runOnClient(client -> {
               net.minecraft.world.phys.Vec3 p = client.player.position();
               // The vampire stands behind the fallen player: here they face the camera.
               com.astra.WorldFx.add(k.render, new net.minecraft.world.phys.Vec3(p.x, p.y, p.z + 4.5), k.seconds, com.astra.Effects.killColor, 1.8F,
                  k == com.astra.Effects.KillEffect.VAMPIRE ? 180.0F : 0.0F);
            });
            context.waitTicks(10);
            context.takeScreenshot("astra-kill3d-" + k.render);
            if (k == com.astra.Effects.KillEffect.VAMPIRE) {
               context.waitTicks(14);
               context.takeScreenshot("astra-kill3d-vampire-bite");
               context.waitTicks(30);
               context.takeScreenshot("astra-kill3d-vampire-bats");
            }
            context.runOnClient(client -> com.astra.WorldFx.clear());
         }

         // Winter kill effects a bit later in their run, and the four new mace styles.
         for (String kind : new String[]{"ice_statue", "gift", "meteor", "gravestone", "starfall", "balloon"}) {
            context.runOnClient(client -> {
               net.minecraft.world.phys.Vec3 p = client.player.position();
               com.astra.WorldFx.add(kind, new net.minecraft.world.phys.Vec3(p.x, p.y, p.z + 4.5), 3.0F, com.astra.Effects.killColor, 1.8F);
            });
            context.waitTicks(kind.equals("ice_statue") ? 34 : 24);
            context.takeScreenshot("astra-kill3d-late-" + kind);
            context.runOnClient(client -> com.astra.WorldFx.clear());
         }
         for (String kind : new String[]{"mace_frost", "mace_thunder", "mace_void", "mace_lava"}) {
            context.runOnClient(client -> {
               net.minecraft.world.phys.Vec3 p = client.player.position();
               com.astra.WorldFx.add(kind, new net.minecraft.world.phys.Vec3(p.x, p.y, p.z + 4.5), 1.2F, com.astra.Effects.maceColor, 1.0F);
            });
            context.waitTicks(kind.equals("mace_void") ? 16 : 5);
            context.takeScreenshot("astra-" + kind);
            context.runOnClient(client -> com.astra.WorldFx.clear());
         }

         // Live preview in the menu: the menu stays open, the game keeps running, the stand-in shows through a window.
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(3);
         context.runOnClient(client -> {
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.ICE_STATUE;
            ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.EFFECTS_COMBAT);
         });
         context.waitTicks(30);
         context.takeScreenshot("astra-live-preview-kill");
         context.waitTicks(25);
         context.takeScreenshot("astra-live-preview-kill-2");
         context.runOnClient(client -> {
            com.astra.Effects.maceStyle = 2;
            ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.EFFECTS_WEAPONS);
         });
         context.waitTicks(22);
         context.takeScreenshot("astra-live-preview-mace");
         context.setScreen(() -> null);
         context.waitTicks(15);
         context.runOnClient(client -> {
            com.astra.Effects.maceStyle = 0;
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.OFF;
            if (com.astra.EffectPreview.live()) {
               throw new AssertionError("Live preview kept running after the menu closed");
            }
         });

         context.setScreen(() -> new com.astra.gui.ChoiceListScreen(null, "Kill effect",
            java.util.Arrays.stream(com.astra.Effects.KillEffect.values()).map(e -> e.label).toArray(String[]::new), 20, i -> {}));
         context.waitTicks(3);
         context.takeScreenshot("astra-kill-effect-list");
         context.setScreen(() -> null);
         // Preview: a stand-in player dies with the kill effect / smashes down with a mace.
         context.runOnClient(client -> {
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.RUNE_SEAL;
            com.astra.EffectPreview.start("kill");
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-preview-kill-before");
         context.waitTicks(14);
         context.takeScreenshot("astra-preview-kill");
         context.waitTicks(60);
         context.runOnClient(client -> {
            com.astra.Effects.maceBoom = true;
            com.astra.EffectPreview.start("heavy");
         });
         context.waitTicks(12);
         context.takeScreenshot("astra-preview-mace-air");
         context.waitTicks(18);
         context.takeScreenshot("astra-preview-mace-smash");
         context.waitTicks(40);
         context.runOnClient(client -> {
            com.astra.EffectPreview.stop();
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.OFF;
         });

         for (String kind : new String[]{"mace", "mace_heavy", "boom"}) {
            context.runOnClient(client -> {
               net.minecraft.world.phys.Vec3 p = client.player.position();
               com.astra.WorldFx.add(kind, new net.minecraft.world.phys.Vec3(p.x, p.y, p.z + 4.5), 1.2F, com.astra.Effects.maceColor, 0.0F);
            });
            context.waitTicks(5);
            context.takeScreenshot("astra-" + kind);
            context.runOnClient(client -> com.astra.WorldFx.clear());
         }

         // Hitboxes: with headbox + facing, then both switched off.
         sp.getServer().runCommand("summon zombie ~2 ~ ~3 {NoAI:1b,Rotation:[200f,0f]}");
         context.runOnClient(client -> {
            com.astra.DebugKeys.run(com.astra.DebugKeys.ALL.get(1));
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(10);
         context.runOnClient(client -> System.out.println("[astra-test] hitboxes: enabled " + client.debugEntries.isCurrentlyEnabled(net.minecraft.client.gui.components.debug.DebugScreenEntries.ENTITY_HITBOXES)
            + ", drawn " + com.astra.HitboxSettings.drawn));
         context.takeScreenshot("astra-hitbox-full");
         context.runOnClient(client -> {
            com.astra.Effects.hitboxEye = false;
            com.astra.Effects.hitboxLook = false;
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-hitbox-plain");
         // Thick lines, a red zombie hitbox at 150 %, no player hitbox; then the "each entity" page.
         context.runOnClient(client -> {
            com.astra.Effects.hitboxWidth = 400;
            com.astra.HitboxSettings.set(net.minecraft.world.entity.EntityType.ZOMBIE, new com.astra.HitboxSettings.Entry(true, 0xFF5555, 150));
            com.astra.HitboxSettings.set(net.minecraft.world.entity.EntityType.PLAYER, new com.astra.HitboxSettings.Entry(false, -1, 100));
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-hitbox-entities");
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.runOnClient(client -> ((AstraScreen)client.screen).hitboxEntityForTest(net.minecraft.world.entity.EntityType.ZOMBIE));
         context.waitTicks(10);
         context.takeScreenshot("astra-hitbox-entities-page");
         context.setScreen(() -> null);
         context.runOnClient(client -> {
            com.astra.Effects.hitboxWidth = 100;
            com.astra.HitboxSettings.clear();
         });
         System.setProperty("astra.testFriend", "true");
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         // Performance tab: its own sidebar entry; FPS Boost sets the fast settings and Restore puts them back.
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", null));
         context.waitTicks(8);
         context.takeScreenshot("astra-nav-performance");
         context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Video Settings"));
         context.waitTicks(8);
         context.takeScreenshot("astra-drawer-video-settings");
         context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Details"));
         context.waitTicks(8);
         context.takeScreenshot("astra-drawer-video-details");
         context.runOnClient(client -> {
            boolean shadows = client.options.entityShadows().get();
            int clouds = com.astra.PerfVideo.clouds();
            com.astra.PerfVideo.boost();
            if (client.options.entityShadows().get() || com.astra.PerfVideo.clouds() != net.minecraft.client.CloudStatus.OFF.ordinal() || !com.astra.Effects.perfNoParticlePhysics) {
               throw new AssertionError("FPS Boost didn't set the fast settings");
            }

            if (!com.astra.PerfVideo.restore() || client.options.entityShadows().get() != shadows || com.astra.PerfVideo.clouds() != clouds) {
               throw new AssertionError("Restore didn't put the old settings back");
            }

            System.out.println("[astra-test] fps boost + restore ok");
            // FPS Spoof: only for admins, every counter shows FPS times the factor.
            com.astra.Effects.fpsSpoof = 2.0;
            int notAdmin = client.getFps();
            System.setProperty("astra.testAdmin", "true");
            int real = (int)Math.round(notAdmin);
            int spoofed = client.getFps();
            com.astra.Effects.fpsSpoof = 1.0;
            System.out.println("[astra-test] fps spoof: " + real + " -> " + spoofed);
            if (spoofed != Math.round(real * 2.0)) {
               throw new AssertionError("fps spoof: " + real + " -> " + spoofed);
            }

            // Admin role: the orange "A" (U+E002) in front of the name, and every rank is yours.
            System.setProperty("astra.testAdmin", "true");
            try {
               java.util.UUID me = client.getUser().getProfileId();
               String shown = com.astra.Badges.withLogo(me, net.minecraft.network.chat.Component.literal("Shocie")).getString();
               if (!shown.contains("") || !com.astra.Ranks.has("media") || com.astra.Ranks.has("none")) {
                  throw new AssertionError("admin: " + shown);
               }
            } finally {
               System.clearProperty("astra.testAdmin");
            }

            // Photo cape review: the line for each answer the backend can give.
            com.astra.PhotoCapes.review = "pending";
            if (com.astra.PhotoCapes.reviewText() == null || !com.astra.PhotoCapes.reviewText().contains("Waiting")) {
               throw new AssertionError("photo review text");
            }

            com.astra.PhotoCapes.review = "";
            System.out.println("[astra-test] admin ranks + cape review ok");
            // Shared configs keep what's only about you at home.
            com.google.gson.JsonObject shared = com.astra.ConfigShare.shareable(com.astra.Effects.toJson());
            if (shared.has("ffmpeg_path") || shared.has("anti_alt_name") || !shared.has("block_overlay")) {
               throw new AssertionError("shareable config: " + shared.keySet());
            }

            System.out.println("[astra-test] config share ok (" + shared.size() + " settings)");
         });
         // Motion Blur: the post effect (with its saved last frame) loads and runs.
         context.runOnClient(client -> {
            com.astra.Effects.motionBlur = true;
            com.astra.Effects.motionBlurStrength = 7;
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-motion-blur");
         context.runOnClient(client -> {
            com.astra.Effects.motionBlur = false;
            if (!com.astra.MotionBlur.workedForTest()) {
               throw new AssertionError("motion blur didn't run");
            }

            System.out.println("[astra-test] motion blur ok");
         });
         // Jump Circles: a jump leaves a ring on the ground.
         context.setScreen(() -> null);
         context.runOnClient(client -> {
            com.astra.WorldFx.clear();
            com.astra.Effects.jumpCircles = true;
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            client.player.setXRot(70.0F);
            client.player.setOnGround(true);
         });
         context.waitTicks(2);
         context.runOnClient(client -> client.player.jumpFromGround());
         context.waitTicks(4);
         context.takeScreenshot("astra-jump-circle");
         context.runOnClient(client -> {
            com.astra.Effects.jumpCircles = false;
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setXRot(0.0F);
            if (!com.astra.WorldFx.activeForTest("jump")) {
               throw new AssertionError("no jump circle after a jump");
            }

            System.out.println("[astra-test] jump circle ok");
         });
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(3);
         context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("FPS Boost"));
         context.waitTicks(8);
         context.takeScreenshot("astra-drawer-fps-boost");
         // Menu layout "Top bar": the pages as tabs above the frame.
         context.runOnClient(client -> {
            com.astra.MenuTheme.navLayout = 1;
            // (The HugoSMP page is gone from the nav; Modules shows the top bar just as well.)
            ((AstraScreen)client.screen).showNavForTest("MODULES", null);
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-layout-topbar");
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("DESIGN", null));
         context.waitTicks(8);
         context.takeScreenshot("astra-nav-design-topbar");
         context.runOnClient(client -> {
            com.astra.MenuTheme.navLayout = 0;
            ((AstraScreen)client.screen).showNavForTest("DESIGN", null);
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-nav-design");
         context.runOnClient(client -> com.astra.MenuTheme.navLayout = 1);
         context.runOnClient(client -> {
            com.astra.MenuTheme.navLayout = 0;
            ((AstraScreen)client.screen).showModuleForTest("InvSee Summary");
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-drawer-invsee-summary");
         context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("GUI Tweaks"));
         context.waitTicks(8);
         context.takeScreenshot("astra-drawer-gui-tweaks");
         // InvSee Summary: after /invsee the list counts totems, crystals and gapples in their inventory.
         context.runOnClient(client -> {
            com.astra.InvSee.onCommand("invsee xyzoom");
            net.minecraft.world.entity.player.Inventory inv = client.player.getInventory();
            net.minecraft.world.SimpleContainer box = new net.minecraft.world.SimpleContainer(54);
            for (int i = 0; i < 11; i++) {
               box.setItem(i, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
            }

            box.setItem(20, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.END_CRYSTAL, 12));
            box.setItem(30, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE, 16));
            // Netherite armor in the summary: icons with the durability left (82 / 61 / 94 / 27 %).
            com.astra.Effects.invseeItems = "minecraft:totem_of_undying,minecraft:end_crystal,minecraft:enchanted_golden_apple,minecraft:netherite_helmet,minecraft:netherite_chestplate,minecraft:netherite_leggings,minecraft:netherite_boots";
            net.minecraft.world.item.Item[] armorItems = {net.minecraft.world.item.Items.NETHERITE_HELMET, net.minecraft.world.item.Items.NETHERITE_CHESTPLATE, net.minecraft.world.item.Items.NETHERITE_LEGGINGS, net.minecraft.world.item.Items.NETHERITE_BOOTS};
            float[] armorLeft = {0.82F, 0.61F, 0.94F, 0.27F};
            for (int a = 0; a < 4; a++) {
               net.minecraft.world.item.ItemStack piece = new net.minecraft.world.item.ItemStack(armorItems[a]);
               piece.setDamageValue(Math.round(piece.getMaxDamage() * (1.0F - armorLeft[a])));
               box.setItem(45 + a, piece);
            }
            net.minecraft.world.inventory.ChestMenu menu = net.minecraft.world.inventory.ChestMenu.sixRows(99, inv, box);
            java.util.Map<net.minecraft.world.item.Item, Integer> n = com.astra.InvSee.count(menu, com.astra.InvSee.items());
            if (n.get(net.minecraft.world.item.Items.TOTEM_OF_UNDYING) != 11 || n.get(net.minecraft.world.item.Items.END_CRYSTAL) != 12) {
               throw new AssertionError("invsee count: " + n);
            }

            client.setScreen(new net.minecraft.client.gui.screens.inventory.ContainerScreen(menu, inv, net.minecraft.network.chat.Component.literal("xyzoom")));
            // Player Totem Counter: the line above the nametag.
            com.astra.Effects.totemScout = true;
            com.astra.InvSee.setForTest(client.player.getGameProfile().name(), 11);
            net.minecraft.network.chat.Component line = com.astra.InvSee.nametagLine(client.player);
            // Excluded players are never looked up and show nothing.
            String me = client.player.getGameProfile().name();
            com.astra.Effects.totemScoutExclude = "Someone, " + me.toUpperCase();
            boolean hidden = com.astra.InvSee.excluded(me) && com.astra.InvSee.nametagLine(client.player) == null;
            com.astra.Effects.totemScoutExclude = "";
            com.astra.Effects.totemScout = false;
            if (line == null || !line.getString().contains("11")) {
               throw new AssertionError("totem line: " + line);
            }

            if (!hidden) {
               throw new AssertionError("excluded player still counted");
            }

            System.out.println("[astra-test] invsee summary + totem counter ok " + n);
            // Menu GUI scale: any menu but inventories / chat gets its own scale.
            if (com.astra.GuiScales.modeFor(client) != com.astra.GuiScales.Mode.INVENTORY) {
               throw new AssertionError("a chest should use the inventory scale, not " + com.astra.GuiScales.modeFor(client));
            }
         });
         context.waitTicks(6);
         context.takeScreenshot("astra-invsee-summary");
         context.runOnClient(client -> {
            float helm = com.astra.InvSee.durabilityForTest(((net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)client.screen).getMenu(), net.minecraft.world.item.Items.NETHERITE_HELMET);
            if (Math.abs(helm - 0.82F) > 0.01F) {
               throw new AssertionError("invsee armor durability: " + helm);
            }

            com.astra.Effects.invseeItems = "minecraft:totem_of_undying,minecraft:end_crystal,minecraft:enchanted_golden_apple";
            System.out.println("[astra-test] invsee armor durability ok");
         });
         // Design › Pause menu: each background, and Disconnect swapped with a "Mods" button.
         for (int st = 0; st < com.astra.MenuTheme.PAUSE_STYLES.length; st++) {
            int style = st;
            context.runOnClient(client -> {
               com.astra.MenuTheme.pauseStyle = style;
               com.astra.Effects.pauseDisconnectUp = true;
               client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
            });
            context.waitTicks(5);
            context.takeScreenshot("astra-pause-style-" + style);
         }

         context.runOnClient(client -> {
            com.astra.MenuTheme.pauseStyle = 0;
            com.astra.Effects.pauseDisconnectUp = false;
         });
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.setScreen(() -> null);
         System.setProperty("astra.testFriend", "false");

         // Stun Slam Guard: says how far away the slam was.
         context.runOnClient(client -> {
            com.astra.Effects.maceGuard = true;
            client.player.getInventory().setItem(client.player.getInventory().getSelectedSlot(), new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MACE));
            var zombie = client.level.getEntities((net.minecraft.world.entity.Entity)null, client.player.getBoundingBox().inflate(10), e -> e.getType() == net.minecraft.world.entity.EntityType.ZOMBIE).stream().findFirst().orElse(null);
            if (zombie != null) {
               // Standing: no smash.
               client.player.fallDistance = 0.0;
               com.astra.MaceGuard.slamForTest(zombie);
               if (!com.astra.MaceGuard.lastMessage().startsWith("Too low")) {
                  throw new AssertionError("stun slam without falling: " + com.astra.MaceGuard.lastMessage());
               }

               client.player.fallDistance = 3.0;
               com.astra.MaceGuard.slamForTest(zombie);
               client.player.fallDistance = 0.0;
            }

            System.out.println("[astra-test] stun slam: " + com.astra.MaceGuard.lastMessage());
            if (zombie == null || !com.astra.MaceGuard.lastMessage().startsWith("Perfect") || !com.astra.MaceGuard.lastMessage().contains("blocks")) {
               throw new AssertionError("stun slam: " + com.astra.MaceGuard.lastMessage());
            }
         });
         context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
         context.waitTicks(3);
         context.takeScreenshot("astra-stun-slam-distance");
         context.runOnClient(client -> {
            com.astra.Effects.maceGuard = false;
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.runOnClient(client -> {
            com.astra.Effects.hitboxEye = true;
            com.astra.Effects.hitboxLook = true;
            com.astra.DebugKeys.run(com.astra.DebugKeys.ALL.get(1));
         });
         sp.getServer().runCommand("kill @e[type=zombie]");

         // The astra pack stays on top of your own packs (server packs would go above it).
         context.runOnClient(client -> {
            java.util.List<String> sel = new java.util.ArrayList<>(client.getResourcePackRepository().getSelectedIds());
            if (sel.isEmpty() || !sel.get(sel.size() - 1).equals("file/astra")) {
               throw new AssertionError("astra pack is not on top of the user packs: " + sel);
            }
         });

         // VIP nametag colours in the tab list and in chat (only the name, not the rank around it).
         context.runOnClient(client -> {
            System.setProperty("astra.testVip", "true");
            Cosmetics.pick("nametag", 9701);
            java.util.UUID me = client.getUser().getProfileId();
            String name = client.getUser().getName();
            net.minecraft.network.chat.Component line = net.minecraft.network.chat.Component.literal("[Admin] " + name + ": hi");
            net.minecraft.network.chat.Component styled = com.astra.Extras.styleNameIn(line, me, name);
            if (styled == line || !styled.getString().equals(line.getString())) {
               throw new AssertionError("name not styled in the line: " + styled);
            }

            client.player.connection.sendChat("hello from astra");
            client.options.keyPlayerList.setDown(true);
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-tab-chat-nametag");
         context.runOnClient(client -> {
            client.options.keyPlayerList.setDown(false);
            System.setProperty("astra.testVip", "false");
            Cosmetics.pick("nametag", 0);
         });

         // Totem counter on the HUD (3 totems), first person.
         sp.getServer().runCommand("give @a totem_of_undying 3");
         context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
         context.waitTicks(5);
         context.takeScreenshot("astra-totem-counter");
         sp.getServer().runCommand("clear @a totem_of_undying");

         // New modules: time + weather, block overlay, keystrokes / ping / sprint, zoom.
         context.runOnClient(client -> {
            com.astra.Effects.timeChanger = true;
            com.astra.Effects.timeValue = 18000;
            com.astra.Effects.weatherChanger = true;
            com.astra.Effects.weatherMode = 2;
            com.astra.Effects.blockOverlay = true;
            com.astra.Effects.keystrokes = true;
            com.astra.Effects.pingDisplay = true;
            com.astra.Effects.sprintHud = true;
            com.astra.Effects.fullbright = true;
            client.player.setXRot(55.0F);
            client.options.keyUp.setDown(true);
         });
         context.waitTicks(20);
         context.takeScreenshot("astra-modules-midnight-thunder-overlay");
         context.runOnClient(client -> {
            client.options.keyUp.setDown(false);
            com.astra.Effects.timeChanger = false;
            com.astra.Effects.weatherChanger = false;
            com.astra.Effects.fullbright = false;
            client.player.setXRot(0.0F);
         });
         context.waitTicks(5);
         context.runOnClient(client -> com.astra.Effects.zoomFactor = 6.0F);
         context.runOnClient(client -> net.minecraft.client.KeyMapping.set(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(com.astra.compat.Keys.of(67)), true));
         context.waitTicks(10);
         context.runOnClient(client -> {
            float d = com.astra.Modules.fovDivisor(0.0F);
            System.out.println("[astra-test] zoom divisor while holding the key: " + d);
            if (d < 3.0F) {
               throw new AssertionError("zoom did not zoom: " + d);
            }
         });
         context.runOnClient(client -> {
            net.minecraft.client.KeyMapping.set(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(com.astra.compat.Keys.of(67)), false);
            com.astra.Effects.blockOverlay = false;
            com.astra.Effects.keystrokes = false;
            com.astra.Effects.pingDisplay = false;
            com.astra.Effects.sprintHud = false;
         });

         // Aurora modules, batch 2.
         sp.getServer().runCommand("item replace entity @a armor.head with diamond_helmet");
         sp.getServer().runCommand("item replace entity @a armor.chest with diamond_chestplate");
         sp.getServer().runCommand("give @a crossbow[charged_projectiles=[{id:\"minecraft:firework_rocket\",count:1}]]");
         context.runOnClient(client -> {
            com.astra.Effects.hideHelmet = true;
            com.astra.Effects.ambience = true;
            com.astra.Effects.grassColor = 0xB04AFF;
            com.astra.Modules.ambienceChanged();
            com.astra.Effects.crossbowTweaks = true;
            com.astra.Effects.antiAlt = true;
            com.astra.Effects.antiAltName = "Hidden";
            com.astra.Effects.antiAltSkin = "Notch";
            com.astra.MiniMeFeature.skinTexture("Notch");
            client.player.getInventory().setSelectedSlot(0);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(60);
         context.takeScreenshot("astra-mods2-hidehelmet-ambience-antialt");
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.getInventory().setSelectedSlot(0);
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-mods2-crossbow");
         // Pop chams ghost and a see-through stand-in player.
         context.runOnClient(client -> {
            com.astra.Effects.transparentPlayers = true;
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.OFF;
            com.astra.EffectPreview.start("kill");
            net.minecraft.world.phys.Vec3 p = client.player.position();
            com.astra.WorldFx.add("ghost", new net.minecraft.world.phys.Vec3(p.x + 2.0, p.y, p.z + 4.0), 1.6F, com.astra.Effects.popChamsColor, 1.8F, 180.0F);
         });
         context.waitTicks(6);
         context.takeScreenshot("astra-mods2-popchams-transparent");
         context.waitTicks(60);
         context.runOnClient(client -> {
            com.astra.EffectPreview.stop();
            com.astra.Effects.hideInventoryModel = true;
         });
         context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
         context.waitTicks(5);
         context.takeScreenshot("astra-mods2-inventory-hidden");
         context.setScreen(() -> null);
         context.runOnClient(client -> {
            com.astra.Effects.hideHelmet = false;
            com.astra.Effects.ambience = false;
            com.astra.Modules.ambienceChanged();
            com.astra.Effects.crossbowTweaks = false;
            com.astra.Effects.antiAlt = false;
            com.astra.Effects.transparentPlayers = false;
            com.astra.Effects.hideInventoryModel = false;
         });
         sp.getServer().runCommand("clear @a");

         // Aurora modules, batch 3: crosshair addons, GUI tweaks, hand chams, glowing players, nametags.
         sp.getServer().runCommand("give @a diamond_sword[damage=1200]");
         sp.getServer().runCommand("give @a ender_pearl 4");
         sp.getServer().runCommand("item replace entity @a weapon.offhand with totem_of_undying");
         sp.getServer().runCommand("effect give @a speed 120 1");
         sp.getServer().runCommand("effect give @a strength 45 0");
         context.runOnClient(client -> {
            com.astra.Effects.crosshairAddons = true;
            com.astra.Effects.guiDurability = true;
            com.astra.Effects.guiEffects = true;
            com.astra.Effects.handChams = true;
            com.astra.Effects.glowPlayers = true;
            com.astra.Effects.nametagPing = true;
            com.astra.Effects.killEffect = com.astra.Effects.KillEffect.OFF;
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setXRot(0.0F);
            client.player.getCooldowns().addCooldown(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENDER_PEARL), 200);
            com.astra.EffectPreview.start("kill");
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-mods3-hud-hands-glow");
         context.waitTicks(70);
         context.runOnClient(client -> {
            com.astra.EffectPreview.stop();
            com.astra.Effects.crosshairAddons = false;
            com.astra.Effects.guiDurability = false;
            com.astra.Effects.guiEffects = false;
            com.astra.Effects.handChams = false;
            com.astra.Effects.glowPlayers = false;
            com.astra.Effects.nametagPing = false;
         });
         sp.getServer().runCommand("clear @a");
         sp.getServer().runCommand("effect clear @a");

         // Chat: a mark on a line with your name or a mark word, [T] to translate; then a screenshot preview.
         context.runOnClient(client -> {
            com.astra.Effects.chatMarks = true;
            com.astra.Effects.chatMarkWords = "crystal";
            com.astra.Effects.chatTranslate = true;
            client.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("Steve: hey " + client.getUser().getName() + ", wanna fight?"));
            client.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("Alex: where is the crystal arena"));
            client.gui.getChat().addMessage(net.minecraft.network.chat.Component.literal("Bob: hola amigos, como estan"));
            com.astra.Effects.screenshotPreview = true;
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-chat-marks");
         context.runOnClient(client -> com.astra.ChatExtras.translateForTest("hola amigos, como estan"));
         context.waitTicks(40);
         context.takeScreenshot("astra-screenshot-preview");
         context.runOnClient(client -> {
            com.astra.Effects.screenshotPreview = false;
            com.astra.Effects.chatTranslate = false;
         });
         context.waitTicks(120);

         // "Nametag in F5": your own nametag over your head in third person.
         context.runOnClient(client -> {
            com.astra.Effects.ownNametag = true;
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-own-nametag-f5");
         // With a server rank in front of the name: the VIP colours go on the name only, the rank stays red.
         sp.getServer().runCommand("team add admin");
         sp.getServer().runCommand("team modify admin prefix {\"text\":\"[Admin] \",\"color\":\"red\"}");
         sp.getServer().runCommand("team join admin @a");
         context.runOnClient(client -> {
            System.setProperty("astra.testVip", "true");
            Cosmetics.pick("nametag", 9701);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-nametag-rank");
         sp.getServer().runCommand("team remove admin");
         context.runOnClient(client -> {
            System.setProperty("astra.testVip", "false");
            Cosmetics.pick("nametag", 0);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            com.astra.Effects.ownNametag = false;
         });

         // HD capes from behind.
         context.runOnClient(client -> {
            Cosmetics.pick("mini", 0);
            Cosmetics.pick("cape", 9082);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(30);
         context.takeScreenshot("astra-cape-lightning");
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 9067);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(20);

         // Spotify card under the nametag + an animated nametag (own nametag forced on for the test).
         context.runOnClient(client -> {
            System.setProperty("astra.ownTag", "true");
            com.astra.Extras.testSong = new com.astra.Extras.Song("Blinding Lights", "The Weeknd", 83.0, 200.0, true);
            com.astra.Extras.setTagAnim("pulse");
            // Tags between the song and the name.
            com.astra.Tags.setMineForTest("Beta", "Bug Hunter");
            Cosmetics.pick("mini", 0);
         });
         context.waitTicks(80);
         context.takeScreenshot("astra-song-panel");
         context.waitTicks(7);
         context.takeScreenshot("astra-song-panel-pulse");
         context.runOnClient(client -> {
            System.setProperty("astra.ownTag", "false");
            com.astra.Tags.setMineForTest();
            com.astra.Extras.testSong = null;
            com.astra.Extras.setTagAnim("none");
         });

         // Glint: faster + half strength, and in first person on the hand.
         context.runOnClient(client -> {
            Cosmetics.pick("overlay", 9601);
            com.astra.Extras.setOverlay(3.0F, 50);
         });
         context.waitTicks(20);
         context.takeScreenshot("astra-overlay-glint-tuned");
         context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
         context.waitTicks(20);
         context.takeScreenshot("astra-overlay-hand-firstperson");
         // Creeper Lightning on the hand: the hand stays solid, the effect lies over it.
         context.runOnClient(client -> {
            Cosmetics.pick("overlay", 9602);
            com.astra.Extras.setOverlay(1.0F, 100);
         });
         context.waitTicks(20);
         context.takeScreenshot("astra-overlay-lightning-hand");
         context.runOnClient(client -> Cosmetics.pick("overlay", 9601));
         context.setScreen(() -> new com.astra.gui.CosmeticSettingsScreen(null, "overlay"));
         context.waitTicks(5);
         context.takeScreenshot("astra-overlay-settings");
         context.setScreen(() -> new com.astra.gui.CosmeticSettingsScreen(null, "nametag"));
         context.waitTicks(5);
         context.takeScreenshot("astra-nametag-anims");
         context.setScreen(() -> null);
         context.runOnClient(client -> {
            Cosmetics.pick("overlay", 0);
            com.astra.Extras.setOverlay(1.0F, 100);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.runOnClient(client -> {
            Cosmetics.pick("mini", 0);
            com.astra.Extras.setMiniSkin("");
         });

         // New emotes.
         for (String em : new String[]{"shrug", "pray", "payrespects", "chill", "hug", "storytime"}) {
            context.runOnClient(client -> com.astra.Emotes.play(com.astra.Emotes.byId(em)));
            context.waitTicks(em.equals("pray") || em.equals("chill") ? 40 : 22);
            context.takeScreenshot("astra-emote-" + em);
         }

         context.runOnClient(client -> com.astra.Emotes.stop());
         context.waitTicks(30);

         // An emote, seen from the front.
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            com.astra.Emotes.play(com.astra.Emotes.byId("hug"));
         });
         context.waitTicks(12);
         context.takeScreenshot("astra-emote-hug");
         context.waitTicks(30);
         context.takeScreenshot("astra-emote-hug-2");
         context.runOnClient(client -> com.astra.Emotes.play(com.astra.Emotes.byId("squadkick")));
         context.waitTicks(15);
         context.takeScreenshot("astra-emote-squadkick");
         context.runOnClient(client -> com.astra.Emotes.play(com.astra.Emotes.byId("clubpenguin")));
         context.waitTicks(15);
         context.takeScreenshot("astra-emote-twerk");
         // The same from the side, to see the bent knees, elbows and waist.
         for (String side : new String[]{"clubpenguin", "squadkick", "floss"}) {
            context.runOnClient(client -> com.astra.Emotes.play(com.astra.Emotes.byId(side)));
            context.waitTicks(side.equals("floss") ? 8 : 12);
            context.runOnClient(client -> {
               var pl = client.player;
               float yaw = pl.getYRot() + 90.0F;
               pl.yBodyRot = yaw;
               pl.yBodyRotO = yaw;
               pl.yHeadRot = yaw;
               pl.yHeadRotO = yaw;
            });
            context.takeScreenshot("astra-emote-side-" + side);
         }

         context.runOnClient(client -> com.astra.Emotes.stop());
         context.runOnClient(client -> com.astra.Emotes.play(com.astra.Emotes.byId("floss")));
         context.waitTicks(15);
         context.takeScreenshot("astra-emote-griddy");
         context.runOnClient(client -> com.astra.Emotes.stop());
         context.waitTicks(90);
         context.setScreen(() -> new com.astra.gui.EmoteScreen(0));
         context.waitTicks(5);
         context.takeScreenshot("astra-emote-wheel");
         // More emotes than fit: the wheel flips to page 2 with the mouse wheel.
         context.runOnClient(client -> {
            System.out.println("[astra-test] emote pages: " + com.astra.Emotes.usedPages());
            client.screen.mouseScrolled(client.screen.width / 2.0, client.screen.height / 2.0, 0.0, -1.0);
         });
         context.waitTicks(3);
         context.takeScreenshot("astra-emote-wheel-page2");
         // The newer emotes, from the front.
         context.setScreen(() -> null);
         for (String em : new String[]{"headbang", "floss", "orangejustice", "kazotsky", "narutorun", "deepbow", "zombie", "robot", "takethel", "tpose"}) {
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               com.astra.Emotes.play(com.astra.Emotes.byId(em));
            });
            context.waitTicks(22);
            context.takeScreenshot("astra-emote2-" + em);
            context.runOnClient(client -> com.astra.Emotes.stop());
            context.waitTicks(4);
         }
         // Body-changing emotes and the new dances, with a sword in the hand (it's put away while emoting).
         context.runOnClient(client -> client.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD)));
         for (String em : new String[]{"golem", "minime", "melt", "noodle", "helicopter", "zen", "chicken", "airguitar"}) {
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
               com.astra.Emotes.play(com.astra.Emotes.byId(em));
            });
            context.waitTicks(em.equals("melt") ? 60 : em.equals("helicopter") || em.equals("zen") ? 80 : 30);
            context.takeScreenshot("astra-emote3-" + em);
            context.runOnClient(client -> com.astra.Emotes.stop());
            context.waitTicks(4);
         }
         // Sitting: three postures in turn (8 s each), from the side.
         context.runOnClient(client -> com.astra.Emotes.play(com.astra.Emotes.byId("chill")));
         for (int k = 0; k < 3; k++) {
            context.waitTicks(k == 0 ? 50 : 160);
            context.runOnClient(client -> {
               var pl = client.player;
               float yaw = pl.getYRot() + 60.0F;
               pl.yBodyRot = yaw;
               pl.yBodyRotO = yaw;
               pl.yHeadRot = yaw;
               pl.yHeadRotO = yaw;
            });
            context.takeScreenshot("astra-emote-sit-" + k);
         }
         context.runOnClient(client -> com.astra.Emotes.stop());
         context.runOnClient(client -> client.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY));
         context.waitTicks(4);
         context.setScreen(() -> null);

         // Your own sounds: the totem one ends up in astra's pack, replacing item.totem.use.
         context.runOnClient(client -> {
            try (java.io.InputStream in = CosmeticsGameTest.class.getResourceAsStream("/astra-test/sound.ogg")) {
               java.nio.file.Path ogg = java.nio.file.Files.createTempFile("astra-sound", ".ogg");
               java.nio.file.Files.write(ogg, in.readAllBytes());
               String err = com.astra.CustomSounds.set("totem", ogg);
               String err2 = com.astra.CustomSounds.set("emote_griddy", ogg);
               if (err != null || err2 != null) {
                  throw new AssertionError("custom sound: " + err + " / " + err2);
               }
            } catch (java.io.IOException e) {
               throw new RuntimeException(e);
            }
         });
         context.waitTicks(200);
         context.runOnClient(client -> {
            java.nio.file.Path pack = client.getResourcePackDirectory().resolve("astra");
            if (!java.nio.file.Files.isRegularFile(pack.resolve("assets/minecraft/sounds.json"))
               || !java.nio.file.Files.isRegularFile(pack.resolve("assets/astra/sounds/custom/emote_griddy.ogg"))) {
               throw new AssertionError("custom sounds didn't reach the pack");
            }

            com.astra.Emotes.play(com.astra.Emotes.byId("floss"));
         });
         context.waitTicks(30);
         context.runOnClient(client -> {
            com.astra.Emotes.stop();
            com.astra.CustomSounds.remove("totem");
            com.astra.CustomSounds.remove("emote_griddy");
         });
         context.waitTicks(100);

         // Debug keys: Z does what F3+G does (chunk borders).
         context.runOnClient(client -> {
            com.astra.DebugKeys.Action borders = com.astra.DebugKeys.ALL.stream().filter(x -> x.id().equals("chunk_borders")).findFirst().orElseThrow();
            com.astra.DebugKeys.bind(borders, 90);
            if (!com.astra.DebugKeys.run(borders)) {
               throw new AssertionError("debug key didn't run F3+G");
            }

            com.astra.DebugKeys.run(borders);
            com.astra.DebugKeys.bind(borders, -1);
         });

         // Without the friend role the Fight Presets tab is hidden (falls back to PvP).
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(3);
         context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.FIGHT_PRESETS));
         context.waitTicks(5);
         context.takeScreenshot("astra-no-friend-role");
         context.runOnClient(client -> System.setProperty("astra.testFriend", "true"));
         for (com.astra.Group g : new com.astra.Group[]{com.astra.Group.FIGHT_PRESETS, com.astra.Group.TOTEMS, com.astra.Group.GLINT}) {
            context.setScreen(() -> new AstraScreen(null));
            context.waitTicks(3);
            context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(g));
            context.waitTicks(5);
            context.takeScreenshot("astra-" + g.name().toLowerCase());
            if (g == com.astra.Group.GLINT) {
               long t0 = System.currentTimeMillis();
               context.waitTicks(60);
               System.out.println("astra glint test: " + (System.currentTimeMillis() - t0) + " ms between shots");
               context.takeScreenshot("astra-glint-moved");
            }
         }

         // Module search: "totem" lists the totem tabs and settings.
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(3);
         context.runOnClient(client -> ((AstraScreen)client.screen).searchForTest("totem"));
         context.waitTicks(5);
         context.takeScreenshot("astra-search");
         // Pressing reset three times: still one toast.
         context.runOnClient(client -> {
            com.astra.CombatTracker.resetPops();
            com.astra.CombatTracker.resetPops();
            com.astra.CombatTracker.resetPops();
         });
         context.setScreen(() -> null);
         context.waitTicks(10);
         context.takeScreenshot("astra-pop-reset-toast");

         // A sky from a pack: a made-up OptiFine sky (3x2 picture, each face its own colour + name).
         context.runOnClient(client -> {
            try {
               java.nio.file.Path pack = client.getResourcePackDirectory().resolve("astra-test-sky");
               java.nio.file.Path dir = pack.resolve("assets/minecraft/optifine/sky/world0");
               java.nio.file.Files.createDirectories(dir);
               java.nio.file.Files.writeString(pack.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":75,\"description\":\"test sky\"}}");
               java.nio.file.Files.writeString(dir.resolve("sky1.properties"), "source=./sky1.png\nblend=replace\nrotate=false\n");
               java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(384, 256, java.awt.image.BufferedImage.TYPE_INT_ARGB);
               java.awt.Graphics2D g = img.createGraphics();
               String[] names = {"BOTTOM", "TOP", "SOUTH", "WEST", "NORTH", "EAST"};
               int[] colors = {0xFF803030, 0xFF3050C0, 0xFF30A040, 0xFFC0B030, 0xFFB040B0, 0xFF30B0B0};
               for (int i = 0; i < 6; i++) {
                  int x = i % 3 * 128;
                  int y = i / 3 * 128;
                  g.setColor(new java.awt.Color(colors[i], true));
                  g.fillRect(x, y, 128, 128);
                  g.setColor(java.awt.Color.WHITE);
                  g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 22));
                  g.drawString(names[i], x + 14, y + 40);
                  g.drawString("up", x + 50, y + 18);
               }

               g.dispose();
               javax.imageio.ImageIO.write(img, "png", dir.resolve("sky1.png").toFile());
            } catch (java.io.IOException e) {
               throw new RuntimeException(e);
            }

            com.astra.PackSky.rescan();
            com.astra.PackSky.skies();
         });
         context.waitTicks(60);
         context.runOnClient(client -> {
            java.util.List<com.astra.PackSky.Sky> skies = com.astra.PackSky.skies();
            com.astra.PackSky.Sky test = skies == null ? null : skies.stream().filter(x -> x.name().equals("astra-test-sky")).findFirst().orElse(null);
            if (test == null) {
               throw new AssertionError("test sky pack not found: " + skies);
            }

            com.astra.PackSky.select(test.key());
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setYRot(180.0F);
            client.player.setXRot(-10.0F);
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-packsky-north");
         context.runOnClient(client -> client.player.setXRot(-80.0F));
         context.waitTicks(5);
         context.takeScreenshot("astra-packsky-up");
         // The real EvantiiSky pack (FabricSkyboxes), if it's on this PC: noon and night.
         java.nio.file.Path evantii = java.nio.file.Path.of(System.getProperty("user.home"), "AppData", "Roaming", "ModrinthApp", "profiles", "1111111111", "resourcepacks", "EvantiiSky (private).zip");
         if (java.nio.file.Files.isRegularFile(evantii)) {
            context.runOnClient(client -> {
               try {
                  java.nio.file.Files.copy(evantii, client.getResourcePackDirectory().resolve("EvantiiSky (private).zip"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
               } catch (java.io.IOException e) {
                  throw new RuntimeException(e);
               }

               com.astra.PackSky.rescan();
               com.astra.PackSky.skies();
            });
            context.waitTicks(80);
            context.runOnClient(client -> {
               var sky = com.astra.PackSky.skies().stream().filter(x -> x.name().startsWith("EvantiiSky")).findFirst().orElseThrow();
               System.out.println("[astra-test] evantii sky: " + sky.format() + " " + sky.files());
               com.astra.PackSky.select(sky.key());
               client.player.setXRot(-25.0F);
            });
            for (String[] when : new String[][]{{"6000", "noon"}, {"18000", "night"}}) {
               sp.getServer().runCommand("time set " + when[0]);
               context.waitTicks(40);
               context.takeScreenshot("astra-evantii-" + when[1]);
            }

            sp.getServer().runCommand("time set noon");
         }

         // Cape cards: each stand-in shows its cape (new players show no skin parts) and wears the card's, not yours.
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 9075);
            for (Cosmetics.Cosmetic c : Cosmetics.ofKind("cape")) {
               if (c.id() == 9075 || Cosmetics.capeTexture(c) == null) {
                  continue;
               }

               var stand = Cosmetics.standIn(c);
               if (!stand.isModelPartShown(net.minecraft.world.entity.player.PlayerModelPart.CAPE)) {
                  throw new AssertionError("cape card stand-in hides its cape");
               }

               var cape = stand.getSkin().cape();
               if (cape == null || !cape.texturePath().equals(Cosmetics.capeTexture(c))) {
                  throw new AssertionError("cape card " + c.id() + " shows " + cape + " instead of " + Cosmetics.capeTexture(c));
               }
            }

            System.out.println("[astra-test] cape cards ok");
         });
         // The capes page while you wear 9075: every card should show its own cape (also next to WaveyCapes,
         // capes and clientsidecosmetics when ASTRA_EXTRA_MODS brings them in).
         context.runOnClient(client -> {
            try {
               java.lang.reflect.Field d = com.astra.Shop.class.getDeclaredField("DISABLED");
               d.setAccessible(true);
               ((java.util.Set<?>)d.get(null)).clear();
            } catch (ReflectiveOperationException e) {
               throw new RuntimeException(e);
            }
         });
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         openTab(context, "COSMETICS");
         context.runOnClient(client -> {
            try {
               java.lang.reflect.Field f = AstraScreen.class.getDeclaredField("group");
               f.setAccessible(true);
               f.set(client.screen, com.astra.Group.COSMETIC_CAPES);
               client.screen.init(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
            } catch (ReflectiveOperationException e) {
               throw new RuntimeException(e);
            }
         });
         context.waitTicks(30);
         context.takeScreenshot("astra-cape-cards-wearing-9075");
         context.setScreen(() -> null);
         context.runOnClient(client -> Cosmetics.pick("cape", 0));

         // Shields › Block anim off: blocking keeps the normal shield model in first person.
         context.runOnClient(client -> {
            client.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setXRot(0.0F);
         });
         context.getInput().holdKey(o -> o.keyUse);
         context.waitTicks(10);
         context.takeScreenshot("astra-shield-block-anim");
         context.runOnClient(client -> {
            var stack = client.player.getMainHandItem();
            var cond = new net.minecraft.client.renderer.item.properties.conditional.IsUsingItem();
            if (!cond.get(stack, client.level, client.player, 0, net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
               throw new AssertionError("shield isn't blocking in the test");
            }

            com.astra.Effects.noShieldAnimation = true;
            if (cond.get(stack, client.level, client.player, 0, net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND)) {
               throw new AssertionError("block pose still on with Block anim off");
            }
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-shield-no-block-anim");
         context.getInput().releaseKey(o -> o.keyUse);
         context.runOnClient(client -> {
            com.astra.Effects.noShieldAnimation = false;
            client.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            System.out.println("[astra-test] shield block anim ok");
         });

         // New modules: Client Side Trims, Sidekick, Armor HUD styles, Custom Totem Particle, Custom Fog, Minecraft-particle kill effect.
         context.runOnClient(client -> {
            var p = client.player;
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET));
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
            var legs = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_LEGGINGS);
            legs.setDamageValue(legs.getMaxDamage() * 19 / 20);
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, legs);
            p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_BOOTS));
            Effects.clientTrims = true;
            Effects.trimPattern[1] = "sentry";
            Effects.trimMaterial[1] = "gold";
            Effects.trimPattern[2] = "rib";
            Effects.trimMaterial[2] = "redstone";
            var st = (net.minecraft.client.renderer.entity.state.AvatarRenderState)client.getEntityRenderDispatcher().getRenderer(p).createRenderState(p, 1.0F);
            if (!st.chestEquipment.has(net.minecraft.core.component.DataComponents.TRIM) || p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).has(net.minecraft.core.component.DataComponents.TRIM)) {
               throw new AssertionError("client side trims: " + st.chestEquipment.get(net.minecraft.core.component.DataComponents.TRIM));
            }

            com.astra.Extras.setSidekick("fox");
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            p.setXRot(15.0F);
            Effects.armorHud = true;
            Effects.armorHudMode = 4;
            Effects.armorHudScale = 1.5;
         });
         context.waitTicks(20);
         context.runOnClient(client -> {
            if (com.astra.Sidekicks.countForTest() != 1) {
               throw new AssertionError("sidekick not walking: " + com.astra.Sidekicks.countForTest());
            }

            if (com.astra.Sidekicks.drawGapForTest() > 0.5) {
               throw new AssertionError("sidekick drawn far from where it is (shakes): " + com.astra.Sidekicks.drawGapForTest());
            }
         });
         context.takeScreenshot("astra-trims-sidekick-armorhud-hotbar");
         context.runOnClient(client -> {
            Effects.armorHudMode = 3;
            Effects.armorHudScale = 1.0;
         });
         context.waitTicks(2);
         context.takeScreenshot("astra-armorhud-bars");
         context.runOnClient(client -> Effects.armorHudMode = 5);
         context.waitTicks(2);
         context.takeScreenshot("astra-armorhud-simple");
         context.runOnClient(client -> {
            Effects.customTotem = true;
            Effects.totemStyle = 1;
            Effects.totemModel = 1;
            Effects.customFog = true;
            Effects.fogOn[0] = true;
            Effects.fogColor[0] = 0xFF8A3C;
            Effects.fogDistance[0] = 0.15;
            client.particleEngine.createTrackingEmitter(client.player, net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, 30);
            //#if MC >= 26.3
            //$$ client.player.displayItemActivation(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
            //#else
            client.gameRenderer.displayItemActivation(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING));
            //#endif
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-custom-totem-fog");
         context.runOnClient(client -> {
            Effects.vanillaFx = true;
            com.astra.KillEffects.play(client.level, Effects.KillEffect.FLAME_CROWN, client.player.position().add(2, 0, 0), 1.8);
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-kill-minecraft-particles");
         Package136Test.run(context, sp);
         Package137Test.run(context);
         Package138Test.run(context);
         Package139Test.run(context);
         Package140Test.run(context, sp);
         Package141Test.run(context);
         Package142Test.run(context, sp);
         Package143Test.run(context, sp);
         Package144Test.run(context, sp);
         Package146Test.run(context, sp);
         Package147Test.run(context, sp);
         Package148Test.run(context, sp);
         Package149Test.run(context, sp);
         Package150Test.run(context, sp);
         Package151Test.run(context, sp);
         Package152Test.run(context, sp);
         Package154Test.run(context, sp);
         Package155Test.run(context, sp);
         Package156Test.run(context, sp);
         context.runOnClient(client -> {
            Effects.vanillaFx = false;
            Effects.customTotem = false;
            Effects.customFog = false;
            Effects.fogOn[0] = false;
            Effects.clientTrims = false;
            Effects.armorHud = false;
            Effects.armorHudMode = 0;
            com.astra.Extras.setSidekick("");
            for (var slot : new net.minecraft.world.entity.EquipmentSlot[]{net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
               client.player.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
            }

            client.player.setXRot(0.0F);
            client.options.setCameraType(CameraType.FIRST_PERSON);
            System.out.println("[astra-test] new modules ok");
         });

         // Hitboxes on (F3+B) with nothing else open: what shows on the screen.
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            com.astra.DebugKeys.run(com.astra.DebugKeys.ALL.stream().filter(a -> a.id().equals("hitboxes")).findFirst().orElseThrow());
         });
         context.runOnClient(client -> {
            com.astra.Effects.fpsDisplay = true;
            com.astra.Effects.fpsCorner = 0;
         });
         context.waitTicks(10);
         context.runOnClient(client -> {
            // The FPS display stays with hitboxes on (only the open F3 screen hides it).
            if (client.debugEntries.isOverlayVisible() || !client.getDebugOverlay().showDebugScreen()) {
               throw new AssertionError("hitbox test: overlay " + client.debugEntries.isOverlayVisible() + ", debug " + client.getDebugOverlay().showDebugScreen());
            }
         });
         context.takeScreenshot("astra-hitboxes-on");
         context.runOnClient(client -> com.astra.Effects.fpsDisplay = false);
         context.runOnClient(client -> com.astra.DebugKeys.run(com.astra.DebugKeys.ALL.stream().filter(a -> a.id().equals("hitboxes")).findFirst().orElseThrow()));
         context.waitTicks(2);
         // Armor HUD settings page: the styles row.
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_ARMOR_HUD));
         context.waitTicks(5);
         context.takeScreenshot("astra-armorhud-settings");
         // Looks: all looks in a list on the left, the picked one open on the right.
         context.runOnClient(client -> {
            // Glass / Graphite (Lab) open a look as a full page by design; only the Classic menu has it on the right.
            if (!((AstraScreen)client.screen).goNavForTest("LOOKS") && !com.astra.gui.lab.Lab.on()) {
               throw new AssertionError("Looks: nothing open next to the list");
            }
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-looks-list");
         // Style search on the End Crystals page (also shows the "3D in hotbar" switch).
         context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.END_CRYSTALS));
         context.waitTicks(5);
         context.runOnClient(client -> {
            try {
               java.lang.reflect.Field q = AstraScreen.class.getDeclaredField("styleQuery");
               q.setAccessible(true);
               java.lang.reflect.Method list = AstraScreen.class.getDeclaredMethod("currentList");
               list.setAccessible(true);
               int all = ((java.util.List<?>)list.invoke(client.screen)).size();
               q.set(null, "aqua");
               int found = ((java.util.List<?>)list.invoke(client.screen)).size();
               System.out.println("[astra-test] style search: " + all + " styles, 'aqua' -> " + found);
               if (found >= all) {
                  throw new AssertionError("style search didn't filter: " + all + " -> " + found);
               }

               client.screen.init(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
            } catch (ReflectiveOperationException e) {
               throw new RuntimeException(e);
            }
         });
         context.waitTicks(5);
         context.takeScreenshot("astra-style-search");
         context.setScreen(() -> null);

         // Fast Items: dropped items face you, flat items without sides.
         context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setYRot(180.0F);
            client.player.setXRot(70.0F);
         });
         double[] drop = new double[3];
         context.runOnClient(client -> {
            drop[0] = client.player.getX();
            drop[1] = client.player.getY();
            drop[2] = client.player.getZ() - 2.5;
         });
         for (String[] it : new String[][]{{"-0.8", "diamond_sword"}, {"0", "potion"}, {"0.8", "stone"}}) {
            sp.getServer().runCommand("summon item " + (drop[0] + Double.parseDouble(it[0])) + " " + drop[1] + " " + drop[2] + " {Item:{id:\"minecraft:" + it[1] + "\",count:1},PickupDelay:32767,Age:-32768,NoGravity:1b}");
         }
         context.waitTicks(20);
         context.takeScreenshot("astra-fast-items-off");
         context.runOnClient(client -> Effects.fastItems = true);
         context.waitTicks(5);
         context.runOnClient(client -> {
            long items = client.level.getEntities((net.minecraft.world.entity.Entity)null, client.player.getBoundingBox().inflate(6), e -> e instanceof net.minecraft.world.entity.item.ItemEntity).size();
            if (items < 3) {
               throw new AssertionError("fast items: only " + items + " dropped items to look at");
            }
         });
         context.takeScreenshot("astra-fast-items-on");
         context.runOnClient(client -> {
            Effects.fastItems = false;
            client.player.setXRot(0.0F);
         });
         sp.getServer().runCommand("kill @e[type=item]");

         // A pack with sky settings but no pictures isn't listed; Astra's own Polar Lights sky is.
         context.runOnClient(client -> {
            try {
               java.nio.file.Path dir = client.getResourcePackDirectory().resolve("astra-empty-sky").resolve("assets/minecraft/optifine/sky/world0");
               java.nio.file.Files.createDirectories(dir);
               java.nio.file.Files.writeString(dir.getParent().getParent().getParent().getParent().getParent().resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":75,\"description\":\"\"}}");
               java.nio.file.Files.writeString(dir.resolve("sky1.properties"), "source=./missing.png\n");
            } catch (java.io.IOException e) {
               throw new RuntimeException(e);
            }

            com.astra.PackSky.rescan();
            com.astra.PackSky.skies();
         });
         context.waitTicks(80);
         context.runOnClient(client -> {
            java.util.List<com.astra.PackSky.Sky> skies = com.astra.PackSky.skies();
            if (skies.stream().anyMatch(x -> x.name().contains("astra-empty-sky"))) {
               throw new AssertionError("pack without sky pictures is listed: " + skies);
            }

            var polar = skies.stream().filter(x -> x.name().equals("Polar Lights")).findFirst().orElseThrow(() -> new AssertionError("Polar Lights missing: " + skies));
            if (skies.get(0) != polar) {
               throw new AssertionError("Polar Lights isn't first: " + skies);
            }

            com.astra.PackSky.select(polar.key());
            client.player.setYRot(180.0F);
            client.player.setXRot(-20.0F);
         });
         sp.getServer().runCommand("time set 18000");
         context.waitTicks(40);
         context.takeScreenshot("astra-polar-lights");
         context.runOnClient(client -> client.player.setXRot(-85.0F));
         context.waitTicks(5);
         context.takeScreenshot("astra-polar-lights-up");
         sp.getServer().runCommand("time set noon");

         context.runOnClient(client -> {
            client.player.setXRot(0.0F);
            com.astra.PackSky.select(null);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });

         // Hit colour on a mob and its armour, plus the FPS display.
         context.runOnClient(client -> {
            com.astra.Effects.damageTint = true;
            com.astra.Effects.tintColor = 0x2060FF;
            com.astra.Effects.tintOpacity = 60;
            com.astra.Effects.tintTarget = com.astra.Effects.TintTarget.BOTH;
            com.astra.Effects.fpsDisplay = true;
            com.astra.Effects.fpsCorner = 1;
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.player.setXRot(15.0F);
         });
         sp.getServer().runCommand("execute at @p run summon zombie ^ ^ ^3 {NoAI:1b,Silent:1b,ArmorItems:[{id:\"diamond_boots\",count:1},{id:\"diamond_leggings\",count:1},{id:\"diamond_chestplate\",count:1},{id:\"diamond_helmet\",count:1}],equipment:{head:{id:\"diamond_helmet\",count:1},chest:{id:\"diamond_chestplate\",count:1},legs:{id:\"diamond_leggings\",count:1},feet:{id:\"diamond_boots\",count:1}}}");
         context.waitTicks(20);
         sp.getServer().runCommand("damage @e[type=cow,limit=1] 1 minecraft:generic");
         context.waitTicks(1);
         context.takeScreenshot("astra-hit-colour-armour");
         sp.getServer().runCommand("kill @e[type=zombie]");
         context.runOnClient(client -> {
            com.astra.Effects.damageTint = false;
            com.astra.Effects.fpsDisplay = false;
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            // How many golden apple looks the VIP scan finds in the real resourcepacks folder (sub-folders + switched-off packs too).
            java.nio.file.Path real = java.nio.file.Path.of(System.getProperty("user.home"), "AppData", "Roaming", "ModrinthApp", "profiles", "1111111111", "resourcepacks");
            if (java.nio.file.Files.isDirectory(real)) {
               long n = com.astra.ExternalPack.scan(real).stream().filter(p -> com.astra.Variant.PackVariant.of(p, com.astra.Category.GOLDEN_APPLE) != null).count();
               System.out.println("[astra-test] golden apple looks from resourcepacks: " + n);
            }
         });

         // Kill effects, played where a dead player would stand, seen from the side.
         context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
         for (Effects.KillEffect k : new Effects.KillEffect[]{Effects.KillEffect.CONFETTI, Effects.KillEffect.SOULS, Effects.KillEffect.VORTEX}) {
            context.runOnClient(client -> {
               Vec3 eye = new Vec3(client.player.getX(), client.player.getY() + 1.0, client.player.getZ());
               Vec3 at = eye.add(client.player.getLookAngle().scale(4.0)).subtract(0.0, 1.0, 0.0);
               KillEffects.play(client.level, k, new Vec3(at.x, client.player.getY(), at.z), 1.8);
            });
            context.waitTicks(6);
            context.takeScreenshot("astra-kill-" + k.name().toLowerCase());
            context.waitTicks(40);
         }

         // Spotify overlay on the HUD, read from the real Windows media session when Spotify runs.
         context.runOnClient(client -> {
            com.astra.SpotifyOverlay.load();
            com.astra.SpotifyOverlay.enabled = true;
            if (com.astra.SpotifyWatcher.parse("ARTIST=Rio Romeo\nTITLE=Nothing's New\nPOS=131\nEND=211\nPLAYING=True\n") == null) {
               throw new AssertionError("Spotify parser lost a normal track");
            }
         });
         context.waitTicks(140);
         context.takeScreenshot("astra-spotify-hud");
         context.runOnClient(client -> System.out.println("[astra-test] spotify track: " + com.astra.SpotifyWatcher.track()));

         // Every tab of the menu.
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         // The Aurora-style shell: every page, Modules also with a category.
         for (String[] nav : new String[][]{{"MODULES", "All"}, {"MODULES", "PvP"}, {"MODULES", "Visuals"}, {"LOOKS", null}, {"SETTINGS", null}, {"SOCIAL", null}, {"WARDROBE", null}, {"PROFILES", null}}) {
            context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest(nav[0], nav[1]));
            context.waitTicks(8);
            context.takeScreenshot("astra-nav-" + nav[0].toLowerCase() + (nav[1] == null ? "" : "-" + nav[1].toLowerCase()));
         }

         // Leave Confirm: the first click on Disconnect only arms it.
         context.setScreen(() -> new net.minecraft.client.gui.screens.PauseScreen(true));
         context.waitTicks(5);
         double[] leaveAt = context.computeOnClient(client -> {
            for (var b : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
               if (b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                  && (t.getKey().equals("menu.disconnect") || t.getKey().equals("menu.returnToMenu"))) {
                  double scale = client.getWindow().getGuiScale();
                  return new double[]{(b.getX() + b.getWidth() / 2.0) * scale, (b.getY() + b.getHeight() / 2.0) * scale};
               }
            }

            return null;
         });
         if (leaveAt != null) {
            context.getInput().setCursorPos(leaveAt[0], leaveAt[1]);
            context.getInput().pressMouse(0);
            context.waitTicks(3);
            context.takeScreenshot("astra-leave-confirm");
            boolean armed = context.computeOnClient(client -> com.astra.LeaveConfirm.armedForTest(client.screen) && client.level != null);
            System.out.println("[astra-test] leave confirm: armed and still in the world " + armed);
            if (!armed) {
               throw new AssertionError("Leave Confirm let the first click through");
            }
         }

         context.setScreen(() -> null);
         // Thin elytra with an Astra cape.
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 9075);
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().forEach(p -> {
            if (!(p instanceof com.astra.carpet.FakePlayer)) {
               p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
            }
         }));
         context.waitTicks(40);
         context.runOnClient(client -> System.out.println("[astra-test] elytra: chest " + client.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
            + ", cape texture " + client.player.getSkin().elytra()));
         context.takeScreenshot("astra-thin-elytra");
         context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
         context.waitTicks(5);
         context.takeScreenshot("astra-thin-elytra-front");
         context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
         sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().forEach(p -> p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY)));
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Mouse Tweaks"));
         context.waitTicks(8);
         context.takeScreenshot("astra-mouse-tweaks");

         // Settings › About › VIP rank › Check: asks the backend again and says what the account has.
         Boolean[] vipAnswer = new Boolean[1];
         context.runOnClient(client -> com.astra.Vip.refresh(ok -> vipAnswer[0] = ok));
         context.waitFor(client -> vipAnswer[0] != null, 400);
         context.runOnClient(client -> {
            System.out.println("[astra-test] vip check: answered " + vipAnswer[0] + ", " + com.astra.Vip.summary());
            ((AstraScreen)client.screen).showNavForTest("SETTINGS", null);
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-settings-vip-check");

         // Searching from the PvP tab finds modules of every tab, also by a setting inside them.
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", "PvP"));
         context.runOnClient(client -> ((AstraScreen)client.screen).shellSearchForTest("crosshair"));
         context.waitTicks(8);
         context.takeScreenshot("astra-search-all-crosshair");
         context.runOnClient(client -> ((AstraScreen)client.screen).shellSearchForTest("spotify"));
         context.waitTicks(8);
         context.takeScreenshot("astra-search-all-spotify");
         context.runOnClient(client -> ((AstraScreen)client.screen).shellSearchForTest(""));
         // The compact List layout with the Contrast style (Settings › Module layout / Menu style).
         for (String[] look : new String[][]{{"1", "4", "list-contrast"}, {"1", "0", "list-dark"}}) {
            context.runOnClient(client -> {
               com.astra.MenuTheme.layout = Integer.parseInt(look[0]);
               com.astra.MenuTheme.shellStyle = Integer.parseInt(look[1]);
               ((AstraScreen)client.screen).showNavForTest("MODULES", "All");
            });
            context.waitTicks(8);
            context.takeScreenshot("astra-layout-" + look[2]);
         }

         context.runOnClient(client -> {
            com.astra.MenuTheme.layout = 0;
            com.astra.MenuTheme.shellStyle = 0;
            ((AstraScreen)client.screen).showNavForTest("MODULES", "All");
         });
         context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.EFFECTS_COMBAT));
         context.waitTicks(8);
         context.takeScreenshot("astra-nav-module-detail");
         // A module card: its settings open in the drawer on the right, only its own rows.
         for (String mod : new String[]{"Totem Counter", "Hit Color", "Keystrokes"}) {
            context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest(mod));
            context.waitTicks(8);
            context.takeScreenshot("astra-drawer-" + mod.toLowerCase().replace(' ', '-'));
         }

         context.runOnClient(client -> System.out.println("[astra-test] profiles: " + ((AstraScreen)client.screen).profilesSelfTest("My Test")));
         context.waitTicks(5);
         context.takeScreenshot("astra-profiles");
         context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Zoom"));
         context.waitTicks(8);
         context.takeScreenshot("astra-drawer-zoom");
         context.runOnClient(client -> com.astra.KeybindSearch.queryForTest("zoom"));
         context.setScreen(() -> new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(null, net.minecraft.client.Minecraft.getInstance().options));
         context.waitTicks(8);
         context.takeScreenshot("astra-keybind-search");
         context.runOnClient(client -> com.astra.KeybindSearch.queryForTest(""));
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);

         // OLED menu style with a gold accent.
         context.runOnClient(client -> {
            com.astra.MenuTheme.shellStyle = 1;
            com.astra.MenuTheme.customAccent = 0xFFD25C;
            ((AstraScreen)client.screen).showNavForTest("MODULES", "All");
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-oled");
         context.runOnClient(client -> {
            com.astra.MenuTheme.shellStyle = 0;
            com.astra.MenuTheme.customAccent = -1;
         });
         context.setScreen(() -> new com.astra.gui.ChangelogScreen(null));
         context.waitTicks(5);
         context.takeScreenshot("astra-changelog");
         // HUD editor with keystrokes, FPS and the totem counter (number inside).
         context.runOnClient(client -> {
            com.astra.Effects.keystrokes = true;
            com.astra.Effects.fpsDisplay = true;
            com.astra.Effects.totemHud = true;
            com.astra.Effects.totemHudPos = 0;
            com.astra.Effects.totemHudNumber = 0;
         });
         // 12 totems: the number big and green over the totem (like the TotemCounter mod).
         context.setScreen(() -> null);
         context.runOnClient(client -> client.player.getInventory().setItem(8, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING, 12)));
         context.waitTicks(5);
         context.takeScreenshot("astra-totem-12");
         context.setScreen(() -> new com.astra.gui.HudEditorScreen(null));
         context.waitTicks(10);
         context.takeScreenshot("astra-hud-editor");
         context.runOnClient(client -> com.astra.Effects.keystrokesWasd = false);
         context.runOnClient(client -> com.astra.Effects.keystrokesSpace = false);
         context.runOnClient(client -> com.astra.Effects.keystrokesMouse = false);
         context.setScreen(() -> null);
         context.waitTicks(5);
         context.takeScreenshot("astra-hud-cps-only");
         context.runOnClient(client -> {
            com.astra.Effects.keystrokesWasd = true;
            com.astra.Effects.keystrokesSpace = true;
            com.astra.Effects.keystrokesMouse = true;
            com.astra.Effects.keystrokes = false;
         });
         // 1.3.0: armor HUD, a waypoint in front of you, the tour.
         context.runOnClient(client -> {
            com.astra.Effects.armorHud = true;
            com.astra.Effects.waypoints = true;
            client.player.setYRot(0.0F);
            client.player.setXRot(0.0F);
            com.astra.Waypoints.add("Base");
         });
         context.runOnClient(client -> client.player.setPos(client.player.getX(), client.player.getY(), client.player.getZ() - 12.0));
         context.waitTicks(10);
         context.takeScreenshot("astra-waypoint-armor-hud");
         context.setScreen(() -> new com.astra.gui.GetStartedScreen(null));
         context.waitTicks(5);
         context.takeScreenshot("astra-get-started");
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.MOD_AUTO_TEXT));
         context.waitTicks(8);
         context.takeScreenshot("astra-nav-auto-text");
         for (com.astra.Group g : new com.astra.Group[]{com.astra.Group.MOD_WAYPOINTS, com.astra.Group.MOD_ARMOR_HUD, com.astra.Group.MOD_GUI_TWEAKS, com.astra.Group.MOD_WATCH}) {
            context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(g));
            context.waitTicks(8);
            context.takeScreenshot("astra-page-" + g.name().toLowerCase());
         }

         context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.MOD_ANTI_ALT));
         context.waitTicks(8);
         context.takeScreenshot("astra-nav-anti-alt");
         context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.MOD_MUSIC));
         context.waitTicks(8);
         context.takeScreenshot("astra-nav-music");
         context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.MOD_RENDERS));
         context.waitTicks(8);
         context.takeScreenshot("astra-nav-renders");
         context.setScreen(() -> new com.astra.gui.ScreenshotsScreen(null));
         context.waitTicks(40);
         context.takeScreenshot("astra-screenshots-gallery");
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         // (The HugoSMP section is gone from Section; the Modules section instead.)
         for (String tab : new String[]{"PVP", "COSMETICS", "PIXEL", "EFFECTS", "THEME", "VIP", "SOUNDS", "PHOTO", "FRIENDS", "ACCOUNT", "DEBUG", "MODS"}) {
            openTab(context, tab);
            context.waitTicks(10);
            context.takeScreenshot("astra-tab-" + tab.toLowerCase());
         }

         for (com.astra.Group g : new com.astra.Group[]{com.astra.Group.CREATOR_CODE, com.astra.Group.SHIELDS, com.astra.Group.COSMETIC_HATS, com.astra.Group.COSMETIC_PETS, com.astra.Group.COSMETIC_AURAS, com.astra.Group.COSMETIC_CAPES, com.astra.Group.COSMETIC_WINGS, com.astra.Group.COSMETIC_OVERLAYS, com.astra.Group.COSMETIC_MINI, com.astra.Group.COSMETIC_AURAS, com.astra.Group.COSMETIC_TRAILS, com.astra.Group.EMOTES}) {
            openTab(context, "COSMETICS");
            context.runOnClient(client -> {
               try {
                  java.lang.reflect.Field f = AstraScreen.class.getDeclaredField("group");
                  f.setAccessible(true);
                  f.set(client.screen, g);
                  client.screen.init(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
               } catch (ReflectiveOperationException e) {
                  throw new RuntimeException(e);
               }
            });
            context.waitTicks(15);
            context.takeScreenshot("astra-cosmetics-" + g.name().toLowerCase());
         }

         openTab(context, "HUD");
         context.runOnClient(client -> {
            try {
               java.lang.reflect.Field g = AstraScreen.class.getDeclaredField("group");
               g.setAccessible(true);
               g.set(client.screen, com.astra.Group.SPOTIFY);
               client.screen.init(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
            } catch (ReflectiveOperationException e) {
               throw new RuntimeException(e);
            }
         });
         context.waitTicks(10);
         context.takeScreenshot("astra-tab-spotify");

         // CPU time to draw one frame of the capes page (it used to queue thousands of rectangles).
         openTab(context, "COSMETICS");
         context.waitTicks(10);
         double capes = benchMs(context);
         openTab(context, "PVP");
         context.waitTicks(10);
         double pvp = benchMs(context);
         System.out.printf("[astra-test] one menu frame: capes page %.2f ms, pvp page %.2f ms%n", capes, pvp);
         // No frame cap for the measurement (the idle test window would sit at 30 fps).
         context.runOnClient(client -> {
            client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
            client.options.framerateLimit().set(260);
            client.options.enableVsync().set(false);
         });
         context.setScreen(() -> null);
         fps(context, "no menu");
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         openTab(context, "PVP");
         fps(context, "menu crystals");
         profile(context, "pvp-crystals");
         for (String g : new String[]{"TOTEMS", "GLINT", "EFFECTS_COMBAT", "COSMETIC_CAPES"}) {
            context.runOnClient(client -> ((AstraScreen)client.screen).showGroupForTest(com.astra.Group.valueOf(g)));
            context.waitTicks(10);
            profile(context, g);
            fps(context, "menu " + g);
         }


         openTab(context, "PVP");
         context.waitTicks(10);
         if (capes > 8.0) {
            throw new AssertionError("The capes page takes " + capes + " ms a frame to draw");
         }

         // A second theme, the menu and the pause menu in it.
         context.runOnClient(client -> MenuTheme.set(MenuTheme.THEMES.get(1)));
         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         openTab(context, "COSMETICS");
         context.waitTicks(10);
         context.takeScreenshot("astra-theme-midnight");
         context.setScreen(() -> new PauseScreen(true));
         context.waitTicks(20);
         context.takeScreenshot("astra-pause-menu");
         context.runOnClient(client -> MenuTheme.set(MenuTheme.THEMES.get(0)));
         context.setScreen(() -> null);
      }

      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
   }

   static final int[] FRAMES = new int[1];
   private static boolean counting;

   /** Average frame time over 5 s of real rendering (GPU included). */
   private static void fps(ClientGameTestContext context, String label) {
      if (!counting) {
         counting = true;
         net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.END_MAIN.register(c -> FRAMES[0]++);
      }

      context.waitTicks(20);
      int[] start = new int[1];
      long[] t = new long[1];
      context.runOnClient(client -> {
         start[0] = FRAMES[0];
         t[0] = System.nanoTime();
      });
      context.waitTicks(100);
      context.runOnClient(client -> {
         int n = FRAMES[0] - start[0];
         double ms = (System.nanoTime() - t[0]) / 1.0E6 / Math.max(1, n);
         System.out.printf("[astra-fps] %s: %.2f ms/frame (%.0f fps)%n", label, ms, 1000.0 / ms);
      });
   }

   /** Samples the game thread while the open screen draws 300 frames; prints where the time goes. */
   private static void profile(ClientGameTestContext context, String label) {
      context.runOnClient(client -> {
         Thread game = Thread.currentThread();
         java.util.Map<String, Integer> own = new java.util.HashMap<>();
         java.util.Map<String, Integer> top = new java.util.HashMap<>();
         int[] samples = {0};
         java.util.concurrent.atomic.AtomicBoolean run = new java.util.concurrent.atomic.AtomicBoolean(true);
         Thread sampler = new Thread(() -> {
            while (run.get()) {
               StackTraceElement[] st = game.getStackTrace();
               samples[0]++;
               if (st.length > 0) {
                  top.merge(st[0].getClassName() + "." + st[0].getMethodName(), 1, Integer::sum);
               }

               for (StackTraceElement e : st) {
                  if (e.getClassName().startsWith("com.astra")) {
                     own.merge(e.getClassName() + "." + e.getMethodName() + ":" + e.getLineNumber(), 1, Integer::sum);
                     break;
                  }
               }

               try {
                  Thread.sleep(0, 300_000);
               } catch (InterruptedException ex) {
                  return;
               }
            }
         });
         sampler.start();
         long t0 = System.nanoTime();
         int runs = 300;
         for (int i = 0; i < runs; i++) {
            net.minecraft.client.gui.GuiGraphics ctx = new net.minecraft.client.gui.GuiGraphics(client, new net.minecraft.client.gui.render.state.GuiRenderState(), 200, 120);
            client.screen.render(ctx, 200, 120, 0.0F);
         }

         double ms = (System.nanoTime() - t0) / 1_000_000.0 / runs;
         run.set(false);
         StringBuilder sb = new StringBuilder(String.format("[astra-prof] %s: %.2f ms/frame, %d samples%n", label, ms, samples[0]));
         own.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(12)
            .forEach(e -> sb.append(String.format("   astra %5.1f%% %s%n", e.getValue() * 100.0 / samples[0], e.getKey())));
         top.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(6)
            .forEach(e -> sb.append(String.format("   top  %5.1f%% %s%n", e.getValue() * 100.0 / samples[0], e.getKey())));
         System.out.print(sb);
      });
   }

   private static double benchMs(ClientGameTestContext context) {
      return context.computeOnClient(client -> {
         int runs = 200;
         long t0 = System.nanoTime();
         for (int i = 0; i < runs; i++) {
            net.minecraft.client.gui.GuiGraphics ctx = new net.minecraft.client.gui.GuiGraphics(client, new net.minecraft.client.gui.render.state.GuiRenderState(), 200, 120);
            client.screen.render(ctx, 200, 120, 0.0F);
         }

         return (System.nanoTime() - t0) / 1_000_000.0 / runs;
      });
   }

   private static void openTab(ClientGameTestContext context, String name) {
      context.runOnClient(client -> {
         try {
            // Section is package-private, so go through reflection like a click on the tab would.
            Class<?> section = Class.forName("com.astra.gui.Section");
            Method open = AstraScreen.class.getDeclaredMethod("openSection", section);
            open.setAccessible(true);
            open.invoke(client.screen, Enum.valueOf((Class) section.asSubclass(Enum.class), name));
            client.screen.init(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
         } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
         }
      });
   }

   /** A made-up photo: a sunset gradient with a sun and stripes. */
   private static java.nio.file.Path testPhoto() {
      try {
            java.nio.file.Path photo = java.nio.file.Files.createTempFile("astra-photo", ".png");
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(320, 200, java.awt.image.BufferedImage.TYPE_INT_RGB);
            for (int py = 0; py < 200; py++) {
               for (int px = 0; px < 320; px++) {
                  int r = 255 - py / 2;
                  int g = 80 + py / 3;
                  int b = 120 + py / 2;
                  if (Math.hypot(px - 160, py - 120) < 40) {
                     r = 255;
                     g = 220;
                     b = 60;
                  } else if ((px / 20) % 2 == 0 && py > 150) {
                     r = 40;
                     g = 30;
                     b = 60;
                  }

                  img.setRGB(px, py, r << 16 | g << 8 | b);
               }
            }

            javax.imageio.ImageIO.write(img, "png", photo.toFile());
         return photo;
      } catch (java.io.IOException e) {
         throw new RuntimeException(e);
      }
   }

   /** Positions of some buttons of the pause menu, printed as one line (gui pixels). */
   private static void pausePrint(ClientGameTestContext context, String tag) {
      context.runOnClient(client -> {
         StringBuilder sb = new StringBuilder("[astra-test] " + tag + ":");
         for (var b : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
            String t = b.getMessage().getString();
            if (t.startsWith("Options") || t.startsWith("Block Overlay") || t.startsWith("Disconnect") || t.startsWith("Save and Quit")) {
               sb.append(" [").append(t).append(' ').append(b.getX()).append(',').append(b.getY()).append(']');
            }
         }

         System.out.println(sb);
      });
   }

   /** Drags the button with this text with the (simulated) mouse by dx, dy gui pixels. */
   private static void pauseDragBy(ClientGameTestContext context, String text, int dx, int dy) {
      int[] p = new int[3];
      context.runOnClient(client -> {
         double sc = client.getWindow().getGuiScale();
         for (var b : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
            if (b.getMessage().getString().startsWith(text)) {
               p[0] = (int)((b.getX() + b.getWidth() / 2.0) * sc);
               p[1] = (int)((b.getY() + b.getHeight() / 2.0) * sc);
               p[2] = (int)sc;
            }
         }
      });
      context.getInput().setCursorPos(p[0], p[1]);
      context.waitTicks(2);
      context.getInput().holdMouse(org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT);
      context.waitTicks(2);
      context.getInput().setCursorPos(p[0] + dx * p[2], p[1] + dy * p[2]);
      context.waitTicks(3);
      context.getInput().releaseMouse(org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT);
      context.waitTicks(3);
   }

   /** Quick run (ASTRA_ONLY=pausedrag): real mouse drags in the escape menu (own button + vanilla), Done, close, open again. */
   private static void pauseDrag(ClientGameTestContext context) {
      com.astra.gui.PauseEditor.resetForTest();
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            com.astra.Effects.pauseDisconnectUp = true;
            com.astra.gui.PauseEditor.addForTest("Block Overlay", "settings", "Block Overlay");
         });
         context.waitTicks(10);
         pausePrint(context, "start");
         pauseDragBy(context, "Block Overlay", -80, -60);
         pauseDragBy(context, "Block Overlay", 20, -10);
         pauseDragBy(context, "Save and Quit", 0, 30);
         pausePrint(context, "dragged");
         context.takeScreenshot("astra-pausedrag-dragged");
         int[] done = new int[2];
         context.runOnClient(client -> {
            double sc = client.getWindow().getGuiScale();
            done[0] = (int)(30 * sc);
            done[1] = (int)((client.screen.height / 2 - 26 + 2 * 20 + 8) * sc);
         });
         context.getInput().setCursorPos(done[0], done[1]);
         context.waitTicks(2);
         context.getInput().pressMouse(org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT);
         context.waitTicks(4);
         context.waitTicks(25);
         pausePrint(context, "after Done");
         context.runOnClient(client -> client.setScreen(null));
         context.waitTicks(5);
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
         context.waitTicks(10);
         pausePrint(context, "reopened");
         context.takeScreenshot("astra-pausedrag-reopened");
         context.runOnClient(client -> {
            System.out.println("[astra-test] custom: " + com.astra.gui.PauseEditor.customLabelsForTest());
            com.astra.Effects.pauseDisconnectUp = false;
            com.astra.gui.PauseEditor.resetForTest();
            client.setScreen(null);
         });
      }

      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
   }

   /** Quick run (ASTRA_ONLY=dropguard): the module's page, Q on a locked and an unlocked item. */
   private static void dropGuardOnly(ClientGameTestContext context) {
      com.astra.Effects.dropGuard = true;
      com.astra.Effects.dropGuardItems.clear();
      com.astra.Effects.dropGuardItems.add("minecraft:totem_of_undying");
      com.astra.Effects.dropGuardItems.add("minecraft:golden_apple");
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         sp.getServer().runCommand("give @p minecraft:totem_of_undying 5");
         sp.getServer().runCommand("give @p minecraft:gold_ingot 5");
         context.waitTicks(10);
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
         context.waitTicks(5);
         context.takeScreenshot("astra-dropguard-inventory");
         context.runOnClient(client -> client.setScreen(null));
         context.waitTicks(3);
         com.astra.Effects.dropGuardIconHotbar = false;
         context.waitTicks(3);
         context.takeScreenshot("astra-dropguard-nohotbar");
         com.astra.Effects.dropGuardIconHotbar = true;
         context.runOnClient(client -> {
            // Q with the locked totem in the hand
            System.out.println("[astra-test] dropguard=" + com.astra.Effects.dropGuard + " items=" + com.astra.Effects.dropGuardItems + " hand=" + client.player.getMainHandItem());
            int before = client.player.getMainHandItem().getCount();
            boolean threw = client.player.drop(false);
            System.out.println("[astra-test] drop returned " + threw + " count " + before + " -> " + client.player.getMainHandItem().getCount());
            if (threw || client.player.getMainHandItem().getCount() != before) {
               throw new AssertionError("Q threw a locked totem");
            }

            int menu = client.player.containerMenu.containerId;
            client.gameMode.handleInventoryMouseClick(menu, 36, 0, net.minecraft.world.inventory.ClickType.THROW, client.player);
            // Q over the unlocked gold ingots (slot 41: the totems stack to 1 and fill 36-40) still works
            client.gameMode.handleInventoryMouseClick(menu, 41, 0, net.minecraft.world.inventory.ClickType.THROW, client.player);
         });
         context.waitTicks(10);
         context.runOnClient(client -> {
            int totems = client.player.containerMenu.slots.get(36).getItem().getCount();
            int gold = client.player.containerMenu.slots.get(41).getItem().getCount();
            if (totems != 1) {
               throw new AssertionError("a locked totem was thrown from the inventory: " + totems);
            }

            if (gold != 4) {
               throw new AssertionError("an unlocked item could not be thrown: " + gold);
            }

            // dragging the locked item out (a click outside the window) still drops it
            int menu = client.player.containerMenu.containerId;
            client.gameMode.handleInventoryMouseClick(menu, 36, 0, net.minecraft.world.inventory.ClickType.PICKUP, client.player);
            client.gameMode.handleInventoryMouseClick(menu, -999, 0, net.minecraft.world.inventory.ClickType.PICKUP, client.player);
         });
         context.waitTicks(10);
         context.runOnClient(client -> {
            if (!client.player.containerMenu.slots.get(36).getItem().isEmpty()) {
               throw new AssertionError("dragging a locked item out did not drop it");
            }
         });
         // Elytra Tweaks: an elytra can't go on an armor stand while the module is on (and can when it is off)
         sp.getServer().runCommand("execute at @p run summon minecraft:armor_stand ~ ~ ~2");
         sp.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:elytra");
         context.waitTicks(10);
         for (boolean on : new boolean[]{true, false}) {
            com.astra.Effects.elytraTweaks = on;
            context.runOnClient(client -> {
               var stand = client.level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, client.player.getBoundingBox().inflate(6)).get(0);
               var res = client.gameMode.interactAt(client.player, stand, new net.minecraft.world.phys.EntityHitResult(stand, stand.position().add(0, 1, 0)), net.minecraft.world.InteractionHand.MAIN_HAND);
               System.out.println("[astra-test] elytra tweaks=" + com.astra.Effects.elytraTweaks + " interactAt=" + res);
            });
            context.waitTicks(10);
            boolean wantOn = on;
            context.runOnClient(client -> {
               var stand = client.level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, client.player.getBoundingBox().inflate(6)).get(0);
               boolean has = stand.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.ELYTRA);
               System.out.println("[astra-test] stand has elytra=" + has);
               if (wantOn == has) {
                  throw new AssertionError("Elytra Tweaks " + (wantOn ? "on" : "off") + ": armor stand has elytra = " + has);
               }
            });
         }

         com.astra.Effects.elytraTweaks = false;
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(3);
         context.runOnClient(client -> {
            ((AstraScreen)client.screen).showNavForTest("MODULES", null);
            ((AstraScreen)client.screen).showModuleForTest("Drop Guard");
         });
         context.waitTicks(8);
         context.takeScreenshot("astra-dropguard-page");
         context.runOnClient(client -> {
            ((AstraScreen)client.screen).showNavForTest("LOOKS", null);
            ((AstraScreen)client.screen).showNavForTest("MODULES", null);
         });
         context.waitTicks(6);
         context.takeScreenshot("astra-dropguard-icons");
         context.runOnClient(client -> client.setScreen(null));
      }

      com.astra.Effects.dropGuard = false;
      com.astra.Effects.dropGuardItems.clear();
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
   }

   /** Quick run (ASTRA_ONLY=pause): the escape menu editor. */
   private static void pauseOnly(ClientGameTestContext context) {
      com.astra.gui.PauseEditor.resetForTest();
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         int[] home = new int[2];
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
         context.waitTicks(10);
         context.runOnClient(client -> {
            for (var b : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
               if (b.getMessage().getString().startsWith("Options")) {
                  home[0] = b.getX();
                  home[1] = b.getY();
               }
            }

            if (home[0] == 0 && home[1] == 0) {
               throw new AssertionError("no Options button in the pause menu");
            }
         });
         context.takeScreenshot("astra-pause-default");
         // + Add button > Totem Counter settings (the menu opens again in edit mode)
         context.runOnClient(client -> com.astra.gui.PauseEditor.addForTest("Totem Counter", "settings", "Totem Counter"));
         context.waitTicks(10);
         context.runOnClient(client -> {
            boolean has = false;
            for (var b : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
               has |= b.getMessage().getString().equals("Totem Counter");
            }

            if (!has || !com.astra.gui.PauseEditor.customLabelsForTest().contains("Totem Counter")) {
               throw new AssertionError("the button of your own is not in the pause menu");
            }
         });
         context.takeScreenshot("astra-pause-edit");
         // move Options (like a drag), then the menu opens again: it must sit where it was put
         context.runOnClient(client -> {
            if (!com.astra.gui.PauseEditor.moveForTest(client.screen, "menu.options", -60, 24)) {
               throw new AssertionError("Options button not found to move");
            }
         });
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
         context.waitTicks(10);
         context.runOnClient(client -> {
            boolean ok = false;
            for (var b : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
               if (b.getMessage().getString().startsWith("Options")) {
                  ok = b.getX() == home[0] - 60 && b.getY() == home[1] + 24;
               }
            }

            if (!ok) {
               throw new AssertionError("the moved Options button did not come back to where it was put");
            }

            // the screen set up a second time (Done, resize...) must not move the buttons again
            com.astra.gui.PauseEditor.init(client, (net.minecraft.client.gui.screens.PauseScreen)client.screen);
            for (var b : net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(client.screen)) {
               if (b.getMessage().getString().startsWith("Options") && (b.getX() != home[0] - 60 || b.getY() != home[1] + 24)) {
                  throw new AssertionError("a second init moved Options again: " + b.getX() + "," + b.getY());
               }
            }

            com.astra.gui.PauseEditor.editForTest(false);
         });
         context.takeScreenshot("astra-pause-moved");
         // the button of your own opens the Totem Counter settings
         context.runOnClient(client -> {
            if (!com.astra.gui.PauseEditor.pressForTest(client, (net.minecraft.client.gui.screens.PauseScreen)client.screen, "Totem Counter")) {
               throw new AssertionError("could not press the button of your own");
            }
         });
         context.waitTicks(8);
         context.runOnClient(client -> {
            if (!(client.screen instanceof AstraScreen)) {
               throw new AssertionError("the Totem Counter button did not open the Astra menu: " + client.screen);
            }
         });
         context.takeScreenshot("astra-pause-totem-settings");
         context.runOnClient(client -> {
            com.astra.gui.PauseEditor.resetForTest();
            client.setScreen(null);
         });
      }

      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
   }

   /** Quick run (ASTRA_ONLY=launch): the start-up animation at 0.5 s, 1.2 s, 2.4 s, 3.6 s and while fading out. */
   private static void launchOnly(ClientGameTestContext context) {
      for (double t : new double[]{0.5, 1.2, 2.4, 3.6, 4.7}) {
         context.setScreen(() -> new com.astra.gui.LaunchPreviewScreen(null, t));
         context.waitTicks(3);
         context.takeScreenshot("astra-launch-" + (int)(t * 10));
      }

      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
   }

   /** Quick run (ASTRA_ONLY=design): the Design page, its theme / setting pop-up pictures and the new GUI themes. */
   /** Moves the mouse onto the button with this translation key and waits for the hover to fade in. */
   private static void buttonsHover(ClientGameTestContext context, String key) {
      double[] at = context.computeOnClient(client -> {
         for (var e : client.screen.children()) {
            if (e instanceof net.minecraft.client.gui.components.AbstractWidget w
               && w.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals(key)) {
               double sx = (double)client.getWindow().getScreenWidth() / client.getWindow().getGuiScaledWidth();
               double sy = (double)client.getWindow().getScreenHeight() / client.getWindow().getGuiScaledHeight();
               return new double[]{(w.getX() + w.getWidth() / 2.0) * sx, (w.getY() + w.getHeight() / 2.0) * sy};
            }
         }

         return new double[]{0.0, 0.0};
      });
      System.out.println("[astra-test] buttons hover " + key + " at " + at[0] + "," + at[1]);
      context.getInput().setCursorPos(at[0], at[1]);
      context.waitTicks(10);
   }

   private static void menuLook(ClientGameTestContext context) {
      context.runOnClient(client -> {
         client.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
         com.astra.MenuTheme.navLayout = 0;
         com.astra.MenuTheme.layout = 0;
      });
      context.setScreen(() -> new AstraScreen(null));
      context.waitTicks(3);
      context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", null));
      context.waitTicks(30);
      context.takeScreenshot("astra-look-modules");
      context.getInput().setCursorPos(400, 300);
      context.waitTicks(40);
      context.takeScreenshot("astra-look-hover");
      context.runOnClient(client -> ((AstraScreen)client.screen).shellSearchForTest("totem"));
      context.waitTicks(10);
      context.takeScreenshot("astra-look-search");
      context.runOnClient(client -> ((AstraScreen)client.screen).shellSearchForTest(""));
      context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("LOOKS", null));
      context.waitTicks(30);
      context.takeScreenshot("astra-look-looks");
      context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("SETTINGS", null));
      context.waitTicks(30);
      context.takeScreenshot("astra-look-settings");
      context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("DESIGN", null));
      context.waitTicks(30);
      context.takeScreenshot("astra-look-design");
      context.runOnClient(client -> {
         client.options.guiScale().set(4);
         client.resizeDisplay();
         ((AstraScreen)client.screen).showNavForTest("MODULES", null);
      });
      context.waitTicks(30);
      context.takeScreenshot("astra-look-small");
      context.runOnClient(client -> {
         client.options.guiScale().set(0);
         client.resizeDisplay();
      });
      try (TestSingleplayerContext sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.waitTicks(20);
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(30);
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", null));
         context.waitTicks(30);
         context.takeScreenshot("astra-look-world");
      }
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
   }

   private static void designOnly(ClientGameTestContext context) {
      context.setScreen(() -> new AstraScreen(null));
      context.waitTicks(3);
      context.runOnClient(client -> {
         com.astra.MenuTheme.navLayout = 0;
         ((AstraScreen)client.screen).showNavForTest("DESIGN", null);
      });
      context.waitTicks(8);
      context.takeScreenshot("astra-nav-design");
      context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", null));
      context.waitTicks(8);
      context.takeScreenshot("astra-redesign-modules");
      context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Totem Counter"));
      context.waitTicks(8);
      context.takeScreenshot("astra-redesign-module-open");
      context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("LOOKS", null));
      context.waitTicks(4);
      context.runOnClient(client -> ((AstraScreen)client.screen).showModuleForTest("Style Combos"));
      context.waitTicks(8);
      context.takeScreenshot("astra-redesign-combos");
         // The pictures that show while the mouse is on a Design setting, one by one.
         for (String tip : new String[]{"palette:cyber", "Menu style", "Accent colour", "Pages", "Module layout", "Background", "Title background", "Themed buttons"}) {
            context.runOnClient(client -> AstraScreen.tipForTest(tip));
            context.waitTicks(3);
            context.takeScreenshot("astra-design-tip-" + tip.replace(' ', '-').replace(':', '-').toLowerCase());
         }

         context.runOnClient(client -> {
            AstraScreen.tipForTest(null);
            if (com.astra.MenuTheme.THEMES.size() < 18) {
               throw new AssertionError("menu themes: " + com.astra.MenuTheme.THEMES.size());
            }

            if (com.astra.GuiThemes.THEMES.size() < 10) {
               throw new AssertionError("gui themes: " + com.astra.GuiThemes.THEMES.size());
            }

            int grey = com.astra.GuiThemes.DARK_BLUE.op().applyAsInt(0xFFC6C6C6);
            int blue = grey & 0xFF;
            int red = grey >> 16 & 0xFF;
            if (blue <= red || blue > 120) {
               throw new AssertionError("Dark Blue GUI is not a dark blue: " + Integer.toHexString(grey));
            }
         });
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
   }

   /** Quick run (ASTRA_ONLY=menu): only the title screen and menu parts. */
   private static void menuOnly(ClientGameTestContext context) {
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      context.waitTicks(3);
      for (int sc = 0; sc <= 3; sc++) {
         int scene = sc;
         context.runOnClient(client -> com.astra.MenuTheme.titleScene = scene);
         System.out.printf("[astra-fps] title scene %d: %.3f ms/render%n", sc, benchMs(context));
      }
      context.runOnClient(client -> com.astra.MenuTheme.titleScene = 0);
      emoteMenu(context);
   }

   /** The emote page before joining a world: cards with still pictures, the big preview in your skin. */
   private static void emoteMenu(ClientGameTestContext context) {
      // The title screen's figure plays the menu preview: every new emote once, 3 s in.
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      for (String em : new String[]{"golem", "helicopter", "chill"}) {
         context.runOnClient(client -> com.astra.Emotes.setMenuPreview(com.astra.Emotes.byId(em)));
         context.waitTicks(em.equals("chill") ? 70 : 60);
         context.takeScreenshot("astra-title-emote-" + em);
      }
      context.runOnClient(client -> com.astra.Emotes.setMenuPreview(null));
      context.runOnClient(client -> {
         var m = new net.minecraft.client.model.player.PlayerModel(client.getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER), false);
         com.astra.Emotes.poseAt(m, com.astra.Emotes.byId("helicopter"), 4.0F);
         var a = m.rightArm;
         System.out.printf("[astra-test] heli arm x=%.2f y=%.2f z=%.2f rot=%.2f %.2f %.2f vis=%s scale=%.2f%n", a.x, a.y, a.z, a.xRot, a.yRot, a.zRot, a.visible, a.yScale);
      });
      context.setScreen(() -> new AstraScreen(null));
      context.waitTicks(3);
      context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.EMOTES));
      context.waitTicks(5);
      context.takeScreenshot("astra-emote-menu");
      // Wardrobe › Skin: the skins you've worn.
      context.runOnClient(client -> {
         com.astra.SkinHistory.record("http://textures.minecraft.net/texture/31f477eb1a7beee631c2ca64d06f8f68fa93a3386d04452ab27f43acdf1b60cb", false);
         com.astra.SkinHistory.record("http://textures.minecraft.net/texture/3b60a1f6d562f52aaebbf1434f1de147933a3affe0e764fa49ea057536623cd3", true);
         ((AstraScreen)client.screen).openGroup(com.astra.Group.SKIN);
      });
      context.waitTicks(60);
      context.takeScreenshot("astra-skin-history");
      // Profiles: My profiles / Community tabs (with a local backend that has profiles: the list must load).
      if (System.getenv("ASTRA_BACKEND") != null) {
         int n = context.computeOnClient(client -> {
            try {
               return com.astra.Community.list("top", "").get(10, java.util.concurrent.TimeUnit.SECONDS).size();
            } catch (Exception e) {
               throw new AssertionError("Community list failed: " + e);
            }
         });
         System.out.println("[astra-test] community profiles: " + n);
      }
      context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.CONFIGS));
      context.waitTicks(5);
      context.takeScreenshot("astra-profiles-tabs");
      context.runOnClient(client -> {
         ((AstraScreen)client.screen).showCommunityForTest(true);
      });
      context.waitTicks(40);
      context.takeScreenshot("astra-profiles-community");
      context.runOnClient(client -> ((AstraScreen)client.screen).showCommunityForTest(false));
      context.setScreen(() -> new com.astra.gui.ChangelogScreen(new net.minecraft.client.gui.screens.TitleScreen()));
      context.waitTicks(5);
      context.takeScreenshot("astra-changelog-winter");
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      context.waitTicks(3);
   }

   /** A made-up advent calendar: days 1-12 open (but 9), up to 17 can be opened. */
   /** ASTRA_ONLY=loadwings: launch screen moments (both menu looks), a pack reload mid-way, the Noir wings. */
   private static void loadWingsShots(ClientGameTestContext context) {
      int look = context.computeOnClient(client -> com.astra.MenuTheme.menuLook);
      context.runOnClient(client -> {
         com.astra.Effects.screenshotPreview = false;
         System.out.println("[astra-test] launch look ready=" + com.astra.LaunchLook.ready());
      });
      for (int lk : new int[]{0, 1}) {
         context.runOnClient(client -> com.astra.MenuTheme.menuLook = lk);
         for (double t : lk == 0 ? new double[]{0.15, 0.45, 0.9, 2.0, 3.6, 4.6} : new double[]{0.9, 2.0}) {
            context.setScreen(() -> new com.astra.gui.LaunchPreviewScreen(null, t));
            context.waitTicks(2);
            context.takeScreenshot("loadwings-launch-" + (lk == 0 ? "glass-" : "graphite-") + t);
         }
      }

      context.runOnClient(client -> com.astra.MenuTheme.menuLook = look);
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
      // a style reload from the start may still run quietly: the real pack reload comes after it
      context.waitFor(client -> client.getOverlay() == null && !com.astra.QuietReload.active(), 2400);
      context.waitTicks(10);
      context.runOnClient(client -> client.reloadResourcePacks());
      context.takeScreenshot("loadwings-reload-a");
      context.waitTicks(3);
      context.takeScreenshot("loadwings-reload-b");
      context.runOnClient(client -> System.out.println("[astra-test] overlay mid reload: " + client.getOverlay()));
      context.waitFor(client -> client.getOverlay() == null, 1200);
      context.takeScreenshot("loadwings-reload-after");

      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(30);
         for (int id : new int[]{9440, 9441, 9442}) {
            context.runOnClient(client -> {
               Cosmetics.pick("cape", 0);
               Cosmetics.pick("wings", id);
               client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            context.waitTicks(25);
            context.takeScreenshot("loadwings-" + id + "-back");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(15);
            context.takeScreenshot("loadwings-" + id + "-front");
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
               client.player.setYBodyRot(client.player.getYRot() - 80.0F);
               client.player.yBodyRotO = client.player.yBodyRot;
            });
            context.takeScreenshot("loadwings-" + id + "-side");
         }

         // with a cape and armour
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 9048);
            Cosmetics.pick("wings", 9442);
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET));
            client.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE));
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(25);
         context.takeScreenshot("loadwings-cape-armour-back");

         context.setScreen(() -> new AstraScreen(null));
         context.waitForScreen(AstraScreen.class);
         context.runOnClient(client -> {
            com.astra.gui.WardrobePageTest.tab("Wings");
            ((AstraScreen)client.screen).showNavForTest("WARDROBE", null);
         });
         context.waitTicks(30);
         context.takeScreenshot("loadwings-wardrobe");
         context.runOnClient(client -> {
            java.util.List<String> names = com.astra.gui.WardrobePageTest.names();
            System.out.println("[astra-test] wings tab: " + names);
            int n = names.indexOf("Obsidian Wings Noir");
            if (n >= 0) {
               System.out.println("[astra-test] clicked " + com.astra.gui.WardrobePageTest.click(n));
            }
         });
         context.waitTicks(30);
         context.takeScreenshot("loadwings-wardrobe-picked");
         context.runOnClient(client -> com.astra.gui.WardrobePageTest.scroll(2000));
         context.waitTicks(30);
         context.takeScreenshot("loadwings-wardrobe-noir-cards");
         context.setScreen(() -> null);
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 0);
            Cosmetics.pick("wings", 0);
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });
      }
   }

   private static void newPanelShots(ClientGameTestContext context) {
      context.runOnClient(client -> com.astra.Effects.screenshotPreview = false);
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(20);
         for (int[] size : new int[][]{{1280, 720}, {854, 480}}) {
            context.runOnClient(client -> {
               client.getWindow().setWindowed(size[0], size[1]);
               client.options.guiScale().set(0);
               client.resizeDisplay();
            });
            context.waitTicks(5);
            for (int look = 0; look < 3; look++) {
               int lk = look;
               for (String mode : new String[]{"", "host", "viewer"}) {
                  context.runOnClient(client -> {
                     com.astra.MenuTheme.menuLook = lk;
                     com.astra.WatchTogether.sessionForTest(mode.isEmpty() ? "" : "AB12CD", mode.equals("host"));
                     client.setScreen(new com.astra.gui.AstraScreen(null));
                     ((com.astra.gui.AstraScreen)client.screen).openGroup(com.astra.Group.MOD_WATCH);
                  });
                  context.waitTicks(15);
                  context.takeScreenshot("np-" + size[0] + "-" + look + "-watch" + (mode.isEmpty() ? "" : "-" + mode));
               }

               context.runOnClient(client -> com.astra.WatchTogether.sessionForTest("", false));
               if (size[0] == 1280) {
                  for (com.astra.Group g : new com.astra.Group[]{com.astra.Group.FRIENDS, com.astra.Group.GROUPS, com.astra.Group.ACCOUNT, com.astra.Group.MOD_WAYPOINTS, com.astra.Group.SOUNDS,
                     com.astra.Group.MOD_MUSIC, com.astra.Group.CLIENT_KITS, com.astra.Group.EMOTES, com.astra.Group.HITBOX_ENTITIES, com.astra.Group.MOD_DROP_GUARD,
                     com.astra.Group.STYLE_COMBOS, com.astra.Group.CUSTOM_LOOK, com.astra.Group.MOD_TRAILS, com.astra.Group.MOD_RENDERS, com.astra.Group.MOD_BROWSER,
                     com.astra.Group.SKIN, com.astra.Group.PHOTO, com.astra.Group.MOD_EFFECT_COMBOS, com.astra.Group.MOD_HOLO}) {
                     context.runOnClient(client -> {
                        client.setScreen(new com.astra.gui.AstraScreen(null));
                        ((com.astra.gui.AstraScreen)client.screen).openGroup(g);
                     });
                     context.waitTicks(15);
                     context.takeScreenshot("np-" + look + "-" + g.name().toLowerCase());
                  }

                  context.runOnClient(client -> {
                     client.setScreen(null);
                     com.astra.gui.TextPrompt.open("Rename this waypoint", "Home base", 32, t -> {
                     });
                  });
                  context.waitTicks(15);
                  context.takeScreenshot("np-" + look + "-prompt");
                  context.runOnClient(client -> client.setScreen(new com.astra.gui.DrawScreen(new com.astra.gui.AstraScreen(null), com.astra.Category.CROSSHAIR, null, null)));
                  context.waitTicks(20);
                  context.takeScreenshot("np-" + look + "-draw");
                  context.runOnClient(client -> client.setScreen(new com.astra.studio.StylesScreen(null)));
                  context.waitTicks(20);
                  context.takeScreenshot("np-" + look + "-studio-styles");
                  context.runOnClient(client -> client.setScreen(new com.astra.studio.SettingsScreen(null)));
                  context.waitTicks(20);
                  context.takeScreenshot("np-" + look + "-studio-settings");
                  context.runOnClient(client -> client.setScreen(new com.astra.studio.CosmeticsScreen(null)));
                  context.waitTicks(20);
                  context.takeScreenshot("np-" + look + "-studio-cosmetics");
                  context.runOnClient(client -> client.setScreen(null));
               }
            }
         }
      }
   }

   private static void guiHuntShots(ClientGameTestContext context) {
      context.runOnClient(client -> com.astra.Effects.screenshotPreview = false);
      String[] navs = {"MODULES", "EFFECTS", "LOOKS", "DESIGN", "SETTINGS", "SOCIAL", "WARDROBE", "PROFILES"};
      // No world: the menu from the title screen.
      context.runOnClient(client -> {
         client.getWindow().setWindowed(1280, 720);
         client.options.guiScale().set(0);
         client.resizeDisplay();
      });
      for (int look = 0; look < 3; look++) {
         int lk = look;
         for (String nv : navs) {
            boolean ok = context.computeOnClient(client -> {
               try {
                  com.astra.MenuTheme.menuLook = lk;
                  client.setScreen(new AstraScreen(new net.minecraft.client.gui.screens.TitleScreen()));
                  ((AstraScreen)client.screen).goNavForTest(nv);
                  return true;
               } catch (RuntimeException e) {
                  System.out.println("[astra-test] guihunt noworld " + lk + " " + nv + " failed: " + e);
                  e.printStackTrace(System.out);
                  return false;
               }
            });
            context.waitTicks(12);
            if (ok && (lk == 0 || nv.equals("LOOKS") || nv.equals("WARDROBE"))) {
               context.takeScreenshot("gh-nw-" + lk + "-" + nv.toLowerCase());
            }
         }
      }
      context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.TitleScreen()));
      context.waitTicks(5);
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(20);
         for (int[] size : new int[][]{{1280, 720, 0}, {854, 480, 0}, {1280, 720, 3}}) {
            context.runOnClient(client -> {
               client.getWindow().setWindowed(size[0], size[1]);
               client.options.guiScale().set(size[2]);
               client.resizeDisplay();
            });
            context.waitTicks(5);
            for (int look = 0; look < 3; look++) {
               int lk = look;
               for (String nv : navs) {
                  boolean ok = context.computeOnClient(client -> {
                     try {
                        com.astra.MenuTheme.menuLook = lk;
                        if (!(client.screen instanceof AstraScreen)) {
                           client.setScreen(new AstraScreen(null));
                        }
                        com.astra.gui.MenuShell.labTest(lk, "MODULES", null);
                        ((AstraScreen)client.screen).goNavForTest(nv);
                        return true;
                     } catch (RuntimeException e) {
                        System.out.println("[astra-test] guihunt world " + lk + " " + nv + " failed: " + e);
                        e.printStackTrace(System.out);
                        return false;
                     }
                  });
                  context.waitTicks(15);
                  if (ok) {
                     context.takeScreenshot("gh-" + size[0] + "s" + size[2] + "-" + lk + "-" + nv.toLowerCase());
                  }
               }
               // A module's page, then the pause menu.
               context.runOnClient(client -> com.astra.gui.MenuShell.labTest(lk, "MODULES", "Totem Pop Counter"));
               context.waitTicks(15);
               context.takeScreenshot("gh-" + size[0] + "s" + size[2] + "-" + lk + "-module");
               context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
               context.waitTicks(15);
               context.takeScreenshot("gh-" + size[0] + "s" + size[2] + "-" + lk + "-pause");
               context.runOnClient(client -> client.setScreen(new com.astra.gui.HudEditorScreen(null)));
               context.waitTicks(15);
               context.takeScreenshot("gh-" + size[0] + "s" + size[2] + "-" + lk + "-hudeditor");
               context.runOnClient(client -> client.setScreen(null));
            }
         }
         context.runOnClient(client -> {
            client.getWindow().setWindowed(1280, 720);
            client.options.guiScale().set(0);
            client.resizeDisplay();
            com.astra.gui.MenuShell.labTest(0, "MODULES", null);
            com.astra.MenuTheme.menuLook = 0;
            client.setScreen(null);
         });
      }
   }

   private static void studioStyleShots(ClientGameTestContext context) {
      context.runOnClient(client -> com.astra.Effects.screenshotPreview = false);
      String[] names = {"styles", "settings", "cosmetics", "buttonmaker", "capeimport", "credits", "crystal", "friends", "key", "lyrics", "mediahud",
         "online", "packimport", "pixel", "profilecard", "skintotem", "skymaker", "soundmaker", "tour"};
      java.util.List<java.util.function.Supplier<net.minecraft.client.gui.screens.Screen>> make = java.util.List.of(
         () -> new com.astra.studio.StylesScreen(null),
         () -> new com.astra.studio.SettingsScreen(null),
         () -> new com.astra.studio.CosmeticsScreen(null),
         () -> new com.astra.studio.ButtonMakerScreen(null),
         () -> new com.astra.studio.CapeImportScreen(null),
         () -> new com.astra.studio.CreditsScreen(null),
         () -> new com.astra.studio.CrystalBuilderScreen(null),
         () -> new com.astra.studio.FriendsScreen(null),
         () -> new com.astra.studio.KeyScreen(null),
         () -> new com.astra.studio.LyricsEditorScreen(null),
         () -> new com.astra.studio.MediaHudScreen(null),
         () -> new com.astra.studio.OnlineListScreen(null),
         () -> new com.astra.studio.PackImportScreen(null),
         () -> new com.astra.studio.PixelEditorScreen(null),
         () -> new com.astra.studio.ProfileCardScreen(null, 0),
         () -> new com.astra.studio.SkinTotemScreen(null),
         () -> new com.astra.studio.SkyMakerScreen(null, null, java.util.List.of()),
         () -> new com.astra.studio.SoundMakerScreen(null, null, java.util.List.of()),
         () -> new com.astra.studio.TourScreen(null));
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(20);
         context.runOnClient(client -> {
            client.getWindow().setWindowed(1280, 720);
            client.options.guiScale().set(0);
            client.resizeDisplay();
         });
         context.waitTicks(5);
         for (int look = 0; look < 3; look++) {
            int lk = look;
            for (int i = 0; i < names.length; i++) {
               int n = i;
               boolean ok = context.computeOnClient(client -> {
                  com.astra.MenuTheme.menuLook = lk;
                  try {
                     client.setScreen(make.get(n).get());
                     return true;
                  } catch (RuntimeException e) {
                     System.out.println("[astra-test] studiostyle " + names[n] + " failed: " + e);
                     return false;
                  }
               });
               if (ok) {
                  context.waitTicks(20);
                  context.takeScreenshot("ss-" + lk + "-" + names[n]);
               }

               context.runOnClient(client -> client.setScreen(null));
            }
         }
      }

      context.runOnClient(client -> com.astra.MenuTheme.menuLook = 0);
   }

   private static void noticeShots(ClientGameTestContext context) {
      int[] oldLook = {com.astra.MenuTheme.menuLook};
      context.runOnClient(client -> {
         client.getWindow().setWindowed(1280, 720);
         client.options.guiScale().set(2);
         client.resizeDisplay();
      });
      com.astra.Notices.Notice survey = new com.astra.Notices.Notice("test1", "survey", "Help us make Astra better",
         "What should we improve or add in Astra?", java.util.List.of(), false, true, 300);
      com.astra.Notices.Notice vote = new com.astra.Notices.Notice("test2", "vote", "Which feature next?",
         "Pick the one you want most. You can add a note below.", java.util.List.of("Replay system", "More emotes", "Custom HUD themes"), false, true, 200);
      com.astra.Notices.Notice news = new com.astra.Notices.Notice("test3", "announcement", "Astra Winter Event",
         "The advent calendar is open! Log in every day for a new door and free cosmetics.", java.util.List.of(), false, false, 300);
      for (int look = 0; look < 3; look++) {
         int lk = look;
         context.runOnClient(client -> com.astra.MenuTheme.menuLook = lk);
         context.setScreen(() -> new com.astra.gui.NoticeScreen(new net.minecraft.client.gui.screens.TitleScreen(), survey, true));
         context.waitTicks(20);
         context.takeScreenshot("notice-" + look + "-survey");
         context.runOnClient(client -> ((com.astra.gui.NoticeScreen)client.screen).typeForTest(
            "A replay system would be great.\nAlso more crosshair styles and a way to share HUD layouts with friends, maybe with a code you can paste."));
         context.waitTicks(5);
         context.takeScreenshot("notice-" + look + "-survey-typed");
         context.runOnClient(client -> ((com.astra.gui.NoticeScreen)client.screen).sendForTest());
         context.waitTicks(12);
         context.takeScreenshot("notice-" + look + "-thanks");
         context.setScreen(() -> new com.astra.gui.NoticeScreen(new net.minecraft.client.gui.screens.TitleScreen(), vote, true));
         context.waitTicks(15);
         context.runOnClient(client -> ((com.astra.gui.NoticeScreen)client.screen).pickForTest(1));
         context.waitTicks(5);
         context.takeScreenshot("notice-" + look + "-vote");
         context.setScreen(() -> new com.astra.gui.NoticeScreen(new net.minecraft.client.gui.screens.TitleScreen(), news, true));
         context.waitTicks(15);
         context.takeScreenshot("notice-" + look + "-announcement");
      }

      context.runOnClient(client -> com.astra.MenuTheme.menuLook = oldLook[0]);
      context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
   }

   private static void newStyleShots(ClientGameTestContext context) {
      context.runOnClient(client -> {
         com.astra.Effects.screenshotPreview = false;
         client.getWindow().setWindowed(1280, 720);
         client.options.guiScale().set(2);
         client.resizeDisplay();
         com.astra.Advent.apply(adventStateForTest());
      });
      for (int look = 0; look < 3; look++) {
         int lk = look;
         context.runOnClient(client -> com.astra.MenuTheme.menuLook = lk);
         context.setScreen(() -> new com.astra.gui.AdventScreen(null));
         context.waitTicks(30);
         context.runOnClient(client -> com.astra.Advent.apply(adventStateForTest()));
         context.waitTicks(5);
         context.takeScreenshot("ns-" + look + "-advent");
         context.runOnClient(client -> ((com.astra.gui.AdventScreen)client.screen).showCardForTest(9, "\u2714 Door 9: Reindeer Antlers, 100 Coins"));
         context.waitTicks(12);
         context.takeScreenshot("ns-" + look + "-advent-card");
         context.setScreen(() -> new com.astra.gui.ChangelogScreen(null));
         context.waitTicks(20);
         context.takeScreenshot("ns-" + look + "-changelog");
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         context.runOnClient(client -> com.astra.gui.TextPrompt.open("Rename this waypoint", "Home base", 32, t -> {
         }));
         context.waitTicks(15);
         context.takeScreenshot("ns-" + look + "-prompt");
         context.setScreen(() -> new com.astra.gui.KeyLookupScreen(null));
         context.waitTicks(5);
         context.runOnClient(client -> ((com.astra.gui.KeyLookupScreen)client.screen).lookupForTest(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.w")));
         context.waitTicks(20);
         context.takeScreenshot("ns-" + look + "-keylookup");
         context.setScreen(com.astra.gui.LabUi::colourPopupTestScreen);
         context.waitTicks(15);
         context.takeScreenshot("ns-" + look + "-colour");
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         context.runOnClient(client -> {
            client.getToastManager().addToast(new com.astra.gui.FriendToast("Notch", "is online now"));
            com.astra.Social.toast("Groups", "You joined the group Night Owls");
         });
         context.waitTicks(25);
         context.takeScreenshot("ns-" + look + "-toast");
         context.runOnClient(client -> client.getToastManager().clear());
         context.setScreen(() -> new com.astra.gui.ChoiceListScreen(null, "Kill animation", new String[]{"None", "Lightning", "Black Hole", "Frost Nova", "Rocket", "Soul Rise", "Shatter", "\u2726 Dragon", "\u2726 Katana Slash"}, 2, i -> {
         }));
         context.waitTicks(20);
         context.takeScreenshot("ns-" + look + "-choices");
         context.setScreen(() -> new net.minecraft.client.gui.screens.TitleScreen());
         context.waitTicks(5);
         context.runOnClient(client -> com.astra.gui.AccountSwitcher.click(client.screen, 20, 20));
         context.waitTicks(20);
         context.takeScreenshot("ns-" + look + "-accounts");
         context.runOnClient(client -> com.astra.gui.AccountSwitcher.click(client.screen, 20, 20));
      }

      for (int look = 0; look < 3; look++) {
         int lk = look;
         context.runOnClient(client -> com.astra.MenuTheme.menuLook = lk);
         java.util.List<java.util.Map.Entry<String, java.util.function.Supplier<net.minecraft.client.gui.screens.Screen>>> screens = java.util.List.of(
            java.util.Map.entry("tour", () -> new com.astra.gui.GetStartedScreen(null)),
            java.util.Map.entry("shots", () -> new com.astra.gui.ScreenshotsScreen(null)),
            java.util.Map.entry("servertag", () -> new com.astra.gui.ServerTagScreen(null, new net.minecraft.client.multiplayer.ServerData("Hypixel", "mc.hypixel.net", net.minecraft.client.multiplayer.ServerData.Type.OTHER))),
            java.util.Map.entry("copymenu", () -> new com.astra.gui.CopyMenuScreen(new com.astra.ChatToolsX.Stored(net.minecraft.network.chat.Component.literal("GG, well played!"), System.currentTimeMillis()))),
            java.util.Map.entry("mctrack", () -> new com.astra.gui.McTrackScreen(null)),
            java.util.Map.entry("miniskin", () -> new com.astra.gui.MiniSkinScreen(null)),
            java.util.Map.entry("packs", () -> new com.astra.gui.PublicPacksScreen(null)),
            java.util.Map.entry("cossettings", () -> new com.astra.gui.CosmeticSettingsScreen(null, "wings")),
            java.util.Map.entry("coloursetup", () -> new com.astra.gui.ColourSetupScreen(null, true)),
            java.util.Map.entry("pill", com.astra.gui.LabUi::loadingPillTestScreen),
            java.util.Map.entry("guicolour", () -> new com.astra.gui.GuiColourScreen(new com.astra.gui.AstraScreen(null), "")),
            java.util.Map.entry("disguise", () -> new com.astra.disguise.NameSkinScreen(null)),
            java.util.Map.entry("browser", () -> {
               var b = new com.astra.gui.BrowserScreen(null);
               b.menuForTest(2);
               return b;
            }),
            java.util.Map.entry("animate", () -> new com.astra.gui.AnimateScreen(new com.astra.gui.AstraScreen(null), com.astra.ItemTextures.all().get(0))),
            java.util.Map.entry("itemscale", () -> new com.astra.gui.ItemScaleScreen(null)),
            java.util.Map.entry("itempick", () -> new com.astra.gui.ItemPickScreen(null, e -> {})),
            java.util.Map.entry("blocklooks", () -> new com.astra.gui.BlockLooksScreen(new com.astra.gui.AstraScreen(null), com.astra.ItemTextures.blocks().get(0))),
            java.util.Map.entry("tier", () -> {
               java.util.UUID tid = java.util.UUID.fromString("8d3f2a4e-1b2c-4d5e-8f60-0123456789ab");
               com.astra.TierLists.Profile tp = com.astra.TierLists.parseForTest("{\"name\":\"AstraTest\",\"region\":\"EU\",\"points\":120,\"overall\":5,\"rankings\":{\"vanilla\":{\"tier\":2,\"pos\":0,\"retired\":false},\"sword\":{\"tier\":3,\"pos\":1,\"retired\":false}}}");
               return com.astra.gui.TierProfileScreen.forTest(com.astra.TierLists.MCTIERS, "AstraTest", tid, tp);
            }));
         for (var e : screens) {
            context.setScreen(e.getValue());
            context.waitTicks(15);
            context.takeScreenshot("ns-" + look + "-" + e.getKey());
         }
      }

      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(20);
         for (int look = 0; look < 3; look++) {
            int lk = look;
            context.runOnClient(client -> {
               com.astra.MenuTheme.menuLook = lk;
               client.setScreen(new com.astra.gui.HudEditorScreen(null));
            });
            context.waitTicks(15);
            context.takeScreenshot("ns-" + look + "-hudeditor");
            context.runOnClient(client -> {
               var a = new com.astra.gui.AstraScreen(null);
               client.setScreen(a);
               client.setScreen(new com.astra.gui.CreatorSetupsScreen(a));
            });
            context.waitTicks(30);
            context.runOnClient(client -> {
               var c = (com.astra.gui.CreatorSetupsScreen)client.screen;
               c.showForTest(java.util.List.of(new com.astra.CreatorSetups.Setup("", "Owner setup", "owner", "A", "Red and black"),
                  new com.astra.CreatorSetups.Setup("", "Admin setup", "admin", "B", "Clean blue"), new com.astra.CreatorSetups.Setup("", "Creator setup", "creator", "C", "")), true);
            });
            context.waitTicks(15);
            context.takeScreenshot("ns-" + look + "-creators");
            context.runOnClient(client -> com.astra.AfkScreen.openForTest(client));
            context.waitTicks(40);
            context.takeScreenshot("ns-" + look + "-afk");
            for (String wt : new String[]{"Capes", "Wings", "Emotes"}) {
               context.runOnClient(client -> {
                  client.setScreen(new com.astra.gui.AstraScreen(null));
                  com.astra.gui.WardrobePageTest.tab(wt);
                  com.astra.gui.WardrobePageTest.filter(wt.equals("Wings") ? 2 : 0);
                  ((com.astra.gui.AstraScreen)client.screen).showNavForTest("WARDROBE", null);
               });
               context.waitTicks(25);
               context.takeScreenshot("ns-" + look + "-wardrobe-" + wt.toLowerCase());
            }

            context.runOnClient(client -> com.astra.gui.WardrobePageTest.filter(0));
            context.runOnClient(client -> {
               com.astra.MenuTheme.menuLook = lk;
               client.setScreen(new com.astra.gui.EmoteScreen(0));
            });
            context.waitTicks(25);
            context.takeScreenshot("ns-" + look + "-emotes");
         }

         context.runOnClient(client -> client.setScreen(null));
      }

      context.runOnClient(client -> com.astra.MenuTheme.menuLook = 0);
      context.setScreen(() -> null);
   }

   private static com.google.gson.JsonObject adventStateForTest() {
      com.google.gson.JsonObject st = new com.google.gson.JsonObject();
      com.google.gson.JsonArray days = new com.google.gson.JsonArray();
      for (int d = 1; d <= 24; d++) {
         com.google.gson.JsonObject o = new com.google.gson.JsonObject();
         o.addProperty("day", d);
         o.addProperty("opened", d <= 12 && d != 9);
         o.addProperty("can_open", d <= 17);
         com.google.gson.JsonArray r = new com.google.gson.JsonArray();
         if (d <= 12) {
            r.add(d % 2 == 0 ? "50 Coins" : "Santa Hat");
         }

         o.add("rewards", r);
         days.add(o);
      }

      st.add("days", days);
      st.addProperty("today", 17);
      return st;
   }

   private static AstraScreen astraScreen() {
      return (AstraScreen)net.minecraft.client.Minecraft.getInstance().screen;
   }

   private static String scrollState(net.minecraft.client.Minecraft c) {
      if (c.screen instanceof AstraScreen a) {
         return a.scrollStateForTest() + "/" + com.astra.gui.WardrobePageTest.scrollNow();
      }
      // other screens: compare a few scroll-like int/double fields by reflection
      StringBuilder b = new StringBuilder();
      for (Class<?> k = c.screen == null ? null : c.screen.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
         for (java.lang.reflect.Field f : k.getDeclaredFields()) {
            if (f.getName().toLowerCase().contains("scroll") && (f.getType() == int.class || f.getType() == double.class || f.getType() == float.class)
               && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
               try {
                  f.setAccessible(true);
                  b.append(f.get(c.screen)).append('/');
               } catch (Exception e) {
               }
            }
         }
      }
      return b.toString();
   }

   private static void scrollAt(net.minecraft.client.Minecraft c, double fx, double fy, double v) {
      if (c.screen != null) {
         double x = c.getWindow().getGuiScaledWidth() * fx;
         double y = c.getWindow().getGuiScaledHeight() * fy;
         c.screen.mouseMoved(x, y);
         c.screen.mouseScrolled(x, y, 0.0, v);
      }
   }
}
