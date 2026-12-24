package com.astra.mixin;

import com.astra.MenuTheme;
import com.astra.gui.AstraScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server list in the astra look: a dark see-through list area (the theme's "card" is white, too bright here), accent lines and a rounded accent selection. */
@Mixin(AbstractSelectionList.class)
public abstract class ServerListMixin {
   @Inject(method = "renderListBackground", at = @At("HEAD"), cancellable = true)
   private void astra$listBackground(GuiGraphics ctx, CallbackInfo ci) {
      AbstractSelectionList<?> self = (AbstractSelectionList<?>)(Object)this;
      if (self instanceof ServerSelectionList) {
         ctx.fill(self.getX(), self.getY(), self.getX() + self.getWidth(), self.getY() + self.getHeight(),
            AstraScreen.withAlpha(MenuTheme.panel(), 0x60));
         ci.cancel();
      }
   }

   @Inject(method = "renderListSeparators", at = @At("HEAD"), cancellable = true)
   private void astra$separators(GuiGraphics ctx, CallbackInfo ci) {
      AbstractSelectionList<?> self = (AbstractSelectionList<?>)(Object)this;
      if (self instanceof ServerSelectionList) {
         int x = self.getX();
         int w = self.getWidth();
         int line = AstraScreen.withAlpha(MenuTheme.accent(), 160);
         ctx.fill(x, self.getY() - 1, x + w, self.getY(), line);
         ctx.fill(x, self.getY() + self.getHeight(), x + w, self.getY() + self.getHeight() + 1, line);
         ci.cancel();
      }
   }

   @Inject(method = "renderSelection", at = @At("HEAD"), cancellable = true)
   private void astra$selection(GuiGraphics ctx, AbstractSelectionList.Entry<?> entry, int color, CallbackInfo ci) {
      if ((Object)this instanceof ServerSelectionList) {
         int x = entry.getX();
         int y = entry.getY();
         int w = entry.getWidth();
         int h = entry.getHeight();
         AstraScreen.round(ctx, x - 2, y - 2, w + 4, h + 4, AstraScreen.withAlpha(MenuTheme.accent(), 45));
         AstraScreen.outline(ctx, x - 2, y - 2, w + 4, h + 4, MenuTheme.accent() | 0xFF000000);
         ci.cancel();
      }
   }
}
