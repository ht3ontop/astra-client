package com.astra.mixin;

import com.astra.gui.LabFields;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Plain buttons inside Astra's own screens as the new rounded buttons while the look is Glass or Graphite.
 * Buttons of vanilla screens, other mods and the Classic look are untouched (see {@link LabFields#activeButton}).
 */
@Mixin(AbstractButton.class)
public abstract class AbstractButtonLabMixin {
   @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
   private void astra$labButton(GuiGraphics ctx, int mx, int my, float delta, CallbackInfo ci) {
      AbstractButton self = (AbstractButton)(Object)this;
      if (LabFields.activeButton(self)) {
         LabFields.renderButton(self, ctx, mx, my);
         ci.cancel();
      }
   }
}
