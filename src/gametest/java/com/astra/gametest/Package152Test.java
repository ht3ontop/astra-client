package com.astra.gametest;

import com.astra.Cosmetics;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Astra 1.52: cape over a backpack while another mod cancels the vanilla cape - must not leave the pose on ("Pose stack not empty"). */
final class Package152Test {
   private Package152Test() {
   }

   static void run(ClientGameTestContext context, TestSingleplayerContext sp) {
      context.runOnClient(client -> {
         // (back 9603 and cape 9018 are gone from the catalog: Twin Katanas and the Storm cape instead)
         Cosmetics.pick("back", 9913);
         Cosmetics.pick("cape", 9048);
         client.options.hideGui = true;
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         CapeCancelFlag.cancel = true;
      });
      context.waitTicks(40);
      context.takeScreenshot("astra-152-cape-cancelled");
      context.runOnClient(client -> CapeCancelFlag.cancel = false);
      context.waitTicks(10);
      context.takeScreenshot("astra-152-cape-over-back");
      context.runOnClient(client -> {
         Cosmetics.pick("back", 0);
         Cosmetics.pick("cape", 0);
         client.options.hideGui = false;
         client.options.setCameraType(CameraType.FIRST_PERSON);
      });
      System.out.println("[astra-test] package 1.52 ok");
   }
}
