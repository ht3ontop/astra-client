package com.astra.mixin;

import com.astra.MenuTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public class AbstractButtonMixin {
   // Vanilla buttons (pause menu, title screen, options toggles, server list...) get the astra theme instead of
   // the stone sprite. Only buttons that draw the default sprite come here (checkboxes and icon-only buttons don't).
   // Other mods' own buttons keep their look, except Mod Menu's "Mods" button, which sits between the vanilla ones.
   @Inject(method = "renderDefaultSprite", at = @At("HEAD"), cancellable = true)
   private void astra$themedButton(GuiGraphics ctx, CallbackInfo ci) {
      if (!MenuTheme.themedButtons || !themed(this.getClass().getName())) {
         return;
      }

      AbstractWidget w = (AbstractWidget)(Object)this;
      float alpha = ((AbstractWidgetAccessor)w).astra$alpha();
      boolean danger = com.astra.GlassMenus.isDanger(w);
      if (com.astra.gui.VanillaLook.on()) {
         // Glass / Graphite menus: the new look (hover glow, press dip), see VanillaLook.
         com.astra.gui.VanillaLook.button(ctx, w, danger, alpha);
         ci.cancel();
         return;
      }

      // Classic menu: the older glass buttons. Hover fades in and out over ~120 ms instead of switching at once.
      long now = net.minecraft.util.Util.getMillis();
      double[] h = HOVER.computeIfAbsent(w, k -> new double[]{w.isHoveredOrFocused() ? 1.0 : 0.0, now});
      double dt = Math.min(0.1, (now - h[1]) / 1000.0);
      h[1] = now;
      h[0] += ((w.isHoveredOrFocused() ? 1.0 : 0.0) - h[0]) * (1.0 - Math.exp(-dt * com.astra.MenuTheme.btnAnimSpeed()));
      MenuTheme.drawGlass(ctx, w.getX(), w.getY(), w.getWidth(), w.getHeight(), (float)h[0], w.active, danger, alpha);
      ci.cancel();
   }

   /** A click: the new look lets the button dip in a little and ease back. */
   @Inject(method = "onClick", at = @At("HEAD"), require = 0)
   private void astra$press(MouseButtonEvent event, boolean doubleClick, CallbackInfo ci) {
      com.astra.gui.VanillaLook.pressed((AbstractWidget)(Object)this);
   }

   private static final java.util.Map<AbstractWidget, double[]> HOVER = new java.util.WeakHashMap<>();

   private static boolean themed(String cls) {
      return cls.startsWith("net.minecraft.") || cls.equals("com.terraformersmc.modmenu.gui.widget.ModMenuButtonWidget");
   }
}
