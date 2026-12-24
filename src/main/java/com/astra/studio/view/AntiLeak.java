package com.astra.studio.view;

import java.util.ArrayList;
import java.util.List;
import com.astra.studio.access.AccessControl;
import com.astra.studio.config.ModConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

public final class AntiLeak {
   public static final String PACK = "astra_antileak";
   public static final String ID = "astrax:astra_antileak";

   public static void sync(Minecraft mc) {
      boolean want = ModConfig.get().antiLeak && AccessControl.isAllowed();
      PackRepository repo = mc.getResourcePackRepository();
      boolean on = repo.getSelectedIds().contains("astrax:astra_antileak");
      if (want != on && repo.getAvailableIds().contains("astrax:astra_antileak")) {
         List<String> ids = new ArrayList<>(repo.getSelectedIds());
         if (want) {
            ids.add("astrax:astra_antileak");
         } else {
            ids.remove("astrax:astra_antileak");
         }

         repo.setSelected(ids);
         mc.options.updateResourcePacks(repo);
      }
   }

   private AntiLeak() {
   }
}
