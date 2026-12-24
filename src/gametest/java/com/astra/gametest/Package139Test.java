package com.astra.gametest;

import com.astra.Easing;
import com.astra.EmoteFiles;
import com.astra.Emotes;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;

/** Astra 1.39: the new emote engine (easing, whole-body turns) and the emotes made in Blockbench. */
final class Package139Test {
   private Package139Test() {
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new AssertionError(what);
      }
   }

   static void run(ClientGameTestContext context) {
      context.runOnClient(client -> {
         check(Math.abs(Easing.apply("easeOutBack", 1.0F) - 1.0F) < 1.0E-4F && Easing.apply("easeOutBack", 0.7F) > 1.0F, "easeOutBack");
         check(Easing.apply("step", 0.5F) == 0.0F && Math.abs(Easing.apply("easeOutBounce", 1.0F) - 1.0F) < 1.0E-4F, "step / bounce");
         check(EmoteFiles.emotes().size() >= 10, "file emotes: " + EmoteFiles.emotes().size());
         for (String id : new String[]{"backflip", "breakdance", "pirouette", "bigwave", "cartwheel", "victory"}) {
            check(Emotes.byId(id) != null && EmoteFiles.get(id) != null, "emote missing: " + id);
         }

         // The backflip really turns the whole body (root part) half way through, and lifts it.
         PlayerModel m = new PlayerModel(client.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
         // the remade backflip (Nov 30) turns over between 1.1 s and 1.75 s
         Emotes.poseAt(m, Emotes.byId("backflip"), 1.45F);
         float turn = m.root().xRot;
         check(Math.abs(turn) > 1.0F, "backflip root turn: " + turn);
         m.root().resetPose();
         Emotes.poseAt(m, Emotes.byId("pirouette"), 1.4F);
         check(Math.abs(m.root().yRot) > 1.0F, "pirouette spin: " + m.root().yRot);
         System.out.println("[astra-test] emote engine: backflip turn " + turn + ", pirouette spin " + m.root().yRot);
         client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
         client.player.setXRot(0.0F);
      });

      String[][] shots = {{"backflip", "12", "20"}, {"breakdance", "20", "26"}, {"pirouette", "16", "30"}, {"bigwave", "10", "15"},
         {"cartwheel", "14", "22"}, {"victory", "13", "40"}, {"floss", "20", "26"}};
      for (String[] shot : shots) {
         String id = shot[0];
         context.runOnClient(client -> Emotes.play(Emotes.byId(id)));
         context.waitTicks(Integer.parseInt(shot[1]));
         context.takeScreenshot("astra-139-emote-" + id + "-a");
         context.waitTicks(Integer.parseInt(shot[2]) - Integer.parseInt(shot[1]));
         context.takeScreenshot("astra-139-emote-" + id + "-b");
         context.runOnClient(client -> Emotes.stop());
         context.waitTicks(10);
      }

      context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
      System.out.println("[astra-test] package 1.39 ok");
   }
}
