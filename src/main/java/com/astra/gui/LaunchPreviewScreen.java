package com.astra.gui;

import com.astra.AstraLaunch;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Design > Play the launch animation: the start-up animation as it looks at start, with a made-up loading bar. */
public final class LaunchPreviewScreen extends Screen {
   private final Screen parent;
   private final long start = Util.getMillis();
   private final double fixed;

   /** fixedTime >= 0: show the picture of that second (game test); negative: play in real time. */
   public LaunchPreviewScreen(Screen parent, double fixedTime) {
      super(Component.literal("Launch animation"));
      this.parent = parent;
      this.fixed = fixedTime;
   }

   private double time() {
      return this.fixed >= 0.0 ? this.fixed : (Util.getMillis() - this.start) / 1000.0;
   }

   @Override
   public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      // drawn by the animation itself
   }

   @Override
   public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
      double t = this.time();
      float progress = (float)Math.min(1.0, t / 3.4);
      float fade = t > 4.2 ? (float)Math.max(0.0, 1.0 - (t - 4.2)) : 1.0F;
      AstraLaunch.render(graphics, this.width, this.height, t, progress, fade);
      if (this.fixed < 0.0 && t > 5.3) {
         this.onClose();
      }
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
      this.onClose();
      return true;
   }

   @Override
   public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
      this.onClose();
      return true;
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().setScreen(this.parent);
   }
}
