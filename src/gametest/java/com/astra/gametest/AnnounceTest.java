package com.astra.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * ASTRA_ONLY=announce: Astra team messages as they arrive from the backend's friends poll (faked, no network): an
 * admin announcement, then a private message and a token grant notice. Each id shows once (the next poll lists them
 * again and must not repeat them).
 */
final class AnnounceTest {
   private AnnounceTest() {
   }

   private static JsonObject msg(String id, String text, String name, String kind) {
      JsonObject a = new JsonObject();
      a.addProperty("id", id);
      a.addProperty("text", text);
      a.addProperty("name", name);
      if (kind != null) {
         a.addProperty("kind", kind);
      }

      return a;
   }

   static void run(ClientGameTestContext context) {
      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         String run = Long.toHexString(System.nanoTime());
         int[] n = new int[3];
         context.runOnClient(client -> {
            client.gui.getChat().clearMessages(false);
            n[0] = com.astra.AstraAdmin.shownForTest;
            JsonArray ann = new JsonArray();
            ann.add(msg("a" + run, "Server maintenance tonight at 22:00 - Astra will be back after 10 minutes.", "NailDemolisher99", null));
            com.astra.AstraAdmin.received(ann, null);
            com.astra.AstraAdmin.received(ann, null); // the next poll lists it again
         });
         context.waitTicks(10);
         context.runOnClient(client -> n[1] = com.astra.AstraAdmin.shownForTest - n[0]);
         context.takeScreenshot("announce-chat");
         context.runOnClient(client -> {
            JsonArray dms = new JsonArray();
            dms.add(msg("d" + run, "Hey, thanks for the bug report! It is fixed in the next update.", "NailDemolisher99", "dm"));
            dms.add(msg("t" + run, "You got 500 Astra tokens from the Astra team.", "NailDemolisher99", "tokens"));
            com.astra.AstraAdmin.received(null, dms);
            com.astra.AstraAdmin.received(null, dms);
         });
         context.waitTicks(10);
         context.runOnClient(client -> {
            n[2] = com.astra.AstraAdmin.shownForTest - n[0];
            System.out.println("[astra-test] announce shown=" + n[1] + " (want 1) withDms=" + n[2] + " (want 3) sound=" + com.astra.Effects.announceSound
               + " staff=" + com.astra.AstraAdmin.staff());
         });
         context.takeScreenshot("announce-dm-chat");
      } catch (Exception e) {
         System.out.println("[astra-test] announce failed " + e);
      }
   }
}
