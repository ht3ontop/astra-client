package com.astra.gui;

import com.astra.Emotes;
import com.astra.MenuTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Choose which emotes sit on your wheel (key B): pick a slot on the left, then an emote on the right. */
final class EmotesPanel extends PanelBase {
   private static int slot;
   private int scroll;
   private String message = "";

   EmotesPanel(AstraScreen screen, Font font) {
      super(screen, font);
   }

   @Override
   protected void draw(GuiGraphics ctx, int mx, int my) {
      int lw = Math.max(110, Math.min(150, this.w * 32 / 100));
      int page = slot / Emotes.SLOTS;
      this.text(ctx, "Your wheel (key B)", this.x, this.y, MenuTheme.subtext());
      Emotes.Emote[] wheel = Emotes.wheel(page);
      int rowH = Math.max(14, Math.min(20, (this.bottom - this.y - 115) / Emotes.SLOTS));
      // Page buttons under the slots: the wheel flips through its pages with the mouse wheel or ← →.
      int py = this.y + 12 + Emotes.SLOTS * rowH + 2;
      this.text(ctx, "Page", this.x, py + 3, MenuTheme.subtext());
      // Up to 5 page buttons per row (10 pages = two rows).
      int perRow = Math.min(5, Emotes.pages());
      int pageRows = (Emotes.pages() + perRow - 1) / perRow;
      int pbw = Math.max(14, (lw - this.font.width("Page") - 6 - 3 * (perRow - 1)) / perRow);
      for (int pg = 0; pg < Emotes.pages(); pg++) {
         int p0 = pg;
         this.button(ctx, this.x + this.font.width("Page") + 6 + pg % perRow * (pbw + 3), py + pg / perRow * 17, pbw, 14, String.valueOf(pg + 1), mx, my, pg == page, () -> slot = p0 * Emotes.SLOTS);
      }

      // While you emote: cosmetics and the items in your hands are put away (only on your screen).
      int ty = py + 18 + (pageRows - 1) * 17;
      this.button(ctx, this.x, ty, lw, 14, "Hide cosmetics: " + (com.astra.Effects.emoteHideCosmetics ? "On" : "Off"), mx, my, com.astra.Effects.emoteHideCosmetics, () -> {
         com.astra.Effects.emoteHideCosmetics = !com.astra.Effects.emoteHideCosmetics;
         com.astra.Effects.save();
      });
      this.button(ctx, this.x, ty + 17, lw, 14, "Hide held items: " + (com.astra.Effects.emoteHideItems ? "On" : "Off"), mx, my, com.astra.Effects.emoteHideItems, () -> {
         com.astra.Effects.emoteHideItems = !com.astra.Effects.emoteHideItems;
         com.astra.Effects.save();
      });
      this.button(ctx, this.x, ty + 34, lw, 14, "Walking stops emotes: " + (com.astra.Effects.emoteWalkStops ? "On" : "Off"), mx, my, com.astra.Effects.emoteWalkStops, () -> {
         com.astra.Effects.emoteWalkStops = !com.astra.Effects.emoteWalkStops;
         com.astra.Effects.save();
      });

      this.button(ctx, this.x, ty + 51, lw, 14, "First-person emote view: " + (com.astra.Effects.emoteFirstPerson ? "On" : "Off"), mx, my, com.astra.Effects.emoteFirstPerson, () -> {
         com.astra.Effects.emoteFirstPerson = !com.astra.Effects.emoteFirstPerson;
         com.astra.Effects.save();
      });

      for (int i = 0; i < Emotes.SLOTS; i++) {
         int ry = this.y + 12 + i * rowH;
         int abs = page * Emotes.SLOTS + i;
         boolean sel = abs == slot;
         boolean hover = over(mx, my, this.x, ry, lw, rowH - 2);
         roundBox(ctx, this.x, ry, lw, rowH - 2, sel ? AstraScreen.withAlpha(MenuTheme.accent(), 110) : hover ? MenuTheme.cardHover() : MenuTheme.card());
         String name = (abs + 1) + ".  " + (wheel[i] == null ? "— empty —" : wheel[i].name());
         this.text(ctx, this.fit(name, lw - 24), this.x + 5, ry + (rowH - 10) / 2, wheel[i] == null ? MenuTheme.subtext() : MenuTheme.text());
         int idx = abs;
         this.hit(this.x, ry, lw - 18, rowH - 2, () -> slot = idx);
         if (wheel[i] != null) {
            this.button(ctx, this.x + lw - 17, ry + (rowH - 2 - 14) / 2, 15, 14, "✖", mx, my, false, () -> Emotes.equip(idx, null));
         }
      }

      if (!this.message.isEmpty()) {
         this.text(ctx, this.fit(this.message, this.w), this.x, this.bottom + 4, this.message.startsWith("✔") ? 0xFF7CE38B : 0xFFFF6B6B);
      }

      // Every emote; the ones on the wheel are marked.
      int gx = this.x + lw + 10;
      int gw = this.w - lw - 10;
      boolean inWorld = Minecraft.getInstance().player != null;
      int pw = gw > 260 ? Math.min(140, gw / 3) : 0;
      gw -= pw > 0 ? pw + 8 : 0;
      Emotes.Emote hovered = null;
      this.text(ctx, "Click an emote to put it in slot " + (slot + 1) + (Minecraft.getInstance().player != null ? "  ·  ▶ tries it" : ""), gx, this.y, MenuTheme.subtext());
      // Cards with a still picture of you doing the emote, the name under it.
      int cols = Math.max(1, (gw + 4) / 66);
      int cw = (gw + 4) / cols - 4;
      int ch = 66;
      int visibleRows = Math.max(1, (this.bottom - this.y - 12) / (ch + 3));
      java.util.List<Emotes.Emote> list = shown();
      int rows = (list.size() + cols - 1) / cols;
      this.scroll = Math.max(0, Math.min(this.scroll, rows - visibleRows));
      if (rows > visibleRows) {
         int top = this.y + 12;
         int barH = Math.max(10, (this.bottom - top) * visibleRows / rows);
         int barY = top + (this.bottom - top - barH) * this.scroll / Math.max(1, rows - visibleRows);
         ctx.fill(this.x + this.w + 2, barY, this.x + this.w + 4, barY + barH, 0x80FFFFFF);
      }

      for (int i = this.scroll * cols; i < list.size(); i++) {
         Emotes.Emote e = list.get(i);
         int cx = gx + i % cols * (cw + 4);
         int cy = this.y + 12 + (i / cols - this.scroll) * (ch + 3);
         if (cy + ch > this.bottom) {
            break;
         }

         boolean on = Emotes.onWheel(e);

         boolean hover = over(mx, my, cx, cy, cw, ch);
         if (hover) {
            HoverSound.hover("emote:" + e.id());
            if (hovered == null && e != cardPlaying) {
               cardPlaying = e;
               cardSince = System.currentTimeMillis();
            }

            hovered = e;
         }

         roundBox(ctx, cx, cy, cw, ch, hover ? MenuTheme.cardHover() : MenuTheme.card());
         outlineBox(ctx, cx, cy, cw, ch, on ? MenuTheme.accent() | 0xFF000000 : MenuTheme.edgeSoft());
         boolean owned = com.astra.Shop.owns("emote", e.id());
         EmoteThumbs.draw(ctx, e, cx + 2, cy + 2, cw - 4, ch - 15, hover ? (System.currentTimeMillis() - cardSince) / 1000.0F : -1.0F);
         boolean offered = owned || com.astra.Shop.inShop("emote", e.id());
         String label = this.fit((owned ? "" : offered ? "⛁ " + com.astra.Shop.price("emote", e.id()) + " " : "🔒 ") + e.name(), cw - 6);
         this.textCentered(ctx, label, cx + (cw - this.font.width(label)) / 2, cx + (cw) / 2.0F, cy + ch - 11, owned ? MenuTheme.text() : offered ? 0xFFFFD25C : 0xFF808080);
         Runnable pick = () -> {
            if (!owned) {
               this.buy(e);
               return;
            }

            Emotes.equip(slot, e);
            slot = (slot + 1) % (Emotes.SLOTS * Emotes.pages());
         };
         // The whole card picks the emote, except the ▶ corner.
         boolean play = inWorld && owned;
         this.hit(cx, cy, cw - (play ? 18 : 0), 16, pick);
         this.hit(cx, cy + 16, cw, ch - 16, pick);
         if (inWorld && owned) {
            this.button(ctx, cx + cw - 16, cy + 2, 14, 13, "▶", mx, my, false, () -> {
               this.screen.onClose();
               Emotes.play(e);
            });
         }
      }

      // Preview: you doing the emote under the mouse (or the last one hovered).
      if (pw > 0) {
         if (hovered != null) {
            lastHovered = hovered;
         }

         Emotes.Emote show = lastHovered != null ? lastHovered : list.isEmpty() ? null : list.get(0);
         Emotes.setMenuPreview(show);
         if (inWorld) {
            this.screen.livePreviewAt(ctx, this.x + this.w - pw, this.y + 12, this.x + this.w, this.bottom, mx, System.nanoTime() / 1.0E9);
         } else {
            // No world yet: the same figure as on the title screen, in your skin.
            roundBox(ctx, this.x + this.w - pw, this.y + 12, pw, this.bottom - this.y - 12, AstraScreen.withAlpha(MenuTheme.panel(), 0x90));
            TitleWardrobe.model(ctx, this.x + this.w - pw + 2, this.y + 16, this.x + this.w - 2, this.bottom - 16, this.x + this.w - pw / 2, this.y + 40);
         }
         Emotes.setMenuPreview(null);
         if (show != null) {
            this.text(ctx, this.fit(show.name(), pw - 8), this.x + this.w - pw + 4, this.bottom - (com.astra.gui.lab.Lab.on() ? 26 : 12), MenuTheme.text());
         }
      }
   }

   private static Emotes.Emote lastHovered;
   /** The card under the mouse plays its emote from when the mouse came onto it. */
   private static Emotes.Emote cardPlaying;
   private static long cardSince;

   /** Every emote except the ones the admins switched off. */
   private static java.util.List<Emotes.Emote> shown() {
      return Emotes.ALL.stream().filter(e -> !com.astra.Shop.disabled("emote", e.id())).toList();
   }

   private static Emotes.Emote pending;
   private static long pendingAt;

   /** First click asks, second click (within 5 s) buys the emote with tokens. */
   private void buy(Emotes.Emote e) {
      long now = System.currentTimeMillis();
      int price = com.astra.Shop.price("emote", e.id());
      if (pending != e || now - pendingAt > 5000L) {
         pending = e;
         pendingAt = now;
         this.message = com.astra.Shop.tokens() >= price
            ? e.name() + " costs " + price + " tokens — click again to buy"
            : e.name() + " costs " + price + " tokens, you have " + com.astra.Shop.tokens();
         return;
      }

      pending = null;
      this.message = "Buying " + e.name() + "…";
      com.astra.Shop.buy("emote", e.id()).thenAccept(err -> Minecraft.getInstance().execute(() -> {
         if (err == null) {
            Emotes.equip(slot, e);
            slot = (slot + 1) % (Emotes.SLOTS * Emotes.pages());
            this.message = "✔ Bought " + e.name() + " — " + com.astra.Shop.tokens() + " tokens left";
         } else {
            this.message = "✖ " + err;
         }
      }));
   }

   @Override
   boolean scroll(double mx, double my, double amount) {
      this.scroll = Math.max(0, this.scroll - (int)Math.signum(amount));
      return true;
   }
}
