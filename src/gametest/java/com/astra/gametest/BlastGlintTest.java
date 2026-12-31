package com.astra.gametest;

import com.astra.Effects;
import com.astra.gui.AstraScreen;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;

/**
 * ASTRA_ONLY=blastglint: Steady Blast Protection glow. Armour stands in Blast Prot netherite / diamond / iron / gold /
 * chainmail / leather and one in Unbreaking netherite (Minecraft's glint, for comparison), several frames over a few seconds with the steady glow off
 * (before) and on (after), then the Armor Glint module preview in both.
 */
final class BlastGlintTest {
   private BlastGlintTest() {
   }

   private static void log(String s) {
      System.out.println("[astra-test] blastglint: " + s);
   }

   private static String item(String id, String ench) {
      return "minecraft:" + id + "[enchantments={\"minecraft:" + ench + "\":4}]";
   }

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         sp.getClientWorld().waitForChunksRender();
         var server = sp.getServer();
         server.runCommand("time set noon");
         server.runCommand("tp @a 0.5 -60 -2.0 0 8");
         // one stand per material, left to right as seen from the player: netherite, diamond, iron, gold, chainmail,
         // leather (undyed), then Unbreaking netherite (Minecraft's glint, for comparison); chestplates with a lapis trim
         String[][] stands = {
            {"3.2", "bg_neth", "netherite", "blast_protection"},
            {"2.3", "bg_dia", "diamond", "blast_protection"},
            {"1.4", "bg_iron", "iron", "blast_protection"},
            {"0.5", "bg_gold", "golden", "blast_protection"},
            {"-0.4", "bg_chain", "chainmail", "blast_protection"},
            {"-1.3", "bg_leather", "leather", "blast_protection"},
            {"-2.2", "bg_cmp", "netherite", "unbreaking"}
         };
         for (String[] s : stands) {
            server.runCommand("summon armor_stand " + s[0] + " -60 2.5 {Tags:[\"" + s[1] + "\"],Rotation:[180f,0f],ShowArms:1b,NoGravity:1b}");
            String[] slots = {"head", "chest", "legs", "feet"};
            String[] parts = {"helmet", "chestplate", "leggings", "boots"};
            for (int i = 0; i < 4; i++) {
               String it = item(s[2] + "_" + parts[i], s[3]);
               if (i == 1) {
                  it = it.substring(0, it.length() - 1) + ",trim={pattern:\"minecraft:sentry\",material:\"minecraft:lapis\"}]";
               }
               server.runCommand("item replace entity @e[tag=" + s[1] + ",limit=1] armor." + slots[i] + " with " + it);
            }
         }
         // the player too: Blast Prot chest + legs, a Sharpness sword
         server.runCommand("item replace entity @a armor.chest with " + item("diamond_chestplate", "blast_protection"));
         server.runCommand("item replace entity @a armor.legs with " + item("diamond_leggings", "blast_protection"));
         server.runCommand("item replace entity @a armor.head with " + item("diamond_helmet", "unbreaking"));
         server.runCommand("item replace entity @a weapon.mainhand with " + item("diamond_sword", "sharpness"));
         context.runOnClient(client -> {
            Effects.screenshotPreview = false;
            Effects.armorGlintBlast = true;
            Effects.armorGlintBlastColor = 0xFF0000;
            Effects.armorGlintProt = false;
            client.options.hideGui = true;
            client.options.setCameraType(CameraType.FIRST_PERSON);
         });
         context.waitTicks(40);

         for (boolean steady : new boolean[]{false, true}) {
            String tag = steady ? "after" : "before";
            server.runCommand("tp @a 0.5 -60 -2.0 0 8");
            context.runOnClient(client -> {
               com.astra.ScreenGuard.input();
               client.setScreen(null);
               Effects.armorGlintBlastSteady = steady;
               client.options.hideGui = true;
               client.options.setCameraType(CameraType.FIRST_PERSON);
               client.player.setYRot(0.0F);
               client.player.setXRot(8.0F);
            });
            context.waitTicks(10);
            for (int f = 0; f < 4; f++) {
               context.takeScreenshot("blastglint-" + tag + "-stands-" + f);
               context.waitTicks(20);
            }
            // the player away from the stands, facing north: the front camera has nothing in its way
            server.runCommand("tp @a 9.5 -60 0.5 180 0");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(15);
            for (int f = 0; f < 2; f++) {
               context.takeScreenshot("blastglint-" + tag + "-player-" + f);
               context.waitTicks(20);
            }
            context.runOnClient(client -> {
               client.options.setCameraType(CameraType.FIRST_PERSON);
               client.options.hideGui = false;
               client.setScreen(new AstraScreen(null));
            });
            context.waitTicks(5);
            context.runOnClient(client -> log(tag + " module opened=" + ((AstraScreen)client.screen).openModuleForTest("Armor Glint")));
            context.waitTicks(20);
            context.takeScreenshot("blastglint-" + tag + "-preview-0");
            context.waitTicks(20);
            context.takeScreenshot("blastglint-" + tag + "-preview-1");
         }
         context.runOnClient(client -> {
            com.astra.ScreenGuard.input();
            client.setScreen(null);
            client.options.hideGui = false;
            Effects.armorGlintBlast = false;
            Effects.armorGlintBlastSteady = false;
         });
      }
   }
}
