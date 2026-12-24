package com.astra.gametest;

import com.astra.Effects;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.54: screenshot preview (better card, click / key opens it), crosshair addons with the user's GUI scales. */
final class Package154Test {
   private Package154Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      // crosshair addons with the GUI scales of the bug report (HUD 2, hotbar 3, inventory 4, chat 2, crosshair size 2 and 3)
      context.runOnClient(client -> {
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
         client.player.setXRot(0.0F);
         Effects.xhairAddons = true;
         Effects.guiHotbarScale = 3.0F;
         Effects.guiInventoryScale = 4.0F;
         Effects.guiChatScale = 2.0F;
         Effects.guiMenuScale = 2.0F;
         com.astra.CrosshairAddons.showAllForTest = true;
      });
      for (int size : new int[]{2, 3}) {
         int sz = size;
         context.runOnClient(client -> com.astra.AstraConfig.setCrosshairSizeForTest(sz));
         context.waitTicks(3);
         context.takeScreenshot("astra-154-xhair-size" + sz);
         context.runOnClient(client -> client.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false)));
         context.waitTicks(3);
         context.takeScreenshot("astra-154-xhair-size" + sz + "-chat");
         context.runOnClient(client -> client.setScreen(null));
         context.waitTicks(2);
      }

      // icons moved under the crosshair and bigger (Position / Size)
      context.runOnClient(client -> {
         com.astra.AstraConfig.setCrosshairSizeForTest(2);
         Effects.xhairIconY = 12;
         Effects.xhairIconScale = 1.5F;
      });
      context.waitTicks(3);
      context.takeScreenshot("astra-154-xhair-moved");
      context.runOnClient(client -> {
         Effects.xhairIconY = 0;
         Effects.xhairIconScale = 1.0F;
      });

      // screenshot preview: a better card, Y opens it in game, a click opens it from a menu
      java.nio.file.Path shot = context.takeScreenshot("astra-154-sample");
      context.runOnClient(client -> {
         try {
            com.astra.ScreenshotTool.showForTest(shot, true);
         } catch (java.io.IOException e) {
            throw new AssertionError(e);
         }
         check(com.astra.Effects.screenshotCopy, "copying screenshots isn't on by default");
         // the folder watcher would pick up this test's own screenshots and show them instead
         com.astra.Effects.screenshotCopy = false;
         com.astra.Effects.screenshotPreview = false;
      });
      context.waitTicks(10);
      context.takeScreenshot("astra-154-preview-card");
      context.runOnClient(client -> {
         check(com.astra.ScreenshotTool.previewShown(), "preview not shown");
         com.astra.ScreenshotTool.openShown();
         check(client.screen instanceof com.astra.gui.ScreenshotsScreen s && shot.equals(s.openForTest()), "key didn't open the screenshot: " + client.screen);
      });
      context.waitTicks(10);
      context.takeScreenshot("astra-154-opened");
      // from a menu: click on the card
      context.runOnClient(client -> {
         client.setScreen(new net.minecraft.client.gui.screens.ChatScreen("", false));
         try {
            com.astra.ScreenshotTool.showForTest(shot, true);
         } catch (java.io.IOException e) {
            throw new AssertionError(e);
         }
      });
      context.waitTicks(10);
      context.takeScreenshot("astra-154-preview-in-chat");
      context.runOnClient(client -> {
         int[] r = com.astra.ScreenshotTool.rectForTest();
         check(r != null, "no preview over the chat");
         check(!com.astra.ScreenshotTool.click(r[0] - 5, r[1] - 5), "a click next to the card opened it");
      });
      context.waitTicks(2);
      context.runOnClient(client -> {
         int[] r = com.astra.ScreenshotTool.rectForTest();
         if (!(client.screen instanceof com.astra.gui.ScreenshotsScreen)) {
            // click the card where it is (screen pixels -> gui pixels)
            com.astra.ScreenshotTool.click((r[0] + r[2]) / 2.0, (r[1] + r[3]) / 2.0);
         }
      });
      context.waitTicks(5);
      context.runOnClient(client -> {
         check(client.screen instanceof com.astra.gui.ScreenshotsScreen s && shot.equals(s.openForTest()), "click didn't open the screenshot: " + client.screen);
         client.setScreen(null);
         com.astra.Effects.screenshotCopy = true;
         com.astra.Effects.screenshotPreview = true;
      });
      context.waitTicks(5);

      context.runOnClient(client -> {
         com.astra.CrosshairAddons.showAllForTest = false;
         com.astra.AstraConfig.setCrosshairSizeForTest(0);
         Effects.guiHotbarScale = 0.0F;
         Effects.guiInventoryScale = 0.0F;
         Effects.guiChatScale = 0.0F;
         Effects.guiMenuScale = 0.0F;
         Effects.xhairAddons = false;
      });
      context.waitTicks(3);
      System.out.println("[astra-test] package 1.54 ok");
   }
}
