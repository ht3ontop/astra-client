package com.astra.mixin;

import com.astra.ServerTags;
import java.util.List;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only the servers matching the search box stay in the list (LAN entries are kept). */
@Mixin(ServerSelectionList.class)
public abstract class ServerSearchListMixin {
   @Inject(method = "refreshEntries", at = @At("TAIL"))
   private void astra$filter(CallbackInfo ci) {
      if (ServerTags.query.isBlank()) {
         return;
      }

      ServerSelectionList self = (ServerSelectionList)(Object)this;
      List<ServerSelectionList.Entry> keep = self.children().stream()
         .filter(e -> !(e instanceof ServerSelectionList.OnlineServerEntry o) || ServerTags.matches(o.getServerData()))
         .toList();
      if (keep.size() != self.children().size()) {
         self.replaceEntries(keep);
      }
   }
}
