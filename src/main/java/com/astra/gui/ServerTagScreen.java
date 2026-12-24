package com.astra.gui;

import com.astra.ServerTags;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;

/** The tag button of a server: pick one of 8 colours and an optional name (or remove the tag). */
public class ServerTagScreen extends Screen {
   private static final int SW = 20;
   private static final int GAP = 6;
   private final Screen parent;
   private final ServerData server;
   private int colour;
   private EditBox name;

   public ServerTagScreen(Screen parent, ServerData server) {
      super(Component.literal("Server tag"));
      this.parent = parent;
      this.server = server;
      ServerTags.Tag t = ServerTags.of(server);
      this.colour = t != null ? t.colour() : ServerTags.COLOURS[0];
      this.initialName = t != null ? t.name() : "";
   }

   private final String initialName;

   private int swatchX(int i) {
      int total = ServerTags.COLOURS.length * (SW + GAP) - GAP;
      return this.width / 2 - total / 2 + i * (SW + GAP);
   }

   private int swatchY() {
      return this.height / 2 - 34;
   }

   @Override
   protected void init() {
      int cx = this.width / 2;
      int cy = this.height / 2;
      this.name = new EditBox(this.font, cx - 100, cy - 4, 200, 18, Component.literal("Tag name"));
      this.name.setMaxLength(16);
      this.name.setValue(this.initialName);
      this.name.setHint(Component.literal("Name (optional), e.g. PvP"));
      this.addRenderableWidget(this.name);
      this.setInitialFocus(this.name);
      this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
         ServerTags.set(this.server, new ServerTags.Tag(this.name.getValue().trim(), this.colour));
         this.onClose();
      }).bounds(cx - 100, cy + 22, 64, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Remove tag"), b -> {
         ServerTags.set(this.server, null);
         this.onClose();
      }).bounds(cx - 32, cy + 22, 64, 20).build());
      this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(cx + 36, cy + 22, 64, 20).build());
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      super.render(ctx, mx, my, delta);
      ctx.drawCenteredString(this.font, "Tag for " + (this.server.name == null ? this.server.ip : this.server.name), this.width / 2, this.swatchY() - 18, -1);
      for (int i = 0; i < ServerTags.COLOURS.length; i++) {
         int x = this.swatchX(i);
         int y = this.swatchY();
         int c = ServerTags.COLOURS[i];
         boolean hover = mx >= x && mx < x + SW && my >= y && my < y + SW;
         AstraScreen.round(ctx, x, y, SW, SW, 0xFF000000 | c);
         if (c == this.colour) {
            AstraScreen.outline(ctx, x - 2, y - 2, SW + 4, SW + 4, 0xFFFFFFFF);
         } else if (hover) {
            AstraScreen.outline(ctx, x - 1, y - 1, SW + 2, SW + 2, 0x90FFFFFF);
         }
      }

      // Preview of the tag.
      String n = this.name.getValue().trim();
      if (!n.isEmpty()) {
         int w = this.font.width(n) + 8;
         int x = this.width / 2 - w / 2;
         int y = this.height / 2 + 48;
         AstraScreen.round(ctx, x, y, w, 10, 0x50000000 | this.colour & 0xFFFFFF);
         ctx.drawString(this.font, n, x + 4, y + 1, 0xFF000000 | this.colour, false);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      for (int i = 0; i < ServerTags.COLOURS.length; i++) {
         int x = this.swatchX(i);
         int y = this.swatchY();
         if (event.x() >= x && event.x() < x + SW && event.y() >= y && event.y() < y + SW) {
            this.colour = ServerTags.COLOURS[i];
            return true;
         }
      }

      return super.mouseClicked(event, doubleClick);
   }

   /** Game test: pick a colour and a name and save, like the buttons. */
   public void saveForTest(int colourIndex, String tagName) {
      this.colour = ServerTags.COLOURS[colourIndex];
      ServerTags.set(this.server, new ServerTags.Tag(tagName, this.colour));
      this.onClose();
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
