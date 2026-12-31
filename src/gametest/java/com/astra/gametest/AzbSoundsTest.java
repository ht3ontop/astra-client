package com.astra.gametest;

import com.astra.SoundPacks;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * ASTRA_ONLY=azbsounds: Looks > Sound Packs. In a world: Totem Pop = Astra's own "Bell", Explosion = a pack of your
 * own (.zip in config/astra/sound_packs/explode), Crit = Off. After the rebuild the game's sound files must come from
 * Astra's pack with the new bytes, the crit event must have no sounds, and only the sounds may have reloaded.
 * Then everything goes back to Default and the files must be Minecraft's again. Shots of the page.
 */
final class AzbSoundsTest {
   private AzbSoundsTest() {
   }

   private static byte[] res(String path) throws Exception {
      try (InputStream in = SoundPacks.class.getResourceAsStream(path)) {
         return in.readAllBytes();
      }
   }

   /** The bytes and source pack of a sound file as the game resolves it now. */
   private static String[] resolve(Minecraft mc, String file, byte[] want) {
      try {
         var r = mc.getResourceManager().getResource(Identifier.withDefaultNamespace("sounds/" + file + ".ogg")).orElse(null);
         if (r == null) {
            return new String[]{"missing", "false"};
         }

         byte[] got;
         try (InputStream in = r.open()) {
            got = in.readAllBytes();
         }

         return new String[]{r.sourcePackId(), Boolean.toString(java.util.Arrays.equals(got, want))};
      } catch (Exception e) {
         return new String[]{"error " + e, "false"};
      }
   }

   static void run(ClientGameTestContext context) {
      Path own = SoundPacks.ownDir().resolve("explode");
      Path zip = own.resolve("Astra Test Boom.zip");
      byte[][] bytes = new byte[2][];
      try {
         bytes[0] = res("/astra_sounds/totem/bell.ogg");
         bytes[1] = res("/astra_sounds/explode/thunder.ogg");
         Files.createDirectories(own);
         try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
            for (int i = 1; i <= 4; i++) {
               out.putNextEntry(new ZipEntry("assets/minecraft/sounds/random/explode" + i + ".ogg"));
               out.write(bytes[1]);
               out.closeEntry();
            }

            // not an explosion file: must not be used by the Explosion slot
            out.putNextEntry(new ZipEntry("assets/minecraft/sounds/random/orb.ogg"));
            out.write(bytes[1]);
            out.closeEntry();
         }
      } catch (Exception e) {
         System.out.println("[astra-test] azbsounds setup failed " + e);
         return;
      }

      try (var sp = context.worldBuilder().create()) {
         context.waitTicks(40);
         int[] before = context.computeOnClient(client -> new int[]{com.astra.LiveStyles.partReloads, com.astra.LiveStyles.hiddenReloads});
         context.runOnClient(client -> {
            SoundPacks.rescan();
            System.out.println("[astra-test] azbsounds styles totem=" + SoundPacks.styles(SoundPacks.Slot.TOTEM).stream().map(SoundPacks.Style::name).toList()
               + " explode=" + SoundPacks.styles(SoundPacks.Slot.EXPLODE).stream().map(SoundPacks.Style::name).toList());
            SoundPacks.pick(SoundPacks.Slot.TOTEM, "Bell");
            SoundPacks.pick(SoundPacks.Slot.EXPLODE, "Astra Test Boom");
            SoundPacks.pick(SoundPacks.Slot.CRIT, SoundPacks.OFF);
         });
         context.waitTicks(100);
         context.waitFor(client -> !com.astra.LiveStyles.reloadRunning(client));
         context.runOnClient(client -> {
            String[] totem = resolve(client, "item/totem/use_totem", bytes[0]);
            String[] boom = resolve(client, "random/explode3", bytes[1]);
            String[] orb = resolve(client, "random/orb", bytes[1]);
            var crit = client.getSoundManager().getSoundEvent(Identifier.withDefaultNamespace("entity.player.attack.crit"));
            int critWeight = crit == null ? -1 : crit.getWeight();
            System.out.println("[astra-test] azbsounds applied: totem from " + totem[0] + " new=" + totem[1]
               + " | explode from " + boom[0] + " new=" + boom[1] + " | orb untouched=" + !"true".equals(orb[1])
               + " | crit weight=" + critWeight
               + " | parts +" + (com.astra.LiveStyles.partReloads - before[0]) + " " + com.astra.LiveStyles.lastParts
               + " full +" + (com.astra.LiveStyles.hiddenReloads - before[1]) + " (" + com.astra.LiveStyles.lastRefusal + ")");
            boolean ok = "true".equals(totem[1]) && "true".equals(boom[1]) && !"true".equals(orb[1]) && critWeight == 0;
            System.out.println("[astra-test] azbsounds RESULT " + (ok ? "PASS" : "FAIL"));
         });
         // the page
         context.runOnClient(client -> {
            client.setScreen(new com.astra.gui.AstraScreen(null));
            ((com.astra.gui.AstraScreen)client.screen).openGroup(com.astra.Group.SOUND_PACKS);
         });
         context.waitTicks(20);
         context.takeScreenshot("azbsounds-page");
         context.runOnClient(client -> SoundPacks.preview(SoundPacks.Slot.TOTEM, SoundPacks.find(SoundPacks.Slot.TOTEM, "Bell")));
         context.waitTicks(20);
         context.setScreen(() -> null);
         // back to Minecraft's sounds
         context.runOnClient(client -> {
            SoundPacks.pick(SoundPacks.Slot.TOTEM, SoundPacks.DEFAULT);
            SoundPacks.pick(SoundPacks.Slot.EXPLODE, SoundPacks.DEFAULT);
            SoundPacks.pick(SoundPacks.Slot.CRIT, SoundPacks.DEFAULT);
         });
         context.waitTicks(100);
         context.waitFor(client -> !com.astra.LiveStyles.reloadRunning(client));
         context.runOnClient(client -> {
            String[] totem = resolve(client, "item/totem/use_totem", bytes[0]);
            var crit = client.getSoundManager().getSoundEvent(Identifier.withDefaultNamespace("entity.player.attack.crit"));
            System.out.println("[astra-test] azbsounds reset: totem from " + totem[0] + " stillNew=" + totem[1] + " crit weight=" + (crit == null ? -1 : crit.getWeight()));
         });
      }

      try {
         Files.deleteIfExists(zip);
      } catch (Exception ignored) {
      }
   }
}
