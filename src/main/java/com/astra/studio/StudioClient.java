package com.astra.studio;

import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.AfterEntities;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BeforeBlockOutline;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import com.astra.studio.access.AccessControl;
import com.astra.studio.compat.Compat;
import com.astra.studio.config.ModConfig;
import com.astra.studio.cosmetic.CosmeticLayer;
import com.astra.studio.cosmetic.CosmeticMotion;
import com.astra.studio.cosmetic.Cosmetics;
import com.astra.studio.cosmetic.CoverCape;
import com.astra.studio.cosmetic.FirstPersonPet;
import com.astra.studio.cosmetic.PartnerHearts;
import com.astra.studio.cosmetic.PetExtras;
import com.astra.studio.cosmetic.PetMood;
import com.astra.studio.cosmetic.PetWalk;
import com.astra.studio.emote.EmoteGames;
import com.astra.studio.emote.EmoteProps;
import com.astra.studio.emote.Emotes;
import com.astra.studio.emote.GroupHint;
import com.astra.studio.emote.Seat;
import com.astra.studio.fun.AutoText;
import com.astra.studio.fun.CritEffects;
import com.astra.studio.fun.Killstreak;
import com.astra.studio.fun.WalkTrail;
import com.astra.studio.glow.BlastGlint;
import com.astra.studio.glow.CrystalGlow;
import com.astra.studio.glow.GlintColor;
import com.astra.studio.hit.HitColor;
import com.astra.studio.importer.AutoImport;
import com.astra.studio.importer.PackImporter;
import com.astra.studio.katana.KatanaTint;
import com.astra.studio.media.MediaHud;
import com.astra.studio.online.BanCheck;
import com.astra.studio.online.Friends;
import com.astra.studio.online.ModUpdate;
import com.astra.studio.online.OnlineCosmetics;
import com.astra.studio.perf.EntityCull;
import com.astra.studio.perf.FpsBooster;
import com.astra.studio.perf.FpsCheck;
import com.astra.studio.perf.FpsSaver;
import com.astra.studio.preview.ModelPreviewRenderer;
import com.astra.studio.preview.PreviewTextures;
import com.astra.studio.sound.SoundStyles;
import com.astra.studio.ui.ScaledScreen;
import com.astra.studio.ui.Theme;
import com.astra.studio.view.AntiLeak;
import com.astra.studio.view.Aurora;
import com.astra.studio.view.BlockOverlay;
import com.astra.studio.view.BreakColor;
import com.astra.studio.view.CobwebFrame;
import com.astra.studio.view.CustomCrosshair;
import com.astra.studio.view.CustomSkies;
import com.astra.studio.view.DeathGhost;
import com.astra.studio.view.GlowOres;
import com.astra.studio.view.GrassColor;
import com.astra.studio.view.GroundFx;
import com.astra.studio.view.HudToggles;
import com.astra.studio.view.KillShow;
import com.astra.studio.view.LoadingScreen;
import com.astra.studio.view.OwnSky;
import com.astra.studio.view.RealSky;
import com.astra.studio.view.SkyPacks;
import com.astra.studio.view.TotemRings;
import com.astra.studio.zoom.Zoom;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.KeyMapping.Category;
import com.mojang.blaze3d.platform.InputConstants.Type;

public class StudioClient implements ClientModInitializer {
   public static final String MOD_ID = "astrax";
   private static KeyMapping openMenuKey;
   private static final Set<String> AVAILABLE = new HashSet<>();
   private static boolean packsRegistered;
   private static boolean startChecked;
   private static String lastSessionUuid;

   public static boolean isAvailable(StyleCatalog.Style style) {
      if (AstraBridge.isAstra(style)) {
         return AccessControl.isAllowed();
      }

      return !style.imported() && !CustomSkies.isCustom(style.packName()) ? AVAILABLE.contains(style.packName()) : AccessControl.isAllowed();
   }

   public static KeyMapping openMenuKey() {
      return openMenuKey;
   }

   public void onInitializeClient() {
      PackImporter.migrate();
      PackImporter.repairButtonBorders();
      if (AccessControl.isAllowed()) {
         registerPacks();
      }

      Category keyCategory = Category.register(Identifier.fromNamespaceAndPath("astrax", "main"));
      openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.astrax.open", Type.KEYSYM, -1, keyCategory));
      Zoom.register(keyCategory);
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("Zoom", Zoom::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("CustomCrosshair", CustomCrosshair::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("PreviewTextures", PreviewTextures::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("GlintColor", GlintColor::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("BlastGlint", BlastGlint::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("GrassColor", GrassColor::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("SkyPacks", SkyPacks::tick));
      registerModules(keyCategory);
      BlockRenderLayerMap.putBlocks(ChunkSectionLayer.CUTOUT, GlowOres.blocks());
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         restoreAfterStart(client);
         BreakColor.tick();

         while (com.astra.KeyCombo.consumeClick(openMenuKey)) {
            if (AccessControl.recheck()) {
               if (!packsRegistered) {
                  unlock(client);
                  StyleSwitcher.restoreRemembered(client);
               }

               AutoImport.run(client);
               StylesScreen menu = new StylesScreen(client.screen);
               client.setScreen((Screen)(ModConfig.get().tourDone ? menu : new TourScreen(menu)));
            } else {
               client.setScreen(new KeyScreen(client.screen));
            }
         }
      });
      Theme.apply(ModConfig.get());
      SpecialGuiElementRegistry.register(context -> new ModelPreviewRenderer(context.vertexConsumers()));
      KatanaTint.register();
      if (FabricLoader.getInstance().isDevelopmentEnvironment() && System.getProperty("astrax.devshot") != null) {

      }
   }

   private static boolean cosmeticsReady;

   /** Only the studio cosmetics (Wardrobe › More Cosmetics): drawing them on you and their motion. */
   public static void initCosmetics() {
      if (cosmeticsReady) {
         return;
      }

      cosmeticsReady = true;
      SpecialGuiElementRegistry.register(context -> new ModelPreviewRenderer(context.vertexConsumers()));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("Cosmetics 3D", Cosmetics::tickModels));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("CosmeticMotion", CosmeticMotion::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("PetMood", PetMood::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("PetWalk", PetWalk::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("PetExtras", PetExtras::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("CoverCape", CoverCape::tick));
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("FirstPersonPet", () -> FirstPersonPet.render(context.matrices(), context.commandQueue())));
      LivingEntityFeatureRendererRegistrationCallback.EVENT.register((LivingEntityFeatureRendererRegistrationCallback)(type, renderer, helper, context) -> {
         if (renderer instanceof AvatarRenderer<?> avatar) {
            helper.register(new CosmeticLayer(avatar));
         }
      });
   }

   private static void registerModules(Category keyCategory) {
      MediaHud.register(keyCategory);
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("MediaHud", MediaHud::tick));
      PauseMusic.register();
      PauseFigure.register();
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("Cosmetics 3D", Cosmetics::tickModels));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("CosmeticMotion", CosmeticMotion::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("PetMood", PetMood::tick));
      Seat.register(keyCategory);
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("Seat", Seat::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("PetWalk", PetWalk::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("WalkTrail", WalkTrail::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("PetExtras", PetExtras::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("GroundFx", GroundFx::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("DeathGhost", DeathGhost::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("PartnerHearts", PartnerHearts::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("CoverCape", CoverCape::tick));
      OnlineCosmetics.register();
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("OnlineCosmetics", OnlineCosmetics::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("BanCheck", BanCheck::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("ModUpdate", ModUpdate::tick));
      Emotes.register(keyCategory);
      GroupHint.register();
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("Emotes", Emotes::tick));
      Friends.register(keyCategory);
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("Friends", Friends::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("EmoteGames", EmoteGames::tick));
      Killstreak.register();
      CritEffects.register();
      TotemRings.register();
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("Killstreak", Killstreak::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("FpsCheck", FpsCheck::tick));
      FpsSaver.register(keyCategory);
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("FpsSaver", FpsSaver::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("FpsBooster", FpsBooster::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("EntityCull", EntityCull::tick));
      LoadingScreen.preload();
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("CobwebFrame", CobwebFrame::tick));
      HudToggles.register();
      HudElementRegistry.addFirst(
         Identifier.fromNamespaceAndPath("astrax", "sky_lighting"), (ctx, tick) -> Safe.run("RealSky Licht", () -> RealSky.renderLighting(ctx))
      );
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("AutoText", AutoText::tick));
      WorldRenderEvents.BEFORE_BLOCK_OUTLINE
         .register(
            (BeforeBlockOutline)(context, outline) -> !Safe.test(
               "BlockOverlay", () -> BlockOverlay.render(context.matrices(), context.commandQueue(), outline.pos(), outline.shape()), false
            )
         );
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("CobwebFrame", () -> CobwebFrame.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("RealSky", () -> RealSky.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> Safe.run("OwnSky", () -> OwnSky.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> Safe.run("Aurora", () -> Aurora.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("FirstPersonPet", () -> FirstPersonPet.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("TotemRings", () -> TotemRings.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("KillShow", () -> KillShow.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("GroundFx", () -> GroundFx.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> Safe.run("DeathGhost", () -> {
         DeathGhost.render(context.matrices(), context.commandQueue());
         EmoteGames.render(context.matrices(), context.commandQueue());
      }));
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("EmoteProps", () -> EmoteProps.render(context.matrices(), context.commandQueue())));
      WorldRenderEvents.AFTER_ENTITIES
         .register((AfterEntities)context -> Safe.run("PartnerHearts", () -> PartnerHearts.render(context.matrices(), context.commandQueue())));
      SoundStyles.refresh();
      LivingEntityFeatureRendererRegistrationCallback.EVENT.register((LivingEntityFeatureRendererRegistrationCallback)(type, renderer, helper, context) -> {
         if (renderer instanceof AvatarRenderer<?> avatar) {
            helper.register(new CosmeticLayer(avatar));
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("CrystalGlow", CrystalGlow::tick));
      ClientTickEvents.END_CLIENT_TICK.register(Safe.tick("HitColor", HitColor::tick));
   }

   private static void registerPacks() {
      if (!packsRegistered) {
         packsRegistered = true;
         ModContainer container = (ModContainer)FabricLoader.getInstance().getModContainer("astra").orElseThrow();
         Compat.registerPack(Identifier.fromNamespaceAndPath("astrax", "astra_antileak"), container, Component.literal("Astra Anti-Leak"));

         for (int level = 1; level <= 4; level++) {
            Compat.registerPack(
               Identifier.fromNamespaceAndPath("astrax", "astra_glowores_" + level), container, Component.literal("Astra Glowing Ores " + level)
            );
         }

         for (StyleCatalog.Style style : StyleCatalog.ALL) {
            if (!container.findPath("resourcepacks/" + style.packName()).isEmpty()) {
               AVAILABLE.add(style.packName());
               if (style.category() != StyleCatalog.Category.SKY || !SkyPacks.ENABLED) {
                  Compat.registerPack(
                     Identifier.fromNamespaceAndPath("astrax", style.packName()),
                     container,
                     Component.literal(style.category().label + ": " + style.label())
                  );
               }
            }
         }
      }
   }

   private static void restoreAfterStart(Minecraft client) {
      if (client.getOverlay() == null && client.getUser() != null) {
         if (startChecked) {
            if (AccessControl.isAllowed()) {
               return;
            }

            String now = AccessControl.sessionUuid();
            if (now == null || now.equals(lastSessionUuid)) {
               return;
            }

            lastSessionUuid = now;
         } else {
            startChecked = true;
            lastSessionUuid = AccessControl.sessionUuid();
         }

         if (AccessControl.recheck()) {
            if (!packsRegistered) {
               unlock(client);
            }

            StyleSwitcher.restoreRemembered(client);
            AntiLeak.sync(client);
            GlowOres.sync(client);
            AutoImport.run(client);
         }
      }
   }

   public static void accessChanged(Minecraft client) {
      if (!AccessControl.isAllowed()) {
         if (client.screen instanceof ScaledScreen && !(client.screen instanceof KeyScreen) || client.screen instanceof TourScreen) {
            client.setScreen(null);
         }

         StyleSwitcher.switchOffForBan(client);
      } else {
         boolean ready = packsRegistered || unlock(client);
         StyleSwitcher.restoreRemembered(client);
         AntiLeak.sync(client);
         GlowOres.sync(client);
         if (client.screen instanceof KeyScreen k) {
            k.unlocked(ready);
         }
      }
   }

   public static boolean unlock(Minecraft client) {
      registerPacks();
      client.getResourcePackRepository().reload();
      StyleCatalog.Style any = StyleCatalog.ALL.stream().filter(s -> isAvailable(s) && s.category() != StyleCatalog.Category.SKY).findFirst().orElse(null);
      return any == null || client.getResourcePackRepository().getPack(StyleSwitcher.packId(any)) != null;
   }
}
