package com.astra.studio.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import com.astra.studio.glow.TrimGlow;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({TrackingItemStackRenderState.class})
public abstract class TrimItemIdentityMixin {
   @ModifyReturnValue(
      method = {"getModelIdentity"},
      at = {@At("RETURN")}
   )
   private Object astra$trimIdentity(Object identity) {
      return TrimGlow.active() && ((TrimGlow.TrimState)(Object)this).astra$hasTrim() ? List.of(identity, TrimGlow.key()) : identity;
   }
}
