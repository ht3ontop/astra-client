package com.astra.gametest;

import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;

/**
 * ASTRA_ONLY=corefix: core (non-GUI) fixes.
 * 1. Taking a newer shared setup (ConfigSync.pull) keeps this install's caches: the old Style Cloud looks and the
 *    built-in browser's profile were deleted before.
 * 2. Adding a pack that is already in My Packs doesn't delete it.
 * 3. An unreadable settings file is kept as name.broken.
 */
final class CoreFixTest {
   private CoreFixTest() {
   }

   static void run(ClientGameTestContext context) {
      Path cfg = FabricLoader.getInstance().getConfigDir();
      // 1. config sync
      try {
         Path shared = Files.createTempDirectory("astra-shared");
         Path look = cfg.resolve("astra/cloud_styles/looks/corefix_look.zip");
         Path browser = cfg.resolve("astra/browser-profile/corefix/data_0");
         Files.createDirectories(look.getParent());
         Files.createDirectories(browser.getParent());
         Files.writeString(look, "x");
         Files.writeString(browser, "x");
         if (!Files.exists(cfg.resolve("astra.json"))) {
            Files.writeString(cfg.resolve("astra.json"), "{}");
         }

         Path stamp = cfg.resolve("astra_synced.txt");
         String oldStamp = Files.isRegularFile(stamp) ? Files.readString(stamp) : null;
         System.setProperty("astra.shared", shared.toString());
         try {
            com.astra.ConfigSync.push();
            boolean sharedHasCache = Files.exists(shared.resolve("astra/cloud_styles")) || Files.exists(shared.resolve("astra/browser-profile"));
            // the shared setup is newer than this install's
            Files.writeString(shared.resolve("astra_synced.txt"), Long.toString(System.currentTimeMillis() + 60_000L));
            boolean took = com.astra.ConfigSync.pull();
            System.out.println("[astra-test] corefix sync: took=" + took + " sharedHasCache=" + sharedHasCache
               + " lookKept=" + Files.exists(look) + " browserKept=" + Files.exists(browser));
         } finally {
            System.clearProperty("astra.shared");
            if (oldStamp != null) {
               Files.writeString(stamp, oldStamp);
            } else {
               Files.deleteIfExists(stamp);
            }

            Files.deleteIfExists(look);
            Files.deleteIfExists(browser);
            Files.deleteIfExists(browser.getParent());
         }
      } catch (Exception e) {
         System.out.println("[astra-test] corefix sync failed " + e);
      }

      // 2. My Packs: a pack added from its own place
      try {
         Path pack = com.astra.UserPacks.dir().resolve("corefix_pack");
         Files.createDirectories(pack);
         Files.writeString(pack.resolve("pack.mcmeta"), "{\"pack\":{\"pack_format\":75,\"description\":\"\"}}");
         String name = com.astra.UserPacks.add(pack);
         System.out.println("[astra-test] corefix userpack: name=" + name + " kept=" + Files.isRegularFile(pack.resolve("pack.mcmeta")));
         com.astra.UserPacks.remove("corefix_pack");
      } catch (Exception e) {
         System.out.println("[astra-test] corefix userpack failed " + e);
      }

      // 3. unreadable settings kept
      try {
         Path bad = Files.createTempDirectory("astra-broken").resolve("settings.json");
         Files.writeString(bad, "{\"a\": tru");
         com.astra.AtomicIo.keepBroken(bad);
         Path copy = bad.resolveSibling("settings.json.broken");
         System.out.println("[astra-test] corefix broken: kept=" + (Files.isRegularFile(copy) && Files.readString(copy).equals("{\"a\": tru")));
      } catch (Exception e) {
         System.out.println("[astra-test] corefix broken failed " + e);
      }
   }
}
