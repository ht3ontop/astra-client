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
      boolean lab = com.astra.gui.lab.Lab.on();
      // In the Glass / Graphite look the box is drawn by Astra and the field has no frame of its own.
      this.field = lab ? new EditBox(this.font, cx - 94, cy - 4, 188, 12, this.title) : new EditBox(this.font, cx - 100, cy - 10, 200, 20, this.title);
      if (lab) {
         this.field.setBordered(false);
         LabFields.mark(this.field);
      }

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

   private final long openedAt = System.currentTimeMillis();

   @Override
   public void renderBackground(GuiGraphics ctx, int mx, int my, float delta) {
      super.renderBackground(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         float cx = this.width / 2.0F;
         float cy = this.height / 2.0F;
         float k = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 260.0F);
         com.astra.gui.lab.Lab.begin(ctx);
         LabUi.backdrop(this.width, this.height, k * 0.6F);
         com.astra.gui.lab.Lab.alpha(k);
         LabUi.window(cx - 116.0F, cy - 50.0F + (1.0F - k) * 8.0F, 232.0F, 102.0F);
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.SEMIBOLD, 9.5F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.SEMIBOLD, 9.5F, this.title.getString(), 200.0F), cx - 100.0F, cy - 30.0F + (1.0F - k) * 8.0F, com.astra.gui.lab.Lab.d().text);
         LabUi.field(cx - 100.0F, cy - 10.0F, 200.0F, 20.0F, this.field != null && this.field.isFocused());
         com.astra.gui.lab.Lab.end();
      }
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      if (com.astra.gui.lab.Lab.on()) {
         return;
      }

      ctx.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 28, -1);
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
