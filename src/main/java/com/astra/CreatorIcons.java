package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

/**
 * Creator codes with their own icon (uploaded by an admin): the icon is downloaded once and painted
 * into one of 16 empty sprites the Astra pack puts into the GUI atlas (astra:creator/slot_N), so it
 * shows up in names, chat and the tab list right away, without a reload.
 */
public final class CreatorIcons {
   public static final int SLOTS = 16;
   /** Icon id → slot, oldest first (the oldest is reused when all are taken). */
   private static final Map<String, Integer> SLOT = new LinkedHashMap<>(16, 0.75F, true);
   private static final Set<String> LOADING = new HashSet<>();

   private CreatorIcons() {
   }

   /** Writes the empty slots into the pack (PackBuilder). */
   public static int writeSlots(Path root) {
      Path dir = root.resolve("assets/astra/textures/gui/sprites/creator");
      try {
         Files.createDirectories(dir);
         for (int i = 0; i < SLOTS; i++) {
            Path f = dir.resolve("slot_" + i + ".png");
            if (!Files.isRegularFile(f)) {
               try (NativeImage img = new NativeImage(16, 16, true)) {
                  img.writeToFile(f);
               }
            }
         }
      } catch (Exception e) {
         AstraClient.LOGGER.warn("Couldn't write the creator icon slots: {}", e.toString());
         return 0;
      }

      return SLOTS;
   }

   private static final java.util.regex.Pattern HASH = java.util.regex.Pattern.compile("[0-9a-f]{6,40}");

   /** The icon as a text piece, or null while it is still loading (the head is shown then). */
   public static Component text(String icon) {
      if (icon == null || !HASH.matcher(icon).matches()) {
         return null;
      }

      Integer slot = SLOT.get(icon);
      if (slot != null) {
         return Component.object(new AtlasSprite(AtlasIds.GUI, Identifier.fromNamespaceAndPath("astra", "creator/slot_" + slot)));
      }

      if (LOADING.add(icon) && !Backend.URL.isEmpty()) {
         HttpRequest req = HttpRequest.newBuilder(URI.create(Backend.URL + "/api/creator_icon/" + icon)).timeout(Duration.ofSeconds(10L)).build();
         Stats.HTTP.sendAsync(req, BodyHandlers.ofByteArray()).thenAccept(r -> {
            if (r.statusCode() != 200) {
               return;
            }

            Minecraft.getInstance().execute(() -> {
               try (NativeImage img = NativeImage.read(r.body())) {
                  int s = free();
                  if (LiveStyles.paintSprite(Identifier.fromNamespaceAndPath("astra", "creator/slot_" + s), img)) {
                     SLOT.put(icon, s);
                  }
               } catch (Exception e) {
                  AstraClient.LOGGER.info("Creator icon {} failed: {}", icon, e.toString());
               } finally {
                  LOADING.remove(icon);
               }
            });
         });
      }

      return null;
   }

   private static int free() {
      for (int i = 0; i < SLOTS; i++) {
         if (!SLOT.containsValue(i)) {
            return i;
         }
      }

      String oldest = SLOT.keySet().iterator().next();
      return SLOT.remove(oldest);
   }

   /** After a reload the atlas is rebuilt from the (empty) slots: paint them again when needed. */
   public static void reloaded() {
      SLOT.clear();
      LOADING.clear();
   }
}
