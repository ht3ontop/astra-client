package com.astra.gametest;

import com.astra.HoldKeys;
import com.astra.MenuTheme;
import com.astra.Watermarks;
import com.astra.gui.AstraScreen;
import com.astra.gui.lab.Lab;
import com.mojang.blaze3d.platform.InputConstants;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * ASTRA_ONLY=wishes: the four client wishes. Watermarks on/off (owner / admin switch), module hold keys (Shulker Box
 * Tooltip and the others: key rows, clash mark, the key really used, saved and loaded), Style Combos first on the
 * Looks page, and Design colours in Glass / Graphite / Classic (before / after the fix, right away and after a reload).
 */
final class ClientWishesTest {
   private static final String[] LOOKS = {"glass", "graphite", "classic"};
   private static int failures;

   private ClientWishesTest() {
   }

   private static void log(String s) {
      System.out.println("[astra-test] wishes: " + s);
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         failures++;
      }
      log((ok ? "OK   " : "FAIL ") + what);
   }

   private static void look(ClientGameTestContext context, int l) {
      context.runOnClient(client -> {
         MenuTheme.menuLook = l;
         MenuTheme.save();
         Lab.forget("lab:");
      });
   }

   private static void resetColours(ClientGameTestContext context) {
      context.runOnClient(client -> {
         MenuTheme.apply(MenuTheme.PRESETS.stream().filter(p -> p.name().equals("Astra")).findFirst().orElseThrow());
         Lab.oldColorsForTest = false;
      });
   }

   /** Reads menu.json again, like a restart does. */
   private static void reloadTheme() {
      try {
         var f = MenuTheme.class.getDeclaredField("loaded");
         f.setAccessible(true);
         f.setBoolean(null, false);
      } catch (ReflectiveOperationException e) {
         throw new AssertionError(e);
      }
   }

   static void run(ClientGameTestContext context) {
      failures = 0;
      context.waitFor(client -> client.getOverlay() == null);
      context.runOnClient(client -> {
         com.astra.Effects.lagSpikeGuard = false;
         com.astra.Effects.screenshotPreview = false;
         client.getWindow().setWindowed(1280, 720);
         client.options.guiScale().set(2);
         client.resizeDisplay();
      });
      context.waitTicks(10);

      looksOrder(context);
      designColours(context);
      watermarksNoWorld(context);
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED));
         watermarksWorld(context);
         keys(context);
         // Design colour on the game's own buttons (pause menu): standard look, then the green accent.
         for (int c : new int[]{-1, 0x36E08A}) {
            context.runOnClient(client -> {
               resetDesign();
               if (c >= 0) {
                  MenuTheme.setAccent(c);
               }
               client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
            });
            context.waitTicks(20);
            context.takeScreenshot("wish4-pause-buttons-" + (c < 0 ? "default" : "green"));
         }
         // Design › Button colour (Purple) on the game's buttons, in Glass and in Classic.
         for (int l : new int[]{0, 2}) {
            context.runOnClient(client -> {
               resetDesign();
               MenuTheme.btnColor = 4;
               MenuTheme.menuLook = l;
               MenuTheme.save();
               client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
            });
            context.waitTicks(20);
            context.takeScreenshot("wish4-pause-buttons-purple-" + LOOKS[l]);
         }
         context.runOnClient(client -> resetDesign());
         context.runOnClient(client -> client.setScreen(null));
      }

      context.runOnClient(client -> {
         System.clearProperty("astra.testAdmin");
         Watermarks.setEnabled(true);
         resetDesign();
      });
      log("done, failures=" + failures);
   }

   private static void resetDesign() {
      MenuTheme.apply(MenuTheme.PRESETS.stream().filter(p -> p.name().equals("Astra")).findFirst().orElseThrow());
      MenuTheme.menuLook = 0;
      MenuTheme.save();
      Lab.oldColorsForTest = false;
   }

   // ---- Wish 3: Style Combos first on the Looks page ----
   private static void looksOrder(ClientGameTestContext context) {
      resetColours(context);
      for (int l : new int[]{0, 2}) {
         look(context, l);
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(5);
         context.runOnClient(client -> ((AstraScreen)client.screen).goNavForTest("LOOKS"));
         context.waitTicks(15);
         context.takeScreenshot("wish3-looks-" + LOOKS[l]);
      }
      context.runOnClient(client -> {
         java.util.List<String> looks = AstraScreen.moduleNames().stream()
            .filter(n -> com.astra.gui.MenuShell.groupOfForTest(n) != null)
            .filter(n -> {
               var g = com.astra.gui.MenuShell.groupOfForTest(n);
               return g == com.astra.Group.STYLE_COMBOS || g == com.astra.Group.OBSIDIAN;
            }).toList();
         check(!looks.isEmpty() && looks.get(0).equals("Style Combos"), "Style Combos comes before Obsidian in the Looks list: " + looks);
      });
   }

   // ---- Wish 4: Design colours ----
   private static void designColours(ClientGameTestContext context) {
      int green = 0x36E08A;
      for (int l = 0; l < 3; l++) {
         int lk = l;
         look(context, l);
         resetColours(context);
         context.setScreen(() -> new AstraScreen(null));
         context.waitTicks(5);
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("DESIGN", null));
         context.waitTicks(10);
         context.takeScreenshot("wish4-design-" + LOOKS[l] + "-0-default");
         // Pick the green accent (Design › Accent colour).
         context.runOnClient(client -> {
            MenuTheme.customAccent = green;
            MenuTheme.save();
         });
         context.waitTicks(6);
         context.takeScreenshot("wish4-design-" + LOOKS[l] + "-1-green-design-page");
         context.runOnClient(client -> ((AstraScreen)client.screen).showNavForTest("MODULES", "All"));
         if (l < 2) {
            // Before the fix: the Glass / Graphite menus kept their own colours.
            context.runOnClient(client -> Lab.oldColorsForTest = true);
            context.waitTicks(10);
            context.takeScreenshot("wish4-design-" + LOOKS[l] + "-2-green-BEFORE-fix");
            context.runOnClient(client -> Lab.oldColorsForTest = false);
         }
         context.waitTicks(10);
         context.takeScreenshot("wish4-design-" + LOOKS[l] + "-3-green-AFTER-fix");
         // A theme swatch (Design › Theme) and a style card (Design › Styles).
         context.runOnClient(client -> {
            MenuTheme.customAccent = -1;
            MenuTheme.set(MenuTheme.THEMES.get(Math.min(3, MenuTheme.THEMES.size() - 1)));
            ((AstraScreen)client.screen).showNavForTest("DESIGN", null);
         });
         context.waitTicks(10);
         context.takeScreenshot("wish4-design-" + LOOKS[l] + "-4-theme-swatch");

         // Every colour option, checked in numbers: right away and after reading menu.json again.
         context.runOnClient(client -> {
            int bad = 0;
            int n = 0;
            java.util.List<Runnable> picks = new java.util.ArrayList<>();
            java.util.List<String> names = new java.util.ArrayList<>();
            for (int i = 1; i < MenuTheme.ACCENTS.length; i++) {
               int c = MenuTheme.ACCENTS[i];
               picks.add(() -> {
                  MenuTheme.customAccent = c;
                  MenuTheme.save();
               });
               names.add("accent " + MenuTheme.ACCENT_NAMES[i]);
            }
            picks.add(() -> MenuTheme.setAccent(0x123ABC));
            names.add("custom colour #123ABC");
            for (MenuTheme.Palette p : MenuTheme.THEMES) {
               picks.add(() -> {
                  MenuTheme.customAccent = -1;
                  MenuTheme.set(p);
               });
               names.add("theme " + p.id());
            }
            for (MenuTheme.Style st : MenuTheme.STYLES) {
               picks.add(() -> MenuTheme.apply(st));
               names.add("style " + st.name());
            }
            for (MenuTheme.Preset pr : MenuTheme.PRESETS) {
               picks.add(() -> MenuTheme.apply(pr));
               names.add("preset " + pr.name());
            }
            for (int i = 0; i < picks.size(); i++) {
               picks.get(i).run();
               MenuTheme.menuLook = lk;
               int want = MenuTheme.accent() | 0xFF000000;
               // Glass / Graphite: the menu's accent is the picked one (unless the pick is the standard look).
               boolean ok = lk == 2 || !MenuTheme.themePicked() || (Lab.d().accent | 0xFF000000) == want;
               reloadTheme();
               int after = MenuTheme.accent() | 0xFF000000;
               boolean kept = after == want && (lk == 2 || !MenuTheme.themePicked() || (Lab.d().accent | 0xFF000000) == want);
               n++;
               if (!ok || !kept) {
                  bad++;
                  log("colour option " + names.get(i) + " in " + LOOKS[lk] + ": now=" + ok + " afterReload=" + kept
                     + String.format(" want=%08X menu=%08X reload=%08X", want, Lab.d().accent, after));
               }
            }
            check(bad == 0, LOOKS[lk] + ": " + n + " colour options take effect right away and after a reload (" + bad + " wrong)");
         });
      }
      resetColours(context);
      look(context, 0);
   }

   // ---- Wish 1: watermarks ----
   private static void watermarksNoWorld(ClientGameTestContext context) {
      context.runOnClient(client -> {
         System.clearProperty("astra.testAdmin");
         Watermarks.setEnabled(false);
         check(!Watermarks.allowed() && Watermarks.shown(), "a normal player can't switch watermarks off (the switch is ignored)");
         client.setScreen(new AstraScreen(null));
         ((AstraScreen)client.screen).showNavForTest("SETTINGS", null);
      });
      context.waitTicks(10);
      context.takeScreenshot("wish1-settings-normal-player");
      context.runOnClient(client -> {
         System.setProperty("astra.testAdmin", "true");
         Watermarks.setEnabled(true);
         check(Watermarks.allowed() && Watermarks.shown(), "admin: watermarks on");
         ((AstraScreen)client.screen).showNavForTest("SETTINGS", null);
      });
      context.waitTicks(10);
      context.takeScreenshot("wish1-settings-admin");
      for (boolean on : new boolean[]{true, false}) {
         String tag = on ? "on" : "off";
         context.runOnClient(client -> Watermarks.setEnabled(on));
         context.setScreen(TitleScreen::new);
         context.waitTicks(40);
         context.takeScreenshot("wish1-title-" + tag);
         context.setScreen(() -> new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(new TitleScreen()));
         context.waitTicks(20);
         context.takeScreenshot("wish1-menu-background-" + tag);
      }
      context.runOnClient(client -> {
         Watermarks.reloadForTest();
         check(!Watermarks.enabled(), "watermarks off is kept after reading the file again");
         Watermarks.setEnabled(true);
      });
   }

   private static void watermarksWorld(ClientGameTestContext context) {
      for (boolean on : new boolean[]{true, false}) {
         String tag = on ? "on" : "off";
         context.runOnClient(client -> {
            Watermarks.setEnabled(on);
            client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player));
         });
         context.waitTicks(15);
         context.takeScreenshot("wish1-inventory-" + tag);
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)));
         context.waitTicks(20);
         context.takeScreenshot("wish1-pause-" + tag);
      }
      context.runOnClient(client -> Watermarks.setEnabled(true));
   }

   // ---- Wish 2: module hold keys ----
   private static void keys(ClientGameTestContext context) {
      String[][] pages = {{"Shulker Box Tooltip", "shulker"}, {"Drop Guard", "dropguard"}, {"Inventory Tools", "invtools"}, {"AppleSkin", "appleskin"}, {"Tooltip Scroll", "tooltipscroll"}};
      context.runOnClient(client -> {
         com.astra.Effects.shulkerTooltip = true;
         com.astra.Effects.invTools = true;
         com.astra.Effects.invToolsLocks = true;
         com.astra.Effects.foodInfo = true;
         com.astra.Effects.foodTooltip = true;
         com.astra.Effects.foodTooltipAlways = false;
         com.astra.Effects.tooltipScroll = true;
         com.astra.Effects.dropGuard = true;
         for (KeyMapping k : new KeyMapping[]{HoldKeys.shulkerContents, HoldKeys.shulkerEverySlot, HoldKeys.shulkerHold, HoldKeys.invToolsLock,
            HoldKeys.dropGuardLock, HoldKeys.foodTooltip, HoldKeys.tooltipSideways}) {
            k.setKey(k.getDefaultKey());
         }
         KeyMapping.resetMapping();
         check(HoldKeys.shulkerHold.getDefaultKey().getValue() == com.astra.compat.Keys.of(341), "Shulker keep-in-place key defaults to Left Ctrl (the old key)");
         check(HoldKeys.shulkerContents.getDefaultKey().getValue() == com.astra.compat.Keys.of(340), "Shulker contents key defaults to Left Shift (the old key)");
         check(HoldKeys.dropGuardLock.getDefaultKey().getValue() == com.astra.compat.Keys.of(342), "Drop Guard lock key defaults to Left Alt (the old key)");
         check(HoldKeys.clash(HoldKeys.shulkerHold) == null, "a key on its default isn't marked");
      });
      for (String[] p : pages) {
         context.runOnClient(client -> {
            client.setScreen(new AstraScreen(null));
            log("page " + p[0] + " opened=" + ((AstraScreen)client.screen).openModuleForTest(p[0]));
         });
         context.waitTicks(12);
         context.takeScreenshot("wish2-keys-" + p[1] + "-default");
      }

      // Shulker Box Tooltip: keep-in-place from Left Ctrl to Left Shift (the user's example).
      context.runOnClient(client -> {
         HoldKeys.shulkerHold.setKey(InputConstants.getKey("key.keyboard.left.shift"));
         KeyMapping.resetMapping();
         client.options.save();
         String clash = HoldKeys.clash(HoldKeys.shulkerHold);
         check(clash != null && clash.contains("Sneak"), "Left Shift is marked as also used by: " + clash);
         client.setScreen(new AstraScreen(null));
         ((AstraScreen)client.screen).openModuleForTest("Shulker Box Tooltip");
      });
      context.waitTicks(12);
      context.takeScreenshot("wish2-keys-shulker-lshift");

      // The key really used, inside an inventory (where key mappings aren't updated by the game).
      context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
      context.waitTicks(5);
      boolean[] seen = new boolean[4];
      context.getInput().holdKey(340);
      context.waitTicks(3);
      context.runOnClient(client -> seen[0] = HoldKeys.down(HoldKeys.shulkerHold));
      context.getInput().releaseKey(340);
      context.getInput().holdKey(341);
      context.waitTicks(3);
      context.runOnClient(client -> seen[1] = HoldKeys.down(HoldKeys.shulkerHold));
      context.getInput().releaseKey(341);
      context.getInput().holdKey(344);
      context.waitTicks(3);
      context.runOnClient(client -> seen[2] = HoldKeys.down(HoldKeys.shulkerHold));
      context.getInput().releaseKey(344);
      context.waitTicks(3);
      context.runOnClient(client -> seen[3] = HoldKeys.down(HoldKeys.shulkerHold));
      check(seen[0], "Left Shift now keeps the shulker preview in place");
      check(!seen[1], "Left Ctrl no longer does");
      check(seen[2], "Right Shift counts too (other side of the same modifier)");
      check(!seen[3], "nothing held = off");

      // Saved in options.txt and loaded again.
      context.runOnClient(client -> {
         try {
            Path opts = client.gameDirectory.toPath().resolve("options.txt");
            String txt = Files.readString(opts);
            check(txt.contains("key_key.astra.hold.shulker_hold:key.keyboard.left.shift"), "options.txt has the new key");
         } catch (java.io.IOException e) {
            check(false, "options.txt readable: " + e);
         }
         HoldKeys.shulkerHold.setKey(HoldKeys.shulkerHold.getDefaultKey());
         KeyMapping.resetMapping();
         client.options.load();
         KeyMapping.resetMapping();
         check(HoldKeys.name(HoldKeys.shulkerHold).equals("Left Shift"), "after loading options.txt the key is " + HoldKeys.name(HoldKeys.shulkerHold));
         // Back to the old key.
         HoldKeys.shulkerHold.setKey(HoldKeys.shulkerHold.getDefaultKey());
         KeyMapping.resetMapping();
         client.options.save();
      });

      // Drop Guard lock key to Left Ctrl: also marked (Sprint).
      context.runOnClient(client -> {
         HoldKeys.dropGuardLock.setKey(InputConstants.getKey("key.keyboard.left.control"));
         KeyMapping.resetMapping();
         log("drop guard on Left Ctrl: clash=" + HoldKeys.clash(HoldKeys.dropGuardLock));
         client.setScreen(new AstraScreen(null));
         ((AstraScreen)client.screen).openModuleForTest("Drop Guard");
      });
      context.waitTicks(12);
      context.takeScreenshot("wish2-keys-dropguard-lctrl");
      context.runOnClient(client -> {
         HoldKeys.dropGuardLock.setKey(HoldKeys.dropGuardLock.getDefaultKey());
         KeyMapping.resetMapping();
         client.options.save();
      });
   }
}
