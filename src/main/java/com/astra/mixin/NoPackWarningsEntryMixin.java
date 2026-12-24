package com.astra.mixin;

import com.astra.MiniMods;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * No Resource Pack Warnings: no red "made for an older/newer version" entry and no "are you sure?" when you pick it.
 * Port of PackEntryMixin from No Resource Pack Warnings by Space Walker (MIT, licenses/no-resource-pack-warnings-MIT.txt).
 */
@Mixin(TransferableSelectionList.PackEntry.class)
public abstract class NoPackWarningsEntryMixin {
   @ModifyExpressionValue(
      method = {"renderContent", "handlePackSelection"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/PackCompatibility;isCompatible()Z")
   )
   private boolean astra$compatible(boolean compatible) {
      return compatible || MiniMods.noPackWarnings();
   }
}
