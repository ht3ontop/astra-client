package com.astra.gametest;

import com.astra.Cosmetics;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;

/** Astra 1.37.0: the new capes with their animations, the straw hat and the back cosmetics. */
final class Package137Test {
   private Package137Test() {
   }

   static void run(ClientGameTestContext context) {
      // The 1.37 server cosmetics (capes 9018 / 9070, straw hat 9195, backs 9600-9602) are gone from the catalog
      // (the backend now lists only Minecraft capes): built-in capes, the Straw Hat 9908 and back items 9913-9915.
      int[] capes = {9048, 9074, 9075, 9067, 9077, 9078, 9079};
      int[] backs = {9913, 9914, 9915, 9913, 9914, 9915, 9914};
      context.runOnClient(client -> {
         for (int id : new int[]{9048, 9079, 9908, 9913, 9914, 9915}) {
            if (Cosmetics.byId(id) == null) {
               throw new AssertionError("cosmetic missing: " + id);
            }
         }

         Cosmetics.pick("wings", 0);
         Cosmetics.pick("aura", 0);
         Cosmetics.pick("trail", 0);
         Cosmetics.pick("hat", 9908);
         client.player.setXRot(0.0F);
      });
      for (int i = 0; i < capes.length; i++) {
         int cape = capes[i];
         int back = backs[i];
         context.runOnClient(client -> {
            Cosmetics.pick("cape", cape);
            Cosmetics.pick("back", back);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(i == 0 ? 60 : 25);
         context.takeScreenshot("astra-137-cape-" + cape + "-back-" + back);
      }

      // Wind chimes move: two pictures a moment apart.
      context.runOnClient(client -> Cosmetics.pick("cape", 9075));
      context.waitTicks(25);
      context.takeScreenshot("astra-137-chimes-a");
      context.waitTicks(12);
      context.takeScreenshot("astra-137-chimes-b");
      for (int back : new int[]{9914, 9915}) {
         context.runOnClient(client -> {
            Cosmetics.pick("cape", 0);
            Cosmetics.pick("back", back);
            client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         });
         context.waitTicks(15);
         context.takeScreenshot("astra-137-nocape-" + back);
      }

      for (int back : new int[]{9913, 9914, 9915}) {
         context.runOnClient(client -> {
            Cosmetics.pick("back", back);
            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         });
         context.waitTicks(15);
         context.takeScreenshot("astra-137-front-" + back);
      }

      context.runOnClient(client -> {
         Cosmetics.pick("cape", 0);
         Cosmetics.pick("hat", 0);
         Cosmetics.pick("back", 0);
         client.options.setCameraType(CameraType.FIRST_PERSON);
      });

      // The silly emotes (1.37.3), from the front.
      for (String em : new String[]{"jellylegs", "tpanic", "balloon", "owlhead", "windmill", "stilts", "dabspam", "sneeze"}) {
         context.runOnClient(client -> {
            if (com.astra.Emotes.byId(em) == null) {
               throw new AssertionError("emote missing: " + em);
            }

            client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            com.astra.Emotes.play(com.astra.Emotes.byId(em));
         });
         context.waitTicks(em.equals("balloon") || em.equals("stilts") ? 60 : 24);
         context.takeScreenshot("astra-137-emote-" + em);
         context.runOnClient(client -> com.astra.Emotes.stop());
         context.waitTicks(4);
      }

      context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

      // Toggle Sprint Display: toggle sprint on -> "[Sprinting (Toggled)]", both styles.
      boolean[] toggleWas = new boolean[1];
      context.runOnClient(client -> {
         toggleWas[0] = client.options.toggleSprint().get();
         client.options.toggleSprint().set(true);
         if (!client.options.keySprint.isDown()) {
            client.options.keySprint.setDown(true);
         }

         com.astra.Effects.sprintDisplay = true;
         com.astra.Effects.sprintDisplayStyle = 0;
         String t = com.astra.SprintDisplay.text(client);
         if (!"Sprinting (Toggled)".equals(t)) {
            throw new AssertionError("toggle sprint display: " + t);
         }
      });
      context.waitTicks(2);
      context.takeScreenshot("astra-137-sprint-display-text");
      context.runOnClient(client -> com.astra.Effects.sprintDisplayStyle = 1);
      context.waitTicks(2);
      context.takeScreenshot("astra-137-sprint-display-icon");
      context.runOnClient(client -> {
         if (client.options.keySprint.isDown()) {
            client.options.keySprint.setDown(true);
         }

         client.options.keySprint.setDown(false);
         client.options.toggleSprint().set(toggleWas[0]);
         com.astra.Effects.sprintDisplay = false;
         com.astra.Effects.sprintDisplayStyle = 0;
      });
      System.out.println("[astra-test] package 1.37 ok");
   }
}
