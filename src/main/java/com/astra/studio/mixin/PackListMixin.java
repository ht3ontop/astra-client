package com.astra.studio.mixin;

import java.util.stream.Stream;
import com.astra.studio.ui.PackFolders;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel.Entry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({TransferableSelectionList.class})
public abstract class PackListMixin {
   @Shadow
   @Final
   PackSelectionScreen screen;

   @ModifyVariable(
      method = {"updateList"},
      at = {@At("HEAD")},
      argsOnly = true,
      require = 0
   )
   private Stream<Entry> astra$folders(Stream<Entry> packs) {
      return this.screen instanceof PackFolders.Host h ? PackFolders.show(packs, h, (Object)(Object)this == h.astra$available()) : packs;
   }
}
