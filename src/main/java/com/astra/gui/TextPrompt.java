package com.astra.gui;

import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A small window that asks for one line of text (Done saves, Esc / Cancel keeps the old one). */
public class TextPrompt extends Screen {
   private final Screen parent;
   private final String initial;
   private final int max;
   private final Consumer<String> done;
   private EditBox field;

   private TextPrompt(Screen parent, String title, String initial, int max, Consumer<String> done) {
      super(Component.literal(title));
      this.parent = parent;
      this.initial = initial;
      this.max = max;
      this.done = done;
   }

   public static void open(String title, String initial, int max, Consumer<String> done) {
      Minecraft mc = Minecraft.getInstance();
      mc.setScreen(new TextPrompt(mc.screen, title, initial == null ? "" : initial, max, done));
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      int cy = this.height / 2;
      this.field = new EditBox(this.font, cx - 100, cy - 10, 200, 20, this.title);
      this.field.setMaxLength(this.max);
      this.field.setValue(this.initial);
      this.addRenderableWidget(this.field);
      this.setInitialFocus(this.field);
      this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> {
         this.done.accept(this.field.getValue().trim());
         this.onClose();
      }).bounds(cx - 100, cy + 18, 98, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(cx + 2, cy + 18, 98, 20).build());
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      ctx.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 28, -1);
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
