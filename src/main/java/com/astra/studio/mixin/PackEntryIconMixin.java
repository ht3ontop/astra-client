package com.astra.studio.mixin;

import com.astra.studio.ui.PackFolders;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList.Entry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   targets = {"net/minecraft/client/gui/screens/packs/TransferableSelectionList$PackEntry"}
)
public abstract class PackEntryIconMixin {
   @Shadow
   @Final
   private net.minecraft.client.gui.screens.packs.PackSelectionModel.Entry pack;

   @Inject(
      method = {"renderContent"},
      at = {@At("HEAD")},
      require = 0
   )
   private void astra$icon(GuiGraphics ctx, int mouseX, int mouseY, boolean hovered, float delta, CallbackInfo ci) {
      Entry me = (Entry)(Object)(Object)this;
      PackFolders.icon(ctx, this.pack.getId(), me.getContentX(), me.getContentY());
   }
}
