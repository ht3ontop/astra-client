package com.astra.gametest;

import com.astra.Effects;
import com.astra.TierLists;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/** Astra 1.38: tiers, shulker preview + tooltip, anchor optimizer, block overlay, FPS limits, Sodium page. */
final class Package138Test {
   private Package138Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static ItemStack shulker() {
      ItemStack box = new ItemStack(Items.SHULKER_BOX);
      box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(
         new ItemStack(Items.TOTEM_OF_UNDYING), new ItemStack(Items.END_CRYSTAL).copyWithCount(64), new ItemStack(Items.END_CRYSTAL).copyWithCount(64),
         new ItemStack(Items.OBSIDIAN).copyWithCount(64), new ItemStack(Items.ENCHANTED_GOLDEN_APPLE).copyWithCount(12), new ItemStack(Items.RESPAWN_ANCHOR).copyWithCount(32),
         new ItemStack(Items.GLOWSTONE).copyWithCount(64), new ItemStack(Items.ENDER_PEARL).copyWithCount(16), new ItemStack(Items.TOTEM_OF_UNDYING))));
      return box;
   }

   static void run(ClientGameTestContext context) {
      // --- Tier Tagger + Tiers: name decoration, profile screen in every icon style ---------------
      UUID id = UUID.fromString("8d3f2a4e-1b2c-4d5e-8f60-0123456789ab");
      String body = "{\"name\":\"AstraTest\",\"region\":\"NA\",\"points\":295,\"overall\":2,\"rankings\":{"
         + "\"vanilla\":{\"tier\":1,\"pos\":0,\"peak_tier\":1,\"peak_pos\":0,\"retired\":false},"
         + "\"smp\":{\"tier\":1,\"pos\":0,\"retired\":false},\"sword\":{\"tier\":1,\"pos\":1,\"retired\":false},"
         + "\"pot\":{\"tier\":1,\"pos\":1,\"retired\":false},\"uhc\":{\"tier\":1,\"pos\":1,\"retired\":true},"
         + "\"axe\":{\"tier\":2,\"pos\":1,\"retired\":true},\"nethop\":{\"tier\":2,\"pos\":1,\"retired\":true},"
         + "\"mace\":{\"tier\":3,\"pos\":0,\"peak_tier\":2,\"peak_pos\":0,\"retired\":false}}}";
      TierLists.Profile profile = TierLists.parseForTest(body);
      context.runOnClient(client -> {
         check(profile.rankings().size() == 8 && "NA".equals(profile.region()) && profile.points() == 295, "tier parse: " + profile);
         TierLists.MCTIERS.putForTest(id, profile);
         TierLists.PVPTIERS.putForTest(id, profile);
         Effects.tierTagger = true;
         Effects.tiers = true;
         Effects.tierTaggerMode = "vanilla";
         Effects.tiersDisplay = 0;
         String s = TierLists.decorate(id, net.minecraft.network.chat.Component.literal("AstraTest"), false).getString();
         check(s.contains("HT1 | AstraTest") && s.contains("AstraTest | "), "tier name: " + s);
         System.out.println("[astra-test] tier name: " + s);
      });
      for (int style = 0; style < 3; style++) {
         int st = style;
         context.runOnClient(client -> Effects.tierIconStyle = st);
         context.setScreen(() -> com.astra.gui.TierProfileScreen.forTest(TierLists.MCTIERS, "AstraTest", id, profile));
         context.waitTicks(4);
         context.takeScreenshot("astra-138-tier-profile-" + TierLists.ICON_STYLES[style].toLowerCase(java.util.Locale.ROOT));
      }

      context.setScreen(() -> null);
      context.runOnClient(client -> {
         Effects.tierIconStyle = 2;
         Effects.tiers = false;
      });

      // --- Shulker Box Tooltip + Simple Shulker Preview -------------------------------------------
      context.runOnClient(client -> {
         Effects.shulkerTooltip = true;
         Effects.shulkerPreview = true;
         com.astra.ShulkerTooltip.testKeys = 0;
         List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
         com.astra.ShulkerTooltip.onTooltip(shulker(), lines);
         String flat = lines.stream().map(net.minecraft.network.chat.Component::getString).reduce("", (a, b) -> a + "|" + b);
         check(flat.contains("Shift"), "shulker hint: " + flat);
      });
      context.setScreen(() -> new TooltipTestScreen(shulker()));
      context.waitTicks(3);
      context.takeScreenshot("astra-138-shulker-tooltip-hint");
      context.runOnClient(client -> com.astra.ShulkerTooltip.testKeys = 1);
      context.waitTicks(3);
      context.takeScreenshot("astra-138-shulker-tooltip-compact");
      context.runOnClient(client -> com.astra.ShulkerTooltip.testKeys = 2);
      context.waitTicks(3);
      context.takeScreenshot("astra-138-shulker-tooltip-full");
      context.runOnClient(client -> {
         com.astra.ShulkerTooltip.testKeys = 0;
         client.player.getInventory().setItem(0, shulker());
         client.player.getInventory().setItem(1, new ItemStack(Items.SHULKER_BOX));
         client.player.getInventory().setSelectedSlot(2);
      });
      context.setScreen(() -> null);
      context.waitTicks(3);
      context.takeScreenshot("astra-138-shulker-preview-hotbar");

      // --- HerosAnchorOptimizer: the fake anchor block is there ------------------------------------
      context.runOnClient(client -> check(BuiltInRegistries.BLOCK.containsKey(Identifier.fromNamespaceAndPath("astra", "fake_anchor")), "fake anchor block"));

      // --- Block Overlay (Simple Block Overlay behaviour) ------------------------------------------
      context.runOnClient(client -> {
         Effects.blockOverlay = true;
         Effects.blockFillChroma = true;
         Effects.blockOutlineChroma = false;
         client.player.setXRot(60.0F);
         client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-138-block-overlay");
      context.runOnClient(client -> {
         Effects.blockFillChroma = false;
         client.player.setXRot(0.0F);
      });

      // --- FPS limits (Sodium "Astra FPS" page) ----------------------------------------------------
      context.runOnClient(client -> {
         Effects.perfParticleAmount = 0;
         check(com.astra.PerfLimits.dropParticle(null), "particle amount 0 drops");
         Effects.perfParticleAmount = 100;
         boolean sodium = FabricLoader.getInstance().isModLoaded("sodium");
         boolean page = FabricLoader.getInstance().getEntrypointContainers("sodium:config_api_user", Object.class).stream()
            .anyMatch(c -> c.getProvider().getMetadata().getId().equals("astra"));
         check(page, "sodium page entrypoint");
         System.out.println("[astra-test] sodium loaded: " + sodium);
         if (sodium) {
            client.setScreen(new net.minecraft.client.gui.screens.options.VideoSettingsScreen(null, client, client.options));
         }
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-138-sodium-video");
      context.setScreen(() -> null);
      System.out.println("[astra-test] package 1.38 ok");
   }
}
