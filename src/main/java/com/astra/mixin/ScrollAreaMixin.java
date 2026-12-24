package com.astra.mixin;

import com.astra.MenuTheme;
import com.astra.gui.AstraScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server list's scrollbar: a slim rounded accent bar instead of the grey/black vanilla one. */
@Mixin(AbstractScrollArea.class)
public abstract class ScrollAreaMixin {
   @Shadow
   protected abstract boolean scrollbarVisible();

   @Shadow
   protected abstract int scrollBarX();

   @Shadow
   protected abstract int scrollerHeight();

   @Shadow
   protected abstract int scrollBarY();

   @Inject(method = "renderScrollbar", at = @At("HEAD"), cancellable = true)
   private void astra$scrollbar(GuiGraphics ctx, int mx, int my, CallbackInfo ci) {
      if (!((Object)this instanceof ServerSelectionList)) {
         return;
      }

      ci.cancel();
      if (!this.scrollbarVisible()) {
         return;
      }

      AbstractScrollArea self = (AbstractScrollArea)(Object)this;
      int x = this.scrollBarX() + 2;
      AstraScreen.round(ctx, x, self.getY() + 2, 3, self.getHeight() - 4, MenuTheme.card());
      AstraScreen.round(ctx, x, this.scrollBarY(), 3, this.scrollerHeight(), MenuTheme.accent() | 0xFF000000);
   }
}
