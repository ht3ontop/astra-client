package com.astra.mixin;

import com.astra.MiniMods;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * No Resource Pack Warnings: packs for other versions load without the "incompatible" check.
 * Port of OptionsMixin from No Resource Pack Warnings by Space Walker (MIT, licenses/no-resource-pack-warnings-MIT.txt):
 * the same isCompatible() calls, answered with "yes" (as an expression change instead of @Redirect, so other mods can hook them too).
 */
@Mixin(Options.class)
public abstract class NoPackWarningsMixin {
   @ModifyExpressionValue(
      method = {"loadSelectedResourcePacks", "updateResourcePacks"},
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/PackCompatibility;isCompatible()Z")
   )
   private boolean astra$compatible(boolean compatible) {
      return compatible || MiniMods.noPackWarnings();
   }
}
