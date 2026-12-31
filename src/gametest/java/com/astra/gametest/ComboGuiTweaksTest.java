package com.astra.gametest;

import com.astra.Effects;
import com.astra.MenuTheme;
import com.astra.StyleCombos;
import com.astra.gui.AstraScreen;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * ASTRA_ONLY=combotweaks: Looks › GUI Tweaks are saved in a style combo and come back when it is used. Hotbar scale 4
 * (and the other GUI Tweaks) go into a combo, get changed, the combo puts them back; a combo saved before this (no
 * "gui_tweaks") leaves the current GUI Tweaks alone. Screenshots: the combo list, the GUI Tweaks page and the HUD
 * after the combo brought hotbar 4 back.
 */
final class ComboGuiTweaksTest {
   private static int failures;

   private ComboGuiTweaksTest() {
   }

   private static void log(String s) {
      System.out.println("[astra-test] combotweaks: " + s);
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         failures++;
      }
      log((ok ? "OK   " : "FAIL ") + what);
   }

   private static Path comboFile() {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("astra_style_combos.json");
   }

   static void run(ClientGameTestContext context) {
      failures = 0;
      context.waitFor(client -> client.getOverlay() == null);
      context.runOnClient(client -> {
         Effects.lagSpikeGuard = false;
         Effects.screenshotPreview = false;
         client.getWindow().setWindowed(1280, 720);
         client.options.guiScale().set(2);
         client.resizeDisplay();
      });
      context.waitTicks(10);

      double[] before = new double[5];
      boolean[] flags = new boolean[6];
      int[] ints = new int[2];
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            before[0] = Effects.guiHotbarScale;
            before[1] = Effects.guiHudScale;
            before[2] = Effects.guiChatScale;
            before[3] = Effects.guiInventoryScale;
            before[4] = Effects.guiMenuScale;
            flags[0] = Effects.guiNoBlur;
            flags[1] = Effects.guiDurability;
            flags[2] = Effects.guiEffects;
            flags[3] = Effects.leaveConfirm;
            flags[4] = Effects.pauseDisconnectUp;
            flags[5] = MenuTheme.menuBackdrop();
            ints[0] = Effects.guiEffectsSide;
            ints[1] = MenuTheme.pauseStyle;

            AstraScreen menu = new AstraScreen(null);
            client.setScreen(menu);
            menu.openGroup(com.astra.Group.STYLE_COMBOS);
         });
         context.waitTicks(5);

         // 1) hotbar 4 (and other GUI Tweaks) saved in a combo
         context.runOnClient(client -> {
            AstraScreen menu = (AstraScreen)client.screen;
            Effects.guiHotbarScale = 4.0;
            Effects.guiChatScale = 2.5;
            Effects.guiDurability = true;
            Effects.guiEffectsSide = 1;
            Effects.leaveConfirm = false;
            MenuTheme.pauseStyle = 1;
            StyleCombos.save("Hotbar Four", menu.comboSetup());
            check(StyleCombos.hasGuiTweaks("Hotbar Four"), "the new combo carries GUI Tweaks");
            String code = StyleCombos.shareCode("Hotbar Four");
            check(code != null && code.length() <= 16000, "share code fits the backend limit: " + (code == null ? -1 : code.length()));
            StyleCombos.reloadForTest();

            // 2) change them
            Effects.guiHotbarScale = 1.5;
            Effects.guiChatScale = 0;
            Effects.guiDurability = false;
            Effects.guiEffectsSide = 0;
            Effects.leaveConfirm = true;
            MenuTheme.pauseStyle = 0;

            // 3) load the combo the way the Use button does
            check(menu.applyCombo(StyleCombos.get("Hotbar Four")) >= 0, "combo applied");
            StyleCombos.applyCrosshairLook("Hotbar Four");
            check(StyleCombos.applyGuiTweaks("Hotbar Four"), "combo put GUI Tweaks back");
            check(Effects.guiHotbarScale == 4.0, "hotbar is 4 again: " + Effects.guiHotbarScale);
            check(Effects.guiChatScale == 2.5, "chat is 2.5 again: " + Effects.guiChatScale);
            check(Effects.guiDurability && Effects.guiEffectsSide == 1 && !Effects.leaveConfirm && MenuTheme.pauseStyle == 1,
               "the other GUI Tweaks are back: " + Effects.guiDurability + " " + Effects.guiEffectsSide + " " + Effects.leaveConfirm + " " + MenuTheme.pauseStyle);
         });

         // 4) a share code round trip (Community "Use"): an imported combo brings the GUI Tweaks along
         context.runOnClient(client -> {
            String code = StyleCombos.shareCode("Hotbar Four");
            String saved = StyleCombos.importCode("Shared Four", code);
            check(saved != null && StyleCombos.hasGuiTweaks(saved), "a shared combo keeps its GUI Tweaks");
            Effects.guiHotbarScale = 2.0;
            check(saved != null && StyleCombos.applyGuiTweaks(saved) && Effects.guiHotbarScale == 4.0, "shared combo brought hotbar 4 back: " + Effects.guiHotbarScale);
            if (saved != null) {
               StyleCombos.delete(saved);
            }
         });

         // 5) an old combo (no "gui_tweaks") leaves the GUI Tweaks alone
         context.runOnClient(client -> {
            AstraScreen menu = (AstraScreen)client.screen;
            try {
               com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(Files.readString(comboFile())).getAsJsonObject();
               com.google.gson.JsonObject old = root.getAsJsonObject("Hotbar Four").deepCopy();
               old.remove("gui_tweaks");
               root.add("Old Style Combo", old);
               Files.writeString(comboFile(), root.toString());
            } catch (Exception e) {
               throw new AssertionError(e);
            }
            StyleCombos.reloadForTest();
            check(!StyleCombos.hasGuiTweaks("Old Style Combo"), "the old combo has no GUI Tweaks");
            Effects.guiHotbarScale = 3.0;
            Effects.guiChatScale = 1.5;
            Effects.leaveConfirm = true;
            check(menu.applyCombo(StyleCombos.get("Old Style Combo")) >= 0, "old combo applied");
            StyleCombos.applyCrosshairLook("Old Style Combo");
            check(!StyleCombos.applyGuiTweaks("Old Style Combo"), "old combo reports no GUI Tweaks");
            check(Effects.guiHotbarScale == 3.0 && Effects.guiChatScale == 1.5 && Effects.leaveConfirm,
               "old combo left GUI Tweaks alone: " + Effects.guiHotbarScale + " " + Effects.guiChatScale + " " + Effects.leaveConfirm);
            StyleCombos.delete("Old Style Combo");

            // back to the combo for the screenshots
            check(StyleCombos.applyGuiTweaks("Hotbar Four") && Effects.guiHotbarScale == 4.0, "hotbar 4 back for the shots");
            menu.openGroup(com.astra.Group.STYLE_COMBOS);
         });
         context.waitTicks(10);
         context.takeScreenshot("combotweaks-1-combo-list");
         context.runOnClient(client -> ((AstraScreen)client.screen).openGroup(com.astra.Group.MOD_GUI_TWEAKS));
         context.waitTicks(10);
         context.takeScreenshot("combotweaks-2-gui-tweaks-hotbar-4");
         context.runOnClient(client -> client.setScreen(null));
         context.waitTicks(20);
         context.runOnClient(client -> check(com.astra.GuiScales.hotbar(client) > 1.01F, "the HUD draws the hotbar bigger: " + com.astra.GuiScales.hotbar(client)));
         context.takeScreenshot("combotweaks-3-hud-hotbar-4");

         // put everything back
         context.runOnClient(client -> {
            StyleCombos.delete("Hotbar Four");
            Effects.guiHotbarScale = before[0];
            Effects.guiHudScale = before[1];
            Effects.guiChatScale = before[2];
            Effects.guiInventoryScale = before[3];
            Effects.guiMenuScale = before[4];
            Effects.guiNoBlur = flags[0];
            Effects.guiDurability = flags[1];
            Effects.guiEffects = flags[2];
            Effects.leaveConfirm = flags[3];
            Effects.pauseDisconnectUp = flags[4];
            MenuTheme.menuBackdrop = flags[5];
            Effects.guiEffectsSide = ints[0];
            MenuTheme.pauseStyle = ints[1];
            MenuTheme.save();
            Effects.save();
         });
      }

      log(failures == 0 ? "ALL PASSED" : failures + " FAILED");
      if (failures > 0) {
         throw new AssertionError("combotweaks: " + failures + " checks failed");
      }
   }
}
