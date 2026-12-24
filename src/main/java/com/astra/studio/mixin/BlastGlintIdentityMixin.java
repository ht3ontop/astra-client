package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import com.astra.studio.glow.BlastGlint;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({TrackingItemStackRenderState.class})
public abstract class BlastGlintIdentityMixin {
   @ModifyReturnValue(
      method = {"getModelIdentity"},
      at = {@At("RETURN")}
   )
   private Object astra$blastIdentity(Object identity) {
      int kind = ((BlastGlint.Marked)(Object)this).astra$glintKind();
      return kind != 0 && BlastGlint.active() ? List.of(identity, BlastGlint.key(kind)) : identity;
   }
}
