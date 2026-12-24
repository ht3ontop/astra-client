package com.astra.browser;

import com.astra.Effects;
import com.astra.HudLayout;
import com.astra.compat.Gui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

/** The small floating browser window on the HUD (move it in the HUD editor). It shows the page you have open. */
public final class BrowserHud {
   private BrowserHud() {
   }

   public static void render(GuiGraphics ctx, Minecraft mc) {
      boolean editor = mc.screen instanceof com.astra.gui.HudEditorScreen;
      if (!Effects.browserHud || mc.screen instanceof com.astra.gui.BrowserScreen) {
         return;
      }

      BrowserHost.Tab t = BrowserHost.active();
      if (t == null && !editor) {
         return;
      }

      int w = Math.max(120, Math.min(Effects.browserHudWidth, ctx.guiWidth() / 2));
      int h = w * BrowserHost.viewH() / Math.max(1, BrowserHost.viewW());
      int[] at = HudLayout.place("browser", ctx, w + 4, h + 4, ctx.guiWidth() - w - 10, 10);
      ctx.fill(at[0], at[1], at[0] + w + 4, at[1] + h + 4, 0xC0000000);
      Identifier tex = t == null ? null : BrowserHost.texture(t);
      if (tex != null) {
         Gui.texture(ctx, tex, at[0] + 2, at[1] + 2, w, h, BrowserHost.viewW(), BrowserHost.viewH(), -1);
      } else {
         ctx.drawCenteredString(mc.font, "Astra Browser", at[0] + w / 2 + 2, at[1] + h / 2 - 2, 0xFFA0A0A0);
      }
   }
}
