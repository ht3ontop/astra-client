package com.astra.gametest;

import com.astra.Effects;
import com.astra.gui.AstraScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * ASTRA_ONLY=armorprev: the previews that show armour. The Armor Glint module page (two moments, to see the glint
 * move), the studio glint settings, the Looks armour style cards and the glint style cards.
 */
final class ArmorPreviewTest {
   private ArmorPreviewTest() {
   }

   private static void log(String s) {
      System.out.println("[astra-test] armorprev: " + s);
   }

   private static void waitLoaded(ClientGameTestContext context) {
      int ticks = 0;
      while (ticks < 300 && context.computeOnClient(c -> com.astra.looks.PreviewTextures.loadingForTest() + com.astra.studio.preview.PreviewTextures.loadingForTest()) > 0) {
         context.waitTicks(1);
         ticks++;
      }
      context.waitTicks(10);
   }

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         context.runOnClient(client -> {
            client.options.guiScale().set(2);
            client.options.inactivityFpsLimit().set(net.minecraft.client.InactivityFpsLimit.MINIMIZED);
            client.resizeDisplay();
            Effects.screenshotPreview = false;
         });
         context.waitTicks(20);

         // Armor Glint module page, glint on (default colours), two moments, then off, then other colours.
         int[][] colours = {{0xFF0000, 0x3D7BFF}, {0xFFB000, 0x40FF60}};
         String[] names = {"default", "custom"};
         for (int c = 0; c < colours.length; c++) {
            int[] col = colours[c];
            context.runOnClient(client -> {
               Effects.armorGlintBlast = true;
               Effects.armorGlintProt = true;
               Effects.armorGlintBlastColor = col[0];
               Effects.armorGlintProtColor = col[1];
               AstraScreen s = new AstraScreen(null);
               client.setScreen(s);
            });
            context.waitTicks(5);
            context.runOnClient(client -> log("module opened=" + ((AstraScreen)client.screen).openModuleForTest("Armor Glint")));
            context.waitTicks(20);
            context.takeScreenshot("armorprev-glint-" + names[c] + "-a");
            context.waitTicks(13);
            context.takeScreenshot("armorprev-glint-" + names[c] + "-b");
         }
         context.runOnClient(client -> {
            Effects.armorGlintBlast = false;
            Effects.armorGlintProt = false;
            Effects.armorGlintBlastColor = 0xFF0000;
            Effects.armorGlintProtColor = 0x3D7BFF;
            client.setScreen(new AstraScreen(null));
         });
         context.waitTicks(5);
         context.runOnClient(client -> ((AstraScreen)client.screen).openModuleForTest("Armor Glint"));
         context.waitTicks(20);
         context.takeScreenshot("armorprev-glint-off");

         // Studio: Settings > Glint, scrolled to the Blast Prot / Prot part.
         context.runOnClient(client -> {
            com.astra.studio.SettingsScreen s = new com.astra.studio.SettingsScreen(null);
            client.setScreen(s);
            try {
               var m = com.astra.studio.SettingsScreen.class.getDeclaredMethod("selectFeatureForTest", String.class, int.class);
               m.setAccessible(true);
               m.invoke(s, "glint", 0);
               var e = com.astra.studio.SettingsScreen.class.getDeclaredMethod("scrollToBottomForTest");
               e.setAccessible(true);
               e.invoke(s);
            } catch (ReflectiveOperationException ex) {
               log("studio glint page failed " + ex);
            }
         });
         context.waitTicks(30);
         context.takeScreenshot("armorprev-studio-glint");

         // Looks: armour style cards and glint style cards.
         com.astra.Category[] cats = {com.astra.Category.NETHERITE_HELMET, com.astra.Category.NETHERITE_CHESTPLATE, com.astra.Category.NETHERITE_LEGGINGS,
            com.astra.Category.DIAMOND_BOOTS, com.astra.Category.GLINT};
         for (com.astra.Category cat : cats) {
            context.runOnClient(client -> {
               if (!(client.screen instanceof AstraScreen)) {
                  client.setScreen(new AstraScreen(null));
               }
               ((AstraScreen)client.screen).showCategoryForTest(cat);
            });
            context.waitTicks(3);
            waitLoaded(context);
            context.takeScreenshot("armorprev-look-" + cat.name().toLowerCase());
         }
         context.runOnClient(client -> client.setScreen(null));
      }
   }
}
