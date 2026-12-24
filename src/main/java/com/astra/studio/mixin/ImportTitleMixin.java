package com.astra.studio.mixin;

import com.astra.studio.importer.PackImporter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Pack.class})
public abstract class ImportTitleMixin {
   @Inject(
      method = {"getTitle"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void astra$importTitle(CallbackInfoReturnable<Component> cir) {
      Component title = PackImporter.title(((Pack)(Object)this).getId());
      if (title != null) {
         cir.setReturnValue(title);
      }
   }
}
