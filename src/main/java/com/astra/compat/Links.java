package com.astra.compat;

import java.nio.file.Path;

/** Opens a web page or a folder in the system's browser / file manager (moved in Minecraft 26.3). */
public final class Links {
   private Links() {
   }

   public static void uri(Object uri) {
      //#if MC >= 26.3
      //$$ com.mojang.blaze3d.Blaze3D.openUri(java.net.URI.create(String.valueOf(uri)));
      //#else
      if (uri instanceof java.net.URI u) {
         net.minecraft.util.Util.getPlatform().openUri(u);
      } else {
         net.minecraft.util.Util.getPlatform().openUri(String.valueOf(uri));
      }
      //#endif
   }

   /** Minecraft's "Open this link?" screen (26.3 only takes a URI). */
   public static void confirm(net.minecraft.client.gui.screens.Screen parent, Object uri) {
      //#if MC >= 26.3
      //$$ net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(parent, java.net.URI.create(String.valueOf(uri)));
      //#else
      net.minecraft.client.gui.screens.ConfirmLinkScreen.confirmLinkNow(parent, String.valueOf(uri));
      //#endif
   }

   public static void path(Path path) {
      //#if MC >= 26.3
      //$$ com.mojang.blaze3d.Blaze3D.openPath(path);
      //#else
      net.minecraft.util.Util.getPlatform().openPath(path);
      //#endif
   }
}
