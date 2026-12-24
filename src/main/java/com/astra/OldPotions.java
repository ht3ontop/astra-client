package com.astra;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.Minecraft;

/** Nostalgia › Old potions: round potion bottles like in old versions (own drawings, tools/gen_old_potions.py). */
public final class OldPotions {
   private static final String[] FILES = {"potion.png", "potion_overlay.png", "splash_potion.png", "lingering_potion.png"};

   private OldPotions() {
   }

   /** While Astra's pack is built: the old bottles replace the item textures. */
   static void writeInto(Path packRoot) {
      if (!Effects.oldPotions) {
         return;
      }

      Path items = packRoot.resolve("assets/minecraft/textures/item");
      try {
         Files.createDirectories(items);
         for (String f : FILES) {
            try (InputStream in = OldPotions.class.getResourceAsStream("/assets/astra/textures/old_potions/" + f)) {
               if (in != null) {
                  Files.copy(in, items.resolve(f), StandardCopyOption.REPLACE_EXISTING);
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Old potions: {}", e.toString());
      }
   }

   /** Switched on/off: Astra's pack is built again so the bottles change. */
   public static void set(boolean on) {
      Effects.oldPotions = on;
      Effects.save();
      Minecraft.getInstance().execute(() -> PackBuilder.applyAsync(
         AstraConfig.all(), VariantRegistry.get(), AstraConfig.toggles(), AstraConfig.shieldColor(), AstraConfig.disabledShieldColor(), AstraConfig.cobwebOpacity()
      ));
   }
}
