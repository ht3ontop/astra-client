package com.astra;

import com.mojang.blaze3d.platform.NativeImage;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * The skin you just changed to (upload or skin history). The game only learns about a new skin
 * when you log in again, so until then Astra shows it itself: in the wardrobe, on the title
 * screen and on your own player (only on your screen).
 */
public final class OwnSkin {
   private static volatile Identifier tex;
   private static volatile boolean slim;
   private static volatile UUID account;
   private static int loads;

   private OwnSkin() {
   }

   /** You now wear the skin at this Mojang texture URL. */
   public static void wear(String url, boolean slimArms) {
      if (url == null || url.isBlank()) {
         return;
      }

      UUID who = Minecraft.getInstance().getUser().getProfileId();
      Thread th = new Thread(() -> {
         try {
            byte[] png = Stats.HTTP.send(HttpRequest.newBuilder(URI.create(url.replace("http://", "https://"))).timeout(Duration.ofSeconds(10L)).build(), BodyHandlers.ofByteArray()).body();
            Minecraft.getInstance().execute(() -> {
               try {
                  NativeImage img = NativeImage.read(png);
                  if (img.getHeight() == 32) {
                     img = MiniMeFeature.legacy(img);
                  }

                  Identifier id = Identifier.fromNamespaceAndPath("astra", "own_skin/" + ++loads);
                  Minecraft.getInstance().getTextureManager().register(id, com.astra.compat.Gui.dynamicTexture("your new skin", img));
                  Identifier previous = tex;
                  tex = id;
                  if (previous != null) {
                     Minecraft.getInstance().getTextureManager().release(previous);
                  }
                  slim = slimArms;
                  account = who;
               } catch (Exception e) {
                  AstraClient.LOGGER.info("Couldn't read your new skin: {}", e.toString());
               }
            });
         } catch (Exception e) {
            AstraClient.LOGGER.info("Couldn't download your new skin: {}", e.toString());
         }
      }, "Astra own skin");
      th.setDaemon(true);
      th.start();
   }

   /** Your skin with the new one swapped in (anything else as it is). */
   public static PlayerSkin apply(PlayerSkin base) {
      Identifier t = tex;
      if (t == null || base == null || !Minecraft.getInstance().getUser().getProfileId().equals(account)) {
         return base;
      }

      ResourceTexture body = new ResourceTexture(t, t);
      return new PlayerSkin(body, base.cape(), base.elytra(), slim ? PlayerModelType.SLIM : PlayerModelType.WIDE, base.secure());
   }
}
