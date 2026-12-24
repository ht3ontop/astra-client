package com.astra.mixin;

import com.astra.ServerTags;
import com.astra.gui.AstraScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Server tags: the coloured tag after the server name, and the small tag button on the right. */
@Mixin(ServerSelectionList.OnlineServerEntry.class)
public abstract class ServerTagsMixin {
   @Shadow
   @Final
   private ServerData serverData;
   @Shadow
   @Final
   private JoinMultiplayerScreen screen;

   @Unique
   private int[] astra$button() {
      AbstractSelectionList.Entry<?> self = (AbstractSelectionList.Entry<?>)(Object)this;
      return new int[]{self.getContentRight() - 14, self.getContentBottom() - 11, 14, 11};
   }

   @Inject(method = "renderContent", at = @At("TAIL"))
   private void astra$tag(GuiGraphics ctx, int mx, int my, boolean hovered, float delta, CallbackInfo ci) {
      AbstractSelectionList.Entry<?> self = (AbstractSelectionList.Entry<?>)(Object)this;
      Font font = Minecraft.getInstance().font;
      ServerTags.Tag tag = ServerTags.of(this.serverData);
      int x = self.getContentX();
      int y = self.getContentY();
      if (tag != null && !tag.name().isEmpty()) {
         // The tag after the name, while there is room before the player count.
         int nx = x + 35 + font.width(this.serverData.name == null ? "" : this.serverData.name) + 5;
         int w = font.width(tag.name()) + 8;
         if (nx + w < self.getContentRight() - 50) {
            AstraScreen.round(ctx, nx, y, w, 10, 0x50000000 | tag.colour() & 0xFFFFFF);
            ctx.drawString(font, tag.name(), nx + 4, y + 1, 0xFF000000 | tag.colour(), false);
         }
      }

      int[] b = this.astra$button();
      boolean over = mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
      int col = tag != null ? tag.colour() : 0xFFFFFF;
      AstraScreen.round(ctx, b[0], b[1], b[2], b[3], over ? 0x90000000 | col & 0xFFFFFF : tag != null ? 0x60000000 | col & 0xFFFFFF : 0x30FFFFFF);
      // A little tag: body with a hole, pointing left.
      int tx = b[0] + 4;
      int ty = b[1] + 3;
      int ink = over || tag != null ? 0xFFFFFFFF : 0xA0FFFFFF;
      ctx.fill(tx + 1, ty, tx + 7, ty + 5, ink);
      ctx.fill(tx, ty + 1, tx + 1, ty + 4, ink);
      ctx.fill(tx + 2, ty + 2, tx + 3, ty + 3, 0xFF000000);
   }

   /** While searching, the list shows only some servers: moving them up / down would swap the wrong ones. */
   @Inject(method = "swap", at = @At("HEAD"), cancellable = true)
   private void astra$noSwapWhileSearching(int a, int b, CallbackInfo ci) {
      if (!ServerTags.query.isBlank()) {
         ci.cancel();
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void astra$tagClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
      int[] b = this.astra$button();
      if (event.x() >= b[0] && event.x() < b[0] + b[2] && event.y() >= b[1] && event.y() < b[1] + b[3]) {
         Minecraft.getInstance().setScreen(new com.astra.gui.ServerTagScreen(this.screen, this.serverData));
         cir.setReturnValue(true);
      }
   }
}
