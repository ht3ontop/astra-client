package com.astra.styles;

import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Looks a player downloaded from the old Style Cloud (removed): they stay on disk in
 * config/astra/cloud_styles/looks and keep showing up in Astra's style lists like any other pack,
 * so a look that is in use keeps working. Nothing is downloaded or deleted here.
 */
public final class CloudLooks {
   private static Path looks;

   private CloudLooks() {
   }

   public static Path looksDir() {
      // Asked for every card of every frame: made once.
      Path p = looks;
      if (p == null) {
         looks = p = FabricLoader.getInstance().getConfigDir().resolve("astra").resolve("cloud_styles").resolve("looks");
      }
      return p;
   }

   public static List<com.astra.ExternalPack> looks() {
      return com.astra.ExternalPack.scan(looksDir());
   }
}
