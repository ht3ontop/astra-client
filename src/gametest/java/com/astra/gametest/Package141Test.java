package com.astra.gametest;

import com.astra.Effects;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Astra 1.41: Keystrokes Overlay, CPS Counter, Advanced Reach Display, Crosshair Addons, emote pages, RPC. */
final class Package141Test {
   private Package141Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context) {
      context.runOnClient(client -> {
         // CPS Counter counts presses from the mouse handler, a second long.
         for (int i = 0; i < 7; i++) {
            com.astra.HudMods.onButton(0, 1);
            com.astra.HudMods.onButton(0, 0);
         }

         com.astra.HudMods.onButton(1, 1);
         check(com.astra.HudMods.leftCps() == 7 && com.astra.HudMods.rightCps() == 1, "cps: " + com.astra.HudMods.leftCps() + " | " + com.astra.HudMods.rightCps());
         // Reach: cut off, not rounded.
         Effects.reachDecimals = 2;
         check(com.astra.HudMods.class != null && "2.99".equals(formatForTest(2.999)), "reach format: " + formatForTest(2.999));
         Effects.keyOverlay = true;
         Effects.keyOverlayLayout = 3;
         Effects.keyOverlayTheme = 3;
         Effects.keyOverlayAccent = com.astra.HudMods.THEME_ACCENT[3];
         Effects.cpsCounter = true;
         Effects.cpsLabel = true;
         Effects.reachDisplay = true;
         Effects.reachAvg = true;
         Effects.xhairAddons = true;
         Effects.xhairElytra = true;
         client.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
         client.player.setXRot(10.0F);
      });
      context.waitTicks(5);
      context.takeScreenshot("astra-141-hud-mods-tryhard-lunar");
      for (int theme = 0; theme < 3; theme++) {
         int t = theme;
         context.runOnClient(client -> {
            Effects.keyOverlayLayout = t == 0 ? 0 : 2;
            Effects.keyOverlayTheme = t;
            Effects.keyOverlayAccent = com.astra.HudMods.THEME_ACCENT[t];
            Effects.keyOverlayScale = t == 0 ? 0.6F : 1.0F;
         });
         context.waitTicks(3);
         context.takeScreenshot("astra-141-keystrokes-" + com.astra.HudMods.THEMES[t].toLowerCase(java.util.Locale.ROOT));
      }

      // Crosshair Addons sit exactly on the crosshair, also with GUI Tweaks > Crosshair size 2.
      for (int size : new int[]{0, 2, 4}) {
         int sz = size;
         context.runOnClient(client -> {
            Effects.keyOverlay = false;
            Effects.cpsCounter = false;
            Effects.reachDisplay = false;
            com.astra.CrosshairAddons.showAllForTest = true;
            com.astra.AstraConfig.setCrosshairSizeForTest(sz);
         });
         context.waitTicks(3);
         context.takeScreenshot("astra-141-crosshair-addons-size" + sz);
      }

      context.runOnClient(client -> {
         com.astra.CrosshairAddons.showAllForTest = false;
         com.astra.AstraConfig.setCrosshairSizeForTest(0);
      });
      context.runOnClient(client -> {
         Effects.keyOverlay = false;
         Effects.cpsCounter = false;
         Effects.reachDisplay = false;
         Effects.xhairAddons = false;
         Effects.keyOverlayScale = 1.0F;
         check(com.astra.Emotes.PAGES == 10, "emote pages");
         check((Object)client instanceof com.astra.mixin.FastQuitMinecraftAccessor, "fastquit mixins");
         check(com.astra.BetterScreens.class != null && com.astra.HudMods.cpsOn() == false, "modules off");
         System.out.println("[astra-test] package 1.41 ok");
      });
   }

   private static String formatForTest(double v) {
      try {
         var m = com.astra.HudMods.class.getDeclaredMethod("format", double.class);
         m.setAccessible(true);
         return (String)m.invoke(null, v);
      } catch (ReflectiveOperationException e) {
         throw new RuntimeException(e);
      }
   }
}
