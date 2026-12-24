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
   private final Glide glide = new Glide();
   /** The list's scroll as drawn last frame, in pixels. */
   private int drawn;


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
      // Smooth scrolling: the rows glide; clicks use the same drawn place.
      this.drawn = this.glide.follow(this.scroll * ROW);
      if (com.astra.gui.lab.Lab.on()) {
         this.renderLab(ctx, mx, my);
         return;
      }

      ctx.drawCenteredString(this.font, "Pick a Minecraft track", this.width / 2, 12, 0xFFFFFFFF);
      String now = McMusic.nowPlaying();
      int l = this.left();
      ctx.enableScissor(l - 2, this.top(), l + 262, this.top() + this.rows() * ROW);
      for (int i = this.drawn / ROW; i < Math.min(this.tracks.length, this.drawn / ROW + this.rows() + 1); i++) {
         int y = this.top() + i * ROW - this.drawn;
         boolean hover = mx >= l && mx < l + 260 && my >= y && my < y + ROW && my >= this.top() && my < this.top() + this.rows() * ROW;
         String name = this.label(i);
         boolean playing = now != null && now.equals(name);
         ctx.fill(l, y, l + 260, y + ROW - 1, hover ? 0xCC3A4A7A : 0xAA101420);
         ctx.drawString(this.font, (playing ? "♫ " : "") + name, l + 6, y + 4, playing ? 0xFF7CFF9A : 0xFFFFFFFF, false);
         String cat = this.tracks[i][2];
         ctx.drawString(this.font, cat, l + 254 - this.font.width(cat), y + 4, 0xFF8A93B0, false);
      }

      ctx.disableScissor();
      ctx.drawCenteredString(this.font, "Scroll for more · click to play · Esc to close", this.width / 2, this.height - 16, 0xFF8A93B0);
   }

   private final long openedAt = System.currentTimeMillis();

   /** Glass / Graphite: a window with the tracks as rounded rows; the one playing has a note and a green tint. */
   private void renderLab(GuiGraphics ctx, int mx, int my) {
      LabUi.frame();
      com.astra.gui.lab.Design d = com.astra.gui.lab.Lab.d();
      float k = LabUi.ease((System.currentTimeMillis() - this.openedAt) / 300.0F);
      String now = McMusic.nowPlaying();
      int l = this.left();
      com.astra.gui.lab.Lab.begin(ctx);
      com.astra.gui.lab.Lab.alpha(k);
      LabUi.window(l - 10.0F, 4.0F, 280.0F, this.height - 8.0F);
      LabUi.heading(this.width / 2.0F, 15.0F, "Pick a Minecraft track", null);
      com.astra.gui.lab.Lab.clip(l - 2, this.top(), 264, this.rows() * ROW);
      for (int i = this.drawn / ROW; i < Math.min(this.tracks.length, this.drawn / ROW + this.rows() + 1); i++) {
         int y = this.top() + i * ROW - this.drawn;
         boolean hover = mx >= l && mx < l + 260 && my >= y && my < y + ROW && my >= this.top() && my < this.top() + this.rows() * ROW;
         String name = this.label(i);
         boolean playing = now != null && now.equals(name);
         float hv = LabUi.hover("mctrack" + i, hover);
         float r = (ROW - 2) / 2.0F;
         com.astra.gui.lab.Lab.rect(l, y, 260.0F, ROW - 2.0F, r, playing ? 0x2A7CFF9A : com.astra.gui.lab.Lab.mix(d.card, d.cardHover, hv), playing ? 0x1A7CFF9A : com.astra.gui.lab.Lab.mix(d.cardLow, d.cardHover, hv));
         com.astra.gui.lab.Lab.border(l, y, 260.0F, ROW - 2.0F, r, 1.0F, playing ? 0x707CFF9A : com.astra.gui.lab.Lab.mix(d.cardLine, d.muted, hv * 0.3F), d.cardLineLow);
         float cy = y + (ROW - 2) / 2.0F;
         float tx = l + 8.0F;
         if (playing) {
            com.astra.gui.lab.Lab.icon(com.astra.gui.lab.Icon.NOTE, tx + 3.5F, cy, 7.5F, d.iconStroke, 0xFF7CFF9A);
            tx += 11.0F;
         }

         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 7.5F, com.astra.gui.lab.Lab.fit(com.astra.gui.lab.Lab.MEDIUM, 7.5F, name, 170.0F), tx, cy, playing ? 0xFF7CFF9A : d.text);
         String cat = this.tracks[i][2];
         com.astra.gui.lab.Lab.text(com.astra.gui.lab.Lab.MEDIUM, 6.8F, cat, l + 252.0F - com.astra.gui.lab.Lab.width(com.astra.gui.lab.Lab.MEDIUM, 6.8F, cat), cy, d.muted);
      }

      com.astra.gui.lab.Lab.unclip();
      LabUi.scrollbar(l + 263.0F, this.top(), this.rows() * ROW - 2.0F, this.drawn / (float)ROW, Math.max(0, this.tracks.length - this.rows()), this.rows());
      LabUi.centered(com.astra.gui.lab.Lab.MEDIUM, 6.8F, "Scroll for more  -  click to play  -  Esc to close", this.width / 2.0F, this.height - 14.0F, d.muted);
      com.astra.gui.lab.Lab.end();
   }

   private String label(int i) {
      return this.tracks[i][1];
   }

   @Override
   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      if (mx >= this.left() && mx < this.left() + 260 && my >= this.top() && my < this.top() + this.rows() * ROW) {
         // The same place the rows were drawn last frame (they glide when scrolled).
         int i = (int)((my - this.top() + this.drawn) / ROW);
         if (i >= 0 && i < this.tracks.length) {
            McMusic.play(this.tracks[i][0], this.label(i));
            return true;
         }
      }

      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double h, double v) {
      this.scroll -= (int)Math.signum(v) * 2;

      this.clamp();
      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.setScreen(this.parent);
   }
}
