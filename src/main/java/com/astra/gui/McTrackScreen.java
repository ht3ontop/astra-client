package com.astra.gui;

import com.astra.McMusic;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pick one of the game's music tracks to play right now: a scrollable list, click a row. */
public class McTrackScreen extends Screen {
   private static final int ROW = 16;
   private final Screen parent;
   private final String[][] tracks = McMusic.tracks();
   private int scroll;

   public McTrackScreen(Screen parent) {
      super(Component.literal("Minecraft music"));
      this.parent = parent;
   }

   private int left() {
      return this.width / 2 - 130;
   }

   private int top() {
      return 32;
   }

   private int rows() {
      return Math.max(1, (this.height - 32 - 24) / ROW);
   }

   private void clamp() {
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.tracks.length - this.rows())));
   }

   @Override
   public void render(GuiGraphics ctx, int mx, int my, float delta) {
      this.renderTransparentBackground(ctx);
      this.clamp();
      ctx.drawCenteredString(this.font, "Pick a Minecraft track", this.width / 2, 12, 0xFFFFFFFF);
      String now = McMusic.nowPlaying();
      int l = this.left();
      int y = this.top();
      for (int i = this.scroll; i < Math.min(this.tracks.length, this.scroll + this.rows()); i++) {
         boolean hover = mx >= l && mx < l + 260 && my >= y && my < y + ROW;
         String name = this.label(i);
         boolean playing = now != null && now.equals(name);
         ctx.fill(l, y, l + 260, y + ROW - 1, hover ? 0xCC3A4A7A : 0xAA101420);
         ctx.drawString(this.font, (playing ? "♫ " : "") + name, l + 6, y + 4, playing ? 0xFF7CFF9A : 0xFFFFFFFF, false);
         String cat = this.tracks[i][2];
         ctx.drawString(this.font, cat, l + 254 - this.font.width(cat), y + 4, 0xFF8A93B0, false);
         y += ROW;
      }

      ctx.drawCenteredString(this.font, "Scroll for more · click to play · Esc to close", this.width / 2, this.height - 16, 0xFF8A93B0);
   }

   private String label(int i) {
      return this.tracks[i][1];
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (mx >= this.left() && mx < this.left() + 260 && my >= this.top()) {
         int i = this.scroll + (int)((my - this.top()) / ROW);
         if (i >= 0 && i < this.tracks.length && i < this.scroll + this.rows()) {
            McMusic.play(this.tracks[i][0], this.label(i));
            return true;
         }
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      this.scroll -= (int)Math.signum(v) * 3;
      this.clamp();
      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
