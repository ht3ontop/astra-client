package com.astra.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * BossBar Toggle: boss bars hidden. Port of BossBarHudMixin from BossBar Toggle (MIT,
 * licenses/bossbar-toggle-MIT.txt).
 */
@Mixin(BossHealthOverlay.class)
public class BossBarToggleMixin {
   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void astra$hideBossBar(GuiGraphics ctx, CallbackInfo ci) {
      if (com.astra.MiniMods.bossBarHidden()) {
         ci.cancel();
      }
   }
}
