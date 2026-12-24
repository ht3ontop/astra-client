package com.astra.mixin;

import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.client.renderer.entity.state.TntRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TNT Timer: the seconds left until the TNT explodes, as a name tag above it (green, yellow, red). */
@Mixin(TntRenderer.class)
public abstract class TntTimerMixin {
   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/PrimedTnt;Lnet/minecraft/client/renderer/entity/state/TntRenderState;F)V", at = @At("TAIL"))
   private void astra$timer(PrimedTnt tnt, TntRenderState state, float partial, CallbackInfo ci) {
      if (!com.astra.Effects.tntTimer) {
         return;
      }

      float secs = Math.max(0.0F, state.fuseRemainingInTicks / 20.0F);
      int tenths = Math.round(secs * 10.0F);
      int colour = secs > 2.0F ? 0x55FF55 : secs > 1.0F ? 0xFFD25C : 0xFF5555;
      state.nameTag = Component.literal((tenths / 10) + "." + (tenths % 10) + "s").setStyle(Style.EMPTY.withColor(colour).withBold(true));
      state.nameTagAttachment = new Vec3(0.0, state.boundingBoxHeight + 0.5, 0.0);
   }
}
