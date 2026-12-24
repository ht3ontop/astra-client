package com.astra.mixin;

import com.astra.styles.StyleFx;
import com.astra.styles.ServerPacks;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** the "Styles over server packs": with the setting on, Astra's style packs go above a server pack. */
@Mixin(PackRepository.class)
public class StyleStylesOverServerMixin {
   @Inject(method = "rebuildSelected", at = @At("RETURN"), cancellable = true)
   private void astra$stylesOnTop(Collection<String> ids, CallbackInfoReturnable<List<Pack>> cir) {
      if (!StyleFx.stylesOverServer) {
         return;
      }

      List<Pack> list = cir.getReturnValue();
      boolean server = false;
      for (Pack p : list) {
         if (p.getPackSource() == PackSource.SERVER) {
            server = true;
            break;
         }
      }

      if (!server) {
         return;
      }

      List<Pack> rest = new ArrayList<>();
      List<Pack> ours = new ArrayList<>();
      for (Pack p : list) {
         (ServerPacks.ours(p.getId()) ? ours : rest).add(p);
      }

      if (!ours.isEmpty()) {
         rest.addAll(ours);
         cir.setReturnValue(rest);
      }
   }
}
