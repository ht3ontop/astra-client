package com.astra.mixin;

import com.astra.PackFolders;
import java.nio.file.Path;
import java.util.stream.Stream;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pack folders in the resource pack screen: room for the folder chips, and the left list filtered by folder. */
@Mixin(PackSelectionScreen.class)
public abstract class PackFoldersScreenMixin extends Screen implements PackFolders.Host {
   @Shadow
   private TransferableSelectionList availablePackList;
   @Shadow
   private TransferableSelectionList selectedPackList;
   @Shadow
   private EditBox search;
   @Shadow
   @Final
   private Path packDir;
   @Unique
   private static boolean astra$inFilter;
   /** The folder the left list is in ("" = the resourcepacks folder itself). */
   @Unique
   private String astra$path = "";

   protected PackFoldersScreenMixin(Component title) {
      super(title);
   }

   //#if MC >= 26.1
   //$$ @Shadow
   //$$ private void filterEntries(String query, Stream<PackSelectionModel.Entry> entries, TransferableSelectionList list, PackSelectionModel.EntryBase focus) {
   //$$    throw new AssertionError();
   //$$ }
   //#else
   @Shadow
   private void filterEntries(String query, Stream<PackSelectionModel.Entry> entries, TransferableSelectionList list) {
      throw new AssertionError();
   }
   //#endif

   @Shadow
   private void updateFilteredEntries(String query) {
      throw new AssertionError();
   }

   @Shadow
   private void reload() {
      throw new AssertionError();
   }

   @Inject(method = "filterEntries", at = @At("HEAD"), cancellable = true)
   //#if MC >= 26.1
   //$$ private void astra$byFolder(String query, Stream<PackSelectionModel.Entry> entries, TransferableSelectionList list, PackSelectionModel.EntryBase focus, CallbackInfo ci) {
   //#else
   private void astra$byFolder(String query, Stream<PackSelectionModel.Entry> entries, TransferableSelectionList list, CallbackInfo ci) {
   //#endif
      if (astra$inFilter || list == null || !PackFolders.active(this)) {
         return;
      }

      // Like the Pack folder mod: search first, then the left list shows the folder you are in.
      java.util.List<PackSelectionModel.Entry> all = entries.toList();
      java.util.List<PackSelectionModel.Entry> shown;
      if (list == this.availablePackList) {
         this.astra$path = PackFolders.normalise(this.astra$path, all);
         shown = PackFolders.available(this, this.astra$path, query, all);
      } else {
         shown = PackFolders.selected(query, all);
      }

      ci.cancel();
      astra$inFilter = true;
      try {
         // Already searched: Minecraft's own filter gets an empty search so folders stay.
         //#if MC >= 26.1
         //$$ this.filterEntries("", shown.stream(), list, focus);
         //#else
         this.filterEntries("", shown.stream(), list);
         //#endif
      } finally {
         astra$inFilter = false;
      }
   }

   @Override
   public Path astra$packDir() {
      return this.packDir;
   }

   @Override
   public TransferableSelectionList astra$available() {
      return this.availablePackList;
   }

   @Override
   public TransferableSelectionList astra$selected() {
      return this.selectedPackList;
   }

   @Override
   public String astra$path() {
      return this.astra$path;
   }

   @Override
   public void astra$open(String path) {
      this.astra$path = path == null ? "" : path;
      this.astra$refilter();
   }

   @Override
   public void astra$refilter() {
      this.updateFilteredEntries(this.search == null ? "" : this.search.getValue());
   }

   @Override
   public void astra$reload() {
      this.reload();
      this.astra$refilter();
   }
}
