package com.astra.studio.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   targets = {"net/minecraft/client/gui/screens/packs/TransferableSelectionList$PackEntry"}
)
public abstract class PackFolderMixin {
   private static final String FOLDER = "file/Astra/";

   @Inject(
      method = {"getPackId"},
      at = {@At("RETURN")},
      cancellable = true,
      require = 0
   )
   private void astra$folder(CallbackInfoReturnable<String> cir) {
      String id = (String)cir.getReturnValue();
      if (id != null && id.startsWith("astrax:")) {
         cir.setReturnValue("file/Astra/" + id.replace(':', '_'));
      }
   }
}
