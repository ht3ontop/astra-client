package com.astra.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ping module: your own ping as a number next to your ping bars in the tab list. */
@Mixin(PlayerTabOverlay.class)
public class PingTabMixin {
   @Inject(method = "renderPingIcon", at = @At("TAIL"))
   private void astra$pingNumber(GuiGraphics ctx, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      if (!com.astra.Effects.pingDisplay || !com.astra.Effects.pingTab || mc.player == null || !info.getProfile().id().equals(mc.player.getUUID())) {
         return;
      }

      String text = info.getLatency() + "ms";
      int col = com.astra.Modules.pingColour(info.getLatency());
      float s = 0.75F;
      int tw = Math.round(mc.font.width(text) * s);
      com.astra.compat.Gui.push(ctx);
      com.astra.compat.Gui.translate(ctx, x + width - 11 - tw - 2, y + 1.5F);
      com.astra.compat.Gui.scale(ctx, s, s);
      ctx.drawString(mc.font, text, 0, 0, 0xFF000000 | col, true);
      com.astra.compat.Gui.pop(ctx);
   }
}
