package com.astra.studio.mixin;

import com.astra.studio.ui.PackFolders;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin({PackSelectionScreen.class})
public abstract class PackScreenMixin implements PackFolders.Host {
   @Shadow
   private TransferableSelectionList availablePackList;
   @Shadow
   private EditBox search;
   @Unique
   private String astra$folder = "";

   @Shadow
   private void updateFilteredEntries(String text) {
      throw new AssertionError();
   }

   @Override
   public TransferableSelectionList astra$available() {
      return this.availablePackList;
   }

   @Override
   public String astra$search() {
      return this.search == null ? "" : this.search.getValue();
   }

   @Override
   public String astra$folder() {
      return this.astra$folder;
   }

   @Override
   public void astra$open(String folder) {
      this.astra$folder = folder;
      this.updateFilteredEntries(this.astra$search());
      if (this.availablePackList != null) {
         this.availablePackList.setScrollAmount(0.0);
      }
   }
}
