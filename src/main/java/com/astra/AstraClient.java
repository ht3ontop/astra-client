package com.astra;

import com.astra.compat.Gui;
import com.astra.gui.AstraScreen;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStarted;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Join;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourceReloadListenerKeys;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.entity.WindChargeRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AstraClient implements ClientModInitializer {
   public static final String MOD_ID = "astra";
   public static final Logger LOGGER = LoggerFactory.getLogger("astra");
   private static KeyMapping openKey;
   private static KeyMapping resetPopsKey;
   private static KeyMapping browserKey;
   private static KeyMapping emoteKey;
   private static KeyMapping joinKey;
   private static KeyMapping screenshotKey;
   private static int announceIn;
   private static final String UPDATE_PREFIX = "✦ Astra ";

   /** The key that opens the astra menu, as shown in the game's controls. */
   /** Once: the menu key moves from the old default O to Right Shift (a key you picked yourself stays). */
   private static void moveOpenKey(Minecraft mc) {
      if (Effects.openKeyMoved) {
         return;
      }

      Effects.openKeyMoved = true;
      if ("key.keyboard.o".equals(openKey.saveString())) {
         openKey.setKey(openKey.getDefaultKey());
         KeyMapping.resetMapping();
         mc.options.save();
      }

      Effects.save();
   }

      public static String openKeyName() {
      return openKey == null ? "O" : openKey.getTranslatedKeyMessage().getString();
   }

   /** The key that opens the last screenshot ("" when unbound). */
   public static String screenshotKeyName() {
      return screenshotKey == null || screenshotKey.isUnbound() ? "" : screenshotKey.getTranslatedKeyMessage().getString();
   }

   public static KeyMapping resetPopsKey() {
      return resetPopsKey;
   }

   private static boolean askedAboutUpdates;
   /** Ticks until astra asks the website for a newer version again (also when the first try failed). */
   private static int updateCheckIn = 600;
   /** The first of those checks (30 s after start) only asks what the start didn't get yet. */
   private static boolean updateCheckedOnce;

   private static void checkForUpdate() {
      AutoUpdate.fetchLatest(() -> {
         AutoUpdate.check();
         Screen screen = Minecraft.getInstance().screen;
         if (screen instanceof TitleScreen) {
            addUpdateButton(screen);
         }
      });
   }

   private static Component updateLabel(String v) {
      String state = v.equals(AutoUpdate.ready()) ? " ready — restart to use it" : AutoUpdate.downloading() ? " downloading…" : " is out — Update now";
      return Component.literal("✦ Astra " + v + state).withStyle(ChatFormatting.LIGHT_PURPLE);
   }

   private static void addUpdateButton(Screen screen) {
      String v = AutoUpdate.newest();
      // With auto-update on the new version downloads by itself (and installs when you quit): nothing to click or confirm
      if (v != null && !AutoUpdate.enabled()) {
         List<AbstractWidget> buttons = Screens.getButtons(screen);
         if (!buttons.stream().anyMatch(b -> b.getMessage().getString().startsWith("✦ Astra "))) {
            Component label = updateLabel(v);
            Minecraft client = Minecraft.getInstance();
            int w = Math.min(screen.width - 8, client.font.width(label) + 40);
            Button button = Button.builder(label, b -> {
                  if (!v.equals(AutoUpdate.ready())) {
                     AutoUpdate.downloadNow();
                  }

                  b.setMessage(updateLabel(v));
               })
               .bounds(4, 4, w, 20)
               .tooltip(Tooltip.create(Component.literal(Announcements.latestTitle() == null ? "Downloads the new Astra; it's used next time you start Minecraft" : Announcements.latestTitle() + "\nDownloads it; used from the next start")))
               .build();
            buttons.add(button);
         }
      }
   }

   /** Once, on the first title screen: may astra update itself? */
   private static void askAboutUpdates(Minecraft client) {
      if (askedAboutUpdates || AutoUpdate.decided() || net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) {
         return;
      }

      askedAboutUpdates = true;
      client.execute(() -> client.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(
         yes -> {
            AutoUpdate.setEnabled(yes);
            client.setScreen(new TitleScreen());
         },
         Component.literal("Turn on Astra auto-update?").withStyle(ChatFormatting.LIGHT_PURPLE),
         Component.literal("New Astra versions download by themselves in the background and are used the next time you start Minecraft. You can change this any time in Astra (" + com.astra.AstraClient.openKeyName() + ") → Theme."),
         Component.literal("Yes, keep Astra up to date"),
         Component.literal("No, ask me")
      )));
   }

   /** Module ticks (background pack reloads, HUD modules, ...): always, not only in tests. */
   private static void moduleTicks() {
      com.astra.SafeTick.end(mc -> {
         BackgroundReload.tick();
         RandomPause.tick(mc);
         AfkScreen.tick(mc);
         MemoryTrim.tick(mc);
         CrosshairAddons.tick();
         HudMods.tick();
         com.astra.geo.EmoteProps.tick();
      });
      net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
         if (world.isClientSide()) {
            CrosshairAddons.onAttack(entity);
            HudMods.onAttack(entity);
            Trails.onAttack(entity);
         }

         return net.minecraft.world.InteractionResult.PASS;
      });
   }

   /** Game tests and prod tests run silently (they often run in the background). */
   private static void muteTests() {
      if (System.getProperty("fabric.client.gametest") == null && System.getProperty("astra.prodtest.seconds") == null) {
         return;
      }

      ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
         var master = mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER);
         master.set(0.0);
         LOGGER.info("Test run: sound off (master volume {})", master.get());
      });
      // And kept off: tests (and settings they load) may set it again later.
      com.astra.SafeTick.end(mc -> {
         var master = mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER);
         if (master.get() > 0.0) {
            master.set(0.0);
         }
      });
   }

   /** ./gradlew prodClient: the finished jar in a normal client quits by itself after a while. */
   private static void prodTest() {
      String secs = System.getProperty("astra.prodtest.seconds");
      if (secs == null) {
         return;
      }

      // The longest gap between two client ticks: a freeze or a long hitch shows up here.
      long[] tick = {0L, 0L};
      net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         long now = System.nanoTime();
         if (tick[0] != 0L && mc.level != null) {
            tick[1] = Math.max(tick[1], now - tick[0]);
         }

         tick[0] = now;
      });
      ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
         Thread menus = new Thread(() -> {
            // Halfway through, walk through every page of the Astra menu once.
            try {
               Thread.sleep(Long.parseLong(secs) * 500L);
               for (String nav : new String[]{"MODULES", "EFFECTS", "LOOKS", "DESIGN", "SETTINGS", "SOCIAL", "WARDROBE", "PROFILES"}) {
                  mc.execute(() -> {
                     try {
                        if (!(mc.screen instanceof com.astra.gui.AstraScreen)) {
                           mc.setScreen(new com.astra.gui.AstraScreen(null));
                        }

                        ((com.astra.gui.AstraScreen)mc.screen).goNavForTest(nav);
                     } catch (Throwable e) {
                        LOGGER.error("Astra prod test: menu page {} failed", nav, e);
                     }
                  });
                  Thread.sleep(1200L);
               }

               mc.execute(() -> mc.setScreen(null));
            } catch (InterruptedException e) {
            }
         }, "Astra prod test menus");
         menus.setDaemon(true);
         menus.start();
         Thread t = new Thread(() -> {
            try {
               Thread.sleep(Long.parseLong(secs) * 1000L);
            } catch (InterruptedException e) {
               return;
            }

            mc.execute(() -> {
               // Loads every mixin target once, so a target that's missing in this Minecraft version shows up now.
               try {
                  org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
               } catch (Throwable e) {
                  LOGGER.error("Astra prod test: mixin audit failed", e);
               }

               LOGGER.info("Astra prod test: longest tick gap in a world {} ms, {} mods loaded", tick[1] / 1_000_000L, FabricLoader.getInstance().getAllMods().size());
               LOGGER.info("Astra prod test: client started fine, quitting");
               mc.stop();
            });
         }, "Astra prod test");
         t.setDaemon(true);
         t.start();
      });
   }

   public void onInitializeClient() {
      // Glowing ores: the ores draw with the cutout layer so their see-through glow layer works (no cost when it's off).
      net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlocks(net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT, PackBuilder.glowOreBlocks());
      net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(c -> new com.astra.looks.ModelPreviewRenderer(c.vertexConsumers()));
      // Card preview pictures of Astra's style lists: only the cards on screen keep theirs (docs/previews.md).
      SafeTick.end(com.astra.looks.PreviewTextures::tick);
      SoundVolumes.preload();
      // Studio: the styles menu, previews, cosmetics, emotes and PvP looks (com.astra.studio).
      try {
         com.astra.studio.StudioClient.initCosmetics();
      } catch (Throwable t) {
         org.slf4j.LoggerFactory.getLogger("Astra").error("Studio could not start", t);
      }
      // Visuals > Armor Glint (and studio glint styles): loads the coloured Blast Prot / Prot glint textures.
      SafeTick.end(com.astra.studio.glow.BlastGlint::tick);
      com.astra.styles.SkyConfig.load();
      com.astra.styles.SkyEffects.register();
      com.astra.styles.StyleFx.load();
      com.astra.styles.KillEffect.register();
      com.astra.styles.MaceEffect.register();
      LogQuiet.install();
      FreezeWatch.install();
      // Astra's own styles from the server folders: when the menu opens (AstraScreen), then every 10 minutes in a
      // world. Not at start: styles you picked are already saved here, the list is only needed to choose new ones.
      net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (mc.level != null && mc.level.getGameTime() % 12000L == 0L) {
            AstraStyles.refreshIfUsed();
         }
      });
      SkyLyrics.register();
      prodTest();
      moduleTicks();
      muteTests();
      // Skin history: the skin you start with (and the one Mojang says you wear).
      ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
         SkinHistory.fromProfile(mc.getGameProfile());
         Accounts.currentProfile().exceptionally(e -> null);
      });
      boolean tookShared = ConfigSync.pull();
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)c -> {
         com.astra.browser.BrowserHost.stop();
         Effects.flush();
         AtomicIo.flush();
         // Not on the game thread (a slow disk took seconds); not a daemon, so the copy always finishes.
         Thread push = new Thread(ConfigSync::push, "Astra config sync");
         push.setDaemon(false);
         push.start();
      });
      ClientLifecycleEvents.CLIENT_STARTED
         .register(
            (ClientStarted)c -> {
               boolean noPack = !Files.isDirectory(c.getResourcePackDirectory().resolve("astra").resolve("assets"));
               if (tookShared || noPack && Files.isRegularFile(FabricLoader.getInstance().getConfigDir().resolve("astra.json"))) {
                  PackBuilder.applyAsync(
                     AstraConfig.all(),
                     VariantRegistry.get(),
                     AstraConfig.toggles(),
                     AstraConfig.shieldColor(),
                     AstraConfig.disabledShieldColor(),
                     AstraConfig.cobwebOpacity()
                  );
               }
            }
         );
      AstraConfig.load();
      WorldFx.register();
      PopChams.register();
      Sidekicks.register();
      GlowFeature.register();
      WatchTogether.register();
      // add-ons (separate mods that hook into Astra)
      ClientLifecycleEvents.CLIENT_STARTED.register(mc -> com.astra.api.Addons.init());
      Modules.register();
      com.astra.carpet.CarpetPvp.register();
      com.astra.mousetweaks.MouseTweaks.register();
      LeaveConfirm.register();
      InvSee.register();
      ChatExtras.register();
      AstraCommands.register();
      MiniMods.registerBossBarCommand();
      com.astra.disguise.Disguises.register();
      com.astra.kits.KitCommands.register();
      com.astra.kits.EnderChest.register();
      TierLists.register();
      com.astra.geo.GeoPets.register();
      com.astra.geo.EmoteProps.register();
      com.astra.fastquit.FastQuit.register();
      AnchorOptimizer.register();
      com.astra.SafeTick.afterEntities(Trails::render);
      net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx, outline) -> BlockOverlay.draw(ctx));
      ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
         public Identifier getFabricId() {
            return Identifier.fromNamespaceAndPath("astra", "worn_animations");
         }

         public Collection<Identifier> getFabricDependencies() {
            return List.of(ResourceReloadListenerKeys.TEXTURES);
         }

         public void onResourceManagerReload(ResourceManager manager) {
            WornAnimations.rebuild(manager);
         }
      });
      Stats.load();
      ItemTextures.moveToOwnTabs();
      // Right Shift opens Astra (like most clients).
      openKey = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.open", 344));
      Effects.load();
      LogCleaner.start(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir());
      ClientLifecycleEvents.CLIENT_STARTED.register(AstraClient::moveOpenKey);
      browserKey = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.browser", -1));
      resetPopsKey = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.reset_pops", -1));
      emoteKey = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.emotes", 66));
      joinKey = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.emote_join", 71));
      // The key with "Y" on a German keyboard (GLFW counts US places: that is Z): the screenshot from the preview
      screenshotKey = KeyBindingHelper.registerKeyBinding(Gui.keyBinding("key.astra.screenshot_open", 90));
      ScreenshotTool.register();
      EntityRendererRegistry.register(
         EntityType.WIND_CHARGE, ctx -> ItemTextures.isDrawn("wind_charge") ? new DrawnWindChargeRenderer(ctx) : new WindChargeRenderer(ctx)
      );
      // Crosshair presets: fetched when the Astra menu opens (CrosshairPresets.refreshIfStale), not at start.
      Cosmetics.refresh();
      Ranks.names = com.astra.gui.AstraScreen::moduleNames;
      Vip.refresh();
      net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
         if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> player) {
            helper.register(new WingsFeature(player));
            helper.register(new OverlayFeature(player, ctx));
            helper.register(new GlowFeature(player));
            helper.register(new MiniMeFeature(player, ctx));
            helper.register(new Hats3D(player));
            helper.register(new SkinLayers3D(player));
            helper.register(new com.astra.geo.GeoCosmetics(player));
            helper.register(new BackFeature(player));
            helper.register(new AuraFeature(player));
            helper.register(new com.astra.styles.StyleLayer(player));
            helper.register(new PrestigeCosmetics(player));
         }
      });
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, w, h) -> {
         if (screen instanceof TitleScreen) {
            addUpdateButton(screen);
            askAboutUpdates(client);
         }

         // The astra menu also opens from the title screen and the server list (key O or the button).
         if (screen instanceof TitleScreen || screen instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen) {
            net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.afterKeyPress(screen).register((s, key) -> {
               if (openKey.matches(key) && client.screen == s) {
                  client.setScreen(new AstraScreen(s));
               }
            });
            Screens.getButtons(screen)
               .add(
                  Button.builder(Component.literal("✦ Astra").withStyle(ChatFormatting.LIGHT_PURPLE), b -> client.setScreen(new AstraScreen(screen)))
                     .bounds(screen.width - 60, 4, 56, 20)
                     .tooltip(Tooltip.create(Component.literal("Open the Astra menu (key " + com.astra.AstraClient.openKeyName() + ")")))
                     .build()
               );
            // Switch or add accounts right here, before joining a server (card at the top left).
            if (Accounts.switcherEnabled()) {
               ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> com.astra.gui.AccountSwitcher.render(s, ctx, mx, my));
               net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen)
                  .register((s, click) -> !com.astra.gui.AccountSwitcher.click(s, click.x(), click.y()));
            }
         }

         // Glass title screen and pause menu: buttons sorted into one column, astra's own added.
         if (screen instanceof TitleScreen title) {
            GlassMenus.title(client, title);
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> GlassMenus.titleLogo(s, ctx));
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> com.astra.gui.TitleWardrobe.render(s, ctx, mx, my));
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
               if (Effects.customTitle) {
                  TitleSnow.render(s, ctx, Screens.getButtons(s));
               }
            });
            net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen)
               .register((s, click) -> !com.astra.gui.TitleWardrobe.click(s, click.x(), click.y()));
            // (Installed mods Astra now does itself stop the game before it starts: ReplacedModsGate.)
            if (com.astra.gui.GetStartedScreen.firstTime()) {
               client.execute(() -> {
                  if (client.screen == title) {
                     // First start: pick the colour first (skippable), then the short tour.
                     client.setScreen(new com.astra.gui.ColourSetupScreen(title, true));
                  }
               });
            } else if (Changelog.unseen()) {
               client.execute(() -> {
                  if (client.screen == title) {
                     client.setScreen(new com.astra.gui.ChangelogScreen(title));
                  }
               });
            }
            // The owner's announcement / vote / survey (admin panel), once per notice; asked in the background.
            com.astra.Notices.onTitle(client);
         }

         // Normal Minecraft menus or Astra's (glass buttons, snow, wardrobe): one click on both screens.
         // (only on the title screen: the escape menu stays clean)
         if (false && screen instanceof TitleScreen) { // the Astra title screen can't be switched off since 2.2.4
            boolean title = true;
            int bw = 76;
            // Next to the "✦ Astra" corner button on the normal title screen (Astra's hides that one).
            int bx = title && !Effects.customTitle ? screen.width - 60 - 4 - bw : screen.width - bw - 4;
            Screens.getButtons(screen)
               .add(
                  Button.builder(Component.literal(Effects.customTitle ? "GUI: Astra" : "GUI: Normal"), b -> {
                        Effects.customTitle = !Effects.customTitle;
                        Effects.save();
                        client.setScreen(title ? new TitleScreen() : new net.minecraft.client.gui.screens.PauseScreen(true));
                     })
                     .bounds(bx, 4, bw, 20)
                     .tooltip(Tooltip.create(Component.literal(Effects.customTitle ? "Switch to Minecraft's normal menus" : "Switch to Astra's menus")))
                     .build()
               );
         }

         if (screen instanceof net.minecraft.client.gui.screens.PauseScreen pause) {
            GlassMenus.pause(client, pause);
            if (client.level != null) {
               com.astra.gui.PauseEditor.init(client, pause);
            }

            // Like the title screen: the wardrobe card (and a picked menu decoration).
            if (client.level != null) {
               ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
                  com.astra.gui.TitleWardrobe.render(s, ctx, mx, my);
                  if (Effects.customTitle) {
                     TitleSnow.render(s, ctx, Screens.getButtons(s));
                  }
               });
               net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen)
                  .register((s, click) -> !com.astra.gui.TitleWardrobe.click(s, click.x(), click.y()));
            }
         }

         if (screen instanceof net.minecraft.client.gui.screens.PauseScreen && client.level != null) {
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> {
               PauseInfo.render(ctx, s.width);
               PauseCards.render(s, ctx, mx, my);
            });
            net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen)
               .register((s, click) -> !PauseCards.click(s, click.x(), click.y()));
            net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents.allowKeyPress(screen)
               .register((s, key) -> !PauseCards.key(s, key.key()));
         }

         Reconnect.init(client, screen);
         KeybindSearch.init(client, screen);
         // Chat Tools: search box, right-click copies a line.
         if (screen instanceof net.minecraft.client.gui.screens.ChatScreen) {
            MiniMods.chatScreen(screen);
            net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen)
               .register((s, click) -> click.button() != 1 || !MiniMods.copyAt(click.x(), click.y()));
            ScreenEvents.remove(screen).register(s -> MiniMods.chatClosed());
         }

         // Watch Together window: with the chat open it can be moved, resized and clicked.
         if (screen instanceof net.minecraft.client.gui.screens.ChatScreen) {
            net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseClick(screen)
               .register((s, click) -> !WatchTogether.click(click.x(), click.y(), click.button(), s.width, s.height));
            net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseDrag(screen)
               .register((s, click, dx, dy) -> !WatchTogether.dragTo(click.x(), click.y()));
            net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> !WatchTogether.release());
         }
         // Credits: the Astra logo and name, small, at the bottom right of inventories.
         if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen) {
            ScreenEvents.afterRender(screen).register((s, ctx, mx, my, delta) -> GlassMenus.credits(s, ctx));
         }
      });
      Announcements.fetch(Minecraft.getInstance(), () -> AutoUpdate.fetchLatest(() -> {
         AutoUpdate.check();
         Screen screen = Minecraft.getInstance().screen;
         if (screen instanceof TitleScreen) {
            addUpdateButton(screen);
         }
      }));
      if (AstraConfig.toggles().getOrDefault(Toggle.LEGACY_GLINT, false)) {
         LegacyGlint.prepare();
      }

      ClientLifecycleEvents.CLIENT_STARTED.register((ClientStarted)c -> {
         Badges.registerNow();
         Social.start();
         DiscordRpc.start();
         WindowIcon.apply();
         // Scan the packs in the menu, not while joining: the scan locks the registry the game needs then.
         VariantRegistry.warmUp();
         StallWatch.start();
      });
      com.astra.SafeTick.disconnect((handler, client) -> Social.stopHosting());
      com.astra.SafeTick.join((handler, sender, client) -> {
         CombatTracker.clear();
         announceIn = 60;
         Badges.registerSoon();
         Reconnect.joined(client);
         MiniMods.joined();
      });
      net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
         AppleSkinTooltip.onTooltip(stack, flag, lines);
         ShulkerTooltip.onTooltip(stack, lines);
      });
      AppleSkinSync.register();
      CobwebFrame.register();
      com.astra.SafeTick.end((EndTick)client -> {
         CobwebFrame.tick(client);
         CrystalGlow.tick(client);
         PhotoSky.tick();
         WindowIcon.tick(client);
         Freelook.tick(client);
         TimeMoon.tick(client);
         Waypoints.tick(client);
         GuiScales.tick(client);
         WatchTogether.tick(client);
         com.astra.gui.ModuleKeys.tick(client);
         if (announceIn > 0 && client.player != null && --announceIn == 0) {
            Announcements.check(client);
         }

         if (--updateCheckIn <= 0) {
            updateCheckIn = 12000;
            boolean first = !updateCheckedOnce;
            updateCheckedOnce = true;
            // 30 s after start: no second request for what the start already got (update check, rank)
            if (!first || !Boolean.TRUE.equals(AutoUpdate.lastCheckOk())) {
               checkForUpdate();
            }

            if (!first || System.currentTimeMillis() - Vip.checkedAt > 60000L) {
               Vip.refresh();
            }
         }

         StallWatch.alive();
         Vip.watchAccount(client);
         com.astra.kits.ClientKits.tick(client);
         EffectPreview.tick(client);
         Modules.tick(client);
         MiniMods.tick(client);
         AppleSkin.tick();
         AutoText.tick(client);
         CommandKeys.tick(client);
         MediaKeys.tick(client);
         McMusic.tick(client);
         com.astra.browser.BrowserHost.tick();
         while (com.astra.KeyCombo.consumeClick(browserKey)) {
            if (client.screen == null) {
               client.setScreen(new com.astra.gui.BrowserScreen(null));
            } else if (client.screen instanceof com.astra.gui.BrowserScreen) {
               client.screen.onClose();
            }
         }
         ScreenshotTool.tick(client);
         ChatExtras.tick(client);
         Stats.tick(client);
         WornAnimations.tick();
         Cosmetics.tick(client);
         Extras.tick();
         CapeAnimator.tick();
         com.astra.styles.AnimCapes.tick();
         com.astra.gui.PreviewHide.tick(client);
         Badges.tick(client);
         CombatTracker.tick(client);
         DamageTint.refresh();

         while (com.astra.KeyCombo.consumeClick(resetPopsKey)) {
            CombatTracker.resetPops();
         }

         Emotes.tick(client);
         DebugKeys.tick(client);
         JumpCircles.tick(client);
         Trails.tick(client);
         KillEffects.tick();
         Sidekicks.tick();
         PackSky.tick();
         InvSee.tick(client);
         while (com.astra.KeyCombo.consumeClick(screenshotKey)) {
            if (client.screen == null && ScreenshotTool.previewShown()) {
               ScreenshotTool.openShown();
            }
         }

         while (com.astra.KeyCombo.consumeClick(joinKey)) {
            if (client.screen == null) {
               Emotes.tryJoin();
            }
         }

         while (com.astra.KeyCombo.consumeClick(emoteKey)) {
            if (client.screen == null && client.player != null) {
               client.setScreen(new com.astra.gui.EmoteScreen(KeyBindingHelper.getBoundKeyOf(emoteKey).getValue()));
            }
         }

         while (com.astra.KeyCombo.consumeClick(openKey)) {
            if (client.screen == null) {
               // Every time the menu opens, the rank is checked again (no "Check" click needed).
               Vip.refresh();
               client.setScreen(new AstraScreen(null));
            }
         }
      });
   }
}
