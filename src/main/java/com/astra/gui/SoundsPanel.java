package com.astra.gui;

import com.astra.MenuTheme;
import com.astra.SoundVolumes;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Every sound in the game with its own volume slider (0-200 %), a search box, filters and a test button. */
final class SoundsPanel extends PanelBase {
   private static final int ROW = 17;
   private static final String[][] FILTERS = {
      {"All", ""}, {"Changed", "*"}, {"Blocks", "block."}, {"Mobs", "entity."}, {"Items", "item."}, {"Music", "music"}, {"Ambient", "ambient."}, {"UI", "ui."}
   };
   private static String query = "";
   private static String filter = "";
   private EditBox search;
   private int scroll;
   private final Glide glide = new Glide();

   private String dragging;
   private int sliderX;
   private int sliderW;
   private List<String> shown = List.of();

   SoundsPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void init() {
      this.search = this.field(this.x, this.y, 150, "Search sounds…", query, 60);
      this.search.setResponder(s -> {
         query = s;
         this.scroll = 0;
         this.glide.jump(0);
      });
   }

   private List<String> list() {
      String q = query.toLowerCase(Locale.ROOT).trim();
      return SoundVolumes.all().stream().filter(id -> {
         String path = id.startsWith("minecraft:") ? id.substring(10) : id;
         if (filter.equals("*")) {
            if (Math.abs(SoundVolumes.get(id) - 1.0F) < 0.001F) {
               return false;
            }
         } else if (!filter.isEmpty() && !path.startsWith(filter)) {
            return false;
         }

         return q.isEmpty() || path.replace('_', ' ').contains(q) || path.contains(q);
      }).toList();
   }

   static String pretty(String id) {
      return id.startsWith("minecraft:") ? id.substring(10) : id;
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      int fx = this.x;
      for (String[] f : FILTERS) {
         int bw = this.buttonWidth(f[0]);
         if (fx + bw > this.x + this.w) {
            break;
         }

         String value = f[1];
         this.button(ctx, fx, this.y + 20, bw, 16, f[0], mx, my, filter.equals(value), () -> {
            filter = value;
            this.scroll = 0;
            this.glide.jump(0);
         });
         fx += bw + 3;
      }

      String bass = "Bass boost: " + com.astra.BassBoost.NAMES[com.astra.Effects.bassBoost];
      int bbw = this.buttonWidth(bass);
      this.button(ctx, this.x + this.w - 68 - bbw, this.y, bbw, 16, bass, mx, my, com.astra.Effects.bassBoost > 0, () -> {
         com.astra.Effects.bassBoost = (com.astra.Effects.bassBoost + 1) % com.astra.BassBoost.NAMES.length;
         com.astra.Effects.save();
         if (com.astra.Effects.bassBoost > 0) {
            net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, 1.0F));
         }
      });
      this.button(ctx, this.x + this.w - 64, this.y, 64, 16, "Reset all", mx, my, false, SoundVolumes.changedCount() == 0 ? null : SoundVolumes::resetAll);
      this.shown = this.list();
      int top = this.y + 42;
      int rows = Math.max(1, (this.bottom - top) / ROW);
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.shown.size() - rows)));
      this.text(ctx, this.shown.size() + " sounds  ·  " + SoundVolumes.changedCount() + " changed  ·  drag a bar, right side = louder", this.x, this.bottom + 4, MenuTheme.subtext());
      this.sliderW = Math.min(160, this.w / 3);
      this.sliderX = this.x + this.w - this.sliderW - 56;
      // Smooth scrolling: rows glide, cut off at the edges of the list.
      int drawn = this.beginList(ctx, this.glide, this.scroll, ROW, top, top + rows * ROW);
      for (int i = drawn / ROW; i <= drawn / ROW + rows && i < this.shown.size(); i++) {
         String id = this.shown.get(i);
         int ry = top + i * ROW - drawn;
         if (over(mx, my, this.x, ry, this.w, ROW) && this.inList(my)) {
            ctx.fill(this.x, ry, this.x + this.w, ry + ROW, 0x18FFFFFF);
         }

         float v = SoundVolumes.get(id);
         int nameColor = Math.abs(v - 1.0F) < 0.001F ? MenuTheme.text() : MenuTheme.accent() | 0xFF000000;
         this.text(ctx, this.fit(pretty(id), this.sliderX - this.x - 10), this.x + 2, ry + 4, nameColor);
         // Slider: 0 % at the left, 100 % at the middle mark, 200 % at the right.
         int sy = ry + 7;
         roundBox(ctx, this.sliderX, sy, this.sliderW, 4, 0x50000000);
         int fill = (int)(this.sliderW * v / 2.0F);
         roundBox(ctx, this.sliderX, sy, Math.max(2, fill), 4, AstraScreen.withAlpha(MenuTheme.accent(), 220));
         ctx.fill(this.sliderX + this.sliderW / 2, sy - 2, this.sliderX + this.sliderW / 2 + 1, sy + 6, 0x90FFFFFF);
         ctx.fill(this.sliderX + fill - 2, sy - 3, this.sliderX + fill + 2, sy + 7, 0xFFFFFFFF);
         String pct = Math.round(v * 100.0F) + "%";
         this.text(ctx, pct, this.sliderX + this.sliderW + 6, ry + 4, MenuTheme.subtext());
         this.hit(this.sliderX - 4, ry, this.sliderW + 8, ROW, () -> {
            this.dragging = id;
            this.slide(this.clickX);
         });
         this.button(ctx, this.x + this.w - 18, ry + 1, 16, ROW - 2, "▶", mx, my, false, () -> play(id));
      }

      this.endList(ctx);
      if (this.shown.size() > rows) {
         int barH = Math.max(12, (this.bottom - top) * rows / this.shown.size());
         int barY = top + (this.bottom - top - barH) * drawn / Math.max(1, (this.shown.size() - rows) * ROW);
         ctx.fill(this.x + this.w + 3, barY, this.x + this.w + 5, barY + barH, 0x80FFFFFF);
      }
   }

   private static void play(String id) {
      SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.parse(id));
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, 1.0F, 1.0F));
   }

   private void slide(double mx) {
      if (this.dragging != null) {
         float v = (float)Math.max(0.0, Math.min(2.0, (mx - this.sliderX) / this.sliderW * 2.0));
         if (Math.abs(v - 1.0F) < 0.06F) {
            v = 1.0F; // snaps to normal around the middle mark
         }

         SoundVolumes.set(this.dragging, v);
      }
   }

   @Override
   boolean drag(double mx, double my) {
      if (this.dragging == null) {
         return false;
      }

      this.slide(mx);
      return true;
   }

   @Override
   void release() {
      if (this.dragging != null) {
         String id = this.dragging;
         this.dragging = null;
         SoundVolumes.save();
         play(id);
      }
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount) * 2);
      return true;
   }
}
