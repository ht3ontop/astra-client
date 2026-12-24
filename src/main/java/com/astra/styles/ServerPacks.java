package com.astra.styles;

import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;

/** the "Styles over server packs": your Astra styles can lie above a server's resource pack. */
public final class ServerPacks {
   private ServerPacks() {
   }

   /** A pack Astra put in: the style pack and packs from the old Style Cloud. */
   public static boolean ours(String id) {
      return id.equals("file/astra") || id.startsWith("file/astra_style_");
   }

   public static boolean serverPackActive() {
      for (Pack p : Minecraft.getInstance().getResourcePackRepository().getSelectedPacks()) {
         if (p.getPackSource() == PackSource.SERVER) {
            return true;
         }
      }

      return false;
   }

   private static boolean stylesActive() {
      for (String id : Minecraft.getInstance().getResourcePackRepository().getSelectedIds()) {
         if (ours(id)) {
            return true;
         }
      }

      return false;
   }

   /** The server pack lies over your styles (and "Styles on top" is off). */
   public static boolean covering() {
      return !StyleFx.stylesOverServer && serverPackActive() && stylesActive();
   }

   public static String serverName() {
      ServerData server = Minecraft.getInstance().getCurrentServer();
      return server != null && server.ip != null && !server.ip.isBlank() ? server.ip : "This server";
   }

   /** Sorts the packs again (the mixin puts the styles where the setting says) and reloads. */
   public static void apply() {
      Minecraft mc = Minecraft.getInstance();
      PackRepository packs = mc.getResourcePackRepository();
      packs.setSelected(new ArrayList<>(packs.getSelectedIds()));
      com.astra.QuietReload.begin();
      mc.reloadResourcePacks();
   }
}
